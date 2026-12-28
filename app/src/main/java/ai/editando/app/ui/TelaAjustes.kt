package ai.editando.app.ui

import ai.editando.app.tr

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.editando.app.Atualizacao
import ai.editando.app.Preferencias
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** O que a tela de Ajustes lê e grava. No app são as preferências; na Vitrine, um mapa só na memória. */
interface ValoresAjustes {
    fun texto(chave: String, padrao: String): String
    fun ligado(chave: String, padrao: Boolean): Boolean
    fun numero(chave: String, padrao: Float): Float
    fun mudar(chave: String, valor: String)
    fun mudar(chave: String, valor: Boolean)
    fun mudar(chave: String, valor: Float)
}

private class ValoresDoAparelho(val prefs: Preferencias) : ValoresAjustes {
    override fun texto(chave: String, padrao: String) = prefs.texto(chave, padrao)
    override fun ligado(chave: String, padrao: Boolean) = prefs.ligado(chave, padrao)
    override fun numero(chave: String, padrao: Float) = prefs.numero(chave, padrao)
    override fun mudar(chave: String, valor: String) = prefs.mudar(chave, valor)
    override fun mudar(chave: String, valor: Boolean) = prefs.mudar(chave, valor)
    override fun mudar(chave: String, valor: Float) = prefs.mudar(chave, valor)
}

@Composable
fun TelaAjustes(prefs: Preferencias, aoVoltar: () -> Unit) {
    val contexto = LocalContext.current
    val escopo = rememberCoroutineScope()
    var limpeza by remember { mutableStateOf<String?>(null) }
    androidx.activity.compose.BackHandler(onBack = aoVoltar)

    ConteudoAjustes(
        valores = remember(prefs) { ValoresDoAparelho(prefs) },
        versao = tr("Editando.ai {0} (versão {1})", Atualizacao.nomeAtual(contexto), Atualizacao.numeroAtual(contexto)),
        limpeza = limpeza,
        aoIdioma = {
            prefs.mudarAgora("idioma_app", it)
            ai.editando.app.Idioma.iniciar(contexto.applicationContext, it)
            // reinicia o app para todos os textos trocarem de idioma
            val abrir = contexto.packageManager.getLaunchIntentForPackage(contexto.packageName)
            abrir?.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK)
            contexto.startActivity(abrir)
            Runtime.getRuntime().exit(0)
        },
        aoLimpar = {
            escopo.launch {
                val mb = withContext(Dispatchers.IO) {
                    val pastas = listOf(contexto.cacheDir, ai.editando.app.Saidas.pasta(contexto))
                    val tamanho = pastas.sumOf { d -> d.walkBottomUp().filter { it.isFile }.sumOf { it.length() } }
                    pastas.forEach { d -> d.listFiles()?.forEach { it.deleteRecursively() } }
                    tamanho / (1024.0 * 1024.0)
                }
                limpeza = tr("Pronto! %.1f MB liberados.").format(mb)
            }
        },
        aoVoltar = aoVoltar,
    )
}

/** Uma escolha aberta na folha: as opções, a marcada e o que fazer com a nova. */
private class EscolhaDeAjuste(
    val titulo: String,
    val opcoes: List<Pair<String, String>>,
    val atual: String,
    val nota: String? = null,
    val escolher: (String) -> Unit,
)

@Composable
fun ConteudoAjustes(
    valores: ValoresAjustes,
    versao: String,
    limpeza: String?,
    aoIdioma: (String) -> Unit,
    aoLimpar: () -> Unit,
    aoVoltar: () -> Unit,
) {
    val p = LocalPaleta.current
    var escolha by remember { mutableStateOf<EscolhaDeAjuste?>(null) }
    // o volume e o texto que estão abertos: título e chave
    var volume by remember { mutableStateOf<Triple<String, String, Float>?>(null) }
    var escrita by remember { mutableStateOf<Pair<String, String>?>(null) }

    /** A linha que mostra o valor guardado em [chave] e abre as opções. */
    @Composable
    fun Opcoes(titulo: String, chave: String, padrao: String, opcoes: List<Pair<String, String>>, curtos: Map<String, String> = emptyMap(), nota: String? = null) {
        val atual = valores.texto(chave, padrao)
        LinhaIr(titulo, valor = curtos[atual] ?: opcoes.firstOrNull { it.first == atual }?.second ?: atual) {
            escolha = EscolhaDeAjuste(titulo, opcoes, atual, nota) { valores.mudar(chave, it) }
        }
    }

    @Composable
    fun Liga(titulo: String, chave: String, padrao: Boolean, detalhe: String? = null) {
        LinhaLiga(titulo, detalhe, valores.ligado(chave, padrao)) { valores.mudar(chave, it) }
    }

    @Composable
    fun Volume(titulo: String, chave: String, padrao: Float) {
        LinhaIr(titulo, valor = "${valores.numero(chave, padrao).toInt()}%") { volume = Triple(titulo, chave, padrao) }
    }

    Column(
        Modifier.fillMaxSize().background(p.fundo).statusBarsPadding().navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.widthIn(max = 460.dp).fillMaxWidth().padding(horizontal = 6.dp)) {
            IconButton(onClick = aoVoltar) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, tr("Voltar"), tint = p.texto) }
        }
        Column(
            Modifier.weight(1f).widthIn(max = 460.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 30.dp),
        ) {
            Text(
                tr("Ajustes"), color = p.texto, fontSize = 44.sp, lineHeight = 44.sp, fontFamily = FonteTitulo, fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.4).sp, modifier = Modifier.semantics { heading() },
            )
            Text(
                tr("Vale para todo vídeo novo. Em cada um dá para mudar."),
                color = p.textoSuave, fontSize = 16.sp, lineHeight = 22.sp, modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
            )

            Parte(tr("Seu vídeo"))
            Opcoes(tr("Estilo"), "estilo_padrao", "viral", ESTILOS.map { it.id to it.nome })
            Opcoes(tr("Tamanho da imagem"), "resolucao", "1080", listOf("720" to "720p", "1080" to "1080p", "1440" to "2K"))
            Opcoes(tr("Quadros por segundo"), "fps", "30", listOf("24" to "24", "30" to "30", "60" to "60"))
            Opcoes(
                tr("Qualidade"), "qualidade_video", "normal",
                listOf("leve" to tr("Leve"), "normal" to tr("Normal"), "alta" to tr("Alta")), nota = tr("Alta gera arquivos maiores."),
            )
            Opcoes(
                tr("Formato"), "formato", "9:16",
                listOf("9:16" to tr("Em pé (9:16)"), "1:1" to tr("Quadrado (1:1)"), "4:5" to tr("Retrato (4:5)"), "16:9" to tr("Deitado (16:9)")),
                curtos = mapOf("9:16" to tr("Em pé"), "1:1" to tr("Quadrado"), "4:5" to tr("Retrato"), "16:9" to tr("Deitado")),
            )
            Liga(tr("Salvar na galeria"), "salvar_galeria", true, tr("O vídeo pronto vai direto para a galeria"))

            Parte(tr("Legenda"))
            Opcoes(
                tr("Posição"), "leg_posicao", "meio_baixo",
                listOf(
                    "cima" to tr("Em cima"), "meio" to tr("Meio"), "esquerda" to tr("Meio-esquerda"),
                    "direita" to tr("Meio-direita"), "meio_baixo" to tr("Meio-baixo"), "baixo" to tr("Embaixo"),
                ),
            )
            Opcoes(tr("Tamanho"), "leg_tamanho", "m", listOf("pp" to tr("Mínima"), "p" to tr("Pequena"), "m" to tr("Média"), "g" to tr("Grande")))
            Opcoes(
                tr("Idioma da fala"), "idioma", ai.editando.app.Idioma.atual,
                listOf("pt" to tr("Português"), "en" to tr("Inglês"), "es" to tr("Espanhol"), "fr" to tr("Francês"), "auto" to tr("Detectar")),
            )
            Liga(tr("Corrigir palavras"), "leg_corrigir", true, tr("Arruma erros comuns de transcrição"))

            Parte(tr("Som"))
            Liga(tr("Melhorar voz"), "audio_voz", true, tr("Voz mais clara e presente"))
            Liga(tr("Reduzir ruído"), "audio_ruido", true, tr("Tira chiado e barulho de fundo"))
            Liga(tr("Nivelar volume"), "audio_nivelar", true, tr("Volume no padrão das redes sociais"))
            Volume(tr("Efeitos sonoros"), "volume_sfx", 80f)
            Volume(tr("Música de fundo"), "volume_musica", 25f)

            Parte(tr("Cor e marca"))
            Liga(tr("Correção de cor"), "cor_auto", true, tr("Arruma brilho, contraste e vídeos de iPhone (HDR)"))
            Liga(tr("Colocar meu @ nos vídeos"), "marca_ligada", false)
            if (valores.ligado("marca_ligada", false)) {
                LinhaIr(tr("Seu @"), valor = valores.texto("marca_texto", "").ifBlank { tr("Escrever") }) { escrita = tr("Seu @") to "marca_texto" }
            }

            Parte(tr("Aplicativo"))
            Tema(valores.texto("tema", "escuro")) { valores.mudar("tema", it) }
            LinhaIr(tr("Como a gente te chama"), valor = valores.texto("perfil_nome", "").ifBlank { tr("Escrever") }) {
                escrita = tr("Como a gente te chama") to "perfil_nome"
            }
            val idiomas = ai.editando.app.Idioma.NOMES.map { (id, nome) -> id to (if (id == "auto") tr("Automático") else nome) }
            val idioma = valores.texto("idioma_app", "auto")
            LinhaIr(tr("Idioma"), valor = idiomas.firstOrNull { it.first == idioma }?.second ?: idioma) {
                escolha = EscolhaDeAjuste(tr("Idioma"), idiomas, idioma, tr("O app fecha e abre de novo para trocar o idioma."), aoIdioma)
            }
            val metas = (1..7).map { it.toString() to if (it == 7) tr("Todo dia") else if (it == 1) tr("1 vídeo") else tr("{0} vídeos", it) }
            val meta = valores.numero("meta_semana", 3f).toInt().toString()
            LinhaIr(tr("Meta da semana"), valor = metas.firstOrNull { it.first == meta }?.second ?: meta) {
                escolha = EscolhaDeAjuste(tr("Meta da semana"), metas, meta, tr("Aparece no início do app.")) { valores.mudar("meta_semana", it.toFloat()) }
            }
            Liga(tr("Avisar quando o vídeo ficar pronto"), "notif_pronto", true)
            Liga(tr("Sons do app"), "sons_app", true, tr("Os toques das telas de começo"))
            LinhaIr(
                tr("Arquivos temporários"), valor = tr("Limpar"),
                detalhe = limpeza ?: tr("Arquivos temporários das edições ficam guardados para acelerar o próximo vídeo."),
                aoClicar = aoLimpar,
            )

            Text(versao, color = p.textoSuave, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 18.dp))
            Text(tr("As atualizações chegam pela Play Store."), color = p.textoSuave, fontSize = 14.sp, lineHeight = 20.sp)
        }
    }

    escolha?.let { e ->
        Folha(e.titulo, aoFechar = { escolha = null }) {
            e.nota?.let { Text(it, color = p.textoSuave, fontSize = 15.sp, lineHeight = 20.sp, modifier = Modifier.padding(bottom = 6.dp)) }
            Column(Modifier.selectableGroup()) {
                e.opcoes.forEach { (id, nome) ->
                    val ativo = id == e.atual
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 52.dp)
                            .selectable(selected = ativo, role = Role.RadioButton) { escolha = null; if (!ativo) e.escolher(id) },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(Modifier.size(24.dp).border(if (ativo) 7.dp else 2.dp, p.texto, CircleShape))
                        Text(nome, color = p.texto, fontSize = 17.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    volume?.let { (titulo, chave, padrao) ->
        Folha(titulo, aoFechar = { volume = null }) {
            LinhaSlider(titulo, valores.numero(chave, padrao), { valores.mudar(chave, it) })
            BotaoSuave(tr("Fechar")) { volume = null }
        }
    }

    escrita?.let { (titulo, chave) ->
        Folha(titulo, aoFechar = { escrita = null }) {
            // o nome tem limite de 24 letras, o @ não
            CampoTexto(valores.texto(chave, ""), if (chave == "marca_texto") tr("@seuperfil") else titulo) {
                if (chave != "perfil_nome" || it.length <= 24) valores.mudar(chave, it)
            }
            BotaoDestaque(tr("Feito"), Modifier.padding(top = 14.dp)) { escrita = null }
        }
    }
}

/** O nome de uma parte dos ajustes, com uma linha em cima. */
@Composable
private fun Parte(texto: String) {
    Linha()
    Text(
        texto, color = LocalPaleta.current.texto, fontSize = 22.sp, lineHeight = 26.sp, fontFamily = FonteSecao, fontWeight = FontWeight(750),
        modifier = Modifier.padding(top = 14.dp, bottom = 2.dp).semantics { heading() },
    )
}

/** Liga e desliga: o toque vale na linha inteira. */
@Composable
private fun LinhaLiga(titulo: String, detalhe: String?, ligado: Boolean, aoMudar: (Boolean) -> Unit) {
    val p = LocalPaleta.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = 54.dp).toggleable(value = ligado, role = Role.Switch, onValueChange = aoMudar).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(titulo, color = p.texto, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold)
            if (detalhe != null) Text(detalhe, color = p.textoSuave, fontSize = 14.sp, lineHeight = 19.sp)
        }
        Switch(
            checked = ligado,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedTrackColor = p.roxo,
                checkedThumbColor = p.sobreRoxo,
                uncheckedTrackColor = p.borda,
                uncheckedThumbColor = p.bordaCampo,
                uncheckedBorderColor = p.bordaCampo,
            ),
        )
    }
}

/** Claro, escuro ou como o celular. */
@Composable
private fun Tema(atual: String, aoEscolher: (String) -> Unit) {
    val p = LocalPaleta.current
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(tr("Tema"), color = p.texto, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold)
        Text(tr("Automático segue o modo do seu celular."), color = p.textoSuave, fontSize = 14.sp, lineHeight = 19.sp)
        Row(
            Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(p.superficie).padding(3.dp).selectableGroup(),
        ) {
            listOf("auto" to tr("Automático"), "claro" to tr("Claro"), "escuro" to tr("Escuro")).forEach { (id, nome) ->
                val ativo = id == atual
                Box(
                    Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(8.dp))
                        .background(if (ativo) (if (p.escuro) p.superficie2 else p.fundo) else p.superficie)
                        .selectable(selected = ativo, role = Role.RadioButton) { aoEscolher(id) },
                    contentAlignment = Alignment.Center,
                ) { Text(nome, color = p.texto, fontSize = 15.sp, fontWeight = FontWeight(if (ativo) 700 else 500), textAlign = TextAlign.Center) }
            }
        }
    }
}
