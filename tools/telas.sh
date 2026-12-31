#!/bin/bash
# Tira foto das telas da Vitrine (só na versão de teste). Uso: tools/telas.sh  (com um emulador ligado)
set -u
PKG=ai.editando.app
mkdir -p telas
APK=$(ls -t app/build/outputs/apk/debug/*.apk app/build/intermediates/apk/debug/*.apk 2>/dev/null | head -1)
adb install -r -t -g "$APK" || exit 1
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
# a conferência inteira: exporta vídeos de verdade e testa cada item da atualização, uma vez só
bash tools/bateria.sh
adb logcat -d -b crash > telas/quedas.log
adb logcat -d "*:E" | tail -400 > telas/erros.log
cp -r app/build/reports/tests telas/testes 2>/dev/null
zip -qr telas.zip telas
exit 0
