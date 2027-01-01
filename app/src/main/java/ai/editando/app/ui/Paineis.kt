package ai.editando.app.ui

import ai.editando.app.Preferencias
import ai.editando.app.tr
import ai.editando.app.Mixagem
import android.graphics.Bitmap
import android.media.MediaPlayer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.Alignment
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** O painel de cada aba do editor. [foto] é um quadro do vídeo da pessoa, para mostrar filtros e efeitos nele. */
@Composable
fun PainelFerramenta(f: Ferramenta, pr: Projeto, prefs: Preferencias, foto: Bitmap?) {
    // quadro pequeno: as miniaturas não precisam do vídeo em tamanho cheio
    val mini = remember(foto) {
        foto?.let { b -> try { Bitmap.createScaledBitmap(b, 200, (200f * b.height / b.width).toInt().coerceAtLeast(1), true) } catch (_: Throwable) { null } }
    }
    // mudando um vídeo só: os exemplos aparecem em cima dele
    val miniDe = pr.alvo(pr.midias)?.let { UltimosQuadros.MINIATURAS.get(it.id) } ?: mini
    when (f) {
        Ferramenta.Tudo, Ferramenta.Cenas, Ferramenta.Estilos, Ferramenta.Imagem, Ferramenta.Partes -> Unit // têm painel próprio (TelaEditar)
        Ferramenta.Legendas -> PainelLegendas(pr, prefs)
        Ferramenta.Cortes -> PainelCortes(pr)
        Ferramenta.Titulos -> PainelTitulos(pr)
        Ferramenta.Efeitos -> PainelEfeitos(pr, miniDe)
        Ferramenta.Musica -> PainelMusica(pr)
        Ferramenta.Audio -> PainelAudio(pr)
        Ferramenta.Cor -> PainelCor(pr, miniDe)
        Ferramenta.Zoom -> PainelZoom(pr)
        Ferramenta.Velocidade -> PainelVelocidade(pr)
        Ferramenta.Formato -> PainelFormato(pr)
        Ferramenta.Marca -> PainelMarca(pr)
        Ferramenta.Final -> PainelFinal(pr, mini)
    }
}

@Composable
private fun PainelLegendas(pr: Projeto, prefs: Preferencias) {
    val videos = pr.midias.filter { !it.foto }
    val alvo = pr.alvo(videos)
    if (alvo != null) AvisoSemFala(pr, alvo)
    val l = pr.legendaDe(alvo)
    val estilo = pr.estiloDe(alvo)
    fun mudar(como: (AjusteLegenda) -> AjusteLegenda) = pr.mudarLegenda(alvo?.id, como)
    LinhaSwitch(tr("Legendas animadas"), null, l.legendas) { v -> mudar { it.copy(legendas = v) } }
    if (!l.legendas) return
    CartoesDe(VisuaisLegenda.TODOS, l.visualLegenda, 122.dp, 74.dp, { id -> mudar { VisuaisLegenda.escolher(it, id, estilo) } }) { o ->
        val chave = "leg|${o.id}|$estilo|${l.corDestaque}|${l.corTextoLegenda}|${l.fonteLegenda}|${FontesLegenda.pronta(l.fonteLegenda)}|${l.caixaAlta}|${pr.fontesProntas}"
        Amostra(chave) { Amostras.legenda(prefs, o.id, estilo, l) }
    }
    val g = lembrarGavetas()
    Spacer(Modifier.height(6.dp))
    Gaveta(g, tr("Cores"), if (l.corDestaque == "padrao") tr("Do estilo") else tr("Personalizadas")) {
        RotuloPainel(tr("Cor do destaque"))
        BolinhasCor(VisuaisLegenda.CORES, l.corDestaque) { v -> mudar { it.copy(corDestaque = v) } }
        if (l.corDestaque == "padrao") Explicacao(tr("A cor que combina com o estilo escolhido. As outras mudam a cor da palavra falada e das palavras-chave."))
        RotuloPainel(tr("Cor das letras"))
        BolinhasCor(VisuaisLegenda.CORES_TEXTO, l.corTextoLegenda) { v -> mudar { it.copy(corTextoLegenda = v) } }
    }
    Gaveta(g, tr("Fonte"), FontesLegenda.OPCOES.firstOrNull { it.id == l.fonteLegenda }?.nome ?: "") {
        Pilulas(
            FontesLegenda.OPCOES.map { it.id to it.nome },
            l.fonteLegenda,
            explicacoes = FontesLegenda.OPCOES.associate { it.id to it.explicacao },
        ) { v -> mudar { it.copy(fonteLegenda = v) } }
    }
    val tamanhos = listOf("pp" to tr("Mínima"), "p" to tr("Pequena"), "m" to tr("Média"), "g" to tr("Grande"), "gg" to tr("Gigante"))
    Gaveta(g, tr("Tamanho"), tamanhos.firstOrNull { it.first == l.tamanhoLegenda }?.second ?: "") {
        Pilulas(
            tamanhos,
            l.tamanhoLegenda,
            explicacoes = mapOf(
                "pp" to tr("A menor de todas: discreta, quase não tampa o vídeo."),
                "p" to tr("Pequena, para vídeos com bastante coisa na tela."),
                "m" to tr("Tamanho padrão, fácil de ler no celular."),
                "g" to tr("Grande, para chamar bastante atenção."),
                "gg" to tr("Enorme: a legenda vira a estrela do vídeo."),
            ),
        ) { v -> mudar { it.copy(tamanhoLegenda = v) } }
    }
    val lugares = listOf(
        "cima" to tr("Em cima"), "meio" to tr("Meio"), "esquerda" to tr("Meio-esquerda"),
        "direita" to tr("Meio-direita"), "meio_baixo" to tr("Meio-baixo"), "baixo" to tr("Embaixo"),
    )
    Gaveta(g, tr("Posição"), lugares.firstOrNull { it.first == l.posicaoLegenda }?.second ?: "") {
        Pilulas(
            lugares,
            l.posicaoLegenda,
            explicacoes = mapOf(
                "cima" to tr("Legenda na parte de cima da tela. Boa quando você aparece da cintura pra baixo."),
                "meio" to tr("Bem no centro da tela, chama mais atenção."),
                "esquerda" to tr("No meio da altura, encostada do lado esquerdo. Use quando você está do lado direito do vídeo."),
                "direita" to tr("No meio da altura, encostada do lado direito. Use quando você está do lado esquerdo do vídeo."),
                "meio_baixo" to tr("Entre o meio e embaixo: não tampa o rosto e fica longe dos botões do Reels e do TikTok."),
                "baixo" to tr("Na parte de baixo, como legenda de filme."),
            ),
        ) { v -> mudar { it.copy(posicaoLegenda = v, alturaLegenda = 0f) } }
        LinhaAjuste(tr("Subir ou descer um pouco"), l.alturaLegenda) { v -> mudar { it.copy(alturaLegenda = v) } }
    }
    if (l.visualLegenda != "palavra") Gaveta(g, tr("Entrada e ritmo"), nomeDe(VisuaisLegenda.ANIMACOES, l.animacaoLegenda)) {
        RotuloPainel(tr("Como a frase entra"))
        PilulasDe(VisuaisLegenda.ANIMACOES, l.animacaoLegenda) { v -> mudar { it.copy(animacaoLegenda = v) } }
        RotuloPainel(tr("Palavras por vez"))
        Pilulas(listOf("auto" to tr("Automático"), "2" to tr("Até 2"), "3" to tr("Até 3"), "4" to tr("Até 4"), "6" to tr("Até 6"), "9" to tr("Frase inteira")), l.palavrasPorVez) { v -> mudar { it.copy(palavrasPorVez = v) } }
    }
    Gaveta(g, tr("Palavras e emojis"), ligados(listOf(l.caixaAlta, l.palavrasChave, l.coresInteligentes, l.emojis).count { it })) {
        LinhaSwitch(tr("Letras maiúsculas"), tr("Escreve a legenda toda em LETRAS GRANDES."), l.caixaAlta) { v -> mudar { it.copy(caixaAlta = v) } }
        LinhaSwitch(tr("Palavras-chave em destaque"), tr("Números, preços e palavras fortes ganham cor"), l.palavrasChave) { v -> mudar { it.copy(palavrasChave = v) } }
        LinhaSwitch(tr("Cores inteligentes"), tr("Verde para número e palavra boa, vermelho para o que deu errado"), l.coresInteligentes) { v -> mudar { it.copy(coresInteligentes = v) } }
        LinhaSwitch(tr("Emojis automáticos"), tr("Coloca um emoji nas frases mais fortes"), l.emojis) { v -> mudar { it.copy(emojis = v) } }
    }
}

private fun ligados(n: Int) = if (n == 0) tr("Nenhum ligado") else if (n == 1) tr("1 ligado") else tr("{0} ligados", n)

internal fun tempoCurto(s: Double) = "%d:%02d".format(s.toInt() / 60, s.toInt() % 60)

@Composable
private fun PainelCortes(pr: Projeto) {
    val alvo = pr.alvo(pr.midias.filter { !it.foto })
    val a = pr.cortesDe(alvo)
    fun mudar(como: (AjusteCortes) -> AjusteCortes) = pr.mudarCortes(alvo?.id, como)
    pr.resumoCortes?.let { (n, antes, depois) ->
        Explicacao(if (n == 0) tr("Nenhum corte com estas opções. O vídeo fica com {0}.", tempoCurto(depois)) else if (n == 1) tr("1 corte: de {0} para {1}.", tempoCurto(antes), tempoCurto(depois)) else tr("{0} cortes: de {1} para {2}.", n, tempoCurto(antes), tempoCurto(depois)))
    }
    LinhaSwitch(tr("Cortar pausas"), tr("Tira os silêncios e deixa o ritmo rápido"), a.cortarPausas) { mudar { x -> x.copy(cortarPausas = it) } }
    if (a.cortarPausas) {
        RotuloPainel(tr("Intensidade dos cortes"))
        Pilulas(
            listOf("minimo" to tr("Mínima"), "leve" to tr("Leve"), "normal" to tr("Normal"), "forte" to tr("Forte"), "turbo" to tr("Turbo")),
            a.intensidadeCortes,
            explicacoes = mapOf(
                "minimo" to tr("Corta só os silêncios muito longos."),
                "leve" to tr("Corta só as pausas longas. O vídeo fica mais natural."),
                "normal" to tr("Corta as pausas comuns. Ritmo bom para Reels e TikTok."),
                "forte" to tr("Corta até as pausas curtas. Fica bem rápido, sem respiro."),
                "turbo" to tr("Corta quase todo respiro. Uma fala emenda na outra."),
            ),
        ) { mudar { x -> x.copy(intensidadeCortes = it) } }
    }
    val g = lembrarGavetas()
    Spacer(Modifier.height(6.dp))
    if (a.cortarPausas) Gaveta(g, tr("Respiro entre as falas"), porcento(a.respiroCortes)) { LinhaSlider(tr("Respiro entre as falas"), a.respiroCortes, { mudar { x -> x.copy(respiroCortes = it) } }) }
    Gaveta(g, tr("Limpar a fala"), ligados(listOf(a.tirarMuletas, a.tirarVicios, a.tirarRepeticoes).count { it })) {
    LinhaSwitch(tr("Tirar \"éé\", \"hum\" e \"tipo\""), tr("Remove as palavras de enrolação"), a.tirarMuletas) { mudar { x -> x.copy(tirarMuletas = it) } }
    LinhaSwitch(tr("Tirar \"né\", \"tá\", \"aí\" e \"então\""), tr("Só quando a palavra está solta entre pausas"), a.tirarVicios) { mudar { x -> x.copy(tirarVicios = it) } }
    LinhaSwitch(tr("Tirar repetições"), tr("Remove gaguejadas como \"eu eu\""), a.tirarRepeticoes) { mudar { x -> x.copy(tirarRepeticoes = it) } }
    }
    if (alvo == null) Gaveta(g, tr("Transição nos cortes"), nomeDe(Transicoes.TODAS, pr.transicaoCorte)) {
    PilulasDe(Transicoes.TODAS, pr.transicaoCorte) { pr.transicaoCorte = it }
    if (pr.transicaoCorte != "nenhuma") LinhaSegmentos(
        tr("Quando usar"), null, listOf("algumas" to tr("De vez em quando"), "todas" to tr("Em todos os cortes")), pr.frequenciaTransicao,
        explicacoes = mapOf("algumas" to tr("No máximo uma a cada 6 segundos. É como os profissionais usam."), "todas" to tr("Em cada corte. Fica mais agitado.")),
    ) { pr.frequenciaTransicao = it }
    }
}

private val FRASES_TITULO = listOf(
    tr("Ninguém te conta isso"), tr("Pare de fazer isso agora"), tr("3 erros que todo mundo comete"), tr("Eu queria saber disso antes"),
    tr("Assista até o final"), tr("O segredo que mudou tudo"), tr("Você está fazendo errado"), tr("Isso vai te surpreender"), tr("Antes e depois"), tr("Parte 1"),
)

@Composable
private fun PainelTitulos(pr: Projeto) {
    val alvo = pr.alvo(pr.midias)
    if (alvo != null) {
        fun escrever(t: String) { pr.midias = pr.midias.map { if (it.id == alvo.id) it.copy(titulo = t) else it } }
        RotuloPainel(tr("Título que aparece quando esta cena começa"))
        CampoTexto(alvo.titulo, tr("Escreva o título desta cena")) { escrever(it) }
        if (alvo.titulo.isBlank()) FrasesProntas(FRASES_TITULO) { escrever(it) }
        else {
            AjustesTitulo(pr.configTitulo, chamada = false) { FrasesProntas(FRASES_TITULO) { escrever(it) } }
            Explicacao(tr("O jeito da letra vale para todos os títulos. O texto é só desta cena."))
        }
        return
    }
    LinhaSwitch(tr("Título no início"), tr("Aparece nos primeiros segundos para prender a atenção"), pr.titulo) { pr.titulo = it }
    if (pr.titulo) {
        CampoTexto(pr.textoTitulo, tr("Deixe vazio para usar o começo da fala")) { pr.textoTitulo = it }
        AjustesTitulo(pr.configTitulo, chamada = false) { FrasesProntas(FRASES_TITULO) { pr.textoTitulo = it } }
        Spacer(Modifier.height(14.dp))
    }
    LinhaSwitch(tr("Chamada no final"), tr("Ex.: \"Siga para mais dicas\""), pr.chamadaFinal) { pr.chamadaFinal = it }
    if (pr.chamadaFinal) {
        CampoTexto(pr.textoChamada, tr("Texto da chamada")) { pr.textoChamada = it }
        RotuloPainel(tr("Animação"))
        CartoesDe(Finais.TODOS, pr.modeloFinal, 104.dp, 150.dp, { pr.modeloFinal = it; pr.irParaChamada() }) { o ->
            Amostra("fim|${o.id}|${pr.textoChamada}|${pr.textoMarca}|${pr.configChamada.chave()}|${pr.fontesProntas}|${pr.logoMarca}") { Amostras.final(pr, o.id) }
        }
        val usado = Finais.modelo(pr)
        if (usado == "perfil" || usado == "faixa" || usado == "tela" || usado == "elegante") {
            RotuloPainel(tr("O seu @"))
            CampoTexto(pr.textoMarca, tr("@seuperfil")) { pr.textoMarca = it }
        }
        AjustesTitulo(pr.configChamada, chamada = true, modelo = usado) { FrasesProntas(
            listOf(
                tr("Siga para mais dicas"), tr("Salva para ver depois"), tr("Comenta EU QUERO"), tr("Link na bio"), tr("Manda para um amigo"),
                tr("Segue para a parte 2"), tr("Chama no WhatsApp"), tr("Qual você escolhe?"),
            ),
        ) { pr.textoChamada = it } }
    }
}

@Composable
private fun PainelEfeitos(pr: Projeto, foto: Bitmap?) {
    val alvo = pr.alvo(pr.midias)
    val a = pr.efeitoDe(alvo)
    fun mudar(como: (AjusteEfeito) -> AjusteEfeito) = pr.mudarEfeito(alvo?.id, como)
    CartoesDe(EfeitosVisuais.TODOS, a.efeitoVisual, 84.dp, 112.dp, { v -> mudar { it.copy(efeitoVisual = v) } }) { o ->
        Amostra("ef|${o.id}|${foto?.hashCode() ?: 0}") { Amostras.efeito(o.id, foto, 80f) }
    }
    if (alvo == null) LinhaSwitch(tr("Detalhes do estilo"), tr("O que é só deste estilo: etiqueta de preço, número do passo, onda da voz…"), pr.assinatura) { pr.assinatura = it }
    if (a.efeitoVisual != "nenhum") LinhaSlider(tr("Força do efeito"), a.forcaEfeito, { v -> mudar { it.copy(forcaEfeito = v) } })
    if (alvo != null) return
    val g = lembrarGavetas()
    Spacer(Modifier.height(6.dp))
    val barras = listOf("nenhuma" to tr("Sem barra"), "cima" to tr("Em cima"), "baixo" to tr("Embaixo"))
    Gaveta(g, tr("Barra de progresso"), barras.firstOrNull { it.first == pr.barraProgresso }?.second ?: "") { Pilulas(
        barras, pr.barraProgresso,
        explicacoes = mapOf(
            "cima" to tr("Uma barra que enche conforme o vídeo passa. Ajuda a pessoa a ficar até o fim."),
            "baixo" to tr("Uma barra que enche conforme o vídeo passa. Ajuda a pessoa a ficar até o fim."),
        ),
    ) { pr.barraProgresso = it } }
    Gaveta(g, tr("Sons de efeito"), if (pr.sfx) nomeDe(SonsEfeito.KITS, pr.kitSons) else tr("Desligado")) {
    LinhaSwitch(tr("Efeitos sonoros"), tr("Sons nas transições e nos momentos fortes"), pr.sfx) { pr.sfx = it }
    if (pr.sfx) {
        RotuloPainel(tr("Pacote de sons"))
        PilulasDe(SonsEfeito.KITS, pr.kitSons) { pr.kitSons = it }
        BotaoOuvir(tr("Ouvir este pacote"), pr.kitSons) { ctx ->
            val taxa = 44100
            val mix = Mixagem(taxa, 5.4)
            SonsEfeito.amostra(pr.kitSons).forEach { (n, t) -> mix.somar(SonsEfeito.carregar(ctx, n, taxa), t, 0.8f) }
            mix.dados to taxa
        }
        RotuloPainel(tr("Quantidade"))
        Pilulas(listOf("pouco" to tr("Poucos"), "normal" to tr("Normal"), "muito" to tr("Muitos")), pr.quantidadeSfx) { pr.quantidadeSfx = it }
        LinhaSlider(tr("Volume dos efeitos"), pr.volumeSfx, { pr.volumeSfx = it })
        LinhaSwitch(tr("Som nos cortes"), tr("Um som de vento nos cortes e nas trocas de cena."), pr.sfxTransicoes) { pr.sfxTransicoes = it }
        LinhaSwitch(tr("Som nas palavras"), tr("Batida nas palavras fortes, moeda em \"dinheiro\", câmera em \"foto\"…"), pr.sfxImpacto) { pr.sfxImpacto = it }
        LinhaSwitch(tr("Clique nas palavras"), tr("Um clique baixinho quando aparece uma palavra-chave."), pr.sfxCliques) { pr.sfxCliques = it }
    }
    }
}

/** Botão que prepara um som e toca. Se a opção mudar ([chave]), para. */
@Composable
private fun BotaoOuvir(texto: String, chave: String, preparar: (android.content.Context) -> Pair<FloatArray, Int>?) {
    val ctx = LocalContext.current
    val escopo = rememberCoroutineScope()
    var estado by remember { mutableStateOf("parado") }
    var tocador by remember { mutableStateOf<MediaPlayer?>(null) }
    fun parar() {
        try { tocador?.release() } catch (_: Exception) {}
        tocador = null
        if (estado != "erro") estado = "parado"
    }
    DisposableEffect(chave) { onDispose { parar() } }
    BotaoPainel(
        when (estado) { "preparando" -> tr("Preparando…"); "tocando" -> tr("Parar"); "erro" -> tr("Não deu para tocar. Tentar de novo"); else -> texto },
    ) {
        if (estado == "tocando") { parar(); return@BotaoPainel }
        if (estado == "preparando") return@BotaoPainel
        estado = "preparando"
        escopo.launch {
            val arq = withContext(Dispatchers.Default) {
                try {
                    preparar(ctx)?.let { (dados, taxa) ->
                        val m = Mixagem(taxa, dados.size.toDouble() / taxa)
                        m.somar(dados, 0.0, 1f)
                        File(ctx.cacheDir, "amostra_som.wav").also { m.salvarWav(it) }
                    }
                } catch (_: Throwable) {
                    null
                }
            }
            if (arq == null) { estado = "erro"; return@launch }
            try {
                tocador = MediaPlayer().apply {
                    setDataSource(arq.absolutePath)
                    setOnCompletionListener { parar() }
                    prepare()
                    start()
                }
                estado = "tocando"
            } catch (_: Exception) {
                estado = "erro"
            }
        }
    }
}

@Composable
private fun PainelAudio(pr: Projeto) {
    val alvo = pr.alvo(pr.midias.filter { !it.foto })
    val a = pr.audioDe(alvo)
    fun mudar(como: (AjusteAudio) -> AjusteAudio) = pr.mudarAudio(alvo?.id, como)
    LinhaSlider(tr("Volume da voz"), a.volumeVoz, { mudar { x -> x.copy(volumeVoz = it) } }, 0f..200f)
    if (a.volumeVoz < 1f) Explicacao(tr("Com a voz em 0%, o som gravado some do vídeo e ficam só a música e os efeitos."))
    LinhaSwitch(tr("Melhorar voz"), tr("Voz mais clara e presente"), a.melhorarVoz) { mudar { x -> x.copy(melhorarVoz = it) } }
    val g = lembrarGavetas()
    Spacer(Modifier.height(6.dp))
    Gaveta(g, tr("Limpar o som"), ligados(listOf(a.reduzirRuido, a.removerEco, pr.nivelarVolume).count { it })) {
        LinhaSwitch(tr("Reduzir ruído"), tr("Tira chiado, ventilador e barulho de fundo"), a.reduzirRuido) { mudar { x -> x.copy(reduzirRuido = it) } }
        if (a.reduzirRuido) {
            LinhaSegmentos(
                tr("Força da limpeza"), null,
                listOf("leve" to tr("Leve"), "medio" to tr("Média"), "forte" to tr("Forte")), a.forcaRuido,
                explicacoes = mapOf(
                    "leve" to tr("Para gravação que já está boa: tira só um chiado."),
                    "medio" to tr("Tira ventilador e barulho de rua sem mexer na voz."),
                    "forte" to tr("Para lugar muito barulhento. A voz pode mudar um pouquinho."),
                ),
            ) { mudar { x -> x.copy(forcaRuido = it) } }
        }
        LinhaSwitch(tr("Remover eco"), tr("Para gravações em lugar vazio"), a.removerEco) { mudar { x -> x.copy(removerEco = it) } }
        if (alvo == null) LinhaSwitch(tr("Nivelar volume"), tr("Volume igual ao das redes sociais"), pr.nivelarVolume) { pr.nivelarVolume = it }
    }
    Gaveta(g, tr("Mudar a voz"), nomeDe(Vozes.TODAS, a.vozEfeito)) { PilulasDe(Vozes.TODAS, a.vozEfeito) { mudar { x -> x.copy(vozEfeito = it) } } }
    if (alvo == null && pr.cacheAudio != null) {
        BotaoOuvir(tr("Ouvir a minha voz assim"), "${a.vozEfeito}|${a.reduzirRuido}|${a.forcaRuido}|${a.melhorarVoz}|${a.removerEco}") {
            Vozes.amostra(pr)?.let { it to 16000 }
        }
    }
    Explicacao(tr("Na prévia lá em cima toca o som original. A voz tratada entra no vídeo pronto."))
}

@Composable
private fun PainelCor(pr: Projeto, foto: Bitmap?) {
    val alvo = pr.alvo(pr.midias)
    val a = pr.corDe(alvo)
    fun mudar(como: (AjusteCor) -> AjusteCor) = pr.mudarCor(alvo?.id, como)
    CartoesDe(Filtros.TODOS.map { Escolha(it.id, it.nome, it.explicacao) }, a.filtro, 84.dp, 106.dp, { v -> mudar { it.copy(filtro = v) } }) { o ->
        FotoComFiltro(foto, Filtros.soFiltro(o.id, 100f))
    }
    if (a.filtro != "natural") LinhaSlider(tr("Intensidade"), a.intensidadeFiltro, { v -> mudar { it.copy(intensidadeFiltro = v) } })
    LinhaSwitch(tr("Correção automática"), tr("Arruma brilho, contraste e vídeo de iPhone (HDR)"), a.corAuto) { v -> mudar { it.copy(corAuto = v) } }
    val g = lembrarGavetas()
    val mexidos = listOf(a.brilho, a.contraste, a.saturacao, a.temperatura, a.desbotado, pr.efeitoDe(alvo).vinheta).count { it != 0f }
    Gaveta(g, tr("Ajustes finos"), if (mexidos == 0) "" else if (mexidos == 1) tr("1 mudado") else tr("{0} mudados", mexidos)) {
    LinhaAjuste(tr("Brilho"), a.brilho) { v -> mudar { it.copy(brilho = v) } }
    LinhaAjuste(tr("Contraste"), a.contraste) { v -> mudar { it.copy(contraste = v) } }
    LinhaAjuste(tr("Saturação"), a.saturacao) { v -> mudar { it.copy(saturacao = v) } }
    LinhaAjuste(tr("Temperatura (frio e quente)"), a.temperatura) { v -> mudar { it.copy(temperatura = v) } }
    LinhaAjuste(tr("Desbotar"), a.desbotado, 0f..100f) { v -> mudar { it.copy(desbotado = v) } }
    LinhaAjuste(tr("Bordas escuras"), pr.efeitoDe(alvo).vinheta, 0f..100f) { v -> pr.mudarEfeito(alvo?.id) { it.copy(vinheta = v) } }
    }
}

@Composable
private fun PainelZoom(pr: Projeto) {
    val videos = pr.midias.filter { !it.foto }
    val alvo = pr.alvo(videos)
    val a = pr.zoomDe(alvo)
    fun mudar(como: (AjusteZoom) -> AjusteZoom) = pr.mudarZoom(alvo?.id, como)
    LinhaSwitch(tr("Zoom dinâmico"), tr("Troca o enquadramento no ritmo da fala"), a.zoom) { v -> mudar { it.copy(zoom = v) } }
    if (a.zoom) {
        PilulasDe(TiposZoom.TODOS, a.tipoZoom) { v -> mudar { it.copy(tipoZoom = v) } }
    }
    val g = lembrarGavetas()
    Spacer(Modifier.height(6.dp))
    val forcas = listOf("suave" to tr("Suave"), "medio" to tr("Médio"), "forte" to tr("Forte"), "maximo" to tr("Máximo"))
    if (a.zoom) Gaveta(g, tr("Intensidade"), forcas.firstOrNull { it.first == a.intensidadeZoom }?.second ?: "") {
        Pilulas(
            forcas,
            a.intensidadeZoom,
            explicacoes = mapOf(
                "suave" to tr("Aproxima pouquinho. Quase não se percebe, mas dá movimento."),
                "medio" to tr("Aproximação que se nota, sem exagero."),
                "forte" to tr("Aproxima bastante: efeito forte nos momentos importantes."),
                "maximo" to tr("Bem de perto. Para vídeo engraçado ou de impacto."),
            ),
        ) { v -> mudar { it.copy(intensidadeZoom = v) } }
        LinhaSwitch(tr("Tremida nos destaques"), tr("Um leve tremor nos momentos fortes"), a.tremida) { v -> mudar { it.copy(tremida = v) } }
    }
    if (alvo == null) Gaveta(g, tr("Seguir o rosto"), simNao(pr.seguirRosto)) {
    LinhaSwitch(
        tr("Câmera segue o rosto"),
        tr("O rosto fica sempre no centro, a câmera anda junto com você. Dá para ver na prévia lá em cima."),
        pr.seguirRosto,
    ) { pr.seguirRosto = it }
    if (pr.seguirRosto) {
        LinhaSegmentos(
            tr("Como a câmera segue"), null,
            listOf("suave" to tr("Suave"), "medio" to tr("Médio"), "forte" to tr("Forte")),
            pr.nivelRosto,
            explicacoes = mapOf(
                "suave" to tr("Aproxima pouco e a câmera anda devagar, com cara de filme. Bom para vídeos calmos."),
                "medio" to tr("Aproxima mais e acompanha cada movimento sem tranco. O mais usado."),
                "forte" to tr("Rosto grande e travado no centro, sempre do mesmo tamanho, mesmo se você chegar perto ou se afastar."),
            ),
        ) { pr.nivelRosto = it }
        if (pr.rostoPronto >= 0 && pr.cacheRosto == null) {
            Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(color = LocalPaleta.current.roxo, strokeWidth = 3.dp, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(12.dp))
                Text(tr("Carregando o rosto. Espere um momento."), color = LocalPaleta.current.texto, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        } else if (pr.rostoPronto >= 0 && pr.cacheRosto?.second == null) {
            Text(tr("Não achei um rosto nesse vídeo. A câmera fica parada."), color = LocalPaleta.current.textoSuave, fontSize = 13.sp)
        }
    }
    PainelVariasPessoas(pr)
    }
}

@Composable
private fun PainelVelocidade(pr: Projeto) {
    val videos = pr.midias.filter { !it.foto }
    val alvo = pr.alvo(videos)
    Pilulas(
        listOf(
            "0.5" to "0,5x", "0.75" to "0,75x", "0.9" to "0,9x", "1.0" to "1x", "1.1" to "1,1x", "1.2" to "1,2x", "1.3" to "1,3x", "1.4" to "1,4x",
            "1.5" to "1,5x", "1.75" to "1,75x", "2.0" to "2x", "2.5" to "2,5x", "3.0" to "3x",
        ),
        pr.velocidadeDe(alvo),
        explicacoes = mapOf(
            "0.5" to tr("Câmera lenta: metade da velocidade."),
            "0.75" to tr("Um pouco lento, bom para mostrar um detalhe."),
            "0.9" to tr("Quase normal, para quem fala muito rápido."),
            "1.0" to tr("Velocidade normal, do jeito que você gravou."),
            "1.1" to tr("Um pouquinho mais rápido. Quase ninguém percebe."),
            "1.2" to tr("Deixa a fala mais dinâmica sem ficar estranha. A mais usada."),
            "1.3" to tr("Rápido. Bom para quem fala devagar."),
            "1.4" to tr("Bem dinâmico, no limite do confortável para ouvir."),
            "1.5" to tr("Bem rápido. A voz começa a ficar diferente."),
            "1.75" to tr("Muito rápido, para resumo e bastidores."),
            "2.0" to tr("O dobro da velocidade. Bom para mostrar um processo."),
            "2.5" to tr("Acelerado, como receita e faça você mesmo."),
            "3.0" to tr("Bem acelerado. A fala já não dá para entender direito."),
        ),
    ) { pr.mudarVelocidade(alvo?.id, it) }
    pr.resumoCortes?.let { (_, antes, depois) -> Text(tr("Duração: de {0} para {1}", tempoCurto(antes), tempoCurto(depois)), color = LocalPaleta.current.textoSuave, fontSize = 13.sp) }
    if (pr.velocidade != "1.0" || pr.midias.any { it.velocidade != null }) {
        LinhaSwitch(tr("Manter o tom da voz"), tr("Desligado, a voz afina quando acelera e engrossa quando fica lento"), pr.manterTom) { pr.manterTom = it }
    }
}

@Composable
private fun PainelFormato(pr: Projeto) {
    Pilulas(
        listOf(
            "9:16" to tr("9:16 Reels/TikTok"), "4:5" to tr("4:5 Retrato"), "3:4" to tr("3:4 Grade do Instagram"), "1:1" to tr("1:1 Feed"),
            "16:9" to tr("16:9 YouTube"), "2:3" to tr("2:3 Pinterest"), "21:9" to tr("21:9 Cinema"),
        ),
        pr.formato,
        explicacoes = mapOf(
            "9:16" to tr("Em pé, tela cheia no celular. Para Reels, TikTok e Shorts."),
            "1:1" to tr("Quadrado, para o feed do Instagram."),
            "4:5" to tr("Retrato, ocupa mais espaço no feed do Instagram."),
            "3:4" to tr("O formato das miniaturas do perfil novo do Instagram: não corta na grade."),
            "16:9" to tr("Deitado, para YouTube e computador."),
            "2:3" to tr("Em pé, do jeito que o Pinterest gosta."),
            "21:9" to tr("Bem largo, como tela de cinema."),
        ),
    ) { pr.formato = it }
    val g = lembrarGavetas()
    Spacer(Modifier.height(6.dp))
    Gaveta(g, tr("Quando sobrar espaço"), nomeDe(FundosFormato.TODOS, pr.fundoFormato)) {
    RotuloPainel(tr("Quando o vídeo não for do mesmo formato"))
    PilulasDe(FundosFormato.TODOS, pr.fundoFormato) { pr.fundoFormato = it }
    if (FundosFormato.pintado(pr.fundoFormato)) {
        RotuloPainel(tr("Cor do fundo"))
        BolinhasCor(FundosFormato.CORES, pr.corFundo) { pr.corFundo = it }
    }
    if (!pr.seguirRosto) PainelVariasPessoas(pr)
    }
}

@Composable
private fun PainelMarca(pr: Projeto) {
    val ctx = LocalContext.current
    val escopo = rememberCoroutineScope()
    var aviso by remember { mutableStateOf("") }
    val escolherLogo = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) escopo.launch {
            val f = withContext(Dispatchers.IO) { MarcaDagua.guardarLogo(ctx, uri) }
            aviso = if (f == null) tr("Não deu para abrir esta imagem.") else ""
            if (f != null) pr.logoMarca = f
        }
    }
    LinhaSwitch(tr("Marca d'água"), tr("Seu @ ou a sua logo no vídeo"), pr.marca) { pr.marca = it }
    if (!pr.marca) return
    CampoTexto(pr.textoMarca, tr("@seuperfil")) { pr.textoMarca = it }
    RotuloPainel(tr("Toque onde ela deve ficar"))
    GradeLugares(MarcaDagua.LUGARES, pr.posicaoMarca, proporcao(pr.formato)) { pr.posicaoMarca = it }
    LinhaSwitch(tr("Passear pelos cantos"), tr("Troca de canto a cada 5 segundos: fica difícil alguém cortar o seu @"), pr.posicaoMarca == "passeia") { pr.posicaoMarca = if (it) "passeia" else "bd" }
    val g = lembrarGavetas()
    Gaveta(g, tr("Minha logo"), if (pr.logoMarca.isBlank()) tr("Sem logo") else tr("Colocada")) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        BotaoPainel(if (pr.logoMarca.isBlank()) tr("Colocar minha logo") else tr("Trocar a logo")) {
            escolherLogo.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        if (pr.logoMarca.isNotBlank()) BotaoPainel(tr("Tirar a logo")) { pr.logoMarca = "" }
    }
    if (aviso.isNotEmpty()) Explicacao(aviso)
    }
    if (pr.textoMarca.isNotBlank()) Gaveta(g, tr("Visual e cor"), nomeDe(MarcaDagua.VISUAIS, pr.visualMarca)) {
        RotuloPainel(tr("Visual"))
        PilulasDe(MarcaDagua.VISUAIS, pr.visualMarca) { pr.visualMarca = it }
        RotuloPainel(tr("Cor"))
        BolinhasCor(MarcaDagua.CORES_MARCA, pr.corMarca) { pr.corMarca = it }
        RotuloPainel(tr("Fonte"))
        Pilulas(FontesLegenda.OPCOES.map { it.id to (if (it.id == "padrao") tr("Padrão") else it.nome) }, pr.fonteMarca) { pr.fonteMarca = it }
    }
    Gaveta(g, tr("Tamanho e transparência"), porcento(pr.tamanhoMarca)) {
    LinhaSlider(tr("Tamanho"), pr.tamanhoMarca, { pr.tamanhoMarca = it }, 50f..300f)
    LinhaSlider(tr("Transparência (100% = cheia)"), pr.opacidadeMarca, { pr.opacidadeMarca = it }, 20f..100f)
    }
}

@Composable
private fun PainelVariasPessoas(pr: Projeto) {
    if (!(pr.seguirRosto || pr.fundoFormato == "rosto")) return
    val r = pr.rostoPronto // atualiza quando termina de procurar os rostos
    val varias = r >= 0 && pr.cacheRosto?.second?.variasPessoas == true
    Divisor()
    RotuloPainel(if (varias) tr("Tem mais de uma pessoa no vídeo. Seguir:") else tr("Se tiver mais de uma pessoa, seguir:"))
    Pilulas(Rosto.OPCOES_QUEM, pr.quemSeguir, explicacoes = Rosto.EXPLICA_QUEM) { pr.quemSeguir = it }
}

/** Leva a prévia até a hora em que a chamada do final entra. */
internal fun Projeto.irParaChamada() {
    val d = planoAtual?.duracaoSaida ?: return
    EstadoPrevia.irPara = (d - configChamada.inicio - 0.3).coerceAtLeast(0.0)
}
