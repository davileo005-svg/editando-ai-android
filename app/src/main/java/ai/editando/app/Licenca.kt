package ai.editando.app

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.UUID

/**
 * Verificação da licença, igual ao app de PC (licenca.py):
 * pergunta à função `verificar-licenca` do Supabase se o e-mail da compra
 * na Hotmart está ativo, junto com o código da compra (HP...).
 * Sem internet, aceita a última verificação boa por até [DIAS_OFFLINE] dias.
 */
class Licenca(context: Context) {

    /** Bloqueio temporário do servidor depois de muitas tentativas erradas. */
    private class Bloqueado(mensagem: String) : IOException(mensagem)

    private val appContext = context.applicationContext

    sealed class Resultado {
        data object Ok : Resultado()
        data class CodigoNecessario(val mensagem: String) : Resultado()
        data class Invalida(val mensagem: String) : Resultado()
        data class SemConexao(val mensagem: String) : Resultado()
    }

    private val prefs = context.getSharedPreferences("licenca", Context.MODE_PRIVATE)

    val emailSalvo: String get() = prefs.getString(K_EMAIL, "") ?: ""
    private val codigoSalvo: String get() = prefs.getString(K_CODIGO, "") ?: ""
    private val ultimoOk: Long get() = prefs.getLong(K_ULTIMO_OK, 0L)

    /** Tem uma sessão guardada neste aparelho? */
    val temSessao: Boolean get() = emailSalvo.isNotBlank() && codigoSalvo.isNotBlank()

    /** A última verificação boa ainda vale para usar sem internet? */
    val dentroDoPrazoOffline: Boolean
        get() = System.currentTimeMillis() - ultimoOk <= DIAS_OFFLINE * 86_400_000L

    fun sair() {
        // Libera este celular na compra (limite de aparelhos), sem travar a tela.
        val email = emailSalvo
        val codigo = codigoSalvo
        if (email.isNotBlank() && codigo.isNotBlank()) {
            Thread { runCatching { enviar(email, codigo, "liberar") } }.start()
        }
        prefs.edit().remove(K_ULTIMO_OK).remove(K_CODIGO).apply()
    }

    /** ID deste aparelho: ANDROID_ID embaralhado (não muda ao reinstalar o app). */
    @SuppressLint("HardwareIds")
    private fun aparelhoId(): String {
        var base = runCatching {
            Settings.Secure.getString(appContext.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull().orEmpty()
        if (base.isBlank()) {
            base = prefs.getString(K_APARELHO, null) ?: UUID.randomUUID().toString().also {
                prefs.edit().putString(K_APARELHO, it).apply()
            }
        }
        val hash = MessageDigest.getInstance("SHA-256")
            .digest("editando.ai|$base".toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        return "and-" + hash.take(40)
    }

    /** Confere de novo a sessão guardada (ao abrir o app). */
    suspend fun reverificar(): Resultado = verificar(emailSalvo, codigoSalvo)

    suspend fun verificar(emailDigitado: String, codigoDigitado: String): Resultado {
        val email = emailDigitado.trim().lowercase()
        val codigo = normalizarCodigo(codigoDigitado)

        if (!email.matches(Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"))) {
            return Resultado.Invalida("Digite um e-mail válido.")
        }
        if (codigo.isBlank()) {
            return Resultado.CodigoNecessario(MSG_CODIGO_FALTA)
        }

        val resposta = try {
            consultar(email, codigo)
        } catch (e: IOException) {
            return if (email == emailSalvo && codigo == codigoSalvo && dentroDoPrazoOffline) {
                Resultado.Ok
            } else {
                Resultado.SemConexao(if (e is Bloqueado) e.message ?: MSG_SEM_CONEXAO else MSG_SEM_CONEXAO)
            }
        }

        if (resposta.optBoolean("ok", false)) {
            prefs.edit()
                .putString(K_EMAIL, email)
                .putString(K_CODIGO, codigo)
                .putLong(K_ULTIMO_OK, System.currentTimeMillis())
                .apply()
            return Resultado.Ok
        }

        val motivo = resposta.optString("motivo", "")
        val status = resposta.optString("status", "")

        // Licença inativa: deixa de valer o modo sem internet.
        prefs.edit().remove(K_ULTIMO_OK).apply()

        return when {
            motivo == "codigo_invalido" -> {
                prefs.edit().remove(K_CODIGO).apply()
                Resultado.CodigoNecessario(MSG_CODIGO_ERRADO)
            }
            motivo == "codigo_necessario" -> Resultado.CodigoNecessario(MSG_CODIGO_FALTA)
            motivo == "limite_aparelhos" -> Resultado.Invalida(
                "Esta compra já está ativada em ${resposta.optInt("limite", 2)} celulares, " +
                    "que é o máximo. Saia da conta em um deles ou fale com o suporte."
            )
            motivo == "atualizar_app" -> Resultado.Invalida(
                "Esta versão do Editando.ai é antiga. Atualize o app para continuar."
            )
            motivo == "nao_encontrado" -> Resultado.Invalida(
                "Não encontramos uma compra com este e-mail. " +
                    "Use o mesmo e-mail que você usou na compra pela Hotmart."
            )
            motivo == "email_invalido" -> Resultado.Invalida("Digite um e-mail válido.")
            status.isNotBlank() -> Resultado.Invalida(
                "A licença deste e-mail não está ativa ($status). " +
                    "Se acha que é um engano, fale com o suporte."
            )
            else -> Resultado.SemConexao(MSG_SEM_CONEXAO)
        }
    }

    private suspend fun consultar(email: String, codigo: String): JSONObject =
        withContext(Dispatchers.IO) { enviar(email, codigo, "verificar") }

    private fun enviar(email: String, codigo: String, acao: String): JSONObject {
            val conexao = URL(URL_VERIFICAR).openConnection() as HttpURLConnection
            try {
                conexao.requestMethod = "POST"
                conexao.connectTimeout = TIMEOUT_MS
                conexao.readTimeout = TIMEOUT_MS
                conexao.doOutput = true
                conexao.setRequestProperty("Content-Type", "application/json")
                conexao.setRequestProperty("User-Agent", "Editando.ai Android")

                val corpo = JSONObject()
                    .put("email", email)
                    .put("codigo", codigo)
                    .put("aparelho_id", aparelhoId())
                    .put("plataforma", "android")
                    .put("nome_aparelho", "${Build.MANUFACTURER} ${Build.MODEL}".take(60))
                    .put("acao", acao)
                    .toString()
                conexao.outputStream.use { it.write(corpo.toByteArray(Charsets.UTF_8)) }

                val codigoHttp = conexao.responseCode
                val stream = when {
                    codigoHttp in 200..299 -> conexao.inputStream
                    // 400/403 = e-mail ou código inválido: o motivo vem no corpo
                    codigoHttp == 400 || codigoHttp == 403 -> conexao.errorStream
                    codigoHttp == 429 -> {
                        val min = runCatching {
                            JSONObject(conexao.errorStream.bufferedReader().use { it.readText() })
                                .optInt("tentar_em_min", 30)
                        }.getOrDefault(30)
                        throw Bloqueado("Muitas tentativas erradas. Espere $min min e tente de novo.")
                    }
                    else -> throw IOException("HTTP $codigoHttp")
                } ?: throw IOException("sem resposta")

                val texto = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                return try {
                    JSONObject(texto)
                } catch (e: Exception) {
                    throw IOException("resposta inválida", e)
                }
            } finally {
                conexao.disconnect()
            }
    }

    companion object {
        private const val URL_VERIFICAR =
            "https://dnymlmkotbrqedoaqsaj.supabase.co/functions/v1/verificar-licenca"
        private const val TIMEOUT_MS = 8_000
        private const val DIAS_OFFLINE = 3

        private const val K_EMAIL = "email"
        private const val K_CODIGO = "codigo"
        private const val K_ULTIMO_OK = "ultimo_ok"
        private const val K_APARELHO = "aparelho"

        private const val MSG_SEM_CONEXAO =
            "Não foi possível verificar sua licença. Confira sua internet e tente de novo."
        private const val MSG_CODIGO_FALTA =
            "Digite o código da compra. Ele começa com HP e está no e-mail de " +
                "confirmação da Hotmart (ou em Minhas compras, no site da Hotmart)."
        private const val MSG_CODIGO_ERRADO =
            "O e-mail ou o código da compra não conferem. Use o e-mail da compra; " +
                "o código começa com HP e está no e-mail de " +
                "confirmação da Hotmart (ou em Minhas compras, no site da Hotmart)."

        fun normalizarCodigo(codigo: String): String =
            codigo.filterNot { it.isWhitespace() }.uppercase()
    }
}
