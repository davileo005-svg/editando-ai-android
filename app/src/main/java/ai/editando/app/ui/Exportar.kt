package ai.editando.app.ui

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.view.WindowManager
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.Contrast
import androidx.media3.effect.GaussianBlurWithFrameOverlaid
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbAdjustment
import androidx.media3.effect.SpeedChangeEffect
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import ai.editando.app.Preferencias
import com.google.common.collect.ImmutableList
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

// ------------------------------------------------------------------ histórico

data class VideoSalvo(
    val uri: String,
    val nome: String,
    val data: Long,
    val duracaoMs: Long,
    val formato: String,
    val estilo: String,
)

object Historico {
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("historico", Context.MODE_PRIVATE)

    fun listar(ctx: Context): List<VideoSalvo> = try {
        val arr = JSONArray(prefs(ctx).getString("lista", "[]"))
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            VideoSalvo(
                o.getString("uri"), o.getString("nome"), o.getLong("data"),
                o.optLong("duracao"), o.optString("formato"), o.optString("estilo"),
            )
        }
    } catch (_: Exception) {
        emptyList()
    }

    private fun gravar(ctx: Context, lista: List<VideoSalvo>) {
        val arr = JSONArray()
        lista.forEach {
            arr.put(
                JSONObject()
                    .put("uri", it.uri).put("nome", it.nome).put("data", it.data)
                    .put("duracao", it.duracaoMs).put("formato", it.formato).put("estilo", it.estilo),
            )
        }
        prefs(ctx).edit().putString("lista", arr.toString()).apply()
    }

    fun adicionar(ctx: Context, v: VideoSalvo) = gravar(ctx, listOf(v) + listar(ctx))

    fun remover(ctx: Context, v: VideoSalvo) {
        try {
            ctx.contentResolver.delete(Uri.parse(v.uri), null, null)
        } catch (_: Exception) {
        }
        gravar(ctx, listar(ctx).filter { it.uri != v.uri })
    }
}

fun assistirVideo(ctx: Context, uri: String) {
    try {
        ctx.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(Uri.parse(uri), "video/mp4")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
        )
    } catch (_: Exception) {
    }
}

fun compartilharVideo(ctx: Context, uri: String) {
    val envio = Intent(Intent.ACTION_SEND)
        .setType("video/mp4")
        .putExtra(Intent.EXTRA_STREAM, Uri.parse(uri))
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    try {
        ctx.startActivity(Intent.createChooser(envio, "Compartilhar vídeo"))
    } catch (_: Exception) {
    }
}

// ------------------------------------------------------------------ motor

private fun tamanhoSaida(formato: String, base: Int): Pair<Int, Int> = when (formato) {
    "1:1" -> base to base
    "4:5" -> base to base * 5 / 4
    "16:9" -> base * 16 / 9 to base
    else -> base to base * 16 / 9
}

private fun efeitosDeCor(pr: Projeto): List<Effect> {
    val l = mutableListOf<Effect>()
    if (pr.corAuto) {
        l += Contrast(0.08f)
        l += HslAdjustment.Builder().adjustSaturation(8f).build()
    }
    val i = pr.intensidadeFiltro / 100f
    when (pr.filtro) {
        "vibrante" -> l += HslAdjustment.Builder().adjustSaturation(45f * i).build()
        "pb" -> l += HslAdjustment.Builder().adjustSaturation(-100f * i).build()
        "cinema" -> {
            l += HslAdjustment.Builder().adjustSaturation(-25f * i).build()
            l += Contrast(0.12f * i)
            l += RgbAdjustment.Builder().setRedScale(1f + 0.03f * i).setBlueScale(1f + 0.08f * i).build()
        }
        "quente" -> l += RgbAdjustment.Builder()
            .setRedScale(1f + 0.14f * i).setGreenScale(1f + 0.04f * i).setBlueScale(1f - 0.12f * i).build()
        "frio" -> l += RgbAdjustment.Builder()
            .setRedScale(1f - 0.10f * i).setBlueScale(1f + 0.16f * i).build()
    }
    return l
}

/** Título, chamada final, marca d'água e barras de cinema desenhados por cima do vídeo. */
private class Textos(pr: Projeto, private val w: Int, private val h: Int, private val duracaoUs: Long) : BitmapOverlay() {
    private val base: Bitmap
    private val comTitulo: Bitmap?
    private val comChamada: Bitmap?

    init {
        base = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(base)
        if (pr.estilo == "cinematografico") {
            val preto = Paint().apply { color = android.graphics.Color.BLACK }
            val barra = h * 0.08f
            c.drawRect(0f, 0f, w.toFloat(), barra, preto)
            c.drawRect(0f, h - barra, w.toFloat(), h.toFloat(), preto)
        }
        if (pr.marca && pr.textoMarca.isNotBlank()) {
            val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.argb(200, 255, 255, 255)
                textSize = w * 0.036f
                typeface = Typeface.DEFAULT_BOLD
                setShadowLayer(w * 0.006f, 0f, 0f, android.graphics.Color.argb(160, 0, 0, 0))
                textAlign = Paint.Align.RIGHT
            }
            val margem = w * 0.045f
            val y = if (pr.posicaoMarca == "cima") margem + tp.textSize + (if (pr.estilo == "cinematografico") h * 0.08f else 0f)
            else h - margem - (if (pr.estilo == "cinematografico") h * 0.08f else 0f)
            c.drawText(pr.textoMarca, w - margem, y, tp)
        }
        comTitulo = if (pr.titulo && pr.textoTitulo.isNotBlank())
            caixa(pr.textoTitulo.uppercase(), h * 0.14f, android.graphics.Color.argb(120, 0, 0, 0)) else null
        comChamada = if (pr.chamadaFinal && pr.textoChamada.isNotBlank())
            caixa(pr.textoChamada, h * 0.42f, android.graphics.Color.rgb(0x6F, 0x3F, 0xF5)) else null
    }

    private fun caixa(texto: String, topo: Float, fundo: Int): Bitmap {
        val b = base.copy(Bitmap.Config.ARGB_8888, true)
        val c = Canvas(b)
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = w * 0.062f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val largura = (w * 0.80f).toInt()
        val layout = StaticLayout.Builder.obtain(texto, 0, texto.length, tp, largura)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(3)
            .build()
        val pad = w * 0.035f
        val ret = RectF(w * 0.10f - pad, topo - pad, w * 0.90f + pad, topo + layout.height + pad)
        c.drawRoundRect(ret, w * 0.03f, w * 0.03f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fundo })
        c.save()
        c.translate(w * 0.10f, topo)
        layout.draw(c)
        c.restore()
        return b
    }

    override fun getBitmap(presentationTimeUs: Long): Bitmap {
        if (comTitulo != null && presentationTimeUs < 3_000_000L) return comTitulo
        if (comChamada != null && duracaoUs > 4_000_000L && presentationTimeUs > duracaoUs - 3_000_000L) return comChamada
        return base
    }
}

/** Cria um áudio do tamanho do vídeo com whoosh no título e whoosh + ding na chamada final. */
private fun gerarSons(ctx: Context, duracaoUs: Long, titulo: Boolean, chamada: Boolean, volume: Float): File? {
    val naChamada = chamada && duracaoUs > 4_000_000L
    if (!titulo && !naChamada) return null
    val taxa = 44100
    val total = (duracaoUs / 1_000_000.0 * taxa).toInt().coerceAtLeast(taxa)
    val som = DoubleArray(total)
    val rnd = java.util.Random(7)
    fun whoosh(inicio: Int) {
        val n = (taxa * 0.55).toInt()
        var lp = 0.0
        for (k in 0 until n) {
            val i = inicio + k
            if (i < 0 || i >= total) continue
            val t = k.toDouble() / n
            val corte = 0.015 + 0.3 * t
            lp += corte * (rnd.nextGaussian() - lp)
            val env = sin(PI * t).let { it * it }
            som[i] += lp / sqrt(corte) * env * 0.35
        }
    }
    fun ding(inicio: Int) {
        val n = (taxa * 0.6).toInt()
        for (k in 0 until n) {
            val i = inicio + k
            if (i >= total) break
            val t = k.toDouble() / taxa
            som[i] += (sin(2 * PI * 880 * t) + 0.5 * sin(2 * PI * 1320 * t)) * exp(-7 * t) * 0.3
        }
    }
    if (titulo) whoosh(0)
    if (naChamada) {
        val i = ((duracaoUs - 3_000_000L) / 1_000_000.0 * taxa).toInt()
        whoosh(i - (taxa * 0.3).toInt())
        ding(i)
    }
    val arq = File(ctx.cacheDir, "sons.wav")
    val bb = java.nio.ByteBuffer.allocate(44 + total * 2).order(java.nio.ByteOrder.LITTLE_ENDIAN)
    bb.put("RIFF".toByteArray()).putInt(36 + total * 2).put("WAVEfmt ".toByteArray())
    bb.putInt(16).putShort(1).putShort(1).putInt(taxa).putInt(taxa * 2).putShort(2).putShort(16)
    bb.put("data".toByteArray()).putInt(total * 2)
    for (v in som) bb.putShort((v * volume * 32767).coerceIn(-32767.0, 32767.0).toInt().toShort())
    arq.writeBytes(bb.array())
    return arq
}

class Exportacao(private val ctx: Context) {
    private var semSom = false
    var estado by mutableStateOf("preparando") // preparando, exportando, salvando, pronto, erro
    var progresso by mutableFloatStateOf(0f)
    var erro by mutableStateOf("")
    var resultado by mutableStateOf<VideoSalvo?>(null)

    private var transformer: Transformer? = null
    private val handler = Handler(Looper.getMainLooper())

    private val acompanhar = object : Runnable {
        override fun run() {
            val t = transformer ?: return
            val ph = ProgressHolder()
            if (t.getProgress(ph) == Transformer.PROGRESS_STATE_AVAILABLE) progresso = ph.progress / 100f
            if (estado == "exportando") handler.postDelayed(this, 300)
        }
    }

    fun iniciar(pr: Projeto, video: String, prefs: Preferencias) {
        try {
            comecar(pr, video, prefs)
        } catch (e: Exception) {
            estado = "erro"
            erro = e.message ?: e.javaClass.simpleName
        }
    }

    private fun comecar(pr: Projeto, video: String, prefs: Preferencias) {
        val uri = Uri.parse(video)
        var largura = 1080
        var altura = 1920
        var duracaoMs = 0L
        val r = MediaMetadataRetriever()
        try {
            r.setDataSource(ctx, uri)
            largura = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: largura
            altura = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: altura
            val rot = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            if (rot == 90 || rot == 270) largura = altura.also { altura = largura }
            duracaoMs = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } finally {
            r.release()
        }

        val velocidade = pr.velocidade.toFloatOrNull() ?: 1f
        val base = if (prefs.texto("resolucao", "1080") == "720") 720 else 1080
        val (ow, oh) = tamanhoSaida(pr.formato, base)

        val efeitos = mutableListOf<Effect>()
        if (velocidade != 1f) efeitos += SpeedChangeEffect(velocidade)
        val aOrigem = largura.toFloat() / altura
        val aSaida = ow.toFloat() / oh
        when {
            abs(aOrigem - aSaida) < 0.02f ->
                efeitos += Presentation.createForWidthAndHeight(ow, oh, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP)
            pr.fundoFormato == "preto" ->
                efeitos += Presentation.createForWidthAndHeight(ow, oh, Presentation.LAYOUT_SCALE_TO_FIT)
            else -> {
                // Fundo desfocado: o vídeo esticado e borrado atrás, o original inteiro na frente.
                efeitos += Presentation.createForWidthAndHeight(ow, oh, Presentation.LAYOUT_STRETCH_TO_FIT)
                efeitos += if (aOrigem > aSaida) GaussianBlurWithFrameOverlaid(25f, 1f, aSaida / aOrigem)
                else GaussianBlurWithFrameOverlaid(25f, aOrigem / aSaida, 1f)
            }
        }
        efeitos += efeitosDeCor(pr)
        val duracaoSaidaUs = (duracaoMs * 1000 / velocidade).toLong()
        efeitos += OverlayEffect(ImmutableList.of<androidx.media3.effect.TextureOverlay>(Textos(pr, ow, oh, duracaoSaidaUs)))

        val audio = mutableListOf<AudioProcessor>()
        if (velocidade != 1f) audio += SonicAudioProcessor().apply {
            setSpeed(velocidade)
            setPitch(1f)
        }

        val item = EditedMediaItem.Builder(MediaItem.fromUri(uri))
            .setEffects(Effects(audio, efeitos))
            .build()
        val sons = if (!pr.sfx || semSom) null else try {
            gerarSons(ctx, duracaoSaidaUs, pr.titulo && pr.textoTitulo.isNotBlank(), pr.chamadaFinal && pr.textoChamada.isNotBlank(), pr.volumeSfx / 100f)
        } catch (_: Exception) {
            null
        }
        val sequencias = mutableListOf(EditedMediaItemSequence(item))
        if (sons != null) sequencias += EditedMediaItemSequence(EditedMediaItem.Builder(MediaItem.fromUri(Uri.fromFile(sons))).build())
        val composicao = Composition.Builder(sequencias).apply {
            if (pr.corAuto && Build.VERSION.SDK_INT >= 29) setHdrMode(Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_OPEN_GL)
        }.build()

        val mbps = when (prefs.texto("qualidade_video", "normal")) {
            "alta", "maxima" -> 16
            "leve", "baixa" -> 6
            else -> 10
        } * (if (base == 720) 6 else 10) / 10
        val saida = File(ctx.cacheDir, "export_${System.currentTimeMillis()}.mp4")

        val t = Transformer.Builder(ctx)
            .setVideoMimeType(MimeTypes.VIDEO_H264)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .setEncoderFactory(
                DefaultEncoderFactory.Builder(ctx)
                    .setRequestedVideoEncoderSettings(
                        VideoEncoderSettings.Builder().setBitrate(mbps * 1_000_000).build(),
                    )
                    .build(),
            )
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    estado = "salvando"
                    progresso = 1f
                    Thread { guardar(saida, pr, duracaoSaidaUs / 1000, prefs.ligado("salvar_galeria", true)) }.start()
                }

                override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                    saida.delete()
                    if (sons != null && !semSom) {
                        // O aparelho não conseguiu misturar o efeito sonoro: exporta de novo sem ele.
                        semSom = true
                        handler.removeCallbacks(acompanhar)
                        handler.post { iniciar(pr, video, prefs) }
                        return
                    }
                    estado = "erro"
                    erro = exportException.message ?: "erro desconhecido"
                    saida.delete()
                }
            })
            .build()
        transformer = t
        estado = "exportando"
        t.start(composicao, saida.absolutePath)
        handler.post(acompanhar)
    }

    private fun guardar(arq: File, pr: Projeto, duracaoMs: Long, galeria: Boolean) {
        try {
            val nome = "Editando.ai " + SimpleDateFormat("yyyy-MM-dd HH-mm-ss", Locale.US).format(Date()) + ".mp4"
            val uri: Uri = if (galeria && Build.VERSION.SDK_INT >= 29) {
                val cr = ctx.contentResolver
                val v = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, nome)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/Editando.ai")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
                val u = cr.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, v)
                    ?: throw IllegalStateException("não foi possível criar o arquivo na galeria")
                cr.openOutputStream(u)!!.use { o -> arq.inputStream().use { it.copyTo(o) } }
                v.clear()
                v.put(MediaStore.Video.Media.IS_PENDING, 0)
                cr.update(u, v, null, null)
                u
            } else {
                val pasta = File(ctx.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "Editando.ai").apply { mkdirs() }
                val destino = File(pasta, nome)
                arq.copyTo(destino, overwrite = true)
                FileProvider.getUriForFile(ctx, ctx.packageName + ".arquivos", destino)
            }
            arq.delete()
            val salvo = VideoSalvo(uri.toString(), nome.removeSuffix(".mp4"), System.currentTimeMillis(), duracaoMs, pr.formato, pr.estilo)
            Historico.adicionar(ctx, salvo)
            handler.post {
                resultado = salvo
                estado = "pronto"
            }
        } catch (e: Exception) {
            handler.post {
                estado = "erro"
                erro = e.message ?: "não foi possível salvar"
            }
        }
    }

    fun cancelar() {
        handler.removeCallbacks(acompanhar)
        try {
            transformer?.cancel()
        } catch (_: Exception) {
        }
    }
}

// ------------------------------------------------------------------ tela

@Composable
fun DialogoExportar(prefs: Preferencias, projeto: Projeto, video: String, aoFechar: () -> Unit) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    val exp = remember { Exportacao(ctx.applicationContext) }

    LaunchedEffect(Unit) { exp.iniciar(projeto, video, prefs) }
    DisposableEffect(Unit) {
        val janela = (ctx as? Activity)?.window
        janela?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            janela?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (exp.estado == "exportando") exp.cancelar()
        }
    }

    val trabalhando = exp.estado == "preparando" || exp.estado == "exportando" || exp.estado == "salvando"

    AlertDialog(
        onDismissRequest = { if (!trabalhando) aoFechar() },
        title = {
            Text(
                when (exp.estado) {
                    "pronto" -> "Vídeo pronto!"
                    "erro" -> "Não deu para exportar"
                    "salvando" -> "Salvando..."
                    else -> "Exportando vídeo"
                },
            )
        },
        text = {
            Column(Modifier.fillMaxWidth()) {
                when (exp.estado) {
                    "pronto" -> Text(
                        if (prefs.ligado("salvar_galeria", true)) "Salvo na galeria, na pasta Editando.ai, e no Histórico."
                        else "Salvo no Histórico do app.",
                    )
                    "erro" -> Text("Motivo: ${exp.erro}\n\nTente de novo ou fale com o suporte no WhatsApp.")
                    else -> {
                        LinearProgressIndicator(
                            progress = { exp.progresso },
                            color = p.roxo,
                            trackColor = p.borda,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(10.dp))
                        Text("${(exp.progresso * 100).toInt()}%  •  Deixe o app aberto até terminar.")
                    }
                }
            }
        },
        confirmButton = {
            val salvo = exp.resultado
            if (exp.estado == "pronto" && salvo != null) {
                Row {
                    TextButton(onClick = { compartilharVideo(ctx, salvo.uri) }) { Text("Compartilhar", color = p.roxoTexto) }
                    TextButton(onClick = { assistirVideo(ctx, salvo.uri) }) { Text("Assistir", color = p.roxoTexto) }
                }
            }
        },
        dismissButton = {
            if (exp.estado == "exportando") {
                TextButton(onClick = { exp.cancelar(); aoFechar() }) { Text("Cancelar", color = p.textoSuave) }
            } else if (!trabalhando) {
                TextButton(onClick = aoFechar) { Text("Fechar", color = p.textoSuave) }
            }
        },
        containerColor = p.superficie,
        titleContentColor = p.texto,
        textContentColor = p.textoSuave,
    )
}
