package ai.editando.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.editando.app.Atualizacao
import ai.editando.app.Licenca
import ai.editando.app.Preferencias

private enum class Aba(val rotulo: String, val icone: ImageVector) {
    Inicio("Início", Icons.Outlined.Home),
    Historico("Histórico", Icons.Outlined.History),
    Ajustes("Ajustes", Icons.Outlined.Tune),
    Conta("Conta", Icons.Outlined.Person),
}

/** Ferramentas do Kit do Criador (abrem em tela cheia). */
enum class Kit { Conversor, Separador, Gancho, Figurinhas }

/** O que está aberto em tela cheia por cima das abas. */
private sealed interface Aberto {
    data object Nada : Aberto
    data class Editor(val estilo: String, val ferramenta: Ferramenta?, val projetoSalvo: String? = null) : Aberto
    data class DoKit(val kit: Kit) : Aberto
}

@Composable
fun AppPrincipal(licenca: Licenca, prefs: Preferencias, aoSair: () -> Unit) {
    val p = LocalPaleta.current
    val contexto = LocalContext.current
    var aba by rememberSaveable { mutableStateOf(Aba.Inicio) }
    var aberto by remember { mutableStateOf<Aberto>(Aberto.Nada) }
    var novaVersao by remember { mutableStateOf<Atualizacao.Info?>(null) }

    PedirNotificacoes(prefs)
    LaunchedEffect(Unit) {
        agendarNovidades(contexto.applicationContext, prefs.ligado("notif_novidades", true))
        novaVersao = Atualizacao.procurar(contexto)
        novaVersao?.let { avisarNovidade(contexto, prefs, it.numero, it.nome) }
    }

    val estiloPadrao = prefs.texto("estilo_padrao", "viral")
    val abrirEditor: (String, Ferramenta?) -> Unit = { estilo, f -> aberto = Aberto.Editor(estilo, f) }
    val fechar = { aberto = Aberto.Nada }

    // Telas cheias (editor e kit) sobem por cima das abas.
    AnimatedContent(
        targetState = aberto,
        transitionSpec = {
            if (targetState != Aberto.Nada) {
                (slideInVertically(tween(380)) { it / 6 } + fadeIn(tween(300)))
                    .togetherWith(fadeOut(tween(200)))
            } else {
                fadeIn(tween(260)).togetherWith(slideOutVertically(tween(300)) { it / 6 } + fadeOut(tween(240)))
            }
        },
        label = "aberto",
    ) { a ->
        when (a) {
            is Aberto.Editor -> TelaEditar(
                prefs = prefs,
                estiloInicial = a.estilo,
                ferramentaInicial = a.ferramenta,
                projetoSalvo = a.projetoSalvo,
                aoVoltar = fechar,
            )
            is Aberto.DoKit -> when (a.kit) {
                Kit.Conversor -> TelaConversor(aoVoltar = fechar)
                Kit.Separador -> TelaSeparador(aoVoltar = fechar)
                Kit.Gancho -> TelaGancho(prefs, aoVoltar = fechar)
                Kit.Figurinhas -> TelaFigurinhas(aoVoltar = fechar)
            }
            Aberto.Nada -> Column(
                Modifier
                    .fillMaxSize()
                    .background(p.fundo),
            ) {
                Box(Modifier.statusBarsPadding())
                if (novaVersao != null) BannerAtualizacao()

                AnimatedContent(
                    targetState = aba,
                    transitionSpec = { fadeIn(tween(220)).togetherWith(fadeOut(tween(160))) },
                    modifier = Modifier.weight(1f),
                    label = "aba",
                ) { atual ->
                    when (atual) {
                        Aba.Inicio -> TelaInicio(
                            prefs = prefs,
                            email = licenca.emailSalvo,
                            aoCriar = abrirEditor,
                            aoVerHistorico = { aba = Aba.Historico },
                            aoAbrirKit = { aberto = Aberto.DoKit(it) },
                            aoAbrirConta = { aba = Aba.Conta },
                        )
                        Aba.Historico -> TelaHistorico(
                            aoNovoVideo = { abrirEditor(estiloPadrao, null) },
                            aoReeditar = { chave -> aberto = Aberto.Editor(estiloPadrao, null, chave) },
                        )
                        Aba.Ajustes -> TelaAjustes(prefs)
                        Aba.Conta -> TelaConta(licenca, aoSair)
                    }
                }

                BarraInferior(
                    aba = aba,
                    aoEscolher = { aba = it },
                    aoCriar = { abrirEditor(estiloPadrao, null) },
                )
            }
        }
    }
}

/** Barra de baixo: 4 abas e o botão de criar no meio, maior. */
@Composable
private fun BarraInferior(aba: Aba, aoEscolher: (Aba) -> Unit, aoCriar: () -> Unit) {
    val p = LocalPaleta.current
    Column(Modifier.background(p.fundo)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.borda))
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            ItemBarra(Aba.Inicio, aba == Aba.Inicio) { aoEscolher(Aba.Inicio) }
            ItemBarra(Aba.Historico, aba == Aba.Historico) { aoEscolher(Aba.Historico) }
            // Criar
            Box(
                Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(p.roxo)
                    .toque { aoCriar() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Criar vídeo", tint = Color.White, modifier = Modifier.size(28.dp))
            }
            ItemBarra(Aba.Ajustes, aba == Aba.Ajustes) { aoEscolher(Aba.Ajustes) }
            ItemBarra(Aba.Conta, aba == Aba.Conta) { aoEscolher(Aba.Conta) }
        }
    }
}

@Composable
private fun ItemBarra(item: Aba, ativo: Boolean, aoClicar: () -> Unit) {
    val p = LocalPaleta.current
    val v by animateFloatAsState(if (ativo) 1f else 0f, spring(dampingRatio = 0.6f, stiffness = 400f), label = "aba")
    Column(
        Modifier
            .width(64.dp)
            .clip(RoundedCornerShape(14.dp))
            .toque { aoClicar() }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            item.icone,
            contentDescription = item.rotulo,
            tint = if (ativo) p.texto else p.textoSuave,
            modifier = Modifier
                .size(24.dp)
                .graphicsLayer { val s = 1f + 0.08f * v; scaleX = s; scaleY = s },
        )
        Spacer(Modifier.height(4.dp))
        Text(
            item.rotulo,
            fontSize = 11.sp,
            color = if (ativo) p.texto else p.textoSuave,
            fontWeight = if (ativo) FontWeight.Bold else FontWeight.Medium,
        )
        Spacer(Modifier.height(4.dp))
        // pontinho limão embaixo da aba ativa
        Box(
            Modifier
                .size(width = (16f * v).dp, height = 3.dp)
                .clip(CircleShape)
                .background(p.destaque),
        )
    }
}

/** Cabeçalho padrão das abas. */
@Composable
fun Cabecalho(titulo: String, subtitulo: String? = null) {
    val p = LocalPaleta.current
    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 4.dp)) {
        Text(
            titulo,
            color = p.texto,
            fontSize = 30.sp,
            fontFamily = FonteTitulo,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.6).sp,
            modifier = Modifier.entrada(0, 20f),
        )
        if (subtitulo != null) {
            Text(
                subtitulo,
                color = p.textoSuave,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                modifier = Modifier.padding(top = 4.dp).entrada(60, 20f),
            )
        }
    }
}
