#!/usr/bin/env python3
"""Gera dicas.json (Dicas para viralizar), em 4 idiomas."""
import json
import sys


def T(pt, en, es, fr):
    return {"pt": pt, "en": en, "es": es, "fr": fr}


def d(titulo, texto):
    return {"titulo": titulo, "texto": texto}


GRUPOS = [
    {"nome": T("Gancho: os 3 primeiros segundos", "Hook: the first 3 seconds", "Gancho: los 3 primeros segundos", "Accroche : les 3 premières secondes"), "dicas": [
        d(T("Comece pelo resultado", "Start with the payoff", "Empieza por el resultado", "Commence par le résultat"),
          T("Mostre o final primeiro (o antes e depois, o prato pronto, a reação) e depois explique como chegou lá. Quem vê o resultado quer saber o caminho.",
            "Show the end first (the before/after, the finished dish, the reaction), then explain how you got there. People who see the result want the path.",
            "Muestra el final primero y después cómo llegaste. Quien ve el resultado quiere saber el camino.",
            "Montre la fin d'abord, puis explique comment tu y es arrivé. Qui voit le résultat veut connaître le chemin.")),
        d(T("Texto grande na tela desde o 1º segundo", "Big on-screen text from second one", "Texto grande desde el segundo uno", "Gros texte dès la première seconde"),
          T("Muita gente assiste sem som. Uma frase curta no topo (até 8 palavras) diz do que é o vídeo antes da pessoa decidir passar.",
            "Many people watch muted. A short top line (up to 8 words) says what the video is about before they scroll.",
            "Mucha gente mira sin sonido. Una frase corta arriba dice de qué trata el video.",
            "Beaucoup regardent sans le son. Une phrase courte en haut dit de quoi parle la vidéo.")),
        d(T("Abra uma lacuna de curiosidade", "Open a curiosity gap", "Abre una brecha de curiosidad", "Crée un manque de curiosité"),
          T("Prometa algo e só entregue no fim: \"a 3ª é a que ninguém faz\", \"espera o final\". O cérebro não gosta de histórias sem fim.",
            "Promise something and deliver it at the end: 'the 3rd one nobody does', 'wait for the end'. Brains hate unfinished stories.",
            "Promete algo y entrégalo al final: 'la 3ª nadie la hace'. Al cerebro no le gustan las historias sin final.",
            "Promets quelque chose et livre-le à la fin : 'la 3e, personne ne la fait'. Le cerveau déteste les histoires sans fin.")),
        d(T("Movimento logo de cara", "Motion right away", "Movimiento de entrada", "Du mouvement tout de suite"),
          T("Um zoom, um corte ou um gesto no primeiro segundo segura mais do que uma imagem parada. Os modelos do Editando.ai já começam com movimento.",
            "A zoom, cut or gesture in the first second holds better than a still frame. Editando.ai templates already start with motion.",
            "Un zoom, un corte o un gesto en el primer segundo retiene más. Los modelos de Editando.ai ya empiezan con movimiento.",
            "Un zoom, une coupe ou un geste dès la 1re seconde retient mieux. Les modèles Editando.ai commencent déjà en mouvement.")),
    ]},
    {"nome": T("Retenção: fazer assistir até o fim", "Retention: watched to the end", "Retención: que lo vean hasta el final", "Rétention : regardé jusqu'au bout"), "dicas": [
        d(T("Corte a cada 1 a 3 segundos", "Cut every 1–3 seconds", "Corta cada 1 a 3 segundos", "Coupe toutes les 1 à 3 secondes"),
          T("Cenas longas e paradas fazem a pessoa sair. Troque de ângulo, dê zoom ou mude o texto com frequência, de preferência na batida.",
            "Long static shots lose people. Change angle, zoom or text often, ideally on the beat.",
            "Escenas largas y quietas hacen que se vayan. Cambia de ángulo o texto seguido, mejor al ritmo.",
            "Les plans longs et fixes font décrocher. Change d'angle, zoome ou change le texte souvent, sur le beat.")),
        d(T("Vídeos curtos primeiro (7 a 15 s)", "Short videos first (7–15 s)", "Videos cortos primero (7 a 15 s)", "Vidéos courtes d'abord (7 à 15 s)"),
          T("Quanto menor o vídeo, mais fácil de ser assistido inteiro e de repetir. Repetição conta muito para o algoritmo.",
            "Shorter videos are easier to finish and replay. Replays matter a lot to the algorithm.",
            "Cuanto más corto, más fácil verlo entero y repetirlo. La repetición cuenta mucho.",
            "Plus c'est court, plus on la regarde en entier et en boucle. Les replays comptent beaucoup.")),
        d(T("Faça o fim emendar no começo", "Make the end loop into the start", "Que el final empalme con el inicio", "Fais boucler la fin sur le début"),
          T("Se o último quadro combina com o primeiro, a pessoa assiste de novo sem perceber. Isso aumenta muito o tempo de exibição.",
            "If the last frame matches the first, people rewatch without noticing. Watch time goes way up.",
            "Si el último cuadro combina con el primero, lo vuelven a ver sin notarlo.",
            "Si la dernière image colle à la première, on revoit sans s'en rendre compte.")),
        d(T("Legenda sempre", "Always caption", "Siempre subtítulos", "Toujours des sous-titres"),
          T("Legenda animada palavra por palavra prende o olho e ajuda quem está sem som. Use a legenda automática do Editando.ai.",
            "Word-by-word animated captions hold attention and help muted viewers. Use Editando.ai auto captions.",
            "Los subtítulos animados atrapan la vista y ayudan a quien no tiene sonido.",
            "Les sous-titres animés captent le regard et aident ceux qui n'ont pas le son.")),
    ]},
    {"nome": T("Trends: como surfar", "Trends: how to ride them", "Trends: cómo aprovecharlas", "Tendances : comment en profiter"), "dicas": [
        d(T("Entre cedo", "Join early", "Entra temprano", "Arrive tôt"),
          T("Uma trend rende mais nos primeiros dias. Veja o Radar de trends a cada 2 dias e grave as que estão \"subindo\".",
            "A trend pays off most in its first days. Check the Trend radar every 2 days and film the 'rising' ones.",
            "Una trend rinde más en sus primeros días. Revisa el Radar cada 2 días.",
            "Une tendance rapporte plus au début. Regarde le Radar tous les 2 jours.")),
        d(T("Use o som original da trend", "Use the trend's original sound", "Usa el sonido original", "Utilise le son original"),
          T("Exporte o modelo \"Sem música\" e escolha o som da trend dentro do TikTok ou Instagram. Assim seu vídeo entra na página daquele som.",
            "Export the template 'without music' and pick the trend sound inside TikTok/Instagram. Your video then shows up on that sound's page.",
            "Exporta 'sin música' y elige el sonido dentro de TikTok o Instagram.",
            "Exporte 'sans musique' et choisis le son dans TikTok ou Instagram.")),
        d(T("Adapte para o seu nicho", "Adapt it to your niche", "Adáptala a tu nicho", "Adapte-la à ta niche"),
          T("A trend é o formato; o assunto é seu. Uma barbearia pode fazer o \"Usando vs Estilizando\" com corte de cabelo, por exemplo.",
            "The trend is the format; the topic is yours. A barber can do 'Wearing vs Styling' with a haircut.",
            "La trend es el formato; el tema es tuyo.",
            "La tendance est le format ; le sujet est à toi.")),
    ]},
    {"nome": T("Postagem", "Posting", "Publicación", "Publication"), "dicas": [
        d(T("Constância vence perfeição", "Consistency beats perfection", "La constancia gana a la perfección", "La régularité bat la perfection"),
          T("Postar 1 vídeo por dia por 30 dias ensina mais (para você e para o algoritmo) do que 1 vídeo perfeito por mês.",
            "One video a day for 30 days teaches you (and the algorithm) more than one perfect video a month.",
            "Un video al día por 30 días enseña más que uno perfecto al mes.",
            "Une vidéo par jour pendant 30 jours apprend plus qu'une vidéo parfaite par mois.")),
        d(T("Legenda do post com pergunta", "Post caption with a question", "Descripción con pregunta", "Légende avec une question"),
          T("Termine a descrição com uma pergunta simples (\"qual você escolhe, 1 ou 2?\"). Comentários aumentam o alcance.",
            "End the description with a simple question ('which one, 1 or 2?'). Comments boost reach.",
            "Termina con una pregunta simple. Los comentarios aumentan el alcance.",
            "Termine par une question simple. Les commentaires augmentent la portée.")),
        d(T("Poste nos horários do seu público", "Post when your audience is online", "Publica cuando tu público está", "Poste quand ton public est là"),
          T("Veja nas estatísticas do seu perfil os horários em que seus seguidores mais estão online e poste perto deles.",
            "Check your profile analytics for when followers are online and post close to that.",
            "Mira en tus estadísticas cuándo está tu público.",
            "Regarde dans tes statistiques quand ton public est en ligne.")),
        d(T("Poucas hashtags, mas certas", "Few hashtags, the right ones", "Pocas hashtags, las correctas", "Peu de hashtags, mais les bons"),
          T("3 a 5 hashtags ligadas ao assunto valem mais que 30 genéricas. Use as do Radar de trends quando fizer sentido.",
            "3–5 relevant hashtags beat 30 generic ones. Use the Trend radar ones when they fit.",
            "3 a 5 hashtags del tema valen más que 30 genéricas.",
            "3 à 5 hashtags pertinents valent mieux que 30 génériques.")),
    ]},
    {"nome": T("Para negócios", "For businesses", "Para negocios", "Pour les commerces"), "dicas": [
        d(T("Mostre bastidores", "Show behind the scenes", "Muestra el detrás de escena", "Montre les coulisses"),
          T("Como o produto é feito, a rotina da loja, o antes e depois do serviço: gente compra de gente.",
            "How it's made, the shop routine, service before/after: people buy from people.",
            "Cómo se hace, la rutina, el antes y después: la gente compra a gente.",
            "Comment c'est fait, la routine, l'avant/après : on achète à des gens.")),
        d(T("Uma oferta clara por vídeo", "One clear offer per video", "Una oferta clara por video", "Une offre claire par vidéo"),
          T("Produto, preço ou desconto, prazo e o que fazer (\"chama no direct\"). Mais de uma oferta confunde.",
            "Product, price or discount, deadline and the next step ('DM us'). More than one offer confuses.",
            "Producto, precio, plazo y qué hacer. Más de una oferta confunde.",
            "Produit, prix, délai et quoi faire. Plus d'une offre embrouille.")),
        d(T("Depoimentos reais", "Real testimonials", "Testimonios reales", "Vrais témoignages"),
          T("Peça para clientes satisfeitos gravarem ou autorizarem um depoimento. Nunca invente avaliações: além de errado, derruba a confiança.",
            "Ask happy customers to record or approve a testimonial. Never fake reviews: it's wrong and kills trust.",
            "Pide a clientes contentos un testimonio. Nunca inventes reseñas.",
            "Demande à des clients satisfaits un témoignage. N'invente jamais d'avis.")),
    ]},
    {"nome": T("Crescimento", "Growth", "Crecimiento", "Croissance"), "dicas": [
        d(T("Responda comentários com vídeo", "Reply to comments with a video", "Responde comentarios con video", "Réponds aux commentaires en vidéo"),
          T("Cada dúvida nos comentários é uma ideia de vídeo pronta, e quem perguntou volta para ver.",
            "Every question in the comments is a ready video idea, and the person comes back to watch.",
            "Cada duda en los comentarios es una idea de video lista.",
            "Chaque question en commentaire est une idée de vidéo.")),
        d(T("Repita o que funcionou", "Repeat what worked", "Repite lo que funcionó", "Refais ce qui a marché"),
          T("Se um vídeo foi bem, faça a parte 2 ou o mesmo formato com outro tema nos próximos dias.",
            "If a video did well, make part 2 or reuse the format with another topic.",
            "Si un video fue bien, haz la parte 2.",
            "Si une vidéo a marché, fais la partie 2.")),
        d(T("Seja reconhecível", "Be recognizable", "Sé reconocible", "Sois reconnaissable"),
          T("Use sempre o mesmo estilo de legenda, cores e abertura. Quem vê 3 vezes começa a lembrar de você.",
            "Keep the same caption style, colors and opening. After 3 views people start to remember you.",
            "Usa siempre el mismo estilo. A la 3ª vez te recuerdan.",
            "Garde le même style. À la 3e fois, on se souvient de toi.")),
    ]},
]


def main():
    saida = sys.argv[1] if len(sys.argv) > 1 else "dicas.json"
    with open(saida, "w", encoding="utf-8") as f:
        json.dump({"versao": 1, "atualizado": "2026-12-20", "grupos": GRUPOS}, f, ensure_ascii=False, separators=(",", ":"))
    print(sum(len(g["dicas"]) for g in GRUPOS), "dicas")


if __name__ == "__main__":
    main()
