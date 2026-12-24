package ai.editando.app.ui

import ai.editando.app.tr

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.SentimentVerySatisfied
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.automirrored.outlined.TrendingDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.editando.app.Preferencias
import kotlinx.coroutines.delay

/** Uma opção de resposta: o que aparece e a "reação" do app quando a pessoa escolhe. */
private data class Opcao(
    val id: String,
    val titulo: String,
    val icone: ImageVector? = null,
    val reacao: String = "",
)

private val PLATAFORMAS = listOf(
    Opcao("tiktok", "TikTok"),
    Opcao("reels", tr("Instagram Reels")),
    Opcao("shorts", tr("YouTube Shorts")),
    Opcao("kwai", "Kwai"),
    Opcao("nenhuma", tr("Ainda não posto")),
)

/** Tipo de conteúdo -> estilo que o app recomenda. */
private val NICHOS = listOf(
    Opcao("humor", tr("Humor e entretenimento"), Icons.Outlined.SentimentVerySatisfied, tr("Humor pede corte seco e legenda que pula. Vou deixar o estilo Viral pronto.")),
    Opcao("dicas", tr("Dicas e ensino"), Icons.Outlined.School, tr("Quem ensina precisa de legenda limpa e fácil de ler. Estilo Clean na mão.")),
    Opcao("podcast", tr("Podcast e entrevistas"), Icons.Outlined.Mic, tr("Cortes de podcast prendem com frase inteira em caixa. Estilo Podcast separado.")),
    Opcao("vendas", tr("Vender um produto"), Icons.Outlined.Campaign, tr("Vídeo de venda precisa de título e chamada. Estilo Publicitário pronto.")),
    Opcao("vlog", tr("Vlog e lifestyle"), Icons.Outlined.Movie, tr("Vlog fica lindo com ritmo calmo e cara de filme. Estilo Cinematográfico.")),
    Opcao("games", tr("Games"), Icons.Outlined.SportsEsports, tr("Gameplay com legenda forte e efeitos. Estilo Viral, que é o mais animado.")),
)

private fun estiloDoNicho(nicho: String) = when (nicho) {
    "dicas" -> "clean"
    "podcast" -> "podcast"
    "vendas" -> "publicitario"
    "vlog" -> "cinematografico"
    else -> "viral"
}

private val DESAFIOS = listOf(
    Opcao("tempo", tr("Editar leva horas"), Icons.Outlined.AccessTime, tr("Daqui pra frente é: escolhe o vídeo, toca em criar e pronto.")),
    Opcao("retencao", tr("As pessoas saem do vídeo cedo"), Icons.AutoMirrored.Outlined.TrendingDown, tr("A Nota do Gancho vai te mostrar se os 3 primeiros segundos prendem.")),
    Opcao("legenda", tr("Legenda dá muito trabalho"), Icons.Outlined.ClosedCaption, tr("Legenda palavra por palavra, sincronizada sozinha. Esquece isso.")),
    Opcao("visual", tr("Não sei deixar o vídeo bonito"), Icons.Outlined.Palette, tr("Cor, zoom e efeitos já vêm no ponto em cada estilo.")),
    Opcao("ideias", tr("Não sei o que postar"), Icons.Outlined.Lightbulb, tr("A Nota do Gancho também te dá ganchos prontos para começar o vídeo.")),
)

private val METAS = listOf(
    Opcao("2", "2", reacao = tr("Começo firme. Constância vale mais que quantidade.")),
    Opcao("3", "3", reacao = tr("Ritmo bom para crescer sem se cansar.")),
    Opcao("5", "5", reacao = tr("Agora sim, ritmo de quem quer crescer de verdade.")),
    Opcao("7", "7", reacao = tr("Todo dia! O app vai ser seu braço direito.")),
)

private const val TOTAL_PERGUNTAS = 5

/**
 * Boas-vindas (aparece uma vez, antes da idade e do login).
 * 5 perguntas rápidas que deixam o app com a cara da pessoa:
 * nome, onde posta, tipo de conteúdo (vira o estilo padrão), maior dificuldade
 * (vira a ferramenta em destaque no início) e meta de vídeos por semana.
 */
@Composable
fun TelaBoasVindas(prefs: Preferencias, emailSalvo: String, aoTerminar: () -> Unit) {
    ComPaleta(PaletaEscura) { ConteudoBoasVindas(prefs, emailSalvo, aoTerminar) }
}

@Composable
private fun ConteudoBoasVindas(prefs: Preferencias, emailSalvo: String, aoTerminar: () -> Unit) {
    val p = LocalPaleta.current

    // Tudo "saveable": girar a tela ou trocar de app não perde a pergunta nem as respostas.
    // Quem já respondeu alguma coisa antes encontra a resposta marcada.
    var passo by rememberSaveable { mutableIntStateOf(0) }       // 0..4 perguntas, 5 montando, 6 pronto
    var indo by remember { mutableStateOf(true) }                // direção da animação
    var ultimaTroca by remember { mutableLongStateOf(0L) }
    var nome by rememberSaveable { mutableStateOf(prefs.texto("perfil_nome", "").ifBlank { sugestaoNome(emailSalvo) }) }
    var plataformasTexto by rememberSaveable { mutableStateOf(prefs.texto("perfil_plataformas", "")) }
    val plataformas = plataformasTexto.split(",").filter { it.isNotBlank() }
    var nicho by rememberSaveable {
        mutableStateOf<String?>(NICHOS.firstOrNull { it.id == prefs.texto("perfil_nicho", "") }?.id)
    }
    var desafio by rememberSaveable {
        mutableStateOf<String?>(DESAFIOS.firstOrNull { it.id == prefs.texto("perfil_desafio", "") }?.id)
    }
    var meta by rememberSaveable {
        mutableStateOf<String?>(METAS.firstOrNull { it.id == prefs.numero("meta_semana", 0f).toInt().toString() }?.id)
    }

    /**
     * Vai para a próxima pergunta, uma de cada vez e só quando a pessoa toca.
     * [de] é a pergunta de onde veio o toque: toque duplo, ou toque na tela que
     * está saindo, não pula a pergunta seguinte.
     */
    fun avancar(de: Int) {
        val agora = SystemClock.uptimeMillis()
        if (de != passo || agora - ultimaTroca < 500) return
        ultimaTroca = agora
        indo = true
        passo = de + 1
    }

    fun voltar() {
        if (passo in 1..TOTAL_PERGUNTAS - 1) {
            ultimaTroca = SystemClock.uptimeMillis()
            indo = false
            passo--
        }
    }

    fun salvar() {
        prefs.mudar("perfil_nome", nome.trim())
        prefs.mudar("perfil_plataformas", plataformasTexto)
        nicho?.let {
            // Só troca o estilo padrão se a resposta mudou (não desfaz a escolha feita nos ajustes).
            if (it != prefs.texto("perfil_nicho", "")) prefs.mudar("estilo_padrao", estiloDoNicho(it))
            prefs.mudar("perfil_nicho", it)
        }
        desafio?.let { prefs.mudar("perfil_desafio", it) }
        prefs.mudar("meta_semana", meta?.toFloat() ?: prefs.numero("meta_semana", 3f))
    }

    BackHandler(enabled = passo in 1..TOTAL_PERGUNTAS - 1) { voltar() }

    Column(
        Modifier
            .fillMaxSize()
            .background(p.fundo)
            .systemBarsPadding()
            .imePadding(),
    ) {
        if (passo < TOTAL_PERGUNTAS) {
            Topo(
                passo = passo,
                podeVoltar = passo > 0,
                aoVoltar = { voltar() },
                aoPular = { avancar(passo) }, // pula só esta pergunta
            )
        }

        AnimatedContent(
            targetState = passo,
            transitionSpec = {
                val d = if (indo) 1 else -1
                (slideInHorizontally(tween(380)) { it / 3 * d } + fadeIn(tween(380)))
                    .togetherWith(slideOutHorizontally(tween(300)) { -it / 3 * d } + fadeOut(tween(250)))
            },
            modifier = Modifier.weight(1f),
            label = "passo",
        ) { etapa ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Column(Modifier.widthIn(max = 480.dp).fillMaxSize()) {
                    when (etapa) {
                        0 -> PerguntaNome(nome, { nome = it }) { avancar(0) }
                        1 -> Pergunta(
                            titulo = tr("Onde você posta seus vídeos?"),
                            subtitulo = tr("Pode marcar mais de um."),
                        ) {
                            PLATAFORMAS.forEachIndexed { i, o ->
                                CartaoOpcao(
                                    o,
                                    selecionada = o.id in plataformas,
                                    multipla = true,
                                    atraso = 80 * i,
                                ) {
                                    val novas = when {
                                        o.id == "nenhuma" -> listOf("nenhuma")
                                        o.id in plataformas -> plataformas - o.id
                                        else -> plataformas - "nenhuma" + o.id
                                    }
                                    plataformasTexto = novas.joinToString(",")
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            BotaoContinuar(habilitado = plataformas.isNotEmpty()) { avancar(1) }
                        }
                        2 -> Pergunta(titulo = tr("Que tipo de vídeo é o seu?")) {
                            NICHOS.forEachIndexed { i, o ->
                                CartaoOpcao(o, selecionada = nicho == o.id, atraso = 70 * i) {
                                    nicho = o.id
                                }
                            }
                        }
                        3 -> Pergunta(titulo = tr("O que mais te trava hoje?")) {
                            DESAFIOS.forEachIndexed { i, o ->
                                CartaoOpcao(o, selecionada = desafio == o.id, atraso = 70 * i) {
                                    desafio = o.id
                                }
                            }
                        }
                        4 -> PerguntaMeta(meta) { o -> meta = o.id }
                        5 -> Montando(nome) { salvar(); avancar(5) }
                        else -> Pronto(nome, nicho, desafio, (meta ?: "3").toInt(), aoTerminar)
                    }
                }
            }
        }

        // Resposta do app e botão sempre visíveis embaixo: nenhuma pergunta avança sozinha.
        if (passo in 2..4) {
            val escolhida = when (passo) {
                2 -> NICHOS.firstOrNull { it.id == nicho }
                3 -> DESAFIOS.firstOrNull { it.id == desafio }
                else -> METAS.firstOrNull { it.id == meta }
            }
            val aqui = passo
            Column(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .widthIn(max = 480.dp)
                    .padding(horizontal = 22.dp, vertical = 14.dp),
            ) {
                BalaoReacao(escolhida?.reacao)
                BotaoContinuar(
                    habilitado = escolhida != null,
                    texto = if (aqui == 4) tr("Montar meu estúdio") else tr("Continuar"),
                ) { avancar(aqui) }
            }
        }
    }
}

private fun sugestaoNome(email: String): String {
    val antes = email.substringBefore("@").substringBefore(".").substringBefore("_")
    val letras = antes.takeWhile { it.isLetter() }
    return if (letras.length in 3..14) letras.replaceFirstChar { it.uppercase() } else ""
}

// ------------------------------------------------------------------ partes

@Composable
private fun Topo(passo: Int, podeVoltar: Boolean, aoVoltar: () -> Unit, aoPular: () -> Unit) {
    val p = LocalPaleta.current
    Column(Modifier.padding(start = 12.dp, end = 18.dp, top = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .graphicsLayer { alpha = if (podeVoltar) 1f else 0f }
                    .toque(habilitado = podeVoltar) { aoVoltar() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = tr("Voltar"), tint = p.texto)
            }
            Spacer(Modifier.weight(1f))
            Text(
                tr("Pular"),
                color = p.textoSuave,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .toque { aoPular() }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        // barra em segmentos, cada pergunta enche o seu
        Row(Modifier.padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(TOTAL_PERGUNTAS) { i ->
                val cheio by animateFloatAsState(
                    if (i <= passo) 1f else 0f,
                    tween(450, easing = FastOutSlowInEasing),
                    label = "seg",
                )
                Box(
                    Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(p.borda),
                ) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(cheio).background(p.destaque))
                }
            }
        }
    }
}

@Composable
private fun Pergunta(
    titulo: String,
    subtitulo: String? = null,
    conteudo: @Composable () -> Unit,
) {
    val p = LocalPaleta.current
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 20.dp),
    ) {
        Text(
            titulo,
            color = p.texto,
            fontSize = 30.sp,
            lineHeight = 34.sp,
            fontFamily = FonteTitulo,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.6).sp,
            modifier = Modifier.entrada(60),
        )
        if (subtitulo != null) {
            Text(subtitulo, color = p.textoSuave, fontSize = 15.sp, modifier = Modifier.padding(top = 6.dp).entrada(120))
        }
        Spacer(Modifier.height(20.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { conteudo() }
    }
}

/** Balão que aparece com a "resposta" do app à escolha da pessoa. */
@Composable
private fun BalaoReacao(reacao: String?) {
    val p = LocalPaleta.current
    AnimatedVisibility(
        visible = reacao != null,
        enter = fadeIn(tween(250)) + slideInVertically(spring(dampingRatio = 0.6f)) { it / 2 },
        exit = fadeOut(tween(150)),
    ) {
        Row(
            Modifier
                .padding(bottom = 12.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(p.roxoClaro)
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                Modifier.size(28.dp).clip(CircleShape).background(p.roxo),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(12.dp))
            Text(reacao ?: "", color = p.texto, fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun CartaoOpcao(
    o: Opcao,
    selecionada: Boolean,
    multipla: Boolean = false,
    atraso: Int = 0,
    habilitado: Boolean = true,
    aoClicar: () -> Unit,
) {
    val p = LocalPaleta.current
    val pulo = remember { Animatable(1f) }
    LaunchedEffect(selecionada) {
        if (selecionada) {
            pulo.snapTo(0.94f)
            pulo.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 500f))
        }
    }
    Row(
        Modifier
            .entrada(120 + atraso)
            .graphicsLayer { scaleX = pulo.value; scaleY = pulo.value }
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (selecionada) p.roxoClaro else p.superficie)
            .border(1.5.dp, if (selecionada) p.roxo else p.borda, RoundedCornerShape(18.dp))
            .toque(habilitado) { aoClicar() }
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (o.icone != null) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selecionada) p.roxo else p.superficie2),
                contentAlignment = Alignment.Center,
            ) {
                Icon(o.icone, contentDescription = null, tint = if (selecionada) Color.White else p.texto, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(14.dp))
        }
        Text(o.titulo, color = p.texto, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        // marcador: quadrado para múltipla escolha, círculo para única
        val forma = if (multipla) RoundedCornerShape(7.dp) else CircleShape
        Box(
            Modifier
                .size(24.dp)
                .clip(forma)
                .background(if (selecionada) p.destaque else Color.Transparent)
                .border(1.5.dp, if (selecionada) p.destaque else p.bordaCampo, forma),
            contentAlignment = Alignment.Center,
        ) {
            if (selecionada) Icon(Icons.Outlined.Check, contentDescription = null, tint = p.sobreDestaque, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun BotaoContinuar(habilitado: Boolean, texto: String = tr("Continuar"), aoClicar: () -> Unit) {
    val p = LocalPaleta.current
    Box(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (habilitado) p.roxo else p.superficie2)
            .toque(habilitado) { aoClicar() },
        contentAlignment = Alignment.Center,
    ) {
        Text(texto, color = if (habilitado) Color.White else p.textoSuave, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PerguntaNome(nome: String, aoMudar: (String) -> Unit, aoContinuar: () -> Unit) {
    val p = LocalPaleta.current
    val foco = LocalFocusManager.current
    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 20.dp)) {
        Text(
            tr("Bem-vindo ao Editando.ai"),
            color = p.destaque,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.entrada(0),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            tr("Antes de tudo, como a gente te chama?"),
            color = p.texto,
            fontSize = 30.sp,
            lineHeight = 34.sp,
            fontFamily = FonteTitulo,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.6).sp,
            modifier = Modifier.entrada(80),
        )
        Text(
            tr("São 5 perguntas rápidas para deixar o app com a sua cara."),
            color = p.textoSuave,
            fontSize = 15.sp,
            modifier = Modifier.padding(top = 8.dp).entrada(140),
        )
        Spacer(Modifier.height(26.dp))
        TextField(
            value = nome,
            onValueChange = { if (it.length <= 24) aoMudar(it) },
            singleLine = true,
            placeholder = { Text(tr("Seu nome"), fontSize = 22.sp) },
            textStyle = androidx.compose.ui.text.TextStyle(
                fontSize = 22.sp,
                fontFamily = FonteTitulo,
                fontWeight = FontWeight.Bold,
            ),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { foco.clearFocus(); if (nome.isNotBlank()) aoContinuar() }),
            shape = RoundedCornerShape(18.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = p.superficie2,
                unfocusedContainerColor = p.superficie,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                cursorColor = p.destaque,
                focusedTextColor = p.texto,
                unfocusedTextColor = p.texto,
                focusedPlaceholderColor = p.textoSuave.copy(alpha = 0.5f),
                unfocusedPlaceholderColor = p.textoSuave.copy(alpha = 0.5f),
            ),
            modifier = Modifier.fillMaxWidth().entrada(200),
        )
        Spacer(Modifier.weight(1f))
        BotaoContinuar(habilitado = nome.isNotBlank()) { foco.clearFocus(); aoContinuar() }
    }
}

@Composable
private fun PerguntaMeta(meta: String?, aoEscolher: (Opcao) -> Unit) {
    val p = LocalPaleta.current
    Pergunta(
        titulo = tr("Quantos vídeos por semana você quer postar?"),
        subtitulo = tr("Vira a sua meta no início do app. Dá para mudar depois."),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            METAS.forEachIndexed { i, o ->
                val sel = meta == o.id
                val escala by animateFloatAsState(if (sel) 1.06f else 1f, spring(dampingRatio = 0.4f), label = "meta")
                Column(
                    Modifier
                        .weight(1f)
                        .entrada(120 + 70 * i)
                        .graphicsLayer { scaleX = escala; scaleY = escala }
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (sel) p.destaque else p.superficie)
                        .border(1.5.dp, if (sel) p.destaque else p.borda, RoundedCornerShape(20.dp))
                        .toque { aoEscolher(o) }
                        .padding(vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        o.titulo,
                        color = if (sel) p.sobreDestaque else p.texto,
                        fontSize = 34.sp,
                        fontFamily = FonteTitulo,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        if (o.id == "7") tr("todo dia") else "vídeos",
                        color = if (sel) p.sobreDestaque else p.textoSuave,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

/** "Montando seu estúdio": itens vão sendo marcados um por um. */
@Composable
private fun Montando(nome: String, aoTerminar: () -> Unit) {
    val p = LocalPaleta.current
    val itens = listOf(
        tr("Separando o seu estilo de legenda"),
        tr("Ajustando cortes e efeitos"),
        tr("Colocando sua meta no início"),
        tr("Deixando tudo pronto"),
    )
    var feitos by remember { mutableIntStateOf(0) }
    val batida = pulso(0.7f, 1.4f, 450)
    LaunchedEffect(Unit) {
        delay(350)
        repeat(itens.size) {
            delay(620)
            feitos = it + 1
        }
        delay(450)
        aoTerminar()
    }
    Column(
        Modifier.fillMaxSize().padding(horizontal = 26.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            if (nome.isNotBlank()) tr("Segura aí, {0}…", nome.trim()) else tr("Segura aí…"),
            color = p.texto,
            fontSize = 30.sp,
            lineHeight = 34.sp,
            fontFamily = FonteTitulo,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.entrada(0),
        )
        Text(
            tr("Estou montando o seu estúdio."),
            color = p.textoSuave,
            fontSize = 16.sp,
            modifier = Modifier.padding(top = 6.dp).entrada(80),
        )
        Spacer(Modifier.height(30.dp))
        itens.forEachIndexed { i, t ->
            val feito = i < feitos
            val ativo = i == feitos
            Row(
                Modifier.padding(vertical = 9.dp).entrada(140 + 60 * i),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val v by animateFloatAsState(if (feito) 1f else 0f, spring(dampingRatio = 0.45f), label = "ok")
                Box(
                    Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (feito) p.destaque else p.superficie2),
                    contentAlignment = Alignment.Center,
                ) {
                    if (feito) {
                        Icon(
                            Icons.Outlined.Check,
                            contentDescription = null,
                            tint = p.sobreDestaque,
                            modifier = Modifier.size(18.dp).graphicsLayer { scaleX = v; scaleY = v },
                        )
                    } else if (ativo) {
                        Box(Modifier.size(8.dp).graphicsLayer { scaleX = batida; scaleY = batida }.clip(CircleShape).background(p.texto))
                    }
                }
                Spacer(Modifier.width(14.dp))
                Text(
                    t,
                    color = if (feito || ativo) p.texto else p.textoSuave,
                    fontSize = 16.sp,
                    fontWeight = if (ativo) FontWeight.Bold else FontWeight.Medium,
                )
            }
        }
    }
}

/** Tela final: resumo personalizado com o estilo recomendado rodando num celular. */
@Composable
private fun Pronto(nome: String, nicho: String?, desafio: String?, meta: Int, aoTerminar: () -> Unit) {
    val p = LocalPaleta.current
    val estilo = estiloPorId(estiloDoNicho(nicho ?: "humor"))
    val ferramenta = when (desafio) {
        "retencao", "ideias" -> tr("Nota do Gancho")
        "legenda" -> tr("Legendas automáticas")
        "visual" -> tr("Cor e efeitos")
        else -> tr("Edição automática")
    }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(8.dp))
        CelularDemo(
            Modifier.height(250.dp).entrada(0),
            frases = listOf(tr("tudo pronto"), if (nome.isNotBlank()) nome.trim() else tr("pode gravar"), tr("bora editar")),
        )
        Spacer(Modifier.height(24.dp))
        Text(
            if (nome.isNotBlank()) tr("Seu estúdio está pronto, {0}.", nome.trim()) else tr("Seu estúdio está pronto."),
            color = p.texto,
            fontSize = 30.sp,
            lineHeight = 34.sp,
            textAlign = TextAlign.Center,
            fontFamily = FonteTitulo,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.entrada(120),
        )
        Spacer(Modifier.height(20.dp))
        Column(Modifier.fillMaxWidth().entrada(220), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LinhaResumo(tr("Seu estilo"), estilo.nome, estilo.cor)
            LinhaResumo(tr("Em destaque pra você"), ferramenta, p.roxo)
            LinhaResumo(tr("Meta da semana"), if (meta >= 7) tr("Todo dia") else tr("{0} vídeos", meta), p.destaque)
        }
        Spacer(Modifier.height(24.dp))
        Box(Modifier.entrada(320)) {
            BotaoContinuar(habilitado = true, texto = tr("Começar a editar")) { aoTerminar() }
        }
    }
}

@Composable
private fun LinhaResumo(rotulo: String, valor: String, cor: Color) {
    val p = LocalPaleta.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(p.superficie)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(cor))
        Spacer(Modifier.width(12.dp))
        Text(rotulo, color = p.textoSuave, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(valor, color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}
