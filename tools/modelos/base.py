#!/usr/bin/env python3
"""
Gera o catálogo de modelos do Editando.ai (modelos.json).

Cada modelo é escrito em "batidas" (o corte cai sempre no tempo da música).
Textos em 4 idiomas: pt, en, es, fr.

Funções e dados comuns dos modelos. Uso: python3 gerar.py <pasta> [prefixo]
"""
import json
import sys
from datetime import date

ESTILO_BPM = {"funk": 130, "phonk": 140, "trap": 140, "house": 124, "pop": 112, "reggaeton": 96, "lofi": 82,
              "emocional": 76, "epica": 90, "ambiente": 90, "piseiro": 150, "drill": 142}


def T(pt, en=None, es=None, fr=None):
    return {"pt": pt, "en": en or pt, "es": es or en or pt, "fr": fr or en or pt}


def tx(t, estilo="tiktok", pos="centro", anim="pop", ini=0.0, fim=-1, cor=None, fundo=None, tam=1.0, fonte=None):
    o = {"t": t if isinstance(t, dict) else T(t), "estilo": estilo, "pos": pos, "anim": anim, "ini": ini, "fim": fim, "tam": tam}
    if cor: o["cor"] = cor
    if fundo: o["fundo"] = fundo
    if fonte: o["fonte"] = fonte
    return o


def cena(b, mov="nenhum", ent="corte", sai="nenhum", quadro="nenhum", textos=None, grupo=0, tipo="qualquer", vel=1.0, filtro=None, dica=None, enfeite="nenhum"):
    o = {"b": b, "mov": mov, "ent": ent, "sai": sai, "quadro": quadro, "enfeite": enfeite, "textos": textos or [], "grupo": grupo, "tipo": tipo, "vel": vel}
    if filtro: o["filtro"] = filtro
    if dica: o["dica"] = dica
    return o


def campo(id, rotulo, padrao, max=60):
    return {"id": id, "rotulo": rotulo, "padrao": padrao, "max": max}


MODELOS = []


def modelo(id, nome, desc, cats, estilo, cenas, cores, filtro="nenhum", campos=None, camadas=None, bpm=None, seed=1,
           intro=False, novo=False, alta=False, dica=None, formato="9:16"):
    bpm = bpm or ESTILO_BPM[estilo]
    batida = 60.0 / bpm
    cs = []
    for c in cenas:
        c = dict(c)
        c["dur"] = round(c.pop("b") * batida, 4)
        # textos da cena: "ini"/"fim" também em batidas quando negativos não; aqui usamos segundos já prontos
        cs.append(c)
    m = {"id": id, "nome": nome, "descricao": desc, "categorias": cats, "formato": formato, "cores": cores,
         "musica": {"estilo": estilo, "bpm": bpm, "seed": seed, "intro": intro}, "filtro": filtro, "cenas": cs,
         "campos": campos or [], "camadas": camadas or [], "novo": novo, "emAlta": alta}
    if dica: m["dica"] = dica
    MODELOS.append(m)


def B(estilo, n, bpm=None):
    """n batidas em segundos (para posicionar textos)."""
    return round(n * 60.0 / (bpm or ESTILO_BPM[estilo]), 3)


CATEGORIAS = [
    ("fim-de-ano", T("Fim de ano", "Year end", "Fin de año", "Fin d'année")),
    ("letras", T("Letras", "Lyrics", "Letras", "Paroles")),
    ("relacionamento", T("Relacionamento", "Relationship", "Pareja", "Couple")),
    ("dia-a-dia", T("Dia a dia", "Daily life", "Día a día", "Quotidien")),
    ("humor", T("Humor", "Funny", "Humor", "Humour")),
    ("marketing", T("Marketing", "Marketing", "Marketing", "Marketing")),
    ("moda-beleza", T("Moda e beleza", "Fashion & beauty", "Moda y belleza", "Mode et beauté")),
    ("motivacao", T("Motivação", "Motivation", "Motivación", "Motivation")),
    ("fe", T("Fé e gratidão", "Faith & gratitude", "Fe y gratitud", "Foi et gratitude")),
    ("aniversario", T("Aniversário", "Birthday", "Cumpleaños", "Anniversaire")),
    ("amigos", T("Amigos", "Friends", "Amigos", "Amis")),
    ("viagem", T("Viagem", "Travel", "Viajes", "Voyage")),
    ("fitness", T("Fitness", "Fitness", "Fitness", "Fitness")),
    ("fotos", T("Fotos", "Photos", "Fotos", "Photos")),
    ("transicoes", T("Transições", "Transitions", "Transiciones", "Transitions")),
]

