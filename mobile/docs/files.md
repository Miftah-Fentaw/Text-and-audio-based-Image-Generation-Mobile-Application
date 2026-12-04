# Every file

One line about each file in the repository, except build output and personal settings, which stay out of Git. For how the parts work together, see [architecture.md](architecture.md).

## Repository

| File | What it is |
| --- | --- |
| [`.gitignore`](../../.gitignore) | What Git leaves out in the whole repository |
| [`README.md`](../../README.md) | Overview, setup and links to the documentation |
| [`LICENSE`](../../LICENSE) | MIT License |

## Android Studio settings

Shared settings, created and read by Android Studio.

| File | What it is |
| --- | --- |
| [`.idea/.gitignore`](../../.idea/.gitignore) | What Git leaves out in this folder |
| [`.idea/.name`](../../.idea/.name) | Project name |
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
| [`README.md`](../../backend/README.md) | Setup, database table, storage and planned routes |
| [`main.py`](../../backend/main.py) | The FastAPI app. Only `GET /` so far. |
| [`config.py`](../../backend/config.py) | Reads settings from the environment or `.env` |
| [`requirements.txt`](../../backend/requirements.txt) | Python packages |
| [`.env.example`](../../backend/.env.example) | Template for `.env`, with placeholders only |
| [`.gitignore`](../../backend/.gitignore) | What Git leaves out in this folder |
| [`.gitkeep`](../../backend/.gitkeep) | Empty file that kept the folder in Git before it had content |

## Android project

In `mobile/`:

| File | What it is |
| --- | --- |
| [`README.md`](../README.md) | Start page of the app's documentation |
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
| [`app/build.gradle.kts`](../app/build.gradle.kts) | App ID, versions, build types and libraries |
| [`app/src/MediaHubLogo.png`](../app/src/MediaHubLogo.png) | Original robot art, 2000 × 2000. Not part of the installed app. |
| [`app/src/MediaHubSplash.gif`](../app/src/MediaHubSplash.gif) | Original splash animation. Not part of the installed app. |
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

In `mobile/app/src/main/java/com/project/imagegeneration/`:

| File | What it is |
| --- | --- |
| [`MediaHubApp.java`](../app/src/main/java/com/project/imagegeneration/MediaHubApp.java) | First code that runs. Sets up `ServiceLocator` and dark mode. |
| [`util/Constants.java`](../app/src/main/java/com/project/imagegeneration/util/Constants.java) | Server address, time limits and polling |
| [`util/Dates.java`](../app/src/main/java/com/project/imagegeneration/util/Dates.java) | Reads and writes timestamps, and formats them for the screen |
| [`util/ServiceLocator.java`](../app/src/main/java/com/project/imagegeneration/util/ServiceLocator.java) | Decides which class is behind each repository |
| [`util/Validators.java`](../app/src/main/java/com/project/imagegeneration/util/Validators.java) | Checks emails and the password length |
| [`util/NetworkResult.java`](../app/src/main/java/com/project/imagegeneration/util/NetworkResult.java) | Not used. Left over from an earlier version. |

## Domain: models

In `mobile/app/src/main/java/com/project/imagegeneration/domain/model/`:

| File | What it is |
| --- | --- |
| [`GenerationResult.java`](../app/src/main/java/com/project/imagegeneration/domain/model/GenerationResult.java) | What the server answered to a generation request |
| [`HistoryItem.java`](../app/src/main/java/com/project/imagegeneration/domain/model/HistoryItem.java) | An image in the gallery |
| [`Idea.java`](../app/src/main/java/com/project/imagegeneration/domain/model/Idea.java) | A prompt to start from, and how search matches it |
| [`ImageStyle.java`](../app/src/main/java/com/project/imagegeneration/domain/model/ImageStyle.java) | The eight styles and the words they add to a prompt |
| [`Theme.java`](../app/src/main/java/com/project/imagegeneration/domain/model/Theme.java) | What an idea is about |
| [`User.java`](../app/src/main/java/com/project/imagegeneration/domain/model/User.java) | The signed in person, and the initials for the avatar |

## Domain: repository interfaces

In `mobile/app/src/main/java/com/project/imagegeneration/domain/repository/`:

| File | What it is |
| --- | --- |
| [`AuthRepository.java`](../app/src/main/java/com/project/imagegeneration/domain/repository/AuthRepository.java) | Sign up, log in, reset password, edit profile, sign out |
| [`IdeaRepository.java`](../app/src/main/java/com/project/imagegeneration/domain/repository/IdeaRepository.java) | The prompt ideas |
| [`ImageRepository.java`](../app/src/main/java/com/project/imagegeneration/domain/repository/ImageRepository.java) | Generating images and loading the history |
| [`LibraryRepository.java`](../app/src/main/java/com/project/imagegeneration/domain/repository/LibraryRepository.java) | Images and saved ideas of the signed in user |

## Domain: use cases

In `mobile/app/src/main/java/com/project/imagegeneration/domain/usecase/`:

| File | What it is |
| --- | --- |
| [`GenerateFromAudioUseCase.java`](../app/src/main/java/com/project/imagegeneration/domain/usecase/GenerateFromAudioUseCase.java) | Checks that the recording exists, then sends it |
| [`GenerateFromTextUseCase.java`](../app/src/main/java/com/project/imagegeneration/domain/usecase/GenerateFromTextUseCase.java) | Checks that the prompt isn't empty, then sends it |
| [`GetHistoryUseCase.java`](../app/src/main/java/com/project/imagegeneration/domain/usecase/GetHistoryUseCase.java) | Loads the history from the server |

## Data: server

In `mobile/app/src/main/java/com/project/imagegeneration/data/`:

| File | What it is |
| --- | --- |
| [`api/ApiClient.java`](../app/src/main/java/com/project/imagegeneration/data/api/ApiClient.java) | Sets up Retrofit, time limits and the request log |
| [`api/ApiService.java`](../app/src/main/java/com/project/imagegeneration/data/api/ApiService.java) | The four endpoints |
| [`model/GenerationResponseDto.java`](../app/src/main/java/com/project/imagegeneration/data/model/GenerationResponseDto.java) | A generation as the server sends it |
| [`model/HistoryResponseDto.java`](../app/src/main/java/com/project/imagegeneration/data/model/HistoryResponseDto.java) | The history as the server sends it |
| [`model/TextPromptDto.java`](../app/src/main/java/com/project/imagegeneration/data/model/TextPromptDto.java) | The body of a typed prompt |
| [`repository/ImageRepositoryImpl.java`](../app/src/main/java/com/project/imagegeneration/data/repository/ImageRepositoryImpl.java) | Sends prompts, polls for the result and turns errors into messages |

## Data: on the phone

In `mobile/app/src/main/java/com/project/imagegeneration/data/`:

| File | What it is |
| --- | --- |
| [`local/AppPreferences.java`](../app/src/main/java/com/project/imagegeneration/data/local/AppPreferences.java) | Whether the first start is done, and dark mode |
| [`local/LocalAuthRepository.java`](../app/src/main/java/com/project/imagegeneration/data/local/LocalAuthRepository.java) | Accounts that exist only on this phone, until the server has them |
| [`local/LocalIdeaRepository.java`](../app/src/main/java/com/project/imagegeneration/data/local/LocalIdeaRepository.java) | The twelve ideas that come with the app |
| [`local/LocalLibraryRepository.java`](../app/src/main/java/com/project/imagegeneration/data/local/LocalLibraryRepository.java) | Images and saved ideas, separate for each account |
| [`local/PasswordHasher.java`](../app/src/main/java/com/project/imagegeneration/data/local/PasswordHasher.java) | Salted PBKDF2 password hashes |
| [`audio/AudioPlayer.java`](../app/src/main/java/com/project/imagegeneration/data/audio/AudioPlayer.java) | Plays a recording back |
| [`audio/AudioRecorder.java`](../app/src/main/java/com/project/imagegeneration/data/audio/AudioRecorder.java) | Records a voice prompt of up to 60 seconds |
| [`media/ImageExporter.java`](../app/src/main/java/com/project/imagegeneration/data/media/ImageExporter.java) | Copies an image to the photos, or to a file for sharing |

## Presentation: state and view models

In `mobile/app/src/main/java/com/project/imagegeneration/presentation/`:

| File | What it is |
| --- | --- |
| [`state/UiState.java`](../app/src/main/java/com/project/imagegeneration/presentation/state/UiState.java) | Idle, loading, success or error |
| [`viewmodel/AuthViewModel.java`](../app/src/main/java/com/project/imagegeneration/presentation/viewmodel/AuthViewModel.java) | Runs account actions |
| [`viewmodel/HistoryViewModel.java`](../app/src/main/java/com/project/imagegeneration/presentation/viewmodel/HistoryViewModel.java) | The gallery and its refresh from the server |
| [`viewmodel/IdeasViewModel.java`](../app/src/main/java/com/project/imagegeneration/presentation/viewmodel/IdeasViewModel.java) | Search text, theme and results in Explore |
| [`viewmodel/ImageGenerationViewModel.java`](../app/src/main/java/com/project/imagegeneration/presentation/viewmodel/ImageGenerationViewModel.java) | Prompt, style, recording and the image being made |

## Presentation: lists

In `mobile/app/src/main/java/com/project/imagegeneration/presentation/adapter/`:

| File | What it is |
| --- | --- |
| [`CreationAdapter.java`](../app/src/main/java/com/project/imagegeneration/presentation/adapter/CreationAdapter.java) | Images in Gallery and on Home |
| [`IdeaAdapter.java`](../app/src/main/java/com/project/imagegeneration/presentation/adapter/IdeaAdapter.java) | Ideas in Explore, Saved ideas and on Home |
| [`StyleAdapter.java`](../app/src/main/java/com/project/imagegeneration/presentation/adapter/StyleAdapter.java) | Style tiles on Home |

## Presentation: screens

In `mobile/app/src/main/java/com/project/imagegeneration/presentation/view/`:

| File | What it is |
| --- | --- |
| [`MainActivity.java`](../app/src/main/java/com/project/imagegeneration/presentation/view/MainActivity.java) | Hosts everything after logging in: tabs, menu, back button, result messages |
| [`Navigator.java`](../app/src/main/java/com/project/imagegeneration/presentation/view/Navigator.java) | How fragments move around the app |
| [`Ui.java`](../app/src/main/java/com/project/imagegeneration/presentation/view/Ui.java) | Space for system bars, title bars, empty screens, messages, form checks |
| [`splash/SplashActivity.java`](../app/src/main/java/com/project/imagegeneration/presentation/view/splash/SplashActivity.java) | Plays the animation and decides where to go |
| [`onboarding/OnboardingActivity.java`](../app/src/main/java/com/project/imagegeneration/presentation/view/onboarding/OnboardingActivity.java) | Welcome screen |
| [`intro/IntroActivity.java`](../app/src/main/java/com/project/imagegeneration/presentation/view/intro/IntroActivity.java) | How it works, on the first start or later |
| [`intro/IntroPageAdapter.java`](../app/src/main/java/com/project/imagegeneration/presentation/view/intro/IntroPageAdapter.java) | The three pages |
| [`legal/LegalActivity.java`](../app/src/main/java/com/project/imagegeneration/presentation/view/legal/LegalActivity.java) | Privacy policy or terms |
| [`auth/AuthActivity.java`](../app/src/main/java/com/project/imagegeneration/presentation/view/auth/AuthActivity.java) | Hosts the account screens |
| [`auth/SignUpFragment.java`](../app/src/main/java/com/project/imagegeneration/presentation/view/auth/SignUpFragment.java) | Sign up |
| [`auth/SignInFragment.java`](../app/src/main/java/com/project/imagegeneration/presentation/view/auth/SignInFragment.java) | Log in |
| [`auth/ForgotPasswordFragment.java`](../app/src/main/java/com/project/imagegeneration/presentation/view/auth/ForgotPasswordFragment.java) | Reset password |
| [`home/HomeFragment.java`](../app/src/main/java/com/project/imagegeneration/presentation/view/home/HomeFragment.java) | Home tab |
| [`ideas/ExploreFragment.java`](../app/src/main/java/com/project/imagegeneration/presentation/view/ideas/ExploreFragment.java) | Explore tab: ideas with search and themes |
| [`ideas/IdeaFragment.java`](../app/src/main/java/com/project/imagegeneration/presentation/view/ideas/IdeaFragment.java) | One idea, to use, copy or save |
| [`ideas/SavedIdeasFragment.java`](../app/src/main/java/com/project/imagegeneration/presentation/view/ideas/SavedIdeasFragment.java) | Saved ideas |
| [`create/CreateFragment.java`](../app/src/main/java/com/project/imagegeneration/presentation/view/create/CreateFragment.java) | Create tab: type it, say it, and wait for the image |
| [`creations/CreationFragment.java`](../app/src/main/java/com/project/imagegeneration/presentation/view/creations/CreationFragment.java) | One image, to save, share, remove or try again |
| [`creations/GalleryFragment.java`](../app/src/main/java/com/project/imagegeneration/presentation/view/creations/GalleryFragment.java) | Gallery tab |
| [`profile/ProfileFragment.java`](../app/src/main/java/com/project/imagegeneration/presentation/view/profile/ProfileFragment.java) | Profile tab |
| [`profile/EditProfileFragment.java`](../app/src/main/java/com/project/imagegeneration/presentation/view/profile/EditProfileFragment.java) | Name and password |
| [`settings/SettingsFragment.java`](../app/src/main/java/com/project/imagegeneration/presentation/view/settings/SettingsFragment.java) | Settings |
| [`about/AboutFragment.java`](../app/src/main/java/com/project/imagegeneration/presentation/view/about/AboutFragment.java) | About & help |

## Layouts

In `mobile/app/src/main/res/`:

| File | What it is |
| --- | --- |
| [`layout/activity_auth.xml`](../app/src/main/res/layout/activity_auth.xml) | Empty frame for the account screens |
| [`layout/activity_intro.xml`](../app/src/main/res/layout/activity_intro.xml) | How it works, around the pages |
| [`layout/activity_legal.xml`](../app/src/main/res/layout/activity_legal.xml) | Privacy policy and terms |
| [`layout/activity_main.xml`](../app/src/main/res/layout/activity_main.xml) | Tab bar, menu and the frame for the screens |
| [`layout/activity_onboarding.xml`](../app/src/main/res/layout/activity_onboarding.xml) | Welcome |
| [`layout/activity_splash.xml`](../app/src/main/res/layout/activity_splash.xml) | Splash |
| [`layout/fragment_about.xml`](../app/src/main/res/layout/fragment_about.xml) | About & help |
| [`layout/fragment_create.xml`](../app/src/main/res/layout/fragment_create.xml) | Create, with typing, speaking and waiting |
| [`layout/fragment_creation.xml`](../app/src/main/res/layout/fragment_creation.xml) | One image |
| [`layout/fragment_edit_profile.xml`](../app/src/main/res/layout/fragment_edit_profile.xml) | Edit profile |
| [`layout/fragment_explore.xml`](../app/src/main/res/layout/fragment_explore.xml) | Explore |
| [`layout/fragment_forgot_password.xml`](../app/src/main/res/layout/fragment_forgot_password.xml) | Reset password |
| [`layout/fragment_gallery.xml`](../app/src/main/res/layout/fragment_gallery.xml) | Gallery |
| [`layout/fragment_home.xml`](../app/src/main/res/layout/fragment_home.xml) | Home |
| [`layout/fragment_idea.xml`](../app/src/main/res/layout/fragment_idea.xml) | One idea |
| [`layout/fragment_profile.xml`](../app/src/main/res/layout/fragment_profile.xml) | Profile |
| [`layout/fragment_saved_ideas.xml`](../app/src/main/res/layout/fragment_saved_ideas.xml) | Saved ideas |
| [`layout/fragment_settings.xml`](../app/src/main/res/layout/fragment_settings.xml) | Settings |
| [`layout/fragment_sign_in.xml`](../app/src/main/res/layout/fragment_sign_in.xml) | Log in |
| [`layout/fragment_sign_up.xml`](../app/src/main/res/layout/fragment_sign_up.xml) | Sign up |
| [`layout/item_creation.xml`](../app/src/main/res/layout/item_creation.xml) | One image in a grid |
| [`layout/item_idea.xml`](../app/src/main/res/layout/item_idea.xml) | One idea in a grid |
| [`layout/item_intro.xml`](../app/src/main/res/layout/item_intro.xml) | One page of How it works |
| [`layout-land/item_intro.xml`](../app/src/main/res/layout-land/item_intro.xml) | The same page in landscape |
| [`layout/item_style.xml`](../app/src/main/res/layout/item_style.xml) | One style on Home |
| [`layout/nav_header.xml`](../app/src/main/res/layout/nav_header.xml) | Top of the menu, with name and email |
| [`layout/view_chip.xml`](../app/src/main/res/layout/view_chip.xml) | One chip for a theme, style or idea |
| [`layout/view_empty.xml`](../app/src/main/res/layout/view_empty.xml) | Robot, text and button for empty screens |
| [`layout/view_header.xml`](../app/src/main/res/layout/view_header.xml) | Title bar with back and one action |
| [`layout/view_search_header.xml`](../app/src/main/res/layout/view_search_header.xml) | Menu button, text field and button, for Home and Explore |
| [`menu/drawer_menu.xml`](../app/src/main/res/menu/drawer_menu.xml) | Entries of the menu |

## Colours, text and styles

In `mobile/app/src/main/res/`:

| File | What it is |
| --- | --- |
| [`values/colors.xml`](../app/src/main/res/values/colors.xml) | Colours |
| [`values-night/colors.xml`](../app/src/main/res/values-night/colors.xml) | Colours that change in dark mode |
| [`values/strings.xml`](../app/src/main/res/values/strings.xml) | Every fixed text, the twelve prompts, the policy and the terms |
| [`values/styles.xml`](../app/src/main/res/values/styles.xml) | Styles of texts, buttons, fields, chips and rows |
| [`values/themes.xml`](../app/src/main/res/values/themes.xml) | Theme of the app and of the splash |
| [`values-v31/themes.xml`](../app/src/main/res/values-v31/themes.xml) | Splash theme for Android 12 and newer |
| [`values/font_certs.xml`](../app/src/main/res/values/font_certs.xml) | Proves that the fonts come from Google Play services |
| [`values/preloaded_fonts.xml`](../app/src/main/res/values/preloaded_fonts.xml) | Fonts to load early |
| [`font/dm_sans.xml`](../app/src/main/res/font/dm_sans.xml) | DM Sans, regular |
| [`font/dm_sans_bold.xml`](../app/src/main/res/font/dm_sans_bold.xml) | DM Sans, bold |
| [`font/poppins.xml`](../app/src/main/res/font/poppins.xml) | Poppins, regular |
| [`font/poppins_medium.xml`](../app/src/main/res/font/poppins_medium.xml) | Poppins, medium |
| [`font/poppins_bold.xml`](../app/src/main/res/font/poppins_bold.xml) | Poppins, bold |
| [`color/chip_background.xml`](../app/src/main/res/color/chip_background.xml) | Chip background, selected or not |
| [`color/chip_text.xml`](../app/src/main/res/color/chip_text.xml) | Chip text, selected or not |
| [`color/nav_icon.xml`](../app/src/main/res/color/nav_icon.xml) | Tab icon, selected or not |
| [`color/nav_label.xml`](../app/src/main/res/color/nav_label.xml) | Tab label, selected or not |

## Shapes

In `mobile/app/src/main/res/drawable/`:

| File | What it is |
| --- | --- |
| [`bg_banner.xml`](../app/src/main/res/drawable/bg_banner.xml) | Banner on Home |
| [`bg_bottom_bar.xml`](../app/src/main/res/drawable/bg_bottom_bar.xml) | Tab bar |
| [`bg_card_accent.xml`](../app/src/main/res/drawable/bg_card_accent.xml) | Back card on the log in screen |
| [`bg_card_orange.xml`](../app/src/main/res/drawable/bg_card_orange.xml) | Front card on the log in screen |
| [`bg_circle_black.xml`](../app/src/main/res/drawable/bg_circle_black.xml) | Round create button |
| [`bg_circle_orange.xml`](../app/src/main/res/drawable/bg_circle_orange.xml) | Microphone button and badges |
| [`bg_circle_yellow.xml`](../app/src/main/res/drawable/bg_circle_yellow.xml) | Avatar in Profile |
| [`bg_header.xml`](../app/src/main/res/drawable/bg_header.xml) | Title bars |
| [`bg_message.xml`](../app/src/main/res/drawable/bg_message.xml) | Errors and notices |
| [`bg_search.xml`](../app/src/main/res/drawable/bg_search.xml) | Search field |
| [`bg_sheet.xml`](../app/src/main/res/drawable/bg_sheet.xml) | Orange sheet with round top corners |
| [`bg_surface_card.xml`](../app/src/main/res/drawable/bg_surface_card.xml) | Cards |
| [`bg_tile.xml`](../app/src/main/res/drawable/bg_tile.xml) | Idea and style tiles |

## Pictures

In `mobile/app/src/main/res/`:

| File | What it is |
| --- | --- |
| [`drawable-nodpi/mediahub_logo.png`](../app/src/main/res/drawable-nodpi/mediahub_logo.png) | The robot |
| [`drawable/mediahub_splash.gif`](../app/src/main/res/drawable/mediahub_splash.gif) | Splash animation |
| [`drawable/wordmark.xml`](../app/src/main/res/drawable/wordmark.xml) | "Media HUB" lettering |
| [`drawable/paw.xml`](../app/src/main/res/drawable/paw.xml) | Paw in the corner of the first screens |
| [`drawable/dots_1.xml`](../app/src/main/res/drawable/dots_1.xml) | Dots, first one active |
| [`drawable/dots_2.xml`](../app/src/main/res/drawable/dots_2.xml) | Dots, second one active |
| [`drawable/dots_3.xml`](../app/src/main/res/drawable/dots_3.xml) | Dots, third one active |
| [`drawable/image_error.xml`](../app/src/main/res/drawable/image_error.xml) | Shown when an image can't be loaded |
| [`drawable/intro_type.xml`](../app/src/main/res/drawable/intro_type.xml) | How it works, first page |
| [`drawable/intro_say.xml`](../app/src/main/res/drawable/intro_say.xml) | How it works, second page |
| [`drawable/intro_see.xml`](../app/src/main/res/drawable/intro_see.xml) | How it works, third page |
| [`drawable/idea_balloons.xml`](../app/src/main/res/drawable/idea_balloons.xml) | Idea "Hot air balloons" |
| [`drawable/idea_coffee.xml`](../app/src/main/res/drawable/idea_coffee.xml) | Idea "Highland coffee" |
| [`drawable/idea_fox.xml`](../app/src/main/res/drawable/idea_fox.xml) | Idea "Reading fox" |
| [`drawable/idea_garden.xml`](../app/src/main/res/drawable/idea_garden.xml) | Idea "Rooftop garden" |
| [`drawable/idea_lighthouse.xml`](../app/src/main/res/drawable/idea_lighthouse.xml) | Idea "Lighthouse" |
| [`drawable/idea_moon.xml`](../app/src/main/res/drawable/idea_moon.xml) | Idea "Moon fishing" |
| [`drawable/idea_neon.xml`](../app/src/main/res/drawable/idea_neon.xml) | Idea "Neon rain" |
| [`drawable/idea_planet.xml`](../app/src/main/res/drawable/idea_planet.xml) | Idea "Ringed planet" |
| [`drawable/idea_ramen.xml`](../app/src/main/res/drawable/idea_ramen.xml) | Idea "Midnight ramen" |
| [`drawable/idea_skycity.xml`](../app/src/main/res/drawable/idea_skycity.xml) | Idea "Sky city" |
| [`drawable/idea_treehouse.xml`](../app/src/main/res/drawable/idea_treehouse.xml) | Idea "Treehouse" |
| [`drawable/idea_whale.xml`](../app/src/main/res/drawable/idea_whale.xml) | Idea "Star whale" |

## Icons

In `mobile/app/src/main/res/drawable/`:

| File | What it is |
| --- | --- |
| [`style_3d.xml`](../app/src/main/res/drawable/style_3d.xml) | Style "3D" |
| [`style_comic.xml`](../app/src/main/res/drawable/style_comic.xml) | Style "Comic" |
| [`style_illustration.xml`](../app/src/main/res/drawable/style_illustration.xml) | Style "Illustration" |
| [`style_photo.xml`](../app/src/main/res/drawable/style_photo.xml) | Style "Photo" |
| [`style_pixel.xml`](../app/src/main/res/drawable/style_pixel.xml) | Style "Pixel art" |
| [`style_watercolor.xml`](../app/src/main/res/drawable/style_watercolor.xml) | Style "Watercolor" |
| [`ic_back.xml`](../app/src/main/res/drawable/ic_back.xml) | Back |
| [`ic_chevron.xml`](../app/src/main/res/drawable/ic_chevron.xml) | Arrow at the end of a row |
| [`ic_copy.xml`](../app/src/main/res/drawable/ic_copy.xml) | Copy prompt |
| [`ic_delete.xml`](../app/src/main/res/drawable/ic_delete.xml) | Remove an image, clear the gallery |
| [`ic_document.xml`](../app/src/main/res/drawable/ic_document.xml) | Terms of service |
| [`ic_download.xml`](../app/src/main/res/drawable/ic_download.xml) | Save an image |
| [`ic_edit.xml`](../app/src/main/res/drawable/ic_edit.xml) | Type it, edit profile, style "Sketch" |
| [`ic_explore.xml`](../app/src/main/res/drawable/ic_explore.xml) | Explore tab |
| [`ic_heart.xml`](../app/src/main/res/drawable/ic_heart.xml) | Saved idea |
| [`ic_heart_outline.xml`](../app/src/main/res/drawable/ic_heart_outline.xml) | Idea that isn't saved |
| [`ic_help.xml`](../app/src/main/res/drawable/ic_help.xml) | How it works |
| [`ic_home.xml`](../app/src/main/res/drawable/ic_home.xml) | Home tab |
| [`ic_image.xml`](../app/src/main/res/drawable/ic_image.xml) | Gallery tab |
| [`ic_info.xml`](../app/src/main/res/drawable/ic_info.xml) | About & help |
| [`ic_lines.xml`](../app/src/main/res/drawable/ic_lines.xml) | See all |
| [`ic_logout.xml`](../app/src/main/res/drawable/ic_logout.xml) | Sign out |
| [`ic_mic.xml`](../app/src/main/res/drawable/ic_mic.xml) | Say it, and the badge of images made by voice |
| [`ic_moon.xml`](../app/src/main/res/drawable/ic_moon.xml) | Dark mode |
| [`ic_play.xml`](../app/src/main/res/drawable/ic_play.xml) | Play the recording |
| [`ic_plus.xml`](../app/src/main/res/drawable/ic_plus.xml) | Create tab |
| [`ic_profile.xml`](../app/src/main/res/drawable/ic_profile.xml) | Profile tab |
| [`ic_search.xml`](../app/src/main/res/drawable/ic_search.xml) | Search |
| [`ic_settings.xml`](../app/src/main/res/drawable/ic_settings.xml) | Settings |
| [`ic_share.xml`](../app/src/main/res/drawable/ic_share.xml) | Share an image |
| [`ic_shield.xml`](../app/src/main/res/drawable/ic_shield.xml) | Privacy policy |
| [`ic_sparkle.xml`](../app/src/main/res/drawable/ic_sparkle.xml) | Generate, and style "Any" |
| [`ic_stop.xml`](../app/src/main/res/drawable/ic_stop.xml) | Stop recording or playing |

## Launcher icon

In `mobile/app/src/main/res/`:

| File | What it is |
| --- | --- |
| [`drawable/ic_launcher_background.xml`](../app/src/main/res/drawable/ic_launcher_background.xml) | Background of the launcher icon |
| [`drawable-xxxhdpi/ic_launcher_foreground.png`](../app/src/main/res/drawable-xxxhdpi/ic_launcher_foreground.png) | The robot, in front |
| [`mipmap-anydpi-v26/ic_launcher.xml`](../app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml) | Adaptive icon for Android 8 and newer |
| [`mipmap-anydpi-v26/ic_launcher_round.xml`](../app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml) | Round version |
| [`mipmap-mdpi/ic_launcher.png`](../app/src/main/res/mipmap-mdpi/ic_launcher.png) | Icon for Android 7, 48 px |
| [`mipmap-mdpi/ic_launcher_round.png`](../app/src/main/res/mipmap-mdpi/ic_launcher_round.png) | Round icon for Android 7, 48 px |
| [`mipmap-hdpi/ic_launcher.png`](../app/src/main/res/mipmap-hdpi/ic_launcher.png) | Icon for Android 7, 72 px |
| [`mipmap-hdpi/ic_launcher_round.png`](../app/src/main/res/mipmap-hdpi/ic_launcher_round.png) | Round icon for Android 7, 72 px |
| [`mipmap-xhdpi/ic_launcher.png`](../app/src/main/res/mipmap-xhdpi/ic_launcher.png) | Icon for Android 7, 96 px |
| [`mipmap-xhdpi/ic_launcher_round.png`](../app/src/main/res/mipmap-xhdpi/ic_launcher_round.png) | Round icon for Android 7, 96 px |
| [`mipmap-xxhdpi/ic_launcher.png`](../app/src/main/res/mipmap-xxhdpi/ic_launcher.png) | Icon for Android 7, 144 px |
| [`mipmap-xxhdpi/ic_launcher_round.png`](../app/src/main/res/mipmap-xxhdpi/ic_launcher_round.png) | Round icon for Android 7, 144 px |
| [`mipmap-xxxhdpi/ic_launcher.png`](../app/src/main/res/mipmap-xxxhdpi/ic_launcher.png) | Icon for Android 7, 192 px |
| [`mipmap-xxxhdpi/ic_launcher_round.png`](../app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.png) | Round icon for Android 7, 192 px |

## System rules

In `mobile/app/src/main/res/xml/`:

| File | What it is |
| --- | --- |
| [`backup_rules.xml`](../app/src/main/res/xml/backup_rules.xml) | What backups leave out, up to Android 11 |
| [`data_extraction_rules.xml`](../app/src/main/res/xml/data_extraction_rules.xml) | What backups and moving to a new phone leave out, from Android 12 |
| [`file_paths.xml`](../app/src/main/res/xml/file_paths.xml) | The only folder that shared images come from |

## Tests

In `mobile/app/src/`:

| File | What it is |
| --- | --- |
| [`test/java/com/project/imagegeneration/domain/model/IdeaTest.java`](../app/src/test/java/com/project/imagegeneration/domain/model/IdeaTest.java) | Search by word, upper and lower case, themes |
| [`test/java/com/project/imagegeneration/domain/model/ImageStyleTest.java`](../app/src/test/java/com/project/imagegeneration/domain/model/ImageStyleTest.java) | The words each style adds |
| [`test/java/com/project/imagegeneration/util/DatesTest.java`](../app/src/test/java/com/project/imagegeneration/util/DatesTest.java) | Date formats the server may send |
| [`test/java/com/project/imagegeneration/util/ValidatorsTest.java`](../app/src/test/java/com/project/imagegeneration/util/ValidatorsTest.java) | Emails and password length |
| [`test/java/com/project/imagegeneration/data/local/PasswordHasherTest.java`](../app/src/test/java/com/project/imagegeneration/data/local/PasswordHasherTest.java) | Right and wrong passwords, salt, damaged hashes |
| [`test/java/com/project/imagegeneration/ExampleUnitTest.java`](../app/src/test/java/com/project/imagegeneration/ExampleUnitTest.java) | Template from Android Studio |
| [`androidTest/java/com/project/imagegeneration/ExampleInstrumentedTest.java`](../app/src/androidTest/java/com/project/imagegeneration/ExampleInstrumentedTest.java) | Template from Android Studio |
