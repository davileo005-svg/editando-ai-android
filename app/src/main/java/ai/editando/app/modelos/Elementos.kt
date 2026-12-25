package ai.editando.app.modelos

import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Peças que aparecem nos vídeos virais e não são só uma frase: notificação, mensagens, música tocando,
 * tela de bloqueio, busca, nota fiscal, lista, resposta a comentário.
 * Todas são desenhadas aqui (nada de imagem pronta nem marca de aplicativo) e o texto é todo editável:
 * as partes vêm separadas por "|" (a tela de edição mostra um campo para cada parte).
 * O desenho é feito com o centro da peça em (0, 0).
 */
class Elementos(private val fonte: (String?) -> Typeface) {
    companion object {
        val NOMES = setOf("notificacao", "msg_ele", "msg_eu", "player", "bloqueio", "busca", "recibo", "lista", "comentario", "papelzinho")

        /** Nome de cada parte, para os campos da tela de edição. */
        fun rotulos(estilo: String, n: Int): List<String> {
            val fixos = when (estilo) {
                "notificacao" -> listOf("Nome", "Mensagem", "Quando")
                "player" -> listOf("Música", "Artista")
                "bloqueio" -> listOf("Hora", "Dia")
                "comentario" -> listOf("Quem comentou", "Comentário")
                "recibo" -> listOf("Título")
                "lista" -> listOf("Título")
                else -> listOf("Texto")
            }
            return (0 until n).map { i -> fixos.getOrNull(i) ?: "Linha" }
        }
    }

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)

    private fun tinta(id: String, tam: Float, cor: Int) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = fonte(id); textSize = tam; color = cor }

    private fun lay(t: String, tp: TextPaint, larg: Float, al: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL, linhas: Int = 12): StaticLayout =
        StaticLayout.Builder.obtain(t, 0, t.length, tp, larg.toInt().coerceAtLeast(10)).setAlignment(al).setIncludePad(false).setLineSpacing(0f, 1.06f)
            .setMaxLines(linhas).setEllipsize(android.text.TextUtils.TruncateAt.END).build()

    private fun larguraReal(l: StaticLayout): Float { var m = 0f; for (i in 0 until l.lineCount) m = max(m, l.getLineWidth(i)); return m }

    private fun Canvas.texto(l: StaticLayout, x: Float, y: Float) { save(); translate(x, y); l.draw(this); restore() }

    private fun cartao(c: Canvas, r: RectF, raio: Float, cor: Int, sombra: Float) {
        p.shader = null; p.style = Paint.Style.FILL
        if (sombra > 0) {
            p.color = 0x40000000
            p.maskFilter = BlurMaskFilter(sombra, BlurMaskFilter.Blur.NORMAL)
            c.drawRoundRect(RectF(r.left, r.top + sombra * 0.4f, r.right, r.bottom + sombra * 0.4f), raio, raio, p)
            p.maskFilter = null
        }
        p.color = cor
        c.drawRoundRect(r, raio, raio, p)
    }

    private fun partes(t: String) = t.split("|").map { it.trim() }

    fun altura(estilo: String, texto: String, w: Float): Float {
        val q = partes(texto)
        return when (estilo) {
            "notificacao" -> max(w * 0.20f, w * 0.115f + lay(q.getOrElse(1) { "" }, tinta("classica", w * 0.046f, 0), w * 0.74f, linhas = 4).height + w * 0.04f)
            "msg_ele", "msg_eu" -> lay(texto, tinta("classica", w * 0.056f, 0), w * 0.68f).height + w * 0.062f
            "player" -> w * 0.40f
            "bloqueio" -> w * 0.42f
            "busca" -> w * 0.15f
            "recibo" -> w * (0.40f + 0.085f * (q.size - 1).coerceAtLeast(1))
            "lista" -> w * (0.22f + 0.105f * (q.size - 1).coerceAtLeast(1))
            "comentario" -> w * 0.115f + lay(q.getOrElse(1) { "" }, tinta("classica", w * 0.062f, 0), w * 0.72f, linhas = 5).height + w * 0.05f
            "papelzinho" -> lay(texto, tinta("caveat", w * 0.115f, 0), w * 0.84f, Layout.Alignment.ALIGN_CENTER).height + w * 0.16f
            else -> w * 0.2f
        }
    }

    fun desenhar(c: Canvas, estilo: String, texto: String, w: Float, h: Float, tl: Double, d: Double, tx: TextoModelo) {
        val q = partes(texto)
        val r = RectF(-w / 2, -h / 2, w / 2, h / 2)
        when (estilo) {
            "notificacao" -> {
                val escuro = tx.fundo != null && Color.red(tx.fundo) + Color.green(tx.fundo) + Color.blue(tx.fundo) < 300
                cartao(c, r, w * 0.055f, tx.fundo ?: 0xF2F4F4F6.toInt(), w * 0.03f)
                val corT = if (escuro) Color.WHITE else 0xFF111111.toInt()
                avatar(c, r.left + w * 0.105f, 0f, w * 0.062f, q[0])
                val x = r.left + w * 0.20f
                c.texto(lay(q[0], tinta("inter", w * 0.044f, corT), w * 0.52f, linhas = 1), x, r.top + w * 0.040f)
                val quando = q.getOrElse(2) { "agora" }
                val tq = tinta("classica", w * 0.034f, if (escuro) 0xFFAAAAAA.toInt() else 0xFF7A7A7A.toInt())
                c.drawText(quando, r.right - w * 0.045f - tq.measureText(quando), r.top + w * 0.077f, tq)
                c.texto(lay(q.getOrElse(1) { "" }, tinta("classica", w * 0.046f, corT), w * 0.74f, linhas = 4), x, r.top + w * 0.098f)
            }
            "msg_ele", "msg_eu" -> {
                val eu = estilo == "msg_eu"
                val fundo = tx.fundo ?: if (eu) 0xFF2F7CF6.toInt() else 0xFFE9E9EB.toInt()
                val corT = tx.cor ?: if (eu) Color.WHITE else 0xFF111111.toInt()
                val l = lay(texto, tinta("classica", w * 0.056f, corT), w * 0.68f)
                val lw = larguraReal(l); val pad = w * 0.042f
                val bx = if (eu) RectF(r.right - lw - pad * 2, r.top, r.right, r.bottom) else RectF(r.left, r.top, r.left + lw + pad * 2, r.bottom)
                val raio = min(w * 0.055f, h / 2)
                cartao(c, bx, raio, fundo, 0f)
                // rabinho do balão
                val yb = bx.bottom
                val rabo = Path().apply {
                    if (eu) { moveTo(bx.right - raio * 1.1f, yb); quadTo(bx.right - raio * 0.1f, yb, bx.right + raio * 0.28f, yb + raio * 0.02f); quadTo(bx.right - raio * 0.05f, yb - raio * 0.3f, bx.right, yb - raio * 0.9f) }
                    else { moveTo(bx.left + raio * 1.1f, yb); quadTo(bx.left + raio * 0.1f, yb, bx.left - raio * 0.28f, yb + raio * 0.02f); quadTo(bx.left + raio * 0.05f, yb - raio * 0.3f, bx.left, yb - raio * 0.9f) }
                    close()
                }
                p.color = fundo; c.drawPath(rabo, p)
                c.texto(l, bx.left + pad, bx.top + (h - l.height) / 2)
            }
            "player" -> {
                cartao(c, r, w * 0.06f, tx.fundo ?: 0xD91C1C1E.toInt(), w * 0.03f)
                val m = w * 0.06f
                c.texto(lay(q[0], tinta("inter", w * 0.056f, Color.WHITE), w * 0.78f, linhas = 1), r.left + m, r.top + m * 0.9f)
                c.texto(lay(q.getOrElse(1) { "" }, tinta("classica", w * 0.044f, 0xFFB5B5BA.toInt()), w * 0.78f, linhas = 1), r.left + m, r.top + m * 0.9f + w * 0.075f)
                // ondinha tocando
                for (k in 0 until 4) {
                    val a = (0.35 + 0.65 * kotlin.math.abs(sin(tl * (5.1 + k * 1.3) + k))).toFloat() * w * 0.05f
                    p.color = Color.WHITE
                    val x = r.right - m - w * 0.018f * (4 - k)
                    c.drawRoundRect(RectF(x, r.top + m * 1.7f - a / 2, x + w * 0.009f, r.top + m * 1.7f + a / 2), w * 0.005f, w * 0.005f, p)
                }
                val y = r.top + h * 0.56f
                val frac = (0.18 + 0.5 * (tl / max(d, 0.1))).coerceIn(0.0, 1.0).toFloat()
                p.color = 0x55FFFFFF; c.drawRoundRect(RectF(r.left + m, y, r.right - m, y + w * 0.012f), w, w, p)
                p.color = Color.WHITE; c.drawRoundRect(RectF(r.left + m, y, r.left + m + (w - 2 * m) * frac, y + w * 0.012f), w, w, p)
                val yb = r.top + h * 0.80f; val t = w * 0.036f
                c.drawRoundRect(RectF(-t * 0.62f, yb - t, -t * 0.18f, yb + t), 4f, 4f, p); c.drawRoundRect(RectF(t * 0.18f, yb - t, t * 0.62f, yb + t), 4f, 4f, p)
                for (s in intArrayOf(-1, 1)) {
                    val cx = s * w * 0.2f
                    for (k in 0..1) c.drawPath(Path().apply { val x0 = cx + s * (k - 1) * t; moveTo(x0, yb - t * 0.75f); lineTo(x0 + s * t, yb); lineTo(x0, yb + t * 0.75f); close() }, p)
                }
            }
            "bloqueio" -> {
                val sombra = 0x66000000
                val dia = tinta("classica", w * 0.062f, Color.WHITE).apply { setShadowLayer(w * 0.012f, 0f, w * 0.003f, sombra) }
                c.texto(lay(q.getOrElse(1) { "" }, dia, w, Layout.Alignment.ALIGN_CENTER, 1), r.left, r.top)
                val hora = tinta("inter", w * 0.27f, Color.WHITE).apply { setShadowLayer(w * 0.012f, 0f, w * 0.003f, sombra); letterSpacing = -0.03f }
                c.texto(lay(q[0], hora, w, Layout.Alignment.ALIGN_CENTER, 1), r.left, r.top + w * 0.085f)
            }
            "busca" -> {
                cartao(c, r, h / 2, Color.WHITE, w * 0.025f)
                p.style = Paint.Style.STROKE; p.strokeWidth = w * 0.011f; p.color = 0xFF6B6B6B.toInt()
                val x = r.left + w * 0.085f; val ra = w * 0.026f
                c.drawCircle(x, -ra * 0.2f, ra, p); c.drawLine(x + ra * 0.75f, ra * 0.55f, x + ra * 1.6f, ra * 1.4f, p)
                p.style = Paint.Style.FILL
                val tp = tinta("classica", w * 0.052f, 0xFF1A1A1A.toInt())
                val n = (tl * 14).toInt().coerceIn(0, texto.length)
                var s = texto.substring(0, n)
                while (tp.measureText(s) > w * 0.74f && s.length > 1) s = s.substring(1)
                c.drawText(s, r.left + w * 0.15f, w * 0.018f, tp)
                if ((tl * 2).toInt() % 2 == 0) { p.color = 0xFF2F7CF6.toInt(); val cx = r.left + w * 0.155f + tp.measureText(s); c.drawRect(cx, -h * 0.22f, cx + w * 0.006f, h * 0.22f, p) }
            }
            "recibo" -> {
                // papel de nota com a borda de baixo picotada
                val dente = w * 0.035f
                val papel = Path().apply {
                    moveTo(r.left, r.top); lineTo(r.right, r.top); lineTo(r.right, r.bottom - dente)
                    var x = r.right; var k = 0
                    while (x > r.left + 1) { x = max(r.left, x - dente); lineTo(x, if (k++ % 2 == 0) r.bottom else r.bottom - dente) }
                    close()
                }
                p.color = 0x40000000; p.maskFilter = BlurMaskFilter(w * 0.03f, BlurMaskFilter.Blur.NORMAL); c.save(); c.translate(0f, w * 0.015f); c.drawPath(papel, p); c.restore(); p.maskFilter = null
                p.color = 0xFFFDFCF8.toInt(); c.drawPath(papel, p)
                val preto = 0xFF1B1B1B.toInt(); val m = w * 0.07f
                c.texto(lay(q[0], tinta("courier", w * 0.072f, preto), w - m * 2, Layout.Alignment.ALIGN_CENTER, 2), r.left + m, r.top + w * 0.065f)
                val tp = tinta("courier", w * 0.046f, preto)
                fun tracejado(y: Float) { p.color = preto; var x = r.left + m; while (x < r.right - m) { c.drawRect(x, y, min(x + w * 0.018f, r.right - m), y + w * 0.004f, p); x += w * 0.03f } }
                var y = r.top + w * 0.215f
                tracejado(y); y += w * 0.075f
                val itens = q.drop(1)
                itens.forEachIndexed { k, it ->
                    val ultimo = k == itens.size - 1
                    if (ultimo) { tracejado(y - w * 0.035f); y += w * 0.045f }
                    if (tl >= 0.35 + k * 0.32) {
                        tp.textSize = if (ultimo) w * 0.060f else w * 0.046f
                        val (a, b) = it.split("=", limit = 2).let { z -> z[0].trim() to z.getOrElse(1) { "" }.trim() }
                        val lb = tp.measureText(b)
                        var na = a
                        while (tp.measureText(na) > w - m * 2 - lb - w * 0.03f && na.length > 1) na = na.dropLast(1)
                        c.drawText(na, r.left + m, y, tp); c.drawText(b, r.right - m - lb, y, tp)
                    }
                    y += w * 0.085f
                }
            }
            "lista" -> {
                cartao(c, r, w * 0.05f, tx.fundo ?: 0xFFFFFDF5.toInt(), w * 0.03f)
                val m = w * 0.065f; val preto = 0xFF1C1C1E.toInt()
                c.texto(lay(q[0], tinta("inter", w * 0.070f, preto), w - m * 2, linhas = 1), r.left + m, r.top + m * 0.9f)
                var y = r.top + w * 0.225f
                q.drop(1).forEachIndexed { k, it ->
                    val quando = 0.4 + k * 0.45
                    if (tl >= quando) {
                        val feito = tl >= quando + 0.25
                        val x = r.left + m + w * 0.026f
                        p.style = Paint.Style.STROKE; p.strokeWidth = w * 0.007f; p.color = 0xFFB9B9BE.toInt(); c.drawCircle(x, y, w * 0.026f, p); p.style = Paint.Style.FILL
                        if (feito) {
                            p.color = 0xFFF5B800.toInt(); c.drawCircle(x, y, w * 0.029f, p)
                            p.style = Paint.Style.STROKE; p.strokeWidth = w * 0.009f; p.strokeCap = Paint.Cap.ROUND; p.color = Color.WHITE
                            c.drawPath(Path().apply { moveTo(x - w * 0.012f, y); lineTo(x - w * 0.003f, y + w * 0.010f); lineTo(x + w * 0.014f, y - w * 0.010f) }, p)
                            p.style = Paint.Style.FILL
                        }
                        c.texto(lay(it, tinta("classica", w * 0.052f, preto), w - m * 2 - w * 0.08f, linhas = 1), x + w * 0.055f, y - w * 0.031f)
                    }
                    y += w * 0.105f
                }
            }
            "comentario" -> {
                cartao(c, r, w * 0.045f, Color.WHITE, w * 0.03f)
                avatar(c, r.left + w * 0.115f, r.top + h / 2, w * 0.066f, q[0])
                val x = r.left + w * 0.22f
                c.texto(lay(q[0], tinta("classica", w * 0.040f, 0xFF8A8A8F.toInt()), w * 0.72f, linhas = 1), x, r.top + w * 0.045f)
                c.texto(lay(q.getOrElse(1) { "" }, tinta("classica", w * 0.062f, 0xFF161616.toInt()), w * 0.72f, linhas = 5), x, r.top + w * 0.100f)
            }
            "papelzinho" -> {
                c.save(); c.rotate(-2f)
                cartao(c, r, w * 0.008f, tx.fundo ?: 0xFFFFF2A8.toInt(), w * 0.03f)
                val l = lay(texto, tinta("caveat", w * 0.115f, tx.cor ?: 0xFF2B2B2B.toInt()), w * 0.84f, Layout.Alignment.ALIGN_CENTER)
                c.texto(l, -w * 0.42f, -l.height / 2f)
                p.color = 0x88E9E2D0.toInt(); c.drawRect(-w * 0.13f, r.top - w * 0.035f, w * 0.13f, r.top + w * 0.035f, p)   // fita
                c.restore()
            }
        }
    }

    private fun avatar(c: Canvas, x: Float, y: Float, raio: Float, nome: String) {
        val cores = intArrayOf(0xFF5B8DEF.toInt(), 0xFFEF6F6C.toInt(), 0xFF43B581.toInt(), 0xFFF2A65A.toInt(), 0xFF9B72CF.toInt())
        p.shader = null; p.style = Paint.Style.FILL
        p.color = cores[(nome.hashCode() and 0x7fffffff) % cores.size]
        c.drawCircle(x, y, raio, p)
        val i = nome.substringAfter('@').firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "?"
        val tp = tinta("inter", raio * 1.05f, Color.WHITE)
        c.drawText(i, x - tp.measureText(i) / 2, y + raio * 0.38f, tp)
    }
}
