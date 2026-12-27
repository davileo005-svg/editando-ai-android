package ai.editando.app.ui

import ai.editando.app.tr
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/** Uma opção com nome e explicação (efeitos, transições, animações...). */
class Escolha(val id: String, val nome: String, val explicacao: String)

private fun cor(a: Float, r: Int, g: Int, b: Int) = Color.argb((a.coerceIn(0f, 1f) * 255).toInt(), r, g, b)

/** Efeitos que ficam em cima do vídeo inteiro, por baixo da legenda. */
object EfeitosVisuais {
    val TODOS = listOf(
        Escolha("nenhum", tr("Nenhum"), tr("O vídeo limpo, sem efeito por cima.")),
        Escolha("filme", tr("Grão de filme"), tr("Aquele chuvisco fininho de câmera de cinema.")),
        Escolha("antigo", tr("Filme antigo"), tr("Riscos, poeira e luz tremendo, como cinema antigo.")),
        Escolha("vhs", tr("Fita VHS"), tr("Linhas, chuvisco, a data no canto e a imagem falhando embaixo, como filmadora dos anos 90.")),
        Escolha("camera", tr("Câmera gravando"), tr("Moldura de câmera com o ponto vermelho e o tempo correndo.")),
        Escolha("aspero", tr("Textura áspera"), tr("Poeira, arranhões e bordas gastas. Deixa o vídeo pesado e bruto.")),
        Escolha("balada", tr("Luzes de balada"), tr("Feixes coloridos girando devagar, como numa festa.")),
        Escolha("luz", tr("Vazamento de luz"), tr("Manchas de luz quente passando devagar pelas bordas.")),
        Escolha("bokeh", tr("Luzes desfocadas"), tr("Bolas de luz flutuando, clima de festa ou noite.")),
        Escolha("brilhos", tr("Brilhos"), tr("Estrelinhas piscando. Bom para produto, beleza e antes e depois.")),
        Escolha("ouro", tr("Pó dourado"), tr("Pontinhos dourados subindo, com cara de premiação.")),
        Escolha("confete", tr("Confete"), tr("Papel picado caindo. Para comemorar, promoção e aniversário.")),
        Escolha("coracoes", tr("Corações"), tr("Corações subindo, como nas lives.")),
        Escolha("neve", tr("Neve"), tr("Neve caindo devagar.")),
        Escolha("chuva", tr("Chuva"), tr("Chuva fina caindo, clima triste ou de suspense.")),
        Escolha("velocidade", tr("Linhas de anime"), tr("Riscos de velocidade saindo do centro, como nos animes.")),
        Escolha("moldura", tr("Moldura branca"), tr("Borda branca de foto em volta do vídeo.")),
    )

    fun animado(id: String) = id != "nenhum" && id != "moldura"

    private var graos: Array<Bitmap>? = null
    private fun grao(k: Int): Bitmap {
        val g = graos ?: Array(4) { s ->
            val r = Random(s * 77 + 5)
            val px = IntArray(160 * 160) {
                val v = if (r.nextBoolean()) 255 else 0
                Color.argb((r.nextFloat() * r.nextFloat() * 120).toInt(), v, v, v)
            }
            Bitmap.createBitmap(160, 160, Bitmap.Config.ARGB_8888).also { it.setPixels(px, 0, 160, 0, 0, 160, 160) }
        }.also { graos = it }
        return g[abs(k) % 4]
    }

    private fun chuvisco(c: Canvas, w: Int, h: Int, u: Float, q: Int, forca: Float) {
        val r = Random(q)
        val m = Matrix()
        val z = max(1f, u / 540f) * 1.4f
        m.postScale(z, z)
        m.postTranslate(r.nextInt(160).toFloat(), r.nextInt(160).toFloat())
        val s = BitmapShader(grao(q), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        s.setLocalMatrix(m)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply { shader = s; alpha = (forca.coerceIn(0f, 1f) * 255).toInt() })
    }

    private fun estrela(c: Canvas, x: Float, y: Float, raio: Float, p: Paint) {
        val t = Path()
        for (k in 0 until 8) {
            val a = (k * PI / 4).toFloat()
            val q = if (k % 2 == 0) raio else raio * 0.16f
            if (k == 0) t.moveTo(x + q * cos(a), y + q * sin(a)) else t.lineTo(x + q * cos(a), y + q * sin(a))
        }
        t.close()
        c.drawPath(t, p)
    }

    private fun coracao(c: Canvas, x: Float, y: Float, s: Float, p: Paint) {
        val t = Path()
        t.moveTo(x, y + s * 0.9f)
        t.cubicTo(x - s * 1.5f, y - s * 0.1f, x - s * 0.8f, y - s * 1.1f, x, y - s * 0.35f)
        t.cubicTo(x + s * 0.8f, y - s * 1.1f, x + s * 1.5f, y - s * 0.1f, x, y + s * 0.9f)
        t.close()
        c.drawPath(t, p)
    }

    private fun resto(a: Double): Float = (a - kotlin.math.floor(a)).toFloat()

    /** [t] em segundos, [forca] de 0 a 1, [u] a medida base dos textos, [barra] a faixa do modo cinema. */
    fun desenhar(c: Canvas, id: String, w: Int, h: Int, u: Float, barra: Float, t: Double, forca: Float) {
        val lw = w.toFloat()
        val lh = h.toFloat()
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val f = 0.35f + 0.65f * forca
        when (id) {
            "filme" -> {
                val q = (t * 12).toInt()
                chuvisco(c, w, h, u, q, forca * 0.42f)
                // a luz do projetor respira um pouquinho e, de vez em quando, passa um cisco
                val r = Random(q)
                c.drawRect(0f, 0f, lw, lh, p.apply { color = cor(r.nextFloat() * 0.028f * f, 0, 0, 0) })
                if (Random(q / 5).nextFloat() < 0.22f) { p.color = cor(0.5f * f, 235, 228, 210); c.drawCircle(r.nextFloat() * lw, r.nextFloat() * lh, u * 0.0028f, p) }
            }
            "aspero" -> {
                val q = (t * 8).toInt()
                val r = Random(q)
                chuvisco(c, w, h, u, q, forca * 0.55f)
                // arranhões curtos, em grupos que duram um instante
                val g = Random(q / 4)
                p.strokeWidth = u * 0.0026f
                repeat((5 + 9 * forca).toInt()) {
                    val x = g.nextFloat() * lw; val y = g.nextFloat() * lh; val tam = u * (0.02f + g.nextFloat() * 0.10f); val a = (g.nextFloat() - 0.5f) * 0.9f
                    p.color = cor((0.10f + g.nextFloat() * 0.28f) * f, 225, 225, 230)
                    c.drawLine(x, y, x + tam * sin(a), y + tam * cos(a), p)
                }
                repeat(10) { p.color = cor((0.25f + r.nextFloat() * 0.3f) * f, 230, 230, 230); c.drawCircle(r.nextFloat() * lw, r.nextFloat() * lh, u * (0.0012f + r.nextFloat() * 0.0028f), p) }
                // bordas gastas: manchas escuras irregulares, sempre as mesmas
                val b = Random(77)
                repeat(26) {
                    val lado = b.nextInt(4); val k = b.nextFloat(); val tam = u * (0.03f + b.nextFloat() * 0.09f)
                    val x = when (lado) { 0 -> 0f; 1 -> lw; else -> k * lw }
                    val y = when (lado) { 2 -> 0f; 3 -> lh; else -> k * lh }
                    p.shader = RadialGradient(x, y, tam * 1.6f, intArrayOf(cor(0.55f * f, 6, 6, 8), 0), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                    c.drawCircle(x, y, tam * 1.6f, p)
                }
                p.shader = null
            }
            "balada" -> {
                val cores = listOf(Triple(255, 40, 150), Triple(60, 120, 255), Triple(150, 60, 255), Triple(0, 220, 230))
                for (k in 0..3) {
                    val origem = if (k % 2 == 0) lw * (0.12f + 0.1f * k) else lw * (0.92f - 0.1f * k)
                    val a = sin(t * (0.55 + 0.13 * k) + k * 1.7) * 0.75
                    val comp = lh * 0.95f
                    val larg = 0.10f + 0.03f * k
                    val v = (0.20f + 0.09f * sin(t * 1.9 + k * 2).toFloat()) * f
                    val (cr, cg, cb) = cores[k]
                    val z = Path()
                    z.moveTo(origem, -u * 0.05f)
                    z.lineTo(origem + comp * sin(a - larg).toFloat(), comp * cos(a - larg).toFloat())
                    z.lineTo(origem + comp * sin(a + larg).toFloat(), comp * cos(a + larg).toFloat())
                    z.close()
                    p.shader = LinearGradient(origem, 0f, origem + comp * sin(a).toFloat(), comp * cos(a).toFloat(), intArrayOf(cor(v * 1.9f, cr, cg, cb), cor(v * 0.7f, cr, cg, cb), cor(0f, cr, cg, cb)), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
                    c.drawPath(z, p)
                }
                // o clima da cor nas bordas
                p.shader = LinearGradient(0f, 0f, lw, lh, intArrayOf(cor(0.20f * f, 255, 30, 140), 0, 0, cor(0.22f * f, 40, 90, 255)), floatArrayOf(0f, 0.35f, 0.65f, 1f), Shader.TileMode.CLAMP)
                c.drawRect(0f, 0f, lw, lh, p)
                p.shader = null
            }
            "antigo" -> {
                val q = (t * 12).toInt()
                val r = Random(q)
                chuvisco(c, w, h, u, q, forca * 0.8f)
                c.drawRect(0f, 0f, lw, lh, p.apply { color = cor(r.nextFloat() * 0.10f * f, 0, 0, 0) })
                // risco que dura alguns quadros no mesmo lugar
                val rr = Random(q / 6)
                if (rr.nextFloat() < 0.7f) {
                    val x = rr.nextFloat() * lw + (r.nextFloat() - 0.5f) * u * 0.006f
                    p.color = cor(0.35f * f, 235, 230, 215); p.strokeWidth = u * 0.0022f
                    c.drawLine(x, 0f, x, lh, p)
                }
                repeat(5) {
                    val claro = r.nextBoolean()
                    p.color = if (claro) cor(0.6f * f, 240, 235, 220) else cor(0.6f * f, 20, 18, 15)
                    c.drawCircle(r.nextFloat() * lw, r.nextFloat() * lh, u * (0.0015f + r.nextFloat() * 0.005f), p)
                }
                p.shader = RadialGradient(lw / 2, lh / 2, hypot(lw, lh) / 2, intArrayOf(0, 0, cor(0.75f * f, 10, 6, 2)), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
                c.drawRect(0f, 0f, lw, lh, p)
            }
            "vhs" -> {
                val q = (t * 12).toInt()
                val r = Random(q)
                val passo = max(3f, u * 0.0075f)
                p.color = cor(0.16f * f, 0, 0, 0)
                var y = 0f
                while (y < lh) { c.drawRect(0f, y, lw, y + passo * 0.45f, p); y += passo }
                chuvisco(c, w, h, u, q, forca * 0.5f)
                // faixa de interferência subindo
                val fy = lh * (1f - resto(t / 5.0)) * 1.15f - lh * 0.08f
                repeat(9) {
                    val yy = fy + (r.nextFloat() - 0.5f) * lh * 0.05f
                    val x0 = r.nextFloat() * lw * 0.7f
                    p.color = cor((0.15f + r.nextFloat() * 0.35f) * f, 255, 255, 255)
                    c.drawRect(x0, yy, x0 + r.nextFloat() * lw * 0.5f, yy + u * 0.004f, p)
                }
                // franja colorida nas laterais, como fita gasta
                p.color = cor(0.20f * f, 255, 0, 80); c.drawRect(0f, 0f, u * 0.012f, lh, p)
                p.color = cor(0.20f * f, 0, 220, 255); c.drawRect(lw - u * 0.012f, 0f, lw, lh, p)
                // embaixo a fita "escapa": faixa com listras e ruído que fica pulando
                val base = lh * (0.955f + 0.012f * sin(q * 1.7).toFloat())
                repeat(16) {
                    val yy = base + r.nextFloat() * (lh - base)
                    val x0 = r.nextFloat() * lw
                    p.color = cor((0.25f + r.nextFloat() * 0.5f) * f, 240, 240, 245)
                    c.drawRect(x0, yy, x0 + lw * (0.05f + r.nextFloat() * 0.35f), yy + u * 0.005f, p)
                }
                p.shader = RadialGradient(lw / 2, lh / 2, hypot(lw, lh) / 2, intArrayOf(0, 0, cor(0.5f * f, 0, 0, 0)), floatArrayOf(0f, 0.62f, 1f), Shader.TileMode.CLAMP)
                c.drawRect(0f, 0f, lw, lh, p)
                p.shader = null
                val tam = u * 0.062f
                texto(c, "PLAY", u * 0.075f, barra + u * 0.19f, tam, Paint.Align.LEFT)
                val tri = Path()
                val tx = u * 0.235f; val ty = barra + u * 0.19f
                tri.moveTo(tx, ty - tam * 0.72f); tri.lineTo(tx + tam * 0.62f, ty - tam * 0.36f); tri.lineTo(tx, ty); tri.close()
                p.color = Color.WHITE
                c.drawPath(tri, p)
                texto(c, relogio(t).substring(1), lw - u * 0.075f, barra + u * 0.19f, tam, Paint.Align.RIGHT)
                texto(c, DATA_FITA, u * 0.075f, lh - barra - u * 0.16f, tam, Paint.Align.LEFT)
            }
            "camera" -> {
                val m = u * 0.055f
                val a = u * 0.11f
                val topo = barra + m
                val base = lh - barra - m
                p.style = Paint.Style.STROKE; p.strokeWidth = u * 0.006f; p.color = cor(0.9f * f, 255, 255, 255)
                for ((x, y, dx, dy) in listOf(listOf(m, topo, 1f, 1f), listOf(lw - m, topo, -1f, 1f), listOf(m, base, 1f, -1f), listOf(lw - m, base, -1f, -1f))) {
                    c.drawLine(x, y, x + a * dx, y, p); c.drawLine(x, y, x, y + a * dy, p)
                }
                p.strokeWidth = u * 0.003f; p.color = cor(0.7f * f, 255, 255, 255)
                c.drawLine(lw / 2 - u * 0.03f, lh / 2, lw / 2 + u * 0.03f, lh / 2, p); c.drawLine(lw / 2, lh / 2 - u * 0.03f, lw / 2, lh / 2 + u * 0.03f, p)
                p.style = Paint.Style.FILL
                if (resto(t) < 0.6f) { p.color = cor(1f, 255, 45, 45); c.drawCircle(m + u * 0.05f, topo + u * 0.062f, u * 0.017f, p) }
                texto(c, "REC", m + u * 0.08f, topo + u * 0.08f, u * 0.045f, Paint.Align.LEFT)
                texto(c, relogio(t), lw - m - u * 0.035f, topo + u * 0.08f, u * 0.045f, Paint.Align.RIGHT)
            }
            "luz" -> {
                for (k in 0..2) {
                    val a = t * (0.22 + 0.07 * k) + k * 2.1
                    val x = if (k == 1) lw * (0.95f + 0.1f * sin(a).toFloat()) else lw * (0.02f + 0.12f * sin(a).toFloat())
                    val y = lh * (0.5f + 0.5f * cos(a * 0.8 + k).toFloat())
                    val r = u * (0.55f + 0.12f * sin(a * 1.7).toFloat())
                    val v = (0.34f + 0.16f * sin(a * 2.3).toFloat()) * f
                    val cc = when (k) { 0 -> cor(v, 255, 130, 40); 1 -> cor(v, 255, 70, 90); else -> cor(v * 0.8f, 255, 200, 90) }
                    p.shader = RadialGradient(x, y, r, intArrayOf(cc, cc and 0x00FFFFFF), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                    c.drawRect(x - r, y - r, x + r, y + r, p)
                }
            }
            "bokeh" -> {
                val r = Random(9)
                val cores = listOf(Triple(255, 190, 90), Triple(255, 120, 160), Triple(140, 190, 255), Triple(255, 235, 200))
                repeat(16) { k ->
                    val s = u * (0.03f + r.nextFloat() * 0.07f)
                    val x0 = r.nextFloat(); val y0 = r.nextFloat(); val v = 0.012 + r.nextFloat() * 0.02; val fase = r.nextFloat() * 6.28
                    val x = lw * x0 + u * 0.05f * sin(t * 0.5 + fase).toFloat()
                    val y = lh * (1.1f - 1.2f * resto(y0 + t * v))
                    val (cr, cg, cb) = cores[k % 4]
                    p.color = cor((0.12f + 0.13f * (0.5f + 0.5f * sin(t * 1.3 + fase).toFloat())) * f, cr, cg, cb)
                    c.drawCircle(x, y, s, p)
                    p.style = Paint.Style.STROKE; p.strokeWidth = s * 0.06f
                    p.color = cor(0.30f * f, cr, cg, cb); c.drawCircle(x, y, s, p)
                    p.style = Paint.Style.FILL
                }
            }
            "brilhos" -> repeat(14) { k ->
                val ciclo = 1.1 + (k % 5) * 0.23
                val n = kotlin.math.floor(t / ciclo + k * 0.37).toInt()
                val e = resto(t / ciclo + k * 0.37)
                val r = Random(n * 31 + k)
                val x = r.nextFloat() * lw
                val y = r.nextFloat() * lh
                val v = sin(e * PI).toFloat()
                val s = u * (0.018f + r.nextFloat() * 0.035f) * v
                p.color = cor(0.35f * v * f, 255, 255, 255); c.drawCircle(x, y, s * 0.55f, p)
                p.color = cor(v * f, 255, 252, 235); estrela(c, x, y, s, p)
            }
            "ouro" -> {
                val r = Random(4)
                repeat(46) {
                    val x0 = r.nextFloat(); val y0 = r.nextFloat(); val v = 0.03 + r.nextFloat() * 0.06; val fase = r.nextFloat() * 6.28; val s = u * (0.002f + r.nextFloat() * 0.0055f)
                    val y = lh * (1.03f - 1.06f * resto(y0 + t * v))
                    val x = lw * x0 + u * 0.04f * sin(t * 0.9 + fase).toFloat()
                    val b = 0.45f + 0.55f * abs(sin(t * 2.4 + fase).toFloat())
                    p.color = cor(0.22f * b * f, 255, 190, 60); c.drawCircle(x, y, s * 2.4f, p)
                    p.color = cor(b * f, 255, 218, 120); c.drawCircle(x, y, s, p)
                }
            }
            "confete" -> {
                val r = Random(6)
                val cores = intArrayOf(0xFFFFD400.toInt(), 0xFFFF4FA3.toInt(), 0xFF2F80ED.toInt(), 0xFF21C46B.toInt(), 0xFFFF6A2B.toInt(), 0xFFFFFFFF.toInt())
                repeat((22 + 30 * forca).toInt()) { k ->
                    val x0 = r.nextFloat(); val y0 = r.nextFloat(); val v = 0.13 + r.nextFloat() * 0.13; val fase = r.nextFloat() * 6.28; val s = u * (0.012f + r.nextFloat() * 0.012f)
                    val y = lh * (-0.04f + 1.08f * resto(y0 + t * v))
                    val x = lw * x0 + u * 0.05f * sin(t * 1.6 + fase).toFloat()
                    c.save()
                    c.rotate((t * 140 + fase * 57).toFloat() % 360f, x, y)
                    p.color = cores[k % 6]
                    val ab = abs(cos(t * 3.2 + fase).toFloat()).coerceAtLeast(0.15f)
                    c.drawRect(x - s, y - s * 0.55f * ab, x + s, y + s * 0.55f * ab, p)
                    c.restore()
                }
            }
            "coracoes" -> {
                val r = Random(12)
                repeat(13) { k ->
                    val x0 = r.nextFloat(); val y0 = r.nextFloat(); val v = 0.10 + r.nextFloat() * 0.08; val fase = r.nextFloat() * 6.28; val s = u * (0.018f + r.nextFloat() * 0.03f)
                    val e = resto(y0 + t * v)
                    val y = lh * (1.05f - 1.1f * e)
                    val x = lw * x0 + u * 0.05f * sin(t * 1.4 + fase).toFloat()
                    val a = (if (e > 0.7f) (1f - e) / 0.3f else 1f) * 0.92f * f
                    p.color = if (k % 3 == 0) cor(a, 255, 95, 150) else cor(a, 255, 45, 85)
                    coracao(c, x, y, s, p)
                }
            }
            "neve" -> {
                val r = Random(3)
                repeat((40 + 40 * forca).toInt()) {
                    val x0 = r.nextFloat(); val y0 = r.nextFloat(); val v = 0.05 + r.nextFloat() * 0.07; val fase = r.nextFloat() * 6.28; val s = u * (0.003f + r.nextFloat() * 0.008f)
                    p.color = cor(0.55f + 0.4f * r.nextFloat(), 255, 255, 255)
                    c.drawCircle(lw * x0 + u * 0.05f * sin(t * 0.8 + fase).toFloat(), lh * (-0.03f + 1.06f * resto(y0 + t * v)), s, p)
                }
            }
            "chuva" -> {
                val r = Random(8)
                c.drawRect(0f, 0f, lw, lh, p.apply { color = cor(0.12f * f, 15, 25, 45) })
                p.strokeWidth = u * 0.0028f
                repeat((50 + 60 * forca).toInt()) {
                    val x0 = r.nextFloat(); val y0 = r.nextFloat(); val v = 1.1 + r.nextFloat() * 0.6; val s = u * (0.05f + r.nextFloat() * 0.06f)
                    val y = lh * (-0.08f + 1.16f * resto(y0 + t * v))
                    val x = lw * 1.1f * x0
                    p.color = cor((0.22f + 0.25f * r.nextFloat()) * f, 215, 228, 245)
                    c.drawLine(x, y, x - s * 0.14f, y + s, p)
                }
            }
            "velocidade" -> {
                val r = Random((t * 10).toInt())
                val cx = lw / 2; val cy = lh * 0.46f; val fora = hypot(lw, lh) * 0.62f
                repeat((26 + 26 * forca).toInt()) {
                    val a = r.nextFloat() * 2 * PI
                    val dentro = fora * (0.52f + r.nextFloat() * 0.28f)
                    val g = 0.006 + r.nextFloat() * 0.014
                    val z = Path()
                    z.moveTo(cx + dentro * cos(a).toFloat(), cy + dentro * sin(a).toFloat())
                    z.lineTo(cx + fora * cos(a - g).toFloat(), cy + fora * sin(a - g).toFloat())
                    z.lineTo(cx + fora * cos(a + g).toFloat(), cy + fora * sin(a + g).toFloat())
                    z.close()
                    p.color = cor(0.85f * f, 255, 255, 255)
                    c.drawPath(z, p)
                }
            }
            "moldura" -> {
                val e = u * (0.02f + 0.045f * forca)
                p.style = Paint.Style.STROKE; p.strokeWidth = e * 2; p.color = Color.WHITE
                c.drawRect(0f, 0f, lw, lh, p)
                p.strokeWidth = u * 0.002f; p.color = cor(0.25f, 0, 0, 0)
                c.drawRect(e, e, lw - e, lh - e, p)
            }
        }
    }

    /** A data de hoje do jeito que a filmadora escrevia. */
    private val DATA_FITA: String by lazy {
        val c = java.util.Calendar.getInstance()
        val meses = tr("JAN FEV MAR ABR MAI JUN JUL AGO SET OUT NOV DEZ").split(" ")
        "%02d %s %d".format(c.get(java.util.Calendar.DAY_OF_MONTH), meses.getOrElse(c.get(java.util.Calendar.MONTH)) { "" }, c.get(java.util.Calendar.YEAR))
    }

    private fun relogio(t: Double) = "%02d:%02d:%02d".format((t / 3600).toInt(), (t / 60).toInt() % 60, t.toInt() % 60)

    private fun texto(c: Canvas, s: String, x: Float, y: Float, tam: Float, lado: Paint.Align) {
        c.drawText(s, x, y, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textSize = tam; textAlign = lado
            typeface = FontesLegenda.tipo("vt323") ?: Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            if (FontesLegenda.tipo("vt323") != null) textSize = tam * 1.25f
            setShadowLayer(tam * 0.12f, 0f, tam * 0.04f, cor(0.7f, 0, 0, 0))
        })
    }

    /** Bordas escurecidas (0 a 100). */
    fun vinheta(c: Canvas, w: Int, h: Int, forca: Float) {
        if (forca <= 0f) return
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(
            w / 2f, h / 2f, hypot(w.toFloat(), h.toFloat()) / 2f,
            intArrayOf(0, 0, cor(0.25f * forca / 100f, 0, 0, 0), cor(0.9f * forca / 100f, 0, 0, 0)), floatArrayOf(0f, 0.42f, 0.7f, 1f), Shader.TileMode.CLAMP,
        )
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
    }

    /** Barra que enche conforme o vídeo passa: segura a pessoa até o fim. */
    fun progresso(c: Canvas, w: Int, h: Int, u: Float, onde: String, cor1: Int, parte: Float) {
        val e = u * 0.014f
        val y = if (onde == "cima") 0f else h - e
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = cor(0.35f, 255, 255, 255)
        c.drawRect(0f, y, w.toFloat(), y + e, p)
        p.color = cor1
        c.drawRect(0f, y, w * parte.coerceIn(0f, 1f), y + e, p)
    }
}

/** Uma transição marcada: quando, quanto dura e qual. [cena] é a cena que entra (-1 = corte dentro do mesmo vídeo). */
class Troca(
    val t: Double, val dura: Double, val tipo: String, val k: Int, val cena: Int = -1,
    /** Quanto tempo antes do corte a câmera já começa a andar. */
    val antes: Double = 0.0,
) {
    /** Em que parte está: de -1 (começou) a 0 (o corte) e a 1 (acabou). */
    fun parte(agora: Double): Float = (if (agora < t && antes > 0) (agora - t) / antes else (agora - t) / dura).coerceIn(if (antes > 0) -1.0 else 0.0, 1.0).toFloat()
}

/** O que acontece na emenda de cada corte. */
object Transicoes {
    val TODAS = listOf(
        Escolha("nenhuma", tr("Corte seco"), tr("Um pedaço cola direto no outro.")),
        Escolha("soco", tr("Soco de zoom"), tr("A imagem chega de perto e assenta. Esconde o pulo do corte.")),
        Escolha("empurrar", tr("Empurrão"), tr("A cena nova entra empurrando de lado.")),
        Escolha("subir", tr("Subida"), tr("A cena nova sobe de baixo, bem rápido.")),
        Escolha("giro", tr("Giro"), tr("A imagem entra girando um pouco e para no lugar.")),
        Escolha("flash", tr("Flash"), tr("Um clarão branco rápido, como foto.")),
        Escolha("escuro", tr("Piscar escuro"), tr("Escurece e volta, como um piscar de olhos.")),
        Escolha("luz", tr("Rajada de luz"), tr("Uma luz quente atravessa a tela na troca.")),
        Escolha("falha", tr("Falha digital"), tr("A imagem treme com faixas coloridas, como defeito de TV.")),
        Escolha("misturar", tr("Misturar"), tr("Troca o tipo a cada corte, para não repetir.")),
    )
    const val DURA = 0.34
    private val RODIZIO = listOf("soco", "luz", "empurrar", "flash", "giro", "falha")

    /** As emendas que recebem transição: pelo menos 1,2 s entre uma e outra, para não piscar demais. */
    fun emendas(plano: Plano, minimo: Double = 1.2): DoubleArray {
        val r = ArrayList<Double>()
        for (i in plano.trechos.indices) {
            val t = plano.comeco(i)
            if (i > 0 && t - (r.lastOrNull() ?: -99.0) >= minimo) r += t
        }
        return r.toDoubleArray()
    }

    /** Tudo o que precisa de transição no vídeo: as trocas de cena e os cortes, em ordem. */
    fun doProjeto(pr: Projeto, plano: Plano): List<Troca> {
        val l = ArrayList<Troca>()
        var k = 0
        for (c in plano.cenas) {
            if (c.indice == 0) continue
            val id = TransicoesCena.resolver(pr, c.midia, k)
            k++
            if (id == "nenhuma") continue
            // cena curtinha pede transição mais curta, senão uma atropela a outra
            val antes = plano.cenas[c.indice - 1]
            val d = maxOf(0.12, minOf(TransicoesCena.duracao(pr, id), (c.fim - c.inicio) * 0.55, (antes.fim - antes.inicio) * 0.55))
            l += Troca(c.inicio, d, id, k - 1, c.indice, minOf(d * TransicoesCena.antes(id), (antes.fim - antes.inicio) * 0.4))
        }
        if (pr.transicaoCorte != "nenhuma") emendas(plano, if (pr.frequenciaTransicao == "algumas") 6.0 else 1.2).forEachIndexed { i, t ->
            if (plano.cenas.none { kotlin.math.abs(it.inicio - t) < 1.2 }) l += Troca(t, DURA, tipo(pr.transicaoCorte, i), i)
        }
        return l.sortedBy { it.t }
    }

    fun tipo(id: String, k: Int) = if (id == "misturar") RODIZIO[k % RODIZIO.size] else id

    /** A troca que está acontecendo em [t], ou null. */
    fun atual(trocas: List<Troca>, t: Double): Troca? = trocas.lastOrNull { t >= it.t - it.antes - 0.001 }?.takeIf { t < it.t + it.dura }

    fun mover(x: Troca, t: Double): FloatArray? =
        if (x.cena >= 0) TransicoesCena.mover(x.tipo, x.k, x.parte(t)) else mover(x.tipo, x.k, t - x.t)

    /** Movimento da imagem: zoom, x, y (metade da tela = 1) e giro em graus. */
    fun mover(id: String, k: Int, dt: Double): FloatArray? {
        val e = (1.0 - dt / DURA).coerceIn(0.0, 1.0).let { it * it * it }.toFloat()
        val lado = if (k % 2 == 0) 1f else -1f
        return when (id) {
            "soco" -> floatArrayOf(1f + 0.30f * e, 0f, 0f, 0f)
            "empurrar" -> floatArrayOf(1f + 0.42f * e, lado * 0.42f * e, 0f, 0f)
            "subir" -> floatArrayOf(1f + 0.36f * e, 0f, -0.36f * e, 0f)
            "giro" -> floatArrayOf(1f + 0.45f * e, 0f, 0f, lado * 13f * e)
            "falha" -> {
                val r = Random((dt * 30).toInt() + k * 40)
                if (dt < 0.22) floatArrayOf(1.08f, (r.nextFloat() - 0.5f) * 0.14f, (r.nextFloat() - 0.5f) * 0.05f, 0f) else null
            }
            else -> null
        }
    }

    fun temImagem(id: String) = id in setOf("flash", "escuro", "luz", "falha", "misturar")

    fun desenhar(c: Canvas, id: String, k: Int, w: Int, h: Int, dt: Double) {
        val lw = w.toFloat(); val lh = h.toFloat()
        val e = (1.0 - dt / DURA).coerceIn(0.0, 1.0).toFloat()
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        when (id) {
            "flash" -> { p.color = cor(0.85f * e * e, 255, 255, 255); c.drawRect(0f, 0f, lw, lh, p) }
            "escuro" -> { p.color = cor(e, 0, 0, 0); c.drawRect(0f, 0f, lw, lh, p) }
            "luz" -> {
                val x = lw * (-0.3f + 1.6f * (1 - e)) * 1f
                val v = sin((1 - e) * PI).toFloat().coerceAtLeast(0.15f)
                p.shader = LinearGradient(
                    x - lw * 0.55f, 0f, x + lw * 0.55f, lh * 0.18f,
                    intArrayOf(0x00FF7A28, cor(0.65f * v, 255, 120, 40), cor(0.92f * v, 255, 235, 190), cor(0.65f * v, 255, 90, 70), 0x00FF5A46),
                    floatArrayOf(0f, 0.3f, 0.5f, 0.7f, 1f), Shader.TileMode.CLAMP,
                )
                c.drawRect(0f, 0f, lw, lh, p)
            }
            "falha" -> if (dt < 0.22) {
                val r = Random((dt * 30).toInt() + k * 40 + 7)
                repeat(9) {
                    val y = r.nextFloat() * lh
                    val a = lh * (0.004f + r.nextFloat() * 0.03f)
                    val x = (r.nextFloat() - 0.3f) * lw
                    p.color = when (it % 3) { 0 -> cor(0.45f, 0, 240, 255); 1 -> cor(0.45f, 255, 0, 110); else -> cor(0.30f, 255, 255, 255) }
                    c.drawRect(RectF(x, y, x + lw * (0.2f + r.nextFloat() * 0.6f), y + a), p)
                }
            }
        }
    }
}
