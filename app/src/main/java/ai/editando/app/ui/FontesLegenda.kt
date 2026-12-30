package ai.editando.app.ui

import ai.editando.app.tr

import android.content.Context
import android.graphics.Typeface
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Fontes que a pessoa pode escolher para a legenda (todas com licença OFL, livres para uso comercial).
 * O app baixa a fonte uma vez só, quando ela é escolhida, e guarda no aparelho.
 */
object FontesLegenda {
    data class Opcao(val id: String, val nome: String, val explicacao: String, val arquivo: String, val caminho: String)

    private const val CDN = "https://cdn.jsdelivr.net/npm/@expo-google-fonts"

    val OPCOES = listOf(
        Opcao("padrao", tr("Do estilo"), tr("Usa a fonte que combina com o estilo escolhido."), "", ""),
        Opcao("bricolage", tr("Bricolage"), tr("Moderna e marcante, a mesma do app."), "bricolage_800", "bricolage-grotesque@0.4.2/800ExtraBold/BricolageGrotesque_800ExtraBold.ttf"),
        Opcao("montserrat", tr("Montserrat"), tr("Grossa e redonda, clássica dos vídeos virais."), "montserrat_900", "montserrat@0.4.2/900Black/Montserrat_900Black.ttf"),
        Opcao("classica", tr("Clássica"), tr("A letra branca simples dos vídeos do TikTok."), "montserrat_600", "montserrat@0.4.2/600SemiBold/Montserrat_600SemiBold.ttf"),
        Opcao("poppins", tr("Poppins"), tr("Limpa e geométrica, ótima para dicas e tutoriais."), "poppins_800", "poppins@0.4.1/800ExtraBold/Poppins_800ExtraBold.ttf"),
        Opcao("anton", tr("Anton"), tr("Alta e estreita, cabe mais texto e chama atenção."), "anton_400", "anton@0.4.2/400Regular/Anton_400Regular.ttf"),
        Opcao("bebas", tr("Bebas Neue"), tr("Só maiúsculas, estilo cartaz e esporte."), "bebas_400", "bebas-neue@0.4.1/400Regular/BebasNeue_400Regular.ttf"),
        Opcao("inter", tr("Inter"), tr("Discreta e muito legível, boa para podcast."), "inter_800", "inter@0.4.3/800ExtraBold/Inter_800ExtraBold.ttf"),
        Opcao("archivo", tr("Archivo Black"), tr("Bem grossa e reta, estilo manchete."), "archivo_400", "archivo-black@0.4.1/400Regular/ArchivoBlack_400Regular.ttf"),
        Opcao("rubik", tr("Rubik"), tr("Gordinha de cantos arredondados, simpática."), "rubik_900", "rubik@0.4.2/900Black/Rubik_900Black.ttf"),
        Opcao("oswald", tr("Oswald"), tr("Estreita e forte, cara de jornal e esporte."), "oswald_700", "oswald@0.4.2/700Bold/Oswald_700Bold.ttf"),
        Opcao("space", tr("Space Grotesk"), tr("Moderna, com cara de tecnologia."), "space_700", "space-grotesk@0.4.1/700Bold/SpaceGrotesk_700Bold.ttf"),
        Opcao("syne", tr("Syne"), tr("Larga e diferente, de moda e arte."), "syne_800", "syne@0.4.2/800ExtraBold/Syne_800ExtraBold.ttf"),
        Opcao("fredoka", tr("Fredoka"), tr("Redondinha e fofa, para criança e pet."), "fredoka_700", "fredoka@0.4.1/700Bold/Fredoka_700Bold.ttf"),
        Opcao("bangers", tr("Bangers"), tr("Letra de gibi, para vídeo engraçado."), "bangers_400", "bangers@0.4.1/400Regular/Bangers_400Regular.ttf"),
        Opcao("luckiest", tr("Luckiest Guy"), tr("Gorda e divertida, estilo capa de YouTube."), "luckiest_400", "luckiest-guy@0.4.1/400Regular/LuckiestGuy_400Regular.ttf"),
        Opcao("righteous", tr("Righteous"), tr("Curvas dos anos 70."), "righteous_400", "righteous@0.4.1/400Regular/Righteous_400Regular.ttf"),
        Opcao("playfair", tr("Playfair"), tr("Serifada e elegante, ar de revista."), "playfair_700i", "playfair-display@0.4.2/700Bold_Italic/PlayfairDisplay_700Bold_Italic.ttf"),
        Opcao("instrument", tr("Instrument"), tr("Itálico fino, o \"toque de revista\" que está em alta."), "instrument_italic", "instrument-serif@0.4.1/400Regular_Italic/InstrumentSerif_400Regular_Italic.ttf"),
        Opcao("caveat", tr("Caveat"), tr("Letra de mão, com cara de bilhete e diário."), "caveat_700", "caveat@0.4.2/700Bold/Caveat_700Bold.ttf"),
        Opcao("dmserif", tr("DM Serif"), tr("Serifada e forte, para luxo e notícia."), "dmserif_400", "dm-serif-display@0.4.2/400Regular/DMSerifDisplay_400Regular.ttf"),
        Opcao("permanent", tr("Pincel atômico"), tr("Escrita com canetão na hora."), "permanent_400", "permanent-marker@0.4.0/400Regular/PermanentMarker_400Regular.ttf"),
        Opcao("pacifico", tr("Pacifico"), tr("Manuscrita de praia e verão."), "pacifico_400", "pacifico@0.4.1/400Regular/Pacifico_400Regular.ttf"),
        Opcao("lobster", tr("Lobster"), tr("Letra de placa de lanchonete."), "lobster_400", "lobster@0.4.1/400Regular/Lobster_400Regular.ttf"),
        Opcao("vt323", tr("Videogame"), tr("Pontinhos de jogo antigo."), "vt323_400", "vt323@0.4.1/400Regular/VT323_400Regular.ttf"),
        Opcao("courier", tr("Courier"), tr("Máquina de escrever, nostálgica."), "courier_700", "courier-prime@0.4.1/700Bold/CourierPrime_700Bold.ttf"),
    )

    @Volatile var pasta: File? = null
    private val cache = HashMap<String, Typeface>()

    /** A fonte de cada estilo quando a pessoa deixa em "Do estilo". */
    fun doEstilo(estilo: String) = when (estilo) {
        "viral" -> "montserrat"
        "publicitario" -> "poppins"
        "podcast" -> "inter"
        "cinematografico" -> "instrument"
        else -> "classica"
    }

    /** Todas as fontes que o projeto usa agora (a do estilo também conta). */
    fun precisa(pr: Projeto): List<String> = ((listOf(pr.legendaGeral() to pr.estilo) + pr.midias.filter { it.legenda != null || it.estilo != null }.map { pr.legendaDe(it) to pr.estiloDe(it) }).map { (l, estilo) ->
        if (l.fonteLegenda != "padrao") l.fonteLegenda else when (l.visualLegenda) { "quadrinhos" -> "luckiest"; "inclinada" -> "archivo"; "cinema" -> "classica"; else -> doEstilo(estilo) }
    } + (if ((listOf(pr.efeitoVisual) + pr.midias.mapNotNull { it.efeito?.efeitoVisual }).any { it == "vhs" || it == "camera" }) "vt323" else "padrao") + letrasDoEstilo(pr) + (if (pr.chamadaFinal) Finais.fontes(Finais.modelo(pr)) else emptyList())).filter { it != "padrao" }.distinct()

    /** As que os detalhes do estilo usam (etiqueta de preço, data à mão, número do passo). */
    private fun letrasDoEstilo(pr: Projeto): List<String> = if (!pr.assinatura) emptyList() else (pr.midias.mapNotNull { it.estilo } + pr.combinacao.ifEmpty { pr.estilo }).flatMap {
        when (it) { "aula" -> listOf("poppins"); "loja", "publicitario" -> listOf("anton", "poppins"); "vlog" -> listOf("caveat"); else -> emptyList() }
    }

    private fun opcao(id: String) = OPCOES.firstOrNull { it.id == id }

    private fun arquivo(o: Opcao): File? = pasta?.let { File(it, o.arquivo + ".ttf") }

    /** Já está no aparelho? */
    fun pronta(id: String): Boolean {
        val o = opcao(id) ?: return true
        if (o.arquivo.isEmpty()) return true
        val f = arquivo(o) ?: return false
        return f.exists() && f.length() > 1000L
    }

    /** A fonte escolhida, ou null para usar a do estilo (ou se ainda não baixou). */
    @Synchronized
    fun tipo(id: String): Typeface? {
        if (id == "padrao") return null
        cache[id]?.let { return it }
        val o = opcao(id) ?: return null
        val f = arquivo(o) ?: return null
        if (!f.exists() || f.length() < 1000L) return null
        return try {
            Typeface.createFromFile(f).also { cache[id] = it }
        } catch (_: Exception) {
            null
        }
    }

    /** Baixa a fonte se faltar (rodar fora da tela principal). Devolve true se ficou pronta. */
    fun baixar(ctx: Context, id: String): Boolean {
        val o = opcao(id) ?: return false
        if (o.arquivo.isEmpty()) return true
        val dir = pasta ?: File(ctx.filesDir, "fontes_v2").apply { mkdirs() }.also { pasta = it }
        val f = File(dir, o.arquivo + ".ttf")
        if (f.exists() && f.length() > 1000L) return true
        return try {
            val con = URL("$CDN/${o.caminho}").openConnection() as HttpURLConnection
            con.connectTimeout = 15000
            con.readTimeout = 20000
            val ok = if (con.responseCode == 200) {
                val tmp = File(dir, o.arquivo + ".tmp")
                con.inputStream.use { entrada -> tmp.outputStream().use { entrada.copyTo(it) } }
                tmp.length() > 1000L && tmp.renameTo(f)
            } else false
            con.disconnect()
            ok
        } catch (_: Exception) {
            false
        }
    }
}
