package ai.editando.app.ui

import ai.editando.app.Preferencias
import ai.editando.app.Whisper
import ai.editando.app.tr
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.text.format.DateUtils
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * A edição em andamento, guardada sozinha enquanto a pessoa mexe. Saiu sem querer, o celular desligou ou o app
 * fechou: está tudo aqui, do jeito que estava.
 */
object Rascunhos {
    /** O rascunho que estava aberto. Se o app fechar sozinho, ele oferece para continuar. */
    const val ABERTO = "rascunho_aberto"
    private const val GUARDA = 30

    class Aberto(
        val video: String?, val palavras: List<Whisper.Palavra>?, val opcoes: JSONObject,
        /** Escolhidos que ainda estavam sendo juntados quando o app fechou. */
        val chegando: List<String>, val editarSozinho: Boolean, val novas: Set<Int>,
    )

    class Resumo(val id: String, val quando: Long, val videos: Int, val fotos: Int, val capa: String, val capaFoto: Boolean)

    private fun pasta(ctx: Context) = File(ctx.filesDir, "rascunhos").apply { mkdirs() }
    private fun arquivo(ctx: Context, id: String) = File(pasta(ctx), "$id.json")

    fun novoId() = "r" + System.currentTimeMillis()

    /** O rascunho em texto, ou nulo quando ainda não tem nada para guardar. */
    fun texto(pr: Projeto, video: String?): String? {
        if (video == null && pr.chegando.isEmpty()) return null
        val o = JSONObject()
        if (video != null) o.put("video", video)
        o.put("opcoes", pr.paraJson())
        val ps = pr.palavras
        if (ps != null && pr.videoTranscrito == video) o.put("palavras", MemoriaFala.paraJson(ps))
        if (pr.chegando.isNotEmpty()) o.put("chegando", JSONArray(pr.chegando))
        if (pr.editarSozinho) o.put("sozinho", true)
        if (pr.midiasNovas.isNotEmpty()) o.put("novas", JSONArray(pr.midiasNovas.toList()))
        return o.toString()
    }

    @Synchronized
    fun gravar(ctx: Context, id: String, texto: String) {
        try {
            gravarInteiro(arquivo(ctx, id), texto)
            pasta(ctx).listFiles { f -> f.name.endsWith(".json") }?.sortedByDescending { it.lastModified() }?.drop(GUARDA)?.forEach { it.delete() }
        } catch (_: Exception) {
        }
    }

    fun abrir(ctx: Context, id: String): Aberto? = try {
        val o = JSONObject(arquivo(ctx, id).readText())
        val ch = o.optJSONArray("chegando")
        val nv = o.optJSONArray("novas")
        Aberto(
            o.optString("video", "").ifEmpty { null }, o.optJSONArray("palavras")?.let { MemoriaFala.deJson(it) }, o.optJSONObject("opcoes") ?: JSONObject(),
            if (ch == null) emptyList() else (0 until ch.length()).map { ch.getString(it) }, o.optBoolean("sozinho"),
            if (nv == null) emptySet() else (0 until nv.length()).map { nv.getInt(it) }.toSet(),
        )
    } catch (_: Exception) {
        null
    }

    fun existe(ctx: Context, id: String) = id.isNotEmpty() && arquivo(ctx, id).exists()

    @Synchronized
    fun apagar(ctx: Context, id: String) { try { arquivo(ctx, id).delete() } catch (_: Exception) {} }

    fun listar(ctx: Context): List<Resumo> = (pasta(ctx).listFiles { f -> f.name.endsWith(".json") } ?: emptyArray()).sortedByDescending { it.lastModified() }.mapNotNull { f ->
        try {
            val o = JSONObject(f.readText())
            val ms = Midia.lista(o.optJSONObject("opcoes")?.optJSONArray("midias"))
            val ch = o.optJSONArray("chegando")
            val primeira = ms.firstOrNull()
            Resumo(
                f.name.removeSuffix(".json"), f.lastModified(),
                if (ms.isEmpty()) maxOf(1, ch?.length() ?: 1) else ms.count { !it.foto }, ms.count { it.foto },
                primeira?.uri ?: o.optString("video", "").ifEmpty { ch?.optString(0) ?: "" }, primeira?.foto == true,
            )
        } catch (_: Exception) {
            null
        }
    }

    /** A primeira cena, para a pessoa reconhecer a edição. */
    fun capa(ctx: Context, r: Resumo, lado: Int = 260): Bitmap? = try {
        if (r.capaFoto) Juncao.foto(r.capa, lado) else {
            val m = MediaMetadataRetriever()
            try {
                m.setDataSource(ctx, Uri.parse(r.capa))
                m.getFrameAtTime(700_000)?.let { Juncao.reduzir(it, lado) }
            } finally {
                m.release()
            }
        }
    } catch (_: Exception) {
        null
    }

    /** O vídeo ou a foto da capa ainda está no aparelho? Só abre e fecha o arquivo. Chamar fora da tela principal. */
    fun origemExiste(ctx: Context, r: Resumo): Boolean = try {
        val u = Uri.parse(r.capa)
        when (u.scheme) {
            null -> File(r.capa).exists()
            "file" -> File(u.path.orEmpty()).exists()
            else -> ctx.contentResolver.openAssetFileDescriptor(u, "r")?.use { true } ?: false
        }
    } catch (e: Exception) {
        Log.w("Rascunhos", "o original do rascunho não abriu", e)
        false
    }
}

/** O nome que o rascunho mostra (ele não tem título próprio). */
fun tituloDoRascunho(r: Rascunhos.Resumo): String {
    val n = r.videos + r.fotos
    return if (n == 1) tr("1 vídeo") else if (r.fotos == 0) tr("{0} vídeos", n) else tr("{0} cenas", n)
}

/** O nome no cartão do Início: "Vídeo de hoje, 18:18" ou "Vídeo de 27/12". */
fun nomeDoRascunho(quando: Long): String {
    fun escrito(formato: String) = SimpleDateFormat(formato, ai.editando.app.Idioma.locale()).format(Date(quando))
    return if (DateUtils.isToday(quando)) tr("Vídeo de hoje, {0}", escrito("HH:mm")) else tr("Vídeo de {0}", escrito(tr("dd/MM")))
}

/** Confirma antes de apagar um rascunho. */
@Composable
fun ConfirmarApagarRascunho(aoApagar: () -> Unit, aoCancelar: () -> Unit) {
    val p = LocalPaleta.current
    AlertDialog(
        onDismissRequest = aoCancelar,
        title = { Text(tr("Apagar este rascunho?")) },
        text = { Text(tr("A edição sai do app. Os seus vídeos e fotos continuam na galeria.")) },
        confirmButton = { TextButton(onClick = aoApagar) { Text(tr("Apagar"), color = p.erroTexto) } },
        dismissButton = { TextButton(onClick = aoCancelar) { Text(tr("Cancelar"), color = p.roxoTexto) } },
        containerColor = p.superficie, titleContentColor = p.texto, textContentColor = p.textoSuave,
    )
}

/** O app fechou no meio de uma edição: pergunta se a pessoa quer continuar de onde parou. */
@Composable
fun AvisoContinuar(prefs: Preferencias, aoContinuar: (String) -> Unit) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    var id by remember { mutableStateOf(prefs.texto(Rascunhos.ABERTO, "").takeIf { Rascunhos.existe(ctx, it) }) }
    val r = id ?: return
    fun fechar() { id = null; prefs.mudar(Rascunhos.ABERTO, "") }
    AlertDialog(
        onDismissRequest = { fechar() },
        title = { Text(tr("Continuar a edição?")) },
        text = { Text(tr("Você estava no meio de um vídeo quando o app fechou. Está tudo guardado.")) },
        confirmButton = { TextButton(onClick = { id = null; aoContinuar(r) }) { Text(tr("Continuar"), color = p.roxoTexto, fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = { fechar() }) { Text(tr("Agora não"), color = p.textoSuave) } },
        containerColor = p.superficie, titleContentColor = p.texto, textContentColor = p.textoSuave,
    )
}
