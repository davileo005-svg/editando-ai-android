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
import androidx.media3.effect.FrameDropEffect
import androidx.media3.effect.GaussianBlurWithFrameOverlaid
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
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
    "3:4" -> base to base * 4 / 3
    "2:3" -> base to base * 3 / 2
    "21:9" -> base * 16 / 9 to base * 16 / 21 / 2 * 2
    else -> base to base * 16 / 9
}

private fun efeitosDeCor(pr: Projeto, balanco: FloatArray?, m: Midia? = null): List<Effect> {
    val l = mutableListOf<Effect>()
    // a correção automática (tom da luz e claridade) entra antes do filtro, na mesma conta da prévia
    val conta = Filtros.conta(pr, balanco, m)
    if (!conta.igual()) l += conta.exportar()
    return l
}

/** Só liga a conversão de HDR quando o vídeo é HDR de verdade (iPhone etc.). */
internal fun ehHdr(ctx: Context, uri: Uri): Boolean = try {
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
    // o que cada tentativa respondeu (vai só no relatório)
    private var tentativas = ""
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
    // Escada das tentativas: 0 normal, 1 leitor por programa, 2 modo compatível, 3 sem os sons e em 720p.
    private var degrau = 0
    private var ultimoProgresso = -1f
    private var ultimoAvanco = 0L
    private var ultimaOlhada = 0L
    private var voltas = 0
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
        if (degrau < 2) {
            degrau = 2
            seguro = true
            remontar(pr, prefs, p)
        } else {
            falhar(tr("a exportação travou neste aparelho. Tente de novo ou use um vídeo mais leve."))
        }
    }

    /** Monta de novo depois de uma pausa curta, para o celular soltar o que a tentativa anterior estava usando. */
    private fun remontar(pr: Projeto, prefs: Preferencias, p: Preparo) {
        ultimoAvanco = android.os.SystemClock.elapsedRealtime()
        progresso = 0f
        etapa = tr("Tentando de outro jeito")
        val voltar = object : Runnable {
            override fun run() {
                if (cancelado) return
                // fora da tela o celular não entrega o leitor de vídeo: espera a pessoa voltar
                if (ai.editando.app.AppNaTela.agora) montar(pr, prefs, p) else handler.postDelayed(this, 700)
            }
        }
        handler.postDelayed(voltar, 1200)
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
        /** Com várias mídias, o tom da luz de cada uma. */
        val balancos: Map<Int, FloatArray?> = emptyMap(),
    ) {
        fun semSons() = Preparo(uri, largura, altura, plano, frases, destaques, titulo, ganho, piso, null, balanco, false, rosto, balancos)
    }

    private val acompanhar = object : Runnable {
        override fun run() {
            when (estado) {
                "exportando" -> transformer?.let { t ->
                    val ph = ProgressHolder()
                    if (t.getProgress(ph) == Transformer.PROGRESS_STATE_AVAILABLE) progresso = ph.progress / 100f
                    val agora = android.os.SystemClock.elapsedRealtime()
                    // o próprio relógio ficou parado (tela apagada, app congelado): esse tempo não conta como travamento
                    if (ultimaOlhada > 0 && agora - ultimaOlhada > 3_000) ultimoAvanco += agora - ultimaOlhada
                    ultimaOlhada = agora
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
            ai.editando.app.Erros.registrar(ctx, tr("Falha ao exportar"), tr("Motivo: {0}\n{1}", motivo, resumo) + tentativas + "\nEspaço livre: $livre MB", e)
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
        val segundos = ai.editando.app.modelos.duracaoVideo(ctx, Uri.parse(video)) / (pr.midias.filter { !it.foto }.map { pr.velocidadeDe(it) }.ifEmpty { listOf(pr.velocidade) }.minOf { it.toDoubleOrNull() ?: 1.0 })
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
                if (!cancelado) handler.post { falhar(motivoSimplesGeral(e), e) }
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
        if (pr.midias.isNotEmpty()) duracaoMs = maxOf(duracaoMs, (Juncao.duracao(pr.midias) * 1000).toLong())
        val velocidade = pr.velocidade.toFloatOrNull() ?: 1f
        Musicas.medirImportada(ctx, pr)
        Musicas.sortear(ctx, pr)
        val usaTexto = pr.legendas || pr.cortarPausas || pr.tirarMuletas || pr.tirarVicios || pr.tirarRepeticoes || pr.zoom || pr.midias.any { it.zoom?.zoom == true } ||
            pr.graficos || pr.motion || (pr.titulo && pr.textoTitulo.isBlank()) || (pr.sfx && (pr.sfxTransicoes || pr.sfxCliques)) || pr.midias.isNotEmpty()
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
            palavras = FalaDosVideos.ouvir(
                ctx, pr, audio, prefs.texto("idioma", ai.editando.app.Idioma.atual), prefs.ligado("leg_corrigir", true),
                aoBaixar = { mudar(tr("Baixando o reconhecimento de voz (só na primeira vez)"), "baixando", it) },
                aoOuvir = { i, n -> mudar(if (n > 1) tr("Reconhecendo a fala do vídeo {0} de {1}", i + 1, n) else tr("Reconhecendo a fala"), "transcrevendo") },
                parar = { cancelado }, video = video,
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
        for (id in FontesLegenda.precisa(pr)) FontesLegenda.baixar(ctx, id)
        if (pr.titulo && pr.configTitulo.fonte != "padrao") FontesLegenda.baixar(ctx, pr.configTitulo.fonte)
        if (pr.chamadaFinal && pr.configChamada.fonte != "padrao") FontesLegenda.baixar(ctx, pr.configChamada.fonte)
        if (pr.marca && pr.fonteMarca != "padrao") FontesLegenda.baixar(ctx, pr.fonteMarca)
        mudar(tr("Montando cortes, legendas e efeitos"))
        val (plano, mantidas) = Analise.planejar(palavras, duracaoMs / 1000.0, pr, velocidade)
        val frases = Analise.frases(mantidas, plano, estiloDasFrases(pr)) { estiloDasFrases(pr, it) }
        val destaques = Analise.destaques(frases, pr)
        val cenas = Motion.roteiro(frases, pr, plano.duracaoSaida)
        val titulo = if (!pr.titulo) "" else pr.textoTitulo.ifBlank {
            mantidas.take(6).joinToString(" ") { it.texto.trim() }.trimEnd('.', ',', '!', '?')
        }
        // com várias mídias cada uma já foi nivelada na montagem do som
        val ganho = if (pr.nivelarVolume && audio.isNotEmpty() && pr.midias.isEmpty()) Audio.ganhoNivelar(audio, 16000) else 1f
        val piso = if (audio.isNotEmpty()) Audio.pisoRuido(audio, 16000) else 0.005f
        mudar(tr("Tratando o áudio"))
        var vozNaFaixa = false
        fun somar(taxa: Int): File? = montarSons(pr, plano, frases, destaques, titulo, uri, ganho, piso, cenas, taxa) { vozNaFaixa = it }
        val sons = try {
            somar(44100)
        } catch (_: Throwable) {
            vozNaFaixa = false
            // celular com pouca memória: tenta de novo mais leve antes de desistir
            try { System.gc(); somar(24000) } catch (e: Throwable) {
                vozNaFaixa = false
                // com várias mídias não existe som original para usar no lugar: melhor avisar do que entregar um vídeo mudo
                if (pr.midias.any { !it.foto && !it.mudo } || pr.musica) throw e
                null
            }
        }
        val varias = pr.midias.isNotEmpty()
        val balancos = if (!varias) emptyMap() else pr.midias.filter { pr.corDe(it).corAuto }.associate { m -> m.id to LuzAuto.medir(ctx, pr, m.uri, m.foto, (m.dur * 1000).toLong()) }
        val balanco = if (!pr.corAuto || varias) null else LuzAuto.medir(ctx, pr, video, false, duracaoMs)
        // Câmera que segue o rosto (zoom no rosto e reenquadramento do vídeo deitado)
        val rosto = if (pr.seguirRosto || pr.fundoFormato == "rosto") {
            try {
                val rostoGuardado = pr.cacheRosto
                val amostras = if (rostoGuardado != null && rostoGuardado.first == video) rostoGuardado.second
                else {
                    mudar(tr("Encontrando o seu rosto no vídeo"), "preparando", 0f)
                    Rosto.amostrar(ctx, uri, duracaoMs, { progresso = it }, { cancelado }, if (varias) 0.03 else 0.3).also { pr.cacheRosto = video to it }
                }
                amostras?.let { Rosto.trilha(it, plano, pr.quemSeguir, pr.nivelRosto) }
            } catch (_: Throwable) {
                null
            }
        } else null
        if (cancelado) throw InterruptedException("cancelado")
        return Preparo(uri, largura, altura, plano, frases, destaques, titulo, ganho, piso, sons, balanco, vozNaFaixa && sons != null, rosto, balancos)
    }

    /** Voz, efeitos sonoros e música numa faixa só, já cortada e acelerada, do tamanho do vídeo final. */
    private fun montarSons(
        pr: Projeto, plano: Plano, frases: List<Frase>, destaques: List<Destaque>, titulo: String,
        uri: Uri, ganho: Float, piso: Float, cenas: List<Cena>, taxa: Int, temVoz: (Boolean) -> Unit,
    ): File? {
        val dur = plano.duracaoSaida
        val mix = Mixagem(taxa, dur)
        // A voz é tratada aqui, amostra por amostra: transição suave nos cortes, limpeza,
        // aceleração sem mudar o tom e limitador no final (sem fritar, sem estalar).
        val bruto = if (pr.midias.isNotEmpty()) Juncao.audio(ctx, pr, taxa, uri)
        else try { Audio.deUri(ctx, uri, taxa) } catch (_: Exception) { FloatArray(0) }
        if (bruto.size > taxa / 10) {
            val tr = plano.trechos
            val voz = VozDsp.juntar(
                bruto, taxa, DoubleArray(tr.size) { tr[it].inicio }, DoubleArray(tr.size) { tr[it].fim },
            )
            // cada vídeo pode ter o seu som
            val sonsDe = tr.map { x -> pr.audioDe(plano.midias.getOrNull(x.midia)) }
            if (sonsDe.all { it.volumeVoz <= 0f }) mix.somar(FloatArray(1), 0.0, 0f) // voz em 0%: a faixa existe, calada, no lugar do som gravado
            else if (plano.midias.isEmpty() || tr.indices.all { plano.vel(it) == plano.vel(0) && sonsDe[it] == pr.audioGeral() }) mix.somar(Vozes.tratar(pr, voz, taxa, ganho, piso, plano.vel(0)), 0.0, pr.volumeVoz / 100f)
            else {
                // foto não acelera e cada vídeo pode ter a sua velocidade: trata cada pedaço separado e põe no lugar dele
                var de = 0
                while (de < tr.size) {
                    var ate = de
                    val foto = plano.midias[tr[de].midia].foto
                    while (ate + 1 < tr.size && plano.midias[tr[ate + 1].midia].foto == foto && plano.vel(ate + 1) == plano.vel(de) && sonsDe[ate + 1] == sonsDe[de]) ate++
                    val a = sonsDe[de]
                    if (!foto && a.volumeVoz > 0f) {
                        val v = VozDsp.juntar(bruto, taxa, DoubleArray(ate - de + 1) { tr[de + it].inicio }, DoubleArray(ate - de + 1) { tr[de + it].fim })
                        mix.somar(Vozes.tratar(pr, v, taxa, ganho, piso, plano.vel(de), a), plano.comeco(de), a.volumeVoz / 100f)
                    }
                    de = ate + 1
                }
            }
            temVoz(true)
        }
        if (pr.sfx) {
            val vol = pr.volumeSfx / 100f * 0.9f
            val cache = HashMap<String, FloatArray>()
            fun som(n: String) = cache.getOrPut(n) { SonsEfeito.carregar(ctx, pr.kitSons, n, taxa) }
            // de quantos em quantos segundos, no mínimo, um som pode tocar
            val vao = when (pr.quantidadeSfx) { "pouco" -> 5.0; "muito" -> 1.3; else -> 2.5 }
            if (titulo.isNotBlank()) {
                mix.somar(som("swoosh1"), pr.configTitulo.inicio.toDouble(), vol)
                mix.somar(som("digitar"), pr.configTitulo.inicio + 0.15, vol * 0.7f)
            }
            if (pr.chamadaFinal && pr.textoChamada.isNotBlank() && dur > 4) {
                val t = (dur - pr.configChamada.inicio).coerceAtLeast(0.0)
                if (t > 0.8) mix.somar(som("riser"), t - 0.8, vol * 0.6f)
                mix.somar(som("ding1"), t, vol)
            }
            if (pr.sfxTransicoes) {
                val sons = listOf("whoosh1", "swoosh2", "whoosh2", "swoosh1")
                var ultimo = -10.0
                var k = 0
                // com transição nos cortes, o som toca bem em cima de cada uma
                for (x in Transicoes.doProjeto(pr, plano)) if (x.t - ultimo >= (if (x.cena >= 0) minOf(vao * 0.6, 1.2) else vao * 0.6)) {
                    // troca macia pede silêncio: "vush" em cima de um dissolver fica estranho
                    if (x.tipo in setOf("dissolver", "desfocar", "escuro", "claro", "revelar")) continue
                    mix.somar(som(sons[k++ % sons.size]), maxOf(0.0, x.t - maxOf(0.08, x.antes * 0.8)), vol * 0.55f)
                    ultimo = x.t
                }
                // sem transição escolhida, o som vai nos cortes (e, num vídeo sem cortes, no começo de algumas frases)
                val cortes = Transicoes.emendas(plano, 0.5).filter { t -> plano.cenas.none { kotlin.math.abs(it.inicio - t) < 0.5 } }
                val lugares = if (cortes.isNotEmpty()) cortes else frases.map { it.inicio }.filterIndexed { i, _ -> i > 0 && (i % 2 == 0 || vao < 2) }
                if (k == 0 && Transicoes.doProjeto(pr, plano).isEmpty()) for (t in lugares) {
                    if (t - ultimo >= vao && t > 2.0) {
                        mix.somar(som(sons[k % sons.size]), maxOf(0.0, t - 0.12), vol * 0.55f)
                        ultimo = t
                        k++
                    }
                }
            }
            if (pr.sfxImpacto) {
                // sem os gráficos na tela, a batida cai nas palavras fortes da fala
                val horas = destaques.map { it.inicio }.ifEmpty { frases.flatMap { f -> f.palavras.filter { it.forte }.map { it.inicio } } }
                var ultimo = -10.0
                for (t in horas) if (t - ultimo >= vao) { mix.somar(som("impacto"), t, vol * 0.6f); ultimo = t }
            }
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
            // sem internet a música não vem, mas a voz e os efeitos continuam no vídeo
            val m = try { Musicas.amostras(ctx, pr, dur, taxa) { mudar(tr("Preparando a música")) } } catch (_: Exception) { FloatArray(0) }
            // cada vídeo pode ter a música mais alta, mais baixa ou desligada
            val alturas = if (pr.midias.none { it.musica != null } || pr.volumeMusica < 1f) emptyList()
            else plano.cenas.map { Triple(it.inicio, it.fim, pr.musicaDe(it.midia) / pr.volumeMusica) }
            if (m.isNotEmpty()) mix.musica(m, pr.volumeMusica / 100f * (if (frases.isEmpty()) 1.35f else 0.85f), frases.map { it.inicio to it.fim }, pr.abaixarMusica, alturas)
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
        ultimaOlhada = 0L
        ultimoAvanco = android.os.SystemClock.elapsedRealtime()
        try {
            val velocidade = pr.velocidade.toFloatOrNull() ?: 1f
            val base = if (degrau >= 3) 720 else resolucaoBase(prefs)
            val (ow, oh) = tamanhoSaida(pr.formato, base)
            val cenas = Motion.roteiro(p.frases, pr, p.plano.duracaoSaida)
            val fps = prefs.texto("fps", "30").toFloatOrNull()
            val aOrigem = p.largura.toFloat() / p.altura
            val aSaida = ow.toFloat() / oh
            // Reenquadrar seguindo o rosto: corta as sobras e arrasta a imagem junto com a pessoa.
            val seguir = p.rosto != null && pr.fundoFormato == "rosto" && !seguro && abs(aOrigem - aSaida) >= 0.02f
            val fx = if (seguir) minOf(1f, aSaida / aOrigem) else 1f
            val fy = if (seguir) minOf(1f, aOrigem / aSaida) else 1f
            val varias = p.plano.cenas.isNotEmpty()
            // com várias mídias, quanto de cada uma aparece na tela depois do corte
            fun parte(a: Float) = minOf(1f, aSaida / a) to minOf(1f, a / aSaida)
            val zoom = criarZoom(
                pr, p.plano, p.frases, p.destaques, aSaida, if (pr.seguirRosto) p.rosto else null, fx, fy,
                visivel = if (!varias) null else { t -> p.plano.cenaEm(t)?.midia?.let { if (Encaixe.encher(pr, it, it.proporcao, aSaida)) parte(it.proporcao) else null } ?: (1f to 1f) },
            )
            val saindo = if (!varias) null else UltimosQuadros(ctx, pr, p.plano, ow, oh, p.uri.toString(), zoom, p.rosto, final = true, balancos = p.balancos)
            val desenhista = Desenhista(
                pr, ow, oh, p.plano.duracaoSaida, p.frases, p.destaques, p.titulo, cenas, leve = seguro,
                trocas = Transicoes.doProjeto(pr, p.plano),
                aOrigem = p.largura.toFloat() / p.altura,
                plano = p.plano, saindo = saindo?.let { q -> { c -> q.quadro(c) } },
            )

            /** Os efeitos de um pedaço que veio da mídia [m]. */
            fun videoDe(inicioSaida: Double, m: Midia): List<Effect> {
                val relogio = RelogioTrecho((inicioSaida * 1_000_000).toLong())
                val e = mutableListOf<Effect>()
                val a = m.proporcao
                val cheia = Encaixe.encher(pr, m, a, aSaida)
                if (!m.foto) {
                    val v = p.plano.velDe(m)
                    if (v != 1f) e += SpeedChangeEffect(v)
                    if (fps != null && fps < 50f) e += FrameDropEffect.createDefaultFrameDropEffect(fps)
                }
                if (cheia) {
                    val (px, py) = parte(a)
                    if (p.rosto != null && pr.fundoFormato == "rosto" && !seguro && p.rosto.existe(inicioSaida + 0.01) && abs(a - aSaida) >= 0.02f) e += comRelogio(Rosto.enquadramento(p.rosto, px, py), relogio)
                    e += Presentation.createForWidthAndHeight(ow, oh, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP)
                } else if (seguro || pr.fundoFormato != "desfocado") {
                    e += Presentation.createForWidthAndHeight(ow, oh, Presentation.LAYOUT_SCALE_TO_FIT)
                } else {
                    e += Presentation.createForWidthAndHeight(ow, oh, Presentation.LAYOUT_STRETCH_TO_FIT)
                    e += if (a > aSaida) GaussianBlurWithFrameOverlaid(25f, 1f, aSaida / a) else GaussianBlurWithFrameOverlaid(25f, a / aSaida, 1f)
                }
                if (zoom != null) e += comRelogio(zoom, relogio)
                e += efeitosDeCor(pr, p.balancos[m.id], m)
                e += OverlayEffect(ImmutableList.of<TextureOverlay>(CamadaVideo(desenhista, relogio)))
                return e
            }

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
                    // sem rosto para seguir (ou no modo compatível), corta pelo centro: nunca aparece faixa que a pessoa não pediu
                    pr.fundoFormato == "cortar" || pr.fundoFormato == "rosto" ->
                        e += Presentation.createForWidthAndHeight(ow, oh, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP)
                    pr.fundoFormato == "preto" || FundosFormato.pintado(pr.fundoFormato) || seguro ->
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
            val itens = if (varias) trechos.mapIndexed { i, tr ->
                val m = p.plano.midias[tr.midia]
                val b = if (m.foto) MediaItem.Builder().setUri(Uri.parse(m.uri)).setImageDurationMs(Math.round((tr.fim - tr.inicio) * 1000 / p.plano.vel(i)).coerceAtLeast(40))
                else MediaItem.Builder().setUri(Uri.parse(m.uri)).setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(((tr.inicio - m.offset) * 1000).toLong().coerceAtLeast(0))
                        .setEndPositionMs(((tr.fim - m.offset) * 1000).toLong())
                        .build(),
                )
                EditedMediaItem.Builder(b.build()).setRemoveAudio(true).setEffects(Effects(ImmutableList.of(), videoDe(p.plano.comeco(i), m)))
                    .apply { if (m.foto) setFrameRate(30) }.build()
            } else trechos.map { tr ->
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
                if (!seguro && Build.VERSION.SDK_INT >= 29 && (if (varias) p.plano.midias.any { !it.foto && ehHdr(ctx, Uri.parse(it.uri)) } else ehHdr(ctx, p.uri))) setHdrMode(Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_OPEN_GL)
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
                .setAssetLoaderFactory(leitorDeVideo(ctx, soPrograma = degrau >= 1))
                .setEncoderFactory(gravadorDeVideo(ctx, mbps * 1_000_000))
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
                        if (cancelado) return
                        if (!ai.editando.app.AppNaTela.agora && voltas < 5) {
                            // não foi defeito do vídeo: o Android tomou o leitor porque a tela apagou. Recomeça igual na volta.
                            voltas++
                            estado = "preparando"
                            remontar(pr, prefs, p)
                            etapa = tr("Continua quando você voltar para o app")
                            return
                        }
                        tentativas += "\n" + tr("Tentativa {0}: ", degrau + 1) + (exportException.message ?: "") + " (" + exportException.errorCodeName + ")"
                        when {
                            // Não conseguiu ler o vídeo: troca o leitor e mantém todos os efeitos.
                            degrau == 0 && erroDeLeitura(exportException) -> degrau = 1
                            // Modo compatível: animações mais leves, sem desfoque e sem HDR.
                            degrau <= 1 -> { degrau = 2; seguro = true }
                            // Última: sem misturar os sons e em 720p.
                            degrau == 2 -> { degrau = 3; seguro = true }
                            else -> {
                                falhar(motivoSimples(exportException), exportException)
                                return
                            }
                        }
                        // O som só sai na última tentativa e só se o erro foi nele: vídeo sem a voz tratada é pior.
                        val semSom = degrau == 3 && p.sons != null && p.plano.cenas.isEmpty() && exportException.errorCode in 6000..6999
                        remontar(pr, prefs, if (semSom) p.semSons() else p)
                    }
                })
                .build()
            transformer = t
            fun comecar() {
                etapa = tr("Exportando o vídeo")
                estado = "exportando"
                progresso = 0f
                ultimoAvanco = android.os.SystemClock.elapsedRealtime()
                t.start(composicao, saida.absolutePath)
            }
            if (saindo == null) comecar() else {
                // os quadros das transições saem do vídeo original, fora da tela principal
                etapa = tr("Preparando as transições")
                estado = "preparando"
                Thread {
                    saindo.preparar { cancelado }
                    handler.post { if (!cancelado) try { comecar() } catch (e: Exception) { falhar(motivoSimplesGeral(e), e) } }
                }.start()
            }
        } catch (e: Exception) {
            falhar(motivoSimplesGeral(e), e)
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
        if (somSumiu && p.plano.cenas.isNotEmpty()) {
            // sem o som montado, o vídeo com várias cenas sairia mudo: prepara tudo de novo
            iniciado = false
            iniciar(pr, videoOriginal, prefs, mesmoAssim = true)
            return
        }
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
            Whisper.parar()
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
    /** O vídeo acabou de ficar pronto e salvo. */
    aoPronto: () -> Unit = {},
    aoOutro: () -> Unit,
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

    LaunchedEffect(exp.estado) { if (exp.estado == "pronto") aoPronto() }
    // segura o app acordado enquanto exporta, mesmo com a tela apagada ou em outro aplicativo
    DisposableEffect(exp.trabalhando) {
        val sim = exp.trabalhando
        if (sim) ai.editando.app.Trabalho.comecar(ctx)
        onDispose { if (sim) ai.editando.app.Trabalho.terminar() }
    }

    val falta = exp.falta
    if (exp.estado == "espaco" && falta != null) {
        AvisoEspaco(falta, aoContinuar = { exp.iniciar(projeto, video, prefs, mesmoAssim = true) }, aoFechar = aoFechar)
        return
    }

    val feito = exp.resultado
    if (exp.estado == "pronto" && feito != null) {
        TelaPronto(feito, naGaleria = prefs.ligado("salvar_galeria", true), aoArrumarLegenda = aoArrumar, aoOutro = aoOutro, aoFechar = aoFechar)
        return
    }

    AlertDialog(
        onDismissRequest = { if (!exp.trabalhando) aoFechar() },
        title = {
            Text(
                when (exp.estado) {
                    "erro" -> tr("Não deu para exportar")
                    else -> tr("Editando seu vídeo")
                },
            )
        },
        text = {
            Column(Modifier.fillMaxWidth()) {
                when (exp.estado) {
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
            if (exp.estado == "erro" && exp.relatorio.isNotBlank()) {
                Row {
                    TextButton(onClick = { ai.editando.app.Erros.enviarWhatsApp(ctx, exp.relatorio) }) { Text("WhatsApp", color = p.roxoTexto) }
                    TextButton(onClick = { ai.editando.app.Erros.enviarEmail(ctx, exp.relatorio) }) { Text(tr("E-mail"), color = p.roxoTexto) }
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
