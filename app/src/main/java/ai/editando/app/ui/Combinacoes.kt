package ai.editando.app.ui

import ai.editando.app.Preferencias
import ai.editando.app.tr
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Uma edição inteira num toque. Cada receita segue o que os bons editores daquele tipo de vídeo fazem:
 * uma cor de destaque por vez, transição só de vez em quando, som discreto e a imagem nunca parada.
 * [exemplo] é a frase da miniatura (a última palavra é a que está sendo falada).
 */
class Combinacao(val id: String, val nome: String, val explicacao: String, val base: String, val exemplo: String, val aplicar: Projeto.() -> Unit)

object Combinacoes {
    /** Os 5 estilos principais. */
    private val BASES: Map<String, Projeto.() -> Unit> = mapOf(
        // Talking head que viraliza: 1 a 3 palavras, uma cor só, plano aberto e fechado, som só nos momentos certos
        "viral" to {
            cortarPausas = true; intensidadeCortes = "normal"; respiroCortes = 42f; velocidade = "1.1"
            zoom = true; tipoZoom = "editor"; intensidadeZoom = "medio"
            filtro = "vibrante"; intensidadeFiltro = 55f; vinheta = 0f
            sfx = true; kitSons = "padrao"; quantidadeSfx = "normal"; caixaAlta = true; barraProgresso = "baixo"
            configTitulo.usar(fonte = "montserrat", fundo = "linhas", corFundo = "branco", animacao = "pulo")
            configChamada.usar(fonte = "montserrat", fundo = "borda", corFundo = "preto", corTexto = "amarelo", posicao = "meio_baixo", maiusculas = true)
        },
        // Cinema: nada corta, nada pula. Preto suave, grão, serifa pequena e câmera chegando devagar
        "cinematografico" to {
            cortarPausas = false; respiroCortes = 90f; velocidade = "1.0"
            zoom = true; tipoZoom = "lento"; intensidadeZoom = "suave"
            filtro = "filme35"; intensidadeFiltro = 85f; vinheta = 26f; efeitoVisual = "filme"; forcaEfeito = 38f
            sfx = false; caixaAlta = false
            configTitulo.usar(fonte = "instrument", fundo = "nenhum", corTexto = "branco", posicao = "meio", animacao = "surgir", tamanho = 150f, maiusculas = false, duracao = 4f)
            configChamada.usar(fonte = "instrument", fundo = "nenhum", corTexto = "branco", posicao = "meio", animacao = "surgir", tamanho = 130f, maiusculas = false)
        },
        // Podcast grande: respiração fica (cortar tudo soa robô), duas câmeras a cada 4 a 6 s, sem música e sem efeito
        "podcast" to {
            cortarPausas = true; intensidadeCortes = "leve"; respiroCortes = 82f; velocidade = "1.0"
            zoom = true; tipoZoom = "editor"; intensidadeZoom = "medio"
            filtro = "estudio"; intensidadeFiltro = 75f; vinheta = 16f
            sfx = false; caixaAlta = false
            configTitulo.usar(fonte = "anton", fundo = "linhas", corFundo = "branco", animacao = "pulo", tamanho = 118f, duracao = 5f)
            configChamada.usar(fonte = "inter", fundo = "caixa", corFundo = "preto", posicao = "meio_baixo", animacao = "subir", maiusculas = false, opacidade = 85f)
        },
        // Anúncio: o gancho escrito já no primeiro instante, corte seco, branco limpo e uma chamada só, no fim
        "publicitario" to {
            cortarPausas = true; intensidadeCortes = "forte"; respiroCortes = 40f; velocidade = "1.1"
            zoom = true; tipoZoom = "editor"; intensidadeZoom = "medio"
            filtro = "vitrine"; intensidadeFiltro = 65f; vinheta = 0f
            sfx = true; kitSons = "brilho"; quantidadeSfx = "pouco"; caixaAlta = true
            titulo = true; chamadaFinal = true
            configTitulo.usar(fonte = "poppins", fundo = "linhas", corFundo = "branco", animacao = "pulo", tamanho = 105f, duracao = 3.5f)
            configChamada.usar(fonte = "poppins", fundo = "caixa", corFundo = "laranja", corTexto = "preto", posicao = "meio_baixo", animacao = "pulo", tamanho = 115f, maiusculas = false)
        },
        // Limpo: a legenda não disputa com a pessoa. Uma cor suave por frase e deriva quase invisível
        "clean" to {
            cortarPausas = true; intensidadeCortes = "leve"; respiroCortes = 62f; velocidade = "1.0"
            zoom = true; tipoZoom = "lento"; intensidadeZoom = "suave"
            filtro = "natural"; vinheta = 0f
            sfx = false; caixaAlta = false
            configTitulo.usar(fonte = "classica", fundo = "caixa", corFundo = "branco", animacao = "subir", maiusculas = false)
            configChamada.usar(fonte = "classica", fundo = "caixa", corFundo = "branco", posicao = "meio_baixo", animacao = "subir", maiusculas = false)
        },
    )

    /** As edições prontas. */
    val TODAS = listOf(
        Combinacao("cartaz", tr("Cartaz"), tr("Palavras enormes em amarelo e branco. Na palavra forte o fundo apaga e ela fica sozinha na tela."), "viral", tr("isso muda TUDO")) {
            visualLegenda = "empilhada"; corDestaque = "amarelo"; fonteLegenda = "anton"; tamanhoLegenda = "g"
            tipoZoom = "editor"; intensidadeZoom = "forte"; transicaoCorte = "soco"; frequenciaTransicao = "algumas"
            filtro = "drama"; intensidadeFiltro = 40f; vinheta = 24f; kitSons = "grave"; quantidadeSfx = "pouco"
            configTitulo.usar(fonte = "anton", fundo = "borda", corFundo = "preto", corTexto = "amarelo", animacao = "zoom", tamanho = 150f)
            configChamada.usar(fonte = "anton", fundo = "borda", corFundo = "preto", corTexto = "amarelo", posicao = "meio_baixo", tamanho = 130f)
            som("Hip-hop", 20f)
        },
        Combinacao("vlog", tr("Vlog"), tr("A data escrita à mão, texto na tira branca, cor de foto instantânea e câmera na mão. Para dia a dia e viagem."), "clean", tr("um dia comigo")) {
            visualLegenda = "fita"; fonteLegenda = "classica"; palavrasPorVez = "4"
            tipoZoom = "balanco"; intensidadeZoom = "suave"; transicaoCorte = "luz"; frequenciaTransicao = "algumas"
            filtro = "polaroid"; intensidadeFiltro = 50f; efeitoVisual = "filme"; forcaEfeito = 16f
            sfx = true; quantidadeSfx = "pouco"; volumeSfx = 45f; sfxImpacto = false
            configTitulo.usar(fonte = "classica", fundo = "linhas", corFundo = "branco", animacao = "subir", maiusculas = false, tamanho = 110f)
            configChamada.usar(fonte = "classica", fundo = "linhas", corFundo = "branco", posicao = "meio_baixo", animacao = "subir", maiusculas = false)
            som("Lo-fi", 22f)
        },
        Combinacao("luxo", tr("Luxo"), tr("Um fio dourado se desenha em volta da tela, serifa fina, tons de areia e câmera chegando devagar."), "clean", tr("feito para durar")) {
            visualLegenda = "revista"; fonteLegenda = "playfair"; corDestaque = "champanhe"; corTextoLegenda = "creme"; palavrasPorVez = "4"
            intensidadeCortes = "leve"; respiroCortes = 95f
            tipoZoom = "lento"; intensidadeZoom = "suave"; transicaoCorte = "escuro"; frequenciaTransicao = "algumas"
            filtro = "areia"; intensidadeFiltro = 80f; vinheta = 22f
            configTitulo.usar(fonte = "playfair", fundo = "nenhum", corTexto = "branco", posicao = "topo", animacao = "surgir", maiusculas = false, tamanho = 135f, duracao = 4f)
            configChamada.usar(fonte = "playfair", fundo = "nenhum", corTexto = "branco", posicao = "meio", animacao = "surgir", maiusculas = false, tamanho = 120f)
            som("Emocionante", 20f)
        },
        Combinacao("treino", tr("Treino"), tr("Letra pesada no bloco vermelho, riscos cortando os cantos na palavra forte, cor de aço e grave forte."), "viral", tr("sem DESCULPA")) {
            visualLegenda = "inclinada"; fonteLegenda = "archivo"; corDestaque = "vermelho"; velocidade = "1.0"; respiroCortes = 50f
            tipoZoom = "palavra"; intensidadeZoom = "forte"; tremida = true; transicaoCorte = "flash"; frequenciaTransicao = "algumas"
            filtro = "aco"; intensidadeFiltro = 90f; vinheta = 42f; efeitoVisual = "aspero"; forcaEfeito = 34f
            kitSons = "grave"; quantidadeSfx = "pouco"
            configTitulo.usar(fonte = "archivo", fundo = "faixa", corFundo = "vermelho", corTexto = "branco", animacao = "lado", tamanho = 125f)
            configChamada.usar(fonte = "archivo", fundo = "faixa", corFundo = "vermelho", corTexto = "branco", posicao = "meio_baixo", animacao = "lado", tamanho = 115f)
            som("Hip-hop", 26f)
        },
        Combinacao("zoeira", tr("Zoeira"), tr("Letra de figurinha, zoom na cara na hora certa, verde para o que é bom e vermelho para o que deu errado."), "viral", tr("deu muito ERRADO")) {
            visualLegenda = "adesivo"; fonteLegenda = "luckiest"; corDestaque = "rosa"; coresInteligentes = true; emojis = true
            // o respiro maior deixa aquele silêncio de um instante antes da piada
            intensidadeCortes = "normal"; respiroCortes = 58f
            tipoZoom = "palavra"; intensidadeZoom = "maximo"; tremida = true; transicaoCorte = "soco"; frequenciaTransicao = "algumas"
            filtro = "vibrante"; intensidadeFiltro = 60f; kitSons = "zoeira"; quantidadeSfx = "pouco"
            configTitulo.usar(fonte = "luckiest", fundo = "etiqueta", corFundo = "amarelo", corTexto = "preto", animacao = "pulo", tamanho = 120f)
            configChamada.usar(fonte = "luckiest", fundo = "etiqueta", corFundo = "rosa", corTexto = "branco", posicao = "meio_baixo", tamanho = 115f)
            som("Engraçada", 16f)
        },
        Combinacao("jogo", tr("Gameplay"), tr("Jogo deitado vira vídeo em pé, com o fundo borrado, barra de vida, letra de quadrinhos e sons de videogame."), "viral", tr("olha essa JOGADA")) {
            // jogo gravado deitado vira vídeo em pé: a tela do jogo grande no meio, ele mesmo borrado em volta e a legenda na sobra de baixo
            formato = "9:16"; fundoFormato = "janela"; posicaoLegenda = "baixo"; barraProgresso = "nenhuma"
            visualLegenda = "quadrinhos"; fonteLegenda = "luckiest"; corDestaque = "limao"; coresInteligentes = true; palavrasPorVez = "3"
            respiroCortes = 40f; tipoZoom = "palavra"; intensidadeZoom = "forte"; tremida = true; transicaoCorte = "falha"; frequenciaTransicao = "algumas"
            filtro = "vibrante"; intensidadeFiltro = 85f; kitSons = "jogo"; quantidadeSfx = "normal"
            configTitulo.usar(fonte = "luckiest", fundo = "borda", corFundo = "roxo", corTexto = "limao", animacao = "zoom", tamanho = 135f)
            configChamada.usar(fonte = "luckiest", fundo = "borda", corFundo = "roxo", corTexto = "branco", posicao = "meio_baixo", tamanho = 120f)
            som("Dançante", 16f)
        },
        Combinacao("aula", tr("Aula"), tr("Marca-texto na palavra importante e o número do passo na tela quando você fala \"primeiro\", \"segundo\"…"), "podcast", tr("anote esta DICA")) {
            visualLegenda = "marcador_um"; corDestaque = "manteiga"; fonteLegenda = "poppins"; palavrasPorVez = "4"; caixaAlta = false; intensidadeCortes = "normal"; respiroCortes = 60f
            tipoZoom = "editor"; intensidadeZoom = "suave"; barraProgresso = "baixo"; filtro = "estudio"; intensidadeFiltro = 45f; vinheta = 0f
            sfx = true; kitSons = "estalos"; quantidadeSfx = "pouco"; volumeSfx = 50f
            configTitulo.usar(fonte = "poppins", fundo = "caixa", corFundo = "amarelo", corTexto = "preto", animacao = "subir", maiusculas = false, tamanho = 110f)
            configChamada.usar(fonte = "poppins", fundo = "caixa", corFundo = "amarelo", corTexto = "preto", posicao = "meio_baixo", animacao = "subir", maiusculas = false)
            som("Lo-fi", 13f)
        },
        Combinacao("loja", tr("Loja"), tr("Quando você fala o preço, a etiqueta cai na tela. Gancho escrito no começo e uma chamada só no fim."), "publicitario", tr("só hoje por R$49")) {
            corDestaque = "rosa"; fonteLegenda = "poppins"; coresInteligentes = true
            intensidadeCortes = "forte"; tipoZoom = "editor"; intensidadeZoom = "medio"; filtro = "vitrine"; intensidadeFiltro = 80f
            kitSons = "brilho"; quantidadeSfx = "normal"; volumeSfx = 60f
            if (textoTitulo.isBlank()) textoTitulo = tr("Olha esse achado")
            if (textoChamada.isBlank() || textoChamada == tr("Siga para mais dicas")) textoChamada = tr("Link na bio")
            configTitulo.usar(fonte = "poppins", fundo = "etiqueta", corFundo = "rosa", corTexto = "branco", animacao = "pulo", tamanho = 118f, duracao = 3.5f)
            configChamada.usar(fonte = "poppins", fundo = "caixa", corFundo = "verde", corTexto = "preto", posicao = "meio_baixo", tamanho = 125f, maiusculas = true)
            som("Animada", 18f)
        },
        Combinacao("fita90", tr("Anos 90"), tr("Filmadora de mão: cor quente e rosada, linhas, data de hoje no canto e letra de videocassete."), "clean", tr("gravado em casa")) {
            visualLegenda = "maquina"; fonteLegenda = "vt323"; tamanhoLegenda = "g"; corDestaque = "branco"
            filtro = "fita8"; intensidadeFiltro = 90f; efeitoVisual = "vhs"; forcaEfeito = 55f
            tipoZoom = "balanco"; intensidadeZoom = "medio"; transicaoCorte = "falha"; frequenciaTransicao = "algumas"
            configTitulo.usar(fonte = "vt323", fundo = "nenhum", corTexto = "branco", posicao = "meio", animacao = "digitar", tamanho = 190f)
            configChamada.usar(fonte = "vt323", fundo = "nenhum", corTexto = "branco", posicao = "meio", animacao = "digitar", tamanho = 165f)
            som("Retrô", 24f)
        },
        Combinacao("historia", tr("História"), tr("Legenda amarelinha de filme, pausas que ficam e imagem chegando devagar. Para relato, mistério e documentário."), "cinematografico", tr("foi ali que tudo começou")) {
            visualLegenda = "cinema"; posicaoLegenda = "baixo"
            cortarPausas = true; intensidadeCortes = "minimo"; respiroCortes = 100f
            filtro = "filme35"; intensidadeFiltro = 65f; efeitoVisual = "filme"; forcaEfeito = 48f; vinheta = 40f
            tipoZoom = "lento"; intensidadeZoom = "medio"; transicaoCorte = "escuro"; frequenciaTransicao = "algumas"
            configTitulo.usar(fonte = "dmserif", fundo = "nenhum", corTexto = "branco", posicao = "meio", animacao = "surgir", maiusculas = false, tamanho = 150f, duracao = 4f)
            configChamada.usar(fonte = "dmserif", fundo = "nenhum", corTexto = "branco", posicao = "meio", animacao = "surgir", maiusculas = false, tamanho = 125f)
            som("Suspense", 20f)
        },
    )

    /** A música que combina, baixinha. Se a pessoa já escolheu uma, a dela fica. */
    private fun Projeto.som(estilo: String, volume: Float) {
        if (musica && !musicaDoEstilo) return
        musica = true; musicaDoEstilo = true
        climaMusica = estilo; faixaMusica = "auto"; inicioMusica = -1f
        volumeMusica = volume; abaixarMusica = true
    }

    /** Volta ao ponto de partida tudo o que uma receita mexe, para nada do estilo anterior sobrar. */
    private fun limpar(pr: Projeto) {
        pr.transicaoCorte = "nenhuma"; pr.frequenciaTransicao = "todas"; pr.efeitoVisual = "nenhum"; pr.forcaEfeito = 60f; pr.vinheta = 0f
        pr.assinatura = true
        pr.semFechamentoDoEstilo()
        if (pr.fundoFormato == "janela") pr.fundoFormato = "desfocado"
        pr.barraProgresso = "nenhuma"; pr.tremida = false; pr.coresInteligentes = false; pr.sfxTransicoes = true; pr.sfxImpacto = true; pr.volumeSfx = pr.volumeSfxPadrao
        pr.titulo = false; pr.chamadaFinal = false; pr.intensidadeFiltro = 60f
        if (pr.textoTitulo == tr("Olha esse achado")) pr.textoTitulo = ""
        if (pr.textoChamada == tr("Link na bio")) pr.textoChamada = tr("Siga para mais dicas")
        if (pr.musicaDoEstilo) { pr.musica = false; pr.musicaDoEstilo = false }
    }

    /** O final que é a cara do estilo, à vista na aba "Final do vídeo". O que a pessoa escolheu na mão ganha. */
    private fun Projeto.fecharComo(estilo: String) {
        if (fechamento != "nenhum") return
        val (qual, dura) = Fechamentos.doEstilo(estilo) ?: return
        fechamento = qual; duracaoFechamento = dura; corFechamento = "preto"; seguraFechamento = 0f
        fechamentoDoEstilo = true
    }

    private fun limparLegenda(pr: Projeto) {
        pr.visualLegenda = "padrao"; pr.animacaoLegenda = "auto"; pr.corDestaque = "padrao"; pr.corTextoLegenda = "branco"; pr.fonteLegenda = "padrao"
        pr.palavrasPorVez = "auto"; pr.emojis = false; pr.tamanhoLegenda = "m"; pr.posicaoLegenda = "meio_baixo"; pr.alturaLegenda = 0f
    }

    /** Um dos 5 estilos. A legenda que a pessoa já tinha escolhido fica, a não ser que viesse de uma edição pronta. */
    fun usarEstilo(pr: Projeto, e: Estilo) {
        limpar(pr)
        if (pr.combinacao.isNotEmpty()) { limparLegenda(pr); pr.combinacao = "" }
        pr.estilo = e.id
        BASES[e.id]?.invoke(pr)
        pr.fecharComo(e.id)
    }

    /** De qual dos 5 estilos principais esta escolha parte. */
    fun base(id: String): String = TODAS.firstOrNull { it.id == id }?.base ?: id

    fun nome(id: String): String = TODAS.firstOrNull { it.id == id }?.nome ?: estiloPorId(id).nome

    /** Põe um estilo inteiro num vídeo só: legenda, cor, câmera, cortes, efeito e velocidade. Os outros não mudam. */
    fun usarNoVideo(prefs: Preferencias, pr: Projeto, id: Int, c: Combinacao) {
        // faz a receita num projeto de rascunho e traz só o que é do vídeo
        val r = Projeto(prefs, c.base)
        r.deJson(pr.paraJson())
        r.combinacao = "outra" // faz a legenda antiga sair
        if (c.id.isEmpty()) usarEstilo(r, estiloPorId(c.base)) else usar(r, c)
        pr.midias = pr.midias.map { m ->
            if (m.id != id) m else m.copy(
                estilo = c.id.ifEmpty { c.base },
                legenda = r.legendaGeral(),
                cor = r.corGeral(),
                zoom = r.zoomGeral(),
                cortes = r.cortesGerais(),
                efeito = r.efeitoGeral(),
                velocidade = r.velocidade,
            )
        }
    }

    /** O estilo vale para todos: sai o que era só de um vídeo e veio de um estilo. */
    fun usarEmTodos(pr: Projeto, c: Combinacao) {
        pr.midias = pr.midias.map { it.copy(estilo = null, legenda = null, cor = null, zoom = null, cortes = null, efeito = null, velocidade = null) }
        if (c.id.isEmpty()) pr.aplicarEstilo(estiloPorId(c.base)) else usar(pr, c)
    }

    fun usar(pr: Projeto, c: Combinacao) {
        usarEstilo(pr, estiloPorId(c.base))
        limparLegenda(pr)
        pr.titulo = false; pr.chamadaFinal = false
        if (c.id == "loja") { pr.titulo = true; pr.chamadaFinal = true }
        pr.semFechamentoDoEstilo()
        c.aplicar(pr)
        pr.fecharComo(c.id)
        pr.combinacao = c.id
    }
}

/** Um cartão por estilo, desenhado em cima de um quadro do vídeo da pessoa: ela vê como fica antes de tocar. */
@Composable
fun FileiraEstilos(pr: Projeto, prefs: Preferencias, fotoGeral: Bitmap?) {
    val p = LocalPaleta.current
    val toque = androidx.compose.ui.platform.LocalHapticFeedback.current
    val alvo = pr.alvo(pr.midias)
    val foto = alvo?.let { UltimosQuadros.MINIATURAS.get(it.id) } ?: fotoGeral
    /** O que está escolhido: o do vídeo, se ele tem um só dele, senão o do projeto. */
    val escolhido = alvo?.estilo ?: pr.combinacao.ifEmpty { pr.estilo }
    val mini = remember(foto) { foto?.let { b -> try { Bitmap.createScaledBitmap(b, 200, (200f * b.height / b.width).toInt().coerceAtLeast(1), true) } catch (_: Throwable) { null } } }
    val lista = remember {
        ESTILOS.map { e -> Combinacao("", e.nome, e.descricao, e.id, when (e.id) {
            "viral" -> tr("isso vai MUDAR"); "publicitario" -> tr("frete GRÁTIS"); "podcast" -> tr("o segredo é começar hoje"); "cinematografico" -> tr("e foi ali que tudo mudou"); else -> tr("simples e DIRETO")
        }) { } } + Combinacoes.TODAS
    }
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        for (c in lista) {
            val sel = escolhido == c.id.ifEmpty { c.base }
            Column(
                // sem largura fixa: um nome comprido ("Cinematográfico") alarga a coluna em vez de ser cortado
                Modifier.escolhido(sel).clip(RoundedCornerShape(14.dp)).clickable {
                    toque.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                    if (alvo == null) Combinacoes.usarEmTodos(pr, c)
                    else { Combinacoes.usarNoVideo(prefs, pr, alvo.id, c); pr.mostrar(alvo.id) }
                },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.width(92.dp).height(148.dp).clip(RoundedCornerShape(14.dp)).background(FundoExemplo)
                        .border(if (sel) 3.dp else 1.dp, if (sel) p.roxo else p.borda, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) { Amostra("est|${c.base}|${c.id}|${mini?.hashCode() ?: 0}|${pr.fontesProntas}") { Amostras.estilo(prefs, c, mini) } }
                Text(
                    c.nome, color = if (sel) p.roxoTexto else p.texto, fontSize = 13.sp, maxLines = 1,
                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, modifier = Modifier.padding(top = 5.dp, bottom = 2.dp),
                )
            }
        }
    }
    val atual = lista.firstOrNull { it.id.ifEmpty { it.base } == escolhido }
    if (atual != null) Text(atual.explicacao, color = p.textoSuave, fontSize = 13.sp, lineHeight = 17.sp, modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 6.dp))
}
