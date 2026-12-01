# Atlas — Key flows

Screen IDs refer to frames on the stage 2 page. The haptic names follow the Northstar table.

## Flow 1: Save → read → highlight → card → review → back to the passage

```
Share / paste ──► Saved instantly (local) ──► Kiln reachable? ──yes──► Extracted ──► Reader
                        │                         │no                    │fail
                        │                         ▼                      ▼
                        │                  Pending extraction     Extraction failed
                        │                  (web view meanwhile,   (web view + Retry)
                        │                   auto-retry on reach)
                        └─ duplicate? ──► "Already saved in <topic> · Open" (no new copy)

Reader ──select──► menu ──Card──► Make card (back = passage) ──save──► card glyph in text
Review ──show answer──► grade ··· View source ──► Reader at the passage (pulse) ──back──► same card
```

1. **Share from any app** (C1). The Atlas save sheet rises over the other app.
   - The link is written to Firestore's local cache at once.
   - The sheet shows the page title once extraction finishes, otherwise the domain.
   - Haptic `ContextClick` when "Saved" appears.
   - **Why save before extracting:** the save must never depend on the laptop (principle 2).
2. **Topic, optional.** The sheet shows a chip row: `Inbox ▾` plus your 3 most recent topics.
   - One tap files the source, with `SegmentTick`.
   - If you don't touch the sheet, it closes after 4 s and you're back in the app you were in.
3. **Extraction outcome.** The sheet updates in place:
   - **Extracted** (C2): title, site, reading time and cover. Actions: `Read now`, `Done`.
   - **Pending** (C3), when the server is unreachable:
     - The sheet says "Saved. Atlas will fetch a clean copy when your laptop is reachable."
     - The source shows a quiet "Waiting for laptop" chip.
     - Atlas retries when the app comes to the foreground, when the network changes, and every
       15 min while anything is pending.
   - **Failed** (C5), when the server answered with an error. The sheet offers
     `Read original` and `Try again`. Failed sources are retried automatically 3 times
     (after 1, 3 and 7 days), then wait for `Try again` (changed with the offline library;
     see `06-offline-library.md`).
   - Whatever the outcome, the clean copy is fetched and **stored on the phone as soon as it
     exists, whether or not you ever open the source.** Existing sources are backfilled.
   - **Duplicate** (C4): the URL is normalised (the `utm_*` parameters, fragment, `www.`,
     trailing slash and AMP are stripped) and matched. The sheet shows "Already saved in
     Cognitive science · Open", and no copy is made.
4. **Read** (R1). Opening a source sets it to Reading. The Reader resumes where you left off.
   - A **Pending** or **Failed** source opens in the **web view** (R8, R9), with ad blocking
     on. It follows the app theme, and a sun/moon toggle switches the page between dark and
     light, remembered per site (R13).
   - A bottom info line explains the state, and highlighting is off there.
   - When extraction completes while you're in the web view, a snackbar offers
     "Clean copy ready · Switch". Atlas never switches by itself, so you don't lose your place.
5. **Highlight** (R2). Select a passage, then pick Highlight, Note or Card.
6. **Make card** (R3).
   - Front is empty and focused. Back is the passage. The sheet carries the source chip
     (title and paragraph number).
   - On Save, the card glyph appears after the passage (bouncy spring), with `Confirm`.
   - New cards are due **tomorrow**, counted against the daily new-card limit.
7. **Review** (V3, V4). The card appears in the daily queue.
   - Tap the card to show the answer, with `SegmentTick`.
   - The back shows the passage in the reading font with `View source`.
   - The grade buttons show their next intervals.
8. **View source** (R12).
   - Atlas pushes the Reader scrolled to the passage. The passage pulses once
     (`highlight-active` easing back over 1.2 s, with `GestureEnd` on landing).
   - A floating `Back to review` pill sits at the bottom. Back or the pill returns you to the
     same card, answer still showing, so you can grade it.
   - **Why the answer stays showing:** you went to check the source, not to start the card
     again.

## Flow 2: AI-suggested cards (copy → paste → approve, with no API)

```
Source ⋯ ─► Suggest cards ─► [1 Copy prompt] ─► (your AI chat) ─► [2 Paste reply] ─► parse
                                                                       │
                       ┌──────────── ok ───────────────────────────────┤ error ─► A4 (fix / copy again)
                       ▼
            [3 Review one by one: Keep · Edit · Discard] ─► Summary: "Kept 5 of 8 · Cognitive science"
```

1. **Start** from the source's `⋯` menu → `Suggest cards` (A1). It's also offered in the
   end-of-article block once the source is Done.
2. **Step 1: Copy prompt.**
   - Atlas builds the prompt from the clean text (below) and shows a short preview: the first
     lines and its length.
   - `Copy prompt` copies it to the clipboard, with `ContextClick`, and the step ticks.
   - `How many cards` offers 5 / 8 / 12, default 8. This is the flow's only option.
3. **Go to any AI chat.** Atlas doesn't name or link a specific app. It says "Paste it into
   any AI chat, then copy the whole reply."
4. **Step 2: Paste reply** (A2).
   - `Paste reply` reads the clipboard only when you tap it. Android shows its own
     clipboard-access notice.
   - A text area accepts a manual paste too.
   - Parsing is instant, with `Confirm` when the cards are found.
   - **Why a button and not an automatic read on return:** reading the clipboard silently
     would feel like Atlas watching your clipboard, and Android would warn about it anyway.
5. **Step 3: Approve one by one** (A3).
   - Cards are shown one at a time, with a "3 of 8" counter.
   - Each card has three actions: `Discard`, `Edit` and `Keep`.
   - Swipe right keeps the card, swipe left discards it. `GestureThresholdActivate` fires at the
     threshold and `Confirm` on keep.
   - `Undo` steps back one card.
   - **Nothing is added until you tap Keep** (the user's rule).
6. **Passage links.** Each card in the reply carries a `SOURCE` quote.
   - Atlas fuzzy-matches the quote in the clean text.
   - If found, keeping the card also creates a highlight there with the card glyph, so AI cards
     link back to the passage like any other card (principle 3).
   - If not found, the card shows "No matching passage" and is kept without a link.
7. **Summary.** "Kept 5 · Discarded 3 · added to Cognitive science", with `Done`.
   - If you leave mid-way, the remaining suggestions are kept on the source as
     "4 suggestions waiting", so nothing is lost.

### Prompt template (strict output format)

```
You are helping me turn an article into spaced-repetition flashcards.

Rules:
- Write {N} cards. Each card tests one idea that matters for understanding the article. No trivia, dates or names unless they are the point.
- Front: a question I can answer from memory in one or two sentences.
- Back: the answer, at most 40 words, in plain language.
- For each card, quote the single sentence from the article it is based on, copied exactly.
- Output ONLY the cards, in exactly this format, with nothing before or after:

===CARD===
Q: <question>
A: <answer>
SOURCE: "<exact sentence from the article>"
===END===

ARTICLE
Title: {title}
Site: {site}
---
{clean text, trimmed to 12,000 words; if trimmed, a line "(Trimmed to the first 12,000 words)"}
```

**Parser rules:**

- Find every `===CARD=== … ===END===` block; text outside the blocks is ignored. Chats often add
  a sentence before or after the cards anyway.
- `Q:` and `A:` are required, and their values may span several lines. `SOURCE:` is optional.
- Markdown bold, list bullets and code fences around the blocks are stripped.
- A block missing `Q:` or `A:` is skipped and counted: "Read 6 cards · skipped 2 that were
  incomplete."
- Zero valid blocks gives the parse error (A4): "Couldn't read cards from that reply. Check that
  the reply still has its ===CARD=== lines, or copy the prompt again."

## Flow 3: AI summary (same copy → paste)

1. From the source `⋯` menu → `Summarize with AI`. This follows the same two steps as Flow 2,
   with a different prompt:

```
Summarize this article for my notes.
Output ONLY this, with nothing before or after:

===SUMMARY===
<3–5 sentences, plain language>
KEY POINTS:
- <point>
- <point>
- <point>
===END===

ARTICLE
Title: {title}
---
{clean text}
```

2. The result appears at the top of the source (R1) as a collapsible **Summary** block, labelled
   "From your AI chat", with `Edit` and `Replace`.
   - It's stored on the source, not as a note.
   - **Why not as a note:** notes are for your own thinking. Mixing AI text in with them would
     blur that line, and "Explain it back" exists for exactly that difference.
3. Collapsed, it shows the first 2 lines. The state is remembered per source.

## Flow 4: Explain it back

1. At the end of an article (past 90%), the end-of-article block offers `Mark as done`.
2. On Done (`Confirm`), the block turns into a single field: "In a few sentences, what was this
   about?", with `Save as note` and `Skip`.
3. Saving creates a note on the source titled "In my own words", which is
   pinned first in the source's notes.
4. Skipping is fine, and Atlas never asks again for that source. Explain it back can still be
   started later from the source's `⋯` menu.

**Why one prompt, right at Done:** that's the moment the article is freshest, and it costs one
field. Repeated nudges would break principle 5.

## Flow 5: Review session details

- **Queue:** due cards first (most overdue first), then new cards up to the daily limit,
  interleaved one new card every 4 reviews. Ordering is across all topics, or a single topic
  from the hub or Topic header.
- **Grades:** Again / Hard / Good / Easy. Each button shows its next interval, for example
  "10m · 2d · 5d · 12d". Good is the filled button because it's the honest default.
- **Haptics:** every grade fires the same light `Confirm`. There's no harsher haptic for Again,
  because forgetting is part of learning.
- **Undo:** the top bar's undo reverts the last grade, with `ToggleOff`.
- **Leaving early:** progress is kept. Today shows "12 left · Continue".
- **Large backlog** (V1 variant): over 100 due, the hub offers "Review 50" as the primary
  action, and the full count stays secondary. There's no warning colour.
- **Offline:** review works fully offline. Grades sync later.
- **Streak and milestones:** see `07-insights.md`. A milestone shows once on Session done, with
  one `Confirm`.
