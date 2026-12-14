# REPUBLIC

REPUBLIC is a local-first Android fitness and health app. It tracks workouts, plans and
activity analytics, and it reads health data from **Health Connect**. Everything is stored
on the phone. There is no account, no cloud service and no paid API.

## Stack

- Kotlin, Jetpack Compose, Material 3
- Room (local database, all queries off the main thread)
- Android Health Connect (read-only health import)
- Vico charts (line and column charts)
- Inter typeface bundled in `res/font`

## Build

You need JDK 17 and the Android SDK (platform 35, build-tools 35.0.0).

```bash
# one-time toolchain setup (Linux, free tools only)
bash scripts/setup-env.sh

# point Gradle at your SDK
echo "sdk.dir=$ANDROID_HOME" > local.properties

./gradlew assembleDebug        # debug APK
./gradlew assembleRelease      # release APK (signed with the local debug key)
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.
The release APK is written to `app/build/outputs/apk/release/app-release.apk`.

## What works

| Area | Details |
| --- | --- |
| Home | Steps ring, heart rate, calories, distance, active time, sleep, recent workout, weekly chart, sync status. Widgets can be hidden and reordered (Profile → Dashboard layout). |
| Activity | Day / week / month views, step and distance charts, daily history, week-over-week comparison. |
| Health | Heart rate (1D / 1W / 1M), resting heart rate trend, sleep duration, schedule, stages, derived sleep score, SpO₂, respiratory rate, blood pressure. |
| Workout | 50+ exercise library with instructions, custom exercises, routine builder, live session with weight/reps logging, automatic rest timer with vibration, personal records, history with set details. |
| Training plans | Seven templates (Full Body, Upper/Lower, Push/Pull/Legs, General Fitness, Beginner Strength, Mobility, Flexibility). Copy to your plans, add/remove days and exercises, start any day as a workout. |
| Statistics | Workout frequency, training volume, consistency, weekly volume, personal records, activity comparison. |
| Profile | Name, goals, experience, theme (dark/light/system), timers, health permissions, connected sources, JSON data export. |

## Health data rules

- Values come only from Health Connect records that the user allowed.
- A missing metric stays empty and shows an explanation. Nothing is estimated or invented,
  except two clearly labelled derived values: the sleep score and the 1RM estimate.
- Daily summaries are stored in Room with one row per day, so repeated syncs cannot create
  duplicates. Imported sessions and heart-rate samples use their Health Connect record id
  as the primary key.
- Health data never leaves the device. Export is a manual, user-started JSON share.

## Health Connect setup

1. Install **Health Connect** from the Play Store (if it is not built into the phone).
2. Connect your watch app to Health Connect and let it write data.
3. In REPUBLIC open **Profile → Health permissions** and grant read access.
4. Tap **Sync now**. Home re-syncs automatically at most every 15 minutes.

Not every watch exposes every metric. Sleep stages, SpO₂, respiratory rate and blood
pressure are often missing; REPUBLIC shows an unavailable state for those.

## Medical note

REPUBLIC is a fitness tool, not a medical device. It gives no diagnosis and replaces no
doctor.
