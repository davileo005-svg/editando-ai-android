package ai.editando.app.ui

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.effect.GaussianBlurWithFrameOverlaid
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import ai.editando.app.Preferencias
import ai.editando.app.modelos.salvarVideoNaGaleria
import ai.editando.app.modelos.tamanhoModelo
import ai.editando.app.tr
import com.google.common.collect.ImmutableList
import java.io.File
import kotlin.math.abs
import kotlin.math.min

/** Tamanho real do vídeo (já girado) e duração. */
private fun medidas(ctx: Context, uri: Uri): Triple<Int, Int, Long>? = try {
    val r = MediaMetadataRetriever()
    r.setDataSource(ctx, uri)
    var w = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
    var h = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
    val giro = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
    val d = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
    r.release()
    if (giro == 90 || giro == 270) { val t = w; w = h; h = t }
    if (w > 0 && h > 0) Triple(w, h, d) else null
} catch (_: Exception) { null }

/**
 * Reenquadrar: muda o formato do vídeo (9:16, 1:1, 4:5, 16:9).
 * "Seguir o rosto" arrasta o corte junto com a pessoa, como um cinegrafista.
 */
@Composable
fun TelaReenquadrar(prefs: Preferencias, aoVoltar: () -> Unit) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    val tarefa = remember { Tarefa() }
    var video by remember { mutableStateOf<Uri?>(null) }
    var formato by remember { mutableStateOf("9:16") }
    var modo by remember { mutableStateOf("rosto") }
    var pronto by remember { mutableStateOf<VideoSalvo?>(null) }
    var transformer by remember { mutableStateOf<Transformer?>(null) }

    TelaFerramenta(tr("Reenquadrar"), tr("Transforme um vídeo deitado em vertical (ou o contrário) sem perder a pessoa de vista."), aoVoltar = {
        tarefa.cancelar(); try { transformer?.cancel() } catch (_: Exception) {}; aoVoltar()
    }) {
        val v = video
        if (v == null) {
            EscolherArquivo(aceitaAudio = false) { video = it; pronto = null }
            return@TelaFerramenta
        }
        TextButton(onClick = { video = null; pronto = null }) { Text(tr("Trocar vídeo"), color = p.roxoTexto) }

        Text(tr("Novo formato"), color = p.texto, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(top = 8.dp, bottom = 6.dp))
        Segmentos(
            opcoes = listOf("9:16" to "9:16", "4:5" to "4:5", "1:1" to "1:1", "16:9" to "16:9"),
            selecionada = formato, aoEscolher = { formato = it },
            corFundo = p.superficie, corSelecionada = p.roxo, corTexto = p.textoSuave, corTextoSelecionado = androidx.compose.ui.graphics.Color.White,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            when (formato) { "9:16" -> tr("TikTok, Reels, Shorts e Kwai"); "4:5" -> tr("Feed do Instagram"); "1:1" -> tr("Quadrado"); else -> tr("YouTube e TV") },
            color = p.textoSuave, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp),
        )

        Text(tr("Como enquadrar"), color = p.texto, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(top = 16.dp, bottom = 6.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OpcaoGrande(tr("Seguir o rosto"), tr("A câmera acompanha a pessoa. Ideal para quem fala para a câmera."), modo == "rosto", Icons.Outlined.Face) { modo = "rosto" }
            OpcaoGrande(tr("Centro"), tr("Corta as laterais e mantém o meio do vídeo."), modo == "centro", Icons.Outlined.CenterFocusStrong) { modo = "centro" }
            OpcaoGrande(tr("Inteiro com fundo desfocado"), tr("Não corta nada: o vídeo aparece inteiro com um fundo desfocado atrás."), modo == "desfocado", Icons.Outlined.BlurOn) { modo = "desfocado" }
        }
        Spacer(Modifier.height(16.dp))

        when (tarefa.estado) {
            "trabalhando" -> {
                Text(tarefa.etapa, color = p.texto, fontWeight = FontWeight.SemiBold)
                LinearProgressIndicator(progress = { tarefa.progresso }, color = p.roxo, trackColor = p.borda, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
                TextButton(onClick = { tarefa.cancelar(); try { transformer?.cancel() } catch (_: Exception) {} }) { Text(tr("Cancelar"), color = p.textoSuave) }
            }
            "erro" -> CartaoErro(tr("Não deu para reenquadrar: {0}", tarefa.erro)) { tarefa.estado = "ocioso" }
            else -> {
                pronto?.let { r ->
                    Column(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                        Text(tr("Vídeo pronto! Está na galeria e no Histórico."), color = p.texto, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { compartilharVideo(ctx, r.uri) }) { Text(tr("Compartilhar"), color = p.roxoTexto) }
                            TextButton(onClick = { assistirVideo(ctx, r.uri) }) { Text(tr("Assistir"), color = p.roxoTexto) }
                        }
                    }
                }
                BotaoPrincipal(tr("Reenquadrar vídeo")) {
                    val app = ctx.applicationContext
                    val base = when (prefs.texto("resolucao", "1080")) { "720" -> 720; "1440" -> 1440; else -> 1080 }
                    val handler = Handler(Looper.getMainLooper())
                    tarefa.rodar({
                        val (vw, vh, durMs) = medidas(app, v) ?: throw IllegalStateException(tr("não deu para ler o vídeo"))
                        val (ow, oh) = tamanhoModelo(formato, base)
                        val aOrig = vw.toFloat() / vh; val aSaida = ow.toFloat() / oh
                        var trilha: TrilhaRosto? = null
                        if (modo == "rosto" && abs(aOrig - aSaida) >= 0.02f) {
                            tarefa.etapa(tr("Procurando o rosto no vídeo"))
                            val amostras = Rosto.amostrar(app, v, durMs, { tarefa.progresso(it * 0.3f) }, { tarefa.cancelado })
                            trilha = amostras?.let { Rosto.trilha(it, Plano(listOf(Trecho(0.0, durMs / 1000.0)), 1f), "fala") }
                        }
                        val efeitos = mutableListOf<Effect>()
                        val fx = min(1f, aSaida / aOrig); val fy = min(1f, aOrig / aSaida)
                        when {
                            abs(aOrig - aSaida) < 0.02f -> efeitos += Presentation.createForWidthAndHeight(ow, oh, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP)
                            modo == "desfocado" -> {
                                efeitos += Presentation.createForWidthAndHeight(ow, oh, Presentation.LAYOUT_STRETCH_TO_FIT)
                                efeitos += if (aOrig > aSaida) GaussianBlurWithFrameOverlaid(25f, 1f, aSaida / aOrig) else GaussianBlurWithFrameOverlaid(25f, aOrig / aSaida, 1f)
                            }
                            else -> {
                                trilha?.let { efeitos += Rosto.enquadramento(it, fx, fy) }
                                efeitos += Presentation.createForWidthAndHeight(ow, oh, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP)
                            }
                        }
                        tarefa.etapa(tr("Montando o vídeo"))
                        val saida = File(app.cacheDir, "reenq_" + System.currentTimeMillis() + ".mp4")
                        val trava = java.lang.Object()
                        var falha: String? = null
                        var acabou = false
                        handler.post {
                            val t = Transformer.Builder(app)
                                .setVideoMimeType(MimeTypes.VIDEO_H264).setAudioMimeType(MimeTypes.AUDIO_AAC)
                                .setEncoderFactory(DefaultEncoderFactory.Builder(app).setRequestedVideoEncoderSettings(VideoEncoderSettings.Builder().setBitrate(if (base >= 1080) 12_000_000 else 7_000_000).build()).build())
                                .addListener(object : Transformer.Listener {
                                    override fun onCompleted(composition: Composition, exportResult: ExportResult) { synchronized(trava) { acabou = true; trava.notifyAll() } }
                                    override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                                        synchronized(trava) { falha = exportException.message ?: "erro"; acabou = true; trava.notifyAll() }
                                    }
                                }).build()
                            transformer = t
                            t.start(EditedMediaItem.Builder(MediaItem.fromUri(v)).setEffects(Effects(ImmutableList.of(), ImmutableList.copyOf(efeitos))).build(), saida.absolutePath)
                            val acompanhar = object : Runnable {
                                override fun run() {
                                    val ph = ProgressHolder()
                                    if (t.getProgress(ph) == Transformer.PROGRESS_STATE_AVAILABLE) tarefa.progresso = 0.3f + 0.68f * ph.progress / 100f
                                    if (!acabou) handler.postDelayed(this, 300)
                                }
                            }
                            handler.postDelayed(acompanhar, 300)
                        }
                        synchronized(trava) { while (!acabou) { if (tarefa.cancelado) break; trava.wait(500) } }
                        if (tarefa.cancelado) { handler.post { try { transformer?.cancel() } catch (_: Exception) {} }; return@rodar }
                        falha?.let { throw IllegalStateException(it) }
                        tarefa.etapa(tr("Salvando na galeria"))
                        val salvo = salvarVideoNaGaleria(app, saida, durMs, formato, "reenquadrar")
                        handler.post { pronto = salvo }
                    })
                }
            }
        }
    }
}
