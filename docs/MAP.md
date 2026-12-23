# Weather map

The **Карта** tab shows the weather of the whole world on one flat map. The user chooses what to see (temperature, precipitation or wind) and the day (today and the next 6 days).

## Where the data comes from

| Data | Source |
| --- | --- |
| Places on the map | `WorldCities`: a list inside the app, so names and places are known without internet. Rank 1 cities are always visible, rank 2 and 3 appear when the map is zoomed in |
| Weather | Open-Meteo. Up to 50 places are asked in **one request** (`WeatherApi.getForecasts`) |
| Background picture | NASA Blue Marble (`res/raw/earth_day.jpg`), the same picture as the globe |
| Borders | Natural Earth (`res/raw/borders.bin`) |

## Offline-first, as everywhere in the app

```mermaid
flowchart LR
    SCREEN["MapScreen"] --> VM["MapViewModel"]
    VM -->|"refreshWorld, refreshPlace"| REPO["MapRepository"]
    REPO -->|"getForecasts, 50 places at a time"| API["Open-Meteo"]
    REPO -->|"replacePlaces (transaction)"| DB["Room: map_current_weather, map_daily_weather"]
    DB -->|"Flow"| REPO
    REPO -->|"Flow"| VM
```

- The screen reads the map only from Room. Without internet the saved map is shown with the time of the last update.
- The map is downloaded again only if the saved data is older than **one hour**, because Open-Meteo is free only up to 10 000 requests a day. The refresh button forces a download.
- A point tapped on the map gets a name from its coordinates (`MapPoints`). It is rounded to 0.1° (about 10 km), so a near tap does not download the same weather again. Points older than one day are deleted.
- If one place in the answer is broken, the other places are still saved.

## Database version 5

The map has its own two tables. They are **not** connected to `cities`: the map cities are not the user's cities.

| Table | Key | Content |
| --- | --- | --- |
| `map_current_weather` | `place_id` | Weather now, time zone, `updated_at` |
| `map_daily_weather` | `place_id`, `date` | 7 days. Deleted together with the place (CASCADE) |

`MIGRATION_4_5` only creates these two tables. The saved cities and trips are not changed: `MigrationTest` checks this from versions 2, 3 and 4.

## What the map shows for a day

`Forecast.mapReading(daysFromToday, now)`:

- **today**: the current temperature, weather and wind;
- **other days**: the maximum temperature of the day, its weather, precipitation probability and wind;
- the day is counted in the place's own time zone: in Tokyo tomorrow starts earlier than in Almaty.

## Tests

| Test | Who | What it checks |
| --- | --- | --- |
| `domain/WorldCitiesTest`, `data/MapWeatherDaoTest`, `data/MigrationTest` | Participant 3 | Cities, map tables, migration 4 → 5 |
| `data/MapApiTest`, `data/MapRepositoryTest`, `data/CitySearchRepositoryTest` | Participant 2 | One request for many places, batches, cache, search without internet |
| `viewmodel/MapViewModelTest`, `ui/map/MapMathTest` | Participant 1 | Layers, days, selected place; zoom and colours |
| `qa/MapEndToEndTest` | Participant 4 | Real Room database: saved, reused for an hour, kept without internet, the user's cities are not changed |
