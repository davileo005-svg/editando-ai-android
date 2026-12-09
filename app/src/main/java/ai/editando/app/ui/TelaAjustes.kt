package ai.editando.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.editando.app.Atualizacao
import ai.editando.app.Preferencias
import kotlinx.coroutines.launch

@Composable
fun TelaAjustes(prefs: Preferencias) {
    val p = LocalPaleta.current
    val contexto = LocalContext.current
    val escopo = rememberCoroutineScope()
    var procurando by remember { mutableStateOf(false) }
    var resultado by remember { mutableStateOf<String?>(null) }
    var temNova by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
    ) {
        Cabecalho("Ajustes")

        Column(Modifier.padding(horizontal = 16.dp)) {
            TituloSecao("Aparência")
            Cartao {
                Segmentos(
                    opcoes = listOf("auto" to "Automático", "claro" to "Claro", "escuro" to "Escuro"),
                    selecionada = prefs.tema,
                    aoEscolher = { prefs.mudarTema(it) },
                    corFundo = p.fundo,
                    corSelecionada = p.roxo,
                    corTexto = p.textoSuave,
                    corTextoSelecionado = androidx.compose.ui.graphics.Color.White,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Automático segue o modo claro/escuro do seu celular.",
                    color = p.textoSuave,
                    fontSize = 13.sp,
                )
            }

            TituloSecao("Legenda")
            Cartao {
                Escolha(
                    "Rápida (recomendada)",
                    "Baixa uns 60 MB no primeiro uso. Boa para a maioria dos celulares.",
                    prefs.qualidadeLegenda == "rapida",
                ) { prefs.mudarQualidade("rapida") }
                Divisor()
                Escolha(
                    "Precisa",
                    "Baixa uns 190 MB. Acerta mais palavras, mas demora mais em celular simples.",
                    prefs.qualidadeLegenda == "precisa",
                ) { prefs.mudarQualidade("precisa") }
            }

            TituloSecao("Efeitos sonoros")
            Cartao {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Volume", color = p.texto, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    Text("${prefs.volumeEfeitos.toInt()}%", color = p.textoSuave, fontSize = 14.sp)
                }
                Slider(
                    value = prefs.volumeEfeitos,
                    onValueChange = { prefs.mudarVolume(it) },
                    valueRange = 0f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = p.roxo,
                        activeTrackColor = p.roxo,
                        inactiveTrackColor = p.borda,
                    ),
                )
            }

            TituloSecao("Atualizações")
            Cartao {
                Text(
                    "Editando.ai ${Atualizacao.nomeAtual(contexto)} (teste ${Atualizacao.numeroAtual(contexto)})",
                    color = p.texto,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                )
                resultado?.let {
                    Text(it, color = p.textoSuave, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        if (temNova) {
                            abrirLink(contexto, Atualizacao.LINK_APK)
                        } else {
                            procurando = true
                            escopo.launch {
                                val nova = Atualizacao.procurar(contexto)
                                temNova = nova != null
                                resultado = if (nova != null) "Saiu a ${nova.nome}." else "Você já está na versão mais nova."
                                procurando = false
                            }
                        }
                    },
                    enabled = !procurando,
                ) {
                    if (procurando) {
                        CircularProgressIndicator(strokeWidth = 2.dp, color = p.roxo, modifier = Modifier.height(18.dp))
                    } else {
                        Text(if (temNova) "Baixar atualização" else "Procurar atualização", color = p.roxoTexto)
                    }
                }
            }
        }
    }
}

@Composable
private fun Escolha(titulo: String, descricao: String, marcada: Boolean, aoEscolher: () -> Unit) {
    val p = LocalPaleta.current
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { aoEscolher() }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = marcada,
            onClick = aoEscolher,
            colors = RadioButtonDefaults.colors(selectedColor = p.roxo, unselectedColor = p.bordaCampo),
        )
        Column(Modifier.weight(1f)) {
            Text(titulo, color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(descricao, color = p.textoSuave, fontSize = 13.sp, lineHeight = 18.sp)
        }
    }
}
