package ai.editando.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.editando.app.Licenca
import ai.editando.app.Preferencias
import kotlinx.coroutines.launch

@Composable
fun TelaLogin(licenca: Licenca, prefs: Preferencias, aoEntrar: () -> Unit) {
    val p = LocalPaleta.current
    val contexto = LocalContext.current
    val foco = LocalFocusManager.current
    val escopo = rememberCoroutineScope()
    val focoCodigo = remember { FocusRequester() }

    var email by remember { mutableStateOf(licenca.emailSalvo) }
    var codigo by remember { mutableStateOf("") }
    var carregando by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }

    fun entrar() {
        if (carregando || email.isBlank() || codigo.isBlank()) return
        foco.clearFocus()
        erro = null
        carregando = true
        escopo.launch {
            when (val r = licenca.verificar(email, codigo)) {
                Licenca.Resultado.Ok -> aoEntrar()
                is Licenca.Resultado.CodigoNecessario -> erro = r.mensagem
                is Licenca.Resultado.Invalida -> erro = r.mensagem
                is Licenca.Resultado.SemConexao -> erro = r.mensagem
            }
            carregando = false
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(RoxoMarca1, RoxoMarca2)))
            .systemBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Logo(76.dp)
            Spacer(Modifier.height(14.dp))
            Text(
                "Editando.ai",
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Seus vídeos editados direto no celular",
                color = Color.White.copy(alpha = 0.82f),
                fontSize = 15.sp,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(28.dp))

            // Cartão do formulário (segue o tema claro/escuro)
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(p.superficie, RoundedCornerShape(22.dp))
                    .padding(horizontal = 20.dp, vertical = 24.dp),
            ) {
                Text("Entrar", color = p.texto, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Use o e-mail e o código da sua compra na Hotmart.",
                    color = p.textoSuave,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                )

                Spacer(Modifier.height(20.dp))
                Rotulo("E-mail")
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it; erro = null },
                    singleLine = true,
                    placeholder = { Text("seuemail@gmail.com") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next,
                    ),
                    keyboardActions = KeyboardActions(onNext = { focoCodigo.requestFocus() }),
                    shape = RoundedCornerShape(12.dp),
                    colors = coresCampo(),
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(16.dp))
                Rotulo("Código da compra")
                OutlinedTextField(
                    value = codigo,
                    onValueChange = { codigo = it; erro = null },
                    singleLine = true,
                    placeholder = { Text("HP1234567890") },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        keyboardType = KeyboardType.Ascii,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { entrar() }),
                    shape = RoundedCornerShape(12.dp),
                    colors = coresCampo(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focoCodigo),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Começa com HP. Está no e-mail de confirmação da Hotmart.",
                    color = p.textoSuave,
                    fontSize = 13.sp,
                )

                erro?.let {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        it,
                        color = p.erroTexto,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(p.erroFundo, RoundedCornerShape(10.dp))
                            .padding(14.dp),
                    )
                }

                Spacer(Modifier.height(22.dp))
                Button(
                    onClick = { entrar() },
                    enabled = !carregando && email.isNotBlank() && codigo.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = p.roxo,
                        contentColor = Color.White,
                        disabledContainerColor = p.borda,
                        disabledContentColor = p.textoSuave,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                ) {
                    if (carregando) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(22.dp),
                        )
                    } else {
                        Text("Entrar", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Precisa de ajuda?", color = p.textoSuave, fontSize = 14.sp)
                    TextButton(onClick = { abrirLink(contexto, WHATSAPP_SUPORTE) }) {
                        Text("Falar no WhatsApp", color = p.roxoTexto, fontSize = 14.sp)
                    }
                }
            }

            Spacer(Modifier.height(28.dp))

            // Versão clara ou escura
            Text(
                "Aparência",
                color = Color.White.copy(alpha = 0.82f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(8.dp))
            Segmentos(
                opcoes = listOf("claro" to "Claro", "escuro" to "Escuro"),
                selecionada = if (p.escuro) "escuro" else "claro",
                aoEscolher = { prefs.mudarTema(it) },
                corFundo = Color.White.copy(alpha = 0.16f),
                corSelecionada = Color.White,
                corTexto = Color.White,
                corTextoSelecionado = RoxoMarca2,
                modifier = Modifier.widthIn(max = 260.dp).fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun Rotulo(texto: String) {
    val p = LocalPaleta.current
    Text(
        texto,
        color = p.texto,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(bottom = 6.dp),
    )
}

@Composable
private fun coresCampo(): androidx.compose.material3.TextFieldColors {
    val p = LocalPaleta.current
    return OutlinedTextFieldDefaults.colors(
        focusedBorderColor = p.roxo,
        unfocusedBorderColor = p.bordaCampo,
        focusedContainerColor = p.superficie,
        unfocusedContainerColor = p.superficie,
        cursorColor = p.roxo,
        focusedTextColor = p.texto,
        unfocusedTextColor = p.texto,
        focusedPlaceholderColor = p.textoSuave.copy(alpha = 0.6f),
        unfocusedPlaceholderColor = p.textoSuave.copy(alpha = 0.6f),
    )
}
