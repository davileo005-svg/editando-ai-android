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
import ai.editando.app.Saidas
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

    private val handler = Handler(Looper.getMainLooper())
    private var transformer: Transformer? = null
    @Volatile private var cancelado = false
    private var tentativa = 0
    private var saidaAtual: File? = null
    private var refeito = false

    private val acompanhar = object : Runnable {
        override fun run() {
            val t = transformer ?: return
            val ph = ProgressHolder()
            if (t.getProgress(ph) == Transformer.PROGRESS_STATE_AVAILABLE) progresso = 0.1f + 0.88f * ph.progress / 100f
            if (estado == "exportando") handler.postDelayed(this, 300)
        }
    }

    fun cancelar() {
        cancelado = true
        handler.removeCallbacks(acompanhar)
        try { transformer?.cancel() } catch (_: Exception) {}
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
        tentativa = 0
        refeito = false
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
        estado = "erro"
        erro = m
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
        try {
            val base = if (tentativa > 0) 720 else baseIn
            val (w, h) = tamanhoModelo(modelo.formato, base)
            val motor = Motor(modelo, emptyMap(), idioma, w, h, fonte, mudancas.textos, mudancas.extras, mudancas.recortes)
            motor.fotoDoGrupo = { g, _, _ -> coladas[g] }
            val itens = modelo.cenas.mapIndexed { i, cena ->
                val m = if (cena.colagem) MidiaEscolhida(Uri.fromFile(preto), false, proporcao = w.toFloat() / h) else midias[cena.grupoReal] ?: midias.values.first()
                val inicioSaida = motor.inicio(i)
                val relogio = RelogioTrecho((inicioSaida * 1_000_000).toLong())
                fun local(ts: Long): Double = relogio.us(ts) / 1_000_000.0 - inicioSaida
                val efeitos = mutableListOf<Effect>()
                val mi: MediaItem
                if (m.video) {
                    // trecho do vídeo: dur * velocidade; se o vídeo for curto, desacelera para caber
                    var vel = cena.vel.toDouble()
                    val disponivel = max(0.1, m.duracaoS - m.inicioS)
                    if (cena.dur * vel > disponivel) vel = max(0.25, disponivel / cena.dur)
                    val ini = if (cena.dur * vel > disponivel) 0.0 else m.inicioS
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
                efeitos += OverlayEffect(ImmutableList.of<TextureOverlay>(CamadaModelo(motor, i, w, h) { ts -> local(ts).coerceIn(0.0, cena.dur - 1e-3) }))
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
                .setMaxDelayBetweenMuxerSamplesMs(60_000L)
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
                        if (!cancelado && tentativa == 0) {
                            tentativa = 1          // tenta de novo mais leve (720p)
                            handler.postDelayed({ if (!cancelado) montar(modelo, midias, coladas, preto, mudancas, musica, idioma, baseIn, fonte) }, 1200)
                            return
                        }
                        if (!cancelado) falhar(motivoSimples(exportException))
                    }
                })
                .build()
            transformer = t
            estado = "exportando"
            t.start(composicao, saida.absolutePath)
            handler.removeCallbacks(acompanhar)
            handler.postDelayed(acompanhar, 300)
        } catch (e: Exception) {
            falhar(e.message ?: e.javaClass.simpleName)
        }
    }

    private fun abs1(x: Double) = if (x < 0) -x else x

    private fun salvar(arq: File, modelo: Modelo) {
        try {
            val salvo = salvarVideoNaGaleria(ctx, arq, (modelo.duracao * 1000).toLong(), modelo.formato, "modelo")
            // risca este modelo da "primeira semana" do Início
            SemanaModelos.marcarFeito(ctx, modelo.id)
            handler.post { resultado = salvo; estado = "pronto"; progresso = 1f }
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
    w: Int,
    h: Int,
    private val local: (Long) -> Double,
) : BitmapOverlay() {
    private val telas = arrayOf(Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888), Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888))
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
