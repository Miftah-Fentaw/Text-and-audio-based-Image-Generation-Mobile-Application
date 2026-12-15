# Media Hub for Android

Media Hub turns words into images. Type what you want to see or say it out loud, and AI on the server creates the picture. Images are kept in a gallery, where they can be saved, shared, or tried again with other words.

Native Android app in Java and XML, for Android 7 and newer.

> **Status:** the app is finished on the phone's side, but the backend can't create images yet. Accounts exist only on the phone. Details are in [docs/status.md](docs/status.md).

## Start

1. Open this folder in Android Studio and let it sync.
2. Run the app on an emulator or phone.
3. To connect it to the backend, start that on port 8000. The emulator finds it by itself. A phone needs [one change](docs/development.md#connect-to-a-server).

Or from a terminal in this folder:

```bash
./gradlew :app:installDebug
```
```bash
./gradlew :app:testDebugUnitTest
```

## What it does

- **Type it or say it.** Write a prompt, or record up to a minute and listen to it before sending.
- **Eight styles**, from photo to pixel art.
- **Twelve ideas** to start from, with search, themes and saved ideas.
- **Keep looking around** while an image is made. The app says when it's ready.
- **Help with prompts.** Build a prompt from a few words, prompt tips, a shapes guide, a prompt of the day, and your earlier prompts.
- **Gallery** with saving, sharing, wallpapers, favourites, and choosing several images at once.
- **Your stats**: images per day, days in a row, the styles and words you use most.
- **Sign in with Google** only. Debug builds can also use a test user until a Google client ID is set up (see [development.md](docs/development.md#sign-in-with-google)).
- A side menu, light and dark themes, help, and a How it works tour.

## Documentation

| Page | What's in it |
| --- | --- |
| [Features and screens](docs/features.md) | Every screen, button and rule |
| [Architecture](docs/architecture.md) | Layers, navigation, state, and the way from prompt to image |
| [Server API](docs/api.md) | Requests, answers and errors, for whoever builds the backend |
| [Data and privacy](docs/data-and-privacy.md) | What is stored, what is sent, permissions |
| [Design](docs/design.md) | Colours, type, parts and pictures |
| [Development](docs/development.md) | Build, run, test, common changes, problems |
| [Status and release list](docs/status.md) | What was tested, known limits, what's left before publishing |
| [Every file](docs/files.md) | One line about each file in the repository |
