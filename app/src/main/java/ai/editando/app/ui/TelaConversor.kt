package ai.editando.app.ui

import ai.editando.app.tr

import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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

/** O que a pessoa escolheu fazer com o arquivo. [acao] vazia = ainda está escolhendo. */
class AjustesConversor {
    var acao by mutableStateOf("")               // "", audio, video, gif
    var formato by mutableStateOf("mp3")         // mp3, wav, m4a, original
    var kbps by mutableStateOf("320")
    var preset by mutableStateOf("whatsapp")     // whatsapp, redes, tamanho
    var alvoMb by mutableStateOf("16")
    var gifInicio by mutableStateOf(0.0)
    var gifFim by mutableStateOf(3.0)
    var gifTamanho by mutableStateOf("480")
    var semGanho by mutableStateOf("")           // escolha (preset e MB) que não deu ganho ao converter
    val escolhaVideo get() = "$preset $alvoMb"
}

@Composable
fun TelaConversor(aoVoltar: () -> Unit) {
    val ctx = LocalContext.current
    val tarefa = remember { Tarefa() }
    var uri by remember { mutableStateOf<Uri?>(null) }
    var info by remember { mutableStateOf<InfoMidia?>(null) }
    var miniatura by remember { mutableStateOf<Bitmap?>(null) }
    var erroArquivo by remember { mutableStateOf("") }
    val aj = remember { AjustesConversor() }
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
        val i = withContext(Dispatchers.IO) { try { Midia.info(ctx, u) } catch (e: Exception) { Log.w("Conversor", "não abri o arquivo", e); null } }
        if (i == null || (!i.temAudio && !i.temVideo)) {
            erroArquivo = tr("Não consegui abrir esse arquivo. Tente outro vídeo ou áudio.")
            uri = null
            return@LaunchedEffect
        }
        info = i
        aj.gifInicio = 0.0
        aj.gifFim = minOf(3.0, i.duracaoS).coerceAtLeast(0.5)
        aj.acao = ""
        aj.formato = "mp3"
        aj.semGanho = ""
        if (i.temVideo) miniatura = withContext(Dispatchers.IO) { miniaturaDoVideo(ctx, u, 1080) }
    }

    fun converter() {
        val i = info ?: return
        val u = uri ?: return
        val pasta = Galeria.temporaria(ctx, "conversor")
        val base = i.nome.substringBeforeLast('.').take(40).ifBlank { "Editando.ai" }
        pronto = null // o resultado anterior não pode aparecer como se fosse desta vez
        when (aj.acao) {
            "audio" -> tarefa.rodar({
                tarefa.etapa(if (aj.formato == "original") tr("Copiando o som original") else tr("Convertendo o áudio"))
                val (arq, mime) = Conversor.audio(ctx, u, i, aj.formato, aj.kbps.toInt(), pasta, { tarefa.progresso(it) }, { tarefa.cancelado })
                tarefa.etapa(tr("Salvando"))
                val ext = arq.extension
                pronto = Galeria.salvar(ctx, arq, "$base.$ext", TipoArquivo.Audio, mime)
                tituloPronto = tr("Áudio pronto (") + ext.uppercase() + ")"
            })
            "gif" -> tarefa.rodar({
                tarefa.etapa(tr("Fazendo o GIF"))
                val arq = Conversor.gif(ctx, u, aj.gifInicio, (aj.gifFim - aj.gifInicio).coerceAtLeast(0.5), aj.gifTamanho.toInt(), 12, pasta, { tarefa.progresso(it) }, { tarefa.cancelado })
                tarefa.etapa(tr("Salvando"))
                pronto = Galeria.salvar(ctx, arq, Galeria.nomeBase("GIF") + ".gif", TipoArquivo.Imagem, "image/gif")
                tituloPronto = tr("GIF pronto")
            })
            else -> {
                val plano = Conversor.planejar(i, aj.preset, aj.alvoMb.toInt())
                val escolha = aj.escolhaVideo
                tarefa.rodar({
                    tarefa.etapa(if (plano.soConverter) tr("Convertendo o vídeo") else tr("Diminuindo o vídeo"))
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
                    // nunca entrega um arquivo "leve" que ficou maior que o original
                    // Quem veio de outro formato ainda ganha um MP4 comum, mesmo sem ficar menor.
                    val semGanho = i.tamanhoBytes > 0 && saida.length() >= i.tamanhoBytes
                    if (semGanho && Conversor.formatoComum(i)) {
                        saida.delete()
                        aj.semGanho = escolha
                        return@rodar
                    }
                    tarefa.etapa(tr("Salvando"))
                    val sufixo = if (semGanho || plano.soConverter) "MP4" else "leve"
                    pronto = Galeria.salvar(ctx, saida, "$base ($sufixo).mp4", TipoArquivo.Video, "video/mp4")
                    // o codificador pode passar um pouco do pedido: se passou do tamanho escolhido, avisa
                    val limite = if (escolha.startsWith("tamanho ")) escolha.substringAfter(' ').toInt() else 0
                    tituloPronto = if (limite > 0 && (pronto?.tamanho ?: 0L) > limite * 1024L * 1024) tr("Vídeo pronto, mas passou de {0} MB", limite) else tr("Vídeo pronto")
                })
            }
        }
    }

    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u -> u?.let { uri = it } }
    val arquivos = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> u?.let { uri = it } }
    ConteudoConversor(
        tarefa = tarefa,
        uri = uri,
        info = if (uri == null) null else info,
        miniatura = miniatura,
        erroArquivo = erroArquivo,
        aj = aj,
        pronto = pronto,
        tituloPronto = tituloPronto,
        aoVideo = { galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
        aoArquivo = { arquivos.launch(arrayOf("audio/*", "video/*")) },
        aoTrocar = { uri = null; info = null; pronto = null; tarefa.estado = "ocioso" },
        aoConverter = { converter() },
        aoVoltar = { if (tarefa.trabalhando) { tarefa.cancelar(); compressao.cancelar() }; aoVoltar() },
    )
}

/** O conversor desenhado: escolher o arquivo, o que fazer com ele, os ajustes e o resultado. */
@Composable
fun ConteudoConversor(
    tarefa: Tarefa,
    uri: Uri?,
    info: InfoMidia?,
    miniatura: Bitmap?,
    erroArquivo: String,
    aj: AjustesConversor,
    pronto: ArquivoSalvo?,
    tituloPronto: String,
    aoVideo: () -> Unit,
    aoArquivo: () -> Unit,
    aoTrocar: () -> Unit,
    aoConverter: () -> Unit,
    aoVoltar: () -> Unit,
) {
    val p = LocalPaleta.current
    if (info == null) {
        MoldeFerramenta(
            aoVoltar, titulo = tr("Virar o quê?"),
            rodape = {
                BotaoAcao(tr("Escolher vídeo da galeria"), aoClicar = aoVideo)
                BotaoSegundo(tr("Escolher arquivo de áudio ou vídeo"), Modifier.padding(top = 10.dp), aoClicar = aoArquivo)
            },
        ) {
            if (erroArquivo.isNotEmpty()) Column(Modifier.padding(horizontal = 20.dp)) { Aviso(erroArquivo) }
            Spacer(Modifier.height(18.dp))
            Saida("MP3", tr("Só o som"), tr("Toca em qualquer lugar"))
            Saida(tr("LEVE"), tr("Vídeo menor"), tr("Para mandar no WhatsApp"))
            Saida("GIF", tr("Repete sozinho"), tr("Um trecho curto do vídeo"))
            Linha()
            Nota(tr("O arquivo não sai do seu celular."), Modifier.padding(vertical = 16.dp))
        }
        return
    }

    val detalhe = listOfNotNull(
        if (info.tamanhoBytes > 0) tamanhoTexto(info.tamanhoBytes) else null,
        tempoTexto(info.duracaoS),
    ).joinToString(", ")
    val trabalhando = tarefa.trabalhando

    if (tarefa.estado == "pronto" && pronto != null) {
        MoldeFerramenta(aoVoltar, titulo = tr("Pronto!"), rodape = { BotaoSegundo(tr("Converter outro arquivo"), aoClicar = aoTrocar) }) {
            CartaoPronto(tituloPronto, pronto)
        }
        return
    }

    if (aj.acao.isEmpty()) {
        MoldeFerramenta(aoVoltar, titulo = tr("Virar o quê?")) {
            if (miniatura != null) {
                // em tela baixa a imagem encolhe; ela é cortada, nunca esticada
                val altura = (LocalConfiguration.current.screenHeightDp * 0.3f).coerceIn(150f, 250f).dp
                Image(
                    miniatura.asImageBitmap(), contentDescription = tr("O vídeo escolhido"), contentScale = ContentScale.Crop,
                    modifier = Modifier.padding(top = 16.dp).fillMaxWidth().height(altura),
                )
            }
            LinhaArquivo(info.nome, detalhe, null, aoTrocar)
            if (info.temAudio) Saida("MP3", tr("Só o som"), tr("Toca em qualquer lugar")) { aj.acao = "audio" }
            else Saida("MP3", tr("Só o som"), tr("Esse arquivo não tem som."))
            if (info.temVideo) {
                Saida(tr("LEVE"), tr("Vídeo menor"), tr("Para mandar no WhatsApp")) { aj.acao = "video" }
                Saida("GIF", tr("Repete sozinho"), tr("Um trecho curto do vídeo")) { aj.acao = "gif" }
            }
            Linha()
            Nota(tr("O arquivo não sai do seu celular."), Modifier.padding(vertical = 16.dp))
        }
        return
    }

    val titulo = when (aj.acao) { "audio" -> tr("Só o som"); "video" -> tr("Vídeo menor"); else -> tr("Repete sozinho") }
    // o Voltar destes ajustes volta para a escolha; no meio do trabalho, cancela e sai (como antes)
    val voltar = { if (trabalhando) aoVoltar() else { tarefa.estado = "ocioso"; aj.acao = "" } }
    val plano = if (aj.acao == "video") Conversor.planejar(info, aj.preset, aj.alvoMb.toInt()) else null
    val soConverter = plano?.soConverter == true
    val jaELeve = (plano?.jaELeve == true && !soConverter) || (aj.acao == "video" && aj.semGanho == aj.escolhaVideo)
    val baixa = LocalConfiguration.current.screenHeightDp < 700
    MoldeFerramenta(
        voltar, titulo = titulo,
        avisoRolagem = aj.acao == "gif",
        rodape = {
            when (tarefa.estado) {
                "trabalhando" -> CartaoProgresso(tarefa)
                "erro" -> Column(Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState())) {
                    CartaoErro(tarefa.erro) { tarefa.estado = "ocioso" }
                }
                else -> {
                    if (jaELeve) Text(
                        if (plano?.naoCabe == true) tr("O vídeo é longo demais para caber em {0} MB.", aj.alvoMb) else tr("Esse vídeo já é leve, pode mandar assim") + ".", color = p.texto, fontSize = 15.sp, lineHeight = 20.sp,
                        fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    )
                    BotaoAcao(
                        when (aj.acao) { "audio" -> tr("Converter áudio"); "video" -> if (soConverter) tr("Converter para MP4") else tr("Diminuir vídeo"); else -> tr("Fazer GIF") },
                        habilitado = !jaELeve,
                        aoClicar = aoConverter,
                    )
                }
            }
        },
    ) {
        // no GIF o próprio vídeo aparece logo abaixo: sem a miniatura, sobra altura
        LinhaArquivo(info.nome, detalhe, if (aj.acao == "gif") null else miniatura, if (trabalhando) null else aoTrocar, baixa && aj.acao == "gif")
        Linha(Modifier.padding(horizontal = 20.dp))
        when (aj.acao) {
            "audio" -> Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                val podeOriginal = info.mimeAudio == "audio/mp4a-latm"
                val opcoes = buildList {
                    add("mp3" to "MP3"); add("m4a" to "M4A"); add("wav" to "WAV")
                    if (podeOriginal) add("original" to tr("Original"))
                }
                Text(tr("Formato"), color = p.texto, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Pilulas(opcoes, aj.formato) {
                    if (!trabalhando) {
                        aj.formato = it
                        if (it == "m4a" && aj.kbps == "320") aj.kbps = "256"
                        if (it == "mp3" && aj.kbps == "256") aj.kbps = "320"
                    }
                }
                Text(
                    when (aj.formato) {
                        "mp3" -> tr("Toca em qualquer lugar: celular, carro, computador.")
                        "m4a" -> tr("Mesmo som do MP3 com arquivo menor. Toca no iPhone e no Android.")
                        "wav" -> tr("Sem compressão nenhuma. O arquivo fica bem maior.")
                        else -> tr("Copia o som exatamente como está no vídeo, sem perder nada. Fica pronto na hora.")
                    },
                    color = p.textoSuave, fontSize = 14.sp, lineHeight = 19.sp,
                )
                if (aj.formato == "mp3" || aj.formato == "m4a") {
                    Spacer(Modifier.height(12.dp))
                    val topo = if (aj.formato == "m4a") "256" else "320"
                    LinhaSegmentos(
                        tr("Qualidade"), if (aj.kbps == topo) tr("Máxima qualidade.") else null,
                        listOf("128" to tr("128 kbps"), "192" to tr("192 kbps"), topo to tr("{0} kbps", topo)),
                        aj.kbps,
                    ) { if (!trabalhando) aj.kbps = it }
                }
                val est = when (aj.formato) {
                    "wav" -> (info.duracaoS * (if (info.taxa > 0) info.taxa else 44100) * 4).toLong()
                    "original" -> -1L
                    else -> (info.duracaoS * aj.kbps.toInt() * 1000 / 8).toLong()
                }
                if (est > 0) Text(tr("Tamanho aproximado: ") + tamanhoTexto(est), color = p.textoSuave, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
                if (info.kbpsAudio in 1 until 300 && (aj.formato == "mp3" || aj.formato == "m4a") && aj.kbps.toInt() > info.kbpsAudio + 40) {
                    Aviso(tr("O som original tem cerca de {0} kbps. Converter em {1} kbps não deixa o som melhor que o original, só o arquivo maior.", info.kbpsAudio, aj.kbps))
                }
            }
            "video" -> {
                Column(Modifier.padding(top = 8.dp)) {
                    EscolhaRadio(tr("Para WhatsApp"), tr("Leve, até 720p. Abre rápido em qualquer celular."), aj.preset == "whatsapp", !trabalhando) { aj.preset = "whatsapp" }
                    EscolhaRadio(tr("Para Instagram e TikTok"), tr("1080p com alta qualidade, sem pesar demais."), aj.preset == "redes", !trabalhando) { aj.preset = "redes" }
                    EscolhaRadio(tr("Caber em um tamanho"), tr("Você escolhe o tamanho máximo do arquivo."), aj.preset == "tamanho", !trabalhando) { aj.preset = "tamanho" }
                }
                Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    if (aj.preset == "tamanho") Pilulas(listOf("16" to "16 MB", "25" to "25 MB", "50" to "50 MB", "100" to "100 MB"), aj.alvoMb) { if (!trabalhando) aj.alvoMb = it }
                    if (plano != null) {
                        val depois = if (plano.jaELeve || jaELeve) "" else
                            "\n" + tr("Depois: cerca de ") + tamanhoTexto(plano.estimativaBytes) + " · ${plano.largura}×${plano.altura}"
                        Text(
                            tr("Antes: ") + (if (info.tamanhoBytes > 0) tamanhoTexto(info.tamanhoBytes) else "?") + " · ${info.larguraTela}×${info.alturaTela}" + depois,
                            color = p.texto, fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp),
                        )
                        if (!plano.jaELeve) plano.aviso?.let { Aviso(it) }
                        else if (plano.naoCabe && soConverter) Aviso(tr("Não dá para caber em {0} MB: dá só para converter, sem ficar menor.", aj.alvoMb))
                    }
                }
            }
            else -> Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                if (uri != null && info.duracaoS >= 0.6) {
                    EscolherTrecho(
                        uri = uri, duracaoS = info.duracaoS, inicio = aj.gifInicio, fim = aj.gifFim,
                        maximoS = 10.0, habilitado = !trabalhando, telaGif = true,
                    ) { a, b -> aj.gifInicio = a; aj.gifFim = b }
                }
                LinhaSegmentos(tr("Tamanho"), tr("Pequeno é melhor para mandar em conversa."), listOf("320" to tr("Pequeno"), "480" to tr("Médio")), aj.gifTamanho) { if (!trabalhando) aj.gifTamanho = it }
            }
        }
    }
}

/** Uma das saídas do conversor: a palavra grande e o que ela faz. Sem [aoClicar] é só explicação. */
@Composable
private fun Saida(sigla: String, nome: String, para: String, aoClicar: (() -> Unit)? = null) {
    val p = LocalPaleta.current
    Column {
        Linha()
        Row(
            Modifier.fillMaxWidth()
                .then(if (aoClicar != null) Modifier.clickable(role = Role.Button, onClick = aoClicar) else Modifier)
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // a coluna da palavra acompanha o tamanho da letra do aparelho
            val largura = with(LocalDensity.current) { 112.sp.toDp() }
            Text(sigla, color = p.texto, fontSize = 36.sp, lineHeight = 38.sp, fontFamily = FonteTitulo, fontWeight = FontWeight.ExtraBold, maxLines = 1, modifier = Modifier.width(largura))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(nome, color = p.texto, fontSize = 18.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold)
                Text(para, color = p.textoSuave, fontSize = 15.sp, lineHeight = 20.sp)
            }
            if (aoClicar != null) Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = p.textoSuave)
        }
    }
}
