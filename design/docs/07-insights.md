# Atlas — Learning Insights

Screens: L1–L6, plus a Monday line on Today (T5). Insights shows **progress across the loop**
(Capture → Read → Understand → Remember), not activity totals. It should leave you feeling
that ground is being covered.

## Where it lives

- **Not a fifth tab.** The tab budget is 4 (principle 1), and Insights is something you visit
  now and then, not daily.
- **Entry points:**
  - The chart button in the Review hub's top bar.
  - The streak row in the Review hub.
  - The weekly recap line on Today on Mondays.
  - On Mac: sidebar → Insights, `⌘5`.
- **Not shown while reading** (principle 4).

## Layout, top to bottom

The order follows the loop's payoff, so the warmest thing comes first.

1. **This week:** the weekly recap, in one or two sentences.
2. **Streak:** the current run, the last 5 weeks as dots, and the longest run.
3. **Knowledge growth:** cards learned and cards matured, cumulative, over 12 weeks.
4. **Retention:** a 30-day trend line.
5. **Next 7 days:** the review forecast.
6. **Reading:** sources finished per week over 8 weeks, and time spent reading.
7. **Topic map:** each topic as a region, charted by mastery.

The page is one calm scroll. There are no tabs, date pickers or filters; each section has a
fixed, sensible window.

## Definitions

A day runs from 04:00 to 04:00 local time, so a late-night session counts for the day you're
still in.

| Measure | Definition | Notes |
|---|---|---|
| **Streak** | Consecutive days that **count**. A day counts if you did at least one review, **or** nothing was due that day. | You can't lose a run because you had no cards. |
| **Grace day** | One missed day in any rolling 7 is bridged automatically, and the run continues. | It's drawn as a ring, not a filled dot, and labelled "grace day". |
| **Run ends** | Only after a second missed day within 7 days. The display then reads "New run · day 1" with "Longest: 41 days" kept beside it. | The words "lost", "broken" and "missed" never appear. |
| **Learned** | Cards that have passed their first review: they left the learning steps at least once. | Cumulative and counted from history, so it never decreases. A deleted card stays counted, because you did learn it. |
| **Matured** | Cards that have **ever** reached an interval of 21 days or more. | Cumulative, and it never decreases. A lapse later doesn't take back ground you covered. |
| **Retention** | Of the reviews of cards in the review state (not new or learning), the share graded Hard, Good or Easy. It's plotted as a 7-day rolling line over the last 30 days. | Shown once there are ≥ 30 such reviews; before that, a placeholder. |
| **Forecast** | Review cards due on each of the next 7 days, today first. | New cards aren't included; the caption says "plus up to 10 new a day". |
| **Sources finished** | Sources marked Done, per week (Monday–Sunday), over 8 weeks. | Done is never automatic, so this counts real finishes. |
| **Time reading** | Time in the Reader while the screen is on and you've scrolled or touched it in the last 2 minutes. | Idle time doesn't count. It's shown as a total for the last 4 weeks, not as a chart. |
| **Topic mastery** | Mature cards now ÷ all cards in the topic. This is the same "charted" number used everywhere else. | It is current state, so it can dip. It's the one measure that does, and it never shows the dip as a delta. |

**Why retention isn't a score:** FSRS schedules for about 90% recall. Higher isn't better; it
means intervals could have been longer. The chart's caption says exactly that ("Atlas aims for
about 90%. Higher just means reviews could be further apart."). The chart has no target line,
no grade and no colour change.

## Weekly recap

- Weeks run Monday–Sunday. The recap for the week just ended appears at 04:00 on Monday.
- It's built locally from templates, with no AI.
- Atlas picks **at most two facts**, in this priority order:
  1. Sources finished and cards learned, naming the topic with the most new cards.
  2. A topic that crossed a 10% charted step ("Rust is now 30% charted").
  3. A streak milestone reached that week.
  4. Time read, if nothing above applies.
- **Never mentioned:** misses, drops, overdue cards, or any comparison with earlier weeks or
  with anyone else.
- **Quiet week:** "A quiet week. Your 412 cards are here whenever you are."
- **Example:** "You finished 3 sources and learned 24 new cards in Rust this week."
- **On Today:** on Monday only, as one line under the header ("Last week: 3 sources finished ·
  24 cards learned ›"). It goes away after you open it or when Monday ends. It's never a card
  or a banner.

## Small celebrations

- **Streak milestones:** 7, 30, 100, 200 and 365 days, then every 100.
- **Where:** they appear **once**, on the Session done screen (L5), never as a modal or a
  notification.
  - The Survey A mark's contour draws up the A over 500 ms (gentle spring).
  - The day count rolls up digit by digit (snappy).
  - One `Confirm` fires as the contour lands.
  - The line reads "30 days in a row." with no exclamation mark.
- **Topic charting:** when a topic crosses a 10% step during a session, its meter on Session
  done gets a 1.2 s highlight pulse, using the same easing as Back to the passage. There's no
  extra haptic.
- **Not kept:** milestones aren't collected, listed or shown as badges. There's no XP, level,
  trophy shelf or share button.
- **Opening Insights:** the charts draw in once per day you open it. Lines trace left to right
  over 400 ms, and bars rise with a 30 ms stagger (snappy). On later visits they appear
  instantly. There are no haptics while scrolling.

## Charts (visual rules)

- **Monochrome**, matching Geist with no accent. The primary series is `text`, the secondary
  series is `text-tertiary`, and gridlines are `line` at 1 px. Status colours are never used.
- **Two series** (learned and matured) get a legend row plus direct labels at the line ends,
  so identity never depends on colour alone. Matured is the filled area, because it's the
  deeper kind of progress.
- **Values:** only the latest value is labelled on lines. The 7-day forecast labels every bar,
  because it exists for planning.
- **Touch:** tap or drag on a line shows a crosshair with the value (`SegmentTick` when it
  snaps to each point), and tap a bar to show its value. Each chart has a "Show as table"
  link for TalkBack users.
- **Mastery fill:** the topic map shows mastery as **contour lines filling a region from the
  bottom**. It's the same metaphor as the charted meter and the widget's rising contour. A
  topic with no cards is a dashed outline marked "Uncharted".

## Topic map

- **Regions:** each topic is a region, and its area is proportional to its card count. The
  regions are packed as a squarified treemap with 10 dp rounded corners and 4 dp gaps, so
  they read as land, not as a spreadsheet.
- **Inside each region:** the name, the charted % and the card count. Regions too small for
  that show the name only, with the full row in the list below.
- **Fill:** horizontal contour lines every 6 dp fill the lower *mastery %* of the region.
- **Interaction:** tapping a region opens the topic (P3).
- **List:** below the map, a plain list of topics with their meters. It's the accessible
  equivalent and is sorted the same way.
- **Why a treemap and not a literal map:** the brand's avoid list rules out parchment and
  literal geography. Regions sized by what they hold say "territory" without pretending to
  be a place.

## Data

- Every grade appends to `reviewLog/{id}` (cardId, topicId, at, grade, state before, interval
  after). The log is local-first and syncs like everything else.
- Daily aggregates live in `stats/{yyyy-mm-dd}`: reviews, the count correct, newly learned,
  newly matured, reading seconds, sources done, and whether the day counted. They're updated
  in the same write as the grade, so Insights reads at most about 90 small documents and
  never scans the log.
- Everything works offline.

## Out of scope (unchanged from the brief)

XP, badges, levels, leaderboards, comparisons, red counters, "you're falling behind" language,
goal setting, and configurable windows.
