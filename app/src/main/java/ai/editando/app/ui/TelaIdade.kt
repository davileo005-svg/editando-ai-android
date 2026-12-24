package ai.editando.app.ui

import ai.editando.app.Conta
import ai.editando.app.Preferencias
import ai.editando.app.tr

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/** Idade mínima para usar o app (a mesma da política de privacidade). */
const val IDADE_MINIMA = 13

/**
 * Pergunta a idade uma vez, antes de criar a conta (e uma vez para quem já tinha conta).
 * A idade digitada não é guardada nem enviada: no aparelho fica só "pode usar" ou "não pode".
 * De 13 a 17 anos, pede que o responsável leia e concorde.
 */
@Composable
fun TelaIdade(conta: Conta, prefs: Preferencias, aoLiberar: () -> Unit, aoExcluida: () -> Unit) {
    ComPaleta(PaletaEscura) { ConteudoIdade(conta, prefs, aoLiberar, aoExcluida) }
}

@Composable
private fun ConteudoIdade(conta: Conta, prefs: Preferencias, aoLiberar: () -> Unit, aoExcluida: () -> Unit) {
    val p = LocalPaleta.current
    val contexto = LocalContext.current
    val foco = LocalFocusManager.current
    val escopo = rememberCoroutineScope()
    var idade by rememberSaveable { mutableStateOf("") }
    var responsavel by rememberSaveable { mutableStateOf(false) }
    var temConta by remember { mutableStateOf(conta.logado) }
    var excluindo by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }
    val bloqueado = prefs.ligado("idade_bloqueada", false)

    fun continuar() {
        val n = idade.toIntOrNull()
        foco.clearFocus()
        erro = null
        when {
            n == null || n !in 1..120 -> erro = tr("Digite a sua idade em números.")
            n < IDADE_MINIMA -> { idade = ""; prefs.mudar("idade_bloqueada", true) }
            n < 18 -> responsavel = true
            else -> { prefs.mudar("idade_ok", true); aoLiberar() }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(p.fundo)
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 28.dp),
        ) {
            Logo(34.dp)
            Spacer(Modifier.height(36.dp))
            when {
                bloqueado -> {
                    Titulo(tr("Ainda não dá para usar o Editando.ai"))
                    Texto(tr("O app é para quem tem {0} anos ou mais. Se você digitou a idade errada, fale com o suporte.", IDADE_MINIMA))
                    Spacer(Modifier.height(24.dp))
                    BotaoContorno(tr("Falar com o suporte"), Icons.Outlined.Email, !excluindo) { abrirLink(contexto, WHATSAPP_SUPORTE) }
                    if (temConta) {
                        Spacer(Modifier.height(12.dp))
                        BotaoPrincipalLogin(tr("Excluir minha conta"), habilitado = !excluindo, carregando = excluindo) {
                            excluindo = true
                            erro = null
                            escopo.launch {
                                when (val r = conta.excluir()) {
                                    Conta.Resultado.Ok -> { temConta = false; aoExcluida() }
                                    is Conta.Resultado.Erro -> erro = r.mensagem
                                }
                                excluindo = false
                            }
                        }
                    }
                }
                responsavel -> {
                    Titulo(tr("Chame o seu responsável"))
                    Texto(tr("Como você tem menos de 18 anos, peça para sua mãe, seu pai ou outro responsável ler os Termos e a Política de privacidade com você."))
                    Spacer(Modifier.height(22.dp))
                    BotaoContorno(tr("Termos de uso"), Icons.Outlined.Info, true) { abrirLink(contexto, LINK_TERMOS) }
                    Spacer(Modifier.height(10.dp))
                    BotaoContorno(tr("Política de privacidade"), Icons.Outlined.Lock, true) { abrirLink(contexto, LINK_PRIVACIDADE) }
                    Spacer(Modifier.height(22.dp))
                    BotaoPrincipalLogin(tr("Meu responsável leu e concorda"), habilitado = true, carregando = false) {
                        prefs.mudar("idade_ok", true)
                        aoLiberar()
                    }
                }
                else -> {
                    Titulo(tr("Quantos anos você tem?"))
                    Texto(tr("Perguntamos uma vez só. A sua idade não é guardada nem enviada."))
                    Spacer(Modifier.height(24.dp))
                    CampoLogin(
                        rotulo = tr("Sua idade"),
                        valor = idade,
                        dica = "",
                        aoMudar = { v -> idade = v.filter { it.isDigit() }.take(3); erro = null },
                        teclado = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                        acoes = KeyboardActions(onDone = { continuar() }),
                    )
                    Spacer(Modifier.height(18.dp))
                    BotaoPrincipalLogin(tr("Continuar"), habilitado = idade.isNotEmpty(), carregando = false) { continuar() }
                }
            }
            erro?.let {
                Spacer(Modifier.height(14.dp))
                Text(it, color = p.erroTexto, fontSize = 14.sp, lineHeight = 20.sp)
            }
        }
    }
}

@Composable
private fun Titulo(texto: String) {
    Text(
        texto,
        color = LocalPaleta.current.texto,
        fontSize = 32.sp,
        lineHeight = 37.sp,
        fontFamily = FonteTitulo,
        fontWeight = FontWeight.ExtraBold,
    )
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun Texto(texto: String) {
    Text(texto, color = LocalPaleta.current.textoSuave, fontSize = 16.sp, lineHeight = 23.sp)
}
