# Features and screens

Media Hub turns words into images. You type what you want to see, or say it out loud, and an AI model on the server creates the picture. This page describes every screen and what it does. For how the code works, see [architecture.md](architecture.md). For the look and the motion, see [design.md](design.md).

## The way through the app

```mermaid
flowchart TD
    Splash -->|first start| Onboarding
    Splash -->|signed out| SignIn[Sign in with Google]
    Splash -->|signed in| Home
    Onboarding --> SignIn
    SignIn --> Home
    Home --> Create
    Home -->|avatar| Profile
    Home -->|menu| Drawer[Side menu]
    Drawer --> Profile
    Tools --> Builder
    Tools --> Tips[Prompt tips]
    Tools --> Shapes[Shapes guide]
    Tools --> Daily[Prompt of the day]
    Tools --> Stats[Your stats]
    Home --> Styles
    Explore --> Idea
    Idea --> Create
    Create --> Builder[Build a prompt]
    Create --> Prompts[Your prompts]
    Builder --> Create
    Prompts --> Create
    Create --> Image[Your image]
    Gallery --> Image
    Image -->|edit the prompt| Create
```

### The bottom bar

A floating, rounded bar with four tabs and a round button in the middle:

| Place | Tab |
| --- | --- |
| 1 | **Home** |
| 2 | **Explore** |
| Middle | **Create**, the round brand-coloured button with the sparkle |
| 4 | **Gallery** |
| 5 | **Tools** |

The open tab has a filled icon, a coloured label and a soft pill behind it. The pill slides to the tab that is tapped, stretching a little on the way, and the icon pops. When Create is open, a ring appears around the middle button instead. While an image is being made, a thin progress ring turns around it, on every tab. The bar hides while the keyboard is open.

**The back button** first closes the side menu, then leaves choosing images in the gallery. Then it closes the screen on top of a tab, then returns to Home, then leaves the app. Choosing a tab always starts that tab from its first screen.

### The side menu

Slides in from the left. It opens with the menu button at the top left of Home, Explore, Gallery and Tools, or with a swipe from the left edge on those tabs (not on screens opened on top of a tab, where that swipe means back).

- **At the top:** the robot and the name of the app, then the account card (picture or initials, name and email), which opens Profile, and three counts: images, favourites and spoken prompts.
- **The tabs:** Home, Explore, New image, Gallery and Tools. The open tab has a brand-coloured pill.
- **Your library:** Favorites, Your prompts, Saved ideas, Your stats.
- **Get better results:** Prompt of the day, Prompt tips, Styles, Shapes guide.
- **App:** Settings, How it works, About & help, and Sign out.

A row opens its screen once the menu has slid away, so the two don't move at the same time.

## First start

### Splash
The robot on the brand background, then the app opens. The splash follows the theme chosen in Settings.

### Onboarding
Three pages that can be swiped or stepped through with **Next**, with page dots:

1. **Turn words into art**: a moving wall of example pictures.
2. **Just say it**: the voice orb and a spoken prompt appearing word by word.
3. **Make it yours**: four style tiles, one lighting up after another.

**Skip** and the last page lead to signing in. The pages can be opened again from the side menu, Profile, and About & help.

## Signing in

The only way in is **Continue with Google**. Google's own sheet shows the accounts on the phone; after one is picked, the app gets the name, email and profile picture. There are no passwords in the app.

The screen has example pictures drifting by at the top, the name of the app, the button, and links to the privacy policy and the terms. If the user closes Google's sheet, nothing is said. If the phone has no Google account, or the build has no Web client ID yet, a message says so.

Debug builds also show **Continue as test user**, a made-up account kept on the phone, so the app can be tried before Sign in with Google is set up (see [development.md](development.md#sign-in-with-google)). Release builds never show it.

Accounts are kept **on the phone**, one per Google account, unless the app is built with `SERVER_ACCOUNTS` (see [api.md](api.md#accounts)). Each has its own gallery and ideas.

| Screen | What it does |
| --- | --- |
| Edit profile | Changes the name shown in the app. The email comes from Google and can't be changed. **Delete account** asks once more, then removes the account with its images and saved ideas. The Google account isn't touched. |

**Sign out** is in the side menu and in Profile, and asks first. It also lets Google offer the account picker again next time. Signing out removes nothing.

## Home

From top to bottom:

- **Menu, greeting and avatar.** The menu button opens the side menu. "Good morning / afternoon / evening" and the first name. The avatar shows the Google picture, or initials, and opens Profile.
- **"What will you create today?"** and the **prompt bar**: tapping it opens Create to type, and the brand microphone starts listening. While the bar waits, it shows example prompts one after another.
- **Four quick actions:** **Type**, **Speak**, **Build** (Build a prompt) and **Surprise me** (a random idea in Create).
- **Prompt of the day**: today's idea with its picture. Tapping it opens the Prompt of the day screen.
- **Styles.** Eight tiles; tapping one opens Create with that style. **See all** opens the Styles screen.
- **Your recent creations.** The newest images in a row. Tapping one grows it into Your image. **See all** opens the gallery.
- **Inspiration.** The first ideas, with **See all** to Explore.

## Styles

Every style as a card with a picture of the look and one line about it. The style that is chosen now has a **Chosen** badge. Tapping a card opens Create with that style.

## Tools

The fifth tab: everything that helps write a prompt, plus the library. At the top, a brand-coloured card, "Not sure what to write?", opens Build a prompt. Then three groups of cards, which rise in one after another:

| Group | Tools |
| --- | --- |
| Write better prompts | Build a prompt, Prompt tips, Styles, Shapes guide |
| Your library | Your prompts, Favorites, Saved ideas, Your stats |
| Get inspired | Prompt of the day, Surprise me, Explore, Speak |

### Prompt of the day
One idea a day, the same all day, never the same two days running; every idea comes up once before any comes back. A large picture with the date, the title, the prompt, its theme and style, then **Use this prompt** (Create with the prompt and style), **Change it** (Build a prompt, starting from it) and **Copy**. Below, the ideas of the past six days; tapping one opens it.

### Prompt tips
Eight tips, each with a number, what to do, a weak prompt ("Instead of") and a better one ("Try"), and **Try this prompt**, which opens Create with the better one.

### Shapes guide
The five shapes, each drawn to scale, with its name, ratio and what it suits: profile pictures, people, rooms, phone wallpapers, landscapes. The shape that is chosen now has a **Chosen** badge. Tapping one chooses it and opens Create.

### Your stats
Worked out on the phone from the gallery:

- Images, spoken prompts and favourites; each opens the gallery with that filter.
- Days in a row with an image, and on how many days images were made.
- A bar chart of the last 7 days.
- Typed against spoken, as one split bar.
- The styles and shapes used most, as bars.
- The words used most in prompts, leaving out small words like "the" and "with".

Before the first image, it says there are no stats yet and offers to make one.

## Explore

Twelve prompt ideas in two columns.

- **Search** filters while typing. It looks at the title and the prompt, ignores case, and every word has to appear.
- **Themes**: All, Nature, Animals, Places, Space, Fantasy, Food. Search and theme work together.
- If nothing matches, **Create it** opens Create with the searched words as the prompt.
- **The heart** at the top opens Saved ideas.

### Idea
A drawing, the full prompt, the theme and the suggested style. The drawing is not a generated image, and the screen says so. **Use this prompt** opens Create with the prompt and style, **Copy prompt** copies it, and **the heart** saves the idea.

### Saved ideas
The ideas with a heart. Also opened from Profile.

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

## Create

- **Prompt** card, up to 500 characters with a counter. The text, style and shape are kept while the user visits other tabs. The card gets a brand-coloured border while typing. **×** clears it.
- **Help me write** opens Build a prompt with what is written so far.
- **Speak** opens the voice sheet.
- **Idea chips** below the card replace the text with an idea.
- **Style**: eight tiles with pictures. **Shape**: Square 1:1, Portrait 3:4, Landscape 4:3, Story 9:16, Wide 16:9.
- **More options**: **Leave out**, things the image shouldn't have, sent as `negative_prompt`.
- **Generate**, with a line under it that sums up the style and shape. An empty prompt is refused.
- At the top: **Your prompts** (the clock) and **Surprise me** (shuffle).

The app adds a few words for the style to the end of the prompt:

| Style | Words added |
| --- | --- |
| Auto | none |
| Photo | `, realistic photo` |
| Illustration | `, flat illustration` |
| 3D | `, soft 3D render` |
| Watercolor | `, watercolor painting` |
| Sketch | `, pencil sketch` |
| Comic | `, comic book art` |
| Pixel art | `, pixel art` |

### Build a prompt
For people who don't know what to write. "What's in it?" takes the subject; below it are groups of words to tap: **Where**, **Light**, **Mood**, **Colors**, **View** and **Detail**, one word per group. "Your prompt" at the bottom updates as the user goes, for example *A whale made of stars in a misty forest, moonlight, epic mood*. The shuffle icon in the field mixes up a random subject with a few words. **Start over** clears everything, and **Use this prompt** puts it into Create.

### Your prompts
Every prompt used before, newest first, with the last image made from it, how often it was used, its style and when. The same words used twice are one entry. Search filters while typing. Tapping one opens Create with the prompt and its style; the copy icon copies it. Also opened from Profile.

### The voice sheet
1. The first time, Android asks for the microphone. If it was refused, a message offers a shortcut to the phone's settings.
2. A brand-coloured orb ripples with the voice. The phone turns speech into text as the user talks, and the words appear live.
3. When the user stops, the words go into the prompt to be checked before **Generate**.

In Settings, **Voice prompts** can instead be set to **Send the recording to the server**. Then the sheet records up to 60 seconds and sends the recording with the chosen style and shape. Phones without speech recognition always do this. **Voice language** picks the language for speech recognition.

### While the image is being made
A mosaic of brand-coloured tiles shimmers in the shape of the image, with twinkling stars and the prompt on it. Steps such as "Reading your prompt…" change every few seconds, and a timer counts up. The user can:

- **wait**, and the finished image opens by itself with a short reveal
- **Keep exploring**: a message, and a notification if that's turned on, says when it's ready
- **Cancel**, which tells the server to stop and returns to the prompt

Only one image is made at a time. If something goes wrong, the reason is shown above the form with **Try again**, and nothing the user entered is lost. The messages are listed in [api.md](api.md#errors).

## Gallery

Every image the user has made, newest first, in two staggered columns, each card in the shape of its image. Spoken images have a microphone badge, favourites a heart.

- **Filters**: All, Favorites, Spoken, Typed. **Search** looks through the prompts.
- **Pull down** to ask the server again. If it can't be reached, a notice says only images on the phone are shown.
- While an image is made, a placeholder card is first in the grid.
- **Tapping** an image grows it out of its card into Your image, and it shrinks back on the way out.

### Choosing several images
**Long press** an image to start choosing. Chosen images shrink a little into a brand-coloured frame with a check; the title becomes "2 chosen". Tapping images adds or removes them. The bar at the top has:

| Button | What it does |
| --- | --- |
| **×** | Stop choosing (so does Back) |
| **Choose all** | Every image the filter shows |
| **Share** | One share sheet with all chosen images |
| **Favorite** | Makes them all favourites, or, if they all are, none |
| **Delete** | Asks, then deletes them on the phone and on the server |

## Your image

Opens after an image is made, or from the gallery or Home.

- **The heart** marks it as a favourite. **The bin** deletes it, after asking.
- **The image** opens full screen, where it can be pinched to zoom.
- **Save** copies it to the phone's photos, in the album "Media Hub".
- **Share** opens the share sheet with the image and its prompt.
- **Edit** opens Create with the same prompt, style and shape.
- **Copy** copies the prompt.
- **Wallpaper** sets it as the wallpaper of the home screen, the lock screen or both.
- **Generate again** makes a new image from the same settings.
- Details: style, shape, typed or spoken, the date, and what was left out.

## Profile

Opened from the avatar on Home or the account card in the side menu, with a back button and a settings button at the top. Avatar, name and email, where the account is kept, **Edit profile**, and three counters (images, spoken, favourites) that open the gallery with that filter. Then rows for Gallery, Favorites, Saved ideas, Your prompts, Styles, **Your stats**, Settings, How it works, and About & help. **Sign out** is at the bottom.

## Settings

| Setting | What it does |
| --- | --- |
| Theme | **System** (the default), **Light** or **Dark** |
| Default style, Default shape | What Create starts with |
| Voice prompts | Turn into text on this phone, or send the recording to the server |
| Voice language | The language of speech recognition |
| Save new images to Photos | Copies every new image to the photos |
| Tell me when it's ready | A notification when an image finishes while the user is away |
| Clear gallery | Removes every image from the gallery on this phone, after asking |
| Clear image cache | Frees space; images load again when opened |
| Server address | For development: another server than the built-in one, with **Test connection** |
| About, Privacy policy, Terms of service | Open those screens |

The version number is at the bottom.

## About & help

The robot, the version, what the app is, **How it works**, and six questions that open and close: how to create an image, using your voice, what the styles do, getting better results, where the images are, and how long it takes.

## On every screen

- **Light and dark.** Every screen is designed for both. See [design.md](design.md).
- **Rotation.** The app works in portrait and landscape.
- **Screen readers.** Buttons with only an icon have a spoken description, headings are marked as headings, and images are described by their prompt.
- **Language.** English only. See [development.md](development.md#translate-the-app).
