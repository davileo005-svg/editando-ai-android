package ai.editando.app.ui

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
import androidx.compose.ui.draw.clip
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Ferramentas do editor (as abas de baixo, estilo CapCut). */
enum class Ferramenta(val rotulo: String, val icone: ImageVector) {
    Legendas("Legendas", Icons.Outlined.ClosedCaption),
    Cortes("Cortes", Icons.Outlined.ContentCut),
    Titulos("Títulos", Icons.Outlined.Title),
    Graficos("Gráficos", Icons.Outlined.AutoGraph),
    Efeitos("Efeitos", Icons.Outlined.GraphicEq),
    Musica("Música", Icons.Outlined.MusicNote),
    Audio("Áudio", Icons.Outlined.Mic),
    Cor("Cor", Icons.Outlined.Palette),
    Zoom("Zoom", Icons.Outlined.ZoomIn),
    Velocidade("Velocidade", Icons.Outlined.Speed),
    Formato("Formato", Icons.Outlined.AspectRatio),
    Marca("Marca", Icons.Outlined.Badge),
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

    // Cortes
    var cortarPausas by mutableStateOf(true)
    var tirarMuletas by mutableStateOf(true)
    var tirarRepeticoes by mutableStateOf(true)
    var intensidadeCortes by mutableStateOf("normal")

    // Títulos
    var titulo by mutableStateOf(false)
    var textoTitulo by mutableStateOf("")
    var chamadaFinal by mutableStateOf(false)
    var textoChamada by mutableStateOf("Siga para mais dicas")

    // Motion graphics a partir da fala
    var motion by mutableStateOf(true)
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
    var seguirRosto by mutableStateOf(true)

    // Velocidade e formato
    var velocidade by mutableStateOf("1.0")
    var formato by mutableStateOf(prefs.texto("formato", "9:16"))
    var fundoFormato by mutableStateOf("desfocado")

    // Marca d'água
    var marca by mutableStateOf(prefs.ligado("marca_ligada", false))
    var textoMarca by mutableStateOf(prefs.texto("marca_texto", ""))
    var posicaoMarca by mutableStateOf("baixo")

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
    aoVoltar: () -> Unit,
) {
    val p = LocalPaleta.current
    val contexto = LocalContext.current
    val projeto = remember { Projeto(prefs, estiloInicial) }

    var video by rememberSaveable { mutableStateOf<String?>(null) }
    var miniatura by remember { mutableStateOf<Bitmap?>(null) }
    var duracao by remember { mutableStateOf("") }
    var ferramenta by remember { mutableStateOf(ferramentaInicial ?: Ferramenta.Legendas) }
    var exportar by remember { mutableStateOf(false) }
    var revisar by remember { mutableStateOf(false) }
    var escolhendo by remember { mutableStateOf(false) }

    BackHandler { aoVoltar() }

    val escolher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) video = uri.toString()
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
            } catch (_: Exception) {
                miniatura = null
                duracao = ""
            } finally {
                r.release()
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
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Voltar", tint = p.texto)
            }
            Text(
                "Novo projeto",
                color = p.texto,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = { exportar = true },
                enabled = video != null,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = p.roxo,
                    contentColor = Color.White,
                    disabledContainerColor = p.borda,
                    disabledContentColor = p.textoSuave,
                ),
                modifier = Modifier.padding(end = 8.dp),
            ) { Text("Exportar", fontWeight = FontWeight.SemiBold) }
        }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            // Prévia
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                val atualPrevia = video
                if (atualPrevia != null && projeto.videoTranscrito == atualPrevia && projeto.palavras != null) {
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

            if (video != null) {
                Row(
                    Modifier.align(Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = { abrirGaleria() }) {
                        Icon(Icons.Outlined.SwapHoriz, contentDescription = null, tint = p.roxoTexto)
                        Spacer(Modifier.width(6.dp))
                        Text("Trocar vídeo", color = p.roxoTexto)
                    }
                    if (projeto.palavras != null && projeto.videoTranscrito == video) {
                        TextButton(onClick = { revisar = true }) {
                            Icon(Icons.Outlined.Edit, contentDescription = null, tint = p.roxoTexto)
                            Spacer(Modifier.width(6.dp))
                            Text("Arrumar a edição", color = p.roxoTexto, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            video?.let { BotaoPreviaReal(projeto, prefs, it) }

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
        ) { exportar = false }
    }

    // Escolher o vídeo: galeria (Google Fotos) ou arquivos que estão no celular
    if (escolhendo) {
        AlertDialog(
            onDismissRequest = { escolhendo = false },
            title = { Text("Escolher vídeo") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OpcaoEscolha(Icons.Outlined.VideoLibrary, "Galeria", "Seus vídeos e o Google Fotos") {
                        escolhendo = false
                        escolher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    }
                    OpcaoEscolha(Icons.Outlined.FolderOpen, "Arquivos do celular", "Mais rápido: só o que já está no aparelho") {
                        escolhendo = false
                        escolherArquivo.launch(arrayOf("video/*"))
                    }
                    Text(
                        "Se a galeria ficar em \"Preparando a mídia\" e der erro, o vídeo está só na nuvem do Google Fotos. " +
                            "Abra ele no Google Fotos, toque em ⋮ e em Baixar. Depois escolha por \"Arquivos do celular\".",
                        color = p.textoSuave,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                    )
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { escolhendo = false }) { Text("Cancelar", color = p.textoSuave) } },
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
                Text("Escolher vídeo", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text("da galeria", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
            }
        }

        if (projeto.estilo == "cinematografico") BarrasCinema(1f)

        if (projeto.titulo) {
            Text(
                projeto.textoTitulo.ifBlank { "Título automático" }.uppercase(),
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
            LinhaSwitch("Legendas animadas", "Palavra por palavra, sincronizadas com a fala", pr.legendas) { pr.legendas = it }
            RotuloPainel("Visual da legenda")
            Pilulas(
                listOf(
                    "padrao" to "Do estilo",
                    "palavra" to "Uma palavra por vez",
                    "revista" to "Revista (itálico + destaque)",
                    "caixa" to "Caixa na palavra",
                ),
                pr.visualLegenda,
            ) { pr.visualLegenda = it }
            Divisor()
            LinhaSegmentos(
                "Posição", null,
                listOf("cima" to "Em cima", "meio" to "Meio", "meio_baixo" to "Meio-baixo", "baixo" to "Embaixo"),
                pr.posicaoLegenda,
            ) { pr.posicaoLegenda = it }
            LinhaSegmentos(
                "Tamanho", null,
                listOf("p" to "Pequena", "m" to "Média", "g" to "Grande"),
                pr.tamanhoLegenda,
            ) { pr.tamanhoLegenda = it }
            RotuloPainel("Cor do destaque")
            Pilulas(
                listOf(
                    "padrao" to "Do estilo", "amarelo" to "Amarelo", "laranja" to "Laranja",
                    "verde" to "Verde", "rosa" to "Rosa", "roxo" to "Roxo", "branco" to "Branco",
                ),
                pr.corDestaque,
            ) { pr.corDestaque = it }
            Divisor()
            LinhaSwitch("Letras maiúsculas", null, pr.caixaAlta) { pr.caixaAlta = it }
            LinhaSwitch("Palavras-chave em destaque", "Números, preços e palavras fortes ganham cor", pr.palavrasChave) { pr.palavrasChave = it }
            LinhaSwitch("Emojis automáticos", "Coloca um emoji nas frases mais fortes", pr.emojis) { pr.emojis = it }
        }

        Ferramenta.Cortes -> {
            LinhaSwitch("Cortar pausas", "Tira os silêncios e deixa o ritmo rápido", pr.cortarPausas) { pr.cortarPausas = it }
            Divisor()
            LinhaSwitch("Tirar \"éé\", \"hum\" e \"tipo\"", "Remove as palavras de enrolação", pr.tirarMuletas) { pr.tirarMuletas = it }
            LinhaSwitch("Tirar repetições", "Remove gaguejadas como \"eu eu\"", pr.tirarRepeticoes) { pr.tirarRepeticoes = it }
            LinhaSegmentos(
                "Intensidade dos cortes", null,
                listOf("leve" to "Leve", "normal" to "Normal", "forte" to "Forte"),
                pr.intensidadeCortes,
            ) { pr.intensidadeCortes = it }
        }

        Ferramenta.Titulos -> {
            LinhaSwitch("Título no início", "Aparece nos primeiros segundos para prender a atenção", pr.titulo) { pr.titulo = it }
            if (pr.titulo) {
                CampoTexto(pr.textoTitulo, "Deixe vazio para usar o começo da fala") { pr.textoTitulo = it }
            }
            Divisor()
            LinhaSwitch("Chamada no final", "Ex.: \"Siga para mais dicas\"", pr.chamadaFinal) { pr.chamadaFinal = it }
            if (pr.chamadaFinal) {
                CampoTexto(pr.textoChamada, "Texto da chamada") { pr.textoChamada = it }
            }
        }

        Ferramenta.Graficos -> {
            LinhaSwitch(
                "Motion da fala",
                "A IA ouve o que você fala e cria animações: números subindo, certo/errado, ícones, dinheiro voando e frases de impacto",
                pr.motion,
            ) { pr.motion = it }
            if (pr.motion) {
                LinhaSegmentos(
                    "Quantidade de animações", null,
                    listOf("pouco" to "Pouco", "medio" to "Médio", "muito" to "Muito"),
                    pr.frequenciaMotion,
                ) { pr.frequenciaMotion = it }
                RotuloPainel("Cor das telas de frase")
                Pilulas(
                    listOf("claro" to "Papel claro", "escuro" to "Escuro"),
                    pr.fundoMotion,
                ) { pr.fundoMotion = it }
            }
            Divisor()
            LinhaSwitch("Gráficos animados", "Elementos que entram no meio do vídeo para prender a atenção", pr.graficos) { pr.graficos = it }
            if (pr.graficos) {
                LinhaSegmentos(
                    "Quantidade", null,
                    listOf("pouco" to "Pouco", "medio" to "Médio", "muito" to "Muito"),
                    pr.frequenciaGraficos,
                ) { pr.frequenciaGraficos = it }
                Divisor()
                LinhaSwitch("Números e listas", "\"3 dicas\", \"R$ 50\", porcentagens", pr.graficoNumeros) { pr.graficoNumeros = it }
                LinhaSwitch("Palavra em destaque", "A palavra principal aparece grande na tela", pr.graficoPalavra) { pr.graficoPalavra = it }
                LinhaSwitch("Seta apontando a legenda", null, pr.graficoSetas) { pr.graficoSetas = it }
                LinhaSwitch("Emojis grandes", null, pr.graficoEmojis) { pr.graficoEmojis = it }
                RotuloPainel("Fundo do gráfico")
                Pilulas(
                    listOf("reto" to "Cartão", "inclinado" to "Cartão inclinado", "vidro" to "Vidro escuro", "contorno" to "Sem fundo", "faixa" to "Sublinhado"),
                    pr.fundoGrafico,
                ) { pr.fundoGrafico = it }
            }
        }

        Ferramenta.Efeitos -> {
            LinhaSwitch("Efeitos sonoros", "Sons nas transições e nos momentos fortes", pr.sfx) { pr.sfx = it }
            if (pr.sfx) {
                LinhaSlider("Volume dos efeitos", pr.volumeSfx, { pr.volumeSfx = it })
                Divisor()
                LinhaSwitch("Transições (whoosh)", null, pr.sfxTransicoes) { pr.sfxTransicoes = it }
                LinhaSwitch("Impacto nos destaques", null, pr.sfxImpacto) { pr.sfxImpacto = it }
                LinhaSwitch("Clique nas palavras", null, pr.sfxCliques) { pr.sfxCliques = it }
            }
        }

        Ferramenta.Musica -> PainelMusica(pr)

        Ferramenta.Audio -> {
            LinhaSwitch("Melhorar voz", "Voz mais clara e presente", pr.melhorarVoz) { pr.melhorarVoz = it }
            Divisor()
            LinhaSwitch("Reduzir ruído", "Tira chiado, ventilador e barulho de fundo", pr.reduzirRuido) { pr.reduzirRuido = it }
            LinhaSwitch("Nivelar volume", "Volume igual ao das redes sociais", pr.nivelarVolume) { pr.nivelarVolume = it }
            LinhaSwitch("Remover eco", "Para gravações em lugar vazio", pr.removerEco) { pr.removerEco = it }
        }

        Ferramenta.Cor -> {
            LinhaSwitch("Correção automática", "Arruma brilho, contraste e vídeo de iPhone (HDR)", pr.corAuto) { pr.corAuto = it }
            Divisor()
            RotuloPainel("Filtro")
            Pilulas(
                listOf(
                    "natural" to "Natural", "vibrante" to "Vibrante", "cinema" to "Cinema",
                    "quente" to "Quente", "frio" to "Frio", "pb" to "Preto e branco",
                ),
                pr.filtro,
            ) { pr.filtro = it }
            if (pr.filtro != "natural") {
                LinhaSlider("Intensidade", pr.intensidadeFiltro, { pr.intensidadeFiltro = it })
            }
        }

        Ferramenta.Zoom -> {
            LinhaSwitch("Zoom dinâmico", "Troca o enquadramento no ritmo da fala", pr.zoom) { pr.zoom = it }
            LinhaSwitch(
                "Câmera segue o rosto",
                "O zoom fecha no seu rosto e acompanha quando você se mexe (vale no vídeo exportado)",
                pr.seguirRosto,
            ) { pr.seguirRosto = it }
            if (pr.zoom) {
                LinhaSegmentos(
                    "Intensidade", null,
                    listOf("suave" to "Suave", "medio" to "Médio", "forte" to "Forte"),
                    pr.intensidadeZoom,
                ) { pr.intensidadeZoom = it }
                LinhaSwitch("Tremida nos destaques", "Um leve tremor nos momentos fortes", pr.tremida) { pr.tremida = it }
            }
        }

        Ferramenta.Velocidade -> {
            RotuloPainel("Velocidade do vídeo")
            Pilulas(
                listOf("1.0" to "1x", "1.1" to "1,1x", "1.2" to "1,2x", "1.3" to "1,3x", "1.5" to "1,5x"),
                pr.velocidade,
            ) { pr.velocidade = it }
            Text(
                "1,2x deixa a fala mais dinâmica sem ficar estranha.",
                color = LocalPaleta.current.textoSuave,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        Ferramenta.Formato -> {
            RotuloPainel("Formato")
            Pilulas(
                listOf("9:16" to "9:16 Reels/TikTok", "1:1" to "1:1 Feed", "4:5" to "4:5 Retrato", "16:9" to "16:9 YouTube"),
                pr.formato,
            ) { pr.formato = it }
            RotuloPainel("Quando o vídeo não for do mesmo formato")
            Pilulas(
                listOf(
                    "desfocado" to "Fundo desfocado",
                    "preto" to "Fundo preto",
                    "rosto" to "Cortar e seguir o rosto",
                ),
                pr.fundoFormato,
            ) { pr.fundoFormato = it }
            if (pr.fundoFormato == "rosto") {
                Text(
                    "Ótimo para vídeo deitado virar Reels: a imagem preenche a tela e acompanha você.",
                    color = LocalPaleta.current.textoSuave,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }

        Ferramenta.Marca -> {
            LinhaSwitch("Marca d'água", "Seu @ no canto do vídeo", pr.marca) { pr.marca = it }
            if (pr.marca) {
                CampoTexto(pr.textoMarca, "@seuperfil") { pr.textoMarca = it }
                LinhaSegmentos(
                    "Posição", null,
                    listOf("cima" to "Em cima", "baixo" to "Embaixo"),
                    pr.posicaoMarca,
                ) { pr.posicaoMarca = it }
            }
        }
    }
}

@Composable
private fun RotuloPainel(texto: String) {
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
