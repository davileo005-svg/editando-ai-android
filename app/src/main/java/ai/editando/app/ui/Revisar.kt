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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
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
    val palavras = projeto.palavras ?: emptyList()
    // com vários vídeos, as palavras vêm separadas por vídeo, na ordem em que eles aparecem
    val partes = remember(palavras, projeto.midias) {
        if (projeto.midias.isEmpty()) listOf(ParteFala(null, 0.0, linhas(palavras)))
        else projeto.midias.mapIndexedNotNull { n, m ->
            if (m.foto) null
            else ParteFala(n to m, m.offset, linhas(palavras, palavras.indices.filter { (palavras[it].inicio + palavras[it].fim) / 2 in (m.offset + m.inicio)..(m.offset + m.fim) }))
        }
    }
    TelaCorrigir(
        palavras, partes, semVideos = projeto.midias.isEmpty(), semFala = { AvisoSemFala(projeto, it) },
        aoMudar = { projeto.palavras = it }, aoFechar = aoFechar,
    )
}

/** A fala de um vídeo, já separada em linhas (índices das palavras). [video] é nulo quando há um vídeo só. */
internal class ParteFala(val video: Pair<Int, Midia>?, val inicio: Double, val linhas: List<List<Int>>)

/** A palavra sem pontuação e sem maiúsculas, para achar as repetições. */
private fun limpa(s: String) = s.trim().lowercase().trim(',', '.', '!', '?', ';', ':')

/** Só o desenho de "Corrigir a legenda": recebe as palavras e devolve a lista corrigida. */
@Composable
internal fun TelaCorrigir(
    palavras: List<Whisper.Palavra>,
    partes: List<ParteFala>,
    semVideos: Boolean,
    semFala: @Composable (Midia) -> Unit,
    aoMudar: (List<Whisper.Palavra>) -> Unit,
    aoFechar: () -> Unit,
    /** Palavra que já abre escolhida (só a Vitrine usa). */
    aberta: Int = -1,
) = ComPaleta(PaletaEdicao) {
    val p = LocalPaleta.current
    BarrasClaras()
    var editando by remember { mutableIntStateOf(aberta) }
    // o Voltar fecha primeiro a caixa da palavra
    BackHandler { if (editando >= 0) editando = -1 else aoFechar() }

    Column(Modifier.fillMaxSize().background(p.fundo).statusBarsPadding().navigationBarsPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = aoFechar) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = tr("Voltar"), tint = p.texto)
            }
            Text(
                tr("Corrigir a legenda"), color = p.texto, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                maxLines = 2, lineHeight = 20.sp, modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
            )
            // com a caixa da palavra aberta, o botão cheio é o de salvar
            val cheio = editando < 0
            Box(
                Modifier.padding(end = 8.dp).heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).background(if (cheio) p.roxo else Color.Transparent)
                    .then(if (cheio) Modifier else Modifier.border(2.dp, p.bordaCampo, RoundedCornerShape(12.dp)))
                    .toque { aoFechar() }.padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) { Text(tr("Pronto"), color = if (cheio) p.sobreRoxo else p.texto, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
        }

        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            ListaFala(palavras, partes, semVideos, semFala, editando) { editando = it }
            // com a caixa aberta, um toque na lista só fecha a caixa
            if (editando >= 0) Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.35f)).pointerInput(Unit) { detectTapGestures { editando = -1 } })
        }

        if (editando in palavras.indices) {
            val alvo = editando
            CaixaPalavra(palavras, alvo, aoFechar = { editando = -1 }) { novo, todas ->
                val original = palavras[alvo].texto.trim()
                if (novo.isNotEmpty() && novo != original) {
                    aoMudar(palavras.mapIndexed { i, w ->
                        if (i == alvo || (todas && limpa(w.texto) == limpa(original))) {
                            // mantém a pontuação que vinha grudada na palavra
                            val fimPont = w.texto.trim().takeLastWhile { it in ",.!?;:" }
                            w.copy(texto = " " + novo.trimEnd(',', '.', '!', '?', ';', ':') + fimPont)
                        } else w
                    })
                }
                editando = -1
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ListaFala(
    palavras: List<Whisper.Palavra>,
    partes: List<ParteFala>,
    semVideos: Boolean,
    semFala: @Composable (Midia) -> Unit,
    editando: Int,
    aoEditar: (Int) -> Unit,
) {
    val p = LocalPaleta.current
    if (palavras.isEmpty() && semVideos) {
        Text(
            tr("Ainda não tem legenda para arrumar. Toque em \"Ver prévia com legendas\" ou exporte o vídeo primeiro."),
            color = p.textoSuave, fontSize = 15.sp, modifier = Modifier.padding(24.dp),
        )
        return
    }
    LazyColumn(
        Modifier.fillMaxSize().widthIn(max = 640.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 20.dp, end = 16.dp, top = 6.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Text(tr("Toque na palavra que saiu errada para corrigir."), color = p.textoSuave, fontSize = 14.sp, lineHeight = 19.sp, modifier = Modifier.padding(bottom = 6.dp))
        }
        partes.forEach { parte ->
            val qual = parte.video
            if (qual != null) item {
                Text(tr("Vídeo {0}", qual.first + 1), color = p.roxoTexto, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp))
                if (parte.linhas.isEmpty()) semFala(qual.second)
            }
            items(parte.linhas) { linha ->
                Row(Modifier.fillMaxWidth()) {
                    Text(tempo(palavras[linha.first()].inicio - parte.inicio), color = p.textoSuave, fontSize = 14.sp, modifier = Modifier.widthIn(min = 46.dp).padding(top = 14.dp, end = 6.dp))
                    FlowRow(Modifier.weight(1f)) {
                        linha.forEach { i ->
                            val sel = i == editando
                            Box(
                                // sem largura mínima, que deixava o espaço irregular entre palavras curtas: o Android já estende
                                // o toque de palavra curta ("O", "a") até 48dp em volta dela
                                Modifier.heightIn(min = 48.dp).toque { aoEditar(i) }.padding(horizontal = 1.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    palavras[i].texto.trim(), color = if (sel) p.sobreRoxo else p.texto,
                                    fontSize = 23.sp, lineHeight = 28.sp, fontFamily = FonteTitulo, fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(if (sel) p.roxo else Color.Transparent).padding(horizontal = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** A caixa de baixo: como se escreve, só esta palavra ou todas as iguais. */
@Composable
private fun CaixaPalavra(palavras: List<Whisper.Palavra>, i: Int, aoFechar: () -> Unit, aoSalvar: (String, Boolean) -> Unit) {
    val p = LocalPaleta.current
    val original = palavras[i].texto.trim()
    // o cursor já fica no fim da palavra, e o teclado abre junto
    var campo by remember(i) { mutableStateOf(TextFieldValue(original, TextRange(original.length))) }
    val texto = campo.text
    val foco = remember { FocusRequester() }
    val teclado = LocalSoftwareKeyboardController.current
    LaunchedEffect(i) {
        foco.requestFocus()
        teclado?.show()
    }
    val vezes = remember(i, palavras) { palavras.count { limpa(it.texto) == limpa(original) } }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)).background(p.superficie).padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.widthIn(max = 460.dp).fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Como se escreve?"), color = p.texto, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButton(onClick = aoFechar) { Icon(Icons.Outlined.Close, contentDescription = tr("Fechar"), tint = p.textoSuave) }
            }
            OutlinedTextField(
                value = campo,
                onValueChange = { campo = if ('\n' in it.text) it.copy(text = it.text.replace("\n", "")) else it },
                singleLine = true,
                textStyle = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold, fontFamily = FonteTexto),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = p.texto, unfocusedBorderColor = p.bordaCampo, focusedTextColor = p.texto, unfocusedTextColor = p.texto, cursorColor = p.texto),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { aoSalvar(texto.trim(), vezes > 1) }),
                modifier = Modifier.fillMaxWidth().focusRequester(foco),
            )
            Text(
                tr("Dica: dá para escrever mais de uma palavra, por exemplo um nome com sobrenome."),
                color = p.textoSuave, fontSize = 13.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 6.dp),
            )
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (vezes > 1) BotaoEdicao(tr("Só esta"), Color.Transparent, p.texto, p.bordaCampo, Modifier.weight(1f).heightIn(min = 52.dp)) { aoSalvar(texto.trim(), false) }
                BotaoEdicao(if (vezes > 1) tr("As {0} vezes", vezes) else tr("Salvar"), p.roxo, p.sobreRoxo, null, Modifier.weight(1f).heightIn(min = 52.dp)) { aoSalvar(texto.trim(), vezes > 1) }
            }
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
