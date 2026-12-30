package ai.editando.app

import ai.editando.app.ui.EditarFala
import ai.editando.app.ui.aMao
import ai.editando.app.ui.escondida
import ai.editando.app.ui.escrita
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FalaTest {
    private val exemplo = "Olá, tudo bem? Hoje eu vou te mostrar uma coisa muito importante."

    private fun ouvidas(s: String, certeza: Float = 0.9f, semFala: Float = 0.02f) =
        s.split(' ').mapIndexed { i, w -> Whisper.Ouvida(Whisper.Palavra(w, i * 0.3, i * 0.3 + 0.25), certeza, semFala) }

    private fun limpo(s: String, certeza: Float = 0.9f, semFala: Float = 0.02f) = SemFala.limpar(ouvidas(s, certeza, semFala), exemplo).joinToString(" ") { it.texto }

    @Test fun anotacoesNaoViramLegenda() {
        assertEquals("", limpo("[Música de fundo]"))
        assertEquals("", limpo("(música de fundo)"))
        assertEquals("", limpo("♪ lá lá ♪"))
        assertEquals("Oi gente vamos começar.", limpo("Oi gente [música de fundo] vamos começar."))
    }

    @Test fun falaDeVerdadeFica() {
        assertEquals("Eu coloquei uma música de fundo no vídeo.", limpo("Eu coloquei uma música de fundo no vídeo."))
        assertEquals("Obrigado.", limpo("Obrigado."))
        assertEquals("vem comigo hoje", limpo("vem comigo hoje", 0.5f, 0.4f))
    }

    @Test fun fraseInventadaNoSilencioSai() {
        assertEquals("", limpo("Obrigado por assistir!", 0.4f, 0.7f))
        assertEquals("", limpo("Hoje eu vou te mostrar uma coisa muito importante."))
        assertEquals("", limpo("blá blé bli", 0.15f, 0.3f))
    }

    @Test fun falaGuardadaAntigaTambemELimpa() {
        val l = listOf(Whisper.Palavra("de", 0.0, 0.3), Whisper.Palavra("fundo]", 0.3, 0.6), Whisper.Palavra("Oi", 1.0, 1.3))
        assertEquals(listOf("Oi"), SemFala.semAnotacoes(l).map { it.texto })
    }

    private val fala = listOf(Whisper.Palavra("Oi", 0.5, 0.7), Whisper.Palavra("gente", 0.7, 1.0), Whisper.Palavra("tudo", 2.0, 2.3), Whisper.Palavra("bem?", 2.3, 2.6))

    private fun emOrdem(l: List<Whisper.Palavra>) {
        for (i in 1 until l.size) assertTrue(l[i].inicio >= l[i - 1].fim - 1e-6)
        l.forEach { assertTrue(it.fim > it.inicio) }
    }

    @Test fun adicionarNuncaFicaPorCimaDeOutra() {
        for (i in fala.indices) for (d in listOf(true, false)) {
            val r = EditarFala.adicionar(fala, i, "minha linda", d)
            assertEquals(6, r.size)
            emOrdem(r)
        }
    }

    @Test fun tirarETrazerDeVolta() {
        val t = EditarFala.tirar(fala, listOf(1))
        assertEquals(4, t.size)
        assertTrue(t[1].escondida)
        assertEquals("gente", t[1].escrita)
        assertEquals(fala, EditarFala.trazer(t, listOf(1)))
        // a marca sobrevive a guardar e abrir de novo
        assertTrue(SemFala.semAnotacoes(t)[1].escondida)
    }

    @Test fun legendaNovaOndeNinguemFala() {
        for (q in listOf(0.0, 0.6, 1.2, 2.4, 5.0)) emOrdem(EditarFala.nova(fala, "olha isso aqui", q, 8.0))
        val so = EditarFala.nova(emptyList(), "sem fala", 3.0, 8.0)
        assertTrue(so.all { it.aMao })
        assertEquals("sem fala", so.joinToString(" ") { it.escrita })
        assertTrue(EditarFala.tirar(so, listOf(0)).size == 1)
    }

    @Test fun trocarMantemAPontuacao() {
        assertEquals("ótimo?", EditarFala.trocar(fala[3], "ótimo").texto)
        assertEquals("ótimo!", EditarFala.trocar(fala[3], "ótimo!").texto)
    }
}
