package ai.editando.app.ui.entrada

import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.requiredSize
import ai.editando.app.Conta
import ai.editando.app.Idioma
import ai.editando.app.R
import ai.editando.app.modelos.Modelo
import ai.editando.app.modelos.PreviaDoModelo
import ai.editando.app.tr
import ai.editando.app.ui.ComPaleta
import ai.editando.app.ui.FonteEntrada
import ai.editando.app.ui.FonteNumero
import ai.editando.app.ui.IDADE_MINIMA
import ai.editando.app.ui.LINK_PRIVACIDADE
import ai.editando.app.ui.LINK_TERMOS
import ai.editando.app.ui.PaletaEscura
import ai.editando.app.ui.WHATSAPP_SUPORTE
import ai.editando.app.ui.abrirLink
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.SideEffect

/** As respostas, com os mesmos nomes que ficam guardados no aparelho. */
data class Respostas(
    val nome: String = "",
    /** humor, dicas, podcast, vendas, vlog ou games */
    val tipo: String? = null,
    /** tiktok, reels, shorts, kwai ou nenhuma */
    val redes: List<String> = emptyList(),
    /** tempo, retencao, legenda, visual ou ideias */
    val trava: String? = null,
    val minutos: Int = 30,
    /** 0 = segunda */
    val dias: List<Int> = emptyList(),
)

/** Onde a entrada começa. */
data class InicioEntrada(
    val passo: Passo = Passo.Abertura,
    val respostas: Respostas = Respostas(),
    /** true = a pessoa passou pelas perguntas (libera o Voltar da conta e da idade). */
    val veioDasPerguntas: Boolean = false,
    /** no gráfico: 0 = só hoje, 1 = com o app */
    val fase: Int = 0,
    val idade: Int? = null,
    /** 0 = passos, 1 = Entrar, 2 = Criar conta */
    val subtela: Int = 0,
)

/** Tudo que a entrada precisa do resto do app. A Vitrine usa uma versão de mentira. */
interface AcoesEntrada {
    val email: String
    val logado: Boolean
    /** false = ainda não passou pelas perguntas. */
    val respondeu: Boolean get() = true
    val idadeOk: Boolean
    val bloqueada: Boolean

    /** "Gostei" da primeira semana. [diasRespondidos] = false quando a pergunta dos dias foi pulada. */
    fun salvarRespostas(r: Respostas, diasRespondidos: Boolean)
    fun liberarIdade()
    fun bloquearIdade()
    /** Devolve a mensagem de erro, ou null se excluiu. */
    suspend fun excluirConta(): String?
    /** null = a pessoa desistiu na tela do Google. */
    suspend fun google(): Conta.Resultado?
    suspend fun criarConta(email: String, senha: String, zap: String, nome: String): Conta.Resultado
    suspend fun entrarComEmail(email: String, senha: String): Conta.Resultado
    suspend fun esqueciSenha(email: String): Conta.Resultado
    /** Entrou na conta (ou já estava nela). */
    fun entrou()
    /** Os modelos das ideias, um por dia escolhido. */
    suspend fun semana(tipo: String?, quantos: Int): List<Modelo>
    /** "Usar esta ideia" (vazio = seguiu sem escolher). */
    fun escolherIdeia(id: String)
    /** Já tem uma ideia guardada, esperando a pessoa entrar. */
    val ideiaGuardada: Boolean get() = false
}

private val SONS = mapOf(
    "avanca" to R.raw.proxima_tela, "texto" to R.raw.texto_aparece, "surge" to R.raw.opcao_aparece,
    "escolhe_0" to R.raw.toque_escolher_1, "escolhe_1" to R.raw.toque_escolher_2, "escolhe_2" to R.raw.toque_escolher_3,
    "tira" to R.raw.toque_desmarcar, "letra" to R.raw.tecla, "dente" to R.raw.relogio_dente,
    "dia_0" to R.raw.dia_1, "dia_1" to R.raw.dia_2, "dia_2" to R.raw.dia_3, "dia_3" to R.raw.dia_4,
    "dia_4" to R.raw.dia_5, "dia_5" to R.raw.dia_6, "dia_6" to R.raw.dia_7,
    "sobe" to R.raw.grafico_hoje, "app" to R.raw.grafico_app, "pronto" to R.raw.pronto,
)

/** A escala musical do desenho (para afinar os sons). */
private val NOTAS = floatArrayOf(392f, 440f, 523.25f, 587.33f, 659.25f, 783.99f, 880f, 1046.5f)

private fun SonsEntrada.escolhe(k: Int) {
    val i = k.mod(5)
    val arquivo = minOf(i, 2)
    toca("escolhe_$arquivo", NOTAS[2 + i] / NOTAS[2 + arquivo])
}
private fun SonsEntrada.surgiu(k: Int) = toca("surge", NOTAS[minOf(7, k)] / NOTAS[2])
private fun SonsEntrada.tecla(k: Int) = toca("letra", NOTAS[k.mod(8)] / NOTAS[3])
private fun SonsEntrada.dente(k: Int) = toca("dente", (1760f + k * 14) / 2180f)

private val SaidaDeCena = CubicBezierEasing(0.42f, 0f, 1f, 1f)

private val TIPOS = listOf("humor", "dicas", "vendas", "vlog", "podcast", "games")
private val REDES = listOf("tiktok", "reels", "shorts", "kwai", "nenhuma")
private val TRAVAS = listOf("tempo", "legenda", "retencao", "visual", "ideias")

private fun nomeDoTipo(id: String) = when (id) {
    "humor" -> tr("Humor")
    "dicas" -> tr("Dicas e aulas")
    "vendas" -> tr("Vender produto")
    "vlog" -> tr("Vlog")
    "podcast" -> tr("Podcast")
    else -> tr("Games")
}

private fun fraseDoTipo(id: String) = when (id) {
    "humor" -> tr("Corte seco e legenda que pula.")
    "dicas" -> tr("Legenda limpa, fácil de ler.")
    "vendas" -> tr("Título no começo, chamada no fim.")
    "vlog" -> tr("Ritmo calmo e cor de filme.")
    "podcast" -> tr("Frase inteira, sem cobrir quem fala.")
    else -> tr("Legenda forte e efeitos.")
}

private fun nomeDaRede(id: String) = when (id) {
    "tiktok" -> "TikTok"
    "reels" -> "Instagram"
    "shorts" -> "YouTube Shorts"
    "kwai" -> "Kwai"
    else -> tr("Ainda não posto")
}

private fun nomeDaTrava(id: String) = when (id) {
    "tempo" -> tr("Editar demora muito")
    "legenda" -> tr("Legenda dá trabalho")
    "retencao" -> tr("Ninguém vê até o final")
    "visual" -> tr("Não sei deixar bonito")
    else -> tr("Não sei o que postar")
}

private fun fraseDaTrava(id: String) = when (id) {
    "tempo" -> tr("Você escolhe o vídeo e ele já sai cortado, com legenda e música.")
    "legenda" -> tr("Ela sai sozinha, palavra por palavra, junto com a sua voz.")
    "retencao" -> tr("A Nota do Gancho mostra se os 3 primeiros segundos prendem.")
    "visual" -> tr("Cor, zoom e efeito já vêm no ponto em cada estilo.")
    else -> tr("O radar traz trends novas, com o modelo pronto.")
}

/** O motor usa outros nomes para algumas respostas; nunca guardar os do motor. */
private fun tipoNoMotor(id: String?) = if (id == "vendas") "venda" else id
private fun travaNoMotor(id: String?) = when (id) {
    "retencao" -> "saem"
    "visual" -> "feio"
    "ideias" -> "ideia"
    else -> id
}

private fun diaCurto(d: Int) = listOf(tr("Seg"), tr("Ter"), tr("Qua"), tr("Qui"), tr("Sex"), tr("Sáb"), tr("Dom"))[d]
private fun diaInteiro(d: Int) = listOf(tr("Segunda"), tr("Terça"), tr("Quarta"), tr("Quinta"), tr("Sexta"), tr("Sábado"), tr("Domingo"))[d]
private fun horas(min: Int): String {
    val h = min / 60
    val m = min % 60
    return when {
        h == 0 -> "$m min"
        m == 0 -> "${h}h"
        else -> "${h}h" + m.toString().padStart(2, '0')
    }
}

private fun csv(v: String) = v.split(",").filter { it.isNotBlank() }
private fun numeros(v: String) = csv(v).mapNotNull { it.toIntOrNull() }.filter { it in 0..6 }

/**
 * A entrada inteira: abertura, perguntas, gráfico, primeira semana, idade e conta.
 * Sempre no visual escuro. [parado] = tudo pronto, sem movimento (foto da Vitrine).
 */
@Composable
fun TelaEntrada(
    acoes: AcoesEntrada,
    inicio: InicioEntrada,
    somLigado: Boolean,
    aoMudarSom: (Boolean) -> Unit,
    parado: Boolean = false,
) {
    ComPaleta(PaletaEscura) { Conteudo(acoes, inicio, somLigado, aoMudarSom, parado) }
}

@Composable
private fun Conteudo(
    acoes: AcoesEntrada,
    inicio: InicioEntrada,
    somLigado: Boolean,
    aoMudarSom: (Boolean) -> Unit,
    parado: Boolean,
) {
    val contexto = LocalContext.current
    val foco = LocalFocusManager.current
    val escopo = rememberCoroutineScope()
    val calmo = remember { parado || animacoesDesligadas(contexto) }
    val antes = inicio.respostas

    // Tudo "saveable" (menos a senha e a idade): trocar de app não perde a pergunta nem as respostas.
    var passoN by rememberSaveable { mutableIntStateOf(inicio.passo.ordinal) }
    var fase by rememberSaveable { mutableIntStateOf(inicio.fase) }
    var vez by rememberSaveable { mutableIntStateOf(0) }
    var subtela by rememberSaveable { mutableIntStateOf(inicio.subtela) }
    var nome by rememberSaveable { mutableStateOf(antes.nome) }
    var tipo by rememberSaveable { mutableStateOf(antes.tipo?.takeIf { it in TIPOS }) }
    var redesTexto by rememberSaveable { mutableStateOf(antes.redes.filter { it in REDES }.joinToString(",")) }
    var trava by rememberSaveable { mutableStateOf(antes.trava?.takeIf { it in TRAVAS }) }
    var minutos by rememberSaveable { mutableIntStateOf(antes.minutos.coerceIn(15, 60)) }
    var diasTexto by rememberSaveable { mutableStateOf(antes.dias.joinToString(",")) }
    var diasPulados by rememberSaveable { mutableStateOf(false) }
    var idade by remember { mutableStateOf(inicio.idade) }
    var responsavel by remember { mutableStateOf(false) }
    var veioDasPerguntas by rememberSaveable { mutableStateOf(inicio.veioDasPerguntas) }
    var jaTenho by rememberSaveable { mutableStateOf(false) }

    var saindo by remember { mutableStateOf(false) }
    var andou by remember { mutableStateOf(false) }
    var pronto by remember { mutableIntStateOf(if (parado) 100 else 0) }
    var bloqueada by remember { mutableStateOf(acoes.bloqueada) }
    var temConta by remember { mutableStateOf(acoes.logado) }
    var excluindo by remember { mutableStateOf(false) }
    var erroExcluir by remember { mutableStateOf<String?>(null) }
    var semana by remember { mutableStateOf<List<Modelo>>(emptyList()) }
    var guardada by remember { mutableStateOf(acoes.ideiaGuardada) }

    val passo = Passo.entries[passoN]
    val redes = csv(redesTexto)
    val dias = numeros(diasTexto)
    val formulario = lembrarFormulario(acoes)

    // ---- sons ----
    val sons = remember { SonsEntrada(contexto.applicationContext, SONS) }
    sons.ligado = somLigado && !parado
    DisposableEffect(Unit) { onDispose { sons.soltar() } }

    // ---- barrinhas ----
    var acorda by remember { mutableIntStateOf(0) }
    val motor = remember {
        MotorEntrada(EstadoEntrada().also {
            it.passo = Passo.entries[passoN]; it.nome = nome; it.tipo = tipoNoMotor(tipo); it.trava = travaNoMotor(trava)
            it.redes = csv(redesTexto).count { r -> r != "nenhuma" }; it.aindaNaoPosta = "nenhuma" in csv(redesTexto)
            it.minutos = minutos; numeros(diasTexto).forEach { d -> it.dias[d] = true }
            it.comparando = fase == 1; it.pronto = pronto; it.idade = idade
        }).also { it.regua = max(5, idade ?: 30).toDouble(); it.arrumar() }
    }

    /** Passa as respostas para as barrinhas e acorda o desenho. */
    fun sincroniza(novaCena: Boolean) {
        val e = motor.estado
        val marcadas = csv(redesTexto)
        e.passo = Passo.entries[passoN]; e.nome = nome; e.tipo = tipoNoMotor(tipo); e.trava = travaNoMotor(trava)
        e.redes = marcadas.count { it != "nenhuma" }; e.aindaNaoPosta = "nenhuma" in marcadas
        e.minutos = minutos; val d = numeros(diasTexto); for (i in 0..6) e.dias[i] = i in d
        e.comparando = fase == 1; e.pronto = pronto; e.idade = idade
        if (calmo) motor.regua = max(5, idade ?: 30).toDouble() else motor.acordar(agoraEmSegundos(), novaCena)
        acorda++
    }
    LaunchedEffect(Unit) { sincroniza(true) }

    // ---- andar entre os passos ----
    var chegada by remember { mutableStateOf<Job?>(null) }

    /** Sons de quando o passo aparece. */
    fun chegou() {
        chegada?.cancel()
        chegada = escopo.launch {
            val p = Passo.entries[passoN]
            sons.toca("texto")
            if (p == Passo.Grafico) sons.toca(if (fase == 1) "app" else "sobe")
            if (p == Passo.Semana) { delay(200); sons.toca("pronto") }
            val quantas = when (p) { Passo.Tipo -> 6; Passo.Redes, Passo.Trava -> 5; Passo.Dias -> 7; else -> 0 }
            if (quantas > 0) {
                delay(inicioDasOpcoes(titulo(p, nome, fase, minutos, numeros(diasTexto).size).second, calmo).toLong())
                repeat(quantas) { sons.surgiu(it); delay(90) }
            }
        }
    }

    fun ir(novo: Passo, novaFase: Int = 0) {
        if (saindo) return
        chegada?.cancel()
        foco.clearFocus()
        sons.toca("avanca")
        andou = true
        fun trocar() {
            passoN = novo.ordinal; fase = novaFase; vez++; pronto = 0; saindo = false
            motor.regua = max(5, idade ?: 30).toDouble()
            if (calmo) sincroniza(true) else escopo.launch {
                // Montar o passo novo demora alguns quadros. Se a cena começasse antes, o motor contaria
                // esse tempo e as barrinhas sairiam todas juntas, em vez de uma atrás da outra.
                withFrameNanos { }
                withFrameNanos { }
                sincroniza(true)
            }
            chegou()
        }
        if (calmo) trocar() else {
            saindo = true
            escopo.launch { delay(200); trocar() }
        }
    }

    /** Depois da idade: entra direto, abre o "Entrar" ou mostra "Falta só a sua conta". */
    fun depoisDaIdade() {
        if (acoes.logado) acoes.entrou() else {
            ir(Passo.Conta)
            if (jaTenho) subtela = 1
        }
    }

    /** Sai das ideias: guarda as respostas e a ideia tocada (vazio = só "Continuar"). */
    fun seguirDaSemana(ideia: String) {
        if (saindo) return
        acoes.salvarRespostas(
            Respostas(nome.trim(), tipo, csv(redesTexto), trava, minutos, numeros(diasTexto)),
            diasRespondidos = !diasPulados,
        )
        acoes.escolherIdeia(ideia)
        guardada = ideia.isNotEmpty()
        veioDasPerguntas = true
        // PONTO VAZIO: entre a primeira semana e a idade entra uma tela futura.
        if (!acoes.idadeOk) ir(Passo.Idade) else depoisDaIdade()
    }

    fun jaTenhoConta() {
        sons.escolhe(0)
        jaTenho = true
        when {
            !acoes.idadeOk -> ir(Passo.Idade)
            acoes.logado -> acoes.entrou()
            else -> { if (Passo.entries[passoN] != Passo.Conta) ir(Passo.Conta); formulario.limpar(); subtela = 1 }
        }
    }

    // quem cria a conta por "Já tenho conta" ainda não respondeu: faz as perguntas agora
    formulario.aoContaNova = {
        formulario.limpar()
        jaTenho = false
        subtela = 0
        ir(Passo.Nome)
    }

    // ---- voltar ----
    val anterior: (() -> Unit)? = when (passo) {
        Passo.Abertura, Passo.Montando -> null
        Passo.Semana -> ({ ir(Passo.Grafico, 1) })
        Passo.Grafico -> ({ if (fase == 1) ir(Passo.Grafico, 0) else ir(Passo.Dias) })
        Passo.Idade -> when {
            bloqueada -> null
            veioDasPerguntas -> ({ ir(Passo.Semana) })
            jaTenho -> ({ jaTenho = false; ir(Passo.Abertura) })
            else -> null
        }
        Passo.Conta -> when {
            veioDasPerguntas -> ({ ir(Passo.Semana) })
            jaTenho -> ({ jaTenho = false; ir(Passo.Abertura) })
            else -> null
        }
        else -> ({ ir(Passo.entries[passoN - 1]) })
    }
    // Montando: o Voltar do celular não faz nada.
    BackHandler(enabled = subtela == 0 && (anterior != null || passo == Passo.Montando)) { anterior?.invoke() }

    // ---- montando ----
    LaunchedEffect(passoN, vez) {
        if (Passo.entries[passoN] != Passo.Montando || parado) return@LaunchedEffect
        if (calmo) {
            pronto = 100; sincroniza(false)
            delay(1200)
        } else {
            for (n in 1..100) {
                delay(52)
                pronto = n; motor.estado.pronto = n
                if (n % 25 == 1 && n > 1) sons.toca("texto")
                if (n == 100) { sons.escolhe(3); sincroniza(false) }
            }
            delay(1100)
        }
        ir(Passo.Semana)
    }

    // ---- primeira semana (lê o catálogo fora da tela principal) ----
    LaunchedEffect(tipo, dias.size) { semana = acoes.semana(tipo, dias.size) }

    // ---- telas de e-mail ----
    if (subtela != 0) {
        val voltar = { if (formulario.carregando == null) { formulario.limpar(); subtela = 0 } }
        BackHandler { voltar() }
        key(subtela) {
            TelaEmail(
                formulario, cadastro = subtela == 2, nome = nome, parado = calmo,
                aoVoltar = voltar,
                aoTrocar = { sons.escolhe(0); formulario.limpar(); subtela = if (subtela == 1) 2 else 1 },
            )
        }
        return
    }

    val (acima, grande) = titulo(passo, nome, fase, minutos, dias.size)
    val d0 = if (passo == Passo.Abertura) 0 else inicioDasOpcoes(grande, calmo)
    val d1 = if (calmo) 0 else d0 + 350
    val alfa by animateFloatAsState(if (saindo) 0f else 1f, if (saindo) tween(180, easing = SaidaDeCena) else snap(), label = "cena")
    val cena = Modifier.graphicsLayer { alpha = alfa }

    fun atraso(ms: Int) = if (calmo) 0 else ms

    val fim = when (passo) {
        Passo.Abertura -> 625f
        Passo.Nome -> 476f
        Passo.Tipo, Passo.Redes -> 616f
        Passo.Trava -> 700f
        Passo.Tempo -> 545f
        Passo.Dias -> 590f
        Passo.Grafico -> 630f
        Passo.Montando -> 580f
        Passo.Semana -> 600f // os cartões passam daqui e a tela rola
        Passo.Idade -> when {
            bloqueada -> if (temConta) 690f else 600f
            (idade ?: 0) in IDADE_MINIMA..17 -> 665f
            else -> 490f
        } + if (guardada && !bloqueada) 50f else 0f
        Passo.Conta -> 345f
    }

    PalcoEntrada { teclado ->
        // em tela baixa, o desenho de alguns passos encolhe em vez de rolar
        val encolhe = when (passo) { Passo.Abertura -> 180f; Passo.Trava -> 130f; Passo.Grafico -> 90f; else -> 0f }
        MeioDoPalco(
            fim, teclado, chave = passoN,
            campoFim = when (passo) { Passo.Nome -> 464f; Passo.Idade -> 316f; else -> null },
            encolhe = encolhe,
            topo = {
                // voltar, pular e som
                Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 36.dp).height(44.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (anterior != null) BotaoVoltar(anterior)
                    Spacer(Modifier.weight(1f))
                    if (passo.ordinal in 1..6) {
                        LinkEntrada(tr("Pular"), letra(14, 500, CoresEntrada.Fraco), !saindo, Modifier.wrapContentHeight(unbounded = true)) {
                            // pular volta ao que já estava guardado (ou ao padrão): não apaga resposta
                            when (passo) {
                                Passo.Nome -> nome = antes.nome
                                Passo.Tipo -> tipo = antes.tipo?.takeIf { it in TIPOS }
                                Passo.Redes -> redesTexto = antes.redes.filter { it in REDES }.joinToString(",")
                                Passo.Trava -> trava = antes.trava?.takeIf { it in TRAVAS }
                                Passo.Tempo -> minutos = antes.minutos.coerceIn(15, 60)
                                else -> { diasPulados = antes.dias.isEmpty(); diasTexto = antes.dias.ifEmpty { listOf(0, 2, 4) }.joinToString(",") }
                            }
                            ir(Passo.entries[passoN + 1])
                        }
                    }
                    BotaoSom(somLigado) {
                        aoMudarSom(!somLigado)
                        sons.ligado = !somLigado
                        sons.escolhe(0)
                    }
                }
            },
        ) { falta ->
            // as 56 barrinhas, na mesma escala e origem dos controles; encolhem junto com o passo
            val naTrava = passo == Passo.Trava && falta > 0f
            val escala by animateFloatAsState(if (naTrava) ((380f - falta - 16f - 170f) / 140f).coerceIn(0.4f, 1f) else 1f, if (calmo) snap() else tween(300), label = "escala")
            val desce by animateFloatAsState(if (naTrava) (170f + 380f - falta - 16f) / 2f - 282f else -falta, if (calmo) snap() else tween(300), label = "desce")
            val alfaBarras by animateFloatAsState(if (passo == Passo.Semana) 0f else 1f, if (calmo) snap() else tween(300), label = "barras")
            BarrinhasEntrada(
                motor, acorda, calmo,
                Modifier.matchParentSize().wrapContentSize(Alignment.TopStart, unbounded = true).size(390.dp, 844.dp).graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, 282f / 844f)
                    scaleX = escala; scaleY = escala; translationY = desce.dp.toPx()
                    alpha = alfaBarras
                },
            )

            Box(Modifier.fillMaxWidth().heightIn(min = (fim - falta).dp).then(cena)) {
                key(vez, passoN) {
                    // as ideias têm o próprio cabeçalho, mais alto, para os cartões caberem
                    if (passo != Passo.Abertura && passo != Passo.Semana) {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 28.dp).padding(top = 100.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(acima, style = letra(14, cor = CoresEntrada.Fraco, linha = 20), modifier = Modifier.escreve(0, 500, calmo))
                            TituloEscrito(
                                grande, letra(23, 650, linha = 29, fonte = FonteEntrada), calmo, Modifier.fillMaxWidth().padding(top = 5.dp),
                                realce = if (passo == Passo.Grafico && fase == 1) horas(max(0, dias.size * 4 * (minutos - MotorEntrada.MINUTOS_NO_APP))) else "",
                                corRealce = CoresEntrada.Lilas,
                                // no desenho a segunda linha começa em "leva" (só em português)
                                quebra = if (grande == "Quanto tempo você leva editando um vídeo?") 3 else -1,
                            )
                        }
                    }
                    when (passo) {
                        Passo.Abertura -> Abertura(motor, calmo, saindo, falta, sons) { sincroniza(false) }
                        Passo.Nome -> Nome(nome, calmo, atraso(d0), aoMudar = { v ->
                            if (v.length <= 24) {
                                nome = v
                                if (!calmo) motor.letraDigitada(agoraEmSegundos())
                                sons.tecla(v.length)
                                sincroniza(false)
                            }
                        }, aoTerminar = { if (nome.isNotBlank()) ir(Passo.Tipo) else foco.clearFocus() })
                        Passo.Tipo -> Tipos(tipo, calmo, d0) { id, i -> tipo = id; sons.escolhe(i); sincroniza(true) }
                        Passo.Redes -> Redes(redes, calmo, d0) { id, i ->
                            val tinha = id in redes
                            sons.run { if (tinha) toca("tira") else escolhe(i) }
                            redesTexto = when {
                                tinha -> redes - id
                                id == "nenhuma" -> listOf(id)
                                else -> redes - "nenhuma" + id
                            }.joinToString(",")
                            sincroniza(true)
                        }
                        Passo.Trava -> Travas(trava, calmo, d0, falta) { id, i -> trava = id; sons.escolhe(i); sincroniza(true) }
                        Passo.Tempo -> Relogio(minutos, calmo, atraso(d0), atraso(d1)) { m ->
                            if (m != minutos) { minutos = m; sons.dente(m); sincroniza(false) }
                        }
                        Passo.Dias -> Dias(dias, motor, calmo, d0, atraso(d1)) { d ->
                            val tinha = d in dias
                            if (!calmo) motor.diaTocado(d, agoraEmSegundos())
                            sons.run { if (tinha) toca("tira") else toca("dia_$d") }
                            diasTexto = (if (tinha) dias - d else (dias + d).sorted()).joinToString(",")
                            diasPulados = false
                            sincroniza(false)
                        }
                        Passo.Grafico -> Grafico(dias, minutos, fase, calmo, atraso(d0), atraso(d1), falta)
                        Passo.Montando -> {
                            val frases = listOf(
                                tipo?.let { tr("Legenda no estilo {0}", nomeDoTipo(it).lowercase(Idioma.locale())) } ?: tr("Separando a sua legenda"),
                                tr("Ajustando cortes e efeitos"),
                                tr("Marcando {0}", listaDeDias(dias)),
                                tr("Tudo pronto"),
                            )
                            val qual = minOf(3, pronto / 27)
                            Box(Modifier.fillMaxWidth().padding(horizontal = 32.dp).padding(top = 540.dp).semantics { liveRegion = LiveRegionMode.Polite }, contentAlignment = Alignment.TopCenter) {
                                key(qual) { Text(frases[qual], style = letra(17, 600, linha = 24), modifier = Modifier.escreve(0, 500, calmo)) }
                            }
                        }
                        Passo.Semana -> Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 88.dp, bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp).padding(bottom = 2.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                TituloEscrito(grande, letra(23, 650, linha = 29, fonte = FonteEntrada), calmo, Modifier.fillMaxWidth())
                                Text(porqueDasIdeias(dias, tipo, diasPulados, semana), style = letra(14, cor = CoresEntrada.Claro, linha = 20), modifier = Modifier.fillMaxWidth().escreve(350, 600, calmo))
                            }
                            semana.forEachIndexed { i, modelo ->
                                val dia = dias.getOrNull(i) ?: return@forEachIndexed
                                CartaoIdeia(dia, modelo, atraso(d0 + i * 110), calmo) { sons.escolhe(i); seguirDaSemana(modelo.id) }
                            }
                        }
                        Passo.Idade -> Idade(
                            guardada, idade, bloqueada, responsavel, temConta, excluindo, erroExcluir, motor, calmo, atraso(d0), atraso(d1),
                            aoMudar = { n ->
                                if (!bloqueada && n != idade) { idade = n; responsavel = false; sons.dente(n ?: 0) }
                                sincroniza(false)
                            },
                            aoResponsavel = { sons.run { if (responsavel) toca("tira") else escolhe(0) }; responsavel = !responsavel },
                            aoExcluir = {
                                excluindo = true
                                erroExcluir = null
                                escopo.launch {
                                    erroExcluir = acoes.excluirConta()
                                    if (erroExcluir == null) temConta = false
                                    excluindo = false
                                }
                            },
                        )
                        Passo.Conta -> if (guardada) AvisoDaIdeia(Modifier.padding(top = 200.dp).surge(atraso(d0), calmo, 500))
                    }
                }
            }
        }

        // ---- botão de baixo ----
        Box(Modifier.fillMaxWidth().then(cena)) {
            key(vez, passoN) {
                if (passo == Passo.Conta) {
                    BlocoConta(
                        formulario, atraso(d0), calmo,
                        aoUsarEmail = { sons.escolhe(0); formulario.limpar(); subtela = 2 },
                        aoEntrar = { sons.escolhe(0); formulario.limpar(); subtela = 1 },
                        aoContinuarGoogle = { sons.toca("pronto"); formulario.google() },
                    )
                } else if (passo != Passo.Montando) {
                    val travado = when (passo) {
                        Passo.Nome -> nome.isBlank()
                        Passo.Tipo -> tipo == null
                        Passo.Redes -> redes.isEmpty()
                        Passo.Trava -> trava == null
                        Passo.Dias -> dias.isEmpty()
                        Passo.Idade -> !bloqueada && (idade ?: 0).let { it < 1 || (it in IDADE_MINIMA..17 && !responsavel) }
                        else -> false
                    }
                    val rotulo = when (passo) {
                        Passo.Abertura -> tr("Começar")
                        Passo.Nome -> tr("Sou eu")
                        Passo.Tipo -> tr("É esse")
                        Passo.Redes -> if ("nenhuma" in redes) tr("Vou começar agora") else tr("Posto aí")
                        Passo.Trava -> tr("Quero resolver isso")
                        Passo.Tempo -> tr("Uns {0} minutos", minutos)
                        Passo.Dias -> tr("Esses dias")
                        Passo.Grafico -> if (fase == 1) tr("Quero esse tempo de volta") else tr("E com o Editando.ai?")
                        Passo.Semana -> tr("Continuar")
                        else -> when {
                            bloqueada -> tr("Falar com o suporte")
                            (idade ?: 0) > 1 -> tr("Tenho {0} anos", idade)
                            else -> tr("Continuar")
                        }
                    }
                    val opcoes = when (passo) { Passo.Tipo -> 6; Passo.Redes, Passo.Trava -> 5; Passo.Dias -> 7; Passo.Semana -> dias.size; else -> 0 }
                    val quando = if (passo == Passo.Abertura) 1100 else d0 + 200 + opcoes * 70 + (if (passo == Passo.Grafico) 1200 else 0)
                    val fundo by animateColorAsState(if (travado) CoresEntrada.Borda else CoresEntrada.Lilas, if (calmo) snap() else tween(300), label = "fundo")
                    val cor by animateColorAsState(if (travado) CoresEntrada.Apagado else CoresEntrada.Tinta, if (calmo) snap() else tween(300), label = "cor")

                    fun avancar() {
                        if (saindo) return
                        when (passo) {
                            Passo.Abertura -> ir(if (acoes.bloqueada) Passo.Idade else Passo.Nome)
                            Passo.Grafico -> if (fase == 0) ir(Passo.Grafico, 1) else ir(Passo.Montando)
                            Passo.Semana -> seguirDaSemana("")
                            Passo.Idade -> {
                                val n = idade ?: 0
                                when {
                                    bloqueada -> abrirLink(contexto, WHATSAPP_SUPORTE)
                                    n < IDADE_MINIMA -> {
                                        sons.toca("tira")
                                        acoes.bloquearIdade()
                                        bloqueada = true
                                        foco.clearFocus()
                                        sincroniza(false)
                                    }
                                    else -> { acoes.liberarIdade(); depoisDaIdade() }
                                }
                            }
                            else -> ir(Passo.entries[passoN + 1])
                        }
                    }

                    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
                        BotaoLilas(
                            rotulo, !travado,
                            modifier = Modifier.padding(top = 8.dp).surge(atraso(quando), calmo, 500),
                            fundo = fundo, cor = cor,
                        ) { avancar() }
                        if (passo == Passo.Abertura) {
                            Spacer(Modifier.height(10.dp))
                            LinkEntrada(
                                tr("Já tenho conta"), letra(15, 600, CoresEntrada.Claro), !saindo,
                                Modifier.align(Alignment.CenterHorizontally).surge(atraso(1300), calmo, 500),
                            ) { jaTenhoConta() }
                        }
                        Spacer(Modifier.height(if (teclado) 8.dp else if (passo == Passo.Abertura) 24.dp else 30.dp))
                    }
                }
            }
        }
    }
}

/** A linha pequena e o título de cada passo. */
private fun titulo(passo: Passo, nomeCompleto: String, fase: Int, minutos: Int, quantosDias: Int): Pair<String, String> {
    val nome = nomeCompleto.trim()
    val videos = quantosDias * 4
    return when (passo) {
        Passo.Abertura -> "" to ""
        Passo.Nome -> tr("Pra começar") to tr("Como a gente te chama?")
        Passo.Tipo -> (if (nome.isNotEmpty()) tr("Prazer, {0}", nome) else tr("Prazer")) to tr("Que tipo de vídeo você faz?")
        Passo.Redes -> tr("Pode marcar mais de um") to tr("Onde você posta?")
        Passo.Trava -> tr("Escolha o que mais pesa") to tr("O que te trava hoje?")
        Passo.Tempo -> tr("Pode ser no olho") to tr("Quanto tempo você leva editando um vídeo?")
        Passo.Dias -> tr("Toque nos dias") to tr("Em quais dias você quer gravar?")
        Passo.Grafico -> if (fase == 1) {
            tr("Com o Editando.ai") to tr("Voltam {0} pra você", horas(max(0, videos * (minutos - MotorEntrada.MINUTOS_NO_APP))))
        } else {
            tr("{0} vídeos em 4 semanas", videos) to tr("São {0} só editando", horas(videos * minutos))
        }
        Passo.Montando -> (if (nome.isNotEmpty()) tr("Só um instante, {0}", nome) else tr("Só um instante")) to tr("Montando do seu jeito")
        Passo.Semana -> "" to tr("Ideias prontas para você gravar")
        Passo.Idade -> tr("Última pergunta") to tr("Quantos anos você tem?")
        Passo.Conta -> (if (nome.isNotEmpty()) tr("Tudo pronto, {0}", nome) else tr("Tudo pronto")) to tr("Falta só a sua conta")
    }
}

private fun listaDeDias(dias: List<Int>): String {
    val nomes = dias.map { diaInteiro(it).lowercase(Idioma.locale()) }
    return when {
        nomes.size > 3 -> tr("{0} dias na semana", nomes.size)
        nomes.size > 1 -> tr("{0} e {1}", nomes.dropLast(1).joinToString(", "), nomes.last())
        else -> nomes.firstOrNull() ?: tr("a sua semana")
    }
}

// ------------------------------------------------------------------ ideias

/** Uma linha dizendo por que a pessoa está vendo aquelas ideias, com os dias e o tipo que ela respondeu. */
private fun porqueDasIdeias(dias: List<Int>, tipo: String?, diasPulados: Boolean, modelos: List<Modelo>): String {
    val quais = listaDeDias(dias)
    // só diz o tipo quando todos os modelos mostrados são mesmo dele (dicas, podcast e games usam modelos gerais)
    fun todosSao(vararg categorias: String) = modelos.isNotEmpty() && modelos.all { m -> m.categorias.any { it in categorias } }
    val deQue = when {
        tipo == "humor" && todosSao("humor") -> tr("de humor")
        tipo == "vendas" && todosSao("negocio") -> tr("para vender")
        tipo == "vlog" && todosSao("viagem", "dia-a-dia") -> tr("de vlog")
        else -> null
    }
    return when {
        deQue == null && diasPulados -> tr("Sugerimos {0}. Separamos uma ideia para cada dia.", quais)
        deQue == null -> tr("Você marcou {0}. Separamos uma ideia para cada dia.", quais)
        diasPulados -> tr("Sugerimos {0}. Separamos uma ideia {1} para cada dia.", quais, deQue)
        else -> tr("Você marcou {0}. Separamos uma ideia {1} para cada dia.", quais, deQue)
    }
}

/** Confirma que o toque em "Usar esta ideia" valeu. */
@Composable
private fun AvisoDaIdeia(modifier: Modifier = Modifier) {
    Text(
        tr("Sua ideia está guardada. Ela abre quando você entrar."),
        style = letra(14, 600, CoresEntrada.Lilas, 20),
        modifier = Modifier.fillMaxWidth().then(modifier).padding(horizontal = 40.dp),
    )
}

/** A ideia de um dia: a capa do próprio modelo, o que é, o que gravar e o botão. */
@Composable
private fun CartaoIdeia(dia: Int, modelo: Modelo, atraso: Int, calmo: Boolean, aoUsar: () -> Unit) {
    val ideia = SemanaModelos.ideia(modelo)
    Row(
        Modifier.fillMaxWidth().surge(atraso, calmo, 500)
            .background(CoresEntrada.Caixa, RoundedCornerShape(16.dp))
            .border(1.dp, CoresEntrada.Borda, RoundedCornerShape(16.dp))
            .padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PreviaDoModelo(modelo, Modifier.size(76.dp, 135.dp).clip(RoundedCornerShape(10.dp)))
        Column(Modifier.weight(1f)) {
            Text(diaInteiro(dia), style = letra(13, 650, CoresEntrada.Lilas, alinhar = TextAlign.Start))
            Text(ideia.titulo, style = letra(16, 650, linha = 20, alinhar = TextAlign.Start), modifier = Modifier.padding(top = 2.dp))
            Text(ideia.frase, style = letra(13, cor = CoresEntrada.Claro, linha = 18, alinhar = TextAlign.Start), modifier = Modifier.padding(top = 4.dp))
            Box(
                Modifier.padding(top = 6.dp).fillMaxWidth().heightIn(min = alvoDeToque())
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.5.dp, CoresEntrada.Lilas, RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button, onClick = aoUsar)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) { Text(tr("Usar esta ideia"), style = letra(14, 650, CoresEntrada.Lilas)) }
        }
    }
}

// ------------------------------------------------------------------ topo

/** Um traço do desenho (os mesmos pontos do SVG). */
private fun tracos(d: String): Path = PathParser().parsePathString(d).toPath()

@Composable
private fun Icone(caminhos: List<Path>, caixa: Float, tamanho: Int, traco: Float, cor: Color) {
    Canvas(Modifier.size(tamanho.dp)) {
        val e = size.width / caixa
        scale(e, e, Offset.Zero) {
            caminhos.forEach { drawPath(it, cor, style = Stroke(traco, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
        }
    }
}

@Composable
internal fun BotaoVoltar(aoVoltar: () -> Unit) {
    val seta = remember { listOf(tracos("M15 5l-7 7 7 7")) }
    Box(
        Modifier.requiredSize(alvoDeToque()).clip(RoundedCornerShape(50))
            .clickable(role = Role.Button, onClick = aoVoltar)
            .semantics { contentDescription = tr("Voltar") },
        contentAlignment = Alignment.Center,
    ) { Icone(seta, 24f, 24, 2.2f, CoresEntrada.Claro) }
}

@Composable
private fun BotaoSom(ligado: Boolean, aoTrocar: () -> Unit) {
    val som = remember { listOf(tracos("M3 8v4h3l4 3.5v-11L6 8z"), tracos("M13 7.2a4 4 0 0 1 0 5.6M15.4 5a7 7 0 0 1 0 10")) }
    val mudo = remember { listOf(tracos("M3 8v4h3l4 3.5v-11L6 8z"), tracos("M13.5 8l4 4M17.5 8l-4 4")) }
    Box(
        Modifier.requiredSize(alvoDeToque()).clip(RoundedCornerShape(50))
            .clickable(role = Role.Button, onClick = aoTrocar)
            .semantics { contentDescription = if (ligado) tr("Desligar o som") else tr("Ligar o som") },
        contentAlignment = Alignment.Center,
    ) { Icone(if (ligado) som else mudo, 20f, 20, 1.7f, CoresEntrada.Fraco) }
}

// ------------------------------------------------------------------ passos

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Abertura(motor: MotorEntrada, calmo: Boolean, saindo: Boolean, falta: Float, sons: SonsEntrada, aoAcordar: () -> Unit) {
    var editado by remember { mutableStateOf(true) }
    var dente by remember { mutableIntStateOf(-1) }
    AntesDepois(
        parada = calmo,
        saindo = saindo,
        altura = 394f - falta,
        modifier = Modifier.offset((195f - (394f - falta) * 222f / 394f / 2f).dp, 72.dp).surge(0, calmo, 700, comDesfoque = false),
        aoQuadro = { a, segundo ->
            motor.estado.agulha = a.toDouble(); motor.estado.segundoDoVideo = segundo
            editado = a > 0.45f
            if (calmo) aoAcordar() // sem movimento: as barrinhas só pulam para o lugar
        },
        aoArrastar = { x ->
            val d = denteDaAgulha(x)
            if (d != dente) { dente = d; sons.dente(d * 4) }
            aoAcordar()
        },
    )
    val cor1 by animateColorAsState(if (editado) CoresEntrada.Apagado else CoresEntrada.Texto, if (calmo) snap() else tween(500), label = "grava")
    val cor2 by animateColorAsState(if (editado) CoresEntrada.Lilas else CoresEntrada.Apagado, if (calmo) snap() else tween(500), label = "edita")
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = (554f - falta).dp), horizontalAlignment = Alignment.CenterHorizontally) {
        val grande = letra(26, 650, linha = 32, fonte = FonteEntrada)
        FlowRow(Modifier.escreve(350, 800, calmo).semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
            Text(tr("Você grava."), style = grande.copy(color = cor1))
            Text(tr("O app edita."), style = grande.copy(color = cor2))
        }
        Text(
            tr("Corta as pausas, legenda e ajusta a cor."),
            style = letra(15, cor = CoresEntrada.Fraco, linha = 21),
            modifier = Modifier.padding(top = 8.dp).escreve(750, 800, calmo),
        )
    }
}

@Composable
private fun Nome(nome: String, calmo: Boolean, d0: Int, aoMudar: (String) -> Unit, aoTerminar: () -> Unit) {
    var focado by remember { mutableStateOf(false) }
    val estilo = letra(17, 600)
    BasicTextField(
        value = nome,
        onValueChange = aoMudar,
        singleLine = true,
        textStyle = estilo,
        cursorBrush = SolidColor(CoresEntrada.Lilas),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { aoTerminar() }),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 40.dp)
            .padding(top = 412.dp)
            .surge(d0, calmo, 500)
            .onFocusChanged { focado = it.isFocused }
            .semantics { contentDescription = tr("Seu nome") },
        decorationBox = { miolo ->
            Box(
                Modifier.heightIn(min = 52.dp)
                    .background(CoresEntrada.Caixa, RoundedCornerShape(14.dp))
                    .border(1.5.dp, if (focado) CoresEntrada.Lilas else CoresEntrada.BordaCampo, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (nome.isEmpty() && !focado) Text(tr("Seu nome"), style = estilo.copy(color = CoresEntrada.Apagado))
                miolo()
            }
        },
    )
}

/** Botão de resposta: borda e fundo lilás quando marcado. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Opcao(
    texto: String,
    marcada: Boolean,
    atraso: Int,
    calmo: Boolean,
    modifier: Modifier = Modifier,
    centro: Boolean = true,
    risco: Boolean = false,
    aoTocar: () -> Unit,
) {
    val borda by animateColorAsState(if (marcada) CoresEntrada.Lilas else CoresEntrada.Borda, if (calmo) snap() else tween(200), label = "borda")
    val fundo by animateColorAsState(if (marcada) CoresEntrada.Marcada else CoresEntrada.Caixa, if (calmo) snap() else tween(200), label = "fundo")
    val mostrar = remember { BringIntoViewRequester() }
    LaunchedEffect(marcada) {
        if (marcada) { withFrameNanos { }; mostrar.bringIntoView() }
    }
    Row(
        modifier
            .bringIntoViewRequester(mostrar)
            .surge(atraso, calmo, 450)
            .heightIn(min = 46.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(fundo)
            .border(1.5.dp, borda, RoundedCornerShape(13.dp))
            .clickable(role = Role.Button, onClick = aoTocar)
            .semantics { selected = marcada }
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (centro) Arrangement.Center else Arrangement.SpaceBetween,
    ) {
        Text(texto, style = letra(15, 550), modifier = if (risco) Modifier.weight(1f, fill = false) else Modifier)
        if (risco) Risco(marcada, calmo)
    }
}

/** O "certo" que se desenha quando a opção é marcada. */
@Composable
private fun Risco(marcado: Boolean, calmo: Boolean) {
    val quanto by animateFloatAsState(if (marcado) 1f else 0f, if (calmo) snap() else tween(300, easing = CubicBezierEasing(0f, 0f, 0.58f, 1f)), label = "risco")
    val certo = remember { tracos("M3 8.5l3.4 3.4L13 5") }
    val medida = remember { PathMeasure() }
    Canvas(Modifier.size(16.dp)) {
        if (quanto <= 0f) return@Canvas
        val e = size.width / 16f
        val pedaco = Path()
        medida.setPath(certo, false)
        medida.getSegment(0f, medida.length * quanto, pedaco, true)
        scale(e, e, Offset.Zero) { drawPath(pedaco, CoresEntrada.Lilas, style = Stroke(2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
    }
}

/**
 * A frase de resposta, que se escreve a cada escolha. [altura] é o espaço do desenho até as
 * opções; com letra grande a frase cresce e empurra as opções para baixo.
 */
@Composable
private fun Resposta(texto: String?, altura: Int, margem: Int, calmo: Boolean) {
    Box(
        Modifier.fillMaxWidth().heightIn(min = altura.dp).padding(horizontal = margem.dp).padding(bottom = 6.dp).semantics { liveRegion = LiveRegionMode.Polite },
        contentAlignment = Alignment.TopCenter,
    ) {
        if (texto != null) key(texto) { Text(texto, style = letra(14, cor = CoresEntrada.Claro, linha = 20), modifier = Modifier.escreve(200, 500, calmo)) }
    }
}

@Composable
private fun Tipos(tipo: String?, calmo: Boolean, d0: Int, aoEscolher: (String, Int) -> Unit) {
    // com letra grande, uma opção por linha: em duas colunas os nomes quebrariam no meio
    val colunas = if (LocalDensity.current.fontScale > 1.15f) 1 else 2
    Column(Modifier.fillMaxWidth().padding(top = 396.dp)) {
        Resposta(tipo?.let { fraseDoTipo(it) }, 66, 48, calmo)
        Column(Modifier.fillMaxWidth().padding(horizontal = 28.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TIPOS.chunked(colunas).forEachIndexed { linha, grupo ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    grupo.forEachIndexed { coluna, id ->
                        val i = linha * colunas + coluna
                        Opcao(nomeDoTipo(id), tipo == id, if (calmo) 0 else d0 + i * 90, calmo, Modifier.weight(1f)) { aoEscolher(id, i) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Redes(redes: List<String>, calmo: Boolean, d0: Int, aoTocar: (String, Int) -> Unit) {
    val dica = when {
        redes.isEmpty() -> ""
        "nenhuma" in redes -> tr("O primeiro sai daqui.")
        redes.size == 1 -> tr("Já sai no tamanho certo.")
        else -> tr("Um vídeo serve para os {0}.", redes.size)
    }
    Column(Modifier.fillMaxWidth().padding(top = 400.dp)) {
        Box(Modifier.fillMaxWidth().heightIn(min = 62.dp).padding(horizontal = 48.dp).padding(bottom = 6.dp), contentAlignment = Alignment.TopCenter) {
            Text(dica, style = letra(14, cor = CoresEntrada.Claro, linha = 20), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
        FlowRow(
            Modifier.fillMaxWidth().padding(horizontal = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            REDES.forEachIndexed { i, id ->
                Opcao(nomeDaRede(id), id in redes, if (calmo) 0 else d0 + i * 90, calmo) { aoTocar(id, i) }
            }
        }
    }
}

@Composable
private fun Travas(trava: String?, calmo: Boolean, d0: Int, falta: Float, aoEscolher: (String, Int) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = (380f - falta).dp)) {
        Resposta(trava?.let { fraseDaTrava(it) }, 60, 44, calmo)
        Column(Modifier.fillMaxWidth().padding(horizontal = 28.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            TRAVAS.forEachIndexed { i, id ->
                Opcao(nomeDaTrava(id), trava == id, if (calmo) 0 else d0 + i * 90, calmo, Modifier.fillMaxWidth(), centro = false, risco = true) { aoEscolher(id, i) }
            }
        }
    }
}

/** O relógio que se gira. Com o TalkBack, ajusta como um controle deslizante. */
@Composable
private fun Relogio(minutos: Int, calmo: Boolean, d0: Int, d1: Int, aoMudar: (Int) -> Unit) {
    val atual = androidx.compose.runtime.rememberUpdatedState(minutos)
    val mudar = androidx.compose.runtime.rememberUpdatedState(aoMudar)
    Column(
        Modifier
            .offset(65.dp, 226.dp)
            .size(260.dp)
            .surge(d0, calmo, 500)
            .clip(RoundedCornerShape(50))
            .pointerInput(Unit) {
                awaitEachGesture {
                    var ultimo = atual.value
                    fun girar(ponto: Offset, arrastando: Boolean) {
                        val x = ponto.x - size.width / 2f
                        val y = ponto.y - size.height / 2f
                        val graus = (Math.toDegrees(atan2(x.toDouble(), -y.toDouble())) + 360) % 360
                        var m = (graus / 30).roundToInt() * 5
                        if (m == 0) m = 60
                        m = max(15, m)
                        // arrastando não pula do fim para o começo do relógio
                        if (arrastando && abs(m - ultimo) > 25) return
                        if (m != ultimo) { ultimo = m; mudar.value(m) }
                    }
                    val primeiro = awaitFirstDown()
                    primeiro.consume()
                    girar(primeiro.position, false)
                    while (true) {
                        val dedo = awaitPointerEvent().changes.firstOrNull { it.id == primeiro.id } ?: break
                        if (!dedo.pressed) break
                        dedo.consume()
                        girar(dedo.position, true)
                    }
                }
            }
            .semantics(mergeDescendants = true) {
                contentDescription = tr("Minutos para editar um vídeo")
                stateDescription = tr("{0} minutos", minutos)
                progressBarRangeInfo = ProgressBarRangeInfo(minutos.toFloat(), 15f..60f, 8)
                setProgress { v -> mudar.value(((v / 5).roundToInt() * 5).coerceIn(15, 60)); true }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("$minutos", style = letra(50, 650, linha = 52, fonte = FonteNumero).copy(fontFeatureSettings = "tnum"))
        Text(tr("minutos"), style = letra(14, cor = CoresEntrada.Fraco, linha = 20))
    }
    Text(tr("Gire para ajustar"), style = letra(14, cor = CoresEntrada.Fraco), modifier = Modifier.fillMaxWidth().padding(top = 524.dp).surge(d1, calmo, 500))
}

@Composable
private fun Dias(dias: List<Int>, motor: MotorEntrada, calmo: Boolean, d0: Int, d1: Int, aoTocar: (Int) -> Unit) {
    // cada dia tem 48 dp de toque (em tela estreita o desenho encolhe, então a coluna cresce em pontos)
    val coluna = alvoDeToque(48f).value.coerceAtMost(55f)
    SideEffect { motor.colunaDoDia = coluna.toDouble() }
    Row(Modifier.offset(((390f - 7 * coluna) / 2).dp, 198.dp).width((7 * coluna).dp)) {
        for (d in 0..6) {
            val marcado = d in dias
            val fundo by animateColorAsState(if (marcado) CoresEntrada.Lilas else Color.Transparent, if (calmo) snap() else tween(200), label = "dia")
            val cor by animateColorAsState(if (marcado) CoresEntrada.Tinta else CoresEntrada.Claro, if (calmo) snap() else tween(200), label = "letra")
            Box(
                Modifier
                    .width(coluna.dp)
                    .height(176.dp)
                    .surge(if (calmo) 0 else d0 + d * 50, calmo, 450)
                    .toggleable(value = marcado, role = Role.Checkbox) { aoTocar(d) }
                    .semantics(mergeDescendants = true) { contentDescription = diaInteiro(d) },
                contentAlignment = Alignment.TopCenter,
            ) {
                // o nome do dia vira uma pílula cheia quando marcado
                Box(
                    Modifier.padding(horizontal = 2.dp).fillMaxWidth().heightIn(min = 48.dp)
                        .background(fundo, RoundedCornerShape(9.dp))
                        .border(1.dp, if (marcado) CoresEntrada.Lilas else CoresEntrada.BordaBotao, RoundedCornerShape(9.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    // a letra do botão cresce só até 115%: acima disso o nome encostaria no vizinho
                    val escala = LocalDensity.current.fontScale
                    Text(diaCurto(d), style = letra(13, 650, cor).copy(fontSize = (13 * minOf(escala, 1.15f) / escala).sp), maxLines = 1, softWrap = false)
                }
            }
        }
    }
    Text(tr("próximas 4 semanas"), style = letra(13, cor = CoresEntrada.Fraco), modifier = Modifier.fillMaxWidth().padding(top = 376.dp).surge(d1, calmo, 500))
    Column(
        Modifier.fillMaxWidth().padding(start = 36.dp, end = 36.dp, top = 424.dp).surge(d1, calmo, 500),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            when (dias.size) {
                0 -> tr("Marque pelo menos um dia")
                1 -> tr("1 vídeo por semana")
                else -> tr("{0} vídeos por semana", dias.size)
            },
            style = letra(17, 650, CoresEntrada.Lilas, 22),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        Text(tr("Para cada dia marcado, separamos uma ideia de vídeo pronta."), style = letra(14, cor = CoresEntrada.Claro, linha = 20))
    }
}

/** Grade, legenda e aviso do gráfico. As colunas são as próprias barrinhas. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Grafico(dias: List<Int>, minutos: Int, fase: Int, calmo: Boolean, d0: Int, d1: Int, falta: Float) {
    val videos = dias.size * 4
    val hoje = videos * minutos
    val noApp = videos * MotorEntrada.MINUTOS_NO_APP
    val passoH = when { hoje <= 120 -> 0.5; hoje <= 240 -> 1.0; hoje <= 480 -> 2.0; hoje <= 960 -> 4.0; else -> 8.0 }
    val linhas = buildList {
        add(482f to "")
        var h = passoH
        while (hoje > 0 && h * 60 <= hoje + 0.1) {
            add((482 - h * 60 / hoje * 186).toFloat() to horas((h * 60).roundToInt()))
            h += passoH
        }
    }
    linhas.forEach { (y, rotulo) ->
        Box(Modifier.offset(24.dp, (y - falta).dp).width(342.dp).surge(d0, calmo, 400)) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(CoresEntrada.Borda))
            if (rotulo.isNotEmpty()) {
                Text(rotulo, style = letra(13, cor = CoresEntrada.Fraco, linha = 16, alinhar = TextAlign.Start), modifier = Modifier.offset(y = (-18).dp))
            }
        }
    }
    Row(Modifier.offset(58.dp, (490f - falta).dp).width(308.dp).surge(d0, calmo, 400)) {
        for (s in 1..4) Text(tr("Sem. {0}", s), style = letra(13, cor = CoresEntrada.Fraco), modifier = Modifier.weight(1f))
    }
    val descricao = tr("Tempo somado em 4 semanas: hoje {0}, com o app {1}", horas(hoje), horas(noApp))
    Box(Modifier.offset(24.dp, (280f - falta).dp).size(342.dp, 200.dp).semantics { contentDescription = descricao })

    val corHoje by animateColorAsState(if (fase == 1) Color(0xFF7E848C) else Color(0xFFD6D9DD), if (calmo) snap() else tween(500), label = "hoje")
    Column(Modifier.fillMaxWidth().padding(top = (538f - falta).dp)) {
        FlowRow(Modifier.fillMaxWidth().heightIn(min = 50.dp).padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally)) {
            Legenda(corHoje, tr("Hoje, {0}", horas(hoje)), Modifier.surge(d1, calmo, 400))
            if (fase == 1) Legenda(CoresEntrada.Lilas, tr("Com o app, {0}", horas(noApp)), Modifier.surge(if (calmo) 0 else 500, calmo, 400))
        }
        Text(
            if (fase == 1) tr("Estimativa com as suas respostas e {0} minutos por vídeo no app.", MotorEntrada.MINUTOS_NO_APP)
            else tr("{0} minutos em cada um, somados dia a dia.", minutos),
            style = letra(13, cor = CoresEntrada.Fraco, linha = 19),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 40.dp).surge(d1, calmo, 500),
        )
    }
}

@Composable
private fun Legenda(cor: Color, texto: String, modifier: Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(8.dp).background(cor, RoundedCornerShape(4.dp)))
        Text(texto, style = letra(15, linha = 20))
    }
}

/**
 * Idade: começa vazia; digita ou arrasta a régua (desenhada pelas barrinhas).
 * Menos de 13 bloqueia; de 13 a 17 pede a confirmação do responsável.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Idade(
    ideiaGuardada: Boolean,
    idade: Int?,
    bloqueada: Boolean,
    responsavel: Boolean,
    temConta: Boolean,
    excluindo: Boolean,
    erroExcluir: String?,
    motor: MotorEntrada,
    calmo: Boolean,
    d0: Int,
    d1: Int,
    aoMudar: (Int?) -> Unit,
    aoResponsavel: () -> Unit,
    aoExcluir: () -> Unit,
) {
    val foco = LocalFocusManager.current
    val contexto = LocalContext.current
    val mudar = androidx.compose.runtime.rememberUpdatedState(aoMudar)
    val presa = androidx.compose.runtime.rememberUpdatedState(bloqueada)

    // a régua: arrastar anda 13 pontos por ano e continua um pouco no impulso
    Box(
        Modifier
            .offset(0.dp, 220.dp)
            .size(390.dp, 210.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val primeiro = awaitFirstDown()
                    if (presa.value) return@awaitEachGesture
                    primeiro.consume()
                    foco.clearFocus()
                    val x0 = primeiro.position.x
                    val v0 = motor.regua
                    var ultimoX = x0
                    var ultimoT = primeiro.uptimeMillis
                    var velocidade = 0.0
                    var arrastou = false
                    motor.arrastandoRegua = true
                    try {
                        while (true) {
                            val dedo = awaitPointerEvent().changes.firstOrNull { it.id == primeiro.id } ?: break
                            if (!dedo.pressed) break
                            dedo.consume()
                            val x = dedo.position.x
                            velocidade = 0.7 * velocidade + 0.3 * ((x - ultimoX).toDp().value / max(8L, dedo.uptimeMillis - ultimoT))
                            ultimoX = x
                            ultimoT = dedo.uptimeMillis
                            if (abs(x - x0) > viewConfiguration.touchSlop) arrastou = true
                            if (!arrastou) continue
                            motor.regua = (v0 - (x - x0).toDp().value / 13).coerceIn(5.0, 99.0)
                            mudar.value(motor.regua.roundToInt())
                        }
                    } finally {
                        motor.arrastandoRegua = false
                    }
                    if (arrastou) mudar.value((motor.regua - velocidade * 160 / 13).roundToInt().coerceIn(5, 99))
                }
            }
            .semantics {
                contentDescription = tr("Sua idade em anos")
                stateDescription = idade?.toString() ?: tr("Sem resposta")
                progressBarRangeInfo = ProgressBarRangeInfo((idade ?: 30).toFloat(), 5f..99f, 93)
                setProgress { v -> if (presa.value) false else { mudar.value(v.roundToInt().coerceIn(5, 99)); true } }
            },
    )

    // linha do tamanho da letra: o cursor fica do tamanho do número e não desce até o "anos"
    val numero = letra(60, 650, linha = 60, fonte = FonteNumero)
    var digitando by remember { mutableStateOf(false) }
    val escrito = idade?.toString().orEmpty()
    BasicTextField(
        // o cursor fica sempre depois do número, mesmo quando ele vem da régua
        value = TextFieldValue(escrito, TextRange(escrito.length)),
        onValueChange = { v -> if (v.text != escrito) aoMudar(v.text.filter { it.isDigit() }.take(2).toIntOrNull()) },
        singleLine = true,
        enabled = !bloqueada,
        textStyle = numero,
        cursorBrush = SolidColor(CoresEntrada.Lilas),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { foco.clearFocus() }),
        modifier = Modifier.offset(135.dp, 226.dp).width(120.dp).surge(d0, calmo, 500).onFocusChanged { digitando = it.isFocused }.semantics { contentDescription = tr("Sua idade em anos") },
        decorationBox = { miolo ->
            Box(Modifier.heightIn(min = 70.dp), contentAlignment = Alignment.Center) {
                if (idade == null && !digitando) Text("?", style = numero.copy(color = CoresEntrada.Apagado))
                miolo()
            }
        },
    )
    Text(tr("anos"), style = letra(14, cor = CoresEntrada.Fraco), modifier = Modifier.fillMaxWidth().padding(top = 296.dp).surge(d0, calmo, 500))
    // empilhados: com letra grande, um empurra o outro em vez de passar por cima
    Column(Modifier.fillMaxWidth().padding(top = 446.dp)) {
        Box(Modifier.fillMaxWidth().heightIn(min = if (bloqueada) 70.dp else 60.dp).padding(horizontal = 44.dp).padding(bottom = 8.dp), contentAlignment = Alignment.TopCenter) {
            Text(
                tr("Arraste a régua ou digite. A sua idade não fica guardada."),
                style = letra(14, cor = CoresEntrada.Fraco, linha = 20),
                modifier = Modifier.surge(d1, calmo, 500),
            )
        }

        if (!bloqueada && ideiaGuardada) AvisoDaIdeia(Modifier.padding(bottom = 10.dp).surge(d1, calmo, 500))

        if (!bloqueada && (idade ?: 0) in IDADE_MINIMA..17) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 28.dp).surge(0, calmo, 400)) {
                Text(tr("Chame sua mãe, seu pai ou outro responsável para ler com você."), style = letra(15, linha = 21), modifier = Modifier.fillMaxWidth())
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(22.dp, Alignment.CenterHorizontally)) {
                    val link = letra(15, 600, CoresEntrada.Lilas).copy(textDecoration = TextDecoration.Underline)
                    LinkEntrada(tr("Termos de uso"), link, true) { abrirLink(contexto, LINK_TERMOS) }
                    LinkEntrada(tr("Política de privacidade"), link, true) { abrirLink(contexto, LINK_PRIVACIDADE) }
                }
                val borda = if (responsavel) CoresEntrada.Lilas else CoresEntrada.BordaBotao
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(CoresEntrada.Caixa)
                        .border(1.5.dp, borda, RoundedCornerShape(14.dp))
                        .toggleable(value = responsavel, role = Role.Checkbox) { aoResponsavel() }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val fundo by animateColorAsState(if (responsavel) CoresEntrada.Lilas else Color.Transparent, if (calmo) snap() else tween(200), label = "resp")
                    Box(Modifier.size(20.dp).background(fundo, RoundedCornerShape(6.dp)).border(1.5.dp, borda, RoundedCornerShape(6.dp)))
                    Text(tr("Meu responsável leu e concorda"), style = letra(15, 550, alinhar = TextAlign.Start))
                }
            }
        }

        if (bloqueada) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 36.dp).surge(0, calmo, 400), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    tr("Ainda não dá para usar o Editando.ai. Ele é para quem tem {0} anos ou mais. Se você errou a idade, fale com o suporte.", IDADE_MINIMA),
                    style = letra(15, linha = 22),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
                )
                if (temConta) {
                    LinkEntrada(
                        if (excluindo) tr("Excluindo…") else tr("Excluir minha conta"),
                        letra(15, 700, CoresEntrada.Perigo).copy(textDecoration = TextDecoration.Underline),
                        !excluindo, Modifier.padding(top = 6.dp), aoExcluir,
                    )
                }
                erroExcluir?.let { Text(it, style = letra(14, cor = CoresEntrada.Perigo, linha = 20)) }
            }
        }
    }
}
