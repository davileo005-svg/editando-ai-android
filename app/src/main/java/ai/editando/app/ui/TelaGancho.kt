package ai.editando.app.ui

import ai.editando.app.tr

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.editando.app.Preferencias
import ai.editando.app.kit.Gancho
import ai.editando.app.kit.GanchoTexto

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

    TelaFerramenta(
        titulo = tr("Nota do Gancho"),
        subtitulo = tr("Descubra se os 3 primeiros segundos do seu vídeo seguram quem está rolando o feed, e receba ganchos prontos para regravar."),
        aoVoltar = { if (tarefa.trabalhando) { tarefa.cancelar(); try { ai.editando.app.Whisper.cancelar() } catch (_: Throwable) {} }; aoVoltar() },
    ) {
        val u = uri
        if (u != null) when (tarefa.estado) {
            "trabalhando" -> { CartaoProgresso(tarefa); return@TelaFerramenta }
            "erro" -> { CartaoErro(tarefa.erro) { analisar(u) }; return@TelaFerramenta }
        }
        val r = resultado
        if (u == null || r == null) {
            TituloKit(tr("Escolha o vídeo"))
            EscolherArquivo(aceitaAudio = false) { uri = it; analisar(it) }
            Aviso(tr("O app olha: se você começa falando logo, se a primeira frase cria curiosidade, se a imagem se mexe, se tem texto na tela, se seu rosto aparece e o volume da voz. Funciona sem internet."))
            return@TelaFerramenta
        }


        // Nota
        Cartao(Modifier.padding(top = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AnelNota(r.nota)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(r.veredito, color = p.texto, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(
                        when {
                            r.nota >= 8 -> tr("Os primeiros segundos estão prendendo bem.")
                            r.nota >= 6 -> tr("Tem coisa boa, mas dá para segurar mais gente.")
                            else -> tr("Muita gente deve rolar o feed antes do seu vídeo engrenar.")
                        },
                        color = p.textoSuave, fontSize = 13.sp, lineHeight = 18.sp,
                    )
                }
                r.miniatura?.let {
                    Spacer(Modifier.width(10.dp))
                    Image(
                        it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop,
                        modifier = Modifier.size(width = 54.dp, height = 96.dp).clip(RoundedCornerShape(10.dp)),
                    )
                }
            }
        }

        // Critérios
        TituloKit(tr("O que eu olhei"))
        Cartao {
            r.criterios.forEachIndexed { idx, c ->
                if (idx > 0) Spacer(Modifier.height(14.dp))
                LinhaCriterio(c)
            }
        }

        // Primeira frase
        if (r.primeiraFrase.isNotBlank()) {
            TituloKit(tr("Sua primeira frase"))
            Cartao {
                Text("“" + r.primeiraFrase + "”", color = p.texto, fontSize = 16.sp, fontStyle = FontStyle.Italic, lineHeight = 22.sp)
                if (r.bonsFrase.isNotEmpty() || r.ruinsFrase.isNotEmpty()) Spacer(Modifier.height(10.dp))
                r.bonsFrase.forEach { ItemPonto(it, true) }
                r.ruinsFrase.forEach { ItemPonto(it, false) }
            }
        }

        // Ganchos para regravar
        TituloKit(tr("Ganchos para regravar"))
        Cartao {
            Text(tr("Sobre o que é o seu vídeo?"), color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(tr("Escreva como uma ação. Ex.: editar vídeo no celular, fazer pão caseiro."), color = p.textoSuave, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = tema,
                onValueChange = { tema = it.take(60) },
                singleLine = true,
                prefix = { Text(tr("Ensinar a "), color = p.textoSuave) },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = p.roxo, unfocusedBorderColor = p.bordaCampo,
                    focusedTextColor = p.texto, unfocusedTextColor = p.texto, cursorColor = p.roxo,
                ),
            )
            val sugestoes = GanchoTexto.sugerir(tema)
            if (sugestoes.isEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(tr("Escreva o assunto acima para ver os ganchos."), color = p.textoSuave, fontSize = 13.sp)
            }
            sugestoes.forEach { s ->
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text(s.texto, color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 21.sp)
                        Text(s.porque, color = p.textoSuave, fontSize = 13.sp, lineHeight = 18.sp)
                    }
                    IconButton(onClick = { copiar(ctx, s.texto) }) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = tr("Copiar"), tint = p.roxoTexto)
                    }
                }
            }
        }
        Aviso(tr("Dica: grave o gancho novo e cole no começo do vídeo. Use \"Título\" e \"Legendas\" no editor para ele aparecer escrito também."))

        BotaoPrincipal(tr("Analisar outro vídeo")) { uri = null; resultado = null; tarefa.estado = "ocioso" }
    }
}

@Composable
private fun AnelNota(nota: Double) {
    val p = LocalPaleta.current
    val cor = when { nota >= 8 -> Color(0xFF16B374); nota >= 6 -> Color(0xFFF59E0B); else -> Color(0xFFEF4444) }
    Box(Modifier.size(84.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val e = 9.dp.toPx()
            drawArc(p.borda, -90f, 360f, false, Offset(e / 2, e / 2), Size(size.width - e, size.height - e), style = Stroke(e))
            drawArc(cor, -90f, (360f * nota / 10f).toFloat(), false, Offset(e / 2, e / 2), Size(size.width - e, size.height - e), style = Stroke(e, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(String.format(java.util.Locale.US, "%.1f", nota).replace('.', ','), color = p.texto, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            Text(tr("de 10"), color = p.textoSuave, fontSize = 11.sp)
        }
    }
}

@Composable
private fun LinhaCriterio(c: Gancho.Criterio) {
    val p = LocalPaleta.current
    val (icone, cor) = when (c.estado) {
        Gancho.Estado.Bom -> Icons.Outlined.CheckCircle to Color(0xFF16B374)
        Gancho.Estado.Medio -> Icons.Outlined.ReportProblem to Color(0xFFF59E0B)
        Gancho.Estado.Ruim -> Icons.Outlined.RemoveCircleOutline to Color(0xFFEF4444)
        Gancho.Estado.SemDado -> Icons.AutoMirrored.Outlined.HelpOutline to p.textoSuave
    }
    Row(verticalAlignment = Alignment.Top) {
        Icon(icone, contentDescription = null, tint = cor, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(c.titulo, color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                if (c.maximo > 0) {
                    Text(
                        String.format(java.util.Locale.US, "%.1f/%.1f", c.pontos, c.maximo).replace('.', ',').replace("/", " de "),
                        color = p.textoSuave, fontSize = 12.sp,
                    )
                }
            }
            Text(c.resumo, color = p.textoSuave, fontSize = 13.sp, lineHeight = 18.sp)
            c.dica?.let {
                Row(Modifier.padding(top = 4.dp).clip(RoundedCornerShape(8.dp)).background(p.roxoClaro).padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Outlined.Lightbulb, contentDescription = null, tint = p.roxoTexto, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(it, color = p.roxoTexto, fontSize = 13.sp, lineHeight = 18.sp)
                }
            }
        }
    }
}

@Composable
private fun ItemPonto(texto: String, bom: Boolean) {
    val p = LocalPaleta.current
    Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.Top) {
        Box(
            Modifier.padding(top = 6.dp).size(8.dp).clip(CircleShape)
                .background(if (bom) Color(0xFF16B374) else Color(0xFFEF4444)),
        )
        Spacer(Modifier.width(8.dp))
        Text(texto, color = p.texto, fontSize = 14.sp, lineHeight = 19.sp)
    }
}

private fun copiar(ctx: Context, texto: String) {
    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(tr("Gancho"), texto))
    Toast.makeText(ctx, tr("Gancho copiado"), Toast.LENGTH_SHORT).show()
}
