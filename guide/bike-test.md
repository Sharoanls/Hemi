# Check it on the bike

Hemi was tested on an Android emulator, not on a motorcycle. Do this once with a new version, parked first and then on a short ride on roads you know.

## Before you update

1. In the old version, go to **More → Garage and data → Your data** and export a backup.
2. Install the new APK over the old one. Your logs should still be there.

## Parked, key on

| Do this | You should see |
|---|---|
| **More → Garage and data → Starting point**: set where you start from | Routes show distances from there |
| Turn the bike on, tap **Turn on** | Android Auto and Dash both ready, the picture on the TFT |
| Look at the TFT while Android Auto starts | The orange sunrise with your next ride, not a black screen |
| Open **Ride** | It is already recording (**Record with the dash** is on) |
| Turn **Crash alert** on, add a contact, tap **Test the alarm** | A loud alarm and a countdown. Nobody is messaged |
| Tap **Test the alarm** and lock the phone at once | The alarm stays, over the lock screen |
| **Garage and data → Automatic backup**: choose a folder or Google Drive | "Last copy" shows today |

If Android will not allow text messages: **Settings → Apps → Hemi → ⋮ → Allow restricted settings**, then allow SMS.

## A short ride, 10 to 20 km

Put the phone where you normally carry it. Do not touch it while riding.

| Afterwards, check | Good |
|---|---|
| Distance against the trip meter | Within about 3% |
| The track on the map | Follows the road, no long straight jumps |
| **Add your ride** in the Cockpit | One ride, with the right time |
| The crash alert | Did not ring on speed breakers or potholes. If it did, set **How hard a knock wakes it** to **Hard** |
| Battery used | Write it down, to compare with the next version |

## With a friend

Start a group, share the code, and check that you see each other on the map while one of you rides around the block.

## If something is wrong

Write down the time, what you did and what you saw, and open an issue in this repository. Hemi's log is in **Settings → Debug**; read it before you
share it.
