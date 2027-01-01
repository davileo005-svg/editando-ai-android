package ai.editando.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.TextPaint
import androidx.compose.ui.graphics.toArgb
import androidx.media3.effect.BitmapOverlay

/** Estas trocas não usam a imagem da cena que saiu. */
private val SEM_QUADRO = setOf("escuro", "claro", "flash")
private const val ROXO = 0xFF6F3FF5.toInt()
private const val LIMAO_LEG = 0xFFD7FF3A.toInt()

/** Os visuais "palavra" e "revista" pedem frases de outro tamanho do que o estilo. */
fun estiloDasFrases(pr: Projeto, m: Midia? = null): String = estiloDasFrases(pr.legendaDe(m), pr.estiloDe(m))

private fun estiloDasFrases(l: AjusteLegenda, estilo: String): String = when (l.visualLegenda) {
    // "n:4" = até 4 palavras por frase, escolhido pela pessoa ou pelo visual
    "palavra" -> "viral"
    else -> when {
        l.palavrasPorVez != "auto" -> "n:" + l.palavrasPorVez
        l.visualLegenda == "revista" -> "clean"
        l.visualLegenda == "empilhada" -> "n:4"
        l.visualLegenda == "balao" || l.visualLegenda == "maquina" -> "n:8"
        l.visualLegenda == "duas_cores" || l.visualLegenda == "minimo" -> "n:6"
        l.visualLegenda == "quadrinhos" || l.visualLegenda == "inclinada" -> "n:3"
        l.visualLegenda == "cinema" -> "n:9"
        else -> estilo
    }
}

/** Onde fica uma imagem de proporção [a] mostrada inteira numa tela [w] x [h]. */
fun areaDe(a: Float, w: Int, h: Int): RectF =
    if (a > w.toFloat() / h) (w / a).let { x -> RectF(0f, (h - x) / 2f, w.toFloat(), (h + x) / 2f) }
    else (h * a).let { x -> RectF((w - x) / 2f, 0f, (w + x) / 2f, h.toFloat()) }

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
    /** As transições do vídeo final. */
    private val trocas: List<Troca> = emptyList(),
    /** Largura dividida pela altura do vídeo original (0 = não sei): diz onde a imagem fica quando sobram faixas. */
    aOrigem: Float = 0f,
    /** Com várias mídias: em que cena está cada momento. */
    private val plano: Plano? = null,
    /** O último quadro da cena anterior à cena pedida, do tamanho da tela. */
    private val saindo: ((Int) -> Bitmap?)? = null,
) {
    private val varias = plano != null && plano.cenas.isNotEmpty()
    /** O estilo da cena que está sendo desenhada agora. */
    private var estilo = pr.estilo
    private val legGeral = pr.legendaGeral()
    /** A legenda de cada frase: a do vídeo em que ela é falada. */
    private val legDaFrase = frases.map { f -> if (varias) pr.legendaDe(plano?.cenaEm(f.inicio + 0.01)?.midia) else legGeral }
    private val fimDaCena = frases.map { f -> if (varias) plano?.cenaEm(f.inicio + 0.01)?.fim ?: Double.MAX_VALUE else Double.MAX_VALUE }
    /** A legenda que está sendo desenhada agora. */
    private var leg = legGeral
    /**
     * Medida base dos textos: a largura no 9:16. Em 1:1, 4:5 e 16:9 a legenda fica
     * do mesmo tamanho em relação à pessoa (não cresce só porque o vídeo é mais largo).
     */
    private val u: Float = minOf(w.toFloat(), h * 0.62f)
    private val corEstilo: Int get() = estiloPorId(estilo).cor.toArgb()
    private val corDestaque: Int get() = corDe(leg)
    private fun corDe(l: AjusteLegenda): Int = VisuaisLegenda.cor(l.corDestaque).let { if (it != 0) it else when (estilo) { "viral" -> 0xFFFFD400.toInt(); "publicitario" -> 0xFFFF8A00.toInt(); else -> corEstilo } }
    private val animacao: String get() = VisuaisLegenda.entrada(leg, estilo)
    private val corTexto: Int get() = VisuaisLegenda.corTexto(leg.corTextoLegenda)
    /** Letra escura pede borda clara para dar para ler. */
    private val corContorno: Int get() = if (leg.corTextoLegenda == "preto") Color.WHITE else Color.BLACK
    private val barra: Float get() = if (estilo == "cinematografico") h * 0.08f else 0f
    private val geralEfeito = pr.efeitoGeral()
    private var efeito = geralEfeito
    /** O efeito que vale só num pedaço, quando tem. */
    private val efeitoDaParte = if (plano == null) null else Partes.efeitoEm(plano, pr.partes)
    /** Cada imagem por cima, com as horas em que aparece no vídeo final. */
    private val imagens = if (plano == null) emptyList() else pr.imagens.flatMap { im -> Partes.naSaida(plano, im.de, im.ate).filter { it.second - it.first > 0.15 }.map { im to it } }
    /** A imagem que está na ponta do dedo: a prévia desenha ela por cima, então aqui ela some. */
    var escondida: Int? = null
    private val fotos = HashMap<String, Bitmap?>()
    private fun fotoDe(im: ImagemPorCima) = fotos.getOrPut(im.arquivo) { ImagensPorCima.abrir(im.arquivo, (w * im.tamanho).toInt().coerceAtLeast(200)) }
    /** Os títulos que são só de um vídeo: começo, fim e texto. */
    private val titulosDosVideos = if (plano == null) emptyList() else plano.cenas.filter { it.midia.titulo.isNotBlank() }
        .map { Triple(it.inicio + 0.15, minOf(it.fim, it.inicio + 0.15 + pr.configTitulo.duracao), it.midia.titulo) }
    /** O que é só do estilo: contagem de passos, etiqueta de preço, onda da voz… */
    private val assinaturas = HashMap<String, DesenhoAssinatura>()
    private fun assinatura(id: String): DesenhoAssinatura? = if (!pr.assinatura || plano == null) null else assinaturas.getOrPut(id) {
        DesenhoAssinatura(id, w, h, u, area, frases, plano, corDe(legGeral).let { if (it == Color.WHITE) corEstilo else it }, leve)
    }
    private val modeloFinal = Finais.modelo(pr)
    /** Como o vídeo termina: vai por cima de tudo. */
    private val fechamento = Fechamentos.tempo(pr, duracaoS)
    private val corDoFim = Fechamentos.cor(pr)
    private val chamada = pr.chamadaFinal && pr.textoChamada.isNotBlank() && duracaoS > 1.5
    /** Onde a imagem do vídeo aparece (com fundo desfocado ou colorido, sobram faixas em volta). */
    private val area: RectF = run {
        val aSaida = w.toFloat() / h
        val inteira = aOrigem <= 0f || varias || pr.fundoFormato == "rosto" || pr.fundoFormato == "cortar" || kotlin.math.abs(aOrigem - aSaida) < 0.02f
        if (inteira) RectF(0f, 0f, w.toFloat(), h.toFloat())
        else areaDe(FundosFormato.janela(pr, aOrigem, aSaida), w, h)
    }
    private var base = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    private var baseDe = ""
    private val telas = arrayOf(
        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888),
        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888),
    )
    private var qual = 0
    /** O borrão da troca que está acontecendo, para não refazer a cada quadro. */
    private var borrao: Bitmap? = null
    private var borraoDe = -1
    private var chave = ""
    private var popPasso = 3
    private var entrada = 7
    private var fracao = 8
    private val motion = DesenhoMotion(
        w, h, pr.fundoMotion != "escuro",
        if (leg.posicaoLegenda == "cima") h * 0.50f else h * 0.06f + barra,
    )

    /** O que fica parado por cima da imagem. Só desenha de novo quando entra um vídeo com outro estilo ou outro efeito. */
    private fun arrumarBase() {
        val nova = "${barra}|$efeito"
        if (nova == baseDe) return
        baseDe = nova
        base.eraseColor(Color.TRANSPARENT)
        val c = Canvas(base)
        if (barra > 0) {
            val preto = Paint().apply { color = Color.BLACK }
            c.drawRect(0f, 0f, w.toFloat(), barra, preto)
            c.drawRect(0f, h - barra, w.toFloat(), h.toFloat(), preto)
        }
        if (!varias) FundosFormato.desenhar(c, pr, w, h, area)
        EfeitosVisuais.vinheta(c, w, h, efeito.vinheta)
        if (efeito.efeitoVisual != "nenhum" && !EfeitosVisuais.animado(efeito.efeitoVisual)) {
            EfeitosVisuais.desenhar(c, efeito.efeitoVisual, w, h, u, barra, 0.0, efeito.forcaEfeito / 100f)
        }
        if (pr.marca && pr.posicaoMarca != "passeia") MarcaDagua.desenhar(c, pr, area, u, barra, 0.0)
    }

    @Synchronized
    fun quadro(tempoUs: Long): Bitmap {
        val t = tempoUs / 1_000_000.0
        // cada vídeo pode ter o seu estilo e o seu efeito
        val cenaAgora = if (varias) plano?.cenaEm(t) else null
        estilo = pr.estiloDe(cenaAgora?.midia)
        efeito = cenaAgora?.midia?.efeito ?: geralEfeito
        efeitoDaParte?.invoke(t)?.let { x -> efeito = if (x.tipo == Parte.SEM_EFEITO) efeito.copy(efeitoVisual = "nenhum") else efeito.copy(efeitoVisual = x.valor, forcaEfeito = x.forca) }
        arrumarBase()
        // título: aparece e some no tempo que a pessoa escolheu
        val ct = pr.configTitulo
        val doVideo = titulosDosVideos.lastOrNull { t >= it.first && t < it.second }
        val textoTit = doVideo?.third ?: titulo
        val desdeTit = doVideo?.first ?: ct.inicio.toDouble()
        val tit = doVideo != null || (titulo.isNotBlank() && t >= ct.inicio && t < ct.inicio + ct.duracao)
        // chamada: aparece X segundos antes do fim e fica o tempo escolhido
        val cc = pr.configChamada
        val iniCha = (duracaoS - cc.inicio).coerceAtLeast(0.0)
        val cha = chamada && t >= iniCha && t < iniCha + cc.duracao
        val passoTit = if (tit) passoTitulo(ct, textoTit, t - desdeTit) else 0
        val passoCha = if (!cha) "" else if (modeloFinal == "texto") "${passoTitulo(cc, pr.textoChamada, t - iniCha)}" else Finais.passo(modeloFinal, t - iniCha, cc.duracao.toDouble())
        val fi = fraseEm(t).let { if (it >= 0 && legDaFrase[it].legendas) it else -1 }
        leg = if (fi >= 0) legDaFrase[fi] else legGeral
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
        popPasso = if (leg.visualLegenda in COM_PULO && fi >= 0 && wi >= 0) {
            ((t - frases[fi].palavras[wi].inicio) / 0.035).toInt().coerceIn(0, 3)
        } else 3
        entrada = if (fi >= 0 && animacao != "nenhuma" && leg.visualLegenda != "palavra") {
            ((t - frases[fi].inicio + 0.05) / 0.035).toInt().coerceIn(0, 7)
        } else 7
        fracao = if (fi >= 0 && wi >= 0 && leg.visualLegenda in COM_FRACAO) {
            val pw = frases[fi].palavras[wi]
            ((t - pw.inicio) / (pw.fim - pw.inicio).coerceAtLeast(0.12) * 8).toInt().coerceIn(0, 8)
        } else 8
        val animado = EfeitosVisuais.animado(efeito.efeitoVisual)
        val qe = if (animado) (t * (if (leve) 8 else 15)).toInt() else 0
        val troca = Transicoes.atual(trocas, t)?.takeIf { if (it.cena >= 0) TransicoesCena.temImagem(it.tipo) else Transicoes.temImagem(it.tipo) }
        val qt = if (troca != null) "${troca.t}.${Math.floor((t - troca.t) * 30 + 0.01).toInt()}" else ""
        val pintado = varias && FundosFormato.pintado(pr.fundoFormato)
        val cenaMidia = if (pintado) plano?.cenaEm(t) else null
        val barraCheia = if (pr.barraProgresso != "nenhuma") (t / duracaoS.coerceAtLeast(0.1) * 240).toInt() else 0
        val lugarMarca = if (pr.marca && pr.posicaoMarca == "passeia") MarcaDagua.volta(t) else 0
        val porCima = imagens.filter { t >= it.second.first && t < it.second.second }
        // entrando e saindo ela se mexe rápido; no meio só chega perto devagar
        val qi = porCima.joinToString(",") { (im, q) ->
            val d = t - q.first
            val rapido = d < ImagensPorCima.ENTRA + 0.05 || q.second - t < ImagensPorCima.SAI + 0.05
            "${im.id}${if (im.id == escondida) "h" else ""}:${if (rapido) "r" else "l"}${(d * (if (rapido) 30 else if (leve) 6 else 12)).toInt()}"
        }
        val ass = assinatura(cenaAgora?.midia?.estilo ?: pr.combinacao.ifEmpty { pr.estilo })
        val passoAss = ass?.passo(t) ?: ""
        val fecha = fechamento?.parte(t) ?: 0f
        val passoFim = if (fecha <= 0f) "" else if (fecha >= 1f) "fim" else "${(t * (if (leve) 15 else 30)).toInt()}"
        val nova = "$baseDe|$passoFim|$passoAss|$qi|$textoTit|$tit$passoTit|$cha$passoCha|$fi|$wi|$di|$passo|$quadroMotion|$popPasso|$entrada|$fracao|$qe|$qt|$barraCheia|$lugarMarca|${cenaMidia?.indice}"
        if (nova == chave) return telas[qual]
        chave = nova
        qual = 1 - qual
        val bmp = telas[qual]
        bmp.eraseColor(Color.TRANSPARENT)
        val c = Canvas(bmp)
        if (cenaMidia != null) {
            val m = cenaMidia.midia
            if (!Encaixe.encher(pr, m, m.proporcao, w.toFloat() / h)) FundosFormato.desenhar(c, pr, w, h, areaDe(m.proporcao, w, h))
        }
        // a cena que está saindo vai por cima do vídeo e por baixo da legenda
        if (troca != null && troca.cena >= 0) {
            val sai = if (troca.tipo in SEM_QUADRO) null else saindo?.invoke(troca.cena)
            if (borraoDe != troca.cena || (borrao == null && sai != null)) {
                borraoDe = troca.cena
                borrao = sai?.let { TransicoesCena.borrar(troca.tipo, it) }
            }
            TransicoesCena.desenhar(c, troca.tipo, sai, borrao, w, h, troca.parte(t), troca.k)
        }
        c.drawBitmap(base, 0f, 0f, null)
        if (animado) EfeitosVisuais.desenhar(c, efeito.efeitoVisual, w, h, u, barra, t, efeito.forcaEfeito / 100f)
        if (pr.marca && pr.posicaoMarca == "passeia") MarcaDagua.desenhar(c, pr, area, u, barra, t)
        if (di >= 0 && !tit && !cha && cena == null) desenharDestaque(c, destaques[di], passo)
        if (cena != null) {
            try {
                motion.desenhar(c, cena, t)
            } catch (_: Throwable) {
            }
        }
        if (passoAss.isNotEmpty() && !cheia) ass?.desenhar(c, t, barra, tit, cha)
        // a imagem vai por baixo da legenda: a fala continua legível
        for ((im, q) in porCima) if (im.id != escondida) fotoDe(im)?.let { ImagensPorCima.desenhar(c, im, it, w, h, t - q.first, q.second - q.first) }
        sobeLegenda = if (!cha || leg.posicaoLegenda != "meio_baixo" || cc.posicao !in setOf("meio_baixo", "baixo")) 0f
        else Assinaturas.sai(((t - iniCha) / 0.3).toFloat()) * (1f - Assinaturas.sai(((t - iniCha - cc.duracao + 0.2) / 0.2).toFloat()))
        // uma imagem em cima do vídeo no lugar da legenda: a legenda passa para baixo dela (ou para cima, se não couber)
        if (sobeLegenda == 0f) porCima.maxByOrNull { it.first.tamanho }?.let { (im, q) ->
            // onde ela está de verdade na tela, já dentro das bordas
            val r = ImagensPorCima.lugar(im, w, h)
            val meio = r.centerY() / h
            val meia = r.height() / h / 2
            val aqui = centroLegenda() / h
            val folga = 0.075f
            if (aqui > meio - meia - folga && aqui < meio + meia + folga) {
                val alvo = if (meio + meia + folga <= 0.83f) meio + meia + folga else meio - meia - folga
                val k = Assinaturas.sai(((t - q.first) / 0.25).toFloat()) * (1f - Assinaturas.sai(((t - q.second + 0.2) / 0.2).toFloat()))
                if (alvo > 0.08f) sobeLegenda = (aqui - alvo) / 0.125f * k
            }
        }
        val finalCheio = cha && (modeloFinal == "tela" || (modeloFinal == "elegante" && leg.posicaoLegenda != "cima"))
        if (fi >= 0 && !cheia && !finalCheio) desenharFrase(c, frases[fi], wi)
        if (tit) desenharTitulo(c, w, h, u, barra, textoTit, ct, t - desdeTit)
        if (cha) Finais.desenhar(c, w, h, u, barra, pr, t - iniCha, cc.duracao.toDouble(), leg.posicaoLegenda == "baixo")
        if (barraCheia > 0) EfeitosVisuais.progresso(c, w, h, u, pr.barraProgresso, corDe(legGeral).let { if (it == Color.WHITE) ROXO else it }, barraCheia / 240f)
        if (troca != null && troca.cena < 0) Transicoes.desenhar(c, troca.tipo, troca.k, w, h, t - troca.t)
        if (fecha > 0f) Fechamentos.desenhar(c, w, h, u, pr.fechamento, fecha, corDoFim, pr.forcaFechamento / 100f)
        return bmp
    }

    private fun fraseEm(t: Double): Int {
        for (i in frases.indices) {
            val f = frases[i]
            val prox = if (i + 1 < frases.size) frases[i + 1].inicio else Double.MAX_VALUE
            // a frase não passa por cima do próximo vídeo, que pode ter outra legenda
            val fimVisivel = minOf(f.fim + 0.4, prox, fimDaCena[i])
            if (t >= f.inicio - 0.05 && t < fimVisivel) return i
        }
        return -1
    }

    private fun passoAnimacao(dt: Double): Int = when {
        dt < 0.15 -> (dt / 0.05).toInt().coerceIn(0, 2)
        dt > 0.95 -> if (dt > 1.025) 5 else 4
        else -> 3
    }

    private fun escalaLegenda(): Float = when (leg.tamanhoLegenda) { "pp" -> 0.5f; "p" -> 0.72f; "g" -> 1.25f; "gg" -> 1.5f; else -> 1f }
    private val lateral: Boolean get() = leg.posicaoLegenda == "esquerda" || leg.posicaoLegenda == "direita"
    /** Largura máxima de uma linha: metade da tela quando a legenda fica de lado. */
    private fun larguraMaxLegenda(): Float = if (lateral) w * 0.46f else w * 0.84f
    private fun xCentroLegenda(): Float = when (leg.posicaoLegenda) { "esquerda" -> w * 0.28f; "direita" -> w * 0.72f; else -> w / 2f }
    /** Onde começa cada linha: no meio, ou alinhada na esquerda/direita. */
    private fun inicioLinha(larguraLinha: Float): Float = when (leg.posicaoLegenda) {
        "esquerda" -> w * 0.05f
        "direita" -> w * 0.95f - larguraLinha
        else -> (w - larguraLinha) / 2f
    }
    /** Fonte escolhida pela pessoa (se já baixou), senão a do estilo. */
    private fun fonteLegenda(padrao: Typeface): Typeface =
        FontesLegenda.tipo(if (leg.fonteLegenda == "padrao") FontesLegenda.doEstilo(estilo) else leg.fonteLegenda) ?: padrao

    /** Quanto a legenda sobe para a chamada do final caber embaixo dela. */
    private var sobeLegenda = 0f

    private fun centroLegenda(): Float = -sobeLegenda * h * 0.125f - leg.alturaLegenda / 100f * h * 0.2f + when (leg.posicaoLegenda) {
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
        if (linhas.size < 2) return linhas
        // Linhas do mesmo tamanho: sem isto sobra uma palavrinha sozinha embaixo, o que parece descuido.
        val maior = { l: List<Int> -> l.sumOf { larg[it].toDouble() }.toFloat() + espaco * (l.size - 1) }
        var melhor: List<MutableList<Int>> = linhas
        var nota = linhas.maxOf(maior)
        var teste = nota
        for (k in 0 until 14) {
            teste *= 0.95f
            val t = mutableListOf(mutableListOf<Int>())
            var w1 = 0f
            for (i in larg.indices) {
                val soma = larg[i] + if (t.last().isEmpty()) 0f else espaco
                if (w1 + soma > teste && t.last().isNotEmpty()) { t += mutableListOf(i); w1 = larg[i] } else { t.last() += i; w1 += soma }
            }
            if (t.size > linhas.size) break
            val n = t.maxOf(maior)
            if (n <= max && n < nota) { melhor = t; nota = n }
        }
        return melhor
    }

    /** Cor da palavra em destaque: com as cores inteligentes, verde para coisa boa e vermelho para ruim. */
    private fun corDe(texto: String, padrao: Int): Int = if (leg.coresInteligentes) Analise.sentido(texto).let { if (it != 0) it else padrao } else padrao
    /**
     * A cor de uma palavra que merece destaque mesmo sem estar sendo falada, ou 0 se for uma palavra comum:
     * verde e vermelho com as cores inteligentes; [cor] para as palavras-chave.
     */
    private fun corEspecial(f: Frase, i: Int, cor: Int): Int {
        val s = if (leg.coresInteligentes) Analise.sentido(f.palavras[i].texto) else 0
        return if (s != 0) s else if (leg.palavrasChave && f.palavras[i].forte) cor else 0
    }
    /** A palavra principal da frase: a forte, ou a mais comprida. */
    private fun principal(f: Frase): Int = f.palavras.indexOfFirst { it.forte }.takeIf { it >= 0 }
        ?: f.palavras.indices.maxByOrNull { k -> f.palavras[k].texto.count { it.isLetterOrDigit() } } ?: 0
    private fun misturar(a: Int, b: Int, v: Float) = Color.rgb((Color.red(a) + (Color.red(b) - Color.red(a)) * v).toInt(), (Color.green(a) + (Color.green(b) - Color.green(a)) * v).toInt(), (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * v).toInt())
    private val escolheuLetra: Boolean get() = leg.corTextoLegenda != "branco"
    /** Letra em cima de um fundo colorido: a cor que a pessoa escolheu, ou preto/branco, o que der para ler. */
    private fun letraSobre(fundo: Int): Int = if (escolheuLetra) corTexto else if (clara(fundo)) 0xFF111111.toInt() else Color.WHITE
    /** Letra clara em fundo claro (ou escura em escuro) ganha uma borda fina para não sumir. */
    private fun bordaSobre(c: Canvas, s: String, x: Float, y: Float, p: TextPaint, tam: Float, fundo: Int) {
        if (escolheuLetra && clara(corTexto) == clara(fundo)) { val g = p.color; contornar(c, s, x, y, p, tam * 0.11f, if (clara(fundo)) 0xFF16161A.toInt() else Color.WHITE); p.color = g }
    }
    /** Palavra de destaque dentro de uma tira ou balão: ganha uma etiqueta própria, para não sumir no fundo. */
    private fun etiqueta(c: Canvas, b: Bloco, i: Int, x: Float, y: Float, fundo: Int, letra: Int, pincel: Paint, f: Frase): Int {
        val s = corEspecial(f, i, letra)
        if (s == 0) return 0
        val m = b.tam * 0.12f
        pincel.color = s
        c.drawRoundRect(RectF(x - m, y - b.tam * 0.86f, x + b.larg[i] + m, y + b.tam * 0.24f), b.tam * 0.16f, b.tam * 0.16f, pincel)
        return if (s == letra) fundo else if (clara(s)) 0xFF111111.toInt() else Color.WHITE
    }
    /** O tamanho da palavra que acabou de entrar: passa um pouco e assenta, como mola. */
    private val mola: Float get() = floatArrayOf(1.22f, 1.14f, 1.10f, 1.07f)[popPasso]
    private fun corChave(): Int = if (leg.corDestaque == "padrao") LIMAO_LEG else corDestaque
    private fun clara(cor: Int) = Color.red(cor) * 0.299 + Color.green(cor) * 0.587 + Color.blue(cor) * 0.114 > 160

    /** Visual "Uma palavra por vez": só a palavra falada, enorme, com um pulo ao entrar. */
    private fun desenharPalavraSolo(c: Canvas, f: Frase, atual: Int) {
        val i = if (atual in f.palavras.indices) atual else f.palavras.lastIndex
        val pw = f.palavras[i]
        var txt = pw.texto.trim().trim(',', '.', ';', ':')
        if (leg.caixaAlta) txt = txt.uppercase()
        if (txt.isEmpty()) return
        if (leg.emojis) Analise.emojiPara(pw.texto)?.let { txt += " $it" }
        val escala = escalaLegenda()
        val chave = leg.palavrasChave && pw.forte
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
        p.color = corContorno
        c.drawText(txt, cx, y, p)
        p.style = Paint.Style.FILL
        p.color = corEspecial(f, i, corChave()).let { if (it != 0) it else corTexto }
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
        val iChave = principal(f)
        val escala = escalaLegenda()
        val serifa = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = TiposMotion.serifa()
            textSize = u * 0.075f * escala
            textAlign = Paint.Align.CENTER
            color = corTexto
            setShadowLayer(u * 0.012f, 0f, u * 0.003f, Color.argb(190, 0, 0, 0))
        }
        val grande = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonteLegenda(TiposMotion.titulo())
            textSize = u * 0.135f * escala
            textAlign = Paint.Align.CENTER
            color = corDe(ps[iChave].texto, if (leg.palavrasChave) corChave() else corTexto)
            setShadowLayer(u * 0.016f, 0f, u * 0.004f, Color.argb(170, 0, 0, 0))
        }
        val visivel = { k: Int -> atual < 0 || k <= atual }
        val antes = (0 until iChave).filter(visivel).joinToString(" ") { limpas[it].lowercase() }
        val depois = (iChave + 1 until ps.size).filter(visivel).joinToString(" ") { limpas[it].lowercase() }
        var chaveTxt = limpas[iChave]
        chaveTxt = if (leg.caixaAlta) chaveTxt.uppercase() else chaveTxt.lowercase()
        if (leg.emojis) ps.firstNotNullOfOrNull { Analise.emojiPara(it.texto) }?.let { chaveTxt += " $it" }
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
        val textos = textosDe(f)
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
        val corDaCaixa = corChave()
        for (linha in linhas) {
            val lwl = linha.sumOf { larg[it].toDouble() }.toFloat() + esp * (linha.size - 1)
            var x = inicioLinha(lwl)
            for (i in linha) {
                if (!visivel(i, atual)) { x += larg[i] + esp; continue }
                val ativo = i == atual
                val cor = if (ativo) corDe(f.palavras[i].texto, corDaCaixa) else corDaCaixa
                val claro = clara(cor)
                if (ativo) {
                    val pad = tam * 0.17f
                    c.drawRoundRect(
                        RectF(x - pad, y - tam * 0.9f, x + larg[i] + pad, y + tam * 0.24f),
                        tam * 0.2f, tam * 0.2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cor },
                    )
                    p.clearShadowLayer()
                    p.color = if (claro) Color.BLACK else Color.WHITE
                } else {
                    p.setShadowLayer(tam * 0.14f, 0f, tam * 0.04f, Color.argb(210, 0, 0, 0))
                    p.color = corEspecial(f, i, corDaCaixa).let { if (it != 0) it else corTexto }
                }
                c.drawText(textos[i], x, y, p)
                x += larg[i] + esp
            }
            y += alt
        }
    }

    /** A frase com a animação de entrada escolhida. */
    private fun desenharFrase(c: Canvas, f: Frase, atual: Int) {
        if (entrada >= 7 || animacao == "aparece") { desenharVisual(c, f, atual); return }
        val falta = (1f - entrada / 7f).let { it * it }
        val cx = xCentroLegenda()
        val cy = centroSeguro(centroLegenda(), u * 0.1f)
        val some = animacao in setOf("subir", "lado", "zoom", "surgir")
        val n = if (some) c.saveLayerAlpha(RectF(0f, 0f, w.toFloat(), h.toFloat()), ((1f - falta) * 255).toInt().coerceIn(0, 255)) else c.save()
        when (animacao) {
            "pulo" -> floatArrayOf(0.62f, 0.86f, 1.05f, 1.10f, 1.05f, 0.98f, 0.99f)[entrada].let { c.scale(it, it, cx, cy) }
            "subir" -> c.translate(0f, h * 0.045f * falta)
            "lado" -> c.translate(-w * 0.22f * falta, 0f)
            "zoom" -> (1f + 0.9f * falta).let { c.scale(it, it, cx, cy) }
            "balanco" -> c.rotate(floatArrayOf(-8f, 6f, -4.5f, 3f, -2f, 1f, -0.5f)[entrada], cx, cy)
        }
        desenharVisual(c, f, atual)
        c.restoreToCount(n)
    }

    /** Palavras medidas e quebradas em linhas que cabem na tela. */
    private class Bloco(val textos: List<String>, val larg: List<Float>, val linhas: List<List<Int>>, val tam: Float, val esp: Float, val alt: Float, val topo: Float)

    private fun bloco(textos: List<String>, p: TextPaint, tam0: Float, junto: Float = 0.08f, folga: Float = 0.4f, linha: Float = 1.24f): Bloco {
        var tam = tam0
        var esp = 0f
        var larg: List<Float> = emptyList()
        var linhas: List<List<Int>> = emptyList()
        for (tentativa in 0 until 6) {
            p.textSize = tam
            esp = p.measureText(" ") + tam * junto
            larg = textos.map { p.measureText(it) }
            val max = larguraMaxLegenda() - tam * folga
            linhas = quebrar(larg, esp, max)
            val maior = larg.maxOrNull() ?: 0f
            val fator = minOf(if (maior > max) max / maior else 1f, alturaMaxLegenda / (tam * linha * linhas.size))
            if (fator >= 0.999f) break
            tam *= fator.coerceAtLeast(0.7f)
        }
        val alt = tam * linha
        return Bloco(textos, larg, linhas, tam, esp, alt, centroSeguro(centroLegenda(), alt * linhas.size + tam * 0.3f) - alt * linhas.size / 2f)
    }

    private fun larguraDe(b: Bloco, linha: List<Int>) = linha.sumOf { b.larg[it].toDouble() }.toFloat() + b.esp * (linha.size - 1)

    /** Passa por cada palavra com o lugar dela: x da esquerda e y da linha de base. */
    private inline fun cada(b: Bloco, atual: Int, fazer: (Int, Float, Float) -> Unit) {
        var y = b.topo + b.tam * 0.95f
        for (linha in b.linhas) {
            var x = inicioLinha(larguraDe(b, linha))
            for (i in linha) {
                if (visivel(i, atual)) fazer(i, x, y)
                x += b.larg[i] + b.esp
            }
            y += b.alt
        }
    }

    private fun visivel(i: Int, atual: Int) = animacao != "aparece" || i <= maxOf(atual, 0)

    private fun textosDe(f: Frase): List<String> {
        val t = f.palavras.map { it.texto.trim().let { s -> if (leg.caixaAlta) s.uppercase() else s } }.toMutableList()
        if (leg.emojis) {
            val i = f.palavras.indexOfFirst { Analise.emojiPara(it.texto) != null }
            if (i >= 0) t[i] = t[i] + " " + Analise.emojiPara(f.palavras[i].texto)
        }
        return t
    }

    private fun contornar(c: Canvas, s: String, x: Float, y: Float, p: TextPaint, grossura: Float, cor: Int) {
        p.style = Paint.Style.STROKE
        p.strokeJoin = Paint.Join.ROUND
        p.strokeWidth = grossura
        p.color = cor
        c.drawText(s, x, y, p)
        p.style = Paint.Style.FILL
    }

    private fun escurecer(cor: Int, v: Float) = Color.rgb((Color.red(cor) * v).toInt(), (Color.green(cor) * v).toInt(), (Color.blue(cor) * v).toInt())
    private fun comAlfa(cor: Int, a: Int) = Color.argb(a, Color.red(cor), Color.green(cor), Color.blue(cor))

    /** Os visuais novos. Devolve falso se [id] não for um deles. */
    private fun desenharNovo(c: Canvas, id: String, f: Frase, atual: Int): Boolean {
        val tam0 = u * 0.073f * escalaLegenda()
        val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = fonteLegenda(TiposMotion.titulo()) }
        val pincel = Paint(Paint.ANTI_ALIAS_FLAG)
        val cor = corChave()
        val forte = { i: Int -> leg.palavrasChave && f.palavras[i].forte }
        val especial = { i: Int -> corEspecial(f, i, cor) }
        /** A cor da palavra falada. */
        val viva = { i: Int -> corDe(f.palavras[i].texto, cor) }
        when (id) {
            "karaoke" -> {
                val b = bloco(textosDe(f), p, tam0)
                cada(b, atual) { i, x, y ->
                    contornar(c, b.textos[i], x, y, p, b.tam * 0.15f, corContorno)
                    // a palavra-chave já nasce com um tom da cor, antes de encher
                    p.color = especial(i).let { if (it != 0) misturar(corTexto, it, 0.5f) else corTexto }
                    c.drawText(b.textos[i], x, y, p)
                    val cheio = if (i < atual) 1f else if (i == atual) fracao / 8f else 0f
                    if (cheio > 0f) {
                        c.save()
                        c.clipRect(x - b.tam * 0.05f, y - b.tam * 1.2f, x + b.larg[i] * cheio, y + b.tam * 0.5f)
                        p.color = viva(i)
                        c.drawText(b.textos[i], x, y, p)
                        c.restore()
                    }
                }
            }
            "fita" -> {
                val b = bloco(textosDe(f), p, tam0 * 0.95f, junto = 0.02f, folga = 0.9f, linha = 1.36f)
                val fundo = if (leg.corDestaque == "padrao") Color.WHITE else corDestaque
                val letra = letraSobre(fundo)
                pincel.color = fundo
                b.linhas.forEachIndexed { k, linha ->
                    val l = larguraDe(b, linha)
                    val x = inicioLinha(l)
                    val y = b.topo + k * b.alt
                    c.drawRoundRect(RectF(x - b.tam * 0.32f, y - b.tam * 0.02f, x + l + b.tam * 0.32f, y + b.alt + b.tam * 0.02f), b.tam * 0.22f, b.tam * 0.22f, pincel)
                }
                cada(b, atual) { i, x, y ->
                    val dita = i <= atual || atual < 0
                    val propria = if (dita) etiqueta(c, b, i, x, y + b.tam * 0.05f, fundo, letra, pincel, f) else 0
                    p.color = if (propria != 0) propria else if (dita) letra else comAlfa(letra, 120)
                    if (propria == 0 && dita) bordaSobre(c, b.textos[i], x, y + b.tam * 0.05f, p, b.tam, fundo)
                    c.drawText(b.textos[i], x, y + b.tam * 0.05f, p)
                }
            }
            "marcador", "marcador_um" -> {
                val b = bloco(textosDe(f), p, tam0, junto = 0.14f)
                val so = if (id == "marcador_um") principal(f) else -1
                cada(b, atual) { i, x, y ->
                    val marca = if (so >= 0) i == so && atual >= so else i == atual || ((forte(i) || especial(i) != 0) && i < atual)
                    if (marca) {
                        val tinta = viva(i)
                        // traço de caneta: torto nas pontas e um pouco inclinado
                        val e = b.tam * 0.16f
                        val torto = ((i * 37 + b.textos[i].length * 13) % 7 - 3) * b.tam * 0.016f
                        val t = Path()
                        t.moveTo(x - e, y - b.tam * 0.80f + torto)
                        t.quadTo(x + b.larg[i] / 2f, y - b.tam * 0.90f, x + b.larg[i] + e * 1.3f, y - b.tam * 0.83f - torto)
                        t.lineTo(x + b.larg[i] + e * 0.7f, y + b.tam * 0.17f)
                        t.quadTo(x + b.larg[i] / 2f, y + b.tam * 0.27f, x - e * 1.4f, y + b.tam * 0.20f - torto)
                        t.close()
                        pincel.color = tinta
                        // a caneta passa da esquerda para a direita enquanto a palavra é falada
                        val passou = if (so >= 0 && i == atual) (0.25f + fracao / 5f).coerceAtMost(1f) else 1f
                        if (passou < 1f) {
                            p.setShadowLayer(b.tam * 0.16f, 0f, b.tam * 0.04f, Color.argb(220, 0, 0, 0))
                            p.color = corTexto
                            c.drawText(b.textos[i], x, y, p)
                        }
                        c.save()
                        if (passou < 1f) c.clipRect(x - e * 2f, y - b.tam * 1.2f, x - e * 2f + (b.larg[i] + e * 4f) * passou, y + b.tam * 0.6f)
                        c.drawPath(t, pincel)
                        p.clearShadowLayer()
                        p.color = if (clara(tinta)) 0xFF111111.toInt() else Color.WHITE
                        c.drawText(b.textos[i], x, y, p)
                        c.restore()
                        return@cada
                    } else {
                        p.setShadowLayer(b.tam * 0.16f, 0f, b.tam * 0.04f, Color.argb(220, 0, 0, 0))
                        p.color = especial(i).let { if (it != 0) it else corTexto }
                    }
                    c.drawText(b.textos[i], x, y, p)
                }
            }
            "sublinhado" -> {
                val b = bloco(textosDe(f), p, tam0, linha = 1.36f)
                cada(b, atual) { i, x, y ->
                    p.setShadowLayer(b.tam * 0.16f, 0f, b.tam * 0.04f, Color.argb(220, 0, 0, 0))
                    p.color = especial(i).let { if (it != 0) it else corTexto }
                    c.drawText(b.textos[i], x, y, p)
                    if (i == atual || (especial(i) != 0 && i < atual)) {
                        val l = b.larg[i] * (if (i == atual) 0.25f + 0.75f * fracao / 8f else 1f)
                        val r = RectF(x, y + b.tam * 0.14f, x + l, y + b.tam * 0.27f)
                        pincel.color = Color.argb(120, 0, 0, 0)
                        c.drawRoundRect(RectF(r.left, r.top + b.tam * 0.03f, r.right, r.bottom + b.tam * 0.03f), b.tam, b.tam, pincel)
                        pincel.color = viva(i)
                        c.drawRoundRect(r, b.tam, b.tam, pincel)
                    }
                }
            }
            "neon" -> {
                val b = bloco(textosDe(f), p, tam0, junto = 0.12f)
                val tubo = if (leg.corDestaque == "padrao") 0xFFFF2FA0.toInt() else corDestaque
                // letreiro de duas cores: a palavra-chave acende em outra
                val outra = if (Color.red(tubo) > Color.blue(tubo) * 0.8f && Color.red(tubo) > 150) 0xFF1FE0D0.toInt() else 0xFFFF4FA3.toInt()
                cada(b, atual) { i, x, y ->
                    val luz = corEspecial(f, i, outra).let { if (it != 0) it else tubo }
                    val on = i == atual
                    contornar(c, b.textos[i], x, y, p, b.tam * 0.10f, Color.argb(150, 0, 0, 0))
                    p.setShadowLayer(b.tam * (if (on) 0.55f else 0.34f), 0f, 0f, luz)
                    p.color = luz
                    c.drawText(b.textos[i], x, y, p)
                    p.setShadowLayer(b.tam * 0.14f, 0f, 0f, luz)
                    p.color = if (on) corTexto else misturar(luz, corTexto, 0.66f)
                    c.drawText(b.textos[i], x, y, p)
                    p.clearShadowLayer()
                }
            }
            "tresd" -> {
                val b = bloco(textosDe(f), p, tam0 * 1.08f, junto = 0.14f, linha = 1.32f)
                cada(b, atual) { i, x, y ->
                    val face = especial(i).let { if (it != 0) it else if (i == atual) viva(i) else corTexto }
                    val lado = if (face == corTexto) escurecer(if (cor == Color.WHITE) ROXO else cor, 0.55f) else escurecer(face, 0.45f)
                    val passo = b.tam * 0.032f
                    for (k in 6 downTo 1) contornar(c, b.textos[i], x + passo * k, y + passo * k, p, b.tam * 0.07f, lado)
                    contornar(c, b.textos[i], x, y, p, b.tam * 0.07f, escurecer(lado, 0.5f))
                    p.color = face
                    c.drawText(b.textos[i], x, y, p)
                }
            }
            "adesivo" -> {
                val b = bloco(textosDe(f), p, tam0 * 1.05f, junto = 0.16f, folga = 0.7f, linha = 1.34f)
                val giro = if (frases.indexOf(f) % 2 == 0) -3f else 2.5f
                c.save()
                c.rotate(giro, xCentroLegenda(), b.topo + b.alt * b.linhas.size / 2f)
                val borda = if (clara(cor) && cor == Color.WHITE) 0xFF111111.toInt() else Color.WHITE
                p.setShadowLayer(b.tam * 0.12f, 0f, b.tam * 0.05f, Color.argb(130, 0, 0, 0))
                cada(b, atual) { i, x, y -> contornar(c, b.textos[i], x, y, p, b.tam * 0.34f, borda) }
                p.clearShadowLayer()
                cada(b, atual) { i, x, y ->
                    contornar(c, b.textos[i], x, y, p, b.tam * 0.30f, borda)
                    val v = viva(i)
                    p.color = if (i == atual || especial(i) != 0) (if (clara(v)) escurecer(v, 0.80f) else v) else letraSobre(borda)
                    if (i != atual && especial(i) == 0) bordaSobre(c, b.textos[i], x, y, p, b.tam, borda)
                    c.drawText(b.textos[i], x, y, p)
                }
                c.restore()
            }
            "vazado" -> {
                val b = bloco(textosDe(f), p, tam0 * 1.12f, junto = 0.14f)
                cada(b, atual) { i, x, y ->
                    if (i == atual || especial(i) != 0) {
                        contornar(c, b.textos[i], x, y, p, b.tam * 0.14f, corContorno)
                        p.color = viva(i)
                        c.drawText(b.textos[i], x, y, p)
                    } else {
                        contornar(c, b.textos[i], x, y, p, b.tam * 0.20f, Color.argb(215, 0, 0, 0))
                        contornar(c, b.textos[i], x, y, p, b.tam * 0.065f, corTexto)
                        // miolo escuro: separa do fundo e deixa o contorno legível
                        p.color = Color.argb(150, 0, 0, 0)
                        c.drawText(b.textos[i], x, y, p)
                    }
                }
            }
            "gradiente" -> {
                val b = bloco(textosDe(f), p, tam0 * 1.06f)
                cada(b, atual) { i, x, y ->
                    val base = viva(i).let { if (it == Color.WHITE) 0xFF9AA4B2.toInt() else it }
                    val on = i == atual
                    val cheia = on || especial(i) != 0
                    c.save()
                    if (on) c.scale(1.08f, 1.08f, x + b.larg[i] / 2f, y - b.tam * 0.35f)
                    contornar(c, b.textos[i], x, y, p, b.tam * 0.15f, corContorno)
                    p.color = corTexto
                    p.shader = android.graphics.LinearGradient(0f, y - b.tam * 0.78f, 0f, y + b.tam * 0.05f, intArrayOf(if (cheia) base else corTexto, if (cheia) base else corTexto, base), floatArrayOf(0f, 0.25f, 1f), android.graphics.Shader.TileMode.CLAMP)
                    c.drawText(b.textos[i], x, y, p)
                    p.shader = null
                    c.restore()
                }
            }
            "duas_cores" -> {
                val b = bloco(textosDe(f), p, tam0 * 1.04f, linha = 1.18f)
                val vira = if (b.linhas.size > 1) b.linhas.last().first() else (b.textos.size + 1) / 2
                // a metade colorida é a que tem a palavra-chave
                val chave = f.palavras.indices.firstOrNull { forte(it) } ?: vira
                val fimColorido = chave >= vira
                cada(b, atual) { i, x, y ->
                    contornar(c, b.textos[i], x, y, p, b.tam * 0.14f, corContorno)
                    p.color = especial(i).let { if (it != 0) it else if ((i >= vira) == fimColorido) cor else corTexto }
                    c.drawText(b.textos[i], x, y, p)
                }
            }
            "balao" -> {
                val b = bloco(textosDe(f), p.apply { typeface = fonteLegenda(Typeface.create("sans-serif-medium", Typeface.NORMAL)) }, tam0 * 0.86f, junto = 0f, folga = 1.6f, linha = 1.30f)
                val fundo = if (leg.corDestaque == "padrao") 0xFF1E88FF.toInt() else corDestaque
                val maior = b.linhas.maxOf { larguraDe(b, it) }
                val x0 = inicioLinha(maior)
                val r = RectF(x0 - b.tam * 0.6f, b.topo - b.tam * 0.32f, x0 + maior + b.tam * 0.6f, b.topo + b.alt * b.linhas.size + b.tam * 0.36f)
                pincel.color = fundo
                pincel.setShadowLayer(b.tam * 0.2f, 0f, b.tam * 0.08f, Color.argb(110, 0, 0, 0))
                c.drawRoundRect(r, b.tam * 0.75f, b.tam * 0.75f, pincel)
                pincel.clearShadowLayer()
                val rabo = Path()
                rabo.moveTo(r.left + b.tam * 0.25f, r.bottom - b.tam * 0.9f)
                rabo.quadTo(r.left + b.tam * 0.2f, r.bottom, r.left - b.tam * 0.35f, r.bottom + b.tam * 0.08f)
                rabo.quadTo(r.left + b.tam * 0.5f, r.bottom + b.tam * 0.16f, r.left + b.tam * 0.95f, r.bottom - b.tam * 0.12f)
                rabo.close()
                c.drawPath(rabo, pincel)
                val letra = letraSobre(fundo)
                cada(b, atual) { i, x, y ->
                    val dita = i <= atual || atual < 0
                    val propria = if (dita) etiqueta(c, b, i, x, y, fundo, letra, pincel, f) else 0
                    p.color = if (propria != 0) propria else if (dita) letra else comAlfa(letra, 130)
                    if (propria == 0 && dita) bordaSobre(c, b.textos[i], x, y, p, b.tam, fundo)
                    c.drawText(b.textos[i], x, y, p)
                }
            }
            "maquina" -> {
                p.typeface = FontesLegenda.tipo(leg.fonteLegenda) ?: Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                val b = bloco(textosDe(f), p, tam0 * 0.80f, junto = 0f, folga = 1f, linha = 1.44f)
                var y = b.topo + b.tam * 0.98f
                pincel.color = Color.argb(205, 12, 12, 14)
                for (linha in b.linhas) {
                    val feitas = linha.filter { it <= maxOf(atual, 0) }
                    if (feitas.isEmpty()) break
                    val s = feitas.joinToString(" ") { i -> if (i == atual) b.textos[i].take(((b.textos[i].length * fracao + 7) / 8).coerceAtLeast(1)) else b.textos[i] }
                    val x = inicioLinha(larguraDe(b, linha))
                    val l = p.measureText(s)
                    val escrevendo = linha.last() >= atual
                    c.drawRoundRect(RectF(x - b.tam * 0.3f, y - b.tam * 0.96f, x + l + b.tam * (if (escrevendo) 0.85f else 0.3f), y + b.tam * 0.42f), b.tam * 0.1f, b.tam * 0.1f, pincel)
                    var xi = x
                    for (i in feitas) {
                        p.color = especial(i).let { if (it != 0) it else corTexto }
                        c.drawText(if (i == atual) b.textos[i].take(((b.textos[i].length * fracao + 7) / 8).coerceAtLeast(1)) else b.textos[i], xi, y, p)
                        xi += b.larg[i] + p.measureText(" ")
                    }
                    if (escrevendo) c.drawRect(x + l + b.tam * 0.12f, y - b.tam * 0.76f, x + l + b.tam * 0.58f, y + b.tam * 0.14f, Paint().apply { color = cor })
                    y += b.alt
                }
            }
            "quadrinhos" -> {
                p.typeface = FontesLegenda.tipo(if (leg.fonteLegenda == "padrao") "luckiest" else leg.fonteLegenda) ?: p.typeface
                val b = bloco(textosDe(f), p, tam0 * 1.22f, junto = 0.20f, folga = 0.7f, linha = 1.20f)
                cada(b, atual) { i, x, y ->
                    val on = i == atual
                    // cada palavra um pouco torta para um lado, sempre a mesma para a mesma palavra
                    val torto = (((i * 53 + b.textos[i].length * 17) % 9) - 4) * 0.55f
                    c.save()
                    c.rotate(torto, x + b.larg[i] / 2f, y - b.tam * 0.35f)
                    if (on) c.scale(mola, mola, x + b.larg[i] / 2f, y - b.tam * 0.35f)
                    val d = b.tam * 0.07f
                    contornar(c, b.textos[i], x + d * 0.6f, y + d * 1.3f, p, b.tam * 0.30f, Color.BLACK)
                    contornar(c, b.textos[i], x, y, p, b.tam * 0.26f, Color.BLACK)
                    val base = if (on || especial(i) != 0) viva(i) else corTexto
                    p.color = base
                    p.shader = android.graphics.LinearGradient(0f, y - b.tam * 0.75f, 0f, y, intArrayOf(base, base, escurecer(base, 0.80f)), floatArrayOf(0f, 0.55f, 1f), android.graphics.Shader.TileMode.CLAMP)
                    c.drawText(b.textos[i], x, y, p)
                    p.shader = null
                    c.restore()
                }
            }
            "inclinada" -> {
                p.typeface = FontesLegenda.tipo(if (leg.fonteLegenda == "padrao") "archivo" else leg.fonteLegenda) ?: p.typeface
                p.textSkewX = -0.20f
                val b = bloco(textosDe(f), p, tam0 * 1.12f, junto = 0.16f, folga = 0.9f, linha = 1.26f)
                val vermelho = if (leg.corDestaque == "padrao") 0xFFE8202A.toInt() else corDestaque
                cada(b, atual) { i, x, y ->
                    val on = i == atual
                    val bloco = corDe(f.palavras[i].texto, vermelho)
                    c.save()
                    if (on) (1f + (mola - 1f) * 0.5f).let { c.scale(it, it, x + b.larg[i] / 2f, y - b.tam * 0.35f) }
                    if (on) {
                        val m = b.tam * 0.18f
                        val s = b.tam * 0.21f // o bloco acompanha a inclinação da letra
                        val t = Path()
                        t.moveTo(x - m + s, y - b.tam * 0.88f); t.lineTo(x + b.larg[i] + m + s, y - b.tam * 0.88f)
                        t.lineTo(x + b.larg[i] + m - b.tam * 0.05f, y + b.tam * 0.18f); t.lineTo(x - m - b.tam * 0.05f, y + b.tam * 0.18f); t.close()
                        pincel.color = Color.argb(130, 0, 0, 0)
                        c.save(); c.translate(b.tam * 0.07f, b.tam * 0.08f); c.drawPath(t, pincel); c.restore()
                        pincel.color = bloco
                        c.drawPath(t, pincel)
                        p.clearShadowLayer()
                        p.color = if (clara(bloco)) 0xFF111111.toInt() else Color.WHITE
                    } else {
                        p.setShadowLayer(b.tam * 0.10f, b.tam * 0.05f, b.tam * 0.07f, Color.argb(235, 0, 0, 0))
                        // vermelho escuro em letra some no vídeo: clareia um pouco
                        p.color = corEspecial(f, i, vermelho).let { if (it == 0) corTexto else if (clara(it)) it else misturar(it, Color.WHITE, 0.22f) }
                    }
                    c.drawText(b.textos[i], x, y, p)
                    c.restore()
                }
                p.textSkewX = 0f
            }
            "cinema" -> {
                p.typeface = FontesLegenda.tipo(if (leg.fonteLegenda == "padrao") "classica" else leg.fonteLegenda) ?: Typeface.create("sans-serif-medium", Typeface.NORMAL)
                val b = bloco(textosDe(f), p, tam0 * 0.80f, junto = 0.02f, linha = 1.30f)
                val amarelo = if (escolheuLetra) corTexto else 0xFFF4E27A.toInt()
                val chave = if (leg.corDestaque == "padrao") 0xFFFFA62B.toInt() else corDestaque
                cada(b, atual) { i, x, y ->
                    contornar(c, b.textos[i], x, y, p, b.tam * 0.13f, Color.argb(225, 0, 0, 0))
                    p.setShadowLayer(b.tam * 0.14f, 0f, b.tam * 0.05f, Color.argb(160, 0, 0, 0))
                    p.color = corEspecial(f, i, chave).let { if (it != 0) it else amarelo }
                    c.drawText(b.textos[i], x, y, p)
                    p.clearShadowLayer()
                }
            }
            "minimo" -> {
                p.typeface = fonteLegenda(Typeface.create("sans-serif", Typeface.NORMAL))
                p.letterSpacing = 0.02f
                val b = bloco(textosDe(f).map { if (leg.caixaAlta) it else it.lowercase() }, p, tam0 * 0.68f, junto = 0.02f)
                p.setShadowLayer(b.tam * 0.18f, 0f, b.tam * 0.05f, Color.argb(210, 0, 0, 0))
                cada(b, atual) { i, x, y ->
                    p.color = if (i <= atual || atual < 0) corEspecial(f, i, if (leg.corDestaque != "padrao") corDestaque else 0xFFFDE68A.toInt()).let { if (it != 0) it else corTexto } else comAlfa(corTexto, 150)
                    c.drawText(b.textos[i], x, y, p)
                }
            }
            "empilhada" -> desenharEmpilhada(c, f, atual, p, cor)
            else -> return false
        }
        return true
    }

    /** Uma linha embaixo da outra, todas esticadas até a mesma largura (as palavrinhas vão junto com a próxima). */
    private fun desenharEmpilhada(c: Canvas, f: Frase, atual: Int, p: TextPaint, cor: Int) {
        val t = textosDe(f)
        val linhas = ArrayList<MutableList<Int>>()
        for (i in t.indices) {
            val solta = linhas.lastOrNull()?.let { l -> l.sumOf { t[it].count { ch -> ch.isLetterOrDigit() } } <= 3 } ?: false
            if (solta) linhas.last() += i else linhas += mutableListOf(i)
        }
        if (linhas.size > 1 && linhas.last().sumOf { t[it].length } <= 3) { val u1 = linhas.removeAt(linhas.size - 1); linhas.last() += u1 }
        val largura = (larguraMaxLegenda() * (if (lateral) 0.95f else 0.72f) * escalaLegenda()).coerceAtMost(larguraMaxLegenda() * (if (lateral) 0.95f else 1.04f))
        p.textSize = 100f
        val teto = u * 0.21f * escalaLegenda()
        val tams = linhas.map { l -> (100f * largura / p.measureText(l.joinToString(" ") { t[it] })).coerceAtMost(teto) }.toMutableList()
        var alt = tams.sumOf { it * 0.93 }.toFloat()
        val max = alturaMaxLegenda * 1.15f
        if (alt > max) { for (k in tams.indices) tams[k] = tams[k] * max / alt; alt = max }
        var y = centroSeguro(centroLegenda(), alt) - alt / 2f
        val destaque = if (!leg.palavrasChave) linhas.indexOfLast { it.first() <= maxOf(atual, 0) } else linhas.indices.firstOrNull { k -> linhas[k].any { f.palavras[it].forte } } ?: tams.indices.minByOrNull { tams[it] } ?: 0
        linhas.forEachIndexed { k, l ->
            p.textSize = tams[k]
            y += tams[k] * 0.93f
            if (l.first() <= maxOf(atual, 0)) {
                val s = l.filter { it <= maxOf(atual, 0) }.joinToString(" ") { t[it] }
                val x = xCentroLegenda() - p.measureText(l.joinToString(" ") { t[it] }) / 2f
                contornar(c, s, x, y - tams[k] * 0.12f, p, tams[k] * 0.11f, corContorno)
                p.color = l.map { corEspecial(f, it, 0) }.firstOrNull { it != 0 } ?: if (k == destaque) cor else corTexto
                c.drawText(s, x, y - tams[k] * 0.12f, p)
            }
        }
    }

    private fun desenharVisual(c: Canvas, f: Frase, atual: Int) {
        when (leg.visualLegenda) {
            "palavra" -> { desenharPalavraSolo(c, f, atual); return }
            "revista" -> { desenharRevista(c, f, atual); return }
            "caixa" -> { desenharCaixa(c, f, atual); return }
            else -> if (desenharNovo(c, leg.visualLegenda, f, atual)) return
        }
        desenharDoEstilo(c, f, atual)
    }

    /** A legenda própria de cada um dos 5 estilos. */
    private fun desenharDoEstilo(c: Canvas, f: Frase, atual: Int) {
        val e = escalaLegenda()
        val p = TextPaint(Paint.ANTI_ALIAS_FLAG)
        val pincel = Paint(Paint.ANTI_ALIAS_FLAG)
        when (estilo) {
            // Viral: grossa, com borda e sombra dura; a palavra falada pula e só ela (ou a forte) tem cor
            "viral" -> {
                p.typeface = fonteLegenda(Typeface.create("sans-serif-black", Typeface.BOLD))
                val b = bloco(textosDe(f), p, u * 0.084f * e, junto = 0.13f, folga = 0.55f, linha = 1.20f)
                val temForte = f.palavras.any { it.forte } && leg.palavrasChave
                cada(b, atual) { i, x, y ->
                    val on = i == atual
                    val cor = corEspecial(f, i, corDestaque).let { if (it != 0) it else if (on && !temForte) corDestaque else corTexto }
                    c.save()
                    if (on) c.scale(mola, mola, x + b.larg[i] / 2f, y - b.tam * 0.35f)
                    contornar(c, b.textos[i], x + b.tam * 0.03f, y + b.tam * 0.075f, p, b.tam * 0.19f, if (corContorno == Color.BLACK) Color.argb(190, 0, 0, 0) else corContorno)
                    contornar(c, b.textos[i], x, y, p, b.tam * 0.17f, corContorno)
                    p.color = cor
                    c.drawText(b.textos[i], x, y, p)
                    c.restore()
                }
            }
            // Publicitário: a palavra falada numa etiqueta colorida, letra redonda e fácil de ler
            "publicitario" -> {
                p.typeface = fonteLegenda(Typeface.create("sans-serif-black", Typeface.BOLD))
                val b = bloco(textosDe(f), p, u * 0.074f * e, junto = 0.18f, folga = 0.7f, linha = 1.32f)
                cada(b, atual) { i, x, y ->
                    val on = i == atual
                    if (on) {
                        val fundo = corDe(f.palavras[i].texto, corDestaque)
                        val m = b.tam * 0.19f
                        c.save()
                        (1f + (mola - 1.07f) * 0.6f).let { c.scale(it, it, x + b.larg[i] / 2f, y - b.tam * 0.33f) }
                        pincel.color = Color.argb(110, 0, 0, 0)
                        c.drawRoundRect(RectF(x - m, y - b.tam * 0.86f, x + b.larg[i] + m, y + b.tam * 0.30f), b.tam * 0.24f, b.tam * 0.24f, pincel)
                        pincel.color = fundo
                        c.drawRoundRect(RectF(x - m, y - b.tam * 0.92f, x + b.larg[i] + m, y + b.tam * 0.23f), b.tam * 0.24f, b.tam * 0.24f, pincel)
                        p.clearShadowLayer()
                        p.color = if (clara(fundo)) 0xFF111111.toInt() else Color.WHITE
                        c.drawText(b.textos[i], x, y, p)
                        c.restore()
                    } else {
                        contornar(c, b.textos[i], x, y, p, b.tam * 0.13f, corContorno)
                        p.color = corEspecial(f, i, corDestaque).let { if (it != 0) it else corTexto }
                        c.drawText(b.textos[i], x, y, p)
                    }
                }
            }
            // Podcast: a frase inteira numa pílula escura; quem ainda não foi falado fica apagado
            "podcast" -> {
                p.typeface = fonteLegenda(Typeface.create("sans-serif-medium", Typeface.NORMAL))
                val b = bloco(textosDe(f), p, u * 0.054f * e, junto = 0.02f, folga = 1.5f, linha = 1.34f)
                val maior = b.linhas.maxOf { larguraDe(b, it) }
                val x0 = inicioLinha(maior)
                val r = RectF(x0 - b.tam * 0.62f, b.topo - b.tam * 0.34f, x0 + maior + b.tam * 0.62f, b.topo + b.alt * b.linhas.size + b.tam * 0.30f)
                pincel.color = Color.argb(196, 14, 15, 20)
                c.drawRoundRect(r, b.tam * 0.55f, b.tam * 0.55f, pincel)
                pincel.style = Paint.Style.STROKE; pincel.strokeWidth = b.tam * 0.025f; pincel.color = Color.argb(46, 255, 255, 255)
                c.drawRoundRect(r, b.tam * 0.55f, b.tam * 0.55f, pincel)
                pincel.style = Paint.Style.FILL
                cada(b, atual) { i, x, y ->
                    p.color = if (i <= atual || atual < 0) corEspecial(f, i, corDestaque).let { if (it != 0) it else corTexto } else comAlfa(corTexto, 118)
                    c.drawText(b.textos[i], x, y, p)
                }
            }
            // Cinematográfico: itálico fino com serifa, pequeno, e só um tom de luz quente na palavra-chave
            "cinematografico" -> {
                p.typeface = fonteLegenda(TiposMotion.serifa())
                val b = bloco(textosDe(f), p, u * 0.084f * e, junto = 0.02f, linha = 1.18f)
                p.setShadowLayer(b.tam * 0.22f, 0f, b.tam * 0.04f, Color.argb(200, 0, 0, 0))
                cada(b, atual) { i, x, y ->
                    p.color = if (i <= atual || atual < 0) corEspecial(f, i, if (leg.corDestaque == "padrao") 0xFFF0CF94.toInt() else corDestaque).let { if (it != 0) it else if (corTexto == Color.WHITE) 0xFFFBF6EA.toInt() else corTexto } else comAlfa(corTexto, 170)
                    c.drawText(b.textos[i], x, y, p)
                }
            }
            // Clean: letra branca normal, e só a palavra importante ganha uma cor suave
            else -> {
                p.typeface = fonteLegenda(Typeface.create("sans-serif-medium", Typeface.NORMAL))
                val b = bloco(textosDe(f), p, u * 0.062f * e, junto = 0.03f, linha = 1.26f)
                val suave = if (leg.corDestaque == "padrao") 0xFFFDE047.toInt() else corDestaque
                cada(b, atual) { i, x, y ->
                    contornar(c, b.textos[i], x, y, p, b.tam * 0.075f, if (corContorno == Color.BLACK) Color.argb(150, 0, 0, 0) else corContorno)
                    p.setShadowLayer(b.tam * 0.20f, 0f, b.tam * 0.05f, Color.argb(190, 0, 0, 0))
                    p.color = corEspecial(f, i, suave).let { if (it != 0) it else corTexto }
                    c.drawText(b.textos[i], x, y, p)
                    p.clearShadowLayer()
                }
            }
        }
    }

    private fun desenharDestaque(c: Canvas, d: Destaque, passo: Int) {
        // Adesivo pequeno no canto de cima, alternando os lados: não tampa rosto nem legenda.
        val s = floatArrayOf(0.6f, 1.08f, 0.97f, 1f, 1f, 1f)[passo]
        val alfa = (floatArrayOf(1f, 1f, 1f, 1f, 0.66f, 0.33f)[passo] * 255).toInt()
        val cor = if (corDestaque == Color.WHITE) ROXO else corDestaque
        val direita = destaques.indexOf(d) % 2 == 0
        if (d.tipo == "seta") {
            val yLegenda = when (leg.posicaoLegenda) {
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

/** Visuais que mudam durante a palavra (o quadro redesenha 8 vezes por palavra). */
private val COM_PULO = setOf("palavra", "padrao", "quadrinhos", "inclinada", "duas_cores", "gradiente", "tresd", "adesivo")
private val COM_FRACAO = setOf("karaoke", "marcador_um", "sublinhado", "maquina")
