package ai.editando.app.ui

import ai.editando.app.tr

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TelaHistorico(aoNovoVideo: () -> Unit, aoReeditar: (String) -> Unit = {}, aoContinuar: (String) -> Unit = {}) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    var lista by remember { mutableStateOf(Historico.listar(ctx)) }
    var apagar by remember { mutableStateOf<VideoSalvo?>(null) }

    Column(Modifier.fillMaxSize()) {
        Cabecalho(tr("Histórico"), tr("Os vídeos que você editar aparecem aqui."))
        FaixaRascunhos(aoAbrir = aoContinuar)

        if (lista.isEmpty()) {
            Vazio(aoNovoVideo)
        } else {
            LazyColumn(
                Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(lista, key = { it.uri }) { v ->
                    ItemVideo(
                        v,
                        podeReeditar = ProjetosSalvos.existe(ctx, v.uri),
                        aoAssistir = { assistirVideo(ctx, v.uri) },
                        aoReeditar = { aoReeditar(v.uri) },
                        aoCompartilhar = { compartilharVideo(ctx, v.uri) },
                        aoApagar = { apagar = v },
                    )
                }
            }
        }
    }

    apagar?.let { v ->
        AlertDialog(
            onDismissRequest = { apagar = null },
            title = { Text(tr("Apagar vídeo?")) },
            text = { Text(tr("O vídeo sai do histórico e da galeria. Não dá para desfazer.")) },
            confirmButton = {
                TextButton(onClick = {
                    Historico.remover(ctx, v)
                    ProjetosSalvos.apagar(ctx, v.uri)
                    lista = Historico.listar(ctx)
                    apagar = null
                }) { Text(tr("Apagar"), color = p.erroTexto) }
            },
            dismissButton = { TextButton(onClick = { apagar = null }) { Text(tr("Cancelar"), color = p.roxoTexto) } },
            containerColor = p.superficie,
            titleContentColor = p.texto,
            textContentColor = p.textoSuave,
        )
    }
}

@Composable
private fun ItemVideo(
    v: VideoSalvo,
    podeReeditar: Boolean,
    aoAssistir: () -> Unit,
    aoReeditar: () -> Unit,
    aoCompartilhar: () -> Unit,
    aoApagar: () -> Unit,
) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    val miniatura by produceState<Bitmap?>(null, v.uri) {
        value = withContext(Dispatchers.IO) {
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(ctx, Uri.parse(v.uri))
                r.getFrameAtTime(1_000_000)?.let { b ->
                    Bitmap.createScaledBitmap(b, 180, (180f * b.height / b.width).toInt().coerceAtLeast(1), true)
                }
            } catch (_: Exception) {
                null
            } finally {
                r.release()
            }
        }
    }
    val estilo = estiloPorId(v.estilo)
    val data = SimpleDateFormat(tr("dd/MM 'às' HH:mm"), Locale("pt", "BR")).format(Date(v.data))
    val dur = "%d:%02d".format(v.duracaoMs / 60000, (v.duracaoMs / 1000) % 60)

    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(p.superficie)
            .clickable { aoAssistir() }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(width = 64.dp, height = 84.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(FundoExemplo),
            contentAlignment = Alignment.Center,
        ) {
            miniatura?.let {
                Image(it.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
            Icon(
                Icons.Outlined.PlayArrow,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(3.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                tr("Vídeo {0}", estilo.nome),
                color = p.texto,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(data, color = p.textoSuave, fontSize = 13.sp)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Etiqueta(dur)
                Spacer(Modifier.width(6.dp))
                Etiqueta(v.formato)
            }
            if (podeReeditar) {
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(p.roxo)
                        .clickable { aoReeditar() }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(tr("Reeditar"), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        IconButton(onClick = aoCompartilhar) {
            Icon(Icons.Outlined.Share, contentDescription = tr("Compartilhar"), tint = p.roxoTexto)
        }
        IconButton(onClick = aoApagar) {
            Icon(Icons.Outlined.DeleteOutline, contentDescription = tr("Apagar"), tint = p.textoSuave)
        }
    }
}

@Composable
private fun Etiqueta(texto: String) {
    val p = LocalPaleta.current
    Text(
        texto,
        color = p.roxoTexto,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(p.roxoClaro)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

@Composable
private fun Vazio(aoNovoVideo: () -> Unit) {
    val p = LocalPaleta.current
    Column(
        Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            Icons.Outlined.VideoLibrary,
            contentDescription = null,
            tint = p.roxoTexto,
            modifier = Modifier
                .clip(CircleShape)
                .background(p.roxoClaro)
                .padding(20.dp)
                .size(36.dp),
        )
        Spacer(Modifier.height(16.dp))
        Text(tr("Nenhum vídeo ainda"), color = p.texto, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text(
            tr("Quando você exportar um vídeo, ele fica guardado aqui para assistir, compartilhar ou apagar."),
            color = p.textoSuave,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp,
        )
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = aoNovoVideo,
            colors = ButtonDefaults.buttonColors(containerColor = p.roxo, contentColor = Color.White),
        ) { Text(tr("Editar meu primeiro vídeo")) }
    }
}
