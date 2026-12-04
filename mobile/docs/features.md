# Features and screens

Media Hub turns words into images. You type what you want to see, or say it out loud, and an AI model on the server creates the picture. This page describes every screen and what it does. For how the code works, see [architecture.md](architecture.md).

## The way through the app

```mermaid
flowchart TD
    Splash -->|first start| Welcome
    Splash -->|signed out| LogIn[Log in]
    Splash -->|signed in| Home
    Welcome --> How[How it works]
    How --> SignUp[Sign up]
    SignUp --> Home
    LogIn --> Home
    LogIn --> Reset[Reset password]
    Home --> Create
    Explore --> Idea
    Idea --> Create
    Create --> Image[Your image]
    Gallery --> Image
    Image -->|change the prompt| Create
```

The bar at the bottom has five tabs: **Home**, **Explore**, the plus button (**Create an image**), **Gallery** and **Profile**. The bar hides while the keyboard is open. The menu opens with the robot at the top left of Home and Explore. On phones with navigation buttons it can also be pulled in from the left edge.

**The back button** closes the menu if it is open. Otherwise it closes the screen on top of a tab, then returns to Home, then leaves the app. Choosing a tab always starts that tab from its first screen.

## First start

### Splash
Plays the animated "Media Hub" lettering once, which takes 2 seconds. If the animation can't be played, the app moves on after 4 seconds. The screen is always light, because the animation has a light background. Leaving the app during the splash does not open anything on top of the other app.

### Welcome
Shown until the user has finished or skipped How it works for the first time. It has the robot, one sentence about the app, **Let's Start**, and links to the privacy policy and the terms.

### How it works
Three pages that can be swiped or stepped through with **Next**:

1. **Type it**: write what you want to see and pick a style.
2. **Say it**: tap the microphone and describe the image.
3. **See it**: save the result, share it, or change a few words and try again.

On the first start the last page leads to **Create account**, and **Skip** goes there directly. The same pages can be opened again from the banner on Home, the menu, Profile, and About & help. Then the buttons read **Close** and **Got it**, and the user returns to where they were.

## Account

Accounts are stored **only on the phone** for now. See [status.md](status.md).

| Screen | Fields and rules |
| --- | --- |
| Sign up | Name (required), email (must look like an address), password (at least 8 characters). Every problem is shown at once, under its own field. An email that already has an account on the phone is refused. |
| Log in | Email and password. A wrong email and a wrong password give the same message. |
| Reset password | Email of an account on this phone and a new password. There is no check that the person owns the email address. |
| Edit profile | Name, and optionally a new password, which needs the current one. Leaving both password fields empty keeps the password. The email can't be changed. |

The button is disabled while the app checks the password. **Done** on the keyboard works like the button.

**Sign out** is in the menu and in Profile, and asks first. Signing out removes nothing: saved ideas and images are there again after logging in. Each account on the phone has its own.

## Home

From top to bottom:

- **Prompt box.** Looks like a text field, but leads to the real one in Create. The keyboard opens if no prompt has been started. The robot next to it opens the menu.
- **Banner** "Turn words into images", which opens How it works.
- **Type it** and **Say it**, the two ways to create an image.
- **Pick a style.** Eight tiles. Tapping one opens Create with that style chosen.
- **Your latest images.** The newest three, with **See all** to the gallery. Hidden until there is an image.
- **Ideas to try.** The first six ideas, with **See all** to Explore.

## Explore

Twelve prompt ideas in two columns.

- **Search** filters while typing. It looks at the title and the prompt, ignores upper and lower case, and every word has to appear.
- **Themes**: All, Nature, Animals, Places, Space, Fantasy, Food. Search and theme work together.
- If nothing matches, **Create it** opens Create with the searched words as the prompt.

### Idea
Shows a drawing, the full prompt, the theme and the suggested style. The drawing is not a generated image, and the screen says so.

- **Use this prompt** opens Create with the prompt and its suggested style filled in.
- **Copy prompt** puts it on the clipboard.
- **The heart** saves the idea, or removes it from the saved ones.

### Saved ideas
The ideas with a heart, in the order they were saved. Opened from the menu or from Profile.

### The ideas

| Idea | Theme | Suggested style | Prompt |
| --- | --- | --- | --- |
| Rooftop garden | Nature | 3D | A friendly yellow robot watering flowers in a rooftop garden at sunset, with the city behind it |
| Moon fishing | Space | Illustration | An astronaut sitting on a crescent moon, fishing for a glowing star above the clouds |
| Highland coffee | Food | Photo | A traditional coffee ceremony at sunrise in the highlands, a black clay pot steaming next to small white cups |
| Reading fox | Animals | Illustration | A fox with round glasses reading an old book by candlelight, with stars outside the window |
| Sky city | Fantasy | Watercolor | A small city with red roofs on an island floating above the clouds, a waterfall falling off its edge |
| Neon rain | Places | Comic | A person in a yellow raincoat with a red umbrella on a rainy street at night, lit by neon signs |
| Star whale | Animals | Watercolor | A giant blue whale swimming through a starry night sky above pink clouds |
| Lighthouse | Places | Photo | A red and white lighthouse on a rock in a storm, its beam cutting through dark clouds, big waves below |
| Treehouse | Fantasy | 3D | A cozy wooden treehouse in a huge old tree at dusk, with warm windows and glowing lanterns |
| Hot air balloons | Nature | Photo | Colorful hot air balloons drifting over green hills on a clear morning, soft golden light |
| Ringed planet | Space | Pixel art | A tiny explorer with a flag on red dunes, looking up at a huge ringed planet in a purple sky |
| Midnight ramen | Food | Comic | A steaming bowl of ramen with a soft egg and seaweed, seen up close in a warm late night kitchen |

## Create an image

A switch at the top chooses between **Type it** and **Say it**.

### Type it
- **What do you want to see?** The text field for the prompt. The text and the style are kept while the user visits other tabs.
- **Need an idea?** Twelve chips. Tapping one replaces the text with the prompt of that idea.
- **Style.** One of eight. The app adds a few words to the end of the prompt before sending it:

| Style | Words added |
| --- | --- |
| Any | none |
| Photo | `, realistic photo` |
| Illustration | `, flat illustration` |
| 3D | `, soft 3D render` |
| Watercolor | `, watercolor painting` |
| Sketch | `, pencil sketch` |
| Comic | `, comic book art` |
| Pixel art | `, pixel art` |

- **Generate.** An empty prompt is refused with a message under the field.

### Say it
1. Tap the microphone. The first time, Android asks for permission. If it was refused, a message offers a shortcut to the phone's settings.
2. Describe the image. A timer runs and the screen stays on. Recording stops with another tap or by itself after **60 seconds**.
3. Listen to the recording, **Record again**, or **Generate**.

Leaving the app or switching to Type it stops the recording and keeps it. The recording stays available while the user visits other tabs, and is deleted once its image is ready. If creating the image fails, the recording is kept so it can be sent again.

The style setting does not apply to spoken prompts. The user says the style instead.

### While the image is being made
The robot bounces and the screen says it can take a minute. The user can:

- **wait**, and the finished image opens by itself
- **look around**, and a message says "Your image is ready" with a **View** button, or "Your image couldn't be created"
- **Cancel**, which returns to the prompt

Only one image is made at a time. Cancelling stops the app from waiting. It does not tell the server to stop, so the image may still appear in the gallery later.

If something goes wrong, the reason is shown above the form and nothing the user entered is lost. The messages are listed in [api.md](api.md#errors).

## Gallery

Every image the user has made, newest first, in two columns with the prompt and the date. Images made by voice have a microphone badge.

The gallery shows what is stored on the phone right away and then asks the server for its list, each time the tab is opened. If the server can't be reached, a notice says that only the images saved on the phone are shown.

### Your image
Opens after an image is made, or from the gallery or Home.

- **Save** copies the image to the phone's photos, in the album "Media Hub".
- **Share** opens the Android share sheet with the image.
- **Change the prompt and try again** opens Create with the same words. The style is set to Any, because the words of the first style are already part of the prompt.
- **The bin** removes the image from the gallery on this phone, after asking. It does not delete it on the server, and it does not come back when the gallery refreshes.
- If the image can't be loaded, tapping it tries again.

The prompt is shown as the server returned it. For spoken prompts that is what the server heard, or "Voice prompt" if it didn't say.

## Profile

Initials, name and email, three counters (images, images made by voice, saved ideas) that lead to the matching screen, and links to Edit profile, Gallery, Saved ideas, How it works, Settings, and About & help. **Sign out** is at the bottom.

## Settings

| Setting | What it does |
| --- | --- |
| Dark mode | Switches the whole app to dark colours. Off by default. It does not follow the phone's own setting. |
| Clear gallery | Removes every image from the gallery on this phone, after asking. |
| Privacy policy, Terms of service | Open the texts. Both are drafts, see [status.md](status.md). |
| About & help | Opens that screen. |

The version number is at the bottom.

## About & help

What the app is, a button to How it works, and answers to six questions: how to create an image, using your voice, what the styles do, getting better results, where the images are, and how long it takes.

## Menu

Name and email at the top, then Gallery, Saved ideas, How it works, Settings, About & help, and Sign out.

## On every screen

- **Rotation.** The app works in portrait and landscape. How it works has its own landscape layout.
- **Screen readers.** Buttons that only have an icon have a spoken description, and generated images are described by their prompt.
- **Language.** English only. See [development.md](development.md#translate-the-app).
