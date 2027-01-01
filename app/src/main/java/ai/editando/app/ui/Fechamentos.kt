package ai.editando.app.ui

import ai.editando.app.Whisper
import ai.editando.app.tr
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Como o vídeo termina: escurece, clareia, fecha como cortina, apaga como TV…
 *
 * Nada disso entra escondido: o que está escolhido aparece na aba "Final do vídeo", e o padrão é não ter efeito.
 * A prévia e a exportação desenham com este mesmo código.
 */
object Fechamentos {
    val TODOS = listOf(
        Escolha("nenhum", tr("Sem efeito"), tr("O vídeo acaba na hora, sem nada por cima.")),
        Escolha("preto", tr("Escurecer"), tr("A imagem vai apagando até ficar preta. O final clássico, combina com tudo.")),
        Escolha("branco", tr("Luz branca"), tr("Uma luz branca cresce e toma a tela.")),
        Escolha("flash", tr("Flash de foto"), tr("Um clarão rápido, a imagem volta e apaga.")),
        Escolha("luz", tr("Luz quente"), tr("Uma luz alaranjada entra pelo canto e estoura a imagem, como filme antigo.")),
        Escolha("cortina", tr("Barras de cinema"), tr("Duas barras fecham de cima e de baixo, como no cinema.")),
        Escolha("lados", tr("Porta"), tr("A tela fecha pelos dois lados, como uma porta.")),
        Escolha("circulo", tr("Círculo"), tr("A tela vira um círculo que para em você e depois fecha, como em desenho animado.")),
        Escolha("olho", tr("Olho fechando"), tr("A imagem pisca e fecha, como quem pega no sono.")),
        Escolha("tv", tr("TV desligando"), tr("A imagem vira uma linha de luz e some, como TV antiga.")),
        Escolha("persiana", tr("Persiana"), tr("Várias faixas fecham uma atrás da outra.")),
        Escolha("faixas", tr("Faixas coloridas"), tr("Faixas inclinadas atravessam a tela e cobrem tudo.")),
        Escolha("quadradinhos", tr("Quadradinhos"), tr("Quadrados vão aparecendo até cobrir a tela.")),
        Escolha("cor", tr("Cor da marca"), tr("A tela vai para a cor que você escolher, como a da sua marca.")),
    )
    /** Por quantos segundos a tela fica coberta antes do vídeo acabar, no mínimo. */
    private const val COBERTA = 0.16
    /** Os que usam a cor escolhida pela pessoa. */
    val COM_COR = setOf("cor", "cortina", "lados", "circulo", "persiana", "faixas", "quadradinhos")
    /** Os que podem parar no meio do caminho (não cobrir tudo). */
    val COM_FORCA = setOf("preto", "branco", "cor")

    /** O som de cada um: qual, em que parte do efeito ele bate (0 a 1) e o volume. Os suaves ficam calados de propósito. */
    private val SONS = mapOf(
        "flash" to Triple("mechanical-shutter-heavy", 0.10, 0.8f),
        "luz" to Triple("shimmer-short-soft", 0.30, 0.5f),
        "lados" to Triple("whoosh-medium-soft", 0.45, 0.6f),
        "circulo" to Triple("swish-medium", 0.88, 0.6f),
        "tv" to Triple("bass-sub-drop-short", 0.42, 0.7f),
        "persiana" to Triple("swipe-medium-firm", 0.25, 0.6f),
        "faixas" to Triple("whoosh-medium-medium", 0.45, 0.7f),
        "quadradinhos" to Triple("digital-blip-clear", 0.20, 0.5f),
    )

    fun temSom(id: String) = id in SONS

    /** O final que é a cara do estilo, com a duração dele. Os outros estilos acabam sem efeito. */
    fun doEstilo(estilo: String): Pair<String, Float>? = when (estilo) {
        "cinematografico" -> "cortina" to 0.9f
        "historia" -> "preto" to 0.8f
        else -> null
    }

    /** Quando o efeito começa, quando a tela já está coberta e quando o vídeo acaba. */
    class Tempo(val de: Double, val cheio: Double, val fim: Double) {
        /** De 0 (ainda não começou) a 1 (coberta). */
        fun parte(t: Double): Float = ((t - de) / (cheio - de)).coerceIn(0.0, 1.0).toFloat()
        /** O volume da voz e da música: 1 antes do efeito, 0 quando a tela fica coberta. */
        fun ganho(t: Double): Float = parte(t).let { if (it <= 0f) 1f else if (it >= 1f) 0f else cos(it * PI / 2).toFloat() }
    }

    /** Cabe sempre no vídeo: nunca passa de 60% dele. Em vídeo curtinho demais não entra. */
    fun tempo(duracao: Float, segura: Float, dur: Double): Tempo? {
        if (dur < 0.8) return null
        val cabe = dur * 0.6
        // o último quadro sai um pouco antes do fim (a gravação do celular perde alguns quadros nos cortes): a tela já tem de estar coberta nele
        val s = min(segura.toDouble(), cabe * 0.4).coerceAtLeast(COBERTA)
        val d = min(duracao.toDouble(), cabe - s).coerceAtLeast(0.1)
        return Tempo(dur - s - d, dur - s, dur)
    }

    fun tempo(pr: Projeto, dur: Double): Tempo? = if (pr.fechamento == "nenhum") null else tempo(pr.duracaoFechamento, pr.seguraFechamento, dur)

    fun cor(pr: Projeto): Int = CoresTitulo.fundo(pr.corFechamento)

    /** O som do efeito com a hora em que ele bate, ou nulo. */
    fun som(pr: Projeto, dur: Double): Triple<String, Double, Float>? {
        if (!pr.efeitoSomFechamento) return null
        val t = tempo(pr, dur) ?: return null
        val (som, onde, vol) = SONS[pr.fechamento] ?: return null
        return Triple(som, t.de + (t.cheio - t.de) * onde, vol)
    }

    // ------------------------------------------------------------------ depois da última palavra

    /**
     * O corte das pausas deixa o vídeo acabar colado na última palavra, e o efeito cairia em cima dela.
     * Aqui o último pedaço fica um pouco mais comprido, com o que a pessoa gravou depois de falar.
     * Nunca entra em outra fala, nem no que a pessoa tirou do vídeo. Se não sobrou gravação, fica como está.
     */
    fun esticar(plano: Plano, ficam: List<Whisper.Palavra>, todas: List<Whisper.Palavra>, fimDoVideo: Double, tirados: List<Double>, tempo: Double): Plano {
        val x = plano.trechos.lastOrNull() ?: return plano
        val v = plano.vel(plano.trechos.size - 1)
        val ultima = ficam.filter { !it.aMao && (it.inicio + it.fim) / 2 in x.inicio..x.fim }.maxOfOrNull { it.fim } ?: return plano
        val alvo = ultima + 0.10 + tempo * v
        var limite = fimDoVideo
        todas.filter { !it.aMao && it.inicio >= x.fim - 0.02 }.minOfOrNull { it.inicio }?.let { limite = min(limite, it - 0.05) }
        tirados.filter { it >= x.fim - 0.05 }.minOrNull()?.let { limite = min(limite, it) }
        val novo = min(alvo, limite)
        if (novo <= x.fim + 0.04) return plano
        return Plano(plano.trechos.dropLast(1) + x.copy(fim = novo), plano.velocidade, plano.midias, plano.abertura)
    }

    fun comFolga(plano: Plano, ficam: List<Whisper.Palavra>, todas: List<Whisper.Palavra>, duracao: Double, pr: Projeto): Plano {
        if (pr.fechamento == "nenhum" || !pr.esperaFechamento) return plano
        val m = plano.midias.getOrNull(plano.trechos.lastOrNull()?.midia ?: -1)
        if (m?.foto == true) return plano
        val fim = if (m != null) m.offset + m.fim else duracao
        return esticar(plano, ficam, todas, fim, pr.partes.filter { it.tipo == Parte.TIRAR }.map { it.de }, (pr.duracaoFechamento + max(COBERTA.toFloat(), pr.seguraFechamento)).toDouble())
    }

    /** A câmera chega perto enquanto o vídeo fecha, somando com o zoom que já existe. */
    fun camera(pr: Projeto, plano: Plano, aspecto: Float, base: CameraVideo?, quadro: (Double) -> QuadroVideo): CameraVideo? {
        if (!pr.cameraFechamento) return base
        val tempo = tempo(pr, plano.duracaoSaida) ?: return base
        fun chegar(v: FloatArray, t: Double, a: Float): FloatArray {
            val k = tempo.parte(t)
            if (k <= 0f) return v
            val z = 1f + 0.18f * k * k * (3f - 2f * k)
            return floatArrayOf(v[0] * z, v[1] * z, v[2] * z - (if (a < 1.2f) (z - 1f) * 0.30f else 0f), v[3])
        }
        // com sobras em volta, só o vídeo do meio chega perto
        return CameraVideo(aspecto, dentro = { t ->
            val v = base?.dentro?.invoke(t) ?: CAMERA_PARADA
            quadro(t).let { if (it.naJanela) chegar(v, t, it.aspecto) else v }
        }) { t ->
            val v = base?.em?.invoke(t) ?: CAMERA_PARADA
            if (quadro(t).naJanela) v else chegar(v, t, aspecto)
        }
    }

    // ------------------------------------------------------------------ desenho

    private fun macio(x: Float): Float = x.coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }
    private fun entre(k: Float, a: Float, b: Float): Float = ((k - a) / (b - a)).coerceIn(0f, 1f)
    private fun comAlfa(cor: Int, a: Float) = Color.argb((a.coerceIn(0f, 1f) * 255).toInt(), Color.red(cor), Color.green(cor), Color.blue(cor))

    /** Desenha o efeito [id] na parte [k] (0 a 1) do caminho. Em 1 a tela está coberta, menos quando a [forca] é menor que 1. */
    fun desenhar(c: Canvas, w: Int, h: Int, u: Float, id: String, k: Float, cor: Int, forca: Float = 1f) {
        if (k <= 0f || id == "nenhum") return
        val lw = w.toFloat()
        val lh = h.toFloat()
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        fun cobrir(tinta: Int, a: Float) { if (a > 0.004f) { p.shader = null; p.color = comAlfa(tinta, a); c.drawRect(0f, 0f, lw, lh, p) } }
        when (id) {
            "preto" -> cobrir(Color.BLACK, macio(k) * forca)
            "branco" -> cobrir(Color.WHITE, macio(k) * forca)
            "cor" -> cobrir(cor, macio(k) * forca)
            "flash" -> {
                // o clarão sobe num instante, a imagem volta e só então apaga
                cobrir(Color.BLACK, macio(entre(k, 0.42f, 1f)))
                cobrir(Color.WHITE, if (k < 0.10f) k / 0.10f else (1f - entre(k, 0.10f, 0.52f)).let { it * it })
            }
            "luz" -> luzQuente(c, p, lw, lh, k).also { cobrir(0xFFFFF3DC.toInt(), macio(entre(k, 0.38f, 1f))) }
            "cortina" -> {
                val y = lh / 2 * macio(k) + if (k >= 1f) 1f else 0f
                p.color = cor
                c.drawRect(0f, 0f, lw, y, p); c.drawRect(0f, lh - y, lw, lh, p)
            }
            "lados" -> {
                val x = lw / 2 * macio(k) + if (k >= 1f) 1f else 0f
                p.color = cor
                c.drawRect(0f, 0f, x, lh, p); c.drawRect(lw - x, 0f, lw, lh, p)
            }
            "circulo" -> circulo(c, p, lw, lh, u, k, cor)
            "olho" -> olho(c, p, lw, lh, k)
            "tv" -> tv(c, p, lw, lh, u, k)
            "persiana" -> {
                val n = 9
                val alt = lh / n
                p.color = cor
                for (i in 0 until n) {
                    val e = macio(entre(k, i * 0.05f, i * 0.05f + 0.60f))
                    if (e > 0f) c.drawRect(0f, i * alt, lw, i * alt + alt * e + (if (e >= 1f) 1f else 0f), p)
                }
            }
            "faixas" -> faixas(c, p, lw, lh, k, cor)
            "quadradinhos" -> quadradinhos(c, lw, lh, k, cor)
        }
    }

    private fun luzQuente(c: Canvas, p: Paint, lw: Float, lh: Float, k: Float) {
        val e = macio(entre(k, 0f, 0.75f))
        fun mancha(x: Float, y: Float, raio: Float, dentro: Int, a: Float) {
            p.shader = RadialGradient(x, y, max(1f, raio), intArrayOf(comAlfa(dentro, a), comAlfa(dentro, a * 0.55f), comAlfa(dentro, 0f)), floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, lw, lh, p)
        }
        mancha(lw * (1.15f - 0.45f * e), lh * 0.22f, lh * (0.30f + 0.75f * e), 0xFFFF6A1F.toInt(), 0.85f * min(1f, e * 1.8f))
        mancha(lw * (1.05f - 0.50f * e), lh * 0.30f, lh * (0.14f + 0.62f * e), 0xFFFFC46B.toInt(), min(1f, e * 1.5f))
        mancha(-lw * 0.10f, lh * (0.95f - 0.15f * e), lh * (0.10f + 0.45f * e), 0xFFFF3D5A.toInt(), 0.55f * e)
        p.shader = null
    }

    private fun circulo(c: Canvas, p: Paint, lw: Float, lh: Float, u: Float, k: Float, cor: Int) {
        // o centro fica um pouco acima do meio, onde o rosto costuma estar
        val cx = lw / 2
        val cy = lh * 0.34f
        val cheio = hypot(cx, lh - cy) * 1.02f
        val parada = u * 0.30f
        // fecha até o rosto, segura um instante e some
        val r = if (k < 0.55f) cheio + (parada - cheio) * macio(k / 0.55f)
        else if (k < 0.78f) parada * (1f + 0.06f * kotlin.math.sin(entre(k, 0.55f, 0.78f) * PI).toFloat())
        else parada * (1f - macio(entre(k, 0.78f, 1f)))
        p.color = cor
        if (r < 1f) { c.drawRect(0f, 0f, lw, lh, p); return }
        c.drawPath(Path().apply { fillType = Path.FillType.EVEN_ODD; addRect(0f, 0f, lw, lh, Path.Direction.CW); addCircle(cx, cy, r, Path.Direction.CW) }, p)
    }

    private fun olho(c: Canvas, p: Paint, lw: Float, lh: Float, k: Float) {
        // pisca uma vez, abre um pouco e fecha de vez
        val aberto = when {
            k < 0.30f -> 1f - 0.72f * macio(k / 0.30f)
            k < 0.50f -> 0.28f + 0.42f * macio(entre(k, 0.30f, 0.50f))
            else -> 0.70f * (1f - macio(entre(k, 0.50f, 1f)))
        }
        if (aberto <= 0.005f) { p.color = Color.BLACK; c.drawRect(0f, 0f, lw, lh, p); return }
        // a borda da pálpebra é macia: várias camadas, cada uma um pouco mais fechada
        val n = 6
        for (i in 0 until n) {
            val meia = lh * 1.75f * aberto * (1f + 0.05f * (n - 1 - i)) + lh * 0.012f * (n - 1 - i) * min(1f, aberto * 6f)
            p.color = if (i == n - 1 && aberto < 0.03f) Color.BLACK else Color.argb(if (i == 0) 255 else 92, 0, 0, 0)
            c.drawPath(
                Path().apply {
                    fillType = Path.FillType.EVEN_ODD
                    addRect(0f, 0f, lw, lh, Path.Direction.CW)
                    moveTo(-lw * 0.35f, lh / 2)
                    quadTo(lw / 2, lh / 2 - meia, lw * 1.35f, lh / 2)
                    quadTo(lw / 2, lh / 2 + meia, -lw * 0.35f, lh / 2)
                    close()
                },
                p,
            )
        }
        // e a imagem vai ficando mais escura junto
        p.color = comAlfa(Color.BLACK, 0.55f * macio(k))
        c.drawRect(0f, 0f, lw, lh, p)
    }

    private fun tv(c: Canvas, p: Paint, lw: Float, lh: Float, u: Float, k: Float) {
        val linha = u * 0.007f
        val achata = entre(k, 0f, 0.42f).let { it * it * it }
        val meia = max(linha, lh / 2 * (1f - achata))
        // a imagem estoura de luz enquanto achata
        p.color = comAlfa(Color.WHITE, macio(entre(k, 0.10f, 0.42f)))
        c.drawRect(0f, lh / 2 - meia, lw, lh / 2 + meia, p)
        p.color = Color.BLACK
        c.drawRect(0f, 0f, lw, lh / 2 - meia, p); c.drawRect(0f, lh / 2 + meia, lw, lh, p)
        if (k < 0.42f) return
        // a linha encolhe até virar um ponto, que se apaga
        val encolhe = macio(entre(k, 0.44f, 0.80f))
        val larg = lw / 2 * (1f - encolhe) + linha * 1.6f
        val brilho = 1f - macio(entre(k, 0.80f, 0.98f))
        p.color = Color.BLACK
        c.drawRect(0f, 0f, lw, lh, p)
        if (brilho <= 0.01f) return
        for ((grossura, a) in listOf(7f to 0.10f, 4f to 0.18f, 2.2f to 0.35f, 1f to 1f)) {
            p.color = comAlfa(if (grossura > 1f) 0xFFBFD9FF.toInt() else Color.WHITE, a * brilho)
            val g = linha * grossura
            c.drawRoundRect(RectF(lw / 2 - larg - g * 0.4f, lh / 2 - g, lw / 2 + larg + g * 0.4f, lh / 2 + g), g, g, p)
        }
    }

    private fun faixas(c: Canvas, p: Paint, lw: Float, lh: Float, k: Float, cor: Int) {
        val torto = lh * 0.16f
        fun meio(a: Int, b: Int, x: Float) = Color.rgb((Color.red(a) + (Color.red(b) - Color.red(a)) * x).toInt(), (Color.green(a) + (Color.green(b) - Color.green(a)) * x).toInt(), (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * x).toInt())
        // no preto as faixas da frente ficam cinza; nas outras cores, tons mais claros da própria cor
        val tons = listOf(0f to meio(cor, Color.WHITE, 0.80f), 0.14f to meio(cor, Color.WHITE, 0.42f), 0.28f to cor)
        for ((atraso, tinta) in tons) {
            val e = macio(entre(k, atraso, atraso + 0.70f))
            if (e <= 0f) continue
            val x = (lw + torto) * e
            p.color = tinta
            c.drawPath(Path().apply { moveTo(-1f, 0f); lineTo(x, 0f); lineTo(x - torto, lh); lineTo(-1f, lh); close() }, p)
        }
        if (k >= 1f) { p.color = cor; c.drawRect(0f, 0f, lw, lh, p) }
    }

    private fun quadradinhos(c: Canvas, lw: Float, lh: Float, k: Float, cor: Int) {
        val colunas = if (lw > lh) 14 else 8
        val lado = lw / colunas
        val linhas = kotlin.math.ceil(lh / lado).toInt()
        val p = Paint().apply { color = cor }
        for (y in 0 until linhas) for (x in 0 until colunas) {
            // ordem embaralhada, mas sempre a mesma: a prévia e o vídeo final saem iguais
            val sorte = (((x * 73 + y * 151 + x * y * 37) % 97 + 97) % 97) / 97f
            val e = macio(entre(k, sorte * 0.72f, sorte * 0.72f + 0.26f))
            if (e <= 0f) continue
            val m = lado / 2 * e + if (e >= 1f) 1f else 0f
            val cx = (x + 0.5f) * lado
            val cy = (y + 0.5f) * lado
            c.drawRect(cx - m, cy - m, cx + m, cy + m, p)
        }
    }
}

/** Tira o final que veio com o estilo. O que a pessoa escolheu na mão fica. */
internal fun Projeto.semFechamentoDoEstilo() {
    if (fechamentoDoEstilo) fechamento = "nenhum"
    fechamentoDoEstilo = false
}
