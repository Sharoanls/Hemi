# Building and changing it

## Build the app

You need JDK 21 and the Android SDK. Tell Gradle where the SDK is with `ANDROID_HOME`, or with `sdk.dir=...` in `local.properties`.

```
./gradlew :app:assembleRelease -PreauDebugSigned=true
```

The APK is `app/build/outputs/apk/release/app-release.apk`, signed with your computer's debug key. That is enough for your own phone.

### Sign with your own key

Create a key once, and keep it and its passwords outside the repository:

```
keytool -genkeypair -v -keystore my.jks -alias hemi -keyalg RSA -keysize 4096 -validity 10000
```

Then set these variables and build without `-PreauDebugSigned`:

| Variable | Value |
|---|---|
| `REAU_KEYSTORE` | Absolute path of the `.jks` |
| `REAU_KEY_ALIAS` | `hemi` |
| `REAU_KEYSTORE_PASSWORD` | The keystore's password |
| `REAU_KEY_PASSWORD` | The key's password |

Android installs an update only when it has the same key as the installed app. Back the key up: without it you cannot update your own installs.

## Test

```
./gradlew :app:testDebugUnitTest
./gradlew :app:detekt :app:lintDebug
```

`.github/workflows/` has REau's automatic checks, some on a schedule. They were written for REau's repository and have not been adapted to this one; turn
them off in the repository's **Actions** tab if you do not want them. [CONTRIBUTING.md](../CONTRIBUTING.md) is also REau's.

## Change the garage

Everything is in `app/src/main/assets/www/index.html`, with no build step. Open it in a browser to see your change, then rebuild the APK.

| To change | Edit |
|---|---|
| Your starting point | `CITIES.Home`, as `[latitude, longitude]` |
| A skill | `SK`: id, track, tier 1–4, name, what it is, how to practise, tip |
| The dream ladder | `RUNGS`: kilometres, level and skills (1–3) for each rung |
| Levels and terrain XP | `LEVELS`, `TMULT` |
| Checklists | `KIT` |
| A built-in destination | `DESTS`, with its road in `ROUTES`, its photo in `img/` and the photo's credit in `CREDITS` |

`CITIES.Home` affects the routes you add. The built-in lines in `ROUTES` are stored, so they stay as they are.

Do not commit your home address to a public repository.

## Change the 3D bike

```
cd garage3d
npm install
npm run build
```

This rebuilds `app/src/main/assets/www/js/bike3d.js` from `src/bike3d.js`.

## Release a version

Set Hemi's version in `app/build.gradle.kts`, next to `reauBaseVersion`. The version code must go up each time, or Android refuses the update.

## Licence

Hemi is under the [GNU AGPL v3.0](../LICENSE), because REau is. If you share an APK, you must also offer its source under the same licence and keep
[NOTICE](../NOTICE) and the credits. Photos have their own licences, listed in the garage's credits.
