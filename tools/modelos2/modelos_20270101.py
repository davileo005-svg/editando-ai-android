"""Modelos da rodada de 01/01/2027 (pesquisa de 25/12/2026 a 01/01/2027). Frases e montagens próprias, no formato das trends."""
from base import *  # noqa: F401,F403

# "acho que não fiquei bem nessa foto": começa com a foto bem de perto, depois abre e mostra a foto inteira
m = musica("bouncing")
modelo("apaga-essa", T("apaga essa, saí horrível", "delete that one, i look awful", "borra esa, salí horrible"), ["humor", "viagem", "amigos"], m,
  [col(8, "#000000", [foto(1, .36, .78, 2.8, 2.8)], [t(T("apaga essa,\neu saí horrível", "delete that one,\ni look awful", "borra esa,\nsalí horrible"), "frase", "0.5,0.80", larg=.8)]),
   cena(12, "zoom_out", g=1, textos=[t(T("amiga, ninguém vai olhar pra você\ncom esse mar atrás", "babe, nobody's looking at you\nwith that sea behind you", "amiga, nadie te va a mirar\ncon ese mar detrás"), "frase", "0.5,0.82", "pop", 1, tam=.85, larg=.86)])],
  ["mina_mar"], capaT=11,
  dica=T("Use uma foto sua num lugar bonito. O começo mostra você bem de perto; depois a foto abre inteira.", "Use a photo of you somewhere pretty. It starts up close, then opens to the whole photo.", "Usa una foto tuya en un lugar bonito. Empieza de cerca y luego se abre entera."))

# "como é ser casada com…?": pergunta de comentário, resposta curta
m = musica("fresh-fit")
modelo("casada-com", T("como é ser casada com…?", "what's it like being married to…?", "¿cómo es estar casada con…?"), ["casal", "humor"], m,
  [cena(16, tipo="video", textos=[
    t(T("Resposta para @ju|como é ser casada com alguém que acorda às 5h pra correr?", "Replying to @ju|what's it like being married to someone who wakes up at 5 am to run?", "Respuesta a @ju|¿cómo es estar casada con alguien que se levanta a las 5 para correr?"), "comentario", "0.42,0.11", "pop", larg=.74),
    t(T("não sei.\nquando ele acorda\neu ainda tô dormindo", "no idea.\nwhen he wakes up\ni'm still asleep", "ni idea.\ncuando él se levanta\nyo sigo dormida"), "frase", "0.5,0.84", "pop", 6, larg=.8)])],
  ["make"], capaT=12,
  dica=T("Grave você olhando pra câmera com cara de quem não sabe de nada. Troque a pergunta pela mania do seu parceiro.", "Film yourself looking clueless at the camera. Swap in your partner's habit.", "Grábate mirando a cámara sin saber nada. Cambia la pregunta por la manía de tu pareja."),
  som=("married to a… ask him", "whats it like being married to a"))

# bolo dos fracassos: uma vela pra cada coisa que deu errado no ano
m = musica("comic-game-loop-mischief")
modelo("bolo-dos-fracassos", T("bolo do que flopou em 2026", "cake for my 2026 flops", "pastel de lo que falló en 2026"), ["humor", "fim-de-ano"], m,
  [cena(20, "zoom_in", textos=[
    t(T("uma vela pra cada\ncoisa que flopou\nem 2026", "one candle for\nevery flop\nof 2026", "una vela por\ncada fracaso\nde 2026"), "frase", "0.5,0.20", fim=6, tam=.9, larg=.86),
    t(T("FLOPOU EM 2026|a dieta (11 vezes)|acordar cedo|o curso que não abri|guardar dinheiro|responder na hora", "FLOPPED IN 2026|the diet (11 times)|waking up early|the course i never opened|saving money|texting back", "FALLÓ EN 2026|la dieta (11 veces)|madrugar|el curso que no abrí|ahorrar|contestar a tiempo"), "lista", "0.5,0.40", "subir", 6, larg=.84),
    t(T("parabéns pra mim", "happy flop day to me", "felicidades a mí"), "frase", "0.5,0.86", "pop", 16)])],
  ["bolo"], capaT=18, alta=True,
  dica=T("Grave você acendendo as velinhas num bolo (ou num pão de queijo). Troque a lista pelas suas.", "Film yourself lighting candles on a cake (or a muffin). Swap in your own list.", "Grábate encendiendo velitas en un pastel. Cambia la lista por la tuya."))

# "o calendário de 2027 vazou": piada de calendário falso
m = musica("good-vibes")
modelo("calendario-2027", T("vazou o calendário de 2027", "2027 calendar leaked", "se filtró el calendario de 2027"), ["humor", "amigos", "dia-a-dia"], m,
  [col(20, "desfoque", [foto(1, .5, .5, .001, .001)], [
    t(T("VAZOU: 2027|janeiro: escrevo 2026|fevereiro: carnaval|março: agora começa|abril a nov: cansado|dezembro: já acabou?", "LEAKED: 2027|january: writing 2026|february: carnival|march: NOW it starts|april to nov: tired|december: it's over?", "SE FILTRÓ: 2027|enero: escribo 2026|febrero: carnaval|marzo: ahora empieza|abril a nov: cansado|diciembre: ¿ya terminó?"), "lista", "0.5,0.5", "subir", .5, larg=.88)])],
  ["amigos_rindo"], capaT=14,
  dica=T("Troque os meses pelo jeito que o seu ano costuma ser. Quanto mais verdade, mais a pessoa manda pros amigos.", "Rewrite the months the way your year really goes.", "Cambia los meses por cómo es tu año de verdad."))

# "minha música de entrada de 2027": um vídeo seu chegando, com o player por cima
m = musica("earning-happiness")
modelo("musica-de-entrada", T("minha música de entrada de 2027", "my 2027 intro song", "mi canción de entrada de 2027"), ["fim-de-ano", "dia-a-dia"], m,
  [cena(16, "zoom_in", tipo="video", textos=[t(T("música de entrada: 2027|eu, chegando devagarinho", "2027 intro song|me, easing in", "canción de entrada: 2027|yo, llegando despacito"), "player", "0.5,0.80", "subir", 1, larg=.80)])],
  ["mina_topo"], capaT=8, alta=True,
  dica=T("No TikTok, abra a opção de texto, escreva \"2027 intro song\" e veja qual música aparece: coloque ela ao postar. Aqui vai um vídeo seu chegando em algum lugar.", "On TikTok, open the text option, type \"2027 intro song\" and add the song it gives you when posting. Put a clip of you arriving somewhere here.", "En TikTok, abre la opción de texto, escribe \"2027 intro song\" y añade la canción que salga al publicar."),
  som=("my 2027 intro song", "2027 intro song"))
