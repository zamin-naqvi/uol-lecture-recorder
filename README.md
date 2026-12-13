# UOL Lecture Recorder

Mobile Application Development, Assignment No. 04 (Theory)
Syed Zaman Abbas Naqvi · SAP ID 70145163 · Section 7T

UOL Lecture Recorder is a small Android app (Java + XML views) built to check every answer in the assignment.
A student records a lecture (it keeps recording when the phone is locked), names it, finds it in a list of
200 recordings, browses courses in a 2 column grid, and the app backs each recording up only on Wi-Fi while
charging. It also reminds the student at 8:00 AM on Monday.

## How to run

1. Open the folder in Android Studio and press Run, or build from a terminal with `gradlew assembleDebug`.
2. Install `app/build/outputs/apk/debug/app-debug.apk` on a phone or emulator (Android 9 or newer).
3. Tap the red button on Record. Allow the microphone and notifications.

Requirements: compileSdk / targetSdk 37, minSdk 28, Java 11, Material Components 1.14.0, WorkManager 2.12.0.

## Where everything is

| File | What it is |
|---|---|
| `MainActivity.java` | Holds the bottom navigation bar and swaps the 4 screens (fragments) |
| `RecordFragment.java`, `fragment_record.xml` | Record screen: course card, chips, waveform, timer, record FAB, Snackbar with UNDO |
| `RecordingsFragment.java`, `activity_recordings.xml` | Recordings list (RecyclerView with 200 rows) |
| `RecordingAdapter.java`, `RecordingViewHolder.java`, `item_recording.xml` | Adapter, ViewHolder and row layout of the list |
| `CoursesFragment.java`, `CourseAdapter.java`, `item_course.xml` | Courses grid (Grid or Staggered layout manager) |
| `RecordingDetailsActivity.java`, `activity_details.xml` | Details screen: rename, delete, back up, timestamp notes |
| `SettingsFragment.java`, `fragment_settings.xml` | Light / dark mode, backup info, cleanup, Monday reminder |
| `RecorderService.java` | Foreground + bound service that records audio with MediaRecorder |
| `UploadWorker.java` | WorkManager worker that backs a recording up (Wi-Fi + charging) |
| `CleanupWorker.java` | Daily worker that deletes uploaded local copies older than 30 days |
| `ReminderReceiver.java` | AlarmManager reminder at 8:00 AM on Monday, and the notification it shows |
| `RecordingRepository.java` | Keeps the list of recordings, loads it on a background thread (ExecutorService) |
| `res/drawable/*` | All drawables from Part B |
| `res/values/themes.xml`, `colors.xml`, `values-night/colors.xml`, `styles.xml` | Theme, colour roles, dark mode, text styles |

## Part A: RecyclerView (explained simply)

**What it is.** A RecyclerView shows a long list by making only enough row views to fill the screen and then
reusing them while you scroll. 200 recordings do not need 200 views.

**The five parts in this app**

- `RecyclerView` (`@id/recycler_recordings` in `activity_recordings.xml`): the scrolling box.
- Item layout (`item_recording.xml`): how one row looks (date, title, course, tick).
- Adapter (`RecordingAdapter`, a `ListAdapter`): makes rows and puts data into them.
- ViewHolder (`RecordingViewHolder`): remembers the views of one row so `findViewById` runs only once.
- Layout manager (`LinearLayoutManager`): places rows one under another and decides which rows can be reused.

**Recycling.** About 7 rows fit on screen. The app shows a live counter in the toolbar
("201 recordings · 14 ViewHolders created"). After scrolling through all rows only about 9 to 14 holders exist.
`onCreateViewHolder()` runs when a brand new row view is needed (inflate the XML).
`onBindViewHolder()` runs when an old row is reused for, say, recording no. 120 (just set new text).

**Why ListAdapter + DiffUtil.** When the list changes we call `submitList(newList)`. DiffUtil compares old and new
lists on a background thread and calls the exact `notifyItemInserted / Changed / Removed` itself, so only the
changed row redraws and it animates. `notifyDataSetChanged()` redraws everything and is a last resort.

**Clicks.** Set once in the ViewHolder constructor, `getBindingAdapterPosition()` gives the row's position.

**Courses grid.** `new GridLayoutManager(context, 2)` for a 2 column grid,
`new StaggeredGridLayoutManager(2, StaggeredGridLayoutManager.VERTICAL)` for cards of different heights.
Only `recyclerView.setLayoutManager(...)` changes. The toolbar button on Courses switches between them.

## Part B: Drawables, styles and themes

| Need | Drawable type | File |
|---|---|---|
| Record button pressed / busy | StateListDrawable (`<selector>`) | `drawable/btn_record_selector.xml`, FAB uses the same states in `color/fab_record_tint.xml` |
| Course card gradient with round corners | GradientDrawable (`<shape>`) | `drawable/course_card_gradient.xml` |
| App logo on every phone | VectorDrawable | `drawable/ic_logo.xml` |
| Lecturer photo | BitmapDrawable made in code | `CourseAdapter.photoFor()` |
| "Uploaded" tick on card | LayerDrawable (`<layer-list>`) | `drawable/course_uploaded_badge.xml` |
| Red dot fades in | TransitionDrawable (`<transition>`) | `drawable/rec_dot_transition.xml` |
| Note bubble that stretches | NinePatchDrawable | `drawable-xhdpi/note_bubble.9.png` |

- In a selector the first matching item wins, so the default item (no state) must be **last**.
- px = dp × dpi / 160. A 48dp logo is 48 px (mdpi), 96 px (xhdpi), 144 px (xxhdpi).
- `RecordingTitle` (20sp, bold, `?attr/colorOnSurface`) and its child `RecordingTitle.Course` (16sp) are in `styles.xml`.
  A value written on the view itself (`android:textSize="16sp"`) beats the style.
- Theme `Theme.LectureRecorder` (parent `Theme.Material3.DayNight.NoActionBar`) is set on `<application>` in the manifest.
- Dark mode: same colour names in `values/colors.xml` (light) and `values-night/colors.xml` (dark).
  Layouts only use `?attr/...` colours, never `#000000`, so text stays readable in dark mode.

## Part C: Material Design

- Brand: teal primary `#006A6A`, coral accent. Raw coral `#FF7F61` on white is only 2.48:1, so text uses the darker
  coral `#9C4130` (6.54:1). White on teal is 6.42:1, onSurface on surface is 16.31:1 (rule is 4.5:1).
- Type: timer `displayLarge` 57sp, card title 16sp, recording title 20sp, paragraph `bodyMedium` 14sp, button `labelLarge` 14sp.
- No dynamic colour: Material You would replace the brand colours with wallpaper colours.
- Components on Record: MaterialToolbar in AppBarLayout, MaterialCardView (2dp elevation), Chips, FloatingActionButton,
  BottomNavigationView, Snackbar "Recording deleted" with UNDO. Spacing is on the 8dp grid (8, 16, 24, 32), all touch
  targets are 48dp or more.
- Snackbar, not Toast: a Snackbar can have an UNDO button, sits above the bottom bar and tells us when it closes
  (then the file is really deleted). A Toast cannot do any of that.

## Part D: Services and background work

| Job | Tool | Why |
|---|---|---|
| Keep recording when locked | Foreground service (type microphone) | Visible notification, Android keeps it alive, mic allowed |
| Upload on Wi-Fi while charging, survive restart | WorkManager | Constraints, saved in a database, retries |
| Load the list while the screen is open | ExecutorService | Short job, just off the main thread |
| Remind at exactly 8:00 AM Monday | AlarmManager | Exact time, even in Doze |
| Pause / resume buttons | Bound service | Screen calls `pause()` / `resume()` through the Binder |
| Delete old uploaded copies daily | WorkManager (PeriodicWorkRequest) | Repeats once a day, battery friendly |

- `RecorderService` is **started** (keeps running without the screen) and **bound** (screen calls its methods).
  It is destroyed only after it is stopped **and** every client has unbound.
- `onStartCommand()` returns `START_NOT_STICKY`: if Android kills it, it should not restart and secretly record again.
- A service runs on the main thread, so MediaRecorder work runs on a single background thread (`ExecutorService`).
- Manifest: `RECORD_AUDIO` (asked at runtime), `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MICROPHONE`,
  `POST_NOTIFICATIONS` (asked at runtime on Android 13+), and `<service android:foregroundServiceType="microphone">`.
- `startForeground(...)` is called straight away in `onStartCommand()` (it must happen within about 5 seconds).
- `UploadWorker.doWork()` returns `success`, `retry` or `failure`. It is a `OneTimeWorkRequest` with
  `NetworkType.UNMETERED` and `setRequiresCharging(true)`, gets the file path through `setInputData()`, uses
  exponential backoff, and `enqueueUniqueWork("upload_" + id, KEEP, ...)` so a recording is never uploaded twice.
  The Recordings screen observes `getWorkInfosByTagLiveData("upload")` and shows the tick when the work succeeds.
- The university cloud is not real here, so the worker copies the file into the app's `files/cloud` folder. A real
  app would send it with an HTTP client inside the same `doWork()`.

## Quick viva answers

- *Why not IntentService?* Deprecated since API 30, and background services get stopped about a minute after the app
  leaves the screen. WorkManager survives restarts and waits for Wi-Fi and charging.
- *What if the foreground service type is missing on Android 14?* `startForeground()` throws
  `MissingForegroundServiceTypeException` and the app crashes.
- *Why START_NOT_STICKY?* A restarted recorder would start in the background without the user, which Android 14 blocks
  for the microphone and which would also be a privacy problem.
- *What does DiffUtil need?* `areItemsTheSame()` (same id) and `areContentsTheSame()` (same data).
