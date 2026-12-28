# MyGymCal

A private, offline Android app for strength training and calorie tracking.
No internet permission, no account, no ads, no tracking: your data stays on your phone.

The interface is available in German and English. Code comments and identifiers are German,
and the project and package names still say `TrainingsApp`.

| Home | Workout | Statistics | Food diary |
|---|---|---|---|
| <img src="docs/screenshots/start.png" width="200" alt="Home screen"> | <img src="docs/screenshots/workout.png" width="200" alt="Logging a set"> | <img src="docs/screenshots/stats.png" width="200" alt="Training statistics"> | <img src="docs/screenshots/food.png" width="200" alt="Food diary"> |

Screenshots show made-up example data.

## Features

- Training plans, workout logging with rest timer, history and statistics
- Exercise catalogue with drawings and a body map
- Calorie calculator, food diary (German and Swiss food databases, dishes, branded products), water
- Body measurements and goals, including CSV import from Renpho scales
- Levels and a weekly league against simulated rivals
- Optional read-only access to Health Connect
- Backup export and import as a JSON file (not encrypted), automatic backup to a folder
- Home screen widget and six designs

Android 8.0 (API 26) or newer.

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

The app lists the same sources under Settings, "Sources & licences".
