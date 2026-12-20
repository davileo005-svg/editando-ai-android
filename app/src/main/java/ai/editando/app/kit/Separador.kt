package ai.editando.app.kit

import ai.editando.app.tr

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.net.Uri
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.channels.FileChannel
import java.security.MessageDigest

/**
 * Separa voz e instrumental dentro do celular, com o modelo UVR-MDX-NET Inst HQ 3
 * do Ultimate Vocal Remover (licença MIT, créditos à equipe do UVR).
 * Nada é enviado para servidor: o modelo é baixado uma vez e roda no aparelho.
 */
class Separador(private val ctx: Context) {
    companion object {
        const val URL_MODELO =
            "https://github.com/TRvlvr/model_repo/releases/download/all_public_uvr_models/UVR-MDX-NET-Inst_HQ_3.onnx"
        const val TAMANHO_MODELO = 66_759_214L
        const val SHA_MODELO = "317554b07fe1ea5279a77f2b1520a41ea4b93432560c4ffd08792c30fddf9adc"
        const val TAXA = 44100
        const val MAX_MINUTOS = 15

        /**
         * Pedaços de ~3 s (128 quadros do espectro) em vez de 6 s, com 15% de sobreposição:
         * usa bem menos memória (o de 6 s passava de 2 GB e o Android fechava o app) e
         * faz menos conta repetida. Testado: mesma qualidade (13,3 dB na voz) e ~1,6x mais
         * rápido que pedaços de 1,5 s com 50% de sobreposição.
         */
        const val DIM_T = 128
        const val SOBREPOSICAO = 0.15

        // O modelo original só aceita pedaços de 256 quadros. Trocamos, no próprio arquivo,
        // o "256" fixo da entrada e da saída por um tamanho livre ("T"). São 3 bytes em cada lugar.
        private val POSICOES_AJUSTE = longArrayOf(66_759_161L, 66_759_207L)
        private val BYTES_ORIGINAIS = byteArrayOf(0x08, 0x80.toByte(), 0x02)
        private val BYTES_LIVRE = byteArrayOf(0x12, 0x01, 0x54)
    }

    val arquivoModelo = File(ctx.filesDir, "uvr_mdx_inst_hq3.onnx")

    /** Quantos núcleos "rápidos" o processador tem (nos celulares, metade costuma ser de economia). */
    private fun nucleosRapidos(): Int {
        val total = Runtime.getRuntime().availableProcessors()
        return try {
            val freqs = (0 until total).mapNotNull { i ->
                File("/sys/devices/system/cpu/cpu$i/cpufreq/cpuinfo_max_freq").takeIf { it.exists() }?.readText()?.trim()?.toLongOrNull()
            }
            if (freqs.size < total) total.coerceIn(2, 4)
            else { val max = freqs.max(); freqs.count { it >= max * 0.75 }.coerceIn(2, 6) }
        } catch (_: Exception) { total.coerceIn(2, 4) }
    }

    fun modeloPronto() = arquivoModelo.exists() && arquivoModelo.length() == TAMANHO_MODELO

    /** Deixa o modelo aceitar pedaços menores (menos memória). Só mexe se ainda estiver no formato original. */
    private fun ajustarModelo() {
        RandomAccessFile(arquivoModelo, "rw").use { raf ->
            val atual = ByteArray(3)
            for (pos in POSICOES_AJUSTE) {
                raf.seek(pos); raf.readFully(atual)
                when {
                    atual.contentEquals(BYTES_LIVRE) -> {}
                    atual.contentEquals(BYTES_ORIGINAIS) -> { raf.seek(pos); raf.write(BYTES_LIVRE) }
                    else -> { arquivoModelo.delete(); throw IOException(tr("o separador de voz baixado está diferente do esperado. Tente de novo.")) }
                }
            }
        }
    }

    /** Baixa o modelo uma única vez (67 MB) e confere se chegou inteiro. */
    fun baixarModelo(aoProgresso: (Float) -> Unit, cancelado: () -> Boolean) {
        if (modeloPronto()) return
        val parcial = File(arquivoModelo.path + ".part")
        var feito = if (parcial.exists()) parcial.length() else 0L
        if (feito >= TAMANHO_MODELO) { parcial.delete(); feito = 0 }
        val con = URL(URL_MODELO).openConnection() as HttpURLConnection
        con.instanceFollowRedirects = true
        con.connectTimeout = 20_000
        con.readTimeout = 30_000
        if (feito > 0) con.setRequestProperty("Range", "bytes=$feito-")
        try {
            val cod = con.responseCode
            if (cod == 200) feito = 0 // servidor não aceitou continuar: começa do zero
            else if (cod != 206) throw IOException(tr("erro {0}", cod))
            con.inputStream.use { entrada ->
                java.io.FileOutputStream(parcial, feito > 0).use { saida ->
                    val buf = ByteArray(256 * 1024)
                    while (true) {
                        if (cancelado()) throw CanceladoException()
                        val n = entrada.read(buf)
                        if (n < 0) break
                        saida.write(buf, 0, n)
                        feito += n
                        aoProgresso((feito.toFloat() / TAMANHO_MODELO).coerceIn(0f, 1f))
                    }
                }
            }
        } catch (e: CanceladoException) {
            throw e
        } catch (e: IOException) {
            throw IOException(tr("sem internet para baixar o separador de voz (") + (e.message ?: "erro") + tr("). Tente de novo: o download continua de onde parou."))
        } finally {
            con.disconnect()
        }
        if (parcial.length() != TAMANHO_MODELO || sha256(parcial) != SHA_MODELO) {
            parcial.delete()
            throw IOException(tr("o download do separador de voz veio incompleto. Tente de novo."))
        }
        parcial.renameTo(arquivoModelo)
    }

    private fun sha256(f: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        f.inputStream().use { i ->
            val b = ByteArray(1 shl 16)
            while (true) { val n = i.read(b); if (n < 0) break; md.update(b, 0, n) }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    /** Resultado: instrumental e voz em arquivos de floats estéreo intercalados, 44,1 kHz. */
    class Resultado(val instrumental: File, val voz: File, val quadros: Long) {
        val duracaoS get() = quadros / TAXA.toDouble()

        /** Lê um dos lados em blocos e entrega para uma saída (WAV, MP3, AAC...). */
        fun exportar(qual: File, saida: SaidaAudio, volume: Float = 1f, cancelado: () -> Boolean, aoProgresso: (Float) -> Unit) {
            RandomAccessFile(qual, "r").use { raf ->
                val fb = raf.channel.map(FileChannel.MapMode.READ_ONLY, 0, raf.length()).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer()
                val bloco = 16384
                val esq = FloatArray(bloco); val dir = FloatArray(bloco)
                // Volume de saída: aplica o ganho pedido sem deixar estourar (pico máximo 0,98).
                var pico = 0f
                for (i in 0 until fb.limit()) { val a = kotlin.math.abs(fb.get(i)); if (a > pico) pico = a }
                val ganho = if (pico * volume > 0.98f) 0.98f / pico else volume
                var j = 0L
                while (j < quadros) {
                    if (cancelado()) throw CanceladoException()
                    val n = minOf(bloco.toLong(), quadros - j).toInt()
                    for (k in 0 until n) {
                        esq[k] = fb.get(((j + k) * 2).toInt()) * ganho
                        dir[k] = fb.get(((j + k) * 2 + 1).toInt()) * ganho
                    }
                    saida.escrever(esq, dir, n)
                    j += n
                    aoProgresso(j.toFloat() / quadros)
                }
            }
        }
    }

    /**
     * Faz a separação. Etapas: ler o áudio (e deixar em 44,1 kHz), separar em blocos, montar o resultado.
     * O progresso vai de 0 a 1 em cada etapa.
     */
    fun separar(
        uri: Uri,
        pasta: File,
        aoEtapa: (String) -> Unit,
        aoProgresso: (Float) -> Unit,
        aoEstimativa: (segundosRestantes: Int) -> Unit,
        cancelado: () -> Boolean,
    ): Resultado {
        // 1) Lê o áudio para um arquivo (floats estéreo, 44,1 kHz).
        aoEtapa(tr("Lendo o áudio"))
        val arqMix = File(pasta, "mix.f32")
        var quadros = 0L
        RandomAccessFile(arqMix, "rw").use { raf ->
            raf.setLength(0)
            val canal = raf.channel
            var reamostrador: Reamostrador? = null
            var bb = java.nio.ByteBuffer.allocateDirect(1 shl 18).order(ByteOrder.LITTLE_ENDIAN)
            fun gravar(e: FloatArray, d: FloatArray, n: Int) {
                if (bb.capacity() < n * 8) bb = java.nio.ByteBuffer.allocateDirect(n * 8).order(ByteOrder.LITTLE_ENDIAN)
                bb.clear()
                for (k in 0 until n) { bb.putFloat(e[k]); bb.putFloat(d[k]) }
                bb.flip()
                while (bb.hasRemaining()) canal.write(bb)
                quadros += n
                if (quadros > MAX_MINUTOS * 60L * TAXA) throw IllegalStateException(tr("o arquivo passa de {0} minutos. Corte um trecho menor e tente de novo.", MAX_MINUTOS))
            }
            Midia.decodificar(ctx, uri, aoProgresso, cancelado) { e, d, n, taxa ->
                val r = reamostrador ?: Reamostrador(taxa, TAXA, 2).also { reamostrador = it }
                if (r.igual) gravar(e, d, n)
                else {
                    val o = r.processar(arrayOf(e.copyOf(n), d.copyOf(n)))
                    gravar(o[0], o[1], o[0].size)
                }
            }
            reamostrador?.let { r ->
                if (!r.igual) {
                    val o = r.processar(arrayOf(FloatArray(0), FloatArray(0)), fim = true)
                    gravar(o[0], o[1], o[0].size)
                }
            }
        }
        if (quadros < TAXA / 2) throw IllegalStateException(tr("o áudio é curto demais para separar (menos de meio segundo)"))

        // 2) Separa em blocos com o modelo.
        aoEtapa(tr("Separando a voz da música"))
        aoProgresso(0f)
        ajustarModelo()
        val env = OrtEnvironment.getEnvironment()
        val nucleos = nucleosRapidos()
        fun criarSessao(xnn: Boolean): OrtSession {
            val opcoes = OrtSession.SessionOptions().apply {
                setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
                // Sem "reserva" de memória do ONNX Runtime: ele guardava mais de 1 GB à toa.
                setCPUArenaAllocator(false)
                setMemoryPatternOptimization(false)
                if (xnn) {
                    // XNNPACK: acelerador de redes neurais para processadores ARM (mesma conta, mesma qualidade).
                    addXnnpack(mapOf("intra_op_num_threads" to nucleos.toString()))
                    setIntraOpNumThreads(1)
                } else setIntraOpNumThreads(nucleos)
            }
            return env.createSession(arquivoModelo.absolutePath, opcoes)
        }
        // Na 1ª separação o app mede qual jeito é mais rápido neste celular e guarda a escolha.
        val pref = ctx.getSharedPreferences("separador", android.content.Context.MODE_PRIVATE)
        val escolhido = pref.getString("motor", "")
        val sessoes = HashMap<String, OrtSession>()
        fun sessao(qual: String): OrtSession = sessoes.getOrPut(qual) { criarSessao(qual == "xnn") }
        var atual = when (escolhido) { "cpu" -> "cpu"; "xnn" -> "xnn"; else -> "xnn" }
        try { sessao(atual) } catch (_: Throwable) { atual = "cpu"; pref.edit().putString("motor", "cpu").apply() }
        var medindo = escolhido.isNullOrEmpty() && atual == "xnn"
        var tempoXnn = 0L
        var chamadas = 0
        val nomeEntrada = sessao(atual).inputNames.first()
        val forma = longArrayOf(1, 4, 3072, DIM_T.toLong())
        val espectro = EspectroMdx(dimT = DIM_T)
        val demix = DemixMdx(espectro, sobreposicao = SOBREPOSICAO, rodar = { entrada, saida ->
            // trecho em silêncio: não precisa da IA (o resultado seria silêncio de qualquer jeito)
            var pico = 0f
            for (v in entrada) { val a = if (v < 0) -v else v; if (a > pico) pico = a }
            if (pico < 1e-5f) {
                java.util.Arrays.fill(saida, 0f)
            } else {
                val ini = System.nanoTime()
                fun rodarCom(q: String) = OnnxTensor.createTensor(env, FloatBuffer.wrap(entrada), forma).use { t ->
                    sessao(q).run(mapOf(nomeEntrada to t)).use { r ->
                        (r.get(0) as OnnxTensor).floatBuffer.get(saida)
                    }
                }
                try {
                    rodarCom(atual)
                } catch (e: Throwable) {
                    if (atual != "xnn") throw e
                    // o acelerador não funcionou neste aparelho: volta para o jeito normal e lembra disso
                    atual = "cpu"
                    pref.edit().putString("motor", "cpu").apply()
                    try { sessoes.remove("xnn")?.close() } catch (_: Exception) {}
                    rodarCom(atual)
                }
                val gasto = System.nanoTime() - ini
                if (medindo && atual == "cpu" && chamadas < 2) medindo = false
                if (medindo) {
                    chamadas++
                    // bloco 2 com XNNPACK, bloco 4 com o normal (o 1º de cada é aquecimento)
                    when (chamadas) {
                        2 -> { tempoXnn = gasto; atual = "cpu" }
                        4 -> {
                            val melhor = if (tempoXnn <= gasto) "xnn" else "cpu"
                            atual = melhor
                            pref.edit().putString("motor", melhor).apply()
                            sessoes.keys.filter { it != melhor }.forEach { k -> try { sessoes.remove(k)?.close() } catch (_: Exception) {} }
                        }
                    }
                }
            }
        })
        val total = demix.total(quadros)
        val arqRes = File(pasta, "res.f32")
        val arqDiv = File(pasta, "div.f32")
        try {
            RandomAccessFile(arqMix, "r").use { rm ->
                RandomAccessFile(arqRes, "rw").use { rr ->
                    RandomAccessFile(arqDiv, "rw").use { rd ->
                        rr.setLength(total * 8); rd.setLength(total * 4)
                        val mix = rm.channel.map(FileChannel.MapMode.READ_ONLY, 0, quadros * 8).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer()
                        val res = rr.channel.map(FileChannel.MapMode.READ_WRITE, 0, total * 8).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer()
                        val div = rd.channel.map(FileChannel.MapMode.READ_WRITE, 0, total * 4).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer()
                        val inicio = System.currentTimeMillis()
                        val ok = demix.executar(quadros, mix, res, div, { feito, qtd ->
                            aoProgresso(feito.toFloat() / qtd)
                            val gasto = (System.currentTimeMillis() - inicio) / 1000.0
                            aoEstimativa(((gasto / feito) * (qtd - feito)).toInt())
                        }, cancelado)
                        if (!ok) throw CanceladoException()

                        // 3) Monta o instrumental e a voz (voz = mistura - instrumental).
                        aoEtapa(tr("Finalizando"))
                        val arqInst = File(pasta, "instrumental.f32")
                        val arqVoz = File(pasta, "voz.f32")
                        RandomAccessFile(arqInst, "rw").use { ri ->
                            RandomAccessFile(arqVoz, "rw").use { rv ->
                                ri.setLength(quadros * 8); rv.setLength(quadros * 8)
                                val inst = ri.channel.map(FileChannel.MapMode.READ_WRITE, 0, quadros * 8).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer()
                                val voz = rv.channel.map(FileChannel.MapMode.READ_WRITE, 0, quadros * 8).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer()
                                for (j in 0 until quadros) {
                                    for (c in 0..1) {
                                        val p = (2 * j + c).toInt()
                                        val i = demix.instrumental(res, div, j, c)
                                        inst.put(p, i)
                                        voz.put(p, mix.get(p) - i)
                                    }
                                    if (j % 441000L == 0L) aoProgresso(j.toFloat() / quadros)
                                }
                            }
                        }
                        return Resultado(arqInst, arqVoz, quadros)
                    }
                }
            }
        } finally {
            sessoes.values.forEach { try { it.close() } catch (_: Exception) {} }
            arqRes.delete(); arqDiv.delete()
        }
    }
}
