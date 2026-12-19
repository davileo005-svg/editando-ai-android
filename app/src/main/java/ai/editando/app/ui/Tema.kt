package ai.editando.app.ui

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.io.File

/**
 * Visual 2.0 do Editando.ai: fundo quase preto, roxo da logo como cor principal
 * e um verde-limão só para destaques (palavra ativa da legenda, metas, selos).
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
    val roxoTexto: Color,
    val roxoClaro: Color,
    val verde: Color,
    val verdeFundo: Color,
    val erroFundo: Color,
    val erroTexto: Color,
    /** Superfície um pouco mais alta (cartões dentro de cartões, campos). */
    val superficie2: Color,
    /** Verde-limão de destaque e o texto que vai em cima dele. */
    val destaque: Color,
    val sobreDestaque: Color,
)

val PaletaClara = Paleta(
    escuro = false,
    fundo = Color(0xFFF6F5F2),
    superficie = Color(0xFFFFFFFF),
    borda = Color(0xFFE8E6EC),
    bordaCampo = Color(0xFF9B97A8),
    texto = Color(0xFF121117),
    textoSuave = Color(0xFF66636F),
    roxo = Color(0xFF6D4AFF),
    roxoTexto = Color(0xFF5232E6),
    roxoClaro = Color(0xFFEFEBFF),
    verde = Color(0xFF0E6B33),
    verdeFundo = Color(0xFFE4F6EA),
    erroFundo = Color(0xFFFDECEC),
    erroTexto = Color(0xFFB3262B),
    superficie2 = Color(0xFFF1F0EC),
    destaque = Color(0xFFC6F135),
    sobreDestaque = Color(0xFF121117),
)

val PaletaEscura = Paleta(
    escuro = true,
    fundo = Color(0xFF0B0A0F),
    superficie = Color(0xFF15141B),
    borda = Color(0xFF25232E),
    bordaCampo = Color(0xFF4B4858),
    texto = Color(0xFFF4F2F8),
    textoSuave = Color(0xFF9A96A8),
    roxo = Color(0xFF7B5CFF),
    roxoTexto = Color(0xFFB8A6FF),
    roxoClaro = Color(0xFF1E1933),
    verde = Color(0xFF86EFAC),
    verdeFundo = Color(0xFF16301F),
    erroFundo = Color(0xFF34191E),
    erroTexto = Color(0xFFFCA5A5),
    superficie2 = Color(0xFF1D1C25),
    destaque = Color(0xFFD4FF3A),
    sobreDestaque = Color(0xFF0B0A0F),
)

/** Cores fixas da marca (abertura, login e boas-vindas são sempre escuros). */
val PretoMarca = Color(0xFF0B0A0F)
val RoxoMarca1 = Color(0xFF7B5CFF)
val RoxoMarca2 = Color(0xFF4B2FD6)
val LimaoMarca = Color(0xFFD4FF3A)

/** Cor de cada estilo (igual ao app de PC). */
object CorEstilo {
    val Viral = Color(0xFFFF8A3D)
    val Cinematografico = Color(0xFF5B6CFF)
    val Podcast = Color(0xFF16B374)
    val Publicitario = Color(0xFFEC4899)
    val Clean = Color(0xFF64748B)
}

/**
 * Fontes do visual novo (todas com licença OFL, gratuitas para uso comercial):
 * Bricolage Grotesque (títulos), Manrope (resto) e Instrument Serif itálico
 * (o "toque de revista" das frases, igual às legendas que estão em alta).
 *
 * Na primeira abertura o app baixa os .ttf (uns 700 KB, uma vez só) e guarda no aparelho.
 * Enquanto não baixou, usa a fonte padrão do Android; quando termina, as telas trocam sozinhas.
 */
var FonteTitulo: FontFamily by mutableStateOf(FontFamily.Default)
    private set
var FonteTexto: FontFamily by mutableStateOf(FontFamily.Default)
    private set
var FonteSerifa: FontFamily by mutableStateOf(FontFamily.Serif)
    private set

object Fontes {
    private const val CDN = "https://cdn.jsdelivr.net/npm/@expo-google-fonts"

    /** nome no aparelho -> caminho no pacote (versões fixas, nunca mudam). */
    private val ARQUIVOS = mapOf(
        "bricolage_700" to "bricolage-grotesque@0.4.2/700Bold/BricolageGrotesque_700Bold.ttf",
        "bricolage_800" to "bricolage-grotesque@0.4.2/800ExtraBold/BricolageGrotesque_800ExtraBold.ttf",
        "manrope_400" to "manrope@0.4.3/400Regular/Manrope_400Regular.ttf",
        "manrope_500" to "manrope@0.4.3/500Medium/Manrope_500Medium.ttf",
        "manrope_600" to "manrope@0.4.3/600SemiBold/Manrope_600SemiBold.ttf",
        "manrope_700" to "manrope@0.4.3/700Bold/Manrope_700Bold.ttf",
        "manrope_800" to "manrope@0.4.3/800ExtraBold/Manrope_800ExtraBold.ttf",
        "instrument_italic" to "instrument-serif@0.4.1/400Regular_Italic/InstrumentSerif_400Regular_Italic.ttf",
    )

    private fun pasta(ctx: Context) = File(ctx.filesDir, "fontes_v2").apply { mkdirs() }

    /** Usa as fontes que já estão no aparelho (rápido, chamado ao abrir o app). */
    @OptIn(ExperimentalTextApi::class)
    fun carregar(ctx: Context) {
        val dir = pasta(ctx)
        TiposMotion.pasta = dir
        FontesLegenda.pasta = dir
        fun fonte(nome: String, peso: FontWeight, estilo: FontStyle = FontStyle.Normal): Font? {
            val f = File(dir, "$nome.ttf")
            if (!f.exists() || f.length() < 1000L) return null
            return try { Font(f, weight = peso, style = estilo) } catch (_: Exception) { null }
        }
        val titulo = listOfNotNull(
            fonte("bricolage_700", FontWeight.Bold),
            fonte("bricolage_800", FontWeight.ExtraBold),
        )
        if (titulo.isNotEmpty()) FonteTitulo = FontFamily(titulo)
        val texto = listOfNotNull(
            fonte("manrope_400", FontWeight.Normal),
            fonte("manrope_500", FontWeight.Medium),
            fonte("manrope_600", FontWeight.SemiBold),
            fonte("manrope_700", FontWeight.Bold),
            fonte("manrope_800", FontWeight.ExtraBold),
        )
        if (texto.isNotEmpty()) FonteTexto = FontFamily(texto)
        fonte("instrument_italic", FontWeight.Normal, FontStyle.Italic)?.let { FonteSerifa = FontFamily(it) }
    }

    /** Baixa as fontes que faltam (em segundo plano) e já aplica. Sem internet, tenta na próxima vez. */
    suspend fun baixar(ctx: Context) {
        val baixou = withContext(Dispatchers.IO) {
            val dir = pasta(ctx)
            var algum = false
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
                        if (tmp.length() >= 1000L && tmp.renameTo(f)) algum = true else tmp.delete()
                    }
                    con.disconnect()
                } catch (_: Exception) {
                }
            }
            algum
        }
        if (baixou) carregar(ctx)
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
        headlineSmall = base.headlineSmall.d(),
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

/** Aplica uma paleta (usado também para forçar o escuro no login e nas boas-vindas). */
@Composable
fun ComPaleta(p: Paleta, conteudo: @Composable () -> Unit) {
    val esquema = if (p.escuro) {
        darkColorScheme(
            primary = p.roxo, onPrimary = Color.White, background = p.fundo,
            surface = p.superficie, onBackground = p.texto, onSurface = p.texto,
            surfaceVariant = p.roxoClaro, onSurfaceVariant = p.textoSuave, error = p.erroTexto,
            surfaceContainer = p.superficie, surfaceContainerHigh = p.superficie2,
            outline = p.bordaCampo, outlineVariant = p.borda,
        )
    } else {
        lightColorScheme(
            primary = p.roxo, onPrimary = Color.White, background = p.fundo,
            surface = p.superficie, onBackground = p.texto, onSurface = p.texto,
            surfaceVariant = p.roxoClaro, onSurfaceVariant = p.textoSuave, error = p.erroTexto,
            surfaceContainer = p.superficie, surfaceContainerHigh = p.superficie2,
            outline = p.bordaCampo, outlineVariant = p.borda,
        )
    }
    CompositionLocalProvider(LocalPaleta provides p) {
        MaterialTheme(colorScheme = esquema, typography = tipografia(), content = conteudo)
    }
}

@Composable
fun TemaEditando(modo: String, conteudo: @Composable () -> Unit) {
    ComPaleta(if (usarEscuro(modo)) PaletaEscura else PaletaClara, conteudo)
}
