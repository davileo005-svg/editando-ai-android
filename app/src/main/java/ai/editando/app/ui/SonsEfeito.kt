package ai.editando.app.ui

import ai.editando.app.Audio
import ai.editando.app.tr
import android.content.Context

/** Um efeito sonoro: o nome para a pessoa e em que segundo dele está a batida (é ela que tem de cair em cima da imagem). */
class Som(val nome: String, val batida: Double)

/**
 * Os efeitos sonoros do app. Todos vêm dentro dele, em boa qualidade: funcionam sem internet e na hora.
 * São do SFX Kit, da Wyzowl, em domínio público (CC0): uso livre, comercial ou não. Ver assets/som/LICENCA.txt.
 */
object SonsEfeito {
    val KITS = listOf(
        Escolha("padrao", tr("Clássico"), tr("Vento nos cortes, batida nos momentos fortes e sininho no final.")),
        Escolha("grave", tr("Grave"), tr("Batidas fundas e fortes, estilo trailer e vídeo de treino.")),
        Escolha("estalos", tr("Leve"), tr("Sons curtos e discretos de tela e papel. Para aula, dica e tecnologia.")),
        Escolha("brilho", tr("Brilho"), tr("Vento macio, brilho e notinhas. Bom para beleza, moda e produto.")),
        Escolha("jogo", tr("Joguinho"), tr("Pancada, moeda e conquista, como nos jogos.")),
        Escolha("zoeira", tr("Zoeira"), tr("Mola, bolha, palma e \"deu errado\". Para vídeo engraçado.")),
    )

    val SONS: Map<String, Som> = linkedMapOf(
        "whoosh-fast-hard" to Som(tr("Vento forte"), 0.092),
        "whoosh-fast-medium" to Som(tr("Vento rápido"), 0.096),
        "whoosh-fast-soft" to Som(tr("Vento leve"), 0.099),
        "whoosh-medium-hard" to Som(tr("Vento que passa forte"), 0.201),
        "whoosh-medium-medium" to Som(tr("Vento que passa"), 0.209),
        "whoosh-medium-soft" to Som(tr("Vento macio"), 0.229),
        "swish-hard" to Som(tr("Chicote"), 0.054),
        "swish-medium" to Som(tr("Risco no ar"), 0.076),
        "swish-soft" to Som(tr("Risco leve"), 0.085),
        "zip-in-medium" to Som(tr("Entra zunindo"), 0.233),
        "zip-out-hard" to Som(tr("Sai zunindo"), 0.011),
        "zip-out-medium" to Som(tr("Sai zunindo leve"), 0.023),
        "swipe-fast-soft" to Som(tr("Dedo na tela"), 0.0),
        "swipe-medium-firm" to Som(tr("Deslizar"), 0.0),
        "appear-flip-quick" to Som(tr("Cartão virando"), 0.155),
        "foley-paper-slide" to Som(tr("Papel deslizando"), 0.006),
        "props-page-turn" to Som(tr("Página virando"), 0.0),
        "foley-card-touch" to Som(tr("Foto na mesa"), 0.01),
        "reverse-whoosh-medium-soft" to Som(tr("Puxada de ar"), 0.679),
        "reverse-whoosh-medium-strong" to Som(tr("Puxada forte"), 0.682),
        "riser-1s-soft" to Som(tr("Som subindo"), 0.982),
        "riser-1s-strong" to Som(tr("Som subindo forte"), 0.984),
        "move-spring" to Som(tr("Mola"), 0.0),
        "move-bounce" to Som(tr("Bola quicando"), 0.011),
        "move-zoom-in" to Som(tr("Aproximação"), 0.489),
        "impact-heavy-firm" to Som(tr("Batida seca"), 0.011),
        "impact-heavy-hard" to Som(tr("Batida forte"), 0.01),
        "impact-heavy-soft" to Som(tr("Batida abafada"), 0.018),
        "impact-medium-hard" to Som(tr("Pancada"), 0.01),
        "impact-deep-hard" to Som(tr("Batida pesada"), 0.01),
        "impact-deep-soft" to Som(tr("Batida funda"), 0.045),
        "boom-hit-soft" to Som(tr("Estrondo leve"), 0.031),
        "boom-hit-medium" to Som(tr("Estrondo"), 0.038),
        "bass-808-short" to Som(tr("Grave 808"), 0.011),
        "bass-sub-drop-short" to Som(tr("Queda grave"), 0.021),
        "cinematic-drum-big" to Som(tr("Tambor de cinema"), 0.011),
        "pop-medium-in" to Som(tr("Estalinho"), 0.011),
        "pop-large-in" to Som(tr("Estalo cheio"), 0.011),
        "pop-large-bubble" to Som(tr("Bolha"), 0.011),
        "pop-small-bubble" to Som(tr("Bolhinha"), 0.01),
        "pop-medium-out" to Som(tr("Estalinho saindo"), 0.012),
        "click-tap-medium" to Som(tr("Toque"), 0.009),
        "click-mouse-medium" to Som(tr("Clique de mouse"), 0.009),
        "click-snap-medium" to Som(tr("Estalar de dedos"), 0.015),
        "click-clap-firm" to Som(tr("Palma"), 0.009),
        "keyboard-typing-quick-short" to Som(tr("Digitando"), 0.0),
        "keyboard-typing-steady-short" to Som(tr("Digitando devagar"), 0.0),
        "writing-marker-tick" to Som(tr("Marcador"), 0.15),
        "writing-highlighter" to Som(tr("Marca-texto"), 0.0),
        "mechanical-shutter-light" to Som(tr("Foto"), 0.01),
        "mechanical-shutter-heavy" to Som(tr("Câmera"), 0.01),
        "tone-ding-high" to Som(tr("Sininho agudo"), 0.0),
        "tone-ding-mid" to Som(tr("Sininho"), 0.0),
        "tone-step-5" to Som(tr("Notinha"), 0.0),
        "notification-success-chime" to Som(tr("Acertou"), 0.0),
        "notification-success-soft" to Som(tr("Deu certo"), 0.0),
        "notification-success-flourish" to Som(tr("Conquista"), 0.0),
        "notification-success-ding-ding" to Som(tr("Resposta certa"), 0.0),
        "notification-failure-wobble" to Som(tr("Deu errado"), 0.0),
        "notification-failure-thud" to Som(tr("Errou"), 0.0),
        "notification-error-soft" to Som(tr("Erro leve"), 0.0),
        "notification-alert-clear" to Som(tr("Atenção"), 0.0),
        "notification-message-in-clear" to Som(tr("Mensagem chegando"), 0.041),
        "shimmer-short-bright" to Som(tr("Brilho"), 0.013),
        "shimmer-short-soft" to Som(tr("Brilho leve"), 0.012),
        "shimmer-short-sparkle" to Som(tr("Purpurina"), 0.012),
        "shimmer-medium-bright" to Som(tr("Brilho longo"), 0.011),
        "sting-bright-short" to Som(tr("Final brilhante"), 0.139),
        "sting-bold-short" to Som(tr("Final forte"), 0.304),
        "sting-minimal-short" to Som(tr("Final simples"), 0.1),
        "sting-playful-short" to Som(tr("Final divertido"), 0.131),
        "sting-warm-short" to Som(tr("Final suave"), 0.107),
        "celebration-popper" to Som(tr("Festa"), 0.01),
        "celebration-applause-small" to Som(tr("Aplausos"), 0.0),
        "money-coin-drop" to Som(tr("Moeda"), 0.01),
        "money-register" to Som(tr("Caixa registradora"), 0.093),
        "data-number-land" to Som(tr("Número"), 0.011),
        "data-countup-short" to Som(tr("Contagem"), 0.0),
        "time-clock-fast" to Som(tr("Relógio"), 0.0),
        "digital-glitch-clear" to Som(tr("Falha digital"), 0.018),
        "digital-blip-clear" to Som(tr("Bip"), 0.011),
        "phone-vibrate-table" to Som(tr("Celular vibrando"), 0.0),
    )

    /**
     * Para cada momento do vídeo, os sons que o pacote usa, em rodízio: o mesmo som repetido em todo corte cansa.
     * corte e troca = mudança de imagem; titulo, imagem, pulo e sai = coisas entrando e saindo da tela;
     * impacto = palavra forte; antes e chamada = o final.
     */
    private val PACOTES: Map<String, Map<String, List<String>>> = mapOf(
        "padrao" to mapOf(
            "corte" to listOf("whoosh-fast-medium", "swish-medium", "whoosh-fast-soft", "swipe-medium-firm"),
            "troca" to listOf("whoosh-medium-medium", "whoosh-fast-hard", "whoosh-medium-soft"),
            "titulo" to listOf("whoosh-medium-medium"), "digitar" to listOf("keyboard-typing-quick-short"),
            "imagem" to listOf("whoosh-medium-soft", "swipe-medium-firm"), "pulo" to listOf("pop-medium-in", "pop-large-in"), "sai" to listOf("whoosh-fast-soft"),
            "impacto" to listOf("impact-heavy-firm", "boom-hit-soft", "impact-deep-soft"), "antes" to listOf("riser-1s-soft"), "chamada" to listOf("tone-ding-mid"),
            "numero" to listOf("data-number-land"), "clique" to listOf("click-tap-medium"),
        ),
        "grave" to mapOf(
            "corte" to listOf("whoosh-fast-hard", "swish-hard", "whoosh-fast-medium"),
            "troca" to listOf("whoosh-medium-hard", "whoosh-fast-hard"),
            "titulo" to listOf("impact-deep-hard"), "digitar" to listOf("keyboard-typing-quick-short"),
            "imagem" to listOf("whoosh-medium-hard"), "pulo" to listOf("impact-heavy-hard"), "sai" to listOf("whoosh-fast-medium"),
            "impacto" to listOf("boom-hit-medium", "bass-808-short", "impact-deep-hard", "impact-heavy-hard"), "antes" to listOf("reverse-whoosh-medium-strong"), "chamada" to listOf("sting-bold-short"),
            "numero" to listOf("impact-medium-hard"), "clique" to listOf("click-snap-medium"),
        ),
        "estalos" to mapOf(
            "corte" to listOf("swipe-fast-soft", "swish-soft", "foley-paper-slide", "appear-flip-quick"),
            "troca" to listOf("props-page-turn", "swipe-medium-firm", "whoosh-fast-soft"),
            "titulo" to listOf("writing-highlighter"), "digitar" to listOf("keyboard-typing-steady-short"),
            "imagem" to listOf("foley-paper-slide"), "pulo" to listOf("pop-medium-in"), "sai" to listOf("swipe-fast-soft"),
            "impacto" to listOf("writing-marker-tick", "pop-medium-in", "data-number-land"), "antes" to listOf("whoosh-medium-soft"), "chamada" to listOf("notification-success-soft"),
            "numero" to listOf("data-countup-short"), "clique" to listOf("click-mouse-medium"),
        ),
        "brilho" to mapOf(
            "corte" to listOf("whoosh-fast-soft", "swish-soft", "whoosh-medium-soft"),
            "troca" to listOf("whoosh-medium-soft", "whoosh-medium-medium"),
            "titulo" to listOf("shimmer-short-soft"), "digitar" to listOf("keyboard-typing-steady-short"),
            "imagem" to listOf("whoosh-medium-soft"), "pulo" to listOf("shimmer-short-bright", "pop-small-bubble"), "sai" to listOf("whoosh-fast-soft"),
            "impacto" to listOf("shimmer-short-bright", "tone-step-5", "shimmer-short-sparkle"), "antes" to listOf("riser-1s-soft"), "chamada" to listOf("sting-bright-short"),
            "numero" to listOf("tone-ding-high"), "clique" to listOf("click-tap-medium"),
        ),
        "jogo" to mapOf(
            "corte" to listOf("zip-out-hard", "swish-hard", "digital-glitch-clear", "whoosh-fast-hard"),
            "troca" to listOf("zip-in-medium", "whoosh-fast-hard"),
            "titulo" to listOf("notification-success-flourish"), "digitar" to listOf("keyboard-typing-quick-short"),
            "imagem" to listOf("zip-in-medium"), "pulo" to listOf("pop-large-in"), "sai" to listOf("zip-out-medium"),
            "impacto" to listOf("impact-medium-hard", "bass-808-short", "impact-heavy-hard"), "antes" to listOf("riser-1s-strong"), "chamada" to listOf("notification-success-flourish"),
            "numero" to listOf("data-countup-short"), "clique" to listOf("digital-blip-clear"),
        ),
        "zoeira" to mapOf(
            "corte" to listOf("zip-out-medium", "swish-medium", "pop-large-bubble", "whoosh-fast-medium"),
            "troca" to listOf("whoosh-fast-hard", "zip-in-medium"),
            "titulo" to listOf("move-spring"), "digitar" to listOf("keyboard-typing-quick-short"),
            "imagem" to listOf("zip-in-medium"), "pulo" to listOf("pop-large-bubble", "move-spring"), "sai" to listOf("zip-out-medium"),
            "impacto" to listOf("pop-large-bubble", "impact-heavy-hard", "click-clap-firm", "move-bounce"), "antes" to listOf("riser-1s-strong"), "chamada" to listOf("celebration-popper"),
            "numero" to listOf("money-coin-drop"), "clique" to listOf("pop-small-bubble"),
        ),
    )

    /** O som do pacote para um [momento]; [vez] faz o rodízio. */
    fun escolher(kit: String, momento: String, vez: Int): String {
        val l = (PACOTES[kit] ?: PACOTES.getValue("padrao"))[momento] ?: listOf("whoosh-fast-medium")
        return l[Math.floorMod(vez, l.size)]
    }

    /** Uma amostra do pacote, na ordem em que os sons aparecem num vídeo. */
    fun amostra(kit: String): List<Pair<String, Double>> = listOf(escolher(kit, "corte", 0) to 0.3, escolher(kit, "impacto", 0) to 1.0, escolher(kit, "corte", 1) to 1.9, escolher(kit, "pulo", 0) to 2.5, escolher(kit, "impacto", 1) to 3.1, escolher(kit, "chamada", 0) to 4.0)

    fun nome(som: String): String = SONS[som]?.nome ?: ""

    /** Os que a pessoa vê quando quer trocar um som, dos mais usados para os mais específicos. */
    val PARA_TROCAR = listOf(
        "whoosh-fast-medium", "whoosh-medium-medium", "whoosh-fast-hard", "whoosh-medium-soft", "swish-medium", "pop-medium-in", "pop-large-bubble", "impact-heavy-firm", "boom-hit-medium", "bass-808-short", "riser-1s-soft",
        "tone-ding-mid", "notification-success-chime", "notification-failure-wobble", "notification-alert-clear", "notification-message-in-clear", "mechanical-shutter-light", "money-coin-drop", "money-register",
        "keyboard-typing-quick-short", "click-mouse-medium", "click-snap-medium", "click-clap-firm", "shimmer-short-bright", "move-spring", "digital-glitch-clear", "time-clock-fast", "celebration-applause-small", "celebration-popper", "cinematic-drum-big",
    )

    /** O som já em amostras, ou vazio se não existir. */
    fun carregar(ctx: Context, som: String, taxa: Int): FloatArray = try {
        if (som in SONS) Audio.deAsset(ctx, "som/$som.ogg", taxa) else FloatArray(0)
    } catch (_: Exception) {
        FloatArray(0)
    }
}
