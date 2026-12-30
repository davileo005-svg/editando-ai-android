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
    private external fun transcrever(ctx: Long, audio: FloatArray, idioma: String, prompt: String, threads: Int, caprichar: Boolean): ByteArray
    external fun progresso(): Int
    external fun cancelar()

    data class Palavra(val texto: String, val inicio: Double, val fim: Double)

    /** Uma palavra como veio do reconhecimento: quanta [certeza] ele tem (0 a 1) e a chance de ali não ter fala nenhuma. */
    data class Ouvida(val palavra: Palavra, val certeza: Float = 1f, val semFala: Float = 0f)

    private fun arquivoModelo(ctx: Context, preciso: Boolean) =
        File(ctx.filesDir, if (preciso) "ggml-small-q5_1.bin" else "ggml-base-q5_1.bin")

    private val trava = Any()

    /** O reconhecimento de voz (preciso) já está baixado neste aparelho? */
    fun modeloPronto(ctx: Context): Boolean = arquivoModelo(ctx, true).let { it.exists() && it.length() > 1_000_000 }

    /** Baixa o reconhecimento de voz preciso (~190 MB) e apaga o antigo "rápido", se tiver. */
    fun prepararModelo(ctx: Context, aoProgresso: (Float) -> Unit) {
        baixarModelo(ctx, true, aoProgresso)
        arquivoModelo(ctx, false).delete()
    }

    /** Baixa o modelo de voz uma única vez (~190 MB). Só um download por vez. */
    private fun baixarModelo(ctx: Context, @Suppress("UNUSED_PARAMETER") preciso: Boolean, aoProgresso: (Float) -> Unit): File = synchronized(trava) {
        baixarModeloSemTrava(ctx, aoProgresso)
    }

    private fun baixarModeloSemTrava(ctx: Context, aoProgresso: (Float) -> Unit): File {
        // Sempre o preciso: o rápido errava demais.
        val destino = arquivoModelo(ctx, true)
        if (destino.exists() && destino.length() > 1_000_000) return destino
        val parcial = File(destino.path + ".part")
        val con = URL("https://huggingface.co/ggerganov/whisper.cpp/resolve/main/" + destino.name)
            .openConnection() as HttpURLConnection
        con.instanceFollowRedirects = true
        con.connectTimeout = 20_000
        con.readTimeout = 30_000
        try {
            if (con.responseCode !in 200..299) throw IOException(tr("não foi possível baixar o reconhecimento de voz (") + con.responseCode + ")")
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
            if (total > 0 && lidos != total) throw IOException(tr("o download do reconhecimento de voz foi interrompido"))
        } catch (e: IOException) {
            parcial.delete()
            throw IOException(e.message ?: tr("sem internet para baixar o reconhecimento de voz"))
        } finally {
            con.disconnect()
        }
        parcial.renameTo(destino)
        return destino
    }

    // Trocas comuns de escrita informal (o Whisper às vezes escreve assim).
    private val TROCAS = mapOf(
        "vc" to "você", "vcs" to "vocês", "voce" to "você", "voces" to "vocês", "tb" to "também", "tbm" to "também",
        "tambem" to "também", "pq" to "porque", "hj" to "hoje", "blz" to "beleza", "msm" to "mesmo", "td" to "tudo",
        "nao" to "não", "entao" to "então", "porem" to "porém", "alem" to "além", "ate" to "até", "ja" to "já",
        "voce's" to "vocês", "tá bom" to "tá bom", "ok" to "ok", "aí" to "aí", "ai" to "aí", "vamo" to "vamos",
    )

    /** Corrige palavras escritas errado, maiúsculas no começo das frases e pontuação repetida. */
    private fun corrigirTexto(lista: List<Palavra>): List<Palavra> {
        val molde = Regex("^([^\\p{L}\\p{N}]*)([\\p{L}\\p{N}']+)(.*)$")
        var maiuscula = true
        return lista.map { p ->
            var t = p.texto.trim()
            val m = molde.find(t)
            if (m != null) {
                val (antes, palavra, depois) = m.destructured
                var nova = TROCAS[palavra.lowercase()]?.let { r ->
                    if (palavra[0].isUpperCase()) r.replaceFirstChar { it.uppercase() } else r
                } ?: palavra
                if (maiuscula) nova = nova.replaceFirstChar { it.uppercase() }
                t = antes + nova + depois.replace(Regex("([.!?,])\\1+"), "$1")
            }
            maiuscula = t.endsWith(".") || t.endsWith("!") || t.endsWith("?")
            p.copy(texto = t)
        }
    }

    /** Alguém pediu para parar: vale também para os vídeos que ainda estão na fila. */
    @Volatile private var pedidoParar = false

    fun parar() {
        pedidoParar = true
        cancelar()
    }

    fun transcreverPalavras(
        ctx: Context,
        audio16k: FloatArray,
        idioma: String,
        @Suppress("UNUSED_PARAMETER") preciso: Boolean,
        aoBaixar: (Float) -> Unit,
        aoComecar: () -> Unit,
        corrigir: Boolean = false,
    ): List<Palavra> = abrir(ctx, aoBaixar, aoComecar).use { it.ouvir(audio16k, idioma, corrigir) }

    /** Abre o reconhecimento uma vez só, para ouvir um ou vários vídeos em seguida. Feche no fim. */
    fun abrir(ctx: Context, aoBaixar: (Float) -> Unit, aoComecar: () -> Unit = {}): Ouvido {
        val modelo = baixarModelo(ctx, true, aoBaixar)
        // um por vez: dois reconhecimentos juntos não cabem na memória e travavam o celular
        vez.acquireUninterruptibly()
        try {
            pedidoParar = false
            aoComecar()
            val c = carregar(modelo.absolutePath)
            if (c == 0L) {
                modelo.delete()
                throw IllegalStateException(tr("o arquivo de reconhecimento de voz estava corrompido, tente de novo"))
            }
            return Ouvido(c)
        } catch (e: Throwable) {
            vez.release()
            throw e
        }
    }

    private val vez = java.util.concurrent.Semaphore(1)

    class Ouvido internal constructor(private val c: Long) : java.io.Closeable {
        val parado: Boolean get() = pedidoParar

        /** [comExemplo]: mostra ao reconhecimento uma frase bem escrita, para ele pontuar e acentuar igual. */
        fun ouvir(audio16k: FloatArray, idioma: String, corrigir: Boolean, comExemplo: Boolean = true): List<Palavra> {
            val threads = Runtime.getRuntime().availableProcessors().coerceIn(2, 6)
            val prompt = if (!comExemplo) "" else when (idioma) {
                "pt" -> "Olá, tudo bem? Hoje eu vou te mostrar uma coisa muito importante."
                "es" -> "Hola, ¿qué tal? Hoy te voy a mostrar algo muy importante."
                "en" -> "Hey, how are you? Today I'm going to show you something really important."
                "fr" -> "Salut, ça va ? Aujourd'hui je vais te montrer quelque chose de très important."
                else -> ""
            }
            val bytes = transcrever(c, audio16k, idioma, prompt, threads, corrigir)
            return String(bytes, Charsets.UTF_8).lineSequence().mapNotNull { linha ->
                val p = linha.split('\t')
                if (p.size < 3) return@mapNotNull null
                val t = p[2].trim()
                if (t.isEmpty()) return@mapNotNull null
                val ini = (p[0].toLongOrNull() ?: return@mapNotNull null) / 100.0
                val fim = (p[1].toLongOrNull() ?: return@mapNotNull null) / 100.0
                Ouvida(Palavra(t, ini, maxOf(fim, ini + 0.05)), p.getOrNull(3)?.toFloatOrNull() ?: 1f, p.getOrNull(4)?.toFloatOrNull() ?: 0f)
            }.toList()
                // "[música de fundo]", aplausos e frases inventadas no silêncio não são fala: não viram legenda
                .let { SemFala.limpar(it, prompt) }
                .let { if (corrigir) corrigirTexto(it) else it }
                // encaixa cada palavra onde a voz realmente está (legenda sincronizada)
                .let { lista -> try { Sincronia.ajustar(lista, audio16k) } catch (_: Throwable) { lista } }
        }

        private var fechado = false

        override fun close() {
            if (fechado) return
            fechado = true
            try { liberar(c) } finally { vez.release() }
        }
    }
}
