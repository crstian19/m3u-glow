#!/usr/bin/env bash
# Fails when a release APK does not bundle the FFmpeg codec libraries for every ABI.
# M3U Glow ships them inside the APK and never downloads native code at runtime.
# Usage: testing/bin/verify-release-codecs.sh [apk...]  (defaults to the phone and TV release APKs)
set -euo pipefail

libraries=(avutil swresample swscale avcodec avformat media3ext mediainfo)
abis=(arm64-v8a armeabi-v7a x86 x86_64)

if [ "$#" -eq 0 ]; then
  set -- app/smartphone/build/outputs/apk/release/*.apk app/tv/build/outputs/apk/release/*.apk
fi

status=0
for apk in "$@"; do
  if [ ! -f "$apk" ]; then
    echo "missing APK: $apk" >&2
    status=1
    continue
  fi
  entries="$(unzip -Z1 "$apk")"
  apk_abis=()
  for abi in "${abis[@]}"; do
    if grep -q "^lib/$abi/" <<<"$entries"; then apk_abis+=("$abi"); fi
  done
  if [ "${#apk_abis[@]}" -eq 0 ]; then
    echo "$apk: no native libraries at all" >&2
    status=1
    continue
  fi
  for abi in "${apk_abis[@]}"; do
    for library in "${libraries[@]}"; do
      if ! grep -qx "lib/$abi/lib$library.so" <<<"$entries"; then
        echo "$apk: missing lib/$abi/lib$library.so" >&2
        status=1
      fi
    done
  done
  [ "$status" -eq 0 ] && echo "ok: $apk (${apk_abis[*]})"
done
exit "$status"
