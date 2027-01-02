#!/bin/bash
# Tira foto das telas da Vitrine (só na versão de teste). Uso: tools/telas.sh  (com um emulador ligado)
set -u
PKG=ai.editando.app
mkdir -p telas
APK=$(ls -t app/build/outputs/apk/debug/*.apk app/build/intermediates/apk/debug/*.apk 2>/dev/null | head -1)
adb install -r -t -g "$APK" || exit 1
adb shell settings put secure show_ime_with_hard_keyboard 0
# o aviso "Pixel Launcher não responde" é do emulador e tapa as fotos
adb shell settings put global hide_error_dialogs 1
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS >/dev/null 2>&1
adb logcat -c
foto() { # nome tela passo espera
  adb shell am start -W -n $PKG/.VitrineActivity --es idioma pt --es tela "$2" --ei passo "$3" --es tema escuro >/dev/null
  sleep "${4:-3}"
  adb exec-out screencap -p > "telas/$1.png"
}
while read -r nome tela passo espera; do
  [ -z "${nome:-}" ] && continue
  foto "$nome" "$tela" "$passo" "$espera" < /dev/null
done < tools/telas.txt
# mexendo de verdade na tela (Pixel 5): abrir as opções do "Editar tudo", trocar de estilo, desfazer e "Mudar aqui"
tirar() { sleep "${2:-2}"; adb exec-out screencap -p > "telas/$1.png"; }
foto toque_tudo_0 EditorReal 0 8; adb shell input tap 540 1847; tirar toque_tudo_1; adb shell input swipe 540 1900 540 1100 400; tirar toque_tudo_2
foto toque_estilo_0 EditorReal 2 9; adb shell input tap 497 1469; tirar toque_estilo_1 3; adb shell input tap 454 194; tirar toque_estilo_2 3; adb shell input tap 607 194; tirar toque_estilo_3 3
foto toque_mudar_0 EditorReal 2 9; adb shell input tap 540 797; tirar toque_mudar_1 3
# toca no que está escrito na tela, sem depender do lugar (o vídeo precisa estar parado)
tocar() {
  adb shell uiautomator dump /sdcard/t.xml >/dev/null 2>&1 < /dev/null
  p=$(adb exec-out cat /sdcard/t.xml < /dev/null | python3 -c '
import re,sys
x=sys.stdin.read()
for n in re.findall(r"<node [^>]*>", x):
    if "text=\"%s\"" % sys.argv[1] in n:
        a=list(map(int, re.search(r"bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", n).groups()))
        print((a[0]+a[2])//2, (a[1]+a[3])//2); break
' "$1")
  if [ -z "$p" ]; then echo "não achei na tela: $1"; return 1; fi
  adb shell input tap $p < /dev/null
}
# corrigir a legenda abre na fala em que o vídeo parou, pelos dois caminhos; depois a prévia volta na fala arrumada
foto legenda_0 EditorReal 3 9; tocar "Corrigir a legenda"; tirar legenda_1 3; tocar "Pronto"; tirar legenda_2 3
foto mudar_0 EditorReal 15 9; tocar "Legenda"; tirar mudar_1; tocar "Corrigir o que está escrito"; tirar mudar_2 3
# escolher um final toca a prévia nele
foto final_0 EditorReal 16 9; tocar "Escurecer"; tirar final_1 1; tirar final_2 1; adb shell input swipe 540 2000 540 1500 400; tirar final_3
# arrastar ou tocar num ponto de uma parte da tela
mexer() { # descrição, de x,y até x,y, em frações dela
  adb shell uiautomator dump /sdcard/t.xml >/dev/null 2>&1 < /dev/null
  p=$(adb exec-out cat /sdcard/t.xml < /dev/null | python3 -c '
import re,sys
f=list(map(float, sys.argv[2:6]))
for n in re.findall(r"<node [^>]*>", sys.stdin.read()):
    if "content-desc=\"%s\"" % sys.argv[1] in n:
        a=list(map(int, re.search(r"bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", n).groups()))
        w=a[2]-a[0]; h=a[3]-a[1]
        print(*(int(v) for v in (a[0]+w*f[0], a[1]+h*f[1], a[0]+w*f[2], a[1]+h*f[3]))); break
' "$@")
  if [ -z "$p" ]; then echo "não achei para mexer: $1"; return 1; fi
  adb shell input swipe $p "${6:-900}" < /dev/null
}
tocar_em() { mexer "$1" "$2" "$3" "$2" "$3" 60; }
# o rosto carregando num vídeo deitado, e depois a câmera mexendo só no meio
adb shell am force-stop $PKG
foto rosto_0 EditorDeitado 12 2; for i in 1 2 3; do tirar rosto_$i 0.4; done; sleep 20; tocar_em "Prévia do vídeo" 0.5 0.5; for i in 4 5 6 7 8 9; do tirar rosto_$i 0.5; done
foto semrosto_0 EditorSemRosto 8 4; for i in 1 2 3 4 5 6 7 8 9 10 11 12 13 14; do tirar semrosto_$i 1; done
# o Início no tema claro
adb shell am start -W -n $PKG/.VitrineActivity --es idioma pt --es tela InicioNovo --ei passo 0 --es tema claro >/dev/null; tirar inicio_claro 6
# a imagem em cima do vídeo: levar com o dedo, puxar o canto e escolher pelo toque em outra aba
I="Imagem em cima do vídeo"
foto imagem_0 EditorImagem 14 9; mexer "$I" 0.5 0.62 0.5 0.3; tirar imagem_1 2; mexer "$I" 0.82 0.44 0.95 0.5; tirar imagem_2 2
adb shell input swipe 540 1900 540 1300 400; sleep 1; tocar "Tela toda"; tirar imagem_3 2; tocar "Embaixo"; tirar imagem_4 2
foto imagem_5 EditorImagem 3 9; tocar_em "Prévia do vídeo" 0.5 0.62; tirar imagem_6 2
# no meio do gesto, com a linha de centro
(mexer "$I" 0.3 0.62 0.3 0.5 3000 &) ; tirar imagem_7 3.6
# a conferência: exporta vídeos de verdade e testa cada item, uma vez só. Com tools/so.txt, só os testes escritos nele.
bash tools/bateria.sh "$(cat tools/so.txt 2>/dev/null | tr -d '\r\n ')"
# sair do app no meio da exportação de um modelo, ficar 80 s fora e voltar: tem de terminar mesmo assim
cp telas/bateria/resultado.txt /tmp/res.txt
for t in 15_modelo_fora_do_app; do
  adb shell am force-stop $PKG; adb shell run-as $PKG rm -rf files/bateria
  adb shell am start -W -n $PKG/.VitrineActivity --es idioma pt --es tela Bateria --es so $t >/dev/null
  sleep 22; adb shell input keyevent KEYCODE_HOME; sleep 80
  adb shell input keyevent KEYCODE_APP_SWITCH; sleep 2; adb shell input keyevent KEYCODE_APP_SWITCH
  for i in $(seq 1 40); do sleep 5; adb exec-out run-as $PKG cat files/bateria/resultado.txt 2>/dev/null < /dev/null | tr -d '\r' > /tmp/r1.txt; grep -q "^FIM" /tmp/r1.txt && break; done
  adb exec-out screencap -p > telas/$t.png
  grep "^TESTE" /tmp/r1.txt >> /tmp/res.txt || echo "TESTE|$t|ERRO|não terminou" >> /tmp/res.txt
done
cp /tmp/res.txt telas/bateria/resultado.txt
adb logcat -d -b crash > telas/quedas.log
adb logcat -d "*:E" | tail -400 > telas/erros.log
cp -r app/build/reports/tests telas/testes 2>/dev/null
zip -qr telas.zip telas
exit 0
