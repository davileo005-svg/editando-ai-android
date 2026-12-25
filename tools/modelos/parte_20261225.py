"""Parte do catálogo de modelos (veja gerar.py). Rodada de 25/12/2026: semana entre o Natal e o Réveillon."""
from base import *  # noqa: F401,F403
from base import MODELOS, T, tx, cena, campo, modelo, B  # noqa: F401

# ======================================================================== TRENDS DE 25/12/2026
_MESES = [T("janeiro", "january", "enero", "janvier"), T("fevereiro", "february", "febrero", "février"), T("março", "march", "marzo", "mars"),
          T("abril", "april", "abril", "avril"), T("maio", "may", "mayo", "mai"), T("junho", "june", "junio", "juin"),
          T("julho", "july", "julio", "juillet"), T("agosto", "august", "agosto", "août"), T("setembro", "september", "septiembre", "septembre"),
          T("outubro", "october", "octubre", "octobre"), T("novembro", "november", "noviembre", "novembre"), T("dezembro", "december", "diciembre", "décembre")]

modelo("fiz-nada-so-que-nao", T("Não fiz nada esse ano (só que não)", "Didn't do much this year (or did I)", "No hice nada este año (o sí)", "J'ai rien fait cette année (ou pas)"),
       T("Começa dizendo que o ano foi parado e desmente com um clipe por mês.", "Starts by saying the year was dull, then proves it wrong with one clip per month.", "Dices que el año fue aburrido y lo desmientes mes a mes.", "Tu dis que l'année était vide, puis tu prouves le contraire mois par mois."),
       ["fim-de-ano", "humor", "dia-a-dia"], "pop",
       [cena(4, "nenhum", "corte", tipo="video", textos=[tx(T("sinto que não fiz quase nada em {ano}", "feels like I barely did anything in {ano}", "siento que no hice casi nada en {ano}", "j'ai l'impression de rien avoir fait en {ano}"), "tiktok", "topo", "maquina")])] +
       [cena(2, "zoom_batida" if i % 2 == 0 else "pulso", "flash" if i % 2 == 0 else "corte", tipo="video",
             textos=[tx(m_, "caixa", "baixo", "pop", tam=0.9)]) for i, m_ in enumerate(_MESES)] +
       [cena(5, "zoom_out", "brilho", enfeite="confete", textos=[tx(T("...é, até que fiz bastante", "...ok, I actually did a lot", "...bueno, sí hice bastante", "...bon, j'ai fait pas mal"), "manuscrito", "centro", "fade", tam=1.2)])],
       ["#FFB703", "#101014", "#FFFFFF"], "nenhum", seed=151, novo=True, alta=True,
       dica=T("Um clipe de dia comum por mês, na ordem. Vale café, ônibus, bagunça: o normal é o que deixa engraçado.", "One ordinary clip per month, in order. Coffee, the bus, a mess: the normal stuff is what makes it funny.", "Un clip normal por mes, en orden.", "Un clip ordinaire par mois, dans l'ordre."))
MODELOS[-1]["trend"] = "nao-fiz-nada-ano"

modelo("meu-desejo", T("Meu desejo para {ano_que_vem}", "My wish for {ano_que_vem}", "Mi deseo para {ano_que_vem}", "Mon vœu pour {ano_que_vem}"),
       T("A pergunta na tela e, no corte da batida, o que você quer para o ano que vem.", "The question on screen, then on the beat drop, what you want next year.", "La pregunta y, en el golpe, lo que quieres el próximo año.", "La question, puis sur le beat, ce que tu veux l'an prochain."),
       ["fim-de-ano", "motivacao", "humor"], "trap",
       [cena(6, "respirar", "fade", tipo="video", filtro="frio", textos=[tx(T("qual seu desejo para {ano_que_vem}?", "what's your wish for {ano_que_vem}?", "¿cuál es tu deseo para {ano_que_vem}?", "c'est quoi ton vœu pour {ano_que_vem} ?"), "tiktok", "centro", "maquina")]),
        cena(2, "zoom_rapido", "flash", textos=[tx(T("eu:", "me:", "yo:", "moi :"), "impacto", "topo", "batida", tam=1.4)]),
        cena(3, "zoom_batida", "flash", filtro="dourado", enfeite="brilhos", textos=[tx("{desejo1}", "caixa_cor", "baixo", "pop", fundo="#FFD400", cor="#111111")]),
        cena(3, "zoom_batida", "glitch", filtro="dourado", enfeite="brilhos", textos=[tx("{desejo2}", "caixa_cor", "baixo", "pop", fundo="#FFD400", cor="#111111")]),
        cena(4, "zoom_out", "brilho", filtro="dourado", enfeite="confete", textos=[tx("{desejo3}", "titulo3d", "centro", "zoom", tam=1.2)])],
       ["#FFD400", "#0B0B12", "#FFFFFF"], "nenhum", seed=152, novo=True,
       campos=[campo("desejo1", T("Desejo 1", "Wish 1", "Deseo 1", "Vœu 1"), T("viajar mais", "travel more", "viajar más", "voyager plus"), 30),
               campo("desejo2", T("Desejo 2", "Wish 2", "Deseo 2", "Vœu 2"), T("conta no azul", "money in the bank", "cuenta en verde", "compte dans le vert"), 30),
               campo("desejo3", T("Desejo 3", "Wish 3", "Deseo 3", "Vœu 3"), T("paz e muito trabalho", "peace and lots of work", "paz y mucho trabajo", "la paix et du boulot"), 30)],
       dica=T("Primeira cena: você olhando para a câmera. Depois, fotos ou vídeos do que você quer (viagem, casa, carro, rotina).", "First scene: you looking at the camera. Then photos or clips of what you want.", "Primero tú; luego lo que quieres.", "D'abord toi, puis ce que tu veux."))
MODELOS[-1]["trend"] = "desejo-2027"

modelo("modo-foco", T("Só eu focado", "Only one locked in", "Solo yo enfocado", "Le seul concentré"),
       T("Todo mundo de folga e você no corre. Na virada da batida, o FOCO pulsa na tela.", "Everyone's off and you're grinding. On the drop, FOCUS pulses on screen.", "Todos de descanso y tú trabajando.", "Tout le monde se repose, toi tu bosses."),
       ["humor", "motivacao", "fitness"], "phonk",
       [cena(6, "zoom_in", "corte", tipo="video", grupo=1, textos=[tx(T("nessa cidade ninguém tá focado...", "in this town nobody's locked in...", "en esta ciudad nadie está enfocado...", "dans cette ville personne n'est concentré..."), "tiktok", "topo", "maquina", tam=0.95)]),
        cena(2, "nenhum", "corte", tipo="video", grupo=1, textos=[tx(T("só eu", "except me", "solo yo", "sauf moi"), "impacto", "centro", "batida", tam=1.6, cor="#39FF88")])] +
       [cena(2, mv, e, tipo="video", filtro="contraste", textos=[tx(T("FOCO", "LOCKED IN", "ENFOQUE", "FOCUS"), "impacto", "meio_baixo", "batida", tam=1.5, cor="#39FF88")]) for mv, e in [
           ("zoom_batida", "flash"), ("tremer", "glitch"), ("zoom_batida", "flash"), ("tremer_forte", "glitch")]] +
       [cena(4, "zoom_out", "flash_preto", tipo="video", filtro="noir", textos=[tx("{meta}", "legenda", "baixo", "palavra")])],
       ["#39FF88", "#060807", "#FFFFFF"], "noir", seed=153, novo=True, alta=True,
       campos=[campo("meta", T("No que você está focado", "What you're locked in on", "En qué estás enfocado", "Sur quoi tu es concentré"), T("treino do dia 26 feito", "Dec 26 workout done", "entreno del 26 hecho", "séance du 26 faite"), 40)],
       dica=T("Grave você treinando, estudando ou trabalhando. Para usar o som da trend, exporte sem música e escolha o som no TikTok.", "Film yourself working out, studying or working. To use the trend sound, export without music and pick it in TikTok.", "Grábate entrenando o estudiando.", "Filme-toi en train de bosser."))
MODELOS[-1]["trend"] = "focado-sozinho"

modelo("soft-launch", T("Soft launch", "Soft launch", "Soft launch", "Soft launch"),
       T("Mostra a pessoa sem mostrar: mãos, sombra, dois cafés. Luz quente e cortes lentos.", "Show them without showing them: hands, a shadow, two coffees. Warm light, slow cuts.", "Muéstralo sin mostrarlo: manos, sombra, dos cafés.", "Montre-le sans le montrer : mains, ombre, deux cafés."),
       ["relacionamento", "fotos"], "emocional",
       [cena(4, "respirar", "fade", filtro="quente", textos=[tx(T("não vou mostrar, mas...", "not showing, but...", "no lo voy a mostrar, pero...", "je ne montre pas, mais..."), "fino", "topo", "maquina")])] +
       [cena(3, mv, "fade", tipo="qualquer", filtro="quente", enfeite="vinheta_suave") for mv in ["ken_burns", "flutuar", "zoom_in", "respirar"]] +
       [cena(5, "zoom_out", "brilho", filtro="sonho", enfeite="coracoes", textos=[tx("{frase}", "manuscrito", "meio_baixo", "fade", tam=1.2)])],
       ["#F4A261", "#1A1210", "#FFF4E6"], "quente", seed=154, novo=True, alta=True,
       campos=[campo("frase", T("Frase final", "Closing line", "Frase final", "Phrase finale"), T("é, tem alguém 🤍", "yeah, there's someone 🤍", "sí, hay alguien 🤍", "oui, il y a quelqu'un 🤍"), 30)],
       dica=T("Nada de rosto: mãos dadas, reflexo, duas taças, o casaco dele no seu ombro.", "No faces: holding hands, a reflection, two glasses, their jacket on your shoulder.", "Sin caras: manos, reflejos, dos copas.", "Pas de visage : mains, reflets, deux verres."))
MODELOS[-1]["trend"] = "montagem-casal"

modelo("palavra-por-batida", T("Uma palavra por batida", "One word per beat", "Una palabra por golpe", "Un mot par beat"),
       T("Slideshow rápido: cada foto entra com uma palavra da sua frase, no tempo da música.", "Fast slideshow: each photo arrives with one word of your line, on the beat.", "Cada foto con una palabra de tu frase.", "Chaque photo avec un mot de ta phrase."),
       ["fotos", "amigos", "letras"], "house",
       [cena(2, mv, e, tipo="foto", textos=[tx("{p%d}" % i, "impacto", "centro", "batida", tam=1.6)]) for i, (mv, e) in enumerate([
           ("zoom_batida", "corte"), ("pulso", "flash"), ("zoom_batida", "corte"), ("pulso", "flash"), ("zoom_batida", "corte"), ("pulso", "flash")], 1)] +
       [cena(4, "zoom_out", "brilho", tipo="foto", enfeite="brilhos", textos=[tx("{p1} {p2} {p3} {p4} {p5} {p6}", "legenda", "baixo", "fade", tam=0.9)])],
       ["#FF6B00", "#0D0D0D", "#FFFFFF"], "vibrante", seed=155, novo=True,
       campos=[campo("p%d" % i, T("Palavra %d" % i, "Word %d" % i, "Palabra %d" % i, "Mot %d" % i), T(pt_, en_, es_, fr_), 14) for i, (pt_, en_, es_, fr_) in enumerate([
           ("sol", "sunshine", "sol", "soleil"), ("lua", "moonlight", "luna", "lune"), ("risada", "laughs", "risas", "rires"),
           ("estrada", "roads", "camino", "route"), ("amigos", "friends", "amigos", "amis"), ("sempre", "always", "siempre", "toujours")], 1)],
       dica=T("Escolha 7 fotos e troque as palavras por uma frase sua, uma palavra em cada campo.", "Pick 7 photos and swap in your own line, one word per field.", "Elige 7 fotos y tu frase.", "Choisis 7 photos et ta phrase."))
MODELOS[-1]["trend"] = "slideshow-batida"

modelo("tentativa-e-erro", T("Errei até acertar", "Failed until it worked", "Fallé hasta lograrlo", "Raté jusqu'à réussir"),
       T("Bastidores bagunçados com a frase aparecendo aos poucos, e o resultado final no último corte.", "Messy behind-the-scenes with the line appearing bit by bit, and the final result on the last cut.", "Detrás de cámaras con la frase poco a poco y el resultado al final.", "Coulisses en vrac, phrase qui apparaît, résultat à la fin."),
       ["marketing", "motivacao", "dia-a-dia"], "epica",
       [cena(4, "tremer", "corte", tipo="video", filtro="desbotado", textos=[tx(T("se você não erra", "if you're not failing", "si no fallas", "si tu ne rates pas"), "legenda", "baixo", "palavra")]),
        cena(4, "tremer", "corte", tipo="video", filtro="desbotado", textos=[tx(T("é porque", "you're not", "es que", "c'est que"), "legenda", "baixo", "palavra")]),
        cena(4, "balanco", "corte", tipo="video", filtro="desbotado", textos=[tx(T("nem está tentando", "even trying", "ni lo estás intentando", "tu n'essaies même pas"), "legenda", "baixo", "palavra")]),
        cena(8, "zoom_out", "flash", tipo="qualquer", filtro="vibrante", enfeite="brilhos", textos=[tx("{resultado}", "titulo3d", "meio_baixo", "zoom", ini=B("epica", 1), tam=1.1)])],
       ["#E63946", "#111111", "#FFFFFF"], "nenhum", seed=156, novo=True,
       campos=[campo("resultado", T("O resultado", "The result", "El resultado", "Le résultat"), T("e no fim saiu assim ✨", "and this is how it turned out ✨", "y al final quedó así ✨", "et voilà le résultat ✨"), 40)],
       dica=T("Ótimo para quem vende serviço: mostre 3 momentos da obra, do bolo ou do cabelo dando errado e termine com o trabalho pronto.", "Great for service pros: show 3 moments going wrong and end on the finished work.", "Ideal para profesionales.", "Idéal pour les pros."))
MODELOS[-1]["trend"] = "falhar-tentando"

modelo("dois-tipos", T("Dois tipos de pessoa", "Two types of people", "Dos tipos de personas", "Deux types de personnes"),
       T("Esquete curta: o tipo 1 de um lado, o tipo 2 do outro, e você pergunta qual é o seu.", "Quick skit: type 1, then type 2, and you ask which one they are.", "Sketch: tipo 1, tipo 2 y preguntas cuál eres.", "Sketch : type 1, type 2, et tu demandes lequel."),
       ["humor", "amigos", "dia-a-dia"], "funk",
       [cena(4, "zoom_in", "corte", tipo="video", textos=[tx(T("existem 2 tipos de pessoa {quando}", "there are 2 types of people {quando}", "hay 2 tipos de personas {quando}", "il y a 2 types de personnes {quando}"), "tiktok", "topo", "maquina", tam=0.95)]),
        cena(6, "pulso", "deslizar", tipo="video", textos=[tx("1", "impacto", "canto_baixo", "pop", tam=1.6, cor="#4CC9F0"), tx("{tipo1}", "caixa", "baixo", "pop")]),
        cena(6, "zoom_batida", "deslizar_esq", tipo="video", textos=[tx("2", "impacto", "canto_baixo", "pop", tam=1.6, cor="#F72585"), tx("{tipo2}", "caixa", "baixo", "pop")]),
        cena(4, "tremer", "flash", textos=[tx(T("qual é você? 1 ou 2 👇", "which one are you? 1 or 2 👇", "¿cuál eres? 1 o 2 👇", "t'es lequel ? 1 ou 2 👇"), "meme", "centro", "zoom")])],
       ["#4CC9F0", "#F72585", "#FFFFFF"], "vibrante", seed=157, novo=True,
       campos=[campo("quando", T("Situação", "Situation", "Situación", "Situation"), T("abrindo presente", "opening a gift", "abriendo un regalo", "en ouvrant un cadeau"), 30),
               campo("tipo1", T("Tipo 1", "Type 1", "Tipo 1", "Type 1"), T("abre com cuidado e guarda o papel", "opens it slowly and saves the paper", "lo abre con cuidado", "ouvre doucement"), 40),
               campo("tipo2", T("Tipo 2", "Type 2", "Tipo 2", "Type 2"), T("rasga tudo em 2 segundos", "rips it open in 2 seconds", "lo rompe en 2 segundos", "déchire tout en 2 secondes"), 40)],
       dica=T("Interprete os dois tipos você mesmo, trocando de roupa ou de lado da tela.", "Play both types yourself, swapping outfits or sides.", "Haz los dos tipos tú mismo.", "Joue les deux types toi-même."))
MODELOS[-1]["trend"] = "dois-tipos"

modelo("primeiro-dia-do-ano", T("1º dia de {ano_que_vem}", "Day 1 of {ano_que_vem}", "Día 1 de {ano_que_vem}", "Jour 1 de {ano_que_vem}"),
       T("Mini vlog do primeiro dia do ano, com hora na tela em cada corte.", "Mini vlog of the first day of the year, with the time on screen each cut.", "Mini vlog del primer día del año con la hora.", "Mini vlog du premier jour de l'année avec l'heure."),
       ["fim-de-ano", "dia-a-dia"], "lofi",
       [cena(4, "zoom_in", "fade", quadro="rec", textos=[tx(T("01/01 · primeiro dia de {ano_que_vem}", "01/01 · day one of {ano_que_vem}", "01/01 · primer día de {ano_que_vem}", "01/01 · premier jour de {ano_que_vem}"), "espacado", "topo", "fade")])] +
       [cena(3, mv, "corte", tipo="video", quadro="rec", textos=[tx(h, "carimbo", "canto_baixo", "pop", tam=0.9)]) for mv, h in [
           ("nenhum", "00:00"), ("ken_burns", "03:00"), ("respirar", "12:00"), ("deslizar_esq", "15:30"), ("flutuar", "19:00")]] +
       [cena(5, "zoom_out", "brilho", filtro="sonho", enfeite="brilhos", textos=[tx(T("faltam só 364 🙂", "only 364 to go 🙂", "solo faltan 364 🙂", "plus que 364 🙂"), "manuscrito", "centro", "fade", tam=1.2)])],
       ["#BDE0FE", "#0E1116", "#FFFFFF"], "desbotado", seed=158, novo=True,
       dica=T("Grave um clipe em cada horário: a virada, a volta para casa, o almoço, a tarde e a noite. Troque as horas se quiser.", "Film one clip per time: midnight, heading home, lunch, afternoon, night.", "Graba un clip en cada hora.", "Filme un clip à chaque heure."))
