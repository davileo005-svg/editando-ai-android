package ai.editando.app

/**
 * Tira da legenda o que não é fala.
 *
 * Quando ninguém está falando, o reconhecimento de voz escreve o que "acha" que ouviu: "[música de fundo]", "(risos)",
 * "♪" ou uma frase pronta como "Obrigado por assistir". Como ele devolve palavra por palavra, só a primeira ("[música")
 * era apagada, e aparecia "de fundo" escrito no vídeo de quem não falou nada.
 */
object SemFala {
    private val ABRE = charArrayOf('[', '(', '{', '♪', '♫', '*')
    private val FECHA = charArrayOf(']', ')', '}', '♪', '♫', '*')

    /** Palavras que só aparecem dentro dessas anotações (para limpar falas guardadas que já perderam o "[" do começo). */
    private val DE_ANOTACAO = setOf(
        "de", "da", "do", "das", "dos", "ao", "e", "em", "com", "fundo", "música", "musica", "som", "sons", "instrumental", "tema", "suave", "animada", "alegre", "tensa", "triste",
        "tocando", "risos", "risadas", "aplausos", "palmas", "silêncio", "inaudível", "vento", "barulho", "ruído", "motor", "intro", "abertura", "encerramento",
        "music", "background", "playing", "applause", "laughter", "laughing", "silence", "inaudible", "sound", "of", "the", "upbeat", "soft",
        "fondo", "risas", "silencio", "ruido", "la", "el", "del", "musique", "fond", "rires", "applaudissements", "bruit",
    )

    /** Frases que ele inventa no silêncio ou só com música. Vale quando a frase inteira é uma destas. */
    private val INVENTADAS = setOf(
        "obrigado", "obrigada", "obrigado por assistir", "obrigada por assistir", "obrigado por assistir o vídeo", "obrigado por assistirem", "tchau", "tchau tchau", "até a próxima", "até o próximo vídeo",
        "se inscreva no canal", "inscreva-se no canal", "e aí", "legenda adriana zanotto", "legendas pela comunidade amara.org", "música",
        "thank you", "thank you for watching", "thanks for watching", "bye", "bye bye", "you", "music", "please subscribe",
        "gracias", "gracias por ver el video", "gracias por ver", "suscríbete", "merci", "merci d'avoir regardé", "merci d'avoir regardé cette vidéo", "au revoir",
    )
    /** Estas nunca são ditas de verdade: saem sempre. */
    private val SEMPRE_FORA = listOf("amara.org", "adriana zanotto", "legendas pela comunidade", "subtítulos realizados", "sous-titres réalisés", "sottotitoli creati")
    /** Sozinhas na frase, são sempre anotação do reconhecimento. */
    private val SOZINHAS = setOf("música de fundo", "de fundo", "som de fundo", "background music", "música de", "música instrumental", "música suave", "música animada")

    private fun limpa(s: String) = s.lowercase().trim { !it.isLetterOrDigit() }
    private fun texto(l: List<Whisper.Ouvida>) = l.joinToString(" ") { limpa(it.palavra.texto) }.replace(Regex("\\s+"), " ").trim()
    private fun fimDeFrase(s: String) = s.trimEnd().let { it.endsWith(".") || it.endsWith("!") || it.endsWith("?") || it.endsWith("…") }

    /** Tira tudo o que está entre colchetes, parênteses ou notas de música, do "abre" ao "fecha". */
    fun semAnotacoes(l: List<Whisper.Palavra>): List<Whisper.Palavra> = tirarAnotacoes(l.map { Whisper.Ouvida(it) }).map { it.palavra }

    private fun tirarAnotacoes(l: List<Whisper.Ouvida>): List<Whisper.Ouvida> {
        val out = ArrayList<Whisper.Ouvida>(l.size)
        var i = 0
        while (i < l.size) {
            val t = l[i].palavra.texto.trim()
            if (t.isEmpty()) { i++; continue }
            if (t[0] in ABRE) {
                // a anotação inteira: até a palavra que fecha (no máximo 12, para um "(" perdido não comer a fala)
                var j = i
                while (j < l.size && j - i < 12 && !(l[j].palavra.texto.trim().let { x -> x.isNotEmpty() && x.trimEnd('.', ',', '!', '?').lastOrNull()?.let { c -> c in FECHA } == true && (j > i || x.length > 1) })) j++
                i = if (j < l.size && j - i < 12) j + 1 else i + 1
                continue
            }
            if (t.trimEnd('.', ',', '!', '?').lastOrNull()?.let { it in FECHA } == true && t.none { it in ABRE && it !in FECHA }) {
                // fechou sem abrir: o começo se perdeu. Sai esta e as palavras de anotação logo antes dela
                while (out.isNotEmpty() && limpa(out.last().palavra.texto) in DE_ANOTACAO && !fimDeFrase(out.last().palavra.texto)) out.removeAt(out.size - 1)
                i++
                continue
            }
            // sem letra nem número ("-", "...", "♪") não há o que ler
            if (t.any { it.isLetterOrDigit() }) out += l[i]
            i++
        }
        return out
    }

    private fun frases(l: List<Whisper.Ouvida>): List<List<Whisper.Ouvida>> {
        val out = ArrayList<List<Whisper.Ouvida>>()
        var atual = ArrayList<Whisper.Ouvida>()
        for (w in l) {
            if (atual.isNotEmpty() && (fimDeFrase(atual.last().palavra.texto) || w.palavra.inicio - atual.last().palavra.fim > 0.8)) { out += atual; atual = ArrayList() }
            atual.add(w)
        }
        if (atual.isNotEmpty()) out += atual
        return out
    }

    /** Fica só a fala de verdade. [exemplo] é a frase que o app mostra ao reconhecimento: no silêncio ele às vezes a repete. */
    fun limpar(lista: List<Whisper.Ouvida>, exemplo: String = ""): List<Whisper.Palavra> {
        val exemplos = exemplo.split('.', '?', '!').map { p -> p.split(' ').joinToString(" ") { limpa(it) }.replace(Regex("\\s+"), " ").trim() }.filter { it.count { c -> c == ' ' } >= 4 }
        val out = ArrayList<Whisper.Palavra>()
        var antes = ""
        var vezes = 0
        for (f in frases(tirarAnotacoes(lista))) {
            val t = texto(f)
            val certeza = f.map { it.certeza }.average()
            val semFala = f.maxOf { it.semFala }
            vezes = if (t == antes) vezes + 1 else 0
            antes = t
            val fora = SEMPRE_FORA.any { it in t } || t in SOZINHAS ||
                t in exemplos ||
                // frase pronta dita com pouca certeza, ou onde quase certamente não tem voz
                (t in INVENTADAS && (certeza < 0.6 || semFala > 0.35f)) ||
                (semFala > 0.6f && certeza < 0.55) || certeza < 0.22 ||
                // a mesma frase três vezes seguidas é o reconhecimento travado
                (vezes >= 2 && f.size >= 2)
            if (!fora) f.mapTo(out) { it.palavra }
        }
        return out
    }
}
