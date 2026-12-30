"""Modelos da rodada de 30/12/2026: a virada para janeiro de 2027 e os que servem para qualquer idade (família, fé, receita, saudade).
Pesquisa em páginas públicas (Virlo, Later, New Engen, TikTok Next 2027). Frases e montagens próprias, no formato das trends."""
from base import *  # noqa: F401,F403

# "2026: obrigado por cada lição / 2027: tô pronto" (a volta por cima)
m = musica("never-giving-up")
modelo("obrigado-2026", T("obrigado, {ano} / tô pronto, {ano_que_vem}", "thank you, {ano} / i'm ready, {ano_que_vem}", "gracias, {ano} / estoy listo, {ano_que_vem}"), ["fim-de-ano", "treino", "frases"], m,
  [cena(8, "zoom_in", filtro="pb", textos=[t(T("{ano}: obrigado\npor cada lição", "{ano}: thank you\nfor every lesson", "{ano}: gracias\npor cada lección"), "frase", "0.5,0.78", larg=.86)]),
   cena(10, "zoom_out", "flash", textos=[t(T("{ano_que_vem}:\nagora eu tô pronto", "{ano_que_vem}:\ni am ready now", "{ano_que_vem}:\nahora sí estoy listo"), "frase", "0.5,0.78", larg=.86)])],
  ["cara_bone", "cara_forte"], capaT=11, alta=True,
  dica=T("Dois vídeos no mesmo lugar: no primeiro você cansado, com pouca luz; no segundo, arrumado e olhando firme.", "Two clips in the same spot: first tired and dim, then dressed up and looking straight at the lens.", "Dos videos en el mismo lugar: primero cansado y con poca luz; después arreglado y mirando firme."),
  som=("2027, I am ready", "2027 i am ready"))

# "define aura"
m = musica("tunez")
modelo("defina-aura", T("defina aura:", "define aura:", "define aura:"), ["humor", "pet", "amigos"], m,
  [cena(4, textos=[t(T("defina \"aura\":", "define \"aura\":", "define \"aura\":"), "frase", "0.5,0.50", tam=1.15)]), cena(14, "zoom_in", "flash_preto")],
  ["cafe", "cao"], capaT=6, alta=True,
  dica=T("A primeira cena é qualquer coisa parada. A segunda é quem tem presença: o cachorro, o pai, o amigo chegando.", "First clip: anything still. Second: whoever has it, your dog, your dad, a friend walking in.", "Primero algo quieto. Después quien la tiene: el perro, tu papá, un amigo llegando."),
  som=("Define aura", "define aura"))

# "some people call me… but you can call me…"
m = musica("downtown-boogie")
modelo("pode-me-chamar", T("uns me chamam de…", "some people call me…", "unos me llaman…"), ["negocio", "humor"], m,
  [cena(8, textos=[t(T("uns me chamam\nde Rose", "some people\ncall me Rose", "unos me llaman\nRosa"), "frase", "0.5,0.80", larg=.84)]),
   cena(8, textos=[t(T("outros me chamam\nde mãe", "some people\ncall me mom", "otros me llaman\nmamá"), "frase", "0.5,0.80", larg=.84)]),
   cena(14, "zoom_in", textos=[t(T("mas pode me chamar\nde quem faz\no seu bolo", "but you can call me\nthe one who bakes\nyour cake", "pero puedes llamarme\nla que hace\ntu pastel"), "frase", "0.5,0.80", larg=.9)])],
  ["cafe_cama", "amigos_mesa", "bolo"], capaT=18, alta=True,
  dica=T("Troque pelos seus nomes e, no fim, pelo que você faz: quem corta o seu cabelo, quem conserta o seu carro.", "Use your own names and end with what you do: the one who cuts your hair, fixes your car.", "Pon tus nombres y al final lo que haces: quien te corta el pelo, quien arregla tu auto."),
  som=("Some people call me…", "some people call me but you can call me"))

# "had a bad day, maybe i should go for a walk"
m = musica("mellow-cafe-vibe")
modelo("vou-dar-uma-volta", T("dia ruim? vou dar uma volta", "bad day? going for a walk", "¿mal día? voy a dar una vuelta"), ["dia-a-dia", "negocio", "viagem"], m,
  [cena(6, filtro="frio", textos=[t(T("tive um dia ruim.\nvou dar uma volta", "had a bad day.\nmaybe i'll go for a walk", "tuve un mal día.\ncreo que voy a dar una vuelta"), "frase", "0.5,0.50", larg=.84)])] +
  [cena(3, "zoom_in", textos=([t(T("melhorou.", "all better.", "ya pasó."), "frase", "0.5,0.80")] if i == 4 else [])) for i in range(5)],
  ["dormindo", "cafe", "doces", "por_do_sol", "cao", "mina_mar"], capaT=8,
  dica=T("Comece com você desanimado e depois mostre o que alegra: a praça, a padaria, a sua loja.", "Start with you feeling low, then show what cheers you up: the park, the bakery, your shop.", "Empieza desanimado y después muestra lo que alegra: la plaza, la panadería, tu tienda."),
  som=("Love Me Not", "had a bad day maybe i should go for a walk"))

# promessas de ano novo sem cobrança
m = musica("funkeriffic")
modelo("promessas-sinceras", T("promessas sinceras pra {ano_que_vem}", "honest resolutions for {ano_que_vem}", "propósitos sinceros para {ano_que_vem}"), ["fim-de-ano", "humor", "frases"], m,
  [cena(24, "zoom_in", filtro="desbotado", textos=[t(T("em {ano_que_vem} eu prometo:|beber água (café conta)|responder no mesmo mês|academia: passar na frente|juntar dinheiro até sexta|dormir cedo no domingo",
     "in {ano_que_vem} i promise to:|drink water (coffee counts)|answer texts the same month|gym: walk past it|save money until friday|sleep early on sundays",
     "en {ano_que_vem} prometo:|tomar agua (el café cuenta)|responder el mismo mes|gimnasio: pasar por enfrente|ahorrar hasta el viernes|dormir temprano el domingo"), "lista", "0.5,0.5", "palavra", 1, larg=.84)])],
  ["cafe_cama"], capaT=22, alta=True,
  dica=T("Troque pelas suas. Quanto mais verdade, mais gente se identifica.", "Swap in yours. The truer, the more people relate.", "Cambia por los tuyos. Cuanto más verdad, mejor."))

# janeiro: as primeiras vezes do ano
m = musica("day-trips")
pri = [("o primeiro café", "the first coffee", "el primer café"), ("o primeiro abraço", "the first hug", "el primer abrazo"), ("o primeiro almoço\nde domingo", "the first sunday lunch", "el primer almuerzo de domingo"), ("a primeira risada até chorar", "the first laugh till we cried", "la primera risa hasta llorar"), ("o primeiro pôr do sol", "the first sunset", "el primer atardecer")]
modelo("primeiras-vezes", T("as primeiras vezes de {ano_que_vem}", "the firsts of {ano_que_vem}", "las primeras veces de {ano_que_vem}"), ["fim-de-ano", "dia-a-dia", "fotos"], m,
  [cena(4, "zoom_in", textos=[t(T("as primeiras vezes\nde {ano_que_vem}", "the firsts\nof {ano_que_vem}", "las primeras veces\nde {ano_que_vem}"), "frase", "0.5,0.5", tam=1.2)])] +
  [cena(4, textos=[t(T(*x), "limpo", "0.5,0.84", larg=.86)]) for x in pri],
  ["praia", "cafe", "abraco", "amigos_mesa", "amigos_rindo", "por_do_sol"], capaT=6,
  dica=T("Grave coisas simples dos primeiros dias de janeiro. É o vídeo mais gostoso de rever em dezembro.", "Film simple things in the first days of January. It's the one you'll love to rewatch in December.", "Graba cosas simples de los primeros días de enero. Te va a encantar verlo en diciembre."))

# série: o TikTok aposta em histórias que continuam
m = musica("elevate-inspirate")
modelo("dia-1-de-30", T("dia 1 de 30", "day 1 of 30", "día 1 de 30"), ["treino", "negocio", "dia-a-dia"], m,
  [cena(5, "zoom_rapido", textos=[t(T("DIA 1 DE 30", "DAY 1 OF 30", "DÍA 1 DE 30"), "limpo", "0.5,0.20", "pop", fonte="anton", tam=2.0), t(T("fazendo isso\naté dar certo", "doing this\nuntil it works", "haciendo esto\nhasta que funcione"), "frase", "0.5,0.80", ini=1.5, larg=.8)])] +
  [cena(3) for _ in range(4)] +
  [cena(6, "zoom_in", textos=[t(T("amanhã tem o dia 2", "day 2 is tomorrow", "mañana viene el día 2"), "frase", "0.5,0.80")])],
  ["cara_jaqueta", "corrida", "cafe", "mina_dirigindo", "por_do_sol", "cara_sorriso"], capaT=4, alta=True,
  dica=T("Use o mesmo modelo todo dia e só troque o número. Quem viu o dia 1 volta para ver o 2.", "Use this template daily and just change the number. Whoever saw day 1 comes back for day 2.", "Usa el mismo modelo cada día y cambia el número. Quien vio el día 1 vuelve por el 2."))

# ---------------------------------------------------------------- para qualquer idade
# foto antiga e foto de hoje, na mesa
m = musica("nostalgic-piano")
modelo("foto-antiga", T("a foto antiga e a de hoje", "the old photo and today's", "la foto vieja y la de hoy"), ["fotos", "casal", "aniversario"], m,
  [col(10, "papel", [foto(1, .5, .44, .74, .44, rot=-3, borda=.026, base=.075, sombra=True, anim="cair")], [t(T("1987", "1987", "1987"), "chapado", "0.5,0.735", "fade", 3, fonte="caveat", cor="#3A332B", tam=1.5)]),
   col(14, "papel", [foto(2, .5, .44, .74, .44, rot=2, borda=.026, base=.075, sombra=True, anim="cair")], [t(T("e a gente continua aqui", "and here we still are", "y aquí seguimos"), "chapado", "0.5,0.735", "palavra", 4, fonte="caveat", cor="#3A332B", tam=1.25, larg=.9)])],
  ["casal_estudio", "casal_abraco"], filtro="desbotado", capaT=8, alta=True,
  dica=T("Tire uma foto da foto do álbum, com a luz da janela. Depois tente repetir a mesma pose hoje.", "Take a picture of the album photo by a window. Then try the same pose today.", "Toma una foto de la foto del álbum junto a la ventana. Después repite la pose hoy."))

# os anos juntos
m = musica("romantic-inspiration")
modelo("anos-juntos", T("nossos anos juntos", "our years together", "nuestros años juntos"), ["casal", "aniversario"], m,
  [cena(4, "zoom_in", textos=[t(a, "editorial", "0.5,0.84", "fade", tam=1.5)]) for a in ("1994", "2003", "2015")] +
  [cena(12, "zoom_out", "fade", textos=[t(T("e eu escolheria você\nde novo", "and i'd choose you\nall over again", "y te elegiría\notra vez"), "frase", "0.5,0.80", larg=.86, ini=2)])],
  ["casal_estudio", "casal_mirante", "abraco", "casal_abraco"], capaT=2,
  dica=T("Uma foto de cada época do casal, da mais antiga para a de agora. Troque os anos.", "One photo from each era, oldest to newest. Change the years.", "Una foto de cada época, de la más vieja a la actual. Cambia los años."))

# receita de família
m = musica("sunny-afternoon")
passos = [("1. separe tudo antes", "1. get everything ready", "1. separa todo antes"), ("2. o segredo\né a manteiga", "2. the secret is the butter", "2. el secreto es la mantequilla"), ("3. forno médio,\nsem pressa", "3. medium oven, no rush", "3. horno medio, sin prisa")]
modelo("receita-da-vo", T("receita da minha avó", "my grandma's recipe", "la receta de mi abuela"), ["dia-a-dia", "negocio"], m,
  [cena(6, "zoom_in", textos=[t(T("a receita que\na minha avó\nnunca escreveu", "the recipe my grandma\nnever wrote down", "la receta que mi abuela\nnunca escribió"), "frase", "0.5,0.22", larg=.88)])] +
  [cena(6, textos=[t(T(*x), "frase", "0.5,0.82", larg=.88)]) for x in passos] +
  [cena(8, "zoom_in", textos=[t(T("igualzinho o dela", "just like hers", "igualito al de ella"), "frase", "0.5,0.82")])],
  ["bolo", "cafe", "doces", "barista", "amigos_mesa"], capaT=3,
  dica=T("Grave só as mãos fazendo, bem de perto. Escreva em cada cena o que é daquele passo.", "Film just the hands, up close. Write the step on each clip.", "Graba solo las manos, de cerca. Escribe en cada escena ese paso."))

# minha mãe com as minhas roupas
m = musica("jams")
modelo("mae-com-minhas-roupas", T("minha mãe com o meu estilo", "my mom in my style", "mi mamá con mi estilo"), ["moda", "humor", "amigos"], m,
  [cena(7, textos=[t(T("a minha mãe\ndo jeito dela", "my mom in her own style", "mi mamá a su manera"), "frase", "0.5,0.82", larg=.84)]),
   cena(3, "zoom_rapido", "flash"), cena(3, "zoom_rapido", "flash"),
   cena(9, "zoom_in", "flash", textos=[t(T("a minha mãe\ncom as minhas roupas", "my mom in my clothes", "mi mamá con mi ropa"), "frase", "0.5,0.82", larg=.88)])],
  ["mina_casaco", "mina_rosa", "mina_oculos", "mina_topo"], capaT=2,
  dica=T("Vale para pai, avó, sogra. Peça para a pessoa entrar séria e soltar a pose no corte.", "Works for dads, grandmas, in-laws. Have them walk in serious and strike the pose on the cut.", "Sirve para papá, abuela, suegra. Que entre seria y haga la pose en el corte."))

# mensagem de bom dia
m = musica("hopeful")
modelo("bom-dia", T("bom dia pra quem precisa", "good morning to whoever needs it", "buenos días a quien lo necesita"), ["frases", "dia-a-dia"], m,
  [cena(20, "zoom_in", textos=[t(T("bom dia!", "good morning!", "¡buenos días!"), "editorial", "0.5,0.24", "fade", tam=1.7),
     t(T("que hoje seja leve,\nque a notícia seja boa\ne que não falte café", "may today be light,\nmay the news be good\nand may there be coffee", "que hoy sea liviano,\nque la noticia sea buena\ny que no falte café"), "frase", "0.5,0.74", ini=3, larg=.88)])],
  ["cafe"], capaT=8,
  dica=T("Grave a sua janela, o seu café ou a sua planta por 10 segundos. Troque a frase pela sua.", "Film your window, coffee or plants for 10 seconds. Write your own line.", "Graba tu ventana, tu café o tu planta 10 segundos. Escribe tu frase."))

# ser avó, ser avô
m = musica("ukulele-song")
modelo("ser-avo-e", T("ser avó é isso aqui", "this is being a grandma", "ser abuela es esto"), ["fotos", "aniversario", "frases"], m,
  [cena(5, "zoom_in", textos=[t(T("me perguntaram\ncomo é ser avó", "they asked me\nwhat being a grandma is like", "me preguntaron\ncómo es ser abuela"), "frase", "0.5,0.5", larg=.86)])] +
  [cena(3, "zoom_in") for _ in range(5)] +
  [cena(7, "zoom_out", textos=[t(T("é amar duas vezes", "it's loving twice", "es amar dos veces"), "editorial", "0.5,0.82", "fade", 1, tam=1.2)])],
  ["por_do_sol", "bolo", "amigos_rindo", "praia", "abraco", "amigos_mesa", "amigos_trio"], capaT=2,
  dica=T("Comece com uma foto sua e depois ponha as dos netos. Serve para mãe, pai, tia e madrinha: é só trocar a palavra.", "Start with your photo, then the grandkids. Works for mom, dad, aunt: just change the word.", "Empieza con tu foto y después los nietos. Sirve para mamá, papá, tía: cambia la palabra."))

# ---------------------------------------------------------------- negócio
m = musica("gotta-keep-on-movin")
modelo("embalando-pedido", T("embalando o pedido da Ana", "packing Ana's order", "empacando el pedido de Ana"), ["negocio"], m,
  [cena(6, "zoom_in", textos=[t(T("vem embalar o pedido\nda Ana comigo", "pack Ana's order\nwith me", "ven a empacar el pedido\nde Ana conmigo"), "frase", "0.5,0.22", larg=.88)])] +
  [cena(4) for _ in range(4)] +
  [cena(8, "zoom_in", textos=[t(T("obrigada, Ana!\no próximo\npode ser o seu", "thank you, Ana!\nyours could be next", "¡gracias, Ana!\nel próximo\npuede ser el tuyo"), "frase", "0.5,0.80", larg=.9)])],
  ["doces", "bolo", "unhas", "cafe", "barista", "amigos_cafe"], capaT=3,
  dica=T("Grave de cima, só as mãos e a embalagem. Peça para a cliente deixar você usar o nome dela.", "Film from above, just hands and packaging. Ask the customer before using their name.", "Graba desde arriba, solo manos y empaque. Pide permiso para usar el nombre."))

m = musica("groovin")
modelo("o-que-voce-ve", T("o que você vê / o que eu faço", "what you see / what i do", "lo que ves / lo que hago"), ["negocio", "humor"], m,
  [col(18, "#000000", [foto(1, .5, .2485, 1, .497), foto(2, .5, .7515, 1, .497, 5, anim="fade")],
    [t(T("o que você vê", "what you see", "lo que ves"), "frase", "0.5,0.43", tam=.9), t(T("o que rolou às 5 da manhã", "what happened at 5 am", "lo que pasó a las 5 de la mañana"), "frase", "0.5,0.93", ini=5, tam=.8, larg=.94)])],
  ["bolo", "barista"], capaT=12,
  dica=T("Em cima o resultado pronto, embaixo o trabalho que deu. É o bastidor que faz o cliente dar valor.", "Finished result on top, the work behind it below. Behind the scenes is what makes people value it.", "Arriba el resultado, abajo el trabajo que dio. El detrás de escena es lo que le da valor."))
