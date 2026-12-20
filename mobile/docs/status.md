# Status and release list

What works, what doesn't yet, and what has to happen before the app can be published. Last checked in December 2026, version 1.0.

## In short

The app and the server are both built. The server makes images with many models, keeps users, images, hearts, saved ideas and reports in a local PostgreSQL database, stores images in Cloudinary, and checks Supabase sign-ins. The app signs in through Supabase, picks a model, shares images in Explore and keeps the gallery in step with the server.

**Not tried yet against the real services:** Supabase sign-in, Cloudinary and the AI providers need keys that haven't been set. Everything was tested with the server's demo model, local storage and test tokens.

**Renamed.** The app was called Media Hub, with the package `com.project.imagegeneration`, until 19 December 2026. It is now **Mint**, package `media.mint.app`, with the lime, black and white look. A phone that had the old app keeps it as a separate app with its own test user; it can be uninstalled.

## Checked

**Server.** 49 tests pass (`pytest` in `backend/`): signing in with Supabase tokens and as a test user, the user, making images with the demo model, limits, cancelling, sharing, the history and its pages, Explore with sorting, search and pages, hearts, Activity and its pages, reports hiding images, listing them and taking them back, profiles, saved ideas, and deleting images and accounts. The tables were made in PostgreSQL with `alembic upgrade head`, and `alembic check` finds no difference from `models.py`.

**App.** 39 unit tests pass, Android's code checks report no errors, and the debug build compiles. The tests cover reading the server's JSON, choosing a model, heart counts, sharing, and how debug builds find the server.

**Not checked:** signing in with a real Supabase project and Google, images from each AI provider, Cloudinary uploads and signed links, voice prompts sent to the server, every new screen on a phone (Explore, the public image, creator pages, the model picker, sharing toggles, the side menu, Activity, AI models, Reported images, and the Mint splash, icon and colours), Android versions before 17, tablets, and a screen reader.

## Known limits

| Limit | Effect |
| --- | --- |
| Supabase, Cloudinary and providers need keys | Without Supabase only the test user of debug builds can sign in. Without Cloudinary images stay on the server's disk. Without a provider key only the demo model and Pollinations can be offered. |
| Images are made by background tasks in the server process | Restarting the server while images are made leaves them unfinished. They show as failed. |
| Reports only hide images | Nobody reviews them. A user can take their own report back, but an image hidden for everyone by mistake comes back only by changing `is_hidden` in the database. |
| No check of prompts or images for content that isn't allowed | Explore shows whatever people share, until it is reported |
| The gallery copy keeps signed links | They run out after a while; the next sync brings new ones |
| The test user lives in one phone's key | Clearing the app's storage or uninstalling loses the key, and with it the way back to its images |
| Debug builds know the computer's addresses from build time | After the computer moves to another network, build again or set Settings › Server address |
| Ideas are built into the app | Prompt of the day repeats every twelve days |
| English only | See [development.md](development.md#translate-the-app) |

## Before a release

**Server**
- [ ] Run it somewhere reachable, with `https`, a real PostgreSQL and a process manager
- [ ] Set `SUPABASE_URL`, Cloudinary and at least one provider key; turn off `DEMO_MODEL_ENABLED`
- [ ] Set `TEST_SIGN_IN_ENABLED=false` and `DEBUG=false`. Otherwise anyone who reaches the server can sign in as a test user.
- [ ] Move image making to a job queue, so a restart doesn't lose images in progress
- [ ] Check prompts and images for content that isn't allowed, and a way to review reports
- [ ] Decide `DAILY_IMAGE_LIMIT` and the other limits against the providers' prices

**Supabase and Google**
- [ ] Create the Google Cloud OAuth clients (Android and Web), and add the Web client ID to Supabase's Google provider. See [development.md](development.md#sign-in).
- [ ] Add the release key's SHA-1 to the Android OAuth client

**App**
- [ ] Set `api.baseUrl` to the real server, with `https`
- [ ] Remove `android:usesCleartextTraffic="true"` from `AndroidManifest.xml`, which allows unencrypted connections
- [ ] Choose the final application ID. It can't be changed after publishing.
- [ ] Set up a signing key, and keep it out of Git
- [ ] Test on real phones, including an older Android version

**Texts**
- [ ] Have the privacy policy and the terms reviewed. They are drafts and have no contact address. They now cover Supabase, Cloudinary, the AI providers and Explore.
- [ ] Fill in the data safety form in Google Play. [data-and-privacy.md](data-and-privacy.md) has the facts.
