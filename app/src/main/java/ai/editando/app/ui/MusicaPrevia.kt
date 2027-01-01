package ai.editando.app.ui

import android.media.MediaPlayer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.io.File
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Toca a música escolhida junto com a prévia, na mesma posição e no mesmo volume do vídeo final. */
@Composable
fun MusicaPrevia(pr: Projeto, tocando: Boolean, mudo: Boolean, posicao: () -> Double, /** Some junto com o efeito do final. */ ganho: (Double) -> Float = { 1f }, falando: (Double) -> Boolean) {
    val ctx = LocalContext.current
    var arquivo by remember { mutableStateOf<File?>(null) }
    var tocador by remember { mutableStateOf<MediaPlayer?>(null) }
    var pronto by remember { mutableStateOf(false) }

    LaunchedEffect(pr.musica, pr.faixaMusica, pr.climaMusica, pr.faixaSorteada, pr.inicioMusica) {
        if (!pr.musica) { arquivo = null; Musicas.sortear(ctx, pr); return@LaunchedEffect }
        withContext(Dispatchers.IO) { Musicas.medirImportada(ctx, pr) }
        Musicas.sortear(ctx, pr)
        delay(350)
        arquivo = withContext(Dispatchers.IO) {
            // sem internet a prévia fica sem a música, e o resto continua
            try { Musicas.paraPrevia(ctx, pr) } catch (_: Exception) { null }
        }
    }
    DisposableEffect(arquivo) {
        pronto = false
        val f = arquivo
        val mp = if (f == null) null else try {
            MediaPlayer().apply {
                setDataSource(f.absolutePath)
                isLooping = true
                setOnPreparedListener { pronto = true }
                prepareAsync()
            }
        } catch (_: Exception) {
            null
        }
        tocador = mp
        onDispose {
            pronto = false
            tocador = null
            try { mp?.release() } catch (_: Exception) {}
        }
    }
    val pos by rememberUpdatedState(posicao)
    val fala by rememberUpdatedState(falando)
    val noFim by rememberUpdatedState(ganho)
    LaunchedEffect(tocador, pronto, tocando, mudo) {
        val mp = tocador ?: return@LaunchedEffect
        if (!pronto) return@LaunchedEffect
        try {
            if (!tocando || mudo) { if (mp.isPlaying) mp.pause(); return@LaunchedEffect }
            val dura = mp.duration.coerceAtLeast(1000) / 1000.0
            // a importada é o arquivo inteiro; as outras já vêm cortadas no ponto certo
            val desde = if (pr.faixaMusica == "importada") pr.inicioMusica.coerceAtLeast(0f).toDouble() else 0.0
            var vol = -1f
            while (true) {
                val p = pos()
                val certo = (desde + p) % dura
                if (!mp.isPlaying) { mp.seekTo((certo * 1000).toInt()); mp.start() }
                else if (abs(mp.currentPosition / 1000.0 - certo).let { minOf(it, dura - it) } > 0.4) mp.seekTo((certo * 1000).toInt())
                val alvo = (pr.musicaDe(pr.midias.firstOrNull { it.id == pr.cenaTocando }) / 100f * 0.75f * (if (pr.abaixarMusica && fala(p)) 0.32f else 1f) * noFim(p)).coerceIn(0f, 1f)
                vol = if (vol < 0) alvo else vol + (alvo - vol) * 0.35f
                mp.setVolume(vol, vol)
                delay(90)
            }
        } catch (_: IllegalStateException) {
        }
    }
}
