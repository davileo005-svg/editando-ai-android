package ai.editando.app.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.editando.app.Preferencias
import java.util.Calendar

/** Ferramentas que aparecem na grade da tela inicial. */
private val FERRAMENTAS_INICIO = listOf(
    Ferramenta.Legendas, Ferramenta.Cortes, Ferramenta.Titulos, Ferramenta.Graficos,
    Ferramenta.Efeitos, Ferramenta.Musica, Ferramenta.Audio, Ferramenta.Cor,
)

/** Quantos vídeos a pessoa exportou desde segunda-feira. */
private fun videosDaSemana(lista: List<VideoSalvo>): Int {
    val c = Calendar.getInstance().apply {
        firstDayOfWeek = Calendar.MONDAY
        set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }
    if (c.timeInMillis > System.currentTimeMillis()) c.add(Calendar.WEEK_OF_YEAR, -1)
    return lista.count { it.data >= c.timeInMillis }
}

private fun saudacao(): String = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
    in 5..11 -> "Bom dia"
    in 12..17 -> "Boa tarde"
    else -> "Boa noite"
}

@Composable
fun TelaInicio(
    prefs: Preferencias,
    email: String,
    aoCriar: (estilo: String, ferramenta: Ferramenta?) -> Unit,
    aoVerHistorico: () -> Unit,
    aoAbrirKit: (Kit) -> Unit,
    aoAbrirConta: () -> Unit,
) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    val nome = prefs.texto("perfil_nome", "")
    val estilo = estiloPorId(prefs.texto("estilo_padrao", "viral"))
    val meta = prefs.numero("meta_semana", 3f).toInt().coerceIn(1, 7)
    val feitos = remember { videosDaSemana(Historico.listar(ctx)) }
    val desafio = prefs.texto("perfil_desafio", "")

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 28.dp),
    ) {
        // Topo: saudação + avatar
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 6.dp)
                .entrada(0, 20f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(saudacao() + if (nome.isNotBlank()) "," else "", color = p.textoSuave, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Text(
                    nome.ifBlank { "Bora criar?" },
                    color = p.texto,
                    fontSize = 30.sp,
                    fontFamily = FonteTitulo,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.6).sp,
                    maxLines = 1,
                )
            }
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(p.superficie2)
                    .border(1.dp, p.borda, CircleShape)
                    .toque { aoAbrirConta() },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    (nome.ifBlank { email }).take(1).uppercase(),
                    color = p.texto,
                    fontFamily = FonteTitulo,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                )
            }
        }

        // Novo vídeo (destaque principal)
        Box(
            Modifier
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .entrada(80)
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(p.roxo)
                .toque { aoCriar(estilo.id, null) }
                .padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Seu estilo · ${estilo.nome}",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.16f))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Do vídeo cru ao pronto pra postar",
                        color = Color.White,
                        fontSize = 23.sp,
                        lineHeight = 26.sp,
                        fontFamily = FonteTitulo,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.4).sp,
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White)
                            .padding(start = 14.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, tint = PretoMarca, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Novo vídeo", color = PretoMarca, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    }
                }
                Spacer(Modifier.width(14.dp))
                Box(
                    Modifier
                        .width(92.dp)
                        .aspectRatio(9f / 16f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(FundoExemplo)
                        .border(2.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(16.dp)),
                ) {
                    AmostraLegenda(estilo.id, escala = 0.44f, posicao = "meio")
                }
            }
        }

        // Meta da semana
        CartaoMeta(feitos, meta, Modifier.padding(horizontal = 16.dp, vertical = 6.dp).entrada(160))

        // Recomendação feita a partir das respostas das boas-vindas
        Recomendacao(desafio, aoAbrirKit, { aoCriar(estilo.id, it) }, Modifier.entrada(220))

        // Kit do Criador
        Secao("Kit do Criador", "Funciona no celular, sem internet")
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .entrada(280),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CartaoKit(Icons.Outlined.Bolt, "Nota do Gancho", "Seus 3 primeiros segundos prendem?", p.destaque, p.sobreDestaque) { aoAbrirKit(Kit.Gancho) }
            CartaoKit(Icons.Outlined.GraphicEq, "Separar voz", "Tire a voz ou a música de fundo", Color(0xFF2DD4BF), PretoMarca) { aoAbrirKit(Kit.Separador) }
            CartaoKit(Icons.Outlined.SwapHoriz, "Conversor", "MP3, vídeo leve e GIF", Color(0xFFFF8A3D), PretoMarca) { aoAbrirKit(Kit.Conversor) }
        }

        // Ferramentas
        Secao("Começar por uma ferramenta")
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
                                .clip(RoundedCornerShape(18.dp))
                                .background(p.superficie)
                                .toque { aoCriar(estilo.id, f) }
                                .padding(vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(f.icone, contentDescription = null, tint = p.texto, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.height(8.dp))
                            Text(f.rotulo, color = p.textoSuave, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Estilos prontos
        Secao("Estilos", "Toque para começar com outro estilo")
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
                    ativo = e.id == estilo.id,
                    modifier = Modifier
                        .width(118.dp)
                        .toque { aoCriar(e.id, null) },
                )
            }
        }

        // Recentes
        Secao("Recentes")
        RecentesInicio(aoVerHistorico)
    }
}

@Composable
private fun CartaoMeta(feitos: Int, meta: Int, modifier: Modifier = Modifier) {
    val p = LocalPaleta.current
    val batida = feitos >= meta
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(p.superficie)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(if (batida) p.destaque else p.superficie2),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.LocalFireDepartment,
                    contentDescription = null,
                    tint = if (batida) p.sobreDestaque else p.destaque,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Meta da semana", color = p.textoSuave, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    when {
                        batida -> "Meta batida! Continua assim."
                        feitos == 0 -> "Nenhum vídeo ainda. Bora o primeiro?"
                        meta - feitos == 1 -> "Falta só 1 vídeo."
                        else -> "Faltam ${meta - feitos} vídeos."
                    },
                    color = p.texto,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                "${feitos.coerceAtMost(99)}/$meta",
                color = p.texto,
                fontSize = 22.sp,
                fontFamily = FonteTitulo,
                fontWeight = FontWeight.ExtraBold,
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(meta) { i ->
                val cheio by animateFloatAsState(
                    if (i < feitos) 1f else 0f,
                    tween(500, delayMillis = 300 + 90 * i, easing = FastOutSlowInEasing),
                    label = "meta",
                )
                Box(
                    Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(p.superficie2),
                ) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(cheio).background(p.destaque))
                }
            }
        }
    }
}

/** Cartão "Pra você": a ferramenta que resolve o que a pessoa disse que mais trava. */
@Composable
private fun Recomendacao(
    desafio: String,
    aoAbrirKit: (Kit) -> Unit,
    aoFerramenta: (Ferramenta) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalPaleta.current
    val (titulo, texto, acao) = when (desafio) {
        "retencao", "ideias" -> Triple(
            "Teste o seu gancho",
            "Veja se o começo do vídeo prende e receba ganchos prontos.",
            { aoAbrirKit(Kit.Gancho) },
        )
        "legenda" -> Triple(
            "Legenda sozinha",
            "Palavra por palavra, sincronizada com a sua voz.",
            { aoFerramenta(Ferramenta.Legendas) },
        )
        "visual" -> Triple(
            "Deixe a cor no ponto",
            "Filtros e ajustes de cor feitos para vídeo vertical.",
            { aoFerramenta(Ferramenta.Cor) },
        )
        "tempo" -> Triple(
            "Cortes automáticos",
            "O app tira as pausas e os silêncios por você.",
            { aoFerramenta(Ferramenta.Cortes) },
        )
        else -> return
    }
    Row(
        modifier
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(p.roxoClaro)
            .toque { acao() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(p.roxo),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("PRA VOCÊ", color = p.roxoTexto, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp)
            Text(titulo, color = p.texto, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(texto, color = p.textoSuave, fontSize = 13.sp, lineHeight = 18.sp)
        }
        Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = p.roxoTexto)
    }
}

@Composable
private fun CartaoKit(
    icone: ImageVector,
    titulo: String,
    descricao: String,
    cor: Color,
    corIcone: Color,
    aoClicar: () -> Unit,
) {
    val p = LocalPaleta.current
    Column(
        Modifier
            .width(158.dp)
            .height(160.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(p.superficie)
            .toque { aoClicar() }
            .padding(16.dp),
    ) {
        Box(
            Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(cor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icone, contentDescription = null, tint = corIcone, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.weight(1f))
        Text(titulo, color = p.texto, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        Text(descricao, color = p.textoSuave, fontSize = 13.sp, lineHeight = 17.sp, maxLines = 2)
    }
}

@Composable
fun Secao(titulo: String, subtitulo: String? = null) {
    val p = LocalPaleta.current
    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 26.dp, bottom = 12.dp)) {
        Text(
            titulo,
            color = p.texto,
            fontSize = 20.sp,
            fontFamily = FonteTitulo,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.3).sp,
        )
        if (subtitulo != null) {
            Text(subtitulo, color = p.textoSuave, fontSize = 13.sp)
        }
    }
}
