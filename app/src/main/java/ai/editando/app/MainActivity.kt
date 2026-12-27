package ai.editando.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import ai.editando.app.ui.Abertura
import ai.editando.app.ui.AvisoAtualizacao
import ai.editando.app.ui.AvisoErroAnterior
import ai.editando.app.ui.AppPrincipal
import ai.editando.app.ui.LocalPaleta
import ai.editando.app.ui.TelaIdade
import ai.editando.app.ui.TelaLogin
import ai.editando.app.ui.TelaBoasVindas
import ai.editando.app.ui.PretoMarca
import ai.editando.app.ui.Fontes
import ai.editando.app.ui.TemaEditando

class MainActivity : ComponentActivity() {
    // Se a pessoa cancelar a atualização, o aviso volta na próxima vez que abrir o app.
    private val telaDaLoja = registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { }
    private val atualizacao by lazy { AtualizacaoPlay(this, telaDaLoja) }

    override fun onResume() {
        super.onResume()
        atualizacao.conferir()
    }

    override fun onStart() {
        super.onStart()
        AppNaTela.visivel.value = true
    }

    override fun onStop() {
        AppNaTela.visivel.value = false
        super.onStop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        Erros.instalar(applicationContext)
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val conta = Conta(applicationContext)
        val prefs = Preferencias(applicationContext)
        val primeiraAbertura = savedInstanceState == null
        Fontes.carregar(applicationContext)
        Idioma.iniciar(applicationContext, prefs.texto("idioma_app", "auto"))

        setContent {
            TemaEditando(prefs.tema) {
                var abertura by remember { mutableStateOf(primeiraAbertura) }
                // Abre direto se já entrou na conta neste aparelho.
                var logado by remember { mutableStateOf(conta.logado) }

                // Até a versão 131 as perguntas podiam ser puladas sem querer. Quem ficou sem
                // responder alguma delas vê as perguntas mais uma vez (só uma).
                var boasVindasOk by remember {
                    val respondeu = prefs.texto("perfil_nicho", "").isNotBlank() && prefs.texto("perfil_desafio", "").isNotBlank()
                    mutableStateOf(prefs.ligado("boas_vindas_ok", false) && (respondeu || prefs.ligado("perguntas_revistas", false)))
                }

                // Pergunta de idade: uma vez só, também para quem já tinha conta.
                var idadeOk by remember { mutableStateOf(prefs.ligado("idade_ok", false)) }

                // Qual tela mostrar agora
                val tela = when {
                    abertura -> "abertura"
                    !boasVindasOk -> "boas_vindas"
                    !idadeOk -> "idade"
                    !logado -> "login"
                    else -> "app"
                }

                // Ícones da barra de status: claros nas telas da marca (sempre escuras) e no tema escuro.
                val escuro = LocalPaleta.current.escuro
                val view = LocalView.current
                SideEffect {
                    val controle = WindowCompat.getInsetsController(window, view)
                    val iconesEscuros = tela == "app" && !escuro
                    controle.isAppearanceLightStatusBars = iconesEscuros
                    controle.isAppearanceLightNavigationBars = iconesEscuros
                }

                // Fontes do visual novo: baixa uma vez só (se ainda não tiver) e as telas trocam sozinhas.
                LaunchedEffect(Unit) { Fontes.baixar(applicationContext) }

                // Ao abrir, renova a sessão (conta excluída ou bloqueada sai do app).
                LaunchedEffect(Unit) {
                    if (logado && !conta.conferir()) logado = false
                }
                // Depois de entrar, guarda na conta o nome das perguntas do começo.
                LaunchedEffect(logado) {
                    if (logado) conta.salvarNome(prefs.texto("perfil_nome", ""))
                }

                Box(Modifier.fillMaxSize().background(PretoMarca)) {
                    AnimatedContent(
                        targetState = tela,
                        transitionSpec = {
                            (fadeIn(tween(420)) + scaleIn(tween(420), initialScale = 0.97f))
                                .togetherWith(fadeOut(tween(260)))
                        },
                        label = "tela",
                    ) { t ->
                        when (t) {
                            "abertura" -> Abertura(curta = prefs.ligado("abertura_vista", false)) {
                                prefs.mudar("abertura_vista", true)
                                abertura = false
                            }
                            "idade" -> TelaIdade(conta, prefs, aoLiberar = { idadeOk = true }, aoExcluida = { logado = false })
                            "login" -> TelaLogin(conta, prefs, aoEntrar = { logado = true })
                            "boas_vindas" -> TelaBoasVindas(prefs, conta.email) {
                                prefs.mudar("boas_vindas_ok", true)
                                prefs.mudar("perguntas_revistas", true)
                                boasVindasOk = true
                            }
                            else -> AppPrincipal(conta, prefs, aoSair = {
                                conta.sair()
                                logado = false
                            }, aoExcluida = { logado = false })
                        }
                    }
                }
                // Se o app fechou sozinho da última vez, oferece mandar o relatório ao suporte.
                if (!abertura) AvisoErroAnterior()
                // Versão nova na Play Store: avisa e atualiza aqui dentro mesmo.
                if (!abertura) AvisoAtualizacao(atualizacao)
            }
        }
    }
}
