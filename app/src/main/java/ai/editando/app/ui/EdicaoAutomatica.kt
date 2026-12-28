package ai.editando.app.ui

import ai.editando.app.Whisper
import ai.editando.app.tr
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * "Editar tudo pra mim": olha o que a pessoa mandou, escolhe estilo, música, transições, movimento das fotos e o
 * melhor pedaço de cada vídeo sem fala. Tudo o que ele escolhe continua podendo ser mudado na mão.
 */
object EdicaoAutomatica {
    /** Palavras que só aparecem quando o assunto é aquele mesmo. */
    private val ASSUNTOS = mapOf(
        "loja" to setOf("reais", "preço", "preços", "frete", "desconto", "descontos", "promoção", "loja", "comprar", "compre", "compra", "produto", "produtos", "oferta", "entrega", "cupom", "achadinho", "achadinhos", "barato", "estoque", "shopee", "pix", "revenda", "atacado", "vestido", "blusa", "sandália"),
        "treino" to setOf("treino", "treinar", "academia", "músculo", "músculos", "agachamento", "supino", "creatina", "whey", "hipertrofia", "bíceps", "tríceps", "glúteo", "musculação", "suplemento", "corrida", "maratona", "crossfit", "repetições", "emagrecer"),
        "jogo" to setOf("jogo", "jogar", "jogando", "partida", "boss", "skin", "gameplay", "ranqueada", "kill", "minecraft", "roblox", "fortnite", "valorant", "player", "gamer", "freefire", "gta", "videogame"),
        "aula" to setOf("dica", "dicas", "aprender", "aprenda", "tutorial", "aula", "curso", "explicar", "configurar", "aprendi", "ensinar", "estudar", "prova", "exercício"),
        "historia" to setOf("aconteceu", "história", "descobri", "crime", "mistério", "polícia", "desapareceu", "assassinato", "lenda", "segredo", "investigação", "naquela", "naquele"),
        "zoeira" to setOf("kkk", "kkkk", "engraçado", "engraçada", "zoeira", "meme", "piada", "trollei", "pegadinha", "micão"),
        "vlog" to setOf("viagem", "praia", "rotina", "vlog", "acordei", "passeio", "hotel", "viajar", "viajando", "aeroporto", "almoço"),
        "luxo" to setOf("joia", "joias", "perfume", "elegante", "elegância", "exclusivo", "exclusiva", "imóvel", "apartamento", "cobertura", "arquitetura", "mansão", "relógio"),
    )
    /** Palavras comuns: sozinhas não querem dizer nada, só reforçam. */
    private val APOIO = mapOf(
        "loja" to setOf("link", "grátis", "tamanho", "chegou", "off", "corre", "hoje", "novo", "nova"),
        "treino" to setOf("força", "série", "séries", "perna", "dieta", "disciplina", "peso", "correr", "corpo"),
        "jogo" to setOf("mapa", "fase", "gol", "rank", "matei", "ganhei", "time"),
        "aula" to setOf("como", "passo", "primeiro", "segundo", "terceiro", "exemplo", "erro", "erros", "aprende"),
        "historia" to setOf("anos", "ninguém", "sabia", "noite", "lembro", "dia", "medo", "casa"),
        "zoeira" to setOf("mano", "véi", "rapaz", "doido", "louco", "caraca"),
        "vlog" to setOf("café", "cheguei", "gente", "comigo", "hoje", "manhã"),
        "luxo" to setOf("coleção", "design", "luxo", "detalhe"),
    )
    /** Do que combina com quase tudo para o mais marcante: é a ordem de "Outra versão". */
    private val COM_FALA = listOf("viral", "clean", "cartaz", "publicitario", "podcast", "vlog", "aula")
    private val SEM_FALA_CLARO = listOf("vlog", "luxo", "viral", "fita90", "historia", "cartaz", "noite")
    private val SEM_FALA_ESCURO = listOf("noite", "historia", "luxo", "treino", "vlog", "fita90", "viral")
    private val MUSICA = mapOf("viral" to "Hip-hop", "clean" to "Lo-fi", "publicitario" to "Animada", "podcast" to "Lo-fi", "cinematografico" to "Emocionante")

    /** Os estilos em ordem de quanto combinam com o vídeo. */
    fun ordem(palavras: List<Whisper.Palavra>, claro: Boolean): List<String> {
        if (palavras.size < 4) return if (claro) SEM_FALA_CLARO else SEM_FALA_ESCURO
        val ditas = palavras.map { Analise.normal(it.texto) }
        val vezes = ditas.groupingBy { it }.eachCount()
        // Uma palavra solta não decide: precisa de duas do assunto, ou de uma com bastante apoio.
        val notas = ASSUNTOS.mapValues { (id, l) ->
            l.sumOf { w -> (vezes[w] ?: 0).let { if (it == 0) 0.0 else 1.0 + 0.5 * minOf(it - 1, 2) } } + 0.4 * minOf(3, APOIO.getValue(id).count { it in vezes })
        }.toMutableMap()
        // preço falado: "R$ 49", "49 reais", "20% off"
        val junto = palavras.joinToString(" ") { it.texto.trim() }.lowercase()
        if (Regex("r\\$ ?\\d|\\d ?reais|\\d ?% ?(off|de desconto)").containsMatchIn(junto)) notas["loja"] = (notas["loja"] ?: 0.0) + 1.5
        // conversa comprida pede o jeito calmo de podcast
        val falando = palavras.sumOf { it.fim - it.inicio }
        if (falando > 100) notas["podcast"] = 1.9
        return (notas.filter { it.value >= 1.7 }.entries.sortedByDescending { it.value }.map { it.key } + COM_FALA).distinct()
    }

    /** Monta a edição inteira. [outra] = a pessoa pediu uma versão diferente. */
    suspend fun editar(ctx: Context, pr: Projeto, video: String, palavras: List<Whisper.Palavra>, outra: Boolean = false, aoAndar: (Float) -> Unit = { pr.progressoFala = it }) {
        if (outra) pr.versaoAutomatica++
        val v = pr.versaoAutomatica
        val temFala = palavras.size >= 4
        val claro = withContext(Dispatchers.IO) { luz(ctx, pr, video) } > 0.30f
        val lista = ordem(palavras, claro)
        val id = lista[Math.floorMod(v, lista.size)]
        val combo = Combinacoes.TODAS.firstOrNull { it.id == id }
        if (combo != null) Combinacoes.usar(pr, combo) else Combinacoes.usarEstilo(pr, estiloPorId(id))

        // música: sempre quando ninguém fala; com fala, só a que o estilo pede
        val varias = pr.midias.size > 1 || pr.midias.any { it.foto }
        if ((!temFala || varias) && !pr.musica) {
            pr.musica = true; pr.musicaDoEstilo = true; pr.abaixarMusica = true
            pr.climaMusica = MUSICA[id] ?: "Animada"; pr.faixaMusica = "auto"; pr.inicioMusica = -1f
            pr.volumeMusica = 18f
        }
        if (pr.musica && !temFala && pr.musicaDoEstilo) pr.volumeMusica = 80f
        Musicas.sortear(ctx, pr, outra = outra && pr.musicaDoEstilo)

        if (varias) {
            val calmo = id in setOf("luxo", "historia", "clean", "cinematografico", "podcast")
            val n = pr.midias.size
            pr.transicaoCenas = "auto"
            pr.duracaoTransicao = if (calmo) "lenta" else if (n > 10) "rapida" else "normal"
            val base = when { n <= 4 -> 3.0; n <= 8 -> 2.4; n <= 15 -> 1.8; else -> 1.3 } * (if (calmo) 1.25 else 1.0) * doubleArrayOf(1.0, 0.8, 1.2)[v % 3]
            pr.midias = withContext(Dispatchers.IO) { cortarSemFala(ctx, pr.midias, video, palavras, base, null, aoAndar) }
        }
        val nome = combo?.nome ?: estiloPorId(id).nome
        val faixa = if (pr.musica) Musicas.faixa(ctx, pr)?.nome else null
        pr.resumoAutomatico = when {
            varias && faixa != null -> tr("Estilo {0}, {1} cenas e a música {2}", nome, pr.midias.size, faixa)
            varias -> tr("Estilo {0} e {1} cenas", nome, pr.midias.size)
            faixa != null -> tr("Estilo {0} e a música {1}", nome, faixa)
            else -> tr("Estilo {0}", nome)
        }
        pr.edicoesProntas++
        pr.mostrarResumo = true
    }

    /** Escolhe o tempo de cada foto e o melhor pedaço dos vídeos sem fala. [so] limita às mídias recém-chegadas. */
    fun cortarSemFala(ctx: Context, midias: List<Midia>, video: String, palavras: List<Whisper.Palavra>, base: Double, so: Set<Int>?, aoAndar: (Float) -> Unit): List<Midia> {
        val r = MediaMetadataRetriever()
        try {
            try { r.setDataSource(ctx, Uri.parse(video)) } catch (_: Exception) { return midias }
            return midias.mapIndexed { i, m ->
                aoAndar(i / midias.size.toFloat())
                when {
                    so != null && m.id !in so -> m
                    // a pessoa dividiu este vídeo: respeita os pedaços dela
                    midias.count { it.offset == m.offset } > 1 -> m
                    m.foto -> m.copy(inicio = 0.0, fim = base.coerceIn(0.8, Midia.FOTO_MAX))
                    Analise.temFala(palavras, m.copy(inicio = 0.0, fim = m.dur, mudo = false)) -> m
                    else -> {
                        val alvo = (base * 1.5).coerceAtMost(m.dur - 0.04)
                        if (m.dur <= alvo + 0.6) m.copy(inicio = 0.0, fim = maxOf(0.2, m.dur - 0.04))
                        else melhorPedaco(r, m, alvo).let { m.copy(inicio = it, fim = minOf(it + alvo, m.dur - 0.04)) }
                    }
                }
            }
        } finally {
            r.release()
        }
    }

    /** Onde o vídeo está nítido, claro e com algum movimento, sem o começo e o fim (que costumam tremer). */
    private fun melhorPedaco(r: MediaMetadataRetriever, m: Midia, alvo: Double): Double {
        val passo = maxOf(0.5, m.dur / 16)
        val notas = ArrayList<Pair<Double, Float>>()
        var antes: IntArray? = null
        var t = 0.25
        while (t < m.dur - 0.1) {
            val q = try { r.getFrameAtTime(((m.offset + t) * 1_000_000).toLong(), MediaMetadataRetriever.OPTION_CLOSEST_SYNC) } catch (_: Exception) { null }
            if (q != null) {
                val a = areaDe(m.proporcao, q.width, q.height)
                val c = Bitmap.createBitmap(q, a.left.toInt(), a.top.toInt(), a.width().toInt().coerceIn(1, q.width - a.left.toInt()), a.height().toInt().coerceIn(1, q.height - a.top.toInt()))
                val g = cinza(c)
                notas += t to nota(g, antes)
                antes = g
                if (c !== q) c.recycle()
                q.recycle()
            }
            t += passo
        }
        if (notas.size < 3) return ((m.dur - alvo) / 2).coerceAtLeast(0.0)
        var melhor = 0.0
        var topo = -99f
        var ini = 0.0
        while (ini + alvo <= m.dur - 0.04) {
            val dentro = notas.filter { it.first >= ini && it.first <= ini + alvo }
            if (dentro.isNotEmpty()) {
                var n = dentro.map { it.second }.average().toFloat()
                if (ini < 0.4) n -= 0.12f
                if (ini + alvo > m.dur - 0.5) n -= 0.10f
                if (n > topo) { topo = n; melhor = ini }
            }
            ini += passo / 2
        }
        return melhor
    }

    private const val L = 40

    private fun cinza(b: Bitmap): IntArray {
        val p = Bitmap.createScaledBitmap(b, L, L, true)
        val px = IntArray(L * L)
        p.getPixels(px, 0, L, 0, 0, L, L)
        if (p !== b) p.recycle()
        return IntArray(px.size) { val c = px[it]; ((c shr 16 and 255) * 30 + (c shr 8 and 255) * 59 + (c and 255) * 11) / 100 }
    }

    /** Nitidez, luz e movimento de um quadro (maior = melhor). */
    fun nota(g: IntArray, antes: IntArray?): Float {
        var bordas = 0L
        for (y in 1 until L - 1) for (x in 1 until L - 1) { val i = y * L + x; bordas += abs(4 * g[i] - g[i - 1] - g[i + 1] - g[i - L] - g[i + L]) }
        val nitido = (bordas / ((L - 2f) * (L - 2f)) / 40f).coerceAtMost(1f)
        val luz = g.average().toFloat() / 255f
        val clara = 1f - (abs(luz - 0.48f) / 0.48f).coerceIn(0f, 1f).let { it * it }
        var mexe = 0.4f
        if (antes != null) {
            val d = g.indices.sumOf { abs(g[it] - antes[it]).toLong() } / (g.size * 255f)
            // parado é sem graça; mexer demais é câmera tremendo
            mexe = if (d < 0.08f) 0.3f + d / 0.08f * 0.7f else (1f - (d - 0.08f) / 0.22f).coerceIn(0f, 1f)
        }
        return nitido * 0.5f + clara * 0.3f + mexe * 0.35f
    }

    /** Quanta luz tem no que a pessoa mandou, de 0 a 1. */
    private fun luz(ctx: Context, pr: Projeto, video: String): Float {
        val b = pr.midias.take(8).mapNotNull { UltimosQuadros.MINIATURAS.get(it.id) }.ifEmpty {
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(ctx, Uri.parse(video))
                listOfNotNull(r.getFrameAtTime(1_000_000))
            } catch (_: Exception) {
                emptyList()
            } finally {
                r.release()
            }
        }
        if (b.isEmpty()) return 0.5f
        return b.map { cinza(it).average().toFloat() / 255f }.average().toFloat()
    }
}
