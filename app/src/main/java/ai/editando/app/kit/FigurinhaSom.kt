package ai.editando.app.kit

import ai.editando.app.tr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.MatrixTransformation
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.TextureOverlay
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
import com.google.common.collect.ImmutableList
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Figurinha com som: um vídeo quadrado 512x512 de até 5 s, com o áudio.
 * O WhatsApp ainda não deixa outros apps colocarem som nos pacotes de figurinhas,
 * então a pessoa importa esse vídeo pelo "Criar figurinha" do próprio WhatsApp
 * (que mantém o áudio original).
 */
object FigurinhaSom {
    const val MAX_SEGUNDOS = 5.0
    val FUNDOS = listOf("branco" to tr("Fundo branco"), "preto" to tr("Fundo preto"))

    fun corFundo(id: String): Int = if (id == "preto") android.graphics.Color.BLACK else android.graphics.Color.WHITE

    private class Mascara(private val b: Bitmap) : BitmapOverlay() {
        override fun getBitmap(presentationTimeUs: Long): Bitmap = b
    }

    /**
     * Faz o vídeo da figurinha com som. Chamar fora da thread principal (espera terminar).
     * - De um vídeo: [video] com o trecho [inicio]–[fim] e o som dele.
     * - De uma foto: [imagem] (a figurinha já montada) com o áudio de [audio] a partir de [inicioAudio].
     */
    fun gerar(
        ctx: Context,
        saida: File,
        ajuste: AjusteFigurinha,
        fundo: String,
        video: Uri?,
        larguraFonte: Float,
        alturaFonte: Float,
        inicio: Double,
        fim: Double,
        imagem: Bitmap?,
        audio: Uri?,
        inicioAudio: Double,
        duracaoAudio: Double,
        aoProgresso: (Float) -> Unit,
        cancelado: () -> Boolean,
    ) {
        val principal = Handler(Looper.getMainLooper())
        val composicao: Composition = if (video != null) {
            val ini = (inicio * 1000).toLong()
            val fi = (minOf(fim, inicio + MAX_SEGUNDOS) * 1000).toLong()
            val item = MediaItem.Builder()
                .setUri(video)
                .setClippingConfiguration(MediaItem.ClippingConfiguration.Builder().setStartPositionMs(ini).setEndPositionMs(fi).build())
                .build()
            val livre = ajuste.forma == "livre"
            val k = Figurinhas.escalaVideo(ajuste)
            val (tx, ty) = Figurinhas.deslocamentoVideo(ajuste)
            val mascara = Figurinhas.mascara(larguraFonte, alturaFonte, ajuste, corFundo(fundo))
            val efeitos = listOf(
                Presentation.createForWidthAndHeight(
                    Figurinhas.TAMANHO, Figurinhas.TAMANHO,
                    if (livre) Presentation.LAYOUT_SCALE_TO_FIT else Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP,
                ),
                MatrixTransformation { _ -> Matrix().apply { postScale(k, k); postTranslate(tx, ty) } },
                OverlayEffect(ImmutableList.of<TextureOverlay>(Mascara(mascara))),
            )
            val editado = EditedMediaItem.Builder(item).setEffects(Effects(listOf(), efeitos)).build()
            Composition.Builder(EditedMediaItemSequence.Builder(editado).build()).build()
        } else {
            val img = imagem ?: throw IllegalStateException(tr("Escolha uma foto."))
            val som = audio ?: throw IllegalStateException(tr("Escolha um áudio para a figurinha."))
            // a figurinha já montada, em cima da cor de fundo (vídeo não tem transparência)
            val quadro = Bitmap.createBitmap(Figurinhas.TAMANHO, Figurinhas.TAMANHO, Bitmap.Config.ARGB_8888)
            Canvas(quadro).apply {
                drawColor(corFundo(fundo))
                drawBitmap(img, 0f, 0f, null)
            }
            val png = File(saida.parentFile, "figurinha_som.png")
            png.outputStream().use { quadro.compress(Bitmap.CompressFormat.PNG, 100, it) }
            quadro.recycle()
            val dur = duracaoAudio.coerceIn(0.5, MAX_SEGUNDOS)
            val itemImg = EditedMediaItem.Builder(
                MediaItem.Builder().setUri(Uri.fromFile(png)).setImageDurationMs((dur * 1000).toLong()).build(),
            ).setFrameRate(30)
                .setEffects(Effects(listOf(), listOf(Presentation.createForWidthAndHeight(Figurinhas.TAMANHO, Figurinhas.TAMANHO, Presentation.LAYOUT_SCALE_TO_FIT))))
                .build()
            val ini = (inicioAudio * 1000).toLong()
            val itemSom = EditedMediaItem.Builder(
                MediaItem.Builder()
                    .setUri(som)
                    .setClippingConfiguration(MediaItem.ClippingConfiguration.Builder().setStartPositionMs(ini).setEndPositionMs(ini + (dur * 1000).toLong()).build())
                    .build(),
            ).setRemoveVideo(true).build()
            Composition.Builder(
                EditedMediaItemSequence.Builder(itemImg).build(),
                EditedMediaItemSequence.Builder(itemSom).build(),
            ).build()
        }

        val fim0 = CountDownLatch(1)
        var erro: Exception? = null
        var transformer: Transformer? = null
        principal.post {
            try {
                val t = Transformer.Builder(ctx)
                    .setVideoMimeType(MimeTypes.VIDEO_H264)
                    .setAudioMimeType(MimeTypes.AUDIO_AAC)
                    .setEncoderFactory(
                        DefaultEncoderFactory.Builder(ctx)
                            .setRequestedVideoEncoderSettings(VideoEncoderSettings.Builder().setBitrate(1_500_000).build())
                            .build(),
                    )
                    .addListener(object : Transformer.Listener {
                        override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                            fim0.countDown()
                        }

                        override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                            erro = exportException
                            fim0.countDown()
                        }
                    })
                    .build()
                transformer = t
                t.start(composicao, saida.absolutePath)
            } catch (e: Exception) {
                erro = e
                fim0.countDown()
            }
        }
        while (!fim0.await(300, TimeUnit.MILLISECONDS)) {
            if (cancelado()) {
                principal.post { try { transformer?.cancel() } catch (_: Exception) {} }
                saida.delete()
                throw CanceladoException()
            }
            principal.post {
                val t = transformer ?: return@post
                val ph = ProgressHolder()
                try {
                    if (t.getProgress(ph) == Transformer.PROGRESS_STATE_AVAILABLE) aoProgresso(ph.progress / 100f)
                } catch (_: Exception) {
                }
            }
        }
        if (erro != null) {
            saida.delete()
            throw IllegalStateException(tr("Não deu para fazer a figurinha com som neste celular ({0}).", erro?.message ?: "erro no vídeo"))
        }
    }
}
