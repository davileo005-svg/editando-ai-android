package ai.editando.app

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import java.io.File
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.system.exitProcess

/**
 * Relatório de erro sem servidor: quando o app fecha sozinho (ou o Android fecha o app),
 * o motivo fica guardado no aparelho. Na próxima abertura o app pergunta se o cliente quer
 * mandar o relatório para o suporte pelo WhatsApp ou e-mail. Nada é enviado sem o cliente tocar.
 * O relatório nunca leva o vídeo, a fala nem o e-mail: só aparelho, versão e o erro técnico.
 */
object Erros {
    private const val ARQUIVO = "ultimo_erro.txt"
    private const val ANOTACAO = "ultimo_problema.txt"
    private const val PREFS = "erros"
    private const val K_VISTO = "saidas_vistas_ate"
    const val WHATSAPP = "5561993985303"
    const val EMAIL = "editando.ai.00@gmail.com"

    /** Chamar uma vez ao abrir o app. */
    fun instalar(ctx: Context) {
        val app = ctx.applicationContext
        val anterior = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            try {
                salvar(app, montar(app, "O app fechou sozinho", pilha(e)))
            } catch (_: Throwable) {
            }
            if (anterior != null) anterior.uncaughtException(t, e) else exitProcess(10)
        }
        // Na primeira vez, não conta as saídas antigas (de antes desta versão).
        val p = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!p.contains(K_VISTO)) p.edit().putLong(K_VISTO, System.currentTimeMillis()).apply()
    }

    /** Erro que não fechou o app (ex.: exportação que falhou). Devolve o texto do relatório. */
    fun registrar(ctx: Context, titulo: String, detalhe: String, e: Throwable? = null): String {
        val texto = montar(ctx, titulo, detalhe + (e?.let { "\n\n" + pilha(it) } ?: ""))
        return texto
    }

    /**
     * Problema que o app mostrou na tela sem fechar (ex.: a prévia não apareceu). Fica guardado no aparelho, sem o aviso
     * de "o app fechou", e vai junto quando a pessoa toca em relatar um problema. O motivo não leva dado pessoal.
     */
    fun anotar(ctx: Context, motivo: String) {
        try {
            File(ctx.filesDir, ANOTACAO).writeText(montar(ctx, "Problema na tela", motivo))
        } catch (e: java.io.IOException) {
            android.util.Log.w("Erros", "não deu para anotar: $motivo", e)
        }
    }

    /** O último problema anotado (vazio se não houve). */
    fun anotado(ctx: Context): String {
        val f = File(ctx.filesDir, ANOTACAO)
        return try { if (f.exists()) f.readText() else "" } catch (e: java.io.IOException) { "" }
    }

    /** Relatório esperando para ser enviado, se houver. */
    fun pendente(ctx: Context): String? {
        val f = File(ctx.filesDir, ARQUIVO)
        if (f.exists()) return try { f.readText() } catch (_: Exception) { null }
        return saidaDoSistema(ctx)
    }

    fun limpar(ctx: Context) {
        File(ctx.filesDir, ARQUIVO).delete()
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong(K_VISTO, System.currentTimeMillis()).apply()
    }

    fun enviarWhatsApp(ctx: Context, relatorio: String) {
        // O link do WhatsApp aceita um texto limitado: vai o começo do relatório.
        val texto = "Olá! O Editando.ai deu um erro. Segue o relatório:\n\n" + relatorio.take(1500)
        val uri = Uri.parse("https://wa.me/$WHATSAPP?text=" + URLEncoder.encode(texto, "UTF-8"))
        abrir(ctx, Intent(Intent.ACTION_VIEW, uri))
    }

    fun enviarEmail(ctx: Context, relatorio: String) {
        val i = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
            putExtra(Intent.EXTRA_EMAIL, arrayOf(EMAIL))
            putExtra(Intent.EXTRA_SUBJECT, "Relatório de erro do Editando.ai")
            putExtra(Intent.EXTRA_TEXT, "Olá! O Editando.ai deu um erro. Segue o relatório:\n\n" + relatorio.take(8000))
        }
        abrir(ctx, i)
    }

    private fun abrir(ctx: Context, i: Intent) {
        try {
            ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
        }
    }

    private fun salvar(ctx: Context, texto: String) {
        File(ctx.filesDir, ARQUIVO).writeText(texto)
    }

    private fun pilha(e: Throwable): String = e.stackTraceToString().lines().take(45).joinToString("\n")

    fun montar(ctx: Context, titulo: String, detalhe: String): String {
        val versao = try {
            val pi = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
            val codigo = if (Build.VERSION.SDK_INT >= 28) pi.longVersionCode else @Suppress("DEPRECATION") pi.versionCode.toLong()
            "${pi.versionName} ($codigo)"
        } catch (_: Exception) {
            "?"
        }
        val data = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("pt", "BR")).format(Date())
        val memoria = try {
            val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val mi = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
            "${mi.totalMem / (1024 * 1024)} MB"
        } catch (_: Exception) {
            "?"
        }
        return buildString {
            append("== Relatório de erro ==\n")
            append(titulo).append('\n')
            append("Versão do app: ").append(versao).append('\n')
            append("Aparelho: ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append('\n')
            append("Android: ").append(Build.VERSION.RELEASE).append(" (API ").append(Build.VERSION.SDK_INT).append(")\n")
            append("Memória: ").append(memoria).append('\n')
            append("Data: ").append(data).append("\n\n")
            append(detalhe)
        }
    }

    /** Erros que o próprio Android registrou (fechamento por falta de memória, travamento, erro nativo). */
    private fun saidaDoSistema(ctx: Context): String? {
        if (Build.VERSION.SDK_INT < 30) return null
        return try {
            val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val visto = p.getLong(K_VISTO, System.currentTimeMillis())
            val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val s = am.getHistoricalProcessExitReasons(ctx.packageName, 0, 5)
                .firstOrNull { it.timestamp > visto && motivo(it.reason) != null && !fechamentoNormal(it) } ?: return null
            var detalhe = "Motivo do Android: ${motivo(s.reason)}\n" +
                "O app estava: ${if (s.importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_VISIBLE) "aberto na tela" else "trabalhando em segundo plano"}\n" +
                "Memória usada pelo app: ${s.pss / 1024} MB\n${s.description ?: ""}"
            if (s.reason == ApplicationExitInfo.REASON_ANR) {
                val trace = try {
                    s.traceInputStream?.bufferedReader()?.use { r -> r.lineSequence().take(60).joinToString("\n") }
                } catch (_: Exception) { null }
                if (trace != null) detalhe += "\n\n$trace"
            }
            montar(ctx, "O Android fechou o app", detalhe)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Quando o app está fechado ou minimizado, o Android pode encerrá-lo para liberar memória
     * para outros apps. Isso é normal (não é erro do app) e não deve virar relatório.
     */
    private fun fechamentoNormal(s: ApplicationExitInfo): Boolean =
        s.reason == ApplicationExitInfo.REASON_LOW_MEMORY &&
            s.importance > ActivityManager.RunningAppProcessInfo.IMPORTANCE_PERCEPTIBLE

    private fun motivo(r: Int): String? = when (r) {
        ApplicationExitInfo.REASON_CRASH_NATIVE -> "erro no motor de legenda ou de vídeo (nativo)"
        ApplicationExitInfo.REASON_ANR -> "o app parou de responder"
        ApplicationExitInfo.REASON_LOW_MEMORY -> "falta de memória no aparelho"
        ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> "uso excessivo do aparelho"
        ApplicationExitInfo.REASON_INITIALIZATION_FAILURE -> "falha ao iniciar"
        else -> null
    }
}
