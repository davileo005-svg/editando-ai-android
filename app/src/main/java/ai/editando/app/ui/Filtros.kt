package ai.editando.app.ui

import ai.editando.app.tr
import androidx.media3.effect.RgbMatrix

/**
 * Conta de cor em cima de um pixel (vermelho, verde e azul de 0 a 1): 3 linhas com 3 pesos e 1 soma.
 * A mesma conta vale para a prévia, para as miniaturas dos filtros e para o vídeo exportado,
 * então o que aparece na tela é o que sai no arquivo.
 */
class ContaCor {
    val m = floatArrayOf(1f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 1f, 0f)

    private fun depois(n: FloatArray): ContaCor {
        val r = FloatArray(12)
        for (l in 0..2) for (c in 0..3) {
            var s = if (c == 3) n[l * 4 + 3] else 0f
            for (k in 0..2) s += n[l * 4 + k] * m[k * 4 + c]
            r[l * 4 + c] = s
        }
        r.copyInto(m)
        return this
    }

    /** 1 = igual, 0 = preto e branco, acima de 1 = cores mais vivas. Cinza continua cinza. */
    fun saturar(s: Float): ContaCor {
        val r = 0.2126f * (1 - s); val g = 0.7152f * (1 - s); val b = 0.0722f * (1 - s)
        return depois(floatArrayOf(r + s, g, b, 0f, r, g + s, b, 0f, r, g, b + s, 0f))
    }

    /** De -1 a 1; 0 = igual. */
    fun contraste(c: Float): ContaCor {
        val f = (1f + c) / (1.0001f - c)
        val t = 0.5f * (1f - f)
        return depois(floatArrayOf(f, 0f, 0f, t, 0f, f, 0f, t, 0f, 0f, f, t))
    }

    fun ganho(r: Float, g: Float, b: Float) = depois(floatArrayOf(r, 0f, 0f, 0f, 0f, g, 0f, 0f, 0f, 0f, b, 0f))
    fun somar(r: Float, g: Float, b: Float) = depois(floatArrayOf(1f, 0f, 0f, r, 0f, 1f, 0f, g, 0f, 0f, 1f, b))

    /** Levanta as sombras (preto vira cinza), a cara de foto antiga. */
    fun desbotar(v: Float) = depois(floatArrayOf(1 - v, 0f, 0f, v, 0f, 1 - v, 0f, v, 0f, 0f, 1 - v, v))

    /** Pinta as sombras de uma cor e as luzes de outra (o visual "de filme"). */
    fun dividir(sombra: FloatArray, luz: FloatArray) = depois(
        floatArrayOf(
            1 + luz[0] - sombra[0], 0f, 0f, sombra[0],
            0f, 1 + luz[1] - sombra[1], 0f, sombra[1],
            0f, 0f, 1 + luz[2] - sombra[2], sombra[2],
        ),
    )

    /** Apaga verdes e azuis e segura o que é quente: a pessoa fica com cor e o resto quase cinza. */
    fun soPele(v: Float): ContaCor {
        saturar(1f - 0.62f * v)
        // o que tem mais vermelho que verde (pele, madeira) recebe a cor de volta
        val k = 0.85f * v
        return depois(floatArrayOf(1 + k, -k, 0f, 0f, 0.12f * k, 1 - 0.12f * k, 0f, 0f, -0.30f * k, 0.30f * k, 1f, 0f))
    }

    fun sepia(v: Float): ContaCor {
        fun x(a: Float, id: Float) = a * v + id * (1 - v)
        return depois(floatArrayOf(x(.393f, 1f), x(.769f, 0f), x(.189f, 0f), 0f, x(.349f, 0f), x(.686f, 1f), x(.168f, 0f), 0f, x(.272f, 0f), x(.534f, 0f), x(.131f, 1f), 0f))
    }

    /** Matriz 4x5 do Android (somas de 0 a 255), para a prévia. */
    fun android(): FloatArray = floatArrayOf(
        m[0], m[1], m[2], 0f, m[3] * 255, m[4], m[5], m[6], 0f, m[7] * 255, m[8], m[9], m[10], 0f, m[11] * 255, 0f, 0f, 0f, 1f, 0f,
    )

    /** Matriz 4x4 da exportação (uma coluna depois da outra). */
    fun exportar(): RgbMatrix {
        val g = floatArrayOf(m[0], m[4], m[8], 0f, m[1], m[5], m[9], 0f, m[2], m[6], m[10], 0f, m[3], m[7], m[11], 1f)
        return RgbMatrix { _, _ -> g }
    }

    fun igual() = m.contentEquals(floatArrayOf(1f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 1f, 0f))
}

/** [aplicar] recebe a força do filtro, de 0 a 1. */
class Filtro(val id: String, val nome: String, val explicacao: String, val aplicar: ContaCor.(Float) -> Unit)

object Filtros {
    val TODOS = listOf(
        Filtro("natural", tr("Natural"), tr("Sem filtro: as cores do jeito que você gravou.")) { },
        Filtro("vibrante", tr("Vibrante"), tr("Cores mais vivas e fortes. Chama atenção no feed.")) { i -> saturar(1f + 0.45f * i); contraste(0.06f * i) },
        Filtro("cinema", tr("Cinema"), tr("Tons de filme: sombras azuladas e pele quente.")) { i ->
            saturar(1f - 0.15f * i); contraste(0.10f * i); dividir(floatArrayOf(-0.03f * i, 0.01f * i, 0.05f * i), floatArrayOf(0.07f * i, 0.02f * i, -0.07f * i))
        },
        Filtro("filme35", tr("Filme 35 mm"), tr("Preto suave, sombra esverdeada e luz creme, como cinema de verdade.")) { i ->
            saturar(1f - 0.20f * i); contraste(0.07f * i); dividir(floatArrayOf(0.045f * i, 0.06f * i, 0.045f * i), floatArrayOf(0.02f * i, -0.005f * i, -0.085f * i))
        },
        Filtro("vitrine", tr("Vitrine"), tr("Branco limpo e cor viva, do jeito que loja mostra produto.")) { i -> ganho(1f + 0.07f * i, 1f + 0.075f * i, 1f + 0.085f * i); contraste(0.05f * i); saturar(1f + 0.20f * i) },
        Filtro("estudio", tr("Estúdio"), tr("Cor de podcast gravado em estúdio: pele quente e fundo um pouco frio.")) { i ->
            contraste(0.08f * i); dividir(floatArrayOf(-0.012f * i, 0f, 0.028f * i), floatArrayOf(0.045f * i, 0.012f * i, -0.035f * i)); saturar(1f + 0.05f * i)
        },
        Filtro("aco", tr("Aço"), tr("Tudo quase cinza e a pele continua com cor. Muito usado em vídeo de treino.")) { i -> soPele(i); contraste(0.13f * i); somar(0.012f * i, 0.012f * i, 0.018f * i) },
        Filtro("areia", tr("Areia"), tr("Tons de areia e aveia, com pouca cor. O luxo discreto.")) { i ->
            saturar(1f - 0.38f * i); desbotar(0.045f * i); ganho(1f + 0.055f * i, 1f + 0.015f * i, 1f - 0.075f * i)
        },
        Filtro("fita8", tr("Filmadora"), tr("Cor de filmadora de mão dos anos 90: quente, puxada para o rosa e forte.")) { i ->
            saturar(1f + 0.16f * i); contraste(-0.05f * i); dividir(floatArrayOf(0.07f * i, 0.04f * i, 0.075f * i), floatArrayOf(0.01f * i, -0.045f * i, -0.055f * i))
        },
        Filtro("dourado", tr("Pôr do sol"), tr("Luz dourada de fim de tarde. Lindo em rosto e paisagem.")) { i -> ganho(1f + 0.13f * i, 1f + 0.03f * i, 1f - 0.16f * i); saturar(1f + 0.12f * i) },
        Filtro("pele", tr("Luz macia"), tr("Suaviza as sombras e dá um toque de cor no rosto.")) { i -> contraste(-0.07f * i); ganho(1f + 0.04f * i, 1f, 1f - 0.02f * i); saturar(1f + 0.10f * i) },
        Filtro("quente", tr("Quente"), tr("Puxa para o laranja: clima de fim de tarde.")) { i -> ganho(1f + 0.10f * i, 1f + 0.03f * i, 1f - 0.09f * i) },
        Filtro("frio", tr("Frio"), tr("Puxa para o azul: visual limpo e moderno.")) { i -> ganho(1f - 0.08f * i, 1f + 0.01f * i, 1f + 0.10f * i) },
        Filtro("clean", tr("Claro e limpo"), tr("Mais luz e branco mais branco. Bom para loja, comida e beleza.")) { i -> ganho(1f + 0.10f * i, 1f + 0.10f * i, 1f + 0.12f * i); somar(0.02f * i, 0.02f * i, 0.02f * i); saturar(1f + 0.08f * i) },
        Filtro("drama", tr("Drama"), tr("Contraste forte e pouca cor. Bom para treino e história séria.")) { i -> saturar(1f - 0.45f * i); somar(0.035f * i, 0.035f * i, 0.035f * i); contraste(0.17f * i) },
        Filtro("vintage", tr("Vintage"), tr("Cor de foto antiga, quente e um pouco apagada.")) { i -> sepia(0.32f * i); desbotar(0.09f * i); contraste(0.05f * i) },
        Filtro("retro90", tr("Anos 90"), tr("Cor de fita antiga: esverdeado nas sombras e rosado nas luzes.")) { i ->
            saturar(1f + 0.10f * i); dividir(floatArrayOf(0.02f * i, 0.07f * i, 0.05f * i), floatArrayOf(0.05f * i, -0.02f * i, 0.02f * i))
        },
        Filtro("polaroid", tr("Polaroid"), tr("Foto instantânea: clara, com sombras azuladas.")) { i -> contraste(0.08f * i); dividir(floatArrayOf(0.03f * i, 0.05f * i, 0.11f * i), floatArrayOf(0.04f * i, 0.02f * i, -0.07f * i)) },
        Filtro("desbotado", tr("Desbotado"), tr("Pretos viram cinza e as cores descansam. Visual de revista.")) { i -> saturar(1f - 0.22f * i); desbotar(0.16f * i) },
        Filtro("pastel", tr("Pastel"), tr("Cores claras e suaves, com clima doce.")) { i -> saturar(1f - 0.18f * i); desbotar(0.10f * i); somar(0.05f * i, 0.025f * i, 0.05f * i) },
        Filtro("rosa", tr("Rosado"), tr("Um toque de rosa em tudo. Bom para moda e beleza.")) { i -> ganho(1f + 0.08f * i, 1f - 0.05f * i, 1f + 0.05f * i); somar(0.02f * i, 0f, 0.02f * i) },
        Filtro("neon", tr("Neon"), tr("Roxo nas sombras e azul nas luzes, cara de balada.")) { i -> saturar(1f + 0.35f * i); contraste(0.08f * i); dividir(floatArrayOf(0.07f * i, -0.03f * i, 0.13f * i), floatArrayOf(-0.03f * i, 0.02f * i, 0.09f * i)) },
        Filtro("noite", tr("Noite"), tr("Escurece e azula, como se fosse gravado à noite.")) { i -> saturar(1f - 0.35f * i); ganho(1f - 0.38f * i, 1f - 0.28f * i, 1f - 0.08f * i) },
        Filtro("verde", tr("Suspense"), tr("Verde escuro de filme de suspense.")) { i -> saturar(1f - 0.35f * i); contraste(0.12f * i); ganho(1f - 0.12f * i, 1f + 0.05f * i, 1f - 0.10f * i) },
        Filtro("sepia", tr("Sépia"), tr("Marrom de foto do tempo da vovó.")) { i -> sepia(i) },
        Filtro("pb", tr("Preto e branco"), tr("Preto e branco.")) { i -> saturar(1f - i) },
        Filtro("pb_forte", tr("Preto e branco forte"), tr("Preto bem preto e branco bem branco. Fica marcante.")) { i -> saturar(1f - i); somar(0.045f * i, 0.045f * i, 0.045f * i); contraste(0.22f * i) },
    )

    fun porId(id: String) = TODOS.firstOrNull { it.id == id } ?: TODOS[0]

    /** Tudo o que a aba Cor faz: correção automática, filtro e os ajustes na mão. */
    /** [luz]: o que a correção automática mediu neste vídeo (ver [LuzAuto]). [m]: de qual vídeo, se ele tiver cor própria. */
    fun conta(pr: Projeto, luz: FloatArray? = null, m: Midia? = null): ContaCor {
        val a = pr.corDe(m)
        val c = ContaCor()
        if (a.corAuto) {
            if (luz != null && luz.size >= 4) { c.ganho(luz[0], luz[1], luz[2]); c.somar(luz[3], luz[3], luz[3]) }
            c.contraste(0.03f)
            c.saturar(1.03f)
        }
        porId(a.filtro).aplicar(c, a.intensidadeFiltro / 100f)
        val t = a.temperatura / 100f
        if (t != 0f) c.ganho(1f + 0.14f * t, 1f + 0.02f * t, 1f - 0.14f * t)
        if (a.brilho != 0f) (a.brilho / 100f).let { b -> c.ganho(1f + 0.28f * b, 1f + 0.28f * b, 1f + 0.28f * b); c.somar(0.06f * b, 0.06f * b, 0.06f * b) }
        if (a.contraste != 0f) c.contraste(a.contraste / 100f * 0.35f)
        if (a.saturacao != 0f) c.saturar(1f + a.saturacao / 100f)
        if (a.desbotado != 0f) c.desbotar(a.desbotado / 100f * 0.25f)
        return c
    }

    /** Só o filtro, na força da pessoa (para as miniaturas). */
    fun soFiltro(id: String, forca: Float): FloatArray = ContaCor().also { porId(id).aplicar(it, forca / 100f) }.android()
}
