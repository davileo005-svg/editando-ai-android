package ai.editando.app.kit

import ai.editando.app.tr

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.effect.Presentation
import androidx.media3.transformer.AudioEncoderSettings
import androidx.media3.transformer.Codec
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import java.io.File
import kotlin.math.roundToInt

/** Converte áudio (MP3, WAV, M4A), comprime vídeo e faz GIF. Tudo no celular. */
object Conversor {

    /** Converte o áudio de um vídeo ou arquivo de áudio. formato: mp3, wav, m4a, original */
    fun audio(
        ctx: Context,
        uri: Uri,
        info: InfoMidia,
        formato: String,
        kbps: Int,
        pasta: File,
        aoProgresso: (Float) -> Unit,
        cancelado: () -> Boolean,
    ): Pair<File, String> {
        if (!info.temAudio) throw IllegalStateException(tr("esse arquivo não tem áudio"))
        if (formato == "original") {
            val f = File(pasta, "audio.m4a")
            if (Midia.extrairAacSemPerda(ctx, uri, f, cancelado, aoProgresso)) return f to "audio/mp4"
            // O áudio não é AAC: grava em AAC de alta qualidade.
            return audio(ctx, uri, info, "m4a", 256, pasta, aoProgresso, cancelado)
        }
        val (arq, mime) = when (formato) {
            "wav" -> File(pasta, "audio.wav") to "audio/wav"
            "m4a" -> File(pasta, "audio.m4a") to "audio/mp4"
            else -> File(pasta, "audio.mp3") to "audio/mpeg"
        }
        var saida: SaidaAudio? = null
        try {
            Midia.decodificar(ctx, uri, aoProgresso, cancelado) { e, d, n, taxa ->
                val s = saida ?: when (formato) {
                    "wav" -> SaidaWav(arq, taxa)
                    "m4a" -> SaidaAac(arq, taxa, kbps)
                    else -> SaidaMp3(arq, taxa, kbps)
                }.also { saida = it }
                s.escrever(e, d, n)
            }
            (saida ?: throw IllegalStateException(tr("não foi possível ler o áudio desse arquivo"))).fechar()
        } catch (e: Exception) {
            saida?.descartar()
            throw e
        }
        return arq to mime
    }

    // ------------------------------------------------------------ vídeo

    /**
     * [jaELeve]: não dá para ficar bem menor que o original, então não vale diminuir.
     * [soConverter]: já é leve, mas o formato não é o comum (H.264/AAC): dá para converter, sem prometer ficar menor.
     * [recodificarAudio]: o som original é pesado demais para ser só copiado.
     */
    data class PlanoVideo(
        val largura: Int, val altura: Int, val kbpsVideo: Int, val kbpsAudio: Int, val estimativaBytes: Long,
        val aviso: String?, val jaELeve: Boolean, val recodificarAudio: Boolean,
        val soConverter: Boolean = false,
        /** Pediram um tamanho máximo que este vídeo não alcança. */
        val naoCabe: Boolean = false,
    )

    /** Abaixo disso o codificador do celular não consegue obedecer. */
    private const val KBPS_VIDEO_MINIMO = 250

    /** Ganho menor que este (cerca de 20%) não compensa: o vídeo já é leve. */
    private const val PARTE_QUE_COMPENSA = 0.8

    /** Decide resolução e qualidade. preset: whatsapp, redes, ou tamanho (alvoMb). */
    fun planejar(info: InfoMidia, preset: String, alvoMb: Int): PlanoVideo {
        val dur = info.duracaoS.coerceAtLeast(0.1)
        // O Media3 copia o som em AAC sem recodificar: a conta usa a taxa original dele.
        val copiaAudio = info.mimeAudio == "audio/mp4a-latm" && info.kbpsAudio in 1..160
        val audio = when {
            !info.temAudio -> 0
            copiaAudio -> info.kbpsAudio
            else -> 128
        }
        var aviso: String? = null
        val (curtoAlvo, pedido) = when (preset) {
            "whatsapp" -> 720 to 2200
            "redes" -> 1080 to 8000
            else -> {
                val total = alvoMb * 8.0 * 1024 * 1024 * 0.95 / dur / 1000 // kbps
                val v = (total - audio).roundToInt()
                if (v < KBPS_VIDEO_MINIMO) aviso = tr("O vídeo é longo para caber em {0} MB: a imagem vai ficar com qualidade baixa.", alvoMb)
                val vv = v.coerceAtLeast(KBPS_VIDEO_MINIMO)
                (when { vv >= 3500 -> 1080; vv >= 1200 -> 720; else -> 480 }) to vv
            }
        }
        // Fica abaixo da taxa do original, com folga para o codificador passar um pouco do pedido.
        val original = if (info.tamanhoBytes > 0 && info.duracaoS > 0) info.tamanhoBytes * 8 / dur / 1000 else 0.0
        val teto = if (original > 0) (original * 0.9 - audio).toInt() else Int.MAX_VALUE
        val kbpsFinal = minOf(pedido, teto).coerceAtLeast(KBPS_VIDEO_MINIMO)
        // Com pouca taxa, imagem grande faz o codificador estourar o pedido: diminui a resolução junto.
        val curtoPelaTaxa = when { kbpsFinal < 500 -> 360; kbpsFinal < 1200 -> 480; kbpsFinal < 2000 -> 720; else -> 1080 }
        val w0 = info.larguraTela.coerceAtLeast(2)
        val h0 = info.alturaTela.coerceAtLeast(2)
        val curto = minOf(w0, h0)
        val alvo = minOf(curtoAlvo, curtoPelaTaxa, curto) // nunca aumenta
        val escala = alvo.toDouble() / curto
        var w = (w0 * escala).roundToInt(); var h = (h0 * escala).roundToInt()
        w -= w % 2; h -= h % 2
        val est = ((kbpsFinal + audio) * 1000.0 / 8 * dur * 1.02).toLong() // 2% do próprio MP4
        // Quem pediu para caber num tamanho que o original estoura precisa converter, mesmo ganhando pouco.
        val precisaCaber = preset == "tamanho" && info.tamanhoBytes > alvoMb * 1024L * 1024
        val jaELeve = original > 0 && (teto < KBPS_VIDEO_MINIMO || est >= info.tamanhoBytes ||
            (!precisaCaber && est > info.tamanhoBytes * PARTE_QUE_COMPENSA))
        // nunca promete caber no que não cabe: se a conta passa do pedido, diz o menor que dá
        val naoCabe = precisaCaber && (jaELeve || est > alvoMb * 1024L * 1024)
        if (naoCabe && !jaELeve) aviso = tr("O vídeo é longo para caber em {0} MB: o menor que dá é cerca de {1}.", alvoMb, tamanhoTexto(est))
        val plano = PlanoVideo(w, h, kbpsFinal, audio, est, aviso, jaELeve, info.temAudio && !copiaAudio, naoCabe = naoCabe)
        if (!jaELeve || formatoComum(info)) return plano
        // Só mudar de formato: sem espremer a taxa nem a imagem, para não perder qualidade.
        val escalaCheia = minOf(curtoAlvo, curto).toDouble() / curto
        var wc = (w0 * escalaCheia).roundToInt(); var hc = (h0 * escalaCheia).roundToInt()
        wc -= wc % 2; hc -= hc % 2
        val piso = if (minOf(wc, hc) >= 1080) 4000 else 2000
        val kbpsComum = maxOf(((original - audio) * 1.4).toInt(), piso).coerceAtMost(maxOf(pedido, piso))
        return plano.copy(largura = wc, altura = hc, kbpsVideo = kbpsComum, soConverter = true)
    }

    /** H.264 com som AAC (ou sem som): o formato que abre em qualquer aparelho. */
    fun formatoComum(info: InfoMidia): Boolean =
        info.mimeVideo == "video/avc" && (!info.temAudio || info.mimeAudio == "audio/mp4a-latm")

    /** Compressão de vídeo com o Media3 (precisa ser chamada na thread principal). */
    class Compressao(private val ctx: Context) {
        private var transformer: Transformer? = null
        private val handler = Handler(Looper.getMainLooper())
        private var aoProgresso: (Float) -> Unit = {}
        private var ativo = false

        private val vigia = object : Runnable {
            override fun run() {
                val t = transformer ?: return
                val ph = ProgressHolder()
                if (t.getProgress(ph) == Transformer.PROGRESS_STATE_AVAILABLE) aoProgresso(ph.progress / 100f)
                if (ativo) handler.postDelayed(this, 300)
            }
        }

        fun iniciar(uri: Uri, plano: PlanoVideo, saida: File, aoProgresso: (Float) -> Unit, aoFim: (Exception?) -> Unit) {
            this.aoProgresso = aoProgresso
            val item = EditedMediaItem.Builder(MediaItem.fromUri(uri))
                .setEffects(Effects(listOf(), listOf(Presentation.createForWidthAndHeight(plano.largura, plano.altura, Presentation.LAYOUT_SCALE_TO_FIT))))
                .build()
            val comp = Composition.Builder(EditedMediaItemSequence(item)).apply {
                if (Build.VERSION.SDK_INT >= 29 && ehHdr(ctx, uri)) setHdrMode(Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_OPEN_GL)
            }.build()
            val codificadores = DefaultEncoderFactory.Builder(ctx)
                .setRequestedVideoEncoderSettings(VideoEncoderSettings.Builder().setBitrate(plano.kbpsVideo * 1000).build())
                .setRequestedAudioEncoderSettings(AudioEncoderSettings.Builder().setBitrate(128_000).build())
                .build()
            val t = Transformer.Builder(ctx)
                .setVideoMimeType(MimeTypes.VIDEO_H264)
                .setAudioMimeType(MimeTypes.AUDIO_AAC)
                .setEncoderFactory(if (plano.recodificarAudio) SomRecodificado(codificadores) else codificadores)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        ativo = false
                        aoFim(null)
                    }

                    override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                        ativo = false
                        saida.delete()
                        aoFim(exportException)
                    }
                })
                .build()
            transformer = t
            ativo = true
            t.start(comp, saida.absolutePath)
            handler.post(vigia)
        }

        fun cancelar() {
            ativo = false
            try { transformer?.cancel() } catch (_: Exception) {}
        }
    }

    /** O mesmo codificador, mas sem deixar o Media3 copiar o som original. */
    private class SomRecodificado(private val base: Codec.EncoderFactory) : Codec.EncoderFactory {
        override fun createForAudioEncoding(format: Format) = base.createForAudioEncoding(format)
        override fun createForVideoEncoding(format: Format) = base.createForVideoEncoding(format)
        override fun audioNeedsEncoding() = true
        override fun videoNeedsEncoding() = base.videoNeedsEncoding()
    }

    private fun ehHdr(ctx: Context, uri: Uri): Boolean = try {
        val ex = android.media.MediaExtractor()
        try {
            ex.setDataSource(ctx, uri, null)
            (0 until ex.trackCount).any { k ->
                val f = ex.getTrackFormat(k)
                val mime = f.getString(MediaFormat.KEY_MIME) ?: ""
                mime.startsWith("video/") && f.containsKey(MediaFormat.KEY_COLOR_TRANSFER) &&
                    f.getInteger(MediaFormat.KEY_COLOR_TRANSFER).let {
                        it == MediaFormat.COLOR_TRANSFER_ST2084 || it == MediaFormat.COLOR_TRANSFER_HLG
                    }
            }
        } finally { ex.release() }
    } catch (_: Exception) { false }

    // ------------------------------------------------------------ GIF

    /** Faz um GIF de um trecho do vídeo. largura: 320 ou 480; fps 10–15. */
    fun gif(
        ctx: Context,
        uri: Uri,
        inicioS: Double,
        duracaoS: Double,
        largura: Int,
        fps: Int,
        pasta: File,
        aoProgresso: (Float) -> Unit,
        cancelado: () -> Boolean,
    ): File {
        val arq = File(pasta, "animacao.gif")
        val r = MediaMetadataRetriever()
        try {
            r.setDataSource(ctx, uri)
            // Tamanho do vídeo (já girado) para pedir as imagens no tamanho final do GIF.
            val rot = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            val vw0 = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            val vh0 = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            val (vw, vh) = if (rot == 90 || rot == 270) vh0 to vw0 else vw0 to vh0
            val total = (duracaoS * fps).roundToInt().coerceAtLeast(2)
            aoProgresso(0.01f)
            var enc: GifEncoder? = null
            arq.outputStream().buffered(1 shl 16).use { out ->
                var w = largura; var h = 0
                for (i in 0 until total) {
                    if (cancelado()) throw CanceladoException()
                    val t = ((inicioS + i.toDouble() / fps) * 1_000_000).toLong()
                    val b = (if (Build.VERSION.SDK_INT >= 27 && vw > 0 && vh > 0) {
                        val lw = minOf(largura, vw)
                        r.getScaledFrameAtTime(t, MediaMetadataRetriever.OPTION_CLOSEST, lw, (vh.toLong() * lw / vw).toInt().coerceAtLeast(2))
                    } else {
                        r.getFrameAtTime(t, MediaMetadataRetriever.OPTION_CLOSEST)
                    }) ?: continue
                    if (h == 0) {
                        w = minOf(largura, b.width)
                        h = (b.height.toLong() * w / b.width).toInt().coerceAtLeast(2)
                    }
                    val s = if (b.width == w && b.height == h) b else Bitmap.createScaledBitmap(b, w, h, true)
                    val px = IntArray(w * h)
                    s.getPixels(px, 0, w, 0, 0, w, h)
                    if (s !== b) s.recycle()
                    b.recycle()
                    val e = enc ?: GifEncoder(out, w, h, (100.0 / fps).roundToInt()).also { enc = it }
                    e.quadro(px)
                    aoProgresso((i + 1).toFloat() / total)
                }
                (enc ?: throw IllegalStateException(tr("não foi possível ler as imagens desse trecho"))).terminar()
            }
        } catch (e: Exception) {
            arq.delete()
            throw e
        } finally {
            r.release()
        }
        return arq
    }
}
