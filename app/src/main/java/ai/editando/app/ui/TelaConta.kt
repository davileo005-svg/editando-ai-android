package ai.editando.app.ui

import ai.editando.app.tr

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.editando.app.Conta
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope

private const val CREDITOS = """O Editando.ai usa estes programas abertos. Obrigado aos autores!

• Separador de voz: modelo UVR-MDX-NET Inst HQ 3, do Ultimate Vocal Remover (Anjok07, aufr33 e equipe do UVR), arquitetura MDX-Net (KUIELab). Licença MIT. github.com/Anjok07/ultimatevocalremovergui

• Reconhecimento de fala: whisper.cpp (Georgi Gerganov) e modelos Whisper (OpenAI). Licença MIT.

• MP3: LAME 3.100 (The LAME Project). Licença LGPL 2. Usado como biblioteca separada (libmp3lame.so), que pode ser trocada. Código-fonte: lame.sourceforge.io

• ONNX Runtime (Microsoft). Licença MIT.

• Leitura de texto e de rosto: ML Kit (Google).

• Android Jetpack, Media3 e Compose (Google). Licença Apache 2.0.

• Fontes Manrope (The Manrope Project Authors) e Bricolage Grotesque (AteliER Triay). SIL Open Font License 1.1."""

private val PERGUNTAS = listOf(
    tr("Meu vídeo vai para algum servidor?") to
        tr("Não. A edição é feita no seu próprio celular e o vídeo fica só com você."),
    tr("Como atualizo o app?") to
        tr("Pela Play Store, como qualquer outro app. Deixe a atualização automática ligada."),
    tr("Esqueci a minha senha") to
        tr("Na tela de entrar, toque em \"Esqueci minha senha\" e mandamos um link para o seu e-mail. Se o seu e-mail é do Google, toque em Continuar com Google e crie uma senha nova aqui na aba Conta."),
    tr("Como apago a minha conta?") to
        tr("Aqui mesmo, no fim desta tela, em \"Excluir minha conta\". Apaga o seu cadastro (e-mail, WhatsApp e nome) dos nossos servidores."),
    tr("Os vídeos que eu fiz somem se eu sair?") to
        tr("Não. Os vídeos ficam na galeria do seu celular, mesmo saindo da conta."),
)

@Composable
fun TelaConta(conta: Conta, aoSair: () -> Unit, aoExcluida: () -> Unit, aoAjustes: () -> Unit = {}) {
    val p = LocalPaleta.current
    val contexto = LocalContext.current
    val escopo = rememberCoroutineScope()
    var confirmarSaida by remember { mutableStateOf(false) }
    var confirmarExclusao by remember { mutableStateOf(false) }
    var excluindo by remember { mutableStateOf(false) }
    var erroExclusao by remember { mutableStateOf<String?>(null) }
    var mudarSenha by remember { mutableStateOf(false) }
    var temSenha by remember { mutableStateOf(conta.temSenha) }
    var creditos by remember { mutableStateOf(false) }
    val email = conta.email

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
    ) {
        Cabecalho(tr("Minha conta"))

        Column(Modifier.padding(horizontal = 16.dp)) {
            Spacer(Modifier.height(12.dp))
            Cartao {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(p.roxo),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(email.take(1).uppercase(), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(email, color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (conta.entrouComGoogle) tr("Conta Google") else tr("Conta com e-mail"),
                            color = p.verde,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(p.verdeFundo)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            TituloSecao(ai.editando.app.tr("Preferências"))
            Cartao {
                Item(Icons.Outlined.Settings, ai.editando.app.tr("Ajustes"), ai.editando.app.tr("Padrões dos vídeos, idioma, tema e notificações")) { aoAjustes() }
            }

            TituloSecao(tr("Segurança"))
            Cartao {
                Item(
                    Icons.Outlined.Lock,
                    if (temSenha) tr("Trocar senha") else tr("Criar senha"),
                    if (temSenha) tr("Escolha uma senha nova para a sua conta")
                    else tr("Para entrar também com e-mail e senha"),
                ) { mudarSenha = true }
            }

            TituloSecao(tr("Contato e suporte"))
            Cartao {
                Item(Icons.AutoMirrored.Outlined.Chat, "WhatsApp", "+55 61 99398-5303") {
                    abrirLink(contexto, WHATSAPP_SUPORTE)
                }
                Divisor()
                Item(Icons.Outlined.Email, tr("E-mail"), "editando.ai.00@gmail.com") {
                    abrirLink(contexto, EMAIL_SUPORTE)
                }
                Divisor()
                Item(Icons.Outlined.Public, tr("Redes sociais"), tr("Instagram, TikTok e novidades")) {
                    abrirLink(contexto, "https://linktr.ee/editando.ai.00")
                }
                Divisor()
                Item(Icons.Outlined.Build, tr("Relatar um problema"), tr("Manda os dados do aparelho pelo WhatsApp")) {
                    ai.editando.app.Erros.enviarWhatsApp(
                        contexto,
                        ai.editando.app.Erros.montar(contexto, tr("Relato do cliente"), tr("O que aconteceu: ")),
                    )
                }
                Divisor()
                Item(Icons.Outlined.Lock, tr("Política de privacidade"), tr("Quais dados usamos e por quê")) {
                    abrirLink(contexto, LINK_PRIVACIDADE)
                }
                Divisor()
                Item(Icons.Outlined.Info, tr("Termos de uso"), tr("As regras para usar o app")) {
                    abrirLink(contexto, LINK_TERMOS)
                }
                Divisor()
                Item(Icons.Outlined.Info, tr("Créditos e licenças"), tr("Programas abertos usados no app")) { creditos = true }
            }

            TituloSecao(tr("Perguntas frequentes"))
            Cartao {
                PERGUNTAS.forEachIndexed { i, (pergunta, resposta) ->
                    if (i > 0) Divisor()
                    Pergunta(pergunta, resposta)
                }
            }

            Spacer(Modifier.height(24.dp))
            OutlinedButton(
                onClick = { confirmarSaida = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(tr("Sair da conta"), color = p.erroTexto)
            }
            Spacer(Modifier.height(8.dp))
            TextButton(
                onClick = { erroExclusao = null; confirmarExclusao = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(tr("Excluir minha conta"), color = p.textoSuave, fontSize = 13.sp)
            }
        }
    }

    if (mudarSenha) {
        DialogoSenha(
            conta,
            temSenha,
            aoFechar = { mudarSenha = false; temSenha = conta.temSenha },
        )
    }

    if (confirmarExclusao) {
        AlertDialog(
            onDismissRequest = { if (!excluindo) confirmarExclusao = false },
            title = { Text(tr("Excluir a sua conta?")) },
            text = {
                Column {
                    Text(
                        tr("Isso apaga para sempre o seu cadastro nos nossos servidores (e-mail, WhatsApp e nome). ") +
                            tr("Os vídeos que estão na galeria do celular continuam com você. Não dá para desfazer."),
                    )
                    erroExclusao?.let { Text(it, color = p.erroTexto, modifier = Modifier.padding(top = 10.dp)) }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !excluindo,
                    onClick = {
                        excluindo = true
                        escopo.launch {
                            when (val r = conta.excluir()) {
                                Conta.Resultado.Ok -> { confirmarExclusao = false; aoExcluida() }
                                is Conta.Resultado.Erro -> erroExclusao = r.mensagem
                            }
                            excluindo = false
                        }
                    },
                ) { Text(if (excluindo) tr("Excluindo…") else tr("Excluir para sempre"), color = p.erroTexto) }
            },
            dismissButton = {
                TextButton(enabled = !excluindo, onClick = { confirmarExclusao = false }) { Text(tr("Cancelar"), color = p.roxoTexto) }
            },
            containerColor = p.superficie,
            titleContentColor = p.texto,
            textContentColor = p.textoSuave,
        )
    }

    if (creditos) {
        AlertDialog(
            onDismissRequest = { creditos = false },
            title = { Text(tr("Créditos e licenças")) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(CREDITOS, fontSize = 13.sp, lineHeight = 18.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = { creditos = false }) { Text(tr("Fechar"), color = p.roxoTexto) }
            },
            containerColor = p.superficie,
            titleContentColor = p.texto,
            textContentColor = p.textoSuave,
        )
    }

    if (confirmarSaida) {
        AlertDialog(
            onDismissRequest = { confirmarSaida = false },
            title = { Text(tr("Sair da conta?")) },
            text = { Text(tr("Para entrar de novo, use o seu e-mail e senha, ou o Google.")) },
            confirmButton = {
                TextButton(onClick = { confirmarSaida = false; aoSair() }) {
                    Text(tr("Sair"), color = p.erroTexto)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarSaida = false }) { Text(tr("Cancelar"), color = p.roxoTexto) }
            },
            containerColor = p.superficie,
            titleContentColor = p.texto,
            textContentColor = p.textoSuave,
        )
    }
}

@Composable
private fun Item(icone: ImageVector, titulo: String, detalhe: String, aoClicar: () -> Unit) {
    val p = LocalPaleta.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { aoClicar() }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(p.roxoClaro),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icone, contentDescription = null, tint = p.roxoTexto, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(titulo, color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(detalhe, color = p.textoSuave, fontSize = 13.sp)
        }
    }
}

@Composable
private fun Pergunta(pergunta: String, resposta: String) {
    val p = LocalPaleta.current
    var aberta by remember { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxWidth()
            .animateContentSize()
            .clickable { aberta = !aberta }
            .padding(vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(pergunta, color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Icon(
                if (aberta) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = null,
                tint = p.textoSuave,
            )
        }
        if (aberta) {
            Text(
                resposta,
                color = p.textoSuave,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}
