package ai.editando.app.ui

import ai.editando.app.tr
import org.json.JSONArray
import org.json.JSONObject

/**
 * Um vídeo ou uma foto que a pessoa pôs na edição.
 *
 * Todas as mídias ficam enfileiradas num vídeo leve, só para a prévia e para ouvir a fala. [offset] diz em que
 * segundo dele esta mídia começa e [dur] quanto ela ocupa. A exportação não usa esse vídeo leve: lê cada
 * original direto, por isso não perde qualidade. Trocar a ordem, cortar ou mudar a transição não refaz nada.
 */
data class Midia(
    val id: Int,
    /** O vídeo original, ou a foto já virada do lado certo. */
    val uri: String,
    val foto: Boolean,
    /** Largura dividida pela altura. */
    val proporcao: Float,
    val offset: Double,
    val dur: Double,
    /** O pedaço usado, em segundos da própria mídia. Na foto, [fim] é quanto tempo ela fica na tela. */
    val inicio: Double = 0.0,
    val fim: Double = dur,
    val mudo: Boolean = false,
    /** auto, encher ou inteiro. */
    val enquadrar: String = "auto",
    /** Movimento da foto. */
    val movimento: String = "auto",
    /** Como esta cena entra (auto = a do projeto). */
    val transicao: String = "auto",
    /** A legenda só deste vídeo (nulo = igual à dos outros). */
    val legenda: AjusteLegenda? = null,
    /** Cor, zoom e velocidade só desta mídia (nulo = igual às outras). */
    val cor: AjusteCor? = null,
    val zoom: AjusteZoom? = null,
    val velocidade: String? = null,
    /** O estilo só deste vídeo: um dos 5 principais ou uma edição pronta (nulo = o do projeto). */
    val estilo: String? = null,
    val cortes: AjusteCortes? = null,
    val efeito: AjusteEfeito? = null,
    val audio: AjusteAudio? = null,
    /** Volume da música enquanto esta cena aparece (nulo = o do projeto). */
    val musica: Float? = null,
    /** Um título que aparece quando esta cena começa. */
    val titulo: String = "",
) {
    val usado get() = (fim - inicio).coerceAtLeast(0.0)

    fun paraJson(): JSONObject = JSONObject().put("id", id).put("uri", uri).put("foto", foto).put("proporcao", proporcao.toDouble())
        .put("offset", offset).put("dur", dur).put("inicio", inicio).put("fim", fim).put("mudo", mudo)
        .put("enquadrar", enquadrar).put("movimento", movimento).put("transicao", transicao)
        .apply {
            legenda?.let { put("legenda", it.paraJson()) }
            cor?.let { put("cor", it.paraJson()) }
            zoom?.let { put("zoom", it.paraJson()) }
            velocidade?.let { put("velocidade", it) }
            estilo?.let { put("estilo", it) }
            cortes?.let { put("cortes", it.paraJson()) }
            efeito?.let { put("efeito", it.paraJson()) }
            audio?.let { put("audio", it.paraJson()) }
            musica?.let { put("musica", it.toDouble()) }
            if (titulo.isNotEmpty()) put("titulo", titulo)
        }

    companion object {
        /** Quanto tempo cada foto ocupa no vídeo leve: é o máximo que ela pode ficar na tela. */
        const val FOTO_MAX = 10.0

        fun lista(a: JSONArray?): List<Midia> = if (a == null) emptyList() else (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            Midia(
                o.getInt("id"), o.getString("uri"), o.getBoolean("foto"), o.getDouble("proporcao").toFloat(), o.getDouble("offset"), o.getDouble("dur"),
                o.getDouble("inicio"), o.getDouble("fim"), o.optBoolean("mudo"), o.optString("enquadrar", "auto"), o.optString("movimento", "auto"), o.optString("transicao", "auto"),
                AjusteLegenda.deJson(o.optJSONObject("legenda")),
                AjusteCor.deJson(o.optJSONObject("cor")), AjusteZoom.deJson(o.optJSONObject("zoom")),
                o.optString("velocidade", "").takeIf { it.toFloatOrNull() != null },
                o.optString("estilo", "").ifEmpty { null },
                AjusteCortes.deJson(o.optJSONObject("cortes")), AjusteEfeito.deJson(o.optJSONObject("efeito")), AjusteAudio.deJson(o.optJSONObject("audio")),
                if (o.has("musica")) o.optDouble("musica").toFloat() else null, o.optString("titulo", ""),
            )
        }
    }
}

/** Um pedaço contínuo do vídeo final que veio da mesma mídia. */
class CenaPlano(val indice: Int, val midia: Midia, val inicio: Double, val fim: Double)

/** Como a imagem ocupa a tela. */
object Encaixe {
    /**
     * Preenche a tela (cortando as sobras) ou aparece inteira? Com várias mídias, o automático corta quando se perde
     * pouco (foto 4:3 num vídeo em pé) e mostra inteira com fundo quando cortar estragaria (vídeo deitado).
     */
    fun encher(pr: Projeto, m: Midia?, aOrigem: Float, aSaida: Float): Boolean {
        if (kotlin.math.abs(aOrigem - aSaida) < 0.02f) return true
        val pedido = pr.fundoFormato == "cortar" || pr.fundoFormato == "rosto"
        if (m == null) return pedido
        return when (m.enquadrar) {
            "encher" -> true
            "inteiro" -> false
            else -> pedido || 1f - minOf(aOrigem / aSaida, aSaida / aOrigem) <= 0.30f
        }
    }
}

/** O movimento de câmera que dá vida a uma foto parada. */
object MovimentoFoto {
    val TODOS = listOf(
        Escolha("auto", tr("Automático"), tr("Cada foto se mexe de um jeito, sem repetir a anterior.")),
        Escolha("aproximar", tr("Aproximar"), tr("Chega perto devagar.")),
        Escolha("afastar", tr("Afastar"), tr("Começa de perto e abre.")),
        Escolha("esquerda", tr("Para a esquerda"), tr("A câmera passeia para a esquerda.")),
        Escolha("direita", tr("Para a direita"), tr("A câmera passeia para a direita.")),
        Escolha("subir", tr("Para cima"), tr("A câmera sobe pela foto.")),
        Escolha("descer", tr("Para baixo"), tr("A câmera desce pela foto.")),
        Escolha("pulsar", tr("Batida"), tr("Dá um pulinho para a frente quando a foto entra.")),
        Escolha("parado", tr("Parada"), tr("A foto não se mexe.")),
    )
    private val RODIZIO = listOf("aproximar", "direita", "afastar", "subir", "aproximar", "esquerda", "afastar", "descer")

    fun tipo(m: Midia, indice: Int, versao: Int) = if (m.movimento == "auto") RODIZIO[Math.floorMod(indice + versao * 3, RODIZIO.size)] else m.movimento

    /** Zoom, x e y (metade da tela = 1) na parte [e] (0 a 1) da cena. Nunca sai da imagem. */
    fun em(tipo: String, e: Double, passou: Double): FloatArray {
        // começa e termina macio, mas sem parar no meio
        val s = e.coerceIn(0.0, 1.0).let { it * 0.7 + (it * it * (3 - 2 * it)) * 0.3 }.toFloat()
        val z = 1.16f
        val l = z - 1f
        return when (tipo) {
            "aproximar" -> floatArrayOf(1.01f + 0.15f * s, 0f, 0f)
            "afastar" -> floatArrayOf(1.17f - 0.15f * s, 0f, 0f)
            "esquerda" -> floatArrayOf(z, -l + 2 * l * s, 0f)
            "direita" -> floatArrayOf(z, l - 2 * l * s, 0f)
            "subir" -> floatArrayOf(z, 0f, l - 2 * l * s)
            "descer" -> floatArrayOf(z, 0f, -l + 2 * l * s)
            "pulsar" -> floatArrayOf(1.02f + 0.05f * s + 0.12f * Math.exp(-passou * 7).toFloat(), 0f, 0f)
            else -> floatArrayOf(1f, 0f, 0f)
        }
    }

    /**
     * O mesmo movimento para a foto que aparece inteira, com fundo nas sobras: ela cresce, diminui e passeia dentro da
     * tela, sem perder as bordas (numa notícia ou num print, o zoom comum comia as letras dos lados).
     */
    fun inteira(tipo: String, e: Double, passou: Double): FloatArray {
        val s = e.coerceIn(0.0, 1.0).let { it * 0.7 + (it * it * (3 - 2 * it)) * 0.3 }.toFloat()
        val z = 0.92f
        val l = 1f - z
        return when (tipo) {
            "aproximar" -> floatArrayOf(0.88f + 0.12f * s, 0f, 0f)
            "afastar" -> floatArrayOf(1f - 0.12f * s, 0f, 0f)
            "esquerda" -> floatArrayOf(z, -l + 2 * l * s, 0f)
            "direita" -> floatArrayOf(z, l - 2 * l * s, 0f)
            "subir" -> floatArrayOf(z, 0f, l - 2 * l * s)
            "descer" -> floatArrayOf(z, 0f, -l + 2 * l * s)
            "pulsar" -> floatArrayOf(0.90f + 0.03f * s + 0.07f * Math.exp(-passou.coerceAtLeast(0.0) * 7).toFloat(), 0f, 0f)
            else -> floatArrayOf(1f, 0f, 0f)
        }
    }

    /** Como a foto da [cena] está dentro da tela na hora [t]. Nulo quando não é foto ou quando ela preenche a tela. */
    fun dentro(pr: Projeto, cena: CenaPlano?, aSaida: Float, t: Double): FloatArray? {
        if (cena == null || !cena.midia.foto || Encaixe.encher(pr, cena.midia, cena.midia.proporcao, aSaida)) return null
        // o fundo pintado tem o recorte da foto parada
        if (FundosFormato.pintado(pr.fundoFormato)) return floatArrayOf(1f, 0f, 0f)
        return inteira(tipo(cena.midia, cena.indice, pr.versaoAutomatica), (t - cena.inicio) / (cena.fim - cena.inicio).coerceAtLeast(0.1), t - cena.inicio)
    }
}
