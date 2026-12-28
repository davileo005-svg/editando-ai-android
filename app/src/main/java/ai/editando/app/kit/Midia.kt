package ai.editando.app.kit

import ai.editando.app.tr

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** O que dá para saber de um arquivo antes de mexer nele. */
data class InfoMidia(
    val nome: String,
    val tamanhoBytes: Long,
    val duracaoUs: Long,
    val temAudio: Boolean,
    val mimeAudio: String,
    val taxa: Int,
    val canais: Int,
    val kbpsAudio: Int,
    val temVideo: Boolean,
    val largura: Int,
    val altura: Int,
    val rotacao: Int,
    val mimeVideo: String = "",
) {
    val duracaoS get() = duracaoUs / 1_000_000.0
    /** Largura e altura como aparecem na tela (já girado). */
    val larguraTela get() = if (rotacao == 90 || rotacao == 270) altura else largura
    val alturaTela get() = if (rotacao == 90 || rotacao == 270) largura else altura
}

class CanceladoException : Exception("cancelado")

object Midia {
    fun info(ctx: Context, uri: Uri): InfoMidia {
        var nome = "arquivo"
        var tamanho = 0L
        try {
            ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    c.getString(0)?.let { nome = it }
                    if (!c.isNull(1)) tamanho = c.getLong(1)
                }
            }
        } catch (_: Exception) {}
        val ex = MediaExtractor()
        var dur = 0L
        var temAudio = false; var mime = ""; var taxa = 0; var canais = 0; var kbps = 0
        var temVideo = false; var w = 0; var h = 0; var mimeVideo = ""
        try {
            ex.setDataSource(ctx, uri, null)
            for (i in 0 until ex.trackCount) {
                val f = ex.getTrackFormat(i)
                val m = f.getString(MediaFormat.KEY_MIME) ?: continue
                if (f.containsKey(MediaFormat.KEY_DURATION)) dur = maxOf(dur, f.getLong(MediaFormat.KEY_DURATION))
                if (m.startsWith("audio/") && !temAudio) {
                    temAudio = true; mime = m
                    taxa = f.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    canais = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    if (f.containsKey(MediaFormat.KEY_BIT_RATE)) kbps = f.getInteger(MediaFormat.KEY_BIT_RATE) / 1000
                } else if (m.startsWith("video/") && !temVideo) {
                    temVideo = true; mimeVideo = m
                    w = f.getInteger(MediaFormat.KEY_WIDTH); h = f.getInteger(MediaFormat.KEY_HEIGHT)
                }
            }
        } finally {
            ex.release()
        }
        var rot = 0
        if (temVideo) {
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(ctx, uri)
                rot = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
                if (dur == 0L) dur = (r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L) * 1000
            } catch (_: Exception) {
            } finally {
                r.release()
            }
        }
        if (kbps == 0 && temAudio && dur > 0 && !temVideo && tamanho > 0) kbps = (tamanho * 8 / (dur / 1_000_000.0) / 1000).toInt()
        return InfoMidia(nome, tamanho, dur, temAudio, mime, taxa, canais, kbps, temVideo, w, h, rot, mimeVideo)
    }

    /**
     * Decodifica o áudio em blocos estéreo (mono vira os dois lados iguais; 5.1 vira estéreo),
     * na taxa original. Devolve a taxa. Para no meio se `limiteUs` for passado.
     */
    fun decodificar(
        ctx: Context,
        uri: Uri,
        aoProgresso: (Float) -> Unit,
        cancelado: () -> Boolean,
        limiteUs: Long = Long.MAX_VALUE,
        aoBloco: (esq: FloatArray, dir: FloatArray, n: Int, taxa: Int) -> Unit,
    ): Int {
        val ex = MediaExtractor()
        try {
            ex.setDataSource(ctx, uri, null)
            val faixa = (0 until ex.trackCount).firstOrNull {
                ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
            } ?: throw IllegalStateException(tr("esse arquivo não tem áudio"))
            ex.selectTrack(faixa)
            val formato = ex.getTrackFormat(faixa)
            val duracao = if (formato.containsKey(MediaFormat.KEY_DURATION)) formato.getLong(MediaFormat.KEY_DURATION) else 0L
            var taxa = formato.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var canais = formato.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            var pcmFloat = false
            val codec = MediaCodec.createDecoderByType(formato.getString(MediaFormat.KEY_MIME)!!)
            codec.configure(formato, null, null, 0)
            codec.start()
            val info = MediaCodec.BufferInfo()
            var fimEntrada = false
            var fimSaida = false
            var esq = FloatArray(8192)
            var dir = FloatArray(8192)
            try {
                while (!fimSaida) {
                    if (cancelado()) throw CanceladoException()
                    if (!fimEntrada) {
                        val i = codec.dequeueInputBuffer(10_000)
                        if (i >= 0) {
                            val buf = codec.getInputBuffer(i)!!
                            val n = ex.readSampleData(buf, 0)
                            if (n < 0 || ex.sampleTime > limiteUs) {
                                codec.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                fimEntrada = true
                            } else {
                                codec.queueInputBuffer(i, 0, n, ex.sampleTime, 0)
                                if (duracao > 0) aoProgresso((ex.sampleTime.toFloat() / minOf(duracao, limiteUs)).coerceIn(0f, 1f))
                                ex.advance()
                            }
                        }
                    }
                    val o = codec.dequeueOutputBuffer(info, 10_000)
                    if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        val f = codec.outputFormat
                        taxa = f.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        canais = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        pcmFloat = f.containsKey(MediaFormat.KEY_PCM_ENCODING) &&
                            f.getInteger(MediaFormat.KEY_PCM_ENCODING) == AudioFormat.ENCODING_PCM_FLOAT
                    } else if (o >= 0) {
                        if (info.size > 0) {
                            val buf = codec.getOutputBuffer(o)!!
                            buf.position(info.offset)
                            buf.limit(info.offset + info.size)
                            buf.order(ByteOrder.nativeOrder())
                            val quadros = info.size / (canais * if (pcmFloat) 4 else 2)
                            if (esq.size < quadros) { esq = FloatArray(quadros); dir = FloatArray(quadros) }
                            if (pcmFloat) {
                                val fb = buf.asFloatBuffer()
                                for (k in 0 until quadros) lerQuadro(canais, { fb.get() }, esq, dir, k)
                            } else {
                                val sb = buf.asShortBuffer()
                                for (k in 0 until quadros) lerQuadro(canais, { sb.get() / 32768f }, esq, dir, k)
                            }
                            if (quadros > 0) aoBloco(esq, dir, quadros, taxa)
                        }
                        codec.releaseOutputBuffer(o, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) fimSaida = true
                    }
                }
            } finally {
                try { codec.stop() } catch (_: Exception) {}
                codec.release()
            }
            aoProgresso(1f)
            return taxa
        } finally {
            ex.release()
        }
    }

    private inline fun lerQuadro(canais: Int, ler: () -> Float, esq: FloatArray, dir: FloatArray, k: Int) {
        when (canais) {
            1 -> { val v = ler(); esq[k] = v; dir[k] = v }
            2 -> { esq[k] = ler(); dir[k] = ler() }
            else -> {
                // 5.1 / 7.1 (FL, FR, C, LFE, SL, SR, ...): mistura padrão para estéreo
                val fl = ler(); val fr = ler(); val c = ler()
                if (canais >= 4) ler() // LFE fica de fora
                var sl = 0f; var sr = 0f
                if (canais >= 6) { sl = ler(); sr = ler() }
                for (x in 6 until canais) ler()
                esq[k] = (fl + 0.707f * c + 0.707f * sl) / 1.6f
                dir[k] = (fr + 0.707f * c + 0.707f * sr) / 1.6f
            }
        }
    }

    /** Copia o áudio AAC do vídeo para um .m4a sem mexer em nada (qualidade 100% original). */
    fun extrairAacSemPerda(ctx: Context, uri: Uri, saida: File, cancelado: () -> Boolean, aoProgresso: (Float) -> Unit = {}): Boolean {
        val ex = MediaExtractor()
        var muxer: MediaMuxer? = null
        try {
            ex.setDataSource(ctx, uri, null)
            val faixa = (0 until ex.trackCount).firstOrNull {
                ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME) == MediaFormat.MIMETYPE_AUDIO_AAC
            } ?: return false
            ex.selectTrack(faixa)
            val formato = ex.getTrackFormat(faixa)
            val m = MediaMuxer(saida.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            muxer = m
            val t = m.addTrack(formato)
            val duracao = if (formato.containsKey(MediaFormat.KEY_DURATION)) formato.getLong(MediaFormat.KEY_DURATION) else 0L
            m.start()
            val buf = ByteBuffer.allocate(maxOf(256 * 1024, if (formato.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) formato.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE) else 0))
            val info = MediaCodec.BufferInfo()
            while (true) {
                if (cancelado()) throw CanceladoException()
                val n = ex.readSampleData(buf, 0)
                if (n < 0) break
                info.set(0, n, ex.sampleTime, if (ex.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0)
                m.writeSampleData(t, buf, info)
                if (duracao > 0) aoProgresso((ex.sampleTime.toFloat() / duracao).coerceIn(0f, 1f))
                ex.advance()
            }
            m.stop()
            aoProgresso(1f)
            return true
        } finally {
            try { muxer?.release() } catch (_: Exception) {}
            ex.release()
        }
    }

    /** Junta o vídeo (imagem original, sem recompressão) com um áudio novo (.m4a). */
    fun trocarAudioDoVideo(ctx: Context, video: Uri, audioM4a: File, saida: File, cancelado: () -> Boolean) {
        val ev = MediaExtractor()
        val ea = MediaExtractor()
        var muxer: MediaMuxer? = null
        try {
            ev.setDataSource(ctx, video, null)
            ea.setDataSource(audioM4a.absolutePath)
            val fv = (0 until ev.trackCount).firstOrNull { ev.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("video/") == true }
                ?: throw IllegalStateException(tr("esse arquivo não tem imagem de vídeo"))
            ev.selectTrack(fv)
            ea.selectTrack(0)
            val formatoV = ev.getTrackFormat(fv)
            val formatoA = ea.getTrackFormat(0)
            val m = MediaMuxer(saida.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            muxer = m
            var rot = 0
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(ctx, video)
                rot = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            } catch (_: Exception) {
            } finally { r.release() }
            m.setOrientationHint(rot)
            val tv = m.addTrack(formatoV)
            val ta = m.addTrack(formatoA)
            m.start()
            val tamV = if (formatoV.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) formatoV.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE) else 0
            val buf = ByteBuffer.allocate(maxOf(8 * 1024 * 1024, tamV))
            val info = MediaCodec.BufferInfo()
            var acabouV = false
            var acabouA = false
            while (!acabouV || !acabouA) {
                if (cancelado()) throw CanceladoException()
                // Escreve sempre a amostra mais adiantada no tempo (vídeo e áudio intercalados).
                val usarV = !acabouV && (acabouA || ev.sampleTime <= ea.sampleTime)
                val e = if (usarV) ev else ea
                val n = e.readSampleData(buf, 0)
                if (n < 0) {
                    if (usarV) acabouV = true else acabouA = true
                    continue
                }
                info.set(0, n, e.sampleTime, if (e.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0)
                m.writeSampleData(if (usarV) tv else ta, buf, info)
                e.advance()
            }
            m.stop()
        } finally {
            try { muxer?.release() } catch (_: Exception) {}
            ev.release()
            ea.release()
        }
    }
}

/** WAV 16 bits estéreo, gravado aos poucos. */
class SaidaWav(private val arquivo: File, private val taxa: Int) : SaidaAudio {
    private val raf = RandomAccessFile(arquivo, "rw").also { it.setLength(0); it.write(ByteArray(44)) }
    private var bytes = 0L
    private var buf = ByteBuffer.allocate(1 shl 16).order(ByteOrder.LITTLE_ENDIAN)

    override fun escrever(esq: FloatArray, dir: FloatArray, n: Int) {
        if (buf.capacity() < n * 4) buf = ByteBuffer.allocate(n * 4).order(ByteOrder.LITTLE_ENDIAN)
        buf.clear()
        for (i in 0 until n) {
            buf.putShort((esq[i].coerceIn(-1f, 1f) * 32767f).toInt().toShort())
            buf.putShort((dir[i].coerceIn(-1f, 1f) * 32767f).toInt().toShort())
        }
        raf.write(buf.array(), 0, n * 4)
        bytes += n * 4
    }

    override fun fechar() {
        val h = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        h.put("RIFF".toByteArray()).putInt((36 + bytes).toInt()).put("WAVEfmt ".toByteArray())
        h.putInt(16).putShort(1).putShort(2).putInt(taxa).putInt(taxa * 4).putShort(4).putShort(16)
        h.put("data".toByteArray()).putInt(bytes.toInt())
        raf.seek(0)
        raf.write(h.array())
        raf.close()
    }

    override fun descartar() {
        try { raf.close() } catch (_: Exception) {}
        arquivo.delete()
    }
}

/** AAC num .m4a, com o codificador do próprio celular. */
class SaidaAac(private val arquivo: File, private val taxa: Int, kbps: Int) : SaidaAudio {
    private val codec: MediaCodec
    private val muxer = MediaMuxer(arquivo.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
    private var faixa = -1
    private var iniciado = false
    private var amostras = 0L
    private val info = MediaCodec.BufferInfo()
    private var aberto = true

    init {
        val f = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, taxa, 2)
        f.setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
        f.setInteger(MediaFormat.KEY_BIT_RATE, kbps * 1000)
        f.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 64 * 1024)
        codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        codec.configure(f, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        codec.start()
    }

    private fun drenar(fim: Boolean) {
        while (true) {
            val o = codec.dequeueOutputBuffer(info, if (fim) 10_000 else 0)
            when {
                o == MediaCodec.INFO_TRY_AGAIN_LATER -> if (!fim) return
                o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    faixa = muxer.addTrack(codec.outputFormat)
                    muxer.start()
                    iniciado = true
                }
                o >= 0 -> {
                    val b = codec.getOutputBuffer(o)!!
                    if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) info.size = 0
                    if (info.size > 0 && iniciado) {
                        b.position(info.offset); b.limit(info.offset + info.size)
                        muxer.writeSampleData(faixa, b, info)
                    }
                    codec.releaseOutputBuffer(o, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return
                }
            }
        }
    }

    override fun escrever(esq: FloatArray, dir: FloatArray, n: Int) {
        var k = 0
        while (k < n) {
            val i = codec.dequeueInputBuffer(10_000)
            if (i < 0) { drenar(false); continue }
            val b = codec.getInputBuffer(i)!!
            b.clear()
            b.order(ByteOrder.nativeOrder())
            val cabe = minOf(n - k, b.capacity() / 4)
            for (j in 0 until cabe) {
                b.putShort((esq[k + j].coerceIn(-1f, 1f) * 32767f).toInt().toShort())
                b.putShort((dir[k + j].coerceIn(-1f, 1f) * 32767f).toInt().toShort())
            }
            codec.queueInputBuffer(i, 0, cabe * 4, amostras * 1_000_000L / taxa, 0)
            amostras += cabe
            k += cabe
            drenar(false)
        }
    }

    override fun fechar() {
        if (!aberto) return
        aberto = false
        var i = -1
        while (i < 0) { i = codec.dequeueInputBuffer(10_000); if (i < 0) drenar(false) }
        codec.queueInputBuffer(i, 0, 0, amostras * 1_000_000L / taxa, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
        drenar(true)
        codec.stop(); codec.release()
        if (iniciado) muxer.stop()
        muxer.release()
    }

    override fun descartar() {
        if (aberto) {
            aberto = false
            try { codec.stop() } catch (_: Exception) {}
            try { codec.release() } catch (_: Exception) {}
            try { if (iniciado) muxer.stop() } catch (_: Exception) {}
            try { muxer.release() } catch (_: Exception) {}
        }
        arquivo.delete()
    }
}

/** Formata segundos como 1:05 ou 1:02:05. */
fun tempoTexto(s: Double): String {
    val t = s.toLong().coerceAtLeast(0)
    val h = t / 3600; val m = (t % 3600) / 60; val ss = t % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, ss) else "%d:%02d".format(m, ss)
}

/** Formata bytes como 3,4 MB. */
fun tamanhoTexto(b: Long): String = when {
    b >= 1L shl 30 -> "%.1f GB".format(b / 1073741824.0).replace('.', ',')
    b >= 1L shl 20 -> "%.1f MB".format(b / 1048576.0).replace('.', ',')
    b >= 1L shl 10 -> "%d KB".format(b / 1024)
    else -> "${b} bytes"
}
