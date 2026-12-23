package ai.editando.app

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.UpdateAvailability

/**
 * Atualização por dentro do app, com o serviço oficial da Play Store.
 * Ao abrir, pergunta à loja se há versão nova; se houver, o app mostra o aviso
 * e, no toque, a loja baixa e instala sem a pessoa procurar link nenhum.
 * Só funciona em app instalado pela Play Store (fora dela, simplesmente não aparece nada).
 */
class AtualizacaoPlay(
    private val tela: Activity,
    private val lancador: ActivityResultLauncher<IntentSenderRequest>,
) {
    private val loja = AppUpdateManagerFactory.create(tela.applicationContext)

    /** Há versão nova e o aviso deve aparecer. */
    var disponivel by mutableStateOf(false)
        private set

    fun conferir() {
        loja.appUpdateInfo.addOnSuccessListener { info ->
            when (info.updateAvailability()) {
                // A atualização já tinha começado e a pessoa saiu no meio: continua.
                UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS -> abrir(info)
                UpdateAvailability.UPDATE_AVAILABLE -> if (podeAvisar()) disponivel = true
                else -> disponivel = false
            }
        }
    }

    fun atualizar() {
        dispensar()
        loja.appUpdateInfo
            .addOnSuccessListener { abrir(it) }
            .addOnFailureListener { abrirLoja() }
    }

    fun dispensar() {
        disponivel = false
        dispensadoEm = SystemClock.elapsedRealtime()
    }

    private fun abrir(info: AppUpdateInfo) {
        if (tela.isFinishing || tela.isDestroyed) return
        val abriu = info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) && try {
            loja.startUpdateFlowForResult(info, lancador, AppUpdateOptions.newBuilder(AppUpdateType.IMMEDIATE).build())
        } catch (_: Exception) {
            false
        }
        if (!abriu) abrirLoja()
    }

    /** Plano B: a página do app na Play Store, onde fica o botão "Atualizar". */
    private fun abrirLoja() {
        val id = tela.packageName
        for (link in listOf("market://details?id=$id", "https://play.google.com/store/apps/details?id=$id")) {
            try {
                tela.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)))
                return
            } catch (_: Exception) {
            }
        }
    }

    private companion object {
        /** Quem tocou em "Agora não" só vê o aviso de novo ao reabrir o app ou depois de 6 horas. */
        const val ESPERA = 6 * 60 * 60 * 1000L
        var dispensadoEm = 0L

        fun podeAvisar() = dispensadoEm == 0L || SystemClock.elapsedRealtime() - dispensadoEm > ESPERA
    }
}
