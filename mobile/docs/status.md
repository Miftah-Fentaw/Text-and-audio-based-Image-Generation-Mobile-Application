# Status and release list

What works, what doesn't yet, and what has to happen before the app can be published. Last checked in December 2026, version 1.0.

## In short

The app and the server are both built. The server makes images with many models, keeps users, images, hearts, saved ideas and reports in a local PostgreSQL database, stores images in Cloudinary, and checks Supabase sign-ins. It also keeps the app's content (60 ideas, 14 styles, 10 themes, 12 prompt tips and the prompt builder's words) in the database. The app signs in through Supabase, picks a model, shares images in Explore, keeps the gallery in step with the server, and shows the content from the server.

**Not tried yet against the real services:** Signing in with Google works on a phone. Cloudinary is set up and holds the idea and style pictures. The paid AI providers still need keys; until then the free Pollinations model makes the images, and one was made through it on 20 December 2026. The server's tests use Supabase-style tokens they sign themselves, a stand-in for Pollinations and local storage.

**Renamed.** The app was called Media Hub, with the package `com.project.imagegeneration`, until 19 December 2026. It is now **Mint**, package `media.mint.app`, with the lime, black and white look. A phone that had the old app keeps it as a separate app; it can be uninstalled.

**No test user.** On 20 December 2026 Continue as test user was taken out of the app and the server. Google through Supabase is the only way in, in every build.

**Content from the server.** Also on 20 December 2026 the ideas, styles, themes, tips and prompt words moved out of the app into the server's database, with AI-made pictures kept in Cloudinary, and the model lists started showing every model, with the ones the server isn't set up for greyed out. Every wait in the app now shows the Mint loading animation over a blurred screen, and pulling a list down brings the animation down with it. The demo model, which drew test patterns, was taken out; with no key the free Pollinations model makes real images.

**Sessions and the connection.** On 26 December 2026 the app stopped signing people out when the connection or Supabase fails, and got the offline line, messages that say what is wrong, retries, and loading again when the connection is back.

## Checked

**Server.** 56 tests pass (`pytest` in `backend/`): signing in with Supabase tokens and refusing anonymous ones, answering 503 when a sign-in can't be checked, the user, making images (with a stand-in for Pollinations), hiding a model taken out of the catalog, limits, cancelling, sharing, the history and its pages, Explore with sorting, search and pages, hearts, Activity and its pages, reports hiding images, listing them and taking them back, profiles, saved ideas, deleting images and accounts, every model listed with what it needs, the content and its seed, the ETag, styles read from the database, and the content picture upload (with a stand-in for Cloudinary). The tables were made in PostgreSQL with `alembic upgrade head`, the content was loaded with `python -m seed.load`, and `alembic check` finds no difference from `models.py`. Cloudinary answers with the keys in `.env`.

**App.** 70 unit tests pass, Android's code checks report no errors, and the debug build compiles. The tests cover reading the server's JSON (the content too), choosing a model, styles from the server, ideas, heart counts, sharing, how debug builds find the server, when a session is renewed or ended, which requests are repeated, and the messages for connection problems.

**Not checked:** the offline line, loading again after a drop and a slow connection on a phone, images from each AI provider, Cloudinary uploads and signed links for users' images, the content and its pictures on a phone, the loading overlay on a phone (its blur needs Android 12 or newer), greyed-out models in the picker, voice prompts sent to the server, every new screen on a phone (Explore, the public image, creator pages, the model picker, sharing toggles, the side menu, Activity, AI models, Reported images, and the Mint splash, icon and colours), Android versions before 17, tablets, and a screen reader.

## Known limits

| Limit | Effect |
| --- | --- |
| Supabase, Cloudinary and providers need keys | Without Supabase no one can sign in. Without Cloudinary images stay on the server's disk. Without a provider key only Pollinations can be used; the others show greyed out. |
| The content needs the server once | A phone that has never reached the server has no ideas, styles or tips to show. After that they are kept on the phone. |
| Free Pollinations pictures have a mark | The idea and style pictures made with Pollinations' free tier have a small "pollinations.ai" mark in a corner, until they are made again with another model or a key |
| Images are made by background tasks in the server process | Restarting the server while images are made leaves them unfinished. They show as failed. |
| Reports only hide images | Nobody reviews them. A user can take their own report back, but an image hidden for everyone by mistake comes back only by changing `is_hidden` in the database. |
| No check of prompts or images for content that isn't allowed | Explore shows whatever people share, until it is reported |
| The gallery copy keeps signed links | They run out after a while; the next sync brings new ones |
| Debug builds know the computer's addresses from build time | After the computer moves to another network, build again or set Settings › Server address |
| Prompt of the day goes round the ideas | It repeats after every idea has had its day, 60 days with the ideas the server starts with |
| English only | See [development.md](development.md#translate-the-app) |

## Before a release

**Server**
- [ ] Run it somewhere reachable, with `https`, a real PostgreSQL and a process manager
- [ ] Set `SUPABASE_URL`, Cloudinary and at least one provider key; decide whether to keep the free Pollinations model (`POLLINATIONS_ENABLED`), which sends prompts to pollinations.ai and marks its pictures
- [ ] Set `DEBUG=false`
- [ ] Move image making to a job queue, so a restart doesn't lose images in progress
- [ ] Check prompts and images for content that isn't allowed, and a way to review reports
- [ ] Decide `DAILY_IMAGE_LIMIT` and the other limits against the providers' prices
- [ ] Make the idea and style pictures again without the Pollinations mark (`python -m seed.make_pictures --again` with another model), if that matters

**Supabase and Google**
- [ ] Create the Google Cloud OAuth clients (Android and Web), and add the Web client ID to Supabase's Google provider. See [development.md](development.md#sign-in).
- [ ] Add the release key's SHA-1 to the Android OAuth client

**App**
- [ ] Set `API_BASE_URL` to the real server, with `https`
- [ ] Remove `android:usesCleartextTraffic="true"` from `AndroidManifest.xml`, which allows unencrypted connections
- [ ] Choose the final application ID. It can't be changed after publishing.
- [ ] Set up a signing key, and keep it out of Git
- [ ] Test on real phones, including an older Android version

**Texts**
- [ ] Have the privacy policy and the terms reviewed. They are drafts and have no contact address. They now cover Supabase, Cloudinary, the AI providers and Explore.
- [ ] Fill in the data safety form in Google Play. [data-and-privacy.md](data-and-privacy.md) has the facts.
