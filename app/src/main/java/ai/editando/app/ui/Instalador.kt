package ai.editando.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import ai.editando.app.Atualizacao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Baixa a versão nova dentro do app e abre o instalador do Android (sem navegador). */
object Instalador {
    fun arquivo(ctx: Context) = File(File(ctx.cacheDir, "atualizacao").apply { mkdirs() }, "Editando.ai.apk")

    fun baixar(ctx: Context, aoProgresso: (Float) -> Unit): File {
        val destino = arquivo(ctx)
        destino.delete()
        val parcial = File(destino.path + ".part")
        parcial.delete()
        val con = URL(Atualizacao.LINK_APK).openConnection() as HttpURLConnection
        con.instanceFollowRedirects = true
        con.connectTimeout = 20_000
        con.readTimeout = 30_000
        try {
            if (con.responseCode !in 200..299) throw IOException("erro " + con.responseCode)
            val total = con.contentLengthLong
            var lidos = 0L
            con.inputStream.use { entrada ->
                parcial.outputStream().use { saida ->
                    val buf = ByteArray(128 * 1024)
                    while (true) {
                        val n = entrada.read(buf)
                        if (n < 0) break
                        saida.write(buf, 0, n)
                        lidos += n
                        if (total > 0) aoProgresso(lidos.toFloat() / total)
                    }
                }
            }
            if (total > 0 && lidos != total) throw IOException("o download foi interrompido")
        } finally {
            con.disconnect()
        }
        parcial.renameTo(destino)
        return destino
    }

    fun podeInstalar(ctx: Context) = Build.VERSION.SDK_INT < 26 || ctx.packageManager.canRequestPackageInstalls()

    fun pedirPermissao(ctx: Context) {
        try {
            ctx.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + ctx.packageName))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        } catch (_: Exception) {
        }
    }

    fun instalar(ctx: Context, f: File) {
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".arquivos", f)
        ctx.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

@Composable
fun BannerAtualizacao() {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    val escopo = rememberCoroutineScope()
    // pronto, baixando, permissao, instalar, erro
    var estado by remember { mutableStateOf("pronto") }
    var progresso by remember { mutableFloatStateOf(0f) }

    fun seguir(f: File) {
        if (Instalador.podeInstalar(ctx)) {
            try {
                Instalador.instalar(ctx, f)
                estado = "instalar"
            } catch (_: Exception) {
                estado = "erro"
            }
        } else {
            estado = "permissao"
            Instalador.pedirPermissao(ctx)
        }
    }

    fun baixar() {
        estado = "baixando"
        progresso = 0f
        escopo.launch {
            try {
                val f = withContext(Dispatchers.IO) { Instalador.baixar(ctx) { progresso = it } }
                seguir(f)
            } catch (_: Exception) {
                estado = "erro"
            }
        }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .background(p.roxo)
            .clickable {
                when (estado) {
                    "baixando" -> Unit
                    "permissao", "instalar" -> {
                        val f = Instalador.arquivo(ctx)
                        if (f.exists()) seguir(f) else baixar()
                    }
                    else -> baixar()
                }
            }
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(
            when (estado) {
                "baixando" -> "Baixando a versão nova... " + (progresso * 100).toInt() + "%"
                "permissao" -> "Permita \"instalar apps\" para o Editando.ai e toque aqui de novo."
                "instalar" -> "Toque em Atualizar na janela do Android. Se ela fechou, toque aqui."
                "erro" -> "Não deu para baixar a atualização. Toque para tentar de novo."
                else -> "Nova versão disponível. Toque para atualizar."
            },
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
        )
        if (estado == "baixando") {
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progresso },
                color = Color.White,
                trackColor = Color.White.copy(alpha = 0.3f),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
