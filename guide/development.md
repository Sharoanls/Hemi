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

The release has the 64-bit and 32-bit ARM libraries that phones use. For an emulator, add `-PhemiX86`.

## Test

```
./gradlew :app:testDebugUnitTest
./gradlew :app:detekt :app:lintDebug
```

The unit tests take about ten minutes: some replay a connection to the dash in real time. `com.himalayan450.garage` has the ones for recorded rides, the
crash alert and group rides. The tests in `androidTest` are REau's and expect its four languages, which Hemi does not build in.

What no test here covers: the real motorcycle, a real fall, and photos of real pumps. [Check it on the bike](bike-test.md) after each change to those.

`.github/workflows/` has REau's automatic checks, some on a schedule. They were written for REau's repository and have not been adapted to this one; turn
them off in the repository's **Actions** tab if you do not want them. [CONTRIBUTING.md](../CONTRIBUTING.md) is also REau's.

## Change the garage

Everything is in `app/src/main/assets/www/index.html`, with no build step. Open it in a browser to see your change, then rebuild the APK.

| To change | Edit |
|---|---|
| A skill | `SK`: id, track, tier 1–4, name, what it is, how to practise, tip |
| The dream ladder | `RUNGS`: kilometres, level and skills (1–3) for each rung |
| Levels and terrain XP | `LEVELS`, `TMULT` |
| Checklists | `KIT` |
| A built-in destination | `DESTS`, with its road in `ROUTES`, its photo in `img/` and the photo's credit in `CREDITS` |

The roads in `ROUTES` start from the centre of Bengaluru. A rider who sets a starting point gets them measured again, on the phone.

Do not commit your home address to a public repository.

## Change the 3D bike

```
cd garage3d
npm install
npm run build
```

This rebuilds `app/src/main/assets/www/js/bike3d.js` from `src/bike3d.js`.

## Release a version

1. Set Hemi's version in `app/build.gradle.kts`, next to `reauBaseVersion`. The version code must go up each time, or Android refuses the update.
2. Build with your own key.
3. Publish a GitHub release with the tag `v` and the version, for example `v6.0.0`, and attach the APK.

Installed copies look at this repository's latest release once a day and tell the rider about a newer one. They can only see it if the repository is
public.

## Licence

Hemi is under the [GNU AGPL v3.0](../LICENSE), because REau is. If you share an APK, you must also offer its source under the same licence and keep
[NOTICE](../NOTICE) and the credits. Photos have their own licences, listed in the garage's credits.
