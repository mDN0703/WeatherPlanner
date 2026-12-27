# Weather Trip Planner

An Android app that shows the weather in the cities you plan to visit. It works offline, updates the forecast every morning and is written in Kotlin with Jetpack Compose.

University final project. Weather data: [Open-Meteo](https://open-meteo.com/) (CC BY 4.0).

## Features

- List of favorite cities with the current temperature and weather
- Search for any city in the world, add and remove cities. A ready list of cities is found without internet too
- Current weather: temperature, "feels like", humidity, wind, precipitation
- 7-day forecast: date, icon, weather, minimum and maximum temperature, precipitation probability, wind
- Saved forecasts are available without internet, with an offline message and the time of the last update
- Automatic update in the background every morning at about 07:00
- Manual refresh: pull down or press the refresh button
- Celsius or Fahrenheit
- Loading, empty, error and offline states
- Light and dark theme, phone and tablet layouts, screen rotation
- Trips in lists (Planned, Travelling, Visited, Dream, Postponed) with a star mark. A trip moves to Travelling and Visited by itself when its date comes. More: [docs/TRIP_LISTS.md](docs/TRIP_LISTS.md)
- What to wear today in a city, and what to pack for a trip
- Weather map: the whole world on one map, with temperature, precipitation or wind for today and the next 6 days. Tap a city or any point to see its weather. More: [docs/MAP.md](docs/MAP.md)
- Packing checklist for every trip: advice from the forecast and your own items, with check marks and a counter. More: [docs/PACKING.md](docs/PACKING.md)
- Trip reminder: in the evening before a trip the phone shows a notification with the weather and the number of items that are not packed. More: [docs/REMINDERS.md](docs/REMINDERS.md)
- City comparison: which saved city has better weather today, at the weekend or in 7 days. More: [docs/COMPARE.md](docs/COMPARE.md)
- Offline assistant: a chat that answers questions about clothes, rain, weather, the best day for a walk and packing. It works without internet and without any API key. More: [docs/ASSISTANT.md](docs/ASSISTANT.md)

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

More: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md), [docs/API.md](docs/API.md).

```
app/src/main/java/com/example/weathertripplanner/
├── data/
│   ├── local/        Room: database, DAO, entities
│   ├── remote/       Retrofit: API, client, DTO, errors
│   ├── mapper/       DTO -> domain -> entity
│   ├── repository/   Weather, Trip, Outfit, Assistant, Map, Packing, Reminder and Compare repositories
│   └── settings/     temperature unit (DataStore)
├── domain/
│   ├── model/        City, Weather, Trip, WorldCities, MapWeather
│   └── logic/        OutfitAdvisor, TripAdvisor, LocalAssistant, PackingChecklist, TripReminders, CityComparison, TripListMover
├── di/               AppContainer
├── worker/           WeatherUpdateWorker, WorkManagerScheduler
├── viewmodel/        ViewModels and UI states
├── ui/
│   ├── navigation/   AppNavigation
│   ├── map/          the weather map: zoom, colours, borders, markers
│   ├── screens/      Home, Compare, CitySearch, WeatherDetails, Map, Trips, Assistant, Settings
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
| `LocalAssistantTest` | The assistant understands Kazakh, Russian and English questions, the day and the city in the question |
| `AssistantRepositoryTest`, `AssistantViewModelTest` | The assistant uses saved cities, forecasts and trips; the chat |
| `WorldCitiesTest`, `MapWeatherDaoTest` | Cities of the map, map tables in a real Room database |
| `MapApiTest`, `MapRepositoryTest` | Many places in one request, batches, the one-hour cache, broken answers |
| `MapViewModelTest`, `ui/map/MapMathTest` | Layers, days, selected place, search; zoom and colour scale |
| `MigrationTest` | Trips survive the update from versions 2, 3, 4 and 5; the map and packing tables are created |
| `PackingChecklistTest`, `PackingDaoTest`, `PackingRepositoryTest` | Rules of the packing checklist, its tables in a real Room database, own items |
| `TripRemindersTest`, `ReminderRepositoryTest`, `SettingsRepositoryTest` | Which trips are reminded and when, data of a reminder, the switch is saved |
| `ui/notification/TripReminderNotificationsTest` | Text of the notification, opening the trip, blocked notifications |
| `TripListMoverTest`, `TripRepositoryTest` | When a trip changes its list, the message about it, the star mark |
| `qa/TripListEndToEndTest` | The way of a trip from Planned to Visited with a real Room database |
| `qa/ReminderEndToEndTest` | From a saved trip to the notification with a real Room database |
| `qa/PackingEndToEndTest` | Check marks are kept after the app is opened again, the list is deleted together with the trip |
| `qa/MapEndToEndTest` | The map with a real Room database: saved, reused for an hour, kept without internet, does not change the user's cities |
| `qa/AssistantEndToEndTest` | The whole chain with a real Room database: every ready question from the screen is understood, answers change with the saved data |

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

There are four people in the team. From day 5 the fourth role (Architecture / QA) has its own participant.

| Participant | Role | Responsible for |
| --- | --- | --- |
| 1. aswlit | UI and screen states | Compose screens, navigation, ViewModel, StateFlow. `ui/`, `res/`, `viewmodel/`, `MainActivity.kt` |
| 2. Bonaastu | Network and background work | Retrofit, DTO, API errors, repository, WorkManager. `data/remote/`, `data/mapper/`, `data/repository/`, `worker/`, `di/` |
| 3. mDN0703 | Database and logic | Room, DAO, DataStore, domain models, migrations, automatic build. `data/local/`, `data/settings/`, `domain/`, `app/schemas/`, `.github/` |
| 4. pkkamina | Architecture / QA | End-to-end tests, documentation. `app/src/test/.../qa/`, `docs/`, `README.md` |

## Use of AI tools

| Question | Answer |
| --- | --- |
| Which AI tool was used? | Claude (Anthropic). Other tools: ____________ |
| What did it help with? | It generated the first version of the whole project from the assignment text: Kotlin code, Gradle files, icons, tests, README and EXAM_PREPARATION.md |
| Which parts did the students review? | Participant 1: ____________ <br> Participant 2: ____________ <br> Participant 3: ____________ <br> Participant 4: ____________ |
| Which parts did the students change, and why? | Participant 1: ____________ <br> Participant 2: ____________ <br> Participant 3: ____________ <br> Participant 4: ____________ |
| How did the students check that the code works? | ____________ |

The students are responsible for this code. Every participant must understand their part and be able to explain it without help.
