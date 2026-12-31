package ai.editando.app.ui

import ai.editando.app.tr
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.text.TextPaint
import java.io.File
import java.io.FileOutputStream

/** O @ ou a logo da pessoa no vídeo: 9 lugares, ou passeando pelos cantos. */
object MarcaDagua {
    /** Os 9 lugares, de cima para baixo e da esquerda para a direita. */
    val LUGARES = listOf(
        "ce" to tr("Em cima, à esquerda"), "cc" to tr("Em cima, no meio"), "cd" to tr("Em cima, à direita"),
        "me" to tr("No meio, à esquerda"), "mc" to tr("Bem no meio"), "md" to tr("No meio, à direita"),
        "be" to tr("Embaixo, à esquerda"), "bc" to tr("Embaixo, no meio"), "bd" to tr("Embaixo, à direita"),
    )
    val VISUAIS = listOf(
        Escolha("simples", tr("Simples"), tr("Só o texto, com uma sombra leve.")),
        Escolha("contorno", tr("Com borda"), tr("Texto com borda escura: dá para ler em cima de qualquer fundo.")),
        Escolha("vidro", tr("Vidro"), tr("Uma pílula escura e transparente atrás do texto.")),
        Escolha("etiqueta", tr("Etiqueta"), tr("Uma etiqueta colorida com o seu @.")),
        Escolha("selo", tr("Perfil"), tr("Bolinha com a primeira letra e o @ do lado, como nas redes.")),
    )
    private val CORES = VisuaisLegenda.CORES.filter { it.second != 0 }.sortedBy { if (it.first == "branco") 0 else 1 } + ("preto" to 0xFF111111.toInt())
    val CORES_MARCA get() = CORES

    /** Projetos antigos só tinham "cima" e "baixo", sempre à direita. */
    fun lugar(id: String) = when (id) { "cima" -> "cd"; "baixo" -> "bd"; else -> id }

    private const val PASSO = 5.0
    private val VOLTA = listOf("cd", "be", "ce", "bd")
    fun volta(t: Double) = (t / PASSO).toInt() % 4

    private var logoDe = ""
    private var logo: Bitmap? = null
    @Synchronized
    private fun abrirLogo(caminho: String): Bitmap? {
        if (caminho != logoDe) {
            logo = try { BitmapFactory.decodeFile(caminho) } catch (_: Throwable) { null }
            logoDe = caminho
        }
        return logo
    }

    /** Guarda a logo escolhida no app, reduzida. Rodar fora da tela principal. */
    fun guardarLogo(ctx: Context, uri: Uri): String? = try {
        val op = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, op) }
        var a = 1
        while (maxOf(op.outWidth, op.outHeight) / (a * 2) >= 700) a *= 2
        val b = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = a }) }
        if (b == null) null else {
            val pasta = File(ctx.filesDir, "logos").apply { mkdirs() }
            val f = File(pasta, "logo_" + System.currentTimeMillis() + ".png")
            FileOutputStream(f).use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
            // fica só a mais nova e a anterior (um projeto do Histórico pode estar usando)
            pasta.listFiles()?.sortedByDescending { it.lastModified() }?.drop(5)?.forEach { it.delete() }
            f.path
        }
    } catch (_: Exception) {
        null
    }

    /** [area] é onde a imagem do vídeo aparece: a marca fica sempre dentro dela, nunca nas faixas. */
    fun desenhar(c: Canvas, pr: Projeto, area: RectF, u: Float, barra: Float, t: Double) {
        val figura = if (pr.logoMarca.isNotBlank()) abrirLogo(pr.logoMarca) else null
        val texto = pr.textoMarca.trim()
        if (figura == null && texto.isEmpty()) return
        val onde = if (pr.posicaoMarca == "passeia") VOLTA[volta(t)] else lugar(pr.posicaoMarca)
        val z = pr.tamanhoMarca / 100f
        val alfa = (pr.opacidadeMarca / 100f * 255).toInt().coerceIn(20, 255)
        val cor = CORES.firstOrNull { it.first == pr.corMarca }?.second ?: Color.WHITE
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = u * 0.036f * z
            typeface = FontesLegenda.tipo(pr.fonteMarca) ?: Typeface.DEFAULT_BOLD
        }
        val maxTexto = area.width() * 0.86f
        var lt = if (texto.isEmpty()) 0f else tp.measureText(texto)
        if (lt > maxTexto) { tp.textSize = tp.textSize * maxTexto / lt; lt = maxTexto }
        val tam = tp.textSize
        val lh = if (figura != null) (u * 0.11f * z).coerceAtMost(area.height() * 0.4f) else 0f
        val lw = if (figura != null) (lh * figura.width / figura.height).coerceAtMost(area.width() * 0.6f) else 0f
        val vis = if (texto.isEmpty()) "simples" else pr.visualMarca
        val bola = if (vis == "selo" && figura == null) tam * 1.5f else 0f
        val padX = if (vis == "vidro" || vis == "etiqueta") tam * 0.6f else 0f
        val padY = if (vis == "vidro" || vis == "etiqueta") tam * 0.38f else 0f
        // logo em cima do texto; bolinha do lado
        val alturaTexto = if (texto.isEmpty()) 0f else maxOf(tam, bola) + padY * 2
        val vao = if (figura != null && texto.isNotEmpty()) tam * 0.35f else 0f
        val larg = maxOf(lt + padX * 2 + (if (bola > 0) bola + tam * 0.35f else 0f), lw)
        val alt = lh + vao + alturaTexto
        val m = u * 0.045f
        val x0 = when (onde.last()) { 'e' -> area.left + m; 'd' -> area.right - m - larg; else -> area.centerX() - larg / 2f }
        val y0 = when (onde.first()) {
            'c' -> maxOf(area.top, barra) + m
            'b' -> minOf(area.bottom, area.bottom - barra) - m - alt
            else -> area.centerY() - alt / 2f
        }
        val alinha = { l: Float -> when (onde.last()) { 'e' -> x0; 'd' -> x0 + larg - l; else -> x0 + (larg - l) / 2f } }
        if (figura != null) {
            val x = alinha(lw)
            c.drawBitmap(figura, Rect(0, 0, figura.width, figura.height), RectF(x, y0, x + lw, y0 + lh), Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply { alpha = alfa })
        }
        if (texto.isEmpty()) return
        val lc = lt + padX * 2 + (if (bola > 0) bola + tam * 0.35f else 0f)
        val x = alinha(lc)
        val y = y0 + lh + vao
        val base = y + alturaTexto / 2f + tam * 0.35f
        val claro = Color.red(cor) * 0.299 + Color.green(cor) * 0.587 + Color.blue(cor) * 0.114 > 150
        val fundo = Paint(Paint.ANTI_ALIAS_FLAG)
        fun com(cc: Int, a: Int) = Color.argb(a.coerceIn(0, 255), Color.red(cc), Color.green(cc), Color.blue(cc))
        when (vis) {
            "vidro" -> {
                fundo.color = com(0, alfa * 6 / 10)
                c.drawRoundRect(RectF(x, y, x + lc, y + alturaTexto), alturaTexto, alturaTexto, fundo)
                tp.color = com(cor, alfa)
            }
            "etiqueta" -> {
                fundo.color = com(cor, alfa)
                c.drawRoundRect(RectF(x, y, x + lc, y + alturaTexto), tam * 0.28f, tam * 0.28f, fundo)
                tp.color = com(if (claro) 0xFF111111.toInt() else Color.WHITE, alfa)
            }
            "selo" -> {
                val cx = x + bola / 2f
                val cy = y + alturaTexto / 2f
                fundo.shader = LinearGradient(cx - bola / 2, cy - bola / 2, cx + bola / 2, cy + bola / 2, intArrayOf(com(0xFFFF4FA3.toInt(), alfa), com(0xFF6F3FF5.toInt(), alfa)), null, Shader.TileMode.CLAMP)
                c.drawCircle(cx, cy, bola / 2f, fundo)
                val letra = texto.firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "@"
                val lp = TextPaint(tp).apply { color = com(Color.WHITE, alfa); textSize = bola * 0.55f; textAlign = Paint.Align.CENTER }
                c.drawText(letra, cx, cy + bola * 0.2f, lp)
                tp.color = com(cor, alfa)
                tp.setShadowLayer(tam * 0.18f, 0f, tam * 0.03f, com(0, alfa * 7 / 10))
            }
            "contorno" -> {
                val sp = TextPaint(tp).apply { style = Paint.Style.STROKE; strokeWidth = tam * 0.17f; strokeJoin = Paint.Join.ROUND; color = com(if (claro) 0 else 0xFFFFFF, alfa) }
                c.drawText(texto, x, base, sp)
                tp.color = com(cor, alfa)
            }
            else -> {
                tp.color = com(cor, alfa)
                tp.setShadowLayer(tam * 0.18f, 0f, tam * 0.03f, com(if (claro) 0 else 0xFFFFFF, alfa * 7 / 10))
            }
        }
        c.drawText(texto, x + padX + (if (bola > 0) bola + tam * 0.35f else 0f), base, tp)
    }
}

/** O que aparece nas sobras quando o vídeo não é do mesmo formato. */
object FundosFormato {
    val TODOS = listOf(
        Escolha("desfocado", tr("Fundo desfocado"), tr("O vídeo inteiro aparece no meio e as sobras são preenchidas com ele mesmo borrado.")),
        Escolha("janela", tr("Janela no meio"), tr("O vídeo deitado fica grande no meio, com ele mesmo borrado em cima e embaixo. É o jeito dos vídeos de jogo que viralizam.")),
        Escolha("cortar", tr("Preencher a tela"), tr("Corta as sobras e o vídeo ocupa a tela toda, com o centro parado.")),
        Escolha("rosto", tr("Cortar e seguir o rosto"), tr("Corta as laterais para preencher a tela toda e a imagem acompanha o seu rosto. Ótimo para vídeo deitado virar Reels.")),
        Escolha("preto", tr("Fundo preto"), tr("O vídeo inteiro aparece no meio, com faixas pretas nas sobras.")),
        Escolha("cor", tr("Cor lisa"), tr("As sobras ficam da cor que você escolher.")),
        Escolha("degrade", tr("Degradê"), tr("As sobras passam da cor escolhida para um tom mais escuro.")),
        Escolha("listras", tr("Listras"), tr("Listras diagonais na cor escolhida, com cara de promoção.")),
        Escolha("bolinhas", tr("Bolinhas"), tr("Fundo de bolinhas na cor escolhida, divertido.")),
    )
    val CORES = listOf(
        "branco" to 0xFFFFFFFF.toInt(), "creme" to 0xFFF6EBDD.toInt(), "amarelo" to 0xFFFFD400.toInt(), "laranja" to 0xFFFF7A1A.toInt(), "vermelho" to 0xFFD92B2B.toInt(),
        "rosa" to 0xFFFF6FAE.toInt(), "roxo" to 0xFF6F3FF5.toInt(), "azul" to 0xFF1F6FEB.toInt(), "marinho" to 0xFF10203F.toInt(), "verde" to 0xFF1FA85A.toInt(), "grafite" to 0xFF23262E.toInt(),
    )
    private val PINTADOS = setOf("cor", "degrade", "listras", "bolinhas")
    fun pintado(id: String) = id in PINTADOS
    /** As sobras são o próprio vídeo borrado. */
    fun borrado(id: String) = id == "desfocado" || id == "janela"

    /** A proporção com que a imagem aparece: na janela, o vídeo deitado perde um pouco dos lados para ficar maior. */
    fun janela(pr: Projeto, origem: Float, saida: Float): Float = if (pr.fundoFormato == "janela" && saida < 0.9f && origem > 1.25f) 1.25f else origem

    /** Foto nunca é cortada pela janela: pode ter texto nas bordas. */
    fun janelaDe(pr: Projeto, m: Midia, saida: Float): Float = if (m.foto) m.proporcao else janela(pr, m.proporcao, saida)

    fun desenhar(c: Canvas, pr: Projeto, w: Int, h: Int, area: RectF) {
        if (!pintado(pr.fundoFormato) || (area.width() >= w - 1f && area.height() >= h - 1f)) return
        val cor = CORES.firstOrNull { it.first == pr.corFundo }?.second ?: Color.WHITE
        fun tom(v: Float) = Color.rgb((Color.red(cor) * v).toInt().coerceAtMost(255), (Color.green(cor) * v).toInt().coerceAtMost(255), (Color.blue(cor) * v).toInt().coerceAtMost(255))
        val lw = w.toFloat(); val lh = h.toFloat()
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cor }
        if (pr.fundoFormato == "degrade") p.shader = LinearGradient(0f, 0f, 0f, lh, intArrayOf(cor, tom(0.45f)), null, Shader.TileMode.CLAMP)
        // só as faixas: o meio continua transparente, para o vídeo aparecer
        val faixas = if (area.height() < h - 1f) listOf(RectF(0f, 0f, lw, area.top + 0.5f), RectF(0f, area.bottom - 0.5f, lw, lh))
        else listOf(RectF(0f, 0f, area.left + 0.5f, lh), RectF(area.right - 0.5f, 0f, lw, lh))
        for (f in faixas) {
            c.save()
            c.clipRect(f.left, f.top, f.right, f.bottom)
            c.drawRect(f, p)
            val q = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tom(0.86f) }
            val passo = minOf(lw, lh) * 0.09f
            if (pr.fundoFormato == "listras") {
                q.strokeWidth = passo * 0.5f
                var k = -lh
                while (k < lw + lh) { c.drawLine(k, lh, k + lh, 0f, q); k += passo * 1.42f }
            } else if (pr.fundoFormato == "bolinhas") {
                var l = 0
                var y = 0f
                while (y < lh + passo) {
                    var x = if (l % 2 == 0) 0f else passo / 2
                    while (x < lw + passo) { c.drawCircle(x, y, passo * 0.17f, q); x += passo }
                    y += passo * 0.62f; l++
                }
            }
            c.restore()
        }
    }
}
