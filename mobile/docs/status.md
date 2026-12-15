# Status and release list

What works, what doesn't yet, and what has to happen before the app can be published. Last checked in December 2026, version 1.0.

## In short

The app is complete on the phone's side. **It can't create real images yet**, because the backend has no generation endpoints. The whole path was tested with a stand-in server that answered as described in [api.md](api.md).

## Checked

The unit tests pass (21), Android's code checks report no errors, and the debug build installs and opens on a Samsung phone and an Android 17 emulator.

Checked on the emulator after the latest changes: the sign-in screen in the light theme, the message when Sign in with Google isn't set up, signing in as the test user, the new Home, and the side menu. Everything else in the latest round (Tools, Prompt of the day, Prompt tips, Shapes guide, Your stats, Profile opened from the avatar, the dark theme of the new screens) is being tried by hand on the phone.

**Not checked:** Sign in with Google with a real Web client ID, Android versions before 17, tablets, and a screen reader from start to finish.

## Known limits

| Limit | Effect |
| --- | --- |
| The backend has no generation endpoints | No real images |
| Sign in with Google needs a Web client ID | Until one is set in `local.properties`, only debug builds can be used, through the test user |
| Accounts are only on the phone | Until `SERVER_ACCOUNTS` is on, signing in on another phone starts an empty gallery, and uninstalling deletes the account |
| Requests don't say who sent them, until server accounts are on | Every user of a shared server would get the same history |
| The gallery keeps addresses, not images | Images vanish if the server deletes them |
| The gallery loads all images at once | Slow with a very long list |
| Ideas are built into the app | Prompt of the day repeats every twelve days |
| English only | See [development.md](development.md#translate-the-app) |

## Before a release

**Server**
- [ ] Build the endpoints in [api.md](api.md)
- [ ] `POST /api/auth/google` that checks Google's ID token, then turn on `SERVER_ACCOUNTS`
- [ ] Return only the signed-in user's images
- [ ] Limit how many images one user can make
- [ ] Check prompts and images for content that isn't allowed
- [ ] Delete images on the server when the user removes them

**App**
- [ ] Set `BASE_URL` to the real server, with `https`
- [ ] Remove `android:usesCleartextTraffic="true"` from `AndroidManifest.xml`, which allows unencrypted connections
- [ ] Create the Google Cloud OAuth clients (Android and Web) and put the Web client ID in `local.properties`. See [development.md](development.md#sign-in-with-google).
- [ ] Add the release key's SHA-1 to the Android OAuth client
- [ ] Choose the final application ID. It can't be changed after publishing.
- [ ] Set up a signing key, and keep it out of Git
- [ ] Test on real phones, including an older Android version

**Texts**
- [ ] Have the privacy policy and the terms reviewed. They are drafts and have no contact address.
- [ ] Fill in the data safety form in Google Play. [data-and-privacy.md](data-and-privacy.md) has the facts.
