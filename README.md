<p align="center">
  <img src="docs/play-store/graphics/feature-graphic-1024x500.png" alt="My Vehicle Service Book" width="640">
</p>

# 🏍️ My Vehicle Service Book

A simple, fully offline Android app to track service and maintenance for your bikes and scooty: oil changes, general services, part changes, repairs and costs, with reminders when something is due.

No internet, no login. Your data stays on your phone.

## Features

### 🏠 Home
- One card per vehicle with current km, last oil change, next oil change due (km and date) and last general service
- Status colours: 🟢 OK, 🟠 due soon, 🔴 overdue
- A warning banner at the top when anything is due or overdue

### 🔧 Add / edit service records
- Service types: Oil Change, General Service, Accessory or Part Change, Repair, Other
- Date picker (shown as DD-MM-YYYY, defaults to today)
- Odometer check: a record's km can't be lower than an earlier record, with a friendly error message
- Part names as chips, with quick suggestions (Engine oil, Brake pad, Chain sprocket kit, Battery, Tyres, Spark plug and more)
- Cost in ₹, shop / mechanic name and notes
- Edit or delete records (asks before deleting)
- Saving a record with a higher km updates the vehicle's current km

### 🧾 Vehicle details
- Full service history, newest first, with filters by service type
- "Update current km" button
- Total spent: all time and this year
- List of parts changed, with date and km

### 🔔 Reminders
- Per vehicle: oil change every 2500 km or 3 months, general service every 5000 km or 6 months (you can change these)
- Whichever comes first, km or date, decides when it's due
- "Due soon" means within 200 km or 7 days (you can change this too)
- Daily background check that shows a notification when something is due
- Optional weekly "Update your vehicle km" reminder
- Asks for notification permission on Android 13 and newer

### 💾 Backup & restore
- Export all data as a JSON file using the Android file picker
- Import a JSON backup, choosing to replace or merge with your current data
- Export your service history as a CSV file for Excel or Google Sheets
- Shows the date of your last backup

### ⚙️ Settings
- Light, Dark or System theme
- Add, edit and delete vehicles
- Reminder settings, backup & restore, and an About screen

## Tech stack

| Area | Library |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose, Material 3 |
| Architecture | MVVM (ViewModel + Repository) |
| Database | Room |
| Background work | WorkManager |
| Navigation | Navigation Compose |
| Build | Gradle Kotlin DSL with a version catalog |
| Tests | JUnit (due-date / due-km logic and km checks) |

- **Min SDK:** 24 (Android 7.0)
- **Target SDK:** 36

## Build it yourself

### Requirements
- JDK 17
- Android SDK with platform 36 and build-tools 35 (Android Studio installs these for you)

### Steps

```bash
git clone https://github.com/SETHU0010/my-vehicle-service-book.git
cd my-vehicle-service-book
```

If you're not using Android Studio, create a `local.properties` file that points to your SDK:

```properties
sdk.dir=C\:\\path\\to\\Android\\sdk
```

Build the debug APK:

```bash
# Windows
gradlew.bat assembleDebug

# macOS / Linux
./gradlew assembleDebug
```

The APK is created at `app/build/outputs/apk/debug/app-debug.apk`.

Run the unit tests:

```bash
gradlew.bat testDebugUnitTest
```

### Release build (Google Play)

See [docs/play-store/DEPLOY.md](docs/play-store/DEPLOY.md) for creating an upload key, building `app-release.aab` and publishing on Google Play. Store listing text is in [docs/play-store/listing.md](docs/play-store/listing.md).

## Install the debug APK on your phone

1. Copy `app-debug.apk` to your phone (USB cable, Google Drive, WhatsApp and so on).
2. Open the file on your phone.
3. If Android blocks it, tap **Settings**, turn on **Allow from this source**, then go back.
4. Tap **Install**. If Play Protect warns you, tap **More details → Install anyway**.
5. Open the app and allow notifications when it asks.

## Project structure

```
app/src/main/java/com/sethu/vehicleservice/
├── data/        Room entities, DAOs, database, repositories, backup
├── domain/      Due-date / due-km calculation and km checks
├── reminders/   WorkManager workers, notifications, scheduling
├── ui/          Compose screens, view models, theme, navigation
└── util/        Date, km and ₹ formatting
docs/play-store/ Play Store guide, listing text and graphics
```

## Privacy

The app collects no data. See [PRIVACY.md](PRIVACY.md).

## Feedback

Have an idea or found a bug? [Open an issue](https://github.com/SETHU0010/my-vehicle-service-book/issues), or reach out to me on LinkedIn.
