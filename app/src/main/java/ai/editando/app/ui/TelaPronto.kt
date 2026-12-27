package ai.editando.app.ui

import ai.editando.app.tr

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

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

/** O ícone do próprio aplicativo instalado no celular da pessoa. */
private fun iconeInstalado(ctx: Context, pacote: String): ImageBitmap? = try {
    val d = ctx.packageManager.getApplicationIcon(pacote)
    val b = Bitmap.createBitmap(144, 144, Bitmap.Config.ARGB_8888)
    d.setBounds(0, 0, 144, 144)
    d.draw(Canvas(b))
    b.asImageBitmap()
} catch (_: Exception) { null }

/**
 * Tela de vídeo pronto: o vídeo toca inteiro, no meio, e embaixo ficam os botões para postar (com a tela deitada, ao lado).
 * Tocar no vídeo esconde os botões, para assistir sem nada na frente.
 */
@Composable
fun TelaPronto(
    video: VideoSalvo,
    naGaleria: Boolean = true,
    aoArrumarLegenda: (() -> Unit)? = null,
    aoOutro: () -> Unit,
    aoFechar: () -> Unit,
) {
    // Em alguns celulares e tablets a janela do aviso não sabe onde ficam os botões do Android e o último botão
    // ficava cortado: mede aqui fora também e usa a maior medida.
    val dens = LocalDensity.current
    val embaixoFora = WindowInsets.navigationBars.getBottom(dens)
    val emCimaFora = WindowInsets.statusBars.getTop(dens)
    Dialog(onDismissRequest = aoFechar, properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false, decorFitsSystemWindows = false)) {
        val janela = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect { janela?.setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.MATCH_PARENT) }
        val embaixo = with(dens) { maxOf(embaixoFora, WindowInsets.navigationBars.getBottom(dens)).toDp() }
        val emCima = with(dens) { maxOf(emCimaFora, WindowInsets.statusBars.getTop(dens)).toDp() }
        var limpo by remember { mutableStateOf(false) }
        var mudo by remember { mutableStateOf(false) }
        BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFF0B0A0F))) {
            FundoSuave(video.uri)
            val alto = maxHeight
            if (maxWidth > maxHeight && maxWidth >= 560.dp) {
                // deitado: o vídeo inteiro de um lado e os botões do outro, sem um tampar o outro
                Row(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).fillMaxHeight().padding(top = emCima + 24.dp, bottom = embaixo + 24.dp, start = 24.dp, end = 12.dp), contentAlignment = Alignment.Center) {
                        VideoInteiro(video, mudo, 20.dp)
                    }
                    Box(Modifier.width(380.dp).fillMaxHeight().padding(top = emCima + 48.dp), contentAlignment = Alignment.Center) {
                        Botoes(video, naGaleria, aoArrumarLegenda, aoOutro, apertado = alto < 480.dp, Modifier.padding(start = 12.dp, end = 24.dp, bottom = embaixo + 16.dp))
                    }
                }
                BarraDeCima(mudo, emCima, aoFechar) { mudo = !mudo }
            } else Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                // em pé: em cima o vídeo inteiro, no meio, no tamanho certo; embaixo os botões, sem tampar o vídeo
                if (!limpo) BarraDeCima(mudo, emCima, aoFechar) { mudo = !mudo }
                Box(
                    Modifier.weight(1f).fillMaxWidth()
                        .padding(horizontal = if (limpo) 0.dp else 28.dp, vertical = if (limpo) 0.dp else 6.dp)
                        .pointerInput(Unit) { detectTapGestures { limpo = !limpo } },
                    contentAlignment = Alignment.Center,
                ) { VideoInteiro(video, mudo, if (limpo) 0.dp else 20.dp) }
                if (!limpo) Botoes(
                    video, naGaleria, aoArrumarLegenda, aoOutro, apertado = alto < 720.dp,
                    Modifier.padding(start = 20.dp, end = 20.dp, top = if (alto < 720.dp) 8.dp else 16.dp, bottom = embaixo + 16.dp),
                )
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

@Composable
private fun BarraDeCima(mudo: Boolean, emCima: androidx.compose.ui.unit.Dp, aoFechar: () -> Unit, aoMudo: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0x99000000), Color.Transparent)))
            .padding(start = 8.dp, end = 8.dp, top = emCima + 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = aoFechar) { Icon(Icons.Outlined.Close, tr("Fechar"), tint = Color.White) }
        Spacer(Modifier.weight(1f))
        IconButton(onClick = aoMudo) {
            Icon(if (mudo) Icons.AutoMirrored.Outlined.VolumeOff else Icons.AutoMirrored.Outlined.VolumeUp, if (mudo) tr("Ligar o som") else tr("Tirar o som"), tint = Color.White)
        }
    }
}

/** O aviso de pronto e os botões. No tablet não passa da largura de um celular; em tela baixa, rola em vez de cortar. */
@Composable
private fun Botoes(video: VideoSalvo, naGaleria: Boolean, aoArrumarLegenda: (() -> Unit)?, aoOutro: () -> Unit, apertado: Boolean, modifier: Modifier) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    Column(Modifier.verticalScroll(rememberScrollState()).then(modifier).widthIn(max = 440.dp).fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.CheckCircle, null, tint = p.destaque, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(10.dp))
            Text(tr("Vídeo pronto"), color = Color.White, fontSize = if (apertado) 21.sp else 24.sp, fontFamily = FonteTitulo, fontWeight = FontWeight.ExtraBold)
        }
        Text(
            if (naGaleria) tr("Já está salvo na sua galeria.") else tr("Já está salvo no Histórico do app."),
            color = Color(0xCCFFFFFF), fontSize = 14.sp, modifier = Modifier.padding(top = 2.dp),
        )
        Row(Modifier.fillMaxWidth().padding(top = if (apertado) 12.dp else 18.dp)) {
            Rede.entries.forEach { r ->
                val icone = remember(r) { r.instalado(ctx)?.let { iconeInstalado(ctx, it) } }
                BotaoRede(r.nome, icone, Modifier.weight(1f)) { postar(ctx, r, video.uri) }
            }
            BotaoRede(tr("Mais"), null, Modifier.weight(1f)) { compartilharVideo(ctx, video.uri) }
        }
        Spacer(Modifier.height(if (apertado) 12.dp else 18.dp))
        Button(
            onClick = aoOutro,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = p.destaque, contentColor = p.sobreDestaque),
            modifier = Modifier.fillMaxWidth().height(if (apertado) 46.dp else 50.dp),
        ) { Text(tr("Fazer outro vídeo"), fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BotaoVidro(tr("Abrir na galeria"), Modifier.weight(1f)) { assistirVideo(ctx, video.uri) }
            if (aoArrumarLegenda != null) BotaoVidro(tr("Arrumar a legenda"), Modifier.weight(1f), aoArrumarLegenda)
        }
    }
}

@Composable
private fun BotaoRede(nome: String, icone: ImageBitmap?, modifier: Modifier, aoClicar: () -> Unit) {
    Column(modifier.toque { aoClicar() }, horizontalAlignment = Alignment.CenterHorizontally) {
        if (icone != null) Image(icone, null, modifier = Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)))
        else Box(Modifier.size(52.dp).clip(CircleShape).background(Color(0x33FFFFFF)), contentAlignment = Alignment.Center) {
            Icon(if (nome == tr("Mais")) Icons.Outlined.Share else Icons.Outlined.Movie, null, tint = Color.White, modifier = Modifier.size(24.dp))
        }
        Text(nome, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, modifier = Modifier.padding(top = 7.dp))
    }
}

@Composable
private fun BotaoVidro(texto: String, modifier: Modifier, aoClicar: () -> Unit) {
    Text(
        texto, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 1,
        modifier = modifier.clip(RoundedCornerShape(14.dp)).background(Color(0x26FFFFFF)).border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(14.dp))
            .toque { aoClicar() }.padding(vertical = 13.dp, horizontal = 6.dp),
    )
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
