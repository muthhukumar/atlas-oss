# Atlas — Reader spec

The Reader is the one significant addition to the Northstar design system. Everything else in
Atlas uses Northstar's tokens and components with the Geist palette and no accent colour. The
Reader's own values live in `tokens/atlas.tokens.json` under `reader.*` and `highlight.*`.

## 1. Fonts

All four reading fonts ship in both apps, and you switch between them in the Aa sheet. A new
install defaults to **Literata**. Your last choice applies to every source; there are no
per-source font settings.

| Font | Role | Optical adjustment | Licence | Bundled weights |
|---|---|---|---|---|
| **Literata** (default) | Drawn for e-reading on phones | none | OFL | variable opsz 7–72, wght 400–600, italic |
| **Source Serif 4** | Neutral and sturdy | none | OFL | variable opsz 8–60, wght 400–600, italic |
| **Newsreader** | Editorial, closest to print | size ×1.06, line height +0.05 (its x-height is smaller) | OFL | variable opsz 6–72, wght 400–600, italic |
| **Geist** | Sans, same as the app UI | line height −0.05 | OFL | already bundled |

The three serifs add about 1.1 MB as variable fonts. The optical-size axis follows the
rendered size automatically (`font-optical-sizing: auto` on Mac; the `opsz` variation setting
in Compose).

**Why the optical adjustments:** with them, the four fonts look the same size at the same
step, so switching fonts doesn't make the page jump.

## 2. Type scale

The Reader uses the same scale on Android and Mac. Reading doesn't get the Mac's compact
scale: long text needs the same size wherever you read it.

The size control has 8 steps; the default is **18**. Line spacing has 3 settings, and Normal
is the default.

| Step | Body size | Compact | Normal | Relaxed |
|---|---|---|---|---|
| 1 | 15 | 21 | 24 | 26 |
| 2 | 16 | 22 | 26 | 28 |
| 3 | 17 | 24 | 27 | 30 |
| **4** | **18** | 25 | **29** | 32 |
| 5 | 19 | 26 | 29 | 32 |
| 6 | 20 | 27 | 31 | 34 |
| 7 | 22 | 30 | 33 | 36 |
| 8 | 24 | 32 | 36 | 40 |

The line-height ratio falls from 1.6 to 1.5 as the size grows, because bigger type needs
proportionally less leading. On Android these values are sp, so they also scale with the
system font size, capped at 1.3×.

Other elements are sized relative to the body:

| Element | Spec |
|---|---|
| Title (H1) | Serif 600, 1.55 × body, line height 1.2, tracking −1%, `text-wrap: balance` |
| H2 / H3 | Serif 600 at 1.3 × / 1.12 × body; 1.4 em space above, 0.5 em below |
| Paragraph | Spacing 0.9 em; ragged right (never justified); automatic hyphenation (`Hyphens.Auto` in Compose, `hyphens: auto` on Mac) |
| Byline | Geist `footnote` 13/18 in `reader-text-2`: site · author · date · reading time |
| Blockquote | Serif italic, body size, `reader-text-2`, 2 px `reader-line` rule, 16 px indent |
| Lists | 1.3 em indent; 0.35 em between items |
| Inline code | Geist Mono at 0.86 × body on a `reader-code-bg` tint, `radius-xs` |
| Code block | Geist Mono 0.82 × body, line height 1.5; scrolls sideways inside its own box, never wraps |
| Images | Fill the text column, `radius-sm`, tap to zoom. Caption in Geist `footnote` `reader-text-2`, 8 px below |
| Links | Text colour with a 1 px underline at 3 px offset, in `reader-text-2`. Not blue, because blue means focus. Tap opens a small sheet: Open in browser · Copy · Save to Atlas |
| Tables | Geist `callout`; scroll sideways in their own box; first column sticky |
| Rule (hr) | A short centred contour dash (24 px wave), not a full-width line |
| Footnotes | Superscript link; a tap shows the note in a small sheet without leaving your place |

## 3. Measure and margins

| | Android phone | Android tablet / foldable | Mac |
|---|---|---|---|
| Column | Full width minus margins | max 68 ch, centred | max 68 ch (about 680 px at 18), centred in the reading pane |
| Side margin | **24 dp** (wider than the app's 16 dp gutter) | auto | auto, minimum 32 px |
| Top | Title starts 24 dp below the top bar | same | 48 px |
| End | 120 dp of space after the end-of-article block | same | same |

At 18 sp on a 412 dp phone, this gives about 40 characters per line. That's the shortest
comfortable measure, so the default stops at 18, not 20.

## 4. Themes

The Reader's theme is separate from the app's. **Auto**, the default, follows the app: Geist
dark gives Dark, and Geist light gives Light. Sepia is always a manual choice.

| Token | Dark | Light | Sepia |
|---|---|---|---|
| `reader-bg` | `#121212` | `#FBFBF9` | `#F4ECD8` |
| `reader-text` | `#D9D6CF` (12.9:1) | `#1C1C1C` (16.4:1) | `#3B2F22` (11.0:1) |
| `reader-text-2` | `#9C978D` (6.4:1) | `#66625B` (5.9:1) | `#75664F` (4.7:1) |
| `reader-line` | `#2A2A2A` | `#E6E4DF` | `#E2D6BB` |
| `reader-code-bg` | `#1C1C1C` | `#F0EFEA` | `#EBE0C6` |
| `reader-selection` | `#38383A` | `#D9D9D4` | `#E0D2B0` |
| `reader-progress` | `#D9D6CF` at 60% | `#1C1C1C` at 60% | `#3B2F22` at 60% |

**Why `#121212` and not the app's `#0a0a0a`:** on OLED screens, light text on true black
smears while you scroll. A slightly lifted black and off-white text keep long reads
comfortable. The app shell stays Geist dark, so leaving the Reader feels like stepping out of
a dimmed room.

**Why off-white text:** pure `#EDEDED` on dark makes letters glow at reading sizes.
`#D9D6CF` is warmer and still gives 12.9:1 contrast.

When you switch theme, all the colours cross-fade together over 300 ms with the standard
easing. The scroll position doesn't change.

## 5. Highlight system (option B: one colour, marked by what it became)

Every highlight uses the same soft yellow. The way it is drawn tells you what it became.

| State | Drawing | Tokens (dark / light / sepia) |
|---|---|---|
| **Highlight** | Fill behind the text, radius 3, `box-decoration-break: clone` across lines | `highlight` `#4A3F14` / `#FFEB99` / `#EDD27C`. Text on the fill: 7.2 / 14.3 / 8.7 : 1 |
| **Has a note** | Fill plus a 1.5 px dotted underline at 3 px offset in `reader-text-2`, and a 14 px note glyph after the last word | the same fill |
| **Became a card** | Fill plus a 14 px card glyph after the last word, in `reader-text` | the same fill |
| **Note and card** | Both marks: the underline and both glyphs, card glyph last | the same fill |
| **Active** (tapped, or the target of "Back to the passage") | Stronger fill that eases back to normal over 1.2 s | `highlight-active` `#6B5A1A` / `#FFDD55` / `#E3C055` |
| **Selection** (before acting) | Platform selection with `reader-selection` and handles in `reader-text` | see §4 |

The glyphs are tap targets. They are 14 px to the eye but have a 40 dp hit area, and they open
the note or card directly. When a source has more than one highlight, a quiet margin count in
the Reader's top bar (`3 highlights`) opens the source's Highlights list. That list is a
next-phase feature, but the IA leaves room for it now.

**Why one colour:** colour-coding asks you to make a decision every time you highlight, and
most people stop using the colours within a week. With one colour, Highlight stays a single
tap, and the marks answer the question you actually have while re-reading: "did I already make
a card from this?"

**Anchoring** (design requirement, not implementation): each highlight stores its exact quote,
about 32 characters of text before and after it, and the paragraph index. If a re-extraction
changes the text, Atlas re-finds the quote using the context. A highlight it can't re-find
stays attached to its note or card, is shown in the Highlights list as "Passage moved", and is
never silently dropped.

## 6. Selection menu

Select text with a long-press and drag the handles (system behaviour). The menu appears as soon
as you lift your finger.

```
      ┌───────────────────────────────────────────┐
      │  ▌Highlight   ✎ Note   ▢ Card   ⧉ Copy     │   overlay surface, radius-full, elev-3
      └──────────────────────▼────────────────────┘   height 44, 8 dp above the selection
   The effort of remembering is the part that does the work.
```

- **Anatomy:**
  - Four actions in a pill on `overlay`. Each has a 20 px Lucide icon and a `callout` label.
  - `Highlight` comes first and is drawn as a filled chip in `text` colour. It's the primary
    action and the most common.
  - No colour row (option B); no Share or Search.
- **Placement:**
  - 8 dp above the selection, centred on it and clamped to 12 dp from each screen edge.
  - If there's less than 64 dp above the selection, the menu goes below it.
  - A selection taller than the screen gets a menu pinned near the bottom of the screen.
- **Entrance:** fades in and scales from 0.96 to 1 with the snappy spring (~150 ms visible),
  with its origin at the selection.
- **Exit:** 100 ms fade.
- **Platform menu:** Atlas's menu replaces the system text toolbar. Its Copy covers the one
  system action you need.

| Action | What happens | Haptic |
|---|---|---|
| **Highlight** | The fill sweeps in left to right over 220 ms and the menu closes. Undo snackbar for 6 s. | `Confirm` |
| **Note** | Highlights the passage, then opens the Note sheet (gentle spring) with the passage quoted at the top and the Markdown field focused with the keyboard up. On Save, the dotted underline draws in. | `ContextClick` when the sheet opens; `Confirm` on save |
| **Card** | Highlights the passage, then opens the Make card sheet. Front is empty and focused, hinted "What should this make you recall?". Back is prefilled with the passage. A source chip ("from Why forgetting… ¶4") is pinned at the bottom. A swap button exchanges Front and Back. On Save, the card glyph pops in with the bouncy spring. | `ContextClick` when it opens; `Confirm` on save |
| **Copy** | Copies the passage plus "— Title, Site". Shows the toast "Copied". | `ContextClick` |

Tap an existing highlight to get the **highlight menu**: the same pill with
`Note · Card · Copy · Remove`. Note and Card open the existing item if there is one, or create
one. Remove acts at once with an Undo snackbar; its notes and cards keep their quoted passage.

**Edge cases:**

| Case | What Atlas does |
|---|---|
| Selection overlaps an existing highlight | The two merge into one highlight; any notes and cards stay attached. |
| Selection crosses paragraphs | Allowed; it's one highlight. |
| Selection includes an image | The image is skipped and only the text is kept. |
| Selection longer than 1,200 characters | Highlight works. Card prefills the first 400 characters on the back and shows a note saying it was trimmed. |
| Web-view fallback | No Atlas menu, only the system's. A quiet line in the bottom bar says "Highlights work once a clean copy is fetched." |

## 7. Reader chrome and progress

- **Top bar:** back, the title (it collapses into the bar after you scroll past the H1), `Aa`
  and `⋯`. It hides as you scroll down, comes back when you scroll up 24 dp or tap the middle
  third of the screen, and slides with the gentle spring. The hovering bottom bar never shows
  in the Reader.
- **Progress:** a 2 px line along the top edge in `reader-progress`. While the chrome is
  visible, the top bar shows `38% · 6 min left` in tabular figures.
- **Resume:**
  - Atlas saves the position (paragraph index plus offset) every 2 s while you scroll, and on
    pause.
  - On reopening, it lands where you left off with no scroll animation. A chip reading
    "Resumed · Start from top" shows for 4 s.
  - A tick on the progress line marks where you resumed from.
- **Status:**
  - Opening an Unread source makes it Reading, silently.
  - Atlas never marks a source Done automatically. Past 90%, the end-of-article block appears
    after the last paragraph: `Mark as done` (primary) · `Not yet`.
  - After Done comes the "Explain it back" prompt: one text field, "In a few sentences, what
    was this about?", with Skip. What you write is saved as a note on the source.
- **Why no auto-done:** reaching the end isn't the same as finishing. People skim to the end,
  check the length or jump to the comments. Done is a commitment you make, and it's what
  triggers "Explain it back".

## 8. Aa sheet

A half-height bottom sheet (`raised`, `radius-xl`). The article stays visible behind it and
changes live as you adjust.

```
  Font      [Literata] [Source Serif] [Newsreader] [Geist]     ← each chip set in its own face
  Size      A−   ━━━━━━●━━━   A+        18                      ← 8 detents
  Spacing   [ Compact | Normal | Relaxed ]                      ← segmented, sliding pill
  Theme     (Auto) (Light) (Sepia) (Dark)                       ← 32 dp swatches showing "Aa" in each theme
```

| Control | Haptic |
|---|---|
| Size detent | `SegmentTick` per step; `Reject` when A− or A+ hits the end of the range |
| Font or theme chip | `ToggleOn` |
| Spacing segment | `SegmentTick` |

The scroll position is anchored to the first visible paragraph, so the page reflows around
where you are and doesn't jump.

## 9. Motion and haptics summary

| Moment | Motion | Haptic |
|---|---|---|
| Open a source from a list | Shared-element: the row's title moves into the H1 (gentle, 300 ms) | none |
| Chrome hide/show | Slide 56 dp plus fade, gentle spring, interruptible | none |
| Selection menu in/out | Scale 0.96→1 and fade, snappy / 100 ms fade | none (the system gives the long-press tick) |
| Highlight applied | Fill sweeps left to right, 220 ms | `Confirm` |
| Card or note saved | Glyph pops in, bouncy spring | `Confirm` |
| Back to the passage | Scrolls to the passage (or jumps if it's more than 3 screens away), then the active fill eases back over 1.2 s | `GestureEnd` on landing |
| Theme change | All colours cross-fade, 300 ms | `ToggleOn` |
| Mark as done | The block's check fills, then it collapses into the Explain it back field (snappy) | `Confirm` |

Under reduced motion, every movement becomes a cross-fade or happens instantly. The "Back to
the passage" pulse becomes a static active fill for 1.2 s. Haptics stay.

## 10. Mac Reader (summary for phase 2)

- The Reader uses the same type and theme tokens.
- The reading pane is centred, with the source list to its left.
- Selecting text shows the same menu pill. Keyboard shortcuts:

| Key | Action |
|---|---|
| `H` | Highlight |
| `N` | Note |
| `C` | Card |
| `⌘C` | Copy |
| `J` / `K` or `Space` | Scroll |
| `⌘+` / `⌘−` | Size |
| `⌘⇧D` | Mark as done |
| `Esc` | Clear the selection |

- Highlights show a hover tooltip naming what each one became. That's an extra, not a
  requirement: the glyphs already show it.
