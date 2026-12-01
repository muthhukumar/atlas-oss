# Atlas — Design principles

There are six principles, in priority order. When two of them conflict, the higher one wins.
Principles 1–4 are Atlas's own. Principles 5 and 6 carry over Northstar's contract, so the two
apps behave as one family.

## 1. Every feature serves the loop

Atlas does one thing: **Capture → Read → Understand → Remember**. A feature belongs only if it
makes one of those steps stronger or connects two of them.

- **Do:**
  - Ask "which step does this serve?" before adding any control.
  - Cut what doesn't serve a step, even when it's cheap to build.
  - Keep settings to what changes behaviour you'd notice every day. The only review setting
    is the daily new-card limit.
- **Don't:**
  - Add tags, nesting, graph views, tasks, feeds, gamified levels or extra study modes.
  - Add a setting to settle a design argument.
- **Budget:** no more than 4 tabs, 3 actions in any toolbar, 4 actions in the selection menu,
  and 1 review setting.

## 2. Save first, sort later

A link you meant to keep must never be lost. The laptop server being off, a bad network or a
broken page are Atlas's problem to deal with, not yours.

- **Do:**
  - Write the link to Firestore's local cache the instant you share it, then extract in the
    background.
  - Keep the topic optional; untopiced sources land in the Inbox.
  - Let you read a pending or failed source right away in the web view.
  - Auto-retry pending extractions when the server becomes reachable.
  - Store every clean copy on the phone as soon as it's extracted, opened or not, and backfill
    the sources you already have.
- **Don't:**
  - Block saving on extraction.
  - Show an error dialog in the share sheet.
  - Ask "which topic?" before saving.
  - Let a duplicate create a second copy.
- **Budget:**
  - Share sheet → "Saved" in ≤ 600 ms, offline included.
  - Paste → saved in one tap.
  - The server status indicator never takes more than one line and never uses `danger`
    colour.

## 3. The passage is the anchor

Highlights are what connect everything. Every note and card that comes from reading keeps a
link to the exact words it came from, and you can always get back there in one tap.

- **Do:**
  - Anchor highlights by quote plus surrounding context, so they survive re-extraction.
  - Show the passage inside the note or card it produced.
  - Make "View source" during review land on the passage and pulse it once.
  - Mark in the text what each highlight became (a note underline or a card glyph).
- **Don't:**
  - Store a card from reading without its passage.
  - Make "View source" open the top of the article.
  - Let you highlight in the web-view fallback, since its text can't be anchored. Say so
    plainly instead.

## 4. Reading is a quiet room

While you read, Atlas gets out of the way. The only colour on the page is the colour of what
you chose to mark.

- **Do:**
  - Hide the chrome as you scroll and bring it back on scroll-up or a tap.
  - Keep the measure readable (about 60–72 characters).
  - Let you pick the font, size, spacing and theme, and remember your choice everywhere.
  - Keep the hovering bottom bar out of the Reader entirely.
  - Use a soft dark (`#121212`) rather than true black. It avoids OLED smearing on long
    reads.
- **Don't:**
  - Show badges, due counts, streaks or prompts while you read. The single exception is the
    end-of-article block.
  - Mark a source Done automatically.
  - Interrupt reading with suggestions.

## 5. Remember with less

Spaced repetition should feel light. Atlas schedules the reviews and you answer honestly; it
never makes you feel behind.

- **Do:**
  - Use FSRS with four grades.
  - Run one daily queue across all topics, with a single-topic review one tap away.
  - Keep sessions short and resumable.
  - Use the language of rest: "Streak paused" and "Charted for today."
  - Make a card from AI suggestions only after you approve it.
  - Show progress as ground covered: cumulative growth, a streak with a grace day, and a
    weekly recap that only says what went well.
  - Celebrate milestones once, quietly, on Session done.
- **Don't:**
  - Expose algorithm parameters.
  - Show red due counts.
  - Add a card automatically.
  - Shame a backlog. A large queue shows a "Review 50" option, not a warning.
  - Use XP, badges, levels or comparisons, or call a streak "lost" or "broken".

## 6. One family, two native homes

Atlas inherits Northstar's rules unchanged:

- Calm over busy: black space is a feature.
- Fast and precise: optimistic, offline-first and interruptible.
- Undo, don't ask: act at once, show an Undo snackbar for 6 s, keep deleted items in Trash
  for 30 days.
- Shared tokens, platform-native behaviour.

| Platform | How Atlas behaves |
|---|---|
| **Android** | Touch-first, with the rounded hovering bottom bar, bottom sheets, predictive back and haptics on every state change. |
| **Mac** | Sidebar and panes, Cmd+K, a shortcut for every action, and keyboard-driven review. |
| **Never** | Hover-only features on Android, or swipe-only actions on Mac. |
