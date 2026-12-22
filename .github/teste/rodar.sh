#!/bin/bash
# Roda dentro do emulador já ligado.
mkdir -p resultado
apk=$(find apk -name '*.apk' | head -1)
pkg=br.com.redefrontier.launcher.debug
aapt=$(ls "$ANDROID_HOME"/build-tools/*/aapt2 | sort -V | tail -1)
{ "$aapt" dump badging "$apk" | grep -E "^(package|sdkVersion|targetSdk|application-label:|native-code|uses-permission)"; ls -l "$apk"; } > resultado/apk.txt
# Android em português
adb root; sleep 3; adb wait-for-device
adb shell "setprop persist.sys.locale pt-BR; setprop ctl.restart zygote"; sleep 15
for i in $(seq 60); do [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = 1 ] && adb shell pm path android >/dev/null 2>&1 && break; sleep 2; done; sleep 15
[ -n "$TELA" ] && adb shell wm size "$TELA" && adb shell wm density "$DPI"; sleep 5
adb shell settings put global window_animation_scale 0
adb install -r -g "$apk" | tee -a resultado/apk.txt
adb shell pm grant $pkg android.permission.POST_NOTIFICATIONS || true
( while true; do adb logcat -v time; sleep 1; done ) > logcat-inteiro.txt 2>/dev/null &
reg=$!
python3 .github/teste/roteiro.py; cod=$?
kill $reg
mascara() { sed -E 's/([0-9]{1,3}\.){3}[0-9]{1,3}/x.x.x.x/g'; }
grep -vE "uiautomator|RuntimeInit|boot image|lock profiling|Shutting down VM" logcat-inteiro.txt | grep -E "AndroidRuntime|FATAL|DEBUG  |zalith|Zalith|jrelog|Frontier|ActivityManager.*(died|ANR|Killing)|lowmemory|OutOfMemory" | mascara | tail -4000 | cut -c1-600 > resultado/logcat.txt
adb shell "run-as $pkg find . /sdcard/Android/data/$pkg -name '*.log' -o -name 'latest*.txt' -o -path '*crash-reports*' 2>/dev/null" | tr -d '\r' > resultado/registros.txt
adb shell "find /sdcard/Android/data/$pkg -type f \( -name '*.log' -o -path '*crash-reports/*' \) 2>/dev/null" | tr -d '\r' | head -8 | while read -r f; do adb exec-out cat "$f" < /dev/null | mascara | tail -3000 > "resultado/$(basename "$f").txt"; done
adb shell "du -sh /sdcard/Android/data/$pkg/files/* 2>/dev/null; df -h /data; cat /proc/meminfo | head -3" > resultado/espaco.txt
echo "codigo do roteiro: $cod" >> resultado/roteiro.txt
exit 0
