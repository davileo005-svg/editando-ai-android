package ai.editando.app.ui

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
    var aba by remember { mutableIntStateOf(0) }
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
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Voltar", tint = p.texto)
            }
            Text(
                "Arrumar a edição",
                color = p.texto,
                fontSize = 18.sp,
                fontFamily = FonteTitulo,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Text(
                "Pronto",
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

        // Abas
        Row(
            Modifier
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(p.superficie2)
                .padding(4.dp),
        ) {
            listOf("Legenda", "Animações").forEachIndexed { i, nome ->
                val ativo = aba == i
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (ativo) p.superficie else Color.Transparent)
                        .toque { aba = i }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(nome, color = if (ativo) p.texto else p.textoSuave, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }

        Box(Modifier.weight(1f)) {
            if (aba == 0) AbaLegenda(projeto) else AbaAnimacoes(projeto, video)
        }
    }
}

private fun tempo(s: Double): String {
    val t = s.coerceAtLeast(0.0).toInt()
    return "%d:%02d".format(t / 60, t % 60)
}

/** Junta as palavras em linhas curtas (até o ponto final ou 8 palavras) para ficar fácil de achar. */
private fun linhas(palavras: List<Whisper.Palavra>): List<List<Int>> {
    val out = mutableListOf<MutableList<Int>>()
    var atual = mutableListOf<Int>()
    for (i in palavras.indices) {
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
    val grupos = remember(palavras) { linhas(palavras) }

    if (palavras.isEmpty()) {
        Text(
            "Ainda não tem legenda para arrumar. Toque em \"Ver prévia com legendas\" ou exporte o vídeo primeiro.",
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
                "Toque na palavra que saiu errada para corrigir.",
                color = p.textoSuave,
                fontSize = 14.sp,
                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
            )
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
                Text(tempo(palavras[linha.first()].inicio), color = p.textoSuave, fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
            title = { Text("Corrigir palavra") },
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
                            Text("Corrigir as $repeticoes vezes que aparece", color = p.texto, fontSize = 14.sp)
                        }
                    }
                    Text(
                        "Dica: dá para escrever mais de uma palavra, por exemplo um nome com sobrenome.",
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
                }) { Text("Salvar", color = p.roxoTexto, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { editando = -1 }) { Text("Cancelar", color = p.textoSuave) }
            },
            containerColor = p.superficie,
            titleContentColor = p.texto,
        )
    }
}

private fun descricao(c: Cena): Pair<ImageVector, String> = when (c.tipo) {
    "numero" -> Icons.Outlined.Numbers to "Número subindo: ${c.prefixo} ${if (c.valor == Math.floor(c.valor)) c.valor.toLong() else c.valor} ${c.sufixo}".replace("  ", " ").trim()
    "comparacao" -> Icons.Outlined.CompareArrows to "Cartões ${c.esquerda} / ${c.direita}"
    "dinheiro" -> Icons.Outlined.AttachMoney to "Dinheiro voando: ${c.rotulo}"
    "processo" -> Icons.Outlined.Settings to "Engrenagens: ${c.rotulo}"
    "icone" -> Icons.Outlined.AutoAwesome to "Ícone: ${c.rotulo}"
    "impacto" -> Icons.Outlined.Bolt to "Frase de impacto: " + c.palavras.joinToString(" ") { it.texto.trim() }
    else -> Icons.Outlined.ShortText to "Tela de frase: " + c.palavras.joinToString(" ") { it.texto.trim() }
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
                Text("Animações da fala", color = p.texto, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text("Desligue as que não gostou", color = p.textoSuave, fontSize = 13.sp)
            }
            Switch(
                checked = projeto.motion,
                onCheckedChange = { projeto.motion = it },
                colors = SwitchDefaults.colors(checkedTrackColor = p.roxo),
            )
        }

        if (palavras == null || duracao <= 0.0) {
            Text(
                if (palavras == null) "Gere a prévia ou exporte o vídeo primeiro para ver as animações." else "Carregando…",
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
            val frases = Analise.frases(mantidas, plano, estiloDasFrases(projeto))
            Motion.roteiro(frases, projeto, plano.duracaoSaida, comRemovidas = true)
        }
        if (cenas.isEmpty()) {
            Text(
                "Nenhuma animação neste vídeo. Fale de números, dinheiro, dicas ou use frases fortes que o app cria as animações.",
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
