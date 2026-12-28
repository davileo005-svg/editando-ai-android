package ai.editando.app.ui

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import ai.editando.app.Idioma
import ai.editando.app.Saidas

private fun tamanho(mb: Long): String =
    if (mb >= 1024) String.format(Idioma.locale(), "%.1f GB", mb / 1024.0) else "$mb MB"

private fun abrirArmazenamento(ctx: Context) {
    for (tela in listOf(Settings.ACTION_INTERNAL_STORAGE_SETTINGS, Settings.ACTION_SETTINGS)) {
        try {
            ctx.startActivity(Intent(tela).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        } catch (_: Exception) {
        }
    }
}

/** Aviso antes de exportar: o celular não tem espaço para montar e salvar o vídeo. */
@Composable
fun AvisoEspaco(falta: Saidas.Falta, aoContinuar: () -> Unit, aoFechar: () -> Unit) {
    val ctx = LocalContext.current
    TelaPorCima {
        TelaSemEspaco(tamanho(falta.precisaMB), tamanho(falta.livreMB), aoLiberar = { abrirArmazenamento(ctx) }, aoTentar = aoContinuar, aoFechar = aoFechar)
    }
}
