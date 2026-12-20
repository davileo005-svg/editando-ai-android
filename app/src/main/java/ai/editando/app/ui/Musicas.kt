package ai.editando.app.ui

import ai.editando.app.tr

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
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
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
        "animada" to tr("Animada"), "calma" to tr("Calma"), "epica" to tr("Épica"), "lofi" to tr("Lo-fi"), "motivacional" to tr("Motivacional"),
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

    // Cópia das músicas no GitHub do app (mais confiável); o site original fica de reserva.
    private const val ESPELHO = "https://github.com/davileo005-svg/editando-ai-android/releases/download/musicas/"

    private fun baixarDe(url: String, f: File) {
        val tmp = File(f.path + ".part")
        val c = URL(url).openConnection() as HttpURLConnection
        c.instanceFollowRedirects = true
        c.connectTimeout = 15_000
        c.readTimeout = 30_000
        c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) Editando.ai")
        try {
            if (c.responseCode !in 200..299) throw java.io.IOException("erro " + c.responseCode)
            c.inputStream.use { i -> tmp.outputStream().use { i.copyTo(it) } }
        } finally {
            c.disconnect()
        }
        tmp.renameTo(f)
    }

    fun baixar(ctx: Context, m: Musica): File {
        val f = File(pasta(ctx), m.id)
        if (f.exists() && f.length() > 10_000) return f
        var erro: Exception? = null
        for (u in listOf(ESPELHO + m.id, m.url)) {
            try {
                baixarDe(u, f)
                if (f.length() > 10_000) return f
                f.delete()
            } catch (e: Exception) {
                erro = e
            }
        }
        throw erro ?: java.io.IOException(tr("música indisponível"))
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

    fun arquivoParaOuvir(ctx: Context, pr: Projeto, lista: List<Musica>): File? = when (pr.faixaMusica) {
        "importada" -> importada(ctx).takeIf { it.exists() }
        "auto" -> lista.firstOrNull { it.clima == pr.climaMusica }?.let { baixar(ctx, it) }
        else -> lista.firstOrNull { it.id == pr.faixaMusica }?.let { baixar(ctx, it) }
    }
}

@Composable
fun PainelMusica(pr: Projeto) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    LinhaSwitch(tr("Música de fundo"), tr("Trilhas livres de direitos autorais"), pr.musica) { pr.musica = it }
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

    Text(tr("Clima"), color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 8.dp))
    Pilulas(Musicas.CLIMAS, pr.climaMusica) {
        pr.climaMusica = it
        if (pr.faixaMusica != "importada") pr.faixaMusica = "auto"
        parar()
    }
    Text(tr("Música"), color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 8.dp))
    val opcoes = buildList {
        add("auto" to tr("Surpresa (não repete)"))
        if (temImportada) add("importada" to tr("Minha música"))
        catalogo.filter { it.clima == pr.climaMusica }.forEach { add(it.id to it.nome) }
    }
    Pilulas(opcoes, pr.faixaMusica) {
        pr.faixaMusica = it
        parar()
    }
    val escopo = rememberCoroutineScope()
    var aviso by remember { mutableStateOf("") }
    val carregando = tr("Carregando a música...")
    Row {
        TextButton(onClick = {
            if (tocador != null || aviso == carregando) {
                parar()
                aviso = ""
            } else {
                aviso = carregando
                escopo.launch {
                    val arq = withContext(Dispatchers.IO) {
                        try {
                            Musicas.arquivoParaOuvir(ctx, pr, catalogo)
                        } catch (_: Exception) {
                            null
                        }
                    }
                    if (aviso != carregando) return@launch
                    if (arq == null) {
                        aviso = tr("Não deu para carregar a música. Confira a internet.")
                        return@launch
                    }
                    try {
                        tocador = MediaPlayer().apply {
                            setDataSource(arq.absolutePath)
                            setOnCompletionListener { parar() }
                            prepare()
                            start()
                        }
                        aviso = ""
                    } catch (_: Exception) {
                        parar()
                        aviso = tr("Não deu para tocar esta música.")
                    }
                }
            }
        }) { Text(if (tocador != null) tr("Parar") else if (aviso == carregando) tr("Cancelar") else tr("Ouvir"), color = p.roxoTexto) }
        TextButton(onClick = { importar.launch("audio/*") }) { Text(tr("Importar do celular"), color = p.roxoTexto) }
    }
    if (aviso.isNotEmpty()) Text(aviso, color = p.textoSuave, fontSize = 13.sp)
    LinhaSlider(tr("Volume da música"), pr.volumeMusica, { pr.volumeMusica = it })
    LinhaSwitch(tr("Abaixar quando falar"), tr("A música fica baixinha enquanto você fala"), pr.abaixarMusica) { pr.abaixarMusica = it }
}
