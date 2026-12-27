package ai.editando.app

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first

/** O app está na frente, com a tela ligada? */
object AppNaTela {
    val visivel = MutableStateFlow(true)
    val agora: Boolean get() = visivel.value

    /** Espera a pessoa voltar para o app. */
    suspend fun esperar() { visivel.first { it } }
}

/**
 * Enquanto o app ouve a fala, junta ou exporta, segura o processo acordado. Sem isso, quando a tela apaga ou a
 * pessoa vai para outro aplicativo, o Android congela o app no meio do trabalho e, na volta, tudo parecia travado.
 */
object Trabalho {
    private const val NOME = "trabalho_em_andamento"
    private val abertos = AtomicInteger(0)
    val andando: Boolean get() = abertos.get() > 0

    fun comecar(ctx: Context) {
        if (abertos.getAndIncrement() > 0) return
        try {
            WorkManager.getInstance(ctx.applicationContext)
                .enqueueUniqueWork(NOME, ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<SegurarAcordado>().build())
        } catch (_: Throwable) {
        }
    }

    fun terminar() { if (abertos.decrementAndGet() < 0) abertos.set(0) }
}

/** Não faz nada além de existir enquanto há trabalho: é o que impede o Android de congelar o app. */
class SegurarAcordado(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        while (Trabalho.andando && !isStopped) delay(400)
        return Result.success()
    }
}
