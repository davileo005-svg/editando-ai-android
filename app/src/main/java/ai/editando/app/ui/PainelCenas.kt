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
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(p.roxo)
                .clickable(enabled = !fazendo) {
                    fazendo = true
                    escopo.launch {
                        try { EdicaoAutomatica.editar(ctx, pr, video, palavras, outra = pr.resumoAutomatico.isNotEmpty(), aoAndar = {}) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Throwable) {}
                        fazendo = false
                        EstadoPrevia.irPara = 0.0
                    }
                }
                .padding(horizontal = 16.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (fazendo) CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
            else Icon(if (pr.resumoAutomatico.isEmpty()) Icons.Outlined.AutoAwesome else Icons.Outlined.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(9.dp))
            Text(
                if (fazendo) tr("Editando…") else if (pr.resumoAutomatico.isEmpty()) tr("Editar tudo pra mim") else tr("Fazer outra versão"),
                color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold,
            )
        }
        if (pr.resumoAutomatico.isNotEmpty()) Text(pr.resumoAutomatico, color = p.textoSuave, fontSize = 14.sp, lineHeight = 19.sp, modifier = Modifier.padding(top = 10.dp))
    }
}

/** As cenas em fila, como na linha do tempo: toque para ajustar, segure e arraste para trocar a ordem. */
@Composable
fun FaixaCenas(pr: Projeto, aoAjustar: (Int, Ferramenta) -> Unit, aoAdicionar: () -> Unit) {
    if (pr.midias.isEmpty()) return
    val p = LocalPaleta.current
    var cena by remember { mutableStateOf<Int?>(null) }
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
                                .clickable { cena = null; troca = if (sel) null else m.id; if (!sel) pr.mostrar(m.id, 0.9) },
                            contentAlignment = Alignment.Center,
                        ) {
                            val seco = m.transicao == "nenhuma" || (m.transicao == "auto" && pr.transicaoCenas == "nenhuma")
                            if (seco) Box(Modifier.width(2.dp).height(14.dp).background(if (sel) Color.White else p.textoSuave))
                            else Icon(Icons.Outlined.SwapHoriz, contentDescription = tr("Transição"), tint = if (sel) Color.White else p.texto, modifier = Modifier.size(18.dp))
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
                            .clickable { troca = null; cena = if (sel) null else m.id; if (!sel) pr.mostrar(m.id) },
                    ) {
                        MiniaturaDe(m)
                        Text(
                            segundos(m.usado), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.align(Alignment.BottomStart).padding(4.dp).background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(5.dp)).padding(horizontal = 4.dp, vertical = 1.dp),
                        )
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
        pr.midias.firstOrNull { it.id == cena }?.let { m -> Cartao(tr("Cena {0}", pr.midias.indexOf(m) + 1), { cena = null }) { EditorCena(pr, m, aoAjustar) { cena = null } } }
        pr.midias.firstOrNull { it.id == troca }?.let { m ->
            val i = pr.midias.indexOf(m)
            if (i > 0) Cartao(tr("Da cena {0} para a {1}", i, i + 1), { troca = null }) {
                CartoesTransicao(pr, m, m.transicao, comAuto = true) { t -> pr.trocar(m.id) { it.copy(transicao = t) }; pr.mostrar(m.id, 0.9) }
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

@Composable
private fun EditorCena(pr: Projeto, m: Midia, aoAjustar: (Int, Ferramenta) -> Unit, aoApagar: () -> Unit) {
    val i = pr.midias.indexOfFirst { it.id == m.id }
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
        DuracaoFoto(tr("Tempo na tela"), m.fim) { v -> pr.trocar(m.id) { it.copy(fim = v) } }
        RotuloPainel(tr("Movimento"))
        PilulasDe(MovimentoFoto.TODOS, m.movimento) { v -> pr.trocar(m.id) { it.copy(movimento = v) }; pr.mostrar(m.id) }
    } else CorteVideo(m) { a, b -> pr.trocar(m.id) { it.copy(inicio = a, fim = b) }; pr.mostrar(m.id) }
    if (!m.foto && pr.midias.count { !it.foto } > 1) {
        val l = pr.legendaDe(m)
        LinhaSwitch(tr("Legenda neste vídeo"), null, l.legendas) { v -> pr.mudarLegenda(m.id) { it.copy(legendas = v) } }
        if (l.legendas) AvisoSemFala(pr, m)
    }
    if (pr.midias.size > 1) {
        val so = if (m.foto) listOf(Ferramenta.Cor) else listOf(Ferramenta.Legendas, Ferramenta.Cor, Ferramenta.Zoom, Ferramenta.Velocidade)
        RotuloPainel(if (m.foto) tr("Mudar só nesta foto") else tr("Mudar só neste vídeo"))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) { so.forEach { f -> BotaoPainel(f.rotulo) { aoAjustar(m.id, f) } } }
    }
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
    RangeSlider(
        value = faixa,
        onValueChange = { if (it.endInclusive - it.start >= 0.4f) faixa = it },
        onValueChangeFinished = { aoSoltar(faixa.start.toDouble(), faixa.endInclusive.toDouble()) },
        valueRange = 0f..(m.dur - 0.04).toFloat().coerceAtLeast(0.5f),
        colors = SliderDefaults.colors(thumbColor = p.roxo, activeTrackColor = p.roxo, inactiveTrackColor = p.borda),
    )
}

@Composable
private fun DuracaoFoto(titulo: String, valor: Double, aoSoltar: (Double) -> Unit) {
    val p = LocalPaleta.current
    var v by remember(valor) { mutableFloatStateOf(valor.toFloat()) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(titulo, color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        Text(segundos(v.toDouble()), color = p.textoSuave, fontSize = 14.sp)
    }
    Slider(
        value = v, onValueChange = { v = it }, onValueChangeFinished = { aoSoltar(Math.round(v * 10) / 10.0) }, valueRange = 0.6f..Midia.FOTO_MAX.toFloat(),
        colors = SliderDefaults.colors(thumbColor = p.roxo, activeTrackColor = p.roxo, inactiveTrackColor = p.borda),
    )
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
    CartoesTransicao(pr, pr.midias[1], pr.transicaoCenas, comAuto = false) { t ->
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
