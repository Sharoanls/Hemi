<h1>Hemi</h1>

One Android app for a Royal Enfield Himalayan 450: Android Auto on the bike's round TFT, and a garage for everything around the ride.

Hemi 5.0 is a **modified version of [REau](https://github.com/Murkiriel/reau) 0.4.1** by Murkiriel, made by
[Sharoan Luke Shibu](https://github.com/Sharoanls). It is free software under the [GNU AGPL v3.0](LICENSE), like REau. What was changed, and every
project it stands on, is in [NOTICE](NOTICE). REau's author did not make Hemi and does not answer for it.

<p>
  <img src="guide/img/home.jpg" width="190" alt="Hemi's main screen">
  <img src="guide/img/cockpit.jpg" width="190" alt="Cockpit">
  <img src="guide/img/bike.jpg" width="190" alt="The Himalayan in 3D">
  <img src="guide/img/route-map.jpg" width="190" alt="An animated road map">
</p>

* **Dash:** REau's projection, unchanged: map, turns, music, calls, joystick, info ring, lock mode. On top of it, a new look, a live dial, and a face
  on the bike's TFT while Android Auto starts.
* **Garage:** fuel log, rides, skills, routes, the dream ladder, a 3D Himalayan to take apart and ride, and three home-screen widgets.
* **Together:** the range the bike gives goes to the garage and the widgets, and the time the dash was connected becomes a ride to log.

<h2>Documentation</h2>

* [Getting started](guide/getting-started.md): install it, connect it to the bike, fix a connection that fails
* [User guide](guide/user-guide.md): every screen and widget, and how the numbers are worked out
* [How it works](guide/architecture.md): the two halves, the data format, and what leaves the phone
* [Building and changing it](guide/development.md): build, sign, test, add routes and skills

Build it with JDK 21 and the Android SDK: `./gradlew :app:assembleRelease -PreauDebugSigned=true`. The 3D bike's source is in `garage3d/`
(`npm install && npm run build`). Hemi is not affiliated with Royal Enfield, Google or REau.

The built-in routes start from the centre of Bengaluru, and their distances are approximate.
Change `CITIES.Home` in `app/src/main/assets/www/index.html` to start from your own place.

---

What follows is REau's own README.

<p align="center">
  <img src="docs/assets/logo.svg" width="96" alt="REau logo">
</p>

<h1 align="center">REau</h1>

<p align="center">
  <b>Your phone's own Android Auto on the motorcycle's TFT dash, over the dash's Wi-Fi, with the phone screen off.</b>
</p>

<p align="center">
  <a href="https://github.com/Murkiriel/reau/releases/latest"><img src="https://img.shields.io/github/v/release/Murkiriel/reau?label=download&color=E1AD01" alt="Latest release"></a>
  <img src="https://img.shields.io/badge/Android-10%2B-3DDC84" alt="Android 10 or newer">
  <img src="https://img.shields.io/badge/license-AGPL--3.0-blue" alt="AGPL-3.0">
  <img src="https://img.shields.io/badge/languages-EN%20%C2%B7%20PT%20%C2%B7%20ES%20%C2%B7%20HI-555" alt="English, Portuguese, Spanish, Hindi">
</p>

<p align="center">
  <a href="https://murkiriel.github.io/reau/en/"><b>Website</b></a> ·
  <a href="https://github.com/Murkiriel/reau/releases/latest"><b>Download the APK</b></a> ·
  <a href="README.pt-br.md">Português</a> ·
  <a href="README.es.md">Español</a>
</p>

<p align="center">
  <img src="docs/assets/img/dash_route.jpg" height="320" alt="Navigation with the maneuver ring on the dash">
  &nbsp;
  <img src="docs/assets/img/hero_painel_menu.jpg" height="320" alt="Android Auto's apps menu on the dash at night">
</p>

REau draws no map of its own: it repeats on the dash what the navigation app (Waze, Google Maps) draws in Android Auto, and sends the dash the maneuver, the distance, the music, the calls and the weather for its own cards.

> **Compatibility:** verified only with the **Tripper Dash**; on another dash nothing is guaranteed. REau is an independent project, not affiliated with or endorsed by Royal Enfield, Google, Waze or Meta.

## On the phone

<table>
  <tr>
    <th>Streaming</th>
    <th>Lock mode</th>
    <th>Joystick</th>
  </tr>
  <tr>
    <td><img src="docs/assets/img/streaming_en.jpg" width="240" alt="REau streaming: Android Auto active, dash ready"></td>
    <td><img src="docs/assets/img/lock_screen_en.jpg" width="240" alt="REau's own lock screen"></td>
    <td><img src="docs/assets/img/joystick_map_en.jpg" width="240" alt="What each joystick direction does on the map"></td>
  </tr>
  <tr>
    <th>Weather and info ring</th>
    <th>Settings</th>
    <th>Tips</th>
  </tr>
  <tr>
    <td><img src="docs/assets/img/weather_en.jpg" width="240" alt="Weather cards"></td>
    <td><img src="docs/assets/img/settings_en.jpg" width="240" alt="Settings"></td>
    <td><img src="docs/assets/img/tips_en.jpg" width="240" alt="Tips page"></td>
  </tr>
</table>

## What it does

- 🗺️ **Android Auto on the dash**, with a fit for navigation apps and another for the other screens.
- 🧭 **Maneuver, distance, arrival time** and time left, on the dash's own cards.
- 🎵 **Music and calls**: song, artist and buttons on the dash; answer and hang up with the joystick.
- 🕹️ **Handlebar joystick** for the map, the menu, music, calls and Gemini.
- 🌦️ **Info ring**: rain, wind, UV, air quality, the sun, battery, signal and GPS.
- 🔒 **Lock mode of its own**, so the phone can ride in the pocket with the screen off.
- 🌐 Portuguese, English, Spanish and Hindi.

## Getting started

1. A phone with **Android 10 or newer** and **Android Auto**.
2. Turn on Android Auto's developer mode and its **head unit server** (REau opens that screen for you).
3. Install the APK from [Releases](https://github.com/Murkiriel/reau/releases/latest), tap **Turn on** and pick the dash's Wi-Fi.

The step-by-step guide, with pictures, is on the [website](https://murkiriel.github.io/reau/en/).

## Privacy

No account, no ads, no data collection. The **"REau and your data"** screen says what stays on the phone and what leaves it.

## License

Free software under the **GNU AGPL v3.0** ([LICENSE](LICENSE)); credits in [NOTICE](NOTICE).
Changes in [CHANGELOG.md](CHANGELOG.md) · how to help in [CONTRIBUTING.md](CONTRIBUTING.md) · [terms of use](TERMS_OF_USE.md).

<sub>Do not handle the phone while riding. Royal Enfield, Tripper, Android Auto and Waze belong to their owners.</sub>
