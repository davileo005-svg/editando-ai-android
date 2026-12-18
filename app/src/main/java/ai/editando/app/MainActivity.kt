package ai.editando.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import ai.editando.app.ui.AvisoErroAnterior
import ai.editando.app.ui.AppPrincipal
import ai.editando.app.ui.LocalPaleta
import ai.editando.app.ui.TelaLogin
import ai.editando.app.ui.TelaBoasVindas
import ai.editando.app.ui.PretoMarca
import ai.editando.app.ui.Fontes
import ai.editando.app.ui.TemaEditando

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        Erros.instalar(applicationContext)
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val licenca = Licenca(applicationContext)
        val prefs = Preferencias(applicationContext)
        val primeiraAbertura = savedInstanceState == null
        Fontes.carregar(applicationContext)

        setContent {
            TemaEditando(prefs.tema) {
                var abertura by remember { mutableStateOf(primeiraAbertura) }
                // Abre direto se já entrou neste aparelho e a licença foi confirmada há pouco.
                var logado by remember {
                    mutableStateOf(licenca.temSessao && licenca.dentroDoPrazoOffline)
                }

                var boasVindasOk by remember { mutableStateOf(prefs.ligado("boas_vindas_ok", false)) }

                // Qual tela mostrar agora
                val tela = when {
                    abertura -> "abertura"
                    !logado -> "login"
                    !boasVindasOk -> "boas_vindas"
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

                // Ao abrir, confere de novo no servidor (compra reembolsada sai do app).
                LaunchedEffect(Unit) {
                    if (logado) {
                        val r = licenca.reverificar()
                        if (r is Licenca.Resultado.Invalida || r is Licenca.Resultado.CodigoNecessario) {
                            logado = false
                        }
                    }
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
                            "login" -> TelaLogin(licenca, prefs, aoEntrar = { logado = true })
                            "boas_vindas" -> TelaBoasVindas(prefs, licenca.emailSalvo) {
                                prefs.mudar("boas_vindas_ok", true)
                                boasVindasOk = true
                            }
                            else -> AppPrincipal(licenca, prefs, aoSair = {
                                licenca.sair()
                                logado = false
                            })
                        }
                    }
                }
                // Se o app fechou sozinho da última vez, oferece mandar o relatório ao suporte.
                if (!abertura) AvisoErroAnterior()
            }
        }
    }
}
