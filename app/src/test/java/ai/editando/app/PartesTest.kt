package ai.editando.app

import ai.editando.app.ui.AgendaSons
import ai.editando.app.ui.EditarFala
import ai.editando.app.ui.ImagemPorCima
import ai.editando.app.ui.ImagensPorCima
import ai.editando.app.ui.LugarLivre
import ai.editando.app.ui.Parte
import ai.editando.app.ui.Partes
import ai.editando.app.ui.Plano
import ai.editando.app.ui.SomMarcado
import ai.editando.app.ui.Trecho
import ai.editando.app.ui.escondida
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PartesTest {
    // 0-3 fica, 3-5 é pausa cortada, 5-10 fica; tudo a 1x
    private val plano = Plano(listOf(Trecho(0.0, 3.0), Trecho(5.0, 10.0)), 1f)

    @Test fun pedacoVaiEVolta() {
        val o = Partes.noOriginal(plano, 2.0, 4.0)
        assertEquals(listOf(2.0 to 6.0), o)
        assertEquals(listOf(2.0 to 4.0), Partes.naSaida(plano, o[0].first, o[0].second))
        // acelerado, o pedaço do original é maior que o da tela
        val rapido = Plano(listOf(Trecho(0.0, 10.0)), 2f)
        assertEquals(listOf(2.0 to 6.0), Partes.noOriginal(rapido, 1.0, 3.0))
    }

    @Test fun tirarUmPedaco() {
        assertEquals(listOf(Trecho(0.0, 1.0), Trecho(2.0, 3.0), Trecho(5.0, 10.0)), Partes.semOsTirados(plano.trechos, listOf(1.0 to 2.0)))
        // tirar tudo não deixa o vídeo vazio
        assertEquals(plano.trechos, Partes.semOsTirados(plano.trechos, listOf(0.0 to 10.0)))
        // a palavra do pedaço tirado sai da legenda
        val fala = listOf(Whisper.Palavra("um", 0.2, 0.6), Whisper.Palavra("dois", 1.2, 1.6), Whisper.Palavra("três", 6.0, 6.4))
        val (p, l) = Partes.aplicar(plano, fala, listOf(Parte(1, Parte.TIRAR, 1.0, 2.0)))
        assertEquals(7.0, p.duracaoSaida, 1e-6)
        assertEquals(listOf("um", "três"), l.map { it.texto })
    }

    @Test fun semLegendaSoNoPedaco() {
        val fala = listOf(Whisper.Palavra("um", 0.2, 0.6), Whisper.Palavra("dois", 1.2, 1.6))
        val (p, l) = Partes.aplicar(plano, fala, listOf(Parte(1, Parte.SEM_LEGENDA, 1.0, 2.0)))
        assertEquals(plano.duracaoSaida, p.duracaoSaida, 1e-6)
        assertFalse(l[0].escondida)
        assertTrue(l[1].escondida)
    }

    @Test fun passagemMacia() {
        val l = listOf(2.0 to 4.0)
        assertEquals(0f, Partes.fora(l, 3.0), 0f)
        assertEquals(1f, Partes.fora(l, 5.0), 0f)
        assertTrue(Partes.fora(l, 4.1) in 0.01f..0.99f)
    }

    @Test fun parteGuardaEAbre() {
        val a = listOf(Parte(3, Parte.SOM, 1.25, 1.25, "impacto>fora", 100f), Parte(4, Parte.EFEITO, 1.0, 2.0, "brilhos", 65f))
        val j = org.json.JSONArray().apply { a.forEach { put(it.paraJson()) } }
        assertEquals(a, Parte.lista(org.json.JSONArray(j.toString())))
    }

    @Test fun sonsNaoSeAtropelam() {
        fun s(t: Double, n: String, peso: Int) = SomMarcado(t, n, n, 1f, peso)
        val r = AgendaSons.separar(listOf(s(1.0, "whoosh1", 4), s(1.1, "impacto", 7), s(1.2, "clique", 2), s(3.0, "ding1", 8)))
        assertEquals(listOf("impacto", "ding1"), r.map { it.som })
    }

    private val fala = listOf("Gente," to 0.2, "olha" to 0.6, "essa" to 0.9, "notícia" to 1.2, "aqui." to 1.7, "Eu" to 4.0, "achei" to 4.3, "incrível." to 4.7, "Agora" to 8.0, "vamos" to 8.4, "lá." to 8.8)
        .map { (w, t) -> Whisper.Palavra(w, t, t + 0.3) }

    @Test fun imagemEntraQuandoAPessoaFala() {
        assertEquals(0.6, ImagensPorCima.momentos(fala).first(), 1e-6)
        assertEquals(0.6, ImagensPorCima.quando(fala, 2.0, emptyList()), 1e-6)
        val f = ImagensPorCima.fim(fala, 0.6, 20.0)
        assertTrue(f in 3.1..5.6)
    }

    @Test fun imagensEspalhadasSemSeCruzar() {
        for (n in 1..6) {
            val l = ImagensPorCima.distribuir(fala, n, 0.0, 12.0)
            assertTrue(l.isNotEmpty())
            for (i in 1 until l.size) assertTrue("$n: $l", l[i].first >= l[i - 1].second)
            assertTrue(l.all { it.second > it.first && it.second <= 12.0 + 1e-6 })
        }
    }

    @Test fun imagemNuncaTapaORosto() {
        val alto = LugarLivre.escolher(0.12f, 0.40f, 0.42f)
        assertTrue("fica embaixo do queixo", alto.y - alto.tamanho * 0.42f / 2 >= 0.40f)
        val baixo = LugarLivre.escolher(0.45f, 0.75f, 0.42f)
        assertTrue("fica acima da testa", baixo.y + baixo.tamanho * 0.42f / 2 <= 0.45f)
    }

    @Test fun animacaoComecaEscondidaETerminaNoLugar() {
        val im = ImagemPorCima(1, "x", 1f, 0.0, 3.0)
        for (e in ImagensPorCima.ENTRADAS.filter { it.id != "nenhuma" }) {
            val p = ImagensPorCima.pose(im.copy(entrada = e.id), 0.0, 3.0)
            assertTrue(e.id, p.alfa < 0.01f || p.abre < 0.01f)
            val q = ImagensPorCima.pose(im.copy(entrada = e.id), ImagensPorCima.ENTRA + 0.001, 3.0)
            assertEquals(e.id, 0f, q.dx, 0.001f)
            assertEquals(e.id, 0f, q.dy, 0.001f)
            assertEquals(e.id, 1f, q.alfa, 0f)
        }
    }

    @Test fun palavraEscondidaNaoVoltaSozinha() {
        val t = EditarFala.tirar(fala, listOf(2))
        assertTrue(Partes.aplicar(plano, t, emptyList()).second[2].escondida)
    }
}
