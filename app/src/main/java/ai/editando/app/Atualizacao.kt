package ai.editando.app

import android.content.Context
import androidx.core.content.pm.PackageInfoCompat

/** Versão instalada do app. As atualizações chegam pela Play Store. */
object Atualizacao {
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
}
