<div align="center">

<img src=".github/assets/mint-logo.png" width="180" alt="Mint logo">

# Mint

### Say it. See it.

Mint turns the words you type or speak into images.<br>A native Android app, with its own server, and fifteen AI models to choose from.

<br>

![Android 7+](https://img.shields.io/badge/Android-7%2B-E3F432?style=for-the-badge&logo=android&logoColor=black&labelColor=E3F432&color=000000) ![Java and XML](https://img.shields.io/badge/Java%20%26%20XML-native-E3F432?style=for-the-badge&labelColor=E3F432&color=000000) ![FastAPI](https://img.shields.io/badge/FastAPI-server-E3F432?style=for-the-badge&logo=fastapi&logoColor=black&labelColor=E3F432&color=000000) ![PostgreSQL](https://img.shields.io/badge/PostgreSQL-database-E3F432?style=for-the-badge&logo=postgresql&logoColor=black&labelColor=E3F432&color=000000) [![MIT license](https://img.shields.io/badge/License-MIT-E3F432?style=for-the-badge&labelColor=E3F432&color=000000)](LICENSE)

[**What it does**](#what-it-does) &nbsp;·&nbsp; [**How it works**](#how-it-works) &nbsp;·&nbsp; [**Get started**](#get-started) &nbsp;·&nbsp; [**Models**](#ai-models) &nbsp;·&nbsp; [**Documentation**](#documentation)

<br>

<table>
  <tr>
    <td width="25%"><img src="backend/seed/pictures/ideas/owl.jpg" alt="A snowy owl with yellow eyes on a frosted branch"></td>
    <td width="25%"><img src="backend/seed/pictures/ideas/fox.jpg" alt="A red fox reading an old book by a round window"></td>
    <td width="25%"><img src="backend/seed/pictures/ideas/cherry.jpg" alt="A stone path under cherry trees in full bloom"></td>
    <td width="25%"><img src="backend/seed/pictures/ideas/moon.jpg" alt="An astronaut sitting in front of the moon"></td>
  </tr>
  <tr>
    <td width="25%"><img src="backend/seed/pictures/ideas/pancakes.jpg" alt="A tall stack of pancakes with berries and syrup"></td>
    <td width="25%"><img src="backend/seed/pictures/ideas/dancer.jpg" alt="A ballet dancer on an empty theater stage"></td>
    <td width="25%"><img src="backend/seed/pictures/ideas/waterfall.jpg" alt="A tall waterfall in a green rainforest"></td>
    <td width="25%"><img src="backend/seed/pictures/ideas/cat.jpg" alt="A ginger cat in a yellow raincoat on a wet street"></td>
  </tr>
</table>

<sub>Eight of the sixty ideas that come with Mint, made from their own prompts with the free FLUX model.</sub>

</div>

---

## About

You have a picture in your head. Mint asks you to describe it, in writing or out loud, and hands it to the AI model you pick. You choose the style and the shape, and the finished image lands in your gallery.

**Your images are private** until you decide otherwise. Share one and it appears in Explore with the prompt that made it, so other people can heart it, learn from it, or use the prompt as the start of their own.

**You run the whole thing.** This repository holds the Android app and the server behind it: the accounts, the database, the feed and the connections to the AI providers. A free model works without a provider key, so you can make images before paying for anything.

## What it does

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>Create</h3>
      <ul>
        <li><b>Type or speak.</b> Your words appear live as you talk, ready to check before you generate.</li>
        <li><b>14 styles</b>, from photo and cinematic to watercolor, pixel art and clay.</li>
        <li><b>5 shapes</b>: square, portrait, landscape, story and wide.</li>
        <li><b>Leave things out</b> by saying what you don't want to see, on models that support it.</li>
        <li><b>Keep looking around</b> while an image is made. Mint tells you when it's ready.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>Find your idea</h3>
      <ul>
        <li><b>60 ready-made ideas</b> in ten themes, each with a picture.</li>
        <li><b>Prompt builder</b>: tap words for place, light, mood, colors and view.</li>
        <li><b>Prompt of the day</b> and a <b>Surprise me</b> button.</li>
        <li><b>Prompt tips</b> that show a weak prompt next to a better one.</li>
        <li><b>Your prompts</b>, kept and searchable, to use again.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>Keep and use</h3>
      <ul>
        <li><b>A gallery that follows you</b> to any phone you sign in on.</li>
        <li><b>Save, share or set as wallpaper</b>, and pick several images to share or tidy up at once.</li>
        <li><b>Search and filter</b> by favorites, spoken or typed.</li>
        <li><b>Your stats</b>: images per day, days in a row, and the styles and words you use most.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>Explore</h3>
      <ul>
        <li><b>See what others shared</b>, newest or most hearted, with search.</li>
        <li><b>Use this prompt</b> takes any shared prompt into Create.</li>
        <li><b>Creator pages</b>, and an activity list of the hearts you get.</li>
        <li><b>Reporting</b> hides an image from you at once, and from everyone after several reports.</li>
      </ul>
    </td>
  </tr>
</table>

**And the small things.** Light and dark themes in black, white and one lime. One loading animation throughout. When the connection drops, you stay signed in, your saved gallery still opens, and screens load again by themselves once you're back online.

Every screen is described in [Features and screens](mobile/docs/features.md).

## How it works

```mermaid
flowchart LR
    App["Mint for Android<br/>Java and XML"]
    Server["Mint server<br/>FastAPI"]
    Supabase["Supabase Auth<br/>Google sign-in"]
    DB[("PostgreSQL")]
    AI["AI providers"]
    Cloud["Cloudinary"]

    App -->|signs in| Supabase
    App -->|prompt or recording| Server
    Server -->|checks the sign-in| Supabase
    Server -->|users, images, ideas| DB
    Server -->|makes the image| AI
    Server -->|stores the image| Cloud
    Cloud -->|shows the image| App
```

1. **You sign in with Google.** Supabase turns that into an account, and the server checks it on every request.
2. **You send a prompt.** The server adds the words of your style, queues the image and answers at once.
3. **The model makes it.** The app asks how it's going until the image is ready, even through a short loss of connection.
4. **It's stored privately.** Your images are in Cloudinary behind signed links. Sharing one adds it to Explore.

The ideas, styles, themes and tips live in the database too. Change them there and the app picks them up, with no new build.

### Built with

| Part | Technology | What it does here |
| --- | --- | --- |
| **App** | Java, XML, Material 3, Retrofit, Glide, Lottie | Everything you see. Android 7 and newer. |
| **Server** | Python, FastAPI, SQLAlchemy, Alembic | Making images, Explore, hearts, reports, accounts |
| **Database** | PostgreSQL | Users, images, models, and the app's ideas and styles |
| **Sign-in** | Supabase Auth | Google accounts only, so there are no passwords |
| **Images** | Cloudinary | Generated images, and the pictures of the ideas |

## Get started

You need [Android Studio](https://developer.android.com/studio), Python 3.11 or newer, PostgreSQL, and a free [Supabase](https://supabase.com) project with Google sign-in turned on. Cloudinary and AI provider keys are optional.

### 1. Start the server

```bash
cd backend
python3 -m venv venv
source venv/bin/activate
pip install -r requirements.txt
cp .env.example .env
```

Open `backend/.env` and set `DATABASE_URL` and `SUPABASE_URL`. If you aren't using Cloudinary yet, empty its `CLOUDINARY_URL` line, and images are kept on your computer. Then create the database and start:

```bash
createdb mint
alembic upgrade head
uvicorn main:app --host 0.0.0.0 --port 8000 --reload
```

The first start fills the database with the ideas, styles and tips. Every route can be tried at `http://localhost:8000/docs`.

### 2. Run the app

```bash
cd mobile
cp .env.example .env
```

Put your Supabase URL, its anon key and Google's Web client ID in `mobile/.env`. Then open the `mobile/` folder in Android Studio and run it, or install it from the terminal:

```bash
./gradlew :app:installDebug
```

Tap **Continue with Google** and make your first image. Debug builds find the server by themselves, on an emulator or on a phone on the same network.

> [!TIP]
> Google sign-in needs a few settings in Google Cloud and Supabase. The steps are in [Sign in](mobile/docs/development.md#sign-in), and solutions to common problems are in [When something doesn't work](mobile/docs/development.md#when-something-doesnt-work).

## AI models

Add a provider's key to `backend/.env` and its models can be used. The app lists every model and greys out the ones that aren't set up, with the setting they need.

| Provider | Models | Setting |
| --- | --- | --- |
| **Pollinations** (free) | FLUX.1 schnell | `POLLINATIONS_ENABLED=true` |
| **OpenAI** | GPT Image 1, GPT Image 1 Mini | `OPENAI_API_KEY` |
| **Google** | Imagen 4, Imagen 4 Fast, Gemini 2.5 Flash Image | `GEMINI_API_KEY` |
| **Replicate** | FLUX.1 schnell, FLUX.1 dev, FLUX1.1 pro, Ideogram 3 Turbo | `REPLICATE_API_TOKEN` |
| **Stability AI** | Stable Image Core, Stable Diffusion 3.5 Large, Stable Image Ultra | `STABILITY_API_KEY` |
| **Together AI** | FLUX.1 schnell | `TOGETHER_API_KEY` |
| **Hugging Face** | Stable Diffusion XL | `HF_TOKEN` |

The free model needs no key, but prompts are sent to pollinations.ai, images carry a small mark in the corner, and many images in a row may be refused for a while.

## Project layout

```
.
├── mobile/              The Android app
│   ├── app/             Source, resources and tests
│   └── docs/            Documentation
└── backend/             The server
    ├── ai/              Models, providers, speech to text
    ├── routers/         The routes
    ├── services/        Making images, choosing models, the app's content
    ├── storage/         Cloudinary, or local files
    ├── seed/            Ideas, styles and tips, with their pictures
    ├── alembic/         Database changes
    └── tests/           Server tests
```

Run the tests from each folder. Neither set needs the internet or any keys once the dependencies are installed.

```bash
cd backend && pytest
```

```bash
cd mobile && ./gradlew :app:testDebugUnitTest
```

## Documentation

| Page | What's in it |
| --- | --- |
| [The app](mobile/README.md) | Start here to work on the app |
| [The server](backend/README.md) | Setup, every setting, the tables and routes |
| [Features and screens](mobile/docs/features.md) | Every screen, button and rule |
| [Architecture](mobile/docs/architecture.md) | How the code is organized, sessions, and the way from prompt to image |
| [Server API](mobile/docs/api.md) | Requests, answers and errors |
| [Design](mobile/docs/design.md) | Colors, type, motion and pictures |
| [Data and privacy](mobile/docs/data-and-privacy.md) | What is stored, what is sent, and permissions |
| [Development](mobile/docs/development.md) | Build, test, common changes and problems |
| [Status](mobile/docs/status.md) | What was tested, known limits, and what's left before a release |
| [Every file](mobile/docs/files.md) | One line about each file |

## Status

The app and the server both work, and run on your own computer. Mint isn't in an app store yet; the [release list](mobile/docs/status.md#before-a-release) says what is left.

**Keep your keys safe.** Both `.env` files stay out of Git. Never put the Supabase service role key or a provider key in the app.

## Contributors

The people who make Mint:

<table>
  <tr>
    <td align="center" width="160">
      <a href="https://github.com/Miftah-Fentaw">
        <img src="https://github.com/Miftah-Fentaw.png?size=200" width="100" alt="Miftah Fentaw"><br>
        <b>Miftah Fentaw</b>
      </a><br>
      <sub>@Miftah-Fentaw</sub>
    </td>
  </tr>
</table>

## License

Mint is released under the [MIT License](LICENSE).

<div align="center">
<br>
<img src=".github/assets/mint-logo.png" width="56" alt="">
<br>
<sub>Made with words.</sub>
</div>
