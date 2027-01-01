"""Os modelos. Frases e montagens próprias, nos formatos que estão em alta (pesquisa de 25/12/2026)."""
from base import *  # noqa: F401,F403

def frase(id, nome, cats, faixa, txt, foto_, b=20, pos="centro", mov="nenhum", filtro="nenhum", larg=0.86, alta=False, **k):
    musica(faixa)
    modelo(id, nome, ["frases"] + cats, faixa, [cena(b, mov, filtro=filtro)], [foto_], [t(txt, "frase", pos, larg=larg, **k)], alta=alta)

# ---------------------------------------------------------------- abre a vitrine
m = musica("make-funk")
modelo("eu-so-queria", T("eu só queria isso", "all i wanted", "yo solo quería esto"), ["fim-de-ano", "humor"], m,
  [col(24, "#FFFFFF", [foto(1, .255, .20, .40, .235), foto(2, .255, .47, .40, .235, 4), foto(3, .255, .74, .40, .235, 8), foto(4, .735, .68, .46, .46)],
   [t(T("querido Papai Noel,", "dear Santa,", "querido Papá Noel,"), "chapado", "0.735,0.17", cor="#111111", fonte="inter", tam=.66, larg=.46),
    t(T("esse ano eu fui muito gente boa", "i was really good this year", "este año me porté muy bien"), "chapado", "0.735,0.27", "palavra", 4, cor="#111111", fonte="inter", tam=.66, larg=.46),
    t(T("então pode mandar", "so go ahead", "así que mándalo"), "chapado", "0.735,0.40", "pop", 12, cor="#111111", fonte="inter", tam=.66, larg=.46)])],
  ["moto", "positano", "burger", "cara_sorriso"], dica=T("3 coisas que você quer + 1 foto sua.", "3 things you want + 1 photo of you.", "3 cosas que quieres + 1 foto tuya."), capaT=14, alta=True)

frase("quem-me-ve-rindo", T("quem me vê rindo", "if you see me laughing", "quien me ve riendo"), ["dia-a-dia"], "vintage",
  T("quem me vê\nrindo assim\nnem imagina\na semana\nque eu tive", "you see me\nlaughing\nbut you have\nno idea\nwhat a week i had", "quien me ve\nreír así\nno se imagina\nla semana\nque tuve"), "cara_sorriso", pos="0.5,0.66", alta=True)

m = musica("good-vibes")
modelo("dia-qualquer", T("um dia qualquer em…", "a random day in…", "un día cualquiera en…"), ["fim-de-ano", "dia-a-dia"], m,
  [cena(4, textos=[t(T("eu achei que não tinha feito nada esse ano", "i thought i did nothing this year", "pensé que no hice nada este año"), "frase", larg=.7)])] +
  [cena(2, textos=[t(T("um dia qualquer em " + a, "a random day in " + b, "un día cualquiera en " + c), "frase", "0.5,0.5", tam=.86, larg=.7)]) for a, b, c in
   [("janeiro", "january", "enero"), ("fevereiro", "february", "febrero"), ("março", "march", "marzo"), ("abril", "april", "abril"), ("maio", "may", "mayo"), ("junho", "june", "junio"),
    ("julho", "july", "julio"), ("agosto", "august", "agosto"), ("setembro", "september", "septiembre"), ("outubro", "october", "octubre"), ("novembro", "november", "noviembre"), ("dezembro", "december", "diciembre")]],
  ["dormindo", "amigas_ceu", "show", "cafe", "cao", "amigos_mesa", "mina_mar", "corrida", "casal_mirante", "burger", "amigos_balada", "kombi", "estrelinhas"],
  dica=T("Um vídeo curto e comum de cada mês. Quanto mais simples, melhor.", "One ordinary clip per month. Simpler is better.", "Un clip simple de cada mes."), capaT=5, alta=True,
  som=("a random day in…", "a random day in january trend"))

m = musica("fresh-fit")
modelo("nota-fiscal", T("nota fiscal do ano", "receipt of the year", "ticket del año"), ["fim-de-ano", "humor"], m,
  [col(20, "desfoque", [foto(1, .5, .5, .001, .001)], [t(T("NOTA FISCAL {ano}|\"tô chegando\"=184|\"última vez\" que eu saio=37|dieta na segunda=52|dieta na terça=0|áudio de 5 minutos=96|dinheiro guardado=R$ 4|TOTAL=vivi",
     "RECEIPT {ano}|\"on my way\"=184|\"last time\" going out=37|diet on monday=52|diet on tuesday=0|5-minute voice notes=96|money saved=$ 4|TOTAL=i lived",
     "TICKET {ano}|\"ya llego\"=184|\"última vez\" que salgo=37|dieta el lunes=52|dieta el martes=0|audios de 5 min=96|dinero ahorrado=$ 4|TOTAL=viví"), "recibo", "0.5,0.5", "subir", larg=.82)])],
  ["amigos_balada"], dica=T("Troque os itens pelos seus: é isso que faz a pessoa mandar para os amigos.", "Swap in your own items.", "Cambia los ítems por los tuyos."), capaT=16, alta=True)

m = musica("legends")
modelo("desejo-2027", T("qual seu desejo pra {ano_que_vem}?", "your wish for {ano_que_vem}?", "¿tu deseo para {ano_que_vem}?"), ["fim-de-ano"], m,
  [cena(8, textos=[t(T("qual seu desejo pra {ano_que_vem}?", "what's your wish for {ano_que_vem}?", "¿cuál es tu deseo para {ano_que_vem}?"), "frase", "0.5,0.62", larg=.6)])] +
  [cena(2) for _ in range(8)],
  ["cara_bone", "carro_estrada", "positano", "cidade_noite", "mina_carro", "toquio", "surf", "show", "por_do_sol"], capaT=3, alta=True,
  dica=T("Primeiro você, sério, olhando pra câmera. Depois, tudo que você quer.", "First you, serious. Then everything you want.", "Primero tú, serio. Después, todo lo que quieres."), som=("what's your wish for 2027", "whats your wish for 2027"))

m = musica("puppy-love")
modelo("musica-tocando", T("a música que me lembra você", "the song that reminds me of you", "la canción que me recuerda a ti"), ["casal", "fotos"], m,
  [col(6, "desfoque", [foto(i, .5, .40, .76, .4275, raio=.03)], mov="zoom_in") for i in (1, 2, 3)],
  ["casal_abraco", "casal_mirante", "casal_estudio"], [t(T("a nossa música|você e eu", "our song|you and me", "nuestra canción|tú y yo"), "player", "0.5,0.76", larg=.80)], capaT=3, alta=True)

m = musica("first-snow")
modelo("duas-mensagens", T("duas mensagens", "two messages", "dos mensajes"), ["frases", "casal"], m,
  [col(8, "#000000", [foto(1, .5, .5, .001, .001)], [t(T("você tem medo de quê?", "what are you afraid of?", "¿de qué tienes miedo?"), "msg_ele", "0.5,0.40", "pop", .5, larg=.86),
      t(T("de me acostumar com você e você ir embora", "of getting used to you and you leaving", "de acostumbrarme a ti y que te vayas"), "msg_eu", "0.5,0.50", "pop", 3.5, larg=.86)]),
   cena(12, "zoom_in", "fade", g=1)], ["cidade_noite"], capaT=6)

# ---------------------------------------------------------------- frases
frase("nao-sou-metido", T("não sou metido", "not stuck up", "no soy creído"), [], "fresh-fit",
  T("não sou metido,\nsó parei de ficar\nonde não cabe\na minha paz", "i'm not stuck up,\ni just stopped staying\nwhere my peace\ndoesn't fit", "no soy creído,\nsolo dejé de estar\ndonde no cabe\nmi paz"), "cara_branco", pos="0.5,0.55")
frase("tres-da-manha", T("3 da manhã", "3 am", "3 de la mañana"), [], "sad-boi",
  T("3 da manhã,\nninguém acordado\ne eu aqui\nlembrando de tudo\nque eu não falei", "3 am,\nno one's awake\nand i'm here\nthinking about everything\ni didn't say", "3 de la mañana,\nnadie despierto\ny yo aquí\npensando en todo\nlo que no dije"), "cara_bone", alta=True, filtro="pb", pos="0.5,0.72")
frase("me-ligou", T("ela perguntou se eu mudei", "she asked if i changed", "me preguntó si cambié"), ["treino"], "legends",
  T("ela perguntou\nse eu mudei\n\nmudei não,\nsó parei de faltar\nna academia", "she asked\nif i changed\n\nnah,\ni just stopped\nskipping the gym", "me preguntó\nsi cambié\n\nno,\nsolo dejé de faltar\nal gimnasio"), "cara_forte", b=26, pos="0.5,0.62")
frase("fila-do-acai", T("solteiro sim, sozinho também", "single yes, alone too", "soltero sí, solo también"), ["humor"], "good-vibes",
  T("solteiro sim,\nsozinho também,\nmas com o pix\ntodinho pra mim", "single yes,\nalone too,\nbut my money\nis all mine", "soltero sí,\nsolo también,\npero la plata\nes toda mía"), "cara_cadeira", pos="0.5,0.60")
frase("minha-mae-dizia", T("minha mãe sempre disse", "my mom always said", "mi mamá siempre dijo"), [], "nostalgic-piano",
  T("minha mãe sempre disse:\no que é seu\nnão precisa correr atrás,\nsó precisa estar pronto\nquando chegar", "my mom always said:\nwhat's yours\ndoesn't need chasing,\njust be ready\nwhen it comes", "mi mamá siempre dijo:\nlo que es tuyo\nno hay que perseguirlo,\nsolo estar listo\ncuando llegue"), "por_do_sol", b=22, larg=.92, tam=.84)
frase("obrigado-deus", T("obrigado por mais um ano", "thank you for another year", "gracias por un año más"), ["fim-de-ano"], "romantic-inspiration",
  T("não foi fácil,\nmas Deus\nnão me deixou\nem nenhum dia", "it wasn't easy,\nbut God\nnever left me,\nnot one day", "no fue fácil,\npero Dios\nno me dejó\nni un día"), "praia", b=22, alta=True)
frase("ela-e-calma", T("ela é calma", "she's calm", "ella es tranquila"), ["moda"], "city-lights",
  T("ela é calma\naté mexerem\ncom quem ela ama", "she's calm\nuntil you mess\nwith the ones\nshe loves", "ella es tranquila\nhasta que se meten\ncon los que ama"), "mina_topo", pos="0.5,0.70")

# ---------------------------------------------------------------- fotos e colagens
m = musica("falling-in-love")
gr = [foto(i + 1, .27 + .46 * (i % 2), .19 + .305 * (i // 2), .44, .29, i * 2, anim="pop", raio=.02) for i in range(6)]
modelo("mural-seis", T("mural de 6 fotos", "6 photo wall", "mural de 6 fotos"), ["fotos", "amigos"], m, [col(18, "#FFFFFF", gr, [t(T("{ano} em 6 fotos", "{ano} in 6 photos", "{ano} en 6 fotos"), "chapado", "0.5,0.962", cor="#111111", fonte="inter", tam=.62)])],
  ["amigos_rindo", "mina_mar", "show", "cafe_cama", "casal_mirante", "amigos_balada"], capaT=15)

m = musica("vintage")
modelo("cabine-de-fotos", T("cabine de fotos", "photo booth", "fotomatón"), ["fotos", "casal", "amigos"], m,
  [col(16, "#D9CFC1", [foto(i + 1, .5, .155 + .215 * i, .50, .200, i * 2, borda=.022, cor="#F7F4EE", anim="fade") for i in range(4)],
       [t(T("nós dois, {ano}", "us, {ano}", "nosotros, {ano}"), "chapado", "0.5,0.945", fonte="caveat", cor="#3A332B", tam=.95)])], ["casal_estudio", "casal_abraco", "amigos_trio", "abraco"], filtro="pb", capaT=12, alta=True)

m = musica("kids")
pol = [(.32, .24, -7), (.68, .30, 5), (.30, .55, 4), (.70, .60, -5), (.48, .80, 3)]
modelo("fotos-na-mesa", T("fotos em cima da mesa", "photos on the table", "fotos sobre la mesa"), ["fotos", "viagem", "amigos"], m,
  [col(18, "papel", [foto(i + 1, x, y, .42, .21, i * 2.5, rot=r, borda=.022, base=.06, sombra=True, anim="cair") for i, (x, y, r) in enumerate(pol)])],
  ["amigas_ceu", "kombi", "amigos_mesa", "mina_mar", "casal_mirante"], filtro="desbotado", capaT=16, alta=True)

m = musica("windows-down")
modelo("tres-faixas", T("três cenas", "three scenes", "tres escenas"), ["fotos", "viagem"], m,
  [col(8, "#000000", [foto(i + 1 + k * 3, .5, .168 + .332 * i, 1.0, .326, i * 1) for i in range(3)], mov="zoom_in") for k in range(2)],
  ["kombi", "mina_dirigindo", "praia", "por_do_sol", "aeroporto", "toquio"], [t(T("fora do ar", "out of office", "fuera de servicio"), "editorial", "0.5,0.5", "fade", 3)], capaT=5, alta=True)

m = musica("morning-coffee")
modelo("caderno", T("página do caderno", "journal page", "página del cuaderno"), ["fotos", "dia-a-dia"], m,
  [col(18, "quadriculado", [foto(1, .36, .25, .52, .27, rot=-4, borda=.018, sombra=True, anim="cair"), foto(2, .66, .55, .50, .26, 4, rot=3, borda=.018, sombra=True, anim="cair"), foto(3, .33, .80, .44, .22, 8, rot=-2, borda=.018, sombra=True, anim="cair")],
    [t(T("coisas pequenas que me fizeram bem", "little things that did me good", "cosas pequeñas que me hicieron bien"), "papelzinho", "0.76,0.33", "pop", 2, larg=.36), t(T("lembrar de repetir", "do this again", "repetir pronto"), "chapado", "0.76,0.80", "palavra", 10, fonte="caveat", cor="#2B4C9B", tam=.8, larg=.4)])],
  ["cafe", "cao_soneca", "doces"], capaT=16)

m = musica("back-in-the-80s")
modelo("dump-rapido", T("dump do ano (16 fotos)", "year dump (16 photos)", "dump del año (16 fotos)"), ["fim-de-ano", "fotos"], m,
  [cena(4, "zoom_in", textos=[t("{ano}", "limpo", fonte="inter", tam=2.6)])] + [cena(1) for _ in range(14)] + [cena(6, "zoom_out", textos=[t(T("obrigado, {ano}", "thank you, {ano}", "gracias, {ano}"), "limpo", "0.5,0.5", tam=1.2)])],
  ["amigas_ceu", "cafe", "amigos_rindo", "mina_neon", "show", "cao", "positano", "corrida", "brinde", "casal_mirante", "moto", "amigos_balada", "bolo", "mina_dirigindo", "estrelinhas", "kombi"],
  dica=T("Escolha 16 fotos na ordem do ano. Vídeo curto também serve.", "Pick 16 photos in order.", "Elige 16 fotos en orden."), capaT=2, alta=True)

m = musica("bouncing")
modelo("quatro-na-tela", T("4 na tela", "4 on screen", "4 en pantalla"), ["fotos", "moda"], m,
  [col(4, "#000000", [foto(1, .5, .5, 1, 1)]), col(4, "#000000", [foto(1, .5, .2485, 1, .497), foto(2, .5, .7515, 1, .497)]),
   col(8, "#000000", [foto(1, .2475, .2485, .495, .497), foto(2, .7525, .2485, .495, .497), foto(3, .2475, .7515, .495, .497, 2), foto(4, .7525, .7515, .495, .497, 4)]), cena(6, "zoom_in", g=4)],
  ["mina_rosa", "mina_parede", "mina_neon", "mina_casaco"], capaT=14)

m = musica("puppy-love")
modelo("crescendo-juntos", T("crescendo juntos", "growing up together", "creciendo juntos"), ["amigos", "casal"], m,
  [col(4, "#000000", [foto(2 * k + 1, .5, .2485, 1, .497), foto(2 * k + 2, .5, .7515, 1, .497, 2, anim="fade")], [t(T("antes", "then", "antes"), "limpo", "0.5,0.455", tam=.85), t(T("agora", "now", "ahora"), "limpo", "0.5,0.955", ini=2, tam=.85)]) for k in range(3)] +
  [cena(6, "zoom_in", textos=[t(T("a gente cresceu,\nmas continua igual", "we grew up,\nbut nothing changed", "crecimos,\npero seguimos igual"), "frase", "0.5,0.75", larg=.8)])],
  ["amigos_trio", "amigos_rindo", "casal_estudio", "casal_abraco", "amigas_ceu", "amigos_balada", "abraco"], dica=T("Pares de fotos: uma antiga e uma de agora, das mesmas pessoas.", "Pairs: one old photo, one recent.", "Pares: una foto vieja y una actual."), capaT=3,
  som=("losing our baby faces together", "losing our baby faces together"))

m = musica("city-lights")
modelo("capa-de-revista", T("capa de revista", "magazine cover", "portada de revista"), ["moda", "fotos"], m,
  [cena(16, "zoom_in", textos=[t(T("Ela", "Her", "Ella"), "editorial", "0.5,0.13", "fade", tam=2.7), t(T("a edição\nque ninguém\nesperava", "the issue\nno one\nsaw coming", "la edición\nque nadie\nesperaba"), "limpo", "0.31,0.74", "fade", 2, tam=.95, larg=.5, alin="esq", fonte="inter"),
     t(T("edição nº 1 · {ano}", "issue nº 1 · {ano}", "edición nº 1 · {ano}"), "limpo", "0.5,0.95", "fade", 3, tam=.6)])], ["mina_casaco"], capaT=6)

# ---------------------------------------------------------------- humor
m = musica("make-funk")
modelo("notificacao-cama", T("notificação da cama", "text from my bed", "mensaje de mi cama"), ["humor", "dia-a-dia"], m,
  [cena(16, textos=[t(T("Minha cama|volta. eu te perdoo|agora", "My bed|come back. i forgive you|now", "Mi cama|vuelve. te perdono|ahora"), "notificacao", "0.5,0.14", "descer", 3, larg=.90),
     t(T("eu tentando ter uma vida:", "me trying to have a life:", "yo intentando tener una vida:"), "frase", "0.5,0.80", tam=.9, larg=.8)])], ["barista"], capaT=6, alta=True)

m = musica("fresh-fit")
notifs = [("Mãe|cadê você|agora", "Mom|where are you|now", "Mamá|dónde estás|ahora"), ("Mãe|MARIA EDUARDA|agora", "Mom|FULL NAME|now", "Mamá|NOMBRE COMPLETO|ahora"), ("Mãe|tô te vendo online|agora", "Mom|i see you online|now", "Mamá|te veo en línea|ahora"), ("Mãe|depois a gente conversa.|agora", "Mom|we'll talk later.|now", "Mamá|luego hablamos.|ahora")]
modelo("mae-mandando", T("minha mãe às 23h01", "my mom at 11:01pm", "mi mamá a las 23:01"), ["humor", "amigos"], m,
  [cena(18, textos=[t(T("23:01|sexta-feira, 26 de dezembro", "11:01|Friday, December 26", "23:01|viernes, 26 de diciembre"), "bloqueio", "0.5,0.17", larg=.84)] +
    [t(T(*n), "notificacao", "0.5,%.3f" % (.40 + .125 * i), "pop", 3 + i * 2.5, larg=.90) for i, n in enumerate(notifs)])], ["amigos_balada"], capaT=14, alta=True)

m = musica("good-vibes")
modelo("pov", T("pov:", "pov:", "pov:"), ["humor", "dia-a-dia"], m, [cena(16, textos=[t(T("pov: você falou que ia só dar uma passadinha", "pov: you said you'd just stop by", "pov: dijiste que solo pasabas un rato"), "frase", "0.5,0.22", tam=.9, larg=.84)])], ["amigos_rindo"], capaT=2)

m = musica("bouncing")
modelo("expectativa-realidade", T("como eu achei / como foi", "how i pictured it / reality", "como lo imaginé / como fue"), ["humor"], m,
  [col(16, "#000000", [foto(1, .5, .2485, 1, .497), foto(2, .5, .7515, 1, .497, 6)], [t(T("como eu achei que ia ser", "how i pictured it", "como lo imaginé"), "frase", "0.5,0.43", tam=.8, larg=.9), t(T("como foi", "how it went", "como fue"), "frase", "0.5,0.93", ini=6, tam=.8, larg=.9)])], ["largada", "dormindo"], capaT=10)

m = musica("happy-dance")
modelo("todo-grupo-tem", T("todo grupo tem", "every group has", "todo grupo tiene"), ["amigos", "humor"], m,
  [cena(6, textos=[t(T("todo grupo tem:", "every group has:", "todo grupo tiene:"), "frase", "0.5,0.5")])] +
  [cena(6, textos=[t(T(*x), "frase", "0.5,0.76", "pop", tam=.95, larg=.8)]) for x in [("o que chega 2h atrasado", "the one 2 hours late", "el que llega 2h tarde"), ("o que nunca tem troco", "the one who never has cash", "el que nunca tiene plata"), ("o que some e volta casado", "the one who vanishes and comes back married", "el que desaparece y vuelve casado"), ("e eu, que organizo tudo", "and me, who plans it all", "y yo, que organizo todo")]],
  ["amigos_trio", "cara_chapeu", "cara_sorriso", "cara_jaqueta", "mina_oculos"], capaT=2)

m = musica("legends")
modelo("so-a-gente", T("só a gente leva a sério", "nobody else is locked in", "solo nosotros vamos en serio"), ["amigos", "treino"], m,
  [cena(8, textos=[t(T("aqui ninguém leva a sério", "nobody here takes it seriously", "aquí nadie se lo toma en serio"), "frase", larg=.7)])] + [cena(4, "tremer", textos=[t(str(i), "limpo", "0.5,0.5", "zoom", fonte="anton", tam=4.2)]) for i in (1, 2, 3)] +
  [cena(8, textos=[t(T("só a gente", "except us", "solo nosotros"), "frase", "0.5,0.70")])], ["amigos_cafe", "corrida", "largada", "cara_forte", "amigos_balada"], filtro="pb", capaT=2, alta=True,
  som=("in this town everybody's easy", "in this town everybodys easy except me trend"))

m = musica("city-lights")
modelo("responde-comentario", T("respondendo comentário", "replying to a comment", "respondiendo un comentario"), ["dia-a-dia", "negocio", "humor"], m,
  [cena(16, tipo="video", textos=[t(T("Resposta para @ana|ensina a fazer isso pelo amor de Deus", "Replying to @ana|please teach me how to do this", "Respuesta a @ana|enséñame a hacer eso por favor"), "comentario", "0.40,0.19", "pop", larg=.70)])], ["bolo"], capaT=3)

m = musica("windows-down")
modelo("pesquisei", T("pesquisei no Google", "i searched it", "lo busqué"), ["viagem", "humor"], m,
  [cena(7, textos=[t(T("como sumir por 3 dias", "how to vanish for 3 days", "cómo desaparecer 3 días"), "busca", "0.5,0.45", larg=.90)])] + [cena(2) for _ in range(6)], ["dormindo", "aeroporto", "mina_mar", "positano", "praia", "casal_mirante", "por_do_sol"], capaT=6)

# ---------------------------------------------------------------- casal e amizade
m = musica("everything-dreamed")
modelo("se-eu-pudesse", T("se eu pudesse voltar", "if i could go back", "si pudiera volver"), ["casal", "frases"], m,
  [cena(4, "zoom_in", textos=[t(T(*x), "limpo", "0.5,0.80", "fade", larg=.8)]) for x in [("se eu pudesse voltar no tempo", "if i could go back in time", "si pudiera volver en el tiempo"), ("eu não mudaria nada", "i wouldn't change a thing", "no cambiaría nada"), ("só te encontraria mais cedo", "i'd just find you sooner", "solo te encontraría antes"), ("pra ter você por mais tempo", "to have you longer", "para tenerte más tiempo")]],
  ["cidade_noite", "casal_mirante", "casal_abraco", "casal_estudio"], filtro="cinema", capaT=11, alta=True, som=("My Moon My Man (cover do FINNEAS)", "my moon my man couple"))

m = musica("romantic-inspiration")
modelo("dias-com-voce", T("dias com você", "days with you", "días contigo"), ["casal", "aniversario"], m,
  [col(5, "#F4F1EC", [foto(i, .5, .43, .78, .52)], mov="zoom_in") for i in (1, 2, 3, 4)], ["casal_abraco", "casal_mirante", "abraco", "casal_estudio"],
  [t(T("1.095 dias", "1,095 days", "1.095 días"), "chapado", "0.5,0.785", fonte="inter", cor="#111111", tam=1.25), t(T("e eu ainda fico nervoso quando você chega", "and i still get nervous when you walk in", "y todavía me pongo nervioso cuando llegas"), "chapado", "0.5,0.87", "palavra", 2, fonte="classica", cor="#555555", tam=.62, larg=.72)], capaT=9)

m = musica("falling-in-love")
modelo("amiga-parabens", T("hoje é dia dela", "it's her day", "hoy es su día"), ["aniversario", "amigos"], m,
  [cena(6, "zoom_in", textos=[t(T("hoje é dia de aguentar essa aqui", "today we celebrate this one", "hoy celebramos a esta"), "frase", "0.5,0.75", larg=.72)])] + [cena(2) for _ in range(5)] +
  [cena(6, "zoom_out", textos=[t(T("feliz aniversário, Bia.\nobrigada por tudo", "happy birthday, Bia.\nthank you for everything", "feliz cumple, Bia.\ngracias por todo"), "frase", "0.5,0.74", larg=.8)])], ["mina_oculos", "amigas_ceu", "amigos_rindo", "brinde", "mina_rosa", "bolo", "estrelinhas"], capaT=3)

# ---------------------------------------------------------------- moda e beleza
m = musica("back-in-the-80s")
modelo("um-dois-tres", T("1, 2 ou 3?", "1, 2 or 3?", "¿1, 2 o 3?"), ["moda"], m,
  [col(16, "#FFFFFF", [foto(i + 1, .172 + .328 * i, .5, .318, 1, i * 2, anim=a) for i, a in enumerate(("descer", "subir", "descer"))], [t(str(i + 1), "limpo", "%.3f,0.90" % (.172 + .328 * i), ini=1 + i * 2, fonte="inter", tam=1.6) for i in range(3)] + [t(T("qual você usaria?", "which would you wear?", "¿cuál usarías?"), "frase", "0.5,0.12", "pop", 6, tam=.9, larg=.9)])],
  ["mina_neon", "mina_parede", "mina_casaco"], dica=T("Fotos em pé, de corpo inteiro.", "Vertical, full-body photos.", "Fotos verticales, de cuerpo entero."), capaT=12, alta=True)

m = musica("make-funk")
modelo("usando-estilizando", T("usando / estilizando", "wearing / styling", "usando / combinando"), ["moda"], m,
  [cena(6, tipo="video", textos=[t(T("usando", "wearing it", "usando"), "limpo", "0.5,0.5", tam=1.5)]), cena(10, "zoom_batida", tipo="video", textos=[t(T("estilizando", "styling it", "combinando"), "limpo", "0.5,0.5", fim=4, tam=1.5)])], ["mina_mochila", "mina_rosa"],
  dica=T("A mesma peça duas vezes: básica e depois produzida.", "Same piece twice: basic, then styled.", "La misma prenda dos veces."), capaT=2)

m = musica("bouncing")
modelo("antes-do-corte", T("espera o corte", "wait for it", "espera el corte"), ["moda", "negocio"], m,
  [cena(8, "zoom_in", filtro="desbotado", textos=[t(T("espera…", "wait…", "espera…"), "frase", "0.5,0.75")]), cena(1), cena(1), cena(1), cena(1), cena(6, "zoom_batida")], ["mina_dirigindo", "make", "unhas", "mina_topo", "mina_oculos", "make"], capaT=9,
  dica=T("Primeira mídia: antes. As outras: o resultado, de ângulos diferentes.", "First: before. Others: the result.", "Primero: antes. Después: el resultado."))

# ---------------------------------------------------------------- viagem
m = musica("good-vibes")
modelo("diario-de-viagem", T("3 dias em…", "3 days in…", "3 días en…"), ["viagem"], m,
  [cena(4, "zoom_in", textos=[t(T("3 dias em Positano", "3 days in Positano", "3 días en Positano"), "editorial", "0.5,0.46", tam=1.15, larg=.8)])] + [cena(3, textos=[t(T(*x), "limpo", "0.5,0.88", tam=.85, larg=.86)]) for x in [("dia 1: chegamos e já deu fome", "day 1: landed and hungry", "día 1: llegamos con hambre"), ("dia 1, 18h: valeu cada real", "day 1, 6pm: worth every cent", "día 1, 18h: valió la pena"), ("dia 2: não fizemos nada (perfeito)", "day 2: did nothing (perfect)", "día 2: no hicimos nada (perfecto)"), ("dia 3: ninguém quer ir embora", "day 3: nobody wants to leave", "día 3: nadie quiere irse")]],
  ["positano", "doces", "casal_mirante", "praia", "mina_mar"], capaT=2)

# ---------------------------------------------------------------- negócio
m = musica("fresh-fit")
modelo("aberto-hoje", T("estamos abertos", "we're open", "estamos abiertos"), ["negocio"], m,
  [cena(4, "zoom_in"), cena(4, "zoom_in"), cena(8, "zoom_in")], ["doces", "barista", "cafe"],
  [t(T("Café da Vila", "Village Coffee", "Café del Barrio"), "editorial", "0.5,0.14", tam=1.5, larg=.9), t(T("aberto hoje\naté as 20h", "open today\nuntil 8 pm", "abierto hoy\nhasta las 20h"), "limpo", "0.5,0.77", ini=1, fonte="inter", tam=1.35, larg=.9), t(T("chama no WhatsApp: (00) 00000-0000", "text us: (000) 000-0000", "escríbenos: (00) 00000-0000"), "limpo", "0.5,0.90", ini=4, tam=.72, larg=.9)], capaT=6)

m = musica("make-funk")
modelo("pedido-do-dia", T("pedido do dia", "today's order", "pedido del día"), ["negocio"], m,
  [cena(4, "zoom_in"), cena(4, "zoom_in"), col(12, "desfoque", [foto(1, .5, .5, .001, .001)], [t(T("PROMOÇÃO DE HOJE|hambúrguer da casa=R$ 24,90|batata grande=R$ 12,00|refri=R$ 6,00|separado sairia=R$ 42,90|COMBO=R$ 34,90", "TODAY'S DEAL|house burger=$ 9.90|large fries=$ 4.50|soda=$ 2.50|separately=$ 16.90|COMBO=$ 12.90", "PROMO DE HOY|hamburguesa=$ 9.90|papas grandes=$ 4.50|refresco=$ 2.50|por separado=$ 16.90|COMBO=$ 12.90"), "recibo", "0.5,0.46", "subir", larg=.84),
     t(T("só hoje, até acabar", "today only, while it lasts", "solo hoy, hasta agotar"), "limpo", "0.5,0.85", ini=8)])], ["doces", "cafe_cama", "burger"], capaT=18, alta=True)

m = musica("vintage")
modelo("cliente-falou", T("o que o cliente falou", "what a customer said", "lo que dijo un cliente"), ["negocio"], m,
  [cena(8, "zoom_in", textos=[t(T("nome do cliente|escreva aqui o que seu cliente falou de verdade", "customer name|type here what your customer really said", "nombre del cliente|escribe aquí lo que dijo tu cliente"), "comentario", "0.5,0.72", "pop", 1, larg=.88)]), cena(8, "zoom_in", textos=[t(T("obrigado por confiar no nosso trabalho", "thank you for trusting our work", "gracias por confiar en nuestro trabajo"), "limpo", "0.5,0.80", "fade", larg=.8)])], ["unhas", "barista"],
  dica=T("Use só depoimento real, com autorização do cliente.", "Only real reviews, with permission.", "Solo testimonios reales, con permiso."), capaT=4)

m = musica("bouncing")
modelo("como-e-feito", T("como é feito", "how it's made", "cómo se hace"), ["negocio", "dia-a-dia"], m,
  [cena(4, textos=[t(T("como a gente faz isso aqui", "how we make this", "cómo hacemos esto"), "frase", larg=.7)])] + [cena(4, textos=[t("%d" % i, "limpo", "0.12,0.10", fonte="inter", tam=1.4)]) for i in (1, 2, 3)] + [cena(6, "zoom_in", textos=[t(T("pronto.", "done.", "listo."), "frase", "0.5,0.80")])], ["bolo", "barista", "cafe", "doces", "cafe_cama"], capaT=2)

# ---------------------------------------------------------------- treino e pet
m = musica("legends")
modelo("ninguem-viu", T("ninguém viu", "nobody saw", "nadie lo vio"), ["treino", "frases"], m,
  [cena(8, "zoom_in", textos=[t(T("ninguém viu as 5 da manhã", "nobody saw the 5 am", "nadie vio las 5 am"), "limpo", "0.5,0.5", "fade", tam=1.1, larg=.8)]), cena(8, "zoom_in", textos=[t(T("ninguém viu os dias ruins", "nobody saw the bad days", "nadie vio los días malos"), "limpo", "0.5,0.5", "fade", tam=1.1, larg=.8)])] + [cena(1, "tremer") for _ in range(4)] + [cena(8, textos=[t(T("mas o resultado todo mundo vê", "but everyone sees the result", "pero el resultado lo ven todos"), "limpo", "0.5,0.78", tam=1.1, larg=.8)])],
  ["cara_jaqueta", "cara_bone", "corrida", "largada", "basquete", "cara_jaqueta", "cara_forte"], filtro="pb", capaT=5, alta=True)

m = musica("happy-ukulele")
modelo("cachorro-mandou", T("meu cachorro me mandou mensagem", "my dog texted me", "mi perro me escribió"), ["pet", "humor"], m,
  [cena(20, textos=[t(T("Thor|você saiu faz 4 minutos. sinto sua falta|agora", "Thor|you left 4 minutes ago. i miss you|now", "Thor|saliste hace 4 minutos. te extraño|ahora"), "notificacao", "0.5,0.13", "descer", 3, larg=.90), t(T("Thor|comi o sofá|agora", "Thor|i ate the couch|now", "Thor|me comí el sofá|ahora"), "notificacao", "0.5,0.26", "descer", 9, larg=.90)])], ["cao"], capaT=14, alta=True)

m = musica("happy-dance")
modelo("personalidades-pet", T("as 4 personalidades dele", "his 4 personalities", "sus 4 personalidades"), ["pet"], m,
  [cena(5, textos=[t(T(*x), "frase", "0.5,0.85", tam=.95, larg=.8)]) for x in [("8h: santo", "8 am: angel", "8h: santo"), ("12h: com fome (mentira)", "noon: starving (a lie)", "12h: con hambre (mentira)"), ("18h: possuído", "6 pm: possessed", "18h: poseído"), ("23h: bebê", "11 pm: baby", "23h: bebé")]], ["cao", "gato_bocejo", "cao_praia", "cao_soneca"], capaT=12)

# ---------------------------------------------------------------- virada
m = musica("happy-dance")
modelo("contagem-da-virada", T("contagem da virada", "new year countdown", "cuenta regresiva"), ["fim-de-ano"], m,
  [cena(2, textos=[t(str(n), "limpo", "0.5,0.5", "zoom", fonte="anton", tam=5.5)]) for n in (5, 4, 3, 2, 1)] + [cena(10, "zoom_in", "flash", textos=[t("{ano_que_vem}", "limpo", "0.5,0.47", "zoom", fonte="anton", tam=4), t(T("vem com calma", "go easy on us", "ven con calma"), "limpo", "0.5,0.62", ini=3, tam=1)])], ["amigos_rindo", "casal_estudio", "mina_topo", "show", "brinde", "estrelinhas"], capaT=13, alta=True)

m = musica("morning-coffee")
modelo("metas-2027", T("metas pra {ano_que_vem}", "goals for {ano_que_vem}", "metas para {ano_que_vem}"), ["fim-de-ano", "dia-a-dia"], m,
  [cena(16, "zoom_in", textos=[t(T("{ano_que_vem}|responder na hora|dormir antes da 1h|aprender a falar não|juntar dinheiro (sério)|viajar com quem eu amo", "{ano_que_vem}|reply on the same day|sleep before 1 am|learn to say no|save money (for real)|travel with people i love", "{ano_que_vem}|responder el mismo día|dormir antes de la 1|aprender a decir no|ahorrar (en serio)|viajar con los que amo"), "lista", "0.5,0.62", "subir", .5, larg=.84)])], ["mina_mochila"], capaT=11, alta=True)

m = musica("windows-down")
modelo("fica-em-2026", T("fica em {ano} / vem pra {ano_que_vem}", "staying in {ano} / coming to {ano_que_vem}", "se queda en {ano} / viene a {ano_que_vem}"), ["fim-de-ano"], m,
  [cena(4, filtro="pb", textos=[t(T("fica em {ano}:\n" + a, "staying in {ano}:\n" + b, "se queda en {ano}:\n" + c), "frase", "0.5,0.76", larg=.8)]) for a, b, c in [("gente que só aparece quando precisa", "people who only show up when they need something", "gente que solo aparece cuando necesita"), ("deixar pra amanhã", "leaving it for tomorrow", "dejarlo para mañana")]] +
  [cena(4, textos=[t(T("vem pra {ano_que_vem}:\n" + a, "coming to {ano_que_vem}:\n" + b, "viene a {ano_que_vem}:\n" + c), "frase", "0.5,0.76", larg=.8)]) for a, b, c in [("esse aqui", "this one", "este de aquí"), ("mais disso", "more of this", "más de esto")]], ["cidade_noite", "dormindo", "amigos_cafe", "amigas_ceu"], capaT=10)
