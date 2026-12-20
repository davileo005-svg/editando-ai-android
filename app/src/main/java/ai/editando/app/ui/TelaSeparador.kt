package ai.editando.app.ui

import ai.editando.app.tr

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.MicExternalOn
import androidx.compose.material.icons.outlined.MusicOff
import androidx.compose.material.icons.outlined.Splitscreen
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.editando.app.kit.ArquivoSalvo
import ai.editando.app.kit.Galeria
import ai.editando.app.kit.InfoMidia
import ai.editando.app.kit.Midia
import ai.editando.app.kit.SaidaAac
import ai.editando.app.kit.SaidaMp3
import ai.editando.app.kit.SaidaWav
import ai.editando.app.kit.Separador
import ai.editando.app.kit.TipoArquivo
import ai.editando.app.kit.tempoTexto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun TelaSeparador(aoVoltar: () -> Unit) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    val tarefa = remember { Tarefa() }
    val separador = remember { Separador(ctx.applicationContext) }
    var uri by remember { mutableStateOf<Uri?>(null) }
    var info by remember { mutableStateOf<InfoMidia?>(null) }
    var miniatura by remember { mutableStateOf<Bitmap?>(null) }
    var erroArquivo by remember { mutableStateOf("") }
    // instrumental, voz, video, ambos
    var modo by remember { mutableStateOf("instrumental") }
    var formato by remember { mutableStateOf("mp3") }
    val prontos = remember { mutableStateListOf<Pair<String, ArquivoSalvo>>() }
    var modeloPronto by remember { mutableStateOf(separador.modeloPronto()) }

    DisposableEffect(Unit) {
        onDispose {
            tarefa.resetar()
            File(ctx.cacheDir, "kit/separador").deleteRecursively()
        }
    }

    LaunchedEffect(uri) {
        val u = uri ?: return@LaunchedEffect
        info = null; miniatura = null; erroArquivo = ""; prontos.clear()
        val i = withContext(Dispatchers.IO) { try { Midia.info(ctx, u) } catch (_: Exception) { null } }
        if (i == null || !i.temAudio) {
            erroArquivo = if (i != null) tr("Esse arquivo não tem som para separar.") else tr("Não consegui abrir esse arquivo. Tente outro.")
            uri = null
            return@LaunchedEffect
        }
        if (i.duracaoS > Separador.MAX_MINUTOS * 60) {
            erroArquivo = tr("Esse arquivo tem {0}. O separador aceita até {1} minutos: corte um trecho menor.", tempoTexto(i.duracaoS), Separador.MAX_MINUTOS)
            uri = null
            return@LaunchedEffect
        }
        info = i
        modo = if (i.temVideo) "video" else "instrumental"
        if (i.temVideo) miniatura = withContext(Dispatchers.IO) {
            val r = MediaMetadataRetriever()
            try { r.setDataSource(ctx, u); r.getFrameAtTime(500_000)?.let { Bitmap.createScaledBitmap(it, 160, (it.height * 160 / it.width).coerceAtLeast(1), true) } }
            catch (_: Exception) { null } finally { r.release() }
        }
    }

    TelaFerramenta(
        titulo = tr("Separar voz e música"),
        subtitulo = tr("Tire a voz de uma música, deixe só a voz, ou tire a música de fundo do seu vídeo. A inteligência artificial roda no seu celular."),
        aoVoltar = { if (tarefa.trabalhando) tarefa.cancelar(); aoVoltar() },
    ) {
        val i = info
        if (uri == null || i == null) {
            if (erroArquivo.isNotEmpty()) Aviso(erroArquivo)
            TituloKit(tr("1. Escolha a música ou o vídeo"))
            EscolherArquivo(aceitaAudio = true) { uri = it }
            if (!modeloPronto) Aviso(tr("Na primeira vez, o app baixa o separador de voz (67 MB). Use o Wi‑Fi. Depois disso funciona sem internet."))
            return@TelaFerramenta
        }

        TituloKit(tr("1. Arquivo"))
        CartaoArquivo(i, miniatura, if (tarefa.trabalhando) null else ({ uri = null; info = null; prontos.clear(); tarefa.estado = "ocioso" }))

        if (tarefa.estado == "pronto" && prontos.isNotEmpty()) {
            TituloKit(tr("Pronto!"))
            prontos.forEach { (titulo, a) -> CartaoPronto(titulo, a) }
            BotaoPrincipal(tr("Separar outro arquivo")) { uri = null; info = null; prontos.clear(); tarefa.estado = "ocioso" }
            return@TelaFerramenta
        }

        TituloKit(tr("2. O que você quer?"))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (i.temVideo) {
                OpcaoGrande(
                    tr("Tirar a música de fundo do vídeo"), tr("O vídeo continua igual, só com a sua voz. Bom para trocar a música depois."),
                    modo == "video", Icons.Outlined.MusicOff, habilitada = !tarefa.trabalhando,
                ) { modo = "video" }
            }
            OpcaoGrande(tr("Tirar a voz (instrumental)"), tr("Só a música, sem ninguém cantando. Para karaokê, cover ou fundo de vídeo."), modo == "instrumental", Icons.Outlined.LibraryMusic, habilitada = !tarefa.trabalhando) { modo = "instrumental" }
            OpcaoGrande(tr("Deixar só a voz"), tr("A voz sozinha, sem a música (acapella)."), modo == "voz", Icons.Outlined.MicExternalOn, habilitada = !tarefa.trabalhando) { modo = "voz" }
            OpcaoGrande(tr("Os dois separados"), tr("Um arquivo com a voz e outro com o instrumental."), modo == "ambos", Icons.Outlined.Splitscreen, habilitada = !tarefa.trabalhando) { modo = "ambos" }
        }

        if (modo != "video") {
            TituloKit(tr("3. Formato do arquivo"))
            Cartao {
                LinhaSegmentos(
                    tr("Salvar como"), if (formato == "mp3") tr("MP3 320 kbps: toca em qualquer lugar.") else tr("WAV: sem compressão, arquivo grande."),
                    listOf("mp3" to "MP3", "wav" to "WAV"), formato,
                ) { if (!tarefa.trabalhando) formato = it }
            }
        }

        when (tarefa.estado) {
            "trabalhando" -> CartaoProgresso(tarefa)
            "erro" -> CartaoErro(tarefa.erro) { tarefa.estado = "ocioso" }
            else -> {
                Spacer(Modifier.height(4.dp))
                Text(
                    tr("Leva mais ou menos 1 minuto para cada minuto de áudio (depende do celular). Esse tem {0}.", tempoTexto(i.duracaoS)),
                    color = p.textoSuave, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier,
                )
                BotaoPrincipal(tr("Separar")) {
                    val u = uri ?: return@BotaoPrincipal
                    val pasta = Galeria.temporaria(ctx, "separador")
                    val base = i.nome.substringBeforeLast('.').take(40).ifBlank { "Editando.ai" }
                    val m = modo
                    val f = formato
                    prontos.clear()
                    tarefa.rodar({
                        if (!separador.modeloPronto()) {
                            tarefa.etapa(tr("Baixando o separador (só na primeira vez)"))
                            separador.baixarModelo({ tarefa.progresso(it) }, { tarefa.cancelado })
                            modeloPronto = true
                        }
                        val res = separador.separar(
                            u, pasta,
                            aoEtapa = { tarefa.etapa(it) },
                            aoProgresso = { tarefa.progresso(it) },
                            aoEstimativa = { s -> tarefa.detalhe(if (s < 60) tr("falta menos de 1 min") else tr("faltam uns {0} min", (s + 30) / 60)) },
                            cancelado = { tarefa.cancelado },
                        )
                        val resultados = ArrayList<Pair<String, ArquivoSalvo>>()
                        fun exportarAudio(qual: File, titulo: String, sufixo: String) {
                            tarefa.etapa(tr("Salvando: ") + titulo.lowercase())
                            val arq = File(pasta, sufixo + "." + f)
                            val saida = if (f == "wav") SaidaWav(arq, Separador.TAXA) else SaidaMp3(arq, Separador.TAXA, 320)
                            try {
                                res.exportar(qual, saida, cancelado = { tarefa.cancelado }, aoProgresso = { tarefa.progresso(it) })
                                saida.fechar()
                            } catch (e: Exception) { saida.descartar(); throw e }
                            resultados += titulo to Galeria.salvar(ctx, arq, "$base ($sufixo).$f", TipoArquivo.Audio, if (f == "wav") "audio/wav" else "audio/mpeg")
                        }
                        when (m) {
                            "instrumental" -> exportarAudio(res.instrumental, tr("Instrumental (sem voz)"), "instrumental")
                            "voz" -> exportarAudio(res.voz, tr("Só a voz"), "voz")
                            "ambos" -> {
                                exportarAudio(res.voz, tr("Só a voz"), "voz")
                                exportarAudio(res.instrumental, tr("Instrumental (sem voz)"), "instrumental")
                            }
                            else -> {
                                tarefa.etapa(tr("Montando o vídeo só com a voz"))
                                val m4a = File(pasta, "voz.m4a")
                                val aac = SaidaAac(m4a, Separador.TAXA, 192)
                                try {
                                    res.exportar(res.voz, aac, cancelado = { tarefa.cancelado }, aoProgresso = { tarefa.progresso(it * 0.8f) })
                                    aac.fechar()
                                } catch (e: Exception) { aac.descartar(); throw e }
                                val mp4 = File(pasta, "video.mp4")
                                Midia.trocarAudioDoVideo(ctx, u, m4a, mp4) { tarefa.cancelado }
                                tarefa.progresso(1f)
                                resultados += tr("Vídeo sem a música de fundo") to Galeria.salvar(ctx, mp4, "$base (so voz).mp4", TipoArquivo.Video, "video/mp4")
                            }
                        }
                        res.instrumental.delete(); res.voz.delete()
                        File(pasta, "mix.f32").delete()
                        android.os.Handler(android.os.Looper.getMainLooper()).post { prontos.clear(); prontos.addAll(resultados) }
                    })
                }
            }
        }
    }
}
