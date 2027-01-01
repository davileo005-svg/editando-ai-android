package ai.editando.app.ui

import kotlin.math.abs

/** Um efeito sonoro com hora marcada no vídeo final. */
data class SomMarcado(
    /** Quando ele começa a tocar. A batida dele cai um pouco depois, em cima do que aparece na tela. */
    val t: Double,
    /** O momento que pediu o som (é a chave para a pessoa mudar só este). */
    val momento: String,
    /** O som que toca (ver [SonsEfeito.SONS]). */
    val som: String,
    val vol: Float,
    /** Quem fica quando dois caem quase juntos: o maior. */
    val peso: Int,
    /** A pessoa calou este. */
    val calado: Boolean = false,
    /** O momento em si, no vídeo final. */
    val hora: Double = t,
)

/**
 * Escolhe quais efeitos sonoros tocam e em que hora. A prévia e o vídeo final usam esta mesma lista,
 * então o que a pessoa ouve antes é o que sai.
 *
 * Regras de quem edita bem: som marca alguma coisa que aparece ou que foi dita; a batida cai em cima da imagem;
 * dois sons nunca se atropelam; troca macia pede silêncio; o mesmo som não se repete em seguida; e o vídeo não
 * começa com um barulho antes da primeira palavra.
 */
object AgendaSons {
    private const val PERTO = 0.32
    private val MACIAS = setOf("dissolver", "desfocar", "escuro", "claro", "revelar")

    /** Palavras que pedem um som próprio: quem edita na mão põe exatamente estes. */
    private val DA_PALAVRA: Map<String, String> = HashMap<String, String>().apply {
        fun por(som: String, vararg ps: String) = ps.forEach { put(it, som) }
        por("money-coin-drop", "dinheiro", "moeda", "moedas", "lucro", "economizar", "economia", "barato", "reais", "money", "dinero", "argent")
        por("money-register", "venda", "vendas", "vendi", "vender", "comprar", "compra", "comprei", "preço", "desconto", "promoção", "faturei", "faturamento", "sale", "venta", "ventas")
        por("mechanical-shutter-light", "foto", "fotos", "câmera", "camera", "print", "selfie", "photo")
        por("notification-message-in-clear", "mensagem", "mensagens", "whatsapp", "notificação", "comentário", "comentários", "direct", "message", "mensaje")
        por("notification-failure-wobble", "errado", "errada", "erro", "erros", "errei", "falhou", "falha", "perdi", "perdeu", "wrong", "mistake", "error", "erreur")
        por("notification-success-chime", "certo", "consegui", "conseguiu", "funciona", "funcionou", "resultado", "resultados", "sucesso", "aprovado", "success", "éxito")
        por("notification-alert-clear", "atenção", "cuidado", "alerta", "urgente", "pare", "proibido", "warning", "stop", "cuidado", "atención")
        por("time-clock-fast", "tempo", "relógio", "minutos", "segundos", "prazo", "time", "minutes", "seconds", "tiempo")
        por("celebration-popper", "parabéns", "aniversário", "presente", "comemorar", "celebrar", "ganhei", "congratulations")
        por("shimmer-medium-bright", "novo", "nova", "lindo", "linda", "maravilhoso", "perfeito", "incrível", "mágica", "beautiful", "amazing")
        por("keyboard-typing-quick-short", "digitar", "digita", "escreve", "escrever", "escreva")
        por("click-mouse-medium", "clica", "clique", "clicar", "toque", "aperta", "click")
        por("click-snap-medium", "rápido", "rapidinho", "pronto", "simples", "fácil", "easy", "fast")
        por("cinematic-drum-big", "segredo", "segredos", "ninguém", "verdade", "bomba", "chocante", "secret")
    }

    fun montar(pr: Projeto, plano: Plano, frases: List<Frase>, destaques: List<Destaque>, cenas: List<Cena>, titulo: String): List<SomMarcado> {
        val dur = plano.duracaoSaida
        // o som do final é uma escolha à parte: toca mesmo com os outros efeitos sonoros desligados
        val doFim = Fechamentos.som(pr, dur)?.let { (som, hora, vol) -> SomMarcado(maxOf(0.0, hora - (SonsEfeito.SONS[som]?.batida ?: 0.0)), "fechamento", som, vol, 11, hora = hora) }
        if (!pr.sfx) return if (doFim == null) emptyList() else mudancasDaPessoa(pr, plano, listOf(doFim))
        val kit = pr.kitSons
        val vezes = HashMap<String, Int>()
        val l = ArrayList<SomMarcado>()
        doFim?.let { l += it }
        fun marcar(hora: Double, momento: String, som: String, vol: Float, peso: Int) {
            if (hora >= dur - 0.05) return
            l += SomMarcado(maxOf(0.0, hora - (SonsEfeito.SONS[som]?.batida ?: 0.0)), momento, som, vol, peso, hora = maxOf(0.0, hora))
        }
        fun por(hora: Double, momento: String, vol: Float, peso: Int) {
            val vez = vezes[momento] ?: 0
            vezes[momento] = vez + 1
            marcar(hora, momento, SonsEfeito.escolher(kit, momento, vez), vol, peso)
        }
        // de quantos em quantos segundos, no mínimo, um som pode tocar
        val vao = when (pr.quantidadeSfx) { "pouco" -> 5.0; "muito" -> 1.4; else -> 2.6 }

        // o que a pessoa colocou na tela
        if (titulo.isNotBlank()) {
            val t = pr.configTitulo.inicio.toDouble()
            por(t + 0.12, "titulo", 0.75f, 9)
            if (pr.configTitulo.animacao == "digitar") por(t + 0.5, "digitar", 0.6f, 9)
        }
        if (pr.chamadaFinal && pr.textoChamada.isNotBlank() && dur > 4) {
            val t = (dur - pr.configChamada.inicio).coerceAtLeast(0.0)
            if (t > 2.5 && Finais.modelo(pr) in setOf("texto", "tela", "faixa")) por(t - 0.02, "antes", 0.4f, 9)
            val modelo = Finais.modelo(pr)
            if (modelo == "texto") por(t + 0.10, "chamada", 0.75f, 10)
            else for ((d, som, vol) in Finais.sons(modelo)) if (d < pr.configChamada.duracao) marcar(t + d, "chamada", som, vol, 10)
        }
        for (im in pr.imagens) if (im.som) for ((a, b) in Partes.naSaida(plano, im.de, im.ate).take(1)) {
            por(a + 0.10, if (im.entrada == "pulo" || im.entrada == "cair") "pulo" else "imagem", 0.8f, 10)
            if (b - a > 2.2 && im.saida != "nenhuma") por(b - ImagensPorCima.SAI / 2, "sai", 0.35f, 5)
        }

        // o que é só do estilo: a etiqueta de preço, o número do passo…
        if (pr.assinatura) {
            val geral = pr.combinacao.ifEmpty { pr.estilo }
            for (id in (plano.cenas.mapNotNull { it.midia.estilo } + geral).distinct()) for (m in Assinaturas.momentos(id, frases, plano)) {
                if ((plano.cenaEm(m.de)?.midia?.estilo ?: geral) != id) continue
                val som = Assinaturas.som(m)
                if (som.isNotEmpty()) marcar(m.de + (if (m.tipo == "painel") 0.24 else 0.10), "estilo", som, 0.6f, 9)
            }
        }

        if (pr.sfxTransicoes) {
            var ultimo = -10.0
            val trocas = Transicoes.doProjeto(pr, plano)
            // com transição, a batida do som cai bem no meio dela
            for (x in trocas) if (x.t - ultimo >= (if (x.cena >= 0) minOf(vao * 0.6, 1.2) else vao * 0.6)) {
                if (x.tipo in MACIAS) continue
                por(x.t + 0.04, "troca", 0.55f, 6)
                ultimo = x.t
            }
            // sem transição escolhida, vai nos cortes (e, num vídeo sem cortes, no começo de algumas frases)
            if (trocas.isEmpty()) {
                val cortes = Transicoes.emendas(plano, 0.5).filter { t -> plano.cenas.none { abs(it.inicio - t) < 0.5 } }
                val lugares = if (cortes.isNotEmpty()) cortes else frases.map { it.inicio }.filterIndexed { i, _ -> i > 0 && (i % 2 == 0 || vao < 2) }
                for (t in lugares) if (t - ultimo >= vao && t > 1.5) {
                    por(t, "corte", 0.42f, 4)
                    ultimo = t
                }
            }
        }
        if (pr.sfxImpacto) {
            // a palavra que pede um som só dela ganha: "foto" faz clique de câmera, "dinheiro" faz moeda
            var ultimo = -10.0
            var ultimoSom = ""
            for (f in frases) for (p in f.palavras) {
                val som = DA_PALAVRA[Analise.normal(p.texto)] ?: continue
                if (p.inicio - ultimo < maxOf(vao, 2.0) || som == ultimoSom || p.inicio < 0.3) continue
                marcar(p.inicio + 0.05, "palavra", som, 0.5f, 7)
                ultimo = p.inicio
                ultimoSom = som
            }
            // sem os gráficos na tela, a batida cai nas palavras fortes da fala
            val horas = destaques.map { it.inicio }.ifEmpty { frases.flatMap { f -> f.palavras.filter { it.forte }.map { it.inicio } } }
            ultimo = -10.0
            for (t in horas) if (t - ultimo >= vao && t > 0.3) { por(t + 0.02, "impacto", 0.55f, 6); ultimo = t }
        }
        // as animações da fala
        for (m in cenas) {
            val t0 = m.inicio + 0.06
            when (m.tipo) {
                "numero" -> { por(t0, "digitar", 0.4f, 8); por(m.inicio + 0.85, "numero", 0.6f, 8) }
                "comparacao" -> { por(t0, "impacto", 0.5f, 8); por(m.inicio + 0.47, "impacto", 0.5f, 8) }
                "dinheiro" -> marcar(m.inicio + 0.3, "palavra", "money-coin-drop", 0.6f, 8)
                "impacto" -> por(t0, "impacto", 0.65f, 8)
                "cartao" -> por(t0, "imagem", 0.5f, 8)
                else -> por(t0, "corte", 0.45f, 8)
            }
        }
        if (pr.sfxCliques) {
            var ultimo = -10.0
            for (f in frases) for (p in f.palavras) if (p.forte && p.inicio - ultimo > 1.5) { por(p.inicio, "clique", 0.5f, 2); ultimo = p.inicio }
        }
        return mudancasDaPessoa(pr, plano, separar(l))
    }

    /** Dois sons quase juntos viram um borrão: fica o mais importante. O som que sobe antes do final é a exceção. */
    fun separar(l: List<SomMarcado>): List<SomMarcado> {
        val out = ArrayList<SomMarcado>()
        for (s in l.sortedWith(compareByDescending<SomMarcado> { it.peso }.thenBy { it.hora })) {
            if (out.none { abs(it.hora - s.hora) < PERTO && !(s.momento == "antes" && it.momento == "chamada") }) out += s
        }
        return out.sortedBy { it.t }
    }

    /** O que a pessoa calou, trocou ou mudou de volume. Os calados continuam na lista, para dar para trazer de volta. */
    private fun mudancasDaPessoa(pr: Projeto, plano: Plano, l: List<SomMarcado>): List<SomMarcado> {
        if (pr.partes.isEmpty()) return l
        val semSons = Partes.naSaida(plano, pr.partes, Parte.SEM_SONS)
        val deles = pr.partes.filter { it.tipo == Parte.SOM }
        return l.mapNotNull { s ->
            if (Partes.dentro(semSons, s.hora + 0.01)) return@mapNotNull null
            val o = plano.paraEntrada(s.hora)
            val m = deles.filter { it.valor.substringBefore('>') == s.momento && abs(it.de - o) < 0.3 }.minByOrNull { abs(it.de - o) } ?: return@mapNotNull s
            val novo = m.valor.substringAfter('>')
            if (novo == "fora") s.copy(calado = true)
            else s.copy(som = novo, vol = s.vol * m.forca / 100f, t = maxOf(0.0, s.hora - (SonsEfeito.SONS[novo]?.batida ?: 0.0)))
        }
    }
}
