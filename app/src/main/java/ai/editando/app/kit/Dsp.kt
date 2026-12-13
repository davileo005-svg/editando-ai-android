package ai.editando.app.kit

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/**
 * FFT complexa para tamanhos 2^k ou 3·2^k (o separador usa 6144 = 3·2048).
 * Feita uma vez por tamanho e reaproveitada; não é segura para usar em duas threads ao mesmo tempo.
 */
class Fft(val n: Int) {
    private val tres = n % 3 == 0
    private val m = if (tres) n / 3 else n           // tamanho da parte radix-2
    private val bits = Integer.numberOfTrailingZeros(m)
    private val rev = IntArray(m)
    private val cosT = DoubleArray(m / 2)
    private val sinT = DoubleArray(m / 2)
    private val tw1r = DoubleArray(if (tres) m else 0)
    private val tw1i = DoubleArray(if (tres) m else 0)
    private val tw2r = DoubleArray(if (tres) m else 0)
    private val tw2i = DoubleArray(if (tres) m else 0)
    private val sr = Array(3) { DoubleArray(m) }
    private val si = Array(3) { DoubleArray(m) }

    init {
        require(m > 0 && m and (m - 1) == 0) { "tamanho de FFT não suportado: $n" }
        for (i in 0 until m) rev[i] = Integer.reverse(i) ushr (32 - bits).coerceAtMost(31) and (m - 1)
        if (m == 1) rev[0] = 0
        for (i in 0 until m / 2) {
            cosT[i] = cos(2 * PI * i / m)
            sinT[i] = -sin(2 * PI * i / m)
        }
        if (tres) for (k in 0 until m) {
            tw1r[k] = cos(2 * PI * k / n); tw1i[k] = -sin(2 * PI * k / n)
            tw2r[k] = cos(4 * PI * k / n); tw2i[k] = -sin(4 * PI * k / n)
        }
    }

    private fun radix2(re: DoubleArray, im: DoubleArray) {
        for (i in 0 until m) {
            val j = rev[i]
            if (j > i) {
                var t = re[i]; re[i] = re[j]; re[j] = t
                t = im[i]; im[i] = im[j]; im[j] = t
            }
        }
        var tam = 2
        while (tam <= m) {
            val meio = tam / 2
            val passo = m / tam
            var i = 0
            while (i < m) {
                var k = 0
                for (j in i until i + meio) {
                    val wr = cosT[k]
                    val wi = sinT[k]
                    val l = j + meio
                    val tr = re[l] * wr - im[l] * wi
                    val ti = re[l] * wi + im[l] * wr
                    re[l] = re[j] - tr; im[l] = im[j] - ti
                    re[j] += tr; im[j] += ti
                    k += passo
                }
                i += tam
            }
            tam *= 2
        }
    }

    /** Transformada direta, no lugar (sinal de expoente negativo, sem normalizar). */
    fun direta(re: DoubleArray, im: DoubleArray) {
        if (!tres) { radix2(re, im); return }
        for (r in 0 until 3) {
            val a = sr[r]; val b = si[r]
            for (i in 0 until m) { a[i] = re[3 * i + r]; b[i] = im[3 * i + r] }
            radix2(a, b)
        }
        val c = -0.5
        val s = -sin(2 * PI / 3) // e^{-2πi/3} = c + i·s
        for (k in 0 until m) {
            val x0r = sr[0][k]; val x0i = si[0][k]
            val x1r = sr[1][k] * tw1r[k] - si[1][k] * tw1i[k]
            val x1i = sr[1][k] * tw1i[k] + si[1][k] * tw1r[k]
            val x2r = sr[2][k] * tw2r[k] - si[2][k] * tw2i[k]
            val x2i = sr[2][k] * tw2i[k] + si[2][k] * tw2r[k]
            val somR = x1r + x2r; val somI = x1i + x2i
            val difR = x1r - x2r; val difI = x1i - x2i
            re[k] = x0r + somR; im[k] = x0i + somI
            // w = c + i s ; w² = c - i s
            val ar = x0r + c * somR; val ai = x0i + c * somI
            val br = -s * difI; val bi = s * difR
            re[k + m] = ar + br; im[k + m] = ai + bi
            re[k + 2 * m] = ar - br; im[k + 2 * m] = ai - bi
        }
    }

    /** Transformada inversa, no lugar, já dividida por n. */
    fun inversa(re: DoubleArray, im: DoubleArray) {
        for (i in 0 until n) im[i] = -im[i]
        direta(re, im)
        val k = 1.0 / n
        for (i in 0 until n) { re[i] *= k; im[i] = -im[i] * k }
    }
}

/**
 * Espectrograma no formato do MDX-Net (o mesmo do Ultimate Vocal Remover):
 * entrada estéreo de [chunk] amostras -> tensor [4, dimF, dimT] com
 * canais na ordem (esq real, esq imag, dir real, dir imag), janela Hann periódica, center=true (reflexo).
 */
class EspectroMdx(val nFft: Int = 6144, val hop: Int = 1024, val dimF: Int = 3072, val dimT: Int = 256) {
    val chunk = hop * (dimT - 1)
    private val fft = Fft(nFft)
    private val janela = DoubleArray(nFft) { 0.5 - 0.5 * cos(2 * PI * it / nFft) }
    private val re = DoubleArray(nFft)
    private val im = DoubleArray(nFft)
    private val meio = nFft / 2

    private fun refletir(x: FloatArray, i: Int): Float {
        // índice no sinal "acolchoado" com reflexo de nFft/2 dos dois lados
        var j = i - meio
        val n = x.size
        if (j < 0) j = -j
        if (j >= n) j = 2 * (n - 1) - j
        return x[j]
    }

    /** esq/dir com [chunk] amostras; saída com 4*dimF*dimT valores (índice (c*dimF + f)*dimT + t). */
    fun direto(esq: FloatArray, dir: FloatArray, saida: FloatArray) {
        val bins = nFft / 2 + 1
        for (t in 0 until dimT) {
            val base = t * hop
            // Duas FFTs reais numa complexa: z = esq + i·dir
            for (k in 0 until nFft) {
                val w = janela[k]
                re[k] = refletir(esq, base + k) * w
                im[k] = refletir(dir, base + k) * w
            }
            fft.direta(re, im)
            for (f in 0 until minOf(dimF, bins)) {
                val fr = re[f]; val fi = im[f]
                val g = if (f == 0) 0 else nFft - f
                val gr = re[g]; val gi = im[g]
                // L = (Z_f + conj(Z_{N-f}))/2 ; R = (Z_f - conj(Z_{N-f}))/(2i)
                val lr = (fr + gr) * 0.5; val li = (fi - gi) * 0.5
                val rr = (fi + gi) * 0.5; val ri = (gr - fr) * 0.5
                saida[(0 * dimF + f) * dimT + t] = lr.toFloat()
                saida[(1 * dimF + f) * dimT + t] = li.toFloat()
                saida[(2 * dimF + f) * dimT + t] = rr.toFloat()
                saida[(3 * dimF + f) * dimT + t] = ri.toFloat()
            }
        }
    }

    private val acum = Array(2) { DoubleArray(nFft + hop * (dimT - 1)) }
    private val env = DoubleArray(nFft + hop * (dimT - 1)).also { e ->
        for (t in 0 until dimT) for (k in 0 until nFft) e[t * hop + k] += janela[k] * janela[k]
    }

    /** Inverso: tensor [4, dimF, dimT] -> esq/dir com [chunk] amostras. */
    fun inverso(espec: FloatArray, esq: FloatArray, dir: FloatArray) {
        val bins = nFft / 2 + 1
        acum[0].fill(0.0); acum[1].fill(0.0)
        for (t in 0 until dimT) {
            // Monta Z = L + i·R no espectro completo (L e R hermitianos), inverte e separa.
            re.fill(0.0); im.fill(0.0)
            for (f in 0 until bins) {
                val lr: Double; val li: Double; val rr: Double; val ri: Double
                if (f < dimF) {
                    lr = espec[(0 * dimF + f) * dimT + t].toDouble()
                    li = espec[(1 * dimF + f) * dimT + t].toDouble()
                    rr = espec[(2 * dimF + f) * dimT + t].toDouble()
                    ri = espec[(3 * dimF + f) * dimT + t].toDouble()
                } else { lr = 0.0; li = 0.0; rr = 0.0; ri = 0.0 }
                // bins 0 e N/2 de um sinal real não têm parte imaginária (irfft ignora)
                val liU = if (f == 0 || f == nFft / 2) 0.0 else li
                val riU = if (f == 0 || f == nFft / 2) 0.0 else ri
                // Z_f = L_f + i R_f
                re[f] = lr - riU; im[f] = liU + rr
                if (f != 0 && f != nFft / 2) {
                    // Z_{N-f} = conj(L_f) + i conj(R_f)
                    re[nFft - f] = lr + riU; im[nFft - f] = -liU + rr
                }
            }
            fft.inversa(re, im)
            val base = t * hop
            val a0 = acum[0]; val a1 = acum[1]
            for (k in 0 until nFft) {
                val w = janela[k]
                a0[base + k] += re[k] * w
                a1[base + k] += im[k] * w
            }
        }
        for (i in 0 until chunk) {
            val e = env[i + meio]
            val d = if (e > 1e-11) e else 1.0
            esq[i] = (acum[0][i + meio] / d).toFloat()
            dir[i] = (acum[1][i + meio] / d).toFloat()
        }
    }
}

/**
 * Reamostragem de alta qualidade (sinc com janela de Kaiser), em blocos.
 * Usada para levar qualquer áudio para 44,1 kHz antes de separar a voz.
 */
class Reamostrador(private val de: Int, private val para: Int, private val canais: Int) {
    private val razao = de.toDouble() / para
    private val corte = minOf(1.0, para.toDouble() / de) * 0.97
    private val lado = 24                     // amostras de cada lado
    private val fases = 512
    private val tabela = FloatArray((lado * 2 + 1) * fases + 1)
    private val hist = Array(canais) { FloatArray(0) }
    private var posicao = 0.0                 // posição (no sinal de entrada acumulado) da próxima saída
    private var consumidas = 0L               // amostras de entrada já descartadas do histórico
    val igual = de == para

    init {
        val beta = 8.6
        val i0b = besselI0(beta)
        for (i in tabela.indices) {
            val x = i.toDouble() / fases - lado // de -lado a +lado
            val sinc = if (abs(x) < 1e-12) 1.0 else sin(PI * x * corte) / (PI * x * corte)
            val r = x / lado
            val w = if (abs(r) <= 1.0) besselI0(beta * kotlin.math.sqrt(1 - r * r)) / i0b else 0.0
            tabela[i] = (sinc * w * corte).toFloat()
        }
    }

    private fun besselI0(x: Double): Double {
        var soma = 1.0; var termo = 1.0; var k = 1
        while (termo > 1e-12 * soma) {
            termo *= (x / (2 * k)) * (x / (2 * k)); soma += termo; k++
        }
        return soma
    }

    /** Recebe um bloco por canal e devolve o bloco reamostrado (por canal). fim=true esvazia o resto. */
    fun processar(entrada: Array<FloatArray>, fim: Boolean = false): Array<FloatArray> {
        if (igual) return entrada
        for (c in 0 until canais) {
            val h = hist[c]
            val extra = if (fim) lado + 1 else 0
            val novo = FloatArray(h.size + entrada[c].size + extra)
            System.arraycopy(h, 0, novo, 0, h.size)
            System.arraycopy(entrada[c], 0, novo, h.size, entrada[c].size)
            hist[c] = novo
        }
        val n = hist[0].size
        // Só produz saídas cujo kernel inteiro (lado à direita) já chegou.
        val limite = consumidas + n - (if (fim) 0 else lado + 1)
        val saidas = ArrayList<FloatArray>()
        val qtd = if (posicao >= limite) 0 else (floor((limite - 1 - posicao) / razao).toInt() + 1).coerceAtLeast(0)
        val out = Array(canais) { FloatArray(qtd) }
        for (q in 0 until qtd) {
            val p = posicao - consumidas
            val centro = floor(p).toInt()
            val frac = p - centro
            for (c in 0 until canais) {
                val x = hist[c]
                var s = 0.0
                for (j in -lado..lado) {
                    val idx = centro + j
                    if (idx < 0 || idx >= n) continue
                    val pos = (j - frac + lado) * fases
                    val i0 = pos.toInt()
                    if (i0 < 0 || i0 >= tabela.size - 1) continue
                    val f = pos - i0
                    val k = tabela[i0] + (tabela[i0 + 1] - tabela[i0]) * f
                    s += x[idx] * k
                }
                out[c][q] = s.toFloat()
            }
            posicao += razao
        }
        // Descarta o que não será mais usado (mantém lado+1 amostras antes da próxima posição).
        val manter = (floor(posicao - consumidas).toInt() - lado - 1).coerceAtLeast(0).coerceAtMost(n)
        if (manter > 0) {
            for (c in 0 until canais) hist[c] = hist[c].copyOfRange(manter, n)
            consumidas += manter
        }
        saidas.add(out[0])
        return out
    }
}
