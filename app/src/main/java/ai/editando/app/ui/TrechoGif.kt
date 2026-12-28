package ai.editando.app.ui

import ai.editando.app.tr

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.widget.VideoView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

/** 0:05,2 (minutos:segundos,décimo). */
fun tempoDecimo(s: Double): String {
    val d = (s.coerceAtLeast(0.0) * 10).roundToInt()
    val m = d / 600
    val seg = (d % 600) / 10
    val dec = d % 10
    return "%d:%02d,%d".format(m, seg, dec)
}

private const val MINIMO_S = 0.5

/**
 * Escolher o trecho do GIF com o vídeo aberto: o vídeo toca o trecho em loop
 * (sem som) e, embaixo, uma linha do tempo com miniaturas e duas alças
 * (começo e fim). Arrastando uma alça, o vídeo mostra aquele exato momento.
 * Arrastando o meio, o trecho inteiro anda sem mudar de tamanho.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EscolherTrecho(
    uri: Uri,
    duracaoS: Double,
    inicio: Double,
    fim: Double,
    maximoS: Double,
    habilitado: Boolean,
    /** Na tela do GIF o botão fica preso embaixo: o vídeo cede mais altura. */
    telaGif: Boolean = false,
    aoMudar: (Double, Double) -> Unit,
) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    val densidade = LocalDensity.current
    // em tela baixa o vídeo encolhe, para a linha do tempo e o ajuste fino caberem acima do botão
    val baixa = LocalConfiguration.current.screenHeightDp < 700
    val alturaVideo = if (telaGif) {
        // conta também o "Role para ver mais" e o que os textos crescem com a letra grande
        val letraGrande = ((densidade.fontScale - 1f).coerceAtLeast(0f) * 200).toInt()
        (LocalConfiguration.current.screenHeightDp - (if (baixa) 545 else 590) - letraGrande).coerceIn(96, 300).dp
    } else (LocalConfiguration.current.screenHeightDp - if (baixa) 525 else 460).coerceIn(110, 300).dp
    var video by remember { mutableStateOf<VideoView?>(null) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var tocando by remember { mutableStateOf(true) }
    var arrastando by remember { mutableStateOf(false) }
    var posicao by remember { mutableDoubleStateOf(inicio) }
    var miniaturas by remember(uri) { mutableStateOf<List<Bitmap>>(emptyList()) }
    var alvoFino by remember { mutableStateOf("inicio") }
    val ini by rememberUpdatedState(inicio)
    val fi by rememberUpdatedState(fim)

    fun irPara(s: Double) {
        val ms = (s * 1000).toLong().coerceAtLeast(0)
        val mp = player
        try {
            if (mp != null && Build.VERSION.SDK_INT >= 26) mp.seekTo(ms, MediaPlayer.SEEK_CLOSEST)
            else video?.seekTo(ms.toInt())
        } catch (_: Exception) {
        }
        posicao = s
    }

    fun tocar() {
        irPara(ini)
        try { video?.start() } catch (_: Exception) {}
        tocando = true
    }

    fun pausar() {
        try { video?.pause() } catch (_: Exception) {}
        tocando = false
    }

    // Miniaturas da linha do tempo
    LaunchedEffect(uri) {
        miniaturas = withContext(Dispatchers.IO) {
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(ctx, uri)
                (0 until 8).mapNotNull { k ->
                    val t = ((duracaoS * (k + 0.5) / 8) * 1_000_000).toLong()
                    val b = if (Build.VERSION.SDK_INT >= 27) r.getScaledFrameAtTime(t, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 96, 160)
                    else r.getFrameAtTime(t, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    b?.let { if (it.width > 120) Bitmap.createScaledBitmap(it, 96, (it.height * 96 / it.width).coerceAtLeast(1), true) else it }
                }
            } catch (_: Exception) {
                emptyList()
            } finally {
                r.release()
            }
        }
    }

    // Repete o trecho: chegou no fim, volta para o começo.
    LaunchedEffect(tocando, arrastando, player) {
        while (tocando && !arrastando) {
            val v = video
            if (v != null && player != null) {
                val pos = v.currentPosition / 1000.0
                if (pos >= fi - 0.03 || pos < ini - 0.25) irPara(ini) else posicao = pos
            }
            delay(33)
        }
    }

    DisposableEffect(uri) {
        onDispose {
            try { video?.stopPlayback() } catch (_: Exception) {}
            player = null
            video = null
        }
    }

    Column(Modifier.fillMaxWidth()) {
        // --- vídeo
        Box(
            Modifier
                .fillMaxWidth()
                .height(alturaVideo)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            AndroidView(
                factory = { c ->
                    VideoView(c).apply {
                        setOnPreparedListener { mp ->
                            mp.setVolume(0f, 0f)
                            mp.isLooping = false
                            player = mp
                            irPara(ini)
                            if (tocando) start()
                        }
                        setOnErrorListener { _, _, _ -> true }
                        setVideoURI(uri)
                        video = this
                    }
                },
                modifier = Modifier.align(Alignment.Center),
            )
            // camada por cima do vídeo: toque para pausar / tocar
            Box(Modifier.fillMaxSize().clickable { if (tocando) pausar() else tocar() })
            if (!tocando) {
                Box(
                    Modifier.size(64.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = tr("Tocar o trecho"), tint = Color.White, modifier = Modifier.size(38.dp))
                }
            }
            Text(
                tempoDecimo(posicao),
                color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }

        Spacer(Modifier.height(if (baixa) 8.dp else 14.dp))

        // --- linha do tempo
        BoxWithConstraints(Modifier.fillMaxWidth().height(if (baixa) 52.dp else 64.dp)) {
            val larguraPx = with(densidade) { maxWidth.toPx() }
            val alcaPx = with(densidade) { 16.dp.toPx() }
            val util = (larguraPx - 2 * alcaPx).coerceAtLeast(1f)
            fun xDe(s: Double) = (alcaPx + (s / duracaoS).toFloat() * util)
            fun sDe(x: Float) = ((x - alcaPx) / util * duracaoS).coerceIn(0.0, duracaoS)
            var modo by remember { mutableStateOf("") }   // inicio, fim, trecho
            var ancora by remember { mutableDoubleStateOf(0.0) }

            Box(
                Modifier
                    .fillMaxSize()
                    .pointerInput(habilitado, duracaoS, maximoS, larguraPx) {
                        if (!habilitado) return@pointerInput
                        detectHorizontalDragGestures(
                            onDragStart = { o ->
                                val xi = xDe(ini); val xf = xDe(fi)
                                modo = when {
                                    abs(o.x - xi) <= alcaPx * 1.6f && abs(o.x - xi) <= abs(o.x - xf) -> "inicio"
                                    abs(o.x - xf) <= alcaPx * 1.6f -> "fim"
                                    o.x in xi..xf -> "trecho"
                                    o.x < xi -> "inicio"
                                    else -> "fim"
                                }
                                if (modo != "trecho") alvoFino = modo
                                ancora = sDe(o.x) - ini
                                arrastando = true
                                pausar()
                            },
                            onDragEnd = { arrastando = false; modo = ""; tocar() },
                            onDragCancel = { arrastando = false; modo = ""; tocar() },
                        ) { mudanca, _ ->
                            val s = sDe(mudanca.position.x)
                            when (modo) {
                                "inicio" -> {
                                    val n = s.coerceIn(maxOf(0.0, fi - maximoS), fi - MINIMO_S)
                                    aoMudar(n, fi); irPara(n)
                                }
                                "fim" -> {
                                    val n = s.coerceIn(ini + MINIMO_S, minOf(duracaoS, ini + maximoS))
                                    aoMudar(ini, n); irPara(n)
                                }
                                "trecho" -> {
                                    val tam = fi - ini
                                    val n = (s - ancora).coerceIn(0.0, duracaoS - tam)
                                    aoMudar(n, n + tam); irPara(n)
                                }
                            }
                        }
                    },
            ) {
                // miniaturas
                Row(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(p.borda),
                ) {
                    miniaturas.forEach { b ->
                        Image(
                            b.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
                val xi = xDe(inicio); val xf = xDe(fim)
                val xiDp = with(densidade) { xi.toDp() }; val xfDp = with(densidade) { xf.toDp() }
                val fimDp = with(densidade) { (larguraPx - alcaPx).toDp() }
                // fora do trecho fica escuro
                Box(Modifier.offset(x = 16.dp).padding(vertical = 6.dp).width((xiDp - 16.dp).coerceAtLeast(0.dp)).fillMaxHeight()
                    .background(Color.Black.copy(alpha = 0.55f)))
                Box(Modifier.offset(x = xfDp).padding(vertical = 6.dp).width((fimDp - xfDp).coerceAtLeast(0.dp)).fillMaxHeight()
                    .background(Color.Black.copy(alpha = 0.55f)))
                // moldura do trecho
                Box(
                    Modifier.offset(x = xiDp).width((xfDp - xiDp).coerceAtLeast(2.dp)).fillMaxHeight()
                        .border(3.dp, p.roxo, RoundedCornerShape(6.dp)),
                )
                // alças
                listOf(xiDp - 16.dp to "inicio", xfDp to "fim").forEach { (x, nome) ->
                    Box(
                        Modifier.offset(x = x).width(16.dp).fillMaxHeight()
                            .clip(if (nome == "inicio") RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp) else RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                            .background(p.roxo),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(Modifier.width(3.dp).height(22.dp).clip(RoundedCornerShape(2.dp)).background(p.sobreRoxo))
                    }
                }
                // onde o vídeo está
                if (posicao in inicio..fim) {
                    val xp = with(densidade) { xDe(posicao).toDp() }
                    Box(Modifier.offset(x = xp - 1.5.dp).padding(vertical = 2.dp).width(3.dp).fillMaxHeight()
                        .clip(RoundedCornerShape(2.dp)).background(Color.White))
                }
            }
        }

        // --- tempos
        Row(Modifier.fillMaxWidth().padding(top = if (baixa) 4.dp else 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            ColunaTempo(tr("Começa"), tempoDecimo(inicio))
            ColunaTempo(tr("Duração"), "%.1f s".format(fim - inicio).replace('.', ','), destaque = true)
            ColunaTempo(tr("Termina"), tempoDecimo(fim))
        }

        // --- ajuste fino (0,1 s)
        Text(tr("Ajuste fino"), color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = if (baixa) 6.dp else 14.dp))
        // o que não couber na linha (letra grande, tela estreita) desce inteiro para a de baixo
        FlowRow(
            Modifier.fillMaxWidth().padding(top = if (baixa) 2.dp else 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // a largura é a das duas pílulas, para nenhuma sair cortada
            Box(Modifier.align(Alignment.CenterVertically).padding(end = 8.dp).width(IntrinsicSize.Max)) {
                Pilulas(listOf("inicio" to tr("Começo"), "fim" to tr("Fim")), alvoFino) { alvoFino = it }
            }
            Row(Modifier.align(Alignment.CenterVertically).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(-0.1 to "−0,1 s", 0.1 to "+0,1 s").forEach { (passo, rotulo) ->
                    Text(
                        rotulo, color = p.texto, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(p.fundo)
                            .border(1.dp, p.borda, RoundedCornerShape(50))
                            .clickable(enabled = habilitado) {
                                if (alvoFino == "inicio") {
                                    val n = (inicio + passo).coerceIn(maxOf(0.0, fim - maximoS), fim - MINIMO_S)
                                    aoMudar(n, fim); pausar(); irPara(n)
                                } else {
                                    val n = (fim + passo).coerceIn(inicio + MINIMO_S, minOf(duracaoS, inicio + maximoS))
                                    aoMudar(inicio, n); pausar(); irPara(n)
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
        }
        Text(
            tr("Arraste as bordas roxas para marcar o começo e o fim. Arraste o meio para mudar o trecho de lugar. ") +
                tr("Toque no vídeo para pausar. Máximo de {0} segundos.", maximoS.toInt()),
            color = p.textoSuave, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun ColunaTempo(rotulo: String, valor: String, destaque: Boolean = false) {
    val p = LocalPaleta.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(rotulo, color = p.textoSuave, fontSize = 12.sp)
        Text(valor, color = if (destaque) p.roxoTexto else p.texto, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    }
}
