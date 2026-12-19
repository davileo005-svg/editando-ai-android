package ai.editando.app

import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min

/**
 * Sincroniza a legenda com a voz de verdade.
 *
 * O reconhecimento de fala acerta as palavras, mas o tempo de cada uma pode vir adiantado
 * ou atrasado. Aqui o app "ouve" o áudio: mede onde tem voz (a cada 10 ms) e, frase por frase,
 * espalha as palavras só pelos trechos com voz, proporcional ao tamanho de cada palavra.
 * Resultado: a palavra aparece quando ela é dita, e nunca no silêncio.
 */
object Sincronia {
    private const val QUADRO = 160 // 10 ms em 16 kHz
    private const val PASSO = 0.01
    private val VOGAIS = "aeiouáéíóúâêôãõàüyAEIOUÁÉÍÓÚÂÊÔÃÕÀÜY"

    /** Onde tem voz, quadro a quadro de 10 ms. */
    fun voz(audio: FloatArray): BooleanArray {
        val n = audio.size / QUADRO
        if (n < 10) return BooleanArray(n)
        val db = FloatArray(n)
        for (f in 0 until n) {
            var soma = 0.0
            val ini = f * QUADRO
            for (k in ini until ini + QUADRO) {
                val v = audio[k]
                soma += v * v
            }
            db[f] = (10 * log10(soma / QUADRO + 1e-10)).toFloat()
        }
        val ordenado = db.sortedArray()
        val piso = ordenado[(n * 0.15).toInt()]
        val pico = ordenado[min(n - 1, (n * 0.95).toInt())]
        val limite = max(piso + 6f, piso + (pico - piso) * 0.32f)
        val v = BooleanArray(n) { db[it] > limite }
        // fecha buracos curtinhos (< 70 ms) e tira estalos soltos (< 40 ms)
        var f = 0
        while (f < n) {
            if (!v[f]) {
                var g = f
                while (g < n && !v[g]) g++
                if (f > 0 && g < n && g - f <= 7) for (k in f until g) v[k] = true
                f = g
            } else f++
        }
        f = 0
        while (f < n) {
            if (v[f]) {
                var g = f
                while (g < n && v[g]) g++
                if (g - f < 4) for (k in f until g) v[k] = false
                f = g
            } else f++
        }
        return v
    }

    private fun peso(texto: String): Double {
        val vog = texto.count { it in VOGAIS }
        val letras = texto.count { it.isLetterOrDigit() }
        // sílabas ~ vogais; números falados são longos
        val digitos = texto.count { it.isDigit() }
        return max(1.0, vog + letras * 0.15 + digitos * 1.5)
    }

    fun ajustar(palavras: List<Whisper.Palavra>, audio16k: FloatArray): List<Whisper.Palavra> {
        if (palavras.size < 2) return palavras
        val voz = voz(audio16k)
        if (voz.isEmpty()) return palavras
        val n = voz.size

        // 1) separa em frases pelo tempo do reconhecimento
        val frases = mutableListOf<IntRange>()
        var ini = 0
        for (i in 1..palavras.size) {
            val fimFrase = i == palavras.size ||
                palavras[i].inicio - palavras[i - 1].fim > 0.5 ||
                palavras[i - 1].texto.trimEnd().let { it.endsWith(".") || it.endsWith("?") || it.endsWith("!") } ||
                i - ini >= 12
            if (fimFrase) {
                frases += ini until i
                ini = i
            }
        }

        val inicios = DoubleArray(palavras.size) { palavras[it].inicio }
        val fins = DoubleArray(palavras.size) { palavras[it].fim }

        for ((k, fr) in frases.withIndex()) {
            val primeira = palavras[fr.first]
            val ultima = palavras[fr.last]
            val antes = if (k > 0) palavras[frases[k - 1].last].fim else 0.0
            val depois = if (k + 1 < frases.size) palavras[frases[k + 1].first].inicio else n * PASSO
            val lo = max(antes, primeira.inicio - 0.6)
            val hi = min(depois, ultima.fim + 0.6)
            if (hi <= lo) continue
            val fLo = (lo / PASSO).toInt().coerceIn(0, n - 1)
            val fHi = (hi / PASSO).toInt().coerceIn(0, n)
            val comVoz = ArrayList<Int>()
            for (q in fLo until fHi) if (voz[q]) comVoz += q
            val esperado = ultima.fim - primeira.inicio
            val duracaoVoz = comVoz.size * PASSO
            // pouca voz detectada (música alta, sussurro): mantém o tempo do reconhecimento
            if (duracaoVoz < 0.15 || duracaoVoz < esperado * 0.25) continue

            val pesos = fr.map { peso(palavras[it].texto) }
            val total = pesos.sum()
            var acum = 0.0
            val novos = DoubleArray(fr.count())
            for ((j, _) in fr.withIndex()) {
                val idx = ((acum / total) * comVoz.size).toInt().coerceIn(0, comVoz.size - 1)
                novos[j] = comVoz[idx] * PASSO
                acum += pesos[j]
            }
            // se a frase inteira "andou" demais, provavelmente pegou som de outra coisa: não mexe
            val deslocamento = kotlin.math.abs(novos[0] - primeira.inicio)
            if (deslocamento > 1.5) continue
            val fimVoz = (comVoz.last() + 1) * PASSO
            for ((j, i) in fr.withIndex()) {
                inicios[i] = novos[j] - 0.04 // aparece um tiquinho antes do som (parece mais certo)
                fins[i] = if (j + 1 < novos.size) novos[j + 1] else fimVoz
            }
        }

        // 2) garante ordem e tamanho mínimo
        val out = ArrayList<Whisper.Palavra>(palavras.size)
        var ultimo = -1.0
        for (i in palavras.indices) {
            val a = max(inicios[i], ultimo + 0.04).coerceAtLeast(0.0)
            val b = max(fins[i], a + 0.06)
            out += palavras[i].copy(inicio = a, fim = b)
            ultimo = a
        }
        return out
    }
}
