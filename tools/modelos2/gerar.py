#!/usr/bin/env python3
"""Gera modelos2_1.json, modelos2_2.json... (até ~48 KB cada). Uso: python3 gerar.py <pasta> [prefixo]
Para o site (é o que o app baixa): python3 gerar.py <pasta> modelos"""
# Conferir sempre as imagens dos modelos antes de publicar: letra legível, nada cortado, foto sem rosto coberto.
import json, os, sys
from datetime import date
from base import MODELOS, CATEGORIAS
import modelos  # noqa: F401
import modelos_20261227  # noqa: F401
import modelos_20261231  # noqa: F401
# vitrine: estes aparecem primeiro, nesta ordem; o resto segue a ordem dos arquivos
TOPO = ["pronto-pra-2027", "musica-de-saida", "desejo-2027", "eu-dia-31", "sai-entra", "dia-qualquer", "a-pose-e-a-mesma", "contagem-da-virada", "fica-em-2026", "dump-rapido"]
MODELOS[:] = sorted(MODELOS, key=lambda m: TOPO.index(m["id"]) if m["id"] in TOPO else len(TOPO))
# "em alta" só nos modelos ligados a trends no pico (Radar de 31/12/2026)
ALTA = {"pronto-pra-2027", "musica-de-saida", "desejo-2027", "eu-dia-31", "dia-qualquer", "dump-rapido", "fica-em-2026", "contagem-da-virada"}
for _m in MODELOS: _m["emAlta"] = _m["id"] in ALTA
# "novo" só nos modelos desta rodada e da anterior
NOVOS = {"pronto-pra-2027", "musica-de-saida", "sai-entra", "a-pose-e-a-mesma", "eu-dia-31", "de-segunda-a-sexta", "teve-uma-epoca", "uma-palavra", "dois-tipos-ferias"}
for _m in MODELOS: _m["novo"] = _m["id"] in NOVOS
# ids do catálogo antigo que o Radar de trends ainda usa -> modelo novo equivalente
APELIDOS = {"retrospectiva": "dump-rapido", "ano-em-12-fotos": "dia-qualquer", "photo-dump": "dump-rapido", "obcecado": "pov", "zoom-batida": "quatro-na-tela", "nosso-filme": "se-eu-pudesse", "te-amo-fotos": "dias-com-voce",
    "antes-agora": "crescendo-juntos", "um-dia-comigo": "dia-qualquer", "minha-rotina": "dia-qualquer", "me-reconhece": "antes-do-corte", "nessa-cidade": "so-a-gente", "quatro-desejos": "desejo-2027", "tudo-que-eu-quero": "eu-so-queria",
    "contagem": "contagem-da-virada", "contagem-reveillon": "contagem-da-virada", "metas": "metas-2027", "previsoes": "metas-2027", "meu-bonde": "todo-grupo-tem", "camera-girando": "pov", "protagonista": "ninguem-viu"}

def main():
    pasta = sys.argv[1]; pre = sys.argv[2] if len(sys.argv) > 2 else "modelos2"
    ids = [m["id"] for m in MODELOS]
    assert len(ids) == len(set(ids)), "id repetido"
    for i, m in enumerate(MODELOS): m["usos"] = 1000 - i   # ordem da vitrine
    for a, b in APELIDOS.items(): assert b in ids, b
    cats = [{"id": i, "nome": n} for i, n in CATEGORIAS]
    partes, at = [], []
    for m in MODELOS:
        at.append(m)
        if len(json.dumps(at, ensure_ascii=False, separators=(",", ":")).encode()) > 46000: partes.append(at[:-1]); at = [m]
    if at: partes.append(at)
    for k, l in enumerate(partes, 1):
        json.dump({"versao": 2, "atualizado": date.today().isoformat(), "categorias": cats, "apelidos": APELIDOS if k == 1 else {}, "modelos": l}, open(os.path.join(pasta, f"{pre}_{k}.json"), "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    # o app lê o índice para saber quantas partes baixar (só no site; prefixo "modelos")
    json.dump({"versao": 2, "atualizado": date.today().isoformat(), "partes": len(partes), "total": len(MODELOS)}, open(os.path.join(pasta, f"{pre}_indice.json"), "w"))
    print(len(MODELOS), "modelos em", len(partes), "partes")

if __name__ == "__main__": main()
