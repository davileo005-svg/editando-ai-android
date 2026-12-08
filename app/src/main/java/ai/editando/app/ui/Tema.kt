package ai.editando.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Mesma paleta do app de PC (tema.py, modo claro).
object Cores {
    val Fundo = Color(0xFFF5F4FB)
    val Branco = Color(0xFFFFFFFF)
    val Borda = Color(0xFFE9E6F4)
    val BordaCampo = Color(0xFF8D87A8)
    val Texto = Color(0xFF1D1A2F)
    val TextoSuave = Color(0xFF5F5B76)
    val Roxo = Color(0xFF7C4DFF)
    val RoxoEscuro = Color(0xFF5B2FE0)
    val RoxoClaro = Color(0xFFEFE9FF)
    val ErroFundo = Color(0xFFFDECEC)
    val ErroTexto = Color(0xFFB3262B)
}

@Composable
fun TemaEditando(conteudo: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Cores.Roxo,
            onPrimary = Cores.Branco,
            background = Cores.Fundo,
            surface = Cores.Branco,
            onBackground = Cores.Texto,
            onSurface = Cores.Texto,
            error = Cores.ErroTexto,
        ),
        content = conteudo,
    )
}
