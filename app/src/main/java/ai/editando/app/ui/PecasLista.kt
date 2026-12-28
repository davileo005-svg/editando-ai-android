package ai.editando.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Peças de Meus vídeos, Conta e Ajustes: a folha que sobe de baixo, os botões dela e a linha que leva a algum lugar.
 */

/** Folha que sobe de baixo, por cima de tudo. O toque fora e o Voltar do celular fecham (se [podeFechar]). */
@Composable
internal fun Folha(titulo: String, aoFechar: () -> Unit, podeFechar: Boolean = true, conteudo: @Composable ColumnScope.() -> Unit) {
    TelaPorCima {
        val p = LocalPaleta.current
        val fechar by rememberUpdatedState { if (podeFechar) aoFechar() }
        BackHandler { fechar() }
        Box(
            Modifier.fillMaxSize().background(Color(0xFF17181A).copy(alpha = 0.62f))
                .pointerInput(Unit) { detectTapGestures { fechar() } }
                .statusBarsPadding(),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                    .background(p.fundo)
                    // o toque dentro da folha não fecha
                    .pointerInput(Unit) { detectTapGestures { } }
                    .navigationBarsPadding()
                    .imePadding()
                    .semantics { paneTitle = titulo }
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 18.dp),
            ) {
                Text(
                    titulo, color = p.texto, fontSize = 24.sp, lineHeight = 28.sp, fontFamily = FonteSecao, fontWeight = FontWeight(750),
                    modifier = Modifier.padding(bottom = 10.dp).semantics { heading() },
                )
                conteudo()
            }
        }
    }
}

/** A ação principal: escura no tema claro, lilás no escuro. */
@Composable
internal fun BotaoDestaque(texto: String, modifier: Modifier = Modifier, habilitado: Boolean = true, fundo: Color? = null, aoClicar: () -> Unit) {
    val p = LocalPaleta.current
    val cor = fundo ?: if (p.escuro) p.roxo else p.texto
    val tinta = if (fundo != null) p.fundo else if (p.escuro) p.sobreRoxo else p.fundo
    BotaoCheio(texto, modifier, cor, tinta, habilitado, aoClicar)
}

/** A segunda ação: cheia e discreta. */
@Composable
internal fun BotaoSuave(texto: String, modifier: Modifier = Modifier, habilitado: Boolean = true, aoClicar: () -> Unit) {
    val p = LocalPaleta.current
    BotaoCheio(texto, modifier, p.superficie, p.texto, habilitado, aoClicar)
}

@Composable
private fun BotaoCheio(texto: String, modifier: Modifier, fundo: Color, tinta: Color, habilitado: Boolean, aoClicar: () -> Unit) {
    Box(
        modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(14.dp)).background(fundo)
            .clickable(enabled = habilitado, role = Role.Button, onClick = aoClicar)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) { Text(texto, color = tinta, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) }
}

/** Uma linha que leva a algum lugar: nome, o valor de agora do lado e a seta. */
@Composable
internal fun LinhaIr(
    titulo: String,
    valor: String? = null,
    detalhe: String? = null,
    divisor: Boolean = false,
    seta: ImageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
    aoClicar: () -> Unit,
) {
    val p = LocalPaleta.current
    Column {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 54.dp).clickable(role = Role.Button, onClick = aoClicar).padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text(titulo, color = p.texto, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold)
                if (detalhe != null) Text(detalhe, color = p.textoSuave, fontSize = 14.sp, lineHeight = 19.sp)
            }
            if (valor != null) Text(
                valor, color = p.textoSuave, fontSize = 16.sp, lineHeight = 21.sp, textAlign = TextAlign.End,
                modifier = Modifier.widthIn(max = 150.dp).padding(end = 4.dp),
            )
            Icon(seta, contentDescription = null, tint = p.textoSuave, modifier = Modifier.size(22.dp))
        }
        if (divisor) Linha()
    }
}
