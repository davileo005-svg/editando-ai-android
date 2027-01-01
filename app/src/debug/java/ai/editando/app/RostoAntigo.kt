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
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.face.FaceLandmark
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** TEMPORÁRIO: a procura do rosto como era, para medir a diferença. */
object RostoAntigo {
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
        return null
    }

    // ------------------------------------------------------------------ detecção

    /** Quantas vezes por segundo procurar o rosto (vídeos longos olham um pouco menos). */
    private fun frequencia(dur: Double) = (2400.0 / dur).coerceIn(6.0, 15.0)

    private fun novoDetector(): FaceDetector = FaceDetection.getClient(
        FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            // olhos (âncora firme) e boca (para saber quem está falando)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .setMinFaceSize(0.06f)
            .enableTracking()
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

    /** Jeito principal: decodifica o vídeo e entrega os quadros direto (YUV) ao detector. */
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
        val detector = novoDetector()
        val tempos = ArrayList<Double>()
        val rostos = ArrayList<List<FloatArray>>()
        var olhadas = 0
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
            // O detector devolve as posições na imagem "em pé" (já girada).
            val (qw, qh) = if (rot == 90 || rot == 270) h.toFloat() to w.toFloat() else w.toFloat() to h.toFloat()

            val fila = ArrayBlockingQueue<Image>(1)
            val lr = ImageReader.newInstance(w, h, ImageFormat.YUV_420_888, 3)
            leitor = lr
            lr.setOnImageAvailableListener({ r ->
                val img = try { r.acquireNextImage() } catch (_: Exception) { null } ?: return@setOnImageAvailableListener
                if (!fila.offer(img)) img.close()
            }, Handler(linha.looper))

            val c = MediaCodec.createDecoderByType(mime)
            codec = c
            c.configure(fmt, lr.surface, null, 0)
            c.start()
            val info = MediaCodec.BufferInfo()
            var fimEntrada = false
            var fimSaida = false
            var proximo = 0.0
            val passo = 1.0 / hz
            var semSaida = 0
            while (!fimSaida) {
                if (cancelado()) return null
                if (!fimEntrada) {
                    val i = c.dequeueInputBuffer(5_000)
                    if (i >= 0) {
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
                try {
                    val achados = Tasks.await(detector.process(InputImage.fromMediaImage(img, rot)), 10, TimeUnit.SECONDS)
                    olhadas++
                    if (achados.isNotEmpty()) {
                        tempos += t
                        rostos += medir(achados, qw, qh)
                    }
                } catch (_: Exception) {
                } finally {
                    img.close()
                }
                aoProgresso(min(1f, (t / dur).toFloat()))
            }
        } finally {
            try { codec?.stop() } catch (_: Exception) {}
            try { codec?.release() } catch (_: Exception) {}
            try { leitor?.close() } catch (_: Exception) {}
            try { linha.quitSafely() } catch (_: Exception) {}
            try { ex.release() } catch (_: Exception) {}
            try { detector.close() } catch (_: Exception) {}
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

}
