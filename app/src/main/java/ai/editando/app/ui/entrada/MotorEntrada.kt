package ai.editando.app.ui.entrada

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/** As telas da entrada, na ordem. */
enum class Passo { Abertura, Nome, Tipo, Redes, Trava, Tempo, Dias, Grafico, Montando, Semana, Idade, Conta }

/** O que as barrinhas precisam saber das respostas. Mude os campos e chame [MotorEntrada.acordar]. */
class EstadoEntrada {
    var passo = Passo.Abertura
    var nome = ""
    /** humor, dicas, venda, vlog, podcast ou games */
    var tipo: String? = null
    /** quantas redes marcadas (0 a 4); com [aindaNaoPosta] vale 1 */
    var redes = 0
    var aindaNaoPosta = false
    /** tempo, legenda, saem, feio ou ideia */
    var trava: String? = null
    var minutos = 30
    val dias = BooleanArray(7)
    /** no gráfico: false = só hoje, true = comparando com o app */
    var comparando = false
    /** montando: 0 a 100 */
    var pronto = 0
    var idade: Int? = null
    /** abertura: posição da agulha, 0 (cru) a 1 (editado) */
    var agulha = 0.5
    /** abertura: segundo do vídeo que está tocando */
    var segundoDoVideo = 3.4
}

/** Uma barrinha, em dp numa tela de 390 x 844. Centro em x, y. */
class Barra {
    var x = 0.0; var y = 0.0; var larg = 0.0; var alt = 0.0; var giro = 0.0; var canto = 3.0
    var r = 0.0; var g = 0.0; var b = 0.0; var alfa = 1.0
    internal var seco = false; internal var parte = 0; internal var pos = 0.0
}

/**
 * O motor da entrada: 56 barrinhas que viram onda, desenho, celular, relógio, calendário e gráfico.
 * Kotlin puro, sem Android: dá para testar sozinho. Tempos em segundos.
 */
class MotorEntrada(val estado: EstadoEntrada = EstadoEntrada()) {
    companion object {
        const val N = 56
        /** Estimativa de minutos por vídeo usando o app. Medir no aparelho e trocar só aqui. */
        const val MINUTOS_NO_APP = 10
        private val LILAS = doubleArrayOf(173.0, 146.0, 255.0)
        private val BRANCO = doubleArrayOf(236.0, 237.0, 240.0)
        private val ESCURO = doubleArrayOf(58.0, 61.0, 66.0)
        private val MEDIO = doubleArrayOf(120.0, 126.0, 134.0)
        private val QUADRO_VAZIO = doubleArrayOf(36.0, 38.0, 42.0)
        private val HOJE = doubleArrayOf(214.0, 217.0, 221.0)
        private val HOJE_FRACO = doubleArrayOf(74.0, 78.0, 85.0)
        /** volume da voz do vídeo da abertura, de 10 s em 56 pedaços */
        private val VOZ = intArrayOf(16, 32, 37, 22, 19, 19, 17, 34, 41, 26, 45, 50, 26, 18, 19, 73, 100, 75, 75, 46, 94, 56, 22, 17, 43, 85, 90, 66, 62, 66, 64, 80, 81, 52, 62, 72, 85, 24, 19, 19, 21, 60, 85, 91, 44, 71, 82, 73, 62, 56, 31, 18, 21, 20, 20, 22)
    }

    val barras = Array(N) { Barra() }
    private val alvo = Barra()
    private val vx = DoubleArray(N); private val vy = DoubleArray(N); private val vl = DoubleArray(N); private val va = DoubleArray(N); private val vg = DoubleArray(N)

    private var agora = 0.0
    private var inicio = 0.0
    private var toque = 0.0
    internal var anterior = -1.0
    private var mexeu = false
    private val pulsos = ArrayDeque<Double>()
    private val diaDesde = DoubleArray(7) { -10.0 }
    /** posição da régua da idade; acompanha o dedo enquanto [arrastandoRegua] */
    var regua = 30.0
    var arrastandoRegua = false

    init { arrumar() }

    // ---- avisos que a tela manda ----

    /** Chame em toda resposta. [novaCena] = true ao trocar de tela, de opção ou de fase do gráfico. */
    fun acordar(t: Double, novaCena: Boolean) { agora = t; toque = t; mexeu = true; if (novaCena) inicio = t }
    fun letraDigitada(t: Double) { pulsos.addLast(t) }
    fun diaTocado(dia: Int, t: Double) { diaDesde[dia] = t }

    /** Largura de cada coluna de dia, em pontos do desenho: a tela aumenta para o toque ter 48 dp. */
    var colunaDoDia = 48.0

    /** Põe tudo no lugar final, sem movimento (primeira vez ou animações desligadas no Android). */
    fun arrumar() {
        for (i in 0 until N) {
            alvoDe(i, 5.0, 0.0, alvo); val b = barras[i]
            b.x = alvo.x; b.y = alvo.y; b.larg = alvo.larg; b.alt = alvo.alt; b.giro = alvo.giro; b.canto = alvo.canto
            b.r = alvo.r; b.g = alvo.g; b.b = alvo.b; b.alfa = alvo.alfa
            vx[i] = 0.0; vy[i] = 0.0; vl[i] = 0.0; va[i] = 0.0; vg[i] = 0.0
        }
    }

    /** Avança um quadro. Devolve false quando tudo parou: aí a tela pode parar de pedir quadros. */
    fun quadro(t: Double): Boolean {
        agora = t
        val dt = min(0.034, if (anterior < 0) 0.016 else t - anterior); anterior = t
        val e = estado; val cena = t - inicio; val desde = t - toque
        val limite = if (e.passo == Passo.Abertura) 36.0 else if (mexeu) 14.0 else 7.0
        val vida = if (desde < limite) 1.0 else max(0.0, 1 - (desde - limite) / 2)
        val idade = e.idade
        if (e.passo == Passo.Idade && !arrastandoRegua && idade != null) regua += (max(5, idade) - regua) * min(1.0, dt * 14)
        while (pulsos.isNotEmpty() && t - pulsos.first() >= 1.5) pulsos.removeFirst()
        val rapido = e.passo == Passo.Idade; val k = if (rapido) 420.0 else 170.0; val d = if (rapido) 38.0 else 19.0
        var mexendo = false
        for (i in 0 until N) {
            val espera = if ((rapido || e.passo == Passo.Grafico || e.passo == Passo.Abertura) && cena > 1) 0.0 else i * 0.006
            if (cena < espera) { mexendo = true; continue }
            alvoDe(i, cena, vida, alvo); val b = barras[i]; val direto = alvo.seco && cena > 0.7
            alvo.giro = b.giro + (((alvo.giro - b.giro) % 180) + 270) % 180 - 90
            if (direto) {
                val f = min(1.0, dt * 26)
                if (abs(alvo.x - b.x) > 0.05 || abs(alvo.y - b.y) > 0.05 || abs(alvo.giro - b.giro) > 0.05) mexendo = true
                b.x += (alvo.x - b.x) * f; b.y += (alvo.y - b.y) * f; b.alt += (alvo.alt - b.alt) * f; b.giro += (alvo.giro - b.giro) * f
                vx[i] = 0.0; vy[i] = 0.0; va[i] = 0.0; vg[i] = 0.0
            } else {
                b.x = mola(b.x, alvo.x, vx, i, k, d, dt); b.y = mola(b.y, alvo.y, vy, i, k, d, dt)
                b.alt = mola(b.alt, alvo.alt, va, i, k, d, dt); b.giro = mola(b.giro, alvo.giro, vg, i, k, d, dt)
            }
            b.larg = mola(b.larg, alvo.larg, vl, i, k, d, dt)
            if (abs(vx[i]) > 0.4 || abs(vy[i]) > 0.4 || abs(vl[i]) > 0.4 || abs(va[i]) > 0.4 || abs(vg[i]) > 0.4) mexendo = true
            val f = min(1.0, dt * 11)
            b.canto += (alvo.canto - b.canto) * f; b.alfa += (alvo.alfa - b.alfa) * f
            b.r += (alvo.r - b.r) * f; b.g += (alvo.g - b.g) * f; b.b += (alvo.b - b.b) * f
            if (abs(alvo.alfa - b.alfa) > 0.01 || abs(alvo.r - b.r) + abs(alvo.g - b.g) + abs(alvo.b - b.b) > 1) mexendo = true
        }
        return vida > 0 || mexendo
    }

    private fun mola(de: Double, para: Double, v: DoubleArray, i: Int, k: Double, d: Double, dt: Double): Double {
        var p = de; var vel = v[i]
        repeat(2) { vel += (k * (para - p) - d * vel) * dt / 2; p += vel * dt / 2 }
        v[i] = vel; return p
    }

    // ---- onde cada barrinha deve estar ----

    private fun cor(o: Barra, a: DoubleArray, b: DoubleArray = a, quanto: Double = 0.0) {
        val q = quanto.coerceIn(0.0, 1.0); o.r = a[0] + (b[0] - a[0]) * q; o.g = a[1] + (b[1] - a[1]) * q; o.b = a[2] + (b[2] - a[2]) * q
    }
    private fun por(o: Barra, x: Double, y: Double, larg: Double, alt: Double) {
        o.x = x; o.y = y; o.larg = larg; o.alt = alt; o.giro = 0.0; o.canto = 3.0; o.alfa = 1.0; o.seco = false; o.parte = 0; o.pos = 0.0
    }
    private fun brilho(fase: Double) = max(0.0, cos(PI * 2 * fase)).pow(10)
    private fun forma(o: Barra, nome: String, i: Int, cx: Double, cy: Double, base: DoubleArray, t: Double, vida: Double) {
        val f = Formas.de(nome); val p = i * Formas.CAMPOS
        por(o, cx + f[p], cy + f[p + 1], f[p + 3].toDouble(), 3.7); o.giro = f[p + 2].toDouble(); o.parte = f[p + 4].toInt(); o.pos = f[p + 5].toDouble()
        cor(o, base, BRANCO, brilho(i.toDouble() / N - t * 0.3) * vida)
    }

    internal fun alvoDe(i: Int, t: Double, vida: Double, o: Barra) {
        val e = estado; val meio = (i + 0.5) / N; val env = sin(meio * PI); val c = i - 27.5
        when (e.passo) {
            Passo.Abertura -> {
                val cortada = i == 13 || i == 14 || i > 51; val passou = e.agulha > meio
                val x = 195 + c * 5.3; val v = e.segundoDoVideo; val noCru = v + if (v > 58.0 / 24) 8.0 / 24 else 0.0
                val tocando = abs(meio * 10 - noCru) < 0.1
                if (cortada && passou) { por(o, x, 516.0, 3.0, 0.5); cor(o, ESCURO); o.alfa = 0.0; return }
                val k = i - if (i > 14) 2 else 0
                por(o, if (e.agulha > 0.97) 195 + (k - 24.5) * 5.3 else x, 510.0, 3.0, 3 + VOZ[i] * 0.33 + if (tocando) 5 else 0)
                cor(o, if (tocando) BRANCO else if (passou) LILAS else MEDIO)
            }
            Passo.Nome -> {
                val n = e.nome.length; val letra = if (n > 0) e.nome[floor(i.toDouble() / N * n).toInt()].code % 13 else 0
                val acaso = abs((sin(i * 12.9898) * 43758.5453) % 1)
                var alt = if (n > 0) 8 + (letra * 4 + 14 * acaso) * (0.35 + 0.65 * env) else 4 + 7 * env * (0.5 + 0.5 * sin(t * 2.4 + i * 0.35) * vida)
                for (p in pulsos) { val q = agora - p; val z = c / 28; alt += 26 * exp(-q * 5) * (exp(-(z - q * 1.6).pow(2) * 22) + exp(-(z + q * 1.6).pow(2) * 22)) }
                por(o, 195 + c * 5.2, 304.0, 3.0, alt); cor(o, MEDIO, LILAS, if (n > 0) 0.5 + 0.5 * env else 0.0)
            }
            Passo.Tipo -> {
                val tipo = e.tipo
                if (tipo == null) { por(o, 195 + c * 5.2, 288.0, 3.0, 5 + 34 * env * abs(sin(i * 0.5 + t * 1.6 * vida))); cor(o, MEDIO) }
                else forma(o, "tipo_$tipo", i, 195.0, 290 + sin(t * 1.8) * 3 * vida, LILAS, t, vida)
            }
            Passo.Redes -> {
                val k = max(1, if (e.aindaNaoPosta) 1 else e.redes); val esc = doubleArrayOf(1.0, 0.9, 0.78, 0.68)[k - 1]
                val cada = N.toDouble() / k; var q = 0; while (q + 1 < k && comeco(q + 1, cada) <= i) q++
                val ini = comeco(q, cada); val n = comeco(q + 1, cada) - ini
                val f = Formas.de(if (k == 1) (if (e.aindaNaoPosta) "fone_mais" else "fone_1") else "fone_${k}_$n"); val p = (i - ini) * Formas.CAMPOS
                por(o, 195 + (q - (k - 1) / 2.0) * (86 * esc + 18 * esc) + f[p], 292 + f[p + 1] + sin(t * 1.8 + q) * 2.5 * vida, f[p + 3].toDouble(), 3.7)
                o.giro = f[p + 2].toDouble()
                cor(o, if (e.redes > 0 || e.aindaNaoPosta) LILAS else ESCURO, BRANCO, brilho((i % cada) / cada - t * 0.35 - q * 0.12) * vida * 0.9)
            }
            Passo.Trava -> trava(i, t, vida, o)
            Passo.Tempo -> {
                val ang = meio * 360; val rad = (ang - 90) * PI / 180; val aceso = meio < e.minutos / 60.0 + 0.004
                val ponta = i == (e.minutos / 60.0 * N).roundToInt() - 1
                por(o, 195 + cos(rad) * 108, 356 + sin(rad) * 108, if (ponta) 26.0 else if (aceso) 18.0 else 10.0, 4.0); o.giro = ang - 90
                cor(o, if (ponta) BRANCO else if (aceso) LILAS else ESCURO)
            }
            Passo.Dias -> {
                val k = i % 28; val col = k % 7; val lin = k / 7; val on = e.dias[col] && agora - diaDesde[col] > lin * 0.075
                // o calendário é só ilustração: pequeno e apagado, para não parecer botão
                val lado = if (on) 18.0 else 16.0; por(o, 195 + (col - 3) * colunaDoDia, 270.0 + lin * 28, lado, lado); cor(o, if (on) LILAS else QUADRO_VAZIO); o.canto = 5.0; o.alfa = if (i >= 28) 0.0 else if (on) 0.45 else 0.6
            }
            Passo.Grafico -> {
                val d = i % 28; val app = i > 27; var n = 0; for (x in 0..d) if (e.dias[x % 7]) n++
                val total = max(1, e.dias.count { it } * 4 * e.minutos); val valor = n * if (app) MINUTOS_NO_APP else e.minutos
                val chegou = (!app && e.comparando) || t > (if (app) 0.15 else 0.5) + d * 0.04
                val h = max(2.0, if (chegou && (!app || e.comparando)) valor.toDouble() / total * 186 else 2.0)
                por(o, 58 + (d + 0.5) * 11, 482 - h / 2, 7.0, h); cor(o, if (app) LILAS else if (e.comparando) HOJE_FRACO else HOJE); o.canto = 2.5; o.alfa = if (app && !e.comparando) 0.0 else 1.0
            }
            Passo.Montando ->
                if (e.pronto >= 100) forma(o, "play", i, 195.0, 352.0, LILAS, t, vida)
                else {
                    val a = i.toDouble() / N * PI * 2 + t * 0.8 * vida; val comp = 10 + 26 * abs(sin(i * 0.33 + t * 2.2)).pow(2)
                    por(o, 195 + cos(a) * (70 + comp / 2), 352 + sin(a) * (70 + comp / 2), comp, 4.0); o.giro = a * 180 / PI; o.seco = true
                    cor(o, if (i.toDouble() / N < e.pronto / 100.0) LILAS else ESCURO)
                }
            Passo.Semana -> {
                val d = i / 8; val j = i % 8; val on = e.dias[d]
                por(o, 195 + (d - 3) * 45 + (j - 3.5) * 4.8, 254.0, 3.0, if (on) 10 + 30 * abs(sin(i * 1.3 + t * 2.4 * vida)) * sin((j + 0.7) / 8.4 * PI) else 3.0); cor(o, if (on) LILAS else ESCURO)
            }
            Passo.Idade -> {
                val base = floor(regua).toInt() - 28; val id = base + (i - base).mod(N); val x = 195 + (id - regua) * 13; val dist = abs(x - 195)
                val perto = dist < 5; val cinco = id % 5 == 0
                por(o, x, if (cinco) 393.0 else 398.0, if (perto) 5.0 else 2.6, if (perto) 50.0 else if (cinco) 30.0 else 20.0); cor(o, if (perto) LILAS else MEDIO)
                o.alfa = if (id < 5 || id > 99) 0.0 else max(0.0, 1 - dist / 185); o.canto = 2.0; o.seco = dist > 190
            }
            Passo.Conta -> { por(o, 195 + c * 5.4, 298.0, 3.0, 5 + 62 * env * abs(sin(i * 0.62 + t * 1.5 * vida) * cos(i * 0.21 - t * 0.6 * vida))); cor(o, LILAS, BRANCO, 0.25 * env) }
        }
    }

    private fun comeco(q: Int, cada: Double) = floor(q * cada + 0.5).toInt()

    private fun trava(i: Int, t: Double, vida: Double, o: Barra) {
        when (estado.trava) {
            "tempo" -> {
                forma(o, "trava_tempo", i, 195.0, 282.0, LILAS, t, vida)
                if (o.parte > 0) {
                    val a = (if (o.parte == 1) -1.0 else -1.0 / 12) * 1080 * (1 - exp(-t * 1.6)); val q = a * PI / 180; val px = o.x - 195; val py = o.y - 282
                    o.x = 195 + px * cos(q) - py * sin(q); o.y = 282 + px * sin(q) + py * cos(q); o.giro += a; o.seco = true; cor(o, BRANCO)
                }
            }
            "legenda" -> {
                forma(o, "trava_legenda", i, 195.0, 282.0, BRANCO, t, vida); val palavra = floor(t * 2.6).toInt(); o.alt = 8.0; o.larg *= 1.75
                if (o.parte == palavra % 8) cor(o, LILAS) else cor(o, ESCURO, BRANCO, if (o.parte < palavra) 0.75 else 0.25)
            }
            "saem" -> {
                val caindo = t < 0.9; forma(o, if (caindo) "trava_saem_cai" else "trava_saem_segura", i, 195.0, 282.0, BRANCO, t, vida)
                if (o.parte > 0) { cor(o, ESCURO); o.alt = 2.5 } else { cor(o, if (o.pos < 0.3) LILAS else if (caindo) MEDIO else BRANCO); o.alt = 5.0; o.larg *= 1.35 }
            }
            "feio" -> {
                val l = i % 3; val f = (i / 3 + 0.5) / 18; val m = if (t < 0.25) 0.12 else doubleArrayOf(0.72, 0.4, 0.86)[l] + sin(t * 1.3 + l * 2) * 0.05 * vida
                if (i > 52) { por(o, 115 + 160 * m, 282.0 + (l - 1) * 38, 7.0, 22.0); cor(o, BRANCO) } else { por(o, 115 + 160 * f, 282.0 + (l - 1) * 38, 7.0, 4.2); cor(o, if (f < m) LILAS else ESCURO) }
            }
            "ideia" -> { forma(o, "trava_ideia", i, 195.0, 282.0, LILAS, t, vida); val a = (o.pos - t * 0.45).mod(1.0); cor(o, ESCURO, LILAS, if (vida > 0) a.pow(2.2) else o.pos) }
            else -> { forma(o, "trava_nenhuma", i, 195.0, 282.0, MEDIO, t, vida); o.x += sin(t * 1.4 + i * 0.2) * 3 * vida; o.y += cos(t * 1.1 + i * 0.25) * 3 * vida }
        }
    }
}
