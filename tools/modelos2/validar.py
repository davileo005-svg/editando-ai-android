#!/usr/bin/env python3
"""Confere o catálogo gerado antes de publicar. Uso: python3 validar.py <pasta com modelos_K.json e modelos_indice.json>
Qualquer problema sai com erro: não publicar enquanto não passar."""
import glob, json, os, sys
AQUI = os.path.dirname(os.path.abspath(__file__)); A = os.path.join(AQUI, "../../app/src/main/assets/")
FOTOS = json.load(open(A + "fotos.json")); FAIXAS = {f["id"] for f in json.load(open(A + "faixas.json"))}
V = {"mov": "nenhum zoom_in zoom_out ken_burns pulso batida_zoom tremer tremer_forte balanco girar_entrada deslizar_esq deslizar_dir subir descer zoom_rapido respirar giro3d espelho zoom_batida flutuar",
     "ent": "corte flash flash_preto fade zoom zoom_out deslizar deslizar_esq subir descer", "filtro": "nenhum pb noir cinema quente frio vintage desbotado contraste",
     "estilo": "frase limpo editorial chapado narrador notificacao msg_ele msg_eu player bloqueio busca recibo lista comentario papelzinho",
     "anim": "nenhuma pop zoom fade subir descer batida palavra maquina", "fonte": "classica inter poppins anton bebas instrument caveat courier montserrat playfair",
     "foto_anim": "nenhuma pop carimbo fade subir descer esquerda direita cair"}
V = {k: set(v.split()) for k, v in V.items()}

def main():
    pasta = sys.argv[1]; erros = []; ids = []
    ind = json.load(open(pasta + "/modelos_indice.json")); partes = sorted(glob.glob(pasta + "/modelos_[0-9]*.json"))
    if ind["partes"] != len(partes): erros.append("o índice diz %d partes e há %d" % (ind["partes"], len(partes)))
    for f in partes:
        cat = json.load(open(f)); cats = {c["id"] for c in cat["categorias"]}
        for m in cat["modelos"]:
            e = lambda s: erros.append(m["id"] + ": " + s)
            if m["id"] in ids: e("id repetido")
            ids.append(m["id"])
            def vale(campo, valor, onde=None):
                if valor is not None and valor not in V[onde or campo]: e(f"{campo} desconhecido: {valor}")
            for k in ("pt", "en", "es"):
                if not m["nome"].get(k): e("nome sem " + k)
            if set(m["categorias"]) - cats: e("categoria desconhecida")
            if m["musica"]["faixa"] not in FAIXAS: e("música desconhecida")
            grupos = []
            for i, c in enumerate(m["cenas"]):
                g = [x["g"] for x in c["fotos"]] if c.get("fotos") else [("g", c["grupo"]) if c.get("grupo") else ("i", i)]
                grupos += [("g", x) if isinstance(x, int) else x for x in g]
                vale("mov", c.get("mov")); vale("ent", c.get("ent")); vale("filtro", c.get("filtro"))
                if not .15 <= c["dur"] <= 30: e("cena com duração %.2f" % c["dur"])
                for x in c.get("fotos", []): vale("foto_anim", x.get("anim"))
            vale("filtro", m["filtro"])
            if len(set(grupos)) != len(m["capas"]): e("%d mídias e %d fotos de capa" % (len(set(grupos)), len(m["capas"])))
            for c in m["capas"]:
                if c not in FOTOS: e("foto de capa inexistente: " + c)
            for x in m["camadas"] + [t for c in m["cenas"] for t in c["textos"]]:
                vale("estilo", x["estilo"]); vale("anim", x["anim"]); vale("fonte", x.get("fonte"))
                for k in ("en", "es"):
                    if len(x["t"]) > 1 and not x["t"].get(k): e("texto sem " + k)
            d = sum(c["dur"] for c in m["cenas"])
            if not 4 <= d <= 30: e("vídeo com %.1f s" % d)
    if len(ids) < 40: erros.append("só %d modelos" % len(ids))
    print("\n".join(erros) if erros else "%d modelos, tudo certo" % len(ids)); sys.exit(1 if erros else 0)

if __name__ == "__main__": main()
