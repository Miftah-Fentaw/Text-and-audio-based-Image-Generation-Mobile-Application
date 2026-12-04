# Server API

This is what the app sends and what it expects back. **The backend does not have these endpoints yet**, only `GET /`. Until they exist, generating an image ends with "This isn't available on the server yet."

The app's side is in `data/api/ApiService.java` and `data/repository/ImageRepositoryImpl.java`. The backend plan, with the database table, is in [backend/README.md](../../backend/README.md).

## Address and time limits

Set in `util/Constants.java`:

| Constant | Value | Meaning |
| --- | --- | --- |
| `BASE_URL` | `http://10.0.2.2:8000/` | The computer that runs the emulator. Must end with `/`. See [development.md](development.md#connect-to-a-server). |
| `CONNECT_TIMEOUT_SECONDS` | 30 | Time to reach the server |
| `READ_TIMEOUT_SECONDS` | 120 | Longest silence while waiting for an answer |
| `POLL_INTERVAL_MS` | 2000 | Pause between status requests |
| `MAX_POLLS` | 90 | Status requests before giving up, about 3 minutes |
| `IMAGE_TIMEOUT_MS` | 30000 | Time limit for loading a finished image |

The app sends **no user ID and no token**. Until it does, the server can't tell users apart, and `/api/history` has to return the same list to everyone.

## A generation

The same object is used in every answer:

```json
{
  "id": "3f0c2a58-5c0b-4f7e-9a53-0a3f6f1f5a10",
  "prompt_text": "a fox reading a book, watercolor painting",
  "input_type": "text",
  "image_url": "https://images.example.com/3f0c2a58.png",
  "status": "completed",
  "error_message": null,
  "created_at": "2026-12-04T10:15:30Z"
}
```

| Field | Needed | Notes |
| --- | --- | --- |
| `id` | Yes | Text. Used for polling, for matching images in the gallery and for remembering removed ones. |
| `prompt_text` | Wanted | For a voice prompt, the words the server heard. If a new image comes without it, the app shows "Voice prompt" or the typed text. In the history it should always be there, because the server's version replaces the one on the phone. |
| `input_type` | In history | `"text"` or `"audio"`. Anything other than `"audio"` counts as typed. |
| `image_url` | When completed | A full address that the phone can open without logging in. It has to keep working, because the app stores the address and not the image. |
| `status` | Yes | `pending`, `processing`, `completed` or `failed` |
| `error_message` | When failed | Shown to the user as it is, so write it for them |
| `created_at` | In history | ISO 8601 in UTC. `2026-12-04T10:15:30Z`, `2026-12-04T10:15:30.123456+00:00` and `2026-12-04 10:15:30+00` all work. The offset is ignored, so other time zones would be read wrongly. |

The names match the `generations` table in the backend plan.

## Endpoints

### `POST /api/generate/text`

```json
{ "prompt": "a fox reading a book, watercolor painting" }
```

The prompt already contains the words of the chosen style. Answers with a generation.

### `POST /api/generate/audio`

`multipart/form-data` with one part named `audio_file`: an `.m4a` file (`audio/mp4`, AAC) of up to 60 seconds. Answers with a generation.

In FastAPI the parameter has to have the same name, and `python-multipart` has to be installed. It is not in `backend/requirements.txt` yet.

```python
@app.post("/api/generate/audio")
async def generate_from_audio(audio_file: UploadFile):
    ...
```

### `GET /api/generations/{id}`

Answers with the generation. The app calls it every 2 seconds while the status is `pending` or `processing`.

### `GET /api/history`

```json
{ "items": [ { "id": "…", "prompt_text": "…", "image_url": "…" } ] }
```

Items without an `id` or an `image_url` are ignored. The order does not matter. There are no pages: the app asks for everything at once.

### How the app reads an answer to a generation

It checks in this order:

1. The HTTP status is not 2xx: error
2. `status` is `failed`: error, with `error_message`
3. `image_url` is there: done
4. `status` is `pending` or `processing` and there is an `id`: ask again in 2 seconds
5. Anything else: error

So a server can either answer at once with the finished image, or answer with `pending` and let the app poll.

## Errors

| What happened | What the user reads |
| --- | --- |
| No connection, or the server is off | Can't reach the server. Check your connection and try again. |
| A time limit passed | The server took too long to answer. Try again. |
| The answer is not valid JSON | The server sent an unexpected answer. Try again. |
| HTTP 404 | This isn't available on the server yet. |
| Another HTTP error with a text in `detail` | That text |
| Another HTTP error | The server had a problem (error *code*). Try again. |
| `status` is `failed` | `error_message`, or: The image couldn't be created. Try a different description. |
| Still not finished after 90 requests | This is taking longer than usual. Check your Gallery in a few minutes. |
| Finished, but no image | The server didn't return an image. Try again. |

`detail` is where FastAPI puts the text of an `HTTPException`, so this reaches the user as written:

```python
raise HTTPException(status_code=429, detail="You've made a lot of images today. Try again tomorrow.")
```

FastAPI's own validation errors (422) have a list in `detail`, not a text. For those the user reads the general message.

## Not in the API yet

Accounts, deleting a generation, telling the server to stop, and any kind of login. [status.md](status.md) lists what each one is needed for.
