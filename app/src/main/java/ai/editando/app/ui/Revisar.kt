package ai.editando.app.ui

import ai.editando.app.tr

import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.Numbers
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShortText
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.editando.app.Whisper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * "Arrumar a edição": depois que o app editou, a pessoa corrige o que não gostou
 * sem precisar reconhecer a fala de novo.
 *  - Legenda: toca na palavra errada e corrige (pode corrigir em todo o vídeo de uma vez).
 *  - Animações: liga e desliga cada motion graphic da fala.
 */
@Composable
fun RevisarEdicao(projeto: Projeto, video: String, aoFechar: () -> Unit) {
    val p = LocalPaleta.current
    BackHandler { aoFechar() }

    Column(
        Modifier
            .fillMaxSize()
            .background(p.fundo)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = aoFechar) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = tr("Voltar"), tint = p.texto)
            }
            Text(
                tr("Arrumar a legenda"),
                color = p.texto,
                fontSize = 18.sp,
                fontFamily = FonteTitulo,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Text(
                tr("Pronto"),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                modifier = Modifier
                    .padding(end = 10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(p.roxo)
                    .toque { aoFechar() }
                    .padding(horizontal = 18.dp, vertical = 9.dp),
            )
        }

        Box(Modifier.weight(1f)) {
            AbaLegenda(projeto)
        }
    }
}

private fun tempo(s: Double): String {
    val t = s.coerceAtLeast(0.0).toInt()
    return "%d:%02d".format(t / 60, t % 60)
}

/** Junta as palavras em linhas curtas (até o ponto final ou 8 palavras) para ficar fácil de achar. */
private fun linhas(palavras: List<Whisper.Palavra>, quais: List<Int> = palavras.indices.toList()): List<List<Int>> {
    val out = mutableListOf<MutableList<Int>>()
    var atual = mutableListOf<Int>()
    for (i in quais) {
        atual += i
        val t = palavras[i].texto.trimEnd()
        val fim = t.endsWith(".") || t.endsWith("?") || t.endsWith("!")
        val pausa = i + 1 < palavras.size && palavras[i + 1].inicio - palavras[i].fim > 0.7
        if (fim || pausa || atual.size >= 8) {
            out += atual
            atual = mutableListOf()
        }
    }
    if (atual.isNotEmpty()) out += atual
    return out
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AbaLegenda(projeto: Projeto) {
    val p = LocalPaleta.current
    val palavras = projeto.palavras ?: emptyList()
    var editando by remember { mutableIntStateOf(-1) }
    // com vários vídeos, as palavras vêm separadas por vídeo, na ordem em que eles aparecem
    val partes = remember(palavras, projeto.midias) {
        if (projeto.midias.isEmpty()) listOf(null to linhas(palavras))
        else projeto.midias.mapIndexedNotNull { n, m ->
            if (m.foto) null
            else (n to m) to linhas(palavras, palavras.indices.filter { (palavras[it].inicio + palavras[it].fim) / 2 in (m.offset + m.inicio)..(m.offset + m.fim) })
        }
    }

    if (palavras.isEmpty() && projeto.midias.isEmpty()) {
        Text(
            tr("Ainda não tem legenda para arrumar. Toque em \"Ver prévia com legendas\" ou exporte o vídeo primeiro."),
            color = p.textoSuave,
            fontSize = 15.sp,
            modifier = Modifier.padding(24.dp),
        )
        return
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(
                tr("Toque na palavra que saiu errada para corrigir."),
                color = p.textoSuave,
                fontSize = 14.sp,
                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
            )
        }
        partes.forEach { (qual, grupos) ->
        if (qual != null) item {
            Text(tr("Vídeo {0}", qual.first + 1), color = p.texto, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp, top = 8.dp))
            if (grupos.isEmpty()) AvisoSemFala(projeto, qual.second)
        }
        items(grupos) { linha ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(p.superficie)
                    .border(1.dp, p.borda, RoundedCornerShape(16.dp))
                    .padding(12.dp),
            ) {
                Text(tempo(palavras[linha.first()].inicio - (qual?.second?.offset ?: 0.0)), color = p.textoSuave, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    linha.forEach { i ->
                        Text(
                            palavras[i].texto.trim(),
                            color = p.texto,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(p.superficie2)
                                .toque { editando = i }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
        }
    }

    if (editando in palavras.indices) {
        val original = palavras[editando].texto.trim()
        var texto by remember(editando) { mutableStateOf(original) }
        val limpaOriginal = original.lowercase().trim(',', '.', '!', '?', ';', ':')
        val repeticoes = remember(editando, palavras) {
            palavras.count { it.texto.trim().lowercase().trim(',', '.', '!', '?', ';', ':') == limpaOriginal }
        }
        var todas by remember(editando) { mutableStateOf(repeticoes > 1) }
        AlertDialog(
            onDismissRequest = { editando = -1 },
            title = { Text(tr("Corrigir palavra")) },
            text = {
                Column {
                    OutlinedTextField(
                        value = texto,
                        onValueChange = { texto = it.replace("\n", "") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (repeticoes > 1) {
                        Row(
                            Modifier.padding(top = 10.dp).clip(RoundedCornerShape(10.dp)).toque { todas = !todas },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = todas,
                                onCheckedChange = { todas = it },
                                colors = CheckboxDefaults.colors(checkedColor = p.roxo),
                            )
                            Text(tr("Corrigir as {0} vezes que aparece", repeticoes), color = p.texto, fontSize = 14.sp)
                        }
                    }
                    Text(
                        tr("Dica: dá para escrever mais de uma palavra, por exemplo um nome com sobrenome."),
                        color = p.textoSuave,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val novo = texto.trim()
                    if (novo.isNotEmpty() && novo != original) {
                        val alvo = editando
                        projeto.palavras = palavras.mapIndexed { i, w ->
                            val igual = w.texto.trim().lowercase().trim(',', '.', '!', '?', ';', ':') == limpaOriginal
                            if (i == alvo || (todas && igual)) {
                                // mantém a pontuação que vinha grudada na palavra
                                val fimPont = w.texto.trim().takeLastWhile { it in ",.!?;:" }
                                w.copy(texto = " " + novo.trimEnd(',', '.', '!', '?', ';', ':') + fimPont)
                            } else w
                        }
                    }
                    editando = -1
                }) { Text(tr("Salvar"), color = p.roxoTexto, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { editando = -1 }) { Text(tr("Cancelar"), color = p.textoSuave) }
            },
            containerColor = p.superficie,
            titleContentColor = p.texto,
        )
    }
}

private fun descricao(c: Cena): Pair<ImageVector, String> = when (c.tipo) {
    "numero" -> Icons.Outlined.Numbers to tr("Número subindo: {0} {1} {2}", c.prefixo, if (c.valor == Math.floor(c.valor)) c.valor.toLong() else c.valor, c.sufixo).replace("  ", " ").trim()
    "comparacao" -> Icons.Outlined.CompareArrows to tr("Cartões {0} / {1}", c.esquerda, c.direita)
    "dinheiro" -> Icons.Outlined.AttachMoney to tr("Dinheiro voando: {0}", c.rotulo)
    "processo" -> Icons.Outlined.Settings to tr("Engrenagens: {0}", c.rotulo)
    "icone" -> Icons.Outlined.AutoAwesome to tr("Ícone: {0}", c.rotulo)
    "impacto" -> Icons.Outlined.Bolt to tr("Frase de impacto: ") + c.palavras.joinToString(" ") { it.texto.trim() }
    else -> Icons.Outlined.ShortText to tr("Tela de frase: ") + c.palavras.joinToString(" ") { it.texto.trim() }
}

@Composable
private fun AbaAnimacoes(projeto: Projeto, video: String) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    val palavras = projeto.palavras
    var duracao by remember { mutableDoubleStateOf(0.0) }
    LaunchedEffect(video) {
        duracao = withContext(Dispatchers.IO) {
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(ctx, Uri.parse(video))
                (r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L) / 1000.0
            } catch (_: Exception) {
                0.0
            } finally {
                r.release()
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        // liga/desliga geral
        Row(
            Modifier
                .padding(vertical = 6.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(p.superficie)
                .border(1.dp, p.borda, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(tr("Animações da fala"), color = p.texto, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(tr("Desligue as que não gostou"), color = p.textoSuave, fontSize = 13.sp)
            }
            Switch(
                checked = projeto.motion,
                onCheckedChange = { projeto.motion = it },
                colors = SwitchDefaults.colors(checkedTrackColor = p.roxo),
            )
        }

        if (palavras == null || duracao <= 0.0) {
            Text(
                if (palavras == null) tr("Gere a prévia ou exporte o vídeo primeiro para ver as animações.") else tr("Carregando…"),
                color = p.textoSuave,
                fontSize = 15.sp,
                modifier = Modifier.padding(top = 16.dp, start = 4.dp),
            )
            return
        }
        if (!projeto.motion) return

        // Lista das cenas como sairiam (sem filtrar as removidas, para poder ligar de novo)
        val chave = listOf(
            palavras, duracao, projeto.velocidade, projeto.frequenciaMotion, projeto.titulo, projeto.chamadaFinal,
            projeto.cortarPausas, projeto.tirarMuletas, projeto.tirarRepeticoes, projeto.intensidadeCortes, projeto.visualLegenda,
        )
        val cenas = remember(chave) {
            val vel = projeto.velocidade.toFloatOrNull() ?: 1f
            val (plano, mantidas) = Analise.planejar(palavras, duracao, projeto, vel)
            val frases = Analise.frases(mantidas, plano, estiloDasFrases(projeto)) { estiloDasFrases(projeto, it) }
            Motion.roteiro(frases, projeto, plano.duracaoSaida, comRemovidas = true)
        }
        if (cenas.isEmpty()) {
            Text(
                tr("Nenhuma animação neste vídeo. Fale de números, dinheiro, dicas ou use frases fortes que o app cria as animações."),
                color = p.textoSuave,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 16.dp, start = 4.dp),
            )
            return
        }
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 6.dp, bottom = 32.dp),
        ) {
            items(cenas) { c ->
                val ligada = c.id !in projeto.cenasRemovidas
                val (icone, texto) = descricao(c)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(p.superficie)
                        .border(1.dp, p.borda, RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (ligada) p.roxoClaro else p.superficie2),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(icone, contentDescription = null, tint = if (ligada) p.roxoTexto else p.textoSuave, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(tempo(c.inicio), color = p.textoSuave, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(
                            texto,
                            color = if (ligada) p.texto else p.textoSuave,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                        )
                    }
                    Switch(
                        checked = ligada,
                        onCheckedChange = { on ->
                            projeto.cenasRemovidas = if (on) projeto.cenasRemovidas - c.id else projeto.cenasRemovidas + c.id
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = p.roxo),
                    )
                }
            }
        }
    }
}
