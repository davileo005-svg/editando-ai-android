#!/usr/bin/env python3
"""Gera trends.json (Radar de trends). Pesquisa de 31/12/2026: TikTok (principal), Instagram, YouTube Shorts e Kwai."""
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
    trend("pronto-pra-2027", "tiktok", "formato",
          T("\"2026: obrigado pelas lições / 2027: tô pronto\"", "\"2026: thanks for the lessons / 2027: I am ready\"", "\"2026: gracias por las lecciones / 2027: estoy listo\"", "\"2026 : merci pour les leçons / 2027 : je suis prêt\""),
          T("Duas metades cortadas na batida: você cansado, de moletom e com luz apagada, depois arrumado e com luz quente andando para a câmera. Está no topo das listas de ano novo.", "Two halves cut on the beat: you tired in a hoodie and dim light, then dressed up in warm light walking to the camera. Top of the New Year lists.", "Dos mitades cortadas en el beat: tú cansado con poca luz, luego arreglado con luz cálida.", "Deux moitiés coupées sur le beat : fatigué dans la pénombre, puis apprêté en lumière chaude."),
          T("Use o modelo 2026: valeu / 2027: tô pronto. Grave as duas partes no mesmo lugar e troque a frase pela sua.", "Use the 2026: thanks / 2027: i'm ready template. Film both parts in the same spot.", "Usa el modelo 2026: gracias / 2027: estoy listo. Graba las dos partes en el mismo lugar.", "Utilise le modèle et filme les deux parties au même endroit."),
          ["#2027", "#2027iamready", "#anonovo"], "no-pico", "pronto-pra-2027", "2027 i am ready"),
    trend("desejo-2027", "tiktok", "formato",
          T("\"Qual seu desejo pra 2027?\"", "\"What's your wish for 2027?\"", "\"¿Cuál es tu deseo para 2027?\"", "\"Ton vœu pour 2027 ?\""),
          T("Selfie sério com a pergunta na tela e, quando a batida cai, cortes rápidos com tudo o que você quer: viagem, casa na praia, uma noite inteira de sono.", "Straight-faced selfie with the question, then on the drop quick cuts of everything you want.", "Selfie serio con la pregunta y, en el drop, cortes rápidos de lo que deseas.", "Selfie sérieux avec la question, puis au drop des coupes rapides de tes envies."),
          T("Use o modelo Qual seu desejo pra 2027?: primeiro você olhando para a câmera, depois 8 fotos do que você quer.", "Use the template: you first, then 8 photos of what you want.", "Usa el modelo: tú primero y luego 8 fotos de lo que quieres.", "Utilise le modèle : toi d'abord, puis 8 photos de tes envies."),
          ["#2027", "#desejo2027", "#anonovo"], "no-pico", "desejo-2027", "whats your wish for 2027"),
    trend("musica-de-saida", "tiktok", "formato",
          T("\"Minha música de saída de 2026\"", "\"My 2026 exit song\"", "\"Mi canción de salida de 2026\"", "\"Ma chanson de sortie de 2026\""),
          T("A pessoa pesquisa \"my 2026 exit song\" no TikTok, usa a música que aparece e coloca por cima as fotos do ano. Também há a \"música de entrada\" de 2027.", "People search \"my 2026 exit song\" on TikTok, use whatever song comes up and lay the year's photos over it. There's also a 2027 \"intro song\".", "Buscan \"my 2026 exit song\" en TikTok y usan la canción que sale con fotos del año.", "On cherche \"my 2026 exit song\" sur TikTok et on met la chanson sur les photos de l'année."),
          T("Use o modelo Minha música de saída de 2026 com 4 fotos do ano. Ao postar, pesquise a frase no TikTok e coloque a música que aparecer.", "Use the My exit song template with 4 photos, then add the song TikTok gives you.", "Usa el modelo con 4 fotos y añade la canción que te dé TikTok.", "Utilise le modèle avec 4 photos et ajoute la chanson proposée."),
          ["#exitsong", "#2026", "#retrospectiva"], "no-pico", "musica-de-saida", "my 2026 exit song"),
    trend("transicao-reveillon", "instagram", "formato",
          T("Pijama → look da virada", "Pajamas → NYE outfit", "Pijama → look de Año Nuevo", "Pyjama → tenue du réveillon"),
          T("De pijama e cabelo preso, depois no mesmo lugar e na mesma pose já pronto para a festa, cortando com a mão na câmera, um giro ou um estalo. Tem também a versão \"carregando 0% → 100%\".", "Pajamas first, then the same spot and pose in the party look, cut with a hand on the lens, a spin or a snap. There's also a \"loading 0% → 100%\" version.", "En pijama y luego, en el mismo lugar, listo para la fiesta.", "En pyjama puis, au même endroit, prêt pour la fête."),
          T("Use o modelo Eu dia 31 de manhã / à noite e poste hoje antes da festa.", "Use the Me on the 31st template and post today before the party.", "Usa el modelo Yo el 31 y publica hoy.", "Utilise le modèle et poste aujourd'hui."),
          ["#reveillon", "#lookdereveillon", "#transicao"], "no-pico", "eu-dia-31", "new years eve outfit transition"),
    trend("nao-fiz-nada-ano", "instagram", "formato",
          T("\"Acho que não fiz muita coisa esse ano\"", "\"I feel like I haven't done much this year\"", "\"Siento que no hice mucho este año\"", "\"J'ai l'impression de n'avoir rien fait cette année\""),
          T("Abre com a frase e desmente com um clipe comum de cada mês, um por batida. Está no ranking de formatos do Instagram no Brasil.", "Opens with the line, then proves it wrong with one ordinary clip per month. In Brazil's Instagram format ranking.", "Empieza con la frase y la desmiente con un clip por mes.", "La phrase, puis un clip par mois pour la démentir."),
          T("Separe 12 vídeos curtos, um de cada mês, e use o modelo Um dia qualquer em… Poste até amanhã.", "Pick 12 short clips, one per month, and use the A random day in… template.", "Elige 12 clips, uno por mes, y usa el modelo.", "Choisis 12 clips, un par mois, et utilise le modèle."),
          ["#retrospectiva2026", "#naofizmuito", "#2026"], "no-pico", "dia-qualquer", "i feel like i havent done much this year"),
    trend("retrospectiva-ano", "tiktok", "formato",
          T("Dump do ano no ritmo", "Year dump on the beat", "Dump del año al ritmo", "Dump de l'année en rythme"),
          T("As fotos do rolo da câmera passando uma por batida, terminando num \"obrigado, 2026\". Muita gente fecha com o áudio do radialista \"2026 season comes to an end\".", "Camera-roll photos one per beat, ending on a thank-you. Many close with the radio host's \"season comes to an end\" audio.", "Fotos del carrete una por beat, cerrando con un gracias.", "Les photos de la pellicule une par beat, avec un merci à la fin."),
          T("Use o modelo Dump do ano (16 fotos), em ordem do mês.", "Use the Year dump (16 photos) template, in order.", "Usa el modelo Dump del año (16 fotos).", "Utilise le modèle Dump de l'année."),
          ["#retrospectiva2026", "#photodump", "#2026"], "no-pico", "dump-rapido", "2026 recap"),
    trend("deixando-em-2026", "tiktok", "formato",
          T("\"Deixando em 2026\"", "\"Leaving in 2026\"", "\"Lo que dejo en 2026\"", "\"Ce que je laisse en 2026\""),
          T("Um título e de 3 a 5 hábitos que ficam no ano velho, um por corte, em tom de piada ou de desabafo.", "A title plus 3 to 5 habits you're leaving behind, one per cut.", "Un título y de 3 a 5 hábitos que dejas, uno por corte.", "Un titre et 3 à 5 habitudes laissées derrière, une par plan."),
          T("Use o modelo Fica em 2026 / vem pra 2027 e troque as frases pelas suas.", "Use the Staying in 2026 template with your own lines.", "Usa el modelo Se queda en 2026 con tus frases.", "Utilise le modèle avec tes phrases."),
          ["#fimdeano", "#2026", "#anonovo"], "no-pico", "fica-em-2026", "leaving in 2026"),
    trend("uvas-meia-noite", "tiktok", "desafio",
          T("12 uvas debaixo da mesa à meia-noite", "12 grapes under the table at midnight", "12 uvas debajo de la mesa", "12 raisins sous la table à minuit"),
          T("Comer uma uva a cada badalada da meia-noite, de preferência escondido debaixo da mesa. Vem junto com a contagem regressiva gravada.", "Eat one grape per midnight chime, ideally hiding under the table. Pairs with a filmed countdown.", "Una uva por campanada, escondido bajo la mesa.", "Un raisin par coup de minuit, caché sous la table."),
          T("Grave a contagem e a uva, e depois monte no modelo Contagem da virada.", "Film the countdown and grapes, then build it in the New Year countdown template.", "Graba la cuenta y las uvas y móntalo en el modelo Cuenta regresiva.", "Filme le compte à rebours et monte-le dans le modèle."),
          ["#uvas", "#reveillon", "#anonovo"], "no-pico", "contagem-da-virada", "12 grapes under the table"),
    trend("sai-entra-2027", "instagram", "formato",
          T("O que sai e o que entra em 2027", "2027 ins and outs", "Lo que sale y entra en 2027", "In et out 2027"),
          T("Duas listas curtas sobre uma foto: o que fica para trás e o que entra no ano novo. Costuma bombar de 1º de janeiro até a segunda semana do mês.", "Two short lists over one photo: what's out and what's in for the new year. Usually big from Jan 1 to mid-January.", "Dos listas cortas sobre una foto: lo que sale y lo que entra.", "Deux listes courtes sur une photo : ce qui sort et ce qui entre."),
          T("Use o modelo Sai de 2026 / entra em 2027 e escreva 3 coisas em cada lista.", "Use the Out / In template and write 3 items in each list.", "Usa el modelo Sale / Entra con 3 cosas en cada lista.", "Utilise le modèle avec 3 éléments par liste."),
          ["#insandouts", "#2027", "#metas"], "subindo", "sai-entra", "2027 ins and outs"),
    trend("o-sol-e-o-mesmo", "instagram", "formato",
          T("\"O sol é o mesmo\": eu criança / eu hoje", "\"The sun is the same\": me as a kid / me now", "\"El sol es el mismo\": yo niño / yo hoy", "\"Le soleil est le même\" : enfant / aujourd'hui"),
          T("Uma foto de criança e depois uma atual da mesma pessoa. Está no ranking de formatos do Instagram no Brasil; o som mais usado é Time, do Pink Floyd.", "A childhood photo, then a recent one of the same person. In Brazil's Instagram format ranking; most used sound is Pink Floyd's Time.", "Una foto de niño y luego una actual. Sonido: Time de Pink Floyd.", "Une photo d'enfance puis une récente. Son : Time de Pink Floyd."),
          T("Use o modelo Eu criança / eu hoje. Dá para imitar a mesma pose na foto nova.", "Use the Me as a kid / me now template, copying the old pose.", "Usa el modelo Yo de niño / yo hoy con la misma pose.", "Utilise le modèle en copiant la pose."),
          ["#osoleomesmo", "#thesunisthesame", "#antesedepois"], "subindo", "a-pose-e-a-mesma", "the sun is the same"),
    trend("viagens-2026", "tiktok", "formato",
          T("Viagens de 2026 (Travel Wrapped)", "2026 Travel Wrapped", "Viajes de 2026", "Voyages 2026"),
          T("Resumo dos lugares que você visitou no ano, um por corte, às vezes com o avião cruzando um globo. Também subindo nos Reels.", "Recap of the places you visited, one per cut, sometimes with a plane over a globe. Also rising on Reels.", "Resumen de los lugares visitados, uno por corte.", "Récap des lieux visités, un par plan."),
          T("Use o modelo 3 dias em… trocando os dias pelos lugares do seu ano.", "Use the 3 days in… template with your year's places.", "Usa el modelo 3 días en… con tus lugares.", "Utilise le modèle 3 jours à… avec tes lieux."),
          ["#viagens2026", "#travelwrapped", "#viagem"], "subindo", "diario-de-viagem", "2026 travel wrapped"),
    trend("enquanto-eles-saem", "instagram", "som",
          T("\"Enquanto eles estão na festa…\"", "\"While they're out partying btw\"", "\"Mientras ellos están de fiesta…\"", "\"Pendant qu'ils font la fête…\""),
          T("Texto na tela e você focado (treinando, estudando, trabalhando) enquanto todo mundo saiu. Primo do \"in this town everybody's easy except me\".", "On-screen text while you're locked in (training, studying, working) as everyone's out.", "Texto en pantalla y tú enfocado mientras todos salen.", "Texte à l'écran et toi concentré pendant que les autres sortent."),
          T("Use o modelo Só a gente leva a sério e troque a frase de abertura.", "Use the Nobody else is locked in template and change the opening line.", "Usa el modelo Solo nosotros vamos en serio.", "Utilise le modèle et change la phrase."),
          ["#foco", "#lockedin", "#disciplina"], "subindo", "so-a-gente", "while theyre out partying btw"),
    trend("slideshow-batida", "tiktok", "formato",
          T("Slideshow \"sunshine, moonlight\"", "\"Sunshine, moonlight\" slideshow", "Slideshow \"sunshine, moonlight\"", "Diaporama \"sunshine, moonlight\""),
          T("Fotos trocando na batida com uma palavra por foto, no som de Blame It on the Boogie. Ótimo para fotos de verão.", "Photos switching on the beat, one word per photo, to Blame It on the Boogie.", "Fotos al ritmo, una palabra por foto.", "Photos en rythme, un mot par photo."),
          T("Use o modelo Uma palavra por foto e coloque o som ao postar.", "Use the One word per photo template and add the sound when posting.", "Usa el modelo Una palabra por foto.", "Utilise le modèle Un mot par photo."),
          ["#slideshow", "#verao", "#fotos"], "estavel", "uma-palavra", "sunshine moonlight good times boogie slideshow"),
    trend("montagem-casal", "tiktok", "som",
          T("Montagem de casal \"my moon my man\"", "\"My moon my man\" couple montage", "Montaje de pareja \"my moon my man\"", "Montage couple \"my moon my man\""),
          T("Os melhores momentos do casal cortados juntos. Foi a trend mais usada de dezembro e segue forte.", "A couple's best moments cut together. December's most used trend, still strong.", "Los mejores momentos de la pareja.", "Les meilleurs moments du couple."),
          T("Use o modelo Se eu pudesse voltar com 4 fotos de vocês.", "Use the If i could go back template with 4 photos.", "Usa el modelo Si pudiera volver.", "Utilise le modèle avec 4 photos."),
          ["#casal", "#mymoonmyman", "#namorados"], "estavel", "se-eu-pudesse", "my moon my man couple"),
    trend("usando-estilizando", "tiktok", "formato",
          T("Usando / estilizando", "Wearing vs styling", "Usando / combinando", "Porter / styliser"),
          T("A mesma peça mostrada do jeito simples e depois produzida com acessórios e camadas.", "One piece shown plain, then styled with accessories and layers.", "La misma prenda simple y luego combinada.", "La même pièce simple puis stylisée."),
          T("Use o modelo Usando / estilizando com dois vídeos curtos.", "Use the Wearing / styling template with two clips.", "Usa el modelo Usando / combinando.", "Utilise le modèle avec deux clips."),
          ["#look", "#estilo", "#moda"], "estavel", "usando-estilizando", "wearing vs styling"),
    trend("camera-lenta", "tiktok", "som",
          T("Câmera lenta girando em volta", "Slow-motion camera circling you", "Cámara lenta girando", "Ralenti en tournant autour"),
          T("Alguém filma em câmera lenta andando em volta de você num lugar movimentado, com I'm With You da Avril Lavigne.", "Someone films in slow motion circling you in a busy place, to Avril Lavigne's I'm With You.", "Alguien te graba en cámara lenta girando a tu alrededor.", "Quelqu'un te filme au ralenti en tournant autour de toi."),
          T("Grave com a câmera lenta do celular e coloque o som ao postar. Para editar, abra o vídeo no editor e corte o começo e o fim.", "Film with your phone's slow motion and add the sound when posting.", "Graba en cámara lenta y añade el sonido al publicar.", "Filme au ralenti et ajoute le son."),
          ["#slowmotion", "#imwithyou", "#clipe"], "estavel", None, "im with you slow motion"),
    trend("gato-entrando-2027", "tiktok", "formato",
          T("Pet entrando em 2027 sem vontade", "Pet dragging itself into 2027", "Mascota entrando a 2027 sin ganas", "Animal qui traîne vers 2027"),
          T("O bichinho enrolado na coberta ou com cara de preguiça, com \"2026\" de um lado e \"2027\" do outro: é você entrando no ano novo.", "Your pet wrapped in a blanket or looking lazy, with \"2026\" on one side and \"2027\" on the other: it's you entering the new year.", "Tu mascota con pereza entre \"2026\" y \"2027\".", "Ton animal paresseux entre \"2026\" et \"2027\"."),
          T("Grave seu pet bem preguiçoso e escreva \"eu entrando em 2027\". O modelo As 4 personalidades dele também serve.", "Film your lazy pet and write \"me entering 2027\".", "Graba a tu mascota y escribe \"yo entrando a 2027\".", "Filme ton animal et écris \"moi entrant en 2027\"."),
          ["#gato", "#pet", "#2027"], "subindo", "personalidades-pet", "entering 2027 cat"),
]


def main():
    saida = sys.argv[1] if len(sys.argv) > 1 else "trends.json"
    with open(saida, "w", encoding="utf-8") as f:
        json.dump({"versao": 1, "atualizado": "2026-12-31", "trends": TRENDS}, f, ensure_ascii=False, separators=(",", ":"))
    print(len(TRENDS), "trends")


if __name__ == "__main__":
    main()
