#!/bin/bash
# Tira foto das telas da Vitrine (só na versão de teste). Uso: tools/telas.sh  (com um emulador ligado)
set -u
PKG=ai.editando.app
mkdir -p telas
adb install -r -g app/build/outputs/apk/debug/app-debug.apk || exit 1
adb shell settings put secure show_ime_with_hard_keyboard 0
adb logcat -c
foto() { # nome tela passo espera
  adb shell am start -W -n $PKG/.VitrineActivity --es tela "$2" --ei passo "$3" --es tema escuro >/dev/null
  sleep "${4:-3}"
  adb exec-out screencap -p > "telas/$1.png"
}
while read -r nome tela passo espera; do
  [ -z "${nome:-}" ] && continue
  foto "$nome" "$tela" "$passo" "$espera" < /dev/null
done < tools/telas.txt
# provas de exportação: o app exporta um vídeo de verdade e a gente olha os quadros
if [ -f tools/provas.txt ]; then
  while read -r nome passo; do
    [ -z "${nome:-}" ] && continue
    adb shell am start -W -n $PKG/.VitrineActivity --es tela Prova --ei passo "$passo" < /dev/null >/dev/null
    for i in $(seq 1 90); do
      sleep 2
      adb logcat -d -s Prova < /dev/null | grep -q "FIM $passo " && break
    done
    adb exec-out run-as $PKG cat files/prova_$passo.mp4 < /dev/null > "telas/$nome.mp4"
  done < tools/provas.txt
fi
adb logcat -d -s Prova > telas/provas.log
adb logcat -d -b crash > telas/quedas.log
adb logcat -d "*:E" | tail -400 > telas/erros.log
cp -r app/build/reports/tests telas/testes 2>/dev/null
zip -qr telas.zip telas
exit 0
