package ai.editando.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.Icons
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
        painter = painterResource(R.drawable.logo_nova),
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
        .clip(RoundedCornerShape(20.dp))
        .background(p.superficie)
    // no claro uma borda fina separa o cartão do fundo; no escuro a cor já separa
    if (!p.escuro) m = m.border(1.dp, p.borda, RoundedCornerShape(20.dp))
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
            .clip(RoundedCornerShape(14.dp))
            .background(corFundo)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        opcoes.forEach { (valor, rotulo) ->
            val ativo = valor == selecionada
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(11.dp))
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

// ------------------------------------------------------------ linhas de ajuste

@Composable
fun LinhaSwitch(
    titulo: String,
    descricao: String?,
    ligado: Boolean,
    aoMudar: (Boolean) -> Unit,
) {
    val p = LocalPaleta.current
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { aoMudar(!ligado) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(titulo, color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            if (descricao != null) {
                Text(descricao, color = p.textoSuave, fontSize = 13.sp, lineHeight = 18.sp)
            }
        }
        androidx.compose.material3.Switch(
            checked = ligado,
            onCheckedChange = aoMudar,
            colors = androidx.compose.material3.SwitchDefaults.colors(
                checkedTrackColor = p.roxo,
                checkedThumbColor = Color.White,
                uncheckedTrackColor = p.borda,
                uncheckedThumbColor = p.bordaCampo,
                uncheckedBorderColor = p.bordaCampo,
            ),
        )
    }
}

/** Título + escolha entre poucas opções (ex.: 720p / 1080p). */
@Composable
fun LinhaSegmentos(
    titulo: String,
    descricao: String? = null,
    opcoes: List<Pair<String, String>>,
    selecionada: String,
    explicacoes: Map<String, String> = emptyMap(),
    aoEscolher: (String) -> Unit,
) {
    val p = LocalPaleta.current
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(titulo, color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        if (descricao != null) {
            Text(descricao, color = p.textoSuave, fontSize = 13.sp, lineHeight = 18.sp)
        }
        androidx.compose.foundation.layout.Spacer(Modifier.padding(top = 8.dp))
        Segmentos(
            opcoes = opcoes,
            selecionada = selecionada,
            aoEscolher = aoEscolher,
            corFundo = p.fundo,
            corSelecionada = p.roxo,
            corTexto = p.textoSuave,
            corTextoSelecionado = Color.White,
            modifier = Modifier.fillMaxWidth(),
        )
        Explicacao(explicacoes[selecionada])
    }
}

/** Caixinha que explica a opção escolhida (aparece logo embaixo das opções). */
@Composable
fun Explicacao(texto: String?) {
    if (texto.isNullOrBlank()) return
    val p = LocalPaleta.current
    androidx.compose.animation.AnimatedContent(
        targetState = texto,
        label = "explicacao",
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
    ) { t ->
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(p.roxoClaro)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            androidx.compose.material3.Icon(
                Icons.Outlined.Info,
                contentDescription = null,
                tint = p.roxoTexto,
                modifier = Modifier.padding(end = 8.dp, top = 1.dp).size(18.dp),
            )
            Text(t, color = p.texto, fontSize = 13.sp, lineHeight = 18.sp)
        }
    }
}

@Composable
fun LinhaSlider(
    titulo: String,
    valor: Float,
    aoMudar: (Float) -> Unit,
    faixa: ClosedFloatingPointRange<Float> = 0f..100f,
    sufixo: String = "%",
) {
    val p = LocalPaleta.current
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(titulo, color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Text("${valor.toInt()}$sufixo", color = p.textoSuave, fontSize = 14.sp)
        }
        androidx.compose.material3.Slider(
            value = valor,
            onValueChange = aoMudar,
            valueRange = faixa,
            colors = androidx.compose.material3.SliderDefaults.colors(
                thumbColor = p.roxo,
                activeTrackColor = p.roxo,
                inactiveTrackColor = p.borda,
            ),
        )
    }
}

/** Fileira de "pílulas" para escolher uma opção (filtros, tamanhos...). */
@Composable
fun Pilulas(
    opcoes: List<Pair<String, String>>,
    selecionada: String,
    explicacoes: Map<String, String> = emptyMap(),
    aoEscolher: (String) -> Unit,
) {
    PilulasSo(opcoes, selecionada, aoEscolher)
    Explicacao(explicacoes[selecionada])
}

@Composable
private fun PilulasSo(
    opcoes: List<Pair<String, String>>,
    selecionada: String,
    aoEscolher: (String) -> Unit,
) {
    val p = LocalPaleta.current
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        opcoes.forEach { (valor, rotulo) ->
            val ativo = valor == selecionada
            Text(
                rotulo,
                color = if (ativo) Color.White else p.texto,
                fontSize = 14.sp,
                fontWeight = if (ativo) FontWeight.SemiBold else FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (ativo) p.roxo else p.fundo)
                    .border(1.dp, if (ativo) p.roxo else p.borda, RoundedCornerShape(50))
                    .clickable { aoEscolher(valor) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }
}
