package ai.editando.app.ui

import ai.editando.app.tr

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Celular de exemplo: um "vídeo" escuro com luz se mexendo devagar,
 * barra de progresso no topo e a legenda palavra por palavra rodando.
 */
@Composable
fun CelularDemo(modifier: Modifier = Modifier, frases: List<String> = FRASES_DEMO) {
    val t = rememberInfiniteTransition(label = "demo")
    val luz by t.animateFloat(0f, 1f, infiniteRepeatable(tween(5200, easing = LinearEasing), RepeatMode.Reverse), label = "luz")
    val progresso by t.animateFloat(0f, 1f, infiniteRepeatable(tween(7000, easing = LinearEasing)), label = "prog")

    Box(
        modifier
            .aspectRatio(9f / 16f)
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF2A2140), Color(0xFF15131C), Color(0xFF0E0D12)),
                    start = androidx.compose.ui.geometry.Offset(0f, 600f * luz),
                    end = androidx.compose.ui.geometry.Offset(900f, 1600f),
                ),
            )
            .border(1.5.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(26.dp)),
    ) {
        // "pessoa" estilizada: só uma silhueta suave, sem desenho de rosto
        Box(
            Modifier
                .align(Alignment.Center)
                .padding(bottom = 40.dp)
                .size(86.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.06f)),
        )
        // barra de progresso
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp, start = 12.dp, end = 12.dp)
                .fillMaxWidth()
                .height(3.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.18f)),
        ) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(progresso).background(Color.White))
        }
        LegendaAnimada(
            frases = frases,
            tamanho = 17.sp,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = 110.dp, start = 10.dp, end = 10.dp),
        )
    }
}

val FRASES_DEMO = listOf(
    tr("esse vídeo foi editado sozinho"),
    tr("legenda cortes e efeitos"),
    tr("em poucos minutos"),
)
