# Mint for Android

Mint turns words into images. Type what you want to see or say it out loud, pick an AI model, and the server creates the picture. Images are kept in a gallery, private unless you share them in Explore, where everyone sees them with the prompt that made them.

Native Android app in Java and XML, for Android 7 and newer.

> **Status:** the app and the [server](../backend/README.md) work together. With no provider key the server makes images with the free Pollinations model; Supabase, Cloudinary and the paid AI providers need your keys. Details are in [docs/status.md](docs/status.md).

## Start

1. Open this folder in Android Studio and let it sync.
2. Start the [backend](../backend/README.md) on port 8000, with `--host 0.0.0.0`.
3. Copy `.env.example` to `.env`, and put your Supabase URL and anon key, and Google's Web client ID, in it. See [sign-in](docs/development.md#sign-in).
4. Run a debug build on an emulator, or on a phone on the same network, and tap **Continue with Google**. It finds the server by itself.

Or from a terminal in this folder:

```bash
./gradlew :app:installDebug
```
```bash
./gradlew :app:testDebugUnitTest
```

## What it does

- **Type it or say it.** Write a prompt, or record up to a minute and listen to it before sending.
- **Many AI models**: GPT Image, Imagen, FLUX, Ideogram, Stable Diffusion and more. Every model is listed; the ones the server has no key for are greyed out, with the setting they need.
- **Fourteen styles**, from photo and cinematic to clay, each with a picture of the look.
- **Sixty ideas** in ten themes to start from, each with an AI-made picture, with search, tags and saved ideas.
- **Content from the server.** Ideas, styles, tips and prompt words live in the server's database, so they change without a new app. The app keeps a copy for when it is offline.
- **One loading look.** Every wait shows the Mint animation over the blurred screen, with what is happening.
- **Keep looking around** while an image is made. The app says when it's ready.
- **Help with prompts.** Build a prompt from a few words, prompt tips, a shapes guide, a prompt of the day, and your earlier prompts.
- **Gallery** with saving, sharing, wallpapers, hearts, and choosing several images at once. It follows you to any phone you sign in on.
- **Explore**: images people shared, newest, most hearted or the ones you hearted, with search, creator pages, "Use this prompt" and reporting.
- **Your stats**: images per day, days in a row, the styles and words you use most.
- **Sign in with Google**, through Supabase. It is the only way in.
- A side menu, light and dark themes, help, and a How it works tour.

## Documentation

| Page | What's in it |
| --- | --- |
| [Features and screens](docs/features.md) | Every screen, button and rule |
| [Architecture](docs/architecture.md) | Layers, navigation, state, and the way from prompt to image |
| [Server API](docs/api.md) | Requests, answers and errors between the app, Supabase and the server |
| [Data and privacy](docs/data-and-privacy.md) | What is stored, what is sent, permissions |
| [Design](docs/design.md) | Colours, type, parts and pictures |
| [Development](docs/development.md) | Build, run, test, common changes, problems |
| [Status and release list](docs/status.md) | What was tested, known limits, what's left before publishing |
| [Every file](docs/files.md) | One line about each file in the repository |
