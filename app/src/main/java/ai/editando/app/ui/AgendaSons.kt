package ai.editando.app.ui

import kotlin.math.abs

/** Um efeito sonoro com hora marcada no vídeo final. */
data class SomMarcado(
    val t: Double,
    /** O momento que pediu o som (é a chave para a pessoa mudar só este). */
    val momento: String,
    /** O som que toca. */
    val som: String,
    val vol: Float,
    /** Quem fica quando dois caem quase juntos: o maior. */
    val peso: Int,
    /** A pessoa calou este. */
    val calado: Boolean = false,
)

/**
 * Escolhe quais efeitos sonoros tocam e em que hora. A prévia e o vídeo final usam esta mesma lista,
 * então o que a pessoa ouve antes é o que sai.
 *
 * Regras de quem edita bem: som marca alguma coisa que aparece na tela; dois sons nunca se atropelam;
 * troca macia pede silêncio; e o vídeo não começa com um barulho antes da primeira palavra.
 */
object AgendaSons {
    private const val PERTO = 0.32
    private val MACIAS = setOf("dissolver", "desfocar", "escuro", "claro", "revelar")
    private val VENTOS = listOf("whoosh1", "swoosh2", "whoosh2", "swoosh1")

    fun montar(pr: Projeto, plano: Plano, frases: List<Frase>, destaques: List<Destaque>, cenas: List<Cena>, titulo: String): List<SomMarcado> {
        if (!pr.sfx) return emptyList()
        val dur = plano.duracaoSaida
        val l = ArrayList<SomMarcado>()
        fun por(t: Double, som: String, vol: Float, peso: Int) { if (t < dur - 0.05) l += SomMarcado(maxOf(0.0, t), som, som, vol, peso) }
        // de quantos em quantos segundos, no mínimo, um som pode tocar
        val vao = when (pr.quantidadeSfx) { "pouco" -> 5.0; "muito" -> 1.3; else -> 2.5 }

        // o que a pessoa colocou na tela
        if (titulo.isNotBlank()) {
            val t = pr.configTitulo.inicio.toDouble()
            por(t, "swoosh1", 0.9f, 9)
            if (pr.configTitulo.animacao == "digitar") por(t + 0.34, "digitar", 0.6f, 9)
        }
        if (pr.chamadaFinal && pr.textoChamada.isNotBlank() && dur > 4) {
            val t = (dur - pr.configChamada.inicio).coerceAtLeast(0.0)
            if (t > 2.0) por(t - 0.8, "riser", 0.45f, 8)
            por(t, "ding1", 0.8f, 9)
        }
        for (im in pr.imagens) if (im.som) for ((a, b) in Partes.naSaida(plano, im.de, im.ate).take(1)) {
            por(a - 0.05, if (im.entrada == "pulo" || im.entrada == "cair") "pop" else "swoosh1", 0.75f, 9)
            if (b - a > 2.2 && im.saida != "nenhuma") por(b - 0.22, "swoosh2", 0.4f, 5)
        }

        if (pr.sfxTransicoes) {
            var ultimo = -10.0
            var k = 0
            val trocas = Transicoes.doProjeto(pr, plano)
            // com transição, o som toca bem em cima de cada uma
            for (x in trocas) if (x.t - ultimo >= (if (x.cena >= 0) minOf(vao * 0.6, 1.2) else vao * 0.6)) {
                if (x.tipo in MACIAS) continue
                por(x.t - maxOf(0.08, x.antes * 0.8), VENTOS[k++ % VENTOS.size], 0.55f, 6)
                ultimo = x.t
            }
            // sem transição escolhida, vai nos cortes (e, num vídeo sem cortes, no começo de algumas frases)
            if (trocas.isEmpty()) {
                val cortes = Transicoes.emendas(plano, 0.5).filter { t -> plano.cenas.none { abs(it.inicio - t) < 0.5 } }
                val lugares = if (cortes.isNotEmpty()) cortes else frases.map { it.inicio }.filterIndexed { i, _ -> i > 0 && (i % 2 == 0 || vao < 2) }
                for (t in lugares) if (t - ultimo >= vao && t > 2.0) {
                    por(t - 0.12, VENTOS[k++ % VENTOS.size], 0.5f, 4)
                    ultimo = t
                }
            }
        }
        if (pr.sfxImpacto) {
            // sem os gráficos na tela, a batida cai nas palavras fortes da fala
            val horas = destaques.map { it.inicio }.ifEmpty { frases.flatMap { f -> f.palavras.filter { it.forte }.map { it.inicio } } }
            var ultimo = -10.0
            for (t in horas) if (t - ultimo >= vao) { por(t, "impacto", 0.6f, 7); ultimo = t }
        }
        // as animações da fala
        for (m in cenas) {
            val t0 = m.inicio - 0.06
            when (m.tipo) {
                "numero" -> { por(t0, "digitar", 0.5f, 8); por(m.inicio + 0.8, "ding1", 0.6f, 8) }
                "comparacao" -> { por(t0, "impacto", 0.5f, 8); por(m.inicio + 0.45, "impacto", 0.5f, 8) }
                "dinheiro" -> { por(t0, "swoosh1", 0.55f, 8); por(m.inicio + 0.4, "ding1", 0.5f, 8) }
                "impacto" -> por(t0, "impacto", 0.7f, 8)
                "cartao" -> por(t0, "swoosh2", 0.55f, 8)
                else -> por(t0, "whoosh1", 0.5f, 8)
            }
        }
        if (pr.sfxCliques) {
            var ultimo = -10.0
            for (f in frases) for (p in f.palavras) if (p.forte && p.inicio - ultimo > 1.5) { por(p.inicio, "clique", 0.6f, 2); ultimo = p.inicio }
        }
        return mudancasDaPessoa(pr, plano, separar(l))
    }

    /** Dois sons quase juntos viram um borrão: fica o mais importante. */
    fun separar(l: List<SomMarcado>): List<SomMarcado> {
        val out = ArrayList<SomMarcado>()
        for (s in l.sortedWith(compareByDescending<SomMarcado> { it.peso }.thenBy { it.t })) if (out.none { abs(it.t - s.t) < PERTO }) out += s
        return out.sortedBy { it.t }
    }

    /** O que a pessoa calou, trocou ou mudou de volume. Os calados continuam na lista, para dar para trazer de volta. */
    private fun mudancasDaPessoa(pr: Projeto, plano: Plano, l: List<SomMarcado>): List<SomMarcado> {
        if (pr.partes.isEmpty()) return l
        val semSons = Partes.naSaida(plano, pr.partes, Parte.SEM_SONS)
        val deles = pr.partes.filter { it.tipo == Parte.SOM }
        return l.mapNotNull { s ->
            if (Partes.dentro(semSons, s.t + 0.06)) return@mapNotNull null
            val o = plano.paraEntrada(s.t)
            val m = deles.filter { it.valor.substringBefore('>') == s.momento && abs(it.de - o) < 0.3 }.minByOrNull { abs(it.de - o) } ?: return@mapNotNull s
            val novo = m.valor.substringAfter('>')
            if (novo == "fora") s.copy(calado = true) else s.copy(som = novo, vol = s.vol * m.forca / 100f)
        }
    }

    /** O nome de cada som para a pessoa. */
    fun nome(som: String): String = NOMES[som] ?: som

    private val NOMES = mapOf(
        "whoosh1" to ai.editando.app.tr("Vento rápido"), "whoosh2" to ai.editando.app.tr("Vento curto"), "swoosh1" to ai.editando.app.tr("Vento que passa"), "swoosh2" to ai.editando.app.tr("Vento macio"),
        "impacto" to ai.editando.app.tr("Batida grave"), "ding1" to ai.editando.app.tr("Sininho"), "clique" to ai.editando.app.tr("Clique"), "digitar" to ai.editando.app.tr("Digitando"),
        "riser" to ai.editando.app.tr("Som subindo"), "pop" to ai.editando.app.tr("Estalinho"),
    )
    /** Os que a pessoa pode escolher ao trocar um som. */
    val PARA_TROCAR = listOf("whoosh1", "swoosh1", "swoosh2", "impacto", "pop", "ding1", "clique", "digitar", "riser")
}
