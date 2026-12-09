package ai.editando.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun TelaHistorico(aoNovoVideo: () -> Unit) {
    val p = LocalPaleta.current
    Column(Modifier.fillMaxSize()) {
        Cabecalho("Histórico", "Os vídeos que você editar aparecem aqui.")

        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
        ) {
            Icon(
                Icons.Outlined.VideoLibrary,
                contentDescription = null,
                tint = p.roxoTexto,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(p.roxoClaro)
                    .padding(20.dp)
                    .size(36.dp),
            )
            Spacer(Modifier.height(16.dp))
            Text("Nenhum vídeo ainda", color = p.texto, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text(
                "Quando você editar um vídeo, ele fica guardado aqui para assistir, compartilhar ou apagar.",
                color = p.textoSuave,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp,
            )
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = aoNovoVideo,
                colors = ButtonDefaults.buttonColors(containerColor = p.roxo, contentColor = Color.White),
            ) { Text("Editar meu primeiro vídeo") }
        }
    }
}
