# Architecture

The project uses **MVVM + Repository** and the **offline-first** rule: the screen reads weather only from the local database.

```mermaid
flowchart TD
    UI["UI: Compose screens"] -->|"user actions"| VM["ViewModel"]
    VM -->|"StateFlow with UI state"| UI
    VM -->|"refresh, add, remove"| REPO["WeatherRepository"]
    WORKER["WeatherUpdateWorker (every morning)"] -->|"refreshAllCities"| REPO
    REPO -->|"1. download"| API["WeatherApi (Retrofit)"]
    API --> NET["Open-Meteo"]
    REPO -->|"2. save"| DB["Room database"]
    DB -->|"3. Flow: data changed"| REPO
    REPO -->|"Flow"| VM
```

## Layers

| Layer | Package | Responsibility |
| --- | --- | --- |
| UI | `ui` | Draws the state and sends user actions. No business logic |
| ViewModel | `viewmodel` | Keeps the state of a screen, survives rotation |
| Domain | `domain/model` | Simple data classes. No Android, Retrofit or Room |
| Data | `data` | Retrofit, Room, DataStore and the repository |
| Background | `worker` | WorkManager: the morning update |
| DI | `di` | `AppContainer` creates the long-living objects (manual dependency injection) |

## What happens when the user opens a city

1. `WeatherViewModel` starts to observe the city in Room. If there is saved weather, it is shown immediately.
2. At the same time `WeatherViewModel` calls `repository.refreshCity(cityId)`.
3. The repository downloads JSON with Retrofit and checks it.
4. If everything is correct, the repository saves the forecast in Room in one transaction.
5. Room sees that the tables changed, and its Flow sends the new data. The screen updates itself.
6. If the download fails, Room is not changed. The screen keeps the saved forecast and shows the offline message.

## Screen states

| State | When |
| --- | --- |
| `Loading` | Nothing is saved yet, the download is running |
| `Success` | Weather is shown, the last update worked |
| `Offline` | Saved weather is shown, the last update failed |
| `Error` | Nothing is saved and the download failed |
| `Empty` (Home only) | The user has no cities |

## Database

```mermaid
erDiagram
    cities ||--o| current_weather : "has"
    cities ||--o{ daily_weather : "has 7 days"
    cities {
        TEXT id PK
        TEXT name
        TEXT country
        REAL latitude
        REAL longitude
        INTEGER added_at "index"
    }
    current_weather {
        TEXT city_id PK "FK to cities"
        REAL temperature
        REAL apparent_temperature
        INTEGER humidity
        REAL precipitation
        REAL wind_speed
        TEXT weather_condition
        TEXT time_zone
        INTEGER updated_at
    }
    daily_weather {
        TEXT city_id PK "FK to cities"
        TEXT date PK
        REAL min_temperature
        REAL max_temperature
        TEXT weather_condition
        INTEGER precipitation_probability "can be null"
        REAL wind_speed
    }
```

- **No duplicates.** `daily_weather` has a primary key of two columns: city and date. `@Upsert` updates an existing row.
- **No garbage.** `onDelete = CASCADE` deletes the weather together with the city.
- **No half-saved data.** `replaceWeather` is a transaction: everything is saved or nothing is saved.

## Background update

- `MainActivity` calls `WorkManagerScheduler.scheduleMorningUpdate()` when the user opens the app.
- The work has a unique name and the `UPDATE` policy, so there is always only one periodic job.
- `setNextScheduleTimeOverride` sets the next start to 07:00 in the phone's time zone.
- After every finished run the worker plans the next 07:00 again. Without this, a run that started at 07:40 would move all the next runs to 07:40 or later.
- The job waits for internet (`NetworkType.CONNECTED`).
- If at least one city fails, the worker asks for a retry: after 15, 30 and 60 minutes. After 3 retries it gives up until the next morning.

## Why manual dependency injection and not Hilt

The app has only a few long-living objects. One small class, `AppContainer`, is enough, it needs no code generation, and it is easy to explain.

## Differences from the structure in the assignment

| Added file | Reason |
| --- | --- |
| `data/mapper/WeatherMapper.kt` | All conversions between DTO, domain and entity are in one place |
| `data/remote/NetworkErrors.kt` | All error handling rules are in one place |
| `data/settings/SettingsRepository.kt` | Saves the temperature unit (DataStore) |
| `di/AppContainer.kt` | Manual dependency injection |
| `viewmodel/CitySearchViewModel.kt` | The "Add city" screen has its own state |
| `viewmodel/AppViewModelFactory.kt` | Creates ViewModels with their dependencies |
| `ui/components/RemoveCityDialog.kt`, `WeatherFormat.kt`, `OpenMeteoLink.kt` | Small reusable UI parts |

`WeatherEntity.kt` also contains `CurrentWeatherEntity` (a separate table for the current weather).
