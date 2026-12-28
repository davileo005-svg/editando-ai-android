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
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
const val LINK_PRIVACIDADE = "https://davileo005-svg.github.io/editando-ai/privacidade.html"
const val LINK_TERMOS = "https://davileo005-svg.github.io/editando-ai/termos.html"
/** Idade mínima para usar o app (a mesma da política de privacidade). */
const val IDADE_MINIMA = 13

/** A logo do app (a mesma do ícone na tela do celular). */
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
    // no escuro uma borda fina separa o cartão do fundo; no claro a cor já separa
    if (p.escuro) m = m.border(1.dp, p.borda, RoundedCornerShape(20.dp))
    if (aoClicar != null) m = m.clickable { aoClicar() }
    Column(m.padding(16.dp), content = conteudo)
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
                checkedThumbColor = p.sobreRoxo,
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
            corTextoSelecionado = p.sobreRoxo,
            modifier = Modifier.fillMaxWidth(),
        )
        Explicacao(explicacoes[selecionada])
    }
}

/** Uma frase curta que explica a opção escolhida (aparece logo embaixo das opções). */
@Composable
fun Explicacao(texto: String?) {
    if (texto.isNullOrBlank()) return
    val p = LocalPaleta.current
    androidx.compose.animation.AnimatedContent(
        targetState = texto,
        label = "explicacao",
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp),
    ) { t -> Text(t, color = p.textoSuave, fontSize = 13.sp, lineHeight = 18.sp) }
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
        BarraAjuste(valor, aoMudar, faixa)
    }
}

/** O controle de arrastar do app: linha fina e bolinha, igual à linha do tempo da prévia. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarraAjuste(
    valor: Float,
    aoMudar: (Float) -> Unit,
    faixa: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    passos: Int = 0,
    aoSoltar: (() -> Unit)? = null,
) {
    Slider(
        value = valor, onValueChange = aoMudar, modifier = modifier, valueRange = faixa, steps = passos, onValueChangeFinished = aoSoltar,
        thumb = { Bolinha() },
        track = { Trilho(0f, parte(it.value, it.valueRange)) },
    )
}

/** O mesmo controle com duas bolinhas, para escolher um pedaço. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarraFaixa(
    valor: ClosedFloatingPointRange<Float>,
    aoMudar: (ClosedFloatingPointRange<Float>) -> Unit,
    faixa: ClosedFloatingPointRange<Float>,
    aoSoltar: () -> Unit,
) {
    RangeSlider(
        value = valor, onValueChange = aoMudar, valueRange = faixa, onValueChangeFinished = aoSoltar,
        startThumb = { Bolinha() },
        endThumb = { Bolinha() },
        track = { Trilho(parte(it.activeRangeStart, it.valueRange), parte(it.activeRangeEnd, it.valueRange)) },
    )
}

private fun parte(v: Float, faixa: ClosedFloatingPointRange<Float>): Float =
    ((v - faixa.start) / (faixa.endInclusive - faixa.start).coerceAtLeast(0.0001f)).coerceIn(0f, 1f)

@Composable
private fun Bolinha() {
    val p = LocalPaleta.current
    Box(Modifier.size(16.dp).clip(CircleShape).background(if (p.escuro) Color.White else p.roxo))
}

/** A linha: apagada inteira, lilás entre [de] e [ate] (de 0 a 1). */
@Composable
private fun Trilho(de: Float, ate: Float) {
    val p = LocalPaleta.current
    Canvas(Modifier.fillMaxWidth().height(4.dp)) {
        val canto = CornerRadius(size.height)
        drawRoundRect(p.borda, cornerRadius = canto)
        drawRoundRect(p.roxo, Offset(size.width * de, 0f), Size(size.width * (ate - de), size.height), canto)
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
                color = if (ativo) p.sobreRoxo else p.texto,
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
