package ai.editando.app.ui

import android.content.Context
import android.util.Log
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.editando.app.Idioma
import ai.editando.app.modelos.CatalogoModelos
import ai.editando.app.modelos.Modelo
import ai.editando.app.modelos.Txt
import ai.editando.app.modelos.desenharCapa
import ai.editando.app.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Dados que mudam sem atualizar o app (trends, dicas): vêm junto no app (assets)
 * e são atualizados pelo site a cada 2 dias. Guarda a última versão baixada.
 */
object DadosRemotos {
    private const val BASE = "https://davileo005-svg.github.io/editando-ai/dados/"

    fun local(ctx: Context, nome: String): JSONObject? {
        val cache = File(ctx.filesDir, "dados_$nome")
        val doCache = try { if (cache.exists()) JSONObject(cache.readText()) else null } catch (_: Exception) { null }
        val doApp = try { JSONObject(ctx.assets.open(nome).bufferedReader().use { it.readText() }) } catch (_: Exception) { null }
        // fica com o mais novo
        return listOfNotNull(doCache, doApp).maxByOrNull { it.optString("atualizado", "") }
    }

    fun atualizar(ctx: Context, nome: String): JSONObject? {
        try {
            val c = URL(BASE + nome + "?t=" + System.currentTimeMillis() / 600_000).openConnection() as HttpURLConnection
            c.connectTimeout = 10_000; c.readTimeout = 20_000
            if (c.responseCode == 200) {
                val t = c.inputStream.bufferedReader().use { it.readText() }
                JSONObject(t) // confere se é JSON válido antes de guardar
                File(ctx.filesDir, "dados_$nome").writeText(t)
            }
            c.disconnect()
        } catch (_: Exception) {
        }
        return local(ctx, nome)
    }
}

private fun txt(o: JSONObject, k: String): String = Txt.de(o.opt(k))?.em(Idioma.atual) ?: ""

// ------------------------------------------------------------------ radar de trends

data class Trend(
    val id: String, val titulo: String, val plataforma: String, val tipo: String, val resumo: String,
    val comoFazer: String, val hashtags: List<String>, val crescimento: String, val link: String?, val modelo: String?,
)

private val PLATAFORMAS = listOf("todas" to "Todas", "tiktok" to "TikTok", "instagram" to "Instagram", "shorts" to "YouTube Shorts", "kwai" to "Kwai")

/** As trends do arquivo, já no idioma do app (o que vier quebrado fica de fora). */
fun lerTrends(json: JSONObject?): List<Trend> {
    val a = json?.optJSONArray("trends") ?: return emptyList()
    return (0 until a.length()).mapNotNull { i ->
        try {
            val o = a.getJSONObject(i)
            Trend(
                o.getString("id"), txt(o, "titulo"), o.optString("plataforma", "tiktok"), o.optString("tipo", "formato"),
                txt(o, "resumo"), txt(o, "comoFazer"),
                o.optJSONArray("hashtags")?.let { h -> (0 until h.length()).map { h.getString(it) } } ?: emptyList(),
                o.optString("crescimento", "subindo"), o.optString("link").takeIf { it.startsWith("https://") }, o.optString("modelo").takeIf { it.isNotEmpty() },
            )
        } catch (e: Exception) {
            Log.w("Radar", "trend ilegível", e)
            null
        }
    }
}

fun nomeDaPlataforma(id: String) = PLATAFORMAS.firstOrNull { it.first == id }?.second ?: id

@Composable
fun TelaRadar(aoVoltar: () -> Unit, aoAbrirModelo: (Modelo) -> Unit) {
    val ctx = LocalContext.current
    var json by remember { mutableStateOf(DadosRemotos.local(ctx, "trends.json")) }
    LaunchedEffect(Unit) { json = withContext(Dispatchers.IO) { DadosRemotos.atualizar(ctx, "trends.json") } }
    val trends = remember(json) { lerTrends(json) }
    ConteudoRadar(trends, json?.optString("atualizado").orEmpty(), aoVoltar, aoAbrirModelo, aoVerExemplos = { abrirLink(ctx, it) })
}

/** O Radar desenhado: recebe as trends prontas (a Vitrine passa as que vêm no app). */
@Composable
fun ConteudoRadar(
    trends: List<Trend>,
    atualizado: String,
    aoVoltar: () -> Unit,
    aoAbrirModelo: (Modelo) -> Unit,
    aoVerExemplos: (String) -> Unit,
) {
    val p = LocalPaleta.current
    var plataforma by rememberSaveable { mutableStateOf("todas") }
    // a trend com os detalhes abertos (no destaque, o "Como fazer")
    var aberta by rememberSaveable { mutableStateOf("") }
    val lista = trends.filter { plataforma == "todas" || it.plataforma == plataforma }
    val rolagem = rememberLazyListState()
    LaunchedEffect(plataforma) { rolagem.scrollToItem(0) }

    MoldeFerramenta(aoVoltar, rolar = false) {
        LazyColumn(Modifier.fillMaxSize(), state = rolagem) {
            item("titulo") { TituloGrande(tr("O que tá bombando")) }
            item("redes") {
                // tela estreita ou letra grande: a fileira rola de lado, e a borda apagada mostra que tem mais
                val lado = rememberScrollState()
                Box(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(lado).padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        PLATAFORMAS.forEach { (id, nome) ->
                            val ativo = id == plataforma
                            Box(
                                Modifier.heightIn(min = 48.dp).widthIn(min = 48.dp).clip(RoundedCornerShape(8.dp))
                                    .selectable(selected = ativo, role = Role.Tab) { plataforma = id; aberta = "" }
                                    .padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    if (id == "todas") tr(nome) else if (id == "shorts") "Shorts" else nome,
                                    color = if (ativo) p.texto else p.textoSuave, fontSize = 16.sp, fontWeight = if (ativo) FontWeight.Bold else FontWeight.Medium,
                                )
                            }
                        }
                    }
                    if (lado.canScrollForward) Box(
                        Modifier.align(Alignment.CenterEnd).width(48.dp).height(48.dp)
                            .background(Brush.horizontalGradient(listOf(Color.Transparent, p.fundo, p.fundo))),
                        contentAlignment = Alignment.CenterEnd,
                    ) { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = p.textoSuave) }
                }
            }
            if (lista.isEmpty()) item("vazio") {
                Text(
                    tr("Ainda sem trends para essa rede. Volte daqui a pouco."), color = p.textoSuave, fontSize = 17.sp, lineHeight = 25.sp,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = 40.dp, vertical = 48.dp),
                )
            }
            itemsIndexed(lista, key = { _, t -> t.id }) { i, t ->
                val alternar = { aberta = if (aberta == t.id) "" else t.id }
                if (i == 0) DestaqueTrend(t, plataforma == "todas", aberta == t.id, alternar, aoAbrirModelo, aoVerExemplos)
                else LinhaTrend(t, plataforma == "todas", aberta == t.id, alternar, aoAbrirModelo, aoVerExemplos)
            }
            item("rodape") {
                Column(Modifier.padding(top = 20.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (atualizado.isNotEmpty()) Nota(tr("Atualizado em {0} · novo a cada 2 dias", atualizado.split("-").reversed().joinToString("/")))
                    Nota(tr("As trends são pesquisadas no TikTok, Instagram, YouTube Shorts e Kwai. Use o som original direto no app da rede na hora de postar."))
                }
            }
        }
    }
}

/** As capas dos modelos já desenhadas (rolar a lista não desenha de novo). */
private val capasDoRadar = object : LruCache<String, ImageBitmap>(8 * 1024 * 1024) {
    override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
}

private class ModeloDaTrend(val modelo: Modelo?, val capa: ImageBitmap?)

/** O modelo da trend e a capa dele, lidos fora da tela principal. */
@Composable
private fun modeloDaTrend(t: Trend): ModeloDaTrend {
    val ctx = LocalContext.current.applicationContext
    val idioma = Idioma.atual
    val lado = with(LocalDensity.current) { 104.dp.roundToPx() }
    val achado by produceState(ModeloDaTrend(null, null), t.modelo, idioma) {
        value = withContext(Dispatchers.Default) {
            val m = CatalogoModelos.porId(ctx, t.modelo) ?: return@withContext ModeloDaTrend(null, null)
            val chave = m.id + idioma
            val capa = capasDoRadar.get(chave) ?: try {
                desenharCapa(ctx, m, lado).asImageBitmap().also { capasDoRadar.put(chave, it) }
            } catch (e: Exception) {
                Log.w("Radar", "não desenhei a capa da trend", e)
                null
            }
            ModeloDaTrend(m, capa)
        }
    }
    return achado
}

@Composable
private fun CapaTrend(capa: ImageBitmap?, modifier: Modifier, fundo: Color, cor: Color) {
    Box(modifier.clip(RoundedCornerShape(4.dp)).background(fundo), contentAlignment = Alignment.Center) {
        if (capa != null) Image(capa, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        else Icon(Icons.AutoMirrored.Outlined.TrendingUp, null, tint = cor)
    }
}

private fun situacao(t: Trend, comRede: Boolean): String {
    val como = when (t.crescimento) { "subindo" -> tr("Subindo"); "no-pico" -> tr("No pico"); else -> tr("Estável") }
    return if (comRede) nomeDaPlataforma(t.plataforma) + " · " + como else como
}

/** A primeira trend da lista, em destaque. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DestaqueTrend(
    t: Trend, comRede: Boolean, aberta: Boolean, aoAlternar: () -> Unit,
    aoAbrirModelo: (Modelo) -> Unit, aoVerExemplos: (String) -> Unit,
) {
    val achado = modeloDaTrend(t)
    Column(Modifier.fillMaxWidth().padding(top = 8.dp).background(LilasMarca).padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            CapaTrend(achado.capa, Modifier.width(104.dp).height(150.dp), TintaNoLilas.copy(alpha = 0.12f), TintaNoLilas)
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Outlined.TrendingUp, null, tint = TintaNoLilas, modifier = Modifier.size(20.dp))
                    Text(situacao(t, comRede), color = TintaNoLilas, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 6.dp))
                }
                Text(t.titulo, color = TintaNoLilas, fontSize = 27.sp, lineHeight = 29.sp, fontFamily = FonteSecao, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 6.dp))
                if (t.resumo.isNotBlank()) Text(t.resumo, color = TintaNoLilas, fontSize = 15.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 8.dp))
            }
        }
        // uma ação principal só: fazer o meu (sem modelo, ver exemplos); o resto é link
        val modelo = achado.modelo
        val link = t.link
        if (modelo != null || link != null) Box(
            Modifier.padding(top = 16.dp).fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(12.dp)).background(TintaNoLilas)
                .clickable(role = Role.Button) { if (modelo != null) aoAbrirModelo(modelo) else aoVerExemplos(link!!) }.padding(8.dp),
            contentAlignment = Alignment.Center,
        ) { Text(if (modelo != null) tr("Fazer o meu") else tr("Ver exemplos"), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) }
        val temDetalhes = t.comoFazer.isNotBlank() || t.hashtags.isNotEmpty()
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            if (modelo != null && link != null) LinkSublinhado(tr("Ver exemplos"), cor = TintaNoLilas) { aoVerExemplos(link) }
            if (temDetalhes) LinkSublinhado(if (aberta) tr("Esconder") else tr("Como fazer"), cor = TintaNoLilas, aoClicar = aoAlternar)
        }
        if (temDetalhes && aberta) Detalhes(t, TintaNoLilas, TintaNoLilas, Modifier.padding(bottom = 12.dp))
    }
}

@Composable
private fun Detalhes(t: Trend, cor: Color, fraca: Color, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(tipoTrend(t.tipo), color = fraca, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        if (t.comoFazer.isNotBlank()) Text(t.comoFazer, color = cor, fontSize = 15.sp, lineHeight = 21.sp)
        if (t.hashtags.isNotEmpty()) Text(t.hashtags.joinToString("  "), color = fraca, fontSize = 14.sp, lineHeight = 19.sp)
    }
}

/** As outras trends: uma linha cada; tocar abre o resumo, o como fazer e os botões. */
@Composable
private fun LinhaTrend(
    t: Trend, comRede: Boolean, aberta: Boolean, aoAlternar: () -> Unit,
    aoAbrirModelo: (Modelo) -> Unit, aoVerExemplos: (String) -> Unit,
) {
    val p = LocalPaleta.current
    val achado = modeloDaTrend(t)
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        Row(
            Modifier.fillMaxWidth().clickable(onClickLabel = if (aberta) tr("Esconder") else tr("Ver detalhes"), onClick = aoAlternar).padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            CapaTrend(achado.capa, Modifier.width(54.dp).height(70.dp), p.superficie, p.textoSuave)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(t.titulo, color = p.texto, fontSize = 18.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold)
                Text(situacao(t, comRede), color = p.textoSuave, fontSize = 14.sp)
            }
            Icon(if (aberta) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null, tint = p.textoSuave)
        }
        if (aberta) Column(Modifier.padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (t.resumo.isNotBlank()) Text(t.resumo, color = p.texto, fontSize = 15.sp, lineHeight = 21.sp)
            Detalhes(t, p.texto, p.textoSuave)
            achado.modelo?.let { m -> BotaoAcao(tr("Fazer o meu")) { aoAbrirModelo(m) } }
            t.link?.let { l -> BotaoSegundo(tr("Ver exemplos")) { aoVerExemplos(l) } }
        }
        Linha()
    }
}

private fun tipoTrend(t: String) = when (t) {
    "som" -> tr("Som em alta"); "formato" -> tr("Formato"); "desafio" -> tr("Desafio"); "hashtag" -> tr("Hashtag"); "tema" -> tr("Tema"); else -> t
}
