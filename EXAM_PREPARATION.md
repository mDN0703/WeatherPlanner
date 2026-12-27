# Exam preparation

Simple explanations of the project. Read a part, then open the file that is named next to it and find the same idea in the code.

**Contents**

1. [Project overview](#1-project-overview)
2. [Architecture](#2-architecture)
3. [Retrofit](#3-retrofit)
4. [Room](#4-room)
5. [DAO](#5-dao)
6. [StateFlow](#6-stateflow)
7. [Coroutines](#7-coroutines)
8. [WorkManager](#8-workmanager)
9. [Offline-first](#9-offline-first)
10. [Questions the teacher can ask](#10-questions-the-teacher-can-ask)
11. [Two theory questions for each participant](#11-two-theory-questions-for-each-participant)
12. [10-minute demonstration](#12-10-minute-demonstration)
13. [How to show offline mode](#13-how-to-show-offline-mode)
14. [The newer features](#14-the-newer-features)

---

## 1. Project overview

Weather Trip Planner helps a traveler to check the weather in several cities. The user saves cities, sees the current weather and a 7-day forecast, and can open the app without internet. The app also helps to plan a trip: it chooses the best day, clothes and things to pack, and it reminds about the trip. These features are in [part 14](#14-the-newer-features).

The whole project in four sentences:

1. **Retrofit** downloads the weather from Open-Meteo.
2. **Room** saves it on the phone.
3. **ViewModel** turns the saved data into a screen state, and **Compose** draws this state.
4. **WorkManager** repeats the download every morning and checks tomorrow's trips every evening.

## 2. Architecture

We use **MVVM**: Model, View, ViewModel.

| Part | In our project | Compare with a restaurant |
| --- | --- | --- |
| View | Compose screens | The table where the guest sits |
| ViewModel | `HomeViewModel`, `WeatherViewModel`... | The waiter: takes the order, brings the food |
| Repository | `WeatherRepository` | The kitchen: knows where to get everything |
| Model / data | Room and Retrofit | The fridge and the shop |

The guest does not go to the shop. In the same way, a screen never calls Retrofit or Room directly.

Why it is useful:

- Every class has one job, so it is easy to find and change code.
- The ViewModel survives a screen rotation.
- We can test the logic without a phone.

**Where to look:** `ui/navigation/AppNavigation.kt` connects screens and ViewModels. `di/AppContainer.kt` creates the repository.

## 3. Retrofit

Retrofit is a library for requests to the internet. We only describe the request in an interface, and Retrofit writes the real code.

```kotlin
interface WeatherApi {
    @GET("v1/forecast")
    suspend fun getForecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        // ...
    ): ForecastResponseDto
}
```

- `@GET` is the type of the request: "give me data".
- `@Query` adds a parameter to the address: `?latitude=43.2389&longitude=76.8897`.
- `suspend` means that the function can wait and does not block the screen.
- **Gson** converts the JSON text into Kotlin objects.
- **OkHttp** works under Retrofit. It opens the connection and controls the timeouts.

**DTO** (Data Transfer Object) is a class with the same shape as the JSON. All DTO fields can be null, because the server can send incomplete data. `WeatherMapper.kt` checks them and creates a safe domain model.

**Where to look:** `data/remote/WeatherApi.kt`, `RetrofitClient.kt`, `WeatherDto.kt`, `NetworkErrors.kt`.

## 4. Room

Room is a library for the SQLite database that lives in a file on the phone. SQLite has tables with rows and columns, like Excel.

Three parts of Room:

| Part | What it is | In our project |
| --- | --- | --- |
| Entity | One table. One object is one row | `CityEntity`, `WeatherEntity`, `TripEntity`... 9 tables in total |
| DAO | The list of commands for the tables | `WeatherDao`, `TripDao`, `MapWeatherDao`, `PackingDao` |
| Database | Connects the entities and the DAO | `WeatherDatabase` |

Important words:

- **Primary key** is a unique value of a row. In `daily_weather` it is the pair "city + date", so one day of one city cannot be saved twice.
- **Index** helps to search faster, like the index at the end of a book.
- **Foreign key** connects weather with its city. With `CASCADE`, deleting a city also deletes its weather.
- **Transaction** means "everything or nothing". The old forecast is deleted and the new one is saved as one operation.

**Where to look:** the folder `data/local/`.

## 5. DAO

DAO means Data Access Object. It is an interface with functions, and every function is one command for the database. Room writes the code of these functions during the build.

```kotlin
@Query("SELECT * FROM cities WHERE id = :cityId")
fun observeCityWithWeather(cityId: String): Flow<CityWithWeather?>

@Upsert
suspend fun upsertDailyWeather(days: List<WeatherEntity>)
```

- `@Query` contains SQL. Room checks it during the build, so a mistake in a table name is found early.
- `@Insert` adds rows.
- `@Upsert` = update + insert: it changes the row if it exists and adds it if it does not.
- A function that returns `Flow` sends a new value every time the table changes.

**Where to look:** `data/local/WeatherDao.kt`.

## 6. StateFlow

**Flow** is a stream of values over time. Compare it with a water pipe: values come one after another.

**StateFlow** is a special Flow that always has a current value. Compare it with a scoreboard at a football match: you can look at any moment and see the score, and you see every change.

```kotlin
val uiState: StateFlow<WeatherUiState> = combine(
    weatherRepository.observeCityWeather(cityId),
    weatherRepository.refreshErrors,
    _isRefreshing,
) { weather, errors, isRefreshing ->
    createWeatherState(weather, errors[cityId], isRefreshing)
}.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), WeatherUiState.Loading)
```

- `combine` joins three flows. If one of them changes, the state is calculated again.
- `stateIn` turns a Flow into a StateFlow. The first value is `Loading`.
- `WhileSubscribed(5000)` stops the work 5 seconds after the screen is closed.
- The screen reads the state with `collectAsStateWithLifecycle()`. When the value changes, Compose draws the screen again.

The state is a `sealed interface`. It has a fixed list of variants (`Loading`, `Success`, `Offline`, `Error`), and the compiler checks that the screen handles all of them.

**Where to look:** `viewmodel/WeatherViewModel.kt`.

## 7. Coroutines

An Android app draws the screen on the **main thread**. If this thread waits for the internet, the app freezes.

A **coroutine** is a light task that can pause and continue later. While it waits, the thread does other work. Compare it with cooking: while the water heats up, you cut vegetables and do not just stand there.

| Word | Meaning |
| --- | --- |
| `suspend` | This function can pause. Only a coroutine or another `suspend` function can call it |
| `launch` | Start a coroutine and do not wait for a result |
| `async` / `await` | Start a coroutine and take its result later. We use it to update all cities at the same time |
| `viewModelScope` | The coroutine stops automatically when the ViewModel is destroyed. This prevents memory leaks |
| `Dispatchers.IO` | Threads for the internet and the database |
| `withContext` | Run a part of the code on other threads and return |

**Where to look:** `refreshCity` and `refreshCities` in `data/repository/WeatherRepository.kt`.

## 8. WorkManager

WorkManager runs tasks in the background, even if the app is closed or the phone was restarted.

| Part | In our project |
| --- | --- |
| Worker: what to do | `WeatherUpdateWorker` updates the weather of all saved cities |
| Request: when to do it | Every 24 hours, next start at 07:00 |
| Constraint: the condition | Only when there is internet |
| Backoff: what to do after a failure | Try again after 15, 30 and 60 minutes |
| Unique work: no duplicates | One name, the `UPDATE` policy changes the existing job |

**Why is 07:00 not exact?** Android saves battery. It collects background jobs of many apps and runs them together. If the phone sleeps or is offline, the update starts later. For an exact time there is `AlarmManager`, but a weather update does not need it.

The second job is `TripReminderWorker`, every day at about 19:00. It needs no internet, because the trips and forecasts are already saved.

**Where to look:** `worker/WorkManagerScheduler.kt`, `worker/WeatherUpdateWorker.kt`, `worker/TripReminderWorker.kt`.

## 9. Offline-first

Rule: **the screen reads only from the database. The internet only fills the database.**

```
Open-Meteo  --->  Room  --->  Flow  --->  Screen
 (sometimes)     (always)
```

What happens when the user opens a city:

1. The saved weather from Room appears immediately.
2. The app tries to download new weather.
3. **It worked:** the new weather is saved in Room, and the screen updates itself.
4. **It failed:** Room does not change. The screen shows the saved weather and a small offline message.

Compare it with a notebook. You always read the notebook. When you have internet, you write new information into it.

The only case when the user sees an error screen is when nothing was ever saved for this city and the download failed.

## 10. Questions the teacher can ask

**1. What does your app do?**
It saves cities and shows their current weather and a 7-day forecast. It works without internet and updates itself every morning. It also helps to plan a trip: the best day, clothes, a packing list and a reminder.

**2. Why did you choose MVVM?**
It separates the screen from the logic. The code is easier to read and test, and the state is not lost when the screen rotates.

**3. What is the role of the repository?**
`WeatherRepository` knows about both the internet and the database. ViewModels ask the repository and do not know where the data comes from.

**4. What happens if there is no internet?**
Retrofit throws an `IOException`. The repository catches it and returns `Failure(NO_INTERNET)`. The weather in Room does not change, so the user sees it together with the offline message.

**5. What happens when the phone is rotated?**
Android creates the Activity again, but the ViewModel stays alive. The screen gets the same state immediately and nothing is downloaded again.

**6. Why do you have DTO, entity and domain model? They look similar.**
They have different jobs. A DTO has the shape of the JSON, an entity has the shape of a table, and a domain model is convenient for the app. If Open-Meteo changes a field name, we change only the DTO and the mapper.

**7. What is the difference between Flow and StateFlow?**
StateFlow always has a current value, and a new subscriber gets it immediately. A normal Flow has no stored value and usually starts its work for each subscriber.

**8. How do you prevent duplicates in the database?**
With primary keys. For the forecast it is the pair of city and date. `@Upsert` updates the existing row and does not add a second one.

**9. Why does the forecast disappear when a city is deleted?**
The weather tables have a foreign key to the cities table with `onDelete = CASCADE`. SQLite deletes the connected rows itself.

**10. What is a transaction and where do you use it?**
It is a group of commands that are executed together or not at all. `replaceWeather` in the DAO uses it, so the user never sees a half-saved forecast.

**11. Which thread do network requests use?**
Background threads, with `Dispatchers.IO`. The main thread only draws the screen.

**12. How do you handle errors?**
`NetworkErrors.kt` turns an exception into one of a few simple reasons: no internet, timeout, server error, invalid data. The screen shows a friendly text for each reason.

**13. What if the server sends broken JSON?**
Gson throws an exception, or the mapper sees that important values are missing and throws `InvalidWeatherDataException`. The result is `INVALID_DATA`, the saved weather stays in the database and the app does not crash.

**14. Will the morning update start exactly at 07:00?**
No. 07:00 is our wish. Android can start it later to save battery, or when the phone gets internet.

**15. How do you avoid several identical workers?**
We use `enqueueUniquePeriodicWork` with one name and the `UPDATE` policy. If the job exists, WorkManager updates it.

**16. What is MockWebServer?**
A small web server inside a test. It sends the answer that we choose: a correct forecast, error 500, broken JSON or nothing. This way we test Retrofit without the real internet.

**17. Why do DAO tests use Robolectric?**
Room needs Android classes. Robolectric gives them on a normal computer, so the tests run without an emulator. The database in these tests is real SQLite in memory.

**18. What is dependency injection? Do you use Hilt?**
A class receives the objects it needs from outside and does not create them itself. We do it by hand in `AppContainer`, because the project is small. In tests we give the repository a fake database in the same way.

**19. How does the app know that a new city was added?**
`HomeViewModel` observes the list of cities in Room. When a new id appears, it downloads the weather for this city.

**20. What is Jetpack Compose?**
A modern way to build Android screens. We write functions that describe how the screen looks for a given state. When the state changes, Compose calls them again. There are no XML layouts.

**21. Where is the temperature unit stored?**
In DataStore, a small storage for settings. The database always keeps Celsius, and Fahrenheit is calculated only for the screen.

**22. Did you use AI?**
Answer honestly and show the section "Use of AI tools" in the README. Say which part you checked or changed, and explain your part of the code.

### Questions about the newer features

**23. Is your assistant artificial intelligence?**
No, it is not a neural network. `LocalAssistant` finds key words in the question: the topic, the day and the city. Then it answers with the same rules as the rest of the app. This is why it needs no internet and no API key.

**24. How does the app choose clothes?**
`OutfitAdvisor` looks at the "feels like" temperature, precipitation and wind. These are ordinary rules in the code, so we can test them.

**25. How does the app choose the best day or the best city?**
Every day gets a score from 0 to 100. Cold, heat, precipitation and wind take points away. The best day has the highest score, and a city gets the average score of its days. The table is in part 14.

**26. The map shows many cities. Do you send one request for each city?**
No. One request asks for up to 50 places. The map is downloaded again only when the saved data is older than one hour, because Open-Meteo is free only up to a daily limit.

**27. What happens to the user's trips when the database changes?**
They stay. Every new version has a migration. `MigrationTest` opens old versions of the database and checks that the trips are still there.

**28. Why do you save the check marks of the packing list, but not the advice itself?**
The forecast changes every day, so the advice is calculated again. We save only what the user did: check marks and own items. An item that is already packed stays in the list, even if the new forecast does not need it.

**29. How does the trip reminder work?**
WorkManager starts `TripReminderWorker` every day at about 19:00. It finds planned trips that start tomorrow and shows a notification. A tap opens the page of the trip. The reminder is off until the user turns it on.

**30. Why does the app ask for a permission?**
From Android 13 an app must ask before it shows notifications. We ask only when the user turns the reminder on. If the user refuses, the rest of the app works as before.

**31. "Today" is different in Tokyo and in Almaty. Which one do you use?**
The date in the city. The forecast has the time zone of the city, and `Forecast.today()` uses it.

**32. What is an end-to-end test?**
It checks the whole way of a feature and not one class. Example: `CompareEndToEndTest` takes a JSON answer, saves it in a real Room database and checks the final list of cities.

## 11. Two theory questions for each participant

### Participant 1: UI

**What is recomposition?**
Compose calls a composable function again when the data that it reads changes. Compose skips the parts of the screen whose data did not change. Example: when `isRefreshing` changes, the refresh indicator appears, but we do not redraw the screen by hand.

**What is the difference between `remember` and `rememberSaveable`?**
`remember` keeps a value during recomposition, but loses it after a screen rotation. `rememberSaveable` keeps it after a rotation too. Example: `cityIdToRemove` in `HomeScreen.kt` uses `rememberSaveable`, so the "Remove city?" dialog stays open after a rotation.

### Participant 2: Network

**What is a REST API and what does the HTTP method GET do?**
A REST API is a way for programs to exchange data over HTTP: every resource has an address, and the answer is usually JSON. GET asks for data and does not change anything on the server. Our app sends GET to `/v1/forecast`.

**What do the HTTP codes 200, 404, 429 and 500 mean, and how does the app react to errors?**
200 is success, 404 is "not found", 429 is "too many requests", 500 is an error on the server. For codes 4xx and 5xx Retrofit throws `HttpException`, and `NetworkErrors.kt` turns it into `WeatherError.SERVER`.

### Participant 3: Database

**What is a primary key and what is a foreign key?**
A primary key is a unique identifier of a row. A foreign key is a column with the primary key of another table, it connects two tables. Example: `city_id` in `daily_weather` is a part of the primary key and also a foreign key to `cities.id`.

**Why does a DAO function return Flow and not just a list?**
A list is a photo of one moment. Flow is a live video: Room sends a new list after every change of the table. This is how the screen updates without extra code. Functions that only write data are `suspend`, because they work once.

### Participant 4: Architecture / QA

**What is the difference between a coroutine and a thread?**
A thread belongs to the operating system and takes a lot of memory. A coroutine is a light task that works on threads and frees them while it waits. Thousands of coroutines can work on a few threads.

**What is a unit test and what does "fake" mean?**
A unit test checks a small part of the code automatically. A fake is a simple replacement of a real object. Example: `FakeWeatherApi` lets a ViewModel test decide what "the internet" answers, for example an `IOException`, and then the test checks that the state is `Error` or `Offline`.

## 12. 10-minute demonstration

**Before the exam**

- Install the app and open it with internet. Add Astana, Almaty and Tokyo. Open each of them once. Open the map once, so that it is saved too.
- Add a trip to Almaty that starts tomorrow. Turn the trip reminder off, you will turn it on during the demonstration.
- Remove Uralsk (Орал) if you added it. You will add it during the demonstration.
- Open the project in Android Studio. Keep `WeatherRepository.kt`, `WeatherDao.kt`, `WeatherApi.kt` and `WeatherUpdateWorker.kt` open in tabs.
- Run the tests once, so that the second run is fast.
- Charge the phone. Turn off notifications of other apps, but not of ours: you will show the trip reminder. Do not use "Do not disturb".

| Time | Who | Show | Say |
| --- | --- | --- | --- |
| 0:00–1:00 | Participant 4 | Home screen with the globe | "Our app is a weather planner for trips. It shows the weather in saved cities, helps to plan a trip, works offline and updates itself. We used Kotlin, Compose, Retrofit, Room and WorkManager." |
| 1:00–2:30 | Participant 1 | Press **Қала қосу**, type "ora", add Орал, go back. Tap **Қай қалада ауа райы жақсы?** and switch the days. Rotate the phone | "All screens are Compose functions with Material 3. A screen gets a state and draws it. After a rotation the data is still here, because the ViewModel is alive." |
| 2:30–3:30 | Participant 1 | **Сапарлар**: open the trip, show the best day, the clothes and the packing list. Mark one item | "The advice comes from the saved forecast. The check mark is saved in the database." |
| 3:30–5:00 | Participant 2 | `WeatherApi.kt`, then the request from `docs/API.md` in a browser. Then the **Карта** tab | "This interface describes GET requests. Retrofit writes the code. This is the JSON, and these DTO classes have the same shape. The map asks for up to 50 places in one request." |
| 5:00–6:15 | Participant 3 | `WeatherEntity.kt`, `WeatherDao.kt`, the migrations in `WeatherDatabase.kt` | "The key of the forecast is city plus date, so there are no duplicates. This function returns Flow, so the screen gets every change. Migrations keep the user's trips when the tables change." |
| 6:15–7:15 | Participant 3 | Offline mode, see part 13. Ask a question in **Көмекші** | "There is no internet now. The app shows the saved forecast, and the assistant still answers, because it uses rules and saved data." |
| 7:15–8:30 | Participant 2 | **Баптаулар**: turn on **Бір күн бұрын еске салу**, tap **Ертеңгі сапарды қазір тексеру**. Show `WorkManagerScheduler.kt` | "WorkManager plans the update for 07:00 and the reminder for 19:00. The exact time is not guaranteed, because Android saves battery. This button starts the same check now." |
| 8:30–9:30 | Participant 4 | Run `CompareEndToEndTest` in Android Studio, show `WeatherRepositoryTest.kt` | "MockWebServer plays the role of Open-Meteo. We check a correct answer, a server error and work without a connection. End-to-end tests check a whole feature." |
| 9:30–10:00 | Everyone | README: team and AI section | "These were our roles. This is how we used AI. We are ready for your questions." |

**If something goes wrong**

- No internet in the room: start with the offline part. This is exactly what the app can do.
- The emulator is slow: use a real phone.
- Open-Meteo does not answer: show the error message and say that this situation is handled.

## 13. How to show offline mode

1. Turn the internet on. Open the app, add a city and wait until its weather appears.
2. Turn on **airplane mode** and check that Wi-Fi is off too.
3. In the app pull the list down. A yellow message **"Интернет жоқ"** (no internet) appears, and the weather stays on the screen.
4. Open a city. The current weather and the 7-day forecast are here. The message shows when the forecast was saved.
5. Close the app completely (swipe it away) and open it again. The weather is still here, because it is in the Room database and not in memory.
6. Add a city that you have never added before, for example Лондон (it is in the ready list, so the search finds it without internet), and open it. Now there is nothing saved, so the app shows the error screen with the button **Қайталап көру** (try again).
7. Turn the internet on and press **Қайталап көру**. The weather appears.

Extra, in Android Studio: **View > Tool Windows > App Inspection > Database Inspector**. Open the table `daily_weather` and show the saved rows.

## 14. The newer features

The basic app shows weather in cities. The newer features use the same saved forecasts, so most of them work without internet.

| Feature | In simple words | Rules (participant 3) | Data (participant 2) | Screen (participant 1) |
| --- | --- | --- | --- | --- |
| City search | Finds any city in the world | `PredefinedCities`, `WorldCities` | `CitySearchRepository`, `GeocodingApi` | `CitySearchScreen` |
| Trips | A city, dates and a note. Five lists and a star. The list changes by itself when the date comes | `Trip`, `TripList`, `TripListMover` | `TripRepository` | `TripsScreen`, `TripDetailsScreen` |
| Clothes advice | What to wear now and on a trip | `OutfitAdvisor` | `OutfitRepository` | `ClothesList` |
| Assistant | A chat with answers from saved data | `LocalAssistant` | `AssistantRepository` | `AssistantScreen` |
| Weather map | The whole world on one map | `WorldCities`, `MapWeather` | `MapRepository` | `MapScreen` |
| Packing list | Advice and own items with check marks | `PackingChecklist` | `PackingRepository` | `PackingSection` |
| Trip reminder | A notification in the evening before a trip | `TripReminders` | `ReminderRepository`, `TripReminderWorker` | `TripReminderNotifications` |
| City comparison | In which saved city is the weather better | `CityComparison` | `CompareRepository` | `CompareScreen` |

Participant 4 checks the whole way of a feature in `app/src/test/.../qa/` and describes it in `docs/`.

### The score of a day

`TripAdvisor.score` is the base of the best day of a trip and of the city comparison. Every day starts with 100 points and loses points for bad weather:

| Reason | How many points are lost |
| --- | --- |
| Maximum temperature below 12° or above 27° | 2 for every degree, at most 40 |
| Precipitation probability | 0.3 for every percent |
| Wind stronger than 20 km/h | 1 for every km/h above 20, at most 20 |
| Rain, snow or thunderstorm | 10, 15 or 30 |

70 or more is good, 45 to 69 is fair, less than 45 is poor. The score of a city in the comparison is the average of its days.

Example: maximum 2°, snow, probability 50 %, calm wind. 100 − 20 − 15 − 15 = 50, a fair day.

### Migrations

When the tables change, the version of the database grows. A **migration** is the list of SQL commands that changes the old tables and keeps the user's data.

| Version | What was added |
| --- | --- |
| 1 → 2 | Trips |
| 2 → 3 | Hourly forecast, region of a city |
| 3 → 4 | List and star of a trip |
| 4 → 5 | Two tables of the map |
| 5 → 6 | Two tables of the packing list |

Reminders and the city comparison did not need new tables. The reminder switch is in DataStore, and the comparison is calculated from saved forecasts.

**Where to look:** `data/local/WeatherDatabase.kt`, `MigrationTest.kt`.

### What the app cannot do

It is better to say this yourself than to wait for the question.

- The forecast is only for 7 days. A trip that is further away has no weather advice yet.
- The assistant is not a neural network. It does not understand every question.
- The time of background work is not exact.
- There is no account and no copy on a server. The data is only on this phone.
- The interface is only in Kazakh.

**More:** [ASSISTANT](docs/ASSISTANT.md), [MAP](docs/MAP.md), [PACKING](docs/PACKING.md), [REMINDERS](docs/REMINDERS.md), [COMPARE](docs/COMPARE.md).
