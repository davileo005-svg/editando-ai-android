package ai.editando.app.ui

import ai.editando.app.tr

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** O som da prévia fica como a pessoa deixou, mesmo trocando de vídeo ou de tela. */
object EstadoPrevia {
    var mudo by mutableStateOf(false)
    /** A pessoa está ouvindo uma música da lista: a prévia espera. */
    var calar by mutableStateOf(false)
    /** Pedido para pausar (a pessoa escolheu uma coisa para mudar). */
    var parar by mutableStateOf(false)
    /** A imagem por cima que a pessoa está arrumando. */
    var imagem by mutableStateOf<Int?>(null)
    /** A imagem que está na ponta do dedo agora. */
    var mexendo by mutableStateOf<Int?>(null)
    /** A pessoa tocou numa imagem do vídeo: pede para abrir a aba dela. */
    var abrirImagem by mutableStateOf(false)
    /** Pedido para abrir "Mudar uma parte" neste ponto. */
    var mudarParte by mutableStateOf(false)
    /** Qual aba está aberta: diz o que a prévia mostra por cima. */
    var aba by mutableStateOf<Ferramenta?>(null)
    /** Pedido para mostrar um ponto do vídeo final (tocar numa cena, por exemplo). */
    var irPara by mutableStateOf<Double?>(null)
}

/** "0:07" a partir de segundos. */
private fun relogio(s: Double): String {
    val t = s.coerceAtLeast(0.0).toInt()
    return "%d:%02d".format(t / 60, t % 60)
}

/**
 * Camada de toque em cima da prévia: um toque pausa ou volta a tocar,
 * e arrastar o dedo para os lados volta ou avança o vídeo.
 */
@Composable
fun ToquePrevia(
    tocando: Boolean,
    arrastando: Boolean,
    posicao: Double,
    duracao: Double,
    aoTocar: () -> Unit,
    aoArrastar: (Double) -> Unit,
    aoSoltar: () -> Unit,
    /** O triângulo no meio, com o vídeo parado. */
    mostrarBotao: Boolean = true,
    /** Onde a pessoa tocou, de 0 a 1. Devolve verdadeiro quando o toque já teve dono (uma imagem, por exemplo). */
    aoTocarEm: (Float, Float) -> Boolean = { _, _ -> false },
) {
    val onde by rememberUpdatedState(aoTocarEm)
    val descricao = tr("Prévia do vídeo")
    val pos by rememberUpdatedState(posicao)
    val dur by rememberUpdatedState(duracao)
    val tocar by rememberUpdatedState(aoTocar)
    val arrastar by rememberUpdatedState(aoArrastar)
    val soltar by rememberUpdatedState(aoSoltar)
    Box(
        Modifier
            .fillMaxSize()
            .semantics { contentDescription = descricao }
            .pointerInput(Unit) { detectTapGestures(onTap = { if (!onde(it.x / size.width, it.y / size.height)) tocar() }) }
            .pointerInput(Unit) {
                var alvo = 0.0
                // começou em cima de uma imagem: escolhe a imagem, em vez de andar no vídeo
                var daImagem = false
                detectHorizontalDragGestures(
                    onDragStart = { alvo = pos; daImagem = onde(it.x / size.width, it.y / size.height) },
                    onDragEnd = { if (!daImagem) soltar() },
                    onDragCancel = { if (!daImagem) soltar() },
                ) { mudanca, dx ->
                    mudanca.consume()
                    if (daImagem) return@detectHorizontalDragGestures
                    // a largura da prévia vale o vídeo todo (até 30 s, para não pular demais nos longos)
                    alvo = (alvo + dx / size.width.coerceAtLeast(1) * minOf(dur, 30.0)).coerceIn(0.0, dur)
                    arrastar(alvo)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (arrastando) {
            Text(
                relogio(posicao),
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.6f))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            )
        } else if (!tocando && mostrarBotao) {
            Box(
                Modifier.size(54.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
            }
        }
    }
}

/** Barra embaixo da prévia: tocar/pausar, linha do tempo para arrastar, tempo e som. */
@Composable
fun BarraPrevia(
    tocando: Boolean,
    mudo: Boolean,
    posicao: Double,
    duracao: Double,
    aoTocar: () -> Unit,
    aoMudo: () -> Unit,
    aoArrastar: (Double) -> Unit,
    aoSoltar: () -> Unit,
) {
    val p = LocalPaleta.current
    Row(
        Modifier.fillMaxWidth().height(48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp).clip(CircleShape).clickable { aoTocar() }, contentAlignment = Alignment.Center) {
            Icon(
                if (tocando) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                contentDescription = if (tocando) tr("Pausar") else tr("Tocar"),
                tint = p.texto,
                modifier = Modifier.size(26.dp),
            )
        }
        LinhaDoTempo(posicao, duracao, aoArrastar, aoSoltar, Modifier.weight(1f))
        Text(relogio(posicao) + " / " + relogio(duracao), color = p.textoSuave, fontSize = 12.sp, maxLines = 1)
        Box(Modifier.size(44.dp).clip(CircleShape).clickable { aoMudo() }, contentAlignment = Alignment.Center) {
            Icon(
                if (mudo) Icons.AutoMirrored.Outlined.VolumeOff else Icons.AutoMirrored.Outlined.VolumeUp,
                contentDescription = if (mudo) tr("Ligar o som") else tr("Tirar o som"),
                tint = if (mudo) p.textoSuave else p.texto,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/** A linha do tempo fina das prévias (a do editor e a da montagem de modelo): toque ou arraste. */
@Composable
fun LinhaDoTempo(posicao: Double, duracao: Double, aoArrastar: (Double) -> Unit, aoSoltar: () -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPaleta.current
    val dur by rememberUpdatedState(duracao)
    val arrastar by rememberUpdatedState(aoArrastar)
    val soltar by rememberUpdatedState(aoSoltar)
    val fracao = if (duracao > 0) (posicao / duracao).toFloat().coerceIn(0f, 1f) else 0f
    Canvas(
        modifier
            .height(48.dp)
            .padding(horizontal = 8.dp)
            // o leitor de tela também consegue dizer o ponto e mudar
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(fracao, 0f..1f)
                setProgress { v -> arrastar(v.coerceIn(0f, 1f) * dur); soltar(); true }
            }
            .pointerInput(Unit) {
                fun tempo(x: Float) = (x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f) * dur
                awaitEachGesture {
                    val dedo = awaitFirstDown()
                    arrastar(tempo(dedo.position.x))
                    horizontalDrag(dedo.id) {
                        arrastar(tempo(it.position.x))
                        it.consume()
                    }
                    soltar()
                }
            },
    ) {
        val esp = 4.dp.toPx()
        val y = size.height / 2f
        val x = size.width * fracao
        drawRoundRect(p.borda, Offset(0f, y - esp / 2), Size(size.width, esp), CornerRadius(esp))
        drawRoundRect(p.roxo, Offset(0f, y - esp / 2), Size(x, esp), CornerRadius(esp))
        drawCircle(if (p.escuro) Color.White else p.roxo, 7.dp.toPx(), Offset(x, y))
    }
}
