package ai.editando.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.editando.app.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Abertura do app: a logo entra, o nome sobe e uma linha carrega. Uns 2 segundos. */
@Composable
fun Abertura(aoTerminar: () -> Unit) {
    val logo = remember { Animatable(0f) }
    val nome = remember { Animatable(0f) }
    val linha = remember { Animatable(0f) }
    val saida = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        launch { logo.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 260f)) }
        delay(350)
        launch { nome.animateTo(1f, tween(500, easing = FastOutSlowInEasing)) }
        delay(250)
        linha.animateTo(1f, tween(750, easing = LinearOutSlowInEasing))
        delay(120)
        saida.animateTo(0f, tween(280))
        aoTerminar()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(RoxoMarca1, RoxoMarca2, Color(0xFF1A0F3D))))
            .graphicsLayer { alpha = saida.value },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painterResource(R.drawable.logo_app),
                contentDescription = null,
                modifier = Modifier
                    .size(96.dp)
                    .graphicsLayer {
                        val v = logo.value
                        scaleX = 0.5f + 0.5f * v
                        scaleY = 0.5f + 0.5f * v
                        alpha = v.coerceIn(0f, 1f)
                        rotationZ = (1f - v) * -12f
                    },
            )
            Spacer(Modifier.height(18.dp))
            Text(
                "Editando.ai",
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp,
                modifier = Modifier.graphicsLayer {
                    alpha = nome.value
                    translationY = (1f - nome.value) * 40f
                },
            )
            Spacer(Modifier.height(16.dp))
            Box(
                Modifier
                    .width(120.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.2f)),
            ) {
                Box(
                    Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(linha.value)
                        .background(Color.White),
                )
            }
        }
    }
}
