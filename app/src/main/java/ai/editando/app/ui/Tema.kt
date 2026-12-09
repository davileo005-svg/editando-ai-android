package ai.editando.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Mesmas paletas do app de PC (tema.py). */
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
)

val PaletaClara = Paleta(
    escuro = false,
    fundo = Color(0xFFF5F4FB),
    superficie = Color(0xFFFFFFFF),
    borda = Color(0xFFE9E6F4),
    bordaCampo = Color(0xFF8D87A8),
    texto = Color(0xFF1D1A2F),
    textoSuave = Color(0xFF5F5B76),
    roxo = Color(0xFF7C4DFF),
    roxoTexto = Color(0xFF5B2FE0),
    roxoClaro = Color(0xFFEFE9FF),
    verde = Color(0xFF0E6B33),
    verdeFundo = Color(0xFFE5F7EC),
    erroFundo = Color(0xFFFDECEC),
    erroTexto = Color(0xFFB3262B),
)

val PaletaEscura = Paleta(
    escuro = true,
    fundo = Color(0xFF14121F),
    superficie = Color(0xFF1E1B2E),
    borda = Color(0xFF2F2A47),
    bordaCampo = Color(0xFF7F79A3),
    texto = Color(0xFFF1EFFA),
    textoSuave = Color(0xFFB9B4D1),
    roxo = Color(0xFF7C4DFF),
    roxoTexto = Color(0xFFC9B8FF),
    roxoClaro = Color(0xFF2A2250),
    verde = Color(0xFF86EFAC),
    verdeFundo = Color(0xFF1B3A2A),
    erroFundo = Color(0xFF3A1F25),
    erroTexto = Color(0xFFFCA5A5),
)

/** Roxo do fundo da tela de login. */
val RoxoMarca1 = Color(0xFF6F3FF5)
val RoxoMarca2 = Color(0xFF4B22C9)

/** Cor de cada estilo (igual ao app de PC). */
object CorEstilo {
    val Viral = Color(0xFFFF8A3D)
    val Cinematografico = Color(0xFF5B6CFF)
    val Podcast = Color(0xFF16B374)
    val Publicitario = Color(0xFFEC4899)
    val Clean = Color(0xFF64748B)
}

val LocalPaleta = staticCompositionLocalOf { PaletaClara }

@Composable
fun usarEscuro(modo: String): Boolean = when (modo) {
    "claro" -> false
    "escuro" -> true
    else -> isSystemInDarkTheme()
}

@Composable
fun TemaEditando(modo: String, conteudo: @Composable () -> Unit) {
    val p = if (usarEscuro(modo)) PaletaEscura else PaletaClara
    val esquema = if (p.escuro) {
        darkColorScheme(
            primary = p.roxo, onPrimary = Color.White, background = p.fundo,
            surface = p.superficie, onBackground = p.texto, onSurface = p.texto,
            surfaceVariant = p.roxoClaro, onSurfaceVariant = p.textoSuave, error = p.erroTexto,
        )
    } else {
        lightColorScheme(
            primary = p.roxo, onPrimary = Color.White, background = p.fundo,
            surface = p.superficie, onBackground = p.texto, onSurface = p.texto,
            surfaceVariant = p.roxoClaro, onSurfaceVariant = p.textoSuave, error = p.erroTexto,
        )
    }
    CompositionLocalProvider(LocalPaleta provides p) {
        MaterialTheme(colorScheme = esquema, content = conteudo)
    }
}
