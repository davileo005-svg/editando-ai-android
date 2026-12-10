package ai.editando.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Ferramentas que aparecem na grade da tela inicial. */
private val FERRAMENTAS_INICIO = listOf(
    Ferramenta.Legendas, Ferramenta.Cortes, Ferramenta.Titulos, Ferramenta.Graficos,
    Ferramenta.Efeitos, Ferramenta.Musica, Ferramenta.Audio, Ferramenta.Cor,
)

@Composable
fun TelaInicio(
    email: String,
    aoCriar: (estilo: String, ferramenta: Ferramenta?) -> Unit,
    aoVerHistorico: () -> Unit,
    aoAbrirKit: (Kit) -> Unit,
) {
    val p = LocalPaleta.current
    val contexto = LocalContext.current

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
    ) {
        // Topo: marca + avatar
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Logo(34.dp)
            Spacer(Modifier.width(10.dp))
            Text(
                "Editando.ai",
                color = p.texto,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(1f),
            )
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(p.roxoClaro),
                contentAlignment = Alignment.Center,
            ) {
                Text(email.take(1).uppercase(), color = p.roxoTexto, fontWeight = FontWeight.Bold)
            }
        }

        // Destaque principal
        Box(
            Modifier
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF1C1633), Color(0xFF3B1FA3))))
                .padding(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Do vídeo cru ao vídeo pronto pra postar",
                        color = Color.White,
                        fontSize = 21.sp,
                        lineHeight = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Legendas, cortes, títulos, efeitos e cor, tudo automático.",
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { aoCriar("viral", null) },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFF3B1FA3),
                        ),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Criar vídeo", fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.width(12.dp))
                // Mini prévia de celular
                Box(
                    Modifier
                        .width(86.dp)
                        .aspectRatio(9f / 16f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(FundoExemplo)
                        .border(2.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp)),
                ) {
                    AmostraLegenda("viral", escala = 0.42f, posicao = "meio")
                }
            }
        }

        // Kit do Criador
        Secao("Kit do Criador", "Ferramentas que funcionam no seu celular, sem internet")
        Column(
            Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CartaoKit(Icons.Outlined.SwapHoriz, "Conversor", "Vídeo em MP3, vídeo mais leve para o WhatsApp e GIF.") { aoAbrirKit(Kit.Conversor) }
            CartaoKit(Icons.Outlined.GraphicEq, "Separar voz e música", "Tire a voz de uma música ou a música de fundo do seu vídeo.") { aoAbrirKit(Kit.Separador) }
            CartaoKit(Icons.Outlined.Bolt, "Nota do Gancho", "Veja se os 3 primeiros segundos prendem e receba ganchos prontos.") { aoAbrirKit(Kit.Gancho) }
        }

        // Ferramentas
        Secao("Ferramentas")
        Column(
            Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FERRAMENTAS_INICIO.chunked(4).forEach { linha ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    linha.forEach { f ->
                        Column(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(p.superficie)
                                .border(1.dp, p.borda, RoundedCornerShape(16.dp))
                                .clickable { aoCriar("viral", f) }
                                .padding(vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(p.roxoClaro),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(f.icone, contentDescription = null, tint = p.roxoTexto, modifier = Modifier.size(22.dp))
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(f.rotulo, color = p.texto, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Estilos prontos
        Secao("Estilos prontos", "Toque para começar com o estilo")
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ESTILOS.forEach { e ->
                CartaoEstilo(
                    e,
                    ativo = false,
                    modifier = Modifier
                        .width(118.dp)
                        .clickable { aoCriar(e.id, null) },
                )
            }
        }

        // Recentes
        Secao("Recentes")
        RecentesInicio(aoVerHistorico)

        // Ajuda
        Spacer(Modifier.height(12.dp))
        Cartao(Modifier.padding(horizontal = 16.dp), aoClicar = { abrirLink(contexto, WHATSAPP_SUPORTE) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = null, tint = p.roxoTexto)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Ficou com dúvida?", color = p.texto, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    Text("Fale com a gente no WhatsApp.", color = p.textoSuave, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun CartaoKit(icone: androidx.compose.ui.graphics.vector.ImageVector, titulo: String, descricao: String, aoClicar: () -> Unit) {
    val p = LocalPaleta.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(p.superficie)
            .border(1.dp, p.borda, RoundedCornerShape(16.dp))
            .clickable { aoClicar() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(46.dp).clip(RoundedCornerShape(13.dp)).background(p.roxo),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icone, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(titulo, color = p.texto, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(8.dp))
                Text(
                    "NOVO",
                    color = p.roxoTexto,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(p.roxoClaro).padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
            Text(descricao, color = p.textoSuave, fontSize = 13.sp, lineHeight = 18.sp)
        }
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = p.textoSuave)
    }
}

@Composable
fun Secao(titulo: String, subtitulo: String? = null) {
    val p = LocalPaleta.current
    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 10.dp)) {
        Text(titulo, color = p.texto, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        if (subtitulo != null) {
            Text(subtitulo, color = p.textoSuave, fontSize = 13.sp)
        }
    }
}
