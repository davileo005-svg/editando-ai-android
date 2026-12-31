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
# a conferência: exporta vídeos de verdade e testa cada item, uma vez só. Com tools/so.txt, só os testes escritos nele.
bash tools/bateria.sh "$(cat tools/so.txt 2>/dev/null | tr -d '\r\n ')"
adb logcat -d -b crash > telas/quedas.log
adb logcat -d "*:E" | tail -400 > telas/erros.log
cp -r app/build/reports/tests telas/testes 2>/dev/null
zip -qr telas.zip telas
exit 0
