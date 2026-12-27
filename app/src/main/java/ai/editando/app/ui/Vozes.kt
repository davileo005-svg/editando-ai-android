package ai.editando.app.ui

import ai.editando.app.Audio
import ai.editando.app.VozDsp
import ai.editando.app.VozEfeitos
import ai.editando.app.tr

/** Limpeza da voz e as vozes diferentes. */
object Vozes {
    val TODAS = listOf(
        Escolha("natural", tr("Natural"), tr("A sua voz do jeito que é.")),
        Escolha("locutor", tr("Locutor"), tr("Mais grave, cheia e perto, como em rádio e podcast.")),
        Escolha("grossa", tr("Grossa"), tr("Voz mais grossa.")),
        Escolha("fina", tr("Fina"), tr("Voz mais fina.")),
        Escolha("esquilo", tr("Esquilo"), tr("Bem fininha, de desenho animado.")),
        Escolha("monstro", tr("Monstro"), tr("Bem grossa e assustadora. Também serve para esconder quem está falando.")),
        Escolha("robo", tr("Robô"), tr("Voz metálica de robô.")),
        Escolha("telefone", tr("Telefone"), tr("Como se fosse uma ligação.")),
        Escolha("megafone", tr("Megafone"), tr("Estourada e alta, como em carro de som.")),
        Escolha("eco", tr("Eco"), tr("A voz se repete ao longe.")),
        Escolha("sala", tr("Sala grande"), tr("Um pouco de ambiente, como num auditório.")),
        Escolha("igreja", tr("Igreja"), tr("Muito ambiente, com a voz ecoando no teto.")),
        Escolha("agua", tr("Debaixo d'água"), tr("Abafada e balançando.")),
    )

    /** Limpeza, voz escolhida e velocidade, nesta ordem. Pode mexer em [voz]. */
    fun tratar(pr: Projeto, voz: FloatArray, taxa: Int, ganho: Float, piso: Float, velocidade: Float, a: AjusteAudio = pr.audioGeral()): FloatArray {
        if (a.reduzirRuido) VozEfeitos.limparRuido(voz, taxa, when (a.forcaRuido) { "leve" -> 0.35f; "forte" -> 1f; else -> 0.65f })
        if (a.removerEco) VozEfeitos.tirarEco(voz, taxa)
        VozDsp.processar(voz, taxa, ganho, piso, a.melhorarVoz, a.reduzirRuido, a.removerEco)
        val pronta = VozEfeitos.voz(voz, taxa, a.vozEfeito)
        return if (pr.manterTom) VozDsp.esticar(pronta, taxa, velocidade) else VozEfeitos.acelerar(pronta, velocidade)
    }

    /** Uns segundos da fala já tratados, para a pessoa ouvir antes de exportar. */
    fun amostra(pr: Projeto): FloatArray? {
        val audio = pr.cacheAudio?.second ?: return null
        val taxa = 16000
        val de = ((pr.palavras?.firstOrNull()?.inicio ?: 0.0) * taxa).toInt().coerceIn(0, maxOf(0, audio.size - taxa))
        val x = audio.copyOfRange(de, minOf(audio.size, de + taxa * 7))
        if (x.size < taxa / 2) return null
        val ganho = if (pr.nivelarVolume) Audio.ganhoNivelar(audio, taxa) else 1f
        val y = tratar(pr, x, taxa, ganho, Audio.pisoRuido(audio, taxa), pr.velocidade.toFloatOrNull() ?: 1f)
        for (i in y.indices) y[i] *= pr.volumeVoz / 100f
        VozDsp.limitar(y, taxa, 0.9f)
        return y
    }
}
