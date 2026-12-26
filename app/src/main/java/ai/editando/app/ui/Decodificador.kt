package ai.editando.app.ui

import ai.editando.app.tr
import android.content.Context
import android.os.SystemClock
import android.view.Surface
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.util.Clock
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.transformer.AssetLoader
import androidx.media3.transformer.Codec
import androidx.media3.transformer.DefaultAssetLoaderFactory
import androidx.media3.transformer.DefaultDecoderFactory
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.VideoEncoderSettings

/**
 * Abre o vídeo original na exportação sem desistir na primeira.
 *
 * O celular tem poucos "leitores de vídeo" no chip, e cada corte do vídeo abre um novo. Se o chip ainda está
 * ocupado (a prévia acabou de fechar, ou o corte anterior ainda não soltou), abrir falha na hora mesmo com o
 * vídeo perfeito. Aqui: espera um pouquinho e tenta de novo; se continuar, usa o leitor por programa, que é
 * mais lento, mas não depende do chip.
 */
class DecodificadorTeimoso(ctx: Context, private val soPrograma: Boolean) : Codec.DecoderFactory {
    // Prioridade máxima: a padrão da biblioteca deixa o Android tomar o leitor no meio da exportação.
    private val normal = DefaultDecoderFactory.Builder(ctx)
        .setEnableDecoderFallback(true)
        .setCodecPriority(C.PRIORITY_MAX)
        .build()
    private val programa = DefaultDecoderFactory.Builder(ctx)
        .setEnableDecoderFallback(true)
        .setCodecPriority(C.PRIORITY_MAX)
        .setMediaCodecSelector(
            MediaCodecSelector { mime, seguro, tunel ->
                // os que não usam o chip primeiro; os outros ficam de reserva
                MediaCodecSelector.DEFAULT.getDecoderInfos(mime, seguro, tunel).sortedBy { if (it.hardwareAccelerated) 1 else 0 }
            },
        )
        .build()

    override fun createForAudioDecoding(format: Format): Codec = insistir { normal.createForAudioDecoding(format) }

    override fun createForVideoDecoding(format: Format, outputSurface: Surface, requestSdrToneMapping: Boolean): Codec {
        if (soPrograma) return insistir { programa.createForVideoDecoding(format, outputSurface, requestSdrToneMapping) }
        return try {
            insistir { normal.createForVideoDecoding(format, outputSurface, requestSdrToneMapping) }
        } catch (_: ExportException) {
            programa.createForVideoDecoding(format, outputSurface, requestSdrToneMapping)
        }
    }

    private fun insistir(abrir: () -> Codec): Codec {
        var ultimo: ExportException? = null
        for (espera in longArrayOf(0, 150, 400, 900)) {
            if (espera > 0) SystemClock.sleep(espera)
            try {
                return abrir()
            } catch (e: ExportException) {
                ultimo = e
            }
        }
        throw ultimo!!
    }
}

/** Leitura do vídeo original para o Transformer, com o decodificador que insiste. */
fun leitorDeVideo(ctx: Context, soPrograma: Boolean): AssetLoader.Factory =
    DefaultAssetLoaderFactory(ctx, DecodificadorTeimoso(ctx, soPrograma), Clock.DEFAULT)

/** Gravação do vídeo final, também com prioridade máxima. */
/** [chave]: de quantos em quantos segundos vai um quadro inteiro (pouco = dá para pular pelo vídeo sem engasgar). */
fun gravadorDeVideo(ctx: Context, bitsPorSegundo: Int, chave: Float = 1f): Codec.EncoderFactory =
    DefaultEncoderFactory.Builder(ctx)
        .setCodecPriority(C.PRIORITY_MAX)
        .setRequestedVideoEncoderSettings(VideoEncoderSettings.Builder().setBitrate(bitsPorSegundo).setiFrameIntervalSeconds(chave).build())
        .build()

/** O erro foi para ler o vídeo original? (aí o certo é trocar o leitor, não tirar os efeitos) */
fun erroDeLeitura(e: ExportException) = e.errorCode in 3000..3999

/** O motivo da falha numa frase que qualquer pessoa entende. O texto técnico vai só no relatório. */
fun motivoSimples(e: ExportException): String = when (e.errorCode) {
    ExportException.ERROR_CODE_IO_FILE_NOT_FOUND, ExportException.ERROR_CODE_IO_NO_PERMISSION ->
        tr("não consegui abrir o vídeo original. Ele pode ter sido apagado, movido ou estar só na nuvem. Escolha o vídeo de novo.")
    in 2000..2999 -> tr("não consegui ler o vídeo original até o fim. Escolha o vídeo de novo por \"Arquivos do celular\".")
    in 3000..3999 -> tr("o celular não conseguiu ler este vídeo. Feche os outros apps (câmera, TikTok, YouTube) e tente de novo.")
    in 4000..4999 -> tr("o celular não conseguiu gravar o vídeo nesta qualidade. Em Ajustes, escolha 720p e tente de novo.")
    in 5000..5999 -> tr("o celular não aguentou os efeitos deste vídeo. Tire algum efeito ou escolha 720p em Ajustes.")
    in 7000..7999 -> tr("o celular parou de responder no meio. Feche os outros apps e tente de novo.")
    else -> tr("algo deu errado no meio do caminho. Tente de novo.")
}

/** O mesmo para as falhas antes de exportar (abrir o vídeo, ouvir a fala, montar). */
fun motivoSimplesGeral(e: Throwable): String = when (e) {
    is ExportException -> motivoSimples(e)
    is SecurityException, is java.io.FileNotFoundException ->
        tr("não consegui abrir o vídeo original. Ele pode ter sido apagado, movido ou estar só na nuvem. Escolha o vídeo de novo.")
    is OutOfMemoryError -> tr("faltou memória no celular. Feche os outros apps ou use um vídeo mais curto.")
    is java.net.UnknownHostException, is java.net.SocketTimeoutException, is java.net.ConnectException ->
        tr("sem internet para baixar o que falta. Confira a conexão e tente de novo.")
    else -> tr("algo deu errado no meio do caminho. Tente de novo.")
}
