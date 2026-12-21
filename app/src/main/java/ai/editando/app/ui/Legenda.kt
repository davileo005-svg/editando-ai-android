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
private const val LIMAO_LEG = 0xFFD7FF3A.toInt()

/** Os visuais "palavra" e "revista" pedem frases de outro tamanho do que o estilo. */
fun estiloDasFrases(pr: Projeto): String = when (pr.visualLegenda) {
    "revista" -> "clean"
    "palavra" -> "viral"
    else -> pr.estilo
}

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
    private val cenas: List<Cena> = emptyList(),
    private val leve: Boolean = false,
) {
    private val estilo = pr.estilo
    /**
     * Medida base dos textos: a largura no 9:16. Em 1:1, 4:5 e 16:9 a legenda fica
     * do mesmo tamanho em relação à pessoa (não cresce só porque o vídeo é mais largo).
     */
    private val u: Float = minOf(w.toFloat(), h * 0.62f)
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
    private val chamada = pr.chamadaFinal && pr.textoChamada.isNotBlank() && duracaoS > 1.5
    private val base = criarBase()
    private val telas = arrayOf(
        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888),
        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888),
    )
    private var qual = 0
    private var chave = ""
    private var popPasso = 3
    private val motion = DesenhoMotion(
        w, h, pr.fundoMotion != "escuro",
        if (pr.posicaoLegenda == "cima") h * 0.50f else h * 0.06f + barra,
    )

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
                textSize = u * 0.036f
                typeface = Typeface.DEFAULT_BOLD
                setShadowLayer(u * 0.006f, 0f, 0f, Color.argb(160, 0, 0, 0))
                textAlign = Paint.Align.RIGHT
            }
            val margem = u * 0.045f
            val y = if (pr.posicaoMarca == "cima") margem + tp.textSize + barra else h - margem - barra
            c.drawText(pr.textoMarca, w - margem, y, tp)
        }
        return b
    }

    @Synchronized
    fun quadro(tempoUs: Long): Bitmap {
        val t = tempoUs / 1_000_000.0
        // título: aparece e some no tempo que a pessoa escolheu
        val ct = pr.configTitulo
        val tit = titulo.isNotBlank() && t >= ct.inicio && t < ct.inicio + ct.duracao
        // chamada: aparece X segundos antes do fim e fica o tempo escolhido
        val cc = pr.configChamada
        val iniCha = (duracaoS - cc.inicio).coerceAtLeast(0.0)
        val cha = chamada && t >= iniCha && t < iniCha + cc.duracao
        val passoTit = if (tit) ((t - ct.inicio) / 0.05).toInt().coerceIn(0, 3) else 3
        val passoCha = if (cha) ((t - iniCha) / 0.05).toInt().coerceIn(0, 3) else 3
        val fi = if (pr.legendas) fraseEm(t) else -1
        val wi = if (fi >= 0) frases[fi].palavras.indexOfLast { it.inicio <= t + 0.02 } else -1
        val di = destaques.indexOfLast { t >= it.inicio && t < it.inicio + 1.1 }
        val passo = if (di >= 0) passoAnimacao(t - destaques[di].inicio) else 0
        // Motion: durante uma cena o quadro muda sempre (animação fluida, 30 por segundo).
        val ci = cenas.indexOfFirst { t >= it.inicio && t < it.fim }
        val cena = if (ci >= 0) cenas[ci] else null
        val cheia = cena?.telaCheia == true
        // Redesenha as animações a 20 quadros por segundo (10 no modo compatível): fica fluido
        // e pesa bem menos para o celular do que redesenhar a tela inteira a cada quadro.
        val quadroMotion = if (cena != null) "m$ci:${(t * (if (leve) 10 else 20)).toLong()}" else ""
        // "Uma palavra por vez": a palavra entra com um pulo (4 passos em 0,12 s).
        popPasso = if (pr.visualLegenda == "palavra" && fi >= 0 && wi >= 0) {
            ((t - frases[fi].palavras[wi].inicio) / 0.04).toInt().coerceIn(0, 3)
        } else 3
        val nova = "$tit$passoTit|$cha$passoCha|$fi|$wi|$di|$passo|$quadroMotion|$popPasso"
        if (nova == chave) return telas[qual]
        chave = nova
        qual = 1 - qual
        val bmp = telas[qual]
        bmp.eraseColor(Color.TRANSPARENT)
        val c = Canvas(bmp)
        c.drawBitmap(base, 0f, 0f, null)
        if (di >= 0 && !tit && !cha && cena == null) desenharDestaque(c, destaques[di], passo)
        if (cena != null) {
            try {
                motion.desenhar(c, cena, t)
            } catch (_: Throwable) {
            }
        }
        if (fi >= 0 && !cheia) desenharFrase(c, frases[fi], wi)
        if (tit) desenharTitulo(c, w, h, u, barra, titulo.uppercase(), ct, passoTit)
        if (cha) desenharTitulo(c, w, h, u, barra, pr.textoChamada, cc, passoCha)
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

    private fun escalaLegenda(): Float = when (pr.tamanhoLegenda) { "pp" -> 0.5f; "p" -> 0.72f; "g" -> 1.25f; else -> 1f }
    private val lateral: Boolean get() = pr.posicaoLegenda == "esquerda" || pr.posicaoLegenda == "direita"
    /** Largura máxima de uma linha: metade da tela quando a legenda fica de lado. */
    private fun larguraMaxLegenda(): Float = if (lateral) w * 0.46f else w * 0.84f
    private fun xCentroLegenda(): Float = when (pr.posicaoLegenda) { "esquerda" -> w * 0.28f; "direita" -> w * 0.72f; else -> w / 2f }
    /** Onde começa cada linha: no meio, ou alinhada na esquerda/direita. */
    private fun inicioLinha(larguraLinha: Float): Float = when (pr.posicaoLegenda) {
        "esquerda" -> w * 0.05f
        "direita" -> w * 0.95f - larguraLinha
        else -> (w - larguraLinha) / 2f
    }
    /** Fonte escolhida pela pessoa (se já baixou), senão a do estilo. */
    private fun fonteLegenda(padrao: Typeface): Typeface = FontesLegenda.tipo(pr.fonteLegenda) ?: padrao

    private fun centroLegenda(): Float = when (pr.posicaoLegenda) {
        "cima" -> h * 0.22f + barra
        "meio", "esquerda", "direita" -> h * 0.5f
        "meio_baixo" -> h * 0.64f
        else -> h * 0.76f - barra * 0.5f
    }

    // ---- Zona segura: a legenda nunca passa da borda do vídeo nem fica por baixo
    // dos botões do TikTok/Reels, em qualquer posição, tamanho, zoom ou câmera seguindo o rosto.
    private val seguroTopo: Float get() = h * 0.07f + barra
    private val seguroBase: Float get() = h * 0.86f - barra
    /** Altura máxima do bloco de legenda (se passar, as letras diminuem). */
    private val alturaMaxLegenda: Float get() = (seguroBase - seguroTopo) * (if (lateral) 0.8f else 0.42f)
    /** Centro da legenda empurrado para dentro da zona segura. */
    private fun centroSeguro(centro: Float, altura: Float): Float {
        val meia = altura / 2f
        val lo = seguroTopo + meia
        val hi = seguroBase - meia
        return if (lo > hi) (seguroTopo + seguroBase) / 2f else centro.coerceIn(lo, hi)
    }
    /** Quebra as palavras em linhas que cabem na largura. */
    private fun quebrar(larg: List<Float>, espaco: Float, max: Float): List<MutableList<Int>> {
        val linhas = mutableListOf(mutableListOf<Int>())
        var lw = 0f
        for (i in larg.indices) {
            val soma = larg[i] + if (linhas.last().isEmpty()) 0f else espaco
            if (lw + soma > max && linhas.last().isNotEmpty()) { linhas += mutableListOf(i); lw = larg[i] } else { linhas.last() += i; lw += soma }
        }
        return linhas
    }

    private fun corChave(): Int = if (pr.corDestaque == "padrao") LIMAO_LEG else corDestaque

    /** Visual "Uma palavra por vez": só a palavra falada, enorme, com um pulo ao entrar. */
    private fun desenharPalavraSolo(c: Canvas, f: Frase, atual: Int) {
        val i = if (atual in f.palavras.indices) atual else f.palavras.lastIndex
        val pw = f.palavras[i]
        var txt = pw.texto.trim().trim(',', '.', ';', ':')
        if (pr.caixaAlta) txt = txt.uppercase()
        if (txt.isEmpty()) return
        val escala = escalaLegenda()
        val chave = pr.palavrasChave && pw.forte
        val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonteLegenda(TiposMotion.titulo())
            textSize = u * 0.09f * escala * (if (chave) 1.15f else 1f)
            textAlign = Paint.Align.CENTER
        }
        // sobra espaço para o contorno e para o "pulo" da palavra ao entrar
        val larg = p.measureText(txt) + p.textSize * 0.15f
        val maxPalavra = larguraMaxLegenda() * 0.96f
        if (larg > maxPalavra) p.textSize = p.textSize * maxPalavra / larg
        val cx = xCentroLegenda()
        val y = centroSeguro(centroLegenda(), p.textSize * 1.45f) + p.textSize * 0.35f
        val pulo = floatArrayOf(1.28f, 1.12f, 1.03f, 1f)[popPasso]
        c.save()
        c.scale(pulo, pulo, cx, y - p.textSize * 0.35f)
        p.style = Paint.Style.STROKE
        p.strokeWidth = p.textSize * 0.15f
        p.strokeJoin = Paint.Join.ROUND
        p.color = Color.BLACK
        c.drawText(txt, cx, y, p)
        p.style = Paint.Style.FILL
        p.color = if (chave) corChave() else Color.WHITE
        c.drawText(txt, cx, y, p)
        c.restore()
    }

    /**
     * Visual "Revista": as palavras comuns em itálico fino e a palavra principal enorme
     * e colorida, em linhas separadas (igual às legendas que estão em alta).
     */
    private fun desenharRevista(c: Canvas, f: Frase, atual: Int) {
        val ps = f.palavras
        if (ps.isEmpty()) return
        val limpas = ps.map { it.texto.trim().trim(',', '.', ';', ':', '!', '?') }
        val iChave = ps.indexOfFirst { it.forte }.takeIf { it >= 0 }
            ?: limpas.indices.maxByOrNull { limpas[it].count { ch -> ch.isLetterOrDigit() } } ?: 0
        val escala = escalaLegenda()
        val serifa = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = TiposMotion.serifa()
            textSize = u * 0.058f * escala
            textAlign = Paint.Align.CENTER
            color = Color.WHITE
            setShadowLayer(u * 0.012f, 0f, u * 0.003f, Color.argb(190, 0, 0, 0))
        }
        val grande = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonteLegenda(TiposMotion.titulo())
            textSize = u * 0.112f * escala
            textAlign = Paint.Align.CENTER
            color = corChave()
            setShadowLayer(u * 0.016f, 0f, u * 0.004f, Color.argb(170, 0, 0, 0))
        }
        val visivel = { k: Int -> atual < 0 || k <= atual }
        val antes = (0 until iChave).filter(visivel).joinToString(" ") { limpas[it].lowercase() }
        val depois = (iChave + 1 until ps.size).filter(visivel).joinToString(" ") { limpas[it].lowercase() }
        var chaveTxt = limpas[iChave]
        chaveTxt = if (pr.caixaAlta) chaveTxt.uppercase() else chaveTxt.lowercase()
        val maxW = larguraMaxLegenda() * 1.04f
        val lg = grande.measureText(chaveTxt)
        if (lg > maxW) grande.textSize = grande.textSize * maxW / lg
        for (tp in listOf(serifa)) {
            val maior = maxOf(tp.measureText(antes), tp.measureText(depois))
            if (maior > maxW) tp.textSize = tp.textSize * maxW / maior
        }
        val cx = xCentroLegenda()
        var hs = serifa.textSize * 1.18f
        var hg = grande.textSize * 0.95f
        var total = (if (antes.isNotEmpty()) hs else 0f) + hg + (if (depois.isNotEmpty()) hs else 0f)
        if (total > alturaMaxLegenda) {
            val f = alturaMaxLegenda / total
            serifa.textSize *= f; grande.textSize *= f
            hs *= f; hg *= f; total *= f
        }
        var y = centroSeguro(centroLegenda(), total + grande.textSize * 0.2f) - total / 2f
        if (antes.isNotEmpty()) {
            y += hs
            c.drawText(antes, cx, y - serifa.textSize * 0.2f, serifa)
        }
        y += hg
        if (visivel(iChave)) c.drawText(chaveTxt, cx, y - grande.textSize * 0.12f, grande)
        if (depois.isNotEmpty()) {
            y += hs
            c.drawText(depois, cx, y - serifa.textSize * 0.15f, serifa)
        }
    }

    /** Visual "Caixa na palavra": a palavra falada ganha uma caixa colorida atrás. */
    private fun desenharCaixa(c: Canvas, f: Frase, atual: Int) {
        val escala = escalaLegenda()
        var tam = u * 0.068f * escala
        val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonteLegenda(TiposMotion.titulo())
            textSize = tam
        }
        val textos = f.palavras.map { val s = it.texto.trim(); if (pr.caixaAlta) s.uppercase() else s }
        var esp = 0f
        var larg: List<Float> = emptyList()
        var linhas: List<MutableList<Int>> = emptyList()
        // diminui as letras até caber (palavra comprida ou frase longa) dentro da zona segura
        for (tentativa in 0 until 6) {
            p.textSize = tam
            esp = p.measureText(" ") + tam * 0.12f
            larg = textos.map { p.measureText(it) }
            val max = larguraMaxLegenda() - tam * 0.4f
            linhas = quebrar(larg, esp, max)
            val maior = larg.maxOrNull() ?: 0f
            val fator = minOf(if (maior > max) max / maior else 1f, alturaMaxLegenda / (tam * 1.3f * linhas.size))
            if (fator >= 0.999f) break
            tam *= fator.coerceAtLeast(0.7f)
        }
        val alt = tam * 1.3f
        var y = centroSeguro(centroLegenda(), alt * linhas.size) - alt * linhas.size / 2f + tam * 0.95f
        val cor = corChave()
        val claro = Color.red(cor) * 0.299 + Color.green(cor) * 0.587 + Color.blue(cor) * 0.114 > 160
        for (linha in linhas) {
            val lwl = linha.sumOf { larg[it].toDouble() }.toFloat() + esp * (linha.size - 1)
            var x = inicioLinha(lwl)
            for (i in linha) {
                val ativo = i == atual
                if (ativo) {
                    val pad = tam * 0.16f
                    c.drawRoundRect(
                        RectF(x - pad, y - tam * 0.9f, x + larg[i] + pad, y + tam * 0.24f),
                        tam * 0.2f, tam * 0.2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cor },
                    )
                    p.clearShadowLayer()
                    p.color = if (claro) Color.BLACK else Color.WHITE
                } else {
                    p.setShadowLayer(tam * 0.14f, 0f, tam * 0.04f, Color.argb(210, 0, 0, 0))
                    p.color = Color.WHITE
                }
                c.drawText(textos[i], x, y, p)
                x += larg[i] + esp
            }
            y += alt
        }
    }

    private fun desenharFrase(c: Canvas, f: Frase, atual: Int) {
        when (pr.visualLegenda) {
            "palavra" -> { desenharPalavraSolo(c, f, atual); return }
            "revista" -> { desenharRevista(c, f, atual); return }
            "caixa" -> { desenharCaixa(c, f, atual); return }
        }
        val escala = escalaLegenda()
        var tam = u * escala * when (estilo) {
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
            typeface = fonteLegenda(
                when (estilo) {
                    "cinematografico" -> Typeface.create(Typeface.SERIF, Typeface.NORMAL)
                    "podcast", "clean" -> Typeface.create("sans-serif-medium", Typeface.NORMAL)
                    else -> Typeface.create("sans-serif-black", Typeface.BOLD)
                },
            )
        }
        // Espaço entre palavras: maior nos estilos com contorno grosso, para não grudar.
        var espaco = 0f
        var larg: List<Float> = emptyList()
        var linhas: List<MutableList<Int>> = emptyList()
        // diminui as letras até caber (palavra comprida ou frase longa) dentro da zona segura;
        // a folga na largura cobre o contorno, a caixa e o "crescer" da palavra falada
        for (tentativa in 0 until 6) {
            p.textSize = tam
            espaco = p.measureText(" ") + tam * (if (estilo == "viral" || estilo == "publicitario") 0.09f else 0.04f)
            larg = textos.map { p.measureText(it) }
            val maxLinha = larguraMaxLegenda() - tam * (if (estilo == "podcast") 0.9f else 0.4f)
            linhas = quebrar(larg, espaco, maxLinha)
            val maior = larg.maxOrNull() ?: 0f
            val fator = minOf(if (maior > maxLinha) maxLinha / maior else 1f, alturaMaxLegenda / (tam * 1.22f * linhas.size))
            if (fator >= 0.999f) break
            tam *= fator.coerceAtLeast(0.7f)
        }
        val alturaLinha = tam * 1.22f
        val centroY = centroSeguro(centroLegenda(), alturaLinha * linhas.size + tam * 0.4f)
        val topo = centroY - alturaLinha * linhas.size / 2f
        if (estilo == "podcast") {
            val maior = linhas.maxOf { l -> l.sumOf { larg[it].toDouble() }.toFloat() + espaco * (l.size - 1) }
            val pad = tam * 0.45f
            val esq = inicioLinha(maior)
            c.drawRoundRect(
                RectF(esq - pad, topo - pad * 0.6f, esq + maior + pad, topo + alturaLinha * linhas.size + pad * 0.4f),
                tam * 0.3f, tam * 0.3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(175, 0, 0, 0) },
            )
        }
        var y = topo + tam * 0.95f
        val contorno = estilo == "viral" || estilo == "publicitario"
        for (linha in linhas) {
            val larguraLinha = linha.sumOf { larg[it].toDouble() }.toFloat() + espaco * (linha.size - 1)
            var x = inicioLinha(larguraLinha)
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
        // Adesivo pequeno no canto de cima, alternando os lados: não tampa rosto nem legenda.
        val s = floatArrayOf(0.6f, 1.08f, 0.97f, 1f, 1f, 1f)[passo]
        val alfa = (floatArrayOf(1f, 1f, 1f, 1f, 0.66f, 0.33f)[passo] * 255).toInt()
        val cor = if (corDestaque == Color.WHITE) ROXO else corDestaque
        val direita = destaques.indexOf(d) % 2 == 0
        if (d.tipo == "seta") {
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
                strokeWidth = u * 0.016f
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                setShadowLayer(u * 0.01f, 0f, 0f, Color.argb(150, 0, 0, 0))
            }
            val x = if (direita) w * 0.80f else w * 0.20f
            val y1 = yLegenda - u * 0.10f
            val y0 = y1 - u * 0.08f
            c.save()
            c.scale(s, s, x, y1)
            c.drawLine(x, y0, x, y1, p)
            c.drawPath(Path().apply {
                moveTo(x - u * 0.035f, y1 - u * 0.035f)
                lineTo(x, y1)
                lineTo(x + u * 0.035f, y1 - u * 0.035f)
            }, p)
            c.restore()
            return
        }
        val emoji = d.tipo == "emoji"
        val texto = if (emoji) d.texto else d.texto.uppercase()
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = u * when (d.tipo) { "emoji" -> 0.10f; "numero" -> 0.072f; else -> 0.056f }
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        var largura = tp.measureText(texto)
        if (largura > u * 0.40f) {
            tp.textSize *= u * 0.40f / largura
            largura = tp.measureText(texto)
        }
        val pad = if (emoji) 0f else tp.textSize * 0.42f
        val margem = u * 0.06f
        val cy = h * 0.17f + barra
        val esq = if (direita) w - margem - largura - 2 * pad else margem
        val ret = RectF(esq, cy - tp.textSize * 0.80f - pad * 0.5f, esq + largura + 2 * pad, cy + tp.textSize * 0.22f + pad * 0.5f)
        val raio = tp.textSize * 0.28f
        val claro = Color.red(cor) * 0.299 + Color.green(cor) * 0.587 + Color.blue(cor) * 0.114 > 160
        c.save()
        val giro = when {
            emoji -> if (direita) 8f else -8f
            pr.fundoGrafico == "inclinado" -> if (direita) 5f else -5f
            else -> 0f
        }
        c.rotate(giro, ret.centerX(), ret.centerY())
        c.scale(s, s, ret.centerX(), ret.centerY())
        val tx = esq + pad
        if (emoji) {
            tp.alpha = alfa
            c.drawText(texto, tx, cy, tp)
            c.restore()
            return
        }
        val fundo = Paint(Paint.ANTI_ALIAS_FLAG)
        val sombra = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb((90 * alfa) / 255, 0, 0, 0) }
        when (pr.fundoGrafico) {
            "vidro" -> {
                fundo.color = Color.argb((150 * alfa) / 255, 0, 0, 0)
                c.drawRoundRect(ret, raio, raio, fundo)
                c.drawRoundRect(ret, raio, raio, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = tp.textSize * 0.06f
                    color = cor
                    alpha = alfa
                })
                tp.color = Color.WHITE
            }
            "contorno" -> {
                c.drawText(texto, tx, cy, TextPaint(tp).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = tp.textSize * 0.16f
                    strokeJoin = Paint.Join.ROUND
                    color = Color.BLACK
                    alpha = alfa
                })
                tp.color = cor
            }
            "faixa" -> {
                fundo.color = cor
                fundo.alpha = alfa
                c.drawRoundRect(RectF(tx, cy + tp.textSize * 0.10f, tx + largura, cy + tp.textSize * 0.22f), raio * 0.3f, raio * 0.3f, fundo)
                tp.color = Color.WHITE
                tp.setShadowLayer(tp.textSize * 0.10f, 0f, 0f, Color.argb(200, 0, 0, 0))
            }
            else -> {
                val off = tp.textSize * 0.08f
                c.drawRoundRect(RectF(ret.left + off, ret.top + off, ret.right + off, ret.bottom + off), raio, raio, sombra)
                fundo.color = cor
                fundo.alpha = alfa
                c.drawRoundRect(ret, raio, raio, fundo)
                tp.color = if (claro) Color.BLACK else Color.WHITE
            }
        }
        tp.alpha = alfa
        c.drawText(texto, tx, cy, tp)
        c.restore()
    }
}

/**
 * Relógio de um trecho do vídeo final. Cada trecho (entre dois cortes) recebe o seu:
 * o primeiro quadro que chega marca o começo do trecho, e dali em diante conta o tempo
 * a partir de onde o trecho começa no vídeo final. Assim a legenda não vai se atrasando
 * a cada corte (o tempo que o Media3 entrega pode vir com deslocamento errado com 1,2x).
 */
class RelogioTrecho(private val inicioSaidaUs: Long) {
    @Volatile private var base = Long.MIN_VALUE
    fun us(tsUs: Long): Long {
        if (base == Long.MIN_VALUE) {
            synchronized(this) { if (base == Long.MIN_VALUE) base = tsUs }
        }
        return inicioSaidaUs + (tsUs - base)
    }
}

class CamadaVideo(private val d: Desenhista, private val relogio: RelogioTrecho? = null) : BitmapOverlay() {
    override fun getBitmap(presentationTimeUs: Long): Bitmap = d.quadro(relogio?.us(presentationTimeUs) ?: presentationTimeUs)
}

/** Faz um efeito de matriz (zoom, rosto) usar o relógio do trecho. */
fun comRelogio(m: MatrixTransformation, r: RelogioTrecho): MatrixTransformation =
    MatrixTransformation { ts -> m.getMatrix(r.us(ts)) }

/**
 * Zoom em alguns momentos, não em toda frase: aproxima suavemente no começo de uma frase,
 * segura uns 2,5 segundos, volta, e espera pelo menos 4 segundos até o próximo.
 */
fun criarZoom(
    pr: Projeto,
    frases: List<Frase>,
    destaques: List<Destaque>,
    rosto: TrilhaRosto? = null,
    fx: Float = 1f,
    fy: Float = 1f,
): MatrixTransformation? {
    if (!pr.zoom && rosto == null) return null
    // Seguindo o rosto, o vídeo fica sempre um pouco mais perto: sobra espaço para a câmera andar.
    // seguir uma pessoa: aproxima para ter espaço de acompanhar; "mostrar todos" não aproxima
    val seguir = rosto != null && pr.quemSeguir != "todos"
    // Quanto a câmera aproxima para ter espaço de seguir: Suave pouco, Forte bastante (rosto grande na tela).
    val base = if (!seguir) 1f else when (pr.nivelRosto) { "suave" -> 1.15f; "forte" -> 1.45f; else -> 1.28f }
    // Onde o rosto fica na tela (como nos vídeos de referência: centralizado e na parte de cima).
    // Em coordenadas da GPU (y para cima): 0,22 ≈ olhos a 39% da altura, a partir do topo.
    val alvoY = if (seguir) 0.22f else 0f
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
        var z = if (!pr.zoom) {
            1f
        } else if (cinema) {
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
        if (tremor >= 0) z = maxOf(z, 1.05f)
        val r = rosto?.em(t)
        var zb = base
        // Forte: o rosto fica sempre do mesmo tamanho (aproxima quando a pessoa se afasta e vice-versa)
        if (seguir && r != null && pr.nivelRosto == "forte") zb = (0.34f / (r[2] / fy).coerceAtLeast(0.05f)).coerceIn(1.3f, 1.9f)
        z *= zb
        m.postScale(z, z)
        // Câmera que segue o rosto: arrasta a imagem para o rosto ficar no ponto certo da tela,
        // até o limite do zoom (nunca mostra borda preta).
        if (r != null) {
            val p = Rosto.pontoSaida(r, fx, fy)
            val lim = z - 1f
            m.postTranslate((-z * p[0]).coerceIn(-lim, lim), (alvoY - z * p[1]).coerceIn(-lim, lim))
        }
        if (tremor >= 0) {
            val dt = t - tremor
            val amp = 0.012 * (1.0 - dt / 0.3)
            m.postTranslate((sin(dt * 90) * amp).toFloat(), (cos(dt * 70) * amp).toFloat())
        }
        m
    }
}
