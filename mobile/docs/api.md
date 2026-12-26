# Server API

What the app sends to the Mint server and what it gets back. The server is in [`backend/`](../../backend/README.md); while it runs, `http://localhost:8000/docs` shows the same routes and lets you try them.

The app's side is in `data/api/ApiService.java` (routes), `data/model/ApiDtos.java` (JSON), `data/api/Mappers.java` (JSON to the app's models) and the repositories in `data/repository/`.

## Address and time limits

| Setting | Value | Where | Meaning |
| --- | --- | --- | --- |
| `BASE_URL` | `http://10.0.2.2:8000/` | `API_BASE_URL` in `mobile/.env`, else `app/build.gradle.kts` | Where the app looks first. `10.0.2.2` is the computer that runs the emulator. Must end with `/`. |
| Server address | empty | Settings › Server address | Replaces `BASE_URL` on this phone. **Test connection** next to it checks it. See [development.md](development.md#connect-to-a-server). |
| `DEV_SERVERS` | this computer's addresses, port 8000 | `app/build.gradle.kts`, debug builds only | Tried with `GET /` when the address in use doesn't answer. The first that answers becomes the server address. |
| `CONNECT_TIMEOUT_SECONDS` | 10 | `util/Constants.java` | Time to reach the server |
| `READ_TIMEOUT_SECONDS` | 20 | `util/Constants.java` | Longest silence while waiting for an answer |
| `GENERATE_TIMEOUT_SECONDS` | 120 | `util/Constants.java` | The same for `/api/generate/…`, where the server may turn speech into words first |
| `SIGN_IN_TIMEOUT_SECONDS` | 25 | `util/Constants.java` | Longest time for a whole request to Supabase |
| `RENEW_AHEAD_MS` | 10 minutes | `util/Constants.java` | A token with less time left is renewed when the app is opened |
| `POLL_INTERVAL_MS` | 2000 | `util/Constants.java` | Pause between status requests |
| `MAX_POLLS` | 90 | `util/Constants.java` | Status requests before giving up, about 3 minutes |
| `LONGEST_POLL_INTERVAL_MS` | 8000 | `util/Constants.java` | Longest pause between status requests while none is answered |
| `FOLLOW_LIMIT_MS` | 5 minutes | `util/Constants.java` | The app stops asking about an image after this |
| `IMAGE_TIMEOUT_MS` | 30000 | `util/Constants.java` | Time limit for loading a finished image |
| `MAX_PROMPT_LENGTH` | 500 | `util/Constants.java` | Longest prompt the user can type. The server takes up to 1000. |

## Signing in

The app signs in with **Google through Supabase**, the only way in. The server refuses Supabase's anonymous sessions with **401**.

1. Google's sheet gives the app an ID token. The app asked Google to put the SHA-256 of a random nonce in it.
2. The app sends the token and the raw nonce to Supabase: `POST {SUPABASE_URL}/auth/v1/token?grant_type=id_token` with `{"provider": "google", "id_token": "…", "nonce": "…"}`.
3. Supabase answers with an access token, a refresh token and when the access token expires.
4. The app calls `GET /api/me` on the Mint server with the access token. The server checks the token against Supabase's keys and makes the user's row the first time.

Every Supabase request carries the project's anon key in an `apikey` header. Every Mint request except `GET /` and `GET /api/content` has:

```
Authorization: Bearer <Supabase access token>
```

The tokens are kept in `data/local/TokenStore.java`. A minute before the access token expires, the app swaps the refresh token for a new pair (`grant_type=refresh_token`). If the server still answers **401**, the app does so once and repeats the request. The session ends only when Supabase refuses the refresh token, or the server refuses the new access token too: the app forgets the tokens and opens the sign-in screen with "Your session has ended. Log in again." When Supabase can't be reached the user stays signed in.

The server answers **503**, not 401, when it can't get Supabase's keys to check a token.

Signing out also calls `POST {SUPABASE_URL}/auth/v1/logout`.

## The signed-in user

### `GET /api/me`

```json
{
  "id": "6f1c…",
  "name": "Ada Lovelace",
  "email": "ada@example.com",
  "avatar_url": "https://…",
  "default_visibility": "private",
  "created_at": "2026-12-15T10:00:00Z",
  "stats": {"images": 12, "public_images": 3, "favorites": 5, "spoken": 2},
  "limits": {"daily": 50, "used_today": 4}
}
```

`name`, `email` and `avatar_url` come from Google through Supabase.

### `PATCH /api/me`

`{"name": "Ada"}`, `{"default_visibility": "public"}`, or both. Answers like `GET /api/me`. `default_visibility` is used when a new image doesn't say whether it is public.

### `DELETE /api/me`

Deletes the user, all their images and files, hearts, saved ideas and reports. Answers 204.

## Models

### `GET /api/models`

```json
{
  "items": [
    {
      "id": "flux-schnell",
      "name": "FLUX.1 schnell",
      "description": "Very fast FLUX model. Good for trying ideas.",
      "provider": "Replicate",
      "speed": "fast",
      "aspect_ratios": ["1:1", "3:4", "4:3", "9:16", "16:9"],
      "supports_negative_prompt": false,
      "available": true,
      "needs": null
    },
    {
      "id": "gpt-image-1",
      "name": "GPT Image 1",
      "description": "OpenAI's image model. Follows long prompts closely and is good with words in pictures.",
      "provider": "OpenAI",
      "speed": "slow",
      "aspect_ratios": ["1:1", "3:4", "4:3", "9:16", "16:9"],
      "supports_negative_prompt": false,
      "available": false,
      "needs": "OPENAI_API_KEY"
    }
  ],
  "default": "flux-schnell",
  "voice": true
}
```

Every model the server knows is listed, the ones that are set up first. `available` is false when the server doesn't have the model's setting; `needs` names that setting (`OPENAI_API_KEY`, `POLLINATIONS_ENABLED=true` and so on). The app shows those models greyed out with the setting, and they can't be picked. Asking for one anyway gets **400** "GPT Image 1 isn't set up on the server yet. Pick another model." `default` is always an available model, or null when none is. `speed` is `fast`, `standard` or `slow`. `voice` says whether the server can turn recordings into words.

The app keeps the last answer, so the model picker works before the next one arrives. The chosen model is remembered on the phone; when the server no longer offers it, or it isn't set up any more, the app uses `default`, then the first available model.

## The app's content

### `GET /api/content`

Needs no sign-in, because the first pages of the app show it.

```json
{
  "themes": [{"id": "animals", "name": "Animals", "description": "Wild animals, pets and creatures with personality."}],
  "styles": [
    {
      "id": "watercolor",
      "name": "Watercolor",
      "description": "Gentle washes of paint that blend into each other.",
      "prompt_words": "watercolor painting, soft washes, visible paper texture",
      "monochrome": false,
      "picture_url": "https://res.cloudinary.com/…/mint/content/styles/watercolor.jpg"
    }
  ],
  "ideas": [
    {
      "id": "fox",
      "title": "Reading fox",
      "prompt": "A red fox with round brass glasses reading a thick old book by candlelight in a cozy burrow…",
      "theme": "animals",
      "style": "illustration",
      "aspect_ratio": "3:4",
      "tags": ["fox", "books", "candle"],
      "picture_url": "https://res.cloudinary.com/…/mint/content/ideas/fox.jpg"
    }
  ],
  "tips": [
    {
      "id": "subject",
      "title": "Say what's in it",
      "body": "Name the main thing first and say one or two things about it…",
      "before": "a dog",
      "after": "A golden retriever puppy in a red scarf, chasing autumn leaves"
    }
  ],
  "prompt_words": [
    {"id": "subjects", "name": "What's in it", "kind": "subject", "words": ["a red fox reading a book", "…"]},
    {"id": "places", "name": "Where", "kind": "place", "words": ["in a misty forest", "…"]},
    {"id": "lights", "name": "Light", "kind": "words", "words": ["golden hour light", "…"]}
  ]
}
```

- Every list is in the order the app shows it, and only has rows that are switched on.
- `style` on an idea is a style's `id`, or `auto`. `prompt_words` is null for `auto`, which adds nothing.
- `picture_url` is a Cloudinary link when Cloudinary is set up, else a link to `/content/…` on the server itself. It is null when there is no picture yet; the app shows the Mint tile then.
- `prompt_words` groups: `subject` is the prompt builder's Mix it up list, `place` is joined to the subject with a space, `words` groups are added after a comma.
- The answer has an `ETag`. The app keeps the answer and sends `If-None-Match` with that ETag next time; when nothing changed the server answers **304** with no body.

The app keeps the last answer in `content.json` in its files, so ideas, styles and tips show without a connection.

## An image

Image routes answer with this object:

```json
{
  "id": "3f0c2a58-5c0b-4f7e-9a53-0a3f6f1f5a10",
  "status": "completed",
  "input_type": "text",
  "prompt": "A fox reading a book",
  "negative_prompt": null,
  "style": "watercolor",
  "aspect_ratio": "3:4",
  "model": {"id": "flux-schnell", "name": "FLUX.1 schnell", "provider": "Replicate"},
  "visibility": "private",
  "image_url": "https://res.cloudinary.com/…",
  "thumbnail_url": "https://res.cloudinary.com/…",
  "width": 768,
  "height": 1024,
  "error_message": null,
  "favorite_count": 0,
  "is_favorite": false,
  "created_at": "2026-12-15T10:00:00Z",
  "completed_at": "2026-12-15T10:00:07Z",
  "published_at": null
}
```

- `status` is `pending`, `processing`, `completed`, `failed` or `cancelled`.
- `prompt` is the user's own words. The server adds the style's words before sending it to the model.
- `input_type` is `audio` when the words were spoken, on the phone or on the server.
- `image_url` and `thumbnail_url` are signed Cloudinary links, or `/media/…` on the server when Cloudinary isn't set up. The app shows `thumbnail_url` in grids and `image_url` everywhere else.
- `visibility` is `private` or `public`. `published_at` is when it first showed in Explore. Making it private and public again keeps its place.

### `POST /api/generate/text`

```json
{
  "prompt": "A fox reading a book",
  "negative_prompt": null,
  "style": "watercolor",
  "aspect_ratio": "3:4",
  "model": "flux-schnell",
  "visibility": "public",
  "input_type": "text"
}
```

Only `prompt` is needed. `style` is a style `id` from `GET /api/content`; one the server doesn't offer becomes `auto`; `aspect_ratio` one of `1:1`, `3:4`, `4:3`, `9:16` and `16:9`. A missing `model` uses the server's default; a missing `visibility` uses the user's `default_visibility`. `input_type` is `audio` when the phone turned speech into the words.

Answers **202** with the image, usually `pending`. The image is made in the background.

### `POST /api/generate/audio`

A multipart form, for phones set to send recordings to the server:

| Field | Value |
| --- | --- |
| `audio_file` | The recording, `audio/mp4` (`.m4a`) |
| `style`, `aspect_ratio`, `negative_prompt`, `model`, `visibility` | As above |

The server turns the recording into words, then makes the image. Answers 202 like the text route. **503** when the server has no speech-to-text key, **413** when the recording is over `MAX_AUDIO_MB`.

### `GET /api/generations/{id}`

The image, while it is made and after. The app asks every 2 seconds:

1. The HTTP status is not 2xx: error (see [Errors](#errors))
2. `status` is `failed` or `cancelled`: error, with `error_message`
3. `image_url` is there: done
4. `status` is `pending` or `processing`: ask again
5. Anything else: error

### `POST /api/generations/{id}/cancel`

Stops an image in progress. Answers with the image.

### `PATCH /api/generations/{id}`

`{"visibility": "public"}` or `{"visibility": "private"}`. An image that is still being made shows in Explore once it is finished. Answers with the image.

### `DELETE /api/generations/{id}`

Deletes the image and its file. Answers 204.

### `GET /api/history`

The user's own images, newest first: `{"items": [image, …], "next_cursor": "…"}`.

| Parameter | Meaning |
| --- | --- |
| `limit` | Up to 100, 50 by default |
| `cursor` | `next_cursor` from the page before. `next_cursor` is null on the last page. |
| `status` | Only images with this status |

The app reads every page (up to 50) when it syncs, and keeps the finished images on the phone.

### `DELETE /api/history`

Deletes all of the user's images. Answers 204.

## Explore

### `GET /api/feed`

Public images: `{"items": [public image, …], "next_cursor": "…"}`.

| Parameter | Meaning |
| --- | --- |
| `sort` | `new` (newest shared first), `top` (most hearted) or `liked` (images this user hearted) |
| `q` | Only images whose prompt has these words |
| `user_id` | Only this person's images |
| `limit` | Up to 60, 30 by default |
| `cursor` | As in the history |

A **public image**:

```json
{
  "id": "3f0c…",
  "prompt": "A lighthouse in a storm",
  "negative_prompt": null,
  "style": "watercolor",
  "aspect_ratio": "16:9",
  "input_type": "text",
  "model": {"id": "imagen-4", "name": "Imagen 4", "provider": "Google"},
  "image_url": "https://…",
  "thumbnail_url": "https://…",
  "width": 1408,
  "height": 768,
  "favorite_count": 5,
  "is_favorite": true,
  "is_mine": false,
  "author": {"id": "6f1c…", "name": "Grace", "avatar_url": null},
  "published_at": "2026-12-15T10:00:00Z"
}
```

Images the user reported are left out for them. An image reported by `REPORTS_TO_HIDE` different people is left out for everyone.

### `GET /api/feed/{id}`

One public image. 404 when it isn't public any more.

### `POST /api/feed/{id}/report`

`{"reason": "spam", "details": null}`. `reason` is `sexual`, `violent`, `hateful`, `harassment`, `spam` or `other`. Answers 204. Reporting your own image answers 400.

### `DELETE /api/feed/{id}/report`

Takes the user's report back, so the image shows in Explore for them again. Answers 204, or 404 when they hadn't reported it. An image already hidden for everyone by reports stays hidden.

### `GET /api/reports`

The public images the user reported, newest report first, at most 100. Images their owner made private since are left out.

```json
{"items": [{"image": {"id": "3f0c…", "prompt": "…", "…": "as GET /api/feed/{id}"}, "reason": "spam", "reported_at": "2026-12-16T08:00:00Z"}]}
```

### `GET /api/users/{id}`

A person's public profile:

```json
{"id": "6f1c…", "name": "Grace", "avatar_url": null, "public_images": 8, "favorites_received": 31, "joined_at": "2026-12-01T09:00:00Z"}
```

## Hearts and saved ideas

| Request | Answer |
| --- | --- |
| `GET /api/favorites` | `{"ids": ["3f0c…", …]}`: images the user hearted, their own and public ones |
| `PUT /api/favorites/{id}` | `{"id": "3f0c…", "is_favorite": true, "favorite_count": 6}` |
| `DELETE /api/favorites/{id}` | The same, with `is_favorite` false |
| `GET /api/saved-ideas` | `{"ids": ["fox-library", …]}`: the keys of saved ideas |
| `PUT /api/saved-ideas/{key}` | 204, or 404 when the server no longer offers that idea |
| `DELETE /api/saved-ideas/{key}` | 204 |

A heart can go on the user's own images and on public ones. The app shows a heart, a gallery change or a saved idea at once, and takes it back with a message if the server refuses it.

### `GET /api/me/activity`

Hearts other people gave the user's images, newest first. The user's own hearts are left out. `limit` (1 to 60, default 30) and `cursor` work as in `GET /api/feed`.

```json
{
  "items": [{
    "image_id": "3f0c…",
    "prompt": "a lighthouse at dusk",
    "thumbnail_url": "https://…",
    "is_public": true,
    "by": {"id": "6f1c…", "name": "Grace", "avatar_url": null},
    "at": "2026-12-16T08:00:00Z"
  }],
  "next_cursor": null
}
```

`is_public` is false when the user has made the image private since.

## Health

### `GET /`

```json
{"status": "online", "database": "connected", "storage": "cloudinary", "models": 3, "voice": true, "message": "Mint server is running with 3 image models."}
```

**Test connection** in Settings uses this. It needs no token.

## Errors

| What happened | What the user reads |
| --- | --- |
| The phone has no connection | You're offline. Check your Wi-Fi or mobile data. |
| Connected, but Android finds no internet | This network has no internet access. Try another Wi-Fi or mobile data. |
| The server is off or can't be reached | Mint's server can't be reached right now. Try again in a moment. |
| A time limit passed | This took too long. Your connection may be slow. Try again. |
| The token couldn't be renewed just now | We couldn't check your sign-in just now. You're still signed in. Try again in a moment. |
| The answer is not valid JSON | The server sent an unexpected answer. Try again. |
| Any HTTP error with a text in `detail` | That text |
| HTTP 502, 503 or 504 | Mint is busy or restarting. Try again in a moment. |
| The session has ended | Your session has ended. Log in again. |
| HTTP 404 or 405 | This isn't available on the server yet. |
| HTTP 413 | The recording is too large. Keep it under a minute. |
| HTTP 429 | You've made a lot of images. Wait a moment and try again. |
| Another HTTP error | The server had a problem (error *code*). Try again. |
| `status` is `failed` | `error_message`, or: The image couldn't be created. Try a different description. |
| The connection was gone too long while an image was made | The connection dropped while your image was being made. It'll be in your gallery once it's ready. |
| Still not finished after 90 requests | This is taking longer than usual. Check your Gallery in a few minutes. |

`detail` is where FastAPI puts the text of an `HTTPException`, and the server writes those for people, so they reach the user as written:

```python
raise HTTPException(status.HTTP_429_TOO_MANY_REQUESTS, "3 images are still being made. Wait for one to finish.")
```

For a field the server didn't accept (422), `detail` is a list; the app shows the first `msg`, without Pydantic's "Value error, " in front.
