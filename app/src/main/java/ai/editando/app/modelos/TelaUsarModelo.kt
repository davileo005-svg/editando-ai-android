package ai.editando.app.modelos

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import ai.editando.app.ui.FontesLegenda
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.editando.app.Idioma
import ai.editando.app.Preferencias
import ai.editando.app.Saidas
import ai.editando.app.tr
import ai.editando.app.ui.AvisoEspaco
import ai.editando.app.ui.FonteTitulo
import ai.editando.app.ui.LocalPaleta
import ai.editando.app.ui.assistirVideo
import ai.editando.app.ui.compartilharVideo
import ai.editando.app.ui.toque
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.min

// ------------------------------------------------------------------ mídias para a prévia

/** Imagens que a prévia usa: foto (uma) ou quadros de um trecho do vídeo (vários por segundo). */
class MidiaPrevia(val quadros: List<Bitmap>, val fps: Double, val video: Boolean) {
    fun em(tl: Double, vel: Float): Bitmap? {
        if (quadros.isEmpty()) return null
        if (!video) return quadros[0]
        val k = (tl * vel * fps).toInt().coerceIn(0, quadros.size - 1)
        return quadros[k]
    }
}

private fun fotoPrevia(ctx: Context, uri: Uri, lado: Int): Bitmap? = try {
    val op = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, op) }
    var a = 1
    while (max(op.outWidth, op.outHeight) / (a * 2) >= lado) a *= 2
    val b0 = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = a }) }
    val giro = try {
        ctx.contentResolver.openInputStream(uri)?.use { s ->
            when (ExifInterface(s).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f; ExifInterface.ORIENTATION_ROTATE_180 -> 180f; ExifInterface.ORIENTATION_ROTATE_270 -> 270f; else -> 0f
            }
        } ?: 0f
    } catch (_: Exception) { 0f }
    if (b0 == null) null else if (giro == 0f) b0 else Bitmap.createBitmap(b0, 0, 0, b0.width, b0.height, Matrix().apply { postRotate(giro) }, true)
} catch (_: Exception) { null }

private fun quadrosVideo(ctx: Context, uri: Uri, inicio: Double, dur: Double, fps: Double, lado: Int): List<Bitmap> {
    val r = MediaMetadataRetriever()
    val lista = ArrayList<Bitmap>()
    try {
        r.setDataSource(ctx, uri)
        val n = (dur * fps).toInt().coerceIn(1, 48)
        for (k in 0 until n) {
            val us = ((inicio + k / fps) * 1_000_000).toLong()
            val b = if (Build.VERSION.SDK_INT >= 27) {
                r.getScaledFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, lado, lado)
            } else {
                r.getFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)?.let { f ->
                    val e = min(1f, lado.toFloat() / max(f.width, f.height))
                    Bitmap.createScaledBitmap(f, (f.width * e).toInt().coerceAtLeast(2), (f.height * e).toInt().coerceAtLeast(2), true)
                }
            }
            if (b != null) lista += b
        }
    } catch (_: Exception) {
    } finally {
        try { r.release() } catch (_: Exception) {}
    }
    return lista
}

// ------------------------------------------------------------------ prévia tocando

/** O instante do vídeo que está na tela (a prévia anda sozinha ou pula para onde a pessoa tocar). */
class Relogio { var t by mutableStateOf(0.0) }

@Composable
fun PreviaModelo(
    motor: Motor,
    relogio: Relogio,
    tocando: Boolean,
    som: File?,
    modifier: Modifier = Modifier,
    selecionado: String? = null,
    midia: (Int, Int, Double) -> Bitmap?,
) {
    val player = remember(som) {
        som?.takeIf { it.exists() }?.let { f ->
            try { MediaPlayer().apply { setDataSource(f.absolutePath); isLooping = false; prepare() } } catch (_: Exception) { null }
        }
    }
    val motorAtual by rememberUpdatedState(motor)
    DisposableEffect(player) { onDispose { try { player?.release() } catch (_: Exception) {} } }
    LaunchedEffect(tocando, player, motor.modelo.id) {
        if (!tocando) { try { player?.pause() } catch (_: Exception) {}; return@LaunchedEffect }
        var base = System.nanoTime() - (relogio.t * 1e9).toLong()
        try { player?.seekTo((relogio.t * 1000).toInt()); player?.start() } catch (_: Exception) {}
        while (isActive) {
            withFrameNanos { agora ->
                val fim = motorAtual.duracao
                var novo = (agora - base) / 1e9
                if (novo >= fim) {
                    novo = 0.0
                    base = agora
                    try { player?.seekTo(0); player?.start() } catch (_: Exception) {}
                }
                // a música manda no relógio (fica sincronizada com a batida)
                val pos = try { if (player?.isPlaying == true) player.currentPosition / 1000.0 else -1.0 } catch (_: Exception) { -1.0 }
                if (pos >= 0 && kotlin.math.abs(pos - novo) > 0.08 && pos < fim) { novo = pos; base = agora - (pos * 1e9).toLong() }
                relogio.t = novo.coerceAtLeast(0.0)
            }
        }
    }
    Canvas(modifier.aspectRatio(motor.w.toFloat() / motor.h)) {
        val tt = relogio.t
        val e = size.width / motor.w
        motor.selecionado = selecionado
        drawIntoCanvas { c ->
            val nc = c.nativeCanvas
            nc.save()
            nc.scale(e, size.height / motor.h)
            nc.clipRect(0f, 0f, motor.w.toFloat(), motor.h.toFloat())
            motor.desenharQuadro(nc, tt, midia)
            nc.restore()
        }
        // contorno do texto escolhido
        selecionado?.let { motor.caixas[it] }?.let { r ->
            drawRoundRect(Color.White, Offset(r.left * e, r.top * e), Size(r.width() * e, r.height() * e), CornerRadius(6.dp.toPx()), Stroke(1.5.dp.toPx()))
            for (x in listOf(r.left, r.right)) for (y in listOf(r.top, r.bottom)) drawCircle(Color.White, 4.dp.toPx(), Offset(x * e, y * e))
        }
    }
}

// ------------------------------------------------------------------ tela

private data class Lugar(val grupo: Int, val cenas: List<Int>, val dur: Double, val tipo: String, val dica: Txt?, val instante: Double)

private val CORES_TEXTO = listOf(0xFFFFFFFF, 0xFF111111, 0xFFFFE14D, 0xFFFF4D4D, 0xFFFF7AB6, 0xFF4DD07A, 0xFF4DB8FF, 0xFFB48CFF, 0xFFFF9A3C).map { it.toInt() }

@Composable
fun TelaUsarModelo(modelo: Modelo, prefs: Preferencias, aoVoltar: () -> Unit) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    val idioma = Idioma.atual
    val escopo = rememberCoroutineScope()
    var etapa by remember { mutableStateOf("ver") }
    val lugares = remember(modelo) {
        modelo.grupos.map { g ->
            val cs = modelo.cenas.filter { g in it.grupos }
            val c0 = cs.first()
            val entra = c0.fotos.firstOrNull { it.grupo == g }?.ini ?: 0.0
            Lugar(g, cs.map { it.indice }, cs.sumOf { it.dur }, if (cs.any { it.colagem }) "foto" else c0.tipo, cs.firstNotNullOfOrNull { it.dica },
                modelo.inicioDa(c0.indice) + min(entra + 0.4, c0.dur * 0.8))
        }
    }
    val escolhidas = remember { mutableStateMapOf<Int, MidiaEscolhida>() }
    val previas = remember { mutableStateMapOf<Int, MidiaPrevia>() }
    val edicoes = remember { mutableStateMapOf<String, EdicaoTexto>() }
    val extras = remember { mutableStateListOf<TextoModelo>() }
    val recortes = remember { mutableStateMapOf<Int, Recorte>() }
    val faixas = remember { Faixas.todas(ctx) }
    var som by remember {
        val f = Faixas.porId(ctx, modelo.musica.faixa)
        mutableStateOf<SomModelo>(if (f != null) SomModelo.DoApp(f, if (modelo.musica.inicio >= 0) modelo.musica.inicio else f.inicio) else SomModelo.Nenhum)
    }
    var arquivoSom by remember { mutableStateOf<File?>(null) }
    var baixandoSom by remember { mutableStateOf(false) }
    var erroSom by remember { mutableStateOf(false) }
    var tentativaSom by remember { mutableStateOf(0) }
    var fontesProntas by remember { mutableStateOf(0) }
    var tocando by remember { mutableStateOf(true) }
    var trocando by remember { mutableStateOf<Int?>(null) }
    var aba by remember { mutableStateOf("midia") }
    var texto by remember { mutableStateOf<String?>(null) }      // texto escolhido
    var midiaSel by remember { mutableStateOf<Int?>(null) }      // mídia escolhida
    var recortando by remember { mutableStateOf(false) }
    val relogio = remember { Relogio() }
    val exportador = remember { ExportadorModelo(ctx.applicationContext) }
    var semEspaco by remember { mutableStateOf<Saidas.Falta?>(null) }
    var demo by remember { mutableStateOf<Map<Int, Bitmap>>(emptyMap()) }

    LaunchedEffect(modelo.id) {
        demo = withContext(Dispatchers.IO) { FotosDemo.doModelo(ctx, modelo) }
        withContext(Dispatchers.IO) { CatalogoModelos.baixarFontes(ctx) }
        fontesProntas++
    }
    LaunchedEffect(som, tentativaSom) {
        erroSom = false
        arquivoSom = when (val s = som) {
            is SomModelo.DoApp -> {
                baixandoSom = true
                val f = withContext(Dispatchers.IO) { try { Faixas.trecho(ctx, s.faixa, s.inicio, modelo.duracao) } catch (_: Exception) { null } }
                baixandoSom = false
                erroSom = f == null
                f
            }
            is SomModelo.Arquivo -> s.arquivo
            SomModelo.Nenhum -> null
        }
    }

    fun carregarPrevia(g: Int, m: MidiaEscolhida) {
        escopo.launch {
            val lugar = lugares.firstOrNull { it.grupo == g } ?: return@launch
            val maxVel = lugar.cenas.maxOf { modelo.cenas[it].vel }.toDouble()
            val colagem = lugar.cenas.any { modelo.cenas[it].colagem }
            val mp = withContext(Dispatchers.IO) {
                if (m.video && colagem) MidiaPrevia(listOfNotNull(quadroDoVideo(ctx, m.uri, m.inicioS)), 1.0, false)
                else if (m.video) {
                    val dur = min(lugar.dur * maxVel + 0.2, max(0.3, m.duracaoS - m.inicioS))
                    val fps = if (dur > 6) 6.0 else 10.0
                    MidiaPrevia(quadrosVideo(ctx, m.uri, m.inicioS, dur, fps, 540), fps, true)
                } else MidiaPrevia(listOfNotNull(fotoPrevia(ctx, m.uri, 720)), 1.0, false)
            }
            previas[g] = mp
        }
    }

    fun lerMidia(u: Uri): MidiaEscolhida {
        val video = (ctx.contentResolver.getType(u) ?: "").startsWith("video")
        return MidiaEscolhida(u, video, if (video) duracaoVideo(ctx, u) else 0.0, proporcao = if (video) proporcaoVideo(ctx, u) else 0.5625f)
    }

    fun receber(uris: List<Uri>) {
        if (uris.isEmpty()) return
        escopo.launch {
            val infos = withContext(Dispatchers.IO) { uris.map { lerMidia(it) } }
            recortes.clear()
            lugares.forEachIndexed { i, l ->
                val m = infos[i % infos.size]
                escolhidas[l.grupo] = m
                carregarPrevia(l.grupo, m)
            }
            etapa = "montar"
            relogio.t = 0.0
            tocando = true
        }
    }

    val varias = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(max(2, lugares.size))) { receber(it) }
    val uma = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u ->
        val alvo = trocando
        if (u != null && alvo == null) receber(listOf(u))
        else if (u != null && alvo != null) {
            escopo.launch {
                val m = withContext(Dispatchers.IO) { lerMidia(u) }
                recortes.remove(alvo)
                escolhidas[alvo] = m
                carregarPrevia(alvo, m)
            }
        }
        trocando = null
    }
    val audio = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { u ->
        if (u != null) escopo.launch {
            val f = withContext(Dispatchers.IO) {
                // nome novo a cada escolha: a prévia percebe a troca
                try {
                    val pasta = Saidas.pasta(ctx)
                    pasta.listFiles()?.filter { it.name.startsWith("musica_modelo") }?.forEach { it.delete() }
                    File(pasta, "musica_modelo_${System.currentTimeMillis()}").also { d -> ctx.contentResolver.openInputStream(u)?.use { i -> d.outputStream().use { i.copyTo(it) } } }
                } catch (_: Exception) { null }
            }
            if (f != null) som = SomModelo.Arquivo(f, tr("Música do celular"))
        }
    }

    fun pedirMidias() {
        trocando = null
        val tipo = when {
            lugares.all { it.tipo == "foto" } -> ActivityResultContracts.PickVisualMedia.ImageOnly
            lugares.all { it.tipo == "video" } -> ActivityResultContracts.PickVisualMedia.VideoOnly
            else -> ActivityResultContracts.PickVisualMedia.ImageAndVideo
        }
        if (lugares.size <= 1) uma.launch(PickVisualMediaRequest(tipo)) else varias.launch(PickVisualMediaRequest(tipo))
    }

    BackHandler {
        when {
            exportador.estado in setOf("preparando", "exportando") -> exportador.cancelar()
            texto != null -> texto = null
            recortando -> recortando = false
            midiaSel != null -> midiaSel = null
            etapa == "montar" -> { etapa = "ver"; tocando = true }
            else -> aoVoltar()
        }
    }

    val alturaMotor = 540 * tamanhoModelo(modelo.formato, 1080).second / tamanhoModelo(modelo.formato, 1080).first
    val motorVer = remember(modelo, fontesProntas, idioma) { Motor(modelo, emptyMap(), idioma, 540, alturaMotor, CatalogoModelos::fonte) }

    if (etapa == "ver") {
        Column(Modifier.fillMaxSize().background(Color.Black).statusBarsPadding().navigationBarsPadding()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                PreviaModelo(motorVer, relogio, tocando, arquivoSom, Modifier.clip(RoundedCornerShape(14.dp)).toque { tocando = !tocando }) { g, _, _ -> demo[g] }
                if (!tocando) Icon(Icons.Outlined.PlayArrow, tr("Tocar"), tint = Color.White, modifier = Modifier.size(56.dp).clip(CircleShape).background(Color(0x66000000)).padding(8.dp))
                IconButton(onClick = aoVoltar, modifier = Modifier.align(Alignment.TopStart).padding(6.dp).clip(CircleShape).background(Color(0x55000000))) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, tr("Voltar"), tint = Color.White)
                }
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp)) {
                Text(modelo.nome.em(idioma), color = Color.White, fontSize = 19.sp, fontFamily = FonteTitulo, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Schedule, null, tint = Color(0xCCFFFFFF), modifier = Modifier.size(15.dp))
                    Text(" " + segundosTexto(modelo.duracao), color = Color(0xCCFFFFFF), fontSize = 13.sp)
                    Spacer(Modifier.width(14.dp))
                    Icon(Icons.Outlined.Movie, null, tint = Color(0xCCFFFFFF), modifier = Modifier.size(15.dp))
                    Text(" ${lugares.size}", color = Color(0xCCFFFFFF), fontSize = 13.sp)
                    (som as? SomModelo.DoApp)?.let { s ->
                        Spacer(Modifier.width(14.dp))
                        Icon(Icons.Outlined.MusicNote, null, tint = Color(0xCCFFFFFF), modifier = Modifier.size(15.dp))
                        Text(" ${s.faixa.nome} · ${s.faixa.artista}", color = Color(0xCCFFFFFF), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                modelo.dica?.let { Text(it.em(idioma), color = Color(0xB3FFFFFF), fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp)) }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { if (escolhidas.size == lugares.size) { etapa = "montar" } else pedirMidias() },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = p.destaque, contentColor = p.sobreDestaque),
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) { Text(tr("Usar modelo"), fontSize = 17.sp, fontWeight = FontWeight.Bold) }
            }
        }
        return
    }

    // ---------------------------------------------------------------- montar
    val motor = remember(modelo, edicoes.toMap(), extras.toList(), recortes.toMap(), fontesProntas, idioma) {
        Motor(modelo, emptyMap(), idioma, 540, alturaMotor, CatalogoModelos::fonte, edicoes.toMap(), extras.toList(), recortes.toMap())
    }
    val motorAtual by rememberUpdatedState(motor)
    val baseSaida = when (prefs.texto("resolucao", "1080")) { "720" -> 720; "1440" -> 1440; else -> 1080 }
    val ocupado = exportador.estado in setOf("preparando", "exportando", "salvando")

    fun editar(chave: String, f: (EdicaoTexto) -> EdicaoTexto) { edicoes[chave] = f(edicoes[chave] ?: EdicaoTexto()) }
    fun escolherTexto(chave: String) {
        texto = chave; aba = "texto"; tocando = false; midiaSel = null; recortando = false
        // se o texto não está na tela agora, pula para o momento em que ele aparece
        if (motorAtual.caixas[chave] == null) motorAtual.itensDeTexto().firstOrNull { it.chave == chave }?.let { relogio.t = it.instante }
    }
    fun escolherMidia(g: Int, pular: Boolean) {
        midiaSel = g; aba = "midia"; texto = null; recortando = false; tocando = false
        if (pular) lugares.firstOrNull { it.grupo == g }?.let { relogio.t = it.instante }
    }
    fun exportar() {
        tocando = false; texto = null; midiaSel = null; recortando = false
        exportador.iniciar(modelo, escolhidas.toMap(), Mudancas(edicoes.toMap(), extras.toList(), recortes.toMap()), som, idioma, baseSaida, CatalogoModelos::fonte)
    }
    semEspaco?.let { f -> AvisoEspaco(f, aoContinuar = { semEspaco = null; exportar() }, aoFechar = { semEspaco = null }) }

    // imePadding: o teclado empurra a tela para cima e nunca cobre o campo do texto
    Column(Modifier.fillMaxSize().background(p.fundo).statusBarsPadding().navigationBarsPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { texto = null; midiaSel = null; recortando = false; etapa = "ver"; tocando = true }) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, tr("Voltar"), tint = p.texto) }
            Text(modelo.nome.em(idioma), color = p.texto, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Button(
                onClick = {
                    // confere o espaço do celular antes de começar
                    val f = Saidas.faltaEspaco(ctx, modelo.duracao, if (baseSaida >= 1080) 12 else 7)
                    if (f != null) semEspaco = f else exportar()
                },
                enabled = escolhidas.size == lugares.size && !ocupado && !baixandoSom,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = p.roxo, contentColor = Color.White),
                modifier = Modifier.padding(end = 8.dp),
            ) { Text(tr("Exportar"), fontWeight = FontWeight.SemiBold) }
        }
        // prévia: toque num texto para editar, arraste para mudar de lugar, dois dedos para o tamanho
        Box(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
            PreviaModelo(
                motor, relogio, tocando && !ocupado, arquivoSom,
                Modifier.clip(RoundedCornerShape(10.dp))
                    .pointerInput(modelo.id) {
                        detectTapGestures { o ->
                            val m = motorAtual
                            val x = o.x * m.w / size.width; val y = o.y * m.h / size.height
                            val tx = m.textoEm(x, y)
                            val ft = m.fotoEm(x, y)
                            when {
                                recortando -> {}
                                tx != null -> escolherTexto(tx)
                                texto != null || midiaSel != null -> { texto = null; midiaSel = null }
                                ft != null && lugares.size > 1 && !tocando -> escolherMidia(ft, false)
                                else -> tocando = !tocando
                            }
                        }
                    }
                    .pointerInput(modelo.id + "mover") {
                        detectTransformGestures { _, arrasto, zoom, _ ->
                            val m = motorAtual
                            val ch = texto; val g = midiaSel
                            if (ch != null) {
                                val it0 = m.itensDeTexto().firstOrNull { it.chave == ch } ?: return@detectTransformGestures
                                val (bx, by) = m.posicao(it0.tx.pos)
                                editar(ch) { e ->
                                    e.copy(
                                        x = ((e.x ?: bx) + arrasto.x / size.width).coerceIn(0.02f, 0.98f),
                                        y = ((e.y ?: by) + arrasto.y / size.height).coerceIn(0.02f, 0.98f),
                                        escala = (e.escala * zoom).coerceIn(0.4f, 3f),
                                    )
                                }
                            } else if (g != null && recortando) {
                                val cx = m.caixasFoto[g] ?: return@detectTransformGestures
                                val b = previas[g]?.quadros?.firstOrNull() ?: return@detectTransformGestures
                                val r = recortes[g] ?: Recorte()
                                val z = (r.zoom * zoom).coerceIn(1f, 5f)
                                val j = r.copy(zoom = z).janela(b.width.toFloat() / b.height, cx.width() / cx.height())
                                val lw = cx.width() * size.width / m.w; val lh = cx.height() * size.height / m.h
                                recortes[g] = Recorte(
                                    z,
                                    (j.centerX() - arrasto.x / lw * j.width()).coerceIn(j.width() / 2, 1 - j.width() / 2),
                                    (j.centerY() - arrasto.y / lh * j.height()).coerceIn(j.height() / 2, 1 - j.height() / 2),
                                )
                            }
                        }
                    },
                selecionado = texto,
            ) { g, i, tl -> previas[g]?.em(if (modelo.cenas[i].colagem) 0.0 else tl, modelo.cenas[i].vel) }
        }
        // tempo
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { texto = null; recortando = false; tocando = !tocando }, modifier = Modifier.size(36.dp)) {
                Icon(if (tocando) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, if (tocando) tr("Pausar") else tr("Tocar"), tint = p.texto)
            }
            Slider(
                value = relogio.t.toFloat(), onValueChange = { tocando = false; relogio.t = it.toDouble() },
                valueRange = 0f..(modelo.duracao - 0.02).toFloat(),
                colors = SliderDefaults.colors(thumbColor = p.texto, activeTrackColor = p.texto, inactiveTrackColor = p.borda),
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp).height(28.dp),
            )
            Text(segundosTexto(modelo.duracao), color = p.textoSuave, fontSize = 12.sp)
        }

        // painel de baixo
        Column(Modifier.fillMaxWidth().heightIn(max = 300.dp).background(p.superficie).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 10.dp)) {
            when (exportador.estado) {
                "preparando", "exportando", "salvando" -> { CartaoExportando(exportador); return@Column }
                "pronto" -> exportador.resultado?.let { r ->
                    Column(Modifier.fillMaxWidth().padding(bottom = 10.dp).clip(RoundedCornerShape(14.dp)).background(p.verdeFundo).padding(12.dp)) {
                        Text(tr("Vídeo pronto! Está na galeria e no Histórico."), color = p.texto, fontWeight = FontWeight.Bold)
                        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { compartilharVideo(ctx, r.uri) }, colors = ButtonDefaults.buttonColors(containerColor = p.roxo)) {
                                Icon(Icons.Outlined.Share, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(tr("Compartilhar"))
                            }
                            TextButton(onClick = { assistirVideo(ctx, r.uri) }) { Text(tr("Assistir"), color = p.roxoTexto) }
                        }
                    }
                }
                "erro" -> Text(tr("Não deu para exportar: {0}", exportador.erro ?: ""), color = p.erroTexto, modifier = Modifier.padding(bottom = 8.dp))
            }
            val ch = texto
            val sel = midiaSel
            when {
                aba == "texto" && ch != null -> PainelTexto(motor, ch, edicoes[ch], aoMudar = { f -> editar(ch, f) },
                    aoApagar = { editar(ch) { it.copy(apagado = true) }; texto = null },
                    aoRestaurar = { edicoes.remove(ch) }, aoFechar = { texto = null })
                aba == "midia" && sel != null -> {
                    val l = lugares.first { it.grupo == sel }
                    val m = escolhidas[sel]
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(tr("Mídia {0}", lugares.indexOf(l) + 1), color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        IconButton(onClick = { midiaSel = null; recortando = false }) { Icon(Icons.Outlined.Check, tr("Pronto"), tint = p.texto) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BotaoIcone(Icons.Outlined.SwapHoriz, tr("Trocar"), false) {
                            trocando = sel
                            uma.launch(PickVisualMediaRequest(if (l.tipo == "foto") ActivityResultContracts.PickVisualMedia.ImageOnly else ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                        }
                        BotaoIcone(Icons.Outlined.Crop, tr("Recortar"), recortando) { recortando = !recortando; tocando = false; relogio.t = l.instante }
                    }
                    if (recortando) {
                        Text(tr("Arraste a foto na prévia para escolher a parte que aparece."), color = p.textoSuave, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp))
                        Slider(
                            value = recortes[sel]?.zoom ?: 1f, valueRange = 1f..4f,
                            onValueChange = { recortes[sel] = (recortes[sel] ?: Recorte()).copy(zoom = it) },
                            colors = SliderDefaults.colors(thumbColor = p.roxo, activeTrackColor = p.roxo),
                        )
                    }
                    if (m != null && m.video && l.tipo != "foto" && m.duracaoS > l.dur + 1.0) {
                        val maximo = (m.duracaoS - l.dur).coerceAtLeast(0.1)
                        var v by remember(l.grupo, m.uri) { mutableStateOf(m.inicioS.toFloat()) }
                        Text(tr("Começa em {0}s", String.format(Idioma.locale(), "%.1f", v)), color = p.texto, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp))
                        Slider(
                            value = v, onValueChange = { v = it }, valueRange = 0f..maximo.toFloat(),
                            onValueChangeFinished = { val nm = m.copy(inicioS = v.toDouble()); escolhidas[l.grupo] = nm; carregarPrevia(l.grupo, nm) },
                            colors = SliderDefaults.colors(thumbColor = p.roxo, activeTrackColor = p.roxo),
                        )
                    }
                }
                aba == "midia" -> Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    lugares.forEachIndexed { n, l ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(62.dp)) {
                            Box(Modifier.size(62.dp, 80.dp).clip(RoundedCornerShape(8.dp)).background(p.superficie2).toque { escolherMidia(l.grupo, true) }) {
                                previas[l.grupo]?.quadros?.firstOrNull()?.let { Image(it.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                                Text("${n + 1}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(4.dp).clip(CircleShape).background(Color(0x88000000)).padding(horizontal = 6.dp, vertical = 1.dp))
                            }
                            Text(String.format(Idioma.locale(), "%.1fs", l.dur), color = p.textoSuave, fontSize = 11.sp, modifier = Modifier.padding(top = 3.dp))
                        }
                    }
                }
                aba == "texto" -> {
                    motor.itensDeTexto().forEach { item ->
                        Row(
                            Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(10.dp)).background(p.superficie2)
                                .toque { relogio.t = item.instante; escolherTexto(item.chave) }.padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(motor.textoAtual(item.chave, item.tx).replace("|", " · ").replace("\n", " "), color = p.texto, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Icon(Icons.Outlined.Edit, tr("Editar"), tint = p.textoSuave, modifier = Modifier.size(18.dp))
                        }
                    }
                    BotaoIcone(Icons.Outlined.Add, tr("Adicionar texto"), false) {
                        extras += TextoModelo(Txt(tr("Seu texto")), 0.0, -1.0, "frase", "centro", "nenhuma", null, null, 1f, null)
                        texto = "n${extras.size - 1}"; tocando = false
                    }
                }
                else -> PainelSom(modelo, som, faixas, baixandoSom, erroSom, aoEscolher = { som = it; tentativaSom++; relogio.t = 0.0; tocando = true }, aoAbrirCelular = { audio.launch("audio/*") })
            }
        }
        // abas
        if (texto == null) Row(Modifier.fillMaxWidth().background(p.superficie).padding(bottom = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            for ((id, ic, nome) in listOf(Triple("midia", Icons.Outlined.PhotoLibrary, tr("Mídia")), Triple("texto", Icons.Outlined.TextFields, tr("Texto")), Triple("som", Icons.Outlined.MusicNote, tr("Música")))) {
                val ativo = aba == id
                Column(Modifier.toque { aba = id; midiaSel = null; recortando = false }.padding(horizontal = 22.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(ic, null, tint = if (ativo) p.texto else p.textoSuave, modifier = Modifier.size(22.dp))
                    Text(nome, color = if (ativo) p.texto else p.textoSuave, fontSize = 12.sp, fontWeight = if (ativo) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }
    }
}

// ------------------------------------------------------------------ painéis

@Composable
private fun PainelTexto(
    motor: Motor, chave: String, ed: EdicaoTexto?,
    aoMudar: ((EdicaoTexto) -> EdicaoTexto) -> Unit, aoApagar: () -> Unit, aoRestaurar: () -> Unit, aoFechar: () -> Unit,
) {
    val p = LocalPaleta.current
    val item = motor.itensDeTexto().firstOrNull { it.chave == chave } ?: return
    val valor = motor.textoAtual(chave, item.tx)
    val peca = item.tx.estilo in Elementos.NOMES
    val partes = if (peca) valor.split("|") else listOf(valor)
    val rotulos = if (peca) Elementos.rotulos(item.tx.estilo, partes.size) else listOf("Texto")
    val cores = OutlinedTextFieldDefaults.colors(focusedTextColor = p.texto, unfocusedTextColor = p.texto, focusedBorderColor = p.roxo, unfocusedBorderColor = p.borda, focusedLabelColor = p.roxoTexto, unfocusedLabelColor = p.textoSuave)
    partes.forEachIndexed { i, parte ->
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = parte,
                onValueChange = { novo ->
                    val limpo = if (peca) novo.replace("|", "") else novo
                    aoMudar { e -> e.copy(texto = partes.toMutableList().also { l -> l[i] = limpo }.joinToString("|")) }
                },
                label = { Text(tr(rotulos[i])) },
                singleLine = peca, maxLines = if (peca) 1 else 4, colors = cores,
                modifier = Modifier.weight(1f).padding(vertical = 3.dp),
            )
            if (i == 0) IconButton(onClick = aoFechar) { Icon(Icons.Outlined.Check, tr("Pronto"), tint = p.roxoTexto) }
        }
    }
    if (!peca) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CORES_TEXTO.forEach { c ->
                val ativo = ed?.cor == c
                Box(Modifier.size(30.dp).clip(CircleShape).background(Color(c)).border(if (ativo) 3.dp else 1.dp, if (ativo) p.roxo else p.borda, CircleShape).toque { aoMudar { it.copy(cor = c) } })
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CatalogoModelos.FONTES.forEach { f ->
                val nome = FontesLegenda.OPCOES.firstOrNull { it.id == f }?.nome ?: f
                ChipSom(tr(nome), ed?.fonte == f) { aoMudar { it.copy(fonte = f) } }
            }
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(tr("Tamanho"), color = p.textoSuave, fontSize = 13.sp)
        Slider(
            value = ed?.escala ?: 1f, valueRange = 0.4f..3f, onValueChange = { v -> aoMudar { it.copy(escala = v) } },
            colors = SliderDefaults.colors(thumbColor = p.roxo, activeTrackColor = p.roxo), modifier = Modifier.weight(1f).padding(start = 10.dp),
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        BotaoIcone(Icons.Outlined.Delete, tr("Apagar"), false, aoApagar)
        if (ed != null) TextButton(onClick = aoRestaurar) { Text(tr("Voltar como era"), color = p.textoSuave) }
    }
}

@Composable
private fun PainelSom(
    modelo: Modelo, som: SomModelo, faixas: List<Faixa>, baixando: Boolean, erro: Boolean,
    aoEscolher: (SomModelo) -> Unit, aoAbrirCelular: () -> Unit,
) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    modelo.somTrend?.let { s ->
        Column(
            Modifier.fillMaxWidth().padding(bottom = 10.dp).clip(RoundedCornerShape(12.dp)).background(p.superficie2)
                .toque { try { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse(s.link))) } catch (_: Exception) {} }.padding(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Som em alta: {0}", s.nome), color = p.texto, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Icon(Icons.Outlined.OpenInNew, tr("Abrir no TikTok"), tint = p.roxoTexto, modifier = Modifier.size(18.dp))
            }
            Text(tr("Exporte sem música e escolha esse som no TikTok na hora de postar. Assim o vídeo entra na página do som."), color = p.textoSuave, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
        }
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ChipSom(tr("Sem música"), som is SomModelo.Nenhum) { aoEscolher(SomModelo.Nenhum) }
        ChipSom(tr("Música do celular"), som is SomModelo.Arquivo) { aoAbrirCelular() }
    }
    if (erro) Text(tr("Não deu para baixar a música. Confira a internet e toque nela de novo."), color = p.erroTexto, fontSize = 13.sp, modifier = Modifier.padding(bottom = 6.dp))
    val atual = (som as? SomModelo.DoApp)?.faixa?.id
    // a música do modelo primeiro
    faixas.sortedByDescending { it.id == modelo.musica.faixa }.forEach { f ->
        val ativo = f.id == atual
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (ativo) p.superficie2 else Color.Transparent)
                .toque {
                    val ini = if (f.id == modelo.musica.faixa && modelo.musica.inicio >= 0) modelo.musica.inicio else f.inicio
                    aoEscolher(SomModelo.DoApp(f, ini))
                }.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (ativo && baixando) CircularProgressIndicator(Modifier.size(20.dp), color = p.roxo, strokeWidth = 2.dp)
            else Icon(if (ativo) Icons.Outlined.Check else Icons.Outlined.MusicNote, null, tint = if (ativo) p.roxoTexto else p.textoSuave, modifier = Modifier.size(20.dp))
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(f.nome, color = p.texto, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text(f.artista + " · " + tr(f.clima), color = p.textoSuave, fontSize = 12.sp, maxLines = 1)
            }
        }
    }
}

@Composable
private fun BotaoIcone(ic: ImageVector, nome: String, ativo: Boolean, aoClicar: () -> Unit) {
    val p = LocalPaleta.current
    Row(
        Modifier.clip(RoundedCornerShape(10.dp)).background(if (ativo) p.roxo else p.superficie2).toque { aoClicar() }.padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(ic, null, tint = if (ativo) Color.White else p.texto, modifier = Modifier.size(18.dp))
        Text(nome, color = if (ativo) Color.White else p.texto, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 7.dp))
    }
}

@Composable
private fun ChipSom(texto: String, ativo: Boolean, aoClicar: () -> Unit) {
    val p = LocalPaleta.current
    Text(
        texto, color = if (ativo) Color.White else p.texto, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(if (ativo) p.roxo else p.superficie)
            .border(1.dp, if (ativo) p.roxo else p.borda, RoundedCornerShape(50)).toque { aoClicar() }
            .padding(horizontal = 14.dp, vertical = 9.dp),
    )
}

@Composable
private fun CartaoExportando(e: ExportadorModelo) {
    val p = LocalPaleta.current
    Column(Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(16.dp)).background(p.superficie).border(1.dp, p.borda, RoundedCornerShape(16.dp)).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                when (e.estado) { "preparando" -> tr("Preparando suas mídias..."); "salvando" -> tr("Salvando na galeria..."); else -> tr("Montando o vídeo...") },
                color = p.texto, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f),
            )
            Text("${(e.progresso * 100).toInt()}%", color = p.textoSuave)
        }
        LinearProgressIndicator(progress = { e.progresso }, color = p.roxo, trackColor = p.borda, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
        TextButton(onClick = { e.cancelar() }) { Text(tr("Cancelar"), color = p.textoSuave) }
    }
}
