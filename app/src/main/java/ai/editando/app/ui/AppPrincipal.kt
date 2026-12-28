package ai.editando.app.ui

import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.editando.app.Conta
import ai.editando.app.tr
import ai.editando.app.modelos.CatalogoModelos
import ai.editando.app.modelos.Modelo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ai.editando.app.modelos.TelaModelos
import ai.editando.app.modelos.TelaUsarModelo
import androidx.compose.material.icons.outlined.AutoAwesome
import ai.editando.app.Preferencias
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.Color

/** As abas do menu de baixo. Os nomes internos ficam (a aba aberta é guardada por eles). */
internal enum class Aba(val rotuloPt: String) {
    Inicio(tr("Início")),
    Modelos(tr("Modelos")),
    Historico(tr("Meus vídeos")),
    Conta(tr("Conta"));
    val rotulo: String get() = tr(rotuloPt)
}

/** Ferramentas do Kit do Criador (abrem em tela cheia). */
enum class Kit { Conversor, Separador, Gancho, Figurinhas, Radar }

/** O que está aberto em tela cheia por cima das abas. */
private sealed interface Aberto {
    data object Nada : Aberto
    data class Editor(val estilo: String, val ferramenta: Ferramenta?, val projetoSalvo: String? = null, val vez: Int = 0, val rascunho: String? = null) : Aberto
    data class DoKit(val kit: Kit) : Aberto
    data class DoModelo(val modelo: Modelo) : Aberto
    data object Ajustes : Aberto
}

@Composable
fun AppPrincipal(conta: Conta, prefs: Preferencias, aoSair: () -> Unit, aoExcluida: () -> Unit) {
    val p = LocalPaleta.current
    val contexto = LocalContext.current
    var aba by rememberSaveable { mutableStateOf(Aba.Inicio) }
    // Meus vídeos aberto pelo "+1 rascunho" do Início: começa em "Pela metade"
    var naMetade by rememberSaveable { mutableStateOf(false) }
    // o Android fechou o app por trás enquanto a pessoa editava: volta direto para a edição, de onde parou
    var editando by rememberSaveable { mutableStateOf(false) }
    var aberto by remember {
        val r = prefs.texto(Rascunhos.ABERTO, "")
        mutableStateOf<Aberto>(if (editando && Rascunhos.existe(contexto, r)) Aberto.Editor(prefs.texto("estilo_padrao", "viral"), null, rascunho = r) else Aberto.Nada)
    }
    androidx.compose.runtime.SideEffect { editando = aberto is Aberto.Editor }
    PedirNotificacoes(prefs)
    LaunchedEffect(Unit) {
        // Atualizações agora vêm só pela Play Store: desliga a busca antiga no GitHub.
        agendarNovidades(contexto.applicationContext, false)
    }
    // "Usar esta ideia" na entrada: abre o modelo escolhido, uma vez só
    LaunchedEffect(Unit) {
        val id = prefs.texto("ideia_primeira", "")
        if (id.isEmpty()) return@LaunchedEffect
        val modelo = withContext(Dispatchers.IO) { CatalogoModelos.porId(contexto.applicationContext, id) }
        prefs.mudar("ideia_primeira", "")
        if (modelo != null && aberto == Aberto.Nada) aberto = Aberto.DoModelo(modelo)
    }
    // Legenda precisa para todo mundo: baixa o reconhecimento de voz sozinho, uma vez.
    val preparo = rememberPreparoLegenda()

    val estiloPadrao = prefs.texto("estilo_padrao", "viral")
    val abrirEditor: (String, Ferramenta?) -> Unit = { estilo, f -> aberto = Aberto.Editor(estilo, f) }
    val fechar = { aberto = Aberto.Nada }
    val continuar: (String) -> Unit = { aberto = Aberto.Editor(estiloPadrao, null, rascunho = it) }
    if (aberto == Aberto.Nada) AvisoContinuar(prefs, continuar)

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
                rascunho = a.rascunho,
                aoOutro = { aberto = Aberto.Editor(estiloPadrao, null, vez = a.vez + 1) },   // editor novo, vazio
                aoVoltar = fechar,
            )
            is Aberto.DoKit -> when (a.kit) {
                Kit.Conversor -> TelaConversor(aoVoltar = fechar)
                Kit.Separador -> TelaSeparador(aoVoltar = fechar)
                Kit.Gancho -> TelaGancho(prefs, aoVoltar = fechar)
                Kit.Figurinhas -> TelaFigurinhas(aoVoltar = fechar)
                Kit.Radar -> TelaRadar(aoVoltar = fechar, aoAbrirModelo = { aberto = Aberto.DoModelo(it) })
            }
            is Aberto.DoModelo -> TelaUsarModelo(a.modelo, prefs, aoOutro = { aba = Aba.Modelos; aberto = Aberto.Nada }, aoVoltar = fechar)
            Aberto.Ajustes -> TelaAjustes(prefs, aoVoltar = fechar)
            Aberto.Nada -> Column(
                Modifier
                    .fillMaxSize()
                    .background(p.fundo),
            ) {
                // o Voltar do celular nas outras abas leva ao Início, sem fechar o app
                androidx.activity.compose.BackHandler(enabled = aba != Aba.Inicio) { aba = Aba.Inicio }
                Box(Modifier.weight(1f)) {
                    AnimatedContent(
                        targetState = aba,
                        transitionSpec = { fadeIn(tween(220)).togetherWith(fadeOut(tween(160))) },
                        modifier = Modifier.fillMaxSize(),
                        label = "aba",
                    ) { atual ->
                        // o Início e a Conta cuidam sozinhos do espaço do relógio; as outras abas começam abaixo dele
                        Box(Modifier.fillMaxSize().then(if (atual == Aba.Inicio || atual == Aba.Conta) Modifier else Modifier.statusBarsPadding())) {
                            when (atual) {
                                Aba.Inicio -> TelaInicio(
                                    prefs = prefs,
                                    email = conta.email,
                                    aoCriar = abrirEditor,
                                    aoVerRascunhos = { naMetade = true; aba = Aba.Historico },
                                    aoAbrirKit = { aberto = Aberto.DoKit(it) },
                                    aoAbrirConta = { aba = Aba.Conta },
                                    aoContinuar = continuar,
                                    aoAbrirModelo = { aberto = Aberto.DoModelo(it) },
                                )
                                Aba.Historico -> TelaHistorico(
                                    prefs = prefs,
                                    aoNovoVideo = { abrirEditor(estiloPadrao, null) },
                                    aoReeditar = { chave -> aberto = Aberto.Editor(estiloPadrao, null, chave) },
                                    aoContinuar = continuar,
                                    abaInicial = if (naMetade) 1 else -1,
                                )
                                Aba.Modelos -> TelaModelos(aoAbrir = { aberto = Aberto.DoModelo(it) }, aoCriar = { abrirEditor(estiloPadrao, null) })
                                Aba.Conta -> TelaConta(conta, prefs.texto("perfil_nome", ""), aoSair, aoExcluida, aoAjustes = { aberto = Aberto.Ajustes })
                            }
                        }
                    }
                }
                preparo.Faixa()
                BarraInferior(aba = aba, aoEscolher = { naMetade = false; aba = it })
            }
        }
    }
}

/** Menu de baixo: quatro nomes e, logo acima do nome da aba aberta, um traço roxo curto. */
@Composable
internal fun BarraInferior(aba: Aba, aoEscolher: (Aba) -> Unit) =
    BarraDeNomes(Aba.entries.map { it.rotulo }, aba.ordinal) { aoEscolher(Aba.entries[it]) }

/** A barra de nomes das abas (a do app e a do editor). Com [linhas] = 2, nome de duas palavras pode quebrar. */
@Composable
internal fun BarraDeNomes(nomes: List<String>, atual: Int, fundo: Color = LocalPaleta.current.fundo, linhas: Int = 1, aoEscolher: (Int) -> Unit) {
    val p = LocalPaleta.current
    val doSistema = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // no menu a letra cresce até 130%, e menos se o nome mais comprido não couber numa linha
    val densidade = LocalDensity.current
    val escala = densidade.fontScale
    val desejado = 15f * minOf(escala, 1.3f) / escala
    val medidor = rememberTextMeasurer()
    val coluna = (minOf(LocalConfiguration.current.screenWidthDp, 460) - 16) / nomes.size - 2
    val maiorNome = (if (linhas > 1) nomes.flatMap { it.split(" ") } else nomes).maxOf {
        medidor.measure(it, TextStyle(fontSize = desejado.sp, fontFamily = FonteTexto, fontWeight = FontWeight(750), letterSpacing = 0.sp)).size.width
    }
    val tamanho = desejado * minOf(1f, with(densidade) { coluna.dp.toPx() } / maiorNome)
    Box(Modifier.fillMaxWidth().background(fundo), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.borda))
        Row(
            Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                // o desenho reserva 18 embaixo; a barra do sistema pode entrar 6 na área de toque, abaixo do nome
                .padding(start = 8.dp, end = 8.dp, bottom = maxOf(18.dp, doSistema - 6.dp))
                .height(IntrinsicSize.Min)
                .selectableGroup(),
        ) {
            nomes.forEachIndexed { i, nome ->
                val ativo = i == atual
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .heightIn(min = 64.dp)
                        .selectable(selected = ativo, role = Role.Tab) { aoEscolher(i) },
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(vertical = 8.dp)) {
                    // as abas apagadas guardam o mesmo lugar, para os nomes ficarem alinhados
                    Box(Modifier.padding(bottom = 6.dp).size(width = 24.dp, height = 3.dp).clip(RoundedCornerShape(3.dp)).background(if (ativo) p.roxo else Color.Transparent))
                    Text(
                        nome,
                        color = if (ativo) p.texto else p.textoSuave,
                        fontSize = tamanho.sp,
                        lineHeight = (tamanho * 1.2f).sp,
                        letterSpacing = 0.sp,
                        fontWeight = FontWeight(if (ativo) 750 else 500),
                        textAlign = TextAlign.Center,
                        maxLines = linhas,
                        softWrap = linhas > 1,
                    )
                    }
                }
            }
        }
    }
}
