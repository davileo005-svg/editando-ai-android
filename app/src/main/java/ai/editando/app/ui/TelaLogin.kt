package ai.editando.app.ui

import ai.editando.app.tr

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.editando.app.Conta
import ai.editando.app.LoginGoogle
import ai.editando.app.Preferencias
import kotlinx.coroutines.launch

const val LINK_PRIVACIDADE = "https://davileo005-svg.github.io/editando-ai/privacidade.html"
const val LINK_TERMOS = "https://davileo005-svg.github.io/editando-ai/termos.html"

/**
 * Criar conta / entrar: aparece depois da abertura e das perguntas.
 * Google com um toque, ou e-mail + senha + WhatsApp. Sempre no visual escuro da marca.
 */
@Composable
fun TelaLogin(conta: Conta, prefs: Preferencias, aoEntrar: () -> Unit) {
    ComPaleta(PaletaEscura) { ConteudoLogin(conta, prefs.texto("perfil_nome", ""), aoEntrar) }
}

private enum class Modo { Inicio, Cadastro, Entrar }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConteudoLogin(conta: Conta, nome: String, aoEntrar: () -> Unit) {
    val p = LocalPaleta.current
    val contexto = LocalContext.current
    val foco = LocalFocusManager.current
    val escopo = rememberCoroutineScope()
    val tecladoAberto = WindowInsets.isImeVisible
    val focoSenha = remember { FocusRequester() }
    val focoZap = remember { FocusRequester() }

    var modo by rememberSaveable { mutableStateOf(Modo.Inicio) }
    var email by rememberSaveable { mutableStateOf(conta.email) }
    var senha by remember { mutableStateOf("") }
    var zap by rememberSaveable { mutableStateOf("") }
    var carregando by remember { mutableStateOf<String?>(null) } // "google", "email" ou "senha"
    var erro by remember { mutableStateOf<String?>(null) }
    var aviso by remember { mutableStateOf<String?>(null) }
    var sugerirGoogle by remember { mutableStateOf(false) }
    val primeiroNome = nome.trim().substringBefore(" ")

    fun trocar(m: Modo) { modo = m; erro = null; aviso = null; sugerirGoogle = false }

    // O botão de voltar do celular volta para o começo do login em vez de fechar o app.
    androidx.activity.compose.BackHandler(enabled = modo != Modo.Inicio) {
        if (carregando == null) trocar(Modo.Inicio)
    }

    fun resultado(r: Conta.Resultado) {
        carregando = null
        when (r) {
            Conta.Resultado.Ok -> aoEntrar()
            is Conta.Resultado.Erro -> { erro = r.mensagem; sugerirGoogle = r.sugerirGoogle }
        }
    }

    fun google() {
        if (carregando != null) return
        foco.clearFocus()
        erro = null
        aviso = null
        carregando = "google"
        escopo.launch {
            when (val g = LoginGoogle.pedir(contexto)) {
                is LoginGoogle.Resposta.Ok -> resultado(conta.entrarComGoogle(g.idToken, g.nonceBruto))
                LoginGoogle.Resposta.Cancelou -> carregando = null
                is LoginGoogle.Resposta.Erro -> { carregando = null; erro = g.mensagem }
            }
        }
    }

    fun enviar() {
        if (carregando != null) return
        foco.clearFocus()
        erro = null
        aviso = null
        carregando = "email"
        escopo.launch {
            resultado(
                if (modo == Modo.Cadastro) conta.cadastrar(email, senha, zap, nome)
                else conta.entrar(email, senha),
            )
        }
    }

    fun esqueci() {
        if (carregando != null) return
        foco.clearFocus()
        erro = null
        aviso = null
        carregando = "senha"
        escopo.launch {
            when (val r = conta.recuperarSenha(email)) {
                Conta.Resultado.Ok -> aviso = tr("Pronto! Se esse e-mail tiver conta, chega nele um link para criar uma senha nova. Olhe também o spam.")
                is Conta.Resultado.Erro -> { erro = r.mensagem; sugerirGoogle = r.sugerirGoogle }
            }
            carregando = null
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(p.fundo),
    ) {
        BrilhoFundo()
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 18.dp),
            ) {
                // Marca (e voltar, fora do começo)
                Row(Modifier.entrada(0), verticalAlignment = Alignment.CenterVertically) {
                    if (modo != Modo.Inicio) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = tr("Voltar"),
                            tint = p.texto,
                            modifier = Modifier
                                .clip(CircleShape)
                                .toque(habilitado = carregando == null) { trocar(Modo.Inicio) }
                                .padding(8.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    Logo(30.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("Editando.ai", color = p.texto, fontSize = 18.sp, fontFamily = FonteTitulo, fontWeight = FontWeight.ExtraBold)
                }

                // Celular com legenda rodando (some com o teclado aberto)
                AnimatedVisibility(
                    visible = !tecladoAberto && modo == Modo.Inicio,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    Box(Modifier.fillMaxWidth().padding(top = 20.dp).entrada(100), contentAlignment = Alignment.Center) {
                        CelularDemo(
                            Modifier.height(236.dp),
                            frases = if (primeiroNome.isNotBlank()) {
                                listOf(tr("bem-vindo {0}", primeiroNome), tr("seu estúdio está pronto"), tr("falta só a sua conta"))
                            } else FRASES_DEMO,
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))
                AnimatedContent(
                    targetState = modo,
                    transitionSpec = {
                        val frente = targetState != Modo.Inicio
                        (slideInHorizontally(tween(320)) { if (frente) it / 5 else -it / 5 } + fadeIn(tween(260)))
                            .togetherWith(slideOutHorizontally(tween(260)) { if (frente) -it / 5 else it / 5 } + fadeOut(tween(180)))
                    },
                    label = "modo",
                ) { m ->
                    Column {
                        TituloLogin(m, primeiroNome)
                        Spacer(Modifier.height(22.dp))
                        when (m) {
                            Modo.Inicio -> {
                                BotaoGoogle(carregando == "google", habilitado = carregando == null) { google() }
                                Spacer(Modifier.height(16.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.weight(1f).height(1.dp).background(p.borda))
                                    Text(tr("ou"), color = p.textoSuave, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 12.dp))
                                    Box(Modifier.weight(1f).height(1.dp).background(p.borda))
                                }
                                Spacer(Modifier.height(16.dp))
                                BotaoContorno(tr("Criar conta com e-mail"), Icons.Outlined.Email, carregando == null) { trocar(Modo.Cadastro) }
                                Spacer(Modifier.height(18.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                                    Text(tr("Já tem conta? "), color = p.textoSuave, fontSize = 15.sp)
                                    Text(
                                        tr("Entrar"),
                                        color = p.destaque,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.toque(habilitado = carregando == null) { trocar(Modo.Entrar) },
                                    )
                                }
                            }
                            else -> {
                                CampoLogin(
                                    rotulo = tr("E-mail"),
                                    valor = email,
                                    dica = "seuemail@gmail.com",
                                    aoMudar = { email = it.trim(); erro = null },
                                    teclado = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                                    acoes = KeyboardActions(onNext = { focoSenha.requestFocus() }),
                                )
                                Spacer(Modifier.height(12.dp))
                                CampoLogin(
                                    rotulo = if (m == Modo.Cadastro) tr("Crie uma senha") else tr("Senha"),
                                    valor = senha,
                                    dica = if (m == Modo.Cadastro) tr("8 ou mais, com letras e números") else tr("Sua senha"),
                                    aoMudar = { senha = it; erro = null },
                                    teclado = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = if (m == Modo.Cadastro) ImeAction.Next else ImeAction.Done,
                                    ),
                                    acoes = KeyboardActions(onNext = { focoZap.requestFocus() }, onDone = { enviar() }),
                                    modifier = Modifier.focusRequester(focoSenha),
                                    senha = true,
                                )
                                if (m == Modo.Cadastro) {
                                    Spacer(Modifier.height(12.dp))
                                    CampoLogin(
                                        rotulo = tr("WhatsApp com DDD"),
                                        valor = formatarZap(zap),
                                        dica = "(61) 99999-9999",
                                        aoMudar = { zap = it.filter { c -> c.isDigit() }.take(11); erro = null },
                                        teclado = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
                                        acoes = KeyboardActions(onDone = { enviar() }),
                                        modifier = Modifier.focusRequester(focoZap),
                                        prefixo = "+55 ",
                                    )
                                    Text(
                                        tr("Para o suporte falar com você se precisar. Não mandamos spam."),
                                        color = p.textoSuave,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(start = 4.dp, top = 8.dp),
                                    )
                                } else {
                                    Text(
                                        if (carregando == "senha") tr("Mandando…") else tr("Esqueci minha senha"),
                                        color = p.roxoTexto,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier
                                            .align(Alignment.End)
                                            .padding(top = 6.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .toque(habilitado = carregando == null) { esqueci() }
                                            .padding(6.dp),
                                    )
                                }
                                Spacer(Modifier.height(18.dp))
                                val pode = carregando == null && email.isNotBlank() && senha.isNotEmpty() &&
                                    (m == Modo.Entrar || zap.length >= 10)
                                BotaoPrincipalLogin(
                                    if (m == Modo.Cadastro) tr("Criar minha conta") else tr("Entrar"),
                                    habilitado = pode,
                                    carregando = carregando == "email",
                                ) { enviar() }
                                if (m == Modo.Entrar || sugerirGoogle) {
                                    Spacer(Modifier.height(12.dp))
                                    BotaoGoogle(carregando == "google", habilitado = carregando == null) { google() }
                                }
                                Spacer(Modifier.height(16.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                                    Text(if (m == Modo.Cadastro) tr("Já tem conta? ") else tr("Ainda não tem conta? "), color = p.textoSuave, fontSize = 15.sp)
                                    Text(
                                        if (m == Modo.Cadastro) tr("Entrar") else tr("Criar conta"),
                                        color = p.destaque,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.toque(habilitado = carregando == null) {
                                            trocar(if (m == Modo.Cadastro) Modo.Entrar else Modo.Cadastro)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                (erro ?: aviso)?.let { texto ->
                    Spacer(Modifier.height(16.dp))
                    Text(
                        texto,
                        color = if (erro != null) p.erroTexto else p.verde,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (erro != null) p.erroFundo else p.verdeFundo)
                            .padding(14.dp),
                    )
                }

                Spacer(Modifier.height(24.dp))
                // Termos
                Text(
                    tr("Ao continuar, você concorda com os"),
                    color = p.textoSuave,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    Text(
                        tr("Termos de uso"),
                        color = p.roxoTexto,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.toque { abrirLink(contexto, LINK_TERMOS) },
                    )
                    Text(tr(" e a "), color = p.textoSuave, fontSize = 12.sp)
                    Text(
                        tr("Política de privacidade"),
                        color = p.roxoTexto,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.toque { abrirLink(contexto, LINK_PRIVACIDADE) },
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    Text(tr("Precisa de ajuda? "), color = p.textoSuave, fontSize = 13.sp)
                    Text(
                        tr("Falar no WhatsApp"),
                        color = p.roxoTexto,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.toque { abrirLink(contexto, WHATSAPP_SUPORTE) },
                    )
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

/** (61) 99999-9999 a partir só dos números. */
private fun formatarZap(d: String): String = when {
    d.length <= 2 -> d
    d.length <= 6 -> "(${d.take(2)}) ${d.drop(2)}"
    d.length <= 10 -> "(${d.take(2)}) ${d.substring(2, 6)}-${d.drop(6)}"
    else -> "(${d.take(2)}) ${d.substring(2, 7)}-${d.drop(7)}"
}

@Composable
private fun TituloLogin(m: Modo, primeiroNome: String) {
    val p = LocalPaleta.current
    val (antes, destaque, sub) = when (m) {
        Modo.Inicio -> Triple(
            tr("Falta só\n"),
            if (primeiroNome.isNotBlank()) tr("sua conta, {0}.", primeiroNome) else tr("a sua conta."),
            tr("Seus vídeos, estilos e ajustes ficam guardados nela. Leva 10 segundos."),
        )
        Modo.Cadastro -> Triple(tr("Criar\n"), tr("sua conta."), tr("E-mail, uma senha e o seu WhatsApp. Só isso."))
        Modo.Entrar -> Triple(tr("Que bom\n"), tr("te ver de novo."), tr("Entre com o e-mail e a senha da sua conta."))
    }
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(fontFamily = FonteSerifa, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Normal, letterSpacing = 0.sp)) {
                append(antes)
            }
            withStyle(SpanStyle(color = p.destaque)) { append(destaque) }
        },
        color = p.texto,
        fontSize = 36.sp,
        lineHeight = 39.sp,
        fontFamily = FonteTitulo,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-1).sp,
    )
    Spacer(Modifier.height(8.dp))
    Text(sub, color = p.textoSuave, fontSize = 15.sp, lineHeight = 21.sp)
}

/** Luz roxa bem suave se mexendo atrás da tela. */
@Composable
private fun BrilhoFundo() {
    val t = rememberInfiniteTransition(label = "brilho")
    val x by t.animateFloat(-40f, 40f, infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse), label = "x")
    Box(
        Modifier
            .offset(x = (60 + x).dp, y = (-90).dp)
            .size(320.dp)
            .blur(90.dp)
            .clip(CircleShape)
            .background(Brush.radialGradient(listOf(Color(0xFF6F3FF5).copy(alpha = 0.35f), Color.Transparent))),
    )
}

/** Botão branco "Continuar com Google", no padrão do Google. */
@Composable
private fun BotaoGoogle(carregando: Boolean, habilitado: Boolean, aoClicar: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .toque(habilitado = habilitado) { aoClicar() },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (carregando) {
            CircularProgressIndicator(color = Color(0xFF1F1F1F), strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
        } else {
            LogoG(Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text(tr("Continuar com Google"), color = Color(0xFF1F1F1F), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** O "G" colorido do Google. */
@Composable
private fun LogoG(modifier: Modifier) {
    Canvas(modifier) {
        val w = size.minDimension
        val traco = w * 0.2f
        val r = (w - traco) / 2f
        val tl = Offset(center.x - r, center.y - r)
        val s = Size(r * 2, r * 2)
        val st = Stroke(width = traco)
        drawArc(Color(0xFFEA4335), 200f, 115f, false, tl, s, style = st) // vermelho (em cima)
        drawArc(Color(0xFFFBBC05), 135f, 70f, false, tl, s, style = st)  // amarelo (esquerda)
        drawArc(Color(0xFF34A853), 40f, 100f, false, tl, s, style = st)  // verde (embaixo)
        drawArc(Color(0xFF4285F4), -15f, 60f, false, tl, s, style = st)  // azul (direita)
        drawRect(Color(0xFF4285F4), Offset(center.x, center.y - traco / 2f), Size(r + traco / 2f, traco))
    }
}

@Composable
internal fun BotaoContorno(texto: String, icone: androidx.compose.ui.graphics.vector.ImageVector, habilitado: Boolean, aoClicar: () -> Unit) {
    val p = LocalPaleta.current
    Row(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(1.5.dp, p.borda, RoundedCornerShape(16.dp))
            .background(p.superficie)
            .toque(habilitado = habilitado) { aoClicar() },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icone, contentDescription = null, tint = p.texto, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(texto, color = p.texto, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
internal fun BotaoPrincipalLogin(texto: String, habilitado: Boolean, carregando: Boolean, aoClicar: () -> Unit) {
    val p = LocalPaleta.current
    Box(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (habilitado || carregando) p.roxo else p.superficie2)
            .toque(habilitado = habilitado) { aoClicar() },
        contentAlignment = Alignment.Center,
    ) {
        if (carregando) {
            CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
        } else {
            Text(texto, color = if (habilitado) Color.White else p.textoSuave, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
internal fun CampoLogin(
    rotulo: String,
    valor: String,
    dica: String,
    aoMudar: (String) -> Unit,
    teclado: KeyboardOptions,
    acoes: KeyboardActions,
    modifier: Modifier = Modifier,
    senha: Boolean = false,
    prefixo: String? = null,
) {
    val p = LocalPaleta.current
    var mostrar by remember { mutableStateOf(false) }
    TextField(
        value = valor,
        onValueChange = aoMudar,
        singleLine = true,
        label = { Text(rotulo) },
        placeholder = { Text(dica) },
        keyboardOptions = teclado,
        keyboardActions = acoes,
        visualTransformation = if (senha && !mostrar) PasswordVisualTransformation() else VisualTransformation.None,
        prefix = if (prefixo != null) {
            { Text(prefixo, color = p.textoSuave) }
        } else null,
        trailingIcon = if (senha) {
            {
                Icon(
                    if (mostrar) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = if (mostrar) tr("Esconder a senha") else tr("Mostrar a senha"),
                    tint = p.textoSuave,
                    modifier = Modifier.clip(CircleShape).toque { mostrar = !mostrar }.padding(8.dp),
                )
            }
        } else null,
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
    tr("esse vídeo foi editado sozinho"),
    tr("legenda cortes e efeitos"),
    tr("em poucos minutos"),
)
