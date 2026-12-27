"""Modelos da rodada de 27/12/2026 (pesquisa da semana de 20 a 27/12). Frases e montagens próprias, no formato das trends."""
from base import *  # noqa: F401,F403

# transição da virada: mesmo lugar, mesmo gesto, corte seco no look da festa
m = musica("night-life")
modelo("eu-dia-31", T("eu dia 31 de manhã / à noite", "me on the 31st: morning / night", "yo el 31: mañana / noche"), ["fim-de-ano", "moda", "humor"], m,
  [cena(8, textos=[t(T("eu às 10h do dia 31", "me at 10 am on the 31st", "yo a las 10 am del 31"), "frase", "0.5,0.80", larg=.8)]),
   cena(10, "zoom_in", textos=[t(T("eu às 23h59", "me at 11:59 pm", "yo a las 23:59"), "frase", "0.5,0.84", larg=.8)])],
  ["dormindo", "mina_topo"], capaT=10, alta=True,
  dica=T("Grave as duas partes no mesmo lugar: a primeira termina com a mão na câmera e a segunda começa tirando a mão.", "Film both parts in the same spot: end the first with your hand on the lens, start the second pulling it away.", "Graba las dos partes en el mismo lugar: termina con la mano en la cámara y empieza quitándola."))

# "você conheceu a de segunda a sexta"
m = musica("make-funk")
modelo("de-segunda-a-sexta", T("de segunda a sexta / de sábado", "monday to friday / saturday", "de lunes a viernes / sábado"), ["humor", "moda"], m,
  [cena(8, textos=[t(T("você conheceu a fernanda\nde segunda a sexta", "you met fernanda\nmonday to friday", "conociste a fernanda\nde lunes a viernes"), "frase", "0.5,0.80", larg=.84)]),
   cena(10, textos=[t(T("mas se apaixonou\npela nanda de sábado", "but you fell for\nsaturday nanda", "pero te enamoraste\nde nanda del sábado"), "frase", "0.5,0.80", larg=.84)])],
  ["mina_dirigindo", "mina_rosa"], capaT=12,
  dica=T("Troque pelos seus nomes: o seu nome de crachá e o apelido do fim de semana. Primeiro você do dia a dia, depois arrumado.", "Use your own names: the work one and the weekend nickname. Everyday you first, then dressed up.", "Usa tus nombres: el del trabajo y el apodo del finde. Primero tú normal, después arreglado."),
  som=("você conheceu a… mas gosta da…", "tu conociste a sofia pero te gusta estrella"))

# "hoje ele faz o desencanado, mas teve uma época"
m = musica("street-names")
modelo("teve-uma-epoca", T("ele hoje / ele em 2014", "him now / him in 2014", "él hoy / él en 2014"), ["humor", "amigos"], m,
  [cena(6, "zoom_in", textos=[t(T("ele hoje: o misterioso da família", "him now: the mysterious one in the family", "él hoy: el misterioso de la familia"), "frase", "0.5,0.82", larg=.8)]),
   cena(8, filtro="desbotado", textos=[t(T("ele em 2014:", "him in 2014:", "él en 2014:"), "frase", "0.5,0.84")])],
  ["cara_jaqueta", "cara_sorriso"], capaT=8,
  dica=T("Primeiro um vídeo da pessoa fazendo pose de séria agora. Depois a foto mais antiga e engraçada que você tiver dela.", "First a clip of them acting cool now. Then the oldest, funniest photo you have of them.", "Primero un video de la persona haciéndose la seria. Después la foto más vieja y graciosa que tengas."),
  som=("Famous (I'm the One)", "nonchalant but there was a time"))

# slideshow: uma palavra por foto, na batida
m = musica("groovin")
pal = [("sol", "sun", "sol"), ("mar", "sea", "mar"), ("amigos", "friends", "amigos"), ("pôr do sol", "sunset", "atardecer"), ("risada", "laughs", "risas"), ("repete.", "again.", "otra vez.")]
modelo("uma-palavra", T("uma palavra por foto", "one word per photo", "una palabra por foto"), ["fotos", "viagem", "amigos"], m,
  [cena(4 if i < 5 else 8, textos=[t(T(*p), "limpo", "0.5,0.80", fonte="inter", tam=2.4, larg=.9)]) for i, p in enumerate(pal)],
  ["praia", "mina_mar", "amigas_ceu", "por_do_sol", "amigos_rindo", "kombi"], capaT=6,
  dica=T("Uma foto para cada palavra. Troque as palavras pelas do seu verão, da viagem ou do seu ano.", "One photo per word. Swap in words from your summer, trip or year.", "Una foto por palabra. Cambia las palabras por las de tu verano o viaje."),
  som=("Blame It on the Boogie", "sunshine moonlight good times boogie slideshow"))

# dois tipos de pessoa
m = musica("bouncing")
modelo("dois-tipos-ferias", T("dois tipos de pessoa nas férias", "two types of people on vacation", "dos tipos de personas en vacaciones"), ["humor", "viagem"], m,
  [col(16, "#000000", [foto(1, .5, .2485, 1, .497), foto(2, .5, .7515, 1, .497, 6)],
    [t(T("a que acorda às 6h pra aproveitar o dia", "the one up at 6 am to make the most of it", "la que se levanta a las 6 para aprovechar"), "frase", "0.5,0.43", tam=.8, larg=.9),
     t(T("a que acorda às 14h e chama isso de aproveitar", "the one up at 2 pm calling that making the most of it", "la que se levanta a las 14 y lo llama aprovechar"), "frase", "0.5,0.93", ini=6, tam=.8, larg=.9)])],
  ["corrida", "dormindo"], capaT=12)
