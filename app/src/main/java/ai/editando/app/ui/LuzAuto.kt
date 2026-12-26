package ai.editando.app.ui

import ai.editando.app.CorDsp
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri

/**
 * Mede a luz de cada vídeo e foto para a correção automática. A prévia e a exportação usam a mesma medida.
 *
 * O resultado tem 4 números: quanto multiplicar o vermelho, o verde e o azul, e quanto somar em todos (de 0 a 1).
 * Vídeo que já está bom fica praticamente igual; escuro clareia, sem graça ganha contraste, e a luz colorida da
 * lâmpada (amarela, lilás de LED) volta para o branco. A conta está em CorDsp.luz.
 */
object LuzAuto {
    private val VAZIO = FloatArray(0)

    /** A medida guardada (null = ainda não mediu ou não deu). */
    fun de(pr: Projeto, uri: String): FloatArray? = pr.luzes[uri]?.takeIf { it.isNotEmpty() }

    /** Mede se ainda não mediu. Rodar fora da tela principal. */
    fun medir(ctx: Context, pr: Projeto, uri: String, foto: Boolean, duracaoMs: Long): FloatArray? {
        pr.luzes[uri]?.let { return it.takeIf { v -> v.isNotEmpty() } }
        val v = try { if (foto) daFoto(uri) else doVideo(ctx, Uri.parse(uri), duracaoMs) } catch (_: Throwable) { null }
        pr.luzes[uri] = v ?: VAZIO
        return v
    }

    private fun pontos(q: Bitmap): IntArray {
        val p = Bitmap.createScaledBitmap(q, 64, (64f * q.height / q.width).toInt().coerceAtLeast(16), true)
        val px = IntArray(p.width * p.height)
        p.getPixels(px, 0, p.width, 0, 0, p.width, p.height)
        if (p !== q) p.recycle()
        return px
    }

    private fun daFoto(uri: String): FloatArray? = Juncao.foto(uri, 64)?.let { CorDsp.luz(pontos(it)) }

    /** Olha 5 quadros espalhados pelo vídeo. */
    private fun doVideo(ctx: Context, uri: Uri, duracaoMs: Long): FloatArray? {
        val r = MediaMetadataRetriever()
        try {
            r.setDataSource(ctx, uri)
            var todos = IntArray(0)
            for (k in 1..5) {
                val q = r.getFrameAtTime(duracaoMs * 1000L * k / 6, MediaMetadataRetriever.OPTION_CLOSEST_SYNC) ?: continue
                todos += pontos(q)
                q.recycle()
            }
            return if (todos.isEmpty()) null else CorDsp.luz(todos)
        } finally {
            r.release()
        }
    }
}
