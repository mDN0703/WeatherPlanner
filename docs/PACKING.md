# Packing checklist

Every trip has a list "Сөмкеге не салу керек" on its page. The user taps an item to mark it as packed and can add their own items: passport, charger, tickets. Everything is saved on the phone and works without internet.

## Two kinds of items

| Kind | Where it comes from | What is saved |
| --- | --- | --- |
| `PackingEntry.Suggested` | `TripAdvisor.packingList` calculates it from the forecast of the trip days | Only the check mark |
| `PackingEntry.Own` | The user | Name and check mark |

A suggestion itself is not saved, because the forecast changes every day. If an item is already packed and the new forecast does not need it, the item **stays in the list**, so the user can see it and take it out.

## How it works

```mermaid
flowchart LR
    SCREEN["PackingSection"] -->|"tap, add, remove"| VM["TripDetailsViewModel"]
    VM --> REPO["PackingRepository"]
    REPO -->|"check marks, own items"| DB["Room: packed_suggestions, own_packing_items"]
    TRIP["TripRepository: trip and forecast"] -->|"Flow"| REPO
    DB -->|"Flow"| REPO
    REPO -->|"Flow: PackingChecklist"| VM
    VM -->|"StateFlow"| SCREEN
```

## Rules

- Suggestions come first, own items follow in the order they were added.
- An empty name is not added. A name that is already among the user's own items is not added again; upper and lower case do not matter.
- A name is cut to 60 characters.
- An empty list is not "complete".
- If there is no forecast for the trip yet, the user can already add own items.

## Database version 6

| Table | Key | Content |
| --- | --- | --- |
| `packed_suggestions` | `trip_id`, `item` | A row exists only if the suggestion is packed |
| `own_packing_items` | `id` | `trip_id`, `name`, `is_packed` |

Both tables are connected to `trips` with `ON DELETE CASCADE`: the list is deleted together with the trip. `MIGRATION_5_6` only creates these tables, the saved trips are not changed.

## Tests

| Test | Who | What it checks |
| --- | --- | --- |
| `domain/PackingChecklistTest`, `data/PackingDaoTest`, `data/MigrationTest` | Participant 3 | Rules, tables, migration 5 → 6 |
| `data/PackingRepositoryTest` | Participant 2 | Forecast, check marks and own items together |
| `viewmodel/TripViewModelsTest` | Participant 1 | Marking, adding and removing on the trip page |
| `qa/PackingEndToEndTest` | Participant 4 | A real database file: the marks are kept after the app is opened again |
