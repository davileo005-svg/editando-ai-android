package ai.editando.app.modelos

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import org.json.JSONArray
import org.json.JSONObject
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
    val dur: Double = 0.0,   // música inteira, em segundos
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
                    o.getInt("kbps"), o.getLong("desloca"), o.getDouble("inicio"), o.getDouble("bpm"), o.optDouble("dur", 0.0))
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

/**
 * Fotos de exemplo das capas: pessoas e lugares de verdade, com licença livre (créditos em tools/modelos2/CREDITOS.md).
 * Cada foto é baixada uma vez só, reduzida e guardada no aparelho.
 */
object FotosDemo {
    private val cache = object : LruCache<String, Bitmap>(28 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }
    private val travas = java.util.concurrent.ConcurrentHashMap<String, Any>()
    @Volatile private var lista: JSONObject? = null

    private fun origem(ctx: Context, nome: String): JSONObject? {
        val l = lista ?: try { JSONObject(ctx.assets.open("fotos.json").bufferedReader().use { it.readText() }).also { lista = it } } catch (_: Exception) { return null }
        return l.optJSONObject(nome)
    }

    fun foto(ctx: Context, nome: String): Bitmap? {
        cache.get(nome)?.let { return it }
        synchronized(travas.getOrPut(nome) { Any() }) {
            cache.get(nome)?.let { return it }
            val arq = File(File(ctx.filesDir, "fotos_exemplo").apply { mkdirs() }, "$nome.jpg")
            if (!arq.exists()) {
                try { baixar(origem(ctx, nome) ?: return null, arq) } catch (_: Exception) { return null }
            }
            return BitmapFactory.decodeFile(arq.path)?.also { cache.put(nome, it) }
        }
    }

    private fun baixar(o: JSONObject, destino: File) {
        val c = URL(o.getString("url")).openConnection() as HttpURLConnection
        c.connectTimeout = 10_000
        c.readTimeout = 20_000
        val dados = try {
            if (c.responseCode != 200) throw java.io.IOException("erro ${c.responseCode}")
            c.inputStream.use { it.readBytes() }
        } finally { c.disconnect() }
        val op = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(dados, 0, dados.size, op)
        var a = 1
        while (minOf(op.outWidth, op.outHeight) / (a * 2) >= 480) a *= 2
        val b = BitmapFactory.decodeByteArray(dados, 0, dados.size, BitmapFactory.Options().apply { inSampleSize = a }) ?: throw java.io.IOException("foto inválida")
        // foto deitada: fica só a parte com a pessoa
        val pronta = if (b.width > b.height) {
            val w = (b.height * 0.8f).toInt()
            val x = (b.width * o.optDouble("foco", 0.5) - w / 2.0).toInt().coerceIn(0, b.width - w)
            Bitmap.createBitmap(b, x, 0, w, b.height)
        } else b
        val tmp = File(destino.path + ".tmp")
        tmp.outputStream().use { pronta.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        tmp.renameTo(destino)
    }

    /** A foto de exemplo de cada lugar do modelo. */
    fun doModelo(ctx: Context, m: Modelo): Map<Int, Bitmap> {
        if (m.capas.isEmpty()) return emptyMap()
        val r = HashMap<Int, Bitmap>()
        m.grupos.forEachIndexed { i, g -> foto(ctx, m.capas[i % m.capas.size])?.let { r[g] = it } }
        return r
    }
}
