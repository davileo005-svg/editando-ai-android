package ai.editando.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.editando.app.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Abertura (uns 2,3 s): a logo entra com mola, o nome sobe e uma "linha do tempo"
 * de edição monta os clipes enquanto o cursor passa por cima. Depois tudo some.
 */
@Composable
fun Abertura(aoTerminar: () -> Unit) {
    val logo = remember { Animatable(0f) }
    val nome = remember { Animatable(0f) }
    val clipes = remember { Animatable(0f) }
    val cursor = remember { Animatable(0f) }
    val saida = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        launch { logo.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 240f)) }
        delay(300)
        launch { nome.animateTo(1f, tween(480, easing = FastOutSlowInEasing)) }
        delay(200)
        launch { clipes.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
        delay(250)
        cursor.animateTo(1f, tween(900, easing = LinearEasing))
        delay(100)
        saida.animateTo(0f, tween(300))
        aoTerminar()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(PretoMarca)
            .graphicsLayer { alpha = saida.value; scaleX = 1f + (1f - saida.value) * 0.06f; scaleY = scaleX },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painterResource(R.drawable.logo_app),
                contentDescription = null,
                modifier = Modifier
                    .size(92.dp)
                    .graphicsLayer {
                        val v = logo.value
                        scaleX = 0.4f + 0.6f * v
                        scaleY = 0.4f + 0.6f * v
                        alpha = v.coerceIn(0f, 1f)
                    },
            )
            Spacer(Modifier.height(20.dp))
            Text(
                "Editando.ai",
                color = Color.White,
                fontSize = 32.sp,
                fontFamily = FonteTitulo,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.8).sp,
                modifier = Modifier.graphicsLayer {
                    alpha = nome.value
                    translationY = (1f - nome.value) * 36f
                },
            )
            Spacer(Modifier.height(28.dp))
            LinhaDoTempo(clipes.value, cursor.value)
        }
    }
}

/** Mini linha do tempo: clipes coloridos entram e o cursor de reprodução corre por cima. */
@Composable
private fun LinhaDoTempo(montagem: Float, cursor: Float) {
    val cores = listOf(RoxoMarca1, Color(0xFF3A3550), LimaoMarca, Color(0xFF3A3550), RoxoMarca1)
    val larguras = listOf(0.22f, 0.14f, 0.26f, 0.12f, 0.20f)
    Canvas(Modifier.width(200.dp).height(26.dp)) {
        val gap = 4.dp.toPx()
        val total = size.width - gap * (larguras.size - 1)
        var x = 0f
        val h = 14.dp.toPx()
        val y = (size.height - h) / 2f
        larguras.forEachIndexed { i, l ->
            val w = total * l
            // cada clipe entra um pouco depois do anterior
            val local = ((montagem * (larguras.size + 1)) - i).coerceIn(0f, 1f)
            if (local > 0f) {
                drawRoundRect(
                    color = cores[i].copy(alpha = local),
                    topLeft = Offset(x, y + (1f - local) * 10f),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                )
            }
            x += w + gap
        }
        if (cursor > 0f) {
            val cx = size.width * cursor
            drawLine(Color.White, Offset(cx, 0f), Offset(cx, size.height), strokeWidth = 2.dp.toPx())
            drawCircle(Color.White, 3.5.dp.toPx(), Offset(cx, 0f))
        }
    }
}
