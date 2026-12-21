package ai.editando.app.modelos

import org.json.JSONArray
import org.json.JSONObject

/**
 * Um modelo pronto (estilo CapCut): a pessoa escolhe as fotos/vídeos e o app monta
 * o vídeo com cortes na batida, movimentos, transições, filtros e textos animados.
 *
 * Tudo vem de um JSON (no app e atualizado pela internet a cada 2 dias), então dá para
 * lançar modelos novos sem atualizar o app.
 */
data class Modelo(
    val id: String,
    val nome: Txt,
    val descricao: Txt,
    val categorias: List<String>,
    val formato: String,                 // 9:16, 1:1, 4:5, 16:9
    val cores: List<Int>,                // capa (degradê)
    val musica: MusicaModelo,
    val filtro: String,
    val cenas: List<CenaModelo>,
    val campos: List<CampoTexto>,        // textos que a pessoa pode trocar
    val camadas: List<TextoModelo>,      // textos que valem para o vídeo todo (tempo absoluto)
    val novo: Boolean,
    val emAlta: Boolean,
    val trend: String?,
    val usos: Int,                       // só para ordenar/mostrar popularidade aproximada
    val dica: Txt?,
) {
    val duracao: Double get() = cenas.sumOf { it.dur }
    /** Quantas mídias diferentes a pessoa precisa escolher (cenas do mesmo grupo usam a mesma). */
    val midias: Int get() = cenas.map { it.grupoReal }.distinct().size
    fun inicioDa(i: Int): Double = cenas.take(i).sumOf { it.dur }
}

/** Texto com tradução. Se faltar o idioma, usa o português. */
data class Txt(val pt: String, val en: String? = null, val es: String? = null, val fr: String? = null) {
    fun em(idioma: String): String = when (idioma) {
        "en" -> en ?: pt
        "es" -> es ?: en ?: pt
        "fr" -> fr ?: en ?: pt
        else -> pt
    }.replace("{ano}", java.util.Calendar.getInstance().get(java.util.Calendar.YEAR).toString())
    companion object {
        fun de(v: Any?): Txt? = when (v) {
            null, JSONObject.NULL -> null
            is String -> Txt(v)
            is JSONObject -> Txt(v.optString("pt", ""), v.optStr("en"), v.optStr("es"), v.optStr("fr"))
            else -> Txt(v.toString())
        }
    }
}

data class MusicaModelo(val estilo: String, val bpm: Int, val seed: Long, val intro: Boolean)

data class CenaModelo(
    val dur: Double,
    val grupo: Int,            // 0 = mídia própria; >0: cenas com o mesmo grupo usam a mesma mídia
    val indice: Int,           // posição da cena (preenchido na leitura)
    val tipo: String,          // qualquer, foto, video
    val mov: String,           // movimento da câmera
    val ent: String,           // transição de entrada
    val sai: String,           // efeito de saída (opcional)
    val vel: Float,            // velocidade do vídeo
    val quadro: String,        // moldura (polaroid, rec, vhs, cinema...)
    val enfeite: String,       // partículas/textura por cima (corações, confete, neve, granulado...)
    val filtro: String?,       // filtro só desta cena
    val textos: List<TextoModelo>,
    val dica: Txt?,            // o que colocar nesta cena ("sua melhor foto", "vídeo sorrindo")
) {
    val grupoReal: Int get() = if (grupo > 0) 1000 + grupo else indice
}

data class CampoTexto(val id: String, val rotulo: Txt, val padrao: Txt, val max: Int)

data class TextoModelo(
    val t: Txt,                // pode ter {campo}, {ano}, {data}, {mes}
    val ini: Double,           // segundos (relativo à cena, ou absoluto nas camadas)
    val fim: Double,           // -1 = até o fim
    val estilo: String,
    val pos: String,
    val anim: String,
    val cor: Int?,
    val fundo: Int?,
    val tam: Float,            // escala (1 = normal)
    val fonte: String?,
)

object LeitorModelos {
    private fun cor(s: String?): Int? {
        if (s.isNullOrBlank()) return null
        return try { android.graphics.Color.parseColor(s) } catch (_: Exception) { corManual(s) }
    }

    /** Para quando android.graphics.Color não está disponível (testes) ou a cor veio sem #. */
    private fun corManual(s: String): Int? {
        val h = s.removePrefix("#")
        return when (h.length) {
            6 -> (0xFF000000.toInt() or h.toLong(16).toInt())
            8 -> h.toLong(16).toInt()
            else -> null
        }
    }

    private fun texto(o: JSONObject): TextoModelo = TextoModelo(
        t = Txt.de(o.opt("t")) ?: Txt(""),
        ini = o.optDouble("ini", 0.0),
        fim = o.optDouble("fim", -1.0),
        estilo = o.optString("estilo", "tiktok"),
        pos = o.optString("pos", "centro"),
        anim = o.optString("anim", "pop"),
        cor = cor(o.optStr("cor")),
        fundo = cor(o.optStr("fundo")),
        tam = o.optDouble("tam", 1.0).toFloat(),
        fonte = o.optStr("fonte"),
    )

    fun modelo(o: JSONObject): Modelo {
        val cenasJ = o.getJSONArray("cenas")
        val cenas = (0 until cenasJ.length()).map { i ->
            val c = cenasJ.getJSONObject(i)
            CenaModelo(
                dur = c.optDouble("dur", 1.5).coerceIn(0.1, 30.0),
                grupo = c.optInt("grupo", 0),
                indice = i,
                tipo = c.optString("tipo", "qualquer"),
                mov = c.optString("mov", "nenhum"),
                ent = c.optString("ent", "corte"),
                sai = c.optString("sai", "nenhum"),
                vel = c.optDouble("vel", 1.0).toFloat().coerceIn(0.25f, 4f),
                quadro = c.optString("quadro", "nenhum"),
                enfeite = c.optString("enfeite", "nenhum"),
                filtro = c.optStr("filtro"),
                textos = c.optJSONArray("textos")?.let { a -> (0 until a.length()).map { texto(a.getJSONObject(it)) } } ?: emptyList(),
                dica = Txt.de(c.opt("dica")),
            )
        }
        val m = o.optJSONObject("musica")
        val estiloMus = m?.optString("estilo", "pop") ?: "pop"
        return Modelo(
            id = o.getString("id"),
            nome = Txt.de(o.opt("nome")) ?: Txt(o.getString("id")),
            descricao = Txt.de(o.opt("descricao")) ?: Txt(""),
            categorias = o.optJSONArray("categorias")?.strings() ?: listOf("para-voce"),
            formato = o.optString("formato", "9:16"),
            cores = o.optJSONArray("cores")?.strings()?.mapNotNull { cor(it) }?.ifEmpty { null } ?: listOf(0xFF6F3FF5.toInt(), 0xFF1A1A2E.toInt()),
            musica = MusicaModelo(
                estilo = estiloMus,
                bpm = m?.optInt("bpm", 0)?.takeIf { it > 0 } ?: Batida.bpmPadrao(estiloMus),
                seed = m?.optLong("seed", 1L) ?: 1L,
                intro = m?.optBoolean("intro", false) ?: false,
            ),
            filtro = o.optString("filtro", "nenhum"),
            cenas = cenas,
            campos = o.optJSONArray("campos")?.let { a ->
                (0 until a.length()).map {
                    val c = a.getJSONObject(it)
                    CampoTexto(c.getString("id"), Txt.de(c.opt("rotulo")) ?: Txt(c.getString("id")), Txt.de(c.opt("padrao")) ?: Txt(""), c.optInt("max", 60))
                }
            } ?: emptyList(),
            camadas = o.optJSONArray("camadas")?.let { a -> (0 until a.length()).map { texto(a.getJSONObject(it)) } } ?: emptyList(),
            novo = o.optBoolean("novo", false),
            emAlta = o.optBoolean("emAlta", false),
            trend = o.optStr("trend"),
            usos = o.optInt("usos", 0),
            dica = Txt.de(o.opt("dica")),
        )
    }

    data class Catalogo(val atualizado: String, val categorias: List<Pair<String, Txt>>, val modelos: List<Modelo>)

    fun catalogo(json: String): Catalogo {
        val o = JSONObject(json)
        val cats = o.optJSONArray("categorias")?.let { a ->
            (0 until a.length()).map { val c = a.getJSONObject(it); c.getString("id") to (Txt.de(c.opt("nome")) ?: Txt(c.getString("id"))) }
        } ?: emptyList()
        val arr = o.getJSONArray("modelos")
        val lista = (0 until arr.length()).mapNotNull {
            try { modelo(arr.getJSONObject(it)) } catch (_: Exception) { null }   // um modelo ruim não derruba os outros
        }.filter { it.cenas.isNotEmpty() }
        return Catalogo(o.optString("atualizado", ""), cats, lista)
    }
}

internal fun JSONObject.optStr(k: String): String? = if (has(k) && !isNull(k)) optString(k).takeIf { it.isNotEmpty() } else null
internal fun JSONArray.strings(): List<String> = (0 until length()).map { getString(it) }
