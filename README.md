# Hisab Rizu — Android starter project

A Kotlin + Jetpack Compose Android starter for a bilingual (Bangla/English) personal finance tracker.

## Included in this first build
- Blue/navy dashboard
- Add income and expense transactions
- Local on-device persistence
- Savings calculation
- Monthly budget field
- Summary report and PDF export
- Basic app password gate and lock action
- Bangla/English UI toggle

## Important limitations of this starter
- This is an initial MVP scaffold, not a production-audited finance app.
- Password is stored in app preferences in this prototype; replace with Android Keystore-backed hashing before public release.
- Transactions currently persist locally on this device only; no cloud sync or account recovery.
- Monthly report totals currently aggregate all saved transactions rather than filtering by calendar month.
- PDF export currently uses Android's built-in PDF canvas and English labels; Bangla font shaping should be added before release.
- No APK is included because this workspace has no Android SDK/Gradle build environment. Build with Android Studio (JDK 17, Android SDK 35) by opening this folder and selecting Build > Build Bundle(s) / APK(s) > Build APK(s).

## Build
Open this project in Android Studio. Let Gradle sync, then Build > Build Bundle(s) / APK(s) > Build APK(s).
