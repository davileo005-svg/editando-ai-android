package ai.editando.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Ajustes do app guardados no aparelho. Os valores são "estado": a tela muda sozinha. */
class Preferencias(context: Context) {
    private val prefs = context.getSharedPreferences("ajustes", Context.MODE_PRIVATE)

    /** "auto", "claro" ou "escuro" */
    var tema by mutableStateOf(prefs.getString("tema", "auto") ?: "auto")
        private set

    /** "rapida" (Whisper leve, ~60 MB) ou "precisa" (Whisper médio, ~190 MB) */
    var qualidadeLegenda by mutableStateOf(prefs.getString("qualidade", "rapida") ?: "rapida")
        private set

    /** 0..100 */
    var volumeEfeitos by mutableFloatStateOf(prefs.getFloat("volume_sfx", 80f))
        private set

    fun mudarTema(valor: String) {
        tema = valor
        prefs.edit().putString("tema", valor).apply()
    }

    fun mudarQualidade(valor: String) {
        qualidadeLegenda = valor
        prefs.edit().putString("qualidade", valor).apply()
    }

    fun mudarVolume(valor: Float) {
        volumeEfeitos = valor
        prefs.edit().putFloat("volume_sfx", valor).apply()
    }
}
