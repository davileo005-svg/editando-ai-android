package ai.editando.app.ui

import ai.editando.app.tr

import android.Manifest
import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.content.FileProvider
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.effect.Contrast
import androidx.media3.effect.FrameDropEffect
import androidx.media3.effect.GaussianBlurWithFrameOverlaid
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbAdjustment
import androidx.media3.effect.RgbMatrix
import androidx.media3.effect.SpeedChangeEffect
import androidx.media3.effect.TextureOverlay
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
import ai.editando.app.Audio
import ai.editando.app.Mixagem
import ai.editando.app.Preferencias
import ai.editando.app.Saidas
import ai.editando.app.ProcessadorVoz
import ai.editando.app.VozDsp
import ai.editando.app.CorDsp
import ai.editando.app.R
import ai.editando.app.Whisper
import com.google.common.collect.ImmutableList
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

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
        ctx.startActivity(Intent.createChooser(envio, tr("Compartilhar vídeo")))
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

/** Saturação multiplicativa: cinza continua cinza (a do Media3 somava cor em tudo e deixava a parede roxa). */
private class Saturacao(s: Float) : RgbMatrix {
    private val m: FloatArray
    init {
        val r = 0.2126f * (1f - s)
        val g = 0.7152f * (1f - s)
        val b = 0.0722f * (1f - s)
        m = floatArrayOf(
            r + s, r, r, 0f,
            g, g + s, g, 0f,
            b, b, b + s, 0f,
            0f, 0f, 0f, 1f,
        )
    }
    override fun getMatrix(presentationTimeUs: Long, useHdr: Boolean) = m
}

private fun efeitosDeCor(pr: Projeto, balanco: FloatArray?): List<Effect> {
    val l = mutableListOf<Effect>()
    if (pr.corAuto) {
        // Tira o tom que a luz deu ao vídeo (ex.: lilás de LED) antes de qualquer filtro.
        if (balanco != null) l += RgbAdjustment.Builder().setRedScale(balanco[0]).setGreenScale(balanco[1]).setBlueScale(balanco[2]).build()
        l += Contrast(0.03f)
        l += Saturacao(1.03f)
    }
    val i = pr.intensidadeFiltro / 100f
    when (pr.filtro) {
        "vibrante" -> l += Saturacao(1f + 0.15f * i)
        "pb" -> l += Saturacao(1f - i)
        "cinema" -> {
            l += Saturacao(1f - 0.18f * i)
            l += Contrast(0.06f * i)
            l += RgbAdjustment.Builder().setRedScale(1f + 0.02f * i).setGreenScale(1f + 0.01f * i).setBlueScale(1f - 0.02f * i).build()
        }
        "quente" -> l += RgbAdjustment.Builder()
            .setRedScale(1f + 0.06f * i).setGreenScale(1f + 0.02f * i).setBlueScale(1f - 0.05f * i).build()
        "frio" -> l += RgbAdjustment.Builder()
            .setRedScale(1f - 0.04f * i).setGreenScale(1f + 0.01f * i).setBlueScale(1f + 0.06f * i).build()
    }
    return l
}

/** Só liga a conversão de HDR quando o vídeo é HDR de verdade (iPhone etc.). */
private fun ehHdr(ctx: Context, uri: Uri): Boolean = try {
    val ex = android.media.MediaExtractor()
    try {
        ex.setDataSource(ctx, uri, null)
        (0 until ex.trackCount).any { k ->
            val f = ex.getTrackFormat(k)
            val mime = f.getString(android.media.MediaFormat.KEY_MIME) ?: ""
            mime.startsWith("video/") && f.containsKey(android.media.MediaFormat.KEY_COLOR_TRANSFER) &&
                f.getInteger(android.media.MediaFormat.KEY_COLOR_TRANSFER).let {
                    it == android.media.MediaFormat.COLOR_TRANSFER_ST2084 || it == android.media.MediaFormat.COLOR_TRANSFER_HLG
                }
        }
    } finally { ex.release() }
} catch (e: Exception) { false }

class Exportacao(private val ctx: Context) {
    // preparando, baixando, transcrevendo, exportando, salvando, pronto, erro, espaco
    var estado by mutableStateOf("preparando")
    var etapa by mutableStateOf(tr("Preparando"))
    var progresso by mutableFloatStateOf(0f)
    var erro by mutableStateOf("")
    var relatorio by mutableStateOf("")
    private var resumo = ""
    var resultado by mutableStateOf<VideoSalvo?>(null)
    // vídeo original desta exportação (para guardar o projeto e reeditar pelo Histórico)
    @Volatile private var videoOriginal = ""
    @Volatile private var duracaoOriginalMs = 0L
    val trabalhando get() = estado != "pronto" && estado != "erro" && estado != "espaco"
    // preenchido quando o celular não tem espaço para este vídeo (estado "espaco")
    var falta by mutableStateOf<Saidas.Falta?>(null)

    private var transformer: Transformer? = null
    private val handler = Handler(Looper.getMainLooper())
    @Volatile private var cancelado = false
    private var iniciado = false

    // Vigia: se a exportação ficar parada, tenta de novo em modo compatível (sem desfoque e sem HDR).
    private var seguro = false
    private var ultimoProgresso = -1f
    private var ultimoAvanco = 0L
    private var preparoAtual: Preparo? = null
    private var projetoAtual: Projeto? = null
    private var prefsAtual: Preferencias? = null
    // Vídeo que está sendo montado agora, e se já refizemos por ele ter sumido do aparelho.
    private var saidaAtual: File? = null
    private var refeito = false

    private fun travou() {
        val p = preparoAtual ?: return
        val pr = projetoAtual ?: return
        val prefs = prefsAtual ?: return
        try {
            transformer?.cancel()
        } catch (_: Exception) {
        }
        saidaAtual?.delete()
        if (!seguro) {
            seguro = true
            montar(pr, prefs, p)
            etapa = tr("Exportando em modo compatível")
        } else {
            falhar(tr("a exportação travou neste aparelho. Tente de novo ou use um vídeo mais leve."))
        }
    }

    private class Preparo(
        val uri: Uri,
        val largura: Int,
        val altura: Int,
        val plano: Plano,
        val frases: List<Frase>,
        val destaques: List<Destaque>,
        val titulo: String,
        val ganho: Float,
        val piso: Float,
        val sons: File?,
        val balanco: FloatArray?,
        val vozNaFaixa: Boolean,
        val rosto: TrilhaRosto? = null,
    ) {
        fun semSons() = Preparo(uri, largura, altura, plano, frases, destaques, titulo, ganho, piso, null, balanco, false, rosto)
    }

    private val acompanhar = object : Runnable {
        override fun run() {
            when (estado) {
                "exportando" -> transformer?.let { t ->
                    val ph = ProgressHolder()
                    if (t.getProgress(ph) == Transformer.PROGRESS_STATE_AVAILABLE) progresso = ph.progress / 100f
                    val agora = android.os.SystemClock.elapsedRealtime()
                    if (progresso > ultimoProgresso + 0.001f) {
                        ultimoProgresso = progresso
                        ultimoAvanco = agora
                    } else if (agora - ultimoAvanco > 75_000) {
                        travou()
                    }
                }
                "transcrevendo" -> progresso = Whisper.progresso() / 100f
            }
            if (trabalhando) handler.postDelayed(this, 300)
        }
    }

    private fun mudar(texto: String, novo: String = "preparando", p: Float = 0f) {
        handler.post {
            etapa = texto
            estado = novo
            progresso = p
        }
    }

    private fun falhar(motivo: String, e: Throwable? = null) {
        val livre = Saidas.livreMB(ctx)
        estado = "erro"
        erro = if (livre in 0L..300L) tr("o celular está quase sem espaço. Apague alguns arquivos e tente de novo.") else motivo
        relatorio = try {
            ai.editando.app.Erros.registrar(ctx, tr("Falha ao exportar"), tr("Motivo: {0}\n{1}", motivo, resumo) + "\nEspaço livre: $livre MB", e)
        } catch (_: Throwable) {
            motivo
        }
    }

    private fun resolucaoBase(prefs: Preferencias) = when (prefs.texto("resolucao", "1080")) {
        "720" -> 720
        "1440" -> 1440
        else -> 1080
    }

    private fun taxaMbps(prefs: Preferencias) = when (prefs.texto("qualidade_video", "normal")) {
        "alta", "maxima" -> 16
        "leve", "baixa" -> 6
        else -> 10
    } * (when (resolucaoBase(prefs)) { 720 -> 6; 1440 -> 16; else -> 10 }) / 10

    private fun conferirEspaco(pr: Projeto, video: String, prefs: Preferencias): Saidas.Falta? = try {
        val segundos = ai.editando.app.modelos.duracaoVideo(ctx, Uri.parse(video)) / (pr.velocidade.toDoubleOrNull() ?: 1.0)
        Saidas.faltaEspaco(ctx, segundos, taxaMbps(prefs))
    } catch (_: Exception) {
        null
    }

    /** [mesmoAssim]: a pessoa viu o aviso de pouco espaço e quis tentar. */
    fun iniciar(pr: Projeto, video: String, prefs: Preferencias, mesmoAssim: Boolean = false) {
        if (iniciado) return
        iniciado = true
        falta = null
        estado = "preparando"
        resumo = tr("Estilo: {0} · Filtro: {1} · Música: {2} · Efeitos: {3} · Gráficos: {4}", pr.estilo, pr.filtro, pr.musica, pr.sfx, pr.graficos) +
            tr(" · Motion: {0} · Legenda: {1} · Rosto: {2}/{3}/{4}", pr.motion, pr.visualLegenda, pr.seguirRosto, pr.fundoFormato, pr.quemSeguir)
        handler.removeCallbacks(acompanhar)
        handler.post(acompanhar)
        Thread {
            try {
                val semEspaco = if (mesmoAssim) null else conferirEspaco(pr, video, prefs)
                if (semEspaco != null) {
                    handler.post {
                        falta = semEspaco
                        estado = "espaco"
                        iniciado = false
                    }
                    return@Thread
                }
                val p = preparar(pr, video, prefs)
                if (!cancelado) handler.post { montar(pr, prefs, p) }
            } catch (e: Throwable) {
                if (!cancelado) handler.post { falhar(e.message ?: e.javaClass.simpleName, e) }
            }
        }.start()
    }

    private fun preparar(pr: Projeto, video: String, prefs: Preferencias): Preparo {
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
            videoOriginal = video
            duracaoOriginalMs = duracaoMs
        } finally {
            r.release()
        }
        val velocidade = pr.velocidade.toFloatOrNull() ?: 1f
        val usaTexto = pr.legendas || pr.cortarPausas || pr.tirarMuletas || pr.tirarRepeticoes || pr.zoom ||
            pr.graficos || pr.motion || (pr.titulo && pr.textoTitulo.isBlank()) || (pr.sfx && (pr.sfxTransicoes || pr.sfxCliques))
        val usaAudio = usaTexto || pr.nivelarVolume || pr.reduzirRuido || pr.removerEco || (pr.musica && pr.abaixarMusica)

        mudar(tr("Lendo o áudio do vídeo"))
        // O áudio lido fica guardado no projeto: a próxima exportação do mesmo vídeo não lê de novo.
        val guardado = pr.cacheAudio
        val audio = if (!usaAudio) FloatArray(0)
        else if (guardado != null && guardado.first == video) guardado.second
        else Audio.deUri(ctx, uri, 16000).also { pr.cacheAudio = video to it }
        var palavras = emptyList<Whisper.Palavra>()
        val jaReconhecido = pr.palavras
        if (usaTexto && pr.videoTranscrito == video && jaReconhecido != null) {
            mudar(tr("Usando a fala já reconhecida (com as suas correções)"))
            palavras = jaReconhecido
        } else if (usaTexto && audio.size > 8000) {
            palavras = Whisper.transcreverPalavras(
                ctx, audio, prefs.texto("idioma", ai.editando.app.Idioma.atual), true,
                aoBaixar = { mudar(tr("Baixando o reconhecimento de voz (só na primeira vez)"), "baixando", it) },
                aoComecar = { mudar(tr("Reconhecendo a fala"), "transcrevendo") },
                corrigir = prefs.ligado("leg_corrigir", true),
            )
            // Guarda no projeto: "Arrumar a edição" e a próxima exportação usam sem reconhecer de novo.
            val reconhecidas = palavras
            if (reconhecidas.isNotEmpty()) handler.post {
                pr.palavras = reconhecidas
                pr.videoTranscrito = video
            }
        }
        if (cancelado) throw InterruptedException("cancelado")

        // fonte escolhida para a legenda (baixa se ainda não tiver)
        if (pr.fonteLegenda != "padrao") FontesLegenda.baixar(ctx, pr.fonteLegenda)
        if (pr.titulo && pr.configTitulo.fonte != "padrao") FontesLegenda.baixar(ctx, pr.configTitulo.fonte)
        if (pr.chamadaFinal && pr.configChamada.fonte != "padrao") FontesLegenda.baixar(ctx, pr.configChamada.fonte)
        mudar(tr("Montando cortes, legendas e efeitos"))
        val (plano, mantidas) = Analise.planejar(palavras, duracaoMs / 1000.0, pr, velocidade)
        val frases = Analise.frases(mantidas, plano, estiloDasFrases(pr))
        val destaques = Analise.destaques(frases, pr)
        val cenas = Motion.roteiro(frases, pr, plano.duracaoSaida)
        val titulo = if (!pr.titulo) "" else pr.textoTitulo.ifBlank {
            mantidas.take(6).joinToString(" ") { it.texto.trim() }.trimEnd('.', ',', '!', '?')
        }
        val ganho = if (pr.nivelarVolume && audio.isNotEmpty()) Audio.ganhoNivelar(audio, 16000) else 1f
        val piso = if (audio.isNotEmpty()) Audio.pisoRuido(audio, 16000) else 0.005f
        mudar(tr("Tratando o áudio"))
        var vozNaFaixa = false
        val sons = try {
            montarSons(pr, plano, frases, destaques, titulo, uri, ganho, piso, velocidade, cenas) { vozNaFaixa = it }
        } catch (_: Throwable) {
            vozNaFaixa = false
            null
        }
        val balancoGuardado = pr.cacheBalanco
        val balanco = if (!pr.corAuto) null
        else if (balancoGuardado != null && balancoGuardado.first == video) balancoGuardado.second
        else medirBalanco(uri, duracaoMs).also { pr.cacheBalanco = video to it }
        // Câmera que segue o rosto (zoom no rosto e reenquadramento do vídeo deitado)
        val rosto = if (pr.seguirRosto || pr.fundoFormato == "rosto") {
            try {
                val rostoGuardado = pr.cacheRosto
                val amostras = if (rostoGuardado != null && rostoGuardado.first == video) rostoGuardado.second
                else {
                    mudar(tr("Encontrando o seu rosto no vídeo"), "preparando", 0f)
                    Rosto.amostrar(ctx, uri, duracaoMs, { progresso = it }, { cancelado }).also { pr.cacheRosto = video to it }
                }
                amostras?.let { Rosto.trilha(it, plano, pr.quemSeguir, pr.nivelRosto) }
            } catch (_: Throwable) {
                null
            }
        } else null
        if (cancelado) throw InterruptedException("cancelado")
        return Preparo(uri, largura, altura, plano, frases, destaques, titulo, ganho, piso, sons, balanco, vozNaFaixa && sons != null, rosto)
    }

    /** Efeitos sonoros e música numa faixa só, do tamanho do vídeo final. */
    /** Olha 5 quadros do vídeo e mede o tom da luz para o balanço de branco. */
    private fun medirBalanco(uri: Uri, duracaoMs: Long): FloatArray? = try {
        val r = MediaMetadataRetriever()
        try {
            r.setDataSource(ctx, uri)
            val todos = ArrayList<Int>()
            for (k in 1..5) {
                val t = duracaoMs * 1000L * k / 6
                val q = r.getFrameAtTime(t, MediaMetadataRetriever.OPTION_CLOSEST_SYNC) ?: continue
                val p = android.graphics.Bitmap.createScaledBitmap(q, 64, (64f * q.height / q.width).toInt().coerceAtLeast(16), true)
                val px = IntArray(p.width * p.height)
                p.getPixels(px, 0, p.width, 0, 0, p.width, p.height)
                px.forEach { todos += it }
                if (p !== q) p.recycle()
                q.recycle()
            }
            if (todos.isEmpty()) null else CorDsp.balanco(todos.toIntArray())
        } finally {
            r.release()
        }
    } catch (_: Throwable) {
        null
    }

    /** Voz, efeitos sonoros e música numa faixa só, já cortada e acelerada, do tamanho do vídeo final. */
    private fun montarSons(
        pr: Projeto, plano: Plano, frases: List<Frase>, destaques: List<Destaque>, titulo: String,
        uri: Uri, ganho: Float, piso: Float, velocidade: Float, cenas: List<Cena>, temVoz: (Boolean) -> Unit,
    ): File? {
        val taxa = 44100
        val dur = plano.duracaoSaida
        val mix = Mixagem(taxa, dur)
        // A voz é tratada aqui, amostra por amostra: transição suave nos cortes, limpeza,
        // aceleração sem mudar o tom e limitador no final (sem fritar, sem estalar).
        val bruto = try { Audio.deUri(ctx, uri, taxa) } catch (_: Exception) { FloatArray(0) }
        if (bruto.size > taxa / 10) {
            val tr = plano.trechos
            val voz = VozDsp.juntar(
                bruto, taxa, DoubleArray(tr.size) { tr[it].inicio }, DoubleArray(tr.size) { tr[it].fim },
            )
            VozDsp.processar(voz, taxa, ganho, piso, pr.melhorarVoz, pr.reduzirRuido, pr.removerEco)
            mix.somar(VozDsp.esticar(voz, taxa, velocidade), 0.0, 1f)
            temVoz(true)
        }
        if (pr.sfx) {
            val vol = pr.volumeSfx / 100f * 0.9f
            val cache = HashMap<String, FloatArray>()
            fun som(n: String) = cache.getOrPut(n) {
                try {
                    Audio.deAsset(ctx, "sfx/" + n + ".ogg", taxa)
                } catch (_: Exception) {
                    FloatArray(0)
                }
            }
            if (titulo.isNotBlank()) {
                mix.somar(som("swoosh1"), 0.0, vol)
                mix.somar(som("digitar"), 0.15, vol * 0.7f)
            }
            if (pr.chamadaFinal && pr.textoChamada.isNotBlank() && dur > 4) {
                mix.somar(som("riser"), dur - 3.8, vol * 0.6f)
                mix.somar(som("ding1"), dur - 3.0, vol)
            }
            if (pr.sfxTransicoes) {
                val sons = listOf("whoosh1", "swoosh2", "whoosh2", "swoosh1")
                var ultimo = -10.0
                var k = 0
                for (i in 1 until frases.size) {
                    val t = frases[i].inicio
                    if (i % 2 == 0 && t - ultimo >= 2.5 && t > 3.2) {
                        mix.somar(som(sons[k % sons.size]), maxOf(0.0, t - 0.12), vol * 0.55f)
                        ultimo = t
                        k++
                    }
                }
            }
            if (pr.sfxImpacto) for (d in destaques) mix.somar(som("impacto"), d.inicio, vol * 0.6f)
            // Sons das animações da fala
            for (m in cenas) {
                val t0 = maxOf(0.0, m.inicio - 0.06)
                when (m.tipo) {
                    "numero" -> {
                        mix.somar(som("digitar"), t0, vol * 0.5f)
                        mix.somar(som("ding1"), m.inicio + 0.8, vol * 0.6f)
                    }
                    "comparacao" -> {
                        mix.somar(som("impacto"), t0, vol * 0.5f)
                        mix.somar(som("impacto"), m.inicio + 0.45, vol * 0.5f)
                    }
                    "dinheiro" -> {
                        mix.somar(som("swoosh1"), t0, vol * 0.55f)
                        mix.somar(som("ding1"), m.inicio + 0.3, vol * 0.5f)
                    }
                    "impacto" -> mix.somar(som("impacto"), t0, vol * 0.7f)
                    "cartao" -> mix.somar(som("swoosh2"), t0, vol * 0.55f)
                    else -> mix.somar(som("whoosh1"), t0, vol * 0.5f)
                }
            }
            if (pr.sfxCliques) {
                var ultimo = -10.0
                for (f in frases) for (p in f.palavras) {
                    if (p.forte && p.inicio - ultimo > 1.5) {
                        mix.somar(som("clique"), p.inicio, vol * 0.6f)
                        ultimo = p.inicio
                    }
                }
            }
        }
        if (pr.musica) {
            mudar(tr("Baixando a música"))
            val arq = Musicas.obter(ctx, pr)
            if (arq != null) {
                mudar(tr("Preparando a música"))
                val m = Audio.deArquivo(arq, taxa)
                mix.musica(m, pr.volumeMusica / 100f * 0.6f, frases.map { it.inicio to it.fim }, pr.abaixarMusica)
            }
        }
        if (!mix.usado) return null
        val f = File(Saidas.pasta(ctx), "sons.wav")
        mix.salvarWav(f)
        return f
    }

    private fun montar(pr: Projeto, prefs: Preferencias, p: Preparo) {
        preparoAtual = p
        projetoAtual = pr
        prefsAtual = prefs
        ultimoProgresso = -1f
        ultimoAvanco = android.os.SystemClock.elapsedRealtime()
        try {
            val velocidade = pr.velocidade.toFloatOrNull() ?: 1f
            val base = resolucaoBase(prefs)
            val (ow, oh) = tamanhoSaida(pr.formato, base)
            val cenas = Motion.roteiro(p.frases, pr, p.plano.duracaoSaida)
            val desenhista = Desenhista(pr, ow, oh, p.plano.duracaoSaida, p.frases, p.destaques, p.titulo, cenas, leve = seguro)
            val fps = prefs.texto("fps", "30").toFloatOrNull()
            val aOrigem = p.largura.toFloat() / p.altura
            val aSaida = ow.toFloat() / oh
            // Reenquadrar seguindo o rosto: corta as sobras e arrasta a imagem junto com a pessoa.
            val seguir = p.rosto != null && pr.fundoFormato == "rosto" && !seguro && abs(aOrigem - aSaida) >= 0.02f
            val fx = if (seguir) minOf(1f, aSaida / aOrigem) else 1f
            val fy = if (seguir) minOf(1f, aOrigem / aSaida) else 1f
            val zoom = criarZoom(pr, p.frases, p.destaques, if (pr.seguirRosto) p.rosto else null, fx, fy)

            fun video(inicioSaida: Double): List<Effect> {
                val relogio = RelogioTrecho((inicioSaida * 1_000_000).toLong())
                val e = mutableListOf<Effect>()
                if (velocidade != 1f) e += SpeedChangeEffect(velocidade)
                if (fps != null && fps < 50f) e += FrameDropEffect.createDefaultFrameDropEffect(fps)
                when {
                    abs(aOrigem - aSaida) < 0.02f ->
                        e += Presentation.createForWidthAndHeight(ow, oh, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP)
                    seguir && p.rosto != null -> {
                        e += comRelogio(Rosto.enquadramento(p.rosto, fx, fy), relogio)
                        e += Presentation.createForWidthAndHeight(ow, oh, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP)
                    }
                    pr.fundoFormato == "preto" || seguro ->
                        e += Presentation.createForWidthAndHeight(ow, oh, Presentation.LAYOUT_SCALE_TO_FIT)
                    else -> {
                        // Fundo desfocado: o vídeo esticado e borrado atrás, o original inteiro na frente.
                        e += Presentation.createForWidthAndHeight(ow, oh, Presentation.LAYOUT_STRETCH_TO_FIT)
                        e += if (aOrigem > aSaida) GaussianBlurWithFrameOverlaid(25f, 1f, aSaida / aOrigem)
                        else GaussianBlurWithFrameOverlaid(25f, aOrigem / aSaida, 1f)
                    }
                }
                if (zoom != null) e += comRelogio(zoom, relogio)
                e += efeitosDeCor(pr, p.balanco)
                e += OverlayEffect(ImmutableList.of<TextureOverlay>(CamadaVideo(desenhista, relogio)))
                return e
            }

            fun audio(durS: Double): List<AudioProcessor> {
                val a = mutableListOf<AudioProcessor>()
                if (p.vozNaFaixa) return a
                // Sempre passa pelo processador: ele faz o fade curtinho nos cortes (sem estalo).
                a += ProcessadorVoz(p.ganho, p.piso, pr.melhorarVoz, pr.reduzirRuido, pr.removerEco, durS)
                if (velocidade != 1f) a += SonicAudioProcessor().apply {
                    setSpeed(velocidade)
                    setPitch(1f)
                }
                return a
            }

            val trechos = p.plano.trechos
            val itens = trechos.map { tr ->
                val mi = if (trechos.size == 1 && tr.inicio < 0.05) {
                    MediaItem.fromUri(p.uri)
                } else {
                    MediaItem.Builder()
                        .setUri(p.uri)
                        .setClippingConfiguration(
                            MediaItem.ClippingConfiguration.Builder()
                                .setStartPositionMs((tr.inicio * 1000).toLong())
                                .setEndPositionMs((tr.fim * 1000).toLong())
                                .build(),
                        )
                        .build()
                }
                EditedMediaItem.Builder(mi).setRemoveAudio(p.vozNaFaixa).setEffects(Effects(audio(tr.fim - tr.inicio), video(p.plano.paraSaida(tr.inicio)))).build()
            }
            val sequencias = mutableListOf(EditedMediaItemSequence(itens))
            p.sons?.let {
                sequencias += EditedMediaItemSequence(EditedMediaItem.Builder(MediaItem.fromUri(Uri.fromFile(it))).build())
            }
            val composicao = Composition.Builder(sequencias).apply {
                if (!seguro && Build.VERSION.SDK_INT >= 29 && ehHdr(ctx, p.uri)) setHdrMode(Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_OPEN_GL)
            }.build()

            val mbps = taxaMbps(prefs)
            val saida = Saidas.nova(ctx, "export")
            saidaAtual = saida

            val t = Transformer.Builder(ctx)
                // Celular mais fraco pode demorar entre um quadro e outro com as animações:
                // o vigia do próprio app (75 s parado) cuida dos travamentos de verdade.
                .setMaxDelayBetweenMuxerSamplesMs(60_000L)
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
                        etapa = tr("Salvando")
                        progresso = 1f
                        Thread {
                            if (Saidas.existe(saida)) guardar(saida, pr, (p.plano.duracaoSaida * 1000).toLong(), prefs)
                            else handler.post { sumiu(pr, prefs, p) }
                        }.start()
                    }

                    override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                        saida.delete()
                        if (!seguro && !cancelado) {
                            // 1ª tentativa falhou: exporta de novo em modo compatível
                            // (animações mais leves, sem corte seguindo o rosto, sem desfoque e sem HDR).
                            seguro = true
                            etapa = tr("Exportando em modo compatível")
                            montar(pr, prefs, p)
                            return
                        }
                        if (p.sons != null && !cancelado) {
                            // O aparelho não conseguiu misturar os sons: exporta de novo sem eles.
                            montar(pr, prefs, p.semSons())
                            return
                        }
                        falhar(exportException.message ?: tr("erro desconhecido"), exportException)
                    }
                })
                .build()
            transformer = t
            etapa = tr("Exportando o vídeo")
            estado = "exportando"
            progresso = 0f
            t.start(composicao, saida.absolutePath)
        } catch (e: Exception) {
            falhar(e.message ?: e.javaClass.simpleName, e)
        }
    }

    /** O vídeo ficou pronto, mas o arquivo não está mais no aparelho: monta de novo uma vez, sozinho. */
    private fun sumiu(pr: Projeto, prefs: Preferencias, p: Preparo) {
        if (cancelado) return
        if (refeito) {
            falhar(tr("não foi possível salvar"), java.io.FileNotFoundException("o arquivo exportado sumiu duas vezes"))
            return
        }
        refeito = true
        val somSumiu = p.sons != null && !Saidas.existe(p.sons)
        montar(pr, prefs, if (somSumiu) p.semSons() else p)
    }

    private fun guardar(arq: File, pr: Projeto, duracaoMs: Long, prefs: Preferencias) {
        var incompleto: Uri? = null // item criado na galeria que ainda não recebeu o vídeo inteiro
        try {
            val galeria = prefs.ligado("salvar_galeria", true)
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
                    ?: throw IllegalStateException(tr("não foi possível criar o arquivo na galeria"))
                incompleto = u
                cr.openOutputStream(u)!!.use { o -> arq.inputStream().use { it.copyTo(o) } }
                v.clear()
                v.put(MediaStore.Video.Media.IS_PENDING, 0)
                cr.update(u, v, null, null)
                incompleto = null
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
            // guarda o projeto para dar para reeditar pelo Histórico
            ProjetosSalvos.salvar(ctx, salvo.uri, pr, videoOriginal, duracaoOriginalMs)
            avisar(prefs)
            handler.post {
                resultado = salvo
                estado = "pronto"
            }
        } catch (e: Exception) {
            try {
                incompleto?.let { ctx.contentResolver.delete(it, null, null) }
            } catch (_: Exception) {
            }
            arq.delete()
            handler.post { falhar(e.message ?: tr("não foi possível salvar"), e) }
        }
    }

    /** Notificação de vídeo pronto (se a pessoa deixou ligado nos Ajustes). */
    private fun avisar(prefs: Preferencias) {
        try {
            if (!prefs.ligado("notif_pronto", true)) return
            if (Build.VERSION.SDK_INT >= 33 &&
                ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) return
            val nm = ctx.getSystemService(NotificationManager::class.java)
            if (Build.VERSION.SDK_INT >= 26) {
                nm.createNotificationChannel(NotificationChannel("pronto", "Vídeo pronto", NotificationManager.IMPORTANCE_DEFAULT))
            }
            val abrir = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)?.let {
                PendingIntent.getActivity(ctx, 0, it, PendingIntent.FLAG_IMMUTABLE)
            }
            val n = NotificationCompat.Builder(ctx, "pronto")
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(tr("Seu vídeo está pronto"))
                .setContentText(tr("Ele está na galeria e no Histórico do Editando.ai."))
                .setContentIntent(abrir)
                .setAutoCancel(true)
                .build()
            nm.notify(1, n)
        } catch (_: Exception) {
        }
    }

    fun cancelar() {
        cancelado = true
        handler.removeCallbacks(acompanhar)
        try {
            Whisper.cancelar()
        } catch (_: Throwable) {
        }
        try {
            transformer?.cancel()
        } catch (_: Exception) {
        }
        if (estado != "salvando") saidaAtual?.delete()
    }
}

// ------------------------------------------------------------------ tela

@Composable
fun DialogoExportar(
    prefs: Preferencias,
    projeto: Projeto,
    video: String,
    aoArrumar: () -> Unit = {},
    aoFechar: () -> Unit,
) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    val exp = remember { Exportacao(ctx.applicationContext) }
    val pedir = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        exp.iniciar(projeto, video, prefs)
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 && prefs.ligado("notif_pronto", true) &&
            ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            pedir.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            exp.iniciar(projeto, video, prefs)
        }
    }
    DisposableEffect(Unit) {
        val janela = (ctx as? Activity)?.window
        janela?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            janela?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (exp.trabalhando) exp.cancelar()
        }
    }

    val falta = exp.falta
    if (exp.estado == "espaco" && falta != null) {
        AvisoEspaco(falta, aoContinuar = { exp.iniciar(projeto, video, prefs, mesmoAssim = true) }, aoFechar = aoFechar)
        return
    }

    AlertDialog(
        onDismissRequest = { if (!exp.trabalhando) aoFechar() },
        title = {
            Text(
                when (exp.estado) {
                    "pronto" -> tr("Vídeo pronto!")
                    "erro" -> tr("Não deu para exportar")
                    else -> tr("Editando seu vídeo")
                },
            )
        },
        text = {
            Column(Modifier.fillMaxWidth()) {
                when (exp.estado) {
                    "pronto" -> Column {
                        Text(
                            if (prefs.ligado("salvar_galeria", true)) tr("Salvo na galeria, na pasta Editando.ai, e no Histórico.")
                            else tr("Salvo no Histórico do app."),
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            tr("Alguma palavra da legenda saiu errada?"),
                            color = p.texto,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            tr("Arrumar a legenda"),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(p.roxo)
                                .clickable { aoArrumar() }
                                .padding(vertical = 13.dp),
                        )
                    }
                    "erro" -> Text(tr("Motivo: ") + exp.erro + tr("\n\nTente de novo. Se continuar, mande o relatório para o suporte: ele mostra o que aconteceu, sem o seu vídeo."))
                    else -> {
                        Text(exp.etapa)
                        Spacer(Modifier.height(12.dp))
                        if (exp.estado == "baixando" || exp.estado == "transcrevendo" || exp.estado == "exportando") {
                            LinearProgressIndicator(
                                progress = { exp.progresso },
                                color = p.roxo,
                                trackColor = p.borda,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(8.dp))
                            Text((exp.progresso * 100).toInt().toString() + "%")
                        } else {
                            LinearProgressIndicator(color = p.roxo, trackColor = p.borda, modifier = Modifier.fillMaxWidth())
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(tr("Deixe o app aberto até terminar."))
                    }
                }
            }
        },
        confirmButton = {
            val salvo = exp.resultado
            if (exp.estado == "erro" && exp.relatorio.isNotBlank()) {
                Row {
                    TextButton(onClick = { ai.editando.app.Erros.enviarWhatsApp(ctx, exp.relatorio) }) { Text("WhatsApp", color = p.roxoTexto) }
                    TextButton(onClick = { ai.editando.app.Erros.enviarEmail(ctx, exp.relatorio) }) { Text(tr("E-mail"), color = p.roxoTexto) }
                }
            }
            if (exp.estado == "pronto" && salvo != null) {
                Row {
                    TextButton(onClick = { compartilharVideo(ctx, salvo.uri) }) { Text(tr("Compartilhar"), color = p.roxoTexto) }
                    TextButton(onClick = { assistirVideo(ctx, salvo.uri) }) { Text(tr("Assistir"), color = p.roxoTexto) }
                }
            }
        },
        dismissButton = {
            if (exp.trabalhando) {
                TextButton(onClick = { exp.cancelar(); aoFechar() }) { Text(tr("Cancelar"), color = p.textoSuave) }
            } else {
                TextButton(onClick = aoFechar) { Text(tr("Fechar"), color = p.textoSuave) }
            }
        },
        containerColor = p.superficie,
        titleContentColor = p.texto,
        textContentColor = p.textoSuave,
    )
}
