package ai.editando.app.ui

import ai.editando.app.Preferencias
import ai.editando.app.Whisper
import ai.editando.app.tr
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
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
    fun capa(ctx: Context, r: Resumo): Bitmap? = try {
        if (r.capaFoto) Juncao.foto(r.capa, 260) else {
            val m = MediaMetadataRetriever()
            try {
                m.setDataSource(ctx, Uri.parse(r.capa))
                m.getFrameAtTime(700_000)?.let { Juncao.reduzir(it, 260) }
            } finally {
                m.release()
            }
        }
    } catch (_: Exception) {
        null
    }
}

/** Os rascunhos em fila. Some quando não tem nenhum. */
@Composable
fun FaixaRascunhos(titulo: Boolean = true, aoAbrir: (String) -> Unit) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    var mudou by remember { mutableStateOf(0) }
    val lista by produceState<List<Rascunhos.Resumo>>(emptyList(), mudou) { value = withContext(Dispatchers.IO) { Rascunhos.listar(ctx) } }
    var apagar by remember { mutableStateOf<String?>(null) }
    if (lista.isEmpty()) return
    if (titulo) Secao(tr("Rascunhos"), tr("O app guarda a sua edição sozinho. Toque para continuar."))
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = if (titulo) 0.dp else 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        for (r in lista) {
            val capa by produceState<Bitmap?>(null, r.id, r.capa) { value = withContext(Dispatchers.IO) { Rascunhos.capa(ctx, r) } }
            Column(Modifier.width(124.dp).clip(RoundedCornerShape(16.dp)).clickable { aoAbrir(r.id) }) {
                Box(
                    Modifier.fillMaxWidth().height(164.dp).clip(RoundedCornerShape(16.dp)).background(FundoExemplo).border(1.dp, p.borda, RoundedCornerShape(16.dp)),
                ) {
                    capa?.let { Image(it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                    Box(
                        Modifier.align(Alignment.TopEnd).padding(6.dp).size(34.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.55f)).clickable { apagar = r.id },
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Outlined.DeleteOutline, contentDescription = tr("Apagar rascunho"), tint = Color.White, modifier = Modifier.size(18.dp)) }
                    Row(
                        Modifier.align(Alignment.BottomStart).padding(7.dp).clip(RoundedCornerShape(50)).background(p.roxo).padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Continuar"), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                val n = r.videos + r.fotos
                Text(
                    if (n == 1) tr("1 vídeo") else if (r.fotos == 0) tr("{0} vídeos", n) else tr("{0} cenas", n),
                    color = p.texto, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.padding(top = 7.dp, start = 3.dp),
                )
                Text(
                    SimpleDateFormat(tr("dd/MM 'às' HH:mm"), ai.editando.app.Idioma.locale()).format(Date(r.quando)),
                    color = p.textoSuave, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 3.dp, bottom = 4.dp),
                )
            }
        }
    }
    apagar?.let { id ->
        AlertDialog(
            onDismissRequest = { apagar = null },
            title = { Text(tr("Apagar este rascunho?")) },
            text = { Text(tr("A edição sai do app. Os seus vídeos e fotos continuam na galeria.")) },
            confirmButton = { TextButton(onClick = { Rascunhos.apagar(ctx, id); apagar = null; mudou++ }) { Text(tr("Apagar"), color = p.erroTexto) } },
            dismissButton = { TextButton(onClick = { apagar = null }) { Text(tr("Cancelar"), color = p.roxoTexto) } },
            containerColor = p.superficie, titleContentColor = p.texto, textContentColor = p.textoSuave,
        )
    }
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
