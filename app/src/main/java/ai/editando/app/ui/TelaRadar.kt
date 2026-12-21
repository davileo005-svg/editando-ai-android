package ai.editando.app.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.editando.app.Idioma
import ai.editando.app.modelos.CatalogoModelos
import ai.editando.app.modelos.Modelo
import ai.editando.app.modelos.Txt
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

@Composable
fun TelaRadar(aoVoltar: () -> Unit, aoAbrirModelo: (Modelo) -> Unit) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    BackHandler { aoVoltar() }
    var json by remember { mutableStateOf(DadosRemotos.local(ctx, "trends.json")) }
    LaunchedEffect(Unit) { json = withContext(Dispatchers.IO) { DadosRemotos.atualizar(ctx, "trends.json") } }
    var plataforma by remember { mutableStateOf("todas") }
    val trends = remember(json) {
        val a = json?.optJSONArray("trends") ?: return@remember emptyList<Trend>()
        (0 until a.length()).mapNotNull { i ->
            try {
                val o = a.getJSONObject(i)
                Trend(
                    o.getString("id"), txt(o, "titulo"), o.optString("plataforma", "tiktok"), o.optString("tipo", "formato"),
                    txt(o, "resumo"), txt(o, "comoFazer"),
                    o.optJSONArray("hashtags")?.let { h -> (0 until h.length()).map { h.getString(it) } } ?: emptyList(),
                    o.optString("crescimento", "subindo"), o.optString("link").takeIf { it.startsWith("https://") }, o.optString("modelo").takeIf { it.isNotEmpty() },
                )
            } catch (_: Exception) { null }
        }
    }
    val modelos = remember { CatalogoModelos.local(ctx).modelos.associateBy { it.id } }
    val lista = trends.filter { plataforma == "todas" || it.plataforma == plataforma }

    Column(Modifier.fillMaxSize().background(p.fundo).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = aoVoltar) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, tr("Voltar"), tint = p.texto) }
            Column(Modifier.weight(1f)) {
                Text(tr("Radar de trends"), color = p.texto, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                json?.optString("atualizado")?.takeIf { it.isNotEmpty() }?.let {
                    Text(tr("Atualizado em {0} · novo a cada 2 dias", it.split("-").reversed().joinToString("/")), color = p.textoSuave, fontSize = 12.sp)
                }
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PLATAFORMAS.forEach { (id, nome) ->
                val ativo = id == plataforma
                Text(
                    if (id == "todas") tr(nome) else nome, color = if (ativo) p.fundo else p.texto, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(if (ativo) p.texto else p.superficie)
                        .border(1.dp, if (ativo) p.texto else p.borda, RoundedCornerShape(50)).toque { plataforma = id }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }
        if (lista.isEmpty()) {
            Text(tr("Ainda sem trends para essa rede. Volte daqui a pouco."), color = p.textoSuave, modifier = Modifier.padding(20.dp))
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(lista, key = { it.id }) { t -> CartaoTrend(t, modelos[t.modelo ?: ""], aoAbrirModelo) }
            item {
                Text(
                    tr("As trends são pesquisadas no TikTok, Instagram, YouTube Shorts e Kwai. Use o som original direto no app da rede na hora de postar."),
                    color = p.textoSuave, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun CartaoTrend(t: Trend, modelo: Modelo?, aoAbrirModelo: (Modelo) -> Unit) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    val corRede = when (t.plataforma) { "tiktok" -> Color(0xFF25F4EE); "instagram" -> Color(0xFFE1306C); "shorts" -> Color(0xFFFF0033); "kwai" -> Color(0xFFFF7A00); else -> p.roxo }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.superficie).border(1.dp, p.borda, RoundedCornerShape(18.dp)).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(PLATAFORMAS.firstOrNull { it.first == t.plataforma }?.second ?: t.plataforma, color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(corRede).padding(horizontal = 7.dp, vertical = 2.dp))
            Spacer(Modifier.width(6.dp))
            Text(tipoTrend(t.tipo), color = p.textoSuave, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Icon(Icons.Outlined.TrendingUp, null, tint = if (t.crescimento == "subindo") p.verde else p.textoSuave, modifier = Modifier.size(16.dp))
            Text(" " + when (t.crescimento) { "subindo" -> tr("subindo"); "no-pico" -> tr("no pico"); else -> tr("estável") }, color = p.textoSuave, fontSize = 12.sp)
        }
        Text(t.titulo, color = p.texto, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
        if (t.resumo.isNotBlank()) Text(t.resumo, color = p.texto, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 4.dp))
        if (t.comoFazer.isNotBlank()) {
            Text(tr("Como fazer"), color = p.roxoTexto, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp))
            Text(t.comoFazer, color = p.texto, fontSize = 14.sp, lineHeight = 20.sp)
        }
        if (t.hashtags.isNotEmpty()) Text(t.hashtags.joinToString("  "), color = p.textoSuave, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (modelo != null) {
                Row(
                    Modifier.clip(RoundedCornerShape(50)).background(p.destaque).toque { aoAbrirModelo(modelo) }.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.AutoAwesome, null, tint = p.sobreDestaque, modifier = Modifier.size(16.dp))
                    Text(" " + tr("Fazer com modelo"), color = p.sobreDestaque, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
            t.link?.let { l ->
                Text(tr("Ver exemplos"), color = p.roxoTexto, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(RoundedCornerShape(50)).border(1.dp, p.borda, RoundedCornerShape(50)).toque { abrirLink(ctx, l) }.padding(horizontal = 14.dp, vertical = 8.dp))
            }
        }
    }
}

private fun tipoTrend(t: String) = when (t) {
    "som" -> tr("Som em alta"); "formato" -> tr("Formato"); "desafio" -> tr("Desafio"); "hashtag" -> tr("Hashtag"); "tema" -> tr("Tema"); else -> t
}
