package ai.editando.app.ui

import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.editando.app.Licenca
import ai.editando.app.Preferencias
import kotlinx.coroutines.launch

/** Login: sempre no visual escuro da marca, com uma prévia de vídeo legendado rodando. */
@Composable
fun TelaLogin(licenca: Licenca, prefs: Preferencias, aoEntrar: () -> Unit) {
    ComPaleta(PaletaEscura) { ConteudoLogin(licenca, aoEntrar) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConteudoLogin(licenca: Licenca, aoEntrar: () -> Unit) {
    val p = LocalPaleta.current
    val contexto = LocalContext.current
    val foco = LocalFocusManager.current
    val escopo = rememberCoroutineScope()
    val focoCodigo = remember { FocusRequester() }
    val tecladoAberto = WindowInsets.isImeVisible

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
            when (val r = licenca.verificar(email.trim(), codigo.trim())) {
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
            .background(p.fundo)
            .systemBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 18.dp),
        ) {
            // Marca
            Row(Modifier.entrada(0), verticalAlignment = Alignment.CenterVertically) {
                Logo(32.dp)
                Spacer(Modifier.width(10.dp))
                Text("Editando.ai", color = p.texto, fontSize = 19.sp, fontFamily = FonteTitulo, fontWeight = FontWeight.ExtraBold)
            }

            // Prévia de vídeo (some quando o teclado abre, para sobrar espaço)
            AnimatedVisibility(
                visible = !tecladoAberto,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Box(Modifier.fillMaxWidth().padding(top = 22.dp).entrada(120), contentAlignment = Alignment.Center) {
                    CelularDemo(Modifier.height(270.dp))
                }
            }

            Spacer(Modifier.height(26.dp))
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontFamily = FonteSerifa, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Normal, letterSpacing = 0.sp)) {
                        append("Grave.")
                    }
                    append("\nA gente ")
                    withStyle(SpanStyle(color = p.destaque)) { append("edita.") }
                },
                color = p.texto,
                fontSize = 38.sp,
                lineHeight = 40.sp,
                fontFamily = FonteTitulo,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-1).sp,
                modifier = Modifier.entrada(220),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Legenda, cortes e efeitos no automático, direto no celular.",
                color = p.textoSuave,
                fontSize = 15.sp,
                lineHeight = 21.sp,
                modifier = Modifier.entrada(300),
            )

            Spacer(Modifier.height(26.dp))
            Column(Modifier.entrada(380)) {
                CampoLogin(
                    rotulo = "E-mail da compra",
                    valor = email,
                    dica = "seuemail@gmail.com",
                    aoMudar = { email = it; erro = null },
                    teclado = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                    acoes = KeyboardActions(onNext = { focoCodigo.requestFocus() }),
                )
                Spacer(Modifier.height(12.dp))
                CampoLogin(
                    rotulo = "Código da compra",
                    valor = codigo,
                    dica = "HP1234567890",
                    aoMudar = { codigo = it; erro = null },
                    teclado = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        keyboardType = KeyboardType.Ascii,
                        imeAction = ImeAction.Done,
                    ),
                    acoes = KeyboardActions(onDone = { entrar() }),
                    modifier = Modifier.focusRequester(focoCodigo),
                )
                Text(
                    "Começa com HP e está no e-mail de confirmação da Hotmart.",
                    color = p.textoSuave,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(start = 4.dp, top = 8.dp),
                )
            }

            erro?.let {
                Spacer(Modifier.height(14.dp))
                Text(
                    it,
                    color = p.erroTexto,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(p.erroFundo)
                        .padding(14.dp),
                )
            }

            Spacer(Modifier.height(20.dp))
            val pode = !carregando && email.isNotBlank() && codigo.isNotBlank()
            Box(
                Modifier
                    .entrada(460)
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (pode || carregando) p.roxo else p.superficie2)
                    .toque(habilitado = pode) { entrar() },
                contentAlignment = Alignment.Center,
            ) {
                if (carregando) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
                } else {
                    Text(
                        "Entrar",
                        color = if (pode) Color.White else p.textoSuave,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            Row(
                Modifier.fillMaxWidth().entrada(540),
                horizontalArrangement = Arrangement.Center,
            ) {
                Text("Precisa de ajuda? ", color = p.textoSuave, fontSize = 14.sp)
                Text(
                    "Falar no WhatsApp",
                    color = p.roxoTexto,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.toque { abrirLink(contexto, WHATSAPP_SUPORTE) },
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun CampoLogin(
    rotulo: String,
    valor: String,
    dica: String,
    aoMudar: (String) -> Unit,
    teclado: KeyboardOptions,
    acoes: KeyboardActions,
    modifier: Modifier = Modifier,
) {
    val p = LocalPaleta.current
    TextField(
        value = valor,
        onValueChange = aoMudar,
        singleLine = true,
        label = { Text(rotulo) },
        placeholder = { Text(dica) },
        keyboardOptions = teclado,
        keyboardActions = acoes,
        shape = RoundedCornerShape(16.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = p.superficie2,
            unfocusedContainerColor = p.superficie,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            cursorColor = p.destaque,
            focusedTextColor = p.texto,
            unfocusedTextColor = p.texto,
            focusedLabelColor = p.roxoTexto,
            unfocusedLabelColor = p.textoSuave,
            focusedPlaceholderColor = p.textoSuave.copy(alpha = 0.5f),
            unfocusedPlaceholderColor = p.textoSuave.copy(alpha = 0.5f),
        ),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, p.borda, RoundedCornerShape(16.dp)),
    )
}

/**
 * Celular de exemplo: um "vídeo" escuro com luz se mexendo devagar,
 * barra de progresso no topo e a legenda palavra por palavra rodando.
 */
@Composable
fun CelularDemo(modifier: Modifier = Modifier, frases: List<String> = FRASES_DEMO) {
    val t = rememberInfiniteTransition(label = "demo")
    val luz by t.animateFloat(0f, 1f, infiniteRepeatable(tween(5200, easing = LinearEasing), RepeatMode.Reverse), label = "luz")
    val progresso by t.animateFloat(0f, 1f, infiniteRepeatable(tween(7000, easing = LinearEasing)), label = "prog")

    Box(
        modifier
            .aspectRatio(9f / 16f)
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF2A2140), Color(0xFF15131C), Color(0xFF0E0D12)),
                    start = androidx.compose.ui.geometry.Offset(0f, 600f * luz),
                    end = androidx.compose.ui.geometry.Offset(900f, 1600f),
                ),
            )
            .border(1.5.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(26.dp)),
    ) {
        // "pessoa" estilizada: só uma silhueta suave, sem desenho de rosto
        Box(
            Modifier
                .align(Alignment.Center)
                .padding(bottom = 40.dp)
                .size(86.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.06f)),
        )
        // barra de progresso
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp, start = 12.dp, end = 12.dp)
                .fillMaxWidth()
                .height(3.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.18f)),
        ) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(progresso).background(Color.White))
        }
        LegendaAnimada(
            frases = frases,
            tamanho = 17.sp,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = 110.dp, start = 10.dp, end = 10.dp),
        )
    }
}

val FRASES_DEMO = listOf(
    "esse vídeo foi editado sozinho",
    "legenda cortes e efeitos",
    "em poucos minutos",
)
