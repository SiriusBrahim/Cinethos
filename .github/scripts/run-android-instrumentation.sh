#!/usr/bin/env bash
# Runs connected Compose instrumentation tests on the CI emulator, keeps the
# Gradle log and pulls generated theme screenshots for artifact upload.
set -u

mkdir -p android/app/build/outputs/screenshots
cd android || exit 1

gradle connectedDebugAndroidTest --no-daemon --build-cache \
  -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true \
  > app/build/outputs/connected-test.log 2>&1
status=$?
cat app/build/outputs/connected-test.log

{
  echo "adb root:"
  adb root || true
  sleep 2
  adb wait-for-device || true
  sleep 2
  echo "adb shell id:"
  adb shell id || true
  echo "packages:"
  adb shell pm list packages | grep cinethos || true
  for dir in /sdcard/Android/media/app.cinethos.mobile/screenshots /storage/emulated/0/Android/media/app.cinethos.mobile/screenshots /data/user/0/app.cinethos.mobile/files/screenshots /data/data/app.cinethos.mobile/files/screenshots; do
    echo "adb pull $dir:"
    adb pull "$dir" app/build/outputs/screenshots || true
  done
  if ! ls app/build/outputs/screenshots/*.png >/dev/null 2>&1; then
    echo "run-as tar fallback:"
    if adb exec-out run-as app.cinethos.mobile sh -c 'cd files/screenshots && tar -cf - .' > /tmp/cinethos-screenshots.tar 2>> app/build/outputs/screenshot-pull.log; then
      tar -xf /tmp/cinethos-screenshots.tar -C app/build/outputs/screenshots || true
    fi
  fi
  echo "pulled files:"
  find app/build/outputs/screenshots -type f | sort || true
} >> app/build/outputs/screenshot-pull.log 2>&1

if [ "$status" -ne 0 ]; then
  {
    echo '### Connected test failure excerpt'
    echo '```'
    tail -n 80 app/build/outputs/connected-test.log
    echo '```'
  } >> "${GITHUB_STEP_SUMMARY:-/dev/null}"
fi

exit "$status"
