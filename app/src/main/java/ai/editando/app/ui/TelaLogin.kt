package ai.editando.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.editando.app.Licenca
import kotlinx.coroutines.launch

@Composable
fun TelaLogin(licenca: Licenca, aoEntrar: () -> Unit) {
    val contexto = LocalContext.current
    val foco = LocalFocusManager.current
    val escopo = rememberCoroutineScope()
    val focoCodigo = remember { FocusRequester() }

    var email by remember { mutableStateOf(licenca.emailSalvo) }
    var codigo by remember { mutableStateOf("") }
    var carregando by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }

    fun entrar() {
        if (carregando) return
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
            .background(Cores.Fundo)
            .statusBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 40.dp),
        ) {
            Marca()

            Spacer(Modifier.height(36.dp))

            Text(
                "Entrar",
                color = Cores.Texto,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Use o e-mail da sua compra na Hotmart e o código da compra.",
                color = Cores.TextoSuave,
                fontSize = 15.sp,
                lineHeight = 21.sp,
            )

            Spacer(Modifier.height(28.dp))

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

            Spacer(Modifier.height(18.dp))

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
                color = Cores.TextoSuave,
                fontSize = 13.sp,
            )

            erro?.let {
                Spacer(Modifier.height(18.dp))
                Text(
                    it,
                    color = Cores.ErroTexto,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Cores.ErroFundo, RoundedCornerShape(10.dp))
                        .padding(14.dp),
                )
            }

            Spacer(Modifier.height(26.dp))

            Button(
                onClick = { entrar() },
                enabled = !carregando && email.isNotBlank() && codigo.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Cores.Roxo,
                    contentColor = Cores.Branco,
                    disabledContainerColor = Cores.Borda,
                    disabledContentColor = Cores.TextoSuave,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
            ) {
                if (carregando) {
                    CircularProgressIndicator(
                        color = Cores.Branco,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp),
                    )
                } else {
                    Text("Entrar", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(Modifier.height(30.dp))

            Column(
                Modifier
                    .fillMaxWidth()
                    .border(1.dp, Cores.Borda, RoundedCornerShape(12.dp))
                    .background(Cores.Branco, RoundedCornerShape(12.dp))
                    .padding(16.dp),
            ) {
                Text(
                    "Precisa de ajuda?",
                    color = Cores.Texto,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Fale com o suporte do Editando.ai.",
                    color = Cores.TextoSuave,
                    fontSize = 14.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = {
                        abrir(contexto, "https://wa.me/5561993985303")
                    }) { Text("WhatsApp", color = Cores.RoxoEscuro) }
                    TextButton(onClick = {
                        abrir(contexto, "mailto:editando.ai.00@gmail.com")
                    }) { Text("E-mail", color = Cores.RoxoEscuro) }
                }
            }
        }
    }
}

@Composable
fun Marca() {
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = Cores.Texto)) { append("Editando") }
            withStyle(SpanStyle(color = Cores.Roxo)) { append(".ai") }
        },
        fontSize = 22.sp,
        fontWeight = FontWeight.ExtraBold,
    )
}

@Composable
private fun Rotulo(texto: String) {
    Text(
        texto,
        color = Cores.Texto,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(bottom = 6.dp),
    )
}

@Composable
private fun coresCampo() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Cores.Roxo,
    unfocusedBorderColor = Cores.BordaCampo,
    focusedContainerColor = Cores.Branco,
    unfocusedContainerColor = Cores.Branco,
    cursorColor = Cores.Roxo,
    focusedTextColor = Cores.Texto,
    unfocusedTextColor = Cores.Texto,
    focusedPlaceholderColor = Cores.TextoSuave.copy(alpha = 0.6f),
    unfocusedPlaceholderColor = Cores.TextoSuave.copy(alpha = 0.6f),
)

private fun abrir(contexto: android.content.Context, url: String) {
    try {
        contexto.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: Exception) {
    }
}
