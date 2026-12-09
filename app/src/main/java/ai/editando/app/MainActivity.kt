package ai.editando.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import ai.editando.app.ui.TemaEditando

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        Erros.instalar(applicationContext)
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val licenca = Licenca(applicationContext)
        val prefs = Preferencias(applicationContext)
        val primeiraAbertura = savedInstanceState == null

        setContent {
            TemaEditando(prefs.tema) {
                var abertura by remember { mutableStateOf(primeiraAbertura) }
                // Abre direto se já entrou neste aparelho e a licença foi confirmada há pouco.
                var logado by remember {
                    mutableStateOf(licenca.temSessao && licenca.dentroDoPrazoOffline)
                }

                // Ícones da barra de status: claros na abertura, no login (fundo roxo) e no tema escuro.
                val escuro = LocalPaleta.current.escuro
                val view = LocalView.current
                SideEffect {
                    val controle = WindowCompat.getInsetsController(window, view)
                    val iconesEscuros = logado && !escuro && !abertura
                    controle.isAppearanceLightStatusBars = iconesEscuros
                    controle.isAppearanceLightNavigationBars = iconesEscuros
                }

                // Ao abrir, confere de novo no servidor (assinatura cancelada sai do app).
                LaunchedEffect(Unit) {
                    if (logado) {
                        val r = licenca.reverificar()
                        if (r is Licenca.Resultado.Invalida || r is Licenca.Resultado.CodigoNecessario) {
                            logado = false
                        }
                    }
                }

                when {
                    abertura -> Abertura { abertura = false }
                    logado -> AppPrincipal(licenca, prefs, aoSair = {
                        licenca.sair()
                        logado = false
                    })
                    else -> TelaLogin(licenca, prefs, aoEntrar = { logado = true })
                }
                // Se o app fechou sozinho da última vez, oferece mandar o relatório ao suporte.
                if (!abertura) AvisoErroAnterior()
            }
        }
    }
}
