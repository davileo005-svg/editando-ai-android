#!/usr/bin/env python3
"""Gera trends.json (Radar de trends). Pesquisa de 25/12/2026: TikTok (principal), Instagram, YouTube Shorts e Kwai."""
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
    trend("nao-fiz-nada-ano", "tiktok", "formato",
          T("\"Não fiz quase nada esse ano\"", "\"Haven't done much this year\"", "\"No hice casi nada este año\"", "\"J'ai presque rien fait cette année\""),
          T("Você escreve que o ano foi parado e desmente com um clipe comum de cada mês. Vale até o dia 31.", "You say the year was uneventful, then prove it wrong with one ordinary clip per month. Good until Dec 31.", "Dices que no hiciste nada y lo desmientes con un clip por mes.", "Tu dis que l'année était vide et tu prouves le contraire, un clip par mois."),
          T("Separe 12 clipes do dia a dia (um por mês) e use o modelo Não fiz nada esse ano (só que não). Poste até o dia 31.", "Pick 12 everyday clips (one per month) and use the Didn't do much template. Post by Dec 31.", "Elige 12 clips, uno por mes, y publica antes del 31.", "Choisis 12 clips, un par mois, et poste avant le 31."),
          ["#retrospectiva2026", "#fimdeano", "#2026"], "no-pico", "fiz-nada-so-que-nao", "haven't done much this year"),
    trend("um-dia-em", "tiktok", "formato",
          T("\"Um dia aleatório em...\" mês a mês", "\"A random day in...\" month by month", "\"Un día cualquiera en...\"", "\"Un jour au hasard en...\""),
          T("Recap do ano mostrando um dia comum de cada mês. Funciona para pessoas e para negócios.", "Year recap with one ordinary day per month. Works for people and businesses.", "Resumen con un día común por mes.", "Rétro avec un jour ordinaire par mois."),
          T("Pegue um vídeo curto de cada mês e use o modelo Um dia comigo.", "Take one short clip per month and use the A day with me template.", "Un clip por mes con el modelo Un día conmigo.", "Un clip par mois avec le modèle."),
          ["#umdiaem", "#recap", "#vlog"], "no-pico", "um-dia-comigo", "a random day in"),
    trend("focado-sozinho", "tiktok", "som",
          T("\"Nessa cidade ninguém tá focado\"", "\"In this town nobody is locked in\"", "\"En esta ciudad nadie está enfocado\"", "\"Dans cette ville personne n'est concentré\""),
          T("Um bonequinho animado diz que é o único focado da cidade e começa um grito de guerra. A galera põe por cima de vídeos treinando, estudando ou trabalhando enquanto todo mundo está de folga.", "A blocky cartoon says it's the only one locked in, then chants. People put it over clips of themselves grinding while everyone else is off.", "Un muñeco dice que es el único enfocado; se usa sobre clips trabajando.", "Un personnage dit être le seul concentré ; on le met sur des clips de travail."),
          T("Grave você no corre e use o modelo Só eu focado. Para o som da trend, exporte sem música e escolha o som no TikTok.", "Film yourself grinding and use the Only one locked in template. For the trend sound, export without music and pick it in TikTok.", "Grábate trabajando y usa el modelo Solo yo enfocado.", "Filme-toi en train de bosser avec le modèle Le seul concentré."),
          ["#lockedin", "#foco", "#disciplina"], "no-pico", "modo-foco", "in this town nobody is locked in"),
    trend("preco-cheio", "shorts", "som",
          T("\"Ele quer pagar preço cheio\"", "\"He wanna pay full price\"", "\"Quiere pagar precio completo\"", "\"Il veut payer plein tarif\""),
          T("Áudio de um quadro de humor usado para comemorar situações caras ou inconvenientes como se fossem luxo. Está nos Shorts e no TikTok em dezembro.", "Audio from a comedy sketch used to celebrate expensive or inconvenient situations as if they were luxury. On Shorts and TikTok in December.", "Audio de humor para celebrar situaciones caras como si fueran lujo.", "Audio d'un sketch pour fêter les situations chères comme du luxe."),
          T("Mostre a situação no modelo Preço cheio e coloque o áudio da trend na hora de postar.", "Show the situation in the Full price template and add the trend audio when posting.", "Muestra la situación con el modelo Precio completo.", "Montre la situation avec le modèle Plein tarif."),
          ["#humor", "#shorts", "#meme"], "no-pico", "preco-cheio", "he wanna pay full price"),
    trend("montagem-casal", "tiktok", "formato",
          T("Montagem de casal \"My Moon My Man\"", "\"My Moon My Man\" couple montage", "Montaje de pareja", "Montage de couple"),
          T("Montagens românticas de casal com cortes na batida. Ainda dá para gravar.", "Romantic couple montages cut on the beat. Still filmable.", "Montajes románticos al ritmo.", "Montages romantiques sur le beat."),
          T("Use o modelo Nosso filme ou Te amo em cada foto e coloque o som da trend no app.", "Use Our movie or Love in every photo and add the trend sound in the app.", "Usa Nuestra película y el sonido de la trend.", "Utilise Notre film et le son de la tendance."),
          ["#casal", "#mymoonmyman", "#amor"], "no-pico", "soft-launch", "my moon my man couple"),
    trend("deixando-em-2026", "instagram", "formato",
          T("Coisas que vou deixar em 2026", "Things I'm leaving in 2026", "Cosas que dejo en 2026", "Ce que je laisse en 2026"),
          T("Título na tela e depois de 3 a 6 coisas que não vão para o ano novo, uma por corte. A última é uma piada ou uma pergunta. Apareceu em 18/12 e está crescendo nos Reels.", "Title on screen, then 3 to 6 things you won't take into the new year, one per cut. The last one is a joke or a question. Spotted Dec 18 and growing on Reels.", "Título y luego 3 a 6 cosas que no pasan al año nuevo, una por corte. La última es una broma.", "Un titre puis 3 à 6 choses que tu laisses derrière toi, une par coupe. La dernière est une blague."),
          T("Escreva 4 coisas que você vai largar no modelo Fica em 2026 e termine com uma pergunta para o público comentar.", "Write 4 things you're dropping in the Stays in 2026 template and end with a question for comments.", "Escribe 4 cosas en el modelo y termina con una pregunta.", "Écris 4 choses dans le modèle et finis par une question."),
          ["#fimdeano", "#2026", "#anonovo"], "no-pico", "fica-em-2026", "things im leaving in 2026"),
    trend("transicao-reveillon", "instagram", "formato",
          T("Transição do Réveillon", "New Year's Eve transition", "Transición de Nochevieja", "Transition du Nouvel An"),
          T("Mesmo lugar e mesmo gesto gravados em dois momentos: primeiro do jeito do dia a dia, aponta para a câmera, corta, e aparece o look da festa.", "Same spot and same gesture filmed twice: everyday look, point at the camera, cut, and the party look appears.", "Mismo lugar y gesto en dos momentos: look diario, señalas la cámara y aparece el look de fiesta.", "Même endroit, même geste : look du quotidien, tu pointes la caméra, coupe, et le look de fête."),
          T("Marque onde fica o celular. Grave a primeira parte antes de se arrumar e a segunda já pronto, começando pelo mesmo gesto. Use o modelo Transição da virada.", "Mark the phone spot. Film part one before getting ready and part two dressed up, starting from the same gesture. Use the Party transition template.", "Marca dónde va el móvil y usa el modelo Transición de fiesta.", "Marque l'emplacement du téléphone et utilise le modèle Transition de fête."),
          ["#reveillon", "#lookdereveillon", "#transicao"], "no-pico", "transicao-da-virada", "new years eve transition"),
    trend("ano-em-grade", "instagram", "formato",
          T("O ano em 12 fotos", "The year in a photo grid", "El año en 12 fotos", "L'année en 12 photos"),
          T("Uma foto por mês entrando grande na tela, com legenda de máquina de escrever, até o ano inteiro aparecer. Estilo álbum de recortes.", "One photo per month popping in big with typewriter captions until the whole year is there. Scrapbook style.", "Una foto por mes con texto de máquina de escribir, estilo álbum.", "Une photo par mois, légende machine à écrire, style album."),
          T("Escolha 12 fotos, uma de cada mês, em ordem, e use o modelo Meu ano em 12 fotos.", "Pick 12 photos, one per month, in order, and use the My year in 12 photos template.", "Elige 12 fotos en orden y usa el modelo.", "Choisis 12 photos dans l'ordre et utilise le modèle."),
          ["#retrospectiva", "#meuano", "#photodump"], "no-pico", "ano-em-12-fotos", "year in photos scrapbook"),
    trend("desejo-2027", "tiktok", "formato",
          T("Qual seu desejo para 2027?", "What's your wish for 2027?", "¿Cuál es tu deseo para 2027?", "Ton vœu pour 2027 ?"),
          T("A pergunta aparece na tela e, no corte da batida, entra o que a pessoa quer para o ano: viagem, dinheiro, vida tranquila. Começando agora.", "The question appears on screen, then on the beat drop you show what you want for the year: travel, money, a calm life. Just starting.", "La pregunta en pantalla y, en el golpe, lo que quieres para el año.", "La question à l'écran, puis sur le beat, ce que tu veux pour l'année."),
          T("Use o modelo Meu desejo para 2027: grave você olhando para a câmera e depois coloque fotos do que você quer.", "Use the My wish template: film yourself looking at the camera, then add photos of what you want.", "Usa el modelo Mi deseo: tú y luego fotos de lo que quieres.", "Utilise le modèle Mon vœu : toi, puis des photos de ce que tu veux."),
          ["#2027", "#anonovo", "#desejos"], "subindo", "meu-desejo", "wish for 2027"),
    trend("slideshow-batida", "tiktok", "formato",
          T("Slideshow com uma palavra por batida", "One-word-per-beat slideshow", "Slideshow con una palabra por golpe", "Diaporama un mot par beat"),
          T("Fotos trocando no ritmo da música, cada uma com uma palavra da letra ou da frase na tela. Formato novo subindo nesta semana.", "Photos switching on the beat, each with one word on screen. A new format rising this week.", "Fotos al ritmo, cada una con una palabra.", "Photos sur le beat, chacune avec un mot."),
          T("Escolha 7 fotos, escreva sua frase no modelo Uma palavra por batida (uma palavra em cada campo) e pronto.", "Pick 7 photos and type your line in the One word per beat template, one word per field.", "Elige 7 fotos y escribe tu frase, una palabra por campo.", "Choisis 7 photos et écris ta phrase, un mot par champ."),
          ["#slideshow", "#fotos", "#capcut"], "subindo", "palavra-por-batida", "sunshine moonlight good times boogie slideshow"),
    trend("todo-mundo-menos-nos", "tiktok", "formato",
          T("Série dos amigos numerados", "Numbered friends series", "Serie de amigos numerados", "Série des amis numérotés"),
          T("Fotos ou vídeos de você e dos amigos, um por vez, com um número que vai subindo a cada um. Formato novo, apareceu por volta de 13/12 e já é dos mais usados da semana.", "Photos or clips of you and your friends, one at a time, with a number counting up for each. New format, spotted around Dec 13 and already among the week's most used.", "Fotos de ti y tus amigos, uno por vez, con un número que sube.", "Photos de toi et tes amis, un par un, avec un numéro qui monte."),
          T("Uma foto de cada amigo, na ordem, no modelo Meu bonde. Coloque o som da trend direto no TikTok.", "One photo per friend, in order, in the My crew template. Add the trend sound in TikTok.", "Una foto por amigo con el modelo Mi grupo.", "Une photo par ami avec le modèle Ma bande."),
          ["#amigos", "#bonde", "#friends"], "subindo", "meu-bonde", "in this town everybody's easy except me and my bros"),
    trend("falhar-tentando", "instagram", "som",
          T("\"Se você não erra, nem está tentando\"", "\"If you don't fail, you're not even trying\"", "\"Si no fallas, ni lo estás intentando\"", "\"Si tu ne rates pas, tu n'essaies pas\""),
          T("Um discurso curto aparece na tela aos poucos sobre clipes de trabalho dando errado, e a última frase cai no resultado pronto. Muito usado por quem mostra bastidores de serviço.", "A short speech appears on screen a few words at a time over clips of work going wrong; the last line lands on the finished result. Popular with service pros.", "Frase poco a poco sobre errores y el resultado al final.", "Phrase qui apparaît sur des ratés puis le résultat final."),
          T("Junte 3 clipes do processo bagunçado e um do resultado. Use o modelo Errei até acertar e segure o final por 2 segundos.", "Gather 3 messy process clips and one of the result. Use the Failed until it worked template and hold the end for 2 seconds.", "Junta 3 clips del proceso y uno del resultado.", "Réunis 3 clips du processus et un du résultat."),
          ["#bastidores", "#empreendedor", "#processo"], "subindo", "tentativa-e-erro", "if you don't fail you're not even trying"),
    trend("dois-tipos", "shorts", "formato",
          T("Dois tipos de pessoa", "Two types of people", "Dos tipos de personas", "Deux types de personnes"),
          T("Esquete de uns 10 segundos comparando dois jeitos de fazer a mesma coisa, como abrir presente com cuidado ou rasgando tudo. Está entre os Shorts mais vistos da semana do Natal.", "A ~10-second skit comparing two ways to do the same thing, like carefully opening a gift vs ripping it. Among the most-watched Shorts of Christmas week.", "Sketch corto comparando dos formas de hacer algo.", "Sketch court comparant deux façons de faire."),
          T("Escreva a situação e os dois tipos no modelo Dois tipos de pessoa e interprete os dois você mesmo.", "Type the situation and both types in the Two types template and play both yourself.", "Escribe la situación y haz los dos tipos.", "Écris la situation et joue les deux types."),
          ["#shorts", "#humor", "#doistipos"], "subindo", "dois-tipos", "two types of people"),
    trend("reset-janeiro", "tiktok", "tema",
          T("Reset de janeiro", "January reset", "Reset de enero", "Reset de janvier"),
          T("Conteúdo de recomeço para o ano novo: rotina, treino, organização da casa e das finanças. Marcas e criadores já estão preparando para a primeira semana de janeiro.", "Fresh-start content for the new year: routines, workouts, home and money organizing. Brands and creators are already prepping for the first week of January.", "Contenido de nuevo comienzo: rutina, ejercicio, organización.", "Contenu de nouveau départ : routine, sport, organisation."),
          T("Grave 4 pequenas mudanças da sua rotina e use o modelo Reset de janeiro.", "Film 4 small routine changes and use the January reset template.", "Graba 4 cambios de rutina con el modelo.", "Filme 4 petits changements avec le modèle."),
          ["#resetdejaneiro", "#anonovo", "#rotina"], "subindo", "reset-de-janeiro", "january reset"),
    trend("previsoes-2027", "instagram", "formato",
          T("Previsões para 2027", "2027 predictions", "Predicciones 2027", "Prédictions 2027"),
          T("Cada pessoa fala para a câmera uma previsão para o ano que vem, numa frase só. Muito usado por profissionais e lojas.", "Each person tells the camera one prediction for next year in a single sentence. Popular with pros and shops.", "Cada persona dice una predicción para el próximo año.", "Chacun donne une prédiction pour l'an prochain."),
          T("Grave todo mundo no mesmo lugar, uma frase cada, e use o modelo Minhas previsões.", "Film everyone in the same spot, one sentence each, with the My predictions template.", "Graba a todos en el mismo lugar con el modelo.", "Filme tout le monde au même endroit avec le modèle."),
          ["#2027", "#previsoes", "#anonovo"], "estavel", "previsoes", "2027 predictions"),
    trend("mente-a-mil", "tiktok", "som",
          T("Pensando demais numa frase", "\"Paid me no mind\" overthinking", "Pensar demasiado una frase", "Trop réfléchir à une phrase"),
          T("A mesma frase repetida várias vezes, mudando a ênfase de palavra em palavra, para mostrar que você ficou remoendo o que alguém disse.", "The same line repeated, stressing a different word each time, to show you're overanalyzing what someone said.", "La misma frase repetida cambiando el énfasis.", "La même phrase répétée en changeant l'accent."),
          T("Escreva a frase no modelo Fiquei pensando: ele destaca uma palavra diferente a cada batida.", "Type the line in the Overthinking template: it highlights a different word each beat.", "Escribe la frase en el modelo.", "Écris la phrase dans le modèle."),
          ["#overthinking", "#pov", "#humor"], "estavel", "fiquei-pensando", "paid me no mind overthinking"),
    trend("imite-o-macaco", "tiktok", "desafio",
          T("Imite a pose do bichinho", "Copy the Monkey challenge", "Imita la pose del peluche", "Imite la pose de la peluche"),
          T("Alguém joga um bichinho de pelúcia (ou o duende de Natal), ele cai de um jeito e a pessoa tem que imitar a pose na hora. Bom para família e amigos.", "Someone tosses a plush toy (or the Christmas elf), it lands in a pose, and you have to copy it instantly. Great for family and friends.", "Alguien lanza un peluche y hay que imitar cómo cae.", "On lance une peluche et il faut imiter sa pose."),
          T("Grave o arremesso e depois a pessoa imitando, no modelo Imite a pose. Repita três rodadas.", "Film the toss, then the person copying, in the Copy the pose template. Do three rounds.", "Graba el lanzamiento y la imitación con el modelo.", "Filme le lancer puis l'imitation avec le modèle."),
          ["#copythemonkey", "#desafio", "#familia"], "estavel", "imite-a-pose", "copy the monkey challenge"),
    trend("crescendo-juntos", "tiktok", "formato",
          T("Crescendo juntos (antes e agora)", "Losing our baby faces together", "Creciendo juntos", "Grandir ensemble"),
          T("Fotos de infância ou do começo da amizade/namoro intercaladas com fotos de agora. Em alta na semana de 14 a 20/12.", "Childhood or early photos alternated with recent ones. Big this week (Dec 14-20).", "Fotos antiguas y actuales intercaladas.", "Photos anciennes et récentes en alternance."),
          T("Escolha pares de fotos (antes/agora) das mesmas pessoas e use o modelo Crescendo juntos.", "Pick pairs of then/now photos of the same people.", "Elige pares de fotos antes/ahora.", "Choisis des paires avant/maintenant."),
          ["#crescendojuntos", "#antesedepois", "#amizade"], "estavel", "antes-agora", "losing our baby faces together"),
    trend("camera-girando", "tiktok", "formato",
          T("Câmera lenta girando em volta", "Slow-motion circling camera", "Cámara lenta girando", "Ralenti qui tourne"),
          T("Recriar clima de clipe: você parado na rua e a câmera dando a volta em câmera lenta, de preferência no meio de um momento caótico.", "Music-video vibe: you stand still in public while the camera circles you in slow motion, ideally mid-chaos.", "Tú quieto y la cámara girando en cámara lenta.", "Tu restes immobile, la caméra tourne au ralenti."),
          T("Peça para alguém andar em círculo com o celular e use o modelo Câmera girando (ele já deixa lento).", "Have someone walk around you with the phone and use the Spinning camera template (it slows it down).", "Que alguien gire con el móvil y usa el modelo.", "Quelqu'un tourne avec le téléphone, utilise le modèle."),
          ["#camerelenta", "#slowmotion", "#clipe"], "estavel", "camera-girando", "slow motion camera circling trend"),
]


def main():
    saida = sys.argv[1] if len(sys.argv) > 1 else "trends.json"
    with open(saida, "w", encoding="utf-8") as f:
        json.dump({"versao": 1, "atualizado": "2026-12-25", "trends": TRENDS}, f, ensure_ascii=False, separators=(",", ":"))
    print(len(TRENDS), "trends")


if __name__ == "__main__":
    main()
