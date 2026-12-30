package ai.editando.app.ui

import ai.editando.app.modelos.prepararFoto
import ai.editando.app.tr
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.io.File
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Acha onde a imagem cabe sem tapar o rosto de quem está falando. */
object LugarLivre {
    class Lugar(val y: Float, val tamanho: Float)

    /** [cima] e [baixo]: onde começa e onde termina o rosto na tela final, de 0 a 1. [altura]: altura da imagem quando ela ocupa a largura toda. */
    fun escolher(cima: Float, baixo: Float, altura: Float): Lugar {
        // em cima até a testa; embaixo do queixo até onde a legenda costuma ficar
        val topo = 0.045f to (cima - 0.015f)
        val meio = (baixo + 0.02f) to 0.60f
        fun cabe(a: Pair<Float, Float>) = ((a.second - a.first) / altura.coerceAtLeast(0.05f)).coerceIn(0f, 0.78f)
        val t = cabe(topo)
        val m = cabe(meio)
        val (area, tam) = if (t >= m || t >= 0.6f) topo to t else meio to m
        // rosto tomando a tela inteira: não tem jeito, fica pequena no alto
        if (tam < 0.34f) return Lugar(0.045f + 0.38f * altura / 2, 0.38f)
        return Lugar((area.first + area.second) / 2, tam)
    }

    /** Olha o quadro do vídeo no segundo [t] (original). Rodar fora da tela principal. */
    fun achar(ctx: Context, pr: Projeto, video: String, t: Double, proporcao: Float): Lugar {
        val saida = proporcao(pr.formato)
        val altura = saida / proporcao.coerceIn(0.2f, 5f)
        val padrao = Lugar(0.27f, minOf(0.72f, 0.42f / altura))
        val r = MediaMetadataRetriever()
        try {
            r.setDataSource(ctx, Uri.parse(video))
            var q = r.getFrameAtTime((t * 1_000_000).toLong(), MediaMetadataRetriever.OPTION_CLOSEST) ?: return padrao
            val m = pr.midias.firstOrNull { !it.foto && t >= it.offset && t <= it.offset + it.dur }
            if (m != null) {
                val a = areaDe(m.proporcao, q.width, q.height)
                q = Bitmap.createBitmap(q, a.left.toInt(), a.top.toInt(), a.width().toInt().coerceIn(1, q.width - a.left.toInt()), a.height().toInt().coerceIn(1, q.height - a.top.toInt()))
            }
            val esc = 640f / maxOf(q.width, q.height)
            if (esc < 1f) q = Bitmap.createScaledBitmap(q, (q.width * esc).toInt().coerceAtLeast(1), (q.height * esc).toInt().coerceAtLeast(1), true)
            val detector = FaceDetection.getClient(FaceDetectorOptions.Builder().setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST).setMinFaceSize(0.1f).build())
            val rosto = try { Tasks.await(detector.process(InputImage.fromBitmap(q, 0)), 15, TimeUnit.SECONDS).maxByOrNull { it.boundingBox.width() } } finally { detector.close() }
            val caixa = rosto?.boundingBox ?: return padrao
            val origem = q.width.toFloat() / q.height
            val cheia = Encaixe.encher(pr, m, origem, saida)
            fun naTela(y: Float) = if (cheia) (y - 0.5f) / minOf(1f, origem / saida) + 0.5f else 0.5f + (y - 0.5f) * minOf(1f, saida / origem)
            // o detector pega da sobrancelha ao queixo: sobe um pouco para contar o cabelo
            val alto = caixa.height().toFloat() / q.height
            return escolher(naTela(caixa.top.toFloat() / q.height - alto * 0.28f), naTela(caixa.bottom.toFloat() / q.height + alto * 0.05f), altura)
        } catch (_: Throwable) {
            return padrao
        } finally {
            r.release()
        }
    }
}

/** Guarda a imagem escolhida dentro do app. PNG continua PNG: quem escolhe um recorte sem fundo quer ele sem fundo. */
internal fun guardarImagem(ctx: Context, uri: Uri): Pair<File, Float>? = try {
    val pasta = File(ctx.filesDir, "juncoes/fotos").apply { mkdirs() }
    val png = ctx.contentResolver.getType(uri)?.let { it == "image/png" || it == "image/webp" } == true
    val f = File(pasta, "i_${System.currentTimeMillis()}_${(0..999).random()}" + if (png) ".png" else ".jpg")
    if (png) ctx.contentResolver.openInputStream(uri)?.use { e -> f.outputStream().use { e.copyTo(it) } } else prepararFoto(ctx, uri, 1600, f)
    val op = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(f.path, op)
    if (op.outWidth < 2 || op.outHeight < 2) null else f to op.outWidth.toFloat() / op.outHeight
} catch (_: Throwable) {
    null
}

/** Põe imagens em cima do vídeo, começando perto de [agora] (segundos do original). Devolve a primeira. */
internal suspend fun Projeto.porImagens(ctx: Context, uris: List<Uri>, video: String, agora: Double): ImagemPorCima? {
    val ps = palavras ?: emptyList()
    var quando = agora
    var primeira: ImagemPorCima? = null
    for (u in uris) {
        val (f, prop) = withContext(Dispatchers.IO) { guardarImagem(ctx, u) } ?: continue
        val limite = midias.firstOrNull { !it.foto && quando >= it.offset && quando < it.offset + it.dur }?.let { it.offset + it.fim } ?: planoAtual?.trechos?.maxOfOrNull { it.fim } ?: (quando + 4)
        val ocupadas = imagens.map { it.de to it.ate }
        val de = ImagensPorCima.quando(ps, quando, ocupadas).coerceIn(0.0, maxOf(0.0, limite - 1.2))
        val ate = ImagensPorCima.fim(ps, de, limite)
        val lugar = withContext(Dispatchers.IO) { LugarLivre.achar(ctx, this@porImagens, video, de + 0.3, prop) }
        val im = ImagemPorCima((imagens.maxOfOrNull { it.id } ?: 0) + 1, f.path, prop, de, ate, y = lugar.y, tamanho = lugar.tamanho)
        imagens = imagens + im
        if (primeira == null) primeira = im
        quando = ate + 0.4
    }
    return primeira
}

/**
 * As fotos que estavam no meio do vídeo passam para cima dele: quem fala continua aparecendo enquanto mostra a foto.
 * Cada foto vai para o vídeo falado que vem antes dela (ou o primeiro). As que não cabem continuam como cena. Diz quantas mudaram.
 */
internal suspend fun Projeto.fotosPorCima(ctx: Context, video: String, fotos: List<Midia>, ps: List<ai.editando.app.Whisper.Palavra>): Int {
    val falados = midias.filter { !it.foto && Analise.temFala(ps, it) }
    if (falados.isEmpty()) return 0
    val porVideo = fotos.filter { it.foto }.groupBy { f -> val i = midias.indexOfFirst { it.id == f.id }; midias.take(maxOf(0, i)).lastOrNull { v -> falados.any { it.id == v.id } } ?: falados.first() }
    val novas = ArrayList<ImagemPorCima>()
    val usadas = HashSet<Int>()
    var id = (imagens.maxOfOrNull { it.id } ?: 0) + 1
    for ((v, l) in porVideo) {
        // uma a cada 3 segundos, no máximo: mais do que isso ninguém consegue ver
        val cabem = l.take(((v.fim - v.inicio) / 3.0).toInt())
        val horas = ImagensPorCima.distribuir(ps, cabem.size, v.offset + v.inicio, v.offset + v.fim)
        for ((f, h) in cabem.zip(horas)) {
            val (arq, prop) = withContext(Dispatchers.IO) { guardarImagem(ctx, Uri.parse(f.uri)) } ?: continue
            val lugar = withContext(Dispatchers.IO) { LugarLivre.achar(ctx, this@fotosPorCima, video, h.first + 0.3, prop) }
            novas += ImagemPorCima(id++, arq.path, prop, h.first, h.second, y = lugar.y, tamanho = lugar.tamanho)
            usadas += f.id
        }
    }
    if (novas.isEmpty()) return 0
    imagens = imagens + novas
    midias = midias.filter { it.id !in usadas }
    return novas.size
}

private fun Projeto.mudarImagem(id: Int, como: (ImagemPorCima) -> ImagemPorCima) { imagens = imagens.map { if (it.id == id) como(it) else it } }

/** A aba "Imagem": pôr uma foto, um print ou uma notícia em cima do vídeo enquanto a pessoa continua falando. */
@Composable
fun PainelImagem(pr: Projeto, video: String?) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    val escopo = rememberCoroutineScope()
    var pondo by remember { mutableStateOf(false) }
    val plano = pr.planoAtual
    val escolher = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(12)) { uris ->
        if (uris.isNotEmpty() && video != null) escopo.launch {
            pondo = true
            try {
                val im = pr.porImagens(ctx, uris, video, plano?.paraEntrada(pr.posicaoPrevia) ?: 0.0)
                if (im != null) {
                    EstadoPrevia.imagem = im.id
                    kotlinx.coroutines.delay(200)
                    pr.mostrarImagem(im)
                }
            } finally { pondo = false }
        }
    }
    fun abrir() = escolher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))

    if (video == null || pr.palavras == null) {
        Text(tr("Escolha um vídeo primeiro."), color = p.textoSuave, fontSize = 16.sp, modifier = Modifier.padding(vertical = 16.dp))
        return
    }
    if (pr.imagens.isEmpty()) {
        Text(tr("Mostre uma foto, um print ou uma notícia enquanto você continua falando no vídeo."), color = p.texto, fontSize = 16.sp, lineHeight = 22.sp, modifier = Modifier.padding(top = 12.dp))
        Text(tr("O app põe a imagem na hora em que você fala dela e procura um lugar que não tape o seu rosto."), color = p.textoSuave, fontSize = 15.sp, lineHeight = 21.sp, modifier = Modifier.padding(top = 6.dp))
        if (pondo) CircularProgressIndicator(color = p.roxo, strokeWidth = 3.dp, modifier = Modifier.padding(top = 16.dp).size(32.dp))
        else BotaoEdicao(tr("Escolher imagem"), p.roxo, p.sobreRoxo, null, Modifier.padding(top = 14.dp).heightIn(min = 56.dp)) { abrir() }
        return
    }

    val sel = pr.imagens.firstOrNull { it.id == EstadoPrevia.imagem } ?: pr.imagens.first()
    LaunchedEffect(sel.id) { EstadoPrevia.imagem = sel.id }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        for (im in pr.imagens.sortedBy { it.de }) {
            val eu = im.id == sel.id
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)).background(p.superficie).border(if (eu) 3.dp else 1.dp, if (eu) p.roxo else p.borda, RoundedCornerShape(12.dp))
                        .clickable { EstadoPrevia.imagem = im.id; pr.mostrarImagem(im) },
                ) {
                    val mini by produceState<Bitmap?>(null, im.arquivo) { value = withContext(Dispatchers.IO) { ImagensPorCima.abrir(im.arquivo, 160) } }
                    mini?.let { Image(it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                }
                Text(plano?.let { relogioCurto(it.paraSaida(im.de)) } ?: "", color = p.textoSuave, fontSize = 13.sp)
            }
        }
        if (pondo) CircularProgressIndicator(color = p.roxo, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
        else BotaoEdicao(tr("+ Imagem"), Color.Transparent, p.texto, p.bordaCampo, Modifier.heightIn(min = 48.dp), encher = false) { abrir() }
    }
    Text(tr("Arraste a imagem no vídeo para mudar de lugar. Com dois dedos, muda o tamanho."), color = p.textoSuave, fontSize = 15.sp, lineHeight = 20.sp)
    fun mudar(como: (ImagemPorCima) -> ImagemPorCima) = pr.mudarImagem(sel.id, como)

    val tam = ImagensPorCima.TAMANHOS.minByOrNull { kotlin.math.abs(it.second - sel.tamanho) }
    RotuloPainel(tr("Tamanho"))
    LinhaSegmentosSo(listOf("p" to tr("Pequena"), "m" to tr("Média"), "g" to tr("Grande"), "gg" to tr("Enorme")), if (tam != null && kotlin.math.abs(tam.second - sel.tamanho) < 0.03f) tam.first else "") { id ->
        mudar { it.copy(tamanho = ImagensPorCima.TAMANHOS.first { x -> x.first == id }.second) }
    }
    val g = lembrarGavetas()
    Gaveta(g, tr("Quando aparece"), plano?.let { relogioCurto(it.paraSaida(sel.de)) } ?: "") {
        EscolherPedaco(pr, plano?.paraSaida((sel.de + sel.ate) / 2) ?: 0.0, tr("Usar este pedaço"), aoAplicar = { l -> l.firstOrNull()?.let { (a, b) -> mudar { it.copy(de = a, ate = b) } }; g.value = "" }, noTodo = null, comeco = plano?.let { Partes.naSaida(it, sel.de, sel.ate).firstOrNull() })
    }
    Gaveta(g, tr("Como entra"), nomeDe(ImagensPorCima.ENTRADAS, sel.entrada)) { PilulasDe(ImagensPorCima.ENTRADAS, sel.entrada) { v -> mudar { it.copy(entrada = v) }; pr.mostrarImagem(sel) } }
    Gaveta(g, tr("Como sai"), nomeDe(ImagensPorCima.SAIDAS, sel.saida)) { PilulasDe(ImagensPorCima.SAIDAS, sel.saida) { v -> mudar { it.copy(saida = v) }; pr.mostrarImagem(sel, fim = true) } }
    Gaveta(g, tr("Moldura"), nomeDe(ImagensPorCima.MOLDURAS, sel.moldura)) { PilulasDe(ImagensPorCima.MOLDURAS, sel.moldura) { v -> mudar { it.copy(moldura = v) } } }
    LinhaSwitch(tr("Som quando aparece"), tr("Um som curto junto com a entrada"), sel.som) { v -> mudar { it.copy(som = v) } }
    BotaoEdicao(tr("Tirar esta imagem"), Color.Transparent, p.texto, p.bordaCampo, Modifier.padding(top = 12.dp).heightIn(min = 52.dp)) {
        pr.imagens = pr.imagens.filter { it.id != sel.id }
        EstadoPrevia.imagem = pr.imagens.firstOrNull()?.id
    }
}

/** Leva a prévia para a hora em que a imagem entra (ou sai). */
internal fun Projeto.mostrarImagem(im: ImagemPorCima, fim: Boolean = false) {
    val plano = planoAtual ?: return
    val q = Partes.naSaida(plano, im.de, im.ate).firstOrNull() ?: return
    EstadoPrevia.irPara = (if (fim) q.second - 1.0 else q.first - 0.4).coerceAtLeast(0.0)
}

/** Opções lado a lado, do mesmo tamanho. */
@Composable
private fun LinhaSegmentosSo(opcoes: List<Pair<String, String>>, escolhida: String, aoEscolher: (String) -> Unit) {
    val p = LocalPaleta.current
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((id, nome) in opcoes) {
            val s = id == escolhida
            Box(
                Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).background(if (s) p.roxo else p.superficie).clickable { aoEscolher(id) },
                contentAlignment = Alignment.Center,
            ) { Text(nome, color = if (s) p.sobreRoxo else p.texto, fontSize = 15.sp, fontWeight = if (s) FontWeight.Bold else FontWeight.Medium, maxLines = 1, softWrap = false) }
        }
    }
}

/**
 * Em cima da prévia: pegar a imagem com o dedo, levar para outro lugar e, com dois dedos, aumentar ou diminuir.
 * Enquanto o dedo está na tela só a cópia se mexe; o vídeo é refeito quando a pessoa solta.
 */
@Composable
fun MexerImagem(pr: Projeto, im: ImagemPorCima) {
    val p = LocalPaleta.current
    val foto by produceState<Bitmap?>(null, im.arquivo) { value = withContext(Dispatchers.IO) { ImagensPorCima.abrir(im.arquivo, 400) } }
    var solta by remember(im) { mutableStateOf(im) }
    var pegou by remember(im) { mutableStateOf(false) }
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = constraints.maxWidth
        val h = constraints.maxHeight
        if (w <= 0 || h <= 0) return@BoxWithConstraints
        val r = ImagensPorCima.lugar(solta, w, h)
        val dens = androidx.compose.ui.platform.LocalDensity.current
        Box(
            with(dens) {
                Modifier.padding(start = r.left.coerceAtLeast(0f).toDp(), top = r.top.coerceAtLeast(0f).toDp()).size(r.width().toDp(), r.height().toDp())
            }
                .border(2.dp, p.roxo, RoundedCornerShape(8.dp))
                .pegar(im, aoMexer = { dx, dy, z ->
                    pegou = true
                    solta = solta.copy(x = (solta.x + dx / w).coerceIn(0f, 1f), y = (solta.y + dy / h).coerceIn(0f, 1f), tamanho = (solta.tamanho * z).coerceIn(0.2f, 1f))
                }) {
                    // guarda o lugar em que ela está de verdade (dentro das bordas), não o do dedo
                    val f = ImagensPorCima.lugar(solta, w, h)
                    if (pegou) pr.imagens = pr.imagens.map { if (it.id == im.id) it.copy(x = f.centerX() / w, y = f.centerY() / h, tamanho = solta.tamanho) else it }
                    pegou = false
                },
        ) { if (pegou) foto?.let { Image(it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, alpha = 0.85f, modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp))) } }
    }
}

/** Arrastar e pinçar, avisando quando o último dedo sai da tela. */
private fun Modifier.pegar(chave: Any, aoMexer: (Float, Float, Float) -> Unit, aoSoltar: () -> Unit): Modifier = pointerInput(chave) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false).consume()
        do {
            val e = awaitPointerEvent()
            val anda = e.calculatePan()
            val z = e.calculateZoom()
            if (anda.x != 0f || anda.y != 0f || z != 1f) aoMexer(anda.x, anda.y, z)
            e.changes.forEach { it.consume() }
        } while (e.changes.any { it.pressed })
        aoSoltar()
    }
}
