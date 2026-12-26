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
                        val pedacos = FalaDasMidias(projeto, audio)
                        if (pedacos.nadaNovo) pedacos.juntar(emptyList())
                        else pedacos.juntar(Whisper.transcreverPalavras(
                            ctx, pedacos.audio, prefs.texto("idioma", ai.editando.app.Idioma.atual), true,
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
                        ))
                    }
                    if (projeto.editarSozinho) {
                        projeto.etapaFala = tr("Escolhendo as melhores partes")
                        projeto.progressoFala = 0f
                        ouvindo = false
                        try { EdicaoAutomatica.editar(ctx, projeto, video, palavras) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Throwable) {}
                        projeto.editarSozinho = false
                    }
                    if (projeto.midiasNovas.isNotEmpty()) {
                        // o que acabou de chegar já entra no melhor pedaço
                        val ids = projeto.midiasNovas
                        projeto.midiasNovas = emptySet()
                        projeto.midias = withContext(Dispatchers.IO) { EdicaoAutomatica.cortarSemFala(ctx, projeto.midias, video, palavras, 2.4, ids) {} }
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
    val zoom: CameraVideo?,
    val trilha: TrilhaRosto?,
    val quadros: UltimosQuadros?,
    val frases: List<Frase>,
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
    val prop = proporcao(projeto.formato)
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
                try { Rosto.amostrar(ctx, Uri.parse(video), info.third, {}, { false }, if (projeto.midias.isEmpty()) 0.3 else 0.03) } catch (_: Throwable) { null }
            }
            projeto.cacheRosto = video to amostras
            projeto.rostoPronto++
            procurandoRosto = false
        }
    }

    val chave = projeto.chaveVisual()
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
        projeto.fontesProntas // redesenha quando uma fonte termina de baixar
        val seguirCorte = trilha != null && projeto.fundoFormato == "rosto" && kotlin.math.abs(aspectoVideo - prop) >= 0.02f
        val fx = if (seguirCorte) minOf(1f, prop / aspectoVideo) else 1f
        val fy = if (seguirCorte) minOf(1f, aspectoVideo / prop) else 1f
        val camera = criarZoom(
            projeto, plano, frases, destaques, prop, if (projeto.seguirRosto) trilha else null, fx, fy,
            visivel = if (plano.cenas.isEmpty()) null else { t ->
                plano.cenaEm(t)?.midia?.let { m -> if (Encaixe.encher(projeto, m, m.proporcao, prop)) minOf(1f, prop / m.proporcao) to minOf(1f, m.proporcao / prop) else null } ?: (1f to 1f)
            },
        )
        val quadros = if (plano.cenas.size < 2) null else UltimosQuadros(ctx, projeto, plano, w, h, video, camera, trilha, final = false)
        MontagemPrevia(
            plano,
            Desenhista(
                projeto, w, h, plano.duracaoSaida, frases, destaques, titulo, cenas, trocas = Transicoes.doProjeto(projeto, plano), aOrigem = aspectoVideo,
                plano = plano, saindo = quadros?.let { q -> { c -> q.quadro(c) } },
            ),
            camera, trilha, quadros, frases,
        )
    }
    // os quadros que saem nas transições são tirados por trás, sem travar a tela
    LaunchedEffect(montagem) {
        montagem.quadros?.let { q -> delay(150); withContext(Dispatchers.IO) { q.preparar() } }
    }
    val varias = montagem.plano.cenas.isNotEmpty()
    LaunchedEffect(montagem) {
        projeto.planoAtual = montagem.plano
        val usado = if (projeto.midias.isEmpty()) duracao else projeto.midias.sumOf { it.usado }
        if (duracao > 0) projeto.resumoCortes = Triple((montagem.plano.trechos.size - 1 - (montagem.plano.cenas.size - 1).coerceAtLeast(0)).coerceAtLeast(0), usado, montagem.plano.duracaoSaida)
    }
    // mede a luz por trás; quando termina, a prévia já aparece corrigida
    LaunchedEffect(video, projeto.midias.size, projeto.corAuto) {
        if (!projeto.corAuto) return@LaunchedEffect
        delay(400)
        withContext(Dispatchers.IO) {
            if (projeto.midias.isEmpty()) LuzAuto.medir(ctx, projeto, video, false, (duracao.coerceAtLeast(1.0) * 1000).toLong())
            else projeto.midias.forEach { LuzAuto.medir(ctx, projeto, it.uri, it.foto, (it.dur * 1000).toLong()) }
        }
        projeto.luzPronta++
    }
    // um quadro bem pequeno, esticado, faz as vezes do fundo borrado
    val borrao by produceState<Bitmap?>(null, video) {
        value = withContext(Dispatchers.IO) {
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(ctx, Uri.parse(video))
                r.getFrameAtTime(1_000_000)?.let { b -> Bitmap.createScaledBitmap(Bitmap.createScaledBitmap(b, 60, 60, true), 14, 14, true) }
            } catch (_: Exception) {
                null
            } finally {
                r.release()
            }
        }
    }

    var camada by remember { mutableStateOf<Bitmap?>(null) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var zoomX by remember { mutableFloatStateOf(0f) }
    var zoomY by remember { mutableFloatStateOf(0f) }
    var giro by remember { mutableFloatStateOf(0f) }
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
    // com várias mídias: qual pedaço está tocando e qual cena aparece
    var pedacoAtual by remember(video) { mutableStateOf(0) }
    var cenaAtual by remember(video) { mutableStateOf<CenaPlano?>(null) }
    val corFiltro = remember(projeto.filtro, projeto.intensidadeFiltro, projeto.corAuto, projeto.brilho, projeto.contraste, projeto.saturacao, projeto.temperatura, projeto.desbotado, projeto.luzPronta, cenaAtual?.midia?.uri) {
        android.graphics.Paint().apply { colorFilter = android.graphics.ColorMatrixColorFilter(Filtros.conta(projeto, LuzAuto.de(projeto, cenaAtual?.midia?.uri ?: projeto.midias.firstOrNull()?.uri ?: video)).android()) }
    }
    val montagemAtual by rememberUpdatedState(montagem)
    val mudoAtual by rememberUpdatedState(mudo)
    val velAtual by rememberUpdatedState(projeto.velocidade.toFloatOrNull() ?: 1f)

    // janela por cima (exportando, por exemplo) ou fora do app: a prévia para
    val comFoco = androidx.compose.ui.platform.LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(comFoco) { if (!comFoco) tocar = false }
    LaunchedEffect(EstadoPrevia.calar) { if (EstadoPrevia.calar) tocar = false }
    LaunchedEffect(EstadoPrevia.irPara) {
        EstadoPrevia.irPara?.let { pedido = it.coerceIn(0.0, (montagemAtual.plano.duracaoSaida - 0.05).coerceAtLeast(0.0)); tocar = true; EstadoPrevia.irPara = null }
    }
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

    LaunchedEffect(tocar, arrastando, mudo, projeto.velocidade, pronto, cenaAtual?.midia?.mudo, cenaAtual?.midia?.foto) {
        val mp = tocador ?: return@LaunchedEffect
        if (!pronto) return@LaunchedEffect
        try {
            val v = if (mudo || cenaAtual?.midia?.mudo == true) 0f else 1f
            mp.setVolume(v, v)
            if (tocar && !arrastando) {
                // velocidade igual à do vídeo final (mudar a velocidade parado faria o vídeo tocar)
                try { mp.playbackParams = mp.playbackParams.setSpeed(if (cenaAtual?.midia?.foto == true) 1f else velAtual) } catch (_: Exception) {}
                if (!mp.isPlaying) mp.start()
            } else if (mp.isPlaying) {
                mp.pause()
            }
        } catch (_: Exception) {
        }
    }

    LaunchedEffect(montagem) {
        // mudou a ordem ou o corte: continua no mesmo ponto do vídeo final
        if (varias && pronto && pedido == null) pedido = posSaida.coerceAtMost((montagem.plano.duracaoSaida - 0.05).coerceAtLeast(0.0))
    }
    MusicaPrevia(projeto, tocar && !arrastando && pronto, mudo, { posSaida }) { t -> montagemAtual.frases.any { t >= it.inicio - 0.15 && t <= it.fim + 0.25 } }
    LaunchedEffect(montagem, pronto) {
        while (true) {
            val mp = tocador
            if (mp != null && pronto) {
                val destino = pedido
                if (varias && pedacoAtual >= montagem.plano.trechos.size) {
                    // a pessoa tirou cenas: volta para um ponto que existe
                    pedacoAtual = 0
                    if (destino == null) busca.ir(mp, montagem.plano.trechos.first().inicio)
                }
                if (destino != null && varias) pedacoAtual = montagem.plano.trechoNaSaida(destino)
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
                if (varias && !arrastando && destino == null && busca.livre()) {
                    val este = trechos[pedacoAtual]
                    if (pos >= este.fim - 0.01 || pos < este.inicio - 0.25) {
                        // acabou este pedaço: passa para o próximo da ordem que a pessoa montou
                        val prox = (pedacoAtual + 1) % trechos.size
                        val emendado = prox != 0 && kotlin.math.abs(trechos[prox].inicio - este.fim) < 0.02 && pos < trechos[prox].fim
                        pedacoAtual = prox
                        if (!emendado) busca.ir(mp, trechos[prox].inicio)
                    }
                }
                if (!varias && !arrastando && destino == null && busca.livre() && trechos.isNotEmpty() && trechos.none { pos >= it.inicio - 0.02 && pos <= it.fim }) {
                    val proximo = trechos.firstOrNull { it.inicio > pos } ?: trechos.first()
                    busca.ir(mp, proximo.inicio)
                }
                val saida = if (varias) trechos[pedacoAtual].let { x ->
                    val onde = if (busca.livre()) pos else if (destino != null) pos else busca.alvo
                    montagem.plano.comeco(pedacoAtual) + (onde.coerceIn(x.inicio, x.fim) - x.inicio) / montagem.plano.vel(pedacoAtual)
                } else montagem.plano.paraSaida(pos)
                if (varias) {
                    cenaAtual = montagem.plano.cenaEm(saida)
                    cenaAtual?.midia?.id?.let { if (projeto.cenaTocando != it) projeto.cenaTocando = it }
                }
                projeto.posicaoPrevia = saida
                posSaida = saida
                val us = (saida * 1_000_000).toLong()
                camada = montagem.desenhista.quadro(us)
                val v = montagem.zoom?.em(us / 1_000_000.0)
                if (v != null) {
                    zoom = v[0]; zoomX = v[1]; zoomY = v[2]; giro = v[3]
                } else {
                    zoom = 1f; zoomX = 0f; zoomY = 0f; giro = 0f
                }
                montagem.trilha?.em(us / 1_000_000.0)?.let { rostoX = it[0]; rostoY = it[1] }
            }
            delay(33)
        }
    }

    val largura = if (prop < 1f) Modifier else Modifier.fillMaxWidth()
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
                        rotationZ = -giro
                    },
                contentAlignment = Alignment.Center,
            ) {
                val midia = cenaAtual?.midia ?: if (varias) montagem.plano.cenas.first().midia else null
                val aspectoVideo = midia?.proporcao ?: aspectoVideo
                val cortar = Encaixe.encher(projeto, midia, aspectoVideo, prop)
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
                        val fundo = midia?.let { UltimosQuadros.BORROES.get(it.id) } ?: borrao
                        if (fundo != null) Image(
                            fundo.asImageBitmap(), contentDescription = null, contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize(),
                            colorFilter = androidx.compose.ui.graphics.ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix(Filtros.conta(projeto, LuzAuto.de(projeto, midia?.uri ?: video)).android())),
                        ) else Box(Modifier.fillMaxSize().background(Color(0xFF1A1A22)))
                    }
                    // arrastar o vídeo junto com o rosto no modo "cortar e seguir o rosto"
                    val sobraX = (vw - cw).value.coerceAtLeast(0f)
                    val sobraY = (vh - ch).value.coerceAtLeast(0f)
                    val seguirCorte = projeto.fundoFormato == "rosto" && montagem.trilha != null && midia?.foto != true && montagem.trilha.existe(posSaida)
                    val dxDp = if (seguirCorte) ((cw.value / 2f - rostoX * vw.value) + sobraX / 2f).coerceIn(-sobraX / 2f, sobraX / 2f) else 0f
                    val dyDp = if (seguirCorte) ((ch.value / 2f - rostoY * vh.value) + sobraY / 2f).coerceIn(-sobraY / 2f, sobraY / 2f) else 0f
                    // com várias mídias o vídeo leve é quadrado, com cada uma inteira dentro: mostra só a parte dela
                    val lado = if (vw > vh) vw else vh
                    Box(
                        Modifier.align(Alignment.Center).requiredSize(vw, vh).graphicsLayer { translationX = dxDp * density; translationY = dyDp * density; clip = midia != null },
                        contentAlignment = Alignment.Center,
                    ) {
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
                        modifier = if (midia != null) Modifier.requiredSize(lado, lado) else Modifier.requiredSize(vw, vh),
                    )
                    }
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

/**
 * Com várias mídias, ouve só o que ainda não foi ouvido: quem acrescenta um vídeo não espera tudo de novo nem perde
 * as palavras que já corrigiu. Com um vídeo só, é o áudio inteiro.
 */
private class FalaDasMidias(private val pr: Projeto, tudo: FloatArray) {
    private val taxa = 16000
    private val bases = pr.midias.filter { !it.foto }.distinctBy { it.offset }
    private val novas = bases.filter { it.uri !in pr.falaDaMidia }
    private val comeco = HashMap<String, Double>()
    val audio: FloatArray
    val nadaNovo: Boolean

    init {
        if (pr.midias.isEmpty()) { audio = tudo; nadaNovo = false } else {
            val pausa = taxa * 6 / 10
            fun pedaco(m: Midia): IntRange { val a = (m.offset * taxa).toInt().coerceIn(0, tudo.size); return a until ((m.offset + m.dur) * taxa).toInt().coerceIn(a, tudo.size) }
            // vídeo mudo ou quase: nem precisa ouvir
            val comSom = novas.filter { m -> val f = pedaco(m); var s = 0.0; for (i in f) s += tudo[i] * tudo[i]; !f.isEmpty() && kotlin.math.sqrt(s / (f.last - f.first + 1)) > 0.0025 }
            novas.filter { it !in comSom }.forEach { pr.falaDaMidia[it.uri] = emptyList() }
            audio = FloatArray(comSom.sumOf { pedaco(it).count() + pausa })
            var pos = 0
            for (m in comSom) {
                comeco[m.uri] = pos / taxa.toDouble()
                val f = pedaco(m)
                if (!f.isEmpty()) System.arraycopy(tudo, f.first, audio, pos, f.last - f.first + 1)
                pos += f.count() + pausa
            }
            nadaNovo = comSom.isEmpty()
        }
    }

    fun juntar(ouvidas: List<Whisper.Palavra>): List<Whisper.Palavra> {
        if (pr.midias.isEmpty()) return ouvidas
        for (m in novas) comeco[m.uri]?.let { c ->
            pr.falaDaMidia[m.uri] = ouvidas.filter { (it.inicio + it.fim) / 2 in c..(c + m.dur) }.map { it.copy(inicio = it.inicio - c, fim = it.fim - c) }
        }
        return bases.flatMap { m -> (pr.falaDaMidia[m.uri] ?: emptyList()).map { it.copy(inicio = it.inicio + m.offset, fim = it.fim + m.offset) } }.sortedBy { it.inicio }
    }
}
