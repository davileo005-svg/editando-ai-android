package ai.editando.app.kit

import ai.editando.app.tr

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class TipoArquivo(val pasta: String, val mimeBase: String) {
    Audio(Environment.DIRECTORY_MUSIC, "audio/"),
    Video(Environment.DIRECTORY_MOVIES, "video/"),
    Imagem(Environment.DIRECTORY_PICTURES, "image/"),
}

/** Um arquivo pronto, já salvo onde a pessoa encontra (Música, Filmes ou Imagens / Editando.ai). */
data class ArquivoSalvo(val uri: Uri, val nome: String, val mime: String, val tamanho: Long, val ondeFica: String)

object Galeria {
    fun nomeBase(prefixo: String): String =
        prefixo + " " + SimpleDateFormat("yyyy-MM-dd HH-mm-ss", Locale.US).format(Date())

    /** Copia o arquivo temporário para a pasta pública do celular e apaga o temporário. */
    fun salvar(ctx: Context, arq: File, nome: String, tipo: TipoArquivo, mime: String): ArquivoSalvo {
        val tamanho = arq.length()
        val pastaTexto = when (tipo) {
            TipoArquivo.Audio -> tr("Música › Editando.ai")
            TipoArquivo.Video -> tr("Filmes › Editando.ai")
            TipoArquivo.Imagem -> tr("Imagens › Editando.ai")
        }
        val uri: Uri = if (Build.VERSION.SDK_INT >= 29) {
            val cr = ctx.contentResolver
            val colecao = when (tipo) {
                TipoArquivo.Audio -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                TipoArquivo.Video -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                TipoArquivo.Imagem -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            }
            val v = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, nome)
                put(MediaStore.MediaColumns.MIME_TYPE, mime)
                put(MediaStore.MediaColumns.RELATIVE_PATH, tipo.pasta + "/Editando.ai")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val u = cr.insert(colecao, v) ?: throw IllegalStateException(tr("não foi possível criar o arquivo no celular"))
            try {
                cr.openOutputStream(u)!!.use { o -> arq.inputStream().use { it.copyTo(o, 1 shl 16) } }
            } catch (e: Exception) {
                try { cr.delete(u, null, null) } catch (_: Exception) {}
                throw e
            }
            v.clear()
            v.put(MediaStore.MediaColumns.IS_PENDING, 0)
            cr.update(u, v, null, null)
            u
        } else {
            val pasta = File(ctx.getExternalFilesDir(tipo.pasta), "Editando.ai").apply { mkdirs() }
            val destino = File(pasta, nome)
            arq.copyTo(destino, overwrite = true)
            FileProvider.getUriForFile(ctx, ctx.packageName + ".arquivos", destino)
        }
        arq.delete()
        return ArquivoSalvo(uri, nome, mime, tamanho, pastaTexto)
    }

    fun compartilhar(ctx: Context, a: ArquivoSalvo) {
        val envio = Intent(Intent.ACTION_SEND)
            .setType(a.mime)
            .putExtra(Intent.EXTRA_STREAM, a.uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        try {
            ctx.startActivity(Intent.createChooser(envio, tr("Enviar para")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
        }
    }

    fun abrir(ctx: Context, a: ArquivoSalvo) {
        try {
            ctx.startActivity(
                Intent(Intent.ACTION_VIEW)
                    .setDataAndType(a.uri, a.mime)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        } catch (_: Exception) {
        }
    }

    /** Pasta de trabalho temporária (apagada quando a ferramenta fecha). */
    fun temporaria(ctx: Context, nome: String): File =
        File(ctx.cacheDir, "kit/${nome}").apply { deleteRecursively(); mkdirs() }
}
