package ai.editando.app.ui

import ai.editando.app.tr
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

/*
 * Peças das telas das ferramentas (Radar, Gancho, Separador, Conversor e Figurinhas):
 * voltar em cima, título grande, miolo que rola e a ação principal presa embaixo.
 */

/** Texto e ícones em cima das faixas lilás (iguais no claro e no escuro). */
internal val TintaNoLilas = Color(0xFF1F2123)

/**
 * [titulo] é o título grande, que rola junto com o miolo; [tituloBarra] fica ao lado do voltar.
 * [topoLilas] pinta a barra de cima de lilás (a tela continua a faixa no começo do miolo).
 * [rolar] falso = o miolo cuida sozinho da rolagem (lista).
 * [tituloUmaLinha] encolhe o título para não quebrar (tela baixa) e [avisoRolagem] escreve que há mais opções abaixo.
 */
@Composable
internal fun MoldeFerramenta(
    aoVoltar: () -> Unit,
    titulo: String? = null,
    tituloBarra: String? = null,
    topoLilas: Boolean = false,
    rolar: Boolean = true,
    rolagem: ScrollState = rememberScrollState(),
    tituloUmaLinha: Boolean = false,
    avisoRolagem: Boolean = false,
    rodape: (@Composable ColumnScope.() -> Unit)? = null,
    miolo: @Composable ColumnScope.() -> Unit,
) {
    val p = LocalPaleta.current
    BackHandler(onBack = aoVoltar)
    if (topoLilas) IconesEscurosNoTopo()
    Column(
        Modifier.fillMaxSize().background(p.fundo).navigationBarsPadding().imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.fillMaxWidth().background(if (topoLilas) LilasMarca else p.fundo).statusBarsPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            val cor = if (topoLilas) TintaNoLilas else p.texto
            Row(Modifier.widthIn(max = 460.dp).fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = aoVoltar) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, tr("Voltar"), tint = cor) }
                if (tituloBarra != null) Text(
                    tituloBarra, color = cor, fontSize = 30.sp, lineHeight = 32.sp, fontFamily = FonteTitulo, fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(start = 4.dp).semantics { heading() },
                )
            }
        }
        val meio = Modifier.weight(1f).widthIn(max = 460.dp).fillMaxWidth()
        Column(if (rolar) meio.verticalScroll(rolagem) else meio) {
            if (titulo != null) TituloGrande(titulo, tituloUmaLinha)
            miolo()
        }
        // com mais coisa para rolar, um fio separa o miolo da ação presa embaixo
        if (rodape != null && rolar && rolagem.canScrollForward) Linha()
        // o lugar do aviso fica guardado enquanto a tela rola, para o miolo não pular quando chega no fim
        if (avisoRolagem && rodape != null && rolagem.maxValue > 0 && rolagem.maxValue != Int.MAX_VALUE) Row(
            Modifier.fillMaxWidth().padding(top = 4.dp).alpha(if (rolagem.canScrollForward) 1f else 0f),
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(tr("Role para ver mais"), color = p.texto, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold)
            Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null, tint = p.texto, modifier = Modifier.size(18.dp))
        }
        if (rodape != null) Column(
            Modifier.widthIn(max = 460.dp).fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 16.dp),
            content = rodape,
        )
    }
}

@Composable
internal fun TituloGrande(texto: String, umaLinha: Boolean = false) {
    val letra = LocalDensity.current.fontScale
    // numa linha só: a letra diminui até caber; abaixo de 24 é melhor quebrar do que ficar miúdo
    var tamanho by remember(texto, letra, umaLinha) { mutableStateOf(if (umaLinha) 32f else 42f) }
    val encolhe = umaLinha && tamanho > 24f
    Text(
        texto, color = LocalPaleta.current.texto, fontSize = tamanho.sp, lineHeight = (tamanho + if (umaLinha) 2f else 1f).sp,
        fontFamily = FonteTitulo, fontWeight = FontWeight.ExtraBold, maxLines = if (encolhe) 1 else Int.MAX_VALUE, softWrap = !encolhe,
        onTextLayout = { if (encolhe && it.hasVisualOverflow) tamanho -= 1f },
        letterSpacing = (-0.4).sp, modifier = Modifier.padding(horizontal = 20.dp).semantics { heading() },
    )
}

/** Ícones escuros na barra do celular, porque o topo é lilás mesmo no tema escuro. */
@Composable
internal fun IconesEscurosNoTopo() {
    val view = LocalView.current
    val controle = view.context.atividadeDaTela()?.window?.let { WindowCompat.getInsetsController(it, view) }
    DisposableEffect(view) {
        val antes = controle?.isAppearanceLightStatusBars ?: false
        onDispose { controle?.isAppearanceLightStatusBars = antes }
    }
    SideEffect { controle?.isAppearanceLightStatusBars = true }
}

private fun android.content.Context.atividadeDaTela(): android.app.Activity? {
    var c: android.content.Context? = this
    while (c is android.content.ContextWrapper) {
        if (c is android.app.Activity) return c
        c = c.baseContext
    }
    return null
}

/** A ação principal: escura no tema claro, clara no escuro. */
@Composable
internal fun BotaoAcao(texto: String, modifier: Modifier = Modifier, habilitado: Boolean = true, aoClicar: () -> Unit) {
    val p = LocalPaleta.current
    Box(
        modifier.fillMaxWidth().heightIn(min = 58.dp).clip(RoundedCornerShape(14.dp))
            .background(if (habilitado) p.texto else p.superficie)
            .clickable(enabled = habilitado, role = Role.Button, onClick = aoClicar)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(texto, color = if (habilitado) p.fundo else p.textoSuave, fontSize = 18.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}

/** A segunda ação: só contorno. [cor] muda para os botões em cima do lilás. */
@Composable
internal fun BotaoSegundo(texto: String, modifier: Modifier = Modifier, cor: Color = LocalPaleta.current.texto, aoClicar: () -> Unit) {
    val forma = RoundedCornerShape(14.dp)
    Box(
        modifier.fillMaxWidth().heightIn(min = 52.dp).clip(forma).border(2.dp, cor, forma)
            .clickable(role = Role.Button, onClick = aoClicar).padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) { Text(texto, color = cor, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) }
}

/** Ação pequena escrita e sublinhada (Trocar, Copiar...). */
@Composable
internal fun LinkSublinhado(texto: String, modifier: Modifier = Modifier, cor: Color = LocalPaleta.current.texto, aoClicar: () -> Unit) {
    Box(
        modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClick = aoClicar).padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) { Text(texto, color = cor, fontSize = 15.sp, fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline) }
}

/** Uma escolha de uma lista: bolinha, nome e para que serve. */
@Composable
internal fun EscolhaRadio(nome: String, para: String, ativo: Boolean, habilitado: Boolean = true, aoClicar: () -> Unit) {
    val p = LocalPaleta.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = 58.dp).selectable(selected = ativo, enabled = habilitado, role = Role.RadioButton, onClick = aoClicar)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(26.dp).border(if (ativo) 8.dp else 2.dp, if (habilitado) p.texto else p.textoSuave, CircleShape))
        Column(Modifier.weight(1f)) {
            Text(nome, color = if (habilitado) p.texto else p.textoSuave, fontSize = 17.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold)
            Text(para, color = p.textoSuave, fontSize = 14.sp, lineHeight = 18.sp)
        }
    }
}

/** Título de uma parte da tela. */
@Composable
internal fun TituloParte(texto: String, modifier: Modifier = Modifier) {
    Text(
        texto, color = LocalPaleta.current.texto, fontSize = 22.sp, lineHeight = 26.sp, fontFamily = FonteSecao, fontWeight = FontWeight(750),
        modifier = modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 8.dp).semantics { heading() },
    )
}

/** Explicação em letra menor, na margem da tela. */
@Composable
internal fun Nota(texto: String, modifier: Modifier = Modifier) {
    Text(texto, color = LocalPaleta.current.textoSuave, fontSize = 14.sp, lineHeight = 19.sp, modifier = modifier.padding(horizontal = 20.dp))
}

@Composable
internal fun Linha(modifier: Modifier = Modifier) = HorizontalDivider(modifier.height(1.dp), thickness = 1.dp, color = LocalPaleta.current.borda)

/** O arquivo escolhido: miniatura, nome, um detalhe e "Trocar". */
@Composable
internal fun LinhaArquivo(nome: String, detalhe: String, miniatura: Bitmap?, aoTrocar: (() -> Unit)?, baixa: Boolean = false) {
    val p = LocalPaleta.current
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = if (baixa) 6.dp else 14.dp, bottom = if (baixa) 6.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (miniatura != null) Image(
            miniatura.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop,
            modifier = Modifier.width(52.dp).height(66.dp).clip(RoundedCornerShape(4.dp)),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(nome, color = p.texto, fontSize = 17.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, maxLines = if (baixa) 1 else 2, overflow = TextOverflow.Ellipsis)
            Text(detalhe, color = p.textoSuave, fontSize = 14.sp, lineHeight = 18.sp)
        }
        if (aoTrocar != null) LinkSublinhado(tr("Trocar"), aoClicar = aoTrocar)
    }
}

/** A primeira imagem de um vídeo, com no máximo [largura] de largura. Nulo se não deu para ler. Fora da tela principal. */
internal fun miniaturaDoVideo(ctx: android.content.Context, uri: android.net.Uri, largura: Int): Bitmap? {
    val r = MediaMetadataRetriever()
    return try {
        r.setDataSource(ctx, uri)
        r.getFrameAtTime(500_000)?.let {
            if (it.width <= largura) it
            else Bitmap.createScaledBitmap(it, largura, (it.height.toLong() * largura / it.width).toInt().coerceAtLeast(1), true)
                .also { menor -> if (menor !== it) it.recycle() }
        }
    } catch (e: Exception) {
        Log.w("Ferramentas", "não li a imagem do vídeo", e)
        null
    } finally {
        r.release()
    }
}
