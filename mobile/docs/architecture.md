# Architecture

The app is written in Java with XML layouts. It has one module (`app`) with three layers, and each layer only knows about the one below it.

```mermaid
flowchart TD
    subgraph presentation
        V[Activities and fragments] --> VM[View models]
    end
    subgraph domain
        UC[Use cases] --> RI[Repository interfaces]
        M[Models]
    end
    subgraph data
        IR[ImageRepositoryImpl]
        LA[LocalAuthRepository]
        LI[LocalIdeaRepository]
        LL[LocalLibraryRepository]
    end
    VM --> UC
    VM --> RI
    IR -.implements.-> RI
    LA -.implements.-> RI
    LI -.implements.-> RI
    LL -.implements.-> RI
    IR --> API[Retrofit, FastAPI server]
    LA --> SP[(SharedPreferences)]
    LL --> SP
```

| Layer | Package | Job |
| --- | --- | --- |
| Presentation | `presentation` | Screens, lists and view models. Knows nothing about HTTP or storage. |
| Domain | `domain` | What the app works with (`model`), what it needs from the outside (`repository`), and the actions (`usecase`). |
| Data | `data` | Talks to the server, stores things on the phone, records and plays sound, exports images. |
| Helpers | `util` | Constants, dates, validation, and the `ServiceLocator`. |

All paths below start at `mobile/app/src/main/java/com/project/imagegeneration/`. [files.md](files.md) describes every file.

## Where things are put together

`MediaHubApp` is the first code that runs. It calls `ServiceLocator.init()` and applies dark mode.

`ServiceLocator` is the only place that decides which class is behind each repository interface:

| Call | Interface | Class today |
| --- | --- | --- |
| `auth()` | `AuthRepository` | `LocalAuthRepository` |
| `ideas()` | `IdeaRepository` | `LocalIdeaRepository` |
| `library()` | `LibraryRepository` | `LocalLibraryRepository` |
| `images()` | `ImageRepository` | `ImageRepositoryImpl` |
| `preferences()` | none | `AppPreferences` |

To move accounts to a server, write a class that implements `AuthRepository` and change one line in `ServiceLocator.init()`. No screen has to change.

## Activities

| Activity | Purpose |
| --- | --- |
| `SplashActivity` | The only one that can be started from outside the app. Decides where to go next. |
| `OnboardingActivity` | Welcome screen. |
| `IntroActivity` | How it works, on the first start or again later. |
| `AuthActivity` | Hosts the sign up, log in and reset password fragments. |
| `MainActivity` | Hosts everything after logging in. |
| `LegalActivity` | Privacy policy or terms. An activity because it can be opened before logging in. |

`SplashActivity` chooses like this: signed in leads to `MainActivity`, otherwise a finished first start leads to `AuthActivity`, otherwise to `OnboardingActivity`.

## Navigation inside `MainActivity`

`MainActivity` implements the `Navigator` interface, so fragments can move around without knowing the activity:

| Method | What it does |
| --- | --- |
| `selectTab(tab)` | Shows a tab and closes everything that was on top |
| `openTyping(prompt, style)` | Opens Create in typing mode. Null keeps what is already there. The keyboard opens if the prompt is empty. |
| `openSpeaking()` | Opens Create in speaking mode |
| `open(fragment)` | Puts a screen on top of the current tab |
| `openMenu()` | Opens the menu |
| `confirmSignOut()` | Asks, then signs out |

The name and email in the menu are filled in whenever it starts to open, also when it is pulled in from the edge.

The tab bar is a custom layout, because the round plus button sticks out of it. The selected tab survives rotation.

If nobody is signed in when `MainActivity` starts, it opens `AuthActivity` instead.

## State

View models hand out `LiveData`, usually of a `UiState`, which is `IDLE`, `LOADING`, `SUCCESS` with data, or `ERROR` with a message.

| View model | Lives as long as | Holds |
| --- | --- | --- |
| `ImageGenerationViewModel` | `MainActivity` | The prompt, style, mode, recording, and the image being made |
| `HistoryViewModel` | The gallery fragment | The refresh from the server |
| `IdeasViewModel` | The explore fragment | Search text, theme and results |
| `AuthViewModel` | Each account screen | The running account action |

`ImageGenerationViewModel` belongs to the activity so that an image keeps generating, and the prompt and recording are kept, while the user looks around.

Images and saved ideas are not copied into view models. `LibraryRepository` publishes them as `LiveData`, so Home, Gallery, Profile and the idea screen always show the same thing.

## From a prompt to an image

```mermaid
sequenceDiagram
    participant C as CreateFragment
    participant VM as ImageGenerationViewModel
    participant U as GenerateFromTextUseCase
    participant R as ImageRepositoryImpl
    participant S as Server
    participant L as LibraryRepository
    C->>VM: generateFromText()
    VM->>VM: state LOADING, add the words of the style
    VM->>U: execute(prompt)
    U->>R: generateFromText(prompt)
    R->>S: POST /api/generate/text
    S-->>R: pending, id
    loop every 2 seconds, at most 90 times
        R->>S: GET /api/generations/{id}
    end
    S-->>R: completed, image_url
    R-->>VM: onSuccess
    VM->>L: saveCreations()
    VM-->>C: state SUCCESS
    C->>C: opens the image
```

- The server may also answer with the finished image right away. Then there is no polling.
- `ImageRepository` returns a `Job` that can be cancelled. After that no callback arrives.
- Spoken prompts take the same path, with `GenerateFromAudioUseCase` and the recorded file.
- If `CreateFragment` is not on screen when the result arrives, `MainActivity.announceResult()` shows a message instead.
- The app calls `reset()` after showing a result, so rotating the phone does not show it again.

## Recording

`AudioRecorder` writes an `.m4a` file (AAC, 96 kbit/s, 44.1 kHz) to the app's cache folder and stops by itself after 60 seconds. `AudioPlayer` plays it back. `CreateFragment` uses both, and `ImageGenerationViewModel` owns the finished file. The file is deleted after a successful generation, when a new recording starts, and when the view model is destroyed.

## The gallery

`LocalLibraryRepository` keeps the list of images on the phone. `HistoryViewModel.refresh()` adds what the server returns:

- items are matched by `id`, and the server's version wins
- images the user removed are remembered by `id` and are not added again
- items without an image are left out
- the list is sorted by `created_at`, newest first

A new image gets the phone's time until the next refresh replaces it with the server's.

## Threads

| Work | Thread |
| --- | --- |
| Network | OkHttp's threads, with callbacks on the main thread |
| Password hashing and account storage | One background thread in `LocalAuthRepository`, with callbacks on the main thread |
| Saving and sharing images | One background thread in `CreationFragment` |
| Loading images | Glide |
| Library and view models | Main thread only |

## Shared screen code

`Ui` holds the helpers that several screens use: space for the status bar, navigation bar and keyboard, title bars, empty states, messages above the tab bar, and form checks. The app draws edge to edge, so each screen asks for the space it needs.

Views are reached with view binding. Fragments set `binding` to null in `onDestroyView()`.

## Libraries

| Library | Version | Used for |
| --- | --- | --- |
| AppCompat | 1.8.0 | Base activity, dark mode |
| Activity | 1.13.0 | Permission requests, back handling |
| Material Components | 1.10.0 | Buttons, text fields, chips, dialogs, messages. Also brings ViewPager2. |
| ConstraintLayout | 2.1.4 | Layouts |
| Lifecycle (ViewModel, LiveData) | 2.8.7 | State |
| Retrofit with the Gson converter | 2.11.0 | Server requests, and Gson for storage |
| OkHttp logging interceptor | 4.12.0 | One log line per request in debug builds |
| Glide | 4.16.0 | Images and the splash animation |
| JUnit | 4.13.2 | Unit tests |
| AndroidX Test, Espresso | 1.3.0, 3.7.0 | Device tests (only the template test exists) |

Versions are in `mobile/gradle/libs.versions.toml`.
