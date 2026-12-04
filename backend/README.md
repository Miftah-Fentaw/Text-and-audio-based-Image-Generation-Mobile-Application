# FastAPI Backend Service

Python FastAPI backend for the **Text & Audio-Based Image Generation Mobile Application**.

---

## 🛠 Tech Stack

* **Framework**: FastAPI (Python 3.10+)
* **Database**: [Supabase](https://supabase.com/) (PostgreSQL) — Metadata storage for user requests, prompts, transcriptions, and image URLs.
* **Object Storage**: [Cloudflare R2](https://www.cloudflare.com/developer-platform/r2/) (S3-Compatible) — Storage for generated images and user audio recordings.
* **AI Model API**: External Image Generation Provider (e.g., Hugging Face, Replicate, Stability AI, DALL-E).

---

## 🚀 Environment Setup

1. Copy `.env.example` to `.env`:
   ```bash
   cp .env.example .env
   ```

2. Open `.env` and fill in your actual credentials for Supabase, Cloudflare R2, and AI Model API keys.

3. Create virtual environment and install dependencies:
   ```bash
   python3 -m venv venv
   source venv/bin/activate
   pip install -r requirements.txt
   ```

4. Run the development server:
   ```bash
   uvicorn main:app --reload --port 8000
   ```

---

## 🗄️ Database Setup (Supabase PostgreSQL)

Execute the following SQL in your **Supabase SQL Editor** to create the `generations` table:

```sql
CREATE TABLE IF NOT EXISTS generations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES auth.users(id) ON DELETE SET NULL,
    prompt_text TEXT NOT NULL,
    input_type VARCHAR(10) NOT NULL CHECK (input_type IN ('text', 'audio')),
    audio_file_url VARCHAR(512),
    image_url VARCHAR(512),
    status VARCHAR(20) NOT NULL DEFAULT 'pending' CHECK (status IN ('pending', 'processing', 'completed', 'failed')),
    error_message TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Index for fast user history queries
CREATE INDEX IF NOT EXISTS idx_generations_user_id ON generations(user_id);
CREATE INDEX IF NOT EXISTS idx_generations_created_at ON generations(created_at DESC);
```

---

## ☁️ Cloudflare R2 Object Storage Setup

1. **Create Bucket**: Log in to Cloudflare Dashboard -> **R2** -> **Create bucket** (name it `image-generation-bucket`).
2. **API Tokens**: Go to **Manage R2 API Tokens** -> **Create API Token** (with `Edit` permissions).
3. **Save Credentials**: Copy the **Account ID**, **Access Key ID**, and **Secret Access Key** into `.env`.
4. **Public Access**: Enable R2 Public Bucket or custom domain access in Cloudflare R2 bucket settings so the Android mobile app can display image URLs.

---

## 🔌 API Routes (Planned)

| Endpoint | Method | Description |
| --- | --- | --- |
| `/` | `GET` | Health check endpoint |
| `/api/generate/text` | `POST` | Generate image from text prompt |
| `/api/generate/audio` | `POST` | Transcribe audio & generate image |
| `/api/history` | `GET` | Fetch generation history for mobile user |
| `/api/generations/{id}` | `GET` | Fetch status/details for specific generation ID |

Only `/` exists so far. The requests and answers the Android app expects from the other routes are described in [`mobile/docs/api.md`](../mobile/docs/api.md).
