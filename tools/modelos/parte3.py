"""Parte do catálogo de modelos (veja gerar.py)."""
from base import *  # noqa: F401,F403
from base import MODELOS, T, tx, cena, campo, modelo, B  # noqa: F401

# ======================================================================== VIAGEM
modelo("viagem-cinema", T("Viagem de cinema", "Cinematic trip", "Viaje de cine", "Voyage cinéma"),
       T("Destino em letras espaçadas e barras de filme.", "Destination in spaced letters, film bars.", "Destino en letras espaciadas.", "Destination en lettres espacées."),
       ["viagem"], "epica",
       [cena(6, "zoom_in", "fade", quadro="cinema", textos=[tx("{destino}", "espacado", "centro", "fade", tam=1.3)])] +
       [cena(4, mv, "fade", quadro="cinema") for mv in ["deslizar_esq", "ken_burns", "subir", "deslizar_dir"]] +
       [cena(6, "zoom_out", "fade", quadro="cinema", textos=[tx("{data}", "legenda", "meio_baixo", "fade")])],
       ["#E9C46A", "#0B0B0B", "#2A9D8F"], "cinema", seed=81, alta=True,
       campos=[campo("destino", T("Destino", "Destination", "Destino", "Destination"), T("rio de janeiro", "lisbon", "cancún", "paris"), 24)])

modelo("mini-vlog", T("Mini vlog", "Mini vlog", "Mini vlog", "Mini vlog"),
       T("Letra de mão, data e cortes na batida.", "Handwriting, date and beat cuts.", "Letra a mano, fecha y cortes.", "Écriture manuscrite et date."),
       ["viagem", "dia-a-dia"], "pop",
       [cena(4, "zoom_in", "flash", textos=[tx("mini vlog", "manuscrito", "centro", "pop", tam=1.6), tx("{lugar}", "espacado", "meio_baixo", "fade", ini=0.4, tam=0.7)])] +
       [cena(2, mv, "corte", textos=[tx("{data}", "carimbo", "canto_baixo", "nenhuma")]) for mv in ["ken_burns", "zoom_in", "deslizar_dir", "zoom_batida", "ken_burns", "subir"]],
       ["#FF9A3C", "#121212", "#FFFFFF"], "verao", seed=82,
       campos=[campo("lugar", T("Lugar", "Place", "Lugar", "Lieu"), T("praia", "beach", "playa", "plage"), 20)])

modelo("diario-viagem", T("Diário de viagem", "Travel diary", "Diario de viaje", "Carnet de voyage"),
       T("Um dia por foto, estilo álbum.", "One day per photo, album style.", "Un día por foto.", "Un jour par photo."),
       ["viagem", "fotos"], "ambiente",
       [cena(4, mv, "zoom", quadro="polaroid", textos=[tx(T("dia %d", "day %d", "día %d", "jour %d") if False else T("dia %d" % (i + 1), "day %d" % (i + 1), "día %d" % (i + 1), "jour %d" % (i + 1)), "manuscrito", "baixo", "pop", cor="#FFFFFF")]) for i, mv in enumerate(["flutuar", "balanco", "flutuar", "balanco", "flutuar"])],
       ["#2A9D8F", "#0E2A27", "#E9C46A"], "verao", seed=83)
for c in MODELOS[-1]["cenas"]:
    c["quadro"] = "polaroid"

# ======================================================================== FITNESS
modelo("treino-insano", T("Treino insano", "Beast mode", "Entreno brutal", "Entraînement de fou"),
       T("Batida pesada, tremida e texto forte.", "Heavy beat, shakes and bold text.", "Ritmo pesado y texto fuerte.", "Beat lourd et texte fort."),
       ["fitness", "motivacao"], "drill",
       [cena(4, "tremer", "flash", textos=[tx(T("SEM DESCULPAS", "NO EXCUSES", "SIN EXCUSAS", "SANS EXCUSES"), "impacto", "centro", "tremer", tam=1.1)])] +
       [cena(2, mv, e) for mv, e in [("zoom_batida", "flash"), ("tremer_forte", "glitch"), ("zoom_rapido", "flash"), ("tremer", "zoom"), ("zoom_batida", "flash"), ("tremer_forte", "glitch")]] +
       [cena(4, "zoom_in", "flash", textos=[tx(T("todo dia", "every day", "todos los días", "chaque jour"), "impacto", "meio_baixo", "pop")])],
       ["#FF3D3D", "#0A0A0A", "#FFFFFF"], "noir", seed=91, alta=True)

modelo("evolucao", T("Minha evolução", "My progress", "Mi evolución", "Mon évolution"),
       T("Dia 1 até hoje, lado a lado no tempo.", "Day 1 to today.", "Del día 1 a hoy.", "Du jour 1 à aujourd'hui."),
       ["fitness", "motivacao"], "trap",
       [cena(6, "zoom_in", "fade", filtro="pb", textos=[tx(T("dia 1", "day 1", "día 1", "jour 1"), "caixa", "topo", "pop")]),
        cena(4, "zoom_in", "flash", filtro="contraste", textos=[tx(T("dia {meio}", "day {meio}", "día {meio}", "jour {meio}"), "caixa", "topo", "pop")]),
        cena(8, "zoom_out", "flash", filtro="dourado", quadro="brilhos", textos=[tx(T("hoje 🔥", "today 🔥", "hoy 🔥", "aujourd'hui 🔥"), "caixa_cor", "topo", "pop", fundo="#FFD400", cor="#111111")])],
       ["#FFD400", "#0D0D0D", "#FFFFFF"], "nenhum", seed=92,
       campos=[campo("meio", T("Dia do meio", "Middle day", "Día intermedio", "Jour du milieu"), T("60"), 6)])

# ======================================================================== FOTOS / TRANSIÇÕES
modelo("photo-dump", T("Photo dump", "Photo dump", "Photo dump", "Photo dump"),
       T("12 fotos com borda branca, piscando no ritmo.", "12 photos with white border, flashing on the beat.", "12 fotos con borde blanco.", "12 photos avec bordure blanche."),
       ["fotos", "dia-a-dia"], "house",
       [cena(1, ["pulso", "zoom_batida", "respirar"][i % 3], ["piscar", "corte", "flash"][i % 3], quadro="borda_branca") for i in range(12)] +
       [cena(4, "zoom_in", "flash", quadro="borda_branca", textos=[tx(T("dump do mês 📸", "monthly dump 📸", "dump del mes 📸", "dump du mois 📸"), "caixa", "meio_baixo", "pop")])],
       ["#FFFFFF", "#111111", "#FF4F8B"], "verao", seed=101, alta=True)

modelo("transicao-giro", T("Transição giro", "Spin transition", "Transición giro", "Transition rotation"),
       T("Cada mídia entra girando na batida.", "Each clip spins in on the beat.", "Cada clip entra girando.", "Chaque clip arrive en tournant."),
       ["transicoes"], "funk",
       [cena(4, "zoom_batida", "giro", sai="giro") for _ in range(6)],
       ["#00E5FF", "#0B0B14", "#FF3DF2"], "vibrante", seed=102)

modelo("glitch-batida", T("Glitch na batida", "Beat glitch", "Glitch al ritmo", "Glitch sur le beat"),
       T("Falhas de imagem e cores neon a cada corte.", "Glitches and neon colors on every cut.", "Glitch y colores neón.", "Glitch et couleurs néon."),
       ["transicoes"], "drill",
       [cena(2, ["tremer", "zoom_batida"][i % 2], "glitch") for i in range(8)] +
       [cena(4, "zoom_rapido", "glitch", quadro="neon")],
       ["#00E5FF", "#05050A", "#FF2D75"], "neon", seed=103, alta=True)

modelo("carrossel-3d", T("Carrossel 3D", "3D carousel", "Carrusel 3D", "Carrousel 3D"),
       T("As mídias viram como cartas, uma depois da outra.", "Clips flip like cards, one after another.", "Los clips giran como cartas.", "Les clips tournent comme des cartes."),
       ["transicoes", "fotos"], "pop",
       [cena(4, "giro3d", "corte", quadro="cartao") for _ in range(6)],
       ["#7B5CFF", "#130F26", "#D7FF3A"], "vibrante", seed=104)

modelo("camera-lenta", T("Câmera lenta", "Slow motion", "Cámara lenta", "Ralenti"),
       T("Vídeos em câmera lenta com clima de cinema.", "Slow-motion clips, cinematic mood.", "Videos en cámara lenta.", "Vidéos au ralenti, ambiance ciné."),
       ["transicoes", "viagem"], "emocional",
       [cena(6, mv, "fade", quadro="cinema", vel=0.5, tipo="video") for mv in ["zoom_in", "ken_burns", "zoom_out", "zoom_in"]],
       ["#2A9D8F", "#0A0A0A", "#E9C46A"], "cinema", seed=105,
       dica=T("Use vídeos (não fotos): eles ficam em câmera lenta.", "Use videos (not photos): they'll play in slow motion.", "Usa videos (no fotos).", "Utilise des vidéos (pas des photos)."))

modelo("zoom-batida", T("Zoom na batida", "Beat zoom", "Zoom al ritmo", "Zoom sur le beat"),
       T("Uma mídia com zoom pulsando no ritmo.", "One clip zooming to the beat.", "Un clip con zoom al ritmo.", "Un clip qui zoome sur le beat."),
       ["transicoes"], "phonk",
       [cena(16, "zoom_batida", "flash")],
       ["#D7FF3A", "#0A0A0A", "#FFFFFF"], "contraste", seed=106)

modelo("piseiro", T("Piseiro animado", "Party beat", "Fiesta", "Fête"),
       T("Batida de piseiro com cortes alegres.", "Upbeat cuts for party clips.", "Cortes alegres de fiesta.", "Coupes joyeuses de fête."),
       ["amigos", "transicoes"], "piseiro",
       [cena(4, ["zoom_batida", "balanco", "pulso"][i % 3], ["flash", "zoom", "corte"][i % 3]) for i in range(6)] +
       [cena(4, "zoom_in", "flash", quadro="confete", textos=[tx(T("bora! 🔥", "let's go! 🔥", "¡vamos! 🔥", "c'est parti ! 🔥"), "titulo3d", "centro", "pop", fundo="#FF9A3C", tam=1.2)])],
       ["#FF9A3C", "#140C05", "#FFD400"], "verao", seed=107)

modelo("reggaeton-noite", T("Noite de festa", "Party night", "Noche de fiesta", "Soirée"),
       T("Neon, brilho e batida de reggaeton.", "Neon, sparkle and reggaeton beat.", "Neón, brillo y reggaeton.", "Néon, paillettes et reggaeton."),
       ["amigos", "dia-a-dia"], "reggaeton",
       [cena(4, mv, e, quadro=q) for mv, e, q in [("zoom_batida", "flash", "neon"), ("balanco", "zoom", "nenhum"), ("zoom_batida", "piscar", "brilhos"), ("pulso", "flash", "neon"), ("balanco", "giro", "nenhum")]] +
       [cena(4, "zoom_in", "flash", quadro="brilhos", textos=[tx(T("melhor noite", "best night", "mejor noche", "meilleure soirée"), "neon", "centro", "batida", cor="#FF3DF2", tam=1.2)])],
       ["#FF3DF2", "#09030F", "#00E5FF"], "neon", seed=108)

modelo("pet", T("Meu pet", "My pet", "Mi mascota", "Mon animal"),
       T("Fofura com corações e o nome do bichinho.", "Cuteness with hearts and your pet's name.", "Ternura con corazones.", "Mignonnerie et cœurs."),
       ["dia-a-dia", "fotos"], "pop",
       [cena(4, "zoom_in", "zoom", quadro="coracoes", textos=[tx("{pet}", "titulo3d", "topo_meio", "pop", fundo="#FF9A3C", tam=1.2)])] +
       [cena(4, mv, "zoom", quadro="coracoes") for mv in ["balanco", "flutuar", "zoom_batida"]] +
       [cena(4, "zoom_out", "brilho", quadro="coracoes", textos=[tx(T("o amor da casa 🐾", "the love of the house 🐾", "el amor de la casa 🐾", "l'amour de la maison 🐾"), "caixa", "meio_baixo", "pop")])],
       ["#FF9A3C", "#1F120A", "#FFE5B4"], "quente", seed=109,
       campos=[campo("pet", T("Nome do pet", "Pet's name", "Nombre de la mascota", "Nom de l'animal"), T("Thor"), 16)])

modelo("formatura", T("Formatura", "Graduation", "Graduación", "Diplôme"),
       T("Conquista com confete e clima épico.", "Achievement with confetti and epic vibes.", "Logro con confeti.", "Réussite avec confettis."),
       ["motivacao", "aniversario"], "epica",
       [cena(4, "zoom_in", "flash", textos=[tx(T("CONSEGUI", "I DID IT", "LO LOGRÉ", "J'AI RÉUSSI"), "impacto", "centro", "zoom", tam=1.2)])] +
       [cena(4, mv, "fade") for mv in ["ken_burns", "zoom_in", "deslizar_esq"]] +
       [cena(6, "zoom_out", "flash", quadro="confete", textos=[tx("{curso}", "titulo3d", "centro", "pop", fundo="#7B5CFF"), tx("{ano}", "espacado", "meio_baixo", "fade", ini=0.4)])],
       ["#7B5CFF", "#0B0A16", "#FFD400"], "dourado", seed=110,
       campos=[campo("curso", T("Curso", "Course", "Carrera", "Formation"), T("Administração", "Business", "Administración", "Gestion"), 24)])

modelo("receita", T("Receita rápida", "Quick recipe", "Receta rápida", "Recette express"),
       T("Ingredientes e passos numerados.", "Ingredients and numbered steps.", "Ingredientes y pasos.", "Ingrédients et étapes."),
       ["dia-a-dia", "marketing"], "lofi",
       [cena(4, "zoom_in", "flash", textos=[tx("{prato}", "caixa", "topo", "pop")])] +
       [cena(4, mv, "zoom", textos=[tx("{passo%d}" % (i + 1), "caixa_cor", "meio_baixo", "subir", fundo="#FF9A3C", cor="#111111")]) for i, mv in enumerate(["ken_burns", "zoom_in", "ken_burns"])] +
       [cena(4, "zoom_out", "brilho", textos=[tx(T("pronto! 😋", "done! 😋", "¡listo! 😋", "prêt ! 😋"), "titulo3d", "centro", "pop", fundo="#FF9A3C")])],
       ["#FF9A3C", "#1A0F07", "#FFFFFF"], "quente", seed=111,
       campos=[campo("prato", T("Prato", "Dish", "Plato", "Plat"), T("bolo de caneca", "mug cake", "pastel en taza", "mug cake"), 30),
               campo("passo1", T("Passo 1"), T("1. misture tudo", "1. mix everything", "1. mezcla todo", "1. mélange tout")),
               campo("passo2", T("Passo 2"), T("2. 2 min no micro-ondas", "2. 2 min in the microwave", "2. 2 min al microondas", "2. 2 min au micro-ondes")),
               campo("passo3", T("Passo 3"), T("3. cobertura por cima", "3. add topping", "3. cobertura encima", "3. ajoute le nappage"))])

modelo("gamer", T("Jogada épica", "Epic play", "Jugada épica", "Action épique"),
       T("Para clipes de jogo: zoom, glitch e texto.", "For game clips: zoom, glitch and text.", "Para clips de juegos.", "Pour clips de jeux."),
       ["humor", "transicoes"], "drill",
       [cena(4, "nenhum", "corte", tipo="video", textos=[tx("{texto}", "tiktok", "topo", "nenhuma")]),
        cena(4, "zoom_rapido", "glitch", tipo="video", quadro="vinheta", textos=[tx("GG", "impacto", "centro", "zoom", tam=2.0, cor="#D7FF3A")], grupo=1)],
       ["#D7FF3A", "#05050A", "#00E5FF"], "contraste", seed=112,
       campos=[campo("texto", T("Texto", "Text", "Texto", "Texte"), T("quando o time confiou em mim", "when the team trusted me", "cuando el equipo confió en mí", "quand l'équipe m'a fait confiance"), 80)])
MODELOS[-1]["cenas"][0]["grupo"] = 1

# ======================================================================== TRENDS DE DEZEMBRO/2026
modelo("usando-estilizando", T("Usando vs Estilizando", "Wearing vs Styling", "Usando vs Estilizando", "Porter vs Styliser"),
       T("A mesma peça duas vezes: básica e depois estilizada, na batida.", "Same piece twice: basic, then styled on the beat.", "La misma prenda: básica y luego estilizada.", "La même pièce : basique puis stylée."),
       ["moda-beleza"], "house",
       [cena(8, "respirar", "corte", textos=[tx(T("usando", "wearing", "usando", "porter"), "espacado", "topo_meio", "fade")]),
        cena(8, "zoom_batida", "flash", quadro="brilhos", textos=[tx(T("estilizando", "styling", "estilizando", "styliser"), "espacado", "topo_meio", "pop")])],
       ["#F5E6E8", "#141414", "#C9A227"], "rosado", seed=121, alta=True, novo=True,
       dica=T("Grave do mesmo lugar e na mesma pose nos dois vídeos.", "Film both clips from the same spot and pose.", "Graba ambos clips desde el mismo lugar.", "Filme les deux au même endroit."))
MODELOS[-1]["trend"] = "usando-estilizando"

modelo("carregando-100", T("Carregando 0 a 100%", "Loading 0 to 100%", "Cargando 0 a 100%", "Chargement 0 à 100 %"),
       T("Sua transformação em etapas, como uma barra carregando.", "Your transformation in steps, like a loading bar.", "Tu transformación por etapas.", "Ta transformation par étapes."),
       ["moda-beleza", "fitness"], "trap",
       [cena(4, "zoom_in", "flash", textos=[tx(p_, "titulo3d", "topo", "zoom", fundo="#2EE86B", tam=1.2)]) for p_ in ["0%", "25%", "50%", "75%"]] +
       [cena(8, "zoom_out", "flash", quadro="brilhos", textos=[tx("100% ✨", "titulo3d", "topo", "zoom", fundo="#2EE86B", tam=1.3)])],
       ["#2EE86B", "#0A0F0B", "#FFFFFF"], "contraste", seed=122, alta=True, novo=True)
MODELOS[-1]["trend"] = "carregando-100"

modelo("quatro-desejos", T("Gênio: 4 desejos", "Genie: 4 wishes", "Genio: 4 deseos", "Génie : 4 vœux"),
       T("Glow-up contado como conto de fadas: desejo 1, 2, 3 e 4.", "A glow-up told like a fairy tale: wish 1 to 4.", "Un glow-up como cuento de hadas.", "Un glow-up façon conte de fées."),
       ["moda-beleza", "humor"], "pop",
       [cena(6, "zoom_in", "brilho", quadro="brilhos", textos=[tx(T("gênio, você tem 4 desejos", "genie, you have 4 wishes", "genio, tienes 4 deseos", "génie, tu as 4 vœux"), "fino", "topo_meio", "fade")])] +
       [cena(4, "zoom_batida", "flash", textos=[tx(T("desejo %d" % i, "wish %d" % i, "deseo %d" % i, "vœu %d" % i), "caixa", "topo", "pop")]) for i in range(1, 5)],
       ["#B388FF", "#120B24", "#FFD400"], "sonho", seed=123, novo=True)
MODELOS[-1]["trend"] = "quatro-desejos"

modelo("nessa-cidade", T("Nessa cidade todo mundo...", "In this town everyone...", "En este pueblo todos...", "Dans cette ville tout le monde..."),
       T("Meme: todo mundo faz uma coisa, menos você.", "Meme: everyone does something except you.", "Meme: todos hacen algo menos tú.", "Mème : tout le monde sauf toi."),
       ["humor", "dia-a-dia"], "lofi",
       [cena(12, "zoom_in", "corte", textos=[tx(T("nessa cidade todo mundo {acao}, menos eu", "in this town everyone {acao}, except me", "en este pueblo todos {acao}, menos yo", "dans cette ville tout le monde {acao}, sauf moi"), "tiktok", "topo", "nenhuma", tam=0.95)])],
       ["#FFFFFF", "#000000", "#00C2FF"], "nenhum", seed=124, alta=True, novo=True,
       campos=[campo("acao", T("O que todo mundo faz", "What everyone does", "Lo que todos hacen", "Ce que tout le monde fait"), T("sai pra festa", "goes out partying", "sale de fiesta", "sort faire la fête"), 50)])
MODELOS[-1]["trend"] = "nessa-cidade"

modelo("sera", T("Será? 🤔", "Could it be? 🤔", "¿Será? 🤔", "Et si ? 🤔"),
       T("Suspense dramático para qualquer fofoca ou revelação.", "Dramatic suspense for any gossip or reveal.", "Suspenso dramático para cualquier chisme.", "Suspense dramatique pour un ragot."),
       ["humor"], "epica",
       [cena(6, "zoom_in", "corte", textos=[tx("{fofoca}", "tiktok", "topo", "nenhuma")]),
        cena(6, "zoom_rapido", "flash_preto", quadro="vinheta", filtro="noir", grupo=1, textos=[tx(T("SERÁ?", "COULD IT BE?", "¿SERÁ?", "ET SI ?"), "impacto", "centro", "zoom", tam=1.4)])],
       ["#FFFFFF", "#000000", "#FFD400"], "nenhum", seed=125, alta=True, novo=True,
       campos=[campo("fofoca", T("A fofoca", "The gossip", "El chisme", "Le ragot"), T("meu primo disse que vai começar a academia em janeiro", "my cousin says he'll start the gym in January", "mi primo dice que empieza el gym en enero", "mon cousin dit qu'il commence la salle en janvier"), 90)])
MODELOS[-1]["cenas"][0]["grupo"] = 1
MODELOS[-1]["trend"] = "sera"

modelo("antes-agora", T("Crescendo juntos", "Growing up together", "Creciendo juntos", "Grandir ensemble"),
       T("Fotos antigas e atuais lado a lado no tempo.", "Old and new photos, then and now.", "Fotos de antes y de ahora.", "Photos d'avant et de maintenant."),
       ["relacionamento", "amigos", "fotos"], "emocional",
       [cena(4, "ken_burns", "fade", filtro="retro", quadro="polaroid", textos=[tx(T("antes", "then", "antes", "avant"), "manuscrito", "baixo", "fade", cor="#FFFFFF")]),
        cena(4, "ken_burns", "fade", quadro="polaroid", textos=[tx(T("agora", "now", "ahora", "maintenant"), "manuscrito", "baixo", "fade", cor="#FFFFFF")]),
        cena(4, "ken_burns", "fade", filtro="retro", quadro="polaroid"),
        cena(4, "ken_burns", "fade", quadro="polaroid"),
        cena(6, "zoom_in", "brilho", quadro="brilhos", textos=[tx(T("e a gente continua aqui", "and we're still here", "y seguimos aquí", "et on est toujours là"), "serif", "meio_baixo", "fade")])],
       ["#E9C46A", "#1A1410", "#FFFFFF"], "nenhum", seed=126, alta=True, novo=True,
       dica=T("Alterne: foto antiga, foto de agora, foto antiga, foto de agora.", "Alternate: old photo, new photo, old, new.", "Alterna: antigua, actual, antigua, actual.", "Alterne : ancienne, récente, ancienne, récente."))
MODELOS[-1]["trend"] = "crescendo-juntos"

modelo("tudo-que-eu-quero", T("Tudo que eu quero no Natal", "All I want for Christmas", "Todo lo que quiero en Navidad", "Tout ce que je veux pour Noël"),
       T("Começa fofo e termina com a verdade: dinheiro.", "Starts sweet, ends honest: money.", "Empieza tierno y termina con la verdad.", "Ça commence mignon et finit honnête."),
       ["fim-de-ano", "humor"], "pop",
       [cena(6, "zoom_in", "brilho", quadro="brilhos", textos=[tx(T("tudo que eu quero no Natal é...", "all I want for Christmas is...", "todo lo que quiero en Navidad es...", "tout ce que je veux pour Noël c'est..."), "caixa", "topo", "maquina")]),
        cena(6, "tremer", "flash", quadro="confete", textos=[tx("💸 {desejo} 💸", "impacto", "centro", "zoom", tam=1.2, cor="#2EE86B")])],
       ["#2EE86B", "#0F1A12", "#D7263D"], "quente", seed=127, alta=True, novo=True,
       campos=[campo("desejo", T("O desejo", "The wish", "El deseo", "Le souhait"), T("DINHEIRO", "MONEY", "DINERO", "DE L'ARGENT"), 24)])
MODELOS[-1]["trend"] = "tudo-que-eu-quero"
MODELOS_FIM = True


