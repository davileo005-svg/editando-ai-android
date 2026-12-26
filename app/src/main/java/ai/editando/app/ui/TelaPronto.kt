package ai.editando.app.ui

import ai.editando.app.tr

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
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
 * Tela de vídeo pronto: o vídeo toca no fundo, em tela cheia, e embaixo ficam os botões para postar (com a tela deitada, ao lado).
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
        BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
            val alto = maxHeight
            if (maxWidth > maxHeight && maxWidth >= 560.dp) {
                // deitado: o vídeo inteiro de um lado e os botões do outro, sem um tampar o outro
                Row(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).fillMaxHeight()) { VideoNoFundo(video.uri, mudo, Modifier.fillMaxSize()) }
                    Box(Modifier.width(380.dp).fillMaxHeight().padding(top = emCima + 48.dp), contentAlignment = Alignment.Center) {
                        Botoes(video, naGaleria, aoArrumarLegenda, aoOutro, apertado = alto < 480.dp, Modifier.padding(start = 12.dp, end = 24.dp, bottom = embaixo + 16.dp))
                    }
                }
                BarraDeCima(mudo, emCima, aoFechar) { mudo = !mudo }
            } else {
                VideoNoFundo(video.uri, mudo, Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { limpo = !limpo } })
                AnimatedVisibility(visible = !limpo, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.BottomCenter)) {
                    Box(
                        Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xB3000000), Color(0xF2000000)))),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Botoes(
                            video, naGaleria, aoArrumarLegenda, aoOutro, apertado = alto < 640.dp,
                            Modifier.padding(start = 20.dp, end = 20.dp, top = if (alto < 640.dp) 40.dp else 72.dp, bottom = embaixo + 16.dp),
                        )
                    }
                }
                AnimatedVisibility(visible = !limpo, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.TopCenter)) {
                    BarraDeCima(mudo, emCima, aoFechar) { mudo = !mudo }
                }
            }
        }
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

/** Toca o vídeo sem parar. No celular o vídeo em pé cobre a tela; quando cobrir cortaria demais (tablet, vídeo quadrado), aparece inteiro. */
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
        factory = { c -> TextureView(c).also { it.surfaceTextureListener = tocador; tocador.tela = it } },
        update = { tocador.som(!mudo) },
        modifier = modifier,
    )
}

private class TocadorDeFundo(private val ctx: Context, private val uri: String) : TextureView.SurfaceTextureListener {
    var tela: TextureView? = null
    private var player: MediaPlayer? = null
    private var pronto = false
    private var comSom = true
    private var naFrente = true

    override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) {
        soltar()
        try {
            player = MediaPlayer().apply {
                setDataSource(ctx, Uri.parse(uri))
                setSurface(Surface(st))
                isLooping = true
                setOnVideoSizeChangedListener { _, _, _ -> ajustar() }
                setOnPreparedListener {
                    pronto = true
                    som(comSom)
                    ajustar()
                    if (naFrente) it.start()
                }
                setOnErrorListener { _, _, _ -> true }
                prepareAsync()
            }
        } catch (_: Exception) {
            soltar()
        }
    }

    override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) = ajustar()
    override fun onSurfaceTextureUpdated(st: SurfaceTexture) {}
    override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean { soltar(); return true }

    /** A TextureView estica o vídeo para o tamanho dela; aqui volta para a proporção certa. */
    private fun ajustar() {
        val t = tela ?: return
        val pl = player ?: return
        val vw = try { pl.videoWidth.toFloat() } catch (_: Exception) { return }
        val vh = try { pl.videoHeight.toFloat() } catch (_: Exception) { return }
        if (vw <= 0f || vh <= 0f || t.width == 0 || t.height == 0) return
        val tela = t.width.toFloat() / t.height
        val sobra = tela / (vw / vh) // menor que 1: tela mais fina que o vídeo; maior: mais larga
        val e = if (vw < vh && sobra > 0.70f && sobra < 1.14f) maxOf(t.width / vw, t.height / vh) else minOf(t.width / vw, t.height / vh)
        t.setTransform(Matrix().apply { setScale(vw * e / t.width, vh * e / t.height, t.width / 2f, t.height / 2f) })
        t.invalidate()
    }

    fun som(ligado: Boolean) {
        comSom = ligado
        val v = if (ligado) 1f else 0f
        try { player?.setVolume(v, v) } catch (_: Exception) {}
    }

    fun pausar() { naFrente = false; if (pronto) try { player?.pause() } catch (_: Exception) {} }
    fun continuar() { naFrente = true; if (pronto) try { player?.start() } catch (_: Exception) {} }
    fun soltar() { pronto = false; try { player?.release() } catch (_: Exception) {}; player = null }
}
