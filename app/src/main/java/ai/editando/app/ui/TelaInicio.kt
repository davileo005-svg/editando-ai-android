package ai.editando.app.ui

import ai.editando.app.tr

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material.icons.outlined.CropRotate
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.editando.app.Preferencias

/**
 * Tela inicial, simples de propósito:
 *  1. Um botão principal só: "Editar um vídeo".
 *  2. Até a pessoa fazer o primeiro vídeo, um cartão do tutorial de 3 passos
 *     (que também abre sozinho na primeira vez).
 *  3. Ferramentas extras numa lista limpa.
 *  4. Os vídeos recentes.
 */
@Composable
fun TelaInicio(
    prefs: Preferencias,
    email: String,
    aoCriar: (estilo: String, ferramenta: Ferramenta?) -> Unit,
    aoVerHistorico: () -> Unit,
    aoAbrirKit: (Kit) -> Unit,
    aoAbrirConta: () -> Unit,
    aoContinuar: (rascunho: String) -> Unit,
) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    val nome = prefs.texto("perfil_nome", "")
    val estilo = prefs.texto("estilo_padrao", "viral")
    val semVideos = remember { Historico.listar(ctx).isEmpty() }
    var tutorial by rememberSaveable { mutableStateOf(semVideos && !prefs.ligado("tutorial_visto", false)) }
    val comecar = { aoCriar(estilo, null) }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxHeight()
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 28.dp),
        ) {
            // Topo: logo + avatar
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 14.dp)
                    .entrada(0, 20f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Logo(34.dp)
                Spacer(Modifier.width(10.dp))
                Text(
                    "Editando.ai",
                    color = p.texto,
                    fontSize = 18.sp,
                    fontFamily = FonteTitulo,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.3).sp,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    Modifier
                        .size(40.dp)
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
                        fontSize = 16.sp,
                    )
                }
            }

            // Título
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontFamily = FonteSerifa, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Normal, letterSpacing = 0.sp)) {
                        append(if (nome.isNotBlank()) tr("Bora, {0}.", nome.trim().split(" ").first()) else "Grave.")
                    }
                    append(tr("\nA gente "))
                    withStyle(SpanStyle(color = p.roxoTexto)) { append("edita.") }
                },
                color = p.texto,
                fontSize = 38.sp,
                lineHeight = 42.sp,
                fontFamily = FonteTitulo,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-1).sp,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp).entrada(60),
            )

            // Cartão principal
            Column(
                Modifier
                    .padding(horizontal = 16.dp, vertical = 18.dp)
                    .entrada(120)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(p.superficie)
                    .border(1.dp, p.borda, RoundedCornerShape(28.dp))
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CelularDemo(Modifier.height(250.dp))
                Spacer(Modifier.height(18.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(p.roxo)
                        .toque { comecar() },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(tr("Editar vídeos e fotos"), color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    tr("Um vídeo seu falando, ou vários vídeos e fotos juntos. Legenda, cortes, transições e música saem prontos."),
                    color = p.textoSuave,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    textAlign = TextAlign.Center,
                )
            }

            // O que ficou pela metade
            FaixaRascunhos(aoAbrir = aoContinuar)
            Spacer(Modifier.height(18.dp))

            // Tutorial (até o primeiro vídeo)
            if (semVideos) {
                Row(
                    Modifier
                        .padding(horizontal = 16.dp)
                        .entrada(180)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(p.roxoClaro)
                        .toque { tutorial = true }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.PlayCircle, contentDescription = null, tint = p.roxoTexto, modifier = Modifier.size(30.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(tr("Seu primeiro vídeo em 3 passos"), color = p.texto, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(tr("Leva menos de 1 minuto pra entender"), color = p.textoSuave, fontSize = 13.sp)
                    }
                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = p.roxoTexto)
                }
            }

            // Para viralizar: radar de trends e dicas
            Secao(tr("Para viralizar"))
            Column(
                Modifier
                    .padding(horizontal = 16.dp)
                    .entrada(200)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(p.superficie)
                    .border(1.dp, p.borda, RoundedCornerShape(22.dp)),
            ) {
                LinhaKit(Icons.Outlined.Whatshot, tr("Radar de trends"), tr("O que está bombando no TikTok, Reels, Shorts e Kwai"), Color(0xFFFF3D6E), Color.White) { aoAbrirKit(Kit.Radar) }
            }

            // Ferramentas extras
            Secao(tr("Ferramentas extras"))
            Column(
                Modifier
                    .padding(horizontal = 16.dp)
                    .entrada(240)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(p.superficie)
                    .border(1.dp, p.borda, RoundedCornerShape(22.dp)),
            ) {
                LinhaKit(Icons.Outlined.Bolt, tr("Nota do gancho"), tr("Seus 3 primeiros segundos prendem?"), p.destaque, p.sobreDestaque) { aoAbrirKit(Kit.Gancho) }
                LinhaFina()
                LinhaKit(Icons.Outlined.GraphicEq, tr("Separar voz e música"), tr("Tire a música de fundo ou a voz"), Color(0xFF2DD4BF), PretoMarca) { aoAbrirKit(Kit.Separador) }
                LinhaFina()
                LinhaKit(Icons.Outlined.SwapHoriz, tr("Conversor"), tr("Vídeo para MP3, vídeo leve ou GIF"), Color(0xFFFF8A3D), PretoMarca) { aoAbrirKit(Kit.Conversor) }
                LinhaFina()
                LinhaKit(Icons.Outlined.EmojiEmotions, tr("Figurinhas"), tr("Foto ou vídeo vira figurinha do WhatsApp"), Color(0xFF25D366), PretoMarca) { aoAbrirKit(Kit.Figurinhas) }
            }

            // Recentes
            Secao(tr("Recentes"))
            RecentesInicio(aoVerHistorico)
        }

        if (tutorial) {
            TutorialPrimeiroVideo(
                aoFechar = {
                    prefs.mudar("tutorial_visto", true)
                    tutorial = false
                },
                aoComecar = {
                    prefs.mudar("tutorial_visto", true)
                    tutorial = false
                    comecar()
                },
            )
        }
    }
}

@Composable
private fun LinhaFina() {
    val p = LocalPaleta.current
    Box(Modifier.padding(start = 70.dp).fillMaxWidth().height(1.dp).background(p.borda))
}

@Composable
private fun LinhaKit(
    icone: ImageVector,
    titulo: String,
    descricao: String,
    cor: Color,
    corIcone: Color,
    aoClicar: () -> Unit,
) {
    val p = LocalPaleta.current
    Row(
        Modifier
            .fillMaxWidth()
            .toque { aoClicar() }
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(cor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icone, contentDescription = null, tint = corIcone, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(titulo, color = p.texto, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(descricao, color = p.textoSuave, fontSize = 13.sp, maxLines = 1)
        }
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = p.textoSuave)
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

// ====================================================================== tutorial

private data class Passo(val numero: String, val titulo: String, val texto: String)

private val PASSOS = listOf(
    Passo(
        "1", tr("Escolha o seu vídeo"),
        tr("Grave você falando, olhando pra câmera, de até 3 minutos. Toque em \"Editar vídeos e fotos\" e escolha na galeria. Pode marcar vários de uma vez, com fotos também."),
    ),
    Passo(
        "2", tr("O app edita sozinho"),
        tr("Em poucos segundos sai com legenda, cortes nas pausas, zoom e animações. Quer mudar algo? É só tocar nas ferramentas embaixo."),
    ),
    Passo(
        "3", tr("Exporte e poste"),
        tr("Toque em Exportar. O vídeo vai pra sua galeria, pronto pra postar no Reels e no TikTok."),
    ),
)

/** Tutorial de 3 passos para fazer o primeiro vídeo. */
@Composable
fun TutorialPrimeiroVideo(aoFechar: () -> Unit, aoComecar: () -> Unit) {
    val p = LocalPaleta.current
    var i by rememberSaveable { mutableIntStateOf(0) }
    val ultimo = i == PASSOS.lastIndex
    Column(
        Modifier
            .fillMaxSize()
            .background(p.fundo)
            .toque { }
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 14.dp),
    ) {
        // Topo: progresso + pular
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PASSOS.indices.forEach { k ->
                    Box(
                        Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (k <= i) p.roxo else p.superficie2),
                    )
                }
            }
            Spacer(Modifier.width(16.dp))
            Text(
                tr("Pular"),
                color = p.textoSuave,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).toque { aoFechar() }.padding(8.dp),
            )
        }

        AnimatedContent(
            targetState = i,
            transitionSpec = {
                val frente = targetState > initialState
                (slideInHorizontally(tween(380, easing = FastOutSlowInEasing)) { if (frente) it / 3 else -it / 3 } + fadeIn(tween(300)))
                    .togetherWith(slideOutHorizontally(tween(300)) { if (frente) -it / 3 else it / 3 } + fadeOut(tween(200)))
            },
            modifier = Modifier.weight(1f),
            label = "passo",
        ) { k ->
            Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                // O desenho encolhe conforme o espaço que sobra: o texto nunca fica atrás do botão.
                BoxWithConstraints(
                    Modifier.weight(1f, fill = false).fillMaxWidth().heightIn(max = 300.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val escala = (maxHeight / 300.dp).coerceIn(0f, 1f)
                    if (escala > 0.25f) {
                        Box(
                            Modifier.requiredHeight(300.dp).graphicsLayer { scaleX = escala; scaleY = escala },
                            contentAlignment = Alignment.Center,
                        ) {
                            when (k) {
                                0 -> IlustraEscolher()
                                1 -> CelularDemo(Modifier.height(290.dp))
                                else -> IlustraPronto()
                            }
                        }
                    }
                }
                Column(Modifier.verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(18.dp))
                Text(
                    tr("PASSO {0} DE 3", PASSOS[k].numero),
                    color = p.roxoTexto,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    PASSOS[k].titulo,
                    color = p.texto,
                    fontSize = 30.sp,
                    lineHeight = 34.sp,
                    fontFamily = FonteTitulo,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.6).sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    PASSOS[k].texto,
                    color = p.textoSuave,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
                Spacer(Modifier.height(16.dp))
                }
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .height(58.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(p.roxo)
                .toque { if (ultimo) aoComecar() else i++ },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (ultimo) tr("Fazer meu primeiro vídeo") else tr("Próximo"),
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }
        if (i > 0) {
            Text(
                tr("Voltar"),
                color = p.textoSuave,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .toque { i-- }
                    .padding(10.dp),
            )
        } else {
            Spacer(Modifier.height(44.dp))
        }
    }
}

/** Passo 1: a galeria com um vídeo sendo escolhido. */
@Composable
private fun IlustraEscolher() {
    val p = LocalPaleta.current
    val t = rememberInfiniteTransition(label = "escolher")
    val pulso by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart), label = "pulso")
    Box(
        Modifier
            .height(290.dp)
            .aspectRatio(9f / 16f)
            .clip(RoundedCornerShape(26.dp))
            .background(p.superficie)
            .border(1.5.dp, p.borda, RoundedCornerShape(26.dp))
            .padding(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(tr("Galeria"), color = p.texto, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 4.dp))
            repeat(4) { linha ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(3) { col ->
                        val escolhido = linha == 1 && col == 1
                        Box(
                            Modifier
                                .weight(1f)
                                .aspectRatio(0.8f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (escolhido) p.roxo else p.superficie2)
                                .graphicsLayer {
                                    if (escolhido) {
                                        val s = 1f + 0.08f * kotlin.math.sin(pulso * 2f * Math.PI.toFloat())
                                        scaleX = s; scaleY = s
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (escolhido) Icon(Icons.Outlined.VideoLibrary, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
        // dedinho tocando
        Box(
            Modifier
                .align(Alignment.Center)
                .padding(start = 34.dp, top = 30.dp)
                .size(30.dp)
                .graphicsLayer {
                    val s = 1f + 0.5f * pulso
                    scaleX = s; scaleY = s
                    alpha = 1f - pulso
                }
                .clip(CircleShape)
                .background(p.roxoTexto.copy(alpha = 0.5f)),
        )
    }
}

/** Passo 3: vídeo pronto e salvo. */
@Composable
private fun IlustraPronto() {
    val p = LocalPaleta.current
    val t = rememberInfiniteTransition(label = "pronto")
    val sobe by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "sobe")
    Box(contentAlignment = Alignment.Center) {
        CelularDemo(Modifier.height(290.dp), frases = listOf(tr("PRONTO PRA"), "POSTAR"))
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 26.dp)
                .graphicsLayer { translationY = -10f * sobe }
                .clip(RoundedCornerShape(50))
                .background(p.destaque)
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = p.sobreDestaque, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(tr("Salvo na galeria"), color = p.sobreDestaque, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
        }
        Icon(
            Icons.Outlined.AutoAwesome,
            contentDescription = null,
            tint = p.destaque,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 6.dp)
                .size(28.dp)
                .graphicsLayer { rotationZ = 20f * sobe },
        )
    }
}
