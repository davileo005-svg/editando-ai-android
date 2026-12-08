package ai.editando.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import ai.editando.app.ui.TelaInicio
import ai.editando.app.ui.TelaLogin
import ai.editando.app.ui.TemaEditando

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val licenca = Licenca(applicationContext)

        setContent {
            TemaEditando {
                // Abre direto se já entrou neste aparelho e a licença foi confirmada há pouco.
                var logado by remember {
                    mutableStateOf(licenca.temSessao && licenca.dentroDoPrazoOffline)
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

                if (logado) {
                    TelaInicio(email = licenca.emailSalvo, aoSair = {
                        licenca.sair()
                        logado = false
                    })
                } else {
                    TelaLogin(licenca = licenca, aoEntrar = { logado = true })
                }
            }
        }
    }
}
