"""Parte do catálogo de modelos (veja gerar.py). Rodada de 21/12/2026: trends da semana de Natal e Réveillon."""
from base import *  # noqa: F401,F403
from base import MODELOS, T, tx, cena, campo, modelo, B  # noqa: F401

# ======================================================================== TRENDS DE 21/12/2026
modelo("so-com-olhar", T("Só com o olhar", "Eyes only", "Solo con la mirada", "Juste avec les yeux"),
       T("Desafio de atuação: três recados sem falar nada, só com os olhos.", "Acting challenge: three messages using only your eyes.", "Reto de actuación: tres mensajes solo con los ojos.", "Défi d'acteur : trois messages juste avec les yeux."),
       ["humor", "amigos", "relacionamento"], "lofi",
       [cena(4, "zoom_in", "corte", tipo="video", textos=[tx(T("desafio: só com o olhar 👀", "challenge: eyes only 👀", "reto: solo con la mirada 👀", "défi : juste avec les yeux 👀"), "caixa", "topo", "pop")]),
        cena(6, "zoom_rapido", "flash", tipo="video", textos=[tx("{olhar1}", "tiktok", "topo", "pop")]),
        cena(6, "zoom_rapido", "flash", tipo="video", textos=[tx("{olhar2}", "tiktok", "topo", "pop")]),
        cena(6, "zoom_rapido", "flash", tipo="video", textos=[tx("{olhar3}", "tiktok", "topo", "pop")])],
       ["#FFFFFF", "#101010", "#FFB800"], "nenhum", seed=131, novo=True,
       campos=[campo("olhar1", T("Olhar 1", "Look 1", "Mirada 1", "Regard 1"), T("me tira daqui", "get me out of here", "sácame de aquí", "sors-moi de là"), 40),
               campo("olhar2", T("Olhar 2", "Look 2", "Mirada 2", "Regard 2"), T("que gato 😳", "he's cute 😳", "qué guapo 😳", "il est mignon 😳"), 40),
               campo("olhar3", T("Olhar 3", "Look 3", "Mirada 3", "Regard 3"), T("que chato 🙄", "so annoying 🙄", "qué pesado 🙄", "trop relou 🙄"), 40)],
       dica=T("Grave bem de perto do rosto. Depois marque alguém para ver se ele entende.", "Film close to your face, then tag someone to see if they get it.", "Graba muy cerca de la cara.", "Filme de très près."))
MODELOS[-1]["trend"] = "olhar-desafio"

modelo("dezembro-disse", T("Dezembro chegou e disse...", "December really said...", "Diciembre llegó y dijo...", "Décembre a dit..."),
       T("O caos do fim de ano em cortes rápidos: festa, compra, trânsito, louça.", "Year-end chaos in fast cuts: parties, shopping, traffic, dishes.", "El caos de fin de año en cortes rápidos.", "Le chaos de fin d'année en coupes rapides."),
       ["fim-de-ano", "humor", "dia-a-dia"], "funk",
       [cena(4, "zoom_in", "corte", textos=[tx(T("dezembro chegou e disse:", "december really said:", "diciembre llegó y dijo:", "décembre a dit :"), "tiktok", "topo", "maquina")])] +
       [cena(2, mv, e, textos=[tx(t_, "caixa_cor", "meio_baixo", "pop", fundo="#D7263D")]) for mv, e, t_ in [
           ("zoom_batida", "flash", T("3 amigos secretos", "3 secret santas", "3 amigos invisibles", "3 pères Noël secrets")),
           ("tremer", "glitch", T("fila em todo lugar", "lines everywhere", "filas en todas partes", "la queue partout")),
           ("zoom_rapido", "flash", T("trânsito", "traffic", "tráfico", "les bouchons")),
           ("batida_zoom", "zoom", T("confraternização", "office party", "fiesta de la oficina", "pot de fin d'année")),
           ("tremer_forte", "flash", T("o dinheiro sumiu", "the money's gone", "el dinero voló", "l'argent a disparu"))]] +
       [cena(4, "zoom_out", "flash", enfeite="confete", textos=[tx(T("e eu amo 🎄", "and I love it 🎄", "y me encanta 🎄", "et j'adore 🎄"), "impacto", "centro", "zoom", tam=1.2)])],
       ["#D7263D", "#0E0E0E", "#FFFFFF"], "vibrante", seed=132, novo=True, alta=True)
MODELOS[-1]["trend"] = "dezembro-caos"

modelo("monte-o-presente", T("Monte o presente comigo", "Build the gift with me", "Arma el regalo conmigo", "Prépare le cadeau avec moi"),
       T("Cesta ou caixa de presente montada item por item, na batida.", "A gift basket or box packed item by item, on the beat.", "Cesta de regalo armada al ritmo.", "Panier cadeau rempli au rythme."),
       ["fim-de-ano", "marketing"], "pop",
       [cena(4, "zoom_in", "fade", textos=[tx(T("montando o presente de {para}", "packing a gift for {para}", "armando el regalo de {para}", "le cadeau de {para}"), "manuscrito", "topo", "fade", tam=1.1)])] +
       [cena(2, mv, "corte", textos=[tx(T("item %d" % i, "item %d" % i, "ítem %d" % i, "article %d" % i), "carimbo", "canto_baixo", "pop")]) for i, mv in enumerate(["zoom_batida", "pulso", "zoom_batida", "pulso", "zoom_batida", "pulso"], 1)] +
       [cena(6, "zoom_out", "brilho", enfeite="brilhos", textos=[tx(T("pronto! 🎁", "done! 🎁", "¡listo! 🎁", "prêt ! 🎁"), "titulo3d", "centro", "zoom", tam=1.3)])],
       ["#C9A227", "#1B1410", "#FFFFFF"], "quente", seed=133, novo=True,
       campos=[campo("para", T("Para quem", "For whom", "Para quién", "Pour qui"), T("minha mãe", "my mom", "mi mamá", "ma mère"), 24)],
       dica=T("Filme de cima, colocando um item por vez na caixa.", "Film from above, adding one item at a time.", "Graba desde arriba, un ítem por vez.", "Filme du dessus, un article à la fois."))
MODELOS[-1]["trend"] = "cesta-presente"

modelo("me-reconhece", T("Você me reconhece?", "Do you recognize me?", "¿Me reconoces?", "Tu me reconnais ?"),
       T("Glow-up: foto antiga, suspense e a virada de agora.", "Glow-up: old photo, suspense and today's reveal.", "Glow-up: foto antigua y el cambio de hoy.", "Glow-up : photo d'avant et la révélation."),
       ["moda-beleza", "fotos", "motivacao"], "emocional",
       [cena(6, "ken_burns", "fade", filtro="desbotado", quadro="polaroid", textos=[tx("{antes}", "manuscrito", "baixo", "fade", cor="#FFFFFF")]),
        cena(2, "tremer", "flash_preto", filtro="pb", textos=[tx(T("você me reconhece?", "do you recognize me?", "¿me reconoces?", "tu me reconnais ?"), "fino", "centro", "palavra")]),
        cena(8, "zoom_out", "brilho", enfeite="brilhos", textos=[tx("{agora}", "elegante", "meio_baixo", "fade", tam=1.2)])],
       ["#F2D7D9", "#121212", "#C9A227"], "sonho", seed=134, novo=True,
       campos=[campo("antes", T("Texto da foto antiga", "Old photo text", "Texto de la foto antigua", "Texte photo d'avant"), T("eu em 2019", "me in 2019", "yo en 2019", "moi en 2019"), 24),
               campo("agora", T("Texto de agora", "Now text", "Texto de ahora", "Texte de maintenant"), T("eu agora", "me now", "yo ahora", "moi maintenant"), 24)])
MODELOS[-1]["trend"] = "me-reconhece"

modelo("camera-girando", T("Câmera girando", "Spinning camera", "Cámara girando", "Caméra qui tourne"),
       T("Câmera lenta dando a volta em você no meio da rua, clima de clipe.", "Slow motion circling you in public, music-video vibe.", "Cámara lenta girando a tu alrededor.", "Ralenti qui tourne autour de toi."),
       ["dia-a-dia", "humor", "transicoes"], "emocional",
       [cena(4, "nenhum", "corte", tipo="video", textos=[tx("{situacao}", "tiktok", "topo", "nenhuma")]),
        cena(12, "giro3d", "fade", tipo="video", vel=0.5, quadro="cinema", filtro="cinema", grupo=1)],
       ["#FFFFFF", "#0B0B0B", "#8EC5FF"], "nenhum", seed=135, novo=True, alta=True,
       campos=[campo("situacao", T("A situação", "The situation", "La situación", "La situation"), T("eu no meio do caos de dezembro", "me in the middle of december chaos", "yo en el caos de diciembre", "moi dans le chaos de décembre"), 70)],
       dica=T("Peça para alguém andar em círculo com o celular enquanto você fica parado.", "Ask someone to walk in a circle around you with the phone.", "Pide que alguien camine en círculo con el móvil.", "Demande à quelqu'un de tourner autour de toi."))
MODELOS[-1]["cenas"][0]["grupo"] = 1
MODELOS[-1]["trend"] = "camera-girando"

modelo("obcecado", T("Ninguém perguntou, mas...", "Nobody asked, but...", "Nadie preguntó, pero...", "Personne n'a demandé, mais..."),
       T("Meme de quem fala sem parar de algo que só ele ama.", "Meme for talking nonstop about something only you love.", "Meme de hablar sin parar de algo que solo tú amas.", "Mème : parler sans arrêt de ce que toi seul aimes."),
       ["humor"], "lofi",
       [cena(6, "zoom_in", "corte", tipo="video", textos=[tx(T("eu falando de {assunto} pra quem nem perguntou", "me talking about {assunto} to people who didn't ask", "yo hablando de {assunto} a quien no preguntó", "moi parlant de {assunto} à ceux qui n'ont rien demandé"), "tiktok", "topo", "nenhuma", tam=0.95)]),
        cena(6, "zoom_rapido", "flash", tipo="video", grupo=1, textos=[tx(T("e tem mais", "and there's more", "y hay más", "et c'est pas fini"), "meme", "baixo", "batida")])],
       ["#FFFFFF", "#000000", "#FF5CA8"], "nenhum", seed=136, novo=True,
       campos=[campo("assunto", T("Seu assunto", "Your topic", "Tu tema", "Ton sujet"), T("meu signo", "my zodiac sign", "mi signo", "mon signe"), 40)])
MODELOS[-1]["cenas"][0]["grupo"] = 1
MODELOS[-1]["trend"] = "obcecado-entrevista"

modelo("som-da-minha-vida", T("Como minha vida soa", "How my life sounds", "Cómo suena mi vida", "Le son de ma vie"),
       T("Comprinhas de fim de ano mostradas uma por batida.", "Holiday purchases shown one per beat.", "Compras de fin de año una por golpe.", "Achats des fêtes un par temps."),
       ["fim-de-ano", "humor", "marketing"], "house",
       [cena(4, "zoom_in", "corte", textos=[tx(T("como minha vida soa quando eu saio de casa", "how my life sounds when I leave the house", "cómo suena mi vida cuando salgo de casa", "le son de ma vie quand je sors"), "tiktok", "topo", "maquina", tam=0.95)])] +
       [cena(2, mv, "flash", textos=[tx("💳", "impacto", "canto_baixo", "batida", tam=1.2)]) for mv in ["zoom_batida", "batida_zoom", "zoom_batida", "batida_zoom", "zoom_batida", "batida_zoom"]] +
       [cena(4, "tremer", "flash_preto", filtro="pb", textos=[tx(T("meu saldo: 🫠", "my balance: 🫠", "mi saldo: 🫠", "mon solde : 🫠"), "meme", "centro", "zoom")])],
       ["#2EE86B", "#0A0F0B", "#FFFFFF"], "vibrante", seed=137, novo=True,
       dica=T("Lojas: mostre um produto por batida e troque o final por uma oferta.", "Shops: one product per beat, end with an offer.", "Tiendas: un producto por golpe.", "Boutiques : un produit par temps."))
MODELOS[-1]["trend"] = "como-soa-minha-vida"

modelo("protagonista", T("Energia de protagonista", "Main character energy", "Energía de protagonista", "Énergie de personnage principal"),
       T("Um momento simples tratado como cena de filme.", "A simple moment treated like a movie scene.", "Un momento simple como escena de película.", "Un moment simple comme une scène de film."),
       ["dia-a-dia", "amigos"], "epica",
       [cena(4, "respirar", "fade", quadro="cinema", filtro="cinema", textos=[tx("{quem}", "espacado", "meio_baixo", "fade", tam=1.1)]),
        cena(8, "zoom_in", "flash", quadro="cinema", filtro="cinema", enfeite="vinheta_suave", grupo=1, vel=0.6, textos=[tx(T("senti a conexão", "felt the bond", "sentí la conexión", "j'ai senti le lien"), "serif", "baixo", "fade", ini=B("epica", 2))])],
       ["#E9C46A", "#0B0B0B", "#FFFFFF"], "cinema", seed=138, novo=True,
       campos=[campo("quem", T("Quem é o protagonista", "Who's the main character", "Quién es el protagonista", "Qui est le héros"), T("meu cachorro", "my dog", "mi perro", "mon chien"), 30)])
MODELOS[-1]["cenas"][0]["grupo"] = 1
MODELOS[-1]["trend"] = "protagonista"

modelo("arvore-em-cortes", T("Árvore em 10 segundos", "Tree in 10 seconds", "Árbol en 10 segundos", "Sapin en 10 secondes"),
       T("A montagem da árvore de Natal em cortes rápidos até acender.", "Decorating the Christmas tree in fast cuts until it lights up.", "Armar el árbol en cortes rápidos.", "Décorer le sapin en coupes rapides."),
       ["fim-de-ano", "dia-a-dia"], "pop",
       [cena(4, "zoom_in", "corte", textos=[tx(T("montando a árvore em cima da hora", "last-minute tree decorating", "armando el árbol a última hora", "le sapin à la dernière minute"), "caixa", "topo", "maquina")])] +
       [cena(1, mv, "corte") for mv in ["zoom_batida", "pulso", "zoom_batida", "pulso", "zoom_batida", "pulso", "zoom_batida", "pulso"]] +
       [cena(8, "zoom_out", "brilho", enfeite="brilhos", filtro="dourado", textos=[tx(T("feliz Natal ✨", "merry Christmas ✨", "feliz Navidad ✨", "joyeux Noël ✨"), "elegante", "meio_baixo", "fade", tam=1.2)])],
       ["#C9A227", "#0F1A12", "#D7263D"], "quente", seed=139, novo=True, alta=True,
       dica=T("Deixe o celular parado no mesmo lugar e grave um pedacinho a cada enfeite.", "Keep the phone still and film a bit after each ornament.", "Deja el móvil fijo y graba un poco tras cada adorno.", "Garde le téléphone fixe et filme après chaque décoration."))
MODELOS[-1]["trend"] = "arvore-rapida"

modelo("contagem-reveillon", T("Contagem da virada", "New Year countdown", "Cuenta atrás de Año Nuevo", "Compte à rebours du Nouvel An"),
       T("Contagem de 5 a 1 na batida e explosão de confete na virada.", "5 to 1 on the beat and a confetti burst at midnight.", "Del 5 al 1 al ritmo y confeti a medianoche.", "De 5 à 1 sur le beat et confettis à minuit."),
       ["fim-de-ano", "amigos"], "house",
       [cena(2, "zoom_batida", "flash", textos=[tx(n_, "impacto", "centro", "batida", tam=2.2, cor="#FFD400")]) for n_ in ["5", "4", "3", "2", "1"]] +
       [cena(8, "zoom_out", "flash", enfeite="confete", filtro="dourado", textos=[tx(T("feliz {ano_que_vem}!", "happy {ano_que_vem}!", "¡feliz {ano_que_vem}!", "bonne année {ano_que_vem} !"), "titulo3d", "centro", "zoom", tam=1.4)]),
        cena(4, "ken_burns", "fade", enfeite="brilhos", textos=[tx("{recado}", "manuscrito", "meio_baixo", "fade")])],
       ["#FFD400", "#0A0A12", "#FFFFFF"], "dourado", seed=140, novo=True,
       campos=[campo("recado", T("Recado", "Message", "Mensaje", "Message"), T("que venha o melhor ano", "here's to the best year", "que venga el mejor año", "place à la meilleure année"), 50)])
