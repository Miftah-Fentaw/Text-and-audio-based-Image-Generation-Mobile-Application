# Status and release list

What works, what doesn't yet, and what has to happen before the app can be published. Last checked in December 2026, version 1.0.

## In short

The app is complete on the phone's side. **It can't create real images yet**, because the backend has no generation endpoints. The whole path was tested with a stand-in server that answered as described in [api.md](api.md).

## Checked by hand

On an Android 17 emulator, without a crash:

- First start, sign up, log in, wrong password, password reset, edit profile, sign out
- Home, Explore with search and no results, an idea, saved ideas
- A typed prompt with a style, polling, a server error, cancelling, and leaving the screen while the image is made
- A spoken prompt: recording, playing back, the 60 second limit
- Gallery, saving, sharing, removing, the offline notice
- The answer of today's backend (404)
- Dark mode, rotation, settings, About

The unit tests pass, Android's code checks report no errors, and the release build works.

**Not checked:** a real phone, Android versions before 17 (including saving images on Android 9 and older), tablets, and a screen reader from start to finish.

## Known limits

| Limit | Effect |
| --- | --- |
| The backend has no generation endpoints | No real images |
| Accounts are only on the phone | Logging in on another phone doesn't work, and uninstalling deletes the account |
| Password reset doesn't check the email | Anyone holding the unlocked phone can set a new password |
| Requests don't say who sent them | Every user of a shared server would get the same history |
| Removing an image only affects the phone | It stays on the server |
| Cancelling doesn't reach the server | The image is still made and may appear in the gallery |
| The gallery keeps addresses, not images | Images vanish if the server deletes them |
| The gallery loads all images at once | Slow with a very long list |
| The style only applies to typed prompts | Spoken prompts need the style in the words |
| Closing the app stops waiting | There is no notification. The image appears once the server lists it in the history. |
| English only | See [development.md](development.md#translate-the-app) |
| `NetworkResult` is not used anywhere | Left over from an earlier version |

## Before a release

**Server**
- [ ] Build the endpoints in [api.md](api.md)
- [ ] Real accounts with verified emails, and replace `LocalAuthRepository`
- [ ] Send a token with every request, and return only that user's images
- [ ] Limit how many images one user can make
- [ ] Check prompts and images for content that isn't allowed
- [ ] Delete images on the server when the user removes them

**App**
- [ ] Set `BASE_URL` to the real server, with `https`
- [ ] Remove `android:usesCleartextTraffic="true"` from `AndroidManifest.xml`, which allows unencrypted connections
- [ ] Add a way to delete the account. Google Play asks for this in apps with accounts.
- [ ] Choose the final application ID. It can't be changed after publishing.
- [ ] Set up a signing key, and keep it out of Git
- [ ] Test on real phones, including an older Android version

**Texts**
- [ ] Have the privacy policy and the terms reviewed. They are drafts and have no contact address.
- [ ] Fill in the data safety form in Google Play. [data-and-privacy.md](data-and-privacy.md) has the facts.
