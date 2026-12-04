# Data and privacy

What the app keeps, where it keeps it, and what leaves the phone.

## On the phone

Everything is in the app's private storage, which other apps can't read. The preference files hold plain, unencrypted text, apart from the password hashes.

| Where | What | Removed when |
| --- | --- | --- |
| `accounts.xml` | One entry per account (`account:<email>`) with ID, name, email and password hash, and `session`, the email of whoever is signed in | The app is uninstalled. Signing out only removes `session`. |
| `library_<user id>.xml` | `saved_ideas` (idea IDs), `creations` (ID, prompt, image address, date, typed or spoken) and `removed_creations` (IDs) | The user removes images or ideas, or uninstalls. The IDs of removed images are kept, so they don't come back. |
| `app_prefs.xml` | `onboarding_complete` and `dark_mode` | The app is uninstalled |
| Cache, `audio_prompt_<time>.m4a` | A voice recording | Its image is ready, a new recording starts, or the app's main screen is closed. If Android ends the app before that, the file stays until the cache is cleared. |
| Cache, `shared/media_hub.<type>` | The last image that was shared | The next share replaces it |
| Cache, Glide's folder | Copies of images that were shown | Glide or Android needs the space |

The `.xml` files are Android `SharedPreferences`. The values in `accounts.xml` and `library_*.xml` are JSON.

The gallery stores the **address** of each image, not the image. If the server removes an image, it disappears from the gallery once the cached copy is gone. Images the user saved to their photos stay.

### Passwords

`PasswordHasher` stores PBKDF2 (HMAC-SHA1) hashes with 120,000 rounds, a random 16 byte salt and a 160 bit result, as `rounds:salt:hash` in hex. SHA-1 is used because Android only offers the SHA-256 variant from version 8 (API 26), and the app supports version 7 (API 24). Comparing takes the same time whether the password is nearly right or not.

### Backups

Android may back up the app's data to the user's Google account or move it to a new phone. `accounts.xml` is left out, through `res/xml/backup_rules.xml` and `res/xml/data_extraction_rules.xml`. The library files are included, but an account created on a new phone gets a new ID, so it does not find them.

## Sent to the server

| When | What |
| --- | --- |
| Generating from text | The prompt, with the words of the style |
| Generating by voice | The recording |
| While an image is being made | The ID of that generation |
| Opening the gallery | A request for the list, without any details |
| Showing an image | A request to the image's address |

Names, emails and passwords are never sent anywhere. There is no tracking, no advertising and no crash reporting.

The debug build writes one line per request to the log, with the address and the size. It never writes the text or the recording. Release builds don't log requests.

The fonts come from Google Fonts through Google Play services, which download them once.

## Permissions

| Permission | Why | When the user is asked |
| --- | --- | --- |
| `INTERNET` | Reaching the server | Never |
| `ACCESS_NETWORK_STATE` | Lets Glide try again when the connection is back | Never |
| `RECORD_AUDIO` | Voice prompts | On the first tap on the microphone |
| `WRITE_EXTERNAL_STORAGE` | Saving images on Android 9 and older | On the first save, only on those versions |
| `ACCESS_LOCAL_NETWORK` | Reaching a development server, debug builds only | After logging in, until it is allowed, only on Android 17 and newer |

A microphone is not required to install the app. Saving to photos on Android 10 and newer needs no permission, because the app only adds its own images.

## Access from other apps

- `SplashActivity` is the only screen that can be started from outside.
- Shared images go through a `FileProvider` (`<application id>.files`) that can only reach the `shared` cache folder. The app that receives an image may read that one file.

## The texts in the app

The privacy policy and the terms are `privacy_text` and `terms_text` in `res/values/strings.xml`. They are drafts. If the app changes what it stores or sends, change both the policy and this page.
