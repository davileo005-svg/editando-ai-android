package ai.editando.app.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.widget.ImageView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import ai.editando.app.kit.AjusteFigurinha
import ai.editando.app.kit.FigurinhasProvider
import ai.editando.app.kit.Figurinhas
import ai.editando.app.kit.Midia
import ai.editando.app.kit.Pacotes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

/** Abre a foto do jeito certo (já virada) e não muito grande. */
private fun abrirImagem(ctx: Context, uri: Uri): Bitmap? = try {
    if (Build.VERSION.SDK_INT >= 28) {
        val fonte = android.graphics.ImageDecoder.createSource(ctx.contentResolver, uri)
        android.graphics.ImageDecoder.decodeBitmap(fonte) { dec, info, _ ->
            dec.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
            val lado = maxOf(info.size.width, info.size.height)
            if (lado > 1400) {
                val f = 1400f / lado
                dec.setTargetSize((info.size.width * f).toInt().coerceAtLeast(1), (info.size.height * f).toInt().coerceAtLeast(1))
            }
        }
    } else {
        val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, limites) }
        var amostra = 1
        while (maxOf(limites.outWidth, limites.outHeight) / amostra > 1400) amostra *= 2
        val b = ctx.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = amostra })
        }
        val giro = ctx.contentResolver.openInputStream(uri)?.use {
            when (android.media.ExifInterface(it).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1)) {
                android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f
        if (b != null && giro != 0f) {
            Bitmap.createBitmap(b, 0, 0, b.width, b.height, android.graphics.Matrix().apply { postRotate(giro) }, true)
        } else b
    }
} catch (_: Exception) {
    null
}

private fun pacoteWhatsApp(ctx: Context): String? {
    for (p in listOf("com.whatsapp", "com.whatsapp.w4b")) {
        try {
            ctx.packageManager.getPackageInfo(p, 0)
            return p
        } catch (_: Exception) {
        }
    }
    return null
}

/** Kit: figurinhas de WhatsApp a partir de uma foto ou de um vídeo. */
@Composable
fun TelaFigurinhas(aoVoltar: () -> Unit) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    val tarefa = remember { Tarefa() }
    var modo by remember { mutableStateOf("") } // "imagem" ou "video"
    var uri by remember { mutableStateOf<Uri?>(null) }
    var fonte by remember { mutableStateOf<Bitmap?>(null) }
    var duracao by remember { mutableDoubleStateOf(0.0) }
    var inicio by remember { mutableDoubleStateOf(0.0) }
    var fim by remember { mutableDoubleStateOf(3.0) }
    var ajuste by remember { mutableStateOf(AjusteFigurinha()) }
    var pacotes by remember { mutableStateOf(Pacotes.listar(ctx)) }
    var avisoWhats by remember { mutableStateOf<String?>(null) }
    var versaoLista by remember { mutableIntStateOf(0) }
    DisposableEffect(Unit) { onDispose { tarefa.resetar() } }

    val foto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u ->
        if (u != null) { modo = "imagem"; uri = u; fonte = null; ajuste = ajuste.copy(zoom = 1f, dx = 0f, dy = 0f) }
    }
    val video = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u ->
        if (u != null) { modo = "video"; uri = u; fonte = null; ajuste = ajuste.copy(zoom = 1f, dx = 0f, dy = 0f) }
    }
    val arquivoVideo = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        if (u != null) { modo = "video"; uri = u; fonte = null; ajuste = ajuste.copy(zoom = 1f, dx = 0f, dy = 0f) }
    }
    val whatsapp = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        avisoWhats = if (r.resultCode == Activity.RESULT_OK) {
            "Pronto! O pacote está no seu WhatsApp. Abra uma conversa e toque no ícone de figurinhas."
        } else {
            r.data?.getStringExtra("validation_error")?.let { "O WhatsApp não aceitou o pacote: $it" }
        }
    }

    // abre a foto, ou o vídeo (duração + imagem do começo do trecho)
    LaunchedEffect(uri) {
        val u = uri ?: return@LaunchedEffect
        if (modo == "imagem") {
            fonte = withContext(Dispatchers.IO) { abrirImagem(ctx, u) }
        } else {
            val info = withContext(Dispatchers.IO) { try { Midia.info(ctx, u) } catch (_: Exception) { null } }
            duracao = info?.duracaoS ?: 0.0
            inicio = 0.0
            fim = minOf(duracao, 3.0)
        }
    }
    LaunchedEffect(uri, inicio) {
        val u = uri ?: return@LaunchedEffect
        if (modo != "video") return@LaunchedEffect
        delay(150)
        val b = withContext(Dispatchers.IO) { Figurinhas.imagemDoVideo(ctx, u, inicio + 0.05) }
        if (b != null) fonte = b
    }

    TelaFerramenta(
        "Figurinhas",
        "Transforme uma foto ou um vídeo em figurinha do WhatsApp, no formato que quiser. Vídeo vira figurinha animada.",
        aoVoltar,
    ) {
        TituloKit("1. Escolha a foto ou o vídeo")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
            BotaoTipo(Icons.Outlined.Image, "Foto", "Figurinha parada", modo == "imagem", Modifier.weight(1f)) {
                if (!tarefa.trabalhando) foto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
            BotaoTipo(Icons.Outlined.Movie, "Vídeo", "Figurinha animada", modo == "video", Modifier.weight(1f)) {
                if (!tarefa.trabalhando) video.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
            }
        }
        Row(
            Modifier
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { if (!tarefa.trabalhando) arquivoVideo.launch(arrayOf("video/*")) }
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.FolderOpen, contentDescription = null, tint = p.textoSuave, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("O vídeo está na nuvem? Escolha pelos arquivos do celular", color = p.textoSuave, fontSize = 13.sp)
        }

        val f = fonte
        if (uri != null && f == null) {
            Text("Abrindo…", color = p.textoSuave, fontSize = 14.sp, modifier = Modifier.padding(top = 16.dp))
        }
        if (f != null) {
            TituloKit("2. Formato da figurinha")
            Pilulas(
                Figurinhas.FORMAS,
                ajuste.forma,
                explicacoes = mapOf(
                    "circulo" to "Redondinha, a mais usada.",
                    "quadrado" to "Quadrada, com a imagem preenchendo tudo.",
                    "arredondado" to "Quadrada com os cantos arredondados.",
                    "estrela" to "Em forma de estrela.",
                    "coracao" to "Em forma de coração.",
                    "hexagono" to "Hexágono, estilo adesivo.",
                    "livre" to "A imagem inteira, sem cortar, do formato que ela já é.",
                ),
            ) { ajuste = ajuste.copy(forma = it) }
            LinhaSwitch("Contorno branco", "A borda branca de figurinha de verdade", ajuste.borda) { ajuste = ajuste.copy(borda = it) }

            TituloKit("3. Ajuste")
            Text("Arraste para mudar o lugar e use dois dedos para aproximar ou afastar.", color = p.textoSuave, fontSize = 13.sp, lineHeight = 18.sp)
            PreviaFigurinha(f, ajuste, habilitado = !tarefa.trabalhando) { ajuste = it }
            if (ajuste.zoom != 1f || ajuste.dx != 0f || ajuste.dy != 0f) {
                Text(
                    "Centralizar de novo",
                    color = p.roxoTexto,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { ajuste = ajuste.copy(zoom = 1f, dx = 0f, dy = 0f) }
                        .padding(10.dp),
                )
            }
            val u = uri
            if (modo == "video" && u != null && duracao >= 0.4) {
                TituloKit("4. Trecho do vídeo (até ${Figurinhas.MAX_SEGUNDOS.toInt()} s)")
                EscolherTrecho(
                    uri = u, duracaoS = duracao, inicio = inicio, fim = fim,
                    maximoS = Figurinhas.MAX_SEGUNDOS, habilitado = !tarefa.trabalhando,
                ) { a, b -> inicio = a; fim = b }
                Aviso("O WhatsApp deixa figurinha animada com até 500 KB e sem som. Trechos curtos (2 a 3 s) ficam mais lisos e bonitos.")
            }

            when (tarefa.estado) {
                "trabalhando" -> CartaoProgresso(tarefa)
                "erro" -> CartaoErro(tarefa.erro) { tarefa.estado = "ocioso" }
                else -> BotaoPrincipal("Criar figurinha") {
                    val aj = ajuste
                    val vid = modo == "video"
                    val origem = uri ?: return@BotaoPrincipal
                    val ini = inicio
                    val fi = fim
                    tarefa.rodar({
                        tarefa.etapa(if (vid) "Fazendo a figurinha animada" else "Fazendo a figurinha")
                        val icone = Figurinhas.quadro(f, aj)
                        val dados = if (vid) {
                            Figurinhas.animada(ctx, origem, ini, fi, aj, { tarefa.progresso(it) }, { tarefa.cancelado })
                        } else {
                            Figurinhas.estatica(icone)
                        }
                        Pacotes.adicionar(ctx, dados, vid, icone)
                        icone.recycle()
                    }) {
                        pacotes = Pacotes.listar(ctx)
                        versaoLista++
                        avisoWhats = null
                    }
                }
            }
        }

        // ------------------------------------------------ pacotes
        if (pacotes.isNotEmpty()) {
            TituloKit("Seus pacotes")
            for (pac in pacotes) {
                CartaoPacote(
                    pac, versaoLista,
                    aoApagar = { arq ->
                        Pacotes.apagar(ctx, pac.id, arq)
                        pacotes = Pacotes.listar(ctx)
                        versaoLista++
                    },
                    aoAdicionar = {
                        val app = pacoteWhatsApp(ctx)
                        if (app == null) {
                            avisoWhats = "Não achei o WhatsApp neste celular."
                        } else {
                            val i = Intent("com.whatsapp.intent.action.ENABLE_STICKER_PACK").apply {
                                putExtra("sticker_pack_id", pac.id)
                                putExtra("sticker_pack_authority", FigurinhasProvider.autoridadeDe(ctx.packageName))
                                putExtra("sticker_pack_name", pac.nome)
                                setPackage(app)
                            }
                            try {
                                whatsapp.launch(i)
                            } catch (_: Exception) {
                                avisoWhats = "Seu WhatsApp não abriu a tela de figurinhas. Atualize o WhatsApp e tente de novo."
                            }
                        }
                    },
                )
            }
        }
        avisoWhats?.let { Aviso(it) }
    }
}

@Composable
private fun BotaoTipo(icone: androidx.compose.ui.graphics.vector.ImageVector, titulo: String, detalhe: String, sel: Boolean, modifier: Modifier, aoClicar: () -> Unit) {
    val p = LocalPaleta.current
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (sel) p.roxoClaro else p.superficie)
            .border(if (sel) 2.dp else 1.dp, if (sel) p.roxo else p.borda, RoundedCornerShape(16.dp))
            .clickable(onClick = aoClicar)
            .padding(14.dp),
    ) {
        Icon(icone, contentDescription = null, tint = p.roxo, modifier = Modifier.size(28.dp))
        Spacer(Modifier.height(6.dp))
        Text(titulo, color = p.texto, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text(detalhe, color = p.textoSuave, fontSize = 13.sp)
    }
}

/** Fundo xadrez (mostra o que é transparente na figurinha). */
@Composable
private fun Xadrez(modifier: Modifier) {
    Canvas(modifier) {
        val q = 14.dp.toPx()
        drawRect(Color(0xFFF2F2F2))
        var y = 0f
        var linha = 0
        while (y < size.height) {
            var x = if (linha % 2 == 0) 0f else q
            while (x < size.width) {
                drawRect(Color(0xFFDADADA), Offset(x, y), Size(q, q))
                x += 2 * q
            }
            y += q
            linha++
        }
    }
}

@Composable
private fun PreviaFigurinha(fonte: Bitmap, ajuste: AjusteFigurinha, habilitado: Boolean, aoMudar: (AjusteFigurinha) -> Unit) {
    val atual = androidx.compose.runtime.rememberUpdatedState(ajuste)
    val resultado = remember(fonte, ajuste) { Figurinhas.quadro(fonte, ajuste) }
    Box(
        Modifier
            .padding(top = 10.dp)
            .fillMaxWidth(0.8f)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, LocalPaleta.current.borda, RoundedCornerShape(20.dp))
            .pointerInput(habilitado) {
                if (!habilitado) return@pointerInput
                detectTransformGestures { _, pan, zoom, _ ->
                    val a = atual.value
                    val lado = size.width.toFloat().coerceAtLeast(1f)
                    aoMudar(
                        a.copy(
                            zoom = (a.zoom * zoom).coerceIn(0.4f, 5f),
                            dx = (a.dx + pan.x / lado).coerceIn(-1f, 1f),
                            dy = (a.dy + pan.y / lado).coerceIn(-1f, 1f),
                        ),
                    )
                }
            },
    ) {
        Xadrez(Modifier.fillMaxSize())
        Image(resultado.asImageBitmap(), contentDescription = "Prévia da figurinha", modifier = Modifier.fillMaxSize())
    }
}

/** Mostra uma figurinha do pacote (as animadas mexendo, a partir do Android 9). */
@Composable
private fun MiniFigurinha(arquivo: File, animada: Boolean, modifier: Modifier) {
    AndroidView(
        factory = { c -> ImageView(c).apply { scaleType = ImageView.ScaleType.FIT_CENTER } },
        update = { v ->
            if (v.tag == arquivo.path) return@AndroidView
            v.tag = arquivo.path
            try {
                if (animada && Build.VERSION.SDK_INT >= 28) {
                    val d = android.graphics.ImageDecoder.decodeDrawable(android.graphics.ImageDecoder.createSource(arquivo))
                    v.setImageDrawable(d)
                    (d as? android.graphics.drawable.AnimatedImageDrawable)?.start()
                } else {
                    v.setImageBitmap(BitmapFactory.decodeFile(arquivo.path))
                }
            } catch (_: Exception) {
            }
        },
        modifier = modifier,
    )
}

@Composable
private fun CartaoPacote(pac: Pacotes.Pacote, versao: Int, aoApagar: (String) -> Unit, aoAdicionar: () -> Unit) {
    val p = LocalPaleta.current
    var apagando by remember(versao) { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(p.superficie)
            .border(1.dp, p.borda, RoundedCornerShape(18.dp))
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(pac.nome, color = p.texto, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text("${pac.arquivos.size} de ${Pacotes.MAXIMO} figurinhas", color = p.textoSuave, fontSize = 13.sp)
            }
            Text(
                if (apagando) "Pronto" else "Apagar",
                color = p.roxoTexto,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { apagando = !apagando }.padding(8.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        for (linha in pac.arquivos.chunked(4)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                for (arq in linha) {
                    Box(Modifier.weight(1f).aspectRatio(1f)) {
                        MiniFigurinha(File(pac.pasta, arq), pac.animado, Modifier.fillMaxSize())
                        if (apagando) {
                            Box(
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFE5383B))
                                    .clickable { aoApagar(arq) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Outlined.Close, contentDescription = "Apagar", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                repeat(4 - linha.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        val falta = Pacotes.MINIMO - pac.arquivos.size
        if (falta > 0) {
            Text(
                "Faça mais $falta ${if (falta == 1) "figurinha" else "figurinhas"} para colocar no WhatsApp (ele só aceita pacotes com pelo menos 3).",
                color = p.textoSuave, fontSize = 13.sp, lineHeight = 18.sp,
            )
        }
        BotaoPrincipal("Adicionar ao WhatsApp", habilitado = falta <= 0, aoClicar = aoAdicionar)
    }
}
