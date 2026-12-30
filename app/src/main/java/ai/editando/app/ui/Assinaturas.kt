package ai.editando.app.ui

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Um instante em que o estilo faz a coisa dele. */
data class Momento(val tipo: String, val de: Double, val ate: Double, val texto: String = "", val antes: String = "", val n: Int = 0)

/**
 * O que cada estilo tem que os outros não têm: não é cor nem letra, é o que o editor daquele tipo de vídeo faz.
 * Aula conta os passos, Loja mostra a etiqueta do preço, Podcast mostra a onda da voz, Cinema abre as barras…
 * Sai tudo da própria fala e dos cortes, então só aparece quando faz sentido.
 */
object Assinaturas {
    private val ORDEM = mapOf(
        "primeiro" to 1, "primeira" to 1, "primeiramente" to 1, "segundo" to 2, "segunda" to 2, "terceiro" to 3, "terceira" to 3, "quarto" to 4, "quarta" to 4, "quinto" to 5, "quinta" to 5,
        "first" to 1, "second" to 2, "third" to 3, "fourth" to 4, "fifth" to 5, "primero" to 1, "primera" to 1, "tercero" to 3, "tercera" to 3, "cuarto" to 4, "premier" to 1, "première" to 1, "deuxième" to 2, "troisième" to 3,
    )
    private val CONTA = mapOf("um" to 1, "uma" to 1, "dois" to 2, "duas" to 2, "três" to 3, "tres" to 3, "quatro" to 4, "cinco" to 5, "seis" to 6, "sete" to 7, "one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5, "uno" to 1, "dos" to 2, "cuatro" to 4)
    private val PASSO = setOf("passo", "dica", "número", "numero", "erro", "motivo", "etapa", "step", "tip", "paso", "consejo", "étape", "astuce")
    /** "um segundo", "em segundo lugar" e "segunda feira" não são o passo 2. */
    private val ANTES_NAO = setOf("um", "uma", "cada", "por", "meio", "one", "a", "un")
    private val DEPOIS_NAO = setOf("feira", "vez", "lugar", "semestre", "ano", "time", "place", "vez")

    /** Os passos falados em ordem: só vale se começar do 1 e tiver pelo menos dois. */
    fun passos(ps: List<PalavraSaida>): List<Pair<Double, Int>> {
        val out = ArrayList<Pair<Double, Int>>()
        for ((i, p) in ps.withIndex()) {
            val w = Analise.normal(p.texto)
            val ant = ps.getOrNull(i - 1)?.let { Analise.normal(it.texto) } ?: ""
            val prox = ps.getOrNull(i + 1)?.let { Analise.normal(it.texto) } ?: ""
            val n = when {
                ant in PASSO -> CONTA[w] ?: w.toIntOrNull() ?: ORDEM[w]
                w in ORDEM && ant !in ANTES_NAO && prox !in DEPOIS_NAO -> ORDEM[w]
                else -> null
            } ?: continue
            if (n == out.size + 1 && (out.isEmpty() || p.inicio - out.last().first > 1.5)) out += p.inicio to n
        }
        return if (out.size >= 2) out else emptyList()
    }

    /** Os preços e descontos falados. "De 99 por 49" mostra o antigo riscado e o novo. */
    fun precos(ps: List<PalavraSaida>): List<Momento> {
        class Achado(val i: Int, val texto: String, val preco: Boolean)
        val achados = ArrayList<Achado>()
        for ((i, p) in ps.withIndex()) {
            val bruto = p.texto.trim().trim('.', ',', '!', '?', ';', ':')
            val num = Regex("\\d[\\d.,]*").find(bruto)?.value?.trim('.', ',') ?: continue
            val ant = ps.getOrNull(i - 1)?.texto?.trim()?.lowercase() ?: ""
            val prox = ps.getOrNull(i + 1)?.let { Analise.normal(it.texto) } ?: ""
            val prox2 = ps.getOrNull(i + 2)?.let { Analise.normal(it.texto) } ?: ""
            val baixo = bruto.lowercase()
            val moeda = when {
                "r$" in baixo || ant.endsWith("r$") || prox == "reais" || prox == "real" -> "R$ "
                "us$" in baixo || "$" in baixo || prox == "dólares" || prox == "dollars" || prox == "dólar" -> if ("us$" in baixo) "US$ " else "$"
                "€" in baixo || prox == "euros" || prox == "euro" -> "€ "
                else -> ""
            }
            when {
                moeda.isNotEmpty() -> achados += Achado(i, moeda + num, true)
                "%" in bruto || (prox == "por" && prox2 == "cento") -> achados += Achado(i, "$num%", false)
            }
        }
        val out = ArrayList<Momento>()
        var k = 0
        while (k < achados.size) {
            val a = achados[k]
            val b = achados.getOrNull(k + 1)
            val deAntes = a.preco && ps.getOrNull(a.i - 1)?.let { Analise.normal(it.texto) == "de" || it.texto.trim().lowercase().endsWith("r$") && ps.getOrNull(a.i - 2)?.let { x -> Analise.normal(x.texto) == "de" } == true } == true
            val junto = b != null && b.preco && deAntes && b.i - a.i <= 5 && (a.i + 1 until b.i).any { Analise.normal(ps[it].texto) == "por" }
            val m = if (junto && b != null) Momento("preco", ps[b.i].inicio - 0.05, ps[b.i].inicio + 2.8, b.texto, a.texto) else Momento("preco", ps[a.i].inicio - 0.05, ps[a.i].inicio + 2.4, a.texto)
            if (out.isEmpty() || m.de - out.last().de > 2.6) out += m
            k += if (junto) 2 else 1
        }
        return out
    }

    private fun fortes(ps: List<PalavraSaida>, vao: Double): List<PalavraSaida> {
        val out = ArrayList<PalavraSaida>()
        for (p in ps) if (p.forte && p.inicio > 0.8 && p.inicio - (out.lastOrNull()?.inicio ?: -99.0) >= vao) out += p
        if (out.isNotEmpty()) return out
        // fala sem palavra marcante: o peso da frase costuma estar na última palavra dela
        for ((i, p) in ps.withIndex()) {
            val fecha = p.texto.trimEnd().lastOrNull() in setOf('.', '!', '?') || (ps.getOrNull(i + 1)?.inicio ?: 9e9) - p.fim > 0.45
            if (fecha && p.inicio > 0.8 && Analise.normal(p.texto).length >= 4 && p.inicio - (out.lastOrNull()?.inicio ?: -99.0) >= vao * 1.3) out += p
        }
        return out
    }

    /** Tudo o que o estilo [id] faz neste vídeo, em ordem. */
    fun momentos(id: String, frases: List<Frase>, plano: Plano): List<Momento> {
        val ps = frases.flatMap { it.palavras }
        val dur = plano.duracaoSaida
        return when (id) {
            "aula" -> passos(ps).let { l -> l.mapIndexed { i, (t, n) -> Momento("passo", t - 0.05, min(l.getOrNull(i + 1)?.first ?: dur, t + 3.6) - 0.05, n = n, texto = "${l.size}") } }
            "loja" -> precos(ps)
            "publicitario" -> precos(ps) + ArrayList<Momento>().apply {
                // a cor da marca atravessa a tela em cima de alguns cortes
                for (t in Transicoes.emendas(plano, 0.5)) if (t > 2.5 && t < dur - 3 && t - (lastOrNull()?.de ?: -99.0) >= 9.0) add(Momento("painel", t - 0.22, t + 0.26))
            }
            "treino" -> fortes(ps, 5.0).map { Momento("risco", it.inicio - 0.03, it.inicio + 0.36) }
            "zoeira" -> fortes(ps, 6.0).map { Momento("linhas", it.inicio - 0.02, it.inicio + 0.55) }
            "cartaz" -> fortes(ps, 4.5).map { Momento("apaga", it.inicio - 0.06, max(it.fim, it.inicio + 0.45)) }
            else -> emptyList()
        }.filter { it.de < dur && it.ate - it.de > 0.1 }.map { it.copy(de = max(0.0, it.de)) }.sortedBy { it.de }
    }

    /** O som que cada momento pede. */
    fun som(m: Momento): String = when (m.tipo) {
        "passo" -> "pop-large-in"
        "preco" -> if (m.antes.isNotEmpty()) "money-register" else "money-coin-drop"
        "painel" -> "whoosh-medium-medium"
        "risco" -> "whoosh-fast-hard"
        else -> ""
    }

    fun volta(x: Float): Float { val v = x.coerceIn(0f, 1f) - 1f; return 1f + 2.4f * v * v * v + 1.4f * v * v }
    fun sai(x: Float): Float { val v = 1f - x.coerceIn(0f, 1f); return 1f - v * v * v }
}

/** Desenha a assinatura de um estilo. */
class DesenhoAssinatura(
    val id: String, private val w: Int, private val h: Int, private val u: Float, private val area: RectF,
    frases: List<Frase>, private val plano: Plano, private val cor: Int, private val leve: Boolean,
) {
    private val momentos = Assinaturas.momentos(id, frases, plano)
    private val falas = frases.map { it.inicio to it.fim }
    private val dur = plano.duracaoSaida
    private val lw = w.toFloat()
    private val lh = h.toFloat()
    private val data: String by lazy {
        val l = Locale(ai.editando.app.Idioma.atual)
        java.text.SimpleDateFormat(android.text.format.DateFormat.getBestDateTimePattern(l, "dMMMM") ?: "d MMMM", l).format(java.util.Date())
    }

    /** O que está acontecendo em [t]: muda quando o quadro precisa ser desenhado de novo ("" = nada na tela). */
    fun passo(t: Double): String {
        val fps = if (leve) 10 else 24
        val ativo = momentos.any { t >= it.de && t < it.ate }
        val q = (t * fps).toLong()
        return when {
            ativo -> "a$q"
            id == "podcast" -> "a${(t * (if (leve) 6 else 14)).toLong()}"
            id == "jogo" -> "j${(t / dur.coerceAtLeast(0.1) * 200).toInt()}"
            id == "cinematografico" && (t < 1.1 || t > dur - 0.9) -> "a$q"
            id == "historia" && (t < 0.9 || t > dur - 0.8) -> "a$q"
            id == "clean" && t > dur - 0.6 -> "a$q"
            id == "luxo" -> if (t < 1.7 || t > dur - 0.8) "a$q" else "fixo"
            id == "vlog" && t in 0.2..4.2 -> "a$q"
            else -> ""
        }
    }

    /** [ocupado]: o título está na tela, então nada vai na parte de cima. [final]: a chamada está embaixo. */
    fun desenhar(c: Canvas, t: Double, barra: Float, ocupado: Boolean, final: Boolean = false) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val fimEm = dur - t
        when (id) {
            "cinematografico" -> {
                // as barras abrem no começo e fecham no fim, como cortina de cinema
                val abre = if (t < 1.1) 1f - Assinaturas.sai((t / 1.1).toFloat()) else 0f
                val fecha = if (fimEm < 0.9) (1.0 - fimEm / 0.9).toFloat().let { it * it } else 0f
                val b = barra + (lh * 0.20f) * abre + (lh * 0.5f - barra) * fecha
                if (b > barra + 1f) { p.color = Color.BLACK; c.drawRect(0f, 0f, lw, b, p); c.drawRect(0f, lh - b, lw, lh, p) }
            }
            "historia" -> escurecer(c, p, max(if (t < 0.9) 0.55f * (1f - (t / 0.9).toFloat()) else 0f, if (fimEm < 0.8) (1.0 - fimEm / 0.8).toFloat() else 0f), Color.BLACK)
            "clean" -> escurecer(c, p, if (fimEm < 0.6) (1.0 - fimEm / 0.6).toFloat() * 0.92f else 0f, Color.WHITE)
            "luxo" -> filete(c, p, t, fimEm)
            "podcast" -> if (!final) onda(c, p, t)
            "jogo" -> placar(c, p, t, ocupado)
            "vlog" -> if (!ocupado && t in 0.2..4.2) dataAMao(c, p, t - 0.2)
        }
        for (m in momentos) if (t >= m.de && t < m.ate) {
            val d = t - m.de
            val e = (d / (m.ate - m.de)).toFloat()
            when (m.tipo) {
                "passo" -> if (!ocupado) passoDaAula(c, p, m, d, m.ate - t, barra)
                "preco" -> etiqueta(c, p, m, d, m.ate - t, if (final) 0.32f else 0.385f)
                "painel" -> painel(c, p, e)
                "risco" -> risco(c, p, e)
                "linhas" -> EfeitosVisuais.desenhar(c, "velocidade", w, h, u, barra, t, 0.85f * min(1f, (1f - e) * 2.5f))
                "apaga" -> escurecer(c, p, 0.46f * min(1f, (d / 0.08).toFloat()) * min(1f, ((m.ate - t) / 0.18).toFloat()), Color.BLACK)
            }
        }
    }

    private fun escurecer(c: Canvas, p: Paint, a: Float, tom: Int) {
        if (a <= 0.01f) return
        p.shader = null
        p.color = Color.argb((a.coerceIn(0f, 1f) * 255).toInt(), Color.red(tom), Color.green(tom), Color.blue(tom))
        c.drawRect(0f, 0f, lw, lh, p)
    }

    /** Um fio dourado se desenha em volta da tela e fica. */
    private fun filete(c: Canvas, p: Paint, t: Double, fimEm: Double) {
        val e = Assinaturas.sai((t / 1.6).toFloat())
        val a = min(1f, (fimEm / 0.7).toFloat()).coerceAtLeast(0f)
        val m = u * 0.052f
        p.style = Paint.Style.STROKE; p.strokeWidth = max(1.5f, u * 0.0032f); p.strokeCap = Paint.Cap.ROUND
        p.color = Color.argb((215 * a).toInt(), 0xE9, 0xD6, 0xAE)
        // cresce do meio de cada lado para os cantos
        val cx = lw / 2; val cy = lh / 2
        val mx = (cx - m) * e; val my = (cy - m) * e
        c.drawLine(cx - mx, m, cx + mx, m, p); c.drawLine(cx - mx, lh - m, cx + mx, lh - m, p)
        c.drawLine(m, cy - my, m, cy + my, p); c.drawLine(lw - m, cy - my, lw - m, cy + my, p)
    }

    /** A onda da voz: mexe quando a pessoa fala e deita no silêncio. */
    private fun onda(c: Canvas, p: Paint, t: Double) {
        fun fala(x: Double): Float {
            val (a, b) = falas.lastOrNull { x >= it.first - 0.12 } ?: return 0f
            return min(1f, ((x - a + 0.12) / 0.15).toFloat()) * (1f - min(1f, max(0f, ((x - b) / 0.22).toFloat())))
        }
        val n = 34
        val larg = u * 0.0072f
        val passo = u * 0.0155f
        val y = lh * 0.862f
        val x0 = lw / 2 - passo * (n - 1) / 2
        p.strokeCap = Paint.Cap.ROUND; p.strokeWidth = larg
        p.setShadowLayer(u * 0.008f, 0f, u * 0.002f, 0x66000000)
        for (i in 0 until n) {
            // o som anda da direita para a esquerda, como num gravador
            val q = t - (n - 1 - i) * 0.035
            val v = fala(q)
            val r = abs(sin(q * 11.3) * 0.55 + sin(q * 23.7 + 1.3) * 0.3 + sin(q * 41.1 + 0.6) * 0.15).toFloat()
            val borda = sin(Math.PI * (i + 1) / (n + 1)).toFloat()
            val alt = u * 0.004f + u * 0.034f * v * (0.18f + 0.82f * r) * (0.45f + 0.55f * borda)
            p.color = if (i > n - 6) cor else Color.argb(225, 255, 255, 255)
            c.drawLine(x0 + i * passo, y - alt, x0 + i * passo, y + alt, p)
        }
        p.clearShadowLayer()
    }

    /** A barra de vida do jogo, que enche conforme o vídeo anda, e os cantos da mira. */
    private fun placar(c: Canvas, p: Paint, t: Double, ocupado: Boolean) {
        val limao = 0xFFD7FF3A.toInt()
        val janela = area.height() < lh - 2f
        val m = if (janela) u * 0.03f else u * 0.05f
        val r = RectF(m, area.top + if (janela) m else lh * 0.10f, lw - m, area.bottom - if (janela) m else lh * 0.12f)
        if (janela || !ocupado) {
            p.style = Paint.Style.STROKE; p.strokeWidth = u * 0.008f; p.color = limao; p.strokeCap = Paint.Cap.SQUARE
            val a = u * 0.06f
            for ((x, y, dx, dy) in listOf(listOf(r.left, r.top, 1f, 1f), listOf(r.right, r.top, -1f, 1f), listOf(r.left, r.bottom, 1f, -1f), listOf(r.right, r.bottom, -1f, -1f))) {
                c.drawLine(x, y, x + a * dx, y, p); c.drawLine(x, y, x, y + a * dy, p)
            }
        }
        p.style = Paint.Style.FILL
        val n = 14
        val larg = lw * 0.62f
        val x0 = (lw - larg) / 2
        val y = lh * 0.052f
        val alt = u * 0.020f
        val vao = u * 0.007f
        val cada = (larg - vao * (n - 1)) / n
        val cheio = (t / dur.coerceAtLeast(0.1)).toFloat() * n
        p.color = 0x99000000.toInt()
        c.drawRoundRect(RectF(x0 - vao * 1.6f, y - vao * 1.6f, x0 + larg + vao * 1.6f, y + alt + vao * 1.6f), vao, vao, p)
        for (i in 0 until n) {
            val x = x0 + i * (cada + vao)
            p.color = 0x40FFFFFF
            c.drawRect(x, y, x + cada, y + alt, p)
            val f = (cheio - i).coerceIn(0f, 1f)
            if (f > 0f) { p.color = limao; c.drawRect(x, y, x + cada * f, y + alt, p) }
        }
    }

    private fun letra(id: String, reserva: Typeface = Typeface.create("sans-serif-black", Typeface.BOLD)) = FontesLegenda.tipo(id) ?: reserva

    /** A data escrita à mão, com um risco embaixo, como em álbum de viagem. */
    private fun dataAMao(c: Canvas, p: Paint, d: Double) {
        val a = min(1f, ((4.0 - d) / 0.35).toFloat()).coerceAtLeast(0f)
        p.typeface = letra("caveat", Typeface.create("cursive", Typeface.BOLD))
        p.textSize = u * 0.105f
        p.color = Color.argb((255 * a).toInt(), 255, 255, 255)
        p.setShadowLayer(u * 0.014f, 0f, u * 0.004f, Color.argb((150 * a).toInt(), 0, 0, 0))
        val x = lw * 0.075f
        val y = lh * 0.145f
        val n = (d / 0.05).toInt() + 1
        c.save(); c.rotate(-3f, x, y)
        c.drawText(data.take(n), x, y, p)
        val risca = Assinaturas.sai(((d - 0.05 * data.length) / 0.45).toFloat())
        if (risca > 0f) {
            val l = p.measureText(data) * risca
            p.style = Paint.Style.STROKE; p.strokeWidth = u * 0.007f; p.strokeCap = Paint.Cap.ROUND
            val k = Path()
            k.moveTo(x, y + u * 0.030f)
            k.quadTo(x + l * 0.5f, y + u * 0.018f, x + l, y + u * 0.034f)
            c.drawPath(k, p)
        }
        c.restore()
        p.clearShadowLayer()
    }

    /** O número do passo entra num círculo, com as bolinhas dizendo em qual passo está. */
    private fun passoDaAula(c: Canvas, p: Paint, m: Momento, d: Double, falta: Double, barra: Float) {
        val z = Assinaturas.volta((d / 0.34).toFloat()) * min(1f, (falta / 0.18).toFloat()).coerceAtLeast(0f)
        if (z <= 0.02f) return
        val total = m.texto.toIntOrNull() ?: 0
        val r = u * 0.088f
        // no canto, para não cobrir o rosto
        val cx = lw * 0.055f + r
        val cy = lh * 0.095f + barra + r
        c.save(); c.scale(z, z, cx, cy)
        p.color = 0x55000000; c.drawCircle(cx, cy + u * 0.010f, r * 1.03f, p)
        p.color = 0xFFFFD60A.toInt(); c.drawCircle(cx, cy, r, p)
        p.color = 0xFF15161A.toInt(); p.typeface = letra("poppins"); p.textSize = r * 1.22f; p.textAlign = Paint.Align.CENTER
        c.drawText("${m.n}", cx, cy + r * 0.43f, p)
        p.textAlign = Paint.Align.LEFT
        if (total in 2..7) {
            val passo = min(u * 0.040f, r * 2f / total)
            val y = cy + r + u * 0.040f
            val alt = u * 0.0105f
            val meia = passo * (total - 1) / 2
            p.color = 0x99000000.toInt()
            c.drawRoundRect(RectF(cx - meia - u * 0.032f, y - u * 0.022f, cx + meia + u * 0.032f, y + u * 0.022f), u * 0.022f, u * 0.022f, p)
            for (i in 0 until total) { p.color = if (i < m.n) 0xFFFFD60A.toInt() else 0x88FFFFFF.toInt(); c.drawCircle(cx - meia + i * passo, y, alt, p) }
        }
        c.restore()
    }

    /** A etiqueta do preço cai pendurada num fio, balança e assenta. */
    private fun etiqueta(c: Canvas, p: Paint, m: Momento, d: Double, falta: Double, onde: Float) {
        val some = min(1f, (falta / 0.2).toFloat()).coerceAtLeast(0f)
        val desce = Assinaturas.volta((d / 0.42).toFloat())
        val giro = (9.0 * Math.exp(-d * 2.6) * sin(d * 11)).toFloat() - 3f
        val tam = u * 0.105f
        p.typeface = letra("anton"); p.textSize = tam
        val larg = p.measureText(m.texto)
        val velho = m.antes.isNotEmpty()
        val meia = larg / 2 + tam * 0.42f
        val alt = tam * (if (velho) 1.95f else 1.42f)
        // pendurada de um lado, na altura do peito: não cobre o rosto nem a legenda
        val cx = lw - meia - u * 0.075f
        val topo = lh * onde
        val y = -alt + (topo + alt) * desce - (topo + alt * 1.4f) * (1f - some) * (1f - some)
        c.save(); c.rotate(giro * 0.45f, cx, y - topo)
        // fio
        p.color = 0xDDFFFFFF.toInt(); p.strokeWidth = u * 0.005f
        c.drawLine(cx, y - topo * 1.4f, cx, y + tam * 0.16f, p)
        val r = RectF(cx - meia, y, cx + meia, y + alt)
        val forma = Path().apply {
            val k = tam * 0.34f
            moveTo(r.left + k, r.top); lineTo(r.right - k, r.top); lineTo(r.right, r.top + k); lineTo(r.right, r.bottom - tam * 0.12f)
            quadTo(r.right, r.bottom, r.right - tam * 0.12f, r.bottom); lineTo(r.left + tam * 0.12f, r.bottom); quadTo(r.left, r.bottom, r.left, r.bottom - tam * 0.12f); lineTo(r.left, r.top + k); close()
        }
        p.setShadowLayer(u * 0.022f, 0f, u * 0.010f, 0x77000000)
        p.color = 0xFFFFD60A.toInt(); c.drawPath(forma, p)
        p.clearShadowLayer()
        p.color = 0xFF15161A.toInt(); c.drawCircle(cx, y + tam * 0.17f, tam * 0.075f, p)
        if (velho) {
            p.textSize = tam * 0.50f; p.typeface = letra("poppins")
            val lv = p.measureText(m.antes)
            c.drawText(m.antes, cx - lv / 2, y + tam * 0.74f, p)
            // o preço velho é riscado na hora
            val q = Assinaturas.sai(((d - 0.35) / 0.25).toFloat())
            if (q > 0f) { p.color = 0xFFE5383B.toInt(); p.strokeWidth = tam * 0.075f; p.strokeCap = Paint.Cap.ROUND; c.drawLine(cx - lv * 0.56f, y + tam * 0.62f, cx - lv * 0.56f + lv * 1.12f * q, y + tam * 0.54f, p) }
            p.color = 0xFF15161A.toInt(); p.typeface = letra("anton"); p.textSize = tam
        }
        c.drawText(m.texto, cx - larg / 2, r.bottom - tam * 0.20f, p)
        c.restore()
    }

    /** Duas faixas na cor do estilo atravessam a tela e escondem o corte. */
    private fun painel(c: Canvas, p: Paint, e: Float) {
        val torto = lh * 0.16f
        val larg = lw * 1.25f + torto
        fun faixa(atraso: Float, tinta: Int) {
            val x = -larg - torto + (lw + larg + torto * 2) * ((e - atraso) / (1f - 0.12f)).coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }
            val k = Path().apply { moveTo(x + torto, 0f); lineTo(x + larg + torto, 0f); lineTo(x + larg, lh); lineTo(x, lh); close() }
            p.color = tinta; c.drawPath(k, p)
        }
        faixa(0f, Color.WHITE); faixa(0.07f, cor)
    }

    /** Riscos vermelhos cortam os cantos: o meio fica livre para a pessoa. */
    private fun risco(c: Canvas, p: Paint, e: Float) {
        val s = Assinaturas.sai(e / 0.45f)
        val a = 1f - ((e - 0.5f) / 0.5f).coerceIn(0f, 1f)
        fun faixa(x0: Float, y0: Float, x1: Float, y1: Float, g: Float, tinta: Int) {
            p.style = Paint.Style.STROKE; p.strokeWidth = g; p.strokeCap = Paint.Cap.BUTT
            p.color = Color.argb((255 * a).toInt(), Color.red(tinta), Color.green(tinta), Color.blue(tinta))
            c.drawLine(x0, y0, x0 + (x1 - x0) * s, y0 + (y1 - y0) * s, p)
        }
        val v = 0xFFE5262B.toInt()
        faixa(lw * 1.05f, lh * 0.10f, lw * 0.42f, -lh * 0.06f, u * 0.075f, v)
        faixa(lw * 1.05f, lh * 0.155f, lw * 0.30f, -lh * 0.035f, u * 0.018f, Color.WHITE)
        faixa(-lw * 0.05f, lh * 0.90f, lw * 0.58f, lh * 1.06f, u * 0.075f, v)
        faixa(-lw * 0.05f, lh * 0.845f, lw * 0.70f, lh * 1.035f, u * 0.018f, Color.WHITE)
    }
}
