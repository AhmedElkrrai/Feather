<p align="center">
  <img src="store/graphics/feature-graphic.png" alt="Feather" width="720">
</p>

# Feather

A free to-do and habit app for Android. No ads, no accounts, no tracking and no internet permission: everything stays on
your phone.

## What it does

**Tasks**
- Type a task the way you would say it, "Call mom tomorrow 5pm #family", and Feather fills in the date, time and tag. It
  understands English and Arabic, and you can speak instead of typing.
- Notes, four priorities, checklists, tags inside tags, search, and a trash that keeps deleted tasks for 30 days.
- Repeating tasks, several reminders per task, snooze, and Complete straight from the notification.
- A focus timer for one task at a time.

**Habits**
- A goal for each week, with named times in the day if you want them.
- Every week you meet grows the habit's tree a stage; finished trees stay behind it, and winter brings snow.

**Small rewards**
- An owl keeps you company, and ordinary days bring things to its nest.
- A squirrel family's story opens chapter by chapter as your habits grow.
- Nothing is time-limited, random or paid.

**Around the phone**
- Widgets for today's list, the next task and quick add, a Quick Settings tile, and "share to Feather" from any app.
- Light, dark and pure black themes, and full right-to-left support in Arabic.
- Export and import your data, or let Feather back up once a day into a folder you choose. App lock if you want it.

## Screens

Taken from a development build with sample data.

| Today | Quick add | Side menu |
|---|---|---|
| <img src="docs/screenshots/today.png" alt="Today, with habits due now" width="260"> | <img src="docs/screenshots/quickadd.png" alt="Quick add reading a date, time and tag from one line" width="260"> | <img src="docs/screenshots/menu.png" alt="Side menu" width="260"> |

| Habits | A habit's tree | Your progress |
|---|---|---|
| <img src="docs/screenshots/habits.png" alt="Habits and their week" width="260"> | <img src="docs/screenshots/tree.png" alt="A habit tree in winter" width="260"> | <img src="docs/screenshots/progress.png" alt="Progress, habits tab" width="260"> |

| Squirrel family | Your nest | Nest prizes |
|---|---|---|
| <img src="docs/screenshots/story.png" alt="The squirrel family story" width="260"> | <img src="docs/screenshots/nest.png" alt="Your nest, with ways to customize it" width="260"> | <img src="docs/screenshots/prizes.png" alt="Nest prizes and how to earn them" width="260"> |

| A habit's week | All its weeks | Settings |
|---|---|---|
| <img src="docs/screenshots/week.png" alt="One week of a habit, its days on a leaf" width="260"> | <img src="docs/screenshots/weeks.png" alt="All the weeks of a habit, one leaf each" width="260"> | <img src="docs/screenshots/settings.png" alt="Settings" width="260"> |

## Building it

Android 8.0 (API 26) or newer. Built with Kotlin and Jetpack Compose; you need the Android SDK and JDK 17 or newer.

```bash
./gradlew assembleDebug
```

A release build is signed only if you add your own `keystore.properties` (see [store/RELEASE.md](store/RELEASE.md)).

## More

- [Features](FEATURES.md) and [architecture](ARCHITECTURE.md)
- [Privacy policy](store/PRIVACY.md)

## License

[MIT](LICENSE). Third-party libraries and assets keep their own licenses.
