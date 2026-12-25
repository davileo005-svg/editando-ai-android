#!/usr/bin/env python3
"""Desenha os modelos com o motor do próprio app (Motor.kt), sem celular, para conferir com os olhos antes de publicar.
Uso: python3 ver.py <pasta com modelos_K.json> <pasta de saída> [id1,id2,...]
Gera uma tira por modelo (capa + 5 instantes) e folhas folha_0.jpg, folha_1.jpg... com 8 modelos cada.
Precisa de Java, do Gradle em /opt/gradle, do Maven em /opt/maven, de npm e do Pillow. Só para ver: não entra no app."""
import glob, io, json, os, shutil, subprocess, sys, urllib.request
from concurrent.futures import ThreadPoolExecutor
from PIL import Image, ImageDraw
AQUI = os.path.dirname(os.path.abspath(__file__)); RAIZ = os.path.abspath(os.path.join(AQUI, "../../.."))
KT = os.path.join(RAIZ, "app/src/main/java/ai/editando/app/modelos"); T = "/tmp/previa_modelos"
FONTES = {"classica": "montserrat@0.4.2 600SemiBold/Montserrat_600SemiBold", "montserrat": "montserrat@0.4.2 900Black/Montserrat_900Black", "poppins": "poppins@0.4.1 800ExtraBold/Poppins_800ExtraBold",
    "anton": "anton@0.4.2 400Regular/Anton_400Regular", "bebas": "bebas-neue@0.4.1 400Regular/BebasNeue_400Regular", "inter": "inter@0.4.3 800ExtraBold/Inter_800ExtraBold",
    "instrument": "instrument-serif@0.4.1 400Regular_Italic/InstrumentSerif_400Regular_Italic", "caveat": "caveat@0.4.2 700Bold/Caveat_700Bold", "courier": "courier-prime@0.4.1 700Bold/CourierPrime_700Bold"}

def fontes():
    os.makedirs(T + "/fontes", exist_ok=True)
    for n, v in FONTES.items():
        if os.path.exists(f"{T}/fontes/{n}.ttf"): continue
        pac, arq = v.split(); d = f"{T}/npm/{n}"; os.makedirs(d, exist_ok=True)
        subprocess.run(["npm", "pack", "-s", "@expo-google-fonts/" + pac], cwd=d, check=True, stdout=subprocess.DEVNULL)
        subprocess.run(["tar", "xzf", glob.glob(d + "/*.tgz")[0]], cwd=d, check=True)
        shutil.copy(f"{d}/package/{arq}.ttf", f"{T}/fontes/{n}.ttf")

def fotos(nomes):
    os.makedirs(T + "/fotos", exist_ok=True)
    lista = json.load(open(os.path.join(RAIZ, "app/src/main/assets/fotos.json")))
    def uma(n):
        if os.path.exists(f"{T}/fotos/{n}.png"): return
        im = Image.open(io.BytesIO(urllib.request.urlopen(lista[n]["url"], timeout=60).read())).convert("RGB")
        if im.width > im.height:
            w = int(im.height * .8); x = int(min(max(0, im.width * lista[n]["foco"] - w / 2), im.width - w)); im = im.crop((x, 0, x + w, im.height))
        im.thumbnail((480, 900)); im.save(f"{T}/fotos/{n}.png")
    with ThreadPoolExecutor(8) as ex: list(ex.map(uma, nomes))

def main():
    pasta, saida = map(os.path.abspath, sys.argv[1:3]); so = sys.argv[3] if len(sys.argv) > 3 else ""
    os.makedirs(saida, exist_ok=True); fontes()
    shutil.rmtree(T + "/js", ignore_errors=True); os.makedirs(T + "/js")
    ms = []
    for f in sorted(glob.glob(pasta + "/modelos*_[0-9]*.json")):
        shutil.copy(f, T + "/js/modelos2_" + f.split("_")[-1]); ms += json.load(open(f))["modelos"]
    ms = [m for m in ms if not so or m["id"] in so.split(",")]
    fotos({c for m in ms for c in m["capas"]})
    L = "/opt/gradle/lib/"; cp = ":".join(sum((glob.glob(L + p) for p in ("kotlin-compiler-embeddable-*.jar", "kotlin-stdlib-2*.jar", "kotlin-script-runtime*.jar", "kotlin-reflect*.jar", "kotlin-daemon-embeddable*.jar", "trove4j*.jar", "annotations*.jar", "kotlinx-coroutines-core*.jar")), []))
    lib = glob.glob(L + "kotlin-stdlib-2*.jar")[0] + ":" + glob.glob("/opt/maven/lib/gson*.jar")[0]
    open(T + "/b.kt", "w").write("package ai.editando.app.modelos\nobject Batida{fun bpmPadrao(e:String)=112}\n")
    subprocess.run(["java", "-cp", cp, "org.jetbrains.kotlin.cli.jvm.K2JVMCompiler", "-no-stdlib", "-no-reflect", "-nowarn", "-cp", lib, "-d", T + "/o"] + [f"{AQUI}/{x}.kt" for x in ("g", "t", "j", "main")] + [T + "/b.kt"] + [f"{KT}/{x}.kt" for x in ("Modelo", "Motor", "Elementos")], check=True)
    subprocess.run(["java", "-Djava.awt.headless=true", "-cp", T + "/o:" + lib, "MainKt", T + "/js", T + "/fotos", T + "/fontes", saida] + ([so] if so else []), check=True)
    for p in range(0, len(ms), 8):
        im = Image.new("RGB", (1870, 1200), "#777"); d = ImageDraw.Draw(im)
        for k, m in enumerate(ms[p:p + 8]):
            t = Image.open(f"{saida}/{m['id']}.png").convert("RGB"); t.thumbnail((925, 282)); x, y = k % 2 * 935, k // 2 * 300
            im.paste(t, (x, y + 16)); d.text((x + 3, y + 2), m["id"], fill="yellow")
        im.save(f"{saida}/folha_{p // 8}.jpg", quality=88)
    print(len(ms), "modelos desenhados em", saida)

if __name__ == "__main__": main()
