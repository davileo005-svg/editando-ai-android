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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import kotlinx.coroutines.withContext

/** Ferramentas do editor (as abas de baixo, estilo CapCut). */
enum class Ferramenta(val rotulo: String, val icone: ImageVector) {
    Legendas(tr("Legendas"), Icons.Outlined.ClosedCaption),
    Cortes(tr("Cortes"), Icons.Outlined.ContentCut),
    Titulos(tr("Títulos"), Icons.Outlined.Title),
    Efeitos(tr("Efeitos"), Icons.Outlined.GraphicEq),
    Musica(tr("Música"), Icons.Outlined.MusicNote),
    Audio(tr("Áudio"), Icons.Outlined.Mic),
    Cor(tr("Cor"), Icons.Outlined.Palette),
    Zoom(tr("Zoom"), Icons.Outlined.ZoomIn),
    Velocidade(tr("Velocidade"), Icons.Outlined.Speed),
    Formato(tr("Formato"), Icons.Outlined.AspectRatio),
    Marca(tr("Marca"), Icons.Outlined.Badge),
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

    // Cortes
    var cortarPausas by mutableStateOf(true)
    var tirarMuletas by mutableStateOf(true)
    var tirarRepeticoes by mutableStateOf(true)
    var intensidadeCortes by mutableStateOf("normal")

    // Títulos
    var titulo by mutableStateOf(false)
    var textoTitulo by mutableStateOf("")
    var chamadaFinal by mutableStateOf(false)
    var textoChamada by mutableStateOf(tr("Siga para mais dicas"))
    /** Tempo, fonte, posição e fundo do título do começo e da chamada do final. */
    val configTitulo = ConfigTitulo("tit", 0f, "preto")
    val configChamada = ConfigTitulo("cha", 3f, "roxo")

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
    var sfxTransicoes by mutableStateOf(true)
    var sfxCliques by mutableStateOf(false)
    var sfxImpacto by mutableStateOf(true)

    // Música
    var musica by mutableStateOf(false)
    var climaMusica by mutableStateOf("animada")
    var volumeMusica by mutableFloatStateOf(prefs.numero("volume_musica", 25f))
    var abaixarMusica by mutableStateOf(true)
    var faixaMusica by mutableStateOf("auto")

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
    var cacheBalanco: Pair<String, FloatArray?>? = null
    var cacheRosto: Pair<String, Rosto.Amostras?>? = null
    /** Muda quando o rosto termina de ser encontrado (para a prévia usar). */
    var rostoPronto by mutableStateOf(0)

    // Áudio
    var melhorarVoz by mutableStateOf(prefs.ligado("audio_voz", true))
    var reduzirRuido by mutableStateOf(prefs.ligado("audio_ruido", true))
    var nivelarVolume by mutableStateOf(prefs.ligado("audio_nivelar", true))
    var removerEco by mutableStateOf(false)

    // Cor
    var corAuto by mutableStateOf(prefs.ligado("cor_auto", true))
    var filtro by mutableStateOf("natural")
    var intensidadeFiltro by mutableFloatStateOf(60f)

    // Zoom
    var zoom by mutableStateOf(true)
    var intensidadeZoom by mutableStateOf("medio")
    var tremida by mutableStateOf(false)
    var seguirRosto by mutableStateOf(false)
    /** Como a câmera segue o rosto: suave, medio ou forte. */
    var nivelRosto by mutableStateOf("medio")
    /** Quem seguir quando tem mais de uma pessoa: fala, todos, maior, esquerda, direita. */
    var quemSeguir by mutableStateOf("fala")

    // Velocidade e formato
    var velocidade by mutableStateOf("1.0")
    var formato by mutableStateOf(prefs.texto("formato", "9:16"))
    var fundoFormato by mutableStateOf("desfocado")

    // Marca d'água
    var marca by mutableStateOf(prefs.ligado("marca_ligada", false))
    var textoMarca by mutableStateOf(prefs.texto("marca_texto", ""))
    var posicaoMarca by mutableStateOf("baixo")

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
    }

    /** Aplica os padrões do estilo escolhido (igual ao app de PC). */
    fun aplicarEstilo(e: Estilo) {
        estilo = e.id
        cortarPausas = e.pausas
        velocidade = if (e.acelerar) "1.2" else "1.0"
        zoom = e.zoom
        sfx = e.sfx
        titulo = e.titulo
        filtro = e.filtro
        caixaAlta = e.id == "viral" || e.id == "publicitario"
    }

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
    aoOutro: () -> Unit,
    aoVoltar: () -> Unit,
) {
    val p = LocalPaleta.current
    val contexto = LocalContext.current
    // Reeditar do Histórico: volta com as opções e a fala já reconhecida (com as correções).
    val salvo = remember { projetoSalvo?.let { ProjetosSalvos.carregar(contexto, it) } }
    val projeto = remember {
        Projeto(prefs, estiloInicial).also { pr ->
            if (salvo != null) {
                pr.deJson(salvo.opcoes)
                pr.palavras = salvo.palavras
                pr.videoTranscrito = salvo.video
            }
        }
    }

    var video by rememberSaveable { mutableStateOf<String?>(salvo?.video) }
    var semOriginal by remember { mutableStateOf(false) }
    var miniatura by remember { mutableStateOf<Bitmap?>(null) }
    var duracao by remember { mutableStateOf("") }
    var ferramenta by remember { mutableStateOf(ferramentaInicial ?: Ferramenta.Legendas) }
    var exportar by remember { mutableStateOf(false) }
    var revisar by remember { mutableStateOf(false) }
    var escolhendo by remember { mutableStateOf(false) }

    BackHandler { aoVoltar() }

    val escolher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            // guarda o acesso ao vídeo original para poder reeditar pelo Histórico depois
            try {
                contexto.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {
            }
            video = uri.toString()
        }
    }
    // "Arquivos do celular": só mostra o que está no aparelho (não tenta baixar da nuvem do Google Fotos).
    val escolherArquivo = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                contexto.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {
            }
            video = uri.toString()
        }
    }
    fun abrirGaleria() { escolhendo = true }

    LaunchedEffect(video) {
        val atual = video ?: return@LaunchedEffect
        withContext(Dispatchers.IO) {
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(contexto, Uri.parse(atual))
                miniatura = r.getFrameAtTime(1_000_000)
                val ms = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                duracao = "%d:%02d".format(ms / 60000, (ms / 1000) % 60)
                semOriginal = false
                // Escolheu de novo o mesmo vídeo de um projeto salvo: aproveita a fala já reconhecida.
                if (salvo != null && salvo.palavras != null && salvo.duracaoMs > 0 && kotlin.math.abs(ms - salvo.duracaoMs) < 700) {
                    withContext(Dispatchers.Main) {
                        projeto.palavras = salvo.palavras
                        projeto.videoTranscrito = atual
                    }
                }
            } catch (_: Exception) {
                miniatura = null
                duracao = ""
                if (salvo != null && atual == salvo.video) semOriginal = true
            } finally {
                r.release()
            }
        }
    }

    // Lembra as escolhas da legenda para o próximo vídeo já começar igual.
    LaunchedEffect(projeto.visualLegenda, projeto.fonteLegenda, projeto.posicaoLegenda, projeto.tamanhoLegenda) {
        prefs.mudar("leg_visual", projeto.visualLegenda)
        prefs.mudar("leg_fonte", projeto.fonteLegenda)
        prefs.mudar("leg_posicao", projeto.posicaoLegenda)
        prefs.mudar("leg_tamanho", projeto.tamanhoLegenda)
    }

    // Fonte da legenda: baixa quando a pessoa escolhe (uma vez só) e a prévia redesenha.
    LaunchedEffect(projeto.fonteLegenda) {
        val id = projeto.fonteLegenda
        if (!FontesLegenda.pronta(id)) {
            val ok = withContext(Dispatchers.IO) { FontesLegenda.baixar(contexto, id) }
            if (ok) projeto.fontesProntas++
        }
    }

    // Fontes dos títulos: baixam quando a pessoa escolhe.
    LaunchedEffect(projeto.configTitulo.fonte, projeto.configChamada.fonte) {
        for (id in listOf(projeto.configTitulo.fonte, projeto.configChamada.fonte)) {
            if (!FontesLegenda.pronta(id)) {
                val ok = withContext(Dispatchers.IO) { FontesLegenda.baixar(contexto, id) }
                if (ok) projeto.fontesProntas++
            }
        }
    }

    // Arrumar a edição (legenda e animações): ocupa a tela toda no lugar do editor
    val videoRevisar = video
    if (revisar && videoRevisar != null) {
        RevisarEdicao(projeto, videoRevisar) { revisar = false }
        return
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(p.fundo)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Barra de cima
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = aoVoltar) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = tr("Voltar"), tint = p.texto)
            }
            Text(
                if (salvo != null) tr("Reeditar vídeo") else tr("Novo projeto"),
                color = p.texto,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = { exportar = true },
                enabled = video != null && !projeto.reconhecendo,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = p.roxo,
                    contentColor = Color.White,
                    disabledContainerColor = p.borda,
                    disabledContentColor = p.textoSuave,
                ),
                modifier = Modifier.padding(end = 8.dp),
            ) { Text(if (projeto.reconhecendo) tr("Carregando") else tr("Exportar"), fontWeight = FontWeight.SemiBold) }
        }

        // Prévia FIXA em cima: as opções rolam por baixo e o vídeo continua à vista,
        // então dá para trocar fonte, cor, zoom etc. e ver na hora sem subir a tela.
        val alturaTela = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(max = (alturaTela * 0.42f).dp)
                .padding(horizontal = 16.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
                val atualPrevia = video
                // Exportando: a prévia sai da tela e solta o leitor de vídeo do celular para a exportação usar.
                if (!exportar && atualPrevia != null && projeto.videoTranscrito == atualPrevia && projeto.palavras != null) {
                    PreviaAoVivo(projeto, atualPrevia)
                } else {
                    Previa(
                        projeto = projeto,
                        miniatura = miniatura,
                        temVideo = video != null,
                        duracao = duracao,
                        aoEscolher = { abrirGaleria() },
                    )
                }
        }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            if (video != null) {
                Row(
                    Modifier.align(Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = { abrirGaleria() }) {
                        Icon(Icons.Outlined.SwapHoriz, contentDescription = null, tint = p.roxoTexto)
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Trocar vídeo"), color = p.roxoTexto)
                    }
                    if (projeto.palavras != null && projeto.videoTranscrito == video) {
                        TextButton(onClick = { revisar = true }) {
                            Icon(Icons.Outlined.Edit, contentDescription = null, tint = p.roxoTexto)
                            Spacer(Modifier.width(6.dp))
                            Text(tr("Arrumar a legenda"), color = p.roxoTexto, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            video?.let { BotaoPreviaReal(projeto, prefs, it) }

            // Enquanto a fala é reconhecida as opções ficam apagadas: não daria para ver o resultado na prévia.
            Box {
            Column(Modifier.alpha(if (projeto.reconhecendo) 0.35f else 1f)) {
            // Estilos
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ESTILOS.forEach { e ->
                    val ativo = e.id == projeto.estilo
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (ativo) e.cor else p.superficie)
                            .border(1.dp, if (ativo) e.cor else p.borda, RoundedCornerShape(50))
                            .clickable { projeto.aplicarEstilo(e) }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(if (ativo) Color.White else e.cor),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            e.nome,
                            color = if (ativo) Color.White else p.texto,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            // Painel da ferramenta escolhida
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(p.superficie)
                    .border(1.dp, p.borda, RoundedCornerShape(18.dp))
                    .padding(16.dp),
            ) {
                Text(ferramenta.rotulo, color = p.texto, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                PainelFerramenta(ferramenta, projeto)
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
            Spacer(Modifier.height(8.dp))
        }

        // Barra de ferramentas (fixa embaixo)
        Row(
            Modifier
                .fillMaxWidth()
                .background(p.superficie)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 8.dp),
        ) {
            Ferramenta.entries.forEach { f ->
                val ativo = f == ferramenta
                Column(
                    Modifier
                        .width(70.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { ferramenta = f }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (ativo) p.roxo else p.fundo),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            f.icone,
                            contentDescription = null,
                            tint = if (ativo) Color.White else p.texto,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        f.rotulo,
                        color = if (ativo) p.roxoTexto else p.textoSuave,
                        fontSize = 11.sp,
                        fontWeight = if (ativo) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                    )
                }
            }
        }
    }

    val atual = video
    if (exportar && atual != null) {
        DialogoExportar(
            prefs, projeto, atual,
            aoArrumar = {
                exportar = false
                revisar = true
            },
            aoOutro = aoOutro,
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
                    escolhendo = true
                }) { Text(tr("Escolher vídeo"), color = p.roxoTexto, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { semOriginal = false }) { Text(tr("Agora não"), color = p.textoSuave) } },
            containerColor = p.superficie,
            titleContentColor = p.texto,
            textContentColor = p.textoSuave,
        )
    }

    // Escolher o vídeo: galeria (Google Fotos) ou arquivos que estão no celular
    if (escolhendo) {
        AlertDialog(
            onDismissRequest = { escolhendo = false },
            title = { Text(tr("Escolher vídeo")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OpcaoEscolha(Icons.Outlined.VideoLibrary, tr("Galeria"), tr("Seus vídeos e o Google Fotos")) {
                        escolhendo = false
                        escolher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    }
                    OpcaoEscolha(Icons.Outlined.FolderOpen, tr("Arquivos do celular"), tr("Mais rápido: só o que já está no aparelho")) {
                        escolhendo = false
                        escolherArquivo.launch(arrayOf("video/*"))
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

// ------------------------------------------------------------------ prévia

private fun proporcao(formato: String): Float = when (formato) {
    "1:1" -> 1f
    "4:5" -> 4f / 5f
    "16:9" -> 16f / 9f
    else -> 9f / 16f
}

private fun filtroCor(filtro: String, intensidade: Float): ColorFilter? {
    val i = intensidade / 100f
    val m = ColorMatrix()
    when (filtro) {
        "pb" -> m.setToSaturation(1f - i)
        "vibrante" -> m.setToSaturation(1f + 0.6f * i)
        "cinema" -> {
            m.setToSaturation(1f - 0.25f * i)
            m.timesAssign(ColorMatrix(floatArrayOf(
                1f, 0f, 0f, 0f, 6f * i,
                0f, 1f, 0f, 0f, 2f * i,
                0f, 0f, 1f, 0f, 14f * i,
                0f, 0f, 0f, 1f, 0f,
            )))
        }
        "quente" -> m.timesAssign(ColorMatrix(floatArrayOf(
            1f, 0f, 0f, 0f, 22f * i,
            0f, 1f, 0f, 0f, 8f * i,
            0f, 0f, 1f, 0f, -14f * i,
            0f, 0f, 0f, 1f, 0f,
        )))
        "frio" -> m.timesAssign(ColorMatrix(floatArrayOf(
            1f, 0f, 0f, 0f, -12f * i,
            0f, 1f, 0f, 0f, 2f * i,
            0f, 0f, 1f, 0f, 24f * i,
            0f, 0f, 0f, 1f, 0f,
        )))
        else -> return null
    }
    return ColorFilter.colorMatrix(m)
}

@Composable
private fun Previa(
    projeto: Projeto,
    miniatura: Bitmap?,
    temVideo: Boolean,
    duracao: String,
    aoEscolher: () -> Unit,
) {
    val p = LocalPaleta.current
    val prop = proporcao(projeto.formato)
    val largura = if (prop < 1f) Modifier.heightIn(max = 340.dp) else Modifier.fillMaxWidth()
    if (temVideo && projeto.reconhecendo) {
        Box(Modifier.fillMaxWidth().height(320.dp).clip(RoundedCornerShape(18.dp)).background(FundoExemplo)) {
            if (miniatura != null) {
                Image(miniatura.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
            AvisoCarregando(projeto, Modifier.fillMaxSize())
        }
        return
    }

    Box(
        Modifier
            .then(largura)
            .aspectRatio(prop)
            .clip(RoundedCornerShape(18.dp))
            .background(FundoExemplo)
            .clickable(enabled = !temVideo) { aoEscolher() },
    ) {
        if (miniatura != null) {
            Image(
                miniatura.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = filtroCor(projeto.filtro, projeto.intensidadeFiltro),
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (!temVideo) {
            Column(
                Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    Icons.Outlined.AddCircleOutline,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(44.dp),
                )
                Spacer(Modifier.height(8.dp))
                Text(tr("Escolher vídeo"), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text(tr("da galeria"), color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
            }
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

        if (projeto.legendas && temVideo) {
            AmostraLegenda(projeto.estilo, escala = 0.95f, posicao = projeto.posicaoLegenda)
        }

        if (projeto.marca && projeto.textoMarca.isNotBlank()) {
            Text(
                projeto.textoMarca,
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .align(if (projeto.posicaoMarca == "cima") Alignment.TopEnd else Alignment.BottomEnd)
                    .padding(10.dp),
            )
        }

        if (temVideo && duracao.isNotEmpty()) {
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
                color = Color.White,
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

// ----------------------------------------------------------------- painéis

@Composable
private fun PainelFerramenta(f: Ferramenta, pr: Projeto) {
    when (f) {
        Ferramenta.Legendas -> {
            LinhaSwitch(tr("Legendas animadas"), tr("Liga ou desliga as legendas. Elas aparecem junto com a fala, palavra por palavra."), pr.legendas) { pr.legendas = it }
            RotuloPainel(tr("Visual da legenda"))
            Pilulas(
                listOf(
                    "padrao" to tr("Do estilo"),
                    "palavra" to tr("Uma palavra por vez"),
                    "revista" to tr("Revista"),
                    "caixa" to tr("Caixa na palavra"),
                ),
                pr.visualLegenda,
                explicacoes = mapOf(
                    "padrao" to tr("A legenda do estilo que você escolheu: algumas palavras por vez, e a palavra falada muda de cor."),
                    "palavra" to tr("Mostra só UMA palavra por vez, bem grande no meio da tela, entrando com um pulinho. As palavras-chave ficam coloridas. Muito usado em vídeos rápidos."),
                    "revista" to tr("As palavras comuns aparecem pequenas em itálico e a palavra principal da frase aparece enorme e colorida embaixo. Visual elegante, de revista."),
                    "caixa" to tr("A frase aparece inteira e a palavra que está sendo falada ganha uma caixa colorida atrás, como karaokê."),
                ),
            ) { pr.visualLegenda = it }
            RotuloPainel(tr("Fonte"))
            Pilulas(
                FontesLegenda.OPCOES.map { it.id to it.nome },
                pr.fonteLegenda,
                explicacoes = FontesLegenda.OPCOES.associate { it.id to it.explicacao },
            ) { pr.fonteLegenda = it }
            Divisor()
            RotuloPainel(tr("Posição"))
            Pilulas(
                listOf(
                    "cima" to tr("Em cima"), "meio" to tr("Meio"), "esquerda" to tr("Meio-esquerda"),
                    "direita" to tr("Meio-direita"), "meio_baixo" to tr("Meio-baixo"), "baixo" to tr("Embaixo"),
                ),
                pr.posicaoLegenda,
                explicacoes = mapOf(
                    "cima" to tr("Legenda na parte de cima da tela. Boa quando você aparece da cintura pra baixo."),
                    "meio" to tr("Bem no centro da tela, chama mais atenção."),
                    "esquerda" to tr("No meio da altura, encostada do lado esquerdo. Use quando você está do lado direito do vídeo."),
                    "direita" to tr("No meio da altura, encostada do lado direito. Use quando você está do lado esquerdo do vídeo."),
                    "meio_baixo" to tr("Entre o meio e embaixo: não tampa o rosto e fica longe dos botões do Reels e do TikTok."),
                    "baixo" to tr("Na parte de baixo, como legenda de filme."),
                ),
            ) { pr.posicaoLegenda = it }
            LinhaSegmentos(
                tr("Tamanho"), null,
                listOf("pp" to tr("Mínima"), "p" to tr("Pequena"), "m" to tr("Média"), "g" to tr("Grande")),
                pr.tamanhoLegenda,
                explicacoes = mapOf(
                    "pp" to tr("A menor de todas: discreta, quase não tampa o vídeo."),
                    "p" to tr("Pequena, para vídeos com bastante coisa na tela."),
                    "m" to tr("Tamanho padrão, fácil de ler no celular."),
                    "g" to tr("Grande, para chamar bastante atenção."),
                ),
            ) { pr.tamanhoLegenda = it }
            RotuloPainel(tr("Cor do destaque"))
            Pilulas(
                listOf(
                    "padrao" to tr("Do estilo"), "amarelo" to tr("Amarelo"), "laranja" to tr("Laranja"),
                    "verde" to tr("Verde"), "rosa" to tr("Rosa"), "roxo" to tr("Roxo"), "branco" to tr("Branco"),
                ),
                pr.corDestaque,
                explicacoes = mapOf("padrao" to tr("A cor que combina com o estilo escolhido. As outras mudam a cor da palavra falada e das palavras-chave.")),
            ) { pr.corDestaque = it }
            Divisor()
            LinhaSwitch(tr("Letras maiúsculas"), tr("Escreve a legenda toda em LETRAS GRANDES."), pr.caixaAlta) { pr.caixaAlta = it }
            LinhaSwitch(tr("Palavras-chave em destaque"), tr("Números, preços e palavras fortes ganham cor"), pr.palavrasChave) { pr.palavrasChave = it }
            LinhaSwitch(tr("Emojis automáticos"), tr("Coloca um emoji nas frases mais fortes"), pr.emojis) { pr.emojis = it }
        }

        Ferramenta.Cortes -> {
            LinhaSwitch(tr("Cortar pausas"), tr("Tira os silêncios e deixa o ritmo rápido"), pr.cortarPausas) { pr.cortarPausas = it }
            Divisor()
            LinhaSwitch(tr("Tirar \"éé\", \"hum\" e \"tipo\""), tr("Remove as palavras de enrolação"), pr.tirarMuletas) { pr.tirarMuletas = it }
            LinhaSwitch(tr("Tirar repetições"), tr("Remove gaguejadas como \"eu eu\""), pr.tirarRepeticoes) { pr.tirarRepeticoes = it }
            LinhaSegmentos(
                tr("Intensidade dos cortes"), null,
                listOf("leve" to tr("Leve"), "normal" to tr("Normal"), "forte" to tr("Forte")),
                pr.intensidadeCortes,
                explicacoes = mapOf(
                    "leve" to tr("Corta só as pausas longas. O vídeo fica mais natural."),
                    "normal" to tr("Corta as pausas comuns. Ritmo bom para Reels e TikTok."),
                    "forte" to tr("Corta até as pausas curtas. Fica bem rápido, sem respiro."),
                ),
            ) { pr.intensidadeCortes = it }
        }

        Ferramenta.Titulos -> {
            LinhaSwitch(tr("Título no início"), tr("Aparece nos primeiros segundos para prender a atenção"), pr.titulo) { pr.titulo = it }
            if (pr.titulo) {
                CampoTexto(pr.textoTitulo, tr("Deixe vazio para usar o começo da fala")) { pr.textoTitulo = it }
                AjustesTitulo(pr.configTitulo, chamada = false)
            }
            Divisor()
            LinhaSwitch(tr("Chamada no final"), tr("Ex.: \"Siga para mais dicas\""), pr.chamadaFinal) { pr.chamadaFinal = it }
            if (pr.chamadaFinal) {
                CampoTexto(pr.textoChamada, tr("Texto da chamada")) { pr.textoChamada = it }
                AjustesTitulo(pr.configChamada, chamada = true)
            }
        }

        Ferramenta.Efeitos -> {
            LinhaSwitch(tr("Efeitos sonoros"), tr("Sons nas transições e nos momentos fortes"), pr.sfx) { pr.sfx = it }
            if (pr.sfx) {
                LinhaSlider(tr("Volume dos efeitos"), pr.volumeSfx, { pr.volumeSfx = it })
                Divisor()
                LinhaSwitch(tr("Transições (whoosh)"), tr("Um \"vush\" nos cortes e nas trocas de cena."), pr.sfxTransicoes) { pr.sfxTransicoes = it }
                LinhaSwitch(tr("Impacto nos destaques"), tr("Uma batida nos momentos fortes da fala."), pr.sfxImpacto) { pr.sfxImpacto = it }
                LinhaSwitch(tr("Clique nas palavras"), tr("Um clique baixinho quando aparece uma palavra-chave."), pr.sfxCliques) { pr.sfxCliques = it }
            }
        }

        Ferramenta.Musica -> PainelMusica(pr)

        Ferramenta.Audio -> {
            LinhaSwitch(tr("Melhorar voz"), tr("Voz mais clara e presente"), pr.melhorarVoz) { pr.melhorarVoz = it }
            Divisor()
            LinhaSwitch(tr("Reduzir ruído"), tr("Tira chiado, ventilador e barulho de fundo"), pr.reduzirRuido) { pr.reduzirRuido = it }
            LinhaSwitch(tr("Nivelar volume"), tr("Volume igual ao das redes sociais"), pr.nivelarVolume) { pr.nivelarVolume = it }
            LinhaSwitch(tr("Remover eco"), tr("Para gravações em lugar vazio"), pr.removerEco) { pr.removerEco = it }
        }

        Ferramenta.Cor -> {
            LinhaSwitch(tr("Correção automática"), tr("Arruma brilho, contraste e vídeo de iPhone (HDR)"), pr.corAuto) { pr.corAuto = it }
            Divisor()
            RotuloPainel(tr("Filtro"))
            Pilulas(
                listOf(
                    "natural" to tr("Natural"), "vibrante" to tr("Vibrante"), "cinema" to tr("Cinema"),
                    "quente" to tr("Quente"), "frio" to tr("Frio"), "pb" to tr("Preto e branco"),
                ),
                pr.filtro,
                explicacoes = mapOf(
                    "natural" to tr("Sem filtro: as cores do jeito que você gravou."),
                    "vibrante" to tr("Cores mais vivas e fortes. Chama atenção no feed."),
                    "cinema" to tr("Tons de filme: sombras azuladas e pele quente."),
                    "quente" to tr("Puxa para o laranja: clima de fim de tarde."),
                    "frio" to tr("Puxa para o azul: visual limpo e moderno."),
                    "pb" to tr("Preto e branco."),
                ),
            ) { pr.filtro = it }
            if (pr.filtro != "natural") {
                LinhaSlider(tr("Intensidade"), pr.intensidadeFiltro, { pr.intensidadeFiltro = it })
            }
        }

        Ferramenta.Zoom -> {
            LinhaSwitch(tr("Zoom dinâmico"), tr("Troca o enquadramento no ritmo da fala"), pr.zoom) { pr.zoom = it }
            LinhaSwitch(
                tr("Câmera segue o rosto"),
                tr("O rosto fica sempre no centro, a câmera anda junto com você. Dá para ver na prévia lá em cima."),
                pr.seguirRosto,
            ) { pr.seguirRosto = it }
            if (pr.seguirRosto) {
                LinhaSegmentos(
                    tr("Como a câmera segue"), null,
                    listOf("suave" to tr("Suave"), "medio" to tr("Médio"), "forte" to tr("Forte")),
                    pr.nivelRosto,
                    explicacoes = mapOf(
                        "suave" to tr("Aproxima pouco e a câmera anda devagar, com cara de filme. Bom para vídeos calmos."),
                        "medio" to tr("Aproxima mais e acompanha cada movimento sem tranco. O mais usado."),
                        "forte" to tr("Rosto grande e travado no centro, sempre do mesmo tamanho, mesmo se você chegar perto ou se afastar."),
                    ),
                ) { pr.nivelRosto = it }
                if (pr.rostoPronto >= 0 && pr.cacheRosto == null) {
                    Text(tr("Procurando o seu rosto no vídeo… a prévia lá em cima já vai mostrar."), color = LocalPaleta.current.textoSuave, fontSize = 13.sp)
                } else if (pr.rostoPronto >= 0 && pr.cacheRosto?.second == null) {
                    Text(tr("Não achei um rosto nesse vídeo. A câmera fica parada."), color = LocalPaleta.current.textoSuave, fontSize = 13.sp)
                }
            }
            PainelVariasPessoas(pr)
            if (pr.zoom) {
                LinhaSegmentos(
                    tr("Intensidade"), null,
                    listOf("suave" to tr("Suave"), "medio" to tr("Médio"), "forte" to tr("Forte")),
                    pr.intensidadeZoom,
                    explicacoes = mapOf(
                        "suave" to tr("Aproxima pouquinho. Quase não se percebe, mas dá movimento."),
                        "medio" to tr("Aproximação que se nota, sem exagero."),
                        "forte" to tr("Aproxima bastante: efeito forte nos momentos importantes."),
                    ),
                ) { pr.intensidadeZoom = it }
                LinhaSwitch(tr("Tremida nos destaques"), tr("Um leve tremor nos momentos fortes"), pr.tremida) { pr.tremida = it }
            }
        }

        Ferramenta.Velocidade -> {
            RotuloPainel(tr("Velocidade do vídeo"))
            Pilulas(
                listOf("1.0" to "1x", "1.1" to "1,1x", "1.2" to "1,2x", "1.3" to "1,3x", "1.5" to "1,5x"),
                pr.velocidade,
                explicacoes = mapOf(
                    "1.0" to tr("Velocidade normal, do jeito que você gravou."),
                    "1.1" to tr("Um pouquinho mais rápido. Quase ninguém percebe."),
                    "1.2" to tr("Deixa a fala mais dinâmica sem ficar estranha. A mais usada."),
                    "1.3" to tr("Rápido. Bom para quem fala devagar."),
                    "1.5" to tr("Bem rápido. A voz começa a ficar diferente."),
                ),
            ) { pr.velocidade = it }
        }

        Ferramenta.Formato -> {
            RotuloPainel(tr("Formato"))
            Pilulas(
                listOf("9:16" to tr("9:16 Reels/TikTok"), "1:1" to tr("1:1 Feed"), "4:5" to tr("4:5 Retrato"), "16:9" to tr("16:9 YouTube")),
                pr.formato,
                explicacoes = mapOf(
                    "9:16" to tr("Em pé, tela cheia no celular. Para Reels, TikTok e Shorts."),
                    "1:1" to tr("Quadrado, para o feed do Instagram."),
                    "4:5" to tr("Retrato, ocupa mais espaço no feed do Instagram."),
                    "16:9" to tr("Deitado, para YouTube e computador."),
                ),
            ) { pr.formato = it }
            RotuloPainel(tr("Quando o vídeo não for do mesmo formato"))
            Pilulas(
                listOf(
                    "desfocado" to tr("Fundo desfocado"),
                    "preto" to tr("Fundo preto"),
                    "rosto" to tr("Cortar e seguir o rosto"),
                ),
                pr.fundoFormato,
                explicacoes = mapOf(
                    "desfocado" to tr("O vídeo inteiro aparece no meio e as sobras são preenchidas com ele mesmo borrado."),
                    "preto" to tr("O vídeo inteiro aparece no meio, com faixas pretas nas sobras."),
                    "rosto" to tr("Corta as laterais para preencher a tela toda e a imagem acompanha o seu rosto. Ótimo para vídeo deitado virar Reels."),
                ),
            ) { pr.fundoFormato = it }
            if (!pr.seguirRosto) PainelVariasPessoas(pr)
        }

        Ferramenta.Marca -> {
            LinhaSwitch(tr("Marca d'água"), tr("Seu @ no canto do vídeo"), pr.marca) { pr.marca = it }
            if (pr.marca) {
                CampoTexto(pr.textoMarca, tr("@seuperfil")) { pr.textoMarca = it }
                LinhaSegmentos(
                    tr("Posição"), null,
                    listOf("cima" to tr("Em cima"), "baixo" to tr("Embaixo")),
                    pr.posicaoMarca,
                    explicacoes = mapOf(
                        "cima" to tr("Seu @ no canto de cima do vídeo."),
                        "baixo" to tr("Seu @ no canto de baixo do vídeo."),
                    ),
                ) { pr.posicaoMarca = it }
            }
        }
    }
}

@Composable
internal fun RotuloPainel(texto: String) {
    Text(
        texto,
        color = LocalPaleta.current.texto,
        fontSize = 15.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(top = 8.dp),
    )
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

@Composable
private fun PainelVariasPessoas(pr: Projeto) {
    if (!(pr.seguirRosto || pr.fundoFormato == "rosto")) return
    val r = pr.rostoPronto // atualiza quando termina de procurar os rostos
    val varias = r >= 0 && pr.cacheRosto?.second?.variasPessoas == true
    Divisor()
    RotuloPainel(if (varias) tr("Tem mais de uma pessoa no vídeo. Seguir:") else tr("Se tiver mais de uma pessoa, seguir:"))
    Pilulas(Rosto.OPCOES_QUEM, pr.quemSeguir, explicacoes = Rosto.EXPLICA_QUEM) { pr.quemSeguir = it }
}
