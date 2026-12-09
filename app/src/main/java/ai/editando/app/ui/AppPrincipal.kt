package ai.editando.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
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
    Criar("Criar", Icons.Outlined.Add),
    Ajustes("Ajustes", Icons.Outlined.Settings),
    Conta("Conta", Icons.Outlined.Person),
}

/** Editor aberto (estilo e ferramenta com que ele começa). */
private data class Criacao(val estilo: String, val ferramenta: Ferramenta?)

@Composable
fun AppPrincipal(licenca: Licenca, prefs: Preferencias, aoSair: () -> Unit) {
    val p = LocalPaleta.current
    val contexto = LocalContext.current
    var aba by rememberSaveable { mutableStateOf(Aba.Inicio) }
    var criando by remember { mutableStateOf<Criacao?>(null) }
    var novaVersao by remember { mutableStateOf<Atualizacao.Info?>(null) }

    PedirNotificacoes(prefs)
    LaunchedEffect(Unit) {
        agendarNovidades(contexto.applicationContext, prefs.ligado("notif_novidades", true))
        novaVersao = Atualizacao.procurar(contexto)
        novaVersao?.let { avisarNovidade(contexto, prefs, it.numero, it.nome) }
    }

    criando?.let { c ->
        TelaEditar(
            prefs = prefs,
            estiloInicial = c.estilo,
            ferramentaInicial = c.ferramenta,
            aoVoltar = { criando = null },
        )
        return
    }

    val abrirEditor: (String, Ferramenta?) -> Unit = { estilo, f -> criando = Criacao(estilo, f) }

    Column(
        Modifier
            .fillMaxSize()
            .background(p.fundo),
    ) {
        Box(Modifier.statusBarsPadding())

        novaVersao?.let {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(p.roxo)
                    .clickable { abrirLink(contexto, Atualizacao.LINK_APK) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Nova versão disponível. Toque para atualizar.",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        Box(Modifier.weight(1f)) {
            when (aba) {
                Aba.Inicio, Aba.Criar -> TelaInicio(
                    email = licenca.emailSalvo,
                    aoCriar = abrirEditor,
                    aoVerHistorico = { aba = Aba.Historico },
                )
                Aba.Historico -> TelaHistorico(aoNovoVideo = { abrirEditor(prefs.texto("estilo_padrao", "viral"), null) })
                Aba.Ajustes -> TelaAjustes(prefs)
                Aba.Conta -> TelaConta(licenca, aoSair)
            }
        }

        NavigationBar(containerColor = p.superficie, tonalElevation = 0.dp) {
            Aba.entries.forEach { item ->
                if (item == Aba.Criar) {
                    NavigationBarItem(
                        selected = false,
                        onClick = { abrirEditor(prefs.texto("estilo_padrao", "viral"), null) },
                        icon = {
                            Box(
                                Modifier
                                    .size(width = 52.dp, height = 36.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(p.roxo),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(item.icone, contentDescription = item.rotulo, tint = Color.White)
                            }
                        },
                        label = { Text(item.rotulo, fontSize = 12.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = Color.Transparent,
                            unselectedTextColor = p.roxoTexto,
                        ),
                    )
                } else {
                    NavigationBarItem(
                        selected = aba == item,
                        onClick = { aba = item },
                        icon = { Icon(item.icone, contentDescription = item.rotulo) },
                        label = { Text(item.rotulo, fontSize = 12.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = p.roxoTexto,
                            selectedTextColor = p.roxoTexto,
                            indicatorColor = p.roxoClaro,
                            unselectedIconColor = p.textoSuave,
                            unselectedTextColor = p.textoSuave,
                        ),
                    )
                }
            }
        }
    }
}

/** Cabeçalho padrão das abas. */
@Composable
fun Cabecalho(titulo: String, subtitulo: String? = null) {
    val p = LocalPaleta.current
    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Logo(30.dp)
            Spacer(Modifier.width(10.dp))
            Text(titulo, color = p.texto, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
        if (subtitulo != null) {
            Text(
                subtitulo,
                color = p.textoSuave,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}
