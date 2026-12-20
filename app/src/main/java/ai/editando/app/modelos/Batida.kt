package ai.editando.app.modelos

import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Batidas próprias do Editando.ai, sintetizadas no aparelho (sem samples de ninguém:
 * 100% livres para postar e monetizar). Cada estilo tem bateria, baixo e harmonia,
 * e a batida tem o tamanho exato do modelo, com os cortes caindo no tempo.
 */
object Batida {
    const val TAXA = 44100

    data class Estilo(
        val id: String,
        val bpm: Int,
        val swing: Double = 0.0,
    )

    val ESTILOS = mapOf(
        "funk" to Estilo("funk", 130),
        "phonk" to Estilo("phonk", 140),
        "trap" to Estilo("trap", 140),
        "house" to Estilo("house", 124),
        "pop" to Estilo("pop", 112),
        "reggaeton" to Estilo("reggaeton", 96),
        "lofi" to Estilo("lofi", 82, swing = 0.18),
        "emocional" to Estilo("emocional", 76),
        "epica" to Estilo("epica", 90),
        "ambiente" to Estilo("ambiente", 90),
        "piseiro" to Estilo("piseiro", 150),
        "drill" to Estilo("drill", 142),
    )

    fun bpmPadrao(estilo: String) = ESTILOS[estilo]?.bpm ?: 120

    // ---------------------------------------------------------------- utilidades

    private class Rng(seed: Long) {
        private var s = seed xor 0x5DEECE66DL
        fun prox(): Double { s = (s * 6364136223846793005L + 1442695040888963407L); return ((s ushr 11) and ((1L shl 53) - 1)).toDouble() / (1L shl 53) }
        fun ruido() = prox() * 2 - 1
    }

    private fun nota(midi: Double) = 440.0 * 2.0.pow((midi - 69) / 12.0)

    /** Mixer estéreo simples. */
    private class Mix(val n: Int) {
        val l = FloatArray(n)
        val r = FloatArray(n)
        fun add(i: Int, v: Double, pan: Double = 0.0) {
            if (i < 0 || i >= n) return
            val pl = sqrt((1 - pan) / 2) * 1.4142
            val pr = sqrt((1 + pan) / 2) * 1.4142
            l[i] += (v * pl).toFloat(); r[i] += (v * pr).toFloat()
        }
    }

    /** Filtro de estado variável estável (TPT/Zavalishin): passa-baixa, passa-banda e passa-alta. */
    private class Svf(var corte: Double, val q: Double = 0.7) {
        private var ic1 = 0.0; private var ic2 = 0.0
        var hp = 0.0; var band = 0.0
        private var ultimoCorte = -1.0
        private var a1 = 0.0; private var a2 = 0.0; private var a3 = 0.0; private var k = 0.0
        fun proc(x: Double): Double {
            if (corte != ultimoCorte) {
                ultimoCorte = corte
                val g = kotlin.math.tan(PI * min(corte, TAXA * 0.45) / TAXA)
                k = 1.0 / q
                a1 = 1.0 / (1.0 + g * (g + k)); a2 = g * a1; a3 = g * a2
            }
            val v3 = x - ic2
            val v1 = a1 * ic1 + a2 * v3
            val v2 = ic2 + a2 * ic1 + a3 * v3
            ic1 = 2 * v1 - ic1; ic2 = 2 * v2 - ic2
            band = v1
            hp = x - k * v1 - v2
            return v2
        }
    }

    // ---------------------------------------------------------------- instrumentos

    private fun kick(m: Mix, t0: Int, volIn: Double, grave: Double = 48.0, curto: Boolean = false) {
        val vol = volIn * 0.62
        val dur = (TAXA * (if (curto) 0.28 else 0.45)).toInt()
        var fase = 0.0
        for (k in 0 until dur) {
            val t = k / TAXA.toDouble()
            val f = grave + (160 - grave) * exp(-t * 38)
            fase += 2 * PI * f / TAXA
            val env = exp(-t * (if (curto) 14.0 else 8.5))
            val clique = if (k < 220) (1 - k / 220.0) * 0.35 * sin(k * 0.9) else 0.0
            val v = tanh((sin(fase) * env + clique) * 1.6) * vol
            m.add(t0 + k, v)
        }
    }

    private fun oitoZeroOito(m: Mix, t0: Int, midi: Double, dur: Double, volIn: Double, glide: Double = 0.0) {
        val vol = volIn * 0.55
        val n = (dur * TAXA).toInt()
        var fase = 0.0
        val alvo = nota(midi)
        for (k in 0 until n) {
            val t = k / TAXA.toDouble()
            val f = if (glide != 0.0) alvo * 2.0.pow(glide * exp(-t * 10) / 12.0) else alvo
            fase += 2 * PI * f / TAXA
            val ataque = min(1.0, k / 60.0)
            val sol = min(1.0, (n - k) / 900.0)
            val env = ataque * sol * (0.55 + 0.45 * exp(-t * 2.2))
            val v = tanh(sin(fase) * 2.2) / tanh(2.2) * env * vol
            m.add(t0 + k, v)
        }
    }

    private fun caixa(m: Mix, t0: Int, volIn: Double, rng: Rng, brilho: Double = 1.0) {
        val vol = volIn * 1.6
        val dur = (TAXA * 0.22).toInt()
        val f = Svf(2600.0 * brilho, 0.9)
        var fase = 0.0
        for (k in 0 until dur) {
            val t = k / TAXA.toDouble()
            fase += 2 * PI * (190 + 60 * exp(-t * 40)) / TAXA
            f.proc(rng.ruido()); val rui = f.band
            val v = (rui * 1.3 * exp(-t * 18) + sin(fase) * 0.45 * exp(-t * 30)) * vol
            m.add(t0 + k, v, 0.05)
        }
    }

    private fun palma(m: Mix, t0: Int, volIn: Double, rng: Rng) {
        val vol = volIn * 1.6
        val dur = (TAXA * 0.25).toInt()
        val f = Svf(1400.0, 1.4)
        for (k in 0 until dur) {
            val t = k / TAXA.toDouble()
            val burst = when {
                t < 0.010 -> exp(-t * 300)
                t < 0.020 -> exp(-(t - 0.010) * 300)
                t < 0.030 -> exp(-(t - 0.020) * 300)
                else -> exp(-(t - 0.030) * 16)
            }
            f.proc(rng.ruido())
            m.add(t0 + k, f.band * 2.4 * burst * vol, -0.08)
        }
    }

    private fun chimbal(m: Mix, t0: Int, volIn: Double, rng: Rng, aberto: Boolean = false, pan: Double = 0.25) {
        val vol = volIn * 2.4
        val dur = (TAXA * (if (aberto) 0.32 else 0.05)).toInt()
        var ant = 0.0
        val f = Svf(9000.0, 0.8)
        for (k in 0 until dur) {
            val t = k / TAXA.toDouble()
            val x = rng.ruido()
            val hp = x - ant; ant = x
            f.proc(hp)
            val env = exp(-t * (if (aberto) 9.0 else 70.0))
            m.add(t0 + k, f.band * 0.9 * env * vol, if ((t0 / 2000) % 2 == 0) pan else -pan)
        }
    }

    private fun cowbell(m: Mix, t0: Int, midi: Double, volIn: Double) {
        val vol = volIn * 1.7
        val dur = (TAXA * 0.30).toInt()
        val f1 = nota(midi); val f2 = f1 * 1.48
        var a = 0.0; var b = 0.0
        val flt = Svf(f1 * 2.2, 2.0)
        for (k in 0 until dur) {
            val t = k / TAXA.toDouble()
            a += f1 / TAXA; b += f2 / TAXA
            val q = (if (a % 1.0 < 0.5) 1.0 else -1.0) + (if (b % 1.0 < 0.5) 1.0 else -1.0)
            flt.proc(q)
            val env = exp(-t * 11)
            m.add(t0 + k, flt.band * 0.55 * env * vol, 0.15)
        }
    }

    private fun tom(m: Mix, t0: Int, f0: Double, vol: Double) {
        val dur = (TAXA * 0.5).toInt()
        var fase = 0.0
        for (k in 0 until dur) {
            val t = k / TAXA.toDouble()
            fase += 2 * PI * (f0 * (1 + 0.6 * exp(-t * 20))) / TAXA
            m.add(t0 + k, sin(fase) * exp(-t * 6) * vol, -0.2)
        }
    }

    /** Piano elétrico/teclado simples: harmônicos que decaem em velocidades diferentes. */
    private fun tecla(m: Mix, t0: Int, midi: Double, dur: Double, volIn: Double, pan: Double = 0.0, macio: Boolean = false) {
        val vol = volIn * 2.0
        val n = (dur * TAXA).toInt()
        val f = nota(midi)
        for (k in 0 until n) {
            val t = k / TAXA.toDouble()
            val ataque = min(1.0, k / (if (macio) 900.0 else 120.0))
            val sol = min(1.0, (n - k) / 2500.0)
            val v = (sin(2 * PI * f * t) * exp(-t * 1.6) +
                0.45 * sin(2 * PI * f * 2 * t) * exp(-t * 3.5) +
                0.18 * sin(2 * PI * f * 3.01 * t) * exp(-t * 6.0) +
                0.06 * sin(2 * PI * f * 4.02 * t) * exp(-t * 9.0)) * ataque * sol
            m.add(t0 + k, v * vol, pan)
        }
    }

    /** Pad de sintetizador: serras desafinadas, filtro fechado e ataque lento. */
    private fun pad(m: Mix, t0: Int, midis: List<Double>, dur: Double, volIn: Double, corte: Double = 1400.0) {
        val vol = volIn * 2.0
        val n = (dur * TAXA).toInt()
        val fl = Svf(corte, 0.6); val fr = Svf(corte, 0.6)
        val fases = DoubleArray(midis.size * 2)
        for (k in 0 until n) {
            var sl = 0.0; var sr = 0.0
            midis.forEachIndexed { i, md ->
                val f = nota(md)
                fases[2 * i] = (fases[2 * i] + f * 1.004 / TAXA) % 1.0
                fases[2 * i + 1] = (fases[2 * i + 1] + f * 0.996 / TAXA) % 1.0
                sl += fases[2 * i] * 2 - 1
                sr += fases[2 * i + 1] * 2 - 1
            }
            val env = min(1.0, k / (TAXA * 0.35)) * min(1.0, (n - k) / (TAXA * 0.3))
            m.l.let { if (t0 + k in it.indices) it[t0 + k] += (fl.proc(sl / midis.size) * env * vol).toFloat() }
            m.r.let { if (t0 + k in it.indices) it[t0 + k] += (fr.proc(sr / midis.size) * env * vol).toFloat() }
        }
    }

    /** Pluck (Karplus-Strong): corda curta, bom para melodias. */
    private fun pluck(m: Mix, t0: Int, midi: Double, dur: Double, volIn: Double, rng: Rng, pan: Double = 0.0) {
        val vol = volIn * 2.0
        val f = nota(midi)
        val tam = max(2, (TAXA / f).toInt())
        val buf = DoubleArray(tam) { rng.ruido() }
        val n = (dur * TAXA).toInt()
        var i = 0
        for (k in 0 until n) {
            val a = buf[i]; val b = buf[(i + 1) % tam]
            buf[i] = (a + b) * 0.5 * 0.996
            i = (i + 1) % tam
            val sol = min(1.0, (n - k) / 1500.0)
            m.add(t0 + k, a * vol * sol, pan)
        }
    }

    /** Subida de ruído antes da "virada" e o impacto no começo. */
    private fun subida(m: Mix, fim: Int, dur: Double, vol: Double, rng: Rng) {
        val n = (dur * TAXA).toInt()
        val f = Svf(400.0, 1.2)
        for (k in 0 until n) {
            val p = k / n.toDouble()
            f.corte = 400 + 7000 * p * p
            f.proc(rng.ruido())
            m.add(fim - n + k, f.band * p * p * vol, (p - 0.5) * 0.6)
        }
    }

    private fun impacto(m: Mix, t0: Int, vol: Double, rng: Rng) {
        kick(m, t0, vol * 1.1, 38.0)
        val dur = (TAXA * 1.4).toInt()
        val f = Svf(900.0, 0.7)
        for (k in 0 until dur) {
            val t = k / TAXA.toDouble()
            f.proc(rng.ruido())
            m.add(t0 + k, f.proc(rng.ruido()) * 0.5 * exp(-t * 3) * vol)
        }
    }

    // ---------------------------------------------------------------- harmonia

    private val PROGRESSOES = listOf(
        listOf(0, 8, 3, 10),   // i VI III VII
        listOf(0, 5, 8, 7),    // i iv VI V
        listOf(0, 3, 8, 10),
        listOf(0, 8, 5, 7),
    )

    private fun acorde(raiz: Double, grau: Int): List<Double> {
        // acordes da escala menor natural (tríades com sétima suave)
        val menor = setOf(0, 5, 7)
        val r = raiz + grau
        return if (grau in menor) listOf(r, r + 3, r + 7, r + 10) else listOf(r, r + 4, r + 7, r + 11)
    }

    // ---------------------------------------------------------------- gerar

    /**
     * Gera a batida em WAV 16 bits estéreo.
     * duracao: segundos; estilo: id em ESTILOS; seed: muda a melodia/variação.
     * Entrada sem bateria no primeiro compasso quando `intro` é true, impacto no começo da parte cheia.
     */
    fun gerar(estilo: String, bpm: Int, duracao: Double, seed: Long, saida: File, intro: Boolean = false) {
        val n = ((duracao + 0.6) * TAXA).toInt()
        val m = Mix(n)
        val rng = Rng(seed * 7919 + estilo.hashCode())
        val e = ESTILOS[estilo] ?: ESTILOS["pop"]!!
        val passo = 60.0 / bpm / 4                      // semicolcheia
        val passos = (duracao / passo).toInt() + 1
        val raiz = 45.0 + (rng.prox() * 7).toInt()       // lá a mi# (graves)
        val prog = PROGRESSOES[(rng.prox() * PROGRESSOES.size).toInt()]
        val inicioCheio = if (intro) 16 else 0
        fun t(p: Int): Int {
            val sw = if (p % 2 == 1) e.swing * passo else 0.0
            return ((p * passo + sw) * TAXA).toInt()
        }
        fun grauDo(p: Int) = prog[(p / 16) % prog.size]
        val melodia = IntArray(16) { listOf(0, 3, 5, 7, 10, 12)[(rng.prox() * 6).toInt()] }

        if (inicioCheio > 0) {
            subida(m, t(inicioCheio), passo * inicioCheio * 0.9, 0.22, rng)
            impacto(m, t(inicioCheio), 0.7, rng)
        }

        for (p in 0 until passos) {
            val s = p % 16
            val cheio = p >= inicioCheio
            val g = grauDo(p)
            val compasso = p / 16
            val ultimoCompasso = (p / 16) == (passos - 1) / 16
            when (e.id) {
                "funk" -> {
                    if (cheio) {
                        if (s in intArrayOf(0, 3, 6, 10)) kick(m, t(p), 0.95, 52.0, curto = true)
                        if (s in intArrayOf(4, 12)) palma(m, t(p), 0.55, rng)
                        if (s in intArrayOf(7, 14) || (s == 9 && compasso % 2 == 1)) caixa(m, t(p), 0.32, rng, 1.3)
                        if (s % 2 == 0) chimbal(m, t(p), if (s % 4 == 2) 0.32 else 0.18, rng)
                        if (s in intArrayOf(0, 6, 10)) oitoZeroOito(m, t(p), raiz - 12 + g, passo * 2.6, 0.55)
                    }
                    if (s == 0 || (s == 8 && cheio)) {
                        val ac = acorde(raiz + 12, g)
                        for (k in ac.indices) tecla(m, t(p) + k * 90, ac[k] + 12, passo * 3, 0.07, (k - 1.5) * 0.3)
                    }
                    if (cheio && s in intArrayOf(2, 5, 11, 13)) cowbell(m, t(p), raiz + 36 + melodia[s] , 0.22)
                }
                "phonk" -> {
                    if (cheio) {
                        if (s == 0 || s == 10 || (s == 7 && compasso % 2 == 1)) oitoZeroOito(m, t(p), raiz - 12 + g, passo * 5, 0.75, glide = if (s == 10) 5.0 else 0.0)
                        if (s == 0 || s == 10) kick(m, t(p), 0.8, 44.0)
                        if (s == 8) { palma(m, t(p), 0.5, rng); caixa(m, t(p), 0.3, rng) }
                        if (s % 2 == 0) chimbal(m, t(p), 0.16, rng)
                        if (s == 14 && compasso % 2 == 0) chimbal(m, t(p), 0.2, rng, aberto = true)
                    }
                    if (s % 2 == 0) cowbell(m, t(p), raiz + 36 + melodia[s] + g, if (cheio) 0.3 else 0.18)
                }
                "trap", "drill" -> {
                    val drill = e.id == "drill"
                    if (cheio) {
                        val kicks = if (drill) intArrayOf(0, 6, 11) else intArrayOf(0, 7, 10)
                        if (s in kicks) {
                            kick(m, t(p), 0.7, 46.0)
                            oitoZeroOito(m, t(p), raiz - 12 + g + (if (drill && s == 11) 2 else 0), passo * 4, 0.7, glide = if (drill) -3.0 else 0.0)
                        }
                        if (s == 8 || (drill && s == 3 && compasso % 2 == 1)) { palma(m, t(p), 0.55, rng); caixa(m, t(p), 0.25, rng) }
                        val rolo = (compasso % 2 == 1 && s >= 12)
                        if (rolo) {
                            for (r in 0 until 3) chimbal(m, t(p) + (r * passo / 3 * TAXA).toInt(), 0.16, rng)
                        } else if (s % 2 == 0 || drill) chimbal(m, t(p), if (s % 4 == 0) 0.22 else 0.13, rng)
                    }
                    if (s == 0) pad(m, t(p), acorde(raiz + 12, g), passo * 16, if (cheio) 0.07 else 0.1, 900.0)
                    if (s in intArrayOf(0, 3, 6, 10, 12)) pluck(m, t(p), raiz + 24 + melodia[s] + g, passo * 3, 0.16, rng, 0.2)
                }
                "house" -> {
                    if (cheio) {
                        if (s % 4 == 0) kick(m, t(p), 0.85, 50.0, curto = true)
                        if (s % 4 == 2) chimbal(m, t(p), 0.22, rng, aberto = true, pan = 0.1)
                        if (s == 4 || s == 12) palma(m, t(p), 0.45, rng)
                        if (s % 4 == 2) oitoZeroOito(m, t(p), raiz - 12 + g, passo * 1.6, 0.42)
                        chimbal(m, t(p), 0.06, rng, pan = -0.3)
                    }
                    if (s in intArrayOf(2, 6, 10, 14)) {
                        val ac = acorde(raiz + 12, g)
                        for (k in ac.indices) tecla(m, t(p), ac[k] + 12, passo * 1.4, 0.06, (k - 1.5) * 0.25)
                    }
                }
                "pop", "reggaeton", "piseiro" -> {
                    if (cheio) {
                        when (e.id) {
                            "reggaeton" -> {
                                if (s in intArrayOf(0, 4, 8, 12)) kick(m, t(p), 0.75, 50.0, curto = true)
                                if (s in intArrayOf(3, 6, 11, 14)) caixa(m, t(p), 0.38, rng, 1.2)
                                if (s % 2 == 0) chimbal(m, t(p), 0.13, rng)
                            }
                            "piseiro" -> {
                                if (s % 4 == 0) kick(m, t(p), 0.8, 52.0, curto = true)
                                if (s % 4 == 2) caixa(m, t(p), 0.3, rng, 1.4)
                                chimbal(m, t(p), if (s % 2 == 0) 0.18 else 0.1, rng)
                                if (s in intArrayOf(0, 3, 6, 8, 11, 14)) pluck(m, t(p), raiz + 24 + melodia[s] + g, passo * 2, 0.2, rng, 0.25)
                            }
                            else -> {
                                if (s in intArrayOf(0, 6, 8, 11)) kick(m, t(p), 0.8, 50.0)
                                if (s == 4 || s == 12) { palma(m, t(p), 0.45, rng); caixa(m, t(p), 0.2, rng) }
                                if (s % 2 == 0) chimbal(m, t(p), 0.16, rng)
                            }
                        }
                        if (s in intArrayOf(0, 6, 8, 12)) oitoZeroOito(m, t(p), raiz - 12 + g, passo * 1.8, 0.45)
                    }
                    if (s == 0) pad(m, t(p), acorde(raiz + 12, g), passo * 16, 0.08, 1800.0)
                    if (e.id != "piseiro" && s in intArrayOf(0, 2, 4, 7, 10)) pluck(m, t(p), raiz + 24 + melodia[s] + g, passo * 2, 0.14, rng, -0.2)
                }
                "lofi" -> {
                    if (cheio) {
                        if (s in intArrayOf(0, 7, 10)) kick(m, t(p), 0.55, 50.0)
                        if (s == 4 || s == 12) caixa(m, t(p), 0.28, rng, 0.6)
                        if (s % 2 == 0) chimbal(m, t(p), 0.08, rng)
                    }
                    if (s == 0) {
                        val ac = acorde(raiz + 12, g)
                        for (k in ac.indices) tecla(m, t(p) + k * 260, ac[k] + 12, passo * 15, 0.08, (k - 1.5) * 0.3, macio = true)
                        oitoZeroOito(m, t(p), raiz - 12 + g, passo * 8, 0.32)
                    }
                    if (s in intArrayOf(6, 9, 14) && compasso % 2 == 1) tecla(m, t(p), raiz + 36 + melodia[s] + g, passo * 3, 0.05, 0.3, macio = true)
                }
                "emocional" -> {
                    if (s % 2 == 0) {
                        val ac = acorde(raiz + 12, g)
                        val nt = ac[(s / 2) % ac.size] + if ((s / 2) % 8 >= 4) 12 else 0
                        tecla(m, t(p), nt + 12, passo * 6, 0.12, ((s / 2) % 4 - 1.5) * 0.25, macio = true)
                    }
                    if (s == 0) {
                        pad(m, t(p), acorde(raiz + 12, g), passo * 16, 0.07, 1100.0)
                        tecla(m, t(p), raiz + g, passo * 15, 0.16, macio = true)
                    }
                    if (cheio && compasso >= 2) {
                        if (s == 0) kick(m, t(p), 0.45, 46.0)
                        if (s == 8) palma(m, t(p), 0.25, rng)
                    }
                }
                "epica" -> {
                    if (s == 0) pad(m, t(p), acorde(raiz + 12, g) + listOf(raiz + g + 24.0), passo * 16, 0.11, 2200.0)
                    if (cheio) {
                        if (s in intArrayOf(0, 3, 6, 8, 10)) tom(m, t(p), 70.0 + (s % 3) * 12, 0.45)
                        if (s == 0 || s == 8) kick(m, t(p), 0.75, 40.0)
                        if (s == 12) { caixa(m, t(p), 0.35, rng, 0.8); palma(m, t(p), 0.3, rng) }
                        if (s % 2 == 0) oitoZeroOito(m, t(p), raiz - 12 + g, passo * 1.8, 0.3)
                    }
                }
                else -> { // ambiente
                    if (s == 0) pad(m, t(p), acorde(raiz + 12, g), passo * 16, 0.12, 1600.0)
                    if (s % 3 == 0) pluck(m, t(p), raiz + 36 + melodia[s] + g, passo * 4, 0.09, rng, if (s % 2 == 0) 0.4 else -0.4)
                    if (cheio && s % 8 == 0 && compasso >= 1) kick(m, t(p), 0.3, 45.0)
                }
            }
            if (ultimoCompasso && s == 15) { /* final abaixo */ }
        }

        // Reverb curtinho (eco de sala) para dar corpo e "colar" o som.
        val atrasos = intArrayOf(1499, 1873, 2311, 2753)
        val ganhos = doubleArrayOf(0.20, 0.17, 0.14, 0.11)
        val wl = m.l.copyOf(); val wr = m.r.copyOf()
        for (a in atrasos.indices) {
            val d = atrasos[a]; val g = ganhos[a]
            for (i in d until n) {
                wl[i] += (wl[i - d] * g * if (a % 2 == 0) 1.0 else 0.6).toFloat()
                wr[i] += (wr[i - d] * g * if (a % 2 == 1) 1.0 else 0.6).toFloat()
            }
        }
        for (i in 0 until n) { m.l[i] = m.l[i] * 0.82f + (wl[i] - m.l[i]) * 0.35f; m.r[i] = m.r[i] * 0.82f + (wr[i] - m.r[i]) * 0.35f }

        // Fim: impacto no último tempo e fade.
        val fimS = duracao
        val fadeIni = ((fimS - 0.6) * TAXA).toInt()
        for (i in 0 until n) {
            val ganho = when {
                i < 400 -> i / 400.0
                i > fadeIni -> max(0.0, 1.0 - (i - fadeIni) / (0.6 * TAXA))
                else -> 1.0
            }
            m.l[i] = (m.l[i] * ganho).toFloat(); m.r[i] = (m.r[i] * ganho).toFloat()
        }
        masterizar(m)
        gravarWav(m, saida, (duracao * TAXA).toInt())
    }

    /** Limitador suave e normalização (pico -1 dB, volume parecido entre estilos). */
    private fun masterizar(m: Mix) {
        var soma = 0.0
        for (i in 0 until m.n) soma += (m.l[i] * m.l[i] + m.r[i] * m.r[i]).toDouble()
        val rms = sqrt(soma / (2 * m.n)).coerceAtLeast(1e-6)
        val alvo = 0.20                                  // ~ -14 dB RMS
        val ganho = (alvo / rms).coerceIn(0.3, 6.0)
        for (i in 0 until m.n) {
            m.l[i] = (tanh(m.l[i] * ganho * 1.1) / 1.1 * 0.97).toFloat()
            m.r[i] = (tanh(m.r[i] * ganho * 1.1) / 1.1 * 0.97).toFloat()
        }
    }

    private fun gravarWav(m: Mix, f: File, quadros: Int) {
        val q = min(quadros, m.n)
        val dados = q * 4
        val bb = ByteBuffer.allocate(44 + dados).order(ByteOrder.LITTLE_ENDIAN)
        bb.put("RIFF".toByteArray()); bb.putInt(36 + dados); bb.put("WAVE".toByteArray())
        bb.put("fmt ".toByteArray()); bb.putInt(16); bb.putShort(1); bb.putShort(2)
        bb.putInt(TAXA); bb.putInt(TAXA * 4); bb.putShort(4); bb.putShort(16)
        bb.put("data".toByteArray()); bb.putInt(dados)
        for (i in 0 until q) {
            bb.putShort((m.l[i].coerceIn(-1f, 1f) * 32767).toInt().toShort())
            bb.putShort((m.r[i].coerceIn(-1f, 1f) * 32767).toInt().toShort())
        }
        RandomAccessFile(f, "rw").use { it.setLength(0); it.write(bb.array()) }
    }

    /** Tempo (s) de cada batida, para encaixar cortes. */
    fun tempos(bpm: Int, duracao: Double): List<Double> {
        val b = 60.0 / bpm
        return (0..floor(duracao / b).toInt()).map { it * b }
    }

    @Suppress("unused") private fun db(x: Double) = 20 * kotlin.math.log10(abs(x) + 1e-9)
}
