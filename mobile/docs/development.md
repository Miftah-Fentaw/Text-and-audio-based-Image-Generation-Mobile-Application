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
| Application ID | `media.mint.app` |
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

## Sign in

The app signs in with Google, and Supabase turns that into an account. The Mint server checks Supabase's tokens. All of the settings go in `mobile/local.properties`, which stays out of Git, and the build copies them into `BuildConfig`:

```properties
supabase.url=https://your-project-ref.supabase.co
supabase.anonKey=eyJ…
google.webClientId=1234567890-abc123.apps.googleusercontent.com
api.baseUrl=http://192.168.1.20:8000/
```

| Key | Where it comes from | Without it |
| --- | --- | --- |
| `supabase.url`, `supabase.anonKey` | Supabase › Project Settings › API. The anon key is meant to be in apps. | Only [the test user](#the-test-user) can sign in |
| `google.webClientId` | Google Cloud, below | Continue with Google says that sign in isn't set up |
| `api.baseUrl` | Your computer's address, see [Connect to a server](#connect-to-a-server) | `http://10.0.2.2:8000/`, the computer the emulator runs on. Debug builds also look for the server themselves. |

Build again after changing them.

### Google

1. In the Google Cloud console, open **APIs & Services › Credentials** for your project, and set up the OAuth consent screen if it asks.
2. Create an OAuth client of type **Android**: package `media.mint.app`, and the SHA-1 of the key the app is signed with. For debug builds, `./gradlew :app:signingReport` prints it. A client made for the app's old package, `com.project.imagegeneration`, doesn't work for Mint.
3. Create an OAuth client of type **Web application**. Its client ID is `google.webClientId`.
4. In Supabase, open **Authentication › Sign In / Providers › Google**, turn it on, and add the same Web client ID to its client IDs.

### The test user

Debug builds also show **Continue as test user**. It needs nothing set up: no Supabase, no Google, and no server address. Start the backend and tap it.

- The app makes a random key the first time and sends it to the server's `POST /api/test-sign-in` (see [api.md](api.md#test-sign-in)). The server makes a test user for that key and signs it in itself.
- The same key is the same test user, so signing out and back in finds its images again. Clearing the app's storage or uninstalling makes a new one.
- The server allows it while `TEST_SIGN_IN_ENABLED` is on in `backend/.env`. It is on by default while `DEBUG` is. Turn it off on any server other people can reach.
- Release builds never show the button.

For Sign in with Google, the backend needs the same Supabase project's URL in its `SUPABASE_URL`. See [backend/README.md](../../backend/README.md#supabase-sign-in).

## Connect to a server

The address is `api.baseUrl` in `local.properties`, which becomes `BuildConfig.BASE_URL`. Settings › Server address can change it on one phone without building again.

**Debug builds find it themselves.** The build lists the addresses this computer has on its networks, as `BuildConfig.DEV_SERVERS`. When the app starts, and before a test sign-in, `DevServer` checks the address in use. When that doesn't answer, it tries all of the listed ones and keeps the first that answers as the server. A phone on the same Wi-Fi, or on the computer's hotspot, needs nothing set, as long as the server runs with `--host 0.0.0.0`. Build again after the computer moves to another network. Release builds don't look.

**Emulator.** Nothing to change. `10.0.2.2` is the computer the emulator runs on. Start the backend there on port 8000, as described in [backend/README.md](../../backend/README.md).

**Phone, by hand.** For a release build, or when the search above doesn't find it. The phone and the computer have to be in the same Wi-Fi network.

1. Find the computer's address in that network, for example `192.168.1.20`.
2. Set `api.baseUrl` to `http://192.168.1.20:8000/` and build again, or type that in Settings › Server address on the phone.
3. Start the backend so that other devices can reach it:
   ```bash
   uvicorn main:app --reload --host 0.0.0.0 --port 8000
   ```

**Android 17 and newer.** Apps need permission to reach devices on the local network. Debug builds ask for it after signing in, or before Continue as test user. If it was refused, requests fail until it is allowed in the phone's settings.

Without a server the app can't sign in or create images. Once signed in, the gallery shows the copy kept on the phone until the server answers again.

## Tests

```bash
./gradlew :app:testDebugUnitTest
```

| Test | What it checks |
| --- | --- |
| `IdeaTest` (4) | Search by word, upper and lower case, themes |
| `ImageStyleTest` (2) | The words each style adds |
| `DatesTest` (3) | The date formats the server may send, and unreadable ones |
| `PromptBuilderTest` (3) | How Build a prompt joins the chosen words |
| `PromptsGroupTest` (2) | Your prompts counts the same prompt once, newest first |
| `DailyIdeasTest` (3) | Prompt of the day: every idea before a repeat, never the same two days running, the day starts at local midnight |
| `CreationStatsTest` (3) | Your stats: counts, the last 7 days, days in a row, top styles and words |
| `ModelCatalogTest` (4) | Which model is used when the chosen one is gone, and the shapes a model makes |
| `SharingTest` (5) | Heart counts, using someone's prompt, making an image again, sharing a gallery image |
| `MappersTest` (7) | Reading the server's JSON: history, Explore, Activity, reported images, models, the user, and what the app sends |
| `DevServerTest` (2) | How debug builds read the computer's addresses and know the server's health check |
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

### Add an image model
Models are listed by the server, so the app needs no change. Add a line to `backend/ai/catalog.py`, with a function in `backend/ai/providers.py` if the provider is new, and restart the server.

### Translate the app
Copy `res/values/strings.xml` to, for example, `res/values-am/strings.xml` and translate it. The messages about server problems are written in Java, in `ImageRepositoryImpl`, `GenerateFromTextUseCase` and `GenerateFromAudioUseCase`. They have to be moved to `strings.xml` first. Layouts support languages that are written from right to left.

### Change the version
Raise `versionCode` by one and set `versionName` in `app/build.gradle.kts`. Settings and About show the name.

## When something doesn't work

| Problem | Likely reason |
| --- | --- |
| "This isn't available on the server yet." | The server runs, but the endpoint doesn't exist. See [api.md](api.md). |
| "Can't reach the server." on the emulator | The backend isn't running on port 8000 |
| "Can't reach the server." on a phone | The server wasn't started with `--host 0.0.0.0`, the phone is on another network, the computer is on a network it wasn't on when the app was built, or a firewall blocks port 8000 |
| "Sign in isn't set up in this build." | `supabase.url` or `supabase.anonKey` is missing from `local.properties` |
| "You signed in, but the server didn't accept it" | The backend's `SUPABASE_URL` is empty or names another Supabase project |
| "This server has test sign-in turned off." | `TEST_SIGN_IN_ENABLED=false` in `backend/.env` |
| "Can't reach the server at …" after Continue as test user | As for "Can't reach the server." above. The message names the address it tried last. |
| No models to pick | The backend has no provider keys. Set one, or `DEMO_MODEL_ENABLED=true` for test pictures. |
| "The server took too long to answer." on Android 17 | The local network permission was refused |
| Images stay empty, but generating works | Without Cloudinary the server links to itself; the phone has to reach the same address the app uses |
| The text looks different from the design | The fonts haven't been downloaded, or the device has no Play services |
| The welcome screen doesn't appear again | It is shown once. Clear the app's storage to start over. This signs you out too. |

## Files that stay out of Git

Build output (`build/`, `.gradle/`), `local.properties`, `.env` files, and Android Studio files that belong to one person. The rules are in the `.gitignore` files. Shared Android Studio settings in `.idea/` are included.
