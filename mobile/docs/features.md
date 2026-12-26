# Features and screens

Mint turns words into images. You type what you want to see, or say it out loud, and an AI model on the server creates the picture. This page describes every screen and what it does. For how the code works, see [architecture.md](architecture.md). For the look and the motion, see [design.md](design.md).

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
    Drawer --> MyPage[Your Explore page]
    Drawer --> Activity
    Drawer --> AiModels[AI models]
    Drawer --> Reported[Reported images]
    Activity --> Public
    Activity --> Creator
    Reported --> Public
    Tools --> Builder
    Tools --> Tips[Prompt tips]
    Tools --> Shapes[Shapes guide]
    Tools --> Daily[Prompt of the day]
    Tools --> Stats[Your stats]
    Home --> Styles
    Explore --> Public[Public image]
    Public --> Creator
    Creator --> Public
    Public -->|use this prompt| Create
    Explore -->|Ideas| Idea
    Idea --> Create
    Create --> Models[Model picker]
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
| Middle | **Create**, the round lime button with the sparkle |
| 4 | **Gallery** |
| 5 | **Tools** |

The open tab has a filled icon, a coloured label and a soft pill behind it. The pill slides to the tab that is tapped, stretching a little on the way, and the icon pops. When Create is open, a ring appears around the middle button instead. While an image is being made, a thin progress ring turns around it, on every tab. The bar hides while the keyboard is open.

**The back button** first closes the side menu, then leaves choosing images in the gallery. Then it closes the screen on top of a tab, then returns to Home, then leaves the app. Choosing a tab always starts that tab from its first screen.

### The side menu

Slides in from the left. It opens with the menu button at the top left of Home, Explore, Gallery and Tools, or with a swipe from the left edge on those tabs (not on screens opened on top of a tab, where that swipe means back).

- **At the top:** the Mint logo and name, then the account card (picture or initials, name and email), which opens Profile, and three counts: images, favourites and spoken prompts.
- **You:** Your Explore page, Activity, Favorites, Saved ideas, Your prompts, Your stats.
- **Get better results:** AI models, Prompt of the day, Prompt tips, Styles, Shapes guide.
- **App:** Reported images, Settings, How it works, About & help, and Sign out.

The tabs aren't in the menu: they are always on the bottom bar.

A row opens its screen once the menu has slid away, so the two don't move at the same time.

## First start

### Splash
A plain lime screen, then the Mint animation plays once: the "M" wobbles into shape and "int" types in. The finished logo stays a moment, and the right first screen opens. It is lime in both themes. With animations turned off in the phone's settings, the still logo shows instead.

### Onboarding
Three pages that can be swiped or stepped through with **Next**, with page dots:

1. **Turn words into art**: a moving wall of example pictures.
2. **Just say it**: the voice orb and a spoken prompt appearing word by word.
3. **Make it yours**: four style tiles with their pictures (Photo, Watercolor, 3D and Pixel art, from the server), one lighting up after another. Before the styles have loaded the first time, photos stand in.

**Skip** and the last page lead to signing in. The pages can be opened again from the side menu, Profile, and About & help.

## Signing in

The only way in is **Continue with Google**. Google's own sheet shows the accounts on the phone; after one is picked, the app hands Google's token to Supabase, which makes or finds the account, and the server gets the name, email and profile picture from it. There are no passwords in the app.

The screen has photos drifting by at the top, in columns that lean a little to the right, with the Mint logo among them. Below are the logo and name of the app, the button, and links to the privacy policy and the terms. While signing in, the loading animation shows over the screen, which blurs behind it, with "Signing in with Google…". If the user closes Google's sheet, nothing is said. If the phone has no Google account, or the build has no Supabase address or Web client ID yet, a message says so. Any other failure says "Couldn't sign in with Google. Try again." in release builds; debug builds name Google's reason instead, and when Google Cloud doesn't know the app (error 28444) they give the package name and SHA-1 to register. The message can be selected and copied.

Users stay signed in until they sign out. A bad connection never signs them out. If the session does end, for example because the account was removed, the sign-in screen says so, and the words in Create are still there after signing in again with the same account.

Accounts live on the server. Images, hearts and saved ideas follow the user to any phone they sign in on. The app keeps a copy of the gallery on the phone, so it opens at once and still shows images while the server can't be reached.

| Screen | What it does |
| --- | --- |
| Edit profile | Changes the name shown in the app. The email comes from Google and can't be changed. **Delete account** asks once more, then removes the account on the server with its images, hearts and saved ideas. The Google account isn't touched. |

**Sign out** is in the side menu and in Profile, and asks first. It also lets Google offer the account picker again next time, and forgets the gallery copy on this phone. Everything stays in the account.

## Home

From top to bottom:

- **Menu, greeting and avatar.** The menu button opens the side menu. "Good morning / afternoon / evening" and the first name. The avatar shows the Google picture, or initials, and opens Profile.
- **"What will you create today?"** and the **prompt bar**: tapping it opens Create to type, and the lime microphone button starts listening. While the bar waits, it shows example prompts one after another.
- **Four quick actions:** **Type**, **Speak**, **Build** (Build a prompt) and **Surprise me** (a random idea in Create).
- **Prompt of the day**: today's idea with its picture. Tapping it opens the Prompt of the day screen.
- **Styles.** A tile with a picture for every style the server offers; tapping one opens Create with that style. **See all** opens the Styles screen.
- **Your recent creations.** The newest images in a row. Tapping one grows it into Your image. **See all** opens the gallery.
- **Inspiration.** The first ideas, with **See all** to Explore.

The daily idea, styles and ideas come from the server. Until the app has reached it once, those parts are hidden.

## Styles

Every style the server offers as a card with a picture of the look and one line about it. Every picture shows the same scene, a red fox on a mossy rock, so the looks are easy to compare. The style that is chosen now has a **Chosen** badge. Tapping a card opens Create with that style.

## Tools

The fifth tab: everything that helps write a prompt, plus the library. At the top, a lime card, "Not sure what to write?", opens Build a prompt. Then three groups of cards, which rise in one after another:

| Group | Tools |
| --- | --- |
| Write better prompts | Build a prompt, Prompt tips, Styles, Shapes guide |
| Your library | Your prompts, Favorites, Saved ideas, Your stats |
| Get inspired | Prompt of the day, Surprise me, Explore, Speak |

### Prompt of the day
One idea a day, the same all day, never the same two days running; every idea comes up once before any comes back. A large picture with the date, the title, the prompt, its theme and style, then **Use this prompt** (Create with the prompt, style and shape), **Change it** (Build a prompt, starting from it) and **Copy**. Below, the ideas of the past six days; tapping one opens it.

### Prompt tips
The tips the server offers (12 to start with), each with a number, what to do, a weak prompt ("Instead of") and a better one ("Try"), and **Try this prompt**, which opens Create with the better one.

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

Images people chose to share, each with the prompt that made it, in two staggered columns. Four tabs at the top:

| Tab | What it shows |
| --- | --- |
| **Latest** | The newest shared images first |
| **Top** | The most hearted first |
| **Liked** | Images the user put a heart on |
| **Ideas** | The prompt ideas from the server, with a chip for each theme and **All** |

- **Search** looks through the prompts on the server after a short pause, or filters the ideas (title, prompt and tags) while typing in Ideas. Every word has to appear.
- **Pull down** to load again: the Mint animation comes down with the pull, and letting go past the line loads again. More images load while scrolling.
- Each card shows the image, the start of the prompt, who shared it and its hearts. Tapping it opens the public image.
- When nothing matches, **Create it** opens Create with the searched words.
- **The bookmark** at the top opens Saved ideas.

### Public image
The image, the full prompt, the style, shape, model and what was left out, and who shared it.

- **The heart** adds or takes away a heart, and the count follows.
- **Use this prompt** opens Create with the prompt, style, shape and model.
- **Copy** copies the prompt. **Share** sends the image and prompt.
- **The author row** opens their page.
- **Report** (other people's images): six reasons to pick from. The image disappears for the user at once, and leaves Explore for everyone after enough reports. It can be shown again from Reported images.
- On the user's own image, **Gallery** opens it there, where it can be made private.

### Creator
A person's page: photo, name, when they joined, how many images they share and how many hearts those got, then their shared images.

**Your Explore page** in the side menu is the user's own page, as everyone else sees it. With nothing shared yet, it says how to share an image.

### Activity
From the side menu. Who gave the user's images a heart, newest first: their picture and name, the image's prompt, when, and "Private now" for an image that isn't shared any more. Hearts since the last visit are marked **New**. The row opens the image; the picture opens the person's page. The user's own hearts aren't listed. Pull down to refresh; more load while scrolling.

### Reported images
From the side menu. The shared images the user reported, which Explore hides from them: the image, its prompt, the reason, who shared it and when it was reported. **Show again** takes the report back, and the image shows in Explore for the user again. An image that enough people reported stays out of Explore for everyone else. Images their owner made private since aren't listed.

### Idea
The idea's picture, made by AI from its prompt (the screen says yours will come out a little different), the full prompt, and its theme, style and shape. **Use this prompt** opens Create with the prompt, style and shape, **Copy prompt** copies it, and **the heart** saves the idea.

### Saved ideas
The ideas with a heart. Also opened from Profile. An idea the server stops offering leaves the list.

### The ideas

60 ideas in 10 themes come from the server's database, each with a picture made by AI from its own prompt. These are the ones the server starts with ([`backend/seed/ideas.json`](../../backend/seed/ideas.json)); changes on the server show in the app the next time it opens, with no new build.

| Theme | Ideas |
| --- | --- |
| Nature | Northern lights, Jungle falls, Hot air balloons, Desert dunes, Supercell, Cherry blossom path |
| Animals | Reading fox, Snowy owl, Elephant family, Treasure octopus, Raincoat cat, Hummingbird |
| Places | Neon rain, Lighthouse, Santorini evening, Venice at dawn, Night market, Alpine village |
| Space | Moon fishing, Ringed planet, Orbital station, Star nursery, Garden on Mars, Ice moon rover |
| Fantasy | Sky city, Star whale, Treehouse, Sleeping dragon, Magic library, Mushroom village |
| Food | Midnight ramen, Highland coffee, Pancake stack, Sushi board, Wood-fired pizza, Bakery window |
| People | Old fisherman, Spotlight dancer, Baking together, Kickflip, Painter on the bridge, Flower seller |
| Sci-fi | Rooftop garden, Neon megacity, Gentle giant, Robot workshop, Maglev bridge, Porcelain android |
| Cozy | Rainy reading nook, Snowy cabin, Corner café, Fireside, Greenhouse tea, Attic studio |
| Abstract | Liquid gold, Floating shapes, Prism light, Ink in water, Paper waves, Stained glass peacock |

## Create

- **Prompt** card, up to 500 characters with a counter. The text, style and shape are kept while the user visits other tabs. The card gets a border while typing: black, or lime in the dark theme. **×** clears it.
- **Help me write** opens Build a prompt with what is written so far.
- **Speak** opens the voice sheet.
- **Idea chips** below the card, five ideas picked at random, replace the text, style and shape with an idea's.
- **Model button**, under the title, names the model that makes the next image. Tapping it drops every model the server knows out of the button as bubbles on strings, the ready ones first. Each has its maker's initial and the model's name, and the chosen one is lime. The title says how many are ready. Picking one reels everything back into the button, which takes the new name. Models the server has no key for are greyed out with a block sign and can't be picked; tapping one says which setting it needs (for example "add OPENAI_API_KEY to the server's .env"). The card at the bottom tells about the chosen model, and tapping it opens AI models. **×**, the model button, Back or a tap beside the bubbles closes it. The choice is remembered. **Leave out** says when a model doesn't use it.
- **Share in Explore**: whether this image will be public. It starts as the user's choice in Settings.
- **Style**: a tile with a picture for each style the server offers. **Shape**: Square 1:1, Portrait 3:4, Landscape 4:3, Story 9:16, Wide 16:9.
- **More options**: **Leave out**, things the image shouldn't have, sent as `negative_prompt`.
- **Generate**, with a line under it that sums up the model, style and shape, and "Public" when it will be shared. An empty prompt is refused.
- At the top: **Your prompts** (the clock) and **Surprise me** (shuffle: a random idea's prompt, style and shape).

The server adds a few words for the style to the end of the prompt before sending it to the model. The gallery and Explore show the prompt as the user wrote it.

| Style | Words added |
| --- | --- |
| Auto | none |
| Photo | `, realistic photo, natural light, sharp focus, rich detail` |
| Cinematic | `, cinematic film still, dramatic lighting, shallow depth of field, color graded` |
| Illustration | `, flat illustration, clean shapes, bold flat colors` |
| 3D | `, soft 3D render, rounded shapes, gentle lighting, animated film look` |
| Anime | `, anime style, cel shading, expressive characters, painted background` |
| Watercolor | `, watercolor painting, soft washes, visible paper texture` |
| Oil painting | `, oil painting on canvas, visible brush strokes, rich color` |
| Sketch | `, pencil sketch, graphite shading on textured paper` |
| Comic | `, comic book art, bold ink outlines, halftone shading, vivid colors` |
| Pixel art | `, pixel art, 16-bit retro game style, limited palette` |
| Isometric | `, isometric 3D diorama, miniature scene, clean edges, soft shadows` |
| Paper cut | `, layered paper cut art, soft shadows between the paper layers, craft texture` |
| Clay | `, claymation, handmade plasticine figures, stop-motion look` |

The styles, their words and pictures come from the server ([`backend/seed/styles.json`](../../backend/seed/styles.json)), so new ones show up without a new build.

### Build a prompt
For people who don't know what to write. "What's in it?" takes the subject; below it are groups of words to tap: **Where**, **Light**, **Mood**, **Colors**, **View** and **Detail**, one word per group. The groups and words come from the server. "Your prompt" at the bottom updates as the user goes, for example *A whale made of stars in a misty forest, moonlight, epic mood*. The shuffle icon in the field mixes up a random subject with a few words. **Start over** clears everything, and **Use this prompt** puts it into Create.

### Your prompts
Every prompt used before, newest first, with the last image made from it, how often it was used, its style and when. The same words used twice are one entry. Search filters while typing. Tapping one opens Create with the prompt and its style; the copy icon copies it. Also opened from Profile.

### AI models
From the side menu. Every model the server knows, with the whole description, who runs it, how fast it is, how many shapes it makes, and whether it takes **Leave out**. The top line says how many are ready. Ones that aren't set up are greyed out with the setting the server needs, and can't be picked. Tapping one makes it the model for the next images, the same choice as the model picker, with **Create** to go there. Pull down to ask the server again.

### The voice sheet
1. The first time, Android asks for the microphone. If it was refused, a message offers a shortcut to the phone's settings.
2. A lime orb ripples with the voice. The phone turns speech into text as the user talks, and the words appear live.
3. When the user stops, the words go into the prompt to be checked before **Generate**.

In Settings, **Voice prompts** can instead be set to **Send the recording to the server**. Then the sheet records up to 60 seconds and sends the recording with the chosen style and shape. Phones without speech recognition always do this. **Voice language** picks the language for speech recognition.

### While the image is being made
The loading animation shows over the Create screen, which blurs behind it, with "Creating your image", steps such as "Reading your prompt…" that change every few seconds, the prompt, and a timer that counts up. The user can:

- **wait**, and the finished image opens by itself with a short reveal
- **Keep exploring**: a message, and a notification if that's turned on, says when it's ready
- **Cancel**, which tells the server to stop and returns to the prompt

Only one image is made at a time. If something goes wrong, the reason is shown above the form with **Try again**, and nothing the user entered is lost. The messages are listed in [api.md](api.md#errors).

## Gallery

Every image the user has made, newest first, in two staggered columns, each card in the shape of its image. Spoken images have a microphone badge, favourites a heart, and shared ones a globe.

- **Filters**: All, Favorites, Spoken, Typed. **Search** looks through the prompts.
- **Pull down** to ask the server again. If it can't be reached, a notice says the copy on the phone is shown.
- While an image is made, a card with the loading animation is first in the grid.
- **Tapping** an image grows it out of its card into Your image, and it shrinks back on the way out.

### Choosing several images
**Long press** an image to start choosing. Chosen images shrink a little into a lime-tinted frame with a check; the title becomes "2 chosen". Tapping images adds or removes them. The bar at the top has:

| Button | What it does |
| --- | --- |
| **×** | Stop choosing (so does Back) |
| **Choose all** | Every image the filter shows |
| **Share** | One share sheet with all chosen images |
| **Favorite** | Makes them all favourites, or, if they all are, none |
| **Delete** | Asks, then deletes them on the server, and from Explore |

## Your image

Opens after an image is made, or from the gallery or Home.

- **The heart** marks it as a favourite. **The bin** deletes it, after asking.
- **The model** that made it, as a chip.
- **Show in Explore** shares it with its prompt, after asking, or makes it private again. While it is shared, Share mentions its hearts.
- **The image** opens full screen, where it can be pinched to zoom.
- **Save** copies it to the phone's photos, in the album "Mint".
- **Share** opens the share sheet with the image and its prompt.
- **Edit** opens Create with the same prompt, style and shape.
- **Copy** copies the prompt.
- **Wallpaper** sets it as the wallpaper of the home screen, the lock screen or both.
- **Generate again** makes a new image from the same settings and model, if the server still offers it.
- Details: style, shape, typed or spoken, the date, and what was left out.

## Profile

Opened from the avatar on Home or the account card in the side menu, with a back button and a settings button at the top. Avatar, name and email, "Signed in with Google", **Edit profile**, and three counters (images, spoken, favourites) that open the gallery with that filter. Then rows for Gallery, Favorites, Saved ideas, Your prompts, Styles, **Your stats**, Settings, How it works, and About & help. **Sign out** is at the bottom.

## Settings

| Setting | What it does |
| --- | --- |
| Theme | **System** (the default), **Light** or **Dark** |
| Default style, Default shape | What Create starts with |
| Share new images in Explore | Whether Create starts with sharing on. Kept in the account. |
| Voice prompts | Turn into text on this phone, or send the recording to the server |
| Voice language | The language of speech recognition |
| Save new images to Photos | Copies every new image to the photos |
| Tell me when it's ready | A notification when an image finishes while the user is away |
| Clear gallery | Deletes every image from the account and from Explore, after asking |
| Clear image cache | Frees space; images load again when opened |
| Server address | For development: another server than the built-in one, with **Test connection** |
| About, Privacy policy, Terms of service | Open those screens |

The version number is at the bottom.

## About & help

The Mint logo and name, the version, what the app is, **How it works**, and six questions that open and close: how to create an image, using your voice, what the styles do, getting better results, where the images are, and how long it takes.

## On every screen

**No connection.** A line above the tabs says "You're offline. Saved images still open." When the connection is back it says "Back online" for a moment, and screens that couldn't load do so by themselves. An error says what is wrong: offline, a network without internet, a server that can't be reached, or a slow connection.

**A slow connection.** After eight seconds the loading animation adds "This is taking longer than usual. Your connection may be slow." An image being made is followed through short drops, and if the app loses track of it, it still lands in the gallery.

- **Light and dark.** Every screen is designed for both. See [design.md](design.md).
- **Loading.** Wherever the app waits (signing in, a list's first page, pulling to refresh, a search, saving or sharing an image, making one), the Mint loading animation shows in the middle of the screen, over a blurred, see-through cover, with a line saying what is happening. A list that is loading more shows a small copy of it at the bottom instead, so scrolling isn't blocked.
- **Rotation.** The app works in portrait and landscape.
- **Screen readers.** Buttons with only an icon have a spoken description, headings are marked as headings, and images are described by their prompt.
- **Language.** English only. See [development.md](development.md#translate-the-app).
