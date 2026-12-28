package ai.editando.app.ui

import ai.editando.app.tr

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.editando.app.kit.ArquivoSalvo
import ai.editando.app.kit.Galeria
import ai.editando.app.kit.InfoMidia
import ai.editando.app.kit.Midia
import ai.editando.app.kit.SaidaAac
import ai.editando.app.kit.SaidaMp3
import ai.editando.app.kit.SaidaWav
import ai.editando.app.kit.Separador
import ai.editando.app.kit.TipoArquivo
import ai.editando.app.kit.tempoTexto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun TelaSeparador(aoVoltar: () -> Unit) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    val tarefa = remember { Tarefa() }
    val separador = remember { Separador(ctx.applicationContext) }
    var uri by remember { mutableStateOf<Uri?>(null) }
    var info by remember { mutableStateOf<InfoMidia?>(null) }
    var miniatura by remember { mutableStateOf<Bitmap?>(null) }
    var erroArquivo by remember { mutableStateOf("") }
    // instrumental, voz, video, ambos
    var modo by remember { mutableStateOf("instrumental") }
    var formato by remember { mutableStateOf("mp3") }
    val prontos = remember { mutableStateListOf<Pair<String, ArquivoSalvo>>() }
    var modeloPronto by remember { mutableStateOf(separador.modeloPronto()) }

    DisposableEffect(Unit) {
        onDispose {
            tarefa.resetar()
            File(ctx.cacheDir, "kit/separador").deleteRecursively()
        }
    }

    LaunchedEffect(uri) {
        val u = uri ?: return@LaunchedEffect
        info = null; miniatura = null; erroArquivo = ""; prontos.clear()
        val i = withContext(Dispatchers.IO) { try { Midia.info(ctx, u) } catch (_: Exception) { null } }
        if (i == null || !i.temAudio) {
            erroArquivo = if (i != null) tr("Esse arquivo não tem som para separar.") else tr("Não consegui abrir esse arquivo. Tente outro.")
            uri = null
            return@LaunchedEffect
        }
        if (i.duracaoS > Separador.MAX_MINUTOS * 60) {
            erroArquivo = tr("Esse arquivo tem {0}. O separador aceita até {1} minutos: corte um trecho menor.", tempoTexto(i.duracaoS), Separador.MAX_MINUTOS)
            uri = null
            return@LaunchedEffect
        }
        info = i
        modo = if (i.temVideo) "video" else "instrumental"
        if (i.temVideo) miniatura = withContext(Dispatchers.IO) { miniaturaDoVideo(ctx, u, 160) }
    }

    fun separar() {
        val i = info ?: return
        val u = uri ?: return
        val pasta = Galeria.temporaria(ctx, "separador")
        val base = i.nome.substringBeforeLast('.').take(40).ifBlank { "Editando.ai" }
        val m = modo
        val f = formato
        prontos.clear()
        tarefa.rodar({
            if (!separador.modeloPronto()) {
                tarefa.etapa(tr("Baixando o separador (só na primeira vez)"))
                separador.baixarModelo({ tarefa.progresso(it) }, { tarefa.cancelado })
                modeloPronto = true
            }
            val res = separador.separar(
                u, pasta,
                aoEtapa = { tarefa.etapa(it) },
                aoProgresso = { tarefa.progresso(it) },
                aoEstimativa = { s -> tarefa.detalhe(if (s < 60) tr("falta menos de 1 min") else tr("faltam uns {0} min", (s + 30) / 60)) },
                cancelado = { tarefa.cancelado },
            )
            val resultados = ArrayList<Pair<String, ArquivoSalvo>>()
            fun exportarAudio(qual: File, titulo: String, sufixo: String) {
                tarefa.etapa(tr("Salvando: ") + titulo.lowercase())
                val arq = File(pasta, sufixo + "." + f)
                val saida = if (f == "wav") SaidaWav(arq, Separador.TAXA) else SaidaMp3(arq, Separador.TAXA, 320)
                try {
                    res.exportar(qual, saida, cancelado = { tarefa.cancelado }, aoProgresso = { tarefa.progresso(it) })
                    saida.fechar()
                } catch (e: Exception) { saida.descartar(); throw e }
                resultados += titulo to Galeria.salvar(ctx, arq, "$base ($sufixo).$f", TipoArquivo.Audio, if (f == "wav") "audio/wav" else "audio/mpeg")
            }
            when (m) {
                "instrumental" -> exportarAudio(res.instrumental, tr("Instrumental (sem voz)"), "instrumental")
                "voz" -> exportarAudio(res.voz, tr("Só a voz"), "voz")
                "ambos" -> {
                    exportarAudio(res.voz, tr("Só a voz"), "voz")
                    exportarAudio(res.instrumental, tr("Instrumental (sem voz)"), "instrumental")
                }
                else -> {
                    tarefa.etapa(tr("Montando o vídeo só com a voz"))
                    val m4a = File(pasta, "voz.m4a")
                    val aac = SaidaAac(m4a, Separador.TAXA, 192)
                    try {
                        res.exportar(res.voz, aac, cancelado = { tarefa.cancelado }, aoProgresso = { tarefa.progresso(it * 0.8f) })
                        aac.fechar()
                    } catch (e: Exception) { aac.descartar(); throw e }
                    val mp4 = File(pasta, "video.mp4")
                    Midia.trocarAudioDoVideo(ctx, u, m4a, mp4) { tarefa.cancelado }
                    tarefa.progresso(1f)
                    resultados += tr("Vídeo sem a música de fundo") to Galeria.salvar(ctx, mp4, "$base (so voz).mp4", TipoArquivo.Video, "video/mp4")
                }
            }
            res.instrumental.delete(); res.voz.delete()
            File(pasta, "mix.f32").delete()
            android.os.Handler(android.os.Looper.getMainLooper()).post { prontos.clear(); prontos.addAll(resultados) }
        })
    }

    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u -> u?.let { uri = it } }
    val arquivos = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> u?.let { uri = it } }
    ConteudoSeparador(
        tarefa = tarefa,
        info = if (uri == null) null else info,
        miniatura = miniatura,
        erroArquivo = erroArquivo,
        modo = modo,
        formato = formato,
        modeloPronto = modeloPronto,
        prontos = prontos,
        aoModo = { modo = it },
        aoFormato = { formato = it },
        aoVideo = { galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
        aoArquivo = { arquivos.launch(arrayOf("audio/*", "video/*")) },
        aoTrocar = { uri = null; info = null; prontos.clear(); tarefa.estado = "ocioso" },
        aoSeparar = { separar() },
        aoVoltar = { if (tarefa.trabalhando) tarefa.cancelar(); aoVoltar() },
    )
}

/** O separador desenhado. [info] nulo = ainda falta escolher o arquivo. */
@Composable
fun ConteudoSeparador(
    tarefa: Tarefa,
    info: InfoMidia?,
    miniatura: Bitmap?,
    erroArquivo: String,
    modo: String,
    formato: String,
    modeloPronto: Boolean,
    prontos: List<Pair<String, ArquivoSalvo>>,
    aoModo: (String) -> Unit,
    aoFormato: (String) -> Unit,
    aoVideo: () -> Unit,
    aoArquivo: () -> Unit,
    aoTrocar: () -> Unit,
    aoSeparar: () -> Unit,
    aoVoltar: () -> Unit,
) {
    val p = LocalPaleta.current
    val titulo = tr("Separar voz e música")
    if (info == null) {
        MoldeFerramenta(
            aoVoltar, titulo = titulo,
            rodape = {
                BotaoAcao(tr("Escolher vídeo da galeria"), aoClicar = aoVideo)
                BotaoSegundo(tr("Escolher arquivo de áudio ou vídeo"), Modifier.padding(top = 10.dp), aoClicar = aoArquivo)
            },
        ) {
            Text(
                tr("Deixe só a voz, ou tire a voz de uma música. A inteligência artificial roda no seu celular."),
                color = p.texto, fontSize = 17.sp, lineHeight = 23.sp, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp),
            )
            if (erroArquivo.isNotEmpty()) Column(Modifier.padding(horizontal = 20.dp)) { Aviso(erroArquivo) }
            EsquemaDasTrilhas(if (modo == "instrumental") "instrumental" else "voz", Modifier.padding(top = 16.dp))
            if (!modeloPronto) Nota(tr("Na primeira vez, o app baixa o separador de voz (67 MB). Use o Wi‑Fi. Depois disso funciona sem internet."), Modifier.padding(top = 12.dp))
            Spacer(Modifier.height(20.dp))
        }
        return
    }

    val terminou = tarefa.estado == "pronto" && prontos.isNotEmpty()
    val trabalhando = tarefa.trabalhando
    val rolagem = rememberScrollState()
    // o progresso aparece no lugar das opções: volta para o começo para ele ficar à vista
    LaunchedEffect(trabalhando, terminou) { rolagem.scrollTo(0) }
    // em tela baixa, com arquivo: sem miniatura, aviso curto e ondas baixas, para as opções aparecerem
    val baixa = LocalConfiguration.current.screenHeightDp < 700
    MoldeFerramenta(
        aoVoltar, titulo = if (terminou) tr("Pronto!") else titulo,
        rolagem = rolagem,
        tituloUmaLinha = baixa,
        avisoRolagem = baixa,
        rodape = if (trabalhando) null else ({
            when {
                terminou -> BotaoSegundo(tr("Separar outro arquivo"), aoClicar = aoTrocar)
                tarefa.estado == "erro" -> Column(Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState())) {
                    CartaoErro(tarefa.erro) { tarefa.estado = "ocioso" }
                }
                else -> BotaoAcao(tr("Separar"), aoClicar = aoSeparar)
            }
        }),
    ) {
        if (terminou) {
            // só o primeiro arquivo tem o "Enviar" cheio
            prontos.forEachIndexed { i, (nome, a) -> CartaoPronto(nome, a, principal = i == 0) }
            Spacer(Modifier.height(20.dp))
            return@MoldeFerramenta
        }
        LinhaArquivo(info.nome, tempoTexto(info.duracaoS), if (baixa) null else miniatura, if (trabalhando) null else aoTrocar, baixa)
        if (!modeloPronto && !trabalhando) Nota(
            if (baixa) tr("Na primeira vez, baixa 67 MB. Use o Wi‑Fi.") else tr("Na primeira vez, o app baixa o separador de voz (67 MB). Use o Wi‑Fi. Depois disso funciona sem internet."),
            Modifier.padding(bottom = if (baixa) 6.dp else 12.dp),
        )
        EsquemaDasTrilhas(modo, baixa = baixa)
        if (trabalhando) {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 20.dp)) { CartaoProgresso(tarefa) }
            return@MoldeFerramenta
        }
        Column(Modifier.padding(top = 8.dp)) {
            if (info.temVideo) EscolhaRadio(tr("Tirar a música de fundo do vídeo"), tr("O vídeo continua igual, só com a sua voz."), modo == "video", !trabalhando) { aoModo("video") }
            EscolhaRadio(tr("Tirar a voz (instrumental)"), tr("Só a música, para karaokê ou fundo."), modo == "instrumental", !trabalhando) { aoModo("instrumental") }
            EscolhaRadio(tr("Deixar só a voz"), tr("A voz sozinha, sem a música."), modo == "voz", !trabalhando) { aoModo("voz") }
            EscolhaRadio(tr("Os dois separados"), tr("Um arquivo de cada."), modo == "ambos", !trabalhando) { aoModo("ambos") }
        }
        if (modo != "video") Column(Modifier.padding(horizontal = 20.dp)) {
            LinhaSegmentos(
                tr("Salvar como"), if (formato == "mp3") tr("MP3 320 kbps: toca em qualquer lugar.") else tr("WAV: sem compressão, arquivo grande."),
                listOf("mp3" to "MP3", "wav" to "WAV"), formato,
            ) { if (!trabalhando) aoFormato(it) }
        }
        Nota(tr("Leva mais ou menos 1 minuto para cada minuto de áudio (depende do celular). Esse tem {0}.", tempoTexto(info.duracaoS)), Modifier.padding(top = 8.dp, bottom = 24.dp))
    }
}

/** Um desenho (não é o som do arquivo) do que fica e do que sai em cada escolha. */
@Composable
private fun EsquemaDasTrilhas(modo: String, modifier: Modifier = Modifier, baixa: Boolean = false) {
    val voz by animateFloatAsState(if (modo == "instrumental") 0.28f else 1f, label = "voz")
    val musica by animateFloatAsState(if (modo == "video" || modo == "voz") 0.28f else 1f, label = "musica")
    Column(modifier.fillMaxWidth().background(LilasMarca).padding(horizontal = 20.dp, vertical = if (baixa) 6.dp else 10.dp)) {
        val onda = if (baixa) 18.dp else 26.dp
        Trilha(tr("Voz"), modo != "instrumental", voz, fala = true, onda)
        Spacer(Modifier.height(if (baixa) 2.dp else 6.dp))
        Trilha(tr("Música"), modo != "video" && modo != "voz", musica, fala = false, onda)
    }
}

@Composable
private fun Trilha(nome: String, fica: Boolean, forca: Float, fala: Boolean, onda: Dp) = Row(verticalAlignment = Alignment.CenterVertically) {
    // o nome fica ao lado das ondas, para a faixa ser baixa; a coluna acompanha o tamanho da letra
    val largura = with(LocalDensity.current) { 120.sp.toDp() }
    Text(nome + " · " + if (fica) tr("fica") else tr("sai"), color = TintaNoLilas, fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(largura))
    Canvas(Modifier.weight(1f).height(onda)) {
        val n = 40
        val passo = size.width / n
        for (i in 0 until n) {
            // a fala tem pausas; a música é cheia
            val altura = if (fala) abs(sin(i * 0.55f)) * (0.55f + 0.45f * abs(sin(i * 1.9f))) else 0.55f + 0.45f * abs(sin(i * 1.3f) * cos(i * 0.4f))
            val h = (size.height * altura).coerceAtLeast(3.dp.toPx())
            drawRect(TintaNoLilas.copy(alpha = forca), Offset(i * passo, (size.height - h) / 2), Size(passo * 0.6f, h))
        }
    }
}
