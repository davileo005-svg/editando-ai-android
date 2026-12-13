package ai.editando.app.kit

import java.text.Normalizer

/** Regras para julgar a primeira frase do vídeo e sugerir ganchos melhores (sem internet). */
object GanchoTexto {

    data class Frase(val pontos: Double, val bons: List<String>, val ruins: List<String>)

    data class Sugestao(val texto: String, val porque: String)

    private fun semAcento(s: String) =
        Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{M}"), "").lowercase()

    // Começos que fazem a pessoa rolar o feed
    private val ENROLACAO = listOf(
        "oi", "ola", "e ai", "eai", "fala", "falai", "bom dia", "boa tarde", "boa noite", "tudo bem", "tudo bom", "tudo certo", "certo",
        "pessoal", "galera", "gente", "hoje eu vou", "hoje vou", "hoje a gente", "nesse video", "neste video",
        "no video de hoje", "seja bem vindo", "sejam bem vindos", "meu nome e", "entao", "bom,", "bem,",
        "antes de comecar", "deixa eu", "vamos la", "beleza", "salve",
    )
    private val PERGUNTA = Regex("^(como|por que|porque|pq|qual|quais|quanto|quantos|quantas|quando|onde|o que|voce sabia|ja pensou|sabia que|e se|sera que|voce ja)\\b")
    private val NUMERO = Regex("\\b(\\d+|dois|duas|tres|quatro|cinco|seis|sete|oito|nove|dez|cem|mil)\\b")
    private val VOCE = Regex("\\b(voce|voces|vc|seu|sua|seus|suas|te|teu|tua)\\b")
    private val ALERTA = Regex("\\b(pare|para de|nunca|nao faca|nao faz|erro|erros|errado|errada|ninguem|segredo|cuidado|atencao|proibido|mentira|verdade|ninguem te conta|ninguem fala|ninguem conta|chocante|absurdo|ja era)\\b")
    private val PROMESSA = Regex("\\b(facil|rapido|rapida|simples|gratis|de graca|em \\d+ (segundos|minutos|dias)|sem gastar|passo a passo|jeito certo|melhor jeito|truque|dica)\\b")

    /** Nota de 0 a 3 para a primeira frase, com o que está bom e o que atrapalha. */
    fun avaliar(frase: String): Frase {
        val t = semAcento(frase).replace(Regex("[^a-z0-9 ,?!]"), " ").replace(Regex("\\s+"), " ").trim()
        val palavras = t.split(' ').filter { it.isNotBlank() }
        val bons = ArrayList<String>()
        val ruins = ArrayList<String>()
        if (palavras.isEmpty()) return Frase(0.0, bons, listOf("Não deu para ouvir nenhuma frase no começo."))
        var p = 1.5
        // Tira os cumprimentos do começo ("oi gente, tudo bem?") e mostra o trecho exato.
        var resto = t
        var cortado = 0
        while (true) {
            val e = ENROLACAO.firstOrNull { resto.startsWith(it) && (resto.length == it.length || !resto[it.length].isLetter()) } ?: break
            resto = resto.substring(e.length).trimStart(' ', ',', '?', '!')
            cortado += e.split(' ').size
        }
        if (cortado > 0) {
            p -= 1.2
            val trecho = frase.trim().split(Regex("\\s+")).take(cortado).joinToString(" ").trimEnd(',', '.', '!', ';')
            ruins += "Começa com \"$trecho\": é o momento em que a pessoa mais rola o feed."
        }
        val alvo = resto
        if (alvo.isBlank()) {
            return Frase(0.2, bons, ruins + "A primeira frase é só cumprimento. Comece já pelo assunto do vídeo.")
        }
        val temPergunta = alvo.contains('?') || PERGUNTA.containsMatchIn(alvo)
        if (temPergunta) { p += 0.6; bons += "Faz uma pergunta (a pessoa fica para saber a resposta)." }
        if (NUMERO.containsMatchIn(alvo)) { p += 0.4; bons += "Tem número (promete algo concreto)." }
        if (VOCE.containsMatchIn(alvo)) { p += 0.4; bons += "Fala direto com quem assiste (\"você\")." }
        if (ALERTA.containsMatchIn(alvo)) { p += 0.6; bons += "Tem alerta ou segredo (curiosidade)." }
        if (PROMESSA.containsMatchIn(alvo)) { p += 0.4; bons += "Promete um resultado." }
        when {
            palavras.size > 22 -> { p -= 0.8; ruins += "A frase é longa (${palavras.size} palavras). Ganchos fortes têm até 12." }
            palavras.size > 14 -> { p -= 0.3; ruins += "Dá para encurtar: ${palavras.size} palavras. O ideal é até 12." }
            palavras.size <= 12 -> bons += "Curta e direta (${palavras.size} palavras)."
        }
        if (!temPergunta && !ALERTA.containsMatchIn(alvo) && !NUMERO.containsMatchIn(alvo) && !PROMESSA.containsMatchIn(alvo)) {
            ruins += "Não cria curiosidade: falta uma pergunta, um número, um alerta ou uma promessa."
        }
        return Frase(p.coerceIn(0.0, 3.0), bons, ruins)
    }

    private val INFINITIVO = Regex("^[a-z]+(ar|er|ir|or)(-?(se|me|lo|la|los|las))?$")
    private val FIM_TEMA = listOf("de um jeito", "de uma forma", "de forma", "de maneira", "do jeito", "de um modo", "em poucos", "em menos", "em casa")
    private val PARADAS = setOf("e", "que", "porque", "pois", "mas", "entao", "tipo", "ne", "sabe", "ok", "beleza")

    /**
     * Tenta achar sobre o que é o vídeo, como uma ação ("editar vídeo no celular").
     * Procura "como X", "a X", "pra X", "para X", "dica de X".
     */
    fun tema(transcricao: String): String? {
        val original = transcricao.replace(Regex("\\s+"), " ").trim()
        val palavrasOrig = original.split(' ')
        val palavras = palavrasOrig.map { semAcento(it).replace(Regex("[^a-z-]"), "") }
        val gatilhos = setOf("como", "a", "pra", "para", "de", "aprender", "ensinar")
        for (i in palavras.indices) {
            if (palavras[i] !in gatilhos) continue
            var j = i + 1
            // "como você pode editar", "como a gente edita": pula sujeito curto
            while (j < palavras.size && j <= i + 3 && palavras[j] in setOf("voce", "vc", "a", "gente", "eu", "pode", "consegue", "vai", "se")) {
                if (INFINITIVO.matches(palavras[j])) break
                j++
            }
            if (j >= palavras.size || !INFINITIVO.matches(palavras[j])) continue
            if (palavras[j] in setOf("ser", "ter", "estar", "for", "por", "dar")) continue
            val fim = minOf(palavras.size, j + 7)
            val saida = ArrayList<String>()
            for (k in j until fim) {
                val limpo = palavras[k]
                if (k > j && limpo in PARADAS) break
                val dali = palavras.subList(k, minOf(palavras.size, k + 3)).joinToString(" ")
                if (k > j && FIM_TEMA.any { dali.startsWith(it) }) break
                val orig = palavrasOrig[k]
                saida += orig.trimEnd(',', '.', '!', '?', ';', ':')
                if (orig.endsWith(",") || orig.endsWith(".") || orig.endsWith("!") || orig.endsWith("?")) break
            }
            if (saida.size >= 2) return saida.joinToString(" ").replaceFirstChar { it.lowercase() }
        }
        return null
    }

    /** Ganchos prontos para gravar, a partir de uma ação ("editar vídeo no celular"). */
    fun sugerir(tema: String): List<Sugestao> {
        val x = tema.trim().trimEnd('.', '!', '?').replaceFirstChar { it.lowercase() }
        if (x.isEmpty()) return emptyList()
        return listOf(
            Sugestao("Pare de errar na hora de $x.", "Alerta logo no começo: a pessoa quer saber se está errando."),
            Sugestao("3 erros que quase todo mundo comete ao $x.", "Número + erro: promete algo concreto e dá medo de estar fazendo errado."),
            Sugestao("O jeito mais fácil de $x — e quase ninguém faz assim.", "Promessa + segredo: abre uma curiosidade que só fecha no final."),
            Sugestao("Eu demorei anos pra aprender a $x. Você vai aprender em 30 segundos.", "História rápida + promessa de tempo: dá vontade de ver até o fim."),
            Sugestao("Se você quer $x, assiste isso até o final.", "Fala direto com quem tem esse objetivo e pede atenção."),
        )
    }
}
