package ai.editando.app.ui

import android.content.Context
import android.opengl.GLES20
import androidx.media3.common.VideoFrameProcessingException
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * O vídeo inteiro no meio e ele mesmo borrado nas sobras.
 *
 * O desfoque que vem pronto na biblioteca borra a imagem em tamanho cheio, com 200 leituras por ponto: em celular simples
 * a exportação se arrastava ou travava. Aqui a imagem encolhe 8 vezes, é borrada pequena e cresce de volta: fica igual
 * aos olhos e custa quase nada.
 *
 * Recebe só a imagem nítida, no tamanho que for, e monta a tela final de [largura] x [altura]. [escalaX] e [escalaY]
 * dizem quanto da tela a janela da imagem nítida ocupa. [mexer] move a janela (zoom, x e y; metade da tela = 1).
 * [camera] mexe no que aparece dentro dela (zoom, x, y e giro; metade da janela = 1): a janela e o fundo ficam parados.
 */
@UnstableApi
class DesfoqueLeve(
    private val largura: Int, private val altura: Int, private val escalaX: Float, private val escalaY: Float,
    private val mexer: ((Long) -> FloatArray)? = null, private val camera: ((Long) -> FloatArray)? = null,
) : GlEffect {
    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram = Programa(largura, altura, escalaX, escalaY, mexer, camera, useHdr)

    private class Programa(
        private val w: Int, private val h: Int, private val ex: Float, private val ey: Float,
        private val mexer: ((Long) -> FloatArray)?, private val camera: ((Long) -> FloatArray)?, hdr: Boolean,
    ) : BaseGlShaderProgram(hdr, 1) {
        private val cantos: FloatBuffer = ByteBuffer.allocateDirect(32).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)); position(0) }
        private var encolher = 0
        private var borrar = 0
        private var juntar = 0
        private val telas = IntArray(2)
        private val texturas = IntArray(2)
        private var pw = 0; private var ph = 0

        override fun configure(inputWidth: Int, inputHeight: Int): Size {
            // cerca de 90 pontos no lado menor: o borrão fica igual em 720p, 1080p e 4K
            val lado = 90f / minOf(w, h)
            val nw = max(16, (w * lado).toInt()); val nh = max(16, (h * lado).toInt())
            if (encolher == 0) {
                encolher = programa(ENCOLHER); borrar = programa(BORRAR); juntar = programa(JUNTAR)
            }
            if (nw != pw || nh != ph) {
                soltarTelas()
                pw = nw; ph = nh
                val antes = IntArray(1).also { GLES20.glGetIntegerv(GLES20.GL_FRAMEBUFFER_BINDING, it, 0) }
                GLES20.glGenTextures(2, texturas, 0)
                GLES20.glGenFramebuffers(2, telas, 0)
                for (i in 0..1) {
                    GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texturas[i])
                    GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, pw, ph, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null)
                    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
                    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
                    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
                    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
                    GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, telas[i])
                    GLES20.glFramebufferTexture2D(GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0, GLES20.GL_TEXTURE_2D, texturas[i], 0)
                    if (GLES20.glCheckFramebufferStatus(GLES20.GL_FRAMEBUFFER) != GLES20.GL_FRAMEBUFFER_COMPLETE) throw VideoFrameProcessingException("o desfoque não abriu")
                }
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
                GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, antes[0])
            }
            return Size(w, h)
        }

        override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
            // a tela de destino já vem escolhida: guarda para voltar a ela no fim
            val destino = IntArray(1).also { GLES20.glGetIntegerv(GLES20.GL_FRAMEBUFFER_BINDING, it, 0) }
            GLES20.glDisable(GLES20.GL_BLEND)
            pintar(encolher, telas[0], pw, ph, inputTexId) { p -> GLES20.glUniform2f(GLES20.glGetUniformLocation(p, "uPasso"), 0.25f / pw, 0.25f / ph) }
            repeat(2) {
                pintar(borrar, telas[1], pw, ph, texturas[0]) { p -> GLES20.glUniform2f(GLES20.glGetUniformLocation(p, "uPasso"), 1f / pw, 0f) }
                pintar(borrar, telas[0], pw, ph, texturas[1]) { p -> GLES20.glUniform2f(GLES20.glGetUniformLocation(p, "uPasso"), 0f, 1f / ph) }
            }
            val v = mexer?.invoke(presentationTimeUs)
            val z = v?.get(0) ?: 1f
            val c = camera?.invoke(presentationTimeUs) ?: CAMERA_PARADA
            pintar(juntar, destino[0], w, h, inputTexId) { p ->
                GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texturas[0])
                GLES20.glUniform1i(GLES20.glGetUniformLocation(p, "uBorrao"), 1)
                GLES20.glUniform2f(GLES20.glGetUniformLocation(p, "uEscala"), ex * z, ey * z)
                GLES20.glUniform2f(GLES20.glGetUniformLocation(p, "uLugar"), (v?.get(1) ?: 0f) / 2f, (v?.get(2) ?: 0f) / 2f)
                GLES20.glUniform3f(GLES20.glGetUniformLocation(p, "uCamera"), c[0], c[1], c[2])
                val g = Math.toRadians(c[3].toDouble())
                GLES20.glUniform3f(GLES20.glGetUniformLocation(p, "uGiro"), cos(g).toFloat(), sin(g).toFloat(), ex * w / (ey * h))
            }
            GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            val erro = GLES20.glGetError()
            if (erro != GLES20.GL_NO_ERROR) throw VideoFrameProcessingException("desfoque: erro $erro da placa de vídeo", presentationTimeUs)
        }

        private inline fun pintar(p: Int, tela: Int, larg: Int, alt: Int, textura: Int, ajustes: (Int) -> Unit) {
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, tela)
            GLES20.glViewport(0, 0, larg, alt)
            GLES20.glUseProgram(p)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textura)
            GLES20.glUniform1i(GLES20.glGetUniformLocation(p, "uImagem"), 0)
            ajustes(p)
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
            val a = GLES20.glGetAttribLocation(p, "aCanto")
            GLES20.glEnableVertexAttribArray(a)
            GLES20.glVertexAttribPointer(a, 2, GLES20.GL_FLOAT, false, 0, cantos)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
            GLES20.glDisableVertexAttribArray(a)
        }

        private fun programa(fragmento: String): Int {
            fun parte(tipo: Int, texto: String): Int {
                val s = GLES20.glCreateShader(tipo)
                GLES20.glShaderSource(s, texto)
                GLES20.glCompileShader(s)
                val ok = IntArray(1).also { GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, it, 0) }
                if (ok[0] == 0) throw VideoFrameProcessingException("desfoque: " + GLES20.glGetShaderInfoLog(s))
                return s
            }
            val v = parte(GLES20.GL_VERTEX_SHADER, CANTOS)
            val f = parte(GLES20.GL_FRAGMENT_SHADER, fragmento)
            val p = GLES20.glCreateProgram()
            GLES20.glAttachShader(p, v); GLES20.glAttachShader(p, f)
            GLES20.glLinkProgram(p)
            val ok = IntArray(1).also { GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, it, 0) }
            if (ok[0] == 0) throw VideoFrameProcessingException("desfoque: " + GLES20.glGetProgramInfoLog(p))
            GLES20.glDeleteShader(v); GLES20.glDeleteShader(f)
            return p
        }

        private fun soltarTelas() {
            if (texturas[0] == 0) return
            GLES20.glDeleteFramebuffers(2, telas, 0)
            GLES20.glDeleteTextures(2, texturas, 0)
            telas.fill(0); texturas.fill(0)
        }

        override fun release() {
            super.release()
            soltarTelas()
            for (p in listOf(encolher, borrar, juntar)) if (p != 0) GLES20.glDeleteProgram(p)
            encolher = 0; borrar = 0; juntar = 0
        }
    }

    private companion object {
        const val CANTOS = "attribute vec2 aCanto; varying vec2 vOnde; void main() { gl_Position = vec4(aCanto, 0.0, 1.0); vOnde = aCanto * 0.5 + 0.5; }"
        const val CABECA = "#ifdef GL_FRAGMENT_PRECISION_HIGH\nprecision highp float;\n#else\nprecision mediump float;\n#endif\nvarying vec2 vOnde; uniform sampler2D uImagem;\n"

        /** 16 leituras espalhadas dentro de cada ponto pequeno, para a imagem não cintilar. */
        const val ENCOLHER = CABECA + "uniform vec2 uPasso;\nvoid main() { vec4 s = vec4(0.0); for (int y = 0; y < 4; y++) for (int x = 0; x < 4; x++) s += texture2D(uImagem, vOnde + (vec2(float(x), float(y)) - 1.5) * uPasso); gl_FragColor = s / 16.0; }"

        /** Borrão em uma direção (sigma de uns 2,4 pontos; duas passadas dão o borrão final). */
        const val BORRAR = CABECA + "uniform vec2 uPasso;\nvoid main() { vec4 s = texture2D(uImagem, vOnde) * 0.1665; for (int i = 1; i < 7; i++) { float d = float(i); float k = 0.1665 * exp(-d * d / 11.52); s += (texture2D(uImagem, vOnde + uPasso * d) + texture2D(uImagem, vOnde - uPasso * d)) * k; } gl_FragColor = vec4(s.rgb / s.a, 1.0); }"

        /**
         * A janela (uEscala, uLugar) não sai do lugar por causa da câmera: dentro dela, cada ponto procura de onde veio
         * desfazendo o deslocamento, o giro (na proporção certa) e o zoom. Fora dela fica o borrão.
         */
        const val JUNTAR = CABECA + "uniform sampler2D uBorrao; uniform vec2 uEscala; uniform vec2 uLugar; uniform vec3 uCamera; uniform vec3 uGiro;\n" +
            "void main() { vec2 q = (vOnde - 0.5 - uLugar) / uEscala * 2.0; if (abs(q.x) <= 1.0 && abs(q.y) <= 1.0) { vec2 d = q - uCamera.yz; d.x *= uGiro.z; " +
            "d = vec2(d.x * uGiro.x + d.y * uGiro.y, d.y * uGiro.x - d.x * uGiro.y); d.x /= uGiro.z; gl_FragColor = texture2D(uImagem, d / uCamera.x * 0.5 + 0.5); } " +
            "else gl_FragColor = vec4(texture2D(uBorrao, vOnde).rgb, 1.0); }"
    }
}
