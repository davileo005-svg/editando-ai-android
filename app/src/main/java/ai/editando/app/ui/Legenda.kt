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
        if (tit) caixa(c, titulo.uppercase(), h * 0.13f + barra, Color.argb(150, 0, 0, 0), w * 0.064f)
        if (cha) caixa(c, pr.textoChamada, h * 0.40f, ROXO, w * 0.062f)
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
        val espaco = p.measureText(" ")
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
        val cy = h * 0.40f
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
                val cor = if (corDestaque == Color.WHITE) ROXO else corDestaque
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = cor
                    alpha = alfa
                    style = Paint.Style.STROKE
                    strokeWidth = w * 0.028f
                    strokeCap = Paint.Cap.ROUND
                }
                val x = w / 2f
                val y0 = cy - w * 0.02f
                val y1 = cy + w * 0.16f
                c.drawLine(x, y0, x, y1, p)
                val ponta = Path().apply {
                    moveTo(x - w * 0.07f, y1 - w * 0.07f)
                    lineTo(x, y1)
                    lineTo(x + w * 0.07f, y1 - w * 0.07f)
                }
                c.drawPath(ponta, p)
                val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = w * 0.075f
                    typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                    color = Color.WHITE
                    alpha = alfa
                    setShadowLayer(w * 0.012f, 0f, 0f, Color.argb(200, 0, 0, 0))
                }
                c.drawText(d.texto.uppercase(), x, y0 - w * 0.04f, tp)
            }
            else -> {
                val fundo = if (corDestaque == Color.WHITE) ROXO else corDestaque
                val claro = Color.red(fundo) * 0.299 + Color.green(fundo) * 0.587 + Color.blue(fundo) * 0.114 > 160
                val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = w * if (d.tipo == "numero") 0.15f else 0.11f
                    typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                    color = if (claro) Color.BLACK else Color.WHITE
                    alpha = alfa
                }
                val texto = d.texto.uppercase()
                var largura = tp.measureText(texto)
                if (largura > w * 0.8f) {
                    tp.textSize *= w * 0.8f / largura
                    largura = tp.measureText(texto)
                }
                val pad = tp.textSize * 0.35f
                c.rotate(-3f, w / 2f, cy)
                c.drawRoundRect(
                    RectF(w / 2f - largura / 2f - pad, cy - tp.textSize * 0.85f - pad * 0.6f, w / 2f + largura / 2f + pad, cy + tp.textSize * 0.2f + pad * 0.6f),
                    tp.textSize * 0.25f, tp.textSize * 0.25f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fundo; alpha = alfa },
                )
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

/** Zoom no ritmo da fala (troca o enquadramento a cada frase) e tremida nos destaques. */
fun criarZoom(pr: Projeto, frases: List<Frase>, destaques: List<Destaque>): MatrixTransformation? {
    if (!pr.zoom) return null
    val nivel = when (pr.intensidadeZoom) { "suave" -> 1.06f; "forte" -> 1.2f; else -> 1.12f }
    val trocas = frases.map { it.inicio }.toDoubleArray()
    val tremer = if (pr.tremida) destaques.map { it.inicio }.toDoubleArray() else DoubleArray(0)
    val cinema = pr.estilo == "cinematografico"
    return MatrixTransformation { tempoUs ->
        val t = tempoUs / 1_000_000.0
        var z = if (cinema) {
            1f + (nivel - 1f) * ((t % 10.0) / 10.0).toFloat()
        } else {
            var k = -1
            for (i in trocas.indices) if (trocas[i] <= t) k = i else break
            val alvo = if (k >= 0 && k % 2 == 1) nivel else 1f
            val antes = if (k >= 1 && (k - 1) % 2 == 1) nivel else 1f
            val dt = if (k >= 0) (t - trocas[k]).toFloat() else 1f
            antes + (alvo - antes) * (dt / 0.12f).coerceIn(0f, 1f)
        }
        val m = Matrix()
        var tremor = -1.0
        for (d in tremer) if (t >= d && t < d + 0.3) tremor = d
        if (tremor >= 0) {
            z = maxOf(z, 1.05f)
            val dt = t - tremor
            val amp = 0.014 * (1.0 - dt / 0.3)
            m.postScale(z, z)
            m.postTranslate((sin(dt * 90) * amp).toFloat(), (cos(dt * 70) * amp).toFloat())
        } else {
            m.postScale(z, z)
        }
        m
    }
}
