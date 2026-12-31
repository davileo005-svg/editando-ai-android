package ai.editando.app.ui

import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import ai.editando.app.tr

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.text.style.TextAlign

private val TINTA = Color(0xFF1F2123)

/** Redes para postar direto. O TikTok tem dois nomes de pacote, conforme a região. */
private enum class Rede(val nome: String, val pacotes: List<String>) {
    TikTok("TikTok", listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill")),
    Instagram("Instagram", listOf("com.instagram.android")),
    WhatsApp("WhatsApp", listOf("com.whatsapp", "com.whatsapp.w4b"));

    fun instalado(ctx: Context): String? = pacotes.firstOrNull { pc ->
        try { ctx.packageManager.getPackageInfo(pc, 0); true } catch (_: Exception) { false }
    }
}

/** Abre o aplicativo já com o vídeo dentro. Se não estiver instalado, abre a página dele na Play Store. */
private fun postar(ctx: Context, rede: Rede, uri: String) {
    val pc = rede.instalado(ctx)
    val abrir = if (pc != null) {
        Intent(Intent.ACTION_SEND).setType("video/mp4").setPackage(pc)
            .putExtra(Intent.EXTRA_STREAM, Uri.parse(uri))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    } else {
        Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=" + rede.pacotes.first()))
    }
    try {
        ctx.startActivity(abrir)
    } catch (_: Exception) {
        compartilharVideo(ctx, uri)      // o aplicativo não aceitou: mostra todas as opções do celular
    }
}

/**
 * Tela de vídeo pronto: o vídeo toca inteiro em cima e embaixo, no painel lilás, ficam os botões para postar (com a tela
 * deitada, ao lado). Tocar no vídeo esconde os botões, para assistir sem nada na frente.
 */
@Composable
fun TelaPronto(
    video: VideoSalvo,
    naGaleria: Boolean = true,
    aoArrumarLegenda: (() -> Unit)? = null,
    aoOutro: () -> Unit,
    aoFechar: () -> Unit,
) {
    TelaPorCima {
        ComPaleta(PaletaEdicao) {
            BarrasClaras()
            BackHandler(onBack = aoFechar)
            var limpo by remember { mutableStateOf(false) }
            var mudo by remember { mutableStateOf(false) }
            var analisando by remember { mutableStateOf(false) }
            if (analisando) {
                // o vídeo sai da tela e solta o leitor do celular: quem assiste agora é o app
                TelaAnalise(video, aoArrumar = if (aoArrumarLegenda == null) null else aoFechar) { analisando = false }
                return@ComPaleta
            }
            BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFF17181A))) {
                FundoSuave(video.uri)
                val alto = maxHeight
                if (maxWidth > maxHeight && maxWidth >= 560.dp) {
                    // deitado: o vídeo inteiro de um lado e os botões do outro, sem um tampar o outro
                    Row(Modifier.fillMaxSize()) {
                        Box(Modifier.weight(1f).fillMaxHeight()) {
                            Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp), contentAlignment = Alignment.Center) {
                                VideoInteiro(video, mudo, 16.dp)
                            }
                            BotoesDeCima(mudo, aoFechar) { mudo = !mudo }
                        }
                        Painel(video, naGaleria, aoArrumarLegenda, aoOutro, { analisando = true }, Modifier.width(360.dp).fillMaxHeight())
                    }
                } else Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    // fechar e som têm a própria linha: não tampam o vídeo
                    if (!limpo) BotoesDeCima(mudo, aoFechar) { mudo = !mudo }
                    Box(
                        Modifier.weight(1f).fillMaxWidth()
                            .then(if (limpo) Modifier else Modifier.padding(start = 28.dp, end = 28.dp, bottom = 8.dp))
                            .pointerInput(Unit) { detectTapGestures { limpo = !limpo } },
                        contentAlignment = Alignment.Center,
                    ) { VideoInteiro(video, mudo, if (limpo) 0.dp else 12.dp) }
                    if (!limpo) Painel(
                        video, naGaleria, aoArrumarLegenda, aoOutro, { analisando = true },
                        // em tela baixa o painel rola, para o vídeo não sumir
                        Modifier.fillMaxWidth().heightIn(max = alto * 0.62f).clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
                    )
                }
                PapelPicado(video.uri)
            }
        }
    }
}

/** Largura dividida pela altura do vídeo pronto, já virado do lado certo. */
private fun proporcaoDe(ctx: Context, uri: String): Float? {
    val r = android.media.MediaMetadataRetriever()
    return try {
        r.setDataSource(ctx, Uri.parse(uri))
        val w = r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toFloatOrNull() ?: return null
        val h = r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toFloatOrNull() ?: return null
        val g = r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
        if (w < 2f || h < 2f) null else if (g % 180 == 0) w / h else h / w
    } catch (_: Exception) {
        null
    } finally {
        try { r.release() } catch (_: Exception) {}
    }
}

/** O vídeo inteiro, centralizado: a caixa dele já nasce com a proporção do vídeo, então não tem como esticar nem cortar. */
@Composable
private fun VideoInteiro(video: VideoSalvo, mudo: Boolean, canto: androidx.compose.ui.unit.Dp) {
    val ctx = LocalContext.current
    val prop = remember(video.uri) { proporcaoDe(ctx, video.uri) ?: proporcao(video.formato) }
    Box(Modifier.aspectRatio(prop).clip(RoundedCornerShape(canto)).background(Color.Black)) { VideoNoFundo(video.uri, mudo, Modifier.fillMaxSize()) }
}

/** Um quadro do vídeo, bem borrado e escuro, só para dar cor ao fundo. */
@Composable
private fun FundoSuave(uri: String) {
    val ctx = LocalContext.current
    val b by androidx.compose.runtime.produceState<ImageBitmap?>(null, uri) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val r = android.media.MediaMetadataRetriever()
            try {
                r.setDataSource(ctx, Uri.parse(uri))
                r.getFrameAtTime(1_000_000)?.let { q -> Bitmap.createScaledBitmap(Bitmap.createScaledBitmap(q, 48, 48, true), 10, 10, true).asImageBitmap() }
            } catch (_: Exception) {
                null
            } finally {
                try { r.release() } catch (_: Exception) {}
            }
        }
    }
    b?.let {
        Image(it, null, contentScale = androidx.compose.ui.layout.ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Color(0xC20B0A0F)))
    }
}

/** Fechar e som. */
@Composable
private fun BotoesDeCima(mudo: Boolean, aoFechar: () -> Unit, aoMudo: () -> Unit) {
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp)) {
        val bola = Modifier.size(48.dp).clip(CircleShape).background(Color(0xCC1F2123))
        IconButton(onClick = aoFechar, modifier = bola) { Icon(Icons.Outlined.Close, tr("Fechar"), tint = Color.White) }
        Spacer(Modifier.weight(1f))
        IconButton(onClick = aoMudo, modifier = bola) {
            Icon(if (mudo) Icons.AutoMirrored.Outlined.VolumeOff else Icons.AutoMirrored.Outlined.VolumeUp, if (mudo) tr("Ligar o som") else tr("Tirar o som"), tint = Color.White)
        }
    }
}

/** O aviso de pronto e os botões. Rola quando não cabe (letra grande, tela baixa). */
@Composable
private fun Painel(video: VideoSalvo, naGaleria: Boolean, aoArrumarLegenda: (() -> Unit)?, aoOutro: () -> Unit, aoAnalisar: () -> Unit, modifier: Modifier) {
    val ctx = LocalContext.current
    Box(modifier.background(LilasMarca), contentAlignment = Alignment.Center) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 6.dp).widthIn(max = 440.dp).fillMaxWidth(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr("Tá pronto."), color = TINTA, fontSize = 34.sp, lineHeight = 36.sp, fontFamily = FonteTitulo, fontWeight = FontWeight.ExtraBold)
                CertoDesenhado()
            }
            Text(
                if (naGaleria) tr("Já está salvo na sua galeria.") else tr("Já está salvo em Meus vídeos, no app."),
                color = TINTA, fontSize = 15.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 2.dp, bottom = 14.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BotaoEdicao(tr("Postar no TikTok"), TINTA, Color.White, null, Modifier.weight(1f).heightIn(min = 56.dp)) { postar(ctx, Rede.TikTok, video.uri) }
                BotaoEdicao(tr("No Instagram"), TINTA, Color.White, null, Modifier.weight(1f).heightIn(min = 56.dp)) { postar(ctx, Rede.Instagram, video.uri) }
            }
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BotaoEdicao(tr("No WhatsApp"), Color.Transparent, TINTA, TINTA, Modifier.weight(1f).heightIn(min = 48.dp)) { postar(ctx, Rede.WhatsApp, video.uri) }
                BotaoEdicao(tr("Outros apps"), Color.Transparent, TINTA, TINTA, Modifier.weight(1f).heightIn(min = 48.dp)) { compartilharVideo(ctx, video.uri) }
            }
            // antes de postar: o app assiste o vídeo inteiro e diz o que viu
            BotaoEdicao(tr("Análise de viral"), Color.White, TINTA, null, Modifier.fillMaxWidth().padding(top = 10.dp).heightIn(min = 52.dp), aoClicar = aoAnalisar)
            // dois por linha e o terceiro embaixo: com três colunas os nomes quebravam
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Atalho(tr("Fazer outro vídeo"), Modifier.weight(1f), aoOutro)
                Atalho(tr("Abrir na galeria"), Modifier.weight(1f)) { assistirVideo(ctx, video.uri) }
            }
            if (aoArrumarLegenda != null) Atalho(tr("Arrumar a legenda"), Modifier.fillMaxWidth(), aoArrumarLegenda)
        }
    }
}

/** O "certo" que se desenha quando o vídeo fica pronto: primeiro o círculo aparece, depois o traço. */
@Composable
private fun CertoDesenhado() {
    val desenho = remember { Animatable(0f) }
    LaunchedEffect(Unit) { desenho.animateTo(1f, tween(700, delayMillis = 250)) }
    Canvas(Modifier.size(30.dp)) {
        val t = desenho.value
        drawCircle(TINTA, radius = size.minDimension / 2 * (t * 2.5f).coerceAtMost(1f))
        val a = Offset(size.width * 0.27f, size.height * 0.53f)
        val b = Offset(size.width * 0.43f, size.height * 0.68f)
        val c = Offset(size.width * 0.74f, size.height * 0.36f)
        val traco = 3.dp.toPx()
        val p1 = ((t - 0.4f) / 0.25f).coerceIn(0f, 1f)
        val p2 = ((t - 0.65f) / 0.35f).coerceIn(0f, 1f)
        if (p1 > 0f) drawLine(Color.White, a, a + (b - a) * p1, traco, StrokeCap.Round)
        if (p2 > 0f) drawLine(Color.White, b, b + (c - b) * p2, traco, StrokeCap.Round)
    }
}

@Composable
private fun Atalho(texto: String, modifier: Modifier, aoClicar: () -> Unit) {
    Box(modifier.heightIn(min = 48.dp).clickable(role = Role.Button, onClick = aoClicar), contentAlignment = Alignment.Center) {
        Text(texto, color = TINTA, fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, textDecoration = TextDecoration.Underline)
    }
}

/** Toca o vídeo sem parar, ocupando toda a caixa em que está. */
@Composable
private fun VideoNoFundo(uri: String, mudo: Boolean, modifier: Modifier) {
    val ctx = LocalContext.current
    val dono = LocalLifecycleOwner.current
    val tocador = remember(uri) { TocadorDeFundo(ctx.applicationContext, uri) }
    DisposableEffect(tocador, dono) {
        // sai para o TikTok ou para o Instagram: pausa; volta: continua
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_PAUSE) tocador.pausar() else if (e == Lifecycle.Event.ON_RESUME) tocador.continuar()
        }
        dono.lifecycle.addObserver(obs)
        onDispose { dono.lifecycle.removeObserver(obs); tocador.soltar() }
    }
    AndroidView(
        factory = { c -> TextureView(c).also { it.surfaceTextureListener = tocador } },
        update = { tocador.som(!mudo) },
        modifier = modifier,
    )
}

private class TocadorDeFundo(private val ctx: Context, private val uri: String) : TextureView.SurfaceTextureListener {
    private var player: MediaPlayer? = null
    private var pronto = false
    private var comSom = true
    private var naFrente = true

    private var textura: SurfaceTexture? = null

    override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) { textura = st; abrir() }

    private fun abrir() {
        val st = textura ?: return
        soltar()
        try {
            player = MediaPlayer().apply {
                setDataSource(ctx, Uri.parse(uri))
                setSurface(Surface(st))
                isLooping = true
                setOnPreparedListener {
                    pronto = true
                    som(comSom)
                    if (naFrente) it.start()
                }
                // o leitor de vídeo caiu (tela apagada, outro aplicativo): abre de novo quando a pessoa voltar
                setOnErrorListener { _, _, _ -> soltar(); true }
                prepareAsync()
            }
        } catch (_: Exception) {
            soltar()
        }
    }

    override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {}
    override fun onSurfaceTextureUpdated(st: SurfaceTexture) {}
    override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean { soltar(); textura = null; return true }

    fun som(ligado: Boolean) {
        comSom = ligado
        val v = if (ligado) 1f else 0f
        try { player?.setVolume(v, v) } catch (_: Exception) {}
    }

    fun pausar() { naFrente = false; if (pronto) try { player?.pause() } catch (_: Exception) {} }
    fun continuar() { naFrente = true; if (player == null) abrir() else if (pronto) try { player?.start() } catch (_: Exception) {} }
    fun soltar() { pronto = false; try { player?.release() } catch (_: Exception) {}; player = null }
}
