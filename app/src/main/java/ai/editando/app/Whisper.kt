package ai.editando.app

import android.content.Context
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Reconhecimento de fala dentro do celular (whisper.cpp). O vídeo não sai do aparelho. */
object Whisper {
    init {
        System.loadLibrary("editando")
    }

    private external fun carregar(caminho: String): Long
    private external fun liberar(ctx: Long)
    private external fun transcrever(ctx: Long, audio: FloatArray, idioma: String, prompt: String, threads: Int): ByteArray
    external fun progresso(): Int
    external fun cancelar()

    data class Palavra(val texto: String, val inicio: Double, val fim: Double)

    private fun arquivoModelo(ctx: Context, preciso: Boolean) =
        File(ctx.filesDir, if (preciso) "ggml-small-q5_1.bin" else "ggml-base-q5_1.bin")

    /** Baixa o modelo de voz uma única vez (60 MB no modo rápido, 190 MB no preciso). */
    private fun baixarModelo(ctx: Context, preciso: Boolean, aoProgresso: (Float) -> Unit): File {
        val destino = arquivoModelo(ctx, preciso)
        if (destino.exists() && destino.length() > 1_000_000) return destino
        val parcial = File(destino.path + ".part")
        val con = URL("https://huggingface.co/ggerganov/whisper.cpp/resolve/main/" + destino.name)
            .openConnection() as HttpURLConnection
        con.instanceFollowRedirects = true
        con.connectTimeout = 20_000
        con.readTimeout = 30_000
        try {
            if (con.responseCode !in 200..299) throw IOException("não foi possível baixar o reconhecimento de voz (" + con.responseCode + ")")
            val total = con.contentLengthLong
            var lidos = 0L
            con.inputStream.use { entrada ->
                parcial.outputStream().use { saida ->
                    val buf = ByteArray(256 * 1024)
                    var ultimo = 0L
                    while (true) {
                        val n = entrada.read(buf)
                        if (n < 0) break
                        saida.write(buf, 0, n)
                        lidos += n
                        if (total > 0 && lidos - ultimo > 1_000_000) {
                            ultimo = lidos
                            aoProgresso(lidos.toFloat() / total)
                        }
                    }
                }
            }
            if (total > 0 && lidos != total) throw IOException("o download do reconhecimento de voz foi interrompido")
        } catch (e: IOException) {
            parcial.delete()
            throw IOException(e.message ?: "sem internet para baixar o reconhecimento de voz")
        } finally {
            con.disconnect()
        }
        parcial.renameTo(destino)
        return destino
    }

    fun transcreverPalavras(
        ctx: Context,
        audio16k: FloatArray,
        idioma: String,
        preciso: Boolean,
        aoBaixar: (Float) -> Unit,
        aoComecar: () -> Unit,
    ): List<Palavra> {
        val modelo = baixarModelo(ctx, preciso, aoBaixar)
        aoComecar()
        val c = carregar(modelo.absolutePath)
        if (c == 0L) {
            modelo.delete()
            throw IllegalStateException("o arquivo de reconhecimento de voz estava corrompido, tente de novo")
        }
        try {
            val threads = Runtime.getRuntime().availableProcessors().coerceIn(2, 6)
            val prompt = when (idioma) {
                "pt" -> "Olá, tudo bem? Hoje eu vou te mostrar uma coisa muito importante."
                "es" -> "Hola, ¿qué tal? Hoy te voy a mostrar algo muy importante."
                else -> ""
            }
            val bytes = transcrever(c, audio16k, idioma, prompt, threads)
            return String(bytes, Charsets.UTF_8).lineSequence().mapNotNull { linha ->
                val p = linha.split('\t')
                if (p.size < 3) return@mapNotNull null
                val t = p[2].trim()
                if (t.isEmpty() || t.startsWith("[") || t.startsWith("(")) return@mapNotNull null
                val ini = (p[0].toLongOrNull() ?: return@mapNotNull null) / 100.0
                val fim = (p[1].toLongOrNull() ?: return@mapNotNull null) / 100.0
                Palavra(t, ini, maxOf(fim, ini + 0.05))
            }.toList()
        } finally {
            liberar(c)
        }
    }
}
