package ai.editando.app.ui

import ai.editando.app.tr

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
        LinhaSegundos(tr("Aparece antes do fim"), cfg.inicio, 1f..15f) { cfg.inicio = it; if (cfg.duracao > it) cfg.duracao = it }
        LinhaSegundos(tr("Fica na tela por"), cfg.duracao, 0.5f..maxOf(0.5f, cfg.inicio)) { cfg.duracao = it }
        Explicacao(tr("A chamada aparece {0} antes do vídeo acabar e some depois de {1}.", seg(cfg.inicio), seg(cfg.duracao)))
    } else {
        LinhaSegundos(tr("Aparece no segundo"), cfg.inicio, 0f..15f) { cfg.inicio = it }
        LinhaSegundos(tr("Fica na tela por"), cfg.duracao, 0.5f..15f) { cfg.duracao = it }
        Explicacao(tr("O título aparece em {0} e some em {1}.", seg(cfg.inicio), seg(cfg.inicio + cfg.duracao)))
    }

    RotuloPainel(tr("Fonte"))
    Pilulas(
        FontesLegenda.OPCOES.map { it.id to (if (it.id == "padrao") tr("Padrão") else it.nome) },
        cfg.fonte,
        explicacoes = FontesLegenda.OPCOES.associate {
            it.id to (if (it.id == "padrao") tr("A fonte grossa padrão dos títulos.") else it.explicacao)
        },
    ) { cfg.fonte = it }

    RotuloPainel(tr("Posição"))
    Pilulas(
        listOf("topo" to tr("Em cima"), "meio" to tr("No meio"), "baixo" to tr("Embaixo")),
        cfg.posicao,
        explicacoes = mapOf(
            "topo" to tr("Na parte de cima do vídeo, longe da legenda. O mais usado."),
            "meio" to tr("No meio da tela: chama muita atenção, mas cobre o rosto."),
            "baixo" to tr("Embaixo. Se a legenda também estiver embaixo, os dois podem se encostar."),
        ),
    ) { cfg.posicao = it }

    RotuloPainel(tr("Fundo"))
    Pilulas(
        listOf("caixa" to tr("Caixa"), "faixa" to tr("Faixa inteira"), "nenhum" to tr("Sem fundo")),
        cfg.fundo,
        explicacoes = mapOf(
            "caixa" to tr("Uma caixa com cantos arredondados do tamanho do texto."),
            "faixa" to tr("Uma faixa de um lado ao outro do vídeo, estilo telejornal."),
            "nenhum" to tr("Só o texto, com um contorno para dar para ler em cima do vídeo."),
        ),
    ) { cfg.fundo = it }
    if (cfg.fundo != "nenhum") {
        RotuloPainel(tr("Cor do fundo"))
        BolinhasCor(CoresTitulo.FUNDO, cfg.corFundo) { cfg.corFundo = it }
        LinhaSlider(tr("Força do fundo"), cfg.opacidade, { cfg.opacidade = it }, 15f..100f)
    }

    RotuloPainel(tr("Cor do texto"))
    BolinhasCor(CoresTitulo.TEXTO, cfg.corTexto) { cfg.corTexto = it }
    if (cfg.corTexto == "auto") Explicacao(tr("Automática: branco ou preto, o que der para ler melhor em cima do fundo."))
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
                if (cor == 0) Text(tr("Auto"), color = p.textoSuave, fontSize = 11.sp)
            }
        }
    }
}
