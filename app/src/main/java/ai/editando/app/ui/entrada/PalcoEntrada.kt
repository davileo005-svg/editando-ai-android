package ai.editando.app.ui.entrada

import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.ScrollState
import ai.editando.app.ui.FonteTexto
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.min

/** Cores do desenho da entrada (ela é sempre escura). */
internal object CoresEntrada {
    val Fundo = Color(0xFF17181A)
    val Caixa = Color(0xFF1F2123)
    val Marcada = Color(0xFF2A2638)
    val Borda = Color(0xFF2B2E32)
    val BordaCampo = Color(0xFF34373C)
    val BordaBotao = Color(0xFF45494F)
    val Lilas = Color(0xFFAD92FF)
    val Tinta = Color(0xFF1F2123)
    val Texto = Color(0xFFF2F3F5)
    val Claro = Color(0xFFC9CDD2)
    val Fraco = Color(0xFF9AA0A8)
    val Apagado = Color(0xFF8D939B)
    val Perigo = Color(0xFFFF8A84)
}

/** Letra da entrada, com as medidas como estão no desenho (tamanho, peso e altura da linha). */
internal fun letra(
    tamanho: Int,
    peso: Int = 400,
    cor: Color = CoresEntrada.Texto,
    linha: Int = (tamanho * 13 + 5) / 10,
    fonte: FontFamily = FonteTexto,
    alinhar: TextAlign = TextAlign.Center,
) = TextStyle(
    color = cor,
    fontSize = tamanho.sp,
    fontWeight = FontWeight(peso),
    fontFamily = fonte,
    lineHeight = linha.sp,
    letterSpacing = 0.sp,
    textAlign = alinhar,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

/** Quantos dp de verdade vale 1 ponto do desenho. */
internal val LocalEscalaPalco = staticCompositionLocalOf { 1f }

/** O menor lado de um alvo de toque, em pontos do desenho (nunca menos de 48 dp no aparelho). */
@Composable
internal fun alvoDeToque(noDesenho: Float = 44f) = max(noDesenho, 48f / LocalEscalaPalco.current).dp

/**
 * O "palco" da entrada: dentro dele 1 dp é 1 ponto do desenho de 390 x 844, então as medidas
 * do código são as mesmas do desenho. O desenho das barrinhas e os botões usam a mesma escala.
 *
 * O desenho já deixa 48 pontos em cima (barra do relógio) e 30 embaixo (barra de navegação):
 * só o que passar disso é descontado. Fica preso no alto, centralizado, com no máximo 460 dp
 * de largura (tablet). [escalaMinima] impede que a letra fique minúscula em tela baixa:
 * aí o meio da tela rola.
 */
@Composable
internal fun PalcoEntrada(
    escalaMinima: Float = 0.9f,
    conteudo: @Composable ColumnScope.(tecladoAberto: Boolean) -> Unit,
) {
    val tela = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxSize().background(CoresEntrada.Fundo)) {
        val largura = constraints.maxWidth.toFloat()
        val altura = constraints.maxHeight.toFloat()
        val topo = WindowInsets.statusBars.getTop(tela).toFloat()
        val barra = WindowInsets.navigationBars.getBottom(tela).toFloat()
        val teclado = WindowInsets.ime.getBottom(tela).toFloat()
        val alta = min(altura / 844f, (altura - barra) / 814f)
        val e = minOf(largura / 390f, max(alta, escalaMinima * tela.density), 460f * tela.density / 390f)
        val extra = max(0f, topo - 48 * e)
        val embaixo = if (teclado > barra) teclado else max(0f, barra - 30 * e)
        val visivel = max(0f, altura - embaixo - extra) / e
        // A letra do Android é respeitada até 150%: acima disso o desenho se sobrepõe.
        val densidade = Density(e, min(tela.fontScale, 1.5f))
        CompositionLocalProvider(LocalDensity provides densidade, LocalEscalaPalco provides e / tela.density) {
            Box(Modifier.fillMaxSize().padding(top = (extra / e).dp).clipToBounds(), contentAlignment = Alignment.TopCenter) {
                Column(Modifier.width(390.dp).height(visivel.dp)) { conteudo(teclado > barra) }
            }
        }
    }
}

/** Quando há mais coisa abaixo, escurece a borda de baixo e mostra uma seta. */
internal fun Modifier.avisaQueRola(rolagem: ScrollState): Modifier = drawWithContent {
    drawContent()
    if (rolagem.maxValue - rolagem.value <= 8.dp.toPx()) return@drawWithContent
    val alto = 40.dp.toPx()
    drawRect(
        Brush.verticalGradient(listOf(Color.Transparent, CoresEntrada.Fundo), size.height - alto, size.height),
        Offset(0f, size.height - alto), Size(size.width, alto),
    )
    val meio = size.width / 2
    val y = size.height - 12.dp.toPx()
    val u = 1.dp.toPx()
    drawLine(CoresEntrada.Claro, Offset(meio - 8 * u, y), Offset(meio, y + 6 * u), 2 * u, StrokeCap.Round)
    drawLine(CoresEntrada.Claro, Offset(meio, y + 6 * u), Offset(meio + 8 * u, y), 2 * u, StrokeCap.Round)
}

/** Acima disto (em pontos do desenho) o conteúdo some ao rolar, para não passar por trás do topo. */
private const val CORTE_DO_TOPO = 72

/**
 * O meio do palco (acima dos botões). Os itens dentro ficam nas posições do desenho.
 * [fim] é até onde o conteúdo vai: se não couber, primeiro o conteúdo pode encolher até
 * [encolhe] pontos (quem decide como é o [conteudo], que recebe quanto falta); o resto rola.
 * [topo] fica parado por cima. Com o teclado aberto, rola o que for preciso para [campoFim]
 * (a parte de baixo do campo) continuar aparecendo. [chave] muda a cada passo.
 */
@Composable
internal fun ColumnScope.MeioDoPalco(
    fim: Float,
    tecladoAberto: Boolean,
    chave: Any,
    campoFim: Float? = null,
    encolhe: Float = 0f,
    topo: @Composable () -> Unit = {},
    conteudo: @Composable BoxScope.(falta: Float) -> Unit,
) {
    val rolagem = remember(chave) { ScrollState(0) }
    val densidade = LocalDensity.current
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
        val cabe = maxHeight.value
        val falta = if (tecladoAberto) 0f else (fim - cabe).coerceIn(0f, encolhe)
        LaunchedEffect(tecladoAberto, cabe, campoFim, rolagem) {
            if (tecladoAberto && campoFim != null) {
                withFrameNanos { } // espera a tela medir o novo tamanho
                rolagem.scrollTo(with(densidade) { max(0f, campoFim + 12 - cabe).dp.roundToPx() })
            }
        }
        Box(Modifier.fillMaxSize().padding(top = CORTE_DO_TOPO.dp).avisaQueRola(rolagem).verticalScroll(rolagem)) {
            Box(
                // o conteúdo continua com as medidas contadas do alto da tela
                Modifier.fillMaxWidth().layout { medida, limites ->
                    val peca = medida.measure(limites)
                    val corte = CORTE_DO_TOPO.dp.roundToPx()
                    layout(peca.width, max(0, peca.height - corte)) { peca.place(0, -corte) }
                }.heightIn(min = max(fim - falta, cabe).dp),
            ) { conteudo(falta) }
        }
        topo()
    }
}
