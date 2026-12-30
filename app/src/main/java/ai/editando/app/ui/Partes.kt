package ai.editando.app.ui

import ai.editando.app.Whisper
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs

/**
 * Uma mudança que vale só num pedaço do vídeo.
 *
 * [de] e [ate] são segundos do vídeo ORIGINAL: assim a mudança continua no lugar certo quando a pessoa corta,
 * acelera ou troca a ordem das cenas depois.
 */
data class Parte(
    val id: Int,
    val tipo: String,
    val de: Double,
    val ate: Double,
    /** O efeito escolhido, ou "som de antes>som novo" quando é um efeito sonoro ("fora" = calado). */
    val valor: String = "",
    val forca: Float = 60f,
) {
    fun paraJson(): JSONObject = JSONObject().put("id", id).put("tipo", tipo).put("de", de).put("ate", ate).put("valor", valor).put("forca", forca.toDouble())

    companion object {
        /** Sai do vídeo. */
        const val TIRAR = "tirar"
        const val SEM_LEGENDA = "semLegenda"
        const val SEM_ZOOM = "semZoom"
        const val SEM_EFEITO = "semEfeito"
        const val EFEITO = "efeito"
        const val SEM_SONS = "semSons"
        const val SEM_MUSICA = "semMusica"
        /** Um efeito sonoro só: trocado, mais alto, mais baixo ou calado. */
        const val SOM = "som"
        /** O trecho mais forte, que passa também no começo do vídeo, como amostra. */
        const val COMECO = "comeco"
        /** Marca o que foi a edição automática que tirou (a versão curta), para dar para desfazer de uma vez. */
        const val AUTO = "auto"

        fun lista(a: JSONArray?): List<Parte> = if (a == null) emptyList() else (0 until a.length()).map { i ->
            a.getJSONObject(i).let { o -> Parte(o.getInt("id"), o.getString("tipo"), o.getDouble("de"), o.getDouble("ate"), o.optString("valor"), o.optDouble("forca", 60.0).toFloat()) }
        }
    }
}

object Partes {
    /** De um pedaço do vídeo final para os pedaços do original. Um corte de pausa no meio não separa: vai do começo ao fim. */
    fun noOriginal(plano: Plano, de: Double, ate: Double): List<Pair<Double, Double>> {
        val out = ArrayList<Triple<Double, Double, Int>>()
        for (i in plano.trechos.indices) {
            val a = maxOf(de, plano.comeco(i))
            val b = minOf(ate, plano.comeco(i + 1))
            if (b - a <= 0.001) continue
            val x = plano.trechos[i]
            val ini = x.inicio + (a - plano.comeco(i)) * plano.vel(i)
            val fim = x.inicio + (b - plano.comeco(i)) * plano.vel(i)
            val ultimo = out.lastOrNull()
            if (ultimo != null && ultimo.third == x.midia && ini >= ultimo.second - 0.001) out[out.size - 1] = Triple(ultimo.first, fim, x.midia)
            else out += Triple(ini, fim, x.midia)
        }
        return out.map { it.first to it.second }
    }

    /** Onde um pedaço do original aparece no vídeo final (pode ser em mais de um lugar, ou em nenhum). */
    fun naSaida(plano: Plano, de: Double, ate: Double): List<Pair<Double, Double>> {
        val out = ArrayList<Pair<Double, Double>>()
        for (i in plano.trechos.indices) {
            val x = plano.trechos[i]
            val a = maxOf(de, x.inicio)
            val b = minOf(ate, x.fim)
            if (b - a <= 0.001) continue
            val ini = plano.comeco(i) + (a - x.inicio) / plano.vel(i)
            val fim = plano.comeco(i) + (b - x.inicio) / plano.vel(i)
            if (out.isNotEmpty() && ini - out.last().second < 0.02) out[out.size - 1] = out.last().first to fim else out += ini to fim
        }
        return out
    }

    fun naSaida(plano: Plano, partes: List<Parte>, tipo: String): List<Pair<Double, Double>> =
        partes.filter { it.tipo == tipo }.flatMap { naSaida(plano, it.de, it.ate) }.sortedBy { it.first }

    fun dentro(l: List<Pair<Double, Double>>, t: Double) = l.any { t >= it.first && t < it.second }

    /** De 1 (fora do pedaço) a 0 (dentro), passando macio pelas pontas para nada dar tranco. */
    fun fora(l: List<Pair<Double, Double>>, t: Double, macio: Double = 0.25): Float {
        var v = 1.0
        for ((a, b) in l) {
            val d = when { t < a -> (a - t) / macio; t > b -> (t - b) / macio; else -> 0.0 }
            if (d < v) v = d
        }
        return v.coerceIn(0.0, 1.0).let { it * it * (3 - 2 * it) }.toFloat()
    }

    /** Os trechos sem os pedaços que a pessoa tirou. Se não sobrasse nada, fica como estava. */
    fun semOsTirados(trechos: List<Trecho>, tirados: List<Pair<Double, Double>>): List<Trecho> {
        if (tirados.isEmpty()) return trechos
        var l = trechos
        for ((a, b) in tirados) l = l.flatMap { x ->
            if (b <= x.inicio || a >= x.fim) listOf(x)
            else listOf(x.copy(fim = a), x.copy(inicio = b)).filter { it.fim - it.inicio >= 0.12 }
        }
        return if (l.sumOf { it.fim - it.inicio } < 0.4) trechos else l
    }

    /** Aplica no plano o que a pessoa tirou, e esconde a legenda onde ela pediu. */
    fun aplicar(plano: Plano, mantidas: List<Whisper.Palavra>, partes: List<Parte>): Pair<Plano, List<Whisper.Palavra>> {
        if (partes.isEmpty()) return plano to mantidas
        val tirados = partes.filter { it.tipo == Parte.TIRAR }.map { it.de to it.ate }
        val novos = semOsTirados(plano.trechos, tirados)
        var p = plano
        var ps = mantidas
        if (novos != plano.trechos) {
            p = Plano(novos, plano.velocidade, plano.midias)
            ps = ps.filter { w -> !dentro(tirados, (w.inicio + w.fim) / 2) }
        }
        val caladas = partes.filter { it.tipo == Parte.SEM_LEGENDA }.map { it.de to it.ate }
        if (caladas.isNotEmpty()) {
            fun cala(w: Whisper.Palavra) = dentro(caladas, (w.inicio + w.fim) / 2)
            ps = ps.filterNot { it.aMao && cala(it) }
            ps = EditarFala.tirar(ps, ps.indices.filter { cala(ps[it]) })
        }
        // um vídeo só: o melhor trecho abre o vídeo e depois tudo segue na ordem
        val forte = partes.lastOrNull { it.tipo == Parte.COMECO }
        if (forte != null && plano.midias.isEmpty()) comAbertura(p.trechos, forte.de, forte.ate)?.let { p = Plano(it, p.velocidade, p.midias, abertura = true) }
        return p to ps
    }

    /** Os trechos com a amostra na frente, ou nulo se ela já está no começo ou foi cortada. */
    fun comAbertura(trechos: List<Trecho>, de: Double, ate: Double): List<Trecho>? {
        val x = trechos.mapNotNull { t -> maxOf(de, t.inicio).let { a -> minOf(ate, t.fim).let { b -> if (b - a >= 0.9) t.copy(inicio = a, fim = b) else null } } }.maxByOrNull { it.fim - it.inicio } ?: return null
        return if (x.inicio < trechos.first().inicio + 2.0) null else listOf(x) + trechos
    }

    /** O efeito visual que vale agora por causa de um pedaço (nulo = nenhum pedaço manda aqui). */
    fun efeitoEm(plano: Plano, partes: List<Parte>): (Double) -> Parte? {
        val l = partes.filter { it.tipo == Parte.EFEITO || it.tipo == Parte.SEM_EFEITO }.flatMap { x -> naSaida(plano, x.de, x.ate).map { it to x } }
        if (l.isEmpty()) return { null }
        // o último que a pessoa pôs ganha
        return { t -> l.lastOrNull { t >= it.first.first && t < it.first.second }?.second }
    }

    /** O pedaço que faz sentido oferecer: a frase que está sendo falada, ou uns 3 segundos em volta. */
    fun sugerido(frases: List<Frase>, t: Double, duracao: Double): Pair<Double, Double> {
        val f = frases.firstOrNull { t >= it.inicio - 0.1 && t <= it.fim + 0.2 }
        val (a, b) = if (f != null && f.fim - f.inicio > 0.5) f.inicio to f.fim else (t - 1.0) to (t + 2.0)
        val ini = a.coerceIn(0.0, maxOf(0.0, duracao - 0.5))
        return ini to b.coerceIn(minOf(ini + 0.5, duracao), maxOf(minOf(ini + 0.5, duracao), duracao))
    }
}

/** Acrescenta uma mudança num pedaço. No mesmo lugar e do mesmo tipo, a nova troca a antiga. */
fun Projeto.mudarParte(tipo: String, pedacos: List<Pair<Double, Double>>, valor: String = "", forca: Float = 60f) {
    var id = (partes.maxOfOrNull { it.id } ?: 0) + 1
    val iguais = if (tipo == Parte.EFEITO || tipo == Parte.SEM_EFEITO) setOf(Parte.EFEITO, Parte.SEM_EFEITO) else setOf(tipo)
    val ficam = partes.filter { x -> x.tipo !in iguais || pedacos.none { (a, b) -> if (tipo == Parte.SOM) abs(x.de - a) < 0.25 && x.valor.substringBefore('>') == valor.substringBefore('>') else a <= x.de + 0.05 && b >= x.ate - 0.05 } }
    partes = ficam + pedacos.map { (a, b) -> Parte(id++, tipo, a, b, valor, forca) }
}

fun Projeto.tirarParte(id: Int) { partes = partes.filter { it.id != id } }
