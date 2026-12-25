package ai.editando.app.ui

import ai.editando.app.tr

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** O que cada estilo liga por padrão (igual ao PADROES do pipeline.py do PC). */
data class Estilo(
    val id: String,
    val nome: String,
    val descricao: String,
    val cor: Color,
    val pausas: Boolean,
    val acelerar: Boolean,
    val zoom: Boolean,
    val sfx: Boolean,
    val titulo: Boolean,
    val filtro: String,
)

val ESTILOS = listOf(
    Estilo("viral", tr("Viral"), tr("Letra grossa que pula na palavra falada, plano que troca e ritmo rápido"), CorEstilo.Viral, true, true, true, true, false, "vibrante"),
    Estilo("cinematografico", tr("Cinematográfico"), tr("Legenda fina, cor de filme 35 mm, grão e barras de cinema"), CorEstilo.Cinematografico, false, false, true, false, false, "cinema"),
    Estilo("podcast", tr("Podcast"), tr("Frase inteira numa pílula, duas câmeras e voz de estúdio"), CorEstilo.Podcast, true, false, true, false, false, "natural"),
    Estilo("publicitario", tr("Publicitário"), tr("Gancho no começo, palavra na etiqueta, cor de vitrine e chamada no fim"), CorEstilo.Publicitario, true, false, true, true, true, "vibrante"),
    Estilo("clean", tr("Clean"), tr("Letra branca limpa, uma cor suave e imagem que desliza devagar"), CorEstilo.Clean, true, false, false, false, false, "natural"),
)

fun estiloPorId(id: String) = ESTILOS.firstOrNull { it.id == id } ?: ESTILOS.first()

/** Fundo de exemplo (quando ainda não tem vídeo escolhido). */
val FundoExemplo = Brush.verticalGradient(listOf(Color(0xFF2A2633), Color(0xFF121118)))

/**
 * Amostra da legenda de cada estilo, desenhada por cima da prévia.
 * `escala` deixa a amostra pequena (cartões) ou grande (editor).
 */
@Composable
fun BoxScope.AmostraLegenda(estiloId: String, escala: Float = 1f, posicao: String = "baixo") {
    val alinhamento = when (posicao) {
        "cima" -> Alignment.TopCenter
        "meio" -> Alignment.Center
        "esquerda" -> Alignment.CenterStart
        "direita" -> Alignment.CenterEnd
        "meio_baixo" -> androidx.compose.ui.BiasAlignment(0f, 0.3f)
        else -> Alignment.BottomCenter
    }
    val margem = (if (posicao == "meio" || posicao == "meio_baixo") 0 else if (posicao == "esquerda" || posicao == "direita") 10 else 18).dp * escala
    val sombra = Shadow(Color.Black.copy(alpha = 0.85f), Offset(0f, 2f * escala), 6f * escala)
    fun tam(v: Int): TextUnit = (v * escala).sp

    Box(
        Modifier
            .align(alinhamento)
            .fillMaxWidth()
            .padding(horizontal = 10.dp * escala, vertical = margem),
        contentAlignment = Alignment.Center,
    ) {
        when (estiloId) {
            "viral" -> Text(
                buildAnnotatedString {
                    append(tr("ISSO VAI "))
                    withStyle(SpanStyle(color = Color(0xFFFFE600))) { append("MUDAR") }
                },
                color = Color.White,
                fontSize = tam(20),
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                style = TextStyle(shadow = sombra),
            )

            "publicitario" -> Text(
                buildAnnotatedString {
                    append(tr("FRETE "))
                    withStyle(SpanStyle(color = Color(0xFFFF8C00))) { append(tr("GRÁTIS")) }
                    append(tr(" HOJE"))
                },
                color = Color.White,
                fontSize = tam(17),
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                style = TextStyle(shadow = sombra),
            )

            "podcast" -> Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = Color(0xFF4ADE80))) { append(tr("o segredo ")) }
                    append(tr("é começar"))
                },
                color = Color.White,
                fontSize = tam(13),
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .background(Color(0xE6181E26), RoundedCornerShape(8.dp * escala))
                    .padding(horizontal = 10.dp * escala, vertical = 6.dp * escala),
            )

            "cinematografico" -> Text(
                tr("e foi ali que tudo começou"),
                color = Color(0xFFF7F2E8),
                fontSize = tam(12),
                fontFamily = FontFamily.Serif,
                fontStyle = FontStyle.Italic,
                textAlign = TextAlign.Center,
                style = TextStyle(shadow = sombra),
            )

            else -> Text(
                tr("simples e direto ao ponto"),
                color = Color.White,
                fontSize = tam(13),
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                style = TextStyle(shadow = sombra),
            )
        }
    }
}

/** Barras pretas do estilo cinematográfico. */
@Composable
fun BoxScope.BarrasCinema(escala: Float = 1f) {
    Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(14.dp * escala).background(Color.Black))
    Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(14.dp * escala).background(Color.Black))
}

/** Cartão vertical (9:16) com a cara do estilo. */
@Composable
fun CartaoEstilo(estilo: Estilo, ativo: Boolean, modifier: Modifier = Modifier) {
    val p = LocalPaleta.current
    Column(modifier) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(FundoExemplo, RoundedCornerShape(18.dp))
                .then(
                    if (ativo) Modifier.border(2.5.dp, estilo.cor, RoundedCornerShape(18.dp))
                    else Modifier
                ),
        ) {
            if (estilo.id == "cinematografico") BarrasCinema(0.8f)
            AmostraLegenda(estilo.id, escala = 0.62f)
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .background(estilo.cor, RoundedCornerShape(50))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(estilo.nome, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        Text(
            estilo.descricao,
            color = if (ativo) p.texto else p.textoSuave,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            maxLines = 2,
            minLines = 2,
            modifier = Modifier.padding(top = 6.dp, start = 2.dp, end = 2.dp),
        )
    }
}
