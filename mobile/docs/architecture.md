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
        SA[SupabaseAuthRepository]
        RC[RemoteContentRepository]
        RL[RemoteLibraryRepository]
        RF[RemoteFeedRepository]
    end
    VM --> UC
    VM --> RI
    IR -.implements.-> RI
    SA -.implements.-> RI
    RC -.implements.-> RI
    RL -.implements.-> RI
    RF -.implements.-> RI
    SA --> SB[Supabase Auth]
    SA --> API[Retrofit, Mint server]
    IR --> API
    RL --> API
    RF --> API
    RC --> API
    SA --> SP[(SharedPreferences)]
    RL --> SP
    RC --> CF[(content.json)]
```

| Layer | Package | Job |
| --- | --- | --- |
| Presentation | `presentation` | Screens, lists and view models. Knows nothing about HTTP or storage. |
| Domain | `domain` | What the app works with (`model`), what it needs from the outside (`repository`), and the actions (`usecase`). |
| Data | `data` | Talks to the server, stores things on the phone, records and plays sound, exports images. |
| Helpers | `util` | Constants, dates, validation, and the `ServiceLocator`. |

All paths below start at `mobile/app/src/main/java/media/mint/app/`. [files.md](files.md) describes every file.

## Where things are put together

`MintApp` is the first code that runs. It calls `ServiceLocator.init()`, applies dark mode, and asks for the app's content. It asks again each time the app comes back to the front.

`ServiceLocator` is the only place that decides which class is behind each repository interface:

| Call | Interface | Class today |
| --- | --- | --- |
| `auth()` | `AuthRepository` | `SupabaseAuthRepository`: signs in with Supabase, then reads `/api/me` |
| `content()` | `ContentRepository` | `RemoteContentRepository`: the ideas, styles, themes, prompt tips and prompt-builder words from `/api/content`, kept on the phone |
| `library()` | `LibraryRepository` | `RemoteLibraryRepository`: the user's images, hearts and saved ideas |
| `images()` | `ImageRepository` | `ImageRepositoryImpl`: making images, the model list, the health check |
| `feed()` | `FeedRepository` | `RemoteFeedRepository`: Explore, public images, creators, reports |
| `preferences()` | none | `AppPreferences` |

## Sessions

`data/auth/SupabaseClient` talks to Supabase Auth, and `data/local/TokenStore` keeps the access token, refresh token, expiry and user. `data/api/SessionGuard` puts the access token on every request to the server, except the health check and `/api/content`, which need none:

- When the app is opened, or the connection is back, a token with less than ten minutes left is renewed in the background, so requests rarely wait for one.
- Before a request, a token with less than a minute left is renewed first.
- If the server still answers 401, the token is renewed once and the request is repeated.

**Only a clear refusal ends the session:** Supabase refuses the refresh token (400, 403 or 422), or the server refuses a token that is fresh from Supabase. Then the tokens are cleared and `SessionEvents` tells `MainActivity`, which opens the sign-in screen. What the user was writing is kept and put back when they sign in again. With no connection, a timeout, or a problem at Supabase, the request fails and the user stays signed in. The server helps with this: when it can't reach Supabase to check a token it answers 503, not 401.

Renewing is done under one lock, so requests that find an old token at the same time share the new one. If the user signs out while a token is renewed, the answer is thrown away. The expiry is counted by the phone's own clock, so a clock that is wrong doesn't matter.

## The connection

`data/api/Connectivity` follows Android's default network and says when it is lost and when it is back. A server that answers counts as a connection too: a phone that shares its hotspot with the computer has no network of its own.

- `RetryInterceptor` repeats a GET that got no answer, or a 502, 503 or 504: twice, or once after a timeout. Requests that change something are never repeated, and nothing is repeated without a network.
- `MintApp.catchUp()` runs when the app is opened and when the connection is back. It renews the token and loads the content, and `Connectivity.announceReturn()` then tells the screens. Those that couldn't load try again by themselves (`Ui.onReconnect`).
- `ConnectionBanner` shows a line above the tabs while the phone is offline.
- `ApiErrors` tells no network, a network without internet, a server that can't be reached and a slow connection apart.
- An image that is being made is followed through drops: the app goes on asking, less often, for up to five minutes. The server makes the image either way.

In debug builds, `catchUp()` first lets `data/api/DevServer` check that the server address answers, and otherwise try the computer's addresses from build time. When the address changes, requests to the old one are cancelled, and the content and the screens load again from the new one.

## Activities

| Activity | Purpose |
| --- | --- |
| `SplashActivity` | The only one that can be started from outside the app. Plays the Mint animation once with Glide, then decides where to go next. |
| `OnboardingActivity` | How it works: three pages on the first start, and again from the side menu, Profile or About. |
| `AuthActivity` | Sign in with Google, the only way in, through `data/auth/GoogleSignIn` (Android's Credential Manager) and Supabase. |
| `MainActivity` | Hosts everything after signing in: the five tabs, the screens opened on top of them, and the side menu (a `DrawerLayout` with a `NavigationView`). |
| `LegalActivity` | Privacy policy or terms. An activity because it can be opened before signing in. |

`SplashActivity` chooses like this: signed in leads to `MainActivity`, otherwise a finished first start leads to `AuthActivity`, otherwise to `OnboardingActivity`.

## Navigation inside `MainActivity`

`MainActivity` implements the `Navigator` interface, so fragments can move around without knowing the activity:

| Method | What it does |
| --- | --- |
| `selectTab(tab)` | Shows a tab and closes everything that was on top |
| `openTyping(prompt, style)` | Opens Create in typing mode. Null keeps what is already there. The keyboard opens if the prompt is empty. |
| `openIdea(idea)` | Opens Create with an idea's prompt, style and shape |
| `openSpeaking()` | Opens Create in speaking mode |
| `open(fragment)` | Puts a screen on top of the current tab |
| `openCreation(id, card)` | Shows one image, growing it out of the card that was tapped |
| `openDrawer()` | Slides in the side menu |
| `confirmSignOut()` | Asks, then signs out |
| `leave(sessionEnded)` | Goes back to signing in, after signing out, deleting the account, or a 401 |

The tabs are `Home`, `Explore`, `Create`, `Gallery` and `Tools`. Profile is not a tab; it is opened on top from the avatar on Home or the side menu.

The tab bar is a custom layout, because the round Create button sticks out of it; `NavBarMotion` moves its pill. The selected tab survives rotation. The side menu doesn't repeat the tabs: each of its rows opens a screen on top. Its swipe from the edge only works on a tab's first screen, so it never fights with the back swipe of a screen on top.

If nobody is signed in when `MainActivity` starts, it opens `AuthActivity` instead.

## State

View models hand out `LiveData`, usually of a `UiState`, which is `IDLE`, `LOADING`, `SUCCESS` with data, or `ERROR` with a message.

| View model | Lives as long as | Holds |
| --- | --- | --- |
| `ImageGenerationViewModel` | `MainActivity` | The prompt, style, mode, recording, and the image being made |
| `HistoryViewModel` | The gallery fragment | The refresh from the server |
| `IdeasViewModel` | The explore fragment | Search text, theme and results, again whenever newer content arrives |
| `AuthViewModel` | Each account screen | The running account action |

`ImageGenerationViewModel` belongs to the activity so that an image keeps generating, and the prompt and recording are kept, while the user looks around.

Images, hearts and saved ideas are not copied into view models. `LibraryRepository` publishes them as `LiveData`, so Home, Gallery, Profile, Explore and the idea screen always show the same thing.

`FeedViewModel` holds one Explore list: its sort, search or creator, the images loaded so far and the cursor for the next page. Explore and each creator page have their own. `ActivityViewModel` does the same for Activity, and remembers when the user last looked (`AppPreferences.getActivitySeenAt`) so newer hearts are marked new. `ReportedViewModel` holds Reported images and takes reports back. The AI models screen uses the activity's `ImageGenerationViewModel`, so a model picked there is the one Create uses.

## From a prompt to an image

```mermaid
sequenceDiagram
    participant C as CreateFragment
    participant VM as ImageGenerationViewModel
    participant U as GenerateFromTextUseCase
    participant R as ImageRepositoryImpl
    participant S as Server
    participant L as LibraryRepository
    C->>VM: generate()
    VM->>VM: state LOADING, add the model and sharing choice
    VM->>U: execute(request)
    U->>R: generate(request)
    R->>S: POST /api/generate/text
    S-->>R: 202, pending, id
    S->>S: in the background: style words, model, Cloudinary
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
- The prompt is sent as the user wrote it. The server adds the style's words, so the gallery and Explore show the user's own words.
- `ImageRepository` returns a `Job` that can be cancelled. After that no callback arrives.
- Spoken prompts take the same path, with `GenerateFromAudioUseCase` and the recorded file.
- If `CreateFragment` is not on screen when the result arrives, `MainActivity.announceResult()` shows a message instead.
- The app calls `reset()` after showing a result, so rotating the phone does not show it again.

## Recording

`AudioRecorder` writes an `.m4a` file (AAC, 96 kbit/s, 44.1 kHz) to the app's cache folder and stops by itself after 60 seconds. `AudioPlayer` plays it back. `CreateFragment` uses both, and `ImageGenerationViewModel` owns the finished file. The file is deleted after a successful generation, when a new recording starts, and when the view model is destroyed.

## The gallery

The server has the user's images, hearts and saved ideas. `RemoteLibraryRepository` keeps a copy of them on the phone, in a `SharedPreferences` file for each user, so screens open at once and still show something without a connection.

- `sync()` reads every page of `/api/history`, then the hearts, then the saved ideas, and replaces the copy. It runs when the app opens after signing in, and on pull to refresh in the gallery. A newer sync makes an older one's answers be ignored.
- Changes show at once. A heart, a deletion or sharing is sent to the server, and taken back, with a message through `getProblem()`, if the server refuses it.
- Deletions the server hasn't confirmed are remembered and sent again at the next sync, so a deleted image doesn't come back.
- Only finished images are kept.
- Signing out forgets that user's copy.

## The content

Ideas, styles, themes, prompt tips and the prompt builder's words are rows in the server's database, not part of the app. `RemoteContentRepository` reads them from `GET /api/content`:

- The last answer is kept in `content.json` in the app's files, with its ETag. Screens show it at once, and it still works without a connection.
- The app sends the ETag back. When nothing changed, the server answers 304 with no body, so most checks cost almost nothing.
- It asks when the app is opened, each time it comes back to the front, and when the connection is back, at most once a minute.
- The styles also go to `ImageStyle.offer()`, so `ImageStyle.from(id)` finds a style's name, words and picture anywhere. A style the server stopped offering still gets a name made from its ID, for images made with it earlier.
- Saved ideas are kept as IDs. `RemoteLibraryRepository` looks them up in the content, so an idea the server takes away drops out of Saved ideas.

Screens observe `ServiceLocator.content().observe()` and fill themselves again when it changes. The first time, before anything is on the phone, `Ui.coverWhileContentLoads()` shows the loading overlay on the screens that are built only from the content (Tips, Prompt of the day, Prompt builder, Styles), and Explore does the same for its ideas.

## Loading

`presentation/widget/LoadingOverlay` is the app's one loading state: the Mint animation (`res/raw/loading.json`, played by Lottie) in the middle, with what is happening written under it.

- It covers exactly the screen that is loading, so the tab bar stays usable. `LoadingOverlay.attach(fragment)` puts one over a fragment's view and removes it with the view; `attach(activity)` covers a whole activity. In a sheet it goes inside the sheet, so it moves with it.
- What is behind is blurred with a `RenderEffect` on Android 12 and newer, and dimmed by a see-through scrim (`loading_scrim`, white or black with the theme). Older phones get a more solid scrim instead of the blur. It takes every tap, so nothing behind it can be pressed.
- It waits 150 ms before showing, so a quick load doesn't flash, and fades in and out. With animations turned off it appears and goes at once.
- Children it is given in XML go under the text. Create's `creating` overlay uses that for the steps, the prompt, the time, and the Cancel and Keep exploring buttons.
- For lists, `setLoading(loading, nothingShown, message)` shows it while the first page loads, after the user pulls to refresh, and for a new search. A quiet refresh of a list that is already on screen doesn't cover it.
- Pull to refresh is `presentation/widget/PullRefreshLayout`, in place of AndroidX's SwipeRefreshLayout. Pulling a list down at its top brings the animation down in a round badge (`bg_loading_badge`), turning with the pull; past 88 dp it plays and the phone ticks, and letting go there calls the listener. `Ui.setUpRefresh` connects it to the screen's overlay. It takes the pull from the list through nested scrolling (and passes what it doesn't use on to its own parents), or from the touches themselves over a view that doesn't scroll, such as an empty view.
- `LoadingAnimation` is the same animation on its own, for small places where covering the screen would get in the way: the row under a list that is loading more, the card of the image being made in the gallery, and the badge on the Create button while an image is made in the background.

The animation file has dark navy and lime squares. `LoadingAnimation` recolours them with a Lottie value callback: navy becomes `text_primary` (black, or white in dark mode) and lime becomes the brand lime, so it fits both themes.

## Explore

`RemoteFeedRepository` reads `/api/feed` a page at a time. It keeps the last 300 images it loaded, so a public image opens at once from its card while the server is asked again. It also reads Activity (`/api/me/activity`) and Reported images (`/api/reports`), and takes reports back.

## Threads

| Work | Thread |
| --- | --- |
| Network | OkHttp's threads, with callbacks on the main thread |
| Signing in | Google's sheet and Retrofit answer on the main thread; token renewals on OkHttp's threads, or one background thread when the app is opened |
| Saving and sharing images | One background thread in `CreationFragment` |
| Reading and writing `content.json` | Read once at start; written on one background thread |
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
| Glide | 4.16.0 | Images, the pictures of ideas and styles, and the splash animation |
| Lottie | 6.7.1 | The loading animation |
| Credential Manager, Google ID | 1.3.0, 1.1.1 | Sign in with Google |
| JUnit | 4.13.2 | Unit tests |
| AndroidX Test, Espresso | 1.3.0, 3.7.0 | Device tests (only the template test exists) |

Versions are in `mobile/gradle/libs.versions.toml`.
