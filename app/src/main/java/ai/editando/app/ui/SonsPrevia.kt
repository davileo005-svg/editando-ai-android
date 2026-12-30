package ai.editando.app.ui

import ai.editando.app.Mixagem
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Os efeitos sonoros também na prévia. Antes eles só entravam no vídeo exportado: a pessoa descobria que não gostou
 * de um som depois de esperar tudo.
 */
@Composable
fun SonsPrevia(pr: Projeto, sons: List<SomMarcado>, tocando: Boolean, mudo: Boolean, posicao: () -> Double) {
    val ctx = LocalContext.current
    val kit = pr.kitSons
    val tocador = remember {
        SoundPool.Builder().setMaxStreams(6)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            .build()
    }
    DisposableEffect(tocador) { onDispose { try { tocador.release() } catch (_: Exception) {} } }
    val prontos = remember(kit) { mutableStateMapOf<String, Int>() }
    val precisa = sons.map { it.som }.distinct().sorted()
    LaunchedEffect(kit, precisa) {
        for (s in precisa) if (s !in prontos) {
            val f = withContext(Dispatchers.IO) { arquivo(ctx, kit, s) } ?: continue
            prontos[s] = try { tocador.load(f.path, 1) } catch (_: Exception) { 0 }
        }
    }
    val pos by rememberUpdatedState(posicao)
    val volume by rememberUpdatedState(pr.volumeSfx / 100f * 0.9f)
    LaunchedEffect(tocando, mudo, sons, kit) {
        if (!tocando || mudo || sons.isEmpty()) return@LaunchedEffect
        var antes = pos()
        while (true) {
            delay(16)
            val agora = pos()
            // só quando o vídeo anda normal: pular ou arrastar não dispara tudo de uma vez
            if (agora > antes && agora - antes < 0.4) for (s in sons) if (!s.calado && s.t > antes && s.t <= agora) {
                val v = (volume * s.vol).coerceIn(0f, 1f)
                prontos[s.som]?.takeIf { it != 0 }?.let { try { tocador.play(it, v, v, 1, 0, 1f) } catch (_: Exception) {} }
            }
            antes = agora
        }
    }
}

/** O som em arquivo, do jeito que o vídeo final usa. */
private fun arquivo(ctx: android.content.Context, kit: String, som: String): File? = try {
    val f = File(ctx.cacheDir, "som2_${kit}_$som.wav")
    if (!f.exists() || f.length() < 100) {
        val taxa = 44100
        val d = SonsEfeito.carregar(ctx, kit, som, taxa)
        if (d.isEmpty()) return null
        Mixagem(taxa, d.size.toDouble() / taxa).apply { somar(d, 0.0, 1f); salvarWav(f) }
    }
    f
} catch (_: Throwable) {
    null
}

/** Toca um efeito sonoro uma vez, para a pessoa escolher de ouvido. */
object OuvirSom {
    private var atual: android.media.MediaPlayer? = null

    fun tocar(ctx: android.content.Context, escopo: kotlinx.coroutines.CoroutineScope, kit: String, som: String) {
        val app = ctx.applicationContext
        EstadoPrevia.parar = true
        escopo.launch {
            val f = withContext(Dispatchers.IO) { arquivo(app, kit, som) } ?: return@launch
            try {
                atual?.release()
                atual = android.media.MediaPlayer().apply {
                    setDataSource(f.path)
                    setOnCompletionListener { it.release(); if (atual === it) atual = null }
                    prepare()
                    start()
                }
            } catch (_: Exception) {
            }
        }
    }
}
