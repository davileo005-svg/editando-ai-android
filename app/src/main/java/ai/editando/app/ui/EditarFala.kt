package ai.editando.app.ui

import ai.editando.app.Whisper

/** Marca invisível na frente de uma palavra que a pessoa tirou da legenda. */
private const val ESCONDE = '\u2060'
/** Marca invisível de uma legenda escrita pela pessoa onde ninguém fala: não conta como fala na hora de cortar as pausas. */
private const val A_MAO = '\u2063'

/** A pessoa tirou esta palavra da legenda. A fala continua no vídeo, só não aparece escrita. */
val Whisper.Palavra.escondida: Boolean get() = texto.trimStart().startsWith(ESCONDE)

/** Escrita pela pessoa num pedaço sem fala. */
val Whisper.Palavra.aMao: Boolean get() = A_MAO in texto.take(3)

/** O texto que aparece na tela (sem as marcas). */
val Whisper.Palavra.escrita: String get() = texto.trim().trimStart(ESCONDE, A_MAO).trim()

/**
 * Mexer nas palavras da legenda: tirar, trazer de volta e adicionar.
 *
 * A palavra tirada não some da lista: se sumisse, o app acharia que ali ficou um silêncio e cortaria a fala do vídeo.
 */
object EditarFala {
    fun tirar(l: List<Whisper.Palavra>, quais: Collection<Int>): List<Whisper.Palavra> =
        l.mapIndexed { i, w -> if (i in quais && !w.escondida) w.copy(texto = ESCONDE + w.texto.trim()) else w }.filterIndexed { i, w -> !(i in quais && w.aMao) }

    fun trazer(l: List<Whisper.Palavra>, quais: Collection<Int>): List<Whisper.Palavra> =
        l.mapIndexed { i, w -> if (i in quais && w.escondida) w.copy(texto = w.escrita) else w }

    private fun separar(texto: String) = texto.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }

    /** Troca o que está escrito, mantendo a pontuação que vinha grudada e a marca de quem escreveu. */
    fun trocar(w: Whisper.Palavra, novo: String): Whisper.Palavra {
        val pontas = charArrayOf(',', '.', '!', '?', ';', ':')
        val fim = w.texto.trim().takeLastWhile { it in pontas }
        val limpo = novo.trim()
        // quem digitou a pontuação sabe o que quer; quem não digitou fica com a que já estava
        return w.copy(texto = (if (w.aMao) A_MAO.toString() else "") + limpo + if (limpo.lastOrNull()?.let { it in pontas } == true) "" else fim)
    }

    /** Quanto tempo uma palavra pede, pelo tamanho dela. */
    private fun tempoDe(p: String) = 0.16 + 0.035 * p.length

    /**
     * Põe [texto] depois da palavra [i] ([depois] = falso: antes dela). Usa o silêncio vizinho quando tem;
     * senão divide o tempo com a palavra de lado, para nada ficar por cima de nada.
     */
    fun adicionar(l: List<Whisper.Palavra>, i: Int, texto: String, depois: Boolean): List<Whisper.Palavra> {
        val novas = separar(texto)
        if (novas.isEmpty() || i !in l.indices) return l
        val base = l[i]
        val quer = novas.sumOf { tempoDe(it) }
        val ini: Double
        val fim: Double
        val vizinha: Whisper.Palavra
        if (depois) {
            val limite = l.getOrNull(i + 1)?.inicio ?: (base.fim + quer)
            val livre = (limite - base.fim).coerceAtLeast(0.0)
            if (livre >= minOf(quer, 0.25)) {
                ini = base.fim; fim = base.fim + minOf(quer, livre); vizinha = base
            } else {
                val meio = base.inicio + (base.fim - base.inicio) * parte(listOf(base.escrita), novas)
                ini = meio; fim = maxOf(limite, meio + 0.08).coerceAtMost(maxOf(base.fim, limite)); vizinha = base.copy(fim = meio)
            }
        } else {
            val limite = l.getOrNull(i - 1)?.fim ?: 0.0
            val livre = (base.inicio - limite).coerceAtLeast(0.0)
            if (livre >= minOf(quer, 0.25)) {
                fim = base.inicio; ini = base.inicio - minOf(quer, livre); vizinha = base
            } else {
                val meio = base.inicio + (base.fim - base.inicio) * parte(novas, listOf(base.escrita))
                ini = base.inicio; fim = meio; vizinha = base.copy(inicio = meio)
            }
        }
        val meioDaFrase = espalhar(novas, ini, fim)
        return l.subList(0, i) + (if (depois) listOf(vizinha) + meioDaFrase else meioDaFrase + vizinha) + l.subList(i + 1, l.size)
    }

    private fun parte(a: List<String>, b: List<String>): Double {
        val x = a.sumOf { tempoDe(it) }
        return x / (x + b.sumOf { tempoDe(it) })
    }

    private fun espalhar(ps: List<String>, ini: Double, fim: Double): List<Whisper.Palavra> {
        val total = ps.sumOf { tempoDe(it) }
        var t = ini
        return ps.map { p -> val d = (fim - ini) * tempoDe(p) / total; Whisper.Palavra(p, t, t + d).also { t += d } }
    }

    /** Uma legenda nova, escrita pela pessoa, a partir do segundo [quando] (tempo do vídeo original). Nunca passa por cima de outra. */
    fun nova(l: List<Whisper.Palavra>, texto: String, quando: Double, limite: Double): List<Whisper.Palavra> {
        val ps = separar(texto)
        if (ps.isEmpty()) return l
        // caiu em cima de uma palavra: entra logo depois dela
        val emCima = l.indexOfFirst { quando >= it.inicio && quando < it.fim }
        if (emCima >= 0) return adicionar(l, emCima, texto, true)
        val prox = l.filter { it.inicio >= quando }.minOfOrNull { it.inicio } ?: Double.MAX_VALUE
        // escrita para ler, não para acompanhar a voz: fica mais tempo na tela
        val fim = minOf(quando + maxOf(1.2, ps.sumOf { tempoDe(it) * 1.5 }), prox, maxOf(limite, quando + 0.3))
        val novas = espalhar(ps, quando, maxOf(fim, quando + 0.1)).map { it.copy(texto = A_MAO + it.texto) }
        val onde = l.indexOfFirst { it.inicio >= quando }.let { if (it < 0) l.size else it }
        return l.subList(0, onde) + novas + l.subList(onde, l.size)
    }
}
