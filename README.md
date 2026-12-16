# Weather Trip Planner

GitHub repository: https://github.com/mDN0703/WeatherPlanner

An Android app that shows the weather in the cities you plan to visit. It works offline, updates the forecast every morning and is written in Kotlin with Jetpack Compose.

University final project. Weather data: [Open-Meteo](https://open-meteo.com/) (CC BY 4.0).

## Features

- List of favorite cities with the current temperature and weather
- Search, add and remove cities (8 cities: Astana, Almaty, Uralsk, Shymkent, Karaganda, Aktobe, London, Tokyo)
- Current weather: temperature, "feels like", humidity, wind, precipitation
- 7-day forecast: date, icon, weather, minimum and maximum temperature, precipitation probability, wind
- Saved forecasts are available without internet, with an offline message and the time of the last update
- Automatic update in the background every morning at about 07:00
- Manual refresh: pull down or press the refresh button
- Celsius or Fahrenheit
- Loading, empty, error and offline states
- Light and dark theme, phone and tablet layouts, screen rotation

## Technologies

| Task | Library | Version |
| --- | --- | --- |
| Language | Kotlin | 2.0.21 |
| UI | Jetpack Compose (BOM), Material 3, Navigation Compose | 2024.12.01, 1.3.1, 2.8.5 |
| Network | Retrofit, OkHttp, Gson | 2.11.0, 4.12.0 |
| Database | Room | 2.6.1 |
| Async work | Coroutines, Flow, StateFlow | 1.9.0 |
| Background work | WorkManager | 2.10.0 |
| Settings | DataStore Preferences | 1.1.1 |
| Dependency injection | Manual (`AppContainer`) | – |
| Tests | JUnit 4, MockWebServer, coroutines-test, Robolectric | 4.13.2, 4.12.0, 1.9.0, 4.14.1 |
| Build | Android Gradle Plugin, Gradle | 8.7.3, 8.9 |

Minimum Android version: 8.0 (API 26). Target: Android 15 (API 35).

## Architecture

MVVM + Repository, offline-first.

```
Compose screen  ->  ViewModel  ->  WeatherRepository  ->  Retrofit (Open-Meteo)
      ^                 |                  |
      |              StateFlow             v
      +-----------------+------ Flow ---- Room database
```

The screen never shows data directly from the internet. New weather is first saved in Room, and then Room tells the screen about the change. This is why saved weather works without internet.

More: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md), [docs/API.md](docs/API.md), [EXAM_PREPARATION.md](EXAM_PREPARATION.md).

```
app/src/main/java/com/example/weathertripplanner/
├── data/
│   ├── local/        Room: database, DAO, entities
│   ├── remote/       Retrofit: API, client, DTO, errors
│   ├── mapper/       DTO -> domain -> entity
│   ├── repository/   WeatherRepository
│   └── settings/     temperature unit (DataStore)
├── domain/model/     City, Weather
├── di/               AppContainer
├── worker/           WeatherUpdateWorker, WorkManagerScheduler
├── viewmodel/        ViewModels and UI states
├── ui/
│   ├── navigation/   AppNavigation
│   ├── screens/      Home, CitySearch, WeatherDetails, Settings
│   ├── components/   cards, forecast row, loading, error
│   └── theme/        colors, text styles
├── MainActivity.kt
└── WeatherTripPlannerApp.kt
```

## How to run the project

You need Android Studio Ladybug (2024.2.1) or newer, and internet for the first build.

1. Unzip the project, or clone it from GitHub.
2. Android Studio: **File > Open**, choose the `WeatherTripPlanner` folder (the one with `settings.gradle.kts`).
3. Wait until "Gradle sync" is finished. The first time it downloads the libraries.
4. Choose an emulator (API 26 or newer) or connect a phone with USB debugging.
5. Press **Run** (green triangle).

Build an APK from the terminal:

```bash
./gradlew assembleDebug          # Windows: gradlew.bat assembleDebug
```

The file appears in `app/build/outputs/apk/debug/app-debug.apk`.

### Get the APK without Android Studio

The file `.github/workflows/android.yml` builds the app on GitHub after every push.

1. Open the repository on GitHub and go to the **Actions** tab.
2. Open the latest "Android build".
3. Download **WeatherTripPlanner-debug-apk** from "Artifacts". It is a zip with `app-debug.apk` inside.

### If something does not work

| Problem | Solution |
| --- | --- |
| "SDK location not found" | Open the project in Android Studio, it creates `local.properties` |
| "Unsupported class file major version" or a Java error | **Settings > Build, Execution, Deployment > Build Tools > Gradle > Gradle JDK**: choose version 17 or 21 |
| "Failed to install Android SDK Platform 35" | **Tools > SDK Manager**: install Android 15 (API 35) |
| Android Studio offers to update the Gradle plugin | It is not necessary. The versions in this project fit each other |

## Tests

```bash
./gradlew testDebugUnitTest      # Windows: gradlew.bat testDebugUnitTest
```

Report: `app/build/reports/tests/testDebugUnitTest/index.html`. No emulator is needed. The first run downloads Android files for Robolectric.

| Test class | What it checks |
| --- | --- |
| `WeatherRepositoryTest` | Successful answer, request parameters, server error, no connection with saved data, timeout, broken answers. Real Retrofit + MockWebServer |
| `WeatherDaoTest` | Insert, read, update, delete, cascade, transaction. Real Room database in memory |
| `WeatherViewModelTest` | Loading, Success, Error, Offline, retry |
| `HomeViewModelTest` | Loading, Empty, Success, Offline, adding and removing a city |
| `WeatherMapperTest` | DTO to domain, domain to database and back, incomplete data |
| `WeatherConditionTest` | All weather codes |
| `CityAndUnitTest` | Cities, search, Celsius to Fahrenheit |
| `BackgroundUpdateTest` | Time of the next morning update, retry rules |

### Test results of the team

Run the tests and fill in this table. Do not write results that you did not see.

| Date | Who ran the tests | Device or computer | Passed / failed |
| --- | --- | --- | --- |
| ______ | ______ | ______ | ______ |

## Background update: important

The app asks WorkManager to start the update at about 07:00 every day. **The exact time is not guaranteed.** Android decides when background work really starts:

- The work waits until the phone is online.
- When the phone sleeps (Doze mode) or saves battery, Android collects background jobs and runs them together later.
- The shortest possible period of periodic work is 15 minutes. Our period is 24 hours.
- Some phone makers stop background work of apps that are not used often.
- After "Force stop" in the Android settings, nothing runs until the user opens the app again.

To see the worker without waiting for the morning, open **Settings > Update now** in the app. It starts the same `WeatherUpdateWorker`.

## Team

| Participant | Role | Responsible for |
| --- | --- | --- |
| 1. ____________ | UI | Compose screens, Material 3 components, navigation, loading and error states. `ui/`, `res/`, `MainActivity.kt` |
| 2. ____________ | Network | Retrofit, Open-Meteo API, DTO models, API errors. `data/remote/`, `data/mapper/` |
| 3. ____________ | Database | Room, entities, DAO, offline-first caching. `data/local/` |
| 4. ____________ | Architecture / QA | Repository, StateFlow, WorkManager, tests, integration. `data/repository/`, `data/settings/`, `viewmodel/`, `worker/`, `di/`, `app/src/test/` |

## Git: how to make separate commits

Every participant makes their own commits, from their own computer and with their own name, after they have read, checked and understood their part. Replace the text in `<...>`.

First, once on every computer:

```bash
git config --global user.name "<Your Name>"
git config --global user.email "<your email on GitHub>"
```

**Participant 4** creates the repository and the base of the project:

```bash
cd WeatherTripPlanner
git init -b main
git add .gitignore settings.gradle.kts build.gradle.kts gradle.properties gradle gradlew gradlew.bat app/build.gradle.kts
git update-index --chmod=+x gradlew
git commit -m "Set up Gradle project"
git add app/src/main/java/com/example/weathertripplanner/domain
git commit -m "Add domain models"
git remote add origin <address of your repository>
git push -u origin main
```

The others clone the repository (`git clone <address>`), copy their files into it and commit. Before every push run `git pull --rebase`.

**Participant 3:**

```bash
git add app/src/main/java/com/example/weathertripplanner/data/local
git commit -m "Add Room database, entities and DAO"
git add app/src/test/java/com/example/weathertripplanner/data/WeatherDaoTest.kt
git commit -m "Add DAO tests"
git pull --rebase && git push
```

**Participant 2:**

```bash
git add app/src/main/java/com/example/weathertripplanner/data/remote
git commit -m "Add Open-Meteo API client, DTO and error handling"
git add app/src/main/java/com/example/weathertripplanner/data/mapper
git commit -m "Add mapping from DTO to domain and database models"
git add app/src/test/java/com/example/weathertripplanner/data/WeatherMapperTest.kt app/src/test/resources
git commit -m "Add mapper tests"
git pull --rebase && git push
```

**Participant 4:**

```bash
git add app/src/main/java/com/example/weathertripplanner/data/repository app/src/main/java/com/example/weathertripplanner/data/settings
git commit -m "Add offline-first repository and settings"
git add app/src/main/java/com/example/weathertripplanner/worker app/src/main/java/com/example/weathertripplanner/di app/src/main/java/com/example/weathertripplanner/WeatherTripPlannerApp.kt
git commit -m "Add morning update with WorkManager"
git add app/src/main/java/com/example/weathertripplanner/viewmodel
git commit -m "Add ViewModels with StateFlow"
git add app/src/test
git commit -m "Add repository, ViewModel and worker tests"
git pull --rebase && git push
```

**Participant 1:**

```bash
git add app/src/main/res app/src/main/AndroidManifest.xml
git commit -m "Add resources and weather icons"
git add app/src/main/java/com/example/weathertripplanner/ui/theme app/src/main/java/com/example/weathertripplanner/ui/components
git commit -m "Add theme and reusable components"
git add app/src/main/java/com/example/weathertripplanner/ui/screens
git commit -m "Add Home, Search, Details and Settings screens"
git add app/src/main/java/com/example/weathertripplanner/ui/navigation app/src/main/java/com/example/weathertripplanner/MainActivity.kt
git commit -m "Connect screens with navigation"
git pull --rebase && git push
```

**Participant 4**, at the end:

```bash
git add README.md EXAM_PREPARATION.md docs .github
git commit -m "Add documentation and automatic build"
git status        # must say "nothing to commit"
git pull --rebase && git push
```

The project can be built only after all parts are in the repository. The first build creates `app/schemas/`, a description of the database tables. Commit it too.

## Use of AI tools

| Question | Answer |
| --- | --- |
| Which AI tool was used? | Claude (Anthropic). Other tools: ____________ |
| What did it help with? | It generated the first version of the whole project from the assignment text: Kotlin code, Gradle files, icons, tests, README and EXAM_PREPARATION.md |
| Which parts did the students review? | Participant 1: ____________ <br> Participant 2: ____________ <br> Participant 3: ____________ <br> Participant 4: ____________ |
| Which parts did the students change, and why? | Participant 1: ____________ <br> Participant 2: ____________ <br> Participant 3: ____________ <br> Participant 4: ____________ |
| How did the students check that the code works? | ____________ |

The students are responsible for this code. Every participant must understand their part and be able to explain it without help.
