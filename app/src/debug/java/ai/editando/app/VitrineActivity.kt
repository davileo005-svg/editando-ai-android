package ai.editando.app

import ai.editando.app.modelos.FotosDemo
import ai.editando.app.ui.Aba
import ai.editando.app.ui.AcoesInicio
import ai.editando.app.ui.BarraInferior
import ai.editando.app.ui.ConteudoInicio
import ai.editando.app.ui.DadosInicio
import ai.editando.app.ui.DiaDaSemana
import ai.editando.app.ui.RascunhoNoInicio
import ai.editando.app.ui.TrendNoInicio
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import ai.editando.app.modelos.CatalogoModelos
import ai.editando.app.modelos.TelaModelos
import ai.editando.app.modelos.TelaUsarModelo
import ai.editando.app.ui.BotaoPrincipal
import ai.editando.app.ui.Cartao
import ai.editando.app.ui.FonteEntrada
import ai.editando.app.ui.FonteSecao
import ai.editando.app.ui.FonteTexto
import ai.editando.app.ui.FonteTitulo
import ai.editando.app.ui.Fontes
import ai.editando.app.ui.LinhaSegmentos
import ai.editando.app.ui.LinhaSlider
import ai.editando.app.ui.LinhaSwitch
import ai.editando.app.ui.LocalPaleta
import ai.editando.app.ui.OpcaoGrande
import ai.editando.app.ui.Pilulas
import ai.editando.app.ui.AcoesConta
import ai.editando.app.ui.ConteudoAjustes
import ai.editando.app.ui.ConteudoConta
import ai.editando.app.ui.ValoresAjustes
import androidx.compose.runtime.mutableStateMapOf
import ai.editando.app.ui.ConteudoConversor
import ai.editando.app.ui.AjustesConversor
import ai.editando.app.ui.CapaDoVideo
import ai.editando.app.ui.FileiraEstilos
import ai.editando.app.ui.Ferramenta
import ai.editando.app.ui.MoldeEditor
import ai.editando.app.ui.ConviteVideo
import ai.editando.app.ui.PainelFerramenta
import ai.editando.app.ui.ParteFala
import ai.editando.app.ui.Projeto
import ai.editando.app.ui.TelaCorrigir
import ai.editando.app.ui.Mudanca
import ai.editando.app.ui.TelaEdicaoPronta
import ai.editando.app.ui.TelaPreparando
import ai.editando.app.ui.TelaExportando
import ai.editando.app.ui.TelaExportar
import ai.editando.app.ui.TelaNaoExportou
import ai.editando.app.ui.TelaPronto
import ai.editando.app.ui.TelaSemEspaco
import ai.editando.app.ui.VideoSalvo
import ai.editando.app.ui.ConteudoFigurinhas
import ai.editando.app.ui.EstadoFigurinha
import ai.editando.app.kit.Pacotes
import androidx.compose.foundation.Image
import ai.editando.app.ui.ConteudoGancho
import ai.editando.app.ui.AcoesMeusVideos
import ai.editando.app.ui.CapaRascunho
import ai.editando.app.ui.ConteudoMeusVideos
import ai.editando.app.ui.Rascunhos
import ai.editando.app.ui.VideoNaLista
import ai.editando.app.ui.ConteudoRadar
import ai.editando.app.ui.Tarefa
import ai.editando.app.ui.lerTrends
import ai.editando.app.kit.Gancho
import android.graphics.Bitmap
import org.json.JSONObject
import ai.editando.app.ui.ConteudoSeparador
import ai.editando.app.kit.ArquivoSalvo
import ai.editando.app.kit.InfoMidia
import ai.editando.app.ui.TemaEditando
import ai.editando.app.ui.entrada.AcoesEntrada
import ai.editando.app.ui.entrada.InicioEntrada
import ai.editando.app.ui.entrada.Passo
import ai.editando.app.ui.entrada.Respostas
import ai.editando.app.ui.entrada.SemanaModelos
import ai.editando.app.ui.entrada.TelaEntrada
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** O que foi pedido pelo computador (os extras do "am start"). */
data class Pedido(
    val tela: String,
    /** "claro", "escuro" ou "sistema"; sem pedir, usa o tema escolhido no app. */
    val tema: String?,
    /** Passo (ou página) dentro da tela, para quem tem mais de um. */
    val passo: Int,
    /** Foto parada: a tela deve aparecer pronta, sem animação. */
    val parado: Boolean,
    /** No gráfico da entrada: 0 = só hoje, 1 = com o app. */
    val fase: Int = 0,
    /** Na entrada: idade já digitada (para ver o passo do responsável). */
    val idade: Int? = null,
    /** Na entrada: ver a idade bloqueada (com o botão de excluir a conta). */
    val bloqueada: Boolean = false,
    /** Na Bateria: só estes testes, separados por vírgula. */
    val so: String = "",
    /** Muda a cada pedido, para a tela recomeçar do zero. */
    val vez: Long = System.nanoTime(),
)

/** [escura] = a tela é sempre escura (ícones claros na barra de cima, em qualquer tema). */
private class TelaVitrine(val nome: String, val escura: Boolean = false, val conteudo: @Composable (Pedido, Preferencias, () -> Unit) -> Unit)

/**
 * Para pôr uma tela nova na Vitrine é só acrescentar uma linha aqui.
 * Tela nova recebe os dados de exemplo por parâmetro: nada de Conta nem de login.
 */
private val TELAS = listOf(
    TelaVitrine("Amostra") { pedido, _, _ -> Amostra(pedido.passo) },
    TelaVitrine("Main") { _, _, _ -> InicioExemplo(comRascunho = true) },
    TelaVitrine("InicioNovo") { _, _, _ -> InicioExemplo(comRascunho = false) },
    TelaVitrine("Entrada", escura = true) { pedido, _, _ -> EntradaExemplo(pedido, 0) },
    TelaVitrine("Entrar", escura = true) { pedido, _, _ -> EntradaExemplo(pedido, 1) },
    TelaVitrine("CriarConta", escura = true) { pedido, _, _ -> EntradaExemplo(pedido, 2) },
    TelaVitrine("Ajustes") { _, prefs, voltar -> AjustesExemplo(prefs.tema, voltar) },
    // passo 0 = conta do Google com senha, 1 = sem nome, com e-mail e sem senha
    TelaVitrine("Conta") { pedido, _, _ -> ContaExemplo(pedido.passo) },
    TelaVitrine("Modelos") { _, _, _ -> ComoAba { TelaModelos(aoAbrir = {}) } },
    TelaVitrine("UsarModelo") { pedido, prefs, voltar ->
        val modelos = CatalogoModelos.local(LocalContext.current).modelos
        modelos.getOrNull(pedido.passo.coerceIn(0, (modelos.size - 1).coerceAtLeast(0)))?.let {
            TelaUsarModelo(it, prefs, aoOutro = voltar, aoVoltar = voltar)
        }
    },
    // a montagem do modelo, com as fotos de exemplo (passo = qual modelo)
    TelaVitrine("MontarModelo", escura = true) { pedido, prefs, voltar ->
        val modelos = CatalogoModelos.local(LocalContext.current).modelos
        modelos.getOrNull(pedido.passo.coerceIn(0, (modelos.size - 1).coerceAtLeast(0)))?.let {
            TelaUsarModelo(it, prefs, aoOutro = voltar, aoVoltar = voltar, montando = true)
        }
    },
    // passo 0 = prontos, 1 = pela metade
    TelaVitrine("MeusVideos") { pedido, _, _ -> MeusVideosExemplo(pedido.passo, vazio = false) },
    TelaVitrine("SemVideos") { _, _, _ -> MeusVideosExemplo(0, vazio = true) },
    // as trends que vêm no app (nada é baixado nem guardado)
    TelaVitrine("Radar") { _, _, voltar -> RadarExemplo(voltar) },
    // passo 0 = o resultado, 1 = escolher o vídeo, 2 = analisando, 3 = erro
    TelaVitrine("Gancho") { pedido, _, voltar -> GanchoExemplo(pedido.passo, voltar) },
    // passo 0 = escolher o que fazer, 1 = sem arquivo, 2 = só o som, 3 = vídeo menor, 4 = GIF, 5 = trabalhando, 6 = pronto
    TelaVitrine("Conversor") { pedido, _, voltar -> ConversorExemplo(pedido.passo, voltar) },
    // passo 0 = arquivo escolhido, 1 = sem arquivo, 2 = separando, 3 = pronto
    TelaVitrine("Separador") { pedido, _, voltar -> SeparadorExemplo(pedido.passo, voltar) },
    // passo 0 = foto escolhida, 1 = sem nada, 2 = vídeo, 3 = criando, 4 = figurinha criada, 5 = com som pronta
    TelaVitrine("Figurinhas") { pedido, _, voltar -> FigurinhasExemplo(pedido.passo, voltar) },
    TelaVitrine("Preparando", escura = true) { pedido, _, voltar ->
        TelaPreparando(capaDeExemplo(), pedido.passo.coerceIn(0, 2), true, true, 0.62f, tr("Reconhecendo a fala"), voltar)
    },
    TelaVitrine("Edicao", escura = true) { _, _, voltar ->
        var ligados by remember { mutableStateOf(setOf(0, 1, 2, 3, 4)) }
        val itens = listOf(
            tr("Cortes") to tr("{0} cortes: de {1} para {2}.", 4, "0:42", "0:31"),
            tr("Legenda") to tr("Escrita do que você fala"),
            tr("Zoom") to tr("Aproxima a imagem em alguns momentos"),
            tr("Cor") to tr("Luz e cor ajustadas"),
            tr("Música") to tr("Música escolhida pelo app"),
        ).mapIndexed { i, (nome, texto) -> Mudanca(nome, texto, i in ligados) { ligados = if (it) ligados + i else ligados - i } }
        val capa = capaDeExemplo()
        TelaEdicaoPronta(tr("Estilo {0}", "Viral"), itens, tr("A música e os efeitos sonoros entram no vídeo exportado."), false, {}, {}, {}, voltar) { CapaDoVideo(capa, 0.4f) }
    },
    TelaVitrine("Exportar", escura = true) { _, _, voltar ->
        var resolucao by remember { mutableStateOf("1080") }
        var fps by remember { mutableStateOf("30") }
        var qualidade by remember { mutableStateOf("normal") }
        TelaExportar(capaDeExemplo(), resolucao, fps, qualidade, true, { resolucao = it }, { fps = it }, { qualidade = it }, aoExportar = {}, aoVoltar = voltar)
    },
    TelaVitrine("Exportando", escura = true) { pedido, _, voltar ->
        TelaExportando(capaDeExemplo(), tr("Exportando o vídeo"), if (pedido.passo == 1) null else 0.64f, tr("{0}, {1} quadros por segundo.", "1080p", "30"), aoCancelar = voltar)
    },
    TelaVitrine("Pronto", escura = true) { _, _, voltar ->
        val uri = "android.resource://" + LocalContext.current.packageName + "/" + R.raw.antes_depois
        TelaPronto(VideoSalvo(uri, "Exemplo", 0L, 9_000L, "9:16", "viral"), aoArrumarLegenda = {}, aoOutro = voltar, aoFechar = voltar)
    },
    // passo 1: ainda assistindo; 0: o vídeo de exemplo analisado de verdade
    TelaVitrine("Analise", escura = true) { pedido, _, voltar ->
        val ctx = LocalContext.current
        if (pedido.passo == 1) ai.editando.app.ui.LaudoNaTela(null, 1, 0.55f, false, {}, voltar, capaDeExemplo())
        else ai.editando.app.ui.TelaAnalise(VideoSalvo(Provas.fala(ctx), "Exemplo", 0L, 9_000L, "9:16", "viral"), {}, voltar)
    },
    TelaVitrine("SemEspaco", escura = true) { _, _, voltar -> TelaSemEspaco("420 MB", "130 MB", aoLiberar = {}, aoTentar = {}, aoFechar = voltar) },
    TelaVitrine("NaoExportou", escura = true) { _, _, voltar -> TelaNaoExportou("", aoTentar = {}, aoWhatsApp = {}, aoEmail = {}, aoFechar = voltar) },
    // passo = a ferramenta (0 Editar tudo, 1 Cenas, 2 Estilos, 3 Legendas... na ordem de Ferramenta)
    TelaVitrine("Editor", escura = true) { pedido, prefs, voltar -> EditorExemplo(pedido.passo, prefs, voltar) },
    TelaVitrine("EditorVazio", escura = true) { _, _, voltar ->
        MoldeEditor(tr("Novo projeto"), tr("Exportar"), false, Ferramenta.Tudo, voltar, {}, {}, semVideo = true, previa = { ConviteVideo {} }) {}
    },
    // o editor de verdade, com um vídeo de exemplo (passo = a ferramenta)
    TelaVitrine("EditorReal", escura = true) { pedido, prefs, voltar -> EditorDeProva(prefs, pedido.passo, voltar = voltar) },
    // vídeo deitado com fundo borrado e a câmera no rosto, tocando; e uma imagem em cima do vídeo com outra aba aberta
    TelaVitrine("EditorDeitado", escura = true) { pedido, prefs, voltar -> EditorDeProva(prefs, pedido.passo, 5, tocando = true, voltar = voltar) },
    TelaVitrine("EditorSemRosto", escura = true) { pedido, prefs, voltar -> EditorDeProva(prefs, pedido.passo, 6, tocando = true, voltar = voltar) },
    TelaVitrine("EditorImagem", escura = true) { pedido, prefs, voltar -> EditorDeProva(prefs, pedido.passo, 1, voltar = voltar) },
    // exporta um vídeo de exemplo (passo = qual prova, ver Provas.kt)
    TelaVitrine("Prova", escura = true) { pedido, prefs, _ -> ProvaDeExportar(prefs, pedido.passo) },
    // testa tudo da atualização de uma vez, ou só os nomes em "so" (ver Bateria.kt)
    TelaVitrine("Bateria", escura = true) { pedido, prefs, _ -> TelaBateria(prefs, pedido.so) },
    // passo 1 = com a caixa de uma palavra aberta, 2 = fala comprida, aberta onde o vídeo parou
    TelaVitrine("Corrigir", escura = true) { pedido, _, voltar -> CorrigirExemplo(pedido.passo == 1, pedido.passo == 2, voltar) },
)

@Composable
private fun RadarExemplo(voltar: () -> Unit) {
    val contexto = LocalContext.current.applicationContext
    val json = remember { JSONObject(contexto.assets.open("trends.json").bufferedReader().use { it.readText() }) }
    ConteudoRadar(remember { lerTrends(json) }, json.optString("atualizado"), voltar, aoAbrirModelo = {}, aoVerExemplos = {})
}

/** Uma tarefa parada num ponto, só para ver o desenho (nada é feito). */
private fun tarefaExemplo(estado: String, etapa: String = "", progresso: Float = 0f, erro: String = "") = Tarefa().also {
    it.estado = estado
    it.etapa = etapa
    it.progresso = progresso
    it.erro = erro
    it.inicio = System.currentTimeMillis()
}

@Composable
private fun GanchoExemplo(passo: Int, voltar: () -> Unit) {
    var tema by remember { mutableStateOf("viajar sozinha") }
    val capa = capaDeExemplo()
    val tarefa = remember {
        when (passo) {
            2 -> tarefaExemplo("trabalhando", tr("Entendendo o que você fala"), 0.45f)
            3 -> tarefaExemplo("erro", erro = "Vitrine: erro de exemplo.")
            else -> tarefaExemplo("pronto")
        }
    }
    val resultado = remember(capa) {
        Gancho.Resultado(
            nota = 6.0,
            criterios = listOf(
                Gancho.Criterio(tr("Começa falando logo"), Gancho.Estado.Bom, 2.5, 2.5, tr("A fala começa em {0} s. Ótimo.", "0,3"), null),
                Gancho.Criterio(tr("Imagem com movimento"), Gancho.Estado.Bom, 1.5, 1.5, tr("Tem corte ou mudança de cena logo no começo."), null),
                Gancho.Criterio(tr("Primeira frase prende"), Gancho.Estado.Ruim, 0.8, 3.0, tr("A frase de abertura não dá motivo para ficar."), tr("Use um dos ganchos sugeridos abaixo.")),
                Gancho.Criterio(tr("Texto na tela"), Gancho.Estado.Ruim, 0.0, 1.5, tr("Não tem texto nos primeiros 2 segundos. Muita gente assiste sem som."), tr("Ligue Título e Legendas no editor do Editando.ai.")),
                Gancho.Criterio(tr("Rosto aparece"), Gancho.Estado.SemDado, 0.0, 0.0, tr("Não deu para procurar rosto nesse aparelho."), null),
            ),
            primeiraFrase = "Oi gente, hoje eu vou mostrar minha viagem.",
            transcricao = "",
            tema = null,
            bonsFrase = emptyList(),
            ruinsFrase = listOf("Começa com \"Oi gente\": é o momento em que a pessoa mais rola o feed."),
            miniatura = null,
            quadros = capa?.let { c -> List<Bitmap>(6) { c } } ?: emptyList(),
        )
    }
    ConteudoGancho(tarefa, passo != 1, if (passo == 0) resultado else null, tema, { tema = it }, {}, {}, {}, {}, voltar)
}

/** Um arquivo de mentira: nada é aberto nem salvo. */
private fun arquivoExemplo(nome: String) =
    InfoMidia(nome, 88_000_000L, 32_000_000L, true, "audio/mp4a-latm", 44100, 2, 192, true, 1920, 1080, 0)

private fun salvoExemplo(nome: String, mime: String) = ArquivoSalvo(android.net.Uri.EMPTY, nome, mime, 1_300_000L, "Música › Editando.ai")

@Composable
private fun ConversorExemplo(passo: Int, voltar: () -> Unit) {
    val aj = remember { AjustesConversor().also { it.acao = when (passo) { 2, 5 -> "audio"; 3 -> "video"; 4 -> "gif"; else -> "" } } }
    val tarefa = remember {
        when (passo) {
            5 -> tarefaExemplo("trabalhando", tr("Convertendo o áudio"), 0.62f)
            6 -> tarefaExemplo("pronto")
            else -> tarefaExemplo("ocioso")
        }
    }
    // o GIF precisa de um vídeo para mostrar: usa o da abertura, que vai no app
    val uri = android.net.Uri.parse("android.resource://" + LocalContext.current.packageName + "/" + R.raw.antes_depois)
    val info = arquivoExemplo("Thor na praia.mp4").let { if (passo == 4) it.copy(duracaoUs = 8_800_000L) else it }
    ConteudoConversor(
        tarefa, if (passo == 1) null else uri, if (passo == 1) null else info, capaDeExemplo(), "", aj,
        if (passo == 6) salvoExemplo("Thor na praia.mp3", "audio/mpeg") else null, tr("Áudio pronto (") + "MP3)",
        {}, {}, {}, {}, voltar,
    )
}

@Composable
private fun SeparadorExemplo(passo: Int, voltar: () -> Unit) {
    var modo by remember { mutableStateOf("video") }
    var formato by remember { mutableStateOf("mp3") }
    val tarefa = remember {
        when (passo) {
            2 -> tarefaExemplo("trabalhando", tr("Separando a voz"), 0.38f)
            3 -> tarefaExemplo("pronto")
            else -> tarefaExemplo("ocioso")
        }
    }
    val prontos = if (passo == 3) listOf(
        tr("Só a voz") to salvoExemplo("voz.mp3", "audio/mpeg"),
        tr("Instrumental (sem voz)") to salvoExemplo("instrumental.mp3", "audio/mpeg"),
    ) else emptyList()
    ConteudoSeparador(
        tarefa, if (passo == 1) null else arquivoExemplo("Pôr do sol.mp4"), capaDeExemplo(), "", modo, formato, false, prontos,
        { modo = it }, { formato = it }, {}, {}, {}, {}, voltar,
    )
}

/** As figurinhas com a foto de exemplo e um pacote só na memória (nada é guardado). */
@Composable
private fun FigurinhasExemplo(passo: Int, voltar: () -> Unit) {
    val capa = capaDeExemplo()
    val tarefa = remember {
        when (passo) {
            3 -> tarefaExemplo("trabalhando", tr("Fazendo a figurinha animada"), 0.55f)
            4 -> tarefaExemplo("pronto")
            else -> tarefaExemplo("ocioso")
        }
    }
    val uri = android.net.Uri.parse("android.resource://" + LocalContext.current.packageName + "/" + R.raw.antes_depois)
    val e = remember { EstadoFigurinha() }
    LaunchedEffect(capa) {
        if (passo != 1) {
            e.modo = if (passo == 2 || passo == 3) "video" else "imagem"
            e.uri = uri
            e.fonte = capa
            e.duracao = 8.8
        }
        if (passo == 4) e.pacotes = listOf(Pacotes.Pacote("exemplo", "Editando.ai", false, 1, listOf("1", "2", "3"), java.io.File("")))
        if (passo == 5) {
            e.comSom = true
            e.prontoSom = salvoExemplo("Figurinha com som.mp4", "video/mp4")
        }
    }
    ConteudoFigurinhas(tarefa, e, {}, {}, {}, {}, {}, {}, { _, _ -> }, {}, voltar) { _, _, m ->
        capa?.let { Image(it.asImageBitmap(), contentDescription = null, modifier = m) }
    }
}

/** O editor com uma foto no lugar da prévia e um projeto só na memória (nada é guardado). */
@Composable
private fun EditorExemplo(passo: Int, prefs: Preferencias, voltar: () -> Unit) {
    var ferramenta by remember { mutableStateOf(Ferramenta.entries[passo.coerceIn(0, Ferramenta.entries.lastIndex)]) }
    val projeto = remember { Projeto(prefs, "viral") }
    val capa = capaDeExemplo()
    MoldeEditor(tr("Continuar a edição"), tr("Exportar"), true, ferramenta, voltar, {}, { ferramenta = it }, previa = { CapaDoVideo(capa, 0.42f) }) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
            if (ferramenta == Ferramenta.Estilos) FileiraEstilos(projeto, prefs, capa) else PainelFerramenta(ferramenta, projeto, prefs, capa)
        }
    }
}

@Composable
private fun CorrigirExemplo(aberta: Boolean, comprida: Boolean, voltar: () -> Unit) {
    var palavras by remember {
        val frases = listOf("gente, olha que lugar lindo.", "a gente chegou aqui em Bonete cedinho.", "e a praia Bonete tava vazia.", "guarda esse lugar aí.").let { l -> if (comprida) List(7) { l }.flatten() else l }
        var t = 0.0
        mutableStateOf(frases.flatMap { f -> f.split(" ").map { Whisper.Palavra(" $it", t, t + 0.4).also { t += 0.45 } } })
    }
    val linhas = remember(palavras.size) {
        val saida = mutableListOf<List<Int>>()
        var de = 0
        palavras.indices.forEach { i -> if (palavras[i].texto.endsWith(".") || i == palavras.lastIndex) { saida += (de..i).toList(); de = i + 1 } }
        saida
    }
    TelaCorrigir(palavras, listOf(ParteFala(null, 0.0, linhas)), true, {}, { palavras = it }, voltar, aberta = if (aberta) 9 else -1, comeco = 3.0, duracao = 12.0, parouEm = if (comprida) 27.3 else null, aoEscrever = { _, _ -> })
}

/** Uma das fotos de demonstração, no papel da capa do vídeo da pessoa. */
@Composable
private fun capaDeExemplo(): android.graphics.Bitmap? {
    val contexto = LocalContext.current.applicationContext
    val capa by produceState<android.graphics.Bitmap?>(null) { value = withContext(Dispatchers.IO) { FotosDemo.foto(contexto, "positano") } }
    return capa
}

/**
 * Vitrine (só na versão de depuração): abre qualquer tela sem passar pela entrada nem pelo login.
 *
 * adb shell am start -n ai.editando.app/.VitrineActivity --es tela Amostra --es tema escuro --ei passo 0 --ez parado true
 *
 * Sem "tela" (ou com um nome que não existe) mostra a lista das telas.
 */
class VitrineActivity : ComponentActivity() {
    private var pedido by mutableStateOf(Pedido("", null, 0, false))

    private fun ler(i: Intent) = Pedido(
        tela = i.getStringExtra("tela").orEmpty(),
        tema = i.getStringExtra("tema"),
        passo = i.getIntExtra("passo", 0),
        parado = i.getBooleanExtra("parado", false),
        fase = i.getIntExtra("fase", 0),
        idade = i.getIntExtra("idade", -1).takeIf { it >= 0 },
        bloqueada = i.getBooleanExtra("bloqueada", false),
        so = i.getStringExtra("so").orEmpty(),
    )

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pedido = ler(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val prefs = Preferencias(applicationContext)
        Fontes.carregar(applicationContext)
        Idioma.iniciar(applicationContext, intent.getStringExtra("idioma") ?: prefs.texto("idioma_app", "auto"))
        pedido = ler(intent)

        setContent {
            TemaEditando(pedido.tema ?: prefs.tema) {
                val p = LocalPaleta.current
                val view = LocalView.current
                SideEffect {
                    val controle = WindowCompat.getInsetsController(window, view)
                    val escuro = p.escuro || TELAS.any { it.escura && it.nome.equals(pedido.tela, ignoreCase = true) }
                    controle.isAppearanceLightStatusBars = !escuro
                    controle.isAppearanceLightNavigationBars = !escuro
                }
                LaunchedEffect(Unit) { Fontes.baixar(applicationContext) }
                Box(Modifier.fillMaxSize().background(p.fundo)) {
                    key(pedido.vez) {
                        val tela = TELAS.firstOrNull { it.nome.equals(pedido.tela, ignoreCase = true) }
                        if (tela != null) tela.conteudo(pedido, prefs) { pedido = pedido.copy(tela = "", vez = System.nanoTime()) }
                        else Lista { nome -> pedido = pedido.copy(tela = nome, passo = 0, vez = System.nanoTime()) }
                    }
                }
            }
        }
    }
}

/** A entrada com dados de exemplo. Nada é gravado no aparelho nem enviado. */
@Composable
private fun EntradaExemplo(pedido: Pedido, subtela: Int) {
    val contexto = LocalContext.current.applicationContext
    val passo = if (subtela != 0) Passo.Conta else Passo.entries[pedido.passo.coerceIn(0, Passo.entries.lastIndex)]
    var som by remember { mutableStateOf(true) }
    val acoes = remember {
        object : AcoesEntrada {
            override val email = ""
            override val logado = pedido.bloqueada
            override val idadeOk = false
            override val bloqueada = pedido.bloqueada
            private val semEnvio = Conta.Resultado.Erro("Vitrine: nada é enviado.")
            override fun salvarRespostas(r: Respostas, diasRespondidos: Boolean) {}
            override fun liberarIdade() {}
            override fun bloquearIdade() {}
            override suspend fun excluirConta() = "Vitrine: nada é excluído."
            override suspend fun google(): Conta.Resultado = semEnvio
            override suspend fun criarConta(email: String, senha: String, zap: String, nome: String) = semEnvio
            override suspend fun entrarComEmail(email: String, senha: String) = semEnvio
            override suspend fun esqueciSenha(email: String) = semEnvio
            override fun entrou() {}
            override suspend fun semana(tipo: String?, quantos: Int) =
                withContext(Dispatchers.IO) { SemanaModelos.modelos(contexto, tipo, quantos) }
            override fun escolherIdeia(id: String) {}
        }
    }
    // Cada passo abre com as respostas de antes já dadas, como nas fotos do desenho.
    val respostas = Respostas(
        nome = if (passo.ordinal > Passo.Nome.ordinal) "Ana" else "",
        tipo = "games".takeIf { passo.ordinal >= Passo.Tipo.ordinal },
        redes = if (passo.ordinal >= Passo.Redes.ordinal) listOf("tiktok", "reels", "kwai") else emptyList(),
        trava = "tempo".takeIf { passo.ordinal >= Passo.Trava.ordinal },
        minutos = 30,
        dias = if (passo.ordinal >= Passo.Dias.ordinal) listOf(0, 2, 4) else emptyList(),
    )
    TelaEntrada(
        acoes = acoes,
        inicio = InicioEntrada(passo, respostas, veioDasPerguntas = true, fase = pedido.fase, idade = pedido.idade, subtela = subtela),
        somLigado = som,
        aoMudarSom = { som = it },
        parado = pedido.parado,
    )
}

/** Os ajustes num mapa só na memória: nada é lido nem gravado, e limpar não apaga nada. */
@Composable
private fun AjustesExemplo(tema: String, voltar: () -> Unit) {
    val mapa = remember { mutableStateMapOf<String, Any>("perfil_nome" to "Ana", "tema" to tema) }
    var limpeza by remember { mutableStateOf<String?>(null) }
    val valores = remember {
        object : ValoresAjustes {
            override fun texto(chave: String, padrao: String) = mapa[chave] as? String ?: padrao
            override fun ligado(chave: String, padrao: Boolean) = mapa[chave] as? Boolean ?: padrao
            override fun numero(chave: String, padrao: Float) = mapa[chave] as? Float ?: padrao
            override fun mudar(chave: String, valor: String) { mapa[chave] = valor }
            override fun mudar(chave: String, valor: Boolean) { mapa[chave] = valor }
            override fun mudar(chave: String, valor: Float) { mapa[chave] = valor }
        }
    }
    ConteudoAjustes(valores, "Editando.ai 1.0 (versão 1)", limpeza, aoIdioma = {}, aoLimpar = { limpeza = "Vitrine: nada é apagado." }, aoVoltar = voltar)
}

/** A conta com um nome e um e-mail inventados. Nenhum botão sai do app. */
@Composable
private fun ContaExemplo(passo: Int) {
    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        Box(Modifier.weight(1f)) {
            ConteudoConta(if (passo == 1) "" else "Ana Ribeiro", "ana@exemplo.com", passo != 1, passo != 1, AcoesConta())
        }
        BarraInferior(Aba.Conta) {}
    }
}

/** Meus vídeos com as fotos de demonstração. Nada é lido, apagado nem compartilhado. */
@Composable
private fun MeusVideosExemplo(passo: Int, vazio: Boolean) {
    val contexto = LocalContext.current.applicationContext
    val agora = System.currentTimeMillis()
    val dia = 24L * 60 * 60 * 1000
    var videos by remember {
        mutableStateOf<List<VideoNaLista>>(
            if (vazio) emptyList() else listOf("positano", "estrelinhas", "positano", "estrelinhas", "positano", "estrelinhas", "positano").mapIndexed { i, foto ->
                VideoNaLista(VideoSalvo("$foto#$i", "Exemplo", agora - i * 2 * dia, 14_000L, "9:16", "viral"), i % 3 != 2)
            },
        )
    }
    var rascunhos by remember {
        mutableStateOf<List<Rascunhos.Resumo>>(if (vazio) emptyList() else listOf(Rascunhos.Resumo("a", agora, 3, 0, "positano", false), Rascunhos.Resumo("b", agora - dia, 1, 0, "", false)))
    }
    suspend fun foto(nome: String) = withContext(Dispatchers.IO) { FotosDemo.foto(contexto, nome.substringBefore('#')) }
    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        Box(Modifier.weight(1f).statusBarsPadding()) {
            ConteudoMeusVideos(
                videos = videos,
                rascunhos = rascunhos,
                meta = 3,
                miniatura = { uri, _ -> foto(uri) },
                capaDoRascunho = { r -> CapaRascunho(if (r.capa.isEmpty()) null else foto(r.capa), r.capa.isEmpty()) },
                acoes = AcoesMeusVideos(
                    apagar = { v -> videos = videos.filter { it.video.uri != v.uri } },
                    apagarRascunho = { id -> rascunhos = rascunhos.filter { it.id != id } },
                ),
                abaInicial = passo.coerceIn(0, 1),
            )
        }
        BarraInferior(Aba.Historico) {}
    }
}

/**
 * O Início com os dados do desenho e o menu de baixo. Não lê nem grava nada do aparelho:
 * as fotos são as de demonstração dos modelos.
 */
@Composable
private fun InicioExemplo(comRascunho: Boolean) {
    val contexto = LocalContext.current.applicationContext
    val fotos by produceState(emptyMap<String, ImageBitmap>()) {
        value = withContext(Dispatchers.IO) {
            listOf("positano", "estrelinhas")
                .mapNotNull { nome -> FotosDemo.foto(contexto, nome)?.let { nome to it.asImageBitmap() } }
                .toMap()
        }
    }
    // as ideias de humor de segunda, quarta e sexta, com a primeira já feita
    val semana by produceState(emptyList<DiaDaSemana>()) {
        value = withContext(Dispatchers.IO) { SemanaModelos.modelos(contexto, "humor", 3).mapIndexed { i, m -> DiaDaSemana(i * 2, m, i == 0) } }
    }
    Column(Modifier.fillMaxSize()) {
        ConteudoInicio(
            DadosInicio(
                inicial = "A",
                rascunho = if (comRascunho) RascunhoNoInicio("Vídeo de hoje, 18:18", "3 cenas", fotos["positano"]) else null,
                outrosRascunhos = 0,
                semana = if (comRascunho) emptyList() else semana,
                trend = TrendNoInicio("TikTok", "Retrospectiva do ano", "Um momento de cada mês, até dia 31.", fotos["estrelinhas"]),
                linhaTutorial = false,
            ),
            AcoesInicio(),
            Modifier.weight(1f),
        )
        BarraInferior(Aba.Inicio) {}
    }
}

/** As abas não cuidam da barra de status sozinhas (no app quem cuida é o AppPrincipal). */
@Composable
private fun ComoAba(conteudo: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) { conteudo() }
}

@Composable
private fun Lista(aoEscolher: (String) -> Unit) {
    val p = LocalPaleta.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding().padding(20.dp)) {
        Text("Vitrine", color = p.texto, fontSize = 46.sp, fontFamily = FonteTitulo, fontWeight = FontWeight.ExtraBold)
        TELAS.forEach {
            Text(it.nome, color = p.texto, fontSize = 18.sp, modifier = Modifier.fillMaxWidth().clickable { aoEscolher(it.nome) }.padding(vertical = 14.dp))
        }
    }
}

/** Amostra do tema. Passo 0: cores e letra. Passo 1: peças (botões, chaves, pílulas...). */
@Composable
private fun Amostra(passo: Int) {
    val p = LocalPaleta.current
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (passo == 0) {
            Text("Qual vídeo vamos editar hoje?", color = p.texto, fontSize = 46.sp, lineHeight = 44.sp, fontFamily = FonteTitulo, fontWeight = FontWeight.ExtraBold)
            Letra("Seção (85, peso 750)", FonteSecao, 750, 20)
            Letra("Título da entrada (94, peso 650)", FonteEntrada, 650, 23)
            Letra("Texto (100, peso 400): ação, informação, pão.", FonteTexto, 400, 15)
            Letra("Texto (100, peso 700): ação, informação, pão.", FonteTexto, 700, 15)
            listOf(
                "fundo" to p.fundo, "superficie" to p.superficie, "superficie2" to p.superficie2,
                "borda" to p.borda, "bordaCampo" to p.bordaCampo, "texto" to p.texto, "textoSuave" to p.textoSuave,
                "roxo / destaque" to p.roxo, "sobreRoxo" to p.sobreRoxo, "roxoTexto" to p.roxoTexto,
                "roxoClaro" to p.roxoClaro, "erroTexto" to p.erroTexto,
            ).forEach { (nome, cor) -> Cor(nome, cor) }
        } else {
            BotaoPrincipal("Botão principal") {}
            BotaoPrincipal("Botão desligado", habilitado = false) {}
            Cartao {
                Text("Caixa", color = p.texto, fontSize = 20.sp, fontFamily = FonteSecao, fontWeight = FontWeight(750))
                Text("Texto fraco dentro da caixa", color = p.textoSuave, fontSize = 14.sp)
                Text("Link", color = p.roxoTexto, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text("Perigo", color = p.erroTexto, fontSize = 14.sp)
                var ligado by remember { mutableStateOf(true) }
                LinhaSwitch("Chave ligada", "Com explicação embaixo", ligado) { ligado = it }
                LinhaSwitch("Chave desligada", null, false) {}
                var qual by remember { mutableStateOf("b") }
                LinhaSegmentos("Segmentos", null, listOf("a" to "720p", "b" to "1080p"), qual) { qual = it }
                LinhaSlider("Volume", 60f, {})
            }
            var pilula by remember { mutableStateOf("a") }
            Pilulas(listOf("a" to "Escolhida", "b" to "Outra", "c" to "Mais uma"), pilula) { pilula = it }
            OpcaoGrande("Opção marcada", "Explicação da opção", selecionada = true) {}
            OpcaoGrande("Opção solta", "Explicação da opção", selecionada = false) {}
        }
    }
}

@Composable
private fun Letra(texto: String, fonte: FontFamily, peso: Int, tamanho: Int) {
    Text(texto, color = LocalPaleta.current.texto, fontSize = tamanho.sp, fontFamily = fonte, fontWeight = FontWeight(peso))
}

@Composable
private fun Cor(nome: String, cor: Color) {
    val p = LocalPaleta.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)).background(cor).border(1.dp, p.bordaCampo, RoundedCornerShape(8.dp)))
        Text("$nome  #%06X".format(java.util.Locale.ROOT, cor.toArgb() and 0xFFFFFF), color = p.texto, fontSize = 14.sp)
    }
}
