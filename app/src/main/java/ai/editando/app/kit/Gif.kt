package ai.editando.app.kit

import java.io.OutputStream

/**
 * Codificador de GIF animado: paleta de 256 cores por quadro (corte pela mediana),
 * pontilhado Floyd–Steinberg suave e compressão LZW. Repete para sempre.
 */
class GifEncoder(private val out: OutputStream, private val largura: Int, private val altura: Int, private val atrasoCs: Int) {
    private var primeiro = true

    init {
        out.write("GIF89a".toByteArray())
        escrever16(largura); escrever16(altura)
        out.write(0x00) // sem paleta global (cada quadro tem a sua)
        out.write(0); out.write(0)
        // Repetir para sempre (NETSCAPE2.0)
        out.write(byteArrayOf(0x21, 0xFF.toByte(), 0x0B))
        out.write("NETSCAPE2.0".toByteArray())
        out.write(byteArrayOf(3, 1, 0, 0, 0))
    }

    private fun escrever16(v: Int) { out.write(v and 0xFF); out.write((v shr 8) and 0xFF) }

    /** pixels em ARGB, largura*altura. */
    fun quadro(pixels: IntArray) {
        val (paleta, indices) = quantizar(pixels)
        // Controle gráfico: atraso do quadro
        out.write(byteArrayOf(0x21, 0xF9.toByte(), 4, 0x04))
        escrever16(atrasoCs)
        out.write(0); out.write(0)
        // Descritor da imagem com paleta local de 256 cores
        out.write(0x2C)
        escrever16(0); escrever16(0); escrever16(largura); escrever16(altura)
        out.write(0x80 or 0x07)
        for (i in 0 until 256) {
            val c = if (i < paleta.size) paleta[i] else 0
            out.write((c shr 16) and 0xFF); out.write((c shr 8) and 0xFF); out.write(c and 0xFF)
        }
        lzw(indices)
        primeiro = false
    }

    fun terminar() {
        out.write(0x3B)
        out.flush()
    }

    // ------------------------------------------------------------ paleta

    private class Caixa(val cores: IntArray, val contagem: IntArray, val ini: Int, val fim: Int) {
        var rMin = 0; var rMax = 0; var gMin = 0; var gMax = 0; var bMin = 0; var bMax = 0; var total = 0L
        init { medir() }
        fun medir() {
            rMin = 31; gMin = 31; bMin = 31; rMax = 0; gMax = 0; bMax = 0; total = 0
            for (i in ini until fim) {
                val c = cores[i]
                val r = c shr 10; val g = (c shr 5) and 31; val b = c and 31
                if (r < rMin) rMin = r; if (r > rMax) rMax = r
                if (g < gMin) gMin = g; if (g > gMax) gMax = g
                if (b < bMin) bMin = b; if (b > bMax) bMax = b
                total += contagem[c]
            }
        }
        val faixa get() = maxOf(rMax - rMin, gMax - gMin, bMax - bMin)
    }

    private fun quantizar(px: IntArray): Pair<IntArray, ByteArray> {
        val hist = IntArray(32768)
        for (p in px) hist[((p shr 19) and 31 shl 10) or ((p shr 11) and 31 shl 5) or ((p shr 3) and 31)]++
        val usadas = (0 until 32768).filter { hist[it] > 0 }.toIntArray()
        val caixas = ArrayList<Caixa>()
        caixas.add(Caixa(usadas, hist, 0, usadas.size))
        while (caixas.size < 256) {
            // divide a caixa com mais pixels * maior faixa
            var melhor = -1; var nota = 0L
            for ((i, c) in caixas.withIndex()) {
                if (c.fim - c.ini < 2) continue
                val n = c.total * (c.faixa + 1)
                if (n > nota) { nota = n; melhor = i }
            }
            if (melhor < 0) break
            val c = caixas[melhor]
            val eixo = when (c.faixa) { c.rMax - c.rMin -> 10; c.gMax - c.gMin -> 5; else -> 0 }
            val sub = c.cores.copyOfRange(c.ini, c.fim).sortedBy { (it shr eixo) and 31 }
            for (k in sub.indices) c.cores[c.ini + k] = sub[k]
            // corta na mediana (por contagem de pixels)
            var acum = 0L
            var corte = c.ini + 1
            for (k in c.ini until c.fim) {
                acum += hist[c.cores[k]]
                if (acum >= c.total / 2) { corte = (k + 1).coerceIn(c.ini + 1, c.fim - 1); break }
            }
            caixas[melhor] = Caixa(c.cores, hist, c.ini, corte)
            caixas.add(Caixa(c.cores, hist, corte, c.fim))
        }
        val paleta = IntArray(caixas.size)
        for ((i, c) in caixas.withIndex()) {
            var r = 0L; var g = 0L; var b = 0L; var n = 0L
            for (k in c.ini until c.fim) {
                val cor = c.cores[k]; val q = hist[cor].toLong()
                r += ((cor shr 10) * 8 + 4) * q; g += (((cor shr 5) and 31) * 8 + 4) * q; b += ((cor and 31) * 8 + 4) * q; n += q
            }
            if (n == 0L) n = 1
            paleta[i] = ((r / n).toInt() shl 16) or ((g / n).toInt() shl 8) or (b / n).toInt()
        }
        // Cor mais próxima (com cache por cor de 15 bits)
        val cache = IntArray(32768) { -1 }
        fun maisProxima(r: Int, g: Int, b: Int): Int {
            val chave = ((r shr 3) shl 10) or ((g shr 3) shl 5) or (b shr 3)
            val c = cache[chave]
            if (c >= 0) return c
            var melhor = 0; var dMin = Int.MAX_VALUE
            for (i in paleta.indices) {
                val p = paleta[i]
                val dr = ((p shr 16) and 255) - r; val dg = ((p shr 8) and 255) - g; val db = (p and 255) - b
                val d = 3 * dr * dr + 4 * dg * dg + 2 * db * db
                if (d < dMin) { dMin = d; melhor = i }
            }
            cache[chave] = melhor
            return melhor
        }
        // Pontilhado Floyd–Steinberg com 3/4 da força (menos "chuvisco" entre quadros)
        val idx = ByteArray(px.size)
        val erroR = IntArray(largura + 2); val erroG = IntArray(largura + 2); val erroB = IntArray(largura + 2)
        val proxR = IntArray(largura + 2); val proxG = IntArray(largura + 2); val proxB = IntArray(largura + 2)
        for (y in 0 until altura) {
            java.util.Arrays.fill(proxR, 0); java.util.Arrays.fill(proxG, 0); java.util.Arrays.fill(proxB, 0)
            for (x in 0 until largura) {
                val p = px[y * largura + x]
                val r = (((p shr 16) and 255) + erroR[x + 1] / 16).coerceIn(0, 255)
                val g = (((p shr 8) and 255) + erroG[x + 1] / 16).coerceIn(0, 255)
                val b = ((p and 255) + erroB[x + 1] / 16).coerceIn(0, 255)
                val i = maisProxima(r, g, b)
                idx[y * largura + x] = i.toByte()
                val q = paleta[i]
                val er = (r - ((q shr 16) and 255)) * 3 / 4
                val eg = (g - ((q shr 8) and 255)) * 3 / 4
                val eb = (b - (q and 255)) * 3 / 4
                erroR[x + 2] += er * 7; erroG[x + 2] += eg * 7; erroB[x + 2] += eb * 7
                proxR[x] += er * 3; proxG[x] += eg * 3; proxB[x] += eb * 3
                proxR[x + 1] += er * 5; proxG[x + 1] += eg * 5; proxB[x + 1] += eb * 5
                proxR[x + 2] += er; proxG[x + 2] += eg; proxB[x + 2] += eb
            }
            System.arraycopy(proxR, 0, erroR, 0, erroR.size)
            System.arraycopy(proxG, 0, erroG, 0, erroG.size)
            System.arraycopy(proxB, 0, erroB, 0, erroB.size)
        }
        return paleta to idx
    }

    // ------------------------------------------------------------ LZW

    private fun lzw(indices: ByteArray) {
        val tamMin = 8
        out.write(tamMin)
        val bloco = ByteArray(255)
        var nBloco = 0
        var acc = 0
        var nBits = 0
        fun emitirByte(b: Int) {
            bloco[nBloco++] = b.toByte()
            if (nBloco == 255) { out.write(255); out.write(bloco, 0, 255); nBloco = 0 }
        }
        val clear = 1 shl tamMin
        val eoi = clear + 1
        var tamCodigo = tamMin + 1
        var proximo = eoi + 1
        fun emitir(cod: Int) {
            acc = acc or (cod shl nBits)
            nBits += tamCodigo
            while (nBits >= 8) { emitirByte(acc and 0xFF); acc = acc ushr 8; nBits -= 8 }
        }
        // Dicionário: chave = (prefixo << 8) | byte
        val tabela = HashMap<Int, Int>(8192)
        emitir(clear)
        var w = indices[0].toInt() and 0xFF
        for (k in 1 until indices.size) {
            val c = indices[k].toInt() and 0xFF
            val chave = (w shl 8) or c
            val existe = tabela[chave]
            if (existe != null) {
                w = existe
            } else {
                emitir(w)
                if (proximo < 4096) {
                    tabela[chave] = proximo++
                    if (proximo > (1 shl tamCodigo) && tamCodigo < 12) tamCodigo++
                } else {
                    emitir(clear)
                    tabela.clear()
                    proximo = eoi + 1
                    tamCodigo = tamMin + 1
                }
                w = c
            }
        }
        emitir(w)
        emitir(eoi)
        if (nBits > 0) emitirByte(acc and 0xFF)
        if (nBloco > 0) { out.write(nBloco); out.write(bloco, 0, nBloco) }
        out.write(0)
    }
}
