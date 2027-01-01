package ai.editando.app

import ai.editando.app.ui.Analise
import ai.editando.app.ui.AnaliseViral
import ai.editando.app.ui.Fechamentos
import ai.editando.app.ui.cobrirJanela
import ai.editando.app.ui.palavraNoPonto
import ai.editando.app.ui.Assinaturas
import ai.editando.app.ui.MedidasDoVideo
import ai.editando.app.ui.Momentos
import ai.editando.app.ui.PalavraSaida
import ai.editando.app.ui.Partes
import ai.editando.app.ui.Plano
import ai.editando.app.ui.SonsEfeito
import ai.editando.app.ui.Trecho
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EdicaoTest {
    private fun fala(texto: String, passo: Double = 0.4): List<Whisper.Palavra> {
        var t = 0.3
        return texto.split(' ').map { w -> Whisper.Palavra(w, t, t + passo * 0.9).also { t += passo + if (w.endsWith(".") || w.endsWith("?")) 0.5 else 0.0 } }
    }
    private fun saida(texto: String) = fala(texto).map { PalavraSaida(it.texto, it.inicio, it.fim, false) }

    @Test fun contaOsPassosSoQuandoSaoPassos() {
        assertEquals(listOf(1, 2, 3), Assinaturas.passos(saida("Primeiro abra o aplicativo. Segundo escolha o vídeo. Terceiro exporte.")).map { it.second })
        assertEquals(listOf(1, 2), Assinaturas.passos(saida("Passo 1 lave bem o pano. Passo 2 deixe secar na sombra.")).map { it.second })
        assertTrue(Assinaturas.passos(saida("Espera um segundo que eu já volto na segunda feira.")).isEmpty())
        assertTrue(Assinaturas.passos(saida("O primeiro dia foi muito bom mesmo.")).isEmpty())
    }

    @Test fun aCameraNuncaMostraABordaDaImagem() {
        val sorte = java.util.Random(7)
        repeat(4000) {
            val a = 0.4f + sorte.nextFloat() * 2.2f
            val v = cobrirJanela(floatArrayOf(1f + sorte.nextFloat(), sorte.nextFloat() * 3 - 1.5f, sorte.nextFloat() * 3 - 1.5f, sorte.nextFloat() * 40 - 20f), a)
            val g = Math.toRadians(-v[3].toDouble())
            for (cx in listOf(-1f, 1f)) for (cy in listOf(-1f, 1f)) {
                val x = (cx - v[1]) * a; val y = cy - v[2]
                assertTrue(Math.abs((x * Math.cos(g) - y * Math.sin(g)) / a / v[0]) <= 1.001)
                assertTrue(Math.abs((x * Math.sin(g) + y * Math.cos(g)) / v[0]) <= 1.001)
            }
        }
        // o que já cabe não muda
        assertEquals(listOf(1.4f, 0.3f, -0.2f, 0f), cobrirJanela(floatArrayOf(1.4f, 0.3f, -0.2f, 0f), 1.78f).toList())
    }

    @Test fun etiquetaDoPreco() {
        val a = Assinaturas.precos(saida("Era de R$99 por R$49 só hoje."))
        assertEquals(listOf("R$ 99" to "R$ 49"), a.map { it.antes to it.texto })
        assertEquals(listOf("R$ 25"), Assinaturas.precos(saida("Sai por 25 reais a unidade.")).map { it.texto })
        assertEquals(listOf("30%"), Assinaturas.precos(saida("Tem 30% de desconto na loja.")).map { it.texto })
        assertTrue(Assinaturas.precos(saida("Eu tenho 3 filhos e moro no 12 andar.")).isEmpty())
    }

    @Test fun abreComOTrechoForteEDepoisSegueNaOrdem() {
        val t = Partes.comAbertura(listOf(Trecho(0.0, 10.0), Trecho(12.0, 20.0)), 13.0, 16.0)
        assertNotNull(t)
        val p = Plano(t!!, 1f, abertura = true)
        assertEquals(21.0, p.duracaoSaida, 1e-6)
        // a palavra dita aos 14 s aparece no lugar dela, não na amostra
        assertEquals(3.0 + 10.0 + 2.0, p.paraSaida(14.0), 1e-6)
        assertEquals(14.0, p.paraEntrada(1.0), 1e-6)
        val ps = fala("Isto é o começo de tudo. Agora vem a parte que ninguém conta. E este é o final da história.")
        val pl = Plano(Partes.comAbertura(listOf(Trecho(0.0, 12.0)), ps[7].inicio - 0.05, ps[12].fim + 0.05)!!, 1f, abertura = true)
        val f = Analise.frases(ps, pl, "podcast")
        assertTrue("a amostra tem legenda", f.first().inicio < 1.0 && f.first().palavras.first().texto == "vem")
        assertEquals("ninguém perde a legenda", ps.size + 6, f.sumOf { it.palavras.size })
        // já está no começo: não repete
        assertNull(Partes.comAbertura(listOf(Trecho(0.0, 10.0)), 0.5, 3.0))
    }

    @Test fun versaoCurtaComecaETerminaEmFrase() {
        val ps = fala("Oi pessoal tudo bem com vocês. Eu trabalhava doze horas por dia sem parar. Até que eu descobri um segredo que ninguém conta. Você precisa cobrar o preço certo. E sabe o que aconteceu? Os clientes continuaram comprando de mim. O faturamento subiu 40% em dois meses. Por isso faça a conta ainda hoje. Tchau gente até a próxima.")
        val fs = Momentos.frases(ps, FloatArray(0))
        val (a, b) = Momentos.janela(fs, 15.0)!!
        assertTrue("passou do tamanho", b - a <= 18.0)
        assertTrue("não começa em frase", fs.any { kotlin.math.abs(it.de - a) < 0.2 })
        assertTrue("não termina em frase", fs.any { kotlin.math.abs(it.ate - b) < 0.3 })
        assertNull("curto não precisa cortar", Momentos.janela(fs, 120.0))
        val sai = Momentos.oQueSai(listOf(a to b), listOf(0.0 to 60.0))
        assertEquals(60.0 - (b - a), sai.sumOf { it.second - it.first }, 0.01)
    }

    @Test fun analiseSemFalaNaoFalaDeLegenda() {
        val l = AnaliseViral.montar(MedidasDoVideo(40.0, FloatArray(400) { if (it in 300..320) -8f else -24f }, FloatArray(80) { 0.06f }, 0.5, FloatArray(80) { 0.5f }, null))
        assertTrue(l.none { "legenda" in it.titulo })
        assertTrue(l.any { !it.bom && it.hora in 29.0..32.0 })
    }

    @Test fun fotoInteiraNuncaPerdeAsBordas() {
        for (o in ai.editando.app.ui.MovimentoFoto.TODOS) for (i in 0..50) {
            val v = ai.editando.app.ui.MovimentoFoto.inteira(o.id, i / 50.0, i * 0.06)
            assertTrue("${o.id} saiu da tela", v[0] + kotlin.math.abs(v[1]) <= 1.0001f && v[0] + kotlin.math.abs(v[2]) <= 1.0001f && v[0] > 0.8f)
        }
    }

    @Test fun finalCobreATelaAntesDoUltimoQuadro() {
        for (dur in listOf(1.0, 3.0, 8.0, 60.0)) for (d in listOf(0.3f, 0.8f, 3f)) for (s in listOf(0f, 0.5f, 2f)) {
            val t = Fechamentos.tempo(d, s, dur)!!
            assertTrue("começa cedo demais: $dur $d $s", t.de >= dur * 0.4 - 1e-6)
            assertEquals("no último quadro a tela já está coberta", 1f, t.parte(dur - 1.0 / 30), 0f)
            assertEquals("antes do efeito não muda nada", 0f, t.parte(t.de - 0.01), 0f)
            assertEquals(1f, t.ganho(t.de - 0.01), 0f)
            assertEquals(0f, t.ganho(dur), 0f)
        }
        assertNull(Fechamentos.tempo(0.8f, 0f, 0.5))
    }

    @Test fun cleanNaoTemFinalEscondido() {
        for (e in listOf("clean", "viral", "podcast", "publicitario", "vlog", "luxo")) assertNull(e, Fechamentos.doEstilo(e))
        for (e in listOf("cinematografico", "historia")) assertTrue(e, Fechamentos.TODOS.any { it.id == Fechamentos.doEstilo(e)!!.first })
    }

    @Test fun finalEsperaAUltimaPalavra() {
        val ps = listOf(Whisper.Palavra("tchau", 4.0, 4.5), Whisper.Palavra("gente.", 4.5, 5.0))
        val curto = Plano(listOf(Trecho(0.0, 5.18)), 1f)
        // sobrou gravação: o vídeo vai até caber o efeito inteiro depois da fala
        assertEquals(5.9, Fechamentos.esticar(curto, ps, ps, 9.0, emptyList(), 0.8).duracaoSaida, 1e-6)
        // a 2x, o mesmo efeito gasta o dobro da gravação
        assertEquals(6.7, Fechamentos.esticar(Plano(listOf(Trecho(0.0, 5.18)), 2f), ps, ps, 9.0, emptyList(), 0.8).trechos.last().fim, 1e-6)
        // não sobrou: vai só até onde tem
        assertEquals(5.4, Fechamentos.esticar(curto, ps, ps, 5.4, emptyList(), 0.8).duracaoSaida, 1e-6)
        // não entra na fala seguinte, que foi cortada, nem no pedaço que a pessoa tirou
        assertEquals(5.45, Fechamentos.esticar(curto, ps, ps + Whisper.Palavra("éé", 5.5, 5.8), 9.0, emptyList(), 0.8).duracaoSaida, 1e-6)
        assertEquals(5.3, Fechamentos.esticar(curto, ps, ps, 9.0, listOf(1.0, 5.3), 0.8).duracaoSaida, 1e-6)
        // já tem espaço de sobra: fica igual
        val folgado = Plano(listOf(Trecho(0.0, 8.0)), 1f)
        assertTrue(folgado === Fechamentos.esticar(folgado, ps, ps, 9.0, emptyList(), 0.8))
    }

    @Test fun legendaAbreNaFalaEmQueOVideoParou() {
        val ps = listOf(Whisper.Palavra("Oi", 0.5, 0.8), Whisper.Palavra("gente.", 0.8, 1.2), Whisper.Palavra("Olha", 4.0, 4.3), Whisper.Palavra("isso.", 4.3, 4.8))
        val todas = ps.indices.toList()
        assertEquals(0, palavraNoPonto(ps, todas, 0.0))
        assertEquals(1, palavraNoPonto(ps, todas, 1.0))
        assertEquals("a legenda ainda está na tela", 1, palavraNoPonto(ps, todas, 1.5))
        assertEquals("quase na próxima", 2, palavraNoPonto(ps, todas, 3.8))
        assertEquals(3, palavraNoPonto(ps, todas, 9.0))
        assertEquals("só vale o que está na lista", 3, palavraNoPonto(ps, listOf(3), 1.0))
        assertEquals(-1, palavraNoPonto(ps, emptyList(), 1.0))
    }

    @Test fun todoSomEscolhidoExiste() {
        for (k in SonsEfeito.KITS) for (m in listOf("corte", "troca", "titulo", "digitar", "imagem", "pulo", "sai", "impacto", "antes", "chamada", "numero", "clique")) for (v in 0..4) {
            assertTrue("${k.id}/$m", SonsEfeito.escolher(k.id, m, v) in SonsEfeito.SONS)
        }
        for (s in SonsEfeito.PARA_TROCAR) assertTrue(s, s in SonsEfeito.SONS)
        for (o in ai.editando.app.ui.Finais.TODOS) for ((_, som, _) in ai.editando.app.ui.Finais.sons(o.id)) assertTrue(som, som in SonsEfeito.SONS)
    }
}
