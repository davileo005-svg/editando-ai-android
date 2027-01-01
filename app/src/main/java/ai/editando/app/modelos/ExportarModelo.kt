package ai.editando.app.modelos

import ai.editando.app.ui.entrada.SemanaModelos
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.PorterDuff
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.Crop
import androidx.media3.effect.MatrixTransformation
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbMatrix
import androidx.media3.effect.SpeedChangeEffect
import androidx.media3.effect.TextureOverlay
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import ai.editando.app.AppNaTela
import ai.editando.app.Saidas
import ai.editando.app.Trabalho
import ai.editando.app.tr
import ai.editando.app.ui.Historico
import ai.editando.app.ui.RelogioTrecho
import ai.editando.app.ui.VideoSalvo
import ai.editando.app.ui.gravadorDeVideo
import ai.editando.app.ui.leitorDeVideo
import ai.editando.app.ui.motivoSimples
import com.google.common.collect.ImmutableList
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/** Uma mídia escolhida pela pessoa para um "lugar" do modelo. */
data class MidiaEscolhida(
    val uri: Uri,
    val video: Boolean,
    val duracaoS: Double = 0.0,     // só vídeo
    val inicioS: Double = 0.0,      // trecho escolhido (só vídeo)
    val proporcao: Float = 0.5625f, // largura / altura (para o enquadramento)
)

/** De onde vem a música do vídeo do modelo. */
sealed interface SomModelo {
    data object Nenhum : SomModelo
    data class DoApp(val faixa: Faixa, val inicio: Double) : SomModelo
    data class Arquivo(val arquivo: File, val nome: String) : SomModelo
}

fun tamanhoModelo(formato: String, base: Int): Pair<Int, Int> = when (formato) {
    "1:1" -> base to base
    "4:5" -> base to base * 5 / 4
    "16:9" -> base * 16 / 9 to base
    else -> base to base * 16 / 9
}

/** Converte a matriz de cor 4x5 do Android para a 4x4 (coluna a coluna) do Media3. */
fun matrizMedia3(a: FloatArray): FloatArray {
    val m = FloatArray(16)
    for (lin in 0..2) {
        for (col in 0..2) m[col * 4 + lin] = a[lin * 5 + col]
        m[3 * 4 + lin] = a[lin * 5 + 4] / 255f
    }
    m[15] = 1f
    return m
}

/** Foto girada certinho (EXIF) e num tamanho que o celular aguenta, salva em JPEG. */
fun prepararFoto(ctx: Context, uri: Uri, ladoMax: Int, destino: File): File {
    val op = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, op) }
    var amostra = 1
    while (max(op.outWidth, op.outHeight) / (amostra * 2) >= ladoMax) amostra *= 2
    val b0 = ctx.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = amostra })
    } ?: throw IllegalStateException("não deu para abrir uma das fotos")
    val giro = try {
        ctx.contentResolver.openInputStream(uri)?.use { s ->
            when (ExifInterface(s).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f
    } catch (_: Exception) { 0f }
    val esc = min(1f, ladoMax.toFloat() / max(b0.width, b0.height))
    val m = Matrix().apply { postScale(esc, esc); postRotate(giro) }
    var b = Bitmap.createBitmap(b0, 0, 0, b0.width, b0.height, m, true)
    if (b != b0) b0.recycle()
    // largura e altura pares (alguns codificadores exigem)
    if (b.width % 2 != 0 || b.height % 2 != 0) {
        val c = Bitmap.createBitmap(b, 0, 0, b.width - b.width % 2, b.height - b.height % 2)
        if (c != b) b.recycle(); b = c
    }
    FileOutputStream(destino).use { b.compress(Bitmap.CompressFormat.JPEG, 92, it) }
    b.recycle()
    return destino
}

fun duracaoVideo(ctx: Context, uri: Uri): Double = try {
    val r = MediaMetadataRetriever()
    r.setDataSource(ctx, uri)
    val d = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
    r.release()
    d / 1000.0
} catch (_: Exception) { 0.0 }

/** Largura / altura do vídeo como ele aparece (já contando o giro). */
fun proporcaoVideo(ctx: Context, uri: Uri): Float = try {
    val r = MediaMetadataRetriever()
    r.setDataSource(ctx, uri)
    val w = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toFloatOrNull() ?: 9f
    val h = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toFloatOrNull() ?: 16f
    val g = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
    r.release()
    if (g % 180 == 0) w / h else h / w
} catch (_: Exception) { 0.5625f }

/** Um quadro do vídeo, para quando a pessoa põe um vídeo dentro de uma colagem. */
fun quadroDoVideo(ctx: Context, uri: Uri, s: Double): Bitmap? {
    val r = MediaMetadataRetriever()
    return try {
        r.setDataSource(ctx, uri)
        r.getFrameAtTime((s * 1_000_000).toLong(), MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
    } catch (_: Exception) { null } finally { try { r.release() } catch (_: Exception) {} }
}

/** Tudo o que a pessoa mudou no modelo. */
data class Mudancas(
    val textos: Map<String, EdicaoTexto> = emptyMap(),
    val extras: List<TextoModelo> = emptyList(),
    val recortes: Map<Int, Recorte> = emptyMap(),
)

/**
 * Exporta o vídeo de um modelo. O estado é observável pela tela (Compose).
 */
class ExportadorModelo(private val ctx: Context) {
    var estado by mutableStateOf("parado")       // parado, preparando, exportando, salvando, pronto, erro
    var progresso by mutableStateOf(0f)
    var erro by mutableStateOf<String?>(null)
    var resultado by mutableStateOf<VideoSalvo?>(null)
    /** A primeira tentativa não deu certo e o app está fazendo de um jeito mais leve. */
    var refazendo by mutableStateOf(false)
        private set

    private val handler = Handler(Looper.getMainLooper())
    private var transformer: Transformer? = null
    @Volatile private var cancelado = false
    private var tentativa = 0
    private var saidaAtual: File? = null
    private var refeito = false
    /** O que aconteceu em cada tentativa, para a conferência e o relatório de erro. */
    var relato = ""
        private set
    val tentativas get() = tentativa + 1
    /** O texto técnico do erro, para a pessoa mandar se quiser. */
    var relatorio = ""
        private set
    private var qualModelo = ""
    /** Só a conferência muda: começa direto num dos jeitos mais leves. */
    var primeiraTentativa = 0

    // Vigia: o vídeo parou de andar? A hora em que andou pela última vez, e de que tamanho estava o arquivo.
    private var ultimoProgresso = -1f
    private var ultimoTamanho = -1L
    private var ultimoAvanco = 0L
    private var ultimaOlhada = 0L
    private var voltas = 0
    /** Monta de novo a mesma exportação. */
    private var deNovo: (() -> Unit)? = null

    private fun agoraMs() = android.os.SystemClock.elapsedRealtime()

    private fun zerarVigia() {
        ultimoProgresso = -1f; ultimoTamanho = -1L; ultimaOlhada = 0L
        ultimoAvanco = agoraMs()
    }

    private val acompanhar = object : Runnable {
        override fun run() {
            val t = transformer ?: return
            if (estado != "exportando") return
            val ph = ProgressHolder()
            if (t.getProgress(ph) == Transformer.PROGRESS_STATE_AVAILABLE) progresso = maxOf(progresso, 0.1f + 0.88f * ph.progress / 100f)
            val agora = agoraMs()
            // o próprio relógio ficou parado (tela apagada, outro aplicativo na frente): esse tempo não conta
            if (ultimaOlhada > 0 && agora - ultimaOlhada > 3_000) ultimoAvanco += agora - ultimaOlhada
            ultimaOlhada = agora
            val tamanho = saidaAtual?.length() ?: 0L
            if (ph.progress > ultimoProgresso || tamanho != ultimoTamanho) {
                ultimoProgresso = ph.progress.toFloat(); ultimoTamanho = tamanho; ultimoAvanco = agora
            } else if (agora - ultimoAvanco > PARADO_MS) {
                relato += "tentativa ${tentativa + 1}: parou em ${(progresso * 100).toInt()}% | " + (try { androidx.media3.effect.DebugTraceUtil.generateTraceSummary().take(1500) } catch (_: Throwable) { "" }) + "\n"
                try { t.cancel() } catch (_: Exception) {}
                saidaAtual?.delete()
                outraVez(tr("o celular parou de responder no meio. Feche os outros apps e tente de novo."))
                return
            }
            handler.postDelayed(this, 300)
        }
    }

    /** Passa para a próxima tentativa, mais leve que a anterior. Se já foram todas, avisa a pessoa. */
    private fun outraVez(motivo: String) {
        if (cancelado) return
        if (tentativa >= ULTIMA) { falhar(motivo); return }
        tentativa++
        refazendo = true
        progresso = 0.1f
        recomecar()
    }

    /** Uma pausa curta, para o celular soltar o que a tentativa anterior estava usando, e com o app na tela. */
    private fun recomecar() {
        handler.removeCallbacks(acompanhar)
        handler.postDelayed(object : Runnable {
            override fun run() {
                if (cancelado) return
                // fora da tela o celular não entrega o leitor de vídeo: espera a pessoa voltar
                if (AppNaTela.agora) deNovo?.invoke() else handler.postDelayed(this, 700)
            }
        }, 1200)
    }

    private companion object {
        /** Quantos milissegundos sem andar nada já é travamento. */
        const val PARADO_MS = 30_000L
        /** 0 normal, 1 em 720p com outro leitor, 2 em 720p com os vídeos já cortados e prontos em arquivos simples. */
        const val ULTIMA = 2
    }

    /** Segura o app acordado enquanto exporta, mesmo com a tela apagada ou com outro aplicativo na frente. */
    private var segurando = false
    private fun segurar(sim: Boolean) {
        if (sim == segurando) return
        segurando = sim
        if (sim) Trabalho.comecar(ctx) else Trabalho.terminar()
    }

    fun cancelar() {
        segurar(false)
        cancelado = true
        handler.removeCallbacks(acompanhar)
        try { transformer?.cancel() } catch (_: Exception) {}
        try { cortando?.cancel() } catch (_: Exception) {}
        if (estado != "salvando") saidaAtual?.delete()
        estado = "parado"
    }

    fun iniciar(
        modelo: Modelo,
        midias: Map<Int, MidiaEscolhida>,       // chave: grupoReal da cena
        mudancas: Mudancas,
        som: SomModelo,
        idioma: String,
        base: Int,
        fonte: (String?) -> android.graphics.Typeface,
    ) {
        cancelado = false
        erro = null
        resultado = null
        progresso = 0f
        estado = "preparando"
        segurar(true)
        tentativa = primeiraTentativa
        refeito = false
        voltas = 0
        relato = ""
        refazendo = false
        simples = null
        relatorio = ""
        qualModelo = "${modelo.id}, ${modelo.cenas.size} cenas, ${midias.values.count { it.video }} vídeos de ${midias.size}"
        Thread {
            try {
                val pasta = File(Saidas.pasta(ctx), "modelo").apply { deleteRecursively(); mkdirs() }
                // fotos: giradas e reduzidas; vídeos: ficam como estão
                val prontas = HashMap<Int, MidiaEscolhida>()
                var k = 0
                for ((g, m) in midias) {
                    if (cancelado) return@Thread
                    prontas[g] = if (m.video) m else {
                        val f = prepararFoto(ctx, m.uri, 2160, File(pasta, "foto_$k.jpg"))
                        val op = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeFile(f.path, op)
                        m.copy(uri = Uri.fromFile(f), proporcao = op.outWidth.toFloat() / op.outHeight.coerceAtLeast(1))
                    }
                    k++
                    progresso = 0.06f * k / midias.size
                }
                // fotos das colagens (várias na tela ao mesmo tempo) ficam na memória, num tamanho leve
                val coladas = HashMap<Int, Bitmap>()
                for (g in modelo.cenas.filter { it.colagem }.flatMap { it.grupos }.distinct()) {
                    val m = prontas[g] ?: continue
                    val b0 = if (m.video) quadroDoVideo(ctx, m.uri, m.inicioS) else {
                        val op = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeFile(m.uri.path, op)
                        var a = 1
                        while (max(op.outWidth, op.outHeight) / (a * 2) >= 1000) a *= 2
                        BitmapFactory.decodeFile(m.uri.path, BitmapFactory.Options().apply { inSampleSize = a })
                    }
                    if (b0 != null) coladas[g] = b0
                }
                val preto = File(pasta, "fundo.jpg")
                Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).also { b -> b.eraseColor(0xFF000000.toInt()); FileOutputStream(preto).use { b.compress(Bitmap.CompressFormat.JPEG, 90, it) }; b.recycle() }
                // música
                val musica: File? = when (som) {
                    is SomModelo.DoApp -> Faixas.trecho(ctx, som.faixa, som.inicio, modelo.duracao)
                    is SomModelo.Arquivo -> som.arquivo
                    SomModelo.Nenhum -> null
                }
                handler.post { if (!cancelado) montar(modelo, prontas, coladas, preto, mudancas, musica, idioma, base, fonte) }
            } catch (e: Exception) {
                handler.post { falhar(e.message ?: "erro ao preparar") }
            }
        }.start()
    }

    private fun falhar(m: String) {
        segurar(false)
        estado = "erro"
        erro = m
        relatorio = try { ai.editando.app.Erros.registrar(ctx, tr("Falha ao exportar"), "Modelo: $qualModelo\nMotivo: $m\n$relato\nEspaço livre: ${Saidas.livreMB(ctx)} MB") } catch (_: Throwable) { "" }
    }

    private fun montar(
        modelo: Modelo,
        midias: Map<Int, MidiaEscolhida>,
        coladas: Map<Int, Bitmap>,
        preto: File,
        mudancas: Mudancas,
        musica: File?,
        idioma: String,
        baseIn: Int,
        fonte: (String?) -> android.graphics.Typeface,
    ) {
        deNovo = { montar(modelo, midias, coladas, preto, mudancas, musica, idioma, baseIn, fonte) }
        // última tentativa: cada vídeo é cortado e convertido sozinho antes, para a montagem só juntar arquivos leves
        if (tentativa == ULTIMA && simples == null && modelo.cenas.any { !it.colagem && (midias[it.grupoReal] ?: midias.values.first()).video }) {
            simplificar(modelo, midias) { simples = it; if (!cancelado) deNovo?.invoke() }
            return
        }
        try {
            val base = if (tentativa > 0) 720 else baseIn
            val (w, h) = tamanhoModelo(modelo.formato, base)
            val motor = Motor(modelo, emptyMap(), idioma, w, h, fonte, mudancas.textos, mudancas.extras, mudancas.recortes)
            motor.fotoDoGrupo = { g, _, _ -> coladas[g] }
            // uma cena de cada vez passa pela tela: todas desenham no mesmo par de telas. Um par por cena gastava
            // mais de 400 MB num modelo de 16 cenas (agora são uns 170), e celular mais simples travava perto do fim
            val telas = arrayOf(Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888), Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888))
            val itens = modelo.cenas.mapIndexed { i, cena ->
                val m = if (cena.colagem) MidiaEscolhida(Uri.fromFile(preto), false, proporcao = w.toFloat() / h) else simples?.get(i) ?: midias[cena.grupoReal] ?: midias.values.first()
                val inicioSaida = motor.inicio(i)
                val relogio = RelogioTrecho((inicioSaida * 1_000_000).toLong())
                fun local(ts: Long): Double = relogio.us(ts) / 1_000_000.0 - inicioSaida
                val efeitos = mutableListOf<Effect>()
                val mi: MediaItem
                if (m.video) {
                    // trecho do vídeo: dur * velocidade; se o vídeo for curto, desacelera para caber
                    val (ini, vel) = pedacoDoVideo(m, cena)
                    mi = MediaItem.Builder()
                        .setUri(m.uri)
                        .setClippingConfiguration(
                            MediaItem.ClippingConfiguration.Builder()
                                .setStartPositionMs((ini * 1000).toLong())
                                .setEndPositionMs(((ini + cena.dur * vel) * 1000).toLong())
                                .build(),
                        ).build()
                    if (abs1(vel - 1.0) > 0.01) efeitos += SpeedChangeEffect(vel.toFloat())
                } else {
                    mi = MediaItem.Builder().setUri(m.uri).setImageDurationMs((cena.dur * 1000).toLong()).build()
                }
                if (!cena.colagem) {
                    // enquadramento escolhido pela pessoa (o mesmo da prévia)
                    val j = motor.recorte(cena.grupoReal).janela(m.proporcao, w.toFloat() / h)
                    if (j.width() < 0.999f || j.height() < 0.999f) efeitos += Crop(-1 + 2 * j.left, -1 + 2 * j.right, 1 - 2 * j.bottom, 1 - 2 * j.top)
                }
                efeitos += Presentation.createForWidthAndHeight(w, h, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP)
                if (!cena.colagem) efeitos += MatrixTransformation { ts -> motor.matrizNdc(motor.transf(i, local(ts).coerceIn(0.0, cena.dur))) }
                if (!cena.colagem) motor.matrizCor(i)?.let { a -> val mm = matrizMedia3(a); efeitos += RgbMatrix { _, _ -> mm } }
                efeitos += OverlayEffect(ImmutableList.of<TextureOverlay>(CamadaModelo(motor, i, telas) { ts -> local(ts).coerceIn(0.0, cena.dur - 1e-3) }))
                val b = EditedMediaItem.Builder(mi).setEffects(Effects(ImmutableList.of(), ImmutableList.copyOf(efeitos)))
                if (m.video) b.setRemoveAudio(true) else b.setFrameRate(30)
                b.build()
            }
            val sequencias = mutableListOf(EditedMediaItemSequence(itens))
            if (musica != null) {
                val mi = MediaItem.Builder().setUri(Uri.fromFile(musica))
                    .setClippingConfiguration(MediaItem.ClippingConfiguration.Builder().setEndPositionMs((modelo.duracao * 1000).toLong()).build())
                    .build()
                sequencias += EditedMediaItemSequence(EditedMediaItem.Builder(mi).build())
            }
            val composicao = Composition.Builder(sequencias).build()
            val saida = Saidas.nova(ctx, "modelo")
            saidaAtual = saida
            val t = Transformer.Builder(ctx)
                .setVideoMimeType(MimeTypes.VIDEO_H264)
                .setAudioMimeType(MimeTypes.AUDIO_AAC)
                // quem cuida de travamento é o vigia daqui: o do Media3 contava até o tempo com a tela apagada
                .setMaxDelayBetweenMuxerSamplesMs(600_000L)
                .setAssetLoaderFactory(leitorDeVideo(ctx, soPrograma = tentativa > 0))
                .setEncoderFactory(gravadorDeVideo(ctx, if (base >= 1080) 12_000_000 else 7_000_000))
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        estado = "salvando"
                        progresso = 0.99f
                        Thread {
                            if (Saidas.existe(saida) || refeito) salvar(saida, modelo)
                            else handler.post {
                                // o arquivo pronto sumiu do aparelho: monta de novo uma vez
                                if (!cancelado) {
                                    refeito = true
                                    montar(modelo, midias, coladas, preto, mudancas, musica, idioma, baseIn, fonte)
                                }
                            }
                        }.start()
                    }

                    override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                        saida.delete()
                        if (cancelado) return
                        relato += "tentativa ${tentativa + 1}: ${exportException.errorCodeName} ${exportException.message} ${exportException.cause?.message ?: ""}".take(1500) + "\n"
                        // não foi defeito do vídeo: o Android tomou o leitor porque a tela apagou. Recomeça igual na volta
                        if (!AppNaTela.agora && voltas < 5) { voltas++; recomecar() }
                        else outraVez(motivoSimples(exportException))
                    }
                })
                .build()
            transformer = t
            estado = "exportando"
            zerarVigia()
            t.start(composicao, saida.absolutePath)
            handler.removeCallbacks(acompanhar)
            handler.postDelayed(acompanhar, 300)
        } catch (e: Exception) {
            falhar(e.message ?: e.javaClass.simpleName)
        }
    }

    /** De que segundo do vídeo a cena começa e em que velocidade ela passa. Nunca pede um pedaço que o vídeo não tem. */
    private fun pedacoDoVideo(m: MidiaEscolhida, cena: CenaModelo): Pair<Double, Double> {
        val vel = cena.vel.toDouble()
        if (m.duracaoS <= 0.1) return m.inicioS to vel          // não deu para medir: confia no que a pessoa escolheu
        val ini = m.inicioS.coerceIn(0.0, max(0.0, m.duracaoS - cena.dur * vel))
        val disponivel = m.duracaoS - ini
        return ini to if (cena.dur * vel > disponivel) max(0.1, disponivel / cena.dur) else vel
    }

    /** As cenas de vídeo já cortadas em arquivos simples (ou numa foto, se nem assim o celular leu o pedaço). */
    private var simples: Map<Int, MidiaEscolhida>? = null

    private fun simplificar(modelo: Modelo, midias: Map<Int, MidiaEscolhida>, pronto: (Map<Int, MidiaEscolhida>) -> Unit) {
        val cenas = modelo.cenas.filter { !it.colagem }.mapNotNull { c -> (midias[c.grupoReal] ?: midias.values.first()).takeIf { it.video }?.let { c to it } }
        val feitas = HashMap<Int, MidiaEscolhida>()
        val pasta = File(Saidas.pasta(ctx), "modelo").apply { mkdirs() }
        estado = "exportando"
        fun proxima(k: Int) {
            if (cancelado) return
            if (k >= cenas.size) { pronto(feitas); return }
            progresso = 0.1f + 0.3f * k / cenas.size
            val (cena, m) = cenas[k]
            val (ini, vel) = pedacoDoVideo(m, cena)
            val dura = cena.dur * vel
            val destino = File(pasta, "cena_${cena.indice}.mp4").apply { delete() }
            var acabou = false
            fun seguir(deu: Boolean) {
                if (acabou) return
                acabou = true
                if (deu) feitas[cena.indice] = m.copy(uri = Uri.fromFile(destino), inicioS = 0.0, duracaoS = dura)
                else {
                    relato += "cena ${cena.indice + 1}: virou foto\n"
                    Thread {
                        val foto = quadroDoVideo(ctx, m.uri, ini)?.let { b ->
                            val f = File(pasta, "cena_${cena.indice}.jpg")
                            try { FileOutputStream(f).use { b.compress(Bitmap.CompressFormat.JPEG, 92, it) }; m.copy(uri = Uri.fromFile(f), video = false, proporcao = b.width.toFloat() / b.height) } catch (_: Exception) { null }
                        }
                        handler.post { if (foto != null) feitas[cena.indice] = foto; proxima(k + 1) }
                    }.start()
                    return
                }
                proxima(k + 1)
            }
            try {
                val mi = MediaItem.Builder().setUri(m.uri).setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder().setStartPositionMs((ini * 1000).toLong()).setEndPositionMs(((ini + dura) * 1000).toLong()).build(),
                ).build()
                val efeitos = ImmutableList.of<Effect>(androidx.media3.effect.FrameDropEffect.createDefaultFrameDropEffect(30f), Presentation.createForHeight(if (m.proporcao > 1f) 720 else 1280))
                val t = Transformer.Builder(ctx).setVideoMimeType(MimeTypes.VIDEO_H264)
                    .setMaxDelayBetweenMuxerSamplesMs(600_000L)
                    .setAssetLoaderFactory(leitorDeVideo(ctx, soPrograma = true))
                    .setEncoderFactory(gravadorDeVideo(ctx, 7_000_000))
                    .addListener(object : Transformer.Listener {
                        override fun onCompleted(composition: Composition, exportResult: ExportResult) = seguir(Saidas.existe(destino))
                        override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) = seguir(false)
                    }).build()
                transformer = null
                t.start(EditedMediaItem.Builder(mi).setRemoveAudio(true).setEffects(Effects(ImmutableList.of(), efeitos)).build(), destino.path)
                cortando = t
                // cada pedaço tem o seu tempo máximo: um vídeo ruim não segura o modelo inteiro
                handler.postDelayed({ if (!acabou && cortando === t) { try { t.cancel() } catch (_: Exception) {}; seguir(false) } }, 30_000L)
            } catch (_: Exception) { seguir(false) }
        }
        proxima(0)
    }
    private var cortando: Transformer? = null

    private fun abs1(x: Double) = if (x < 0) -x else x

    private fun salvar(arq: File, modelo: Modelo) {
        try {
            val salvo = salvarVideoNaGaleria(ctx, arq, (modelo.duracao * 1000).toLong(), modelo.formato, "modelo")
            // risca este modelo da "primeira semana" do Início
            SemanaModelos.marcarFeito(ctx, modelo.id)
            handler.post { segurar(false); resultado = salvo; estado = "pronto"; progresso = 1f }
        } catch (e: Exception) {
            handler.post { falhar(e.message ?: "não foi possível salvar") }
        }
    }
}

/** Copia o vídeo pronto para a galeria (pasta Editando.ai) e põe no Histórico. */
fun salvarVideoNaGaleria(ctx: Context, arq: File, duracaoMs: Long, formato: String, estilo: String): VideoSalvo {
    val nome = "Editando.ai " + SimpleDateFormat("yyyy-MM-dd HH-mm-ss", Locale.US).format(Date()) + ".mp4"
    val uri: Uri = if (Build.VERSION.SDK_INT >= 29) {
        val cr = ctx.contentResolver
        val v = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, nome)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/Editando.ai")
            put(MediaStore.Video.Media.IS_PENDING, 1)
        }
        val u = cr.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, v) ?: throw IllegalStateException("sem espaço na galeria")
        try {
            cr.openOutputStream(u)!!.use { o -> arq.inputStream().use { it.copyTo(o) } }
        } catch (e: Exception) {
            try { cr.delete(u, null, null) } catch (_: Exception) {}
            arq.delete()
            throw e
        }
        v.clear(); v.put(MediaStore.Video.Media.IS_PENDING, 0)
        cr.update(u, v, null, null)
        u
    } else {
        val pasta = File(ctx.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "Editando.ai").apply { mkdirs() }
        val destino = File(pasta, nome)
        arq.copyTo(destino, overwrite = true)
        FileProvider.getUriForFile(ctx, ctx.packageName + ".arquivos", destino)
    }
    arq.delete()
    val salvo = VideoSalvo(uri.toString(), nome.removeSuffix(".mp4"), System.currentTimeMillis(), duracaoMs, formato, estilo)
    Historico.adicionar(ctx, salvo)
    return salvo
}

/** Camada transparente por cima de cada cena (textos, molduras, flashes, partículas). */
private class CamadaModelo(
    private val motor: Motor,
    private val cena: Int,
    private val telas: Array<Bitmap>,
    private val local: (Long) -> Double,
) : BitmapOverlay() {
    private var qual = 0
    override fun getBitmap(presentationTimeUs: Long): Bitmap {
        qual = 1 - qual
        val b = telas[qual]
        val c = Canvas(b)
        c.drawColor(0, PorterDuff.Mode.CLEAR)
        motor.desenharSobre(c, cena, local(presentationTimeUs))
        return b
    }
}
