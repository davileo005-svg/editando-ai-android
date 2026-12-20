"""Parte do catálogo de modelos (veja gerar.py)."""
from base import *  # noqa: F401,F403
from base import MODELOS, T, tx, cena, campo, modelo, B  # noqa: F401

# ======================================================================== MARKETING
modelo("estamos-abertos", T("Estamos abertos", "We're open", "Estamos abiertos", "C'est ouvert"),
       T("Para o seu negócio: nome, horário e contato.", "For your business: name, hours and contact.", "Para tu negocio: nombre, horario y contacto.", "Pour ton commerce : nom, horaires, contact."),
       ["marketing"], "house",
       [cena(4, "zoom_in", "flash", textos=[tx("{negocio}", "cartaz", "topo_meio", "zoom", tam=1.1), tx(T("ABERTO", "OPEN", "ABIERTO", "OUVERT"), "caixa_cor", "centro", "pop", ini=0.5, fundo="#2EE86B", cor="#0B0B0B")])] +
       [cena(4, mv, "zoom") for mv in ["ken_burns", "zoom_batida"]] +
       [cena(4, "zoom_out", "flash", textos=[tx("{horario}", "caixa", "centro", "pop"), tx("{contato}", "cartaz", "meio_baixo", "subir", ini=0.4, tam=0.7)])],
       ["#2EE86B", "#0B0B0B", "#FFFFFF"], "contraste", seed=41, alta=True,
       campos=[campo("negocio", T("Nome do negócio", "Business name", "Nombre del negocio", "Nom du commerce"), T("Barbearia do Zé", "Joe's Barber Shop", "Barbería de Pepe", "Barbier de Jo"), 30),
               campo("horario", T("Horário", "Hours", "Horario", "Horaires"), T("seg a sáb · 9h às 20h", "Mon-Sat · 9am-8pm", "lun a sáb · 9 a 20h", "lun-sam · 9h-20h"), 40),
               campo("contato", T("Contato", "Contact", "Contacto", "Contact"), T("@seunegocio · (00) 00000-0000", "@yourbusiness", "@tunegocio", "@toncommerce"), 40)])

modelo("promocao", T("Promoção relâmpago", "Flash sale", "Promo relámpago", "Vente flash"),
       T("Oferta com urgência: desconto, prazo e chamada.", "Urgent offer: discount, deadline and call to action.", "Oferta con urgencia.", "Offre urgente."),
       ["marketing"], "funk",
       [cena(4, "tremer", "flash", textos=[tx(T("PROMOÇÃO", "SALE", "PROMO", "PROMO"), "impacto", "centro", "zoom", tam=1.3, cor="#FFD400")]),
        cena(4, "zoom_batida", "flash", textos=[tx("{produto}", "caixa", "topo_meio", "pop"), tx("{desconto}", "titulo3d", "centro", "zoom", ini=0.3, tam=1.6, fundo="#FF3D3D")]),
        cena(4, "zoom_in", "flash", textos=[tx("{prazo}", "caixa_cor", "meio_baixo", "pop", fundo="#FFD400", cor="#111111")]),
        cena(4, "pulso", "zoom", textos=[tx("{chamada}", "tiktok", "meio_baixo", "batida")])],
       ["#FFD400", "#111111", "#FF3D3D"], "vibrante", seed=42, alta=True,
       campos=[campo("produto", T("Produto", "Product", "Producto", "Produit"), T("Tênis de corrida", "Running shoes", "Zapatillas", "Baskets de running"), 30),
               campo("desconto", T("Desconto", "Discount", "Descuento", "Réduction"), T("30% OFF"), 12),
               campo("prazo", T("Prazo", "Deadline", "Plazo", "Délai"), T("só até domingo", "until Sunday only", "solo hasta el domingo", "jusqu'à dimanche"), 30),
               campo("chamada", T("Chamada", "Call to action", "Llamada", "Appel"), T("chama no direct 📲", "DM us 📲", "escríbenos 📲", "écris-nous 📲"), 30)])

modelo("lancamento", T("Lançamento", "Product launch", "Lanzamiento", "Lancement"),
       T("Revelação do produto com clima épico.", "Epic product reveal.", "Revelación épica del producto.", "Révélation épique du produit."),
       ["marketing"], "epica",
       [cena(4, "zoom_in", "flash_preto", quadro="vinheta", textos=[tx(T("CHEGOU", "IT'S HERE", "LLEGÓ", "C'EST ARRIVÉ"), "cartaz", "centro", "zoom", tam=1.4)]),
        cena(4, "zoom_rapido", "flash", quadro="vinheta"),
        cena(4, "ken_burns", "fade", textos=[tx("{produto}", "titulo3d", "meio_baixo", "pop", fundo="#7B5CFF")]),
        cena(6, "zoom_out", "brilho", quadro="brilhos", textos=[tx(T("disponível agora", "available now", "disponible ahora", "disponible maintenant"), "caixa", "meio_baixo", "pop")])],
       ["#7B5CFF", "#07060D", "#D7FF3A"], "cinema", seed=43,
       campos=[campo("produto", T("Nome do produto", "Product name", "Nombre del producto", "Nom du produit"), T("Coleção Verão", "Summer Collection", "Colección Verano", "Collection Été"), 30)])

modelo("antes-depois-servico", T("Antes e depois", "Before & after", "Antes y después", "Avant / après"),
       T("Mostre o resultado do seu trabalho.", "Show off your results.", "Muestra el resultado.", "Montre ton résultat."),
       ["marketing", "moda-beleza"], "house",
       [cena(6, "zoom_in", "fade", textos=[tx(T("ANTES", "BEFORE", "ANTES", "AVANT"), "caixa_cor", "topo", "pop", fundo="#111111", cor="#FFFFFF")]),
        cena(8, "zoom_out", "deslizar", quadro="brilhos", textos=[tx(T("DEPOIS", "AFTER", "DESPUÉS", "APRÈS"), "caixa_cor", "topo", "pop", fundo="#D7FF3A", cor="#111111")])],
       ["#D7FF3A", "#111111", "#FFFFFF"], "contraste", seed=44, alta=True)

modelo("depoimento", T("Depoimento de cliente", "Customer review", "Testimonio de cliente", "Avis client"),
       T("Coloque o que um cliente seu disse de verdade.", "Show what a real customer said.", "Lo que dijo un cliente real.", "Ce qu'un vrai client a dit."),
       ["marketing"], "lofi",
       [cena(6, "ken_burns", "fade", quadro="post", textos=[tx("⭐⭐⭐⭐⭐", "legenda", "topo", "pop", tam=1.4)]),
        cena(8, "zoom_in", "fade", quadro="post", textos=[tx("“{frase}”", "bolha", "0.5,0.5", "maquina")]),
        cena(4, "ken_burns", "fade", quadro="post", textos=[tx("— {cliente}", "legenda", "baixo", "fade")])],
       ["#FFD400", "#F3F0E8", "#111111"], "quente", seed=45,
       campos=[campo("frase", T("O que o cliente disse", "What the customer said", "Lo que dijo el cliente", "Ce que le client a dit"), T("escreva aqui o que seu cliente falou", "type what your customer said", "escribe lo que dijo tu cliente", "écris ce que ton client a dit"), 120),
               campo("cliente", T("Nome do cliente", "Customer name", "Nombre del cliente", "Nom du client"), T("nome do cliente", "customer name", "nombre del cliente", "nom du client"), 30)],
       dica=T("Use só depoimentos reais, com autorização do cliente.", "Only use real reviews, with the customer's permission.", "Usa solo testimonios reales, con permiso.", "Uniquement de vrais avis, avec l'accord du client."))

modelo("produto-destaque", T("Produto em destaque", "Featured product", "Producto destacado", "Produit vedette"),
       T("Cartão de post com nome e preço.", "Post card with name and price.", "Tarjeta con nombre y precio.", "Carte avec nom et prix."),
       ["marketing", "moda-beleza"], "pop",
       [cena(6, "zoom_in", "zoom", quadro="post", textos=[tx("{produto}", "caixa", "meio_baixo", "pop")]),
        cena(6, "ken_burns", "flash", quadro="post", textos=[tx("{preco}", "titulo3d", "meio_baixo", "zoom", tam=1.3, fundo="#FF4F8B")])],
       ["#FF4F8B", "#FFF4E6", "#111111"], "vibrante", seed=46,
       campos=[campo("produto", T("Produto", "Product", "Producto", "Produit"), T("Bolsa de couro", "Leather bag", "Bolso de cuero", "Sac en cuir"), 30),
               campo("preco", T("Preço", "Price", "Precio", "Prix"), T("R$ 89,90", "$19.99", "$19.99", "19,99 €"), 16)])

modelo("bastidores", T("Bastidores", "Behind the scenes", "Detrás de cámaras", "Coulisses"),
       T("Mostre como o trabalho é feito, com moldura de câmera.", "Show how the work gets done, camera frame.", "Muestra cómo se hace el trabajo.", "Montre comment c'est fait."),
       ["marketing", "dia-a-dia"], "lofi",
       [cena(4, "zoom_in", "corte", quadro="rec", textos=[tx(T("bastidores", "behind the scenes", "detrás de cámaras", "coulisses"), "espacado", "centro", "fade")])] +
       [cena(4, mv, "corte", quadro="rec") for mv in ["ken_burns", "zoom_in", "deslizar_esq", "zoom_out"]],
       ["#FF2B2B", "#111111", "#FFFFFF"], "cinema", seed=47)

modelo("tres-motivos", T("3 motivos", "3 reasons", "3 motivos", "3 raisons"),
       T("Três motivos para escolher você, numerados.", "Three numbered reasons to choose you.", "Tres motivos numerados.", "Trois raisons numérotées."),
       ["marketing", "motivacao"], "house",
       [cena(4, "zoom_in", "flash", textos=[tx("{titulo}", "caixa", "centro", "pop")])] +
       [cena(4, mv, "zoom", textos=[tx(str(i + 1), "titulo3d", "topo", "zoom", tam=1.5, fundo="#7B5CFF"), tx("{motivo%d}" % (i + 1), "caixa", "meio_baixo", "subir", ini=0.2)]) for i, mv in enumerate(["ken_burns", "zoom_batida", "deslizar_dir"])],
       ["#7B5CFF", "#0F0B1E", "#FFFFFF"], "vibrante", seed=48,
       campos=[campo("titulo", T("Título", "Title", "Título", "Titre"), T("3 motivos para escolher a gente", "3 reasons to choose us", "3 motivos para elegirnos", "3 raisons de nous choisir")),
               campo("motivo1", T("Motivo 1"), T("atendimento rápido", "fast service", "atención rápida", "service rapide")),
               campo("motivo2", T("Motivo 2"), T("preço justo", "fair price", "precio justo", "prix juste")),
               campo("motivo3", T("Motivo 3"), T("qualidade de verdade", "real quality", "calidad de verdad", "vraie qualité"))])

# ======================================================================== MODA E BELEZA
modelo("look-do-dia", T("Look do dia", "Outfit of the day", "Look del día", "Tenue du jour"),
       T("Letras espaçadas e cortes elegantes.", "Spaced letters, sleek cuts.", "Letras espaciadas y cortes elegantes.", "Lettres espacées, coupes chic."),
       ["moda-beleza"], "house",
       [cena(4, "respirar", "flash", textos=[tx(T("look do dia", "outfit of the day", "look del día", "tenue du jour"), "espacado", "meio_baixo", "fade")])] +
       [cena(2, mv, "corte") for mv in ["zoom_batida", "subir", "zoom_batida", "descer", "zoom_batida", "subir"]] +
       [cena(4, "zoom_in", "flash", textos=[tx("{marca}", "espacado", "meio_baixo", "fade")])],
       ["#F5E6E8", "#1C1C1C", "#C9A227"], "rosado", seed=51, alta=True,
       campos=[campo("marca", T("Texto final", "End text", "Texto final", "Texte final"), T("1, 2 ou 3?", "1, 2 or 3?", "¿1, 2 o 3?", "1, 2 ou 3 ?"), 24)])

modelo("glow-up", T("Transformação", "Glow up", "Transformación", "Glow up"),
       T("Antes em preto e branco, depois com brilho.", "B&W before, sparkly after.", "Antes en B/N, después con brillo.", "Avant en N&B, après qui brille."),
       ["moda-beleza", "fitness"], "trap",
       [cena(8, "zoom_in", "fade", filtro="pb", textos=[tx(T("antes", "before", "antes", "avant"), "fino", "topo_meio", "fade")]),
        cena(8, "zoom_out", "flash", filtro="vibrante", quadro="brilhos", textos=[tx(T("depois ✨", "after ✨", "después ✨", "après ✨"), "fino", "topo_meio", "pop")])],
       ["#FFD1DC", "#111111", "#FFFFFF"], "nenhum", seed=52, alta=True)

modelo("editorial", T("Editorial de revista", "Magazine editorial", "Editorial de revista", "Éditorial magazine"),
       T("Clima de capa de revista, preto e branco elegante.", "Magazine cover vibe, elegant black & white.", "Aire de portada de revista.", "Ambiance couverture de magazine."),
       ["moda-beleza"], "trap",
       [cena(6, "zoom_in", "flash", quadro="borda_branca", textos=[tx("{titulo}", "fino", "topo", "fade", tam=1.6), tx(T("EDIÇÃO Nº 01", "ISSUE Nº 01", "EDICIÓN Nº 01", "ÉDITION Nº 01"), "espacado", "baixo", "fade", ini=0.3, tam=0.8)])] +
       [cena(4, mv, "flash", quadro="borda_branca") for mv in ["ken_burns", "subir", "zoom_out"]],
       ["#FFFFFF", "#000000", "#C9A227"], "noir", seed=53,
       campos=[campo("titulo", T("Título da capa", "Cover title", "Título", "Titre"), T("ela", "her", "ella", "elle"), 14)])

modelo("make-3-passos", T("Make em 3 passos", "Makeup in 3 steps", "Maquillaje en 3 pasos", "Maquillage en 3 étapes"),
       T("Passo a passo numerado para tutorial.", "Numbered step-by-step for tutorials.", "Paso a paso numerado.", "Étapes numérotées."),
       ["moda-beleza"], "pop",
       [cena(6, mv, "zoom", textos=[tx("{p%d}" % (i + 1), "caixa_cor", "topo", "pop", fundo="#FF4F8B")]) for i, mv in enumerate(["zoom_in", "ken_burns", "zoom_in"])] +
       [cena(6, "zoom_out", "brilho", quadro="brilhos", textos=[tx(T("resultado ✨", "result ✨", "resultado ✨", "résultat ✨"), "fino", "meio_baixo", "pop")])],
       ["#FF4F8B", "#1E0F16", "#FFD1DC"], "rosado", seed=54,
       campos=[campo("p1", T("Passo 1"), T("1. pele", "1. skin", "1. piel", "1. teint")),
               campo("p2", T("Passo 2"), T("2. olhos", "2. eyes", "2. ojos", "2. yeux")),
               campo("p3", T("Passo 3"), T("3. boca", "3. lips", "3. labios", "3. lèvres"))])

modelo("provador", T("Provador", "Fitting room", "Probador", "Cabine d'essayage"),
       T("Vários looks rápidos: qual o seu favorito?", "Quick outfit changes: which one?", "Varios looks rápidos.", "Plusieurs tenues rapides."),
       ["moda-beleza"], "reggaeton",
       [cena(4, "zoom_batida", "flash", textos=[tx(T("qual vocês preferem?", "which one do you like?", "¿cuál prefieren?", "vous préférez lequel ?"), "tiktok", "topo", "pop")])] +
       [cena(4, "zoom_batida", "piscar", textos=[tx(str(i + 1), "titulo3d", "0.85,0.12", "zoom", tam=1.2, fundo="#FF4FD8")]) for i in range(4)],
       ["#FF4FD8", "#140A14", "#FFFFFF"], "vibrante", seed=55)

# ======================================================================== MOTIVAÇÃO / FÉ
modelo("disciplina", T("Disciplina", "Discipline", "Disciplina", "Discipline"),
       T("Palavras fortes, preto e branco, batida pesada.", "Strong words, black & white, heavy beat.", "Palabras fuertes en blanco y negro.", "Mots forts, noir et blanc."),
       ["motivacao", "fitness"], "phonk",
       [cena(4, mv, "flash", textos=[tx(p, "impacto", "centro", "zoom", tam=1.2)]) for mv, p in [
           ("zoom_batida", T("DISCIPLINA", "DISCIPLINE", "DISCIPLINA", "DISCIPLINE")),
           ("tremer", T("CONSTÂNCIA", "CONSISTENCY", "CONSTANCIA", "RÉGULARITÉ")),
           ("zoom_batida", T("FOCO", "FOCUS", "ENFOQUE", "FOCUS")),
           ("zoom_rapido", T("RESULTADO", "RESULTS", "RESULTADO", "RÉSULTATS"))]],
       ["#FFFFFF", "#000000", "#FF3D3D"], "noir", seed=61, alta=True)

modelo("voce-consegue", T("Você consegue", "You got this", "Tú puedes", "Tu peux le faire"),
       T("Mensagem de força com letra elegante.", "Encouraging words, elegant lettering.", "Palabras de ánimo con letra elegante.", "Des mots d'encouragement."),
       ["motivacao"], "emocional",
       [cena(6, mv, "fade", textos=[tx(t, "serif", "meio_baixo", "fade")]) for mv, t in [
           ("ken_burns", T("você já passou por coisa pior", "you've been through worse", "ya pasaste por cosas peores", "tu as déjà vécu pire")),
           ("zoom_in", T("e continua aqui", "and you're still here", "y sigues aquí", "et tu es toujours là")),
           ("zoom_out", T("você consegue", "you got this", "tú puedes", "tu peux le faire"))]],
       ["#F2C14E", "#14120F", "#FFFFFF"], "cinema", seed=62)

modelo("ninguem-viu", T("Ninguém viu o processo", "Nobody saw the process", "Nadie vio el proceso", "Personne n'a vu le travail"),
       T("Para mostrar a sua jornada até aqui.", "Show your journey so far.", "Muestra tu camino.", "Montre ton parcours."),
       ["motivacao", "fitness"], "epica",
       [cena(4, "ken_burns", "fade", quadro="vinheta", filtro="pb", textos=[tx(T("ninguém viu as madrugadas", "nobody saw the late nights", "nadie vio las madrugadas", "personne n'a vu les nuits blanches"), "legenda", "meio_baixo", "maquina")]),
        cena(4, "zoom_in", "fade", quadro="vinheta", filtro="pb", textos=[tx(T("nem as vezes que eu quis desistir", "or the times I wanted to quit", "ni las veces que quise rendirme", "ni les fois où j'ai voulu abandonner"), "legenda", "meio_baixo", "maquina")]),
        cena(4, "zoom_rapido", "flash", filtro="dourado", textos=[tx(T("mas todo mundo vai ver o resultado", "but everyone will see the result", "pero todos verán el resultado", "mais tout le monde verra le résultat"), "impacto", "centro", "pop", tam=0.8)]),
        cena(4, "zoom_batida", "flash", filtro="dourado", quadro="brilhos")],
       ["#C9A227", "#0B0B0B", "#FFFFFF"], "nenhum", seed=63, alta=True)

modelo("deus-no-controle", T("Deus no controle", "God is in control", "Dios tiene el control", "Dieu est aux commandes"),
       T("Fé e gratidão com brilhos e letra serifada.", "Faith and gratitude with sparkles.", "Fe y gratitud con brillos.", "Foi et gratitude, avec des étincelles."),
       ["fe", "motivacao"], "emocional",
       [cena(6, "zoom_in", "brilho", quadro="brilhos", textos=[tx(T("Deus sabe o quanto eu precisava disso", "God knows how much I needed this", "Dios sabe cuánto necesitaba esto", "Dieu sait combien j'en avais besoin"), "serif", "meio_baixo", "fade")]),
        cena(6, "ken_burns", "fade", quadro="brilhos"),
        cena(6, "zoom_out", "brilho", quadro="brilhos", textos=[tx(T("obrigado, Senhor 🙏", "thank you, Lord 🙏", "gracias, Señor 🙏", "merci, Seigneur 🙏"), "serif", "centro", "fade")])],
       ["#F7E7CE", "#1A1612", "#FFFFFF"], "dourado", seed=64, alta=True)

modelo("gratidao", T("Gratidão", "Gratitude", "Gratitud", "Gratitude"),
       T("Coisas simples que fazem o dia valer.", "Little things that make the day.", "Cosas simples que valen.", "Les petites choses qui comptent."),
       ["fe", "dia-a-dia"], "ambiente",
       [cena(4, mv, "fade", quadro="granulado", textos=[tx(t, "manuscrito", "meio_baixo", "fade")]) for mv, t in [
           ("ken_burns", T("grato(a) pelo café quente", "grateful for warm coffee", "agradecido(a) por el café", "reconnaissant(e) pour le café")),
           ("zoom_in", T("pelo pôr do sol", "for the sunset", "por el atardecer", "pour le coucher de soleil")),
           ("deslizar_esq", T("pelas pessoas que amo", "for the people I love", "por la gente que amo", "pour ceux que j'aime")),
           ("zoom_out", T("e por hoje", "and for today", "y por hoy", "et pour aujourd'hui"))]],
       ["#E9C46A", "#264653", "#F4F1DE"], "desbotado", seed=65)

# ======================================================================== ANIVERSÁRIO / AMIGOS
modelo("parabens", T("Parabéns!", "Happy birthday!", "¡Feliz cumpleaños!", "Joyeux anniversaire !"),
       T("Festa com confete e o nome da pessoa.", "Party with confetti and their name.", "Fiesta con confeti y su nombre.", "Fête avec confettis et son prénom."),
       ["aniversario", "amigos"], "pop",
       [cena(4, "zoom_in", "flash", quadro="confete", textos=[tx(T("PARABÉNS", "HAPPY BIRTHDAY", "FELIZ CUMPLE", "JOYEUX ANNIV"), "titulo3d", "topo_meio", "zoom", fundo="#FF4F8B"), tx("{nome}!", "impacto", "centro", "pop", ini=0.4, tam=1.2, cor="#FFD400")])] +
       [cena(4, mv, "zoom", quadro="confete") for mv in ["balanco", "zoom_batida", "flutuar", "zoom_batida"]] +
       [cena(4, "zoom_in", "flash", quadro="confete", textos=[tx("{idade} 🎂", "titulo3d", "centro", "zoom", tam=1.6, fundo="#7B5CFF")])],
       ["#FF4F8B", "#1B0F2E", "#FFD400"], "vibrante", seed=71, alta=True,
       campos=[campo("nome", T("Nome", "Name", "Nombre", "Prénom"), T("Júlia", "Julia", "Julia", "Julia"), 20),
               campo("idade", T("Idade", "Age", "Edad", "Âge"), T("25 anos", "25", "25 años", "25 ans"), 12)])

modelo("niver-amiga", T("Niver da melhor amiga", "Best friend's birthday", "Cumple de mi mejor amiga", "Anniv de ma meilleure amie"),
       T("Polaroids e corações para homenagear.", "Polaroids and hearts for your bestie.", "Polaroids y corazones.", "Polaroids et cœurs."),
       ["aniversario", "amigos"], "pop",
       [cena(4, "balanco", "zoom", quadro="polaroid", textos=[tx(T("feliz aniversário, {nome} 🎀", "happy birthday, {nome} 🎀", "feliz cumple, {nome} 🎀", "joyeux anniv, {nome} 🎀"), "manuscrito", "baixo", "pop", cor="#FFFFFF")])] +
       [cena(4, mv, "giro", quadro="polaroid") for mv in ["flutuar", "balanco", "flutuar", "balanco"]] +
       [cena(4, "zoom_in", "brilho", quadro="coracoes", textos=[tx(T("te amo, amiga 💗", "love you, bestie 💗", "te quiero, amiga 💗", "je t'aime, ma belle 💗"), "caixa", "meio_baixo", "pop")])],
       ["#FFB3C7", "#2A0E1E", "#FFFFFF"], "rosado", seed=72,
       campos=[campo("nome", T("Nome dela", "Her name", "Su nombre", "Son prénom"), T("Bia", "Bea", "Bea", "Béa"), 16)])

modelo("amigos-bobeira", T("Os amigos de sempre", "The usual crew", "Los amigos de siempre", "La bande de toujours"),
       T("Cortes rápidos e zoeira com a turma.", "Fast cuts and fun with the crew.", "Cortes rápidos con la banda.", "Coupes rapides avec la bande."),
       ["amigos", "humor"], "funk",
       [cena(4, "tremer", "flash", textos=[tx(T("a gente:", "us:", "nosotros:", "nous :"), "tiktok", "topo", "pop")])] +
       [cena(2, mv, e) for mv, e in [("tremer", "flash"), ("zoom_batida", "zoom"), ("tremer_forte", "glitch"), ("zoom_batida", "flash"), ("tremer", "giro"), ("zoom_rapido", "flash")]] +
       [cena(4, "zoom_in", "flash", textos=[tx("🤡🤡🤡", "impacto", "centro", "batida", tam=1.4)])],
       ["#FFD400", "#120F0A", "#FF4F8B"], "vibrante", seed=73, alta=True)

