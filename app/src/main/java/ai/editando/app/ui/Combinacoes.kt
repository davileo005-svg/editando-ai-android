package ai.editando.app.ui

import ai.editando.app.tr
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Uma edição inteira num toque: legenda, cor, câmera, cortes, efeito e sons que combinam entre si. */
class Combinacao(val id: String, val nome: String, val base: String, val aplicar: Projeto.() -> Unit)

object Combinacoes {
    val TODAS = listOf(
        Combinacao("cartaz", tr("Cartaz"), "viral") {
            visualLegenda = "empilhada"; corDestaque = "amarelo"; fonteLegenda = "anton"; tipoZoom = "corte"; transicaoCorte = "soco"; filtro = "drama"; intensidadeFiltro = 45f; kitSons = "grave"
        },
        Combinacao("vlog", tr("Vlog"), "clean") {
            visualLegenda = "fita"; animacaoLegenda = "subir"; filtro = "polaroid"; zoom = true; tipoZoom = "balanco"; transicaoCorte = "luz"; sfx = true; quantidadeSfx = "pouco"
        },
        Combinacao("luxo", tr("Luxo"), "clean") {
            visualLegenda = "revista"; corDestaque = "dourado"; filtro = "dourado"; intensidadeFiltro = 45f; zoom = true; tipoZoom = "lento"; vinheta = 35f; transicaoCorte = "escuro"
        },
        Combinacao("treino", tr("Treino"), "viral") {
            visualLegenda = "vazado"; corDestaque = "vermelho"; fonteLegenda = "bebas"; filtro = "drama"; intensidadeFiltro = 80f; tipoZoom = "palavra"; intensidadeZoom = "forte"; transicaoCorte = "flash"; kitSons = "grave"; vinheta = 40f
        },
        Combinacao("zoeira", tr("Zoeira"), "viral") {
            visualLegenda = "adesivo"; animacaoLegenda = "balanco"; corDestaque = "rosa"; filtro = "vibrante"; tipoZoom = "palavra"; intensidadeZoom = "maximo"; tremida = true; transicaoCorte = "falha"; kitSons = "zoeira"; emojis = true
        },
        Combinacao("aula", tr("Aula"), "podcast") {
            visualLegenda = "marcador"; corDestaque = "amarelo"; fonteLegenda = "poppins"; palavrasPorVez = "6"; tipoZoom = "corte"; intensidadeZoom = "suave"; sfx = true; kitSons = "estalos"; quantidadeSfx = "pouco"; barraProgresso = "baixo"
        },
        Combinacao("loja", tr("Loja"), "publicitario") {
            visualLegenda = "caixa"; corDestaque = "laranja"; filtro = "clean"; tipoZoom = "fala"; transicaoCorte = "empurrar"; kitSons = "brilho"
        },
        Combinacao("fita90", tr("Anos 90"), "clean") {
            visualLegenda = "maquina"; filtro = "retro90"; intensidadeFiltro = 80f; efeitoVisual = "vhs"; forcaEfeito = 55f; transicaoCorte = "falha"; zoom = true; tipoZoom = "balanco"
        },
        Combinacao("noite", tr("Noite"), "viral") {
            visualLegenda = "neon"; corDestaque = "rosa"; filtro = "neon"; efeitoVisual = "bokeh"; forcaEfeito = 50f; transicaoCorte = "luz"; tipoZoom = "vaivem"
        },
        Combinacao("historia", tr("História"), "cinematografico") {
            visualLegenda = "minimo"; animacaoLegenda = "surgir"; filtro = "cinema"; intensidadeFiltro = 75f; efeitoVisual = "filme"; forcaEfeito = 45f; tipoZoom = "lento"; vinheta = 45f
        },
    )

    fun usar(pr: Projeto, c: Combinacao) {
        pr.aplicarEstilo(estiloPorId(c.base)) // limpa a combinação anterior e põe a base
        pr.visualLegenda = "padrao"; pr.animacaoLegenda = "nenhuma"; pr.corDestaque = "padrao"; pr.corTextoLegenda = "branco"; pr.fonteLegenda = "padrao"
        pr.intensidadeFiltro = 60f; pr.palavrasPorVez = "auto"; pr.emojis = false; pr.tremida = false; pr.quantidadeSfx = "normal"; pr.intensidadeZoom = "medio"; pr.barraProgresso = "nenhuma"
        c.aplicar(pr)
        pr.combinacao = c.id
    }
}

@Composable
fun FileiraCombinacoes(pr: Projeto) {
    val p = LocalPaleta.current
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(tr("Edições prontas"), color = p.textoSuave, fontSize = 13.sp)
        for (c in Combinacoes.TODAS) {
            val sel = c.id == pr.combinacao
            Text(
                c.nome, color = if (sel) Color.White else p.texto, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (sel) p.roxo else p.superficie)
                    .border(1.dp, if (sel) p.roxo else p.borda, RoundedCornerShape(10.dp))
                    .clickable { Combinacoes.usar(pr, c) }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            )
        }
    }
}
