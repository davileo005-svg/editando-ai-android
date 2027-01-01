package ai.editando.app.ui

import ai.editando.app.Whisper

/** Trecho do vídeo original que fica (em segundos). */
data class Trecho(val inicio: Double, val fim: Double, /** De qual mídia veio (-1 = vídeo único). */ val midia: Int = -1)

/** Palavra já no tempo do vídeo final (segundos). */
data class PalavraSaida(val texto: String, val inicio: Double, val fim: Double, val forte: Boolean)

class Frase(val palavras: List<PalavraSaida>) {
    val inicio get() = palavras.first().inicio
    val fim get() = palavras.last().fim
}

/** Gráfico animado: número, palavra, seta ou emoji. */
data class Destaque(val tipo: String, val texto: String, val inicio: Double)

/** O que fica e em que ordem. Com várias mídias os trechos podem estar fora da ordem do vídeo leve. */
class Plano(
    val trechos: List<Trecho>, val velocidade: Float, val midias: List<Midia> = emptyList(),
    /** O primeiro trecho é uma amostra do momento mais forte: ele passa de novo no lugar dele, mais adiante. */
    val abertura: Boolean = false,
) {
    private val desde = if (abertura && trechos.size > 1) 1 else 0
    /** A velocidade do trecho [i]: a do vídeo dele. Foto não acelera, fica na tela o tempo que a pessoa escolheu. */
    fun vel(i: Int): Float = velDe(midias.getOrNull(trechos.getOrNull(i)?.midia ?: -1))
    fun velDe(m: Midia?): Float = if (m?.foto == true) 1f else m?.velocidade?.toFloatOrNull() ?: velocidade
    private val comecos = DoubleArray(trechos.size + 1).also { a -> for (i in trechos.indices) a[i + 1] = a[i] + (trechos[i].fim - trechos[i].inicio) / vel(i) }
    val duracaoSaida = comecos.last()

    /** Em que segundo do vídeo final começa o trecho [i]. */
    fun comeco(i: Int) = comecos[i.coerceIn(0, trechos.size)]

    /** As cenas do vídeo final (só quando tem mais de uma mídia). */
    val cenas: List<CenaPlano> = ArrayList<CenaPlano>().apply {
        for (i in trechos.indices) {
            val m = trechos[i].midia
            if (m < 0 || m >= midias.size) continue
            if (isNotEmpty() && trechos[i - 1].midia == m) this[size - 1] = CenaPlano(size - 1, last().midia, last().inicio, comecos[i + 1])
            else add(CenaPlano(size, midias[m], comecos[i], comecos[i + 1]))
        }
    }

    fun cenaEm(t: Double): CenaPlano? = if (cenas.isEmpty()) null else cenas[cenas.indexOfLast { t >= it.inicio - 0.0005 }.coerceAtLeast(0)]

    /** O trecho que está passando no segundo [s] do vídeo final. */
    fun trechoNaSaida(s: Double): Int {
        for (i in trechos.indices) if (s < comecos[i + 1]) return i
        return (trechos.size - 1).coerceAtLeast(0)
    }

    /** Um instante do vídeo final de volta para o vídeo original (o contrário de [paraSaida]). */
    fun paraEntrada(s: Double): Double {
        if (trechos.isEmpty()) return 0.0
        val i = trechoNaSaida(s.coerceAtLeast(0.0))
        val x = trechos[i]
        return (x.inicio + (s - comecos[i]) * vel(i)).coerceIn(x.inicio, x.fim)
    }

    /** Converte um instante do vídeo original para o vídeo final (depois dos cortes e da velocidade). */
    fun paraSaida(t: Double): Double {
        for (i in desde until trechos.size) if (t >= trechos[i].inicio && t <= trechos[i].fim) return comecos[i] + (t - trechos[i].inicio) / vel(i)
        // caiu num pedaço cortado: vai para o começo do próximo que ficou
        var melhor = -1
        for (i in desde until trechos.size) if (trechos[i].inicio > t && (melhor < 0 || trechos[i].inicio < trechos[melhor].inicio)) melhor = i
        return if (melhor >= 0) comecos[melhor] else duracaoSaida
    }

    /** Começo e fim de uma palavra no vídeo final, sem escapar para o trecho de outra mídia. */
    fun palavra(de: Double, ate: Double): Pair<Double, Double> {
        if (midias.isEmpty()) return paraSaida(de).let { it to maxOf(paraSaida(ate), it + 0.12) }
        val meio = (de + ate) / 2
        val i = trechos.indices.minByOrNull { k -> val x = trechos[k]; if (meio < x.inicio) x.inicio - meio else if (meio > x.fim) meio - x.fim else 0.0 } ?: return 0.0 to 0.12
        val x = trechos[i]
        val a = comecos[i] + (de.coerceIn(x.inicio, x.fim) - x.inicio) / vel(i)
        val b = comecos[i] + (ate.coerceIn(x.inicio, x.fim) - x.inicio) / vel(i)
        return a to maxOf(b, a + 0.12)
    }
}

object Analise {
    private val MULETAS = setOf(
        "éé", "ééé", "éééé", "eee", "ehh", "ehhh", "hum", "humm", "hmm", "hmmm", "hm", "hã", "hãã",
        "ãã", "ããã", "ahn", "ann", "uhm", "uh", "uhh", "ah", "ahh", "eh", "é", "tipo",
    )
    // Estas só saem quando estão soltas entre pausas ("é" e "tipo" também são palavras normais).
    private val SO_ISOLADAS = setOf("é", "eh", "ah", "tipo")

    // Só palavras que carregam peso de verdade (nada de "hoje", "agora", "sempre"...).
    private val FORTES = setOf(
        "dinheiro", "grátis", "gratis", "segredo", "segredos", "erro", "erros", "atenção", "cuidado",
        "proibido", "garantido", "lucro", "vendas", "faturamento", "milhão", "milhões", "resultado",
        "resultados", "dica", "dicas", "sucesso", "clientes", "desconto", "promoção", "promocao",
    )

    private val EMOJIS = mapOf(
        "dinheiro" to "💰", "lucro" to "💰", "venda" to "💸", "vendas" to "💸", "fogo" to "🔥",
        "incrível" to "🤯", "incrivel" to "🤯", "segredo" to "🤫", "segredos" to "🤫", "atenção" to "⚠️",
        "cuidado" to "⚠️", "erro" to "❌", "erros" to "❌", "certo" to "✅", "sucesso" to "🏆",
        "rápido" to "⚡", "rapido" to "⚡", "amor" to "❤️", "ideia" to "💡", "dica" to "💡", "dicas" to "💡",
        "tempo" to "⏰", "hoje" to "📅", "celular" to "📱", "foco" to "🎯", "resultado" to "📈",
        "resultados" to "📈", "clientes" to "🤝", "cliente" to "🤝", "nunca" to "🚫", "proibido" to "🚫",
        "olha" to "👀", "veja" to "👀", "vídeo" to "🎬", "video" to "🎬", "música" to "🎵", "casa" to "🏠",
        "comida" to "🍽️", "café" to "☕", "carro" to "🚗", "viagem" to "✈️", "praia" to "🏖️", "treino" to "💪", "academia" to "💪", "força" to "💪",
        "coração" to "❤️", "feliz" to "😄", "triste" to "😢", "medo" to "😱", "raiva" to "😡", "risada" to "😂", "engraçado" to "😂", "chorar" to "😭",
        "festa" to "🎉", "parabéns" to "🎉", "presente" to "🎁", "grátis" to "🎁", "gratis" to "🎁", "promoção" to "🏷️", "desconto" to "🏷️", "compra" to "🛒", "comprar" to "🛒", "loja" to "🛍️",
        "trabalho" to "💼", "empresa" to "🏢", "estudar" to "📚", "livro" to "📖", "escola" to "🏫", "pergunta" to "❓", "pensa" to "🤔", "mundo" to "🌎", "deus" to "🙏", "obrigado" to "🙏", "obrigada" to "🙏",
        "cachorro" to "🐶", "gato" to "🐱", "bebê" to "👶", "família" to "👨‍👩‍👧", "amigo" to "🫂", "beleza" to "✨", "cabelo" to "💇", "roupa" to "👗", "sol" to "☀️", "chuva" to "🌧️", "noite" to "🌙",
        "comentário" to "💬", "comenta" to "💬", "link" to "🔗", "salva" to "🔖", "compartilha" to "📤", "seguir" to "➕", "segue" to "➕",
    )

    private val VICIOS = setOf("né", "ne", "tá", "ta", "então", "entao", "daí", "dai", "aí", "ai", "assim", "sabe", "entendeu", "ok", "beleza", "bom", "bem", "tipo", "enfim", "certo")

    /** O título que o app escreve sozinho: o começo da fala. */
    fun tituloDaFala(mantidas: List<Whisper.Palavra>): String =
        mantidas.filter { !it.escondida }.let { l ->
            // para no fim da primeira frase: meia frase emendada na outra não faz sentido escrita
            val fim = l.take(8).indexOfFirst { it.escrita.trimEnd().lastOrNull() in setOf('.', '!', '?') }
            l.take(if (fim >= 2) fim + 1 else 6)
        }.joinToString(" ") { it.escrita }.trimEnd('.', ',', '!')

    fun normal(s: String) = s.lowercase().trim { !it.isLetterOrDigit() }
    fun emojiPara(s: String) = EMOJIS[normal(s)]
    fun forte(s: String): Boolean {
        val n = normal(s)
        // Só números e palavras realmente fortes (antes pegava qualquer palavra comprida).
        val digitos = n.count { it.isDigit() }
        return (digitos >= 2 || (digitos >= 1 && ('%' in s || "r$" in n))) || n in FORTES
    }

    /** Decide o que sai do vídeo: pausas, "éé"/"hum" e repetições. */
    fun planejar(palavras: List<Whisper.Palavra>, duracao: Double, pr: Projeto, velocidade: Float): Pair<Plano, List<Whisper.Palavra>> {
        val (plano, mantidas) = planejarTudo(palavras, duracao, pr, velocidade)
        // o que a pessoa mudou só num pedaço vem por cima do que o app decidiu
        val (feito, ficam) = Partes.aplicar(plano, mantidas, pr.partes)
        // o efeito do final entra depois da última palavra, e não em cima dela
        return Fechamentos.comFolga(feito, ficam, palavras, duracao, pr) to ficam
    }

    private fun planejarTudo(palavras: List<Whisper.Palavra>, duracao: Double, pr: Projeto, velocidade: Float): Pair<Plano, List<Whisper.Palavra>> {
        if (pr.midias.isNotEmpty()) return planejarVarias(palavras, pr, velocidade)
        val dur = if (duracao > 0) duracao else (palavras.lastOrNull()?.fim ?: 1.0) + 0.5
        val (trechos, mantidas) = cortar(palavras, 0.0, dur, pr.cortesGerais())
        return Plano(trechos, velocidade) to mantidas
    }

    /** Tem fala de verdade neste pedaço? (duas palavras soltas costumam ser barulho entendido errado) */
    fun temFala(palavras: List<Whisper.Palavra>, m: Midia): Boolean = falaDe(palavras, m).count { !it.aMao } >= 3

    /** As palavras que estão no pedaço usado de uma mídia. */
    fun falaDe(palavras: List<Whisper.Palavra>, m: Midia): List<Whisper.Palavra> {
        if (m.foto || m.mudo) return emptyList()
        val a = m.offset + m.inicio
        val b = m.offset + m.fim
        return palavras.filter { val meio = (it.inicio + it.fim) / 2; meio >= a && meio <= b }
    }

    /**
     * Várias mídias: cada vídeo com fala tem as pausas cortadas; foto e vídeo sem fala ficam inteiros.
     * Com música, as trocas sem fala caem em cima da batida.
     */
    private fun planejarVarias(palavras: List<Whisper.Palavra>, pr: Projeto, velocidade: Float): Pair<Plano, List<Whisper.Palavra>> {
        val trechos = ArrayList<Trecho>()
        val ficam = ArrayList<Whisper.Palavra>()
        val bat = if (pr.musica && pr.naBatida && pr.bpmMusica > 40f) 60.0 / pr.bpmMusica else 0.0
        val fase = pr.faseMusica.toDouble()
        var saida = 0.0
        pr.midias.forEachIndexed { k, m ->
            val a = m.offset + m.inicio
            var b = m.offset + m.fim
            val fala = falaDe(palavras, m)
            val v = if (m.foto) 1f else m.velocidade?.toFloatOrNull() ?: velocidade
            if (fala.count { !it.aMao } >= 3) {
                val (tr, mant) = cortar(fala, a, b, pr.cortesDe(m))
                tr.forEach { trechos += it.copy(midia = k); saida += (it.fim - it.inicio) / v }
                ficam += mant
            } else {
                if (bat > 0) {
                    // a próxima cena entra na batida mais perto do fim escolhido
                    val alvo = saida + (b - a) / v
                    val limite = m.offset + m.dur - (if (m.foto) 0.0 else 0.04)
                    var n = Math.round((alvo - fase) / bat).toDouble()
                    while (a + (fase + n * bat - saida) * v > limite && n > 0) n--
                    val novo = a + (fase + n * bat - saida) * v
                    if (novo - a >= 0.5 && kotlin.math.abs(novo - b) <= bat * v * 1.05) b = novo
                }
                trechos += Trecho(a, maxOf(b, a + 0.2), k)
                saida += maxOf(b - a, 0.2) / v
                ficam += fala
            }
        }
        return Plano(trechos, velocidade, pr.midias) to ficam
    }

    /** Corta pausas, "éé" e repetições entre os segundos [ini] e [dur]. */
    private fun cortar(palavras: List<Whisper.Palavra>, ini: Double, dur: Double, pr: AjusteCortes): Pair<List<Trecho>, List<Whisper.Palavra>> {
        // só legenda escrita à mão: ninguém fala, então não há pausa para cortar
        if (palavras.all { it.aMao }) return listOf(Trecho(ini, dur)) to palavras
        val remover = BooleanArray(palavras.size)
        for (i in palavras.indices) {
            if (palavras[i].aMao) continue
            val n = normal(palavras[i].texto)
            if (pr.tirarMuletas && n in MULETAS) {
                if (n !in SO_ISOLADAS) remover[i] = true
                else {
                    val antes = if (i > 0) palavras[i].inicio - palavras[i - 1].fim else 1.0
                    val depois = if (i < palavras.size - 1) palavras[i + 1].inicio - palavras[i].fim else 1.0
                    if (antes >= 0.25 && depois >= 0.25) remover[i] = true
                }
            }
            if (pr.tirarVicios && n in VICIOS) {
                // só sai quando está solto: no meio da frase pode fazer parte do que a pessoa quis dizer
                val antes = if (i > 0) palavras[i].inicio - palavras[i - 1].fim else 1.0
                val depois = if (i < palavras.size - 1) palavras[i + 1].inicio - palavras[i].fim else 1.0
                if (antes >= 0.12 && depois >= 0.12) remover[i] = true
            }
            if (pr.tirarRepeticoes && i < palavras.size - 1 && n.isNotEmpty() &&
                n == normal(palavras[i + 1].texto) && palavras[i + 1].inicio - palavras[i].fim < 0.7
            ) remover[i] = true
        }
        val mantidas = palavras.filterIndexed { i, _ -> !remover[i] }
        val limiarBase = when (pr.intensidadeCortes) { "minimo" -> 1.6; "leve" -> 0.9; "forte" -> 0.35; "turbo" -> 0.22; else -> 0.55 }
        // respiro: quanto silêncio sobra antes e depois da fala (50 = normal)
        val folga = (pr.respiroCortes / 50.0).coerceIn(0.2, 2.0)
        val antes = 0.10 * folga
        val depois = 0.18 * folga
        val limiar = maxOf(limiarBase, antes + depois + 0.06)

        val cortes = mutableListOf<Trecho>()
        palavras.forEachIndexed { i, w -> if (remover[i]) cortes += Trecho(w.inicio - 0.03, w.fim + 0.03) }
        if (pr.cortarPausas && mantidas.isNotEmpty()) {
            if (mantidas.first().inicio - antes - ini > 0.3) cortes += Trecho(ini, mantidas.first().inicio - antes)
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
            if (e - s > 0.05) Trecho(maxOf(ini, s), minOf(dur, e)) else null
        }.sortedBy { it.inicio }

        val trechos = mutableListOf<Trecho>()
        var pos = ini
        for (c in ajustados) {
            if (c.inicio > pos) trechos += Trecho(pos, c.inicio)
            pos = maxOf(pos, c.fim)
        }
        if (dur > pos) trechos += Trecho(pos, dur)
        val finais = trechos.filter { it.fim - it.inicio >= 0.12 }.ifEmpty { listOf(Trecho(ini, dur)) }
        return finais to mantidas
    }

    /** Agrupa as palavras em frases curtas para a legenda. */
    fun frases(todas: List<Whisper.Palavra>, plano: Plano, estilo: String, amostra: Boolean = true, /** O tamanho de frase de cada vídeo, quando ele tem legenda própria. */ doVideo: (Midia) -> String = { estilo }): List<Frase> {
        // a amostra do começo tem a sua própria legenda
        if (amostra && plano.abertura && plano.trechos.size > 1) {
            val x = plano.trechos[0]
            val dela = todas.filter { (it.inicio + it.fim) / 2 in x.inicio..x.fim }
            return frases(dela, Plano(listOf(x), plano.velocidade, plano.midias), estilo, false, doVideo) + frases(todas, plano, estilo, false, doVideo)
        }
        // a palavra que a pessoa tirou da legenda continua no vídeo, só não aparece escrita
        val mantidas = todas.filter { !it.escondida && it.escrita.isNotEmpty() }
        fun limites(estilo: String): Pair<Int, Int> {
            val escolhido = estilo.removePrefix("n:").toIntOrNull()
            val max = escolhido ?: when (estilo) { "viral", "publicitario" -> 3; "podcast" -> 7; else -> 5 }
            return max to (escolhido?.let { it * 7 + 4 } ?: when (estilo) { "viral", "publicitario" -> 18; "podcast" -> 42; else -> 30 })
        }
        val geral = limites(estilo)
        val porVideo = plano.midias.filter { it.legenda != null || it.estilo != null }.associate { it.id to limites(doVideo(it)) }
        val out = mutableListOf<Frase>()
        var atual = mutableListOf<PalavraSaida>()
        var letras = 0
        for ((i, w) in mantidas.withIndex()) {
            val (ini, fim) = plano.palavra(w.inicio, w.fim)
            val (max, maxLetras) = if (porVideo.isEmpty()) geral else porVideo[plano.cenaEm(ini + 0.01)?.midia?.id] ?: geral
            val ps = PalavraSaida(w.escrita, ini, fim, forte(w.escrita))
            if (atual.isNotEmpty()) {
                val prev = mantidas[i - 1]
                // cena nova começa frase nova: a legenda não atravessa a troca
                val outraCena = plano.cenas.size > 1 && plano.cenaEm(ini + 0.01) !== plano.cenaEm(atual.last().inicio + 0.01)
                val pausa = if (outraCena) 9.0 else w.inicio - prev.fim
                val fimFrase = prev.texto.trimEnd().let { it.endsWith(".") || it.endsWith("?") || it.endsWith("!") }
                val cheia = atual.size >= max || letras + ps.texto.length > maxLetras
                if (cheia || pausa > 0.6 || fimFrase) {
                    // "para vender DE | mais": a palavrinha de ligação desce junto com a próxima, como faz quem edita à mão
                    val solta = atual.lastOrNull()?.takeIf { cheia && pausa <= 0.6 && !fimFrase && atual.size >= 2 && normal(it.texto) in LIGACOES }
                    if (solta != null) atual.removeAt(atual.size - 1)
                    out += Frase(umDestaque(atual))
                    atual = mutableListOf()
                    letras = 0
                    if (solta != null) { atual += solta; letras = solta.texto.length + 1 }
                }
            }
            atual += ps
            letras += ps.texto.length + 1
        }
        if (atual.isNotEmpty()) out += Frase(umDestaque(atual))
        return out
    }

    private val LIGACOES = setOf(
        "de", "do", "da", "dos", "das", "o", "a", "os", "as", "um", "uma", "e", "ou", "em", "no", "na", "nos", "nas", "com", "por", "pra", "para", "pro", "que", "se", "mas", "ao", "à", "seu", "sua", "meu", "minha",
        "the", "of", "to", "and", "in", "el", "la", "los", "las", "y", "en", "con", "le", "les", "et", "du", "des",
    )

    /** Uma palavra em destaque por vez na tela: duas cores fortes juntas não destacam nada. Número ganha de palavra. */
    private fun umDestaque(ps: List<PalavraSaida>): List<PalavraSaida> {
        if (ps.count { it.forte } <= 1) return ps
        val escolhida = ps.firstOrNull { it.forte && it.texto.any { c -> c.isDigit() } } ?: ps.last { it.forte }
        return ps.map { if (it.forte && it !== escolhida) it.copy(forte = false) else it }
    }

    private val BOAS = setOf(
        "grátis", "gratis", "lucro", "ganhar", "ganhei", "ganha", "dinheiro", "vendas", "vender", "desconto", "promoção", "sucesso", "melhor", "certo", "resultado", "resultados", "consegui", "venceu", "vitória", "barato", "novo", "nova", "sim", "aprovado",
        "free", "win", "money", "best", "gratuit", "gagner", "ganar", "dinero", "mejor",
    )
    private val RUINS = setOf(
        "erro", "erros", "errado", "nunca", "perder", "perdi", "perdeu", "proibido", "cuidado", "pior", "caro", "golpe", "mentira", "medo", "ruim", "problema", "morreu", "morri", "derrota", "falência", "dívida", "pare",
        "never", "worst", "wrong", "lose", "peor", "nunca", "perdre", "jamais",
    )

    /** Verde para coisa boa e número, vermelho para coisa ruim, 0 para o resto. */
    fun sentido(s: String): Int {
        val n = normal(s)
        return when {
            n in RUINS -> 0xFFFF3B3B.toInt()
            n in BOAS || n.any { it.isDigit() } -> 0xFF38F26A.toInt()
            else -> 0
        }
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
