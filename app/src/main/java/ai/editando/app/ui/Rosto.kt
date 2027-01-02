package ai.editando.app.ui

import ai.editando.app.tr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.media.Image
import android.media.ImageReader
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import androidx.media3.effect.MatrixTransformation
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.face.FaceLandmark
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Caminho da "câmera" que segue o rosto, já no tempo do vídeo final (30 pontos por segundo).
 * x e y vão de 0 a 1 (0,0 = canto de cima à esquerda da imagem original); tam = altura do rosto (fração da imagem).
 */
open class TrilhaRosto(private val tempos: DoubleArray, private val xs: FloatArray, private val ys: FloatArray, private val tams: FloatArray = FloatArray(xs.size) { 0.25f }) {
    /** Achou o rosto neste momento? (com várias mídias, umas têm rosto e outras não) */
    open fun existe(t: Double) = true

    open fun em(t: Double): FloatArray {
        if (tempos.isEmpty()) return floatArrayOf(0.5f, 0.42f, 0.25f)
        if (t <= tempos[0]) return floatArrayOf(xs[0], ys[0], tams[0])
        val ult = tempos.size - 1
        if (t >= tempos[ult]) return floatArrayOf(xs[ult], ys[ult], tams[ult])
        var lo = 0
        var hi = ult
        while (hi - lo > 1) {
            val m = (lo + hi) / 2
            if (tempos[m] <= t) lo = m else hi = m
        }
        val span = tempos[hi] - tempos[lo]
        val f = if (span > 0) ((t - tempos[lo]) / span).toFloat() else 0f
        return floatArrayOf(xs[lo] + (xs[hi] - xs[lo]) * f, ys[lo] + (ys[hi] - ys[lo]) * f, tams[lo] + (tams[hi] - tams[lo]) * f)
    }
}

/** Uma trilha para cada cena: a câmera nunca desliza do rosto de um vídeo para o do outro. */
class TrilhaCenas(private val plano: Plano, private val trilhas: List<TrilhaRosto?>) : TrilhaRosto(DoubleArray(0), FloatArray(0), FloatArray(0)) {
    private fun de(t: Double) = plano.cenaEm(t)?.let { trilhas.getOrNull(it.indice) }
    override fun existe(t: Double) = de(t) != null
    override fun em(t: Double): FloatArray = de(t)?.em(t - (plano.cenaEm(t)?.inicio ?: 0.0)) ?: floatArrayOf(0.5f, 0.42f, 0.25f)
}

/**
 * Rastreamento de rosto.
 *
 * 1) Detecção densa: o vídeo é decodificado de verdade (decodificador de hardware) e o rosto é
 *    procurado até 10 vezes por segundo. A âncora é o ponto entre os olhos (bem mais firme que a
 *    caixa do rosto).
 * 2) Caminho ótimo da câmera: um suavizador de mínimos quadrados (Whittaker) olha o vídeo inteiro
 *    para a frente e para trás, então a câmera anda JUNTO com a pessoa (sem atraso), sem tremer,
 *    e com a garantia de que o rosto nunca sai da zona permitida de cada nível.
 */
object Rosto {
    /** Onde o rosto estava em cada momento do vídeo original (guardado no projeto para não procurar de novo). */
    class Amostras(val tempos: List<Double>, val rostos: List<List<FloatArray>>, val duracao: Double) {
        /** Tem mais de uma pessoa no vídeo (em pelo menos 1/4 das olhadas). */
        val variasPessoas: Boolean get() = rostos.count { it.size >= 2 } >= max(2, rostos.size / 4)
    }

    /** Quem a câmera segue quando aparece mais de uma pessoa. */
    val OPCOES_QUEM = listOf(
        "fala" to tr("Quem está falando"),
        "todos" to tr("Mostrar todos"),
        "maior" to tr("O mais perto"),
        "esquerda" to tr("Pessoa da esquerda"),
        "direita" to tr("Pessoa da direita"),
    )
    val EXPLICA_QUEM = mapOf(
        "fala" to tr("A câmera vai para a pessoa que está falando e troca de pessoa quando a outra começa a falar, como num podcast com várias câmeras."),
        "todos" to tr("Enquadra todo mundo junto, centralizando o grupo. Não aproxima."),
        "maior" to tr("Segue sempre o rosto mais perto da câmera (o maior na tela)."),
        "esquerda" to tr("Segue sempre quem está do lado esquerdo do vídeo."),
        "direita" to tr("Segue sempre quem está do lado direito do vídeo."),
    )

    fun rastrear(
        ctx: Context,
        uri: Uri,
        duracaoMs: Long,
        plano: Plano,
        aoProgresso: (Float) -> Unit,
        cancelado: () -> Boolean,
    ): TrilhaRosto? {
        val a = amostrar(ctx, uri, duracaoMs, aoProgresso, cancelado) ?: return null
        return trilha(a, plano)
    }

    // ------------------------------------------------------------------ detecção

    class Jeito(val rastrear: Boolean, val detectores: Int, val lado: Int, val direto: Boolean = false)
    var JEITO = Jeito(true, 1, 540)

    /** Quantas vezes por segundo procurar o rosto (vídeos longos olham um pouco menos). O caminho da câmera liga um ponto no outro. */
    private fun frequencia(dur: Double) = (1500.0 / dur).coerceIn(5.0, 10.0)

    private fun novoDetector(): FaceDetector = FaceDetection.getClient(
        FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            // olhos (âncora firme) e boca (para saber quem está falando)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .setMinFaceSize(0.06f)
            .apply { if (JEITO.rastrear) enableTracking() }
            .build(),
    )

    /** Transforma os rostos achados em [x, y, largura, altura, abertura da boca], tudo de 0 a 1. */
    private fun medir(rostos: List<Face>, qw: Float, qh: Float): List<FloatArray> = rostos.map { f ->
        val b = f.boundingBox
        val olhoE = f.getLandmark(FaceLandmark.LEFT_EYE)?.position
        val olhoD = f.getLandmark(FaceLandmark.RIGHT_EYE)?.position
        val nariz = f.getLandmark(FaceLandmark.NOSE_BASE)?.position
        val boca = f.getLandmark(FaceLandmark.MOUTH_BOTTOM)?.position
        val abertura = if (nariz != null && boca != null && b.height() > 0) {
            kotlin.math.hypot(boca.x - nariz.x, boca.y - nariz.y) / b.height()
        } else -1f
        // ponto entre os olhos: muito mais estável que o centro da caixa
        val (px, py) = if (olhoE != null && olhoD != null) {
            (olhoE.x + olhoD.x) / 2f to (olhoE.y + olhoD.y) / 2f
        } else {
            b.exactCenterX() to (b.exactCenterY() - b.height() * 0.1f)
        }
        floatArrayOf(
            (px / qw).coerceIn(0f, 1f),
            (py / qh).coerceIn(0f, 1f),
            b.width() / qw,
            b.height() / qh,
            abertura,
        )
    }

    /**
     * Procura o rosto no vídeo todo. Tenta o jeito rápido e preciso (decodificar o vídeo);
     * se o aparelho não deixar, usa o jeito antigo (tirar fotos do vídeo).
     * Devolve null se não achar rosto (aí o app usa o enquadramento normal).
     */
    fun amostrar(
        ctx: Context,
        uri: Uri,
        duracaoMs: Long,
        aoProgresso: (Float) -> Unit,
        cancelado: () -> Boolean,
        /** Em que parte das olhadas precisa ter rosto (com várias mídias, basta um pouco). */
        minimo: Double = 0.3,
    ): Amostras? {
        val dur = duracaoMs / 1000.0
        if (dur <= 0.5) return null
        // o mesmo vídeo de novo (rascunho reaberto, por exemplo): o que já foi achado volta na hora
        val guardado = arquivoDe(ctx, uri, duracaoMs, minimo)
        ler(guardado)?.let { aoProgresso(1f); return it }
        return procurar(ctx, uri, dur, aoProgresso, cancelado, minimo)?.also { guardar(guardado, it) }
    }

    /** Onde ficam guardados os rostos deste vídeo. Muda quando o arquivo muda. */
    private fun arquivoDe(ctx: Context, uri: Uri, duracaoMs: Long, minimo: Double): File {
        val f = if (uri.scheme == "file") uri.path?.let { File(it) } else null
        val nome = "1|$uri|$duracaoMs|$minimo|${f?.length() ?: 0}|${f?.lastModified() ?: 0}"
        val resumo = MessageDigest.getInstance("SHA-1").digest(nome.toByteArray()).joinToString("") { "%02x".format(it) }
        return File(File(ctx.cacheDir, "rostos"), resumo)
    }

    private fun guardar(f: File, a: Amostras) {
        try {
            val pasta = f.parentFile ?: return
            pasta.mkdirs()
            val novo = File(pasta, f.name + ".novo")
            DataOutputStream(novo.outputStream().buffered()).use { s ->
                s.writeDouble(a.duracao)
                s.writeInt(a.tempos.size)
                for (i in a.tempos.indices) {
                    s.writeDouble(a.tempos[i])
                    s.writeInt(a.rostos[i].size)
                    for (r in a.rostos[i]) for (v in r) s.writeFloat(v)
                }
            }
            novo.renameTo(f)
            pasta.listFiles()?.sortedByDescending { it.lastModified() }?.drop(30)?.forEach { it.delete() }
        } catch (_: Exception) {
            // sem espaço: procura de novo na próxima vez
        }
    }

    private fun ler(f: File): Amostras? = try {
        if (!f.exists()) null else DataInputStream(f.inputStream().buffered()).use { s ->
            val dur = s.readDouble()
            val n = s.readInt()
            val tempos = ArrayList<Double>(n)
            val rostos = ArrayList<List<FloatArray>>(n)
            repeat(n) {
                tempos += s.readDouble()
                rostos += List(s.readInt()) { FloatArray(5) { s.readFloat() } }
            }
            Amostras(tempos, rostos, dur)
        }
    } catch (_: Exception) {
        f.delete()
        null
    }

    private fun procurar(ctx: Context, uri: Uri, dur: Double, aoProgresso: (Float) -> Unit, cancelado: () -> Boolean, minimo: Double): Amostras? {
        val hz = frequencia(dur)
        val denso = try {
            amostrarDecodificando(ctx, uri, dur, hz, aoProgresso, cancelado, minimo)
        } catch (_: Throwable) {
            null
        }
        if (cancelado()) return null
        // funcionou: devolve o que achou (mesmo que seja "nenhum rosto")
        if (denso != null) return denso.second
        return amostrarPorFotos(ctx, uri, dur, aoProgresso, cancelado, minimo)
    }

    /** Um quadro pequeno, do jeito que o detector lê, e o tamanho dele. */
    private class Quadrinho(val dados: ByteArray, val w: Int, val h: Int)

    /**
     * Copia o quadro já reduzido (uns 540 pontos no lado menor). Procurar o rosto num quadro 1080p ou 4K inteiro demora
     * várias vezes mais e acha a mesma coisa.
     */
    private fun reduzir(img: Image): Quadrinho {
        val corte = img.cropRect
        val passo = max(1, min(corte.width(), corte.height()) / JEITO.lado)
        val w = corte.width() / passo / 2 * 2
        val h = corte.height() / passo / 2 * 2
        val saida = ByteArray(w * h * 3 / 2)
        val (py, pu, pv) = img.planes
        /** Lê um ponto a cada [passo] do plano [p], de [x0] e [y0], e escreve em [saida] a partir de [de]. */
        fun copiar(p: Image.Plane, x0: Int, y0: Int, larg: Int, alt: Int, de: Int, pula: Int) {
            val b = p.buffer.duplicate()
            val linha = ByteArray(p.rowStride)
            val anda = p.pixelStride * passo
            for (y in 0 until alt) {
                b.position(((y0 + y * passo) * p.rowStride).coerceAtMost(b.limit()))
                // a última linha pode vir mais curta que as outras
                val tem = min(linha.size, b.remaining())
                b.get(linha, 0, tem)
                var s = x0 * p.pixelStride
                var d = de + y * larg * pula
                for (x in 0 until larg) {
                    if (s < tem) saida[d] = linha[s]
                    s += anda; d += pula
                }
            }
        }
        copiar(py, corte.left, corte.top, w, h, 0, 1)
        copiar(pv, corte.left / 2, corte.top / 2, w / 2, h / 2, w * h, 2)
        copiar(pu, corte.left / 2, corte.top / 2, w / 2, h / 2, w * h + 1, 2)
        return Quadrinho(saida, w, h)
    }

    /**
     * Jeito principal: decodifica o vídeo, reduz os quadros e entrega ao detector. O vídeo continua andando enquanto os
     * quadros anteriores são olhados, com dois detectores lado a lado quando o celular aguenta.
     */
    private fun amostrarDecodificando(
        ctx: Context,
        uri: Uri,
        dur: Double,
        hz: Double,
        aoProgresso: (Float) -> Unit,
        cancelado: () -> Boolean,
        minimo: Double,
    ): Pair<Boolean, Amostras?>? {
        val ex = MediaExtractor()
        var codec: MediaCodec? = null
        var leitor: ImageReader? = null
        val linha = HandlerThread("rosto").apply { start() }
        val detectores = List(JEITO.detectores) { novoDetector() }
        val tempos = ArrayList<Double>()
        val rostos = ArrayList<List<FloatArray>>()
        var olhadas = 0
        /** Um quadro que está sendo olhado. */
        class Olhada(val t: Double, val w: Float, val h: Float, val tarefa: Task<List<Face>>)
        val olhando = ArrayDeque<Olhada>()
        // espera a olhada mais antiga: os rostos entram na lista na ordem do vídeo
        fun colher() {
            val o = olhando.removeFirst()
            try {
                val achados = Tasks.await(o.tarefa, 10, TimeUnit.SECONDS)
                olhadas++
                if (achados.isNotEmpty()) {
                    tempos += o.t
                    rostos += medir(achados, o.w, o.h)
                }
            } catch (_: Exception) {
            }
            aoProgresso(min(1f, (o.t / dur).toFloat()))
        }
        try {
            ex.setDataSource(ctx, uri, null)
            val faixa = (0 until ex.trackCount).firstOrNull {
                ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("video/") == true
            } ?: return null
            ex.selectTrack(faixa)
            val fmt = ex.getTrackFormat(faixa)
            val mime = fmt.getString(MediaFormat.KEY_MIME) ?: return null
            val w = fmt.getInteger(MediaFormat.KEY_WIDTH)
            val h = fmt.getInteger(MediaFormat.KEY_HEIGHT)
            var rot = if (fmt.containsKey("rotation-degrees")) fmt.getInteger("rotation-degrees") else -1
            if (rot < 0) {
                val r = MediaMetadataRetriever()
                rot = try { r.setDataSource(ctx, uri); r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0 } catch (_: Exception) { 0 } finally { try { r.release() } catch (_: Exception) {} }
            }
            rot = ((rot % 360) + 360) % 360
            val fila = ArrayBlockingQueue<Image>(1)
            val lr = ImageReader.newInstance(w, h, ImageFormat.YUV_420_888, 3)
            leitor = lr
            lr.setOnImageAvailableListener({ r ->
                val img = try { r.acquireNextImage() } catch (_: Exception) { null } ?: return@setOnImageAvailableListener
                if (!fila.offer(img)) img.close()
            }, Handler(linha.looper))

            fun abrir(f: MediaFormat): MediaCodec {
                val x = MediaCodec.createDecoderByType(mime)
                try { x.configure(f, lr.surface, null, 0); x.start() } catch (e: Exception) { x.release(); throw e }
                return x
            }
            // pede o decodificador na velocidade máxima; quem não aceita o pedido abre do jeito comum
            val c = try {
                abrir(ex.getTrackFormat(faixa).apply {
                    setInteger(MediaFormat.KEY_PRIORITY, 1)
                    setInteger(MediaFormat.KEY_OPERATING_RATE, Short.MAX_VALUE.toInt())
                })
            } catch (_: Exception) {
                abrir(fmt)
            }
            codec = c
            val info = MediaCodec.BufferInfo()
            var fimEntrada = false
            var fimSaida = false
            var proximo = 0.0
            val passo = 1.0 / hz
            var semSaida = 0
            var vez = 0
            while (!fimSaida) {
                if (cancelado()) return null
                // enche todas as entradas livres de uma vez: o decodificador nunca fica esperando
                while (!fimEntrada) {
                    val i = c.dequeueInputBuffer(0)
                    if (i < 0) break
                    val buf = c.getInputBuffer(i)
                    val n = if (buf != null) ex.readSampleData(buf, 0) else -1
                    if (n < 0) {
                        c.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        fimEntrada = true
                    } else {
                        c.queueInputBuffer(i, 0, n, ex.sampleTime, 0)
                        ex.advance()
                    }
                }
                val o = c.dequeueOutputBuffer(info, 5_000)
                if (o < 0) {
                    if (fimEntrada && ++semSaida > 400) break // decodificador travado: para com o que tem
                    continue
                }
                semSaida = 0
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) fimSaida = true
                val t = info.presentationTimeUs / 1_000_000.0
                val usar = !fimSaida && t + 1e-4 >= proximo
                c.releaseOutputBuffer(o, usar)
                if (!usar) continue
                while (proximo <= t) proximo += passo
                val img = fila.poll(800, TimeUnit.MILLISECONDS) ?: continue
                if (JEITO.direto) {
                    val (a, b) = if (rot == 90 || rot == 270) img.height to img.width else img.width to img.height
                    val x = detectores[0].process(InputImage.fromMediaImage(img, rot))
                    try { Tasks.await(x) } catch (_: Exception) {}
                    img.close()
                    olhando += Olhada(t, a.toFloat(), b.toFloat(), x); colher()
                    continue
                }
                val q = try { reduzir(img) } catch (_: Exception) { null } finally { img.close() }
                if (q != null) {
                    // o detector devolve as posições na imagem "em pé" (já girada)
                    val (qw, qh) = if (rot == 90 || rot == 270) q.h.toFloat() to q.w.toFloat() else q.w.toFloat() to q.h.toFloat()
                    val entrada = InputImage.fromByteArray(q.dados, q.w, q.h, rot, InputImage.IMAGE_FORMAT_NV21)
                    olhando += Olhada(t, qw, qh, detectores[vez++ % detectores.size].process(entrada))
                }
                while (olhando.size > detectores.size + 1) colher()
            }
            while (olhando.isNotEmpty()) { if (cancelado()) return null; colher() }
        } finally {
            // parou no meio: espera quem ainda está olhando, para fechar os detectores com segurança
            for (o in olhando) try { Tasks.await(o.tarefa, 2, TimeUnit.SECONDS) } catch (_: Exception) {}
            try { codec?.stop() } catch (_: Exception) {}
            try { codec?.release() } catch (_: Exception) {}
            try { leitor?.close() } catch (_: Exception) {}
            try { linha.quitSafely() } catch (_: Exception) {}
            try { ex.release() } catch (_: Exception) {}
            for (d in detectores) try { d.close() } catch (_: Exception) {}
        }
        // Não conseguiu olhar quase nada: o aparelho não colaborou, tenta o outro jeito.
        if (olhadas < max(4, (dur * hz * 0.4).toInt())) return null
        // Precisa achar rosto em pelo menos 30% das olhadas para valer a pena.
        if (tempos.size < max(2, (olhadas * minimo).toInt())) return true to null
        return true to Amostras(tempos, rostos, dur)
    }

    /** Jeito reserva: tira fotos do vídeo (mais lento, por isso olha menos vezes). */
    private fun amostrarPorFotos(
        ctx: Context,
        uri: Uri,
        dur: Double,
        aoProgresso: (Float) -> Unit,
        cancelado: () -> Boolean,
        minimo: Double,
    ): Amostras? {
        val passo = max(0.2, dur / 300.0)
        val amostrasT = ArrayList<Double>()
        val amostrasR = ArrayList<List<FloatArray>>()
        val r = MediaMetadataRetriever()
        val detector = novoDetector()
        try {
            r.setDataSource(ctx, uri)
            val vw = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            val vh = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            val rot = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            val (lw, lh) = if (rot == 90 || rot == 270) vh to vw else vw to vh
            val alvoL = 480
            val alvoA = if (lw > 0 && lh > 0) (lh.toLong() * alvoL / lw).toInt().coerceAtLeast(2) else 854
            var t = 0.1
            val total = (dur / passo).toInt().coerceAtLeast(1)
            var k = 0
            while (t < dur) {
                if (cancelado()) return null
                val us = (t * 1_000_000).toLong()
                val quadro: Bitmap? = try {
                    if (Build.VERSION.SDK_INT >= 27) {
                        r.getScaledFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST, alvoL, alvoA)
                    } else {
                        r.getFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST)?.let { b ->
                            val p = Bitmap.createScaledBitmap(b, alvoL, (b.height.toLong() * alvoL / b.width.coerceAtLeast(1)).toInt().coerceAtLeast(2), true)
                            if (p !== b) b.recycle()
                            p
                        }
                    }
                } catch (_: Exception) {
                    null
                }
                if (quadro != null) {
                    try {
                        val achados = Tasks.await(detector.process(InputImage.fromBitmap(quadro, 0)), 10, TimeUnit.SECONDS)
                        if (achados.isNotEmpty()) {
                            amostrasT += t
                            amostrasR += medir(achados, quadro.width.toFloat(), quadro.height.toFloat())
                        }
                    } catch (_: Exception) {
                    } finally {
                        quadro.recycle()
                    }
                }
                k++
                aoProgresso(min(1f, k.toFloat() / total))
                t += passo
            }
        } catch (_: Exception) {
            return null
        } finally {
            try { detector.close() } catch (_: Exception) {}
            try { r.release() } catch (_: Exception) {}
        }
        val esperado = (dur / passo).toInt().coerceAtLeast(1)
        if (amostrasT.size < max(2, (esperado * minimo).toInt())) return null
        return Amostras(amostrasT, amostrasR, dur)
    }

    // ------------------------------------------------------------------ caminho da câmera

    /** Níveis de "câmera segue o rosto". */
    val NIVEIS = listOf("suave" to "Suave", "medio" to "Médio", "forte" to "Forte")

    /**
     * Rigidez da câmera (quanto ela resiste a mudar de direção) e folga máxima (quanto o rosto
     * pode se afastar do ponto certo, em fração da imagem).
     * Forte: rosto travado no lugar. Médio: acompanha com leveza. Suave: câmera de cinema, quase parada.
     */
    private class Ajuste(val rigidez: Double, val folga: Double, val rigidezTam: Double)

    private fun ajuste(nivel: String) = when (nivel) {
        "forte" -> Ajuste(rigidez = 160.0, folga = 0.016, rigidezTam = 20_000.0)
        "suave" -> Ajuste(rigidez = 40_000.0, folga = 0.07, rigidezTam = 200_000.0)
        else -> Ajuste(rigidez = 1_500.0, folga = 0.03, rigidezTam = 60_000.0)
    }

    /**
     * Monta o caminho da câmera para o vídeo final (depois dos cortes).
     * Quando muda a pessoa que fala, a câmera corta seco para a outra (como troca de câmera).
     */
    fun trilha(a: Amostras, plano: Plano, quem: String = "fala", nivel: String = "medio"): TrilhaRosto? {
        if (plano.cenas.isNotEmpty()) return trilhaDasCenas(a, plano, quem, nivel)
        val tAm = a.tempos
        val n = tAm.size
        if (n == 0) return null
        val escolha = escolherAlvo(a, quem)
        val tams = FloatArray(n) { i -> tamanhoEm(a, i, escolha.xs[i], escolha.ys[i], quem == "todos") }
        // trechos sem troca de pessoa (cada um tem o seu caminho)
        // Corte no próprio vídeo (o rosto "pula" de lugar de uma olhada para a outra e fica lá):
        // a câmera corta junto, em vez de deslizar e passar do ponto.
        val corte = escolha.saltos.copyOf()
        for (i in 1 until n - 1) {
            val dt = tAm[i] - tAm[i - 1]
            val pulo = abs(escolha.xs[i] - escolha.xs[i - 1]) + abs(escolha.ys[i] - escolha.ys[i - 1])
            val fica = abs(escolha.xs[i + 1] - escolha.xs[i]) + abs(escolha.ys[i + 1] - escolha.ys[i]) < 0.04f
            if (dt < 0.3 && pulo > 0.09f && fica) corte[i] = true
        }
        val inicioSeg = IntArray(n)
        var seg = 0
        for (i in 0 until n) { if (corte[i] && i > 0) seg = i; inicioSeg[i] = seg }

        val hz = 30.0
        val passos = (a.duracao * hz).roundToInt() + 1
        // em que trecho de pessoa cada ponto da grade está (pelo último ponto achado antes dele)
        val gSeg = IntArray(passos)
        run {
            var j = 0
            for (s in 0 until passos) {
                val ts = s / hz
                while (j < n - 1 && tAm[j + 1] <= ts + 0.5 / hz) j++
                gSeg[s] = inicioSeg[j]
            }
        }
        val aj = ajuste(nivel)
        val cx = DoubleArray(passos)
        val cy = DoubleArray(passos)
        val cs = DoubleArray(passos)
        var s0 = 0
        while (s0 < passos) {
            var s1 = s0
            while (s1 + 1 < passos && gSeg[s1 + 1] == gSeg[s0]) s1++
            val m = s1 - s0 + 1
            // coloca as olhadas deste trecho na grade de 30 por segundo
            val yx = DoubleArray(m); val yy = DoubleArray(m); val ys = DoubleArray(m); val w = DoubleArray(m)
            for (i in 0 until n) {
                if (inicioSeg[i] != gSeg[s0]) continue
                val g = (tAm[i] * hz).roundToInt() - s0
                if (g < 0 || g >= m) continue
                yx[g] += escolha.xs[i]; yy[g] += escolha.ys[i]; ys[g] += tams[i]; w[g] += 1.0
            }
            for (g in 0 until m) if (w[g] > 0) { yx[g] /= w[g]; yy[g] /= w[g]; ys[g] /= w[g]; w[g] = 1.0 }
            preencherBuracos(yx, w); preencherBuracos(yy, w); preencherBuracos(ys, w)
            val rx = Caminho.otimo(yx, w, aj.rigidez, aj.folga)
            val ry = Caminho.otimo(yy, w, aj.rigidez, aj.folga * 0.8)
            val rs = Caminho.otimo(ys, w, aj.rigidezTam, 1.0)
            for (g in 0 until m) { cx[s0 + g] = rx[g]; cy[s0 + g] = ry[g]; cs[s0 + g] = rs[g] }
            s0 = s1 + 1
        }

        val outT = ArrayList<Double>(passos)
        val outX = ArrayList<Float>(passos)
        val outY = ArrayList<Float>(passos)
        val outS = ArrayList<Float>(passos)
        for (s in 0 until passos) {
            val ts = s / hz
            val dentro = plano.trechos.any { ts >= it.inicio && ts <= it.fim }
            if (dentro) {
                outT += plano.paraSaida(ts)
                outX += cx[s].toFloat().coerceIn(0f, 1f)
                outY += cy[s].toFloat().coerceIn(0f, 1f)
                outS += cs[s].toFloat().coerceIn(0.03f, 1f)
            }
        }
        if (outT.size < 2) return null
        return TrilhaRosto(outT.toDoubleArray(), outX.toFloatArray(), outY.toFloatArray(), outS.toFloatArray())
    }

    /** Várias mídias: separa as olhadas de cada uma e desconta as sobras do quadro quadrado do vídeo leve. */
    private fun trilhaDasCenas(a: Amostras, plano: Plano, quem: String, nivel: String): TrilhaRosto? {
        val trilhas = plano.cenas.map { c ->
            val m = c.midia
            if (m.foto) return@map null
            val meus = plano.trechos.filter { it.midia >= 0 && plano.midias[it.midia] === m }
            val ks = a.tempos.indices.filter { a.tempos[it] >= m.offset && a.tempos[it] <= m.offset + m.dur - 0.05 }
            if (ks.size < 3) return@map null
            val lx = minOf(1f, m.proporcao)
            val ly = minOf(1f, 1f / m.proporcao)
            val rostos = ks.map { k -> a.rostos[k].map { r -> floatArrayOf(((r[0] - 0.5f) / lx + 0.5f).coerceIn(0f, 1f), ((r[1] - 0.5f) / ly + 0.5f).coerceIn(0f, 1f), r[2] / lx, r[3] / ly, r[4]) } }
            try {
                trilha(Amostras(ks.map { a.tempos[it] - m.offset }, rostos, m.dur), Plano(meus.map { Trecho(it.inicio - m.offset, it.fim - m.offset) }, plano.velDe(m)), quem, nivel)
            } catch (_: Throwable) {
                null
            }
        }
        return if (trilhas.all { it == null }) null else TrilhaCenas(plano, trilhas)
    }

    /** Onde não teve olhada, põe o valor ligando as olhadas vizinhas (com peso quase zero). */
    private fun preencherBuracos(v: DoubleArray, w: DoubleArray) {
        val m = v.size
        var ant = -1
        for (g in 0 until m) {
            if (w[g] <= 0) continue
            if (ant < 0) { for (k in 0 until g) v[k] = v[g] }
            else for (k in ant + 1 until g) v[k] = v[ant] + (v[g] - v[ant]) * (k - ant).toDouble() / (g - ant)
            ant = g
        }
        if (ant < 0) { for (k in 0 until m) v[k] = 0.5; return }
        for (k in ant + 1 until m) v[k] = v[ant]
    }

    /** Altura do rosto escolhido numa olhada (para o nível Forte manter o rosto sempre do mesmo tamanho). */
    private fun tamanhoEm(a: Amostras, i: Int, x: Float, y: Float, todos: Boolean): Float {
        val l = a.rostos[i]
        if (l.isEmpty()) return 0.25f
        if (todos) return (l.maxOf { it[1] + it[3] / 2 } - l.minOf { it[1] - it[3] / 2 }).coerceIn(0.05f, 1f)
        val r = l.minByOrNull { abs(it[0] - x) + abs(it[1] - y) }!!
        return r[3].coerceIn(0.03f, 1f)
    }

    private class Alvo(val xs: List<Float>, val ys: List<Float>, val saltos: BooleanArray)

    /**
     * Decide para onde a câmera olha em cada olhada quando há várias pessoas.
     * Junta os rostos em "pessoas" (pelo lugar na tela) e, no modo "fala",
     * escolhe quem mexe mais a boca naquele trecho.
     */
    private fun escolherAlvo(a: Amostras, quem: String): Alvo {
        val n = a.tempos.size
        val tm = a.tempos
        val xs = ArrayList<Float>(n)
        val ys = ArrayList<Float>(n)
        val saltos = BooleanArray(n)
        fun maior(l: List<FloatArray>) = l.maxByOrNull { it[2] * it[3] }!!
        // quantas pessoas aparecem normalmente (para não pular quando alguém some numa olhada)
        val tipico = a.rostos.map { it.size }.sorted()[n / 2]
        // o começo usa a primeira olhada em que todo mundo apareceu
        val primeiraCompleta = a.rostos.indexOfFirst { it.size >= tipico }.coerceAtLeast(0)
        fun corrigirComeco() {
            for (i in 0 until primeiraCompleta) { xs[i] = xs[primeiraCompleta]; ys[i] = ys[primeiraCompleta] }
        }
        if (quem == "todos") {
            for (l in a.rostos) {
                if (l.size < tipico && xs.isNotEmpty()) { xs += xs.last(); ys += ys.last(); continue }
                val esq = l.minOf { it[0] - it[2] / 2 }
                val dir = l.maxOf { it[0] + it[2] / 2 }
                val cima = l.minOf { it[1] - it[3] / 2 }
                val baixo = l.maxOf { it[1] + it[3] / 2 }
                xs += ((esq + dir) / 2).coerceIn(0f, 1f)
                ys += ((cima + baixo) / 2).coerceIn(0f, 1f)
            }
            corrigirComeco()
            return Alvo(xs, ys, saltos)
        }
        if (quem == "esquerda" || quem == "direita" || quem == "maior" || !a.variasPessoas) {
            for (l in a.rostos) {
                val r = when {
                    // uma pessoa só: o rosto mais perto de onde ela estava (não pula para um rosto de fundo)
                    !a.variasPessoas -> if (xs.isEmpty()) maior(l) else l.minByOrNull { abs(it[0] - xs.last()) + abs(it[1] - ys.last()) - it[3] }!!
                    quem == "maior" || quem == "fala" -> maior(l)
                    quem == "esquerda" -> l.minByOrNull { it[0] }!!
                    else -> l.maxByOrNull { it[0] }!!
                }
                // alguém sumiu nesta olhada e sobrou só a outra pessoa: fica onde estava
                if (a.variasPessoas && quem != "maior" && l.size < tipico && xs.isNotEmpty() && abs(r[0] - xs.last()) > 0.15f) {
                    xs += xs.last(); ys += ys.last()
                } else {
                    xs += r[0]; ys += r[1]
                }
            }
            if (a.variasPessoas && (quem == "esquerda" || quem == "direita")) corrigirComeco()
            return Alvo(xs, ys, saltos)
        }
        // --- Quem está falando ---
        // 1) junta os rostos de cada olhada em pessoas (o rosto mais perto da posição anterior)
        val pessoasX = ArrayList<Float>()
        val pessoasY = ArrayList<Float>()
        val dono = a.rostos.map { l ->
            val usados = HashSet<Int>()
            IntArray(l.size) { i ->
                val r = l[i]
                var melhor = -1
                var dist = 0.2f
                for (p in pessoasX.indices) {
                    if (p in usados) continue
                    val d = abs(pessoasX[p] - r[0]) + abs(pessoasY[p] - r[1]) * 0.5f
                    if (d < dist) { dist = d; melhor = p }
                }
                if (melhor < 0) { pessoasX += r[0]; pessoasY += r[1]; melhor = pessoasX.size - 1 }
                else { pessoasX[melhor] = r[0]; pessoasY[melhor] = r[1] }
                usados += melhor
                melhor
            }
        }
        val np = pessoasX.size
        // abertura da boca de cada pessoa em cada olhada (NaN = não apareceu)
        val boca = Array(np) { FloatArray(n) { Float.NaN } }
        val posX = Array(np) { FloatArray(n) { Float.NaN } }
        val posY = Array(np) { FloatArray(n) { Float.NaN } }
        for (i in 0 until n) for ((k, r) in a.rostos[i].withIndex()) {
            val p = dono[i][k]
            if (r[4] >= 0) boca[p][i] = r[4]
            posX[p][i] = r[0]; posY[p][i] = r[1]
        }
        // 2) quanto a boca de cada pessoa se mexe em volta de cada olhada (≈ 2 s)
        fun mexe(p: Int, i: Int): Float {
            var soma = 0f; var soma2 = 0f; var c = 0
            var k = i
            while (k > 0 && tm[i] - tm[k - 1] <= 1.0) k--
            while (k < n && tm[k] - tm[i] <= 1.0) {
                val v = boca[p][k]
                if (!v.isNaN()) { soma += v; soma2 += v * v; c++ }
                k++
            }
            if (c < 3) return 0f
            val m = soma / c
            return kotlin.math.sqrt(max(0f, soma2 / c - m * m))
        }
        // 3) escolhe quem fala, mas só troca quando o outro fala por pelo menos ~0,8 s
        var atual = -1
        var candidato = -1
        var seguidas = 0
        var vistoEm = 0.0
        var inicioCandidato = 0
        for (i in 0 until n) {
            var melhor = -1
            var nota = 0.012f
            for (p in 0 until np) {
                if (posX[p][i].isNaN()) continue
                val m = mexe(p, i)
                if (m > nota) { nota = m; melhor = p }
            }
            if (atual >= 0 && posX[atual][i].isNaN() && tm[i] - vistoEm < 0.8 && xs.isNotEmpty()) {
                // a pessoa não foi achada só agora: a câmera fica nela
                xs += xs.last(); ys += ys.last()
                continue
            }
            if (atual >= 0 && !posX[atual][i].isNaN()) vistoEm = tm[i]
            if (atual < 0 || posX[atual][i].isNaN()) {
                // começo (ou a pessoa sumiu): quem fala, senão o rosto maior
                val novo = if (melhor >= 0) melhor else dono[i][a.rostos[i].indexOf(maior(a.rostos[i]))]
                if (atual >= 0 && novo != atual) saltos[i] = true
                atual = novo; candidato = -1; seguidas = 0; vistoEm = tm[i]
            } else if (melhor >= 0 && melhor != atual) {
                if (melhor == candidato) seguidas++ else { candidato = melhor; seguidas = 1; inicioCandidato = i }
                if (seguidas >= 3 && tm[i] - tm[inicioCandidato] >= 0.8) {
                    // o corte volta para quando a outra pessoa começou a falar (como um editor faria)
                    val de = maxOf(inicioCandidato - 1, 0)
                    for (k in de until i) {
                        if (!posX[melhor][k].isNaN()) { xs[k] = posX[melhor][k]; ys[k] = posY[melhor][k] }
                        else if (de == 0) { xs[k] = posX[melhor][i]; ys[k] = posY[melhor][i] }
                    }
                    saltos[de] = de > 0
                    atual = melhor; candidato = -1; seguidas = 0; vistoEm = tm[i]
                }
            } else {
                candidato = -1; seguidas = 0
            }
            xs += posX[atual][i]; ys += posY[atual][i]
        }
        return Alvo(xs, ys, saltos)
    }

    /**
     * Posição do rosto na imagem final, em coordenadas da GPU (-1 a 1, y para cima),
     * depois do reenquadramento. [fx] e [fy] = fração visível da imagem original
     * (1 = não corta nada naquele eixo).
     */
    fun pontoSaida(xy: FloatArray, fx: Float, fy: Float): FloatArray {
        val xn = 2f * xy[0] - 1f
        val yn = 1f - 2f * xy[1]
        val tx = (-xn).coerceIn(-(1f - fx), 1f - fx)
        val ty = (-yn).coerceIn(-(1f - fy), 1f - fy)
        return floatArrayOf((xn + tx) / fx, (yn + ty) / fy)
    }

    /** O mesmo ponto quando a imagem não anda antes: aparece inteira ou cortada pelo centro. */
    fun pontoFixo(xy: FloatArray, fx: Float, fy: Float): FloatArray = floatArrayOf((2f * xy[0] - 1f) / fx, (1f - 2f * xy[1]) / fy)

    /**
     * Reenquadra seguindo o rosto: arrasta a imagem antes do corte, para o rosto ficar
     * no centro do vídeo vertical sem nunca mostrar borda preta.
     */
    fun enquadramento(trilha: TrilhaRosto, fx: Float, fy: Float): MatrixTransformation =
        MatrixTransformation { tempoUs ->
            val xy = trilha.em(tempoUs / 1_000_000.0)
            val xn = 2f * xy[0] - 1f
            val yn = 1f - 2f * xy[1]
            val m = Matrix()
            m.postTranslate((-xn).coerceIn(-(1f - fx), 1f - fx), (-yn).coerceIn(-(1f - fy), 1f - fy))
            m
        }
}

/**
 * Caminho ótimo de câmera (suavizador de Whittaker com limite de folga).
 * Resolve: minimizar  Σ peso·(câmera − rosto)²  +  rigidez·Σ (aceleração da câmera)²,
 * sem deixar |câmera − rosto| passar da folga. Olha o vídeo inteiro, então não tem atraso.
 */
object Caminho {
    fun otimo(alvo: DoubleArray, peso: DoubleArray, rigidez: Double, folga: Double): DoubleArray {
        val m = alvo.size
        if (m < 4) return alvo.copyOf()
        val w = DoubleArray(m) { if (peso[it] > 0) 1.0 else 0.002 }
        // 1ª passada: tira detecções erradas (pontos muito longe do caminho)
        var z = resolver(alvo, w, rigidez)
        val lim = 0.12
        var tirou = false
        for (i in 0 until m) if (peso[i] > 0 && abs(alvo[i] - z[i]) > lim) { w[i] = 0.0; tirou = true }
        if (tirou) z = resolver(alvo, w, rigidez)
        // garante a folga: onde o rosto escapa, a câmera é puxada para ele
        for (it in 0 until 8) {
            var escapou = false
            for (i in 0 until m) {
                if (w[i] <= 0.01) continue
                if (abs(alvo[i] - z[i]) > folga) { w[i] *= 6.0; escapou = true }
            }
            if (!escapou) break
            z = resolver(alvo, w, rigidez)
        }
        return z
    }

    /** (W + λ·DᵀD) z = W·y, com D = segunda diferença. Matriz de banda 2, resolvida por Cholesky. */
    fun resolver(y: DoubleArray, w: DoubleArray, lam: Double): DoubleArray {
        val n = y.size
        val d0 = DoubleArray(n)
        val d1 = DoubleArray(n)
        val d2 = DoubleArray(n)
        for (i in 0 until n) d0[i] = w[i]
        val c = doubleArrayOf(1.0, -2.0, 1.0)
        for (k in 0 until n - 2) {
            for (a in 0..2) {
                d0[k + a] += lam * c[a] * c[a]
                if (a + 1 <= 2) d1[k + a] += lam * c[a] * c[a + 1]
                if (a + 2 <= 2) d2[k + a] += lam * c[a] * c[a + 2]
            }
        }
        // Cholesky de banda: A = L·Lᵀ, L com 2 subdiagonais
        val l0 = DoubleArray(n)
        val l1 = DoubleArray(n)
        val l2 = DoubleArray(n)
        for (i in 0 until n) {
            val a2 = if (i >= 2) d2[i - 2] / l0[i - 2] else 0.0
            val a1 = if (i >= 1) (d1[i - 1] - (if (i >= 2) a2 * l1[i - 1] else 0.0)) / l0[i - 1] else 0.0
            l2[i] = a2
            l1[i] = a1
            val v = d0[i] - a1 * a1 - a2 * a2
            l0[i] = kotlin.math.sqrt(max(v, 1e-12))
        }
        val b = DoubleArray(n) { w[it] * y[it] }
        val u = DoubleArray(n)
        for (i in 0 until n) {
            var s = b[i]
            if (i >= 1) s -= l1[i] * u[i - 1]
            if (i >= 2) s -= l2[i] * u[i - 2]
            u[i] = s / l0[i]
        }
        val z = DoubleArray(n)
        for (i in n - 1 downTo 0) {
            var s = u[i]
            if (i + 1 < n) s -= l1[i + 1] * z[i + 1]
            if (i + 2 < n) s -= l2[i + 2] * z[i + 2]
            z[i] = s / l0[i]
        }
        return z
    }
}
