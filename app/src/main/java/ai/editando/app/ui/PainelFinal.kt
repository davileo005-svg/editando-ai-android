package ai.editando.app.ui

import ai.editando.app.tr
import android.graphics.Bitmap
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/** A aba "Final do vídeo": o efeito, a cor, quanto dura e o que acontece com o som. */
@Composable
fun PainelFinal(pr: Projeto, foto: Bitmap?) {
    val p = LocalPaleta.current
    RotuloPainel(tr("Como o vídeo termina"))
    CartoesDe(Fechamentos.TODOS, pr.fechamento, 84.dp, 112.dp, {
        pr.fechamento = it
        pr.fechamentoDoEstilo = false
        if (it != "nenhum") pr.irParaFinal()
    }) { o ->
        Amostra("fec|${o.id}|${if (o.id in Fechamentos.COM_COR) pr.corFechamento else ""}|${foto?.hashCode() ?: 0}") { Amostras.fechamento(o.id, foto, Fechamentos.cor(pr)) }
    }
    if (pr.fechamento == "nenhum") return
    BotaoEdicao(tr("Ver o final"), p.roxo, p.sobreRoxo, null, Modifier.padding(top = 10.dp, bottom = 4.dp).heightIn(min = 52.dp)) { pr.irParaFinal() }
    if (pr.fechamento in Fechamentos.COM_COR) {
        RotuloPainel(tr("Cor"))
        BolinhasCor(CoresTitulo.FUNDO, pr.corFechamento) { pr.corFechamento = it; pr.irParaFinal() }
    }
    LinhaDecimos(tr("Duração do efeito"), pr.duracaoFechamento, 0.3f..3f, { pr.duracaoFechamento = it }) { pr.irParaFinal() }
    LinhaDecimos(tr("Tela parada depois do efeito"), pr.seguraFechamento, 0f..2f, { pr.seguraFechamento = it }) { pr.irParaFinal() }
    if (pr.fechamento in Fechamentos.COM_FORCA) LinhaSlider(tr("Quanto cobre a imagem"), pr.forcaFechamento, { pr.forcaFechamento = it }, 30f..100f)
    LinhaSwitch(tr("Esperar a fala terminar"), tr("O efeito começa depois da última palavra, se você gravou um pouquinho a mais"), pr.esperaFechamento) { pr.esperaFechamento = it }
    LinhaSwitch(tr("O som some junto"), tr("A voz e a música vão abaixando com a imagem"), pr.somSomeFechamento) { pr.somSomeFechamento = it }
    LinhaSwitch(tr("A câmera chega perto"), tr("Um zoom lento enquanto o vídeo fecha"), pr.cameraFechamento) { pr.cameraFechamento = it; pr.irParaFinal() }
    if (Fechamentos.temSom(pr.fechamento)) LinhaSwitch(tr("Som do efeito"), tr("Um som que combina com este final"), pr.efeitoSomFechamento) { pr.efeitoSomFechamento = it; pr.irParaFinal() }
}

/** Ajuste em segundos, de 0,1 em 0,1. [aoSoltar] roda quando a pessoa tira o dedo. */
@Composable
private fun LinhaDecimos(titulo: String, valor: Float, faixa: ClosedFloatingPointRange<Float>, aoMudar: (Float) -> Unit, aoSoltar: () -> Unit) {
    val p = LocalPaleta.current
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(titulo, color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Text("%.1f s".format(ai.editando.app.Idioma.locale(), valor), color = p.textoSuave, fontSize = 14.sp)
        }
        BarraAjuste(valor.coerceIn(faixa.start, faixa.endInclusive), { aoMudar((it * 10).roundToInt() / 10f) }, faixa, aoSoltar = aoSoltar)
    }
}

/** Leva a prévia até um pouco antes do efeito do final. */
internal fun Projeto.irParaFinal() {
    val d = planoAtual?.duracaoSaida ?: return
    EstadoPrevia.irPara = ((Fechamentos.tempo(this, d)?.de ?: (d - 1.0)) - 1.2).coerceAtLeast(0.0)
}
