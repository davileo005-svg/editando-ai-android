package ai.editando.app.ui

import ai.editando.app.Idioma
import ai.editando.app.Preferencias
import ai.editando.app.tr

import android.graphics.Bitmap
import android.net.Uri
import android.text.format.DateUtils
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date

/** Um vídeo pronto na tela. [podeReeditar] = a edição dele ainda está guardada. */
data class VideoNaLista(val video: VideoSalvo, val podeReeditar: Boolean)

/** A capa de um rascunho e se o vídeo ou a foto de onde ela vem sumiu do aparelho. */
data class CapaRascunho(val capa: Bitmap?, val semOriginal: Boolean)

class AcoesMeusVideos(
    val novoVideo: () -> Unit = {},
    val assistir: (VideoSalvo) -> Unit = {},
    val postar: (VideoSalvo) -> Unit = {},
    val reeditar: (VideoSalvo) -> Unit = {},
    val apagar: (VideoSalvo) -> Unit = {},
    val continuar: (String) -> Unit = {},
    val apagarRascunho: (String) -> Unit = {},
)

@Composable
fun TelaHistorico(prefs: Preferencias, aoNovoVideo: () -> Unit, aoReeditar: (String) -> Unit = {}, aoContinuar: (String) -> Unit = {}, abaInicial: Int = -1) {
    val ctx = LocalContext.current
    fun ler() = Historico.listar(ctx).map { VideoNaLista(it, ProjetosSalvos.existe(ctx, it.uri)) }
    var videos by remember { mutableStateOf(ler()) }
    var mudou by remember { mutableIntStateOf(0) }
    // nulo enquanto lê, para o "nenhum vídeo ainda" não piscar para quem só tem rascunho
    val rascunhos by produceState<List<Rascunhos.Resumo>?>(null, mudou) { value = withContext(Dispatchers.IO) { Rascunhos.listar(ctx) } }

    ConteudoMeusVideos(
        videos = videos,
        rascunhos = rascunhos,
        meta = prefs.numero("meta_semana", 3f).toInt(),
        miniatura = { uri, largura -> withContext(Dispatchers.IO) { miniaturaDoVideo(ctx, Uri.parse(uri), largura) } },
        capaDoRascunho = { r -> withContext(Dispatchers.IO) { CapaRascunho(Rascunhos.capa(ctx, r, 480), !Rascunhos.origemExiste(ctx, r)) } },
        acoes = AcoesMeusVideos(
            novoVideo = aoNovoVideo,
            assistir = { assistirVideo(ctx, it.uri) },
            postar = { compartilharVideo(ctx, it.uri) },
            reeditar = { aoReeditar(it.uri) },
            apagar = {
                Historico.remover(ctx, it)
                ProjetosSalvos.apagar(ctx, it.uri)
                videos = ler()
            },
            continuar = aoContinuar,
            apagarRascunho = { Rascunhos.apagar(ctx, it); mudou++ },
        ),
        abaInicial = abaInicial,
    )
}

/** Quantos vídeos da lista são desta semana (a semana começa na segunda). */
private fun feitosNaSemana(videos: List<VideoNaLista>): Int {
    val inicio = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_MONTH, -((get(Calendar.DAY_OF_WEEK) + 5) % 7))
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    return videos.count { it.video.data >= inicio }
}

private fun escrito(quando: Long, formato: String) = SimpleDateFormat(formato, Idioma.locale()).format(Date(quando))

private fun diaDe(quando: Long) = when {
    DateUtils.isToday(quando) -> tr("Hoje")
    DateUtils.isToday(quando + DateUtils.DAY_IN_MILLIS) -> tr("Ontem")
    else -> escrito(quando, tr("dd/MM"))
}

private fun tamanhoDe(ms: Long): String {
    val s = ms / 1000
    return if (s == 1L) tr("1 segundo") else if (s < 60) tr("{0} segundos", s) else "%d:%02d".format(s / 60, s % 60)
}

private fun nomeDe(v: VideoSalvo) = tr("Vídeo {0}", estiloPorId(v.estilo).nome)

@Composable
fun ConteudoMeusVideos(
    videos: List<VideoNaLista>,
    rascunhos: List<Rascunhos.Resumo>?,
    meta: Int,
    miniatura: suspend (String, Int) -> Bitmap?,
    capaDoRascunho: suspend (Rascunhos.Resumo) -> CapaRascunho,
    acoes: AcoesMeusVideos,
    abaInicial: Int = -1,
) {
    val p = LocalPaleta.current
    // -1 = ainda não escolheu: abre nos prontos, ou na metade se só tiver rascunho
    var escolhida by rememberSaveable { mutableIntStateOf(abaInicial) }
    val aba = if (escolhida >= 0) escolhida else if (videos.isEmpty() && !rascunhos.isNullOrEmpty()) 1 else 0
    var opcoes by remember { mutableStateOf<VideoNaLista?>(null) }
    var apagar by remember { mutableStateOf<VideoSalvo?>(null) }
    var apagarRascunho by remember { mutableStateOf<String?>(null) }
    val nadaAinda = videos.isEmpty() && rascunhos?.isEmpty() == true

    Box(Modifier.fillMaxSize().background(p.fundo), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 460.dp).fillMaxSize()) {
            if (nadaAinda) {
                Titulo(null)
                Vazio(acoes.novoVideo)
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 20.dp),
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column {
                            Titulo(acoes.novoVideo)
                            if (videos.isNotEmpty()) Meta(feitosNaSemana(videos), meta)
                            Abas(aba) { escolhida = it }
                        }
                    }
                    if (aba == 0) {
                        if (videos.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                tr("Quando você exportar um vídeo, ele fica guardado aqui."),
                                color = p.textoSuave, fontSize = 15.sp, lineHeight = 21.sp, modifier = Modifier.padding(20.dp),
                            )
                        } else {
                            item(key = "ultimo", span = { GridItemSpan(maxLineSpan) }) {
                                Destaque(videos.first(), miniatura, acoes) { opcoes = videos.first() }
                            }
                            items(videos.size - 1, key = { videos[it + 1].video.uri }) { i ->
                                val item = videos[i + 1]
                                // a margem de fora é 20 e o vão é 8, divididos entre as três colunas
                                val coluna = i % 3
                                Quadro(
                                    item.video, miniatura,
                                    Modifier.padding(start = if (coluna == 0) 20.dp else if (coluna == 1) 8.dp else 0.dp, end = if (coluna == 2) 20.dp else if (coluna == 1) 8.dp else 0.dp, bottom = 8.dp),
                                ) { opcoes = item }
                            }
                        }
                    } else {
                        items(rascunhos.orEmpty(), key = { it.id }, span = { GridItemSpan(maxLineSpan) }) { r ->
                            Metade(r, capaDoRascunho, aoContinuar = { acoes.continuar(r.id) }, aoApagar = { apagarRascunho = r.id })
                        }
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                tr("O que você começa fica guardado aqui até exportar."),
                                color = p.textoSuave, fontSize = 15.sp, lineHeight = 21.sp, modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    opcoes?.let { item ->
        val v = item.video
        Folha(nomeDe(v), aoFechar = { opcoes = null }) {
            Text(
                escrito(v.data, tr("dd/MM 'às' HH:mm")) + " · " + tamanhoDe(v.duracaoMs) + " · " + v.formato,
                color = p.textoSuave, fontSize = 15.sp, lineHeight = 20.sp, modifier = Modifier.padding(bottom = 14.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BotaoDestaque(tr("Postar")) { opcoes = null; acoes.postar(v) }
                BotaoSuave(tr("Assistir")) { opcoes = null; acoes.assistir(v) }
                if (item.podeReeditar) BotaoSuave(tr("Mudar alguma coisa")) { opcoes = null; acoes.reeditar(v) }
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    LinkSublinhado(tr("Apagar"), cor = p.erroTexto) { opcoes = null; apagar = v }
                }
            }
        }
    }

    apagar?.let { v ->
        Folha(tr("Apagar vídeo?"), aoFechar = { apagar = null }) {
            Text(
                tr("O vídeo sai do histórico e da galeria. Não dá para desfazer."),
                color = p.textoSuave, fontSize = 16.sp, lineHeight = 23.sp, modifier = Modifier.padding(bottom = 18.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BotaoDestaque(tr("Apagar"), fundo = p.erroTexto) { apagar = null; acoes.apagar(v) }
                BotaoSuave(tr("Cancelar")) { apagar = null }
            }
        }
    }

    apagarRascunho?.let { id ->
        ConfirmarApagarRascunho(aoApagar = { apagarRascunho = null; acoes.apagarRascunho(id) }, aoCancelar = { apagarRascunho = null })
    }
}

/** O título da aba, com o "Criar" do lado (o botão grande de criar fica no Início). */
@Composable
private fun Titulo(aoCriar: (() -> Unit)?) {
    val p = LocalPaleta.current
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            tr("Meus vídeos"), color = p.texto, fontSize = 46.sp, lineHeight = 46.sp, fontFamily = FonteTitulo, fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.4).sp, modifier = Modifier.weight(1f).semantics { heading() },
        )
        if (aoCriar != null) Row(
            Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(50)).clickable(role = Role.Button, onClick = aoCriar).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null, tint = p.texto, modifier = Modifier.size(20.dp))
            Text(tr("Criar"), color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.padding(start = 6.dp))
        }
    }
}

/** A meta da semana: quanto já foi e quanto falta. */
@Composable
private fun Meta(feitos: Int, meta: Int) {
    val p = LocalPaleta.current
    val falta = meta - feitos
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (meta == 1) tr("{0} de 1 vídeo nesta semana", feitos) else tr("{0} de {1} vídeos nesta semana", feitos, meta),
                color = p.texto, fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(end = 10.dp),
            )
            Text(
                if (falta <= 0) tr("Meta feita") else if (falta == 1) tr("Falta 1") else tr("Faltam {0}", falta),
                color = p.textoSuave, fontSize = 16.sp,
            )
        }
        Box(Modifier.padding(top = 10.dp).fillMaxWidth().height(6.dp).background(p.borda)) {
            Box(Modifier.fillMaxWidth((feitos.toFloat() / meta.coerceAtLeast(1)).coerceIn(0f, 1f)).fillMaxHeight().background(p.roxo))
        }
    }
}

@Composable
private fun Abas(atual: Int, aoEscolher: (Int) -> Unit) {
    val p = LocalPaleta.current
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 6.dp).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(22.dp)) {
        listOf(tr("Prontos"), tr("Pela metade")).forEachIndexed { i, nome ->
            val ativo = i == atual
            Box(Modifier.heightIn(min = 48.dp).selectable(selected = ativo, role = Role.Tab) { aoEscolher(i) }, contentAlignment = Alignment.Center) {
                Text(nome, color = if (ativo) p.texto else p.textoSuave, fontSize = 17.sp, fontWeight = FontWeight(if (ativo) 750 else 500))
            }
        }
    }
}

@Composable
private fun capaDe(uri: String, largura: Int, miniatura: suspend (String, Int) -> Bitmap?): Bitmap? {
    val capa by produceState<Bitmap?>(null, uri) { value = miniatura(uri, largura) }
    return capa
}

/** O vídeo mais novo, grande, com o que dá para fazer com ele. */
@Composable
private fun Destaque(item: VideoNaLista, miniatura: suspend (String, Int) -> Bitmap?, acoes: AcoesMeusVideos, aoOpcoes: () -> Unit) {
    val p = LocalPaleta.current
    val v = item.video
    val capa = capaDe(v.uri, 384, miniatura)
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 18.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(
            Modifier.size(width = 128.dp, height = 204.dp).clip(RoundedCornerShape(4.dp)).background(FundoExemplo)
                .clickable(role = Role.Button, onClickLabel = tr("Assistir")) { acoes.assistir(v) }
                .semantics { contentDescription = tr("Assistir") },
            contentAlignment = Alignment.Center,
        ) {
            capa?.let { Image(it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
            Icon(
                Icons.Outlined.PlayArrow, contentDescription = null, tint = Color.White,
                modifier = Modifier.size(44.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f)).padding(7.dp),
            )
        }
        Column(Modifier.weight(1f).heightIn(min = 204.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row {
                Column(Modifier.weight(1f)) {
                    Text(nomeDe(v), color = p.texto, fontSize = 24.sp, lineHeight = 26.sp, fontFamily = FonteSecao, fontWeight = FontWeight(750))
                    Text(
                        diaDe(v.data) + ", " + tamanhoDe(v.duracaoMs),
                        color = p.textoSuave, fontSize = 15.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 5.dp),
                    )
                }
                IconButton(onClick = aoOpcoes) { Icon(Icons.Outlined.MoreVert, contentDescription = tr("Mais opções"), tint = p.texto) }
            }
            Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BotaoDestaque(tr("Postar")) { acoes.postar(v) }
                if (item.podeReeditar) BotaoSuave(tr("Mudar alguma coisa")) { acoes.reeditar(v) }
            }
        }
    }
}

/** Um vídeo mais antigo: a capa com o dia. O toque abre as opções. */
@Composable
private fun Quadro(v: VideoSalvo, miniatura: suspend (String, Int) -> Bitmap?, modifier: Modifier, aoClicar: () -> Unit) {
    val capa = capaDe(v.uri, 300, miniatura)
    val dia = escrito(v.data, tr("dd/MM"))
    val descricao = tr("Vídeo de {0}", dia)
    Box(
        modifier.fillMaxWidth().height(176.dp).clip(RoundedCornerShape(4.dp)).background(FundoExemplo)
            .clickable(role = Role.Button, onClick = aoClicar)
            .semantics(mergeDescendants = true) { contentDescription = descricao },
    ) {
        capa?.let { Image(it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
        Text(
            dia, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.align(Alignment.BottomStart).padding(6.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFF1F2123)).padding(horizontal = 6.dp, vertical = 3.dp),
        )
    }
}

/** Uma edição que ainda não foi exportada: o mesmo cartão do Início, com a capa inteira. */
@Composable
private fun Metade(r: Rascunhos.Resumo, capaDoRascunho: suspend (Rascunhos.Resumo) -> CapaRascunho, aoContinuar: () -> Unit, aoApagar: () -> Unit) {
    val dados by produceState<CapaRascunho?>(null, r.id, r.capa) { value = capaDoRascunho(r) }
    val capa = remember(dados) { dados?.capa?.asImageBitmap() }
    CartaoRascunho(
        RascunhoNoInicio(nomeDoRascunho(r.quando), tituloDoRascunho(r), capa, dados?.semOriginal == true),
        AcoesInicio(continuar = aoContinuar, apagar = aoApagar),
        // vídeo deitado ou foto aparecem inteiros, sem cortar rosto
        escalaDaCapa = ContentScale.Fit,
    )
}

/** Alturas das barrinhas do desenho da tela vazia, em dp. */
private val ONDA = intArrayOf(6, 10, 18, 30, 22, 44, 60, 36, 52, 70, 48, 30, 54, 66, 40, 24, 34, 20, 12, 8)

@Composable
private fun Vazio(aoNovoVideo: () -> Unit) {
    val p = LocalPaleta.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight).padding(horizontal = 40.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Canvas(Modifier.width(176.dp).height(80.dp)) {
                ONDA.forEachIndexed { i, alto ->
                    drawRoundRect(p.roxo, Offset((i * 9).dp.toPx(), (40 - alto / 2f).dp.toPx()), Size(4.dp.toPx(), alto.dp.toPx()), CornerRadius(2.dp.toPx()))
                }
            }
            Spacer(Modifier.height(28.dp))
            Text(
                tr("Nenhum vídeo ainda"), color = p.texto, fontSize = 24.sp, lineHeight = 28.sp, fontFamily = FonteSecao, fontWeight = FontWeight(750),
                textAlign = TextAlign.Center,
            )
            Text(
                tr("Quando você exportar um vídeo, ele fica guardado aqui."),
                color = p.textoSuave, fontSize = 16.sp, lineHeight = 23.sp, textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp, bottom = 24.dp),
            )
            BotaoDestaque(tr("Editar meu primeiro vídeo"), aoClicar = aoNovoVideo)
        }
    }
}
