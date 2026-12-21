package ai.editando.app

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Conta do cliente no Supabase (login com e-mail e senha, ou com o Google).
 * Guarda a sessão neste aparelho e renova sozinha. Sem Hotmart.
 *
 * Os dados extras (WhatsApp e nome) vão nos "metadados" do usuário; o Supabase copia
 * para a tabela public.perfis (banco de clientes).
 */
class Conta(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("conta", Context.MODE_PRIVATE)

    init {
        // Versões antigas guardavam os códigos da sessão sem criptografia: regrava cifrado.
        val ed = prefs.edit()
        var mudou = false
        for (k in listOf(K_ACESSO, K_RENOVAR)) {
            val v = prefs.getString(k, null)
            if (!v.isNullOrEmpty() && !Cofre.cifrado(v)) { ed.putString(k, Cofre.fechar(v)); mudou = true }
        }
        if (mudou) ed.apply()
    }

    private fun lerSegredo(k: String): String = Cofre.abrir(prefs.getString(k, null)).orEmpty()

    sealed class Resultado {
        data object Ok : Resultado()
        data class Erro(val mensagem: String) : Resultado()
    }

    val email: String get() = prefs.getString(K_EMAIL, "") ?: ""
    val logado: Boolean get() = !prefs.getString(K_RENOVAR, null).isNullOrBlank()
    val entrouComGoogle: Boolean get() = prefs.getString(K_PROVEDOR, "") == "google"

    // ------------------------------------------------------------ entrar / cadastrar

    suspend fun cadastrar(emailDigitado: String, senha: String, whatsapp: String, nome: String): Resultado {
        val e = emailDigitado.trim().lowercase()
        validarEmail(e)?.let { return Resultado.Erro(it) }
        senhaFraca(senha)?.let { return Resultado.Erro(it) }
        val zap = whatsapp.filter { it.isDigit() }
        if (zap.length < 10) return Resultado.Erro(tr("Digite o seu WhatsApp com DDD."))
        val numero = if (zap.startsWith("55") && zap.length >= 12) "+$zap" else "+55$zap"
        val corpo = JSONObject()
            .put("email", e)
            .put("password", senha)
            .put("data", JSONObject().put("whatsapp", numero).put("nome", nome.trim()).put("origem", "android"))
        return pedirSessao("/auth/v1/signup", corpo, "email") { codigo, erro ->
            when {
                erro.contains("already", true) || erro.contains("registered", true) ->
                    tr("Esse e-mail já tem conta. Toque em \"Já tenho conta\" para entrar.")
                erro.contains("password", true) -> tr("Senha fraca: use 8 caracteres ou mais, com letras e números.")
                codigo == 429 -> tr("Muitas tentativas. Espere alguns minutos e tente de novo.")
                else -> null
            }
        }
    }

    suspend fun entrar(emailDigitado: String, senha: String): Resultado {
        val e = emailDigitado.trim().lowercase()
        validarEmail(e)?.let { return Resultado.Erro(it) }
        if (senha.isEmpty()) return Resultado.Erro(tr("Digite a sua senha."))
        val corpo = JSONObject().put("email", e).put("password", senha)
        return pedirSessao("/auth/v1/token?grant_type=password", corpo, "email") { codigo, erro ->
            when {
                erro.contains("invalid", true) -> "E-mail ou senha errados."
                erro.contains("not confirmed", true) -> "Confirme o seu e-mail antes de entrar."
                codigo == 429 -> tr("Muitas tentativas. Espere alguns minutos e tente de novo.")
                else -> null
            }
        }
    }

    /** Login com o Google: o app pega o "id token" com o Google e o Supabase confere. */
    suspend fun entrarComGoogle(idToken: String, nonceBruto: String): Resultado {
        val corpo = JSONObject().put("provider", "google").put("id_token", idToken).put("nonce", nonceBruto)
        return pedirSessao("/auth/v1/token?grant_type=id_token", corpo, "google") { _, _ -> null }
    }

    /** Manda o e-mail para criar uma senha nova. */
    suspend fun recuperarSenha(emailDigitado: String): Resultado {
        val e = emailDigitado.trim().lowercase()
        validarEmail(e)?.let { return Resultado.Erro(it) }
        return try {
            val (codigo, _) = chamar("POST", "/auth/v1/recover?redirect_to=$PAGINA_NOVA_SENHA", JSONObject().put("email", e), null)
            if (codigo in 200..299) Resultado.Ok
            else if (codigo == 429) Resultado.Erro(tr("Já mandamos um e-mail há pouco. Espere alguns minutos."))
            else Resultado.Erro(tr("Não deu para mandar o e-mail agora. Fale com o suporte pelo WhatsApp."))
        } catch (_: IOException) {
            Resultado.Erro(SEM_INTERNET)
        }
    }

    // ------------------------------------------------------------ sessão

    /**
     * Ao abrir o app: renova a sessão se precisar. Devolve false só quando o servidor
     * diz que a conta não vale mais (excluída ou bloqueada). Sem internet continua logado.
     */
    suspend fun conferir(): Boolean {
        if (!logado) return false
        return try {
            tokenValido()
            true
        } catch (_: ContaInvalida) {
            limpar()
            false
        } catch (_: IOException) {
            true
        }
    }

    private class ContaInvalida : Exception()

    /** Token de acesso válido (renova se estiver vencendo). */
    private suspend fun tokenValido(): String {
        val atual = lerSegredo(K_ACESSO)
        val expira = prefs.getLong(K_EXPIRA, 0L)
        if (atual.isNotBlank() && System.currentTimeMillis() / 1000 < expira - 60) return atual
        val renovar = lerSegredo(K_RENOVAR)
        if (renovar.isBlank()) throw ContaInvalida()
        val (codigo, json) = chamar("POST", "/auth/v1/token?grant_type=refresh_token", JSONObject().put("refresh_token", renovar), null)
        if (codigo in 400..499) throw ContaInvalida()
        if (codigo !in 200..299) throw IOException("HTTP ${codigo}")
        salvarSessao(json, prefs.getString(K_PROVEDOR, "email") ?: "email")
        return json.optString("access_token")
    }

    /** Guarda o nome (das perguntas do começo) na conta. */
    suspend fun salvarNome(nome: String) {
        if (nome.isBlank() || !logado) return
        try {
            val t = tokenValido()
            chamar("PUT", "/auth/v1/user", JSONObject().put("data", JSONObject().put("nome", nome.trim())), t)
        } catch (_: Exception) {
        }
    }

    fun sair() {
        val t = lerSegredo(K_ACESSO)
        if (t.isNotBlank()) Thread { runCatching { chamar("POST", "/auth/v1/logout", JSONObject(), t) } }.start()
        limpar()
    }

    /** Apaga a conta e os dados dela no servidor (exigência da Play Store). */
    suspend fun excluir(): Resultado {
        return try {
            val t = tokenValido()
            val (codigo, _) = chamar("POST", "/functions/v1/excluir-conta", JSONObject(), t)
            if (codigo in 200..299) {
                limpar()
                Resultado.Ok
            } else {
                Resultado.Erro(tr("Não deu para excluir a conta agora. Tente de novo ou fale com o suporte."))
            }
        } catch (_: ContaInvalida) {
            limpar()
            Resultado.Ok
        } catch (_: IOException) {
            Resultado.Erro(SEM_INTERNET)
        }
    }

    private fun limpar() {
        prefs.edit().remove(K_ACESSO).remove(K_RENOVAR).remove(K_EXPIRA).remove(K_PROVEDOR).apply()
    }

    // ------------------------------------------------------------ rede

    private suspend fun pedirSessao(
        caminho: String,
        corpo: JSONObject,
        provedor: String,
        traduzir: (Int, String) -> String?,
    ): Resultado = withContext(Dispatchers.IO) {
        try {
            val (codigo, json) = chamar("POST", caminho, corpo, null)
            if (codigo in 200..299 && json.optString("access_token").isNotBlank()) {
                salvarSessao(json, provedor)
                Resultado.Ok
            } else if (codigo in 200..299) {
                Resultado.Erro(tr("Conta criada! Confirme o seu e-mail e depois toque em \"Já tenho conta\"."))
            } else {
                val erro = listOf("msg", "error_description", "message", "error", "error_code")
                    .map { json.optString(it) }.firstOrNull { it.isNotBlank() } ?: ""
                Resultado.Erro(traduzir(codigo, erro) ?: tr("Não deu certo agora ({0}). Tente de novo.", codigo))
            }
        } catch (_: IOException) {
            Resultado.Erro(SEM_INTERNET)
        }
    }

    private fun salvarSessao(json: JSONObject, provedor: String) {
        val usuario = json.optJSONObject("user")
        val agora = System.currentTimeMillis() / 1000
        prefs.edit()
            .putString(K_ACESSO, Cofre.fechar(json.optString("access_token")))
            .putString(K_RENOVAR, Cofre.fechar(json.optString("refresh_token")))
            .putLong(K_EXPIRA, json.optLong("expires_at", agora + json.optLong("expires_in", 3600)))
            .putString(K_PROVEDOR, provedor)
            .apply {
                val e = usuario?.optString("email").orEmpty()
                if (e.isNotBlank()) putString(K_EMAIL, e)
                val id = usuario?.optString("id").orEmpty()
                if (id.isNotBlank()) putString(K_ID, id)
            }
            .apply()
    }

    private fun chamar(metodo: String, caminho: String, corpo: JSONObject, token: String?): Pair<Int, JSONObject> {
        val c = URL(SUPABASE_URL + caminho).openConnection() as HttpURLConnection
        try {
            c.requestMethod = metodo
            c.connectTimeout = 12_000
            c.readTimeout = 15_000
            c.setRequestProperty("apikey", SUPABASE_ANON)
            c.setRequestProperty("Authorization", "Bearer " + (token ?: SUPABASE_ANON))
            c.setRequestProperty("Content-Type", "application/json")
            c.setRequestProperty("X-Client-Info", "editando-ai-android")
            c.doOutput = true
            c.outputStream.use { it.write(corpo.toString().toByteArray(Charsets.UTF_8)) }
            val codigo = c.responseCode
            val texto = (if (codigo in 200..299) c.inputStream else c.errorStream)
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val json = try { if (texto.isBlank()) JSONObject() else JSONObject(texto) } catch (_: Exception) { JSONObject() }
            return codigo to json
        } finally {
            c.disconnect()
        }
    }

    private fun senhaFraca(senha: String): String? = when {
        senha.length < 8 -> tr("A senha precisa ter pelo menos 8 caracteres.")
        senha.none { it.isLetter() } || senha.none { it.isDigit() } -> tr("A senha precisa ter letras e números.")
        else -> null
    }

    private fun validarEmail(e: String): String? =
        if (!e.matches(Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"))) "Digite um e-mail válido." else null

    companion object {
        const val SUPABASE_URL = "https://dnymlmkotbrqedoaqsaj.supabase.co"
        /** Chave pública do projeto (fica em Chaves.kt; quem protege os dados é o RLS). */
        const val SUPABASE_ANON = Chaves.SUPABASE_ANON
        const val PAGINA_NOVA_SENHA = "https://davileo005-svg.github.io/editando-ai/nova-senha.html"
        private const val SEM_INTERNET = "Sem conexão. Confira a sua internet e tente de novo."

        private const val K_ACESSO = "acesso"
        private const val K_RENOVAR = "renovar"
        private const val K_EXPIRA = "expira"
        private const val K_EMAIL = "email"
        private const val K_ID = "id"
        private const val K_PROVEDOR = "provedor"
    }
}
