package ai.editando.app.ui

import ai.editando.app.tr

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.editando.app.Whisper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Baixa a legenda precisa (reconhecimento de voz) logo depois do login, sem a pessoa precisar escolher. */
class PreparoLegenda {
    var estado by mutableStateOf("pronto") // "baixando", "erro" ou "pronto"
    var progresso by mutableFloatStateOf(0f)

    @Composable
    fun Faixa() {
        val p = LocalPaleta.current
        AnimatedVisibility(
            visible = estado != "pronto",
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(p.roxoClaro)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Text(
                    if (estado == "erro") tr("Sem internet para preparar a legenda. Vamos tentar de novo sozinhos.")
                    else tr("Preparando a legenda precisa… {0}%", (progresso * 100).toInt()),
                    color = p.texto,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                if (estado == "baixando") {
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { progresso },
                        color = p.roxo,
                        trackColor = p.borda,
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(50)),
                    )
                    Text(
                        tr("Só desta vez (cerca de 190 MB). Dá para ir usando o app."),
                        color = p.textoSuave,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun rememberPreparoLegenda(): PreparoLegenda {
    val ctx = LocalContext.current.applicationContext
    val preparo = remember { PreparoLegenda() }
    LaunchedEffect(Unit) {
        var espera = 20_000L
        while (!Whisper.modeloPronto(ctx)) {
            preparo.estado = "baixando"
            val ok = withContext(Dispatchers.IO) {
                try {
                    Whisper.prepararModelo(ctx) { preparo.progresso = it }
                    true
                } catch (_: Throwable) {
                    false
                }
            }
            if (ok) break
            preparo.estado = "erro"
            delay(espera)
            espera = (espera * 2).coerceAtMost(5 * 60_000L)
        }
        preparo.estado = "pronto"
    }
    return preparo
}
