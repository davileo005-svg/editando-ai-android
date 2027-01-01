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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Undo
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
    // onde o vídeo estava quando a pessoa veio corrigir: a lista abre nessa fala
    val ponto = remember { projeto.planoAtual?.let { pl -> (projeto.pontoCorrigir ?: projeto.posicaoPrevia).coerceIn(0.0, pl.duracaoSaida) } ?: 0.0 }
    val plano = projeto.planoAtual
    TelaCorrigir(
        palavras, partes, semVideos = projeto.midias.isEmpty(), semFala = { AvisoSemFala(projeto, it) },
        aoMudar = { projeto.palavras = it }, aoFechar = aoFechar,
        // a legenda nova começa no ponto em que a prévia parou
        comeco = ponto,
        parouEm = if (plano == null || (ponto < 0.3 && projeto.pontoCorrigir == null)) null else remember { plano.paraEntrada(ponto) },
        // a mesma hora que a pessoa vê embaixo da prévia, já com os cortes e a velocidade
        horaDe = { w -> if (plano == null) w.inicio else if (plano.trechos.none { (w.inicio + w.fim) / 2 in it.inicio..it.fim }) null else plano.palavra(w.inicio, w.fim).first },
        aoEscolher = { w -> if (plano != null && plano.trechos.any { (w.inicio + w.fim) / 2 in it.inicio..it.fim }) projeto.posicaoPrevia = plano.palavra(w.inicio, w.fim).first },
        duracao = projeto.planoAtual?.duracaoSaida ?: 0.0,
        aoEscrever = { texto, s ->
            projeto.planoAtual?.let { pl ->
                val trecho = pl.trechos.getOrNull(pl.trechoNaSaida(s))
                projeto.posicaoPrevia = s
                projeto.palavras = EditarFala.nova(palavras, texto, pl.paraEntrada(s), trecho?.fim ?: Double.MAX_VALUE)
            }
        },
    )
}

/** A fala de um vídeo, já separada em linhas (índices das palavras). [video] é nulo quando há um vídeo só. */
internal class ParteFala(val video: Pair<Int, Midia>?, val inicio: Double, val linhas: List<List<Int>>)

/**
 * A palavra que está na tela no segundo [t] do vídeo original, entre as [quais] que aparecem na lista.
 * No silêncio vale a mais perto: a que acabou de ser dita, a não ser que a próxima já esteja chegando.
 */
internal fun palavraNoPonto(palavras: List<Whisper.Palavra>, quais: List<Int>, t: Double): Int {
    val dita = quais.lastOrNull { palavras[it].inicio <= t + 0.03 }
    val proxima = quais.firstOrNull { palavras[it].inicio > t + 0.03 }
    if (dita == null) return proxima ?: -1
    // a legenda fica na tela mais um instante depois da última palavra da frase
    val passou = t - palavras[dita].fim
    return if (proxima != null && passou > 0.4 && palavras[proxima].inicio - t < passou) proxima else dita
}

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
    /** Em que segundo do vídeo final a legenda nova começa, e quanto o vídeo tem. */
    comeco: Double = 0.0,
    duracao: Double = 0.0,
    /** Em que segundo do vídeo original a pessoa parou: a lista abre nessa fala, já marcada (nulo = abre no começo). */
    parouEm: Double? = null,
    /** A hora que aparece do lado da fala (nulo = esta fala foi cortada do vídeo). */
    horaDe: (Whisper.Palavra) -> Double? = { it.inicio },
    /** A pessoa tocou numa palavra para arrumar. */
    aoEscolher: (Whisper.Palavra) -> Unit = {},
    /** Escrever uma legenda onde não tem. */
    aoEscrever: ((String, Double) -> Unit)? = null,
) = ComPaleta(PaletaEdicao) {
    val p = LocalPaleta.current
    BarrasClaras()
    var editando by remember { mutableIntStateOf(aberta) }
    // o Voltar fecha primeiro a caixa da palavra
    var escrevendo by remember { mutableStateOf(false) }
    // as versões anteriores, para o "Desfazer" daqui
    var antes by remember { mutableStateOf(listOf<List<Whisper.Palavra>>()) }
    fun mudar(nova: List<Whisper.Palavra>) {
        if (nova == palavras) return
        antes = (antes + listOf(palavras)).takeLast(40)
        aoMudar(nova)
    }
    fun desfazer() {
        val volta = antes.lastOrNull() ?: return
        editando = -1
        escrevendo = false
        antes = antes.dropLast(1)
        aoMudar(volta)
    }
    BackHandler { if (editando >= 0) editando = -1 else if (escrevendo) escrevendo = false else aoFechar() }

    Column(Modifier.fillMaxSize().background(p.fundo).statusBarsPadding().navigationBarsPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            BotaoVoltar(tr("Voltar"), aoFechar)
            Spacer(Modifier.weight(1f))
            BotaoPasso(Icons.AutoMirrored.Outlined.Undo, tr("Desfazer"), antes.isNotEmpty()) { desfazer() }
            Spacer(Modifier.weight(1f))
            // com a caixa da palavra aberta, o botão cheio é o de salvar
            val cheio = editando < 0 && !escrevendo
            Box(
                Modifier.padding(end = 8.dp).heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).background(if (cheio) p.roxo else Color.Transparent)
                    .then(if (cheio) Modifier else Modifier.border(2.dp, p.bordaCampo, RoundedCornerShape(12.dp)))
                    .toque { aoFechar() }.padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) { Text(tr("Pronto"), color = if (cheio) p.sobreRoxo else p.texto, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
        }

        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            ListaFala(palavras, partes, semVideos, semFala, editando, parouEm, horaDe, aoNova = if (aoEscrever == null) null else ({ escrevendo = true })) { editando = it; aoEscolher(palavras[it]) }
            // com a caixa aberta, um toque na lista só fecha a caixa
            if (editando >= 0 || escrevendo) Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.35f)).pointerInput(Unit) { detectTapGestures { editando = -1; escrevendo = false } })
        }

        if (editando in palavras.indices) {
            val alvo = editando
            CaixaPalavra(
                palavras, alvo, aoFechar = { editando = -1 },
                aoTirar = { todas ->
                    val iguais = if (todas) palavras.indices.filter { limpa(palavras[it].escrita) == limpa(palavras[alvo].escrita) } else listOf(alvo)
                    mudar(EditarFala.tirar(palavras, iguais))
                    editando = -1
                },
                aoTrazer = { mudar(EditarFala.trazer(palavras, listOf(alvo))); editando = -1 },
                aoAdicionar = { texto, depois -> mudar(EditarFala.adicionar(palavras, alvo, texto, depois)); editando = -1 },
            ) { novo, todas ->
                val original = palavras[alvo].escrita
                if (novo.isNotEmpty() && novo != original) {
                    mudar(palavras.mapIndexed { i, w -> if (i == alvo || (todas && !w.escondida && limpa(w.escrita) == limpa(original))) EditarFala.trocar(w, novo) else w })
                }
                editando = -1
            }
        }
        if (escrevendo && aoEscrever != null) CaixaNova(comeco, duracao, aoFechar = { escrevendo = false }) { texto, s ->
            antes = (antes + listOf(palavras)).takeLast(40)
            aoEscrever(texto, s)
            escrevendo = false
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
    parouEm: Double?,
    horaDe: (Whisper.Palavra) -> Double?,
    aoNova: (() -> Unit)?,
    aoEditar: (Int) -> Unit,
) {
    val p = LocalPaleta.current
    if (palavras.isEmpty() && semVideos) {
        Column(Modifier.widthIn(max = 460.dp).fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(tr("Ninguém fala neste vídeo, então ele não tem legenda. Você pode escrever uma."), color = p.textoSuave, fontSize = 16.sp, lineHeight = 22.sp)
            if (aoNova != null) BotaoEdicao(tr("Escrever uma legenda"), p.roxo, p.sobreRoxo, null, Modifier.heightIn(min = 52.dp), aoClicar = aoNova)
        }
        return
    }
    // a palavra em que o vídeo parou, e em que lugar da lista cada linha está (o aviso do topo e o nome de cada vídeo também contam)
    val parada = remember(palavras, partes, parouEm) { if (parouEm == null) -1 else palavraNoPonto(palavras, partes.flatMap { it.linhas }.flatten(), parouEm) }
    fun lugarDe(palavra: Int): Int {
        var n = 1
        for (parte in partes) {
            if (parte.video != null) n++
            for (linha in parte.linhas) { if (palavra in linha) return n; n++ }
        }
        return -1
    }
    val lugar = remember(parada, partes) { if (parada < 0) -1 else lugarDe(parada) }
    // abre com a fala anterior em cima, para a pessoa se achar na conversa
    val lista = rememberLazyListState(if (lugar <= 2) 0 else lugar - 1)
    val escopo = rememberCoroutineScope()
    // o teclado e a caixa de baixo encolhem a lista: a palavra que está sendo arrumada continua à vista
    LaunchedEffect(editando) {
        if (editando < 0) return@LaunchedEffect
        val onde = lugarDe(editando)
        if (onde < 0) return@LaunchedEffect
        delay(350)
        val a = lista.layoutInfo
        val linha = a.visibleItemsInfo.firstOrNull { it.index == onde }
        if (linha == null || linha.offset < 0 || linha.offset + linha.size > a.viewportEndOffset) lista.animateScrollToItem(onde)
    }
    val longe by remember(lugar) { derivedStateOf { lugar >= 0 && lista.layoutInfo.visibleItemsInfo.let { v -> v.isNotEmpty() && v.none { it.index == lugar } } } }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
        Modifier.fillMaxSize().widthIn(max = 640.dp), lista,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 12.dp, top = 6.dp, bottom = if (lugar >= 0) 88.dp else 32.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Text(tr("Toque numa palavra para corrigir, tirar ou adicionar outra do lado."), color = p.textoSuave, fontSize = 15.sp, lineHeight = 20.sp, modifier = Modifier.padding(start = 6.dp, bottom = 10.dp))
            if (aoNova != null) BotaoEdicao(tr("Escrever uma legenda nova"), Color.Transparent, p.texto, p.bordaCampo, Modifier.heightIn(min = 52.dp).padding(bottom = 4.dp), aoClicar = aoNova)
        }
        partes.forEach { parte ->
            val qual = parte.video
            if (qual != null) item {
                Text(tr("Vídeo {0}", qual.first + 1), color = p.roxoTexto, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 6.dp, top = 10.dp))
                if (parte.linhas.isEmpty()) semFala(qual.second)
            }
            items(parte.linhas) { linha ->
                val aqui = parada in linha
                val hora = linha.firstNotNullOfOrNull { horaDe(palavras[it]) }
                Column(
                    Modifier.fillMaxWidth().then(
                        if (aqui) Modifier.clip(RoundedCornerShape(16.dp)).background(p.roxo.copy(alpha = 0.16f)).border(2.dp, p.roxo, RoundedCornerShape(16.dp)) else Modifier,
                    ).padding(horizontal = 6.dp, vertical = if (aqui) 8.dp else 0.dp),
                ) {
                if (aqui) Text(tr("Você parou aqui"), color = p.roxoTexto, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp))
                Row(Modifier.fillMaxWidth()) {
                    Text(
                        hora?.let { tempo(it) } ?: tr("Cortada"), color = if (aqui) p.texto else p.textoSuave, fontSize = if (hora == null) 12.sp else 14.sp,
                        fontWeight = if (aqui) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.widthIn(min = 46.dp).padding(top = 14.dp, end = 6.dp),
                    )
                    FlowRow(Modifier.weight(1f)) {
                        linha.forEach { i ->
                            val sel = i == editando
                            Box(
                                // sem largura mínima, que deixava o espaço irregular entre palavras curtas: o Android já estende
                                // o toque de palavra curta ("O", "a") até 48dp em volta dela
                                Modifier.heightIn(min = 48.dp).toque { aoEditar(i) }.padding(horizontal = 1.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                val fora = palavras[i].escondida
                                Text(
                                    palavras[i].escrita, color = if (sel) p.sobreRoxo else if (fora || hora == null) p.textoSuave else p.texto,
                                    // a que a pessoa tirou fica riscada: dá para ver e trazer de volta
                                    textDecoration = if (fora) androidx.compose.ui.text.style.TextDecoration.LineThrough else null,
                                    fontSize = 23.sp, lineHeight = 28.sp, fontFamily = FonteTitulo, fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(if (sel) p.roxo else if (i == parada) p.roxo.copy(alpha = 0.42f) else Color.Transparent).padding(horizontal = 4.dp),
                                )
                            }
                        }
                    }
                }
                }
            }
        }
    }
    // rolou a lista para longe: um toque volta para a fala em que o vídeo parou
    if (longe && editando < 0) Text(
        tr("Voltar para onde parei"), color = p.sobreRoxo, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1,
        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp).clip(RoundedCornerShape(50)).background(p.roxo)
            .clickable(role = androidx.compose.ui.semantics.Role.Button) { escopo.launch { lista.animateScrollToItem(if (lugar <= 2) 0 else lugar - 1) } }
            .padding(horizontal = 20.dp, vertical = 14.dp),
    )
    }
}

/** O campo grande de escrever das caixas de baixo. O teclado já abre junto. */
@Composable
private fun CampoCaixa(campo: TextFieldValue, chave: Any, dica: String, aoMudar: (TextFieldValue) -> Unit, aoPronto: () -> Unit) {
    val p = LocalPaleta.current
    val foco = remember { FocusRequester() }
    val teclado = LocalSoftwareKeyboardController.current
    LaunchedEffect(chave) {
        foco.requestFocus()
        teclado?.show()
    }
    OutlinedTextField(
        value = campo,
        onValueChange = { aoMudar(if ('\n' in it.text) it.copy(text = it.text.replace("\n", "")) else it) },
        singleLine = true,
        placeholder = { if (dica.isNotEmpty()) Text(dica, color = p.textoSuave, fontSize = 18.sp) },
        textStyle = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold, fontFamily = FonteTexto),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = p.texto, unfocusedBorderColor = p.bordaCampo, focusedTextColor = p.texto, unfocusedTextColor = p.texto, cursorColor = p.texto),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { aoPronto() }),
        modifier = Modifier.fillMaxWidth().focusRequester(foco),
    )
}

/** A moldura das caixas de baixo: título, fechar e o conteúdo. */
@Composable
private fun CaixaDeBaixo(titulo: String, aoFechar: () -> Unit, conteudo: @Composable () -> Unit) {
    val p = LocalPaleta.current
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)).background(p.superficie).padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.widthIn(max = 460.dp).fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(titulo, color = p.texto, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButton(onClick = aoFechar) { Icon(Icons.Outlined.Close, contentDescription = tr("Fechar"), tint = p.textoSuave) }
            }
            conteudo()
        }
    }
}

/** Uma legenda onde não tem: o texto e em que segundo do vídeo ela entra. */
@Composable
private fun CaixaNova(comeco: Double, duracao: Double, aoFechar: () -> Unit, aoSalvar: (String, Double) -> Unit) {
    val p = LocalPaleta.current
    var campo by remember { mutableStateOf(TextFieldValue("")) }
    var quando by remember { mutableDoubleStateOf((comeco * 2).toInt() / 2.0) }
    val fim = (duracao - 0.5).coerceAtLeast(0.0)
    CaixaDeBaixo(tr("Escreva a legenda"), aoFechar) {
        CampoCaixa(campo, Unit, tr("Digite aqui"), { campo = it }) { aoSalvar(campo.text, quando) }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Aparece em"), color = p.texto, fontSize = 16.sp, modifier = Modifier.weight(1f))
            BotaoEdicao("−", Color.Transparent, p.texto, p.bordaCampo, Modifier.width(56.dp).heightIn(min = 48.dp)) { quando = (quando - 0.5).coerceAtLeast(0.0) }
            Text(
                "%d:%04.1f".format(java.util.Locale.US, (quando / 60).toInt(), quando % 60), color = p.texto, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.width(76.dp),
            )
            BotaoEdicao("+", Color.Transparent, p.texto, p.bordaCampo, Modifier.width(56.dp).heightIn(min = 48.dp)) { quando = (quando + 0.5).coerceAtMost(fim) }
        }
        BotaoEdicao(tr("Colocar no vídeo"), p.roxo, p.sobreRoxo, null, Modifier.padding(top = 12.dp).heightIn(min = 52.dp)) { aoSalvar(campo.text, quando) }
    }
}

/** A caixa de baixo: como se escreve, só esta palavra ou todas as iguais, tirar e adicionar outra do lado. */
@Composable
private fun CaixaPalavra(
    palavras: List<Whisper.Palavra>, i: Int, aoFechar: () -> Unit,
    aoTirar: (Boolean) -> Unit, aoTrazer: () -> Unit, aoAdicionar: (String, Boolean) -> Unit,
    aoSalvar: (String, Boolean) -> Unit,
) {
    val p = LocalPaleta.current
    val original = palavras[i].escrita
    if (palavras[i].escondida) {
        CaixaDeBaixo(tr("Você tirou \"{0}\" da legenda", original), aoFechar) {
            Text(tr("A fala continua no vídeo, só não aparece escrita."), color = p.textoSuave, fontSize = 15.sp, lineHeight = 20.sp)
            BotaoEdicao(tr("Trazer de volta"), p.roxo, p.sobreRoxo, null, Modifier.padding(top = 14.dp).heightIn(min = 52.dp), aoClicar = aoTrazer)
        }
        return
    }
    // adicionando uma palavra do lado desta
    var adicionando by remember(i) { mutableStateOf(false) }
    if (adicionando) {
        var nova by remember(i) { mutableStateOf(TextFieldValue("")) }
        CaixaDeBaixo(tr("Que palavra você quer colocar?"), { adicionando = false }) {
            CampoCaixa(nova, "nova$i", tr("Digite aqui"), { nova = it }) { aoAdicionar(nova.text, true) }
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BotaoEdicao(tr("Antes de \"{0}\"", original), Color.Transparent, p.texto, p.bordaCampo, Modifier.weight(1f).heightIn(min = 52.dp)) { aoAdicionar(nova.text, false) }
                BotaoEdicao(tr("Depois de \"{0}\"", original), p.roxo, p.sobreRoxo, null, Modifier.weight(1f).heightIn(min = 52.dp)) { aoAdicionar(nova.text, true) }
            }
        }
        return
    }
    // o cursor já fica no fim da palavra, e o teclado abre junto
    var campo by remember(i) { mutableStateOf(TextFieldValue(original, TextRange(original.length))) }
    val texto = campo.text
    val vezes = remember(i, palavras) { palavras.count { !it.escondida && limpa(it.escrita) == limpa(original) } }
    CaixaDeBaixo(tr("Como se escreve?"), aoFechar) {
        CampoCaixa(campo, i, "", { campo = it }) { aoSalvar(texto.trim(), vezes > 1) }
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (vezes > 1) BotaoEdicao(tr("Só esta"), Color.Transparent, p.texto, p.bordaCampo, Modifier.weight(1f).heightIn(min = 52.dp)) { aoSalvar(texto.trim(), false) }
            BotaoEdicao(if (vezes > 1) tr("As {0} vezes", vezes) else tr("Salvar"), p.roxo, p.sobreRoxo, null, Modifier.weight(1f).heightIn(min = 52.dp)) { aoSalvar(texto.trim(), vezes > 1) }
        }
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BotaoEdicao(tr("Tirar palavra"), Color.Transparent, p.texto, p.bordaCampo, Modifier.weight(1f).heightIn(min = 52.dp)) { aoTirar(false) }
            BotaoEdicao(tr("Pôr outra palavra"), Color.Transparent, p.texto, p.bordaCampo, Modifier.weight(1f).heightIn(min = 52.dp)) { adicionando = true }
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
