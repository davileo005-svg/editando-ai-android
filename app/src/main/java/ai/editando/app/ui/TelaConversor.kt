package ai.editando.app.ui

import ai.editando.app.tr

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material.icons.outlined.Gif
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.editando.app.kit.ArquivoSalvo
import ai.editando.app.kit.CanceladoException
import ai.editando.app.kit.Conversor
import ai.editando.app.kit.Galeria
import ai.editando.app.kit.InfoMidia
import ai.editando.app.kit.Midia
import ai.editando.app.kit.TipoArquivo
import ai.editando.app.kit.tamanhoTexto
import ai.editando.app.kit.tempoTexto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.CountDownLatch

@Composable
fun TelaConversor(aoVoltar: () -> Unit) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    val tarefa = remember { Tarefa() }
    var uri by remember { mutableStateOf<Uri?>(null) }
    var info by remember { mutableStateOf<InfoMidia?>(null) }
    var miniatura by remember { mutableStateOf<Bitmap?>(null) }
    var erroArquivo by remember { mutableStateOf("") }
    var acao by remember { mutableStateOf("audio") }        // audio, video, gif
    var formato by remember { mutableStateOf("mp3") }       // mp3, wav, m4a, original
    var kbps by remember { mutableStateOf("320") }
    var preset by remember { mutableStateOf("whatsapp") }   // whatsapp, redes, tamanho
    var alvoMb by remember { mutableStateOf("16") }
    var gifInicio by remember { mutableStateOf(0.0) }
    var gifFim by remember { mutableStateOf(3.0) }
    var gifTamanho by remember { mutableStateOf("480") }
    var pronto by remember { mutableStateOf<ArquivoSalvo?>(null) }
    var tituloPronto by remember { mutableStateOf("") }
    val compressao = remember { Conversor.Compressao(ctx.applicationContext) }

    DisposableEffect(Unit) {
        onDispose {
            tarefa.resetar()
            compressao.cancelar()
            File(ctx.cacheDir, "kit/conversor").deleteRecursively()
        }
    }

    LaunchedEffect(uri) {
        val u = uri ?: return@LaunchedEffect
        info = null; miniatura = null; erroArquivo = ""; pronto = null
        val i = withContext(Dispatchers.IO) { try { Midia.info(ctx, u) } catch (_: Exception) { null } }
        if (i == null || (!i.temAudio && !i.temVideo)) {
            erroArquivo = tr("Não consegui abrir esse arquivo. Tente outro vídeo ou áudio.")
            uri = null
            return@LaunchedEffect
        }
        info = i
        gifInicio = 0.0
        gifFim = minOf(3.0, i.duracaoS).coerceAtLeast(0.5)
        acao = if (i.temAudio) "audio" else "video"
        formato = "mp3"
        if (i.temVideo) miniatura = withContext(Dispatchers.IO) {
            val r = MediaMetadataRetriever()
            try { r.setDataSource(ctx, u); r.getFrameAtTime(500_000)?.let { Bitmap.createScaledBitmap(it, 160, (it.height * 160 / it.width).coerceAtLeast(1), true) } }
            catch (_: Exception) { null } finally { r.release() }
        }
    }

    TelaFerramenta(
        titulo = tr("Conversor"),
        subtitulo = tr("Tire o áudio de um vídeo em MP3, diminua o tamanho do vídeo ou faça um GIF. Tudo no seu celular, sem anúncio e sem enviar para nenhum site."),
        aoVoltar = { if (tarefa.trabalhando) { tarefa.cancelar(); compressao.cancelar() } ; aoVoltar() },
    ) {
        val i = info
        if (uri == null || i == null) {
            if (erroArquivo.isNotEmpty()) Aviso(erroArquivo)
            TituloKit(tr("1. Escolha o arquivo"))
            EscolherArquivo(aceitaAudio = true) { uri = it }
            return@TelaFerramenta
        }

        TituloKit(tr("1. Arquivo"))
        CartaoArquivo(i, miniatura, if (tarefa.trabalhando) null else ({ uri = null; info = null; pronto = null }))

        // Resultado
        val salvo = pronto
        if (tarefa.estado == "pronto" && salvo != null) {
            CartaoPronto(tituloPronto, salvo)
            BotaoPrincipal(tr("Converter outro arquivo")) { uri = null; info = null; pronto = null; tarefa.estado = "ocioso" }
            return@TelaFerramenta
        }

        TituloKit(tr("2. O que você quer fazer?"))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OpcaoGrande(
                tr("Tirar o áudio"), if (i.temAudio) tr("Salvar o som em MP3, WAV ou M4A.") else tr("Esse arquivo não tem som."),
                acao == "audio", Icons.Outlined.MusicNote, habilitada = i.temAudio && !tarefa.trabalhando,
            ) { acao = "audio" }
            if (i.temVideo) {
                OpcaoGrande(tr("Diminuir o tamanho do vídeo"), tr("Para mandar no WhatsApp ou postar sem travar."), acao == "video", Icons.Outlined.Compress, habilitada = !tarefa.trabalhando) { acao = "video" }
                OpcaoGrande(tr("Fazer um GIF"), tr("Um trecho curto do vídeo que repete sozinho."), acao == "gif", Icons.Outlined.Gif, habilitada = !tarefa.trabalhando) { acao = "gif" }
            }
        }

        TituloKit(tr("3. Ajustes"))
        Cartao {
            when (acao) {
                "audio" -> {
                    val podeOriginal = i.mimeAudio == "audio/mp4a-latm"
                    val opcoes = buildList {
                        add("mp3" to "MP3"); add("m4a" to "M4A"); add("wav" to "WAV")
                        if (podeOriginal) add("original" to tr("Original"))
                    }
                    Text(tr("Formato"), color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Pilulas(opcoes, formato) {
                        if (!tarefa.trabalhando) {
                            formato = it
                            if (it == "m4a" && kbps == "320") kbps = "256"
                            if (it == "mp3" && kbps == "256") kbps = "320"
                        }
                    }
                    Text(
                        when (formato) {
                            "mp3" -> tr("Toca em qualquer lugar: celular, carro, computador.")
                            "m4a" -> tr("Mesmo som do MP3 com arquivo menor. Toca no iPhone e no Android.")
                            "wav" -> tr("Sem compressão nenhuma. O arquivo fica bem maior.")
                            else -> tr("Copia o som exatamente como está no vídeo, sem perder nada. Fica pronto na hora.")
                        },
                        color = p.textoSuave, fontSize = 13.sp, lineHeight = 18.sp,
                    )
                    if (formato == "mp3" || formato == "m4a") {
                        Spacer(Modifier.height(10.dp))
                        val topo = if (formato == "m4a") "256" else "320"
                        LinhaSegmentos(
                            tr("Qualidade"), if (kbps == topo) tr("Máxima qualidade.") else null,
                            listOf("128" to tr("128 kbps"), "192" to tr("192 kbps"), topo to tr("{0} kbps", topo)),
                            kbps,
                        ) { if (!tarefa.trabalhando) kbps = it }
                    }
                    val est = when (formato) {
                        "wav" -> (i.duracaoS * (if (i.taxa > 0) i.taxa else 44100) * 4).toLong()
                        "original" -> -1L
                        else -> (i.duracaoS * kbps.toInt() * 1000 / 8).toLong()
                    }
                    if (est > 0) Text(tr("Tamanho aproximado: ") + tamanhoTexto(est), color = p.textoSuave, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                    if (i.kbpsAudio in 1 until 300 && (formato == "mp3" || formato == "m4a") && kbps.toInt() > i.kbpsAudio + 40) {
                        Aviso(tr("O som original tem cerca de {0} kbps. Converter em {1} kbps não deixa o som melhor que o original, só o arquivo maior.", i.kbpsAudio, kbps))
                    }
                }
                "video" -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OpcaoGrande(tr("Para WhatsApp"), tr("Leve, até 720p. Abre rápido em qualquer celular."), preset == "whatsapp") { if (!tarefa.trabalhando) preset = "whatsapp" }
                        OpcaoGrande(tr("Para Instagram e TikTok"), tr("1080p com alta qualidade, sem pesar demais."), preset == "redes") { if (!tarefa.trabalhando) preset = "redes" }
                        OpcaoGrande(tr("Caber em um tamanho"), tr("Você escolhe o tamanho máximo do arquivo."), preset == "tamanho") { if (!tarefa.trabalhando) preset = "tamanho" }
                    }
                    if (preset == "tamanho") {
                        Spacer(Modifier.height(8.dp))
                        Pilulas(listOf("16" to "16 MB", "25" to "25 MB", "50" to "50 MB", "100" to "100 MB"), alvoMb) { if (!tarefa.trabalhando) alvoMb = it }
                    }
                    val plano = Conversor.planejar(i, preset, alvoMb.toInt())
                    Spacer(Modifier.height(10.dp))
                    Text(
                        tr("Antes: ") + (if (i.tamanhoBytes > 0) tamanhoTexto(i.tamanhoBytes) else "?") + " · ${i.larguraTela}×${i.alturaTela}\n" +
                            tr("Depois: cerca de ") + tamanhoTexto(plano.estimativaBytes) + " · ${plano.largura}×${plano.altura}",
                        color = p.texto, fontSize = 14.sp, lineHeight = 20.sp,
                    )
                    plano.aviso?.let { Aviso(it) }
                    if (i.tamanhoBytes in 1..plano.estimativaBytes) Aviso(tr("Esse vídeo já é leve. Diminuir mais pode piorar a imagem sem ganhar muito espaço."))
                }
                else -> {
                    val u = uri
                    if (u != null && i.duracaoS >= 0.6) {
                        EscolherTrecho(
                            uri = u, duracaoS = i.duracaoS, inicio = gifInicio, fim = gifFim,
                            maximoS = 10.0, habilitado = !tarefa.trabalhando,
                        ) { a, b -> gifInicio = a; gifFim = b }
                    }
                    LinhaSegmentos(tr("Tamanho"), tr("Pequeno é melhor para mandar em conversa."), listOf("320" to tr("Pequeno"), "480" to tr("Médio")), gifTamanho) { if (!tarefa.trabalhando) gifTamanho = it }
                }
            }
        }

        when (tarefa.estado) {
            "trabalhando" -> CartaoProgresso(tarefa)
            "erro" -> CartaoErro(tarefa.erro) { tarefa.estado = "ocioso" }
            else -> {
                val textoBotao = when (acao) { "audio" -> tr("Converter áudio"); "video" -> tr("Diminuir vídeo"); else -> tr("Fazer GIF") }
                BotaoPrincipal(textoBotao) {
                    val u = uri ?: return@BotaoPrincipal
                    val pasta = Galeria.temporaria(ctx, "conversor")
                    val base = i.nome.substringBeforeLast('.').take(40).ifBlank { "Editando.ai" }
                    when (acao) {
                        "audio" -> tarefa.rodar({
                            tarefa.etapa(if (formato == "original") tr("Copiando o som original") else tr("Convertendo o áudio"))
                            val (arq, mime) = Conversor.audio(ctx, u, i, formato, kbps.toInt(), pasta, { tarefa.progresso(it) }, { tarefa.cancelado })
                            tarefa.etapa(tr("Salvando"))
                            val ext = arq.extension
                            pronto = Galeria.salvar(ctx, arq, "$base.$ext", TipoArquivo.Audio, mime)
                            tituloPronto = tr("Áudio pronto (") + ext.uppercase() + ")"
                        })
                        "gif" -> tarefa.rodar({
                            tarefa.etapa(tr("Fazendo o GIF"))
                            val arq = Conversor.gif(ctx, u, gifInicio, (gifFim - gifInicio).coerceAtLeast(0.5), gifTamanho.toInt(), 12, pasta, { tarefa.progresso(it) }, { tarefa.cancelado })
                            tarefa.etapa(tr("Salvando"))
                            pronto = Galeria.salvar(ctx, arq, Galeria.nomeBase("GIF") + ".gif", TipoArquivo.Imagem, "image/gif")
                            tituloPronto = tr("GIF pronto")
                        })
                        else -> {
                            val plano = Conversor.planejar(i, preset, alvoMb.toInt())
                            tarefa.rodar({
                                tarefa.etapa(tr("Diminuindo o vídeo"))
                                val saida = File(pasta, "video.mp4")
                                val fim = CountDownLatch(1)
                                var falha: Exception? = null
                                android.os.Handler(android.os.Looper.getMainLooper()).post {
                                    compressao.iniciar(u, plano, saida, { tarefa.progresso(it) }) { e -> falha = e; fim.countDown() }
                                }
                                while (!fim.await(300, java.util.concurrent.TimeUnit.MILLISECONDS)) {
                                    if (tarefa.cancelado) { compressao.cancelar(); throw CanceladoException() }
                                }
                                falha?.let { throw IllegalStateException(tr("o celular não conseguiu comprimir esse vídeo (") + (it.message ?: "erro") + ")") }
                                tarefa.etapa(tr("Salvando"))
                                pronto = Galeria.salvar(ctx, saida, "$base (leve).mp4", TipoArquivo.Video, "video/mp4")
                                tituloPronto = tr("Vídeo pronto")
                            })
                        }
                    }
                }
            }
        }
    }
}
