# Media Hub API

The FastAPI server behind the Media Hub app. It runs on your own computer with a local PostgreSQL database. Sign-in is Supabase, images are kept in Cloudinary, and pictures are made by whichever AI providers you give keys for.

- **Accounts**: the app signs in with Google through Supabase. Every request carries the Supabase access token, and the server checks it. The first request makes the user's row in the local database. Debug builds can also sign in as a test user, which this server signs in itself, with no Supabase.
- **Images**: each image is made by a model the user picks. A finished image goes to Cloudinary, private unless the user shares it.
- **Explore**: images shared as public show to everyone with the prompt that made them. People can heart and report them.

---

## Start

You need Python 3.11 or newer and PostgreSQL.

```bash
cd backend
python3 -m venv venv
source venv/bin/activate
pip install -r requirements.txt
cp .env.example .env
```

Fill in `.env` (next sections), create the database and its tables, and start the server:

```bash
createdb image_generation
alembic upgrade head
uvicorn main:app --host 0.0.0.0 --port 8000 --reload
```

`--host 0.0.0.0` lets a phone on the same Wi-Fi reach the server. Open `http://localhost:8000/docs` to see and try every route.

To just try the app, nothing else is needed: the `.env.example` settings turn on the demo model and test sign-in, and debug builds of the app find this computer by themselves. Supabase, Cloudinary and provider keys can come later.

---

## Settings

All settings are in `.env`. [`.env.example`](.env.example) lists them with a line about each.

### Database

`DATABASE_URL` points at the local PostgreSQL database, for example `postgresql+psycopg2://postgres:password@localhost:5432/image_generation`. Alembic reads the same setting.

### Supabase sign-in

1. Create a project at [supabase.com](https://supabase.com).
2. Put the project's URL in `SUPABASE_URL` (Project Settings › API). The server fetches Supabase's public keys from it to check tokens.
3. If the project still signs tokens with the legacy JWT secret, also set `SUPABASE_JWT_SECRET` (Project Settings › JWT Keys).
4. Optional: `SUPABASE_SERVICE_ROLE_KEY` lets "Delete account" remove the Supabase user too. Keep it secret.

In the Supabase dashboard, under Authentication › Sign In / Providers:

- Turn on **Google**, and add your Google **Web** client ID to its client IDs. The Android app signs in with Google and hands the token to Supabase.

The Android side of this is in [mobile/docs/development.md](../mobile/docs/development.md#sign-in).

### Test sign-in

**Continue as test user** in debug builds of the app signs in with this server alone, through `POST /api/test-sign-in`. Supabase isn't needed for it.

| Setting | Meaning |
| --- | --- |
| `TEST_SIGN_IN_ENABLED` | Allows it. Defaults to the value of `DEBUG`. **Anyone who can reach the server can then use it**, so set it to `false` before others can. |
| `TEST_SIGN_IN_SECRET` | Signs the test sessions. Empty: a new secret at each start, after which the app signs in again by itself. |

Each phone sends a random key it keeps, and the same key is always the same test user, called "Test user" until renamed.

### Cloudinary image storage

Set `CLOUDINARY_URL` (Dashboard › API Keys), or the three parts `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY` and `CLOUDINARY_API_SECRET`. Images go into `CLOUDINARY_FOLDER`.

Images are uploaded as authenticated, so nobody can guess their address. The server hands out signed links, a full image and a smaller one for grids.

Without Cloudinary the server keeps images in `MEDIA_DIR` and serves them under `/media`. That is only for trying things on your own computer.

### Image models

Each provider key turns on that provider's models. The full list, with names and descriptions, is in [`ai/catalog.py`](ai/catalog.py).

| Setting | Models |
| --- | --- |
| `OPENAI_API_KEY` | GPT Image 1, GPT Image 1 Mini |
| `GEMINI_API_KEY` | Imagen 4, Imagen 4 Fast, Gemini 2.5 Flash Image |
| `REPLICATE_API_TOKEN` | FLUX.1 schnell, FLUX.1 dev, FLUX1.1 pro, Ideogram 3 Turbo |
| `STABILITY_API_KEY` | Stable Image Core, Stable Diffusion 3.5 Large, Stable Image Ultra |
| `TOGETHER_API_KEY` | FLUX.1 schnell (Together) |
| `HF_TOKEN` | Stable Diffusion XL |
| `POLLINATIONS_ENABLED=true` | FLUX (Pollinations), free and with no key. Prompts are sent to pollinations.ai. |
| `DEMO_MODEL_ENABLED=true` | Demo: plain test pictures drawn by the server, not AI |

`DEFAULT_MODEL` is used when the app doesn't name one. Left empty, the first model on the list is used.

On start the server copies the catalog into the `ai_models` table. To hide a model without removing its key, set its `is_enabled` to false in that table. The server keeps that choice.

### Voice prompts

When the app is set to send recordings, the server turns them into words with OpenAI (`OPENAI_API_KEY`) or Groq (`GROQ_API_KEY`). `TRANSCRIPTION_PROVIDER` is `auto`, `openai` or `groq`. Without either key a recording is refused with a message, and the user can type, or let the phone turn speech into words.

### Limits

| Setting | What it limits |
| --- | --- |
| `DAILY_IMAGE_LIMIT` | Images one user can make per day |
| `MAX_RUNNING_PER_USER` | Images one user can have in progress at once |
| `GENERATION_TIMEOUT_SECONDS` | How long a provider may take |
| `MAX_AUDIO_MB` | The size of a recording |
| `REPORTS_TO_HIDE` | Reports from different people that take an image out of Explore |

---

## Database

The tables are made by Alembic, from [`models.py`](models.py).

| Table | What's in it |
| --- | --- |
| `users` | One row per Supabase user or test user: name, photo, whether it is a test user (`is_anonymous`), and whether new images are public by default |
| `ai_models` | The models the app can pick, copied from `ai/catalog.py`, with `is_enabled` |
| `generations` | Every image: who made it, the prompt as typed and as sent, style, shape, model, status, `visibility` (`private` or `public`), `published_at`, where it is stored, heart and report counts |
| `favorites` | Who hearted which image |
| `saved_ideas` | Ideas a user saved, by the idea's key |
| `reports` | Who reported which public image, and why |

A public image shows in Explore while it is finished, not hidden, and its owner still exists. `favorite_count` is kept on the image, so sorting Explore by hearts is quick. After `REPORTS_TO_HIDE` reports from different people `is_hidden` is set, and the image leaves Explore. Whoever reports an image stops seeing it at once, until they take the report back. Taking it back lowers the count, but an image already hidden stays hidden.

After changing `models.py`:

```bash
alembic revision --autogenerate -m "what changed"
alembic upgrade head
```

---

## Routes

Every route except `/` and `POST /api/test-sign-in` needs `Authorization: Bearer <access token>`, from Supabase or from the test sign-in. The full requests and answers are in [mobile/docs/api.md](../mobile/docs/api.md), and at `/docs` while the server runs.

| Route | What it does |
| --- | --- |
| `GET /` | Health check |
| `GET /api/models` | The models that can be used now, the default, and whether voice works |
| `POST /api/test-sign-in` | Debug builds: signs in the test user of a key. 404 while `TEST_SIGN_IN_ENABLED` is off. |
| `GET /api/me`, `PATCH /api/me`, `DELETE /api/me` | The signed-in user: read, change name or default visibility, delete with all images |
| `GET /api/me/activity` | Hearts other people gave the user's images, newest first, in pages |
| `POST /api/generate/text` | Start an image from a prompt |
| `POST /api/generate/audio` | Start an image from a recording |
| `GET /api/generations/{id}` | One image of yours, while it is made and after |
| `POST /api/generations/{id}/cancel` | Stop an image in progress |
| `PATCH /api/generations/{id}` | Make an image public or private |
| `DELETE /api/generations/{id}` | Delete an image and its file |
| `GET /api/history`, `DELETE /api/history` | Your images, a page at a time; delete them all |
| `GET /api/feed` | Explore: newest, most hearted, or the ones you hearted; search; one person's images |
| `GET /api/feed/{id}` | One public image |
| `POST /api/feed/{id}/report` | Report a public image |
| `DELETE /api/feed/{id}/report` | Take a report back: the image shows in Explore for that user again |
| `GET /api/reports` | The public images the user reported |
| `GET /api/users/{id}` | A person's public profile |
| `GET /api/favorites`, `PUT` and `DELETE /api/favorites/{id}` | Hearts |
| `GET /api/saved-ideas`, `PUT` and `DELETE /api/saved-ideas/{key}` | Saved ideas |

Images are made in the background. `POST /api/generate/...` answers at once with status `pending`, and the app asks `GET /api/generations/{id}` until it is `completed` or `failed`.

---

## Tests

```bash
pytest
```

The tests use a temporary SQLite database, a test Supabase key, local storage and the demo model, so they need no network, PostgreSQL or keys.

---

## Files

| File | What it does |
| --- | --- |
| `main.py` | Creates the app, syncs the model list, mounts `/media` |
| `config.py` | Reads `.env` |
| `database.py` | The database connection |
| `models.py` | The tables |
| `schemas.py` | Requests and answers |
| `auth.py` | Checks Supabase tokens and test tokens, and finds or makes the user |
| `styles.py` | Styles and shapes |
| `ai/catalog.py` | Every model the server knows |
| `ai/providers.py` | One function per provider |
| `ai/images.py` | Reads and resizes what providers return |
| `ai/transcription.py` | Speech to text |
| `storage/` | Cloudinary, or local files |
| `services/` | Making images and choosing models |
| `routers/` | The routes |
| `alembic/` | Database changes |
| `tests/` | The tests |
