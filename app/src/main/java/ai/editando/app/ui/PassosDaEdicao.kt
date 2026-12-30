package ai.editando.app.ui

import ai.editando.app.Whisper
import ai.editando.app.tr
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.collectLatest
import org.json.JSONObject

/**
 * O "Desfazer" do editor: guarda como a edição estava antes de cada mudança.
 *
 * Não precisa avisar quando algo muda: ele olha o projeto inteiro e, quando a pessoa para de mexer, guarda um passo.
 * Arrastar um controle conta como uma mudança só.
 */
class PassosDaEdicao(private val pr: Projeto) {
    private class Passo(val opcoes: String, val chave: String, val palavras: List<Whisper.Palavra>?)

    private val passados = ArrayDeque<Passo>()
    private val futuros = ArrayDeque<Passo>()
    private var agora: Passo? = null

    var podeDesfazer by mutableStateOf(false)
        private set
    var podeRefazer by mutableStateOf(false)
        private set

    private fun foto(): Passo {
        val o = pr.paraJson()
        val opcoes = o.toString()
        // o que o app calcula sozinho (a música sorteada, a batida dela) não é uma mudança da pessoa
        DO_APP.forEach { o.remove(it) }
        return Passo(opcoes, o.toString(), pr.palavras)
    }

    private fun igual(a: Passo, b: Passo) = a.chave == b.chave && a.palavras == b.palavras

    private fun avisar() {
        podeDesfazer = passados.isNotEmpty()
        podeRefazer = futuros.isNotEmpty()
    }

    /** Começa do zero: outro vídeo, outra história. */
    fun recomecar() {
        passados.clear()
        futuros.clear()
        agora = foto()
        avisar()
    }

    /** Guarda como está, se mudou alguma coisa desde a última vez. */
    fun guardar() {
        val nova = foto()
        val antes = agora
        if (antes == null || igual(antes, nova)) { agora = nova; return }
        passados.addLast(antes)
        while (passados.size > MAXIMO) passados.removeFirst()
        futuros.clear()
        agora = nova
        avisar()
    }

    private fun aplicar(p: Passo) {
        pr.deJson(JSONObject(p.opcoes))
        pr.palavras = p.palavras
        agora = p
        avisar()
    }

    fun desfazer() {
        // a última mudança pode ter acabado de acontecer e ainda não ter sido guardada
        guardar()
        val volta = passados.removeLastOrNull() ?: return
        agora?.let { futuros.addLast(it) }
        aplicar(volta)
    }

    fun refazer() {
        guardar()
        val vai = futuros.removeLastOrNull() ?: return
        agora?.let { passados.addLast(it) }
        aplicar(vai)
    }

    companion object {
        private const val MAXIMO = 60
        private val DO_APP = listOf("faixaSorteada", "bpmMusica", "faseMusica")
    }
}

/** Acompanha as mudanças enquanto o editor está aberto. [video] novo recomeça a história. */
@Composable
fun AcompanharHistorico(h: PassosDaEdicao, pr: Projeto, video: String?) {
    val pronto = video != null && !pr.reconhecendo && pr.videoTranscrito == video && pr.palavras != null
    LaunchedEffect(h, video, pronto) {
        if (!pronto) return@LaunchedEffect
        // deixa a edição automática assentar antes de marcar o ponto de partida
        kotlinx.coroutines.delay(250)
        h.recomecar()
        snapshotFlow { pr.paraJson().toString() to pr.palavras }.collectLatest {
            kotlinx.coroutines.delay(450)
            h.guardar()
        }
    }
}

/** "Voltar" escrito, com a seta. Só a seta não dizia para onde ela levava. */
@Composable
fun BotaoVoltar(texto: String, aoClicar: () -> Unit) {
    val p = LocalPaleta.current
    Row(
        Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = aoClicar).heightIn(min = 48.dp).padding(start = 8.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null, tint = p.texto, modifier = Modifier.size(24.dp))
        Text(texto, color = p.texto, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, modifier = Modifier.padding(start = 6.dp))
    }
}

/** Desfazer e Refazer: o desenho e o nome embaixo. */
@Composable
fun BotaoPasso(icone: ImageVector, nome: String, ligado: Boolean, aoClicar: () -> Unit) {
    val p = LocalPaleta.current
    val cor = if (ligado) p.texto else p.textoSuave.copy(alpha = 0.45f)
    Column(
        Modifier.clip(RoundedCornerShape(12.dp)).clickable(enabled = ligado, role = Role.Button, onClick = aoClicar).heightIn(min = 48.dp).widthIn(min = 56.dp).padding(horizontal = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icone, contentDescription = null, tint = cor, modifier = Modifier.size(22.dp))
        Text(nome, color = cor, fontSize = 12.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
    }
}
