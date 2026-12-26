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

The app signs in with Google, and Supabase turns that into an account. The Mint server checks Supabase's tokens. All of the settings go in `mobile/.env`, like the server's `backend/.env`. It stays out of Git, and the build copies it into `BuildConfig`. Copy [`.env.example`](../.env.example) to start:

```bash
cp .env.example .env
```

```properties
SUPABASE_URL=https://your-project-ref.supabase.co
SUPABASE_ANON_KEY=eyJ…
GOOGLE_WEB_CLIENT_ID=1234567890-abc123.apps.googleusercontent.com
API_BASE_URL=http://192.168.1.20:8000/
```

| Key | Where it comes from | Without it |
| --- | --- | --- |
| `SUPABASE_URL`, `SUPABASE_ANON_KEY` | Supabase › Project Settings › API, the same project as `backend/.env`. The anon key is meant to be in apps; the service role key never is. | No one can sign in: Continue with Google says that sign in isn't set up |
| `GOOGLE_WEB_CLIENT_ID` | Google Cloud, below | Continue with Google says that sign in isn't set up |
| `API_BASE_URL` | Your computer's address, see [Connect to a server](#connect-to-a-server) | `http://10.0.2.2:8000/`, the computer the emulator runs on. Debug builds also look for the server themselves. |

One `KEY=value` a line, and lines starting with `#` are comments. A variable with the same name set in the environment, for example on a build server, wins over the file.

Build again after changing them.

### Google

1. In the Google Cloud console, open **APIs & Services › Credentials** for your project, and set up the OAuth consent screen if it asks.
2. Create an OAuth client of type **Android**: package `media.mint.app`, and the SHA-1 of the key the app is signed with. For debug builds, `./gradlew :app:signingReport` prints it. A client made for the app's old package, `com.project.imagegeneration`, doesn't work for Mint.
3. Create an OAuth client of type **Web application**. Its client ID is `GOOGLE_WEB_CLIENT_ID`.
4. In Supabase, open **Authentication › Sign In / Providers › Google**, turn it on, and add the same Web client ID to its client IDs. Leave anonymous sign-ins off; the server refuses them.

Google is the only way in, in debug and release builds alike. The backend needs the same Supabase project's URL in its `SUPABASE_URL`. See [backend/README.md](../../backend/README.md#supabase-sign-in).

## Connect to a server

The address is `API_BASE_URL` in `.env`, which becomes `BuildConfig.BASE_URL`. Settings › Server address can change it on one phone without building again.

**Debug builds find it themselves.** The build lists the addresses this computer has on its networks, as `BuildConfig.DEV_SERVERS`. When the app is opened, or the phone joins another network, `DevServer` checks the address in use. When that doesn't answer, it tries all of the listed ones and keeps the first that answers as the server. A phone on the same Wi-Fi, or on the computer's hotspot, needs nothing set, as long as the server runs with `--host 0.0.0.0`. Build again after the computer moves to another network. Release builds don't look.

**Emulator.** Nothing to change. `10.0.2.2` is the computer the emulator runs on. Start the backend there on port 8000, as described in [backend/README.md](../../backend/README.md).

**Phone, by hand.** For a release build, or when the search above doesn't find it. The phone and the computer have to be in the same Wi-Fi network.

1. Find the computer's address in that network, for example `192.168.1.20`.
2. Set `API_BASE_URL` to `http://192.168.1.20:8000/` in `.env` and build again, or type that in Settings › Server address on the phone.
3. Start the backend so that other devices can reach it:
   ```bash
   uvicorn main:app --reload --host 0.0.0.0 --port 8000
   ```

**Android 17 and newer.** Apps need permission to reach devices on the local network. Debug builds ask for it after signing in. If it was refused, requests fail until it is allowed in the phone's settings.

Without a server the app can't sign in or create images. Once signed in, the gallery shows the copy kept on the phone until the server answers again.

## Tests

```bash
./gradlew :app:testDebugUnitTest
```

| Test | What it checks |
| --- | --- |
| `IdeaTest` (6) | Search by word, upper and lower case, tags, themes, and an idea's shape and style |
| `ImageStyleTest` (5) | The words a style adds and takes off again, finding the server's styles by ID, and a name for one it no longer offers |
| `DatesTest` (3) | The date formats the server may send, and unreadable ones |
| `PromptBuilderTest` (3) | How Build a prompt joins the chosen words |
| `PromptsGroupTest` (2) | Your prompts counts the same prompt once, newest first, without the style's words |
| `DailyIdeasTest` (3) | Prompt of the day: every idea before a repeat, never the same two days running, the day starts at local midnight |
| `CreationStatsTest` (3) | Your stats: counts, the last 7 days, days in a row, top styles and words |
| `ModelCatalogTest` (4) | Which model is used when the chosen one is gone, and the shapes a model makes |
| `SharingTest` (5) | Heart counts, using someone's prompt, making an image again, sharing a gallery image |
| `MappersTest` (8) | Reading the server's JSON: history, Explore, Activity, reported images, models, the user, the content (rows without what they need are skipped), and what the app sends |
| `DevServerTest` (2) | How debug builds read the computer's addresses and know the server's health check |
| `SessionGuardTest` (9) | When requests renew the token, repeat, end the session, or leave the user signed in |
| `SupabaseRenewTest` (6) | Which answers from Supabase end a session, signing out meanwhile, and a phone with a wrong clock |
| `RetryInterceptorTest` (6) | Which requests are tried again, and how often |
| `ApiErrorsTest` (2) | Which message each kind of connection problem gets |
| `GoogleSignInTest` (2) | The SHA-1 of the signing key in the message about error 28444 |
| `ExampleUnitTest` (1) | Template from Android Studio |

The results are in `app/build/reports/tests/testDebugUnitTest/index.html`.

Android's code checks, and a release build:

```bash
./gradlew :app:lintDebug :app:assembleRelease
```

The session and retry tests talk to a small server on this computer (OkHttp's MockWebServer), never to the internet. There are no automatic tests for the screens. `ExampleInstrumentedTest` is only the template. The server has its own tests; see the [backend README](../../backend/README.md). [status.md](status.md) lists what was checked by hand.

## Common changes

### Add an idea, a style, a theme, a tip or prompt words
These live in the server's database, so the app needs no change and no new build. Edit the files in `backend/seed/` (`ideas.json`, `styles.json`, `themes.json`, `tips.json`, `prompt_words.json`), make a picture for a new idea or style with `python -m seed.make_pictures --only <id>`, and run `python -m seed.load` (or restart the server). The app picks it up the next time it comes to the front. The [backend README](../../backend/README.md#the-apps-content) has the details.

Don't change an idea's ID later. Saved ideas are stored by ID. To take something away, set `is_enabled` to false on its row instead of deleting it.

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
| "Sign in isn't set up in this build." | `SUPABASE_URL` or `SUPABASE_ANON_KEY` is missing from `mobile/.env`, or the app wasn't built again after adding them |
| "Google doesn't recognize this build (error 28444)" | Google Cloud has no Android OAuth client for this package and signing key, or it is in another project than the Web client ID. The message names the package and SHA-1 to register; changes take a few minutes. |
| "Couldn't sign in with Google: …" | Google's own reason, shown in debug builds. It is also in the log under the tag `GoogleSignIn`. |
| "You signed in, but the server didn't accept it" | The backend's `SUPABASE_URL` is empty or names another Supabase project |
| Every model is greyed out | The backend has no provider keys. Each row says which setting it needs; set one in `backend/.env`, or `POLLINATIONS_ENABLED=true` for free images with no key, and restart the server. |
| No ideas, styles or tips | The app has never reached the server, so it has no content yet. Once it does, they are kept on the phone. |
| "The server took too long to answer." on Android 17 | The local network permission was refused |
| Images stay empty, but generating works | Without Cloudinary the server links to itself; the phone has to reach the same address the app uses |
| The text looks different from the design | The fonts haven't been downloaded, or the device has no Play services |
| The welcome screen doesn't appear again | It is shown once. Clear the app's storage to start over. This signs you out too. |

## Files that stay out of Git

Build output (`build/`, `.gradle/`), `local.properties` (the Android SDK's path), `.env` files, and Android Studio files that belong to one person. The rules are in the `.gitignore` files. Shared Android Studio settings in `.idea/` are included.
