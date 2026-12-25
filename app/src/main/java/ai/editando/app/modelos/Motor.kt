package ai.editando.app.modelos

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Posição da imagem na tela num instante: escala, deslocamento (fração da tela), giro e espelho. */
data class Transf(val s: Float = 1f, val tx: Float = 0f, val ty: Float = 0f, val rot: Float = 0f, val sx: Float = 1f)

/**
 * Motor dos modelos. Sabe, para qualquer instante do vídeo:
 *  - qual cena está na tela e em que ponto dela;
 *  - como a imagem se move (zoom, tremida, giro, deslize...);
 *  - o que vai por cima (flash, moldura, partículas, textos animados, filtro de cor).
 * A prévia na tela e a exportação usam exatamente as mesmas contas, então o que a pessoa vê é o que sai.
 */
class Motor(
    val modelo: Modelo,
    private val valores: Map<String, String>,
    private val idioma: String,
    val w: Int,
    val h: Int,
    private val fonte: (String?) -> Typeface,
    private val edicoes: Map<String, EdicaoTexto> = emptyMap(),   // textos que a pessoa mudou
    private val extras: List<TextoModelo> = emptyList(),          // textos que a pessoa acrescentou
    private val recortes: Map<Int, Recorte> = emptyMap(),         // enquadramento de cada mídia
) {
    /** Fotos das colagens (grupo -> imagem). Quem usa o motor preenche; a colagem é desenhada por aqui. */
    var fotoDoGrupo: (Int, Int, Double) -> Bitmap? = { _, _, _ -> null }
    /** Texto que está sendo editado: aparece inteiro e parado. */
    var selecionado: String? = null
    /** Onde cada texto e cada foto foram desenhados no último quadro (para saber o que a pessoa tocou). */
    val caixas = LinkedHashMap<String, RectF>()
    val caixasFoto = LinkedHashMap<Int, RectF>()
    private val elementos = Elementos(fonte)

    fun recorte(grupo: Int): Recorte = recortes[grupo] ?: Recorte()
    val duracao = modelo.duracao
    private val bpm = modelo.musica.bpm.coerceIn(50.0, 200.0)
    private val batida = 60.0 / bpm
    private val inicios = DoubleArray(modelo.cenas.size).also { a -> var t = 0.0; modelo.cenas.forEachIndexed { i, c -> a[i] = t; t += c.dur } }
    /** Medida base (largura no 9:16), para textos e enfeites terem o mesmo tamanho em todo formato. */
    private val u = min(w.toFloat(), h * 0.5625f)
    private val corFundo = modelo.cores.getOrNull(1) ?: 0xFF111111.toInt()
    private val corAcento = modelo.cores.getOrNull(0) ?: 0xFF6F3FF5.toInt()

    fun cenaEm(t: Double): Int {
        var i = 0
        while (i + 1 < inicios.size && t >= inicios[i + 1]) i++
        return i
    }

    fun inicio(i: Int) = inicios[i]

    // ------------------------------------------------------------------ movimento

    private fun easeOut(p: Double) = 1 - (1 - p).let { it * it * it }
    private fun easeInOut(p: Double) = if (p < 0.5) 4 * p * p * p else 1 - (-2 * p + 2).let { it * it * it } / 2
    private fun easeOutBack(p: Double): Double { val c1 = 1.70158; val c3 = c1 + 1; return 1 + c3 * (p - 1).let { it * it * it } + c1 * (p - 1).let { it * it } }

    /** Fase da batida (0 no tempo da batida, sobe até 1 na próxima). */
    private fun faseBatida(tGlobal: Double) = (tGlobal / batida) - floor(tGlobal / batida)

    private fun ruido(seed: Int, t: Double): Double {
        // ruído suave (soma de senos com fases diferentes): tremida natural, sem "pulos"
        val a = seed * 12.9898
        return (sin(t * 23.1 + a) * 0.5 + sin(t * 37.7 + a * 1.7) * 0.3 + sin(t * 61.3 + a * 2.3) * 0.2)
    }

    fun transf(i: Int, tl: Double): Transf {
        val c = modelo.cenas[i]
        val d = c.dur
        val p = (tl / d).coerceIn(0.0, 1.0)
        val tg = inicios[i] + tl
        var s = 1.0; var tx = 0.0; var ty = 0.0; var rot = 0.0; var sx = 1.0
        when (c.mov) {
            "zoom_in" -> s = 1.0 + 0.16 * easeInOut(p)
            "zoom_out" -> s = 1.18 - 0.16 * easeInOut(p)
            "ken_burns" -> { s = 1.10 + 0.08 * p; tx = -0.035 + 0.07 * p; ty = 0.02 - 0.04 * p }
            "pulso" -> { val f = faseBatida(tg); s = 1.03 + 0.07 * exp(-f * 7) }
            "batida_zoom" -> { val n = floor(tl / batida).toInt(); s = 1.0 + 0.06 * (n % 4) }
            "tremer" -> { s = 1.08; tx = ruido(i, tg) * 0.018; ty = ruido(i + 7, tg) * 0.018; rot = ruido(i + 3, tg) * 1.2 }
            "tremer_forte" -> { s = 1.15; tx = ruido(i, tg * 1.6) * 0.045; ty = ruido(i + 7, tg * 1.6) * 0.045; rot = ruido(i + 3, tg * 1.6) * 3.0 }
            "balanco" -> { s = 1.08; rot = sin(tg * PI * 2 / (batida * 4)) * 3.0 }
            "girar_entrada" -> { val q = (tl / 0.45).coerceIn(0.0, 1.0); s = 1.0 + 0.3 * (1 - easeOut(q)) + 0.04 * p; rot = -14 * (1 - easeOutBack(q)) }
            "deslizar_esq" -> { s = 1.14; tx = 0.055 - 0.11 * easeInOut(p) }
            "deslizar_dir" -> { s = 1.14; tx = -0.055 + 0.11 * easeInOut(p) }
            "subir" -> { s = 1.14; ty = 0.05 - 0.10 * easeInOut(p) }
            "descer" -> { s = 1.14; ty = -0.05 + 0.10 * easeInOut(p) }
            "zoom_rapido" -> { val q = (tl / 0.28).coerceIn(0.0, 1.0); s = 1.0 + 0.35 * (1 - easeOut(q)) + 0.05 * p }
            "respirar" -> s = 1.04 + 0.03 * sin(tg * PI * 2 / (batida * 2))
            "giro3d" -> { val q = (tl / 0.4).coerceIn(0.0, 1.0); sx = cos((1 - easeOut(q)) * PI / 2).coerceAtLeast(0.02); s = 1.04 }
            "espelho" -> { sx = -1.0; s = 1.05 + 0.08 * p }
            "zoom_batida" -> { val f = faseBatida(tg); s = 1.0 + 0.12 * exp(-f * 5) + 0.06 * p }
            "flutuar" -> { s = 1.08; ty = sin(tg * 1.7) * 0.012; tx = cos(tg * 1.3) * 0.010; rot = sin(tg * 1.1) * 1.0 }
        }
        // transição de entrada
        val e = c.ent
        val q = (tl / 0.32).coerceIn(0.0, 1.0)
        when (e) {
            "zoom" -> s *= 1.0 + 0.45 * (1 - easeOut(q))
            "zoom_out" -> s *= 0.65 + 0.35 * easeOut(q)
            "giro" -> { rot += 28 * (1 - easeOut(q)); s *= 1.0 + 0.35 * (1 - easeOut(q)) }
            "deslizar" -> tx += 1.0 * (1 - easeOut(q))
            "deslizar_esq" -> tx -= 1.0 * (1 - easeOut(q))
            "subir" -> ty += 1.0 * (1 - easeOut(q))
            "descer" -> ty -= 1.0 * (1 - easeOut(q))
            "tremor", "glitch" -> if (tl < 0.22) { tx += ruido(i, tg * 3) * 0.06; ty += ruido(i + 5, tg * 3) * 0.04 }
            "balancar" -> rot += sin(tl * 40) * 10 * (1 - q)
        }
        // efeito de saída (últimos 0,25 s)
        val r = ((tl - (d - 0.25)) / 0.25).coerceIn(0.0, 1.0)
        when (c.sai) {
            "zoom" -> s *= 1.0 + 0.4 * r * r
            "giro" -> { rot -= 25 * r * r; s *= 1.0 + 0.3 * r * r }
            "deslizar" -> tx -= r * r * 1.0
        }
        // molduras que encolhem a foto
        when (c.quadro) {
            "polaroid" -> { s *= 0.70; ty -= 0.035; rot += if (i % 2 == 0) -3.0 else 2.5 }
            "post" -> { s *= 0.72; ty -= 0.01 }
            "cartao" -> { s *= 0.84 }
            "tela_dividida" -> {}
        }
        return Transf(s.toFloat(), tx.toFloat(), ty.toFloat(), rot.toFloat(), sx.toFloat())
    }

    /** Matriz em pixels (para a prévia): imagem já preenchendo a tela, transformada em volta do centro. */
    fun matrizPx(tr: Transf): Matrix = Matrix().apply {
        postTranslate(-w / 2f, -h / 2f)
        postScale(tr.s * tr.sx, tr.s)
        postRotate(tr.rot)
        postTranslate(w / 2f + tr.tx * w, h / 2f + tr.ty * h)
    }

    /**
     * A mesma matriz no espaço do Media3 (coordenadas de -1 a 1, y para cima).
     * Conversão: P⁻¹ · M · P, com P levando de NDC para pixels centrados.
     */
    fun matrizNdc(tr: Transf): Matrix = Matrix().apply {
        // NDC -> pixels centrados (y para baixo)
        postScale(w / 2f, -h / 2f)
        postScale(tr.s * tr.sx, tr.s)
        postRotate(tr.rot)
        postTranslate(tr.tx * w, tr.ty * h)
        // pixels centrados -> NDC
        postScale(2f / w, -2f / h)
    }

    // ------------------------------------------------------------------ cor

    /** Filtro de cor como matriz 4x5 (formato do Android). A exportação converte para o Media3. */
    fun matrizCor(i: Int): FloatArray? {
        val f = modelo.cenas[i].filtro ?: modelo.filtro
        return Filtros.matriz(f)
    }

    // ------------------------------------------------------------------ desenho

    private val pinta = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val pintaCor = Paint(Paint.ANTI_ALIAS_FLAG)

    /**
     * Desenha o quadro inteiro (para a prévia): mídia da cena + tudo por cima.
     * midia(i) devolve a imagem daquela cena (foto ou quadro do vídeo), ou null (desenha um fundo).
     */
    fun desenharQuadro(c: Canvas, t: Double, midia: (Int, Int, Double) -> Bitmap?) {
        caixas.clear(); caixasFoto.clear()
        fotoDoGrupo = midia
        val tt = t.coerceIn(0.0, max(0.0, duracao - 1e-3))
        val i = cenaEm(tt)
        val tl = tt - inicios[i]
        c.drawColor(Color.BLACK)
        val cena = modelo.cenas[i]
        if (cena.colagem) { desenharSobre(c, i, tl); return }
        val b = midia(cena.grupoReal, i, tl)
        val tr = transf(i, tl)
        if (b != null) {
            // recorta para cobrir a tela (com o enquadramento da pessoa) e depois a transformação da cena
            c.save()
            c.concat(matrizPx(tr))
            pinta.colorFilter = matrizCor(i)?.let { ColorMatrixColorFilter(ColorMatrix(it)) }
            c.drawBitmap(b, janelaPx(b, w.toFloat() / h, recorte(cena.grupoReal)), RectF(0f, 0f, w.toFloat(), h.toFloat()), pinta)
            pinta.colorFilter = null
            c.restore()
            caixasFoto[cena.grupoReal] = RectF(0f, 0f, w.toFloat(), h.toFloat())
        } else {
            desenharVazio(c, i, tr)
        }
        desenharSobre(c, i, tl)
    }

    private fun janelaPx(b: Bitmap, proporcao: Float, rec: Recorte): android.graphics.Rect {
        val j = rec.janela(b.width.toFloat() / b.height, proporcao)
        return android.graphics.Rect((j.left * b.width).toInt(), (j.top * b.height).toInt(), (j.right * b.width).toInt().coerceAtLeast(1), (j.bottom * b.height).toInt().coerceAtLeast(1))
    }

    // ------------------------------------------------------------------ colagem (várias fotos ao mesmo tempo)

    private var fundoPronto: Bitmap? = null
    private var fundoDe: Bitmap? = null

    private fun desenharFundo(c: Canvas, cena: CenaModelo, i: Int, tl: Double) {
        val f = cena.fundo
        when {
            f == "desfoque" -> {
                val b = fotoDoGrupo(cena.fotos.first().grupo, i, tl)
                if (b != null) {
                    if (fundoDe !== b || fundoPronto == null) {
                        // desfoque barato: reduz bem a imagem em etapas e estica com filtro
                        val j = janelaPx(b, w.toFloat() / h, Recorte())
                        val p1 = Bitmap.createBitmap(b, j.left, j.top, j.width().coerceAtMost(b.width - j.left), j.height().coerceAtMost(b.height - j.top))
                        val p2 = Bitmap.createScaledBitmap(p1, 72, max(2, 72 * h / w), true)
                        val p3 = Bitmap.createScaledBitmap(p2, 18, max(2, 18 * h / w), true)
                        fundoPronto = Bitmap.createScaledBitmap(p3, 90, max(2, 90 * h / w), true)
                        fundoDe = b
                    }
                    c.drawBitmap(fundoPronto!!, null, RectF(-w * 0.04f, -h * 0.04f, w * 1.04f, h * 1.04f), pinta)
                    c.drawColor(0x55000000)
                } else c.drawColor(corFundo)
            }
            f == "papel" -> {
                c.drawColor(0xFFF3EEE3.toInt())
                // fibras do papel: riscos bem claros, sempre nos mesmos lugares
                val rnd = java.util.Random(7)
                pintaCor.shader = null
                repeat(420) {
                    pintaCor.color = if (it % 2 == 0) 0x12806040 else 0x22FFFFFF
                    pintaCor.strokeWidth = u * 0.002f
                    val x = rnd.nextFloat() * w; val y = rnd.nextFloat() * h
                    c.drawLine(x, y, x + (rnd.nextFloat() - 0.5f) * u * 0.05f, y + (rnd.nextFloat() - 0.5f) * u * 0.02f, pintaCor)
                }
            }
            f == "quadriculado" -> {
                c.drawColor(0xFFFBFAF6.toInt())
                pintaCor.shader = null; pintaCor.color = 0x333A6EA5; pintaCor.strokeWidth = u * 0.0022f
                val passo = u * 0.055f
                var x = passo / 2; while (x < w) { c.drawLine(x, 0f, x, h.toFloat(), pintaCor); x += passo }
                var y = passo / 2; while (y < h) { c.drawLine(0f, y, w.toFloat(), y, pintaCor); y += passo }
            }
            f.contains(",") -> {
                val cs = f.split(",").map { corDe(it) }
                pintaCor.shader = LinearGradient(0f, 0f, 0f, h.toFloat(), cs.toIntArray(), null, Shader.TileMode.CLAMP)
                c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), pintaCor)
                pintaCor.shader = null
            }
            f.isNotEmpty() -> c.drawColor(corDe(f))
            else -> c.drawColor(corFundo)
        }
    }

    private fun corDe(s: String): Int = try { Color.parseColor(s.trim()) } catch (_: Exception) { Color.BLACK }

    private fun desenharColagem(c: Canvas, cena: CenaModelo, i: Int, tl: Double) {
        desenharFundo(c, cena, i, tl)
        for (f in cena.fotos) {
            if (tl < f.ini) continue
            val a = tl - f.ini
            val e = (a / 0.28).coerceIn(0.0, 1.0)
            var esc = 1.0; var alfa = 1.0; var dx = 0.0; var dy = 0.0; var rot = f.rot.toDouble()
            when (f.anim) {
                "pop" -> esc = 0.6 + 0.4 * easeOutBack(e)
                "carimbo" -> { esc = 1.0 + 0.5 * (1 - easeOut(e)); alfa = e }
                "fade" -> alfa = e
                "subir" -> dy = (1 - easeOut(e)) * h * 0.5
                "descer" -> dy = -(1 - easeOut(e)) * h * 0.6
                "esquerda" -> dx = -(1 - easeOut(e)) * w
                "direita" -> dx = (1 - easeOut(e)) * w
                "cair" -> { dy = -(1 - easeOutBack(e)) * h * 0.25; rot += (1 - e) * 14; alfa = e }
            }
            // movimento da cena inteira (zoom leve, balanço...) vale para as fotos também
            val fw = f.w * w; val fh = f.h * h
            val cx = f.x * w; val cy = f.y * h
            c.save()
            c.translate((cx + dx).toFloat(), (cy + dy).toFloat())
            c.rotate(rot.toFloat())
            c.scale(esc.toFloat(), esc.toFloat())
            val area = RectF(-fw / 2, -fh / 2, fw / 2, fh / 2)
            val bd = f.borda * w
            val r = f.raio * w
            pintaCor.shader = null
            if (bd > 0 || f.sombra) {
                val m = RectF(area.left - bd, area.top - bd, area.right + bd, area.bottom + bd + f.base * w)
                if (f.sombra) {
                    pintaCor.color = 0x55000000; pintaCor.alpha = (0x55 * alfa).toInt()
                    pintaCor.maskFilter = BlurMaskFilter(u * 0.022f, BlurMaskFilter.Blur.NORMAL)
                    c.drawRoundRect(RectF(m.left + u * 0.006f, m.top + u * 0.014f, m.right + u * 0.006f, m.bottom + u * 0.014f), r + bd, r + bd, pintaCor)
                    pintaCor.maskFilter = null
                }
                if (bd > 0) {
                    pintaCor.color = f.corBorda; pintaCor.alpha = (Color.alpha(f.corBorda) * alfa).toInt()
                    val rb = if (r > 0) r + bd else u * 0.004f
                    c.drawRoundRect(m, rb, rb, pintaCor)
                }
            }
            c.save()
            if (r > 0) c.clipPath(Path().apply { addRoundRect(area, r, r, Path.Direction.CW) })
            val b = fotoDoGrupo(f.grupo, i, tl)
            if (b != null) {
                val filtro = f.filtro ?: cena.filtro ?: modelo.filtro
                pinta.colorFilter = Filtros.matriz(filtro)?.let { ColorMatrixColorFilter(ColorMatrix(it)) }
                pinta.alpha = (alfa * 255).toInt()
                // aproximação lenta dentro do quadro: a foto parada ganha vida
                val rec = recorte(f.grupo)
                val z = if (cena.mov == "zoom_in") 1f + 0.10f * (tl / cena.dur).toFloat() else 1f
                c.drawBitmap(b, janelaPx(b, fw / fh, rec.copy(zoom = rec.zoom * z)), area, pinta)
                pinta.colorFilter = null; pinta.alpha = 255
            } else {
                pintaCor.color = 0xFFBDBDBD.toInt(); pintaCor.alpha = (alfa * 255).toInt()
                c.drawRect(area, pintaCor)
            }
            c.restore()
            c.restore()
            pintaCor.alpha = 255
            caixasFoto[f.grupo] = RectF(cx - fw / 2, cy - fh / 2, cx + fw / 2, cy + fh / 2)
        }
    }

    /** Sem mídia (capa da prévia antes de escolher): cartão colorido com o número da cena. */
    private fun desenharVazio(c: Canvas, i: Int, tr: Transf) {
        val cores = modelo.cores
        val a = cores[i % cores.size]
        val b = cores[(i + 1) % cores.size]
        c.save()
        c.concat(matrizPx(tr))
        pintaCor.shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), a, b, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), pintaCor)
        pintaCor.shader = null
        // silhueta simples de "pessoa" para lembrar que ali vai a mídia
        pintaCor.color = 0x33FFFFFF
        c.drawCircle(w / 2f, h * 0.40f, u * 0.13f, pintaCor)
        c.drawRoundRect(RectF(w / 2f - u * 0.24f, h * 0.40f + u * 0.17f, w / 2f + u * 0.24f, h * 0.40f + u * 0.52f), u * 0.2f, u * 0.2f, pintaCor)
        c.restore()
    }

    /** Tudo o que vai por cima da mídia. A exportação desenha só isto numa camada transparente. */
    fun desenharSobre(c: Canvas, i: Int, tl: Double) {
        val cena = modelo.cenas[i]
        val tg = inicios[i] + tl
        val tr = transf(i, tl)
        if (cena.colagem) desenharColagem(c, cena, i, tl)
        desenharMoldura(c, cena.quadro, i, tl, tr)
        desenharEnfeite(c, cena.quadro, tg)
        if (cena.enfeite != "nenhum") desenharEnfeite(c, cena.enfeite, tg)
        // textos da cena
        cena.textos.forEachIndexed { k, tx ->
            val fim = if (tx.fim < 0) cena.dur else tx.fim
            if (tl >= tx.ini && tl < fim) desenharTexto(c, "c${i}t$k", tx, tl - tx.ini, fim - tx.ini, tg)
        }
        // textos do vídeo todo
        modelo.camadas.forEachIndexed { k, tx -> camada(c, "k$k", tx, tg) }
        // textos que a pessoa acrescentou
        extras.forEachIndexed { k, tx -> camada(c, "n$k", tx, tg) }
        desenharTransicao(c, cena, i, tl)
    }

    private fun camada(c: Canvas, chave: String, tx: TextoModelo, tg: Double) {
        val fim = if (tx.fim < 0) duracao else tx.fim
        if (tg >= tx.ini && tg < fim) desenharTexto(c, chave, tx, tg - tx.ini, fim - tx.ini, tg)
    }

    /** Todos os textos do modelo, com a chave e o instante em que cada um já está inteiro na tela. */
    data class ItemTexto(val chave: String, val tx: TextoModelo, val instante: Double)

    fun itensDeTexto(): List<ItemTexto> {
        fun meio(ini: Double, fim: Double) = ini + min(1.6, (fim - ini) * 0.6)
        val l = ArrayList<ItemTexto>()
        modelo.camadas.forEachIndexed { k, x -> l += ItemTexto("k$k", x, meio(x.ini, if (x.fim < 0) duracao else x.fim)) }
        modelo.cenas.forEachIndexed { i, cn -> cn.textos.forEachIndexed { k, x -> l += ItemTexto("c${i}t$k", x, inicios[i] + meio(x.ini, if (x.fim < 0) cn.dur else x.fim)) } }
        extras.forEachIndexed { k, x -> l += ItemTexto("n$k", x, meio(x.ini, if (x.fim < 0) duracao else x.fim)) }
        return l.filter { edicoes[it.chave]?.apagado != true }.sortedBy { it.instante }
    }

    /** O que está escrito agora nesse texto (já com a mudança da pessoa). */
    fun textoAtual(chave: String, tx: TextoModelo): String = edicoes[chave]?.texto ?: resolver(tx.t)

    /** O texto tocado nesse ponto (o de cima primeiro). */
    fun textoEm(x: Float, y: Float): String? = caixas.entries.toList().asReversed().firstOrNull { it.value.contains(x, y) }?.key

    /** A foto tocada nesse ponto. */
    fun fotoEm(x: Float, y: Float): Int? = caixasFoto.entries.toList().asReversed().firstOrNull { it.value.contains(x, y) }?.key

    // ------------------------------------------------------------------ transições (por cima)

    private fun desenharTransicao(c: Canvas, cena: CenaModelo, i: Int, tl: Double) {
        fun cobrir(cor: Int, alfa: Double) {
            if (alfa <= 0.003) return
            pintaCor.shader = null
            pintaCor.color = cor
            pintaCor.alpha = (alfa.coerceIn(0.0, 1.0) * 255).toInt()
            c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), pintaCor)
            pintaCor.alpha = 255
        }
        when (cena.ent) {
            "flash" -> cobrir(Color.WHITE, 1 - tl / 0.22)
            "flash_preto", "fade" -> cobrir(Color.BLACK, 1 - tl / 0.30)
            "brilho" -> cobrir(Color.WHITE, 0.7 * (1 - tl / 0.4))
            "piscar" -> if (tl < 0.24 && ((tl / 0.06).toInt() % 2 == 0)) cobrir(Color.WHITE, 0.85)
            "glitch" -> if (tl < 0.22) desenharGlitch(c, i, tl)
            "cor" -> cobrir(corAcento, 1 - tl / 0.25)
        }
        val r = tl - (cena.dur - 0.2)
        when (cena.sai) {
            "flash" -> if (r > 0) cobrir(Color.WHITE, r / 0.2)
            "escurecer" -> if (r > 0) cobrir(Color.BLACK, r / 0.2)
        }
    }

    private fun desenharGlitch(c: Canvas, i: Int, tl: Double) {
        val n = 6
        for (k in 0 until n) {
            val y = ((sin(k * 91.7 + tl * 300 + i) * 0.5 + 0.5) * h).toFloat()
            val alt = (u * (0.01 + 0.04 * abs(sin(k * 13.1 + tl * 120)))).toFloat()
            pintaCor.color = if (k % 2 == 0) 0x99FF2D75.toInt() else 0x9900E5FF.toInt()
            c.drawRect(0f, y, w.toFloat(), y + alt, pintaCor)
        }
    }

    // ------------------------------------------------------------------ molduras

    private fun retanguloFoto(tr: Transf): Path {
        val p = Path()
        p.addRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), Path.Direction.CW)
        p.transform(matrizPx(tr))
        return p
    }

    private fun desenharMoldura(c: Canvas, q: String, i: Int, tl: Double, tr: Transf) {
        when (q) {
            "polaroid", "cartao", "post" -> {
                // fundo colorido em volta da foto (com "buraco" onde a foto aparece)
                val foto = retanguloFoto(tr)
                val fundo = Path().apply { addRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), Path.Direction.CW); op(foto, Path.Op.DIFFERENCE) }
                pintaCor.shader = LinearGradient(0f, 0f, 0f, h.toFloat(), corFundo, misturar(corFundo, corAcento, 0.35f), Shader.TileMode.CLAMP)
                c.drawPath(fundo, pintaCor)
                pintaCor.shader = null
                c.save()
                c.concat(matrizPx(tr))
                when (q) {
                    "polaroid" -> {
                        val b = w * 0.045f
                        val borda = Path().apply {
                            addRect(RectF(-b, -b, w + b, h + b * 5.5f), Path.Direction.CW)
                            addRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), Path.Direction.CCW)
                            fillType = Path.FillType.EVEN_ODD
                        }
                        pintaCor.color = 0x55000000
                        pintaCor.maskFilter = BlurMaskFilter(w * 0.03f, BlurMaskFilter.Blur.NORMAL)
                        c.drawRect(RectF(-b + w * 0.02f, -b + w * 0.03f, w + b + w * 0.02f, h + b * 5.5f + w * 0.03f), pintaCor)
                        pintaCor.maskFilter = null
                        pintaCor.color = 0xFFF8F5EE.toInt()
                        c.drawPath(borda, pintaCor)
                    }
                    "post" -> desenharPost(c)
                    "cartao" -> {
                        pintaCor.style = Paint.Style.STROKE
                        pintaCor.strokeWidth = w * 0.02f
                        pintaCor.color = Color.WHITE
                        c.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), w * 0.04f, w * 0.04f, pintaCor)
                        pintaCor.style = Paint.Style.FILL
                    }
                }
                c.restore()
            }
            "borda_branca" -> {
                val b = u * 0.035f
                pintaCor.color = Color.WHITE
                c.drawRect(0f, 0f, w.toFloat(), b, pintaCor); c.drawRect(0f, h - b, w.toFloat(), h.toFloat(), pintaCor)
                c.drawRect(0f, 0f, b, h.toFloat(), pintaCor); c.drawRect(w - b, 0f, w.toFloat(), h.toFloat(), pintaCor)
            }
            "cinema" -> {
                val b = h * 0.11f
                pintaCor.color = Color.BLACK
                c.drawRect(0f, 0f, w.toFloat(), b, pintaCor); c.drawRect(0f, h - b, w.toFloat(), h.toFloat(), pintaCor)
            }
            "rec" -> desenharRec(c, inicios[i] + tl)
            "vhs" -> desenharVhs(c, inicios[i] + tl)
            "vinheta" -> desenharVinheta(c, 0.75f)
            "neon" -> desenharNeon(c, inicios[i] + tl)
        }
    }

    private fun desenharPost(c: Canvas) {
        // cartão de "post" genérico (sem marca de rede social): topo com avatar e nome, base com ícones
        val topo = w * 0.15f; val base = w * 0.2f
        pintaCor.color = Color.WHITE
        val card = Path().apply {
            addRoundRect(RectF(-w * 0.03f, -topo, w * 1.03f, h + base), w * 0.04f, w * 0.04f, Path.Direction.CW)
            addRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), Path.Direction.CCW)
            fillType = Path.FillType.EVEN_ODD
        }
        c.drawPath(card, pintaCor)
        pintaCor.color = misturar(corAcento, Color.WHITE, 0.2f)
        c.drawCircle(w * 0.07f, -topo / 2, topo * 0.28f, pintaCor)
        pintaCor.color = 0xFF222222.toInt()
        c.drawRoundRect(RectF(w * 0.14f, -topo * 0.58f, w * 0.48f, -topo * 0.44f), 8f, 8f, pintaCor)
        pintaCor.color = 0xFFBBBBBB.toInt()
        c.drawRoundRect(RectF(w * 0.14f, -topo * 0.36f, w * 0.34f, -topo * 0.26f), 8f, 8f, pintaCor)
        // ícones: coração, balão, avião (desenhos simples)
        pintaCor.color = 0xFFFF3B5C.toInt()
        desenharCoracao(c, w * 0.07f, h + base * 0.38f, w * 0.045f, pintaCor)
        pintaCor.style = Paint.Style.STROKE; pintaCor.strokeWidth = w * 0.009f; pintaCor.color = 0xFF222222.toInt()
        c.drawCircle(w * 0.19f, h + base * 0.38f, w * 0.035f, pintaCor)
        val av = Path().apply { moveTo(w * 0.27f, h + base * 0.30f); lineTo(w * 0.35f, h + base * 0.38f); lineTo(w * 0.27f, h + base * 0.46f); close() }
        c.drawPath(av, pintaCor)
        pintaCor.style = Paint.Style.FILL
        pintaCor.color = 0xFF222222.toInt()
        c.drawRoundRect(RectF(w * 0.03f, h + base * 0.62f, w * 0.40f, h + base * 0.72f), 8f, 8f, pintaCor)
    }

    private fun desenharRec(c: Canvas, tg: Double) {
        val m = u * 0.06f
        val l = u * 0.11f
        val pf = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; style = Paint.Style.STROKE; strokeWidth = u * 0.008f }
        // cantoneiras
        for ((x, y, dx, dy) in listOf(
            arrayOf(m, m, 1f, 1f), arrayOf(w - m, m, -1f, 1f), arrayOf(m, h - m, 1f, -1f), arrayOf(w - m, h - m, -1f, -1f),
        )) {
            c.drawLine(x, y, x + l * dx, y, pf); c.drawLine(x, y, x, y + l * dy, pf)
        }
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = u * 0.045f; typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD) }
        if ((tg * 2).toInt() % 2 == 0) {
            pintaCor.color = 0xFFFF2B2B.toInt()
            c.drawCircle(m + u * 0.05f, m + u * 0.08f, u * 0.018f, pintaCor)
        }
        c.drawText("REC", m + u * 0.085f, m + u * 0.095f, tp)
        val s = tg.toInt()
        val quadro = ((tg - s) * 30).toInt()
        c.drawText("00:%02d:%02d:%02d".format(s / 60, s % 60, quadro), w - m - u * 0.36f, m + u * 0.095f, tp)
        tp.textSize = u * 0.035f
        c.drawText("4K  60FPS", m + u * 0.02f, h - m - u * 0.03f, tp)
        // bateria
        pf.strokeWidth = u * 0.005f
        c.drawRect(w - m - u * 0.12f, h - m - u * 0.07f, w - m - u * 0.03f, h - m - u * 0.03f, pf)
        pintaCor.color = Color.WHITE
        c.drawRect(w - m - u * 0.115f, h - m - u * 0.065f, w - m - u * 0.06f, h - m - u * 0.035f, pintaCor)
    }

    private fun desenharVhs(c: Canvas, tg: Double) {
        pintaCor.color = 0x14000000
        var y = 0f
        val passo = max(3f, h / 360f)
        while (y < h) { c.drawRect(0f, y, w.toFloat(), y + passo / 2, pintaCor); y += passo }
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textSize = u * 0.055f; typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setShadowLayer(u * 0.01f, u * 0.006f, 0f, 0xFFFF2D75.toInt())
        }
        c.drawText("PLAY ▶", u * 0.07f, u * 0.13f, tp)
        val cal = Calendar.getInstance()
        val meses = arrayOf("JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC")
        tp.textSize = u * 0.045f
        c.drawText("%s. %02d %d".format(meses[cal.get(Calendar.MONTH)], cal.get(Calendar.DAY_OF_MONTH), cal.get(Calendar.YEAR)), u * 0.07f, h - u * 0.16f, tp)
        val s = tg.toInt()
        c.drawText("AM 0%d:%02d:%02d".format(9 + s / 3600, (s / 60) % 60, s % 60), u * 0.07f, h - u * 0.09f, tp)
        // faixa de "tracking" passando
        val fy = (((tg * 0.35) % 1.0) * h).toFloat()
        pintaCor.color = 0x22FFFFFF
        c.drawRect(0f, fy, w.toFloat(), fy + u * 0.03f, pintaCor)
    }

    private fun desenharVinheta(c: Canvas, forca: Float) {
        pintaCor.shader = RadialGradient(w / 2f, h / 2f, max(w, h) * 0.72f, intArrayOf(0x00000000, 0x00000000, ((forca * 255).toInt() shl 24)), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), pintaCor)
        pintaCor.shader = null
    }

    private fun desenharNeon(c: Canvas, tg: Double) {
        val m = u * 0.04f
        val pulso = 0.6f + 0.4f * exp(-faseBatida(tg) * 4).toFloat()
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = u * 0.012f; color = corAcento
            maskFilter = BlurMaskFilter(u * 0.03f * pulso, BlurMaskFilter.Blur.SOLID)
        }
        c.drawRoundRect(RectF(m, m, w - m, h - m), u * 0.05f, u * 0.05f, p)
    }

    // ------------------------------------------------------------------ enfeites (partículas)

    private fun desenharEnfeite(c: Canvas, q: String, tg: Double) {
        when (q) {
            "coracoes" -> particulas(c, tg, 14, 0.075) { x, y, tam, k -> pintaCor.color = if (k % 3 == 0) 0xFFFF4F8B.toInt() else 0xFFFF8FB3.toInt(); pintaCor.alpha = 220; desenharCoracao(c, x, y, tam, pintaCor) }
            "brilhos" -> particulas(c, tg, 22, 0.05) { x, y, tam, k -> desenharBrilho(c, x, y, tam * (0.6f + 0.4f * abs(sin((tg * 3 + k).toFloat()))), Color.WHITE) }
            "confete" -> particulas(c, tg, 36, 0.07, cair = true) { x, y, tam, k ->
                val cores = intArrayOf(0xFFFFD400.toInt(), 0xFFFF4F8B.toInt(), 0xFF2EE86B.toInt(), 0xFF4FC3FF.toInt(), 0xFFFFFFFF.toInt())
                pintaCor.color = cores[k % cores.size]
                c.save(); c.rotate(((tg * 200 + k * 40) % 360).toFloat(), x, y)
                c.drawRect(x - tam * 0.5f, y - tam * 0.25f, x + tam * 0.5f, y + tam * 0.25f, pintaCor); c.restore()
            }
            "neve" -> particulas(c, tg, 55, 0.045, cair = true) { x, y, tam, _ -> pintaCor.color = 0xDDFFFFFF.toInt(); c.drawCircle(x, y, tam * 0.35f, pintaCor) }
            "granulado" -> {
                val rnd = java.util.Random((tg * 30).toLong())
                pintaCor.color = 0x18FFFFFF
                repeat(900) { c.drawPoint(rnd.nextFloat() * w, rnd.nextFloat() * h, pintaCor.apply { strokeWidth = u * 0.004f }) }
                pintaCor.color = 0x18000000
                repeat(900) { c.drawPoint(rnd.nextFloat() * w, rnd.nextFloat() * h, pintaCor) }
                desenharVinheta(c, 0.45f)
            }
            "vinheta_suave" -> desenharVinheta(c, 0.45f)
        }
    }

    private inline fun particulas(c: Canvas, tg: Double, n: Int, tamanho: Double, cair: Boolean = false, desenho: (Float, Float, Float, Int) -> Unit) {
        for (k in 0 until n) {
            val sx = ((sin(k * 78.233) * 43758.5453) % 1.0 + 1.0) % 1.0
            val sv = ((sin(k * 12.9898) * 23421.631) % 1.0 + 1.0) % 1.0
            val vel = 0.08 + 0.12 * sv
            val prog = ((tg * vel + sv) % 1.0)
            val y = if (cair) prog * (h + u * 0.2) - u * 0.1 else h + u * 0.1 - prog * (h + u * 0.2)
            val x = sx * w + sin(tg * (0.8 + sv) + k) * u * 0.04
            val tam = (u * tamanho * (0.35 + 0.65 * sv)).toFloat()
            desenho(x.toFloat(), y.toFloat(), tam, k)
        }
    }

    private fun desenharCoracao(c: Canvas, x: Float, y: Float, tam: Float, p: Paint) {
        val path = Path().apply {
            moveTo(x, y + tam * 0.35f)
            cubicTo(x - tam * 1.0f, y - tam * 0.3f, x - tam * 0.45f, y - tam * 0.9f, x, y - tam * 0.35f)
            cubicTo(x + tam * 0.45f, y - tam * 0.9f, x + tam * 1.0f, y - tam * 0.3f, x, y + tam * 0.35f)
            close()
        }
        c.drawPath(path, p)
    }

    private fun desenharBrilho(c: Canvas, x: Float, y: Float, tam: Float, cor: Int) {
        val p = Path().apply {
            moveTo(x, y - tam); quadTo(x, y, x + tam, y); quadTo(x, y, x, y + tam); quadTo(x, y, x - tam, y); quadTo(x, y, x, y - tam); close()
        }
        pintaCor.color = cor
        c.drawPath(p, pintaCor)
    }

    // ------------------------------------------------------------------ textos

    fun resolver(t: Txt): String {
        var s = t.em(idioma)
        val cal = Calendar.getInstance()
        val ano = cal.get(Calendar.YEAR)
        s = s.replace("{ano}", ano.toString())
            .replace("{ano_que_vem}", (ano + 1).toString())
            .replace("{data}", "%02d/%02d/%d".format(cal.get(Calendar.DAY_OF_MONTH), cal.get(Calendar.MONTH) + 1, ano))
        val re = Regex("\\{([a-z0-9_]+)\\}")
        s = re.replace(s) { m -> valores[m.groupValues[1]] ?: modelo.campos.firstOrNull { it.id == m.groupValues[1] }?.padrao?.em(idioma) ?: "" }
        return s
    }

    private class Chave(val texto: String, val estilo: String, val larg: Int, val tam: Float, val fonte: String?, val cor: Int?)
    private val cacheLayout = object : LinkedHashMap<String, StaticLayout>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, StaticLayout>?) = size > 120
    }

    private fun fonteDoEstilo(estilo: String, pedida: String?): Typeface {
        val id = pedida ?: when (estilo) {
            "tiktok", "caixa", "caixa_cor", "legenda", "contorno" -> "montserrat"
            "impacto", "meme" -> "anton"
            "serif", "elegante" -> "playfair"
            "manuscrito" -> "caveat"
            "maquina", "carimbo" -> "courier"
            "espacado" -> "inter"
            "titulo3d", "neon" -> "bricolage"
            "frase", "limpo" -> "classica"
            "narrador" -> "poppins"
            "editorial" -> "instrument"
            "cartaz" -> "bebas"
            "fino" -> "instrument"
            else -> "montserrat"
        }
        return fonte(id)
    }

    private fun pintaTexto(tx: TextoModelo): TextPaint {
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG)
        tp.typeface = fonteDoEstilo(tx.estilo, tx.fonte)
        val base = when (tx.estilo) {
            "legenda" -> 0.052f
            "impacto", "titulo3d", "cartaz" -> 0.095f
            "espacado" -> 0.055f
            "carimbo" -> 0.05f
            "bolha" -> 0.045f
            "fino", "serif", "elegante" -> 0.085f
            "manuscrito" -> 0.09f
            "frase" -> 0.073f
            "limpo" -> 0.058f
            "narrador" -> 0.056f
            "editorial" -> 0.085f
            else -> 0.068f
        }
        tp.textSize = u * base * tx.tam
        tp.color = tx.cor ?: when (tx.estilo) {
            "caixa" -> 0xFF111111.toInt()
            "carimbo" -> 0xFFFF9A3C.toInt()
            "bolha" -> 0xFF111111.toInt()
            else -> Color.WHITE
        }
        if (tx.estilo == "espacado") tp.letterSpacing = 0.55f
        if (tx.estilo == "cartaz") tp.letterSpacing = 0.04f
        return tp
    }

    private fun layout(texto: String, tp: TextPaint, larg: Int, centro: Boolean = true, folga: Float = 0.95f): StaticLayout {
        val k = texto + "|" + tp.textSize + "|" + tp.typeface.hashCode() + "|" + larg + "|" + tp.letterSpacing + "|" + centro + "|" + folga
        cacheLayout[k]?.let { return it }
        val l = StaticLayout.Builder.obtain(texto, 0, texto.length, tp, larg)
            .setAlignment(if (centro) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, folga)
            .setIncludePad(false)
            .build()
        cacheLayout[k] = l
        return l
    }

    fun posicao(pos: String): Pair<Float, Float> = when (pos) {
        "topo" -> 0.5f to 0.15f
        "topo_meio" -> 0.5f to 0.28f
        "centro" -> 0.5f to 0.5f
        "meio_baixo" -> 0.5f to 0.68f
        "baixo" -> 0.5f to 0.82f
        "canto_baixo" -> 0.78f to 0.9f
        else -> pos.split(",").let { p -> (p.getOrNull(0)?.toFloatOrNull() ?: 0.5f) to (p.getOrNull(1)?.toFloatOrNull() ?: 0.5f) }
    }

    /** tl: tempo desde que o texto apareceu; d: quanto tempo ele fica; tg: tempo do vídeo. */
    private fun desenharTexto(c: Canvas, chave: String, original: TextoModelo, tl0: Double, d: Double, tg: Double) {
        val ed = edicoes[chave]
        if (ed?.apagado == true) return
        val parado = chave == selecionado
        // o que a pessoa mudou: letra, cor, tamanho
        val tx0 = if (ed == null) original else original.copy(cor = ed.cor ?: original.cor, fonte = ed.fonte ?: original.fonte, tam = original.tam * ed.escala)
        val tx = if (parado) tx0.copy(anim = "nenhuma") else tx0
        val tl = if (parado) max(tl0, min(d - 0.2, 1.5)) else tl0
        var texto = textoAtual(chave, tx)
        if (texto.isBlank()) return
        if (tx.estilo in Elementos.NOMES) { desenharElemento(c, chave, tx, ed, texto, tl, if (parado) d + 1 else d, tg); return }
        if (tx.estilo in setOf("espacado", "cartaz", "impacto")) texto = texto.uppercase()
        val tp0 = pintaTexto(tx)
        val larg = (w * if (tx.larg > 0) tx.larg else if (tx.estilo == "bolha") 0.70f else 0.84f).toInt()
        val centro = tx.estilo != "bolha" && tx.alin != "esq"
        val folga = if (tx.estilo == "frase" || tx.estilo == "limpo") 1.02f else 0.95f
        // palavra comprida não pode quebrar no meio: diminui a letra até a maior palavra caber
        val maior = texto.split(' ', '\n').maxOfOrNull { tp0.measureText(it) } ?: 0f
        if (maior > larg * 0.98f) tp0.textSize *= larg * 0.98f / maior
        // quanto do texto aparece (máquina de escrever / palavra por palavra)
        val visivel: String = when (tx.anim) {
            "maquina" -> {
                val n = (tl / min(1.4, d * 0.6) * texto.length).toInt().coerceIn(0, texto.length)
                texto.substring(0, n)
            }
            "palavra" -> {
                val palavras = texto.split(" ")
                val porPalavra = min(batida / 2, d * 0.7 / palavras.size.coerceAtLeast(1))
                val n = (tl / porPalavra).toInt() + 1
                palavras.take(n.coerceIn(1, palavras.size)).joinToString(" ")
            }
            else -> texto
        }
        if (visivel.isEmpty() && tx.anim != "maquina") return
        val lay = layout(visivel.ifEmpty { " " }, tp0, larg, centro, folga)
        // o tamanho final (para o texto não "pular" enquanto digita)
        val layFinal = if (visivel.length != texto.length) layout(texto, tp0, larg, centro, folga) else lay
        // o texto guardado desenha com a tinta dele: é nela que cor, contorno e sombra têm de ser trocados
        val tp = lay.paint
        tp.color = tp0.color
        tp.style = Paint.Style.FILL
        val (px0, py0) = posicao(tx.pos)
        val px = ed?.x ?: px0
        val py = ed?.y ?: py0
        val cx = px * w
        val cy = py * h
        // animação de entrada / saída
        val e = (tl / 0.30).coerceIn(0.0, 1.0)
        // texto que entra seco também sai seco, junto com o corte
        val sai = if (tx.anim == "nenhuma" || tx.anim == "zoom" || tx.anim == "pop") 0.0 else ((tl - (d - 0.18)) / 0.18).coerceIn(0.0, 1.0)
        var esc = 1.0; var alfa = 1.0; var dx = 0.0; var dy = 0.0; var gir = 0.0
        when (tx.anim) {
            "pop" -> esc = if (tl < 0.3) 0.55 + 0.45 * easeOutBack(e) else 1.0
            "zoom" -> { esc = 1.0 + 1.2 * (1 - easeOut(e)); alfa = e }
            "fade" -> alfa = e
            "subir" -> { dy = (1 - easeOut(e)) * u * 0.12; alfa = e }
            "deslizar" -> { dx = -(1 - easeOut(e)) * w * 0.7 }
            "piscar" -> alfa = if (((tl * 6).toInt() % 2) == 0) 1.0 else 0.25
            "batida" -> esc = 1.0 + 0.12 * exp(-faseBatida(tg) * 6)
            "tremer" -> { dx = ruido(3, tg * 2) * u * 0.01; dy = ruido(9, tg * 2) * u * 0.01; gir = ruido(5, tg) * 2 }
            "balancar" -> gir = sin(tg * 4) * 4
            "nenhuma" -> {}
        }
        alfa *= (1 - sai)
        if (alfa <= 0.01) return
        val wl = layFinal.width.toFloat()
        val hl = layFinal.height.toFloat()
        run {
            // área tocável: do tamanho das letras, com uma folga para o dedo
            var esq = Float.MAX_VALUE; var dir = 0f
            for (ln in 0 until layFinal.lineCount) { esq = min(esq, layFinal.getLineLeft(ln)); dir = max(dir, layFinal.getLineRight(ln)) }
            val g = u * 0.018f
            caixas[chave] = RectF(cx - wl / 2 + esq - g, cy - hl / 2 - g, cx - wl / 2 + dir + g, cy + hl / 2 + g)
        }
        c.save()
        c.translate((cx + dx).toFloat(), (cy + dy).toFloat())
        c.rotate(gir.toFloat())
        c.scale(esc.toFloat(), esc.toFloat())
        c.translate(-wl / 2, -hl / 2)
        val a255 = (alfa * 255).toInt()
        when (tx.estilo) {
            "caixa", "caixa_cor", "bolha" -> {
                // caixa arredondada atrás de cada linha (como o texto com fundo do TikTok)
                val fundo = tx.fundo ?: when (tx.estilo) { "caixa" -> Color.WHITE; "bolha" -> Color.WHITE; else -> corAcento }
                pintaCor.color = fundo; pintaCor.alpha = (a255 * Color.alpha(fundo) / 255)
                val pad = tp.textSize * 0.28f
                if (tx.estilo == "bolha") {
                    // balão do tamanho do texto (não da largura toda), alinhado à esquerda como uma mensagem
                    var dir = 0f
                    for (ln in 0 until layFinal.lineCount) dir = max(dir, layFinal.getLineRight(ln))
                    c.drawRoundRect(RectF(-pad * 1.6f, -pad * 1.3f, dir + pad * 1.6f, hl + pad * 1.3f), tp.textSize * 0.9f, tp.textSize * 0.9f, pintaCor)
                } else {
                    for (ln in 0 until lay.lineCount) {
                        val l = lay.getLineLeft(ln); val r = lay.getLineRight(ln)
                        c.drawRoundRect(RectF(l - pad, lay.getLineTop(ln) - pad * 0.5f, r + pad, lay.getLineBottom(ln) + pad * 0.5f), pad, pad, pintaCor)
                    }
                }
                tp.alpha = a255
                lay.draw(c)
            }
            "neon" -> {
                val cor = tx.cor ?: corAcento
                tp.color = cor; tp.alpha = a255
                tp.setShadowLayer(tp.textSize * 0.35f, 0f, 0f, cor)
                lay.draw(c); lay.draw(c)
                tp.setShadowLayer(0f, 0f, 0f, 0)
                tp.color = Color.WHITE; tp.alpha = (a255 * 0.9).toInt()
                lay.draw(c)
            }
            "titulo3d" -> {
                val cor = tx.fundo ?: corAcento
                val cBase = tp.color
                tp.color = cor; tp.alpha = a255
                c.save(); c.translate(tp.textSize * 0.06f, tp.textSize * 0.07f); lay.draw(c); c.restore()
                tp.color = cBase; tp.alpha = a255
                lay.draw(c)
            }
            "contorno" -> {
                tp.style = Paint.Style.STROKE; tp.strokeWidth = tp.textSize * 0.06f; tp.alpha = a255
                lay.draw(c)
                tp.style = Paint.Style.FILL
            }
            "limpo", "editorial" -> {   // sem contorno: sombra macia, para ler em cima de foto clara
                val cBase = tp.color
                tp.setShadowLayer(tp.textSize * 0.32f, 0f, tp.textSize * 0.03f, 0xCC000000.toInt())
                tp.alpha = a255; lay.draw(c)
                tp.setShadowLayer(tp.textSize * 0.10f, 0f, tp.textSize * 0.02f, 0x99000000.toInt())
                tp.color = cBase; tp.alpha = a255; lay.draw(c)
                tp.setShadowLayer(0f, 0f, 0f, 0)
            }
            "chapado" -> { tp.alpha = a255; lay.draw(c) }   // letra simples, sem sombra (para fundo claro)
            "legenda", "fino", "serif", "elegante", "espacado", "manuscrito", "carimbo" -> {
                val cBase = tp.color
                tp.setShadowLayer(tp.textSize * 0.18f, 0f, tp.textSize * 0.05f, 0xAA000000.toInt())
                tp.color = cBase; tp.alpha = a255
                lay.draw(c)
                tp.setShadowLayer(0f, 0f, 0f, 0)
            }
            else -> { // tiktok, impacto, meme, cartaz: texto branco com contorno preto grosso
                val cBase = tp.color
                tp.style = Paint.Style.STROKE
                tp.strokeJoin = Paint.Join.ROUND
                tp.strokeWidth = tp.textSize * when (tx.estilo) { "tiktok" -> 0.16f; "frase" -> 0.15f; "narrador" -> 0.18f; else -> 0.12f }
                tp.color = tx.fundo ?: Color.BLACK; tp.alpha = a255
                lay.draw(c)
                tp.style = Paint.Style.FILL
                tp.color = cBase; tp.alpha = a255
                lay.draw(c)
            }
        }
        c.restore()
    }

    private fun desenharElemento(c: Canvas, chave: String, tx: TextoModelo, ed: EdicaoTexto?, texto: String, tl: Double, d: Double, tg: Double) {
        val (px0, py0) = posicao(tx.pos)
        val cx = (ed?.x ?: px0) * w
        val cy = (ed?.y ?: py0) * h
        val e = (tl / 0.32).coerceIn(0.0, 1.0)
        val sai = ((tl - (d - 0.18)) / 0.18).coerceIn(0.0, 1.0)
        var esc = 1.0; var alfa = 1.0; var dy = 0.0
        when (tx.anim) {
            "pop" -> { esc = 0.7 + 0.3 * easeOutBack(e); alfa = (tl / 0.12).coerceIn(0.0, 1.0) }
            "fade" -> alfa = e
            "subir" -> { dy = (1 - easeOut(e)) * u * 0.15; alfa = e }
            "descer" -> { dy = -(1 - easeOut(e)) * u * 0.35; alfa = e }
            "batida" -> esc = 1.0 + 0.05 * exp(-faseBatida(tg) * 6)
        }
        alfa *= (1 - sai)
        if (alfa <= 0.01) return
        val larg = w * (if (tx.larg > 0) tx.larg else 0.84f) * tx.tam
        val alt = elementos.altura(tx.estilo, texto, larg)
        val area = RectF(-larg / 2, -alt / 2, larg / 2, alt / 2)
        c.save()
        c.translate(cx, (cy + dy).toFloat())
        c.scale(esc.toFloat(), esc.toFloat())
        val folga = larg * 0.06f
        val camada = if (alfa < 0.999) c.saveLayerAlpha(RectF(area.left - folga, area.top - folga, area.right + folga, area.bottom + folga), (alfa * 255).toInt()) else -1
        elementos.desenhar(c, tx.estilo, texto, larg, alt, tl, d, tx)
        if (camada >= 0) c.restoreToCount(camada)
        c.restore()
        caixas[chave] = RectF(cx - larg / 2, cy - alt / 2, cx + larg / 2, cy + alt / 2)
    }

    private fun misturar(a: Int, b: Int, f: Float): Int {
        val r = (Color.red(a) * (1 - f) + Color.red(b) * f).toInt()
        val g = (Color.green(a) * (1 - f) + Color.green(b) * f).toInt()
        val bl = (Color.blue(a) * (1 - f) + Color.blue(b) * f).toInt()
        return Color.rgb(r, g, bl)
    }
}

/** Filtros de cor dos modelos (matriz 4x5 do Android, valores de deslocamento em 0..255). */
object Filtros {
    val NOMES = listOf("nenhum", "vibrante", "pb", "noir", "cinema", "quente", "frio", "vintage", "desbotado", "rosado", "dourado", "neon", "verao", "sonho", "retro", "contraste")

    private fun sat(s: Float): FloatArray {
        val r = 0.2126f * (1 - s); val g = 0.7152f * (1 - s); val b = 0.0722f * (1 - s)
        return floatArrayOf(
            r + s, g, b, 0f, 0f,
            r, g + s, b, 0f, 0f,
            r, g, b + s, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )
    }

    private fun mult(a: FloatArray, b: FloatArray): FloatArray {
        // a ∘ b (aplica b, depois a) em matrizes 4x5
        val o = FloatArray(20)
        for (i in 0..3) {
            for (j in 0..3) { var s = 0f; for (k in 0..3) s += a[i * 5 + k] * b[k * 5 + j]; o[i * 5 + j] = s }
            var off = a[i * 5 + 4]; for (k in 0..3) off += a[i * 5 + k] * b[k * 5 + 4]; o[i * 5 + 4] = off
        }
        return o
    }

    private fun ganho(r: Float, g: Float, b: Float, or: Float = 0f, og: Float = 0f, ob: Float = 0f) = floatArrayOf(
        r, 0f, 0f, 0f, or,
        0f, g, 0f, 0f, og,
        0f, 0f, b, 0f, ob,
        0f, 0f, 0f, 1f, 0f,
    )

    private fun contraste(c: Float): FloatArray { val o = 128f * (1 - c); return ganho(c, c, c, o, o, o) }

    fun matriz(id: String): FloatArray? = when (id) {
        "vibrante" -> mult(contraste(1.06f), sat(1.35f))
        "pb" -> sat(0f)
        "noir" -> mult(contraste(1.35f), sat(0f))
        "cinema" -> mult(ganho(1.04f, 1.0f, 0.95f, 4f, 2f, 10f), mult(contraste(1.12f), sat(0.82f)))
        "quente" -> mult(ganho(1.08f, 1.02f, 0.90f), sat(1.08f))
        "frio" -> mult(ganho(0.93f, 1.0f, 1.09f), sat(0.95f))
        "vintage" -> mult(ganho(1.05f, 0.98f, 0.85f, 18f, 14f, 10f), mult(contraste(0.88f), sat(0.70f)))
        "desbotado" -> mult(ganho(1f, 1f, 1f, 24f, 24f, 28f), mult(contraste(0.82f), sat(0.75f)))
        "rosado" -> mult(ganho(1.06f, 0.96f, 1.02f, 10f, 0f, 8f), sat(1.05f))
        "dourado" -> mult(ganho(1.10f, 1.02f, 0.82f, 8f, 4f, 0f), mult(contraste(1.05f), sat(1.12f)))
        "neon" -> mult(ganho(1.05f, 0.92f, 1.12f), mult(contraste(1.18f), sat(1.45f)))
        "verao" -> mult(ganho(1.08f, 1.04f, 0.94f, 6f, 4f, 0f), sat(1.25f))
        "sonho" -> mult(ganho(1.02f, 0.97f, 1.04f, 26f, 18f, 30f), mult(contraste(0.85f), sat(0.9f)))
        "retro" -> mult(ganho(1.0f, 0.92f, 0.78f, 20f, 12f, 0f), mult(contraste(0.92f), sat(0.55f)))
        "contraste" -> mult(contraste(1.25f), sat(1.1f))
        else -> null
    }
}
