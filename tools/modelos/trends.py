#!/usr/bin/env python3
"""Gera trends.json (Radar de trends). Pesquisa de 01/01/2027: TikTok (principal), Instagram, YouTube Shorts e Kwai."""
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
    trend("musica-de-entrada", "tiktok", "formato",
          T("\"Minha música de entrada de 2027\"", "\"My 2027 intro song\"", "\"Mi canción de entrada de 2027\"", "\"Ma chanson d'entrée de 2027\""),
          T("Depois da música de saída, agora é a de entrada: você escreve \"2027 intro song\" na opção de texto do TikTok, ele escolhe uma música e ela vira a trilha do seu ano. Por cima vai um vídeo seu chegando em algum lugar.", "After the exit song comes the intro song: type \"2027 intro song\" in TikTok's text option, it picks a song and that's your year's soundtrack. Put a clip of you arriving somewhere over it.", "Escribe \"2027 intro song\" en la opción de texto de TikTok: la canción que salga es la de tu año.", "Tape \"2027 intro song\" dans l'option texte de TikTok : la chanson proposée est celle de ton année."),
          T("Use o modelo Minha música de entrada de 2027 com um vídeo seu. Ao postar, faça o truque do texto no TikTok e coloque a música que aparecer.", "Use the My 2027 intro song template with a clip of you, then add the song TikTok gives you.", "Usa el modelo con un video tuyo y añade la canción que te dé TikTok.", "Utilise le modèle avec une vidéo de toi et ajoute la chanson proposée."),
          ["#introsong", "#2027", "#anonovo"], "no-pico", "musica-de-entrada", "2027 intro song"),
    trend("bolo-dos-fracassos", "instagram", "formato",
          T("Bolo do que flopou no ano", "Flop cake", "Pastel de los fracasos", "Gâteau des flops"),
          T("A versão de humor do \"bolo de conquistas\": você acende uma vela para cada coisa que deu errado no ano, contando uma por uma. Entrou na lista de trends dos Reels de 1º de janeiro.", "The funny take on the achievement cake: light one candle for every thing that went wrong this year, one by one. On the Reels trend list for January 1.", "Enciendes una vela por cada cosa que salió mal en el año.", "Une bougie pour chaque chose ratée de l'année."),
          T("Use o modelo Bolo do que flopou em 2026: grave você acendendo as velinhas e troque a lista pelas suas. Rir de si mesmo é o que faz compartilhar.", "Use the Flop cake template: film yourself lighting candles and swap in your own list.", "Usa el modelo: grábate encendiendo velitas y cambia la lista.", "Utilise le modèle et remplace la liste par la tienne."),
          ["#flopcake", "#2026", "#humor"], "subindo", "bolo-dos-fracassos", "flop cake 2026"),
    trend("calendario-2027", "tiktok", "formato",
          T("\"Vazou o calendário de 2027\"", "\"2027 months (leaked)\"", "\"Se filtró el calendario de 2027\"", "\"Le calendrier 2027 a fuité\""),
          T("Um calendário de mentira, mês a mês, dizendo como o ano vai ser de verdade: janeiro escrevendo o ano errado, fevereiro sumido no carnaval, dezembro sem entender como acabou.", "A fake month-by-month calendar of how the year will really go: january writing the wrong year, december asking how it's over already.", "Un calendario falso, mes a mes, de cómo será el año de verdad.", "Un faux calendrier, mois par mois, de comment l'année va vraiment se passer."),
          T("Use o modelo Vazou o calendário de 2027 e reescreva os meses do seu jeito. Marque os amigos que são exatamente assim.", "Use the 2027 calendar leaked template and rewrite the months your way.", "Usa el modelo y reescribe los meses a tu manera.", "Utilise le modèle et réécris les mois à ta façon."),
          ["#2027", "#calendario", "#humor"], "subindo", "calendario-2027", "2027 months leaked"),
    trend("casada-com", "instagram", "formato",
          T("\"Como é ser casada com…?\"", "\"What's it like being married to a…?\"", "\"¿Cómo es estar casada con…?\"", "\"C'est comment d'être mariée à…?\""),
          T("A pergunta aparece na tela (como é ser casada com um médico, um influencer, um cara da TI…) e a resposta é uma piada curta, com a pessoa olhando para a câmera sem saber de nada.", "The question pops up on screen (married to a doctor, an influencer, a tech guy…) and the answer is a short joke, with a clueless look at the camera.", "Aparece la pregunta y la respuesta es un chiste corto mirando a cámara.", "La question s'affiche et la réponse est une petite blague face caméra."),
          T("Use o modelo Como é ser casada com…? e troque a pergunta pela mania do seu parceiro ou parceira. A resposta tem que ser curta.", "Use the template and swap in your partner's habit. Keep the answer short.", "Usa el modelo y cambia la pregunta por la manía de tu pareja.", "Utilise le modèle avec la manie de ton/ta partenaire."),
          ["#casal", "#casamento", "#humor"], "subindo", "casada-com", "whats it like being married to a"),
    trend("apaga-essa", "instagram", "formato",
          T("\"Acho que não fiquei bem nessa foto\"", "\"I don't think I look great in this photo\"", "\"Creo que no salí bien en esta foto\"", "\"Je trouve que je ne suis pas beau sur cette photo\""),
          T("A foto começa cortada bem de perto, com a reclamação escrita, e depois abre inteira mostrando o que ninguém ia reparar: a paisagem, o lugar, quem está do lado.", "The photo starts cropped up close with the complaint, then zooms out to show what everyone will actually look at: the view, the place, who's next to you.", "La foto empieza muy de cerca y luego se abre entera mostrando el paisaje.", "La photo commence en gros plan puis s'ouvre sur tout le paysage."),
          T("Use o modelo Apaga essa, saí horrível com uma foto sua num lugar bonito. O app faz o corte e a abertura sozinho.", "Use the Delete that one template with a photo of you somewhere pretty.", "Usa el modelo con una foto tuya en un lugar bonito.", "Utilise le modèle avec une photo de toi dans un bel endroit."),
          ["#foto", "#viagem", "#humor"], "subindo", "apaga-essa", "i dont think i look great in this photo"),
    trend("adeus-2026-ia", "tiktok", "formato",
          T("Adeus 2026 com IA: fogo e aperto de mão", "AI goodbye 2026: fire and handshake", "Adiós 2026 con IA: fuego y apretón de manos", "Adieu 2026 en IA : feu et poignée de main"),
          T("Vídeos feitos com IA a partir de uma foto: você põe fogo num \"2026\" gigante e anda até um \"2027\" de luzes, ou o seu eu de 2026, na chuva, aperta a mão do seu eu de 2027, no sol. Passaram de 15 e 30 milhões de visualizações.", "AI clips made from one photo: you set a giant \"2026\" on fire and walk toward a glowing \"2027\", or your rainy 2026 self shakes hands with your sunny 2027 self. Tens of millions of views.", "Videos con IA desde una foto: quemas un \"2026\" gigante o tu yo de 2026 saluda a tu yo de 2027.", "Vidéos IA à partir d'une photo : tu brûles un \"2026\" géant ou ton moi de 2026 serre la main de celui de 2027."),
          T("Esses são feitos em apps de IA. Para a versão com você de verdade, use o modelo 2026: valeu / 2027: tô pronto, com as duas metades no mesmo lugar.", "These are made in AI apps. For a real version, use the 2026: thanks / 2027: i'm ready template.", "Se hacen con apps de IA. Para la versión real, usa el modelo 2026: gracias / 2027: estoy listo.", "Faites avec des apps IA. Pour une vraie version, utilise le modèle 2026 / 2027."),
          ["#goodbye2026", "#welcome2027", "#2027"], "no-pico", "pronto-pra-2027", "goodbye 2026 welcome 2027"),
    trend("jd-habibi", "tiktok", "som",
          T("Dancinha JD Habibi", "JD Habibi dance", "Baile JD Habibi", "Danse JD Habibi"),
          T("Coreografia curta em grupo: rolinho de mão no peito, balanço de ombro, rebolado e um passo à frente apontando para a câmera. Chegou a mais de 60 mil vídeos novos num dia.", "Short group routine: hand rolls on the chest, shoulder bounce, a little hip sway and a step forward pointing at the camera. Over 60k new videos in a day.", "Coreografía corta en grupo que termina apuntando a la cámara.", "Courte chorégraphie en groupe qui finit en pointant la caméra."),
          T("Grave com os amigos, de corpo inteiro e com o celular parado. No editor, corte o começo e o fim e coloque o som JD Habibi ao postar.", "Film with friends, full body, phone steady. Trim in the editor and add the JD Habibi sound when posting.", "Graba con amigos, cuerpo entero, y añade el sonido al publicar.", "Filme entre amis, en pied, et ajoute le son en publiant."),
          ["#jdhabibi", "#dance", "#trend"], "subindo", None, "jd habibi dance"),
    trend("pronto-pra-2027", "tiktok", "formato",
          T("\"2026: obrigado pelas lições / 2027: tô pronto\"", "\"2026: thanks for the lessons / 2027: I am ready\"", "\"2026: gracias por las lecciones / 2027: estoy listo\"", "\"2026 : merci pour les leçons / 2027 : je suis prêt\""),
          T("Duas metades cortadas na batida: você cansado, de moletom e com luz apagada, depois arrumado e com luz quente andando para a câmera. Está no topo das listas de ano novo.", "Two halves cut on the beat: you tired in a hoodie and dim light, then dressed up in warm light walking to the camera. Top of the New Year lists.", "Dos mitades cortadas en el beat: tú cansado con poca luz, luego arreglado con luz cálida.", "Deux moitiés coupées sur le beat : fatigué dans la pénombre, puis apprêté en lumière chaude."),
          T("Use o modelo 2026: valeu / 2027: tô pronto. Grave as duas partes no mesmo lugar e troque a frase pela sua.", "Use the 2026: thanks / 2027: i'm ready template. Film both parts in the same spot.", "Usa el modelo 2026: gracias / 2027: estoy listo. Graba las dos partes en el mismo lugar.", "Utilise le modèle et filme les deux parties au même endroit."),
          ["#2027", "#2027iamready", "#anonovo"], "no-pico", "pronto-pra-2027", "2027 i am ready"),
    trend("desejo-2027", "tiktok", "formato",
          T("\"Qual seu desejo pra 2027?\"", "\"What's your wish for 2027?\"", "\"¿Cuál es tu deseo para 2027?\"", "\"Ton vœu pour 2027 ?\""),
          T("Selfie sério com a pergunta na tela e, quando a batida cai, cortes rápidos com tudo o que você quer: viagem, casa na praia, uma noite inteira de sono.", "Straight-faced selfie with the question, then on the drop quick cuts of everything you want.", "Selfie serio con la pregunta y, en el drop, cortes rápidos de lo que deseas.", "Selfie sérieux avec la question, puis au drop des coupes rapides de tes envies."),
          T("Use o modelo Qual seu desejo pra 2027?: primeiro você olhando para a câmera, depois 8 fotos do que você quer.", "Use the template: you first, then 8 photos of what you want.", "Usa el modelo: tú primero y luego 8 fotos de lo que quieres.", "Utilise le modèle : toi d'abord, puis 8 photos de tes envies."),
          ["#2027", "#desejo2027", "#anonovo"], "estavel", "desejo-2027", "whats your wish for 2027"),
    trend("musica-de-saida", "tiktok", "formato",
          T("\"Minha música de saída de 2026\"", "\"My 2026 exit song\"", "\"Mi canción de salida de 2026\"", "\"Ma chanson de sortie de 2026\""),
          T("A pessoa pesquisa \"my 2026 exit song\" no TikTok, usa a música que aparece e coloca por cima as fotos do ano. Também há a \"música de entrada\" de 2027.", "People search \"my 2026 exit song\" on TikTok, use whatever song comes up and lay the year's photos over it. There's also a 2027 \"intro song\".", "Buscan \"my 2026 exit song\" en TikTok y usan la canción que sale con fotos del año.", "On cherche \"my 2026 exit song\" sur TikTok et on met la chanson sur les photos de l'année."),
          T("Use o modelo Minha música de saída de 2026 com 4 fotos do ano. Ao postar, pesquise a frase no TikTok e coloque a música que aparecer.", "Use the My exit song template with 4 photos, then add the song TikTok gives you.", "Usa el modelo con 4 fotos y añade la canción que te dé TikTok.", "Utilise le modèle avec 4 photos et ajoute la chanson proposée."),
          ["#exitsong", "#2026", "#retrospectiva"], "estavel", "musica-de-saida", "my 2026 exit song"),
    trend("nao-fiz-nada-ano", "instagram", "formato",
          T("\"Acho que não fiz muita coisa esse ano\"", "\"I feel like I haven't done much this year\"", "\"Siento que no hice mucho este año\"", "\"J'ai l'impression de n'avoir rien fait cette année\""),
          T("Abre com a frase e desmente com um clipe comum de cada mês, um por batida. Está no ranking de formatos do Instagram no Brasil.", "Opens with the line, then proves it wrong with one ordinary clip per month. In Brazil's Instagram format ranking.", "Empieza con la frase y la desmiente con un clip por mes.", "La phrase, puis un clip par mois pour la démentir."),
          T("Separe 12 vídeos curtos, um de cada mês, e use o modelo Um dia qualquer em… Poste até amanhã.", "Pick 12 short clips, one per month, and use the A random day in… template.", "Elige 12 clips, uno por mes, y usa el modelo.", "Choisis 12 clips, un par mois, et utilise le modèle."),
          ["#retrospectiva2026", "#naofizmuito", "#2026"], "estavel", "dia-qualquer", "i feel like i havent done much this year"),
    trend("retrospectiva-ano", "tiktok", "formato",
          T("Dump do ano no ritmo", "Year dump on the beat", "Dump del año al ritmo", "Dump de l'année en rythme"),
          T("As fotos do rolo da câmera passando uma por batida, terminando num \"obrigado, 2026\". Muita gente fecha com o áudio do radialista \"2026 season comes to an end\".", "Camera-roll photos one per beat, ending on a thank-you. Many close with the radio host's \"season comes to an end\" audio.", "Fotos del carrete una por beat, cerrando con un gracias.", "Les photos de la pellicule une par beat, avec un merci à la fin."),
          T("Use o modelo Dump do ano (16 fotos), em ordem do mês.", "Use the Year dump (16 photos) template, in order.", "Usa el modelo Dump del año (16 fotos).", "Utilise le modèle Dump de l'année."),
          ["#retrospectiva2026", "#photodump", "#2026"], "estavel", "dump-rapido", "2026 recap"),
    trend("sai-entra-2027", "instagram", "formato",
          T("O que sai e o que entra em 2027", "2027 ins and outs", "Lo que sale y entra en 2027", "In et out 2027"),
          T("Duas listas curtas sobre uma foto: o que fica para trás e o que entra no ano novo. Costuma bombar de 1º de janeiro até a segunda semana do mês.", "Two short lists over one photo: what's out and what's in for the new year. Usually big from Jan 1 to mid-January.", "Dos listas cortas sobre una foto: lo que sale y lo que entra.", "Deux listes courtes sur une photo : ce qui sort et ce qui entre."),
          T("Use o modelo Sai de 2026 / entra em 2027 e escreva 3 coisas em cada lista.", "Use the Out / In template and write 3 items in each list.", "Usa el modelo Sale / Entra con 3 cosas en cada lista.", "Utilise le modèle avec 3 éléments par liste."),
          ["#insandouts", "#2027", "#metas"], "no-pico", "sai-entra", "2027 ins and outs"),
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
          ["#foco", "#lockedin", "#disciplina"], "no-pico", "so-a-gente", "while theyre out partying btw"),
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
          ["#gato", "#pet", "#2027"], "no-pico", "personalidades-pet", "entering 2027 cat"),
]


def main():
    saida = sys.argv[1] if len(sys.argv) > 1 else "trends.json"
    with open(saida, "w", encoding="utf-8") as f:
        json.dump({"versao": 1, "atualizado": "2027-01-01", "trends": TRENDS}, f, ensure_ascii=False, separators=(",", ":"))
    print(len(TRENDS), "trends")


if __name__ == "__main__":
    main()
