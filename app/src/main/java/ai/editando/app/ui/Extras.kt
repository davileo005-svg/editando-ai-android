package ai.editando.app.ui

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
            ctx.packageManager.getLaunchIntentForPackage(ctx.packageName) ?: Intent(Intent.ACTION_VIEW, Uri.parse(Atualizacao.LINK_APK)),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(ctx, "novidades")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Nova versão do Editando.ai")
            .setContentText(nome + " chegou com novidades. Abra o app e toque na faixa roxa.")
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
        val prefs = Preferencias(applicationContext)
        Atualizacao.procurar(applicationContext)?.let { avisarNovidade(applicationContext, prefs, it.numero, it.nome) }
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
                    Text("Nenhum vídeo ainda", color = p.texto, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    Text("Seus vídeos editados ficam aqui.", color = p.textoSuave, fontSize = 13.sp)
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
            Text("Ver todos", color = p.roxoTexto, fontWeight = FontWeight.SemiBold)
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
            Text("Vídeo " + estiloPorId(v.estilo).nome, color = p.texto, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(
                SimpleDateFormat("dd/MM 'às' HH:mm", Locale("pt", "BR")).format(Date(v.data)) + "  •  " +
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
    var texto by remember { mutableStateOf("") }
    var progresso by remember { mutableFloatStateOf(0f) }
    if (projeto.videoTranscrito == video && projeto.palavras != null) return

    // Começa a reconhecer a fala (sozinho, logo depois de escolher o vídeo, ou pelo botão).
    fun comecar() {
            estado = "rodando"
            texto = "Lendo o áudio..."
            progresso = 0f
            projeto.reconhecendo = true
            escopo.launch {
                try {
                    val palavras = withContext(Dispatchers.IO) {
                        // guarda o áudio no projeto: a exportação usa sem ler de novo
                        val audio = Audio.deUri(ctx, Uri.parse(video), 16000).also { projeto.cacheAudio = video to it }
                        Whisper.transcreverPalavras(
                            ctx, audio, prefs.texto("idioma", "pt"), prefs.texto("qualidade", "rapida") != "rapida",
                            aoBaixar = {
                                texto = "Baixando o reconhecimento de voz (só na primeira vez)..."
                                progresso = it
                            },
                            aoComecar = {
                                texto = "Reconhecendo a fala..."
                                progresso = 0f
                            },
                            corrigir = prefs.ligado("leg_corrigir", true),
                        )
                    }
                    projeto.palavras = palavras
                    projeto.videoTranscrito = video
                    estado = "pronto"
                } catch (e: Throwable) {
                    texto = "Não deu para gerar a prévia: " + (e.message ?: e.javaClass.simpleName)
                    estado = "erro"
                } finally {
                    projeto.reconhecendo = false
                }
            }
    }

    LaunchedEffect(video) {
        if (estado == "parado") comecar()
    }

    LaunchedEffect(estado) {
        while (estado == "rodando") {
            if (texto.startsWith("Reconhecendo")) {
                try {
                    progresso = Whisper.progresso() / 100f
                } catch (_: Throwable) {
                }
            }
            delay(300)
        }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when (estado) {
            "rodando" -> {
                Text(texto, color = p.textoSuave, fontSize = 13.sp)
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(progress = { progresso }, color = p.roxo, trackColor = p.borda, modifier = Modifier.fillMaxWidth())
            }
            else -> {
                if (estado == "erro") Text(texto, color = p.erroTexto, fontSize = 13.sp)
                Button(
                    onClick = { comecar() },
                    colors = ButtonDefaults.buttonColors(containerColor = p.roxo, contentColor = Color.White),
                    shape = RoundedCornerShape(50),
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Ver prévia com legendas", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/** Toca o vídeo com legenda, gráficos, título, chamada, marca e zoom de verdade por cima. */
@Composable
fun PreviaAoVivo(projeto: Projeto, video: String) {
    val ctx = LocalContext.current
    val palavras = projeto.palavras ?: return
    val prop = when (projeto.formato) { "1:1" -> 1f; "4:5" -> 0.8f; "16:9" -> 16f / 9f; else -> 9f / 16f }
    val w = 540
    val h = (w / prop).toInt() / 2 * 2
    val duracao = remember(video) {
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
    val chave = listOf(
        projeto.estilo, projeto.formato, projeto.legendas, projeto.posicaoLegenda, projeto.tamanhoLegenda, projeto.corDestaque,
        projeto.caixaAlta, projeto.emojis, projeto.palavrasChave, projeto.tirarMuletas, projeto.tirarRepeticoes,
        projeto.titulo, projeto.textoTitulo, projeto.chamadaFinal, projeto.textoChamada, projeto.graficos,
        projeto.frequenciaGraficos, projeto.graficoNumeros, projeto.graficoPalavra, projeto.graficoSetas,
        projeto.graficoEmojis, projeto.fundoGrafico, projeto.marca, projeto.textoMarca, projeto.posicaoMarca, projeto.zoom,
        projeto.intensidadeZoom, projeto.tremida, projeto.motion, projeto.frequenciaMotion, projeto.fundoMotion, projeto.visualLegenda, projeto.cenasRemovidas, projeto.fonteLegenda, projeto.fontesProntas,
    )
    val montagem = remember(chave, palavras) {
        val (_, mantidas) = Analise.planejar(palavras, duracao, projeto, 1f)
        val inteiro = Plano(listOf(Trecho(0.0, maxOf(duracao, 1.0))), 1f)
        val frases = Analise.frases(mantidas, inteiro, estiloDasFrases(projeto))
        val destaques = Analise.destaques(frases, projeto)
        val titulo = if (!projeto.titulo) "" else projeto.textoTitulo.ifBlank {
            mantidas.take(6).joinToString(" ") { it.texto.trim() }.trimEnd('.', ',', '!', '?')
        }
        val cenas = Motion.roteiro(frases, projeto, inteiro.duracaoSaida)
        Desenhista(projeto, w, h, inteiro.duracaoSaida, frases, destaques, titulo, cenas) to criarZoom(projeto, frases, destaques)
    }
    var camada by remember { mutableStateOf<Bitmap?>(null) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var tocador by remember { mutableStateOf<VideoView?>(null) }
    DisposableEffect(video) { onDispose { tocador?.stopPlayback() } }

    LaunchedEffect(montagem) {
        val valores = FloatArray(9)
        while (true) {
            val v = tocador
            val us = (v?.currentPosition ?: 0) * 1000L
            camada = montagem.first.quadro(us)
            val m: Matrix? = montagem.second?.getMatrix(us)
            zoom = if (m != null) {
                m.getValues(valores)
                valores[Matrix.MSCALE_X]
            } else 1f
            delay(40)
        }
    }

    val largura = if (prop < 1f) Modifier.heightIn(max = 380.dp) else Modifier.fillMaxWidth()
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .then(largura)
                .aspectRatio(prop)
                .clip(RoundedCornerShape(18.dp))
                .background(Color.Black),
        ) {
            AndroidView(
                factory = { c ->
                    VideoView(c).apply {
                        setVideoURI(Uri.parse(video))
                        setOnPreparedListener { mp ->
                            mp.isLooping = true
                            start()
                        }
                        tocador = this
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = zoom
                        scaleY = zoom
                    },
            )
            camada?.let {
                Image(it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
            }
        }
    }
}
