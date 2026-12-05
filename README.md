# Révjog — Right of Crossing (1526)

*„A ritkaság adja az erőt.” / “Rarity gives strength.”*

**Révjog** is a complete, offline-first Android abstract strategy board game built in **Kotlin** with **Jetpack Compose (Material 3)**, **Clean Architecture & MVVM**, **Hilt**, **Room**, **Jetpack DataStore**, and a **pure Kotlin game & AI engine**.

Its visual identity draws artistic inspiration from sixteenth-century Hungarian Renaissance craftsmanship (1526) and the crossings of the Danube and Tisza rivers. This historical framing is purely artistic — Révjog is a modern original abstract strategy design.

## Features

- **Strict Official Rules**: 6×6 grid (A–F, 1–6), 18 Light and 18 Dark discs, two-phase turns (**Proposal** → **Allocation**), alternating roles, zero chance mechanics, and the **Law of Rarity** across all 25 overlapping 2×2 squares.
- **Four Game Modes**:
  - Local Multiplayer (Single-round casual or Official two-round competitive)
  - Player vs. Computer (5 AI levels: Beginner, Easy, Medium, Hard, Master)
  - Computer vs. Computer (independent AI difficulties, speed control, pause/resume)
  - Practice Mode (unlimited time, undo, strategic hints — strictly disabled in official competitive matches)
- **Full Bilingual Localization**: Native **Hungarian** (primary/fallback) and **English**, following device locale with in-app manual switching.
- **Three Historical Board Themes**: *A paraszt táblája* (Peasant's Board), *A kereskedő táblája* (Merchant's Board), and *A nemes táblája* (Noble's Board).
- **Persistence & Replay**: Auto-save of unfinished games (including active proposal/allocation phase), complete match history, and step-by-step replay viewer.
- **Interactive 8-Step Tutorial**, **Statistics**, **10 Objective Achievements**, **Original Synthesized Audio & Haptics**, and **Accessibility** (TalkBack content descriptions, high-contrast mode, color-independent disc symbols).
- **100% Offline & Private**: Zero internet permissions, no ads, no analytics, no accounts.

## Build & Installation Instructions

### Requirements
- Android Studio Ladybug (2024.2) or newer
- JDK 17
- Android SDK Platform 35 (Compile/Target SDK 35, Min SDK 26)
- Gradle 8.10.2 (managed automatically via Android Studio or GitHub Actions)

### Building Locally
1. Extract `Revjog-1.0.0-Android-Project.zip`.
2. Open the `Revjog` directory in **Android Studio**.
3. Let Android Studio sync Gradle and download dependencies from Google Maven / Maven Central.
4. Run unit tests:
   ```bash
   gradle :engine:test :app:testDebugUnitTest
   ```
5. Build a Debug APK:
   ```bash
   gradle :app:assembleDebug
   ```
   Output: `app/build/outputs/apk/debug/app-debug.apk`
6. Build an unsigned Release Android App Bundle (AAB):
   ```bash
   gradle :app:bundleRelease
   ```
   Output: `app/build/outputs/bundle/release/app-release.aab`

### Automated CI Build (GitHub Actions)
Push this project to a GitHub repository and trigger `.github/workflows/android-build.yml` to automatically run all unit tests and download the compiled Debug APK and Release AAB artifacts.

## Build Verification Notice
This project was authored and mathematically verified in an offline Linux sandbox without Android SDK, Gradle, or `kotlinc` installed. Consequently, APK/AAB compilation and Gradle/JUnit execution have **not** been executed in this environment; all 10,000+ round rule & balance simulations were executed using the companion Python mirror (`simulation/revjog_sim.py`, documented in `docs/TESTING_REPORT.md`).

## Documentation
- [Software Architecture](docs/ARCHITECTURE.md)
- [Játékszabályok (Magyar)](docs/RULES_HU.md)
- [Game Rules (English)](docs/RULES_EN.md)
- [AI Algorithm Design](docs/AI_ALGORITHM.md)
- [Testing & Simulation Report](docs/TESTING_REPORT.md)
- [Third-Party Licenses & Asset Attribution](THIRD_PARTY_LICENSES.md)
