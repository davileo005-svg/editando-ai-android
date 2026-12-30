package ai.editando.app.ui

import ai.editando.app.tr
import android.graphics.Bitmap
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

/*
 * O que dá vida ao app sem atrapalhar: o papel picado de quando o vídeo fica pronto, a cena que mostra o que o app está
 * fazendo enquanto a pessoa espera e a escolha que responde ao dedo. Tudo curto; nada segura a pessoa.
 */

private val CORES_FESTA = listOf(Color(0xFFCDB4FF), Color(0xFFFFD60A), Color(0xFFFFFFFF), Color(0xFF3FCF8E), Color(0xFFFF7A59))

/** Os vídeos que já foram comemorados: girar o celular ou voltar da análise não solta o papel de novo. */
private val comemorados = HashSet<String>()

/** Papel picado que estoura dos dois lados e cai, uma vez só por vídeo. */
@Composable
fun PapelPicado(chave: String, modifier: Modifier = Modifier) {
    val jaFoi = remember(chave) { !comemorados.add(chave) }
    if (jaFoi) return
    val t = remember(chave) { Animatable(0f) }
    var acabou by remember(chave) { mutableStateOf(false) }
    val toque = LocalHapticFeedback.current
    LaunchedEffect(chave) {
        try { toque.performHapticFeedback(HapticFeedbackType.LongPress) } catch (_: Throwable) {}
        t.animateTo(1f, tween(2600, easing = LinearEasing))
        acabou = true
    }
    if (acabou) return
    class Papel(val lado: Int, val forca: Float, val subida: Float, val giro: Float, val gira: Float, val cor: Color, val tam: Float, val balanca: Float)
    val papeis = remember(chave) {
        val r = Random(chave.hashCode())
        List(84) { Papel(if (it % 2 == 0) -1 else 1, 0.25f + r.nextFloat() * 0.75f, 0.55f + r.nextFloat() * 0.55f, r.nextFloat() * 360, (r.nextFloat() - 0.5f) * 1400, CORES_FESTA[r.nextInt(CORES_FESTA.size)], 0.6f + r.nextFloat() * 0.8f, r.nextFloat() * 6.28f) }
    }
    Canvas(modifier.fillMaxSize()) {
        val s = t.value * 2.6f
        for (p in papeis) {
            // sai de baixo, dos lados, sobe rápido e desce planando
            val x0 = if (p.lado < 0) -0.02f * size.width else 1.02f * size.width
            val vx = -p.lado * p.forca * size.width * 0.72f
            val ar = (1f - Math.exp(-2.2 * s).toFloat()) / 2.2f
            val x = x0 + vx * ar * 2.0f + sin(s * 3.2f + p.balanca) * 10.dp.toPx()
            val y = size.height * 0.62f - p.subida * size.height * 1.55f * ar + size.height * 0.17f * s * s
            val alfa = (1f - (t.value - 0.75f) / 0.25f).coerceIn(0f, 1f)
            val w = 8.dp.toPx() * p.tam
            // a folha vira no ar: fica fina e volta
            val h = 12.dp.toPx() * p.tam * (0.15f + 0.85f * abs(cos(s * 5f + p.balanca)))
            rotate(p.giro + p.gira * s * 0.4f, Offset(x, y)) { drawRoundRect(p.cor, Offset(x - w / 2, y - h / 2), Size(w, h), CornerRadius(1.5.dp.toPx()), alpha = alfa) }
        }
    }
}

/** Cresce um tiquinho quando é a escolhida, com um toque no dedo. */
@Composable
fun Modifier.escolhido(sel: Boolean): Modifier {
    val z by animateFloatAsState(if (sel) 1.04f else 1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium), label = "escolhido")
    return graphicsLayer { scaleX = z; scaleY = z }
}

/**
 * O que o app está fazendo agora, desenhado: 0 = abrir o vídeo, 1 = ouvir a fala (a onda passa e os silêncios caem),
 * 2 = montar (o quadro aproxima e a legenda entra palavra por palavra).
 */
@Composable
fun CenaDoTrabalho(capa: Bitmap?, fase: Int, comEdicao: Boolean) {
    val frases = when (fase) {
        0 -> listOf(tr("Abrindo o que você gravou"))
        1 -> listOf(tr("Ouvindo cada palavra"), tr("Marcando os silêncios"), tr("Achando gaguejadas e repetições"))
        else -> if (comEdicao) listOf(tr("Escolhendo o estilo que combina"), tr("Marcando onde o zoom entra"), tr("Colocando a legenda no tempo certo"), tr("Escolhendo os sons")) else listOf(tr("Colocando a legenda no tempo certo"))
    }
    var qual by remember(fase) { mutableStateOf(0) }
    LaunchedEffect(fase) { while (true) { delay(2600); qual = (qual + 1) % frases.size } }
    val anda = rememberInfiniteTransition(label = "trabalho").animateFloat(0f, 1f, infiniteRepeatable(tween(3600, easing = LinearEasing), RepeatMode.Restart), label = "anda")
    Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp).height(150.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFF26282C))) {
        if (capa != null) {
            val img = remember(capa) { capa.asImageBitmap() }
            Image(img, contentDescription = null, contentScale = ContentScale.Crop, alpha = 0.32f, modifier = Modifier.fillMaxSize().graphicsLayer {
                val z = if (fase >= 2) 1.06f + 0.16f * macio(anda.value) else 1.06f
                scaleX = z; scaleY = z
            })
        }
        Canvas(Modifier.fillMaxSize().padding(horizontal = 18.dp)) { if (fase >= 2) montando(anda.value) else ouvindo(anda.value, fase == 1) }
        Crossfade(frases[qual.coerceIn(0, frases.size - 1)], modifier = Modifier.align(Alignment.BottomStart).padding(start = 18.dp, bottom = 12.dp), label = "frase") {
            Text(it, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

private fun macio(x: Float): Float = (0.5f - 0.5f * cos(x * 2 * PI.toFloat()))

/** A altura fixa de cada barra da onda, com dois silêncios no meio. */
private val ONDA = FloatArray(44) { i -> if (i in 13..17 || i in 29..32) 0.05f else 0.28f + 0.72f * abs(sin(i * 1.7f) * 0.6f + sin(i * 0.63f + 1f) * 0.4f) }

private fun DrawScope.ouvindo(t: Float, cortando: Boolean) {
    val n = ONDA.size
    val passo = size.width / n
    val meio = size.height * 0.42f
    val alt = size.height * 0.27f
    val agulha = t * 1.15f * n
    for (i in 0 until n) {
        val silencio = ONDA[i] < 0.1f
        val passou = agulha > i
        val x = passo * (i + 0.5f)
        val pulo = (1f - abs(agulha - i) / 3f).coerceIn(0f, 1f)
        val h = alt * ONDA[i] * (1f + 0.35f * pulo)
        // o silêncio já ouvido cai para fora da onda
        val cai = if (cortando && silencio && passou) ((agulha - i) / 9f).coerceIn(0f, 1f) else 0f
        val cor = if (silencio) Color(0xFFFFC24B) else if (passou) LilasMarca else Color(0xFF6B7078)
        val grossura = passo * 0.52f
        val meiaAltura = if (silencio) alt * 0.10f else h
        drawRoundRect(cor, Offset(x - grossura / 2, meio - meiaAltura + cai * cai * size.height * 0.5f), Size(grossura, meiaAltura * 2), CornerRadius(grossura / 2), alpha = 1f - cai)
    }
    if (agulha < n) drawRoundRect(Color.White, Offset(agulha * passo, meio - alt * 1.25f), Size(2.5.dp.toPx(), alt * 2.5f), CornerRadius(2.dp.toPx()))
}

private fun DrawScope.montando(t: Float) {
    // os cantos do enquadramento fecham em cima da imagem
    val z = macio(t)
    val w = size.width * (0.94f - 0.22f * z)
    val h = size.height * (0.66f - 0.14f * z)
    val x = (size.width - w) / 2
    val y = size.height * 0.40f - h / 2
    val a = 16.dp.toPx()
    val g = 3.dp.toPx()
    for ((cx, cy, sx, sy) in listOf(floatArrayOf(x, y, 1f, 1f), floatArrayOf(x + w, y, -1f, 1f), floatArrayOf(x, y + h, 1f, -1f), floatArrayOf(x + w, y + h, -1f, -1f))) {
        drawLine(LilasMarca, Offset(cx, cy), Offset(cx + a * sx, cy), g)
        drawLine(LilasMarca, Offset(cx, cy), Offset(cx, cy + a * sy), g)
    }
    // e a legenda entra palavra por palavra (as larguras são de palavras de verdade, sem texto para não confundir)
    val larguras = floatArrayOf(0.13f, 0.09f, 0.20f, 0.15f)
    val total = larguras.sum() + 0.025f * (larguras.size - 1)
    var px = size.width * (0.5f - total / 2)
    larguras.forEachIndexed { i, l ->
        val e = ((t * 5.5f) - i * 0.8f).coerceIn(0f, 1f)
        val some = ((t - 0.88f) / 0.12f).coerceIn(0f, 1f)
        val k = e * (1f - some)
        val pw = size.width * l
        val ph = 15.dp.toPx()
        if (k > 0f) drawRoundRect(if (i == 2) Color(0xFFFFD60A) else Color.White, Offset(px + pw * (1 - k) / 2, size.height * 0.47f + (1 - k) * 10.dp.toPx()), Size(pw * k, ph * k), CornerRadius(5.dp.toPx()), alpha = k)
        px += pw + size.width * 0.025f
    }
}
