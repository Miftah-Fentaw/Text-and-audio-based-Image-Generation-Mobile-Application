# Data and privacy

What the app keeps, where it keeps it, and what leaves the phone.

## On the phone

Everything is in the app's private storage, which other apps can't read. The preference files hold plain, unencrypted text. There are no passwords: signing in is done by Google and Supabase.

| Where | What | Removed when |
| --- | --- | --- |
| `session.xml` | The access token, refresh token, when the access token expires, and the signed-in user (ID, name, email, picture address, whether new images are public) | Signing out, deleting the account, the session ending, or uninstalling |
| `library_<user id>.xml` | A copy of the user's account: `creations` (finished images with prompt, image addresses, model, style, shape, date, public or private, hearts), `favorites` and `saved_ideas` (IDs), and `removing` (images deleted on the phone that the server hasn't confirmed yet) | Signing out, deleting the account, or uninstalling. Each sync replaces it with what the server has. |
| `app_prefs.xml` | First start done, theme, server address, default style and shape, voice settings, save to photos, notifications, the chosen model, the last model list, when each account last looked at Activity, and the words someone was writing when their session ended, until they sign in again | The app is uninstalled |
| Files, `content.json` | The ideas, styles, themes, prompt tips and prompt words the server last sent, and their ETag. The same for everyone; nothing about the user. | The app is uninstalled. Each newer answer replaces it. |
| Cache, `audio_prompt_<time>.m4a` | A voice recording | Its image is ready, a new recording starts, or the app's main screen is closed. If Android ends the app before that, the file stays until the cache is cleared. |
| Cache, `shared/mint.<type>` | The last image that was shared | The next share replaces it |
| Cache, Glide's folder | Copies of images that were shown | Glide or Android needs the space |

The `.xml` files are Android `SharedPreferences`. The values in `session.xml` and `library_*.xml` are JSON.

The gallery stores the **address** of each image, not the image. The addresses are signed Cloudinary links that stop working after a while; the next sync brings fresh ones. Images the user saved to their photos stay.

### Signing in

Google's sheet runs in Google Play services, not in the app. The app gets back an ID token, the email, the name and the profile picture address. The ID token goes once to Supabase, with the nonce the app made for it, and Supabase answers with its own tokens. The Google ID token is not kept. On sign out the app tells Supabase, and asks Android to forget the Google choice, so the account picker shows again next time.

Debug builds also look for the server on the local network: they send `GET /` to the addresses the computer that built the app had. Nothing else is sent to them.

### Backups

Android may back up the app's data to the user's Google account or move it to a new phone. `session.xml` is left out, through `res/xml/backup_rules.xml` and `res/xml/data_extraction_rules.xml`, so a restored phone has to sign in again. The library files and settings are included; the library is replaced at the next sync anyway.

## What leaves the phone

| To | When | What |
| --- | --- | --- |
| Supabase | Signing in, every hour or so, signing out | Google's ID token and the nonce once; then the refresh token |
| The Mint server | Every request | The Supabase access token, when someone is signed in |
| The Mint server | Starting, and coming back to the front, at most once a minute | A request for the content, with the ETag of the copy on the phone. The server doesn't need a sign-in for it. |
| The Mint server | Signing in | Nothing more: the server reads the name, email and picture from the token |
| The Mint server | Generating from text | The prompt as written, what to leave out, style, shape, model, and public or private |
| The Mint server | Generating by voice, when set to send recordings | The recording, with the same choices |
| The Mint server | Using the app | Hearts, saved ideas, sharing and deleting images, reports, name and the default for sharing |
| Cloudinary | Showing an image | A request to the image's signed address |
| Cloudinary, or the Mint server without it | Showing an idea or style picture | A request to the picture's public address |

There is no tracking, no advertising and no crash reporting.

The debug build writes one line per request to the log, with the address and the size. The address includes an Explore search. The `Authorization` and `apikey` headers are hidden, and prompts, tokens and recordings are never written. Release builds don't log requests.

The fonts come from Google Fonts through Google Play services, which download them once.

## On the server

The server is described in [backend/README.md](../../backend/README.md). In short:

- The local database keeps each user's ID, name, email and picture address from Supabase, their images with prompts and choices, hearts, saved ideas and reports.
- Images are in Cloudinary, uploaded as authenticated, so they can only be opened through a signed link the server hands out.
- The prompt, with the style's words, goes to the AI provider of the chosen model. A recording goes to OpenAI or Groq to be turned into words.
- **Public images** are shown in Explore to every signed-in user, with the prompt, what was left out, the style, shape and model, and the creator's name and picture. Making an image private takes it out of Explore at once.
- **Hearts** on someone else's image are shown to its owner in Activity, with the name and picture of who gave them. Nobody else sees who gave a heart, only the count.
- **Reports** are listed only to whoever made them, in Reported images. The owner of a reported image isn't told who reported it.
- Deleting an image deletes its file. Deleting the account deletes the user, their images and files, hearts, saved ideas and reports, and the Supabase user too when the server has the service key.

## Permissions

| Permission | Why | When the user is asked |
| --- | --- | --- |
| `INTERNET` | Reaching Supabase, the server and Cloudinary | Never |
| `ACCESS_NETWORK_STATE` | Shows that the phone is offline, and loads again when the connection is back | Never |
| `RECORD_AUDIO` | Voice prompts | On the first tap on the microphone |
| `WRITE_EXTERNAL_STORAGE` | Saving images on Android 9 and older | On the first save, only on those versions |
| `SET_WALLPAPER` | Setting an image as wallpaper | Never |
| `POST_NOTIFICATIONS` | Saying an image is ready, Android 13 and newer | When the user turns that on |
| `ACCESS_LOCAL_NETWORK` | Reaching a development server, debug builds only | After logging in, until it is allowed, only on Android 17 and newer |

A microphone is not required to install the app. Saving to photos on Android 10 and newer needs no permission, because the app only adds its own images.

## Access from other apps

- `SplashActivity` is the only screen that can be started from outside.
- Shared images go through a `FileProvider` (`<application id>.files`) that can only reach the `shared` cache folder. The app that receives an image may read that one file.

## The texts in the app

The privacy policy and the terms are `privacy_text` and `terms_text` in `res/values/strings.xml`. They are drafts. If the app or the server changes what it stores or sends, change both the policy and this page.
