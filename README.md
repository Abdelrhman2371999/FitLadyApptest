# IRON ASCENT 3

[![Build](https://github.com/Abdelrhman2371999/FitLadyApptest/actions/workflows/build-apk.yml/badge.svg?branch=main)](https://github.com/Abdelrhman2371999/FitLadyApptest/actions/workflows/build-apk.yml)

An Arabic-first Android app for workouts, nutrition and progress tracking. The main features work offline, and your data stays on the phone.

تطبيق أندرويد عربي للتمرين والتغذية ومتابعة التقدم. الخصائص الأساسية تعمل بدون إنترنت، وبياناتك تبقى على هاتفك.

![Workout and nutrition screens](docs/screenshots.png)

Version 3.1.0. See the [changelog](CHANGELOG.md).

> **Version 4 is out.** It is a new app with programs, 93 exercises and a food log. See [IRON_ASCENT_APP](https://github.com/Abdelrhman2371999/IRON_ASCENT_APP).

## Features

- **Training plans** for men and women, based on goal, experience, equipment and available days. Plans can be edited.
- **Set logging** with weight, repetitions and RIR (repetitions in reserve), and a suggestion for the next load.
- **Nutrition:** calorie, protein and water targets from the Mifflin-St Jeor equation, with editable meals.
- **Progress:** weight history, weekly report, progress photos, badges and challenges.
- **Workout tools:** a picture and form notes for each exercise, a rest timer that matches the exercise, and a screen that stays on during the session.
- **Reminders** for meals, and for workouts on your training days. A home-screen widget shows today's workout.
- **IRON AI:** a rule-based assistant that runs on the phone, without an API key.
- **Language:** Arabic, with exercise names in English. Only the navigation bar is available in English.

## Privacy

- No account, and no data is uploaded by the app.
- Android cloud backup is turned off. Save an encrypted backup file (AES-GCM) in the profile screen to move your data.
- Web search is optional and opens in your browser after you allow it. You can change this in the profile screen.

Details: [PRIVACY_POLICY.md](PRIVACY_POLICY.md)

## Get the APK

- **Download:** [Google Drive folder](https://drive.google.com/drive/folders/1crLIsu3hn63VU13fN3Q-QbLTXSrVxIzq?usp=sharing)
- **From GitHub Actions:** open **Actions**, choose the latest successful *Build IRON ASCENT APK* run, and download the APK at the bottom of the page. You need to be signed in to GitHub.

Android asks you to allow installation from unknown sources. Files with `debug` in the name are for testing and cannot update an installed version. [SIGNING.md](SIGNING.md) explains how to build signed versions.

## Build it yourself

You need JDK 17, Android SDK 35 and Gradle 8.11.1.

```bash
git clone https://github.com/Abdelrhman2371999/FitLadyApptest.git
cd FitLadyApptest
gradle :app:assembleDebug
```

The APK is created in `app/build/outputs/apk/debug/`.

Run the app tests in Chromium:

```bash
pip install playwright && playwright install chromium
python tests/test_app.py
```

## Project structure

| Path | Content |
|---|---|
| `app/src/main/assets/www/index.html` | The user interface and all app logic (HTML, CSS, JavaScript) |
| `app/src/main/java/com/ironascent/app/` | Android WebView, reminders, widget |
| `tests/test_app.py` | Tests of the app logic and screens |
| `.github/workflows/build-apk.yml` | Tests, APK build and release |
| [PHOTO_CREDITS.md](app/src/main/assets/www/PHOTO_CREDITS.md) | Picture sources |
| [store-listing](store-listing/README.md) | Google Play texts and graphics |

## Health note

Calories, protein, BMI and training suggestions are estimates, not medical advice. Ask a qualified professional if you have pain, an injury or a medical condition.

---

Developed by [Abdelrhman Hamed](https://github.com/Abdelrhman2371999). © 2026 IRON ASCENT
