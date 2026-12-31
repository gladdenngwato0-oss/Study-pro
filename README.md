# Study Pro

Study Pro is an Android application built with Kotlin and Jetpack Compose for Zimbabwean O Level (Forms 1–4) and A Level (Lower and Upper Sixth) students.

## Highlights

- **Interactive Digital Student ID**: Two-sided flip card with student portrait, credentials, deterministic QR verification matrix, linear barcode, enrolled subjects, inline photo update, full-screen presentation mode, and 2-page Front & Back PDF export.
- **ZIMSEC Syllabus Library**: Searchable O Level and A Level syllabus reference guides organized by subject and level, with administrator PDF upload support and links to official ZIMSEC resources.
- **Personal Timetable & Notebook**: Study planning around school hours, subject priorities, and session notes.
- **Examinations & Academic Reports**: Practice assessments, photo script upload flow, performance summaries, appeals, and PDF report/certificate export.
- **Role-Based Access**: Independent student registration with salted PBKDF2 password hashing and a separate administrator management vault.

> **Note**: This build uses local on-device storage (Room + DataStore) and clearly labeled sample AI preview responses. Live cloud sync and live AI tutoring require connecting a backend service.

## Repository Structure

- `app/` — Android application module (Kotlin, Jetpack Compose, Material 3, Room, DataStore)
- `study-pro.code-workspace` — Workspace configuration for VS Code / GitHub Codespaces
- `.github/workflows/android-ci.yml` — GitHub Actions workflow to run unit tests and build the debug APK

## Building with Gradle

Ensure you have JDK 17+ and the Android SDK configured, then run:

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

If `debug.keystore` is not present locally, decode `debug.keystore.base64` into `debug.keystore` before assembling the debug build.
