package ai.editando.app

import ai.editando.app.modelos.CatalogoModelos
import ai.editando.app.modelos.ExportadorModelo
import ai.editando.app.modelos.Faixas
import ai.editando.app.modelos.MidiaEscolhida
import ai.editando.app.modelos.Mudancas
import ai.editando.app.modelos.SomModelo
import ai.editando.app.ui.AgendaSons
import ai.editando.app.ui.Analise
import ai.editando.app.ui.AnaliseViral
import ai.editando.app.ui.Combinacoes
import ai.editando.app.ui.EdicaoAutomatica
import ai.editando.app.ui.EditarFala
import ai.editando.app.ui.Exportacao
import ai.editando.app.ui.Fechamentos
import ai.editando.app.ui.Finais
import ai.editando.app.ui.Juncao
import ai.editando.app.ui.Momentos
import ai.editando.app.ui.Parte
import ai.editando.app.ui.PassosDaEdicao
import ai.editando.app.ui.Plano
import ai.editando.app.ui.Projeto
import ai.editando.app.ui.SomMarcado
import ai.editando.app.ui.SonsEfeito
import ai.editando.app.ui.VideoSalvo
import ai.editando.app.ui.escondida
import ai.editando.app.ui.estiloDasFrases
import ai.editando.app.ui.estiloPorId
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * A conferência da atualização, inteira, de uma vez só: cada item é testado UMA vez, com tempo máximo, e um erro num
 * item não para os outros. O resultado sai em files/bateria/resultado.txt e no registro com a marca "Bateria":
 *
 *     TESTE|estilo_viral|OK|...        TESTE|imagem_por_cima|ERRO|o motivo
 *
 * Se o app fechar no meio, é só abrir de novo: continua do teste seguinte.
 * Para repetir só o que falhou, passe os nomes em "so" (separados por vírgula).
 */
class Bateria(private val ctx: Context, private val prefs: Preferencias, private val aoAndar: (String) -> Unit) {
    private class Falhou(m: String) : Exception(m)
    private class Item(val nome: String, val segundos: Int, val fazer: suspend () -> String)

    private val pasta = File(ctx.filesDir, "bateria").apply { mkdirs() }
    private val itens = ArrayList<Item>()
    private val NOVOS = listOf(
        // os de fim de ano ficam de fora: eles saem da vitrine quando a época passa
        "defina-aura", "pode-me-chamar", "vou-dar-uma-volta", "dia-1-de-30", "foto-antiga", "anos-juntos", "receita-da-vo",
        "mae-com-minhas-roupas", "bom-dia", "ser-avo-e", "embalando-pedido", "o-que-voce-ve",
    )

    private fun item(nome: String, segundos: Int = 20, fazer: suspend () -> String) { itens += Item(nome, segundos, fazer) }
    private fun exigir(ok: Boolean, motivo: () -> String) { if (!ok) throw Falhou(motivo()) }

    // ---------- ajudas ----------

    private fun projeto(estilo: String = "viral", fala: Boolean = true): Pair<Projeto, String> {
        val (pr, video) = Provas.projeto(ctx, prefs, if (fala) 0 else 3)
        usar(pr, estilo)
        pr.musica = false
        return pr to video
    }

    private fun usar(pr: Projeto, id: String) {
        val c = Combinacoes.TODAS.firstOrNull { it.id == id }
        if (c != null) Combinacoes.usar(pr, c) else Combinacoes.usarEstilo(pr, estiloPorId(id))
    }

    /** Uma fala de 90 segundos, para testar as versões curtas sem precisar de um vídeo comprido. */
    private fun falaComprida(): List<Whisper.Palavra> {
        val frases = listOf(
            "Hoje eu vou te contar um segredo que ninguém fala.", "Eu demorei três anos para descobrir isso sozinho.", "O maior erro é achar que precisa de equipamento caro.",
            "Você só precisa do celular e de uma janela com luz.", "Primeiro passo, limpa a câmera com um pano seco.", "Segundo passo, grava perto da janela de manhã.",
            "Terceiro passo, fala olhando direto para a lente.", "Eu fiz isso por trinta dias e o resultado foi incrível.", "Salva esse vídeo e me conta nos comentários.",
        )
        var t = 0.4
        return (frases + frases).flatMap { f -> f.split(' ').map { w -> Whisper.Palavra(w, t, t + 0.34).also { t += 0.42 } }.also { t += 0.75 } }
    }

    private fun plano(pr: Projeto, dur: Double): Pair<Plano, List<Whisper.Palavra>> = Analise.planejar(pr.palavras ?: emptyList(), dur, pr, pr.velocidade.toFloatOrNull() ?: 1f)

    private fun sons(pr: Projeto, dur: Double = 8.0): List<SomMarcado> {
        val (p, ficam) = plano(pr, dur)
        val frases = Analise.frases(ficam, p, estiloDasFrases(pr))
        return AgendaSons.montar(pr, p, frases, Analise.destaques(frases, pr), emptyList(), "")
    }

    /** Exporta de verdade e confere o arquivo: abre, tem o tamanho certo, tem som e não está preto. */
    private suspend fun exportar(nome: String, pr: Projeto, video: String, emPe: Boolean = false, semTarja: Boolean = false, som: Boolean = true): Pair<VideoSalvo, String> {
        val exp = Exportacao(ctx)
        exp.iniciar(pr, video, prefs, mesmoAssim = true)
        try {
            while (exp.trabalhando) { aoAndar("$nome: ${(exp.progresso * 100).toInt()}%"); delay(250) }
        } catch (e: kotlinx.coroutines.CancellationException) {
            exp.cancelar(); throw e
        }
        val r = exp.resultado ?: throw Falhou("não exportou (${exp.estado}): ${exp.erro} ${exp.relatorio.take(300)}")
        val arq = File(pasta, "$nome.mp4")
        return withContext(Dispatchers.IO) {
            ctx.contentResolver.openInputStream(Uri.parse(r.uri))?.use { e -> arq.outputStream().use { e.copyTo(it) } }
            exigir(arq.length() > 30_000) { "o arquivo saiu com ${arq.length()} bytes" }
            val m = MediaMetadataRetriever()
            try {
                m.setDataSource(arq.path)
                fun n(k: Int) = m.extractMetadata(k)?.toIntOrNull() ?: 0
                val giro = n(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                val a = n(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH); val b = n(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                val (l, h) = if (giro % 180 == 0) a to b else b to a
                val ms = n(MediaMetadataRetriever.METADATA_KEY_DURATION)
                exigir(ms > 1500) { "o vídeo saiu com ${ms / 1000.0}s" }
                if (emPe) exigir(h > l * 1.7f) { "era para sair em pé (9:16) e saiu ${l}x$h" }
                val luz = listOf(0.2, 0.5, 0.8).mapNotNull { f -> m.getFrameAtTime((ms * f * 1000).toLong(), MediaMetadataRetriever.OPTION_CLOSEST) }.map { q ->
                    var s = 0L; var k = 0
                    for (y in 0 until q.height step 24) for (x in 0 until q.width step 24) { val c = q.getPixel(x, y); s += (c shr 16 and 255) + (c shr 8 and 255) + (c and 255); k += 3 }
                    if (semTarja) {
                        var t = 0L; var n = 0
                        for (y in 0 until q.height / 12 step 6) for (x in 0 until q.width step 12) { val c = q.getPixel(x, y); t += (c shr 16 and 255) + (c shr 8 and 255) + (c and 255); n += 3 }
                        exigir(t.toDouble() / n > 8) { "em cima saiu uma tarja preta no lugar do fundo borrado" }
                    }
                    q.recycle(); s.toDouble() / k
                }
                exigir(luz.size == 3) { "não deu para ler os quadros do vídeo" }
                exigir(luz.max() > 14) { "o vídeo saiu preto" }
                val ondas = if (som) Audio.deArquivo(arq, 8000) else FloatArray(0)
                exigir(!som || ondas.any { abs(it) > 0.02f }) { "o vídeo saiu sem som" }
                val estouro = ondas.count { abs(it) > 0.995f }.toDouble() / ondas.size.coerceAtLeast(1)
                exigir(estouro < 0.01) { "o som está estourando" }
                r to "${l}x$h, %.1fs".format(java.util.Locale.US, ms / 1000.0)
            } finally {
                m.release()
            }
        }
    }

    // ---------- os 13 itens ----------

    private fun preparar() {
        // 1. o Noite saiu
        item("01_sem_noite") {
            val achei = Combinacoes.TODAS.filter { it.id.contains("noite") || it.nome.contains("Noite") }
            exigir(achei.isEmpty()) { "ainda existe o estilo ${achei.first().nome}" }
            "${Combinacoes.TODAS.size + 5} estilos, nenhum é o Noite"
        }

        // 2. sem legenda quando ninguém fala
        item("02_sem_fala_sem_legenda") {
            val inventadas = listOf("[Música", "de", "fundo]", "(risos)", "♪").mapIndexed { i, w -> Whisper.Palavra(w, i * 0.5, i * 0.5 + 0.4) }
            val sobra = SemFala.semAnotacoes(inventadas)
            exigir(sobra.isEmpty()) { "sobrou na legenda: " + sobra.joinToString(" ") { it.texto } }
            "não sobrou nada"
        }

        // 3. adicionar e tirar palavra na legenda
        item("03_mexer_nas_palavras") {
            val a = Provas.FALA
            val mais = EditarFala.adicionar(a, 2, "grande", true)
            exigir(mais.size == a.size + 1 && mais.any { "grande" in it.texto }) { "a palavra nova não entrou" }
            exigir(mais.zipWithNext().all { (x, y) -> y.inicio >= x.inicio - 0.001 }) { "as palavras ficaram fora de ordem" }
            val menos = EditarFala.tirar(a, listOf(1))
            exigir(menos[1].escondida) { "a palavra tirada continua aparecendo" }
            exigir(!EditarFala.trazer(menos, listOf(1))[1].escondida) { "a palavra tirada não voltou" }
            "adiciona, tira e traz de volta"
        }

        // 4. modelos prontos
        item("04_modelos") {
            val c = withContext(Dispatchers.IO) { ai.editando.app.modelos.CatalogoModelos.local(ctx) }
            exigir(c.modelos.size >= 60) { "só ${c.modelos.size} modelos abriram" }
            val faltam = NOVOS.filter { id -> c.modelos.none { it.id == id } }
            exigir(faltam.isEmpty()) { "modelos novos que não abriram: $faltam" }
            "${c.modelos.size} modelos, os ${NOVOS.size} novos abriram"
        }

        // 5. os 15 estilos, cada um exportado de verdade
        for (id in listOf("viral", "cinematografico", "podcast", "publicitario", "clean") + Combinacoes.TODAS.map { it.id }) item("05_estilo_$id", 240) {
            val (pr, video) = projeto(id, fala = id != "jogo")
            exportar("05_estilo_$id", pr, video, emPe = id == "jogo", semTarja = id == "jogo").second
        }

        // 8. "Editar tudo pra mim": todas as combinações de tamanho e jeito montam uma edição que faz sentido
        for (jeito in listOf("auto", "animado", "calmo", "legenda")) item("08_opcoes_$jeito", 90) {
            val feitos = ArrayList<String>()
            for (tam in listOf("inteiro", "melhores", "60", "30", "15")) {
                val (pr, video) = projeto()
                val fala = falaComprida()
                pr.palavras = fala
                pr.pedeTamanho = tam; pr.pedeJeito = jeito; pr.pedeForte = tam != "inteiro"; pr.pedeFinal = tam == "30"
                EdicaoAutomatica.editar(ctx, pr, video, fala)
                exigir(!pr.musica) { "$tam: ligou música sozinho" }
                exigir(pr.legendas) { "$tam: desligou a legenda" }
                val d = plano(pr, fala.last().fim + 0.5).first.duracaoSaida
                val alvo = tam.toDoubleOrNull()
                exigir(d > 4) { "$tam: sobrou só ${d.toInt()}s" }
                if (alvo != null) exigir(d <= alvo + 2) { "pediu ${tam}s e ficou com ${d.toInt()}s" }
                feitos += "$tam=${d.toInt()}s"
            }
            feitos.joinToString(" ")
        }
        item("08_cortar_e_nao_cortar") {
            val (pr, video) = projeto()
            pr.pedeCortes = false
            EdicaoAutomatica.editar(ctx, pr, video, Provas.FALA)
            val sem = plano(pr, 8.6).first.let { it.duracaoSaida * it.velocidade }
            pr.pedeCortes = true
            EdicaoAutomatica.editar(ctx, pr, video, Provas.FALA)
            val com = plano(pr, 8.6).first.let { it.duracaoSaida * it.velocidade }
            exigir(com < sem - 0.2) { "cortar silêncios não mudou nada (%.1fs e %.1fs)".format(java.util.Locale.US, sem, com) }
            "%.1fs sem cortes, %.1fs com".format(java.util.Locale.US, sem, com)
        }
        for (jeito in listOf("animado", "calmo", "legenda")) item("08_tudo_pra_mim_$jeito", 240) {
            val (pr, video) = projeto()
            pr.pedeJeito = jeito; pr.pedeForte = jeito == "animado"; pr.pedeFinal = jeito == "animado"; pr.pedeVoz = true
            EdicaoAutomatica.editar(ctx, pr, video, Provas.FALA)
            exportar("08_tudo_pra_mim_$jeito", pr, video).second
        }

        // 9. as chamadas de final
        for (modelo in Finais.TODOS.map { it.id }.filter { it != "auto" }) item("09_final_$modelo", 200) {
            val (pr, video) = projeto("clean")
            pr.chamadaFinal = true; pr.modeloFinal = modelo; pr.textoChamada = "Siga para mais dicas"; pr.textoMarca = "@editando.ai"
            // só o fim do vídeo interessa
            pr.partes = listOf(Parte(1, Parte.TIRAR, 0.0, 2.6))
            exportar("09_final_$modelo", pr, video).second
        }

        // 10. imagem por cima, com a pessoa aparecendo
        item("10_imagem_por_cima", 240) {
            val (pr, video) = projeto()
            pr.imagens = listOf(Provas.noticia(ctx))
            exportar("10_imagem_por_cima", pr, video).second
        }
        // vídeo e foto juntos no mesmo projeto
        item("10_juntar_videos_e_foto", 300) {
            val uris = listOf(Uri.parse(Provas.fala(ctx)), Uri.fromFile(Provas.arquivo(ctx, R.raw.prova_noticia, "prova_noticia.jpg")), Uri.parse(Provas.jogo(ctx)))
            val (novas, ruins) = withContext(Dispatchers.IO) { Juncao.olhar(ctx, uris, 100) {} }
            exigir(ruins == 0 && novas.size == 3) { "$ruins arquivo(s) não abriram" }
            val todas = Juncao.arrumar(emptyList(), novas)
            val leve = Juncao.montar(ctx, todas) {}
            val (pr, _) = projeto()
            pr.midias = todas; pr.palavras = Provas.FALA; pr.videoTranscrito = leve
            exportar("10_juntar_videos_e_foto", pr, leve, semTarja = true).second
        }

        // a foto deitada aparece inteira o tempo todo, em qualquer movimento: as duas bordas pintadas têm de estar na tela
        item("10_foto_inteira", 300) {
            val foto = File(pasta, "bordas.png")
            val b = android.graphics.Bitmap.createBitmap(1600, 900, android.graphics.Bitmap.Config.ARGB_8888)
            android.graphics.Canvas(b).apply {
                drawColor(android.graphics.Color.WHITE)
                val p = android.graphics.Paint()
                p.color = android.graphics.Color.RED; drawRect(0f, 0f, 48f, 900f, p)
                p.color = android.graphics.Color.BLUE; drawRect(1552f, 0f, 1600f, 900f, p)
            }
            foto.outputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
            val tipos = listOf("aproximar", "afastar", "direita", "esquerda", "descer", "pulsar")
            val (novas, _) = withContext(Dispatchers.IO) { Juncao.olhar(ctx, tipos.map { Uri.fromFile(foto) }, 100) {} }
            exigir(novas.size == tipos.size) { "só ${novas.size} fotos abriram" }
            val todas = Juncao.arrumar(emptyList(), novas).mapIndexed { i, m -> m.copy(movimento = tipos[i], transicao = "nenhuma") }
            val leve = Juncao.montar(ctx, todas) {}
            val (pr, _) = projeto("clean")
            pr.midias = todas; pr.palavras = emptyList(); pr.legendas = false; pr.assinatura = false; pr.sfx = false; pr.musica = false; pr.videoTranscrito = leve
            val cenas = plano(pr, 1.0).first.cenas
            exigir(cenas.size == tipos.size) { "eram ${tipos.size} cenas e ficaram ${cenas.size}" }
            val medida = exportar("10_foto_inteira", pr, leve, som = false).second
            withContext(Dispatchers.IO) {
                val m = MediaMetadataRetriever()
                try {
                    m.setDataSource(File(pasta, "10_foto_inteira.mp4").path)
                    val lugares = HashSet<Int>()
                    for ((i, c) in cenas.withIndex()) for (f in listOf(0.06, 0.5, 0.94)) {
                        val q = m.getFrameAtTime(((c.inicio + (c.fim - c.inicio) * f) * 1_000_000).toLong(), MediaMetadataRetriever.OPTION_CLOSEST) ?: throw Falhou("não li o quadro da foto ${tipos[i]}")
                        val linha = (0 until q.width).map { q.getPixel(it, q.height / 2) }
                        // cor pura: o fundo borrado tem a mesma cor, só que lavada
                        val forte = { x: Int, a: Int, d: Int -> (x shr a and 255) > 205 && (x shr d and 255) < 55 && (x shr 8 and 255) < 55 }
                        val vermelho = linha.count { forte(it, 16, 0) }; val azul = linha.count { forte(it, 0, 16) }
                        lugares += linha.indexOfFirst { forte(it, 16, 0) }
                        // cada borda ocupa 3% da foto, que tem pelo menos 88% da tela
                        exigir(vermelho >= q.width * 0.018) { "${tipos[i]}: a borda esquerda da foto foi cortada" }
                        exigir(azul >= q.width * 0.018) { "${tipos[i]}: a borda direita da foto foi cortada" }
                        q.recycle()
                    }
                    exigir(lugares.size >= 4) { "a foto não se mexe" }
                } finally { m.release() }
            }
            "$medida, ${tipos.size} movimentos, as bordas aparecem sempre"
        }

        // 11. todos os efeitos sonoros abrem, têm volume bom e a batida cai dentro do som
        item("11_todos_os_sons", 180) {
            val ruins = ArrayList<String>()
            withContext(Dispatchers.IO) {
                for ((id, s) in SonsEfeito.SONS) {
                    val a = SonsEfeito.carregar(ctx, id, 44100)
                    val pico = a.maxOfOrNull { abs(it) } ?: 0f
                    when {
                        a.size < 400 -> ruins += "$id não abre"
                        pico < 0.05f -> ruins += "$id quase mudo"
                        s.batida > a.size / 44100.0 -> ruins += "$id com a batida fora do som"
                    }
                }
            }
            exigir(ruins.isEmpty()) { ruins.joinToString(", ") }
            "${SonsEfeito.SONS.size} sons, todos tocam"
        }
        item("11_sons_escolhidos_pelo_app") {
            val (pr, _) = projeto(); pr.sfx = true
            val l = sons(pr)
            exigir(l.isNotEmpty()) { "ligou os efeitos sonoros e nenhum entrou" }
            exigir(l.all { it.som in SonsEfeito.SONS }) { "escolheu um som que não existe" }
            // tirar um som num momento só
            val alvo = l.first()
            pr.partes = listOf(Parte(1, Parte.SOM, plano(pr, 8.0).first.paraEntrada(alvo.hora), plano(pr, 8.0).first.paraEntrada(alvo.hora) + 0.1, alvo.momento + ">fora"))
            val depois = sons(pr)
            exigir(depois.count { it.calado } == 1) { "tirar um som calou ${depois.count { it.calado }}" }
            "${l.size} sons no vídeo de exemplo, e dá para tirar um só"
        }

        // 12. mudar só uma parte
        item("12_so_uma_parte", 240) {
            val (pr, video) = projeto()
            val antes = plano(pr, 8.6).first.duracaoSaida
            pr.partes = listOf(Parte(1, Parte.TIRAR, 2.6, 5.3), Parte(2, Parte.SEM_LEGENDA, 6.0, 8.6), Parte(3, Parte.EFEITO, 0.0, 2.4, "brilhos", 80f), Parte(4, Parte.SEM_SONS, 0.0, 2.4))
            exigir(plano(pr, 8.6).first.duracaoSaida < antes - 1) { "tirar um pedaço não encurtou o vídeo" }
            exportar("12_so_uma_parte", pr, video).second
        }

        // 13. Desfazer e refazer
        item("13_desfazer") {
            val (pr, _) = projeto()
            val h = PassosDaEdicao(pr).apply { recomecar() }
            val zoom = pr.zoom; val vel = pr.velocidade
            pr.zoom = !zoom; h.guardar()
            pr.velocidade = if (vel == "1.3") "1.0" else "1.3"; h.guardar()
            pr.palavras = EditarFala.tirar(Provas.FALA, listOf(0)); h.guardar()
            h.desfazer(); exigir(pr.palavras?.first()?.escondida == false) { "não trouxe a palavra de volta" }
            h.desfazer(); exigir(pr.velocidade == vel) { "não voltou a velocidade" }
            h.desfazer(); exigir(pr.zoom == zoom) { "não voltou o zoom" }
            exigir(!h.podeDesfazer) { "sobrou passo para desfazer" }
            h.refazer(); exigir(pr.zoom != zoom) { "refazer não funcionou" }
            "3 passos para trás e 1 para a frente"
        }

        // 14. como o vídeo termina: cada efeito cobre a tela no último quadro, não aparece antes da hora e o som some junto
        for (id in Fechamentos.TODOS.map { it.id }) item("14_fim_$id", 200) {
            val (pr, video) = projeto("clean")
            exigir(pr.fechamento == "nenhum") { "o estilo Clean ainda escolhe um final sozinho: ${pr.fechamento}" }
            pr.partes = listOf(Parte(1, Parte.TIRAR, 0.0, 2.6))
            val semEfeito = plano(pr, 8.8).first.duracaoSaida
            pr.fechamento = id; pr.corFechamento = "roxo"; pr.duracaoFechamento = 1f; pr.cameraFechamento = id == "preto"
            val medida = exportar("14_fim_$id", pr, video).second
            val dur = plano(pr, 8.8).first.duracaoSaida
            val tempo = Fechamentos.tempo(pr, dur)
            withContext(Dispatchers.IO) {
                val arq = File(pasta, "14_fim_$id.mp4")
                val m = MediaMetadataRetriever()
                try {
                    m.setDataSource(arq.path)
                    val total = (m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toDoubleOrNull() ?: 0.0) / 1000
                    fun cores(t: Double): List<Int> {
                        val q = m.getFrameAtTime((t * 1_000_000).toLong(), MediaMetadataRetriever.OPTION_CLOSEST) ?: throw Falhou("não li o quadro em ${t}s")
                        val l = ArrayList<Int>()
                        for (y in 4 until q.height step q.height / 24) for (x in 4 until q.width step q.width / 14) l += q.getPixel(x, y)
                        q.recycle()
                        return l
                    }
                    /** Quanto as cores variam na tela: perto de zero quando ela está coberta por uma cor só. */
                    fun variacao(l: List<Int>) = listOf(16, 8, 0).maxOf { d -> val v = l.map { it shr d and 255 }; v.max() - v.min() }
                    val fim = cores(minOf(dur, total) - 0.01)
                    if (tempo == null) exigir(variacao(fim) > 60) { "sem efeito escolhido, o último quadro saiu coberto" }
                    else {
                        exigir(variacao(fim) < 28) { "no último quadro a tela não está coberta (variação ${variacao(fim)})" }
                        exigir(variacao(cores(tempo.de - 0.12)) > 60) { "o efeito apareceu antes da hora" }
                        exigir(dur > semEfeito + 0.3) { "não esperou a fala terminar: %.2fs e %.2fs".format(java.util.Locale.US, semEfeito, dur) }
                        val meio = fim.sortedBy { it and 255 }[fim.size / 2]
                        val luz = ((meio shr 16 and 255) + (meio shr 8 and 255) + (meio and 255)) / 3
                        if (id in setOf("preto", "flash", "olho", "tv")) exigir(luz < 24) { "era para acabar preto e acabou com luz $luz" }
                        if (id in setOf("branco", "luz")) exigir(luz > 205) { "era para acabar claro e acabou com luz $luz" }
                        val som = Audio.deArquivo(arq, 8000)
                        val ultimos = som.drop(((tempo.cheio - 0.02) * 8000).toInt().coerceAtMost(som.size))
                        if (!Fechamentos.temSom(id)) exigir(ultimos.none { abs(it) > 0.08f }) { "o som não sumiu junto com a imagem" }
                    }
                } finally { m.release() }
            }
            medida
        }
        // só os estilos que mostram o final deles na aba têm um; trocar de estilo não deixa sobra, e o que a pessoa escolheu fica
        item("14_fim_dos_estilos") {
            val (pr, _) = projeto("cinematografico")
            exigir(pr.fechamento == "cortina") { "Cinematográfico perdeu as barras: ${pr.fechamento}" }
            usar(pr, "historia"); exigir(pr.fechamento == "preto") { "História perdeu o escurecer: ${pr.fechamento}" }
            usar(pr, "clean"); exigir(pr.fechamento == "nenhum") { "sobrou um final no Clean: ${pr.fechamento}" }
            pr.fechamento = "tv"; pr.fechamentoDoEstilo = false
            usar(pr, "historia"); exigir(pr.fechamento == "tv") { "o estilo trocou o final que a pessoa escolheu" }
            val volta = Projeto(prefs, "viral").also { it.deJson(pr.paraJson()) }
            exigir(volta.fechamento == "tv") { "o final não foi guardado no rascunho" }
            val velho = pr.paraJson().apply { put("estilo", "clean"); put("combinacao", ""); remove("fechamento") }
            exigir(Projeto(prefs, "viral").also { it.deJson(velho) }.fechamento == "nenhum") { "o rascunho antigo do Clean ainda acaba com clarão" }
            "cada estilo com o seu, sem sobra"
        }

        // 15. exportar os modelos de verdade, em 1080p, com música, fotos e vídeos misturados
        fun modelo(nome: String, id: String, primeira: Int = 0, antes: Boolean = false, midia: (Int) -> MidiaEscolhida) = item("15_modelo_$nome", 400) {
            val m = withContext(Dispatchers.IO) { CatalogoModelos.local(ctx) }.modelos.firstOrNull { it.id == id } ?: throw Falhou("não achei o modelo $id")
            androidx.media3.effect.DebugTraceUtil.enableTracing = true
            val som = Faixas.porId(ctx, m.musica.faixa)?.let { SomModelo.DoApp(it, if (m.musica.inicio >= 0) m.musica.inicio else it.inicio) } ?: SomModelo.Nenhum
            val exp = ExportadorModelo(ctx).apply { primeiraTentativa = primeira; comoAntes = antes }
            exp.iniciar(m, m.grupos.mapIndexed { i, g -> g to midia(i) }.toMap(), Mudancas(), som, "pt", 1080, CatalogoModelos::fonte)
            var memoria = 0L
            try {
                while (exp.estado in setOf("preparando", "exportando", "salvando")) { memoria = maxOf(memoria, android.os.Debug.getPss()); aoAndar("$id: ${(exp.progresso * 100).toInt()}%"); delay(250) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                Log.i("Bateria", "TRACO $nome ${(exp.progresso * 100).toInt()}% ${exp.relato} ${androidx.media3.effect.DebugTraceUtil.generateTraceSummary().take(3000)}")
                exp.cancelar(); throw e
            }
            val r = exp.resultado ?: throw Falhou("não exportou: ${exp.erro} ${exp.relato}")
            val arq = File(pasta, "15_modelo_$nome.mp4")
            withContext(Dispatchers.IO) {
                ctx.contentResolver.openInputStream(Uri.parse(r.uri))?.use { e -> arq.outputStream().use { e.copyTo(it) } }
                val dur = ai.editando.app.modelos.duracaoVideo(ctx, Uri.fromFile(arq))
                exigir(abs(dur - m.duracao) < 0.7) { "era para ter ${m.duracao}s e saiu com ${dur}s. ${exp.relato}" }
            }
            exigir(exp.tentativas == primeira + 1) { "só saiu na tentativa ${exp.tentativas}: ${exp.relato}" }
            "${m.cenas.size} cenas, %.1fs, ${memoria / 1024} MB de memória".format(java.util.Locale.US, m.duracao)
        }
        val foto = MidiaEscolhida(Uri.fromFile(Provas.arquivo(ctx, R.raw.prova_noticia, "prova_noticia.jpg")), false, proporcao = 1000f / 760f)
        fun celular(de: Double = 0.0) = MidiaEscolhida(Uri.parse(Provas.celular(ctx)), true, 7.0, de, 1080f / 1920f)
        fun fala(de: Double = 0.0) = MidiaEscolhida(Uri.parse(Provas.fala(ctx)), true, 8.8, de, 540f / 960f)
        fun jogo(de: Double = 0.0) = MidiaEscolhida(Uri.parse(Provas.jogo(ctx)), true, 8.0, de, 1280f / 720f)
        modelo("16_fotos", "dump-rapido") { foto }
        modelo("16_videos", "dump-rapido") { celular(it * 0.4) }
        modelo("misturado", "dump-rapido") { i -> when (i % 4) { 0 -> foto; 1 -> celular(i * 0.3); 2 -> fala(i * 0.5); else -> jogo(i * 0.4) } }
        modelo("7_videos", "ninguem-viu") { celular(it * 0.9) }
        modelo("video_curto", "ser-avo-e") { jogo(7.9) }
        modelo("sem_musica", "fim-de-semana") { i -> if (i % 2 == 0) fala(i * 0.5) else foto }
        modelo("um_dia", "dia-qualquer") { i -> if (i % 3 == 0) foto else celular(i * 0.4) }
        modelo("7_cenas", "amiga-parabens") { i -> if (i == 0) celular() else fala() }
        modelo("fotos_antes", "dump-rapido", antes = true) { foto }
        modelo("videos_antes", "dump-rapido", antes = true) { celular(it * 0.4) }
        modelo("fora_antes", "dump-rapido", antes = true) { celular(it * 0.4) }
        modelo("fora_agora", "dump-rapido") { celular(it * 0.4) }
        modelo("modo_720", "ninguem-viu", 1) { i -> if (i % 2 == 0) celular(i * 0.5) else foto }
        modelo("modo_leve", "ninguem-viu", 2) { i -> if (i % 2 == 0) celular(i * 0.5) else foto }

        // 6. análise de viral, com fala e sem fala (usa vídeos que esta mesma conferência exporta)
        for (fala in listOf(true, false)) item(if (fala) "06_analise_com_fala" else "06_analise_sem_fala", 300) {
            val nome = if (fala) "06_analise_com_fala" else "06_analise_sem_fala"
            val (pr, video) = projeto(if (fala) "viral" else "jogo", fala)
            val (salvo, _) = exportar(nome, pr, video)
            val laudo = withContext(Dispatchers.IO) { AnaliseViral.analisar(ctx, salvo, { _, _ -> }, { false }) } ?: throw Falhou("a análise não terminou")
            exigir(laudo.achados.isNotEmpty()) { "a análise não disse nada" }
            val promessa = laudo.achados.firstOrNull { Regex("\\d ?%|vai viralizar|garant").containsMatchIn(it.titulo + it.texto) }
            exigir(promessa == null) { "deu falsa esperança: ${promessa?.titulo}" }
            "${laudo.bons.size} coisas boas, ${laudo.arrumar.size} para arrumar"
        }
    }

    suspend fun rodar(so: Set<String>) {
        prefs.mudar("resolucao", "720"); prefs.mudar("salvar_galeria", false); prefs.mudar("notif_pronto", false)
        preparar()
        val saida = File(pasta, "resultado.txt")
        val pedidos = File(pasta, "lista.txt")
        val comecou = File(pasta, "comecou.txt")
        fun feitos() = if (saida.exists()) saida.readLines().filter { it.startsWith("TESTE|") }.map { it.split('|')[1] }.toSet() else emptySet()
        // o app fechou no meio da conferência: anota quem derrubou e segue do próximo, sem repetir nada
        if (pedidos.exists()) {
            val caiu = if (comecou.exists()) comecou.readText().trim() else ""
            if (caiu.isNotEmpty() && caiu !in feitos()) saida.appendText("TESTE|$caiu|ERRO|o app fechou ou travou neste teste (ver quedas.log)|0s\n")
        } else pedidos.writeText((if (so.isEmpty()) itens else itens.filter { it.nome in so }).joinToString("\n") { it.nome })
        val nomes = pedidos.readLines().filter { it.isNotBlank() }
        val prontos = feitos()
        val lista = itens.filter { it.nome in nomes && it.nome !in prontos }
        for ((i, it) in lista.withIndex()) {
            comecou.writeText(it.nome)
            aoAndar("${i + 1}/${lista.size} ${it.nome}")
            val t0 = System.currentTimeMillis()
            val linha = try {
                val r = withTimeoutOrNull(it.segundos * 1000L) { it.fazer() }
                if (r == null) "TESTE|${it.nome}|ERRO|passou de ${it.segundos}s e foi parado" else "TESTE|${it.nome}|OK|$r"
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                "TESTE|${it.nome}|ERRO|" + (if (e is Falhou) e.message else Log.getStackTraceString(e).take(900)).orEmpty().replace('\n', ' ')
            } + "|${(System.currentTimeMillis() - t0) / 1000}s"
            saida.appendText(linha + "\n")
            Log.i("Bateria", linha)
        }
        val linhas = saida.readLines().filter { it.startsWith("TESTE|") }
        val fim = "FIM|${linhas.size} testes|${linhas.count { it.split('|').getOrNull(2) == "ERRO" }} com erro"
        saida.appendText(fim + "\n")
        Log.i("Bateria", fim)
        aoAndar(fim)
    }
}

@Composable
internal fun TelaBateria(prefs: Preferencias, so: String) {
    val ctx = LocalContext.current.applicationContext
    var agora by remember { mutableStateOf("Começando") }
    Column(Modifier.padding(24.dp).verticalScroll(rememberScrollState())) { Text("Conferência da atualização\n$agora", color = Color.White) }
    LaunchedEffect(Unit) { Bateria(ctx, prefs) { agora = it }.rodar(so.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()) }
}
