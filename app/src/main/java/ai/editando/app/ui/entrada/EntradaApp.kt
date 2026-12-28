package ai.editando.app.ui.entrada

import ai.editando.app.Conta
import ai.editando.app.LoginGoogle
import ai.editando.app.Preferencias
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Liga a entrada à conta e às preferências de verdade. */
@Composable
fun EntradaApp(
    conta: Conta,
    prefs: Preferencias,
    /** Já respondeu as perguntas (ou não precisa mais responder). */
    boasVindasOk: Boolean,
    aoRespondido: () -> Unit,
    aoIdadeOk: () -> Unit,
    aoEntrar: () -> Unit,
    aoExcluida: () -> Unit,
) {
    val contexto = LocalContext.current
    val jaRespondeu = rememberUpdatedState(boasVindasOk)
    val respondido = rememberUpdatedState(aoRespondido)
    val idade = rememberUpdatedState(aoIdadeOk)
    val entrar = rememberUpdatedState(aoEntrar)
    val excluida = rememberUpdatedState(aoExcluida)
    val acoes = remember(contexto) {
        AcoesDoApp(contexto, conta, prefs, { jaRespondeu.value }, { respondido.value() }, { idade.value() }, { entrar.value() }, { excluida.value() })
    }
    val inicio = remember {
        InicioEntrada(
            passo = when {
                acoes.bloqueada -> Passo.Idade
                !boasVindasOk -> Passo.Abertura
                !acoes.idadeOk -> Passo.Idade
                else -> Passo.Conta
            },
            respostas = respostasGuardadas(prefs),
        )
    }
    TelaEntrada(
        acoes = acoes,
        inicio = inicio,
        somLigado = prefs.ligado("sons_app", true),
        aoMudarSom = { prefs.mudar("sons_app", it) },
    )
}

/** O que a pessoa já tinha respondido antes (quem vê as perguntas de novo encontra marcado). */
private fun respostasGuardadas(prefs: Preferencias) = Respostas(
    nome = prefs.texto("perfil_nome", ""),
    tipo = prefs.texto("perfil_nicho", "").ifBlank { null },
    redes = prefs.texto("perfil_plataformas", "").split(",").filter { it.isNotBlank() },
    trava = prefs.texto("perfil_desafio", "").ifBlank { null },
    minutos = prefs.numero("perfil_minutos", 30f).toInt(),
    dias = prefs.texto("perfil_dias", "").split(",").mapNotNull { it.toIntOrNull() }.filter { it in 0..6 },
)

private fun estiloDoNicho(nicho: String) = when (nicho) {
    "dicas" -> "clean"
    "podcast" -> "podcast"
    "vendas" -> "publicitario"
    "vlog" -> "cinematografico"
    else -> "viral"
}

private class AcoesDoApp(
    private val contexto: Context,
    private val conta: Conta,
    private val prefs: Preferencias,
    private val jaRespondeu: () -> Boolean,
    private val aoRespondido: () -> Unit,
    private val aoIdadeOk: () -> Unit,
    private val aoEntrar: () -> Unit,
    private val aoExcluida: () -> Unit,
) : AcoesEntrada {
    override val email get() = conta.email
    override val logado get() = conta.logado
    override val respondeu get() = jaRespondeu()
    override val idadeOk get() = prefs.ligado("idade_ok", false)
    override val bloqueada get() = prefs.ligado("idade_bloqueada", false)

    override fun salvarRespostas(r: Respostas, diasRespondidos: Boolean) {
        // Só grava o que foi respondido: pular não apaga o que já estava guardado.
        if (r.nome.isNotBlank()) prefs.mudar("perfil_nome", r.nome)
        if (r.redes.isNotEmpty()) prefs.mudar("perfil_plataformas", r.redes.joinToString(","))
        r.tipo?.let {
            // Só troca o estilo padrão se a resposta mudou (não desfaz a escolha feita nos ajustes).
            if (it != prefs.texto("perfil_nicho", "")) prefs.mudar("estilo_padrao", estiloDoNicho(it))
            prefs.mudar("perfil_nicho", it)
        }
        r.trava?.let { prefs.mudar("perfil_desafio", it) }
        prefs.mudar("perfil_minutos", r.minutos.toFloat())
        prefs.mudar("perfil_dias", r.dias.joinToString(","))
        prefs.mudar("meta_semana", if (diasRespondidos) r.dias.size.toFloat() else prefs.numero("meta_semana", 3f))
        marcarRespondido()
    }

    private fun marcarRespondido() {
        prefs.mudar("boas_vindas_ok", true)
        prefs.mudar("perguntas_revistas", true)
        aoRespondido()
    }

    override fun liberarIdade() {
        prefs.mudar("idade_ok", true)
        aoIdadeOk()
    }

    override fun bloquearIdade() = prefs.mudar("idade_bloqueada", true)

    override suspend fun excluirConta(): String? = when (val r = conta.excluir()) {
        Conta.Resultado.Ok -> { aoExcluida(); null }
        is Conta.Resultado.Erro -> r.mensagem
    }

    override suspend fun google(): Conta.Resultado? = when (val g = LoginGoogle.pedir(contexto)) {
        is LoginGoogle.Resposta.Ok -> conta.entrarComGoogle(g.idToken, g.nonceBruto)
        LoginGoogle.Resposta.Cancelou -> null
        is LoginGoogle.Resposta.Erro -> Conta.Resultado.Erro(g.mensagem)
    }

    override suspend fun criarConta(email: String, senha: String, zap: String, nome: String) = conta.cadastrar(email, senha, zap, nome)
    override suspend fun entrarComEmail(email: String, senha: String) = conta.entrar(email, senha)
    override suspend fun esqueciSenha(email: String) = conta.recuperarSenha(email)

    override fun entrou() {
        // Quem entrou numa conta que já existe pelo "Já tenho conta" não responde as perguntas.
        marcarRespondido()
        aoEntrar()
    }

    override suspend fun semana(tipo: String?, quantos: Int) =
        withContext(Dispatchers.IO) { SemanaModelos.modelos(contexto.applicationContext, tipo, quantos) }

    /** O app abre o modelo desta ideia uma vez, ao chegar (vazio = nenhuma). */
    override fun escolherIdeia(id: String) = prefs.mudar("ideia_primeira", id)
    override val ideiaGuardada get() = prefs.texto("ideia_primeira", "").isNotEmpty()
}
