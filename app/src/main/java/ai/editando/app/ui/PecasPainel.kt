package ai.editando.app.ui

import ai.editando.app.Preferencias
import ai.editando.app.tr
import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.MutableState
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.Icons
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun RotuloPainel(texto: String) {
    Text(
        texto,
        color = LocalPaleta.current.texto,
        fontSize = 15.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(top = 8.dp),
    )
}

/**
 * Uma gaveta: mostra só o nome e o que está escolhido agora; as opções aparecem quando a pessoa toca.
 * [aberta] guarda qual está aberta no painel, então abrir uma fecha a outra.
 */
@Composable
fun Gaveta(aberta: MutableState<String>, titulo: String, agora: String = "", conteudo: @Composable () -> Unit) {
    val p = LocalPaleta.current
    val abriu = aberta.value == titulo
    androidx.activity.compose.BackHandler(enabled = abriu) { aberta.value = "" }
    val giro by animateFloatAsState(if (abriu) 180f else 0f, label = "gaveta")
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { aberta.value = if (abriu) "" else titulo }.padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(titulo, color = p.texto, fontSize = 15.sp, fontWeight = if (abriu) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
            Text(
                if (abriu) "" else agora, color = p.textoSuave, fontSize = 14.sp, lineHeight = 18.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End,
                modifier = Modifier.weight(1f).padding(start = 14.dp, end = 6.dp),
            )
            Icon(Icons.Outlined.ExpandMore, contentDescription = if (abriu) tr("Fechar") else tr("Abrir"), tint = p.textoSuave, modifier = Modifier.size(22.dp).graphicsLayer { rotationZ = giro })
        }
        AnimatedVisibility(visible = abriu) { Column(Modifier.fillMaxWidth().padding(bottom = 14.dp)) { conteudo() } }
        HorizontalDivider(color = p.borda)
    }
}

/** Qual gaveta do painel está aberta (nenhuma, no começo). */
@Composable
fun lembrarGavetas(): MutableState<String> = remember { mutableStateOf("") }

internal fun simNao(v: Boolean) = if (v) tr("Ligado") else tr("Desligado")
internal fun porcento(v: Float) = "${v.roundToInt()}%"
internal fun nomeDe(l: List<Escolha>, id: String) = l.firstOrNull { it.id == id }?.nome ?: ""

/** Pílulas de uma lista de opções, com a explicação da escolhida embaixo. */
@Composable
fun PilulasDe(opcoes: List<Escolha>, selecionada: String, aoEscolher: (String) -> Unit) =
    Pilulas(opcoes.map { it.id to it.nome }, selecionada, explicacoes = opcoes.associate { it.id to it.explicacao }, aoEscolher = aoEscolher)

/** Cartões que mostram como cada opção fica de verdade, em vez de só o nome. */
@Composable
fun CartoesDe(opcoes: List<Escolha>, selecionada: String, largura: Dp, altura: Dp, aoEscolher: (String) -> Unit, desenho: @Composable (Escolha) -> Unit) {
    val p = LocalPaleta.current
    val toque = androidx.compose.ui.platform.LocalHapticFeedback.current
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        for (o in opcoes) {
            val sel = o.id == selecionada
            Column(
                Modifier.width(largura).escolhido(sel).clip(RoundedCornerShape(12.dp)).clickable { toque.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove); aoEscolher(o.id) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(altura)
                        .clip(RoundedCornerShape(12.dp))
                        .background(FundoExemplo)
                        .border(if (sel) 2.5.dp else 1.dp, if (sel) p.roxo else p.borda, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) { desenho(o) }
                Text(
                    o.nome, color = if (sel) p.roxoTexto else p.textoSuave, fontSize = 12.sp, lineHeight = 15.sp, maxLines = 2, minLines = 2,
                    overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.padding(top = 5.dp, start = 2.dp, end = 2.dp),
                )
            }
        }
    }
    Explicacao(opcoes.firstOrNull { it.id == selecionada }?.explicacao)
}

/** Desenha um exemplo fora da tela principal e guarda, para não refazer a cada toque. */
@Composable
fun Amostra(chave: String, desenhar: () -> Bitmap) {
    val b by produceState(guardadas.get(chave), chave) {
        if (value == null || guardadas.get(chave) == null) value = withContext(Dispatchers.Default) {
            try { desenhar().also { guardadas.put(chave, it) } } catch (_: Throwable) { null }
        } else value = guardadas.get(chave)
    }
    b?.let { Image(it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
}

private val guardadas = object : LruCache<String, Bitmap>(12 * 1024 * 1024) {
    override fun sizeOf(key: String, value: Bitmap) = value.byteCount
}

/** Exemplos desenhados com o mesmo código do vídeo final. */
object Amostras {
    private const val W = 300
    private const val H = 484

    /** "ISSO VAI MUDAR" no visual pedido, com a palavra do fim sendo falada. */
    fun legenda(prefs: Preferencias, id: String, estilo: String, de: AjusteLegenda): Bitmap {
        val pr = Projeto(prefs, estilo)
        pr.visualLegenda = id
        pr.animacaoLegenda = "nenhuma"
        pr.corDestaque = de.corDestaque
        pr.corTextoLegenda = de.corTextoLegenda
        pr.fonteLegenda = de.fonteLegenda
        pr.caixaAlta = if (id == de.visualLegenda) de.caixaAlta else VisuaisLegenda.caixaNatural(id) ?: de.caixaAlta
        pr.posicaoLegenda = "meio"
        pr.tamanhoLegenda = if (id == "empilhada") "p" else "m"
        pr.marca = false
        pr.formato = "9:16"
        val ps = listOf(tr("Isso"), tr("vai"), tr("mudar")).mapIndexed { i, s -> PalavraSaida(s, i * 0.5, i * 0.5 + 0.5, i == 2) }
        val d = Desenhista(pr, W, H, 60.0, listOf(Frase(ps)), emptyList(), "")
        return recortar(d.quadro(1_380_000), 0.36f)
    }

    /** Um estilo inteiro em cima de um quadro do vídeo: cor, enquadramento, efeito e legenda. */
    fun estilo(prefs: Preferencias, c: Combinacao, foto: Bitmap?): Bitmap {
        val w = 276
        val h = 444
        val pr = Projeto(prefs, c.base)
        pr.posicaoLegenda = "meio_baixo"; pr.visualLegenda = "padrao"; pr.fonteLegenda = "padrao"; pr.tamanhoLegenda = "m"; pr.marca = false
        if (c.id.isNotEmpty()) Combinacoes.usar(pr, c)
        pr.titulo = false; pr.chamadaFinal = false; pr.animacaoLegenda = "nenhuma"; pr.formato = "9:16"
        // na miniatura a letra fica um pouco maior, para dar para ver
        if (pr.tamanhoLegenda == "m") pr.tamanhoLegenda = "g"
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val cv = android.graphics.Canvas(b)
        val cor = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG).apply { colorFilter = android.graphics.ColorMatrixColorFilter(android.graphics.ColorMatrix(Filtros.conta(pr).android())) }
        if (foto != null) {
            val z = maxOf(w / foto.width.toFloat(), h / foto.height.toFloat()) * (if (pr.intensidadeZoom == "maximo") 1.28f else if (pr.intensidadeZoom == "forte") 1.12f else 1f)
            val lw = foto.width * z; val lh = foto.height * z
            cv.drawBitmap(foto, null, android.graphics.RectF((w - lw) / 2, (h - lh) * 0.4f, (w + lw) / 2, (h - lh) * 0.4f + lh), cor)
            if (pr.fundoFormato == "janela") {
                // a tela do jogo no meio, com ela mesma borrada em volta
                val f = Bitmap.createScaledBitmap(Bitmap.createScaledBitmap(foto, 40, 40, true), 12, 12, true)
                cv.drawBitmap(f, null, android.graphics.RectF(0f, 0f, w.toFloat(), h.toFloat()), cor)
                val r = areaDe(1.25f, w, h)
                val a = foto.width / foto.height.toFloat()
                val pw = if (a > 1.25f) (foto.height * 1.25f).toInt() else foto.width
                val ph = if (a > 1.25f) foto.height else (foto.width / 1.25f).toInt()
                cv.drawBitmap(foto, android.graphics.Rect((foto.width - pw) / 2, ((foto.height - ph) * 0.35f).toInt(), (foto.width + pw) / 2, ((foto.height - ph) * 0.35f).toInt() + ph), r, cor)
            }
        } else {
            val g = android.graphics.Paint().apply { shader = android.graphics.LinearGradient(0f, 0f, w * 0.4f, h.toFloat(), intArrayOf(0xFF6E8FB0.toInt(), 0xFFB98C70.toInt(), 0xFF3B2F33.toInt()), null, android.graphics.Shader.TileMode.CLAMP) }
            val q = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            android.graphics.Canvas(q).drawRect(0f, 0f, w.toFloat(), h.toFloat(), g)
            cv.drawBitmap(q, 0f, 0f, cor)
        }
        val t = c.exemplo.split(" ")
        val ps = t.mapIndexed { i, s -> PalavraSaida(s, i * 0.4, i * 0.4 + 0.4, i == t.lastIndex && c.base != "cinematografico") }
        val agora = maxOf((t.size - 1) * 0.4 + 0.38, if (c.id == "luxo") 1.75 else 0.0)
        cv.drawBitmap(Desenhista(pr, w, h, 6.0, listOf(Frase(ps)), emptyList(), "", aOrigem = if (pr.fundoFormato == "janela") 16f / 9f else 0f, plano = Plano(listOf(Trecho(0.0, 6.0)), 1f)).quadro((agora * 1_000_000).toLong()), 0f, 0f, null)
        return b
    }

    /** Uma chamada de final no instante que melhor mostra o que ela faz. */
    fun final(pr: Projeto, id: String): Bitmap {
        val w = 270
        val h = 390
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(b)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), android.graphics.Paint().apply { shader = android.graphics.LinearGradient(0f, 0f, w * 0.5f, h.toFloat(), intArrayOf(0xFF7C95A8.toInt(), 0xFFA98A73.toInt(), 0xFF41383A.toInt()), null, android.graphics.Shader.TileMode.CLAMP) })
        val m = if (id == "auto") Finais.modelo(pr).let { if (pr.modeloFinal == "auto") it else "perfil" } else id
        val dt = when (m) { "perfil" -> 1.20; "comentario" -> 1.40; "bilhete" -> 3.0; else -> 2.2 }
        Finais.desenhar(c, w, h, w * 0.94f, 0f, pr, dt, 9.0, false, m)
        return b
    }

    /** A transição parada no meio do caminho, entre duas cenas da pessoa. */
    fun transicao(id: String, sai: Bitmap?, entra: Bitmap?): Bitmap {
        val w = 200
        val h = 294
        fun cheia(b: Bitmap?, cores: IntArray): Bitmap {
            val s = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val c = android.graphics.Canvas(s)
            if (b == null) {
                c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), android.graphics.Paint().apply { shader = android.graphics.LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), cores, null, android.graphics.Shader.TileMode.CLAMP) })
            } else {
                val z = maxOf(w / b.width.toFloat(), h / b.height.toFloat())
                c.drawBitmap(b, null, android.graphics.RectF((w - b.width * z) / 2, (h - b.height * z) / 2, (w + b.width * z) / 2, (h + b.height * z) / 2), android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
            }
            return s
        }
        val a = cheia(sai, intArrayOf(0xFFE8A15C.toInt(), 0xFF9C4A3C.toInt()))
        val b = cheia(entra, intArrayOf(0xFF4E7FA8.toInt(), 0xFF1D2F4A.toInt()))
        val s = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(s)
        if (id == "nenhuma") {
            c.drawBitmap(b, 0f, 0f, null)
            c.save(); c.clipRect(0f, 0f, w / 2f, h.toFloat()); c.drawBitmap(a, 0f, 0f, null); c.restore()
            return s
        }
        // o momento que melhor mostra cada uma
        val e = when (id) {
            "flash" -> 0.22f; "escuro", "claro" -> 0.38f; "mergulho" -> 0.10f; "chicote", "chicote_v" -> 0.16f; "girar" -> 0.12f; "zoom_fora" -> 0.14f; "soco" -> 0.08f; "falha" -> 0.3f; "desfocar" -> 0.30f; "luz" -> 0.42f
            else -> 0.48f
        }
        val m = TransicoesCena.mover(id, 0, e) ?: floatArrayOf(1f, 0f, 0f, 0f)
        c.save()
        c.translate(w / 2f + m[1] * w / 2, h / 2f - m[2] * h / 2)
        c.scale(m[0], m[0])
        c.rotate(-m[3])
        c.translate(-w / 2f, -h / 2f)
        c.drawBitmap(b, 0f, 0f, null)
        c.restore()
        TransicoesCena.desenhar(c, id, a, TransicoesCena.borrar(id, a), w, h, e, 0)
        return s
    }

    fun titulo(id: String, de: ConfigTitulo): Bitmap {
        val cfg = ConfigTitulo("x", 0f, de.corFundo, true)
        cfg.fundo = id
        cfg.corTexto = de.corTexto
        cfg.opacidade = de.opacidade
        cfg.fonte = de.fonte
        cfg.posicao = "meio"
        cfg.duracao = 9f
        cfg.tamanho = 135f
        val b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        desenharTitulo(android.graphics.Canvas(b), W, H, W.toFloat(), 0f, tr("Olha isso"), cfg, 2.0)
        return recortar(b, 0.36f)
    }

    /** O efeito em cima de um quadro do vídeo da pessoa. */
    fun efeito(id: String, foto: Bitmap?, forca: Float): Bitmap {
        val w = 180
        val h = 240
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(b)
        c.drawColor(0xFF2A2633.toInt())
        if (foto != null) {
            val z = maxOf(w / foto.width.toFloat(), h / foto.height.toFloat())
            val lw = foto.width * z
            val lh = foto.height * z
            c.drawBitmap(foto, null, android.graphics.RectF((w - lw) / 2, (h - lh) / 2, (w + lw) / 2, (h + lh) / 2), android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
        }
        EfeitosVisuais.desenhar(c, id, w, h, w * 1.25f, 0f, 2.3, forca / 100f)
        return b
    }

    /** O efeito do final no instante que melhor mostra o que ele faz, em cima de um quadro do vídeo da pessoa. */
    fun fechamento(id: String, foto: Bitmap?, cor: Int): Bitmap {
        val w = 180
        val h = 240
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(b)
        if (foto != null) {
            val z = maxOf(w / foto.width.toFloat(), h / foto.height.toFloat())
            val lw = foto.width * z
            val lh = foto.height * z
            c.drawBitmap(foto, null, android.graphics.RectF((w - lw) / 2, (h - lh) / 2, (w + lw) / 2, (h + lh) / 2), android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
        } else c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), android.graphics.Paint().apply {
            shader = android.graphics.LinearGradient(0f, 0f, w * 0.5f, h.toFloat(), intArrayOf(0xFF7C95A8.toInt(), 0xFFA98A73.toInt(), 0xFF41383A.toInt()), null, android.graphics.Shader.TileMode.CLAMP)
        })
        val k = when (id) { "flash" -> 0.20f; "luz" -> 0.50f; "circulo" -> 0.62f; "olho" -> 0.66f; "tv" -> 0.56f; "lados" -> 0.42f; "faixas" -> 0.52f; else -> 0.50f }
        Fechamentos.desenhar(c, w, h, w * 0.94f, id, k, cor)
        return b
    }

    private fun recortar(b: Bitmap, parte: Float): Bitmap {
        val h = (b.height * parte).toInt()
        return Bitmap.createBitmap(b, 0, (b.height - h) / 2, b.width, h)
    }
}

/** Miniatura do vídeo da pessoa com um filtro (ou um degradê colorido, se ainda não tem vídeo). */
@Composable
fun FotoComFiltro(foto: Bitmap?, matriz: FloatArray) {
    if (foto != null) {
        Image(foto.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, colorFilter = ColorFilter.colorMatrix(ColorMatrix(matriz)), modifier = Modifier.fillMaxSize())
        return
    }
    val b = remember {
        val c = Bitmap.createBitmap(60, 80, Bitmap.Config.ARGB_8888)
        val p = android.graphics.Paint()
        p.shader = android.graphics.LinearGradient(0f, 0f, 20f, 80f, intArrayOf(0xFF7FB6E8.toInt(), 0xFFE7B08A.toInt(), 0xFF6B4A3A.toInt()), null, android.graphics.Shader.TileMode.CLAMP)
        android.graphics.Canvas(c).drawRect(0f, 0f, 60f, 80f, p)
        c
    }
    Image(b.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, colorFilter = ColorFilter.colorMatrix(ColorMatrix(matriz)), modifier = Modifier.fillMaxSize())
}

/** Tela em miniatura com 9 lugares: a pessoa toca onde quer. */
@Composable
fun GradeLugares(lugares: List<Pair<String, String>>, selecionado: String, proporcao: Float, aoEscolher: (String) -> Unit) {
    val p = LocalPaleta.current
    val alt = 176.dp
    val larg = (176 * proporcao.coerceIn(0.56f, 1.5f)).dp
    Column(
        Modifier
            .padding(vertical = 8.dp)
            .size(larg, alt)
            .clip(RoundedCornerShape(14.dp))
            .background(FundoExemplo)
            .border(1.dp, p.borda, RoundedCornerShape(14.dp)),
    ) {
        for (l in 0..2) Row(Modifier.fillMaxWidth().weight(1f)) {
            for (c in 0..2) {
                val (id, _) = lugares[l * 3 + c]
                val sel = id == selecionado
                Box(Modifier.weight(1f).fillMaxHeight().clickable { aoEscolher(id) }, contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .size(if (sel) 34.dp else 26.dp, if (sel) 18.dp else 12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (sel) p.roxo else Color.White.copy(alpha = 0.28f)),
                        contentAlignment = Alignment.Center,
                    ) { if (sel) Text("@", color = p.sobreRoxo, fontSize = 11.sp, lineHeight = 12.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
    Explicacao(lugares.firstOrNull { it.first == selecionado }?.second)
}

/** Fileira de bolinhas de cor. A cor 0 é "automático" (bolinha meio branca, meio preta). */
@Composable
fun BolinhasCor(cores: List<Pair<String, Int>>, escolhida: String, aoEscolher: (String) -> Unit) {
    val p = LocalPaleta.current
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        for ((id, cor) in cores) {
            val sel = id == escolhida
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val base = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .border(if (sel) 3.dp else 1.dp, if (sel) p.roxo else p.borda, CircleShape)
                    .clickable { aoEscolher(id) }
                if (cor == 0) {
                    Row(base) {
                        Box(Modifier.weight(1f).fillMaxHeight().background(Color.White))
                        Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xFF111111)))
                    }
                    Text(tr("Auto"), color = p.textoSuave, fontSize = 11.sp)
                } else {
                    Box(base.background(Color(cor)))
                }
            }
        }
    }
}

/** Ajuste de -100 a 100 com o zero no meio e um jeito fácil de voltar para ele. */
@Composable
fun LinhaAjuste(titulo: String, valor: Float, faixa: ClosedFloatingPointRange<Float> = -100f..100f, aoMudar: (Float) -> Unit) {
    val p = LocalPaleta.current
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(titulo, color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            if (valor.roundToInt() != 0) {
                Text(
                    tr("Zerar"), color = p.roxoTexto, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { aoMudar(0f) }.padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
            Text((if (valor.roundToInt() > 0 && faixa.start < 0) "+" else "") + valor.roundToInt(), color = p.textoSuave, fontSize = 14.sp)
        }
        // perto do zero gruda no zero
        BarraAjuste(valor, { aoMudar(if (faixa.start < 0 && it > -4f && it < 4f) 0f else it) }, faixa)
    }
}

/** Ajuste em minutos e segundos. */
@Composable
fun LinhaTempo(titulo: String, valor: Float, faixa: ClosedFloatingPointRange<Float>, aoMudar: (Float) -> Unit) {
    val p = LocalPaleta.current
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(titulo, color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Text("%d:%02d".format(valor.toInt() / 60, valor.toInt() % 60), color = p.textoSuave, fontSize = 14.sp)
        }
        BarraAjuste(valor.coerceIn(faixa.start, faixa.endInclusive), { aoMudar(it.roundToInt().toFloat().coerceIn(faixa.start, faixa.endInclusive)) }, faixa)
    }
}

/** Frases prontas: tocar põe no campo. */
@Composable
fun FrasesProntas(frases: List<String>, aoEscolher: (String) -> Unit) {
    val p = LocalPaleta.current
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (f in frases) Text(
            f, color = p.texto, fontSize = 13.sp,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(p.superficie2)
                .clickable { aoEscolher(f) }
                .padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

/** Botão de texto usado nos painéis. */
@Composable
fun BotaoPainel(texto: String, aoClicar: () -> Unit) {
    TextButton(onClick = aoClicar) { Text(texto, color = LocalPaleta.current.roxoTexto, fontWeight = FontWeight.SemiBold) }
}

@Composable
internal fun EspacoPainel(alt: Dp = 6.dp) = Spacer(Modifier.height(alt))
