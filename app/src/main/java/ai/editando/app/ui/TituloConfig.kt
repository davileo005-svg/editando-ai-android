package ai.editando.app.ui

import ai.editando.app.tr
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject

/**
 * Ajustes de um título (o do começo ou a chamada do final): quando aparece,
 * quanto tempo fica, fonte, posição, fundo e cores.
 * No título, [inicio] é o segundo em que aparece. Na chamada, é quantos segundos antes do fim.
 */
class ConfigTitulo(private val prefixo: String, inicioPadrao: Float, corFundoPadrao: String, maiusculasPadrao: Boolean) {
    var inicio by mutableStateOf(inicioPadrao)
    var duracao by mutableStateOf(3f)
    var fonte by mutableStateOf("padrao")
    var posicao by mutableStateOf("topo")
    var fundo by mutableStateOf("caixa")
    var corFundo by mutableStateOf(corFundoPadrao)
    var opacidade by mutableStateOf(70f)
    var corTexto by mutableStateOf("auto")
    /** Tamanho das letras em %, como entra na tela e se é tudo maiúsculo. */
    var tamanho by mutableStateOf(100f)
    var animacao by mutableStateOf("pulo")
    var maiusculas by mutableStateOf(maiusculasPadrao)

    /** Deixa pronto para um estilo. O texto da pessoa não muda. */
    fun usar(fonte: String = "padrao", fundo: String = "caixa", corFundo: String = "preto", corTexto: String = "auto", posicao: String = "topo", animacao: String = "pulo",
             tamanho: Float = 100f, maiusculas: Boolean = true, opacidade: Float = 100f, duracao: Float = 3.5f) {
        this.fonte = fonte; this.fundo = fundo; this.corFundo = corFundo; this.corTexto = corTexto; this.posicao = posicao; this.animacao = animacao
        this.tamanho = tamanho; this.maiusculas = maiusculas; this.opacidade = opacidade; this.duracao = duracao
        // a chamada entra, faz a animação inteira e sai um instante antes do vídeo acabar
        if (prefixo == "cha") { inicio = 3.8f; this.duracao = 3.6f }
    }

    /** Tudo junto numa linha: muda quando qualquer ajuste muda (para a prévia redesenhar). */
    fun chave(): String = "$inicio|$duracao|$fonte|$posicao|$fundo|$corFundo|$opacidade|$corTexto|$tamanho|$animacao|$maiusculas"

    fun paraJson(o: JSONObject) {
        o.put("${prefixo}Inicio", inicio.toDouble())
        o.put("${prefixo}Duracao", duracao.toDouble())
        o.put("${prefixo}Fonte", fonte)
        o.put("${prefixo}Posicao", posicao)
        o.put("${prefixo}Fundo", fundo)
        o.put("${prefixo}CorFundo", corFundo)
        o.put("${prefixo}Opacidade", opacidade.toDouble())
        o.put("${prefixo}CorTexto", corTexto)
        o.put("${prefixo}Tamanho", tamanho.toDouble())
        o.put("${prefixo}Animacao", animacao)
        o.put("${prefixo}Maiusculas", maiusculas)
    }

    fun deJson(o: JSONObject) {
        if (o.has("${prefixo}Inicio")) inicio = o.optDouble("${prefixo}Inicio", inicio.toDouble()).toFloat()
        if (o.has("${prefixo}Duracao")) duracao = o.optDouble("${prefixo}Duracao", duracao.toDouble()).toFloat()
        if (o.has("${prefixo}Fonte")) fonte = o.optString("${prefixo}Fonte", fonte)
        if (o.has("${prefixo}Posicao")) posicao = o.optString("${prefixo}Posicao", posicao)
        if (o.has("${prefixo}Fundo")) fundo = o.optString("${prefixo}Fundo", fundo)
        if (o.has("${prefixo}CorFundo")) corFundo = o.optString("${prefixo}CorFundo", corFundo)
        if (o.has("${prefixo}Opacidade")) opacidade = o.optDouble("${prefixo}Opacidade", opacidade.toDouble()).toFloat()
        if (o.has("${prefixo}CorTexto")) corTexto = o.optString("${prefixo}CorTexto", corTexto)
        if (o.has("${prefixo}Tamanho")) tamanho = o.optDouble("${prefixo}Tamanho", tamanho.toDouble()).toFloat()
        if (o.has("${prefixo}Animacao")) animacao = o.optString("${prefixo}Animacao", animacao)
        if (o.has("${prefixo}Maiusculas")) maiusculas = o.optBoolean("${prefixo}Maiusculas", maiusculas)
    }
}

object CoresTitulo {
    val FUNDO = listOf(
        "preto" to 0xFF000000.toInt(),
        "roxo" to 0xFF6F3FF5.toInt(),
        "branco" to 0xFFFFFFFF.toInt(),
        "amarelo" to 0xFFFFD60A.toInt(),
        "vermelho" to 0xFFE5383B.toInt(),
        "rosa" to 0xFFFF4FA3.toInt(),
        "azul" to 0xFF2F80ED.toInt(),
        "verde" to 0xFF21C46B.toInt(),
        "laranja" to 0xFFFF7A1A.toInt(),
        "limao" to 0xFFD7FF3A.toInt(),
        "creme" to 0xFFF6EBDD.toInt(),
        "marinho" to 0xFF10203F.toInt(),
    )
    val TEXTO = listOf(
        "auto" to 0,
        "branco" to 0xFFFFFFFF.toInt(),
        "preto" to 0xFF111111.toInt(),
        "amarelo" to 0xFFFFD60A.toInt(),
        "roxo" to 0xFFB79BFF.toInt(),
        "limao" to 0xFFD7FF3A.toInt(),
        "rosa" to 0xFFFF6FAE.toInt(),
        "vermelho" to 0xFFFF3B3B.toInt(),
        "azul" to 0xFF5AB0FF.toInt(),
        "laranja" to 0xFFFF9A3D.toInt(),
    )
    val FUNDOS = listOf(
        Escolha("caixa", tr("Caixa"), tr("Uma caixa com cantos arredondados do tamanho do texto.")),
        Escolha("linhas", tr("Caixa por linha"), tr("Cada linha ganha a sua caixa, como a letra com fundo do Instagram.")),
        Escolha("etiqueta", tr("Etiqueta torta"), tr("Uma caixa inclinada com sombra dura, como adesivo de promoção.")),
        Escolha("faixa", tr("Faixa inteira"), tr("Uma faixa de um lado ao outro do vídeo, estilo telejornal.")),
        Escolha("degrade", tr("Degradê"), tr("A caixa vai de uma cor para um tom mais escuro.")),
        Escolha("barra", tr("Barra do lado"), tr("Um risco colorido do lado esquerdo do texto, estilo reportagem.")),
        Escolha("nenhum", tr("Sem fundo"), tr("Só o texto, com um contorno para dar para ler em cima do vídeo.")),
        Escolha("borda", tr("Borda grossa"), tr("Letras com uma borda bem grossa na cor do fundo, estilo capa de YouTube.")),
        Escolha("sombra", tr("Sombra dura"), tr("Letras com uma sombra colorida deslocada, estilo cartaz.")),
        Escolha("neon", tr("Neon"), tr("Letras brilhando na cor do fundo, como letreiro.")),
    )
    /** Os que desenham uma caixa atrás das letras (e usam a força do fundo). */
    val COM_CAIXA = setOf("caixa", "linhas", "etiqueta", "faixa", "degrade")
    val ANIMACOES = listOf(
        Escolha("pulo", tr("Pulinho"), tr("Cresce, passa um pouco do tamanho e assenta.")),
        Escolha("subir", tr("Subindo"), tr("Sobe e aparece ao mesmo tempo.")),
        Escolha("descer", tr("Caindo"), tr("Cai de cima até o lugar.")),
        Escolha("lado", tr("De lado"), tr("Desliza da esquerda para o lugar.")),
        Escolha("zoom", tr("De perto"), tr("Começa gigante e encolhe até o lugar.")),
        Escolha("digitar", tr("Digitando"), tr("As letras aparecem uma a uma.")),
        Escolha("surgir", tr("Surgindo"), tr("Aparece suave, sem se mexer.")),
        Escolha("nenhuma", tr("Direto"), tr("Aparece de uma vez.")),
    )
    val POSICOES = listOf(
        Escolha("topo", tr("Em cima"), tr("Na parte de cima do vídeo, longe da legenda. O mais usado.")),
        Escolha("alto", tr("Um pouco abaixo"), tr("Abaixo do topo: não fica escondido pelos botões do TikTok e do Reels.")),
        Escolha("meio", tr("No meio"), tr("No meio da tela: chama muita atenção, mas cobre o rosto.")),
        Escolha("meio_baixo", tr("Meio-baixo"), tr("Entre o meio e embaixo, na altura do peito.")),
        Escolha("baixo", tr("Embaixo"), tr("Embaixo. Se a legenda também estiver embaixo, os dois podem se encostar.")),
    )

    fun fundo(id: String): Int = FUNDO.firstOrNull { it.first == id }?.second ?: Color.BLACK

    private fun clara(cor: Int): Boolean =
        (0.299 * Color.red(cor) + 0.587 * Color.green(cor) + 0.114 * Color.blue(cor)) / 255.0 > 0.6

    /** Cor do texto: a escolhida, ou (automático) a que dá para ler em cima do fundo. */
    fun texto(cfg: ConfigTitulo): Int {
        // na borda grossa a letra fica em cima da cor do fundo
        if (cfg.corTexto == "auto" && cfg.fundo == "borda") return if (clara(fundo(cfg.corFundo))) 0xFF111111.toInt() else Color.WHITE
        val escolhida = TEXTO.firstOrNull { it.first == cfg.corTexto }?.second ?: 0
        if (escolhida != 0) return escolhida
        val fundoVisivel = cfg.fundo in COM_CAIXA && cfg.opacidade >= 45f
        return if (fundoVisivel && clara(fundo(cfg.corFundo))) 0xFF111111.toInt() else Color.WHITE
    }
}

private const val PASSO_TITULO = 0.035
private const val POR_LETRA = 0.045

/** Muda enquanto o título está entrando ou saindo (para o quadro só ser redesenhado quando precisa). */
fun passoTitulo(cfg: ConfigTitulo, texto: String, dt: Double): Int {
    val entra = if (cfg.animacao == "digitar") texto.length * POR_LETRA + 0.1 else 0.4
    val sai = cfg.duracao - 0.2
    return when {
        dt >= sai -> 1000 + ((dt - sai) / PASSO_TITULO).toInt()
        dt < entra -> (dt / PASSO_TITULO).toInt()
        else -> 999
    }
}

/**
 * Desenha um título no quadro. [dt] é há quantos segundos ele apareceu (entrada e saída são animadas).
 * [u] é a medida base dos textos (largura do 9:16), [barra] a faixa do modo cinema.
 */
fun desenharTitulo(c: Canvas, w: Int, h: Int, u: Float, barra: Float, textoOriginal: String, cfg: ConfigTitulo, dt: Double) {
    val texto = textoOriginal.trim().let { if (cfg.maiusculas) it.uppercase() else it }
    if (texto.isEmpty()) return
    val corTexto = CoresTitulo.texto(cfg)
    val corFundo = CoresTitulo.fundo(cfg.corFundo)
    val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = corTexto
        textSize = u * 0.064f * cfg.tamanho / 100f
        typeface = FontesLegenda.tipo(cfg.fonte) ?: Typeface.create("sans-serif-black", Typeface.BOLD)
    }
    val faixa = cfg.fundo == "faixa"
    val largura = (w * (if (faixa) 0.86f else 0.80f)).toInt().coerceAtLeast(10)
    // palavra comprida demais para a largura: diminui a letra em vez de quebrar no meio
    val maiorPalavra = texto.split(' ', '\n').maxOf { tp.measureText(it) }
    if (maiorPalavra > largura) tp.textSize = tp.textSize * largura / maiorPalavra
    fun medir(l: Int = largura) = StaticLayout.Builder.obtain(texto, 0, texto.length, tp, l)
        .setAlignment(Layout.Alignment.ALIGN_CENTER)
        .setLineSpacing(0f, if (cfg.fundo == "linhas") 1.22f else 1f)
        .build()
    var lay = medir()
    // texto muito longo: diminui até ocupar no máximo um terço da tela
    var tentativas = 0
    while (lay.height > h * 0.34f && tentativas++ < 6) {
        tp.textSize = tp.textSize * 0.88f
        lay = medir()
    }
    // linhas do mesmo tamanho: estreita até um pouco antes de precisar de mais uma linha
    var larguraUsada = largura
    if (lay.lineCount > 1) {
        val n = lay.lineCount
        var l = largura
        while (l > largura * 0.45f) {
            l = (l * 0.95f).toInt()
            if (texto.split(' ', '\n').maxOf { tp.measureText(it) } > l) break
            val t = medir(l)
            if (t.lineCount > n) break
            lay = t
            larguraUsada = l
        }
    }
    val tam = tp.textSize
    val alt = lay.height.toFloat()
    val topo = when (cfg.posicao) {
        "alto" -> h * 0.19f + barra
        "meio" -> h * 0.5f - alt / 2f
        "meio_baixo" -> h * 0.66f - alt / 2f
        "baixo" -> h * 0.86f - alt - barra
        else -> h * 0.085f + barra
    }
    var maiorLinha = 0f
    for (i in 0 until lay.lineCount) maiorLinha = maxOf(maiorLinha, lay.getLineWidth(i))
    val esq = (w - larguraUsada) / 2f
    val pad = tam * 0.62f
    val meia = maiorLinha / 2f + pad * 1.25f
    val cx = w / 2f
    val cy = topo + alt / 2f

    // entrada e saída
    val e = (dt / 0.32).coerceIn(0.0, 1.0).toFloat()
    val falta = (1 - e) * (1 - e) * (1 - e)
    var alfa = 1f
    var dx = 0f
    var dy = 0f
    var z = 1f
    var letras = texto.length
    when (cfg.animacao) {
        "pulo" -> z = if (e < 0.45f) 0.7f + 0.38f * (e / 0.45f) else 1.08f - 0.08f * ((e - 0.45f) / 0.55f)
        "subir" -> { dy = h * 0.05f * falta; alfa = e }
        "descer" -> { dy = -(topo + alt + pad * 2) * falta }
        "lado" -> { dx = -w * falta }
        "zoom" -> { z = 1f + 1.2f * falta; alfa = e }
        "surgir" -> alfa = e
        "digitar" -> letras = (dt / POR_LETRA).toInt() + 1
    }
    val sai = ((dt - (cfg.duracao - 0.2)) / 0.2).coerceIn(0.0, 1.0).toFloat()
    if (cfg.animacao != "nenhuma") alfa *= 1f - sai
    if (alfa <= 0.01f) return
    val n = if (alfa < 0.99f) c.saveLayerAlpha(RectF(0f, 0f, w.toFloat(), h.toFloat()), (alfa * 255).toInt()) else c.save()
    c.translate(dx, dy)
    c.scale(z, z, cx, cy)
    if (cfg.fundo == "etiqueta") c.rotate(-3.5f, cx, cy)

    val a = (cfg.opacidade / 100f * 255).toInt().coerceIn(0, 255)
    fun tom(v: Float) = Color.argb(a, (Color.red(corFundo) * v).toInt(), (Color.green(corFundo) * v).toInt(), (Color.blue(corFundo) * v).toInt())
    val pincel = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tom(1f) }
    val caixa = RectF(cx - meia, topo - pad, cx + meia, topo + alt + pad)
    when (cfg.fundo) {
        "faixa" -> c.drawRect(0f, topo - pad * 1.3f, w.toFloat(), topo + alt + pad * 1.3f, pincel)
        "caixa" -> c.drawRoundRect(caixa, tam * 0.5f, tam * 0.5f, pincel)
        "degrade" -> {
            pincel.shader = android.graphics.LinearGradient(caixa.left, caixa.top, caixa.right, caixa.bottom, intArrayOf(tom(1f), tom(0.5f)), null, android.graphics.Shader.TileMode.CLAMP)
            c.drawRoundRect(caixa, tam * 0.5f, tam * 0.5f, pincel)
        }
        "etiqueta" -> {
            val o = tam * 0.16f
            c.drawRect(caixa.left + o, caixa.top + o, caixa.right + o, caixa.bottom + o, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(a * 6 / 10, 0, 0, 0) })
            c.drawRect(caixa, pincel)
        }
        "linhas" -> for (i in 0 until lay.lineCount) {
            val m = lay.getLineWidth(i) / 2f + tam * 0.42f
            c.drawRoundRect(RectF(cx - m, topo + lay.getLineTop(i) - tam * 0.10f, cx + m, topo + lay.getLineTop(i) + tam * 1.30f), tam * 0.26f, tam * 0.26f, pincel)
        }
        "barra" -> {
            val x = cx - maiorLinha / 2f - tam * 0.42f
            c.drawRoundRect(RectF(x - tam * 0.26f, topo, x, topo + alt), tam * 0.08f, tam * 0.08f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = corFundo })
        }
    }

    // As linhas são desenhadas uma a uma: digitando, as letras que faltam não mudam o lugar das outras.
    fun escrever(p: TextPaint, ox: Float = 0f, oy: Float = 0f) {
        for (i in 0 until lay.lineCount) {
            val de = lay.getLineStart(i)
            val ate = minOf(lay.getLineEnd(i), letras)
            if (ate <= de) break
            c.drawText(texto.substring(de, ate).trimEnd(), esq + lay.getLineLeft(i) + ox, topo + lay.getLineBaseline(i) + oy, p)
        }
    }
    fun borda(grossura: Float, cor: Int) = TextPaint(tp).apply {
        style = Paint.Style.STROKE
        strokeWidth = grossura
        strokeJoin = Paint.Join.ROUND
        color = cor
    }
    val escuro = 0xFF111111.toInt()
    when (cfg.fundo) {
        "nenhum", "barra" -> {
            // contorno escuro (ou claro, se o texto for escuro) para ler em cima do vídeo
            tp.setShadowLayer(tam * 0.2f, 0f, tam * 0.05f, Color.argb(190, 0, 0, 0))
            // letra fina com borda grossa fica feia: nelas a borda é só um fio
            val fina = cfg.fonte in setOf("instrument", "playfair", "dmserif", "caveat", "pacifico", "lobster")
            escrever(borda(tam * (if (fina) 0.045f else 0.16f), if (corTexto == escuro) Color.WHITE else Color.BLACK).apply { clearShadowLayer() })
        }
        "borda" -> {
            escrever(borda(tam * 0.46f, Color.argb(90, 0, 0, 0)), 0f, tam * 0.07f)
            escrever(borda(tam * 0.42f, corFundo))
        }
        "sombra" -> {
            val sombra = TextPaint(tp).apply { color = corFundo }
            for (k in 6 downTo 1) escrever(sombra, tam * 0.032f * k, tam * 0.032f * k)
            escrever(borda(tam * 0.07f, if (corTexto == escuro) Color.WHITE else Color.BLACK))
        }
        "neon" -> {
            val luz = if (corFundo == Color.BLACK) 0xFFFF2FA0.toInt() else corFundo
            escrever(TextPaint(tp).apply { color = luz; setShadowLayer(tam * 0.55f, 0f, 0f, luz) })
            tp.setShadowLayer(tam * 0.18f, 0f, 0f, luz)
        }
    }
    escrever(tp)
    c.restoreToCount(n)
}
