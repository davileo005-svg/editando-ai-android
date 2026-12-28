package ai.editando.app.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.core.view.WindowCompat

/**
 * Telas cheias por cima de tudo, na própria janela do app. Antes eram janelas de aviso (Dialog), que no Android novo
 * desciam a altura da barra de cima e cortavam os últimos botões embaixo da barra de gestos.
 */
private class Camadas { val itens = mutableStateListOf<State<@Composable () -> Unit>>() }

private val LocalCamadas = staticCompositionLocalOf<Camadas?> { null }

/** Vai uma vez só, na raiz do app. */
@Composable
fun RaizComCamadas(conteudo: @Composable () -> Unit) {
    val camadas = remember { Camadas() }
    CompositionLocalProvider(LocalCamadas provides camadas) {
        Box(Modifier.fillMaxSize()) {
            // com uma tela por cima, o leitor de tela não anda pelo que ficou escondido atrás
            Box(if (camadas.itens.isEmpty()) Modifier.fillMaxSize() else Modifier.fillMaxSize().clearAndSetSemantics {}, propagateMinConstraints = true) { conteudo() }
            camadas.itens.forEach { camada ->
                key(camada) {
                    // o toque não atravessa para a tela de trás
                    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } }) { camada.value() }
                }
            }
        }
    }
}

/** Mostra [conteudo] em tela cheia enquanto estiver sendo chamado. O Voltar do celular é por conta do conteúdo. */
@Composable
fun TelaPorCima(conteudo: @Composable () -> Unit) {
    val camadas = LocalCamadas.current
    if (camadas == null) {
        conteudo()
        return
    }
    val atual = rememberUpdatedState(conteudo)
    DisposableEffect(camadas) {
        camadas.itens.add(atual)
        onDispose { camadas.itens.remove(atual) }
    }
}

private tailrec fun Context.atividade(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.atividade()
    else -> null
}

/** Nas telas sempre escuras, os ícones das barras do Android ficam claros (e voltam como eram na saída). */
@Composable
fun BarrasClaras() {
    val view = LocalView.current
    DisposableEffect(view) {
        val controle = view.context.atividade()?.window?.let { WindowCompat.getInsetsController(it, view) }
        val cima = controle?.isAppearanceLightStatusBars ?: false
        val baixo = controle?.isAppearanceLightNavigationBars ?: false
        controle?.isAppearanceLightStatusBars = false
        controle?.isAppearanceLightNavigationBars = false
        onDispose {
            controle?.isAppearanceLightStatusBars = cima
            controle?.isAppearanceLightNavigationBars = baixo
        }
    }
}
