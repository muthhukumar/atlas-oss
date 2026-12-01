# Atlas

A single-user learning app built around one loop: **capture → read → understand → remember**.
Save links, read them offline, highlight and annotate, turn notes into cards, and review them on a
spaced schedule.

> [!IMPORTANT]
> **This is a self-hosted template, not a hosted service.**
>
> I built Atlas for my own use and publish the source so you can run your own copy.
>
> - There is **no public instance**, no sign-up, and no account you can use.
> - I **do not provide** Firebase credentials, API keys, or access to my project or server.
> - I **do not publish an APK** for general use. You build the app yourself.
> - It is provided **as-is**: no uptime, support, or update guarantee.
>
> To use Atlas you need **a Firebase project you own** and, for article extraction, **a companion
> server on your LAN**. The steps below walk you through both.

**Status:** personal project. Android only (a macOS client is planned, not included). Firebase Auth
+ Firestore, plus an optional LAN extraction server.

## What's inside

- **Capture** — Android share sheet or paste; links are queued for extraction and stored on the
  phone as an offline library
- **Reader** — WebView with own `reader.js`: quote-anchored highlights, selection pill, position
  memory, adjustable type, four reader fonts
- **Notes and cards** — Markdown notes with preview, a card editor, "Make card" and "Explain it
  back"
- **Review** — FSRS-6 scheduling, graded sessions with intervals, undo and "View source"
- **Organise** — Today, Topics, Inbox, Search, Trash, Offline library
- **Insights** — recap, streak, growth, retention, forecast, reading stats, topic map
- **AI, manually** — "Suggest cards" and "Summarize" copy a prompt; you paste the answer back and
  approve it. No API key is built in.
- **Fallback reading** — a web view with a Dark Reader port and ad/tracker blocking when a page
  cannot be extracted

## Architecture

```
Android app ──► your Firebase project
     │            ├─ Authentication (email + password)
     │            └─ Cloud Firestore (offline cache enabled)
     │
     └── LAN ──► extraction server (reference: Kiln's Go server, mDNS `_kiln._tcp`)
```

**Important:** Atlas does not extract article text itself. It sends a URL to a companion server on
the same Wi-Fi network and stores what comes back. The reference server is the one in the
[Kiln](../kiln) repo (`server/`, Go). Without it:

- links can still be captured and opened in the web view,
- but they stay `Pending`, never get an offline copy, and never enter the offline library.

If you only want the Firebase half, the app is still usable as a read-later list, but the core
offline-reading loop needs that server.

## Requirements

| | Required | Notes |
|---|---|---|
| JDK | 17 | Bundled with Android Studio |
| Android Studio | Latest stable | Or the command-line SDK |
| Android device | 10+ (`minSdk` 29) | `targetSdk` 36 |
| Firebase project | Yes | Auth + Firestore |
| Firebase CLI | Optional | To deploy rules |
| Extraction server | For offline reading | Kiln's Go server, reachable on the LAN |

Firebase's free Spark plan is enough for one person. See
[Firebase pricing](https://firebase.google.com/pricing) for current quotas.

## Build and install

```bash
git clone https://github.com/muthhukumar/atlas-oss.git
cd atlas-oss

# Recommended: change android/app/build.gradle.kts
#   applicationId = "com.muthukumar.atlas"
# to something you own, and register that ID in Firebase.

cd android
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Release build, signed with **your** key — create a git-ignored `keystore.properties` in `android/`:

```properties
storeFile=your-release.keystore
storePassword=…
keyAlias=…
keyPassword=…
```

then `cd android && ./gradlew assembleRelease`.

## Connect your own Firebase project

1. Create a project at <https://console.firebase.google.com>.
2. **Add an Android app** using your `applicationId`.
3. Add the SHA-1 and SHA-256 of your debug and release keystores (`cd android && ./gradlew signingReport`).
4. Download `google-services.json` to `android/app/google-services.json`. It is git-ignored.
5. Enable **Authentication → Email/Password**.
6. Create **Firestore** in production mode. The region cannot be changed later.
7. Deploy `firebase/firestore.rules` — paste it into the console, or add a minimal `firebase.json`
   and run `firebase deploy --only firestore:rules`.
8. Build again.

**Do not** reuse my project. Its rules only allow my account, and I do not publish its credentials.

## Set up the extraction server

The reference implementation is Kiln's Go server. On a machine on the same Wi-Fi:

```bash
cd kiln/server
./up.sh                     # starts the core service (see kiln/server/README.md)
./scripts/advertise-on-lan.sh   # announces `_kiln._tcp` over Bonjour
```

In Atlas: **Settings → Laptop server → Find on Wi-Fi**, or type `http://<lan-ip>:<port>`.
The server must accept Atlas requests; see Kiln's `EXTRA_FIREBASE_PROJECT_IDS` note in its README.

If you build your own extraction service, keep the same small HTTP contract that
`atlas/android/.../ExtractClient.kt` expects. Bonjour discovery is optional; a manually entered
address works.

## Configuration

| Setting | Where | Default | Notes |
|---|---|---|---|
| `applicationId` | `android/app/build.gradle.kts` | `com.muthukumar.atlas` | Change it; must match your Firebase Android app |
| Firebase config | `android/app/google-services.json` | none | Yours, git-ignored |
| Firestore rules | `firebase/firestore.rules` | single-user | Review before sharing the project |
| Extraction server | In-app Settings | none | LAN only; no auth |
| Reader font | In-app first run | Literata | Four bundled fonts |

## Data ownership

- **You own your data.** Sources, highlights, notes and cards live in your Firestore project, with
  an offline cache on the phone.
- Article text and images are stored on the phone, not in Cloud Storage.
- I cannot see or recover anything. There is no server of mine in the path.
- The extraction server is unauthenticated and LAN-only. Do not expose it to the internet.
- If you let other people use your Firebase project, their data is your responsibility.

## Troubleshooting

| Symptom | Cause | Fix |
|---|---|---|
| Links stay `Pending` | No extraction server reachable | Start the server; Settings → Laptop server → Find on Wi-Fi |
| `File google-services.json is missing` | Firebase not configured | Add `android/app/google-services.json` |
| `No matching client found for package name` | `applicationId` ≠ Firebase app | Re-register or fix the ID |
| `PERMISSION_DENIED` in Firestore | Rules not deployed | Deploy `firebase/firestore.rules` |
| Sign-in works in debug, not release | Release SHA missing | Add the release SHA-1/SHA-256 |
| Reader is blank | Page blocked extraction and web view | Open the original URL in a browser |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | Same app ID, different key | Uninstall or change `applicationId` |

## License

MIT. See [LICENSE](LICENSE). Bundled third-party assets and their licenses are listed in
[NOTICE](NOTICE).

The license covers the code. If you publish your own build, please use a different app name and
icon so users do not confuse it with mine.

## Security

Please **do not open public issues for vulnerabilities**. Report them privately with GitHub's
[private vulnerability reporting](../../security/advisories/new). I do not run a public instance,
so reports should be about the code itself.

Your real security boundary is your Firestore rules, not the Firebase config. The config is
embedded in every APK and is not a secret; lock the rules to your UID.

## Contributing

This is a personal project published as a template. **I am not accepting pull requests or feature
requests**, and issues are not monitored. Fork it and make it your own. That is what it is for.
