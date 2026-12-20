package ai.editando.app.kit

import ai.editando.app.tr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Como a figurinha vai ficar: formato, contorno e onde a imagem fica dentro dele. */
data class AjusteFigurinha(
    val forma: String = "circulo",
    val borda: Boolean = true,
    val zoom: Float = 1f,
    /** deslocamento da imagem, em fração do tamanho da figurinha */
    val dx: Float = 0f,
    val dy: Float = 0f,
)

object Figurinhas {
    const val TAMANHO = 512
    private const val MARGEM = 16f
    private const val BORDA = 12f
    const val MAX_ESTATICA = 100 * 1024
    const val MAX_ANIMADA = 500 * 1024
    const val MAX_SEGUNDOS = 6.0

    val FORMAS = listOf(
        "circulo" to tr("Redondo"),
        "quadrado" to tr("Quadrado"),
        "arredondado" to tr("Arredondado"),
        "estrela" to tr("Estrela"),
        "coracao" to tr("Coração"),
        "hexagono" to tr("Hexágono"),
        "livre" to tr("Inteira"),
    )

    /** O desenho do formato dentro de [r]. */
    fun caminho(forma: String, r: RectF): Path {
        val p = Path()
        val cx = r.centerX()
        val cy = r.centerY()
        val raio = min(r.width(), r.height()) / 2f
        when (forma) {
            "quadrado" -> p.addRect(r, Path.Direction.CW)
            "arredondado" -> p.addRoundRect(r, raio * 0.32f, raio * 0.32f, Path.Direction.CW)
            "estrela" -> {
                // estrela de 5 pontas, um pouco "gordinha" para caber bem a imagem
                for (i in 0 until 10) {
                    val a = Math.toRadians((-90 + i * 36).toDouble())
                    val rr = if (i % 2 == 0) raio else raio * 0.52f
                    val x = cx + (rr * cos(a)).toFloat()
                    val y = cy + 0.06f * raio + (rr * sin(a)).toFloat()
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                p.close()
            }
            "coracao" -> {
                val w = raio * 2f
                val l = cx - raio
                val t = cy - raio
                p.moveTo(cx, t + w * 0.30f)
                p.cubicTo(cx, t + w * 0.05f, l + w * 0.02f, t + w * 0.02f, l + w * 0.02f, t + w * 0.33f)
                p.cubicTo(l + w * 0.02f, t + w * 0.62f, cx - w * 0.10f, t + w * 0.80f, cx, t + w * 0.97f)
                p.cubicTo(cx + w * 0.10f, t + w * 0.80f, l + w * 0.98f, t + w * 0.62f, l + w * 0.98f, t + w * 0.33f)
                p.cubicTo(l + w * 0.98f, t + w * 0.02f, cx, t + w * 0.05f, cx, t + w * 0.30f)
                p.close()
            }
            "hexagono" -> {
                for (i in 0 until 6) {
                    val a = Math.toRadians((-90 + i * 60).toDouble())
                    val x = cx + (raio * cos(a)).toFloat()
                    val y = cy + (raio * sin(a)).toFloat()
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                p.close()
            }
            else -> p.addCircle(cx, cy, raio, Path.Direction.CW)
        }
        return p
    }

    private class Montagem(val caixa: RectF, val mat: Matrix, val forma: Path)

    /** Onde a imagem fica e qual é o recorte, para uma fonte de [fw]x[fh]. */
    private fun montagem(fw0: Float, fh0: Float, a: AjusteFigurinha): Montagem {
        val s = TAMANHO.toFloat()
        val m = MARGEM + (if (a.borda) BORDA else 0f)
        val caixa = RectF(m, m, s - m, s - m)
        val livre = a.forma == "livre"
        val fw = fw0.coerceAtLeast(1f)
        val fh = fh0.coerceAtLeast(1f)
        val base = if (livre) min(caixa.width() / fw, caixa.height() / fh) else max(caixa.width() / fw, caixa.height() / fh)
        val esc = base * a.zoom.coerceIn(0.3f, 5f)
        val cx = caixa.centerX() + a.dx * caixa.width()
        val cy = caixa.centerY() + a.dy * caixa.height()
        val mat = Matrix().apply {
            postScale(esc, esc)
            postTranslate(cx - fw * esc / 2f, cy - fh * esc / 2f)
        }
        val forma: Path = if (livre) {
            // inteira: a imagem toda, com cantinhos arredondados (cortada só se sair da figurinha)
            val r = RectF(0f, 0f, fw, fh)
            mat.mapRect(r)
            if (!r.intersect(caixa)) r.set(caixa)
            Path().apply { addRoundRect(r, 18f, 18f, Path.Direction.CW) }
        } else {
            caminho(a.forma, caixa)
        }
        return Montagem(caixa, mat, forma)
    }

    private fun contorno() = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = BORDA * 2f
        strokeJoin = Paint.Join.ROUND
        color = Color.WHITE
        setShadowLayer(5f, 0f, 2f, Color.argb(90, 0, 0, 0))
    }

    /** Monta um quadro 512x512 com fundo transparente, a imagem dentro do formato e o contorno. */
    fun quadro(fonte: Bitmap, a: AjusteFigurinha): Bitmap {
        val saida = Bitmap.createBitmap(TAMANHO, TAMANHO, Bitmap.Config.ARGB_8888)
        val c = Canvas(saida)
        val mo = montagem(fonte.width.toFloat(), fonte.height.toFloat(), a)
        if (a.borda) {
            // contorno branco com uma sombrinha, como figurinha de verdade
            c.drawPath(mo.forma, contorno())
            c.drawPath(mo.forma, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        }
        c.save()
        c.clipPath(mo.forma)
        c.drawBitmap(fonte, mo.mat, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        c.restore()
        return saida
    }

    /**
     * Máscara para a figurinha com som (vídeo MP4, que não tem transparência):
     * tudo da cor [fundo], com um "buraco" no formato por onde o vídeo aparece, e o contorno.
     */
    fun mascara(fw: Float, fh: Float, a: AjusteFigurinha, fundo: Int): Bitmap {
        val saida = Bitmap.createBitmap(TAMANHO, TAMANHO, Bitmap.Config.ARGB_8888)
        val c = Canvas(saida)
        c.drawColor(fundo)
        val mo = montagem(fw, fh, a)
        if (a.borda) c.drawPath(mo.forma, contorno())
        c.drawPath(mo.forma, Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR) })
        return saida
    }

    /** Quanto o vídeo (que preenche os 512) precisa encolher para ficar igual à prévia. */
    fun escalaVideo(a: AjusteFigurinha): Float {
        val m = MARGEM + (if (a.borda) BORDA else 0f)
        return (TAMANHO - 2 * m) / TAMANHO.toFloat() * a.zoom.coerceIn(0.3f, 5f)
    }

    /** Deslocamento do vídeo, em coordenadas da GPU (-1 a 1). */
    fun deslocamentoVideo(a: AjusteFigurinha): Pair<Float, Float> {
        val m = MARGEM + (if (a.borda) BORDA else 0f)
        val lado = TAMANHO - 2 * m
        return (a.dx * lado / (TAMANHO / 2f)) to (-a.dy * lado / (TAMANHO / 2f))
    }

    @Suppress("DEPRECATION")
    private fun webp(b: Bitmap, qualidade: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val formato = if (Build.VERSION.SDK_INT >= 30) Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.WEBP
        b.compress(formato, qualidade.coerceIn(1, 99), out)
        return out.toByteArray()
    }

    /** Figurinha parada: WebP com até 100 KB. */
    fun estatica(quadro: Bitmap): ByteArray {
        for (q in intArrayOf(90, 80, 70, 60, 50, 40, 30, 20)) {
            val b = webp(quadro, q)
            if (b.size <= MAX_ESTATICA) return b
        }
        return webp(quadro, 10)
    }

    // ------------------------------------------------------------------ vídeo

    private fun quadroDoVideo(r: MediaMetadataRetriever, us: Long, larg: Int, alt: Int): Bitmap? = try {
        if (Build.VERSION.SDK_INT >= 27) r.getScaledFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST, larg, alt)
        else r.getFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST)
    } catch (_: Exception) {
        null
    }

    /** Uma imagem do vídeo num momento (para a prévia). */
    fun imagemDoVideo(ctx: Context, uri: Uri, segundos: Double): Bitmap? {
        val r = MediaMetadataRetriever()
        return try {
            r.setDataSource(ctx, uri)
            val (l, a) = tamanhoLeitura(r)
            quadroDoVideo(r, (segundos * 1_000_000).toLong(), l, a)
        } catch (_: Exception) {
            null
        } finally {
            try { r.release() } catch (_: Exception) {}
        }
    }

    private fun tamanhoLeitura(r: MediaMetadataRetriever): Pair<Int, Int> {
        val vw = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 720
        val vh = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 1280
        val rot = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
        val (w, h) = if (rot == 90 || rot == 270) vh to vw else vw to vh
        // o lado menor com ~560 px: sobra qualidade para a figurinha de 512
        val f = 560f / min(w, h).coerceAtLeast(1)
        return if (f < 1f) (w * f).toInt().coerceAtLeast(2) to (h * f).toInt().coerceAtLeast(2) else w to h
    }

    /**
     * Figurinha animada a partir de um trecho do vídeo: até 500 KB (o limite do WhatsApp).
     * Escolhe a qualidade e a quantidade de quadros para caber.
     */
    fun animada(
        ctx: Context,
        uri: Uri,
        inicio: Double,
        fim: Double,
        a: AjusteFigurinha,
        aoProgresso: (Float) -> Unit,
        cancelado: () -> Boolean,
    ): ByteArray {
        val dur = (fim - inicio).coerceIn(0.3, MAX_SEGUNDOS)
        val r = MediaMetadataRetriever()
        try {
            r.setDataSource(ctx, uri)
            val (l, al) = tamanhoLeitura(r)
            fun pegar(t: Double): Bitmap? = quadroDoVideo(r, ((inicio + t) * 1_000_000).toLong(), l, al)?.let { b ->
                val q = quadro(b, a)
                b.recycle()
                q
            }
            // 1) testa a qualidade em 3 quadros e estima o tamanho final
            val amostras = listOf(0.0, dur / 2, dur * 0.9).mapNotNull { pegar(it) }
            if (amostras.isEmpty()) throw IllegalStateException(tr("Não deu para ler esse vídeo."))
            var fps = if (dur <= 3.0) 12 else 10
            var qualidade = 20
            escolha@ while (true) {
                val n = (dur * fps).toInt().coerceAtLeast(1)
                for (q in intArrayOf(75, 65, 55, 45, 35, 25)) {
                    val media = amostras.sumOf { webp(it, q).size } / amostras.size
                    if (media.toLong() * n * 115 / 100 <= MAX_ANIMADA - 8_000) { qualidade = q; break@escolha }
                }
                if (fps <= 5) { qualidade = 20; break }
                fps -= 2
            }
            amostras.forEach { it.recycle() }
            aoProgresso(0.08f)
            // 2) faz todos os quadros nessa qualidade
            val n = (dur * fps).toInt().coerceAtLeast(1)
            val passoMs = (1000.0 / fps)
            val quadros = ArrayList<ByteArray>(n)
            for (k in 0 until n) {
                if (cancelado()) throw CanceladoException()
                val b = pegar(k / fps.toDouble())
                if (b != null) {
                    quadros += webp(b, qualidade)
                    b.recycle()
                } else if (quadros.isNotEmpty()) {
                    quadros += quadros.last()
                }
                aoProgresso(0.08f + 0.9f * (k + 1) / n)
            }
            if (quadros.isEmpty()) throw IllegalStateException(tr("Não deu para ler esse vídeo."))
            // 3) se ainda passou do limite, tira um quadro sim, outro não
            var lista: List<ByteArray> = quadros
            var duracao = passoMs
            var arquivo = WebpAnimado.montar(lista, lista.map { duracao.toInt() }, TAMANHO, TAMANHO)
            while (arquivo.size > MAX_ANIMADA && lista.size > 2) {
                lista = lista.filterIndexed { i, _ -> i % 2 == 0 }
                duracao *= 2
                arquivo = WebpAnimado.montar(lista, lista.map { duracao.toInt() }, TAMANHO, TAMANHO)
            }
            return arquivo
        } finally {
            try { r.release() } catch (_: Exception) {}
        }
    }
}

/**
 * Pacotes de figurinhas guardados no app (o WhatsApp lê daqui pelo FigurinhasProvider).
 * Um pacote de paradas e outro de animadas (o WhatsApp não deixa misturar).
 * Cada pacote tem de 3 a 30 figurinhas; quando enche, abre um novo.
 */
object Pacotes {
    const val MINIMO = 3
    const val MAXIMO = 30
    const val NOME_ICONE = "tray.png"

    class Pacote(val id: String, val nome: String, val animado: Boolean, val versao: Int, val arquivos: List<String>, val pasta: File)

    fun raiz(ctx: Context) = File(ctx.filesDir, "figurinhas").apply { mkdirs() }

    @Synchronized
    fun listar(ctx: Context): List<Pacote> {
        val lista = ArrayList<Pacote>()
        raiz(ctx).listFiles()?.sortedBy { it.name }?.forEach { d ->
            val f = File(d, "pacote.json")
            if (!f.exists()) return@forEach
            try {
                val o = JSONObject(f.readText())
                val arqs = o.optJSONArray("arquivos") ?: JSONArray()
                val nomes = (0 until arqs.length()).map { arqs.getString(it) }.filter { File(d, it).exists() }
                lista += Pacote(d.name, o.optString("nome", "Editando.ai"), o.optBoolean("animado"), o.optInt("versao", 1), nomes, d)
            } catch (_: Exception) {
            }
        }
        return lista
    }

    fun pacote(ctx: Context, id: String): Pacote? = listar(ctx).firstOrNull { it.id == id }

    private fun salvar(p: Pacote, arquivos: List<String>, versao: Int) {
        val o = JSONObject()
        o.put("nome", p.nome)
        o.put("animado", p.animado)
        o.put("versao", versao)
        o.put("arquivos", JSONArray(arquivos))
        File(p.pasta, "pacote.json").writeText(o.toString())
    }

    /** Guarda uma figurinha nova no pacote certo e devolve o pacote. */
    @Synchronized
    fun adicionar(ctx: Context, dados: ByteArray, animada: Boolean, icone: Bitmap): Pacote {
        val tipo = if (animada) "anim" else "est"
        val existentes = listar(ctx).filter { it.animado == animada }
        var p = existentes.lastOrNull()
        if (p == null || p.arquivos.size >= MAXIMO) {
            val num = existentes.size + 1
            val id = "editando_${tipo}_${num}"
            val pasta = File(raiz(ctx), id).apply { mkdirs() }
            val nome = (if (animada) tr("Editando.ai animadas") else "Editando.ai") + (if (num > 1) " $num" else "")
            p = Pacote(id, nome, animada, 0, emptyList(), pasta)
        }
        val nomeArq = "f_${System.currentTimeMillis()}.webp"
        File(p.pasta, nomeArq).writeBytes(dados)
        if (p.arquivos.isEmpty() || !File(p.pasta, NOME_ICONE).exists()) salvarIcone(p.pasta, icone)
        salvar(p, p.arquivos + nomeArq, p.versao + 1)
        return pacote(ctx, p.id)!!
    }

    @Synchronized
    fun apagar(ctx: Context, pacoteId: String, arquivo: String) {
        val p = pacote(ctx, pacoteId) ?: return
        File(p.pasta, arquivo).delete()
        val resto = p.arquivos - arquivo
        if (resto.isEmpty()) {
            p.pasta.deleteRecursively()
        } else {
            salvar(p, resto, p.versao + 1)
        }
    }

    /** Ícone do pacote no WhatsApp: PNG 96x96, menos de 50 KB. */
    private fun salvarIcone(pasta: File, figurinha: Bitmap) {
        val b = Bitmap.createScaledBitmap(figurinha, 96, 96, true)
        File(pasta, NOME_ICONE).outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        if (b !== figurinha) b.recycle()
    }
}
