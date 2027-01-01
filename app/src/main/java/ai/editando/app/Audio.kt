package ai.editando.app

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

private class Crescente {
    var a = FloatArray(1 shl 16)
    var n = 0
    fun add(v: Float) {
        if (n == a.size) a = a.copyOf(a.size * 2)
        a[n++] = v
    }
    fun paraArray() = a.copyOf(n)
}

object Audio {
    /** Decodifica o áudio (vídeo, mp3, ogg, wav) para mono, na taxa pedida. */
    fun decodificar(configurar: (MediaExtractor) -> Unit, taxa: Int): FloatArray {
        val ex = MediaExtractor()
        try {
            configurar(ex)
            val faixa = (0 until ex.trackCount).firstOrNull {
                ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
            } ?: return FloatArray(0)
            ex.selectTrack(faixa)
            val formato = ex.getTrackFormat(faixa)
            var taxaOrig = formato.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var canais = formato.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            val codec = MediaCodec.createDecoderByType(formato.getString(MediaFormat.KEY_MIME)!!)
            codec.configure(formato, null, null, 0)
            codec.start()
            val saida = Crescente()
            val info = MediaCodec.BufferInfo()
            var fimEntrada = false
            var fimSaida = false
            try {
                while (!fimSaida) {
                    if (!fimEntrada) {
                        val i = codec.dequeueInputBuffer(10_000)
                        if (i >= 0) {
                            val buf = codec.getInputBuffer(i)!!
                            val n = ex.readSampleData(buf, 0)
                            if (n < 0) {
                                codec.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                fimEntrada = true
                            } else {
                                codec.queueInputBuffer(i, 0, n, ex.sampleTime, 0)
                                ex.advance()
                            }
                        }
                    }
                    val o = codec.dequeueOutputBuffer(info, 10_000)
                    if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        val f = codec.outputFormat
                        taxaOrig = f.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        canais = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    } else if (o >= 0) {
                        if (info.size > 0) {
                            val buf = codec.getOutputBuffer(o)!!
                            buf.position(info.offset)
                            buf.limit(info.offset + info.size)
                            val sh = buf.order(ByteOrder.nativeOrder()).asShortBuffer()
                            val quadros = sh.remaining() / canais
                            for (k in 0 until quadros) {
                                var s = 0f
                                for (c in 0 until canais) s += sh.get()
                                saida.add(s / canais / 32768f)
                            }
                        }
                        codec.releaseOutputBuffer(o, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) fimSaida = true
                    }
                }
            } finally {
                codec.stop()
                codec.release()
            }
            return reamostrar(saida.paraArray(), taxaOrig, taxa)
        } finally {
            ex.release()
        }
    }

    fun deUri(ctx: Context, uri: Uri, taxa: Int) = decodificar({ it.setDataSource(ctx, uri, null) }, taxa)
    fun deArquivo(f: File, taxa: Int) = decodificar({ it.setDataSource(f.absolutePath) }, taxa)

    fun deAsset(ctx: Context, nome: String, taxa: Int): FloatArray {
        val f = File(ctx.cacheDir, "asset_" + nome.replace('/', '_'))
        if (!f.exists()) ctx.assets.open(nome).use { i -> f.outputStream().use { i.copyTo(it) } }
        return deArquivo(f, taxa)
    }

    private fun reamostrar(a: FloatArray, de: Int, para: Int): FloatArray {
        if (de == para || a.isEmpty()) return a
        val n = (a.size.toLong() * para / de).toInt()
        val r = de.toDouble() / para
        val janela = if (de > para) r.toInt().coerceAtLeast(1) else 1
        return FloatArray(n) { i ->
            val pos = i * r
            val k = pos.toInt()
            if (janela > 1) {
                var s = 0f
                var c = 0
                for (j in k until minOf(k + janela, a.size)) { s += a[j]; c++ }
                if (c > 0) s / c else 0f
            } else {
                val f = (pos - k).toFloat()
                val x0 = a[k.coerceAtMost(a.size - 1)]
                val x1 = a[(k + 1).coerceAtMost(a.size - 1)]
                x0 + (x1 - x0) * f
            }
        }
    }

    private fun rms(a: FloatArray, taxa: Int): FloatArray {
        val n = (taxa / 50).coerceAtLeast(1)
        val q = a.size / n
        return FloatArray(q) { i ->
            var s = 0.0
            for (k in i * n until (i + 1) * n) s += a[k] * a[k]
            sqrt(s / n).toFloat()
        }
    }

    /** Volume do ruído de fundo (nos trechos mais silenciosos). */
    fun pisoRuido(a: FloatArray, taxa: Int): Float {
        val r = rms(a, taxa).filter { it > 1e-5f }.sorted()
        if (r.isEmpty()) return 0.005f
        return r[(r.size * 0.1).toInt()]
    }

    /** Ganho para deixar a voz no volume das redes sociais. */
    fun ganhoNivelar(a: FloatArray, taxa: Int): Float {
        val piso = pisoRuido(a, taxa)
        val fala = rms(a, taxa).filter { it > maxOf(piso * 3f, 0.01f) }.sorted()
        if (fala.size < 10) return 1f
        val nivel = fala[(fala.size * 0.7).toInt()]
        return (0.10f / nivel).coerceIn(0.7f, 2.6f)
    }
}

class Biquad(
    private val b0: Float, private val b1: Float, private val b2: Float,
    private val a1: Float, private val a2: Float,
) {
    private var x1 = 0f
    private var x2 = 0f
    private var y1 = 0f
    private var y2 = 0f

    fun processar(x: Float): Float {
        val y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
        x2 = x1; x1 = x; y2 = y1; y1 = y
        return y
    }

    companion object {
        fun passaAlta(taxa: Double, f: Double, q: Double = 0.707): Biquad {
            val w = 2 * PI * f / taxa
            val al = sin(w) / (2 * q)
            val cw = cos(w)
            val a0 = 1 + al
            return Biquad(
                ((1 + cw) / 2 / a0).toFloat(), (-(1 + cw) / a0).toFloat(), ((1 + cw) / 2 / a0).toFloat(),
                (-2 * cw / a0).toFloat(), ((1 - al) / a0).toFloat(),
            )
        }

        fun pico(taxa: Double, f: Double, q: Double, db: Double): Biquad {
            val a = 10.0.pow(db / 40)
            val w = 2 * PI * f / taxa
            val al = sin(w) / (2 * q)
            val cw = cos(w)
            val a0 = 1 + al / a
            return Biquad(
                ((1 + al * a) / a0).toFloat(), (-2 * cw / a0).toFloat(), ((1 - al * a) / a0).toFloat(),
                (-2 * cw / a0).toFloat(), ((1 - al / a) / a0).toFloat(),
            )
        }
    }
}

/**
 * Trata a voz do vídeo: corta graves de ruído, dá presença à voz, abaixa o chiado
 * nas pausas, reduz a cauda de eco, nivela o volume e evita estourar.
 */
class ProcessadorVoz(
    ganhoPedido: Float,
    private val piso: Float,
    private val melhorar: Boolean,
    private val reduzir: Boolean,
    private val eco: Boolean,
    private val duracaoS: Double = 0.0,
) : BaseAudioProcessor() {
    // Ganho moderado: o resto quem segura é o limitador, sem distorcer.
    private val ganho = ganhoPedido.coerceIn(0.7f, 2.6f)
    private var canais = 1
    private var taxa = 44100
    private var hp = arrayOf<Biquad>()
    private var pk = arrayOf<Biquad>()
    private var quadro = FloatArray(1)
    private var env = 0f
    private var g = 1f
    private var lim = 1f
    private var feitos = 0L
    private var total = 0L

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        }
        canais = inputAudioFormat.channelCount
        taxa = inputAudioFormat.sampleRate
        hp = Array(canais) { Biquad.passaAlta(taxa.toDouble(), 80.0) }
        pk = Array(canais) { Biquad.pico(taxa.toDouble(), 3000.0, 0.9, 2.5) }
        quadro = FloatArray(canais)
        total = (duracaoS * taxa).toLong()
        return inputAudioFormat
    }

    override fun onFlush() {
        feitos = 0L
        env = 0f
        g = 1f
        lim = 1f
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val entrada = inputBuffer.order(ByteOrder.nativeOrder())
        val bytes = entrada.remaining()
        if (bytes == 0) return
        val saida = replaceOutputBuffer(bytes)
        val ataque = 1f - exp(-1.0 / (0.004 * taxa)).toFloat()
        val solta = 1f - exp(-1.0 / ((if (eco) 0.06 else 0.12) * taxa)).toFloat()
        val abre = 1f - exp(-1.0 / (0.008 * taxa)).toFloat()
        val fecha = 1f - exp(-1.0 / ((if (eco) 0.08 else 0.20) * taxa)).toFloat()
        val voltaLim = 1f - exp(-1.0 / (0.15 * taxa)).toFloat()
        val limiar = (piso * if (eco) 3f else 2f).coerceIn(0.003f, 0.06f)
        val minimo = if (eco) 0.2f else 0.4f
        val filtrar = melhorar || reduzir
        val fade = (0.012 * taxa).toLong().coerceAtLeast(1)
        val teto = 0.89f
        while (entrada.remaining() >= 2 * canais) {
            var pico = 0f
            for (c in 0 until canais) {
                var x = entrada.getShort() / 32768f
                if (filtrar) x = hp[c].processar(x)
                if (melhorar) x = pk[c].processar(x)
                quadro[c] = x
                val a = abs(x)
                if (a > pico) pico = a
            }
            env += (pico - env) * (if (pico > env) ataque else solta)
            val alvo = if ((reduzir || eco) && env < limiar) {
                val r = env / limiar
                (r * r).coerceAtLeast(minimo)
            } else 1f
            g += (alvo - g) * (if (alvo > g) abre else fecha)
            // Limitador de pico: abaixa o volume em vez de "achatar" a onda (que fritava o som).
            val nivel = pico * g * ganho
            val precisa = if (nivel > teto) teto / nivel else 1f
            lim = if (precisa < lim) precisa else lim + (1f - lim) * voltaLim
            // Fade curtinho na entrada e na saída de cada trecho: some o estalo dos cortes.
            var f = 1f
            if (feitos < fade) f = feitos.toFloat() / fade
            if (total > 0) {
                val resta = total - feitos
                if (resta < fade) f = minOf(f, (resta.coerceAtLeast(0L)).toFloat() / fade)
            }
            feitos++
            val k = g * ganho * lim * f
            for (c in 0 until canais) {
                val y = (quadro[c] * k).coerceIn(-1f, 1f)
                saida.putShort((y * 32767f).toInt().coerceIn(-32768, 32767).toShort())
            }
        }
        entrada.position(entrada.limit())
        saida.flip()
    }
}

/** Junta efeitos sonoros e música numa faixa do tamanho do vídeo final. */
class Mixagem(val taxa: Int, duracaoS: Double) {
    val dados = FloatArray((duracaoS * taxa).toInt().coerceAtLeast(taxa))
    var usado = false
        private set

    fun somar(som: FloatArray, emS: Double, vol: Float) {
        val i0 = (emS * taxa).toInt()
        for (k in som.indices) {
            val i = i0 + k
            if (i < 0) continue
            if (i >= dados.size) break
            dados[i] += som[k] * vol
        }
        if (som.isNotEmpty()) usado = true
    }

    /** Do segundo [de] em diante, tudo o que já está na faixa passa a valer [ganho] (0 a 1) naquele instante. */
    fun apagar(de: Double, ganho: (Double) -> Float) {
        for (i in (de * taxa).toInt().coerceAtLeast(0) until dados.size) dados[i] *= ganho(i.toDouble() / taxa)
    }

    fun musica(
        m: FloatArray, vol: Float, fala: List<Pair<Double, Double>>, abaixar: Boolean,
        /** Começo, fim e quanto a música vale naquela cena (1 = igual). */
        alturas: List<Triple<Double, Double, Float>> = emptyList(),
        /** De que segundo em diante ela some junto com a imagem, e quanto vale em cada instante. */
        someDesde: Double = Double.MAX_VALUE, ganhoNoFim: (Double) -> Float = { 1f },
    ) {
        if (m.isEmpty()) return
        val bloco = (taxa / 100).coerceAtLeast(1)
        val falando = BooleanArray(dados.size / bloco + 1)
        if (abaixar) for ((a, b) in fala) {
            val i0 = ((a - 0.1) * 100).toInt().coerceAtLeast(0)
            val i1 = ((b + 0.2) * 100).toInt().coerceAtMost(falando.size - 1)
            for (i in i0..i1) falando[i] = true
        }
        val entrada = taxa * 1.0
        val saida = taxa * 2.5
        var g = 1f
        val n = dados.size
        val nivel = FloatArray(falando.size) { 1f }
        for ((a, b, v) in alturas) for (i in (a * 100).toInt().coerceIn(0, nivel.size)..(b * 100).toInt().coerceAtMost(nivel.size - 1)) nivel[i] = v
        var cena = nivel[0]
        for (i in 0 until n) {
            // passa de uma altura para a outra em mais ou menos um terço de segundo
            cena += (nivel[i / bloco] - cena) * (8f / taxa)
            val alvo = if (falando[i / bloco]) 0.3f else 1f
            g += (alvo - g) * (if (alvo < g) 0.0006f else 0.00012f)
            var f = 1f
            if (i < entrada) f = (i / entrada).toFloat()
            val resto = n - i
            if (resto < saida) f *= (resto / saida).toFloat()
            val s = i.toDouble() / taxa
            if (s >= someDesde) f *= ganhoNoFim(s)
            dados[i] += m[i % m.size] * vol * g * f * cena
        }
        usado = true
    }

    fun salvarWav(f: File) {
        val total = dados.size
        val bb = ByteBuffer.allocate(44 + total * 2).order(ByteOrder.LITTLE_ENDIAN)
        bb.put("RIFF".toByteArray()).putInt(36 + total * 2).put("WAVEfmt ".toByteArray())
        bb.putInt(16).putShort(1).putShort(1).putInt(taxa).putInt(taxa * 2).putShort(2).putShort(16)
        bb.put("data".toByteArray()).putInt(total * 2)
        // Limitador que olha à frente: nada passa de 0,9 e nada distorce.
        VozDsp.limitar(dados, taxa, 0.9f)
        for (v in dados) bb.putShort((v * 32767f).toInt().coerceIn(-32767, 32767).toShort())
        f.writeBytes(bb.array())
    }
}
