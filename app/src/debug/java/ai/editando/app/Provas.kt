package ai.editando.app

import ai.editando.app.ui.Combinacoes
import ai.editando.app.ui.Exportacao
import ai.editando.app.ui.EstadoPrevia
import ai.editando.app.ui.Ferramenta
import ai.editando.app.ui.ImagemPorCima
import ai.editando.app.ui.MemoriaFala
import ai.editando.app.ui.Parte
import ai.editando.app.ui.Projeto
import ai.editando.app.ui.Rascunhos
import ai.editando.app.ui.TelaEditar
import ai.editando.app.ui.estiloPorId
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import java.io.File
import kotlinx.coroutines.delay
import org.json.JSONObject

/** Edições de verdade com vídeos de exemplo, para conferir pelo computador (só na versão de teste). */
object Provas {
    /** O que o rapaz do vídeo de exemplo "diz", com as pausas do som de mentira. */
    val FALA = listOf(
        "Gente," to 0.25, "olha" to 0.6, "essa" to 0.9, "notícia" to 1.15, "que" to 1.65, "saiu" to 1.85, "hoje." to 2.05,
        "Você" to 2.75, "sabia" to 3.05, "que" to 3.4, "treinar" to 3.6, "todo" to 4.0, "dia" to 4.25, "dá" to 4.5, "resultado?" to 4.7,
        "Salva" to 6.0, "essa" to 6.35, "dica" to 6.6, "e" to 7.0, "começa" to 7.2, "amanhã." to 7.65,
    ).let { l -> l.mapIndexed { i, (w, t) -> Whisper.Palavra(w, t, l.getOrNull(i + 1)?.second?.let { minOf(it, t + 0.5) } ?: (t + 0.5)) } }

    fun arquivo(ctx: Context, id: Int, nome: String): File = File(ctx.filesDir, nome).also { f -> if (!f.exists()) ctx.resources.openRawResource(id).use { e -> f.outputStream().use { e.copyTo(it) } } }
    fun fala(ctx: Context): String = Uri.fromFile(arquivo(ctx, R.raw.prova_fala, "prova_fala.mp4")).toString()
    fun jogo(ctx: Context): String = Uri.fromFile(arquivo(ctx, R.raw.prova_jogo, "prova_jogo.mp4")).toString()
    /** Vídeo deitado, com a pessoa andando de um lado para o outro. As bordas da esquerda e da direita são pintadas. */
    fun deitado(ctx: Context): String = Uri.fromFile(arquivo(ctx, R.raw.prova_deitado, "prova_deitado.mp4")).toString()
    /** Parecido com o que o celular grava: 1080p deitado com a marca de girar, 60 quadros por segundo e som. */
    fun celular(ctx: Context): String = Uri.fromFile(arquivo(ctx, R.raw.prova_celular, "prova_celular.mp4")).toString()
    fun noticia(ctx: Context, de: Double = 0.6, ate: Double = 3.6) =
        ImagemPorCima(1, arquivo(ctx, R.raw.prova_noticia, "prova_noticia.jpg").path, 1000f / 760f, de, ate, y = 0.62f, tamanho = 0.72f)

    /** Um projeto pronto para cada prova. */
    fun projeto(ctx: Context, prefs: Preferencias, qual: Int): Pair<Projeto, String> {
        val pr = Projeto(prefs, "viral")
        val jogo = qual == 3 || qual == 100 + Combinacoes.TODAS.indexOfFirst { it.id == "jogo" }
        val video = if (jogo) jogo(ctx) else if (qual == 5) deitado(ctx) else if (qual == 6) celular(ctx) else fala(ctx)
        pr.palavras = FALA
        pr.videoTranscrito = video
        when {
            // 100 em diante: cada edição pronta; 200 em diante: os estilos principais
            qual in 100..199 -> Combinacoes.TODAS.getOrNull(qual - 100)?.let { Combinacoes.usar(pr, it) }
            qual in 200..299 -> pr.aplicarEstilo(estiloPorId(listOf("viral", "cinematografico", "podcast", "publicitario", "clean")[(qual - 200).coerceIn(0, 4)]))
            qual == 1 -> pr.imagens = listOf(noticia(ctx))
            qual == 2 -> pr.partes = listOf(Parte(1, Parte.TIRAR, 2.6, 5.3), Parte(2, Parte.SEM_LEGENDA, 6.0, 8.6), Parte(3, Parte.EFEITO, 0.0, 2.4, "brilhos", 80f))
            qual == 3 -> pr.palavras = emptyList()
            // a câmera no rosto num vídeo em que não tem ninguém
            qual == 6 -> { pr.seguirRosto = true }
            // vídeo deitado em pé, com o fundo borrado e a câmera no rosto
            qual == 5 -> { pr.fundoFormato = "desfocado"; pr.seguirRosto = true; pr.nivelRosto = "forte"; pr.zoom = true }
            // começa pelo trecho forte, com a chamada do botão de seguir no final
            qual == 4 -> { pr.partes = listOf(Parte(1, Parte.COMECO, 6.0, 8.2)); pr.chamadaFinal = true; pr.textoMarca = "@davi.treina" }
        }
        pr.musica = false
        return pr to video
    }
}

/** O editor inteiro, aberto num rascunho de exemplo. [parado] = segundo em que o vídeo para. */
@Composable
internal fun EditorDeProva(prefs: Preferencias, passo: Int, qual: Int = if (passo == Ferramenta.Imagem.ordinal) 1 else if (passo >= 100) passo else 0, tocando: Boolean = false, voltar: () -> Unit) {
    val ctx = LocalContext.current.applicationContext
    val id = remember {
        val (pr, video) = Provas.projeto(ctx, prefs, qual)
        val o = JSONObject().put("video", video).put("opcoes", pr.paraJson()).put("palavras", MemoriaFala.paraJson(Provas.FALA))
        "prova${passo}_$qual".also { Rascunhos.gravar(ctx, it, o.toString()) }
    }
    LaunchedEffect(Unit) {
        if (tocando) return@LaunchedEffect
        delay(3500)
        EstadoPrevia.irPara = 1.3
        delay(900)
        EstadoPrevia.parar = true
    }
    TelaEditar(prefs, "viral", Ferramenta.entries.getOrElse(passo) { Ferramenta.Estilos }, rascunho = id, aoOutro = voltar, aoVoltar = voltar)
}

/** Exporta de verdade e deixa o vídeo em files/prova_N.mp4. */
@Composable
internal fun ProvaDeExportar(prefs: Preferencias, qual: Int) {
    val ctx = LocalContext.current.applicationContext
    val exp = remember { Exportacao(ctx) }
    Text("Prova $qual: ${exp.estado} ${(exp.progresso * 100).toInt()}% ${exp.erro}", color = Color.White)
    LaunchedEffect(Unit) {
        prefs.mudar("resolucao", "720")
        prefs.mudar("salvar_galeria", false)
        prefs.mudar("notif_pronto", false)
        val (pr, video) = Provas.projeto(ctx, prefs, qual)
        val destino = File(ctx.filesDir, "prova_$qual.mp4").apply { delete() }
        exp.iniciar(pr, video, prefs, mesmoAssim = true)
        while (exp.trabalhando) delay(200)
        exp.resultado?.let { r -> ctx.contentResolver.openInputStream(Uri.parse(r.uri))?.use { e -> destino.outputStream().use { e.copyTo(it) } } }
        Log.i("Prova", "FIM $qual ${exp.estado} ${exp.erro} ${exp.relatorio.take(600)}")
    }
}
