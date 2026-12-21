#!/usr/bin/env python3
"""Gera trends.json (Radar de trends). Pesquisa de 21/12/2026: TikTok (principal), Instagram, YouTube Shorts e Kwai."""
import json
import sys
from urllib.parse import quote


def T(pt, en=None, es=None, fr=None):
    return {"pt": pt, "en": en or pt, "es": es or en or pt, "fr": fr or en or pt}


def busca(rede, termo):
    q = quote(termo)
    return {"tiktok": f"https://www.tiktok.com/search?q={q}", "instagram": f"https://www.instagram.com/explore/search/keyword/?q={q}",
            "shorts": f"https://www.youtube.com/results?search_query={q}+%23shorts"}.get(rede)


def trend(id, rede, tipo, titulo, resumo, como, tags, cresc="subindo", modelo=None, termo=None):
    o = {"id": id, "plataforma": rede, "tipo": tipo, "titulo": titulo, "resumo": resumo, "comoFazer": como,
         "hashtags": tags, "crescimento": cresc}
    link = busca(rede, termo or titulo["pt"])
    if link:
        o["link"] = link
    if modelo:
        o["modelo"] = modelo
    return o


TRENDS = [
    trend("retrospectiva-ano", "tiktok", "formato",
          T("Retrospectiva do ano", "Year recap", "Resumen del año", "Rétrospective de l'année"),
          T("Fim de ano é a época dos vídeos de retrospectiva: um momento por mês ou por batida.", "Year-end recap season: one moment per month or per beat.", "Temporada de resúmenes: un momento por mes.", "Saison des rétros : un moment par mois."),
          T("Separe 10 fotos ou vídeos do ano em ordem, use o modelo Retrospectiva e poste até o dia 31.", "Pick 10 photos/clips in order, use the Recap template, post before Dec 31.", "Elige 10 fotos en orden y publica antes del 31.", "Choisis 10 photos dans l'ordre et poste avant le 31."),
          ["#retrospectiva2026", "#2026", "#recap"], "no-pico", "retrospectiva", "retrospectiva 2026"),
    trend("usando-estilizando", "tiktok", "formato",
          T("Usando vs Estilizando", "Wearing vs Styling", "Usando vs Estilizando", "Porter vs Styliser"),
          T("A mesma roupa duas vezes: primeiro básica, depois com acessórios, cabelo e camadas, no corte da batida.", "Same outfit twice: basic first, then accessorized on the beat drop.", "El mismo look: básico y luego con accesorios.", "La même tenue : basique puis accessoirisée."),
          T("Grave dois vídeos no mesmo lugar e pose. No segundo, capriche nos acessórios.", "Film two clips in the same spot and pose; go all out on the second.", "Graba dos clips en el mismo sitio.", "Filme deux clips au même endroit."),
          ["#wearingvsstyling", "#lookdodia", "#ootd"], "estavel", "usando-estilizando", "wearing vs styling"),
    trend("crescendo-juntos", "tiktok", "formato",
          T("Crescendo juntos (antes e agora)", "Losing our baby faces together", "Creciendo juntos", "Grandir ensemble"),
          T("Fotos de infância ou do começo da amizade/namoro intercaladas com fotos de agora. Em alta na semana de 14 a 20/12.", "Childhood or early photos alternated with recent ones. Big this week (Dec 14-20).", "Fotos antiguas y actuales intercaladas.", "Photos anciennes et récentes en alternance."),
          T("Escolha pares de fotos (antes/agora) das mesmas pessoas e use o modelo Crescendo juntos.", "Pick pairs of then/now photos of the same people.", "Elige pares de fotos antes/ahora.", "Choisis des paires avant/maintenant."),
          ["#crescendojuntos", "#antesedepois", "#amizade"], "subindo", "antes-agora", "losing our baby faces together"),
    trend("jingle-bell-funk", "tiktok", "desafio",
          T("Jingle Bell Rock versão funk brasileiro", "Jingle Bell Rock Brazil (funk) dance", "Jingle Bell Rock versión funk", "Jingle Bell Rock version funk brésilien"),
          T("Dança em grupo (até 3 pessoas) com gorro de Papai Noel no remix de funk. Uma das mais usadas de dezembro.", "Group dance (up to 3) in Santa hats to the Brazilian funk remix. One of December's biggest.", "Baile grupal con gorro navideño.", "Danse de groupe en bonnet de Noël."),
          T("Grave a dança no app do TikTok com o som original da trend; depois use o modelo Zoom na batida para uma versão com efeitos.", "Film it in TikTok with the trend sound; then use the Beat zoom template for an effects version.", "Grábalo con el sonido original.", "Filme avec le son original."),
          ["#jinglebellrock", "#funk", "#natal"], "no-pico", "zoom-batida", "jingle bell rock brazil dance"),
    trend("boom-clap-confete", "tiktok", "som",
          T("Boom Clap com confete", "Boom Clap confetti", "Boom Clap con confeti", "Boom Clap confettis"),
          T("Você e um amigo cantam \"Boom Clap\" e cai confete a cada \"boom\". Foi a mais postada na semana, mas já passou do pico.", "You and a friend sing 'Boom Clap' with confetti on every boom. Most posted this week, now past peak.", "Cantan 'Boom Clap' con confeti en cada boom.", "Vous chantez 'Boom Clap' avec des confettis."),
          T("Use o som original no TikTok. Se quiser o efeito de confete, use o modelo Parabéns ou Fim de semana.", "Use the original sound in TikTok. For confetti effects, try the Birthday or Weekend template.", "Usa el sonido original en TikTok.", "Utilise le son original sur TikTok."),
          ["#boomclap", "#confete", "#amigos"], "estavel", "fim-de-semana", "boom clap confetti"),
    trend("montagem-casal", "tiktok", "formato",
          T("Montagem de casal \"My Moon My Man\"", "\"My Moon My Man\" couple montage", "Montaje de pareja", "Montage de couple"),
          T("Montagens românticas de casal com cortes na batida. Ainda dá para gravar.", "Romantic couple montages cut on the beat. Still filmable.", "Montajes románticos al ritmo.", "Montages romantiques sur le beat."),
          T("Use o modelo Nosso filme ou Te amo em cada foto e coloque o som da trend no app.", "Use Our movie or Love in every photo and add the trend sound in the app.", "Usa Nuestra película y el sonido de la trend.", "Utilise Notre film et le son de la tendance."),
          ["#casal", "#mymoonmyman", "#amor"], "estavel", "nosso-filme", "my moon my man couple"),
    trend("2026-novo-2016", "tiktok", "tema",
          T("2026 é o novo 2016", "2026 is the new 2016", "2026 es el nuevo 2016", "2026 est le nouveau 2016"),
          T("Nostalgia dos anos 2016: fotos antigas, filtros e memes da época. Uma das trends do ano no Brasil.", "Nostalgia for 2016: old photos, filters and memes. One of Brazil's trends of the year.", "Nostalgia de 2016: fotos y memes.", "Nostalgie de 2016 : photos et mèmes."),
          T("Junte fotos de 2016 e use o modelo Relembre (efeito fita VHS).", "Gather 2016 photos and use the Remember template (VHS look).", "Usa fotos de 2016 con efecto VHS.", "Photos de 2016 avec effet VHS."),
          ["#2016", "#nostalgia", "#tbt"], "estavel", "relembre", "2026 is the new 2016"),
    trend("um-dia-em", "tiktok", "formato",
          T("\"Um dia aleatório em...\" mês a mês", "\"A random day in...\" month by month", "\"Un día cualquiera en...\"", "\"Un jour au hasard en...\""),
          T("Recap do ano mostrando um dia comum de cada mês. Funciona para pessoas e para negócios.", "Year recap with one ordinary day per month. Works for people and businesses.", "Resumen con un día común por mes.", "Rétro avec un jour ordinaire par mois."),
          T("Pegue um vídeo curto de cada mês e use o modelo Um dia comigo.", "Take one short clip per month and use the A day with me template.", "Un clip por mes con el modelo Un día conmigo.", "Un clip par mois avec le modèle."),
          ["#umdiaem", "#recap", "#vlog"], "estavel", "um-dia-comigo", "a random day in"),
    trend("ferias", "tiktok", "hashtag",
          T("#ferias e #dezembro em alta no Brasil", "#ferias and #dezembro trending in Brazil", "#ferias y #dezembro en Brasil", "#ferias et #dezembro au Brésil"),
          T("Entre as hashtags mais fortes de dezembro no Brasil: vídeos de férias, viagem e clima de fim de ano.", "Among Brazil's strongest December hashtags: vacation, travel and year-end vibes.", "Vacaciones y viajes en alza en Brasil.", "Vacances et voyages en hausse au Brésil."),
          T("Mostre sua viagem ou seus dias de folga com o modelo Viagem de cinema ou Mini vlog.", "Show your trip or days off with Cinematic trip or Mini vlog.", "Muestra tu viaje con Viaje de cine.", "Montre ton voyage avec Voyage cinéma."),
          ["#ferias", "#dezembro", "#viagem"], "subindo", "viagem-cinema", "ferias"),
    trend("pov-texto", "shorts", "formato",
          T("POV com texto na tela", "POV with on-screen text", "POV con texto", "POV avec texte"),
          T("Nos Shorts, ganha quem prende nos primeiros segundos: texto grande no topo explicando a situação.", "On Shorts, the first seconds decide: big top text explaining the situation.", "En Shorts gana el gancho de los primeros segundos.", "Sur Shorts, tout se joue dans les premières secondes."),
          T("Use o modelo POV, frase curta e um vídeo com reação.", "Use the POV template, a short line and a reaction clip.", "Usa el modelo POV con una reacción.", "Utilise le modèle POV avec une réaction."),
          ["#pov", "#shorts"], "estavel", "pov", "pov"),
    trend("olhar-desafio", "tiktok", "desafio",
          T("Desafio só com o olhar", "Eye acting challenge", "Reto solo con la mirada", "Défi du regard"),
          T("Passar três recados sem falar, só com os olhos (\"me ajuda\", \"que gato\", \"que chato\") e ver se o amigo ou parceiro entende.", "Convey three messages with only your eyes (\"help me\", \"he's cute\", \"he's annoying\") and see if your friend gets it.", "Tres mensajes solo con los ojos y ver si tu amigo entiende.", "Trois messages juste avec les yeux : ton ami comprend-il ?"),
          T("Grave bem perto do rosto, um olhar por cena, e use o modelo Só com o olhar.", "Film close to your face, one look per scene, with the Eyes only template.", "Graba cerca de la cara con el modelo Solo con la mirada.", "Filme de près avec le modèle Juste avec les yeux."),
          ["#eyetrend", "#desafio", "#casal"], "subindo", "so-com-olhar", "eye trend acting challenge"),
    trend("dezembro-caos", "instagram", "formato",
          T("\"Dezembro chegou e disse...\"", "\"December really said...\"", "\"Diciembre llegó y dijo...\"", "\"Décembre a dit...\""),
          T("Texto de gancho e depois o caos do mês em cortes rápidos: festas, filas, trânsito, contas. Um dos formatos mais usados nos Reels de dezembro.", "Text hook, then the month's chaos in fast cuts: parties, lines, traffic, bills. One of December's most used Reels formats.", "Gancho de texto y el caos del mes en cortes rápidos.", "Accroche texte puis le chaos du mois en coupes rapides."),
          T("Junte 5 clipes curtos da sua correria e use o modelo Dezembro chegou e disse. Troque os textos pela sua realidade.", "Gather 5 short clips of your rush and use the December really said template.", "Junta 5 clips cortos y usa el modelo.", "Rassemble 5 clips et utilise le modèle."),
          ["#dezembro", "#fimdeano", "#reels"], "no-pico", "dezembro-disse", "december really said"),
    trend("me-reconhece", "tiktok", "formato",
          T("Glow-up \"você me reconhece?\"", "\"Do you recognize me?\" glow-up", "Glow-up \"¿me reconoces?\"", "Glow-up \"tu me reconnais ?\""),
          T("Fotos ou vídeos de antes e a virada para o agora, num áudio com essa pergunta. Entre as trends que mais cresceram na semana.", "Before photos and the switch to now, on an audio asking that question. Among the week's fastest-growing trends.", "Fotos de antes y el cambio a ahora.", "Photos d'avant puis la révélation."),
          T("Use uma foto antiga, depois a mais recente, com o modelo Você me reconhece?", "Use an old photo then a recent one with the Do you recognize me? template.", "Foto antigua y actual con el modelo.", "Photo ancienne puis récente avec le modèle."),
          ["#glowup", "#antesedepois", "#transformacao"], "subindo", "me-reconhece", "tell me baby do you recognize me glow up"),
    trend("camera-girando", "tiktok", "formato",
          T("Câmera lenta girando em volta", "Slow-motion circling camera", "Cámara lenta girando", "Ralenti qui tourne"),
          T("Recriar clima de clipe: você parado na rua e a câmera dando a volta em câmera lenta, de preferência no meio de um momento caótico.", "Music-video vibe: you stand still in public while the camera circles you in slow motion, ideally mid-chaos.", "Tú quieto y la cámara girando en cámara lenta.", "Tu restes immobile, la caméra tourne au ralenti."),
          T("Peça para alguém andar em círculo com o celular e use o modelo Câmera girando (ele já deixa lento).", "Have someone walk around you with the phone and use the Spinning camera template (it slows it down).", "Que alguien gire con el móvil y usa el modelo.", "Quelqu'un tourne avec le téléphone, utilise le modèle."),
          ["#camerelenta", "#slowmotion", "#clipe"], "no-pico", "camera-girando", "slow motion camera circling trend"),
    trend("obcecado-entrevista", "tiktok", "som",
          T("Meme \"ninguém perguntou, mas...\"", "\"Nobody asked, but...\" meme", "Meme \"nadie preguntó, pero...\"", "Mème \"personne n'a demandé...\""),
          T("Dublagem de um trecho de entrevista para mostrar sua obsessão por algo que ninguém liga. A trend com mais criadores na semana.", "Lip-sync to an interview clip about being obsessed with something nobody else cares about. The week's trend with the most creators.", "Doblaje para mostrar tu obsesión por algo.", "Doublage pour montrer ton obsession."),
          T("Escolha seu assunto no modelo Ninguém perguntou, mas... e coloque o áudio da trend no app.", "Set your topic in the Nobody asked template and add the trend audio in the app.", "Elige tu tema en el modelo y pon el audio.", "Choisis ton sujet et ajoute l'audio."),
          ["#meme", "#obcecado", "#humor"], "subindo", "obcecado", "doomsday interview meme"),
    trend("cesta-presente", "tiktok", "formato",
          T("Montando a cesta de presente", "Building a gift basket", "Armando la cesta de regalo", "Préparer un panier cadeau"),
          T("Vídeos montando cestas e caixas de presente item por item. Formato que dura até o Natal e funciona muito para lojas.", "Packing gift baskets item by item on camera. Lasts until Christmas and works great for shops.", "Armar cestas de regalo ítem por ítem.", "Remplir un panier cadeau article par article."),
          T("Filme de cima colocando um item por vez e use o modelo Monte o presente comigo.", "Film from above adding one item at a time with the Build the gift template.", "Graba desde arriba con el modelo.", "Filme du dessus avec le modèle."),
          ["#cestadepresente", "#presentedenatal", "#burrbasket"], "estavel", "monte-o-presente", "burr basket"),
    trend("como-soa-minha-vida", "tiktok", "som",
          T("\"Como minha vida soa quando eu saio de casa\"", "\"How my life sounds when I leave the house\"", "\"Cómo suena mi vida al salir de casa\"", "\"Le son de ma vie quand je sors\""),
          T("Som de cartão passando enquanto você mostra as compras de fim de ano. Lojas usam para mostrar os mais vendidos.", "A card-swipe sound while you show your holiday shopping. Shops use it for bestsellers.", "Sonido de tarjeta mientras muestras tus compras.", "Son de carte bancaire sur tes achats."),
          T("Um produto por batida com o modelo Como minha vida soa e o áudio original da trend.", "One product per beat with the How my life sounds template and the trend audio.", "Un producto por golpe con el modelo.", "Un produit par temps avec le modèle."),
          ["#compras", "#natal", "#tiktokshop"], "subindo", "som-da-minha-vida", "how my life sounds when i leave the house"),
    trend("protagonista", "tiktok", "som",
          T("\"Senti a conexão\" (energia de protagonista)", "\"Felt the bond\" (main character energy)", "\"Sentí la conexión\"", "\"J'ai senti le lien\""),
          T("Formato dramático e simples que transforma uma pessoa, um pet ou um momento comum em cena de filme.", "A simple dramatic format that turns a person, pet or ordinary moment into a movie scene.", "Convierte un momento común en escena de cine.", "Transforme un moment banal en scène de film."),
          T("Escolha quem merece o holofote e use o modelo Energia de protagonista.", "Pick who deserves the spotlight and use the Main character energy template.", "Elige al protagonista y usa el modelo.", "Choisis le héros et utilise le modèle."),
          ["#feltthebond", "#protagonista", "#cinematic"], "subindo", "protagonista", "felt the bond"),
    trend("arvore-rapida", "instagram", "formato",
          T("Árvore de Natal em cortes rápidos", "Fast-cut tree decorating", "Árbol de Navidad en cortes rápidos", "Sapin en coupes rapides"),
          T("Montagem da árvore em cima da hora em cortes rápidos até acender as luzes. Muito usado nos Reels com músicas natalinas.", "Last-minute tree decorating in fast cuts until the lights go on. Big on holiday Reels.", "Armar el árbol a última hora en cortes rápidos.", "Le sapin de dernière minute en coupes rapides."),
          T("Celular parado, um pedacinho a cada enfeite, e o modelo Árvore em 10 segundos.", "Phone still, a short clip after each ornament, with the Tree in 10 seconds template.", "Móvil fijo y el modelo Árbol en 10 segundos.", "Téléphone fixe et le modèle Sapin en 10 secondes."),
          ["#arvoredenatal", "#natal", "#decoracao"], "no-pico", "arvore-em-cortes", "decorando arvore de natal"),
]


def main():
    saida = sys.argv[1] if len(sys.argv) > 1 else "trends.json"
    with open(saida, "w", encoding="utf-8") as f:
        json.dump({"versao": 1, "atualizado": "2026-12-21", "trends": TRENDS}, f, ensure_ascii=False, separators=(",", ":"))
    print(len(TRENDS), "trends")


if __name__ == "__main__":
    main()
