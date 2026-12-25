#!/usr/bin/env python3
"""
Catálogo novo de modelos (v2): os formatos que as pessoas usam de verdade no TikTok/Reels.
Regras que fazem um modelo parecer de gente, não de IA:
  - foto grande e limpa, corte seco na batida; nada de degradê colorido, brilho, neon ou partícula sem motivo;
  - texto como as pessoas escrevem: minúsculo, frase com humor ou sentimento, letra branca simples;
  - uma ideia só por modelo.
Todo texto é editável no app (tocar nele). Tempo em batidas da música.
"""
import json, os
AQUI = os.path.dirname(os.path.abspath(__file__))
FAIXAS = {f["id"]: f for f in json.load(open(os.path.join(AQUI, "../../app/src/main/assets/faixas.json"), encoding="utf-8"))}
MODELOS = []
_bpm = [100.0]

def T(pt, en=None, es=None):
    o = {"pt": pt}
    if en: o["en"] = en
    if es: o["es"] = es
    return o

def t(txt, estilo="frase", pos="centro", anim="nenhuma", ini=0, fim=None, **k):
    """Texto. ini/fim em batidas (dentro da cena, ou do vídeo todo se for camada)."""
    o = {"t": txt if isinstance(txt, dict) else T(txt), "estilo": estilo, "pos": pos, "anim": anim, "ini": round(ini * 60 / _bpm[0], 3)}
    if fim is not None: o["fim"] = round(fim * 60 / _bpm[0], 3)
    o.update(k)
    return o

def cena(b, mov="nenhum", ent="corte", g=0, textos=(), **k):
    o = {"b": b, "mov": mov, "ent": ent, "textos": list(textos)}
    if g: o["grupo"] = g
    o.update(k)
    return o

def foto(g, x, y, w, h, ini=0, **k):
    """Foto de colagem: centro (x, y) e tamanho (w, h) em fração da tela; ini em batidas."""
    o = {"g": g, "x": x, "y": y, "w": w, "h": h}
    if ini: o["ini"] = round(ini * 60 / _bpm[0], 3)
    o.update(k)
    return o

def col(b, fundo, fotos, textos=(), **k):
    o = {"b": b, "fundo": fundo, "fotos": list(fotos), "textos": list(textos), "ent": "corte"}
    o.update(k)
    return o

def musica(id):
    """Chamar antes de montar o modelo: define a batida usada nos tempos."""
    _bpm[0] = FAIXAS[id]["bpm"]
    return id

def modelo(id, nome, cats, faixa, cenas, capas, camadas=(), filtro="nenhum", dica=None, som=None, capaT=None, formato="9:16", novo=True, alta=False):
    bat = 60.0 / FAIXAS[faixa]["bpm"]
    assert abs(_bpm[0] - FAIXAS[faixa]["bpm"]) < 1e-9, id + ": chame musica() antes"
    cs = []
    for c in cenas:
        c = dict(c); c["dur"] = round(c.pop("b") * bat, 4); cs.append(c)
    m = {"id": id, "nome": nome, "categorias": cats, "formato": formato, "cores": ["#2A2A2E", "#101012"],
         "musica": {"estilo": "pop", "bpm": FAIXAS[faixa]["bpm"], "faixa": faixa, "ini": FAIXAS[faixa]["inicio"]},
         "filtro": filtro, "cenas": cs, "camadas": list(camadas), "capas": capas, "novo": novo, "emAlta": alta}
    if dica: m["dica"] = dica
    if som: m["som"] = {"nome": som[0], "link": "https://www.tiktok.com/search?q=" + som[1].replace(" ", "%20")}
    if capaT is not None: m["capaT"] = round(capaT * bat, 3)
    MODELOS.append(m)

CATEGORIAS = [("frases", T("Frases", "Quotes", "Frases")), ("fim-de-ano", T("Fim de ano", "Year end", "Fin de año")), ("humor", T("Humor", "Funny", "Humor")),
    ("casal", T("Casal", "Couple", "Pareja")), ("amigos", T("Amigos", "Friends", "Amigos")), ("fotos", T("Fotos", "Photos", "Fotos")),
    ("dia-a-dia", T("Dia a dia", "Daily life", "Día a día")), ("moda", T("Moda e beleza", "Fashion & beauty", "Moda y belleza")), ("viagem", T("Viagem", "Travel", "Viajes")),
    ("negocio", T("Meu negócio", "My business", "Mi negocio")), ("treino", T("Treino", "Workout", "Entreno")), ("pet", T("Pet", "Pets", "Mascotas")), ("aniversario", T("Aniversário", "Birthday", "Cumpleaños"))]
