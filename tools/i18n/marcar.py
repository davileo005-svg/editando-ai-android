#!/usr/bin/env python3
"""
Marca os textos visíveis do app com tr("...") para tradução.
Lê o código Kotlin com um leitor de strings de verdade (entende "${...}", strings dentro de
expressões, comentários e raw strings). Textos com variáveis viram tr("... {0} ...", var).

Uso: python3 marcar.py <pasta-java> [--aplicar]   (sem --aplicar só lista)
Saída: chaves.json com todos os textos marcados.
"""
import json
import os
import re
import sys

PULAR_ARQUIVOS = {"Idioma.kt", "Chaves.kt", "Batida.kt", "Modelo.kt", "Motor.kt", "Catalogo.kt", "TelaModelos.kt",
                  "TelaUsarModelo.kt", "ExportarModelo.kt", "TelaRadar.kt", "TelaReenquadrar.kt",
                  # análises que comparam palavras em português (não são textos de tela)
                  "GanchoTexto.kt", "Sincronia.kt",
                  # técnicos (cabeçalhos de arquivo, chaves de cache, relatório para o suporte em português)
                  "Audio.kt", "Erros.kt", "Legenda.kt", "Tema.kt", "Dsp.kt", "FigurinhasProvider.kt", "Mp3.kt", "Gif.kt", "WebpAnimado.kt"}
MARCAS = ("Editando.ai", "WhatsApp", "Google", "Instagram", "TikTok", "YouTube", "Kwai", "Supabase", "MP3", "GIF", "MP4")


def ler_string(s, i):
    """s[i] é a aspa de abertura (não raw). Devolve (fim_exclusivo, partes) onde partes = [('t', texto) | ('e', expr) | ('v', nome)]."""
    assert s[i] == '"'
    j = i + 1
    partes = []
    buf = []
    while j < len(s):
        c = s[j]
        if c == '\\':
            buf.append(s[j:j + 2]); j += 2; continue
        if c == '"':
            if buf: partes.append(('t', ''.join(buf)))
            return j + 1, partes
        if c == '$':
            if j + 1 < len(s) and s[j + 1] == '{':
                if buf: partes.append(('t', ''.join(buf))); buf = []
                k = j + 2; prof = 1
                while k < len(s) and prof > 0:
                    if s[k] == '"':
                        k, _ = ler_string(s, k); continue
                    if s[k] == '{': prof += 1
                    elif s[k] == '}': prof -= 1
                    k += 1
                partes.append(('e', s[j + 2:k - 1])); j = k; continue
            m = re.match(r'\$([A-Za-z_][A-Za-z0-9_]*)', s[j:])
            if m:
                if buf: partes.append(('t', ''.join(buf))); buf = []
                partes.append(('v', m.group(1))); j += len(m.group(0)); continue
        if c == '\n':
            return None, None  # string quebrada: desiste
        buf.append(c); j += 1
    return None, None


def eh_texto_de_tela(texto_puro, linha_antes):
    t = texto_puro
    letras = re.findall(r'[A-Za-zÀ-ÿ]', t)
    if len(letras) < 2: return False
    if t.strip() in MARCAS: return False
    if t.startswith('/') or t.startswith('vnd.') or 'tudo bem? Hoje' in t or 'qué tal? Hoy' in t or 'how are you? Today' in t or 'ça va ? Aujourd' in t: return False
    if t in ("not confirmed", "tá bom"): return False
    sem_ph = re.sub(r'\bX\b', '', t)
    if len(re.findall(r'[A-Za-zÀ-ÿ]', sem_ph)) < 3: return False
    if ' ' not in t.strip() and '.' in t: return False
    if re.search(r'https?:|www\.|\.(kt|json|ttf|mp4|mp3|wav|onnx|bin|jpg|png|webp|txt|html)\b|^[a-z0-9_./:-]+$', t): return False
    if '/' in t and ' ' not in t: return False
    if re.fullmatch(r'%[0-9.]*[dsf]|[0-9:%.,\s-]+', t): return False
    # palavra única minúscula (ids, chaves de ajuste) não é texto de tela
    if ' ' not in t.strip() and t[:1].islower(): return False
    if re.fullmatch(r'[A-Z0-9_]+', t): return False          # CONSTANTES
    antes = linha_antes
    for ruim in ("const val", "Regex(", "@Suppress", "@file", "Log.", "getString(", "putString(", "getType(", "createChannel", "NotificationChannel(\"",
                 "Typeface.create(\"", "setRequestProperty(", "MediaStore", "parseColor(", "contains(\"", "startsWith(\"", "endsWith(\""):
        if ruim in antes[-60:]: return False
    if antes.rstrip().endswith("tr(") or antes.rstrip().endswith("traduzir("): return False
    return True


def processar(caminho, aplicar, chaves):
    s = open(caminho, encoding='utf-8').read()
    out = []
    i = 0
    n = len(s)
    mudou = 0
    while i < n:
        c = s[i]
        # comentários
        if s.startswith('//', i):
            j = s.find('\n', i); j = n if j < 0 else j
            out.append(s[i:j]); i = j; continue
        if s.startswith('/*', i):
            j = s.find('*/', i + 2); j = n if j < 0 else j + 2
            out.append(s[i:j]); i = j; continue
        if s.startswith('"""', i):
            j = s.find('"""', i + 3); j = n if j < 0 else j + 3
            out.append(s[i:j]); i = j; continue
        if c == "'":
            m = re.match(r"'(\\.|[^'\\])'", s[i:])
            if m: out.append(m.group(0)); i += len(m.group(0)); continue
        if c == '"':
            fim, partes = ler_string(s, i)
            if fim is None:
                out.append(c); i += 1; continue
            inicio_linha = s.rfind('\n', 0, i) + 1
            linha_antes = s[inicio_linha:i]
            if linha_antes.lstrip().startswith(("import ", "package ", "@")):
                out.append(s[i:fim]); i = fim; continue
            texto_puro = ''.join(p[1] if p[0] == 't' else ' X ' for p in partes)
            if partes and eh_texto_de_tela(texto_puro, linha_antes):
                chave = []
                args = []
                for tipo, v in partes:
                    if tipo == 't': chave.append(v)
                    else:
                        chave.append('{%d}' % len(args)); args.append(v)
                k = ''.join(chave)
                chaves.setdefault(k, os.path.basename(caminho))
                novo = 'tr("' + k + '"' + ''.join(', ' + a for a in args) + ')'
                out.append(novo); mudou += 1
            else:
                out.append(s[i:fim])
            i = fim; continue
        out.append(c); i += 1
    res = ''.join(out)
    if aplicar and mudou:
        if 'import ai.editando.app.tr' not in res and not res.startswith('package ai.editando.app\n'):
            res = re.sub(r'(\npackage [^\n]+\n)', r'\1\nimport ai.editando.app.tr\n', res, count=1)
        open(caminho, 'w', encoding='utf-8').write(res)
    return mudou


def main():
    raiz = sys.argv[1]
    aplicar = '--aplicar' in sys.argv
    chaves = {}
    total = 0
    for pasta, _, arqs in os.walk(raiz):
        for a in sorted(arqs):
            if not a.endswith('.kt') or a in PULAR_ARQUIVOS: continue
            m = processar(os.path.join(pasta, a), aplicar, chaves)
            total += m
            if m: print(f"{m:4d}  {os.path.relpath(os.path.join(pasta, a), raiz)}")
    json.dump(chaves, open('chaves.json', 'w', encoding='utf-8'), ensure_ascii=False, indent=0)
    print("marcados:", total, "textos diferentes:", len(chaves))


if __name__ == '__main__':
    main()
