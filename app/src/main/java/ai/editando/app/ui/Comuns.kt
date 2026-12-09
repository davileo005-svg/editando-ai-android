package ai.editando.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.editando.app.R

const val WHATSAPP_SUPORTE = "https://wa.me/5561993985303"
const val EMAIL_SUPORTE = "mailto:editando.ai.00@gmail.com"

/** A logo do app (a mesma do ícone do PC). */
@Composable
fun Logo(tamanho: Dp = 64.dp) {
    Image(
        painter = painterResource(R.drawable.logo_app),
        contentDescription = "Editando.ai",
        modifier = Modifier
            .size(tamanho)
            .clip(RoundedCornerShape(tamanho * 0.22f)),
    )
}

@Composable
fun Cartao(
    modifier: Modifier = Modifier,
    aoClicar: (() -> Unit)? = null,
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    val p = LocalPaleta.current
    var m = modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .background(p.superficie)
        .border(1.dp, p.borda, RoundedCornerShape(16.dp))
    if (aoClicar != null) m = m.clickable { aoClicar() }
    Column(m.padding(16.dp), content = conteudo)
}

@Composable
fun TituloSecao(texto: String) {
    val p = LocalPaleta.current
    Text(
        texto.uppercase(),
        color = p.textoSuave,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.8.sp,
        modifier = Modifier.padding(start = 4.dp, top = 22.dp, bottom = 8.dp),
    )
}

/** Escolha entre poucas opções (ex.: Automático / Claro / Escuro). */
@Composable
fun Segmentos(
    opcoes: List<Pair<String, String>>,
    selecionada: String,
    aoEscolher: (String) -> Unit,
    corFundo: Color,
    corSelecionada: Color,
    corTexto: Color,
    corTextoSelecionado: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(corFundo)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        opcoes.forEach { (valor, rotulo) ->
            val ativo = valor == selecionada
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (ativo) corSelecionada else Color.Transparent)
                    .clickable { aoEscolher(valor) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    rotulo,
                    color = if (ativo) corTextoSelecionado else corTexto,
                    fontSize = 14.sp,
                    fontWeight = if (ativo) FontWeight.SemiBold else FontWeight.Medium,
                )
            }
        }
    }
}

fun abrirLink(contexto: Context, url: String) {
    try {
        contexto.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: Exception) {
    }
}
