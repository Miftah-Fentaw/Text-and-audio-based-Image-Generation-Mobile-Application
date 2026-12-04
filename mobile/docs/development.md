# Development

How to build, run, test and change the app.

## What you need

- A recent Android Studio. The project uses Android Gradle Plugin 9.5.3, Gradle 9.6.0 and Java 25 to run Gradle. Gradle downloads itself and, if needed, the right Java.
- The Android SDK with platform 37.
- An emulator or a phone with Android 7 (API 24) or newer.

## Run it

1. Open the `mobile/` folder in Android Studio, or the whole repository.
2. Wait for the Gradle sync to finish.
3. Choose a device and press Run.

From a terminal:

```bash
cd mobile
```
```bash
./gradlew :app:installDebug
```

If Gradle can't find Java on a Mac, use the one that comes with Android Studio:

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
```

If it can't find the Android SDK, open the project in Android Studio once. That creates `local.properties` with the path, which stays out of Git.

## Build settings

In `mobile/app/build.gradle.kts`:

| Setting | Value |
| --- | --- |
| Application ID | `com.project.imagegeneration` |
| Version | 1.0 (code 1) |
| Oldest Android | 7.0 (API 24) |
| Target and compile SDK | 37 |
| Java level | 11 |
| Generated code | View binding and `BuildConfig` |
| Release build | Shrinks and optimises `androidx`, `kotlin` and `kotlinx`. The app's own classes are left alone, so Gson can read them. |

There are two build types:

| | Debug | Release |
| --- | --- | --- |
| Request log | One line per request | None |
| `ACCESS_LOCAL_NETWORK` | Yes | No |
| Signed | With the debug key | No, a key has to be set up |

## Connect to a server

The address is `BASE_URL` in `util/Constants.java`.

**Emulator.** Nothing to change. `10.0.2.2` is the computer the emulator runs on. Start the backend there on port 8000, as described in [backend/README.md](../../backend/README.md).

**Phone.** The phone and the computer have to be in the same Wi-Fi network.

1. Find the computer's address in that network, for example `192.168.1.20`.
2. Set `BASE_URL` to `http://192.168.1.20:8000/`. Keep the `/` at the end.
3. Start the backend so that other devices can reach it:
   ```bash
   uvicorn main:app --reload --host 0.0.0.0 --port 8000
   ```

**Android 17 and newer.** Apps need permission to reach devices on the local network. Debug builds ask for it after logging in. If it was refused, requests fail until it is allowed in the phone's settings.

Without a server the app can still be used, except for creating images. The gallery shows what is on the phone.

## Tests

```bash
./gradlew :app:testDebugUnitTest
```

| Test | What it checks |
| --- | --- |
| `IdeaTest` (4) | Search by word, upper and lower case, themes |
| `ImageStyleTest` (2) | The words each style adds |
| `DatesTest` (3) | The date formats the server may send, and unreadable ones |
| `ValidatorsTest` (3) | Emails and password length |
| `PasswordHasherTest` (3) | Right and wrong passwords, salt, damaged hashes |
| `ExampleUnitTest` (1) | Template from Android Studio |

The results are in `app/build/reports/tests/testDebugUnitTest/index.html`.

Android's code checks, and a release build:

```bash
./gradlew :app:lintDebug :app:assembleRelease
```

There are no automatic tests for the screens or for the server code. `ExampleInstrumentedTest` is only the template. [status.md](status.md) lists what was checked by hand.

## Common changes

### Add an idea
1. Put a square drawing in `res/drawable/`, for example `idea_river.xml`.
2. Add `idea_river` (title) and `idea_river_prompt` to `res/values/strings.xml`.
3. Add a line to `LocalIdeaRepository.getIdeas()` with an ID, theme and style. The first six ideas are the ones on Home.

Don't change the ID later. Saved ideas are stored by ID.

### Add a style
Add the name to `strings.xml`, an icon to `res/drawable/`, and a line to the `ImageStyle` enum with the words for the prompt. Home and Create pick it up by themselves.

### Add a theme
Add the name to `strings.xml` and a line to the `Theme` enum. Explore shows a chip for it.

### Add a screen
Create a fragment with a layout, call `Ui.setUpHeader()` for the title bar and open it with `Navigator.from(this).open(new YourFragment())`.

### Use real accounts
Write a class that implements `AuthRepository`, return it from `ServiceLocator.init()`, and send the user's token with each request in `ApiClient`. `LocalAuthRepository` can then be deleted.

### Translate the app
Copy `res/values/strings.xml` to, for example, `res/values-am/strings.xml` and translate it. The messages about server problems are written in Java, in `ImageRepositoryImpl`, `GenerateFromTextUseCase` and `GenerateFromAudioUseCase`. They have to be moved to `strings.xml` first. Layouts support languages that are written from right to left.

### Change the version
Raise `versionCode` by one and set `versionName` in `app/build.gradle.kts`. Settings and About show the name.

## When something doesn't work

| Problem | Likely reason |
| --- | --- |
| "This isn't available on the server yet." | The server runs, but the endpoint doesn't exist. See [api.md](api.md). |
| "Can't reach the server." on the emulator | The backend isn't running on port 8000 |
| "Can't reach the server." on a phone | `BASE_URL` still points to `10.0.2.2`, the Wi-Fi networks differ, or a firewall blocks port 8000 |
| "The server took too long to answer." on Android 17 | The local network permission was refused |
| Images stay empty, but generating works | The phone can't open `image_url`, for example because it contains `localhost` |
| The text looks different from the design | The fonts haven't been downloaded, or the device has no Play services |
| The welcome screen doesn't appear again | It is shown once. Clear the app's storage to start over. This deletes the accounts too. |

## Files that stay out of Git

Build output (`build/`, `.gradle/`), `local.properties`, `.env` files, and Android Studio files that belong to one person. The rules are in the `.gitignore` files. Shared Android Studio settings in `.idea/` are included.
