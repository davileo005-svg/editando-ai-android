package ai.editando.app.ui

import ai.editando.app.tr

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
 * Caminho da "câmera" que segue o rosto, já no tempo do vídeo final (30 pontos por segundo).
 * x e y vão de 0 a 1 (0,0 = canto de cima à esquerda da imagem original); tam = altura do rosto (fração da imagem).
 */
class TrilhaRosto(private val tempos: DoubleArray, private val xs: FloatArray, private val ys: FloatArray, private val tams: FloatArray = FloatArray(xs.size) { 0.25f }) {
    fun em(t: Double): FloatArray {
        if (tempos.isEmpty()) return floatArrayOf(0.5f, 0.42f, 0.25f)
        if (t <= tempos[0]) return floatArrayOf(xs[0], ys[0], tams[0])
        val ult = tempos.size - 1
        if (t >= tempos[ult]) return floatArrayOf(xs[ult], ys[ult], tams[ult])
        var lo = 0
        var hi = ult
        while (hi - lo > 1) {
            val m = (lo + hi) / 2
            if (tempos[m] <= t) lo = m else hi = m
        }
        val span = tempos[hi] - tempos[lo]
        val f = if (span > 0) ((t - tempos[lo]) / span).toFloat() else 0f
        return floatArrayOf(xs[lo] + (xs[hi] - xs[lo]) * f, ys[lo] + (ys[hi] - ys[lo]) * f, tams[lo] + (tams[hi] - tams[lo]) * f)
    }
}

object Rosto {
    /** Onde o rosto estava em cada momento do vídeo original (guardado no projeto para não procurar de novo). */
    class Amostras(val tempos: List<Double>, val rostos: List<List<FloatArray>>, val duracao: Double) {
        /** Tem mais de uma pessoa no vídeo (em pelo menos 1/4 das olhadas). */
        val variasPessoas: Boolean get() = rostos.count { it.size >= 2 } >= max(2, rostos.size / 4)
    }

    /** Quem a câmera segue quando aparece mais de uma pessoa. */
    val OPCOES_QUEM = listOf(
        "fala" to tr("Quem está falando"),
        "todos" to tr("Mostrar todos"),
        "maior" to tr("O mais perto"),
        "esquerda" to tr("Pessoa da esquerda"),
        "direita" to tr("Pessoa da direita"),
    )
    val EXPLICA_QUEM = mapOf(
        "fala" to tr("A câmera vai para a pessoa que está falando e troca de pessoa quando a outra começa a falar, como num podcast com várias câmeras."),
        "todos" to tr("Enquadra todo mundo junto, centralizando o grupo. Não aproxima."),
        "maior" to tr("Segue sempre o rosto mais perto da câmera (o maior na tela)."),
        "esquerda" to tr("Segue sempre quem está do lado esquerdo do vídeo."),
        "direita" to tr("Segue sempre quem está do lado direito do vídeo."),
    )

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
        // A cada 0,25 s (no máximo 240 olhadas), em imagem pequena: a câmera precisa saber bem onde o rosto está.
        val passo = max(0.25, dur / 240.0)
        val amostrasT = ArrayList<Double>()
        val amostrasR = ArrayList<List<FloatArray>>()
        val r = MediaMetadataRetriever()
        val detector = FaceDetection.getClient(
            FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                // pontos da boca: é assim que o app sabe quem está falando
                .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
                .setMinFaceSize(0.07f)
                .build(),
        )
        try {
            r.setDataSource(ctx, uri)
            val vw = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            val vh = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            val rot = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            val (lw, lh) = if (rot == 90 || rot == 270) vh to vw else vw to vh
            val alvoL = 400
            val alvoA = if (lw > 0 && lh > 0) (lh.toLong() * alvoL / lw).toInt().coerceAtLeast(2) else 568
            var t = 0.15
            val total = (dur / passo).toInt().coerceAtLeast(1)
            var k = 0
            while (t < dur) {
                if (cancelado()) return null
                val us = (t * 1_000_000).toLong()
                val quadro: Bitmap? = try {
                    if (Build.VERSION.SDK_INT >= 27) {
                        r.getScaledFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST, alvoL, alvoA)
                    } else {
                        r.getFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST)?.let { b ->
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
                        if (rostos.isNotEmpty()) {
                            val qw = quadro.width.toFloat()
                            val qh = quadro.height.toFloat()
                            val lista = rostos.map { f ->
                                val b = f.boundingBox
                                // abertura da boca: do nariz até o lábio de baixo, pelo tamanho do rosto
                                val nariz = f.getLandmark(com.google.mlkit.vision.face.FaceLandmark.NOSE_BASE)?.position
                                val boca = f.getLandmark(com.google.mlkit.vision.face.FaceLandmark.MOUTH_BOTTOM)?.position
                                val abertura = if (nariz != null && boca != null && b.height() > 0) {
                                    kotlin.math.hypot(boca.x - nariz.x, boca.y - nariz.y) / b.height()
                                } else -1f
                                floatArrayOf(
                                    (b.exactCenterX() / qw).coerceIn(0f, 1f),
                                    // um pouco acima do centro do rosto (olhos), para sobrar espaço em cima
                                    ((b.exactCenterY() - b.height() * 0.08f) / qh).coerceIn(0f, 1f),
                                    b.width() / qw,
                                    b.height() / qh,
                                    abertura,
                                )
                            }
                            amostrasT += t
                            amostrasR += lista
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
        return Amostras(amostrasT, amostrasR, dur)
    }

    /** Níveis de "câmera segue o rosto". */
    val NIVEIS = listOf("suave" to "Suave", "medio" to "Médio", "forte" to "Forte")

    /** Quanto tempo (s) a câmera "olha para a frente e para trás" para suavizar o caminho. */
    private fun suavidade(nivel: String) = when (nivel) { "suave" -> 0.85; "forte" -> 0.2; else -> 0.4 }

    /** Altura do rosto escolhido numa olhada (para o nível Forte manter o rosto sempre do mesmo tamanho). */
    private fun tamanhoEm(a: Amostras, i: Int, x: Float, y: Float, todos: Boolean): Float {
        val l = a.rostos[i]
        if (l.isEmpty()) return 0.25f
        if (todos) return (l.maxOf { it[1] + it[3] / 2 } - l.minOf { it[1] - it[3] / 2 }).coerceIn(0.05f, 1f)
        val r = l.minByOrNull { abs(it[0] - x) + abs(it[1] - y) }!!
        return r[3].coerceIn(0.03f, 1f)
    }

    /**
     * Monta o caminho da câmera para o vídeo final (depois dos cortes).
     * Como o app conhece o vídeo inteiro, a câmera não "corre atrás" do rosto: ela anda junto,
     * com um caminho suavizado para a frente e para trás no tempo (sem atraso e sem tranco).
     * Quando muda a pessoa que fala, a câmera corta seco para a outra (como troca de câmera).
     */
    fun trilha(a: Amostras, plano: Plano, quem: String = "fala", nivel: String = "medio"): TrilhaRosto? {
        val tAm = a.tempos
        val n = tAm.size
        if (n == 0) return null
        val escolha = escolherAlvo(a, quem)
        // mediana de 3 tira detecções erradas soltas
        val mx = FloatArray(n) { i -> mediana(escolha.xs, i) }
        val my = FloatArray(n) { i -> mediana(escolha.ys, i) }
        val mt = FloatArray(n) { i -> tamanhoEm(a, i, escolha.xs[i], escolha.ys[i], quem == "todos") }
        // trechos sem troca de pessoa
        val inicioSeg = IntArray(n)
        var seg = 0
        for (i in 0 until n) { if (escolha.saltos[i] && i > 0) seg = i; inicioSeg[i] = seg }
        val sigma = suavidade(nivel)
        val sigmaTam = max(0.8, sigma)

        fun suavizar(t: Double, v: FloatArray, sg: Double, de: Int, ate: Int): Float {
            var soma = 0.0; var pesos = 0.0
            val lim = 3 * sg
            for (k in de..ate) {
                val d = tAm[k] - t
                if (d < -lim) continue
                if (d > lim) break
                val w = kotlin.math.exp(-(d * d) / (2 * sg * sg))
                soma += w * v[k]; pesos += w
            }
            if (pesos < 1e-9) {
                // longe de qualquer olhada: usa a mais perto
                var melhor = de; var dist = Double.MAX_VALUE
                for (k in de..ate) { val d = abs(tAm[k] - t); if (d < dist) { dist = d; melhor = k } }
                return v[melhor]
            }
            return (soma / pesos).toFloat()
        }

        val hz = 30.0
        val dur = a.duracao
        val passos = (dur * hz).toInt() + 1
        val outT = ArrayList<Double>(passos)
        val outX = ArrayList<Float>(passos)
        val outY = ArrayList<Float>(passos)
        val outS = ArrayList<Float>(passos)
        val gX = FloatArray(passos); val gY = FloatArray(passos); val gS = FloatArray(passos); val gSeg = IntArray(passos)
        var j = 0
        for (s in 0 until passos) {
            val ts = s / hz
            // olhada mais perto (no passado) para saber em que trecho de pessoa estamos
            while (j < n - 1 && tAm[j + 1] <= ts) j++
            // a troca de pessoa acontece no instante da olhada que trocou
            val k = if (j < n - 1 && ts >= tAm[j + 1]) j + 1 else j
            val de = inicioSeg[k]
            var ate = k
            while (ate + 1 < n && inicioSeg[ate + 1] == de) ate++
            val x = suavizar(ts, mx, sigma, de, ate)
            val y = suavizar(ts, my, sigma, de, ate)
            val tam = suavizar(ts, mt, sigmaTam, de, ate)
            gX[s] = x; gY[s] = y; gS[s] = tam; gSeg[s] = de
        }
        // Estabilizador: tremidinhas menores que a "zona morta" não mexem a câmera (ela fica firme
        // com a pessoa parada); movimento de verdade move na hora. Depois arredonda as arrancadas.
        val zona = when (nivel) { "suave" -> 0.02f; "forte" -> 0.011f; else -> 0.015f }
        val cX = FloatArray(passos); val cY = FloatArray(passos)
        for (s in 0 until passos) {
            if (s == 0 || gSeg[s] != gSeg[s - 1]) { cX[s] = gX[s]; cY[s] = gY[s]; continue }
            cX[s] = gX[s] - (gX[s] - cX[s - 1]).coerceIn(-zona, zona)
            cY[s] = gY[s] - (gY[s] - cY[s - 1]).coerceIn(-zona, zona)
        }
        val raio = 4 // ~0,13 s
        for (s in 0 until passos) {
            var sx = 0f; var sy = 0f; var sw = 0f
            for (d in -raio..raio) {
                val q = s + d
                if (q < 0 || q >= passos || gSeg[q] != gSeg[s]) continue
                val w = kotlin.math.exp(-(d * d) / 8.0).toFloat()
                sx += cX[q] * w; sy += cY[q] * w; sw += w
            }
            val ts = s / hz
            val dentro = plano.trechos.any { ts >= it.inicio && ts <= it.fim }
            if (dentro) {
                outT += plano.paraSaida(ts)
                outX += (sx / sw).coerceIn(0f, 1f)
                outY += (sy / sw).coerceIn(0f, 1f)
                outS += gS[s]
            }
        }
        if (outT.size < 2) return null
        return TrilhaRosto(outT.toDoubleArray(), outX.toFloatArray(), outY.toFloatArray(), outS.toFloatArray())
    }

    private class Alvo(val xs: List<Float>, val ys: List<Float>, val saltos: BooleanArray, val tams: List<Float> = emptyList())

    /**
     * Decide para onde a câmera olha em cada olhada quando há várias pessoas.
     * Junta os rostos em "pessoas" (pelo lugar na tela) e, no modo "fala",
     * escolhe quem mexe mais a boca naquele trecho.
     */
    private fun escolherAlvo(a: Amostras, quem: String): Alvo {
        val n = a.tempos.size
        val xs = ArrayList<Float>(n)
        val ys = ArrayList<Float>(n)
        val saltos = BooleanArray(n)
        fun maior(l: List<FloatArray>) = l.maxByOrNull { it[2] * it[3] }!!
        // quantas pessoas aparecem normalmente (para não pular quando alguém some numa olhada)
        val tipico = a.rostos.map { it.size }.sorted()[n / 2]
        // o começo usa a primeira olhada em que todo mundo apareceu
        val primeiraCompleta = a.rostos.indexOfFirst { it.size >= tipico }.coerceAtLeast(0)
        fun corrigirComeco() {
            for (i in 0 until primeiraCompleta) { xs[i] = xs[primeiraCompleta]; ys[i] = ys[primeiraCompleta] }
        }
        if (quem == "todos") {
            for (l in a.rostos) {
                if (l.size < tipico && xs.isNotEmpty()) { xs += xs.last(); ys += ys.last(); continue }
                val esq = l.minOf { it[0] - it[2] / 2 }
                val dir = l.maxOf { it[0] + it[2] / 2 }
                val cima = l.minOf { it[1] - it[3] / 2 }
                val baixo = l.maxOf { it[1] + it[3] / 2 }
                xs += ((esq + dir) / 2).coerceIn(0f, 1f)
                ys += ((cima + baixo) / 2).coerceIn(0f, 1f)
            }
            corrigirComeco()
            return Alvo(xs, ys, saltos)
        }
        if (quem == "esquerda" || quem == "direita" || quem == "maior" || !a.variasPessoas) {
            for (l in a.rostos) {
                val r = when {
                    !a.variasPessoas || quem == "maior" || quem == "fala" -> maior(l)
                    quem == "esquerda" -> l.minByOrNull { it[0] }!!
                    else -> l.maxByOrNull { it[0] }!!
                }
                // alguém sumiu nesta olhada e sobrou só a outra pessoa: fica onde estava
                if (a.variasPessoas && quem != "maior" && quem != "fala" && l.size < tipico && xs.isNotEmpty() && abs(r[0] - xs.last()) > 0.15f) {
                    xs += xs.last(); ys += ys.last()
                } else {
                    xs += r[0]; ys += r[1]
                }
            }
            if (a.variasPessoas && (quem == "esquerda" || quem == "direita")) corrigirComeco()
            return Alvo(xs, ys, saltos)
        }
        // --- Quem está falando ---
        // 1) junta os rostos de cada olhada em pessoas (o rosto mais perto da posição anterior)
        val pessoasX = ArrayList<Float>()
        val pessoasY = ArrayList<Float>()
        val dono = a.rostos.map { l ->
            val usados = HashSet<Int>()
            IntArray(l.size) { i ->
                val r = l[i]
                var melhor = -1
                var dist = 0.2f
                for (p in pessoasX.indices) {
                    if (p in usados) continue
                    val d = abs(pessoasX[p] - r[0]) + abs(pessoasY[p] - r[1]) * 0.5f
                    if (d < dist) { dist = d; melhor = p }
                }
                if (melhor < 0) { pessoasX += r[0]; pessoasY += r[1]; melhor = pessoasX.size - 1 }
                else { pessoasX[melhor] = r[0]; pessoasY[melhor] = r[1] }
                usados += melhor
                melhor
            }
        }
        val np = pessoasX.size
        // abertura da boca de cada pessoa em cada olhada (NaN = não apareceu)
        val boca = Array(np) { FloatArray(n) { Float.NaN } }
        val posX = Array(np) { FloatArray(n) { Float.NaN } }
        val posY = Array(np) { FloatArray(n) { Float.NaN } }
        for (i in 0 until n) for ((k, r) in a.rostos[i].withIndex()) {
            val p = dono[i][k]
            if (r[4] >= 0) boca[p][i] = r[4]
            posX[p][i] = r[0]; posY[p][i] = r[1]
        }
        // 2) quanto a boca de cada pessoa se mexe em volta de cada olhada (≈ 2 s)
        fun mexe(p: Int, i: Int): Float {
            var soma = 0f; var soma2 = 0f; var c = 0
            for (k in max(0, i - 2)..min(n - 1, i + 2)) {
                val v = boca[p][k]
                if (!v.isNaN()) { soma += v; soma2 += v * v; c++ }
            }
            if (c < 3) return 0f
            val m = soma / c
            return kotlin.math.sqrt(max(0f, soma2 / c - m * m))
        }
        // 3) escolhe quem fala, mas só troca quando o outro fala por pelo menos ~1,2 s
        var atual = -1
        var candidato = -1
        var seguidas = 0
        var sumida = 0
        var inicioCandidato = 0
        for (i in 0 until n) {
            var melhor = -1
            var nota = 0.012f
            for (p in 0 until np) {
                if (posX[p][i].isNaN()) continue
                val m = mexe(p, i)
                if (m > nota) { nota = m; melhor = p }
            }
            if (atual >= 0 && posX[atual][i].isNaN() && sumida < 3 && xs.isNotEmpty()) {
                // a pessoa não foi achada só nesta olhada: a câmera fica nela
                sumida++
                xs += xs.last(); ys += ys.last()
                continue
            }
            if (atual >= 0 && !posX[atual][i].isNaN()) sumida = 0
            if (atual < 0 || posX[atual][i].isNaN()) {
                sumida = 0
                // começo (ou a pessoa sumiu): quem fala, senão o rosto maior
                val novo = if (melhor >= 0) melhor else dono[i][a.rostos[i].indexOf(maior(a.rostos[i]))]
                if (atual >= 0 && novo != atual) saltos[i] = true
                atual = novo; candidato = -1; seguidas = 0
            } else if (melhor >= 0 && melhor != atual) {
                if (melhor == candidato) seguidas++ else { candidato = melhor; seguidas = 1; inicioCandidato = i }
                if (seguidas >= 3) {
                    // o corte volta para quando a outra pessoa começou a falar (como um editor faria)
                    val de = maxOf(inicioCandidato - 1, 0)
                    for (k in de until i) {
                        if (!posX[melhor][k].isNaN()) { xs[k] = posX[melhor][k]; ys[k] = posY[melhor][k] }
                        else if (de == 0) { xs[k] = posX[melhor][i]; ys[k] = posY[melhor][i] }
                    }
                    saltos[de] = de > 0
                    atual = melhor; candidato = -1; seguidas = 0
                }
            } else {
                candidato = -1; seguidas = 0
            }
            xs += posX[atual][i]; ys += posY[atual][i]
        }
        return Alvo(xs, ys, saltos)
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
