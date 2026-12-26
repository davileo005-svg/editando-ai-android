package ai.editando.app.ui

import org.json.JSONObject

/** A cor de um vídeo ou foto. As bordas escuras e os efeitos valem sempre para o vídeo final inteiro. */
data class AjusteCor(
    val filtro: String = "natural",
    val intensidadeFiltro: Float = 60f,
    val corAuto: Boolean = true,
    val brilho: Float = 0f,
    val contraste: Float = 0f,
    val saturacao: Float = 0f,
    val temperatura: Float = 0f,
    val desbotado: Float = 0f,
) {
    /** Recebe só o que mudou de [a] para [d] e mantém o resto como estava. */
    fun comMudanca(a: AjusteCor, d: AjusteCor) = AjusteCor(
        if (a.filtro != d.filtro) d.filtro else filtro,
        if (a.intensidadeFiltro != d.intensidadeFiltro) d.intensidadeFiltro else intensidadeFiltro,
        if (a.corAuto != d.corAuto) d.corAuto else corAuto,
        if (a.brilho != d.brilho) d.brilho else brilho,
        if (a.contraste != d.contraste) d.contraste else contraste,
        if (a.saturacao != d.saturacao) d.saturacao else saturacao,
        if (a.temperatura != d.temperatura) d.temperatura else temperatura,
        if (a.desbotado != d.desbotado) d.desbotado else desbotado,
    )

    fun paraJson(): JSONObject = JSONObject().put("filtro", filtro).put("forca", intensidadeFiltro.toDouble()).put("auto", corAuto)
        .put("brilho", brilho.toDouble()).put("contraste", contraste.toDouble()).put("saturacao", saturacao.toDouble())
        .put("temperatura", temperatura.toDouble()).put("desbotado", desbotado.toDouble())

    companion object {
        fun deJson(o: JSONObject?): AjusteCor? = if (o == null) null else AjusteCor(
            o.optString("filtro", "natural"), o.optDouble("forca", 60.0).toFloat(), o.optBoolean("auto", true),
            o.optDouble("brilho", 0.0).toFloat(), o.optDouble("contraste", 0.0).toFloat(), o.optDouble("saturacao", 0.0).toFloat(),
            o.optDouble("temperatura", 0.0).toFloat(), o.optDouble("desbotado", 0.0).toFloat(),
        )
    }
}

/** O zoom de um vídeo. Seguir o rosto vale para todos. */
data class AjusteZoom(val zoom: Boolean = true, val tipoZoom: String = "fala", val intensidadeZoom: String = "medio", val tremida: Boolean = false) {
    fun comMudanca(a: AjusteZoom, d: AjusteZoom) = AjusteZoom(
        if (a.zoom != d.zoom) d.zoom else zoom,
        if (a.tipoZoom != d.tipoZoom) d.tipoZoom else tipoZoom,
        if (a.intensidadeZoom != d.intensidadeZoom) d.intensidadeZoom else intensidadeZoom,
        if (a.tremida != d.tremida) d.tremida else tremida,
    )

    fun paraJson(): JSONObject = JSONObject().put("ligado", zoom).put("tipo", tipoZoom).put("forca", intensidadeZoom).put("tremida", tremida)

    companion object {
        fun deJson(o: JSONObject?): AjusteZoom? = if (o == null) null
        else AjusteZoom(o.optBoolean("ligado", true), o.optString("tipo", "fala"), o.optString("forca", "medio"), o.optBoolean("tremida", false))
    }
}

/** Procura a mídia como está agora: quem chama pode ter uma cópia de antes da última mudança. */
private fun Projeto.agora(m: Midia?): Midia? = if (m == null) null else midias.firstOrNull { it.id == m.id } ?: m

fun Projeto.corGeral() = AjusteCor(filtro, intensidadeFiltro, corAuto, brilho, contraste, saturacao, temperatura, desbotado)
fun Projeto.corDe(m: Midia?): AjusteCor = agora(m)?.cor ?: corGeral()

/** Sem [id] muda em todos: o que mudou vale também para os que têm cor própria. */
fun Projeto.mudarCor(id: Int?, mudar: (AjusteCor) -> AjusteCor) {
    val geral = corGeral()
    if (id != null) {
        midias = midias.map { m -> if (m.id != id) m else m.copy(cor = mudar(m.cor ?: geral).takeIf { it != geral }) }
        return
    }
    val n = mudar(geral)
    filtro = n.filtro; intensidadeFiltro = n.intensidadeFiltro; corAuto = n.corAuto; brilho = n.brilho
    contraste = n.contraste; saturacao = n.saturacao; temperatura = n.temperatura; desbotado = n.desbotado
    if (midias.any { it.cor != null }) midias = midias.map { m -> m.copy(cor = m.cor?.comMudanca(geral, n)?.takeIf { it != n }) }
}

fun Projeto.zoomGeral() = AjusteZoom(zoom, tipoZoom, intensidadeZoom, tremida)
fun Projeto.zoomDe(m: Midia?): AjusteZoom = agora(m)?.zoom ?: zoomGeral()

fun Projeto.mudarZoom(id: Int?, mudar: (AjusteZoom) -> AjusteZoom) {
    val geral = zoomGeral()
    if (id != null) {
        midias = midias.map { m -> if (m.id != id) m else m.copy(zoom = mudar(m.zoom ?: geral).takeIf { it != geral }) }
        return
    }
    val n = mudar(geral)
    zoom = n.zoom; tipoZoom = n.tipoZoom; intensidadeZoom = n.intensidadeZoom; tremida = n.tremida
    if (midias.any { it.zoom != null }) midias = midias.map { m -> m.copy(zoom = m.zoom?.comMudanca(geral, n)?.takeIf { it != n }) }
}

fun Projeto.velocidadeDe(m: Midia?): String = agora(m)?.velocidade ?: velocidade

fun Projeto.mudarVelocidade(id: Int?, v: String) {
    if (id != null) midias = midias.map { if (it.id == id) it.copy(velocidade = v.takeIf { n -> n != velocidade }) else it }
    else {
        velocidade = v
        if (midias.any { it.velocidade != null }) midias = midias.map { it.copy(velocidade = null) }
    }
}
