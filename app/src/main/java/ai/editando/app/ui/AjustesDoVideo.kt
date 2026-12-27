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

/** Os cortes da fala de um vídeo. */
data class AjusteCortes(
    val cortarPausas: Boolean = true, val intensidadeCortes: String = "normal", val respiroCortes: Float = 50f,
    val tirarMuletas: Boolean = true, val tirarVicios: Boolean = false, val tirarRepeticoes: Boolean = true,
) {
    fun comMudanca(a: AjusteCortes, d: AjusteCortes) = AjusteCortes(
        if (a.cortarPausas != d.cortarPausas) d.cortarPausas else cortarPausas,
        if (a.intensidadeCortes != d.intensidadeCortes) d.intensidadeCortes else intensidadeCortes,
        if (a.respiroCortes != d.respiroCortes) d.respiroCortes else respiroCortes,
        if (a.tirarMuletas != d.tirarMuletas) d.tirarMuletas else tirarMuletas,
        if (a.tirarVicios != d.tirarVicios) d.tirarVicios else tirarVicios,
        if (a.tirarRepeticoes != d.tirarRepeticoes) d.tirarRepeticoes else tirarRepeticoes,
    )

    fun paraJson(): JSONObject = JSONObject().put("pausas", cortarPausas).put("forca", intensidadeCortes).put("respiro", respiroCortes.toDouble())
        .put("muletas", tirarMuletas).put("vicios", tirarVicios).put("repeticoes", tirarRepeticoes)

    companion object {
        fun deJson(o: JSONObject?): AjusteCortes? = if (o == null) null else AjusteCortes(
            o.optBoolean("pausas", true), o.optString("forca", "normal"), o.optDouble("respiro", 50.0).toFloat(),
            o.optBoolean("muletas", true), o.optBoolean("vicios", false), o.optBoolean("repeticoes", true),
        )
    }
}

/** O efeito em cima da imagem de um vídeo, com as bordas escuras. */
data class AjusteEfeito(val efeitoVisual: String = "nenhum", val forcaEfeito: Float = 60f, val vinheta: Float = 0f) {
    fun comMudanca(a: AjusteEfeito, d: AjusteEfeito) = AjusteEfeito(
        if (a.efeitoVisual != d.efeitoVisual) d.efeitoVisual else efeitoVisual,
        if (a.forcaEfeito != d.forcaEfeito) d.forcaEfeito else forcaEfeito,
        if (a.vinheta != d.vinheta) d.vinheta else vinheta,
    )

    fun paraJson(): JSONObject = JSONObject().put("qual", efeitoVisual).put("forca", forcaEfeito.toDouble()).put("vinheta", vinheta.toDouble())

    companion object {
        fun deJson(o: JSONObject?): AjusteEfeito? = if (o == null) null
        else AjusteEfeito(o.optString("qual", "nenhum"), o.optDouble("forca", 60.0).toFloat(), o.optDouble("vinheta", 0.0).toFloat())
    }
}

/** O som da voz de um vídeo. */
data class AjusteAudio(
    val volumeVoz: Float = 100f, val vozEfeito: String = "natural", val melhorarVoz: Boolean = true,
    val reduzirRuido: Boolean = true, val forcaRuido: String = "medio", val removerEco: Boolean = false,
) {
    fun comMudanca(a: AjusteAudio, d: AjusteAudio) = AjusteAudio(
        if (a.volumeVoz != d.volumeVoz) d.volumeVoz else volumeVoz,
        if (a.vozEfeito != d.vozEfeito) d.vozEfeito else vozEfeito,
        if (a.melhorarVoz != d.melhorarVoz) d.melhorarVoz else melhorarVoz,
        if (a.reduzirRuido != d.reduzirRuido) d.reduzirRuido else reduzirRuido,
        if (a.forcaRuido != d.forcaRuido) d.forcaRuido else forcaRuido,
        if (a.removerEco != d.removerEco) d.removerEco else removerEco,
    )

    fun paraJson(): JSONObject = JSONObject().put("volume", volumeVoz.toDouble()).put("voz", vozEfeito).put("melhorar", melhorarVoz)
        .put("ruido", reduzirRuido).put("forcaRuido", forcaRuido).put("eco", removerEco)

    companion object {
        fun deJson(o: JSONObject?): AjusteAudio? = if (o == null) null else AjusteAudio(
            o.optDouble("volume", 100.0).toFloat(), o.optString("voz", "natural"), o.optBoolean("melhorar", true),
            o.optBoolean("ruido", true), o.optString("forcaRuido", "medio"), o.optBoolean("eco", false),
        )
    }
}

fun Projeto.cortesGerais() = AjusteCortes(cortarPausas, intensidadeCortes, respiroCortes, tirarMuletas, tirarVicios, tirarRepeticoes)
fun Projeto.cortesDe(m: Midia?): AjusteCortes = agora(m)?.cortes ?: cortesGerais()
fun Projeto.mudarCortes(id: Int?, mudar: (AjusteCortes) -> AjusteCortes) {
    val geral = cortesGerais()
    if (id != null) {
        midias = midias.map { m -> if (m.id != id) m else m.copy(cortes = mudar(m.cortes ?: geral).takeIf { it != geral }) }
        return
    }
    val n = mudar(geral)
    cortarPausas = n.cortarPausas; intensidadeCortes = n.intensidadeCortes; respiroCortes = n.respiroCortes
    tirarMuletas = n.tirarMuletas; tirarVicios = n.tirarVicios; tirarRepeticoes = n.tirarRepeticoes
    if (midias.any { it.cortes != null }) midias = midias.map { m -> m.copy(cortes = m.cortes?.comMudanca(geral, n)?.takeIf { it != n }) }
}

fun Projeto.efeitoGeral() = AjusteEfeito(efeitoVisual, forcaEfeito, vinheta)
fun Projeto.efeitoDe(m: Midia?): AjusteEfeito = agora(m)?.efeito ?: efeitoGeral()
fun Projeto.mudarEfeito(id: Int?, mudar: (AjusteEfeito) -> AjusteEfeito) {
    val geral = efeitoGeral()
    if (id != null) {
        midias = midias.map { m -> if (m.id != id) m else m.copy(efeito = mudar(m.efeito ?: geral).takeIf { it != geral }) }
        return
    }
    val n = mudar(geral)
    efeitoVisual = n.efeitoVisual; forcaEfeito = n.forcaEfeito; vinheta = n.vinheta
    if (midias.any { it.efeito != null }) midias = midias.map { m -> m.copy(efeito = m.efeito?.comMudanca(geral, n)?.takeIf { it != n }) }
}

fun Projeto.audioGeral() = AjusteAudio(volumeVoz, vozEfeito, melhorarVoz, reduzirRuido, forcaRuido, removerEco)
fun Projeto.audioDe(m: Midia?): AjusteAudio = agora(m)?.audio ?: audioGeral()
fun Projeto.mudarAudio(id: Int?, mudar: (AjusteAudio) -> AjusteAudio) {
    val geral = audioGeral()
    if (id != null) {
        midias = midias.map { m -> if (m.id != id) m else m.copy(audio = mudar(m.audio ?: geral).takeIf { it != geral }) }
        return
    }
    val n = mudar(geral)
    volumeVoz = n.volumeVoz; vozEfeito = n.vozEfeito; melhorarVoz = n.melhorarVoz
    reduzirRuido = n.reduzirRuido; forcaRuido = n.forcaRuido; removerEco = n.removerEco
    if (midias.any { it.audio != null }) midias = midias.map { m -> m.copy(audio = m.audio?.comMudanca(geral, n)?.takeIf { it != n }) }
}

/** O volume da música enquanto este vídeo aparece (0 = sem música nele). */
fun Projeto.musicaDe(m: Midia?): Float = agora(m)?.musica ?: volumeMusica

/** Um dos 5 estilos principais: o do vídeo, quando ele tem um só dele, senão o do projeto. */
fun Projeto.estiloDe(m: Midia?): String = m?.estilo?.let { Combinacoes.base(it) } ?: estilo

/** Este vídeo tem alguma coisa só dele? */
val Midia.temProprio: Boolean
    get() = estilo != null || legenda != null || cor != null || zoom != null || velocidade != null || cortes != null || efeito != null || audio != null || musica != null || titulo.isNotBlank()

/** Tira tudo o que era só deste vídeo. O corte, o som ligado e a transição ficam. */
fun Midia.igualAosOutros() = copy(estilo = null, legenda = null, cor = null, zoom = null, velocidade = null, cortes = null, efeito = null, audio = null, musica = null, titulo = "")
