package ai.editando.app.ui

import ai.editando.app.Conta
import ai.editando.app.LoginGoogle
import ai.editando.app.tr
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/**
 * Criar ou trocar a senha dentro do app. Antes de mudar, a pessoa confirma que é ela:
 * com a senha atual, ou escolhendo a mesma conta no Google (não depende de e-mail).
 */
@Composable
fun DialogoSenha(conta: Conta, temSenha: Boolean, aoFechar: () -> Unit) {
    val p = LocalPaleta.current
    val contexto = LocalContext.current
    val escopo = rememberCoroutineScope()
    var comGoogle by remember { mutableStateOf(!temSenha) }
    var atual by remember { mutableStateOf("") }
    var nova by remember { mutableStateOf("") }
    var repetida by remember { mutableStateOf("") }
    var salvando by remember { mutableStateOf(false) }
    var pronto by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }
    val email = conta.email

    suspend fun confirmar(): Conta.Resultado? {
        if (!comGoogle) {
            return when (val r = conta.entrar(email, atual)) {
                is Conta.Resultado.Erro ->
                    if (r.sugerirGoogle) Conta.Resultado.Erro(tr("A senha atual está errada.")) else r
                else -> r
            }
        }
        return when (val g = LoginGoogle.pedir(contexto)) {
            is LoginGoogle.Resposta.Ok ->
                // Outra conta do Google trocaria a pessoa de conta sem querer.
                if (LoginGoogle.emailDo(g.idToken) != email.lowercase()) {
                    Conta.Resultado.Erro(tr("Escolha no Google a mesma conta: {0}", email))
                } else {
                    conta.entrarComGoogle(g.idToken, g.nonceBruto)
                }
            LoginGoogle.Resposta.Cancelou -> null
            is LoginGoogle.Resposta.Erro -> Conta.Resultado.Erro(g.mensagem)
        }
    }

    fun salvar() {
        if (salvando) return
        erro = Conta.senhaFraca(nova) ?: if (nova != repetida) tr("As duas senhas não são iguais.") else null
        if (erro != null) return
        salvando = true
        escopo.launch {
            var r = confirmar()
            if (r == Conta.Resultado.Ok) r = conta.definirSenha(nova)
            when (r) {
                Conta.Resultado.Ok -> pronto = true
                is Conta.Resultado.Erro -> erro = r.mensagem
                null -> Unit // fechou a escolha do Google
            }
            salvando = false
        }
    }

    AlertDialog(
        onDismissRequest = { if (!salvando) aoFechar() },
        title = { Text(if (temSenha) tr("Trocar senha") else tr("Criar senha")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (pronto) {
                    Text(tr("Senha salva! Agora você também entra com {0} e essa senha.", email))
                } else {
                    if (comGoogle) {
                        Text(tr("Para sua segurança, ao salvar você confirma a conta {0} no Google.", email), fontSize = 14.sp)
                    } else {
                        CampoSenha(tr("Senha atual"), atual, !salvando) { atual = it; erro = null }
                    }
                    CampoSenha(tr("Senha nova"), nova, !salvando) { nova = it; erro = null }
                    CampoSenha(tr("Repita a senha nova"), repetida, !salvando) { repetida = it; erro = null }
                    Text(tr("8 ou mais, com letras e números"), fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                    if (temSenha) {
                        TextButton(enabled = !salvando, onClick = { comGoogle = !comGoogle; erro = null }) {
                            Text(
                                if (comGoogle) tr("Usar a senha atual") else tr("Não lembro a senha: confirmar com Google"),
                                color = p.roxoTexto,
                                fontSize = 13.sp,
                            )
                        }
                    }
                    erro?.let { Text(it, color = p.erroTexto, modifier = Modifier.padding(top = 8.dp)) }
                }
            }
        },
        confirmButton = {
            if (pronto) {
                TextButton(onClick = aoFechar) { Text(tr("Fechar"), color = p.roxoTexto) }
            } else {
                TextButton(
                    enabled = !salvando && nova.isNotEmpty() && repetida.isNotEmpty() && (comGoogle || atual.isNotEmpty()),
                    onClick = { salvar() },
                ) { Text(if (salvando) tr("Salvando…") else tr("Salvar"), color = p.roxoTexto) }
            }
        },
        dismissButton = {
            if (!pronto) TextButton(enabled = !salvando, onClick = aoFechar) { Text(tr("Cancelar"), color = p.textoSuave) }
        },
        containerColor = p.superficie,
        titleContentColor = p.texto,
        textContentColor = p.textoSuave,
    )
}

@Composable
private fun CampoSenha(rotulo: String, valor: String, habilitado: Boolean, aoMudar: (String) -> Unit) {
    val p = LocalPaleta.current
    Spacer(Modifier.height(8.dp))
    OutlinedTextField(
        value = valor,
        onValueChange = aoMudar,
        enabled = habilitado,
        singleLine = true,
        label = { Text(rotulo) },
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = p.texto,
            unfocusedTextColor = p.texto,
            focusedLabelColor = p.roxoTexto,
            unfocusedLabelColor = p.textoSuave,
            focusedBorderColor = p.roxo,
            unfocusedBorderColor = p.borda,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}
