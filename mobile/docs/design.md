# Design

The look comes from the Media Hub design in Canva: orange sheets with round corners, peach fields, the robot, and the hand-drawn lettering. The design showed a shop. The app took over its style, but none of its shop content.

## Colours

In `res/values/colors.xml`. Dark mode replaces some of them in `res/values-night/colors.xml`.

| Name | Light | Dark | Used for |
| --- | --- | --- | --- |
| `orange` | `#BF592B` | same | Main colour: headers, sheets, tab bar, buttons |
| `orange_accent` | `#FE854F` | same | Lettering, banner, active dot |
| `peach` | `#EDBEA4` | same | Text fields, notices, icons of tabs that are not selected, empty image frames |
| `yellow` | `#FFC61A` | same | Text of selected chips, icons of styles, avatar |
| `cream` | `#FFF4EA` | same | Names of ideas, outlines and errors on orange |
| `brown` | `#372A28` | same | Text on peach and yellow |
| `tile` | `#372A28` | `#4D3C38` | Cards of ideas and styles, selected chips |
| `gold` | `#946C0A` | `#E3B23C` | The search and "See all" buttons |
| `screen_background` | `#E7F0F1` | `#1E1716` | Behind everything |
| `surface` | `#FFFFFF` | `#2E2422` | Cards and dialogs |
| `text_primary` | `#372A28` | `#F7EDE6` | Text |
| `text_secondary` | `#6B5A55` | `#C9B5AC` | Dates and hints |
| `link` | `#BF592B` | `#FE9A6C` | Links and outlined buttons |
| `error` | `#B3261E` | `#FFB4AB` | Errors outside the orange sheets |
| `splash_background` | `#E7F0F1` | same | Splash and launcher icon |

Use the names for a purpose (`surface`, `text_primary`, `link`) on anything that has to work in dark mode.

## Type

Poppins for titles, labels and buttons. DM Sans for everything that is read. Both come from Google Fonts through Play services. On a phone without Play services, or before the first download, Android's own font is used.

Text styles are in `res/values/styles.xml`:

| Style | Font and size | Used for |
| --- | --- | --- |
| `Text.MediaHub.SheetTitle` | Poppins bold 36 | Titles on orange sheets |
| `Text.MediaHub.Title` | DM Sans bold 22 | Titles on screens |
| `Text.MediaHub.Greeting` | Poppins medium 19 | Small greeting at the top |
| `Text.MediaHub.Section` | DM Sans 16 | Headings of sections |
| `Text.MediaHub.FieldLabel` | Poppins 16 | Labels on orange sheets |
| `Text.MediaHub.Body` | DM Sans 15 | Running text |
| `Text.MediaHub.Link` | Poppins 14 | Links |
| `Text.MediaHub.Caption` | DM Sans 13 | Dates and notes |

Sizes are in `sp`, so they follow the text size the user has set on the phone.

## Parts

| Style | What it is |
| --- | --- |
| `Widget.MediaHub.Button.Primary` | Filled orange button, 56 dp high |
| `Widget.MediaHub.Button.Secondary` | Outlined button |
| `Widget.MediaHub.Button.Text` | Button without a frame |
| `Widget.MediaHub.Button.Outlined.White` | Outlined button on orange sheets |
| `Widget.MediaHub.Button.Mode` | One half of the Type it / Say it switch |
| `Widget.MediaHub.IconButton` | 48 dp button with only an icon |
| `Widget.MediaHub.Field` | Pill-shaped text field on orange |
| `Widget.MediaHub.Field.OnScreen` | The same field on the normal background |
| `Widget.MediaHub.FieldText` | Text inside those fields |
| `Widget.MediaHub.Chip` | Theme, style and idea chips |
| `Widget.MediaHub.Row` | Row in Profile and Settings |
| `Widget.MediaHub.NavItem` | Tab in the bottom bar |
| `Shape.MediaHub.Photo` | Round corners of images, 18 dp |

Layouts that several screens share: `view_header` (title bar), `view_search_header` (menu, field and button), `view_empty` (robot, text and button for empty screens) and `view_chip`.

Buttons and links are at least 48 dp high, so they are easy to tap.

## Pictures

| Files | What they are |
| --- | --- |
| `app/src/MediaHubLogo.png`, `app/src/MediaHubSplash.gif` | The original art. Not part of the installed app. |
| `drawable-nodpi/mediahub_logo.png` | The robot, cut out of the logo |
| `drawable/mediahub_splash.gif` | The splash animation, 414 × 896, 2 seconds |
| `drawable/wordmark.xml` | The lettering, traced from the splash animation |
| `drawable/paw.xml`, `drawable/dots_*.xml` | Decoration and page dots |
| `drawable/idea_*.xml` | Twelve drawings, one per idea |
| `drawable/intro_*.xml` | Three drawings for How it works |
| `drawable/style_*.xml` | Icons of the styles. Any and Sketch use `ic_sparkle` and `ic_edit`. |
| `drawable/ic_*.xml` | Interface icons |
| `drawable/image_error.xml` | Shown when an image can't be loaded |
| `drawable-xxxhdpi/ic_launcher_foreground.png` | The robot for the adaptive launcher icon |
| `mipmap-*/ic_launcher*.png` | Launcher icons for Android 7, which has no adaptive icons |

The `idea_*` and `intro_*` drawings were made for this app. They are vectors, so they stay sharp at any size. Many of the interface icons use shapes from Google's Material Icons (Apache License 2.0). No stock photos are used.

## Dark mode

Set by the user in Settings and stored in `AppPreferences`. Orange parts stay orange. The splash is always light, because the light background is part of the animation.

## Words

Short, plain and in the second person. Buttons say what happens: "Use this prompt", "Record again". Errors say what went wrong and what to do next. All fixed texts are in `res/values/strings.xml`, grouped by screen, except the server error messages (see [development.md](development.md#translate-the-app)).
