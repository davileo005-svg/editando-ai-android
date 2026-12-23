#!/usr/bin/env python3
"""Gera trends.json (Radar de trends). Pesquisa de 23/12/2026: TikTok (principal), Instagram, YouTube Shorts e Kwai."""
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
    trend("obcecado-entrevista", "tiktok", "som",
          T("Meme \"ninguém perguntou, mas...\"", "\"Nobody asked, but...\" meme", "Meme \"nadie preguntó, pero...\"", "Mème \"personne n'a demandé...\""),
          T("Dublagem de um trecho de entrevista para mostrar sua obsessão por algo que ninguém liga. A trend com mais criadores na semana.", "Lip-sync to an interview clip about being obsessed with something nobody else cares about. The week's trend with the most creators.", "Doblaje para mostrar tu obsesión por algo.", "Doublage pour montrer ton obsession."),
          T("Escolha seu assunto no modelo Ninguém perguntou, mas... e coloque o áudio da trend no app.", "Set your topic in the Nobody asked template and add the trend audio in the app.", "Elige tu tema en el modelo y pon el audio.", "Choisis ton sujet et ajoute l'audio."),
          ["#meme", "#obcecado", "#humor"], "no-pico", "obcecado", "doomsday interview meme"),
    trend("jingle-bell-funk", "tiktok", "desafio",
          T("Jingle Bell Rock versão funk brasileiro", "Jingle Bell Rock Brazil (funk) dance", "Jingle Bell Rock versión funk", "Jingle Bell Rock version funk brésilien"),
          T("Dança em grupo (até 3 pessoas) com gorro de Papai Noel no remix de funk. Uma das mais usadas de dezembro.", "Group dance (up to 3) in Santa hats to the Brazilian funk remix. One of December's biggest.", "Baile grupal con gorro navideño.", "Danse de groupe en bonnet de Noël."),
          T("Grave a dança no app do TikTok com o som original da trend; depois use o modelo Zoom na batida para uma versão com efeitos.", "Film it in TikTok with the trend sound; then use the Beat zoom template for an effects version.", "Grábalo con el sonido original.", "Filme avec le son original."),
          ["#jinglebellrock", "#funk", "#natal"], "no-pico", "zoom-batida", "jingle bell rock brazil dance"),
    trend("montagem-casal", "tiktok", "formato",
          T("Montagem de casal \"My Moon My Man\"", "\"My Moon My Man\" couple montage", "Montaje de pareja", "Montage de couple"),
          T("Montagens românticas de casal com cortes na batida. Ainda dá para gravar.", "Romantic couple montages cut on the beat. Still filmable.", "Montajes románticos al ritmo.", "Montages romantiques sur le beat."),
          T("Use o modelo Nosso filme ou Te amo em cada foto e coloque o som da trend no app.", "Use Our movie or Love in every photo and add the trend sound in the app.", "Usa Nuestra película y el sonido de la trend.", "Utilise Notre film et le son de la tendance."),
          ["#casal", "#mymoonmyman", "#amor"], "no-pico", "nosso-filme", "my moon my man couple"),
    trend("usando-estilizando", "tiktok", "formato",
          T("Usando vs Estilizando", "Wearing vs Styling", "Usando vs Estilizando", "Porter vs Styliser"),
          T("A mesma roupa duas vezes: primeiro básica, depois com acessórios, cabelo e camadas, no corte da batida.", "Same outfit twice: basic first, then accessorized on the beat drop.", "El mismo look: básico y luego con accesorios.", "La même tenue : basique puis accessoirisée."),
          T("Grave dois vídeos no mesmo lugar e pose. No segundo, capriche nos acessórios.", "Film two clips in the same spot and pose; go all out on the second.", "Graba dos clips en el mismo sitio.", "Filme deux clips au même endroit."),
          ["#wearingvsstyling", "#lookdodia", "#ootd"], "estavel", "usando-estilizando", "wearing vs styling"),
    trend("crescendo-juntos", "tiktok", "formato",
          T("Crescendo juntos (antes e agora)", "Losing our baby faces together", "Creciendo juntos", "Grandir ensemble"),
          T("Fotos de infância ou do começo da amizade/namoro intercaladas com fotos de agora. Em alta na semana de 14 a 20/12.", "Childhood or early photos alternated with recent ones. Big this week (Dec 14-20).", "Fotos antiguas y actuales intercaladas.", "Photos anciennes et récentes en alternance."),
          T("Escolha pares de fotos (antes/agora) das mesmas pessoas e use o modelo Crescendo juntos.", "Pick pairs of then/now photos of the same people.", "Elige pares de fotos antes/ahora.", "Choisis des paires avant/maintenant."),
          ["#crescendojuntos", "#antesedepois", "#amizade"], "estavel", "antes-agora", "losing our baby faces together"),
    trend("um-dia-em", "tiktok", "formato",
          T("\"Um dia aleatório em...\" mês a mês", "\"A random day in...\" month by month", "\"Un día cualquiera en...\"", "\"Un jour au hasard en...\""),
          T("Recap do ano mostrando um dia comum de cada mês. Funciona para pessoas e para negócios.", "Year recap with one ordinary day per month. Works for people and businesses.", "Resumen con un día común por mes.", "Rétro avec un jour ordinaire par mois."),
          T("Pegue um vídeo curto de cada mês e use o modelo Um dia comigo.", "Take one short clip per month and use the A day with me template.", "Un clip por mes con el modelo Un día conmigo.", "Un clip par mois avec le modèle."),
          ["#umdiaem", "#recap", "#vlog"], "estavel", "um-dia-comigo", "a random day in"),
    trend("olhar-desafio", "tiktok", "desafio",
          T("Desafio só com o olhar", "Eye acting challenge", "Reto solo con la mirada", "Défi du regard"),
          T("Passar três recados sem falar, só com os olhos (\"me ajuda\", \"que gato\", \"que chato\") e ver se o amigo ou parceiro entende.", "Convey three messages with only your eyes (\"help me\", \"he's cute\", \"he's annoying\") and see if your friend gets it.", "Tres mensajes solo con los ojos y ver si tu amigo entiende.", "Trois messages juste avec les yeux : ton ami comprend-il ?"),
          T("Grave bem perto do rosto, um olhar por cena, e use o modelo Só com o olhar.", "Film close to your face, one look per scene, with the Eyes only template.", "Graba cerca de la cara con el modelo Solo con la mirada.", "Filme de près avec le modèle Juste avec les yeux."),
          ["#eyetrend", "#desafio", "#casal"], "estavel", "so-com-olhar", "eye trend acting challenge"),
    trend("camera-girando", "tiktok", "formato",
          T("Câmera lenta girando em volta", "Slow-motion circling camera", "Cámara lenta girando", "Ralenti qui tourne"),
          T("Recriar clima de clipe: você parado na rua e a câmera dando a volta em câmera lenta, de preferência no meio de um momento caótico.", "Music-video vibe: you stand still in public while the camera circles you in slow motion, ideally mid-chaos.", "Tú quieto y la cámara girando en cámara lenta.", "Tu restes immobile, la caméra tourne au ralenti."),
          T("Peça para alguém andar em círculo com o celular e use o modelo Câmera girando (ele já deixa lento).", "Have someone walk around you with the phone and use the Spinning camera template (it slows it down).", "Que alguien gire con el móvil y usa el modelo.", "Quelqu'un tourne avec le téléphone, utilise le modèle."),
          ["#camerelenta", "#slowmotion", "#clipe"], "estavel", "camera-girando", "slow motion camera circling trend"),
    trend("arvore-rapida", "instagram", "formato",
          T("Árvore de Natal em cortes rápidos", "Fast-cut tree decorating", "Árbol de Navidad en cortes rápidos", "Sapin en coupes rapides"),
          T("Montagem da árvore em cima da hora em cortes rápidos até acender as luzes. Muito usado nos Reels com músicas natalinas.", "Last-minute tree decorating in fast cuts until the lights go on. Big on holiday Reels.", "Armar el árbol a última hora en cortes rápidos.", "Le sapin de dernière minute en coupes rapides."),
          T("Celular parado, um pedacinho a cada enfeite, e o modelo Árvore em 10 segundos.", "Phone still, a short clip after each ornament, with the Tree in 10 seconds template.", "Móvil fijo y el modelo Árbol en 10 segundos.", "Téléphone fixe et le modèle Sapin en 10 secondes."),
          ["#arvoredenatal", "#natal", "#decoracao"], "estavel", "arvore-em-cortes", "decorando arvore de natal"),
    trend("cesta-presente", "tiktok", "formato",
          T("Montando a cesta de presente", "Building a gift basket", "Armando la cesta de regalo", "Préparer un panier cadeau"),
          T("Vídeos montando cestas e caixas de presente item por item. Formato que dura até o Natal e funciona muito para lojas.", "Packing gift baskets item by item on camera. Lasts until Christmas and works great for shops.", "Armar cestas de regalo ítem por ítem.", "Remplir un panier cadeau article par article."),
          T("Filme de cima colocando um item por vez e use o modelo Monte o presente comigo.", "Film from above adding one item at a time with the Build the gift template.", "Graba desde arriba con el modelo.", "Filme du dessus avec le modèle."),
          ["#cestadepresente", "#presentedenatal", "#burrbasket"], "estavel", "monte-o-presente", "burr basket"),
    trend("deixando-em-2026", "instagram", "formato",
          T("Coisas que vou deixar em 2026", "Things I'm leaving in 2026", "Cosas que dejo en 2026", "Ce que je laisse en 2026"),
          T("Título na tela e depois de 3 a 6 coisas que não vão para o ano novo, uma por corte. A última é uma piada ou uma pergunta. Apareceu em 18/12 e está crescendo nos Reels.", "Title on screen, then 3 to 6 things you won't take into the new year, one per cut. The last one is a joke or a question. Spotted Dec 18 and growing on Reels.", "Título y luego 3 a 6 cosas que no pasan al año nuevo, una por corte. La última es una broma.", "Un titre puis 3 à 6 choses que tu laisses derrière toi, une par coupe. La dernière est une blague."),
          T("Escreva 4 coisas que você vai largar no modelo Fica em 2026 e termine com uma pergunta para o público comentar.", "Write 4 things you're dropping in the Stays in 2026 template and end with a question for comments.", "Escribe 4 cosas en el modelo y termina con una pregunta.", "Écris 4 choses dans le modèle et finis par une question."),
          ["#fimdeano", "#2026", "#anonovo"], "subindo", "fica-em-2026", "things im leaving in 2026"),
    trend("transicao-reveillon", "instagram", "formato",
          T("Transição do Réveillon", "New Year's Eve transition", "Transición de Nochevieja", "Transition du Nouvel An"),
          T("Mesmo lugar e mesmo gesto gravados em dois momentos: primeiro do jeito do dia a dia, aponta para a câmera, corta, e aparece o look da festa.", "Same spot and same gesture filmed twice: everyday look, point at the camera, cut, and the party look appears.", "Mismo lugar y gesto en dos momentos: look diario, señalas la cámara y aparece el look de fiesta.", "Même endroit, même geste : look du quotidien, tu pointes la caméra, coupe, et le look de fête."),
          T("Marque onde fica o celular. Grave a primeira parte antes de se arrumar e a segunda já pronto, começando pelo mesmo gesto. Use o modelo Transição da virada.", "Mark the phone spot. Film part one before getting ready and part two dressed up, starting from the same gesture. Use the Party transition template.", "Marca dónde va el móvil y usa el modelo Transición de fiesta.", "Marque l'emplacement du téléphone et utilise le modèle Transition de fête."),
          ["#reveillon", "#lookdereveillon", "#transicao"], "subindo", "transicao-da-virada", "new years eve transition"),
    trend("ano-em-grade", "instagram", "formato",
          T("O ano em 12 fotos", "The year in a photo grid", "El año en 12 fotos", "L'année en 12 photos"),
          T("Uma foto por mês entrando grande na tela, com legenda de máquina de escrever, até o ano inteiro aparecer. Estilo álbum de recortes.", "One photo per month popping in big with typewriter captions until the whole year is there. Scrapbook style.", "Una foto por mes con texto de máquina de escribir, estilo álbum.", "Une photo par mois, légende machine à écrire, style album."),
          T("Escolha 12 fotos, uma de cada mês, em ordem, e use o modelo Meu ano em 12 fotos.", "Pick 12 photos, one per month, in order, and use the My year in 12 photos template.", "Elige 12 fotos en orden y usa el modelo.", "Choisis 12 photos dans l'ordre et utilise le modèle."),
          ["#retrospectiva", "#meuano", "#photodump"], "subindo", "ano-em-12-fotos", "year in photos scrapbook"),
    trend("previsoes-2027", "instagram", "formato",
          T("Previsões para 2027", "2027 predictions", "Predicciones 2027", "Prédictions 2027"),
          T("Cada pessoa fala para a câmera uma previsão para o ano que vem, numa frase só. Muito usado por profissionais e lojas.", "Each person tells the camera one prediction for next year in a single sentence. Popular with pros and shops.", "Cada persona dice una predicción para el próximo año.", "Chacun donne une prédiction pour l'an prochain."),
          T("Grave todo mundo no mesmo lugar, uma frase cada, e use o modelo Minhas previsões.", "Film everyone in the same spot, one sentence each, with the My predictions template.", "Graba a todos en el mismo lugar con el modelo.", "Filme tout le monde au même endroit avec le modèle."),
          ["#2027", "#previsoes", "#anonovo"], "subindo", "previsoes", "2027 predictions"),
    trend("todo-mundo-menos-nos", "tiktok", "formato",
          T("Série dos amigos numerados", "Numbered friends series", "Serie de amigos numerados", "Série des amis numérotés"),
          T("Fotos ou vídeos de você e dos amigos, um por vez, com um número que vai subindo a cada um. Formato novo, apareceu por volta de 13/12 e já é dos mais usados da semana.", "Photos or clips of you and your friends, one at a time, with a number counting up for each. New format, spotted around Dec 13 and already among the week's most used.", "Fotos de ti y tus amigos, uno por vez, con un número que sube.", "Photos de toi et tes amis, un par un, avec un numéro qui monte."),
          T("Uma foto de cada amigo, na ordem, no modelo Meu bonde. Coloque o som da trend direto no TikTok.", "One photo per friend, in order, in the My crew template. Add the trend sound in TikTok.", "Una foto por amigo con el modelo Mi grupo.", "Une photo par ami avec le modèle Ma bande."),
          ["#amigos", "#bonde", "#friends"], "subindo", "meu-bonde", "in this town everybody's easy except me and my bros"),
    trend("preco-cheio", "shorts", "som",
          T("\"Ele quer pagar preço cheio\"", "\"He wanna pay full price\"", "\"Quiere pagar precio completo\"", "\"Il veut payer plein tarif\""),
          T("Áudio de um quadro de humor usado para comemorar situações caras ou inconvenientes como se fossem luxo. Está nos Shorts e no TikTok em dezembro.", "Audio from a comedy sketch used to celebrate expensive or inconvenient situations as if they were luxury. On Shorts and TikTok in December.", "Audio de humor para celebrar situaciones caras como si fueran lujo.", "Audio d'un sketch pour fêter les situations chères comme du luxe."),
          T("Mostre a situação no modelo Preço cheio e coloque o áudio da trend na hora de postar.", "Show the situation in the Full price template and add the trend audio when posting.", "Muestra la situación con el modelo Precio completo.", "Montre la situation avec le modèle Plein tarif."),
          ["#humor", "#shorts", "#meme"], "subindo", "preco-cheio", "he wanna pay full price"),
    trend("imite-o-macaco", "tiktok", "desafio",
          T("Imite a pose do bichinho", "Copy the Monkey challenge", "Imita la pose del peluche", "Imite la pose de la peluche"),
          T("Alguém joga um bichinho de pelúcia (ou o duende de Natal), ele cai de um jeito e a pessoa tem que imitar a pose na hora. Bom para família e amigos.", "Someone tosses a plush toy (or the Christmas elf), it lands in a pose, and you have to copy it instantly. Great for family and friends.", "Alguien lanza un peluche y hay que imitar cómo cae.", "On lance une peluche et il faut imiter sa pose."),
          T("Grave o arremesso e depois a pessoa imitando, no modelo Imite a pose. Repita três rodadas.", "Film the toss, then the person copying, in the Copy the pose template. Do three rounds.", "Graba el lanzamiento y la imitación con el modelo.", "Filme le lancer puis l'imitation avec le modèle."),
          ["#copythemonkey", "#desafio", "#familia"], "subindo", "imite-a-pose", "copy the monkey challenge"),
    trend("mente-a-mil", "tiktok", "som",
          T("Pensando demais numa frase", "\"Paid me no mind\" overthinking", "Pensar demasiado una frase", "Trop réfléchir à une phrase"),
          T("A mesma frase repetida várias vezes, mudando a ênfase de palavra em palavra, para mostrar que você ficou remoendo o que alguém disse.", "The same line repeated, stressing a different word each time, to show you're overanalyzing what someone said.", "La misma frase repetida cambiando el énfasis.", "La même phrase répétée en changeant l'accent."),
          T("Escreva a frase no modelo Fiquei pensando: ele destaca uma palavra diferente a cada batida.", "Type the line in the Overthinking template: it highlights a different word each beat.", "Escribe la frase en el modelo.", "Écris la phrase dans le modèle."),
          ["#overthinking", "#pov", "#humor"], "subindo", "fiquei-pensando", "paid me no mind overthinking"),
    trend("reset-janeiro", "tiktok", "tema",
          T("Reset de janeiro", "January reset", "Reset de enero", "Reset de janvier"),
          T("Conteúdo de recomeço para o ano novo: rotina, treino, organização da casa e das finanças. Marcas e criadores já estão preparando para a primeira semana de janeiro.", "Fresh-start content for the new year: routines, workouts, home and money organizing. Brands and creators are already prepping for the first week of January.", "Contenido de nuevo comienzo: rutina, ejercicio, organización.", "Contenu de nouveau départ : routine, sport, organisation."),
          T("Grave 4 pequenas mudanças da sua rotina e use o modelo Reset de janeiro.", "Film 4 small routine changes and use the January reset template.", "Graba 4 cambios de rutina con el modelo.", "Filme 4 petits changements avec le modèle."),
          ["#resetdejaneiro", "#anonovo", "#rotina"], "subindo", "reset-de-janeiro", "january reset"),
]


def main():
    saida = sys.argv[1] if len(sys.argv) > 1 else "trends.json"
    with open(saida, "w", encoding="utf-8") as f:
        json.dump({"versao": 1, "atualizado": "2026-12-23", "trends": TRENDS}, f, ensure_ascii=False, separators=(",", ":"))
    print(len(TRENDS), "trends")


if __name__ == "__main__":
    main()
