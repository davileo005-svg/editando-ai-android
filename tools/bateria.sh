#!/bin/bash
# Testa a atualização inteira UMA vez, com o emulador (ou celular) ligado e o app de teste já compilado.
#   tools/bateria.sh                      testa tudo
#   tools/bateria.sh 05_estilo_viral,13_desfazer   repete só esses
# Resultado: telas/bateria/resultado.txt e os vídeos exportados na mesma pasta. Sai com 1 se algo falhou.
set -u
export MSYS_NO_PATHCONV=1   # no Git Bash do Windows, não mexer nos caminhos do celular
PKG=ai.editando.app
SO="${1:-}"
LIMITE=$(( ${LIMITE_MIN:-45} * 60 ))
# compilado para um processador só, o Gradle deixa o app em build/intermediates (e como "só para teste", daí o -t)
APK=$(ls -t app/build/outputs/apk/debug/*.apk app/build/intermediates/apk/debug/*.apk 2>/dev/null | head -1)
[ -n "$APK" ] || { echo "Falta compilar o app de teste (assembleDebug)"; exit 2; }
adb install -r -t -g "$APK" || exit 2
adb shell svc power stayon true
adb shell am force-stop $PKG
adb logcat -b all -c
RES=telas/bateria/resultado.txt
mkdir -p telas/bateria
adb shell run-as $PKG rm -rf files/bateria
ler() { adb exec-out run-as $PKG cat files/bateria/resultado.txt 2>/dev/null < /dev/null | tr -d '\r' | grep -E "^(TESTE|FIM)\|" > "$RES"; }
abrir() {
  if [ -n "$SO" ]; then adb shell am start -W -n $PKG/.VitrineActivity --es idioma pt --es tela Bateria --es so "$SO" >/dev/null
  else adb shell am start -W -n $PKG/.VitrineActivity --es idioma pt --es tela Bateria >/dev/null; fi
}
abrir; quedas=0
ini=$(date +%s); feitos=0; ultimo=$ini; motivo=""
while true; do
  sleep 5
  ler
  n=$(grep -c "^TESTE|" "$RES")
  if [ "$n" -gt "$feitos" ]; then grep "^TESTE|" "$RES" | tail -n $((n - feitos)) | sed 's/^TESTE|//'; feitos=$n; ultimo=$(date +%s); fi
  grep -q "^FIM|" "$RES" && break
  agora=$(date +%s); caiu=""
  [ -z "$(adb shell pidof $PKG | tr -d '\r')" ] && caiu="o app fechou"
  [ $((agora - ultimo)) -gt 420 ] && caiu="7 minutos parado"
  if [ -n "$caiu" ]; then   # o teste que derrubou o app fica marcado com erro e a conferência segue do próximo
    quedas=$((quedas + 1)); ultimo=$agora
    [ $quedas -gt 5 ] && { motivo="$caiu mais de 5 vezes"; break; }
    echo "($caiu: abrindo de novo e seguindo do próximo)"
    adb shell am force-stop $PKG; abrir
  fi
  [ $((agora - ini)) -gt $LIMITE ] && { motivo="passou do tempo máximo"; break; }
done
adb logcat -d -b crash > telas/bateria/quedas.log
adb logcat -d "*:E" 2>/dev/null | tail -300 > telas/bateria/erros.log
[ -n "$motivo" ] && echo "PAROU|$motivo" >> "$RES"
for f in $(adb shell run-as $PKG ls files/bateria | tr -d '\r' | grep mp4); do adb exec-out run-as $PKG cat "files/bateria/$f" < /dev/null > "telas/bateria/$f"; done
echo "----"; grep -E "\|ERRO\||^PAROU|^FIM" "$RES"
grep -qE "\|ERRO\||^PAROU" "$RES" && exit 1
exit 0
