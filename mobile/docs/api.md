# Server API

What the app sends and what it expects back. The app is finished on its side: a backend that answers as described here works without any change to the app. The app's side is in `data/api/ApiService.java`, `data/repository/ImageRepositoryImpl.java` and `data/repository/RemoteAuthRepository.java`.

All of this was tested against a stand-in server that follows this page.

## Address and time limits

| Setting | Value | Where | Meaning |
| --- | --- | --- | --- |
| `BASE_URL` | `http://10.0.2.2:8000/` | `app/build.gradle.kts` | Where the app looks first. `10.0.2.2` is the computer that runs the emulator. Must end with `/`. |
| Server address | empty | Settings › Server address | Replaces `BASE_URL` on this phone. **Test connection** next to it checks it. See [development.md](development.md#connect-to-a-server). |
| `SERVER_ACCOUNTS` | `false` | `app/build.gradle.kts` | `true` keeps accounts on the server, with the endpoints under [Accounts](#accounts) |
| `CONNECT_TIMEOUT_SECONDS` | 30 | `util/Constants.java` | Time to reach the server |
| `READ_TIMEOUT_SECONDS` | 120 | `util/Constants.java` | Longest silence while waiting for an answer |
| `POLL_INTERVAL_MS` | 2000 | `util/Constants.java` | Pause between status requests |
| `MAX_POLLS` | 90 | `util/Constants.java` | Status requests before giving up, about 3 minutes |
| `IMAGE_TIMEOUT_MS` | 30000 | `util/Constants.java` | Time limit for loading a finished image |
| `MAX_PROMPT_LENGTH` | 500 | `util/Constants.java` | Longest prompt the user can type |

## Signing in

The app signs in with Google only. Google's sheet hands the app an **ID token**; with `SERVER_ACCOUNTS` set to `true` the app sends it to `POST /api/auth/google`, and every request after that has this header:

```
Authorization: Bearer <access_token>
```

An answer of **401** to a request that had a token ends the session: the app forgets the token and opens the sign-in screen with "Your session has ended. Log in again." The history should only list the user's own images.

With `SERVER_ACCOUNTS` set to `false` (the default), accounts are kept on the phone, one per Google account, and requests carry no token. Then the server can't tell users apart.

## A generation

Every image endpoint answers with this object:

```json
{
  "id": "3f0c2a58-5c0b-4f7e-9a53-0a3f6f1f5a10",
  "prompt_text": "A fox reading a book, watercolor painting",
  "input_type": "text",
  "style": "watercolor",
  "aspect_ratio": "3:4",
  "negative_prompt": "text, blur",
  "image_url": "https://images.example.com/3f0c2a58.png",
  "status": "completed",
  "error_message": null,
  "created_at": "2026-12-15T10:15:30Z"
}
```

| Field | Needed | Notes |
| --- | --- | --- |
| `id` | Yes | Text. Used for polling, cancelling, deleting and matching images in the gallery. |
| `prompt_text` | Wanted | For a recording, the words the server heard. In the history it replaces the text kept on the phone. |
| `input_type` | In history | `"text"` or `"audio"`. `"audio"` marks the image as spoken in the gallery. |
| `style` | In history | One of the style ids below. Used for "Use again" and the details of an image. |
| `aspect_ratio` | In history | One of the shapes below. The gallery sizes the card before the image has loaded. |
| `negative_prompt` | No | What the user asked to leave out, or `null` |
| `image_url` | When completed | A full address the phone can open without logging in. It has to keep working, because the app keeps the address, not the image. |
| `status` | Yes | `pending`, `processing`, `completed` or `failed` |
| `error_message` | When failed | Shown to the user as it is, so write it for them |
| `created_at` | In history | ISO 8601 in UTC, for example `2026-12-15T10:15:30Z` |

**Styles** (`style`): `auto`, `photo`, `illustration`, `3d`, `watercolor`, `sketch`, `comic`, `pixel_art`.

**Shapes** (`aspect_ratio`): `1:1`, `3:4`, `4:3`, `9:16`, `16:9`.

## Images

### `POST /api/generate/text`

```json
{
  "prompt": "A fox reading a book, watercolor painting",
  "negative_prompt": "text, blur",
  "style": "watercolor",
  "aspect_ratio": "3:4",
  "input_type": "text"
}
```

- `prompt` already ends with the words of the style, so a server that ignores `style` still gets the look. `auto` adds no words.
- `negative_prompt` is `null` when the user left it empty.
- `input_type` is `"audio"` when the words came from the phone's speech recognition, and `"text"` when they were typed.

Answers with a generation: either finished, or `pending` / `processing` for the app to poll. **202 Accepted** and **200 OK** both work.

### `POST /api/generate/audio`

Used when Settings › Voice prompts is set to **Send the recording to the server**, and on phones without speech recognition. The app records up to a minute and sends it. `multipart/form-data` with:

| Part | Content |
| --- | --- |
| `audio_file` | An `.m4a` file (`audio/mp4`, AAC), at most 60 seconds |
| `style` | A style id |
| `aspect_ratio` | A shape |
| `negative_prompt` | Only when the user filled it in |

Answers with a generation. `prompt_text` should hold the words the server heard.

In FastAPI the parameter names have to match, and `python-multipart` has to be installed:

```python
@app.post("/api/generate/audio", status_code=202)
async def generate_from_audio(
    audio_file: UploadFile,
    style: str = Form("auto"),
    aspect_ratio: str = Form("1:1"),
    negative_prompt: str | None = Form(None),
):
    ...
```

### `GET /api/generations/{id}`

Answers with the generation. The app asks every 2 seconds while the status is `pending` or `processing`.

### `POST /api/generations/{id}/cancel`

Sent when the user taps **Cancel** while an image is made. The answer is not read. The server should stop working on the image and leave it out of the history.

### `DELETE /api/generations/{id}`

Sent when the user deletes an image, one by one or several at once in the gallery. The answer is not read. The phone also remembers the id, so the image stays hidden even if the server keeps it.

### `GET /api/history`

```json
{ "items": [ { "id": "…", "prompt_text": "…", "image_url": "…", "…": "…" } ] }
```

Generations of the user, in any order: the app sorts them by `created_at`. Items without an `id` or an `image_url` are left out. There are no pages. The app asks when the gallery opens and when it is pulled down.

### `GET /`

The connection check in Settings. Any 2xx answer counts. If the JSON has a `message`, Settings shows it after "Connected:".

```json
{ "status": "ok", "message": "Media Hub server", "database": "ok" }
```

### How the app reads an answer to a generation

In this order:

1. The HTTP status is not 2xx: error (see [Errors](#errors))
2. `status` is `failed`: error, with `error_message`
3. `image_url` is there: done
4. `status` is `pending` or `processing` and there is an `id`: ask again in 2 seconds
5. Anything else: error

## Accounts

Only used when `SERVER_ACCOUNTS` is `true`. There are no passwords: Google proves who the user is.

| Request | Body | Answer |
| --- | --- | --- |
| `POST /api/auth/google` | `{"id_token": "…"}` | Session. Create the account the first time this Google account signs in. |
| `GET /api/auth/me` | | User |
| `PATCH /api/auth/me` | `{"name"}` | User |
| `DELETE /api/auth/me` | | Any 2xx. Delete the account and its images. |

A **session** is `{"access_token": "…", "token_type": "bearer", "user": {…}}`. A **user** is `{"id": "…", "name": "…", "email": "…", "picture": "…"}`; `picture` is the Google profile picture URL and may be missing.

### Checking the ID token

Before trusting `id_token`, the server must check it with Google, for example with `google.oauth2.id_token.verify_oauth2_token(token, requests.Request(), WEB_CLIENT_ID)` from the `google-auth` Python package. That checks the signature, that it hasn't expired, and that `aud` is the same **Web client ID** the app was built with. Use the token's `sub` as the account's key, and `email`, `name` and `picture` for the user. Answer **401** with a `detail` when the token isn't valid.

## Errors

| What happened | What the user reads |
| --- | --- |
| No connection, or the server is off | Can't reach the server. Check your connection and try again. |
| A time limit passed | The server took too long to answer. Try again. |
| The answer is not valid JSON | The server sent an unexpected answer. Try again. |
| Any HTTP error with a text in `detail` | That text |
| HTTP 401 | Your session has ended. Log in again. |
| HTTP 404 or 405 | This isn't available on the server yet. |
| HTTP 413 | The recording is too large. Keep it under a minute. |
| HTTP 429 | You've made a lot of images. Wait a moment and try again. |
| Another HTTP error | The server had a problem (error *code*). Try again. |
| `status` is `failed` | `error_message`, or: The image couldn't be created. Try a different description. |
| Still not finished after 90 requests | This is taking longer than usual. Check your Gallery in a few minutes. |
| Finished, but no image | The server didn't return an image. Try again. |

`detail` is where FastAPI puts the text of an `HTTPException`, so this reaches the user as written:

```python
raise HTTPException(status_code=429, detail="You've made a lot of images today. Try again tomorrow.")
```

FastAPI's own validation errors (422) have a list in `detail`, not a text. For those the user reads the general message.
