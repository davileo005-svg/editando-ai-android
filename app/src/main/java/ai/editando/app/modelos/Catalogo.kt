package ai.editando.app.modelos

import android.content.Context
import android.graphics.Typeface
import ai.editando.app.ui.FontesLegenda
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Catálogo de modelos: vem junto com o app (assets/modelos.json) e é atualizado
 * pela internet (o site do Editando.ai recebe modelos novos a cada 2 dias).
 * Guarda a última versão baixada para funcionar sem internet.
 */
object CatalogoModelos {
    private const val BASE_REMOTA = "https://davileo005-svg.github.io/editando-ai/dados/"

    @Volatile private var atual: LeitorModelos.Catalogo? = null

    private fun pastaCache(ctx: Context) = File(ctx.filesDir, "modelos_cache").apply { mkdirs() }

    /** Junta várias partes (cada uma é um catálogo com uma fatia dos modelos). */
    private fun juntarPartes(textos: List<String>): LeitorModelos.Catalogo? {
        val partes = textos.mapNotNull { try { LeitorModelos.catalogo(it) } catch (_: Exception) { null } }
        if (partes.isEmpty()) return null
        return LeitorModelos.Catalogo(partes.maxOf { it.atualizado }, partes.first().categorias, partes.flatMap { it.modelos })
    }

    /** O que já tem no aparelho (cache baixado ou o do app), sem internet. */
    fun local(ctx: Context): LeitorModelos.Catalogo {
        atual?.let { return it }
        val nomes = try { ctx.assets.list("")?.filter { it.startsWith("modelos_") && it.endsWith(".json") && !it.contains("indice") }?.sorted() ?: emptyList() } catch (_: Exception) { emptyList() }
        val doApp = juntarPartes(nomes.mapNotNull { n -> try { ctx.assets.open(n).bufferedReader().use { it.readText() } } catch (_: Exception) { null } })
            ?: LeitorModelos.Catalogo("", emptyList(), emptyList())
        val arquivos = pastaCache(ctx).listFiles()?.filter { it.name.startsWith("modelos_") && !it.name.contains("indice") }?.sortedBy { it.name } ?: emptyList()
        val cache = juntarPartes(arquivos.mapNotNull { try { it.readText() } catch (_: Exception) { null } })
        val c = juntar(doApp, cache)
        atual = c
        return c
    }

    /** Junta o do app com o baixado: o baixado ganha (é mais novo), e nada some. */
    private fun juntar(a: LeitorModelos.Catalogo, b: LeitorModelos.Catalogo?): LeitorModelos.Catalogo {
        if (b == null || b.modelos.isEmpty()) return a
        val porId = LinkedHashMap<String, Modelo>()
        b.modelos.forEach { porId[it.id] = it }
        a.modelos.forEach { if (it.id !in porId) porId[it.id] = it }
        val cats = LinkedHashMap<String, Txt>()
        (b.categorias + a.categorias).forEach { (id, n) -> if (id !in cats) cats[id] = n }
        return LeitorModelos.Catalogo(maxOf(a.atualizado, b.atualizado), cats.map { it.key to it.value }, porId.values.toList())
    }

    private fun baixar(url: String): String? = try {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 10_000
        c.readTimeout = 20_000
        val t = if (c.responseCode == 200) c.inputStream.bufferedReader().use { it.readText() } else null
        c.disconnect()
        t
    } catch (_: Exception) { null }

    /** Busca a versão nova na internet (rodar fora da tela principal). */
    fun atualizar(ctx: Context): LeitorModelos.Catalogo {
        val marca = "?t=" + System.currentTimeMillis() / 600_000
        val indice = baixar(BASE_REMOTA + "modelos_indice.json" + marca)?.let { try { org.json.JSONObject(it) } catch (_: Exception) { null } }
        if (indice != null) {
            val n = indice.optInt("partes", 0)
            val textos = (1..n).map { baixar(BASE_REMOTA + "modelos_$it.json" + marca) }
            // só troca o cache se baixou todas as partes e elas são válidas
            if (n > 0 && textos.all { it != null } && juntarPartes(textos.filterNotNull())?.modelos?.isNotEmpty() == true) {
                val pasta = pastaCache(ctx)
                pasta.listFiles()?.forEach { it.delete() }
                textos.forEachIndexed { i, t -> File(pasta, "modelos_${i + 1}.json").writeText(t!!) }
                atual = null
            }
        }
        return local(ctx)
    }

    /** Fontes usadas pelos modelos: baixa as que faltam. */
    val FONTES = listOf("montserrat", "anton", "playfair", "caveat", "courier", "inter", "bricolage", "bebas", "instrument")

    fun baixarFontes(ctx: Context) {
        for (f in FONTES) FontesLegenda.baixar(ctx, f)
    }

    fun fonte(id: String?): Typeface {
        if (id == null) return Typeface.DEFAULT_BOLD
        return FontesLegenda.tipo(id) ?: when (id) {
            "playfair", "instrument" -> Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
            "courier" -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            "caveat" -> Typeface.create("cursive", Typeface.BOLD)
            "anton", "bebas" -> Typeface.create("sans-serif-condensed", Typeface.BOLD)
            else -> Typeface.DEFAULT_BOLD
        }
    }
}
