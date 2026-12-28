package ai.editando.app.ui

import androidx.compose.ui.text.font.DeviceFontFamilyName
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import android.content.Context
import ai.editando.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.io.File

/**
 * Visual novo do Editando.ai: branco ou cinza-escuro, com o lilás como destaque.
 * O verde-limão fica só dentro do logo.
 * Os nomes dos campos continuam os mesmos para todas as telas antigas herdarem o visual novo.
 */
data class Paleta(
    val escuro: Boolean,
    val fundo: Color,
    val superficie: Color,
    val borda: Color,
    val bordaCampo: Color,
    val texto: Color,
    val textoSuave: Color,
    val roxo: Color,
    /** Texto e ícones que vão em cima do lilás (branco não dá para ler). */
    val sobreRoxo: Color,
    val roxoTexto: Color,
    val roxoClaro: Color,
    val verde: Color,
    val verdeFundo: Color,
    val erroFundo: Color,
    val erroTexto: Color,
    /** Superfície um pouco mais alta (cartões dentro de cartões, campos). */
    val superficie2: Color,
    /** Cor de destaque e o texto que vai em cima dela. */
    val destaque: Color,
    val sobreDestaque: Color,
)

/** O lilás da marca e o texto escuro que vai em cima dele (iguais no claro e no escuro). */
val LilasMarca = Color(0xFFAD92FF)
private val TintaMarca = Color(0xFF1F2123)

val PaletaClara = Paleta(
    escuro = false,
    fundo = Color(0xFFFFFFFF),
    superficie = Color(0xFFE6E8EB),
    borda = Color(0xFFDADDE1),
    bordaCampo = Color(0xFF8D939B),
    texto = Color(0xFF1F2123),
    textoSuave = Color(0xFF5B6067),
    roxo = LilasMarca,
    sobreRoxo = TintaMarca,
    roxoTexto = Color(0xFF1F2123),
    roxoClaro = Color(0xFFEFEAFF),
    verde = Color(0xFF0E6B33),
    verdeFundo = Color(0xFFE4F6EA),
    erroFundo = Color(0xFFFDECEC),
    erroTexto = Color(0xFFB3262B),
    superficie2 = Color(0xFFDADDE1),
    destaque = LilasMarca,
    sobreDestaque = TintaMarca,
)

val PaletaEscura = Paleta(
    escuro = true,
    fundo = Color(0xFF17181A),
    superficie = Color(0xFF1F2123),
    borda = Color(0xFF2B2E32),
    bordaCampo = Color(0xFF45494F),
    texto = Color(0xFFF2F3F5),
    textoSuave = Color(0xFF9AA0A8),
    roxo = LilasMarca,
    sobreRoxo = TintaMarca,
    roxoTexto = LilasMarca,
    roxoClaro = Color(0xFF2A2638),
    verde = Color(0xFF86EFAC),
    verdeFundo = Color(0xFF16301F),
    erroFundo = Color(0xFF34191E),
    erroTexto = Color(0xFFFF8A84),
    superficie2 = Color(0xFF2B2E32),
    destaque = LilasMarca,
    sobreDestaque = TintaMarca,
)

/** Telas de edição e de exportação: sempre no cinza #2B2D30, para o vídeo aparecer. */
val PaletaEdicao = PaletaEscura.copy(
    fundo = Color(0xFF2B2D30), superficie = Color(0xFF383B40), superficie2 = Color(0xFF45494F),
    borda = Color(0xFF54585E), bordaCampo = Color(0xFF8D939B), textoSuave = Color(0xFFC9CDD2),
)

/** Cores fixas da marca (abertura, login e boas-vindas são sempre escuros). */
val PretoMarca = Color(0xFF17181A)

/** Cor de cada estilo (igual ao app de PC). */
object CorEstilo {
    val Viral = Color(0xFFFF8A3D)
    val Cinematografico = Color(0xFF5B6CFF)
    val Podcast = Color(0xFF16B374)
    val Publicitario = Color(0xFFEC4899)
    val Clean = Color(0xFF64748B)
}

/**
 * A letra do app é a Archivo (licença OFL, gratuita para uso comercial), num arquivo variável
 * que vai dentro do app: muda o peso e a largura sem precisar de vários arquivos.
 * No Android 7 (API 24 e 25) a variação é ignorada (tudo sairia no mesmo peso e sem condensar):
 * lá vale a letra do aparelho, que tem pesos de verdade, e a condensada dele nos títulos.
 */
@OptIn(ExperimentalTextApi::class)
private fun archivo(largura: Float) = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) doAparelho(largura) else FontFamily(
    listOf(400, 500, 550, 600, 650, 700, 750, 800, 900).map { peso ->
        Font(
            R.font.archivo,
            weight = FontWeight(peso),
            variationSettings = FontVariation.Settings(FontVariation.weight(peso), FontVariation.width(largura)),
        )
    },
)

private fun doAparelho(largura: Float): FontFamily = if (largura >= 90f) FontFamily.SansSerif else FontFamily(
    listOf(FontWeight.Normal, FontWeight.Bold).map { Font(DeviceFontFamilyName("sans-serif-condensed"), weight = it) },
)

/** Título grande (condensada). */
val FonteTitulo: FontFamily = archivo(72f)
/** Título de seção. */
val FonteSecao: FontFamily = archivo(85f)
/** Título das telas de entrada. */
val FonteEntrada: FontFamily = archivo(94f)
/** Números grandes da entrada (relógio e idade). */
val FonteNumero: FontFamily = archivo(90f)
/** Todo o resto. */
val FonteTexto: FontFamily = archivo(100f)

/**
 * Fontes das legendas do vídeo: são desenhadas por cima do vídeo (prévia e exportação),
 * não são usadas nas telas. Na primeira abertura o app baixa os .ttf (uma vez só) e guarda no aparelho.
 */
object Fontes {
    private const val CDN = "https://cdn.jsdelivr.net/npm/@expo-google-fonts"

    /** nome no aparelho -> caminho no pacote (versões fixas, nunca mudam). */
    private val ARQUIVOS = mapOf(
        "bricolage_800" to "bricolage-grotesque@0.4.2/800ExtraBold/BricolageGrotesque_800ExtraBold.ttf",
        "instrument_italic" to "instrument-serif@0.4.1/400Regular_Italic/InstrumentSerif_400Regular_Italic.ttf",
    )

    private fun pasta(ctx: Context) = File(ctx.filesDir, "fontes_v2").apply { mkdirs() }

    /** Diz aos desenhos do vídeo onde as fontes ficam guardadas (chamado ao abrir o app). */
    fun carregar(ctx: Context) {
        val dir = pasta(ctx)
        TiposMotion.pasta = dir
        FontesLegenda.pasta = dir
    }

    /** Baixa as fontes que faltam (em segundo plano). Sem internet, tenta na próxima vez. */
    suspend fun baixar(ctx: Context) {
        withContext(Dispatchers.IO) {
            val dir = pasta(ctx)
            for ((nome, caminho) in ARQUIVOS) {
                val f = File(dir, "$nome.ttf")
                if (f.exists() && f.length() >= 1000L) continue
                try {
                    val con = URL("$CDN/$caminho").openConnection() as HttpURLConnection
                    con.connectTimeout = 15000
                    con.readTimeout = 20000
                    if (con.responseCode == 200) {
                        val tmp = File(dir, "$nome.tmp")
                        con.inputStream.use { entrada -> tmp.outputStream().use { entrada.copyTo(it) } }
                        if (tmp.length() < 1000L || !tmp.renameTo(f)) tmp.delete()
                    }
                    con.disconnect()
                } catch (_: Exception) {
                }
            }
        }
    }
}

private fun tipografia(): Typography {
    val base = Typography()
    fun TextStyle.t() = copy(fontFamily = FonteTexto)
    fun TextStyle.d() = copy(fontFamily = FonteTitulo)
    return Typography(
        displayLarge = base.displayLarge.d(),
        displayMedium = base.displayMedium.d(),
        displaySmall = base.displaySmall.d(),
        headlineLarge = base.headlineLarge.d(),
        headlineMedium = base.headlineMedium.d(),
        headlineSmall = base.headlineSmall.copy(fontFamily = FonteSecao),
        titleLarge = base.titleLarge.t(),
        titleMedium = base.titleMedium.t(),
        titleSmall = base.titleSmall.t(),
        bodyLarge = base.bodyLarge.t(),
        bodyMedium = base.bodyMedium.t(),
        bodySmall = base.bodySmall.t(),
        labelLarge = base.labelLarge.t(),
        labelMedium = base.labelMedium.t(),
        labelSmall = base.labelSmall.t(),
    )
}

val LocalPaleta = staticCompositionLocalOf { PaletaEscura }

@Composable
fun usarEscuro(modo: String): Boolean = when (modo) {
    "claro" -> false
    "escuro" -> true
    else -> isSystemInDarkTheme()
}

/** Cores do Material 3 a partir da paleta: nada fica com o roxo ou o cinza padrão do Android. */
private fun esquemaDe(p: Paleta) = (if (p.escuro) darkColorScheme() else lightColorScheme()).copy(
    primary = p.roxo, onPrimary = p.sobreRoxo, primaryContainer = p.roxoClaro, onPrimaryContainer = p.texto,
    secondary = p.roxo, onSecondary = p.sobreRoxo, secondaryContainer = p.roxoClaro, onSecondaryContainer = p.texto,
    tertiary = p.roxo, onTertiary = p.sobreRoxo, tertiaryContainer = p.roxoClaro, onTertiaryContainer = p.texto,
    background = p.fundo, onBackground = p.texto, surface = p.superficie, onSurface = p.texto,
    surfaceVariant = p.roxoClaro, onSurfaceVariant = p.textoSuave, surfaceTint = p.superficie,
    surfaceBright = p.superficie, surfaceDim = p.fundo,
    surfaceContainerLowest = p.fundo, surfaceContainerLow = p.superficie, surfaceContainer = p.superficie,
    surfaceContainerHigh = p.superficie2, surfaceContainerHighest = p.superficie2,
    inverseSurface = p.texto, inverseOnSurface = p.fundo, inversePrimary = p.roxo,
    error = p.erroTexto, onError = p.fundo, errorContainer = p.erroFundo, onErrorContainer = p.erroTexto,
    outline = p.bordaCampo, outlineVariant = p.borda,
)

/** Aplica uma paleta (usado também para forçar o escuro no login e nas boas-vindas). */
@Composable
fun ComPaleta(p: Paleta, conteudo: @Composable () -> Unit) {
    CompositionLocalProvider(LocalPaleta provides p) {
        MaterialTheme(colorScheme = esquemaDe(p), typography = tipografia(), content = conteudo)
    }
}

@Composable
fun TemaEditando(modo: String, conteudo: @Composable () -> Unit) {
    ComPaleta(if (usarEscuro(modo)) PaletaEscura else PaletaClara) { RaizComCamadas(conteudo) }
}
