# Mint

AI images from what you type or say. Android app `media.mint.app`, with its own server.

## Overview

**Mint** is an Android app that turns words into images. You type what you want to see or say it out loud, pick one of many AI models, and the server creates the picture. Images are private unless you share them in Explore, where everyone sees them with the prompt that made them.

> **Status:** the app and the server are both built. Images are made with the free Pollinations model until you add a provider key; Supabase and Cloudinary need your keys. See [status and release list](mobile/docs/status.md).

The project is organized as a monorepo containing:
- **`mobile/`**: Native Android application (Java & XML).
- **`backend/`**: Python FastAPI server with a local PostgreSQL database, Supabase sign-in and Cloudinary image storage.

---

## 📖 Documentation

| Page | What's in it |
| --- | --- |
| [Android app](mobile/README.md) | Start here for the app |
| [Features and screens](mobile/docs/features.md) | Every screen, button and rule |
| [Architecture](mobile/docs/architecture.md) | Layers, navigation, state, and the way from prompt to image |
| [Server API](mobile/docs/api.md) | Requests, answers and errors the app expects |
| [Data and privacy](mobile/docs/data-and-privacy.md) | What is stored, what is sent, permissions |
| [Design](mobile/docs/design.md) | Colours, type, parts and pictures |
| [Development](mobile/docs/development.md) | Build, run, test, common changes, problems |
| [Status and release list](mobile/docs/status.md) | What was tested, known limits, what's left |
| [Every file](mobile/docs/files.md) | One line about each file in the repository |
| [Backend](backend/README.md) | Setup, settings, database tables, routes and tests |

---

## 🏗 Technology Stack

| Component | Technology | Description |
| --- | --- | --- |
| **Mobile App** | Android (Java / XML) | Native user interface, voice recording, prompt entry, & image display |
| **Backend API** | Python (FastAPI, Uvicorn) | Image making with many models, voice prompts, Explore, hearts, reports, accounts |
| **Database** | PostgreSQL, on your own computer | Users, images, models, hearts, saved ideas and reports, and the app's ideas, styles, themes, tips and prompt words, through SQLAlchemy and Alembic |
| **Sign-in** | Supabase Auth | Google sign-in only. The server checks Supabase's tokens. |
| **Image storage** | Cloudinary | Generated images, served through signed links, and the public pictures of the ideas and styles |
| **AI models** | OpenAI, Google, Replicate, Stability AI, Together AI, Hugging Face, Pollinations | Each provider's key turns on its models. The app lists them all and greys out the ones without a key. |

---

## 📁 Project Structure

```
ImageGeneration/             # The repository folder
├── mobile/                  # Android Native App (Java/XML)
│   ├── app/                 # Source, resources & tests
│   ├── docs/                # Documentation of the app
│   ├── build.gradle.kts
│   ├── settings.gradle.kts
│   └── README.md            # Start here for the app
├── backend/                 # Python FastAPI server
│   ├── main.py              # Application entry point
│   ├── config.py            # Reads .env
│   ├── models.py            # Database tables
│   ├── routers/             # The routes
│   ├── ai/                  # Models, providers, speech to text
│   ├── storage/             # Cloudinary, or local files
│   ├── seed/                # The app's content (ideas, styles, tips…) and its pictures
│   ├── alembic/             # Database changes
│   ├── tests/               # pytest
│   ├── requirements.txt     # Dependencies
│   ├── .env.example         # Every setting, with a line about each
│   └── README.md            # Setup, settings, tables and routes
├── .gitignore
├── LICENSE
└── README.md
```

---

## 🚀 Getting Started

### 1. Mobile App Setup (`mobile/`)
1. Open the `mobile/` directory in **Android Studio**.
2. Sync Gradle dependencies and build the project.
3. Copy `mobile/.env.example` to `mobile/.env`, and put your Supabase project's URL and anon key, and Google's Web client ID, in it. See [sign-in](mobile/docs/development.md#sign-in).
4. Run a debug build and tap **Continue with Google**. It finds the server on your computer by itself, on the emulator or on a phone on the same network.

### 2. Backend Setup (`backend/`)
1. Navigate to `backend/` and follow the instructions in [`backend/README.md`](backend/README.md).
2. Copy `.env.example` to `.env`, and fill in the database, **Supabase**, **Cloudinary** and the AI providers you want.
3. Install dependencies, create the tables and start the server:
   ```bash
   pip install -r requirements.txt
   alembic upgrade head
   uvicorn main:app --host 0.0.0.0 --port 8000 --reload
   ```
   On start the server fills the content tables from `backend/seed/`, and uploads their pictures to Cloudinary when it is set up.

---

## 🔒 Security Notice

- Never commit real secrets, API keys, or `.env` files to Git.
- Use `.env.example` to document required configuration variables without exposing credentials.
