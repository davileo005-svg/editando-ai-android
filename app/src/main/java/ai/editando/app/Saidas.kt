package ai.editando.app

import android.content.Context
import java.io.File

/**
 * Onde o vídeo fica enquanto está sendo montado, antes de ir para a galeria.
 *
 * Não usa a pasta de cache: o Android pode esvaziar o cache a qualquer momento (pouco espaço,
 * otimização do aparelho), inclusive no meio de uma exportação. A montagem terminava "certo" e,
 * na hora de copiar para a galeria, o arquivo não existia mais (ENOENT).
 */
object Saidas {
    private const val UMA_HORA = 3_600_000L

    fun pasta(ctx: Context): File = File(ctx.noBackupFilesDir, "exportacoes").apply { mkdirs() }

    /** Arquivo novo para uma exportação. Aproveita e apaga sobras de exportações interrompidas. */
    fun nova(ctx: Context, prefixo: String): File {
        val agora = System.currentTimeMillis()
        val p = pasta(ctx)
        p.listFiles()?.forEach {
            if (it.name.endsWith(".mp4") && agora - it.lastModified() > UMA_HORA) it.delete()
        }
        return File(p, prefixo + "_" + agora + ".mp4")
    }

    fun existe(f: File) = f.exists() && f.length() > 0L

    /** Espaço livre no aparelho, em MB (-1 se não der para saber). */
    fun livreMB(ctx: Context): Long = try {
        ctx.filesDir.usableSpace / (1024 * 1024)
    } catch (_: Exception) {
        -1L
    }

    class Falta(val precisaMB: Long, val livreMB: Long)

    /**
     * Confere se cabe o vídeo que vai ser exportado: ele ocupa espaço duas vezes por um instante
     * (o que está sendo montado e a cópia da galeria), mais uma folga. Devolve null se couber.
     */
    fun faltaEspaco(ctx: Context, duracaoS: Double, mbps: Int): Falta? {
        val livre = livreMB(ctx)
        if (livre < 0) return null
        val precisa = (duracaoS * mbps / 8 * 2).toLong() + 300
        return if (livre < precisa) Falta(precisa, livre) else null
    }
}
