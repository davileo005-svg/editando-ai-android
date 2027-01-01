package ai.editando.app.ui

import ai.editando.app.Whisper
import ai.editando.app.tr
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import org.json.JSONArray
import org.json.JSONObject

/**
 * Uma imagem em cima do vídeo: a pessoa continua aparecendo e falando ("olha essa notícia"), e a imagem entra do lado.
 * [de] e [ate] são segundos do vídeo original, como em [Parte].
 */
data class ImagemPorCima(
    val id: Int,
    /** O arquivo guardado no app, já virado do lado certo. */
    val arquivo: String,
    /** Largura dividida pela altura. */
    val proporcao: Float,
    val de: Double,
    val ate: Double,
    /** O meio da imagem na tela, de 0 a 1. */
    val x: Float = 0.5f,
    val y: Float = 0.27f,
    /** Quanto da largura da tela ela ocupa. */
    val tamanho: Float = 0.72f,
    val entrada: String = "pulo",
    val saida: String = "encolher",
    val moldura: String = "cartao",
    val som: Boolean = true,
    /** A pessoa pôs no lugar com o dedo: vale exatamente onde e do tamanho que ela deixou, até maior que a tela. */
    val livre: Boolean = false,
    /** Inclinação, em graus. */
    val giro: Float = 0f,
) {
    fun paraJson(): JSONObject = JSONObject().put("id", id).put("arquivo", arquivo).put("proporcao", proporcao.toDouble()).put("de", de).put("ate", ate)
        .put("x", x.toDouble()).put("y", y.toDouble()).put("tamanho", tamanho.toDouble()).put("entrada", entrada).put("saida", saida).put("moldura", moldura).put("som", som).put("livre", livre).put("giro", giro.toDouble())

    companion object {
        fun lista(a: JSONArray?): List<ImagemPorCima> = if (a == null) emptyList() else (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            ImagemPorCima(
                o.getInt("id"), o.getString("arquivo"), o.optDouble("proporcao", 1.0).toFloat(), o.getDouble("de"), o.getDouble("ate"),
                o.optDouble("x", 0.5).toFloat(), o.optDouble("y", 0.27).toFloat(), o.optDouble("tamanho", 0.72).toFloat(),
                o.optString("entrada", "pulo"), o.optString("saida", "encolher"), o.optString("moldura", "cartao"), o.optBoolean("som", true),
                o.optBoolean("livre"), o.optDouble("giro", 0.0).toFloat(),
            )
        }
    }
}

/** Como a imagem está num instante: deslocamento (em telas), tamanho, giro e transparência. */
class PoseImagem(val dx: Float = 0f, val dy: Float = 0f, val escala: Float = 1f, val giro: Float = 0f, val alfa: Float = 1f, /** Quanto dela já apareceu, de cima para baixo. */ val abre: Float = 1f)

object ImagensPorCima {
    const val ENTRA = 0.46
    const val SAI = 0.26

    val ENTRADAS = listOf(
        Escolha("pulo", tr("Pulo"), tr("Cresce rápido, passa um tiquinho do tamanho e assenta. A mais usada.")),
        Escolha("surgir", tr("Aparecer"), tr("Surge aos poucos, bem suave.")),
        Escolha("cima", tr("De cima"), tr("Desce do alto da tela e freia no lugar.")),
        Escolha("baixo", tr("De baixo"), tr("Sobe da parte de baixo da tela.")),
        Escolha("esquerda", tr("Da esquerda"), tr("Entra deslizando pelo lado esquerdo.")),
        Escolha("direita", tr("Da direita"), tr("Entra deslizando pelo lado direito.")),
        Escolha("cair", tr("Cair"), tr("Cai na tela como uma foto jogada na mesa.")),
        Escolha("girar", tr("Girando"), tr("Entra girando e para reta.")),
        Escolha("abrir", tr("Abrir"), tr("Abre de cima para baixo, como uma folha.")),
        Escolha("nenhuma", tr("Direto"), tr("Aparece de uma vez, sem movimento.")),
    )
    val SAIDAS = listOf(
        Escolha("encolher", tr("Encolher"), tr("Diminui e some.")),
        Escolha("surgir", tr("Sumir"), tr("Desaparece aos poucos.")),
        Escolha("cima", tr("Para cima"), tr("Sai pelo alto da tela.")),
        Escolha("baixo", tr("Para baixo"), tr("Sai pela parte de baixo.")),
        Escolha("esquerda", tr("Para a esquerda"), tr("Sai pelo lado esquerdo.")),
        Escolha("direita", tr("Para a direita"), tr("Sai pelo lado direito.")),
        Escolha("nenhuma", tr("Direto"), tr("Some de uma vez.")),
    )
    val MOLDURAS = listOf(
        Escolha("cartao", tr("Cartão"), tr("Cantos arredondados e sombra. Bom para notícia e print.")),
        Escolha("branca", tr("Borda branca"), tr("Como foto revelada.")),
        Escolha("adesivo", tr("Adesivo"), tr("Contorno branco grosso, levemente torta, como figurinha.")),
        Escolha("redonda", tr("Redonda"), tr("Um círculo. Bom para rosto e logo.")),
        Escolha("limpa", tr("Sem moldura"), tr("A imagem pura. Bom para PNG sem fundo.")),
    )
    val TAMANHOS = listOf("p" to 0.42f, "m" to 0.58f, "g" to 0.72f, "gg" to 0.9f)

    /** Mola de verdade: chega, passa um pouco e volta. [e] de 0 a 1. */
    private fun mola(e: Double, amortece: Double = 6.5, volta: Double = 1.35): Float = if (e >= 1) 1f else (1 - exp(-amortece * e) * cos(volta * 2 * PI * e * 0.75)).toFloat()
    private fun freia(e: Double): Float = (1 - (1 - e.coerceIn(0.0, 1.0)).let { it * it * it * it }).toFloat()
    private fun acelera(e: Double): Float = e.coerceIn(0.0, 1.0).let { it * it * it }.toFloat()

    /** A pose aos [t] segundos de uma imagem que fica [dura] segundos na tela. */
    fun pose(im: ImagemPorCima, t: Double, dura: Double): PoseImagem {
        // enquanto está na tela ela chega perto bem devagar: imagem parada parece colada
        val vive = 1f + 0.035f * (t / maxOf(dura, 0.5)).coerceIn(0.0, 1.0).toFloat()
        val torta = if (im.moldura == "adesivo") (if (im.id % 2 == 0) -3.5f else 3.5f) else 0f
        val entra = min(ENTRA, dura * 0.4)
        val sai = min(SAI, dura * 0.3)
        if (t < entra && im.entrada != "nenhuma") {
            val e = (t / entra).coerceIn(0.0, 1.0)
            val m = mola(e)
            val f = freia(e)
            val aparece = (e / 0.35).coerceIn(0.0, 1.0).toFloat()
            return when (im.entrada) {
                "surgir" -> PoseImagem(escala = (0.96f + 0.04f * f) * vive, giro = torta, alfa = (e / 0.85).coerceIn(0.0, 1.0).toFloat())
                "cima" -> PoseImagem(dy = -(im.y + 0.5f) * (1 - m), escala = vive, giro = torta + 4f * (1 - f), alfa = aparece)
                "baixo" -> PoseImagem(dy = (1.5f - im.y) * (1 - m), escala = vive, giro = torta - 4f * (1 - f), alfa = aparece)
                "esquerda" -> PoseImagem(dx = -(im.x + 0.6f) * (1 - m), escala = vive, giro = torta - 5f * (1 - f), alfa = aparece)
                "direita" -> PoseImagem(dx = (1.6f - im.x) * (1 - m), escala = vive, giro = torta + 5f * (1 - f), alfa = aparece)
                "cair" -> PoseImagem(escala = (1f + 0.75f * (1 - freia(e * 1.35))) * (1f - 0.03f * sin(e * PI * 2.0).toFloat() * (1 - e).toFloat()) * vive, giro = torta + 13f * (1 - f), alfa = aparece)
                "girar" -> PoseImagem(escala = (0.3f + 0.7f * m) * vive, giro = torta - 150f * (1 - f), alfa = aparece)
                "abrir" -> PoseImagem(escala = vive, giro = torta, abre = f)
                else -> PoseImagem(escala = (0.35f + 0.65f * m) * vive, giro = torta + 6f * (1 - m), alfa = (e / 0.2).coerceIn(0.0, 1.0).toFloat())
            }
        }
        val falta = dura - t
        if (falta < sai && im.saida != "nenhuma") {
            val e = 1 - falta / sai
            val a = acelera(e)
            return when (im.saida) {
                "surgir" -> PoseImagem(escala = vive, giro = torta, alfa = (1 - e).coerceIn(0.0, 1.0).toFloat())
                "cima" -> PoseImagem(dy = -(im.y + 0.5f) * a, escala = vive, giro = torta)
                "baixo" -> PoseImagem(dy = (1.5f - im.y) * a, escala = vive, giro = torta)
                "esquerda" -> PoseImagem(dx = -(im.x + 0.6f) * a, escala = vive, giro = torta - 5f * a)
                "direita" -> PoseImagem(dx = (1.6f - im.x) * a, escala = vive, giro = torta + 5f * a)
                else -> PoseImagem(escala = (1f - 0.6f * a) * vive, giro = torta, alfa = (1f - a * a))
            }
        }
        return PoseImagem(escala = vive, giro = torta)
    }

    private fun formato(im: ImagemPorCima) = if (im.moldura == "redonda") 1f else im.proporcao.coerceIn(0.2f, 5f)

    /** Até que largura a imagem pode crescer (1 = a largura da tela): um pouco mais do que o bastante para cobrir tudo. */
    fun maiorTamanho(im: ImagemPorCima, aTela: Float): Float = maxOf(1f, formato(im) / aTela) * 1.3f

    /** A imagem levada com o dedo: o meio em [cx], [cy] e a largura [larg], na mesma medida de [w] e [h]. */
    fun mover(im: ImagemPorCima, cx: Float, cy: Float, larg: Float, giro: Float, w: Float, h: Float): ImagemPorCima = im.copy(
        livre = true, x = (cx / w).coerceIn(0f, 1f), y = (cy / h).coerceIn(0f, 1f),
        tamanho = (larg / w).coerceIn(0.14f, maiorTamanho(im, w / h)), giro = giro,
    )

    /** Os lugares prontos: "cima", "meio", "baixo" ou "tela" (cobre tudo). */
    fun levar(im: ImagemPorCima, onde: String, aTela: Float): ImagemPorCima {
        val h = 1000f
        val w = h * aTela
        if (onde == "tela") return mover(im, w / 2, h / 2, maxOf(w, h * formato(im)), 0f, w, h)
        val r = lugar(im.copy(giro = 0f), w.toInt(), h.toInt())
        // de tela cheia para um canto: volta para um tamanho que caiba
        val larg = minOf(r.width(), w * 0.9f, h * 0.6f * formato(im))
        val meia = larg / formato(im) / 2
        return mover(im, w / 2, when (onde) { "cima" -> h * 0.05f + meia; "baixo" -> h * 0.95f - meia; else -> h / 2 }, larg, 0f, w, h)
    }

    /** O ponto ([x], [y]) está em cima da imagem? [folga] = quanto pode errar para fora. */
    fun pega(im: ImagemPorCima, w: Int, h: Int, x: Float, y: Float, folga: Float = 0f): Boolean {
        val r = lugar(im, w, h)
        val g = Math.toRadians(-im.giro.toDouble())
        val dx = x - r.centerX()
        val dy = y - r.centerY()
        val px = dx * cos(g) - dy * sin(g)
        val py = dx * sin(g) + dy * cos(g)
        return kotlin.math.abs(px) <= r.width() / 2 + folga && kotlin.math.abs(py) <= r.height() / 2 + folga
    }

    /** O retângulo da imagem na tela (sem animação e sem giro). Enquanto a pessoa não mexe com o dedo, nunca passa das bordas. */
    fun lugar(im: ImagemPorCima, w: Int, h: Int): RectF {
        val a = formato(im)
        if (im.livre) {
            val lw = w * im.tamanho
            return RectF(w * im.x - lw / 2, h * im.y - lw / a / 2, w * im.x + lw / 2, h * im.y + lw / a / 2)
        }
        var lw = w * im.tamanho.coerceIn(0.15f, 1f)
        var lh = lw / a
        // imagem comprida (print de celular) não pode tomar a tela inteira
        val maxH = h * 0.62f
        if (lh > maxH) { lh = maxH; lw = lh * a }
        val m = w * 0.03f
        val cx = (w * im.x).coerceIn(lw / 2 + m, maxOf(lw / 2 + m, w - lw / 2 - m))
        val cy = (h * im.y).coerceIn(lh / 2 + h * 0.035f, maxOf(lh / 2 + h * 0.035f, h - lh / 2 - h * 0.035f))
        return RectF(cx - lw / 2, cy - lh / 2, cx + lw / 2, cy + lh / 2)
    }

    fun desenhar(c: Canvas, im: ImagemPorCima, foto: Bitmap, w: Int, h: Int, t: Double, dura: Double) {
        val p = pose(im, t, dura)
        if (p.alfa <= 0.01f || p.escala <= 0.01f) return
        val r = lugar(im, w, h)
        val u = min(w.toFloat(), h * 0.62f)
        val camada = if (p.alfa < 0.995f) c.saveLayerAlpha(0f, 0f, w.toFloat(), h.toFloat(), (p.alfa * 255).toInt()) else c.save()
        c.translate(r.centerX() + p.dx * w, r.centerY() + p.dy * h)
        c.rotate(p.giro + im.giro)
        c.scale(p.escala, p.escala)
        val q = RectF(-r.width() / 2, -r.height() / 2, r.width() / 2, r.height() / 2)
        if (p.abre < 0.999f) c.clipRect(q.left - u * 0.1f, q.top - u * 0.1f, q.right + u * 0.1f, q.top + (q.height() + u * 0.1f) * p.abre)
        val canto = when (im.moldura) { "cartao" -> u * 0.035f; "branca" -> u * 0.008f; "adesivo" -> u * 0.03f; "redonda" -> q.width() / 2; else -> 0f }
        val borda = when (im.moldura) { "branca" -> u * 0.022f; "adesivo" -> u * 0.017f; "redonda" -> u * 0.012f; else -> 0f }
        val pincel = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        if (im.moldura != "limpa") {
            // sombra macia: descola a imagem do vídeo
            pincel.color = if (borda > 0) Color.WHITE else 0xFF101014.toInt()
            pincel.setShadowLayer(u * 0.05f, 0f, u * 0.018f, 0x8C000000.toInt())
            val fora = RectF(q.left - borda, q.top - borda, q.right + borda, q.bottom + borda + if (im.moldura == "branca") borda * 1.6f else 0f)
            c.drawRoundRect(fora, canto + borda, canto + borda, pincel)
            pincel.clearShadowLayer()
        }
        // preenche o retângulo sem esticar: corta só a sobra
        val z = maxOf(q.width() / foto.width, q.height() / foto.height)
        val m = Matrix().apply { setScale(z, z); postTranslate(q.centerX() - foto.width * z / 2, q.centerY() - foto.height * z / 2) }
        pincel.shader = BitmapShader(foto, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply { setLocalMatrix(m) }
        pincel.color = Color.WHITE
        c.drawRoundRect(q, canto, canto, pincel)
        c.restoreToCount(camada)
    }

    /** Abre a imagem no tamanho em que ela vai aparecer. */
    fun abrir(arquivo: String, largura: Int): Bitmap? = try {
        val op = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(arquivo, op)
        var a = 1
        while (op.outWidth / (a * 2) >= largura) a *= 2
        BitmapFactory.decodeFile(arquivo, BitmapFactory.Options().apply { inSampleSize = a })
    } catch (_: Throwable) {
        null
    }

    // ---------------------------------------------------------------- em que hora ela entra

    /** Palavras de quem está mostrando alguma coisa. */
    private val MOSTRANDO = setOf(
        "olha", "olhe", "olhem", "olhar", "veja", "vejam", "vê", "repara", "reparem", "presta", "mostrar", "mostrando", "mostro", "notícia", "noticia", "manchete", "matéria", "print", "foto", "imagem", "tela",
        "look", "see", "check", "this", "here", "news", "picture", "photo", "screenshot", "mira", "miren", "esta", "noticia", "aquí", "regarde", "regardez", "voici",
    )
    private val APONTANDO = setOf("essa", "esse", "isso", "aqui", "esta", "este", "isto", "aí", "aqui,", "desse", "dessa", "nessa", "nesse")

    /** As horas (no vídeo original) em que a pessoa está mostrando alguma coisa, na ordem. */
    fun momentos(palavras: List<Whisper.Palavra>): List<Double> {
        val out = ArrayList<Double>()
        for ((i, w) in palavras.withIndex()) {
            val n = Analise.normal(w.escrita)
            // "olha essa", "vê aqui": verbo de mostrar com uma palavra que aponta logo depois; ou o próprio nome da coisa
            val perto = (i + 1..minOf(i + 3, palavras.size - 1)).any { Analise.normal(palavras[it].escrita) in APONTANDO + MOSTRANDO }
            val forte = n in MOSTRANDO && (perto || n in setOf("notícia", "noticia", "manchete", "print", "foto", "imagem"))
            if (forte && w.inicio - (out.lastOrNull() ?: -99.0) > 3.0) out += w.inicio
        }
        return out
    }

    /** Quando pôr uma imagem que a pessoa adicionou com o vídeo parado em [agora] (original). */
    fun quando(palavras: List<Whisper.Palavra>, agora: Double, ocupadas: List<Pair<Double, Double>>): Double =
        momentos(palavras).filter { m -> kotlin.math.abs(m - agora) < 8 && ocupadas.none { m >= it.first - 0.5 && m < it.second } }.minByOrNull { kotlin.math.abs(it - agora) } ?: agora

    /** Até quando ela fica: o fim da frase, de 2,5 a 5 segundos. */
    fun fim(palavras: List<Whisper.Palavra>, comeco: Double, limite: Double): Double {
        var f = comeco + 3.2
        val i = palavras.indexOfFirst { it.fim > comeco }
        if (i >= 0) {
            var j = i
            while (j < palavras.size - 1 && !palavras[j].texto.trimEnd().let { it.endsWith(".") || it.endsWith("!") || it.endsWith("?") } && palavras[j + 1].inicio - palavras[j].fim < 0.6) j++
            f = palavras[j].fim + 0.3
        }
        return f.coerceIn(comeco + 2.5, comeco + 5.0).coerceAtMost(maxOf(limite, comeco + 1.0))
    }

    /** Espalha [n] imagens pela fala: primeiro nos momentos em que a pessoa mostra algo, depois no começo das frases. */
    fun distribuir(palavras: List<Whisper.Palavra>, n: Int, ini: Double, fim: Double): List<Pair<Double, Double>> {
        if (n <= 0 || fim - ini < 2.0) return emptyList()
        val fala = palavras.filter { it.inicio >= ini - 0.01 && it.fim <= fim + 0.3 && !it.aMao }
        val vao = (fim - ini) / n
        val bons = momentos(fala)
        val frases = fala.filterIndexed { i, w -> i == 0 || w.inicio - fala[i - 1].fim > 0.35 || fala[i - 1].texto.trimEnd().let { it.endsWith(".") || it.endsWith("?") || it.endsWith("!") } }.map { it.inicio }
        val out = ArrayList<Pair<Double, Double>>()
        for (k in 0 until n) {
            val a = ini + vao * k
            val b = a + vao
            val livre = maxOf(a, (out.lastOrNull()?.second ?: ini) + 0.3)
            // a primeira imagem nunca entra em cima da primeira palavra
            val desde = if (k == 0) maxOf(livre, ini + minOf(1.0, vao * 0.2)) else livre
            val t = bons.firstOrNull { it >= desde && it < b } ?: frases.firstOrNull { it >= desde && it < b - 1.0 } ?: desde
            if (fim - t < 1.0) break
            val limite = if (k == n - 1) fim else minOf(fim, b + vao * 0.4)
            out += t to fim(fala, t, limite)
        }
        return out
    }
}
