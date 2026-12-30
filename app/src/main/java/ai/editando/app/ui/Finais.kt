package ai.editando.app.ui

import ai.editando.app.tr
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * As chamadas de final. Cada uma é uma animação completa (entra, faz alguma coisa e sai), do jeito que os
 * criadores usam: o cartão com o botão de seguir sendo tocado, o comentário sendo escrito, o salvar que se enche…
 */
object Finais {
    val TODOS = listOf(
        Escolha("auto", tr("Automático"), tr("O app escolhe pelo que está escrito: \"siga\" vira o botão de seguir, \"comenta\" vira um comentário.")),
        Escolha("perfil", tr("Botão de seguir"), tr("O cartão do seu perfil sobe, um dedo toca em Seguir e o botão muda para Seguindo.")),
        Escolha("comentario", tr("Comentário"), tr("Um campo de comentário aparece, a frase vai sendo escrita e enviada.")),
        Escolha("salvar", tr("Salvar"), tr("O marcador de salvar cai na tela e se enche de cor.")),
        Escolha("link", tr("Link"), tr("Um botão com o link sobe e a seta fica apontando para baixo.")),
        Escolha("compartilhar", tr("Mandar para alguém"), tr("O aviãozinho de enviar decola ao lado da frase.")),
        Escolha("faixa", tr("Faixa de TV"), tr("Uma faixa abre de lado com a frase dentro, como em telejornal.")),
        Escolha("tela", tr("Tela final"), tr("O vídeo escurece e a frase sobe grande, palavra por palavra.")),
        Escolha("elegante", tr("Elegante"), tr("Letra fina entre dois fios que se abrem do meio. Para luxo, cinema e história.")),
        Escolha("bilhete", tr("Bilhete"), tr("Um papel colado com fita, escrito à mão. Para vlog e coisa de casa.")),
        Escolha("texto", tr("Só o texto"), tr("A frase com o fundo, a letra e a entrada que você escolher.")),
    )

    private val SEGUIR = listOf("sig", "segu", "follow", "suscr", "abonne", "inscrev", "acompanh")
    private val COMENTAR = listOf("coment", "comment", "qual você", "escreve", "responde", "me conta", "conta aí")
    private val SALVAR = listOf("salv", "guard", "save", "enregistr")
    private val LINK = listOf("link", "bio", "whats", "clica", "clique", "compr", "acesse", "site", "chama", "garant")
    private val MANDAR = listOf("mand", "compartilh", "envi", "marca", "share", "send", "partag", "amig")

    /** O modelo que vale: no automático, o que combina com a frase e com o estilo. */
    fun modelo(pr: Projeto): String {
        if (pr.modeloFinal != "auto") return pr.modeloFinal
        val estilo = pr.combinacao.ifEmpty { pr.estilo }
        if (estilo in setOf("luxo", "cinematografico", "historia")) return "elegante"
        if (estilo == "vlog") return "bilhete"
        val t = pr.textoChamada.lowercase()
        fun tem(l: List<String>) = l.any { p -> Regex("(^|[^\\p{L}])" + Regex.escape(p)).containsMatchIn(t) }
        return when {
            tem(COMENTAR) -> "comentario"
            tem(SALVAR) -> "salvar"
            tem(MANDAR) -> "compartilhar"
            tem(LINK) -> "link"
            tem(SEGUIR) -> "perfil"
            estilo in setOf("cartaz", "treino") -> "tela"
            else -> "faixa"
        }
    }

    /** Os sons da animação: quantos segundos depois de entrar, qual e o volume. */
    fun sons(modelo: String): List<Triple<Double, String, Float>> = when (modelo) {
        "perfil" -> listOf(Triple(0.18, "whoosh-medium-soft", 0.5f), Triple(TOQUE, "click-tap-medium", 0.9f), Triple(TOQUE + 0.36, "notification-success-soft", 0.55f))
        "comentario" -> listOf(Triple(0.14, "swipe-medium-firm", 0.5f), Triple(0.50, "keyboard-typing-quick-short", 0.6f), Triple(1.62, "notification-message-in-clear", 0.55f))
        "salvar" -> listOf(Triple(0.20, "pop-large-in", 0.7f), Triple(0.95, "tone-ding-mid", 0.6f))
        "link" -> listOf(Triple(0.16, "whoosh-fast-medium", 0.5f), Triple(0.60, "pop-medium-in", 0.7f))
        "compartilhar" -> listOf(Triple(0.16, "whoosh-fast-soft", 0.5f), Triple(0.95, "whoosh-fast-hard", 0.5f))
        "faixa" -> listOf(Triple(0.20, "whoosh-medium-medium", 0.6f), Triple(0.55, "tone-ding-mid", 0.4f))
        "tela" -> listOf(Triple(0.10, "boom-hit-soft", 0.6f))
        "elegante" -> listOf(Triple(0.40, "shimmer-short-soft", 0.4f))
        "bilhete" -> listOf(Triple(0.18, "foley-paper-slide", 0.7f))
        else -> emptyList()
    }

    /** Em que instante o dedo toca no botão. */
    const val TOQUE = 1.25
    const val SAI = 0.38

    /** Muda quando o quadro precisa ser desenhado de novo. */
    fun passo(modelo: String, dt: Double, dura: Double): String = when {
        dt < 2.5 || dt > dura - SAI - 0.05 -> "${(dt * 30).toInt()}"
        modelo == "link" -> "s${(dt * 15).toInt()}"
        else -> "fixo"
    }

    /** A foto do perfil fica guardada: o cartão se mexe e ela não pode ser aberta a cada quadro. */
    private var guardada: Pair<String, android.graphics.Bitmap?>? = null
    @Synchronized
    fun foto(arquivo: String, largura: Int): android.graphics.Bitmap? {
        val chave = "$arquivo|$largura"
        guardada?.let { if (it.first == chave) return it.second }
        return ImagensPorCima.abrir(arquivo, largura).also { guardada = chave to it }
    }

    /** As fontes que os modelos usam. */
    fun fontes(modelo: String): List<String> = when (modelo) { "bilhete" -> listOf("caveat"); "elegante" -> listOf("playfair"); "texto" -> emptyList(); else -> listOf("poppins", "inter") }

    fun desenhar(c: Canvas, w: Int, h: Int, u: Float, barra: Float, pr: Projeto, dt: Double, dura: Double, legendaEmbaixo: Boolean, m: String = modelo(pr)) {
        if (m == "texto") { desenharTitulo(c, w, h, u, barra, pr.textoChamada, pr.configChamada, dt); return }
        DesenhoFinal(c, w.toFloat(), h.toFloat(), u, barra, pr, dt, dura, legendaEmbaixo).fazer(m)
    }
}

private class DesenhoFinal(
    private val c: Canvas, private val w: Float, private val h: Float, private val u: Float, private val barra: Float,
    private val pr: Projeto, private val dt: Double, private val dura: Double, private val legendaEmbaixo: Boolean,
) {
    private val cfg = pr.configChamada
    private val cor = CoresTitulo.fundo(cfg.corFundo).let { if (it == Color.BLACK || it == Color.WHITE) TINTA else it }
    private val claraCor = (0.299 * Color.red(cor) + 0.587 * Color.green(cor) + 0.114 * Color.blue(cor)) / 255 > 0.6
    private val sobreCor = if (claraCor) TINTA else Color.WHITE
    private val texto = pr.textoChamada.trim()
    private val arroba = pr.textoMarca.trim().let { if (it.isEmpty()) "" else if (it.startsWith("@") || ' ' in it) it else "@$it" }
    private val tam = cfg.tamanho.coerceIn(60f, 200f) / 100f
    /** Quanto já saiu de cena, de 0 a 1. */
    private val saindo = ((dt - (dura - Finais.SAI)) / Finais.SAI).coerceIn(0.0, 1.0).toFloat().let { it * it }
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)

    private fun letra(id: String) = FontesLegenda.tipo(id) ?: Typeface.create("sans-serif-black", Typeface.BOLD)
    private fun sai(de: Double, em: Double) = Assinaturas.sai(((dt - de) / em).toFloat())
    private fun volta(de: Double, em: Double) = Assinaturas.volta(((dt - de) / em).toFloat())
    private fun tp(fonte: String, t: Float, tinta: Int) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = letra(fonte); textSize = t; color = tinta }

    /** O meio da chamada: onde a pessoa escolheu, sem ficar em cima da legenda nem dos botões do TikTok. */
    private fun centro(alt: Float): Float = when (cfg.posicao) {
        "topo" -> h * 0.10f + barra + alt / 2
        "alto" -> h * 0.24f + barra
        "meio" -> h * 0.50f
        "baixo" -> h * 0.80f - barra
        else -> if (legendaEmbaixo && pr.fundoFormato == "janela") h * 0.205f else if (legendaEmbaixo) h * 0.60f else h * 0.785f - barra
    }.coerceIn(h * 0.07f + barra + alt / 2, h * 0.87f - barra - alt / 2)

    /** Quebra em até [linhas] linhas que cabem em [max], diminuindo a letra se precisar. */
    private fun quebrar(t: String, tinta: TextPaint, max: Float, linhas: Int): List<String> {
        repeat(14) {
            val out = ArrayList<String>()
            var atual = ""
            for (x in t.split(' ', '\n').filter { it.isNotBlank() }) {
                val teste = if (atual.isEmpty()) x else "$atual $x"
                if (tinta.measureText(teste) <= max || atual.isEmpty()) atual = teste else { out += atual; atual = x }
            }
            if (atual.isNotEmpty()) out += atual
            if (out.size <= linhas && out.all { tinta.measureText(it) <= max }) {
                // duas linhas parecidas ficam mais bonitas que uma cheia e uma palavrinha
                if (out.size == 2) {
                    val ps = t.split(' ', '\n').filter { it.isNotBlank() }
                    val k = (1 until ps.size).minByOrNull { i -> max(tinta.measureText(ps.take(i).joinToString(" ")), tinta.measureText(ps.drop(i).joinToString(" "))) } ?: 1
                    return listOf(ps.take(k).joinToString(" "), ps.drop(k).joinToString(" "))
                }
                return out
            }
            tinta.textSize *= 0.92f
        }
        return listOf(t)
    }

    private fun sombra(forca: Float = 1f) = p.setShadowLayer(u * 0.035f, 0f, u * 0.014f, Color.argb((95 * forca).toInt(), 0, 0, 0))

    fun fazer(m: String) {
        if (texto.isEmpty()) return
        when (m) {
            "perfil" -> perfil(); "comentario" -> comentario(); "salvar" -> comIcone(true); "compartilhar" -> comIcone(false); "link" -> link()
            "faixa" -> faixa(); "tela" -> tela(); "elegante" -> elegante(); "bilhete" -> bilhete(); else -> faixa()
        }
    }

    /** O cartão do perfil: sobe, o dedo toca em "Seguir" e ele vira "Seguindo". */
    private fun perfil() {
        val larg = min(w * 0.90f, u * 0.90f)
        val alt = u * 0.200f
        val y = centro(alt + u * 0.10f) + (h * 0.30f) * (1f - volta(0.0, 0.5)) + h * 0.32f * saindo
        val r = RectF((w - larg) / 2, y - alt / 2, (w + larg) / 2, y + alt / 2)
        // a frase em cima do cartão
        val t = tp("poppins", u * 0.052f * tam, Color.WHITE)
        val ls = quebrar(texto, t, larg, 2)
        t.setShadowLayer(u * 0.016f, 0f, u * 0.004f, 0xCC000000.toInt())
        val a = min(1f, sai(0.25, 0.3)) * (1f - saindo)
        t.alpha = (255 * a).toInt()
        ls.forEachIndexed { i, l -> c.drawText(l, (w - t.measureText(l)) / 2, r.top - u * 0.036f - (ls.size - 1 - i) * t.textSize * 1.18f, t) }
        sombra(); p.color = Color.WHITE; c.drawRoundRect(r, alt * 0.32f, alt * 0.32f, p); p.clearShadowLayer()
        // foto do perfil com o anel colorido
        val rf = alt * 0.32f
        val fx = r.left + alt * 0.50f
        p.style = Paint.Style.STROKE; p.strokeWidth = u * 0.0075f
        p.shader = LinearGradient(fx - rf, y + rf, fx + rf, y - rf, intArrayOf(0xFFFFB02E.toInt(), 0xFFF0356B.toInt(), 0xFF8A3FF0.toInt()), null, Shader.TileMode.CLAMP)
        c.drawCircle(fx, y, rf + u * 0.012f, p)
        p.shader = null; p.style = Paint.Style.FILL
        val foto = if (pr.logoMarca.isBlank()) null else Finais.foto(pr.logoMarca, (rf * 2).toInt().coerceAtLeast(48))
        if (foto != null) {
            c.save(); c.clipPath(Path().apply { addCircle(fx, y, rf, Path.Direction.CW) })
            val z = max(rf * 2 / foto.width, rf * 2 / foto.height)
            c.drawBitmap(foto, null, RectF(fx - foto.width * z / 2, y - foto.height * z / 2, fx + foto.width * z / 2, y + foto.height * z / 2), Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
            c.restore()
        } else {
            p.color = cor; c.drawCircle(fx, y, rf, p)
            // sem foto: a inicial do nome, ou uma pessoinha
            val ini = arroba.trimStart('@').firstOrNull()?.uppercase()
            if (ini != null) tp("poppins", rf * 1.05f, sobreCor).let { c.drawText(ini, fx - it.measureText(ini) / 2, y + rf * 0.37f, it) }
            else {
                p.color = sobreCor; c.drawCircle(fx, y - rf * 0.22f, rf * 0.30f, p)
                c.save(); c.clipPath(Path().apply { addCircle(fx, y, rf, Path.Direction.CW) }); c.drawOval(RectF(fx - rf * 0.62f, y + rf * 0.20f, fx + rf * 0.62f, y + rf * 1.4f), p); c.restore()
            }
        }
        // o botão
        val tocou = dt >= Finais.TOQUE
        val virou = sai(Finais.TOQUE + 0.05, 0.22)
        val tb = tp("inter", u * 0.040f, if (virou > 0.5f) TINTA else Color.WHITE)
        val rot = if (virou > 0.5f) tr("Seguindo") else tr("Seguir")
        val lb = max(tb.measureText(tr("Seguindo")) + u * 0.050f, tb.measureText(tr("Seguir"))) + u * 0.040f
        val aperta = if (tocou) 1f - 0.10f * sin((((dt - Finais.TOQUE) / 0.24).coerceIn(0.0, 1.0)) * Math.PI).toFloat() else 1f
        val bx = r.right - alt * 0.24f - lb / 2
        val ab = u * 0.088f
        c.save(); c.scale(aperta, aperta, bx, y)
        p.color = misturar(cor.let { if (claraCor) 0xFF1D9BF0.toInt() else it }, 0xFFE9E9EE.toInt(), virou)
        val rb = RectF(bx - lb / 2, y - ab / 2, bx + lb / 2, y + ab / 2)
        c.drawRoundRect(rb, ab * 0.30f, ab * 0.30f, p)
        val lt = tb.measureText(rot)
        val check = if (virou > 0.5f) u * 0.044f else 0f
        c.drawText(rot, bx - lt / 2 + check / 2, y + tb.textSize * 0.36f, tb)
        if (check > 0f) visto(bx - lt / 2 - u * 0.012f, y, u * 0.030f, TINTA, sai(Finais.TOQUE + 0.18, 0.25), u * 0.0075f)
        c.restore()
        // o nome cabe entre a foto e o botão
        val x0 = fx + rf + u * 0.034f
        val espaco = rb.left - u * 0.022f - x0
        val nome = arroba.ifEmpty { tr("Meu perfil") }
        val tn = tp("poppins", u * 0.045f, TINTA)
        while (tn.measureText(nome) > espaco && tn.textSize > u * 0.024f) tn.textSize *= 0.94f
        c.drawText(nome, x0, y + tn.textSize * 0.36f, tn)
        dedo(bx, y + u * 0.012f, Finais.TOQUE)
    }

    /** A marca do toque na tela: chega, aperta e solta uma onda. */
    private fun dedo(x: Float, y: Float, quando: Double) {
        val e = sai(quando - 0.55, 0.45)
        if (e <= 0f || dt > quando + 0.55) return
        val some = 1f - sai(quando + 0.15, 0.3)
        val px = x + u * 0.20f * (1f - e); val py = y + u * 0.26f * (1f - e)
        val aperta = 1f - 0.22f * sin((((dt - quando + 0.06) / 0.22).coerceIn(0.0, 1.0)) * Math.PI).toFloat()
        val onda = ((dt - quando) / 0.4).coerceIn(0.0, 1.0).toFloat()
        if (onda > 0f && onda < 1f) { p.style = Paint.Style.STROKE; p.strokeWidth = u * 0.008f * (1f - onda); p.color = Color.argb((190 * (1f - onda)).toInt(), 255, 255, 255); c.drawCircle(px, py, u * (0.035f + 0.075f * onda), p); p.style = Paint.Style.FILL }
        p.setShadowLayer(u * 0.014f, 0f, u * 0.005f, Color.argb((120 * some).toInt(), 0, 0, 0))
        p.color = Color.argb((205 * some * e).toInt(), 255, 255, 255); c.drawCircle(px, py, u * 0.036f * aperta, p)
        p.clearShadowLayer()
        p.style = Paint.Style.STROKE; p.strokeWidth = u * 0.0045f; p.color = Color.argb((150 * some * e).toInt(), 20, 20, 26); c.drawCircle(px, py, u * 0.036f * aperta, p)
        p.style = Paint.Style.FILL
    }

    private fun visto(x: Float, y: Float, l: Float, tinta: Int, e: Float, g: Float) {
        if (e <= 0f) return
        p.style = Paint.Style.STROKE; p.strokeWidth = g; p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND; p.color = tinta
        val k = Path()
        val a = min(1f, e / 0.4f); val b = ((e - 0.4f) / 0.6f).coerceIn(0f, 1f)
        k.moveTo(x - l / 2, y); k.lineTo(x - l / 2 + l * 0.36f * a, y + l * 0.34f * a)
        if (b > 0f) k.lineTo(x - l * 0.14f + l * 0.64f * b, y + l * 0.34f - l * 0.72f * b)
        c.drawPath(k, p); p.style = Paint.Style.FILL
    }

    private fun misturar(a: Int, b: Int, e: Float) = Color.rgb((Color.red(a) + (Color.red(b) - Color.red(a)) * e).toInt(), (Color.green(a) + (Color.green(b) - Color.green(a)) * e).toInt(), (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * e).toInt())

    /** O campo de comentário: a palavra é digitada e sobe como comentário enviado. */
    private fun comentario() {
        val larg = min(w * 0.86f, u * 0.86f)
        val alt = u * 0.125f
        val y = centro(alt + u * 0.16f) + u * 0.05f + h * 0.26f * (1f - volta(0.0, 0.45)) + h * 0.3f * saindo
        val r = RectF((w - larg) / 2, y - alt / 2, (w + larg) / 2, y + alt / 2)
        val t = tp("poppins", u * 0.056f * tam, Color.WHITE).apply { setShadowLayer(u * 0.016f, 0f, u * 0.004f, 0xCC000000.toInt()) }
        val ls = quebrar(texto, t, larg, 2)
        t.alpha = (255 * sai(0.2, 0.3) * (1f - saindo)).toInt()
        val enviado = volta(1.55, 0.35)
        val sobe = if (dt > 1.55) u * 0.135f * min(1f, enviado) else 0f
        ls.forEachIndexed { i, l -> c.drawText(l, (w - t.measureText(l)) / 2, r.top - u * 0.036f - sobe - (ls.size - 1 - i) * t.textSize * 1.18f, t) }
        sombra(); p.color = Color.WHITE; c.drawRoundRect(r, alt / 2, alt / 2, p); p.clearShadowLayer()
        // o que se pede para comentar: o que está em maiúsculas ou entre aspas; sem isso, um coração
        val pedido = Regex("[\"“']([^\"”']+)[\"”']").find(texto)?.groupValues?.get(1)
            ?: texto.split(' ').filter { x -> x.length > 1 && x.any { it.isLetter() } && x == x.uppercase() }.joinToString(" ").ifEmpty { tr("Eu quero!") }
        val tc = tp("inter", u * 0.044f, TINTA)
        while (tc.measureText(pedido) > larg - alt * 2f) tc.textSize *= 0.94f
        val x0 = r.left + alt * 0.52f
        val n = ((dt - 0.5) / (1.0 / pedido.length.coerceAtLeast(4))).toInt().coerceIn(0, pedido.length)
        if (dt < 1.55) {
            if (n == 0) { tc.color = 0xFF9A9AA6.toInt(); c.drawText(tr("Escreva um comentário…"), x0, y + tc.textSize * 0.35f, tc) }
            else {
                val s = pedido.take(n); c.drawText(s, x0, y + tc.textSize * 0.35f, tc)
                if ((dt * 3).toInt() % 2 == 0) { p.color = cor; c.drawRect(x0 + tc.measureText(s) + u * 0.006f, y - tc.textSize * 0.55f, x0 + tc.measureText(s) + u * 0.0105f, y + tc.textSize * 0.5f, p) }
            }
        } else {
            val cinza = TextPaint(tc).apply { color = 0xFF9A9AA6.toInt() }
            c.drawText(tr("Escreva um comentário…"), x0, y + cinza.textSize * 0.35f, cinza)
            // o balão enviado
            val lb = tc.measureText(pedido) + u * 0.075f
            val yb = r.top - u * 0.062f
            c.save(); c.scale(enviado, enviado, r.left + lb * 0.2f, r.top)
            p.color = cor; sombra(0.7f); c.drawRoundRect(RectF(r.left, yb - u * 0.044f, r.left + lb, yb + u * 0.044f), u * 0.034f, u * 0.034f, p); p.clearShadowLayer()
            tc.color = sobreCor; c.drawText(pedido, r.left + u * 0.0375f, yb + tc.textSize * 0.35f, tc)
            c.restore()
        }
        // botão de enviar, que acende quando tem texto
        val cheio = if (n > 0 && dt < 1.7) 1f else 0.28f
        val bx = r.right - alt * 0.5f
        val pulo = 1f + 0.16f * sin((((dt - 1.45) / 0.25).coerceIn(0.0, 1.0)) * Math.PI).toFloat()
        p.color = misturar(0xFFE4E4EA.toInt(), cor, (cheio - 0.28f) / 0.72f); c.drawCircle(bx, y, alt * 0.36f * pulo, p)
        seta(bx, y, alt * 0.17f, if (cheio > 0.5f) sobreCor else 0xFF9A9AA6.toInt(), -90f)
    }

    private fun seta(x: Float, y: Float, l: Float, tinta: Int, giro: Float) {
        c.save(); c.rotate(giro, x, y)
        p.style = Paint.Style.STROKE; p.strokeWidth = l * 0.34f; p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND; p.color = tinta
        c.drawPath(Path().apply { moveTo(x - l, y); lineTo(x + l, y); moveTo(x + l * 0.15f, y - l * 0.8f); lineTo(x + l, y); lineTo(x + l * 0.15f, y + l * 0.8f) }, p)
        p.style = Paint.Style.FILL; c.restore()
    }

    /** Um ícone animado ao lado da frase, no mesmo cartão. */
    private fun comIcone(salvar: Boolean) {
        val t = tp("poppins", u * 0.058f * tam, TINTA)
        val lado = u * 0.150f
        val ls = quebrar(texto, t, min(w * 0.86f, u * 0.90f) - lado - u * 0.10f, 2)
        val lt = ls.maxOf { t.measureText(it) }
        val alt = max(lado + u * 0.030f, ls.size * t.textSize * 1.18f + u * 0.070f)
        val larg = lado + lt + u * 0.095f
        val y = centro(alt)
        val z = volta(0.0, 0.42) * (1f - saindo)
        if (z <= 0.01f) return
        // o cartão abre a partir do ícone
        val abre = sai(0.24, 0.36)
        val lAgora = lado + u * 0.030f + (larg - lado - u * 0.030f) * abre
        val x0 = (w - lAgora) / 2
        c.save(); c.scale(z, z, w / 2, y)
        sombra(); p.color = Color.WHITE; val r = RectF(x0, y - alt / 2, x0 + lAgora, y + alt / 2); c.drawRoundRect(r, u * 0.052f, u * 0.052f, p); p.clearShadowLayer()
        val ix = x0 + u * 0.015f + lado / 2
        p.color = cor; c.drawRoundRect(RectF(ix - lado / 2, y - lado / 2, ix + lado / 2, y + lado / 2), u * 0.040f, u * 0.040f, p)
        c.save(); c.clipRect(r)
        ls.forEachIndexed { i, l -> c.drawText(l, ix + lado / 2 + u * 0.038f, y - (ls.size * t.textSize * 1.18f) / 2 + t.textSize * 0.97f + i * t.textSize * 1.18f, t.apply { alpha = (255 * sai(0.36, 0.25)).toInt() }) }
        c.restore()
        if (salvar) {
            val e = sai(0.78, 0.35)
            val pula = 1f + 0.20f * sin((((dt - 0.92) / 0.3).coerceIn(0.0, 1.0)) * Math.PI).toFloat()
            c.save(); c.scale(pula, pula, ix, y)
            val a = lado * 0.21f; val b = lado * 0.28f
            val k = Path().apply { moveTo(ix - a, y - b); lineTo(ix + a, y - b); lineTo(ix + a, y + b); lineTo(ix, y + b * 0.42f); lineTo(ix - a, y + b); close() }
            p.style = Paint.Style.STROKE; p.strokeWidth = lado * 0.062f; p.strokeJoin = Paint.Join.ROUND; p.color = sobreCor; c.drawPath(k, p); p.style = Paint.Style.FILL
            if (e > 0f) { c.save(); c.clipRect(ix - a * 1.3f, y + b * 1.2f - b * 2.4f * e, ix + a * 1.3f, y + b * 1.3f); c.drawPath(k, p); c.restore() }
            c.restore()
            faiscas(ix, y, lado * 0.72f, ((dt - 0.98) / 0.4).toFloat())
        } else {
            // decola para cima e volta por baixo
            val q = ((dt - 0.85) / 0.55).coerceIn(0.0, 1.0).toFloat()
            val vai = if (q < 0.5f) (q * 2).let { it * it } else -(1f - Assinaturas.sai((q - 0.5f) * 2))
            c.save(); c.clipRect(ix - lado / 2, y - lado / 2, ix + lado / 2, y + lado / 2)
            val dx = lado * 0.95f * vai; val s = lado * 0.30f
            c.translate(ix + dx, y - dx)
            val k = Path().apply { moveTo(s, -s); lineTo(-s, -s * 0.28f); lineTo(-s * 0.16f, s * 0.16f); lineTo(s * 0.28f, s); close() }
            p.style = Paint.Style.FILL; p.color = sobreCor; c.drawPath(k, p)
            p.style = Paint.Style.STROKE; p.strokeWidth = lado * 0.045f; p.color = cor; c.drawLine(s * 0.92f, -s * 0.92f, -s * 0.16f, s * 0.16f, p); p.style = Paint.Style.FILL
            c.restore()
        }
        c.restore()
    }

    private fun faiscas(x: Float, y: Float, r: Float, e: Float) {
        if (e <= 0f || e >= 1f) return
        p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND; p.strokeWidth = u * 0.009f * (1f - e); p.color = cor
        for (i in 0 until 8) {
            val a = i * Math.PI / 4 + 0.39
            val d0 = r * (1f + 0.30f * Assinaturas.sai(e)); val d1 = r * (1f + 0.62f * Assinaturas.sai(e))
            c.drawLine(x + (d0 * Math.cos(a)).toFloat(), y + (d0 * Math.sin(a)).toFloat(), x + (d1 * Math.cos(a)).toFloat(), y + (d1 * Math.sin(a)).toFloat(), p)
        }
        p.style = Paint.Style.FILL
    }

    /** Botão grande com um brilho passando e a seta chamando para baixo. */
    private fun link() {
        val t = tp("poppins", u * 0.066f * tam, sobreCor)
        val ls = quebrar(texto, t, min(w * 0.78f, u * 0.80f), 2)
        val larg = ls.maxOf { t.measureText(it) } + u * 0.13f
        val alt = ls.size * t.textSize * 1.18f + u * 0.066f
        val y = centro(alt + u * 0.24f) - u * 0.05f
        val z = volta(0.0, 0.45)
        c.save(); c.translate(0f, h * 0.25f * saindo); c.scale(z, z, w / 2, y)
        val r = RectF((w - larg) / 2, y - alt / 2, (w + larg) / 2, y + alt / 2)
        sombra(1.2f); p.color = cor; c.drawRoundRect(r, alt * 0.34f, alt * 0.34f, p); p.clearShadowLayer()
        // o brilho atravessa o botão de tempos em tempos
        val q = ((dt - 0.7) % 1.8 / 0.6).toFloat()
        if (dt > 0.7 && q in 0f..1f) {
            c.save(); c.clipPath(Path().apply { addRoundRect(r, alt * 0.34f, alt * 0.34f, Path.Direction.CW) })
            val x = r.left - alt + (larg + alt * 2) * q
            p.shader = LinearGradient(x - alt * 0.5f, 0f, x + alt * 0.5f, alt * 0.3f, intArrayOf(0x00FFFFFF, 0x66FFFFFF, 0x00FFFFFF), null, Shader.TileMode.CLAMP)
            c.drawRect(r, p); p.shader = null; c.restore()
        }
        ls.forEachIndexed { i, l -> c.drawText(l, (w - t.measureText(l)) / 2, r.top + u * 0.033f + t.textSize * 0.97f + i * t.textSize * 1.18f, t) }
        c.restore()
        val pulo = (0.5 + 0.5 * sin(dt * 7.0)).toFloat()
        val zs = volta(0.45, 0.35) * (1f - saindo)
        if (zs > 0.01f) {
            val sy = y + alt / 2 + u * 0.095f + u * 0.030f * pulo
            c.save(); c.scale(zs, zs, w / 2, sy)
            p.setShadowLayer(u * 0.014f, 0f, u * 0.005f, 0x99000000.toInt())
            seta(w / 2, sy, u * 0.040f, Color.WHITE, 90f)
            p.clearShadowLayer(); c.restore()
        }
    }

    /** Lower third de TV: o risco cresce, a faixa abre, o texto desliza por dentro. */
    private fun faixa() {
        val t = tp(cfg.fonte.takeIf { it != "padrao" } ?: "poppins", u * 0.068f * tam, TINTA)
        val s = if (cfg.maiusculas) texto.uppercase() else texto
        val ls = quebrar(s, t, min(w * 0.76f, u * 0.86f), 2)
        val lt = ls.maxOf { t.measureText(it) }
        val alt = ls.size * t.textSize * 1.20f + u * 0.060f
        val sub = arroba
        val as2 = if (sub.isEmpty()) 0f else u * 0.070f
        val y = centro(alt + as2) - as2 / 2
        val x0 = max(w * 0.06f, (w - lt - u * 0.12f) / 2)
        val fecha = 1f - saindo
        val risco = sai(0.0, 0.25)
        val abre = sai(0.14, 0.42) * fecha
        val r = RectF(x0, y - alt / 2, x0 + lt + u * 0.115f, y + alt / 2)
        val g = u * 0.018f
        if (sub.isNotEmpty()) {
            val desce = sai(0.42, 0.32) * fecha
            val ts = tp("inter", u * 0.036f, sobreCor)
            val r2 = RectF(x0 + g, r.bottom - as2 + as2 * desce, x0 + g + ts.measureText(sub) + u * 0.060f, r.bottom + as2 * desce)
            if (desce > 0f) { c.save(); c.clipRect(0f, r.bottom, w, h); p.color = cor; c.drawRect(r2, p); c.drawText(sub, r2.left + u * 0.030f, r2.centerY() + ts.textSize * 0.35f, ts); c.restore() }
        }
        c.save(); c.clipRect(r.left, r.top - u * 0.05f, r.left + g + (r.width() - g) * abre, r.bottom + u * 0.02f)
        p.color = Color.WHITE; c.drawRect(r, p)
        val anda = -(lt * 0.35f) * (1f - sai(0.20, 0.5))
        ls.forEachIndexed { i, l -> c.drawText(l, r.left + g + u * 0.046f + anda, r.top + u * 0.030f + t.textSize * 0.98f + i * t.textSize * 1.20f, t) }
        c.restore()
        val m = alt / 2 * risco * (if (saindo > 0.6f) (1f - saindo) / 0.4f else 1f)
        p.color = cor; c.drawRect(r.left, y - m, r.left + g, y + m, p)
    }

    /** O vídeo escurece e a frase sobe grande, uma palavra atrás da outra. */
    private fun tela() {
        val a = sai(0.0, 0.35)
        p.shader = LinearGradient(0f, 0f, 0f, h, intArrayOf(Color.argb((150 * a).toInt(), 8, 8, 12), Color.argb((225 * a).toInt(), 8, 8, 12)), null, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w, h, p); p.shader = null
        val fonte = cfg.fonte.takeIf { it != "padrao" } ?: "anton"
        val t = tp(fonte, u * 0.150f * min(1.25f, tam), Color.WHITE)
        val s = if (cfg.maiusculas) texto.uppercase() else texto
        val ls = quebrar(s, t, min(w * 0.84f, u * 1.0f), 4)
        val passo = t.textSize * 1.12f
        val alt = ls.size * passo
        val topo = h * 0.46f - alt / 2
        var k = 0
        val total = ls.sumOf { it.split(' ').size }
        for ((i, l) in ls.withIndex()) {
            var x = (w - t.measureText(l)) / 2
            val base = topo + (i + 1) * passo - passo * 0.20f
            for (palavra in l.split(' ')) {
                val e = sai(0.12 + k * 0.07, 0.42)
                c.save(); c.clipRect(0f, base - passo * 0.94f, w, base + passo * 0.22f)
                // a última palavra leva a cor do estilo
                t.color = if (k == total - 1 && total > 1) (if (cor == TINTA) 0xFFFFD60A.toInt() else if (claraCor) cor else misturar(cor, Color.WHITE, 0.22f)) else Color.WHITE
                t.alpha = (255 * (1f - saindo)).toInt()
                c.drawText(palavra, x, base + passo * 1.05f * (1f - e), t)
                c.restore()
                x += t.measureText("$palavra ")
                k++
            }
        }
        val e = sai(0.25 + total * 0.07, 0.45) * (1f - saindo)
        p.color = if (cor == TINTA) 0xFFFFD60A.toInt() else cor; c.drawRect(w / 2 - u * 0.11f * e, topo + alt + u * 0.050f, w / 2 + u * 0.11f * e, topo + alt + u * 0.061f, p)
        if (arroba.isNotEmpty()) {
            val ts = tp("inter", u * 0.050f, Color.argb((235 * e).toInt(), 255, 255, 255))
            c.drawText(arroba, (w - ts.measureText(arroba)) / 2, topo + alt + u * 0.150f, ts)
        }
    }

    /** Dois fios que se abrem do meio, com a letra fina surgindo entre eles. */
    private fun elegante() {
        val fonte = cfg.fonte.takeIf { it in setOf("playfair", "instrument", "dmserif") } ?: "playfair"
        val t = tp(fonte, u * 0.082f * min(1.3f, tam), Color.WHITE)
        val ls = quebrar(texto, t, min(w * 0.76f, u * 0.92f), 3)
        val passo = t.textSize * 1.26f
        val alt = ls.size * passo + u * 0.09f
        val y = if (cfg.posicao == "meio") h * 0.5f else centro(alt)
        // um véu discreto garante a leitura
        val v = sai(0.0, 0.6) * (1f - saindo)
        p.shader = LinearGradient(0f, y - alt * 1.3f, 0f, y + alt * 1.3f, intArrayOf(0, Color.argb((150 * v).toInt(), 0, 0, 0), Color.argb((150 * v).toInt(), 0, 0, 0), 0), floatArrayOf(0f, 0.35f, 0.65f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(0f, y - alt * 1.3f, w, y + alt * 1.3f, p); p.shader = null
        val fio = sai(0.05, 0.9) * (1f - saindo)
        val meia = min(w * 0.30f, ls.maxOf { t.measureText(it) } / 2 + u * 0.02f) * fio
        p.color = 0xFFE9D6AE.toInt(); val g = max(1f, u * 0.0028f)
        c.drawRect(w / 2 - meia, y - alt / 2 - g, w / 2 + meia, y - alt / 2, p)
        c.drawRect(w / 2 - meia, y + alt / 2, w / 2 + meia, y + alt / 2 + g, p)
        ls.forEachIndexed { i, l ->
            val e = sai(0.35 + i * 0.16, 0.7)
            t.alpha = (255 * e * (1f - saindo)).toInt()
            c.drawText(l, (w - t.measureText(l)) / 2, y - alt / 2 + u * 0.045f + (i + 1) * passo - passo * 0.27f + u * 0.028f * (1f - e), t)
        }
        if (arroba.isNotEmpty()) {
            val ts = tp("inter", u * 0.030f, Color.argb((220 * sai(0.9, 0.5) * (1f - saindo)).toInt(), 255, 255, 255)).apply { letterSpacing = 0.12f }
            c.drawText(arroba, (w - ts.measureText(arroba)) / 2, y + alt / 2 + u * 0.062f, ts)
        }
    }

    /** Papel colado com fita, escrito à mão. */
    private fun bilhete() {
        val t = tp("caveat", u * 0.115f * min(1.3f, tam), 0xFF23252C.toInt())
        val ls = quebrar(texto, t, min(w * 0.70f, u * 0.74f), 3)
        val passo = t.textSize * 1.02f
        val larg = ls.maxOf { t.measureText(it) } + u * 0.15f
        val alt = ls.size * passo + u * 0.115f
        val y = centro(alt)
        val e = volta(0.0, 0.42)
        c.save()
        c.translate(w * 0.9f * (1f - min(1f, sai(0.0, 0.38))) - w * 1.1f * saindo, 0f)
        c.rotate(-2.6f + 9f * (1f - e), w / 2, y)
        val r = RectF((w - larg) / 2, y - alt / 2, (w + larg) / 2, y + alt / 2)
        sombra(1.1f); p.color = 0xFFFBF4E3.toInt(); c.drawRoundRect(r, u * 0.010f, u * 0.010f, p); p.clearShadowLayer()
        p.color = 0x22809BC8
        var ly = r.top + u * 0.055f + passo * 0.92f
        while (ly < r.bottom - u * 0.02f) { c.drawRect(r.left + u * 0.03f, ly, r.right - u * 0.03f, ly + u * 0.003f, p); ly += passo }
        // a frase vai sendo escrita
        var letras = ((dt - 0.35) / 0.032).toInt()
        ls.forEachIndexed { i, l ->
            val n = letras.coerceIn(0, l.length); letras -= l.length
            if (n > 0) c.drawText(l.substring(0, n), (w - t.measureText(l)) / 2, r.top + u * 0.050f + passo * 0.86f + i * passo, t)
        }
        // a fita
        c.save(); c.rotate(3.5f, w / 2, r.top)
        p.color = Color.argb(200, Color.red(cor), Color.green(cor), Color.blue(cor)); c.drawRect(w / 2 - u * 0.095f, r.top - u * 0.027f, w / 2 + u * 0.095f, r.top + u * 0.023f, p)
        p.color = 0x33FFFFFF; c.drawRect(w / 2 - u * 0.095f, r.top - u * 0.027f, w / 2 + u * 0.095f, r.top - u * 0.016f, p)
        c.restore(); c.restore()
    }

    private companion object { const val TINTA = 0xFF15161A.toInt() }
}
