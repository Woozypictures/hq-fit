# Screen and flow inventory: Woozy Fit and GymMane

Built 11 Dec 2026. This is the list of everything to audit. Nothing has been audited yet.

**What it covers**
- **Woozy Fit:** `app/src/main/java/uk/woozy/fit/ui`, `core/designsystem` and the rest-timer notification. Every NavHost route in `HqFitRoot.kt`, plus every sheet, dialog, menu and state inside them.
- **GymMane:** `InlitX/GymMane` `lib/` (`app/app_shell.dart`, `screens/`, `widgets/`). English labels come from `l10n/app_en.arb`.
- **Left out:** HQ and the desktop have no workout flows, so they are not here. Fit's food diary and body pages, and GymMane's nutrition, recovery, routes and social extras, are listed once in the appendix so nothing is lost.

**How it was built**
- Routes and composables were read from the code.
- Labels were pulled by script from every button, menu item, dialog, field, content description and click label.
- The script output was then checked by hand against the screens.

**How each item reads:** `[ ]` an item still to check. **App › Screen** is a page. Indented lines are its controls and states. *(sheet)*, *(dialog)*, *(menu)* and *(toast)* mark overlays.

## Fix tally (do these at the end)

**Status 16 Dec 2026:** every item below is built (FIXES.md rounds 1 to 6). Only CI and code reading have checked them; none has been tried on the phone.

Ranked by value for effort. F = flow, R = row. Bugs first.

**Bugs**
1. F6 R3: New exercise screen can't be reached (onNewExercise / onNewWorkout never used). Add buttons in the library header and the picker.
2. F3 R11, F7 R5: plurals ("1 exercises", "1 sets").
3. F3 R5: preview date in US order ("FRIDAY, DEC 11").
4. F3 R6, R11: "Start Workout", "Start Section" to sentence case.
5. F5 R5: rest notification after the last set says "Next: Finish when ready".
6. F2 R44, R51: fixed 11 Dec (recap unit, days trained).

7a. F7 R8: Back from a past workout goes Home, not History.
7b. F7 R9: Timeline shows 12-hour times.
7c. F3 R17: empty "New workout" templates in pickers.
7d. F4 R18, R19: keypad: outside tap goes through, Back asks to leave.
7e. F5 R14: Keep going jumps to the Cool down page.
7f. F5 R16: check rest after keypad Done.

**Quick wins (small code, clear gain)**
7. F4 R3: Remove exercise in the ⋮ menu, with Undo.
8. F4 R4: Move up / Move down in the ⋮ menu.
9. F3 R9: preview rows open the how-to sheet.
10. F3 R7: "Moved to …" toast with Undo after moving a day.
11. F6 R7: "Clear filters" under "Nothing matches."
12. F6 R2: library chip menus use GlassDropdownMenu.
13. F3 R14: Log-a-workout sheet uses the shared sheet style.
14. F3 R12, F5 R2: haptic ticks on countdown numbers and on swipe-to-skip.
15. F2 R14: energy rings with nothing eaten show the same number twice.
16. F2 R12: Drink your water task scrolls Diary to the water card.
17. F1 R7, R8: recovery key confirm field: Done runs Confirm, imePadding, warning colour on mismatch.
18. F1 R6: Copy and Save under the recovery key.
19. F6 R4: New exercise form: area and equipment chips, go back after Save.
20. F6 R6: History link in the how-to sheet.

20a. F5 R13: swap sheet thumbnails and tidy labels.
20b. F3 R15: missed workout banner opens the missed workout.
20c. F8 R9: one search field style.
20d. F4 R16: one-line explanations in the set type menu.
20e. F4 R17, R20, R22: keypad scrolls the next set into view, ghost reps, toast clear of the card.
20f. F4 R21: Add warm-up after a done working set.
20g. F5 R15: red Discard button.

**Medium**
21. F4 R1: Pause workout.
22. F4 R2: "Still going? End at …" card.
23. F4 R5: live trophy on a record set.
24. F5 R1: draining fill behind the rest row.
25. F3 R13: in-workout deload note with "Train as usual".
26. F7 R2: medal celebration sheet at Finish.
27. F2 R18: in-app steps sheet instead of jumping to Samsung Health.
28. F2 R5, R7: past day sheet (trained not logged / rest / ill / away).
29. F2 R8: weekly goal on Home.
30. F3 R1, R2: start sheet when nothing is planned, and Empty workout.
31. F1 R22: open straight into a running workout at launch.
32. F1 R19, R21: notifications-blocked warning; battery prompt moved to the end screen.
33. F2 R32: inline set count on Edit workout rows.
34. F6 R5: edit and delete your own exercises.
35. F7 R3: Copy workout as text.
36. F8 R6: one action button on the main empty states.

36a. F4 R15: "This workout" list sheet to jump between exercises.
36b. F3 R16: Edit workout rows in m:ss and steppers instead of text fields.
36c. F6 R10: exercises you use and common lifts first.
36d. F7 R10: exercises and sets on the past workout view.

**Larger (later)**
37. F1 R12: first-run profile step. 38. F1 R17: Reduce effects setting. 39. F1 R18: My equipment list. 40. F1 R26: First step medal.


## Contents

- [Fix tally](#fix-tally-do-these-at-the-end)

- [Flow 1: Onboarding and app launch [COMPLETED, except 4 Fit rows code only]](#flow-1-onboarding-and-app-launch-completed-except-4-fit-rows-code-only)
- [Flow 2: Home, dashboard and routine discovery [PARTIAL]](#flow-2-home-dashboard-and-routine-discovery-partial)
- [Flow 3: Starting and configuring a workout [LIVE + CODE]](#flow-3-starting-and-configuring-a-workout-live--code)
- [Flow 4: Active set logging [LIVE + CODE]](#flow-4-active-set-logging-live--code)
- [Flow 5: Rest timer, supersets and mid-workout edits [LIVE + CODE]](#flow-5-rest-timer-supersets-and-mid-workout-edits-live--code)
- [Flow 6: Exercise library, search, filters and muscle map [LIVE + CODE]](#flow-6-exercise-library-search-filters-and-muscle-map-live--code)
- [Flow 7: Workout completion, history, PRs and analytics [LIVE + CODE]](#flow-7-workout-completion-history-prs-and-analytics-live--code)
- [Flow 8: Settings, units, offline, error and empty states [LIVE + CODE]](#flow-8-settings-units-offline-error-and-empty-states-live--code)
- [Appendix A: Fit-only areas outside the eight flows](#appendix-a-fit-only-areas-outside-the-eight-flows)
- [Appendix B: GymMane-only areas outside the eight flows](#appendix-b-gymmane-only-areas-outside-the-eight-flows)
- [Appendix C: Shared navigation chrome](#appendix-c-shared-navigation-chrome)

---

## Flow 1: Onboarding and app launch [COMPLETED, except 4 Fit rows code only]

### Woozy Fit

- [ ] **Fit › Splash / cold start** (name screen, fades into the app)
- [ ] **Fit › First run: Protect your data** (`GateScreens.FirstRunScreen`)
  - [ ] Recovery key shown (Your recovery key)
  - [ ] Field: Type it back to confirm
  - [ ] Error: That does not match. Check it against the key above.
  - [ ] Button: Create recovery key / Confirm and continue
- [ ] **Fit › Unlock / recovery** (`GateScreens.RecoveryScreen`)
  - [ ] Field: Recovery key
  - [ ] Button: Unlock
  - [ ] Error: That key does not open this data.
- [ ] **Fit › Permission prompts at launch**
  - [ ] Notifications (asked on the first rest timer, Android 13+)
  - [ ] Health Connect (from the Health page)
  - [ ] Camera (from Scan)
  - [ ] Bluetooth (from Scale)
- [ ] **Fit › Battery prompt** *(dialog, first workout)*: Keep the rest timer on time / Allow / Not now
- [ ] **Fit › Resume on launch:** a running workout shows a Back to workout bar above the pill
- [ ] **Fit › Predictive back from the first screen** (system back to launcher)

### GymMane

- [ ] **GM › Onboarding** (`onboarding_screen.dart`)
  - [ ] Top bar: Skip
  - [ ] Bottom bar: GET STARTED, NEXT, LATER, STEP n OF n
  - [ ] Welcome page: offline, free, your data, export to CSV
  - [ ] Name step: Your name field, "Hi, …" preview
  - [ ] Photo step: Add a photo / Change photo *(photo source sheet: Take a photo, Choose from gallery, Remove photo)*
  - [ ] Body step:
    - [ ] Sex (Male / Female)
    - [ ] Age, height, weight
  - [ ] Goal step: How often do you train? (sessions a week)
  - [ ] Units step: Kilos or pounds?
  - [ ] Speed step: Make it run smooth
    - [ ] Blur effects toggle
    - [ ] Animations toggle
  - [ ] Place step: Where do you train?
    - [ ] Places list with exercise counts
    - [ ] What do you have there? (equipment)
- [ ] **GM › Launch prompts** (`app_shell.dart`)
  - [ ] Saver mode offer: Your phone is short on memory / Keep it / Turn on Saver
  - [ ] Remote changes: "Updated with changes from another device" *(toast)*
  - [ ] Incoming plan or quick add (opens plan import sheet / quick add)
- [ ] **GM › Resume**
  - [ ] Resume workout pill
  - [ ] PAUSED state
  - [ ] Keep training / START WORKOUT

### Flow 1 audit results (11 Dec 2026) [COMPLETED for GymMane live; Fit gate screens and resume bar code only]

**How each row was checked**
- **Live:** tapped on the phone through Phone Link, with GymMane and Woozy Fit opened one after the other.
- **Code:** read from the source, because the screen can't be reached on the phone without wiping data or starting a workout.
- GymMane's data was cleared three times, with your permission, so every onboarding control could be tapped live. A test session was started in it and discarded. Fit was not cleared and no Fit workout was started, so Fit's recovery key screens and resume bar are checked from the code only.

| # | Element / Action | GymMane behaviour | My app behaviour | Verdict | Lightweight fix | Checked |
|---|---|---|---|---|---|---|
| 1 | Cold or warm launch | Reopened from the closed state: Home on the first visible frame, no splash of its own. | Reopened: one black frame (may be Phone Link), then Home in about 2 s. While the database opens, LoadingScreen shows "Woozy Fit" in grey text. | Parity | None needed. Optional: show the app icon instead of grey text while loading. | Live, Code |
| 2 | Back on Home | Back closes the app at once (no "press again"). | The same. | Parity | None. | Live |
| 3 | Back from another tab | From Profile, back returns to Home. | From Profile, back returns to Home. | Parity | None. | Live |
| 4 | First screen | Live: welcome page with the GymMane runner, three points (free, offline, your data), NEXT, and seven progress segments with Skip. | "Protect your data" with a paragraph on encryption. No welcome. | Friction Gap (low) | One line above the key: "Everything stays on this phone." No extra page. | GM live, Fit code |
| 5 | Create recovery key | No equivalent (GymMane's data is not encrypted). | One button, "Creating…" while busy, then the key is shown once. | Better in Mine | None. | Code |
| 6 | Recovery key shown | n/a | The key is plain text with "Write it down or save it in a password manager". No Copy or Save button, so it must be typed by hand. | Friction Gap | Add Copy (to clipboard) and Save (share sheet to a password manager) under the key. | Code |
| 7 | "Type it back to confirm" field | Live: on the name step the keyboard covers both the field and NEXT, so you type blind. The keyboard's Done moves on to the next step. | Caps keyboard, single line, no Done action. The page has no keyboard padding, so the keyboard can cover "Confirm and continue". Paste works. | Friction Gap | Done on the keyboard runs Confirm; add `imePadding()` to GateFrame. | GM live, Fit code |
| 8 | Mismatch error | n/a | Red field outline, but the message is in muted grey: "That does not match…". | Friction Gap | Show the message in the warning colour. | Code |
| 9 | Confirm and continue | Last step: GET STARTED. | Compares the keys (spaces and case ignored), saves, opens Home. | Parity | None. | Code |
| 10 | Skip | Live: Skip at the top right goes straight to Home in one tap, keeping the defaults. | No skip; the key is required. | Better in Mine | None (a skipped key means data lost on a new phone). | GM live, Fit code |
| 11 | Step progress, Back, Next | Live: segmented bar, "STEP n OF 6". The round back button returns one step. System back on a step closes the app, and reopening starts again at the welcome page. | Single page, nothing to step through. | Parity | None. | GM live, Fit code |
| 12 | Name step | Live: Your name field; the "Hi, …" preview and avatar letter update as you type; Done goes to the photo step. An empty name is allowed. | No step. The name has a default in ProfilePrefs and is changed in Settings › Edit profile. | Friction Gap | After the key, open the existing Edit profile page once (name, picture, sex, age, height, activity), with a Later button. | GM live, Fit code |
| 13 | Photo step | Live: Add a photo opens a sheet (Take a photo, Choose from gallery; Remove only once a photo is set). Tap outside to close. The main button reads Later. | Only in Edit profile › Change picture. | Friction Gap | Covered by fix 12. | GM live, Fit code |
| 14 | Body step (sex, age, height, weight) | Live: Sex is a Male/Female toggle; the body picture switches. Age 28, height 175 cm and weight 75 kg are pre-filled. Each opens a ruler sheet with a keypad icon. Typing a value takes three taps (type, Set in the dialog, Set on the ruler). | In Edit profile; weight from the scale or Scale and weight. Tools and targets fall back to defaults until then. | Friction Gap | Covered by fix 12. | GM live, Fit code |
| 15 | Goal step (sessions a week) | Live: seven round chips; the ring and number update at once (default 4). | No question; the week comes from the programme's planned days. | Parity | None. | GM live, Fit code |
| 16 | Units step (kg or lb) | Live: two cards, kg ticked by default. The preview flips between 100 kg and 225 lb. | kg only. | Parity | None for you (kg); add lb only if it is ever needed. | GM live, Fit code |
| 17 | Speed step and Saver offer | Live: not shown on your S25 Ultra (the phone was fast enough). Code: frame times are measured during onboarding and Saver is offered if over a quarter of frames are slow; asked again at launch when memory is short. | No performance setting. The moving topo and glass always run (the cause of the lag you saw, since moved off the main thread). | Friction Gap | Add "Reduce effects" in Appearance: topo still, glass solid, no page zoom. It also follows the system "Remove animations". | GM live, Fit code |
| 18 | Place step (where you train, equipment) | Live: Gym, Home and Outdoors with exercise counts (466 / 269 / 168). Choosing Gym shows kit chips (Dumbbell, Barbell, Machine, Cable, Band, Kettlebell, Rings, Weighted), all on. Turning one off updates the count live (Rings off: 452). Then Get started. | None. Swap suggestions rank by the exercise's own equipment, not your gym's. | Friction Gap | One "My equipment" chip list in Workout settings, used to rank swaps. | GM live, Fit code |
| 19 | Notifications permission | Asked by the system; if off, Settings shows "Notifications are off. The rest alarm won't go off with the screen locked" with TURN ON. | Asked on the first rest timer (in context). If denied, nothing in the app says the rest alarm will not fire. | Friction Gap | Same one-line warning with Turn on, on the rest pill and in Workout settings, when notifications are blocked. | Code |
| 20 | Health Connect, camera and Bluetooth permissions | Asked where needed (health picker, photo, NFC). | Asked where needed: Health › Grant access, Scan › Allow camera, Scale › Find scale. | Parity | None. | Code |
| 21 | Battery optimisation prompt | Not asked. | Asked once, as a sheet, when the first workout opens ("Keep the rest timer on time" / Allow / Not now). | Friction Gap | Ask on the first workout's end screen, or in Workout settings, not at the start of a workout. | Code |
| 22 | Resume a running workout from launch | Live: the down-chevron leaves the session and pauses it. Home shows a pill above the bar (PAUSED, exercise name, clock, play). Closing and reopening the app opens straight into the paused session, not Home. | A glass bar above the pill: IN PROGRESS (or LOGGING), name, clock, play button; tap returns to the workout. No paused state (Fit has no pause). | Friction Gap | If a workout is running when the app opens, go straight to it (skip Home), as GymMane does. Pause is a Flow 4 item. | GM live, Fit code |
| 23 | Remote changes toast | "Updated with changes from another device" (server sync). | Single device, no sync toast. | Parity | None. | Code |
| 24 | Incoming shared plan or quick add | Opens the plan import or quick add sheet from a share. | No share target; plans come from HQ through the Fit inbox. | Parity | None. | Code |
| 25 | Back on a workout with nothing ticked | Live: system back opens "Discard workout? Your sets from this session will be lost" with Keep training / Discard. | Back opens "Leave the workout? It keeps running" with Leave / Stay. Discarding is at the foot of the page. | Parity | None (Flow 5 covers discarding). | GM live, Fit code |
| 26 | First-run reward | Live: straight after onboarding, tapping Start workout first shows a "First step" medal celebration (3D medal, Awesome!, Save image). | No first-run moment. | Friction Gap (low) | Optional: award a "First step" medal when the recovery key is confirmed, using the medal sheet you already have. | GM live, Fit code |

**What is still code only, and why**
- **Fit rows 5 to 10:** the recovery key screens only show on a fresh install, and Fit's data must not be cleared.
- **Fit row 22:** needs a running Fit workout; your rules say never start one to test.
- **Fit row 21:** needs a first-ever workout.

A spare phone with a fresh Fit install would let these be tapped too.

**Top fixes from Flow 1, smallest first:** 8, 7, 6, 19, 21, 22, 17, 12, 18, 26.

---

## Flow 2: Home, dashboard and routine discovery [PARTIAL]

### Woozy Fit

- [ ] **Fit › Home** (`TodayScreen`)
  - [ ] Header: TODAY over the date
  - [ ] Streak pill (flame and weeks; opens the training calendar)
  - [ ] Problem banner (when Health or HQ sync fails)
  - [ ] Focus card
    - [ ] TODAY'S FOCUS label
    - [ ] Workout name
    - [ ] Caption ("Moved from …", rest day lines)
    - [ ] View workout / Start / Resume button
    - [ ] Tap the card
  - [ ] Week card
    - [ ] Seven days: done tick, planned, today marker
    - [ ] Tap a day: opens its preview or the training calendar
    - [ ] Tap the card: training calendar
  - [ ] Tasks card
    - [ ] Log your meals (partial ring, %)
    - [ ] Drink your water
    - [ ] Weigh in
    - [ ] "1 of 3 done"
    - [ ] Tap a row
  - [ ] Energy card
    - [ ] Consumed / Remaining switch (drag or tap)
    - [ ] Three rings
    - [ ] Protein, Net carbs and Fat bars
    - [ ] Empty line: Nothing logged yet. Tap + to add …
    - [ ] Flat-scheme variant: Calories hero (tap the number to flip) and macro columns
  - [ ] Water card
    - [ ] Figure and target
    - [ ] Segments bar
    - [ ] Minus (Remove a glass)
    - [ ] + 250 ml
    - [ ] Flash border on add
  - [ ] Steps card
    - [ ] Figure and target
    - [ ] Segments bar
    - [ ] Sync status pill ("Just now", syncing, failed; tap to sync)
    - [ ] Tap opens Health
  - [ ] Sunday check-in card (on Sundays)
  - [ ] Pull to refresh
  - [ ] Card order (Settings › Home, or long-press to drag; Fit › Rearrange cards route)
  - [ ] Top bar on scroll (date)
  - [ ] Tap the Home tab again: scroll to top
- [ ] **Fit › Train tab** (`TrainScreens`, a ProgressScreen page "train")
  - [ ] Header
  - [ ] Focus card (Start Workout / Resume workout / Train again / View workout)
  - [ ] Shortcuts: Programmes, Exercises, Records, History, Tools, Journal
  - [ ] Training cards: training last 8 weeks, muscles, sleep and energy (readiness)
- [ ] **Fit › Training calendar** (`EverfitScreens.TrainingScreen`)
  - [ ] Previous week / Next week arrows
  - [ ] Back to this week
  - [ ] Day rows: workouts, Completed, Missed, "Moved from …"
  - [ ] TODAY marker
  - [ ] Empty: No workouts yet this week.
  - [ ] Rearrange link
- [ ] **Fit › Rearrange week** (`RearrangeScreen`)
  - [ ] Drag a workout to another day
  - [ ] Move to the day before / after (accessibility)
- [ ] **Fit › Programmes** (`ProgrammesScreen`)
  - [ ] Ready-made plans
  - [ ] Weeks to plan (field per programme)
  - [ ] Apply from today
  - [ ] Edit exercises
  - [ ] Add
  - [ ] New workout ("Build your own, then pick its days here")
  - [ ] Nothing changed yet.
  - [ ] Plan sheet *(sheet)*
- [ ] **Fit › Edit workout** (`EditorScreens.TemplateEditorScreen`)
  - [ ] Name, Note
  - [ ] Add exercise
  - [ ] Per exercise:
    - [ ] Move up / Move down
    - [ ] Remove exercise
    - [ ] Superset with the one above / Remove from superset
  - [ ] Put on the calendar *(sheet: Add to the calendar on …)*
  - [ ] Save
- [ ] **Fit › Profile tab** (`ProfileScreen`)
  - [ ] Banner, Edit profile pill, settings cog
  - [ ] Avatar (tap: recap)
  - [ ] Stat chips: workouts, hours, tonnes lifted
  - [ ] Medals card: carousel, See all, "16 / 19"
  - [ ] Weight card
    - [ ] Ring, goal
    - [ ] Since / 30 days / 7 days
    - [ ] Scale and weight button
  - [ ] Consistency (12 weeks / 12 months)
  - [ ] Body card: Measurements, Progress photos
  - [ ] Hero top bar on scroll
- [ ] **Fit › Recap** *(dialog)*
  - [ ] Reveal from the avatar
  - [ ] "Hi, name"
  - [ ] Month workouts, hours, kg
  - [ ] Close
  - [ ] Empty: No workouts in … yet.
- [ ] **Fit › Medals** (`MedalsScreen`)
  - [ ] Summary card
  - [ ] Earned and locked tiles
  - [ ] Tap a medal: medal sheet
- [ ] **Fit › Medal sheet** *(sheet)*
  - [ ] 3D medal: drag to turn and tip, flick, tap to flip
  - [ ] Name, line
  - [ ] Progress bar, Earned / progress text

### GymMane

- [ ] **GM › Home** (`home_screen.dart`)
  - [ ] Top bar: TODAY, water / protein / calories line
  - [ ] Hero
    - [ ] ROTATION / WEEKLY PLAN / TODAY'S ROUTINE / TODAY'S FOCUS
    - [ ] Rest day, Next: …, n of n in the rotation
    - [ ] Done for today · nice work
    - [ ] Pick your muscles and log your first session
    - [ ] Train anyway / Train again
    - [ ] START WORKOUT
    - [ ] More options (start sheet)
  - [ ] Week days: tap for the day sheet, long-press for the day-off sheet
  - [ ] Week stats: VOLUME, Sets, PRs, n/n days (weekly goal sheet)
  - [ ] Photo nudge: Photo due: grab it today
  - [ ] Weekly goal card: sessions logged, sessions a week, DONE (weekly goal sheet)
  - [ ] Blocks
    - [ ] Recovery, Routes (Beta)
    - [ ] THIS WEEK, ROUTINES, ACTIVITY, RECOMMENDED
    - [ ] TOOLS (10 calculators), JOURNAL (notes), Nutrition
  - [ ] Last workouts: History
  - [ ] Headings: See all
- [ ] **GM › Day sheet** *(sheet, from a week day)*: that day's sessions; rest day; LOG A WORKOUT
- [ ] **GM › Day off sheet** *(sheet)*
- [ ] **GM › Weekly goal sheet** *(sheet)*
- [ ] **GM › Routines** (`routines_screen.dart`)
  - [ ] Header
    - [ ] ROUTINES
    - [ ] Import routines (plan import sheet)
    - [ ] Share my week
  - [ ] Mode: Fixed week / Rotation
  - [ ] Weekly plan days: tap a day to pick routines
  - [ ] Rotation card
    - [ ] Add routines
    - [ ] Add a rest day
    - [ ] Skip to the next one
    - [ ] Start a new round
    - [ ] n of n done this round
  - [ ] Rotation row menu *(menu)*
    - [ ] Make it the next one
    - [ ] START WORKOUT
    - [ ] Edit
    - [ ] Add again
    - [ ] Remove from rotation
  - [ ] Rotation rest-day menu *(menu)*
    - [ ] Skip this rest day
    - [ ] Make it the next one
    - [ ] Remove from rotation
  - [ ] Plans row
    - [ ] New plan *(sheet: Save this week, Start an empty week)*
    - [ ] Plan menu: Rename, Delete plan
  - [ ] Your routines list
    - [ ] Groups
    - [ ] Archived
    - [ ] Empty: No routines yet…
  - [ ] Group menu *(menu)*
    - [ ] Move group up / down
    - [ ] Reorder routines
    - [ ] Rename group
    - [ ] Remove group, keep routines
    - [ ] Delete group and routines (confirm)
  - [ ] Routine menu *(menu)*
    - [ ] START WORKOUT
    - [ ] Move to another day (Just this once; Workout moved / Undo toast)
    - [ ] Edit
    - [ ] Share routine
    - [ ] Export as PDF
    - [ ] Duplicate routine
    - [ ] Reorder routines
    - [ ] Archive / Restore (Routine archived toast)
    - [ ] Delete (confirm)
  - [ ] NEW ROUTINE
  - [ ] Ready-made plans *(sheet; routines added toast)*
  - [ ] Routine with AI
  - [ ] Share menu: Share my week, Plan as PDF, Share routine
- [ ] **GM › Routine editor** (`routine_edit_screen.dart`)
  - [ ] Header
    - [ ] Routine name
    - [ ] Share routine, Duplicate routine
    - [ ] SCHEDULE
    - [ ] Group picker *(sheet: No group, New group dialog)*
  - [ ] Add exercises
    - [ ] Search bar
    - [ ] Filter chips: Filters, Favourites, In your routines, No kit, Created by you
    - [ ] No exercises found: Clear filters / NEW EXERCISE / Not here? Create "…"
  - [ ] Chosen exercise row
    - [ ] Reorder handle
    - [ ] Plan sets
    - [ ] Superset / Jump set badges
    - [ ] Chain with the next one / Unchain from the next one
    - [ ] Make it a jump set
    - [ ] Progression
    - [ ] Remove from routine (Undo toast)
  - [ ] Plan sets sheet *(sheet)*
    - [ ] Header columns: #, SET TYPE, REPS (long press for a range, "Reps up to", "Remove range"), WEIGHT, TIME, DISTANCE
    - [ ] Auto
    - [ ] + ADD SET, WARM-UP
    - [ ] Routine note
    - [ ] Clear plan, DONE
  - [ ] Rows inside the plan sheet
    - [ ] Each side (sides row)
    - [ ] Weight progression, Add again
    - [ ] Backups (pick up to n alternatives)
    - [ ] Progression ladder (ladder sheet)
    - [ ] Rest in this routine (ruler; Same as the exercise; Off)
  - [ ] SAVE, START WORKOUT
  - [ ] Delete this routine? *(sheet)*
  - [ ] Body Map (small map of muscles covered)
- [ ] **GM › Profile** (`profile_screen.dart`)
  - [ ] Banner and avatar, Edit profile pill *(profile sheet)*
  - [ ] Pills: Workouts, Level
  - [ ] Year strip: Workouts, Lifted, months, Best month
  - [ ] Photo fan: Add a photo / Your photos
  - [ ] Sections: Medals, Photos, Gym pass, History, See all
  - [ ] Pull-down "traveller": Keep pulling to see your … / Let go (opens recap)
- [ ] **GM › Recap** (`recap_screen.dart`)
  - [ ] Hello page
    - [ ] Hi, name / Shall we see what you did in …?
    - [ ] Let's go / Close
    - [ ] Empty: No workouts in … yet.
  - [ ] Pages
    - [ ] This month you trained
    - [ ] Time under the bar
    - [ ] You moved (cars)
    - [ ] Your toughest session
    - [ ] First time this month
    - [ ] Exercise of the month
    - [ ] Muscle of the month
    - [ ] New records
    - [ ] Medals you won
    - [ ] Cardio
    - [ ] You walked
    - [ ] You slept
    - [ ] On your plate
    - [ ] Your moment
  - [ ] Share page: Summary / Calendar / Exercise, Share ("The card could not be built" toast)
  - [ ] Ticker: Workouts, Time, Load, Session, New, Records, Medals, Steps, Sleep, Food
- [ ] **GM › Medals** (`awards_screen.dart`)
  - [ ] Earned, Locked
  - [ ] "Tap the ones you want on your profile"
  - [ ] Choose for your profile
  - [ ] Tap: medal sheet
- [ ] **GM › Medal sheet / spin** (`medal.dart`)
  - [ ] Shader medal
  - [ ] Drag yaw and tilt, flick, tap to flip
  - [ ] Haptic on landing
- [ ] **GM › Achievement unlocked** (`award_celebration.dart`): Awesome!, Save image ("Saved to your gallery")

---

### Flow 2 audit results (11 Dec 2026) [PARTIAL: live checks done for the rows marked Live; the rest are code only]

Checked live through Phone Link unless the last column says Code. Fit data was not changed: water +250 ml was added and removed straight away, the energy switch was put back, nothing was saved. No Fit workout was started. GymMane: one test routine was made, saved and deleted.

| # | Element | GymMane behaviour | My app behaviour | Verdict | Lightweight fix | Checked |
|---|---|---|---|---|---|---|
| 1 | Header (date) | "TODAY" over "Friday, Dec 11", 30 sp ExtraBold | "TODAY" over "Friday 11 Dec" | Parity | None | Live |
| 2 | Streak pill | Flame + count, opens Progress tab | Flame + weeks, opens Training calendar | Better in Mine | None. The calendar is the more useful target | Live |
| 3 | Hero / focus card body | Card is not a tap target; only the button acts | Card body opens the workout preview | Better in Mine | None | Live |
| 4 | Hero button | "Start workout" starts the routine at once; ⋯ More options beside it opens the plan menu | "View workout" opens the preview, Start is on the preview | Parity | None (one extra tap, but safer) | Live (Fit), Code (GymMane start, not pressed) |
| 5 | Week strip, past day | Session day opens day sheet; empty past day opens "I trained, just didn't log it / Illness / Travel / Injury / Rest" | Every day opens the Training calendar (week view) or the preview for planned days | Friction Gap | Long-press a past empty day in Fit: sheet with "Trained, not logged / Rest / Ill / Away" to keep the streak honest | Live |
| 6 | Week strip, today | Tap toggles a check-in | Opens the preview | Parity | None | Live (Fit), Code (GymMane) |
| 7 | Week strip, long-press | Day-off sheet | Nothing | Friction Gap | Same sheet as row 5 | Code (both) |
| 8 | Weekly goal | Ring "0/4 days"; tap opens WEEKLY GOAL sheet (stepper, DONE) | No goal ring on Home; goal is set in Settings › Targets | Friction Gap | Add "x of y" under the week strip that opens the weekly target sheet | Live |
| 9 | This week stats card | Volume / Sets / PRs; card body not tappable | Not on Home (Train has the 8-week chart) | Parity | None | Live |
| 10 | Activity heatmap | Home block; See all opens Progress | On Profile (Consistency), not Home | Parity | None | Live |
| 11 | Tasks rows | Not in GymMane (Progress has a "Fill this in" checklist) | Log meals and Drink water open Diary; Weigh in opens Scale and weight | Better in Mine | None | Live |
| 12 | Tasks rows, Drink your water | n/a | Opens Diary at the top, water card is far down the page | Friction Gap | Scroll Diary to the water card, or add 250 ml straight from the row | Live |
| 13 | Energy switch | Not in GymMane | Consumed / Remaining both work; first ring and label change | Better in Mine | None | Live |
| 14 | Energy rings, nothing eaten | n/a | Remaining 2,297 and Goal 2,297 show the same number | Friction Gap | When nothing is logged, show the goal ring only, or show "0 eaten" in ring 1 | Live |
| 15 | Water card | Nutrition beta only | +250 ml adds 0.3 L, minus removes it, segments update | Better in Mine | None | Live |
| 16 | Water card, 250 ml shows 0.3 L | n/a | One decimal rounds 0.25 to 0.3 | Friction Gap | Show ml under 1 L ("250 ml / 2.0 L") or two decimals | Live |
| 17 | Steps sync pill | Steps sheet | Tap refreshes, toast "Refreshed 17:37", pill reads "Just now" | Parity | None | Live |
| 18 | Steps card body | Steps sheet inside the app | Leaves the app for Samsung Health; Back then lands on the Phone Link "app was closed" page | Friction Gap | Open an in-app steps sheet (day bars, target), with "Open Samsung Health" as a link inside | Live |
| 19 | Pull to refresh | None | PullToRefresh on Home | Better in Mine | None | Code (Phone Link drag did not trigger it) |
| 20 | Top bar on scroll | Date appears in a top bar | Date top bar appears | Parity | None | Live |
| 21 | Re-tap Home tab | Scrolls to top | Scrolls to top | Parity | None | Code (scroll-wheel did not move the page far enough to prove it live) |
| 22 | Card order | Settings › Home blocks | Settings › Home, plus long-press drag | Better in Mine | None | Code (did not long-press to avoid moving cards) |
| 23 | Back from Home | Exits | Exits | Parity | None | Live |
| 24 | Bottom blocks | Recommended exercises carousel (See all → Exercises tab), Routines / Tools / Journal folder tiles, Nutrition beta | Train tab tiles: Programmes, Exercises, Records, History, Tools, Journal | Parity | None | Live |
| 25 | Train focus card | n/a | Button reads "Start workout" but opens the preview (same as View workout) | Friction Gap | Say "View workout" on Train too, so the word matches what happens | Code (not pressed, by rule) |
| 26 | Programmes | Routines screen: Fixed week / Rotation switch, Mon to Sun rows each open "Set Monday" sheet | Programmes: one card per workout with M to S day chips, Edit exercises, "Apply from today" | Parity | None | Live |
| 27 | Routine list empty state | "No routines yet. Create one and add your exercises." | n/a (programmes always shown) | Parity | None | Live |
| 28 | Ready-made plans | Sheet: Full Body, Push Pull Legs, Arnold, Upper Lower, ABCD, ABCDE, StrongLifts 5x5 | None | Friction Gap | Later: 3 to 4 starter templates in Programmes | Live |
| 29 | Import routines / Routine with AI | Paste or choose file; AI page copies a prompt | None | Better in GymMane, out of scope | None for now | Live |
| 30 | New routine editor | Name field focused with keyboard, colour dots, schedule chips, Group, search + filter chips, + adds; first add autosaves and awards "First routine" medal | Edit workout screen (not opened to avoid edits) | Parity | None | Live (GymMane), Code (Fit) |
| 31 | Plan sets sheet | Reps / weight steppers with Auto, Add set, Warm-up, Rest 1:30, Weight progression, Backups, Progression, DONE | Exercise settings on the card | Parity | None | Live (GymMane), Code (Fit) |
| 32 | Set count stepper on row | − / "3 sets" / + inline | Sets added inside the editor | Friction Gap | Inline − / + set count on Edit workout rows | Live (GymMane), Code (Fit) |
| 33 | Routine ⋮ menu | Edit, Start, Share, Export PDF, Duplicate, Archive, Delete; Delete asks to confirm | Not checked live | Unverified | n/a | Live (GymMane) |
| 34 | Exercises (library) | Tab: search, By area / Filters / Favourites, list with star | Train › Exercises: same three chips, list with star | Parity | None | Live |
| 35 | Records | Inside Progress | Personal records list grouped by muscle, best and e1RM | Better in Mine | None | Live |
| 36 | History | Progress tab | Calendar / Timeline switch, workout rows | Parity | None | Live |
| 37 | Tools | Folder tile, 10 calculators | 12 tiles (1RM, RPE, Warm-up, Plates, DOTS, Wilks, Calories, Protein, Water, BMI, Body fat, FFMI) | Better in Mine | None | Live |
| 38 | Journal | Folder tile ("Notes") | Month calendar, "Note on this day" | Parity | None | Live |
| 39 | Training calendar | n/a | Arrows, day cards, View workout, Back returns | Better in Mine | None | Live |
| 40 | Profile header | Banner, avatar, name + tick, handle, stat pills (workouts, h, kg, Level) | Banner, avatar, name, 3 stat cards; Edit profile and cog on banner | Parity | None | Live |
| 41 | Edit profile | Button on banner | Opens Edit profile (name, sex, age, height, activity) | Parity | None | Live |
| 42 | Settings cog | Top-right cog | Opens Settings with search | Parity | None | Live |
| 43 | Recap | Pull the banner down (haptic when armed) | Tap avatar opens "Hi, Mahesh" recap; Close works | Parity | Optional: also allow pull-down | Live (Fit), Code (GymMane pull) |
| 44 | Recap tonnage label | n/a | Shows "15t" with the label "kg" under it | Friction Gap (bug) | Label "lifted", or pass the unit from kgShort | Live + Code (ProfileScreen.kt RecapNum) |
| 45 | Medals strip | Horizontal carousel, See all | 4 medals, See all | Parity | None | Live |
| 46 | Medal sheet | 3D medal, drag to spin, date earned | 3D medal, drag spins, "Earned" bar | Parity | None | Live (tap-to-flip not seen in the frame I captured) |
| 47 | Medals page | Progress bar, Earned / Locked grids | Progress bar, Earned grid | Parity | None | Live |
| 48 | Level pill | No action | n/a | Parity | None | Live |
| 49 | Body / Measurements | Photos card | Photos card + Measurements link opens tracker | Better in Mine | None | Live |
| 50 | Weight card | Not on profile | Ring, goal, change, Scale and weight button works | Better in Mine | None | Live |
| 51 | Consistency 12w / 12m | Heatmap on Home | Switch works; "87 days trained" stays the same in both views | Friction Gap (bug) | Count only the days inside the window being shown | Live + Code (TabScreens.kt) |
| 52 | Profile scroll kept after Back | Kept | Kept | Parity | None | Live |

**Top fixes for Flow 2:** 44, 51, 14, 18, 25, 16, 12, 5/7, 8, 32.

## Flow 3: Starting and configuring a workout [LIVE + CODE]

### Woozy Fit

- [ ] **Fit › Workout preview** (`TrainScreens.WorkoutPreviewScreen`)
  - [ ] Header
    - [ ] Back
    - [ ] Date
    - [ ] Name
    - [ ] "Moved from …"
  - [ ] Move to another day *(sheet: Move to, days)*
  - [ ] Edit workout (opens the editor)
  - [ ] Start Workout / Resume workout / View workout
  - [ ] Equipment chips
  - [ ] Section list: Warm up / Workout / Cool down
    - [ ] Thumbnails
    - [ ] Time or sets × reps · kg
    - [ ] Notes
    - [ ] × count
    - [ ] SUPERSET marker
- [ ] **Fit › Section intro** (inside the workout pager)
  - [ ] Title, n exercises
  - [ ] Start Section
  - [ ] Exercise list (thumb, target, Superset label, x sets)
- [ ] **Fit › Countdown** (setting): GET READY, 3-2-1, exercise name, Tap to start now
- [ ] **Fit › Quick start from the + menu:** Today's workout / Back to workout (pill popup)
- [ ] **Fit › Log a past workout:** History › Calendar › tap an empty day ("Tap an empty day to log a workout you did then", "Make a workout in Programmes first.")
- [ ] **Fit › Hold the Train tab** *(menu)*: Today's workout / Back to workout, Exercises, History

### GymMane

- [ ] **GM › Start sheet** (`start_sheet.dart`) *(sheet)*
  - [ ] Start workout
  - [ ] Log a workout ("No timer, just fill in what you did.")
  - [ ] TODAY'S ROUTINE / PLANNED card
  - [ ] YOUR ROUTINES (exercises, days ago)
  - [ ] Or start from: Pick exercises, Choose a focus
- [ ] **GM › Train builder** (`train_screen.dart`)
  - [ ] Step 1 of 2: CHOOSE YOUR FOCUS
    - [ ] Body map: tap muscles, front and back
    - [ ] CONTINUE
    - [ ] Or start with: Warm-up, Cardio
  - [ ] Step 2 of 2: BUILD YOUR SESSION
    - [ ] All
    - [ ] Suggested for you
    - [ ] More options
    - [ ] "Also works …"
    - [ ] Search any exercise… (create exercise sheet)
  - [ ] Empty states
    - [ ] No exercises match / Create it as your own instead
    - [ ] Nothing for this focus yet
  - [ ] Start bar: PICK AN EXERCISE / START · n EXERCISES
- [ ] **GM › Workout view** (`workout_view_screen.dart`, a planned or past workout)
  - [ ] Header: History, Beta, Edit
  - [ ] Copy as text (Copied toast), Share on a photo
  - [ ] Exercises, sets, VOLUME, TIME
  - [ ] Set rows with PERSONAL RECORD
- [ ] **GM › Start countdown** (`start_countdown.dart`): Get ready / Tap to start now
- [ ] **GM › Manual logging bar:** LOGGING, Start time, Add duration / Duration (ruler)
- [ ] **GM › Deload note:** Deload week / Light session, "Today, half the sets and 10 % less weight", Train as usual, Turn off

---

### Flow 3 audit results (15 Dec 2026) [LIVE where marked, rest CODE]

| # | Element | GymMane behaviour | My app behaviour | Verdict | Lightweight fix | Checked |
|---|---|---|---|---|---|---|
| 1 | Way in | Play button starts today's routine; long-press or no plan opens the Start sheet | + menu "Today's workout" opens the preview; with no workout today it drops you on Train | Friction Gap | With nothing planned, open a small sheet listing your workouts to start | Live |
| 2 | Start sheet: empty / freestyle workout | "Start workout" with nothing planned, then add exercises | Not possible; every workout comes from a programme | Friction Gap | Add "Empty workout" to the + menu: a blank session you add exercises to | Code |
| 3 | Start sheet: Log a workout (no timer) | Yes, start time and duration ruler | History › tap an empty past day › pick a workout | Parity | None | Live (Fit); Code (GM) |
| 4 | Pick exercises / Choose a focus (body map builder) | Two-step builder | None | Better in GymMane, out of scope | None for now | Live (GM) |
| 5 | Preview header date | n/a | "FRIDAY, DEC 11" (US order) | Friction Gap | Use "EEEE d MMM" like the rest of the app | Live |
| 6 | Preview button | "Start workout" | "Start Workout" (title case) | Friction Gap | "Start workout" | Live |
| 7 | Preview: move day | n/a | Sheet of the next 14 days; no confirmation toast | Friction Gap | Toast "Moved to Tue 16 Dec" with Undo | Live (sheet opened, no move made) |
| 8 | Preview: edit | Edit on the workout view | Pencil opens the editor | Parity | None | Live |
| 9 | Preview rows | Rows open the exercise | Rows are not tappable | Friction Gap | Tap a row: how-to sheet (ExerciseDetailSheet) | Live |
| 10 | Equipment chips | n/a | Chips under the hero | Better in Mine | None | Live |
| 11 | Section intro | n/a | "n exercises" and "Start Section" (title case; "1 exercises" possible) | Friction Gap | "Start section"; singular for one | Live |
| 12 | Countdown | Get ready, 3-2-1, Tap to start now | Same | Parity | Add a haptic tick on each number | Live (GM); Code (Fit, would start a workout) |
| 13 | Deload | In-session note "Light session" with Train as usual / Turn off | Applied at start, label on Train only; no way out once started | Friction Gap | Small note at the top of the workout with "Train as usual" | Code |
| 14 | Log-a-workout sheet | Shared sheet style | Raw Material ModalBottomSheet | Friction Gap | Use the shared sheet (grab handle, centred title) | Live |
| 15 | Missed workout banner | n/a | "You missed 1 workout, tap to catch up or move it" opens Train, which shows the next workout, not the missed one | Friction Gap | Open the missed workout's preview with Move ready | Live |
| 16 | Edit workout rows | Steppers, sets inline | Rows read "600 s · rest 0 s" while the preview says 10:00; tapping a row opens a form of raw text fields ("Timed item: seconds (leave empty for reps)") | Friction Gap | Show m:ss, hide "rest 0 s", use steppers for sets, reps, weight, rest | Live |
| 17 | Empty "New workout" templates | n/a | Two empty "New workout" entries appear in Log a workout and Programmes | Friction Gap (bug) | Delete a workout left empty when you leave the editor; hide empty ones from pickers | Live |

## Flow 4: Active set logging [LIVE + CODE]

### Woozy Fit

- [ ] **Fit › Workout header** (blue)
  - [ ] Close, keep running (chevron down)
  - [ ] Clock with live dot ("Logging Thu 10 Dec" past 12 h)
  - [ ] Section dots
  - [ ] Sets done line
  - [ ] Lock the screen
- [ ] **Fit › Exercise page** (inner pager per exercise or superset)
  - [ ] Back to section overview (X)
  - [ ] Section title
  - [ ] Exercise picture (tap: how to)
  - [ ] Superset label
  - [ ] Page dots
  - [ ] Swipe between exercises
- [ ] **Fit › Exercise card**
  - [ ] Header
    - [ ] Name (tap: how to)
    - [ ] Note dot
    - [ ] Swap chip
    - [ ] More menu *(menu)*: How to do it, History, Add or Edit note, Add exercise after, Add as superset, Exercise settings, Mark all done
  - [ ] Plate line: Per side: … kg (barbell lifts)
  - [ ] Set table header: SET, PREVIOUS, KG, REPS
  - [ ] Set row
    - [ ] Number, coloured by type (W, D, F)
    - [ ] Previous chip (tap: copy last time; Last time copied toast)
    - [ ] KG box with ghost value
    - [ ] REPS box with ghost value
    - [ ] Tick
    - [ ] Current row highlight
    - [ ] Divider
  - [ ] Set menu (tap the number or hold the row) *(menu)*
    - [ ] Normal / Warm-up / Drop set / To failure (tick on current)
    - [ ] Copy set
    - [ ] Delete set
    - [ ] Clear effort
  - [ ] Accessibility actions: Copy set, Delete set
  - [ ] Effort chips (setting): How hard? 6 7 8 9 10, Not now
  - [ ] Dashed buttons: Add set (Add round for timed), Add warm-up / Remove warm-up
  - [ ] Timed exercise row
    - [ ] Countdown
    - [ ] Start / Pause / Resume, Reset
    - [ ] Progress bar
    - [ ] Done / Not done
    - [ ] Tick
- [ ] **Fit › Number keypad** (`NumberKeypad`)
  - [ ] Keys: 0-9, dot (weight only), backspace
  - [ ] - and + (setting "Show - and + on the keypad", step label)
  - [ ] Done (weight moves to reps; reps ticks and moves to the next set)
  - [ ] Editing strip: exercise · set n, value with unit
  - [ ] Tap outside closes
  - [ ] Forward carry (later sets follow while undone, same type, same old value)
- [ ] **Fit › Superset page:** two or more cards, Mark all supersets, Complete section (last page)
- [ ] **Fit › Lock overlay:** clock, rest left, Hold to unlock
- [ ] **Fit › Plate calculator** (Tools only; the in-workout sheet `PlateSheet` is still in code but unused)
  - [ ] -2.5 / +2.5
  - [ ] Drawn bar
  - [ ] 10 / 15 / 20 kg bar
  - [ ] Just the bar / can't be made
- [ ] **Fit › Exercise settings sheet** (`ExerciseSettings`) *(sheet)*
  - [ ] Rep range: Use the programme's / Range
  - [ ] Weight step
  - [ ] Rest after each set
  - [ ] Progression: Auto, Linear, Manual, Plan, Highest, Lowest, Fewer, More, Never, App
  - [ ] Go lighter after
  - [ ] Bar weight (barbell lifts)
  - [ ] Assisted machine
  - [ ] Start with warm-up sets
  - [ ] NEXT TIME readout

### GymMane

- [ ] **GM › Live bar**
  - [ ] Step out
  - [ ] IN PROGRESS / PAUSED dot
  - [ ] Rolling clock
  - [ ] Lock the screen (fingerprint)
  - [ ] Pause workout / Resume workout
  - [ ] Pause and leave
- [ ] **GM › Progress strip:** This workout, Muscles in this workout, All (race sheet, session muscles sheet)
- [ ] **GM › List view** (`_listScreen`)
  - [ ] Stats: DURATION, VOLUME, SETS
  - [ ] Exercise cards: Superset / Block n of n, More options, + ADD SET
  - [ ] ADD EXERCISE
  - [ ] FINISH SESSION
- [ ] **GM › Focused view** (`_active`, `_ExerciseStage`)
  - [ ] + ADD SET, ADD EXERCISE, ADD NOTE
  - [ ] Previous / next exercise circles
  - [ ] Main action: SET DONE / NEXT EXERCISE / FINISH SESSION / Start · … / Finish set now / Stop
  - [ ] Text actions: Drop exercise | Finish session
- [ ] **GM › Exercise header**
  - [ ] Name
  - [ ] Swap chip (swap sheet)
  - [ ] Jump set / Superset / Block badge
  - [ ] Stopwatch
  - [ ] LAST (history sheet)
- [ ] **GM › Exercise menu** *(sheet)*
  - [ ] Swap exercise
  - [ ] HISTORY
  - [ ] Add weight
  - [ ] WARM-UP / Remove warm-up
  - [ ] Use … for this exercise (units)
  - [ ] Stopwatch
  - [ ] ADD NOTE
  - [ ] Move up / Move down
  - [ ] Chain with the next one / Unchain from the next one, Superset, Jump set
  - [ ] Light session
  - [ ] Drop exercise (confirm: "Drop this exercise?" / Drop)
- [ ] **GM › Set table**
  - [ ] Header: #, PREVIOUS, REPS (or LEFT REPS / RIGHT REPS), WEIGHT, TIME, TIME / SIDE, DISTANCE, SET TYPE
  - [ ] Previous cell: "Use last time's numbers", L/R labels
  - [ ] Mini steppers - value + (hold to repeat)
  - [ ] Value tap: ruler or number pad (askRuler: Use the ruler / Set)
  - [ ] Tick: Mark set n as done, half tick for sides
  - [ ] PERSONAL RECORD badge
  - [ ] Hold cell: Hold / Stop
  - [ ] Effort cell: ruler, RPE or RIR hint, None
- [ ] **GM › Set type sheet** (`_kindSheet`, `set_kind.dart`) *(sheet)*
  - [ ] SET TYPE: normal, warm-up, drop, failure, rest-pause, cluster
  - [ ] Delete set
  - [ ] Decrease / Increase
  - [ ] DONE
- [ ] **GM › Swipe a set:** right to copy (Set duplicated / Undo), left to delete (Set deleted / Undo)
- [ ] **GM › Second action:** WARM-UP / Remove warm-up / Add weight
- [ ] **GM › Next row:** NEXT
- [ ] **GM › Plate row:** Per side: … (plate sheet)
- [ ] **GM › Weight stack sheet** (`weight_stack_sheet.dart`) *(sheet)*
  - [ ] From, To, Every
  - [ ] Fill the stack
  - [ ] Add a weight
  - [ ] Weight on the pin
  - [ ] Remove the stack
  - [ ] DONE
- [ ] **GM › Notes** (`workout_notes.dart`)
  - [ ] Pinned note
  - [ ] Exercise notes, Routine note
  - [ ] Every time / Next time
  - [ ] From last time
  - [ ] Note for this set
  - [ ] New note / Edit note / SAVE / Delete (confirm)
- [ ] **GM › Lock:** Screen locked / Press and hold the fingerprint at the top to unlock / Hold to unlock
- [ ] **GM › Level-up card:** NEXT STEP
  - [ ] Swap it in
  - [ ] Not now
  - [ ] Keep this one
  - [ ] No more step-up tips for this one
  - [ ] Undo
- [ ] **GM › Forgot to finish card:** End at …

---

### Flow 4 audit results (15 Dec 2026) [LIVE where marked, rest CODE]

| # | Element | GymMane behaviour | My app behaviour | Verdict | Lightweight fix | Checked |
|---|---|---|---|---|---|---|
| 1 | Pause workout | Pause / Resume; clock stops | No pause; only close and keep running | Friction Gap | Pause in the header menu; paused time not counted | Live (GM paused and resumed) |
| 2 | Forgot to finish | "End at …" card after a long session | Header says "Logging Thu 10 Dec" past 12 h, no fix offered | Friction Gap | Card: "Still going? End at <last set time>" | Code |
| 3 | Remove an exercise mid-workout | Drop exercise (confirm) | Not possible | Friction Gap | "Remove exercise" in the ⋮ menu with Undo | Live (Fit ⋮ menu has no remove) |
| 4 | Reorder mid-workout | Move up / Move down, drag | Not possible | Friction Gap | Move up / Move down in the ⋮ menu | Code |
| 5 | Live PR cue on a set | PERSONAL RECORD badge on the row | Records only on the end screen | Friction Gap | Small trophy on the ticked set when it beats the best | Code |
| 6 | Steppers on set cells | - value + on each cell | Keypad with optional - and + | Parity | None | Live (GM) |
| 7 | Set types | normal, warm-up, drop, failure, rest-pause, cluster | normal, warm-up, drop, to failure | Parity | None | Live (GM set sheet) |
| 8 | Swipe a set | Right copies, left deletes | Removed on purpose (accidental adds); long-press menu instead | Better in Mine | None | Code |
| 9 | Per-set note | Note for this set | Exercise note only | Parity | None | Code |
| 10 | Exercise menu | Long sheet of 12 items | 7 items in a glass menu | Better in Mine | None | Live (Fit menu) |
| 11 | Previous column | Tap uses last time | Tap copies, toast "Last time copied" with Undo | Parity | None | Code |
| 12 | Plate line | Per side, opens plate sheet | Per side line only | Parity | None | Live (Fit "Per side: 15 kg") |
| 13 | Lock screen | Fingerprint hold | Hold to unlock | Parity | None | Code |
| 14 | Units per exercise | kg / lb per exercise | kg only | Parity (UK, kg by choice) | None | Code |
| 15 | Jump between exercises | "This workout" sheet: every exercise with n/3 sets, tap to jump, drag to reorder, Light session | Page dots only; section dots are not tappable; mouse and wheel moves leave the pager between pages | Friction Gap | Tap the sets line in the header: list sheet to jump (and later reorder) | Live |
| 16 | Set type choices | Each type has a one-line explanation, plus rest for this set and a note for this set | Four words, no explanation | Friction Gap | One muted line under each type in the set menu | Live (GM); Code (Fit) |
| 17 | Keypad and the next set | Steppers in place, nothing covered | After a set, the keypad opens on the next set but the page does not scroll, so that set sits under the keypad | Friction Gap | Scroll the active row into view above the keypad | Live (Fit workout) |
| 18 | Tap outside the keypad | n/a | Does not close the keypad, and the tap goes through (it opened the how-to sheet) | Friction Gap (bug) | Close the keypad on an outside tap and swallow that tap | Live |
| 19 | Back with the keypad open | n/a | Asks "Leave the workout?" instead of closing the keypad | Friction Gap (bug) | Back closes the keypad first | Live |
| 20 | Empty reps on the keypad | n/a | Shows "- reps" (looks like a minus) | Friction Gap | Show the ghost value muted ("15 reps") | Live |
| 21 | Add warm-up after a working set is done | n/a | Puts three warm-ups above set 1, which is already ticked | Friction Gap | Hide Add warm-up once a working set is done, or ask | Live |
| 22 | Toast position | Above the content | "3 warm-up sets added / Undo" sits on top of the Add set and Add warm-up buttons | Friction Gap | Lift the toast above the page dots, clear of the card | Live |

## Flow 5: Rest timer, supersets and mid-workout edits [LIVE + CODE]

### Woozy Fit

- [ ] **Fit › Rest row in the header** (light schemes)
  - [ ] Rest m:ss (tap: rest sheet)
  - [ ] -15 / +15
  - [ ] Skip
  - [ ] Swipe sideways to skip
- [ ] **Fit › Glass rest pill** (flat schemes, floating; solid above the keypad): time, +15, Skip, tap time
- [ ] **Fit › Rest sheet** *(sheet)*
  - [ ] Rest timer
  - [ ] Big time
  - [ ] Ruler 0 to 10 min in 5 s steps
  - [ ] Set
  - [ ] Skip rest
- [ ] **Fit › Rest rules:** auto start (setting); none mid-superset round; at least "Rest before the next exercise" after an exercise's last set
- [ ] **Fit › Rest notification**
  - [ ] Title "Next: exercise", load below, countdown
  - [ ] +15s, Skip rest
  - [ ] Rest over notification, double pulse
- [ ] **Fit › Swap sheet** (`ExercisePickerSheet`) *(sheet)*
  - [ ] Search exercises
  - [ ] Suggested swaps (ranked)
  - [ ] All exercises
  - [ ] Swap keeps done sets
- [ ] **Fit › Add exercise after / Add as superset:** picker sheet
- [ ] **Fit › Exercise note** *(dialog)*: field, Save
- [ ] **Fit › Toast with Undo** (bottom, one place)
  - [ ] Set n deleted
  - [ ] Warm-up set deleted
  - [ ] Set copied
  - [ ] n warm-up sets added
  - [ ] Warm-up removed
  - [ ] All sets done
  - [ ] Set a working weight first
  - [ ] Warm-ups come from the warm-up button
  - [ ] Target filled in
  - [ ] Last time copied
- [ ] **Fit › Mark all done** (menu) and Mark all supersets, with Undo
- [ ] **Fit › Reordering exercises mid-workout:** not available
- [ ] **Fit › Section complete**
  - [ ] Badge with count, confetti, haptics
  - [ ] COMPLETED, title
  - [ ] Edit
  - [ ] Auto move to the next section
  - [ ] Swipe to complete workout slider (last section)
- [ ] **Fit › Finish page:** swipe past the last section ("Finishing"), which asks first
- [ ] **Fit › Leave the workout?** *(dialog)*: It keeps running / Leave / Stay
- [ ] **Fit › Finish workout?** *(dialog)*: n sets not ticked / Finish / Keep going
- [ ] **Fit › Discard this workout?** *(dialog)*: Discard (danger)
- [ ] **Fit › Page foot:** Finish workout | Discard (Save and close when editing a finished one)

### GymMane

- [ ] **GM › Rest dock**
  - [ ] Progress fill, RESTING, rolling clock
  - [ ] Decrease (-15) / Increase (+15)
  - [ ] Skip
  - [ ] Swipe sideways to skip
  - [ ] Tap: rest editor
  - [ ] Switch sides state
- [ ] **GM › Rest editor:** Rest timer, ruler, "Swipe the timer sideways to skip the rest.", Skip rest
- [ ] **GM › Rest panel (focused view):** Switch sides, Resting, ELAPSED, SETS, Tap to change
- [ ] **GM › Hold dock / panel** (timed sets)
  - [ ] Extra time, Switch sides, Get ready, Side n of 2, Hold
  - [ ] Pause / Resume workout, Finish set now, Stop
  - [ ] Paused · tap to resume
- [ ] **GM › Rest after this set** (in the set sheet)
  - [ ] Usual: …
  - [ ] Only for this set, today
  - [ ] Change (ruler)
  - [ ] No timer
  - [ ] Back to the usual rest
- [ ] **GM › Rest over:** "Set n of n", All sets done, Rest over *(toast)*; rest glow; alarm sound
- [ ] **GM › Supersets and chains:** Chain with the next one / Unchain, Superset, Jump set, Block n of n, announce toast
- [ ] **GM › Swap sheet** (`_sumCard` swap mode) *(sheet)*
  - [ ] Swap exercise
  - [ ] "The sets you already did stay logged…"
  - [ ] Backups
  - [ ] Same muscle · …
  - [ ] Done before
  - [ ] Search
  - [ ] NEW EXERCISE
- [ ] **GM › Add to session sheet:** ADD EXERCISE, Search exercises, SUGGESTED, RESULTS, "No exercise matches that search.", NEW EXERCISE
- [ ] **GM › Reorder in session:** "Drag the dotted handle to reorder, this is the order you train", Now, n/n sets, Chain with the next one
- [ ] **GM › Light session toggle in session:** "Saved in your history and stats, but it won't change your next targets"
- [ ] **GM › Muscles in this workout sheet:** Faint is still to come, bright is done
- [ ] **GM › Session muscle tune** (setting): Too little / Right / Too much, "Next time: n of n"
- [ ] **GM › Discard workout?** *(dialog)*: Keep training / Discard

---

### Flow 5 audit results (15 Dec 2026) [LIVE where marked, rest CODE]

| # | Element | GymMane behaviour | My app behaviour | Verdict | Lightweight fix | Checked |
|---|---|---|---|---|---|---|
| 1 | Rest dock | Progress fill, -15/+15, Skip, swipe to skip | -15/+15, Skip, swipe to skip; no fill | Friction Gap | Fill behind the rest row that drains as rest runs | Live (GM) |
| 2 | Swipe to skip feedback | Snaps away | Snaps, no haptic | Friction Gap | Haptic tick when the skip threshold is crossed | Code |
| 3 | Rest sheet | Ruler, Skip rest | Ruler, Set, Skip rest | Parity | None | Live (GM) |
| 4 | Rest after this set only | Override for one set | Per exercise in Exercise settings | Parity | None | Code |
| 5 | Rest notification last set | "Set n of n / All sets done" | Title "Next: Finish when ready" | Friction Gap | Title "Last set done" with no "Next:" | Code |
| 6 | Rest over | Toast, glow, sound | Notification double pulse | Parity | None | Code |
| 7 | Swap sheet | Backups, same muscle, done before, search, NEW EXERCISE | Suggested swaps, all exercises, search; no new exercise | Friction Gap | See Flow 6 row 3 | Live (Fit swap sheet) |
| 8 | Supersets | Chain / unchain, jump set, block n of n | Add as superset, Mark all supersets | Parity | None | Code |
| 9 | Light session in session | Toggle in session | Switch on the end screen | Parity | None | Code |
| 10 | Muscles in this workout | Sheet | None | Better in GymMane, out of scope | None | Code |
| 11 | Discard / finish dialogs | Keep training / Discard | Finish (n not ticked), Discard (danger), Leave (keeps running) | Better in Mine | None | Live (GM: Back with a ticked set still offers Discard) |
| 12 | Undo toasts | One toast with Undo | One bottom toast with Undo for every edit | Parity | None | Code |
| 13 | Swap sheet rows | Thumbnails, tidy labels | Text only; meta reads "cardiovascular system · leverage machine" (raw data, wrong kit for a stepper) | Friction Gap | Thumbnail and "Cardio · Machine" style labels | Live |
| 14 | Finish workout? then Keep going | Stays put | Keep going moved the pager to the Cool down intro | Friction Gap (bug) | Keep going closes the sheet and leaves the page alone | Live |
| 15 | Discard confirm | Red Discard | Discard button is the normal blue, with a red "This can't be undone." under it | Friction Gap | Use the danger style on the button | Live |
| 16 | Rest after a set ticked from the keypad | n/a | No rest after External Rotation sets (keypad Done); rest did start when Lat Pulldown was ticked with the tick button. External Rotation may have 0 s rest, so check | Unverified | Check restSec for that item; if it is set, make keypad Done start rest too | Live |

## Flow 6: Exercise library, search, filters and muscle map [LIVE + CODE]

### Woozy Fit

- [ ] **Fit › Exercises** (`TrainScreens.LibraryScreen`)
  - [ ] Search exercises / Clear
  - [ ] Chips: By area / All areas, Any equipment / Equipment, Favourites, Cardio and other
  - [ ] Rows: Open exercise
  - [ ] Add to favourites / Remove from favourites
  - [ ] Empty: Nothing matches. / Star an exercise to keep it here.
- [ ] **Fit › How-to sheet** (`ExerciseDetailSheet`) *(sheet)*
  - [ ] Moving drawing or two photos
  - [ ] Name
  - [ ] Works / Also / Equipment
  - [ ] Note row (Add a note; tap to edit)
  - [ ] How to steps: first four, Show all n steps
- [ ] **Fit › New exercise** (`NewExerciseScreen`)
  - [ ] Name
  - [ ] Main muscle
  - [ ] Equipment
  - [ ] How to do it (optional)
  - [ ] Save exercise
- [ ] **Fit › Muscle map:** body map on Progress (Muscles card) and in exercise visuals; not a filter in the library
- [ ] **Fit › Exercise picker** (swap / add, see Flow 5)

### GymMane

- [ ] **GM › Exercises** (`exercises_screen.dart`)
  - [ ] Header: EXERCISES, count, NEW EXERCISE, Filters, Search exercises
  - [ ] Quick chips: No kit, Created by you, In your routines, Archived, By area, Favourites, Clear filters
  - [ ] Back to top
  - [ ] Empty states
    - [ ] No favourites yet / Tap the star…
    - [ ] No exercises found / Clear filters
- [ ] **GM › Filters sheet** *(sheet)*
  - [ ] TYPE, EQUIPMENT, No kit, LEVEL
  - [ ] Show: Created by you, In your routines, Archived
  - [ ] PLACE: Anywhere / New place
  - [ ] By area
  - [ ] Clear filters
- [ ] **GM › Create or edit exercise sheet** *(sheet)*
  - [ ] Exercise name
  - [ ] Log by: Reps & weight / Time / Distance & time
  - [ ] MUSCLE
  - [ ] EQUIPMENT (New equipment)
  - [ ] ADVANCED
    - [ ] SECONDARY, LEVEL, TYPE
    - [ ] How to (one step per line)
    - [ ] Also called
- [ ] **GM › Exercise preview** (`exercise_preview.dart`) *(sheet)*
  - [ ] Media
  - [ ] Close
  - [ ] Add to routine / Remove from routine
  - [ ] Name
  - [ ] PRIMARY / SECONDARY / EQUIPMENT
  - [ ] HOW TO steps, video step pins ("Mark this step here")
  - [ ] Suggest in quick workouts
- [ ] **GM › Exercise detail** (`exercise_detail_screen.dart`)
  - [ ] Menu: Edit exercise, Merge, Duplicate, Archive / Restore, Delete (confirm), Back to the default art, Change / Add media
  - [ ] Meta: PRIMARY, SECONDARY (edit sheet: Reset to default / DONE), EQUIPMENT, Also called
  - [ ] Add to routine *(sheet)*, Add to the workout / Start now
  - [ ] Settings for this exercise *(sheet)*
    - [ ] Rest timer, Progression, Log by
    - [ ] Each side
    - [ ] Suggest in quick workouts
    - [ ] Count your body weight
    - [ ] Assisted machine
    - [ ] Pair of dumbbells
    - [ ] Weight stack
    - [ ] Progress by time
    - [ ] Share of body weight
    - [ ] Bar or sled weight
    - [ ] Time only / Reps only
  - [ ] PERSONAL RECORD card
    - [ ] Record, detail
    - [ ] ×bodyweight
    - [ ] Best set / Best workout
    - [ ] Trend chart (tap: history sheet)
  - [ ] Goal card: Set a goal, GOAL, n to go, days left, Goal reached, Past the date
  - [ ] Goal editor: TARGET REPS, TARGET WEIGHT, DEADLINE / No deadline, SAVE, Remove goal
  - [ ] NEXT card
  - [ ] HISTORY: five rows, See all
  - [ ] NOTES
  - [ ] HOW TO (fold): No steps yet / Write the steps
  - [ ] Stopwatch / Keep counting
  - [ ] Not here: No … at … / WHAT YOU CAN DO HERE
- [ ] **GM › Exercise history sheet** (`exercise_history_sheet.dart`) *(sheet)*
  - [ ] Range: 30D, 90D, 1Y, All
  - [ ] Trend: est. 1RM / % bodyweight, Full view
  - [ ] Best weight by reps
  - [ ] PERSONAL RECORD, Best workout
  - [ ] Session list (Set n · …, +n more)
  - [ ] Empty: No sessions logged yet…
- [ ] **GM › Body map** (`body_map.dart`)
  - [ ] Tappable front and back
  - [ ] Heat
  - [ ] Recovery colours
  - [ ] Used in the train builder, Progress and Timeline

---

### Flow 6 audit results (15 Dec 2026) [LIVE where marked, rest CODE]

| # | Element | GymMane behaviour | My app behaviour | Verdict | Lightweight fix | Checked |
|---|---|---|---|---|---|---|
| 1 | Search and chips | Search, No kit, Created by you, In your routines, Archived, By area, Favourites, Clear | Search, By area, Equipment, Favourites | Parity | None | Live |
| 2 | Chip menus | Glass sheet | Plain Material DropdownMenu (not the shared glass menu) | Friction Gap | Use GlassDropdownMenu | Live |
| 3 | New exercise | NEW EXERCISE button in the library and the swap sheet | NewExerciseScreen exists but nothing opens it (onNewExercise and onNewWorkout are passed to TrainScreen and never used) | Friction Gap (bug) | "New exercise" button in the library header and at the end of the picker | Live (GM new exercise sheet) |
| 4 | New exercise form | Muscle and equipment chips, Log by reps / time / distance | Free-text muscle and equipment, so it may not match "By area"; no Log by time; stays on the page after Save | Friction Gap | Chips from the library's own areas and equipment; go back after Save | Live (GM) |
| 5 | Edit / delete your own exercise | Edit, Archive, Delete | Not possible | Friction Gap | Edit and Delete in the how-to sheet for custom exercises | Code |
| 6 | Exercise from the library | Detail page with PR card, add to routine | How-to sheet only | Friction Gap | "History" link in the how-to sheet to the exercise history page | Code |
| 7 | Empty states | No favourites yet / No exercises found + Clear filters | "Star an exercise…" / "Nothing matches." with no clear button | Friction Gap | Add "Clear filters" under "Nothing matches." | Live (both) |
| 8 | Group headers with counts | Area label + count | Sticky header + count | Parity | None | Code |
| 9 | Muscle map filter | By area sheet with map | Not a filter | Parity | None | Code |
| 10 | Order of the list | Common lifts first (Barbell Bench Press top of Chest) | Strict A to Z, so Chest opens on "Above Head Chest Stretch" and long assisted stretches | Friction Gap | Sort exercises you have done, then common lifts, then the rest | Live |

## Flow 7: Workout completion, history, PRs and analytics [LIVE + CODE]

### Woozy Fit

- [ ] **Fit › End screen** (`WorkoutSummaryScreen`)
  - [ ] Blue card
    - [ ] Date and times
    - [ ] Name
    - [ ] Headline (records, weekly goal, streak, Workout logged)
    - [ ] minutes, sets, kg lifted or exercises
    - [ ] Volume vs last time chip
  - [ ] Ratings card
    - [ ] How hard was it?
    - [ ] Sleep last night
    - [ ] Energy
    - [ ] Each: slider, tap the word to clear
  - [ ] Records card: trophy, exercise, record type, value
  - [ ] Light session switch
  - [ ] Edit sets / Done
  - [ ] Back: Done
- [ ] **Fit › History** (`PastWorkoutsScreen`)
  - [ ] Calendar / Timeline switch
  - [ ] Month arrows
  - [ ] Day sheet *(sheet)*
  - [ ] Empty: No workouts this month. / Nothing logged that day.
  - [ ] Log a workout
- [ ] **Fit › Timeline** (`HistoryScreen` route TIMELINE): workouts newest first, open one
- [ ] **Fit › Records** (`RecordsScreen`): Search exercise, rows (open exercise history)
- [ ] **Fit › Exercise history page** (`ExerciseHistoryScreen`)
  - [ ] PERSONAL RECORD, Max, trend line
  - [ ] Goal row: Set a goal *(dialog: Weight, No date / 4 / 8 / 12 weeks, Save, Remove)*
  - [ ] NEXT TIME, Settings (exercise settings sheet)
  - [ ] History rows (tap: sets), Show all n
  - [ ] Empty: No history yet
- [ ] **Fit › Progress cards** (`TabScreens.ProgressScreen`, on Train and Profile)
  - [ ] Weight
  - [ ] Calories, last 14 days
  - [ ] Training, last 8 weeks
  - [ ] Consistency (12 weeks / 12 months)
  - [ ] Sleep and energy (readiness)
  - [ ] Muscles
  - [ ] Strength
  - [ ] Scale and weight
- [ ] **Fit › Training report** *(sheet)*
  - [ ] 30 days / 90 days / 1 year
  - [ ] Save PDF, Open, Share
- [ ] **Fit › Journal** (`Journal.kt`)
  - [ ] Month arrows, New note, Note on this day
  - [ ] Journal entry: Delete
- [ ] **Fit › Medal earned feedback:** Profile dot (no celebration screen)

### GymMane

- [ ] **GM › Finish screen** (`_complete`)
  - [ ] Finish hero: headline and body (records, streak, goal)
  - [ ] DURATION, SETS, VOLUME
  - [ ] Name pill: Workout name / Name it
  - [ ] VS LAST TIME
  - [ ] New records, First time logged
  - [ ] Check-in: How did you show up? (Sleep, Energy) / How did it go? (Rating, Effort; Easy to All out)
  - [ ] Next today card: START WORKOUT
  - [ ] SAVE CHANGES TO ROUTINE *(dialog)*
    - [ ] Pick changes: New exercise order, Sets, REPS, WEIGHT
    - [ ] Cancel / SAVE
    - [ ] Routine updated toast
  - [ ] SAVE AS A ROUTINE: Routine name, Saved as a routine toast
  - [ ] DONE, SHARE / Share on a photo, Keep training
  - [ ] New in this workout: Add it to … / Added
- [ ] **GM › Share sheet** (`share_sheet.dart`): cards and looks (`share_cards`, `share_looks`)
- [ ] **GM › History** (`history_screen.dart`)
  - [ ] Month calendar, Previous / Next month
  - [ ] WORKOUTS count, TIME, SETS, VOLUME
  - [ ] Day sheet
  - [ ] Rows: max, exercises, sets, +n more, PERSONAL RECORD
  - [ ] Empty: No workouts this month
- [ ] **GM › Day sheet / logged session** (`progress_screen` `_body`)
  - [ ] Session header: Workout name, Name it, More options, Full view
  - [ ] Session menu
    - [ ] CONTINUE (confirm resume)
    - [ ] Share on a photo, Copy as text
    - [ ] Workout length (ruler)
    - [ ] Delete workout (confirm)
  - [ ] Logged rows: Edit (edit logged sheet: fix reps or weight, + ADD SET, DONE, Delete this entry?, Drop exercise)
  - [ ] Check-in pill
  - [ ] Rest day, nothing logged. / LOG A WORKOUT
- [ ] **GM › Progress** (`progress_screen.dart`)
  - [ ] Header: History, Report, SHARE
  - [ ] Hero: Volume · 30d, WEIGHT, Add yours
  - [ ] Consistency: Heat colour sheet, streak, n of n this week
  - [ ] Totals: SESSIONS, SETS, TIME, LIFTED
  - [ ] This week
  - [ ] Setup card and insights (first workout, body weight, measurements, photo)
  - [ ] Timeline card: photos, COMPARE, Show / Hide photos
  - [ ] Measurements card
  - [ ] Bodyweight
    - [ ] 30D / 90D / 1Y / All
    - [ ] Goal weight
    - [ ] Weekly rate / average
    - [ ] HISTORY, Delete
    - [ ] LOG BODYWEIGHT *(sheet: note, SAVE)*
  - [ ] Aim sheet: Lose / Hold / Gain / Automatic
  - [ ] Pace card
  - [ ] Muscle map
    - [ ] Sets per muscle: Adjust, Goals, Week / 30D / Recovery
    - [ ] Untrained card
    - [ ] Recovery card and readout
  - [ ] Muscle goals sheet: Per week / Per month, All muscles, Not training it, Same as all
  - [ ] Your recovery sheet: Fast / Normal / Slow, Log effort per set
  - [ ] Strength · est. 1RM (pick exercise, ×bodyweight)
  - [ ] Strength balance: Behind / Ahead / In balance, How it works
  - [ ] PERSONAL RECORDS: search
  - [ ] Sleep and energy insight
- [ ] **GM › Trend screen** (`trend_screen.dart`)
- [ ] **GM › Compare screen** (`compare_screen.dart`)
- [ ] **GM › Timeline (photos)** (`timeline_screen.dart`)
  - [ ] Photos / Muscle map toggle
  - [ ] ADD TODAY'S PHOTOS, COMPARE
  - [ ] GROUP EVERY / REMIND ME interval picker
  - [ ] Pose sheet
  - [ ] Delete this day *(dialog)*
- [ ] **GM › Report sheet** (`report_sheet.dart`) *(sheet)*
  - [ ] Summary / Training / Nutrition / Everything
  - [ ] 7D / 30D / 90D / 1Y / Choose dates
  - [ ] Copy as Markdown
  - [ ] Export CSV (choose files)
- [ ] **GM › Achievement unlocked** (see Flow 2)

---

### Flow 7 audit results (15 Dec 2026) [LIVE where marked, rest CODE]

| # | Element | GymMane behaviour | My app behaviour | Verdict | Lightweight fix | Checked |
|---|---|---|---|---|---|---|
| 1 | End screen | Stats, effort, PRs | Gradient card, 3 sliders, records rows, light session | Parity | None | Live (Fit past workout) |
| 2 | Medal earned | Full-screen celebration on earn | Profile dot only | Friction Gap | Show the Medal3D sheet once when a medal is earned at Finish | Live (GM confetti celebration) |
| 3 | Share a workout | Copy as text, share on a photo | None (only the PDF report) | Friction Gap | "Copy as text" in the past workout view | Code |
| 4 | History | Calendar, day sheet | Calendar / Timeline, day sheet, log past day | Parity | None | Live |
| 5 | History row meta | Sets, volume, time | "n sets" ("1 sets" possible) | Friction Gap | Singular for one | Code |
| 6 | Exercise history page | PR card, chart | PR card, trend, goal, next time, rows | Better in Mine | None | Code |
| 7 | Training report PDF | None | 30 / 90 / 365 days, share | Better in Mine | None | Code |
| 8 | Back from a past workout | Returns to History | Back on the summary goes to Home, not History | Friction Gap (bug) | Done and Back pop to where you came from | Live |
| 9 | Timeline times | 24-hour | "8:13 PM - 9:02 PM" (12-hour) while History says 20:13 | Friction Gap (bug) | Use HH:mm | Live |
| 10 | Past workout view | Exercises and sets listed | Summary shows totals and sliders only; sets need Edit sets | Friction Gap | List each exercise with its best set under the sliders | Live |

## Flow 8: Settings, units, offline, error and empty states [LIVE + CODE]

### Woozy Fit

- [ ] **Fit › Settings home** (`SettingsScreen`)
  - [ ] Search settings / Clear search
  - [ ] Nothing matches "…"
  - [ ] Your app: Appearance, Workout, Notifications
  - [ ] Home and extras: Home
  - [ ] You and targets: Edit profile, Targets, Scale and weight
  - [ ] Data and connections: Health Connect, Backup, Training report, HQ connection, About
- [ ] **Fit › Appearance**
  - [ ] Light / Dark / System
  - [ ] Colour scheme (all schemes)
  - [ ] Frosted glass
- [ ] **Fit › Workout settings** (`WorkoutSettingsScreen`)
  - [ ] Your plan: Keep my order
  - [ ] Rest
    - [ ] Start rest timer after each set
    - [ ] Rest before the next exercise (ruler)
  - [ ] While you train
    - [ ] Countdown before starting
    - [ ] Ask how hard each set was
    - [ ] Show - and + on the keypad
  - [ ] Weight step
  - [ ] Barbell weight
  - [ ] Deload: Easy week every (Never / 4 / 6 / 8 weeks), "In n weeks"
  - [ ] Reminders
    - [ ] Training days (Off / 7:00 / 12:00 / 17:00)
    - [ ] Progress photo (Off / every 2 / every 4 weeks)
- [ ] **Fit › Notifications:** Sunday check-in reminder; weigh-in reminder lives in Scale and weight
- [ ] **Fit › Home settings**
  - [ ] Home cards: show / hide, Move up
  - [ ] More tiles at the bottom
  - [ ] Long-press hint
- [ ] **Fit › Edit profile** (`ProfileSettingsScreen`)
  - [ ] Change picture
  - [ ] Name
  - [ ] Sex (Female / Male)
  - [ ] Age
  - [ ] Height (cm)
  - [ ] Activity
- [ ] **Fit › Targets** (`TargetsEditorScreen`)
  - [ ] Daily
  - [ ] Aim for / Stay under
  - [ ] Other nutrients (optional)
  - [ ] Save targets
- [ ] **Fit › Scale and weight** (`ScaleScreen`)
  - [ ] Find scale / Scanning, Nearby devices
  - [ ] Connect / Disconnect
  - [ ] Ruler and Type a weight: - / +, Save weight
  - [ ] Recent weights: Delete
  - [ ] Weekly weigh-in reminder
  - [ ] Pairing log
- [ ] **Fit › Health Connect** (`HealthScreen`)
  - [ ] Grant access
  - [ ] Sync now and import weights / Syncing
  - [ ] Today from Health Connect
- [ ] **Fit › Backup, restore and import** (`BackupScreen`)
  - [ ] Nightly backup: Choose folder / Change folder, Back up now
  - [ ] Recovery key: Make a new recovery key, Type it back, Save new recovery key, Cancel
  - [ ] Restore from a backup file (confirm: Replace all data? / Replace)
  - [ ] Export to a spreadsheet: Weights, Measurements, Food diary, Workout sets
  - [ ] Import from Cronometer: Choose daily summary file; Import custom foods
  - [ ] Import Feelfit weights
  - [ ] Import Everfit history
- [ ] **Fit › HQ connection:** what HQ reads (date, kcal, macros, water, workouts n of n)
- [ ] **Fit › About:** Created by Woozypictures, version, licence and source, socials, Design components
- [ ] **Fit › Design components** (`DesignScreen`)
- [ ] **Fit › Units:** kg only (no lb option)
- [ ] **Fit › Offline and error states**
  - [ ] Steps sync failed pill
  - [ ] Home problem banner
  - [ ] Scan: Try again / Allow camera
  - [ ] Health: permissions missing
  - [ ] Pictures fail to load (no image shown)
- [ ] **Fit › Empty states across pages**
  - [ ] No history yet
  - [ ] No workouts this month
  - [ ] Nothing matches
  - [ ] No weights yet
  - [ ] No workouts yet this week
  - [ ] Nothing logged yet

### GymMane

- [ ] **GM › Settings home** (`settings_screen.dart`)
  - [ ] Search settings or ask
  - [ ] Help: Show me, Common questions, Questions
  - [ ] Nothing matches that. Try another word
  - [ ] Groups: Your app / Home and extras / Data and help
  - [ ] Your profile sheet: NAME, Username, Badge, SEX, AGE, HEIGHT, WEIGHT, WEEKLY GOAL, ACTIVITY, DONE, Remove photo, Remove cover
- [ ] **GM › General**
  - [ ] Theme: Auto / Dark / AMOLED black / Light
  - [ ] Language
  - [ ] Units, Body measurements
  - [ ] Week starts on
  - [ ] Streak by weekly goal
  - [ ] Activity calendar: 12 weeks / 12 months
  - [ ] Days and months on the activity map
  - [ ] Background: None / Grid / Dots / Your photo, How dark (Soft / Medium / Strong)
  - [ ] App icon
  - [ ] Performance: Saver / Balanced / Maximum / Custom (blur, fine blur, Hz, reduce motion; restart dialog)
  - [ ] Text size: Small / Normal / Large
  - [ ] Features with AI
- [ ] **GM › Training**
  - [ ] Rest timer
  - [ ] Rest-pause and cluster rest
  - [ ] Rest between exercises
  - [ ] Rest between sides
  - [ ] Log effort per set (RPE / RIR)
  - [ ] Weight step
  - [ ] Auto progression: Add weight / Add reps
  - [ ] Deload week: Never / Every n weeks
  - [ ] Workout voice
  - [ ] NFC sticker
  - [ ] Quick Settings tiles
  - [ ] Move on automatically
  - [ ] Chain timed sets
  - [ ] Countdown before starting
  - [ ] Keep the screen on while training
  - [ ] Sleep and energy
  - [ ] Tune sets per muscle
  - [ ] Small body map on routines
  - [ ] Several routines a day
  - [ ] Suggest the next step
  - [ ] Workout layout
  - [ ] Exercise demo while training, Demo animation
  - [ ] My places
- [ ] **GM › Reminders and alarm**
  - [ ] Training reminder: Exact time / Fixed time / Smart, remind again, Never
  - [ ] Notification sounds: Workouts, Food etc., Photos and measurements; Normal / From phone / Silent
  - [ ] Alarm sound (own file up to 15 s; reset)
  - [ ] When rest ends
  - [ ] Light at the end of rest
  - [ ] Notice sound
  - [ ] Notifications are off warning: TURN ON
- [ ] **GM › Home settings**
  - [ ] Today's focus
  - [ ] Recommended on home
  - [ ] Routines on home
  - [ ] This week on home
  - [ ] Home cards panel: order of sections, switches, hold and drag
- [ ] **GM › Widgets:** Add activity / stats / muscle map / week widget, Today done or not, See-through background
- [ ] **GM › Health:** Steps from Health Connect, Health data (picker), Watch sheet, Strava sheet
- [ ] **GM › Data and backup**
  - [ ] Auto backup sheet
    - [ ] Off / After each workout / Once a day / When you leave the app / Once a week
    - [ ] Choose folder
    - [ ] Last backup
    - [ ] Share this
  - [ ] Export workouts (CSV); "Nothing to export yet"
  - [ ] Import backup (.zip / .json): Choose file, Couldn't read that backup, Backup imported
  - [ ] Import from another app: CSV, Paste a workout from Hevy, which unit dialog, summary
  - [ ] Delete workouts (confirm)
  - [ ] Delete everything (confirm)
  - [ ] Report sheet
- [ ] **GM › About** (`about_screen.dart`), Medals and levels, Gym pass
- [ ] **GM › Offline and error states**
  - [ ] Saved in this browser / Saved on your server / Can't reach your server
  - [ ] Couldn't open the link
  - [ ] Couldn't read that file / audio
  - [ ] The card could not be built
- [ ] **GM › Empty states:** every "No … yet" listed in Flows 2, 6 and 7

---

### Flow 8 audit results (15 Dec 2026) [LIVE where marked, rest CODE]

| # | Element | GymMane behaviour | My app behaviour | Verdict | Lightweight fix | Checked |
|---|---|---|---|---|---|---|
| 1 | Settings search | Search | Search with "Nothing matches" | Parity | None | Live |
| 2 | Appearance | Themes | Light / Dark / System, all schemes, frosted glass | Better in Mine | None | Code |
| 3 | Units | kg / lb | kg only | Parity (by choice) | None | Code |
| 4 | Backup | Export / import | Nightly encrypted backup, recovery key, restore, CSV export, imports | Better in Mine | None | Code |
| 5 | Error states | Toasts | Steps failed pill, Home problem banner, camera retry | Parity | None | Code |
| 6 | Empty states | Illustrated with an action | Text only, mostly without an action | Friction Gap | Add one action button to "No history yet", "No workouts this month", "Nothing matches" | Code |
| 7 | UI copy | Sentence case | Two title-case buttons ("Start Workout", "Start Section") | Friction Gap | See Flow 3 rows 6 and 11 | Code |
| 8 | Em-dashes in UI strings | n/a | None found in Kotlin strings | Parity | None | Code |
| 9 | Settings search field | Same field everywhere | Material outlined field with a blue focus ring, unlike the library search pill | Friction Gap | Reuse the library search pill | Live |

## Appendix A: Fit-only areas outside the eight flows

- [ ] **Diary** (`FoodScreens.DiaryScreen`)
  - [ ] Day switcher, Go to day *(dialog: Cancel)*
  - [ ] Search foods pill, Scan barcode
  - [ ] Meals in one card: Add to meal, swipe to delete entries
  - [ ] Water
  - [ ] Nutrients
  - [ ] Dinner plan card: Plan dinner, Log, Save, Clear
- [ ] **Entry sheet** *(sheet)*
  - [ ] Amount (g)
  - [ ] Save
  - [ ] Delete / Delete from this day
  - [ ] Stop repeating
- [ ] **Add food** (`AddFoodScreen`)
  - [ ] Tabs: All, Favourites, Recent, Custom, Saved meals
  - [ ] Search all foods (bottom), scan
  - [ ] Review n, Add to meal
  - [ ] Review sheet: Remove, Add n to meal
  - [ ] Amount sheet: Amount (g), Log to meal, Log this every day
  - [ ] Quick add sheet: Name, Add
- [ ] **Custom food**
  - [ ] Name, Brand, Serving description
  - [ ] Per 100 g
  - [ ] Usual serving
  - [ ] Save food
- [ ] **Recipe:** Recipe name, Search your foods to add, Ingredients, Remove, Add, Cooked recipe, Cancel, Save recipe
- [ ] **Scan barcode:** Allow camera, Scan again, Try again, Create food from this barcode, Back
- [ ] **Nutrients for a day**
- [ ] **Measurements:** Add a measurement, Latest, Save, Delete
- [ ] **Progress photos:** Take photo, From gallery, First and latest, Open photo, photo viewer with Delete photo
- [ ] **Tools** (12)
  - [ ] Calculators:
    - [ ] 1RM, Plate calculator, Warm-up sets, RPE load
    - [ ] Wilks, DOTS, FFMI, BMI
    - [ ] Body fat (US Navy)
    - [ ] Calories and macros, Daily protein, Daily water
  - [ ] Controls: steppers with hold to repeat, choice rows, chips, result card
- [ ] **Quick add popup** (centre +) *(menu)*

## Appendix B: GymMane-only areas outside the eight flows

- [ ] Nutrition (`nutrition_screen.dart`, `screens/nutrition/*`: food, meals, plans, prep, fasting, supplements, settings)
- [ ] Recovery and recovery player
- [ ] Routes
- [ ] Places
- [ ] Moments
- [ ] Notes and note editor
- [ ] Measures
- [ ] Gym pass
- [ ] Sticker / NFC
- [ ] Circuit
- [ ] Tools and tool detail
- [ ] AI plan
- [ ] Plan import
- [ ] Ladder
- [ ] Strava
- [ ] Session photos
- [ ] Help topics
- [ ] App icon
- [ ] Voice
- [ ] Watch
- [ ] Quick tiles
- [ ] Colour pick
- [ ] Photo crop
- [ ] Cutout editor

## Appendix C: Shared navigation chrome

- [ ] **Fit pill**
  - [ ] Home, Train, +, Diary, Profile
  - [ ] Outlined or filled icons, badges
  - [ ] Hold a tab for shortcuts
  - [ ] Drag along the pill
  - [ ] Tap the current tab: scroll to top
  - [ ] + turns into x
- [ ] **Fit tablet:** left glass sidebar
- [ ] **Fit page changes:** GymMane-style transitions, predictive back
- [ ] **Fit top bar:** small title as the page scrolls; hero bar on Profile
- [ ] **GymMane bar:** HOME, PROGRESS, EXERCISES, Profile, centre start button, compact titles, desktop layout (`app/desktop.dart`)
- [ ] **Toasts**
  - [ ] Fit: one bottom toast with Undo
  - [ ] GymMane: the notch toast from the top
