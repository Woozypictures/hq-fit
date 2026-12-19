# HQ Fit handover (merge document)

Owner: Mahesh Sharma. Rewritten 11 Nov 2026 to start the merged HQ + HQ Fit chat. Personal system, single user. Repo is public and holds nothing secret. Companion: `claude/hq-handover.md` in the DASHBOARD Project (the HQ dashboard app). Plan: Claude Doc "HQ Fit" https://claude.ai/artifact/BkCFSDBQZRfmNYso315BEy (Stage 3 = screen spec, Stage 4 = build plan).

## 18 Dec: nightly backup to Google Drive
- Backup and restore has a Sign in to Drive button (Google's consent screen, short-lived tokens, nothing stored). Once signed in, each backup (nightly 03:30 or Back up now) is also uploaded to Drive, folder HQ / Fit Backups, and the newest 14 are kept (older ones go to Drive's bin). The local copy and the chosen-folder copy still happen.
- Fit's data reaches the desktop through HQ (see hq HANDOVER.md), not through Fit.
- Checked: CI green. Not checked: the sign-in or an upload on a phone (a 50 MB resumable upload), the 03:30 run signed in with the screen off.

## 1. What HQ Fit is

A native Android app (`uk.woozy.fit`, Kotlin, Jetpack Compose, AGPL-3.0, repo `Woozypictures/hq-fit`) that replaces Everfit (training) and Cronometer (nutrition). Data stays on the phone, encrypted. It writes food, water, weight and workouts to Health Connect and exposes a read-only summary to HQ (`uk.woozy.hq`) through a signature-protected ContentProvider.

Status in one line: every planned feature except a JSON export is built and compiles (CI run 52 green). Almost nothing has been verified on a real phone; Mahesh has installed it and begun testing (section 10).

## 2. Pieces

| Piece | Where |
|---|---|
| App | GitHub `Woozypictures/hq-fit`, branch `main`; modules `:app`, `:core:model` (JVM), `:core:data` (Room 2.6.1 + SQLCipher 4.6.1), `:core:designsystem` (Paparazzi) |
| CI | `.github/workflows/build.yml`: tests, lint, screenshots, signed APK, release `v0.<run>`; log and screenshots on orphan branch `build-log` |
| Updates | Obtainium pointed at the repo (public, no token) |
| Signing | GitHub Actions secrets `HQ_KEYSTORE_B64`, `HQ_KEYSTORE_PASS` (alias `hq`), same key as HQ. Never put it in a file in the repo or this doc. If the secret and Mahesh's copy are both lost, updates stop installing in place |
| HQ app | `Woozypictures/hq` (private), see HQ handover |
| Project docs | DASHBOARD Project: `claude/hq-fit-handover.md` (this), `claude/hq-handover.md` |

## 3. Data ownership

- Samsung Health owns steps, sleep, resting HR, active calories (read via Health Connect).
- HQ Fit owns workouts, sets, programmes, PRs, food diary, nutrients, water, targets, bodyweight, check-ins.
- Bodyweight comes from the Kamtron CS20M scale paired directly (Qingniu/QN protocol, ported from openScale, credited in NOTICE), plus weights other apps put in Health Connect.
- Health Connect writes: weights, workouts, food (`NutritionRecord`), water. Records carry `clientRecordId` `hqfit-weight|session|meal|water-<rowId>`; meals and workouts also a rising `clientRecordVersion` so edits update. Reads skip the app's own package. Imported Cronometer day totals are not re-sent.
- Provider for HQ: `content://uk.woozy.fit.summary/today`, permission `uk.woozy.fit.permission.READ_SUMMARY` (signature), read-only. Columns: date, kcal, protein_g, net_carbs_g, fat_g, water_ml, kcal_target, protein_target_g, net_carbs_target_g, fat_target_g, weight_kg, weight_at_ms, workout_today, workout_today_done, workouts_done_week, workouts_planned_week, checkin_date, checkin_mood, checkin_metrics, checkin_photo, version(=1). Empty cursor when the database cannot be opened.
- Targets: 2,297 kcal, 150 g protein, 260 g net carbs, 70 g fat, 8,500 steps, 8 x 250 ml water, goal 87.4 to 80 kg. Net carbs = carbs minus fibre.

## 4. Code map

- `app/ui/`: `HqFitRoot.kt` (navigation, tabs Today/Train/+/Diary/Progress, routes), `TodayScreen`, `TrainScreens`, `WorkoutScreen` (section cards, keypad, set types, RPE), `EditorScreens` (workout editor, custom exercise), `PastWorkouts`, `FoodScreens`, `FoodExtras` (recipes, nutrient summary, targets editor), `TabScreens` (Progress) + `Charts.kt` (Canvas), `ScaleScreen`, `HealthScreen`, `BackupScreen`, `SettingsScreens`/`SettingsExtras` (Profile, Workout, HQ connection), `ExerciseMedia` (pictures).
- `app/`: `SummaryProvider`, `BackupRunner` (+ nightly alarm 03:30), `WeighInReminder`, `CheckInReminder` (Sunday 18:00), `RestTimer`, `health/HealthGateway` + `HealthSync`, `scale/ScaleSession` (GATT).
- `core/data`: `db/` (entities, DAOs, `HqFitDatabase`, `DB_VERSION`, `Seed`, `DatabaseProvider`), `crypto/` (KeyVault, recovery key), `scale/QnProtocol` (pure, tested), `backup/`, `imports/CronometerImport`, `share/HqSummary`, `off/` (Open Food Facts), assets `exercises.tsv` (about 5,600, OpenGym text), `cofid.tsv`.
- `core/model`: pure Kotlin (Targets, Nutrients, Trend, Scheduler, programme, NumberEntry).
- `tools/`: `build_cofid.py`, `build_exercise_images.py` (regenerate assets from source files).
- Look: Everfit by default (page #F6F7FC, white cards, blue #2355FB) plus HQ's 17 schemes; appearance separate from scheme; optional Frosted glass (dark #2E2E2E, translucent cards). Font Google Sans (OFL).
- Encryption: random 32-byte DB key wrapped by the Android Keystore and by a recovery key (PBKDF2 200k + AES-GCM). Backup file `.hqfitbak` = encrypted DB + recovery-wrapped key; opens only with the recovery key.
- Database version 6 with AutoMigrations 1 to 6. After bumping `DB_VERSION`, copy the generated schema: `git show origin/build-log:shots/schemas/uk.woozy.fit.data.db.HqFitDatabase/N.json > core/data/schemas/.../N.json` (a test fails if it is missing). New entity fields go last with defaults (BackupTest uses positional constructors).

## 5. Working rules for the next session

- CI is the compiler (no Android SDK or Google Maven in the sandbox). Loop: push to `main`; `until git fetch -q origin build-log:refs/remotes/origin/build-log -f && git show origin/build-log:status.txt | grep -q "$sha"; do sleep 20; done`; then print `status.txt` and `grep -E "^e: |FAILED"` on `build.log`. Use a 600000 ms timeout; bare `sleep` is blocked. Expect an occasional fix-up build.
- Commit trailer: `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>` and the Claude-Session line.
- Keep this file current in the repo and in the Project (`Projects project_write` with `local_path` as an absolute path).
- Never claim on-device testing. Style: UK English, no em-dashes.
- Kotlin/Compose gotchas hit: cross-module smart casts (copy to a local val); named arguments for entity constructors; icon `EventRepeat` needs its extension import (use `CalendarMonth`); `combinedClickable`/`SwipeToDismissBox` need `@OptIn`; local functions that call composables must be `@Composable`; do not read `LocalContext` inside a click lambda.
- Obtainium: same package id and signing key, never change either.
- A failing source never wipes cached data; no tokens or personal data in logs.

## 6. Feature status (all built unless stated)

- Train: Full body A/B/C programme seeded (Mon/Wed/Fri, 10 weeks), week strip, move a day, past workouts, workout and programme editor (rename, sets/reps/weight/rest, reorder, supersets, add via picker, schedule), custom exercises.
- Live workout (Everfit flow, from his screen recording, run 50): top bar shows Total Duration and one dot per section; each section opens on an intro page (name, N exercises, Start Section, exercise list). After Start Section each exercise is its own full-screen page (start-position picture, set table, Add set, Mark all complete); supersets share a page with Mark all supersets. When an exercise's sets are all ticked it slides to the next page; the last page has Complete section, which shows a badge page ("N exercises, COMPLETED") and then moves to the next section's intro. After the last section the badge page says "Swipe to complete workout"; swiping finishes and opens the summary (asks first if sets are unticked). Edit on the badge page reopens the section; the X on an exercise page goes back to the intro. Also: keypad with step setting, previous column, swipe to delete with Undo, set types, RPE, replace/add exercise or superset, rest timer with notification, edit after saving, records and history, pictures and steps (tap the picture). Under each exercise name is an icon row (run 52): history (opens that exercise's history), note (per-exercise, saved to the session), replace, add (before, after, superset), more (how to do it, mark all complete). Finish now and Discard are in the top three-dot menu; the chevron closes the screen and keeps the session running.
- Food: diary, quick add, repeating foods, recipes, barcode scanner (CameraX + ML Kit) with Open Food Facts, custom foods, about 2,850 bundled CoFID foods, full nutrient summary, targets editor, water with undo, Cronometer daily-totals import (about 400 days, one entry per day).
- Body: scale pairing and live weight, typed weight, weekly weigh-in reminder, Sunday check-in tick boxes with reminder.
- Today: workout card, energy ring, water, steps and active kcal, check-in; pull to refresh; reorderable cards.
- Progress: weight vs 80 kg with trend and forecast date, 14-day calories, 8-week sessions and volume.
- Health Connect: permissions, steps/sleep/HR/kcal read, weights imported from other apps, food/water/weights/workouts written (last 3 days on each open, full 90 days weekly).
- Backups: manual and nightly encrypted backups (last 7 local plus optional folder), restore with recovery key, CSV exports (weights, diary, sets).
- Settings: appearance, colour scheme (18), Frosted glass, Targets, Scale, Health Connect, Backup, Profile, Workout, HQ connection (live preview of the provider output), Import and export (opens Backup).

## 7. Not built, and decisions

1. Everfit history import: DONE in run 52, but unverified on a phone. 308 workout days / 2,638 exercise entries (strength weights and reps only, Nov 2023 onward) were scraped from the Everfit metrics page via the built-in browser and bundled as `core/data/src/main/assets/everfit_history.tsv`. Backup and restore > Import Everfit history creates done sessions (marked scheduledId = -1, so they are NOT sent to Health Connect), maps exercises by name or creates custom ones, and is idempotent. NOT captured: treadmill walks, calf raises and other cardio/bodyweight entries (empty in the scrape), notes, durations, real times (all set to 12:00 on the day). Some single-exercise 'workouts' were folded under their exercise names. Files: `EverfitImport.kt`, test `EverfitImportTest`.
2. JSON export (CSV and encrypted backup exist).
3. Custom exercise photos or clips: not wanted for now.
4. HQ app changes: on hold until the chats are merged (section 9).
5. Exercise pictures cover 239 names (all but Machine-Assisted Pull-Up of the programme); most of OpenGym's names differ from free-exercise-db. Extend `tools/build_exercise_images.py` overrides to add more. Pictures load from raw.githubusercontent.com once, then cache.
6. Cronometer servings file has no nutrients, so food-level history cannot be rebuilt; day totals only. Cronometer vitamin D IU is converted /40 to mcg; its "Water (g)" is not imported.
7. Decided 11 Nov: Complete section leaves unticked sets unticked (they do not count). Each exercise has a "Mark all complete" button that ticks its remaining sets (fills target reps, no rest timer).

## 8. Known risks and limits

- Everything below runs on assumptions until tested on the phone: the QN packet decoder (hand-built frames only), Health Connect writes and permission flow, backup/restore, nightly alarm, provider, Cronometer import, section cards, pictures.
- A restore that fails after the old data is deleted cannot roll back.
- GATT status 133 on first scale connect is logged but not retried.
- Food search ranks by name only; with CoFID loaded generic searches return many near matches (limit 60).
- Carbs for CoFID foods are stored as CoFID carbohydrate plus fibre so net carbs equal CoFID's figure.

## 9. Merge plan with HQ

Both apps share a signing key, so the provider permission works. Work to do in the merged chat:
1. HQ reads `content://uk.woozy.fit.summary/today` (needs `<uses-permission android:name="uk.woozy.fit.permission.READ_SUMMARY"/>` and a `<queries>` entry for `uk.woozy.fit`), shows kcal/macros against targets, water, weight, today's workout and weekly count, and the Sunday check-in boxes in the Health/Fitness tab; ignore rows whose `version` it does not know.
2. HQ stops reading nutrition and weight from Health Connect once HQ Fit is the source (avoid double counting).
3. Decide whether HQ's Fitness sub-page needs anything else from HQ Fit (extend the provider, bump `version`).
4. Then run the switch-over checklist (section 11).

## 10. Phone checks (renumbered; none confirmed by Claude)

Foundation: 1 APK installs next to HQ and opens; 2 five tabs, + menu, Settings; 3 light/dark/system persists; 4 all 18 colour schemes, dark-native stay dark; 5 status/gesture bar icons readable; 6 Obtainium updates in place; 7 Settings > Design components opens.
Data and security: 8 first launch shows "Protect your data", wrong retype refused, right one opens Today (write the key down); 9 reopen goes straight to Today; 10 force-closing while the key is on screen makes a new key next launch; 11 update from an older build keeps data.
Train and workout: 12 Train shows Mon/Wed/Fri dots and sections/supersets match Everfit; 13 Move to another day; 14 Today shows the workout; 15 exercise library search; 16 start Fullbody B, tick a set (reps fill, rest timer, notification, vibration at zero), leave and return, Resume workout appears; 17 keypad and step setting; 18 swipe set to delete with Undo, long-press set for type and RPE; 19 section cards: Start, Complete section, last section finishes; 20 tap an exercise for pictures and steps (needs connection once); 21 Finish shows time, sets, volume, records; Discard keeps the day planned; edit a finished workout; 22 replace/add exercise; Records and history screens; 23 New workout, Edit workout, New exercise, Past workouts; 24 icon row under exercise name: history, note saves, replace, add menu, more menu; 25 Backup > Import Everfit history, then Records and exercise history show old sets, previous column fills, and Health Connect does not gain old workouts.
Food: 24 add food, quick add, change amount, water + Undo (also gone from Health Connect), repeating foods; 25 barcode scan, search, offline cache; 26 search "bread" (CoFID) and log 100 g; 27 Create a recipe; All nutrients summary; Targets editor.
Body and sync: 28 Scale: Bluetooth permission, Find scale after stepping on, live weight saves once settled; if it fails send the packet log; 29 typed weight and delete; weekly reminder; 30 Health Connect grant, steps/sleep/HR/kcal, Sync now imports weights, food/water/weights/workouts appear and are not duplicated, Cronometer-era days not re-sent; 31 delete a weight or diary entry removes it from Health Connect; 32 Today steps and kcal; Sunday check-in and 18:00 reminder.
Backup: 33 Back up now, folder copy, nightly status after 03:30; 34 Restore on a spare phone (asks for the recovery key); 35 Cronometer import adds about 400 days, running twice adds nothing; 36 CSV export opens in a spreadsheet; 37 Progress charts fill as you log.
Polish: 38 pull to refresh, reorder cards; 39 Frosted glass toggle; 40 Profile name on Today; HQ connection preview matches the day.
HQ link: needs the HQ change first (section 9).

## 11. Switch-over checklist

1. Run both apps side by side for a week (same food in Cronometer and HQ Fit, compare totals).
2. Sync Health Connect to bring in Feelfit weight history before removing Feelfit.
3. Take a backup and restore it once.
4. Turn on the nightly backup folder.
5. Change HQ (section 9), confirm no double counting.
6. Only then stop using Cronometer and Everfit (after running Import Everfit history and checking Records).

## 13. 11 Nov 2026 (evening): audit, HQ features, tablet, About (runs 54-57, Opus)

Fixed in the audit:
- Steps and active calories were summed from raw records, so phone + watch counted twice. Now Health Connect aggregates (same as HQ).
- Food logged for another day was sent to Health Connect at the time it was typed. Now it goes on that day at a usual meal time (`HealthSync.mealTime`).
- Sync stopped completely if any one write permission was off. Now each kind is sent when its own permission is on.
- Today's date, the calendar window, the Sunday check-in date and the diary/water flows were fixed at first composition, so staying open past midnight showed yesterday. `rememberToday()` (ui/Adaptive.kt) moves on.
- Targets edited in Targets did not show on Today until restart (`rememberTargets(db, route)` now reloads).
- Rotation or resizing restarted the activity and lost workout section state; `configChanges` added. The gate no longer flashes Loading when the database is already open.
- Lifting the finger after a long press also tapped the button underneath; the press is swallowed now.
- Scrolled pages slid under the status bar; status-bar padding now sits outside the scroll.
- Sunday reminder could never post on Android 13+ (permission never asked) and had no off switch: Settings > Notifications, asks for the permission, at most once a day.
- Manifest: COARSE location with FINE (lint), queries for Samsung Health and HQ.

Ported from HQ: long-press wiggle rearrange with a corner drag handle on Today and Progress, plus hide/show per card (`CardColumn`, prefs file `cards`); Cronometer-style energy card (3 rings + protein, net carbs, fat bars; burned ring full when there is a reading); 30-square steps bar (`Segments`); problems banner on Today only when Health Connect needs attention (tap opens Health Connect screen); tap steps to open Samsung Health; tap energy to open Diary; Progress "last 7 days vs the 7 before".

Tablet (Tab S9 Ultra landscape, about 1393 x 870 dp): tab pages use two columns of cards at 840 dp and wider (one column while rearranging); other pages are capped at 760 dp and centred; bottom bar tabs grouped in the middle 640 dp.

About (Settings): Created by Woozypictures, App version, Instagram / YouTube / X links (`AboutBlock`, `SOCIALS`).

Provider: sends default targets when none were edited, and a new `steps_target` column (version stays 1; HQ reads columns by name).

Debug-only demo mode: `app/src/debug/.../Demo.kt` (release has a no-op). `am start -n uk.woozy.fit/.MainActivity --ez demo true` skips the key step and fills two weeks of sample food, water and weights. Used by HQ's `screens` workflow, which builds both apps' debug APKs with the same debug key, installs them on an API 34 emulator and screenshots phone, Tab S9 Ultra landscape, dark and portrait. Run 1 confirmed HQ reads this app's provider (HQ showed the same kcal, water, workout and step goal). Not a phone test.

## 14. History feed for HQ (11 Nov 2026)
`SummaryProvider` also serves `content://uk.woozy.fit.summary/history` and `/weights` (last 30 days; see HQ HANDOVER section 13). Built by `HqHistoryBuilder` in `HqSummary.kt`. `/today` is unchanged, version stays 1.

## 15. 12 Nov 2026 (00:20): see Project doc `claude/handover-12-nov.md`
v0.60 exercise history chart/1RM/volume; v0.61 Highlighted nutrients (Today) and macro-split calorie chart (Progress); v0.62 Fullbody A start weights (fresh installs); v0.63 Backup and restore > Recovery key > Make a new recovery key (`KeyVault.replaceRecovery`); v0.64 profile photo (Settings > Profile, `Avatar.kt`) and import messages shown at the top of Backup and restore. Calorie target stays fixed (no exercise adjustment) by decision.

## 16. 12 Nov 2026 (evening): profile picture comes from HQ
Choose/Remove photo removed. `Avatar.syncFromHq` (ui/Avatar.kt) copies HQ's picture (the Notion DASHBOARD page icon) from `content://uk.woozy.hq.avatar/avatar` when its `stamp` changes, at most once a minute, from `AvatarCircle`. HQ not installed or without a picture: the stored picture stays. Permission `uk.woozy.hq.permission.READ_AVATAR` is declared here too (same key). NOT tested on a phone.

## 17. 16 Nov 2026 (01:00-01:40): GymMane round (runs 148-150, Opus)
Rollback point: branch `backup/pre-gymmane` = bee3fa5 (v0.147). Tag push is blocked by the proxy, so only the branch exists. To undo: reset main to that branch and push; schema 8 is additive (new table, two nullable columns), so an older build would need a reinstall only if it refuses the newer database.

Greens (run 148, v0.148):
- Add warm-up (button under the set table): 40% x 10, 60% x 5, 80% x 3, rounded down to the weight step, never below the bar on barbell lifts (`Plates.warmups`, `Sessions.addWarmups`). Warm-ups get negative set numbers so working sets keep 1..n; every volume, record, history and "previous" query now skips `setType = 'warmup'`.
- Plates per side under barbell exercises (`Plates.perSide`, bar weight in Settings > Workout).
- Exercise note shows under the name and carries to the next session when the plan has none (`SessionDao.lastNote`).
- 3-2-1 Get ready before the first set (tap to skip; Settings > Workout > Countdown).
- Header: "N of M sets . X kg" with a thin progress bar (warm-ups not counted).
- Toast "Next: <exercise>" on auto-slide.
- Tap the rest time (header text or glass pill) for a ruler-dial sheet: set time or Skip (`RulerPicker`, ui/Ruler.kt).
- Lock screen in the workout menu: dark overlay with the clock and rest, Hold to unlock.
- Scale > Type a weight: ruler dial (0.1 kg ticks) from the last weigh-in.
- Back already asked (Leave keeps it running); not changed.

Red #1 and Orange #6 (run 149, v0.149, schema 8):
- `exercise_pref` table (ExercisePrefEntity, `db.exercisePrefs()`): rule auto/double/linear/manual, rep range, weight step, rest, deload after N misses, assisted, auto warm-ups, bar weight.
- `Progression` (core/model, tested): double = all sets at top of range -> +step and back to bottom, else +1 rep; linear = all sets at target -> +step, else hold; N stalled sessions (missed and not beating the session before) -> about 10% lighter; assisted runs the other way. `Coach` (core/data) resolves settings and history.
- Workout: "Today 62.5 kg x 8 . why" under each exercise with Use (fills unticked working sets). More menu > Settings for this exercise (ExerciseSettingsSheet, ui/ExerciseSettings.kt). Exercise history: Next time card + Settings.
- Session start applies the exercise's own rest and auto warm-ups.
- `workout_session.sleep`, `.energy` (1-5).

Orange #5, #7, #8 (run 150, v0.150):
- Finish screen: headline (New personal record / Streak alive / Another one in the bank), volume vs the last session of the same name, sleep and energy bars (optional, tap again to clear), Save as a workout (template from what you did; schedule it in Programmes).
- Past workouts is now History: month calendar (tap a trained day to filter), month totals, cards with best set per exercise.
- Progress: Consistency card (12-week map, week streak, days trained); new card key "consistency".

Not done from the list: muscle map, rotation, mini player, logging a past day from the calendar, light session, ready-made plans, home card preview, PDF report. None of tonight's work has been checked on the phone.

## 18. 16 Nov 2026 (midday): navigation and settings round (run 152)
- Shrinking titles: `BackBar` is now a round back button over a big title that folds into a small centred title as the page scrolls. One `TitleCollapse` at the NavHost listens with nested scroll and resets per route; pages whose bar scrolls with the content pass `collapse = false` (Backup, Health, Scale, New exercise, Scan). Tab pages keep their own headers.
- Settings: search field (matches titles, captions and keywords for settings inside pages), groups Your app / You and targets / Data and help, Appearance, Notifications and About and design as pages. Workout settings split into Rest and While you train.
- Today: MORE folder tiles (Programmes, History, Records, Library, Scale) under the cards, hidden while rearranging.
- Fixed: the History route still opened the Everfit timeline, so last night's calendar was unreachable. Routes.PAST now opens the calendar (Calendar | Timeline switch); `timeline` route keeps the old screen.
- HQ has not had the same Settings or title change yet (parity rule).

## 19. 16 Nov 2026 (afternoon): muscle map, keep my order
- `core/data/.../Muscles.kt`: catalogue/typed muscle names -> 16 regions; main muscle 1 set, each helping region 0.5; warm-ups excluded. Secondaries read from exercises.tsv by name (`ui/MuscleMap.kt` MuscleCatalog), no schema change. Tests in MusclesTest.
- Progress card "Muscles" (`MuscleCard`, `BodyMap` canvas front/back): Week / 30 days (10 sets a week = full colour) / Recovery (72 h fade), falling behind (main regions under a third of the guide), sets per muscle bars.
- `Rotation.kt` + Settings > Workout > Your plan > Keep my order (meta key `keep_order`): Today offers the earliest planned workout from the last 14 days on; starting one moves it to today, and if it was missed the later planned ones slide by the same days. Missed banner hidden. HQ summary's workout_today follows it. Tests in RotationTest.
- SummaryProvider `/muscles`: region, name, week_sets, month_sets, last_hit_ms, version (HQ Health card).
- CI 156-158 green.
- 16 Nov (evening): six "Modern hypertrophy" ready plans (own plans, science-based style; group field on Plan; ReadyPlansTest checks names against exercises.tsv). Discard of a past-day log deletes its one-off schedule row; Seed one-off `cleanup_1113` removes the test row left on 13 Nov. PDF report redesigned (header band, tiles, weekly volume, sets per muscle, best lifts, zebra table, Google Sans, footer) with Open/Share after saving. Bigger body map; recovery uses main muscle only; no NEXT box for timed/cardio. CI 159-163 green.
- 16 Nov (night): GymMane friction port - tap Previous to copy last time into a set (SetRow onPreviousClick), swipe right duplicates a set below itself (SessionDao.shiftSets, undo), swipe left deletes at once with undo (old dialog removed), swipe the rest pill sideways to skip (GlassRestPill), suggested swaps when replacing (same muscle, done-before first), PlateSheet calculator from "Per side". HQ GlassNav.kt is now an exact copy of Fit's (only the theme lookup differs). Desktop artifact: same quick actions in the logger, glass on one recipe (22/26px blur, 1.2 saturation, 1px top specular), 22px card radius, 0.97 press, touch-action/tap-highlight, 6 ms touch haptic, shimmer skeletons. CI Fit 165-166, HQ 98.
- 16 Nov (late): squish on tab change fixed (width cap moved from NavHost onto each destination via `capped()`); EZ-bar lifts use a 10 kg bar; keypad shows the set and value; preview says Resume. Sync: weigh-in import dedupe widened (1 min, or 15 min and 0.5 kg); Today's Health Connect numbers cached per day (HealthCache) and kept through refreshes. HQ: workout merge (under 2 min dropped, overlap >= half = same, Woozy Fit > Samsung > others), tablet widget 28dp corner. CI Fit 176, HQ 100.
- 16 Nov (night): RecordsScreen and ExerciseHistoryScreen are LazyColumns (grouping and chart memoised); rest loop, workout clock and mini-player clock run under repeatOnLifecycle(RESUMED). DeskSync export adds `prs` (this week's e1RM beats vs everything before) for the desktop Weekly Review (Ctrl+K "Weekly review" or the button on the Morning brief; copy as Markdown; tasks done = Notion done + lastEditedTime in 7 days, falls back to desktop ticks). CI 178.

- 5 Dec (late): shared look. UiSync.kt (HQ) and ThemeSettings.uiAt/applyShared (Fit) keep the colour scheme and appearance the same in HQ, Woozy Fit and the desktop; newest change wins. HQ compares with Fit on every refresh (provider ui_get/ui_set) and takes desktop `ui.set` ops from the HQ Fit Inbox (Fit records them in desk_apply). HQ sends the snapshot straight away when the look changes. CI: HQ 107, Fit 180 green. NOT checked on a phone.

## 5 Dec 2026, late: desktop is now HQ
- Desktop artifact (version 1796510531-e8ee) draws HQ's own cards from the mirror HQ writes to the HQ Health page: Home (order, hidden and wide rules), Life, Health, Career, Create, sub-pages, and the full Settings page (same sections and controls).
- Settings changes on the desktop queue `cfg.set`; the look queues `ui.set`; the profile picture queues `avatar.set`. Newest change wins.
- Workouts, Food and Body sit under Health as the desktop extras.
- Sidebar focus ring removed. Favicon is HQ's four tiles (claude.ai's own tab icon can only be a generic word, so it stays generic).
- Checked: CI green (HQ run 109, Fit run 182); desktop rendered in a local browser with sample data on every tab, Settings, a sub-page and a narrow window; no console errors; no em-dashes.
- Not checked: on device or with live data; settings, look and picture round trips through the phone; the Food and Workouts pages are not yet restyled as Cronometer and Everfit desktop layouts.
- Later the same night (desktop version 1796511480-e58e):
  - Health > Workouts is now Everfit-style: a library of routines on the left (searchable, drag onto a day), a two-week training calendar with exercise previews, totals across the top and a history table.
  - Health > Food is now Cronometer-style: a diary table with meal subtotals and a daily total, plus energy summary, targets, calories split and water on the right.
  - A refresh button sits next to the picture. The R key also refreshes.
  - The tab icon is Grid.
  - The desktop also reads the Health page format from HQ builds before v0.109, so the cards fill in before the phone updates.
  - Checked: rendered in light and dark with sample data, and with the older format; no console errors.
  - Not checked: live data, and drag and drop by hand.

## Design audit fixes, 6 Dec 2026 (packs A to G)

Done in HQ, Woozy Fit and the desktop artifact in one session, from the audit in the DASHBOARD project (claude/design-audit-6-dec.md).

- A. Data safety: Undo on deletes in Fit (food, weigh-ins, routine exercises, water). Repeating foods can be deleted for one day or stopped; a deleted repeat no longer comes back (skip markers, no schema change). The desktop's food delete sends the same op with Undo.
- B. Honest messages: refresh in both apps says which source failed instead of always "Refreshed". HQ settings save when you finish a field and show "Saved". The + menu workout item opens the preview, never starts a workout.
- C. House rules: every plain tap in both apps ticks with no ripple (`tickable`); text buttons are pill buttons; nothing below 12 sp (12 px on the desktop) except GlassNav labels; emoji icons and pep lines removed; hard-coded red replaced by the scheme's warn colour.
- D. Signposting: chevron after section titles that open a page (HQ and desktop); the false drag handle on Fit's plan cards removed; the dead water task now opens the diary.
- E. Access: selected state on HQ choices and aria-pressed on the desktop; Move up/down for Home order (TalkBack actions in HQ, buttons on the desktop); desktop main landmark, Space and Enter on link rows, Tab kept inside open sheets, names on sidebar icons, visible focus.
- F. Layout: full width up to 1600, two-column sub-pages, settings at 860.
- G. Consistency: "Appearance: Match phone / Light / Dark" in Fit; "Data and connections" everywhere; "Woozy Fit" naming; one-off imports folded under Old imports; the component gallery and dBm figure off user screens; "·" separator.

Checked: CI green for each push; diffs read for logic errors; no em-dashes in added lines; desktop rendered in Playwright with mock data (no script errors, Move up/down reorders, chevrons and pressed states present).
Not checked: nothing was run on a phone or tablet. The emulator screenshot run failed last night and was not re-run.
Left for later: "Opens in" cues on cards that open other apps, day labels on the steps bars, a muscle map key, Delete/Duplicate shown on sets, the tab name as page title, one shared chip component in HQ, chart content descriptions.

### Audit leftovers, 6 Dec 2026 (evening)

- "Opens in" text cues dropped on purpose: Mahesh removed "Open in Notion" style text earlier because it read as AI-written. Chevrons stay icon only.
- HQ has one chip (`HqChip` in Chip.kt), the same size as Fit's: sub-page chips, event range, weekly span and settings chips all use it.
- Non-Home tabs show the date on the small line and the tab name as the title (HQ and desktop).
- Steps bars have day letters (week) or week-start dates (month) and a spoken summary (HQ and desktop).
- Muscle map has a shading key in all three; the drawing is hidden from screen readers because the lines under it say the same.
- Heads up items carry an icon as well as colour (HQ and desktop).
- Fit: Duplicate set and Delete set are in the long-press menu and offered to screen readers, not only on swipe. Fit's charts have spoken summaries.
- Screenshot workflow: waits for the emulator to settle, hides system error dialogs, logs why a tap misses, and no longer commits build files to screens-out.

Checked: CI green for both apps; desktop rendered in Playwright (no script errors, day labels, key and title present).
Not checked: no phone or tablet test.
- Found by the emulator screenshots and fixed: HQ's Home on a tablet left a column empty when cards had nothing to show. Cards now go in the shortest column and empty ones take no slot (Masonry.kt).
- Rest-day lines are plain ("Nothing to lift today"); no emoji around workout or section names. Empty-state pictures in Fit still use emoji on purpose.
- Both profile buttons read as "Settings" to screen readers.
- Still open, found by the screenshots: Woozy Fit on a tablet (840 dp and wider) still uses the bottom pill, not the left sidebar that CLAUDE.md asks for. Not started; needs a decision.

### Last audit items, 6 Dec 2026 (night)

- Woozy Fit has the left glass sidebar at 840 dp and wider (GlassSidebar.kt in the design system, ported from HQ's HqSidebar.kt). Phones keep the pill. Hidden during a running workout. Add sits under the tabs, Settings at the bottom.
- Sidebar highlight fixed in both apps: rows were measured against their own wrapper, so every row read 0 and the highlight never left the first tab. Checked in the emulator screenshots.
- Workout: swiping past the last section always asks before finishing; Mark all complete and Mark all supersets show "N sets ticked" with Undo. Not run on a device; no real workout started.
- Scanner: after logging, returns to the Diary even when opened from + on another tab.
- Rearrange page: screen readers get "Move to the day before" and "Move to the day after".
- Fit's wide Home uses the same shortest-column layout as HQ.
- Icons: Recipe has its own icon; Report and Exercise library no longer share one.
- HQ and desktop rows that open something show a chevron. Desktop: Settings search has a clear button; Pages rows use the chevron icon instead of ">".

Checked: CI green; desktop in Playwright; emulator screenshots (62 screens, phone and tablet).
Not checked: anything on a real phone or tablet.

## Rearranging keeps the columns, 6 Dec 2026 (late)
- On tablet and desktop, rearranging no longer switches to one column. The handle drags a card anywhere; it swaps with the card under its centre and the others glide. Shared GridDrag in Rearrange.kt (HQ and Fit), the same logic in the desktop's glue.js.
- Checked: CI build, desktop in Playwright (drag across columns, order saved). Not checked on a real phone or tablet.

## Muscle map redrawn, 6 Dec 2026 (late)
- Muscle shapes over a body outline, with a thin gap between muscles. BodyShapes.kt is identical in both apps apart from the package line; the desktop has the same path data. All made by hq/tools/body_shapes.py: change the shapes there and regenerate all three.
- Checked: CI build, desktop light and dark in Playwright. Not checked on a real phone or tablet.

## 7 Dec 2026 (early): instant sync, measurements, photos, vitamins
- Sync on open: HQ runs a full refresh whenever it opens (if over 20 s since the last), pushes settings to Notion 1.5 s after a change, and writes HQ Health whenever it changes (the 10-minute floor is gone). Woozy Fit sends `uk.woozy.hq.action.SYNC` (explicit, to HQ only) on start and stop, at most every 15 s; HQ's `SyncReceiver` (needs Fit's signature permission, which Fit now also uses) queues a one-off refresh 2 s later (`RefreshWorker.now`, REPLACE).
- Fit schema 10 (auto migration 9 to 10, 10.json committed from CI): `measurement` (cm per part) and `progress_photo` (JPEG up to ~1,440 px and under 900 KB plus a 320 px thumb, inside the encrypted DB, so in backups; never exported). Screens: Progress > Body card, Measurements, Progress photos (camera via a private FileProvider cache file deleted after saving, or gallery). Sunday check-in: metrics and photo open their screens and tick themselves on save. CSV export: measurements.
- Vitamins and minerals: Fit already had about 40 nutrients from CoFID. New seed part `micro_rni` adds UK RNIs for men 19-50 (British Nutrition Foundation table), fibre 30 g, sodium 2,400 mg max, saturated fat 30 g max, only where no target exists. DeskSync exports `nutrition.totals` (all nutrients per day, 14 days), `nutrition.microTargets`, and `body.measures`; new ops `measure.add`, `measure.delete`.
- Desktop: Body > Measurements (add, recent, delete), Food > Vitamins and minerals.
- Checked: CI green for both; desktop in Playwright with sample data; emulator screenshots of the new Fit screens (see screens-out). Not checked on a real phone: camera capture, the sync ping between the apps, photo size limits.

## 7 Dec 2026: plan cards (items 1 to 9 from the reels)
- New in HQ (phone and tablet) and the desktop: Today's one thing, This week board (priorities, day themes, workouts, events, tasks due, dinner), Improving or slipping (last 3 months against the 3 before), Money day checklist, Year plan with goals, How your posts are doing, Trending in your niche with Save as idea, pipeline stage counts. Settings > Plans edits all of it; it syncs through cfg.plan.
- New in Fit: Dinners this week on the Food diary, with one-tap Log for recipes. HQ and the desktop read it through the "plan" export; the desktop writes dinner.set and dinner.log through the Inbox.
- Scheduled tasks updated: Metricool now writes posts, consistency, best_day, top_fix and monthly; the morning task writes one_thing and trending and files saved ideas into Notion Ideas with Status Idea.
- Checked: Fit and HQ CI builds green; desktop JS syntax; desktop cards, checklist tick, dinner edit and Settings > Plans in Playwright against mock data (light theme); no em-dashes in the built page.
- Not checked: nothing on a real device or the emulator for this batch; the new feed keys stay empty until the 06:14 and 06:43 runs on 8 Dec.

## 7 Dec 2026 (late): Food page and food lists
- Desktop Food page now follows Cronometer: diary on top with groups that fold, then Energy summary, Targets and Calories from, then every nutrient (General, Carbohydrates, Lipids, Vitamins, Minerals) with bars and nutrient balances. Clicking a diary row shows that food's numbers; clicking elsewhere or Esc goes back to the day. Clicking outside Log food closes it. Picking a food in Log food shows every nutrient for the amount.
- Food lists: USDA FoodData Central (Foundation, SR Legacy, survey; 13,341 foods) and Open Food Facts UK (80,118 products scanned at least once; kcal fields holding kJ fixed or dropped). Built from Mahesh's own downloads with tools/fooddb. Fit loads them once in the background after the database opens; the desktop loads usda.txt and offuk.txt.
- Fit now sends every nutrient per diary entry to the desktop (was macros only).
- Checked: Fit CI green; desktop JS syntax; Playwright on mock data for folding, row selection, clicking off, closing Log food from outside, USDA and UK product search.
- Not checked: on a phone. The first open after updating Fit loads about 93,000 foods in the background, which may take a little while before they show in search.

## 7 Dec 2026 (night): food sources, Food page polish
- New food lists: Canadian Nutrient File 2015 (5,689), NEVO 2025/9.0 (2,328), AFCD Release 3 (1,588), and 19,532 USDA branded foods from brands also sold in the UK. Sources credited in app/src/main/assets/licenses/FOOD-DATA-SOURCES.txt and tools/fooddb/README.md. NCCDB, Cronometer's CFCD and Nutritionix are paid or private; IFCDB has no public download.
- Desktop Add food: Cronometer layout (search, All / Yours / Common foods / Brands, one table, picked food panel). Saved meals show under Yours.
- Desktop diary: no row buttons; click, Ctrl/Cmd click and Shift click select; right-click menu: view or edit, repeat every day, copy to today, copy, paste, create recipe, create meal, delete (Delete key too).
- Fit ops added: food.repeat, recipe.create, meal.save (meals kept in meta saved_meals and exported as nutrition.meals). Your foods now export full nutrients.
- Desktop renders now patch the page in place (setHTML in hq.js) instead of redrawing, so rings and cards do not replay on every click.
- Title shows the page (Overview, Fitness...) when the menu is open, in HQ and the desktop.
- Checked: Fit and HQ CI green; desktop JS syntax; Playwright on mock data for selection, menu actions, meal save and pick, edit dialog, delete, search across the new lists.
- Not checked: on a phone or tablet. Saved meals can only be made and used on the desktop so far; the phone does not show them yet.

## 8 Dec 2026: Create planner, Posts audit and content cards (from the command centre review)
- Notion Ideas database gained Hook, Other hooks, Priority, Platforms, Notes, Links, Script, Caption, Shots and Filming date, and a Filmed stage. Script is three parts (Hook, Main, Call to action) with on-screen text in [square brackets]; Shots is one per line, filmed ones start with "x ".
- New Create pages in HQ (phone and tablet) and the desktop: Ideas (quick add, search, stage and priority filters, side panel on tablet and desktop, sheet on phone), Develop (hook, script parts, word count, on-screen text, caption), Film (tracker Need to film, Filmed, Editing, Posted; shot list beside the script; filming and posting days), Calendar (month, board, list) and Posts (search, platform filter, sort, per-post audit against your average). HQ writes Ideas with its own Notion token (IdeasSrc in Sources.kt); the desktop writes through the Notion connector outbox.
- New Create cards: weekly headline, biggest changes this week (Mondays), what's working and what's not, views by day, best day to post (bars). Trending: hashtag pause (tap a tag, or Settings > Plans; kept in cfg.plan.paused), 7/30/90 day figures, creators to watch.
- Desktop search (Ctrl+K) now also finds pages, ideas, posts and foods.
- Section, Panel, Muted, Pill and Segments moved from MainActivity to Blocks.kt so Create.kt can share them.
- Scheduled tasks: Metricool writes all_posts, by_weekday, working, not_working, headline and daily. The morning task skips paused hashtags, adds w7/w30/w90 and creators, flags filming days, lists Filmed videos, and writes week_changes on Mondays.
- Checked: HQ CI green; desktop JS syntax; desktop Create overview, all five pages, calendar views and search in Playwright on mock data; Notion property write formats tested on the template row and put back.
- Not checked: on a phone or tablet. The new feed keys stay empty until the 06:14 and 06:43 runs on 9 Dec. Writes from the planner have not been tried against the live database from the apps.

## 8 Dec 2026 (late): fixes from a real workout
- Workout: no "Next:" or "N sets ticked / Undo" pop-ups (set deleted still offers Undo). Header shows only the progress bar, not "16 of 22 sets". The "Today 100 kg x 11, same weight, one more rep" line and its Use button are gone. Add warm-up is an icon in the tool row and in the three-dot menu.
- Keypad: tapping anywhere that is not a weight or reps box closes it.
- Rest notification: "Rest" with the countdown, then one line with the next exercise and its load.
- Finish screen: the blue header scrolls away; time and stats first, then the record card with each record inside it, then sleep and energy (no helper text), then the rating. No workout details, no Save as a workout. Edit sets and Done side by side.
- Training: swipe the week strip or use the arrows to go back 12 weeks (or ahead 10). Rearrange shows missed workouts from the last 14 days above today, so one can be dragged to today or later; nothing moves into the past.
- History: no month totals row; each workout card shows only its date, name and summary line.
- Sync pill: just the dot and how long ago (tap still syncs).
- Dinners this week taken out of Fit, HQ's week board and the desktop for now. The data and ops stay. Parked as a Notion task for meal prep.
- Checked: Fit and HQ CI; desktop JS syntax and Playwright. Not checked on the phone. No workout started to test.

## 9 Dec 2026: Home day view (from the planner reel)
- Home on HQ (phone and tablet) and the desktop now opens with a day hero: a ring split by part, "X of Y done", and Workout, Food and water, and Habits counts. Below it, a week strip with a ring per day (arrows go back or forward a week; tap a day to see it).
- New Home cards, first in the default order and added to the front of saved orders: Day schedule (calendar events plus the planned workout), Trackers (water glasses, food, protein, steps; always today), Habits (tick per day, dots for the last 7 days).
- Habits live in cfg.plan.habits {items, done{date: [text]}} and sync like other settings; edit them in Settings > Plans. Defaults come from the old Notion H A B I T S columns that Fit does not already track.
- Fit's plan export adds last week's workouts, done_on (days with a logged session), days {date: {k, w}} for food and water, and water_target.
- Checked: HQ and Fit CI; desktop JS syntax; Playwright on mock data (wide and phone widths, ticking a habit, picking a day). Not checked on the phone or tablet.
- Watch: the Notion workspace hit its SQL query allowance tonight. The desktop's live Notion reads use that allowance too.

## 9 Dec 2026 (afternoon): menu counts and one change for the week
- Menu counts on the tablet sidebar (HQ and Fit's shared sidebar, new badge parameter) and the desktop: Home = tasks due today or overdue; Life > Apartment = renewals due in 30 days; Health = today's workout not done yet; Career > CIMA = exams where revision should have started; Create > Develop = ideas in Scripting, Create > Film = ideas in Filming. A tab shows its pages' counts while they are folded. The phone pill has no counts.
- HQ loads the Ideas list once in the background so the Create counts show before Create is opened.
- Morning task writes next_change {text, why} on Mondays; the "Biggest changes this week" card shows it at the top in a dark box.
- Skipped on purpose (Mahesh's call): evening check-in, life wheel score, weekly review page, Waiting on you page, hours tile.
- Checked: desktop JS syntax and Playwright on mock data (badges open and closed, next change box). CI below. Not checked on the tablet.

## 9 Dec 2026 (evening): Fit tabs and GymMane comparison
- Tabs: Home, Train, Add (round accent button in the middle of the pill), Diary, Profile. Progress now lives under Profile.
- Pill: drag a finger across it to move between tabs (haptic tick per tab, lift on press). Same GlassNav.kt in HQ. Top fade is now a soft gradient, not a solid band.
- Transitions: tabs slide towards the side you moved to with a spring and fade; pages push in from the right.
- Home: nutrients moved to Diary; water and steps share one row.
- Train: week strip, Up next with Start or View, four tiles (Programmes, Exercises, Records, History), the last three workouts, New workout and New exercise.
- Profile: picture, name, workouts, hours and kg lifted; Medals (12, from real history) with a full page; Progress cards below; settings cog; the header folds into a small bar on scroll; pull down at the top for this month's recap.
- Exercise library: search pill, By area, Equipment and Favourites chips, list grouped by area with pictures and a star. The exercise page is the existing full sheet.
- Fewer footnotes on Progress and the muscle cards.
- Checked: CI green in both repos, diff read. Not checked: nothing tried on a phone; drag feel, pull-to-recap and the fold need a real test.

## 9 Dec 2026 (night): fixes after first look
- Profile tab opened the old settings page: both used the route "profile". The tab is now "me"; the settings page is "settings_profile" (also opened by tapping your picture on Profile).
- Quick add opens full width above the pill. Top fade: solid frosted glass under the clock, short eased fade below (HQ too).
- Home: no picture in the header (Profile has it); "Scheduled for today" removed. Train: Recent and the New buttons removed.
- Library: By area opens a list of areas; groups are the muscle map's regions; every row shows a body picture with the main muscle in the accent colour. The exercise page adds the body map and "Also works".
- Checked: CI green in both repos, diff read. Not checked on a phone.

## 9 Dec 2026 (night): Diary in the GymMane style
- Order: title with date (tap to pick a day), week strip (ring per day for calories, swipe for other weeks), macro card, "What did you eat?" search pill with a scan button, Favourites and Saved meals cards, meal tabs (Breakfast, Lunch, Dinner, Snacks) with one meal card (kcal, P C F chips, foods, Add button, quick add), water, supplement chips, nutrients.
- Supplement chips come from anything logged as a supplement in the last 90 days; tap logs it with last time's amount, tap again removes it (and from Health Connect).
- Add food takes tab and focus from the route; new tab Saved meals (recipes). New DAO queries only, no schema change.
- Checked: CI green (first run failed downloading Robolectric, re-run passed), diff read. Not checked on a phone.

## 9 Dec 2026 (late): round 3
- Pill drag read a stale tab, so some drags (e.g. to Profile) did nothing; it now reads the current tab (HQ too).
- Scroll position is kept on Back (rememberKeptScroll waits for the page to load before returning). Library keeps filters and list.
- Workout: a finished section bursts real falling confetti from the badge, then slides on to the next section by itself (once). Timed exercises lose the duplicate time under the name; Mark all complete is only in the three-dot menu.
- Profile recap: no dim; the accent colour grows out of the picture, the picture glides to the middle, words rise in; Close reverses it. "Trend needs..." footnote gone; tonnes chip says "lifted".
- Diary: Train's week calendar (swipe for other weeks), search, Favourites and Saved meals, water, then folding meal cards (Breakfast to Supplements). Supplement chips and the nutrients card removed.
- Checked: CI green both repos, diff read. Not checked on a phone.

## 9 Dec 2026 (late): from the GymMane repo
- GymMane (github.com/InlitX/GymMane): code GPL-3.0 with "Based on GymMane by InlitX" credit; exercise art CC BY-SA 4.0 (Workout Guide / Everkinetic). Credits in app/src/main/assets/licenses/ART-AND-MEDALS.txt.
- Exercise drawings: tools/exercise_art/build.py builds assets/art (273 drawings) and exercise_art.tsv (320 names, including a hand list of Mahesh's own exercises). Library rows and the exercise page use them (page animates between poses); others keep the body map.
- Medals: GymMane's 19 medal pictures (assets/medals), new medal list (workouts, weeks running, tonnes, sets, hours, first plan/record). Tap one on the Medals page for a close-up that flips in and tilts.
- Top edge: content now fades out as it reaches the top (mask, like GymMane's edge_fade shader) instead of a band painted over it. HQ too (GlassNav.kt parity).
- Not taken: GymMane's 561-food list (no source named; Fit's CoFID/USDA/CNF/AFCD/NEVO/OFF data is far larger), its food photos (no licence stated), the 3D medal shader (Flutter GLSL; the pictures carry the look).
- Checked: CI green both repos, diff read. Not checked on a phone.

## 9 Dec 2026 (night): GymMane round 2
- Drawings now cover 907 exercise names (330 drawings): exact names, GymMane's alias list, and "same movement on other kit" (equipment words dropped, posture kept; one-word movements need an exact match). A random sample of 50 was checked by eye; a few near misses remain possible.
- Rolling numbers (designsystem RollingNumber) on Profile chips, recap and Diary meal totals. Cards rise in on first view (riseIn) on Home, Profile, Train and Diary; HQ's cards (HCard) too.
- Exercise page: strength curve (best estimated 1RM per session, Epley) and heaviest weight for 1, 3, 5, 8, 10 and 12 reps.
- Gym pass: photo of the card in private storage, shown with the screen at full brightness. From Profile (card icon) and the + menu.
- Checked: CI green both repos (one Robolectric download failure re-run, one missing import fixed). Not checked on a phone.

## 9 Dec 2026 (late night): round 4 and GymMane motion
- Gym pass removed. Water and steps cards share a height. Recap closes onto the picture (screen coordinates; Profile picture hidden while open).
- Diary: GymMane day card (eaten, ring with remaining, target; carbs, protein, fat side by side; tap for all nutrients). Supplements row gone. Date label says Today / Yesterday / Tomorrow; tap returns to today. Week strip is the same component as Train (marker over today, ticks on done or logged days, chosen day filled).
- Audit items: sleep and energy insight card (Profile), weekly weight rate with On pace, muscles falling behind (muscle card, week), Weekly goal reached headline, deload weeks (Settings > Workout; half the sets, 10% less, saved as light), strength trend per month, 12-month consistency calendar, goals per exercise, training-day and progress-photo reminders (Settings > Workout).
- Journal (Train > Journal): month calendar, notes per day, editor. New table journal_entry, DB version 11 with AutoMigration 10 to 11. OPEN: schemas/11.json is generated in CI but not committed yet; commit it before the next database change.
- Tools (Train > Tools): 1RM, RPE load, warm-up, plates, calories, protein, water, BMI, body fat.
- Motion from GymMane's source: cards scroll away at the top (shrink, drift, fade), numbers roll up from zero on first view, confetti flutters with a strong-light-light haptic. HQ gets rise-in, rolling and scroll-away; HQ tabs slide on a spring. Desktop: cards rise in on page change.
- Checked: CI green in both repos, diff read. Not checked on a phone.

## 9 Dec 2026 (late): GymMane liquid capsule, dots, shimmer
- Tab capsule moves like GymMane's liquid pill: leading edge overshoots, trailing edge eases, pinches mid-move (460 ms); grows, brightens and casts a shadow while dragged.
- Dotted page background (26 dp grid, muted at 18%) in Fit, HQ and the desktop.
- Loading placeholders shimmer (a band of light sweeps across).
- Checked: CI green, diff read. Not checked on a phone.

## 9 Dec 2026 (night): topo background, held bubble
- Page background is now topographic contour lines (marching squares on a smooth made-up landscape, muted at 16%, cached per screen size) in place of dots; desktop draws the same as an SVG.
- Held tab bubble: no shadow or darker fill (they showed through as grey blocks); it grows with a white sheen and rim instead.
- Checked: CI green, diff read. Not checked on a phone.
- Topo lines now use the Willpowered site recipe (value noise, 3 octaves, scale 0.0028, 14 dp cells, levels 0.22 to 0.8 every 0.034, 0.9 dp lines) in the accent colour at 14%; desktop too.

## 9 Dec 2026 (night): GymMane checked live on the phone
- Seen through Phone Link: tabs fade through rather than slide; inner pages cover the tabs while the page below dims and the pill hides; Home folds its big header into a small centred date bar; exercise details are a full page (big drawing, Settings for this exercise, Set a goal, How to); pulling down on Profile shows a chevron and the picture travels.
- Built: the pill sinks away on inner pages and rises back; a small centred title bar slides in on Home (date), Train and Diary once the big title scrolls off.
- Not built: fade-through tabs (kept the slide you liked), exercise page as a full page (still a sheet).
- Checked: CI green, diff read. Not checked on a phone.

## 10 Dec 2026: background clashes, Profile, Diary, sliding toggles
- Topo lines: half the strength (0.07), only on the four tabs, fade out by 42% down the screen and drift slowly (40 s loop, off with reduce motion). Inner pages (Add food, scan, quick add) have no lines.
- Workout, its preview and summary no longer get the top fade, so the blue header is whole.
- Tab top bar is drawn by the root above the fade: solid page colour behind the clock and title, then a short fade. Pages report title and scroll via LocalTabBar.
- scrollAway no longer moves cards down; they shrink towards their top edge and fade, so they cannot cover the card below.
- Home: the More tiles are gone (all in Train; Scale in Profile).
- Diary: Breakfast, Lunch, Dinner and Snacks in one card, each still folds.
- Profile: blue banner with the picture over its foot; stat chips are equal white cards with icons; "Tonnes lifted" spelt out. Body card rebuilt like GymMane's box (photo fan, title, Measurements link, latest measurements). Strength card hidden on Profile; Training report moved to Settings, Data and connections.
- DragSegments (designsystem): tap or hold and slide like the pill. Used by SegmentedChoice and Consumed / Remaining.
- Checked: CI green, diff read. Not checked on a device.

## 10 Dec 2026 (early): moving cards, water buttons, recap on tap
- Blue cards: the waves and circles drift slowly (14 second loop); the workout preview's sheens sway. Still with reduce motion.
- Top fade and topo lines now ease in and out over about 0.3 s when the route changes, so a back swipe from the workout preview to Train no longer flashes the fade across the blue card. topoBackground takes an alpha lambda, so the path is not rebuilt during the fade.
- Topo back up to 0.12, reaching half way down.
- Profile: the pull-down gesture is gone; tapping the picture opens the recap. Picture and height stay in Settings, Profile.
- Water (Home and Diary): round minus (takes the last glass off) and a wide plus with the glass size. Water and Steps show the figure big with the target small beside it.
- Checked: CI, diff read. Not checked on a device.

## To do
- Flesh out Tools (Train). It has nine plain calculators (1RM, RPE load, Warm-up, Plates, Calories, Protein, Water, BMI, Body fat). Ideas: fill 1RM from your best logged set per lift, open Plates and Warm-up from inside a workout, save a result to targets (Calories, Protein, Water), add a rest timer and a kg/lb converter.
- GymMane tidy for Home and Profile: eyebrow plus big date header with a streak chip; a "This week" card (volume, sets, records, days ring); section labels outside cards with a See all pill; 2-column stat tiles with small uppercase labels and small units.
- Commit core/data/schemas/.../11.json before any further database change.

## 10 Dec 2026 (late morning): GymMane round
- Portrait only (MainActivity screenOrientation).
- Home: TODAY over the date in big type, a weeks-in-a-row flame on the right. Card order (new saved key today_v2): workout (FocusCard), This week strip (moved from Train), tasks, energy, water and steps. Water and Steps use the same small capital label as Tasks and Energy.
- FocusCard (Common.kt): GymMane's focus card on the animated blue card, used on Home and Train.
- Tasks fill a ring as they go and tick only when done: food at 90% of the day's calories, water at the full target.
- Train: focus card, then the six tiles, then Training, Muscles, and Sleep and energy cards (moved from Profile; ProgressScreen takes page and defaults).
- Profile: Edit profile pill on the banner; photos card straight under the medals; medal strip scrolls sideways, tapping a medal opens a sheet with a coin you drag to spin (face narrows, rim shows, flick carries on and settles face on). Scrolling down shows a blue bar with your name in the middle.
- Medals page: summary card (earned of total, percentage, bar), then Earned and Locked as two-column tiles.
- Edit profile: blue banner with picture and camera badge, name, sex, age, height, activity. These fill the calculators.
- Tools rebuilt like GymMane: result card on top, - and + rows (hold to repeat), sliding sex and goal choices, chips. Added DOTS, Wilks and FFMI (checked against GymMane's screenshots: DOTS 301.3, Wilks 299.3 for 420 kg at 75 kg). The in-workout plate sheet is gone; the plate line under a set stays as text.
- Scan: white text on dark bands over the camera.
- Tab top bar now keyed by route (NavBackStackEntry), so a page sliding out never leaves its title over the next one. Profile uses it with the blue style.
- Nav: the capsule moves on tap and the page follows 150 ms later, so the glide is never stalled by the new page's first frames.
- Page changes follow GymMane: old page fades out first (about 110 ms) and shrinks a touch, new page fades in from a small shift and a 3% zoom. Sideways between tabs, a short rise or drop for pages.
- Diary: swipe an entry left to delete it, with Undo.
- Topo lines cover the whole background on tabs and fade towards the bottom.
- Checked: CI green, diff read, formulas worked by hand. Not checked on a device.

## 10 Dec 2026 (midday): medal shine
- MedalBadge takes an optional shine; Modifier.medalShine draws a soft diagonal band plus a thin bright core, clipped to the medal (SrcAtop on an offscreen layer). No shader, so it runs on every Android version.
- Earned medals in the strip and on the Medals page glint every few seconds (rememberGlint, off with reduce motion). In the spin sheet the glint follows the turn and drifts while resting; the rim's highlight slides as the coin turns.
- GymMane UX teardown written to the DASHBOARD project (claude/gymmane-ux-teardown-10-dec.md), with a suggested build order.
- Checked: CI green, diff read. Not checked on a device.

## 10 Dec 2026 (evening): metal medals and the GymMane build order
- Medals: real metal on Android 13+ (AGSL RuntimeShader in MedalMetal, ProfileScreen.kt): the art's shading becomes a bump map with a slight dome, lit by a circling key light, reflected light strips and a rim. The light drifts slowly in the strip and on the Medals page, and follows the spin in the sheet. Older Android keeps the painted glint.
- Build order from claude/gymmane-ux-teardown-10-dec.md, checked against what Fit already had:
  1. Forward copy: new. Editing a set's weight or reps updates later sets of the same exercise while they are undone, the same type and still hold the old value.
  2. Last time chip: already there (tap the Previous numbers).
  3. Rest lengths: new. No rest in the middle of a superset round; after an exercise's last set, at least "Rest before the next exercise" (setting, default 2:30, or Same).
  4. Rest bar: new -15 and +15 (clamped 5 s to 10 min); tap to edit, swipe to skip and Skip were already there.
  5. Keep screen on: already there.
  6. Swipe a set right to copy, left to delete, with Undo: already there.
  7. Warm-ups: the button now removes the ramp again when none of it is ticked.
  8. Swap: new. Once sets are ticked they stay under the old exercise and the new one goes straight after with the sets that were left (Sessions.replace, two tests). Suggestions ranked: same equipment, favourites, done before.
  9. Auto-advance: already there.
  10. Lock with hold to unlock: already there.
  11. Set types: new. Tap the set number to choose Normal, Warm-up, Drop or To failure; the number is coloured by type.
  12. Effort: new, setting "Ask how hard each set was" (off by default). RPE 6 to 10 chips under the set you just ticked.
  13. Supersets: already grouped; rest now waits for the end of the round (see 3).
- Checked: CI green including the new swap tests, diff read. Not checked on a device; the shader has not been seen running.

## 10 Dec 2026 (evening): navigation upgrade (claude/navigation-plan-10-dec.md)
- GlassItem now carries an outlined icon, a filled icon, a badge dot with a spoken label, and whether it has shortcuts. GlassNav.kt and GlassSidebar.kt changed in both apps (GlassNav still byte-identical apart from package and theme lines).
- Tap to top: tapping the tab you are on scrolls its page to the top (360 ms, instant with reduce motion). rememberKeptScroll registers each page's scroll by route (LocalTabScrolls). On the tablet sidebar, from an inner page it goes back to the tab.
- Predictive back: android:enableOnBackInvokedCallback="true"; the existing pop transitions follow the swipe.
- Icons: outlined when not picked, filled when picked, cross-faded in 180 ms.
- The centre + turns into an x while the quick add menu is open; TalkBack reads Close.
- Badges: a dot on Train while a workout runs; a dot on Profile for a medal earned since you last opened Medals or a medal's sheet (MedalSeen; a fresh install counts what you have as seen).
- Hold a tab for shortcuts in a bubble over it: Home (Add water, Weigh in), Train (Today's workout or Back to workout, Exercises, History), Diary (Add food, Scan barcode, Quick add), Profile (Medals, Settings). A drag along the pill is ignored while the bubble is open. Shortcuts are also TalkBack actions.
- Add food: the search box (with the scanner) now sits at the bottom, above the keyboard. Results keep their order (best match at the top of the list, not reversed as the plan suggested).
- Checked: CI green, diff read. Not checked on a device; the test checklist is in the plan doc.

## 11 Dec 2026: feedback from a real workout (10 Dec)
- Home: the energy switch now changes the first ring (Consumed, or Remaining/Over); the third ring is the goal. The streak pill opens the training calendar. The focus card title is the name as written in real bold (Google Sans has no extra bold, so the forced weight looked smeared); the same fix on the Home date, medal count and tool results.
- Tabs: the small top bar is one per page (keyed by route), so Diary's title no longer slides out over Profile. No edge fade on Profile (its banner is full bleed).
- Topo: two layers now, drifting opposite ways over 30 s, the second fading in and out, so the lines visibly move. Desktop matches (two fixed layers, CSS). Still with reduce motion.
- Workout header: the clock big with a live dot, section dots, sets line, and a lock button. The menu (finish, lock, light session, discard) is gone: Finish workout and Discard sit at the foot of every exercise page, Light session moved to the end screen.
- Exercise card (GymMane): name (tap for how to), Swap chip, one menu (How to do it, History, Add or Edit note, Add exercise after, Add as superset, Exercise settings, Mark all done). The Target line is gone (the goal is the faint reps). Under the sets, dashed Add set and Add warm-up / Remove warm-up; the fire, plus and minus icons are gone.
- Set rows no longer swipe (a page swipe kept copying or deleting sets). Tap the set number or hold the row: Normal, Warm-up, Drop set, To failure, Copy set, Delete set. Deleting closes the number gap; Undo reopens it.
- One toast for the whole workout, at the bottom, with Undo for delete, copy, warm-ups added or removed and mark all done. GlassToast is now the solid panel the menus use (card colour, light rim), in HQ and the desktop too.
- Menus: the shadow was cut off at the popup's edge (the band under the menu). The popup now carries clear space round the panel.
- How-to sheet: drawing, name, Works, Also, Equipment, note, steps (first four, then Show all). Stats, chart, history and similar exercises are gone from it. The drawings were solid black because their paths need even-odd fill (as GymMane draws them); fixed.
- Exercise history page: record (heaviest set, estimated max, small trend line), goal, next target, then one line per workout (tap for its sets), six shown then Show all.
- Rest notification: title "Next: Romanian deadlift, dumbbells", load under it ("50 kg × 10"); Rest over reads the same.
- Last section complete: Everfit's swipe to complete slider (drag the round button to the end). Unticked sets still ask first.
- End screen: blue summary card (date and times, name, headline, minutes, sets, kg lifted, volume against last time), then one card with three matching sliders (How hard was it, Sleep last night, Energy), then records one line each with the value on the right, then Light session. It now has the edge fade like other pages.
- Checked: CI green, diff read. Not checked on a device; no workout was started.

## 11 Dec 2026 (afternoon): topo that reshapes, solid medals
- Topo: back to one set of lines (two overlapping layers clashed). The contours are now recomputed about 20 times a second from a landscape that is warped over time (domain warp), while the heights the lines are drawn at creep upwards, so lines bend, swell, split and join. Still with reduce motion. HQ (GlassNav copy) and the desktop (one canvas, paused when the tab is hidden) match. Desktop frames were checked headless at 0, 6 and 12 s: the shapes change.
- Medals: drawn as solid coins (Coin in ProfileScreen). The body is the medal's own outline stacked along its axis in darker metal, with a lighter middle like a rolled rim, so hexagonal medals get a hexagonal edge. The face sits on the near end; past 90 degrees you see the back. The big medal rests turned 18 degrees and sways slowly; the small ones in Profile and Medals sit at 16 degrees so the edge shows. The old detached rim bar is gone.
- Audit of the three dashboards in the DASHBOARD project: claude/reels-audit-11-dec.md.
- Checked: CI, diff read. Not checked on a device.

## 11 Dec 2026 (evening): GymMane's medal, smoother page changes
- The big medal is now GymMane's own shader (assets/shaders/medal.frag, AGPL, credited in NOTICE) ported to AGSL in ui/Medal3D.kt: ray-marched body, step and plate, round or hexagonal, bronze, silver, gold or diamond with gems, icon embossed on the plate, name and WOOZY FIT on the back, studio reflections, matte when locked. Icons are the nearest Material icons to GymMane's Phosphor ones. Spin physics copied from MedalSpin: drag both ways (turn and tip), flick, settle on a face with a tick, tap to flip, stops drawing when still. If the shader fails to compile it falls back to the flat medal.
- Small medals are GymMane's renders shown as they are (the metal shader and glint on them are gone).
- Lag: the topo was rebuilt on the main thread 20 times a second and HWUI had to tessellate a new path each time. It is now drawn into an alpha bitmap on a background thread (15 a second, three buffers) and the main thread draws one image. HQ has the same (GlassNav).
- Checked: CI green. Not checked on a device; the shader has never been seen running.

## 11 Dec 2026, late: Flow 2 audit fixes
- Recap: tonnage over 10 t is labelled "lifted", not "kg".
- Profile consistency: "days trained" now counts only the 12 weeks or 12 months on show.
- Train focus card always says "View workout" (it opens the preview).
- Home water card shows ml under 1 L (250 ml no longer reads 0.3 L).
- Checked: CI build, diff read. Not checked on a device.
- Still open from the audit (AUDIT_PARITY.md, not committed): Flow 1 top fixes, Flow 2 rows 5, 7, 8, 12, 14, 18, 32.

## 15 Dec 2026: fix list round 1 (FIXES.md)
- Workout screen: header shows the section name and clock (tap it for the section's list); rest is a card in the middle with the workout dimmed (tap outside to tuck it into the pill); sets use GymMane steppers (- value +, circle tick); the keypad edits only the field tapped, Done closes it, no exercise name, the row scrolls into view, an outside tap only closes it, Back closes it first; Everfit row of icons under the name (swap, history, how to, add after, superset, settings, mark all, remove) and a pinned note; no Finish / Discard under the card, leaving asks Keep it running / Finish / Discard; "Keep going" no longer jumps pages; "1 exercise", "Start section"; Add warm-up hidden once a working set is done.
- Rest notification: own layout, "Rest" with the countdown and "Next: ..." under it, no time stamp in the header.
- Preview: rounded hero, "FRIDAY 11 DEC", "Start workout".
- Back from a past workout returns to where it was opened; Timeline in 24-hour time; empty workouts hidden from pickers; Exercises has a New exercise button, glass menus, Clear filters, your exercises first; New exercise uses area and kit chips and goes back after Save.
- Done pill for card editing is placed against the window (was off screen until you scrolled to the bottom). Same in HQ.
- Phones stay portrait.
- Checked: CI build of the workout rework (v0.277), diffs read. Not checked on a device.

## 15 Dec 2026: round 2
- Countdown names are one word: Date w Antonia is Date, Avengers: Doomsday is Doom, Watch Tour / Echo Team Day is Watch. A glued "DatewAntonia" also gives Date. "short: X" in the event description overrides.
- Bank and Moneyhub hints no longer show under Connect to unlock (app and desktop).
- Apartment page in HQ and on the desktop, built from Apartment_Dashboard_v21 in Drive (no Excel came through as an attachment). Edits save to the Notion page "HQ Apartment model".
- Pull to refresh in both apps is now a small glass button with a ring that fills as you pull.
- Fit: pause, "Still going?" card after 3 h, live record toast, medal sheet after a workout, "What you did" card with Copy as text, preview rows open How to, missed banner opens that workout, Eaten ring, water task scrolls to Water.
- Desktop published (version 1797352001-c1b4).
- Inspiration for usable pages: rebeccabuilds 2027 picks life areas and turns each into a goal, a cadence (daily or weekly) and one task for today, with a month of sticky notes. pebbleplanner.app gave nothing readable without running it.
- Checked: CI green on both repos up to 04d7162 / e137c0e, diffs read, name rule run against the real titles. Not checked on a device; KWGT not retested.

## 15 Dec 2026: round 3
- HQ and desktop: Portfolios page (total, one card per account with a line chart once there are two monthly values, Update adds a row dated today in Notion). Square bars are rounded and fill in smoothly. Cards stay in the column you put them in. Archive sub-page and parked build lines removed. Desktop Health > Workouts calendar days are tall again (a nutrition calendar style had shrunk them).
- HQ Health: Progress photos card, the first and newest photo of each pose, read from Woozy Fit through the signature-protected provider. Photos stay on the phone; the desktop does not get them.
- Fit: empty workout (hold Train or the + menu), steps sheet with the week, weekly goal "x of y days" on Home, past empty day sheet (trained, rest, ill, away), history cards list exercises and best sets, Edit workout steppers in m:ss, "Moved to" toast with Undo, tidy swap labels, recovery key Copy and Save, keyboard Done confirms, Edit profile opens once after setup.
- Still open: C8 profile black screen (steps needed), C6 counters while editing, D7, D10, D11 (usable pages next).
- Checked: CI, diffs read, desktop script syntax. Not checked on a device; Phone Link was not available this round.

## 15 Dec 2026: round 4 (FIXES.md complete)
- Usable pages: every Notion page is drawn inside HQ and the desktop (Archive.kt TreePage, arch.js). Tick to-dos, hold a line to change or delete it (double-click on the desktop), + Add a note or to-do, toggles stay closed until tapped, secret toggles hidden until Show. Databases list their entries. Notion links open in an in-app viewer. No "Open in Notion" pills left. Archive is back in Life.
- Reading page (Reading.kt, read.js): quote, challenge shelf, reading now with +1 chapter, books by status, authors, add a book, 3D book sheet with status, stars and chapters.
- Life, Health and Career open with four summary tiles. Home Health card holds macros plus steps, sleep and resting heart rate (homeV3 migration hides the old small cards once).
- Done in the header while rearranging cards; rings fill once per launch; pages change without scaling; plurals; page colour behind Settings (C8 guess).
- Sub-tab pill drags like the nav pill (GlassNav.kt, byte-identical in both apps).
- Fit CI retries when the Robolectric jar download fails.
- Desktop published 1797374307-e63e.
- Checked: CI green (HQ 4f8fce7, Fit d71de65), diffs read, desktop script syntax. Phone Link: HQ Settings, Profile and targets, photo picker and back all fine, no black screen seen.
- Not checked on a device: page editing, Reading, summary tiles, Health card, sub-tab drag, header Done, Fit empty workout and new sheets. Reading on the desktop not seen with real data (Notion query limit hit that night).
- Open: C8 black screen needs exact steps if it comes back; C6 "Done still slides" meaning unclear.

## 16 Dec 2026: audit tally finished (round 6)
Everything left in the AUDIT_PARITY.md fix tally is built.
- Workout: tap the section name and clock for "This workout" (every exercise with its sets; tap to jump; arrows move it up or down, a superset moves as one, Undo). Haptic tick on each 3-2-1 number and when a rest swipe crosses the skip point (GlassNav, both apps). Deload week shows "Light session" with Train as usual, which brings back the left-out sets and usual weights (Sessions.undoDeload).
- Exercises: the how-to sheet has History, and Edit and Delete for your own exercises (delete is refused while the exercise is in a workout; a rename carries to its logged sets). Edit workout rows have an inline set stepper. Log a workout uses the shared ListSheet.
- Launch: a workout started in the last 12 hours opens straight away, once per launch. "Notifications are off" with Turn on, in the workout and Workout settings. The battery question moved to the end screen of the first workout. Backup's recovery key confirm: keyboard Done saves, mismatch in the warning colour.
- Empty states: Records (Back to Train or Clear search), exercise history (How to do it), History month (Log a workout, Go to this month, Log a past workout).
- Larger: Reduce effects in Appearance (Full or Reduced): still topo, solid glass without blur, pages fade. It is part of the shared look, so HQ, Woozy Fit and the desktop follow each other (ui_get/ui_set carry "reduce", HQ Health ui.reduce, desktop ui.set). My equipment in Workout settings ranks swaps that need other kit last. First step medal (bronze, flag), shown once after first setup; phones that already counted medals count it as seen.
- Already there, checked in code: set type explanations (F4 R16), draining rest fill on the rest card and pill (F5 R1), recovery key gate keyboard padding and warning colour (F1 R7, R8).
- Desktop 1797379366-b73f: Effects option; checked in local headless Chromium (toggle, body class, no blur, queued ui.set). Not seen with live data.
- Checked: CI green (Fit acf480d, HQ 959b832), diffs read, GlassNav still identical apart from the theme lines. Not checked on a device: none of round 6. No workout was started.
- Closed by Mahesh (16 Dec): C8 black screen, KWGT variables and calendar tap, desktop Done button. Next: check rounds 3 to 6 on the phone together, then build the HQ tabs.
- Ideas to consider for the HQ tabs (from the reels and links, not decided yet): energy check-in (Low / Okay / On fire), Carried over with Move all to today plus Next 7 days, life areas to goal / cadence / one task today, richer summary tiles (change chip, 7-bar trend, Updated date), project pages (X of Y, DO FIRST, This week, Add to a week), and smaller ones (Tonight's three, Brain dump, days-until pill). Details in the DASHBOARD project doc claude/handover-15-dec.md.

## 16 Dec (later): round 7
- Widget: under the top priority it now shows "Today 40% . 2 of 5 done" with a thin bar (the Home card's score, same dayParts), replacing "Then: next task". Redraws when a habit is ticked.
- Sub-tab pill (GlassSubTabs) now moves like the nav pill: finger-following capsule, lift, stretch, glow. GlassNav.kt still identical in both apps.
- Smoothness: baseline profile and profileinstaller added to both apps (neither had one); plan JSON is parsed once, not on every redraw. A baseline profile only takes effect after Android next optimises the app (usually overnight on charge).
- Privacy mode (HQ and desktop): eye beside the avatar on Life blurs Flat, Money, Apartment, Portfolios and Finances. Per device, not synced. Fit has no money screens, so nothing there.
- Desktop: card rise cut from 0.56 s plus 0.35 s stagger to 0.3 s plus 0.15 s, no scaling; background contour lines pause during page changes, scrolling and drags.
- Checked: desktop in headless Chromium (no script errors, eye toggles, blur applies, survives reload). Not checked: any of the Android changes on a device, and real GPU smoothness. CI result recorded below once green.
- 16 Dec (round 7b): HQ widget, privacy and desktop pill changes (see HQ HANDOVER.md). Nothing changed in Fit.

## 16 Dec (night): round 8, from his first real workout
Built from his notes after a full workout on the phone. Checked: builds on CI, diff read. Not checked: any of it on a device.
- Workout: exercise card now has four round buttons (History, Comments, Swap, a three-dots menu). The menu holds Add set or round, Delete last set, Replace, Add before, Add after, Add a superset, warm-up on or off, Settings and Remove exercise. Nothing on the card scrolls sideways, so a swipe over the buttons moves between exercises.
- Add set and Add warm-up tabs are gone; the foot of the card is one Mark all button. The pinned note only shows once it has text. History and Comments open one card with two tabs.
- (i) sits on the bottom right of the exercise picture and opens how to do it.
- A ticked set marks only its round button. The row keeps its background, so rows no longer merge.
- Back steps out one level: exercise page, section start page, then the workout overview with Continue and Cancel workout (plus a small Minimise link, kept so a workout can still be left running). The top-left button is now an X and asks "Cancel (section)?" with a red Cancel and Resume section.
- Rest card sits at the bottom and drops into the pill when you touch away; the pill gets its own room under the last card.
- Rest notification reads "Rest 02:13" on the title line.
- Finish card: a slim header with the name and numbers appears when you scroll; What you did now has a picture, name and a line per set.
- Not done: Everfit was not opened on the phone to compare (needs Phone Link).

## 16 Dec (late): Everfit audit and overview header
- Checked: ran Fullbody A in Everfit through Phone Link (desktop window, not a phone): back and cancel flow, button row and menu, set tick styling, rest card, rest pill, completed-workout page. Deleted the test workout afterwards.
- Everfit differences noted: rest card is a bottom sheet with ring, -30s/+30s, Next up and Skip; the pill is a small ring in the bottom-left; the end page is a congratulations card, and the detail page lists sets as "1. 5 kg x 15" with a 1RM column and shrinks its header on scroll.
- Fit: Continue and Cancel now sit at the top of "This workout" (side by side), with Add exercise under them. Auto-advance after the last set was already built in round 4; not re-checked on a device.
- Not checked: anything on a phone; swipe across the action buttons (left for Mahesh).

## 17 Dec (early): end card, menu sheet, overview, sidebar, how-to sheet
- Changed: end card uses the page title fold (BackBar); exercise 3-dots menu is a sheet (dims like the other buttons); pinned note bar removed; (i) is a small dark italic i; overview is a full page with Continue and Cancel; how-to sheet follows Everfit (chevron, centred title, note, Instructions, Primary focus); sidebar is compact, centred, with a beta tag.
- Checked: CI build green (two runs failed only on the Maven rate limit and were superseded). Everfit's info popup viewed through Phone Link. Throwaway workout started on the OLD Fit build to test back flow, then discarded; nothing logged.
- Not checked on device: all of the new changes above (the phone had not been updated yet). Rest card, pill, notification text and the swipe test are still unchecked.
- 17 Dec, on device via Phone Link (new build): checked overview page (hero, Continue, Cancel, timeline), back from exercise to section to overview, small (i), no pinned bar, History / Comments / Swap / 3-dots all open as sheets over a dimmed screen, how-to popup layout, rest card and small pill, Mark all auto-advance, finish slider, end card title fold. Not checked: notification text (Phone Link does not mirror it), swipe across the buttons (left for Mahesh), HQ tablet sidebar.
- Delete workout is on the summary page (confirmed sheet, day goes back to planned). CI green. Not tested on the device yet.

## 17 Dec (later): top bar on tablets
- 840 dp and wider: GlassTopBar (shared GlassNav.kt) replaces the sidebar, hidden during a running workout. Fit's buttons: Search foods, Quick add (the same menu as the pill's +), Day or night, Settings. Fit has no notifications source, so no bell. Content below the bar consumes the status bar inset.
- Checked: CI. Not checked: on a tablet.

## 17 Dec morning
- Danger sheets: "This can't be undone." now sits in the message, in red, above the button (it was under it). The delete-workout message no longer repeats it.
- In a workout, the top shows the section name only on exercise pages; the section's start and end pages already name it.
- End card: a soft page-colour fade under the folded title, like the tab pages.
- First step medal: its own coin art (assets/medals/firstStep.webp and _off), made from the First record coin with a flag, instead of the flat fallback.
- Exercise photos: wrong matches removed or fixed (band hip abduction showed adduction, stair jump showed star jump, machine assisted pull-up and machine lateral raise showed other kit, dumbbell Romanian deadlift showed the barbell one, now the stiff-legged dumbbell deadlift). tools/build_exercise_images.py has a NEVER list so a rebuild keeps them out. Drawings: air bike now shows a bicycle crunch (was an assault bike), one leg squat a pistol squat; dumbbell clean, power clean and the kneeling swing lost drawings of a different movement. About 100 drawings still show the same movement with other kit (a band row drawn with a barbell); left as they are.
- Checked: CI. Not checked: on the phone.

## 17 Dec: one picture type for every exercise
- Every exercise now uses the same picture everywhere: the moving line drawing (Workout Guide / Everkinetic, one style), or, where there is no drawing, the body figure with its main muscle in the accent colour and helpers lighter. This covers the workout hero (the drawing moves through the rep, with the (i)), list thumbnails, the how-to sheet and the library. Photos (free-exercise-db) are no longer shown; ExerciseMedia and exercise_images.tsv stay in the repo, unused.
- Main muscle for pictures drawn from a name alone comes from exercises.tsv (MuscleCatalog.primary).
- Drawings must show the exercise's own kit: 102 matches that showed other kit (a band row drawn with a barbell, a kettlebell shrug with dumbbells) were dropped and now get the muscle figure. Straight bar and EZ bar count as the same; Mahesh's own exercises (the hand list) keep theirs. tools/exercise_art/build.py applies the same rule (kit_ok). 801 names map to 325 drawings.
- Checked: CI. Not checked: on the phone.

## 17 Dec: drawings even out
- Every drawing was rendered and measured pose by pose. In 37 drawings the middle of three poses was a bold duplicate of another pose (a preview frame in the source), which made the figure pulse heavy and light as it animated: removed, so those animate between their two real poses. In 26 drawings a pose drawn much fainter than the others was thickened to match (outline offset). 18 others the measure flagged were checked by eye and left as drawn. Script: tools/exercise_art/normalise.py; licence note updated (CC BY-SA allows changes, which must be stated).
- All poses parse; the animation timing is the same per pose for every drawing (two or three poses).
- Not every exercise has a drawing: 801 do; the rest show the muscle figure (still, not animated).
- Checked: renders of every changed drawing before and after, CI. Not checked: on the phone.

## 17 Dec: more drawings, and the four stretches
- 54 drawings added from Everkinetic (the artists Workout Guide builds on, same style, CC BY-SA), matched by name and kit to 69 exercises that had none (tools/exercise_art/everkinetic.py). 874 names now have a drawing.
- Mahesh's four stretches now have their own drawings (tools/exercise_art/stretches.py): overhead and upward stretch (standing to arms overhead, the same drawing, they are almost the same stretch), shoulder stretch (arm across the body, band erased from Everkinetic's Crossover with Bands) and triceps stretch (hands behind the head, dumbbell erased from Everkinetic's Standing Triceps Extension). Shoulder and triceps alternate sides. Every exercise in his plan now has a moving drawing.
- The rest of the library (about 4,750) still shows the muscle figure: there is no matching art for them.
- Checked: renders of every new drawing, all paths parse, CI. Not checked: on the phone.

## 18 Dec, evening: top bar and Settings layout
- Top bar (both apps): name is larger, beta tag removed, the highlight in the tab pill and sub-page pill now slides on a spring. HQ: Home tab is back in the pill and there is a Refresh button beside notifications. Fit already had Today in its pill and has no refresh button.
- HQ Settings at 840 dp and wider: back arrow beside the title, menu on the left in the desktop's order (Profile; Home, Plans; Notifications, Appearance; Data and connections, About), cards in two columns for Appearance and Profile. Phones keep the list.
- Checked: CI build green on both. Not checked: any of it on a device or tablet; the slide animation on a real screen.


- Fit Settings at 840 dp and wider now has the same menu, back arrow and two-column cards as HQ, in the same order, with Fit's own pages (Workout, Targets, Scale, Health Connect, Backup, Training report, HQ connection) kept in the menu. Those open their own screens rather than in the right-hand pane. CI green. Not checked on a device.
- Still to port to Fit: Sections and menu, Trash, Account and sync, Text size, Task or Note quick add, profile menu.

## 18 Dec late: Settings in Pebble's proportions (checked and not checked)
- Cards: 28 corner radius, 22 padding, 16 gaps, 20 bold titles, 15 row labels, menu 330 wide, page title 40. Pages with two cards or fewer use one column, others two equal columns.
- HQ and desktop: Quiet hours and Morning summary added to Notifications. Saved only, nothing sends yet.
- Fit: Account and sync (Drive sign-in) and Sections and menu (open on a tab) added. Hiding tabs in Fit is not built.
- Checked: desktop at 1920 wide in a browser with mock data, CI build green. Not checked: any phone or tablet.

## 18 Dec night: Settings in Pebble's structure, Home hero
- Profile now holds How to address you, Time zone, Language, First day of the week, Time format, Date format, Units, Currency and Birthday (moved out of Appearance and Data). HQ and desktop only. Fit has no region settings of its own, so none were added.
- Appearance is Theme and Colour scheme only.
- Data (was Data and connections) holds Export, Trash, Storage, Refresh and Notion. The separate Trash page is gone.
- Sections and menu: Groups and pages, Start page, Bottom bar on phone (a read-only list; the bar is not configurable).
- About: Woozy HQ (version, links), What's new, Sources (one line each), Tools.
- Home: on tablet and desktop the greeting is one wide card with the date and three counts (tasks open, steps, habits). Fit has no greeting, so nothing changed there.
- Checked: desktop in Playwright at 1920 px with mock data, CI green for HQ. Not checked: any real phone or tablet. Address and Language are saved only; nothing reads them yet. Fit: What's new card only, CI result in the next entry.

## 19 Dec early: controls match Pebble, one Home card
- Control types now follow Pebble (read from its page): long lists are drop-downs (time zone, language, currency, date format, start page, quiet hours and send times, refresh interval); two to four short choices stay segmented; effects are a Reduce motion switch.
- Birthday sits in the Profile card. Short notes under settings were removed.
- Home on tablet and desktop: one big card with the greeting (or the day name and Back to today when another day is picked), date, the ring and its parts. Picking a day or changing week updates it. Phones keep the header greeting.
- Fit: Reduce motion switch and a Start page drop-down only; it has none of the region settings.
- Checked: desktop in Playwright at 1920 px, HQ CI green. Not checked: any phone or tablet, the drop-down scrolling with 400+ time zones on a real device.

## 19 Dec early: sub pill animation, Home cards like Pebble
- Desktop: the page pill under the tabs was rebuilt on every click, so its highlight never slid. It now keeps its buttons and only moves the highlight (checked in Playwright: the highlight travels over about 400 ms). HQ and Fit: the page pill fades to the new tab's pages, and the capsule slides when a page inside a tab is picked (GlassNav.kt, same change in both). Not checked on a device.
- Home on tablet and desktop: one big card (greeting, ring in the middle, big percentage and parts on the right, 320 dp tall), the week strip with a round arrow each side and tall tiles ("Sat · today"), and one card of four areas with a title, a value, a bar, one line of text and "Open". Phones keep their layout. Fit has no Home, so nothing to change there.
- Checked: desktop in Playwright at 1920 px, HQ CI green. Not checked: layout on a real tablet or phone. The bars for Life, Career and Create stay empty because there is no done count for tasks yet.
