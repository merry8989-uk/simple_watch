# Simple Watch

Android home screen ka ek chhota clock widget — samay **seconds ke saath** dikhta hai (HH:MM:SS), bina kisi background service, permission ya notification ke.

```
┌──────────────────────────────┐
│ ● SIMPLE WATCH               │
│ 14:05:33                     │
│ Wednesday, 9 December        │
└──────────────────────────────┘
```

## Kya karta hai

- **Live seconds:** time Android ke native `Chronometer` view se tick hota hai, isliye per-second alarm ya service ki zarurat nahi — battery par asar na ke barabar.
- **24-hour HH:MM:SS:** `Chronometer` ka base aaj aadhi raat se calculate hota hai.
- **Khud refresh:** har ghante ek inexact alarm (self-heal) aur raat 12 baje ek alarm, taaki `24:00:00` na dikhe.
- **Date line:** device locale ke hisaab se (jaise `Wednesday, 9 December`).
- **Tap:** widget par tap karne se app khulta hai, jahan live preview aur ek-tap "pin widget" button hai.
- **Koi permission nahi:** manifest me koi permission declare nahi hai.

## Build

Zarurat: JDK 17, Android SDK (platform 34, build-tools 34.0.0).

```bash
# Gradle se
./gradlew assembleRelease
```

Ya Gradle ke bina, seedha build-tools se:

```bash
BT=$ANDROID_HOME/build-tools/34.0.0
AJ=$ANDROID_HOME/platforms/android-34/android.jar

$BT/aapt2 compile --dir app/src/main/res -o /tmp/res.zip
$BT/aapt2 link -o /tmp/base.apk -I $AJ --manifest app/src/main/AndroidManifest.xml \
  --java /tmp/gen --min-sdk-version 23 --target-sdk-version 34 \
  --version-code 1 --version-name 1.0 --auto-add-overlay /tmp/res.zip

javac -source 8 -target 8 -bootclasspath $AJ -classpath $AJ -d /tmp/classes \
  $(find app/src/main/java /tmp/gen -name "*.java")

java -cp $BT/lib/d8.jar com.android.tools.r8.D8 --lib $AJ --min-api 23 \
  --output /tmp/dex $(find /tmp/classes -name "*.class")

cd /tmp/dex && zip -q /tmp/base.apk classes.dex && cd -
$BT/zipalign -f -p 4 /tmp/base.apk /tmp/aligned.apk
java -cp $BT/lib/apksigner.jar com.android.apksigner.ApkSignerTool sign \
  --ks app/keystore/simplewatch.jks --ks-pass pass:simplewatch123 \
  --key-pass pass:simplewatch123 --ks-key-alias simplewatch \
  --out SimpleWatch.apk /tmp/aligned.apk
```

Signing key repo me nahi hai. Apni key banao:

```bash
keytool -genkeypair -keystore app/keystore/simplewatch.jks -alias simplewatch \
  -keyalg RSA -keysize 2048 -validity 10000
```

## Install

1. `SimpleWatch.apk` phone me kholo → Install ("Install unknown apps" allow karna padega).
2. App kholo → **Widget home screen par lagao** → Add confirm karo.
3. Ya home screen par khaali jagah dabaye rakho → Widgets → **Simple Watch**.

## Details

| | |
|---|---|
| Package | `com.simplewatch.widget` |
| minSdk | 23 (Android 6) |
| targetSdk | 34 (Android 14) |
| Widget size | 4x2 cells (resizable) |
| Permissions | koi nahi |

## Structure

```
app/src/main/java/com/simplewatch/widget/
  WatchWidgetProvider.java   # widget ka layout, Chronometer base, refresh alarms
  MainActivity.java          # live preview + pin-widget button
app/src/main/res/
  layout/widget_watch.xml    # widget ka layout
  xml/watch_widget_info.xml  # widget metadata (4x2, resizable)
```

## License

MIT
