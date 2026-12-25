package ai.editando.app.ui

import ai.editando.app.tr

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.NotificationCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import ai.editando.app.Atualizacao
import ai.editando.app.Audio
import ai.editando.app.Preferencias
import ai.editando.app.R
import ai.editando.app.Whisper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

// ------------------------------------------------------------------ avisar novidades

private fun temPermissaoNotificar(ctx: Context) = Build.VERSION.SDK_INT < 33 ||
    ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

/** Notificação "nova versão" (uma vez por versão). */
fun avisarNovidade(ctx: Context, prefs: Preferencias, numero: Long, nome: String) {
    try {
        if (!prefs.ligado("notif_novidades", true) || !temPermissaoNotificar(ctx)) return
        val sp = ctx.getSharedPreferences("avisos", Context.MODE_PRIVATE)
        if (sp.getLong("versao_avisada", 0L) >= numero) return
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(NotificationChannel("novidades", "Novidades do app", NotificationManager.IMPORTANCE_DEFAULT))
        }
        val abrir = PendingIntent.getActivity(
            ctx, 1,
            ctx.packageManager.getLaunchIntentForPackage(ctx.packageName) ?: Intent(),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(ctx, "novidades")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(tr("Nova versão do Editando.ai"))
            .setContentText(nome + tr(" chegou com novidades."))
            .setContentIntent(abrir)
            .setAutoCancel(true)
            .build()
        nm.notify(2, n)
        sp.edit().putLong("versao_avisada", numero).apply()
    } catch (_: Exception) {
    }
}

/** Confere novidades a cada 12 horas, mesmo com o app fechado. */
class VerificarNovidades(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        // As atualizações agora são pela Play Store (o app não procura mais versões no GitHub).
        return Result.success()
    }
}

fun agendarNovidades(ctx: Context, ligado: Boolean) {
    try {
        val wm = WorkManager.getInstance(ctx)
        if (ligado) {
            val pedido = PeriodicWorkRequestBuilder<VerificarNovidades>(12, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            wm.enqueueUniquePeriodicWork("novidades", ExistingPeriodicWorkPolicy.KEEP, pedido)
        } else {
            wm.cancelUniqueWork("novidades")
        }
    } catch (_: Exception) {
    }
}

/** Pede a permissão de notificação uma vez (Android 13+). */
@Composable
fun PedirNotificacoes(prefs: Preferencias) {
    val ctx = LocalContext.current
    val pedir = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT < 33) return@LaunchedEffect
        val sp = ctx.getSharedPreferences("avisos", Context.MODE_PRIVATE)
        val quer = prefs.ligado("notif_novidades", true) || prefs.ligado("notif_pronto", true)
        if (quer && !sp.getBoolean("pediu_notif", false) && !temPermissaoNotificar(ctx)) {
            sp.edit().putBoolean("pediu_notif", true).apply()
            pedir.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

// ------------------------------------------------------------------ recentes

@Composable
fun RecentesInicio(aoVerHistorico: () -> Unit) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    val lista = remember { Historico.listar(ctx).take(3) }
    if (lista.isEmpty()) {
        Cartao(Modifier.padding(horizontal = 16.dp), aoClicar = aoVerHistorico) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.VideoLibrary, contentDescription = null, tint = p.roxoTexto)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(tr("Nenhum vídeo ainda"), color = p.texto, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    Text(tr("Seus vídeos editados ficam aqui."), color = p.textoSuave, fontSize = 13.sp)
                }
            }
        }
        return
    }
    Cartao(Modifier.padding(horizontal = 16.dp)) {
        lista.forEachIndexed { i, v ->
            if (i > 0) Divisor()
            LinhaRecente(v)
        }
        TextButton(onClick = aoVerHistorico, modifier = Modifier.align(Alignment.End)) {
            Text(tr("Ver todos"), color = p.roxoTexto, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun LinhaRecente(v: VideoSalvo) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    val miniatura by produceState<Bitmap?>(null, v.uri) {
        value = withContext(Dispatchers.IO) {
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(ctx, Uri.parse(v.uri))
                r.getFrameAtTime(1_000_000)?.let { b ->
                    Bitmap.createScaledBitmap(b, 140, (140f * b.height / b.width).toInt().coerceAtLeast(1), true)
                }
            } catch (_: Exception) {
                null
            } finally {
                r.release()
            }
        }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { assistirVideo(ctx, v.uri) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(width = 44.dp, height = 58.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(FundoExemplo),
            contentAlignment = Alignment.Center,
        ) {
            miniatura?.let { Image(it.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
            Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(tr("Vídeo ") + estiloPorId(v.estilo).nome, color = p.texto, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(
                SimpleDateFormat(tr("dd/MM 'às' HH:mm"), Locale("pt", "BR")).format(Date(v.data)) + "  •  " +
                    "%d:%02d".format(v.duracaoMs / 60000, (v.duracaoMs / 1000) % 60),
                color = p.textoSuave,
                fontSize = 13.sp,
            )
        }
    }
}

// ------------------------------------------------------------------ prévia de verdade

/** Reconhece a fala uma vez para mostrar a prévia real. A exportação reaproveita o resultado. */
@Composable
fun BotaoPreviaReal(projeto: Projeto, prefs: Preferencias, video: String) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    val escopo = rememberCoroutineScope()
    var estado by remember(video) { mutableStateOf("parado") }
    var erro by remember { mutableStateOf("") }
    if (projeto.videoTranscrito == video && projeto.palavras != null) return

    var ouvindo by remember(video) { mutableStateOf(false) }

    // Começa a reconhecer a fala (sozinho, logo depois de escolher o vídeo, ou pelo botão).
    fun comecar() {
            estado = "rodando"
            erro = ""
            projeto.etapaFala = tr("Lendo o áudio do vídeo")
            projeto.progressoFala = 0f
            projeto.reconhecendo = true
            escopo.launch {
                try {
                    val palavras = withContext(Dispatchers.IO) {
                        // guarda o áudio no projeto: a exportação usa sem ler de novo
                        val audio = Audio.deUri(ctx, Uri.parse(video), 16000).also { projeto.cacheAudio = video to it }
                        Whisper.transcreverPalavras(
                            ctx, audio, prefs.texto("idioma", ai.editando.app.Idioma.atual), true,
                            aoBaixar = {
                                projeto.etapaFala = tr("Baixando o reconhecimento de voz (só na primeira vez)")
                                projeto.progressoFala = it
                            },
                            aoComecar = {
                                projeto.etapaFala = tr("Reconhecendo a fala")
                                projeto.progressoFala = 0f
                                ouvindo = true
                            },
                            corrigir = prefs.ligado("leg_corrigir", true),
                        )
                    }
                    projeto.palavras = palavras
                    projeto.videoTranscrito = video
                    estado = "pronto"
                } catch (e: Throwable) {
                    erro = tr("Não deu para gerar a prévia: ") + (e.message ?: e.javaClass.simpleName)
                    estado = "erro"
                } finally {
                    projeto.reconhecendo = false
                    ouvindo = false
                }
            }
    }

    LaunchedEffect(video) {
        if (estado == "parado") comecar()
    }

    // o aviso com o progresso fica em cima da prévia (AvisoCarregando)
    LaunchedEffect(estado) {
        while (estado == "rodando") {
            if (ouvindo) {
                try {
                    projeto.progressoFala = Whisper.progresso() / 100f
                } catch (_: Throwable) {
                }
            }
            delay(300)
        }
    }

    if (estado == "rodando" || estado == "parado") return
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
                if (estado == "erro") Text(erro, color = p.erroTexto, fontSize = 13.sp)
                Button(
                    onClick = { comecar() },
                    colors = ButtonDefaults.buttonColors(containerColor = p.roxo, contentColor = Color.White),
                    shape = RoundedCornerShape(50),
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(tr("Ver prévia com legendas"), fontWeight = FontWeight.SemiBold)
                }
    }
}

/**
 * Enquanto o app reconhece a fala não dá para ver a edição ao vivo: este aviso cobre a prévia,
 * diz para esperar e mostra quanto falta.
 */
@Composable
fun AvisoCarregando(projeto: Projeto, modifier: Modifier = Modifier) {
    val pc = (projeto.progressoFala * 100).toInt().coerceIn(0, 100)
    val anda by androidx.compose.animation.core.animateFloatAsState(projeto.progressoFala.coerceIn(0f, 1f), label = "fala")
    Box(modifier.background(Color.Black.copy(alpha = 0.72f)), contentAlignment = Alignment.Center) {
        Column(Modifier.padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center) {
                if (pc > 0) androidx.compose.material3.CircularProgressIndicator(
                    progress = { anda }, color = Color.White, trackColor = Color.White.copy(alpha = 0.22f),
                    strokeWidth = 5.dp, modifier = Modifier.size(68.dp),
                ) else androidx.compose.material3.CircularProgressIndicator(
                    color = Color.White, trackColor = Color.White.copy(alpha = 0.22f), strokeWidth = 5.dp, modifier = Modifier.size(68.dp),
                )
                if (pc > 0) Text("$pc%", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
            Text(
                tr("Espere carregar para começar a editar"), color = Color.White, fontSize = 17.sp, lineHeight = 21.sp,
                fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                projeto.etapaFala, color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp, lineHeight = 17.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

/** Cor e filtro na prévia: a mesma conta da exportação, num filtro de cor da tela. */
private fun matrizDeCor(pr: Projeto): android.graphics.ColorMatrix {
    val m = android.graphics.ColorMatrix()
    fun saturar(s: Float) { m.postConcat(android.graphics.ColorMatrix().apply { setSaturation(s) }) }
    fun contraste(c: Float) {
        val f = (1f + c) / (1.0001f - c)
        val t = 127.5f * (1f - f)
        m.postConcat(android.graphics.ColorMatrix(floatArrayOf(f, 0f, 0f, 0f, t, 0f, f, 0f, 0f, t, 0f, 0f, f, 0f, t, 0f, 0f, 0f, 1f, 0f)))
    }
    fun rgb(r: Float, g: Float, b: Float) { m.postConcat(android.graphics.ColorMatrix().apply { setScale(r, g, b, 1f) }) }
    if (pr.corAuto) {
        contraste(0.03f)
        saturar(1.03f)
    }
    val i = pr.intensidadeFiltro / 100f
    when (pr.filtro) {
        "vibrante" -> saturar(1f + 0.15f * i)
        "pb" -> saturar(1f - i)
        "cinema" -> {
            saturar(1f - 0.18f * i)
            contraste(0.06f * i)
            rgb(1f + 0.02f * i, 1f + 0.01f * i, 1f - 0.02f * i)
        }
        "quente" -> rgb(1f + 0.06f * i, 1f + 0.02f * i, 1f - 0.05f * i)
        "frio" -> rgb(1f - 0.04f * i, 1f + 0.01f * i, 1f + 0.06f * i)
    }
    return m
}

/** Pede um instante do vídeo por vez ao tocador (vários pedidos seguidos travam a imagem). */
private class BuscaPrevia {
    var alvo = 0.0
        private set
    private var pedidoEm = 0L
    @Volatile private var esperando = false

    fun livre() = !esperando || android.os.SystemClock.uptimeMillis() - pedidoEm > 800
    fun chegou() { esperando = false }

    fun ir(mp: android.media.MediaPlayer, segundos: Double) {
        alvo = segundos
        pedidoEm = android.os.SystemClock.uptimeMillis()
        esperando = true
        try {
            val ms = (segundos * 1000).toLong()
            if (Build.VERSION.SDK_INT >= 26) mp.seekTo(ms, android.media.MediaPlayer.SEEK_CLOSEST) else mp.seekTo(ms.toInt())
        } catch (_: Exception) {
            esperando = false
        }
    }
}

private class MontagemPrevia(
    val plano: Plano,
    val desenhista: Desenhista,
    val zoom: androidx.media3.effect.MatrixTransformation?,
    val trilha: TrilhaRosto?,
)

/**
 * Prévia ao vivo: o vídeo roda com TUDO o que a exportação vai fazer — cortes, velocidade,
 * cor e filtro, zoom, câmera seguindo o rosto, formato, legenda, título e marca.
 * Muda uma opção e a prévia já mostra (só o som dos efeitos e a música ficam para o vídeo final).
 */
@Composable
fun PreviaAoVivo(projeto: Projeto, video: String) {
    val ctx = LocalContext.current
    val palavras = projeto.palavras ?: return
    val prop = when (projeto.formato) { "1:1" -> 1f; "4:5" -> 0.8f; "16:9" -> 16f / 9f; else -> 9f / 16f }
    val w = 540
    val h = (w / prop).toInt() / 2 * 2
    // duração e tamanho do vídeo original (já virado certo)
    val info = remember(video) {
        val r = MediaMetadataRetriever()
        try {
            r.setDataSource(ctx, Uri.parse(video))
            val ms = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val vw = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toFloatOrNull() ?: 9f
            val vh = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toFloatOrNull() ?: 16f
            val rot = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            val aspecto = if (rot == 90 || rot == 270) vh / vw else vw / vh
            Triple(ms / 1000.0, aspecto, ms)
        } catch (_: Exception) {
            Triple(0.0, 9f / 16f, 0L)
        } finally {
            r.release()
        }
    }
    val duracao = info.first
    val aspectoVideo = info.second

    // Câmera seguindo o rosto também na prévia: procura o rosto uma vez (fica guardado no projeto).
    var procurandoRosto by remember { mutableStateOf(false) }
    LaunchedEffect(projeto.seguirRosto, projeto.fundoFormato, video) {
        val precisa = projeto.seguirRosto || projeto.fundoFormato == "rosto"
        val guardado = projeto.cacheRosto
        if (precisa && (guardado == null || guardado.first != video) && info.third > 0) {
            procurandoRosto = true
            val amostras = withContext(Dispatchers.IO) {
                try { Rosto.amostrar(ctx, Uri.parse(video), info.third, {}, { false }) } catch (_: Throwable) { null }
            }
            projeto.cacheRosto = video to amostras
            projeto.rostoPronto++
            procurandoRosto = false
        }
    }

    val chave = listOf(
        projeto.estilo, projeto.formato, projeto.legendas, projeto.posicaoLegenda, projeto.tamanhoLegenda, projeto.corDestaque,
        projeto.caixaAlta, projeto.emojis, projeto.palavrasChave, projeto.tirarMuletas, projeto.tirarRepeticoes,
        projeto.cortarPausas, projeto.intensidadeCortes, projeto.velocidade,
        projeto.titulo, projeto.textoTitulo, projeto.chamadaFinal, projeto.textoChamada, projeto.graficos,
        projeto.marca, projeto.textoMarca, projeto.posicaoMarca, projeto.zoom,
        projeto.intensidadeZoom, projeto.tremida, projeto.seguirRosto, projeto.nivelRosto, projeto.quemSeguir, projeto.rostoPronto, projeto.fundoFormato,
        projeto.motion, projeto.visualLegenda, projeto.cenasRemovidas, projeto.fonteLegenda, projeto.fontesProntas, projeto.configTitulo.chave(), projeto.configChamada.chave(),
    )
    val montagem = remember(chave, palavras) {
        val vel = projeto.velocidade.toFloatOrNull() ?: 1f
        val (plano, mantidas) = Analise.planejar(palavras, maxOf(duracao, 1.0), projeto, vel)
        val frases = Analise.frases(mantidas, plano, estiloDasFrases(projeto))
        val destaques = Analise.destaques(frases, projeto)
        val titulo = if (!projeto.titulo) "" else projeto.textoTitulo.ifBlank {
            mantidas.take(6).joinToString(" ") { it.texto.trim() }.trimEnd('.', ',', '!', '?')
        }
        val cenas = Motion.roteiro(frases, projeto, plano.duracaoSaida)
        val guardado = projeto.cacheRosto
        val trilha = if (guardado != null && guardado.first == video) guardado.second?.let { Rosto.trilha(it, plano, projeto.quemSeguir, projeto.nivelRosto) } else null
        // reenquadrar seguindo o rosto: mesma fração visível da exportação
        val seguirCorte = trilha != null && projeto.fundoFormato == "rosto" && kotlin.math.abs(aspectoVideo - prop) >= 0.02f
        val fx = if (seguirCorte) minOf(1f, prop / aspectoVideo) else 1f
        val fy = if (seguirCorte) minOf(1f, aspectoVideo / prop) else 1f
        MontagemPrevia(
            plano,
            Desenhista(projeto, w, h, plano.duracaoSaida, frases, destaques, titulo, cenas),
            criarZoom(projeto, frases, destaques, if (projeto.seguirRosto) trilha else null, fx, fy),
            trilha,
        )
    }
    val corFiltro = remember(projeto.filtro, projeto.intensidadeFiltro, projeto.corAuto) {
        android.graphics.Paint().apply { colorFilter = android.graphics.ColorMatrixColorFilter(matrizDeCor(projeto)) }
    }

    var camada by remember { mutableStateOf<Bitmap?>(null) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var zoomX by remember { mutableFloatStateOf(0f) }
    var zoomY by remember { mutableFloatStateOf(0f) }
    var rostoX by remember { mutableFloatStateOf(0.5f) }
    var rostoY by remember { mutableFloatStateOf(0.45f) }
    var tocador by remember { mutableStateOf<android.media.MediaPlayer?>(null) }
    var pronto by remember { mutableStateOf(false) }
    DisposableEffect(video) {
        onDispose {
            try { tocador?.release() } catch (_: Exception) {}
            tocador = null
        }
    }
    val mudo = EstadoPrevia.mudo
    // Controles: tocar/pausar, som e arrastar para voltar ou avançar
    var tocar by remember(video) { mutableStateOf(true) }
    var arrastando by remember(video) { mutableStateOf(false) }
    var pedido by remember(video) { mutableStateOf<Double?>(null) } // para onde ir, em segundos do vídeo FINAL
    var posSaida by remember(video) { mutableStateOf(0.0) }
    val busca = remember(video) { BuscaPrevia() }
    val montagemAtual by rememberUpdatedState(montagem)
    val mudoAtual by rememberUpdatedState(mudo)
    val velAtual by rememberUpdatedState(projeto.velocidade.toFloatOrNull() ?: 1f)

    // janela por cima (exportando, por exemplo) ou fora do app: a prévia para
    val comFoco = androidx.compose.ui.platform.LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(comFoco) { if (!comFoco) tocar = false }
    val dono = androidx.compose.ui.platform.LocalLifecycleOwner.current
    DisposableEffect(dono) {
        val ouvinte = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_PAUSE) {
                tocar = false
                try { tocador?.let { if (it.isPlaying) it.pause() } } catch (_: Exception) {}
            }
        }
        dono.lifecycle.addObserver(ouvinte)
        onDispose { dono.lifecycle.removeObserver(ouvinte) }
    }

    LaunchedEffect(tocar, arrastando, mudo, projeto.velocidade, pronto) {
        val mp = tocador ?: return@LaunchedEffect
        if (!pronto) return@LaunchedEffect
        try {
            val v = if (mudo) 0f else 1f
            mp.setVolume(v, v)
            if (tocar && !arrastando) {
                // velocidade igual à do vídeo final (mudar a velocidade parado faria o vídeo tocar)
                try { mp.playbackParams = mp.playbackParams.setSpeed(velAtual) } catch (_: Exception) {}
                if (!mp.isPlaying) mp.start()
            } else if (mp.isPlaying) {
                mp.pause()
            }
        } catch (_: Exception) {
        }
    }

    LaunchedEffect(montagem, pronto) {
        val valores = FloatArray(9)
        while (true) {
            val mp = tocador
            if (mp != null && pronto) {
                val destino = pedido
                if (destino != null && busca.livre()) {
                    busca.ir(mp, montagem.plano.paraEntrada(destino))
                    if (pedido == destino) pedido = null
                }
                val pos = when {
                    destino != null -> montagem.plano.paraEntrada(destino)
                    !busca.livre() -> busca.alvo
                    else -> try { mp.currentPosition / 1000.0 } catch (_: Exception) { 0.0 }
                }
                val trechos = montagem.plano.trechos
                // pula os pedaços que os cortes tiram (como no vídeo final)
                if (!arrastando && destino == null && busca.livre() && trechos.isNotEmpty() && trechos.none { pos >= it.inicio - 0.02 && pos <= it.fim }) {
                    val proximo = trechos.firstOrNull { it.inicio > pos } ?: trechos.first()
                    busca.ir(mp, proximo.inicio)
                }
                posSaida = montagem.plano.paraSaida(pos)
                val us = (montagem.plano.paraSaida(pos) * 1_000_000).toLong()
                camada = montagem.desenhista.quadro(us)
                val m = montagem.zoom?.getMatrix(us)
                if (m != null) {
                    m.getValues(valores)
                    zoom = valores[Matrix.MSCALE_X]
                    zoomX = valores[Matrix.MTRANS_X]
                    zoomY = valores[Matrix.MTRANS_Y]
                } else {
                    zoom = 1f; zoomX = 0f; zoomY = 0f
                }
                montagem.trilha?.em(us / 1_000_000.0)?.let { rostoX = it[0]; rostoY = it[1] }
            }
            delay(33)
        }
    }

    val largura = if (prop < 1f) Modifier.heightIn(max = 380.dp) else Modifier.fillMaxWidth()
    val duracaoFinal = montagem.plano.duracaoSaida
    val irPara: (Double) -> Unit = { s ->
        val alvo = s.coerceIn(0.0, (duracaoFinal - 0.05).coerceAtLeast(0.0))
        arrastando = true
        pedido = alvo
        posSaida = alvo
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
    Box(
        Modifier
            .weight(1f, fill = false)
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .then(largura)
                .aspectRatio(prop)
                .clip(RoundedCornerShape(18.dp))
                .background(Color.Black),
        ) {
            // Imagem (com zoom e rosto) — o que a exportação faz depois do formato
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = zoom
                        scaleY = zoom
                        translationX = zoomX * size.width / 2f
                        translationY = -zoomY * size.height / 2f
                    },
                contentAlignment = Alignment.Center,
            ) {
                val cortar = projeto.fundoFormato == "rosto" || kotlin.math.abs(aspectoVideo - prop) < 0.02f
                androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
                    val cw = maxWidth
                    val ch = maxHeight
                    val razaoCaixa = cw / ch
                    // tamanho do vídeo: preenchendo (cortar) ou inteiro (sobras)
                    val (vw, vh) = if (cortar == (aspectoVideo > razaoCaixa)) {
                        (ch * aspectoVideo) to ch
                    } else {
                        cw to (cw / aspectoVideo)
                    }
                    if (!cortar && projeto.fundoFormato == "desfocado") {
                        // sobras com o próprio vídeo borrado (aproximação da exportação)
                        Box(Modifier.fillMaxSize().background(Color(0xFF1A1A22)))
                    }
                    // arrastar o vídeo junto com o rosto no modo "cortar e seguir o rosto"
                    val sobraX = (vw - cw).value.coerceAtLeast(0f)
                    val sobraY = (vh - ch).value.coerceAtLeast(0f)
                    val seguirCorte = projeto.fundoFormato == "rosto" && montagem.trilha != null
                    val dxDp = if (seguirCorte) ((cw.value / 2f - rostoX * vw.value) + sobraX / 2f).coerceIn(-sobraX / 2f, sobraX / 2f) else 0f
                    val dyDp = if (seguirCorte) ((ch.value / 2f - rostoY * vh.value) + sobraY / 2f).coerceIn(-sobraY / 2f, sobraY / 2f) else 0f
                    AndroidView(
                        factory = { c ->
                            android.view.TextureView(c).apply {
                                surfaceTextureListener = object : android.view.TextureView.SurfaceTextureListener {
                                    override fun onSurfaceTextureAvailable(st: android.graphics.SurfaceTexture, larg: Int, alt: Int) {
                                        try {
                                            val mp = android.media.MediaPlayer()
                                            mp.setDataSource(c, Uri.parse(video))
                                            mp.setSurface(android.view.Surface(st))
                                            mp.setOnPreparedListener { p ->
                                                p.isLooping = true
                                                val som = if (mudoAtual) 0f else 1f
                                                p.setVolume(som, som)
                                                p.setOnSeekCompleteListener { busca.chegou() }
                                                // volta para onde estava (ou mostra o começo) antes de tocar
                                                busca.ir(p, montagemAtual.plano.paraEntrada(posSaida))
                                                // quem toca é o efeito lá de cima, respeitando o "pausado"
                                                pronto = true
                                            }
                                            mp.prepareAsync()
                                            tocador = mp
                                        } catch (_: Exception) {
                                        }
                                    }

                                    override fun onSurfaceTextureSizeChanged(st: android.graphics.SurfaceTexture, larg: Int, alt: Int) {}

                                    override fun onSurfaceTextureDestroyed(st: android.graphics.SurfaceTexture): Boolean {
                                        pronto = false
                                        try { tocador?.release() } catch (_: Exception) {}
                                        tocador = null
                                        return true
                                    }

                                    override fun onSurfaceTextureUpdated(st: android.graphics.SurfaceTexture) {}
                                }
                            }
                        },
                        update = { v -> v.setLayerType(android.view.View.LAYER_TYPE_HARDWARE, corFiltro) },
                        modifier = Modifier
                            .align(Alignment.Center)
                            .requiredSize(vw, vh)
                            .graphicsLayer {
                                translationX = dxDp * density
                                translationY = dyDp * density
                            },
                    )
                }
            }
            camada?.let {
                Image(it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
            }
            if (procurandoRosto) {
                Text(
                    tr("Procurando o seu rosto…"),
                    color = Color.White,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
            ToquePrevia(
                tocando = tocar,
                arrastando = arrastando,
                posicao = posSaida,
                duracao = duracaoFinal,
                aoTocar = { tocar = !tocar },
                aoArrastar = irPara,
                aoSoltar = { arrastando = false },
            )
        }
    }
    BarraPrevia(
        tocando = tocar,
        mudo = mudo,
        posicao = posSaida,
        duracao = duracaoFinal,
        aoTocar = { tocar = !tocar },
        aoMudo = { EstadoPrevia.mudo = !EstadoPrevia.mudo },
        aoArrastar = irPara,
        aoSoltar = { arrastando = false },
    )
    }
}
