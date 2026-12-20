#!/usr/bin/env python3
"""Gera trends.json (Radar de trends). Pesquisa de 20/12/2026: TikTok (principal), Instagram, YouTube Shorts e Kwai."""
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
          ["#retrospectiva2026", "#2026", "#recap"], "subindo", "retrospectiva", "retrospectiva 2026"),
    trend("usando-estilizando", "tiktok", "formato",
          T("Usando vs Estilizando", "Wearing vs Styling", "Usando vs Estilizando", "Porter vs Styliser"),
          T("A mesma roupa duas vezes: primeiro básica, depois com acessórios, cabelo e camadas, no corte da batida.", "Same outfit twice: basic first, then accessorized on the beat drop.", "El mismo look: básico y luego con accesorios.", "La même tenue : basique puis accessoirisée."),
          T("Grave dois vídeos no mesmo lugar e pose. No segundo, capriche nos acessórios.", "Film two clips in the same spot and pose; go all out on the second.", "Graba dos clips en el mismo sitio.", "Filme deux clips au même endroit."),
          ["#wearingvsstyling", "#lookdodia", "#ootd"], "no-pico", "usando-estilizando", "wearing vs styling"),
    trend("carregando-100", "tiktok", "formato",
          T("Carregando de 0 a 100%", "0 to 100% loading", "Cargando de 0 a 100%", "Chargement 0 à 100 %"),
          T("Transformação mostrada em etapas, como se fosse uma barra de carregamento.", "A transformation shown in steps like a loading bar.", "Transformación por etapas como barra de carga.", "Transformation par étapes."),
          T("Grave 5 momentos da sua produção (sem make até pronta, por exemplo).", "Film 5 moments of your glow-up (no makeup to ready).", "Graba 5 momentos de tu arreglo.", "Filme 5 étapes de ta préparation."),
          ["#0a100", "#transformacao", "#glowup"], "subindo", "carregando-100", "0 to 100 loading transformation"),
    trend("crescendo-juntos", "tiktok", "formato",
          T("Crescendo juntos (antes e agora)", "Losing our baby faces together", "Creciendo juntos", "Grandir ensemble"),
          T("Fotos de infância ou do começo da amizade/namoro intercaladas com fotos de agora. Em alta na semana de 14 a 20/12.", "Childhood or early photos alternated with recent ones. Big this week (Dec 14-20).", "Fotos antiguas y actuales intercaladas.", "Photos anciennes et récentes en alternance."),
          T("Escolha pares de fotos (antes/agora) das mesmas pessoas e use o modelo Crescendo juntos.", "Pick pairs of then/now photos of the same people.", "Elige pares de fotos antes/ahora.", "Choisis des paires avant/maintenant."),
          ["#crescendojuntos", "#antesedepois", "#amizade"], "subindo", "antes-agora", "losing our baby faces together"),
    trend("quatro-desejos", "instagram", "formato",
          T("Gênio, você tem 4 desejos", "Genie, you have 4 wishes", "Genio, tienes 4 deseos", "Génie, tu as 4 vœux"),
          T("Glow-up contado como conto de fadas: \"você tem 4 desejos\" e depois Desejo 1, 2, 3 e 4 no ritmo.", "A glow-up as a fairy tale: 'you have 4 wishes' then Wish 1-4 on the beat.", "Glow-up como cuento: deseo 1 a 4.", "Glow-up en conte : vœu 1 à 4."),
          T("Separe 4 resultados (cabelo, unha, look, make) e uma foto de \"antes\".", "Pick 4 results (hair, nails, outfit, makeup) and a 'before' shot.", "Elige 4 resultados y una foto de antes.", "Choisis 4 résultats et une photo avant."),
          ["#4desejos", "#glowup", "#reels"], "estavel", "quatro-desejos", "genie you have 4 wishes"),
    trend("nessa-cidade", "tiktok", "formato",
          T("\"Nessa cidade todo mundo... menos eu\"", "\"In this town everyone... except me\"", "\"En este pueblo todos... menos yo\"", "\"Dans cette ville tout le monde... sauf moi\""),
          T("Meme em que todo mundo está fazendo algo (festa, jogando GTA 6...) e você está fazendo outra coisa.", "Meme where everyone's doing something (partying, playing GTA 6...) but you.", "Meme: todos hacen algo menos tú.", "Mème : tout le monde fait un truc sauf toi."),
          T("Grave você trabalhando, estudando ou treinando e escreva o que \"todo mundo\" está fazendo.", "Film yourself working or training and write what 'everyone' is doing.", "Grábate trabajando y escribe qué hacen todos.", "Filme-toi en train de bosser et écris ce que font les autres."),
          ["#nessacidade", "#meme", "#humor"], "subindo", "nessa-cidade", "in this town everybody"),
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
    trend("sera", "kwai", "som",
          T("\"Será?\" — suspense dramático", "\"Será?\" — dramatic suspense", "\"¿Será?\" — suspenso", "\"Será ?\" — suspense"),
          T("O bordão cearense virou trilha de suspense para qualquer fofoca ou revelação; mais de 190 milhões de visualizações no Kwai.", "The Brazilian catchphrase turned into a suspense sound for gossip; 190M+ views on Kwai.", "La frase brasileña se volvió sonido de suspenso.", "La réplique brésilienne devenue son de suspense."),
          T("Escreva a \"fofoca\" no topo e dê o zoom dramático no momento do \"será?\".", "Write the 'gossip' at the top and hit the dramatic zoom on 'será?'.", "Escribe el chisme y haz el zoom dramático.", "Écris le ragot et fais le zoom dramatique."),
          ["#será", "#humor", "#fofoca"], "estavel", "sera", "será"),
    trend("tudo-que-eu-quero", "instagram", "formato",
          T("\"Tudo que eu quero no Natal é... dinheiro\"", "\"All I want for Christmas is... money\"", "\"Todo lo que quiero en Navidad es... dinero\"", "\"Tout ce que je veux pour Noël c'est... de l'argent\""),
          T("Começa cantando a música clássica de Natal e corta para a verdade: dinheiro. Em alta nos Reels desde 18/12.", "Starts with the classic Christmas song and cuts to the truth: money. Big on Reels since Dec 18.", "Empieza con la canción navideña y corta: dinero.", "Ça commence par la chanson de Noël puis : de l'argent."),
          T("Use o modelo, exporte sem música e escolha o som da trend no Instagram.", "Use the template, export without music and pick the trend sound on Instagram.", "Exporta sin música y elige el sonido en Instagram.", "Exporte sans musique et choisis le son sur Instagram."),
          ["#natal", "#humor", "#reels"], "subindo", "tudo-que-eu-quero", "all I want for christmas is money"),
    trend("2026-novo-2016", "tiktok", "tema",
          T("2026 é o novo 2016", "2026 is the new 2016", "2026 es el nuevo 2016", "2026 est le nouveau 2016"),
          T("Nostalgia dos anos 2016: fotos antigas, filtros e memes da época. Uma das trends do ano no Brasil.", "Nostalgia for 2016: old photos, filters and memes. One of Brazil's trends of the year.", "Nostalgia de 2016: fotos y memes.", "Nostalgie de 2016 : photos et mèmes."),
          T("Junte fotos de 2016 e use o modelo Relembre (efeito fita VHS).", "Gather 2016 photos and use the Remember template (VHS look).", "Usa fotos de 2016 con efecto VHS.", "Photos de 2016 avec effet VHS."),
          ["#2016", "#nostalgia", "#tbt"], "estavel", "relembre", "2026 is the new 2016"),
    trend("um-dia-em", "tiktok", "formato",
          T("\"Um dia aleatório em...\" mês a mês", "\"A random day in...\" month by month", "\"Un día cualquiera en...\"", "\"Un jour au hasard en...\""),
          T("Recap do ano mostrando um dia comum de cada mês. Funciona para pessoas e para negócios.", "Year recap with one ordinary day per month. Works for people and businesses.", "Resumen con un día común por mes.", "Rétro avec un jour ordinaire par mois."),
          T("Pegue um vídeo curto de cada mês e use o modelo Um dia comigo.", "Take one short clip per month and use the A day with me template.", "Un clip por mes con el modelo Un día conmigo.", "Un clip par mois avec le modèle."),
          ["#umdiaem", "#recap", "#vlog"], "subindo", "um-dia-comigo", "a random day in"),
    trend("montagem-casal", "tiktok", "formato",
          T("Montagem de casal \"My Moon My Man\"", "\"My Moon My Man\" couple montage", "Montaje de pareja", "Montage de couple"),
          T("Montagens românticas de casal com cortes na batida. Ainda dá para gravar.", "Romantic couple montages cut on the beat. Still filmable.", "Montajes románticos al ritmo.", "Montages romantiques sur le beat."),
          T("Use o modelo Nosso filme ou Te amo em cada foto e coloque o som da trend no app.", "Use Our movie or Love in every photo and add the trend sound in the app.", "Usa Nuestra película y el sonido de la trend.", "Utilise Notre film et le son de la tendance."),
          ["#casal", "#mymoonmyman", "#amor"], "estavel", "nosso-filme", "my moon my man couple"),
    trend("pov-texto", "shorts", "formato",
          T("POV com texto na tela", "POV with on-screen text", "POV con texto", "POV avec texte"),
          T("Nos Shorts, ganha quem prende nos primeiros segundos: texto grande no topo explicando a situação.", "On Shorts, the first seconds decide: big top text explaining the situation.", "En Shorts gana el gancho de los primeros segundos.", "Sur Shorts, tout se joue dans les premières secondes."),
          T("Use o modelo POV, frase curta e um vídeo com reação.", "Use the POV template, a short line and a reaction clip.", "Usa el modelo POV con una reacción.", "Utilise le modèle POV avec une réaction."),
          ["#pov", "#shorts"], "estavel", "pov", "pov"),
    trend("ferias", "tiktok", "hashtag",
          T("#ferias e #dezembro em alta no Brasil", "#ferias and #dezembro trending in Brazil", "#ferias y #dezembro en Brasil", "#ferias et #dezembro au Brésil"),
          T("Entre as hashtags mais fortes de dezembro no Brasil: vídeos de férias, viagem e clima de fim de ano.", "Among Brazil's strongest December hashtags: vacation, travel and year-end vibes.", "Vacaciones y viajes en alza en Brasil.", "Vacances et voyages en hausse au Brésil."),
          T("Mostre sua viagem ou seus dias de folga com o modelo Viagem de cinema ou Mini vlog.", "Show your trip or days off with Cinematic trip or Mini vlog.", "Muestra tu viaje con Viaje de cine.", "Montre ton voyage avec Voyage cinéma."),
          ["#ferias", "#dezembro", "#viagem"], "subindo", "viagem-cinema", "ferias"),
    trend("produtos-loja", "tiktok", "tema",
          T("Vendas de fim de ano (TikTok Shop)", "Holiday sales (TikTok Shop)", "Ventas de fin de año", "Ventes de fin d'année"),
          T("A hashtag da promoção 12.12 do TikTok Shop passou de 1 bilhão de visualizações no Brasil. Boa hora para negócios postarem ofertas.", "The 12.12 TikTok Shop sale hashtag passed 1B views in Brazil. Great time for business offers.", "La promo 12.12 superó mil millones de vistas.", "La promo 12.12 a dépassé 1 milliard de vues."),
          T("Use os modelos Promoção relâmpago ou Produto em destaque.", "Use the Flash sale or Featured product templates.", "Usa Promo relámpago o Producto destacado.", "Utilise Vente flash ou Produit vedette."),
          ["#promocao", "#natal", "#loja"], "estavel", "promocao", "promoção natal"),
]


def main():
    saida = sys.argv[1] if len(sys.argv) > 1 else "trends.json"
    with open(saida, "w", encoding="utf-8") as f:
        json.dump({"versao": 1, "atualizado": "2026-12-20", "trends": TRENDS}, f, ensure_ascii=False, separators=(",", ":"))
    print(len(TRENDS), "trends")


if __name__ == "__main__":
    main()
