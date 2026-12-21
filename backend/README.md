# Mint API

The FastAPI server behind the Mint app. It runs on your own computer with a local PostgreSQL database. Sign-in is Supabase, images are kept in Cloudinary, and pictures are made by whichever AI providers you give keys for.

- **Accounts**: the app signs in with Google through Supabase. Every request carries the Supabase access token, and the server checks it. The first request makes the user's row in the local database. Google is the only way in: Supabase's anonymous sessions are refused.
- **Images**: each image is made by a model the user picks. A finished image goes to Cloudinary, private unless the user shares it.
- **Explore**: images shared as public show to everyone with the prompt that made them. People can heart and report them.
- **Content**: the ideas, styles, themes, prompt tips and prompt-builder words the app shows are rows in the database, filled from [`seed/`](seed). The app reads them from `GET /api/content`.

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
createdb mint
alembic upgrade head
uvicorn main:app --host 0.0.0.0 --port 8000 --reload
```

`--host 0.0.0.0` lets a phone on the same Wi-Fi reach the server. Open `http://localhost:8000/docs` to see and try every route.

Signing in needs Supabase, set up as below. The `.env.example` settings turn on the free Pollinations model, so images can be made with no key, and debug builds of the app find this computer by themselves. Cloudinary and provider keys can come later.

On start the server adds the app's content from `seed/` to the database, if it isn't there yet. See [The app's content](#the-apps-content).

---

## Settings

All settings are in `.env`. [`.env.example`](.env.example) lists them with a line about each.

### Database

`DATABASE_URL` points at the local PostgreSQL database, for example `postgresql+psycopg2://postgres:password@localhost:5432/mint`. Alembic reads the same setting.

### Supabase sign-in

1. Create a project at [supabase.com](https://supabase.com).
2. Put the project's URL in `SUPABASE_URL` (Project Settings › API). The server fetches Supabase's public keys from it to check tokens.
3. If the project still signs tokens with the legacy JWT secret, also set `SUPABASE_JWT_SECRET` (Project Settings › JWT Keys).
4. Optional: `SUPABASE_SERVICE_ROLE_KEY` lets "Delete account" remove the Supabase user too. Keep it secret.

In the Supabase dashboard, under Authentication › Sign In / Providers:

- Turn on **Google**, and add your Google **Web** client ID to its client IDs. The Android app signs in with Google and hands the token to Supabase.
- Leave **Allow anonymous sign-ins** off. The server refuses anonymous sessions anyway.

The Android side of this is in [mobile/docs/development.md](../mobile/docs/development.md#sign-in).

### Cloudinary image storage

Set either `CLOUDINARY_URL` (Dashboard › API Keys, it looks like `cloudinary://key:secret@cloud`) or the three parts `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY` and `CLOUDINARY_API_SECRET`. You don't need both. `CLOUDINARY_FOLDER` is optional; it defaults to `mint`. If `CLOUDINARY_URL` was pasted with its name in front (`CLOUDINARY_URL=CLOUDINARY_URL=cloudinary://…`), the server takes the part after it; a value that doesn't start with `cloudinary://` is ignored, with a warning at start.

Users' images are uploaded as authenticated, so nobody can guess their address. The server hands out signed links, a full image and a smaller one for grids.

The pictures of the ideas and styles are public, because the app shows them before anyone signs in. They go to `<CLOUDINARY_FOLDER>/content/ideas/<id>` and `…/content/styles/<id>`, in the background after the server starts, and the database keeps their Cloudinary links.

Without Cloudinary the server keeps images in `MEDIA_DIR` and serves them under `/media`, and serves the content pictures from `seed/pictures` under `/content`. That is only for trying things on your own computer.

### Image models

Each provider key turns on that provider's models. The full list, with names and descriptions, is in [`ai/catalog.py`](ai/catalog.py). `GET /api/models` lists every model, with `available` and, for one that isn't, `needs`: the setting that would turn it on. The app shows the ones that aren't set up greyed out, with that setting, and they can't be picked.

| Setting | Models |
| --- | --- |
| `OPENAI_API_KEY` | GPT Image 1, GPT Image 1 Mini |
| `GEMINI_API_KEY` | Imagen 4, Imagen 4 Fast, Gemini 2.5 Flash Image |
| `REPLICATE_API_TOKEN` | FLUX.1 schnell, FLUX.1 dev, FLUX1.1 pro, Ideogram 3 Turbo |
| `STABILITY_API_KEY` | Stable Image Core, Stable Diffusion 3.5 Large, Stable Image Ultra |
| `TOGETHER_API_KEY` | FLUX.1 schnell, through Together |
| `HF_TOKEN` | Stable Diffusion XL |
| `POLLINATIONS_ENABLED=true` | FLUX.1 schnell, free, with no key. Prompts are sent to pollinations.ai, which may refuse a burst of images from one network for a while, and puts a small "pollinations.ai" mark on free images. |

`DEFAULT_MODEL` is used when the app doesn't name one. Left empty, the first model on the list is used.

On start the server copies the catalog into the `ai_models` table. To hide a model without removing its key, set its `is_enabled` to false in that table. The server keeps that choice. A model taken out of the catalog keeps its row, so older images still name it, but it isn't listed or offered any more; the test-pattern model `demo` from earlier versions is one.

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

## The app's content

The ideas, styles, themes, prompt tips and prompt-builder words are kept in [`seed/`](seed) as JSON, one file each, and copied into the database:

| File | Rows |
| --- | --- |
| `themes.json` | 10 themes |
| `styles.json` | 14 styles, each with the words it adds to a prompt |
| `ideas.json` | 60 ideas, 6 per theme, each with a theme, style, shape and tags |
| `tips.json` | 12 prompt tips |
| `prompt_words.json` | 7 groups of prompt-builder words |
| `pictures/ideas/`, `pictures/styles/` | A picture per idea and style, made by AI |

When the server starts, it adds the rows that aren't in the database yet and fills in pictures that were missing. It never changes a row that is there, so changes made in the database stay. To copy the files in by hand:

```bash
python -m seed.load            # add what is missing, as at start
python -m seed.load --update   # write every row again from the files; is_enabled is kept
```

Both upload the content pictures to Cloudinary when it is set up.

### Content pictures

`seed.make_pictures` makes the pictures with one of the server's models: an idea's from its own prompt, style and shape, and every style's from the same scene (a red fox on a mossy rock), so the styles can be compared. It only makes the ones that are missing.

```bash
python -m seed.make_pictures                                  # FLUX through Pollinations, free
python -m seed.make_pictures --pause 46                       # Pollinations without a key: one every 45 seconds
python -m seed.make_pictures --model flux-schnell --again     # all again, with another model
python -m seed.make_pictures --only fox,owl --again           # some again
python -m seed.load                                           # then point the database at them
```

The model's setting has to be in `.env`, or in the command's environment (`POLLINATIONS_ENABLED=true python -m seed.make_pictures`). With ffmpeg installed, pictures are shrunk to 768 pixels on the long side. Pictures from Pollinations' free tier have a small "pollinations.ai" mark in a corner; another model, or a Pollinations key, makes them without it.

---

## Database

The tables are made by Alembic, from [`models.py`](models.py).

| Table | What's in it |
| --- | --- |
| `users` | One row per Supabase user: name, photo, and whether new images are public by default |
| `ai_models` | The models the app can pick, copied from `ai/catalog.py`, with `is_enabled` |
| `generations` | Every image: who made it, the prompt as typed and as sent, style, shape, model, status, `visibility` (`private` or `public`), `published_at`, where it is stored, heart and report counts |
| `favorites` | Who hearted which image |
| `saved_ideas` | Ideas a user saved, by the idea's key |
| `reports` | Who reported which public image, and why |
| `themes` | The themes ideas are grouped by in Explore |
| `styles` | The looks a user can pick: name, a line about it, the words added to the prompt, whether it is black and white, and its picture |
| `ideas` | Prompts to start from: title, the prompt, theme, style, shape, search tags and picture |
| `prompt_tips` | Tips for writing prompts, each with a weak prompt and a better one |
| `prompt_word_groups`, `prompt_words` | The prompt builder's groups (subjects, places, light, mood and so on) and their words |

Every content table has `sort_order`, which sets the order in the app, and `is_enabled`. To take a row out of the app, set `is_enabled` to false rather than deleting it: an idea someone saved stays saved, and the seed won't add it back.

A public image shows in Explore while it is finished, not hidden, and its owner still exists. `favorite_count` is kept on the image, so sorting Explore by hearts is quick. After `REPORTS_TO_HIDE` reports from different people `is_hidden` is set, and the image leaves Explore. Whoever reports an image stops seeing it at once, until they take the report back. Taking it back lowers the count, but an image already hidden stays hidden.

After changing `models.py`:

```bash
alembic revision --autogenerate -m "what changed"
alembic upgrade head
```

---

## Routes

Every route except `/`, `/api/content` and the files under `/content` needs `Authorization: Bearer <Supabase access token>`. The full requests and answers are in [mobile/docs/api.md](../mobile/docs/api.md), and at `/docs` while the server runs.

| Route | What it does |
| --- | --- |
| `GET /` | Health check |
| `GET /api/content` | The ideas, styles, themes, prompt tips and prompt words. No sign-in needed. Sends an `ETag`; with a matching `If-None-Match` it answers 304 with no body. |
| `GET /api/models` | Every model, whether it is set up (`available`) and the setting it needs if not, the default, and whether voice works |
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
| `GET /api/saved-ideas`, `PUT` and `DELETE /api/saved-ideas/{key}` | Saved ideas. Only an idea that is offered can be saved. |

Images are made in the background. `POST /api/generate/...` answers at once with status `pending`, and the app asks `GET /api/generations/{id}` until it is `completed` or `failed`.

---

## Tests

```bash
pytest
```

The tests use a temporary SQLite database, a test Supabase key, local storage and the Pollinations model with a stand-in that draws its pictures on this computer, so they need no network, PostgreSQL or keys.

---

## Files

| File | What it does |
| --- | --- |
| `main.py` | Creates the app, syncs the model list, adds missing content, uploads content pictures to Cloudinary, mounts `/media` and `/content` |
| `config.py` | Reads `.env` |
| `database.py` | The database connection |
| `models.py` | The tables |
| `schemas.py` | Requests and answers |
| `auth.py` | Checks Supabase tokens (signing keys, or the legacy JWT secret), and finds or makes the user |
| `styles.py` | Adds a style's words to a prompt, and the shapes |
| `ai/catalog.py` | Every model the server knows |
| `ai/providers.py` | One function per provider |
| `ai/images.py` | Reads and resizes what providers return |
| `ai/transcription.py` | Speech to text |
| `storage/` | Cloudinary, or local files |
| `services/` | Making images, choosing models, and the app's content (`services/content.py`) |
| `routers/` | The routes |
| `seed/` | The app's content as JSON, its pictures, and the scripts that load it and make the pictures |
| `alembic/` | Database changes |
| `tests/` | The tests |
