package ai.editando.app.ui

import androidx.compose.animation.core.animateFloatAsState
import android.os.SystemClock
import ai.editando.app.tr
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.SdStorage
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp

/*
 * As telas do fim da edição: escolher como exportar, exportando, sem espaço e não deu certo.
 * Só recebem dados e avisam o que foi tocado (a Vitrine abre todas com dados de exemplo).
 * São sempre escuras, para o vídeo aparecer.
 */

/** Molde das telas de edição: barra de cima, miolo e botões presos embaixo. */
@Composable
internal fun MoldeEdicao(
    titulo: String,
    aoVoltar: (() -> Unit)?,
    acao: (@Composable () -> Unit)? = null,
    rodape: @Composable ColumnScope.() -> Unit = {},
    miolo: @Composable BoxScope.() -> Unit,
) = ComPaleta(PaletaEdicao) {
    val p = LocalPaleta.current
    BarrasClaras()
    Column(
        Modifier.fillMaxSize().background(p.fundo).statusBarsPadding().navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (aoVoltar != null) IconButton(onClick = aoVoltar) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, tr("Voltar"), tint = p.texto) }
            else Spacer(Modifier.width(48.dp))
            Text(
                titulo, color = p.texto, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
            )
            if (acao != null) Box(Modifier.padding(start = 8.dp, end = 8.dp)) { acao() } else Spacer(Modifier.width(48.dp))
        }
        Box(Modifier.weight(1f).widthIn(max = 640.dp).fillMaxWidth(), content = miolo)
        Column(Modifier.widthIn(max = 460.dp).fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 16.dp), content = rodape)
    }
}

/** A ação principal da tela. */
@Composable
internal fun BotaoLilas(texto: String, modifier: Modifier = Modifier, aoClicar: () -> Unit) = BotaoEdicao(texto, LilasMarca, Color(0xFF1F2123), null, modifier.heightIn(min = 56.dp), aoClicar = aoClicar)

/** A segunda ação: só contorno. */
@Composable
internal fun BotaoContorno(texto: String, modifier: Modifier = Modifier, aoClicar: () -> Unit) = BotaoEdicao(texto, Color.Transparent, Color.White, Color(0xFF6B7078), modifier.heightIn(min = 52.dp), aoClicar = aoClicar)

@Composable
internal fun BotaoEdicao(
    texto: String, fundo: Color, cor: Color, contorno: Color?, modifier: Modifier,
    /** Falso: o botão fica do tamanho do nome, numa linha só (o da barra de cima). */
    encher: Boolean = true,
    aoClicar: () -> Unit,
) {
    val forma = RoundedCornerShape(14.dp)
    Box(
        modifier.then(if (encher) Modifier.fillMaxWidth() else Modifier).clip(forma).background(fundo)
            .then(if (contorno == null) Modifier else Modifier.border(2.dp, contorno, forma))
            .clickable(role = Role.Button, onClick = aoClicar).padding(horizontal = if (encher) 12.dp else 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(texto, color = cor, fontSize = 17.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = if (encher) Int.MAX_VALUE else 1, softWrap = encher) }
}

/** A capa do vídeo, inteira e na proporção dela (nunca esticada). */
@Composable
internal fun CapaDoVideo(capa: Bitmap?, alturaDaTela: Float) {
    val altura = (LocalConfiguration.current.screenHeightDp * alturaDaTela).coerceIn(100f, 320f).dp
    Box(Modifier.fillMaxWidth().height(altura).padding(horizontal = 20.dp), contentAlignment = Alignment.Center) {
        if (capa != null) Image(capa.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.clip(RoundedCornerShape(6.dp)))
    }
}

// ------------------------------------------------------------------ escolher como exportar

@Composable
fun TelaExportar(
    capa: Bitmap?,
    resolucao: String,
    fps: String,
    qualidade: String,
    naGaleria: Boolean,
    aoResolucao: (String) -> Unit,
    aoFps: (String) -> Unit,
    aoQualidade: (String) -> Unit,
    aoExportar: () -> Unit,
    aoVoltar: () -> Unit,
) {
    BackHandler(onBack = aoVoltar)
    // em tela baixa a capa e os respiros encolhem, para as três escolhas aparecerem
    val baixa = LocalConfiguration.current.screenHeightDp < 700
    val respiro = if (baixa) 8.dp else 16.dp
    MoldeEdicao(
        tr("Exportar"), aoVoltar,
        rodape = {
            Text(
                if (naGaleria) tr("Quando terminar, ele fica salvo na sua galeria.") else tr("Quando terminar, ele fica salvo em Meus vídeos, no app."),
                color = Color(0xFFC9CDD2), fontSize = 14.sp, lineHeight = 19.sp, modifier = Modifier.padding(top = 10.dp, bottom = 12.dp),
            )
            BotaoLilas(tr("Exportar vídeo"), aoClicar = aoExportar)
        },
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            CapaDoVideo(capa, if (baixa) 0.16f else 0.28f)
            Escolha(tr("Tamanho da imagem"), listOf("720" to "720p", "1080" to "1080p", "1440" to "2K"), resolucao, respiro, aoResolucao)
            Escolha(tr("Até {0} quadros por segundo", fps), listOf("24" to "24", "30" to "30", "60" to "60"), fps, respiro, aoFps)
            Escolha(tr("Qualidade"), listOf("leve" to tr("Leve"), "normal" to tr("Normal"), "alta" to tr("Alta")), qualidade, respiro, aoQualidade)
        }
    }
}

@Composable
private fun Escolha(nome: String, opcoes: List<Pair<String, String>>, atual: String, respiro: Dp, aoMudar: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = respiro)) {
        Text(nome, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        // o branco desliza até a opção escolhida, em vez de pular
        val escolhida = opcoes.indexOfFirst { it.first == atual }.coerceAtLeast(0)
        val posicao by animateFloatAsState(escolhida.toFloat(), tween(220), label = "escolha")
        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF45494F))
                .drawBehind {
                    val largura = size.width / opcoes.size
                    val folga = 3.dp.toPx()
                    drawRoundRect(
                        Color.White, Offset(posicao * largura + folga, folga),
                        Size(largura - 2 * folga, size.height - 2 * folga), CornerRadius(10.dp.toPx()),
                    )
                },
        ) {
            opcoes.forEach { (valor, rotulo) ->
                val ativo = valor == atual
                Box(
                    Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(10.dp))
                        .selectable(selected = ativo, role = Role.RadioButton) { aoMudar(valor) },
                    contentAlignment = Alignment.Center,
                ) { Text(rotulo, color = if (ativo) Color(0xFF1F2123) else Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

// ------------------------------------------------------------------ exportando

/** [progresso] nulo = esta parte não tem como ser medida (mostra só que está andando). */
@Composable
fun TelaExportando(
    capa: Bitmap?, etapa: String, progresso: Float?, detalhe: String, aoCancelar: () -> Unit,
    /** O modelo pronto não recomeça sozinho, então o aviso dele é outro. */
    aviso: String = tr("Deixe o app aberto até terminar. Se a tela apagar ou você sair, a exportação pode recomeçar."),
) {
    // o Voltar não cancela sem querer: só o botão Cancelar
    BackHandler { }
    val falta = tempoQueFalta(etapa, progresso)
    MoldeEdicao(
        tr("Seu vídeo"), null,
        rodape = {
            Text(
                aviso,
                color = Color(0xFFC9CDD2), fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 10.dp, bottom = 12.dp),
            )
            BotaoContorno(tr("Cancelar"), aoClicar = aoCancelar)
        },
    ) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.Center) {
            CapaDoVideo(capa, if (LocalConfiguration.current.screenHeightDp < 700) 0.2f else 0.3f)
            Andamento(progresso, tr("Exportando o seu vídeo"))
            Column(Modifier.padding(horizontal = 20.dp)) {
                if (falta != null) Text(falta, color = Color(0xFFC9CDD2), fontSize = 16.sp, lineHeight = 22.sp, modifier = Modifier.padding(top = 4.dp))
                // a etapa principal já está no título: só aparece quando é outra coisa (baixando a música, salvando...)
                if (etapa != tr("Exportando o vídeo")) Text(etapa, color = Color.White, fontSize = 17.sp, lineHeight = 23.sp, modifier = Modifier.padding(top = 14.dp))
                if (detalhe.isNotEmpty()) Text(detalhe, color = Color(0xFFC9CDD2), fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 10.dp, bottom = 12.dp))
            }
        }
    }
}

/**
 * Quanto falta, medido pela velocidade desta etapa. Só aparece depois de alguns segundos andando,
 * para não mostrar um chute. Recomeça quando a etapa muda ou o número volta.
 */
@Composable
private fun tempoQueFalta(etapa: String, progresso: Float?): String? {
    val inicio = remember(etapa) { longArrayOf(0L) }
    val base = remember(etapa) { floatArrayOf(0f) }
    if (progresso == null) return null
    val agora = SystemClock.elapsedRealtime()
    if (inicio[0] == 0L || progresso < base[0]) {
        inicio[0] = agora
        base[0] = progresso
    }
    val passou = agora - inicio[0]
    val andou = progresso - base[0]
    if (passou < 5_000 || andou < 0.08f || progresso >= 0.99f) return null
    val segundos = (passou / andou * (1f - progresso) / 1000f).toInt()
    return if (segundos < 60) tr("falta menos de 1 min") else tr("faltam uns {0} min", (segundos + 30) / 60)
}

/** O número grande, o título e a barra. */
@Composable
internal fun Andamento(progresso: Float?, titulo: String) {
    // o número e a barra sobem de forma contínua, sem pular
    val suave by animateFloatAsState(progresso ?: 0f, tween(400), label = "andamento")
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
        if (progresso != null) Text(
            "${(suave * 100).toInt().coerceIn(0, 100)}%", color = Color.White, fontSize = 72.sp, lineHeight = 72.sp,
            fontFamily = FonteTitulo, fontWeight = FontWeight.ExtraBold,
        )
        Text(titulo, color = Color.White, fontSize = 28.sp, lineHeight = 31.sp, fontFamily = FonteTitulo, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
        val barra = Modifier.fillMaxWidth().padding(top = 14.dp).height(6.dp)
        if (progresso != null) LinearProgressIndicator(progress = { suave }, color = LilasMarca, trackColor = Color(0xFF45494F), gapSize = 0.dp, drawStopIndicator = {}, modifier = barra)
        else BarraAndando(barra)
    }
}

/** Barra sem número: um pedaço que vai e volta, sempre à vista (mesmo com as animações do Android desligadas). */
@Composable
private fun BarraAndando(modifier: Modifier) {
    val lugar = rememberInfiniteTransition(label = "andando").animateFloat(0f, 1f, infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "lugar")
    Box(
        modifier.clip(CircleShape).background(Color(0xFF45494F))
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate }
            .drawBehind {
                val pedaco = size.width * 0.35f
                drawRoundRect(LilasMarca, Offset((size.width - pedaco) * lugar.value, 0f), Size(pedaco, size.height), CornerRadius(size.height / 2))
            },
    )
}

// ------------------------------------------------------------------ sem espaço e erro

/** Ícone, título e explicação no meio da tela. */
@Composable
private fun Recado(icone: ImageVector, titulo: String, textos: List<String>) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp), verticalArrangement = Arrangement.Center) {
        Spacer(Modifier.height(16.dp))
        Icon(icone, contentDescription = null, tint = LilasMarca, modifier = Modifier.size(48.dp))
        Text(titulo, color = Color.White, fontSize = 30.sp, lineHeight = 33.sp, fontFamily = FonteTitulo, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 20.dp))
        textos.forEach { Text(it, color = Color(0xFFC9CDD2), fontSize = 17.sp, lineHeight = 24.sp, modifier = Modifier.padding(top = 14.dp)) }
        Spacer(Modifier.height(16.dp))
    }
}

/** [precisa] e [tem] já vêm escritos, como "420 MB". */
@Composable
fun TelaSemEspaco(precisa: String, tem: String, aoLiberar: () -> Unit, aoTentar: () -> Unit, aoFechar: () -> Unit) {
    BackHandler(onBack = aoFechar)
    MoldeEdicao(
        tr("Seu vídeo"), aoFechar,
        rodape = {
            BotaoLilas(tr("Liberar espaço"), aoClicar = aoLiberar)
            BotaoContorno(tr("Tentar mesmo assim"), Modifier.padding(top = 10.dp), aoTentar)
        },
    ) {
        Recado(
            Icons.Outlined.SdStorage, tr("Seu celular está sem espaço"),
            listOf(
                tr("Este vídeo precisa de cerca de {0} livres, e o seu celular só tem {1}.", precisa, tem),
                tr("Apague vídeos, fotos ou aplicativos que você não usa e toque em Exportar de novo. Sua edição continua aqui."),
            ),
        )
    }
}

/** [aoWhatsApp] e [aoEmail] nulos quando não há relatório para mandar. */
@Composable
fun TelaNaoExportou(motivo: String, aoTentar: () -> Unit, aoWhatsApp: (() -> Unit)?, aoEmail: (() -> Unit)?, aoFechar: () -> Unit) {
    BackHandler(onBack = aoFechar)
    var mandando by remember { mutableStateOf(false) }
    MoldeEdicao(
        tr("Seu vídeo"), aoFechar,
        rodape = {
            BotaoLilas(tr("Tentar de novo"), aoClicar = aoTentar)
            if (aoWhatsApp != null && aoEmail != null) {
                if (!mandando) BotaoContorno(tr("Mandar relatório"), Modifier.padding(top = 10.dp)) { mandando = true }
                else Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BotaoContorno("WhatsApp", Modifier.weight(1f), aoWhatsApp)
                    BotaoContorno(tr("E-mail"), Modifier.weight(1f), aoEmail)
                }
            }
        },
    ) {
        Recado(
            Icons.Outlined.ErrorOutline, tr("Não deu para exportar"),
            listOfNotNull(
                tr("Tente de novo. Sua edição continua guardada."),
                motivo.takeIf { it.isNotBlank() }?.let { tr("Motivo: ") + it },
                if (aoWhatsApp == null) null else tr("Se continuar, mande o relatório para o suporte: ele mostra o que aconteceu, sem o seu vídeo."),
            ),
        )
    }
}
