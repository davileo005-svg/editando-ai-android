package ai.editando.app

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Cofre do login: criptografa os códigos da sessão com uma chave que fica presa ao
 * chip de segurança do celular (Android Keystore). Mesmo que alguém copie os arquivos
 * do app, não consegue usar a conta em outro aparelho.
 *
 * Formato guardado: "c1:" + base64(iv + texto cifrado). Valores antigos sem "c1:"
 * (de versões anteriores do app) são lidos normalmente e regravados cifrados.
 */
object Cofre {
    private const val APELIDO = "editando_conta_v1"
    private const val PREFIXO = "c1:"

    private fun chave(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry(APELIDO, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val gerador = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gerador.init(
            KeyGenParameterSpec.Builder(APELIDO, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return gerador.generateKey()
    }

    fun fechar(texto: String): String {
        if (texto.isEmpty()) return texto
        return try {
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.ENCRYPT_MODE, chave())
            val iv = c.iv
            val cifrado = c.doFinal(texto.toByteArray(Charsets.UTF_8))
            PREFIXO + Base64.encodeToString(iv + cifrado, Base64.NO_WRAP)
        } catch (_: Exception) {
            texto // aparelho com Keystore quebrado: continua funcionando (o arquivo do app já é privado)
        }
    }

    /** Devolve null se o valor estiver cifrado mas não der para abrir (chave perdida). */
    fun abrir(guardado: String?): String? {
        if (guardado.isNullOrEmpty()) return guardado
        if (!guardado.startsWith(PREFIXO)) return guardado
        return try {
            val bruto = Base64.decode(guardado.substring(PREFIXO.length), Base64.NO_WRAP)
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.DECRYPT_MODE, chave(), GCMParameterSpec(128, bruto, 0, 12))
            String(c.doFinal(bruto, 12, bruto.size - 12), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    fun cifrado(guardado: String?): Boolean = guardado?.startsWith(PREFIXO) == true
}
