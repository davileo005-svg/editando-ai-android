"""Parte do catálogo de modelos (veja gerar.py)."""
from base import *  # noqa: F401,F403
from base import MODELOS, T, tx, cena, campo, modelo, B  # noqa: F401

# ======================================================================== FIM DE ANO
modelo("retrospectiva", T("Retrospectiva {ano}", "{ano} recap", "Resumen {ano}", "Rétrospective {ano}"),
       T("10 momentos do seu ano, um em cada batida.", "10 moments of your year, one per beat.", "10 momentos de tu año, uno por golpe.", "10 moments de ton année, un par temps."),
       ["fim-de-ano", "fotos"], "house",
       [cena(4, "zoom_out", "flash", textos=[tx(T("RETROSPECTIVA", "RECAP", "RESUMEN", "RÉTROSPECTIVE"), "titulo3d", "topo_meio", "zoom", fundo="#FFD400"),
                                              tx("{ano}", "impacto", "centro", "pop", ini=0.5, tam=1.6, cor="#FFD400")])] +
       [cena(2, m, e) for m, e in [("zoom_batida", "flash"), ("tremer", "zoom"), ("zoom_batida", "flash"), ("giro3d", "corte"), ("pulso", "flash"),
                                   ("deslizar_esq", "zoom"), ("zoom_batida", "flash"), ("tremer", "giro")]] +
       [cena(6, "zoom_in", "flash", quadro="confete", textos=[tx(T("Que venha {ano_que_vem} ✨", "Bring on {ano_que_vem} ✨", "Que venga {ano_que_vem} ✨", "Vivement {ano_que_vem} ✨"), "caixa", "meio_baixo", "pop", ini=0.2)])],
       ["#FFD400", "#14112A", "#FF4F8B"], "vibrante", seed=11, alta=True, novo=True,
       dica=T("Coloque as fotos em ordem do começo ao fim do ano.", "Put your photos in order from start to end of the year.", "Ordena las fotos del inicio al final del año.", "Mets tes photos dans l'ordre de l'année."))

modelo("obrigado-ano", T("Obrigado, {ano}", "Thank you, {ano}", "Gracias, {ano}", "Merci, {ano}"),
       T("Frases de gratidão com clima de filme.", "Grateful lines with a movie feel.", "Frases de gratitud con aire de película.", "Des mots de gratitude, ambiance cinéma."),
       ["fim-de-ano", "fe"], "emocional",
       [cena(4, "ken_burns", "fade", quadro="granulado", textos=[tx(T("obrigado, {ano}", "thank you, {ano}", "gracias, {ano}", "merci, {ano}"), "manuscrito", "centro", "fade", tam=1.3)]),
        cena(4, "zoom_in", "fade", quadro="granulado", textos=[tx(T("por cada risada", "for every laugh", "por cada risa", "pour chaque rire"), "manuscrito", "meio_baixo", "maquina")]),
        cena(4, "deslizar_dir", "fade", quadro="granulado", textos=[tx(T("pelos dias difíceis que me ensinaram", "for the hard days that taught me", "por los días difíciles que me enseñaron", "pour les jours durs qui m'ont appris"), "manuscrito", "meio_baixo", "maquina")]),
        cena(4, "ken_burns", "fade", quadro="granulado", textos=[tx(T("pelas pessoas que ficaram", "for the people who stayed", "por la gente que se quedó", "pour ceux qui sont restés"), "manuscrito", "meio_baixo", "maquina")]),
        cena(4, "zoom_out", "fade", quadro="granulado", textos=[tx(T("e pelos sonhos que começaram", "and for the dreams that began", "y por los sueños que empezaron", "et pour les rêves qui ont commencé"), "manuscrito", "meio_baixo", "maquina")]),
        cena(6, "zoom_in", "brilho", quadro="brilhos", textos=[tx(T("{ano_que_vem}, estou pronto(a)", "{ano_que_vem}, I'm ready", "{ano_que_vem}, estoy listo(a)", "{ano_que_vem}, je suis prêt(e)"), "manuscrito", "centro", "fade", tam=1.2)])],
       ["#F2C14E", "#1B1B1F", "#F7EFD8"], "desbotado", seed=5, alta=True, novo=True)

modelo("natal-familia", T("Natal em família", "Family Christmas", "Navidad en familia", "Noël en famille"),
       T("Fotos de polaroid com neve caindo.", "Polaroid photos with falling snow.", "Fotos polaroid con nieve.", "Photos polaroid sous la neige."),
       ["fim-de-ano", "fotos"], "pop",
       [cena(4, "zoom_in", "flash", "nenhum", "polaroid", [tx(T("Feliz Natal 🎄", "Merry Christmas 🎄", "Feliz Navidad 🎄", "Joyeux Noël 🎄"), "titulo3d", "topo", "pop", fundo="#D7263D")])] +
       [cena(4, mv, "zoom", "nenhum", "polaroid") for mv in ["balanco", "flutuar", "balanco", "flutuar"]] +
       [cena(6, "zoom_in", "flash", "nenhum", "polaroid", [tx(T("com amor, {nome}", "with love, {nome}", "con amor, {nome}", "avec amour, {nome}"), "manuscrito", "baixo", "fade", ini=0.4, cor="#FFFFFF")])],
       ["#D7263D", "#0F3D2E", "#F4D35E"], "quente", camadas=[], seed=3, alta=True,
       campos=[campo("nome", T("Assinatura", "Signature", "Firma", "Signature"), T("família Silva", "the Smiths", "familia García", "famille Martin"))])
for c in MODELOS[-1]["cenas"]:
    c["quadro"] = "polaroid"
    c["enfeite"] = "neve"

modelo("contagem", T("Contagem regressiva", "Countdown", "Cuenta regresiva", "Compte à rebours"),
       T("5, 4, 3, 2, 1... Feliz Ano Novo!", "5, 4, 3, 2, 1... Happy New Year!", "5, 4, 3, 2, 1... ¡Feliz Año Nuevo!", "5, 4, 3, 2, 1... Bonne année !"),
       ["fim-de-ano"], "epica",
       [cena(2, "zoom_batida", "flash", textos=[tx(n, "impacto", "centro", "zoom", tam=3.0)]) for n in ["5", "4", "3", "2", "1"]] +
       [cena(8, "zoom_in", "flash", quadro="confete", textos=[tx(T("FELIZ {ano_que_vem}!", "HAPPY {ano_que_vem}!", "¡FELIZ {ano_que_vem}!", "BONNE ANNÉE {ano_que_vem} !"), "titulo3d", "centro", "pop", fundo="#FFD400", tam=1.1)])],
       ["#FFD400", "#0B0A1F", "#7B5CFF"], "contraste", seed=9, alta=True, novo=True)

modelo("metas", T("Metas para {ano_que_vem}", "Goals for {ano_que_vem}", "Metas para {ano_que_vem}", "Objectifs {ano_que_vem}"),
       T("Sua lista de metas, uma por cena.", "Your goals list, one per scene.", "Tu lista de metas, una por escena.", "Ta liste d'objectifs, un par scène."),
       ["fim-de-ano", "motivacao"], "lofi",
       [cena(4, "ken_burns", "fade", textos=[tx(T("metas para {ano_que_vem}", "goals for {ano_que_vem}", "metas para {ano_que_vem}", "objectifs {ano_que_vem}"), "caixa", "topo_meio", "pop")])] +
       [cena(4, mv, "fade", textos=[tx("{meta%d}" % (i + 1), "caixa", "meio_baixo", "pop"), tx("%d/4" % (i + 1), "carimbo", "topo", "fade")]) for i, mv in enumerate(["zoom_in", "deslizar_esq", "zoom_out", "subir"])],
       ["#B8F2E6", "#22223B", "#FFA69E"], "sonho", seed=4, novo=True,
       campos=[campo("meta1", T("Meta 1"), T("ler 12 livros", "read 12 books", "leer 12 libros", "lire 12 livres")),
               campo("meta2", T("Meta 2"), T("guardar dinheiro", "save money", "ahorrar dinero", "économiser")),
               campo("meta3", T("Meta 3"), T("viajar mais", "travel more", "viajar más", "voyager plus")),
               campo("meta4", T("Meta 4"), T("cuidar de mim", "take care of me", "cuidarme", "prendre soin de moi"))])

modelo("relembre", T("Relembre {ano}", "Remember {ano}", "Recuerda {ano}", "Souviens-toi de {ano}"),
       T("Fita VHS com data e as melhores lembranças.", "VHS tape look with date stamp.", "Cinta VHS con fecha.", "Cassette VHS avec la date."),
       ["fim-de-ano", "fotos"], "lofi",
       [cena(4, "zoom_in", "glitch", quadro="vhs", textos=[tx(T("relembre {ano}", "remember {ano}", "recuerda {ano}", "souviens-toi {ano}"), "espacado", "centro", "piscar")])] +
       [cena(2, mv, "glitch", quadro="vhs") for mv in ["ken_burns", "zoom_in", "deslizar_dir", "zoom_out", "ken_burns", "subir"]] +
       [cena(4, "zoom_in", "glitch", quadro="vhs", textos=[tx(T("fim da fita ▮▮", "end of tape ▮▮", "fin de la cinta ▮▮", "fin de la bande ▮▮"), "carimbo", "centro", "piscar")])],
       ["#2B2D42", "#0D0D0D", "#EF233C"], "retro", seed=21, alta=True)

# ======================================================================== LETRAS
modelo("frase-batida", T("Frase na batida", "Words on the beat", "Frase al ritmo", "Phrase sur le beat"),
       T("Sua frase aparece palavra por palavra no ritmo.", "Your quote appears word by word on the beat.", "Tu frase aparece palabra por palabra.", "Ta phrase apparaît mot par mot."),
       ["letras", "motivacao"], "phonk",
       [cena(16, "zoom_batida", "flash", textos=[tx("{frase}", "impacto", "centro", "palavra", tam=0.9)], filtro="noir")],
       ["#FFFFFF", "#0A0A0A", "#FF3D3D"], "noir", seed=7, alta=True,
       campos=[campo("frase", T("Frase", "Quote", "Frase", "Phrase"),
                     T("ninguém viu meus dias difíceis, só as vitórias", "nobody saw the hard days, only the wins", "nadie vio mis días difíciles, solo las victorias", "personne n'a vu les jours durs, seulement les victoires"), 90)])

modelo("letreiro-neon", T("Letreiro neon", "Neon sign", "Letrero neón", "Néon"),
       T("Três frases em neon piscando na batida.", "Three neon lines pulsing on the beat.", "Tres frases en neón al ritmo.", "Trois phrases néon sur le beat."),
       ["letras", "transicoes"], "house",
       [cena(8, "zoom_batida", "piscar", quadro="neon", textos=[tx("{linha%d}" % i, "neon", "centro", "batida", cor=c, tam=1.2)]) for i, c in [(1, "#FF3DF2"), (2, "#00E5FF"), (3, "#D7FF3A")]],
       ["#FF3DF2", "#0B0420", "#00E5FF"], "neon", seed=12,
       campos=[campo("linha1", T("Linha 1"), T("essa noite", "tonight", "esta noche", "ce soir")),
               campo("linha2", T("Linha 2"), T("é nossa", "is ours", "es nuestra", "est à nous")),
               campo("linha3", T("Linha 3"), T("e de mais ninguém", "and nobody else's", "y de nadie más", "et à personne d'autre"))])

modelo("maquina-escrever", T("Máquina de escrever", "Typewriter", "Máquina de escribir", "Machine à écrire"),
       T("Texto digitando letra por letra em preto e branco.", "Text typing letter by letter in black and white.", "Texto escribiéndose letra por letra.", "Texte tapé lettre par lettre."),
       ["letras", "dia-a-dia"], "lofi",
       [cena(8, "zoom_in", "fade", quadro="granulado", textos=[tx("{texto1}", "maquina", "meio_baixo", "maquina", tam=1.0)]),
        cena(8, "zoom_in", "fade", quadro="granulado", textos=[tx("{texto2}", "maquina", "meio_baixo", "maquina", tam=1.0)])],
       ["#EDEDED", "#111111", "#999999"], "pb", seed=2,
       campos=[campo("texto1", T("Primeira frase", "First line", "Primera frase", "Première phrase"), T("algumas coisas a gente só entende depois", "some things you only understand later", "algunas cosas solo se entienden después", "certaines choses ne se comprennent qu'après"), 80),
               campo("texto2", T("Segunda frase", "Second line", "Segunda frase", "Deuxième phrase"), T("e tudo bem.", "and that's okay.", "y está bien.", "et c'est ok."), 80)])

modelo("letras-espacadas", T("Letras espaçadas", "Spaced letters", "Letras espaciadas", "Lettres espacées"),
       T("Uma palavra só, espaçada e elegante, em vídeos curtos.", "One spaced-out word over short clips.", "Una palabra espaciada sobre clips cortos.", "Un seul mot espacé sur des clips courts."),
       ["letras", "moda-beleza"], "funk",
       [cena(4, "respirar", "flash", textos=[tx("{palavra}", "espacado", "meio_baixo", "fade")]),
        cena(4, "zoom_in", "flash", textos=[tx("{palavra}", "espacado", "meio_baixo", "nenhuma")]),
        cena(4, "respirar", "flash", textos=[tx("{palavra2}", "espacado", "meio_baixo", "fade")]),
        cena(4, "zoom_out", "flash", textos=[tx("{palavra2}", "espacado", "meio_baixo", "nenhuma")])],
       ["#FF4FD8", "#1A0B1F", "#FFFFFF"], "rosado", seed=14, alta=True,
       campos=[campo("palavra", T("Palavra 1", "Word 1", "Palabra 1", "Mot 1"), T("perigosa", "dangerous", "peligrosa", "dangereuse"), 16),
               campo("palavra2", T("Palavra 2", "Word 2", "Palabra 2", "Mot 2"), T("lá vai", "here I go", "allá voy", "c'est parti"), 16)],
       dica=T("Funciona melhor com vídeos dançando ou andando.", "Works best with dancing or walking clips.", "Mejor con videos bailando o caminando.", "Idéal avec des vidéos où tu danses ou marches."))

modelo("grama-verde", T("Frase de impacto", "Big quote", "Frase de impacto", "Citation choc"),
       T("Texto grande, uma palavra por vez, sobre um vídeo.", "Big text, one word at a time, over a video.", "Texto grande, una palabra a la vez.", "Gros texte, un mot à la fois."),
       ["letras", "motivacao"], "emocional",
       [cena(20, "zoom_in", "fade", textos=[tx("{frase}", "tiktok", "centro", "palavra", tam=1.05)])],
       ["#2EE86B", "#0E1A12", "#D7FF3A"], "cinema", seed=8,
       campos=[campo("frase", T("Frase", "Quote", "Frase", "Citation"),
                     T("a grama do vizinho parece mais verde porque ele cuida da dele", "the neighbor's grass looks greener because he takes care of it", "el césped del vecino parece más verde porque él lo cuida", "l'herbe du voisin paraît plus verte parce qu'il l'entretient"), 100)])

modelo("pensamento", T("Pensamento do dia", "Thought of the day", "Pensamiento del día", "Pensée du jour"),
       T("Frases em caixinhas brancas, estilo TikTok.", "Lines in white boxes, TikTok style.", "Frases en cajitas blancas.", "Phrases en encadrés blancs."),
       ["letras", "dia-a-dia"], "ambiente",
       [cena(6, "ken_burns", "fade", textos=[tx("{t1}", "caixa", "meio_baixo", "subir")]),
        cena(6, "zoom_in", "fade", textos=[tx("{t2}", "caixa", "meio_baixo", "subir")]),
        cena(6, "ken_burns", "fade", textos=[tx("{t3}", "caixa", "meio_baixo", "subir")])],
       ["#F7F3E9", "#3D405B", "#E07A5F"], "sonho", seed=6,
       campos=[campo("t1", T("Frase 1"), T("nem tudo precisa de resposta", "not everything needs an answer", "no todo necesita respuesta", "tout n'a pas besoin de réponse")),
               campo("t2", T("Frase 2"), T("algumas coisas precisam de tempo", "some things need time", "algunas cosas necesitan tiempo", "certaines choses ont besoin de temps")),
               campo("t3", T("Frase 3"), T("e eu tô aprendendo a esperar", "and I'm learning to wait", "y estoy aprendiendo a esperar", "et j'apprends à attendre"))])

# ======================================================================== RELACIONAMENTO
modelo("nosso-filme", T("Nosso filme", "Our movie", "Nuestra película", "Notre film"),
       T("O casal como protagonista, com barras de cinema.", "The couple as movie stars, with cinema bars.", "La pareja como protagonistas, estilo cine.", "Le couple en vedette, bandes de cinéma."),
       ["relacionamento"], "emocional",
       [cena(6, "zoom_in", "fade", quadro="cinema", textos=[tx("{nome1} & {nome2}", "serif", "centro", "fade", tam=1.1)]),
        cena(4, "ken_burns", "fade", quadro="cinema", textos=[tx(T("capítulo 1: o começo", "chapter 1: the beginning", "capítulo 1: el comienzo", "chapitre 1 : le début"), "legenda", "baixo", "fade")]),
        cena(4, "deslizar_esq", "fade", quadro="cinema", textos=[tx(T("capítulo 2: as risadas", "chapter 2: the laughs", "capítulo 2: las risas", "chapitre 2 : les fous rires"), "legenda", "baixo", "fade")]),
        cena(4, "zoom_out", "fade", quadro="cinema", textos=[tx(T("capítulo 3: a gente", "chapter 3: us", "capítulo 3: nosotros", "chapitre 3 : nous"), "legenda", "baixo", "fade")]),
        cena(4, "ken_burns", "fade", quadro="cinema"),
        cena(6, "zoom_in", "brilho", quadro="cinema", textos=[tx(T("continua...", "to be continued...", "continuará...", "à suivre..."), "serif", "centro", "fade")])],
       ["#C9A227", "#0D0D0D", "#7A1C1C"], "cinema", seed=31,
       campos=[campo("nome1", T("Nome 1", "Name 1", "Nombre 1", "Prénom 1"), T("Ana", "Anna", "Ana", "Anna"), 16),
               campo("nome2", T("Nome 2", "Name 2", "Nombre 2", "Prénom 2"), T("Leo", "Leo", "Leo", "Léo"), 16)])

modelo("te-amo-fotos", T("Te amo em cada foto", "Love in every photo", "Te amo en cada foto", "Je t'aime à chaque photo"),
       T("Polaroids girando com corações subindo.", "Spinning polaroids with floating hearts.", "Polaroids con corazones.", "Polaroids et cœurs qui flottent."),
       ["relacionamento", "fotos"], "pop",
       [cena(4, "balanco", "zoom", quadro="polaroid", textos=[tx(T("você + eu", "you + me", "tú + yo", "toi + moi"), "manuscrito", "baixo", "pop", ini=0.3, cor="#FFFFFF", tam=1.1)])] +
       [cena(4, mv, e, quadro="polaroid") for mv, e in [("flutuar", "giro"), ("balanco", "zoom"), ("flutuar", "giro"), ("balanco", "zoom"), ("flutuar", "giro")]] +
       [cena(4, "zoom_in", "brilho", quadro="polaroid", textos=[tx("❤️", "impacto", "baixo", "batida", tam=1.4)])],
       ["#FF4F8B", "#2A0E1E", "#FFB3C7"], "rosado", seed=15, alta=True)
for c in MODELOS[-1]["cenas"]:
    c["quadro"] = "polaroid"
    c["enfeite"] = "coracoes"

modelo("mensagens-amor", T("Mensagens de amor", "Love texts", "Mensajes de amor", "Messages d'amour"),
       T("Balões de mensagem aparecendo sobre a foto de vocês.", "Text bubbles popping over your photo.", "Burbujas de mensaje sobre su foto.", "Bulles de messages sur votre photo."),
       ["relacionamento", "letras"], "lofi",
       [cena(16, "ken_burns", "fade", textos=[
           tx("{m1}", "bolha", "0.5,0.22", "pop", ini=0.3),
           tx("{m2}", "bolha", "0.5,0.36", "pop", ini=B("lofi", 4)),
           tx("{m3}", "bolha", "0.5,0.50", "pop", ini=B("lofi", 8)),
           tx("{m4}", "bolha", "0.5,0.64", "pop", ini=B("lofi", 12))])],
       ["#7B5CFF", "#191326", "#FFFFFF"], "quente", seed=16,
       campos=[campo("m1", T("Mensagem 1"), T("bom dia, amor ☀️", "good morning, love ☀️", "buen día, amor ☀️", "bonjour mon cœur ☀️")),
               campo("m2", T("Mensagem 2"), T("já tô com saudade", "I miss you already", "ya te extraño", "tu me manques déjà")),
               campo("m3", T("Mensagem 3"), T("hoje tem a gente?", "us tonight?", "¿hoy nos vemos?", "on se voit ce soir ?")),
               campo("m4", T("Mensagem 4"), T("te amo ❤️", "love you ❤️", "te amo ❤️", "je t'aime ❤️"))])

modelo("juntos-dias", T("Juntos há X dias", "Together for X days", "Juntos hace X días", "Ensemble depuis X jours"),
       T("Contador do namoro com as melhores fotos.", "Your relationship counter with the best photos.", "Contador de su relación.", "Le compteur de votre histoire."),
       ["relacionamento"], "pop",
       [cena(4, "zoom_in", "flash", textos=[tx("{dias}", "titulo3d", "topo_meio", "zoom", tam=1.6, fundo="#FF4F8B"), tx(T("dias com você", "days with you", "días contigo", "jours avec toi"), "caixa", "centro", "pop", ini=0.4)])] +
       [cena(4, mv, "zoom") for mv in ["ken_burns", "zoom_batida", "deslizar_dir", "ken_burns"]] +
       [cena(4, "zoom_in", "brilho", quadro="coracoes", textos=[tx(T("e contando ❤️", "and counting ❤️", "y contando ❤️", "et ça continue ❤️"), "caixa", "meio_baixo", "pop")])],
       ["#FF4F8B", "#1E0F1A", "#FFD1DC"], "rosado", seed=17,
       campos=[campo("dias", T("Quantos dias?", "How many days?", "¿Cuántos días?", "Combien de jours ?"), T("365"), 8)])

modelo("antes-de-voce", T("Antes de você / Depois", "Before you / After", "Antes de ti / Después", "Avant toi / Après"),
       T("Preto e branco antes, colorido depois.", "Black & white before, full color after.", "Blanco y negro antes, color después.", "Noir et blanc avant, couleur après."),
       ["relacionamento", "humor"], "emocional",
       [cena(6, "zoom_in", "fade", filtro="pb", textos=[tx(T("antes de você", "before you", "antes de ti", "avant toi"), "caixa", "topo_meio", "pop")]),
        cena(8, "zoom_out", "flash", filtro="vibrante", quadro="coracoes", textos=[tx(T("depois de você", "after you", "después de ti", "après toi"), "caixa", "topo_meio", "pop")])],
       ["#FFFFFF", "#111111", "#FF4F8B"], "nenhum", seed=18, alta=True)

modelo("casal-funk", T("Casal no funk", "Couple goals beat", "Pareja al ritmo", "Couple sur le beat"),
       T("Cortes rápidos com tremida, energia lá em cima.", "Fast shaky cuts, high energy.", "Cortes rápidos con temblor.", "Coupes rapides qui tremblent."),
       ["relacionamento", "transicoes"], "funk",
       [cena(2, mv, e) for mv, e in [("tremer", "flash"), ("zoom_batida", "zoom"), ("tremer", "flash"), ("giro3d", "corte"), ("tremer", "flash"), ("zoom_batida", "giro"), ("tremer", "flash"), ("zoom_rapido", "zoom")]] +
       [cena(4, "zoom_in", "flash", textos=[tx(T("nós dois 💘", "us two 💘", "nosotros dos 💘", "nous deux 💘"), "tiktok", "meio_baixo", "pop")])],
       ["#FF2D75", "#140A12", "#FFD400"], "vibrante", seed=19)

# ======================================================================== DIA A DIA
modelo("minha-rotina", T("Minha rotina", "My routine", "Mi rutina", "Ma routine"),
       T("Cada momento do dia com o horário no canto.", "Each moment of the day with the time in the corner.", "Cada momento del día con la hora.", "Chaque moment avec l'heure."),
       ["dia-a-dia"], "house",
       [cena(4, "zoom_in", "flash", textos=[tx(T("minha rotina", "my routine", "mi rutina", "ma routine"), "titulo3d", "topo_meio", "pop", fundo="#7B5CFF"), tx("06:00 ☀️", "carimbo", "0.2,0.08", "fade")])] +
       [cena(4, mv, "zoom", textos=[tx(h, "carimbo", "0.2,0.08", "fade")]) for mv, h in [("ken_burns", "08:00 ☕"), ("zoom_in", "10:30 💻"), ("deslizar_esq", "13:00 🍽️"), ("zoom_out", "18:00 🏋️"), ("ken_burns", "21:00 🛋️")]] +
       [cena(4, "zoom_in", "fade", textos=[tx(T("boa noite 🌙", "good night 🌙", "buenas noches 🌙", "bonne nuit 🌙"), "caixa", "meio_baixo", "pop")])],
       ["#7B5CFF", "#101018", "#D7FF3A"], "vibrante", seed=22, alta=True)

modelo("vlog-rec", T("Vlog câmera REC", "REC camera vlog", "Vlog cámara REC", "Vlog caméra REC"),
       T("Moldura de câmera gravando, com legenda embaixo.", "Recording camera frame with captions.", "Marco de cámara grabando.", "Cadre caméra qui filme."),
       ["dia-a-dia", "viagem"], "lofi",
       [cena(6, mv, "corte", quadro="rec", textos=[tx(t, "legenda", "meio_baixo", "fade")]) for mv, t in [
           ("ken_burns", T("acordei cedo hoje", "woke up early today", "hoy me desperté temprano", "réveil tôt aujourd'hui")),
           ("zoom_in", T("primeiro, café", "coffee first", "primero, café", "d'abord, café")),
           ("deslizar_dir", T("bora resolver a vida", "let's get things done", "a resolver la vida", "on gère la journée")),
           ("zoom_out", T("e no fim, valeu a pena", "and in the end, worth it", "y al final, valió la pena", "et au final, ça valait le coup"))]],
       ["#FF2B2B", "#111111", "#FFFFFF"], "cinema", seed=23)

modelo("fim-de-semana", T("Fim de semana", "Weekend dump", "Fin de semana", "Week-end"),
       T("Muitas fotos rápidas, uma por batida.", "Lots of quick photos, one per beat.", "Muchas fotos rápidas.", "Plein de photos rapides."),
       ["dia-a-dia", "fotos", "amigos"], "house",
       [cena(2, "zoom_in", "flash", textos=[tx(T("fds ✌️", "weekend ✌️", "finde ✌️", "week-end ✌️"), "titulo3d", "centro", "pop", tam=1.3, fundo="#00C2FF")])] +
       [cena(1, ["zoom_batida", "pulso", "tremer"][i % 3], ["flash", "corte", "zoom", "piscar"][i % 4]) for i in range(10)] +
       [cena(4, "zoom_out", "flash", textos=[tx(T("repete?", "again?", "¿se repite?", "on refait ?"), "caixa", "meio_baixo", "pop")])],
       ["#00C2FF", "#0A1420", "#FFD400"], "verao", seed=24, alta=True)

modelo("cafe-calma", T("Café e calma", "Coffee & calm", "Café y calma", "Café et calme"),
       T("Manhã tranquila, tons suaves e letra de mão.", "Slow morning, soft tones, handwriting.", "Mañana tranquila, tonos suaves.", "Matin calme, tons doux."),
       ["dia-a-dia"], "ambiente",
       [cena(6, "ken_burns", "fade", quadro="granulado", textos=[tx(T("devagar também é ritmo", "slow is a rhythm too", "despacio también es ritmo", "lentement, c'est aussi un rythme"), "manuscrito", "meio_baixo", "fade")]),
        cena(6, "zoom_in", "fade", quadro="granulado"),
        cena(6, "ken_burns", "fade", quadro="granulado", textos=[tx(T("☕ bom dia", "☕ good morning", "☕ buen día", "☕ bonjour"), "manuscrito", "centro", "fade", tam=1.3)])],
       ["#D4A373", "#2B2118", "#FEFAE0"], "desbotado", seed=25)

modelo("pov", T("POV", "POV", "POV", "POV"),
       T("O formato mais viral: texto em cima e o vídeo conta o resto.", "The classic viral format: top text, the clip does the rest.", "El formato más viral: texto arriba.", "Le format viral : texte en haut."),
       ["dia-a-dia", "humor"], "lofi",
       [cena(12, "nenhum", "corte", textos=[tx("POV: {situacao}", "tiktok", "topo", "nenhuma", tam=0.95)])],
       ["#FFFFFF", "#000000", "#D7FF3A"], "nenhum", seed=26, alta=True,
       campos=[campo("situacao", T("Situação", "Situation", "Situación", "Situation"),
                     T("você descobriu um app que edita sozinho", "you found an app that edits for you", "descubriste una app que edita sola", "tu as trouvé une appli qui monte toute seule"), 90)],
       dica=T("Use um vídeo com reação ou expressão engraçada.", "Use a clip with a funny reaction.", "Usa un video con reacción graciosa.", "Prends une vidéo avec une réaction drôle."))

modelo("um-dia-comigo", T("Um dia comigo", "A day with me", "Un día conmigo", "Une journée avec moi"),
       T("Mini vlog com data na tela e cortes na batida.", "Mini vlog with date stamp and beat cuts.", "Mini vlog con fecha y cortes.", "Mini vlog avec la date."),
       ["dia-a-dia", "viagem"], "pop",
       [cena(4, "zoom_in", "flash", textos=[tx(T("um dia comigo", "a day with me", "un día conmigo", "une journée avec moi"), "manuscrito", "centro", "pop", tam=1.4), tx("{data}", "carimbo", "canto_baixo", "fade")])] +
       [cena(2, mv, "corte", textos=[tx("{data}", "carimbo", "canto_baixo", "nenhuma")]) for mv in ["ken_burns", "zoom_in", "deslizar_esq", "zoom_out", "ken_burns", "zoom_in", "subir", "deslizar_dir"]],
       ["#FF9A3C", "#1A1410", "#FFFFFF"], "quente", seed=27)

# ======================================================================== HUMOR
modelo("meme-casal", T("Meme: todo mundo de casal", "Meme: everyone's coupled up", "Meme: todos en pareja", "Mème : tout le monde en couple"),
       T("Legenda de meme em cima de um vídeo seu.", "Meme caption over your clip.", "Texto de meme sobre tu video.", "Légende de mème sur ta vidéo."),
       ["humor"], "pop",
       [cena(12, "nenhum", "corte", textos=[tx("{texto}", "tiktok", "topo_meio", "nenhuma", tam=0.95)])],
       ["#FFFFFF", "#000000", "#FFD400"], "nenhum", seed=28, alta=True,
       campos=[campo("texto", T("Texto do meme", "Meme text", "Texto del meme", "Texte du mème"),
                     T("quando tá todo mundo de casal e eu tô de canto fazendo duas crianças brigarem", "when everyone's in a couple and I'm in the corner making two kids fight", "cuando todos están en pareja y yo en la esquina haciendo pelear a dos niños", "quand tout le monde est en couple et que moi je fais se disputer deux enfants"), 120)])

modelo("expectativa-realidade", T("Expectativa x Realidade", "Expectation vs Reality", "Expectativa vs Realidad", "Attente vs Réalité"),
       T("Duas cenas: o sonho e o que aconteceu.", "Two scenes: the dream and what happened.", "Dos escenas: el sueño y lo que pasó.", "Deux scènes : le rêve et la vraie vie."),
       ["humor"], "pop",
       [cena(8, "zoom_in", "fade", filtro="sonho", quadro="brilhos", textos=[tx(T("expectativa", "expectation", "expectativa", "attente"), "caixa", "topo", "pop")]),
        cena(8, "tremer_forte", "glitch", filtro="contraste", textos=[tx(T("realidade", "reality", "realidad", "réalité"), "caixa", "topo", "pop"), tx("💀", "impacto", "centro", "zoom", ini=0.6, tam=1.5)])],
       ["#FFD1DC", "#111111", "#FF3D3D"], "nenhum", seed=29, alta=True)

modelo("plot-twist", T("Plot twist", "Plot twist", "Giro inesperado", "Retournement"),
       T("Começa normal e vira tudo na segunda cena.", "Starts normal, flips in scene two.", "Empieza normal y cambia todo.", "Ça commence normal, puis tout bascule."),
       ["humor"], "epica",
       [cena(6, "zoom_in", "corte", textos=[tx("{inicio}", "tiktok", "topo", "nenhuma")]),
        cena(6, "zoom_rapido", "flash", quadro="vinheta", textos=[tx("PLOT TWIST 😳", "impacto", "centro", "zoom", tam=1.1)])],
       ["#FFFFFF", "#000000", "#FF3D3D"], "contraste", seed=30,
       campos=[campo("inicio", T("Começo da história", "Setup", "Inicio", "Début"), T("eu achando que ia ser um dia tranquilo", "me thinking today would be chill", "yo pensando que sería un día tranquilo", "moi qui pensais passer une journée tranquille"), 90)])

modelo("ninguem-eu", T("Ninguém: / Eu:", "Nobody: / Me:", "Nadie: / Yo:", "Personne : / Moi :"),
       T("O clássico formato de meme com o seu vídeo.", "The classic meme format with your clip.", "El clásico formato de meme.", "Le format de mème classique."),
       ["humor"], "phonk",
       [cena(12, "zoom_batida", "corte", textos=[tx("{texto}", "tiktok", "0.5,0.14", "nenhuma", tam=0.95)])],
       ["#FFFFFF", "#000000", "#D7FF3A"], "nenhum", seed=32,
       campos=[campo("texto", T("Texto", "Text", "Texto", "Texte"), T("ninguém:\neu às 3h da manhã:", "nobody:\nme at 3am:", "nadie:\nyo a las 3am:", "personne :\nmoi à 3h du matin :"), 80)])

modelo("zoom-dramatico", T("Zoom dramático", "Dramatic zoom", "Zoom dramático", "Zoom dramatique"),
       T("Aquele zoom de novela na hora certa.", "That soap-opera zoom at the perfect moment.", "El zoom de telenovela.", "Le zoom de télénovela."),
       ["humor"], "epica",
       [cena(4, "nenhum", "corte", textos=[tx("{texto}", "tiktok", "topo", "nenhuma")]),
        cena(4, "zoom_rapido", "flash_preto", quadro="vinheta", filtro="noir", textos=[tx("😳", "impacto", "baixo", "zoom", tam=1.8)], grupo=1),
        cena(4, "tremer", "corte", quadro="vinheta", filtro="noir", grupo=1)],
       ["#FFFFFF", "#000000", "#FF3D3D"], "nenhum", seed=33,
       campos=[campo("texto", T("Texto", "Text", "Texto", "Texte"), T("quando a professora fala \"vale nota\"", "when the teacher says \"this is graded\"", "cuando la profe dice \"vale nota\"", "quand le prof dit \"c'est noté\""), 80)])
# zoom dramático: as cenas 1 e 2 usam a mesma mídia (grupo 1)
MODELOS[-1]["cenas"][0]["grupo"] = 1

modelo("ah-nao", T("Ah não 💀", "Oh no 💀", "Ay no 💀", "Oh non 💀"),
       T("Tremedeira e glitch em três cenas caóticas.", "Shakes and glitches, three chaotic scenes.", "Temblor y glitch en tres escenas.", "Tremblements et glitch, trois scènes."),
       ["humor", "transicoes"], "phonk",
       [cena(4, "tremer_forte", "glitch", textos=[tx(T("ah não", "oh no", "ay no", "oh non"), "impacto", "centro", "tremer")]),
        cena(4, "tremer_forte", "glitch"),
        cena(4, "tremer_forte", "glitch", textos=[tx("💀💀💀", "impacto", "centro", "zoom", tam=1.3)])],
       ["#9D4EDD", "#0B0B0B", "#FF3D3D"], "contraste", seed=34)

