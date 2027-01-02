# Changelog

## 3.1.0

### Fixed

- Check marks stayed from last week, so a new week started as completed. Each week now starts clean.
- Every exercise showed an empty video player. It now shows the picture.
- The app drew under the status bar, navigation bar and keyboard on Android 15.
- The back button closed the app from any screen.
- Backups were sent as shared text, which can fail when there are progress photos. They are now saved as a file. Backups from 3.0 can still be restored.
- Reminders were not set again after restoring a backup. They are now also kept after a time zone change.
- Workout reminders came on rest days.
- Dates were one day behind after midnight, because they used UTC.
- Questions about chest training got a medical warning.
- A deleted weight still counted as the highest or lowest weight.
- A replaced exercise kept the picture of the old one. It can also be undone now.
- The strength chart mixed different exercises.

### Changed

- The APK is about 3 MB instead of 150 MB. The build downloaded large photos that the app did not use.
- The rest timer uses the rest time of each exercise and stays right when the phone pauses the app.
- The app no longer asks about the internet at every start, only the first time you open a web search.
- Calorie targets do not suggest losing weight below a normal BMI, or any weight change under 18.
- The screen stays on during a session, the last weight is filled in, and sets with body weight can be logged.
