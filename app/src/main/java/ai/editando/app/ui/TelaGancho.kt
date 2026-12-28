package ai.editando.app.ui

import ai.editando.app.tr

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.editando.app.Preferencias
import ai.editando.app.kit.Gancho
import ai.editando.app.kit.GanchoTexto
import kotlinx.coroutines.launch

@Composable
fun TelaGancho(prefs: Preferencias, aoVoltar: () -> Unit) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    val tarefa = remember { Tarefa() }
    var uri by remember { mutableStateOf<Uri?>(null) }
    var resultado by remember { mutableStateOf<Gancho.Resultado?>(null) }
    var tema by remember { mutableStateOf("") }

    DisposableEffect(Unit) { onDispose { tarefa.resetar() } }

    fun analisar(u: Uri) {
        resultado = null
        tarefa.rodar({
            val r = Gancho.analisar(
                ctx, u, prefs.texto("idioma", ai.editando.app.Idioma.atual),
                aoEtapa = { tarefa.etapa(it) },
                aoProgresso = { tarefa.progresso(it) },
                cancelado = { tarefa.cancelado },
            )
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                resultado = r
                tema = r.tema ?: ""
            }
        })
    }

    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u ->
        if (u != null) { uri = u; analisar(u) }
    }
    ConteudoGancho(
        tarefa = tarefa,
        temVideo = uri != null,
        resultado = resultado,
        tema = tema,
        aoMudarTema = { tema = it },
        aoEscolher = { galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
        aoRepetir = { uri?.let { analisar(it) } },
        aoCopiar = { copiar(ctx, it) },
        aoOutro = { uri = null; resultado = null; tarefa.estado = "ocioso" },
        aoVoltar = { if (tarefa.trabalhando) { tarefa.cancelar(); try { ai.editando.app.Whisper.parar() } catch (e: Throwable) { android.util.Log.w("Gancho", "não parei o reconhecimento", e) } }; aoVoltar() },
    )
}

/** A nota do gancho desenhada: escolher o vídeo, analisando, erro ou o resultado. */
@Composable
fun ConteudoGancho(
    tarefa: Tarefa,
    temVideo: Boolean,
    resultado: Gancho.Resultado?,
    tema: String,
    aoMudarTema: (String) -> Unit,
    aoEscolher: () -> Unit,
    aoRepetir: () -> Unit,
    aoCopiar: (String) -> Unit,
    aoOutro: () -> Unit,
    aoVoltar: () -> Unit,
) {
    val trabalhando = temVideo && tarefa.estado == "trabalhando"
    val erro = temVideo && tarefa.estado == "erro"
    if (trabalhando || erro) {
        MoldeFerramenta(
            aoVoltar, titulo = tr("Nota do Gancho"),
            rodape = if (!erro) null else ({
                BotaoAcao(tr("Tentar de novo"), aoClicar = aoRepetir)
                LinkSublinhado(tr("Testar outro vídeo"), Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp), aoClicar = aoOutro)
            }),
        ) {
            Column(Modifier.padding(horizontal = 20.dp)) {
                if (trabalhando) CartaoProgresso(tarefa) else CartaoErro(tarefa.erro, null)
            }
        }
        return
    }
    if (!temVideo || resultado == null) {
        ConviteGancho(aoEscolher, aoVoltar)
        return
    }
    ResultadoGancho(resultado, tema, aoMudarTema, aoCopiar, aoOutro, aoVoltar)
}

@Composable
private fun ConviteGancho(aoEscolher: () -> Unit, aoVoltar: () -> Unit) {
    val p = LocalPaleta.current
    MoldeFerramenta(aoVoltar, titulo = tr("Seu começo segura?"), rodape = { BotaoAcao(tr("Escolher vídeo"), aoClicar = aoEscolher) }) {
        Text(
            tr("Escolha um vídeo e veja a nota dos 3 primeiros segundos, com ganchos para regravar."),
            color = p.texto, fontSize = 17.sp, lineHeight = 23.sp, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp),
        )
        listOf(
            tr("Começa falando logo"), tr("Primeira frase prende"), tr("Imagem com movimento"),
            tr("Texto na tela"), tr("Rosto aparece"), tr("Volume da voz"),
        ).forEach {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Linha()
                Text(it, color = p.texto, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 12.dp))
            }
        }
        Nota(tr("Tudo no seu celular. Na primeira vez, o app pode baixar o reconhecimento de voz."), Modifier.padding(vertical = 12.dp))
    }
}

@Composable
private fun ResultadoGancho(
    r: Gancho.Resultado,
    tema: String,
    aoMudarTema: (String) -> Unit,
    aoCopiar: (String) -> Unit,
    aoOutro: () -> Unit,
    aoVoltar: () -> Unit,
) {
    val p = LocalPaleta.current
    var copiado by remember(tema) { mutableStateOf(-1) }
    val rolagem = rememberScrollState()
    val escopo = rememberCoroutineScope()
    var alturaDaNota by remember { mutableIntStateOf(0) }
    var inicioDosGanchos by remember { mutableIntStateOf(0) }
    // o topo só é lilás enquanto a faixa da nota aparece: depois sobraria uma barra roxa vazia
    val topoLilas by remember { derivedStateOf { alturaDaNota == 0 || rolagem.value < alturaDaNota } }
    val antesDosGanchos by remember { derivedStateOf { rolagem.value < inicioDosGanchos && rolagem.canScrollForward } }
    MoldeFerramenta(
        aoVoltar, topoLilas = topoLilas, rolagem = rolagem,
        rodape = {
            if (antesDosGanchos) {
                BotaoAcao(tr("Ver os ganchos sugeridos")) { escopo.launch { rolagem.animateScrollTo(inicioDosGanchos) } }
                LinkSublinhado(tr("Testar outro vídeo"), Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp), aoClicar = aoOutro)
            } else BotaoAcao(tr("Testar outro vídeo"), aoClicar = aoOutro)
        },
    ) {
        // a nota, grande
        Column(Modifier.fillMaxWidth().onSizeChanged { alturaDaNota = it.height }.background(LilasMarca)) {
            Row(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 16.dp), verticalAlignment = Alignment.Bottom) {
                val nota = if (r.nota % 1.0 == 0.0) r.nota.toInt().toString() else String.format(java.util.Locale.US, "%.1f", r.nota).replace('.', ',')
                // o número não cresce com a letra do aparelho: já é enorme
                val tamanho = with(LocalDensity.current) { (if (nota.length > 2) 100.dp else 140.dp).toSp() }
                Text(nota, color = TintaNoLilas, fontSize = tamanho, lineHeight = tamanho * 0.95f, fontFamily = FonteTitulo, fontWeight = FontWeight.ExtraBold)
                Text(
                    tr("de 10.") + " " + when {
                        r.nota >= 8 -> tr("Os primeiros segundos estão prendendo bem.")
                        r.nota >= 6 -> tr("Tem coisa boa, mas dá para segurar mais gente.")
                        else -> tr("Muita gente deve rolar o feed antes do seu vídeo engrenar.")
                    },
                    color = TintaNoLilas, fontSize = 18.sp, lineHeight = 23.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f).padding(start = 16.dp, bottom = 12.dp),
                )
            }
            // os 3 primeiros segundos
            val quadros = r.quadros.ifEmpty { listOfNotNull(r.miniatura) }
            if (quadros.isNotEmpty()) {
                val descricao = tr("Os 3 primeiros segundos do vídeo")
                Row(Modifier.fillMaxWidth().height(84.dp).clearAndSetSemantics { contentDescription = descricao }) {
                    quadros.forEach {
                        Image(it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }
        }

        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            r.criterios.forEach { LinhaCriterio(it) }
        }

        if (r.primeiraFrase.isNotBlank()) {
            TituloParte(tr("Sua primeira frase"))
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("“" + r.primeiraFrase + "”", color = p.texto, fontSize = 17.sp, lineHeight = 23.sp, fontStyle = FontStyle.Italic)
                r.bonsFrase.forEach { ItemPonto(it, true) }
                r.ruinsFrase.forEach { ItemPonto(it, false) }
            }
        }

        Box(Modifier.onGloballyPositioned { inicioDosGanchos = it.positionInParent().y.toInt() }) {
            TituloParte(tr("Troque por uma destas"))
        }
        Column(Modifier.padding(horizontal = 20.dp)) {
            Text(tr("Sobre o que é o seu vídeo?"), color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(tr("Escreva como uma ação. Ex.: editar vídeo no celular, fazer pão caseiro."), color = p.textoSuave, fontSize = 14.sp, lineHeight = 19.sp)
            OutlinedTextField(
                value = tema,
                onValueChange = { aoMudarTema(it.take(60)) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = p.texto, unfocusedBorderColor = p.texto,
                    focusedTextColor = p.texto, unfocusedTextColor = p.texto, cursorColor = p.texto,
                ),
            )
            val sugestoes = GanchoTexto.sugerir(tema)
            if (sugestoes.isEmpty()) Text(tr("Escreva o assunto acima para ver os ganchos."), color = p.textoSuave, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
            sugestoes.forEachIndexed { i, s ->
                Row(
                    Modifier.fillMaxWidth().clickable(onClickLabel = tr("Copiar")) { copiado = i; aoCopiar(s.texto) }.padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(s.texto, color = p.texto, fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold)
                        Text(s.porque, color = p.textoSuave, fontSize = 13.sp, lineHeight = 18.sp)
                    }
                    Text(if (copiado == i) tr("Copiado") else tr("Copiar"), color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline)
                }
                Linha()
            }
        }
        Nota(tr("Dica: grave o gancho novo e cole no começo do vídeo. Use \"Título\" e \"Legendas\" no editor para ele aparecer escrito também."), Modifier.padding(vertical = 16.dp))
    }
}

@Composable
private fun LinhaCriterio(c: Gancho.Criterio) {
    val p = LocalPaleta.current
    val (icone, situacao) = when (c.estado) {
        Gancho.Estado.Bom -> Icons.Filled.CheckCircle to tr("Bom")
        Gancho.Estado.Medio -> Icons.Outlined.ErrorOutline to tr("Dá para melhorar")
        Gancho.Estado.Ruim -> Icons.Outlined.Cancel to tr("Ruim")
        Gancho.Estado.SemDado -> Icons.AutoMirrored.Outlined.HelpOutline to tr("Sem dado")
    }
    Row(Modifier.semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.Top) {
        Icon(icone, contentDescription = situacao, tint = if (c.estado == Gancho.Estado.SemDado) p.textoSuave else p.texto, modifier = Modifier.size(28.dp))
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            Row {
                Text(c.titulo, color = p.texto, fontSize = 17.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (c.maximo > 0) Text(
                    String.format(java.util.Locale.US, "%.1f/%.1f", c.pontos, c.maximo).replace('.', ',').replace("/", " " + tr("de") + " "),
                    color = p.textoSuave, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp),
                )
            }
            Text(c.resumo, color = p.textoSuave, fontSize = 15.sp, lineHeight = 20.sp)
            c.dica?.let { Text(it, color = p.texto, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp)) }
        }
    }
}

@Composable
private fun ItemPonto(texto: String, bom: Boolean) {
    val p = LocalPaleta.current
    Row(verticalAlignment = Alignment.Top) {
        Icon(if (bom) Icons.Outlined.Check else Icons.Outlined.Close, contentDescription = if (bom) tr("Bom") else tr("Ruim"), tint = p.texto, modifier = Modifier.size(18.dp))
        Text(texto, color = p.texto, fontSize = 15.sp, lineHeight = 20.sp, modifier = Modifier.padding(start = 8.dp))
    }
}
private fun copiar(ctx: Context, texto: String) {
    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(tr("Gancho"), texto))
    Toast.makeText(ctx, tr("Gancho copiado"), Toast.LENGTH_SHORT).show()
}
