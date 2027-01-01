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
 * "Editar tudo pra mim": olha o que a pessoa mandou, escolhe estilo, transições, movimento das fotos e o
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
    private val SEM_FALA_CLARO = listOf("vlog", "luxo", "viral", "fita90", "historia", "cartaz")
    private val SEM_FALA_ESCURO = listOf("historia", "luxo", "treino", "vlog", "fita90", "viral")
    private val ANIMADOS = listOf("viral", "cartaz", "zoeira", "treino", "jogo", "loja", "publicitario")
    private val CALMOS = listOf("clean", "luxo", "historia", "cinematografico", "podcast", "vlog")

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
        // o jeito que a pessoa pediu limita os estilos; dentro dele, vale o que combina com o assunto
        val lista = ordem(palavras, claro).let { l ->
            when (pr.pedeJeito) {
                "animado" -> l.filter { it in ANIMADOS } + ANIMADOS.filter { it !in l && it in setOf("viral", "cartaz", "publicitario") }
                "calmo" -> l.filter { it in CALMOS } + CALMOS.filter { it !in l }
                "legenda" -> listOf("viral", "clean", "podcast")
                else -> l
            }
        }
        val id = lista[Math.floorMod(v, lista.size)]
        val combo = Combinacoes.TODAS.firstOrNull { it.id == id }
        // a chamada é da pessoa: o estilo não pode apagar o que ela escreveu
        val chamada = pr.textoChamada
        if (combo != null) Combinacoes.usar(pr, combo) else Combinacoes.usarEstilo(pr, estiloPorId(id))
        pr.textoChamada = chamada
        aplicarPedido(pr, id)

        // música fica por conta da pessoa: a que o estilo ligou sai, a que ela escolheu continua
        if (pr.musica && pr.musicaDoEstilo) { pr.musica = false; pr.musicaDoEstilo = false }

        // vídeo falado com fotos junto: as fotos entram por cima, para a pessoa não sumir enquanto fala
        var porCima = 0
        if (temFala && pr.pedeJeito != "legenda" && pr.midias.any { it.foto }) porCima = try { pr.fotosPorCima(ctx, video, pr.midias.filter { it.foto }, palavras) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Throwable) { 0 }

        val varias = pr.midias.size > 1 || pr.midias.any { it.foto }
        if (varias) {
            val calmo = id in setOf("luxo", "historia", "clean", "cinematografico", "podcast")
            val n = pr.midias.size
            pr.transicaoCenas = "auto"
            pr.duracaoTransicao = if (calmo) "lenta" else if (n > 10) "rapida" else "normal"
            var base = when { n <= 4 -> 3.0; n <= 8 -> 2.4; n <= 15 -> 1.8; else -> 1.3 } * (if (calmo) 1.25 else 1.0) * doubleArrayOf(1.0, 0.8, 1.2)[v % 3]
            // sem fala, o tamanho pedido se acerta no tempo de cada foto e de cada vídeo
            pr.pedeTamanho.toDoubleOrNull()?.let { alvo -> if (!temFala) base = minOf(base, (alvo / pr.midias.sumOf { if (it.foto) 1.0 else 1.5 }).coerceAtLeast(0.7)) }
            pr.midias = withContext(Dispatchers.IO) { cortarSemFala(ctx, pr.midias, video, palavras, base, null, aoAndar) }
        }
        withContext(Dispatchers.IO) { encurtar(ctx, pr, video, palavras) }

        val nome = if (pr.pedeJeito == "legenda") tr("Só a legenda") else tr("Estilo {0}", combo?.nome ?: estiloPorId(id).nome)
        val extras = listOfNotNull(
            if (varias) tr("{0} cenas", pr.midias.size) else null,
            if (porCima == 1) tr("a foto aparece por cima enquanto você fala") else if (porCima > 1) tr("{0} fotos aparecem por cima enquanto você fala", porCima) else null,
            when {
                pr.partes.none { it.valor == Parte.AUTO } -> if (pr.pedeTamanho == "inteiro") null else tr("o vídeo já era curto, ficou inteiro")
                pr.pedeTamanho == "melhores" -> tr("só os melhores momentos")
                else -> tr("a melhor parte, com começo e fim")
            },
            if (pr.partes.any { it.tipo == Parte.COMECO }) tr("começa pelo trecho mais forte") else if (pr.pedeForte && pr.midias.isEmpty()) tr("o começo já é o trecho mais forte") else null,
        )
        pr.resumoAutomatico = (listOf(nome) + extras).joinToString(", ")
        pr.pedidoFeito = pr.pedido()
        pr.edicoesProntas++
        pr.mostrarResumo = true
    }

    /** O que a pessoa marcou em "Escolher como vai ficar" manda mais do que a receita do estilo. */
    private fun aplicarPedido(pr: Projeto, id: String) {
        when (pr.pedeJeito) {
            "animado" -> {
                pr.velocidade = "1.1"; pr.zoom = true
                if (pr.intensidadeZoom == "suave" || pr.intensidadeZoom == "medio") pr.intensidadeZoom = "forte"
                pr.sfx = true; if (pr.quantidadeSfx == "pouco") pr.quantidadeSfx = "normal"
                if (pr.pedeCortes) { pr.intensidadeCortes = "forte"; pr.respiroCortes = 38f }
            }
            "calmo" -> {
                pr.velocidade = "1.0"; pr.sfx = false; pr.tremida = false
                if (pr.zoom) { pr.tipoZoom = "lento"; pr.intensidadeZoom = "suave" }
            }
            "legenda" -> {
                pr.velocidade = "1.0"; pr.sfx = false; pr.zoom = false; pr.tremida = false; pr.assinatura = false; pr.titulo = false; pr.semFechamentoDoEstilo()
                pr.filtro = "natural"; pr.vinheta = 0f; pr.efeitoVisual = "nenhum"; pr.barraProgresso = "nenhuma"; pr.transicaoCorte = "nenhuma"
            }
        }
        pr.legendas = true
        pr.tirarMuletas = pr.pedeCortes
        pr.tirarRepeticoes = pr.pedeCortes
        if (!pr.pedeCortes) pr.cortarPausas = false
        else if (!pr.cortarPausas) { pr.cortarPausas = true; pr.intensidadeCortes = "leve"; pr.respiroCortes = 90f }
        pr.melhorarVoz = pr.pedeVoz; pr.reduzirRuido = pr.pedeVoz; pr.nivelarVolume = pr.pedeVoz
        pr.chamadaFinal = pr.pedeFinal
        if (pr.pedeFinal) {
            pr.modeloFinal = "auto"
            if (pr.textoChamada.isBlank()) pr.textoChamada = tr("Siga para mais dicas")
        }
        if (id == "loja" && pr.pedeJeito != "legenda") pr.titulo = true
    }

    /** A versão curta e a abertura pelo trecho mais forte. O que sai pode voltar em "Mudar uma parte". */
    private fun encurtar(ctx: Context, pr: Projeto, video: String, palavras: List<Whisper.Palavra>) {
        val outras = pr.partes.filterNot { it.valor == Parte.AUTO || it.tipo == Parte.COMECO }
        pr.partes = outras
        val alvo = pr.pedeTamanho.toDoubleOrNull()
        val melhores = pr.pedeTamanho == "melhores"
        val temFala = palavras.size >= 4
        val forte = pr.pedeForte && pr.midias.isEmpty() && temFala
        if (alvo == null && !melhores && !forte) return
        // com fotos no meio, só os vídeos com fala encurtam; sem fala nenhuma, o tempo já foi acertado cena por cena
        if (pr.midias.isNotEmpty() && !temFala) return
        val som = try {
            (pr.cacheAudio?.takeIf { it.first == video }?.second ?: ai.editando.app.Audio.deUri(ctx, Uri.parse(video), 16000).also { pr.cacheAudio = video to it })
        } catch (_: Throwable) { FloatArray(0) }
        val energia = Momentos.energia(som, 16000)
        val total = if (pr.midias.isEmpty()) maxOf(som.size / 16000.0, palavras.lastOrNull()?.fim ?: 0.0) else pr.midias.maxOf { it.offset + it.fim }
        val vel = pr.velocidade.toDoubleOrNull() ?: 1.0
        val reserva = if (pr.pedeFinal) 1.0 else 0.0
        val frases = if (temFala) Momentos.frases(palavras, energia) else emptyList()
        fun oMaisForte(ficam: List<Pair<Double, Double>>?): Pair<Double, Double>? {
            if (!forte) return null
            return Momentos.maisForte(if (ficam == null) frases else frases.filter { f -> ficam.any { f.de >= it.first - 0.3 && f.ate <= it.second + 0.4 } })
        }
        fun escolher(menos: Double): List<Pair<Double, Double>>? = when {
            alvo == null && !melhores -> null
            !temFala -> Momentos.picos(energia, total, (alvo ?: (total * 0.4).coerceIn(15.0, 60.0)) * vel)
            melhores -> Momentos.melhores(frases, total)
            else -> Momentos.janela(frases, ((alvo ?: 30.0) - reserva) * vel - menos)?.let { listOf(it) }
        }
        val primeiro = (outras.maxOfOrNull { it.id } ?: 0) + 1
        var menos = 0.0
        for (vez in 0..5) {
            val ficam = escolher(menos)
            var id = primeiro
            val novas = ArrayList<Parte>()
            if (ficam != null) {
                val limites = if (pr.midias.isEmpty()) listOf(0.0 to total + 5.0) else pr.midias.filter { Analise.temFala(palavras, it) }.map { it.offset + it.inicio to it.offset + it.fim }
                for ((a, b) in Momentos.oQueSai(ficam, limites)) novas += Parte(id++, Parte.TIRAR, a, b, Parte.AUTO)
            }
            oMaisForte(ficam)?.let { (a, b) -> novas += Parte(id++, Parte.COMECO, a, b) }
            pr.partes = outras + novas
            // confere no plano de verdade: as pausas que o estilo deixa e a amostra do começo também contam no tempo pedido
            if (alvo == null || !temFala) break
            val sobra = Analise.planejar(palavras, total, pr, vel.toFloat()).first.duracaoSaida - alvo * 1.03
            if (sobra <= 0) break
            menos += sobra * vel + 0.4
        }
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
