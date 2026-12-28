package ai.editando.app.ui

import ai.editando.app.tr

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.editando.app.Conta
import kotlinx.coroutines.launch

private const val CREDITOS = """O Editando.ai usa estes programas abertos. Obrigado aos autores!

• Separador de voz: modelo UVR-MDX-NET Inst HQ 3, do Ultimate Vocal Remover (Anjok07, aufr33 e equipe do UVR), arquitetura MDX-Net (KUIELab). Licença MIT. github.com/Anjok07/ultimatevocalremovergui

• Reconhecimento de fala: whisper.cpp (Georgi Gerganov) e modelos Whisper (OpenAI). Licença MIT.

• MP3: LAME 3.100 (The LAME Project). Licença LGPL 2. Usado como biblioteca separada (libmp3lame.so), que pode ser trocada. Código-fonte: lame.sourceforge.io

• ONNX Runtime (Microsoft). Licença MIT.

• Leitura de texto e de rosto: ML Kit (Google).

• Android Jetpack, Media3 e Compose (Google). Licença Apache 2.0.

• Fontes Archivo (The Archivo Project Authors), Instrument Serif (The Instrument Serif Project Authors), Manrope (The Manrope Project Authors) e Bricolage Grotesque (AteliER Triay). SIL Open Font License 1.1."""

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

class AcoesConta(
    val ajustes: () -> Unit = {},
    val senha: () -> Unit = {},
    val whatsapp: () -> Unit = {},
    val email: () -> Unit = {},
    val instagram: () -> Unit = {},
    val relatar: () -> Unit = {},
    val privacidade: () -> Unit = {},
    val termos: () -> Unit = {},
    val sair: () -> Unit = {},
    val excluir: () -> Unit = {},
)

@Composable
fun TelaConta(conta: Conta, nome: String, aoSair: () -> Unit, aoExcluida: () -> Unit, aoAjustes: () -> Unit = {}) {
    val p = LocalPaleta.current
    val contexto = LocalContext.current
    val escopo = rememberCoroutineScope()
    var confirmarSaida by remember { mutableStateOf(false) }
    var confirmarExclusao by remember { mutableStateOf(false) }
    var excluindo by remember { mutableStateOf(false) }
    var erroExclusao by remember { mutableStateOf<String?>(null) }
    var mudarSenha by remember { mutableStateOf(false) }
    var temSenha by remember { mutableStateOf(conta.temSenha) }
    val email = conta.email

    ConteudoConta(
        nome = nome,
        email = email,
        comGoogle = conta.entrouComGoogle,
        temSenha = temSenha,
        acoes = AcoesConta(
            ajustes = aoAjustes,
            senha = { mudarSenha = true },
            whatsapp = { abrirLink(contexto, WHATSAPP_SUPORTE) },
            email = { abrirLink(contexto, EMAIL_SUPORTE) },
            instagram = { abrirLink(contexto, "https://www.instagram.com/eai.editando/") },
            relatar = {
                ai.editando.app.Erros.enviarWhatsApp(
                    contexto,
                    ai.editando.app.Erros.montar(contexto, tr("Relato do cliente"), tr("O que aconteceu: ")) +
                        ai.editando.app.Erros.anotado(contexto).let { if (it.isEmpty()) "" else "\n\n$it" },
                )
            },
            privacidade = { abrirLink(contexto, LINK_PRIVACIDADE) },
            termos = { abrirLink(contexto, LINK_TERMOS) },
            sair = { confirmarSaida = true },
            excluir = { erroExclusao = null; confirmarExclusao = true },
        ),
    )

    if (mudarSenha) {
        DialogoSenha(
            conta,
            temSenha,
            aoFechar = { mudarSenha = false; temSenha = conta.temSenha },
        )
    }

    if (confirmarExclusao) {
        Folha(tr("Excluir a sua conta?"), aoFechar = { confirmarExclusao = false }, podeFechar = !excluindo) {
            Text(
                tr("Isso apaga para sempre o seu cadastro nos nossos servidores (e-mail, WhatsApp e nome). ") +
                    tr("Os vídeos que estão na galeria do celular continuam com você. Não dá para desfazer."),
                color = p.textoSuave, fontSize = 16.sp, lineHeight = 23.sp,
            )
            erroExclusao?.let { Text(it, color = p.erroTexto, fontSize = 15.sp, modifier = Modifier.padding(top = 10.dp)) }
            Column(Modifier.padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BotaoDestaque(if (excluindo) tr("Excluindo…") else tr("Excluir para sempre"), habilitado = !excluindo, fundo = p.erroTexto) {
                    excluindo = true
                    escopo.launch {
                        when (val r = conta.excluir()) {
                            Conta.Resultado.Ok -> { confirmarExclusao = false; aoExcluida() }
                            is Conta.Resultado.Erro -> erroExclusao = r.mensagem
                        }
                        excluindo = false
                    }
                }
                BotaoSuave(tr("Cancelar"), habilitado = !excluindo) { confirmarExclusao = false }
            }
        }
    }

    if (confirmarSaida) {
        Folha(tr("Sair da conta?"), aoFechar = { confirmarSaida = false }) {
            Text(
                tr("Para entrar de novo, use o seu e-mail e senha, ou o Google."),
                color = p.textoSuave, fontSize = 16.sp, lineHeight = 23.sp, modifier = Modifier.padding(bottom = 18.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BotaoDestaque(tr("Sair")) { confirmarSaida = false; aoSair() }
                BotaoSuave(tr("Cancelar")) { confirmarSaida = false }
            }
        }
    }
}

/** A tela da conta: faixa lilás com quem é a pessoa e, embaixo, a lista. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConteudoConta(nome: String, email: String, comGoogle: Boolean, temSenha: Boolean, acoes: AcoesConta) {
    val p = LocalPaleta.current
    var perguntas by rememberSaveable { mutableStateOf(false) }
    var creditos by remember { mutableStateOf(false) }
    IconesEscurosNoTopo()

    Column(Modifier.fillMaxSize().background(p.fundo), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().background(LilasMarca).statusBarsPadding(), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = 460.dp).fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 20.dp)) {
                Text(
                    nome.ifBlank { tr("Minha conta") }, color = TintaNoLilas, fontSize = 46.sp, lineHeight = 46.sp, fontFamily = FonteTitulo,
                    fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.4).sp, maxLines = 2, modifier = Modifier.semantics { heading() },
                )
                Text(email, color = TintaNoLilas, fontSize = 16.sp, lineHeight = 21.sp, modifier = Modifier.padding(top = 6.dp))
                Text(if (comGoogle) tr("Conta Google") else tr("Conta com e-mail"), color = TintaNoLilas, fontSize = 14.sp, lineHeight = 19.sp)
                Text(tr("Os seus vídeos ficam só no seu celular."), color = TintaNoLilas, fontSize = 16.sp, lineHeight = 22.sp, modifier = Modifier.padding(top = 14.dp))
            }
        }
        Column(
            Modifier.weight(1f).widthIn(max = 460.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 20.dp),
        ) {
            LinhaIr(tr("Ajustes"), divisor = true, aoClicar = acoes.ajustes)
            LinhaIr(if (temSenha) tr("Trocar senha") else tr("Criar senha"), divisor = true, aoClicar = acoes.senha)
            Column(Modifier.animateContentSize()) {
                LinhaIr(tr("Perguntas frequentes"), divisor = !perguntas, seta = if (perguntas) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore) {
                    perguntas = !perguntas
                }
                if (perguntas) {
                    Column(Modifier.padding(start = 14.dp)) { PERGUNTAS.forEach { (pergunta, resposta) -> Pergunta(pergunta, resposta) } }
                    Linha()
                }
            }
            LinhaIr(tr("Falar com a gente"), valor = "WhatsApp", detalhe = "+55 61 99398-5303", divisor = true, aoClicar = acoes.whatsapp)
            LinhaIr(tr("E-mail"), detalhe = "editando.ai.00@gmail.com", divisor = true, aoClicar = acoes.email)
            LinhaIr("Instagram", valor = "@eai.editando", divisor = true, aoClicar = acoes.instagram)
            LinhaIr(tr("Relatar um problema"), detalhe = tr("Manda os dados do aparelho pelo WhatsApp"), divisor = true, aoClicar = acoes.relatar)
            LinhaIr(tr("Política de privacidade"), divisor = true, aoClicar = acoes.privacidade)
            LinhaIr(tr("Termos de uso"), divisor = true, aoClicar = acoes.termos)
            LinhaIr(tr("Créditos e licenças"), divisor = true) { creditos = true }
            FlowRow(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                LinkSublinhado(tr("Sair da conta"), aoClicar = acoes.sair)
                LinkSublinhado(tr("Excluir minha conta"), cor = p.erroTexto, aoClicar = acoes.excluir)
            }
        }
    }

    if (creditos) {
        Folha(tr("Créditos e licenças"), aoFechar = { creditos = false }) {
            Text(CREDITOS, color = p.textoSuave, fontSize = 14.sp, lineHeight = 19.sp, modifier = Modifier.padding(bottom = 16.dp))
            BotaoSuave(tr("Fechar")) { creditos = false }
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
            .heightIn(min = 48.dp)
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
