package ai.editando.app.ui

import ai.editando.app.Audio
import ai.editando.app.tr
import android.content.Context
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.abs

/**
 * Pacotes de efeitos sonoros. Os do app vêm prontos; os outros são gravações livres (CC0)
 * da Kenney e do Freesound, baixadas uma vez só e guardadas no aparelho.
 */
object SonsEfeito {
    val KITS = listOf(
        Escolha("padrao", tr("Clássico"), tr("Vush nos cortes, batida nos momentos fortes e sininho no final.")),
        Escolha("grave", tr("Grave"), tr("Batidas graves e fortes, estilo trailer e vídeo de treino.")),
        Escolha("estalos", tr("Estalinhos"), tr("Sons curtos e secos de tela, estilo tutorial e tecnologia.")),
        Escolha("brilho", tr("Brilho"), tr("Vidro, brilho e notinhas. Bom para beleza, moda e produto.")),
        Escolha("jogo", tr("Joguinho"), tr("Sons de videogame: tapa, ponto e confirmação.")),
        Escolha("zoeira", tr("Zoeira"), tr("Tapa, arranhão de disco, sineta e latinha. Para vídeo engraçado.")),
    )

    private const val K = "https://raw.githubusercontent.com/Calinou/kenney-interface-sounds/4596a49eaf5a533948d49a47467f606bcdea70ff/addons/kenney_interface_sounds/"
    private const val F = "https://raw.githubusercontent.com/SoundSafari/CC0-1.0-Music/655388f987eacf6d08d73080fcc3e727f267bfde/freesound.org/"
    private const val TAPA = F + "453143__razor5__video-game-slap.mp3"
    private const val GRAVE = F + "370659__bwpo__808bd_t1d7_x2wpo1.wav"
    private const val ESTRONDO = F + "379792__protosounds__boom8.wav"
    private const val BRILHO = F + "578803__nomiqbomi__sparkle.mp3"
    private const val SINETA = F + "148931__humanoisemaker__cowbell.wav"
    private const val LATINHA = F + "513409__matrixxx__logotype-soda-can-opening.wav"
    private const val SINO = F + "271252__pryere__bell-stab.wav"

    // Os nomes da esquerda são os momentos em que o app toca um som; o que não estiver aqui usa o som do app.
    private val TROCAS: Map<String, Map<String, String>> = mapOf(
        "grave" to mapOf("impacto" to GRAVE, "swoosh1" to "whoosh2", "whoosh1" to "whoosh2", "swoosh2" to "whoosh2", "ding1" to ESTRONDO, "clique" to GRAVE),
        "estalos" to mapOf(
            "impacto" to K + "drop_002.wav", "whoosh1" to K + "maximize_006.wav", "whoosh2" to K + "minimize_006.wav", "swoosh1" to K + "open_003.wav",
            "swoosh2" to K + "minimize_004.wav", "clique" to K + "click_003.wav", "ding1" to K + "confirmation_002.wav", "digitar" to K + "switch_002.wav",
        ),
        "brilho" to mapOf(
            "impacto" to K + "glass_001.wav", "clique" to K + "pluck_002.wav", "ding1" to BRILHO, "digitar" to K + "glass_005.wav", "riser" to BRILHO,
        ),
        "jogo" to mapOf(
            "impacto" to TAPA, "clique" to K + "select_002.wav", "ding1" to K + "confirmation_004.wav", "whoosh1" to K + "maximize_003.wav",
            "whoosh2" to K + "maximize_006.wav", "swoosh1" to K + "question_001.wav", "swoosh2" to K + "maximize_003.wav", "digitar" to K + "confirmation_003.wav",
        ),
        "zoeira" to mapOf("impacto" to TAPA, "clique" to SINETA, "ding1" to LATINHA, "digitar" to K + "scratch_003.wav", "riser" to SINO),
    )

    /** Som de um momento, já no volume certo. Se não der para baixar, usa o do app. */
    fun carregar(ctx: Context, kit: String, momento: String, taxa: Int): FloatArray {
        val alvo = TROCAS[kit]?.get(momento) ?: if (momento == "pop") "clique" else momento
        if (alvo.startsWith("http")) {
            try {
                return aparar(Audio.deArquivo(baixar(ctx, alvo), taxa), taxa)
            } catch (_: Exception) {
            }
        }
        return try {
            Audio.deAsset(ctx, "sfx/" + (if (alvo.startsWith("http")) momento else alvo) + ".ogg", taxa)
        } catch (_: Exception) {
            FloatArray(0)
        }
    }

    private fun baixar(ctx: Context, url: String): File {
        val f = File(File(ctx.filesDir, "sfx").apply { mkdirs() }, url.substringAfterLast('/'))
        if (f.exists() && f.length() > 500) return f
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 10_000
        c.readTimeout = 20_000
        try {
            if (c.responseCode != 200) throw java.io.IOException("erro ${c.responseCode}")
            val tmp = File(f.path + ".part")
            c.inputStream.use { i -> tmp.outputStream().use { i.copyTo(it) } }
            if (!tmp.renameTo(f)) throw java.io.IOException("não gravou")
        } finally {
            c.disconnect()
        }
        return f
    }

    /** Tira o silêncio do começo, limita a 2 s com final suave e iguala o volume (gravações vêm muito diferentes). */
    private fun aparar(a: FloatArray, taxa: Int): FloatArray {
        val pico = a.maxOfOrNull { abs(it) } ?: 0f
        if (pico < 0.001f) return a
        val de = a.indexOfFirst { abs(it) > pico * 0.03f }.coerceAtLeast(0)
        val n = minOf(a.size - de, taxa * 2)
        val fade = minOf(n / 3, taxa / 4)
        val g = 0.85f / pico
        return FloatArray(n) { i -> a[de + i] * g * (if (n - i < fade) (n - i) / fade.toFloat() else 1f) }
    }
}
