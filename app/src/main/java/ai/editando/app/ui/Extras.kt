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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import kotlinx.coroutines.isActive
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

// ------------------------------------------------------------------ prévia de verdade

/**
 * Ouve a fala do vídeo sozinho, assim que ele chega. Fica fora das abas de propósito: trocar de aba, abrir a correção
 * da legenda ou apagar a tela não para nem recomeça nada.
 *
 * Vídeo que o app já ouviu alguma vez não é ouvido de novo: a fala vem guardada (ver MemoriaFala).
 */
@Composable
fun OuvirFala(projeto: Projeto, prefs: Preferencias, video: String?) {
    val ctx = LocalContext.current
    val tela = androidx.compose.ui.platform.LocalView.current
    val precisa = video != null && (projeto.videoTranscrito != video || projeto.palavras == null)
    val rodando = remember { java.util.concurrent.atomic.AtomicInteger(0) }

    // trabalhando: a tela não apaga sozinha
    DisposableEffect(projeto.reconhecendo) {
        tela.keepScreenOn = projeto.reconhecendo
        onDispose { tela.keepScreenOn = false }
    }
    DisposableEffect(video, precisa, projeto.vezDeOuvir) {
        // saiu do editor ou trocou de vídeo: solta o reconhecimento na hora, senão ele segue pesando por trás
        onDispose { if (rodando.get() > 0) try { Whisper.parar() } catch (_: Throwable) {} }
    }

    LaunchedEffect(video, precisa, projeto.vezDeOuvir) {
        if (video == null || !precisa) return@LaunchedEffect
        // o vídeo leve foi apagado para poupar espaço: o editor monta de novo e só depois a fala entra
        if (video.startsWith("file:") && Uri.parse(video).path?.let { java.io.File(it).exists() } != true) return@LaunchedEffect
        val minha = ++projeto.vezFala
        val idioma = prefs.texto("idioma", ai.editando.app.Idioma.atual)
        projeto.erroFala = ""
        projeto.etapaFala = tr("Lendo o áudio do vídeo")
        projeto.progressoFala = 0f
        projeto.faseFala = 1
        projeto.reconhecendo = true
        rodando.incrementAndGet()
        ai.editando.app.Trabalho.comecar(ctx)
        var falhou: Throwable? = null
        var ouvindo: Pair<Int, Int>? = null
        val relogio = launch {
            while (true) {
                ouvindo?.let { (i, n) -> try { projeto.progressoFala = ((i + Whisper.progresso() / 100f) / n).coerceIn(0f, 1f) } catch (_: Throwable) {} }
                delay(300)
            }
        }
        try {
            val palavras = withContext(Dispatchers.IO) {
                val guardada = if (projeto.midias.isNotEmpty()) (if (FalaDosVideos.lembrar(ctx, projeto, idioma)) FalaDosVideos.juntas(projeto) else null)
                else MemoriaFala.buscar(ctx, video, idioma)
                guardada ?: run {
                    // guarda o áudio no projeto: a exportação usa sem ler de novo
                    val audio = projeto.cacheAudio?.takeIf { it.first == video }?.second ?: Audio.deUri(ctx, Uri.parse(video), 16000)
                    if (!isActive) return@run emptyList()
                    projeto.cacheAudio = video to audio
                    FalaDosVideos.ouvir(
                        ctx, projeto, audio, idioma, prefs.ligado("leg_corrigir", true),
                        aoBaixar = {
                            projeto.etapaFala = tr("Baixando o reconhecimento de voz (só na primeira vez)")
                            projeto.progressoFala = it
                        },
                        aoOuvir = { i, n ->
                            projeto.etapaFala = if (n > 1) tr("Reconhecendo a fala do vídeo {0} de {1}", i + 1, n) else tr("Reconhecendo a fala")
                            projeto.progressoFala = i / n.toFloat()
                            ouvindo = i to n
                        },
                        parar = { !isActive }, video = video,
                    )
                }
            }
            ouvindo = null
            if (projeto.editarSozinho) {
                projeto.faseFala = 2
                projeto.etapaFala = tr("Escolhendo as melhores partes")
                projeto.progressoFala = 0f
                try { EdicaoAutomatica.editar(ctx, projeto, video, palavras) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Throwable) {}
                projeto.editarSozinho = false
                projeto.vaiEditar = false
            }
            if (projeto.midiasNovas.isNotEmpty()) {
                // o que acabou de chegar já entra no melhor pedaço
                val ids = projeto.midiasNovas
                projeto.midias = withContext(Dispatchers.IO) { EdicaoAutomatica.cortarSemFala(ctx, projeto.midias, video, palavras, 2.4, ids) {} }
                projeto.midiasNovas = emptySet()
            }
            projeto.falhasFala = 0
            projeto.videoTranscrito = video
            projeto.palavras = palavras
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Throwable) {
            falhou = e
        } finally {
            relogio.cancel()
            rodando.decrementAndGet()
            ai.editando.app.Trabalho.terminar()
            // se outro reconhecimento já começou no lugar deste, quem manda no aviso é ele
            if (minha == projeto.vezFala) projeto.reconhecendo = false
        }
        falhou?.let { e ->
            projeto.falhasFala++
            if (projeto.falhasFala <= 2 && !ai.editando.app.AppNaTela.agora) {
                // o celular apagou ou a pessoa saiu bem na hora: recomeça sozinho quando ela voltar
                ai.editando.app.AppNaTela.esperar()
                projeto.vezDeOuvir++
            } else projeto.erroFala = tr("Não deu para gerar a prévia: ") + (e.message ?: e.javaClass.simpleName)
        }
    }

    // a fala veio guardada: lê o som depois, com calma, para a exportação sair mais rápido
    LaunchedEffect(video, precisa) {
        if (video == null || precisa || projeto.cacheAudio?.first == video) return@LaunchedEffect
        delay(2500)
        val a = withContext(Dispatchers.IO) { try { Audio.deUri(ctx, Uri.parse(video), 16000) } catch (_: Throwable) { null } }
        if (a != null && projeto.cacheAudio?.first != video) projeto.cacheAudio = video to a
    }
}

/** Quando a fala não deu certo: o motivo e o botão de tentar de novo. */
@Composable
fun AvisoFala(projeto: Projeto) {
    if (projeto.erroFala.isEmpty() || projeto.reconhecendo || projeto.palavras != null) return
    val p = LocalPaleta.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(projeto.erroFala, color = p.erroTexto, fontSize = 13.sp)
        Button(
            onClick = { projeto.falhasFala = 0; projeto.vezDeOuvir++ },
            colors = ButtonDefaults.buttonColors(containerColor = p.roxo, contentColor = p.sobreRoxo),
            shape = RoundedCornerShape(50),
        ) {
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(tr("Tentar de novo"), fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Quanto esperar antes de abrir o tocador de novo (e, pela quantidade, quantas vezes tentar). */
private val ESPERAS_PREVIA = longArrayOf(400, 800, 1500, 3000)

/**
 * Em cima da capa, quando o tocador não mostrou imagem em nenhuma das tentativas. A frase fica embaixo da prévia;
 * aqui só o botão, que em caixa estreita vira um ícone de repetir (palavra nunca quebra no meio).
 */
@Composable
private fun SemPrevia(aoTentar: () -> Unit) {
    val p = LocalPaleta.current
    val letra = androidx.compose.ui.platform.LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)), contentAlignment = Alignment.Center) {
        if (maxWidth >= 170.dp * letra) Button(
            onClick = aoTentar,
            colors = ButtonDefaults.buttonColors(containerColor = p.roxo, contentColor = p.sobreRoxo),
            shape = RoundedCornerShape(50),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            modifier = Modifier.heightIn(min = 48.dp),
        ) { Text(tr("Tentar de novo"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false) }
        else Box(
            Modifier.size(48.dp).clip(CircleShape).background(p.roxo).clickable(role = Role.Button, onClick = aoTentar),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Outlined.Refresh, contentDescription = tr("Tentar de novo"), tint = p.sobreRoxo, modifier = Modifier.size(28.dp)) }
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
    val sons: List<SomMarcado>,
)

/**
 * Prévia ao vivo: o vídeo roda com TUDO o que a exportação vai fazer — cortes, velocidade,
 * cor e filtro, zoom, câmera seguindo o rosto, formato, legenda, título e marca.
 * Muda uma opção e a prévia já mostra (só o som dos efeitos e a música ficam para o vídeo final).
 * Enquanto o primeiro quadro não aparece, mostra a [miniatura] (a capa do vídeo) no lugar, nunca preto.
 */
@Composable
fun PreviaAoVivo(projeto: Projeto, video: String, miniatura: Bitmap?) {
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

    // A imagem ao vivo já apareceu? (volta a falso toda vez que um tocador novo é aberto)
    var temQuadro by remember(video) { mutableStateOf(false) }
    // O que pesa e também abre o vídeo (luz, rosto, transições) espera o primeiro quadro, ou 5 s.
    var podePesado by remember(video) { mutableStateOf(false) }
    LaunchedEffect(video, temQuadro) {
        if (!temQuadro) delay(5000)
        podePesado = true
    }

    // Câmera seguindo o rosto também na prévia: procura o rosto uma vez (fica guardado no projeto).
    val querRosto = projeto.seguirRosto || projeto.fundoFormato == "rosto"
    // o aviso aparece na hora em que a pessoa liga a opção, mesmo que a procura ainda espere o primeiro quadro
    val procurandoRosto = projeto.rostoPronto >= 0 && querRosto && info.third > 500 && projeto.cacheRosto?.first != video
    var parteRosto by remember(video) { mutableFloatStateOf(0f) }
    var semRosto by remember(video) { mutableStateOf(false) }
    LaunchedEffect(querRosto, video, podePesado) {
        semRosto = false
        if (!podePesado || !querRosto || info.third <= 500 || projeto.cacheRosto?.first == video) return@LaunchedEffect
        parteRosto = 0f
        val amostras = withContext(Dispatchers.IO) {
            val eu = this
            // desligou a opção ou saiu da tela: para de procurar
            try { Rosto.amostrar(ctx, Uri.parse(video), info.third, { parteRosto = it }, { !eu.isActive }, if (projeto.midias.isEmpty()) 0.3 else 0.03) } catch (_: Throwable) { null }
        }
        projeto.cacheRosto = video to amostras
        projeto.rostoPronto++
        if (amostras == null) {
            semRosto = true
            delay(5000)
            semRosto = false
        }
    }

    // os efeitos sonoros também mudam a montagem: a prévia toca os mesmos do vídeo final
    val chave = projeto.chaveVisual() + projeto.chaveSons()
    val montagem = remember(chave, palavras) {
        val vel = projeto.velocidade.toFloatOrNull() ?: 1f
        val (plano, mantidas) = Analise.planejar(palavras, maxOf(duracao, 1.0), projeto, vel)
        val frases = Analise.frases(mantidas, plano, estiloDasFrases(projeto)) { estiloDasFrases(projeto, it) }
        val destaques = Analise.destaques(frases, projeto)
        val titulo = if (!projeto.titulo) "" else projeto.textoTitulo.ifBlank {
            Analise.tituloDaFala(mantidas)
        }
        val cenas = Motion.roteiro(frases, projeto, plano.duracaoSaida)
        val guardado = projeto.cacheRosto
        val trilha = if (guardado != null && guardado.first == video) guardado.second?.let { Rosto.trilha(it, plano, projeto.quemSeguir, projeto.nivelRosto) } else null
        projeto.fontesProntas // redesenha quando uma fonte termina de baixar
        val camera = criarZoom(projeto, plano, frases, destaques, prop, if (projeto.seguirRosto) trilha else null, quadrosDoVideo(projeto, plano, aspectoVideo, prop))
        val quadros = if (plano.cenas.size < 2) null else UltimosQuadros(ctx, projeto, plano, w, h, video, camera, trilha, final = false)
        MontagemPrevia(
            plano,
            Desenhista(
                projeto, w, h, plano.duracaoSaida, frases, destaques, titulo, cenas, trocas = Transicoes.doProjeto(projeto, plano), aOrigem = aspectoVideo,
                plano = plano, saindo = quadros?.let { q -> { c -> q.quadro(c) } },
            ),
            camera, trilha, quadros, frases, AgendaSons.montar(projeto, plano, frases, destaques, cenas, titulo),
        )
    }
    // os quadros que saem nas transições são tirados por trás, sem travar a tela
    LaunchedEffect(montagem, podePesado) {
        if (!podePesado) return@LaunchedEffect
        montagem.quadros?.let { q -> delay(150); withContext(Dispatchers.IO) { q.preparar() } }
    }
    val varias = montagem.plano.cenas.isNotEmpty()
    // os pedaços não estão na ordem do vídeo original: a prévia precisa saber em qual deles está
    val emPedacos = varias || montagem.plano.abertura
    LaunchedEffect(montagem) {
        projeto.planoAtual = montagem.plano
        projeto.frasesAtuais = montagem.frases
        projeto.sonsAtuais = montagem.sons
        val usado = if (projeto.midias.isEmpty()) duracao else projeto.midias.sumOf { it.usado }
        if (duracao > 0) projeto.resumoCortes = Triple((montagem.plano.trechos.size - 1 - (montagem.plano.cenas.size - 1).coerceAtLeast(0)).coerceAtLeast(0), usado, montagem.plano.duracaoSaida)
    }
    // mede a luz por trás; quando termina, a prévia já aparece corrigida
    LaunchedEffect(video, projeto.midias.size, projeto.corAuto || projeto.midias.any { it.cor?.corAuto == true }, podePesado) {
        if (!podePesado) return@LaunchedEffect
        if (!projeto.corAuto && projeto.midias.none { it.cor?.corAuto == true }) return@LaunchedEffect
        delay(400)
        withContext(Dispatchers.IO) {
            if (projeto.midias.isEmpty()) LuzAuto.medir(ctx, projeto, video, false, (duracao.coerceAtLeast(1.0) * 1000).toLong())
            else projeto.midias.forEach { LuzAuto.medir(ctx, projeto, it.uri, it.foto, (it.dur * 1000).toLong()) }
        }
        projeto.luzPronta++
    }
    // um quadro bem pequeno, esticado, faz as vezes do fundo borrado. Sai da capa; sem capa, só abre o vídeo depois da prévia.
    val borrao by produceState<Bitmap?>(null, video, miniatura, podePesado) {
        fun borrar(b: Bitmap) = Bitmap.createScaledBitmap(Bitmap.createScaledBitmap(b, 60, 60, true), 14, 14, true)
        value = withContext(Dispatchers.IO) {
            if (miniatura != null) return@withContext borrar(miniatura)
            if (!podePesado) return@withContext null
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(ctx, Uri.parse(video))
                r.getFrameAtTime(1_000_000)?.let { borrar(it) }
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
    // a foto que aparece inteira se mexe sozinha, com o fundo parado
    var naFoto by remember { mutableStateOf<FloatArray?>(null) }
    var zoomY by remember { mutableFloatStateOf(0f) }
    var giro by remember { mutableFloatStateOf(0f) }
    // com sobras em volta, a câmera mexe só no conteúdo da janela: zoom, x, y e giro
    var miolo by remember { mutableStateOf(CAMERA_PARADA) }
    var rostoX by remember { mutableFloatStateOf(0.5f) }
    var rostoY by remember { mutableFloatStateOf(0.45f) }
    var tocador by remember { mutableStateOf<android.media.MediaPlayer?>(null) }
    var pronto by remember { mutableStateOf(false) }
    // onde o vídeo aparece; continua valendo quando o tocador é solto e aberto de novo
    var textura by remember(video) { mutableStateOf<android.graphics.SurfaceTexture?>(null) }
    var vezDoTocador by remember(video) { mutableStateOf(0) }
    // hora do último quadro que já estava na tela quando este tocador foi aberto (não vale como imagem dele)
    var marcaAoAbrir by remember(video) { mutableStateOf(0L) }
    fun soltarTocador() {
        pronto = false
        temQuadro = false
        val mp = tocador
        tocador = null
        try { mp?.release() } catch (_: Exception) {}
    }
    DisposableEffect(video) { onDispose { soltarTocador() } }
    val mudo = EstadoPrevia.mudo
    // Controles: tocar/pausar, som e arrastar para voltar ou avançar
    var tocar by remember(video) { mutableStateOf(true) }
    var arrastando by remember(video) { mutableStateOf(false) }
    var pedido by remember(video) { mutableStateOf<Double?>(null) } // para onde ir, em segundos do vídeo FINAL
    var posSaida by remember(video) { mutableStateOf(EstadoPrevia.irPara ?: 0.0) }
    val busca = remember(video) { BuscaPrevia() }
    // com várias mídias: qual pedaço está tocando e qual cena aparece
    var pedacoAtual by remember(video) { mutableStateOf(0) }
    var cenaAtual by remember(video) { mutableStateOf<CenaPlano?>(null) }
    val corFiltro = remember(projeto.corDe(cenaAtual?.midia), projeto.luzPronta, cenaAtual?.midia?.uri) {
        android.graphics.Paint().apply { colorFilter = android.graphics.ColorMatrixColorFilter(Filtros.conta(projeto, LuzAuto.de(projeto, cenaAtual?.midia?.uri ?: projeto.midias.firstOrNull()?.uri ?: video), cenaAtual?.midia).android()) }
    }
    val montagemAtual by rememberUpdatedState(montagem)
    val mudoAtual by rememberUpdatedState(mudo)
    val velAtual by rememberUpdatedState(projeto.velocidadeDe(cenaAtual?.midia).toFloatOrNull() ?: 1f)

    // janela por cima (exportando, por exemplo) ou fora do app: a prévia para
    val comFoco = androidx.compose.ui.platform.LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(comFoco) { if (!comFoco) tocar = false }
    LaunchedEffect(EstadoPrevia.calar) { if (EstadoPrevia.calar) tocar = false }
    LaunchedEffect(EstadoPrevia.parar) { if (EstadoPrevia.parar) { tocar = false; EstadoPrevia.parar = false } }
    LaunchedEffect(EstadoPrevia.irPara) {
        EstadoPrevia.irPara?.let { pedido = it.coerceIn(0.0, (montagemAtual.plano.duracaoSaida - 0.05).coerceAtLeast(0.0)); tocar = true; EstadoPrevia.irPara = null }
    }
    val dono = androidx.compose.ui.platform.LocalLifecycleOwner.current
    var naFrente by remember { mutableStateOf(false) }
    // tentativas seguidas sem imagem: zeram quando um quadro aparece ou quando a pessoa volta ao aplicativo
    var tentativas by remember(video) { mutableStateOf(0) }
    var desistiu by remember(video) { mutableStateOf(false) }
    DisposableEffect(dono, video) {
        val ouvinte = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) naFrente = true
            if (e == androidx.lifecycle.Lifecycle.Event.ON_PAUSE) {
                naFrente = false
                tocar = false
                try { tocador?.let { if (it.isPlaying) it.pause() } } catch (_: Exception) {}
            }
            // tela apagada ou outro aplicativo na frente: o Android toma o leitor de vídeo e a prévia voltava congelada.
            // Solta ao sair e abre de novo ao voltar, no mesmo ponto.
            if (e == androidx.lifecycle.Lifecycle.Event.ON_STOP) {
                soltarTocador()
                // entrega a mudança já, antes de sair: é o que faz a capa voltar sem esperar a tela recompor
                androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
            }
            // voltou ao aplicativo: esquece as falhas de antes e tenta de novo sozinho
            if (e == androidx.lifecycle.Lifecycle.Event.ON_START) {
                tentativas = 0
                desistiu = false
                if (tocador == null) vezDoTocador++
            }
        }
        dono.lifecycle.addObserver(ouvinte)
        onDispose { dono.lifecycle.removeObserver(ouvinte) }
    }

    var motivoFalha by remember(video) { mutableStateOf("") }
    // chegou um quadro de verdade do tocador de agora: só aqui a capa sai e a contagem de falhas zera
    fun quadroChegou() {
        temQuadro = true
        tentativas = 0
    }
    fun falhar(motivo: String) {
        soltarTocador()
        motivoFalha = motivo
        if (tentativas < ESPERAS_PREVIA.size) {
            tentativas++
            vezDoTocador++
        } else desistiu = true
    }
    LaunchedEffect(textura, vezDoTocador) {
        val st = textura ?: return@LaunchedEffect
        if (tocador != null || desistiu) return@LaunchedEffect
        // depois de uma falha, dá um tempo para o leitor de vídeo do celular ficar livre
        if (tentativas > 0) delay(ESPERAS_PREVIA[tentativas - 1])
        try {
            temQuadro = false
            val mp = android.media.MediaPlayer()
            tocador = mp
            marcaAoAbrir = st.timestamp
            mp.setDataSource(ctx, Uri.parse(video))
            mp.setSurface(android.view.Surface(st))
            mp.setOnPreparedListener { x ->
                if (tocador !== x) return@setOnPreparedListener
                x.isLooping = true
                val som = if (mudoAtual) 0f else 1f
                x.setVolume(som, som)
                x.setOnSeekCompleteListener { busca.chegou() }
                // volta para onde estava (ou mostra o começo) antes de tocar
                busca.ir(x, montagemAtual.plano.paraEntrada(posSaida))
                pedacoAtual = montagemAtual.plano.trechoNaSaida(posSaida)
                // quem toca é o efeito aqui embaixo, respeitando o "pausado"
                pronto = true
            }
            // o próprio tocador avisa quando o primeiro quadro dele vai para a tela
            mp.setOnInfoListener { x, que, _ ->
                if (tocador === x && que == android.media.MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) quadroChegou()
                false
            }
            mp.setOnErrorListener { x, que, extra ->
                // o leitor de vídeo caiu: abre outro no mesmo ponto, em vez de deixar a imagem parada
                if (tocador === x) falhar("o leitor de vídeo deu erro ($que, $extra)")
                true
            }
            mp.prepareAsync()
        } catch (e: Exception) {
            falhar("não abriu (${e.javaClass.simpleName})")
        }
    }

    // Vigia: o som pode abrir e a imagem não. Tocando, com a tela na frente e 8 s sem quadro, abre o tocador de novo.
    // Pausado não conta: há aparelho que não avisa o quadro com o vídeo parado, e a capa já está na tela.
    LaunchedEffect(tocador, temQuadro, naFrente, comFoco, tocar) {
        if (tocador == null || temQuadro || !tocar || !naFrente || !comFoco) return@LaunchedEffect
        delay(8000)
        falhar("sem imagem em 8 segundos")
    }
    LaunchedEffect(desistiu) {
        if (desistiu) withContext(Dispatchers.IO) { ai.editando.app.Erros.anotar(ctx, "A prévia não apareceu: $motivoFalha") }
    }

    LaunchedEffect(tocar, arrastando, mudo, projeto.velocidadeDe(cenaAtual?.midia), pronto, cenaAtual?.midia?.mudo, cenaAtual?.midia?.foto) {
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
        if (emPedacos && pronto && pedido == null) pedido = posSaida.coerceAtMost((montagem.plano.duracaoSaida - 0.05).coerceAtLeast(0.0))
    }
    SonsPrevia(projeto, montagem.sons, tocar && !arrastando && pronto, mudo) { posSaida }
    // o som some junto com o efeito do final, igual ao vídeo exportado
    val fimDoSom = remember(montagem) { if (projeto.somSomeFechamento) Fechamentos.tempo(projeto, montagem.plano.duracaoSaida) else null }
    MusicaPrevia(projeto, tocar && !arrastando && pronto, mudo, { posSaida }, { t -> fimDoSom?.ganho(t) ?: 1f }) { t -> montagemAtual.frases.any { t >= it.inicio - 0.15 && t <= it.fim + 0.25 } }
    LaunchedEffect(montagem, pronto) {
        var ganhoDado = -1f
        while (true) {
            val mp = tocador
            if (mp != null && pronto) {
                val destino = pedido
                if (emPedacos && pedacoAtual >= montagem.plano.trechos.size) {
                    // a pessoa tirou cenas: volta para um ponto que existe
                    pedacoAtual = 0
                    if (destino == null) busca.ir(mp, montagem.plano.trechos.first().inicio)
                }
                if (destino != null && emPedacos) pedacoAtual = montagem.plano.trechoNaSaida(destino)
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
                if (emPedacos && !arrastando && destino == null && busca.livre()) {
                    val este = trechos[pedacoAtual]
                    if (pos >= este.fim - 0.01 || pos < este.inicio - 0.25) {
                        // acabou este pedaço: passa para o próximo da ordem que a pessoa montou
                        val prox = (pedacoAtual + 1) % trechos.size
                        // vídeos que já estão um depois do outro passam direto, sem pular (pular dava um engasgo)
                        val emendado = prox != 0 && kotlin.math.abs(trechos[prox].inicio - este.fim) < 0.09 && pos < trechos[prox].fim
                        pedacoAtual = prox
                        if (!emendado) busca.ir(mp, trechos[prox].inicio)
                    }
                }
                if (!emPedacos && !arrastando && destino == null && busca.livre() && trechos.isNotEmpty() && trechos.none { pos >= it.inicio - 0.02 && pos <= it.fim }) {
                    val proximo = trechos.firstOrNull { it.inicio > pos } ?: trechos.first()
                    busca.ir(mp, proximo.inicio)
                }
                val saida = if (emPedacos) trechos[pedacoAtual].let { x ->
                    val onde = if (busca.livre()) pos else if (destino != null) pos else busca.alvo
                    montagem.plano.comeco(pedacoAtual) + (onde.coerceIn(x.inicio, x.fim) - x.inicio) / montagem.plano.vel(pedacoAtual)
                } else montagem.plano.paraSaida(pos)
                if (varias) {
                    cenaAtual = montagem.plano.cenaEm(saida)
                    cenaAtual?.midia?.id?.let { if (projeto.cenaTocando != it) projeto.cenaTocando = it }
                }
                projeto.posicaoPrevia = saida
                posSaida = saida
                val ganho = fimDoSom?.ganho(saida) ?: 1f
                if (ganho != ganhoDado) {
                    ganhoDado = ganho
                    val som = if (mudoAtual || cenaAtual?.midia?.mudo == true) 0f else ganho
                    try { mp.setVolume(som, som) } catch (_: Exception) {}
                }
                val us = (saida * 1_000_000).toLong()
                montagem.desenhista.escondida = EstadoPrevia.mexendo
                camada = montagem.desenhista.quadro(us)
                val v = montagem.zoom?.em(us / 1_000_000.0)
                if (v != null) {
                    zoom = v[0]; zoomX = v[1]; zoomY = v[2]; giro = v[3]
                } else {
                    zoom = 1f; zoomX = 0f; zoomY = 0f; giro = 0f
                }
                val m = montagem.zoom?.dentro?.invoke(us / 1_000_000.0) ?: CAMERA_PARADA
                if (!m.contentEquals(miolo)) miolo = m
                naFoto = if (varias) MovimentoFoto.dentro(projeto, montagem.plano.cenaEm(saida), prop, saida) else null
                montagem.trilha?.em(us / 1_000_000.0)?.let { rostoX = it[0]; rostoY = it[1] }
            }
            delay(33)
        }
    }

    val largura = if (prop < 1f) Modifier else Modifier.fillMaxWidth()
    // a mídia que está na tela e se ela preenche o quadro (o vídeo ao vivo e a capa usam a mesma conta)
    val midia = cenaAtual?.midia ?: if (varias) montagem.plano.cenas.first().midia else null
    val cortar = Encaixe.encher(projeto, midia, midia?.proporcao ?: aspectoVideo, prop)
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
                .clip(RoundedCornerShape(6.dp))
                .background(Color.Black),
        ) {
            // A tela inteira: o que a exportação faz depois do formato. Com sobras em volta, só as passagens de cena mexem aqui.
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
                val aspectoVideo = midia?.proporcao ?: aspectoVideo
                androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
                    val cw = maxWidth
                    val ch = maxHeight
                    val razaoCaixa = cw / ch
                    // na "janela", o vídeo deitado perde um pouco dos lados
                    val aJanela = if (cortar || midia?.foto == true) aspectoVideo else FundosFormato.janela(projeto, aspectoVideo, prop)
                    // tamanho do vídeo: preenchendo (cortar) ou inteiro (sobras)
                    val (vw, vh) = if (cortar == (aJanela > razaoCaixa)) {
                        (ch * aJanela) to ch
                    } else {
                        cw to (cw / aJanela)
                    }
                    val inteiroW = vh * aspectoVideo
                    if (!cortar && FundosFormato.borrado(projeto.fundoFormato)) {
                        // sobras com o próprio vídeo borrado (aproximação da exportação)
                        val fundo = midia?.let { UltimosQuadros.BORROES.get(it.id) } ?: borrao
                        if (fundo != null) Image(
                            fundo.asImageBitmap(), contentDescription = null, contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize(),
                            colorFilter = androidx.compose.ui.graphics.ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix(Filtros.conta(projeto, LuzAuto.de(projeto, midia?.uri ?: video), midia).android())),
                        ) else Box(Modifier.fillMaxSize().background(Color(0xFF1A1A22)))
                    }
                    // arrastar o vídeo junto com o rosto no modo "cortar e seguir o rosto"
                    val sobraX = (vw - cw).value.coerceAtLeast(0f)
                    val sobraY = (vh - ch).value.coerceAtLeast(0f)
                    val seguirCorte = projeto.fundoFormato == "rosto" && montagem.trilha != null && midia?.foto != true && montagem.trilha.existe(posSaida)
                    val dxDp = if (seguirCorte) ((cw.value / 2f - rostoX * vw.value) + sobraX / 2f).coerceIn(-sobraX / 2f, sobraX / 2f) else 0f
                    val dyDp = if (seguirCorte) ((ch.value / 2f - rostoY * vh.value) + sobraY / 2f).coerceIn(-sobraY / 2f, sobraY / 2f) else 0f
                    // com várias mídias o vídeo leve é quadrado, com cada uma inteira dentro: mostra só a parte dela
                    val lado = if (inteiroW > vh) inteiroW else vh
                    Box(
                        Modifier.align(Alignment.Center).requiredSize(vw, vh).graphicsLayer {
                            val f = naFoto
                            scaleX = f?.get(0) ?: 1f; scaleY = f?.get(0) ?: 1f
                            translationX = dxDp * density + (f?.get(1) ?: 0f) * cw.toPx() / 2f; translationY = dyDp * density - (f?.get(2) ?: 0f) * ch.toPx() / 2f; clip = !cortar || midia != null },
                        contentAlignment = Alignment.Center,
                    ) {
                    Box(
                        Modifier.requiredSize(vw, vh).graphicsLayer {
                            val c = if (cortar) CAMERA_PARADA else miolo
                            scaleX = c[0]; scaleY = c[0]
                            translationX = c[1] * size.width / 2f; translationY = -c[2] * size.height / 2f
                            rotationZ = -c[3]
                        },
                        contentAlignment = Alignment.Center,
                    ) {
                    AndroidView(
                        factory = { c ->
                            android.view.TextureView(c).apply {
                                surfaceTextureListener = object : android.view.TextureView.SurfaceTextureListener {
                                    override fun onSurfaceTextureAvailable(st: android.graphics.SurfaceTexture, larg: Int, alt: Int) { textura = st }

                                    override fun onSurfaceTextureSizeChanged(st: android.graphics.SurfaceTexture, larg: Int, alt: Int) {}

                                    override fun onSurfaceTextureDestroyed(st: android.graphics.SurfaceTexture): Boolean {
                                        soltarTocador()
                                        textura = null
                                        return true
                                    }

                                    override fun onSurfaceTextureUpdated(st: android.graphics.SurfaceTexture) {
                                        // reserva do aviso do tocador. Este chamado também acontece quando a tela só
                                        // volta a aparecer, sem quadro novo: aí a hora do quadro continua a mesma
                                        if (tocador == null || temQuadro || st.timestamp == marcaAoAbrir) return
                                        quadroChegou()
                                    }
                                }
                            }
                        },
                        update = { v -> v.setLayerType(android.view.View.LAYER_TYPE_HARDWARE, corFiltro) },
                        modifier = if (midia != null) Modifier.requiredSize(lado, lado) else Modifier.requiredSize(inteiroW, vh),
                    )
                    }
                    }
                }
            }
            // até a imagem ao vivo chegar, a capa do vídeo fica no lugar dela. Fica sempre montada e só some na hora do
            // desenho: com o app fora da tela nada é recomposto, e mesmo assim ela já precisa estar lá na volta.
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = if (temQuadro) 0f else 1f }) {
                val capa = midia?.let { UltimosQuadros.MINIATURAS.get(it.id) } ?: miniatura ?: borrao
                val imagem = remember(capa) { capa?.asImageBitmap() }
                val cor = remember(projeto.corDe(midia), projeto.luzPronta, midia?.uri) {
                    androidx.compose.ui.graphics.ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix(Filtros.conta(projeto, LuzAuto.de(projeto, midia?.uri ?: video), midia).android()))
                }
                if (imagem != null) Image(
                    imagem, contentDescription = null, contentScale = if (cortar) ContentScale.Crop else ContentScale.Fit,
                    colorFilter = cor, modifier = Modifier.fillMaxSize(),
                ) else Box(Modifier.fillMaxSize().background(FundoExemplo))
            }
            camada?.let {
                Image(it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
            }
            // escurece por baixo do toque: dá para tocar, pausar e arrastar o vídeo enquanto o rosto carrega
            if (procurandoRosto && !desistiu) AvisoRosto(parteRosto) else if (semRosto && querRosto && !desistiu) AvisoSemRosto()
            fun naTela(im: ImagemPorCima) = Partes.dentro(Partes.naSaida(montagem.plano, im.de, im.ate), posSaida)
            val arrumando = if (EstadoPrevia.aba != Ferramenta.Imagem || desistiu) null else projeto.imagens.firstOrNull { it.id == EstadoPrevia.imagem }
            val mexerNela = arrumando != null && !tocar && !arrastando && naTela(arrumando)
            if (desistiu) SemPrevia { tentativas = 0; desistiu = false; vezDoTocador++ }
            else ToquePrevia(
                tocando = tocar,
                arrastando = arrastando,
                posicao = posSaida,
                duracao = duracaoFinal,
                aoTocar = { tocar = !tocar },
                aoArrastar = irPara,
                aoSoltar = { arrastando = false },
                mostrarBotao = !procurandoRosto && !semRosto && !mexerNela,
                // tocou numa imagem de cima do vídeo, em qualquer aba: o vídeo para e ela fica pronta para arrastar
                aoTocarEm = { x, y ->
                    val im = projeto.imagens.lastOrNull { naTela(it) && ImagensPorCima.pega(it, w, h, x * w, y * h, w * 0.02f) }
                    if (im != null) {
                        tocar = false
                        EstadoPrevia.imagem = im.id
                        if (EstadoPrevia.aba != Ferramenta.Imagem) EstadoPrevia.abrirImagem = true
                        // no meio da entrada ela ainda está crescendo: anda até ela assentar
                        Partes.naSaida(montagem.plano, im.de, im.ate).firstOrNull { posSaida >= it.first && posSaida < it.second }?.let { q ->
                            val assentou = q.first + ImagensPorCima.ENTRA + 0.04
                            if (posSaida < assentou && assentou < q.second - 0.3) { pedido = assentou; posSaida = assentou }
                        }
                    }
                    im != null
                },
            )
            // arrumando uma imagem: dá para pegar ela com o dedo
            if (mexerNela && arrumando != null) MexerImagem(projeto, arrumando) { tocar = true }
            // parou o vídeo: oferece mudar o que está neste ponto
            if (!tocar && !arrastando && !desistiu && temQuadro && EstadoPrevia.aba.let { it != null && it != Ferramenta.Partes && it != Ferramenta.Imagem }) Text(
                tr("Mudar aqui"), color = LocalPaleta.current.sobreRoxo, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp).clip(RoundedCornerShape(50)).background(LocalPaleta.current.roxo)
                    .clickable(role = Role.Button) { EstadoPrevia.mudarParte = true }.padding(horizontal = 14.dp, vertical = 10.dp),
            )
        }
    }
    // sem prévia não há o que tocar: no lugar da barra vai a frase, numa largura em que ela cabe inteira
    if (desistiu) Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
        Text(tr("Não consegui mostrar a prévia"), color = LocalPaleta.current.texto, fontSize = 14.sp, lineHeight = 18.sp, textAlign = TextAlign.Center)
    } else BarraPrevia(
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
