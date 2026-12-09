package ai.editando.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.ui.graphics.toArgb
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.MatrixTransformation
import kotlin.math.cos
import kotlin.math.sin

private const val ROXO = 0xFF6F3FF5.toInt()

/**
 * Desenha tudo o que vai por cima do vídeo: legenda animada, gráficos, título,
 * chamada final, marca d'água e barras de cinema. Só redesenha quando algo muda.
 */
class Desenhista(
    private val pr: Projeto,
    private val w: Int,
    private val h: Int,
    private val duracaoS: Double,
    private val frases: List<Frase>,
    private val destaques: List<Destaque>,
    private val titulo: String,
) {
    private val estilo = pr.estilo
    private val corEstilo = estiloPorId(estilo).cor.toArgb()
    private val corDestaque = when (pr.corDestaque) {
        "amarelo" -> 0xFFFFD400.toInt()
        "laranja" -> 0xFFFF8A00.toInt()
        "verde" -> 0xFF2EE86B.toInt()
        "rosa" -> 0xFFFF4FA3.toInt()
        "roxo" -> 0xFF8B5CFF.toInt()
        "branco" -> Color.WHITE
        else -> if (estilo == "viral") 0xFFFFD400.toInt() else corEstilo
    }
    private val barra = if (estilo == "cinematografico") h * 0.08f else 0f
    private val chamada = pr.chamadaFinal && pr.textoChamada.isNotBlank() && duracaoS > 4
    private val base = criarBase()
    private val telas = arrayOf(
        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888),
        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888),
    )
    private var qual = 0
    private var chave = ""

    private fun criarBase(): Bitmap {
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        if (barra > 0) {
            val preto = Paint().apply { color = Color.BLACK }
            c.drawRect(0f, 0f, w.toFloat(), barra, preto)
            c.drawRect(0f, h - barra, w.toFloat(), h.toFloat(), preto)
        }
        if (pr.marca && pr.textoMarca.isNotBlank()) {
            val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(200, 255, 255, 255)
                textSize = w * 0.036f
                typeface = Typeface.DEFAULT_BOLD
                setShadowLayer(w * 0.006f, 0f, 0f, Color.argb(160, 0, 0, 0))
                textAlign = Paint.Align.RIGHT
            }
            val margem = w * 0.045f
            val y = if (pr.posicaoMarca == "cima") margem + tp.textSize + barra else h - margem - barra
            c.drawText(pr.textoMarca, w - margem, y, tp)
        }
        return b
    }

    @Synchronized
    fun quadro(tempoUs: Long): Bitmap {
        val t = tempoUs / 1_000_000.0
        val tit = titulo.isNotBlank() && t < 3.0
        val cha = chamada && t > duracaoS - 3.0
        val fi = if (pr.legendas) fraseEm(t) else -1
        val wi = if (fi >= 0) frases[fi].palavras.indexOfLast { it.inicio <= t + 0.02 } else -1
        val di = destaques.indexOfLast { t >= it.inicio && t < it.inicio + 1.1 }
        val passo = if (di >= 0) passoAnimacao(t - destaques[di].inicio) else 0
        val nova = "$tit|$cha|$fi|$wi|$di|$passo"
        if (nova == chave) return telas[qual]
        chave = nova
        qual = 1 - qual
        val bmp = telas[qual]
        bmp.eraseColor(Color.TRANSPARENT)
        val c = Canvas(bmp)
        c.drawBitmap(base, 0f, 0f, null)
        if (di >= 0 && !tit && !cha) desenharDestaque(c, destaques[di], passo)
        if (fi >= 0) desenharFrase(c, frases[fi], wi)
        if (tit) caixa(c, titulo.uppercase(), h * 0.085f + barra, Color.argb(160, 0, 0, 0), w * 0.056f)
        if (cha) caixa(c, pr.textoChamada, h * 0.085f + barra, ROXO, w * 0.056f)
        return bmp
    }

    private fun fraseEm(t: Double): Int {
        for (i in frases.indices) {
            val f = frases[i]
            val prox = if (i + 1 < frases.size) frases[i + 1].inicio else Double.MAX_VALUE
            val fimVisivel = minOf(f.fim + 0.4, prox)
            if (t >= f.inicio - 0.05 && t < fimVisivel) return i
        }
        return -1
    }

    private fun passoAnimacao(dt: Double): Int = when {
        dt < 0.15 -> (dt / 0.05).toInt().coerceIn(0, 2)
        dt > 0.95 -> if (dt > 1.025) 5 else 4
        else -> 3
    }

    private fun desenharFrase(c: Canvas, f: Frase, atual: Int) {
        val escala = when (pr.tamanhoLegenda) { "p" -> 0.8f; "g" -> 1.25f; else -> 1f }
        val tam = w * escala * when (estilo) {
            "viral" -> 0.078f
            "publicitario" -> 0.074f
            "podcast" -> 0.052f
            "cinematografico" -> 0.05f
            else -> 0.058f
        }
        val maiusculas = pr.caixaAlta && estilo != "cinematografico"
        val textos = f.palavras.map { if (maiusculas) it.texto.uppercase() else it.texto }.toMutableList()
        if (pr.emojis) {
            val idx = f.palavras.indexOfFirst { Analise.emojiPara(it.texto) != null }
            if (idx >= 0) textos[idx] = textos[idx] + " " + Analise.emojiPara(f.palavras[idx].texto)
        }
        val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = tam
            typeface = when (estilo) {
                "cinematografico" -> Typeface.create(Typeface.SERIF, Typeface.NORMAL)
                "podcast", "clean" -> Typeface.create("sans-serif-medium", Typeface.NORMAL)
                else -> Typeface.create("sans-serif-black", Typeface.BOLD)
            }
        }
        // Espaço entre palavras: maior nos estilos com contorno grosso, para não grudar.
        val espaco = p.measureText(" ") + tam * (if (estilo == "viral" || estilo == "publicitario") 0.30f else 0.14f)
        val larg = textos.map { p.measureText(it) }
        val maxLinha = w * 0.84f
        val linhas = mutableListOf(mutableListOf<Int>())
        var lw = 0f
        for (i in textos.indices) {
            val soma = larg[i] + if (linhas.last().isEmpty()) 0f else espaco
            if (lw + soma > maxLinha && linhas.last().isNotEmpty()) {
                linhas += mutableListOf(i)
                lw = larg[i]
            } else {
                linhas.last() += i
                lw += soma
            }
        }
        val alturaLinha = tam * 1.22f
        val centroY = when (pr.posicaoLegenda) {
            "cima" -> h * 0.22f + barra
            "meio" -> h * 0.5f
            "meio_baixo" -> h * 0.64f
            else -> h * 0.76f - barra * 0.5f
        }
        val topo = centroY - alturaLinha * linhas.size / 2f
        if (estilo == "podcast") {
            val maior = linhas.maxOf { l -> l.sumOf { larg[it].toDouble() }.toFloat() + espaco * (l.size - 1) }
            val pad = tam * 0.45f
            c.drawRoundRect(
                RectF((w - maior) / 2f - pad, topo - pad * 0.6f, (w + maior) / 2f + pad, topo + alturaLinha * linhas.size + pad * 0.4f),
                tam * 0.3f, tam * 0.3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(175, 0, 0, 0) },
            )
        }
        var y = topo + tam * 0.95f
        val contorno = estilo == "viral" || estilo == "publicitario"
        for (linha in linhas) {
            val larguraLinha = linha.sumOf { larg[it].toDouble() }.toFloat() + espaco * (linha.size - 1)
            var x = (w - larguraLinha) / 2f
            for (i in linha) {
                val ativo = i == atual
                val chave = pr.palavrasChave && f.palavras[i].forte
                val cor = when (estilo) {
                    "cinematografico" -> if (ativo || atual < 0) Color.WHITE else Color.argb(170, 255, 255, 255)
                    "publicitario" -> Color.WHITE
                    else -> if (ativo || chave) corDestaque else Color.WHITE
                }
                if (estilo == "publicitario" && ativo) {
                    c.drawRoundRect(
                        RectF(x - tam * 0.15f, y - tam * 0.92f, x + larg[i] + tam * 0.15f, y + tam * 0.24f),
                        tam * 0.18f, tam * 0.18f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = corDestaque },
                    )
                }
                val crescer = ativo && estilo == "viral"
                if (crescer) {
                    c.save()
                    c.scale(1.08f, 1.08f, x + larg[i] / 2f, y - tam * 0.35f)
                }
                if (contorno) {
                    p.style = Paint.Style.STROKE
                    p.strokeWidth = tam * 0.16f
                    p.strokeJoin = Paint.Join.ROUND
                    p.color = Color.BLACK
                    c.drawText(textos[i], x, y, p)
                    p.style = Paint.Style.FILL
                } else {
                    p.setShadowLayer(tam * 0.12f, 0f, tam * 0.04f, Color.argb(200, 0, 0, 0))
                }
                p.color = cor
                c.drawText(textos[i], x, y, p)
                p.clearShadowLayer()
                if (crescer) c.restore()
                x += larg[i] + espaco
            }
            y += alturaLinha
        }
    }

    private fun desenharDestaque(c: Canvas, d: Destaque, passo: Int) {
        val s = floatArrayOf(0.6f, 0.8f, 0.95f, 1f, 1f, 1f)[passo]
        val alfa = (floatArrayOf(1f, 1f, 1f, 1f, 0.66f, 0.33f)[passo] * 255).toInt()
        val cy = h * 0.36f + barra
        val cor = if (corDestaque == Color.WHITE) ROXO else corDestaque
        c.save()
        c.scale(s, s, w / 2f, cy)
        when (d.tipo) {
            "emoji" -> {
                val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = w * 0.22f
                    textAlign = Paint.Align.CENTER
                    alpha = alfa
                }
                c.drawText(d.texto, w / 2f, cy + w * 0.08f, p)
            }
            "seta" -> {
                // Seta curta logo acima da legenda, apontando para ela.
                val yLegenda = when (pr.posicaoLegenda) {
                    "cima" -> h * 0.22f + barra
                    "meio" -> h * 0.5f
                    "meio_baixo" -> h * 0.64f
                    else -> h * 0.76f - barra * 0.5f
                }
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = cor
                    alpha = alfa
                    style = Paint.Style.STROKE
                    strokeWidth = w * 0.022f
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    setShadowLayer(w * 0.01f, 0f, 0f, Color.argb(150, 0, 0, 0))
                }
                val x = w / 2f
                val y1 = yLegenda - w * 0.12f
                val y0 = y1 - w * 0.12f
                c.drawLine(x, y0, x, y1, p)
                c.drawPath(Path().apply {
                    moveTo(x - w * 0.05f, y1 - w * 0.05f)
                    lineTo(x, y1)
                    lineTo(x + w * 0.05f, y1 - w * 0.05f)
                }, p)
            }
            else -> {
                val texto = d.texto.uppercase()
                val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = w * if (d.tipo == "numero") 0.14f else 0.10f
                    typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                var largura = tp.measureText(texto)
                if (largura > w * 0.8f) {
                    tp.textSize *= w * 0.8f / largura
                    largura = tp.measureText(texto)
                }
                val pad = tp.textSize * 0.35f
                val ret = RectF(
                    w / 2f - largura / 2f - pad, cy - tp.textSize * 0.85f - pad * 0.6f,
                    w / 2f + largura / 2f + pad, cy + tp.textSize * 0.2f + pad * 0.6f,
                )
                val raio = tp.textSize * 0.25f
                val claro = Color.red(cor) * 0.299 + Color.green(cor) * 0.587 + Color.blue(cor) * 0.114 > 160
                val fundo = Paint(Paint.ANTI_ALIAS_FLAG)
                when (pr.fundoGrafico) {
                    "inclinado" -> {
                        c.rotate(-3f, w / 2f, cy)
                        fundo.color = cor
                        fundo.alpha = alfa
                        c.drawRoundRect(ret, raio, raio, fundo)
                        tp.color = if (claro) Color.BLACK else Color.WHITE
                    }
                    "vidro" -> {
                        fundo.color = Color.argb(150, 0, 0, 0)
                        fundo.alpha = (150 * alfa) / 255
                        c.drawRoundRect(ret, raio, raio, fundo)
                        val borda = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = tp.textSize * 0.05f
                            color = cor
                            alpha = alfa
                        }
                        c.drawRoundRect(ret, raio, raio, borda)
                        tp.color = Color.WHITE
                    }
                    "contorno" -> {
                        val contorno = TextPaint(tp).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = tp.textSize * 0.14f
                            strokeJoin = Paint.Join.ROUND
                            color = Color.BLACK
                            alpha = alfa
                        }
                        c.drawText(texto, w / 2f, cy, contorno)
                        tp.color = cor
                    }
                    "faixa" -> {
                        fundo.color = cor
                        fundo.alpha = alfa
                        c.drawRoundRect(
                            RectF(ret.left + pad * 0.5f, cy + tp.textSize * 0.12f, ret.right - pad * 0.5f, cy + tp.textSize * 0.24f),
                            raio, raio, fundo,
                        )
                        tp.color = Color.WHITE
                        tp.setShadowLayer(tp.textSize * 0.08f, 0f, 0f, Color.argb(200, 0, 0, 0))
                    }
                    else -> {
                        fundo.color = cor
                        fundo.alpha = alfa
                        c.drawRoundRect(ret, raio, raio, fundo)
                        tp.color = if (claro) Color.BLACK else Color.WHITE
                    }
                }
                tp.alpha = alfa
                c.drawText(texto, w / 2f, cy, tp)
            }
        }
        c.restore()
    }

    private fun caixa(c: Canvas, texto: String, topo: Float, fundo: Int, tamanho: Float) {
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = tamanho
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
        }
        val largura = (w * 0.80f).toInt()
        val layout = StaticLayout.Builder.obtain(texto, 0, texto.length, tp, largura)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(3)
            .build()
        val pad = w * 0.035f
        c.drawRoundRect(
            RectF(w * 0.10f - pad, topo - pad, w * 0.90f + pad, topo + layout.height + pad),
            w * 0.03f, w * 0.03f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fundo },
        )
        c.save()
        c.translate(w * 0.10f, topo)
        layout.draw(c)
        c.restore()
    }
}

class CamadaVideo(private val d: Desenhista) : BitmapOverlay() {
    override fun getBitmap(presentationTimeUs: Long): Bitmap = d.quadro(presentationTimeUs)
}

/**
 * Zoom em alguns momentos, não em toda frase: aproxima suavemente no começo de uma frase,
 * segura uns 2,5 segundos, volta, e espera pelo menos 4 segundos até o próximo.
 */
fun criarZoom(pr: Projeto, frases: List<Frase>, destaques: List<Destaque>): MatrixTransformation? {
    if (!pr.zoom) return null
    val nivel = when (pr.intensidadeZoom) { "suave" -> 1.06f; "forte" -> 1.18f; else -> 1.11f }
    val cinema = pr.estilo == "cinematografico"
    val inicios = mutableListOf<Double>()
    val fins = mutableListOf<Double>()
    var livreEm = 1.5
    for (f in frases) {
        if (f.inicio >= livreEm) {
            inicios += f.inicio
            fins += f.inicio + 2.6
            livreEm = f.inicio + 2.6 + 4.0
        }
    }
    val tremer = if (pr.tremida) destaques.map { it.inicio }.toDoubleArray() else DoubleArray(0)
    return MatrixTransformation { tempoUs ->
        val t = tempoUs / 1_000_000.0
        var z = if (cinema) {
            1f + (nivel - 1f) * ((t % 12.0) / 12.0).toFloat()
        } else {
            var v = 1f
            for (i in inicios.indices) {
                if (t < inicios[i]) break
                if (t <= fins[i] + 0.35) {
                    val e = when {
                        t < inicios[i] + 0.35 -> (t - inicios[i]) / 0.35
                        t > fins[i] -> 1.0 - (t - fins[i]) / 0.35
                        else -> 1.0
                    }.coerceIn(0.0, 1.0)
                    v = 1f + (nivel - 1f) * (e * e * (3 - 2 * e)).toFloat()
                }
            }
            v
        }
        val m = Matrix()
        var tremor = -1.0
        for (d in tremer) if (t >= d && t < d + 0.3) tremor = d
        if (tremor >= 0) {
            z = maxOf(z, 1.05f)
            val dt = t - tremor
            val amp = 0.012 * (1.0 - dt / 0.3)
            m.postScale(z, z)
            m.postTranslate((sin(dt * 90) * amp).toFloat(), (cos(dt * 70) * amp).toFloat())
        } else {
            m.postScale(z, z)
        }
        m
    }
}
