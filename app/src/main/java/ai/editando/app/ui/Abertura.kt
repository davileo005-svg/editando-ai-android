package ai.editando.app.ui

import ai.editando.app.tr

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.editando.app.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Curva "expo" usada em motion de edição: começa rápido e pousa suave. */
private val Expo = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

/**
 * Abertura do app, no estilo das edições que estão em alta:
 *
 * 1. Um ponto branco aparece no centro (o "cursor" das edições de motion).
 * 2. O ponto estoura em três faixas gigantes com a palavra EDITANDO
 *    (cheia, contorno, cheia), correndo em sentidos opostos.
 * 3. Por cima entra a frase: "seu vídeo," em itálico fino + "editado." enorme em verde-limão.
 * 4. Tudo some e fica a logo com o nome.
 *
 * [curta] = true nas próximas vezes que o app abre: só a logo, rápido (cerca de 1 s).
 */
@Composable
fun Abertura(curta: Boolean = false, aoTerminar: () -> Unit) {
    val ponto = remember { Animatable(0f) }
    val faixas = remember { Animatable(0f) }      // presença das faixas (0..1)
    val corrida = remember { Animatable(0f) }     // deslocamento das faixas
    val frase1 = remember { Animatable(0f) }
    val frase2 = remember { Animatable(0f) }
    val cena = remember { Animatable(1f) }        // some com faixas + frase
    val logo = remember { Animatable(0f) }
    val nome = remember { Animatable(0f) }
    val saida = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        if (curta) {
            cena.snapTo(0f)
            launch { logo.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 300f)) }
            delay(150)
            nome.animateTo(1f, tween(380, easing = Expo))
            delay(380)
            saida.animateTo(0f, tween(260))
            aoTerminar()
            return@LaunchedEffect
        }

        ponto.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 420f))
        delay(180)
        // o ponto "estoura" e as faixas aparecem
        launch { ponto.animateTo(0f, tween(220)) }
        launch { corrida.animateTo(1f, tween(2600, easing = LinearEasing)) }
        launch { faixas.animateTo(1f, tween(420, easing = Expo)) }
        delay(320)
        launch { frase1.animateTo(1f, tween(460, easing = Expo)) }
        delay(260)
        launch { frase2.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 380f)) }
        delay(820)
        // a cena sai e a logo pousa
        launch { cena.animateTo(0f, tween(320)) }
        delay(120)
        launch { logo.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 300f)) }
        delay(160)
        nome.animateTo(1f, tween(420, easing = Expo))
        delay(520)
        saida.animateTo(0f, tween(300))
        aoTerminar()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(PretoMarca)
            .graphicsLayer {
                alpha = saida.value
                val s = 1f + (1f - saida.value) * 0.05f
                scaleX = s; scaleY = s
            },
        contentAlignment = Alignment.Center,
    ) {
        // Faixas de palavra gigante
        if (faixas.value > 0f) {
            Column(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = faixas.value * cena.value },
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Faixa(desloc = -corrida.value, entrada = faixas.value, contorno = false, opacidade = 0.92f)
                Faixa(desloc = corrida.value, entrada = faixas.value, contorno = true, opacidade = 0.55f)
                Faixa(desloc = -corrida.value * 0.8f, entrada = faixas.value, contorno = false, opacidade = 0.92f)
            }
            // véu escuro no meio para a frase ler bem
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = frase1.value * 0.55f * cena.value }
                    .background(PretoMarca),
            )
        }

        // Frase: itálico fino + palavra enorme
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer { alpha = cena.value },
        ) {
            Text(
                tr("seu vídeo,"),
                color = Color.White,
                fontSize = 34.sp,
                fontFamily = FonteSerifa,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.Normal,
                modifier = Modifier.graphicsLayer {
                    alpha = frase1.value
                    translationY = (1f - frase1.value) * 40f
                },
            )
            Text(
                "editado.",
                color = LimaoMarca,
                fontSize = 72.sp,
                lineHeight = 72.sp,
                fontFamily = FonteTitulo,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-2.5).sp,
                modifier = Modifier.graphicsLayer {
                    alpha = frase2.value.coerceIn(0f, 1f)
                    val s = 1.35f - 0.35f * frase2.value
                    scaleX = s; scaleY = s
                },
            )
        }

        // Ponto branco (cursor)
        Box(
            Modifier
                .size(18.dp)
                .graphicsLayer {
                    val v = ponto.value
                    scaleX = v; scaleY = v
                    alpha = v.coerceIn(0f, 1f)
                }
                .clip(CircleShape)
                .background(Color.White),
        )

        // Logo final
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painterResource(R.drawable.logo_nova),
                contentDescription = null,
                modifier = Modifier
                    .size(92.dp)
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(24.dp))
                    .graphicsLayer {
                        val v = logo.value
                        val s = 0.5f + 0.5f * v
                        scaleX = s; scaleY = s
                        alpha = v.coerceIn(0f, 1f)
                    },
            )
            Spacer(Modifier.height(18.dp))
            Text(
                "Editando.ai",
                color = Color.White,
                fontSize = 32.sp,
                fontFamily = FonteTitulo,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.8).sp,
                modifier = Modifier.graphicsLayer {
                    alpha = nome.value
                    translationY = (1f - nome.value) * 30f
                },
            )
        }
    }
}

/** Uma faixa com a palavra repetida, larga o bastante para atravessar a tela correndo. */
@Composable
private fun Faixa(desloc: Float, entrada: Float, contorno: Boolean, opacidade: Float) {
    val estilo = if (contorno) {
        TextStyle(drawStyle = Stroke(width = 3f))
    } else {
        TextStyle()
    }
    Text(
        tr("EDITANDO  EDITANDO  EDITANDO"),
        color = Color.White.copy(alpha = opacidade),
        fontSize = 96.sp,
        lineHeight = 92.sp,
        fontFamily = FonteTitulo,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-3).sp,
        maxLines = 1,
        softWrap = false,
        style = estilo,
        modifier = Modifier
            .wrapContentWidth(unbounded = true)
            .graphicsLayer {
                // corre ~1/3 da largura da faixa e entra de baixo
                translationX = desloc * size.width * 0.18f
                translationY = (1f - entrada) * 60f
            },
    )
}
