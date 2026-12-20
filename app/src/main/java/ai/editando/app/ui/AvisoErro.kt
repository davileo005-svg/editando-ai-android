package ai.editando.app.ui

import ai.editando.app.tr

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import ai.editando.app.Erros

/** Se o app fechou sozinho da última vez, pergunta se o cliente quer mandar o relatório ao suporte. */
@Composable
fun AvisoErroAnterior() {
    val ctx = LocalContext.current
    val p = LocalPaleta.current
    var relatorio by remember { mutableStateOf(Erros.pendente(ctx)) }
    val r = relatorio ?: return
    val fechar = {
        Erros.limpar(ctx)
        relatorio = null
    }
    AlertDialog(
        onDismissRequest = fechar,
        title = { Text(tr("O app fechou da última vez")) },
        text = {
            Text(
                tr("Desculpa por isso! Se você mandar o relatório, a gente descobre o que aconteceu e corrige ") +
                    tr("na próxima atualização. Ele leva só o modelo do celular e o erro técnico, nunca o seu vídeo."),
            )
        },
        confirmButton = {
            Row {
                TextButton(onClick = { Erros.enviarWhatsApp(ctx, r); fechar() }) { Text("WhatsApp", color = p.roxoTexto) }
                TextButton(onClick = { Erros.enviarEmail(ctx, r); fechar() }) { Text(tr("E-mail"), color = p.roxoTexto) }
            }
        },
        dismissButton = {
            TextButton(onClick = fechar) { Text(tr("Agora não"), color = p.textoSuave) }
        },
        containerColor = p.superficie,
        titleContentColor = p.texto,
        textContentColor = p.textoSuave,
    )
}
