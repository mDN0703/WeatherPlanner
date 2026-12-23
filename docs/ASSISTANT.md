# Offline assistant

The **Көмекші** tab is a chat. The user asks a question, and the app answers from the data saved on the phone: cities, their 7-day forecast and trips.

**It is not a neural network.** There is no internet request, no API key and no account. `LocalAssistant` looks for key words in the question and uses the same rules as the rest of the app (`OutfitAdvisor`, `TripAdvisor`).

## How a question is answered

```mermaid
flowchart LR
    SCREEN["AssistantScreen"] -->|"send(text)"| VM["AssistantViewModel"]
    VM -->|"answer(question, city)"| REPO["AssistantRepository"]
    REPO -->|"saved cities and forecast"| WR["WeatherRepository"]
    REPO -->|"trips"| TR["TripRepository"]
    WR --> DB["Room"]
    TR --> DB
    REPO -->|"AssistantContext"| LA["LocalAssistant"]
    LA -->|"LocalAnswer"| VM
    VM -->|"StateFlow: messages"| SCREEN
```

1. `LocalAssistant` finds the **topic**: clothes, rain, weather, best day or packing. The order matters: "Сапарыма қай күн жақсы?" is a question about the best day, not about packing.
2. It finds the **day**: today, tomorrow, the day after tomorrow, or a weekday ("сенбіде", "в среду"). Nothing said means today.
3. It finds the **city**: a saved city named in the question is more important than the city selected in the chat. Kazakh and Russian endings are allowed: "Алматыға", "в Астане".
4. A city that is in the app but not saved by the user gets its own answer. The assistant never takes the weather of another city.
5. The answer is a `LocalAnswer` object without text. The screen turns it into Kazakh text from `strings.xml`.

## Answers

| `LocalAnswer` | When |
| --- | --- |
| `Clothes` | What to wear. For today the current weather is used too |
| `Rain` | Precipitation probability and whether an umbrella is needed |
| `DayWeather` | Weather, minimum and maximum temperature, wind |
| `BestDay` | The day with the best score in the next days |
| `Packing` | What to take for the nearest trip from the Planned or Travelling list |
| `TripWithoutForecast` | The trip is too far, there is no forecast for its days yet |
| `CityNotSaved` | The question names a city that is not in the user's list |
| `NoForecast` | The city has no saved forecast for that day |
| `NoTrips`, `NoCities` | Nothing to answer about yet |
| `Help` | The question was not understood. The answer says what the assistant can do |

Trips in the Dream, Postponed and Visited lists are not used for packing.

## Limits

- Only 7 days of forecast are saved, so questions about later days get `NoForecast`.
- Key words are compared by their beginning ("киемін", "киейін" → "кие"). A very unusual question can get `Help`.
- The chat is not saved. It is cleared when the screen is closed or the user presses "Чатты тазалау".

## Tests

| Test | Who | What it checks |
| --- | --- | --- |
| `domain/LocalAssistantTest` | Participant 3 | Topics, days, cities, three languages |
| `data/AssistantRepositoryTest` | Participant 2 | Saved data is used, no new network request |
| `viewmodel/AssistantViewModelTest` | Participant 1 | Messages, selected city, clearing the chat |
| `qa/AssistantEndToEndTest` | Participant 4 | Real Room database, every ready question from `strings.xml`, answers change with the data |
