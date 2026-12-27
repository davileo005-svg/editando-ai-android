#!/usr/bin/env python3
"""Gera trends.json (Radar de trends). Pesquisa de 27/12/2026: TikTok (principal), Instagram, YouTube Shorts e Kwai."""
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
    trend("nao-fiz-nada-ano", "tiktok", "formato",
          T("\"Não fiz quase nada esse ano\"", "\"Haven't done much this year\"", "\"No hice casi nada este año\"", "\"J'ai presque rien fait cette année\""),
          T("Você diz que o ano foi parado e desmente com um clipe comum de cada mês, um por batida. Vale até o dia 31.", "You say the year was uneventful, then prove it wrong with one ordinary clip per month. Good until Dec 31.", "Dices que no hiciste nada y lo desmientes con un clip por mes. Vale hasta el 31.", "Tu dis que l'année était vide et tu prouves le contraire, un clip par mois. Jusqu'au 31."),
          T("Separe 12 vídeos curtos do dia a dia, um de cada mês, e use o modelo Um dia qualquer em… Poste até o dia 31.", "Pick 12 short everyday clips, one per month, and use the A random day in… template. Post by Dec 31.", "Elige 12 clips, uno por mes, y usa el modelo Un día cualquiera en… Publica antes del 31.", "Choisis 12 clips, un par mois, et utilise le modèle. Poste avant le 31."),
          ["#retrospectiva2026", "#naofizmuito", "#2026"], "no-pico", "dia-qualquer", "haven't done much this year"),
    trend("um-dia-em", "instagram", "formato",
          T("\"Um dia aleatório em…\" mês a mês", "\"A random day in…\" month by month", "\"Un día cualquiera en…\"", "\"Un jour au hasard en…\""),
          T("A mesma retrospectiva nos Reels: 12 clipes de um segundo, cada um com \"um dia aleatório em janeiro\", \"em fevereiro\"… O som mais usado é Coming Up Roses.", "Same recap on Reels: 12 one-second clips captioned \"a random day in January\", and so on. Most used sound: Coming Up Roses.", "El mismo resumen en Reels: 12 clips de un segundo, uno por mes.", "Même rétro sur Reels : 12 clips d'une seconde, un par mois."),
          T("Use o modelo Um dia qualquer em… e, ao postar no Instagram, coloque o som da trend.", "Use the A random day in… template and add the trend sound when posting on Instagram.", "Usa el modelo y añade el sonido al publicar.", "Utilise le modèle et ajoute le son en publiant."),
          ["#umdiaaleatorio", "#recap2026", "#reels"], "no-pico", "dia-qualquer", "a random day in"),
    trend("retrospectiva-ano", "tiktok", "formato",
          T("Retrospectiva do ano", "Year recap", "Resumen del año", "Rétrospective de l'année"),
          T("Última semana do ano: o feed está cheio de retrospectivas, com uma foto por batida, rápido.", "Last week of the year: feeds are full of recaps, one photo per beat, fast.", "Última semana del año: resúmenes con una foto por golpe.", "Dernière semaine de l'année : rétros, une photo par beat."),
          T("Escolha 16 fotos na ordem do ano e use o modelo Dump do ano. Poste até o dia 31.", "Pick 16 photos in order and use the Year dump template. Post by Dec 31.", "Elige 16 fotos en orden y usa el modelo Dump del año.", "Choisis 16 photos dans l'ordre et utilise le modèle."),
          ["#retrospectiva2026", "#photodump", "#2026"], "no-pico", "dump-rapido", "retrospectiva 2026"),
    trend("desejo-2027", "tiktok", "formato",
          T("\"Qual seu desejo para 2027?\"", "\"What's your wish for 2027?\"", "\"¿Cuál es tu deseo para 2027?\"", "\"Ton vœu pour 2027 ?\""),
          T("A pergunta aparece com você olhando para a câmera e, no corte da batida, entram imagens do que você quer: viagem, carro, casa, vida tranquila. Mais de 200 criadores entraram na última semana.", "The question appears over you looking at the camera, then on the beat it cuts to what you want: travel, a car, a house, a calm life. 200+ creators joined last week.", "La pregunta contigo mirando a la cámara y, en el golpe, lo que quieres para el año.", "La question face caméra, puis sur le beat, ce que tu veux pour l'année."),
          T("Use o modelo Qual seu desejo pra 2027?: primeiro você, sério; depois 8 fotos do que você quer.", "Use the Your wish for 2027? template: you first, serious; then 8 photos of what you want.", "Usa el modelo: tú primero, serio; luego 8 fotos de lo que quieres.", "Utilise le modèle : toi d'abord, puis 8 photos de ce que tu veux."),
          ["#2027", "#desejo2027", "#anonovo"], "no-pico", "desejo-2027", "whats your wish for 2027"),
    trend("transicao-reveillon", "instagram", "formato",
          T("Transição do Réveillon", "New Year's Eve transition", "Transición de Nochevieja", "Transition du Nouvel An"),
          T("Mesmo lugar e mesmo gesto gravados em dois momentos: do jeito do dia a dia, mão na câmera, corte, e aparece o look da virada.", "Same spot and same gesture filmed twice: everyday look, hand on the lens, cut, and the party look appears.", "Mismo lugar y gesto en dos momentos: look diario, mano a la cámara y aparece el look de fiesta.", "Même endroit, même geste : look du quotidien, main sur l'objectif, coupe, et le look de fête."),
          T("Grave a primeira parte agora, terminando com a mão na câmera. No dia 31, volte ao mesmo lugar já pronto e comece tirando a mão. Use o modelo Eu dia 31.", "Film part one now, ending with your hand on the lens. On the 31st, same spot, dressed up, start by pulling your hand away. Use the Me on the 31st template.", "Graba la primera parte ahora y la segunda el 31, en el mismo lugar. Usa el modelo Yo el 31.", "Filme la première partie maintenant et la seconde le 31, au même endroit."),
          ["#reveillon", "#lookdereveillon", "#transicao"], "no-pico", "eu-dia-31", "new years eve transition"),
    trend("deixando-em-2026", "instagram", "formato",
          T("Coisas que vou deixar em 2026", "Things I'm leaving in 2026", "Cosas que dejo en 2026", "Ce que je laisse en 2026"),
          T("Título na tela e depois de 3 a 5 coisas que não vão para o ano novo, uma por corte. A última é uma piada ou uma pergunta.", "Title on screen, then 3 to 5 things you won't take into the new year, one per cut. The last is a joke or a question.", "Título y luego 3 a 5 cosas que no pasan al año nuevo, una por corte.", "Un titre puis 3 à 5 choses que tu laisses derrière toi, une par coupe."),
          T("Escreva o que fica e o que vem no modelo Fica em 2026 / vem pra 2027 e termine com uma pergunta para o público comentar.", "Write what stays and what comes in the Staying in 2026 template and end with a question.", "Escribe lo que se queda y lo que viene y termina con una pregunta.", "Écris ce qui reste et ce qui vient, et finis par une question."),
          ["#fimdeano", "#2026", "#anonovo"], "no-pico", "fica-em-2026", "things im leaving in 2026"),
    trend("ano-em-grade", "instagram", "formato",
          T("O ano em fotos numa página", "The year in a photo grid", "El año en una cuadrícula de fotos", "L'année en grille de photos"),
          T("Página branca com espaços para as fotos do ano, que vão entrando uma a uma até completar. Estilo álbum.", "A white page with slots for the year's photos, filling in one by one. Scrapbook style.", "Página blanca con fotos del año entrando una a una.", "Page blanche où les photos de l'année entrent une à une."),
          T("Escolha 6 fotos marcantes do ano e use o modelo Mural de 6 fotos.", "Pick 6 standout photos and use the 6 photo wall template.", "Elige 6 fotos y usa el modelo Mural de 6 fotos.", "Choisis 6 photos et utilise le modèle Mur de 6 photos."),
          ["#meuano", "#retrospectiva", "#photodump"], "no-pico", "mural-seis", "year in photos grid"),
    trend("camera-lenta", "tiktok", "som",
          T("Câmera lenta no meio da bagunça", "\"I'm With You\" slow motion", "Cámara lenta en medio del caos", "Ralenti au milieu du chaos"),
          T("Você parado, cantando em câmera lenta, enquanto tudo em volta se mexe rápido, com clima de clipe. Usa uma música antiga de rock pop em versão lenta.", "You stand still lip-syncing in slow motion while everything around moves fast, music-video style, over a slowed 2000s pop-rock song.", "Tú quieto en cámara lenta mientras todo se mueve rápido.", "Toi immobile au ralenti pendant que tout bouge vite."),
          T("Grave cantando bem devagar no meio de um lugar movimentado, acelere o vídeo e coloque o som da trend no TikTok.", "Film yourself singing very slowly in a busy place, speed it up, and add the trend sound in TikTok.", "Graba cantando lento en un lugar con movimiento y añade el sonido en TikTok.", "Filme-toi en chantant lentement dans un lieu animé et ajoute le son sur TikTok."),
          ["#slowmotion", "#imwithyou", "#clipe"], "no-pico", None, "im with you slow motion"),
    trend("slideshow-batida", "tiktok", "formato",
          T("Uma palavra por foto, na batida", "One-word-per-beat slideshow", "Una palabra por foto, al ritmo", "Un mot par photo, sur le beat"),
          T("Fotos trocando no ritmo de uma disco antiga, cada uma com uma palavra na tela. Usado para resumir viagem, amizade ou o ano.", "Photos switching on the beat of an old disco song, each with one word on screen. Used to sum up a trip, a friendship or the year.", "Fotos al ritmo de un disco antiguo, cada una con una palabra.", "Photos sur le beat d'un vieux disco, chacune avec un mot."),
          T("Escolha 6 fotos, troque as palavras do modelo Uma palavra por foto pelas suas e, se quiser, coloque o som da trend ao postar.", "Pick 6 photos, swap the words in the One word per photo template, and add the trend sound when posting.", "Elige 6 fotos y cambia las palabras del modelo.", "Choisis 6 photos et change les mots du modèle."),
          ["#slideshow", "#verao", "#fotos"], "subindo", "uma-palavra", "sunshine moonlight good times boogie slideshow"),
    trend("voce-conheceu", "tiktok", "formato",
          T("\"Você conheceu a… mas gosta da…\"", "\"You met… but you like…\"", "\"Tú conociste a… pero te gusta…\"", "\"Tu as connu… mais tu aimes…\""),
          T("Começou no TikTok em espanhol: duas cenas com um corte seco. Primeiro você do dia a dia com um nome, depois você arrumado com outro nome (o apelido do fim de semana).", "Started on Spanish-language TikTok: two shots, one hard cut. Everyday you with one name, then dressed-up you with another (the weekend nickname).", "Empezó en TikTok en español: tú normal con un nombre y luego arreglado con otro.", "Né sur le TikTok hispanophone : toi au quotidien avec un nom, puis apprêté avec un autre."),
          T("Grave uma cena simples e uma arrumado, no mesmo lugar, e escreva seus dois nomes no modelo De segunda a sexta / de sábado.", "Film one plain shot and one dressed up, same spot, and type your two names in the Monday to Friday / Saturday template.", "Graba una escena simple y una arreglado y escribe tus dos nombres en el modelo.", "Filme une scène simple et une apprêtée, et écris tes deux noms dans le modèle."),
          ["#antesedepois", "#look", "#transicao"], "subindo", "de-segunda-a-sexta", "tu conociste a sofia pero te gusta estrella"),
    trend("teve-uma-epoca", "tiktok", "som",
          T("\"Agora ele é o desencanado, mas teve uma época…\"", "\"Tries to act nonchalant\" throwback", "\"Ahora va de tranquilo, pero hubo una época…\"", "\"Il fait le détaché, mais il fut un temps…\""),
          T("Um vídeo de alguém fazendo pose de sério hoje e, no corte, uma foto antiga e constrangedora da mesma pessoa. Muito usado com irmãos e amigos.", "A clip of someone acting cool today, then a cut to an old, embarrassing photo of the same person. Big with siblings and friends.", "Alguien haciéndose el serio hoy y, en el corte, una foto vieja y graciosa.", "Quelqu'un qui fait le cool aujourd'hui, puis une vieille photo gênante."),
          T("Pegue um vídeo atual e a foto mais antiga que você tiver da pessoa e use o modelo Ele hoje / ele em 2014. O som é Famous, escolha no TikTok.", "Take a recent clip and the oldest photo you have of them and use the Him now / him in 2014 template. The sound is Famous; pick it in TikTok.", "Usa un video actual y la foto más vieja en el modelo Él hoy / él en 2014.", "Prends une vidéo récente et la plus vieille photo avec le modèle."),
          ["#irmaos", "#throwback", "#humor"], "subindo", "teve-uma-epoca", "nonchalant but there was a time"),
    trend("dois-tipos", "shorts", "formato",
          T("Dois tipos de pessoa", "Two types of people", "Dos tipos de personas", "Deux types de personnes"),
          T("Esquete de uns 10 segundos comparando dois jeitos de fazer a mesma coisa. Um do Natal passou de 50 milhões de visualizações nos Shorts.", "A ~10-second skit comparing two ways to do the same thing. A Christmas one passed 50 million views on Shorts.", "Sketch corto comparando dos formas de hacer algo.", "Sketch court comparant deux façons de faire."),
          T("Use o modelo Dois tipos de pessoa nas férias: uma foto em cima, outra embaixo, e troque as frases pelas suas.", "Use the Two types of people on vacation template: one photo on top, one below, and write your own lines.", "Usa el modelo: una foto arriba, otra abajo, y cambia las frases.", "Utilise le modèle : une photo en haut, une en bas."),
          ["#shorts", "#humor", "#doistipos"], "estavel", "dois-tipos-ferias", "two types of people"),
    trend("focado-sozinho", "tiktok", "som",
          T("\"Nessa cidade ninguém tá focado\"", "\"In this town nobody is locked in\"", "\"En esta ciudad nadie está enfocado\"", "\"Dans cette ville personne n'est concentré\""),
          T("Um bonequinho animado diz que é o único focado e puxa um grito de guerra. Passou de 1 bilhão de visualizações; segue forte, mas já passou do auge.", "A blocky cartoon says it's the only one locked in, then chants. Over 1 billion views; still strong but past its peak.", "Un muñeco dice que es el único enfocado. Más de mil millones de vistas.", "Un personnage dit être le seul concentré. Plus d'un milliard de vues."),
          T("Grave você treinando, estudando ou trabalhando e use o modelo Só a gente leva a sério. O som da trend você escolhe no TikTok.", "Film yourself training, studying or working and use the Nobody else is locked in template. Pick the sound in TikTok.", "Grábate entrenando o trabajando y usa el modelo.", "Filme-toi en train de bosser et utilise le modèle."),
          ["#lockedin", "#foco", "#disciplina"], "estavel", "so-a-gente", "in this town nobody is locked in"),
    trend("montagem-casal", "tiktok", "som",
          T("Montagem de casal \"My Moon My Man\"", "\"My Moon My Man\" couple montage", "Montaje de pareja \"My Moon My Man\"", "Montage de couple \"My Moon My Man\""),
          T("Montagens românticas e revelações de namoro com um cover calmo dessa música. É o som com mais visualizações da semana.", "Romantic montages and soft launches over a calm cover of this song. The most-viewed sound of the week.", "Montajes románticos con un cover tranquilo de esta canción.", "Montages romantiques sur une reprise douce de cette chanson."),
          T("Use o modelo Se eu pudesse voltar com 4 fotos do casal e coloque o som da trend ao postar.", "Use the If I could go back template with 4 couple photos and add the trend sound when posting.", "Usa el modelo Si pudiera volver con 4 fotos.", "Utilise le modèle avec 4 photos du couple."),
          ["#casal", "#mymoonmyman", "#softlaunch"], "estavel", "se-eu-pudesse", "my moon my man couple"),
    trend("preco-cheio", "shorts", "som",
          T("\"Ele quer pagar preço cheio\"", "\"He wanna pay full price\"", "\"Quiere pagar precio completo\"", "\"Il veut payer plein tarif\""),
          T("Áudio de um quadro de humor usado para comemorar uma situação cara ou boba como se fosse luxo. Está nos Shorts e no TikTok.", "Audio from a comedy sketch used to celebrate a pricey or silly situation as if it were luxury. On Shorts and TikTok.", "Audio de humor para celebrar algo caro como si fuera lujo.", "Audio d'un sketch pour fêter une situation chère comme du luxe."),
          T("Escreva a situação na tela, faça cara de orgulho e duble o áudio, que você escolhe no próprio app de postar.", "Write the situation on screen, look proud and lip-sync the audio, picked in the posting app.", "Escribe la situación y dobla el audio.", "Écris la situation et fais le playback."),
          ["#humor", "#shorts", "#meme"], "estavel", None, "he wanna pay full price"),
    trend("combinando", "tiktok", "som",
          T("\"Se não tão combinando, não tão juntos\"", "\"If y'all ain't matching\"", "\"Si no van combinados, no están juntos\"", "\"Si vous n'êtes pas assortis\""),
          T("Casal ou melhores amigos com roupas combinando, muitas vezes o pijama de fim de ano, dublando uma fala sobre isso. Formato novo da semana.", "A couple or best friends in matching outfits, often holiday pajamas, lip-syncing a line about it. New this week.", "Pareja o mejores amigos con ropa a juego, doblando una frase.", "Couple ou meilleurs amis en tenues assorties, en playback."),
          T("Combinem a roupa (vale pijama, camisa do time, a mesma cor), gravem lado a lado e coloquem o som da trend no TikTok.", "Match your outfits (pajamas, team shirts, same color), film side by side and add the sound in TikTok.", "Combinen la ropa, graben lado a lado y añadan el sonido.", "Assortissez vos tenues et ajoutez le son sur TikTok."),
          ["#casal", "#melhoresamigos", "#combinando"], "subindo", None, "if yall aint matching yall aint together"),
    trend("under-arrest", "tiktok", "desafio",
          T("Dança \"Under Arrest\"", "\"Under Arrest\" dance", "Baile \"Under Arrest\"", "Danse \"Under Arrest\""),
          T("Coreografia curta de k-pop: toque no boné, joelhos no ritmo, apito e termina congelado com os dedos apontando para a câmera. Milhares de vídeos novos por dia.", "A short K-pop routine: tip your cap, bounce, blow a whistle and freeze pointing at the lens. Thousands of new videos a day.", "Coreografía corta de k-pop que termina congelada apuntando a la cámara.", "Courte choré K-pop qui finit figée en pointant la caméra."),
          T("Aprenda o passo, grave com até 3 amigos e coloque o som da trend no TikTok.", "Learn the steps, film with up to 3 friends and add the sound in TikTok.", "Aprende el paso y graba con amigos.", "Apprends la choré et filme avec des amis."),
          ["#underarrest", "#danca", "#kpop"], "subindo", None, "under arrest dance"),
    trend("boom-clap", "tiktok", "som",
          T("Um passo por palma (\"Boom Clap\")", "One step per clap (\"Boom Clap\")", "Un paso por palmada", "Une étape par clap"),
          T("Versão acelerada de uma música pop: a cada palma aparece um passo de uma arrumação, maquiagem ou receita, até o resultado. É o som com mais vídeos da semana.", "Sped-up pop song: each clap shows one step of getting ready, makeup or a recipe, until the result. The sound with the most videos this week.", "Cada palmada muestra un paso hasta el resultado.", "Chaque clap montre une étape jusqu'au résultat."),
          T("Grave 4 ou 5 passos curtos e o resultado e use o modelo Espera o corte. O som você coloca no TikTok.", "Film 4 or 5 short steps and the result and use the Wait for it template. Add the sound in TikTok.", "Graba 4 o 5 pasos y el resultado con el modelo Espera el corte.", "Filme 4 ou 5 étapes et le résultat avec le modèle."),
          ["#boomclap", "#arrumese", "#antesedepois"], "subindo", "antes-do-corte", "boom clap"),
    trend("viagens-2026", "tiktok", "formato",
          T("Minhas viagens de 2026", "2026 Travel Wrapped", "Mis viajes de 2026", "Mes voyages 2026"),
          T("Resumo dos lugares que você visitou no ano, um por corte, às vezes com o mapa do caminho. Subindo no fim de dezembro.", "A recap of the places you visited this year, one per cut, sometimes with a route map. Rising in late December.", "Resumen de los lugares que visitaste, uno por corte.", "Récap des lieux visités, un par coupe."),
          T("Use o modelo 3 dias em… trocando os dias pelos lugares do seu ano, ou o modelo Três cenas para as melhores paisagens.", "Use the 3 days in… template with your year's places, or Three scenes for the best views.", "Usa el modelo 3 días en… con los lugares de tu año.", "Utilise le modèle 3 jours à… avec tes lieux."),
          ["#viagens2026", "#travelwrapped", "#viagem"], "subindo", "diario-de-viagem", "2026 travel wrapped"),
    trend("previsoes-2027", "instagram", "formato",
          T("Previsões para 2027", "2027 predictions", "Predicciones 2027", "Prédictions 2027"),
          T("Cada pessoa fala para a câmera uma previsão ou meta para o ano que vem, numa frase só. Muito usado por lojas e profissionais.", "Each person tells the camera one prediction or goal for next year, in one sentence. Popular with shops and pros.", "Cada persona dice una predicción para el próximo año.", "Chacun donne une prédiction pour l'an prochain."),
          T("Escreva 5 metas ou previsões curtas no modelo Metas pra 2027 e grave você no fundo.", "Write 5 short goals or predictions in the Goals for 2027 template with you in the background.", "Escribe 5 metas en el modelo Metas para 2027.", "Écris 5 objectifs dans le modèle."),
          ["#2027", "#previsoes2027", "#metas"], "estavel", "metas-2027", "2027 predictions"),
]


def main():
    saida = sys.argv[1] if len(sys.argv) > 1 else "trends.json"
    with open(saida, "w", encoding="utf-8") as f:
        json.dump({"versao": 1, "atualizado": "2026-12-27", "trends": TRENDS}, f, ensure_ascii=False, separators=(",", ":"))
    print(len(TRENDS), "trends")


if __name__ == "__main__":
    main()
