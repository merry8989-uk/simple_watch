# Simple Watch

Android home screen ka clock widget — samay **seconds ke saath**, poora customisable, aur background **transparent**.

```
┌──────────────────────────────┐
│ ● SIMPLE WATCH               │
│ 14:05:33                     │
│ Wednesday, 9 December        │
└──────────────────────────────┘
```

## Kya kya badal sakte ho (settings screen)

| Setting | Kya milta hai |
|---|---|
| **Background parda** | 0% (poora transparent) se 100% (solid card) tak slider — 10% ke steps |
| **Text ka color** | 8 ready colors (white, blue, cyan, green, amber, pink, red, black) |
| **Text ka size** | 24 sp se 72 sp |
| **Font** | Monospace ya Sans |
| **Time format** | 24-hour ya 12-hour (AM/PM) |
| **Seconds** | Dikhe ya na dikhe |
| **Date** | Dikhe ya na dikhe |
| **Label text** | Apna text (khaali chhodo to label hat jaata hai) |

Settings screen me upar ek **live preview** hai jo har second chalta hai — badlav turant widget par bhi lag jaate hain (koi save button nahi).

## Ticking kaise hota hai

- **Seconds on:** Android ka native `Chronometer` view khud tick karta hai — koi service nahi, koi per-second alarm nahi, koi notification nahi, battery par asar na ke barabar.
- **24-hour:** base aaj aadhi raat se calculate hota hai, display `14:05:33`.
- **12-hour:** ghante ka text + `MM:SS` chronometer + AM/PM; ghanta badalne par alarm se re-base hota hai.
- **Seconds off:** `HH:MM` ek TextView me, minute ke boundary par alarm se update; phone unlock (`USER_PRESENT`) par bhi turant refresh.
- **Self-heal:** har ghante ek inexact alarm, aur raat 12 baje ek alarm taaki `24:00:00` na dikhe.

## Permissions

Koi nahi. Manifest me ek bhi permission declare nahi hai.

## Build

Zarurat: JDK 17, Android SDK (platform 34, build-tools 34.0.0).

```bash
./gradlew assembleRelease
```

Ya Gradle ke bina, seedha build-tools se:

```bash
BT=$ANDROID_HOME/build-tools/34.0.0
AJ=$ANDROID_HOME/platforms/android-34/android.jar

$BT/aapt2 compile --dir app/src/main/res -o /tmp/res.zip
$BT/aapt2 link -o /tmp/base.apk -I $AJ --manifest app/src/main/AndroidManifest.xml \
  --java /tmp/gen --min-sdk-version 23 --target-sdk-version 34 \
  --version-code 2 --version-name 1.1 --auto-add-overlay /tmp/res.zip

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
2. App kholo → settings set karo → **Widget home screen par lagao** → Add confirm karo.
3. Ya home screen par khaali jagah dabaye rakho → Widgets → **Simple Watch**.

## Details

| | |
|---|---|
| Package | `com.simplewatch.widget` |
| Version | 1.1 (versionCode 2) |
| minSdk | 23 (Android 6) |
| targetSdk | 34 (Android 14) |
| Widget size | 4x2 cells (resizable) |
| Permissions | koi nahi |

## Structure

```
app/src/main/java/com/simplewatch/widget/
  Prefs.java                 # settings (SharedPreferences) + color/background tables
  WatchWidgetProvider.java   # widget layout, Chronometer base, alarms
  MainActivity.java          # settings screen + live preview + pin button
app/src/main/res/
  layout/widget_watch.xml        # monospace widget layout
  layout/widget_watch_sans.xml   # sans widget layout
  layout/activity_main.xml       # settings screen
  drawable/bg_00..bg_10.xml      # 11 transparency levels (rounded card)
  drawable/sw_0..sw_7.xml        # color swatches
  xml/watch_widget_info.xml      # widget metadata (4x2, resizable)
```

## License

MIT
