package ai.editando.app.ui

import ai.editando.app.tr
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ComposeShader
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * A troca de uma cena para a outra, do jeito que os editores profissionais fazem.
 *
 * As de câmera (zoom, chicote, giro) começam ANTES do corte, com o vídeo que sai ainda rodando: a câmera acelera, o
 * corte acontece no auge do movimento, escondido num borrão, e a cena nova chega freando. É a placa de vídeo que move a
 * imagem, por isso não trava. As outras levam o último quadro da cena que acabou por cima da cena nova, que já está
 * rodando. A prévia e a exportação usam este mesmo código.
 */
object TransicoesCena {
    val TODAS = listOf(
        Escolha("auto", tr("Automática"), tr("O app escolhe as que combinam com o estilo, sem exagerar.")),
        Escolha("nenhuma", tr("Corte seco"), tr("Uma cena cola direto na outra. É a mais usada pelos profissionais.")),
        Escolha("mergulho", tr("Zoom para dentro"), tr("A câmera acelera para dentro da imagem e sai na outra cena.")),
        Escolha("zoom_fora", tr("Zoom para fora"), tr("A cena nova chega de perto e abre.")),
        Escolha("soco", tr("Zoom de impacto"), tr("A cena nova entra com um soco de zoom, bem no corte.")),
        Escolha("chicote", tr("Chicote"), tr("A câmera vira rápido para o lado, com borrão de movimento.")),
        Escolha("chicote_v", tr("Chicote vertical"), tr("A câmera vira rápido para cima, com borrão de movimento.")),
        Escolha("girar", tr("Giro rápido"), tr("A câmera gira um pouco, acelera e assenta na outra cena.")),
        Escolha("dissolver", tr("Dissolver"), tr("Uma cena some enquanto a outra aparece.")),
        Escolha("desfocar", tr("Desfoque"), tr("A cena perde o foco e a outra surge nítida.")),
        Escolha("escuro", tr("Escurecer"), tr("Apaga e acende na outra cena, como em filme.")),
        Escolha("claro", tr("Clarear"), tr("A imagem fica branca e abre na outra cena.")),
        Escolha("revelar", tr("Revelar"), tr("A cena nova aparece de um lado para o outro, com a borda macia.")),
        Escolha("empurrar_e", tr("Empurrar para a esquerda"), tr("A cena nova entra empurrando a antiga.")),
        Escolha("empurrar_d", tr("Empurrar para a direita"), tr("A cena nova entra empurrando a antiga.")),
        Escolha("empurrar_c", tr("Empurrar para cima"), tr("A cena nova entra por baixo, como rolar a tela.")),
        Escolha("empurrar_b", tr("Empurrar para baixo"), tr("A cena nova entra por cima.")),
        Escolha("deslizar_e", tr("Deslizar para o lado"), tr("A cena sai para o lado e mostra a outra embaixo.")),
        Escolha("deslizar_c", tr("Deslizar para cima"), tr("A cena sobe e mostra a outra embaixo.")),
        Escolha("flash", tr("Flash"), tr("Um clarão rápido, como foto.")),
        Escolha("luz", tr("Rajada de luz"), tr("Uma luz quente atravessa a tela na troca.")),
        Escolha("falha", tr("Falha digital"), tr("A imagem treme e se parte em faixas por um instante.")),
        Escolha("misturar", tr("Variar"), tr("Cada troca usa uma diferente, só entre as mais usadas.")),
    )

    /** As que saíram do app: um projeto antigo passa a usar a profissional mais parecida. */
    private val ANTIGAS = mapOf(
        "circulo" to "mergulho", "foco" to "zoom_fora", "coracao" to "mergulho", "estrela" to "mergulho", "janela" to "mergulho", "gotas" to "dissolver", "encolher" to "zoom_fora",
        "diagonal" to "revelar", "zigue" to "revelar", "onda" to "revelar", "relogio" to "revelar", "pincel" to "revelar", "cortina" to "revelar", "cofre" to "revelar", "persianas" to "revelar",
        "tiras" to "empurrar_c", "mosaico" to "falha", "queda" to "empurrar_b", "porta" to "empurrar_e", "pagina" to "deslizar_e", "polaroid" to "deslizar_e", "rasgo" to "empurrar_e",
        "queimar" to "luz", "deslizar_d" to "empurrar_d", "deslizar_b" to "empurrar_b",
    )

    /** O nome de hoje de uma transição guardada em projeto antigo. */
    fun atual(id: String): String = ANTIGAS[id] ?: id

    /** O rodízio de "Variar", numa ordem que não repete o mesmo tipo de movimento. */
    private val MISTURA = listOf("mergulho", "empurrar_e", "chicote", "dissolver", "soco", "empurrar_c", "girar", "luz", "chicote_v", "flash")

    /** Poucas por estilo: vídeo bem editado repete uma ou duas transições, não mostra uma de cada. */
    private fun doEstilo(pr: Projeto): List<String> = when (pr.combinacao.ifEmpty { pr.estilo }) {
        "cartaz" -> listOf("soco", "empurrar_c", "mergulho")
        "vlog" -> listOf("empurrar_e", "luz", "chicote")
        "luxo" -> listOf("dissolver", "escuro")
        "treino" -> listOf("chicote", "flash", "mergulho")
        "zoeira" -> listOf("soco", "girar", "chicote")
        "jogo" -> listOf("falha", "mergulho", "soco")
        "aula" -> listOf("empurrar_e", "deslizar_e", "dissolver")
        "loja" -> listOf("empurrar_e", "mergulho", "empurrar_c")
        "fita90" -> listOf("falha", "escuro", "luz")
        "noite" -> listOf("mergulho", "flash", "girar")
        "historia", "cinematografico" -> listOf("escuro", "dissolver")
        "podcast", "clean" -> listOf("dissolver", "deslizar_e", "desfocar")
        "publicitario" -> listOf("empurrar_e", "mergulho", "revelar")
        else -> listOf("mergulho", "chicote", "empurrar_c")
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
            "misturar" -> MISTURA[Math.floorMod(k + v * 3, MISTURA.size)]
            else -> atual(id)
        }
    }

    /** Quanto dura depois do corte. Movimento rápido parece profissional; só as que misturam imagem precisam de mais tempo. */
    fun duracao(pr: Projeto, id: String): Double {
        val base = when (id) {
            "dissolver", "escuro", "claro", "desfocar", "luz" -> 0.52
            "falha", "flash" -> 0.30
            "soco" -> 0.32
            else -> 0.40
        }
        return base * when (pr.duracaoTransicao) { "rapida" -> 0.68; "lenta" -> 1.65; else -> 1.0 }
    }

    /** Quanto a câmera já acelera antes do corte, em relação ao que dura depois. */
    fun antes(id: String): Double = when (id) {
        "mergulho", "chicote", "chicote_v", "girar" -> 0.62
        "zoom_fora" -> 0.30
        "escuro", "claro", "desfocar" -> 0.70
        else -> 0.0
    }

    private fun macio(e: Float) = if (e < 0.5f) 4 * e * e * e else 1 - (2 - 2 * e).let { it * it * it } / 2
    /** Chega rápido e assenta devagar. */
    private fun freia(e: Float) = 1 - (1 - e).let { it * it * it * it }

    /** Arranca na hora (o quadro antigo não fica parado na tela) e assenta macio. */
    private fun arranca(e: Float) = 1 - (1 - e).let { it * it * it }

    private const val GIRO = 17f

    /**
     * Movimento da imagem: zoom, x, y (metade da tela = 1, y para cima) e giro. [e0] vai de -1 (a câmera começa a
     * andar) a 0 (o corte) e a 1 (assentou). O zoom sempre cobre o deslocamento: nunca aparece borda preta.
     */
    fun mover(id: String, k: Int, e0: Float): FloatArray? {
        val lado = if (k % 2 == 0) 1f else -1f
        if (e0 < 0f) {
            val a = (1f + e0).coerceIn(0f, 1f).let { it * it * it } // acelera até o corte
            return when (id) {
                "mergulho" -> floatArrayOf(1f + 1.3f * a, 0f, 0f, 0f)
                "chicote" -> floatArrayOf(1f + 0.62f * a, -lado * 0.60f * a, 0f, 0f)
                "chicote_v" -> floatArrayOf(1f + 0.62f * a, 0f, 0.60f * a, 0f)
                "girar" -> floatArrayOf(1f + 0.85f * a, 0f, 0f, lado * GIRO * a)
                else -> null
            }
        }
        val f = 1 - arranca(e0)
        val g = 1 - freia(e0)
        return when (id) {
            "empurrar_e" -> floatArrayOf(1f, 2f * f, 0f, 0f)
            "empurrar_d" -> floatArrayOf(1f, -2f * f, 0f, 0f)
            "empurrar_c" -> floatArrayOf(1f, 0f, -2f * f, 0f)
            "empurrar_b" -> floatArrayOf(1f, 0f, 2f * f, 0f)
            "deslizar_e" -> floatArrayOf(1f + 0.12f * f, 0.12f * f, 0f, 0f)
            "deslizar_c" -> floatArrayOf(1f + 0.12f * f, 0f, -0.12f * f, 0f)
            "chicote" -> floatArrayOf(1f + 0.62f * g, lado * 0.60f * g, 0f, 0f)
            "chicote_v" -> floatArrayOf(1f + 0.62f * g, 0f, -0.60f * g, 0f)
            "mergulho" -> floatArrayOf(1f + 0.22f * g, 0f, 0f, 0f)
            "zoom_fora" -> floatArrayOf(1f + 1.25f * g, 0f, 0f, 0f)
            "girar" -> floatArrayOf(1f + 0.85f * g, 0f, 0f, -lado * GIRO * g)
            "soco" -> {
                // bate e treme um tiquinho enquanto assenta
                val t = sin(e0 * 5 * PI).toFloat() * 0.035f * (1 - e0)
                floatArrayOf(1.05f + 0.33f * g - 0.05f * e0, t, 0f, 0f)
            }
            "falha" -> if (e0 < 0.75f) Random((e0 * 8).toInt() + k * 40).let { r -> floatArrayOf(1.10f, (r.nextFloat() - 0.5f) * 0.16f, (r.nextFloat() - 0.5f) * 0.06f, 0f) } else null
            "desfocar", "dissolver", "luz", "flash" -> floatArrayOf(1f + 0.06f * g, 0f, 0f, 0f)
            else -> null
        }
    }

    /** Precisa de alguma imagem por cima neste momento? */
    fun temImagem(id: String) = id != "soco" && id != "nenhuma"

    /**
     * O borrão de movimento, feito uma vez por troca: a imagem é encolhida quase toda numa direção e, esticada de
     * volta, vira risco de velocidade. Custa muito pouco e esconde o corte.
     */
    fun borrar(id: String, sai: Bitmap): Bitmap? = when (id) {
        "chicote" -> Bitmap.createScaledBitmap(sai, 4, max(24, sai.height / 9), true)
        "chicote_v" -> Bitmap.createScaledBitmap(sai, max(24, sai.width / 7), 5, true)
        "mergulho", "zoom_fora", "girar" -> {
            val w = max(40, sai.width / 6)
            val h = max(40, sai.height / 6)
            val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val c = Canvas(b)
            val p = Paint(Paint.FILTER_BITMAP_FLAG)
            // cópias cada vez maiores (ou mais giradas), uma média de todas
            for (n in 0..9) {
                p.alpha = 255 / (n + 1)
                c.save()
                if (id == "girar") c.rotate((n - 4.5f) * 2.2f, w / 2f, h / 2f)
                val z = if (id == "girar") 1.35f else 1f + n * 0.075f
                c.drawBitmap(sai, null, RectF(w / 2f - w / 2f * z, h / 2f - h / 2f * z, w / 2f + w / 2f * z, h / 2f + h / 2f * z), p)
                c.restore()
            }
            b
        }
        "desfocar" -> Bitmap.createScaledBitmap(Bitmap.createScaledBitmap(sai, 72, max(8, 72 * sai.height / sai.width), true), 26, max(8, 26 * sai.height / sai.width), true)
        else -> null
    }

    /** Desenha a troca na parte [e0] (-1 a 1, o corte é o 0). [sai] é o último quadro da cena que acaba e [borrao] vem de [borrar]. */
    fun desenhar(c: Canvas, id: String, sai: Bitmap?, borrao: Bitmap?, w: Int, h: Int, e0: Float, k: Int) {
        if (e0 >= 1f) return
        val lw = w.toFloat()
        val lh = h.toFloat()
        val lado = if (k % 2 == 0) 1f else -1f
        val tudo = RectF(0f, 0f, lw, lh)
        val foto = Paint(Paint.FILTER_BITMAP_FLAG)
        fun cobrir(cor: Int, v: Float) { if (v > 0.004f) c.drawColor(Color.argb((255 * v.coerceIn(0f, 1f)).toInt(), Color.red(cor), Color.green(cor), Color.blue(cor))) }
        fun imagem(b: Bitmap?, x: Float = 0f, y: Float = 0f, alfa: Float = 1f) {
            foto.alpha = (255 * alfa.coerceIn(0f, 1f)).toInt()
            if (b != null && foto.alpha > 0) c.drawBitmap(b, null, RectF(x, y, x + lw, y + lh), foto)
        }
        // o que acontece antes do corte, com o vídeo que sai ainda rodando
        if (e0 < 0f) {
            val a = 1f + e0
            when (id) {
                "mergulho", "chicote", "chicote_v", "girar", "zoom_fora" -> imagem(borrao, alfa = ((a - 0.50f) / 0.40f))
                "desfocar" -> imagem(borrao, alfa = macio(a))
                "escuro" -> cobrir(Color.BLACK, macio(a))
                "claro" -> cobrir(Color.WHITE, macio(a))
            }
            return
        }
        val e = arranca(e0)
        fun sombra(x0: Float, y0: Float, x1: Float, y1: Float) {
            val p = Paint()
            p.shader = LinearGradient(x0, y0, x1, y1, intArrayOf(Color.argb(105, 0, 0, 0), 0), null, Shader.TileMode.CLAMP)
            if (x0 == x1) c.drawRect(0f, min(y0, y1), lw, max(y0, y1), p) else c.drawRect(min(x0, x1), 0f, max(x0, x1), lh, p)
        }
        when (id) {
            // o borrão some logo, com a cena nova já freando
            "mergulho", "chicote", "chicote_v", "girar", "zoom_fora" -> imagem(borrao, alfa = (1f - e0 / 0.26f).let { if (it > 0f) it * it else 0f })
            "desfocar" -> imagem(borrao, alfa = 1f - macio(e0))
            "escuro" -> cobrir(Color.BLACK, 1f - macio(e0))
            "claro" -> cobrir(Color.WHITE, 1f - macio(e0))
            "dissolver" -> imagem(sai, alfa = 1f - (e0 * e0 * (3 - 2 * e0)))
            "empurrar_e" -> imagem(sai, x = -lw * e)
            "empurrar_d" -> imagem(sai, x = lw * e)
            "empurrar_c" -> imagem(sai, y = -lh * e)
            "empurrar_b" -> imagem(sai, y = lh * e)
            "deslizar_e" -> { imagem(sai, x = -lw * e); sombra(lw - lw * e, 0f, lw - lw * e + lw * 0.10f, 0f) }
            "deslizar_c" -> { imagem(sai, y = -lh * e); sombra(0f, lh - lh * e, 0f, lh - lh * e + lh * 0.06f) }
            "revelar" -> if (sai != null) {
                // a borda é um degradê largo: parece luz passando, não um recorte
                val larga = lw * 0.42f
                val x = -larga + (lw + larga) * e
                val imagemDela = BitmapShader(sai, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                    if (sai.width != w || sai.height != h) setLocalMatrix(android.graphics.Matrix().apply { postScale(lw / sai.width, lh / sai.height) })
                }
                val corte = LinearGradient(x, 0f, x + larga, 0f, 0x00FFFFFF, -1, Shader.TileMode.CLAMP)
                c.drawRect(max(0f, x), 0f, lw, lh, Paint().apply { shader = ComposeShader(imagemDela, corte, PorterDuff.Mode.DST_IN) })
            }
            "flash" -> cobrir(Color.WHITE, (1f - e0).let { it * it * 0.95f })
            "luz" -> {
                imagem(sai, alfa = 1f - macio((e0 / 0.55f).coerceIn(0f, 1f)))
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
            "falha" -> if (sai != null && e0 < 0.75f) {
                // poucas faixas, por pouco tempo: dá o susto e sai da frente
                val passo = (e0 * 8).toInt()
                val r = Random(passo * 31 + k)
                val n = 9
                for (i in 0 until n) {
                    val y = lh * i / n
                    val some = r.nextFloat() < e0 * 1.5f
                    val d = (r.nextFloat() - 0.5f) * lw * 0.30f
                    if (!some) c.drawBitmap(sai, Rect(0, sai.height * i / n, sai.width, sai.height * (i + 1) / n), RectF(d, y, d + lw, y + lh / n + 0.6f), foto)
                    if (abs(d) > lw * 0.105f) c.drawRect(0f, y, lw, y + lh / n, Paint().apply { color = if (i % 2 == 0) Color.argb(48, 0, 240, 255) else Color.argb(48, 255, 0, 110) })
                }
            }
        }
    }
}
