package ai.editando.app.kit

import java.io.ByteArrayOutputStream

/**
 * Junta várias imagens WebP paradas (feitas pelo próprio Android) num WebP animado,
 * o formato das figurinhas animadas do WhatsApp. Não precisa de biblioteca nativa:
 * só copia os pedaços de imagem de cada quadro para dentro do "envelope" de animação.
 */
object WebpAnimado {
    private class Pedaco(val tipo: String, val dados: ByteArray, val ini: Int, val tam: Int)

    private fun le32(b: ByteArray, i: Int) =
        (b[i].toInt() and 0xFF) or ((b[i + 1].toInt() and 0xFF) shl 8) or
            ((b[i + 2].toInt() and 0xFF) shl 16) or ((b[i + 3].toInt() and 0xFF) shl 24)

    /** Pedaços de imagem de um WebP parado (ALPH + VP8, ou VP8L, ou VP8). */
    private fun pedacosDeImagem(webp: ByteArray): List<Pedaco> {
        require(webp.size > 12 && String(webp, 0, 4, Charsets.US_ASCII) == "RIFF" && String(webp, 8, 4, Charsets.US_ASCII) == "WEBP") { "Não é WebP" }
        val fim = minOf(webp.size, 8 + le32(webp, 4))
        val lista = ArrayList<Pedaco>()
        var i = 12
        while (i + 8 <= fim) {
            val tipo = String(webp, i, 4, Charsets.US_ASCII)
            val tam = le32(webp, i + 4)
            if (tipo == "ALPH" || tipo == "VP8 " || tipo == "VP8L") lista += Pedaco(tipo, webp, i + 8, tam)
            i += 8 + tam + (tam and 1)
        }
        require(lista.any { it.tipo != "ALPH" }) { "WebP sem imagem" }
        return lista
    }

    private fun ByteArrayOutputStream.n24(v: Int) { write(v and 0xFF); write((v shr 8) and 0xFF); write((v shr 16) and 0xFF) }
    private fun ByteArrayOutputStream.n32(v: Int) { n24(v); write((v shr 24) and 0xFF) }
    private fun ByteArrayOutputStream.n16(v: Int) { write(v and 0xFF); write((v shr 8) and 0xFF) }
    private fun ByteArrayOutputStream.pedaco(tipo: String, conteudo: ByteArray) {
        write(tipo.toByteArray(Charsets.US_ASCII))
        n32(conteudo.size)
        write(conteudo)
        if (conteudo.size and 1 == 1) write(0)
    }

    /**
     * [quadros]: WebPs parados, todos [largura]x[altura]. [duracoesMs]: quanto cada quadro fica.
     * Repete para sempre.
     */
    fun montar(quadros: List<ByteArray>, duracoesMs: List<Int>, largura: Int, altura: Int): ByteArray {
        require(quadros.isNotEmpty() && quadros.size == duracoesMs.size)
        val corpo = ByteArrayOutputStream()
        // VP8X: tem transparência (0x10) e animação (0x02)
        corpo.pedaco("VP8X", ByteArrayOutputStream().apply {
            write(0x10 or 0x02); write(0); write(0); write(0)
            n24(largura - 1); n24(altura - 1)
        }.toByteArray())
        // ANIM: fundo transparente, repete sempre (0)
        corpo.pedaco("ANIM", ByteArrayOutputStream().apply { n32(0); n16(0) }.toByteArray())
        for ((k, q) in quadros.withIndex()) {
            val f = ByteArrayOutputStream()
            f.n24(0); f.n24(0) // posição 0,0
            f.n24(largura - 1); f.n24(altura - 1)
            f.n24(duracoesMs[k].coerceIn(8, 0xFFFFFF))
            // sem mistura com o quadro anterior (cada quadro é a imagem inteira), sem descarte
            f.write(0x02)
            for (p in pedacosDeImagem(q)) {
                f.write(p.tipo.toByteArray(Charsets.US_ASCII))
                f.n32(p.tam)
                f.write(p.dados, p.ini, p.tam)
                if (p.tam and 1 == 1) f.write(0)
            }
            corpo.pedaco("ANMF", f.toByteArray())
        }
        val c = corpo.toByteArray()
        val out = ByteArrayOutputStream(c.size + 12)
        out.write("RIFF".toByteArray(Charsets.US_ASCII))
        out.n32(c.size + 4)
        out.write("WEBP".toByteArray(Charsets.US_ASCII))
        out.write(c)
        return out.toByteArray()
    }
}
