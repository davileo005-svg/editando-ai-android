package ai.editando.app.ui.entrada

import androidx.compose.ui.graphics.asImageBitmap
import ai.editando.app.R
import ai.editando.app.tr
import android.content.Context
import android.graphics.Outline
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import android.view.Surface
import android.view.TextureView
import android.view.View
import android.view.ViewOutlineProvider
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt

private const val TAG = "AberturaVideo"

/** Onde a agulha está parada quando não há movimento. */
private const val MEIO = 0.5f

/**
 * Antes e depois da abertura: um vídeo só, com o cru na metade esquerda e o editado na direita
 * do mesmo quadro. À esquerda da agulha aparece o editado; à direita, o cru. Sem som.
 *
 * [parada] = sem movimento (animações desligadas ou foto). Dá para arrastar mesmo assim.
 * [aoQuadro] recebe a posição da agulha e o segundo do vídeo (as barrinhas acompanham).
 * [aoArrastar] recebe a posição do dedo, de 0 a 1.
 * [altura] é a altura do quadro (394 no desenho). [saindo] = a tela está trocando: fica o último quadro.
 */
@Composable
internal fun AntesDepois(
    parada: Boolean,
    saindo: Boolean,
    altura: Float,
    modifier: Modifier,
    aoQuadro: (agulha: Float, segundo: Double) -> Unit,
    aoArrastar: (Float) -> Unit,
) {
    var agulha by remember { mutableFloatStateOf(MEIO) }
    var mao by remember { mutableStateOf<Float?>(null) }
    var tocando by remember { mutableStateOf(false) } // o dedo está em cima
    var toques by remember { mutableStateOf(0) }
    var naTela by remember { mutableStateOf(true) }
    var temQuadro by remember { mutableStateOf(false) }
    var video by remember { mutableStateOf<VideoAntesDepois?>(null) }
    var janela by remember { mutableStateOf<TextureView?>(null) }
    // Na troca de tela a janela do vídeo pode ficar vazia: uma cópia do último quadro fica no lugar.
    val ultimoQuadro = remember(saindo) {
        if (saindo && temQuadro) janela?.bitmap?.takeIf { it.getPixel(it.width / 2, it.height / 2) ushr 24 != 0 } else null
    }
    DisposableEffect(ultimoQuadro) { onDispose { ultimoQuadro?.recycle() } }
    val quadro by rememberUpdatedState(aoQuadro)
    val arrasto by rememberUpdatedState(aoArrastar)

    // App em segundo plano: o vídeo para.
    val dono = LocalLifecycleOwner.current
    DisposableEffect(dono) {
        val olheiro = LifecycleEventObserver { _, evento ->
            if (evento == Lifecycle.Event.ON_STOP) { naTela = false; video?.tocar(false) }
            if (evento == Lifecycle.Event.ON_START) naTela = true
        }
        dono.lifecycle.addObserver(olheiro)
        onDispose { dono.lifecycle.removeObserver(olheiro) }
    }

    // Solta a agulha 2,5 s depois do último toque.
    LaunchedEffect(tocando, toques) {
        // sem movimento a agulha fica onde a pessoa deixou
        if (!parada && !tocando && mao != null) {
            kotlinx.coroutines.delay(2500)
            mao = null
        }
    }

    // O movimento da agulha. Depois de 36 s sem toque o vídeo para, para não gastar bateria.
    LaunchedEffect(parada, toques, naTela, video, mao != null, saindo) {
        val v = video ?: return@LaunchedEffect
        if (saindo) v.tocar(false)
        if (!naTela || saindo) return@LaunchedEffect
        val inicio = agoraEmSegundos()
        var antes = inicio
        while (true) {
            var continua = true
            withFrameNanos { ns ->
                val agora = ns / 1e9
                val dt = (agora - antes).coerceIn(0.0, 0.034)
                antes = agora
                val viva = !parada && agora - inicio < 36
                v.tocar(viva)
                val t = v.segundo
                var alvo = if (viva && v.pronto) {
                    0.5 * ligado(t, 1.5, 2.3) + 0.5 * ligado(t, 4.1, 4.9) - ligado(t, 8.35, 8.8)
                } else MEIO.toDouble()
                val dedo = mao
                if (dedo != null) alvo = dedo.toDouble()
                val passo = if (parada) 1.0 else min(1.0, dt * if (dedo != null) 30 else 16)
                agulha += ((alvo - agulha) * passo).toFloat()
                v.agulha(agulha)
                quadro(agulha, t)
                if (!viva && kotlin.math.abs(alvo - agulha) < 0.002) continua = false
            }
            if (!continua) break
        }
    }

    fun mover(x: Float) {
        val novo = x.coerceIn(0f, 1f)
        arrasto(novo)
        mao = novo
        if (parada) { agulha = novo; video?.agulha(novo); quadro(novo, video?.segundo ?: 3.4) }
    }

    Box(
        modifier
            .size((altura * 222f / 394f).dp, altura.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF232527))
            .pointerInput(Unit) {
                awaitEachGesture {
                    val primeiro = awaitFirstDown()
                    primeiro.consume()
                    tocando = true; toques++
                    mover(primeiro.position.x / size.width)
                    while (true) {
                        val evento = awaitPointerEvent()
                        val dedo = evento.changes.firstOrNull { it.id == primeiro.id } ?: break
                        if (!dedo.pressed) break
                        dedo.consume()
                        mover(dedo.position.x / size.width)
                    }
                    tocando = false
                }
            }
            .semantics {
                contentDescription = tr("Comparar o vídeo cru com o editado")
                progressBarRangeInfo = ProgressBarRangeInfo((agulha * 100).roundToInt().toFloat(), 0f..100f, 9)
                setProgress { alvo -> toques++; mover(alvo / 100f); true }
            },
    ) {
        val raio = 18 * androidx.compose.ui.platform.LocalDensity.current.density
        AndroidView(
            factory = { c ->
                TextureView(c).apply {
                    janela = this
                    outlineProvider = object : ViewOutlineProvider() {
                        override fun getOutline(view: View, outline: Outline) = outline.setRoundRect(0, 0, view.width, view.height, raio)
                    }
                    clipToOutline = true
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(st: SurfaceTexture, largura: Int, altura: Int) {
                            video = VideoAntesDepois(c.applicationContext, st) { post { temQuadro = true } }
                        }
                        override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, largura: Int, altura: Int) { video?.mudouDeTamanho() }
                        override fun onSurfaceTextureUpdated(st: SurfaceTexture) {}
                        // Ao sair da tela o Android chama aqui: solta o player e o OpenGL.
                        // Quem solta a superfície é o próprio vídeo, depois de desligar o OpenGL.
                        override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                            val v = video ?: return true
                            video = null
                            temQuadro = false
                            v.soltar()
                            return false
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
        // A foto aparece até o primeiro quadro do vídeo. Sem movimento ela fica até o primeiro toque.
        if (!temQuadro || (parada && mao == null)) {
            Image(painterResource(R.drawable.antes_depois_capa), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        if (saindo && temQuadro) {
            val foto = ultimoQuadro?.asImageBitmap()
            if (foto != null) Image(foto, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
            else Image(painterResource(R.drawable.antes_depois_capa), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        Etiqueta(tr("Cru"), CoresEntrada.Fundo.copy(alpha = 0.72f), CoresEntrada.Texto, 600,
            Modifier.align(Alignment.TopEnd).padding(10.dp).graphicsLayer { alpha = ((0.8f - agulha) * 8).coerceIn(0f, 1f) })
        Etiqueta(tr("Editado"), CoresEntrada.Lilas, CoresEntrada.Tinta, 650,
            Modifier.align(Alignment.TopStart).padding(10.dp).graphicsLayer { alpha = ((agulha - 0.32f) * 8).coerceIn(0f, 1f) })
        Canvas(Modifier.fillMaxSize()) {
            val a = agulha
            if (a < 0.015f || a > 0.985f) return@Canvas
            val x = a * size.width
            drawLine(CoresEntrada.Lilas, Offset(x, 0f), Offset(x, size.height), 2.5.dp.toPx())
            val u = 1.dp.toPx()
            drawPath(Path().apply { moveTo(x - 8 * u, 0f); lineTo(x + 8 * u, 0f); lineTo(x + 8 * u, 9 * u); lineTo(x, 17 * u); lineTo(x - 8 * u, 9 * u); close() }, CoresEntrada.Lilas)
        }
    }

}

@Composable
private fun Etiqueta(texto: String, fundo: Color, cor: Color, peso: Int, modifier: Modifier) {
    Box(modifier.height(24.dp).clip(RoundedCornerShape(7.dp)).background(fundo).padding(horizontal = 9.dp), contentAlignment = Alignment.Center) {
        Text(texto, style = letra(13, peso, cor))
    }
}

/** 0 antes de [de], 1 depois de [ate], suave no meio. */
private fun ligado(t: Double, de: Double, ate: Double): Double {
    val x = ((t - de) / (ate - de)).coerceIn(0.0, 1.0)
    return x * x * (3 - 2 * x)
}

/**
 * Toca o vídeo e desenha no [saida] com um shader que junta as duas metades na agulha.
 * Tudo (player e OpenGL) roda numa linha de execução própria, fora da tela principal.
 */
private class VideoAntesDepois(
    private val contexto: Context,
    private val saida: SurfaceTexture,
    private val aoPrimeiroQuadro: () -> Unit,
) {
    private val linha = HandlerThread("abertura-video").apply { start() }
    private val fila = Handler(linha.looper)

    @Volatile var segundo = 3.4
        private set
    @Volatile var pronto = false
        private set

    private var querTocar = false
    private var posicaoAgulha = MEIO
    private var solto = false
    private var temImagem = false
    private var avisou = false

    private var tela = EGL14.EGL_NO_DISPLAY
    private var contextoGl = EGL14.EGL_NO_CONTEXT
    private var superficieGl = EGL14.EGL_NO_SURFACE
    private var programa = 0
    private var textura = 0
    private var entrada: SurfaceTexture? = null
    private var superficie: Surface? = null
    private var player: MediaPlayer? = null
    private val matriz = FloatArray(16)
    private val quadrado = ByteBuffer.allocateDirect(8 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        .apply { put(floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)); position(0) }

    init {
        fila.post {
            try {
                ligarGl()
                ligarPlayer()
            } catch (e: Exception) {
                // Sem vídeo a capa continua na tela.
                Log.w(TAG, "não deu para preparar o vídeo da abertura", e)
            }
        }
    }

    fun tocar(sim: Boolean) {
        if (sim == querTocar) return
        querTocar = sim
        fila.post { aplicar() }
    }

    fun agulha(a: Float) {
        if (kotlin.math.abs(a - posicaoAgulha) < 0.0005f) return
        posicaoAgulha = a
        fila.post { desenhar() }
    }

    // Duas vezes: o primeiro quadro depois da mudança ainda pode sair no tamanho antigo.
    fun mudouDeTamanho() = fila.post { desenhar(); desenhar() }

    fun soltar() {
        fila.post {
            if (solto) return@post
            solto = true
            pronto = false
            player?.release(); player = null
            superficie?.release(); superficie = null
            entrada?.release(); entrada = null
            if (tela != EGL14.EGL_NO_DISPLAY) {
                EGL14.eglMakeCurrent(tela, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                if (superficieGl != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(tela, superficieGl)
                if (contextoGl != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(tela, contextoGl)
                EGL14.eglReleaseThread()
                tela = EGL14.EGL_NO_DISPLAY
            }
            saida.release()
            linha.quitSafely()
        }
    }

    private fun aplicar() {
        val p = player ?: return
        if (!pronto) return
        if (querTocar && !p.isPlaying) p.start()
        if (!querTocar && p.isPlaying) p.pause()
    }

    private fun ligarPlayer() {
        val st = SurfaceTexture(textura)
        entrada = st
        st.setOnFrameAvailableListener({
            if (solto) return@setOnFrameAvailableListener
            st.updateTexImage()
            st.getTransformMatrix(matriz)
            temImagem = true
            player?.let { if (pronto) segundo = it.currentPosition / 1000.0 }
            desenhar()
            if (!avisou) { avisou = true; aoPrimeiroQuadro() }
        }, fila)
        superficie = Surface(st)
        player = MediaPlayer().apply {
            contexto.resources.openRawResourceFd(R.raw.antes_depois).use { setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            setSurface(superficie)
            isLooping = true
            setVolume(0f, 0f)
            setOnPreparedListener {
                pronto = true
                // começa num quadro que mostra bem o antes e depois
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) it.seekTo(3400L, MediaPlayer.SEEK_CLOSEST) else it.seekTo(3400)
                aplicar()
            }
            setOnErrorListener { _, o, extra -> Log.w(TAG, "erro no vídeo da abertura: $o / $extra"); pronto = false; true }
            prepareAsync()
        }
    }

    private fun ligarGl() {
        tela = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        val versao = IntArray(2)
        check(EGL14.eglInitialize(tela, versao, 0, versao, 1)) { "eglInitialize" }
        val pedido = intArrayOf(
            EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT, EGL14.EGL_NONE,
        )
        val configs = arrayOfNulls<EGLConfig>(1)
        val quantas = IntArray(1)
        check(EGL14.eglChooseConfig(tela, pedido, 0, configs, 0, 1, quantas, 0) && quantas[0] > 0) { "eglChooseConfig" }
        contextoGl = EGL14.eglCreateContext(tela, configs[0], EGL14.EGL_NO_CONTEXT, intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE), 0)
        superficieGl = EGL14.eglCreateWindowSurface(tela, configs[0], saida, intArrayOf(EGL14.EGL_NONE), 0)
        check(EGL14.eglMakeCurrent(tela, superficieGl, superficieGl, contextoGl)) { "eglMakeCurrent" }

        programa = GLES20.glCreateProgram()
        GLES20.glAttachShader(programa, shader(GLES20.GL_VERTEX_SHADER, VERTICE))
        GLES20.glAttachShader(programa, shader(GLES20.GL_FRAGMENT_SHADER, FRAGMENTO))
        GLES20.glLinkProgram(programa)
        val ok = IntArray(1)
        GLES20.glGetProgramiv(programa, GLES20.GL_LINK_STATUS, ok, 0)
        check(ok[0] != 0) { GLES20.glGetProgramInfoLog(programa) }

        val id = IntArray(1)
        GLES20.glGenTextures(1, id, 0)
        textura = id[0]
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, textura)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
    }

    private fun shader(tipo: Int, codigo: String): Int {
        val s = GLES20.glCreateShader(tipo)
        GLES20.glShaderSource(s, codigo)
        GLES20.glCompileShader(s)
        val ok = IntArray(1)
        GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, ok, 0)
        check(ok[0] != 0) { GLES20.glGetShaderInfoLog(s) }
        return s
    }

    private fun desenhar() {
        if (solto || !temImagem || tela == EGL14.EGL_NO_DISPLAY) return
        // o tamanho vem da própria superfície: se divergir, sobra faixa preta em cima e à direita
        val medida = IntArray(2)
        EGL14.eglQuerySurface(tela, superficieGl, EGL14.EGL_WIDTH, medida, 0)
        EGL14.eglQuerySurface(tela, superficieGl, EGL14.EGL_HEIGHT, medida, 1)
        GLES20.glViewport(0, 0, medida[0], medida[1])
        GLES20.glUseProgram(programa)
        val pos = GLES20.glGetAttribLocation(programa, "aPos")
        GLES20.glEnableVertexAttribArray(pos)
        GLES20.glVertexAttribPointer(pos, 2, GLES20.GL_FLOAT, false, 0, quadrado)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(programa, "uMatriz"), 1, false, matriz, 0)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(programa, "uAgulha"), posicaoAgulha)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, textura)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        EGL14.eglSwapBuffers(tela, superficieGl)
    }

    private companion object {
        const val VERTICE = """
            attribute vec2 aPos;
            varying vec2 vPonto;
            void main() {
                vPonto = vec2((aPos.x + 1.0) * 0.5, (1.0 - aPos.y) * 0.5);
                gl_Position = vec4(aPos, 0.0, 1.0);
            }
        """

        // O quadro tem 956 x 850: cru à esquerda, editado à direita. A primeira linha é ignorada.
        const val FRAGMENTO = """
            #extension GL_OES_EGL_image_external : require
            #ifdef GL_FRAGMENT_PRECISION_HIGH
            precision highp float;
            #else
            precision mediump float;
            #endif
            uniform samplerExternalOES uVideo;
            uniform mat4 uMatriz;
            uniform float uAgulha;
            varying vec2 vPonto;
            void main() {
                float x = vPonto.x * 0.5 + (vPonto.x < uAgulha ? 0.5 : 0.0);
                float y = (1.0 + vPonto.y * 848.0) / 850.0;
                gl_FragColor = texture2D(uVideo, (uMatriz * vec4(x, 1.0 - y, 0.0, 1.0)).xy);
            }
        """
    }
}

/** Posição do dedo dividida em 12 dentes, para o som da régua. */
internal fun denteDaAgulha(x: Float) = floor(x * 12).toInt()
