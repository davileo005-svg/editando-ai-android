package ai.editando.app.kit

import android.content.ContentProvider
import android.content.ContentValues
import android.content.UriMatcher
import android.content.res.AssetFileDescriptor
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.File
import java.io.FileNotFoundException

/**
 * Entrega os pacotes de figurinhas para o WhatsApp, no formato que ele pede
 * (o mesmo do exemplo oficial do WhatsApp para apps de figurinhas).
 */
class FigurinhasProvider : ContentProvider() {
    private lateinit var autoridade: String
    private val busca = UriMatcher(UriMatcher.NO_MATCH)

    override fun onCreate(): Boolean {
        autoridade = autoridadeDe(context!!.packageName)
        busca.addURI(autoridade, METADATA, TODOS)
        busca.addURI(autoridade, "$METADATA/*", UM)
        busca.addURI(autoridade, "$STICKERS/*", FIGURINHAS)
        busca.addURI(autoridade, "$STICKERS_ASSET/*/*", ARQUIVO)
        return true
    }

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor? {
        val ctx = context ?: return null
        return when (busca.match(uri)) {
            TODOS -> metadados(Pacotes.listar(ctx).filter { it.arquivos.size >= Pacotes.MINIMO })
            UM -> metadados(listOfNotNull(Pacotes.pacote(ctx, uri.lastPathSegment ?: "")))
            FIGURINHAS -> {
                val c = MatrixCursor(arrayOf("sticker_file_name", "sticker_emoji", "sticker_accessibility_text"))
                Pacotes.pacote(ctx, uri.lastPathSegment ?: "")?.arquivos?.forEach { c.addRow(arrayOf(it, "😀", "Figurinha")) }
                c.setNotificationUri(ctx.contentResolver, uri)
                c
            }
            else -> throw IllegalArgumentException("Endereço desconhecido: $uri")
        }
    }

    private fun metadados(pacotes: List<Pacotes.Pacote>): Cursor {
        val c = MatrixCursor(
            arrayOf(
                "sticker_pack_identifier", "sticker_pack_name", "sticker_pack_publisher", "sticker_pack_icon",
                "android_play_store_link", "ios_app_download_link", "sticker_pack_publisher_email",
                "sticker_pack_publisher_website", "sticker_pack_privacy_policy_website",
                "sticker_pack_license_agreement_website", "image_data_version",
                "whatsapp_will_not_cache_stickers", "animated_sticker_pack",
            ),
        )
        for (p in pacotes) {
            c.addRow(
                arrayOf<Any>(
                    p.id, p.nome, "Editando.ai", Pacotes.NOME_ICONE,
                    "", "", "", "", "", "",
                    p.versao.toString(), 0, if (p.animado) 1 else 0,
                ),
            )
        }
        return c
    }

    override fun openAssetFile(uri: Uri, mode: String): AssetFileDescriptor? {
        val ctx = context ?: return null
        if (busca.match(uri) != ARQUIVO) throw FileNotFoundException(uri.toString())
        val seg = uri.pathSegments
        if (seg.size != 3) throw FileNotFoundException(uri.toString())
        val id = seg[1]
        val nome = seg[2]
        // só arquivos de dentro da pasta do pacote
        if (id.contains('/') || id.contains("..") || nome.contains('/') || nome.contains("..")) throw FileNotFoundException(uri.toString())
        if (!(nome.endsWith(".webp") || nome.endsWith(".png"))) throw FileNotFoundException(uri.toString())
        val raiz = Pacotes.raiz(ctx).canonicalFile
        val f = File(File(raiz, id), nome).canonicalFile
        if (!f.path.startsWith(raiz.path + File.separator) || !f.isFile) throw FileNotFoundException(uri.toString())
        return AssetFileDescriptor(ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY), 0, f.length())
    }

    override fun getType(uri: Uri): String? = when (busca.match(uri)) {
        TODOS -> "vnd.android.cursor.dir/vnd.$autoridade.$METADATA"
        UM -> "vnd.android.cursor.item/vnd.$autoridade.$METADATA"
        FIGURINHAS -> "vnd.android.cursor.dir/vnd.$autoridade.$STICKERS"
        ARQUIVO -> if (uri.lastPathSegment?.endsWith(".png") == true) "image/png" else "image/webp"
        else -> null
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? = throw UnsupportedOperationException()
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = throw UnsupportedOperationException()
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = throw UnsupportedOperationException()

    companion object {
        private const val METADATA = "metadata"
        private const val STICKERS = "stickers"
        private const val STICKERS_ASSET = "stickers_asset"
        private const val TODOS = 1
        private const val UM = 2
        private const val FIGURINHAS = 3
        private const val ARQUIVO = 4
        fun autoridadeDe(pacoteApp: String) = "$pacoteApp.figurinhas"
    }
}
