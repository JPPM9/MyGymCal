<div align="center">

<img src="docs/banner.png" width="100%" alt="MyGymCal: gym log and calorie tracker that never leaves your phone">

<p>
<img src="https://img.shields.io/badge/Android-8.0%2B-f0b65a?style=flat-square&labelColor=1a1512" alt="Android 8.0 or newer">
<img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-f0b65a?style=flat-square&labelColor=1a1512" alt="Kotlin and Jetpack Compose">
<img src="https://img.shields.io/badge/internet%20permission-none-f0b65a?style=flat-square&labelColor=1a1512" alt="No internet permission">
<img src="https://img.shields.io/badge/languages-DE%20%7C%20EN-f0b65a?style=flat-square&labelColor=1a1512" alt="German and English">
<img src="https://img.shields.io/badge/licence-MIT-f0b65a?style=flat-square&labelColor=1a1512" alt="MIT licence">
</p>

**A workout log and calorie tracker in one app, fully offline.**

<a href="https://github.com/JPPM9/MyGymCal/releases/latest"><img src="https://img.shields.io/badge/download-APK-f0b65a?style=for-the-badge&logo=android&logoColor=white&labelColor=1a1512" alt="Download the APK"></a>

[Download](#download) · [Screenshots](#screenshots) · [Designs](#six-designs) · [Features](#features) · [Build](#build) · [Licence](#licence)

</div>

## Why MyGymCal

Many fitness apps want an account, a subscription and your data on their servers. MyGymCal wants none of that.
It does not even have the permission to use the internet, so your workouts, meals and body data stay on your phone.
You can export everything as a file whenever you like.

## Download

Get the APK from the [latest release](https://github.com/JPPM9/MyGymCal/releases/latest), open it on your phone and allow your browser or file
manager to install apps when Android asks. Android 8.0 or newer. There is no update check inside the app,
because it has no internet access; new versions appear on the release page.

## Screenshots

| Home | Workout | Exercise guide |
|:---:|:---:|:---:|
| <img src="docs/screenshots/start.png" width="240" alt="Home"> | <img src="docs/screenshots/workout.png" width="240" alt="Workout"> | <img src="docs/screenshots/exercise.png" width="240" alt="Exercise guide"> |

| Food diary | Statistics | League |
|:---:|:---:|:---:|
| <img src="docs/screenshots/food.png" width="240" alt="Food diary"> | <img src="docs/screenshots/stats.png" width="240" alt="Statistics"> | <img src="docs/screenshots/league.png" width="240" alt="League"> |

<sub>All screenshots show made-up example data.</sub>

## Six designs

Pick the look you like in the settings. Every design has a light and a dark version, and you can change the accent colour.

| Calm | Glass | Sport |
|:---:|:---:|:---:|
| <img src="docs/designs/calm.png" width="200" alt="Calm"> | <img src="docs/designs/glass.png" width="200" alt="Glass"> | <img src="docs/designs/sport.png" width="200" alt="Sport"> |

| Nature | NatureFit | MonoFit |
|:---:|:---:|:---:|
| <img src="docs/designs/nature.png" width="200" alt="Nature"> | <img src="docs/designs/naturefit.png" width="200" alt="NatureFit"> | <img src="docs/designs/monofit.png" width="200" alt="MonoFit"> |

## Features

### 🏋️ Training

- Plans for the days you train, with plan suggestions and supersets
- **739 exercises** with instructions, drawings for many of them
- Guided workouts: last weights filled in, a suggestion for the next step, rest timer with notification
- Warm-up sets, set types, RPE and RIR, plate calculator
- Swap or add exercises while you train, keep separate training locations

### 🍎 Nutrition

- Calorie and macro targets for six goals, with a separate target for training days
- Food diary with **more than 18,000 entries**: German and Swiss food databases, dishes and branded products
- **Barcode scanner** for the bundled branded products, works offline
- Log recent foods with one tap, repeat a meal from the day before, save a meal as a dish
- Protein-rich meals at a glance, sort the search by protein
- Your own foods, water tracking, other sports and activities

### 📈 Progress

- History, records, streaks and statistics, muscle statistics on a body map
- Weekly review and a monthly recap you can share as a picture
- Levels, weekly challenges and a league against simulated rivals
- Body weight and measurements with goals, CSV import from Renpho scales

### 🔒 Your data

- No account, no ads, no tracking, no internet permission
- The camera is asked for only when you first scan a barcode, and no picture is saved or sent
- Export and import as a JSON file (not encrypted), weekly automatic backup to a folder you choose
- Optional read-only access to Health Connect
- Home screen widget


## Build

You need Android Studio with JDK 21 (the bundled one works) and Android SDK 36.

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest   # needs a device or emulator
```

`./gradlew assembleRelease` signs with the debug key unless you add your own key to
`local.properties`, which must never be committed:

```properties
release.storeFile=/path/to/your-key.jks
release.storePassword=...
release.keyAlias=...
release.keyPassword=...
```

## Disclaimer

All calculations and recommendations are guidelines and do not replace medical or sports
science advice.

## Licence

The source code is released under the [MIT License](LICENSE).

Bundled content keeps its own licence, which the MIT License does not replace:

| Content | Source | Licence |
|---|---|---|
| Exercise texts | [free-exercise-db](https://github.com/yuhonas/free-exercise-db) by yuhonas | Unlicense |
| Exercise drawings | [Workout Guide](https://github.com/bryllim/workout-guide) (Bryl Lim), [Everkinetic](https://github.com/everkinetic/data), [Open Exercise Art](https://github.com/AlexMollard/Open-Exercise-Art) (Alex Mollard), converted to path data by [GymMane](https://github.com/InlitX/GymMane) | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/), selected and recoloured |
| Body map | [MuscleMap](https://github.com/melihcolpan/MuscleMap) by Melih Colpan | MIT |
| German foods | Bundeslebensmittelschlüssel (BLS) 4.0: [data set](https://doi.org/10.25826/Data20251217-134202-0) (Max Rubner-Institut) | provided free of charge, see source |
| Swiss foods | [naehrwertdaten.ch](https://naehrwertdaten.ch) | free with source credit |
| Branded products | [Open Food Facts](https://world.openfoodfacts.org) extract | [ODbL 1.0](licenses/odbl-1.0.txt), see [notice](licenses/open-food-facts-HINWEIS.txt) |
| Photos | [WordPress Photo Directory](https://wordpress.org/photos), see [credits](licenses/Fotos-CC0.txt) | CC0 |
| Font | [Barlow](https://github.com/jpt/barlow) | [SIL OFL 1.1](licenses/Barlow-OFL.txt) |
| App icon | generated with Google Gemini | |
| Barcode reading | [ZXing](https://github.com/zxing/zxing) and [ZXing Android Embedded](https://github.com/journeyapps/zxing-android-embedded) | Apache 2.0 |

The app lists the same sources under Settings, "Sources & licences".
