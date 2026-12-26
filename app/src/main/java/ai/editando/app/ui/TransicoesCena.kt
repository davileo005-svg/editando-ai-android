package ai.editando.app.ui

import ai.editando.app.tr
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * A troca de uma cena para a outra. A cena nova já está rodando por baixo; por cima vai o último quadro da
 * cena que acabou, saindo do jeito escolhido. A prévia e a exportação desenham com este mesmo código.
 */
object TransicoesCena {
    val TODAS = listOf(
        Escolha("auto", tr("Automática"), tr("O app escolhe as que combinam com o estilo, sem exagerar.")),
        Escolha("nenhuma", tr("Corte seco"), tr("Uma cena cola direto na outra.")),
        Escolha("dissolver", tr("Dissolver"), tr("Uma cena some enquanto a outra aparece.")),
        Escolha("desfocar", tr("Desfoque"), tr("A cena perde o foco e a outra surge.")),
        Escolha("deslizar_e", tr("Deslizar para a esquerda"), tr("A cena sai para a esquerda e mostra a outra.")),
        Escolha("deslizar_d", tr("Deslizar para a direita"), tr("A cena sai para a direita e mostra a outra.")),
        Escolha("deslizar_c", tr("Deslizar para cima"), tr("A cena sobe e mostra a outra.")),
        Escolha("deslizar_b", tr("Deslizar para baixo"), tr("A cena desce e mostra a outra.")),
        Escolha("empurrar_e", tr("Empurrar para a esquerda"), tr("A cena nova entra empurrando a antiga.")),
        Escolha("empurrar_d", tr("Empurrar para a direita"), tr("A cena nova entra empurrando a antiga.")),
        Escolha("empurrar_c", tr("Empurrar para cima"), tr("A cena nova entra por baixo, como rolar a tela.")),
        Escolha("empurrar_b", tr("Empurrar para baixo"), tr("A cena nova entra por cima.")),
        Escolha("chicote", tr("Chicote"), tr("A câmera vira de repente para o lado, com borrão.")),
        Escolha("mergulho", tr("Mergulho"), tr("A câmera entra na imagem e sai na outra cena.")),
        Escolha("encolher", tr("Encolher"), tr("A cena diminui até sumir no meio.")),
        Escolha("girar", tr("Rodopio"), tr("A cena gira e cresce até virar a outra.")),
        Escolha("queda", tr("Queda"), tr("A cena se solta e cai da tela.")),
        Escolha("pagina", tr("Virar a página"), tr("A cena vira como folha de revista.")),
        Escolha("porta", tr("Porta"), tr("A cena abre como uma porta.")),
        Escolha("cortina", tr("Cortina"), tr("A cena se abre no meio, para os lados.")),
        Escolha("cofre", tr("Cofre"), tr("A cena se abre no meio, para cima e para baixo.")),
        Escolha("circulo", tr("Círculo abrindo"), tr("A cena nova aparece por um círculo que cresce.")),
        Escolha("foco", tr("Círculo fechando"), tr("A cena antiga fecha num círculo, como em desenho antigo.")),
        Escolha("coracao", tr("Coração"), tr("A cena nova aparece dentro de um coração.")),
        Escolha("estrela", tr("Estrela"), tr("A cena nova aparece dentro de uma estrela.")),
        Escolha("janela", tr("Janela"), tr("Um quadro abre no meio e toma a tela.")),
        Escolha("diagonal", tr("Diagonal"), tr("A cena nova cobre a tela na diagonal.")),
        Escolha("zigue", tr("Zigue-zague"), tr("A troca atravessa a tela em pontas.")),
        Escolha("onda", tr("Onda"), tr("A troca atravessa a tela em ondas.")),
        Escolha("relogio", tr("Relógio"), tr("A cena nova aparece girando como ponteiro.")),
        Escolha("persianas", tr("Persianas"), tr("A cena some em faixas, como uma persiana.")),
        Escolha("tiras", tr("Tiras"), tr("A cena se parte em tiras que sobem e descem.")),
        Escolha("mosaico", tr("Mosaico"), tr("A cena some em quadradinhos.")),
        Escolha("gotas", tr("Gotas"), tr("A cena nova aparece em bolhas que crescem.")),
        Escolha("pincel", tr("Pincelada"), tr("A cena nova é pintada por cima, com pincel.")),
        Escolha("rasgo", tr("Papel rasgado"), tr("A cena rasga no meio como papel.")),
        Escolha("polaroid", tr("Foto instantânea"), tr("A cena vira uma foto e voa para fora.")),
        Escolha("flash", tr("Flash"), tr("Um clarão branco, como foto.")),
        Escolha("escuro", tr("Escurecer"), tr("Apaga e acende na outra cena.")),
        Escolha("luz", tr("Rajada de luz"), tr("Uma luz quente atravessa a tela na troca.")),
        Escolha("queimar", tr("Filme queimado"), tr("A cena queima em laranja, como filme antigo.")),
        Escolha("falha", tr("Falha digital"), tr("A cena se parte em faixas coloridas.")),
        Escolha("misturar", tr("Misturar todas"), tr("Cada troca usa uma diferente.")),
    )
    /** As que entram no rodízio de "Misturar todas", numa ordem que não repete o mesmo tipo de movimento. */
    private val MISTURA = listOf(
        "empurrar_e", "circulo", "mergulho", "rasgo", "luz", "tiras", "polaroid", "chicote", "coracao", "pagina", "gotas", "deslizar_c", "queda", "pincel",
        "girar", "persianas", "diagonal", "encolher", "estrela", "cortina", "flash", "mosaico", "onda", "empurrar_c", "relogio", "queimar", "porta", "zigue",
    )

    /** Poucas por estilo: vídeo bem editado repete uma ou duas transições, não mostra uma de cada. */
    private fun doEstilo(pr: Projeto): List<String> = when (pr.combinacao.ifEmpty { pr.estilo }) {
        "cartaz" -> listOf("rasgo", "empurrar_c", "mergulho")
        "vlog" -> listOf("deslizar_e", "luz", "polaroid", "empurrar_e")
        "luxo" -> listOf("dissolver", "escuro", "dissolver")
        "treino" -> listOf("chicote", "flash", "mergulho")
        "zoeira" -> listOf("queda", "girar", "estrela", "tiras")
        "jogo" -> listOf("falha", "mosaico", "mergulho", "tiras")
        "aula" -> listOf("deslizar_e", "pagina", "empurrar_e")
        "loja" -> listOf("empurrar_e", "circulo", "diagonal", "empurrar_c")
        "fita90" -> listOf("falha", "queimar", "escuro")
        "noite" -> listOf("luz", "mergulho", "flash", "girar")
        "historia", "cinematografico" -> listOf("escuro", "dissolver", "queimar")
        "podcast", "clean" -> listOf("dissolver", "deslizar_e", "desfocar")
        "publicitario" -> listOf("empurrar_e", "diagonal", "circulo")
        else -> listOf("chicote", "mergulho", "empurrar_c", "luz")
    }

    /** A transição desta entrada, já resolvida. [k] conta as trocas do vídeo. */
    fun resolver(pr: Projeto, m: Midia, k: Int): String {
        val id = if (m.transicao != "auto") m.transicao else pr.transicaoCenas
        val v = pr.versaoAutomatica
        return when (id) {
            "auto" -> doEstilo(pr).let { l ->
                // duas por vídeo: a principal quase sempre, a outra de vez em quando
                val a = l[Math.floorMod(v, l.size)]
                val b = l[Math.floorMod(v + 1, l.size)]
                if (k % 3 == 2) b else a
            }
            "misturar" -> MISTURA[Math.floorMod(k + v * 5, MISTURA.size)]
            else -> id
        }
    }

    fun duracao(pr: Projeto) = when (pr.duracaoTransicao) { "rapida" -> 0.36; "lenta" -> 0.95; else -> 0.58 }

    private fun macio(e: Float) = if (e < 0.5f) 4 * e * e * e else 1 - (2 - 2 * e).let { it * it * it } / 2
    private fun freia(e: Float) = 1 - (1 - e).let { it * it * it }

    /** Movimento da cena nova: zoom, x, y (metade da tela = 1, y para cima) e giro. [e0] vai de 0 a 1. */
    fun mover(id: String, k: Int, e0: Float): FloatArray? {
        val e = macio(e0)
        val f = 1 - e
        val g = 1 - freia(e0)
        val lado = if (k % 2 == 0) 1f else -1f
        return when (id) {
            "empurrar_e" -> floatArrayOf(1f, 2f * f, 0f, 0f)
            "empurrar_d" -> floatArrayOf(1f, -2f * f, 0f, 0f)
            "empurrar_c" -> floatArrayOf(1f, 0f, -2f * f, 0f)
            "empurrar_b" -> floatArrayOf(1f, 0f, 2f * f, 0f)
            "deslizar_e" -> floatArrayOf(1f, 0.5f * f, 0f, 0f)
            "deslizar_d" -> floatArrayOf(1f, -0.5f * f, 0f, 0f)
            "deslizar_c" -> floatArrayOf(1f, 0f, -0.5f * f, 0f)
            "deslizar_b" -> floatArrayOf(1f, 0f, 0.5f * f, 0f)
            "chicote" -> floatArrayOf(1f, lado * 2f * (1 - freia(macio(e0))), 0f, 0f)
            "mergulho" -> floatArrayOf(1f + 0.55f * g, 0f, 0f, 0f)
            "girar" -> floatArrayOf(1f + 0.55f * g, 0f, 0f, lado * -14f * g)
            "queda", "encolher", "polaroid", "janela", "foco", "circulo", "coracao", "estrela", "gotas" -> floatArrayOf(1f + 0.16f * g, 0f, 0f, 0f)
            "desfocar", "dissolver", "luz", "flash", "cortina", "cofre", "rasgo", "porta", "pagina" -> floatArrayOf(1f + 0.07f * g, 0f, 0f, 0f)
            else -> null
        }
    }

    /** Desenha a cena que está saindo na parte [e0] (0 a 1) da troca. */
    fun desenhar(c: Canvas, id: String, sai: Bitmap, w: Int, h: Int, e0: Float, k: Int) {
        if (e0 >= 1f) return
        val lw = w.toFloat()
        val lh = h.toFloat()
        val e = macio(e0)
        val lado = if (k % 2 == 0) 1f else -1f
        val foto = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val tudo = RectF(0f, 0f, lw, lh)
        fun imagem(r: RectF = tudo, alfa: Float = 1f) { foto.alpha = (255 * alfa.coerceIn(0f, 1f)).toInt(); if (foto.alpha > 0) c.drawBitmap(sai, null, r, foto) }
        fun pedaco(de: RectF, para: RectF) {
            foto.alpha = 255
            val x0 = (de.left / lw * sai.width).toInt().coerceIn(0, sai.width - 1)
            val y0 = (de.top / lh * sai.height).toInt().coerceIn(0, sai.height - 1)
            c.drawBitmap(sai, Rect(x0, y0, (de.right / lw * sai.width).toInt().coerceIn(x0 + 1, sai.width), (de.bottom / lh * sai.height).toInt().coerceIn(y0 + 1, sai.height)), para, foto)
        }
        // a imagem só dentro do desenho, com a borda lisa
        fun dentro(p: Path) {
            val m = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            m.shader = BitmapShader(sai, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                if (sai.width != w || sai.height != h) setLocalMatrix(android.graphics.Matrix().apply { postScale(lw / sai.width, lh / sai.height) })
            }
            c.drawPath(p, m)
        }
        fun menos(buraco: Path): Path = Path().apply { addRect(tudo, Path.Direction.CW); op(buraco, Path.Op.DIFFERENCE) }
        fun sombra(x0: Float, y0: Float, x1: Float, y1: Float, forca: Float = 0.45f) {
            val p = Paint()
            p.shader = LinearGradient(x0, y0, x1, y1, intArrayOf(Color.argb((255 * forca).toInt(), 0, 0, 0), 0), null, Shader.TileMode.CLAMP)
            c.drawRect(min(x0, x1).let { if (x0 == x1) 0f else it }, min(y0, y1).let { if (y0 == y1) 0f else it }, if (x0 == x1) lw else max(x0, x1), if (y0 == y1) lh else max(y0, y1), p)
        }
        when (id) {
            "dissolver" -> imagem(alfa = 1f - e)
            "desfocar" -> {
                val lad = max(8, (w * 0.25f * (1f - 0.93f * min(1f, e0 * 1.5f))).toInt())
                if (e0 > 0.04f) {
                    val p = Bitmap.createScaledBitmap(sai, lad, max(8, lad * h / w), true)
                    foto.alpha = (255 * (1f - macio(max(0f, (e0 - 0.35f) / 0.65f)))).toInt()
                    c.drawBitmap(p, null, tudo, foto)
                } else imagem()
            }
            "deslizar_e", "empurrar_e" -> { val x = -lw * e; imagem(RectF(x, 0f, x + lw, lh)); if (id[0] == 'd') sombra(x + lw, 0f, x + lw * 1.12f, 0f) }
            "deslizar_d", "empurrar_d" -> { val x = lw * e; imagem(RectF(x, 0f, x + lw, lh)); if (id[0] == 'd') sombra(x, 0f, x - lw * 0.12f, 0f) }
            "deslizar_c", "empurrar_c" -> { val y = -lh * e; imagem(RectF(0f, y, lw, y + lh)); if (id[0] == 'd') sombra(0f, y + lh, 0f, y + lh * 1.07f) }
            "deslizar_b", "empurrar_b" -> { val y = lh * e; imagem(RectF(0f, y, lw, y + lh)); if (id[0] == 'd') sombra(0f, y, 0f, y - lh * 0.07f) }
            "chicote" -> {
                val a = freia(macio(e0))
                val x = -lado * lw * a
                // borrão: cópias quase transparentes esticadas na direção do movimento
                val v = sin(min(1f, a * 1.15f) * PI).toFloat()
                imagem(RectF(x, 0f, x + lw, lh))
                for (n in 1..7) {
                    val d = lado * lw * 0.055f * n * v
                    c.save()
                    c.clipRect(min(x, x + d).coerceAtLeast(-lw), 0f, max(x + lw, x + lw + d), lh)
                    imagem(RectF(x + d, 0f, x + d + lw, lh), 0.42f / (1 + n * 0.35f) * v)
                    c.restore()
                }
            }
            "mergulho" -> { val z = 1f + 1.5f * e; imagem(RectF(lw / 2 - lw / 2 * z, lh / 2 - lh / 2 * z, lw / 2 + lw / 2 * z, lh / 2 + lh / 2 * z), 1f - macio(min(1f, max(0f, e0 - 0.15f) / 0.6f))) }
            "encolher" -> {
                val z = 1f - e
                val r = RectF(lw / 2 - lw / 2 * z, lh / 2 - lh / 2 * z, lw / 2 + lw / 2 * z, lh / 2 + lh / 2 * z)
                c.save()
                c.clipPath(Path().apply { addRoundRect(r, lw * 0.12f * min(1f, e * 3), lw * 0.12f * min(1f, e * 3), Path.Direction.CW) })
                imagem(r)
                c.restore()
            }
            "girar" -> {
                c.save()
                c.rotate(lado * 70f * e, lw / 2, lh / 2)
                val z = 1f + 1.1f * e
                imagem(RectF(lw / 2 - lw / 2 * z, lh / 2 - lh / 2 * z, lw / 2 + lw / 2 * z, lh / 2 + lh / 2 * z), 1f - macio(min(1f, max(0f, e0 - 0.2f) / 0.55f)))
                c.restore()
            }
            "queda" -> {
                val a = e0 * e0
                c.save()
                c.translate(lado * lw * 0.12f * a, lh * 1.55f * a)
                c.rotate(lado * 26f * a, lw / 2 - lado * lw * 0.4f, lh * 0.1f)
                imagem()
                c.restore()
            }
            "pagina", "porta" -> {
                // a folha gira presa na borda esquerda: cada tira fica mais alta quanto mais perto de quem vê
                val a = e * PI.toFloat() / 2
                val n = 40
                val giro = cos(a)
                val folha = lw * giro
                val sobe = if (id == "pagina") 0.20f else -0.16f
                for (i in 0 until n) {
                    val x0 = i / n.toFloat()
                    val x1 = (i + 1) / n.toFloat()
                    val alt = 1f + sobe * sin(a) * x0
                    val dy = lh * (alt - 1f) / 2
                    pedaco(RectF(lw * x0, 0f, lw * x1, lh), RectF(folha * x0, -dy, folha * x1 + 0.8f, lh + dy))
                }
                val p = Paint()
                p.color = Color.argb((130 * sin(a)).toInt(), 0, 0, 0)
                c.drawRect(0f, 0f, folha, lh, p)
                if (id == "pagina") {
                    // o brilho da dobra do papel
                    p.shader = LinearGradient(folha * 0.72f, 0f, folha, 0f, intArrayOf(0, Color.argb((150 * sin(a)).toInt(), 255, 255, 255), Color.argb((90 * sin(a)).toInt(), 0, 0, 0)), floatArrayOf(0f, 0.7f, 1f), Shader.TileMode.CLAMP)
                    p.color = Color.BLACK
                    c.drawRect(folha * 0.72f, 0f, folha, lh, p)
                }
                sombra(folha, 0f, folha + lw * 0.16f, 0f, 0.5f * (1f - e))
            }
            "cortina" -> {
                val d = lw / 2 * e
                pedaco(RectF(0f, 0f, lw / 2, lh), RectF(-d, 0f, lw / 2 - d, lh))
                pedaco(RectF(lw / 2, 0f, lw, lh), RectF(lw / 2 + d, 0f, lw + d, lh))
                if (e > 0.01f) { sombra(lw / 2 - d, 0f, lw / 2 - d + min(d, lw * 0.08f), 0f); sombra(lw / 2 + d, 0f, lw / 2 + d - min(d, lw * 0.08f), 0f) }
            }
            "cofre" -> {
                val d = lh / 2 * e
                pedaco(RectF(0f, 0f, lw, lh / 2), RectF(0f, -d, lw, lh / 2 - d))
                pedaco(RectF(0f, lh / 2, lw, lh), RectF(0f, lh / 2 + d, lw, lh + d))
                if (e > 0.01f) { sombra(0f, lh / 2 - d, 0f, lh / 2 - d + min(d, lh * 0.045f)); sombra(0f, lh / 2 + d, 0f, lh / 2 + d - min(d, lh * 0.045f)) }
            }
            "circulo" -> dentro(menos(bola(lw / 2, lh / 2, hypot(lw, lh) / 2 * e)))
            "foco" -> dentro(bola(lw / 2, lh * 0.45f, hypot(lw, lh) * 0.56f * (1f - e)))
            "coracao" -> dentro(menos(coracao(lw / 2, lh * 0.5f, hypot(lw, lh) * 1.35f * e * e)))
            "estrela" -> dentro(menos(estrela(lw / 2, lh / 2, hypot(lw, lh) * 1.4f * e * e, e * 0.9f)))
            "janela" -> dentro(menos(Path().apply { val r = lw * 0.10f * (1f - e); addRoundRect(RectF(lw / 2 * (1 - e), lh / 2 * (1 - e), lw - lw / 2 * (1 - e), lh - lh / 2 * (1 - e)), r, r, Path.Direction.CW) }))
            "diagonal" -> {
                val x = (lw + lh * 0.45f) * e
                dentro(Path().apply { moveTo(x, 0f); lineTo(lw * 2.2f, 0f); lineTo(lw * 2.2f, lh); lineTo(x - lh * 0.45f, lh); close() })
            }
            "zigue", "onda" -> {
                val amp = lw * 0.13f
                val x = -amp + (lw + 2 * amp) * e
                val passo = lh / 9
                dentro(Path().apply {
                    moveTo(lw * 2, -passo); lineTo(x + amp * (if (id == "onda") 0f else -1f), -passo)
                    if (id == "zigue") for (i in 0..10) lineTo(x + if (i % 2 == 0) amp else -amp, i * passo)
                    else for (i in 0..60) { val y = lh * i / 60f; lineTo(x + amp * sin(y / lh * 4 * PI + e * 6).toFloat(), y) }
                    lineTo(lw * 2, lh + passo); close()
                })
            }
            "relogio" -> {
                val r = hypot(lw, lh)
                val a0 = -PI / 2 + 2 * PI * e
                val a1 = 1.5 * PI
                dentro(Path().apply {
                    moveTo(lw / 2, lh / 2)
                    val n = max(2, (40 * (1f - e)).toInt() + 2)
                    for (i in 0..n) { val a = a0 + (a1 - a0) * i / n; lineTo(lw / 2 + r * cos(a).toFloat(), lh / 2 + r * sin(a).toFloat()) }
                    close()
                })
            }
            "persianas" -> {
                val n = 9
                val f = lh / n
                for (i in 0 until n) {
                    val s = macio(((e0 * 1.35f - i * 0.04f)).coerceIn(0f, 1f))
                    if (s < 1f) pedaco(RectF(0f, f * i + f * s, lw, f * (i + 1)), RectF(0f, f * i + f * s, lw, f * (i + 1)))
                }
            }
            "tiras" -> {
                val n = 6
                val f = lw / n
                for (i in 0 until n) {
                    val s = macio((e0 * 1.4f - i * 0.08f).coerceIn(0f, 1f))
                    val y = (if (i % 2 == 0) -1f else 1f) * lh * 1.02f * s
                    if (s < 1f) pedaco(RectF(f * i, 0f, f * (i + 1), lh), RectF(f * i, y, f * (i + 1) + 0.6f, y + lh))
                }
            }
            "mosaico" -> {
                val nx = 6
                val ny = max(4, (nx * lh / lw).toInt())
                val r = Random(k * 71 + 5)
                val p = Path()
                for (iy in 0 until ny) for (ix in 0 until nx) {
                    val atraso = r.nextFloat() * 0.62f
                    val s = 1f - macio(((e0 - atraso) / 0.38f).coerceIn(0f, 1f))
                    if (s <= 0f) continue
                    val cx = lw * (ix + 0.5f) / nx
                    val cy = lh * (iy + 0.5f) / ny
                    val mx = lw / nx / 2 * s + (if (s == 1f) 0.5f else 0f)
                    val my = lh / ny / 2 * s + (if (s == 1f) 0.5f else 0f)
                    p.addRect(RectF(cx - mx, cy - my, cx + mx, cy + my), Path.Direction.CW)
                }
                dentro(p)
            }
            "gotas" -> {
                val r = Random(k * 13 + 3)
                val furos = menos(bola(lw * 0.5f, lh * 0.45f, hypot(lw, lh) * 0.62f * e * e))
                repeat(11) {
                    val x = r.nextFloat() * lw
                    val y = r.nextFloat() * lh
                    val a = r.nextFloat() * 0.45f
                    val s = freia(((e0 - a) / (1f - a)).coerceIn(0f, 1f))
                    if (s > 0f) furos.op(bola(x, y, lw * (0.32f + 0.3f * r.nextFloat()) * s), Path.Op.DIFFERENCE)
                }
                dentro(furos)
            }
            "pincel" -> {
                val n = 6
                val f = lh / n
                for (i in 0 until n) {
                    val s = macio((e0 * 1.75f - i * 0.15f).coerceIn(0f, 1f))
                    if (s >= 1f) continue
                    val vai = i % 2 == 0
                    val r = Random(i * 37 + k)
                    val p = Path()
                    val x = -lw * 0.18f + lw * 1.36f * s
                    // a ponta do pincel: cerdas de tamanhos diferentes
                    val cerdas = 16
                    p.moveTo(if (vai) lw + 2 else -2f, f * i - 0.5f)
                    for (j in 0..cerdas) {
                        val y = f * i - 0.5f + (f + 1f) * j / cerdas
                        val curva = sin(j / cerdas.toFloat() * PI).toFloat() * lw * 0.09f
                        val q = (x + curva + (r.nextFloat() - 0.5f) * lw * 0.13f * (if (s > 0f) 1f else 0f)).coerceIn(0f, lw + 2)
                        p.lineTo(if (vai) q else lw - q, y)
                    }
                    p.lineTo(if (vai) lw + 2 else -2f, f * (i + 1) + 0.5f)
                    p.close()
                    dentro(p)
                }
            }
            "rasgo" -> {
                val r = Random(k * 19 + 2)
                val n = 34
                val linha = Array(n + 1) { i -> floatArrayOf(lw * (0.5f + 0.09f * sin(i * 0.55f) * lado + (r.nextFloat() - 0.5f) * 0.045f), lh * i / n) }
                val a = max(0f, (e0 - 0.12f) / 0.88f).let { it * it }
                for (parte in 0..1) {
                    val s = if (parte == 0) -1f else 1f
                    val p = Path()
                    p.moveTo(if (parte == 0) -lw else lw * 2, 0f)
                    for (q in linha) p.lineTo(q[0], q[1])
                    p.lineTo(if (parte == 0) -lw else lw * 2, lh)
                    p.close()
                    c.save()
                    c.translate(s * lw * 0.85f * a, lh * 0.10f * a)
                    c.rotate(s * 16f * a, lw / 2, lh * 1.1f)
                    // a fibra branca do papel aparece na borda rasgada
                    val branco = Paint(Paint.ANTI_ALIAS_FLAG)
                    branco.color = Color.WHITE; branco.style = Paint.Style.STROKE; branco.strokeWidth = lw * 0.035f * min(1f, e0 * 6)
                    branco.setShadowLayer(lw * 0.03f, 0f, 0f, Color.argb(140, 0, 0, 0))
                    val borda = Path()
                    linha.forEachIndexed { i, q -> val o = (Random(i * 7 + parte).nextFloat() - 0.3f) * lw * 0.012f; if (i == 0) borda.moveTo(q[0] + o, q[1]) else borda.lineTo(q[0] + o, q[1]) }
                    if (e0 > 0.02f) c.drawPath(borda, branco)
                    dentro(p)
                    c.restore()
                }
            }
            "polaroid" -> {
                val a = macio(min(1f, e0 / 0.42f))
                val b = max(0f, (e0 - 0.45f) / 0.55f).let { it * it }
                val z = 1f - 0.34f * a
                val r = RectF(lw / 2 - lw / 2 * z, lh * 0.47f - lh / 2 * z, lw / 2 + lw / 2 * z, lh * 0.47f + lh / 2 * z)
                val m = lw * 0.045f * a
                c.save()
                c.translate(lado * lw * 1.3f * b, -lh * 0.35f * b)
                c.rotate(lado * (5f * a + 30f * b), lw / 2, lh / 2)
                val papel = Paint(Paint.ANTI_ALIAS_FLAG)
                papel.color = Color.argb((255 * min(1f, a * 4)).toInt(), 252, 250, 245)
                if (a > 0.05f) papel.setShadowLayer(lw * 0.05f, 0f, lw * 0.02f, Color.argb(130, 0, 0, 0))
                c.drawRect(r.left - m, r.top - m, r.right + m, r.bottom + m * 3.2f, papel)
                imagem(r)
                c.restore()
            }
            "flash" -> {
                if (e0 < 0.22f) imagem()
                val v = if (e0 < 0.22f) e0 / 0.22f else (1f - (e0 - 0.22f) / 0.78f).let { it * it }
                c.drawRect(tudo, Paint().apply { color = Color.argb((255 * v).toInt().coerceIn(0, 255), 255, 255, 255) })
            }
            "escuro" -> {
                if (e0 < 0.5f) imagem()
                val v = if (e0 < 0.5f) macio(e0 * 2) else 1f - macio((e0 - 0.5f) * 2)
                c.drawRect(tudo, Paint().apply { color = Color.argb((255 * v).toInt().coerceIn(0, 255), 0, 0, 0) })
            }
            "luz" -> {
                imagem(alfa = 1f - macio(((e0 - 0.2f) / 0.5f).coerceIn(0f, 1f)))
                val v = sin(e0 * PI).toFloat()
                val x = lw * (-0.4f + 1.8f * (if (lado > 0) e0 else 1 - e0))
                val p = Paint()
                p.shader = LinearGradient(
                    x - lw * 0.75f, 0f, x + lw * 0.75f, lh * 0.2f,
                    intArrayOf(0x00FF7A28, Color.argb((190 * v).toInt(), 255, 110, 40), Color.argb((250 * v).toInt(), 255, 238, 200), Color.argb((190 * v).toInt(), 255, 80, 90), 0x00FF5A46),
                    floatArrayOf(0f, 0.3f, 0.5f, 0.7f, 1f), Shader.TileMode.CLAMP,
                )
                c.drawRect(tudo, p)
            }
            "queimar" -> {
                imagem(alfa = 1f - macio(((e0 - 0.3f) / 0.45f).coerceIn(0f, 1f)))
                val v = sin(e0 * PI).toFloat()
                val r = Random(k + 11)
                repeat(3) {
                    val x = lw * (0.1f + 0.8f * r.nextFloat())
                    val y = lh * (0.1f + 0.8f * r.nextFloat())
                    val raio = max(1f, hypot(lw, lh) * (0.25f + 0.55f * e0))
                    val p = Paint()
                    p.shader = RadialGradient(x, y, raio, intArrayOf(Color.argb((215 * v).toInt(), 255, 240, 200), Color.argb((120 * v).toInt(), 255, 140, 40), Color.argb((55 * v).toInt(), 200, 50, 10), 0x00901800), floatArrayOf(0f, 0.35f, 0.7f, 1f), Shader.TileMode.CLAMP)
                    c.drawRect(tudo, p)
                }
            }
            "falha" -> {
                val passo = (e0 * 9).toInt()
                val r = Random(passo * 31 + k)
                val n = 14
                for (i in 0 until n) {
                    val y = lh * i / n
                    val some = r.nextFloat() < max(0f, e0 - 0.2f) * 1.45f
                    val d = (r.nextFloat() - 0.5f) * lw * 0.42f * min(1f, 0.35f + e0) * (if (r.nextFloat() < 0.6f) 1f else 0.1f)
                    if (!some) {
                        pedaco(RectF(0f, y, lw, y + lh / n), RectF(d, y, d + lw, y + lh / n + 0.6f))
                        if (d > 1f) pedaco(RectF(0f, y, lw, y + lh / n), RectF(d - lw, y, d, y + lh / n + 0.6f))
                        if (d < -1f) pedaco(RectF(0f, y, lw, y + lh / n), RectF(d + lw, y, d + 2 * lw, y + lh / n + 0.6f))
                    }
                    if (abs(d) > lw * 0.05f) c.drawRect(RectF(0f, y, lw, y + lh / n), Paint().apply { color = if (i % 2 == 0) Color.argb(70, 0, 240, 255) else Color.argb(70, 255, 0, 110) })
                }
            }
        }
    }

    private fun bola(x: Float, y: Float, r: Float): Path = Path().apply {
        val s = max(0.5f, r)
        addRoundRect(RectF(x - s, y - s, x + s, y + s), s, s, Path.Direction.CW)
    }

    private fun coracao(x: Float, y: Float, t: Float): Path = Path().apply {
        val s = max(1f, t) * 0.5f
        val b = y - s * 0.1f
        moveTo(x, b + s * 0.95f)
        cubicTo(x - s * 1.55f, b + s * 0.05f, x - s * 1.0f, b - s * 1.15f, x, b - s * 0.42f)
        cubicTo(x + s * 1.0f, b - s * 1.15f, x + s * 1.55f, b + s * 0.05f, x, b + s * 0.95f)
        close()
    }

    private fun estrela(x: Float, y: Float, r: Float, giro: Float): Path = Path().apply {
        val s = max(1f, r)
        for (i in 0 until 10) {
            val a = -PI / 2 + PI / 5 * i + giro
            val q = if (i % 2 == 0) s else s * 0.52f
            val px = x + q * cos(a).toFloat()
            val py = y + q * sin(a).toFloat()
            if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
    }
}
