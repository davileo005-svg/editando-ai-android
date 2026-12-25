package ai.editando.app.modelos

import android.graphics.Bitmap
import android.graphics.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Whatshot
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
    val motor = Motor(m, emptyMap(), Idioma.atual, largura, h) { CatalogoModelos.fonte(it) }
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
fun TelaModelos(aoAbrir: (Modelo) -> Unit) {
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
        // título + busca
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Modelos"), color = p.texto, fontSize = 28.sp, fontFamily = FonteTitulo, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            if (catalogo.modelos.isNotEmpty()) {
                Text(tr("{0} modelos", catalogo.modelos.size), color = p.textoSuave, fontSize = 13.sp)
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(50)).background(p.superficie).border(1.dp, p.borda, RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Search, null, tint = p.textoSuave, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                if (busca.isEmpty()) Text(tr("Buscar modelos (ex.: aniversário, namoro)"), color = p.textoSuave, fontSize = 15.sp, maxLines = 1)
                BasicTextField(
                    value = busca, onValueChange = { busca = it }, singleLine = true,
                    textStyle = TextStyle(color = p.texto, fontSize = 15.sp), cursorBrush = SolidColor(p.roxo),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (busca.isNotEmpty()) Icon(Icons.Outlined.Close, tr("Limpar"), tint = p.textoSuave, modifier = Modifier.size(20.dp).toque { busca = "" })
        }
        // categorias
        val cats = listOf("para-voce" to Txt("Para você", "For you", "Para ti", "Pour toi"), "em-alta" to Txt("Em alta", "Trending", "Tendencia", "Tendances"), "novos" to Txt("Novos", "New", "Nuevos", "Nouveaux")) +
            catalogo.categorias.filter { it.first !in setOf("para-voce", "em-alta", "novos") }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            cats.forEach { (id, nome) ->
                val ativo = id == categoria && busca.isEmpty()
                Text(
                    nome.em(idioma),
                    color = if (ativo) p.fundo else p.texto,
                    fontSize = 14.sp,
                    fontWeight = if (ativo) FontWeight.Bold else FontWeight.Medium,
                    modifier = Modifier.clip(RoundedCornerShape(50))
                        .background(if (ativo) p.texto else p.superficie)
                        .border(1.dp, if (ativo) p.texto else p.borda, RoundedCornerShape(50))
                        .toque { categoria = id; busca = "" }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )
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
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalItemSpacing = 14.dp,
                modifier = Modifier.fillMaxSize(),
            ) {
                items(lista, key = { it.id }) { m -> CartaoModelo(m, idioma, fontes) { aoAbrir(m) } }
            }
        }
    }
}

@Composable
private fun CartaoModelo(m: Modelo, idioma: String, fontes: Int, aoClicar: () -> Unit) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    val capa by produceState<Bitmap?>(capas.get(m.id + idioma), m.id, idioma, fontes) {
        if (value == null || capas.get(m.id + idioma) == null) value = withContext(Dispatchers.IO) {
            try { desenharCapa(ctx, m, 400).also { if (FotosDemo.doModelo(ctx, m).size == m.midias) capas.put(m.id + idioma, it) } } catch (_: Exception) { null }
        }
    }
    val (w0, h0) = tamanhoModelo(m.formato, 1080)
    val alfa by animateFloatAsState(if (capa != null) 1f else 0f, label = "capa")
    Column(Modifier.fillMaxWidth().toque { aoClicar() }) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(w0.toFloat() / h0).clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(m.cores.take(2).map { Color(it) }.let { if (it.size < 2) it + it else it })),
        ) {
            capa?.let { Image(it.asImageBitmap(), m.nome.em(idioma), contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(), alpha = alfa) }
            // selos
            Row(Modifier.align(Alignment.TopStart).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (m.emAlta) Selo(tr("Em alta"), Color(0xFFFF3D6E), Icons.Outlined.Whatshot)
                else if (m.novo) Selo(tr("Novo"), Color(0xFF00C2FF), null)
            }
            Row(
                Modifier.align(Alignment.BottomStart).fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0x99000000))))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // sem número de "usos" inventado: só o que é verdade (duração e quantas mídias)
                Icon(Icons.Outlined.ContentCut, null, tint = Color.White, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(3.dp))
                Text(tr("{0} mídias", m.midias), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                Text(segundosTexto(m.duracao), color = Color.White, fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(m.nome.em(idioma), color = p.texto, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun Selo(texto: String, cor: Color, icone: androidx.compose.ui.graphics.vector.ImageVector?) {
    Row(
        Modifier.clip(RoundedCornerShape(6.dp)).background(cor).padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icone != null) { Icon(icone, null, tint = Color.White, modifier = Modifier.size(11.dp)); Spacer(Modifier.width(2.dp)) }
        Text(texto, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}
