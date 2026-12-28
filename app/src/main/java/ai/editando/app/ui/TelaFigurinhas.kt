package ai.editando.app.ui

import ai.editando.app.tr
import ai.editando.app.R

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import android.util.Log
import android.widget.ImageView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import ai.editando.app.kit.AjusteFigurinha
import ai.editando.app.kit.ArquivoSalvo
import ai.editando.app.kit.FigurinhaSom
import ai.editando.app.kit.Galeria
import ai.editando.app.kit.TipoArquivo
import ai.editando.app.kit.FigurinhasProvider
import ai.editando.app.kit.Figurinhas
import ai.editando.app.kit.Midia
import ai.editando.app.kit.Pacotes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

/** Abre a foto do jeito certo (já virada) e não muito grande. */
private fun abrirImagem(ctx: Context, uri: Uri): Bitmap? = try {
    if (Build.VERSION.SDK_INT >= 28) {
        val fonte = android.graphics.ImageDecoder.createSource(ctx.contentResolver, uri)
        android.graphics.ImageDecoder.decodeBitmap(fonte) { dec, info, _ ->
            dec.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
            val lado = maxOf(info.size.width, info.size.height)
            if (lado > 1400) {
                val f = 1400f / lado
                dec.setTargetSize((info.size.width * f).toInt().coerceAtLeast(1), (info.size.height * f).toInt().coerceAtLeast(1))
            }
        }
    } else {
        val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, limites) }
        var amostra = 1
        while (maxOf(limites.outWidth, limites.outHeight) / amostra > 1400) amostra *= 2
        val b = ctx.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = amostra })
        }
        val giro = ctx.contentResolver.openInputStream(uri)?.use {
            when (android.media.ExifInterface(it).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1)) {
                android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f
        if (b != null && giro != 0f) {
            Bitmap.createBitmap(b, 0, 0, b.width, b.height, android.graphics.Matrix().apply { postRotate(giro) }, true)
        } else b
    }
} catch (_: Exception) {
    null
}

private fun pacoteWhatsApp(ctx: Context): String? {
    for (p in listOf("com.whatsapp", "com.whatsapp.w4b")) {
        try {
            ctx.packageManager.getPackageInfo(p, 0)
            return p
        } catch (_: Exception) {
        }
    }
    return null
}

/** O que a pessoa está montando na tela das figurinhas. */
class EstadoFigurinha {
    var modo by mutableStateOf("") // "imagem" ou "video"
    var uri by mutableStateOf<Uri?>(null)
    var fonte by mutableStateOf<Bitmap?>(null)
    var duracao by mutableDoubleStateOf(0.0)
    var inicio by mutableDoubleStateOf(0.0)
    var fim by mutableDoubleStateOf(3.0)
    var ajuste by mutableStateOf(AjusteFigurinha())
    var pacotes by mutableStateOf<List<Pacotes.Pacote>>(emptyList())
    var avisoWhats by mutableStateOf<String?>(null)
    var versaoLista by mutableIntStateOf(0)
    // figurinha com som
    var comSom by mutableStateOf(false)
    var fundoSom by mutableStateOf("branco")
    var audio by mutableStateOf<Uri?>(null)
    var nomeAudio by mutableStateOf("")
    var duracaoAudioTotal by mutableDoubleStateOf(0.0)
    var inicioAudio by mutableDoubleStateOf(0.0)
    var duracaoSom by mutableDoubleStateOf(3.0)
    var prontoSom by mutableStateOf<ArquivoSalvo?>(null)

    fun escolhido(tipo: String, u: Uri) {
        modo = tipo; uri = u; fonte = null; ajuste = ajuste.copy(zoom = 1f, dx = 0f, dy = 0f)
    }
}

/** Kit: figurinhas de WhatsApp a partir de uma foto ou de um vídeo. */
@Composable
fun TelaFigurinhas(aoVoltar: () -> Unit) {
    val ctx = LocalContext.current
    val tarefa = remember { Tarefa() }
    val e = remember { EstadoFigurinha().also { it.pacotes = Pacotes.listar(ctx) } }
    val escolherAudio = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        if (u != null) { e.audio = u; e.inicioAudio = 0.0 }
    }
    LaunchedEffect(e.audio) {
        val a = e.audio ?: return@LaunchedEffect
        val info = withContext(Dispatchers.IO) { try { Midia.info(ctx, a) } catch (ex: Exception) { Log.w("Figurinhas", "não li o áudio", ex); null } }
        e.duracaoAudioTotal = info?.duracaoS ?: 0.0
        e.nomeAudio = info?.nome ?: tr("Áudio")
        e.duracaoSom = minOf(3.0, e.duracaoAudioTotal).coerceAtLeast(0.5)
    }
    DisposableEffect(Unit) { onDispose { tarefa.resetar() } }

    val foto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u ->
        if (u != null) e.escolhido("imagem", u)
    }
    val video = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u ->
        if (u != null) e.escolhido("video", u)
    }
    val arquivoVideo = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        if (u != null) e.escolhido("video", u)
    }
    val whatsapp = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        e.avisoWhats = if (r.resultCode == Activity.RESULT_OK) {
            tr("Pronto! O pacote está no seu WhatsApp. Abra uma conversa e toque no ícone de figurinhas.")
        } else {
            r.data?.getStringExtra("validation_error")?.let { tr("O WhatsApp não aceitou o pacote: {0}", it) }
        }
    }

    // abre a foto, ou o vídeo (duração + imagem do começo do trecho)
    LaunchedEffect(e.uri) {
        val u = e.uri ?: return@LaunchedEffect
        if (e.modo == "imagem") {
            e.fonte = withContext(Dispatchers.IO) { abrirImagem(ctx, u) }
        } else {
            val info = withContext(Dispatchers.IO) { try { Midia.info(ctx, u) } catch (ex: Exception) { Log.w("Figurinhas", "não li o vídeo", ex); null } }
            e.duracao = info?.duracaoS ?: 0.0
            e.inicio = 0.0
            e.fim = minOf(e.duracao, 3.0)
        }
    }
    LaunchedEffect(e.uri, e.inicio) {
        val u = e.uri ?: return@LaunchedEffect
        if (e.modo != "video") return@LaunchedEffect
        delay(150)
        val b = withContext(Dispatchers.IO) { Figurinhas.imagemDoVideo(ctx, u, e.inicio + 0.05) }
        if (b != null) e.fonte = b
    }

    fun criarComSom() {
        val f = e.fonte ?: return
        val aj = e.ajuste
        val vid = e.modo == "video"
        val origem = e.uri ?: return
        val fundo = e.fundoSom
        val som = e.audio
        val iniA = e.inicioAudio
        val durA = minOf(e.duracaoSom, FigurinhaSom.MAX_SEGUNDOS, (e.duracaoAudioTotal - e.inicioAudio).coerceAtLeast(0.5))
        val ini = e.inicio
        val fi = e.fim
        e.prontoSom = null
        tarefa.rodar({
            tarefa.etapa(tr("Fazendo a figurinha com som"))
            val pasta = Galeria.temporaria(ctx, "figurinhas")
            val arq = File(pasta, "figurinha.mp4")
            val imagem = if (vid) null else Figurinhas.quadro(f, aj)
            FigurinhaSom.gerar(
                ctx, arq, aj, fundo,
                if (vid) origem else null, f.width.toFloat(), f.height.toFloat(), ini, fi,
                imagem, som, iniA, durA,
                { tarefa.progresso(it) }, { tarefa.cancelado },
            )
            imagem?.recycle()
            val salvo = Galeria.salvar(ctx, arq, Galeria.nomeBase(tr("Figurinha com som")) + ".mp4", TipoArquivo.Video, "video/mp4")
            android.os.Handler(android.os.Looper.getMainLooper()).post { e.prontoSom = salvo }
        })
    }

    fun criar() {
        val f = e.fonte ?: return
        val aj = e.ajuste
        val vid = e.modo == "video"
        val origem = e.uri ?: return
        val ini = e.inicio
        val fi = e.fim
        tarefa.rodar({
            tarefa.etapa(if (vid) tr("Fazendo a figurinha animada") else tr("Fazendo a figurinha"))
            val icone = Figurinhas.quadro(f, aj)
            val dados = if (vid) {
                Figurinhas.animada(ctx, origem, ini, fi, aj, { tarefa.progresso(it) }, { tarefa.cancelado })
            } else {
                Figurinhas.estatica(icone)
            }
            Pacotes.adicionar(ctx, dados, vid, icone)
            icone.recycle()
        }) {
            e.pacotes = Pacotes.listar(ctx)
            e.versaoLista++
            e.avisoWhats = null
        }
    }

    ConteudoFigurinhas(
        tarefa = tarefa,
        e = e,
        aoFoto = { foto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
        aoVideo = { video.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
        aoArquivoVideo = { arquivoVideo.launch(arrayOf("video/*")) },
        aoAudio = { escolherAudio.launch(arrayOf("audio/*", "video/*")) },
        aoCriar = { criar() },
        aoCriarComSom = { criarComSom() },
        aoApagar = { pac, arq ->
            Pacotes.apagar(ctx, pac.id, arq)
            e.pacotes = Pacotes.listar(ctx)
            e.versaoLista++
        },
        aoAdicionar = { pac ->
            val app = pacoteWhatsApp(ctx)
            if (app == null) {
                e.avisoWhats = tr("Não achei o WhatsApp neste celular.")
            } else {
                val i = Intent("com.whatsapp.intent.action.ENABLE_STICKER_PACK").apply {
                    putExtra("sticker_pack_id", pac.id)
                    putExtra("sticker_pack_authority", FigurinhasProvider.autoridadeDe(ctx.packageName))
                    putExtra("sticker_pack_name", pac.nome)
                    setPackage(app)
                }
                try {
                    whatsapp.launch(i)
                } catch (ex: Exception) {
                    Log.w("Figurinhas", "o WhatsApp não abriu", ex)
                    e.avisoWhats = tr("Seu WhatsApp não abriu a tela de figurinhas. Atualize o WhatsApp e tente de novo.")
                }
            }
        },
        aoVoltar = aoVoltar,
    )
}

/** As figurinhas desenhadas. [miniatura] desenha uma figurinha já guardada num pacote. */
@Composable
fun ConteudoFigurinhas(
    tarefa: Tarefa,
    e: EstadoFigurinha,
    aoFoto: () -> Unit,
    aoVideo: () -> Unit,
    aoArquivoVideo: () -> Unit,
    aoAudio: () -> Unit,
    aoCriar: () -> Unit,
    aoCriarComSom: () -> Unit,
    aoApagar: (Pacotes.Pacote, String) -> Unit,
    aoAdicionar: (Pacotes.Pacote) -> Unit,
    aoVoltar: () -> Unit,
    miniatura: @Composable (Pacotes.Pacote, String, Modifier) -> Unit = { pac, arq, m -> MiniFigurinha(File(pac.pasta, arq), pac.animado, m) },
) {
    val p = LocalPaleta.current
    val trabalhando = tarefa.trabalhando
    val f = e.fonte
    val escolhido = e.uri != null
    val rolagem = rememberScrollState()
    // figurinha nova: desce até o pacote (ou até os passos da figurinha com som), que é o próximo passo
    val versaoInicial = remember { e.versaoLista }
    LaunchedEffect(e.versaoLista, e.prontoSom) {
        if (e.versaoLista != versaoInicial || e.prontoSom != null) {
            delay(150)
            rolagem.animateScrollTo(rolagem.maxValue)
        }
    }

    // a figurinha recém-criada continua "criada" enquanto a pessoa não mexe nela
    val comoEsta = listOf(e.ajuste, e.inicio, e.fim, e.comSom)
    val comoFoiCriada = remember(tarefa.estado, e.uri) { comoEsta }
    val criada = tarefa.estado == "pronto" && comoFoiCriada == comoEsta
    // o pacote que recebeu a figurinha (o último do mesmo tipo, como em Pacotes.adicionar)
    val pacoteDela = e.pacotes.lastOrNull { it.animado == (e.modo == "video") }
    val recomecar = { e.uri = null; e.fonte = null; e.prontoSom = null; e.modo = ""; e.avisoWhats = null; tarefa.estado = "ocioso" }
    LaunchedEffect(e.avisoWhats) {
        if (e.avisoWhats != null) {
            delay(150)
            rolagem.animateScrollTo(rolagem.maxValue)
        }
    }

    val rodape: (@Composable ColumnScope.() -> Unit)? = when {
        !escolhido -> ({
            BotaoAcao(tr("Escolher foto"), aoClicar = aoFoto)
            BotaoSegundo(tr("Escolher vídeo"), Modifier.padding(top = 10.dp), aoClicar = aoVideo)
            val nuvem = tr("O vídeo está na nuvem? Escolha pelos arquivos do celular")
            Box(
                Modifier.fillMaxWidth().padding(top = 4.dp).heightIn(min = 48.dp).clickable(role = Role.Button, onClick = aoArquivoVideo),
                contentAlignment = Alignment.Center,
            ) {
                Text(nuvem, color = p.textoSuave, fontSize = 13.sp, lineHeight = 17.sp, textAlign = TextAlign.Center, textDecoration = TextDecoration.Underline)
            }
        })
        f == null -> null
        else -> ({
            when (tarefa.estado) {
                "trabalhando" -> CartaoProgresso(tarefa)
                "erro" -> Column(Modifier.heightIn(max = 240.dp).verticalScroll(rememberScrollState())) {
                    CartaoErro(tarefa.erro) { tarefa.estado = "ocioso" }
                }
                else -> if (e.comSom) {
                    val pode = e.modo == "video" || e.audio != null
                    if (e.prontoSom != null) BotaoSegundo(tr("Criar figurinha com som"), aoClicar = aoCriarComSom)
                    else BotaoAcao(tr("Criar figurinha com som"), habilitado = pode, aoClicar = aoCriarComSom)
                } else if (criada && pacoteDela != null) {
                    val falta = Pacotes.MINIMO - pacoteDela.arquivos.size
                    Text(
                        when {
                            falta <= 0 -> tr("Guardada no seu pacote, logo abaixo.")
                            falta == 1 -> tr("Guardada. Falta 1 figurinha para colocar no WhatsApp.")
                            else -> tr("Guardada. Faltam {0} figurinhas para colocar no WhatsApp.", falta)
                        },
                        color = p.texto, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    )
                    if (falta <= 0) {
                        BotaoAcao(tr("Adicionar ao WhatsApp")) { aoAdicionar(pacoteDela) }
                        LinkSublinhado(tr("Criar outra"), Modifier.align(Alignment.CenterHorizontally), aoClicar = recomecar)
                    } else BotaoAcao(tr("Criar outra"), aoClicar = recomecar)
                } else BotaoAcao(tr("Criar figurinha"), aoClicar = aoCriar)
            }
        })
    }

    MoldeFerramenta(aoVoltar, tituloBarra = tr("Figurinhas"), topoLilas = true, rolagem = rolagem, rodape = rodape) {
        // a figurinha em cima do lilás
        // em tela baixa a faixa encolhe para as duas fileiras de formas caberem acima do botão
        val baixa = LocalConfiguration.current.screenHeightDp < 700
        Column(Modifier.fillMaxWidth().background(LilasMarca).padding(start = 20.dp, end = 20.dp, bottom = if (baixa) 4.dp else 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            when {
                !escolhido -> {
                    FigurinhaDeExemplo(Modifier.padding(top = 12.dp, bottom = 14.dp).size(168.dp))
                    Text(
                        tr("Sua foto ou vídeo vira figurinha do WhatsApp. Vídeo vira figurinha animada."),
                        color = TintaNoLilas, fontSize = 17.sp, lineHeight = 23.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                    )
                }
                f == null -> {
                    Text(tr("Abrindo…"), color = TintaNoLilas, fontSize = 16.sp, modifier = Modifier.padding(vertical = 60.dp))
                    LinkSublinhado(tr("Trocar"), cor = TintaNoLilas) { e.uri = null }
                }
                else -> {
                    // com a letra grande os textos crescem: a figura cede um pouco mais
                    val lado = if (baixa) (if (LocalDensity.current.fontScale > 1.15f) 132.dp else 146.dp) else (LocalConfiguration.current.screenHeightDp * 0.33f).coerceIn(150f, 280f).dp
                    PreviaFigurinha(f, e.ajuste, lado, habilitado = !trabalhando) { e.ajuste = it }
                    Text(
                        tr("Arraste para mudar o lugar e use dois dedos para aproximar ou afastar."),
                        color = TintaNoLilas, fontSize = 14.sp, lineHeight = 19.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        val aj = e.ajuste
                        if (aj.zoom != 1f || aj.dx != 0f || aj.dy != 0f) {
                            LinkSublinhado(tr("Centralizar de novo"), cor = TintaNoLilas) { e.ajuste = e.ajuste.copy(zoom = 1f, dx = 0f, dy = 0f) }
                        }
                        if (!trabalhando) LinkSublinhado(tr("Trocar"), cor = TintaNoLilas) { recomecar() }
                    }
                }
            }
        }

        if (escolhido && f != null) {
            Formas(e)
            Column(Modifier.padding(horizontal = 20.dp)) {
                LinhaSwitch(tr("Contorno branco"), tr("A borda branca de figurinha de verdade"), e.ajuste.borda) { e.ajuste = e.ajuste.copy(borda = it) }
                Linha()
            }
            Som(e, trabalhando, aoAudio)
            val u = e.uri
            if (e.modo == "video" && u != null && e.duracao >= 0.4) {
                val maximo = if (e.comSom) FigurinhaSom.MAX_SEGUNDOS else Figurinhas.MAX_SEGUNDOS
                TituloParte(tr("Trecho do vídeo (até {0} s)", maximo.toInt()))
                Column(Modifier.padding(horizontal = 20.dp)) {
                    EscolherTrecho(
                        uri = u, duracaoS = e.duracao, inicio = e.inicio, fim = e.fim,
                        maximoS = maximo, habilitado = !trabalhando,
                    ) { a, b -> e.inicio = a; e.fim = b }
                    if (!e.comSom) Aviso(tr("Trechos curtos (2 a 3 s) ficam mais lisos e bonitos."))
                }
            }
        }

        e.prontoSom?.let { CartaoFigurinhaSom(it) }

        // ------------------------------------------------ pacotes
        if (e.pacotes.isNotEmpty()) {
            TituloParte(tr("Seus pacotes"))
            for (pac in e.pacotes) {
                CartaoPacote(pac, e.versaoLista, miniatura, aoApagar = { aoApagar(pac, it) }, aoAdicionar = { aoAdicionar(pac) })
            }
        }
        e.avisoWhats?.let { Column(Modifier.padding(horizontal = 20.dp)) { Aviso(it) } }
        Spacer(Modifier.height(12.dp))
    }
}

/** O desenho de um formato de figurinha, o mesmo que o app usa para recortar. */
@Composable
private fun DesenhoForma(forma: String, cor: Color, modifier: Modifier) {
    Canvas(modifier) {
        val caixa = if (forma == "livre") RectF(0f, size.height * 0.18f, size.width, size.height * 0.82f) else RectF(0f, 0f, size.width, size.height)
        val caminho = if (forma == "livre") android.graphics.Path().apply { addRoundRect(caixa, size.width * 0.06f, size.width * 0.06f, android.graphics.Path.Direction.CW) }
        else Figurinhas.caminho(forma, caixa)
        drawPath(caminho.asComposePath(), cor)
    }
}

/** Uma foto de verdade recortada como o app recorta: é assim que a figurinha fica. */
@Composable
private fun FigurinhaDeExemplo(modifier: Modifier) {
    val ctx = LocalContext.current.applicationContext
    val figurinha by produceState<Bitmap?>(null) {
        value = withContext(Dispatchers.IO) {
            BitmapFactory.decodeResource(ctx.resources, R.drawable.figurinha_exemplo, BitmapFactory.Options().apply { inScaled = false })?.let { foto ->
                Figurinhas.quadro(foto, AjusteFigurinha()).also { foto.recycle() }
            }
        }
    }
    Box(modifier) {
        figurinha?.let { Image(it.asImageBitmap(), contentDescription = tr("Exemplo de figurinha"), modifier = Modifier.fillMaxSize()) }
    }
}

/** Os formatos, cada um desenhado. */
@Composable
private fun Formas(e: EstadoFigurinha) {
    val p = LocalPaleta.current
    // em fileiras de quatro: todos os formatos à vista, sem nada cortado na borda
    val baixa = LocalConfiguration.current.screenHeightDp < 700
    val letra = LocalDensity.current.fontScale
    Column(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = if (baixa) 4.dp else 10.dp, bottom = 4.dp)) {
        Figurinhas.FORMAS.chunked(4).forEach { fileira ->
            Row(Modifier.fillMaxWidth()) {
                fileira.forEach { (id, nome) ->
                    val ativo = id == e.ajuste.forma
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                            .selectable(selected = ativo, role = Role.RadioButton) { e.ajuste = e.ajuste.copy(forma = id) }
                            .padding(vertical = if (baixa) 4.dp else 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        DesenhoForma(id, if (ativo) p.texto else p.bordaCampo, Modifier.size(36.dp))
                        // o nome fica numa linha só: se não couber (tela estreita, letra grande), a letra diminui até 11;
                        // se nem assim couber, entra o nome mais curto
                        val curto = if (id == "arredondado") tr("Suave") else null
                        var tamanho by remember(nome, letra) { mutableStateOf(13f) }
                        var encurtar by remember(nome, letra) { mutableStateOf(false) }
                        Text(
                            if (encurtar && curto != null) curto else nome, color = p.texto, fontSize = tamanho.sp, lineHeight = 17.sp, textAlign = TextAlign.Center, maxLines = 1, softWrap = false,
                            fontWeight = if (ativo) FontWeight.Bold else FontWeight.Medium,
                            onTextLayout = {
                                if (!it.hasVisualOverflow) return@Text
                                if (tamanho > 11f) tamanho -= 0.5f
                                else if (curto != null && !encurtar) { encurtar = true; tamanho = 13f }
                            },
                        )
                    }
                }
                repeat(4 - fileira.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
    val explicacao = when (e.ajuste.forma) {
        "circulo" -> tr("Redondinha, a mais usada.")
        "quadrado" -> tr("Quadrada, com a imagem preenchendo tudo.")
        "arredondado" -> tr("Quadrada com os cantos arredondados.")
        "estrela" -> tr("Em forma de estrela.")
        "coracao" -> tr("Em forma de coração.")
        "hexagono" -> tr("Hexágono, estilo adesivo.")
        else -> tr("A imagem inteira, sem cortar, do formato que ela já é.")
    }
    Nota(explicacao, Modifier.padding(bottom = 6.dp))
}

/** A linha "Som": fechada mostra o que está escolhido; aberta, as opções. */
@Composable
private fun Som(e: EstadoFigurinha, trabalhando: Boolean, aoAudio: () -> Unit) {
    val p = LocalPaleta.current
    var aberto by rememberSaveable { mutableStateOf(false) }
    val mostrar = aberto || e.comSom
    val comSomTexto = if (e.modo == "video") tr("Com o som do vídeo") else tr("Com um áudio")
    Column(Modifier.padding(horizontal = 20.dp)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(enabled = !e.comSom) { aberto = !aberto },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(tr("Som"), color = p.texto, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text(if (e.comSom) comSomTexto else tr("Sem som"), color = p.textoSuave, fontSize = 15.sp)
            if (!e.comSom) Icon(if (aberto) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null, tint = p.textoSuave, modifier = Modifier.padding(start = 6.dp))
        }
        if (mostrar) {
            Pilulas(
                listOf("mudo" to tr("Sem som"), "som" to comSomTexto),
                if (e.comSom) "som" else "mudo",
                explicacoes = mapOf(
                    "mudo" to tr("Figurinha normal: vai para o seu pacote e entra no WhatsApp com um toque."),
                    "som" to (if (e.modo == "video") tr("Mantém o som do trecho escolhido (até 5 s).") else tr("Escolha um áudio do celular (MP3, gravação, ou até o som de um vídeo) para tocar com a foto.")),
                ),
            ) {
                if (!trabalhando) {
                    e.comSom = it == "som"
                    aberto = true
                    e.prontoSom = null
                    if (e.comSom && e.fim - e.inicio > FigurinhaSom.MAX_SEGUNDOS) e.fim = e.inicio + FigurinhaSom.MAX_SEGUNDOS
                }
            }
        }
        if (e.comSom) {
            if (e.modo == "imagem") {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(enabled = !trabalhando, onClick = aoAudio),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        if (e.audio == null) tr("Escolher o áudio") else e.nomeAudio,
                        color = p.texto, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f),
                        textDecoration = if (e.audio == null) TextDecoration.Underline else null,
                    )
                    if (e.audio != null) Text(tr("Trocar"), color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline)
                }
                if (e.audio != null && e.duracaoAudioTotal > 0.5) {
                    val maxInicio = (e.duracaoAudioTotal - 0.5).coerceAtLeast(0.0)
                    if (maxInicio >= 1.0) {
                        LinhaSlider(
                            tr("Começa no segundo"),
                            e.inicioAudio.toFloat(),
                            { e.inicioAudio = it.toDouble() },
                            0f..maxInicio.toFloat(),
                            sufixo = " s",
                        )
                    }
                    val maxDur = minOf(FigurinhaSom.MAX_SEGUNDOS, e.duracaoAudioTotal - e.inicioAudio).coerceAtLeast(0.5)
                    if (maxDur > 0.75) {
                        LinhaSegundos(tr("Duração do som"), e.duracaoSom.toFloat().coerceIn(0.5f, maxDur.toFloat()), 0.5f..maxDur.toFloat()) { e.duracaoSom = it.toDouble() }
                    }
                }
            }
            if (e.ajuste.forma != "quadrado") {
                Pilulas(
                    FigurinhaSom.FUNDOS,
                    e.fundoSom,
                    explicacoes = mapOf(
                        "branco" to tr("Vídeo não tem fundo transparente: fora do formato fica branco."),
                        "preto" to tr("Vídeo não tem fundo transparente: fora do formato fica preto."),
                    ),
                ) { e.fundoSom = it }
            }
            var porque by rememberSaveable { mutableStateOf(false) }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Sai como vídeo, salvo na galeria."), color = p.textoSuave, fontSize = 14.sp, lineHeight = 19.sp, modifier = Modifier.weight(1f).padding(end = 8.dp))
                LinkSublinhado(tr("Por quê?")) { porque = !porque }
            }
            if (porque) Aviso(
                tr("O WhatsApp ainda não deixa outros apps colocarem som direto no pacote de figurinhas. ") +
                    tr("Por isso a figurinha com som sai como um vídeo quadrado salvo na galeria, e você coloca no WhatsApp ") +
                    tr("pelo \"Criar figurinha\" dele, em poucos toques (a gente mostra como)."),
            )
        }
    }
}

@Composable
private fun PreviaFigurinha(fonte: Bitmap, ajuste: AjusteFigurinha, lado: Dp, habilitado: Boolean, aoMudar: (AjusteFigurinha) -> Unit) {
    val atual = androidx.compose.runtime.rememberUpdatedState(ajuste)
    val resultado = remember(fonte, ajuste) { Figurinhas.quadro(fonte, ajuste) }
    Box(
        Modifier
            .size(lado)
            .pointerInput(habilitado) {
                if (!habilitado) return@pointerInput
                detectTransformGestures { _, pan, zoom, _ ->
                    val a = atual.value
                    val lado = size.width.toFloat().coerceAtLeast(1f)
                    aoMudar(
                        a.copy(
                            zoom = (a.zoom * zoom).coerceIn(0.4f, 5f),
                            dx = (a.dx + pan.x / lado).coerceIn(-1f, 1f),
                            dy = (a.dy + pan.y / lado).coerceIn(-1f, 1f),
                        ),
                    )
                }
            },
    ) {
        Image(resultado.asImageBitmap(), contentDescription = tr("Prévia da figurinha"), modifier = Modifier.fillMaxSize())
    }
}

/** Mostra uma figurinha do pacote (as animadas mexendo, a partir do Android 9). */
@Composable
private fun MiniFigurinha(arquivo: File, animada: Boolean, modifier: Modifier) {
    AndroidView(
        factory = { c -> ImageView(c).apply { scaleType = ImageView.ScaleType.FIT_CENTER } },
        update = { v ->
            if (v.tag == arquivo.path) return@AndroidView
            v.tag = arquivo.path
            try {
                if (animada && Build.VERSION.SDK_INT >= 28) {
                    val d = android.graphics.ImageDecoder.decodeDrawable(android.graphics.ImageDecoder.createSource(arquivo))
                    v.setImageDrawable(d)
                    (d as? android.graphics.drawable.AnimatedImageDrawable)?.start()
                } else {
                    v.setImageBitmap(BitmapFactory.decodeFile(arquivo.path))
                }
            } catch (ex: Exception) {
                Log.w("Figurinhas", "não mostrei a figurinha", ex)
            }
        },
        modifier = modifier,
    )
}

@Composable
private fun CartaoPacote(
    pac: Pacotes.Pacote, versao: Int, miniatura: @Composable (Pacotes.Pacote, String, Modifier) -> Unit,
    aoApagar: (String) -> Unit, aoAdicionar: () -> Unit,
) {
    val p = LocalPaleta.current
    var apagando by remember(versao) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(pac.nome, color = p.texto, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text(tr("{0} de {1} figurinhas", pac.arquivos.size, Pacotes.MAXIMO), color = p.textoSuave, fontSize = 14.sp)
            }
            LinkSublinhado(if (apagando) tr("Pronto") else tr("Apagar")) { apagando = !apagando }
        }
        Spacer(Modifier.height(8.dp))
        for (linha in pac.arquivos.chunked(4)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                for (arq in linha) {
                    Box(Modifier.weight(1f).aspectRatio(1f)) {
                        miniatura(pac, arq, Modifier.fillMaxSize())
                        if (apagando) {
                            // área de toque de 48 dp, com a bolinha menor no canto
                            Box(
                                Modifier.align(Alignment.TopEnd).size(48.dp).clickable(onClickLabel = tr("Apagar")) { aoApagar(arq) },
                                contentAlignment = Alignment.TopEnd,
                            ) {
                                Box(Modifier.size(28.dp).clip(CircleShape).background(Color(0xFFB3262B)), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.Close, contentDescription = tr("Apagar"), tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
                repeat(4 - linha.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        val falta = Pacotes.MINIMO - pac.arquivos.size
        if (falta > 0) {
            Text(
                if (falta == 1) tr("Falta 1 figurinha para colocar no WhatsApp (ele só aceita pacotes com pelo menos 3).")
                else tr("Faltam {0} figurinhas para colocar no WhatsApp (ele só aceita pacotes com pelo menos 3).", falta),
                color = p.textoSuave, fontSize = 14.sp, lineHeight = 19.sp, modifier = Modifier.padding(bottom = 16.dp),
            )
        } else {
            BotaoSegundo(tr("Adicionar ao WhatsApp"), Modifier.padding(bottom = 16.dp), aoClicar = aoAdicionar)
        }
        Linha(Modifier.padding(bottom = 12.dp))
    }
}

/** Pronto: como colocar a figurinha com som no WhatsApp. */
@Composable
private fun CartaoFigurinhaSom(a: ArquivoSalvo) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        Text(tr("Figurinha com som pronta!"), color = p.texto, fontSize = 22.sp, lineHeight = 26.sp, fontFamily = FonteSecao, fontWeight = FontWeight(750), modifier = Modifier.padding(top = 20.dp))
        Text(tr("Salva em {0}.", a.ondeFica), color = p.textoSuave, fontSize = 14.sp)
        Spacer(Modifier.height(10.dp))
        val passos = listOf(
            tr("No WhatsApp, abra uma conversa e toque no ícone de figurinhas."),
            tr("Toque em \"Criar figurinha\" (o +) e escolha o vídeo \"Figurinha com som\"."),
            tr("Toque no ícone de som em cima, escolha \"Áudio original\" e envie. Depois é só favoritar para usar sempre."),
        )
        passos.forEachIndexed { i, t ->
            Row(Modifier.padding(vertical = 4.dp)) {
                Text("${i + 1}", color = p.texto, fontSize = 22.sp, lineHeight = 22.sp, fontFamily = FonteTitulo, fontWeight = FontWeight.ExtraBold, modifier = Modifier.width(24.dp))
                Text(t, color = p.texto, fontSize = 15.sp, lineHeight = 21.sp)
            }
        }
        Text(
            tr("Se o ícone de som não aparecer, o seu WhatsApp ainda não recebeu a novidade: atualize o WhatsApp na Play Store."),
            color = p.textoSuave, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.padding(vertical = 8.dp),
        )
        BotaoAcao(tr("Abrir o WhatsApp")) {
            val app = pacoteWhatsApp(ctx)
            val i = app?.let { ctx.packageManager.getLaunchIntentForPackage(it) }
            if (i != null) ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        LinkSublinhado(tr("Ver o vídeo"), Modifier.align(Alignment.CenterHorizontally)) { Galeria.abrir(ctx, a) }
        Linha(Modifier.padding(top = 8.dp))
    }
}
