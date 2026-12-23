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
| `app/src/main/java/com/himalayan450/garage/` | The garage's activity, its bridge to the page, and the widgets |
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

**`garage.json`**, written by the garage: average mileage, tank size, fuel left, next ride and ladder progress. The main screen and the TFT face read it.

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
| `version()` | The garage's version |

The same page opens in an ordinary browser, without the dash and the widgets.

## Garage data

The logs are JSON in the page's `localStorage`, under `h450-garage-v1`. A backup is that object plus `app` and `exported`.

| Key | Holds |
|---|---|
| `bike` | Name, registration, odometer, petrol price, home base, tank, reserve |
| `fuel` | Fill-ups: date, odometer, litres, price, full or part |
| `rides` | Distance, minutes, terrain, highest point, conditions |
| `skills` | Level, practice count and note for each skill |
| `trips` | Wishlist and ridden marks for each route |
| `myroutes` | Routes you added, with their road line |
| `docs`, `kit` | Papers and checklists |

## What leaves the phone

There is no Hemi account or server. The logs stay on the phone.

| Service | When | What it receives |
|---|---|---|
| Wikipedia, Wikimedia Commons | You add a route | The place name |
| Nominatim (OpenStreetMap) | You add a route | The place and stop names |
| OSRM | You add or replan a route | Coordinates of your home base, stops and destination |
| Open-Meteo | A widget shows the next ride's weather | The destination's coordinates |
| Google Maps | You tap **Navigate** | The route |

If you set `CITIES.Home` to your real address, OSRM receives it when you plan a route.

The projection has its own connections (weather by rounded position, a daily check for a new version), described in
[REau's privacy page](https://murkiriel.github.io/reau/en/privacy.html).
