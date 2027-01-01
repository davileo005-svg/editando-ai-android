package ai.editando.app.ui

import ai.editando.app.Audio
import ai.editando.app.Mixagem
import ai.editando.app.Saidas
import ai.editando.app.modelos.prepararFoto
import ai.editando.app.tr
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RectF
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.effect.FrameDropEffect
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.google.common.collect.ImmutableList
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/** Uma falha que dá para explicar para a pessoa com estas palavras. */
class ErroMidia(mensagem: String) : Exception(mensagem)

/**
 * Junta os vídeos e as fotos da pessoa num vídeo leve, um depois do outro, cada um inteiro dentro de um quadro
 * quadrado. Ele serve para a prévia, para ouvir a fala e para achar o rosto. O vídeo final é feito com os originais.
 */
object Juncao {
    const val LADO = 960
    const val MAXIMO = 30
    private const val LIMITE_S = 12 * 60.0
    private const val TAXA = 32000

    private fun pasta(ctx: Context) = File(ctx.filesDir, "juncoes").apply { mkdirs() }
    private fun pastaFotos(ctx: Context) = File(pasta(ctx), "fotos").apply { mkdirs() }

    fun ehFoto(ctx: Context, uri: Uri): Boolean {
        val tipo = try { ctx.contentResolver.getType(uri) } catch (_: Exception) { null }
        if (tipo != null) return tipo.startsWith("image/")
        return uri.toString().substringAfterLast('.').lowercase() in setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "gif", "bmp")
    }

    /** Olha cada arquivo escolhido: tamanho, duração e lado certo. As fotos são copiadas já viradas. */
    fun olhar(ctx: Context, uris: List<Uri>, primeiroId: Int, aoAndar: (Float) -> Unit): Pair<List<Midia>, Int> {
        val l = ArrayList<Midia>()
        var ruins = 0
        uris.forEachIndexed { i, uri ->
            try {
                if (ehFoto(ctx, uri)) {
                    val f = File(pastaFotos(ctx), "f_${System.currentTimeMillis()}_$i.jpg")
                    prepararFoto(ctx, uri, 2160, f)
                    val op = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(f.path, op)
                    if (op.outWidth < 2 || op.outHeight < 2) throw ErroMidia("foto vazia")
                    l += Midia(primeiroId + i, Uri.fromFile(f).toString(), true, op.outWidth.toFloat() / op.outHeight, 0.0, Midia.FOTO_MAX, fim = 2.6)
                } else {
                    val r = MediaMetadataRetriever()
                    try {
                        r.setDataSource(ctx, uri)
                        val ms = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                        val vw = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toFloatOrNull() ?: 0f
                        val vh = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toFloatOrNull() ?: 0f
                        val rot = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
                        if (ms < 200 || vw < 2 || vh < 2) throw ErroMidia("vídeo vazio")
                        val dur = ms / 1000.0
                        l += Midia(primeiroId + i, uri.toString(), false, if (rot % 180 == 0) vw / vh else vh / vw, 0.0, dur, fim = maxOf(0.2, dur - 0.04))
                    } finally {
                        r.release()
                    }
                }
            } catch (_: Exception) {
                ruins++
            }
            aoAndar((i + 1f) / uris.size)
        }
        return l to ruins
    }

    /** Dá um lugar no vídeo leve para cada mídia. Um vídeo dividido em dois ocupa um lugar só. */
    fun arrumar(atuais: List<Midia>, novas: List<Midia>): List<Midia> {
        val lugar = HashMap<Double, Double>()
        var t = 0.0
        return atuais.map { m -> m.copy(offset = lugar.getOrPut(m.offset) { t.also { t += m.dur } }) } +
            novas.map { m -> m.copy(offset = t).also { t += m.dur } }
    }

    private fun bases(midias: List<Midia>) = midias.distinctBy { it.offset }.sortedBy { it.offset }
    fun duracao(midias: List<Midia>) = midias.maxOfOrNull { it.offset + it.dur } ?: 0.0

    /** Monta o vídeo leve. Devolve o endereço dele. */
    suspend fun montar(ctx: Context, midias: List<Midia>, aoAndar: (Float) -> Unit): String {
        val base = bases(midias)
        val total = duracao(midias)
        if (total > LIMITE_S) throw ErroMidia(tr("Juntos, os vídeos passam de 12 minutos. Tire algum ou escolha um mais curto."))
        val livre = Saidas.livreMB(ctx)
        if (livre in 0L..250L) throw ErroMidia(tr("O celular está quase sem espaço. Apague alguns arquivos e tente de novo."))
        val saida = File(pasta(ctx), "j_${System.currentTimeMillis()}.mp4")
        val som = File(pasta(ctx), "som.wav")
        withContext(Dispatchers.IO) {
            limpar(ctx)
            val mix = Mixagem(TAXA, total)
            base.forEachIndexed { i, m ->
                if (!m.foto) {
                    val a = try { Audio.deUri(ctx, Uri.parse(m.uri), TAXA) } catch (_: Exception) { FloatArray(0) }
                    val n = (m.dur * TAXA).toInt()
                    mix.somar(if (a.size > n) a.copyOf(n) else a, m.offset, 1f)
                }
                aoAndar(0.25f * (i + 1) / base.size)
            }
            mix.salvarWav(som)
        }
        val hdr = Build.VERSION.SDK_INT >= 29 && withContext(Dispatchers.IO) { base.any { !it.foto && ehHdr(ctx, Uri.parse(it.uri)) } }
        fun composicao(lado: Int): Composition {
            val itens = base.map { m ->
                val efeitos = mutableListOf<Effect>()
                val mi = if (m.foto) MediaItem.Builder().setUri(Uri.parse(m.uri)).setImageDurationMs((m.dur * 1000).toLong()).build()
                else MediaItem.Builder().setUri(Uri.parse(m.uri))
                    .setClippingConfiguration(MediaItem.ClippingConfiguration.Builder().setEndPositionMs(Math.round(m.dur * 1000)).build()).build()
                if (!m.foto) efeitos += FrameDropEffect.createDefaultFrameDropEffect(30f)
                efeitos += Presentation.createForWidthAndHeight(lado, lado, Presentation.LAYOUT_SCALE_TO_FIT)
                val b = EditedMediaItem.Builder(mi).setRemoveAudio(true).setEffects(Effects(ImmutableList.of(), ImmutableList.copyOf(efeitos)))
                if (m.foto) b.setFrameRate(10)
                b.build()
            }
            val seq = listOf(EditedMediaItemSequence(itens), EditedMediaItemSequence(EditedMediaItem.Builder(MediaItem.fromUri(Uri.fromFile(som))).build()))
            return Composition.Builder(seq).apply { if (hdr) setHdrMode(Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_OPEN_GL) }.build()
        }
        var ultimo: Throwable? = null
        var voltas = 0
        var tentativa = 0
        while (tentativa <= 2) {
            try {
                transformar(ctx, composicao(if (tentativa < 2) LADO else 640), saida, tentativa > 0) { aoAndar(0.25f + 0.75f * it) }
                if (Saidas.existe(saida)) { som.delete(); return Uri.fromFile(saida).toString() }
            } catch (e: CancellationException) {
                saida.delete()
                throw e
            } catch (e: Throwable) {
                ultimo = e
                saida.delete()
                kotlinx.coroutines.delay(900)
                // a tela apagou e o Android tomou o leitor de vídeo: tenta de novo quando a pessoa voltar, sem gastar a tentativa
                if (!ai.editando.app.AppNaTela.agora && voltas < 5) { voltas++; tentativa--; ai.editando.app.AppNaTela.esperar() }
            }
            tentativa++
        }
        som.delete()
        throw ErroMidia((ultimo as? ExportException)?.let { motivoSimples(it) } ?: tr("algo deu errado no meio do caminho. Tente de novo."))
    }

    private suspend fun transformar(ctx: Context, comp: Composition, saida: File, soPrograma: Boolean, aoAndar: (Float) -> Unit) = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine<Unit> { cont ->
            val h = Handler(Looper.getMainLooper())
            val t = Transformer.Builder(ctx)
                .setVideoMimeType(MimeTypes.VIDEO_H264)
                .setAudioMimeType(MimeTypes.AUDIO_AAC)
                .setMaxDelayBetweenMuxerSamplesMs(60_000L)
                .setAssetLoaderFactory(leitorDeVideo(ctx, soPrograma))
                .setEncoderFactory(gravadorDeVideo(ctx, 5_000_000, 0.5f))
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        h.removeCallbacksAndMessages(null)
                        if (cont.isActive) cont.resume(Unit)
                    }

                    override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                        h.removeCallbacksAndMessages(null)
                        if (cont.isActive) cont.resumeWithException(exportException)
                    }
                })
                .build()
            var visto = -1
            var desde = SystemClock.elapsedRealtime()
            var olhada = desde
            val olhar = object : Runnable {
                override fun run() {
                    val ph = ProgressHolder()
                    if (t.getProgress(ph) == Transformer.PROGRESS_STATE_AVAILABLE) aoAndar(ph.progress / 100f)
                    val agora = SystemClock.elapsedRealtime()
                    // o app ficou congelado (tela apagada): esse tempo não conta como travamento
                    if (agora - olhada > 3_000) desde += agora - olhada
                    olhada = agora
                    if (ph.progress != visto) { visto = ph.progress; desde = agora }
                    if (agora - desde > 60_000) {
                        // parado há um minuto: desiste desta tentativa e tenta de outro jeito
                        try { t.cancel() } catch (_: Exception) {}
                        if (cont.isActive) cont.resumeWithException(IllegalStateException("a junção parou"))
                        return
                    }
                    h.postDelayed(this, 250)
                }
            }
            cont.invokeOnCancellation { h.removeCallbacksAndMessages(null); Handler(Looper.getMainLooper()).post { try { t.cancel() } catch (_: Exception) {} } }
            try {
                t.start(comp, saida.absolutePath)
                h.post(olhar)
            } catch (e: Exception) {
                if (cont.isActive) cont.resumeWithException(e)
            }
        }
    }

    /** Guarda os 6 últimos vídeos leves (os antigos são refeitos se a pessoa reabrir) e tira fotos de mais de 3 meses. */
    private fun limpar(ctx: Context) {
        pasta(ctx).listFiles { f -> f.name.endsWith(".mp4") }?.sortedByDescending { it.lastModified() }?.drop(6)?.forEach { it.delete() }
        val velho = System.currentTimeMillis() - 90L * 24 * 3600 * 1000
        pastaFotos(ctx).listFiles()?.forEach { if (it.lastModified() < velho) it.delete() }
    }

    /** O áudio de todas as mídias no lugar de cada uma, com o volume igualado, para a mixagem final. */
    fun audio(ctx: Context, pr: Projeto, taxa: Int, leve: Uri): FloatArray {
        val midias = pr.midias
        var reserva: FloatArray? = null
        val tudo = FloatArray((duracao(midias) * taxa).toInt() + taxa / 10)
        for (b in bases(midias)) {
            if (b.foto) continue
            val usos = midias.filter { it.offset == b.offset }
            if (usos.all { it.mudo }) continue
            val a = try { Audio.deUri(ctx, Uri.parse(b.uri), taxa) } catch (_: Exception) {
                // o original não abriu: usa o som que já está no vídeo leve, em vez de deixar esta cena muda
                val r = reserva ?: (try { Audio.deUri(ctx, leve, taxa) } catch (_: Exception) { FloatArray(0) }).also { reserva = it }
                val de = (b.offset * taxa).toInt().coerceIn(0, r.size)
                r.copyOfRange(de, ((b.offset + b.dur) * taxa).toInt().coerceIn(de, r.size))
            }
            val falada = usos.any { Analise.temFala(pr.palavras ?: emptyList(), it) }
            // cada celular grava num volume: iguala a fala; som ambiente fica baixinho quando tem música
            val g = if (falada && pr.nivelarVolume && a.size > taxa / 2) Audio.ganhoNivelar(a, taxa).coerceIn(0.35f, 4f) else if (falada) 1f else if (pr.musica) 0.35f else 0.8f
            val o = (b.offset * taxa).toInt()
            for (i in 0 until minOf(a.size, (b.dur * taxa).toInt(), tudo.size - o)) tudo[o + i] = a[i] * g
        }
        for (m in midias) if (m.mudo) {
            val de = ((m.offset + m.inicio) * taxa).toInt().coerceIn(0, tudo.size)
            java.util.Arrays.fill(tudo, de, ((m.offset + m.fim) * taxa).toInt().coerceIn(de, tudo.size), 0f)
        }
        return tudo
    }

    /** Uma miniatura da mídia, para a faixa de cenas. */
    fun miniatura(ctx: Context, m: Midia, lado: Int = 200): Bitmap? = try {
        if (m.foto) foto(m.uri, lado) else {
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(ctx, Uri.parse(m.uri))
                r.getFrameAtTime(((m.inicio + 0.2) * 1_000_000).toLong(), MediaMetadataRetriever.OPTION_CLOSEST_SYNC)?.let { reduzir(it, lado) }
            } finally {
                r.release()
            }
        }
    } catch (_: Exception) {
        null
    }

    fun foto(uri: String, lado: Int): Bitmap? {
        val c = Uri.parse(uri).path ?: return null
        val op = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(c, op)
        var a = 1
        while (minOf(op.outWidth, op.outHeight) / (a * 2) >= lado) a *= 2
        return BitmapFactory.decodeFile(c, BitmapFactory.Options().apply { inSampleSize = a })?.let { reduzir(it, lado) }
    }

    /** Deixa o lado menor com [lado] pontos. */
    fun reduzir(b: Bitmap, lado: Int): Bitmap {
        val e = lado / minOf(b.width, b.height).toFloat()
        if (e >= 1f) return b
        val r = Bitmap.createScaledBitmap(b, (b.width * e).toInt().coerceAtLeast(1), (b.height * e).toInt().coerceAtLeast(1), true)
        if (r !== b) b.recycle()
        return r
    }
}

/**
 * O último quadro de cada cena, com a mesma cor, o mesmo encaixe e a mesma câmera do vídeo: é ele que "sai" na transição.
 * Na prévia vem do vídeo leve; na exportação, do original.
 */
class UltimosQuadros(
    private val ctx: Context,
    private val pr: Projeto,
    private val plano: Plano,
    private val w: Int,
    private val h: Int,
    private val leve: String,
    private val camera: CameraVideo?,
    private val trilha: TrilhaRosto?,
    private val final: Boolean,
    private val balancos: Map<Int, FloatArray?> = emptyMap(),
) {
    private val prontos = LinkedHashMap<Int, Bitmap>()
    private val pastaTmp = File(Saidas.pasta(ctx), "quadros")
    private val precisa = Transicoes.doProjeto(pr, plano).filter { it.cena > 0 }.map { it.cena - 1 }

    /** Em que segundo da mídia a cena termina. */
    private fun fimDa(c: CenaPlano): Double {
        val i = plano.trechoNaSaida(c.fim - 0.01)
        return (plano.trechos[i].fim - c.midia.offset - 0.05).coerceAtLeast(0.0)
    }

    private fun chave(c: CenaPlano) = c.midia.uri + "|" + (if (c.midia.foto) 0 else Math.round(fimDa(c) * 100))

    /** Tira os quadros do vídeo. Rodar fora da tela principal. */
    fun preparar(cancelado: () -> Boolean = { false }) {
        if (final) pastaTmp.apply { deleteRecursively(); mkdirs() }
        val r = MediaMetadataRetriever()
        var aberto = false
        try {
            for (i in precisa) {
                if (cancelado()) return
                val c = plano.cenas[i]
                if (final) {
                    val b = original(c) ?: doLeve(r, c, aberto).also { aberto = true } ?: continue
                    FileOutputStream(File(pastaTmp, "q$i.jpg")).use { b.compress(Bitmap.CompressFormat.JPEG, 95, it) }
                    b.recycle()
                } else if (GUARDADOS.get(chave(c)) == null) {
                    val b = (if (c.midia.foto) Juncao.foto(c.midia.uri, 400) else doLeve(r, c, aberto).also { aberto = true }) ?: continue
                    GUARDADOS.put(chave(c), b)
                }
            }
        } catch (_: Throwable) {
        } finally {
            try { r.release() } catch (_: Exception) {}
        }
    }

    private fun original(c: CenaPlano): Bitmap? = try {
        val lado = minOf(w, h)
        if (c.midia.foto) Juncao.foto(c.midia.uri, lado)
        // vídeo HDR: a cor do quadro solto sai diferente da do vídeo convertido, então usa o do vídeo leve
        else if (Build.VERSION.SDK_INT >= 29 && ehHdr(ctx, Uri.parse(c.midia.uri))) null
        else {
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(ctx, Uri.parse(c.midia.uri))
                r.getFrameAtTime((fimDa(c) * 1_000_000).toLong(), MediaMetadataRetriever.OPTION_CLOSEST)?.let { Juncao.reduzir(it, lado) }
            } finally {
                r.release()
            }
        }
    } catch (_: Throwable) {
        null
    }

    private fun doLeve(r: MediaMetadataRetriever, c: CenaPlano, aberto: Boolean): Bitmap? = try {
        if (!aberto) r.setDataSource(ctx, Uri.parse(leve))
        r.getFrameAtTime(((c.midia.offset + fimDa(c)) * 1_000_000).toLong(), MediaMetadataRetriever.OPTION_CLOSEST)?.let { q ->
            // tira as sobras do quadro quadrado
            val a = areaDe(c.midia.proporcao, q.width, q.height)
            val b = Bitmap.createBitmap(q, a.left.toInt(), a.top.toInt(), a.width().toInt().coerceIn(1, q.width - a.left.toInt()), a.height().toInt().coerceIn(1, q.height - a.top.toInt()))
            if (final) b else Juncao.reduzir(b, 400)
        }
    } catch (_: Throwable) {
        null
    }

    /** O quadro que sai quando entra a cena [entrando]. */
    @Synchronized
    fun quadro(entrando: Int): Bitmap? {
        prontos[entrando]?.let { return it }
        val c = plano.cenas.getOrNull(entrando - 1) ?: return null
        val cru = (if (final) BitmapFactory.decodeFile(File(pastaTmp, "q${entrando - 1}.jpg").path) else GUARDADOS.get(chave(c)))
        if (cru == null && !final) return MINIATURAS.get(c.midia.id)?.let { montar(it, c) }
        val b = montar(cru, c)
        if (final) cru?.recycle()
        while (prontos.size >= 2) prontos.remove(prontos.keys.first())
        prontos[entrando] = b
        return b
    }

    private fun montar(b: Bitmap?, c: CenaPlano): Bitmap {
        val s = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val cv = Canvas(s)
        cv.drawColor(android.graphics.Color.BLACK)
        if (b == null) return s
        val m = c.midia
        val cor = Filtros.conta(pr, if (final) balancos[m.id] else LuzAuto.de(pr, m.uri), m).android()
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { colorFilter = ColorMatrixColorFilter(ColorMatrix(cor)) }
        val lw = w.toFloat()
        val lh = h.toFloat()
        val t = c.fim - 0.034
        val v = camera?.em(t) ?: floatArrayOf(1f, 0f, 0f, 0f)
        val cheia = Encaixe.encher(pr, m, m.proporcao, lw / lh)
        // com sobras em volta, a câmera mexe só no conteúdo da janela
        val miolo = if (cheia) CAMERA_PARADA else camera?.dentro?.invoke(t) ?: CAMERA_PARADA
        cv.save()
        cv.translate(lw / 2 + v[1] * lw / 2, lh / 2 - v[2] * lh / 2)
        cv.scale(v[0], v[0])
        cv.rotate(-v[3])
        cv.translate(-lw / 2, -lh / 2)
        val a = m.proporcao
        val r = if (cheia) {
            val iw = maxOf(lw, lh * a)
            val ih = iw / a
            var dx = 0f
            var dy = 0f
            if (pr.fundoFormato == "rosto" && trilha != null && trilha.existe(t)) {
                val xy = trilha.em(t)
                dx = (-(2 * xy[0] - 1)).coerceIn(-(1 - lw / iw), 1 - lw / iw) * iw / 2
                dy = -(-(1 - 2 * xy[1])).coerceIn(-(1 - lh / ih), 1 - lh / ih) * ih / 2
            }
            RectF((lw - iw) / 2 + dx, (lh - ih) / 2 + dy, (lw + iw) / 2 + dx, (lh + ih) / 2 + dy)
        } else areaDe(FundosFormato.janelaDe(pr, m, lw / lh), w, h).apply {
            // a foto inteira se mexe por dentro da tela
            MovimentoFoto.dentro(pr, c, lw / lh, t)?.let { f ->
                val cx = lw / 2 + f[1] * lw / 2; val cy = lh / 2 - f[2] * lh / 2
                val mw = width() / 2 * f[0]; val mh = height() / 2 * f[0]
                set(cx - mw, cy - mh, cx + mw, cy + mh)
            }
        }
        if (!cheia && FundosFormato.borrado(pr.fundoFormato)) {
            val f = Bitmap.createScaledBitmap(Bitmap.createScaledBitmap(b, 48, 48, true), 16, 16, true)
            cv.drawBitmap(f, null, RectF(0f, 0f, lw, lh), p)
        }
        // na janela, só o miolo do quadro aparece
        val parte = if (cheia) 1f else FundosFormato.janelaDe(pr, m, lw / lh) / a
        val de = if (parte >= 0.999f) null else android.graphics.Rect((b.width * (1 - parte) / 2).toInt(), 0, (b.width * (1 + parte) / 2).toInt(), b.height)
        cv.save()
        if (!cheia) {
            cv.clipRect(r)
            cv.translate(r.centerX() + miolo[1] * r.width() / 2, r.centerY() - miolo[2] * r.height() / 2)
            cv.scale(miolo[0], miolo[0])
            cv.rotate(-miolo[3])
            cv.translate(-r.centerX(), -r.centerY())
        }
        cv.drawBitmap(b, de, r, p)
        cv.restore()
        cv.restore()
        if (!cheia) FundosFormato.desenhar(cv, pr, w, h, areaDe(a, w, h))
        return s
    }

    companion object {
        /** Quadros da prévia: ficam guardados enquanto a pessoa experimenta estilos e transições. */
        val GUARDADOS = object : android.util.LruCache<String, Bitmap>(40 * 1024 * 1024) {
            override fun sizeOf(key: String, value: Bitmap) = value.byteCount
        }
        val MINIATURAS = android.util.LruCache<Int, Bitmap>(60)
        /** Um quadro minúsculo de cada mídia: esticado, vira o fundo borrado da prévia. */
        val BORROES = android.util.LruCache<Int, Bitmap>(60)

        fun guardarMiniatura(id: Int, b: Bitmap) {
            MINIATURAS.put(id, b)
            BORROES.put(id, Bitmap.createScaledBitmap(Bitmap.createScaledBitmap(b, 60, 60, true), 14, 14, true))
        }
    }
}
