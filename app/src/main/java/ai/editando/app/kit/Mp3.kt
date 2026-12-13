package ai.editando.app.kit

import java.io.File
import java.io.OutputStream

/** Codificador de MP3 (LAME 3.100, LGPL, numa biblioteca separada). */
object Mp3 {
    init {
        System.loadLibrary("mp3lame")
        System.loadLibrary("editandomp3")
    }

    @JvmStatic external fun abrir(taxa: Int, kbps: Int): Long
    @JvmStatic external fun codificar(h: Long, esq: FloatArray, dir: FloatArray, n: Int): ByteArray
    @JvmStatic external fun terminar(h: Long): ByteArray
    @JvmStatic external fun descartar(h: Long)
}

/** Algo que recebe áudio estéreo em blocos (floats de -1 a 1). */
interface SaidaAudio {
    fun escrever(esq: FloatArray, dir: FloatArray, n: Int)
    fun fechar()
    fun descartar()
}

class SaidaMp3(private val arquivo: File, taxa: Int, kbps: Int) : SaidaAudio {
    private val h = Mp3.abrir(taxa, kbps).also { if (it == 0L) throw IllegalStateException("não deu para iniciar o MP3 nessa taxa ($taxa Hz)") }
    private val out: OutputStream = arquivo.outputStream().buffered(1 shl 16)
    private var aberto = true

    override fun escrever(esq: FloatArray, dir: FloatArray, n: Int) {
        if (n > 0) out.write(Mp3.codificar(h, esq, dir, n))
    }

    override fun fechar() {
        if (!aberto) return
        aberto = false
        out.write(Mp3.terminar(h))
        out.close()
    }

    override fun descartar() {
        if (aberto) {
            aberto = false
            Mp3.descartar(h)
            try { out.close() } catch (_: Exception) {}
        }
        arquivo.delete()
    }
}
