package ai.editando.app.ui

import android.content.Context
import ai.editando.app.Whisper
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Guarda o projeto de cada vídeo exportado (vídeo original, fala reconhecida já corrigida
 * e as opções escolhidas), para dar para reeditar pelo Histórico sem reconhecer a fala de novo.
 */
object ProjetosSalvos {
    class Salvo(val video: String, val duracaoMs: Long, val palavras: List<Whisper.Palavra>?, val opcoes: JSONObject)

    private fun pasta(ctx: Context) = File(ctx.filesDir, "projetos").apply { mkdirs() }
    private fun arquivo(ctx: Context, chave: String) =
        File(pasta(ctx), Integer.toHexString(chave.hashCode()) + "_" + chave.length + ".json")

    fun existe(ctx: Context, chave: String): Boolean = arquivo(ctx, chave).exists()

    fun salvar(ctx: Context, chave: String, pr: Projeto, video: String, duracaoMs: Long) {
        try {
            val o = JSONObject()
            o.put("video", video)
            o.put("duracao", duracaoMs)
            o.put("opcoes", pr.paraJson())
            pr.palavras?.let { lista ->
                val arr = JSONArray()
                lista.forEach { w -> arr.put(JSONArray().put(w.texto).put(w.inicio).put(w.fim)) }
                o.put("palavras", arr)
            }
            arquivo(ctx, chave).writeText(o.toString())
        } catch (_: Exception) {
        }
    }

    fun carregar(ctx: Context, chave: String): Salvo? = try {
        val o = JSONObject(arquivo(ctx, chave).readText())
        val palavras = o.optJSONArray("palavras")?.let { arr ->
            (0 until arr.length()).map { i ->
                val w = arr.getJSONArray(i)
                Whisper.Palavra(w.getString(0), w.getDouble(1), w.getDouble(2))
            }
        }
        Salvo(o.getString("video"), o.optLong("duracao"), palavras, o.optJSONObject("opcoes") ?: JSONObject())
    } catch (_: Exception) {
        null
    }

    fun apagar(ctx: Context, chave: String) {
        try { arquivo(ctx, chave).delete() } catch (_: Exception) {}
    }
}
