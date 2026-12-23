"""Parte do catálogo de modelos (veja gerar.py). Rodada de 23/12/2026: trends da semana de Natal, Réveillon e começo de ano."""
from base import *  # noqa: F401,F403
from base import MODELOS, T, tx, cena, campo, modelo, B  # noqa: F401

# ======================================================================== TRENDS DE 23/12/2026
modelo("fica-em-2026", T("Fica em {ano}", "Stays in {ano}", "Se queda en {ano}", "Ça reste en {ano}"),
       T("Título e depois as coisas que não vão para o ano novo, uma por corte.", "A title, then the things you won't take into the new year, one per cut.", "Las cosas que no pasan al año nuevo, una por corte.", "Ce que tu laisses derrière toi, une chose par coupe."),
       ["fim-de-ano", "humor", "motivacao"], "pop",
       [cena(4, "zoom_in", "corte", textos=[tx(T("coisas que vou deixar em {ano}", "things I'm leaving in {ano}", "cosas que dejo en {ano}", "ce que je laisse en {ano}"), "caixa", "topo", "maquina")])] +
       [cena(3, mv, e, textos=[tx("❌ {%s}" % c, "carimbo", "meio_baixo", "pop", cor="#FF3D3D")]) for mv, e, c in [
           ("zoom_batida", "flash", "item1"), ("pulso", "glitch", "item2"), ("zoom_batida", "flash", "item3"), ("pulso", "glitch", "item4")]] +
       [cena(5, "zoom_out", "brilho", enfeite="confete", textos=[tx(T("e você, vai deixar o quê? 👇", "what are you leaving behind? 👇", "¿y tú qué vas a dejar? 👇", "et toi, tu laisses quoi ? 👇"), "tiktok", "centro", "zoom", tam=1.1)])],
       ["#FF3D3D", "#0E0E10", "#FFFFFF"], "contraste", seed=141, novo=True, alta=True,
       campos=[campo("item1", T("Coisa 1", "Thing 1", "Cosa 1", "Chose 1"), T("dormir às 3h", "sleeping at 3am", "dormir a las 3", "dormir à 3h"), 30),
               campo("item2", T("Coisa 2", "Thing 2", "Cosa 2", "Chose 2"), T("responder 'tô chegando' em casa", "saying 'almost there' from home", "decir 'ya llego' desde casa", "dire 'j'arrive' depuis chez moi"), 30),
               campo("item3", T("Coisa 3", "Thing 3", "Cosa 3", "Chose 3"), T("compra por impulso", "impulse buys", "compras por impulso", "achats impulsifs"), 30),
               campo("item4", T("Coisa 4", "Thing 4", "Cosa 4", "Chose 4"), T("deixar tudo pra depois", "leaving it all for later", "dejar todo para después", "tout remettre à plus tard"), 30)],
       dica=T("Grave um clipe curtinho para cada coisa, de preferência mostrando a cena.", "Film a short clip for each thing, ideally showing it.", "Graba un clip corto para cada cosa.", "Filme un petit clip pour chaque chose."))
MODELOS[-1]["trend"] = "deixando-em-2026"

modelo("transicao-da-virada", T("Transição da virada", "Party transition", "Transición de fiesta", "Transition de fête"),
       T("Do jeito de casa para o look da festa num gesto só, na batida.", "From at-home look to party look in one gesture, on the beat.", "Del look de casa al de fiesta en un gesto.", "Du look maison au look de fête en un geste."),
       ["fim-de-ano", "moda-beleza", "transicoes"], "house",
       [cena(6, "nenhum", "corte", tipo="video", textos=[tx("{antes}", "tiktok", "topo", "nenhuma")]),
        cena(2, "zoom_rapido", "flash", tipo="video", textos=[tx("👉", "impacto", "centro", "batida", tam=1.6)]),
        cena(8, "zoom_out", "brilho", tipo="video", filtro="dourado", enfeite="brilhos", textos=[tx("{depois}", "elegante", "meio_baixo", "fade", ini=B("house", 1), tam=1.2)])],
       ["#FFD400", "#0A0A12", "#FFFFFF"], "nenhum", seed=142, novo=True, alta=True,
       campos=[campo("antes", T("Texto do antes", "Before text", "Texto del antes", "Texte avant"), T("eu às 18h do dia 31", "me at 6pm on the 31st", "yo a las 18h del 31", "moi à 18h le 31"), 40),
               campo("depois", T("Texto do depois", "After text", "Texto del después", "Texte après"), T("eu na virada ✨", "me at midnight ✨", "yo a medianoche ✨", "moi à minuit ✨"), 40)],
       dica=T("Celular no mesmo lugar nas duas gravações. Termine a primeira apontando para a câmera e comece a segunda com o mesmo gesto.", "Phone in the same spot both times. End part one pointing at the camera and start part two with the same gesture.", "Móvil en el mismo sitio. Termina señalando y empieza igual.", "Téléphone au même endroit. Finis en pointant et recommence pareil."))
MODELOS[-1]["trend"] = "transicao-reveillon"

_MESES = [T("janeiro", "january", "enero", "janvier"), T("fevereiro", "february", "febrero", "février"), T("março", "march", "marzo", "mars"),
          T("abril", "april", "abril", "avril"), T("maio", "may", "mayo", "mai"), T("junho", "june", "junio", "juin"),
          T("julho", "july", "julio", "juillet"), T("agosto", "august", "agosto", "août"), T("setembro", "september", "septiembre", "septembre"),
          T("outubro", "october", "octubre", "octobre"), T("novembro", "november", "noviembre", "novembre"), T("dezembro", "december", "diciembre", "décembre")]

modelo("ano-em-12-fotos", T("Meu ano em 12 fotos", "My year in 12 photos", "Mi año en 12 fotos", "Mon année en 12 photos"),
       T("Uma foto por mês com legenda de máquina de escrever, estilo álbum.", "One photo per month with typewriter captions, scrapbook style.", "Una foto por mes, estilo álbum.", "Une photo par mois, style album."),
       ["fim-de-ano", "fotos"], "lofi",
       [cena(4, "respirar", "fade", quadro="borda_branca", textos=[tx(T("meu {ano}", "my {ano}", "mi {ano}", "mon {ano}"), "manuscrito", "centro", "maquina", tam=1.4, cor="#1A1A1A", fundo="#FFFFFF")])] +
       [cena(2, "zoom_out", "corte", quadro="polaroid", tipo="foto", textos=[tx(m_, "fino", "baixo", "maquina", cor="#1A1A1A")]) for m_ in _MESES] +
       [cena(6, "ken_burns", "fade", quadro="borda_branca", enfeite="brilhos", textos=[tx("{recado}", "manuscrito", "meio_baixo", "fade", cor="#1A1A1A", fundo="#FFFFFF")])],
       ["#FFFFFF", "#1A1A1A", "#E9C46A"], "desbotado", seed=143, novo=True, alta=True,
       campos=[campo("recado", T("Frase final", "Closing line", "Frase final", "Phrase finale"), T("janeiro, pode vir", "january, bring it on", "enero, ven", "janvier, viens"), 40)],
       dica=T("Coloque as fotos na ordem dos meses, de janeiro a dezembro.", "Put the photos in month order, January to December.", "Pon las fotos en orden de los meses.", "Mets les photos dans l'ordre des mois."))
MODELOS[-1]["trend"] = "ano-em-grade"

modelo("previsoes", T("Minhas previsões para {ano_que_vem}", "My {ano_que_vem} predictions", "Mis predicciones para {ano_que_vem}", "Mes prédictions {ano_que_vem}"),
       T("Três previsões para o ano que vem, uma por cena, com cara de especialista.", "Three predictions for next year, one per scene, expert style.", "Tres predicciones para el próximo año.", "Trois prédictions pour l'an prochain."),
       ["fim-de-ano", "marketing", "motivacao"], "ambiente",
       [cena(4, "zoom_in", "fade", tipo="video", textos=[tx(T("previsões para {ano_que_vem} 🔮", "{ano_que_vem} predictions 🔮", "predicciones {ano_que_vem} 🔮", "prédictions {ano_que_vem} 🔮"), "titulo3d", "topo", "zoom")])] +
       [cena(6, "respirar", "deslizar", tipo="video", grupo=1, textos=[
           tx(n_, "impacto", "canto_baixo", "pop", tam=1.4, cor="#7B5CFF"),
           tx("{%s}" % c, "legenda", "baixo", "palavra")]) for n_, c in [("1", "prev1"), ("2", "prev2"), ("3", "prev3")]] +
       [cena(4, "zoom_out", "brilho", enfeite="brilhos", textos=[tx(T("salva pra conferir em dezembro", "save this to check in december", "guárdalo para revisar en diciembre", "enregistre pour vérifier en décembre"), "caixa", "centro", "fade")])],
       ["#7B5CFF", "#0B0A1F", "#FFFFFF"], "frio", seed=144, novo=True,
       campos=[campo("prev1", T("Previsão 1", "Prediction 1", "Predicción 1", "Prédiction 1"), T("vídeo curto vai continuar mandando", "short video keeps winning", "el video corto seguirá mandando", "la vidéo courte reste reine"), 50),
               campo("prev2", T("Previsão 2", "Prediction 2", "Predicción 2", "Prédiction 2"), T("menos filtro, mais verdade", "less filter, more real", "menos filtro, más verdad", "moins de filtre, plus de vrai"), 50),
               campo("prev3", T("Previsão 3", "Prediction 3", "Predicción 3", "Prédiction 3"), T("eu finalmente organizado", "me finally organized", "yo por fin organizado", "moi enfin organisé"), 50)],
       dica=T("Ótimo para profissionais: termine com uma previsão ligada ao seu serviço.", "Great for pros: end with a prediction tied to your service.", "Ideal para profesionales.", "Idéal pour les pros."))
MODELOS[-1]["trend"] = "previsoes-2027"

modelo("meu-bonde", T("Meu bonde", "My crew", "Mi grupo", "Ma bande"),
       T("Um amigo por foto, com o contador subindo a cada corte.", "One friend per photo, with a counter going up every cut.", "Un amigo por foto con un contador que sube.", "Un ami par photo avec un compteur qui monte."),
       ["amigos", "humor", "fotos"], "drill",
       [cena(4, "zoom_in", "corte", textos=[tx(T("o bonde mais caótico da cidade", "the most chaotic crew in town", "el grupo más caótico de la ciudad", "la bande la plus chaotique de la ville"), "caixa", "topo", "maquina")])] +
       [cena(2, mv, e, textos=[tx("%d" % n_, "impacto", "canto_baixo", "batida", tam=1.8, cor="#D7FF3A")]) for n_, (mv, e) in enumerate([
           ("zoom_batida", "flash"), ("tremer", "glitch"), ("zoom_batida", "flash"), ("tremer", "glitch"), ("zoom_batida", "flash"), ("tremer_forte", "glitch")], 1)] +
       [cena(4, "zoom_out", "flash", filtro="contraste", textos=[tx("{nome}", "cartaz", "centro", "zoom", tam=1.2)])],
       ["#D7FF3A", "#0A0A0A", "#FFFFFF"], "noir", seed=145, novo=True, alta=True,
       campos=[campo("nome", T("Nome do bonde", "Crew name", "Nombre del grupo", "Nom de la bande"), T("os de sempre", "the usual ones", "los de siempre", "les mêmes"), 24)],
       dica=T("Uma foto por amigo. Para usar o som da trend, exporte sem música e escolha o som no TikTok.", "One photo per friend. To use the trend sound, export without music and pick it in TikTok.", "Una foto por amigo.", "Une photo par ami."))
MODELOS[-1]["trend"] = "todo-mundo-menos-nos"

modelo("preco-cheio", T("Preço cheio", "Full price", "Precio completo", "Plein tarif"),
       T("Comemore a situação cara ou chata como se fosse luxo.", "Celebrate the pricey or annoying situation like it's luxury.", "Celebra la situación cara como si fuera lujo.", "Fête la situation chère comme du luxe."),
       ["humor", "dia-a-dia"], "trap",
       [cena(6, "zoom_in", "corte", tipo="video", textos=[tx("{situacao}", "tiktok", "topo", "nenhuma", tam=0.95)]),
        cena(6, "zoom_batida", "flash", tipo="video", grupo=1, filtro="dourado", enfeite="brilhos", textos=[tx(T("e paguei preço cheio 💅", "and paid full price 💅", "y pagué precio completo 💅", "et j'ai payé plein tarif 💅"), "meme", "baixo", "batida")])],
       ["#FFD400", "#111111", "#FFFFFF"], "nenhum", seed=146, novo=True,
       campos=[campo("situacao", T("A situação", "The situation", "La situación", "La situation"), T("comprei o presente no dia 24 às 21h", "bought the gift on the 24th at 9pm", "compré el regalo el 24 a las 21h", "acheté le cadeau le 24 à 21h"), 70)])
MODELOS[-1]["cenas"][0]["grupo"] = 1
MODELOS[-1]["trend"] = "preco-cheio"

modelo("imite-a-pose", T("Imite a pose", "Copy the pose", "Imita la pose", "Imite la pose"),
       T("Joga o bichinho, ele cai, e você imita a pose na hora. Três rodadas.", "Toss the plush, it lands, you copy the pose. Three rounds.", "Lanza el peluche y copia la pose. Tres rondas.", "Lance la peluche et imite la pose. Trois manches."),
       ["humor", "amigos", "fim-de-ano"], "funk",
       [cena(3, "zoom_in", "corte", tipo="video", textos=[tx(T("desafio: imite a pose 🧸", "challenge: copy the pose 🧸", "reto: imita la pose 🧸", "défi : imite la pose 🧸"), "caixa_cor", "topo", "pop", fundo="#FF4F8B")])] +
       sum([[cena(3, "nenhum", "corte", tipo="video", textos=[tx(T("rodada %d" % r, "round %d" % r, "ronda %d" % r, "manche %d" % r), "carimbo", "canto_baixo", "pop")]),
             cena(3, "zoom_batida", "flash", tipo="video", textos=[tx(T("congela!", "freeze!", "¡congela!", "fige !"), "impacto", "baixo", "batida", cor="#FFD400")])] for r in (1, 2, 3)], []) +
       [cena(3, "tremer", "flash", enfeite="confete", textos=[tx(T("quem imitou melhor? 👇", "who copied it best? 👇", "¿quién lo hizo mejor? 👇", "qui a le mieux imité ? 👇"), "tiktok", "centro", "zoom")])],
       ["#FF4F8B", "#140A12", "#FFD400"], "vibrante", seed=147, novo=True, alta=True,
       dica=T("Em cada rodada: um vídeo do arremesso e outro da pessoa imitando como o bichinho caiu.", "Each round: one clip of the toss and one of the person copying how it landed.", "Cada ronda: el lanzamiento y la imitación.", "Chaque manche : le lancer puis l'imitation."))
MODELOS[-1]["trend"] = "imite-o-macaco"

modelo("fiquei-pensando", T("Fiquei pensando...", "Overthinking it", "Me quedé pensando...", "J'y repense..."),
       T("A mesma frase repetida com destaque numa palavra diferente a cada batida.", "The same line repeated, stressing a different word each beat.", "La misma frase con énfasis distinto en cada golpe.", "La même phrase avec un mot différent mis en avant."),
       ["humor", "relacionamento", "letras"], "lofi",
       [cena(4, "zoom_in", "corte", tipo="video", grupo=1, textos=[tx(T("eu remoendo o que ele disse:", "me replaying what they said:", "yo dándole vueltas a lo que dijo:", "moi qui repense à ce qu'il a dit :"), "tiktok", "topo", "nenhuma"),
                                                                    tx("\"{frase}\"", "legenda", "baixo", "fade")])] +
       [cena(3, mv, "corte", tipo="video", grupo=1, textos=[tx(T(p, e_, s_, f_), "impacto", "centro", "batida", tam=1.5, cor="#FF5CA8")]) for mv, p, e_, s_, f_ in [
           ("zoom_rapido", "EU?", "ME?", "¿YO?", "MOI ?"), ("tremer", "disse??", "said??", "¿¿dijo??", "dit ??"),
           ("zoom_rapido", "pra MIM??", "to ME??", "¿¿a MÍ??", "à MOI ??"), ("tremer_forte", "o que ele quis dizer", "what did that mean", "qué quiso decir", "ça veut dire quoi")]] +
       [cena(4, "respirar", "fade", tipo="video", grupo=1, filtro="pb", textos=[tx(T("3h da manhã e eu ainda aqui", "3am and I'm still here", "3 de la mañana y sigo aquí", "3h du matin et j'y suis encore"), "fino", "baixo", "fade")])],
       ["#FF5CA8", "#0D0D0D", "#FFFFFF"], "nenhum", seed=148, novo=True,
       campos=[campo("frase", T("A frase", "The line", "La frase", "La phrase"), T("depois a gente vê isso", "we'll see about that later", "luego vemos eso", "on verra ça plus tard"), 50)],
       dica=T("Grave um vídeo só, com cara de quem está pensando demais. O modelo repete o mesmo vídeo em todas as cenas.", "Film one clip of your overthinking face. The template reuses it in every scene.", "Graba un solo video pensativo.", "Filme une seule vidéo pensive."))
MODELOS[-1]["trend"] = "mente-a-mil"

modelo("reset-de-janeiro", T("Reset de janeiro", "January reset", "Reset de enero", "Reset de janvier"),
       T("Quatro pequenas mudanças de rotina para começar o ano, uma por batida.", "Four small routine changes to start the year, one per beat.", "Cuatro cambios de rutina para empezar el año.", "Quatre petits changements pour commencer l'année."),
       ["motivacao", "fitness", "dia-a-dia"], "house",
       [cena(4, "zoom_in", "fade", filtro="frio", textos=[tx(T("reset de janeiro {ano_que_vem}", "january reset {ano_que_vem}", "reset de enero {ano_que_vem}", "reset de janvier {ano_que_vem}"), "espacado", "topo", "fade", tam=1.1)])] +
       [cena(4, mv, e, textos=[tx("✓ {%s}" % c, "caixa", "meio_baixo", "deslizar")]) for mv, e, c in [
           ("deslizar_esq", "deslizar", "h1"), ("subir", "subir", "h2"), ("deslizar_dir", "deslizar_esq", "h3"), ("zoom_in", "zoom", "h4")]] +
       [cena(6, "zoom_out", "brilho", enfeite="brilhos", filtro="vibrante", textos=[tx(T("dia 1 de 365", "day 1 of 365", "día 1 de 365", "jour 1 sur 365"), "titulo3d", "centro", "zoom", tam=1.3)])],
       ["#8EC5FF", "#0B1220", "#FFFFFF"], "frio", seed=149, novo=True,
       campos=[campo("h1", T("Mudança 1", "Change 1", "Cambio 1", "Changement 1"), T("acordar mais cedo", "wake up earlier", "despertar más temprano", "se lever plus tôt"), 30),
               campo("h2", T("Mudança 2", "Change 2", "Cambio 2", "Changement 2"), T("treinar 3x na semana", "work out 3x a week", "entrenar 3 veces por semana", "sport 3 fois par semaine"), 30),
               campo("h3", T("Mudança 3", "Change 3", "Cambio 3", "Changement 3"), T("casa organizada", "tidy home", "casa ordenada", "maison rangée"), 30),
               campo("h4", T("Mudança 4", "Change 4", "Cambio 4", "Changement 4"), T("gastar com consciência", "spend mindfully", "gastar con cabeza", "dépenser malin"), 30)])
MODELOS[-1]["trend"] = "reset-janeiro"

modelo("ceia-em-cortes", T("Ceia em cortes", "Holiday dinner in cuts", "Cena en cortes", "Réveillon en coupes"),
       T("A preparação da ceia em cortes rápidos até a mesa posta.", "Holiday dinner prep in fast cuts until the table is set.", "La cena navideña en cortes rápidos.", "Le repas de fête en coupes rapides."),
       ["fim-de-ano", "dia-a-dia", "fe"], "pop",
       [cena(4, "zoom_in", "corte", filtro="quente", textos=[tx(T("a ceia da {familia}", "the {familia} holiday dinner", "la cena de {familia}", "le repas de {familia}"), "serif", "topo", "maquina", tam=1.1)])] +
       [cena(1, mv, "corte", filtro="quente") for mv in ["zoom_batida", "pulso", "zoom_batida", "pulso", "zoom_batida", "pulso", "zoom_batida", "pulso"]] +
       [cena(8, "ken_burns", "brilho", filtro="dourado", enfeite="brilhos", textos=[tx(T("mesa cheia, coração grato ✨", "full table, grateful heart ✨", "mesa llena, corazón agradecido ✨", "table pleine, cœur reconnaissant ✨"), "elegante", "meio_baixo", "fade", tam=1.1)])],
       ["#C9A227", "#1B1410", "#FFFFFF"], "quente", seed=150, novo=True,
       campos=[campo("familia", T("Nome da família", "Family name", "Nombre de la familia", "Nom de la famille"), T("família Silva", "Silva family", "familia Silva", "famille Silva"), 24)],
       dica=T("Grave um segundinho de cada prato sendo preparado e termine com a mesa toda.", "Film a second of each dish being made and end with the full table.", "Graba un segundo de cada plato y termina con la mesa.", "Filme une seconde de chaque plat et finis sur la table."))
