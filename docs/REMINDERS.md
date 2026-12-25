# Trip reminder

In the evening before a trip, at about 19:00, the phone shows a notification: the city, the dates, the weather of the first day and how many items are not packed yet. A tap opens the page of this trip.

The reminder is **off by default**. The user turns it on in **Settings > Сапарды еске салу**.

## How it works

```mermaid
flowchart LR
    SWITCH["Settings switch"] --> SCH["WorkManagerScheduler"]
    SCH -->|"every day, about 19:00"| WORKER["TripReminderWorker"]
    WORKER --> REPO["ReminderRepository"]
    REPO --> RULES["TripReminders: which trips"]
    REPO --> DATA["TripRepository, PackingRepository"]
    WORKER -->|"ReminderNotifier"| UI["TripReminderNotifications"]
    UI -->|"tap"| PAGE["Trip page"]
```

`ReminderNotifier` is an interface in `worker/`. The worker does not know how a reminder looks, and the texts stay in the UI layer. `WeatherTripPlannerApp` connects them.

## Rules

- Only trips from the list "Жоспарда" that start tomorrow are reminded.
- Android may start the work later than planned. If it starts after midnight, the trip that starts today is reminded too, with the text "Бүгін сапар".
- One trip has one notification. A repeated check replaces it.
- No internet is needed: trips, forecasts and packing lists are saved on the phone. The forecast is the last saved one.
- A trip that was added after the evening check is not reminded the same evening.

## Permission

From Android 13 the user must allow notifications. The app asks only when the switch is turned on. If the user refuses, Settings shows "Хабарландыруға рұқсат жоқ", and a tap on this row opens the phone settings.

## How to show it in a demonstration

1. Add a trip that starts tomorrow.
2. Open Settings, turn on "Бір күн бұрын еске салу" and allow notifications.
3. Tap "Ертеңгі сапарды қазір тексеру". The same worker runs at once.

## Tests

| Test | Who | What it checks |
| --- | --- | --- |
| `domain/TripRemindersTest`, `data/SettingsRepositoryTest` | Participant 3 | Which trips, next 19:00, the saved switch |
| `data/ReminderRepositoryTest` | Participant 2 | Trip, forecast and packing list together |
| `ui/notification/TripReminderNotificationsTest` | Participant 1 | Texts, tap, blocked notifications |
| `qa/ReminderEndToEndTest` | Participant 4 | From a saved trip to the notification |
