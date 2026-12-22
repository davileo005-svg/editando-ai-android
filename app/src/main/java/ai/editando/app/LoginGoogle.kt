package ai.editando.app

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.CancellationException
import org.json.JSONObject
import java.security.MessageDigest
import java.util.UUID

/** "Continuar com Google": abre a escolha de conta do Google e devolve o token para o Supabase. */
object LoginGoogle {
    /** ID do cliente "Aplicativo da Web" do Google Cloud (o mesmo cadastrado no Supabase). */
    const val ID_CLIENTE_WEB = "716769844227-80v18r3ravk8alem9lmbj1kkf87ttilo.apps.googleusercontent.com"

    sealed class Resposta {
        data class Ok(val idToken: String, val nonceBruto: String) : Resposta()
        data object Cancelou : Resposta()
        data class Erro(val mensagem: String) : Resposta()
    }

    /** E-mail que vem dentro do token do Google (só para comparar; quem confere o token é o Supabase). */
    fun emailDo(idToken: String): String = try {
        val meio = android.util.Base64.decode(idToken.split(".")[1], android.util.Base64.URL_SAFE)
        JSONObject(String(meio, Charsets.UTF_8)).optString("email").lowercase()
    } catch (_: Exception) {
        ""
    }

    /** [ctx] precisa ser a tela (Activity). */
    suspend fun pedir(ctx: Context): Resposta {
        val bruto = UUID.randomUUID().toString()
        val hash = MessageDigest.getInstance("SHA-256").digest(bruto.toByteArray())
            .joinToString("") { "%02x".format(it) }
        val opcao = GetSignInWithGoogleOption.Builder(ID_CLIENTE_WEB).setNonce(hash).build()
        val pedido = GetCredentialRequest.Builder().addCredentialOption(opcao).build()
        return try {
            val r = CredentialManager.create(ctx).getCredential(ctx, pedido)
            val c = r.credential
            if (c is CustomCredential && c.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                Resposta.Ok(GoogleIdTokenCredential.createFrom(c.data).idToken, bruto)
            } else {
                Resposta.Erro(tr("O Google não devolveu a conta. Tente de novo."))
            }
        } catch (_: GetCredentialCancellationException) {
            Resposta.Cancelou
        } catch (_: NoCredentialException) {
            Resposta.Erro(tr("Nenhuma conta Google neste aparelho. Adicione uma nas configurações do Android ou crie a conta com e-mail."))
        } catch (e: GetCredentialException) {
            Resposta.Erro(tr("Não deu para entrar com o Google agora. Tente de novo ou crie a conta com e-mail."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Resposta.Erro(tr("Não deu para entrar com o Google agora. Tente de novo ou crie a conta com e-mail."))
        }
    }
}
