package ai.editando.app.ui

import ai.editando.app.tr
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.ui.draw.alpha

/*
 * "Preparando" (o app ouvindo a fala e montando a edição) e "Foi isso que eu mudei".
 * As telas só recebem dados (a Vitrine abre com dados de exemplo); quem olha o projeto é a função de cima de cada uma.
 */

// ------------------------------------------------------------------ preparando

/** Os passos que a preparação pode ter. [fase] 0 = juntar, 1 = ouvir a fala, 2 = montar a edição. */
@Composable
fun TelaPreparando(capa: Bitmap?, fase: Int, comJuntar: Boolean, comEdicao: Boolean, progresso: Float, etapa: String, aoVoltar: () -> Unit) {
    // (a fase, o nome enquanto espera, fazendo, feito)
    // sempre três: com um vídeo só não há o que juntar, e sem a edição automática o fim é abrir o editor
    val passos = listOf(
        (if (comJuntar) listOf(tr("Juntar os vídeos e fotos"), tr("Juntando os vídeos e fotos"), tr("Vídeos e fotos juntos"))
        else listOf(tr("Abrir o vídeo"), tr("Abrindo o vídeo"), tr("Vídeo aberto"))) to 0,
        listOf(tr("Ouvir a fala"), tr("Ouvindo a fala"), tr("Fala ouvida")) to 1,
        (if (comEdicao) listOf(tr("Montar a edição"), tr("Montando a edição"), tr("Edição montada"))
        else listOf(tr("Abrir o editor"), tr("Abrindo o editor"), tr("Editor aberto"))) to 2,
    )
    MoldeEdicao(
        tr("Seu vídeo"), aoVoltar,
        rodape = {
            Text(
                tr("Deixe o app aberto até terminar. Se você sair, ele continua quando voltar."),
                color = Color(0xFFC9CDD2), fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(vertical = 10.dp),
            )
        },
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            CenaDoTrabalho(capa, fase, comEdicao)
            Andamento(if (progresso > 0.005f) progresso else null, if (comEdicao) tr("Editando o seu vídeo") else tr("Preparando o seu vídeo"))
            Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                for ((nomes, deste) in passos) {
                    val agora = deste == fase
                    Row(Modifier.heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                            if (deste < fase) Icon(Icons.Outlined.Check, contentDescription = null, tint = LilasMarca, modifier = Modifier.size(20.dp))
                            else Box(Modifier.size(8.dp).clip(CircleShape).background(if (agora) LilasMarca else Color(0xFF6B7078)))
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            if (deste < fase) nomes[2] else if (agora) nomes[1] else nomes[0],
                            color = if (deste > fase) Color(0xFFA4A9B0) else Color.White, fontSize = 17.sp, lineHeight = 22.sp,
                            fontWeight = if (agora) FontWeight.Bold else FontWeight.Medium,
                        )
                    }
                }
                // o detalhe do momento (por exemplo, baixando o reconhecimento de voz na primeira vez)
                Text(etapa, color = Color(0xFFC9CDD2), fontSize = 14.sp, lineHeight = 19.sp, modifier = Modifier.padding(top = 6.dp, bottom = 8.dp))
            }
        }
    }
}

// ------------------------------------------------------------------ o que o app mudou

/** Uma linha da lista: o que o app mexeu, em palavras simples, e a chave para desfazer. */
data class Mudanca(
    val nome: String, val texto: String, val ligado: Boolean,
    /** Falso quando não há o que ligar (chave apagada). */
    val disponivel: Boolean = true,
    val aoTrocar: (Boolean) -> Unit,
)

@Composable
fun TelaEdicaoPronta(
    resumo: String,
    itens: List<Mudanca>,
    aviso: String?,
    fazendoOutra: Boolean,
    aoExportar: () -> Unit,
    aoOutraVersao: () -> Unit,
    aoNaMao: () -> Unit,
    aoVoltar: () -> Unit,
    previa: @Composable () -> Unit,
) {
    MoldeEdicao(
        tr("Seu vídeo"), aoVoltar,
        acao = {
            BotaoEdicao(tr("Exportar"), LilasMarca, Color(0xFF1F2123), null, Modifier.heightIn(min = 48.dp), encher = false, aoClicar = aoExportar)
        },
        rodape = {
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BotaoEdicao(
                    if (fazendoOutra) tr("Editando…") else tr("Outra versão"), Color(0xFF45494F), Color.White, null,
                    Modifier.weight(1f).heightIn(min = 52.dp),
                ) { if (!fazendoOutra) aoOutraVersao() }
                BotaoEdicao(tr("Mudar na mão"), Color(0xFF45494F), Color.White, null, Modifier.weight(1f).heightIn(min = 52.dp), aoClicar = aoNaMao)
            }
        },
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            // a prévia fica com o que sobra depois das cinco chaves; em tela baixa a lista rola e mostra que rola
            // o aviso embaixo das chaves também precisa caber abaixo da lista
            val alturaDaPrevia = (maxHeight - if (aviso != null) 416.dp else 370.dp).coerceIn(170.dp, 360.dp)
            val rolagem = rememberScrollState()
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxWidth().heightIn(max = alturaDaPrevia), contentAlignment = Alignment.Center) { previa() }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    Column(Modifier.fillMaxSize().verticalScroll(rolagem).padding(horizontal = 20.dp)) {
                        Text(
                            tr("Pronto. Foi isso que eu mudei"), color = Color.White, fontSize = 27.sp, lineHeight = 30.sp,
                            fontFamily = FonteTitulo, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 8.dp),
                        )
                        if (resumo.isNotBlank()) Text(resumo, color = Color(0xFFC9CDD2), fontSize = 14.sp, lineHeight = 19.sp, modifier = Modifier.padding(top = 2.dp))
                        for (item in itens) Row(
                            Modifier.fillMaxWidth().heightIn(min = 52.dp)
                                .toggleable(value = item.ligado, enabled = item.disponivel, role = Role.Switch, onValueChange = item.aoTrocar)
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(item.nome, color = Color.White, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold)
                                Text(item.texto, color = Color(0xFFC9CDD2), fontSize = 14.sp, lineHeight = 18.sp)
                            }
                            Spacer(Modifier.width(12.dp))
                            Switch(
                                checked = item.ligado, onCheckedChange = null, enabled = item.disponivel,
                                colors = SwitchDefaults.colors(
                                    checkedTrackColor = Color.White, checkedThumbColor = Color(0xFF1F2123), checkedBorderColor = Color.White,
                                    uncheckedTrackColor = Color(0xFF54585E), uncheckedThumbColor = Color(0xFFC9CDD2), uncheckedBorderColor = Color(0xFF54585E),
                                ),
                            )
                        }
                    }
                }
                // faixa própria abaixo da lista, para o aviso de rolar nunca ficar em cima do texto;
                // o lugar fica guardado enquanto a lista rola, para ela não pular quando chega no fim
                if (rolagem.maxValue > 0 && rolagem.maxValue != Int.MAX_VALUE) Row(
                    Modifier.fillMaxWidth().padding(top = 4.dp).alpha(if (rolagem.canScrollForward) 1f else 0f),
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(tr("Role para ver mais"), color = Color.White, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold)
                    Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
                // fora da rolagem: a explicação sobre a música fica sempre à vista
                if (aviso != null) Text(aviso, color = Color(0xFFA4A9B0), fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            }
        }
    }
}

/** Como as chaves estavam logo depois da edição pronta, para religar devolvendo o mesmo. */
private class Antes(pr: Projeto) {
    val pausas = pr.cortarPausas
    val muletas = pr.tirarMuletas
    val repeticoes = pr.tirarRepeticoes
    val vicios = pr.tirarVicios
    val cor = pr.corAuto
    val filtro = pr.filtro
    val fechamento = pr.fechamento
}

/** A lista "Foi isso que eu mudei" com o projeto de verdade. */
@Composable
fun ResumoDaEdicao(
    projeto: Projeto,
    video: String,
    miniatura: Bitmap?,
    /** Exportando: a prévia sai da tela e solta o leitor de vídeo do celular. */
    exportando: Boolean,
    aoExportar: () -> Unit,
    aoNaMao: () -> Unit,
    aoVoltar: () -> Unit,
) {
    val ctx = LocalContext.current
    val escopo = rememberCoroutineScope()
    var fazendo by remember { mutableStateOf(false) }
    val antes = remember(projeto.edicoesProntas) { Antes(projeto) }
    val temFala = !projeto.palavras.isNullOrEmpty()

    val cortes = projeto.cortarPausas || projeto.tirarMuletas || projeto.tirarRepeticoes || projeto.tirarVicios
    val quantos = projeto.resumoCortes
    val plano = projeto.planoAtual
    // quantos segundos os cortes tiram de verdade (a velocidade não conta)
    val aparado = if (quantos == null || plano == null) 0.0 else quantos.second - plano.trechos.sumOf { it.fim - it.inicio }
    // ligado, mas não achou nada: a chave fica apagada
    val nadaACortar = cortes && quantos != null && quantos.first == 0 && aparado < 0.3
    val textoCortes = when {
        !cortes -> tr("Sem cortes na fala")
        quantos == null || plano == null -> tr("Tirando as pausas da fala")
        quantos.first == 0 && aparado >= 0.3 -> tr("Tirei o silêncio das pontas: de {0} para {1}.", tempoCurto(quantos.second), tempoCurto(quantos.third))
        quantos.first == 0 -> tr("Não achei pausas para tirar")
        quantos.first == 1 -> tr("1 corte: de {0} para {1}.", tempoCurto(quantos.second), tempoCurto(quantos.third))
        else -> tr("{0} cortes: de {1} para {2}.", quantos.first, tempoCurto(quantos.second), tempoCurto(quantos.third))
    }
    val cor = projeto.corAuto || projeto.filtro != "natural"
    val faixa = if (projeto.musica) Musicas.faixa(ctx, projeto)?.nome else null

    // o estilo trouxe um final próprio: a pessoa fica sabendo e pode desligar aqui mesmo
    val doFinal: Mudanca? = if (antes.fechamento == "nenhum") null
    else Mudanca(tr("Final do vídeo"), nomeDe(Fechamentos.TODOS, projeto.fechamento), projeto.fechamento != "nenhum") { projeto.fechamento = if (it) antes.fechamento else "nenhum" }

    val itens = listOf(
        Mudanca(tr("Cortes"), textoCortes, cortes && !nadaACortar, disponivel = !nadaACortar) { liga ->
            val tinha = antes.pausas || antes.muletas || antes.repeticoes || antes.vicios
            projeto.cortarPausas = liga && (antes.pausas || !tinha)
            projeto.tirarMuletas = liga && (antes.muletas || !tinha)
            projeto.tirarRepeticoes = liga && (antes.repeticoes || !tinha)
            projeto.tirarVicios = liga && antes.vicios
        },
        Mudanca(tr("Legenda"), if (!projeto.legendas) tr("Sem legenda") else if (temFala) tr("Escrita do que você fala") else tr("Não achei fala neste vídeo"), projeto.legendas) {
            projeto.legendas = it
        },
        Mudanca(tr("Zoom"), if (projeto.zoom) tr("Aproxima a imagem em alguns momentos") else tr("Sem zoom"), projeto.zoom) { projeto.zoom = it },
        Mudanca(tr("Cor"), if (cor) tr("Luz e cor ajustadas") else tr("Do jeito que você gravou"), cor) { liga ->
            val tinha = antes.cor || antes.filtro != "natural"
            projeto.corAuto = liga && (antes.cor || !tinha)
            projeto.filtro = if (liga) antes.filtro else "natural"
        },
        Mudanca(tr("Música"), if (!projeto.musica) tr("Sem música") else faixa ?: tr("Música escolhida pelo app"), projeto.musica) {
            projeto.musica = it
            if (it) Musicas.sortear(ctx, projeto)
        },
    ) + listOfNotNull(doFinal)

    TelaEdicaoPronta(
        projeto.resumoAutomatico, itens,
        aviso = null,
        fazendoOutra = fazendo,
        aoExportar = aoExportar,
        aoOutraVersao = {
            val palavras = projeto.palavras
            if (palavras != null) {
                fazendo = true
                escopo.launch {
                    try {
                        EdicaoAutomatica.editar(ctx, projeto, video, palavras, outra = true, aoAndar = {})
                        EstadoPrevia.irPara = 0.0
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Throwable) {
                        Toast.makeText(ctx, motivoSimplesGeral(e), Toast.LENGTH_LONG).show()
                    } finally {
                        fazendo = false
                    }
                }
            }
        },
        aoNaMao = aoNaMao,
        aoVoltar = aoVoltar,
    ) {
        if (!exportando && projeto.videoTranscrito == video && projeto.palavras != null) {
            androidx.compose.runtime.key(video) { PreviaAoVivo(projeto, video, miniatura) }
        } else CapaDoVideo(miniatura, 0.4f)
    }
}
