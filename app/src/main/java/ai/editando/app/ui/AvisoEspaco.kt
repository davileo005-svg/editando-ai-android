package ai.editando.app.ui

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ai.editando.app.Idioma
import ai.editando.app.Saidas
import ai.editando.app.tr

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
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    AlertDialog(
        onDismissRequest = aoFechar,
        title = { Text(tr("Seu celular está sem espaço")) },
        text = {
            Column(Modifier.fillMaxWidth()) {
                Text(tr("Este vídeo precisa de cerca de {0} livres, e o seu celular só tem {1}.", tamanho(falta.precisaMB), tamanho(falta.livreMB)))
                Spacer(Modifier.height(8.dp))
                Text(tr("Apague vídeos, fotos ou aplicativos que você não usa e toque em Exportar de novo. Sua edição continua aqui."))
                Spacer(Modifier.height(14.dp))
                Text(
                    tr("Liberar espaço"),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(p.roxo)
                        .clickable { abrirArmazenamento(ctx) }
                        .padding(vertical = 13.dp),
                )
            }
        },
        confirmButton = { TextButton(onClick = aoContinuar) { Text(tr("Tentar mesmo assim"), color = p.roxoTexto) } },
        dismissButton = { TextButton(onClick = aoFechar) { Text(tr("Fechar"), color = p.textoSuave) } },
        containerColor = p.superficie,
        titleContentColor = p.texto,
        textContentColor = p.textoSuave,
    )
}
