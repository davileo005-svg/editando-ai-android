package ai.editando.app.ui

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
    var procurando by remember { mutableStateOf(false) }
    var resultado by remember { mutableStateOf<String?>(null) }
    var temNova by remember { mutableStateOf(false) }
    var limpeza by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
    ) {
        Cabecalho("Ajustes", "Os padrões de cada vídeo novo. Dá para mudar em cada projeto.")

        Column(Modifier.padding(horizontal = 16.dp)) {
            TituloSecao("Seu perfil")
            Cartao {
                CampoTexto(prefs.texto("perfil_nome", ""), "Como a gente te chama") {
                    if (it.length <= 24) prefs.mudar("perfil_nome", it)
                }
                Divisor()
                LinhaSegmentos(
                    "Meta de vídeos por semana", "Aparece no início do app.",
                    listOf("2" to "2", "3" to "3", "5" to "5", "7" to "Todo dia"),
                    prefs.numero("meta_semana", 3f).toInt().toString(),
                ) { prefs.mudar("meta_semana", it.toFloat()) }
            }

            TituloSecao("Aparência")
            Cartao {
                LinhaSegmentos(
                    "Tema", "Automático segue o modo do seu celular.",
                    listOf("auto" to "Automático", "claro" to "Claro", "escuro" to "Escuro"),
                    prefs.tema,
                ) { prefs.mudarTema(it) }
            }

            TituloSecao("Estilo padrão")
            Cartao {
                Pilulas(
                    ESTILOS.map { it.id to it.nome },
                    prefs.texto("estilo_padrao", "viral"),
                ) { prefs.mudar("estilo_padrao", it) }
            }

            TituloSecao("Exportação")
            Cartao {
                LinhaSegmentos(
                    "Resolução", null,
                    listOf("720" to "720p", "1080" to "1080p", "1440" to "2K"),
                    prefs.texto("resolucao", "1080"),
                ) { prefs.mudar("resolucao", it) }
                LinhaSegmentos(
                    "Quadros por segundo", null,
                    listOf("24" to "24", "30" to "30", "60" to "60"),
                    prefs.texto("fps", "30"),
                ) { prefs.mudar("fps", it) }
                LinhaSegmentos(
                    "Qualidade", "Alta gera arquivos maiores.",
                    listOf("leve" to "Leve", "normal" to "Normal", "alta" to "Alta"),
                    prefs.texto("qualidade_video", "normal"),
                ) { prefs.mudar("qualidade_video", it) }
                RotuloAjuste("Formato padrão")
                Pilulas(
                    listOf("9:16" to "9:16", "1:1" to "1:1", "4:5" to "4:5", "16:9" to "16:9"),
                    prefs.texto("formato", "9:16"),
                ) { prefs.mudar("formato", it) }
                Divisor()
                LinhaSwitch(
                    "Salvar na galeria", "O vídeo pronto vai direto para a galeria",
                    prefs.ligado("salvar_galeria", true),
                ) { prefs.mudar("salvar_galeria", it) }
            }

            TituloSecao("Legendas")
            Cartao {
                LinhaSegmentos(
                    "Idioma da fala", null,
                    listOf("pt" to "Português", "en" to "Inglês", "es" to "Espanhol", "auto" to "Detectar"),
                    prefs.texto("idioma", "pt"),
                ) { prefs.mudar("idioma", it) }
                LinhaSegmentos(
                    "Precisão", "Precisa baixa ~190 MB e demora mais em celular simples.",
                    listOf("rapida" to "Rápida (60 MB)", "precisa" to "Precisa"),
                    prefs.texto("qualidade", "rapida"),
                ) { prefs.mudar("qualidade", it) }
                var posicao by remember { mutableStateOf(prefs.texto("leg_posicao", "meio_baixo")) }
                var tamanho by remember { mutableStateOf(prefs.texto("leg_tamanho", "m")) }
                Text("Posição", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = LocalPaleta.current.texto, modifier = Modifier.padding(top = 8.dp))
                Pilulas(
                    listOf(
                        "cima" to "Em cima", "meio" to "Meio", "esquerda" to "Meio-esquerda",
                        "direita" to "Meio-direita", "meio_baixo" to "Meio-baixo", "baixo" to "Embaixo",
                    ),
                    posicao,
                ) { posicao = it; prefs.mudar("leg_posicao", it) }
                LinhaSegmentos(
                    "Tamanho", null,
                    listOf("pp" to "Mínima", "p" to "Pequena", "m" to "Média", "g" to "Grande"),
                    tamanho,
                ) { tamanho = it; prefs.mudar("leg_tamanho", it) }
                Divisor()
                LinhaSwitch(
                    "Corrigir palavras automaticamente", "Arruma erros comuns de transcrição",
                    prefs.ligado("leg_corrigir", true),
                ) { prefs.mudar("leg_corrigir", it) }
            }

            TituloSecao("Áudio")
            Cartao {
                LinhaSwitch("Melhorar voz", "Voz mais clara e presente", prefs.ligado("audio_voz", true)) {
                    prefs.mudar("audio_voz", it)
                }
                LinhaSwitch("Reduzir ruído", "Tira chiado e barulho de fundo", prefs.ligado("audio_ruido", true)) {
                    prefs.mudar("audio_ruido", it)
                }
                LinhaSwitch("Nivelar volume", "Volume no padrão das redes sociais", prefs.ligado("audio_nivelar", true)) {
                    prefs.mudar("audio_nivelar", it)
                }
                Divisor()
                LinhaSlider("Volume dos efeitos sonoros", prefs.numero("volume_sfx", 80f), { prefs.mudar("volume_sfx", it) })
                LinhaSlider("Volume da música de fundo", prefs.numero("volume_musica", 25f), { prefs.mudar("volume_musica", it) })
            }

            TituloSecao("Cor")
            Cartao {
                LinhaSwitch(
                    "Correção automática de cor", "Arruma brilho, contraste e vídeos de iPhone (HDR)",
                    prefs.ligado("cor_auto", true),
                ) { prefs.mudar("cor_auto", it) }
            }

            TituloSecao("Marca d'água")
            Cartao {
                LinhaSwitch(
                    "Colocar meu @ nos vídeos", null,
                    prefs.ligado("marca_ligada", false),
                ) { prefs.mudar("marca_ligada", it) }
                if (prefs.ligado("marca_ligada", false)) {
                    CampoTexto(prefs.texto("marca_texto", ""), "@seuperfil") { prefs.mudar("marca_texto", it) }
                }
            }

            TituloSecao("Notificações")
            Cartao {
                LinhaSwitch(
                    "Avisar quando o vídeo ficar pronto", null,
                    prefs.ligado("notif_pronto", true),
                ) { prefs.mudar("notif_pronto", it) }
                LinhaSwitch(
                    "Avisar sobre novidades do app", null,
                    prefs.ligado("notif_novidades", true),
                ) { prefs.mudar("notif_novidades", it) }
            }

            TituloSecao("Armazenamento")
            Cartao {
                Text(
                    "Arquivos temporários das edições ficam guardados para acelerar o próximo vídeo.",
                    color = p.textoSuave,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                )
                limpeza?.let { Text(it, color = p.verde, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp)) }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = {
                    escopo.launch {
                        val mb = withContext(Dispatchers.IO) {
                            val tamanho = contexto.cacheDir.walkBottomUp().filter { it.isFile }.sumOf { it.length() }
                            contexto.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                            tamanho / (1024.0 * 1024.0)
                        }
                        limpeza = "Pronto! %.1f MB liberados.".format(mb)
                    }
                }) { Text("Limpar arquivos temporários", color = p.roxoTexto) }
            }

            TituloSecao("Atualizações")
            Cartao {
                Text(
                    "Editando.ai ${Atualizacao.nomeAtual(contexto)} (versão ${Atualizacao.numeroAtual(contexto)})",
                    color = p.texto,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                )
                resultado?.let {
                    Text(it, color = p.textoSuave, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        if (temNova) {
                            abrirLink(contexto, Atualizacao.LINK_APK)
                        } else {
                            procurando = true
                            escopo.launch {
                                val nova = Atualizacao.procurar(contexto)
                                temNova = nova != null
                                resultado = if (nova != null) "Saiu a ${nova.nome}." else "Você já está na versão mais nova."
                                procurando = false
                            }
                        }
                    },
                    enabled = !procurando,
                ) {
                    if (procurando) {
                        CircularProgressIndicator(strokeWidth = 2.dp, color = p.roxo, modifier = Modifier.height(18.dp))
                    } else {
                        Text(if (temNova) "Baixar atualização" else "Procurar atualização", color = p.roxoTexto)
                    }
                }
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
