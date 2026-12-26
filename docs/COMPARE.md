# City comparison

The screen answers one question: in which saved city is the weather better? The user chooses the days: today, the weekend or 7 days.

It opens from the first screen, with the row **"Қай қалада ауа райы жақсы?"**. The row is shown when at least two cities are saved.

## How it works

```mermaid
flowchart LR
    ROOM["Room: saved forecasts"] --> WR["WeatherRepository"]
    WR --> CR["CompareRepository"]
    CR --> RULES["CityComparison: which days, average score"]
    RULES --> ADV["TripAdvisor: score of one day"]
    CR --> VM["CompareViewModel"]
    VM --> UI["CompareScreen"]
```

## Rules

- `TripAdvisor` gives every day a score from 0 to 100. It looks at temperature, rain or snow, and wind. The trip page uses the same score.
- The score of a city is the average score of its days.
- 70 or more is "Қолайлы", 45 to 69 is "Орташа", less than 45 is "Қолайсыз".
- The weekend is the next Saturday and Sunday. On Sunday it is only today.
- "Today" is the date in the city, not on the phone.
- If the best score is the same in several cities, all of them are shown as the best.
- Cities without a saved forecast for these days are in a separate list.
- An old saved forecast can have fewer than 7 days. Then the average uses the days that exist, and the row shows their number, for example "Қолайлы күн: 2 / 5".
- No internet is needed: the screen reads only saved forecasts.

## How to show it in a demonstration

1. Save two or three cities with different weather, for example Almaty and Dubai.
2. On the first screen tap "Қай қалада ауа райы жақсы?".
3. Switch between "Бүгін", "Демалыс" and "7 күн". The order can change.
4. Tap a city to open its forecast.

## Tests

| Test | Who | What it checks |
| --- | --- | --- |
| `domain/CityComparisonTest` | Participant 3 | Order, average, weekend dates, time zones |
| `data/CompareRepositoryTest` | Participant 2 | Saved weather, periods, work without internet |
| `viewmodel/CompareViewModelTest` | Participant 1 | Loading, change of period, equal scores |
| `qa/CompareEndToEndTest` | Participant 4 | From the JSON answer to the ordered list |
