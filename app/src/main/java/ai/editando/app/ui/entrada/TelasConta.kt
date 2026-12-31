package ai.editando.app.ui.entrada

import androidx.compose.animation.core.Animatable
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.LocalIndication
import ai.editando.app.Conta
import ai.editando.app.tr
import ai.editando.app.ui.FonteEntrada
import ai.editando.app.ui.LINK_PRIVACIDADE
import ai.editando.app.ui.LINK_TERMOS
import ai.editando.app.ui.WHATSAPP_SUPORTE
import ai.editando.app.ui.abrirLink
import androidx.compose.foundation.Canvas
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Criar conta e entrar: o formulário e o que está acontecendo (carregando, erro, aviso).
 * Não conhece a classe Conta nem as preferências: fala só com [AcoesEntrada].
 */
@Stable
internal class FormularioConta(
    private val acoes: AcoesEntrada,
    private val escopo: CoroutineScope,
    emailInicial: String,
    private val aoMudarEmail: (String) -> Unit,
    zapInicial: String,
    private val aoMudarZap: (String) -> Unit,
) {
    private var _email by mutableStateOf(emailInicial)
    var email: String
        get() = _email
        set(v) { _email = v.trim(); erro = null; aoMudarEmail(_email) }
    private var _zap by mutableStateOf(zapInicial)
    var zap: String
        get() = _zap
        set(v) { _zap = v.filter { it.isDigit() }.take(11); erro = null; aoMudarZap(_zap) }

    // a senha não é guardada em lugar nenhum: só na memória enquanto a tela está aberta
    private var _senha by mutableStateOf("")
    var senha: String
        get() = _senha
        set(v) { _senha = v; erro = null }

    /** "google", "email" ou "senha" */
    var carregando by mutableStateOf<String?>(null)
        private set
    var erro by mutableStateOf<String?>(null)
        private set
    var aviso by mutableStateOf<String?>(null)
        private set
    var sugerirGoogle by mutableStateOf(false)
        private set

    fun limpar() { erro = null; aviso = null; sugerirGoogle = false }

    /** Conta criada por e-mail antes das perguntas. */
    var aoContaNova: () -> Unit = {}

    private fun resultado(r: Conta.Resultado, criou: Boolean = false) {
        when (r) {
            Conta.Resultado.Ok -> if (criou && !acoes.respondeu) aoContaNova() else acoes.entrou()
            is Conta.Resultado.Erro -> { erro = r.mensagem; sugerirGoogle = r.sugerirGoogle }
        }
    }

    private fun fazer(qual: String, o: suspend () -> Unit) {
        if (carregando != null) return
        erro = null
        aviso = null
        carregando = qual
        escopo.launch {
            try { o() } finally { carregando = null }
        }
    }

    fun google() = fazer("google") { acoes.google()?.let { resultado(it) } }

    fun enviar(cadastro: Boolean, nome: String) = fazer("email") {
        resultado(if (cadastro) acoes.criarConta(email, senha, zap, nome) else acoes.entrarComEmail(email, senha), criou = cadastro)
    }

    fun esqueci() = fazer("senha") {
        when (val r = acoes.esqueciSenha(email)) {
            Conta.Resultado.Ok -> aviso = tr("Pronto! Se esse e-mail tiver conta, chega nele um link para criar uma senha nova. Olhe também o spam.")
            is Conta.Resultado.Erro -> { erro = r.mensagem; sugerirGoogle = r.sugerirGoogle }
        }
    }
}

@Composable
internal fun lembrarFormulario(acoes: AcoesEntrada): FormularioConta {
    val escopo = rememberCoroutineScope()
    var email by rememberSaveable { mutableStateOf(acoes.email) }
    var zap by rememberSaveable { mutableStateOf("") }
    return remember { FormularioConta(acoes, escopo, email, { email = it }, zap, { zap = it }) }
}

/** (61) 99999-9999 a partir só dos números. */
private fun formatarZap(d: String): String = when {
    d.length <= 2 -> d
    d.length <= 6 -> "(${d.take(2)}) ${d.drop(2)}"
    d.length <= 10 -> "(${d.take(2)}) ${d.substring(2, 6)}-${d.drop(6)}"
    else -> "(${d.take(2)}) ${d.substring(2, 7)}-${d.drop(7)}"
}

/**
 * Mostra os números com a máscara sem mudar o que o campo guarda, e diz onde fica o cursor:
 * sem isso ele não anda junto com os parênteses e o traço, e os números saem embaralhados.
 */
private val MascaraZap = VisualTransformation { texto ->
    val d = texto.text
    val f = formatarZap(d)
    // onde cada número ficou no texto com máscara
    val lugares = f.indices.filter { f[it].isDigit() }
    TransformedText(
        AnnotatedString(f),
        object : OffsetMapping {
            override fun originalToTransformed(offset: Int) = if (offset <= 0) 0 else lugares.getOrNull(offset - 1)?.plus(1) ?: f.length
            override fun transformedToOriginal(offset: Int) = lugares.count { it < offset }
        },
    )
}

/** A parte de baixo do passo "Falta só a sua conta". */
@Composable
internal fun BlocoConta(
    f: FormularioConta,
    atraso: Int,
    parado: Boolean,
    aoUsarEmail: () -> Unit,
    aoEntrar: () -> Unit,
    aoContinuarGoogle: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 24.dp).surge(atraso, parado, 600),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Mensagem(f.erro, f.aviso)
        BotaoGoogle(f.carregando == "google", f.carregando == null) { aoContinuarGoogle() }
        BotaoContornoEntrada(tr("Usar meu e-mail"), f.carregando == null, aoUsarEmail)
        Column(Modifier.padding(top = 8.dp)) {
            Termos()
            Ajuda(Modifier.height(32.dp))
        }
        LinkEntrada(tr("Já tenho conta"), letra(15, 600), f.carregando == null, Modifier.align(Alignment.CenterHorizontally), aoEntrar)
    }
}

/** Telas "Entrar na sua conta" ([cadastro] = false) e "Criar conta" ([cadastro] = true). */
@Composable
internal fun TelaEmail(
    f: FormularioConta,
    cadastro: Boolean,
    nome: String,
    parado: Boolean,
    aoVoltar: () -> Unit,
    aoTrocar: () -> Unit,
) {
    val foco = LocalFocusManager.current
    val focoSenha = remember { FocusRequester() }
    val focoZap = remember { FocusRequester() }
    fun enviar() { foco.clearFocus(); f.enviar(cadastro, nome) }
    fun google() { foco.clearFocus(); f.google() }
    val livre = f.carregando == null

    PalcoEntrada { teclado ->
        val rolagem = rememberScrollState()
        Box(Modifier.padding(start = 8.dp, top = 36.dp).height(44.dp), contentAlignment = Alignment.Center) { BotaoVoltar(aoVoltar) }
        Column(Modifier.weight(1f).fillMaxWidth().avisaQueRola(rolagem).verticalScroll(rolagem)) {
            Column(Modifier.fillMaxWidth().padding(start = 28.dp, end = 28.dp, top = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (cadastro) tr("Falta pouco") else tr("Que bom te ver"), style = letra(14, cor = CoresEntrada.Fraco, linha = 20), modifier = Modifier.escreve(0, 500, parado))
                Spacer(Modifier.height(5.dp))
                Text(
                    if (cadastro) tr("Criar conta") else tr("Entrar na sua conta"),
                    style = letra(23, 650, linha = 29, fonte = FonteEntrada),
                    modifier = Modifier.escreve(150, 700, parado),
                )
            }
            Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 14.dp)) {
                Campo(
                    rotulo = tr("E-mail"), valor = f.email, dica = tr("nome@exemplo.com"), aoMudar = { f.email = it },
                    teclado = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                    acoes = KeyboardActions(onNext = { focoSenha.requestFocus() }),
                    modifier = Modifier.surge(450, parado, 500),
                    certo = cadastro && f.email.matches(Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}$")),
                )
                Campo(
                    rotulo = tr("Senha"), valor = f.senha, dica = "", aoMudar = { f.senha = it },
                    teclado = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = if (cadastro) ImeAction.Next else ImeAction.Done),
                    acoes = KeyboardActions(onNext = { focoZap.requestFocus() }, onDone = { enviar() }),
                    modifier = Modifier.surge(550, parado, 500), foco = focoSenha, senha = true,
                    explicacao = if (cadastro) tr("8 ou mais, com letras e números") else null,
                    certo = cadastro && Conta.senhaFraca(f.senha) == null,
                )
                if (cadastro) {
                    Campo(
                        rotulo = tr("WhatsApp com DDD"), valor = f.zap, dica = "(00) 00000-0000", aoMudar = { f.zap = it }, mascara = MascaraZap,
                        teclado = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
                        acoes = KeyboardActions(onDone = { enviar() }),
                        modifier = Modifier.surge(650, parado, 500), foco = focoZap, prefixo = "+55 ",
                        certo = f.zap.length >= 10,
                        explicacao = tr("Para o suporte falar com você se precisar. Não mandamos spam."),
                    )
                } else {
                    Box(
                        Modifier
                            .padding(top = 8.dp)
                            .surge(550, parado, 500)
                            .heightIn(min = alvoDeToque())
                            .clickable(enabled = livre, role = Role.Button) { foco.clearFocus(); f.esqueci() },
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(
                            if (f.carregando == "senha") tr("Mandando…") else tr("Esqueci minha senha"),
                            style = letra(14, 600, CoresEntrada.Claro, alinhar = TextAlign.Start),
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Mensagem(f.erro, f.aviso)
                // Com o teclado aberto a ajuda e os termos descem com a rolagem, sem empurrar o botão.
                Column(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Ajuda()
                    Termos()
                }
            }
        }
        Column(
            Modifier.fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = if (teclado) 8.dp else 30.dp)
                .surge(if (cadastro) 850 else 750, parado, 500),
        ) {
            BotaoLilas(if (cadastro) tr("Criar minha conta") else tr("Entrar"), livre, carregando = f.carregando == "email") { enviar() }
            // Com o teclado aberto ficam só o campo e o botão principal.
            if (!teclado) {
                if (!cadastro || f.sugerirGoogle) {
                    Spacer(Modifier.height(10.dp))
                    BotaoGoogle(f.carregando == "google", livre) { google() }
                }
                Spacer(Modifier.height(if (cadastro) 8.dp else 10.dp))
                LinkEntrada(
                    if (cadastro) tr("Já tem conta? Entrar") else tr("Ainda não tem conta? Criar conta"),
                    letra(15, cor = CoresEntrada.Claro), livre, Modifier.fillMaxWidth(), aoTrocar,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Campo(
    rotulo: String,
    valor: String,
    dica: String,
    aoMudar: (String) -> Unit,
    teclado: KeyboardOptions,
    acoes: KeyboardActions,
    modifier: Modifier = Modifier,
    foco: FocusRequester? = null,
    senha: Boolean = false,
    prefixo: String? = null,
    explicacao: String? = null,
    mascara: VisualTransformation = VisualTransformation.None,
    certo: Boolean = false,
) {
    var mostrar by remember { mutableStateOf(false) }
    var focado by remember { mutableStateOf(false) }
    val estilo = letra(16, 500, alinhar = TextAlign.Start)
    // o teclado só garante o cursor à vista: aqui a explicação de baixo vem junto, acima do degradê da rolagem
    val mostrar2 = remember { BringIntoViewRequester() }
    var tamanho by remember { mutableStateOf(IntSize.Zero) }
    val alturaTeclado = WindowInsets.ime.getBottom(LocalDensity.current)
    val folga = with(LocalDensity.current) { 44.dp.toPx() }
    LaunchedEffect(focado, alturaTeclado, tamanho) {
        if (focado && alturaTeclado > 0 && explicacao != null) mostrar2.bringIntoView(Rect(0f, 0f, tamanho.width.toFloat(), tamanho.height + folga))
    }
    Column(modifier.fillMaxWidth().padding(top = 18.dp).bringIntoViewRequester(mostrar2).onSizeChanged { tamanho = it }) {
        Text(rotulo, style = letra(14, cor = CoresEntrada.Claro, linha = 20, alinhar = TextAlign.Start))
        BasicTextField(
            value = valor,
            onValueChange = aoMudar,
            singleLine = true,
            textStyle = estilo,
            cursorBrush = SolidColor(CoresEntrada.Lilas),
            keyboardOptions = teclado,
            keyboardActions = acoes,
            visualTransformation = if (senha && !mostrar) PasswordVisualTransformation() else mascara,
            modifier = Modifier
                .padding(top = 6.dp)
                .fillMaxWidth()
                .then(if (foco != null) Modifier.focusRequester(foco) else Modifier)
                .onFocusChanged { focado = it.isFocused }
                .semantics { contentDescription = rotulo },
            decorationBox = { miolo ->
                Row(
                    Modifier
                        .heightIn(min = 52.dp)
                        .background(CoresEntrada.Caixa, RoundedCornerShape(14.dp))
                        .border(1.5.dp, if (focado) CoresEntrada.Lilas else CoresEntrada.BordaCampo, RoundedCornerShape(14.dp))
                        .padding(start = 16.dp, end = if (senha) 4.dp else 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (prefixo != null && (focado || valor.isNotEmpty())) Text(prefixo, style = estilo.copy(color = CoresEntrada.Fraco))
                    Box(Modifier.weight(1f)) {
                        if (valor.isEmpty()) Text(dica, style = estilo.copy(color = CoresEntrada.Apagado), maxLines = 1)
                        miolo()
                    }
                    if (certo) Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = Color(0xFF5BD68A), modifier = Modifier.padding(start = 8.dp).size(20.dp))
                    if (senha) {
                        Box(
                            Modifier.size(alvoDeToque()).clip(RoundedCornerShape(12.dp))
                                .clickable(role = Role.Button) { mostrar = !mostrar },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                if (mostrar) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (mostrar) tr("Esconder a senha") else tr("Mostrar a senha"),
                                tint = CoresEntrada.Fraco,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            },
        )
        if (explicacao != null) {
            Text(explicacao, style = letra(13, cor = CoresEntrada.Fraco, linha = 18, alinhar = TextAlign.Start), modifier = Modifier.padding(top = 6.dp))
        }
    }
}

/** Erro (vermelho) ou aviso (claro). */
@Composable
private fun Mensagem(erro: String?, aviso: String?) {
    val texto = erro ?: aviso ?: return
    val comErro = erro != null
    // o aviso de erro dá uma sacudida curta, para a pessoa perceber sem precisar procurar
    val sacode = remember { Animatable(0f) }
    LaunchedEffect(erro) {
        if (erro != null) for (x in listOf(10f, -8f, 5f, -3f, 0f)) sacode.animateTo(x, tween(50))
    }
    Text(
        texto,
        style = letra(15, 600, if (comErro) CoresEntrada.Perigo else CoresEntrada.Tinta, 21),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { translationX = sacode.value.dp.toPx() }
            .background(if (comErro) Color(0xFF34191E) else CoresEntrada.Texto, RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .semantics { contentDescription = texto },
    )
}

/** Link discreto para o suporte pelo WhatsApp. */
@Composable
private fun Ajuda(modifier: Modifier = Modifier) {
    val contexto = LocalContext.current
    LinkEntrada(
        tr("Precisa de ajuda? ") + tr("Falar no WhatsApp"),
        letra(13, cor = CoresEntrada.Fraco),
        true,
        modifier.fillMaxWidth(),
    ) { abrirLink(contexto, WHATSAPP_SUPORTE) }
}

@Composable
private fun Termos(modifier: Modifier = Modifier) {
    val estilo = TextLinkStyles(SpanStyle(color = CoresEntrada.Claro, textDecoration = TextDecoration.Underline))
    Text(
        buildAnnotatedString {
            append(tr("Ao continuar, você aceita os "))
            withLink(LinkAnnotation.Url(LINK_TERMOS, estilo)) { append(tr("Termos de uso")) }
            append(tr(" e a "))
            withLink(LinkAnnotation.Url(LINK_PRIVACIDADE, estilo)) { append(tr("Política de privacidade")) }
            append(".")
        },
        style = letra(13, cor = CoresEntrada.Fraco, linha = 19),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
internal fun LinkEntrada(
    texto: String,
    estilo: androidx.compose.ui.text.TextStyle,
    habilitado: Boolean,
    modifier: Modifier = Modifier,
    aoClicar: () -> Unit,
) {
    Box(
        modifier
            .heightIn(min = alvoDeToque())
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = habilitado, role = Role.Button, onClick = aoClicar)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(texto, style = estilo) }
}

/** O botão encolhe um pouco assim que o dedo encosta: a resposta vem antes de o app terminar o serviço. */
@Composable
private fun Modifier.afunda(toque: MutableInteractionSource): Modifier {
    val apertado by toque.collectIsPressedAsState()
    val tamanho by animateFloatAsState(if (apertado) 0.97f else 1f, tween(90), label = "afunda")
    return graphicsLayer { scaleX = tamanho; scaleY = tamanho }
}

/** Botão lilás (ou cinza quando ainda não dá para tocar). */
@Composable
internal fun BotaoLilas(
    texto: String,
    habilitado: Boolean,
    modifier: Modifier = Modifier,
    fundo: Color = if (habilitado) CoresEntrada.Lilas else CoresEntrada.Borda,
    cor: Color = if (habilitado) CoresEntrada.Tinta else CoresEntrada.Apagado,
    carregando: Boolean = false,
    aoClicar: () -> Unit,
) {
    val toque = remember { MutableInteractionSource() }
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .afunda(toque)
            .clip(RoundedCornerShape(14.dp))
            .background(if (carregando) CoresEntrada.Lilas else fundo)
            .clickable(toque, LocalIndication.current, enabled = habilitado && !carregando, role = Role.Button, onClick = aoClicar)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (carregando) CircularProgressIndicator(color = CoresEntrada.Tinta, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
        else Text(texto, style = letra(16, 650, cor))
    }
}

@Composable
internal fun BotaoContornoEntrada(texto: String, habilitado: Boolean, aoClicar: () -> Unit) {
    val toque = remember { MutableInteractionSource() }
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .afunda(toque)
            .clip(RoundedCornerShape(14.dp))
            .border(1.5.dp, CoresEntrada.BordaBotao, RoundedCornerShape(14.dp))
            .clickable(toque, LocalIndication.current, enabled = habilitado, role = Role.Button, onClick = aoClicar)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) { Text(texto, style = letra(16, 650)) }
}

/** Botão branco oficial "Continuar com o Google", com o "G". */
@Composable
private fun BotaoGoogle(carregando: Boolean, habilitado: Boolean, aoClicar: () -> Unit) {
    val toque = remember { MutableInteractionSource() }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .afunda(toque)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .clickable(toque, LocalIndication.current, enabled = habilitado, role = Role.Button, onClick = aoClicar)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (carregando) {
            CircularProgressIndicator(color = Color(0xFF1F1F1F), strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
        } else {
            LogoG(Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text(tr("Continuar com o Google"), style = letra(16, 650, Color(0xFF1F1F1F)))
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
