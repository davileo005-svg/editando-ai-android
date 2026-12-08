package ai.editando.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Provisória: só para confirmar que o login funcionou. A edição entra na próxima etapa. */
@Composable
fun TelaInicio(email: String, aoSair: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Cores.Fundo)
            .statusBarsPadding()
            .padding(24.dp),
    ) {
        Marca()
        Spacer(Modifier.height(36.dp))
        Text("Você entrou", color = Cores.Texto, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(email, color = Cores.TextoSuave, fontSize = 15.sp)
        Spacer(Modifier.height(12.dp))
        Text(
            "A tela de edição chega na próxima versão.",
            color = Cores.TextoSuave,
            fontSize = 15.sp,
        )
        Spacer(Modifier.height(28.dp))
        OutlinedButton(onClick = aoSair) { Text("Sair", color = Cores.RoxoEscuro) }
    }
}
