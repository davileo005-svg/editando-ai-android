package ai.editando.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/** Quando aparece, quanto tempo fica, fonte, posição e fundo de um título. */
@Composable
fun AjustesTitulo(cfg: ConfigTitulo, chamada: Boolean) {
    if (chamada) {
        LinhaSegundos("Aparece antes do fim", cfg.inicio, 1f..15f) { cfg.inicio = it; if (cfg.duracao > it) cfg.duracao = it }
        LinhaSegundos("Fica na tela por", cfg.duracao, 0.5f..maxOf(0.5f, cfg.inicio)) { cfg.duracao = it }
        Explicacao("A chamada aparece ${seg(cfg.inicio)} antes do vídeo acabar e some depois de ${seg(cfg.duracao)}.")
    } else {
        LinhaSegundos("Aparece no segundo", cfg.inicio, 0f..15f) { cfg.inicio = it }
        LinhaSegundos("Fica na tela por", cfg.duracao, 0.5f..15f) { cfg.duracao = it }
        Explicacao("O título aparece em ${seg(cfg.inicio)} e some em ${seg(cfg.inicio + cfg.duracao)}.")
    }

    RotuloPainel("Fonte")
    Pilulas(
        FontesLegenda.OPCOES.map { it.id to (if (it.id == "padrao") "Padrão" else it.nome) },
        cfg.fonte,
        explicacoes = FontesLegenda.OPCOES.associate {
            it.id to (if (it.id == "padrao") "A fonte grossa padrão dos títulos." else it.explicacao)
        },
    ) { cfg.fonte = it }

    RotuloPainel("Posição")
    Pilulas(
        listOf("topo" to "Em cima", "meio" to "No meio", "baixo" to "Embaixo"),
        cfg.posicao,
        explicacoes = mapOf(
            "topo" to "Na parte de cima do vídeo, longe da legenda. O mais usado.",
            "meio" to "No meio da tela: chama muita atenção, mas cobre o rosto.",
            "baixo" to "Embaixo. Se a legenda também estiver embaixo, os dois podem se encostar.",
        ),
    ) { cfg.posicao = it }

    RotuloPainel("Fundo")
    Pilulas(
        listOf("caixa" to "Caixa", "faixa" to "Faixa inteira", "nenhum" to "Sem fundo"),
        cfg.fundo,
        explicacoes = mapOf(
            "caixa" to "Uma caixa com cantos arredondados do tamanho do texto.",
            "faixa" to "Uma faixa de um lado ao outro do vídeo, estilo telejornal.",
            "nenhum" to "Só o texto, com um contorno para dar para ler em cima do vídeo.",
        ),
    ) { cfg.fundo = it }
    if (cfg.fundo != "nenhum") {
        RotuloPainel("Cor do fundo")
        BolinhasCor(CoresTitulo.FUNDO, cfg.corFundo) { cfg.corFundo = it }
        LinhaSlider("Força do fundo", cfg.opacidade, { cfg.opacidade = it }, 15f..100f)
    }

    RotuloPainel("Cor do texto")
    BolinhasCor(CoresTitulo.TEXTO, cfg.corTexto) { cfg.corTexto = it }
    if (cfg.corTexto == "auto") Explicacao("Automática: branco ou preto, o que der para ler melhor em cima do fundo.")
}

private fun seg(v: Float): String {
    val r = (v * 10).roundToInt() / 10f
    return (if (r % 1f == 0f) r.toInt().toString() else r.toString().replace('.', ',')) + " s"
}

@Composable
internal fun LinhaSegundos(titulo: String, valor: Float, faixa: ClosedFloatingPointRange<Float>, aoMudar: (Float) -> Unit) {
    val p = LocalPaleta.current
    val passos = ((faixa.endInclusive - faixa.start) / 0.5f).roundToInt() - 1
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(titulo, color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Text(seg(valor), color = p.textoSuave, fontSize = 14.sp)
        }
        Slider(
            value = valor.coerceIn(faixa.start, faixa.endInclusive),
            onValueChange = { aoMudar((it * 2).roundToInt() / 2f) },
            valueRange = faixa,
            steps = passos.coerceAtLeast(0),
            colors = SliderDefaults.colors(thumbColor = p.roxo, activeTrackColor = p.roxo, inactiveTrackColor = p.borda),
        )
    }
}

/** Fileira de bolinhas de cor. A cor 0 é "automático" (bolinha meio branca, meio preta). */
@Composable
private fun BolinhasCor(cores: List<Pair<String, Int>>, escolhida: String, aoEscolher: (String) -> Unit) {
    val p = LocalPaleta.current
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        for ((id, cor) in cores) {
            val sel = id == escolhida
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val base = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .border(if (sel) 3.dp else 1.dp, if (sel) p.roxo else p.borda, CircleShape)
                    .clickable { aoEscolher(id) }
                if (cor == 0) {
                    Row(base) {
                        androidx.compose.foundation.layout.Box(Modifier.weight(1f).fillMaxHeight().background(Color.White))
                        androidx.compose.foundation.layout.Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xFF111111)))
                    }
                } else {
                    androidx.compose.foundation.layout.Box(base.background(Color(cor)))
                }
                if (cor == 0) Text("Auto", color = p.textoSuave, fontSize = 11.sp)
            }
        }
    }
}
