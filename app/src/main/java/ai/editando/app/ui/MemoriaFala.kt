package ai.editando.app.ui

import ai.editando.app.Whisper
import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.security.MessageDigest

/**
 * Lembra a fala de cada vídeo que o app já ouviu. Escolheu o mesmo vídeo de novo, em qualquer projeto: a fala
 * vem daqui na hora, com as correções que a pessoa fez.
 *
 * O vídeo é reconhecido pelo conteúdo (tamanho e o começo do arquivo), porque o endereço dele muda conforme o
 * lugar de onde foi escolhido (galeria, Google Fotos, arquivos).
 */
object MemoriaFala {
    private const val GUARDA = 300
    private const val COMECO = 512 * 1024
    private val marcas = java.util.concurrent.ConcurrentHashMap<String, String>()

    private fun pasta(ctx: Context) = File(ctx.filesDir, "falas").apply { mkdirs() }

    /** A marca do conteúdo: tamanho e os primeiros 512 KB. Vazio quando não deu para ler. */
    fun marca(entrada: InputStream, tamanho: Long): String {
        val d = MessageDigest.getInstance("SHA-256")
        d.update("$tamanho|".toByteArray())
        val b = ByteArray(32 * 1024)
        var lidos = 0
        while (lidos < COMECO) {
            val n = entrada.read(b, 0, minOf(b.size, COMECO - lidos))
            if (n < 0) break
            d.update(b, 0, n)
            lidos += n
        }
        if (lidos < 1000) return ""
        return d.digest().take(16).joinToString("") { "%02x".format(it) }
    }

    private fun marcaDe(ctx: Context, video: String): String = marcas[video] ?: try {
        val uri = Uri.parse(video)
        val tamanho = ctx.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
        val m = ctx.contentResolver.openInputStream(uri)?.use { marca(it, tamanho) } ?: ""
        if (m.isNotEmpty()) marcas[video] = m
        m
    } catch (_: Exception) {
        ""
    }

    private fun arquivo(ctx: Context, video: String, idioma: String): File? =
        marcaDe(ctx, video).takeIf { it.isNotEmpty() }?.let { File(pasta(ctx), "${it}_${idioma.filter { c -> c.isLetterOrDigit() }}.json") }

    /** A fala guardada, ou nulo se este vídeo ainda não foi ouvido neste idioma. Rodar fora da tela principal. */
    fun buscar(ctx: Context, video: String, idioma: String): List<Whisper.Palavra>? = try {
        val f = arquivo(ctx, video, idioma)
        if (f == null || !f.exists()) null
        else ai.editando.app.SemFala.semAnotacoes(deJson(JSONObject(f.readText()).getJSONArray("palavras"))).also { f.setLastModified(System.currentTimeMillis()) }
    } catch (_: Exception) {
        null
    }

    fun guardar(ctx: Context, video: String, idioma: String, palavras: List<Whisper.Palavra>) {
        try {
            val f = arquivo(ctx, video, idioma) ?: return
            gravarInteiro(f, JSONObject().put("palavras", paraJson(palavras)).toString())
            pasta(ctx).listFiles()?.takeIf { it.size > GUARDA }?.sortedByDescending { it.lastModified() }?.drop(GUARDA)?.forEach { it.delete() }
        } catch (_: Exception) {
        }
    }

    fun paraJson(l: List<Whisper.Palavra>): JSONArray = JSONArray().apply { l.forEach { put(JSONArray().put(it.texto).put(it.inicio).put(it.fim)) } }
    fun deJson(a: JSONArray): List<Whisper.Palavra> = (0 until a.length()).map { i -> a.getJSONArray(i).let { Whisper.Palavra(it.getString(0), it.getDouble(1), it.getDouble(2)) } }
}

/** Grava num arquivo ao lado e só depois troca: se o celular desligar no meio, o arquivo antigo continua inteiro. */
fun gravarInteiro(f: File, texto: String) {
    val novo = File(f.path + ".novo")
    java.io.FileOutputStream(novo).use { it.write(texto.toByteArray()); it.fd.sync() }
    if (!novo.renameTo(f)) {
        f.delete()
        if (!novo.renameTo(f)) { f.writeText(texto); novo.delete() }
    }
}
