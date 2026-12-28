package ai.editando.app.ui

import ai.editando.app.tr

import android.app.Activity
import android.media.MediaPlayer
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.editando.app.kit.ArquivoSalvo
import ai.editando.app.kit.CanceladoException
import ai.editando.app.kit.Galeria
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
            containerColor = p.roxo, contentColor = p.sobreRoxo,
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
    Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Text(t.etapa, color = p.texto, fontSize = 18.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        // Relógio: atualiza a cada segundo, para a pessoa ver que o app está trabalhando.
        var agora by remember { mutableLongStateOf(System.currentTimeMillis()) }
        LaunchedEffect(t.inicio) {
            while (true) { agora = System.currentTimeMillis(); delay(1000) }
        }
        val segundos = ((agora - t.inicio) / 1000).coerceAtLeast(0)
        val tempo = "%d:%02d".format(segundos / 60, segundos % 60)
        val porcento = (t.progresso * 100).toInt()
        val barra = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50))
        if (porcento < 1) {
            // Ainda sem porcentagem: barra animada (não fica parada em 0%).
            LinearProgressIndicator(color = p.roxo, trackColor = p.superficie, modifier = barra)
        } else {
            LinearProgressIndicator(progress = { t.progresso }, color = p.roxo, trackColor = p.superficie, modifier = barra)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                (if (porcento < 1) tr("Trabalhando…") else "$porcento%") + " · " + tempo +
                    if (t.detalhe.isNotEmpty()) " · " + t.detalhe else "",
                color = p.textoSuave, fontSize = 14.sp, modifier = Modifier.weight(1f),
            )
            LinkSublinhado(tr("Cancelar"), aoClicar = { t.cancelar() })
        }
        Text(tr("Deixe o app aberto até terminar."), color = p.textoSuave, fontSize = 13.sp)
    }
}

/** [aoTentar] nulo = a tela já tem o seu próprio botão de tentar de novo. */
@Composable
fun CartaoErro(texto: String, aoTentar: (() -> Unit)?) {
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
        if (aoTentar != null) TextButton(onClick = aoTentar) { Text(tr("Tentar de novo"), color = p.roxoTexto) }
    }
}

/** Arquivo pronto: tocar (se for áudio), abrir e enviar. [principal] = "Enviar" é a ação principal da tela. */
@Composable
fun CartaoPronto(titulo: String, a: ArquivoSalvo, principal: Boolean = true) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        Text(titulo, color = p.texto, fontSize = 22.sp, lineHeight = 26.sp, fontFamily = FonteSecao, fontWeight = FontWeight(750), modifier = Modifier.padding(top = 18.dp))
        Text(tamanhoTexto(a.tamanho) + tr(" · salvo em ") + a.ondeFica, color = p.textoSuave, fontSize = 14.sp, lineHeight = 19.sp, modifier = Modifier.padding(top = 2.dp, bottom = 12.dp))
        if (a.mime.startsWith("audio/")) {
            TocadorAudio(a.uri)
            Spacer(Modifier.height(10.dp))
        }
        if (principal) {
            BotaoAcao(tr("Enviar")) { Galeria.compartilhar(ctx, a) }
            Spacer(Modifier.height(10.dp))
            BotaoSegundo(tr("Abrir")) { Galeria.abrir(ctx, a) }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BotaoSegundo(tr("Abrir"), Modifier.weight(1f)) { Galeria.abrir(ctx, a) }
                BotaoSegundo(tr("Enviar"), Modifier.weight(1f)) { Galeria.compartilhar(ctx, a) }
            }
        }
        Linha(Modifier.padding(top = 18.dp))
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
            Icon(if (tocando) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, contentDescription = if (tocando) tr("Pausar") else tr("Ouvir"), tint = p.sobreRoxo)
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
