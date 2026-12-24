package ai.editando.app.ui

import ai.editando.app.tr

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.editando.app.Atualizacao
import ai.editando.app.Preferencias
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun TelaAjustes(prefs: Preferencias) {
    val p = LocalPaleta.current
    val contexto = LocalContext.current
    val escopo = rememberCoroutineScope()
    var limpeza by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
    ) {
        Cabecalho(tr("Ajustes"), tr("Os padrões de cada vídeo novo. Dá para mudar em cada projeto."))

        Column(Modifier.padding(horizontal = 16.dp)) {
            TituloSecao(tr("Seu perfil"))
            Cartao {
                CampoTexto(prefs.texto("perfil_nome", ""), tr("Como a gente te chama")) {
                    if (it.length <= 24) prefs.mudar("perfil_nome", it)
                }
                Divisor()
                LinhaSegmentos(
                    tr("Meta de vídeos por semana"), tr("Aparece no início do app."),
                    listOf("2" to "2", "3" to "3", "5" to "5", "7" to tr("Todo dia")),
                    prefs.numero("meta_semana", 3f).toInt().toString(),
                ) { prefs.mudar("meta_semana", it.toFloat()) }
            }

            TituloSecao(tr("Idioma"))
            Cartao {
                Pilulas(
                    ai.editando.app.Idioma.NOMES.map { (id, nome) -> id to (if (id == "auto") ai.editando.app.tr("Automático") else nome) },
                    prefs.texto("idioma_app", "auto"),
                ) {
                    prefs.mudarAgora("idioma_app", it)
                    ai.editando.app.Idioma.iniciar(contexto.applicationContext, it)
                    // reinicia o app para todos os textos trocarem de idioma
                    val abrir = contexto.packageManager.getLaunchIntentForPackage(contexto.packageName)
                    abrir?.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    contexto.startActivity(abrir)
                    Runtime.getRuntime().exit(0)
                }
            }

            TituloSecao(tr("Aparência"))
            Cartao {
                LinhaSegmentos(
                    tr("Tema"), tr("Automático segue o modo do seu celular."),
                    listOf("auto" to tr("Automático"), "claro" to tr("Claro"), "escuro" to tr("Escuro")),
                    prefs.tema,
                ) { prefs.mudarTema(it) }
            }

            TituloSecao(tr("Estilo padrão"))
            Cartao {
                Pilulas(
                    ESTILOS.map { it.id to it.nome },
                    prefs.texto("estilo_padrao", "viral"),
                ) { prefs.mudar("estilo_padrao", it) }
            }

            TituloSecao(tr("Exportação"))
            Cartao {
                LinhaSegmentos(
                    tr("Resolução"), null,
                    listOf("720" to "720p", "1080" to "1080p", "1440" to "2K"),
                    prefs.texto("resolucao", "1080"),
                ) { prefs.mudar("resolucao", it) }
                LinhaSegmentos(
                    tr("Quadros por segundo"), null,
                    listOf("24" to "24", "30" to "30", "60" to "60"),
                    prefs.texto("fps", "30"),
                ) { prefs.mudar("fps", it) }
                LinhaSegmentos(
                    tr("Qualidade"), tr("Alta gera arquivos maiores."),
                    listOf("leve" to tr("Leve"), "normal" to tr("Normal"), "alta" to tr("Alta")),
                    prefs.texto("qualidade_video", "normal"),
                ) { prefs.mudar("qualidade_video", it) }
                RotuloAjuste(tr("Formato padrão"))
                Pilulas(
                    listOf("9:16" to "9:16", "1:1" to "1:1", "4:5" to "4:5", "16:9" to "16:9"),
                    prefs.texto("formato", "9:16"),
                ) { prefs.mudar("formato", it) }
                Divisor()
                LinhaSwitch(
                    tr("Salvar na galeria"), tr("O vídeo pronto vai direto para a galeria"),
                    prefs.ligado("salvar_galeria", true),
                ) { prefs.mudar("salvar_galeria", it) }
            }

            TituloSecao(tr("Legendas"))
            Cartao {
                LinhaSegmentos(
                    tr("Idioma da fala"), null,
                    listOf("pt" to tr("Português"), "en" to tr("Inglês"), "es" to tr("Espanhol"), "fr" to tr("Francês"), "auto" to tr("Detectar")),
                    prefs.texto("idioma", ai.editando.app.Idioma.atual),
                ) { prefs.mudar("idioma", it) }
                var posicao by remember { mutableStateOf(prefs.texto("leg_posicao", "meio_baixo")) }
                var tamanho by remember { mutableStateOf(prefs.texto("leg_tamanho", "m")) }
                Text(tr("Posição"), fontSize = 15.sp, fontWeight = FontWeight.Medium, color = LocalPaleta.current.texto, modifier = Modifier.padding(top = 8.dp))
                Pilulas(
                    listOf(
                        "cima" to tr("Em cima"), "meio" to tr("Meio"), "esquerda" to tr("Meio-esquerda"),
                        "direita" to tr("Meio-direita"), "meio_baixo" to tr("Meio-baixo"), "baixo" to tr("Embaixo"),
                    ),
                    posicao,
                ) { posicao = it; prefs.mudar("leg_posicao", it) }
                LinhaSegmentos(
                    tr("Tamanho"), null,
                    listOf("pp" to tr("Mínima"), "p" to tr("Pequena"), "m" to tr("Média"), "g" to tr("Grande")),
                    tamanho,
                ) { tamanho = it; prefs.mudar("leg_tamanho", it) }
                Divisor()
                LinhaSwitch(
                    tr("Corrigir palavras automaticamente"), tr("Arruma erros comuns de transcrição"),
                    prefs.ligado("leg_corrigir", true),
                ) { prefs.mudar("leg_corrigir", it) }
            }

            TituloSecao(tr("Áudio"))
            Cartao {
                LinhaSwitch(tr("Melhorar voz"), tr("Voz mais clara e presente"), prefs.ligado("audio_voz", true)) {
                    prefs.mudar("audio_voz", it)
                }
                LinhaSwitch(tr("Reduzir ruído"), tr("Tira chiado e barulho de fundo"), prefs.ligado("audio_ruido", true)) {
                    prefs.mudar("audio_ruido", it)
                }
                LinhaSwitch(tr("Nivelar volume"), tr("Volume no padrão das redes sociais"), prefs.ligado("audio_nivelar", true)) {
                    prefs.mudar("audio_nivelar", it)
                }
                Divisor()
                LinhaSlider(tr("Volume dos efeitos sonoros"), prefs.numero("volume_sfx", 80f), { prefs.mudar("volume_sfx", it) })
                LinhaSlider(tr("Volume da música de fundo"), prefs.numero("volume_musica", 25f), { prefs.mudar("volume_musica", it) })
            }

            TituloSecao(tr("Cor"))
            Cartao {
                LinhaSwitch(
                    tr("Correção automática de cor"), tr("Arruma brilho, contraste e vídeos de iPhone (HDR)"),
                    prefs.ligado("cor_auto", true),
                ) { prefs.mudar("cor_auto", it) }
            }

            TituloSecao(tr("Marca d'água"))
            Cartao {
                LinhaSwitch(
                    tr("Colocar meu @ nos vídeos"), null,
                    prefs.ligado("marca_ligada", false),
                ) { prefs.mudar("marca_ligada", it) }
                if (prefs.ligado("marca_ligada", false)) {
                    CampoTexto(prefs.texto("marca_texto", ""), tr("@seuperfil")) { prefs.mudar("marca_texto", it) }
                }
            }

            TituloSecao(tr("Notificações"))
            Cartao {
                LinhaSwitch(
                    tr("Avisar quando o vídeo ficar pronto"), null,
                    prefs.ligado("notif_pronto", true),
                ) { prefs.mudar("notif_pronto", it) }
            }

            TituloSecao(tr("Armazenamento"))
            Cartao {
                Text(
                    tr("Arquivos temporários das edições ficam guardados para acelerar o próximo vídeo."),
                    color = p.textoSuave,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                )
                limpeza?.let { Text(it, color = p.verde, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp)) }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = {
                    escopo.launch {
                        val mb = withContext(Dispatchers.IO) {
                            val pastas = listOf(contexto.cacheDir, ai.editando.app.Saidas.pasta(contexto))
                            val tamanho = pastas.sumOf { d -> d.walkBottomUp().filter { it.isFile }.sumOf { it.length() } }
                            pastas.forEach { d -> d.listFiles()?.forEach { it.deleteRecursively() } }
                            tamanho / (1024.0 * 1024.0)
                        }
                        limpeza = tr("Pronto! %.1f MB liberados.").format(mb)
                    }
                }) { Text(tr("Limpar arquivos temporários"), color = p.roxoTexto) }
            }

            TituloSecao(tr("Sobre"))
            Cartao {
                Text(
                    tr("Editando.ai {0} (versão {1})", Atualizacao.nomeAtual(contexto), Atualizacao.numeroAtual(contexto)),
                    color = p.texto,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    tr("As atualizações chegam pela Play Store."),
                    color = p.textoSuave,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun RotuloAjuste(texto: String) {
    Text(
        texto,
        color = LocalPaleta.current.texto,
        fontSize = 15.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(top = 8.dp),
    )
}
