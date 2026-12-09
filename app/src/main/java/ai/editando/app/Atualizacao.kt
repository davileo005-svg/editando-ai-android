package ai.editando.app

import android.content.Context
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Confere no GitHub Releases se saiu versão nova do APK. */
object Atualizacao {
    const val LINK_APK =
        "https://github.com/davileo005-svg/editando-ai-android/releases/latest/download/Editando.ai.apk"
    private const val API =
        "https://api.github.com/repos/davileo005-svg/editando-ai-android/releases/latest"

    data class Info(val numero: Long, val nome: String)

    fun numeroAtual(context: Context): Long = try {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        PackageInfoCompat.getLongVersionCode(info)
    } catch (_: Exception) {
        0L
    }

    fun nomeAtual(context: Context): String = try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
    } catch (_: Exception) {
        ""
    }

    /** Devolve a versão nova, ou null se já está na última (ou sem internet). */
    suspend fun procurar(context: Context): Info? = withContext(Dispatchers.IO) {
        try {
            val conexao = URL(API).openConnection() as HttpURLConnection
            conexao.connectTimeout = 6_000
            conexao.readTimeout = 6_000
            conexao.setRequestProperty("Accept", "application/vnd.github+json")
            val texto = conexao.inputStream.bufferedReader().use { it.readText() }
            conexao.disconnect()

            val json = JSONObject(texto)
            val tag = json.optString("tag_name")
            // tag no formato v0.1.0-teste12: o número do fim é o versionCode
            val numero = Regex("(\\d+)$").find(tag)?.value?.toLongOrNull() ?: return@withContext null
            if (numero > numeroAtual(context)) Info(numero, json.optString("name", tag)) else null
        } catch (_: Exception) {
            null
        }
    }
}
