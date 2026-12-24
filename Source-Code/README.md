# ChitTrack (Android — Kotlin + Jetpack Compose + Room)

ChitTrack is an offline-first Android application for managing chit funds and self-help savings groups.

## Tech Stack
- **Language:** Kotlin 2.0.21
- **UI:** Jetpack Compose + Material 3 (BOM 2024.12.01)
- **Database:** Room 2.6.1 (SQLite) with KSP
- **Navigation:** Navigation Compose 2.8.5
- **Min SDK:** 24 (Android 7.0) | **Target / Compile SDK:** 35 (Android 15)
- **Package ID:** `com.chittrack.app`

## Project Features
- **Dashboard:** Blue & white overview showing total groups, total members, monthly collection progress, paid members, pending payments, overdue payments, and quick actions.
- **Groups:** Add, edit, safely delete/archive groups, view detailed group breakdown & upcoming turns.
- **Members:** Add, edit, view full member profile (contributions, payouts, WhatsApp reminder shortcut), safely delete/deactivate members.
- **Monthly Payments:** Group + month selector, green Paid / red Pending & Overdue indicators, duplicate-payment protection (UI + SQLite unique index), safe reversal/correction audit trail.
- **Auctions & Payouts:** Record winning member, turn number, bid discount, payout amount, linked payout status (`Paid` / `Scheduled`), upcoming turns, and safe reversal trail.
- **Payment Reminders:** Lists overdue/pending members and opens WhatsApp (manual confirmation only) with the pre-filled reminder message; logs every reminder locally.
- **History & Audit Trail:** Unified history of payments, reversals, auctions, payouts, and reminders with Group, Member, Month, and Category filters.

## Build & Run

### Prerequisites
- JDK 17 (`JAVA_HOME` configured)
- Android SDK with API 35 (`platform-tools`, `platforms;android-35`, `build-tools;35.0.0`)
- Gradle 8.9 (or Android Studio Ladybug / newer, which bundles JDK & Gradle)

### Unit Tests
```powershell
.\gradlew.bat testDebugUnitTest
```

### Debug APK
```powershell
.\gradlew.bat assembleDebug
```
Output: `app\build\outputs\apk\debug\app-debug.apk`

### Signed Release APK
1. Generate a signing keystore (keep this private — never commit it to Git):
   ```powershell
   keytool -genkeypair -v -keystore chittrack-release.jks -alias chittrack -keyalg RSA -keysize 2048 -validity 10000
   ```
2. Create `keystore.properties` in `Source-Code\` (ignored by `.gitignore`):
   ```properties
   storeFile=chittrack-release.jks
   storePassword=YOUR_STORE_PASSWORD
   keyAlias=chittrack
   keyPassword=YOUR_KEY_PASSWORD
   ```
3. Build the signed release APK:
   ```powershell
   .\gradlew.bat assembleRelease
   ```
Output: `app\build\outputs\apk\release\app-release.apk`

## Installing the APK on an Android Phone
- **Via USB (`adb`):**
  ```powershell
  adb install -r app\build\outputs\apk\debug\app-debug.apk
  ```
- **Manual transfer:** Copy the `.apk` to your phone, open it from the Files app, enable *Install unknown apps* for your file manager when prompted, and tap **Install**.
