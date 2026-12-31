package ai.editando.app.ui

import ai.editando.app.Audio
import ai.editando.app.kit.GanchoTexto
import ai.editando.app.tr
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** O que o app já sabe do vídeo que acabou de sair, para a análise não ter de adivinhar. */
class RetratoDaEdicao(
    val frases: List<Frase>, val temLegenda: Boolean, val temTitulo: Boolean, val temChamada: Boolean, val temMusica: Boolean,
    /** A frase mais importante que a edição deixou de fora. */
    val ficouDeFora: String?,
) {
    companion object {
        private var uri = ""
        private var ultimo: RetratoDaEdicao? = null

        @Synchronized fun guardar(onde: String, r: RetratoDaEdicao) { uri = onde; ultimo = r }
        @Synchronized fun de(onde: String): RetratoDaEdicao? = if (onde == uri) ultimo else null

        fun tirar(pr: Projeto, plano: Plano, frases: List<Frase>): RetratoDaEdicao = RetratoDaEdicao(
            frases, pr.legendas && frases.isNotEmpty(), pr.titulo || pr.midias.any { it.titulo.isNotBlank() }, pr.chamadaFinal && pr.textoChamada.isNotBlank(), pr.musica,
            foraDoVideo(pr, plano),
        )

        /** A fala que saiu e não foi dita de novo em outro lugar: gaguejada e repetição não contam. */
        private fun foraDoVideo(pr: Projeto, plano: Plano): String? {
            val todas = Momentos.frases((pr.palavras ?: return null).filter { !it.aMao }, FloatArray(0))
            if (todas.size < 4) return null
            fun ficou(f: Momentos.Trechinho) = plano.trechos.sumOf { max(0.0, min(it.fim, f.ate) - max(it.inicio, f.de)) } > (f.ate - f.de) * 0.45
            val (dentro, fora) = todas.partition { ficou(it) }
            val ditas = dentro.map { f -> f.texto.split(' ').map { Analise.normal(it) }.filter { it.length > 3 }.toSet() }
            return fora.filter { f ->
                val ps = f.texto.split(' ').map { Analise.normal(it) }.filter { it.length > 3 }.toSet()
                ps.size >= 3 && ditas.none { d -> d.intersect(ps).size >= ps.size * 0.6 }
            }.maxByOrNull { it.nota }?.takeIf { it.nota >= 0.9 }?.texto
        }
    }
}

/** O que foi medido no vídeo pronto. */
class MedidasDoVideo(
    val duracao: Double,
    /** Volume a cada décimo de segundo, em decibéis (-90 = silêncio). */
    val som: FloatArray,
    /** O quanto a imagem mudou de uma olhada para a outra (0 a 1) e de quanto em quanto tempo o app olhou. */
    val mudanca: FloatArray, val passo: Double,
    /** Claridade de cada olhada, de 0 a 1. */
    val luz: FloatArray,
    val retrato: RetratoDaEdicao?,
)

/** Uma coisa que o app notou. [hora] é onde ver no vídeo (menor que zero = no vídeo todo). */
class Achado(val bom: Boolean, val titulo: String, val texto: String, val hora: Double = -1.0, val peso: Int = 1)

class LaudoViral(val achados: List<Achado>, val fotos: Map<Int, Bitmap>) {
    val bons get() = achados.filter { it.bom }
    val arrumar get() = achados.filter { !it.bom }.sortedByDescending { it.peso }
}

/**
 * "Análise de viral": olha o vídeo inteiro, com fala ou sem, e diz o que ele tem do que os vídeos que vão bem costumam
 * ter, o que falta e se ficou algo importante de fora. Não dá nota nem chance: ninguém sabe se um vídeo vai viralizar.
 */
object AnaliseViral {
    private fun hora(s: Double) = relogioCurto(max(0.0, s))

    /** As conclusões, só a partir das medidas (sem Android, para dar para testar). */
    fun montar(m: MedidasDoVideo): List<Achado> {
        val out = ArrayList<Achado>()
        val r = m.retrato
        val dur = m.duracao
        val falas = r?.frases ?: emptyList()
        val temFala = falas.sumOf { it.palavras.size } >= 4
        val audivel = m.som.filter { it > -60f }.sorted()
        val medio = if (audivel.isEmpty()) -90f else audivel[(audivel.size * 0.6).toInt().coerceAtMost(audivel.size - 1)]
        val mudo = audivel.size < m.som.size * 0.05 || medio < -55f

        // ---------- o começo: é onde a maioria vai embora
        if (temFala) {
            val t = falas.first().inicio
            if (t <= 0.7) out += Achado(true, tr("Começa direto no assunto"), tr("A primeira palavra sai em {0} segundo. Não tem enrolação.", umaCasa(t)), 0.0)
            else if (t > 1.3) out += Achado(false, tr("Demora para começar"), tr("A primeira palavra só sai em {0} segundos. Corte esse começo parado.", umaCasa(t)), 0.0, 9)
            val frase = falas.flatMap { it.palavras }.let { ps -> val fim = ps.indexOfFirst { it.texto.trimEnd().lastOrNull() in setOf('.', '!', '?') }; ps.take(if (fim in 2..22) fim + 1 else 14).joinToString(" ") { it.texto } }
            val av = GanchoTexto.avaliar(frase)
            if (av.pontos >= 2.0) out += Achado(true, tr("A primeira frase dá vontade de continuar"), tr("“{0}”", frase), 0.0)
            else if (av.pontos < 1.2) out += Achado(false, tr("A primeira frase não dá motivo para ficar"), tr("“{0}” Tente abrir com uma pergunta, um número ou o resultado do vídeo.", frase), 0.0, 8)
        } else if (!mudo && m.som.size > 20) {
            val primeiro = m.som.indexOfFirst { it > medio - 14f } / 10.0
            if (primeiro > 1.5) out += Achado(false, tr("O começo está quieto"), tr("O som só entra em {0} segundos. Comece mais perto da ação.", umaCasa(primeiro)), 0.0, 8)
        }
        val n3 = (3.0 / m.passo).toInt().coerceAtMost(m.mudanca.size)
        if (n3 >= 2) {
            val mexe = m.mudanca.take(n3).max()
            if (mexe >= 0.10f) out += Achado(true, tr("A imagem muda logo no começo"), tr("Nos 3 primeiros segundos já acontece alguma coisa na tela."), 0.0)
            else if (mexe < 0.03f) out += Achado(false, tr("A imagem fica parada no começo"), tr("Nos 3 primeiros segundos quase nada se mexe. Um zoom, um corte ou um texto grande resolve."), 0.0, 7)
        }

        // ---------- o meio: trecho em que nada muda é onde a pessoa rola a tela
        val parado = maiorTrecho(m.mudanca, m.passo) { it < 0.035f }
        val limite = if (dur < 25) 5.0 else 7.0
        if (parado != null && parado.second - parado.first >= limite) out += Achado(
            false, tr("Um pedaço em que a imagem quase não muda"),
            tr("De {0} a {1} a tela fica igual. Ponha um zoom, uma foto ou um corte nesse pedaço.", hora(parado.first), hora(parado.second)), parado.first, 6,
        )
        else if (dur > 8 && m.mudanca.size > 6) {
            val trocas = m.mudanca.count { it >= 0.10f }
            if (trocas >= dur / 6) {
                val cada = "%.0f".format(max(1.0, dur / trocas))
                out += Achado(true, tr("Bom ritmo"), if (cada == "1") tr("A imagem muda de verdade a cada segundo, mais ou menos.") else tr("A imagem muda de verdade a cada {0} segundos, mais ou menos.", cada))
            }
        }
        if (temFala) {
            var pior = 0.0; var onde = 0.0
            for (i in 1 until falas.size) { val g = falas[i].inicio - falas[i - 1].fim; if (g > pior) { pior = g; onde = falas[i - 1].fim } }
            if (pior > 1.8) out += Achado(false, tr("Um silêncio no meio"), tr("Em {0} ninguém fala por {1} segundos. Se não for suspense, corte.", hora(onde), umaCasa(pior)), onde, 5)
            else if (falas.size >= 4 && pior < 1.0) out += Achado(true, tr("A fala não tem buraco"), tr("Nenhum silêncio maior que 1 segundo."))
        } else if (!mudo && dur > 12) {
            // jogo, esporte, paisagem: onde o som sobe mais é onde a coisa acontece
            val j = 15
            var melhor = 0; var topo = -999f
            for (i in 0..m.som.size - j) { var s = 0f; for (k in i until i + j) s += max(-60f, m.som[k]); if (s > topo) { topo = s; melhor = i } }
            val pico = melhor / 10.0
            if (pico > dur * 0.45 && pico > 6 && topo / j > medio + 3f) out += Achado(false, tr("O melhor momento está longe do começo"), tr("O ponto mais forte do som é em {0}. Muita gente não chega até lá: mostre um pedacinho dele logo no início.", hora(pico)), pico, 7)
            else if (pico <= 5 && topo / j > medio + 3f) out += Achado(true, tr("A ação aparece cedo"), tr("O ponto mais forte do som é logo em {0}.", hora(pico)), pico)
        }

        // ---------- o som
        if (mudo) out += Achado(false, tr("O vídeo está sem som"), tr("Ponha uma música ou um som da própria rede na hora de postar."), -1.0, 6)
        else if (medio < -32f) out += Achado(false, tr("O som está baixo"), tr("Quem abre o vídeo no meio dos outros vai ouvir menos. Aumente o volume em Áudio."), -1.0, 6)
        else if (temFala) out += Achado(true, tr("O volume está bom"), tr("Dá para ouvir bem no celular."))

        // ---------- texto na tela
        if (r != null && temFala) {
            if (r.temLegenda) out += Achado(true, tr("Tem legenda"), tr("Quem assiste sem som também entende."))
            else out += Achado(false, tr("Está sem legenda"), tr("Muita gente assiste sem som. Ligue a legenda no editor."), -1.0, 7)
        }

        // ---------- luz
        if (m.luz.isNotEmpty()) {
            val escuro = m.luz.count { it < 0.13f } / m.luz.size.toFloat()
            if (escuro > 0.5f) out += Achado(false, tr("O vídeo está escuro"), tr("Mais da metade dele tem pouca luz. Aumente o brilho em Cor."), -1.0, 4)
        }

        // ---------- o final
        if (temFala) {
            val fim = falas.last().fim
            val sobra = dur - fim
            if (sobra < 0.12) out += Achado(false, tr("Acaba em cima da última palavra"), tr("O final parece cortado antes da hora. Deixe meio segundo depois da fala."), max(0.0, dur - 3), 6)
            else if (sobra > 4.5 && r?.temChamada != true) out += Achado(false, tr("O final fica sobrando"), tr("Depois da última palavra ainda passam {0} segundos. Corte ou ponha uma chamada ali.", umaCasa(sobra)), fim, 4)
        }
        if (r != null) {
            if (r.temChamada) out += Achado(true, tr("Pede alguma coisa no final"), tr("Tem uma chamada: a pessoa sabe o que fazer depois de assistir."), max(0.0, dur - 3))
            else out += Achado(false, tr("Não pede nada no final"), tr("Peça uma coisa só: seguir, salvar ou comentar. Fica em Títulos, Chamada no final."), max(0.0, dur - 3), 3)
        }

        // ---------- o tamanho
        if (dur > 90) out += Achado(false, tr("É um vídeo comprido"), tr("Ele tem {0}. Só vale se cada parte trouxer novidade. Teste também uma versão de 30 segundos em Editar tudo pra mim.", hora(dur)), -1.0, 3)
        else if (dur in 7.0..60.0) out += Achado(true, tr("Tamanho bom"), tr("{0} segundos: dá para assistir inteiro e ver de novo.", "%.0f".format(dur)))
        else if (dur < 5) out += Achado(false, tr("É curto demais"), tr("Com {0} segundos quase não dá tempo de entender.", "%.0f".format(dur)), -1.0, 3)

        // ---------- o que a edição tirou
        r?.ficouDeFora?.let { out += Achado(false, tr("Isto ficou de fora"), tr("“{0}” Se essa parte for importante, traga de volta em Mudar uma parte ou desligue os cortes.", encurtar(it)), -1.0, 5) }
        return out
    }

    private fun encurtar(s: String) = if (s.length <= 110) s else s.take(107).substringBeforeLast(' ') + "…"
    private fun umaCasa(v: Double) = "%.1f".format(java.util.Locale.US, max(0.0, v)).let { if (it.endsWith(".0")) it.dropLast(2) else if (ai.editando.app.Idioma.atual == "en") it else it.replace('.', ',') }

    /** O trecho seguido mais comprido em que todas as medidas passam no [teste]. */
    fun maiorTrecho(v: FloatArray, passo: Double, teste: (Float) -> Boolean): Pair<Double, Double>? {
        var ini = -1; var melhor: Pair<Int, Int>? = null
        for (i in 0..v.size) {
            val ok = i < v.size && teste(v[i])
            if (ok && ini < 0) ini = i
            if (!ok && ini >= 0) { if (melhor == null || i - ini > melhor.second - melhor.first) melhor = ini to i; ini = -1 }
        }
        return melhor?.let { it.first * passo to it.second * passo }
    }

    /** Mede o vídeo pronto. Leva alguns segundos: chamar fora da tela principal. */
    fun analisar(ctx: Context, video: VideoSalvo, aoAndar: (Int, Float) -> Unit, parar: () -> Boolean): LaudoViral? {
        val uri = Uri.parse(video.uri)
        aoAndar(0, 0f)
        val audio = try { Audio.deUri(ctx, uri, 8000) } catch (_: Throwable) { FloatArray(0) }
        if (parar()) return null
        val q = 800
        val som = FloatArray(audio.size / q) { i -> var s = 0.0; for (k in i * q until (i + 1) * q) s += audio[k] * audio[k]; (20 * log10(max(3e-5, sqrt(s / q)))).toFloat() }
        aoAndar(1, 0.3f)
        val r = MediaMetadataRetriever()
        val mudanca = ArrayList<Float>()
        val luz = ArrayList<Float>()
        val guardados = HashMap<Int, Bitmap>()
        var dur = video.duracaoMs / 1000.0
        var passo = 0.5
        try {
            r.setDataSource(ctx, uri)
            r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.let { if (it > 0) dur = it / 1000.0 }
            // no máximo umas 90 olhadas: num celular simples cada uma leva um décimo de segundo
            passo = max(0.5, dur / 90)
            var antes: IntArray? = null
            var t = 0.05
            while (t < dur) {
                if (parar()) return null
                val b = try { if (android.os.Build.VERSION.SDK_INT >= 27) r.getScaledFrameAtTime((t * 1e6).toLong(), MediaMetadataRetriever.OPTION_CLOSEST, 180, 180) else r.getFrameAtTime((t * 1e6).toLong(), MediaMetadataRetriever.OPTION_CLOSEST) } catch (_: Throwable) { null }
                if (b != null) {
                    val p = Bitmap.createScaledBitmap(b, 24, 24, true)
                    val px = IntArray(24 * 24); p.getPixels(px, 0, 24, 0, 0, 24, 24)
                    val g = IntArray(px.size) { val c = px[it]; ((c shr 16 and 255) * 30 + (c shr 8 and 255) * 59 + (c and 255) * 11) / 100 }
                    luz += g.average().toFloat() / 255f
                    antes?.let { a -> var s = 0; for (i in g.indices) s += abs(g[i] - a[i]); mudanca += s / (g.size * 255f) }
                    antes = g
                    val seg = t.toInt()
                    if (seg !in guardados) guardados[seg] = Bitmap.createScaledBitmap(b, 108, max(1, 108 * b.height / b.width), true)
                } else antes?.let { mudanca += 0.05f }
                t += passo
                aoAndar(1, 0.3f + 0.6f * (t / dur).toFloat().coerceAtMost(1f))
            }
        } catch (_: Throwable) {
        } finally {
            try { r.release() } catch (_: Exception) {}
        }
        aoAndar(2, 0.95f)
        val achados = montar(MedidasDoVideo(dur, som, mudanca.toFloatArray(), passo, luz.toFloatArray(), RetratoDaEdicao.de(video.uri)))
        // só ficam as fotos que alguma linha mostra
        val usadas = achados.filter { it.hora >= 0 }.map { it.hora.toInt() }.toSet()
        aoAndar(3, 1f)
        return LaudoViral(achados, guardados.filterKeys { it in usadas })
    }
}
