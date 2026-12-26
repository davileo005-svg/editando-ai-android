package ai.editando.app.ui

import ai.editando.app.tr

/** O catálogo da aba Legendas: visuais, entradas e cores. O desenho de cada um fica em Legenda.kt. */
object VisuaisLegenda {
    val TODOS = listOf(
        Escolha("padrao", tr("Do estilo"), tr("A legenda do estilo que você escolheu: algumas palavras por vez, e a palavra falada muda de cor.")),
        Escolha("palavra", tr("Uma palavra por vez"), tr("Mostra só UMA palavra por vez, bem grande no meio da tela, entrando com um pulinho. As palavras-chave ficam coloridas. Muito usado em vídeos rápidos.")),
        Escolha("caixa", tr("Caixa na palavra"), tr("A frase aparece inteira e a palavra que está sendo falada ganha uma caixa colorida atrás, como karaokê.")),
        Escolha("karaoke", tr("Karaokê"), tr("A cor vai enchendo cada palavra no tempo exato da fala.")),
        Escolha("empilhada", tr("Empilhada"), tr("Uma palavra embaixo da outra, todas da mesma largura, como capa de cartaz.")),
        Escolha("revista", tr("Revista"), tr("As palavras comuns aparecem pequenas em itálico e a palavra principal da frase aparece enorme e colorida embaixo. Visual elegante, de revista.")),
        Escolha("fita", tr("Fita"), tr("Texto numa tira colorida, como a letra com fundo do Instagram e do TikTok.")),
        Escolha("marcador", tr("Marca-texto"), tr("Passa uma caneta marca-texto na palavra falada e nas palavras fortes.")),
        Escolha("marcador_um", tr("Marca-texto só no principal"), tr("A caneta passa só na palavra mais importante de cada frase, na hora em que ela é falada. Bom para aula e explicação.")),
        Escolha("sublinhado", tr("Sublinhado"), tr("Um risco colorido cresce embaixo da palavra enquanto ela é falada.")),
        Escolha("neon", tr("Neon"), tr("Letras de letreiro aceso. A palavra falada brilha mais.")),
        Escolha("tresd", tr("3D"), tr("Letras com volume, que saltam da tela.")),
        Escolha("adesivo", tr("Adesivo"), tr("Letra colorida com borda branca grossa e um pouco torta, como figurinha.")),
        Escolha("vazado", tr("Vazado"), tr("Só o contorno das letras, e a palavra falada fica cheia de cor.")),
        Escolha("gradiente", tr("Degradê"), tr("Letras que vão do branco para a cor escolhida.")),
        Escolha("duas_cores", tr("Duas cores"), tr("Metade da frase branca e metade colorida.")),
        Escolha("balao", tr("Balão de conversa"), tr("A fala aparece num balão de mensagem.")),
        Escolha("maquina", tr("Máquina de escrever"), tr("As letras são digitadas uma a uma, com o cursor piscando.")),
        Escolha("quadrinhos", tr("Quadrinhos"), tr("Letras gordas com borda grossa e sombra, cada palavra pulando na sua vez. A cara dos vídeos de jogo e desafio.")),
        Escolha("inclinada", tr("Inclinada"), tr("Letras pesadas e tortas para a frente, com um bloco de cor atrás da palavra falada. Muito usada em treino e esporte.")),
        Escolha("cinema", tr("Legenda de cinema"), tr("Pequena e amarelinha embaixo, como em filme legendado.")),
        Escolha("minimo", tr("Discreta"), tr("Letra pequena, fina e minúscula. Para vídeo calmo e elegante.")),
    )

    val ANIMACOES = listOf(
        Escolha("auto", tr("Do estilo"), tr("A entrada que combina com o estilo escolhido.")),
        Escolha("nenhuma", tr("Sem entrada"), tr("A frase aparece direto.")),
        Escolha("pulo", tr("Pulinho"), tr("A frase entra crescendo e assenta, como uma mola.")),
        Escolha("subir", tr("Subindo"), tr("A frase sobe e aparece ao mesmo tempo.")),
        Escolha("lado", tr("De lado"), tr("A frase desliza da esquerda.")),
        Escolha("zoom", tr("De perto"), tr("Começa gigante e encolhe até o lugar.")),
        Escolha("surgir", tr("Surgindo"), tr("Aparece suave, sem se mexer.")),
        Escolha("balanco", tr("Balançando"), tr("Entra balançando de um lado para o outro.")),
        Escolha("aparece", tr("Junto com a voz"), tr("Cada palavra só aparece na hora em que é falada.")),
    )

    val CORES = listOf(
        "padrao" to 0, "amarelo" to 0xFFFFD400.toInt(), "limao" to 0xFFD7FF3A.toInt(), "verde" to 0xFF2EE86B.toInt(), "turquesa" to 0xFF1FE0D0.toInt(),
        "azul" to 0xFF2F9BFF.toInt(), "roxo" to 0xFF8B5CFF.toInt(), "rosa" to 0xFFFF4FA3.toInt(), "vermelho" to 0xFFFF3B3B.toInt(),
        "laranja" to 0xFFFF8A00.toInt(), "manteiga" to 0xFFFDE047.toInt(), "champanhe" to 0xFFE9D3A8.toInt(), "dourado" to 0xFFE8B64C.toInt(), "branco" to 0xFFFFFFFF.toInt(),
    )
    val CORES_TEXTO = listOf(
        "branco" to 0xFFFFFFFF.toInt(), "creme" to 0xFFFFF1D6.toInt(), "amarelo" to 0xFFFFE14D.toInt(), "limao" to 0xFFD7FF3A.toInt(),
        "rosa" to 0xFFFFB3D4.toInt(), "azul" to 0xFFBFE0FF.toInt(), "preto" to 0xFF111111.toInt(),
    )

    /** Alguns visuais têm um jeito próprio de escrever: discreta em minúsculas, quadrinhos em maiúsculas. Nulo = tanto faz. */
    fun caixaNatural(id: String): Boolean? = when (id) {
        "minimo", "cinema", "balao", "maquina" -> false
        "quadrinhos", "inclinada" -> true
        else -> null
    }

    /** Troca o visual já com as letras no jeito dele. Depois a pessoa muda como quiser em "Letras maiúsculas". */
    fun escolher(l: AjusteLegenda, id: String, estilo: String): AjusteLegenda {
        val natural = caixaNatural(id)
        val caixa = natural ?: if (caixaNatural(l.visualLegenda) != null) estilo == "viral" || estilo == "publicitario" else l.caixaAlta
        return l.copy(visualLegenda = id, caixaAlta = caixa)
    }

    /** A entrada de verdade quando a pessoa deixa em "Do estilo". */
    fun entrada(l: AjusteLegenda, estilo: String): String = if (l.animacaoLegenda != "auto") l.animacaoLegenda else when (l.visualLegenda) {
        "padrao" -> if (estilo == "cinematografico" || estilo == "clean") "surgir" else if (estilo == "podcast") "subir" else "nenhuma"
        "revista", "minimo", "cinema" -> "surgir"
        "fita", "balao" -> "pulo"
        else -> "nenhuma"
    }

    fun cor(id: String): Int = CORES.firstOrNull { it.first == id }?.second ?: 0
    fun corTexto(id: String): Int = CORES_TEXTO.firstOrNull { it.first == id }?.second ?: 0xFFFFFFFF.toInt()
}
