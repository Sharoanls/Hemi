# Getting started

## What you need

- A phone with **Android 10 or newer**. The garage works on its own; the dash needs the rest of this list.
- **Android Auto** on the phone.
- A **Royal Enfield Himalayan 450** with the round TFT (Tripper Dash). REau, which Hemi is built on, was verified only with the Tripper Dash.

## Install

Download the APK from the [download branch](https://github.com/Sharoanls/Hemi/tree/download) on the phone and open it. Android asks you to allow installs from the app you opened it with.
You can also [build it yourself](development.md#build-the-app).

A newer version with the same key installs over the old one and keeps your logs. Export a backup first all the same
(**More → Garage and data → Your data**).

- An APK signed with a different key does not install over an existing Hemi. Export a backup, uninstall the old one, then install and restore.
- If Play Protect blocks the install, its **Got it** button closes the warning. Only go on with an APK that you built or whose source you trust.

## Set it up once

1. **Starting point:** in **More → Garage and data**, search for your area or tap **Use where I am now**. Until you do, every route starts from the
   centre of Bengaluru. It stays on the phone.
2. **Crash alert:** in **Ride**, turn it on, add up to three contacts and tap **Test the alarm**. If Android will not allow text messages, open
   **Settings → Apps → Hemi → ⋮ → Allow restricted settings** and try again.
3. **Backup:** in **More → Garage and data**, choose a folder or Google Drive. Hemi copies your logs there every week.

## Connect to the bike

1. Open Hemi, accept the terms, and allow **location**. It is used to find the dash's Wi-Fi and to start your routes from where you are.
2. In Android Auto's settings, tap **Version** about ten times to turn on developer mode.
3. In Android Auto's **⋮** menu, tap **Start head unit server**. Hemi has a button that opens those settings. The server stops when you tap
   **Turn off** in Hemi and when the phone restarts, so start it again before each ride.
4. Turn the bike's key on.
5. In Hemi, tap **Turn on**. The first time, Android asks to connect to the dash's Wi-Fi: tap **Connect**.
6. When Android Auto and Dash both say they are ready, the picture is on the TFT.

Then open **Permissions** and exclude Hemi from battery optimisation, so that Android does not stop it with the screen off.

To stop, tap **Turn off**.

## If it does not connect

| What you see | What to do |
|---|---|
| Android Auto did not start | Its head unit server is off. Start it again from Android Auto's menu. |
| No "Start head unit server" in the menu | Developer mode is off. Tap **Version** ten times. |
| Dash's Wi-Fi not found | Check the bike's key, the phone's Wi-Fi and location. |
| Another app has the dash | Stop the other app (the Royal Enfield app, for example). Hemi tries again by itself. |
| Hemi never looks for the bike | **Network server** is on. It sends Android Auto to a browser instead of the bike, so turn it off. |
| A VPN warning | Turn the VPN off while you ride. |
| Android Auto does not answer, or no picture | Android **Settings → Apps → Android Auto → Force stop**, then start the server again. |
| It fails just after **Turn off** | Android Auto can take up to a minute to close the last session. Wait; Hemi tries again. |

## Try it without the bike

Turn on **Network server** in the settings. Hemi then shows Android Auto in a browser on the same network, protected by a PIN. Turn it off before you
ride.
