package ai.editando.app.ui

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
class ConfigTitulo(private val prefixo: String, inicioPadrao: Float, corFundoPadrao: String) {
    var inicio by mutableStateOf(inicioPadrao)
    var duracao by mutableStateOf(3f)
    var fonte by mutableStateOf("padrao")
    var posicao by mutableStateOf("topo")
    var fundo by mutableStateOf("caixa")
    var corFundo by mutableStateOf(corFundoPadrao)
    var opacidade by mutableStateOf(70f)
    var corTexto by mutableStateOf("auto")

    /** Tudo junto numa linha: muda quando qualquer ajuste muda (para a prévia redesenhar). */
    fun chave(): String = "$inicio|$duracao|$fonte|$posicao|$fundo|$corFundo|$opacidade|$corTexto"

    fun paraJson(o: JSONObject) {
        o.put("${prefixo}Inicio", inicio.toDouble())
        o.put("${prefixo}Duracao", duracao.toDouble())
        o.put("${prefixo}Fonte", fonte)
        o.put("${prefixo}Posicao", posicao)
        o.put("${prefixo}Fundo", fundo)
        o.put("${prefixo}CorFundo", corFundo)
        o.put("${prefixo}Opacidade", opacidade.toDouble())
        o.put("${prefixo}CorTexto", corTexto)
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
    )
    val TEXTO = listOf(
        "auto" to 0,
        "branco" to 0xFFFFFFFF.toInt(),
        "preto" to 0xFF111111.toInt(),
        "amarelo" to 0xFFFFD60A.toInt(),
        "roxo" to 0xFFB79BFF.toInt(),
    )

    fun fundo(id: String): Int = FUNDO.firstOrNull { it.first == id }?.second ?: Color.BLACK

    private fun clara(cor: Int): Boolean =
        (0.299 * Color.red(cor) + 0.587 * Color.green(cor) + 0.114 * Color.blue(cor)) / 255.0 > 0.6

    /** Cor do texto: a escolhida, ou (automático) a que dá para ler em cima do fundo. */
    fun texto(cfg: ConfigTitulo): Int {
        val escolhida = TEXTO.firstOrNull { it.first == cfg.corTexto }?.second ?: 0
        if (escolhida != 0) return escolhida
        val fundoVisivel = cfg.fundo != "nenhum" && cfg.opacidade >= 45f
        return if (fundoVisivel && clara(fundo(cfg.corFundo))) 0xFF111111.toInt() else Color.WHITE
    }
}

/**
 * Desenha um título no quadro. [passo] 0..3 é a entrada (o título "pula" para dentro).
 * [u] é a medida base dos textos (largura do 9:16), [barra] a faixa do modo cinema.
 */
fun desenharTitulo(c: Canvas, w: Int, h: Int, u: Float, barra: Float, texto: String, cfg: ConfigTitulo, passo: Int) {
    val corTexto = CoresTitulo.texto(cfg)
    val semFundo = cfg.fundo == "nenhum"
    val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = corTexto
        textSize = u * 0.056f
        typeface = FontesLegenda.tipo(cfg.fonte) ?: Typeface.create("sans-serif-black", Typeface.BOLD)
        if (semFundo) setShadowLayer(u * 0.012f, 0f, u * 0.003f, Color.argb(200, 0, 0, 0))
    }
    val faixa = cfg.fundo == "faixa"
    val largura = (w * (if (faixa) 0.86f else 0.80f)).toInt().coerceAtLeast(10)
    fun layout(p: TextPaint) = StaticLayout.Builder.obtain(texto, 0, texto.length, p, largura)
        .setAlignment(Layout.Alignment.ALIGN_CENTER)
        .setMaxLines(3)
        .build()
    val lay = layout(tp)
    val alt = lay.height.toFloat()
    val topo = when (cfg.posicao) {
        "meio" -> h * 0.5f - alt / 2f
        "baixo" -> h * 0.86f - alt - barra
        else -> h * 0.085f + barra
    }
    var maiorLinha = 0f
    for (i in 0 until lay.lineCount) maiorLinha = maxOf(maiorLinha, lay.getLineWidth(i))
    val esq = (w - largura) / 2f
    val pad = u * 0.035f
    val escala = when (passo) { 0 -> 0.82f; 1 -> 0.94f; 2 -> 1.04f; else -> 1f }
    c.save()
    c.scale(escala, escala, w / 2f, topo + alt / 2f)
    if (!semFundo) {
        val fundo = CoresTitulo.fundo(cfg.corFundo)
        val alfa = (cfg.opacidade / 100f * 255).toInt().coerceIn(0, 255)
        val pincel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(alfa, Color.red(fundo), Color.green(fundo), Color.blue(fundo))
        }
        if (faixa) {
            c.drawRect(0f, topo - pad * 1.3f, w.toFloat(), topo + alt + pad * 1.3f, pincel)
        } else {
            val meia = maiorLinha / 2f + pad * 1.4f
            c.drawRoundRect(RectF(w / 2f - meia, topo - pad, w / 2f + meia, topo + alt + pad), u * 0.03f, u * 0.03f, pincel)
        }
    }
    c.translate(esq, topo)
    if (semFundo) {
        // sem fundo: contorno escuro (ou claro, se o texto for escuro) para ler em cima do vídeo
        val contorno = TextPaint(tp).apply {
            style = Paint.Style.STROKE
            strokeWidth = u * 0.009f
            strokeJoin = Paint.Join.ROUND
            color = if (corTexto == 0xFF111111.toInt()) Color.WHITE else Color.BLACK
            clearShadowLayer()
        }
        layout(contorno).draw(c)
    }
    lay.draw(c)
    c.restore()
}
