# Text-and-Audio-Based Image Generation Mobile Application

## Overview

This repository contains a full-stack mobile application system for generating images from written text prompts or voice audio input.

The project is organized as a monorepo containing:
- **`mobile/`**: Native Android application (Java & XML).
- **`backend/`**: Python FastAPI backend service, integrated with Supabase and Cloudflare R2.

---

## 🏗 Technology Stack

| Component | Technology | Description |
| --- | --- | --- |
| **Mobile App** | Android (Java / XML) | Native user interface, voice recording, prompt entry, & image display |
| **Backend API** | Python (FastAPI, Uvicorn) | Handles API endpoints, audio processing, and AI model orchestration |
| **Database** | Supabase (PostgreSQL) | Stores user records, prompt history, and generation metadata |
| **Object Storage** | Cloudflare R2 | S3-compatible cloud storage for generated images & audio files |

---

## 📁 Project Structure

```
ImageGeneration/
├── mobile/                  # Android Native App (Java/XML)
│   ├── app/
│   ├── build.gradle.kts
│   └── settings.gradle.kts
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
3. Update the API base URL in the app to target your local FastAPI server (e.g. `http://10.0.2.2:8000` for Android Emulator).

### 2. Backend Setup (`backend/`)
1. Navigate to `backend/` and follow the instructions in [`backend/README.md`](file:///Users/apple/AndroidStudioProjects/ImageGeneration/backend/README.md).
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
