#!/usr/bin/env python3
"""
Gera o catálogo de modelos do Editando.ai (modelos_1.json, modelos_2.json... e modelos_indice.json).
Os modelos estão em parte1.py, parte2.py, parte3.py (e novas partes podem ser criadas).
Uso: python3 gerar.py <pasta> [prefixo]
"""
import json
import sys
from datetime import date

from base import MODELOS, CATEGORIAS
import parte1  # noqa: F401
import parte2  # noqa: F401
import parte3  # noqa: F401
import parte_20261221  # noqa: F401
import parte_20261223  # noqa: F401
import parte_20261225  # noqa: F401
from trends import TRENDS

TRENDS_EXISTENTES = {"retrospectiva": "retrospectiva-ano", "nosso-filme": "montagem-casal", "photo-dump": "retrospectiva-ano", "minha-rotina": "um-dia-em", "um-dia-comigo": "um-dia-em"}
for _m in MODELOS:
    if _m["id"] in TRENDS_EXISTENTES:
        _m["trend"] = TRENDS_EXISTENTES[_m["id"]]
# trends que saíram do Radar não ficam apontadas nos modelos
_IDS_TRENDS = {t["id"] for t in TRENDS}
for _m in MODELOS:
    if _m.get("trend") and _m["trend"] not in _IDS_TRENDS:
        del _m["trend"]
# "em alta" acompanha o Radar: modelo ligado a trend no pico fica em alta, os outros ligados a trends não
_CRESC = {t["id"]: t["crescimento"] for t in TRENDS}
for _m in MODELOS:
    if _m.get("trend"):
        _m["emAlta"] = _CRESC[_m["trend"]] == "no-pico"


def main():
    """Gera o catálogo em partes de até ~50 KB (o GitHub do app aceita arquivos menores).
    Uso: python3 gerar.py <pasta> [prefixo]  -> <pasta>/<prefixo>_1.json ... e <prefixo>_indice.json"""
    pasta = sys.argv[1] if len(sys.argv) > 1 else "."
    prefixo = sys.argv[2] if len(sys.argv) > 2 else "modelos"
    ids = [m["id"] for m in MODELOS]
    assert len(ids) == len(set(ids)), "id repetido"
    cats = [{"id": i, "nome": n} for i, n in CATEGORIAS]
    hoje = date.today().isoformat()
    partes, atual = [], []
    for m in MODELOS:
        atual.append(m)
        if len(json.dumps(atual, ensure_ascii=False, separators=(",", ":")).encode()) > 48000:
            partes.append(atual[:-1]); atual = [m]
    if atual: partes.append(atual)
    import os
    for k, lista in enumerate(partes, 1):
        with open(os.path.join(pasta, f"{prefixo}_{k}.json"), "w", encoding="utf-8") as f:
            json.dump({"versao": 1, "atualizado": hoje, "categorias": cats, "modelos": lista}, f, ensure_ascii=False, separators=(",", ":"))
    with open(os.path.join(pasta, f"{prefixo}_indice.json"), "w", encoding="utf-8") as f:
        json.dump({"versao": 1, "atualizado": hoje, "partes": len(partes), "total": len(MODELOS)}, f)
    print(len(MODELOS), "modelos em", len(partes), "partes")


if __name__ == "__main__":
    main()
