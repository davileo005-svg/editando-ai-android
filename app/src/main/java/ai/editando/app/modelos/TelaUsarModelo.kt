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

@Composable
fun PreviaModelo(
    motor: Motor,
    tocando: Boolean,
    som: File?,
    modifier: Modifier = Modifier,
    midia: (Int, Double) -> Bitmap?,
) {
    var t by remember { mutableStateOf(0.0) }
    val player = remember(som) {
        som?.takeIf { it.exists() }?.let { f ->
            try { MediaPlayer().apply { setDataSource(f.absolutePath); isLooping = false; prepare() } } catch (_: Exception) { null }
        }
    }
    DisposableEffect(player) { onDispose { try { player?.release() } catch (_: Exception) {} } }
    LaunchedEffect(tocando, player, motor) {
        if (!tocando) { try { player?.pause() } catch (_: Exception) {}; return@LaunchedEffect }
        var base = System.nanoTime() - (t * 1e9).toLong()
        try { player?.seekTo((t * 1000).toInt()); player?.start() } catch (_: Exception) {}
        while (isActive) {
            withFrameNanos { agora ->
                var novo = (agora - base) / 1e9
                if (novo >= motor.duracao) {
                    novo = 0.0
                    base = agora
                    try { player?.seekTo(0); player?.start() } catch (_: Exception) {}
                }
                // a música manda no relógio (fica sincronizada com a batida)
                val pos = try { if (player?.isPlaying == true) player.currentPosition / 1000.0 else -1.0 } catch (_: Exception) { -1.0 }
                if (pos >= 0 && kotlin.math.abs(pos - novo) > 0.08 && pos < motor.duracao) { novo = pos; base = agora - (pos * 1e9).toLong() }
                t = novo
            }
        }
    }
    Canvas(modifier.aspectRatio(motor.w.toFloat() / motor.h)) {
        val tt = t
        drawIntoCanvas { c ->
            val nc = c.nativeCanvas
            nc.save()
            nc.scale(size.width / motor.w, size.height / motor.h)
            nc.clipRect(0f, 0f, motor.w.toFloat(), motor.h.toFloat())
            motor.desenharQuadro(nc, tt, midia)
            nc.restore()
        }
    }
}

// ------------------------------------------------------------------ tela

private data class Lugar(val grupo: Int, val cenas: List<Int>, val dur: Double, val tipo: String, val dica: Txt?)

@Composable
fun TelaUsarModelo(modelo: Modelo, prefs: Preferencias, aoVoltar: () -> Unit) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    val idioma = Idioma.atual
    val escopo = rememberCoroutineScope()
    var etapa by remember { mutableStateOf("ver") }
    val lugares = remember(modelo) {
        modelo.cenas.groupBy { it.grupoReal }.map { (g, cs) ->
            Lugar(g, cs.map { it.indice }, cs.sumOf { it.dur }, cs.first().tipo, cs.firstNotNullOfOrNull { it.dica })
        }.sortedBy { it.cenas.first() }
    }
    val escolhidas = remember { mutableStateMapOf<Int, MidiaEscolhida>() }
    val previas = remember { mutableStateMapOf<Int, MidiaPrevia>() }
    val valores = remember { mutableStateMapOf<String, String>().apply { modelo.campos.forEach { put(it.id, it.padrao.em(idioma)) } } }
    var som by remember { mutableStateOf<SomModelo>(SomModelo.Batida) }
    var arquivoBatida by remember { mutableStateOf<File?>(null) }
    var fontesProntas by remember { mutableStateOf(0) }
    var tocando by remember { mutableStateOf(true) }
    var trocando by remember { mutableStateOf<Int?>(null) }
    val exportador = remember { ExportadorModelo(ctx.applicationContext) }
    var semEspaco by remember { mutableStateOf<Saidas.Falta?>(null) }

    LaunchedEffect(modelo.id) {
        withContext(Dispatchers.IO) { CatalogoModelos.baixarFontes(ctx) }
        fontesProntas++
        arquivoBatida = withContext(Dispatchers.Default) {
            try {
                File(ctx.cacheDir, "previa_batida.wav").also { Batida.gerar(modelo.musica.estilo, modelo.musica.bpm, modelo.duracao, modelo.musica.seed, it, modelo.musica.intro) }
            } catch (_: Exception) { null }
        }
    }

    fun carregarPrevia(g: Int, m: MidiaEscolhida) {
        escopo.launch {
            val lugar = lugares.firstOrNull { it.grupo == g } ?: return@launch
            val maxVel = lugar.cenas.maxOf { modelo.cenas[it].vel }.toDouble()
            val mp = withContext(Dispatchers.IO) {
                if (m.video) {
                    val dur = min(lugar.dur * maxVel + 0.2, max(0.3, m.duracaoS - m.inicioS))
                    val fps = if (dur > 6) 6.0 else 10.0
                    MidiaPrevia(quadrosVideo(ctx, m.uri, m.inicioS, dur, fps, 540), fps, true)
                } else MidiaPrevia(listOfNotNull(fotoPrevia(ctx, m.uri, 720)), 1.0, false)
            }
            previas[g] = mp
        }
    }

    fun receber(uris: List<Uri>) {
        if (uris.isEmpty()) return
        escopo.launch {
            val infos = withContext(Dispatchers.IO) {
                uris.map { u ->
                    val tipo = ctx.contentResolver.getType(u) ?: ""
                    val video = tipo.startsWith("video")
                    MidiaEscolhida(u, video, if (video) duracaoVideo(ctx, u) else 0.0)
                }
            }
            lugares.forEachIndexed { i, l ->
                val m = infos[i % infos.size]
                escolhidas[l.grupo] = m
                carregarPrevia(l.grupo, m)
            }
            etapa = "montar"
        }
    }

    val varias = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(max(2, lugares.size))) { receber(it) }
    val uma = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u ->
        val alvo = trocando
        if (u != null && alvo == null) receber(listOf(u))
        else if (u != null && alvo != null) {
            escopo.launch {
                val tipo = ctx.contentResolver.getType(u) ?: ""
                val video = tipo.startsWith("video")
                val m = MidiaEscolhida(u, video, if (video) withContext(Dispatchers.IO) { duracaoVideo(ctx, u) } else 0.0)
                escolhidas[alvo] = m
                carregarPrevia(alvo, m)
            }
        }
        trocando = null
    }
    val audio = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { u ->
        if (u != null) escopo.launch {
            val f = withContext(Dispatchers.IO) {
                try { File(ai.editando.app.Saidas.pasta(ctx), "musica_modelo").also { d -> ctx.contentResolver.openInputStream(u)?.use { i -> d.outputStream().use { i.copyTo(it) } } } } catch (_: Exception) { null }
            }
            if (f != null) som = SomModelo.Arquivo(f, tr("Música do celular"))
        }
    }

    fun pedirMidias() {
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
            etapa == "montar" -> etapa = "ver"
            else -> aoVoltar()
        }
    }

    val motorVer = remember(modelo, fontesProntas, idioma) { Motor(modelo, emptyMap(), idioma, 540, 540 * tamanhoModelo(modelo.formato, 1080).let { it.second } / tamanhoModelo(modelo.formato, 1080).first, CatalogoModelos::fonte) }
    val somPrevia: File? = when (val s = som) {
        SomModelo.Batida -> arquivoBatida
        is SomModelo.Arquivo -> s.arquivo
        SomModelo.Nenhum -> null
    }

    if (etapa == "ver") {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            PreviaModelo(motorVer, tocando, somPrevia, Modifier.align(Alignment.Center).fillMaxWidth()) { _, _ -> null }
            IconButton(onClick = aoVoltar, modifier = Modifier.statusBarsPadding().padding(6.dp)) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, tr("Voltar"), tint = Color.White)
            }
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Transparent, Color(0xDD000000), Color.Black)))
                    .navigationBarsPadding().padding(horizontal = 18.dp, vertical = 14.dp),
            ) {
                Text(modelo.nome.em(idioma), color = Color.White, fontSize = 22.sp, fontFamily = FonteTitulo, fontWeight = FontWeight.ExtraBold)
                if (modelo.descricao.pt.isNotBlank()) Text(modelo.descricao.em(idioma), color = Color(0xCCFFFFFF), fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Schedule, null, tint = Color.White, modifier = Modifier.size(15.dp))
                    Text(" " + segundosTexto(modelo.duracao), color = Color.White, fontSize = 13.sp)
                    Spacer(Modifier.width(14.dp))
                    Icon(Icons.Outlined.Movie, null, tint = Color.White, modifier = Modifier.size(15.dp))
                    Text(" " + tr("{0} mídias", lugares.size), color = Color.White, fontSize = 13.sp)
                    Spacer(Modifier.width(14.dp))
                    Icon(Icons.Outlined.MusicNote, null, tint = Color.White, modifier = Modifier.size(15.dp))
                    Text(" " + tr("Batida própria"), color = Color.White, fontSize = 13.sp)
                }
                modelo.dica?.let { Text("💡 " + it.em(idioma), color = Color(0xFFD7FF3A), fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp)) }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { pedirMidias() },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = p.destaque, contentColor = p.sobreDestaque),
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) { Text(tr("Usar modelo"), fontSize = 17.sp, fontWeight = FontWeight.Bold) }
                Text(
                    if (lugares.size == 1) tr("Escolha 1 foto ou vídeo") else tr("Escolha {0} fotos ou vídeos, na ordem em que vão aparecer", lugares.size),
                    color = Color(0x99FFFFFF), fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                )
            }
        }
        return
    }

    // ---------------------------------------------------------------- montar
    val motor = remember(modelo, valores.toMap(), fontesProntas, idioma) {
        Motor(modelo, valores.toMap(), idioma, 540, 540 * tamanhoModelo(modelo.formato, 1080).second / tamanhoModelo(modelo.formato, 1080).first, CatalogoModelos::fonte)
    }
    val baseSaida = when (prefs.texto("resolucao", "1080")) { "720" -> 720; "1440" -> 1440; else -> 1080 }
    fun exportar() {
        tocando = false
        exportador.iniciar(modelo, escolhidas.toMap(), valores.toMap(), som, idioma, baseSaida, CatalogoModelos::fonte)
    }
    semEspaco?.let { f -> AvisoEspaco(f, aoContinuar = { semEspaco = null; exportar() }, aoFechar = { semEspaco = null }) }
    Column(Modifier.fillMaxSize().background(p.fundo).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { etapa = "ver" }) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, tr("Voltar"), tint = p.texto) }
            Text(modelo.nome.em(idioma), color = p.texto, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.weight(1f))
            Button(
                onClick = {
                    // confere o espaço do celular antes de começar
                    val f = Saidas.faltaEspaco(ctx, modelo.duracao, if (baseSaida >= 1080) 12 else 7)
                    if (f != null) semEspaco = f else exportar()
                },
                enabled = escolhidas.size == lugares.size && exportador.estado !in setOf("preparando", "exportando", "salvando"),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = p.roxo, contentColor = Color.White),
                modifier = Modifier.padding(end = 8.dp),
            ) { Text(tr("Exportar"), fontWeight = FontWeight.SemiBold) }
        }
        // prévia fixa em cima
        val alturaTela = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp
        Box(Modifier.fillMaxWidth().heightIn(max = (alturaTela * 0.46f).dp).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.clip(RoundedCornerShape(12.dp)).toque { tocando = !tocando }) {
                PreviaModelo(motor, tocando && exportador.estado !in setOf("preparando", "exportando"), somPrevia) { i, tl ->
                    previas[modelo.cenas[i].grupoReal]?.em(tl, modelo.cenas[i].vel)
                }
                if (!tocando) Icon(Icons.Outlined.PlayArrow, tr("Tocar"), tint = Color.White, modifier = Modifier.align(Alignment.Center).size(56.dp).clip(CircleShape).background(Color(0x66000000)).padding(8.dp))
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            // progresso da exportação
            when (exportador.estado) {
                "preparando", "exportando", "salvando" -> CartaoExportando(exportador)
                "pronto" -> exportador.resultado?.let { r ->
                    Column(Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(16.dp)).background(p.verdeFundo).padding(14.dp)) {
                        Text(tr("Vídeo pronto! Está na galeria e no Histórico."), color = p.texto, fontWeight = FontWeight.Bold)
                        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { compartilharVideo(ctx, r.uri) }, colors = ButtonDefaults.buttonColors(containerColor = p.roxo)) {
                                Icon(Icons.Outlined.Share, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(tr("Compartilhar"))
                            }
                            TextButton(onClick = { assistirVideo(ctx, r.uri) }) { Text(tr("Assistir"), color = p.roxoTexto) }
                        }
                    }
                }
                "erro" -> Text(tr("Não deu para exportar: {0}", exportador.erro ?: ""), color = p.erroTexto, modifier = Modifier.padding(top = 12.dp))
            }

            Text(tr("Suas mídias"), color = p.texto, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp))
            Text(tr("Toque numa mídia para trocar."), color = p.textoSuave, fontSize = 13.sp)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                lugares.forEachIndexed { n, l ->
                    val pv = previas[l.grupo]
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(72.dp)) {
                        Box(
                            Modifier.size(72.dp, 96.dp).clip(RoundedCornerShape(10.dp)).background(p.superficie2)
                                .border(1.dp, p.borda, RoundedCornerShape(10.dp))
                                .toque { trocando = l.grupo; uma.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) },
                        ) {
                            pv?.quadros?.firstOrNull()?.let { Image(it.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                            Text("${n + 1}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(4.dp).clip(CircleShape).background(Color(0x88000000)).padding(horizontal = 6.dp, vertical = 1.dp))
                            Icon(Icons.Outlined.SwapHoriz, null, tint = Color.White, modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp).size(16.dp))
                        }
                        Text(String.format(Idioma.locale(), "%.1fs", l.dur), color = p.textoSuave, fontSize = 12.sp, modifier = Modifier.padding(top = 3.dp))
                    }
                }
            }
            // trecho dos vídeos longos
            lugares.forEachIndexed { n, l ->
                val m = escolhidas[l.grupo]
                if (m != null && m.video && m.duracaoS > l.dur + 1.0) {
                    val maximo = (m.duracaoS - l.dur).coerceAtLeast(0.1)
                    var v by remember(l.grupo, m.uri) { mutableStateOf(m.inicioS.toFloat()) }
                    Text(tr("Trecho do vídeo {0}: começa em {1}s", n + 1, String.format(Idioma.locale(), "%.1f", v)), color = p.texto, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                    Slider(
                        value = v, onValueChange = { v = it }, valueRange = 0f..maximo.toFloat(),
                        onValueChangeFinished = { val nm = m.copy(inicioS = v.toDouble()); escolhidas[l.grupo] = nm; carregarPrevia(l.grupo, nm) },
                        colors = SliderDefaults.colors(thumbColor = p.roxo, activeTrackColor = p.roxo),
                    )
                }
            }
            // textos
            if (modelo.campos.isNotEmpty()) {
                Text(tr("Textos"), color = p.texto, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
                modelo.campos.forEach { c ->
                    OutlinedTextField(
                        value = valores[c.id] ?: "",
                        onValueChange = { if (it.length <= c.max) valores[c.id] = it },
                        label = { Text(c.rotulo.em(idioma)) },
                        singleLine = c.max <= 60,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = p.texto, unfocusedTextColor = p.texto, focusedBorderColor = p.roxo, unfocusedBorderColor = p.borda, focusedLabelColor = p.roxoTexto, unfocusedLabelColor = p.textoSuave),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    )
                }
            }
            // música
            Text(tr("Música"), color = p.texto, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChipSom(tr("Batida do modelo"), som is SomModelo.Batida) { som = SomModelo.Batida }
                ChipSom(tr("Música do celular"), som is SomModelo.Arquivo) { audio.launch("audio/*") }
                ChipSom(tr("Sem música"), som is SomModelo.Nenhum) { som = SomModelo.Nenhum }
            }
            Text(
                tr("Dica: para usar o som da trend, exporte \"Sem música\" e escolha o som direto no TikTok ou no Reels na hora de postar."),
                color = p.textoSuave, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp, bottom = 24.dp),
            )
        }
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

@Suppress("unused") private val reservado = Icons.Outlined.Pause
