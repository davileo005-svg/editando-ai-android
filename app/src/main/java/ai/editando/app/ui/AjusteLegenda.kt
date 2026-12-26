package ai.editando.app.ui

import ai.editando.app.tr
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject

/** Tudo o que se escolhe numa legenda. Vale para o projeto inteiro ou só para um dos vídeos. */
data class AjusteLegenda(
    val legendas: Boolean = true,
    val visualLegenda: String = "padrao",
    val fonteLegenda: String = "padrao",
    val corDestaque: String = "padrao",
    val corTextoLegenda: String = "branco",
    val tamanhoLegenda: String = "m",
    val posicaoLegenda: String = "meio_baixo",
    val alturaLegenda: Float = 0f,
    val animacaoLegenda: String = "auto",
    val palavrasPorVez: String = "auto",
    val caixaAlta: Boolean = true,
    val palavrasChave: Boolean = true,
    val coresInteligentes: Boolean = false,
    val emojis: Boolean = false,
) {
    /** Recebe só o que mudou de [antes] para [depois] e mantém o resto como estava. */
    fun comMudanca(antes: AjusteLegenda, depois: AjusteLegenda): AjusteLegenda {
        fun <T> novo(a: T, d: T, meu: T): T = if (a != d) d else meu
        return AjusteLegenda(
            legendas = novo(antes.legendas, depois.legendas, legendas),
            visualLegenda = novo(antes.visualLegenda, depois.visualLegenda, visualLegenda),
            fonteLegenda = novo(antes.fonteLegenda, depois.fonteLegenda, fonteLegenda),
            corDestaque = novo(antes.corDestaque, depois.corDestaque, corDestaque),
            corTextoLegenda = novo(antes.corTextoLegenda, depois.corTextoLegenda, corTextoLegenda),
            tamanhoLegenda = novo(antes.tamanhoLegenda, depois.tamanhoLegenda, tamanhoLegenda),
            posicaoLegenda = novo(antes.posicaoLegenda, depois.posicaoLegenda, posicaoLegenda),
            alturaLegenda = novo(antes.alturaLegenda, depois.alturaLegenda, alturaLegenda),
            animacaoLegenda = novo(antes.animacaoLegenda, depois.animacaoLegenda, animacaoLegenda),
            palavrasPorVez = novo(antes.palavrasPorVez, depois.palavrasPorVez, palavrasPorVez),
            caixaAlta = novo(antes.caixaAlta, depois.caixaAlta, caixaAlta),
            palavrasChave = novo(antes.palavrasChave, depois.palavrasChave, palavrasChave),
            coresInteligentes = novo(antes.coresInteligentes, depois.coresInteligentes, coresInteligentes),
            emojis = novo(antes.emojis, depois.emojis, emojis),
        )
    }

    fun paraJson(): JSONObject = JSONObject().put("legendas", legendas).put("visual", visualLegenda).put("fonte", fonteLegenda)
        .put("destaque", corDestaque).put("letra", corTextoLegenda).put("tamanho", tamanhoLegenda).put("posicao", posicaoLegenda)
        .put("altura", alturaLegenda.toDouble()).put("entrada", animacaoLegenda).put("porVez", palavrasPorVez).put("maiusculas", caixaAlta)
        .put("chave", palavrasChave).put("inteligentes", coresInteligentes).put("emojis", emojis)

    companion object {
        fun deJson(o: JSONObject?): AjusteLegenda? {
            if (o == null) return null
            val b = AjusteLegenda()
            return AjusteLegenda(
                o.optBoolean("legendas", b.legendas), o.optString("visual", b.visualLegenda), o.optString("fonte", b.fonteLegenda),
                o.optString("destaque", b.corDestaque), o.optString("letra", b.corTextoLegenda), o.optString("tamanho", b.tamanhoLegenda),
                o.optString("posicao", b.posicaoLegenda), o.optDouble("altura", 0.0).toFloat(), o.optString("entrada", b.animacaoLegenda),
                o.optString("porVez", b.palavrasPorVez), o.optBoolean("maiusculas", b.caixaAlta), o.optBoolean("chave", b.palavrasChave),
                o.optBoolean("inteligentes", b.coresInteligentes), o.optBoolean("emojis", b.emojis),
            )
        }
    }
}

/** A legenda que vale para todos os vídeos que não têm uma própria. */
fun Projeto.legendaGeral() = AjusteLegenda(
    legendas, visualLegenda, fonteLegenda, corDestaque, corTextoLegenda, tamanhoLegenda, posicaoLegenda, alturaLegenda,
    animacaoLegenda, palavrasPorVez, caixaAlta, palavrasChave, coresInteligentes, emojis,
)

fun Projeto.legendaDe(m: Midia?): AjusteLegenda = m?.legenda ?: legendaGeral()

/** Muda a legenda de um vídeo só ([id]) ou, sem [id], de todos: aí o que mudou vale também para os que têm uma própria. */
fun Projeto.mudarLegenda(id: Int?, mudar: (AjusteLegenda) -> AjusteLegenda) {
    val geral = legendaGeral()
    if (id != null) {
        midias = midias.map { m -> if (m.id != id) m else m.copy(legenda = mudar(m.legenda ?: geral).takeIf { it != geral }) }
        return
    }
    val n = mudar(geral)
    legendas = n.legendas; visualLegenda = n.visualLegenda; fonteLegenda = n.fonteLegenda; corDestaque = n.corDestaque
    corTextoLegenda = n.corTextoLegenda; tamanhoLegenda = n.tamanhoLegenda; posicaoLegenda = n.posicaoLegenda; alturaLegenda = n.alturaLegenda
    animacaoLegenda = n.animacaoLegenda; palavrasPorVez = n.palavrasPorVez; caixaAlta = n.caixaAlta; palavrasChave = n.palavrasChave
    coresInteligentes = n.coresInteligentes; emojis = n.emojis
    if (midias.any { it.legenda != null }) midias = midias.map { m -> m.copy(legenda = m.legenda?.comMudanca(geral, n)?.takeIf { it != n }) }
}

/** Ouve de novo a fala de um vídeo só. As palavras dos outros, com as correções, ficam como estão. */
fun Projeto.ouvirDeNovo(m: Midia) {
    if (reconhecendo || palavras == null) return
    guardarFala()
    falaDaMidia.remove(m.uri)
    if (midias.count { it.offset == m.offset } == 1) {
        // sem fala, o app tinha usado só um pedaço: volta o vídeo inteiro, e ele corta de novo se não achar fala mesmo
        midias = midias.map { if (it.id == m.id) it.copy(inicio = 0.0, fim = maxOf(0.2, it.dur - 0.04)) else it }
        midiasNovas = setOf(m.id)
    }
    palavras = null
}

/** Por que este vídeo está sem legenda, com o que dá para fazer. */
@Composable
fun AvisoSemFala(pr: Projeto, m: Midia) {
    val palavras = pr.palavras ?: return
    if (m.foto) return
    if (m.mudo) { Explicacao(tr("O som deste vídeo está desligado, por isso ele fica sem legenda. Ligue o som na aba Cenas.")); return }
    if (palavras.any { (it.inicio + it.fim) / 2 in m.offset..(m.offset + m.dur) }) return
    Explicacao(tr("Não achei fala neste vídeo. Se tem alguém falando, mande ouvir de novo."))
    BotaoPainel(tr("Ouvir de novo")) { pr.ouvirDeNovo(m) }
}

/** O vídeo escolhido entre os [entre], ou nulo quando a mudança é em todos. */
fun Projeto.alvo(entre: List<Midia>): Midia? = if (entre.size > 1) entre.firstOrNull { it.id == videoEscolhido } else null

/** Com vários vídeos: mudar todos ou um só. [propria] diz quais têm um ajuste só deles e [igualar] tira esse ajuste. */
@Composable
fun EscolhaDoVideo(pr: Projeto, entre: List<Midia>, propria: (Midia) -> Boolean, igualar: (Midia) -> Midia) {
    if (entre.size < 2) return
    val escolhido = pr.alvo(entre)
    val p = LocalPaleta.current
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        @Composable
        fun cartao(nome: String, sel: Boolean, tem: Boolean, aoTocar: () -> Unit, dentro: @Composable () -> Unit) {
            Column(Modifier.clip(RoundedCornerShape(11.dp)).clickable { aoTocar() }, horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(width = 58.dp, height = 76.dp).clip(RoundedCornerShape(11.dp)).background(p.superficie2)
                        .border(if (sel) 2.5.dp else 1.dp, if (sel) p.roxo else p.borda, RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    dentro()
                    // bolinha: este vídeo tem um ajuste só dele
                    if (tem) Box(Modifier.align(Alignment.TopEnd).padding(5.dp).size(11.dp).border(1.5.dp, Color.White, CircleShape).padding(1.dp).background(p.roxo, CircleShape))
                }
                Text(nome, color = if (sel) p.roxoTexto else p.textoSuave, fontSize = 12.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, maxLines = 1, modifier = Modifier.padding(top = 4.dp, bottom = 2.dp))
            }
        }
        cartao(tr("Todos"), escolhido == null, false, { pr.videoEscolhido = null }) {
            Icon(Icons.Outlined.ClosedCaption, contentDescription = null, tint = if (escolhido == null) p.roxoTexto else p.texto, modifier = Modifier.size(26.dp))
        }
        pr.midias.forEachIndexed { i, m ->
            if (entre.any { it.id == m.id }) androidx.compose.runtime.key(m.id) {
                cartao(if (m.foto) tr("Foto {0}", i + 1) else tr("Vídeo {0}", i + 1), escolhido?.id == m.id, propria(m), { pr.videoEscolhido = m.id; pr.mostrar(m.id) }) { MiniaturaDe(m) }
            }
        }
    }
    if (escolhido == null) Explicacao(tr("O que você mudar vale para todos. Toque em um para mudar só nele."))
    else {
        Explicacao(tr("O que você mudar aqui vale só para este."))
        if (propria(escolhido)) BotaoPainel(tr("Deixar igual aos outros")) { pr.midias = pr.midias.map { if (it.id == escolhido.id) igualar(it) else it } }
    }
}
