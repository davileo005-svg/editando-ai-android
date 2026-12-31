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
    val capas: List<String> = emptyList(),   // fotos de exemplo, uma por mídia (assets/capas)
    val capaT: Double = -1.0,                // instante usado na capa
    val somTrend: SomTrend? = null,          // som que está em alta na trend (a pessoa põe no TikTok)
) {
    val duracao: Double get() = cenas.sumOf { it.dur }
    /** Lugares que a pessoa preenche, na ordem em que aparecem. */
    val grupos: List<Int> by lazy { cenas.flatMap { it.grupos }.distinct() }
    val midias: Int get() = grupos.size
    fun inicioDa(i: Int): Double = cenas.take(i).sumOf { it.dur }
}

/** Texto com tradução. Se faltar o idioma, usa o português. */
data class Txt(val pt: String, val en: String? = null, val es: String? = null, val fr: String? = null) {
    fun em(idioma: String): String = when (idioma) {
        "en" -> en ?: pt
        "es" -> es ?: en ?: pt
        "fr" -> fr ?: en ?: pt
        else -> pt
    }.let { s ->
        if ("{ano" !in s) return@let s
        val ano = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
        s.replace("{ano}", ano.toString()).replace("{ano_que_vem}", (ano + 1).toString())
    }
    companion object {
        fun de(v: Any?): Txt? = when (v) {
            null, JSONObject.NULL -> null
            is String -> Txt(v)
            is JSONObject -> Txt(v.optString("pt", ""), v.optStr("en"), v.optStr("es"), v.optStr("fr"))
            else -> Txt(v.toString())
        }
    }
}

data class MusicaModelo(val estilo: String, val bpm: Double, val seed: Long, val intro: Boolean, val faixa: String? = null, val inicio: Double = -1.0)

/** Som em alta ligado à trend: o app não inclui a música (tem dono), só leva a pessoa até ela no TikTok. */
data class SomTrend(val nome: String, val link: String)

/** Lugar de foto dentro de uma colagem. Posição do centro e tamanho em fração da tela. */
data class FotoColagem(
    val grupo: Int, val x: Float, val y: Float, val w: Float, val h: Float,
    val rot: Float, val raio: Float, val borda: Float, val base: Float, val corBorda: Int,
    val ini: Double, val anim: String, val sombra: Boolean, val filtro: String?,
)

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
    val fundo: String = "",    // fundo da colagem: cor, "cor,cor" (degradê), "desfoque", "papel", "quadriculado"
    val fotos: List<FotoColagem> = emptyList(),   // colagem: várias fotos ao mesmo tempo
) {
    val grupoReal: Int get() = if (grupo > 0) 1000 + grupo else indice
    val colagem: Boolean get() = fotos.isNotEmpty()
    val grupos: List<Int> get() = if (colagem) fotos.map { it.grupo } else listOf(grupoReal)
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
    val larg: Float = 0f,      // largura máxima (fração da tela); 0 = a do estilo
    val alin: String = "centro",
)

/** O que a pessoa mudou num texto do modelo (tocar no texto e editar). Vazio = como veio. */
data class EdicaoTexto(
    val texto: String? = null,
    val x: Float? = null,
    val y: Float? = null,
    val escala: Float = 1f,
    val cor: Int? = null,
    val fonte: String? = null,
    val apagado: Boolean = false,
)

/** Enquadramento de uma mídia: zoom e o ponto que fica no centro (0 a 1). */
data class Recorte(val zoom: Float = 1f, val cx: Float = 0.5f, val cy: Float = 0.45f) {
    /** Pedaço da imagem que aparece (frações 0..1), para um lugar com a proporção dada. */
    fun janela(proporcaoImagem: Float, proporcaoLugar: Float): android.graphics.RectF {
        var w = 1f; var h = 1f
        if (proporcaoImagem > proporcaoLugar) w = proporcaoLugar / proporcaoImagem else h = proporcaoImagem / proporcaoLugar
        val z = zoom.coerceIn(1f, 5f)
        w /= z; h /= z
        val x = cx.coerceIn(w / 2, 1 - w / 2); val y = cy.coerceIn(h / 2, 1 - h / 2)
        return android.graphics.RectF(x - w / 2, y - h / 2, x + w / 2, y + h / 2)
    }
}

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
        larg = o.optDouble("larg", 0.0).toFloat(),
        alin = o.optString("alin", "centro"),
    )

    private fun foto(o: JSONObject): FotoColagem = FotoColagem(
        grupo = 1000 + o.getInt("g"),
        x = o.optDouble("x", 0.5).toFloat(), y = o.optDouble("y", 0.5).toFloat(),
        w = o.optDouble("w", 0.5).toFloat(), h = o.optDouble("h", 0.3).toFloat(),
        rot = o.optDouble("rot", 0.0).toFloat(), raio = o.optDouble("raio", 0.0).toFloat(),
        borda = o.optDouble("borda", 0.0).toFloat(), base = o.optDouble("base", 0.0).toFloat(),
        corBorda = cor(o.optStr("cor")) ?: 0xFFFFFFFF.toInt(),
        ini = o.optDouble("ini", 0.0), anim = o.optString("anim", "nenhuma"),
        sombra = o.optBoolean("sombra", false), filtro = o.optStr("filtro"),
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
                fundo = c.optString("fundo", ""),
                fotos = c.optJSONArray("fotos")?.let { a -> (0 until a.length()).map { foto(a.getJSONObject(it)) } } ?: emptyList(),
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
                bpm = m?.optDouble("bpm", 0.0)?.takeIf { it > 0 } ?: Batida.bpmPadrao(estiloMus).toDouble(),
                seed = m?.optLong("seed", 1L) ?: 1L,
                intro = m?.optBoolean("intro", false) ?: false,
                faixa = m?.optStr("faixa"),
                inicio = m?.optDouble("ini", -1.0) ?: -1.0,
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
            capas = o.optJSONArray("capas")?.strings() ?: emptyList(),
            capaT = o.optDouble("capaT", -1.0),
            somTrend = o.optJSONObject("som")?.let { x -> SomTrend(x.optString("nome"), x.optString("link")) },
        )
    }

    /** apelidos: id antigo -> modelo novo (o Radar de trends ainda aponta para alguns ids antigos). */
    data class Catalogo(val atualizado: String, val categorias: List<Pair<String, Txt>>, val modelos: List<Modelo>, val apelidos: Map<String, String> = emptyMap())

    fun catalogo(json: String): Catalogo {
        val o = JSONObject(json)
        val cats = o.optJSONArray("categorias")?.let { a ->
            (0 until a.length()).map { val c = a.getJSONObject(it); c.getString("id") to (Txt.de(c.opt("nome")) ?: Txt(c.getString("id"))) }
        } ?: emptyList()
        val arr = o.getJSONArray("modelos")
        val lista = (0 until arr.length()).mapNotNull {
            try { modelo(arr.getJSONObject(it)) } catch (_: Exception) { null }   // um modelo ruim não derruba os outros
        }.filter { it.cenas.isNotEmpty() }
        val apelidos = o.optJSONObject("apelidos")?.let { a -> a.keys().asSequence().associateWith { a.getString(it) } } ?: emptyMap()
        return Catalogo(o.optString("atualizado", ""), cats, lista, apelidos)
    }
}

internal fun JSONObject.optStr(k: String): String? = if (has(k) && !isNull(k)) optString(k).takeIf { it.isNotEmpty() } else null
internal fun JSONArray.strings(): List<String> = (0 until length()).map { getString(it) }
