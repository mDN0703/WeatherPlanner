# Automatic trip lists

A trip changes its list by itself when its date comes:

```mermaid
flowchart LR
    P["Жоспарда"] -->|"first day of the trip"| T["Сапардамын"]
    T -->|"the day after the last day"| V["Барып келдім"]
    P -->|"the app was closed during the whole trip"| V
```

After a move the **Сапарлар** screen shows a message, for example "Алматы: «Сапардамын» тізіміне ауысты". A tap on it opens the new list.

## How it works

1. `MainActivity.onStart` calls `TripRepository.moveTripsByDate()` every time the app comes to the screen.
2. `TripListMover` decides which trips must move. It has no database and no Android code.
3. The repository saves the new lists in Room. Room sends the change through Flow, and the screen updates itself.
4. `movedTrips` keeps the message until the user closes it.

## Rules

- "Арман" and "Кейінге қалдырылды" never change by themselves: the user chose them.
- A trip that has not started yet does not move. If the user left early and moved it to "Сапардамын" by hand, it stays there.
- If a trip is cancelled, move it to "Кейінге қалдырылды". In "Жоспарда" it would move again, because its date has come.
- The date of the phone is used.
- The note, the star and the packing list do not change.

## Limits

- The lists are checked when the app is opened, not in the background. They are visible only in the app, so the user always sees the correct lists.
- A new trip that starts today stays in "Жоспарда" until the app is opened again.
- The message is kept in memory. If Android closes the app before the user sees it, the message is lost, but the lists are correct.

## How to show it in a demonstration

1. Add a trip that starts today.
2. Press Home and open the app again.
3. Open **Сапарлар**: the trip is in "Сапардамын", and the message is on the screen.

## Tests

| Test | Who | What it checks |
| --- | --- | --- |
| `domain/TripListMoverTest` | Participant 3 | First day, last day, lists that never move |
| `data/TripRepositoryTest` | Participant 2 | Saved lists, the message, a repeated check |
| `viewmodel/TripViewModelsTest` | Participant 1 | The trip in the new tab, the message is closed |
| `qa/TripListEndToEndTest` | Participant 4 | The whole way of a trip in a real Room database |
