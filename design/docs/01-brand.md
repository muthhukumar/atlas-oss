# Atlas — Brand

## The concept: a map of what you know

An atlas is a book of maps. Atlas the app keeps one map for each subject you study, and you
draw it yourself. Each time you save a source, read it, mark a passage or keep a card, you
chart a little more of that region. Over time you can see the shape of what you know, and
which parts are still blank.

That idea drives three product choices:

1. **Topics are regions.** There are no folders or tags. Each topic is a single flat region
   that holds its sources, notes and cards.
2. **Knowing is charted, not scored.** A topic's mastery is the share of its cards that have
   matured. Atlas shows that as *charted territory*, not as points, levels or grades.
3. **Every line leads back to the ground.** Any card or note can take you back to the exact
   passage it came from. A map is useful only if you can find the place it describes.

## Name, tagline, voice

- **Name:** Atlas. Lowercase in the wordmark, title case in prose.
- **Tagline:** *A map of what you know.*
- **Alternates:** *Chart what you read.* for onboarding, and *Read it. Keep it.* for the store
  listing and short contexts.
- **Voice:** the same as Northstar's, so plain, short, second person and warm without being
  cute. No exclamation marks, no emoji, no guilt, sentence case. Atlas adds one rule:
  **name the passage, not the system**. Write "Back to the passage", not "Open source anchor".

| Situation | Write | Don't write |
|---|---|---|
| Server unreachable on save | "Saved. Atlas will fetch a clean copy when your laptop is reachable. You can read the original now." | "Extraction server offline (ECONNREFUSED)" |
| Extraction failed | "Couldn't get a clean copy of this page. Read the original, or try again." | "Parsing error. Please retry later." |
| Duplicate | "Already saved in Cognitive science · Open" | "Duplicate URL detected!" |
| Nothing due | "Nothing due. Charted for today." | "🎉 All caught up!" |
| Streak broken | "Streak paused" | "You lost your 12-day streak" |
| Leech card | "This card keeps slipping. Rewrite it?" | "Leech detected (8 lapses)" |
| Inbox empty | "Inbox clear. Everything has a home." | "No items" |
| Parse failed (AI paste) | "Couldn't read cards from that reply. Check that the reply still has its CARD lines, or copy the prompt again." | "Invalid format" |
| Done reading | "Done. Explain it back in a few sentences?" | "Congratulations on finishing!" |

## The mark: Survey A

The mark is a peak drawn as an open letter **A**. A contour line crosses it instead of a
straight crossbar.

- Read as a **peak**, it is the subject you're climbing.
- Read as a **contour line**, the crossbar is the height you have reached. Cartographers draw
  contour lines to join points of equal height.
- Read as a **letter**, it is a monogram for Atlas.

It is drawn in two strokes with round caps and joins, at the same stroke weight as the rays of
Northstar's star.

| File | Use |
|---|---|
| `brand/atlas-icon.svg` | App icon master (squircle + mark) |
| `brand/atlas-mark.svg` | Mark alone, `currentColor`, ≥ 24 px |
| `brand/atlas-mark-small.svg` | 16–20 px: thicker strokes (10 instead of 7), and the contour flattens to a gentle arc so it doesn't blur |

## App icon direction

The icon follows the same rules as Northstar's, so the two read as one family on a home screen.

- **Ground:** a true black squircle with the Geist-palette hairline (`#2A2A2F`). This is the
  same tile as Northstar's.
- **Mark:** the Survey A in primary ink (`#EDEDED`). It is monochrome because Atlas has no
  accent colour. That is the deliberate difference from Northstar: Northstar is *the gold
  star*, Atlas is *the white A*. Side by side, the two icons read as siblings, not twins.
- **Optical size:** the mark spans about 52% of the tile width and sits on the optical center.
  The peak rises above center the way Northstar's north ray does.
- **Android:**
  - The adaptive foreground is the mark alone, inside the 66 dp safe zone; the background is
    `#000000`.
  - The **themed (monochrome) icon** is the mark silhouette, which Material You may tint.
  - Northstar offers a palette-following launcher alias, but Atlas has only one palette, so it
    needs none.
- **macOS:** the same tile with a faint inner hairline. No gradient, glow or bevel.
- **Widget (next phase):** the due-count widget can draw the contour line rising up the A as
  the day's reviews get done. That is the live counterpart to Northstar's filling ring, and
  the only place the mark moves.

## Wordmark

- `atlas` is set in **Geist SemiBold**, lowercase, with −3% tracking. It uses the same
  construction as `northstar`, so the two names set side by side look like a pair.
- **Lockup:** the mark sits left of the wordmark at cap height. The gap is 0.4 × cap height.
- **Colour:** the whole lockup uses the `text` token, with no accent anywhere.

## How the map idea shows up in the UI

The map idea stays subtle. Each use below does a real job, and none of them decorates the
screen.

| Place | How it appears | Why it earns its place |
|---|---|---|
| **Topic mastery** | A thin meter whose filled part is solid ink. The unfilled part is drawn as faint survey ticks, like the scale bar on a map, with the label "62% charted". | Unknown ground looks blank but measured, which reads as "not yet", not "failed". |
| **Topics list** | Each topic row shows a small charted meter and the count of cards due. There are no topic colours, so a region's name and shape carry its identity. | Keeps the screen monochrome and calm. |
| **Loading** | A single contour line draws itself from left to right (stroke-dashoffset, 900 ms loop). It only appears after 400 ms, so fast loads show nothing. | This is Atlas's equivalent of Northstar's twinkling star. |
| **Empty states** | The Survey A outline at 30% ink above a dashed horizon line, with one plain sentence: "Uncharted. Save a link to start this topic." No illustrations of people. | A dashed line is how maps mark the unsurveyed. |
| **Back to the passage** | Landing on a passage from a card or note scrolls the passage into view and pulses its highlight once (1.2 s). This is the brand's signature interaction. | It is the promise that every line leads back to the ground. |
| **Review complete** | "Charted for today." The topic meters on the done screen fill to their new values with the snappy spring. | The reward is seeing ground covered, not confetti. |
| **Reader progress** | A 2 px progress line at the top edge, with a tick where you resumed from. | A map is how you find where you are. |

**Avoid:** compass roses, globes, parchment, folded-map textures, latitude-longitude grids as
backgrounds, pins, "explorer" or "expedition" copy, and treasure or "X marks the spot" jokes.
Use the map idea only where it explains something about your knowledge.
