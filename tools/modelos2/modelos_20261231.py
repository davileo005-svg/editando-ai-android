"""Modelos da rodada de 31/12/2026 (pesquisa de 24 a 31/12). Frases e montagens próprias, no formato das trends."""
from base import *  # noqa: F401,F403

# "2026: ... / 2027: eu tô pronto": metade apagada, corte seco na batida, metade com luz quente
m = musica("make-money")
modelo("pronto-pra-2027", T("{ano}: valeu / {ano_que_vem}: tô pronto", "{ano}: thanks / {ano_que_vem}: i'm ready", "{ano}: gracias / {ano_que_vem}: estoy listo"), ["fim-de-ano", "humor"], m,
  [cena(8, filtro="frio", textos=[t(T("{ano}: valeu pelas lições\nfoi um curso intensivo", "{ano}: thanks for the lessons\nit was a crash course", "{ano}: gracias por todo\nfue un curso intensivo"), "frase", "0.5,0.80", tam=.9, larg=.94)]),
   cena(12, "zoom_in", filtro="quente", textos=[t(T("{ano_que_vem}: tô pronto.\n(acho)", "{ano_que_vem}: i'm ready.\n(i think)", "{ano_que_vem}: estoy listo.\n(creo)"), "frase", "0.5,0.82", larg=.8)])],
  ["cara_jaqueta", "cara_sorriso"], capaT=10, alta=True,
  dica=T("Grave as duas partes no mesmo lugar: primeiro de moletom, com luz apagada; depois arrumado, com a luz do sol ou do abajur no rosto.", "Film both parts in the same spot: first in a hoodie with dim light, then dressed up in warm light.", "Graba las dos partes en el mismo lugar: primero en sudadera con poca luz, después arreglado con luz cálida."),
  som=("2027 i am ready", "2027 i am ready"))

# "my 2026 exit song": as fotos do ano passando com a música de saída tocando
m = musica("night-driving")
modelo("musica-de-saida", T("minha música de saída de {ano}", "my {ano} exit song", "mi canción de salida de {ano}"), ["fim-de-ano", "fotos"], m,
  [col(4, "desfoque", [foto(i, .5, .40, .76, .4275, raio=.03)], mov="zoom_in") for i in (1, 2, 3, 4)],
  ["show", "amigos_balada", "carro_estrada", "estrelinhas"],
  [t(T("música de saída: {ano}|eu, de cabeça erguida", "{ano} exit song|me, head held high", "canción de salida: {ano}|yo, con la frente en alto"), "player", "0.5,0.76", larg=.80)], capaT=6, alta=True,
  dica=T("Pesquise \"minha música de saída de 2026\" no TikTok, veja qual música aparece e coloque ela ao postar. Aqui vão 4 fotos do seu ano.", "Search \"my 2026 exit song\" on TikTok and add the song it gives you when posting. Put 4 photos of your year here.", "Busca \"my 2026 exit song\" en TikTok y añade esa canción al publicar. Pon 4 fotos de tu año."),
  som=("my 2026 exit song", "my 2026 exit song"))

# "ins and outs": o que sai e o que entra, duas listas curtas sobre uma foto desfocada
m = musica("fresh-fit")
modelo("sai-entra", T("sai de {ano} / entra em {ano_que_vem}", "out in {ano} / in for {ano_que_vem}", "sale en {ano} / entra en {ano_que_vem}"), ["fim-de-ano", "humor"], m,
  [col(18, "desfoque", [foto(1, .5, .5, .001, .001)], [
    t(T("SAI|\"tô chegando\" do banho|dieta só na segunda|ver vídeo até as 3h", "OUT|\"on my way\" (in the shower)|diet starts monday|scrolling until 3 am", "SALE|\"ya llego\" desde la ducha|dieta desde el lunes|ver videos hasta las 3"), "lista", "0.5,0.30", "subir", .5, larg=.84),
    t(T("ENTRA|chegar no horário (às vezes)|dizer não sem pedir desculpa|mais praia, menos print", "IN|showing up on time (sometimes)|saying no without saying sorry|more beach, fewer screenshots", "ENTRA|llegar a tiempo (a veces)|decir no sin pedir perdón|más playa, menos capturas"), "lista", "0.5,0.70", "subir", 6, larg=.84)])],
  ["amigas_ceu"], capaT=14,
  dica=T("Troque pelos seus: 3 coisas que ficam no ano velho e 3 que você quer no novo.", "Use your own: 3 things you're leaving and 3 you want.", "Usa los tuyos: 3 cosas que dejas y 3 que quieres."))

# "o sol é o mesmo": foto de criança, depois a de hoje, mesma pose
m = musica("vintage")
modelo("a-pose-e-a-mesma", T("eu criança / eu hoje", "me as a kid / me now", "yo de niño / yo hoy"), ["fotos", "humor"], m,
  [cena(8, filtro="vintage", textos=[t(T("eu, 2003", "me, 2003", "yo, 2003"), "frase", "0.5,0.84")]),
   cena(10, "zoom_in", textos=[t(T("eu, {ano}", "me, {ano}", "yo, {ano}"), "frase", "0.5,0.78"),
                               t(T("mudou tudo. menos a pose", "everything changed. except the pose", "cambió todo. menos la pose"), "frase", "0.5,0.86", "pop", 4, tam=.8, larg=.84)])],
  ["cara_sorriso", "cara_sorriso"], capaT=14,
  dica=T("Primeiro uma foto sua de criança. Depois uma de agora, imitando a mesma pose. Troque o ano.", "First a childhood photo. Then one now, copying the same pose. Change the year.", "Primero una foto de niño. Después una de ahora con la misma pose. Cambia el año."),
  som=("Time (Pink Floyd) – the sun is the same", "the sun is the same trend"))
