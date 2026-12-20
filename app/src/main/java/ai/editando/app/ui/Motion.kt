package ai.editando.app.ui

import ai.editando.app.tr

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import java.io.File
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sin

/**
 * Motion graphics a partir da fala.
 *
 * A IA lê a transcrição (palavra por palavra, com o tempo de cada uma), escolhe as falas
 * que pedem uma animação e desenha a cena certa naquele trecho:
 *
 *  - numero      "R$ 5.000 por mês" -> contador gigante subindo
 *  - comparacao  "isso é errado"    -> cartões ERRADO / CERTO
 *  - dinheiro    "ganhar dinheiro"  -> notas voando
 *  - processo    "o método é..."    -> engrenagens girando
 *  - icone       "a ideia é..."     -> ícone desenhando (lâmpada, relógio, alvo...)
 *  - impacto     "isso muda tudo"   -> palavras enormes empilhadas, tela escura
 *  - cartao      frase importante   -> tela cheia com a frase e a palavra-chave marcada
 */
data class Cena(
    val tipo: String,
    val inicio: Double,
    val fim: Double,
    val palavras: List<PalavraSaida> = emptyList(),
    val chave: Int = -1,
    val valor: Double = 0.0,
    val prefixo: String = "",
    val sufixo: String = "",
    val rotulo: String = "",
    val icone: String = "",
    val esquerda: String = "",
    val direita: String = "",
    /** Identifica a cena para a pessoa poder tirar ela em "Arrumar a edição". */
    val id: String = "",
) {
    /** Cenas que cobrem o vídeo inteiro (a legenda some enquanto elas estão na tela). */
    val telaCheia: Boolean get() = tipo == "cartao" || tipo == "impacto"
}

/** Fontes das animações: as mesmas do app (baixadas na 1ª abertura); sem elas, as do Android. */
object TiposMotion {
    @Volatile var pasta: File? = null
    private var titulo: Typeface? = null
    private var serifa: Typeface? = null

    private fun ler(nome: String): Typeface? = try {
        val f = File(pasta ?: return null, "$nome.ttf")
        if (f.exists() && f.length() > 1000L) Typeface.createFromFile(f) else null
    } catch (_: Exception) {
        null
    }

    fun titulo(): Typeface {
        titulo?.let { return it }
        val t = ler("bricolage_800")
        if (t != null) titulo = t
        return t ?: Typeface.create("sans-serif-black", Typeface.BOLD)
    }

    fun serifa(): Typeface {
        serifa?.let { return it }
        val t = ler("instrument_italic")
        if (t != null) serifa = t
        return t ?: Typeface.create(Typeface.SERIF, Typeface.ITALIC)
    }
}

// ====================================================================== roteiro

object Motion {
    private val ICONES = mapOf(
        "ideia" to "lampada", "ideias" to "lampada", "dica" to "lampada", "dicas" to "lampada",
        "tempo" to "relogio", "hora" to "relogio", "horas" to "relogio", "minutos" to "relogio",
        "segundos" to "relogio", "prazo" to "relogio",
        "celular" to "celular", "app" to "celular", "aplicativo" to "celular", "telefone" to "celular",
        "meta" to "alvo", "metas" to "alvo", "foco" to "alvo", "objetivo" to "alvo", "alvo" to "alvo",
        "resultado" to "grafico", "resultados" to "grafico", "crescer" to "grafico", "crescimento" to "grafico",
        "aumentar" to "grafico", "vendas" to "grafico", "vender" to "grafico", "engajamento" to "grafico",
        "segredo" to "cadeado", "segredos" to "cadeado", "senha" to "cadeado", "seguro" to "cadeado",
        "rápido" to "raio", "rapido" to "raio", "rápida" to "raio", "rapida" to "raio", "energia" to "raio",
        "atenção" to "alerta", "atencao" to "alerta", "cuidado" to "alerta", "perigo" to "alerta", "alerta" to "alerta",
        "vídeo" to "camera", "video" to "camera", "vídeos" to "camera", "videos" to "camera", "gravar" to "camera",
        "conteúdo" to "camera", "conteudo" to "camera", "câmera" to "camera", "camera" to "camera",
        "amor" to "coracao", "coração" to "coracao", "coracao" to "coracao", "paixão" to "coracao",
        "cliente" to "pessoas", "clientes" to "pessoas", "pessoas" to "pessoas", "seguidores" to "pessoas",
        "público" to "pessoas", "publico" to "pessoas", "equipe" to "pessoas",
    )
    private val DINHEIRO = setOf(
        "dinheiro", "salário", "salario", "grana", "faturar", "faturamento", "lucro", "lucrar",
        "ganhar", "ganhei", "renda", "rico", "riqueza", "pagar", "pago",
    )
    private val PROCESSO = setOf(
        "passo", "passos", "etapa", "etapas", "processo", "método", "metodo", "sistema", "funciona",
        "estratégia", "estrategia", "estrutura", "automático", "automatico", "automatizar", "fórmula", "formula",
    )
    private val IMPACTO = setOf(
        "tudo", "nunca", "sempre", "ninguém", "ninguem", "verdade", "simples", "fácil", "facil",
        "muda", "mudou", "acabou", "pronto", "absurdo", "incrível", "incrivel", "agora",
    )
    private val CARTAO = setOf(
        "segredo", "importante", "ninguém", "ninguem", "verdade", "erro", "oportunidade", "oportunidades",
        "atenção", "atencao", "problema", "solução", "solucao", "diferença", "diferenca", "principal",
    )
    private val UNIDADES = setOf("mil", "milhão", "milhao", "milhões", "milhoes", "reais", "real", "vezes", "%")

    private fun n(s: String) = Analise.normal(s)

    /**
     * As frases da legenda são pedaços curtos (às vezes 3 palavras). Para entender a fala,
     * junta de volta em frases inteiras: até o ponto final, uma pausa ou 10 palavras.
     */
    private fun sentencas(pedacos: List<Frase>): List<Frase> {
        val todas = pedacos.flatMap { it.palavras }
        val out = mutableListOf<Frase>()
        var atual = mutableListOf<PalavraSaida>()
        for ((i, p) in todas.withIndex()) {
            if (atual.isNotEmpty()) {
                val ant = todas[i - 1]
                val fimFrase = ant.texto.trimEnd().let { it.endsWith(".") || it.endsWith("?") || it.endsWith("!") }
                if (fimFrase || p.inicio - ant.fim > 0.6 || atual.size >= 10) {
                    out += Frase(atual)
                    atual = mutableListOf()
                }
            }
            atual += p
        }
        if (atual.isNotEmpty()) out += Frase(atual)
        return out
    }

    /** Monta a lista de cenas do vídeo, sem amontoar: espera um tempo entre uma e outra. */
    fun roteiro(pedacos: List<Frase>, pr: Projeto, duracao: Double, comRemovidas: Boolean = false): List<Cena> {
        if (!pr.motion || pedacos.isEmpty()) return emptyList()
        val frases = sentencas(pedacos)
        val espaco = when (pr.frequenciaMotion) { "pouco" -> 9.0; "muito" -> 3.5; else -> 5.5 }
        val inicioLivre = if (pr.titulo) 3.2 else 0.8
        val fimLivre = duracao - (if (pr.chamadaFinal) 3.2 else 0.3)
        val out = mutableListOf<Cena>()
        var livreEm = inicioLivre
        var ultimaCheia = -100.0
        for ((i, f) in frases.withIndex()) {
            if (f.fim < livreEm) continue
            val candidatas = candidatas(f, frases.getOrNull(i + 1))
                // começa um pouco depois se a anterior acabou de sair (só se ainda sobrar tempo)
                .map { if (it.inicio < livreEm && it.fim - livreEm >= 1.4) it.copy(inicio = livreEm) else it }
                .filter { it.inicio >= livreEm && it.fim <= fimLivre }
                .filter { !it.telaCheia || it.inicio - ultimaCheia >= 10.0 }
            if (candidatas.isEmpty()) continue
            // Variedade: evita repetir um tipo usado nas 2 últimas cenas quando dá.
            val recentes = out.takeLast(2).map { it.tipo }
            val escolha = candidatas.firstOrNull { it.tipo !in recentes } ?: candidatas.first()
            // Tirada pela pessoa: o lugar fica vazio (não entra outra animação no lugar).
            if (comRemovidas || escolha.id !in pr.cenasRemovidas) out += escolha
            if (escolha.telaCheia) ultimaCheia = escolha.inicio
            livreEm = escolha.fim + espaco
        }
        return out
    }

    private fun duracaoParcial(inicio: Double, f: Frase) =
        max(inicio + 1.8, min(inicio + 2.4, f.fim + 0.2))

    private fun candidatas(f: Frase, proxima: Frase?): List<Cena> =
        montarCandidatas(f, proxima).map { it.copy(id = it.tipo + "@" + Math.round(it.inicio * 10)) }

    private fun montarCandidatas(f: Frase, proxima: Frase?): List<Cena> {
        val ps = f.palavras
        val ns = ps.map { n(it.texto) }
        val out = mutableListOf<Cena>()

        // 1) Número
        numero(f)?.let { out += it }

        // 2) Comparação
        val iErro = ns.indexOfFirst { it == "errado" || it == "errada" || it == "erro" || it == "erros" }
        val iAntes = ns.indexOf("antes")
        val proxNs = proxima?.palavras?.map { n(it.texto) } ?: emptyList()
        val iPior = ns.indexOf("pior")
        val iRuim = ns.indexOf("ruim")
        val par: Triple<Int, String, String>? = when {
            iErro >= 0 -> Triple(iErro, "ERRADO", "CERTO")
            iAntes >= 0 && ("depois" in ns || "depois" in proxNs) -> Triple(iAntes, "ANTES", "DEPOIS")
            iPior >= 0 -> Triple(iPior, "PIOR", "MELHOR")
            iRuim >= 0 -> Triple(iRuim, "RUIM", "BOM")
            else -> null
        }
        if (par != null) {
            val ini = ps[par.first].inicio - 0.05
            out += Cena("comparacao", ini, max(ini + 2.0, min(ini + 2.6, f.fim + 0.3)), esquerda = par.second, direita = par.third)
        }

        // 3) Dinheiro
        val iDin = ns.indexOfFirst { it in DINHEIRO }
        if (iDin >= 0) {
            val ini = ps[iDin].inicio - 0.05
            out += Cena("dinheiro", ini, ini + 1.9, rotulo = ps[iDin].texto.trim { !it.isLetterOrDigit() }.uppercase(Locale("pt", "BR")))
        }

        // 3b) Cartão com palavra que pesa de verdade ("segredo", "importante"...)
        val iForte = ns.indexOfFirst { it in CARTAO }
        if (iForte >= 0 && ps.size in 3..9) {
            val fim = (f.fim + 0.45).coerceIn(f.inicio + 1.4, f.inicio + 3.4)
            out += Cena("cartao", f.inicio - 0.05, fim, palavras = ps, chave = iForte)
        }

        // 4) Processo
        val iProc = ns.indexOfFirst { it in PROCESSO }
        if (iProc >= 0) {
            val ini = ps[iProc].inicio - 0.05
            val palavra = ps[iProc].texto.trim { !it.isLetterOrDigit() }.uppercase(Locale("pt", "BR"))
            out += Cena("processo", ini, duracaoParcial(ini, f), rotulo = palavra)
        }

        // 5) Ícone
        val iIco = ns.indexOfFirst { it in ICONES }
        if (iIco >= 0) {
            val ini = ps[iIco].inicio - 0.05
            out += Cena(
                "icone", ini, duracaoParcial(ini, f),
                icone = ICONES.getValue(ns[iIco]),
                rotulo = ps[iIco].texto.trim { !it.isLetterOrDigit() }.uppercase(Locale("pt", "BR")),
            )
        }

        // 6) Impacto: frase curta e forte
        val exclamacao = ps.last().texto.trimEnd().endsWith("!")
        val curtas = (ps.size in 2..3 || (ps.size == 4 && exclamacao)) && f.fim - f.inicio >= 0.5
        if (curtas && (exclamacao || ns.any { it in IMPACTO })) {
            out += Cena("impacto", f.inicio - 0.05, min(f.fim + 0.5, f.inicio + 2.6), palavras = ps)
        }

        // 7) Cartão: frase média com uma palavra forte (dica, resultado, lucro...)
        if (ps.size in 3..9 && iForte < 0) {
            val iChave = ps.indexOfFirst { it.forte && n(it.texto).none { c -> c.isDigit() } }
            if (iChave >= 0) {
                val fim = (f.fim + 0.45).coerceIn(f.inicio + 1.4, f.inicio + 3.4)
                out += Cena("cartao", f.inicio - 0.05, fim, palavras = ps, chave = iChave)
            }
        }
        return out
    }

    /** Acha um número de verdade na frase ("R$ 5.000", "30%", "10 mil", "3x") e monta o contador. */
    private fun numero(f: Frase): Cena? {
        val ps = f.palavras
        for ((i, p) in ps.withIndex()) {
            val bruto = p.texto.trim()
            val digitos = bruto.filter { it.isDigit() }
            if (digitos.isEmpty()) continue
            val baixo = bruto.lowercase(Locale("pt", "BR"))
            val prox = ps.getOrNull(i + 1)?.let { n(it.texto) } ?: ""
            val prox2 = ps.getOrNull(i + 2)?.let { n(it.texto) } ?: ""
            val ant = ps.getOrNull(i - 1)?.let { it.texto.lowercase(Locale("pt", "BR")) } ?: ""
            val real = "r$" in baixo || "r$" in ant || prox == "reais" || prox2 == "reais"
            val porcento = '%' in bruto || (prox == "por" && prox2 == "cento")
            val vezes = baixo.endsWith("x") || prox == "vezes"
            // número limpo: "5.000" -> 5000 ; "2,5" -> 2.5
            val semMoeda = baixo.replace("r$", "").filter { it.isDigit() || it == '.' || it == ',' }
            val valor = lerNumero(semMoeda) ?: continue
            val ano = digitos.length == 4 && valor in 1900.0..2100.0 && !real
            if (ano) continue
            var sufixo = when {
                porcento -> "%"
                vezes -> "x"
                else -> ""
            }
            var pula = if (porcento && '%' !in bruto) 3 else 1
            if (prox == "mil") { sufixo = "MIL"; pula = 2 }
            if (prox == "milhão" || prox == "milhao" || prox == "milhões" || prox == "milhoes") { sufixo = "MI"; pula = 2 }
            // Números pequenos soltos ("3 dias") só valem com moeda, %, x ou mil.
            if (valor < 10 && sufixo.isEmpty() && !real) continue
            // rótulo: até 3 palavras depois do número, parando na vírgula/ponto
            val depois = mutableListOf<String>()
            for (q in ps.drop(i + pula)) {
                val limpo = q.texto.trim { c -> !c.isLetterOrDigit() }
                if (limpo.isNotEmpty() && n(limpo) !in UNIDADES) depois += limpo
                if (depois.size >= 3 || q.texto.trimEnd().let { it.endsWith(",") || it.endsWith(".") || it.endsWith("?") || it.endsWith("!") }) break
            }
            val resto = depois.joinToString(" ").lowercase(Locale("pt", "BR"))
            val ini = p.inicio - 0.08
            return Cena(
                "numero", ini, max(ini + 2.0, min(ini + 2.6, f.fim + 0.3)),
                valor = valor, prefixo = if (real) "R$" else "", sufixo = sufixo, rotulo = resto,
            )
        }
        return null
    }

    private fun lerNumero(s: String): Double? {
        if (s.none { it.isDigit() }) return null
        var t = s.trim('.', ',')
        // vírgula com até 2 casas no fim = decimal; pontos = milhar
        val virg = t.lastIndexOf(',')
        if (virg >= 0 && t.length - virg - 1 in 1..2) {
            t = t.substring(0, virg).replace(".", "").replace(",", "") + "." + t.substring(virg + 1)
        } else {
            t = t.replace(".", "").replace(",", "")
        }
        return t.toDoubleOrNull()
    }
}

// ====================================================================== desenho

private const val LIMAO = 0xFFD7FF3A.toInt()
private const val AMARELO = 0xFFFFD400.toInt()
private const val PAPEL = 0xFFF3EFE6.toInt()
private const val TINTA = 0xFF0B0B0F.toInt()
private const val VERMELHO = 0xFFFF4D4D.toInt()
private const val VERDE = 0xFF2EE86B.toInt()
private const val NOTA = 0xFF6BC773.toInt()
private const val NOTA_ESCURA = 0xFF2E7338.toInt()

private fun lim(x: Float, a: Float = 0f, b: Float = 1f) = if (x < a) a else if (x > b) b else x
private fun expo(x: Float): Float { val v = lim(x); return if (v >= 1f) 1f else 1f - 2f.pow(-10f * v) }
private fun voltinha(x: Float): Float {
    val s = 1.70158f
    val v = lim(x) - 1f
    return 1f + (s + 1f) * v * v * v + s * v * v
}
private fun comAlfa(cor: Int, a: Float): Int =
    Color.argb((Color.alpha(cor) * lim(a)).toInt(), Color.red(cor), Color.green(cor), Color.blue(cor))

/**
 * Desenha uma cena no quadro. [t] = segundos do vídeo final.
 * Tudo é proporcional ao tamanho do vídeo; [u] = largura de referência (9:16).
 */
class DesenhoMotion(private val w: Int, private val h: Int, private val claro: Boolean, private val zonaTopo: Float) {
    private val u = min(w.toFloat(), h * 0.5625f)
    private val cx = w / 2f
    private val texto = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pincel = Paint(Paint.ANTI_ALIAS_FLAG)
    private val traco = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    fun desenhar(c: Canvas, cena: Cena, t: Double) {
        val dt = (t - cena.inicio).toFloat()
        val total = (cena.fim - cena.inicio).toFloat()
        val s = lim((total - dt) / 0.22f) // saída
        when (cena.tipo) {
            "cartao" -> cartao(c, cena, dt, s)
            "impacto" -> impacto(c, cena, dt, s)
            "numero" -> numero(c, cena, dt, s)
            "comparacao" -> comparacao(c, cena, dt, s)
            "processo" -> processo(c, cena, dt, s)
            "icone" -> icone(c, cena, dt, s)
            "dinheiro" -> dinheiro(c, cena, dt, s)
        }
    }

    private fun maiuscula(s: String) = s.uppercase(Locale("pt", "BR"))
    private fun minuscula(s: String) = s.lowercase(Locale("pt", "BR"))
    private fun limpa(s: String) = s.trim().trim(',', '.', '!', '?', ';', ':', '"')

    // ------------------------------------------------------------ cartão (tela cheia)
    private fun cartao(c: Canvas, cena: Cena, dt: Float, s: Float) {
        val e = expo(dt / 0.30f)
        val fundo = if (claro) PAPEL else TINTA
        val tinta = if (claro) TINTA else Color.WHITE
        val sobe = (1f - s) * h * 0.18f
        c.save()
        c.translate(0f, -sobe)
        pincel.shader = null
        pincel.color = comAlfa(fundo, if (s < 1f) 0.35f + 0.65f * s else 1f)
        c.drawRect(0f, h * (1f - e), w.toFloat(), h + sobe, pincel)

        val palavras = cena.palavras.map { limpa(it.texto) }.filter { it.isNotEmpty() }
        if (palavras.isEmpty()) { c.restore(); return }
        val margem = u * 0.09f + (w - u) / 2f
        val larguraMax = w - 2f * margem
        texto.typeface = TiposMotion.titulo()
        texto.textAlign = Paint.Align.LEFT
        var tam = u * 0.135f
        texto.textSize = tam
        // quebra em linhas; se ficar alto demais, diminui
        fun quebrar(): List<List<Int>> {
            val esp = texto.measureText(" ")
            val linhas = mutableListOf(mutableListOf<Int>())
            var lw = 0f
            for (i in palavras.indices) {
                val wp = texto.measureText(palavras[i])
                val soma = wp + if (linhas.last().isEmpty()) 0f else esp
                if (lw + soma > larguraMax && linhas.last().isNotEmpty()) {
                    linhas += mutableListOf(i); lw = wp
                } else {
                    linhas.last() += i; lw += soma
                }
            }
            return linhas
        }
        var linhas = quebrar()
        while ((linhas.size > 4 || palavras.any { texto.measureText(it) > larguraMax }) && tam > u * 0.07f) {
            tam *= 0.9f
            texto.textSize = tam
            linhas = quebrar()
        }
        val esp = texto.measureText(" ")
        val alt = tam * 1.04f
        var y = h * 0.5f - alt * linhas.size / 2f + tam * 0.78f
        // detalhe em itálico em cima
        texto.typeface = TiposMotion.serifa()
        texto.textSize = u * 0.066f
        texto.color = comAlfa(tinta, 0.6f * s * e)
        c.drawText(tr("presta atenção:"), margem, y - tam * 1.3f, texto)
        texto.typeface = TiposMotion.titulo()
        texto.textSize = tam
        val chaveTxt = cena.chave.takeIf { it in cena.palavras.indices }?.let { limpa(cena.palavras[it].texto) }
        var k = 0
        for (linha in linhas) {
            var x = margem
            for (i in linha) {
                val p = palavras[i]
                val orig = cena.palavras.getOrNull(i)
                val t0 = if (orig != null) (orig.inicio - cena.inicio).toFloat() else 0.18f + i * 0.12f
                val a = expo((dt - t0) / 0.22f)
                val wp = texto.measureText(p)
                val ehChave = chaveTxt != null && p == chaveTxt && k == 0
                if (ehChave && a > 0f) {
                    k = 1
                    val fx = expo((dt - t0 - 0.05f) / 0.35f)
                    c.save()
                    c.rotate(-2.2f, x + wp / 2f, y - tam * 0.32f)
                    pincel.color = comAlfa(AMARELO, s)
                    c.drawRect(x - tam * 0.12f, y - tam * 0.84f, x - tam * 0.12f + (wp + tam * 0.24f) * fx, y + tam * 0.16f, pincel)
                    c.restore()
                }
                texto.color = comAlfa(if (ehChave) TINTA else tinta, a * s)
                c.drawText(p, x, y + (1f - a) * tam * 0.35f, texto)
                x += wp + esp
            }
            y += alt
        }
        c.restore()
    }

    // ------------------------------------------------------------ impacto (tela cheia)
    private fun impacto(c: Canvas, cena: Cena, dt: Float, s: Float) {
        val e = expo(dt / 0.25f)
        pincel.shader = null
        pincel.color = comAlfa(0xFF08080D.toInt(), 0.82f * e * s)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), pincel)
        val palavras = cena.palavras.map { limpa(it.texto) }.filter { it.isNotEmpty() }
        if (palavras.isEmpty()) return
        val serifa = if (palavras.size >= 3) palavras.size - 2 else -1
        val tam = u * 0.21f
        val alt = tam * 0.98f
        var y = h * 0.48f - alt * palavras.size / 2f + tam * 0.75f
        texto.textAlign = Paint.Align.CENTER
        for ((i, p) in palavras.withIndex()) {
            val orig = cena.palavras.getOrNull(i)
            val t0 = if (orig != null) max(0.06f, (orig.inicio - cena.inicio).toFloat()) else 0.08f + i * 0.16f
            val a = lim((dt - t0) / 0.10f)
            val esc = 1.25f - 0.25f * voltinha((dt - t0) / 0.3f)
            val ultimo = i == palavras.size - 1
            val txt: String
            if (i == serifa) {
                texto.typeface = TiposMotion.serifa()
                texto.textSize = tam * 1.05f
                txt = minuscula(p)
            } else {
                texto.typeface = TiposMotion.titulo()
                texto.textSize = tam
                txt = maiuscula(p) + if (ultimo) "." else ""
            }
            val lw = texto.measureText(txt)
            if (lw > u * 0.88f) texto.textSize = texto.textSize * u * 0.88f / lw
            texto.color = comAlfa(if (ultimo) LIMAO else Color.WHITE, a * s)
            c.save()
            c.scale(esc, esc, cx, y - tam * 0.35f)
            c.drawText(txt, cx, y, texto)
            c.restore()
            y += alt
        }
        texto.textAlign = Paint.Align.LEFT
    }

    // ------------------------------------------------------------ véu escuro no topo (para cenas parciais)
    private fun veu(c: Canvas, forca: Float, altura: Float) {
        if (forca <= 0f) return
        val topo = max(0f, zonaTopo - h * 0.06f)
        pincel.shader = LinearGradient(
            0f, topo, 0f, zonaTopo + altura,
            intArrayOf(Color.argb((200 * forca).toInt(), 0, 0, 0), Color.argb((140 * forca).toInt(), 0, 0, 0), Color.TRANSPARENT),
            floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP,
        )
        c.drawRect(0f, topo, w.toFloat(), zonaTopo + altura, pincel)
        if (topo > 0f && zonaTopo < h * 0.3f) {
            pincel.shader = null
            pincel.color = Color.argb((200 * forca).toInt(), 0, 0, 0)
            c.drawRect(0f, 0f, w.toFloat(), topo, pincel)
        }
        pincel.shader = null
    }

    // ------------------------------------------------------------ número
    private fun numero(c: Canvas, cena: Cena, dt: Float, s: Float) {
        val e = expo(dt / 0.35f)
        veu(c, e * s, h * 0.40f)
        val cont = expo((dt - 0.05f) / 0.75f)
        val v = cena.valor * cont
        val inteiro = cena.valor == Math.floor(cena.valor)
        val txtV = if (inteiro) String.format(Locale("pt", "BR"), "%,d", v.roundToLong())
        else String.format(Locale("pt", "BR"), "%.1f", v)
        val base = zonaTopo + h * 0.17f
        var tam = u * 0.23f
        texto.typeface = TiposMotion.titulo()
        texto.textAlign = Paint.Align.LEFT
        // mede tudo com o valor final para não "pular" de largura
        val final = if (inteiro) String.format(Locale("pt", "BR"), "%,d", cena.valor.roundToLong())
        else String.format(Locale("pt", "BR"), "%.1f", cena.valor)
        fun medir(): Float {
            var soma = 0f
            if (cena.prefixo.isNotEmpty()) { texto.textSize = tam * 0.36f; soma += texto.measureText(cena.prefixo) + u * 0.015f }
            texto.textSize = tam; soma += texto.measureText(final)
            if (cena.sufixo.isNotEmpty()) { texto.textSize = tam * 0.42f; soma += u * 0.015f + texto.measureText(cena.sufixo) }
            return soma
        }
        var larg = medir()
        if (larg > u * 0.88f) { tam *= u * 0.88f / larg; larg = medir() }
        val esc = 0.7f + 0.3f * voltinha(dt / 0.4f)
        c.save()
        c.scale(esc, esc, cx, base - tam * 0.35f)
        var x = cx - larg / 2f
        if (cena.prefixo.isNotEmpty()) {
            texto.textSize = tam * 0.36f
            texto.color = comAlfa(Color.WHITE, s * e)
            c.drawText(cena.prefixo, x, base - tam * 0.40f, texto)
            x += texto.measureText(cena.prefixo) + u * 0.015f
        }
        texto.textSize = tam
        texto.color = comAlfa(LIMAO, s * e)
        // o valor ocupa a largura do final, alinhado à direita (fica estável contando)
        val wFinal = texto.measureText(final)
        c.drawText(txtV, x + wFinal - texto.measureText(txtV), base, texto)
        x += wFinal
        if (cena.sufixo.isNotEmpty()) {
            texto.textSize = tam * 0.42f
            texto.color = comAlfa(Color.WHITE, s * e)
            c.drawText(cena.sufixo, x + u * 0.015f, base, texto)
        }
        c.restore()
        if (cena.rotulo.isNotEmpty()) {
            val a2 = expo((dt - 0.35f) / 0.3f) * s
            texto.typeface = TiposMotion.serifa()
            texto.textSize = u * 0.078f
            texto.textAlign = Paint.Align.CENTER
            texto.color = comAlfa(Color.WHITE, a2)
            c.drawText(cena.rotulo, cx, base + u * 0.115f + (1f - a2) * u * 0.02f, texto)
            texto.textAlign = Paint.Align.LEFT
        }
    }

    // ------------------------------------------------------------ comparação
    private fun comparacao(c: Canvas, cena: Cena, dt: Float, s: Float) {
        val cw = u * 0.38f
        val ch = u * 0.44f
        val raio = u * 0.04f
        val cy = zonaTopo + h * 0.16f
        for (k in 0..1) {
            val t0 = if (k == 0) 0f else 0.45f
            if (dt < t0) continue
            val e = voltinha((dt - t0) / 0.42f)
            val ex = cx + (if (k == 0) -0.21f else 0.21f) * u
            val giro = if (k == 0) -5f else 4f
            val cor = if (k == 0) VERMELHO else VERDE
            val rot = if (k == 0) cena.esquerda else cena.direita
            c.save()
            c.translate(ex, cy + (1f - e) * h * 0.10f)
            c.rotate(giro * e)
            val esc = (0.6f + 0.4f * e) * (0.85f + 0.15f * s)
            c.scale(esc, esc)
            pincel.shader = null
            pincel.color = comAlfa(Color.BLACK, 0.35f * s)
            c.drawRoundRect(RectF(-cw / 2 + u * 0.01f, -ch / 2 + u * 0.014f, cw / 2 + u * 0.01f, ch / 2 + u * 0.014f), raio, raio, pincel)
            pincel.color = comAlfa(PAPEL, s)
            c.drawRoundRect(RectF(-cw / 2, -ch / 2, cw / 2, ch / 2), raio, raio, pincel)
            val r = u * 0.085f
            pincel.color = comAlfa(cor, s)
            c.drawCircle(0f, -ch * 0.12f, r, pincel)
            traco.color = comAlfa(Color.WHITE, s)
            traco.strokeWidth = r * 0.22f
            traco.clearShadowLayer()
            val icone = Path()
            if (k == 1) {
                icone.moveTo(-0.45f * r, -ch * 0.12f + 0.02f * r)
                icone.lineTo(-0.12f * r, -ch * 0.12f + 0.34f * r)
                icone.lineTo(0.48f * r, -ch * 0.12f - 0.32f * r)
            } else {
                icone.moveTo(-0.36f * r, -ch * 0.12f - 0.36f * r)
                icone.lineTo(0.36f * r, -ch * 0.12f + 0.36f * r)
                icone.moveTo(0.36f * r, -ch * 0.12f - 0.36f * r)
                icone.lineTo(-0.36f * r, -ch * 0.12f + 0.36f * r)
            }
            tracoParcial(c, icone, lim((dt - t0 - 0.15f) / 0.35f), traco)
            texto.typeface = TiposMotion.titulo()
            texto.textAlign = Paint.Align.CENTER
            texto.textSize = u * 0.068f
            val lw = texto.measureText(rot)
            if (lw > cw * 0.86f) texto.textSize = texto.textSize * cw * 0.86f / lw
            texto.color = comAlfa(TINTA, s)
            c.drawText(rot, 0f, ch * 0.30f, texto)
            texto.textAlign = Paint.Align.LEFT
            c.restore()
        }
    }

    // ------------------------------------------------------------ processo (engrenagens)
    private fun engrenagem(x: Float, y: Float, r: Float, dentes: Int, ang: Float): Path {
        val p = Path()
        val ri = r * 0.80f
        val passo = (2.0 * PI / dentes).toFloat()
        for (k in 0 until dentes) {
            val a0 = ang + passo * k
            val pontos = floatArrayOf(0f, ri, 0.12f, r, 0.38f, r, 0.5f, ri)
            var j = 0
            while (j < pontos.size) {
                val a = a0 + passo * pontos[j]
                val rr = pontos[j + 1]
                val px = x + rr * cos(a)
                val py = y + rr * sin(a)
                if (k == 0 && j == 0) p.moveTo(px, py) else p.lineTo(px, py)
                j += 2
            }
            val inicioGraus = Math.toDegrees((a0 + passo * 0.5f).toDouble()).toFloat()
            val varreGraus = Math.toDegrees((passo * 0.5f).toDouble()).toFloat()
            p.arcTo(RectF(x - ri, y - ri, x + ri, y + ri), inicioGraus, varreGraus, false)
        }
        p.close()
        p.addCircle(x, y, r * 0.32f, Path.Direction.CW)
        return p
    }

    private fun processo(c: Canvas, cena: Cena, dt: Float, s: Float) {
        veu(c, expo(dt / 0.3f) * s * 0.9f, h * 0.38f)
        val giro = dt * 1.8f
        val gy = zonaTopo + h * 0.135f
        data class G(val x: Float, val y: Float, val r: Float, val n: Int, val a: Float, val cor: Int)
        val gs = listOf(
            G(cx - u * 0.12f, gy, u * 0.14f, 12, giro, LIMAO),
            G(cx + u * 0.11f, gy - u * 0.08f, u * 0.09f, 8, -giro * 12f / 8f + 0.2f, Color.WHITE),
            G(cx + u * 0.13f, gy + u * 0.13f, u * 0.075f, 7, -giro * 12f / 7f, Color.WHITE),
        )
        for ((k, g) in gs.withIndex()) {
            val ek = voltinha((dt - k * 0.10f) / 0.45f)
            if (ek <= 0f) continue
            c.save()
            c.scale(ek, ek, g.x, g.y)
            val path = engrenagem(g.x, g.y, g.r, g.n, g.a)
            // contorno escuro por baixo: lê bem em fundo claro
            traco.strokeWidth = u * 0.022f
            traco.color = comAlfa(Color.BLACK, 0.35f * s)
            c.drawPath(path, traco)
            traco.strokeWidth = u * 0.012f
            traco.color = comAlfa(g.cor, s)
            c.drawPath(path, traco)
            c.restore()
        }
        pilula(c, cena.rotulo, cx, zonaTopo + h * 0.31f, dt - 0.3f, s, LIMAO)
    }

    // ------------------------------------------------------------ pílula com texto
    private fun pilula(c: Canvas, txt: String, px: Float, py: Float, dt: Float, s: Float, cor: Int) {
        if (txt.isEmpty()) return
        val a = expo(dt / 0.3f)
        if (a <= 0f) return
        texto.typeface = TiposMotion.titulo()
        texto.textAlign = Paint.Align.LEFT
        texto.textSize = u * 0.064f
        var lw = texto.measureText(txt)
        if (lw > u * 0.8f) { texto.textSize = texto.textSize * u * 0.8f / lw; lw = texto.measureText(txt) }
        val pw = lw + u * 0.09f
        val ph = u * 0.118f
        c.save()
        c.translate(px, py + (1f - a) * u * 0.03f)
        pincel.shader = null
        pincel.color = comAlfa(Color.BLACK, 0.25f * s * a)
        c.drawRoundRect(RectF(-pw / 2 + u * 0.006f, -ph / 2 + u * 0.01f, -pw / 2 + pw * a + u * 0.006f, ph / 2 + u * 0.01f), ph / 2, ph / 2, pincel)
        pincel.color = comAlfa(cor, s)
        c.drawRoundRect(RectF(-pw / 2, -ph / 2, -pw / 2 + pw * a, ph / 2), ph / 2, ph / 2, pincel)
        texto.color = comAlfa(TINTA, s * a)
        c.drawText(txt, -lw / 2, ph * 0.24f, texto)
        c.restore()
    }

    // ------------------------------------------------------------ ícone desenhando
    private fun icone(c: Canvas, cena: Cena, dt: Float, s: Float) {
        val e = voltinha(dt / 0.4f)
        val ix = cx
        val iy = zonaTopo + h * 0.13f
        val r = u * 0.15f
        c.save()
        c.translate(ix, iy)
        c.scale(e, e)
        pincel.shader = null
        pincel.color = comAlfa(TINTA, 0.85f * s)
        c.drawCircle(0f, 0f, r, pincel)
        traco.clearShadowLayer()
        traco.strokeWidth = u * 0.007f
        traco.color = comAlfa(LIMAO, s)
        c.drawCircle(0f, 0f, r, traco)
        val esc = r / 62f
        c.scale(esc, esc)
        traco.strokeWidth = u * 0.0105f / esc
        traco.color = comAlfa(Color.WHITE, s)
        tracoParcial(c, Icones.caminho(cena.icone), lim((dt - 0.18f) / 0.6f), traco)
        c.restore()
        pilula(c, cena.rotulo, ix, iy + r + u * 0.11f, dt - 0.25f, s, LIMAO)
    }

    // ------------------------------------------------------------ dinheiro voando
    private fun dinheiro(c: Canvas, cena: Cena, dt: Float, s: Float) {
        val rnd = java.util.Random(7L + (cena.inicio * 10).toLong())
        val bw = u * 0.20f
        val bh = u * 0.095f
        val g = h * 2.6f
        for (k in 0 until 14) {
            val ang0 = (rnd.nextFloat() * 2.2f - 1.1f)
            val vel = (1.6f + rnd.nextFloat() * 0.8f) * h
            val giroV = rnd.nextFloat() * 12f - 6f
            val esc = 0.8f + 0.4f * rnd.nextFloat()
            val tt = dt - k * 0.05f
            if (tt < 0f) continue
            val x = cx + sin(ang0) * vel * 0.55f * tt
            val y = h * 0.62f - cos(ang0) * vel * tt + 0.5f * g * tt * tt
            if (y > h + bh * 2) continue
            c.save()
            c.translate(x, y)
            c.rotate(Math.toDegrees((giroV * tt + ang0).toDouble()).toFloat())
            c.scale(esc, esc)
            pincel.shader = null
            pincel.color = comAlfa(NOTA, s)
            c.drawRoundRect(RectF(-bw / 2, -bh / 2, bw / 2, bh / 2), u * 0.008f, u * 0.008f, pincel)
            traco.clearShadowLayer()
            traco.strokeWidth = u * 0.003f
            traco.color = comAlfa(NOTA_ESCURA, s)
            val m = u * 0.008f
            c.drawRoundRect(RectF(-bw / 2 + m, -bh / 2 + m, bw / 2 - m, bh / 2 - m), u * 0.005f, u * 0.005f, traco)
            pincel.color = comAlfa(NOTA_ESCURA, s)
            c.drawCircle(0f, 0f, bh * 0.30f, pincel)
            texto.typeface = TiposMotion.titulo()
            texto.textAlign = Paint.Align.CENTER
            texto.textSize = bh * 0.42f
            texto.color = comAlfa(0xFFD9F7DB.toInt(), s)
            c.drawText("$", 0f, bh * 0.15f, texto)
            texto.textAlign = Paint.Align.LEFT
            c.restore()
        }
        pilula(c, cena.rotulo, cx, zonaTopo + h * 0.09f, dt - 0.15f, s, AMARELO)
    }

    /** Desenha só uma parte do caminho (efeito de "traço se desenhando"). */
    private fun tracoParcial(c: Canvas, caminho: Path, prog: Float, p: Paint) {
        if (prog <= 0f) return
        if (prog >= 1f) { c.drawPath(caminho, p); return }
        val medida = PathMeasure(caminho, false)
        var total = 0f
        do { total += medida.length } while (medida.nextContour())
        var resta = total * prog
        val m2 = PathMeasure(caminho, false)
        val parte = Path()
        do {
            val len = m2.length
            if (resta <= 0f) break
            m2.getSegment(0f, min(len, resta), parte, true)
            resta -= len
        } while (m2.nextContour())
        c.drawPath(parte, p)
    }
}

/** Ícones de linha desenhados numa caixa de 100 x 100 (centro em 0,0). */
object Icones {
    fun caminho(nome: String): Path {
        val p = Path()
        when (nome) {
            "lampada" -> {
                p.arcTo(RectF(-30f, -40f, 30f, 20f), 140f, 260f, true)
                p.lineTo(14f, 28f)
                p.lineTo(-14f, 28f)
                p.close()
                p.moveTo(-12f, 38f); p.lineTo(12f, 38f)
                p.moveTo(-8f, 47f); p.lineTo(8f, 47f)
                for (a in intArrayOf(-90, -40, -140, 0, 180)) {
                    val r = Math.toRadians(a.toDouble())
                    p.moveTo((40 * cos(r)).toFloat(), (-10 + 40 * sin(r)).toFloat())
                    p.lineTo((50 * cos(r)).toFloat(), (-10 + 50 * sin(r)).toFloat())
                }
            }
            "relogio" -> {
                p.addCircle(0f, 0f, 42f, Path.Direction.CW)
                p.moveTo(0f, 0f); p.lineTo(0f, -26f)
                p.moveTo(0f, 0f); p.lineTo(18f, 10f)
            }
            "celular" -> {
                p.addRoundRect(RectF(-26f, -44f, 26f, 44f), 8f, 8f, Path.Direction.CW)
                p.moveTo(-8f, 32f); p.lineTo(8f, 32f)
            }
            "alvo" -> {
                p.addCircle(0f, 0f, 42f, Path.Direction.CW)
                p.addCircle(0f, 0f, 26f, Path.Direction.CW)
                p.addCircle(0f, 0f, 10f, Path.Direction.CW)
                p.moveTo(46f, -46f); p.lineTo(4f, -4f)
            }
            "grafico" -> {
                p.moveTo(-40f, -40f); p.lineTo(-40f, 40f); p.lineTo(42f, 40f)
                p.moveTo(-30f, 24f); p.lineTo(-8f, 4f); p.lineTo(8f, 16f); p.lineTo(36f, -24f)
                p.moveTo(20f, -24f); p.lineTo(36f, -24f); p.lineTo(36f, -8f)
            }
            "cadeado" -> {
                p.addRoundRect(RectF(-30f, -6f, 30f, 42f), 6f, 6f, Path.Direction.CW)
                p.moveTo(-18f, -6f); p.lineTo(-18f, -20f)
                p.arcTo(RectF(-18f, -38f, 18f, -2f), 180f, 180f, false)
                p.lineTo(18f, -6f)
                p.addCircle(0f, 14f, 6f, Path.Direction.CW)
                p.moveTo(0f, 20f); p.lineTo(0f, 28f)
            }
            "raio" -> {
                p.moveTo(8f, -46f); p.lineTo(-22f, 6f); p.lineTo(2f, 6f); p.lineTo(-8f, 46f)
                p.lineTo(24f, -8f); p.lineTo(0f, -8f); p.close()
            }
            "alerta" -> {
                p.moveTo(0f, -42f); p.lineTo(44f, 38f); p.lineTo(-44f, 38f); p.close()
                p.moveTo(0f, -12f); p.lineTo(0f, 14f)
                p.moveTo(0f, 26f); p.lineTo(0f, 27f)
            }
            "camera" -> {
                p.addRoundRect(RectF(-44f, -26f, 22f, 30f), 6f, 6f, Path.Direction.CW)
                p.moveTo(22f, -6f); p.lineTo(44f, -20f); p.lineTo(44f, 24f); p.lineTo(22f, 10f)
            }
            "coracao" -> {
                p.moveTo(0f, 40f)
                p.cubicTo(-60f, 0f, -30f, -50f, 0f, -18f)
                p.cubicTo(30f, -50f, 60f, 0f, 0f, 40f)
                p.close()
            }
            "pessoas" -> {
                p.addCircle(-14f, -18f, 14f, Path.Direction.CW)
                p.moveTo(-40f, 38f); p.cubicTo(-40f, 8f, 12f, 8f, 12f, 38f)
                p.addCircle(22f, -10f, 11f, Path.Direction.CW)
                p.moveTo(16f, 16f); p.cubicTo(30f, 10f, 44f, 20f, 44f, 38f)
            }
            else -> p.addCircle(0f, 0f, 40f, Path.Direction.CW)
        }
        return p
    }
}
