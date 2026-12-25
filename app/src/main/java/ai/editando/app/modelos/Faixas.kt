package ai.editando.app.modelos

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.LruCache
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Música de verdade, gravada por um artista e liberada em domínio público (CC0). */
data class Faixa(
    val id: String, val nome: String, val artista: String, val clima: String, val url: String,
    val kbps: Int,           // taxa fixa: dá para baixar só o trecho usado
    val desloca: Long,       // onde o som começa no arquivo (depois da capa do disco)
    val inicio: Double,      // melhor trecho, já em cima da batida
    val bpm: Double,
)

object Faixas {
    @Volatile private var lista: List<Faixa>? = null

    fun todas(ctx: Context): List<Faixa> {
        lista?.let { return it }
        val l = try {
            val a = JSONArray(ctx.assets.open("faixas.json").bufferedReader().use { it.readText() })
            (0 until a.length()).map { i ->
                val o = a.getJSONObject(i)
                Faixa(o.getString("id"), o.getString("nome"), o.getString("artista"), o.optString("clima"), o.getString("url"),
                    o.getInt("kbps"), o.getLong("desloca"), o.getDouble("inicio"), o.getDouble("bpm"))
            }
        } catch (_: Exception) { emptyList() }
        lista = l
        return l
    }

    fun porId(ctx: Context, id: String?): Faixa? = todas(ctx).firstOrNull { it.id == id }

    /** Baixa só o trecho usado (menos de 1 MB) e guarda. Rodar fora da tela principal. */
    fun trecho(ctx: Context, f: Faixa, inicio: Double, dur: Double): File {
        val pasta = File(ctx.cacheDir, "faixas").apply { mkdirs() }
        val destino = File(pasta, "${f.id}_${(inicio * 100).toInt()}_${(dur * 10).toInt()}.mp3")
        if (destino.exists() && destino.length() > 20_000) return destino
        val porSeg = f.kbps * 1000.0 / 8
        val de = f.desloca + (inicio * porSeg).toLong()
        val ate = de + ((dur + 0.6) * porSeg).toLong()
        val c = URL(f.url).openConnection() as HttpURLConnection
        c.connectTimeout = 12_000
        c.readTimeout = 25_000
        c.setRequestProperty("Range", "bytes=$de-$ate")
        val dados = try {
            when (c.responseCode) {
                206 -> c.inputStream.use { it.readBytes() }
                200 -> c.inputStream.use { it.readBytes() }.let { it.copyOfRange(de.toInt().coerceAtMost(it.size), ate.toInt().coerceAtMost(it.size)) }
                else -> throw java.io.IOException("erro ${c.responseCode}")
            }
        } finally { c.disconnect() }
        val k = primeiroQuadro(dados)
        val tmp = File(pasta, destino.name + ".tmp")
        tmp.outputStream().use { it.write(dados, k, dados.size - k) }
        if (!tmp.renameTo(destino)) { tmp.copyTo(destino, true); tmp.delete() }
        return destino
    }

    /** Começa num quadro inteiro do MP3 (o corte caiu no meio de um). */
    internal fun primeiroQuadro(b: ByteArray): Int {
        fun tamanho(i: Int): Int {
            if (i + 4 > b.size) return 0
            val b1 = b[i + 1].toInt() and 0xFF; val b2 = b[i + 2].toInt() and 0xFF
            if ((b[i].toInt() and 0xFF) != 0xFF || (b1 and 0xFE) != 0xFA) return 0     // MPEG 1, camada 3
            val taxa = intArrayOf(0, 32, 40, 48, 56, 64, 80, 96, 112, 128, 160, 192, 224, 256, 320, 0)[b2 shr 4]
            val hz = intArrayOf(44100, 48000, 32000, 0)[(b2 shr 2) and 3]
            return if (taxa == 0 || hz == 0) 0 else 144_000 * taxa / hz + ((b2 shr 1) and 1)
        }
        for (i in 0 until minOf(6000, b.size - 4)) {
            val t = tamanho(i)
            if (t > 0 && tamanho(i + t) > 0) return i
        }
        return 0
    }
}

/** Fotos de exemplo das capas (pessoas e lugares de verdade, licença livre). Vêm no app em texto (base64). */
object FotosDemo {
    private val cache = object : LruCache<String, Bitmap>(28 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    @Volatile private var guardados: Map<String, String>? = null

    /** assets/capas/NN.txt: uma foto por linha, "nome:base64" (WebP). */
    @Synchronized
    private fun textos(ctx: Context): Map<String, String> {
        guardados?.let { return it }
        val m = HashMap<String, String>()
        for (a in ctx.assets.list("capas") ?: emptyArray()) {
            ctx.assets.open("capas/$a").bufferedReader().useLines { ls -> ls.forEach { l -> val i = l.indexOf(':'); if (i > 0) m[l.substring(0, i)] = l.substring(i + 1) } }
        }
        guardados = m
        return m
    }

    fun foto(ctx: Context, nome: String): Bitmap? {
        cache.get(nome)?.let { return it }
        return try {
            val b = Base64.decode(textos(ctx)[nome] ?: return null, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(b, 0, b.size)?.also { cache.put(nome, it) }
        } catch (_: Exception) { null }
    }

    /** A foto de exemplo de cada lugar do modelo. */
    fun doModelo(ctx: Context, m: Modelo): Map<Int, Bitmap> {
        if (m.capas.isEmpty()) return emptyMap()
        val r = HashMap<Int, Bitmap>()
        m.grupos.forEachIndexed { i, g -> foto(ctx, m.capas[i % m.capas.size])?.let { r[g] = it } }
        return r
    }
}
