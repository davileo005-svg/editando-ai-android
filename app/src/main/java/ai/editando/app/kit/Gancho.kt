package ai.editando.app.kit

import ai.editando.app.tr

import ai.editando.app.Whisper
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sqrt

/** Analisa os primeiros 3 segundos do vídeo e dá uma nota de 0 a 10 para o gancho. */
object Gancho {

    enum class Estado { Bom, Medio, Ruim, SemDado }

    data class Criterio(
        val titulo: String,
        val estado: Estado,
        val pontos: Double,
        val maximo: Double,
        val resumo: String,
        val dica: String?,
    )

    data class Resultado(
        val nota: Double,
        val criterios: List<Criterio>,
        val primeiraFrase: String,
        val transcricao: String,
        val tema: String?,
        val bonsFrase: List<String>,
        val ruinsFrase: List<String>,
        val miniatura: Bitmap?,
        /** Quadros dos 3 primeiros segundos, um a cada meio segundo, para mostrar na tela. */
        val quadros: List<Bitmap> = emptyList(),
    ) {
        val veredito get() = when {
            nota >= 8.0 -> tr("Gancho forte")
            nota >= 6.0 -> tr("Gancho bom, dá para melhorar")
            nota >= 4.0 -> tr("Gancho fraco")
            else -> tr("Gancho muito fraco")
        }
    }

    fun analisar(
        ctx: Context,
        uri: Uri,
        idioma: String,
        aoEtapa: (String) -> Unit,
        aoProgresso: (Float) -> Unit,
        cancelado: () -> Boolean,
    ): Resultado {
        val info = Midia.info(ctx, uri)
        if (!info.temVideo) throw IllegalStateException(tr("escolha um vídeo (a nota do gancho olha a imagem e a fala)"))

        // 1) Áudio dos primeiros 12 s, em 16 kHz mono
        aoEtapa(tr("Ouvindo o começo do vídeo"))
        val r16 = ArrayList<FloatArray>()
        var reamostrador: Reamostrador? = null
        if (info.temAudio) {
            Midia.decodificar(ctx, uri, { aoProgresso(it * 0.15f) }, cancelado, limiteUs = 12_000_000) { e, d, n, taxa ->
                val r = reamostrador ?: Reamostrador(taxa, 16000, 1).also { reamostrador = it }
                val mono = FloatArray(n) { (e[it] + d[it]) * 0.5f }
                r16 += r.processar(arrayOf(mono))[0]
            }
            reamostrador?.let { r16 += it.processar(arrayOf(FloatArray(0)), fim = true)[0] }
        }
        val audio = FloatArray(r16.sumOf { it.size }).also { a ->
            var p = 0
            for (b in r16) { System.arraycopy(b, 0, a, p, b.size); p += b.size }
        }

        // Quando a voz começa (pela energia do som) e volume da fala
        val quadro = 320 // 20 ms
        val rms = FloatArray(audio.size / quadro) { i ->
            var s = 0.0
            for (k in i * quadro until (i + 1) * quadro) s += audio[k] * audio[k]
            sqrt(s / quadro).toFloat()
        }
        val ordenado = rms.filter { it > 1e-5f }.sorted()
        val piso = if (ordenado.isEmpty()) 0.001f else ordenado[(ordenado.size * 0.1).toInt()]
        val limiar = maxOf(piso * 4f, 0.012f)
        var inicioSom = -1.0
        for (i in 0 until rms.size - 3) {
            if (rms[i] > limiar && rms[i + 1] > limiar && rms[i + 2] > limiar) { inicioSom = i * 0.02; break }
        }
        val fala3s = rms.take(150).filter { it > limiar }
        val volumeDb = if (fala3s.isEmpty()) -90.0 else 20 * log10(fala3s.sorted()[fala3s.size / 2].toDouble())

        // 2) Transcrição dos primeiros segundos
        if (cancelado()) throw CanceladoException()
        var palavras = emptyList<Whisper.Palavra>()
        if (audio.size > 16000 && inicioSom >= 0) {
            aoEtapa(tr("Entendendo o que você fala"))
            palavras = Whisper.transcreverPalavras(
                ctx, audio, idioma, preciso = false,
                aoBaixar = { aoEtapa(tr("Baixando o reconhecimento de voz (só na primeira vez)")); aoProgresso(0.15f + it * 0.3f) },
                aoComecar = { aoEtapa(tr("Entendendo o que você fala")); aoProgresso(0.45f) },
                corrigir = true,
            )
        }
        if (cancelado()) throw CanceladoException()
        aoProgresso(0.6f)
        // Primeira frase: até um ponto final, uma pausa longa ou 5 segundos depois do início
        val frase = StringBuilder()
        var ultimoFim = -1.0
        for (w in palavras) {
            if (ultimoFim >= 0 && w.inicio - ultimoFim > 0.7) break
            if (frase.isNotEmpty() && w.inicio > (palavras.firstOrNull()?.inicio ?: 0.0) + 5.0) break
            frase.append(w.texto.trim()).append(' ')
            ultimoFim = w.fim
            val t = w.texto.trim()
            if (t.endsWith(".") || t.endsWith("!") || t.endsWith("?")) {
                // Cumprimento curto ("Oi gente, tudo bem?") conta como frase só se já tiver passado 1,5 s
                if (w.fim - (palavras.first().inicio) > 1.5) break
            }
        }
        val primeiraFrase = frase.toString().trim()
        val transcricao = palavras.joinToString(" ") { it.texto.trim() }
        val inicioFala = when {
            inicioSom >= 0 && palavras.isNotEmpty() -> maxOf(inicioSom, minOf(palavras.first().inicio, inicioSom + 0.5))
            inicioSom >= 0 -> inicioSom
            else -> -1.0
        }

        // 3) Imagem: movimento nos 3 primeiros segundos, texto na tela e rosto
        aoEtapa(tr("Olhando a imagem do começo"))
        val r = MediaMetadataRetriever()
        val pequenos = ArrayList<IntArray>()
        val grandes = ArrayList<Bitmap>()
        var miniatura: Bitmap? = null
        val tira = ArrayList<Bitmap>()
        try {
            r.setDataSource(ctx, uri)
            val limite = minOf(3_000_000L, info.duracaoUs)
            var t = 0L
            var k = 0
            while (t <= limite) {
                if (cancelado()) throw CanceladoException()
                val b = quadroEm(r, t, 160)
                if (b != null) {
                    pequenos += cinza(b)
                    if (t % 500_000L == 0L && tira.size < 6) tira += b
                }
                if (t == 300_000L || t == 1_000_000L || t == 2_000_000L) quadroEm(r, t, 720)?.let { grandes += it }
                t += 250_000L
                k++
                aoProgresso(0.6f + 0.2f * t / limite)
            }
            miniatura = quadroEm(r, 300_000L, 360)
        } finally {
            r.release()
        }
        var mudanca = 0.0
        var cortes = 0
        for (i in 1 until pequenos.size) {
            val a = pequenos[i - 1]; val b = pequenos[i]
            if (a.size != b.size) continue
            var s = 0L
            for (j in a.indices) s += abs(a[j] - b[j])
            val d = s.toDouble() / a.size / 255.0
            mudanca += d
            if (d > 0.18) cortes++
        }
        if (pequenos.size > 1) mudanca /= (pequenos.size - 1)

        aoEtapa(tr("Procurando texto e rosto na tela"))
        var temTexto: Boolean? = null
        var textoVisto = ""
        var temRosto: Boolean? = null
        try {
            val leitor = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            try {
                for (b in grandes.take(2)) {
                    val txt = Tasks.await(leitor.process(InputImage.fromBitmap(b, 0)), 20, TimeUnit.SECONDS)
                    val limpo = txt.text.replace(Regex("\\s+"), " ").trim()
                    if (limpo.count { it.isLetter() } >= 8 && limpo.split(' ').size >= 2) { temTexto = true; textoVisto = limpo.take(60) }
                }
                if (temTexto == null) temTexto = false
            } finally { leitor.close() }
        } catch (_: Exception) {
        }
        aoProgresso(0.9f)
        try {
            val detector = FaceDetection.getClient(
                FaceDetectorOptions.Builder()
                    .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                    .setMinFaceSize(0.12f)
                    .build(),
            )
            try {
                for (b in grandes.take(2)) {
                    val rostos = Tasks.await(detector.process(InputImage.fromBitmap(b, 0)), 20, TimeUnit.SECONDS)
                    if (rostos.isNotEmpty()) { temRosto = true; break }
                }
                if (temRosto == null) temRosto = false
            } finally { detector.close() }
        } catch (_: Exception) {
        }
        aoProgresso(1f)

        // 4) Notas
        val criterios = ArrayList<Criterio>()
        val temFala = palavras.isNotEmpty()

        // Fala logo no começo (2,5)
        criterios += when {
            !temFala -> Criterio(
                tr("Começa falando logo"), Estado.SemDado, 0.0, 0.0,
                tr("Não ouvi fala no começo do vídeo."),
                tr("Se for um vídeo com fala, comece falando no primeiro segundo."),
            )
            inicioFala <= 0.6 -> Criterio(tr("Começa falando logo"), Estado.Bom, 2.5, 2.5, tr("A fala começa em {0} s. Ótimo.", seg(inicioFala)), null)
            inicioFala <= 1.2 -> Criterio(
                tr("Começa falando logo"), Estado.Medio, 1.5, 2.5,
                tr("A fala começa em {0} s.", seg(inicioFala)),
                tr("Corte o silêncio do começo: a primeira palavra deve sair antes de 0,5 s."),
            )
            else -> Criterio(
                tr("Começa falando logo"), Estado.Ruim, 0.3, 2.5,
                tr("A fala só começa em {0} s. Muita gente já rolou o feed.", seg(inicioFala)),
                tr("Corte tudo antes da primeira palavra."),
            )
        }

        // Primeira frase (3)
        val av = GanchoTexto.avaliar(primeiraFrase)
        criterios += if (!temFala) {
            Criterio(tr("Primeira frase prende"), Estado.SemDado, 0.0, 0.0, tr("Sem fala para avaliar."), tr("Use um texto forte na tela no primeiro segundo."))
        } else {
            val e = when { av.pontos >= 2.2 -> Estado.Bom; av.pontos >= 1.2 -> Estado.Medio; else -> Estado.Ruim }
            Criterio(
                tr("Primeira frase prende"), e, av.pontos, 3.0,
                when (e) {
                    Estado.Bom -> tr("A frase de abertura cria curiosidade.")
                    Estado.Medio -> tr("A frase é razoável, mas pode prender mais.")
                    else -> tr("A frase de abertura não dá motivo para ficar.")
                },
                if (e == Estado.Bom) null else tr("Use um dos ganchos sugeridos abaixo."),
            )
        }

        // Movimento (1,5)
        criterios += when {
            pequenos.size < 2 -> Criterio(tr("Imagem com movimento"), Estado.SemDado, 0.0, 0.0, tr("Não deu para ler a imagem."), null)
            mudanca >= 0.045 || cortes >= 1 -> Criterio(tr("Imagem com movimento"), Estado.Bom, 1.5, 1.5, if (cortes >= 1) tr("Tem corte ou mudança de cena logo no começo.") else tr("A imagem se mexe bastante. Bom."), null)
            mudanca >= 0.02 -> Criterio(tr("Imagem com movimento"), Estado.Medio, 0.9, 1.5, tr("A imagem se mexe pouco."), tr("Comece com um gesto, um zoom ou um corte nos 2 primeiros segundos."))
            else -> Criterio(tr("Imagem com movimento"), Estado.Ruim, 0.3, 1.5, tr("A imagem fica parada no começo."), tr("Mexa a câmera, aponte para algo ou use o zoom automático do editor."))
        }

        // Texto na tela (1,5)
        criterios += when (temTexto) {
            null -> Criterio(tr("Texto na tela"), Estado.SemDado, 0.0, 0.0, tr("Não deu para procurar texto nesse aparelho."), null)
            true -> Criterio(tr("Texto na tela"), Estado.Bom, 1.5, 1.5, tr("Tem texto logo no começo: \"{0}\".", textoVisto), null)
            false -> Criterio(
                tr("Texto na tela"), Estado.Ruim, 0.0, 1.5,
                tr("Não tem texto nos primeiros 2 segundos. Muita gente assiste sem som."),
                tr("Ligue Título e Legendas no editor do Editando.ai."),
            )
        }

        // Rosto (1)
        criterios += when (temRosto) {
            null -> Criterio(tr("Rosto aparece"), Estado.SemDado, 0.0, 0.0, tr("Não deu para procurar rosto nesse aparelho."), null)
            true -> Criterio(tr("Rosto aparece"), Estado.Bom, 1.0, 1.0, tr("Seu rosto aparece logo no começo. Isso gera conexão."), null)
            false -> Criterio(tr("Rosto aparece"), Estado.Medio, 0.4, 1.0, tr("Nenhum rosto no começo."), tr("Se fizer sentido, apareça na câmera no primeiro segundo."))
        }

        // Volume (0,5)
        criterios += when {
            !temFala -> Criterio(tr("Volume da voz"), Estado.SemDado, 0.0, 0.0, tr("Sem fala para medir."), null)
            volumeDb >= -26 -> Criterio(tr("Volume da voz"), Estado.Bom, 0.5, 0.5, tr("Voz com volume bom."), null)
            volumeDb >= -34 -> Criterio(tr("Volume da voz"), Estado.Medio, 0.3, 0.5, tr("A voz está um pouco baixa."), tr("Ligue \"Nivelar volume\" no editor."))
            else -> Criterio(tr("Volume da voz"), Estado.Ruim, 0.0, 0.5, tr("A voz está baixa demais."), tr("Grave mais perto do microfone ou ligue \"Nivelar volume\"."))
        }

        // Nota final em 0–10, só com o que deu para medir
        val maximo = criterios.sumOf { it.maximo }
        val pontos = criterios.sumOf { it.pontos }
        val nota = if (maximo <= 0) 0.0 else (pontos / maximo * 10.0).coerceIn(0.0, 10.0)
        val tema = GanchoTexto.tema(transcricao)
        return Resultado(
            nota = Math.round(nota * 10) / 10.0,
            criterios = criterios,
            primeiraFrase = primeiraFrase,
            transcricao = transcricao,
            tema = tema,
            bonsFrase = if (temFala) av.bons else emptyList(),
            ruinsFrase = if (temFala) av.ruins else emptyList(),
            miniatura = miniatura,
            quadros = tira,
        )
    }

    private fun quadroEm(r: MediaMetadataRetriever, us: Long, largura: Int): Bitmap? = try {
        val b = r.getFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST) ?: r.getFrameAtTime(us)
        b?.let {
            if (it.width <= largura) it
            else Bitmap.createScaledBitmap(it, largura, (it.height.toLong() * largura / it.width).toInt().coerceAtLeast(1), true)
                .also { s -> if (s !== it) it.recycle() }
        }
    } catch (_: Exception) {
        null
    }

    private fun cinza(b: Bitmap): IntArray {
        val px = IntArray(b.width * b.height)
        b.getPixels(px, 0, b.width, 0, 0, b.width, b.height)
        return IntArray(px.size) { val p = px[it]; (((p shr 16) and 255) * 3 + ((p shr 8) and 255) * 6 + (p and 255)) / 10 }
    }

    private fun seg(x: Double) = String.format(java.util.Locale.US, "%.1f", x).replace('.', ',')
}
