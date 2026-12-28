package ai.editando.app.ui.entrada

import ai.editando.app.Idioma
import ai.editando.app.modelos.CatalogoModelos
import ai.editando.app.modelos.Modelo
import ai.editando.app.tr
import android.content.Context

/** A "primeira semana": um modelo do catálogo para cada dia escolhido, pelo tipo de vídeo. */
object SemanaModelos {
    /** Pela resposta guardada em "perfil_nicho". Sem resposta vale a lista de vlog. */
    private val LISTAS = mapOf(
        "humor" to listOf("expectativa-realidade", "notificacao-cama", "mae-mandando", "pesquisei", "eu-so-queria", "todo-grupo-tem", "pov"),
        "dicas" to listOf("responde-comentario", "como-e-feito", "caderno", "pesquisei", "um-dois-tres", "dia-qualquer", "tres-da-manha"),
        "vendas" to listOf("aberto-hoje", "pedido-do-dia", "cliente-falou", "como-e-feito", "responde-comentario", "antes-do-corte", "um-dois-tres"),
        "vlog" to listOf("dia-qualquer", "diario-de-viagem", "tres-faixas", "caderno", "fotos-na-mesa", "quem-me-ve-rindo", "mural-seis"),
        "podcast" to listOf("responde-comentario", "duas-mensagens", "tres-da-manha", "minha-mae-dizia", "nao-sou-metido", "quem-me-ve-rindo", "pesquisei"),
        "games" to listOf("so-a-gente", "todo-grupo-tem", "expectativa-realidade", "um-dois-tres", "responde-comentario", "eu-so-queria", "pov"),
    )

    /** Os modelos da semana, um por dia. Lê o catálogo: chamar fora da tela principal. */
    fun modelos(ctx: Context, tipo: String?, quantos: Int): List<Modelo> {
        val lista = LISTAS[tipo] ?: LISTAS.getValue("vlog")
        val existentes = lista.mapNotNull { CatalogoModelos.porId(ctx, it) }
        // se um modelo saiu do catálogo, completa com outro que existe
        val sobra = CatalogoModelos.local(ctx).modelos.asSequence().filter { m -> existentes.none { it.id == m.id } }
        return (existentes.asSequence() + sobra).take(quantos).toList()
    }

    /** Como a ideia é apresentada: um título que se explica e o que gravar + o que o app faz. */
    class Ideia(val titulo: String, val frase: String)

    /**
     * O título e a frase de cada modelo, fiéis aos espaços dele em assets/modelos2_*.json (quantas cenas e que textos).
     * Modelo que não está aqui (entrou só para completar a lista) usa o nome e a quantidade de cenas.
     */
    fun ideia(m: Modelo): Ideia = when (m.id) {
        "expectativa-realidade" -> Ideia(tr("Como você achou que ia ser e como foi"), tr("Grave a expectativa e a realidade. O app mostra as duas juntas na tela."))
        "notificacao-cama" -> Ideia(tr("Quando a sua cama chama de volta"), tr("Grave 1 momento seu tentando fazer algo. O app põe a mensagem da cama na tela."))
        "mae-mandando" -> Ideia(tr("Quando a mãe não para de mandar mensagem"), tr("Grave 1 cena sua. O app faz as mensagens da mãe chegarem uma atrás da outra."))
        "pesquisei" -> Ideia(tr("O que você pesquisou e o que fez depois"), tr("Grave 7 cenas curtas. O app mostra a pesquisa e corta as cenas na música."))
        "eu-so-queria" -> Ideia(tr("3 coisas que você queria ganhar"), tr("Junte 3 coisas que você quer e 1 foto sua. O app monta o pedido na música."))
        "todo-grupo-tem" -> Ideia(tr("Os tipos de pessoa que todo grupo tem"), tr("Grave 5 cenas, uma para cada pessoa. O app escreve quem é cada uma."))
        "pov" -> Ideia(tr("A situação que todo mundo já viveu"), tr("Grave 1 reação engraçada. O app escreve a situação por cima; você troca a frase."))
        "responde-comentario" -> Ideia(tr("Responda um comentário em vídeo"), tr("Grave 1 vídeo respondendo. O app põe o comentário na tela e a música."))
        "como-e-feito" -> Ideia(tr("Mostre como é feito, em 3 passos"), tr("Grave o começo, 3 passos e o resultado. O app numera os passos."))
        "caderno" -> Ideia(tr("As coisas pequenas que te fizeram bem"), tr("Escolha 3 fotos ou vídeos. O app monta uma página de caderno com eles."))
        "um-dois-tres" -> Ideia(tr("1, 2 ou 3: qual você usaria?"), tr("Escolha 3 fotos em pé. O app numera cada uma e pergunta a quem assiste."))
        "dia-qualquer" -> Ideia(tr("Um dia comum de cada mês do ano"), tr("Junte a abertura e 12 cenas, uma por mês. O app escreve o mês em cada uma."))
        "tres-da-manha" -> Ideia(tr("O que fica na cabeça de madrugada"), tr("Grave 1 cena calma. O app escreve o desabafo na tela; você troca o texto."))
        "aberto-hoje" -> Ideia(tr("Avise que hoje está aberto"), tr("Grave 3 cenas do seu negócio. O app põe nome, horário e WhatsApp; você troca pelos seus."))
        "pedido-do-dia" -> Ideia(tr("A promoção de hoje, com os preços"), tr("Grave 3 cenas do produto. O app monta a lista de preços; você troca pelos seus."))
        "cliente-falou" -> Ideia(tr("O que um cliente falou de você"), tr("Grave 2 cenas do seu trabalho. O app destaca o depoimento; use só um verdadeiro."))
        "antes-do-corte" -> Ideia(tr("Antes e depois, com suspense"), tr("Grave o antes e 5 ângulos do resultado. O app segura o suspense e corta rápido."))
        "diario-de-viagem" -> Ideia(tr("3 dias de viagem em poucos segundos"), tr("Grave 5 cenas do passeio. O app escreve o que rolou em cada dia."))
        "tres-faixas" -> Ideia(tr("6 momentos, três de cada vez na tela"), tr("Escolha 6 fotos ou vídeos. O app divide a tela em três faixas e troca na música."))
        "fotos-na-mesa" -> Ideia(tr("Suas fotos espalhadas em cima da mesa"), tr("Escolha 5 fotos ou vídeos. O app solta um por um sobre a mesa, com música."))
        "quem-me-ve-rindo" -> Ideia(tr("O que ninguém vê por trás da risada"), tr("Grave 1 cena sua rindo. O app escreve a frase na tela, com música."))
        "mural-seis" -> Ideia(tr("O seu ano em 6 fotos"), tr("Escolha 6 fotos. O app monta um mural com o ano no título."))
        "duas-mensagens" -> Ideia(tr("Uma pergunta e a resposta sincera"), tr("Grave 1 cena. O app mostra as duas mensagens na tela; você troca o que dizem."))
        "minha-mae-dizia" -> Ideia(tr("Um conselho de mãe que ficou"), tr("Grave 1 cena tranquila. O app escreve o conselho; você troca pelo da sua."))
        "nao-sou-metido" -> Ideia(tr("Sobre escolher a própria paz"), tr("Grave 1 cena sua. O app escreve a frase na tela e põe a música."))
        "so-a-gente" -> Ideia(tr("A coisa que só o seu grupo leva a sério"), tr("Grave a abertura, 3 cenas e o final. O app numera e corta na música."))
        else -> Ideia(
            tr("Vídeo no modelo “{0}”", nome(m)),
            if (m.midias == 1) tr("Grave 1 cena. O app monta o vídeo com texto e música.") else tr("Grave {0} cenas. O app monta o vídeo com cortes e música.", m.midias),
        )
    }

    /** Só para mostrar: o catálogo guarda os nomes em minúsculas. */
    fun nome(modelo: Modelo): String {
        val nome = modelo.nome.em(Idioma.atual)
        return if (nome.startsWith("pov", ignoreCase = true)) "POV" + nome.drop(3)
        else nome.replaceFirstChar { it.titlecase(Idioma.locale()) }
    }

    /** Ids dos modelos que a pessoa já transformou em vídeo ("semana_feitos", separados por vírgula). */
    fun feitos(ctx: Context): Set<String> =
        ajustes(ctx).getString("semana_feitos", "").orEmpty().split(",").filter { it.isNotBlank() }.toSet()

    /** Chamado quando o vídeo de um modelo é salvo. Só o Início lê essa chave, direto do aparelho. */
    fun marcarFeito(ctx: Context, id: String) {
        val antes = feitos(ctx)
        if (id !in antes) ajustes(ctx).edit().putString("semana_feitos", (antes + id).joinToString(",")).apply()
    }

    private fun ajustes(ctx: Context) = ctx.getSharedPreferences("ajustes", Context.MODE_PRIVATE)
}
