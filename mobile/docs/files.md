# Every file

One line about each file in the repository, except build output and personal settings, which stay out of Git. Resources are grouped by kind. For how the parts work together, see [architecture.md](architecture.md); for the server, [backend/README.md](../../backend/README.md).

## Repository

| File | What it is |
| --- | --- |
| [`.gitignore`](../../.gitignore) | What Git leaves out in the whole repository |
| [`README.md`](../../README.md) | Overview, setup and links to the documentation |
| [`LICENSE`](../../LICENSE) | MIT License |
| [`.github/assets/mint-logo.png`](../../.github/assets/mint-logo.png) | The logo in the README, with rounded corners |

## Android Studio settings

Shared settings, created and read by Android Studio.

| File | What it is |
| --- | --- |
| [`.idea/.gitignore`](../../.idea/.gitignore) | What Git leaves out in this folder |
| [`.idea/.name`](../../.idea/.name) | Project name in Android Studio: Mint |
| [`.idea/AndroidProjectSystem.xml`](../../.idea/AndroidProjectSystem.xml) | Marks the project as a Gradle project |
| [`.idea/compiler.xml`](../../.idea/compiler.xml) | Java level for the editor |
| [`.idea/deploymentTargetSelector.xml`](../../.idea/deploymentTargetSelector.xml) | How the device to run on is chosen |
| [`.idea/gradle.xml`](../../.idea/gradle.xml) | Tells Android Studio that the Gradle project is in `mobile/` |
| [`.idea/inspectionProfiles/profiles_settings.xml`](../../.idea/inspectionProfiles/profiles_settings.xml) | Which code inspection profile is used |
| [`.idea/misc.xml`](../../.idea/misc.xml) | Project type and Java version |
| [`.idea/runConfigurations.xml`](../../.idea/runConfigurations.xml) | Which run configurations are not created automatically |
| [`.idea/vcs.xml`](../../.idea/vcs.xml) | Version control setting |
| [`mobile/.idea/.gitignore`](../.idea/.gitignore) | What Git leaves out when `mobile/` is opened by itself |

## Backend

In `backend/`:

| File | What it is |
| --- | --- |
| [`.env.example`](../../backend/.env.example) | Every setting, with a line about each. Placeholders only. |
| [`.gitignore`](../../backend/.gitignore) | What Git leaves out in this folder: `.env`, `venv/`, `media/`, caches |
| [`README.md`](../../backend/README.md) | Setup, settings, database tables, routes and tests |
| [`ai/__init__.py`](../../backend/ai/__init__.py) | Marks the folder as a package |
| [`ai/catalog.py`](../../backend/ai/catalog.py) | Every model the server knows, with name, provider, speed and shapes |
| [`ai/images.py`](../../backend/ai/images.py) | Reads what providers return and finds the size and format |
| [`ai/providers.py`](../../backend/ai/providers.py) | One function per provider: OpenAI, Google, Replicate, Stability, Together, Hugging Face and Pollinations, and the setting each needs |
| [`ai/transcription.py`](../../backend/ai/transcription.py) | Speech to text with OpenAI or Groq |
| [`alembic.ini`](../../backend/alembic.ini) | Alembic's settings. The database address comes from `.env`. |
| [`alembic/README`](../../backend/alembic/README) | Alembic's own note |
| [`alembic/env.py`](../../backend/alembic/env.py) | Connects Alembic to the settings and the tables |
| [`alembic/script.py.mako`](../../backend/alembic/script.py.mako) | Template for new database changes |
| [`alembic/versions/7b1e2f9a4c10_mint_schema.py`](../../backend/alembic/versions/7b1e2f9a4c10_mint_schema.py) | Database change: Mint schema: Supabase users, AI models, public and private images, favorites, reports |
| [`alembic/versions/9c3f1a6d2b84_drop_test_users.py`](../../backend/alembic/versions/9c3f1a6d2b84_drop_test_users.py) | Database change: Drop users.is_anonymous: there are no test users any more, only Google accounts |
| [`alembic/versions/c4d7605713a8_initial_schema.py`](../../backend/alembic/versions/c4d7605713a8_initial_schema.py) | Database change: initial schema |
| [`alembic/versions/e5a2c8f1b7d3_content_tables.py`](../../backend/alembic/versions/e5a2c8f1b7d3_content_tables.py) | Database change: Content tables: themes, styles, ideas, prompt tips and prompt words, so the app reads them from here |
| [`auth.py`](../../backend/auth.py) | Checks Supabase tokens, refuses anonymous ones, and finds or makes the user |
| [`config.py`](../../backend/config.py) | Reads `.env` into `settings` |
| [`database.py`](../../backend/database.py) | The database engine and sessions |
| [`main.py`](../../backend/main.py) | Creates the FastAPI app; on start copies the model list and the seed content into the database and uploads content pictures to Cloudinary; mounts `/media` and `/content` |
| [`models.py`](../../backend/models.py) | The tables: users, AI models, generations, hearts, saved ideas, reports, and the content (themes, styles, ideas, tips, prompt words) |
| [`pytest.ini`](../../backend/pytest.ini) | Settings for the tests |
| [`requirements.txt`](../../backend/requirements.txt) | Python packages |
| [`routers/__init__.py`](../../backend/routers/__init__.py) | Marks the folder as a package |
| [`routers/content.py`](../../backend/routers/content.py) | `GET /api/content`: the ideas, styles, themes, tips and prompt words, with an ETag |
| [`routers/feed.py`](../../backend/routers/feed.py) | Explore, one public image, reports (made, listed, taken back) and profiles |
| [`routers/generations.py`](../../backend/routers/generations.py) | Making images, one image, the history |
| [`routers/library.py`](../../backend/routers/library.py) | Hearts and saved ideas |
| [`routers/me.py`](../../backend/routers/me.py) | `/api/me`: read, change and delete the signed-in user, and their Activity |
| [`routers/system.py`](../../backend/routers/system.py) | `GET /` and `GET /api/models` |
| [`schemas.py`](../../backend/schemas.py) | What the routes accept and answer, and how a row becomes an answer |
| [`seed/__init__.py`](../../backend/seed/__init__.py) | Where the seed files and pictures are, and the scene every style picture shows |
| [`seed/ideas.json`](../../backend/seed/ideas.json) | The 60 ideas: title, prompt, theme, style, shape and tags |
| [`seed/load.py`](../../backend/seed/load.py) | `python -m seed.load [--update]`: copies the seed into the database by hand and uploads the pictures |
| [`seed/make_pictures.py`](../../backend/seed/make_pictures.py) | `python -m seed.make_pictures`: makes the idea and style pictures with an image model |
| `seed/pictures/ideas/` (60) | One AI-made picture per idea, named by its id. Uploaded to Cloudinary on start. |
| `seed/pictures/styles/` (14) | One AI-made picture per style, named by its id. Uploaded to Cloudinary on start. |
| [`seed/prompt_words.json`](../../backend/seed/prompt_words.json) | The words of Build a prompt, in 7 groups |
| [`seed/styles.json`](../../backend/seed/styles.json) | The 14 styles: name, line about it, and the words added to a prompt |
| [`seed/themes.json`](../../backend/seed/themes.json) | The 10 themes of the ideas |
| [`seed/tips.json`](../../backend/seed/tips.json) | The 12 prompt tips, each with a weak and a better prompt |
| [`services/__init__.py`](../../backend/services/__init__.py) | Marks the folder as a package |
| [`services/content.py`](../../backend/services/content.py) | Copies `seed/` into the content tables, uploads its pictures, and reads the content for the app |
| [`services/generations.py`](../../backend/services/generations.py) | Makes an image in the background: words from a recording, the provider, storage |
| [`services/models.py`](../../backend/services/models.py) | Which models can be used now, and choosing one for a request |
| [`storage/__init__.py`](../../backend/storage/__init__.py) | Keeps images in Cloudinary, or in `media/` without it, and makes their links |
| [`styles.py`](../../backend/styles.py) | Adds a style's words to a prompt, and the shapes with their sizes |
| [`tests/conftest.py`](../../backend/tests/conftest.py) | A temporary database, Supabase-style tokens, a stand-in for Pollinations that draws pictures here, and helpers for every test |
| [`tests/test_accounts.py`](../../backend/tests/test_accounts.py) | Signing in, tokens, the user, deleting the account |
| [`tests/test_activity.py`](../../backend/tests/test_activity.py) | Activity, the reported list and taking a report back |
| [`tests/test_content.py`](../../backend/tests/test_content.py) | The content route, its ETag, the seed, styles from the database, and uploading pictures |
| [`tests/test_explore.py`](../../backend/tests/test_explore.py) | Explore, sorting, search, hearts, reports, profiles |
| [`tests/test_generations.py`](../../backend/tests/test_generations.py) | Making images, every model with what it needs, models taken out of the catalog, limits, sharing, the history |
| [`tests/test_helpers.py`](../../backend/tests/test_helpers.py) | Styles, cursors, storage and the model list |

## Android project

In `mobile/`:

| File | What it is |
| --- | --- |
| [`README.md`](../README.md) | Start page of the app's documentation |
| [`.env.example`](../.env.example) | The build settings to copy to `.env`: Supabase URL and anon key, Google's Web client ID, and the server address. `.env` itself stays out of Git. |
| [`build.gradle.kts`](../build.gradle.kts) | Top level build file. Declares the Android plugin. |
| [`settings.gradle.kts`](../settings.gradle.kts) | Where Gradle finds plugins and libraries, and the list of modules |
| [`gradle.properties`](../gradle.properties) | Memory and configuration cache settings for Gradle |
| [`gradle/libs.versions.toml`](../gradle/libs.versions.toml) | Versions of all libraries and plugins |
| [`gradle/gradle-daemon-jvm.properties`](../gradle/gradle-daemon-jvm.properties) | The Java version that runs Gradle, and where to download it |
| [`gradle/wrapper/gradle-wrapper.jar`](../gradle/wrapper/gradle-wrapper.jar) | Starts the right Gradle version |
| [`gradle/wrapper/gradle-wrapper.properties`](../gradle/wrapper/gradle-wrapper.properties) | Which Gradle version that is |
| [`gradlew`](../gradlew) | Gradle for macOS and Linux |
| [`gradlew.bat`](../gradlew.bat) | Gradle for Windows |
| [`app/.gitignore`](../app/.gitignore) | What Git leaves out in the app module |
| [`app/build.gradle.kts`](../app/build.gradle.kts) | App ID `media.mint.app`, versions, build types and libraries. Reads `mobile/.env` into `BuildConfig`. |
| [`app/src/MintLogo.png`](../app/src/MintLogo.png) | The Mint logo as designed, 2000 × 2000, black on lime. The launcher icons and `mint_mark.png` are made from it. Not part of the installed app. |
| [`app/src/main/keepRules/rules.keep`](../app/src/main/keepRules/rules.keep) | Rules for the code shrinker. Empty template. |
| [`app/src/main/AndroidManifest.xml`](../app/src/main/AndroidManifest.xml) | Permissions, screens and the provider for sharing images |
| [`app/src/debug/AndroidManifest.xml`](../app/src/debug/AndroidManifest.xml) | Extra permission to reach a development server on Android 17 |

## Documentation

In `mobile/docs/`:

| File | What it is |
| --- | --- |
| [`features.md`](features.md) | Every screen, button and rule |
| [`architecture.md`](architecture.md) | Layers, navigation, state, and the way from prompt to image |
| [`api.md`](api.md) | Requests, answers and errors |
| [`data-and-privacy.md`](data-and-privacy.md) | What is stored, what is sent, permissions |
| [`design.md`](design.md) | Colours, type, parts and pictures |
| [`development.md`](development.md) | Build, run, test, common changes, problems |
| [`status.md`](status.md) | What was tested, known limits, what's left |
| [`files.md`](files.md) | This page |

## App start and helpers

In `mobile/app/src/main/java/media/mint/app/`:

| File | What it is |
| --- | --- |
| [`MintApp.java`](../app/src/main/java/media/mint/app/MintApp.java) | First code that runs. Sets up `ServiceLocator`, the theme and notifications. |
| [`util/Constants.java`](../app/src/main/java/media/mint/app/util/Constants.java) | Time limits, polling and the longest prompt. The server and Supabase addresses are build settings. |
| [`util/Dates.java`](../app/src/main/java/media/mint/app/util/Dates.java) | Reads the server's timestamps and formats them for the screen |
| [`util/ServiceLocator.java`](../app/src/main/java/media/mint/app/util/ServiceLocator.java) | The one place that decides which implementation is behind each repository |

## Domain: models

In `mobile/app/src/main/java/media/mint/app/`:

| File | What it is |
| --- | --- |
| [`domain/model/Activity.java`](../app/src/main/java/media/mint/app/domain/model/Activity.java) | Someone gave one of the user's images a heart |
| [`domain/model/ActivityPage.java`](../app/src/main/java/media/mint/app/domain/model/ActivityPage.java) | Some hearts on the user's images, and where the next ones start |
| [`domain/model/AiModel.java`](../app/src/main/java/media/mint/app/domain/model/AiModel.java) | An image model the server knows, such as FLUX or Imagen |
| [`domain/model/AppContent.java`](../app/src/main/java/media/mint/app/domain/model/AppContent.java) | Everything the app shows that comes from the server's content tables |
| [`domain/model/AspectRatio.java`](../app/src/main/java/media/mint/app/domain/model/AspectRatio.java) | The shape of a generated image |
| [`domain/model/Creator.java`](../app/src/main/java/media/mint/app/domain/model/Creator.java) | What anyone can see about a person who shares images |
| [`domain/model/FeedPage.java`](../app/src/main/java/media/mint/app/domain/model/FeedPage.java) | Some images of Explore, and where the next ones start |
| [`domain/model/GenerationRequest.java`](../app/src/main/java/media/mint/app/domain/model/GenerationRequest.java) | Everything the user chose for one image |
| [`domain/model/GenerationResult.java`](../app/src/main/java/media/mint/app/domain/model/GenerationResult.java) | A finished image as the server returned it |
| [`domain/model/GoogleAccount.java`](../app/src/main/java/media/mint/app/domain/model/GoogleAccount.java) | What Google hands the app after the user picks an account |
| [`domain/model/HistoryItem.java`](../app/src/main/java/media/mint/app/domain/model/HistoryItem.java) | One of the user's generated images, as the server keeps it |
| [`domain/model/Idea.java`](../app/src/main/java/media/mint/app/domain/model/Idea.java) | A prompt to start from, from the server's ideas table |
| [`domain/model/ImageStyle.java`](../app/src/main/java/media/mint/app/domain/model/ImageStyle.java) | The look of a generated image, from the server's styles table |
| [`domain/model/ModelCatalog.java`](../app/src/main/java/media/mint/app/domain/model/ModelCatalog.java) | Every model the server knows, the ones set up first, and what it can do with recordings |
| [`domain/model/PromptTip.java`](../app/src/main/java/media/mint/app/domain/model/PromptTip.java) | One prompt tip, with a prompt that could be better and the better one |
| [`domain/model/PromptWordGroup.java`](../app/src/main/java/media/mint/app/domain/model/PromptWordGroup.java) | A group of words in the prompt builder, such as Light or Mood |
| [`domain/model/PublicImage.java`](../app/src/main/java/media/mint/app/domain/model/PublicImage.java) | An image someone shared in Explore, with the prompt that made it |
| [`domain/model/ReportedImage.java`](../app/src/main/java/media/mint/app/domain/model/ReportedImage.java) | A shared image the user reported |
| [`domain/model/Theme.java`](../app/src/main/java/media/mint/app/domain/model/Theme.java) | What an idea is about, such as Nature or Food, from the server's themes table |
| [`domain/model/User.java`](../app/src/main/java/media/mint/app/domain/model/User.java) | The signed-in user |

## Domain: repository interfaces

In `mobile/app/src/main/java/media/mint/app/`:

| File | What it is |
| --- | --- |
| [`domain/repository/AuthRepository.java`](../app/src/main/java/media/mint/app/domain/repository/AuthRepository.java) | The signed in user |
| [`domain/repository/ContentRepository.java`](../app/src/main/java/media/mint/app/domain/repository/ContentRepository.java) | Ideas, styles, themes, prompt tips and prompt words, from the server's database |
| [`domain/repository/FeedRepository.java`](../app/src/main/java/media/mint/app/domain/repository/FeedRepository.java) | Explore: images people shared, with their prompts |
| [`domain/repository/ImageRepository.java`](../app/src/main/java/media/mint/app/domain/repository/ImageRepository.java) | Making images on the server |
| [`domain/repository/LibraryRepository.java`](../app/src/main/java/media/mint/app/domain/repository/LibraryRepository.java) | The signed in user's library: their images, hearts and saved ideas |

## Domain: use cases

In `mobile/app/src/main/java/media/mint/app/`:

| File | What it is |
| --- | --- |
| [`domain/usecase/CreationStats.java`](../app/src/main/java/media/mint/app/domain/usecase/CreationStats.java) | Numbers about what the user made, for the stats screen |
| [`domain/usecase/DailyIdeas.java`](../app/src/main/java/media/mint/app/domain/usecase/DailyIdeas.java) | Picks the prompt of the day: the same all day on every phone, and never the same two days running |
| [`domain/usecase/GenerateFromAudioUseCase.java`](../app/src/main/java/media/mint/app/domain/usecase/GenerateFromAudioUseCase.java) | Makes an image from a recording |
| [`domain/usecase/GenerateFromTextUseCase.java`](../app/src/main/java/media/mint/app/domain/usecase/GenerateFromTextUseCase.java) | Makes an image from a prompt, after checking it isn't empty |

## Data: server and sign-in

In `mobile/app/src/main/java/media/mint/app/`:

| File | What it is |
| --- | --- |
| [`data/api/ApiClient.java`](../app/src/main/java/media/mint/app/data/api/ApiClient.java) | Builds the connection to the server, again whenever its address changes |
| [`data/api/ApiErrors.java`](../app/src/main/java/media/mint/app/data/api/ApiErrors.java) | Turns failed requests into sentences for the user |
| [`data/api/ApiService.java`](../app/src/main/java/media/mint/app/data/api/ApiService.java) | Every request to the Mint server |
| [`data/api/Connectivity.java`](../app/src/main/java/media/mint/app/data/api/Connectivity.java) | Whether the phone has a connection, and when it comes back |
| [`data/api/DevServer.java`](../app/src/main/java/media/mint/app/data/api/DevServer.java) | Debug builds: finds the computer that runs the server, so a phone needs no address set up |
| [`data/api/Mappers.java`](../app/src/main/java/media/mint/app/data/api/Mappers.java) | Turns the server's answers into the app's own models |
| [`data/api/RetryInterceptor.java`](../app/src/main/java/media/mint/app/data/api/RetryInterceptor.java) | Gets a request through a short drop |
| [`data/api/SessionEvents.java`](../app/src/main/java/media/mint/app/data/api/SessionEvents.java) | Tells the screens when the server ended the session, so the user can log in again |
| [`data/api/SessionException.java`](../app/src/main/java/media/mint/app/data/api/SessionException.java) | A request that wasn't sent, or wasn't repeated, because of the session |
| [`data/api/SessionGuard.java`](../app/src/main/java/media/mint/app/data/api/SessionGuard.java) | Puts the access token on every request, and gets a new one before it runs out or when the server refuses it |
| [`data/auth/GoogleSignIn.java`](../app/src/main/java/media/mint/app/data/auth/GoogleSignIn.java) | Sign in with Google, through Android's Credential Manager |
| [`data/auth/Renewal.java`](../app/src/main/java/media/mint/app/data/auth/Renewal.java) | How asking for a new access token went |
| [`data/auth/SupabaseClient.java`](../app/src/main/java/media/mint/app/data/auth/SupabaseClient.java) | Supabase Auth, for signing in and for new access tokens |
| [`data/auth/SupabaseService.java`](../app/src/main/java/media/mint/app/data/auth/SupabaseService.java) | The few Supabase Auth requests the app makes |
| [`data/model/ApiDtos.java`](../app/src/main/java/media/mint/app/data/model/ApiDtos.java) | Bodies and answers of the Mint server, as docs/api.md describes them |
| [`data/model/SupabaseDtos.java`](../app/src/main/java/media/mint/app/data/model/SupabaseDtos.java) | Bodies and answers of Supabase Auth (GoTrue) |
| [`data/repository/ImageRepositoryImpl.java`](../app/src/main/java/media/mint/app/data/repository/ImageRepositoryImpl.java) | Images from the Mint server |
| [`data/repository/RemoteContentRepository.java`](../app/src/main/java/media/mint/app/data/repository/RemoteContentRepository.java) | The content from GET /api/content |
| [`data/repository/RemoteFeedRepository.java`](../app/src/main/java/media/mint/app/data/repository/RemoteFeedRepository.java) | Explore, from the server's /api/feed |
| [`data/repository/RemoteLibraryRepository.java`](../app/src/main/java/media/mint/app/data/repository/RemoteLibraryRepository.java) | The library as the server keeps it |
| [`data/repository/SupabaseAuthRepository.java`](../app/src/main/java/media/mint/app/data/repository/SupabaseAuthRepository.java) | Accounts are Supabase Auth users |

## Data: on the phone

In `mobile/app/src/main/java/media/mint/app/`:

| File | What it is |
| --- | --- |
| [`data/audio/AudioPlayer.java`](../app/src/main/java/media/mint/app/data/audio/AudioPlayer.java) | Plays a voice prompt back before it is sent |
| [`data/audio/AudioRecorder.java`](../app/src/main/java/media/mint/app/data/audio/AudioRecorder.java) | Records a voice prompt to an `.m4a` file, up to a minute |
| [`data/local/AppPreferences.java`](../app/src/main/java/media/mint/app/data/local/AppPreferences.java) | Settings of the app, the same for every account on the phone |
| [`data/local/TokenStore.java`](../app/src/main/java/media/mint/app/data/local/TokenStore.java) | The session: the access token sent to the server, the refresh token that gets a new one, when the access token runs out, and the user, all from Supabase |
| [`data/media/ImageExporter.java`](../app/src/main/java/media/mint/app/data/media/ImageExporter.java) | Copies a downloaded image to the photo gallery or to a file other apps can open |
| [`data/media/ImageFiles.java`](../app/src/main/java/media/mint/app/data/media/ImageFiles.java) | Gets the original file of a generated image, from Glide's cache when it was shown already |
| [`data/speech/SpeechToText.java`](../app/src/main/java/media/mint/app/data/speech/SpeechToText.java) | Turns speech into text on the phone with Android's speech recognizer, showing the words while they are spoken |

## Presentation: state and view models

In `mobile/app/src/main/java/media/mint/app/`:

| File | What it is |
| --- | --- |
| [`presentation/state/UiState.java`](../app/src/main/java/media/mint/app/presentation/state/UiState.java) | Loading, success or error, with a value or a message |
| [`presentation/viewmodel/ActivityViewModel.java`](../app/src/main/java/media/mint/app/presentation/viewmodel/ActivityViewModel.java) | Hearts other people gave the user's images, a page at a time |
| [`presentation/viewmodel/AuthViewModel.java`](../app/src/main/java/media/mint/app/presentation/viewmodel/AuthViewModel.java) | Signing in with Google, changing the name, deleting the account |
| [`presentation/viewmodel/FeedViewModel.java`](../app/src/main/java/media/mint/app/presentation/viewmodel/FeedViewModel.java) | Images people shared, a page at a time |
| [`presentation/viewmodel/HistoryViewModel.java`](../app/src/main/java/media/mint/app/presentation/viewmodel/HistoryViewModel.java) | Shows the copy of the library on the phone at once, then brings it up to date from the server |
| [`presentation/viewmodel/IdeasViewModel.java`](../app/src/main/java/media/mint/app/presentation/viewmodel/IdeasViewModel.java) | The ideas from the server that match the search and the chosen theme |
| [`presentation/viewmodel/ImageGenerationViewModel.java`](../app/src/main/java/media/mint/app/presentation/viewmodel/ImageGenerationViewModel.java) | Shared by the whole activity, so an image keeps generating, and the prompt stays, while the user looks around |
| [`presentation/viewmodel/ReportedViewModel.java`](../app/src/main/java/media/mint/app/presentation/viewmodel/ReportedViewModel.java) | The shared images the user reported, and taking reports back |

## Presentation: lists

In `mobile/app/src/main/java/media/mint/app/`:

| File | What it is |
| --- | --- |
| [`presentation/adapter/ActivityAdapter.java`](../app/src/main/java/media/mint/app/presentation/adapter/ActivityAdapter.java) | Hearts other people gave the user's images |
| [`presentation/adapter/CreationAdapter.java`](../app/src/main/java/media/mint/app/presentation/adapter/CreationAdapter.java) | Generated images |
| [`presentation/adapter/FeedAdapter.java`](../app/src/main/java/media/mint/app/presentation/adapter/FeedAdapter.java) | Images people shared, in two columns, each as tall as its shape |
| [`presentation/adapter/IdeaAdapter.java`](../app/src/main/java/media/mint/app/presentation/adapter/IdeaAdapter.java) | Ideas from the server as cards, each with its picture, title and style |
| [`presentation/adapter/ModelAdapter.java`](../app/src/main/java/media/mint/app/presentation/adapter/ModelAdapter.java) | Every model the server knows, with the chosen one marked |
| [`presentation/adapter/PromptAdapter.java`](../app/src/main/java/media/mint/app/presentation/adapter/PromptAdapter.java) | Prompts used before, each with how often it was used and its last image |
| [`presentation/adapter/ReportedAdapter.java`](../app/src/main/java/media/mint/app/presentation/adapter/ReportedAdapter.java) | The shared images the user reported, each with a button to show it in Explore again |
| [`presentation/adapter/StyleAdapter.java`](../app/src/main/java/media/mint/app/presentation/adapter/StyleAdapter.java) | The styles the server offers, side by side, each with a picture |
| [`presentation/adapter/StyleCardAdapter.java`](../app/src/main/java/media/mint/app/presentation/adapter/StyleCardAdapter.java) | Every style the server offers as a card with a picture of the look and a line about it |

## Presentation: custom views

In `mobile/app/src/main/java/media/mint/app/`:

| File | What it is |
| --- | --- |
| [`presentation/widget/ArtWallView.java`](../app/src/main/java/media/mint/app/presentation/widget/ArtWallView.java) | Columns of pictures that slowly drift up and down, behind the first welcome page and on the sign-in screen |
| [`presentation/widget/AvatarView.java`](../app/src/main/java/media/mint/app/presentation/widget/AvatarView.java) | A round avatar in a brand ring: the Google profile picture, or the initials until there is one |
| [`presentation/widget/LoadingAnimation.java`](../app/src/main/java/media/mint/app/presentation/widget/LoadingAnimation.java) | The Mint loading animation (res/raw/loading.json), playing on a loop in the theme's colours |
| [`presentation/widget/LoadingOverlay.java`](../app/src/main/java/media/mint/app/presentation/widget/LoadingOverlay.java) | The app's loading state: the Mint animation in the middle, with what is happening written under it |
| [`presentation/widget/ModelTreeView.java`](../app/src/main/java/media/mint/app/presentation/widget/ModelTreeView.java) | The models as bubbles on strings, and how they drop and reel back in |
| [`presentation/widget/PageDotsView.java`](../app/src/main/java/media/mint/app/presentation/widget/PageDotsView.java) | Page dots where the current one stretches into a pill, following the finger while pages are swiped |
| [`presentation/widget/PullRefreshLayout.java`](../app/src/main/java/media/mint/app/presentation/widget/PullRefreshLayout.java) | Pull to refresh with the Mint loading animation |
| [`presentation/widget/RatioFrameLayout.java`](../app/src/main/java/media/mint/app/presentation/widget/RatioFrameLayout.java) | A frame with a fixed shape |
| [`presentation/widget/RatioImageView.java`](../app/src/main/java/media/mint/app/presentation/widget/RatioImageView.java) | An image that takes its height from its width, so the grid keeps its shape before the picture arrives |
| [`presentation/widget/VoiceOrbView.java`](../app/src/main/java/media/mint/app/presentation/widget/VoiceOrbView.java) | A brand coloured orb that breathes while it waits |
| [`presentation/widget/ZoomImageView.java`](../app/src/main/java/media/mint/app/presentation/widget/ZoomImageView.java) | An image that can be pinched, dragged and double tapped to zoom |

## Presentation: screens

In `mobile/app/src/main/java/media/mint/app/`:

| File | What it is |
| --- | --- |
| [`presentation/view/ConnectionBanner.java`](../app/src/main/java/media/mint/app/presentation/view/ConnectionBanner.java) | The line above the tabs that says the phone is offline, and for a moment that it's back online |
| [`presentation/view/MainActivity.java`](../app/src/main/java/media/mint/app/presentation/view/MainActivity.java) | Hosts everything after signing in: the tabs, the screens opened on top, the side menu |
| [`presentation/view/Motion.java`](../app/src/main/java/media/mint/app/presentation/view/Motion.java) | How screens move, following Material motion: tabs fade through each other, screens opened on top slide in from the side, and an image grows out of its card into its own screen |
| [`presentation/view/NavBarMotion.java`](../app/src/main/java/media/mint/app/presentation/view/NavBarMotion.java) | Moves the bottom bar between tabs: a pill slides behind the open tab, stretching as it goes, and the icon it lands on gives a small bounce |
| [`presentation/view/Navigator.java`](../app/src/main/java/media/mint/app/presentation/view/Navigator.java) | Lets fragments move around the app without knowing about the activity |
| [`presentation/view/Notifications.java`](../app/src/main/java/media/mint/app/presentation/view/Notifications.java) | Tells the user about an image that finished while the app was in the background |
| [`presentation/view/Rows.java`](../app/src/main/java/media/mint/app/presentation/view/Rows.java) | Fills in the rows of the profile and settings cards |
| [`presentation/view/Ui.java`](../app/src/main/java/media/mint/app/presentation/view/Ui.java) | Helpers that many screens share |
| [`presentation/view/about/AboutFragment.java`](../app/src/main/java/media/mint/app/presentation/view/about/AboutFragment.java) | What the app is, and answers to common questions |
| [`presentation/view/activity/ActivityFragment.java`](../app/src/main/java/media/mint/app/presentation/view/activity/ActivityFragment.java) | Who gave the user's images a heart, newest first |
| [`presentation/view/auth/AuthActivity.java`](../app/src/main/java/media/mint/app/presentation/view/auth/AuthActivity.java) | Sign in with Google, the only way into the app |
| [`presentation/view/create/CreateFragment.java`](../app/src/main/java/media/mint/app/presentation/view/create/CreateFragment.java) | Write or say what to see, choose a style and a shape, and make the image |
| [`presentation/view/create/ModelTreeDialog.java`](../app/src/main/java/media/mint/app/presentation/view/create/ModelTreeDialog.java) | Picks the model that makes the next image: the models drop out of the model button on Create |
| [`presentation/view/create/PromptBuilderFragment.java`](../app/src/main/java/media/mint/app/presentation/view/create/PromptBuilderFragment.java) | Helps write a prompt: the user says what is in the picture and picks a few words for the place, the light, the mood and so on |
| [`presentation/view/create/VoiceSheet.java`](../app/src/main/java/media/mint/app/presentation/view/create/VoiceSheet.java) | Listens to a spoken prompt |
| [`presentation/view/creations/CreationFragment.java`](../app/src/main/java/media/mint/app/presentation/view/creations/CreationFragment.java) | One generated image, right after it was made or from the gallery |
| [`presentation/view/creations/GalleryFragment.java`](../app/src/main/java/media/mint/app/presentation/view/creations/GalleryFragment.java) | Every image the user made, newest first, with filters and search |
| [`presentation/view/creations/ViewerDialog.java`](../app/src/main/java/media/mint/app/presentation/view/creations/ViewerDialog.java) | The image on its own, full screen, to pinch and zoom |
| [`presentation/view/explore/CreatorFragment.java`](../app/src/main/java/media/mint/app/presentation/view/explore/CreatorFragment.java) | Someone who shares images: their name, their counts, and everything they shared, newest first |
| [`presentation/view/explore/PublicImageFragment.java`](../app/src/main/java/media/mint/app/presentation/view/explore/PublicImageFragment.java) | An image someone shared, with the prompt that made it |
| [`presentation/view/explore/ReportedFragment.java`](../app/src/main/java/media/mint/app/presentation/view/explore/ReportedFragment.java) | The shared images the user reported |
| [`presentation/view/home/HomeFragment.java`](../app/src/main/java/media/mint/app/presentation/view/home/HomeFragment.java) | Where the app opens: a prompt bar, four ways to start, the prompt of the day, styles, recent images and ideas |
| [`presentation/view/ideas/ExploreFragment.java`](../app/src/main/java/media/mint/app/presentation/view/ideas/ExploreFragment.java) | What people make: images they shared, with the prompts that made them, newest or most loved first, and the ones the user gave a heart |
| [`presentation/view/ideas/IdeaFragment.java`](../app/src/main/java/media/mint/app/presentation/view/ideas/IdeaFragment.java) | One prompt idea, ready to be used, copied or saved for later |
| [`presentation/view/ideas/SavedIdeasFragment.java`](../app/src/main/java/media/mint/app/presentation/view/ideas/SavedIdeasFragment.java) | The ideas the user kept with the heart |
| [`presentation/view/legal/LegalActivity.java`](../app/src/main/java/media/mint/app/presentation/view/legal/LegalActivity.java) | Privacy policy or terms |
| [`presentation/view/models/ModelsFragment.java`](../app/src/main/java/media/mint/app/presentation/view/models/ModelsFragment.java) | Every model the server offers, with what each is good at, who runs it, how fast it is and the shapes it makes |
| [`presentation/view/onboarding/OnboardingActivity.java`](../app/src/main/java/media/mint/app/presentation/view/onboarding/OnboardingActivity.java) | What the app does, in three pages |
| [`presentation/view/profile/EditProfileFragment.java`](../app/src/main/java/media/mint/app/presentation/view/profile/EditProfileFragment.java) | Changes the name shown in the app, or deletes the account |
| [`presentation/view/profile/ProfileFragment.java`](../app/src/main/java/media/mint/app/presentation/view/profile/ProfileFragment.java) | The account, a count of what was made, and the way to settings and help |
| [`presentation/view/prompts/PromptsFragment.java`](../app/src/main/java/media/mint/app/presentation/view/prompts/PromptsFragment.java) | Every prompt used before, newest first |
| [`presentation/view/settings/SettingsFragment.java`](../app/src/main/java/media/mint/app/presentation/view/settings/SettingsFragment.java) | How the app looks and makes images, storage, and the server address in development builds |
| [`presentation/view/splash/SplashActivity.java`](../app/src/main/java/media/mint/app/presentation/view/splash/SplashActivity.java) | The Mint animation plays once on lime, the finished logo stays a moment, then the right first screen opens |
| [`presentation/view/styles/StylesFragment.java`](../app/src/main/java/media/mint/app/presentation/view/styles/StylesFragment.java) | Every style with a picture and a line about the look |
| [`presentation/view/tools/DailyPromptFragment.java`](../app/src/main/java/media/mint/app/presentation/view/tools/DailyPromptFragment.java) | A new idea every day, the same for everyone, with the ones from the past week below it |
| [`presentation/view/tools/ShapesFragment.java`](../app/src/main/java/media/mint/app/presentation/view/tools/ShapesFragment.java) | Every shape an image can have, drawn to scale, with what each one suits |
| [`presentation/view/tools/StatsFragment.java`](../app/src/main/java/media/mint/app/presentation/view/tools/StatsFragment.java) | What the user made, how, and in which styles and shapes |
| [`presentation/view/tools/TipsFragment.java`](../app/src/main/java/media/mint/app/presentation/view/tools/TipsFragment.java) | Small changes that make better images, each with a weak prompt, a better one, and a way to try it |
| [`presentation/view/tools/ToolsFragment.java`](../app/src/main/java/media/mint/app/presentation/view/tools/ToolsFragment.java) | The Tools tab: helpers for writing prompts, the library, and ideas, as a grid of cards |

## Layouts

In `mobile/app/src/main/res/`. `activity_*` and `fragment_*` are screens, `item_*` list rows, `sheet_*` bottom sheets, `dialog_*` dialogs and `view_*` parts used in several places.

| File | What it is |
| --- | --- |
| [`layout/activity_auth.xml`](../app/src/main/res/layout/activity_auth.xml) | Used by `AuthActivity` |
| [`layout/activity_legal.xml`](../app/src/main/res/layout/activity_legal.xml) | Used by `LegalActivity` |
| [`layout/activity_main.xml`](../app/src/main/res/layout/activity_main.xml) | Used by `MainActivity`, `NavBarMotion` |
| [`layout/activity_onboarding.xml`](../app/src/main/res/layout/activity_onboarding.xml) | Used by `OnboardingActivity` |
| [`layout/activity_splash.xml`](../app/src/main/res/layout/activity_splash.xml) | Used by `SplashActivity` |
| [`layout/dialog_model_tree.xml`](../app/src/main/res/layout/dialog_model_tree.xml) | Used by `ModelTreeDialog` |
| [`layout/dialog_viewer.xml`](../app/src/main/res/layout/dialog_viewer.xml) | Used by `ViewerDialog` |
| [`layout/fragment_about.xml`](../app/src/main/res/layout/fragment_about.xml) | Used by `AboutFragment` |
| [`layout/fragment_activity.xml`](../app/src/main/res/layout/fragment_activity.xml) | Used by `ActivityFragment` |
| [`layout/fragment_create.xml`](../app/src/main/res/layout/fragment_create.xml) | Used by `CreateFragment` |
| [`layout/fragment_creation.xml`](../app/src/main/res/layout/fragment_creation.xml) | Used by `CreationFragment` |
| [`layout/fragment_creator.xml`](../app/src/main/res/layout/fragment_creator.xml) | Used by `CreatorFragment` |
| [`layout/fragment_daily.xml`](../app/src/main/res/layout/fragment_daily.xml) | Used by `DailyPromptFragment` |
| [`layout/fragment_edit_profile.xml`](../app/src/main/res/layout/fragment_edit_profile.xml) | Used by `EditProfileFragment` |
| [`layout/fragment_explore.xml`](../app/src/main/res/layout/fragment_explore.xml) | Used by `ExploreFragment` |
| [`layout/fragment_gallery.xml`](../app/src/main/res/layout/fragment_gallery.xml) | Used by `GalleryFragment` |
| [`layout/fragment_home.xml`](../app/src/main/res/layout/fragment_home.xml) | Used by `HomeFragment` |
| [`layout/fragment_idea.xml`](../app/src/main/res/layout/fragment_idea.xml) | Used by `IdeaFragment` |
| [`layout/fragment_models.xml`](../app/src/main/res/layout/fragment_models.xml) | Used by `ModelsFragment` |
| [`layout/fragment_profile.xml`](../app/src/main/res/layout/fragment_profile.xml) | Used by `ProfileFragment` |
| [`layout/fragment_prompt_builder.xml`](../app/src/main/res/layout/fragment_prompt_builder.xml) | Used by `PromptBuilderFragment` |
| [`layout/fragment_prompts.xml`](../app/src/main/res/layout/fragment_prompts.xml) | Used by `PromptsFragment` |
| [`layout/fragment_public_image.xml`](../app/src/main/res/layout/fragment_public_image.xml) | Used by `PublicImageFragment` |
| [`layout/fragment_reported.xml`](../app/src/main/res/layout/fragment_reported.xml) | Used by `ReportedFragment` |
| [`layout/fragment_saved_ideas.xml`](../app/src/main/res/layout/fragment_saved_ideas.xml) | Used by `SavedIdeasFragment` |
| [`layout/fragment_settings.xml`](../app/src/main/res/layout/fragment_settings.xml) | Used by `SettingsFragment` |
| [`layout/fragment_shapes.xml`](../app/src/main/res/layout/fragment_shapes.xml) | Used by `ShapesFragment` |
| [`layout/fragment_stats.xml`](../app/src/main/res/layout/fragment_stats.xml) | Used by `StatsFragment` |
| [`layout/fragment_styles.xml`](../app/src/main/res/layout/fragment_styles.xml) | Used by `StylesFragment` |
| [`layout/fragment_tips.xml`](../app/src/main/res/layout/fragment_tips.xml) | Used by `TipsFragment` |
| [`layout/fragment_tools.xml`](../app/src/main/res/layout/fragment_tools.xml) | Used by `ToolsFragment` |
| [`layout/item_activity.xml`](../app/src/main/res/layout/item_activity.xml) | Used by `ActivityAdapter` |
| [`layout/item_creation.xml`](../app/src/main/res/layout/item_creation.xml) | Used by `CreationAdapter` |
| [`layout/item_creation_pending.xml`](../app/src/main/res/layout/item_creation_pending.xml) | Used by `CreationAdapter` |
| [`layout/item_creation_small.xml`](../app/src/main/res/layout/item_creation_small.xml) | Used by `CreationAdapter` |
| [`layout/item_creator_header.xml`](../app/src/main/res/layout/item_creator_header.xml) | Used by `CreatorFragment` |
| [`layout/item_daily.xml`](../app/src/main/res/layout/item_daily.xml) | Used by `DailyPromptFragment` |
| [`layout/item_faq.xml`](../app/src/main/res/layout/item_faq.xml) | Used by `AboutFragment` |
| [`layout/item_feed.xml`](../app/src/main/res/layout/item_feed.xml) | Used by `FeedAdapter` |
| [`layout/item_feed_footer.xml`](../app/src/main/res/layout/item_feed_footer.xml) | Used by `FeedAdapter` |
| [`layout/item_idea.xml`](../app/src/main/res/layout/item_idea.xml) | Used by `IdeaAdapter` |
| [`layout/item_model.xml`](../app/src/main/res/layout/item_model.xml) | Used by `ModelAdapter` |
| [`layout/item_model_bubble.xml`](../app/src/main/res/layout/item_model_bubble.xml) | Used by `ModelTreeView` |
| [`layout/item_onboarding.xml`](../app/src/main/res/layout/item_onboarding.xml) | Used by `OnboardingActivity` |
| [`layout/item_prompt.xml`](../app/src/main/res/layout/item_prompt.xml) | Used by `PromptAdapter` |
| [`layout/item_reported.xml`](../app/src/main/res/layout/item_reported.xml) | Used by `ReportedAdapter` |
| [`layout/item_shape.xml`](../app/src/main/res/layout/item_shape.xml) | Used by `ShapesFragment` |
| [`layout/item_stat_bar.xml`](../app/src/main/res/layout/item_stat_bar.xml) | Used by `StatsFragment` |
| [`layout/item_style.xml`](../app/src/main/res/layout/item_style.xml) | Used by `StyleAdapter` |
| [`layout/item_style_card.xml`](../app/src/main/res/layout/item_style_card.xml) | Used by `StyleCardAdapter` |
| [`layout/item_tip.xml`](../app/src/main/res/layout/item_tip.xml) | Used by `TipsFragment` |
| [`layout/item_tool.xml`](../app/src/main/res/layout/item_tool.xml) | Used by `ToolsFragment` |
| [`layout/item_week_day.xml`](../app/src/main/res/layout/item_week_day.xml) | Used by `StatsFragment` |
| [`layout/sheet_voice.xml`](../app/src/main/res/layout/sheet_voice.xml) | Used by `VoiceSheet` |
| [`layout/view_action.xml`](../app/src/main/res/layout/view_action.xml) | Used by `CreationFragment`, `PublicImageFragment` |
| [`layout/view_chip.xml`](../app/src/main/res/layout/view_chip.xml) | Used by `CreateFragment`, `ExploreFragment`, `GalleryFragment`, `PromptBuilderFragment` |
| [`layout/view_detail_chip.xml`](../app/src/main/res/layout/view_detail_chip.xml) | Used by `CreationFragment`, `DailyPromptFragment`, `IdeaFragment`, `PublicImageFragment`, `StatsFragment` |
| [`layout/view_drawer_header.xml`](../app/src/main/res/layout/view_drawer_header.xml) | Used by `MainActivity` |
| [`layout/view_empty.xml`](../app/src/main/res/layout/view_empty.xml) | Used by `Ui` |
| [`layout/view_header.xml`](../app/src/main/res/layout/view_header.xml) | Used by `Ui` |
| [`layout/view_loading.xml`](../app/src/main/res/layout/view_loading.xml) | Used by `LoadingOverlay` |
| [`layout/view_model_button.xml`](../app/src/main/res/layout/view_model_button.xml) | Included in `fragment_create.xml`, `dialog_model_tree.xml` |
| [`layout/view_quick_action.xml`](../app/src/main/res/layout/view_quick_action.xml) | Used by `HomeFragment` |
| [`layout/view_search.xml`](../app/src/main/res/layout/view_search.xml) | Included in `fragment_explore.xml`, `fragment_gallery.xml`, `fragment_prompts.xml` |
| [`layout/view_section.xml`](../app/src/main/res/layout/view_section.xml) | Used by `HomeFragment` |
| [`layout/view_setting_row.xml`](../app/src/main/res/layout/view_setting_row.xml) | Used by `Rows` |
| [`layout/view_style_tile.xml`](../app/src/main/res/layout/view_style_tile.xml) | Used by `OnboardingActivity` |

## Other resources

In `mobile/app/src/main/res/`:

| File | What it is |
| --- | --- |
| `drawable/bg_*` (52) | Backgrounds: cards, pills, circles, badges, bars, frames and fades: `bg_avatar`, `bg_badge`, `bg_badge_pill`, `bg_bar`, `bg_bar_soft`, `bg_bar_track`, `bg_bottom_panel`, `bg_bubble`, `bg_bubble_block`, `bg_bubble_check`, `bg_bubble_off`, `bg_card`, `bg_card_brand`, `bg_card_danger`, `bg_card_focused`, `bg_card_input`, `bg_circle`, `bg_circle_accent`, `bg_circle_brand`, `bg_circle_error`, `bg_circle_on_brand`, `bg_create_ring`, `bg_fade_bottom`, `bg_fade_top`, `bg_halo`, `bg_handle`, `bg_loading_badge`, `bg_mark_chosen`, `bg_mark_off`, `bg_message_error`, `bg_message_info`, `bg_model_button`, `bg_nav_floating`, `bg_nav_indicator`, `bg_option`, `bg_pill`, `bg_pill_accent`, `bg_pill_brand`, `bg_pill_on_brand`, `bg_prompt_bar`, `bg_quick_action`, `bg_reveal_ring`, `bg_scrim_bottom_rounded`, `bg_segment_track`, `bg_select_off`, `bg_selected_card`, `bg_shape_frame`, `bg_style_frame`, `bg_tile`, `bg_tile_selected`, `bg_tip_example`, `bg_tool_icon` |
| `drawable/fg_*` (3) | Ripples drawn over cards, pills and images: `fg_card_ripple`, `fg_image_ripple`, `fg_pill_ripple` |
| `drawable/divider_*` (2) | Lines between rows: `divider_full`, `divider_inset` |
| `drawable/dot_*` (2) | Dots: `dot_brand`, `dot_soft` |
| `drawable/ic_*` (62) | Icons, 24 dp unless the name says small: `ic_arrow_forward`, `ic_aspect`, `ic_back`, `ic_bell`, `ic_block`, `ic_bookmark`, `ic_calendar`, `ic_chart`, `ic_check`, `ic_check_small`, `ic_chevron`, `ic_close`, `ic_cloud`, `ic_cloud_off`, `ic_collapse`, `ic_copy`, `ic_delete`, `ic_document`, `ic_download`, `ic_edit`, `ic_expand`, `ic_explore`, `ic_flag`, `ic_flame`, `ic_fullscreen`, `ic_google`, `ic_heart`, `ic_heart_outline`, `ic_heart_small`, `ic_help`, `ic_history`, `ic_image`, `ic_info`, `ic_keyboard`, `ic_language`, `ic_launcher_background`, `ic_lightbulb`, `ic_logout`, `ic_magic`, `ic_mail`, `ic_menu`, `ic_mic`, `ic_mic_small`, `ic_model`, `ic_palette`, `ic_person`, `ic_photos`, `ic_play`, `ic_public`, `ic_refresh`, `ic_search`, `ic_select_all`, `ic_settings`, `ic_share`, `ic_shield`, `ic_shuffle`, `ic_sparkle`, `ic_stop`, `ic_sweep`, `ic_tune`, `ic_wallpaper`, `ic_wifi` |
| `drawable/nav_*` (12) | Tab bar icons, outlined and filled, with the selector that switches them: `nav_explore`, `nav_explore_filled`, `nav_explore_outline`, `nav_gallery`, `nav_gallery_filled`, `nav_gallery_outline`, `nav_home`, `nav_home_filled`, `nav_home_outline`, `nav_tools`, `nav_tools_filled`, `nav_tools_outline` |
| `drawable/ratio_*` (5) | Pictures of the five shapes: `ratio_16_9`, `ratio_1_1`, `ratio_3_4`, `ratio_4_3`, `ratio_9_16` |
| `drawable/image_*` (1) | Pictures in the app: `image_error` |
| `drawable/mint_*` (1) | The Mint logo on a lime rounded square, like the app icon: `mint_tile` |
| `drawable/wall_*` (1) | The Mint mark on lime, as a tile of the sign-in picture wall: `wall_logo` |
| `anim/` (6) | Animations for screens, steps and list items: `activity_enter.xml`, `activity_exit.xml`, `grid_rise.xml`, `item_rise.xml`, `step_in.xml`, `step_out.xml` |
| `animator/` (1) | The press animation of buttons and cards: `press.xml` |
| `color/` (13) | Colours that change with the state: selected, pressed, turned off: `button_primary.xml`, `button_primary_text.xml`, `chip_background.xml`, `chip_text.xml`, `drawer_item.xml`, `drawer_item_fill.xml`, `field_stroke.xml`, `nav_icon.xml`, `nav_label.xml`, `segment_background.xml`, `segment_text.xml`, `switch_thumb.xml`, `switch_track.xml` |
| `font/` (5) | Fonts, downloaded from Google Fonts: `dm_sans.xml`, `dm_sans_bold.xml`, `poppins.xml`, `poppins_bold.xml`, `poppins_medium.xml` |
| `menu/` (1) | Menus: `drawer.xml` |
| `xml/` (3) | System rules: backups and the folder shared images come from: `backup_rules.xml`, `data_extraction_rules.xml`, `file_paths.xml` |
| `values-night/` (1) | Colours for the dark theme: `colors.xml` |
| `values-v28/` (1) | Styles for Android 9 and newer: `styles.xml` |
| `values-v31/` (2) | The lime system splash and styles for Android 12 and newer: `styles.xml`, `themes.xml` |
| `raw/` (2) | The splash animation, played once at start, and the loading animation (`loading.json`, Lottie): `loading.json`, `mint_splash.gif` |
| `drawable-nodpi/` (15) | Pictures that aren't scaled: the Mint mark, black on transparent, tinted where it's used, and the 14 photos of the sign-in picture wall (`wall_*.jpg`, 480 × 640, from Unsplash; see design.md): `mint_mark.png`, `wall_balloon.jpg`, `wall_blossom.jpg`, `wall_boat.jpg`, `wall_bridge.jpg`, `wall_cafe.jpg`, `wall_coffee.jpg`, `wall_cow.jpg`, `wall_leopard.jpg`, `wall_lily.jpg`, `wall_neon.jpg`, `wall_peak.jpg`, `wall_rock.jpg`, `wall_santorini.jpg`, `wall_vegetables.jpg` |
| `drawable-mdpi/` (1) | The launcher icon's front, the Mint mark, for each screen density: `ic_launcher_foreground.png` |
| `drawable-hdpi/` (1) | The same, for hdpi screens: `ic_launcher_foreground.png` |
| `drawable-xhdpi/` (1) | The same, for xhdpi screens: `ic_launcher_foreground.png` |
| `drawable-xxhdpi/` (1) | The same, for xxhdpi screens: `ic_launcher_foreground.png` |
| `drawable-xxxhdpi/` (1) | The same, for xxxhdpi screens: `ic_launcher_foreground.png` |
| [`values/attrs.xml`](../app/src/main/res/values/attrs.xml) | Attributes of the custom views |
| [`values/colors.xml`](../app/src/main/res/values/colors.xml) | Colours for the light theme |
| [`values/font_certs.xml`](../app/src/main/res/values/font_certs.xml) | Proves that the fonts come from Google Play services |
| [`values/preloaded_fonts.xml`](../app/src/main/res/values/preloaded_fonts.xml) | Fonts to load early |
| [`values/strings.xml`](../app/src/main/res/values/strings.xml) | Every text, the policy and the terms |
| [`values/styles.xml`](../app/src/main/res/values/styles.xml) | Styles of texts, buttons, fields, chips and rows |
| [`values/themes.xml`](../app/src/main/res/values/themes.xml) | Theme of the app and of the splash |
| `mipmap-*/` (12) | The launcher icon, adaptive for Android 8 and newer, and as pictures for Android 7 |

## Tests

In `mobile/app/src/`:

| File | What it is |
| --- | --- |
| [`androidTest/java/media/mint/app/ExampleInstrumentedTest.java`](../app/src/androidTest/java/media/mint/app/ExampleInstrumentedTest.java) | Template from Android Studio |
| [`test/java/media/mint/app/ExampleUnitTest.java`](../app/src/test/java/media/mint/app/ExampleUnitTest.java) | Template from Android Studio |
| [`test/java/media/mint/app/data/api/ApiErrorsTest.java`](../app/src/test/java/media/mint/app/data/api/ApiErrorsTest.java) | Which sentence the user gets when a request fails |
| [`test/java/media/mint/app/data/api/DevServerTest.java`](../app/src/test/java/media/mint/app/data/api/DevServerTest.java) | How debug builds find the computer that runs the server |
| [`test/java/media/mint/app/data/api/MappersTest.java`](../app/src/test/java/media/mint/app/data/api/MappersTest.java) | Reading the server's JSON, the content too, and what the app sends |
| [`test/java/media/mint/app/data/api/RetryInterceptorTest.java`](../app/src/test/java/media/mint/app/data/api/RetryInterceptorTest.java) | Which requests are tried again, and how often |
| [`test/java/media/mint/app/data/api/SessionGuardTest.java`](../app/src/test/java/media/mint/app/data/api/SessionGuardTest.java) | What requests do with the session, against a server on this computer |
| [`test/java/media/mint/app/data/auth/GoogleSignInTest.java`](../app/src/test/java/media/mint/app/data/auth/GoogleSignInTest.java) | How Google's setup error is recognized, and how the signing key's SHA-1 is written |
| [`test/java/media/mint/app/data/auth/SupabaseRenewTest.java`](../app/src/test/java/media/mint/app/data/auth/SupabaseRenewTest.java) | When renewing a session ends it, and when it must not |
| [`test/java/media/mint/app/data/local/MemoryPreferences.java`](../app/src/test/java/media/mint/app/data/local/MemoryPreferences.java) | SharedPreferences without a phone, for tests |
| [`test/java/media/mint/app/domain/model/IdeaTest.java`](../app/src/test/java/media/mint/app/domain/model/IdeaTest.java) | Search by word and tag, upper and lower case, themes, and the idea's style and shape |
| [`test/java/media/mint/app/domain/model/ImageStyleTest.java`](../app/src/test/java/media/mint/app/domain/model/ImageStyleTest.java) | Styles from the server: finding one, Auto, and an unknown id |
| [`test/java/media/mint/app/domain/model/ModelCatalogTest.java`](../app/src/test/java/media/mint/app/domain/model/ModelCatalogTest.java) | Which model is used when the chosen one is gone, and the shapes a model makes |
| [`test/java/media/mint/app/domain/model/SharingTest.java`](../app/src/test/java/media/mint/app/domain/model/SharingTest.java) | Heart counts, using someone's prompt, making an image again, sharing |
| [`test/java/media/mint/app/domain/usecase/CreationStatsTest.java`](../app/src/test/java/media/mint/app/domain/usecase/CreationStatsTest.java) | Your stats: counts, the last 7 days, days in a row, top styles and words |
| [`test/java/media/mint/app/domain/usecase/DailyIdeasTest.java`](../app/src/test/java/media/mint/app/domain/usecase/DailyIdeasTest.java) | Prompt of the day: every idea before a repeat, never the same two days running |
| [`test/java/media/mint/app/presentation/view/create/PromptBuilderTest.java`](../app/src/test/java/media/mint/app/presentation/view/create/PromptBuilderTest.java) | How Build a prompt joins the chosen words |
| [`test/java/media/mint/app/presentation/view/prompts/PromptsGroupTest.java`](../app/src/test/java/media/mint/app/presentation/view/prompts/PromptsGroupTest.java) | Your prompts counts the same prompt once, newest first |
| [`test/java/media/mint/app/util/DatesTest.java`](../app/src/test/java/media/mint/app/util/DatesTest.java) | Date formats the server may send |
