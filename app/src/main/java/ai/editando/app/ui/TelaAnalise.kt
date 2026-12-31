package ai.editando.app.ui

import androidx.compose.runtime.produceState
import android.net.Uri
import android.media.MediaMetadataRetriever
import android.graphics.Bitmap
import ai.editando.app.tr
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

private val VerdeBom = Color(0xFF3FCF8E)
private val AmareloArruma = Color(0xFFFFC24B)

/** "Análise de viral": o app assiste o vídeo pronto e conta o que viu. */
@Composable
fun TelaAnalise(video: VideoSalvo, aoArrumar: (() -> Unit)?, aoVoltar: () -> Unit) {
    val ctx = LocalContext.current
    var laudo by remember(video.uri) { mutableStateOf<LaudoViral?>(null) }
    var fase by remember { mutableStateOf(0) }
    var quanto by remember { mutableFloatStateOf(0f) }
    var falhou by remember { mutableStateOf(false) }
    LaunchedEffect(video.uri) {
        val inicio = System.currentTimeMillis()
        val l = withContext(Dispatchers.IO) { try { AnaliseViral.analisar(ctx, video, { f, p -> fase = f; quanto = p }, { !isActive }) } catch (_: Throwable) { null } }
        // rápido demais parece que ninguém olhou, e a lista aparece num pulo
        delay((900 - (System.currentTimeMillis() - inicio)).coerceAtLeast(0))
        if (l == null) falhou = true else laudo = l
    }
    val capa by produceState<Bitmap?>(null, video.uri) {
        value = withContext(Dispatchers.IO) {
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(ctx, Uri.parse(video.uri))
                r.getFrameAtTime(1_000_000)
            } catch (_: Exception) {
                null
            } finally {
                try { r.release() } catch (_: Exception) {}
            }
        }
    }
    LaudoNaTela(laudo, fase, quanto, falhou, aoArrumar, aoVoltar, capa)
}

/** Só desenha (a Vitrine abre com dados de exemplo). */
@Composable
fun LaudoNaTela(laudo: LaudoViral?, fase: Int, quanto: Float, falhou: Boolean, aoArrumar: (() -> Unit)?, aoVoltar: () -> Unit, capa: Bitmap? = null) {
    BackHandler(onBack = aoVoltar)
    MoldeEdicao(tr("Análise de viral"), aoVoltar, rodape = {
        if (laudo != null && aoArrumar != null && laudo.arrumar.isNotEmpty()) BotaoEdicao(tr("Voltar e arrumar"), LilasMarca, TintaNoLilas, null, Modifier.fillMaxWidth().padding(vertical = 10.dp).heightIn(min = 56.dp)) { aoArrumar() }
    }) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            // esperando, o conteúdo fica no meio; com o resultado, a lista começa em cima
            verticalArrangement = if (laudo == null && !falhou) Arrangement.Center else Arrangement.Top,
        ) {
            if (falhou) {
                Text(tr("Não consegui abrir este vídeo para olhar. Ele pode ter sido apagado da galeria."), color = Color.White, fontSize = 17.sp, lineHeight = 24.sp, modifier = Modifier.padding(top = 30.dp))
                return@Column
            }
            if (laudo == null) {
                if (capa != null) Box(Modifier.padding(top = 16.dp)) { CapaDoVideo(capa, 0.34f) }
                Assistindo(fase, quanto)
                return@Column
            }
            val bons = laudo.bons
            val arrumar = laudo.arrumar
            Text(
                when {
                    arrumar.isEmpty() -> tr("Não achei nada para arrumar.")
                    arrumar.size == 1 -> tr("Achei 1 coisa para arrumar.")
                    else -> tr("Achei {0} coisas para arrumar.", arrumar.size)
                },
                color = Color.White, fontSize = 27.sp, lineHeight = 32.sp, fontFamily = FonteTitulo, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                (if (bons.isEmpty()) "" else if (bons.size == 1) tr("E 1 coisa já está boa.") + " " else tr("E {0} coisas já estão boas.", bons.size) + " ") +
                    tr("Nenhum aplicativo sabe se um vídeo vai viralizar: isto é o que dá para medir no seu."),
                color = Color(0xFFC9CDD2), fontSize = 15.sp, lineHeight = 21.sp, modifier = Modifier.padding(top = 6.dp, bottom = 10.dp),
            )
            var ordem = 0
            if (arrumar.isNotEmpty()) {
                Cabeca(tr("Para arrumar"), AmareloArruma)
                for (a in arrumar) LinhaAchado(a, laudo, ordem++)
            }
            if (bons.isNotEmpty()) {
                Cabeca(tr("O que já está bom"), VerdeBom)
                for (a in bons) LinhaAchado(a, laudo, ordem++)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun Cabeca(texto: String, cor: Color) {
    Row(Modifier.padding(top = 18.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(cor))
        Spacer(Modifier.width(8.dp))
        Text(texto, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

/** Uma linha do laudo. Entram uma atrás da outra, como se o app estivesse contando. */
@Composable
private fun LinhaAchado(a: Achado, laudo: LaudoViral, ordem: Int) {
    val entra = remember { Animatable(0f) }
    LaunchedEffect(Unit) { delay(ordem * 70L); entra.animateTo(1f, tween(320, easing = FastOutSlowInEasing)) }
    val cor = if (a.bom) VerdeBom else AmareloArruma
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp).graphicsLayer { alpha = entra.value; translationY = (1f - entra.value) * 36f }
            .clip(RoundedCornerShape(16.dp)).background(Color(0xFF26282C)).padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val foto = if (a.hora >= 0) laudo.fotos[a.hora.toInt()] else null
        if (foto != null) Box(Modifier.width(54.dp).height(80.dp).clip(RoundedCornerShape(9.dp)).background(Color.Black)) {
            Image(foto.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            Text(relogioCurto(a.hora), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.BottomStart).padding(4.dp).clip(RoundedCornerShape(5.dp)).background(Color(0xB3000000)).padding(horizontal = 5.dp, vertical = 1.dp))
        } else Box(Modifier.size(34.dp).clip(CircleShape).background(cor.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
            Icon(if (a.bom) Icons.Outlined.Check else Icons.Outlined.Build, contentDescription = null, tint = cor, modifier = Modifier.size(18.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(a.titulo, color = Color.White, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold)
            Text(a.texto, color = Color(0xFFC9CDD2), fontSize = 15.sp, lineHeight = 21.sp, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

@Composable
private fun Assistindo(fase: Int, quanto: Float) {
    val passos = listOf(tr("Ouvindo o som"), tr("Assistindo a imagem"), tr("Juntando o que eu vi"))
    val p by animateFloatAsState(quanto, tween(400), label = "analise")
    Column(Modifier.fillMaxWidth().padding(top = 28.dp, bottom = 16.dp)) {
        Text(tr("Estou assistindo o seu vídeo inteiro."), color = Color.White, fontSize = 24.sp, lineHeight = 29.sp, fontFamily = FonteTitulo, fontWeight = FontWeight.ExtraBold)
        Box(Modifier.fillMaxWidth().padding(vertical = 20.dp).height(10.dp).clip(CircleShape).background(Color(0xFF2C2F33))) {
            Box(Modifier.fillMaxWidth(p.coerceIn(0.02f, 1f)).fillMaxHeight().clip(CircleShape).background(LilasMarca))
        }
        passos.forEachIndexed { i, s ->
            Row(Modifier.heightIn(min = 38.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                    if (i < fase) Icon(Icons.Outlined.Check, contentDescription = null, tint = LilasMarca) else Box(Modifier.size(8.dp).clip(CircleShape).background(if (i == fase) LilasMarca else Color(0xFF6B7078)))
                }
                Spacer(Modifier.width(12.dp))
                Text(s, color = if (i > fase) Color(0xFFA4A9B0) else Color.White, fontSize = 17.sp, fontWeight = if (i == fase) FontWeight.Bold else FontWeight.Medium)
            }
        }
    }
}
