package ai.editando.app.ui

import ai.editando.app.tr
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Um recado no meio da prévia, com o vídeo escurecido atrás: impossível não ver, e o vídeo continua aparecendo. */
@Composable
private fun RecadoNaPrevia(titulo: String, texto: String, emCima: (@Composable () -> Unit)? = null) {
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)).padding(8.dp).semantics { liveRegion = LiveRegionMode.Polite },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.widthIn(max = 230.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xF21F2123)).padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (emCima != null) {
                emCima()
                Spacer(Modifier.height(10.dp))
            }
            Text(titulo, color = Color.White, fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(3.dp))
            Text(texto, color = Color(0xFFD5D8DD), fontSize = 13.sp, lineHeight = 17.sp, textAlign = TextAlign.Center)
        }
    }
}

/** O app está olhando o vídeo para achar o rosto. [parte] vai de 0 a 1; em 0 a procura ainda vai começar. */
@Composable
internal fun AvisoRosto(parte: Float) {
    val cor = LocalPaleta.current.roxo
    val anda by animateFloatAsState(parte.coerceIn(0f, 1f), tween(250), label = "rosto")
    val roda by rememberInfiniteTransition(label = "roda").animateFloat(0f, 360f, infiniteRepeatable(tween(1100, easing = LinearEasing)), label = "volta")
    RecadoNaPrevia(tr("Carregando o rosto"), tr("Espere um momento")) {
        Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val g = 4.5.dp.toPx()
                val canto = Offset(g / 2, g / 2)
                val lado = Size(size.width - g, size.height - g)
                drawArc(Color(0xFF4A4E55), 0f, 360f, false, canto, lado, style = Stroke(g))
                // enquanto não tem quanto mostrar, um pedaço do anel fica girando
                if (anda < 0.02f) drawArc(cor, roda, 80f, false, canto, lado, style = Stroke(g, cap = StrokeCap.Round))
                else drawArc(cor, -90f, 360f * anda, false, canto, lado, style = Stroke(g, cap = StrokeCap.Round))
            }
            if (anda >= 0.02f) Text("${(anda * 100).toInt()}%", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
internal fun AvisoSemRosto() = RecadoNaPrevia(tr("Não achei um rosto neste vídeo"), tr("A câmera vai ficar parada."))
