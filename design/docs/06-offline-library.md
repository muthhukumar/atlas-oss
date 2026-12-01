# Atlas — Offline library and the web view

Screens: O1–O3, R8, R13. This doc changes Flow 1 (see `05-flows.md`, step 3).

## The rule

**Every saved source gets its clean copy fetched and stored on the phone.** This happens when
the source is saved, not when you open it, and it applies to every source you already have.
Once a copy is stored, reading it never needs the network or the laptop.

This makes principle 2 ("Save first, sort later") apply to the content as well as the link.

## Where the content lives

A clean copy is written to **two places**:

| Store | What | Why |
|---|---|---|
| **On-device content store**: a Room table (`content`: sourceId, version, html, words, extractedAt) plus an images folder in app storage (`files/content/{sourceId}/`) | Clean HTML and every article image (re-encoded to WebP, at most 1600 px on the long edge) | This is the copy the Reader opens. Atlas manages it, so nothing evicts it. |
| **Firestore**: `sources/{id}/content/{n}` chunks, each ≤ 900 KB of gzipped text in a Blob field | The clean text only, no images | Other devices (the Mac, a reinstall, a new phone) get the text without the laptop. |

**Why not rely on Firestore's offline cache:** that cache is a size-capped LRU (100 MB by
default) and is garbage-collected. A document you haven't queried lately can disappear from
it. So it can't promise that a source is readable offline. The content store can.

**Why images stay local:** Firestore isn't built for binaries, and adding Cloud Storage would
add a third service. A device without the images re-downloads them from the original URLs the
next time it's online. Until then, the text reads fine and each image shows a quiet placeholder.

## Pipeline (per source)

```
saved ─► ExtractWorker (laptop) ─ok─► write Firestore chunks + local store ─► images ─► "On this phone"
   │            │ unreachable                                          (WorkManager, retried)
   │            └─► pending (retry: app open · network change · every 15 min)
   └─ another device extracted it already ─► ContentSyncWorker pulls chunks ─► local store ─► images
```

- Every step is a WorkManager job that requires a network. Each job is unique per source, so a
  source can't be fetched twice at once.
- The local write is one transaction: the HTML and the `content` row commit together. Images
  follow; a missing image never blocks reading.
- A source's `contentState` is one of `pending`, `extracting`, `ready` or `failed`. Each
  device separately tracks `onDevice` (yes, text only, or no).

## Existing sources (the backfill)

The first launch after this ships, and every launch after that, runs a cheap check: **any
source without a local copy is queued.** That includes sources saved before this change,
sources from another device, and anything imported later (an Anki or Kiln import goes through
the same path).

- **Order:** Continue reading first, then the rest by most recently saved.
- **Batches:** 10 sources at a time. The battery must not be low.
- **Text** downloads on any network.
- **Images:** a backfill downloads old sources' images on unmetered networks only, so it
  doesn't silently use a lot of mobile data. **New saves download their images right away on
  any network**, because you probably want to read those soon.
- **Source of the text:**
  - Firestore already has the content → it's pulled from there (no laptop needed).
  - Never extracted → it goes to the laptop.
  - Previously failed → it's tried again once as part of the backfill.
- **Progress** is shown in one place, Settings → Offline library (O1), and as one quiet line
  on Today while the backfill runs (O3). The line uses the neutral dot and disappears when the
  backfill finishes. There's no notification and no completion banner.

## Failed extractions (change from stage 2)

Failed sources used to never retry on their own. Because the rule is now *every* link, failed
sources are **retried automatically 3 times: after 1 day, 3 days and 7 days.** The laptop's
extractor can improve, and a site can be down for a day. After that, `Try again` in the source
menu is still always available. The failed state still never uses `danger` colour.

## Storage

- Atlas never deletes a stored copy because of storage pressure, and there's no "keep the last
  N" setting. A few thousand articles is a few hundred MB of text, plus images.
- If the phone has less than 500 MB free, image downloads pause and O1 says so in one line.
  Text keeps downloading, because it's small.
- A deleted source's content is removed when it leaves Trash (after 30 days), not before, so
  Restore brings it back intact.
- `Fetch clean copy again` (source menu) replaces both copies with a new version and
  re-anchors highlights by quote plus context, as specified in the reader doc.

## What the UI shows

- **Nothing on a source row when its copy is on the phone.** That's the normal case and gets no
  badge.
- A source without a local copy shows one of three quiet status chips:
  - `Waiting for laptop`: still pending.
  - `Downloading`: queued or in progress.
  - `Original only`: failed.
- C2 says "Saved · on this phone for offline reading".
- R10 ("This page isn't on your phone yet") now appears only for a source that is genuinely
  pending or failed while you're offline.

## Web view: dark and light

The web view is used for pending and failed sources, and for `Open original`.

- **Default:** it follows the app theme. Dark uses Android's algorithmic darkening
  (`WebSettingsCompat.setAlgorithmicDarkeningAllowed`, available from API 33, with
  `FORCE_DARK` as the fallback on 29–32) and reports `prefers-color-scheme: dark`. A site with
  its own dark styles therefore uses them, and other sites get darkened. Light leaves the page
  as it is.
- **Toggle:** a sun/moon button in the web view top bar switches this page between dark and
  light. The change cross-fades over 200 ms, using a snapshot over the reload so you don't see
  a white flash. It gives `SegmentTick`.
- **Memory:** the choice is remembered **per site (domain)**. Some sites break when they're
  force-darkened, and you only want to fix that once.
- **Toolbar budget:** to keep the bar at 3 actions, `Open in browser` moves into the ⋯ menu.
  The bar becomes back · address · theme · ⋯.
- **Build note:** Kiln already ships a working dark/light web view. At build time, port its
  approach and reuse what fits; the user lifted the "don't read Kiln" rule for this piece.
