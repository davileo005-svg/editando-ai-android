package ai.editando.app.ui

import ai.editando.app.tr

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Theaters
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.editando.app.Preferencias
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Ferramentas do editor (as abas de baixo, estilo CapCut). */
enum class Ferramenta(val rotulo: String, val icone: ImageVector) {
    Tudo(tr("Editar tudo"), Icons.Outlined.AutoAwesome),
    Cenas(tr("Cenas"), Icons.Outlined.ViewCarousel),
    Estilos(tr("Estilos"), Icons.Outlined.Style),
    Legendas(tr("Legendas"), Icons.Outlined.ClosedCaption),
    Musica(tr("Música"), Icons.Outlined.MusicNote),
    Cortes(tr("Cortes"), Icons.Outlined.ContentCut),
    Titulos(tr("Títulos"), Icons.Outlined.Title),
    Efeitos(tr("Efeitos"), Icons.Outlined.GraphicEq),
    Zoom(tr("Zoom"), Icons.Outlined.ZoomIn),
    Cor(tr("Cor"), Icons.Outlined.Palette),
    Audio(tr("Áudio"), Icons.Outlined.Mic),
    Velocidade(tr("Velocidade"), Icons.Outlined.Speed),
    Formato(tr("Formato"), Icons.Outlined.AspectRatio),
    Marca(tr("Marca"), Icons.Outlined.Badge),
    Imagem(tr("Imagem"), Icons.Outlined.Image),
    Partes(tr("Mudar uma parte"), Icons.Outlined.TouchApp),
    Final(tr("Final do vídeo"), Icons.Outlined.Theaters),
}

/** Tudo o que o usuário escolhe para o vídeo. */
class Projeto(prefs: Preferencias, estiloInicial: String) {
    var estilo by mutableStateOf(estiloInicial)

    // Legendas
    var legendas by mutableStateOf(true)
    var posicaoLegenda by mutableStateOf(prefs.texto("leg_posicao", "meio_baixo"))
    var tamanhoLegenda by mutableStateOf(prefs.texto("leg_tamanho", "m"))
    var corDestaque by mutableStateOf("padrao")
    var caixaAlta by mutableStateOf(true)
    var emojis by mutableStateOf(false)
    var palavrasChave by mutableStateOf(true)
    var visualLegenda by mutableStateOf(prefs.texto("leg_visual", "padrao"))
    var fonteLegenda by mutableStateOf(prefs.texto("leg_fonte", "padrao"))
    /** Muda quando uma fonte termina de baixar (para a prévia redesenhar). */
    var fontesProntas by mutableStateOf(0)
    /** Como cada frase entra na tela, quantas palavras por vez, cor das letras e ajuste fino da altura. */
    var animacaoLegenda by mutableStateOf(prefs.texto("leg_animacao", "auto"))
    var palavrasPorVez by mutableStateOf("auto")
    var corTextoLegenda by mutableStateOf("branco")
    var alturaLegenda by mutableFloatStateOf(0f)
    /** Verde para palavra boa e número, vermelho para palavra ruim. */
    var coresInteligentes by mutableStateOf(false)

    // Cortes
    var cortarPausas by mutableStateOf(true)
    var tirarMuletas by mutableStateOf(true)
    var tirarRepeticoes by mutableStateOf(true)
    var intensidadeCortes by mutableStateOf("normal")
    var tirarVicios by mutableStateOf(false)
    /** Quanto de silêncio sobra em volta de cada fala (50 = normal). */
    var respiroCortes by mutableFloatStateOf(50f)
    var transicaoCorte by mutableStateOf("nenhuma")
    /** "todas" as emendas ou só "algumas" (uma a cada 6 segundos, no máximo). */
    var frequenciaTransicao by mutableStateOf("todas")
    /** Vários vídeos e fotos juntos, na ordem em que aparecem (vazio = um vídeo só). */
    var midias by mutableStateOf<List<Midia>>(emptyList())
    var transicaoCenas by mutableStateOf("auto")
    var duracaoTransicao by mutableStateOf("normal")
    /** Troca de cena em cima da batida da música. */
    var naBatida by mutableStateOf(true)
    /** A fala de cada mídia, para não ouvir de novo quando a pessoa acrescenta outra. */
    val falaDaMidia: MutableMap<String, List<ai.editando.app.Whisper.Palavra>> = java.util.concurrent.ConcurrentHashMap()
    /** Os que a pessoa mandou ouvir de novo: nestes não vale a fala guardada. */
    val ouvirOutraVez: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet()
    /** O que a pessoa escolheu e ainda está sendo juntado (se o app fechar agora, dá para recomeçar daqui). */
    var chegando: List<String> = emptyList()
    /** Muda quando é para tentar ouvir a fala de novo, e o que deu errado da última vez. */
    var vezDeOuvir by mutableStateOf(0)
    var erroFala by mutableStateOf("")
    var vezFala = 0
    var falhasFala = 0
    /** Nas abas do editor: qual vídeo a pessoa está mudando (nulo = todos). */
    var videoEscolhido by mutableStateOf<Int?>(null)
    /** Assim que terminar de ouvir, o app monta a edição sozinho. */
    var editarSozinho = false
    /** As que a pessoa acabou de acrescentar. */
    var midiasNovas: Set<Int> = emptySet()
    /** Como a prévia está montada agora, em que ponto ela está e que cena aparece. */
    var planoAtual by mutableStateOf<Plano?>(null)
    var posicaoPrevia = 0.0
    /** A pessoa tocou na legenda deste ponto para corrigir: a lista abre nele. */
    var pontoCorrigir: Double? = null
    /** As frases e os efeitos sonoros do vídeo como está agora (a prévia preenche). */
    var frasesAtuais by mutableStateOf<List<Frase>>(emptyList())
    var sonsAtuais by mutableStateOf<List<SomMarcado>>(emptyList())
    var cenaTocando by mutableStateOf(-1)
    /** O que a edição automática fez, para mostrar à pessoa. */
    var resumoAutomatico by mutableStateOf("")
    /** Como a pessoa quer que o "Editar tudo pra mim" faça (ver PedidoDaEdicao). */
    var pedeTamanho by mutableStateOf("inteiro")
    var pedeJeito by mutableStateOf("auto")
    var pedeCortes by mutableStateOf(true)
    var pedeForte by mutableStateOf(false)
    var pedeVoz by mutableStateOf(true)
    var pedeFinal by mutableStateOf(false)
    /** As escolhas com que a edição de agora foi feita. */
    var pedidoFeito by mutableStateOf("")
    fun pedido() = "$pedeTamanho|$pedeJeito|$pedeCortes|$pedeForte|$pedeVoz|$pedeFinal"
    /** Cada "Outra versão" muda as escolhas automáticas. */
    var versaoAutomatica by mutableStateOf(0)
    /** Quantos cortes o vídeo vai ter, duração de antes e de depois (a prévia preenche). */
    var resumoCortes by mutableStateOf<Triple<Int, Double, Double>?>(null)
    // Só para as telas "Preparando" e "Foi isso que eu mudei" (não vão para o rascunho).
    /** Em que parte da preparação está: 0 juntar, 1 ouvir a fala, 2 montar a edição. */
    var faseFala by mutableStateOf(0)
    /** Depois de juntar, o app vai montar a edição sozinho. */
    var vaiEditar by mutableStateOf(false)
    /** A edição pronta acabou de sair: mostra a lista do que mudou. */
    var mostrarResumo by mutableStateOf(false)
    var edicoesProntas by mutableStateOf(0)

    // Títulos
    var titulo by mutableStateOf(false)
    var textoTitulo by mutableStateOf("")
    var chamadaFinal by mutableStateOf(false)
    var textoChamada by mutableStateOf(tr("Siga para mais dicas"))
    /** Que animação a chamada do final tem (ver Finais.kt). */
    var modeloFinal by mutableStateOf("auto")
    /** Como o vídeo termina (ver Fechamentos.kt): o efeito, a cor, os segundos dele e os segundos de tela parada depois. */
    var fechamento by mutableStateOf("nenhum")
    /** Veio junto com o estilo: sai quando a pessoa troca de estilo. O que ela escolheu na mão fica. */
    var fechamentoDoEstilo by mutableStateOf(false)
    var corFechamento by mutableStateOf("preto")
    var duracaoFechamento by mutableFloatStateOf(0.8f)
    var seguraFechamento by mutableFloatStateOf(0f)
    var forcaFechamento by mutableFloatStateOf(100f)
    var esperaFechamento by mutableStateOf(true)
    var somSomeFechamento by mutableStateOf(true)
    var cameraFechamento by mutableStateOf(false)
    var efeitoSomFechamento by mutableStateOf(true)
    /** Os detalhes que são só do estilo (ver Assinaturas.kt). */
    var assinatura by mutableStateOf(true)
    /** Tempo, fonte, posição e fundo do título do começo e da chamada do final. */
    val configTitulo = ConfigTitulo("tit", 0f, "preto", true)
    val configChamada = ConfigTitulo("cha", 3f, "roxo", false)

    // Motion graphics a partir da fala
    var motion by mutableStateOf(false)
    var cenasRemovidas by mutableStateOf(setOf<String>())
    var frequenciaMotion by mutableStateOf("medio")
    var fundoMotion by mutableStateOf("claro")

    // Gráficos
    var graficos by mutableStateOf(false)
    var frequenciaGraficos by mutableStateOf("medio")
    var graficoNumeros by mutableStateOf(true)
    var graficoPalavra by mutableStateOf(true)
    var graficoSetas by mutableStateOf(false)
    var graficoEmojis by mutableStateOf(false)
    var fundoGrafico by mutableStateOf("reto")

    // Efeitos sonoros
    var sfx by mutableStateOf(true)
    var volumeSfx by mutableFloatStateOf(prefs.numero("volume_sfx", 80f))
    val volumeSfxPadrao = prefs.numero("volume_sfx", 80f)
    var sfxTransicoes by mutableStateOf(true)
    var sfxCliques by mutableStateOf(false)
    var sfxImpacto by mutableStateOf(true)
    var kitSons by mutableStateOf("padrao")
    var quantidadeSfx by mutableStateOf("normal")

    // Efeitos em cima do vídeo
    var efeitoVisual by mutableStateOf("nenhum")
    var forcaEfeito by mutableFloatStateOf(60f)
    var barraProgresso by mutableStateOf("nenhuma")

    // Música
    var musica by mutableStateOf(false)
    /** A música foi ligada pela edição pronta (sai junto quando a pessoa troca de estilo). */
    var musicaDoEstilo = false
    var climaMusica by mutableStateOf("todas")
    var volumeMusica by mutableFloatStateOf(prefs.numero("volume_musica", 25f))
    var abaixarMusica by mutableStateOf(true)
    var faixaMusica by mutableStateOf("auto")
    /** A faixa que o app sorteou quando a pessoa deixa no automático: a mesma na prévia e no vídeo final. */
    var faixaSorteada by mutableStateOf("")
    var bpmMusica by mutableFloatStateOf(0f)
    /** Em que segundo do vídeo cai a primeira batida. */
    var faseMusica by mutableFloatStateOf(0f)
    /** Em que segundo da música começar (menor que zero = na melhor parte). */
    var inicioMusica by mutableFloatStateOf(-1f)

    // Fala reconhecida (prévia real). A exportação reaproveita.
    var palavras by mutableStateOf<List<ai.editando.app.Whisper.Palavra>?>(null)
    var videoTranscrito by mutableStateOf<String?>(null)
    /** A prévia está reconhecendo a fala agora (não deixa exportar ao mesmo tempo: pesaria demais). */
    var reconhecendo by mutableStateOf(false)
    /** O que está fazendo agora e quanto já andou (0 a 1), para o aviso em cima da prévia. */
    var etapaFala by mutableStateOf("")
    var progressoFala by mutableFloatStateOf(0f)

    // Guardados para a próxima exportação do mesmo vídeo ser rápida (não lê nem procura de novo).
    var cacheAudio: Pair<String, FloatArray>? = null
    var cacheRosto: Pair<String, Rosto.Amostras?>? = null
    /** A luz medida em cada vídeo e foto (ver LuzAuto). */
    val luzes = java.util.concurrent.ConcurrentHashMap<String, FloatArray>()
    var luzPronta by mutableStateOf(0)
    /** Muda quando o rosto termina de ser encontrado (para a prévia usar). */
    var rostoPronto by mutableStateOf(0)

    // Áudio
    var melhorarVoz by mutableStateOf(prefs.ligado("audio_voz", true))
    var reduzirRuido by mutableStateOf(prefs.ligado("audio_ruido", true))
    var nivelarVolume by mutableStateOf(prefs.ligado("audio_nivelar", true))
    var removerEco by mutableStateOf(false)
    var forcaRuido by mutableStateOf("medio")
    var vozEfeito by mutableStateOf("natural")
    var volumeVoz by mutableFloatStateOf(100f)

    // Cor
    var corAuto by mutableStateOf(prefs.ligado("cor_auto", true))
    var filtro by mutableStateOf("natural")
    var intensidadeFiltro by mutableFloatStateOf(60f)
    /** Ajustes na mão, de -100 a 100 (0 = sem mexer). Desbotado e vinheta vão de 0 a 100. */
    var brilho by mutableFloatStateOf(0f)
    var contraste by mutableFloatStateOf(0f)
    var saturacao by mutableFloatStateOf(0f)
    var temperatura by mutableFloatStateOf(0f)
    var desbotado by mutableFloatStateOf(0f)
    var vinheta by mutableFloatStateOf(0f)

    // Zoom
    var zoom by mutableStateOf(true)
    var intensidadeZoom by mutableStateOf("medio")
    var tipoZoom by mutableStateOf("fala")
    var tremida by mutableStateOf(false)
    var seguirRosto by mutableStateOf(false)
    /** Como a câmera segue o rosto: suave, medio ou forte. */
    var nivelRosto by mutableStateOf("medio")
    /** Quem seguir quando tem mais de uma pessoa: fala, todos, maior, esquerda, direita. */
    var quemSeguir by mutableStateOf("fala")

    // Velocidade e formato
    var velocidade by mutableStateOf("1.0")
    /** Ligado: a voz continua normal. Desligado: afina ou engrossa junto, como fita. */
    var manterTom by mutableStateOf(true)
    var formato by mutableStateOf(prefs.texto("formato", "9:16"))
    var fundoFormato by mutableStateOf("desfocado")
    var corFundo by mutableStateOf("roxo")

    // Marca d'água
    var marca by mutableStateOf(prefs.ligado("marca_ligada", false))
    var textoMarca by mutableStateOf(prefs.texto("marca_texto", ""))
    var posicaoMarca by mutableStateOf(MarcaDagua.lugar(prefs.texto("marca_posicao", "bd")))
    var visualMarca by mutableStateOf(prefs.texto("marca_visual", "simples"))
    var corMarca by mutableStateOf(prefs.texto("marca_cor", "branco"))
    var fonteMarca by mutableStateOf(prefs.texto("marca_fonte", "padrao"))
    var tamanhoMarca by mutableFloatStateOf(prefs.numero("marca_tamanho", 100f))
    var opacidadeMarca by mutableFloatStateOf(prefs.numero("marca_opacidade", 80f))
    /** Arquivo da logo guardado no app (vazio = só o texto). */
    var logoMarca by mutableStateOf(prefs.texto("marca_logo", ""))

    /** O que vale só num pedaço do vídeo (ver Partes.kt). */
    var partes by mutableStateOf<List<Parte>>(emptyList())
    /** Imagens em cima do vídeo, enquanto a pessoa continua aparecendo. */
    var imagens by mutableStateOf<List<ImagemPorCima>>(emptyList())

    /** Combinação pronta escolhida (vazio = só o estilo). */
    var combinacao by mutableStateOf("")

    /** Os campos novos, para guardar e abrir sem repetir a lista duas vezes. */
    private val textos = listOf(
        "animacaoLegenda" to ::animacaoLegenda, "palavrasPorVez" to ::palavrasPorVez, "corTextoLegenda" to ::corTextoLegenda, "transicaoCorte" to ::transicaoCorte, "frequenciaTransicao" to ::frequenciaTransicao,
        "kitSons" to ::kitSons, "quantidadeSfx" to ::quantidadeSfx, "efeitoVisual" to ::efeitoVisual, "barraProgresso" to ::barraProgresso,
        "forcaRuido" to ::forcaRuido, "vozEfeito" to ::vozEfeito, "tipoZoom" to ::tipoZoom, "corFundo" to ::corFundo, "visualMarca" to ::visualMarca,
        "transicaoCenas" to ::transicaoCenas, "duracaoTransicao" to ::duracaoTransicao, "faixaSorteada" to ::faixaSorteada,
        "resumoAutomatico" to ::resumoAutomatico, "frequenciaMotion" to ::frequenciaMotion, "fundoMotion" to ::fundoMotion,
        "frequenciaGraficos" to ::frequenciaGraficos, "fundoGrafico" to ::fundoGrafico, "corMarca" to ::corMarca, "fonteMarca" to ::fonteMarca, "logoMarca" to ::logoMarca, "combinacao" to ::combinacao, "modeloFinal" to ::modeloFinal, "fechamento" to ::fechamento, "corFechamento" to ::corFechamento, "pedeTamanho" to ::pedeTamanho, "pedeJeito" to ::pedeJeito, "pedidoFeito" to ::pedidoFeito,
    )
    private val numeros = listOf(
        "alturaLegenda" to ::alturaLegenda, "respiroCortes" to ::respiroCortes, "forcaEfeito" to ::forcaEfeito, "inicioMusica" to ::inicioMusica,
        "volumeVoz" to ::volumeVoz, "brilho" to ::brilho, "contraste" to ::contraste, "saturacao" to ::saturacao, "temperatura" to ::temperatura,
        "desbotado" to ::desbotado, "vinheta" to ::vinheta, "tamanhoMarca" to ::tamanhoMarca, "opacidadeMarca" to ::opacidadeMarca, "volumeMusica" to ::volumeMusica, "bpmMusica" to ::bpmMusica, "faseMusica" to ::faseMusica,
        "duracaoFechamento" to ::duracaoFechamento, "seguraFechamento" to ::seguraFechamento, "forcaFechamento" to ::forcaFechamento,
    )
    private val ligados = listOf("assinatura" to ::assinatura, "fechamentoDoEstilo" to ::fechamentoDoEstilo, "esperaFechamento" to ::esperaFechamento, "somSomeFechamento" to ::somSomeFechamento, "cameraFechamento" to ::cameraFechamento, "efeitoSomFechamento" to ::efeitoSomFechamento, "pedeCortes" to ::pedeCortes, "pedeForte" to ::pedeForte, "pedeVoz" to ::pedeVoz, "pedeFinal" to ::pedeFinal, "tirarVicios" to ::tirarVicios, "manterTom" to ::manterTom, "coresInteligentes" to ::coresInteligentes, "naBatida" to ::naBatida,
        "musicaDoEstilo" to ::musicaDoEstilo, "motion" to ::motion, "graficos" to ::graficos, "graficoNumeros" to ::graficoNumeros, "graficoPalavra" to ::graficoPalavra, "graficoSetas" to ::graficoSetas, "graficoEmojis" to ::graficoEmojis)

    /** Tudo o que muda a imagem da prévia: quando este texto muda, a prévia monta de novo. */
    fun chaveVisual(): String = listOf<Any>(
        estilo, formato, legendas, posicaoLegenda, tamanhoLegenda, corDestaque, caixaAlta, emojis, palavrasChave, visualLegenda, fonteLegenda, fontesProntas,
        animacaoLegenda, palavrasPorVez, corTextoLegenda, alturaLegenda, coresInteligentes, frequenciaTransicao,
        tirarMuletas, tirarRepeticoes, tirarVicios, cortarPausas, intensidadeCortes, respiroCortes, transicaoCorte, velocidade,
        titulo, textoTitulo, chamadaFinal, textoChamada, modeloFinal, assinatura, fechamento, corFechamento, duracaoFechamento, seguraFechamento, forcaFechamento, esperaFechamento, somSomeFechamento, cameraFechamento, configTitulo.chave(), configChamada.chave(), graficos, motion, cenasRemovidas,
        efeitoVisual, forcaEfeito, barraProgresso, vinheta,
        zoom, tipoZoom, intensidadeZoom, tremida, seguirRosto, nivelRosto, quemSeguir, rostoPronto, fundoFormato, corFundo,
        marca, textoMarca, posicaoMarca, visualMarca, corMarca, fonteMarca, tamanhoMarca, opacidadeMarca, logoMarca,
        midias.map { it.copy(cor = null, audio = null, musica = null) }, transicaoCenas, duracaoTransicao, versaoAutomatica, combinacao, naBatida && musica, bpmMusica, faseMusica, luzPronta,
        partes, imagens,
    ).joinToString("|")

    /** O que muda só os efeitos sonoros. */
    fun chaveSons(): String = listOf<Any>(sfx, sfxTransicoes, sfxCliques, sfxImpacto, quantidadeSfx, efeitoSomFechamento).joinToString("|")

    /** Opções do projeto em JSON (para reeditar pelo Histórico). */
    fun paraJson(): JSONObject {
        val o = JSONObject()
        o.put("estilo", estilo)
        o.put("posicaoLegenda", posicaoLegenda)
        o.put("tamanhoLegenda", tamanhoLegenda)
        o.put("corDestaque", corDestaque)
        o.put("visualLegenda", visualLegenda)
        o.put("fonteLegenda", fonteLegenda)
        o.put("intensidadeCortes", intensidadeCortes)
        o.put("textoTitulo", textoTitulo)
        o.put("textoChamada", textoChamada)
        configTitulo.paraJson(o)
        configChamada.paraJson(o)
        o.put("climaMusica", climaMusica)
        o.put("faixaMusica", faixaMusica)
        o.put("filtro", filtro)
        o.put("intensidadeZoom", intensidadeZoom)
        o.put("velocidade", velocidade)
        o.put("formato", formato)
        o.put("fundoFormato", fundoFormato)
        o.put("textoMarca", textoMarca)
        o.put("posicaoMarca", posicaoMarca)
        o.put("legendas", legendas)
        o.put("caixaAlta", caixaAlta)
        o.put("caixaVale", true)
        o.put("emojis", emojis)
        o.put("palavrasChave", palavrasChave)
        o.put("cortarPausas", cortarPausas)
        o.put("tirarMuletas", tirarMuletas)
        o.put("tirarRepeticoes", tirarRepeticoes)
        o.put("titulo", titulo)
        o.put("chamadaFinal", chamadaFinal)
        o.put("sfx", sfx)
        o.put("sfxTransicoes", sfxTransicoes)
        o.put("sfxCliques", sfxCliques)
        o.put("sfxImpacto", sfxImpacto)
        o.put("musica", musica)
        o.put("abaixarMusica", abaixarMusica)
        o.put("melhorarVoz", melhorarVoz)
        o.put("reduzirRuido", reduzirRuido)
        o.put("nivelarVolume", nivelarVolume)
        o.put("removerEco", removerEco)
        o.put("corAuto", corAuto)
        o.put("zoom", zoom)
        o.put("tremida", tremida)
        o.put("seguirRosto", seguirRosto)
        o.put("nivelRosto", nivelRosto)
        o.put("quemSeguir", quemSeguir)
        o.put("marca", marca)
        o.put("volumeSfx", volumeSfx)
        o.put("intensidadeFiltro", intensidadeFiltro)
        textos.forEach { (k, v) -> o.put(k, v.get()) }
        numeros.forEach { (k, v) -> o.put(k, v.get().toDouble()) }
        ligados.forEach { (k, v) -> o.put(k, v.get()) }
        o.put("versaoAutomatica", versaoAutomatica)
        o.put("cenasRemovidas", org.json.JSONArray(cenasRemovidas.sorted()))
        if (partes.isNotEmpty()) o.put("partes", org.json.JSONArray().apply { partes.forEach { put(it.paraJson()) } })
        if (imagens.isNotEmpty()) o.put("imagens", org.json.JSONArray().apply { imagens.forEach { put(it.paraJson()) } })
        if (midias.isNotEmpty()) o.put("midias", org.json.JSONArray().apply { midias.forEach { put(it.paraJson()) } })
        return o
    }

    fun deJson(o: JSONObject) {
        if (o.has("estilo")) estilo = o.optString("estilo", estilo)
        if (o.has("posicaoLegenda")) posicaoLegenda = o.optString("posicaoLegenda", posicaoLegenda)
        if (o.has("tamanhoLegenda")) tamanhoLegenda = o.optString("tamanhoLegenda", tamanhoLegenda)
        if (o.has("corDestaque")) corDestaque = o.optString("corDestaque", corDestaque)
        if (o.has("visualLegenda")) visualLegenda = o.optString("visualLegenda", visualLegenda)
        if (o.has("fonteLegenda")) fonteLegenda = o.optString("fonteLegenda", fonteLegenda)
        if (o.has("intensidadeCortes")) intensidadeCortes = o.optString("intensidadeCortes", intensidadeCortes)
        if (o.has("textoTitulo")) textoTitulo = o.optString("textoTitulo", textoTitulo)
        if (o.has("textoChamada")) textoChamada = o.optString("textoChamada", textoChamada)
        configTitulo.deJson(o)
        configChamada.deJson(o)
        if (o.has("climaMusica")) climaMusica = o.optString("climaMusica", climaMusica)
        if (o.has("faixaMusica")) faixaMusica = o.optString("faixaMusica", faixaMusica)
        if (o.has("filtro")) filtro = o.optString("filtro", filtro)
        if (o.has("intensidadeZoom")) intensidadeZoom = o.optString("intensidadeZoom", intensidadeZoom)
        if (o.has("velocidade")) velocidade = o.optString("velocidade", velocidade)
        if (o.has("formato")) formato = o.optString("formato", formato)
        if (o.has("fundoFormato")) fundoFormato = o.optString("fundoFormato", fundoFormato)
        if (o.has("textoMarca")) textoMarca = o.optString("textoMarca", textoMarca)
        if (o.has("posicaoMarca")) posicaoMarca = o.optString("posicaoMarca", posicaoMarca)
        if (o.has("legendas")) legendas = o.optBoolean("legendas", legendas)
        if (o.has("caixaAlta")) caixaAlta = o.optBoolean("caixaAlta", caixaAlta)
        // projetos antigos: nestes visuais o botão de maiúsculas não valia, então mantém a cara que tinham
        if (!o.has("caixaVale")) VisuaisLegenda.caixaNatural(o.optString("visualLegenda"))?.let { caixaAlta = it }
        if (o.has("emojis")) emojis = o.optBoolean("emojis", emojis)
        if (o.has("palavrasChave")) palavrasChave = o.optBoolean("palavrasChave", palavrasChave)
        if (o.has("cortarPausas")) cortarPausas = o.optBoolean("cortarPausas", cortarPausas)
        if (o.has("tirarMuletas")) tirarMuletas = o.optBoolean("tirarMuletas", tirarMuletas)
        if (o.has("tirarRepeticoes")) tirarRepeticoes = o.optBoolean("tirarRepeticoes", tirarRepeticoes)
        if (o.has("titulo")) titulo = o.optBoolean("titulo", titulo)
        if (o.has("chamadaFinal")) chamadaFinal = o.optBoolean("chamadaFinal", chamadaFinal)
        if (o.has("sfx")) sfx = o.optBoolean("sfx", sfx)
        if (o.has("sfxTransicoes")) sfxTransicoes = o.optBoolean("sfxTransicoes", sfxTransicoes)
        if (o.has("sfxCliques")) sfxCliques = o.optBoolean("sfxCliques", sfxCliques)
        if (o.has("sfxImpacto")) sfxImpacto = o.optBoolean("sfxImpacto", sfxImpacto)
        if (o.has("musica")) musica = o.optBoolean("musica", musica)
        if (o.has("abaixarMusica")) abaixarMusica = o.optBoolean("abaixarMusica", abaixarMusica)
        if (o.has("melhorarVoz")) melhorarVoz = o.optBoolean("melhorarVoz", melhorarVoz)
        if (o.has("reduzirRuido")) reduzirRuido = o.optBoolean("reduzirRuido", reduzirRuido)
        if (o.has("nivelarVolume")) nivelarVolume = o.optBoolean("nivelarVolume", nivelarVolume)
        if (o.has("removerEco")) removerEco = o.optBoolean("removerEco", removerEco)
        if (o.has("corAuto")) corAuto = o.optBoolean("corAuto", corAuto)
        if (o.has("zoom")) zoom = o.optBoolean("zoom", zoom)
        if (o.has("tremida")) tremida = o.optBoolean("tremida", tremida)
        if (o.has("seguirRosto")) seguirRosto = o.optBoolean("seguirRosto", seguirRosto)
        if (o.has("nivelRosto")) nivelRosto = o.optString("nivelRosto", nivelRosto)
        if (o.has("quemSeguir")) quemSeguir = o.optString("quemSeguir", quemSeguir)
        if (o.has("marca")) marca = o.optBoolean("marca", marca)
        if (o.has("volumeSfx")) volumeSfx = o.optDouble("volumeSfx", volumeSfx.toDouble()).toFloat()
        if (o.has("intensidadeFiltro")) intensidadeFiltro = o.optDouble("intensidadeFiltro", intensidadeFiltro.toDouble()).toFloat()
        textos.forEach { (k, v) -> if (o.has(k)) v.set(o.optString(k, v.get())) }
        numeros.forEach { (k, v) -> if (o.has(k)) v.set(o.optDouble(k, v.get().toDouble()).toFloat()) }
        ligados.forEach { (k, v) -> if (o.has(k)) v.set(o.optBoolean(k, v.get())) }
        posicaoMarca = MarcaDagua.lugar(posicaoMarca)
        versaoAutomatica = o.optInt("versaoAutomatica", versaoAutomatica)
        o.optJSONArray("cenasRemovidas")?.let { a -> cenasRemovidas = (0 until a.length()).map { a.getString(it) }.toSet() }
        // edição guardada antes destas novidades: continua com a cara que tinha
        if (o.has("estilo") && !o.has("modeloFinal")) { modeloFinal = "texto"; assinatura = false }
        // antes o final vinha escondido dentro do estilo. O de Cinema e o de História continuam; o clarão branco do Clean saiu
        if (o.has("estilo") && !o.has("fechamento")) {
            val dele = if (assinatura) Fechamentos.doEstilo(combinacao.ifEmpty { estilo }) else null
            fechamento = dele?.first ?: "nenhum"
            fechamentoDoEstilo = dele != null
            if (dele != null) duracaoFechamento = dele.second
        }
        // o estilo Noite saiu do app: a edição guardada com ele abre no Viral, sem as luzes
        if (combinacao == "noite") combinacao = ""
        if (efeitoVisual == "balada") efeitoVisual = "nenhum"
        midias = try { Midia.lista(o.optJSONArray("midias")) } catch (_: Exception) { emptyList() }
        partes = try { Parte.lista(o.optJSONArray("partes")) } catch (_: Exception) { emptyList() }
        imagens = try { ImagemPorCima.lista(o.optJSONArray("imagens")) } catch (_: Exception) { emptyList() }
    }

    /** Separa a fala por mídia (com as correções da pessoa) antes de refazer o vídeo leve. */
    fun guardarFala() {
        val todas = palavras ?: return
        for (m in midias.filter { !it.foto }.distinctBy { it.offset }) {
            falaDaMidia[m.uri] = todas.filter { (it.inicio + it.fim) / 2 in m.offset..(m.offset + m.dur) }.map { it.copy(inicio = it.inicio - m.offset, fim = it.fim - m.offset) }
        }
    }

    /** Aplica o estilo escolhido: cada um tem a sua receita completa em Combinacoes.kt. */
    fun aplicarEstilo(e: Estilo) = Combinacoes.usarEstilo(this, e)

    init {
        aplicarEstilo(estiloPorId(estiloInicial))
    }
}

@Composable
fun TelaEditar(
    prefs: Preferencias,
    estiloInicial: String,
    ferramentaInicial: Ferramenta?,
    projetoSalvo: String? = null,
    /** Continuar uma edição que ficou guardada nos rascunhos. */
    rascunho: String? = null,
    aoOutro: () -> Unit,
    aoVoltar: () -> Unit,
) {
    val p = LocalPaleta.current
    val contexto = LocalContext.current
    // Reeditar do Histórico: volta com as opções e a fala já reconhecida (com as correções).
    val guardado = remember { rascunho?.let { Rascunhos.abrir(contexto, it) } }
    val salvo = remember {
        projetoSalvo?.let { ProjetosSalvos.carregar(contexto, it) }
            ?: guardado?.let { g -> g.video?.let { ProjetosSalvos.Salvo(it, 0L, g.palavras, g.opcoes) } }
    }
    val projeto = remember {
        Projeto(prefs, estiloInicial).also { pr ->
            if (salvo != null) {
                pr.deJson(salvo.opcoes)
                pr.palavras = salvo.palavras
                pr.videoTranscrito = salvo.video
            } else if (guardado != null) pr.deJson(guardado.opcoes)
            if (guardado != null) {
                pr.editarSozinho = guardado.editarSozinho
                pr.midiasNovas = guardado.novas
                // rascunho que o app já editou volta para "Foi isso que eu mudei"
                pr.mostrarResumo = pr.resumoAutomatico.isNotEmpty() && guardado.video != null && guardado.palavras != null
            }
        }
    }

    var video by rememberSaveable { mutableStateOf<String?>(salvo?.video) }
    var semOriginal by remember { mutableStateOf(false) }
    var miniatura by remember { mutableStateOf<Bitmap?>(rascunho?.let { capaDoInicio(it) }) }
    var duracao by remember { mutableStateOf("") }
    var ferramenta by remember { mutableStateOf(ferramentaInicial ?: Ferramenta.Tudo) }
    var exportar by remember { mutableStateOf(false) }
    var revisar by remember { mutableStateOf(false) }
    var escolhendo by remember { mutableStateOf(false) }

    // A edição se guarda sozinha: sair sem querer, o celular desligar ou o app fechar não perde nada.
    val idRascunho = remember { rascunho ?: Rascunhos.novoId() }
    val gravado = remember { mutableStateOf<String?>(if (rascunho != null || projetoSalvo != null) Rascunhos.texto(projeto, salvo?.video) else null) }
    fun guardarAgora() {
        val t = Rascunhos.texto(projeto, video) ?: return
        if (t == gravado.value) return
        gravado.value = t
        Rascunhos.gravar(contexto, idRascunho, t)
        prefs.mudar(Rascunhos.ABERTO, idRascunho)
    }
    LaunchedEffect(Unit) {
        if (rascunho != null) prefs.mudar(Rascunhos.ABERTO, rascunho)
        while (true) {
            kotlinx.coroutines.delay(1500)
            val t = Rascunhos.texto(projeto, video)
            if (t != null && t != gravado.value) {
                gravado.value = t
                withContext(Dispatchers.IO) { Rascunhos.gravar(contexto, idRascunho, t) }
                prefs.mudar(Rascunhos.ABERTO, idRascunho)
            }
        }
    }
    val donoDaTela = androidx.compose.ui.platform.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(donoDaTela) {
        val ouvinte = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_PAUSE) guardarAgora() }
        donoDaTela.lifecycle.addObserver(ouvinte)
        onDispose { donoDaTela.lifecycle.removeObserver(ouvinte) }
    }
    fun sair(para: () -> Unit) {
        guardarAgora()
        prefs.mudar(Rascunhos.ABERTO, "")
        if (Rascunhos.existe(contexto, idRascunho)) android.widget.Toast.makeText(contexto, tr("Edição guardada em Rascunhos"), android.widget.Toast.LENGTH_SHORT).show()
        para()
    }

    // Voltar anda um passo de cada vez: fecha a gaveta aberta, volta para o começo do editor e só então pergunta se quer sair.
    var querSair by remember { mutableStateOf(false) }
    fun voltarUmPasso() {
        if (ferramenta != Ferramenta.Tudo && video != null && !projeto.reconhecendo) ferramenta = Ferramenta.Tudo
        else if (video != null && !projeto.mostrarResumo) querSair = true
        else sair(aoVoltar)
    }
    BackHandler { voltarUmPasso() }
    // a prévia sabe em que aba a pessoa está, e o botão "Mudar aqui" dela abre a aba certa
    LaunchedEffect(ferramenta) { EstadoPrevia.aba = ferramenta }
    LaunchedEffect(EstadoPrevia.abrirImagem) { if (EstadoPrevia.abrirImagem) { EstadoPrevia.abrirImagem = false; ferramenta = Ferramenta.Imagem } }
    LaunchedEffect(EstadoPrevia.mudarParte) { if (EstadoPrevia.mudarParte) { EstadoPrevia.mudarParte = false; ferramenta = Ferramenta.Partes } }
    OuvirFala(projeto, prefs, video)
    val historico = remember { PassosDaEdicao(projeto) }
    AcompanharHistorico(historico, projeto, video)

    val escopo = rememberCoroutineScope()
    var acrescentar by remember { mutableStateOf(false) }
    var problema by remember { mutableStateOf("") }

    /** Junta o que a pessoa escolheu num vídeo leve; depois o app ouve a fala e edita sozinho. */
    fun juntar(atuais: List<Midia>, uris: List<Uri>, sozinho: Boolean) {
        if (projeto.reconhecendo) return
        projeto.reconhecendo = true
        projeto.faseFala = 0
        projeto.vaiEditar = sozinho
        projeto.etapaFala = tr("Abrindo os seus vídeos e fotos")
        projeto.progressoFala = 0f
        problema = ""
        projeto.chegando = uris.map { it.toString() }
        escopo.launch {
            ai.editando.app.Trabalho.comecar(contexto)
            try {
                val primeiro = maxOf((System.currentTimeMillis() / 1000 % 1_000_000_000).toInt(), (atuais.maxOfOrNull { it.id } ?: 0) + 1)
                val cabem = (Juncao.MAXIMO - atuais.size).coerceAtLeast(0)
                val (novas, ruins) = withContext(Dispatchers.IO) { Juncao.olhar(contexto, uris.take(cabem), primeiro) { projeto.progressoFala = it } }
                if (atuais.isEmpty() && novas.isEmpty()) throw ErroMidia(tr("Não consegui abrir o que você escolheu. Se estiver só na nuvem do Google Fotos, baixe primeiro."))
                val todas = Juncao.arrumar(atuais, novas)
                projeto.etapaFala = tr("Juntando os seus vídeos e fotos")
                projeto.progressoFala = 0f
                val leve = Juncao.montar(contexto, todas) { projeto.progressoFala = it }
                withContext(Dispatchers.IO) { todas.forEach { m -> if (UltimosQuadros.MINIATURAS.get(m.id) == null) Juncao.miniatura(contexto, m)?.let { UltimosQuadros.guardarMiniatura(m.id, it) } } }
                projeto.palavras = null
                projeto.midias = todas
                projeto.midiasNovas = if (sozinho) emptySet() else novas.map { it.id }.toSet()
                projeto.editarSozinho = sozinho
                projeto.chegando = emptyList()
                if (sozinho) projeto.resumoAutomatico = ""
                ferramenta = if (sozinho) Ferramenta.Tudo else Ferramenta.Cenas
                video = leve
                if (ruins > 0) problema = tr("{0} não abriram e ficaram de fora. Se estiverem só na nuvem do Google Fotos, baixe primeiro.", ruins)
                else if (uris.size > cabem) problema = tr("Cabem até {0} vídeos e fotos. Os que passaram ficaram de fora.", Juncao.MAXIMO)
            } catch (e: kotlinx.coroutines.CancellationException) {
                projeto.reconhecendo = false
                throw e
            } catch (e: Throwable) {
                projeto.reconhecendo = false
                projeto.chegando = emptyList()
                problema = if (e is ErroMidia) e.message ?: "" else motivoSimplesGeral(e)
            } finally {
                ai.editando.app.Trabalho.terminar()
            }
        }
    }

    fun receber(uris: List<Uri>) {
        if (uris.isEmpty()) return
        // guarda o acesso aos originais para poder reeditar pelo Histórico depois
        for (u in uris) try {
            contexto.contentResolver.takePersistableUriPermission(u, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: Exception) {
        }
        if (acrescentar && video != null) {
            // leva junto a fala já ouvida, com as correções que a pessoa fez
            val fala = projeto.palavras
            if (projeto.midias.isEmpty()) escopo.launch {
                val esta = withContext(Dispatchers.IO) { Juncao.olhar(contexto, listOf(Uri.parse(video)), (System.currentTimeMillis() / 1000 % 1_000_000_000).toInt() - 1) {} }.first
                if (fala != null) esta.forEach { projeto.falaDaMidia[it.uri] = fala }
                juntar(esta, uris, false)
            } else {
                projeto.guardarFala()
                juntar(projeto.midias, uris, false)
            }
        } else if (uris.size == 1 && !Juncao.ehFoto(contexto, uris[0])) {
            projeto.midias = emptyList()
            projeto.partes = emptyList()
            projeto.imagens = emptyList()
            projeto.resumoAutomatico = ""
            video = uris[0].toString()
        } else juntar(emptyList(), uris, true)
    }

    val escolher = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(Juncao.MAXIMO)) { receber(it) }
    // "Arquivos do celular": só mostra o que está no aparelho (não tenta baixar da nuvem do Google Fotos).
    val escolherArquivo = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { receber(it) }
    // o app fechou enquanto juntava: recomeça de onde parou
    LaunchedEffect(Unit) {
        val falta = guardado?.chegando ?: emptyList()
        if (falta.isEmpty()) return@LaunchedEffect
        if (video == null) juntar(emptyList(), falta.map { Uri.parse(it) }, true)
        else { acrescentar = true; receber(falta.map { Uri.parse(it) }) }
    }
    var trocandoOriginal by remember { mutableStateOf(false) }
    fun abrirGaleria() { acrescentar = false; escolhendo = true }
    fun adicionar() { acrescentar = true; escolhendo = true }

    LaunchedEffect(video) {
        val atual = video ?: return@LaunchedEffect
        withContext(Dispatchers.IO) {
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(contexto, Uri.parse(atual))
                miniatura = projeto.midias.firstOrNull()?.let { UltimosQuadros.MINIATURAS.get(it.id) ?: Juncao.miniatura(contexto, it) } ?: r.getFrameAtTime(1_000_000)
                val ms = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                duracao = "%d:%02d".format(ms / 60000, (ms / 1000) % 60)
                semOriginal = false
                // Escolheu de novo o mesmo vídeo de um projeto salvo: aproveita a fala já reconhecida.
                if (trocandoOriginal && projeto.midias.isEmpty() && salvo != null && salvo.palavras != null && salvo.duracaoMs > 0 && kotlin.math.abs(ms - salvo.duracaoMs) < 700) {
                    withContext(Dispatchers.Main) {
                        projeto.palavras = salvo.palavras
                        projeto.videoTranscrito = atual
                    }
                }
            } catch (_: Exception) {
                miniatura = null
                duracao = ""
                if (projeto.midias.isNotEmpty()) withContext(Dispatchers.Main) {
                    // o vídeo leve foi apagado para poupar espaço: monta de novo com os originais
                    projeto.guardarFala()
                    juntar(projeto.midias, emptyList(), projeto.editarSozinho)
                } else if (salvo != null && atual == salvo.video) semOriginal = true
            } finally {
                r.release()
            }
        }
    }

    // Lembra as escolhas da legenda para o próximo vídeo já começar igual.
    LaunchedEffect(projeto.visualLegenda, projeto.fonteLegenda, projeto.posicaoLegenda, projeto.tamanhoLegenda, projeto.animacaoLegenda) {
        if (projeto.combinacao.isNotEmpty()) return@LaunchedEffect // é da edição pronta, não um gosto da pessoa
        prefs.mudar("leg_visual", projeto.visualLegenda)
        prefs.mudar("leg_fonte", projeto.fonteLegenda)
        prefs.mudar("leg_posicao", projeto.posicaoLegenda)
        prefs.mudar("leg_tamanho", projeto.tamanhoLegenda)
        prefs.mudar("leg_animacao", projeto.animacaoLegenda)
    }
    // A marca também: quem põe o @ num vídeo quer ele igual no próximo.
    LaunchedEffect(projeto.posicaoMarca, projeto.visualMarca, projeto.corMarca, projeto.fonteMarca, projeto.logoMarca, projeto.textoMarca) {
        prefs.mudar("marca_posicao", projeto.posicaoMarca)
        prefs.mudar("marca_visual", projeto.visualMarca)
        prefs.mudar("marca_cor", projeto.corMarca)
        prefs.mudar("marca_fonte", projeto.fonteMarca)
        prefs.mudar("marca_logo", projeto.logoMarca)
        if (projeto.textoMarca.isNotBlank()) prefs.mudar("marca_texto", projeto.textoMarca)
    }
    LaunchedEffect(projeto.tamanhoMarca, projeto.opacidadeMarca) {
        kotlinx.coroutines.delay(400)
        prefs.mudar("marca_tamanho", projeto.tamanhoMarca)
        prefs.mudar("marca_opacidade", projeto.opacidadeMarca)
    }

    // Fonte da legenda: baixa quando a pessoa escolhe (uma vez só) e a prévia redesenha.
    LaunchedEffect(FontesLegenda.precisa(projeto)) {
        for (id in FontesLegenda.precisa(projeto)) if (!FontesLegenda.pronta(id)) {
            val ok = withContext(Dispatchers.IO) { FontesLegenda.baixar(contexto, id) }
            if (ok) projeto.fontesProntas++
        }
    }

    // Fontes dos títulos: baixam quando a pessoa escolhe.
    LaunchedEffect(projeto.configTitulo.fonte, projeto.configChamada.fonte, projeto.fonteMarca) {
        for (id in listOf(projeto.configTitulo.fonte, projeto.configChamada.fonte, projeto.fonteMarca)) {
            if (!FontesLegenda.pronta(id)) {
                val ok = withContext(Dispatchers.IO) { FontesLegenda.baixar(contexto, id) }
                if (ok) projeto.fontesProntas++
            }
        }
    }

    // Arrumar a edição (legenda e animações): ocupa a tela toda no lugar do editor
    val videoRevisar = video
    if (revisar && videoRevisar != null) {
        RevisarEdicao(projeto, videoRevisar) {
            revisar = false
            // a prévia volta na fala que a pessoa acabou de arrumar, e não no começo do vídeo
            projeto.pontoCorrigir = null
            if (projeto.posicaoPrevia > 0.3) EstadoPrevia.irPara = (projeto.posicaoPrevia - 0.8).coerceAtLeast(0.0)
            // as correções também ficam guardadas para a próxima vez que este vídeo for usado
            val certas = projeto.palavras
            projeto.guardarFala()
            val porVideo = if (projeto.midias.isEmpty()) listOf(videoRevisar to (certas ?: emptyList())) else projeto.midias.filter { !it.foto }.distinctBy { it.uri }.map { it.uri to (projeto.falaDaMidia[it.uri] ?: emptyList()) }
            val idioma = prefs.texto("idioma", ai.editando.app.Idioma.atual)
            escopo.launch(Dispatchers.IO) { porVideo.forEach { (v, l) -> if (l.isNotEmpty()) MemoriaFala.guardar(contexto, v, idioma, l) } }
        }
        return
    }

    // Fala guardada entra num piscar: só mostra "Preparando" quando demora de verdade.
    var demorou by remember { mutableStateOf(false) }
    LaunchedEffect(projeto.reconhecendo) {
        if (projeto.reconhecendo) kotlinx.coroutines.delay(300)
        demorou = projeto.reconhecendo
    }
    val videoPronto = video

    if (projeto.reconhecendo && demorou) {
        // o passo de montar a edição continua na lista mesmo depois de feito
        var comEdicao by remember { mutableStateOf(false) }
        if (projeto.editarSozinho || projeto.vaiEditar) comEdicao = true
        TelaPreparando(
            miniatura, projeto.faseFala, projeto.midias.isNotEmpty() || projeto.chegando.isNotEmpty(), comEdicao,
            projeto.progressoFala.coerceIn(0f, 1f), projeto.etapaFala,
        ) { sair(aoVoltar) }
    } else if (projeto.mostrarResumo && videoPronto != null && !projeto.reconhecendo && !semOriginal) {
        ResumoDaEdicao(
            projeto, videoPronto, miniatura, exportando = exportar,
            aoExportar = { exportar = true },
            aoNaMao = { projeto.mostrarResumo = false },
            aoVoltar = { sair(aoVoltar) },
        )
    } else MoldeEditor(
        titulo = if (guardado != null) tr("Continuar a edição") else if (salvo != null) tr("Reeditar vídeo") else tr("Novo projeto"),
        historico = historico,
        textoExportar = if (projeto.reconhecendo) tr("Carregando") else tr("Exportar"),
        podeExportar = video != null && !projeto.reconhecendo,
        ferramenta = ferramenta,
        aoVoltar = { voltarUmPasso() },
        aoExportar = { exportar = true },
        aoFerramenta = { ferramenta = it },
        // com a aba "Editar tudo" mostrando o botão cheio, o "Exportar" não disputa com ele
        exportarEmContorno = ferramenta == Ferramenta.Tudo && projeto.resumoAutomatico.isEmpty(),
        semVideo = video == null,
        previa = {
            val atualPrevia = video
            // Exportando: a prévia sai da tela e solta o leitor de vídeo do celular para a exportação usar.
            if (atualPrevia == null) {
                if (!projeto.reconhecendo) ConviteVideo { abrirGaleria() }
            } else if (!exportar && !projeto.reconhecendo && projeto.videoTranscrito == atualPrevia && projeto.palavras != null) {
                androidx.compose.runtime.key(atualPrevia) { PreviaAoVivo(projeto, atualPrevia, miniatura) }
            } else {
                Previa(projeto, miniatura, duracao)
            }
        },
        painel = {
            // as cores daqui são as da tela de edição, não as do resto do app
            val p = LocalPaleta.current
            AvisoFala(projeto)
            // Enquanto a fala é reconhecida as opções ficam apagadas: não daria para ver o resultado na prévia.
            Box {
                Column(Modifier.fillMaxWidth().alpha(if (projeto.reconhecendo) 0.35f else 1f)) {
                    val borda = Modifier.fillMaxWidth().padding(horizontal = 18.dp)
                    when (ferramenta) {
                        Ferramenta.Tudo -> Column(borda.padding(top = 10.dp)) {
                            video?.let { BotaoEditarSozinho(projeto, it) }
                            if (projeto.resumoAutomatico.isEmpty()) Text(
                                tr("Um toque e o vídeo sai editado: estilo, cortes, legenda e sons. Depois você muda o que quiser nas outras abas."),
                                color = p.textoSuave, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 12.dp),
                            )
                            if (projeto.palavras != null) PedidoDaEdicao(projeto)
                        }
                        Ferramenta.Cenas -> {
                            FaixaCenas(projeto, aoAjustar = { id, f -> projeto.videoEscolhido = id; ferramenta = f }) { adicionar() }
                            Column(borda) {
                                if (video != null) Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(onClick = { abrirGaleria() }) {
                                        Icon(Icons.Outlined.SwapHoriz, contentDescription = null, tint = p.roxoTexto, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (projeto.midias.isEmpty()) tr("Trocar o vídeo") else tr("Começar com outros"), color = p.roxoTexto)
                                    }
                                }
                                PainelCenas(projeto) { if (video == null) abrirGaleria() else adicionar() }
                            }
                        }
                        Ferramenta.Partes -> Column(borda) { PainelPartes(projeto, miniatura, aoAbrir = { ferramenta = it }) { revisar = true } }
                        Ferramenta.Imagem -> Column(borda) { PainelImagem(projeto, video) }
                        Ferramenta.Estilos -> {
                            Column(borda) { EscolhaDoVideo(projeto, ferramenta) }
                            FileiraEstilos(projeto, prefs, miniatura)
                        }
                        else -> Column(borda) {
                            EscolhaDoVideo(projeto, ferramenta)
                            if (ferramenta == Ferramenta.Legendas && projeto.palavras != null && projeto.videoTranscrito == video && video != null) {
                                Row(
                                    Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(14.dp)).background(p.superficie).clickable { revisar = true }.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Outlined.Edit, contentDescription = null, tint = p.roxoTexto, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(tr("Corrigir a legenda"), color = p.texto, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                                        Text(tr("Toque na palavra que saiu errada"), color = p.textoSuave, fontSize = 13.sp, lineHeight = 17.sp)
                                    }
                                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = p.textoSuave)
                                }
                            }
                            PainelFerramenta(ferramenta, projeto, prefs, miniatura)
                        }
                    }
                }
                if (projeto.reconhecendo) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .pointerInput(Unit) { detectTapGestures { } },
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        },
    )

    val atual = video
    if (exportar && atual != null) {
        DialogoExportar(
            prefs, projeto, atual,
            capa = miniatura,
            aoArrumar = {
                exportar = false
                revisar = true
            },
            aoPronto = {
                // o vídeo pronto já fica no Histórico, com o botão Reeditar: o rascunho dele não precisa mais existir
                gravado.value = Rascunhos.texto(projeto, video)
                Rascunhos.apagar(contexto, idRascunho)
                prefs.mudar(Rascunhos.ABERTO, "")
            },
            aoOutro = { prefs.mudar(Rascunhos.ABERTO, ""); aoOutro() },
        ) { exportar = false }
    }

    if (semOriginal) {
        AlertDialog(
            onDismissRequest = { semOriginal = false },
            title = { Text(tr("Escolha o vídeo original de novo")) },
            text = {
                Text(
                    tr("Não consegui abrir o vídeo original deste projeto (ele pode ter sido apagado ou movido). ") +
                        tr("Escolha o mesmo vídeo de novo: a legenda que você já corrigiu continua salva."),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    semOriginal = false
                    trocandoOriginal = true
                    acrescentar = false
                    escolhendo = true
                }) { Text(tr("Escolher vídeo"), color = p.roxoTexto, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { semOriginal = false }) { Text(tr("Agora não"), color = p.textoSuave) } },
            containerColor = p.superficie,
            titleContentColor = p.texto,
            textContentColor = p.textoSuave,
        )
    }

    if (querSair) AlertDialog(
        onDismissRequest = { querSair = false },
        title = { Text(tr("Quer sair da edição?")) },
        text = { Text(tr("Pode sair tranquilo: ela fica guardada em Rascunhos, do jeito que está."), fontSize = 16.sp, lineHeight = 22.sp) },
        confirmButton = { TextButton(onClick = { querSair = false }) { Text(tr("Continuar editando"), color = p.roxoTexto, fontSize = 16.sp, fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = { querSair = false; sair(aoVoltar) }) { Text(sairDoEditor(), color = p.texto, fontSize = 16.sp) } },
        containerColor = p.superficie, titleContentColor = p.texto, textContentColor = p.texto,
    )

    if (problema.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { problema = "" },
            title = { Text(tr("Atenção")) },
            text = { Text(problema) },
            confirmButton = { TextButton(onClick = { problema = "" }) { Text(tr("Entendi"), color = p.roxoTexto, fontWeight = FontWeight.Bold) } },
            containerColor = p.superficie, titleContentColor = p.texto, textContentColor = p.textoSuave,
        )
    }

    // Escolher o vídeo: galeria (Google Fotos) ou arquivos que estão no celular
    if (escolhendo) {
        AlertDialog(
            onDismissRequest = { escolhendo = false },
            title = { Text(if (acrescentar) tr("Adicionar vídeos e fotos") else tr("Escolher vídeos e fotos")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr("Pode marcar vários de uma vez, na ordem em que devem aparecer. O app junta tudo num vídeo só, já editado."), color = p.texto, fontSize = 14.sp, lineHeight = 19.sp)
                    OpcaoEscolha(Icons.Outlined.VideoLibrary, tr("Galeria"), tr("Seus vídeos, fotos e o Google Fotos")) {
                        escolhendo = false
                        escolher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                    }
                    OpcaoEscolha(Icons.Outlined.FolderOpen, tr("Arquivos do celular"), tr("Mais rápido: só o que já está no aparelho")) {
                        escolhendo = false
                        escolherArquivo.launch(arrayOf("video/*", "image/*"))
                    }
                    Text(
                        tr("Se a galeria ficar em \"Preparando a mídia\" e der erro, o vídeo está só na nuvem do Google Fotos. ") +
                            tr("Abra ele no Google Fotos, toque em ⋮ e em Baixar. Depois escolha por \"Arquivos do celular\"."),
                        color = p.textoSuave,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                    )
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { escolhendo = false }) { Text(tr("Cancelar"), color = p.textoSuave) } },
            containerColor = p.superficie,
            titleContentColor = p.texto,
        )
    }
}

// ------------------------------------------------------------------ desenho do editor

/** As abas de baixo: cada uma junta as ferramentas de um assunto. */
private enum class GrupoEditor(val rotulo: String, val ferramentas: List<Ferramenta>) {
    Tudo(tr("Editar tudo"), listOf(Ferramenta.Tudo, Ferramenta.Partes)),
    Video(tr("Vídeo"), listOf(Ferramenta.Cenas, Ferramenta.Imagem, Ferramenta.Cortes, Ferramenta.Final, Ferramenta.Velocidade, Ferramenta.Formato)),
    Legenda(tr("Legenda"), listOf(Ferramenta.Legendas)),
    Som(tr("Som"), listOf(Ferramenta.Musica, Ferramenta.Audio)),
    Visual(tr("Visual"), listOf(Ferramenta.Estilos, Ferramenta.Cor, Ferramenta.Zoom, Ferramenta.Efeitos)),
    Texto(tr("Texto"), listOf(Ferramenta.Titulos, Ferramenta.Marca)),
}

/**
 * O editor só com o desenho: barra de cima, prévia, painel da ferramenta e as abas.
 * Sempre escuro, para o vídeo aparecer. Os dados vêm por fora (a Vitrine usa exemplos).
 */
@Composable
internal fun MoldeEditor(
    titulo: String,
    textoExportar: String,
    podeExportar: Boolean,
    ferramenta: Ferramenta,
    aoVoltar: () -> Unit,
    aoExportar: () -> Unit,
    aoFerramenta: (Ferramenta) -> Unit,
    /** "Exportar" só em contorno, quando a tela já tem outro botão cheio. */
    exportarEmContorno: Boolean = false,
    /** Ainda não tem vídeo nem foto: a tela mostra só o convite, sem abas e sem "Exportar". */
    semVideo: Boolean = false,
    /** Os passos para o Desfazer e o Refazer (nulo na Vitrine). */
    historico: PassosDaEdicao? = null,
    previa: @Composable () -> Unit,
    painel: @Composable () -> Unit,
) = ComPaleta(PaletaEdicao) {
    val p = LocalPaleta.current
    BarrasClaras()
    val grupo = GrupoEditor.entries.first { ferramenta in it.ferramentas }
    // cada aba volta na ferramenta em que a pessoa estava
    val ultima = remember { HashMap<GrupoEditor, Ferramenta>() }
    ultima[grupo] = ferramenta
    Column(
        Modifier
            .fillMaxSize()
            .background(p.fundo)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            // o botão do celular e este fazem a mesma coisa: quem estiver aberto por último (uma gaveta, por exemplo) fecha primeiro
            val doCelular = androidx.activity.compose.LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
            BotaoVoltar(if (ferramenta == Ferramenta.Tudo) sairDoEditor() else tr("Voltar")) { if (doCelular?.hasEnabledCallbacks() == true) doCelular.onBackPressed() else aoVoltar() }
            if (semVideo) {
                Text(
                    titulo, color = p.texto, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                    maxLines = 2, lineHeight = 20.sp, modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                )
                Spacer(Modifier.width(72.dp))
            } else {
                Spacer(Modifier.weight(1f))
                BotaoPasso(Icons.AutoMirrored.Outlined.Undo, tr("Desfazer"), historico?.podeDesfazer == true) { historico?.desfazer() }
                BotaoPasso(Icons.AutoMirrored.Outlined.Redo, tr("Refazer"), historico?.podeRefazer == true) { historico?.refazer() }
                Spacer(Modifier.weight(1f))
                BotaoExportar(textoExportar, podeExportar, exportarEmContorno, aoExportar)
            }
        }

        if (semVideo) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { previa() }
            return@Column
        }

        // A prévia fica sempre à vista: dá para trocar fonte, cor, zoom etc. e ver na hora.
        // Com o teclado aberto ela encolhe e as abas somem, para o campo do texto ficar à vista.
        val escrevendo = WindowInsets.ime.getBottom(LocalDensity.current) > 0
        val tela = androidx.compose.ui.platform.LocalConfiguration.current
        val deitado = tela.screenWidthDp >= 600 && tela.screenWidthDp > tela.screenHeightDp
        // as ferramentas do assunto aberto (quando há mais de uma)
        val ferramentas: @Composable () -> Unit = {
            if (!escrevendo && grupo.ferramentas.size > 1) Column {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp).selectableGroup()) {
                    grupo.ferramentas.forEach { f ->
                        val ativo = f == ferramenta
                        Column(
                            Modifier.heightIn(min = 48.dp).selectable(selected = ativo, role = Role.Tab) { aoFerramenta(f) }.padding(horizontal = 12.dp).width(IntrinsicSize.Max),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(f.rotulo, color = if (ativo) p.texto else p.textoSuave, fontSize = 16.sp, fontWeight = if (ativo) FontWeight.Bold else FontWeight.Medium, maxLines = 1, softWrap = false, modifier = Modifier.padding(top = 10.dp))
                            Box(Modifier.padding(top = 6.dp, bottom = 5.dp).fillMaxWidth().height(3.dp).clip(RoundedCornerShape(3.dp)).background(if (ativo) p.roxo else Color.Transparent))
                        }
                    }
                }
                Divisor()
            }
        }

        if (deitado) Row(Modifier.fillMaxWidth().weight(1f)) {
            // tablet ou celular deitado: vídeo grande de um lado, opções do outro
            Box(Modifier.weight(1f).fillMaxHeight().padding(12.dp), contentAlignment = Alignment.Center) { previa() }
            Column(Modifier.width(if (tela.screenWidthDp >= 900) 420.dp else 330.dp).fillMaxHeight()) {
                ferramentas()
                androidx.compose.runtime.key(ferramenta) {
                    Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())) { painel() }
                }
            }
        } else {
            // a prévia cede altura onde o painel ficava cortado: nomes dos estilos e dos visuais da legenda (tela baixa) e a linha "Fonte" da legenda
            val parte = when {
                escrevendo -> 0.24f
                tela.screenWidthDp >= 600 -> 0.52f
                // arrumando uma imagem com o dedo, o vídeo precisa de mais espaço que as opções
                ferramenta == Ferramenta.Imagem -> if (tela.screenHeightDp < 700) 0.42f else 0.47f
                tela.screenHeightDp < 700 -> if (ferramenta == Ferramenta.Estilos || ferramenta == Ferramenta.Legendas) 0.30f else 0.36f
                ferramenta == Ferramenta.Tudo -> 0.43f
                ferramenta == Ferramenta.Legendas -> 0.33f
                else -> 0.38f
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = (tela.screenHeightDp * parte).dp)
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) { previa() }
            ferramentas()
            androidx.compose.runtime.key(ferramenta) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.TopCenter) {
                    Column(Modifier.fillMaxHeight().widthIn(max = 640.dp).fillMaxWidth().verticalScroll(rememberScrollState())) { painel() }
                }
            }
        }

        if (!escrevendo) BarraDeNomes(GrupoEditor.entries.map { it.rotulo }, grupo.ordinal, fundo = PaletaEscura.superficie, linhas = 2) { i ->
            val g = GrupoEditor.entries[i]
            aoFerramenta(ultima[g] ?: g.ferramentas.first())
        }
    }
}

/** O botão lilás da barra de cima das telas de edição (apagado quando ainda não dá para exportar). */
@Composable
internal fun BotaoExportar(texto: String, ligado: Boolean, contorno: Boolean = false, aoClicar: () -> Unit) {
    val p = LocalPaleta.current
    val cheio = ligado && !contorno
    Box(
        Modifier.padding(end = 8.dp).heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
            .background(if (cheio) p.roxo else if (ligado) Color.Transparent else p.superficie)
            .then(if (ligado && contorno) Modifier.border(2.dp, p.bordaCampo, RoundedCornerShape(12.dp)) else Modifier)
            .clickable(enabled = ligado, role = Role.Button) { aoClicar() }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) { Text(texto, color = if (cheio) p.sobreRoxo else if (ligado) p.texto else p.textoSuave, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
}

// ------------------------------------------------------------------ prévia

internal fun proporcao(formato: String): Float = when (formato) {
    "1:1" -> 1f
    "4:5" -> 4f / 5f
    "16:9" -> 16f / 9f
    "3:4" -> 3f / 4f
    "2:3" -> 2f / 3f
    "21:9" -> 21f / 9f
    else -> 9f / 16f
}

/** Projeto novo, ainda sem nada: um convite só, no meio da tela. */
@Composable
internal fun ConviteVideo(aoEscolher: () -> Unit) {
    val p = LocalPaleta.current
    Column(
        Modifier.verticalScroll(rememberScrollState()).widthIn(max = 420.dp).fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            tr("Comece pelo seu vídeo"), color = p.texto, fontSize = 30.sp, lineHeight = 33.sp, fontFamily = FonteTitulo,
            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
        )
        Text(
            tr("Escolha um ou vários de uma vez. Pode misturar vídeos e fotos."), color = p.textoSuave, fontSize = 16.sp,
            lineHeight = 22.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp, bottom = 24.dp),
        )
        BotaoLilas(tr("Escolher vídeos e fotos"), aoClicar = aoEscolher)
    }
}

@Composable
private fun Previa(
    projeto: Projeto,
    miniatura: Bitmap?,
    duracao: String,
) {
    val p = LocalPaleta.current
    val prop = proporcao(projeto.formato)
    val largura = if (prop < 1f) Modifier else Modifier.fillMaxWidth()
    Box(
        Modifier
            .then(largura)
            .aspectRatio(prop)
            .clip(RoundedCornerShape(6.dp))
            .background(FundoExemplo),
    ) {
        if (miniatura != null) {
            Image(
                miniatura.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = ColorFilter.colorMatrix(ColorMatrix(Filtros.conta(projeto).android())),
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (projeto.estilo == "cinematografico") BarrasCinema(1f)

        if (projeto.titulo) {
            Text(
                projeto.textoTitulo.ifBlank { tr("Título automático") }.uppercase(),
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 26.dp, start = 14.dp, end = 14.dp)
                    .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }

        if (projeto.legendas) {
            AmostraLegenda(projeto.estilo, escala = 0.95f, posicao = projeto.posicaoLegenda)
        }

        if (projeto.marca && projeto.textoMarca.isNotBlank()) {
            Text(
                projeto.textoMarca,
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .align(
                        when (projeto.posicaoMarca) {
                            "ce" -> Alignment.TopStart; "cc" -> Alignment.TopCenter; "me" -> Alignment.CenterStart; "mc" -> Alignment.Center
                            "md" -> Alignment.CenterEnd; "be" -> Alignment.BottomStart; "bc" -> Alignment.BottomCenter; "bd" -> Alignment.BottomEnd
                            else -> Alignment.TopEnd
                        },
                    )
                    .padding(10.dp),
            )
        }

        if (duracao.isNotEmpty()) {
            Text(
                duracao,
                color = Color.White,
                fontSize = 11.sp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(50))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
        if (projeto.velocidade != "1.0") {
            Text(
                "${projeto.velocidade.replace('.', ',')}x",
                color = p.sobreRoxo,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .background(p.roxo, RoundedCornerShape(50))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
fun CampoTexto(valor: String, dica: String, aoMudar: (String) -> Unit) {
    val p = LocalPaleta.current
    OutlinedTextField(
        value = valor,
        onValueChange = aoMudar,
        singleLine = true,
        placeholder = { Text(dica) },
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = p.roxo,
            unfocusedBorderColor = p.bordaCampo,
            focusedContainerColor = p.superficie,
            unfocusedContainerColor = p.superficie,
            cursorColor = p.roxo,
            focusedTextColor = p.texto,
            unfocusedTextColor = p.texto,
            focusedPlaceholderColor = p.textoSuave.copy(alpha = 0.6f),
            unfocusedPlaceholderColor = p.textoSuave.copy(alpha = 0.6f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
    )
}

@Composable
fun Divisor() {
    androidx.compose.material3.HorizontalDivider(
        color = LocalPaleta.current.borda,
        modifier = Modifier.padding(vertical = 4.dp),
    )
}


@Composable
private fun OpcaoEscolha(icone: ImageVector, titulo: String, detalhe: String, aoClicar: () -> Unit) {
    val p = LocalPaleta.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(p.superficie2)
            .clickable { aoClicar() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icone, contentDescription = null, tint = p.roxoTexto, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(12.dp))
        Column {
            Text(titulo, color = p.texto, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(detalhe, color = p.textoSuave, fontSize = 13.sp)
        }
    }
}

/** "Sair" do editor. Nas outras línguas a palavra "Sair" do app quer dizer sair da conta. */
private fun sairDoEditor() = if (ai.editando.app.Idioma.atual == "pt") "Sair" else tr("Fechar")
