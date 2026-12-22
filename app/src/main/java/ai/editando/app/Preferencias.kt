package ai.editando.app

import android.content.Context
import androidx.compose.runtime.mutableStateMapOf

/**
 * Ajustes do app guardados no aparelho. Os valores ficam num mapa "observável":
 * quando um ajuste muda, as telas que usam ele se atualizam sozinhas.
 */
class Preferencias(context: Context) {
    private val prefs = context.getSharedPreferences("ajustes", Context.MODE_PRIVATE)
    private val valores = mutableStateMapOf<String, Any>()

    init {
        prefs.all.forEach { (chave, valor) -> if (valor != null) valores[chave] = valor }
    }

    fun texto(chave: String, padrao: String): String = valores[chave] as? String ?: padrao
    fun ligado(chave: String, padrao: Boolean): Boolean = valores[chave] as? Boolean ?: padrao
    fun numero(chave: String, padrao: Float): Float = valores[chave] as? Float ?: padrao

    fun mudar(chave: String, valor: String) {
        valores[chave] = valor
        prefs.edit().putString(chave, valor).apply()
    }

    fun mudar(chave: String, valor: Boolean) {
        valores[chave] = valor
        prefs.edit().putBoolean(chave, valor).apply()
    }

    fun mudar(chave: String, valor: Float) {
        valores[chave] = valor
        prefs.edit().putFloat(chave, valor).apply()
    }

    /** Grava na hora (para quando o app vai reiniciar logo em seguida). */
    @android.annotation.SuppressLint("ApplySharedPref")
    fun mudarAgora(chave: String, valor: String) {
        valores[chave] = valor
        prefs.edit().putString(chave, valor).commit()
    }

    /** "auto", "claro" ou "escuro" */
    val tema: String get() = texto("tema", "escuro")
    fun mudarTema(valor: String) = mudar("tema", valor)
}
