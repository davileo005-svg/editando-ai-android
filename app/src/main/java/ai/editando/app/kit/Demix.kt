package ai.editando.app.kit

import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos

/**
 * Separação em blocos do MDX-Net, igual ao Ultimate Vocal Remover:
 * blocos de ~6 s com 25% de sobreposição, janela Hann entre blocos e
 * "trim" de meio FFT nas pontas. O modelo devolve o instrumental; a voz é a mistura menos ele.
 */
class DemixMdx(
    private val e: EspectroMdx,
    private val rodar: (entrada: FloatArray, saida: FloatArray) -> Unit,
    private val compensar: Float = 1.022f,
    private val sobreposicao: Double = 0.25,
) {
    val trim = e.nFft / 2
    val chunk = e.chunk
    private val gen = chunk - 2 * trim
    private val passo = ((1 - sobreposicao) * chunk).toInt()

    fun total(n: Long): Long = trim + n + (gen + trim - (n % gen))

    fun blocos(n: Long): Int {
        val t = total(n)
        return ((t + passo - 1) / passo).toInt()
    }

    private fun hanning(tam: Int) = FloatArray(tam) {
        if (tam <= 1) 1f else (0.5 - 0.5 * cos(2 * PI * it / (tam - 1))).toFloat()
    }

    /**
     * mix: estéreo intercalado com n quadros. res (estéreo intercalado) e div (mono) com total(n) quadros, zerados.
     * Devolve false se foi cancelado.
     */
    fun executar(
        n: Long,
        mix: FloatBuffer,
        res: FloatBuffer,
        div: FloatBuffer,
        aoBloco: (feito: Int, total: Int) -> Unit,
        cancelado: () -> Boolean,
    ): Boolean {
        val total = total(n)
        val qtd = blocos(n)
        val esq = FloatArray(chunk)
        val dir = FloatArray(chunk)
        val espec = FloatArray(4 * e.dimF * e.dimT)
        val pred = FloatArray(4 * e.dimF * e.dimT)
        val oe = FloatArray(chunk)
        val od = FloatArray(chunk)
        val janelaCheia = hanning(chunk)
        var feito = 0
        var i = 0L
        while (i < total) {
            if (cancelado()) return false
            val fim = minOf(i + chunk, total)
            val real = (fim - i).toInt()
            val w = if (real == chunk) janelaCheia else hanning(real)
            for (k in 0 until chunk) {
                val j = i + k - trim // índice no áudio original
                if (k < real && j >= 0 && j < n) {
                    esq[k] = mix.get((2 * j).toInt())
                    dir[k] = mix.get((2 * j + 1).toInt())
                } else {
                    esq[k] = 0f; dir[k] = 0f
                }
            }
            e.direto(esq, dir, espec)
            // Zera as 3 primeiras faixas de frequência (como o UVR faz).
            for (c in 0 until 4) for (f in 0 until 3) {
                val base = (c * e.dimF + f) * e.dimT
                java.util.Arrays.fill(espec, base, base + e.dimT, 0f)
            }
            rodar(espec, pred)
            e.inverso(pred, oe, od)
            for (k in 0 until real) {
                val p = (i + k).toInt()
                res.put(2 * p, res.get(2 * p) + oe[k] * w[k])
                res.put(2 * p + 1, res.get(2 * p + 1) + od[k] * w[k])
                div.put(p, div.get(p) + w[k])
            }
            feito++
            aoBloco(feito, qtd)
            i += passo
        }
        return true
    }

    /** Lê o instrumental do quadro j (0..n-1) já com a compensação de volume. */
    fun instrumental(res: FloatBuffer, div: FloatBuffer, j: Long, canal: Int): Float {
        val p = (j + trim).toInt()
        val d = div.get(p)
        return if (d > 1e-6f) res.get(2 * p + canal) / d * compensar else 0f
    }
}
