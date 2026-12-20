package ai.editando.app.ui

import ai.editando.app.tr

import android.app.Activity
import android.media.MediaPlayer
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.editando.app.kit.ArquivoSalvo
import ai.editando.app.kit.CanceladoException
import ai.editando.app.kit.Galeria
import ai.editando.app.kit.InfoMidia
import ai.editando.app.kit.tamanhoTexto
import ai.editando.app.kit.tempoTexto
import kotlinx.coroutines.delay

/** Um trabalho pesado em segundo plano, com etapa, progresso e cancelamento. */
class Tarefa {
    // ocioso, trabalhando, pronto, erro
    var estado by mutableStateOf("ocioso")
    var etapa by mutableStateOf("")
    var detalhe by mutableStateOf("")
    var progresso by mutableFloatStateOf(0f)
    var erro by mutableStateOf("")
    /** Quando a tarefa começou (para mostrar o tempo passando, mesmo antes do primeiro %). */
    var inicio by mutableLongStateOf(0L)
    @Volatile var cancelado = false
        private set
    private val handler = Handler(Looper.getMainLooper())
    val trabalhando get() = estado == "trabalhando"

    fun etapa(t: String) = handler.post { etapa = t; detalhe = "" }
    fun detalhe(t: String) = handler.post { detalhe = t }
    fun progresso(p: Float) = handler.post { progresso = p.coerceIn(0f, 1f) }

    fun rodar(trabalho: () -> Unit, aoTerminar: () -> Unit = {}) {
        if (trabalhando) return
        cancelado = false
        estado = "trabalhando"
        etapa = tr("Preparando"); detalhe = ""; progresso = 0f; erro = ""
        inicio = System.currentTimeMillis()
        Thread {
            try {
                trabalho()
                handler.post {
                    if (cancelado) estado = "ocioso" else { estado = "pronto"; aoTerminar() }
                }
            } catch (_: CanceladoException) {
                handler.post { estado = "ocioso" }
            } catch (e: Throwable) {
                val msg = (e.message ?: e.javaClass.simpleName).replaceFirstChar { it.uppercase() }
                handler.post {
                    if (cancelado) estado = "ocioso" else { erro = msg; estado = "erro" }
                }
            }
        }.start()
    }

    fun cancelar() { cancelado = true }

    /** Para a tarefa sem esperar (usado ao sair da tela). */
    fun resetar() { cancelado = true; estado = "ocioso" }
}

/** Esqueleto das telas do Kit: barra com voltar + conteúdo rolável. */
@Composable
fun TelaFerramenta(
    titulo: String,
    subtitulo: String,
    aoVoltar: () -> Unit,
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    val p = LocalPaleta.current
    BackHandler { aoVoltar() }
    Column(
        Modifier
            .fillMaxSize()
            .background(p.fundo)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = aoVoltar) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = tr("Voltar"), tint = p.texto)
            }
            Text(titulo, color = p.texto, fontSize = 22.sp, fontFamily = FonteTitulo, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.4).sp)
        }
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp),
        ) {
            Text(subtitulo, color = p.textoSuave, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 8.dp))
            conteudo()
        }
    }
}

/** Botões para escolher o arquivo (vídeo da galeria e/ou arquivo de áudio). */
@Composable
fun EscolherArquivo(aceitaAudio: Boolean, aceitaVideo: Boolean = true, aoEscolher: (Uri) -> Unit) {
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u -> u?.let(aoEscolher) }
    val arquivos = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> u?.let(aoEscolher) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 8.dp)) {
        if (aceitaVideo) {
            BotaoEscolha(Icons.Outlined.VideoLibrary, tr("Escolher vídeo da galeria"), tr("Vídeos do celular")) {
                galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
            }
        }
        if (aceitaAudio) {
            BotaoEscolha(
                if (aceitaVideo) Icons.Outlined.FolderOpen else Icons.Outlined.AudioFile,
                if (aceitaVideo) tr("Escolher arquivo de áudio ou vídeo") else tr("Escolher arquivo de áudio"),
                tr("MP3, M4A, WAV, OGG, MP4, MOV…"),
            ) {
                arquivos.launch(if (aceitaVideo) arrayOf("audio/*", "video/*") else arrayOf("audio/*"))
            }
        }
    }
}

@Composable
private fun BotaoEscolha(icone: ImageVector, titulo: String, detalhe: String, aoClicar: () -> Unit) {
    val p = LocalPaleta.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(p.superficie)
            .border(1.5.dp, p.roxo.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .clickable { aoClicar() }
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(p.roxoClaro), contentAlignment = Alignment.Center) {
            Icon(icone, contentDescription = null, tint = p.roxoTexto)
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(titulo, color = p.texto, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(detalhe, color = p.textoSuave, fontSize = 13.sp)
        }
    }
}

/** Mostra o arquivo escolhido. */
@Composable
fun CartaoArquivo(info: InfoMidia, miniatura: android.graphics.Bitmap?, aoTrocar: (() -> Unit)?) {
    val p = LocalPaleta.current
    Cartao {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)).background(p.roxoClaro),
                contentAlignment = Alignment.Center,
            ) {
                if (miniatura != null) {
                    Image(miniatura.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(if (info.temVideo) Icons.Outlined.VideoLibrary else Icons.Outlined.AudioFile, contentDescription = null, tint = p.roxoTexto)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(info.nome, color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val partes = buildList {
                    add(tempoTexto(info.duracaoS))
                    if (info.tamanhoBytes > 0) add(tamanhoTexto(info.tamanhoBytes))
                    if (info.temVideo) add("${info.larguraTela}×${info.alturaTela}")
                    else if (info.temAudio && info.kbpsAudio > 0) add(tr("{0} kbps", info.kbpsAudio))
                }
                Text(partes.joinToString(" · "), color = p.textoSuave, fontSize = 13.sp)
            }
            if (aoTrocar != null) TextButton(onClick = aoTrocar) { Text(tr("Trocar"), color = p.roxoTexto) }
        }
    }
}

/** Uma opção grande, com título e explicação (tipo "rádio"). */
@Composable
fun OpcaoGrande(titulo: String, descricao: String, selecionada: Boolean, icone: ImageVector? = null, habilitada: Boolean = true, aoClicar: () -> Unit) {
    val p = LocalPaleta.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (selecionada) p.roxoClaro else p.superficie)
            .border(1.5.dp, if (selecionada) p.roxo else p.borda, RoundedCornerShape(18.dp))
            .clickable(enabled = habilitada) { aoClicar() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icone != null) {
            Icon(icone, contentDescription = null, tint = if (habilitada) p.roxoTexto else p.textoSuave, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(titulo, color = if (habilitada) p.texto else p.textoSuave, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(descricao, color = p.textoSuave, fontSize = 13.sp, lineHeight = 18.sp)
        }
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (selecionada) p.destaque else Color.Transparent)
                .border(1.5.dp, if (selecionada) p.destaque else p.bordaCampo, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selecionada) Box(Modifier.size(8.dp).clip(CircleShape).background(p.sobreDestaque))
        }
    }
}

@Composable
fun BotaoPrincipal(texto: String, habilitado: Boolean = true, aoClicar: () -> Unit) {
    val p = LocalPaleta.current
    Button(
        onClick = aoClicar,
        enabled = habilitado,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = p.roxo, contentColor = Color.White,
            disabledContainerColor = p.superficie2, disabledContentColor = p.textoSuave,
        ),
        modifier = Modifier.fillMaxWidth().padding(top = 18.dp).height(56.dp),
    ) {
        Text(texto, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun Aviso(texto: String) {
    val p = LocalPaleta.current
    Text(
        texto,
        color = p.textoSuave,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(p.roxoClaro.copy(alpha = 0.6f))
            .padding(12.dp),
    )
}

/** Barra de progresso com a etapa atual e botão de cancelar. */
@Composable
fun CartaoProgresso(t: Tarefa) {
    val p = LocalPaleta.current
    ManterTelaLigada()
    Cartao(Modifier.padding(top = 12.dp)) {
        Text(t.etapa, color = p.texto, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        // Relógio: atualiza a cada segundo, para a pessoa ver que o app está trabalhando.
        var agora by remember { mutableLongStateOf(System.currentTimeMillis()) }
        LaunchedEffect(t.inicio) {
            while (true) { agora = System.currentTimeMillis(); delay(1000) }
        }
        val segundos = ((agora - t.inicio) / 1000).coerceAtLeast(0)
        val tempo = "%d:%02d".format(segundos / 60, segundos % 60)
        val porcento = (t.progresso * 100).toInt()
        if (porcento < 1) {
            // Ainda sem porcentagem: barra animada (não fica parada em 0%).
            LinearProgressIndicator(
                color = p.roxo,
                trackColor = p.borda,
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
            )
        } else {
            LinearProgressIndicator(
                progress = { t.progresso },
                color = p.roxo,
                trackColor = p.borda,
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                (if (porcento < 1) tr("Trabalhando…") else "$porcento%") + " · " + tempo +
                    if (t.detalhe.isNotEmpty()) " · " + t.detalhe else "",
                color = p.textoSuave, fontSize = 13.sp, modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { t.cancelar() }) { Text(tr("Cancelar"), color = p.erroTexto) }
        }
        Text(tr("Deixe o app aberto até terminar."), color = p.textoSuave, fontSize = 12.sp)
    }
}

@Composable
fun CartaoErro(texto: String, aoTentar: () -> Unit) {
    val p = LocalPaleta.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(p.erroFundo)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = p.erroTexto)
            Spacer(Modifier.width(10.dp))
            Text(tr("Não deu certo"), color = p.erroTexto, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(6.dp))
        Text(texto, color = p.texto, fontSize = 14.sp, lineHeight = 19.sp)
        TextButton(onClick = aoTentar) { Text(tr("Tentar de novo"), color = p.roxoTexto) }
    }
}

/** Arquivo pronto: tocar (se for áudio), abrir e enviar. */
@Composable
fun CartaoPronto(titulo: String, a: ArquivoSalvo) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    Cartao(Modifier.padding(top = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = p.verde)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(titulo, color = p.texto, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text(tamanhoTexto(a.tamanho) + tr(" · salvo em ") + a.ondeFica, color = p.textoSuave, fontSize = 13.sp)
            }
        }
        if (a.mime.startsWith("audio/")) {
            Spacer(Modifier.height(10.dp))
            TocadorAudio(a.uri)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = { Galeria.abrir(ctx, a) }, modifier = Modifier.weight(1f)) {
                Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, tint = p.roxoTexto, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr("Abrir"), color = p.roxoTexto)
            }
            Button(
                onClick = { Galeria.compartilhar(ctx, a) },
                colors = ButtonDefaults.buttonColors(containerColor = p.roxo, contentColor = Color.White),
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr("Enviar"))
            }
        }
    }
}

/** Tocador simples: play/pause e barra de tempo. */
@Composable
fun TocadorAudio(uri: Uri) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    var tocando by remember(uri) { mutableStateOf(false) }
    var pos by remember(uri) { mutableFloatStateOf(0f) }
    val player = remember(uri) {
        try { MediaPlayer().apply { setDataSource(ctx, uri); prepare(); setOnCompletionListener { tocando = false; pos = 0f } } } catch (_: Exception) { null }
    }
    DisposableEffect(uri) { onDispose { try { player?.release() } catch (_: Exception) {} } }
    LaunchedEffect(tocando) {
        while (tocando && player != null) {
            try { pos = player.currentPosition.toFloat() / player.duration.coerceAtLeast(1) } catch (_: Exception) {}
            delay(200)
        }
    }
    if (player == null) return
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(p.fundo).padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(p.roxo)
                .clickable {
                    if (tocando) { player.pause(); tocando = false } else { player.start(); tocando = true }
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(if (tocando) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, contentDescription = if (tocando) tr("Pausar") else tr("Ouvir"), tint = Color.White)
        }
        Spacer(Modifier.width(12.dp))
        LinearProgressIndicator(
            progress = { pos },
            color = p.roxo,
            trackColor = p.borda,
            modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(50)),
        )
        Spacer(Modifier.width(10.dp))
        Text(tempoTexto(player.duration / 1000.0), color = p.textoSuave, fontSize = 13.sp)
    }
}

/** Não deixa a tela apagar enquanto o trabalho roda. */
@Composable
fun ManterTelaLigada() {
    val ctx = LocalContext.current
    DisposableEffect(Unit) {
        val janela = (ctx as? Activity)?.window
        janela?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { janela?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
}

/** Título de seção dentro das telas do Kit. */
@Composable
fun TituloKit(texto: String) {
    val p = LocalPaleta.current
    Text(texto, color = p.texto, fontSize = 17.sp, fontFamily = FonteTitulo, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp, top = 22.dp, bottom = 10.dp))
}
