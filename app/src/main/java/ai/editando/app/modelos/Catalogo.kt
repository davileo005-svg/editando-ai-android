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
    private const val BASE_REMOTA = "https://davileo005-svg.github.io/editando-ai/dados/v2/"

    @Volatile private var atual: LeitorModelos.Catalogo? = null

    private fun pastaCache(ctx: Context) = File(ctx.filesDir, "modelos_cache_v2").apply { mkdirs() }

    /** Junta várias partes (cada uma é um catálogo com uma fatia dos modelos). */
    private fun juntarPartes(textos: List<String>): LeitorModelos.Catalogo? {
        val partes = textos.mapNotNull { try { LeitorModelos.catalogo(it) } catch (_: Exception) { null } }
        if (partes.isEmpty()) return null
        return LeitorModelos.Catalogo(partes.maxOf { it.atualizado }, partes.first().categorias, partes.flatMap { it.modelos }, partes.fold(emptyMap()) { m, x -> m + x.apelidos })
    }

    /** O que já tem no aparelho (cache baixado ou o do app), sem internet. */
    fun local(ctx: Context): LeitorModelos.Catalogo {
        atual?.let { return it }
        val nomes = try { ctx.assets.list("")?.filter { it.startsWith("modelos2_") && it.endsWith(".json") }?.sorted() ?: emptyList() } catch (_: Exception) { emptyList() }
        val doApp = juntarPartes(nomes.mapNotNull { n -> try { ctx.assets.open(n).bufferedReader().use { it.readText() } } catch (_: Exception) { null } })
            ?: LeitorModelos.Catalogo("", emptyList(), emptyList())
        val arquivos = pastaCache(ctx).listFiles()?.filter { it.name.startsWith("modelos_") && !it.name.contains("indice") }?.sortedBy { it.name } ?: emptyList()
        val cache = juntarPartes(arquivos.mapNotNull { try { it.readText() } catch (_: Exception) { null } })
        val c = juntar(doApp, cache)
        atual = c
        return c
    }

    /** O modelo com esse id (aceita os ids antigos que o Radar de trends ainda usa). */
    fun porId(ctx: Context, id: String?): Modelo? {
        if (id.isNullOrEmpty()) return null
        val c = local(ctx)
        val alvo = c.apelidos[id] ?: id
        return c.modelos.firstOrNull { it.id == alvo }
    }

    /**
     * O catálogo baixado vale inteiro quando é tão novo quanto o do app: assim o que saiu de época some da vitrine.
     * Se o app foi atualizado depois do último download, valem os modelos que vieram nele.
     */
    private fun juntar(a: LeitorModelos.Catalogo, b: LeitorModelos.Catalogo?): LeitorModelos.Catalogo {
        if (b == null || b.modelos.isEmpty() || b.atualizado < a.atualizado) return a
        // os que não são de época nenhuma (família, receita, negócio…) ficam mesmo que o site ainda não tenha
        val sempre = a.modelos.filter { m -> m.id in SEM_EPOCA && b.modelos.none { it.id == m.id } }
        return b.copy(modelos = b.modelos + sempre, apelidos = b.apelidos.ifEmpty { a.apelidos })
    }

    private val SEM_EPOCA = setOf(
        "defina-aura", "pode-me-chamar", "vou-dar-uma-volta", "dia-1-de-30", "foto-antiga", "anos-juntos", "receita-da-vo",
        "mae-com-minhas-roupas", "bom-dia", "ser-avo-e", "embalando-pedido", "o-que-voce-ve",
    )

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
    val FONTES = listOf("montserrat", "anton", "playfair", "caveat", "courier", "inter", "bricolage", "bebas", "instrument", "classica", "poppins")

    fun baixarFontes(ctx: Context) {
        for (f in FONTES) FontesLegenda.baixar(ctx, f)
    }

    fun fonte(id: String?): Typeface {
        if (id == null) return Typeface.DEFAULT_BOLD
        return FontesLegenda.tipo(id) ?: when (id) {
            "classica" -> Typeface.create("sans-serif-medium", Typeface.NORMAL)
            "playfair", "instrument" -> Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
            "courier" -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            "caveat" -> Typeface.create("cursive", Typeface.BOLD)
            "anton", "bebas" -> Typeface.create("sans-serif-condensed", Typeface.BOLD)
            else -> Typeface.DEFAULT_BOLD
        }
    }
}
