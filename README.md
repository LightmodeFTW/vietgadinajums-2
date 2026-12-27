# Vietgādinājums — location reminders

A tiny, offline Android app. No account, no cloud, no internet needed
(except map tiles / address search when you pick a place).

Package: `lv.martins.vietgadinajums` · minSdk 26 · targetSdk 34 · Kotlin

## Latviski — kas tas ir

Maza lietotne, kas atgādina, kad tu ierodies kādā vietā vai no tās aizbrauc.

**Kā lietot:**
1. Atver lietotni → saraksts ar taviem atgādinājumiem. Spied **+**, lai
   uztaisītu jaunu. Spied uz atgādinājumu, lai redzētu pilnu tekstu.
2. Jauns atgādinājums: **Title** (rādās paziņojumā) un **Text** (pilnais
   teksts). Kartē pieskaries, lai noliktu punktu. Ar slīdni izvēlies
   rādiusu (50–1000 m, pēc noklusējuma 150 m). Aplis redzams kartē.
   Vari arī meklēt adresi vai spiest "Use my location". Vietai vari
   pierakstīt nosaukumu (piemēram, "Rimi").
3. Izvēlies: kad ierodies / kad aizbrauc / abi. Pēc noklusējuma —
   vienreizējs atgādinājums; ķeksītis "Repeat" — katru reizi.
4. **Save**. Kad ierodies vietā, augšā parādās paziņojums ar tavu
   **title**, kas **paliek, līdz pats to aizsvaipo**. Garš teksts
   salocītā veidā rāda sākumu, pavilkt uz leju — redzams viss teksts.
   Uzspied uz paziņojuma — atveras pilnais teksts lietotnē.
5. Sarakstā atgādinājumu var izslēgt/ieslēgt vai dzēst.

**No Google Keep:**
Keepā atver piezīmi → **Share** → izvēlies **Vietgādinājums**.
Piezīmes **title** lauks ienāk Title laukā, piezīmes teksts — Text laukā.
Ja piezīmei nav title, Title būs pirmās rindas pirmie ~50 burti.
(Keep nav publiska API, tāpēc Share ir integrācija — lietotne Keep
piezīmes tieši lasīt nevar.) Pēc tam tikai izvēlies vietu kartē un
spied Save — tieši tāpat kā taisot atgādinājumu lietotnē.

**Atļaujas, kas vajadzīgas (un kāpēc):**
- Precīza atrašanās vieta — lai telefons pamana, ka esi vietā.
- Atrašanās vieta fonā — **"Allow all the time"**. Bez tās Android
  lietotni fonā nemodina, un atgādinājums var nenostrādāt. Ja atteici,
  to var ieslēgt: Settings → Apps → Vietgādinājums → Permissions →
  Location → Allow all the time.
- Paziņojumi — lai atgādinājums vispār parādās.

**Svarīgi:**
- Karte ir OpenStreetMap (OSMDroid), atslēga nav vajadzīga. Kartes
  flīžu ielādei un adreses meklēšanai vajag internetu, bet pats
  atgādinājums strādā bezsaistē.
- Ģeofence darbojas caur Google Play Services (tāpat kā gandrīz visas
  Android atrašanās vietas lietotnes). Pēc telefona pārstartēšanas
  atgādinājumi tiek reģistrēti no jauna automātiski.
- Atgādinājumi glabājas tikai telefonā (viens JSON fails), nekur netiek sūtīti.
- Ikonas fons ir #6614B8 violets, piespraude balta, zvaniņš dzeltens.
  Adaptīvā ikona — balti stūri nav paredzēti.

## English — what it is

A tiny offline Android app for location reminders.

**How to use:**
1. Open the app → the list of your reminders. Tap **+** for a new one.
   Tap a reminder to see its full text.
2. New reminder: **Title** (shows in the notification) and **Text**
   (the full body). Tap the map to place a point. Slider sets the radius
   (50–1000 m, default 150 m). The circle is shown on the map. You can
   also search an address or tap "Use my location", and give the place
   a name (e.g. "Rimi").
3. Choose: when I arrive / when I leave / both. Default is one-off;
   tick "Repeat" to fire every time.
4. **Save**. When you arrive, a notification appears at the top with
   your **title** and **stays until you swipe it away yourself**. Long
   text is expandable (collapsed shows the start, pull down for the full
   text). Tap the notification to open the full text in the app.
5. The list lets you enable/disable or delete reminders.

**From Google Keep:**
In Keep, open a note → **Share** → **Vietgādinājums**. The note's
**title** field goes into the Title field, the note text into the Text
field. If the note has no title, the Title is the first ~50 characters
of the first line. (Keep has no public API, so Share is the integration
— the app cannot read Keep notes directly.) Then just pick a place on
the map and tap Save — exactly like making a reminder in the app.

**Permissions (and why):**
- Precise location — so the phone notices you are at the place.
- Background location — **"Allow all the time"**. Without it Android
  will not wake the app when you arrive. If you declined it: Settings →
  Apps → Vietgādinājums → Permissions → Location → Allow all the time.
- Notifications — so the reminder can appear at all.

**Notes:**
- Map is OpenStreetMap (OSMDroid), no API key. Map tiles and address
  search need internet once; the reminder itself works offline.
- Geofencing uses Google Play Services. After a reboot, enabled
  reminders are re-registered automatically.
- Reminders are stored only on the phone (one JSON file), nothing is sent anywhere.
- Icon: #6614B8 violet background, white pin, yellow bell. Adaptive
  icon — no white corners by design.

## Build — Android Studio

1. Open Android Studio → **Open** → choose this folder (`Vietgadinajums`).
2. Let it download the Gradle wrapper / SDK parts it asks for (first run).
3. Connect your phone (USB debugging) or start an emulator.
4. Press **Run ▶** (or Shift+F10). The app installs on the phone.

Command line (needs Android SDK + JDK 17):

```bash
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Note: this folder ships `gradle/wrapper/gradle-wrapper.properties` but no
`gradlew` script yet (it is normally generated on first import). Android
Studio generates it when you open the project. From a command line with
Gradle installed, run `gradle wrapper` once in this folder first.

Then install it on the phone:

```bash
adb install app/build/outputs/apk/debug/app-debug.apk
```

Requirements: Android Studio Hedgehog or newer, JDK 17, minSdk 26,
targetSdk 34. First build downloads dependencies from Google Maven —
that needs internet once.

## Project structure

```
app/src/main/
  AndroidManifest.xml          permissions, Share intent, boot receiver
  java/lv/martins/vietgadinajums/
    MainActivity.kt            reminder list, permission flow
    EditReminderActivity.kt    title + body + OSMDroid map picker + radius slider + address search
    DetailActivity.kt          full text, opened by tapping a notification
    Reminder.kt                data model (title/body) + JSON, incl. v1 "text" import
    ReminderStore.kt           JSON file storage (internal storage)
    GeofenceManager.kt         Play Services geofence register/remove
    GeofenceReceiver.kt        fires the notification on enter/exit
    BootReceiver.kt            re-registers geofences after reboot
    NotificationHelper.kt      sticky, expandable BigText notification
    PermissionHelper.kt        permission checks
    ReminderAdapter.kt         list rows
  res/layout/                  activity_main, activity_edit, activity_detail, item_reminder
  res/mipmap-*/                launcher icons (#6614B8, no white corners)
  res/mipmap-anydpi-v26/       adaptive icon (purple background + pin/bell foreground)
```

## Build with GitHub Actions (no Android Studio needed)

1. Create a free account at github.com, then create a new repository (public or private, either works).
2. Upload all files from this folder to that repository (web: Add file -> Upload files, or use git).
3. Go to the repository's Actions tab. The "Build APK" workflow should start automatically. Wait a few minutes for the green checkmark.
4. Click the finished run, scroll down to Artifacts, download `Vietgadinajums-debug-apk`.
5. Unzip it, copy `app-debug.apk` to your phone, tap it to install (allow installing from unknown sources / your browser if asked).
6. On first launch grant location, then choose "Allow all the time".
