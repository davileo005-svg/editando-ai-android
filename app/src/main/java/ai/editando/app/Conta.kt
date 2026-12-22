package ai.editando.app

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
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
        /** [sugerirGoogle]: a saída provável é entrar pelo Google (a tela mostra o botão). */
        data class Erro(val mensagem: String, val sugerirGoogle: Boolean = false) : Resultado()
    }

    val email: String get() = prefs.getString(K_EMAIL, "") ?: ""
    val logado: Boolean get() = !prefs.getString(K_RENOVAR, null).isNullOrBlank()
    val entrouComGoogle: Boolean get() = prefs.getString(K_PROVEDOR, "") == "google"
    /** false para quem só entrou pelo Google e nunca criou uma senha. */
    val temSenha: Boolean get() = prefs.getBoolean(K_TEM_SENHA, !entrouComGoogle)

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
                    Resultado.Erro(tr(JA_TEM_CONTA), sugerirGoogle = true)
                erro.contains("password", true) -> Resultado.Erro(tr(SENHA_FRACA))
                codigo == 429 -> Resultado.Erro(tr(MUITAS_TENTATIVAS))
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
                erro.contains("not confirmed", true) || erro.contains("not_confirmed", true) ->
                    Resultado.Erro(tr("Confirme o seu e-mail antes de entrar."), sugerirGoogle = true)
                erro.contains("invalid", true) -> Resultado.Erro(tr(LOGIN_ERRADO), sugerirGoogle = true)
                codigo == 429 -> Resultado.Erro(tr(MUITAS_TENTATIVAS))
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
            else Resultado.Erro(tr(EMAIL_NAO_SAIU), sugerirGoogle = true)
        } catch (_: IOException) {
            Resultado.Erro(tr(SEM_INTERNET))
        }
    }

    /**
     * Cria ou troca a senha de quem já está na conta. O servidor só aceita com login recente:
     * chame logo depois de [entrar] ou [entrarComGoogle].
     */
    suspend fun definirSenha(nova: String): Resultado {
        senhaFraca(nova)?.let { return Resultado.Erro(it) }
        return try {
            val t = tokenValido()
            val corpo = JSONObject().put("password", nova).put("data", JSONObject().put("tem_senha", true))
            val (codigo, json) = chamar("PUT", "/auth/v1/user", corpo, t)
            val erro = textoErro(json)
            when {
                codigo in 200..299 -> {
                    prefs.edit().putBoolean(K_TEM_SENHA, true).apply()
                    Resultado.Ok
                }
                erro.contains("different", true) || erro.contains("same_password", true) ->
                    Resultado.Erro(tr("A senha nova precisa ser diferente da antiga."))
                erro.contains("weak", true) || erro.contains("characters", true) -> Resultado.Erro(tr(SENHA_FRACA))
                codigo == 429 -> Resultado.Erro(tr(MUITAS_TENTATIVAS))
                else -> Resultado.Erro(tr("Não deu certo agora ({0}). Tente de novo.", codigo))
            }
        } catch (_: ContaInvalida) {
            Resultado.Erro(tr("Não deu para confirmar que é você. Saia da conta, entre de novo e tente outra vez."))
        } catch (_: IOException) {
            Resultado.Erro(tr(SEM_INTERNET))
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
    private suspend fun tokenValido(): String = travaRenovar.withLock {
        val atual = lerSegredo(K_ACESSO)
        val expira = prefs.getLong(K_EXPIRA, 0L)
        if (atual.isNotBlank() && System.currentTimeMillis() / 1000 < expira - 60) return@withLock atual
        val renovar = lerSegredo(K_RENOVAR)
        if (renovar.isBlank()) throw ContaInvalida()
        val (codigo, json) = chamar("POST", "/auth/v1/token?grant_type=refresh_token", JSONObject().put("refresh_token", renovar), null)
        // Só estes códigos dizem que a sessão não vale mais. 429 (muitos pedidos) e 408 passam sozinhos.
        if (codigo == 400 || codigo == 401 || codigo == 403) throw ContaInvalida()
        if (codigo !in 200..299) throw IOException("HTTP ${codigo}")
        salvarSessao(json, prefs.getString(K_PROVEDOR, "email") ?: "email")
        json.optString("access_token")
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
        if (t.isNotBlank()) Thread { runCatching { chamarBloqueando("POST", "/auth/v1/logout", JSONObject(), t) } }.start()
        limpar()
    }

    /** Apaga a conta e os dados dela no servidor (exigência da Play Store). */
    suspend fun excluir(): Resultado {
        return try {
            val t = tokenValido()
            val (codigo, _) = chamar("POST", "/functions/v1/excluir-conta", JSONObject(), t)
            if (codigo in 200..299) {
                limpar()
                // Conta apagada: não deixa o e-mail nem o código dela no aparelho.
                prefs.edit().remove(K_EMAIL).remove(K_ID).apply()
                Resultado.Ok
            } else {
                Resultado.Erro(tr("Não deu para excluir a conta agora. Tente de novo ou fale com o suporte."))
            }
        } catch (_: ContaInvalida) {
            // A sessão caiu, mas isso não prova que o cadastro foi apagado: não dizer que foi.
            Resultado.Erro(tr("Não deu para confirmar que é você. Saia da conta, entre de novo e tente outra vez."))
        } catch (_: IOException) {
            Resultado.Erro(tr(SEM_INTERNET))
        }
    }

    private fun limpar() {
        prefs.edit().remove(K_ACESSO).remove(K_RENOVAR).remove(K_EXPIRA).remove(K_PROVEDOR).remove(K_TEM_SENHA).apply()
    }

    // ------------------------------------------------------------ rede

    private suspend fun pedirSessao(
        caminho: String,
        corpo: JSONObject,
        provedor: String,
        traduzir: (Int, String) -> Resultado.Erro?,
    ): Resultado {
        return try {
            val (codigo, json) = chamar("POST", caminho, corpo, null)
            if (codigo in 200..299 && json.optString("access_token").isNotBlank()) {
                salvarSessao(json, provedor)
                Resultado.Ok
            } else if (codigo in 200..299) {
                Resultado.Erro(tr("Conta criada! Confirme o seu e-mail e depois toque em \"Entrar\"."))
            } else {
                traduzir(codigo, textoErro(json)) ?: Resultado.Erro(tr("Não deu certo agora ({0}). Tente de novo.", codigo))
            }
        } catch (_: IOException) {
            Resultado.Erro(tr(SEM_INTERNET))
        }
    }

    /** Junta o código e a mensagem de erro do servidor (ex.: "user_already_exists ..."). */
    private fun textoErro(json: JSONObject): String =
        listOf("error_code", "msg", "error_description", "message", "error")
            .map { json.optString(it) }.filter { it.isNotBlank() }.joinToString(" ")

    /** O servidor diz por onde a conta já entrou; "tem_senha" é gravado quando a senha é criada no app. */
    private fun descobrirSenha(usuario: JSONObject, provedor: String): Boolean {
        if (provedor == "email") return true
        if (usuario.optJSONObject("user_metadata")?.optBoolean("tem_senha", false) == true) return true
        val vias = usuario.optJSONObject("app_metadata")?.optJSONArray("providers") ?: JSONArray()
        return (0 until vias.length()).any { vias.optString(it) == "email" }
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
                if (usuario != null) putBoolean(K_TEM_SENHA, descobrirSenha(usuario, provedor))
            }
            .apply()
    }

    /** Sempre fora da thread da tela: o Android fecha o app se a internet for usada nela. */
    private suspend fun chamar(metodo: String, caminho: String, corpo: JSONObject, token: String?): Pair<Int, JSONObject> =
        withContext(Dispatchers.IO) { chamarBloqueando(metodo, caminho, corpo, token) }

    private fun chamarBloqueando(metodo: String, caminho: String, corpo: JSONObject, token: String?): Pair<Int, JSONObject> {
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

    private fun validarEmail(e: String): String? =
        if (!e.matches(Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"))) tr("Digite um e-mail válido.") else null

    companion object {
        fun senhaFraca(senha: String): String? = when {
            senha.length < 8 -> tr("A senha precisa ter pelo menos 8 caracteres.")
            senha.none { it.isLetter() } || senha.none { it.isDigit() } -> tr("A senha precisa ter letras e números.")
            else -> null
        }

        const val SUPABASE_URL = "https://dnymlmkotbrqedoaqsaj.supabase.co"
        /** Chave pública do projeto (fica em Chaves.kt; quem protege os dados é o RLS). */
        const val SUPABASE_ANON = Chaves.SUPABASE_ANON
        const val PAGINA_NOVA_SENHA = "https://davileo005-svg.github.io/editando-ai/nova-senha.html"
        private const val JA_TEM_CONTA = "Esse e-mail já tem conta. Se você entrou pelo Google, toque em \"Continuar com Google\". Se criou uma senha, toque em \"Entrar\"."
        private const val LOGIN_ERRADO = "E-mail ou senha errados. Se você criou a conta pelo Google, ela ainda não tem senha: toque em \"Continuar com Google\"."
        private const val EMAIL_NAO_SAIU = "Não deu para mandar o e-mail agora. Se o seu e-mail é do Google, toque em \"Continuar com Google\" e depois crie uma senha nova na aba Conta. Se não for, fale com o suporte pelo WhatsApp."
        private const val SENHA_FRACA = "Senha fraca: use 8 caracteres ou mais, com letras e números."
        private const val MUITAS_TENTATIVAS = "Muitas tentativas. Espere alguns minutos e tente de novo."
        /** Uma renovação por vez: dois pedidos juntos com o mesmo código podem derrubar a sessão. */
        private val travaRenovar = Mutex()
        private const val SEM_INTERNET = "Sem conexão. Confira a sua internet e tente de novo."

        private const val K_ACESSO = "acesso"
        private const val K_RENOVAR = "renovar"
        private const val K_EXPIRA = "expira"
        private const val K_EMAIL = "email"
        private const val K_ID = "id"
        private const val K_TEM_SENHA = "tem_senha"
        private const val K_PROVEDOR = "provedor"
    }
}
