# How it works

Hemi is one APK (`com.himalayan450.garage`) with two halves in separate processes, so a fault in the garage does not stop the picture on the dash.

```mermaid
flowchart LR
  AA[Android Auto] -->|video, audio| P
  subgraph Phone
    P["Projection (main process)<br/>com.reau.app"]
    G["Garage (:garage process)<br/>WebView, com.himalayan450.garage"]
    W[Home-screen widgets]
    P -->|hemi/dash.json| G
    G -->|hemi/garage.json| P
    P -.->|DashSync broadcast| W
    G --> W
  end
  P <-->|Wi-Fi| D[Bike's TFT]
```

## Where things are

| Path | What it holds |
|---|---|
| `app/src/main/java/com/reau/app/` | REau: Android Auto's receiver, the dash's protocol, video, joystick, settings |
| `app/src/main/java/com/reau/app/hemi/` | Hemi's additions to that process |
| `app/src/main/java/com/himalayan450/garage/` | The garage's activity, its bridge to the page, the widgets, and the ride service |
| `app/src/main/assets/www/` | The garage itself: `index.html`, photos, fonts, the built 3D bike |
| `garage3d/` | Source of the 3D bike (three.js) |
| `docs/` | REau's website, kept as it was |
| `scripts/`, `bench/`, `macrobenchmark/` | REau's tools |

Hemi's own files in the projection:

| File | Job |
|---|---|
| `HemiLink.kt` | Writes what the bike said, reads what the garage said |
| `RideSpans.kt` | Joins the dash's connections into rides |
| `HanleFace.kt` | Draws the TFT's face while Android Auto starts |
| `RideDial.kt` | The dial on the main screen |
| `HemiHome.kt` | The garage cards, the shortcuts and the bottom bar |

And in the garage's process, new in 6.0:

| File | Job |
|---|---|
| `RideService` | Foreground service: records the ride, watches for a crash, shares the place with the group |
| `RideTrack` | GPS fixes to distance, time and height |
| `CrashDetector`, `SensorClock` | Tells a crash from a pothole; when each reading was really taken |
| `CrashActivity` | The countdown over the lock screen |
| `GroupRide`, `GroupCrypt`, `Mqtt` | The group's messages, their encryption, the connection to the relays |
| `OfflineMaps` | Saves a route's map tiles and serves them to the page |
| `PumpReader`, `ScanTask` | Reads the text in a photo with two small models (ONNX Runtime) |
| `Backup` | The weekly copy |

`RideTrack`, `CrashDetector`, `SensorClock`, `GroupCrypt` and `Mqtt` have no Android in them, so they are tested on the JVM.

## The two shared files

Both are in the app's private storage, under `files/hemi/`. Each has a single writer and is replaced whole (`AtomicFile`).

**`dash.json`**, written by the projection:

| Field | Meaning |
|---|---|
| `v`, `ts` | Format version, time written (ms) |
| `link` | `off`, `connecting`, `ready` or `problem` |
| `aa` | Android Auto: `off`, `connecting` or `ready` |
| `rangeKm`, `rangeAt` | Range the bike reported (message `0C07`) and when |
| `lowFuel` | Low-fuel light (message `0C05`) |
| `rides` | The last 10 connections, as `{start, last}` |

It is saved at most once a minute, unless the connection or the low-fuel light changes. The widgets are redrawn when the bike connects or
disconnects, when that light changes, and every 5 km of range.

**`garage.json`**, written by the garage: average mileage, tank size, fuel left, next ride, ladder progress and whether the dash starts a recording. The main screen and the TFT face read it.

Hemi asks the bike for nothing extra. It reads what REau already receives.

## The page and Android

The garage is a web page in a WebView. It reaches Android through `window.AndroidApp` (`Bridge.java`):

| Method | Job |
|---|---|
| `saveFile`, `saveBase64` | Save an export or a picture |
| `syncWidget(json)` | Send the summary the widgets and `garage.json` use |
| `takePending()` | Collect what was logged on the widgets |
| `dashState()` | Read `dash.json` |
| `openDash()` | Go to the main screen |
| `ride`, `rideState`, `rideList`, `rideTrack`, `rideTaken` | Start and end a ride, what it shows now, the finished ones |
| `safety`, `setSafety` | The crash alert's settings and contacts |
| `newCode`, `goodCode` | A group's code |
| `saveMap`, `mapState`, `cancelMap`, `deleteMap` | Maps kept on the phone |
| `scan(camera)` | Read a photo of a pump or a bill |
| `backupData`, `backupState`, `chooseBackup`, `backupNow`, `backupOff` | The automatic backup |
| `allowed`, `ask`, `whereAmI`, `share` | Permissions, the place now, Android's share window |
| `version()` | The garage's version |

The same page opens in an ordinary browser, without the dash and the widgets.

## Garage data

The logs are JSON in the page's `localStorage`, under `h450-garage-v1`. A backup is that object plus `app` and `exported`.

| Key | Holds |
|---|---|
| `bike` | Name, registration, odometer, petrol price, tank, reserve, starting point (`homeName`, `homeLL`; `homeAuto` is false when it does not follow the phone) |
| `hr` | The built-in routes from your starting point: `t` has the kilometres and hours of all, `r` the whole road of those measured or opened |
| `fuel` | Fill-ups: date, odometer, litres, price, full or part |
| `rides` | Distance, minutes, terrain, highest point, conditions |
| `skills` | Level, practice count and note for each skill |
| `trips` | Wishlist and ridden marks for each route |
| `myroutes` | Routes you added, with their road line |
| `pumps` | The pumps found on each route |
| `docs`, `kit` | Papers and checklists |

Recorded tracks are not in that object: they are in `files/hemi/rides/`, a `.csv` of points and a `.json` of totals for each ride. The crash contacts
are in the app's private settings, and are not part of a backup.

## What leaves the phone

There is no Hemi account or server. The logs stay on the phone.

| Service | When | What it receives |
|---|---|---|
| OpenFreeMap | A map is shown or saved, or you look for fuel stops | Which map squares you are looking at |
| OSRM | You open Hemi more than 1 km from the last place (if routes follow you), set your starting point, add a route or look for fuel stops | Coordinates of your starting point (to about 100 m when it follows you), stops and destination |
| Nominatim (OpenStreetMap) | You search for a place, or routes follow you to a new one | The words you typed, or the point (to about 100 m) to get its name |
| Wikipedia, Wikimedia Commons | You add a route | The place name |
| Open-Meteo | A widget shows the next ride's weather | The destination's coordinates |
| EMQX and HiveMQ relays | You are in a group | Your name, place and speed, encrypted. They see your phone's address and that a group exists, not who or where |
| Your contacts, by text message | The crash alert is not answered | Your name and a map link |
| Google Drive or another app | You chose it for the backup | The backup file |
| Google Maps | You tap **Navigate** | The route |
| GitHub | Once a day, or when you check for updates | Nothing about you |

Photos of a pump or a bill are read on the phone and go nowhere.

The projection has its own connections (weather by rounded position), described in
[REau's privacy page](https://murkiriel.github.io/reau/en/privacy.html).
