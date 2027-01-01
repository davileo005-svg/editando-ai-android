package ai.editando.app.ui

import ai.editando.app.tr
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Theaters
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlinx.coroutines.delay

/** Uma coisa que está na tela (ou no som) no ponto em que o vídeo parou. */
internal class ItemDaTela(val tipo: String, val nome: String, val detalhe: String, val icone: ImageVector, val som: SomMarcado? = null, val imagem: ImagemPorCima? = null)

internal fun relogioCurto(s: Double): String {
    val t = s.coerceAtLeast(0.0)
    return "%d:%02d".format(t.toInt() / 60, t.toInt() % 60)
}

/** Tudo o que a pessoa pode querer mudar no segundo [t] do vídeo final. */
internal fun itensEm(pr: Projeto, t: Double): List<ItemDaTela> {
    val plano = pr.planoAtual ?: return emptyList()
    val cena = plano.cenaEm(t)?.midia
    val l = ArrayList<ItemDaTela>()
    val frase = pr.frasesAtuais.firstOrNull { t >= it.inicio - 0.1 && t < it.fim + 0.4 }
    val texto = frase?.palavras?.joinToString(" ") { it.texto } ?: ""
    l += ItemDaTela("video", tr("Esta parte do vídeo"), if (texto.isEmpty()) tr("Tirar um pedaço") else "\u201C$texto\u201D", Icons.Outlined.ContentCut)
    if (frase != null && pr.legendaDe(cena).legendas) l += ItemDaTela("legenda", tr("Legenda"), "\u201C$texto\u201D", Icons.Outlined.ClosedCaption)
    for (im in pr.imagens) if (Partes.dentro(Partes.naSaida(plano, im.de, im.ate), t)) l += ItemDaTela("imagem", tr("Imagem em cima do vídeo"), nomeDe(ImagensPorCima.MOLDURAS, im.moldura), Icons.Outlined.Image, imagem = im)
    val ct = pr.configTitulo
    if (pr.titulo && t >= ct.inicio && t < ct.inicio + ct.duracao) l += ItemDaTela("titulo", tr("Título"), pr.textoTitulo.ifBlank { tr("Título automático") }, Icons.Outlined.Title)
    val iniCha = plano.duracaoSaida - pr.configChamada.inicio
    if (pr.chamadaFinal && t >= iniCha && t < iniCha + pr.configChamada.duracao) l += ItemDaTela("chamada", tr("Chamada do final"), pr.textoChamada, Icons.Outlined.Title)
    val daParte = Partes.efeitoEm(plano, pr.partes)(t)
    val efeito = if (daParte != null) (if (daParte.tipo == Parte.SEM_EFEITO) "nenhum" else daParte.valor) else pr.efeitoDe(cena).efeitoVisual
    if (efeito != "nenhum") l += ItemDaTela("efeito", tr("Efeito"), nomeDe(EfeitosVisuais.TODOS, efeito), Icons.Outlined.AutoAwesome)
    val z = pr.zoomDe(cena)
    if (z.zoom && cena?.foto != true && !Partes.dentro(Partes.naSaida(plano, pr.partes, Parte.SEM_ZOOM), t)) l += ItemDaTela("zoom", tr("Zoom"), nomeDe(TiposZoom.TODOS, z.tipoZoom), Icons.Outlined.ZoomIn)
    Fechamentos.tempo(pr, plano.duracaoSaida)?.let { if (t >= it.de - 0.4) l += ItemDaTela("final", tr("Final do vídeo"), nomeDe(Fechamentos.TODOS, pr.fechamento), Icons.Outlined.Theaters) }
    for (s in pr.sonsAtuais) if (s.hora > t - 0.7 && s.hora < t + 1.0) l += ItemDaTela("som", tr("Efeito sonoro"), if (s.calado) tr("{0} (sem som)", SonsEfeito.nome(s.som)) else SonsEfeito.nome(s.som), Icons.AutoMirrored.Outlined.VolumeUp, som = s)
    if (pr.musica && !Partes.dentro(Partes.naSaida(plano, pr.partes, Parte.SEM_MUSICA), t)) l += ItemDaTela("musica", tr("Música"), porcento(pr.musicaDe(cena)), Icons.Outlined.MusicNote)
    return l
}

/** Linha grande para tocar: o desenho, o nome e o que é. */
@Composable
internal fun LinhaGrande(icone: ImageVector, nome: String, detalhe: String, aoClicar: () -> Unit) {
    val p = LocalPaleta.current
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(14.dp)).background(p.superficie).clickable(role = Role.Button, onClick = aoClicar).heightIn(min = 60.dp).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icone, contentDescription = null, tint = p.roxoTexto, modifier = Modifier.size(26.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(nome, color = p.texto, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold)
            if (detalhe.isNotEmpty()) Text(detalhe, color = p.textoSuave, fontSize = 14.sp, lineHeight = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = p.textoSuave, modifier = Modifier.size(24.dp))
    }
}

/**
 * "Mudar uma parte": a pessoa para o vídeo onde não gostou, toca na coisa e escolhe Tirar, Trocar ou Ajustar.
 * É o mesmo gesto para tudo: legenda, som, efeito, zoom, imagem ou um pedaço do vídeo.
 */
@Composable
fun PainelPartes(pr: Projeto, foto: Bitmap?, aoAbrir: (Ferramenta) -> Unit, aoCorrigir: () -> Unit) {
    val p = LocalPaleta.current
    val plano = pr.planoAtual
    if (plano == null || pr.palavras == null) {
        Text(tr("Escolha um vídeo primeiro. Depois é só parar no ponto que você quer mudar."), color = p.textoSuave, fontSize = 16.sp, lineHeight = 22.sp, modifier = Modifier.padding(vertical = 16.dp))
        return
    }
    // em que ponto a prévia está (olha algumas vezes por segundo, sem redesenhar a cada quadro)
    val agora by produceState(pr.posicaoPrevia) { while (true) { delay(200); if (abs(value - pr.posicaoPrevia) > 0.08) value = pr.posicaoPrevia } }
    var item by remember { mutableStateOf<ItemDaTela?>(null) }
    var noPonto by remember { mutableStateOf(0.0) }
    var pondoEfeito by remember { mutableStateOf(false) }

    val aberto = item
    if (aberto != null) {
        BackHandler { item = null }
        MudarItem(pr, aberto, noPonto, foto, aoAbrir, aoCorrigir) { item = null }
        return
    }
    if (pondoEfeito) {
        BackHandler { pondoEfeito = false }
        PorEfeito(pr, noPonto, foto) { pondoEfeito = false }
        return
    }

    Text(tr("Pare o vídeo no ponto que você quer mudar."), color = p.texto, fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp))
    Text(tr("Em {0} tem isto. Toque no que não gostou:", relogioCurto(agora)), color = p.textoSuave, fontSize = 15.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 2.dp, bottom = 6.dp))
    for (i in itensEm(pr, agora)) LinhaGrande(i.icone, i.nome, i.detalhe) {
        noPonto = agora
        item = i
        EstadoPrevia.parar = true
    }
    LinhaGrande(Icons.Outlined.AutoAwesome, tr("Pôr um efeito só aqui"), "") { noPonto = agora; pondoEfeito = true; EstadoPrevia.parar = true }

    val minhas = pr.partes
    if (minhas.isNotEmpty()) {
        Text(tr("O que você já mudou"), color = p.texto, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 18.dp, bottom = 4.dp))
        // a versão curta tirou vários pedaços: aparece como uma mudança só
        if (minhas.any { it.valor == Parte.AUTO }) Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(tr("Versão curta"), color = p.texto, fontSize = 16.sp, lineHeight = 21.sp)
                val tirado = "%.0f".format(minhas.filter { it.valor == Parte.AUTO }.sumOf { it.ate - it.de })
                Text(if (tirado == "1") tr("O app tirou 1 segundo") else tr("O app tirou {0} segundos", tirado), color = p.textoSuave, fontSize = 14.sp)
            }
            BotaoEdicao(tr("Voltar ao normal"), Color.Transparent, p.texto, p.bordaCampo, Modifier.heightIn(min = 48.dp), encher = false) { pr.partes = pr.partes.filterNot { it.valor == Parte.AUTO } }
        }
        for (x in minhas.filter { it.valor != Parte.AUTO }.sortedBy { it.de }) MudancaFeita(pr, plano, x)
    }
}

@Composable
private fun MudancaFeita(pr: Projeto, plano: Plano, x: Parte) {
    val p = LocalPaleta.current
    val nome = when (x.tipo) {
        Parte.TIRAR -> tr("Pedaço tirado do vídeo")
        Parte.SEM_LEGENDA -> tr("Sem legenda")
        Parte.SEM_ZOOM -> tr("Sem zoom")
        Parte.SEM_EFEITO -> tr("Sem efeito")
        Parte.EFEITO -> tr("Efeito {0}", nomeDe(EfeitosVisuais.TODOS, x.valor))
        Parte.SEM_SONS -> tr("Sem efeitos sonoros")
        Parte.SEM_MUSICA -> tr("Sem música")
        Parte.COMECO -> tr("Começa pelo trecho mais forte")
        else -> if (x.valor.endsWith(">fora")) tr("Som tirado") else tr("Som mudado: {0}", SonsEfeito.nome(x.valor.substringAfter('>')))
    }
    // o que foi tirado não aparece mais no vídeo: mostra quanto tempo saiu
    val onde = if (x.tipo == Parte.TIRAR) tr("{0} segundos", "%.1f".format(x.ate - x.de)) else relogioCurto(plano.paraSaida(x.de)) + if (x.tipo == Parte.SOM) "" else " a " + relogioCurto(plano.paraSaida(x.ate))
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable { EstadoPrevia.irPara = (plano.paraSaida(x.de) - 1.0).coerceAtLeast(0.0) }.padding(vertical = 6.dp)) {
            Text(nome, color = p.texto, fontSize = 16.sp, lineHeight = 21.sp)
            Text(onde, color = p.textoSuave, fontSize = 14.sp)
        }
        BotaoEdicao(tr("Voltar ao normal"), Color.Transparent, p.texto, p.bordaCampo, Modifier.heightIn(min = 48.dp), encher = false) { pr.tirarParte(x.id) }
    }
}

/** As três escolhas para qualquer coisa: Tirar, Trocar e Ajustar. */
@Composable
private fun MudarItem(pr: Projeto, item: ItemDaTela, t: Double, foto: Bitmap?, aoAbrir: (Ferramenta) -> Unit, aoCorrigir: () -> Unit, aoFechar: () -> Unit) {
    val p = LocalPaleta.current
    val plano = pr.planoAtual ?: return
    var passo by remember(item) { mutableStateOf(if (item.tipo == "video") "tirar" else "") }
    Text(item.nome, color = p.texto, fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp))
    if (item.detalhe.isNotEmpty() && item.tipo != "video") Text(item.detalhe, color = p.textoSuave, fontSize = 15.sp, lineHeight = 20.sp, maxLines = 2)
    Spacer(Modifier.height(10.dp))

    val som = item.som
    val imagem = item.imagem
    when (passo) {
        "" -> {
            val calado = som?.calado == true
            BotaoEdicao(if (calado) tr("Trazer de volta") else tr("Tirar"), p.roxo, p.sobreRoxo, null, Modifier.heightIn(min = 56.dp)) {
                when {
                    som != null -> {
                        val o = plano.paraEntrada(som.hora)
                        if (calado) pr.partes = pr.partes.filterNot { it.tipo == Parte.SOM && it.valor.substringBefore('>') == som.momento && abs(it.de - o) < 0.3 }
                        else pr.mudarParte(Parte.SOM, listOf(o to o), som.momento + ">fora", 100f)
                        aoFechar()
                    }
                    imagem != null -> { pr.imagens = pr.imagens.filter { it.id != imagem.id }; aoFechar() }
                    item.tipo == "titulo" -> { pr.titulo = false; aoFechar() }
                    item.tipo == "chamada" -> { pr.chamadaFinal = false; aoFechar() }
                    item.tipo == "final" -> { pr.fechamento = "nenhum"; pr.fechamentoDoEstilo = false; aoFechar() }
                    else -> passo = "tirar"
                }
            }
            // a legenda se corrige palavra por palavra; as outras têm a sua própria escolha
            if (!calado) {
                BotaoEdicao(if (item.tipo == "legenda") tr("Corrigir o que está escrito") else tr("Trocar"), Color.Transparent, p.texto, p.bordaCampo, Modifier.padding(top = 10.dp).heightIn(min = 56.dp)) {
                    when (item.tipo) {
                        "som" -> passo = "trocarSom"
                        "efeito" -> passo = "trocarEfeito"
                        "legenda" -> { pr.pontoCorrigir = t; aoCorrigir() }
                        "imagem" -> { EstadoPrevia.imagem = imagem?.id; aoAbrir(Ferramenta.Imagem) }
                        else -> aoAbrir(ferramentaDe(item.tipo))
                    }
                }
                BotaoEdicao(if (som != null) tr("Mudar o volume") else tr("Ajustar"), Color.Transparent, p.texto, p.bordaCampo, Modifier.padding(top = 10.dp).heightIn(min = 56.dp)) {
                    if (som != null) passo = "volume"
                    else { if (imagem != null) EstadoPrevia.imagem = imagem.id; aoAbrir(ferramentaDe(item.tipo)) }
                }
            }
        }
        "tirar" -> EscolherPedaco(
            pr, t,
            botao = if (item.tipo == "video") tr("Tirar este pedaço do vídeo") else tr("Tirar só daqui"),
            aoAplicar = { l ->
                pr.mudarParte(when (item.tipo) { "video" -> Parte.TIRAR; "legenda" -> Parte.SEM_LEGENDA; "zoom" -> Parte.SEM_ZOOM; "musica" -> Parte.SEM_MUSICA; else -> Parte.SEM_EFEITO }, l)
                aoFechar()
            },
            noTodo = if (item.tipo == "video") null else ({
                when (item.tipo) {
                    "legenda" -> pr.mudarLegenda(null) { it.copy(legendas = false) }
                    "zoom" -> pr.mudarZoom(null) { it.copy(zoom = false) }
                    "musica" -> pr.musica = false
                    "efeito" -> { pr.mudarEfeito(null) { it.copy(efeitoVisual = "nenhum") }; pr.partes = pr.partes.filter { it.tipo != Parte.EFEITO } }
                }
                aoFechar()
            }),
        )
        "trocarSom" -> if (som != null) {
            Text(tr("Toque para ouvir. O escolhido já fica no vídeo."), color = p.textoSuave, fontSize = 15.sp, lineHeight = 20.sp)
            val o = plano.paraEntrada(som.hora)
            for (s in SonsEfeito.PARA_TROCAR) LinhaSom(pr, s, s == som.som) { pr.mudarParte(Parte.SOM, listOf(o to o), som.momento + ">" + s, 100f) }
            BotaoEdicao(tr("Pronto"), p.roxo, p.sobreRoxo, null, Modifier.padding(top = 10.dp).heightIn(min = 56.dp), aoClicar = aoFechar)
        }
        "volume" -> if (som != null) {
            val jaTem = pr.partes.firstOrNull { it.tipo == Parte.SOM && it.valor.substringBefore('>') == som.momento && abs(it.de - plano.paraEntrada(som.hora)) < 0.3 }
            var v by remember { mutableFloatStateOf(jaTem?.forca ?: 100f) }
            LinhaSlider(tr("Volume deste som"), v, { v = it }, 0f..200f)
            BotaoEdicao(tr("Pronto"), p.roxo, p.sobreRoxo, null, Modifier.padding(top = 10.dp).heightIn(min = 56.dp)) {
                val o = plano.paraEntrada(som.hora)
                pr.mudarParte(Parte.SOM, listOf(o to o), som.momento + ">" + (if (v < 1f) "fora" else som.som), v)
                EstadoPrevia.irPara = (som.hora - 1.0).coerceAtLeast(0.0)
                aoFechar()
            }
        }
        "trocarEfeito" -> PorEfeito(pr, t, foto, aoFechar)
    }
}

private fun ferramentaDe(tipo: String) = when (tipo) {
    "legenda" -> Ferramenta.Legendas
    "imagem" -> Ferramenta.Imagem
    "titulo", "chamada" -> Ferramenta.Titulos
    "zoom" -> Ferramenta.Zoom
    "musica" -> Ferramenta.Musica
    "final" -> Ferramenta.Final
    else -> Ferramenta.Efeitos
}

/** Um som da lista: toca quando a pessoa encosta. */
@Composable
private fun LinhaSom(pr: Projeto, som: String, escolhido: Boolean, aoEscolher: () -> Unit) {
    val p = LocalPaleta.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val escopo = androidx.compose.runtime.rememberCoroutineScope()
    Row(
        Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(12.dp)).background(if (escolhido) p.roxo else p.superficie)
            .clickable(role = Role.RadioButton) { aoEscolher(); OuvirSom.tocar(ctx, escopo, som) }.heightIn(min = 52.dp).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val cor = if (escolhido) p.sobreRoxo else p.texto
        Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = cor, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(12.dp))
        Text(SonsEfeito.nome(som), color = cor, fontSize = 16.sp, fontWeight = if (escolhido) FontWeight.Bold else FontWeight.Medium)
    }
}

/** Escolher um efeito e o pedaço em que ele vale. */
@Composable
private fun PorEfeito(pr: Projeto, t: Double, foto: Bitmap?, aoFechar: () -> Unit) {
    val p = LocalPaleta.current
    var qual by remember { mutableStateOf("brilhos") }
    Text(tr("Qual efeito?"), color = p.texto, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp))
    CartoesDe(EfeitosVisuais.TODOS.filter { it.id != "nenhum" }, qual, 84.dp, 112.dp, { qual = it }) { o -> Amostra("ef|${o.id}|${foto?.hashCode() ?: 0}") { Amostras.efeito(o.id, foto, 80f) } }
    EscolherPedaco(pr, t, tr("Pôr o efeito só aqui"), aoAplicar = { l -> pr.mudarParte(Parte.EFEITO, l, qual, 65f); aoFechar() }, noTodo = { pr.mudarEfeito(null) { it.copy(efeitoVisual = qual) }; aoFechar() })
}

/** De onde até onde vale. A barra mostra só os segundos em volta do ponto, para o dedo acertar com calma. */
@Composable
internal fun EscolherPedaco(pr: Projeto, t: Double, botao: String, aoAplicar: (List<Pair<Double, Double>>) -> Unit, noTodo: (() -> Unit)?, /** O pedaço que já está escolhido (senão, a frase daquele ponto). */ comeco: Pair<Double, Double>? = null) {
    val p = LocalPaleta.current
    val plano = pr.planoAtual ?: return
    val dur = plano.duracaoSaida
    val ini = (t - 8.0).coerceIn(0.0, maxOf(0.0, dur - 1.0))
    val fim = minOf(dur, maxOf(ini + 1.0, t + 8.0))
    var faixa by remember(t) { mutableStateOf((comeco ?: Partes.sugerido(pr.frasesAtuais, t, dur)).let { (a, b) -> a.toFloat().coerceIn(ini.toFloat(), fim.toFloat())..b.toFloat().coerceIn(ini.toFloat(), fim.toFloat()) }) }
    fun seg(v: Float) = "%d:%04.1f".format(java.util.Locale.US, v.toInt() / 60, v % 60)
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(tr("De {0} até {1}", seg(faixa.start), seg(faixa.endInclusive)), color = p.texto, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        BotaoPainel(tr("Ver este pedaço")) { EstadoPrevia.irPara = faixa.start.toDouble() }
    }
    BarraFaixa(faixa, { if (it.endInclusive - it.start >= 0.3f) faixa = it }, ini.toFloat()..fim.toFloat()) { EstadoPrevia.irPara = faixa.start.toDouble() }
    Text(tr("Arraste as duas pontas para escolher o pedaço."), color = p.textoSuave, fontSize = 14.sp, lineHeight = 19.sp)
    BotaoEdicao(botao, p.roxo, p.sobreRoxo, null, Modifier.padding(top = 12.dp).heightIn(min = 56.dp)) {
        aoAplicar(Partes.noOriginal(plano, faixa.start.toDouble(), faixa.endInclusive.toDouble()))
        EstadoPrevia.irPara = (faixa.start - 1.5).coerceAtLeast(0.0)
    }
    if (noTodo != null) BotaoEdicao(tr("No vídeo todo"), Color.Transparent, p.texto, p.bordaCampo, Modifier.padding(top = 10.dp).heightIn(min = 56.dp), aoClicar = noTodo)
}
