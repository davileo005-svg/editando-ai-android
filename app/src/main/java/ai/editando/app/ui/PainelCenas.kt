package ai.editando.app.ui

import ai.editando.app.tr
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun segundos(s: Double) = String.format(Locale.getDefault(), "%.1f s", s)

private fun Projeto.trocar(id: Int, mudar: (Midia) -> Midia) { midias = midias.map { if (it.id == id) mudar(it) else it } }

private fun Projeto.mover(id: Int, passo: Int): Boolean {
    val i = midias.indexOfFirst { it.id == id }
    val j = i + passo
    if (i < 0 || j !in midias.indices) return false
    midias = midias.toMutableList().apply { add(j, removeAt(i)) }
    return true
}

/** Mostra na prévia o momento da cena (ou um pouco antes, para ver a transição entrar). */
internal fun Projeto.mostrar(id: Int, antes: Double = 0.0) {
    val c = planoAtual?.cenas?.firstOrNull { it.midia.id == id } ?: return
    EstadoPrevia.irPara = (c.inicio - antes).coerceAtLeast(0.0)
}

/** "Editar tudo pra mim": um toque e a edição sai pronta. Tocar de novo faz outra diferente. */
@Composable
fun BotaoEditarSozinho(pr: Projeto, video: String) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    val escopo = rememberCoroutineScope()
    var fazendo by remember { mutableStateOf(false) }
    val palavras = pr.palavras ?: return
    if (pr.videoTranscrito != video) return
    Column(Modifier.fillMaxWidth()) {
        // a primeira edição é a ação principal; "outra versão" vira botão de contorno, para não disputar com Exportar
        val primeira = pr.resumoAutomatico.isEmpty()
        // mudou as escolhas depois de editar: o botão volta a ser o principal
        val mudou = !primeira && pr.pedidoFeito.isNotEmpty() && pr.pedidoFeito != pr.pedido()
        val cheio = primeira || mudou
        val cor = if (cheio) p.sobreRoxo else p.texto
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (cheio) p.roxo else Color.Transparent)
                .border(if (cheio) 0.dp else 2.dp, if (cheio) Color.Transparent else p.bordaCampo, RoundedCornerShape(14.dp))
                .clickable(enabled = !fazendo) {
                    fazendo = true
                    escopo.launch {
                        try { EdicaoAutomatica.editar(ctx, pr, video, palavras, outra = !primeira && !mudou, aoAndar = {}) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Throwable) {}
                        fazendo = false
                        EstadoPrevia.irPara = 0.0
                    }
                }
                .padding(horizontal = 16.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (fazendo) CircularProgressIndicator(color = cor, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
            else Icon(if (cheio) Icons.Outlined.AutoAwesome else Icons.Outlined.Refresh, contentDescription = null, tint = cor, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(9.dp))
            Text(
                if (fazendo) tr("Editando…") else if (primeira) tr("Editar tudo pra mim") else if (mudou) tr("Editar de novo assim") else tr("Fazer outra versão"),
                color = cor, fontSize = 16.sp, fontWeight = FontWeight.Bold,
            )
        }
        if (pr.resumoAutomatico.isNotEmpty()) Text(pr.resumoAutomatico, color = p.textoSuave, fontSize = 14.sp, lineHeight = 19.sp, modifier = Modifier.padding(top = 10.dp))
    }
}

/** As escolhas da edição automática. Ficam fechadas: quem não quer pensar só toca no botão. */
@Composable
fun PedidoDaEdicao(pr: Projeto) {
    val g = lembrarGavetas()
    val tamanhos = listOf("inteiro" to tr("Vídeo inteiro"), "melhores" to tr("Melhores momentos"), "60" to tr("1 minuto"), "30" to tr("30 segundos"), "15" to tr("15 segundos"))
    val jeitos = listOf("auto" to tr("O app escolhe"), "animado" to tr("Mais animado"), "calmo" to tr("Calmo e elegante"), "legenda" to tr("Só a legenda"))
    val resumo = tamanhos.first { it.first == pr.pedeTamanho }.second + ", " + jeitos.first { it.first == pr.pedeJeito }.second.replaceFirstChar { it.lowercase() }
    Spacer(Modifier.height(10.dp))
    Gaveta(g, tr("Escolher como vai ficar"), resumo) {
        RotuloPainel(tr("Tamanho"))
        Pilulas(tamanhos, pr.pedeTamanho, explicacoes = mapOf(
            "inteiro" to tr("Não tira nada além dos silêncios e dos erros da fala."),
            "melhores" to tr("Junta as partes mais fortes do vídeo, na ordem em que aconteceram."),
            "60" to tr("Acha a melhor parte, com começo e fim, em até 1 minuto."),
            "30" to tr("Acha a melhor parte, com começo e fim, em até 30 segundos."),
            "15" to tr("Acha a melhor parte, com começo e fim, em até 15 segundos."),
        )) { pr.pedeTamanho = it }
        RotuloPainel(tr("Jeito do vídeo"))
        Pilulas(jeitos, pr.pedeJeito, explicacoes = mapOf(
            "auto" to tr("Olha o assunto do vídeo e usa o estilo que combina."),
            "animado" to tr("Ritmo rápido, zoom forte e efeitos sonoros."),
            "calmo" to tr("Movimento lento, letra fina e sem barulho."),
            "legenda" to tr("O vídeo fica como você gravou, só com a legenda."),
        )) { pr.pedeJeito = it }
        LinhaSwitch(tr("Cortar silêncios e gaguejadas"), null, pr.pedeCortes) { pr.pedeCortes = it }
        LinhaSwitch(tr("Voz mais clara"), tr("Tira o barulho do fundo e acerta o volume."), pr.pedeVoz) { pr.pedeVoz = it }
        if (pr.midias.isEmpty()) LinhaSwitch(tr("Começar pelo trecho mais forte"), tr("Mostra um pedacinho do melhor momento antes de o vídeo começar."), pr.pedeForte) { pr.pedeForte = it }
        LinhaSwitch(tr("Chamada no final"), tr("Ex.: o botão de seguir, com o seu @."), pr.pedeFinal) { pr.pedeFinal = it }
        if (pr.pedeFinal) CampoTexto(pr.textoChamada, tr("Texto da chamada")) { pr.textoChamada = it }
    }
}

/** As cenas em fila, como na linha do tempo: toque para ajustar, segure e arraste para trocar a ordem. */
@Composable
fun FaixaCenas(pr: Projeto, aoAjustar: (Int, Ferramenta) -> Unit, aoAdicionar: () -> Unit) {
    if (pr.midias.isEmpty()) return
    val p = LocalPaleta.current
    // volta aberta na cena que a pessoa estava mudando nas outras abas
    var cena by remember { mutableStateOf(pr.videoEscolhido) }
    fun abrir(id: Int?) { cena = id; pr.videoEscolhido = id }
    var troca by remember { mutableStateOf<Int?>(null) }
    var arrastando by remember { mutableStateOf<Int?>(null) }
    var dx by remember { mutableFloatStateOf(0f) }
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            pr.midias.forEachIndexed { i, m ->
                key(m.id) {
                    if (i > 0) {
                        val sel = troca == m.id
                        Box(
                            Modifier.padding(horizontal = 3.dp).size(30.dp).clip(RoundedCornerShape(9.dp)).background(if (sel) p.roxo else p.superficie2)
                                .clickable { abrir(null); troca = if (sel) null else m.id; if (!sel) pr.mostrar(m.id, 0.9) },
                            contentAlignment = Alignment.Center,
                        ) {
                            val seco = m.transicao == "nenhuma" || (m.transicao == "auto" && pr.transicaoCenas == "nenhuma")
                            if (seco) Box(Modifier.width(2.dp).height(14.dp).background(if (sel) p.sobreRoxo else p.textoSuave))
                            else Icon(Icons.Outlined.SwapHoriz, contentDescription = tr("Transição"), tint = if (sel) p.sobreRoxo else p.texto, modifier = Modifier.size(18.dp))
                        }
                    }
                    val sel = cena == m.id
                    val pega = arrastando == m.id
                    Box(
                        Modifier
                            .size(width = 58.dp, height = 76.dp)
                            .graphicsLayer { translationX = if (pega) dx else 0f; scaleX = if (pega) 1.1f else 1f; scaleY = if (pega) 1.1f else 1f; alpha = if (pega) 0.9f else 1f }
                            .clip(RoundedCornerShape(11.dp))
                            .background(FundoExemplo)
                            .border(if (sel || pr.cenaTocando == m.id) 2.5.dp else 1.dp, if (sel) p.roxo else if (pr.cenaTocando == m.id) p.roxoTexto else p.borda, RoundedCornerShape(11.dp))
                            .pointerInput(m.id) {
                                val passo = 94.dp.toPx()
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { arrastando = m.id; dx = 0f },
                                    onDragEnd = { arrastando = null; dx = 0f },
                                    onDragCancel = { arrastando = null; dx = 0f },
                                ) { toque, d ->
                                    toque.consume()
                                    dx += d.x
                                    if (dx > passo * 0.6f && pr.mover(m.id, 1)) dx -= passo
                                    else if (dx < -passo * 0.6f && pr.mover(m.id, -1)) dx += passo
                                }
                            }
                            .clickable { troca = null; abrir(if (sel) null else m.id); if (!sel) pr.mostrar(m.id) },
                    ) {
                        MiniaturaDe(m)
                        Text(
                            segundos(m.usado), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.align(Alignment.BottomStart).padding(4.dp).background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(5.dp)).padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                        // o estilo só deste vídeo, ou uma bolinha quando ele tem outra coisa só dele
                        val doVideo = m.estilo
                        if (doVideo != null) Text(
                            Combinacoes.nome(doVideo), color = p.sobreRoxo, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                            modifier = Modifier.align(Alignment.TopStart).padding(4.dp).background(p.roxo, RoundedCornerShape(5.dp)).padding(horizontal = 4.dp, vertical = 1.dp),
                        ) else if (m.temProprio) Box(Modifier.align(Alignment.TopStart).padding(5.dp).size(11.dp).background(p.roxo, CircleShape).border(1.5.dp, Color.White, CircleShape))
                        if (m.mudo) Icon(Icons.Outlined.VolumeOff, contentDescription = null, tint = Color.White, modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(14.dp))
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier.size(width = 58.dp, height = 76.dp).clip(RoundedCornerShape(11.dp)).background(p.superficie).border(1.dp, p.borda, RoundedCornerShape(11.dp)).clickable { aoAdicionar() },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Outlined.Add, contentDescription = tr("Adicionar vídeos e fotos"), tint = p.roxoTexto, modifier = Modifier.size(26.dp)) }
        }
        pr.midias.firstOrNull { it.id == cena }?.let { m -> Cartao(nomeDaCena(m, pr.midias.indexOf(m)), { abrir(null) }) { EditorCena(pr, m, aoAjustar) { abrir(null) } } }
        pr.midias.firstOrNull { it.id == troca }?.let { m ->
            val i = pr.midias.indexOf(m)
            if (i > 0) Cartao(tr("Da cena {0} para a {1}", i, i + 1), { troca = null }) {
                CartoesTransicao(pr, m, TransicoesCena.atual(m.transicao), comAuto = true) { t -> pr.trocar(m.id) { it.copy(transicao = t) }; pr.mostrar(m.id, 0.9) }
                if (pr.midias.size > 2) BotaoPainel(tr("Usar esta em todas")) { val t = m.transicao; pr.transicaoCenas = t; pr.midias = pr.midias.map { it.copy(transicao = "auto") } }
            }
        }
    }
}

@Composable
private fun Cartao(titulo: String, aoFechar: () -> Unit, conteudo: @Composable () -> Unit) {
    val p = LocalPaleta.current
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).clip(RoundedCornerShape(18.dp)).background(p.superficie).border(1.dp, p.borda, RoundedCornerShape(18.dp)).padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(titulo, color = p.texto, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Box(Modifier.size(34.dp).clip(CircleShape).background(p.superficie2).clickable { aoFechar() }, contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Close, contentDescription = tr("Fechar"), tint = p.texto, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.height(6.dp))
        conteudo()
    }
}

@Composable
internal fun MiniaturaDe(m: Midia) {
    val ctx = LocalContext.current
    val b by produceState(UltimosQuadros.MINIATURAS.get(m.id), m.id) {
        if (value == null) value = withContext(Dispatchers.IO) { Juncao.miniatura(ctx, m)?.also { UltimosQuadros.guardarMiniatura(m.id, it) } }
    }
    b?.let { Image(it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
}

/** O que esta cena está usando agora em cada aba, em poucas palavras. */
private fun resumoDe(pr: Projeto, m: Midia, f: Ferramenta): String = when (f) {
    Ferramenta.Estilos -> Combinacoes.nome(m.estilo ?: pr.combinacao.ifEmpty { pr.estilo })
    Ferramenta.Legendas -> pr.legendaDe(m).let { l -> if (!l.legendas) tr("Desligada") else if (l.visualLegenda == "padrao") Combinacoes.nome(pr.estiloDe(m)) else nomeDe(VisuaisLegenda.TODOS, l.visualLegenda) }
    Ferramenta.Cortes -> if (pr.cortesDe(m).cortarPausas) tr("Corta pausas") else tr("Sem cortar")
    Ferramenta.Cor -> Filtros.TODOS.firstOrNull { it.id == pr.corDe(m).filtro }?.nome ?: ""
    Ferramenta.Zoom -> pr.zoomDe(m).let { z -> if (z.zoom) nomeDe(TiposZoom.TODOS, z.tipoZoom) else tr("Desligado") }
    Ferramenta.Efeitos -> nomeDe(EfeitosVisuais.TODOS, pr.efeitoDe(m).efeitoVisual)
    Ferramenta.Velocidade -> pr.velocidadeDe(m).removeSuffix(".0").replace('.', ',') + "x"
    Ferramenta.Audio -> pr.audioDe(m).let { a -> if (m.mudo || a.volumeVoz <= 0f) tr("Sem som") else nomeDe(Vozes.TODAS, a.vozEfeito) }
    Ferramenta.Titulos -> m.titulo.ifBlank { tr("Sem título") }
    Ferramenta.Musica -> if (!pr.musica || pr.musicaDe(m) <= 0f) tr("Sem música") else porcento(pr.musicaDe(m))
    else -> ""
}

/** Botões grandes: tudo o que dá para mudar só nesta cena, com o que ela usa agora escrito embaixo. */
@Composable
private fun SoNesteVideo(pr: Projeto, m: Midia, aoAbrir: (Ferramenta) -> Unit) {
    val p = LocalPaleta.current
    Text(if (m.foto) tr("Editar só esta foto") else tr("Editar só este vídeo"), color = p.texto, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
    Text(tr("Toque no que quer mudar. Os outros continuam como estão."), color = p.textoSuave, fontSize = 14.sp, lineHeight = 19.sp, modifier = Modifier.padding(top = 2.dp, bottom = 10.dp))
    val todas = ferramentasDe(m)
    // o estilo vem primeiro e maior: é o que muda tudo de uma vez
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(p.roxo).clickable { aoAbrir(todas.first()) }.padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(todas.first().icone, contentDescription = null, tint = p.sobreRoxo, modifier = Modifier.size(28.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(tr("Estilo"), color = p.sobreRoxo, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(resumoDe(pr, m, todas.first()), color = p.sobreRoxo.copy(alpha = 0.85f), fontSize = 14.sp, maxLines = 1)
        }
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = p.sobreRoxo, modifier = Modifier.size(24.dp))
    }
    todas.drop(1).chunked(3).forEach { linha ->
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            linha.forEach { f ->
                val propria = m.propriaEm(f)
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(if (propria) p.roxoClaro else p.superficie2)
                        .border(if (propria) 2.dp else 1.dp, if (propria) p.roxo else p.borda, RoundedCornerShape(16.dp))
                        .clickable { aoAbrir(f) }.padding(horizontal = 6.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(f.icone, contentDescription = null, tint = if (propria) p.roxoTexto else p.texto, modifier = Modifier.size(28.dp))
                    Text(f.rotulo, color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.padding(top = 6.dp))
                    Text(resumoDe(pr, m, f), color = p.textoSuave, fontSize = 12.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                }
            }
            repeat(3 - linha.size) { Spacer(Modifier.weight(1f)) }
        }
    }
    if (m.temProprio) BotaoPainel(tr("Deixar tudo igual aos outros")) { pr.trocar(m.id) { it.igualAosOutros() } }
}

@Composable
private fun EditorCena(pr: Projeto, m: Midia, aoAjustar: (Int, Ferramenta) -> Unit, aoApagar: () -> Unit) {
    val i = pr.midias.indexOfFirst { it.id == m.id }
    if (pr.midias.size > 1) {
        SoNesteVideo(pr, m) { f -> aoAjustar(m.id, f) }
        if (!m.foto && pr.legendaDe(m).legendas) AvisoSemFala(pr, m)
        Spacer(Modifier.height(10.dp))
        Text(tr("Ordem e corte"), color = LocalPaleta.current.texto, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Acao(Icons.Outlined.ChevronLeft, tr("Antes"), i > 0, Modifier.weight(1f)) { pr.mover(m.id, -1) }
        Acao(Icons.Outlined.ChevronRight, tr("Depois"), i < pr.midias.size - 1, Modifier.weight(1f)) { pr.mover(m.id, 1) }
        if (!m.foto) {
            Acao(Icons.Outlined.ContentCut, tr("Dividir"), m.usado > 1.0, Modifier.weight(1f)) {
                // onde a prévia está, se for dentro desta cena; senão, no meio
                val agora = pr.planoAtual?.paraEntrada(pr.posicaoPrevia)?.minus(m.offset) ?: -1.0
                val onde = if (pr.cenaTocando == m.id && agora > m.inicio + 0.3 && agora < m.fim - 0.3) agora else (m.inicio + m.fim) / 2
                val novo = (pr.midias.maxOf { it.id }) + 1
                UltimosQuadros.MINIATURAS.get(m.id)?.let { UltimosQuadros.guardarMiniatura(novo, it) }
                pr.midias = pr.midias.flatMap { if (it.id == m.id) listOf(it.copy(fim = onde), it.copy(id = novo, inicio = onde, transicao = "nenhuma")) else listOf(it) }
            }
            Acao(if (m.mudo) Icons.Outlined.VolumeOff else Icons.Outlined.VolumeUp, if (m.mudo) tr("Sem som") else tr("Com som"), true, Modifier.weight(1f)) { pr.trocar(m.id) { it.copy(mudo = !it.mudo) } }
        }
        Acao(Icons.Outlined.DeleteOutline, tr("Apagar"), pr.midias.size > 1, Modifier.weight(1f)) { aoApagar(); pr.midias = pr.midias.filter { it.id != m.id } }
    }
    Spacer(Modifier.height(8.dp))
    if (m.foto) {
        // a foto pode ir para cima do vídeo falado, em vez de tirar a pessoa da tela
        val ps = pr.palavras
        val video = pr.videoTranscrito
        if (ps != null && video != null && pr.midias.any { !it.foto && Analise.temFala(ps, it) }) {
            val ctx = LocalContext.current
            val escopo = rememberCoroutineScope()
            var indo by remember(m.id) { mutableStateOf(false) }
            BotaoPainel(if (indo) tr("Colocando…") else tr("Mostrar por cima do vídeo")) {
                if (!indo) { indo = true; escopo.launch { val n = try { pr.fotosPorCima(ctx, video, listOf(m), ps) } catch (_: Throwable) { 0 }; indo = false; if (n > 0) { aoApagar(); pr.imagens.lastOrNull()?.let { im -> pr.planoAtual?.let { EstadoPrevia.irPara = (it.paraSaida(im.de) - 0.6).coerceAtLeast(0.0) } } } } }
            }
            Explicacao(tr("Você continua aparecendo e falando, e a foto entra do lado. Dá para mudar o lugar e o tamanho na aba Imagem."))
        }
        DuracaoFoto(tr("Tempo na tela"), m.fim) { v -> pr.trocar(m.id) { it.copy(fim = v) } }
        RotuloPainel(tr("Movimento"))
        PilulasDe(MovimentoFoto.TODOS, m.movimento) { v -> pr.trocar(m.id) { it.copy(movimento = v) }; pr.mostrar(m.id) }
    } else CorteVideo(m) { a, b -> pr.trocar(m.id) { it.copy(inicio = a, fim = b) }; pr.mostrar(m.id) }
    RotuloPainel(tr("Encaixe na tela"))
    Pilulas(
        listOf("auto" to tr("Automático"), "encher" to tr("Preencher"), "inteiro" to tr("Inteiro")), m.enquadrar,
        explicacoes = mapOf(
            "auto" to tr("Preenche a tela quando perde pouco nas bordas. Senão, mostra inteiro com fundo."),
            "encher" to tr("Ocupa a tela toda e corta as sobras."),
            "inteiro" to tr("Aparece por completo, com fundo nas sobras."),
        ),
    ) { v -> pr.trocar(m.id) { it.copy(enquadrar = v) } }
}

@Composable
private fun Acao(icone: ImageVector, nome: String, ligado: Boolean, modifier: Modifier, aoClicar: () -> Unit) {
    val p = LocalPaleta.current
    Column(
        modifier.clip(RoundedCornerShape(12.dp)).background(p.superficie2).clickable(enabled = ligado) { aoClicar() }.padding(vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icone, contentDescription = null, tint = if (ligado) p.texto else p.textoSuave.copy(alpha = 0.4f), modifier = Modifier.size(21.dp))
        Text(nome, color = if (ligado) p.texto else p.textoSuave.copy(alpha = 0.4f), fontSize = 11.sp, maxLines = 1, modifier = Modifier.padding(top = 3.dp))
    }
}

/** O corte só vale quando a pessoa solta: refazer a prévia a cada pontinho travaria. */
@Composable
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
private fun CorteVideo(m: Midia, aoSoltar: (Double, Double) -> Unit) {
    val p = LocalPaleta.current
    var faixa by remember(m.id, m.inicio, m.fim) { mutableStateOf(m.inicio.toFloat()..m.fim.toFloat()) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(tr("Pedaço usado"), color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        Text(tr("{0} a {1}", segundos(faixa.start.toDouble()), segundos(faixa.endInclusive.toDouble())), color = p.textoSuave, fontSize = 14.sp)
    }
    BarraFaixa(
        faixa, { if (it.endInclusive - it.start >= 0.4f) faixa = it }, 0f..(m.dur - 0.04).toFloat().coerceAtLeast(0.5f),
    ) { aoSoltar(faixa.start.toDouble(), faixa.endInclusive.toDouble()) }
}

@Composable
private fun DuracaoFoto(titulo: String, valor: Double, aoSoltar: (Double) -> Unit) {
    val p = LocalPaleta.current
    var v by remember(valor) { mutableFloatStateOf(valor.toFloat()) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(titulo, color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        Text(segundos(v.toDouble()), color = p.textoSuave, fontSize = 14.sp)
    }
    BarraAjuste(v, { v = it }, 0.6f..Midia.FOTO_MAX.toFloat(), aoSoltar = { aoSoltar(Math.round(v * 10) / 10.0) })
}

/** Cada transição desenhada no meio do caminho, com as cenas da própria pessoa. */
@Composable
private fun CartoesTransicao(pr: Projeto, entra: Midia, escolhida: String, comAuto: Boolean, aoEscolher: (String) -> Unit) {
    val i = pr.midias.indexOfFirst { it.id == entra.id }.coerceAtLeast(0)
    val a = pr.midias.getOrNull(i - 1)?.let { UltimosQuadros.MINIATURAS.get(it.id) }
    val b = UltimosQuadros.MINIATURAS.get(entra.id)
    val lista = if (comAuto) TransicoesCena.TODAS.filter { it.id != "misturar" }.map { if (it.id == "auto") Escolha("auto", tr("Igual às outras"), tr("Usa a transição escolhida para todas as cenas.")) else it } else TransicoesCena.TODAS
    CartoesDe(lista, escolhida, 76.dp, 112.dp, aoEscolher) { t ->
        when (t.id) {
            "auto", "misturar" -> Icon(if (t.id == "auto") Icons.Outlined.AutoAwesome else Icons.Outlined.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
            else -> Amostra("tran|${t.id}|${a?.hashCode()}|${b?.hashCode()}") { Amostras.transicao(t.id, a, b) }
        }
    }
}

/** A aba "Cenas": o que vale para todas de uma vez. */
@Composable
fun PainelCenas(pr: Projeto, aoAdicionar: () -> Unit) {
    val p = LocalPaleta.current
    if (pr.midias.size < 2) {
        Text(tr("Junte vários vídeos e fotos num vídeo só. O app põe as transições, dá movimento às fotos e troca de cena no ritmo da música."), color = p.textoSuave, fontSize = 14.sp, lineHeight = 20.sp)
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.superficie2).clickable { aoAdicionar() }.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null, tint = p.roxoTexto, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Text(tr("Adicionar vídeos e fotos"), color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
        return
    }
    RotuloPainel(tr("Transição entre as cenas"))
    CartoesTransicao(pr, pr.midias[1], TransicoesCena.atual(pr.transicaoCenas), comAuto = false) { t ->
        pr.transicaoCenas = t
        pr.midias = pr.midias.map { it.copy(transicao = "auto") }
        pr.mostrar(pr.midias[1].id, 0.9)
    }
    val g = lembrarGavetas()
    if (pr.transicaoCenas != "nenhuma") Gaveta(g, tr("Velocidade da transição"), when (pr.duracaoTransicao) { "rapida" -> tr("Rápida"); "lenta" -> tr("Lenta"); else -> tr("Normal") }) { LinhaSegmentos(tr("Velocidade da transição"), null, listOf("rapida" to tr("Rápida"), "normal" to tr("Normal"), "lenta" to tr("Lenta")), pr.duracaoTransicao) { pr.duracaoTransicao = it } }
    val fotos = pr.midias.filter { it.foto }
    if (fotos.isNotEmpty()) Gaveta(g, tr("Todas as fotos"), segundos(fotos.map { it.fim }.average())) {
        DuracaoFoto(tr("Tempo de todas as fotos"), fotos.map { it.fim }.average()) { v -> pr.midias = pr.midias.map { if (it.foto) it.copy(fim = v) else it } }
        RotuloPainel(tr("Movimento de todas as fotos"))
        PilulasDe(MovimentoFoto.TODOS, fotos.first().movimento.takeIf { m -> fotos.all { it.movimento == m } } ?: "") { v -> pr.midias = pr.midias.map { if (it.foto) it.copy(movimento = v) else it } }
    }
    val videos = pr.midias.filter { !it.foto }
    if (videos.isNotEmpty()) {
        LinhaSwitch(tr("Som dos vídeos"), tr("Desligue para deixar só a música"), videos.any { !it.mudo }) { l -> pr.midias = pr.midias.map { if (it.foto) it else it.copy(mudo = !l) } }
    }
    if (pr.musica) LinhaSwitch(tr("Trocar de cena na batida"), tr("As fotos e os vídeos sem fala mudam junto com a música"), pr.naBatida) { pr.naBatida = it }
}
