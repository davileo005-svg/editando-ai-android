package ai.editando.app.ui

import ai.editando.app.Whisper

/** Trecho do vídeo original que fica (em segundos). */
data class Trecho(val inicio: Double, val fim: Double)

/** Palavra já no tempo do vídeo final (segundos). */
data class PalavraSaida(val texto: String, val inicio: Double, val fim: Double, val forte: Boolean)

class Frase(val palavras: List<PalavraSaida>) {
    val inicio get() = palavras.first().inicio
    val fim get() = palavras.last().fim
}

/** Gráfico animado: número, palavra, seta ou emoji. */
data class Destaque(val tipo: String, val texto: String, val inicio: Double)

class Plano(val trechos: List<Trecho>, val velocidade: Float) {
    val duracaoSaida = trechos.sumOf { it.fim - it.inicio } / velocidade

    /** Converte um instante do vídeo original para o vídeo final (depois dos cortes e da velocidade). */
    fun paraSaida(t: Double): Double {
        var acum = 0.0
        for (tr in trechos) {
            if (t < tr.inicio) return acum / velocidade
            if (t <= tr.fim) return (acum + t - tr.inicio) / velocidade
            acum += tr.fim - tr.inicio
        }
        return acum / velocidade
    }
}

object Analise {
    private val MULETAS = setOf(
        "éé", "ééé", "éééé", "eee", "ehh", "ehhh", "hum", "humm", "hmm", "hmmm", "hm", "hã", "hãã",
        "ãã", "ããã", "ahn", "ann", "uhm", "uh", "uhh", "ah", "ahh", "eh", "é", "tipo",
    )
    // Estas só saem quando estão soltas entre pausas ("é" e "tipo" também são palavras normais).
    private val SO_ISOLADAS = setOf("é", "eh", "ah", "tipo")

    private val FORTES = setOf(
        "dinheiro", "grátis", "gratis", "segredo", "nunca", "sempre", "melhor", "pior", "rápido", "rapido",
        "agora", "hoje", "fácil", "facil", "simples", "erro", "erros", "verdade", "atenção", "importante",
        "incrível", "incrivel", "milhão", "milhões", "mil", "resultado", "resultados", "dica", "dicas",
        "cuidado", "proibido", "garantido", "primeiro", "último", "ultimo", "certeza", "venda", "vendas",
        "lucro", "clientes", "cliente", "sucesso", "segredos", "ninguém", "todo", "todos",
    )

    private val EMOJIS = mapOf(
        "dinheiro" to "💰", "lucro" to "💰", "venda" to "💸", "vendas" to "💸", "fogo" to "🔥",
        "incrível" to "🤯", "incrivel" to "🤯", "segredo" to "🤫", "segredos" to "🤫", "atenção" to "⚠️",
        "cuidado" to "⚠️", "erro" to "❌", "erros" to "❌", "certo" to "✅", "sucesso" to "🏆",
        "rápido" to "⚡", "rapido" to "⚡", "amor" to "❤️", "ideia" to "💡", "dica" to "💡", "dicas" to "💡",
        "tempo" to "⏰", "hoje" to "📅", "celular" to "📱", "foco" to "🎯", "resultado" to "📈",
        "resultados" to "📈", "clientes" to "🤝", "cliente" to "🤝", "nunca" to "🚫", "proibido" to "🚫",
        "olha" to "👀", "veja" to "👀", "vídeo" to "🎬", "video" to "🎬", "música" to "🎵", "casa" to "🏠",
    )

    fun normal(s: String) = s.lowercase().trim { !it.isLetterOrDigit() }
    fun emojiPara(s: String) = EMOJIS[normal(s)]
    fun forte(s: String): Boolean {
        val n = normal(s)
        // Só números e palavras realmente fortes (antes pegava qualquer palavra comprida).
        return n.any { it.isDigit() } || n in FORTES
    }

    /** Decide o que sai do vídeo: pausas, "éé"/"hum" e repetições. */
    fun planejar(palavras: List<Whisper.Palavra>, duracao: Double, pr: Projeto, velocidade: Float): Pair<Plano, List<Whisper.Palavra>> {
        val dur = if (duracao > 0) duracao else (palavras.lastOrNull()?.fim ?: 1.0) + 0.5
        if (palavras.isEmpty()) return Plano(listOf(Trecho(0.0, dur)), velocidade) to palavras
        val remover = BooleanArray(palavras.size)
        for (i in palavras.indices) {
            val n = normal(palavras[i].texto)
            if (pr.tirarMuletas && n in MULETAS) {
                if (n !in SO_ISOLADAS) remover[i] = true
                else {
                    val antes = if (i > 0) palavras[i].inicio - palavras[i - 1].fim else 1.0
                    val depois = if (i < palavras.size - 1) palavras[i + 1].inicio - palavras[i].fim else 1.0
                    if (antes >= 0.25 && depois >= 0.25) remover[i] = true
                }
            }
            if (pr.tirarRepeticoes && i < palavras.size - 1 && n.isNotEmpty() &&
                n == normal(palavras[i + 1].texto) && palavras[i + 1].inicio - palavras[i].fim < 0.7
            ) remover[i] = true
        }
        val mantidas = palavras.filterIndexed { i, _ -> !remover[i] }
        val limiar = when (pr.intensidadeCortes) { "leve" -> 0.9; "forte" -> 0.35; else -> 0.55 }
        val antes = 0.10
        val depois = 0.18

        val cortes = mutableListOf<Trecho>()
        palavras.forEachIndexed { i, w -> if (remover[i]) cortes += Trecho(w.inicio - 0.03, w.fim + 0.03) }
        if (pr.cortarPausas && mantidas.isNotEmpty()) {
            if (mantidas.first().inicio - antes > 0.3) cortes += Trecho(0.0, mantidas.first().inicio - antes)
            for (k in 0 until mantidas.size - 1) {
                val a = mantidas[k]
                val b = mantidas[k + 1]
                if (b.inicio - a.fim > limiar) cortes += Trecho(a.fim + depois, b.inicio - antes)
            }
            if (dur - (mantidas.last().fim + depois) > 0.3) cortes += Trecho(mantidas.last().fim + depois, dur)
        }
        // Nenhum corte pode comer uma palavra que fica.
        val ajustados = cortes.mapNotNull { c ->
            var s = c.inicio
            var e = c.fim
            for (w in mantidas) {
                if (w.fim > s && w.inicio < e) {
                    if (w.inicio <= s) s = w.fim else e = minOf(e, w.inicio)
                }
            }
            if (e - s > 0.05) Trecho(maxOf(0.0, s), minOf(dur, e)) else null
        }.sortedBy { it.inicio }

        val trechos = mutableListOf<Trecho>()
        var pos = 0.0
        for (c in ajustados) {
            if (c.inicio > pos) trechos += Trecho(pos, c.inicio)
            pos = maxOf(pos, c.fim)
        }
        if (dur > pos) trechos += Trecho(pos, dur)
        val finais = trechos.filter { it.fim - it.inicio >= 0.12 }.ifEmpty { listOf(Trecho(0.0, dur)) }
        return Plano(finais, velocidade) to mantidas
    }

    /** Agrupa as palavras em frases curtas para a legenda. */
    fun frases(mantidas: List<Whisper.Palavra>, plano: Plano, estilo: String): List<Frase> {
        val max = when (estilo) { "viral", "publicitario" -> 3; "podcast" -> 7; else -> 5 }
        val maxLetras = when (estilo) { "viral", "publicitario" -> 18; "podcast" -> 42; else -> 30 }
        val out = mutableListOf<Frase>()
        var atual = mutableListOf<PalavraSaida>()
        var letras = 0
        for ((i, w) in mantidas.withIndex()) {
            val ini = plano.paraSaida(w.inicio)
            val ps = PalavraSaida(w.texto.trim(), ini, maxOf(plano.paraSaida(w.fim), ini + 0.12), forte(w.texto))
            if (atual.isNotEmpty()) {
                val prev = mantidas[i - 1]
                val pausa = w.inicio - prev.fim
                val fimFrase = prev.texto.trimEnd().let { it.endsWith(".") || it.endsWith("?") || it.endsWith("!") }
                if (atual.size >= max || letras + ps.texto.length > maxLetras || pausa > 0.6 || fimFrase) {
                    out += Frase(atual)
                    atual = mutableListOf()
                    letras = 0
                }
            }
            atual += ps
            letras += ps.texto.length + 1
        }
        if (atual.isNotEmpty()) out += Frase(atual)
        return out
    }

    /** Escolhe os momentos dos gráficos animados. */
    fun destaques(frases: List<Frase>, pr: Projeto): List<Destaque> {
        if (!pr.graficos) return emptyList()
        val tipos = buildList {
            if (pr.graficoNumeros) add("numero")
            if (pr.graficoPalavra) add("palavra")
            if (pr.graficoSetas) add("seta")
            if (pr.graficoEmojis) add("emoji")
        }
        if (tipos.isEmpty()) return emptyList()
        val espaco = when (pr.frequenciaGraficos) { "pouco" -> 7.0; "muito" -> 2.5; else -> 4.0 }
        val out = mutableListOf<Destaque>()
        var ultimo = -100.0
        var k = 0
        for (f in frases) for (p in f.palavras) {
            if (!p.forte || p.inicio - ultimo < espaco) continue
            val temNumero = normal(p.texto).any { it.isDigit() }
            val emoji = emojiPara(p.texto)
            val opcoes = tipos.filter { it != "numero" && (it != "emoji" || emoji != null) }
            val tipo = when {
                temNumero && "numero" in tipos -> "numero"
                opcoes.isNotEmpty() -> opcoes[k % opcoes.size]
                else -> null
            } ?: continue
            val texto = if (tipo == "emoji") emoji!! else p.texto.trim { !it.isLetterOrDigit() && it != '%' && it != '$' }
            out += Destaque(tipo, texto, p.inicio)
            ultimo = p.inicio
            k++
        }
        return out
    }
}
