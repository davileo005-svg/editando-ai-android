package ai.editando.app.ui.entrada

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import kotlin.math.min

/** Relógio único da entrada, em segundos. */
fun agoraEmSegundos(): Double = System.nanoTime() / 1e9

fun animacoesDesligadas(c: Context): Boolean =
    Settings.Global.getFloat(c.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

/**
 * Desenha as 56 barrinhas. [acorda] deve mudar a cada resposta ou troca de tela.
 * O desenho nasceu em 390 x 844; aqui ele cabe em qualquer tela, preso no alto e centralizado.
 */
@Composable
fun BarrinhasEntrada(motor: MotorEntrada, acorda: Any?, semMovimento: Boolean, modifier: Modifier = Modifier) {
    var quadro by remember { mutableLongStateOf(0L) }
    LaunchedEffect(acorda, semMovimento) {
        if (semMovimento) { motor.arrumar(); quadro++; return@LaunchedEffect }
        while (true) {
            var continua = false
            withFrameNanos { ns -> continua = motor.quadro(ns / 1e9); quadro = ns }
            if (!continua) break // tudo parou: não gasta bateria até a próxima resposta
        }
    }
    Canvas(modifier) {
        quadro // redesenha só o Canvas, sem recompor a tela
        val e = min(size.width / 390f, size.height / 844f); val esq = (size.width - 390f * e) / 2f
        for (b in motor.barras) {
            if (b.alfa < 0.01) continue
            val l = (b.larg * e).toFloat().coerceAtLeast(0.1f); val a = (b.alt * e).toFloat().coerceAtLeast(0.1f)
            val centro = Offset(esq + (b.x * e).toFloat(), (b.y * e).toFloat()); val canto = min((b.canto * e).toFloat(), min(l, a) / 2)
            rotate(b.giro.toFloat(), centro) {
                drawRoundRect(
                    Color((b.r / 255).toFloat().coerceIn(0f, 1f), (b.g / 255).toFloat().coerceIn(0f, 1f), (b.b / 255).toFloat().coerceIn(0f, 1f)),
                    Offset(centro.x - l / 2, centro.y - a / 2), Size(l, a), CornerRadius(canto), alpha = b.alfa.toFloat().coerceIn(0f, 1f),
                )
            }
        }
    }
}

/** A curva "ease-out" do desenho (a mesma do CSS). */
private val SaidaSuave = CubicBezierEasing(0f, 0f, 0.58f, 1f)

/** Desfoque que some junto com a entrada. O Android só tem esse efeito a partir do 12. */
private fun desfoque(pixels: Float) =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && pixels > 0.5f) BlurEffect(pixels, pixels, TileMode.Decal) else null

/** Aparece em degradê, da esquerda para a direita, como se estivesse sendo escrito. */
@Composable
fun Modifier.escreve(atrasoMs: Int, duracaoMs: Int = 550, semMovimento: Boolean): Modifier {
    val p = remember { Animatable(if (semMovimento) 1f else 0f) }
    LaunchedEffect(Unit) { if (!semMovimento) p.animateTo(1f, tween(duracaoMs, atrasoMs, SaidaSuave)) }
    return this
        .graphicsLayer {
            alpha = min(1f, p.value * 1.6f)
            renderEffect = desfoque((1 - p.value) * 3 * density)
            compositingStrategy = if (p.value < 1f) CompositingStrategy.Offscreen else CompositingStrategy.Auto
        }
        .drawWithContent {
            drawContent()
            if (p.value < 1f) {
                val borda = size.width * 0.6f; val x = -borda + (size.width + borda) * p.value
                drawRect(Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), x, x + borda), blendMode = BlendMode.DstIn)
            }
        }
}

/** Sobe 12 dp e aparece. Para opções, campos e botões. [comDesfoque] = false para o vídeo (não dá para desfocar). */
@Composable
fun Modifier.surge(atrasoMs: Int, semMovimento: Boolean, duracaoMs: Int = 450, comDesfoque: Boolean = true): Modifier {
    val p = remember { Animatable(if (semMovimento) 1f else 0f) }
    LaunchedEffect(Unit) { if (!semMovimento) p.animateTo(1f, tween(duracaoMs, atrasoMs, SaidaSuave)) }
    return this.graphicsLayer {
        alpha = p.value; translationY = (1 - p.value) * 12 * density
        if (comDesfoque) renderEffect = desfoque((1 - p.value) * 4 * density)
    }
}

/**
 * Título palavra por palavra, com as linhas equilibradas (como no desenho). O leitor de tela ouve a frase inteira.
 * [realce] é o pedaço do título que aparece em [corRealce]. Use com key(passo) para repetir em cada tela.
 * [quebra] força linha nova antes dessa palavra (contando do zero), quando o desenho pede.
 */
@Composable
fun TituloEscrito(texto: String, estilo: TextStyle, semMovimento: Boolean, modifier: Modifier = Modifier, realce: String = "", corRealce: Color = Color.Unspecified, quebra: Int = -1) {
    val medidor = rememberTextMeasurer()
    val densidade = LocalDensity.current
    val espaco = remember(estilo, densidade) { medidor.measure("a a", estilo).size.width - medidor.measure("aa", estilo).size.width }
    val palavras = texto.split(' ')
    val inicioRealce = if (realce.isBlank()) -1 else texto.indexOf(realce)
    Layout(
        content = {
            var posicao = 0
            palavras.forEachIndexed { i, palavra ->
                val realcada = inicioRealce >= 0 && posicao >= inicioRealce && posicao < inicioRealce + realce.length
                posicao += palavra.length + 1
                Text(palavra, style = if (realcada) estilo.copy(color = corRealce) else estilo, modifier = Modifier.escreve(150 + i * 70, semMovimento = semMovimento))
            }
        },
        modifier = modifier.clearAndSetSemantics { contentDescription = texto; heading() },
    ) { medidas, limites ->
        val pecas = medidas.map { it.measure(Constraints()) }
        val largura = limites.maxWidth
        fun quebrar(maximo: Int): List<List<Placeable>> {
            val linhas = mutableListOf(mutableListOf<Placeable>()); var usado = 0
            pecas.forEachIndexed { i, p ->
                val nova = if (linhas.last().isEmpty()) p.width else usado + espaco + p.width
                if ((nova > maximo || i == quebra) && linhas.last().isNotEmpty()) { linhas.add(mutableListOf(p)); usado = p.width } else { linhas.last().add(p); usado = nova }
            }
            return linhas
        }
        // a menor largura que ainda dá o mesmo número de linhas: nenhuma fica com uma palavra sozinha à toa
        val quantas = quebrar(largura).size
        var de = 0; var ate = largura
        while (de < ate) { val meio = (de + ate) / 2; if (quebrar(meio).size > quantas) de = meio + 1 else ate = meio }
        val linhas = quebrar(ate)
        val alturas = linhas.map { l -> l.maxOfOrNull { it.height } ?: 0 }
        layout(largura, alturas.sum()) {
            var y = 0
            linhas.forEachIndexed { i, linha ->
                var x = (largura - linha.sumOf { it.width } - espaco * (linha.size - 1)) / 2
                for (p in linha) { p.place(x, y); x += p.width + espaco }
                y += alturas[i]
            }
        }
    }
}

/** Quando as opções começam a aparecer, em milissegundos: depois do título. */
fun inicioDasOpcoes(titulo: String, semMovimento: Boolean): Int = if (semMovimento) 0 else 350 + titulo.split(' ').size * 70

/**
 * Sons da entrada. Os arquivos vão em res/raw com "_" no lugar de "-".
 * Não pede foco de áudio, para não parar a música da pessoa, e fica quieto no silencioso e no vibrar.
 */
class SonsEntrada(private val c: Context, recursos: Map<String, Int>) {
    var ligado = true
    private val prontos = HashSet<Int>()
    private val tocador = SoundPool.Builder().setMaxStreams(8).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
    ).build().apply { setOnLoadCompleteListener { _, id, ok -> if (ok == 0) prontos += id } }
    private val ids = recursos.mapValues { tocador.load(c, it.value, 1) }

    /** [taxa] muda o tom (1 = o som como foi gravado). */
    fun toca(nome: String, taxa: Float = 1f) {
        val som = c.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val id = ids[nome] ?: return
        if (ligado && som.ringerMode == AudioManager.RINGER_MODE_NORMAL && id in prontos) tocador.play(id, 1f, 1f, 1, 0, taxa.coerceIn(0.5f, 2f))
    }

    /** Chame no onDispose da tela. */
    fun soltar() = tocador.release()
}
