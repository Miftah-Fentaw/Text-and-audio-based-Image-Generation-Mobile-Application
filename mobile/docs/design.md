# Design

Mint is black and white with one bright colour, so the pictures stand out: lime `#E3F432`, round corners, and the Mint logo. There are no gradients in the interface. The only fades are over pictures, where text or the screen edge needs them.

## Colours

The brand colour is **Mint lime, `#E3F432`**, the same in both themes. Around it the light theme is white with black text, and the dark theme black with white text. Light and dark are both first-class; every colour has a value in `res/values/colors.xml`, and the ones that change have one in `res/values-night/colors.xml`.

Lime is a fill. Buttons, the Create button, chips, the brand card, the "New" pill, the voice orb and the splash are lime, always with black on top. Lime is too light to read on white, so where the brand needs a line, an icon, text or a chart bar on the page, `accent` is used instead: black in the light theme, lime in the dark one.

| Name | Light | Dark | Used for |
| --- | --- | --- | --- |
| `brand` | `#E3F432` | `#E3F432` | Filled buttons, the Create button, chips, brand cards, the splash, the launcher icon |
| `on_brand` | `#000000` | `#000000` | Text and icons on lime |
| `accent` | `#000000` | `#E3F432` | Brand text, icons, outlines, chart bars, the open tab's icon |
| `accent_soft` | `#F4FBAD` | `#292C09` | Lime tint: the pill behind the open tab, icon tiles, tags, chosen cards |
| `background` | `#FFFFFF` | `#000000` | Screens |
| `surface`, `surface_raised` | `#FFFFFF` | `#111111`, `#1A1A1A` | Cards, sheets, the side menu, the bottom bar |
| `surface_sunken` | `#F2F2F2` | `#1F1F1F` | Pills, fields, chart tracks |
| `outline`, `outline_strong` | `#E6E6E6`, `#CCCCCC` | `#262626`, `#3D3D3D` | Card edges, the prompt bar |
| `text_primary`, `text_secondary`, `text_tertiary` | `#000000`, `#5C5C5C`, `#8A8A8A` | `#FFFFFF`, `#A6A6A6`, `#737373` | Text |
| `snackbar`, `snackbar_action` | `#000000`, `#E3F432` | `#FFFFFF`, `#000000` | Messages at the bottom |
| `error`, `error_soft` | `#C4282B`, `#FDE7E7` | `#FF8A85`, `#3A1C1E` | Errors and Delete |

The **Continue with Google** button uses Google's own neutral colours (`google_button_*`) and the four-colour G, as Google's guidelines ask. The idea drawings and photos keep their own colours.

## Logo

The Mint logo is a black "M" that flows like a ribbon, with "int" beside it. It always sits on lime or is drawn in the text colour:

| Where | How |
| --- | --- |
| Launcher icon | The black mark on lime, adaptive, with a monochrome layer for themed icons |
| Splash | The animation `raw/mint_splash.gif`, played once on lime |
| Side menu, sign in, onboarding, About | `mint_tile`: the mark on a lime rounded square, like the app icon, next to the name |
| The brand card in Tools | The mark alone, black on the lime card |

## Type

Headings in **Poppins**, everything else in **DM Sans**, both from Google Fonts.

| Style | Font and size | Used for |
| --- | --- | --- |
| `Text.Mint.Display` | Poppins bold 32 | The sign-in title |
| `Text.Mint.Headline` | Poppins bold 24 | Tab titles, "What will you create today?" |
| `Text.Mint.Title` | Poppins medium 18 | Screen titles, card titles |
| `Text.Mint.Subtitle` | Poppins medium 15 | Names in cards and rows |
| `Text.Mint.Label` | Poppins medium 13 | Buttons, chips, badges |
| `Text.Mint.Body`, `BodySmall` | DM Sans 15, 13 | Text |
| `Text.Mint.Caption` | DM Sans 12 | Dates, counts, notes |
| `Text.Mint.Overline` | Poppins medium 11, spaced | Small headings above cards |

## Parts

| Part | What it looks like |
| --- | --- |
| Bottom bar | A floating pill, white or near black, with four tabs and the round lime Create button in the middle. A lime-tinted pill slides behind the open tab. |
| Side menu | Slides in from the left, rounded on its open side. The account card and counts at the top, then rows in three groups. No row stays marked: each opens a screen on top. |
| Prompt bar | A pill with a line round it, a sparkle, example prompts that change every few seconds, and the lime microphone button. |
| Quick actions | Four rounded tiles with an icon and a word. |
| Cards | `bg_card`: white, 22 dp corners, a thin line. A brand card (`bg_card_brand`) is used for the one thing on a screen that matters most. |
| Tool cards | An icon on a rounded tile, a name, and one line about it, two to a row. |
| Charts | Bars in `accent` (black, or lime in the dark theme) on a sunken track, with rounded ends. |
| Avatar | The Google picture in a lime ring, or initials on a lime tint when there is none. |
| Explore cards | The image in its own shape with 18 dp corners, the heart count in a dark pill in the corner, then two lines of the prompt and the creator's avatar and name. Two staggered columns. |
| Model picker | A bottom sheet of rows: name, a line about the model, maker and speed, and a check on the chosen one. The chosen row has a lime tint and an `accent` outline (`bg_option`). |
| Badges | Small round badges on gallery cards: microphone for spoken, heart for favourites, globe for shared in Explore. |

## Motion

Short and quiet; nothing loops except the prompt bar's examples and the progress ring. With animations turned off in the phone's settings, the splash shows the finished logo instead of its animation.

| Where | What moves |
| --- | --- |
| Splash | The Mint mark wobbles into shape and "int" types in, about 1.5 seconds, then the logo stays a moment |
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
| `app/src/MintLogo.png` | The logo as designed, 2000 × 2000. Not part of the installed app; the pictures below are made from it. |
| `raw/mint_splash.gif` | The splash animation, 414 × 896. The file loops and holds its last frame; the app plays it once. |
| `drawable-nodpi/mint_mark.png` | The mark alone, black on transparent, so it can be tinted |
| `drawable/mint_tile.xml` | The mark on a lime rounded square |
| `drawable/idea_*.xml` | Twelve drawings, one per idea. Also used for the styles and the sign-in screen. |
| `drawable/ic_*.xml`, `nav_*.xml` | Interface icons |
| `drawable/ic_google.xml` | The Google G, only for the sign-in button |
| `drawable/image_error.xml` | Shown when an image can't be loaded |
| `drawable-*dpi/ic_launcher_foreground.png`, `mipmap-*/` | Launcher icons: the mark for the adaptive icon in five densities, and lime rounded and round pictures for Android 7 |

The `idea_*` drawings were made for this app. They are vectors, so they stay sharp at any size. Many interface icons use shapes from Google's Material Icons (Apache License 2.0). No stock photos are used.

## Dark mode

Settings › Theme: follow the phone, light, or dark. Stored in `AppPreferences`.

## Words

Short, plain and in the second person. Buttons say what happens: "Use this prompt", "Try this prompt". Errors say what went wrong and what to do next. All fixed texts are in `res/values/strings.xml`, grouped by screen, except the server error messages (see [development.md](development.md#translate-the-app)).
