package ai.editando.app.ui

import ai.editando.app.Sincronia
import ai.editando.app.Whisper
import android.content.Context
import kotlin.math.sqrt

/**
 * Ouve a fala de cada vídeo SOZINHO, um por vez.
 *
 * Antes o som de todos ia emendado para o reconhecimento de uma vez só. Ele anda em janelas de 30 segundos e, quando
 * o primeiro vídeo terminava a frase, às vezes pulava o resto da janela: o vídeo seguinte ficava sem legenda.
 * Também só ouve o que ainda não foi ouvido, para não perder as palavras que a pessoa já corrigiu.
 */
object FalaDosVideos {
    private const val TAXA = 16000

    /** O volume das partes mais altas (quase sempre a voz). */
    fun volume(a: FloatArray): Float {
        val n = TAXA / 50
        val q = a.size / n
        if (q == 0) return 0f
        val r = FloatArray(q) { i ->
            var s = 0.0
            for (k in i * n until (i + 1) * n) s += a[k] * a[k]
            sqrt(s / n).toFloat()
        }
        r.sort()
        return r[(q * 0.92).toInt().coerceAtMost(q - 1)]
    }

    /** Deixa um vídeo gravado baixinho tão fácil de ouvir quanto os outros, e põe um silêncio no fim. */
    fun arrumar(a: FloatArray, vol: Float = volume(a)): FloatArray {
        val g = (0.10f / vol.coerceAtLeast(1e-5f)).coerceIn(1f, 12f)
        // o reconhecimento ignora pedaços com menos de 1 segundo
        val s = FloatArray(maxOf(a.size + TAXA * 6 / 10, TAXA * 16 / 10))
        for (i in a.indices) s[i] = (a[i] * g).coerceIn(-1f, 1f)
        return s
    }

    private val INVENTADAS = listOf("amara.org", "adriana zanotto", "legendas pela comunidade", "subtítulos realizados", "sous-titres réalisés", "thanks for watching")

    /** Em barulho ou música o reconhecimento às vezes "inventa" créditos de legenda. */
    fun inventada(l: List<Whisper.Palavra>): Boolean = l.size <= 12 && l.joinToString(" ") { it.texto.trim() }.lowercase().let { t -> INVENTADAS.any { it in t } }

    /** Só o que foi dito dentro do vídeo, sem passar do fim dele. */
    fun dentro(l: List<Whisper.Palavra>, dur: Double): List<Whisper.Palavra> = l.filter { (it.inicio + it.fim) / 2 <= dur }
        .map { w -> w.inicio.coerceIn(0.0, dur).let { a -> w.copy(inicio = a, fim = w.fim.coerceIn(a, maxOf(a, dur))) } }

    /**
     * Devolve todas as palavras, no tempo do vídeo leve. [tudo] é o som dele em 16 kHz.
     * [aoOuvir] recebe qual vídeo está sendo ouvido e quantos são.
     */
    fun ouvir(
        ctx: Context, pr: Projeto, tudo: FloatArray, idioma: String, corrigir: Boolean,
        aoBaixar: (Float) -> Unit, aoOuvir: (Int, Int) -> Unit, parar: () -> Boolean = { false }, video: String = "",
    ): List<Whisper.Palavra> {
        if (pr.midias.isEmpty()) {
            if (parar()) return emptyList()
            return Whisper.abrir(ctx, aoBaixar) { aoOuvir(0, 1) }.use { ouvido ->
                if (parar()) return emptyList()
                val l = ouvido.ouvir(tudo, idioma, corrigir).let { if (inventada(it)) emptyList() else it }
                if (video.isNotEmpty() && l.isNotEmpty() && !ouvido.parado && !parar()) MemoriaFala.guardar(ctx, video, idioma, l)
                l
            }
        }
        lembrar(ctx, pr, idioma)
        val bases = pr.midias.filter { !it.foto }.distinctBy { it.offset }
        fun som(m: Midia): FloatArray {
            val a = (m.offset * TAXA).toInt().coerceIn(0, tudo.size)
            return tudo.copyOfRange(a, ((m.offset + m.dur) * TAXA).toInt().coerceIn(a, tudo.size))
        }
        val fila = ArrayList<Midia>()
        for (m in bases.filter { it.uri !in pr.falaDaMidia }.distinctBy { it.uri }) {
            // vídeo mudo: nem precisa ouvir
            if (volume(som(m)) < 0.0015f) pr.falaDaMidia[m.uri] = emptyList() else fila += m
        }
        if (fila.isNotEmpty()) Whisper.abrir(ctx, aoBaixar).use { ouvido ->
            fila.forEachIndexed { i, m ->
                if (parar() || ouvido.parado) return@forEachIndexed
                aoOuvir(i, fila.size)
                val a = arrumar(som(m))
                var l = ouvido.ouvir(a, idioma, corrigir)
                // tem som de voz e não veio nada: tenta mais uma vez, de outro jeito
                if (l.isEmpty() && !ouvido.parado && !parar() && Sincronia.voz(a).count { it } > 80) l = ouvido.ouvir(a, idioma, !corrigir, comExemplo = false)
                if (ouvido.parado) return@forEachIndexed
                val boa = if (inventada(l)) emptyList() else dentro(l, m.dur)
                pr.falaDaMidia[m.uri] = boa
                pr.ouvirOutraVez -= m.uri
                // guarda já: se o app fechar no próximo vídeo, este não precisa ser ouvido de novo
                if (boa.isNotEmpty()) MemoriaFala.guardar(ctx, m.uri, idioma, boa)
            }
        }
        return juntas(pr)
    }

    /** Traz a fala dos vídeos que o app já ouviu alguma vez. Diz se não falta nenhum. */
    fun lembrar(ctx: Context, pr: Projeto, idioma: String): Boolean {
        val videos = pr.midias.filter { !it.foto }.distinctBy { it.uri }
        for (m in videos) if (m.uri !in pr.falaDaMidia && m.uri !in pr.ouvirOutraVez) MemoriaFala.buscar(ctx, m.uri, idioma)?.let { pr.falaDaMidia[m.uri] = dentro(it, m.dur) }
        return videos.all { it.uri in pr.falaDaMidia }
    }

    /** As palavras de todos os vídeos, no tempo do vídeo leve. */
    fun juntas(pr: Projeto): List<Whisper.Palavra> {
        val bases = pr.midias.filter { !it.foto }.distinctBy { it.offset }
        return bases.flatMap { m -> (pr.falaDaMidia[m.uri] ?: emptyList()).map { it.copy(inicio = it.inicio + m.offset, fim = it.fim + m.offset) } }.sortedBy { it.inicio }
    }
}
