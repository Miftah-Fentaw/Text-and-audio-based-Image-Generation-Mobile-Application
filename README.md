# Text-and-Audio-Based Image Generation Mobile Application

## Overview

**Media Hub** is an Android app that turns words into images. You type what you want to see or say it out loud, and an AI model on the server creates the picture.

> **Status:** the Android app is finished on the phone's side. The backend only has a health check so far, so it can't create images yet. See [status and release list](mobile/docs/status.md).

The project is organized as a monorepo containing:
- **`mobile/`**: Native Android application (Java & XML).
- **`backend/`**: Python FastAPI backend service, planned to use Supabase and Cloudflare R2.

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
| [Backend](backend/README.md) | Setup, database table and planned routes |

---

## 🏗 Technology Stack

| Component | Technology | Description |
| --- | --- | --- |
| **Mobile App** | Android (Java / XML) | Native user interface, voice recording, prompt entry, & image display |
| **Backend API** | Python (FastAPI, Uvicorn) | Health check today. Planned: API endpoints, audio processing, and AI model orchestration |
| **Database** | Supabase (PostgreSQL) | Planned: user records, prompt history, and generation metadata |
| **Object Storage** | Cloudflare R2 | Planned: S3-compatible storage for generated images & audio files |

---

## 📁 Project Structure

```
ImageGeneration/
├── mobile/                  # Android Native App (Java/XML)
│   ├── app/                 # Source, resources & tests
│   ├── docs/                # Documentation of the app
│   ├── build.gradle.kts
│   ├── settings.gradle.kts
│   └── README.md            # Start here for the app
├── backend/                 # Python FastAPI Backend
│   ├── main.py              # Application entry point
│   ├── config.py            # Settings & Environment variables loader
│   ├── requirements.txt     # Dependencies (FastAPI, Supabase, boto3, etc.)
│   ├── .env.example         # Environment template for Supabase & Cloudflare R2 credentials
│   └── README.md            # Detailed backend & database setup documentation
├── .gitignore
├── LICENSE
└── README.md
```

---

## 🚀 Getting Started

### 1. Mobile App Setup (`mobile/`)
1. Open the `mobile/` directory in **Android Studio**.
2. Sync Gradle dependencies and build the project.
3. Run the app. On the Android Emulator it already points to a server on your computer (`http://10.0.2.2:8000/`). For a phone, see [connect to a server](mobile/docs/development.md#connect-to-a-server).

### 2. Backend Setup (`backend/`)
1. Navigate to `backend/` and follow the instructions in [`backend/README.md`](backend/README.md).
2. Copy `.env.example` to `.env` and configure your **Supabase** and **Cloudflare R2** credentials.
3. Install dependencies and start the server:
   ```bash
   pip install -r requirements.txt
   uvicorn main:app --reload
   ```

---

## 🔒 Security Notice

- Never commit real secrets, API keys, or `.env` files to Git.
- Use `.env.example` to document required configuration variables without exposing credentials.
