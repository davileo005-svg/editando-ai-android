package ai.editando.app.ui

import ai.editando.app.Whisper
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Acha os melhores pedaços do vídeo pelo que é dito e pela energia do som. É o que a edição automática usa para
 * fazer a versão curta e para começar pelo trecho mais forte.
 */
object Momentos {
    /** Uma frase inteira da fala, no tempo do vídeo original. */
    class Trechinho(val de: Double, val ate: Double, val texto: String, val nota: Double)

    private val CURIOSO = setOf(
        "segredo", "segredos", "ninguém", "descobri", "descobre", "verdade", "erro", "erros", "nunca", "imagina", "acredita", "acreditar", "incrível", "absurdo", "cuidado", "atenção", "proibido", "porque", "motivo",
        "secret", "nobody", "never", "truth", "mistake", "secreto", "nadie", "nunca", "verdad", "error", "jamais", "personne", "vérité",
    )
    private val PESSOAL = setOf("você", "vocês", "eu", "you", "your", "tú", "usted", "vous", "tu")
    private val FRACO = setOf("então", "né", "tipo", "enfim", "tá", "bom", "ok", "oi", "olá", "pessoal", "galera", "hoje")

    /** A altura do som a cada décimo de segundo, de 0 (o mais baixo do vídeo) a 1 (o mais alto). */
    fun energia(a: FloatArray, taxa: Int): FloatArray {
        val n = taxa / 10
        if (a.size < n * 4) return FloatArray(0)
        val r = FloatArray(a.size / n) { i -> var s = 0.0; for (k in i * n until (i + 1) * n) s += a[k] * a[k]; ln(max(1e-5, sqrt(s / n))).toFloat() }
        val ord = r.sorted()
        val lo = ord[(ord.size * 0.10).toInt()]
        val hi = ord[(ord.size * 0.97).toInt().coerceAtMost(ord.size - 1)]
        return FloatArray(r.size) { if (hi - lo < 0.2f) 0.5f else ((r[it] - lo) / (hi - lo)).coerceIn(0f, 1f) }
    }

    private fun media(e: FloatArray, de: Double, ate: Double): Double {
        if (e.isEmpty()) return 0.5
        val a = (de * 10).toInt().coerceIn(0, e.size - 1)
        val b = (ate * 10).toInt().coerceIn(a + 1, e.size)
        var s = 0.0
        for (i in a until b) s += e[i]
        return s / (b - a)
    }

    /** Junta a fala em frases inteiras e dá uma nota para cada uma. */
    fun frases(ps: List<Whisper.Palavra>, energia: FloatArray): List<Trechinho> {
        val out = ArrayList<Trechinho>()
        var atual = ArrayList<Whisper.Palavra>()
        fun fechar() {
            if (atual.isEmpty()) return
            val l = atual
            atual = ArrayList()
            val ditas = l.map { Analise.normal(it.texto) }
            val dura = l.last().fim - l.first().inicio
            var n = media(energia, l.first().inicio, l.last().fim) * 1.4
            n += min(2, ditas.count { it in CURIOSO }) * 0.7
            n += min(2, l.count { Analise.forte(it.texto) }) * 0.5
            if (ditas.any { it in PESSOAL }) n += 0.3
            if (l.last().texto.trimEnd().endsWith("?")) n += 0.6
            if (l.last().texto.trimEnd().endsWith("!")) n += 0.3
            n -= ditas.take(2).count { it in FRACO } * 0.35
            // muito curta não diz nada; muito comprida cansa
            n -= if (dura < 1.2) 0.6 else if (dura > 9) 0.4 else 0.0
            out += Trechinho(l.first().inicio, l.last().fim, l.joinToString(" ") { it.texto.trim() }, n)
        }
        for (w in ps) {
            if (atual.isNotEmpty()) {
                val u = atual.last()
                if (u.texto.trimEnd().lastOrNull() in setOf('.', '!', '?') || w.inicio - u.fim > 0.9 || (atual.size >= 28 && w.inicio - u.fim > 0.25)) fechar()
            }
            atual.add(w)
        }
        fechar()
        return out
    }

    /** O pedaço que mais chama atenção para abrir o vídeo (2 a 6 segundos). Nulo quando ele já é o começo, ou quando nada se destaca. */
    fun maisForte(fs: List<Trechinho>): Pair<Double, Double>? {
        if (fs.size < 4) return null
        val cabe = fs.filter { it.ate - it.de in 1.4..6.5 }
        val m = cabe.maxByOrNull { it.nota } ?: return null
        // já está no começo: não há o que adiantar. Na última frase, entregaria o final.
        if (fs.indexOf(m) <= 1 || fs.indexOf(m) == fs.lastIndex) return null
        val normal = fs.map { it.nota }.average()
        return if (m.nota < normal + 0.35) null else max(0.0, m.de - 0.08) to m.ate + 0.12
    }

    /** Quanto dura uma sequência de frases depois de tirar os silêncios entre elas. */
    private fun dura(fs: List<Trechinho>, i: Int, j: Int): Double {
        var s = 0.0
        for (k in i..j) s += fs[k].ate - fs[k].de + (if (k > i) min(0.35, max(0.0, fs[k].de - fs[k - 1].ate)) else 0.0)
        return s
    }

    /**
     * Um pedaço seguido, de até [alvo] segundos, que começa e termina em frase inteira. É como fazem os bons cortes:
     * juntar frases soltas de lugares diferentes deixa o vídeo sem pé nem cabeça.
     */
    fun janela(fs: List<Trechinho>, alvo: Double): Pair<Double, Double>? {
        if (fs.isEmpty() || dura(fs, 0, fs.lastIndex) <= alvo * 1.08) return null
        var melhor: Pair<Int, Int>? = null
        var topo = -99.0
        for (i in fs.indices) {
            var j = i
            while (j + 1 < fs.size && dura(fs, i, j + 1) <= alvo) j++
            val d = dura(fs, i, j)
            if (d > alvo * 1.35 && j == i) continue
            var peso = 0.0
            for (k in i..j) peso += fs[k].nota * (fs[k].ate - fs[k].de)
            var n = peso / max(0.5, d)
            // a primeira frase é a que segura a pessoa; e a janela deve usar bem o tempo pedido
            n += fs[i].nota * 0.45
            n -= max(0.0, 0.75 - d / alvo) * 2.0
            if (i == 0) n += 0.15
            if (n > topo) { topo = n; melhor = i to j }
        }
        val (i, j) = melhor ?: return null
        return max(0.0, fs[i].de - 0.12) to fs[j].ate + 0.25
    }

    /** Os melhores momentos: as frases mais fortes com a vizinha que dá sentido a elas, na ordem em que foram ditas. */
    fun melhores(fs: List<Trechinho>, total: Double): List<Pair<Double, Double>>? {
        val inteiro = if (fs.isEmpty()) 0.0 else dura(fs, 0, fs.lastIndex)
        val alvo = (inteiro * 0.45).coerceIn(20.0, 75.0)
        if (inteiro < 30 || inteiro <= alvo * 1.15 || total < 30) return null
        val ficam = java.util.TreeSet<Int>()
        fun soma() = ficam.sumOf { fs[it].ate - fs[it].de }
        // quem abre a conversa fica, para dar o assunto
        ficam += 0
        for (k in fs.indices.sortedByDescending { fs[it].nota }) {
            if (soma() >= alvo) break
            ficam += k
            if (k > 0 && fs[k].ate - fs[k].de < 3.0 && soma() < alvo) ficam += k - 1
        }
        return juntar(ficam.map { fs[it].de - 0.10 to fs[it].ate + 0.18 })
    }

    /** Sem fala (jogo, esporte, paisagem): os picos de som são onde as coisas acontecem. */
    fun picos(e: FloatArray, total: Double, alvo: Double): List<Pair<Double, Double>>? {
        if (total <= alvo * 1.15 || e.size < 40) return null
        val cada = if (alvo <= 16) 3.5 else 5.0
        val quantos = max(1, (alvo / cada).toInt())
        val janela = (cada * 10).toInt()
        val nota = DoubleArray(max(1, e.size - janela)) { i -> var s = 0.0; var m = 0f; for (k in i until i + janela) { s += e[k]; if (e[k] > m) m = e[k] }; s / janela * 0.5 + m * 0.3 + max(0f, e[min(e.size - 1, i + janela / 2)] - e[i]) * 0.4 }
        val ini = ArrayList<Int>()
        for (i in nota.indices.sortedByDescending { nota[it] }) {
            if (ini.size >= quantos) break
            if (ini.none { abs(it - i) < janela }) ini += i
        }
        return juntar(ini.sorted().map { it / 10.0 to min(total, it / 10.0 + cada) })
    }

    private fun juntar(l: List<Pair<Double, Double>>): List<Pair<Double, Double>> {
        val out = ArrayList<Pair<Double, Double>>()
        for ((a, b) in l) if (out.isNotEmpty() && a - out.last().second < 0.5) out[out.size - 1] = out.last().first to max(b, out.last().second) else out += max(0.0, a) to b
        return out
    }

    /** O que tem de sair para só ficarem os pedaços [ficam], dentro de cada um dos [limites]. */
    fun oQueSai(ficam: List<Pair<Double, Double>>, limites: List<Pair<Double, Double>>): List<Pair<Double, Double>> {
        val out = ArrayList<Pair<Double, Double>>()
        for ((ini, fim) in limites) {
            var t = ini
            for ((a, b) in ficam.sortedBy { it.first }) {
                if (b <= t || a >= fim) continue
                if (a - t > 0.15) out += t to a
                t = max(t, b)
            }
            if (fim - t > 0.15) out += t to fim
        }
        return out
    }
}
