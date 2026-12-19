package ai.editando.app.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import androidx.media3.effect.MatrixTransformation
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Caminho da "câmera" que segue o rosto, já no tempo do vídeo final.
 * x e y vão de 0 a 1 (0,0 = canto de cima à esquerda da imagem original).
 */
class TrilhaRosto(private val tempos: DoubleArray, private val xs: FloatArray, private val ys: FloatArray) {
    fun em(t: Double): FloatArray {
        if (tempos.isEmpty()) return floatArrayOf(0.5f, 0.42f)
        if (t <= tempos[0]) return floatArrayOf(xs[0], ys[0])
        val ult = tempos.size - 1
        if (t >= tempos[ult]) return floatArrayOf(xs[ult], ys[ult])
        var lo = 0
        var hi = ult
        while (hi - lo > 1) {
            val m = (lo + hi) / 2
            if (tempos[m] <= t) lo = m else hi = m
        }
        val span = tempos[hi] - tempos[lo]
        val f = if (span > 0) ((t - tempos[lo]) / span).toFloat() else 0f
        return floatArrayOf(xs[lo] + (xs[hi] - xs[lo]) * f, ys[lo] + (ys[hi] - ys[lo]) * f)
    }
}

object Rosto {
    /** Onde o rosto estava em cada momento do vídeo original (guardado no projeto para não procurar de novo). */
    class Amostras(val tempos: List<Double>, val xs: List<Float>, val ys: List<Float>, val duracao: Double)

    fun rastrear(
        ctx: Context,
        uri: Uri,
        duracaoMs: Long,
        plano: Plano,
        aoProgresso: (Float) -> Unit,
        cancelado: () -> Boolean,
    ): TrilhaRosto? {
        val a = amostrar(ctx, uri, duracaoMs, aoProgresso, cancelado) ?: return null
        return trilha(a, plano)
    }

    /**
     * Olha o vídeo de meio em meio segundo, acha o rosto maior e monta um caminho suave,
     * como um cinegrafista: só mexe a câmera quando a pessoa sai do lugar de verdade.
     * Devolve null se não achar rosto (aí o app usa o enquadramento normal).
     */
    fun amostrar(
        ctx: Context,
        uri: Uri,
        duracaoMs: Long,
        aoProgresso: (Float) -> Unit,
        cancelado: () -> Boolean,
    ): Amostras? {
        val dur = duracaoMs / 1000.0
        if (dur <= 0.5) return null
        // 1 olhada por segundo (no máximo 60): rápido até em vídeo 4K.
        val passo = max(1.0, dur / 60.0)
        val amostrasT = ArrayList<Double>()
        val amostrasX = ArrayList<Float>()
        val amostrasY = ArrayList<Float>()
        val r = MediaMetadataRetriever()
        val detector = FaceDetection.getClient(
            FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                .setMinFaceSize(0.10f)
                .build(),
        )
        try {
            r.setDataSource(ctx, uri)
            val vw = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            val vh = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            val rot = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            val (lw, lh) = if (rot == 90 || rot == 270) vh to vw else vw to vh
            val alvoL = 320
            val alvoA = if (lw > 0 && lh > 0) (lh.toLong() * alvoL / lw).toInt().coerceAtLeast(2) else 568
            var t = 0.15
            val total = (dur / passo).toInt().coerceAtLeast(1)
            var k = 0
            while (t < dur) {
                if (cancelado()) return null
                val us = (t * 1_000_000).toLong()
                val quadro: Bitmap? = try {
                    if (Build.VERSION.SDK_INT >= 27) {
                        r.getScaledFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, alvoL, alvoA)
                    } else {
                        r.getFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)?.let { b ->
                            val p = Bitmap.createScaledBitmap(b, alvoL, (b.height.toLong() * alvoL / b.width.coerceAtLeast(1)).toInt().coerceAtLeast(2), true)
                            if (p !== b) b.recycle()
                            p
                        }
                    }
                } catch (_: Exception) {
                    null
                }
                if (quadro != null) {
                    try {
                        val rostos = Tasks.await(detector.process(InputImage.fromBitmap(quadro, 0)), 10, TimeUnit.SECONDS)
                        val maior = rostos.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }
                        if (maior != null) {
                            val b = maior.boundingBox
                            amostrasT += t
                            amostrasX += (b.exactCenterX() / quadro.width).coerceIn(0f, 1f)
                            // um pouco acima do centro do rosto (olhos), para sobrar espaço em cima
                            amostrasY += ((b.exactCenterY() - b.height() * 0.08f) / quadro.height).coerceIn(0f, 1f)
                        }
                    } catch (_: Exception) {
                    } finally {
                        quadro.recycle()
                    }
                }
                k++
                aoProgresso(min(1f, k.toFloat() / total))
                t += passo
            }
        } catch (_: Exception) {
            return null
        } finally {
            try { detector.close() } catch (_: Exception) {}
            try { r.release() } catch (_: Exception) {}
        }
        // Precisa achar rosto em pelo menos 30% das amostras para valer a pena.
        val esperado = (dur / passo).toInt().coerceAtLeast(1)
        if (amostrasT.size < max(2, (esperado * 0.3).toInt())) return null
        return Amostras(amostrasT, amostrasX, amostrasY, dur)
    }

    /** Monta o caminho suave da câmera para o vídeo final (depois dos cortes). Rápido. */
    fun trilha(a: Amostras, plano: Plano): TrilhaRosto? {
        val amostrasT = a.tempos
        val amostrasX = a.xs
        val amostrasY = a.ys
        val dur = a.duracao

        // Mediana de 3 para tirar detecções erradas soltas.
        val n = amostrasT.size
        val mx = FloatArray(n) { i -> mediana(amostrasX, i) }
        val my = FloatArray(n) { i -> mediana(amostrasY, i) }

        // "Cinegrafista": a 15 quadros por segundo, a câmera só anda quando o rosto sai
        // de uma zona morta, e anda com mola amortecida (sem tremer, sem tranco).
        val hz = 15.0
        val passos = (dur * hz).toInt() + 1
        var camX = mx[0]
        var camY = my[0]
        var velX = 0f
        var velY = 0f
        var andandoX = false
        var andandoY = false
        val dt = (1.0 / hz).toFloat()
        val rigidez = 18f
        val amortece = 2f * kotlin.math.sqrt(rigidez) // amortecimento crítico
        val outT = ArrayList<Double>()
        val outX = ArrayList<Float>()
        val outY = ArrayList<Float>()
        var j = 0
        for (s in 0 until passos) {
            val ts = s / hz
            while (j < n - 2 && amostrasT[j + 1] <= ts) j++
            val alvoX: Float
            val alvoY: Float
            if (ts <= amostrasT[0]) { alvoX = mx[0]; alvoY = my[0] }
            else if (ts >= amostrasT[n - 1]) { alvoX = mx[n - 1]; alvoY = my[n - 1] }
            else {
                val f = ((ts - amostrasT[j]) / (amostrasT[j + 1] - amostrasT[j])).toFloat().coerceIn(0f, 1f)
                alvoX = mx[j] + (mx[j + 1] - mx[j]) * f
                alvoY = my[j] + (my[j + 1] - my[j]) * f
            }
            val dx = alvoX - camX
            val dy = alvoY - camY
            if (abs(dx) > 0.07f) andandoX = true else if (abs(dx) < 0.015f && abs(velX) < 0.02f) andandoX = false
            if (abs(dy) > 0.06f) andandoY = true else if (abs(dy) < 0.015f && abs(velY) < 0.02f) andandoY = false
            if (andandoX) { velX += (rigidez * dx - amortece * velX) * dt; camX += velX * dt } else velX = 0f
            if (andandoY) { velY += (rigidez * dy - amortece * velY) * dt; camY += velY * dt } else velY = 0f
            // só guarda os instantes que ficam no vídeo final (depois dos cortes)
            val dentro = plano.trechos.any { ts >= it.inicio && ts <= it.fim }
            if (dentro) {
                outT += plano.paraSaida(ts)
                outX += camX.coerceIn(0f, 1f)
                outY += camY.coerceIn(0f, 1f)
            }
        }
        if (outT.size < 2) return null
        return TrilhaRosto(outT.toDoubleArray(), outX.toFloatArray(), outY.toFloatArray())
    }

    private fun mediana(v: List<Float>, i: Int): Float {
        val a = v[max(0, i - 1)]
        val b = v[i]
        val c = v[min(v.size - 1, i + 1)]
        return max(min(a, b), min(max(a, b), c))
    }

    /**
     * Posição do rosto na imagem final, em coordenadas da GPU (-1 a 1, y para cima),
     * depois do reenquadramento. [fx] e [fy] = fração visível da imagem original
     * (1 = não corta nada naquele eixo).
     */
    fun pontoSaida(xy: FloatArray, fx: Float, fy: Float): FloatArray {
        val xn = 2f * xy[0] - 1f
        val yn = 1f - 2f * xy[1]
        val tx = (-xn).coerceIn(-(1f - fx), 1f - fx)
        val ty = (-yn).coerceIn(-(1f - fy), 1f - fy)
        return floatArrayOf((xn + tx) / fx, (yn + ty) / fy)
    }

    /**
     * Reenquadra seguindo o rosto: arrasta a imagem antes do corte, para o rosto ficar
     * no centro do vídeo vertical sem nunca mostrar borda preta.
     */
    fun enquadramento(trilha: TrilhaRosto, fx: Float, fy: Float): MatrixTransformation =
        MatrixTransformation { tempoUs ->
            val xy = trilha.em(tempoUs / 1_000_000.0)
            val xn = 2f * xy[0] - 1f
            val yn = 1f - 2f * xy[1]
            val m = Matrix()
            m.postTranslate((-xn).coerceIn(-(1f - fx), 1f - fx), (-yn).coerceIn(-(1f - fy), 1f - fy))
            m
        }
}
