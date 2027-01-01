# IRON ASCENT 3

An Arabic-first Android app for workouts, nutrition and progress tracking. The main features work offline, and your data stays on the phone.

تطبيق أندرويد عربي للتمرين والتغذية ومتابعة التقدم. الخصائص الأساسية تعمل بدون إنترنت، وبياناتك تبقى على هاتفك.

![Workout and nutrition screens](docs/screenshots.png)

This repository has the current version, 3.0.0. Version 2.2.0 is in [IRON_ASCENT_APP](https://github.com/Abdelrhman2371999/IRON_ASCENT_APP).

## Features

- **Training plans** for men and women, based on goal, experience, equipment and available days. Plans can be edited.
- **Set logging** with weight, repetitions and RIR (repetitions in reserve), and a suggestion for the next load.
- **Nutrition:** calorie, protein and water targets from the Mifflin-St Jeor equation, with editable meals.
- **Progress:** weight history, weekly report, progress photos, badges and challenges.
- **Reminders** for meals and workouts, and a home-screen widget.
- **IRON AI:** a rule-based assistant that runs on the phone, without an API key.
- **Languages:** Egyptian Arabic, Standard Arabic and English.

## Privacy

- No account, and no data is uploaded by the app.
- Android cloud backup is turned off. Use the encrypted export (AES-GCM) in the profile screen to move your data.
- Web search is optional and opens in your browser after you agree.

Details: [PRIVACY_POLICY.md](PRIVACY_POLICY.md)

## Get the APK

- **Download:** [Google Drive folder](https://drive.google.com/drive/folders/1crLIsu3hn63VU13fN3Q-QbLTXSrVxIzq?usp=sharing)
- **From GitHub Actions:** open **Actions**, choose the latest successful *Build IRON ASCENT APK* run, and download the `IRON-ASCENT-3.0.0-APK` artifact.

These are debug builds for testing. Android asks you to allow installation from unknown sources.

## Build it yourself

You need JDK 17, Android SDK 35 and Gradle 8.11.1.

```bash
git clone https://github.com/Abdelrhman2371999/FitLadyApptest.git
cd FitLadyApptest
gradle :app:assembleDebug
```

The APK is created in `app/build/outputs/apk/debug/`. The workflow also downloads exercise photos from Wikimedia Commons. Without them, the app shows its own illustrations.

## Project structure

| Path | Content |
|---|---|
| `app/src/main/assets/www/index.html` | The user interface and all app logic (HTML, CSS, JavaScript) |
| `app/src/main/java/com/ironascent/app/` | Android WebView, reminders, widget |
| `.github/workflows/build-apk.yml` | APK build |
| [PHOTO_CREDITS.md](app/src/main/assets/www/PHOTO_CREDITS.md) | Photo sources and licences |
| [store-listing](store-listing/README.md) | Google Play texts and graphics |

## Health note

Calories, protein, BMI and training suggestions are estimates, not medical advice. Ask a qualified professional if you have pain, an injury or a medical condition.

---

Developed by [Abdelrhman Hamed](https://github.com/Abdelrhman2371999). © 2026 IRON ASCENT
