package ai.editando.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * Entrada em sequência: o elemento aparece subindo um pouco, depois de [atrasoMs].
 * Usado para as telas "montarem" item por item em vez de surgirem de uma vez.
 */
fun Modifier.entrada(atrasoMs: Int = 0, distancia: Float = 36f): Modifier = composed {
    val v = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(atrasoMs.toLong())
        v.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
    }
    graphicsLayer {
        alpha = v.value
        translationY = (1f - v.value) * distancia
    }
}

/** Clique com "apertão": o elemento encolhe um pouco enquanto o dedo está em cima. */
fun Modifier.toque(habilitado: Boolean = true, aoClicar: () -> Unit): Modifier = composed {
    val fonte = remember { MutableInteractionSource() }
    val apertado by fonte.collectIsPressedAsState()
    val escala by animateFloatAsState(
        if (apertado) 0.96f else 1f,
        spring(dampingRatio = 0.5f, stiffness = 600f),
        label = "toque",
    )
    graphicsLayer { scaleX = escala; scaleY = escala }
        .clickable(interactionSource = fonte, indication = null, enabled = habilitado) { aoClicar() }
}

/** Pulsação suave (para chamar atenção a um botão ou selo). */
@Composable
fun pulso(min: Float = 0.97f, max: Float = 1.03f, ms: Int = 900): Float {
    val t = rememberInfiniteTransition(label = "pulso")
    val v by t.animateFloat(
        min, max,
        infiniteRepeatable(tween(ms, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulso",
    )
    return v
}

/**
 * Legenda "palavra por palavra" que fica rodando, igual às legendas que o app gera:
 * a palavra falada no momento fica destacada e dá um pulinho.
 * Cada frase aparece inteira e as palavras vão acendendo uma por uma.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LegendaAnimada(
    frases: List<String>,
    modifier: Modifier = Modifier,
    tamanho: TextUnit = 22.sp,
    corDestaque: Color = LimaoMarca,
    corTextoDestaque: Color = PretoMarca,
    corTexto: Color = Color.White,
    msPorPalavra: Long = 380,
    repetir: Boolean = true,
    aoTerminar: (() -> Unit)? = null,
) {
    var frase by remember { mutableIntStateOf(0) }
    var palavra by remember { mutableIntStateOf(0) }
    val palavras = frases.getOrElse(frase) { "" }.split(" ").filter { it.isNotBlank() }

    LaunchedEffect(frases) {
        while (true) {
            for (f in frases.indices) {
                frase = f
                val n = frases[f].split(" ").count { it.isNotBlank() }
                for (i in 0 until n) {
                    palavra = i
                    delay(msPorPalavra)
                }
                delay(msPorPalavra / 2)
            }
            if (!repetir) {
                aoTerminar?.invoke()
                break
            }
        }
    }

    FlowRow(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        palavras.forEachIndexed { i, w ->
            val ativa = i == palavra
            val ja = i <= palavra
            val escala by animateFloatAsState(
                if (ativa) 1.12f else 1f,
                spring(dampingRatio = 0.45f, stiffness = 500f),
                label = "palavra",
            )
            Box(
                Modifier
                    .graphicsLayer {
                        scaleX = escala; scaleY = escala
                        alpha = if (ja) 1f else 0.35f
                    }
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (ativa) corDestaque else Color.Transparent)
                    .padding(horizontal = 5.dp, vertical = 1.dp),
            ) {
                Text(
                    w.uppercase(),
                    color = if (ativa) corTextoDestaque else corTexto,
                    fontSize = tamanho,
                    fontFamily = FonteTitulo,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    lineHeight = tamanho * 1.1f,
                )
            }
        }
    }
}
