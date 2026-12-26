package ai.editando.app.ui

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.roundToInt

/** Descobre o ritmo de uma música do celular: quantas batidas por minuto e em que segundo cai a primeira. */
object Compasso {
    private const val Q = 100 // pedacinhos por segundo

    /** Bpm e o segundo da primeira batida, ou null se a música não tem um ritmo claro. */
    fun achar(x: FloatArray, taxa: Int): Pair<Double, Double>? {
        val p = taxa / Q
        val n = minOf(x.size / p, Q * 90)
        if (n < Q * 8) return null
        // energia que aparece de repente, separando o grave (bumbo) do resto
        val forca = DoubleArray(n)
        var grave = 0f
        var antesG = 0.0
        var antesT = 0.0
        val k = (1 - exp(-2 * Math.PI * 150 / taxa)).toFloat()
        for (i in 0 until n) {
            var g = 0.0
            var t = 0.0
            for (j in i * p until (i + 1) * p) { grave += (x[j] - grave) * k; g += grave * grave; val a = x[j] - grave; t += a * a }
            val lg = ln(1e-5 + g / p)
            val lt = ln(1e-5 + t / p)
            if (i > 0) forca[i] = max(0.0, lg - antesG) + 0.5 * max(0.0, lt - antesT)
            antesG = lg; antesT = lt
        }
        val media = forca.average()
        for (i in 0 until n) forca[i] = (forca[i] - media)
        // quanto a música combina com ela mesma algumas batidas depois
        fun igual(atraso: Double): Double {
            var s = 0.0
            val m = atraso.toInt()
            val f = atraso - m
            for (i in 0 until n - m - 1) s += forca[i] * (forca[i + m] * (1 - f) + forca[i + m + 1] * f)
            return s / (n - m)
        }
        val zero = igual(0.0)
        if (zero <= 0) return null
        var melhor = 0.0
        var nota = -1.0
        var b = 70.0
        while (b <= 175) {
            val d = 60.0 * Q / b
            // vale mais o ritmo perto de 115, que é onde a gente bate o pé
            val v = (igual(d) + 0.7 * igual(2 * d) + 0.5 * igual(4 * d)) / zero * exp(-0.5 * Math.pow(ln(b / 115) / 0.45, 2.0))
            if (v > nota) { nota = v; melhor = b }
            b += 0.5
        }
        if (nota < 0.12) return null
        // acerta os decimais e onde cai a batida: o pente que pega mais força
        var bpm = melhor
        var fase = 0.0
        var topo = -1e9
        var c = melhor - 0.6
        while (c <= melhor + 0.6) {
            val d = 60.0 * Q / c
            for (o in 0 until d.roundToInt()) {
                var s = 0.0
                var t = o.toDouble()
                var q = 0
                while (t < n - 1) { val i = t.toInt(); s += max(forca[i], forca[i + 1]); t += d; q++ }
                s /= q
                if (s > topo) { topo = s; bpm = c; fase = o / Q.toDouble() }
            }
            c += 0.02
        }
        // cada pedacinho não tem exatamente 1/100 de segundo: sem este acerto a batida foge ao longo do vídeo
        val acerto = taxa / (p * Q.toDouble())
        return bpm * acerto to fase / acerto
    }

    /** Em que segundo do vídeo cai a primeira batida, se a música começa no segundo [comeco] dela. */
    fun fase(bpm: Double, primeira: Double, comeco: Double): Float {
        val b = 60.0 / bpm
        val f = (((primeira - comeco) % b) + b) % b
        return (if (abs(f - b) < 0.004) 0.0 else f).toFloat()
    }
}
