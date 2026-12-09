package ai.editando.app.ui

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.editando.app.Preferencias
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** O que cada estilo liga por padrão (igual ao PADROES do pipeline.py do PC). */
data class Estilo(
    val id: String,
    val nome: String,
    val descricao: String,
    val cor: Color,
    val pausas: Boolean,
    val acelerar: Boolean,
    val zoom: Boolean,
    val sfx: Boolean,
)

val ESTILOS = listOf(
    Estilo("viral", "Viral", "Legenda palavra por palavra, cortes secos e efeitos", CorEstilo.Viral, true, true, true, true),
    Estilo("cinematografico", "Cinematográfico", "Ritmo calmo, zoom suave e barras de cinema", CorEstilo.Cinematografico, false, false, true, false),
    Estilo("podcast", "Podcast", "Frase inteira em caixa, voz limpa e nivelada", CorEstilo.Podcast, true, false, true, false),
    Estilo("publicitario", "Publicitário", "Palavras de oferta em destaque e efeitos", CorEstilo.Publicitario, true, false, true, true),
    Estilo("clean", "Clean", "Discreto, sem efeitos, entrada e saída suaves", CorEstilo.Clean, true, false, false, false),
)

@Composable
fun TelaEditar(prefs: Preferencias) {
    val p = LocalPaleta.current
    val contexto = LocalContext.current

    var video by rememberSaveable { mutableStateOf<String?>(null) }
    var miniatura by remember { mutableStateOf<Bitmap?>(null) }
    var duracao by remember { mutableStateOf("") }

    var estiloId by rememberSaveable { mutableStateOf("viral") }
    val estilo = ESTILOS.first { it.id == estiloId }
    var legendas by rememberSaveable { mutableStateOf(true) }
    var pausas by rememberSaveable { mutableStateOf(estilo.pausas) }
    var acelerar by rememberSaveable { mutableStateOf(estilo.acelerar) }
    var zoom by rememberSaveable { mutableStateOf(estilo.zoom) }
    var sfx by rememberSaveable { mutableStateOf(estilo.sfx) }
    var aviso by remember { mutableStateOf(false) }

    val escolher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) video = uri.toString()
    }
    fun abrirGaleria() = escolher.launch(
        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
    )

    LaunchedEffect(video) {
        val atual = video ?: return@LaunchedEffect
        withContext(Dispatchers.IO) {
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(contexto, Uri.parse(atual))
                miniatura = r.getFrameAtTime(1_000_000)
                val ms = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                duracao = "%d:%02d".format(ms / 60000, (ms / 1000) % 60)
            } catch (_: Exception) {
                miniatura = null
                duracao = ""
            } finally {
                r.release()
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
    ) {
        Cabecalho("Novo vídeo", "Escolha o vídeo, o estilo e toque em Editar.")

        Column(Modifier.padding(horizontal = 16.dp)) {
            TituloSecao("1. Vídeo")
            if (video == null) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(p.roxoClaro)
                        .border(1.5.dp, p.roxo.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                        .clickable { abrirGaleria() }
                        .padding(vertical = 34.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        Icons.Outlined.AddCircleOutline,
                        contentDescription = null,
                        tint = p.roxoTexto,
                        modifier = Modifier.size(40.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("Escolher vídeo da galeria", color = p.roxoTexto, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text("Vertical ou horizontal, até 10 minutos", color = p.textoSuave, fontSize = 13.sp)
                }
            } else {
                Cartao {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(width = 64.dp, height = 96.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.Black),
                        ) {
                            miniatura?.let {
                                Image(
                                    it.asImageBitmap(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Vídeo escolhido", color = p.texto, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            if (duracao.isNotEmpty()) {
                                Text("Duração: $duracao", color = p.textoSuave, fontSize = 14.sp)
                            }
                        }
                        TextButton(onClick = { abrirGaleria() }) {
                            Icon(Icons.Outlined.SwapHoriz, contentDescription = null, tint = p.roxoTexto)
                            Spacer(Modifier.width(4.dp))
                            Text("Trocar", color = p.roxoTexto)
                        }
                    }
                }
            }

            TituloSecao("2. Estilo")
        }

        Row(
            Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ESTILOS.forEach { e ->
                val ativo = e.id == estiloId
                Column(
                    Modifier
                        .width(150.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (ativo) e.cor.copy(alpha = if (p.escuro) 0.22f else 0.12f) else p.superficie)
                        .border(
                            BorderStroke(if (ativo) 2.dp else 1.dp, if (ativo) e.cor else p.borda),
                            RoundedCornerShape(16.dp),
                        )
                        .clickable {
                            estiloId = e.id
                            pausas = e.pausas; acelerar = e.acelerar; zoom = e.zoom; sfx = e.sfx
                        }
                        .padding(14.dp),
                ) {
                    Box(
                        Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(e.cor),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(e.nome, color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(e.descricao, color = p.textoSuave, fontSize = 12.sp, lineHeight = 16.sp, minLines = 3)
                }
            }
        }

        Column(Modifier.padding(horizontal = 16.dp)) {
            TituloSecao("3. Opções")
            Cartao {
                Opcao("Legendas animadas", "Palavra por palavra, no visual do estilo", legendas) { legendas = it }
                Divisor()
                Opcao("Cortar pausas", "Tira silêncios e \"éé...\"", pausas) { pausas = it }
                Divisor()
                Opcao("Acelerar 1,2x", "Deixa a fala mais dinâmica", acelerar) { acelerar = it }
                Divisor()
                Opcao("Zoom e enquadramento", "Troca o enquadramento no ritmo da fala", zoom) { zoom = it }
                Divisor()
                Opcao("Efeitos sonoros", "Whoosh e swish nas transições", sfx) { sfx = it }
            }

            Spacer(Modifier.height(22.dp))
            Button(
                onClick = { aviso = true },
                enabled = video != null,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = p.roxo,
                    contentColor = Color.White,
                    disabledContainerColor = p.borda,
                    disabledContentColor = p.textoSuave,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) {
                Text(
                    if (video == null) "Escolha um vídeo para editar" else "Editar vídeo",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }

    if (aviso) {
        AlertDialog(
            onDismissRequest = { aviso = false },
            confirmButton = { TextButton(onClick = { aviso = false }) { Text("Entendi", color = p.roxoTexto) } },
            title = { Text("Versão de teste das telas") },
            text = {
                Text(
                    "Esta versão é para aprovar as telas. A edição de verdade " +
                        "(legendas, cortes, 1,2x e efeitos) entra na próxima versão de teste.",
                )
            },
            containerColor = p.superficie,
            titleContentColor = p.texto,
            textContentColor = p.textoSuave,
        )
    }
}

@Composable
private fun Opcao(titulo: String, descricao: String, ligado: Boolean, aoMudar: (Boolean) -> Unit) {
    val p = LocalPaleta.current
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { aoMudar(!ligado) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(titulo, color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(descricao, color = p.textoSuave, fontSize = 13.sp)
        }
        Switch(
            checked = ligado,
            onCheckedChange = aoMudar,
            colors = SwitchDefaults.colors(
                checkedTrackColor = p.roxo,
                checkedThumbColor = Color.White,
                uncheckedTrackColor = p.borda,
                uncheckedThumbColor = p.bordaCampo,
                uncheckedBorderColor = p.bordaCampo,
            ),
        )
    }
}

@Composable
fun Divisor() {
    HorizontalDivider(color = LocalPaleta.current.borda, modifier = Modifier.padding(vertical = 4.dp))
}
