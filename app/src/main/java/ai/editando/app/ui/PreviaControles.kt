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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** O som da prévia fica como a pessoa deixou, mesmo trocando de vídeo ou de tela. */
object EstadoPrevia {
    var mudo by mutableStateOf(false)
}

/** Um instante do vídeo final de volta para o vídeo original (o contrário de paraSaida). */
internal fun Plano.paraEntrada(s: Double): Double {
    var resta = s.coerceAtLeast(0.0) * velocidade
    for (tr in trechos) {
        val d = tr.fim - tr.inicio
        if (resta <= d) return tr.inicio + resta
        resta -= d
    }
    return trechos.lastOrNull()?.fim ?: 0.0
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
) {
    val pos by rememberUpdatedState(posicao)
    val dur by rememberUpdatedState(duracao)
    val tocar by rememberUpdatedState(aoTocar)
    val arrastar by rememberUpdatedState(aoArrastar)
    val soltar by rememberUpdatedState(aoSoltar)
    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures(onTap = { tocar() }) }
            .pointerInput(Unit) {
                var alvo = 0.0
                detectHorizontalDragGestures(
                    onDragStart = { alvo = pos },
                    onDragEnd = { soltar() },
                    onDragCancel = { soltar() },
                ) { mudanca, dx ->
                    mudanca.consume()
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
        } else if (!tocando) {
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
    val dur by rememberUpdatedState(duracao)
    val arrastar by rememberUpdatedState(aoArrastar)
    val soltar by rememberUpdatedState(aoSoltar)
    Row(
        Modifier.fillMaxWidth().height(44.dp),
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
        val fracao = if (duracao > 0) (posicao / duracao).toFloat().coerceIn(0f, 1f) else 0f
        Canvas(
            Modifier
                .weight(1f)
                .height(44.dp)
                .padding(horizontal = 8.dp)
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
            drawCircle(Color.White, 7.dp.toPx(), Offset(x, y))
        }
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
