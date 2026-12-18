# Design

Media Hub is calm and plain so the pictures stand out: one brand colour, plain greys, round corners, and the robot from the logo. There are no gradients in the interface. The only fades are over pictures, where text or the screen edge needs them.

## Colours

The brand colour is **Ink**: near black in the light theme and near white in the dark one. Buttons, the Create button, the open tab, the open row of the side menu, links and badges use it. Light and dark are both first-class; every colour has a value in `res/values/colors.xml` and one in `res/values-night/colors.xml`.

| Name | Light | Dark | Used for |
| --- | --- | --- | --- |
| `brand` | `#111111` | `#F2F2F2` | Filled buttons, the Create button, chosen things |
| `on_brand` | `#FFFFFF` | `#111111` | Text and icons on the brand colour |
| `background` | `#F6F6F6` | `#0B0B0B` | Screens |
| `surface`, `surface_raised` | `#FFFFFF` | `#151515`, `#1C1C1C` | Cards, sheets, the side menu, the bottom bar |
| `surface_sunken` | `#EFEFEF` | `#242424` | Pills, fields, chart tracks |
| `outline`, `outline_strong` | `#E5E5E5`, `#D0D0D0` | `#2A2A2A`, `#3D3D3D` | Card edges, the prompt bar |
| `text_primary`, `text_secondary`, `text_tertiary` | `#111111`, `#5C5C5C`, `#8A8A8A` | `#F2F2F2`, `#A6A6A6`, `#737373` | Text |
| `accent_soft` | `#EBEBEB` | `#2A2A2A` | The pill behind the open tab, icon tiles |
| `error`, `error_soft` | `#C4282B`, `#FDE7E7` | `#FF8A85`, `#3A1C1E` | Errors and Delete |

The **Continue with Google** button uses Google's own neutral colours (`google_button_*`) and the four-colour G, as Google's guidelines ask. The robot, the idea drawings and photos keep their own colours.

## Type

Headings in **Poppins**, everything else in **DM Sans**, both from Google Fonts.

| Style | Font and size | Used for |
| --- | --- | --- |
| `Text.MediaHub.Display` | Poppins bold 32 | The sign-in title |
| `Text.MediaHub.Headline` | Poppins bold 24 | Tab titles, "What will you create today?" |
| `Text.MediaHub.Title` | Poppins medium 18 | Screen titles, card titles |
| `Text.MediaHub.Subtitle` | Poppins medium 15 | Names in cards and rows |
| `Text.MediaHub.Label` | Poppins medium 13 | Buttons, chips, badges |
| `Text.MediaHub.Body`, `BodySmall` | DM Sans 15, 13 | Text |
| `Text.MediaHub.Caption` | DM Sans 12 | Dates, counts, notes |
| `Text.MediaHub.Overline` | Poppins medium 11, spaced | Small headings above cards |

## Parts

| Part | What it looks like |
| --- | --- |
| Bottom bar | A floating white pill with four tabs and the round Create button in the middle. A soft pill slides behind the open tab. |
| Side menu | Slides in from the left, rounded on its open side. The account card and counts at the top, then rows in three groups. No row stays marked: each opens a screen on top. |
| Prompt bar | A white pill with a line round it, a sparkle, example prompts that change every few seconds, and the brand microphone. |
| Quick actions | Four rounded tiles with an icon and a word. |
| Cards | `bg_card`: white, 22 dp corners, a thin line. A brand card (`bg_card_brand`) is used for the one thing on a screen that matters most. |
| Tool cards | An icon on a rounded tile, a name, and one line about it, two to a row. |
| Charts | Bars in the brand colour on a sunken track, with rounded ends. |
| Avatar | The Google picture in a brand ring, or initials when there is none. |
| Explore cards | The image in its own shape with 18 dp corners, the heart count in a dark pill in the corner, then two lines of the prompt and the creator's avatar and name. Two staggered columns. |
| Model picker | A bottom sheet of rows: name, a line about the model, maker and speed, and a check on the chosen one. The chosen row has a brand outline (`bg_option`). |
| Badges | Small round badges on gallery cards: microphone for spoken, heart for favourites, globe for shared in Explore. |

## Motion

Short and quiet; nothing loops except the prompt bar's examples and the progress ring.

| Where | What moves |
| --- | --- |
| Changing tabs | The old tab fades out as the new one fades in (Material fade through) |
| Opening a screen on top | It slides in from the side, the old one slides away (shared axis) |
| Opening an image | It grows out of the card that was tapped, and shrinks back into it |
| Bottom bar | The pill stretches on its way to the new tab; the icon pops |
| Side menu | Slides in over a dimmed screen. A tapped row opens its screen after the menu has gone. |
| Tools, Prompt tips | Cards rise in one after another |
| Shapes guide | Each frame grows into its shape |
| Your stats | Bars grow from zero, one after another |
| Prompt of the day | The picture settles into place |
| Sign in | Example pictures drift past at the top |

## Pictures

| Files | What they are |
| --- | --- |
| `app/src/MediaHubLogo.png`, `app/src/MediaHubSplash.gif` | The original art. Not part of the installed app. |
| `drawable-nodpi/mediahub_logo.png` | The robot, cut out of the logo |
| `drawable/wordmark.xml` | The lettering, in the brand colour |
| `drawable/idea_*.xml` | Twelve drawings, one per idea. Also used for the styles and the sign-in screen. |
| `drawable/ic_*.xml`, `nav_*.xml` | Interface icons |
| `drawable/ic_google.xml` | The Google G, only for the sign-in button |
| `drawable/image_error.xml` | Shown when an image can't be loaded |
| `drawable-xxxhdpi/ic_launcher_foreground.png`, `mipmap-*/` | Launcher icons |

The `idea_*` drawings were made for this app. They are vectors, so they stay sharp at any size. Many interface icons use shapes from Google's Material Icons (Apache License 2.0). No stock photos are used.

## Dark mode

Settings › Theme: follow the phone, light, or dark. Stored in `AppPreferences`.

## Words

Short, plain and in the second person. Buttons say what happens: "Use this prompt", "Try this prompt". Errors say what went wrong and what to do next. All fixed texts are in `res/values/strings.xml`, grouped by screen, except the server error messages (see [development.md](development.md#translate-the-app)).
