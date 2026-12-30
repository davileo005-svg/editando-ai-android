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

/** Ideias de frase, quando aparece, letra, visual e lugar de um título: cada assunto na sua gaveta. */
@Composable
fun AjustesTitulo(cfg: ConfigTitulo, chamada: Boolean, modelo: String = "texto", ideias: @Composable () -> Unit) {
    val g = lembrarGavetas()
    Gaveta(g, tr("Ideias de frase")) { ideias() }
    // nas chamadas animadas o desenho já vem pronto: sobra a cor, o tamanho e o lugar
    if (modelo != "texto") Gaveta(g, tr("Cor e tamanho")) {
        if (modelo != "elegante") {
            RotuloPainel(tr("Cor"))
            BolinhasCor(CoresTitulo.FUNDO, cfg.corFundo) { cfg.corFundo = it }
        }
        LinhaSlider(tr("Tamanho"), cfg.tamanho, { cfg.tamanho = it }, 60f..200f)
    }
    if (modelo == "texto") Gaveta(g, tr("Visual"), nomeDe(CoresTitulo.FUNDOS, cfg.fundo)) {
        CartoesDe(CoresTitulo.FUNDOS, cfg.fundo, 118.dp, 68.dp, { cfg.fundo = it }) { o ->
            Amostra("tit|${o.id}|${cfg.corFundo}|${cfg.corTexto}|${cfg.opacidade.toInt() / 10}|${cfg.fonte}|${FontesLegenda.pronta(cfg.fonte)}") { Amostras.titulo(o.id, cfg) }
        }
        if (cfg.fundo != "nenhum") {
            RotuloPainel(if (cfg.fundo in CoresTitulo.COM_CAIXA) tr("Cor do fundo") else tr("Cor do detalhe"))
            BolinhasCor(CoresTitulo.FUNDO, cfg.corFundo) { cfg.corFundo = it }
            if (cfg.fundo in CoresTitulo.COM_CAIXA) LinhaSlider(tr("Força do fundo"), cfg.opacidade, { cfg.opacidade = it }, 15f..100f)
        }
        RotuloPainel(tr("Cor do texto"))
        BolinhasCor(CoresTitulo.TEXTO, cfg.corTexto) { cfg.corTexto = it }
        if (cfg.corTexto == "auto") Explicacao(tr("Automática: branco ou preto, o que der para ler melhor em cima do fundo."))
    }
    if (modelo == "texto" || modelo == "faixa" || modelo == "tela") Gaveta(g, tr("Letra"), FontesLegenda.OPCOES.firstOrNull { it.id == cfg.fonte }?.let { if (it.id == "padrao") tr("Padrão") else it.nome } ?: "") {
        Pilulas(
            FontesLegenda.OPCOES.map { it.id to (if (it.id == "padrao") tr("Padrão") else it.nome) },
            cfg.fonte,
            explicacoes = FontesLegenda.OPCOES.associate {
                it.id to (if (it.id == "padrao") tr("A fonte grossa padrão dos títulos.") else it.explicacao)
            },
        ) { cfg.fonte = it }
        LinhaSlider(tr("Tamanho"), cfg.tamanho, { cfg.tamanho = it }, 60f..200f)
        LinhaSwitch(tr("Letras maiúsculas"), null, cfg.maiusculas) { cfg.maiusculas = it }
    }
    if (modelo != "tela") Gaveta(g, if (modelo == "texto") tr("Lugar e entrada") else tr("Lugar"), nomeDe(CoresTitulo.POSICOES, cfg.posicao)) {
        RotuloPainel(tr("Posição"))
        PilulasDe(CoresTitulo.POSICOES, cfg.posicao) { cfg.posicao = it }
        if (modelo == "texto") {
            RotuloPainel(tr("Como aparece"))
            PilulasDe(CoresTitulo.ANIMACOES, cfg.animacao) { cfg.animacao = it }
        }
    }
    Gaveta(g, tr("Tempo na tela"), seg(cfg.duracao)) {
        if (chamada) {
            LinhaSegundos(tr("Aparece antes do fim"), cfg.inicio, (if (modelo == "texto") 1f else 3f)..15f) { cfg.inicio = it; if (cfg.duracao > it) cfg.duracao = it }
            LinhaSegundos(tr("Fica na tela por"), cfg.duracao, (if (modelo == "texto") 0.5f else 2.5f)..maxOf(if (modelo == "texto") 0.5f else 2.5f, cfg.inicio)) { cfg.duracao = it }
            Explicacao(tr("A chamada aparece {0} antes do vídeo acabar e some depois de {1}.", seg(cfg.inicio), seg(cfg.duracao)))
        } else {
            LinhaSegundos(tr("Aparece no segundo"), cfg.inicio, 0f..15f) { cfg.inicio = it }
            LinhaSegundos(tr("Fica na tela por"), cfg.duracao, 0.5f..15f) { cfg.duracao = it }
            Explicacao(tr("O título aparece em {0} e some em {1}.", seg(cfg.inicio), seg(cfg.inicio + cfg.duracao)))
        }
    }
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
        BarraAjuste(valor.coerceIn(faixa.start, faixa.endInclusive), { aoMudar((it * 2).roundToInt() / 2f) }, faixa, passos = passos.coerceAtLeast(0))
    }
}
