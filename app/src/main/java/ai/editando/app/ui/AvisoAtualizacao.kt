package ai.editando.app.ui

import ai.editando.app.AtualizacaoPlay
import ai.editando.app.tr

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight

/** "Tem versão nova": aparece ao abrir o app quando a Play Store já liberou uma atualização. */
@Composable
fun AvisoAtualizacao(atualizacao: AtualizacaoPlay) {
    if (!atualizacao.disponivel) return
    val p = LocalPaleta.current
    AlertDialog(
        onDismissRequest = { atualizacao.dispensar() },
        title = { Text(tr("Atualização pronta")) },
        text = { Text(tr("Saiu uma versão nova do Editando.ai, com melhorias e correções. Seus ajustes e sua conta continuam iguais.")) },
        confirmButton = {
            TextButton(onClick = { atualizacao.atualizar() }) {
                Text(tr("Atualizar agora"), color = p.roxoTexto, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = { atualizacao.dispensar() }) { Text(tr("Agora não"), color = p.textoSuave) }
        },
        containerColor = p.superficie,
        titleContentColor = p.texto,
        textContentColor = p.textoSuave,
    )
}
