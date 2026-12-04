# Habit System

A gamified habit tracker for Android. Every habit is a daily quest; clearing quests earns XP and a proportional share of the week's stat points, XP raises your level, your level sets your rank (E → S) with its own emblem and level-up sequence. Miss quests and you take HP damage. Built with Kotlin, Jetpack Compose and Room. No accounts, no network, all data stays on the phone.

Game rules: see [docs/GAME_DESIGN.md](docs/GAME_DESIGN.md). Every tunable number lives in `app/src/main/java/com/stark/habitsystem/game/GameRules.kt`.

## Get the APK without installing anything

GitHub builds the APK for you.

1. Create a new repository on GitHub (public is simplest; private also works within the free monthly build allowance).
2. Upload this whole folder to it. Either drag the contents of the unzipped folder onto the repo page ("uploading an existing file"), or push with git:
   ```bash
   git init
   git add .
   git commit -m "Habit System"
   git branch -M main
   git remote add origin https://github.com/<you>/<repo>.git
   git push -u origin main
   ```
   If you drag-and-drop in the browser, make sure the `.github` folder and `gradlew` come along. Hidden folders are easy to miss; zipping and pushing with git avoids that.
3. Open the repo's **Actions** tab. A run called **Build APK** starts automatically on the first push. It takes about 5–10 minutes.
4. When it goes green, open the run and download **HabitSystem-debug-apk** under *Artifacts*. It's a ZIP containing `HabitSystem-debug.apk`.
5. Copy the APK to your phone (or download it there directly), tap it, and allow installation from that source when Android asks. Play Protect may ask you to confirm once; that's normal for an app that isn't from the Play Store.

Later changes: edit the code, push, download the new APK, install over the old one. Data is kept.

If a build fails, open the failed step, copy the red error block and send it back; Gradle errors are usually a one-line fix.

## Build locally instead

Android Studio (Ladybug or newer): *File → Open* this folder, let it sync, then *Build → Build App Bundle(s) / APK(s) → Build APK(s)*. Or from a terminal with the Android SDK installed: `./gradlew assembleDebug`. Output: `app/build/outputs/apk/debug/app-debug.apk`.

## Project layout

```
app/src/main/java/com/stark/habitsystem/
  data/        Room entities, DAOs, database
  game/        GameRules (all numbers), GameEngine (all logic), titles, presets
  ui/          Compose screens, components, theme, view model
  work/        WorkManager reminders + notification channel
.github/workflows/build-apk.yml   GitHub Actions: builds the debug APK on every push
docs/GAME_DESIGN.md               Rules reference
```

## Things to know

- The APK is debug-signed: fine for your own phone, not publishable to the Play Store as-is. Adding a release keystore is a 10-line change when you want it.
- Minimum Android 8.0 (API 26). Target Android 15 (API 35).
- Reminders use WorkManager, so they can drift by a few minutes under battery optimisation. Exact alarms are a possible upgrade.
- Day rollover defaults to midnight; change it in Settings if you're often up late.
