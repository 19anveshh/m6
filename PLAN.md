# M6 — Architecture & Implementation Plan (`PLAN.md`)

> **Phase 2 Deliverable** — Ready for user review and approval before writing application code.

---

## 1. Core Stack & Offline Constraints
* **App Name:** `M6` (`com.m6.tracker`)
* **Platform:** Android Only (`minSdk 26`, `targetSdk 35`)
* **Language & UI:** Kotlin + Jetpack Compose + Material 3 (Pure OLED Dark Theme)
* **Network Policy:** **100% Offline** — no `INTERNET` permission in `AndroidManifest.xml`, no cloud DB, no login, no analytics.
* **Local Persistence:**
  * **Room (SQLite):** Historical 180-day logs, study sessions, walk sessions, earning entries, sleep sessions.
  * **Jetpack DataStore (Preferences):** Active timer timestamps, rollover cursor, consecutive-miss streak, alert deduplication, preferences.
  * **JSON Backup:** Storage Access Framework (`CreateDocument` / `OpenDocument`) for **Export Backup (JSON)** and **Import Backup (JSON)** without needing broad external storage permissions.
* **System APIs:**
  * `ForegroundService` + persisted epoch timestamps (resilient Study & Walk tracking across screen-off and app kills).
  * `SensorManager` (`TYPE_STEP_COUNTER` primary with walk-start baseline delta, `TYPE_STEP_DETECTOR` fallback) — registered **only** while a Walk session is active.
  * `UsageStatsManager.queryEvents(...)` — computes daily screen time from **4:00 AM** to current time while **excluding `com.m6.tracker`**.
  * `WorkManager` + `NotificationManager` — checks screen time periodically and at the 4:00 AM rollover, sending local alerts at **2h 00m** and **2h 30m**.

---

## 2. Logical Day Boundary (`4:00 AM` Cutoff)
All daily calculations operate on a logical day running from **04:00:00 AM** to **03:59:59.999 AM** local time:

```kotlin
fun logicalDateFor(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): LocalDate {
    return Instant.ofEpochMilli(epochMillis)
        .atZone(zoneId)
        .minusHours(4)
        .toLocalDate()
}
```

* Studying past midnight (e.g., 1:30 AM) belongs to the same logical day.
* Sleep sessions attribute to `logicalDateFor(wakeTimeMillis)` (the day **Stop Sleep** is pressed).
* **Day `X / 180` Counter:** `ChronoUnit.DAYS.between(programStartDate, currentLogicalDate) + 1`, clamped/displayed relative to the 180-day campaign.

---

## 3. Exact Room Database Schema (`m6_database.db`)

### Table 1: `daily_logs`
| Column | Type | Notes |
|---|---|---|
| `logicalDate` | `String` (PK) | ISO `YYYY-MM-DD` (4:00 AM day key) |
| `dayNumber` | `Int` | `1..180` |
| `studyTargetMinutes` | `Int` | Default `360` (6h), max `720` (12h) |
| `studyPenaltyMinutes` | `Int` | `studyTargetMinutes - 360` |
| `studyCompletedSeconds` | `Long` | Sum of study seconds for this logical day |
| `consecutiveMissesAtEnd` | `Int` | Streak count after day closes (`0` if completed) |
| `walkDurationSeconds` | `Long` | Sum of all walk sessions on this day |
| `walkSteps` | `Int` | Sum of walk-only steps on this day |
| `earningTargetInr` | `Int` | Default `100`, max `1600` |
| `earningLoggedInr` | `Int` | Total `₹` logged on this day |
| `screenTimeMinutes` | `Int` | Cached daily screen time (excluding M6) |
| `sleepDurationMinutes` | `Long` | Total sleep minutes attributed to this wake-up day |
| `isRolledOver` | `Boolean` | Idempotency guard so rollover never runs twice for a day |
| `updatedAtMillis` | `Long` | Last update epoch ms |

### Table 2: `study_sessions`
| Column | Type | Notes |
|---|---|---|
| `id` | `Long` (PK, auto) | Unique session segment ID |
| `logicalDate` | `String` (FK, indexed) | References `daily_logs.logicalDate` |
| `startTimeMillis` | `Long` | Segment start timestamp |
| `endTimeMillis` | `Long` | Segment pause/stop timestamp |
| `durationSeconds` | `Long` | `(endTimeMillis - startTimeMillis) / 1000` |

### Table 3: `walk_sessions`
| Column | Type | Notes |
|---|---|---|
| `id` | `Long` (PK, auto) | Unique walk session ID |
| `logicalDate` | `String` (FK, indexed) | References `daily_logs.logicalDate` |
| `startTimeMillis` | `Long` | `Start Walk` timestamp |
| `endTimeMillis` | `Long` | `Stop Walk` timestamp |
| `durationSeconds` | `Long` | Session elapsed seconds |
| `steps` | `Int` | Steps counted strictly during this walk |

### Table 4: `earning_entries`
| Column | Type | Notes |
|---|---|---|
| `id` | `Long` (PK, auto) | Unique earning entry ID |
| `logicalDate` | `String` (FK, indexed) | References `daily_logs.logicalDate` |
| `amountInr` | `Int` | Amount in `₹` |
| `note` | `String` | Optional short label |
| `timestampMillis` | `Long` | Entry timestamp |

### Table 5: `sleep_sessions`
| Column | Type | Notes |
|---|---|---|
| `id` | `Long` (PK, auto) | Unique sleep ID |
| `logicalDate` | `String` (FK, indexed) | `logicalDateFor(wakeTimeMillis)` |
| `sleepStartMillis` | `Long` | `Start Sleep` timestamp |
| `wakeTimeMillis` | `Long` | `Stop Sleep` timestamp |
| `durationMinutes` | `Long` | `(wakeTimeMillis - sleepStartMillis) / 60000` |

---

## 4. Exact Jetpack DataStore Keys (`m6_prefs`)

| Key | Type | Default | Purpose |
|---|---|---|---|
| `program_start_date` | `String` | First launch date | Base date for `Day X / 180` |
| `last_evaluated_logical_date` | `String` | `""` | Tracks rollover progression |
| `consecutive_study_misses` | `Int` | `0` | Current consecutive missed study days |
| `study_timer_running` | `Boolean` | `false` | Active study state |
| `study_active_segment_start_millis` | `Long` | `0L` | Start time of running segment |
| `study_active_logical_date` | `String` | `""` | Logical day when active segment started |
| `study_accumulated_seconds_before_segment` | `Long` | `0L` | Persisted seconds from paused segments |
| `walk_timer_running` | `Boolean` | `false` | Active walk state |
| `walk_start_millis` | `Long` | `0L` | Active walk start epoch |
| `walk_logical_date` | `String` | `""` | Logical day of walk |
| `walk_initial_sensor_steps` | `Int` | `-1` | Baseline `TYPE_STEP_COUNTER` reading |
| `walk_current_session_steps` | `Int` | `0` | Live steps in active walk |
| `sleep_timer_running` | `Boolean` | `false` | Active sleep state |
| `sleep_start_millis` | `Long` | `0L` | `Start Sleep` epoch |
| `screen_alert_2h_sent_date` | `String` | `""` | Prevents duplicate `2h 00m` alert |
| `screen_alert_2h30_sent_date` | `String` | `""` | Prevents duplicate `2h 30m` alert |
| `reduce_motion_override` | `Boolean` | `false` | Optional manual reduced-motion toggle |

---

## 5. Exact Business Logic & Formulas

### A. Study Penalty Rollover (Evaluated per closed logical day)
1. Let `yesterdayStudiedMin = (yesterday.studyCompletedSeconds / 60L).toInt()`.
2. Remaining uncompleted target:
   $$R = \max(0,\ \text{yesterday.studyTargetMinutes} - \text{yesterdayStudiedMin})$$
3. If $R == 0$:
   * `consecutiveStudyMisses = 0`
   * `nextStudyTargetMinutes = 360` (6h 00m)
4. If $R > 0$:
   * `consecutiveStudyMisses += 1`
   * `multiplier = if (consecutiveStudyMisses == 1) 1.6 else 2.2`
   * `rawTarget = 360 + (R * multiplier).roundToInt()`
   * `nextStudyTargetMinutes = min(720, rawTarget)` (**12-hour = 720-min hard cap**)
   * `nextPenaltyMinutes = nextStudyTargetMinutes - 360`

### B. Earning Rollover (`₹100` Base, `₹1,600` Cap)
Let `earned = yesterday.earningLoggedInr` and `target = yesterday.earningTargetInr`:
* **Target met** (`earned >= target`): `nextEarningTargetInr = 100`
* **Full miss** (`earned == 0`): `nextEarningTargetInr = min(1600, target * 2)` (`100 -> 200 -> 400 -> 800 -> 1600`)
* **Partial miss** (`0 < earned < target`): `nextEarningTargetInr = min(1600, 100 + (target - earned))`

### C. Multi-Day Gap Rollover Safety
On app launch, foreground tick, or periodic 4:00 AM worker:
* If `currentLogicalDate > lastEvaluatedLogicalDate`, the `RolloverEngine` iterates chronologically day by day (`d = lastEvaluatedDate .. currentLogicalDate.minusDays(1)`), creating any missing `daily_logs` rows (with `0` study / `0` earnings if missed) and applying Study & Earning rollover step-by-step while marking `isRolledOver = true`.
* If the Study Timer is running *across* 4:00 AM, the segment is cleanly split at 4:00:00 AM so pre-4:00 AM seconds credit yesterday and post-4:00 AM seconds credit today.

### D. Background Timer Persistence
* **Study & Walk:** Run in `StudyWalkForegroundService` with a persistent, low-priority ongoing notification showing live status. Every tick displays `(System.currentTimeMillis() - startMillis)` added to persisted `DataStore` totals — **zero timer drift** even if the screen locks or Android restarts the process.
* **Walk Steps:** `SensorManager` listener is registered inside `StudyWalkForegroundService` **only** while `walk_timer_running == true`, and unregistered immediately on `Stop Walk`.
* **Sleep:** Uses pure `sleep_start_millis` persistence in `DataStore` (zero background battery usage). Pressing `Stop Sleep` computes `durationMinutes = (now - sleepStartMillis) / 60000` and assigns it to `logicalDateFor(now)`.

### E. Screen Time Limit (`2h 30m`, Excluding M6)
* Uses `UsageStatsManager.queryEvents(dayStart4AmMillis, nowMillis)` to pair `ACTIVITY_RESUMED` and `ACTIVITY_PAUSED` events per package, **skipping `context.packageName` (`com.m6.tracker`)** and system launcher noise where appropriate, summing foreground usage up to `now`.
* **Local Alerts:**
  * `>= 120 min` (`2h 00m`) and `screen_alert_2h_sent_date != today`: send *"M6 Alert: 2h 00m screen time used (30m left)"*.
  * `>= 150 min` (`2h 30m`) and `screen_alert_2h30_sent_date != today`: send *"M6 Limit Hit: 2h 30m daily screen time reached"*.

---

## 6. Visual, Minimal Dark & Motion Blueprint

### Visual Tokens (Pure OLED Minimal Dark)
* **Background:** `#000000` (Pure OLED Black)
* **Card Surface:** `#111111` with `1dp` hairline `#222222` border (`RoundedCornerShape(4.dp)` crisp geometry)
* **Primary Text:** `#ECEBE4` (Bone White) | **Muted Text:** `#888888`
* **Accents:** `#CCFF00` (Acid Lime for active/completed indicators), `#FFB000` (Amber warning at `2h 00m` / penalty), `#FF3B30` (Red limit hit / missed streak)
* **Typography:** `JetBrains Mono` / system monospace with `fontFeatureSettings = "tnum"` on all clocks, durations, steps, and `₹` figures.

### 4 Choreographed GPU-Composited Motion Moments (`graphicsLayer` only)
1. **Opening Quote Splash:** Pure `#000000` screen with `"Don't forget the words"` — `500ms` fade-in → `900ms` hold → `650ms` subtle boom dissolve (`scaleX/Y: 1f -> 1.18f`, `alpha: 1f -> 0f` using `CubicBezierEasing(0.23f, 1f, 0.32f, 1f)`).
2. **Staggered Pillar Card Entrance:** Dashboard cards enter with `45ms` stagger (`translationY` + `alpha`, `260ms`).
3. **Tactile Button Press Springs:** Start/Pause/Stop/Log buttons scale to `0.96f` on press with a snappy `140ms` spring release.
4. **Live Progress & Numeric Transitions:** Smoothly animated progress bars (`animateFloatAsState`) and crisp tabular clock updates.

---

## 7. Screens & Navigation Structure

Single-activity Compose app with a minimal dark 3-tab bottom bar (hidden during the initial Splash):
1. **`SplashOverlay`** — Opening `"Don't forget the words"` animation on every cold launch.
2. **`DashboardScreen` (Today)**
   * Top bar: `M6` title, **`Day X / 180`** pill, logical date (`4 AM` cycle).
   * **Card 1 — Study Timer (6h+):** `HH:MM:SS` completed/remaining, base `6h 00m` + penalty chip (`+Xh Ym`), consecutive-miss counter, `Start / Pause / Resume` button.
   * **Card 2 — Dedicated Walk (30m):** `MM:SS` + accumulated today (`Xm / 30m`), live walk-only steps, `Start Walk / Stop Walk` button.
   * **Card 3 — Screen Time (2h 30m max):** Today's non-M6 screen time bar + `Usage Access` quick-grant banner if missing.
   * **Card 4 — Daily Earning (`₹`):** `₹logged / ₹target` + rollover badge, `+ Log ₹` dialog (amount + optional note).
   * **Card 5 — Sleep Tracker:** `Start Sleep / Stop Sleep` button, live elapsed clock while sleeping, or today's wake-up sleep duration (`Xh Ym`).
3. **`HistoryScreen` (180 Days)**
   * **180-Day Heatmap Grid:** 180 compact cells (`Day 1..180`), shaded from `#161616` (`0/5` pillars) to `#CCFF00` (`5/5` pillars). Tapping a cell opens a **Day Detail Bottom Sheet** with all 5 pillar metrics.
   * Chronological list of logged days with pillar status indicators.
4. **`SettingsScreen` (Backup & Permissions)**
   * **Export Backup (JSON)** & **Import Backup (JSON)** with JSON schema validation and restore confirmation.
   * Permission status cards (`Usage Access`, `Activity Recognition`, `Notifications`) with 1-tap deep links to Android Settings.
   * Program Day 1 start date adjustment & Reduce Motion toggle.

---

## 8. Folder Structure

```text
app/src/main/java/com/m6/tracker/
├── M6Application.kt
├── MainActivity.kt
├── data/
│   ├── local/
│   │   ├── db/
│   │   │   ├── M6Database.kt
│   │   │   ├── DailyLogEntity.kt
│   │   │   ├── SessionEntities.kt
│   │   │   └── M6Dao.kt
│   │   └── datastore/
│   │       └── M6Preferences.kt
│   ├── backup/
│   │   └── BackupManager.kt
│   └── repository/
│       └── M6Repository.kt
├── domain/
│   ├── LogicalDayClock.kt
│   └── RolloverEngine.kt
├── service/
│   ├── StudyWalkForegroundService.kt
│   ├── StepCounterManager.kt
│   ├── ScreenTimeTracker.kt
│   ├── UsageAlertWorker.kt
│   └── NotificationHelper.kt
└── ui/
    ├── theme/
    │   ├── Color.kt
    │   ├── Type.kt
    │   └── Theme.kt
    ├── components/
    │   ├── MotionModifiers.kt
    │   └── PillarCard.kt
    ├── splash/
    │   └── SplashScreen.kt
    ├── dashboard/
    │   ├── DashboardScreen.kt
    │   └── DashboardViewModel.kt
    ├── history/
    │   ├── HistoryScreen.kt
    │   └── HistoryViewModel.kt
    └── settings/
        ├── SettingsScreen.kt
        └── SettingsViewModel.kt
```

---

## Next Step
Reply **"Approve"** (or tell me any tweaks you want) and I will start **Phase 3: Build the Offline Android App** by setting up the Android project and building module by module.
