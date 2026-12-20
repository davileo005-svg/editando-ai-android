package ai.editando.app

import android.content.Context
import android.content.res.Configuration
import org.json.JSONObject
import java.util.Locale

/**
 * Idiomas do app: português (original), inglês, espanhol e francês.
 * Os textos do app são escritos em português e traduzidos por uma tabela
 * (assets/traducoes.json): a chave é o próprio texto em português.
 * Por padrão segue o idioma do celular; dá para trocar nos Ajustes.
 */
object Idioma {
    val SUPORTADOS = listOf("pt", "en", "es", "fr")
    val NOMES = mapOf("auto" to "Automático (idioma do celular)", "pt" to "Português", "en" to "English", "es" to "Español", "fr" to "Français")

    @Volatile var atual: String = "pt"
        private set
    @Volatile private var tabela: Map<String, String> = emptyMap()
    private var carregado = ""

    /** Idioma do celular, se for um dos suportados; senão inglês (o mais universal). */
    fun doCelular(): String {
        val l = Locale.getDefault().language
        return if (l in SUPORTADOS) l else "en"
    }

    fun iniciar(ctx: Context, escolha: String) {
        val novo = if (escolha == "auto" || escolha !in SUPORTADOS) doCelular() else escolha
        atual = novo
        if (carregado == novo) return
        carregado = novo
        tabela = if (novo == "pt") emptyMap() else {
            // a tabela vem em partes (traducoes_1.json, traducoes_2.json...)
            val m = HashMap<String, String>(2048)
            val arquivos = try { ctx.assets.list("")?.filter { it.startsWith("traducoes_") && it.endsWith(".json") } ?: emptyList() } catch (_: Exception) { emptyList() }
            for (a in arquivos) {
                try {
                    val o = JSONObject(ctx.assets.open(a).bufferedReader().use { it.readText() })
                    val chaves = o.keys()
                    while (chaves.hasNext()) {
                        val k = chaves.next()
                        val t = o.optJSONObject(k)?.optString(novo, "") ?: ""
                        if (t.isNotEmpty()) m[k] = t
                    }
                } catch (_: Exception) {
                }
            }
            m
        }
    }

    fun traduzir(pt: String): String = if (atual == "pt") pt else tabela[pt] ?: pt

    /** Locale para datas e números. */
    fun locale(): Locale = when (atual) {
        "en" -> Locale.US
        "es" -> Locale("es")
        "fr" -> Locale.FRANCE
        else -> Locale("pt", "BR")
    }

    /** Contexto com o idioma do app (para textos do sistema, como o seletor de arquivos). */
    fun contexto(base: Context): Context {
        val cfg = Configuration(base.resources.configuration)
        cfg.setLocale(locale())
        return base.createConfigurationContext(cfg)
    }
}

/**
 * Traduz um texto do app. Partes que mudam vão como {0}, {1}...
 * Ex.: tr("Selecione {0} fotos", 3)
 */
fun tr(pt: String, vararg args: Any?): String {
    var s = Idioma.traduzir(pt)
    if (args.isNotEmpty()) args.forEachIndexed { i, a -> s = s.replace("{$i}", a?.toString() ?: "") }
    return s
}
