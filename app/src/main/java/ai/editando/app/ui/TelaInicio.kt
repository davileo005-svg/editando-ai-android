package ai.editando.app.ui

import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.Canvas
import ai.editando.app.tr
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.editando.app.Preferencias
import android.content.Context
import android.util.Log
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import ai.editando.app.R
import ai.editando.app.modelos.CatalogoModelos
import ai.editando.app.modelos.Modelo
import ai.editando.app.modelos.PreviaDoModelo
import ai.editando.app.modelos.desenharCapa
import ai.editando.app.ui.entrada.SemanaModelos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Início:
 *  1. Logo, conta e um título curto.
 *  2. O cartão do rascunho mais recente (capa, situação e "Continuar editando") e o botão de escolher vídeos e fotos.
 *  3. A "primeira semana" de quem acabou de entrar, as quatro ferramentas e a trend em alta.
 *  4. Até o primeiro vídeo, a linha do tutorial de 3 passos (que também abre sozinho na primeira vez).
 *
 * Aqui só se lê o aparelho; o desenho está em [ConteudoInicio], que recebe tudo pronto.
 */
@Composable
fun TelaInicio(
    prefs: Preferencias,
    email: String,
    aoCriar: (estilo: String, ferramenta: Ferramenta?) -> Unit,
    /** O "+1 rascunho": abre Meus vídeos já na aba "Pela metade". */
    aoVerRascunhos: () -> Unit,
    aoAbrirKit: (Kit) -> Unit,
    aoAbrirConta: () -> Unit,
    aoContinuar: (rascunho: String) -> Unit,
    aoAbrirModelo: (Modelo) -> Unit,
) {
    val ctx = LocalContext.current.applicationContext
    val nome = prefs.texto("perfil_nome", "")
    val estilo = prefs.texto("estilo_padrao", "viral")
    val semVideos = remember { Historico.listar(ctx).isEmpty() }
    var tutorial by rememberSaveable { mutableStateOf(semVideos && !prefs.ligado("tutorial_visto", false)) }
    val comecar = { aoCriar(estilo, null) }

    // O rascunho mais recente e quantos outros existem. Começa pelo que foi visto da última vez, para a tela não pular.
    var apagados by remember { mutableIntStateOf(0) }
    var apagar by remember { mutableStateOf<String?>(null) }
    val rascunhos by produceState(CacheInicio.rascunhos, apagados) {
        value = withContext(Dispatchers.IO) { Rascunhos.listar(ctx) }.also { CacheInicio.rascunhos = it }
    }
    val ultimo = rascunhos.firstOrNull()
    val chave = ultimo?.let { it.id + "|" + it.quando }.orEmpty()
    val capa by produceState(if (CacheInicio.chaveCapa == chave) CacheInicio.capa else CapaDoRascunho(), chave) {
        value = if (ultimo == null) CapaDoRascunho() else withContext(Dispatchers.IO) {
            // 384 no lado menor: nítido nos 96 x 170 do cartão, sem guardar imagem grande
            CapaDoRascunho(Rascunhos.capa(ctx, ultimo, 384)?.asImageBitmap(), !Rascunhos.origemExiste(ctx, ultimo))
        }
        CacheInicio.chaveCapa = chave
        CacheInicio.capa = value
    }

    // A primeira semana: só para quem escolheu os dias na entrada, e até fazer todos os vídeos.
    val dias = prefs.texto("perfil_dias", "").split(",").mapNotNull { it.toIntOrNull() }.filter { it in 0..6 }.distinct().sorted()
    val nicho = prefs.texto("perfil_nicho", "")
    val semana by produceState(CacheInicio.semana, nicho, dias) {
        value = withContext(Dispatchers.IO) {
            val feitos = SemanaModelos.feitos(ctx)
            dias.zip(SemanaModelos.modelos(ctx, nicho.ifBlank { null }, dias.size))
                .map { (dia, m) -> DiaDaSemana(dia, m, m.id in feitos) }
        }
        CacheInicio.semana = value
    }

    // A trend em alta (o que já está no aparelho; o Radar é quem busca as novas) e a capa do modelo dela.
    val ladoCapa = with(LocalDensity.current) { 56.dp.roundToPx() }
    val trend by produceState(CacheInicio.trend, ladoCapa) {
        value = withContext(Dispatchers.IO) { trendDoInicio(ctx, ladoCapa) }
        CacheInicio.trend = value
    }

    Box(Modifier.fillMaxSize()) {
        ConteudoInicio(
            DadosInicio(
                inicial = (nome.ifBlank { email }).take(1).uppercase(),
                rascunho = ultimo?.let { RascunhoNoInicio(nomeDoRascunho(it.quando), tituloDoRascunho(it), capa.imagem, capa.semOriginal) },
                outrosRascunhos = (rascunhos.size - 1).coerceAtLeast(0),
                semana = if (semana.any { !it.feito }) semana else emptyList(),
                trend = trend,
                linhaTutorial = semVideos,
            ),
            AcoesInicio(
                escolher = comecar,
                conta = aoAbrirConta,
                continuar = { ultimo?.let { aoContinuar(it.id) } },
                apagar = { apagar = ultimo?.id },
                verRascunhos = aoVerRascunhos,
                abrirModelo = aoAbrirModelo,
                abrirKit = aoAbrirKit,
                tutorial = { tutorial = true },
            ),
        )

        if (tutorial) {
            TutorialPrimeiroVideo(
                aoFechar = {
                    prefs.mudar("tutorial_visto", true)
                    tutorial = false
                },
                aoComecar = {
                    prefs.mudar("tutorial_visto", true)
                    tutorial = false
                    comecar()
                },
            )
        }
    }

    apagar?.let { id ->
        ConfirmarApagarRascunho(
            aoApagar = { Rascunhos.apagar(ctx, id); apagar = null; apagados++ },
            aoCancelar = { apagar = null },
        )
    }
}

/** O que o Início mostrou por último: volta na hora ao trocar de aba, enquanto o disco é lido de novo. */
private object CacheInicio {
    var rascunhos: List<Rascunhos.Resumo> = emptyList()
    var chaveCapa = ""
    var capa = CapaDoRascunho()
    var semana: List<DiaDaSemana> = emptyList()
    var trend: TrendNoInicio? = null
}

/** A capa que o Início já desenhou deste rascunho, para o editor não abrir com a caixa vazia. Nulo se não é a dele. */
internal fun capaDoInicio(id: String): android.graphics.Bitmap? =
    if (CacheInicio.chaveCapa.startsWith("$id|")) CacheInicio.capa.imagem?.asAndroidBitmap() else null

/** A capa do rascunho do Início. [semOriginal] = o vídeo ou a foto de onde ela vem não está mais no aparelho. */
private class CapaDoRascunho(val imagem: ImageBitmap? = null, val semOriginal: Boolean = false)

/** Lê a primeira trend do aparelho e desenha a capa do modelo dela. Fora da tela principal. */
private fun trendDoInicio(ctx: Context, ladoCapa: Int): TrendNoInicio? {
    val t = lerTrends(DadosRemotos.local(ctx, "trends.json")).firstOrNull() ?: return null
    val capa = try {
        CatalogoModelos.porId(ctx, t.modelo)?.let { desenharCapa(ctx, it, ladoCapa).asImageBitmap() }
    } catch (e: Exception) {
        Log.w("Inicio", "não desenhei a capa da trend", e)
        null
    }
    return TrendNoInicio(nomeDaPlataforma(t.plataforma), t.titulo, t.resumo, capa)
}

// ====================================================================== o desenho do Início

class RascunhoNoInicio(val nome: String, val detalhe: String, val capa: ImageBitmap?, val semOriginal: Boolean = false)

/** A ideia de um dia. [dia]: 0 = segunda. */
class DiaDaSemana(val dia: Int, val modelo: Modelo, val feito: Boolean)

class TrendNoInicio(val plataforma: String, val titulo: String, val resumo: String, val capa: ImageBitmap?)

class DadosInicio(
    /** A letra do botão da conta. */
    val inicial: String,
    val rascunho: RascunhoNoInicio?,
    val outrosRascunhos: Int,
    /** Vazia quando não há semana para mostrar. */
    val semana: List<DiaDaSemana>,
    /** Sem trend, fica só a linha "Radar de trends". */
    val trend: TrendNoInicio?,
    val linhaTutorial: Boolean,
)

class AcoesInicio(
    val escolher: () -> Unit = {},
    val conta: () -> Unit = {},
    val continuar: () -> Unit = {},
    val apagar: () -> Unit = {},
    val verRascunhos: () -> Unit = {},
    val abrirModelo: (Modelo) -> Unit = {},
    val abrirKit: (Kit) -> Unit = {},
    val tutorial: () -> Unit = {},
)

/** Texto do Início: letra, peso e entrelinha exatos do desenho (sem herdar o padrão do Material). */
private fun letra(cor: Color, tamanho: Int, peso: Int, fonte: FontFamily = FonteTexto, linha: Float = tamanho * 1.09f) = TextStyle(
    color = cor,
    fontSize = tamanho.sp,
    fontWeight = FontWeight(peso),
    fontFamily = fonte,
    lineHeight = linha.sp,
    letterSpacing = 0.sp,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

/** O Início desenhado. Não lê nem grava nada: a tela de verdade e a Vitrine passam os dados. */
@Composable
fun ConteudoInicio(dados: DadosInicio, acoes: AcoesInicio, modifier: Modifier = Modifier) {
    val p = LocalPaleta.current
    Box(modifier.fillMaxSize().background(p.fundo).statusBarsPadding()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 460.dp).fillMaxWidth()) {
                Topo(dados.inicial, dados.rascunho != null, acoes)
                val rascunho = dados.rascunho
                if (rascunho != null) {
                    CartaoRascunho(rascunho, acoes)
                    if (dados.outrosRascunhos > 0) OutrosRascunhos(dados.outrosRascunhos, acoes)
                    BotaoEscolher(principal = false, antes = if (dados.outrosRascunhos > 0) 0.dp else 12.dp, acoes.escolher)
                } else {
                    BotaoEscolher(principal = true, antes = 20.dp, acoes.escolher)
                    Text(
                        tr("O app corta as pausas e coloca a legenda."),
                        style = letra(p.textoSuave, 14, 400, linha = 20f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(start = 28.dp, end = 28.dp, top = 10.dp),
                    )
                }

                // antes das ideias da semana: embaixo delas ninguém via as ferramentas
                Atalhos(24.dp, acoes.abrirKit)

                if (dados.semana.isNotEmpty()) PrimeiraSemana(dados.semana, dados.rascunho == null, acoes)

                EmAlta(dados.trend, 24.dp) { acoes.abrirKit(Kit.Radar) }

                if (dados.linhaTutorial) {
                    Row(
                        Modifier
                            .padding(top = 10.dp)
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .toque { acoes.tutorial() }
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(tr("Seu primeiro vídeo em 3 passos"), style = letra(p.textoSuave, 14, 600), modifier = Modifier.weight(1f, fill = false))
                        Spacer(Modifier.width(6.dp))
                        Icon(painterResource(R.drawable.ic_seta), contentDescription = null, tint = p.textoSuave, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

/** Logo, conta e um título curto, sobre o fundo normal. */
@Composable
private fun Topo(inicial: String, comRascunho: Boolean, acoes: AcoesInicio) {
    val p = LocalPaleta.current
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Logo(30.dp)
            Spacer(Modifier.width(9.dp))
            Text("Editando.ai", style = letra(p.texto, 17, 700), modifier = Modifier.weight(1f))
            // o círculo tem 40; o toque, 48
            val conta = tr("Sua conta")
            Box(
                Modifier.offset(x = 4.dp).size(48.dp).toque { acoes.conta() }.semantics { contentDescription = conta },
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(40.dp).clip(CircleShape).background(p.superficie2), contentAlignment = Alignment.Center) {
                    Text(inicial, style = letra(p.texto, 15, 700), modifier = Modifier.clearAndSetSemantics { })
                }
            }
        }
        Text(
            if (comRascunho) tr("Continue de onde parou") else tr("O que vamos editar hoje?"),
            style = letra(p.texto, 28, 800, FonteTitulo, 32f),
            modifier = Modifier.padding(top = 18.dp).semantics { heading() },
        )
    }
}

/** "Escolher vídeos e fotos": roxo quando é a ação principal; só contorno quando há um rascunho na frente. */
@Composable
private fun BotaoEscolher(principal: Boolean, antes: Dp, aoEscolher: () -> Unit) {
    val p = LocalPaleta.current
    val cor = if (principal) p.sobreRoxo else p.texto
    Row(
        Modifier
            .padding(start = 20.dp, end = 20.dp, top = antes)
            .fillMaxWidth()
            .heightIn(min = if (principal) 58.dp else 52.dp)
            .toque { aoEscolher() }
            .clip(RoundedCornerShape(14.dp))
            .then(if (principal) Modifier.background(p.roxo) else Modifier.border(1.5.dp, p.bordaCampo, RoundedCornerShape(14.dp)))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_mais), contentDescription = null, tint = cor, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(tr("Escolher vídeos e fotos"), style = letra(cor, if (principal) 17 else 16, 700), textAlign = TextAlign.Center, modifier = Modifier.weight(1f, fill = false))
    }
}

/** A edição mais recente: capa em pé, situação, nome e "Continuar editando". Apagar fica nos três pontos ou no dedo parado. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CartaoRascunho(r: RascunhoNoInicio, acoes: AcoesInicio, escalaDaCapa: ContentScale = ContentScale.Crop) {
    val p = LocalPaleta.current
    val apagar = tr("Apagar rascunho")
    var menu by remember { mutableStateOf(false) }
    Column(
        Modifier
            .padding(start = 20.dp, end = 20.dp, top = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(p.superficie)
            .border(1.dp, p.borda, RoundedCornerShape(18.dp))
            .combinedClickable(onLongClickLabel = apagar, onLongClick = acoes.apagar, onClick = acoes.continuar)
            .padding(14.dp),
    ) {
        Row(Modifier.fillMaxWidth()) {
            Box(Modifier.size(width = 80.dp, height = 142.dp).clip(RoundedCornerShape(12.dp)).background(p.superficie2), contentAlignment = Alignment.Center) {
                // no Início corta nas bordas para encher o lugar; nunca estica
                if (r.capa != null) Image(r.capa, contentDescription = null, contentScale = escalaDaCapa, modifier = Modifier.fillMaxSize())
                else Icon(Icons.Outlined.Movie, contentDescription = null, tint = p.textoSuave, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(Modifier.fillMaxWidth()) {
                    Box(Modifier.weight(1f).padding(top = 6.dp)) {
                        Text(
                            if (r.semOriginal) tr("Vídeo original não encontrado") else tr("Falta exportar"),
                            style = letra(if (r.semOriginal) p.erroTexto else p.roxoTexto, 12, 700, linha = 16f),
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(if (r.semOriginal) p.superficie2 else p.roxoClaro).padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    Box(Modifier.offset(x = 10.dp, y = (-8).dp)) {
                        IconButton(onClick = { menu = true }) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = tr("Mais opções"), tint = p.textoSuave)
                        }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = p.superficie2) {
                            DropdownMenuItem(text = { Text(tr("Apagar"), color = p.erroTexto) }, onClick = { menu = false; acoes.apagar() })
                        }
                    }
                }
                Text(r.nome, style = letra(p.texto, 20, 750, FonteSecao, 24f), modifier = Modifier.padding(top = 2.dp))
                Text(r.detalhe, style = letra(p.textoSuave, 14, 400), modifier = Modifier.padding(top = 6.dp))
            }
        }
        Box(
            Modifier
                .padding(top = 14.dp)
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .toque { acoes.continuar() }
                .clip(RoundedCornerShape(14.dp))
                .background(p.roxo)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) { Text(tr("Continuar editando"), style = letra(p.sobreRoxo, 17, 700), textAlign = TextAlign.Center) }
    }
}

@Composable
private fun OutrosRascunhos(outros: Int, acoes: AcoesInicio) {
    val p = LocalPaleta.current
    Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp), contentAlignment = Alignment.CenterEnd) {
        Box(Modifier.heightIn(min = 48.dp).toque { acoes.verRascunhos() }.padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
            Text(
                if (outros == 1) tr("+1 rascunho") else tr("+{0} rascunhos", outros),
                style = letra(p.textoSuave, 14, 600),
            )
        }
    }
}

/** As ideias da semana: capa do modelo, dia, título e "Usar esta ideia". A que virou vídeo fica marcada. */
@Composable
private fun PrimeiraSemana(semana: List<DiaDaSemana>, comFrase: Boolean, acoes: AcoesInicio) {
    val p = LocalPaleta.current
    val dias = listOf(tr("Segunda"), tr("Terça"), tr("Quarta"), tr("Quinta"), tr("Sexta"), tr("Sábado"), tr("Domingo"))
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 28.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column {
            Text(tr("Ideias prontas para você gravar"), style = letra(p.texto, 18, 750, FonteSecao, 22f), modifier = Modifier.semantics { heading() })
            Text(tr("{0} de {1} feitas", semana.count { it.feito }, semana.size), style = letra(p.textoSuave, 13, 400), modifier = Modifier.padding(top = 4.dp))
        }
        semana.forEach { d ->
            val ideia = SemanaModelos.ideia(d.modelo)
            val abrir = { acoes.abrirModelo(d.modelo) }
            Row(
                Modifier
                    .fillMaxWidth()
                    .toque { abrir() }
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, p.borda, RoundedCornerShape(14.dp))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PreviaDoModelo(d.modelo, Modifier.size(width = 64.dp, height = 114.dp).clip(RoundedCornerShape(8.dp)))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(dias[d.dia], style = letra(p.roxoTexto, 12, 700))
                    Text(ideia.titulo, style = letra(if (d.feito) p.textoSuave else p.texto, 15, 650, linha = 19f), modifier = Modifier.padding(top = 3.dp))
                    // sem rascunho na frente sobra espaço para dizer o que gravar (só a primeira parte da frase)
                    if (comFrase) Text(ideia.frase.substringBefore(". ").removeSuffix(".") + ".", style = letra(p.textoSuave, 13, 400, linha = 17f), modifier = Modifier.padding(top = 4.dp))
                    if (d.feito) {
                        Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = p.roxoTexto, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tr("Feito"), style = letra(p.roxoTexto, 13, 700))
                        }
                    } else {
                        Box(
                            Modifier
                                .padding(top = 8.dp)
                                .heightIn(min = 40.dp)
                                .toque { abrir() }
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.5.dp, p.roxoTexto, RoundedCornerShape(10.dp))
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) { Text(tr("Usar esta ideia"), style = letra(p.roxoTexto, 13, 700)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmAlta(trend: TrendNoInicio?, antes: Dp, aoAbrir: () -> Unit) {
    val p = LocalPaleta.current
    Row(
        Modifier
            .padding(start = 20.dp, end = 20.dp, top = antes)
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toque { aoAbrir() }
            .semantics(mergeDescendants = true) { },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (trend == null) {
            Text(tr("Radar de trends"), style = letra(p.texto, 20, 750, FonteSecao), modifier = Modifier.weight(1f))
        } else {
            Box(Modifier.size(width = 56.dp, height = 99.dp).clip(RoundedCornerShape(10.dp)).background(FundoExemplo)) {
                trend.capa?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(tr("Em alta no {0}", trend.plataforma), style = letra(p.textoSuave, 14, 400))
                Text(trend.titulo, style = letra(p.texto, 20, 750, FonteSecao, 22f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    trend.resumo,
                    style = letra(if (p.escuro) Color(0xFFC9CDD2) else Color(0xFF3A3E43), 14, 400, linha = 19f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Icon(painterResource(R.drawable.ic_seta), contentDescription = null, tint = p.texto, modifier = Modifier.size(20.dp))
    }
}

/** Uma ferramenta do Início: a cor do cartão, o nome e o que ela faz, em poucas palavras. */
private class Ferramentinha(val kit: Kit, val cor: Color, val nome: String, val faz: String, val desenho: @Composable () -> Unit)

/** A tinta dos desenhos e dos textos em cima das cores dos cartões: dá para ler em todas, no claro e no escuro. */
private val Tinta = Color(0xFF1F2123)

/**
 * As quatro ferramentas fora do editor. Cada uma tem a sua cor e um desenho do resultado que ela dá, para a pessoa
 * entender sem precisar abrir. Em tela estreita ou com letra grande ficam uma embaixo da outra.
 */
@Composable
private fun Atalhos(antes: Dp, aoAbrir: (Kit) -> Unit) {
    val p = LocalPaleta.current
    val itens = listOf(
        Ferramentinha(Kit.Gancho, Color(0xFFFFD34E), tr("Gancho"), tr("Veja se o começo do seu vídeo prende")) { DesenhoGancho() },
        Ferramentinha(Kit.Separador, Color(0xFFAD92FF), tr("Voz e música"), tr("Tire a música e fique só com a voz")) { DesenhoVoz() },
        Ferramentinha(Kit.Conversor, Color(0xFF86E0C4), tr("Conversor"), tr("Vídeo vira MP3, GIF ou arquivo leve")) { DesenhoConversor() },
        Ferramentinha(Kit.Figurinhas, Color(0xFFFF9A7B), tr("Figurinhas"), tr("Foto e vídeo viram figurinha do WhatsApp")) { DesenhoFigurinha() },
    )
    val escala = LocalDensity.current.fontScale
    Text(
        tr("Ferramentas"),
        style = letra(p.texto, 20, 750, FonteSecao),
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = antes, bottom = 10.dp).semantics { heading() },
    )
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        val colunas = if (maxWidth / escala < 270.dp) 1 else 2
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            itens.chunked(colunas).forEach { fileira ->
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    fileira.forEach { f ->
                        Column(
                            Modifier.weight(1f).fillMaxHeight().toque { aoAbrir(f.kit) }.clip(RoundedCornerShape(18.dp)).background(f.cor)
                                .padding(horizontal = 13.dp, vertical = 12.dp).semantics(mergeDescendants = true) { role = Role.Button },
                        ) {
                            Box(Modifier.fillMaxWidth().height(38.dp).clearAndSetSemantics { }, contentAlignment = Alignment.CenterStart) { f.desenho() }
                            Spacer(Modifier.height(10.dp))
                            Text(f.nome, style = letra(Tinta, 18, 750, FonteSecao, 21f))
                            Spacer(Modifier.height(2.dp))
                            Text(f.faz, style = letra(Tinta, 13, 500, linha = 16f))
                        }
                    }
                }
            }
        }
    }
}

/** Gancho: quem assiste, segundo a segundo. Os 3 primeiros ficam em destaque. */
@Composable
private fun DesenhoGancho() {
    Canvas(Modifier.fillMaxSize()) {
        val alturas = listOf(1f, 0.93f, 0.86f, 0.55f, 0.44f, 0.37f, 0.32f, 0.29f)
        val vao = 5.dp.toPx()
        val larg = (size.width - vao * (alturas.size - 1)) / alturas.size
        alturas.forEachIndexed { i, a ->
            val alt = (size.height - 2.dp.toPx()) * a
            drawRoundRect(if (i < 3) Tinta else Tinta.copy(alpha = 0.26f), Offset(i * (larg + vao), size.height - alt), Size(larg, alt), CornerRadius(4.dp.toPx()))
        }
    }
}

/** Voz e música: a mesma onda cortada em duas, a voz de um lado e a música do outro. */
@Composable
private fun DesenhoVoz() {
    Canvas(Modifier.fillMaxSize()) {
        val alturas = listOf(0.3f, 0.62f, 0.95f, 0.5f, 0.78f, 0.36f, 0.5f, 0.9f, 0.6f, 1f, 0.42f, 0.28f)
        val passo = size.width / alturas.size
        val corte = passo * 6
        alturas.forEachIndexed { i, a ->
            val alt = size.height * a * 0.92f
            val x = passo * (i + 0.5f) + if (i < 6) -3.dp.toPx() else 3.dp.toPx()
            drawLine(if (i < 6) Tinta else Color.White, Offset(x, (size.height - alt) / 2), Offset(x, (size.height + alt) / 2), 4.5.dp.toPx(), StrokeCap.Round)
        }
        drawLine(Tinta, Offset(corte, 0f), Offset(corte, size.height), 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())))
    }
}

/** Conversor: um arquivo que vira outro. */
@Composable
private fun DesenhoConversor() {
    @Composable
    fun arquivo(nome: String, fundo: Color, cor: Color) = Box(
        Modifier.size(width = 46.dp, height = 38.dp).clip(CutCornerShape(topEnd = 10.dp)).clip(RoundedCornerShape(6.dp)).background(fundo).padding(bottom = 6.dp),
        contentAlignment = Alignment.BottomCenter,
    ) { Text(nome, style = letra(cor, 14, 800).copy(fontSize = with(LocalDensity.current) { 14.dp.toSp() }), maxLines = 1, softWrap = false) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        arquivo("MP4", Color.White, Tinta)
        Icon(painterResource(R.drawable.ic_seta), contentDescription = null, tint = Tinta, modifier = Modifier.size(20.dp))
        arquivo("MP3", Tinta, Color.White)
    }
}

/** Figurinhas: uma foto de verdade recortada em adesivo, meio torta, com a frase embaixo. */
@Composable
private fun DesenhoFigurinha() {
    Box(Modifier.size(width = 92.dp, height = 38.dp)) {
        Box(
            Modifier.align(Alignment.CenterStart).requiredSize(50.dp).graphicsLayer { rotationZ = -7f }
                .clip(RoundedCornerShape(15.dp)).background(Color.White).padding(3.dp),
        ) {
            Image(
                painterResource(R.drawable.figurinha_exemplo), contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)),
            )
        }
        Box(
            Modifier.align(Alignment.BottomEnd).graphicsLayer { rotationZ = 5f }.clip(RoundedCornerShape(9.dp)).background(Tinta).padding(horizontal = 8.dp, vertical = 4.dp),
        ) { Text(tr("Bora!"), style = letra(Color.White, 14, 800).copy(fontSize = with(LocalDensity.current) { 14.dp.toSp() }), maxLines = 1, softWrap = false) }
    }
}

// ====================================================================== tutorial

private data class Passo(val numero: String, val titulo: String, val texto: String)

private val PASSOS = listOf(
    Passo(
        "1", tr("Escolha o seu vídeo"),
        tr("Grave você falando, olhando pra câmera, de até 3 minutos. Toque em \"Escolher vídeos e fotos\" e escolha na galeria. Pode marcar vários de uma vez, com fotos também."),
    ),
    Passo(
        "2", tr("O app edita sozinho"),
        tr("Em poucos segundos sai com legenda, cortes nas pausas, zoom e animações. Quer mudar algo? É só tocar nas ferramentas embaixo."),
    ),
    Passo(
        "3", tr("Exporte e poste"),
        tr("Toque em Exportar. O vídeo vai pra sua galeria, pronto pra postar no Reels e no TikTok."),
    ),
)

/** Tutorial de 3 passos para fazer o primeiro vídeo. */
@Composable
fun TutorialPrimeiroVideo(aoFechar: () -> Unit, aoComecar: () -> Unit) {
    val p = LocalPaleta.current
    var i by rememberSaveable { mutableIntStateOf(0) }
    val ultimo = i == PASSOS.lastIndex
    Column(
        Modifier
            .fillMaxSize()
            .background(p.fundo)
            .toque { }
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 14.dp),
    ) {
        // Topo: progresso + pular
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PASSOS.indices.forEach { k ->
                    Box(
                        Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (k <= i) p.roxo else p.superficie2),
                    )
                }
            }
            Spacer(Modifier.width(16.dp))
            Text(
                tr("Pular"),
                color = p.textoSuave,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).toque { aoFechar() }.padding(8.dp),
            )
        }

        AnimatedContent(
            targetState = i,
            transitionSpec = {
                val frente = targetState > initialState
                (slideInHorizontally(tween(380, easing = FastOutSlowInEasing)) { if (frente) it / 3 else -it / 3 } + fadeIn(tween(300)))
                    .togetherWith(slideOutHorizontally(tween(300)) { if (frente) -it / 3 else it / 3 } + fadeOut(tween(200)))
            },
            modifier = Modifier.weight(1f),
            label = "passo",
        ) { k ->
            Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                // O desenho encolhe conforme o espaço que sobra: o texto nunca fica atrás do botão.
                BoxWithConstraints(
                    Modifier.weight(1f, fill = false).fillMaxWidth().heightIn(max = 300.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val escala = (maxHeight / 300.dp).coerceIn(0f, 1f)
                    if (escala > 0.25f) {
                        Box(
                            Modifier.requiredHeight(300.dp).graphicsLayer { scaleX = escala; scaleY = escala },
                            contentAlignment = Alignment.Center,
                        ) {
                            when (k) {
                                0 -> IlustraEscolher()
                                1 -> CelularDemo(Modifier.height(290.dp))
                                else -> IlustraPronto()
                            }
                        }
                    }
                }
                Column(Modifier.verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(18.dp))
                Text(
                    tr("PASSO {0} DE 3", PASSOS[k].numero),
                    color = p.roxoTexto,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    PASSOS[k].titulo,
                    color = p.texto,
                    fontSize = 30.sp,
                    lineHeight = 34.sp,
                    fontFamily = FonteTitulo,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.6).sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    PASSOS[k].texto,
                    color = p.textoSuave,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
                Spacer(Modifier.height(16.dp))
                }
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .height(58.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(p.roxo)
                .toque { if (ultimo) aoComecar() else i++ },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (ultimo) tr("Fazer meu primeiro vídeo") else tr("Próximo"),
                color = p.sobreRoxo,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }
        if (i > 0) {
            Text(
                tr("Voltar"),
                color = p.textoSuave,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .toque { i-- }
                    .padding(10.dp),
            )
        } else {
            Spacer(Modifier.height(44.dp))
        }
    }
}

/** Passo 1: a galeria com um vídeo sendo escolhido. */
@Composable
private fun IlustraEscolher() {
    val p = LocalPaleta.current
    val t = rememberInfiniteTransition(label = "escolher")
    val pulso by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart), label = "pulso")
    Box(
        Modifier
            .height(290.dp)
            .aspectRatio(9f / 16f)
            .clip(RoundedCornerShape(26.dp))
            .background(p.superficie)
            .border(1.5.dp, p.borda, RoundedCornerShape(26.dp))
            .padding(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(tr("Galeria"), color = p.texto, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 4.dp))
            repeat(4) { linha ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(3) { col ->
                        val escolhido = linha == 1 && col == 1
                        Box(
                            Modifier
                                .weight(1f)
                                .aspectRatio(0.8f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (escolhido) p.roxo else p.superficie2)
                                .graphicsLayer {
                                    if (escolhido) {
                                        val s = 1f + 0.08f * kotlin.math.sin(pulso * 2f * Math.PI.toFloat())
                                        scaleX = s; scaleY = s
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (escolhido) Icon(Icons.Outlined.VideoLibrary, contentDescription = null, tint = p.sobreRoxo, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
        // dedinho tocando
        Box(
            Modifier
                .align(Alignment.Center)
                .padding(start = 34.dp, top = 30.dp)
                .size(30.dp)
                .graphicsLayer {
                    val s = 1f + 0.5f * pulso
                    scaleX = s; scaleY = s
                    alpha = 1f - pulso
                }
                .clip(CircleShape)
                .background(p.roxoTexto.copy(alpha = 0.5f)),
        )
    }
}

/** Passo 3: vídeo pronto e salvo. */
@Composable
private fun IlustraPronto() {
    val p = LocalPaleta.current
    val t = rememberInfiniteTransition(label = "pronto")
    val sobe by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "sobe")
    Box(contentAlignment = Alignment.Center) {
        CelularDemo(Modifier.height(290.dp), frases = listOf(tr("PRONTO PRA"), "POSTAR"))
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 26.dp)
                .graphicsLayer { translationY = -10f * sobe }
                .clip(RoundedCornerShape(50))
                .background(p.destaque)
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = p.sobreDestaque, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(tr("Salvo na galeria"), color = p.sobreDestaque, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
        }
        Icon(
            Icons.Outlined.AutoAwesome,
            contentDescription = null,
            tint = p.destaque,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 6.dp)
                .size(28.dp)
                .graphicsLayer { rotationZ = 20f * sobe },
        )
    }
}
