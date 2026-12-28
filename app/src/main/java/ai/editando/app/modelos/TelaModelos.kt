package ai.editando.app.modelos

import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.Log
import android.util.LruCache
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.IconButton
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.editando.app.Idioma
import ai.editando.app.tr
import ai.editando.app.ui.FonteTitulo
import ai.editando.app.ui.LocalPaleta
import ai.editando.app.ui.toque
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Capas dos modelos já desenhadas (memória). */
private val capas = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
    override fun sizeOf(key: String, value: Bitmap) = value.byteCount
}

/** Instante "bonito" para a capa: logo depois do primeiro texto aparecer. */
fun tempoCapa(m: Modelo): Double {
    if (m.capaT >= 0) return m.capaT.coerceIn(0.0, m.duracao - 0.05)
    var melhor = Double.MAX_VALUE
    m.cenas.forEachIndexed { i, c -> c.textos.firstOrNull()?.let { melhor = minOf(melhor, m.inicioDa(i) + it.ini + 0.55) } }
    m.camadas.firstOrNull()?.let { melhor = minOf(melhor, it.ini + 0.55) }
    if (melhor == Double.MAX_VALUE) melhor = (m.cenas.first().dur * 0.6)
    return melhor.coerceIn(0.0, m.duracao - 0.05)
}

fun desenharCapa(ctx: android.content.Context, m: Modelo, largura: Int): Bitmap {
    val (w0, h0) = tamanhoModelo(m.formato, 1080)
    val h = (largura.toFloat() * h0 / w0).toInt()
    val motor = Motor(m, emptyMap(), Idioma.atual, largura, h, CatalogoModelos::fonte)
    val fotos = FotosDemo.doModelo(ctx, m)
    val b = Bitmap.createBitmap(largura, h, Bitmap.Config.ARGB_8888)
    motor.desenharQuadro(Canvas(b), tempoCapa(m)) { g, _, _ -> fotos[g] }
    return b
}

fun formatarUsos(n: Int): String = when {
    n >= 1_000_000 -> String.format(java.util.Locale.getDefault(), "%.1fM", n / 1_000_000f)
    n >= 1_000 -> String.format(java.util.Locale.getDefault(), "%.1fK", n / 1_000f)
    else -> n.toString()
}

fun segundosTexto(s: Double): String { val t = s.toInt().coerceAtLeast(1); return "%02d:%02d".format(t / 60, t % 60) }

@Composable
fun TelaModelos(aoAbrir: (Modelo) -> Unit, aoCriar: (() -> Unit)? = null) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    var catalogo by remember { mutableStateOf(CatalogoModelos.local(ctx)) }
    var fontes by remember { mutableStateOf(CatalogoModelos.FONTES.count { ai.editando.app.ui.FontesLegenda.pronta(it) }) }
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { CatalogoModelos.baixarFontes(ctx) }
        val n = CatalogoModelos.FONTES.count { ai.editando.app.ui.FontesLegenda.pronta(it) }
        // chegou letra nova: refaz as capas com a letra certa
        if (n != fontes) { capas.evictAll(); fontes = n }
        catalogo = withContext(Dispatchers.IO) { CatalogoModelos.atualizar(ctx) }
    }
    var categoria by rememberSaveable { mutableStateOf("para-voce") }
    var busca by rememberSaveable { mutableStateOf("") }
    var buscando by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = buscando) { buscando = false; busca = "" }
    val idioma = Idioma.atual

    val lista = remember(catalogo, categoria, busca) {
        val q = busca.trim().lowercase()
        val base = when {
            q.isNotEmpty() -> catalogo.modelos.filter { m ->
                m.nome.em(idioma).lowercase().contains(q) || m.descricao.em(idioma).lowercase().contains(q) ||
                    m.categorias.any { it.contains(q) } || m.nome.pt.lowercase().contains(q)
            }
            categoria == "para-voce" -> catalogo.modelos.sortedWith(compareByDescending<Modelo> { it.usos })
            categoria == "novos" -> catalogo.modelos.filter { it.novo }
            categoria == "em-alta" -> catalogo.modelos.filter { it.emAlta }
            else -> catalogo.modelos.filter { categoria in it.categorias }
        }
        base
    }

    Column(Modifier.fillMaxSize().background(p.fundo)) {
        // título (ou a busca aberta) e os botões: nada flutua por cima das capas
        Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 20.dp, end = 12.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (buscando) {
                val foco = remember { FocusRequester() }
                LaunchedEffect(Unit) { foco.requestFocus() }
                Row(
                    Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).background(p.superficie).padding(start = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.weight(1f)) {
                        if (busca.isEmpty()) Text(tr("Buscar modelos"), color = p.textoSuave, fontSize = 16.sp, maxLines = 1)
                        BasicTextField(
                            value = busca, onValueChange = { busca = it }, singleLine = true,
                            textStyle = TextStyle(color = p.texto, fontSize = 16.sp), cursorBrush = SolidColor(p.roxo),
                            modifier = Modifier.fillMaxWidth().focusRequester(foco),
                        )
                    }
                    IconButton(onClick = { busca = ""; buscando = false }) { Icon(Icons.Outlined.Close, tr("Fechar"), tint = p.textoSuave) }
                }
            } else {
                Text(tr("Modelos"), color = p.texto, fontSize = 34.sp, fontFamily = FonteTitulo, fontWeight = FontWeight.ExtraBold, maxLines = 1, modifier = Modifier.weight(1f))
                IconButton(onClick = { buscando = true }) { Icon(Icons.Outlined.Search, tr("Buscar modelos"), tint = p.texto) }
            }
            if (aoCriar != null) Row(
                Modifier.padding(start = 6.dp).heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).border(1.dp, p.bordaCampo, RoundedCornerShape(12.dp))
                    .toque { aoCriar() }.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Add, null, tint = p.texto, modifier = Modifier.size(20.dp))
                Text(tr("Criar"), color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.padding(start = 6.dp))
            }
        }
        // categorias
        val cats = listOf("para-voce" to Txt("Para você", "For you", "Para ti", "Pour toi"), "em-alta" to Txt("Em alta", "Trending", "Tendencia", "Tendances"), "novos" to Txt("Novos", "New", "Nuevos", "Nouveaux")) +
            catalogo.categorias.filter { it.first !in setOf("para-voce", "em-alta", "novos") }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp).selectableGroup()) {
            cats.forEach { (id, nome) ->
                val ativo = id == categoria && busca.isEmpty()
                Box(
                    Modifier.heightIn(min = 48.dp).selectable(selected = ativo, role = Role.Tab) { categoria = id; busca = ""; buscando = false }.padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(nome.em(idioma), color = if (ativo) p.texto else p.textoSuave, fontSize = 16.sp, fontWeight = if (ativo) FontWeight.ExtraBold else FontWeight.Medium, maxLines = 1)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        if (lista.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(if (busca.isNotEmpty()) tr("Nenhum modelo com esse nome.") else tr("Carregando modelos..."), color = p.textoSuave)
            }
        } else {
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(2),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalItemSpacing = 16.dp,
                modifier = Modifier.fillMaxSize(),
            ) {
                items(lista, key = { it.id }) { m -> CartaoModelo(m, idioma, fontes) { aoAbrir(m) } }
            }
        }
    }
}

/** A capa do modelo, desenhada fora da tela principal e guardada na memória. Nula enquanto não fica pronta. */
@Composable
private fun capaDoModelo(m: Modelo, idioma: String, fontes: Int): Bitmap? {
    val ctx = LocalContext.current
    val capa by produceState<Bitmap?>(capas.get(m.id + idioma), m.id, idioma, fontes) {
        if (value == null || capas.get(m.id + idioma) == null) value = withContext(Dispatchers.IO) {
            try {
                desenharCapa(ctx, m, 400).also { if (FotosDemo.doModelo(ctx, m).size == m.midias) capas.put(m.id + idioma, it) }
            } catch (e: Exception) {
                Log.w("Modelos", "não desenhei a capa de ${m.id}", e)
                null
            }
        }
    }
    return capa
}

/** As cores do modelo, atrás da capa. */
private fun fundoDaCapa(m: Modelo) = Brush.linearGradient(m.cores.take(2).map { Color(it) }.let { if (it.size < 2) it + it else it })

/** A mesma capa da tela Modelos, para mostrar em outros lugares. O tamanho (em pé) vem de fora; corta sem esticar. */
@Composable
fun PreviaDoModelo(m: Modelo, modifier: Modifier = Modifier) {
    val capa = capaDoModelo(m, Idioma.atual, 0)
    Box(modifier.background(fundoDaCapa(m))) {
        capa?.let { Image(it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
    }
}

@Composable
private fun CartaoModelo(m: Modelo, idioma: String, fontes: Int, aoClicar: () -> Unit) {
    val p = LocalPaleta.current
    val capa = capaDoModelo(m, idioma, fontes)
    val (w0, h0) = tamanhoModelo(m.formato, 1080)
    val alfa by animateFloatAsState(if (capa != null) 1f else 0f, label = "capa")
    Column(Modifier.fillMaxWidth().toque { aoClicar() }) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(w0.toFloat() / h0).clip(RoundedCornerShape(6.dp))
                .background(fundoDaCapa(m)),
        ) {
            capa?.let { Image(it.asImageBitmap(), m.nome.em(idioma), contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(), alpha = alfa) }
        }
        Text(m.nome.em(idioma), color = p.texto, fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp))
        // sem número de "usos" inventado: só o que é verdade (o que escolher e quanto dura)
        val detalhe = listOfNotNull(
            if (m.emAlta) tr("Em alta") else if (m.novo) tr("Novo") else null,
            quantasMidias(m), tempoDoModelo(m),
        ).joinToString(" · ")
        Text(detalhe, color = p.textoSuave, fontSize = 13.sp, lineHeight = 17.sp)
    }
}

internal fun tempoDoModelo(m: Modelo): String = m.duracao.toInt().coerceAtLeast(1).let { "%d:%02d".format(it / 60, it % 60) }

/** O que a pessoa precisa escolher para usar o modelo, em palavras: "1 foto", "7 fotos ou vídeos". */
internal fun quantasMidias(m: Modelo): String {
    val tipos = m.grupos.map { g -> m.cenas.filter { g in it.grupos }.let { cs -> if (cs.any { it.colagem }) "foto" else cs.first().tipo } }
    val n = tipos.size
    return when {
        tipos.all { it == "foto" } -> if (n == 1) tr("1 foto") else tr("{0} fotos", n)
        tipos.all { it == "video" } -> if (n == 1) tr("1 vídeo") else tr("{0} vídeos", n)
        else -> if (n == 1) tr("1 foto ou vídeo") else tr("{0} fotos ou vídeos", n)
    }
}
