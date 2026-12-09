package ai.editando.app.ui

import android.content.Context
import android.media.MediaPlayer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class Musica(val id: String, val nome: String, val clima: String, val url: String)

/** Músicas de fundo livres. A lista fica no GitHub, então dá para adicionar músicas sem atualizar o app. */
object Musicas {
    private const val CATALOGO = "https://raw.githubusercontent.com/davileo005-svg/editando-ai-android/main/musicas.json"
    val CLIMAS = listOf(
        "animada" to "Animada", "calma" to "Calma", "epica" to "Épica", "lofi" to "Lo-fi", "motivacional" to "Motivacional",
    )

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("musicas", Context.MODE_PRIVATE)

    private fun ler(json: String): List<Musica> = try {
        val a = JSONArray(json)
        (0 until a.length()).map {
            val o = a.getJSONObject(it)
            Musica(o.getString("id"), o.getString("nome"), o.getString("clima"), o.getString("url"))
        }
    } catch (_: Exception) {
        emptyList()
    }

    fun salvas(ctx: Context) = ler(prefs(ctx).getString("catalogo", "[]") ?: "[]")

    fun atualizar(ctx: Context): List<Musica> = try {
        val c = URL(CATALOGO).openConnection() as HttpURLConnection
        c.connectTimeout = 10_000
        c.readTimeout = 15_000
        val texto = c.inputStream.bufferedReader().use { it.readText() }
        val lista = ler(texto)
        if (lista.isNotEmpty()) prefs(ctx).edit().putString("catalogo", texto).apply()
        lista.ifEmpty { salvas(ctx) }
    } catch (_: Exception) {
        salvas(ctx)
    }

    private fun pasta(ctx: Context) = File(ctx.filesDir, "musicas").apply { mkdirs() }
    fun importada(ctx: Context) = File(pasta(ctx), "importada")

    private fun baixar(ctx: Context, m: Musica): File {
        val f = File(pasta(ctx), m.id)
        if (f.exists() && f.length() > 10_000) return f
        val tmp = File(f.path + ".part")
        val c = URL(m.url).openConnection() as HttpURLConnection
        c.instanceFollowRedirects = true
        c.connectTimeout = 15_000
        c.readTimeout = 30_000
        c.setRequestProperty("User-Agent", "Editando.ai")
        c.inputStream.use { i -> tmp.outputStream().use { i.copyTo(it) } }
        tmp.renameTo(f)
        return f
    }

    /** Música escolhida (ou sorteada sem repetir a última) já baixada no aparelho. */
    fun obter(ctx: Context, pr: Projeto): File? {
        if (pr.faixaMusica == "importada") return importada(ctx).takeIf { it.exists() }
        val lista = salvas(ctx).ifEmpty { atualizar(ctx) }
        val m = if (pr.faixaMusica != "auto") {
            lista.firstOrNull { it.id == pr.faixaMusica }
        } else {
            val doClima = lista.filter { it.clima == pr.climaMusica }.ifEmpty { lista }
            val ultima = prefs(ctx).getString("ultima", "")
            doClima.filter { it.id != ultima }.ifEmpty { doClima }.randomOrNull()
        } ?: return null
        prefs(ctx).edit().putString("ultima", m.id).apply()
        return baixar(ctx, m)
    }

    fun fonteParaOuvir(ctx: Context, pr: Projeto, lista: List<Musica>): String? = when (pr.faixaMusica) {
        "importada" -> importada(ctx).takeIf { it.exists() }?.absolutePath
        "auto" -> lista.firstOrNull { it.clima == pr.climaMusica }?.url
        else -> lista.firstOrNull { it.id == pr.faixaMusica }?.url
    }
}

@Composable
fun PainelMusica(pr: Projeto) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    LinhaSwitch("Música de fundo", "Trilhas livres de direitos autorais", pr.musica) { pr.musica = it }
    if (!pr.musica) return

    var catalogo by remember { mutableStateOf(Musicas.salvas(ctx)) }
    var temImportada by remember { mutableStateOf(Musicas.importada(ctx).exists()) }
    var tocador by remember { mutableStateOf<MediaPlayer?>(null) }
    LaunchedEffect(Unit) { catalogo = withContext(Dispatchers.IO) { Musicas.atualizar(ctx) } }
    DisposableEffect(Unit) { onDispose { tocador?.release() } }

    fun parar() {
        tocador?.release()
        tocador = null
    }

    val importar = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            try {
                ctx.contentResolver.openInputStream(uri)?.use { i -> Musicas.importada(ctx).outputStream().use { i.copyTo(it) } }
                temImportada = true
                pr.faixaMusica = "importada"
            } catch (_: Exception) {
            }
        }
    }

    Text("Clima", color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 8.dp))
    Pilulas(Musicas.CLIMAS, pr.climaMusica) {
        pr.climaMusica = it
        if (pr.faixaMusica != "importada") pr.faixaMusica = "auto"
        parar()
    }
    Text("Música", color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 8.dp))
    val opcoes = buildList {
        add("auto" to "Surpresa (não repete)")
        if (temImportada) add("importada" to "Minha música")
        catalogo.filter { it.clima == pr.climaMusica }.forEach { add(it.id to it.nome) }
    }
    Pilulas(opcoes, pr.faixaMusica) {
        pr.faixaMusica = it
        parar()
    }
    Row {
        TextButton(onClick = {
            if (tocador != null) parar() else {
                val fonte = Musicas.fonteParaOuvir(ctx, pr, catalogo) ?: return@TextButton
                try {
                    tocador = MediaPlayer().apply {
                        setDataSource(fonte)
                        setOnPreparedListener { it.start() }
                        setOnCompletionListener { parar() }
                        prepareAsync()
                    }
                } catch (_: Exception) {
                    parar()
                }
            }
        }) { Text(if (tocador != null) "Parar" else "Ouvir", color = p.roxoTexto) }
        TextButton(onClick = { importar.launch("audio/*") }) { Text("Importar do celular", color = p.roxoTexto) }
    }
    LinhaSlider("Volume da música", pr.volumeMusica, { pr.volumeMusica = it })
    LinhaSwitch("Abaixar quando falar", "A música fica baixinha enquanto você fala", pr.abaixarMusica) { pr.abaixarMusica = it }
}
