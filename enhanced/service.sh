#!/system/bin/sh
cd "${0%/*}" || exit 1
[ "$(getprop ro.product.model)" = "RG DDS" ] || exit 0
while [ "$(getprop sys.boot_completed)" != 1 ]; do sleep 5; done
pkg=io.github.bestoko.ddsshot.enhanced
# Only start the bridge for the exact paired APK. Do not restart a stopped app.
while [ ! -e disable ] && [ ! -e remove ]; do
  apk=$(pm path --user 0 "$pkg" | sed -n '1s/^package://p')
  if [ -f "$apk" ] && [ "$(sha256sum "$apk" | cut -d' ' -f1)" = "$(cat apk.sha256)" ]; then
    CLASSPATH="$apk" app_process /system/bin --nice-name=dds-shot-enhanced io.github.bestoko.ddsshot.RootBridge
  fi
  sleep 10
  while ! pidof "$pkg" >/dev/null; do
    [ ! -e disable ] && [ ! -e remove ] || exit 0
    sleep 10
  done
done
