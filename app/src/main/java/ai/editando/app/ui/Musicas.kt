package ai.editando.app.ui

import ai.editando.app.Audio
import ai.editando.app.modelos.Faixa
import ai.editando.app.modelos.Faixas
import ai.editando.app.tr
import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import kotlin.math.abs
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Música de fundo: faixas gravadas por artistas de verdade e liberadas em domínio público (CC0),
 * as mesmas dos modelos prontos, ou uma música do celular da pessoa.
 */
object Musicas {
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("musicas", Context.MODE_PRIVATE)
    private fun pasta(ctx: Context) = File(ctx.filesDir, "musicas").apply { mkdirs() }
    fun importada(ctx: Context) = File(pasta(ctx), "importada")
    fun nomeImportada(ctx: Context): String = prefs(ctx).getString("nome_importada", "") ?: ""

    fun importar(ctx: Context, uri: Uri): Boolean = try {
        val tmp = File(pasta(ctx), "importada.tmp")
        ctx.contentResolver.openInputStream(uri)!!.use { i -> tmp.outputStream().use { i.copyTo(it) } }
        val nome = try {
            ctx.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
        } catch (_: Exception) { null }
        val certo = tmp.renameTo(importada(ctx))
        if (certo) prefs(ctx).edit().putString("nome_importada", (nome ?: "").substringBeforeLast('.')).remove("bpm_importada").remove("batida_importada").apply()
        certo
    } catch (_: Exception) {
        false
    }

    fun climas(ctx: Context): List<String> = Faixas.todas(ctx).map { it.clima }.distinct()
    fun doClima(ctx: Context, clima: String): List<Faixa> = Faixas.todas(ctx).let { t -> t.filter { it.clima == clima }.ifEmpty { t } }

    /** A faixa escolhida, ou a que foi sorteada do estilo. */
    fun faixa(ctx: Context, pr: Projeto): Faixa? = Faixas.porId(ctx, pr.faixaMusica) ?: Faixas.porId(ctx, pr.faixaSorteada)

    /**
     * No automático, sorteia uma música do estilo e guarda no projeto: a que a pessoa ouve na prévia é a mesma que sai
     * no vídeo. [outra] troca por uma diferente.
     */
    fun sortear(ctx: Context, pr: Projeto, outra: Boolean = false) {
        if (!pr.musica || pr.faixaMusica == "importada") {
            val b = if (pr.musica) prefs(ctx).getFloat("bpm_importada", 0f) else 0f
            val f = if (b > 0f) Compasso.fase(b.toDouble(), prefs(ctx).getFloat("batida_importada", 0f).toDouble(), pr.inicioMusica.coerceAtLeast(0f).toDouble()) else 0f
            if (pr.bpmMusica != b) pr.bpmMusica = b
            if (pr.faseMusica != f) pr.faseMusica = f
            return
        }
        if (Faixas.porId(ctx, pr.faixaMusica) == null) {
            val l = doClima(ctx, pr.climaMusica)
            if (outra || l.none { it.id == pr.faixaSorteada }) {
                val ultima = prefs(ctx).getString("ultima", "")
                l.filter { it.id != ultima && it.id != pr.faixaSorteada }.ifEmpty { l }.randomOrNull()?.let {
                    prefs(ctx).edit().putString("ultima", it.id).apply()
                    pr.faixaSorteada = it.id
                }
            }
        }
        val b = faixa(ctx, pr)?.bpm?.toFloat() ?: 0f
        if (b != pr.bpmMusica) pr.bpmMusica = b
        // as músicas do app começam, na melhor parte, bem em cima da batida; em outro começo, calcula onde ela cai
        val fase = faixa(ctx, pr)?.takeIf { b > 0f }?.let { Compasso.fase(b.toDouble(), it.inicio, comeco(it, pr)) } ?: 0f
        if (fase != pr.faseMusica) pr.faseMusica = fase
    }

    /** Descobre o ritmo da música do celular uma vez só. Rodar fora da tela principal. */
    fun medirImportada(ctx: Context, pr: Projeto) {
        if (!pr.musica || pr.faixaMusica != "importada" || prefs(ctx).contains("bpm_importada")) return
        val r = try { Compasso.achar(Audio.deArquivo(importada(ctx), 11025), 11025) } catch (_: Throwable) { null }
        prefs(ctx).edit().putFloat("bpm_importada", r?.first?.toFloat() ?: 0f).putFloat("batida_importada", r?.second?.toFloat() ?: 0f).apply()
    }

    fun comeco(f: Faixa, pr: Projeto): Double = if (pr.inicioMusica < 0) f.inicio else pr.inicioMusica.toDouble().coerceIn(0.0, maxOf(0.0, f.dur - 8))

    /** A música pronta para misturar: do ponto escolhido, no volume certo e do tamanho do vídeo. */
    fun amostras(ctx: Context, pr: Projeto, dur: Double, taxa: Int, aoAbrir: () -> Unit): FloatArray {
        val m = if (pr.faixaMusica == "importada") {
            val f = importada(ctx)
            if (!f.exists()) return FloatArray(0)
            aoAbrir()
            val tudo = Audio.deArquivo(f, taxa)
            val de = (pr.inicioMusica.coerceAtLeast(0f) * taxa).toInt().coerceIn(0, maxOf(0, tudo.size - taxa))
            tudo.copyOfRange(de, minOf(tudo.size, de + ((dur + 1) * taxa).toInt()))
        } else {
            val f = faixa(ctx, pr) ?: return FloatArray(0)
            val ini = comeco(f, pr)
            val resta = if (f.dur > 0) f.dur - ini - 0.7 else 60.0
            // no máximo 2 minutos e meio baixados; se o vídeo for maior, a música emenda nela mesma
            val arq = Faixas.trecho(ctx, f, ini, minOf(dur + 0.5, resta, 150.0).coerceAtLeast(4.0))
            aoAbrir()
            Audio.deArquivo(arq, taxa)
        }
        if (m.size < taxa) return m
        igualar(m)
        return repetir(m, (dur * taxa).toInt() + taxa / 2, taxa)
    }

    /** Umas músicas vêm baixinhas e outras estourando: deixa todas no mesmo volume. */
    private fun igualar(m: FloatArray) {
        var s = 0.0
        var pico = 0f
        for (v in m) { s += v * v; if (abs(v) > pico) pico = abs(v) }
        val rms = sqrt(s / m.size).toFloat()
        if (rms < 0.0005f) return
        val g = minOf(0.14f / rms, 0.95f / pico * 1.6f)
        for (i in m.indices) m[i] = (m[i] * g).coerceIn(-1f, 1f)
    }

    /** Emenda a música nela mesma com 1 segundo de passagem suave. */
    private fun repetir(m: FloatArray, n: Int, taxa: Int): FloatArray {
        if (m.size >= n) return m
        val x = taxa.coerceAtMost(m.size / 4)
        val r = FloatArray(n)
        var pos = 0
        var primeira = true
        while (pos < n) {
            for (i in m.indices) {
                val o = pos + i
                if (o >= n) break
                var g = 1f
                if (!primeira && i < x) g = i / x.toFloat()
                if (i >= m.size - x) g *= (m.size - i) / x.toFloat()
                r[o] += m[i] * g
            }
            pos += m.size - x
            primeira = false
        }
        return r
    }

    /** O pedaço que toca junto com a prévia. */
    fun paraPrevia(ctx: Context, pr: Projeto): File? =
        if (pr.faixaMusica == "importada") importada(ctx).takeIf { it.exists() }
        else faixa(ctx, pr)?.let { val i = comeco(it, pr); Faixas.trecho(ctx, it, i, (if (it.dur > 0) it.dur - i - 0.7 else 40.0).coerceIn(6.0, 40.0)) }

    /** Um arquivo para a pessoa ouvir na hora. */
    fun paraOuvir(ctx: Context, id: String, pr: Projeto): File? =
        if (id == "importada") importada(ctx).takeIf { it.exists() }
        else Faixas.porId(ctx, id)?.let { Faixas.trecho(ctx, it, if (id == pr.faixaMusica) comeco(it, pr) else it.inicio, 25.0) }
}

private fun minutos(s: Double) = "%d:%02d".format((s / 60).toInt(), s.toInt() % 60)

@Composable
fun PainelMusica(pr: Projeto) {
    val p = LocalPaleta.current
    pr.alvo(pr.midias)?.let { m ->
        if (!pr.musica) { Explicacao(tr("O vídeo ainda está sem música. Toque em Todos e ligue a música de fundo.")); return }
        val v = pr.musicaDe(m)
        fun mudar(n: Float) { pr.midias = pr.midias.map { if (it.id == m.id) it.copy(musica = n.takeIf { x -> x != pr.volumeMusica }) else it } }
        LinhaSwitch(tr("Música nesta cena"), tr("Desligue para a música parar enquanto esta cena aparece"), v > 0f) { l -> mudar(if (l) pr.volumeMusica else 0f) }
        if (v > 0f) LinhaSlider(tr("Volume da música nesta cena"), v, { mudar(it) })
        return
    }
    val ctx = LocalContext.current
    LinhaSwitch(tr("Música de fundo"), tr("Gravadas por artistas de verdade e livres para postar"), pr.musica) { pr.musica = it; pr.musicaDoEstilo = false }
    val g = lembrarGavetas()
    if (!pr.musica) {
        Gaveta(g, tr("Sons em alta no TikTok")) { CartaoSomEmAlta() }
        return
    }

    val escopo = rememberCoroutineScope()
    var temImportada by remember { mutableStateOf(Musicas.importada(ctx).exists()) }
    var tocador by remember { mutableStateOf<MediaPlayer?>(null) }
    var tocando by remember { mutableStateOf("") }      // id que está tocando
    var carregando by remember { mutableStateOf("") }   // id que está baixando
    var aviso by remember { mutableStateOf("") }
    var mostrar by remember(pr.climaMusica) { mutableStateOf(3) }
    fun parar() {
        try { tocador?.release() } catch (_: Exception) {}
        tocador = null
        tocando = ""
        carregando = ""
    }
    DisposableEffect(Unit) { onDispose { parar() } }

    fun ouvir(id: String) {
        val era = tocando == id || carregando == id
        parar()
        aviso = ""
        if (era) return
        carregando = id
        escopo.launch {
            val arq = withContext(Dispatchers.IO) { try { Musicas.paraOuvir(ctx, id, pr) } catch (_: Exception) { null } }
            if (carregando != id) return@launch
            if (arq == null) {
                carregando = ""
                aviso = tr("Não deu para carregar a música. Confira a internet.")
                return@launch
            }
            try {
                tocador = MediaPlayer().apply {
                    setDataSource(arq.absolutePath)
                    setOnCompletionListener { parar() }
                    prepare()
                    if (id == "importada" && pr.inicioMusica > 0) seekTo((pr.inicioMusica * 1000).toInt())
                    start()
                }
                tocando = id
                carregando = ""
            } catch (_: Exception) {
                parar()
                aviso = tr("Não deu para tocar esta música.")
            }
        }
    }

    val importar = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) escopo.launch {
            parar()
            aviso = tr("Trazendo a música…")
            val ok = withContext(Dispatchers.IO) { Musicas.importar(ctx, uri) }
            aviso = if (ok) "" else tr("Não deu para abrir este arquivo.")
            if (ok) {
                temImportada = true
                pr.musicaDoEstilo = false; pr.faixaMusica = "importada"
                pr.inicioMusica = 0f
            }
        }
    }

    val climas = remember { listOf("todas" to tr("Todas")) + Musicas.climas(ctx).map { it to tr(it) } }
    Pilulas(climas, if (climas.any { it.first == pr.climaMusica }) pr.climaMusica else "todas") {
        pr.climaMusica = it
        if (pr.faixaMusica != "importada") pr.faixaMusica = "auto"
        parar()
    }

    // enquanto a pessoa ouve uma música da lista, a prévia fica quieta
    androidx.compose.runtime.LaunchedEffect(tocando) { EstadoPrevia.calar = tocando.isNotEmpty() }
    DisposableEffect(Unit) { onDispose { EstadoPrevia.calar = false } }
    val sorteada = if (pr.faixaMusica == "auto") Faixas.porId(ctx, pr.faixaSorteada) else null
    LinhaFaixa(
        tr("Surpresa"), if (sorteada != null) (if (Musicas.doClima(ctx, pr.climaMusica).size > 1) tr("Tocando: {0}. Toque para trocar.", sorteada.nome) else tr("Tocando: {0}. Por enquanto é a única deste estilo.", sorteada.nome)) else tr("O app escolhe uma deste estilo, sem repetir a última"), pr.faixaMusica == "auto", null,
        { pr.faixaMusica = "auto"; pr.inicioMusica = -1f; pr.musicaDoEstilo = false; Musicas.sortear(ctx, pr, outra = true); parar() }, {},
    )
    if (temImportada) {
        LinhaFaixa(
            Musicas.nomeImportada(ctx).ifBlank { tr("Minha música") }, tr("Do seu celular"), pr.faixaMusica == "importada",
            if (tocando == "importada") "tocando" else if (carregando == "importada") "carregando" else "parada",
            { if (pr.faixaMusica != "importada") { pr.musicaDoEstilo = false; pr.faixaMusica = "importada"; pr.inicioMusica = 0f } }, { ouvir("importada") },
        )
    }
    val lista = remember(pr.climaMusica) { if (climas.any { it.first == pr.climaMusica } && pr.climaMusica != "todas") Musicas.doClima(ctx, pr.climaMusica) else Faixas.todas(ctx) }
    // a escolhida aparece sempre, mesmo que esteja lá embaixo na lista
    val visiveis = lista.take(mostrar).let { v -> v + lista.filter { it.id == pr.faixaMusica && it !in v } }
    for (f in visiveis) {
        LinhaFaixa(
            f.nome, f.artista + " · " + tr(f.clima) + (if (f.dur > 0) " · " + minutos(f.dur) else ""), pr.faixaMusica == f.id,
            if (tocando == f.id) "tocando" else if (carregando == f.id) "carregando" else "parada",
            { if (pr.faixaMusica != f.id) { pr.faixaMusica = f.id; pr.inicioMusica = -1f; pr.musicaDoEstilo = false } }, { ouvir(f.id) },
        )
    }
    if (mostrar < lista.size) {
        TextButton(onClick = { mostrar += 12 }, modifier = Modifier.fillMaxWidth()) {
            Text(tr("Ver mais músicas ({0})", lista.size - mostrar), color = p.roxoTexto, fontWeight = FontWeight.SemiBold)
        }
    }
    if (aviso.isNotEmpty()) Text(aviso, color = p.textoSuave, fontSize = 13.sp)

    Gaveta(g, tr("Usar uma música minha"), if (pr.faixaMusica == "importada") tr("Em uso") else "") { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        TextButton(onClick = { importar.launch("audio/*") }) { Text(tr("Música do celular"), color = p.roxoTexto) }
        TextButton(onClick = { importar.launch("video/*") }) { Text(tr("Som de um vídeo"), color = p.roxoTexto) }
    } }
    Gaveta(g, tr("Volume e começo"), porcento(pr.volumeMusica)) {
    val escolhida = remember(pr.faixaMusica) { Faixas.porId(ctx, pr.faixaMusica) }
    if (escolhida != null && escolhida.dur > 20) {
        val agora = Musicas.comeco(escolhida, pr).toFloat()
        LinhaTempo(tr("Começar a música em"), agora, 0f..(escolhida.dur.toFloat() - 10f)) { pr.inicioMusica = it }
        if (pr.inicioMusica >= 0) TextButton(onClick = { pr.inicioMusica = -1f }) { Text(tr("Voltar para a melhor parte"), color = p.roxoTexto) }
    } else if (pr.faixaMusica == "importada") {
        LinhaTempo(tr("Começar a música em"), pr.inicioMusica.coerceAtLeast(0f), 0f..180f) { pr.inicioMusica = it }
    }
    if (pr.midias.size > 1) LinhaSwitch(tr("Trocar de cena na batida"), tr("As fotos e os vídeos sem fala mudam junto com a música"), pr.naBatida) { pr.naBatida = it }
    LinhaSlider(tr("Volume da música"), pr.volumeMusica, { pr.volumeMusica = it })
    LinhaSwitch(tr("Abaixar quando falar"), tr("A música fica baixinha enquanto você fala"), pr.abaixarMusica) { pr.abaixarMusica = it }
    }
    Gaveta(g, tr("Sons em alta no TikTok")) { CartaoSomEmAlta() }
}

/** Os hits do TikTok têm dono: só dá para usar dentro do próprio TikTok ou Instagram. Aqui explica como. */
@Composable
private fun CartaoSomEmAlta() {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(p.superficie2)
            .padding(12.dp),
    ) {
        Icon(Icons.Outlined.Whatshot, contentDescription = null, tint = p.roxoTexto, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(tr("Quer o som que está bombando?"), color = p.texto, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(
                tr("Música famosa tem dono, e o vídeo pode ficar mudo se vier com ela colada. Exporte sem música e escolha o som dentro do TikTok ou do Instagram na hora de postar: lá é liberado e ainda ajuda a entregar."),
                color = p.textoSuave, fontSize = 13.sp, lineHeight = 18.sp,
            )
            Text(
                tr("Ver sons em alta no TikTok"), color = p.roxoTexto, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { abrirLink(ctx, "https://www.tiktok.com/search?q=som%20em%20alta") }.padding(vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun LinhaFaixa(nome: String, detalhe: String, escolhida: Boolean, som: String?, aoEscolher: () -> Unit, aoOuvir: () -> Unit) {
    val p = LocalPaleta.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (escolhida) p.roxoClaro else p.fundo)
            .border(1.dp, if (escolhida) p.roxo else p.borda, RoundedCornerShape(14.dp))
            .clickable { aoEscolher() }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(if (som == "tocando") p.roxo else p.superficie2)
                .clickable(enabled = som != null) { aoOuvir() },
            contentAlignment = Alignment.Center,
        ) {
            when (som) {
                "carregando" -> CircularProgressIndicator(color = p.roxoTexto, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                "tocando" -> Icon(Icons.Outlined.Pause, contentDescription = tr("Parar"), tint = p.sobreRoxo, modifier = Modifier.size(20.dp))
                "parada" -> Icon(Icons.Outlined.PlayArrow, contentDescription = tr("Ouvir"), tint = p.texto, modifier = Modifier.size(20.dp))
                else -> Icon(Icons.Outlined.MusicNote, contentDescription = null, tint = p.texto, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(nome, color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(detalhe, color = p.textoSuave, fontSize = 12.sp, maxLines = 1)
        }
        if (escolhida) {
            Spacer(Modifier.height(1.dp))
            Icon(Icons.Outlined.Check, contentDescription = null, tint = p.roxoTexto, modifier = Modifier.size(20.dp))
        }
    }
}
