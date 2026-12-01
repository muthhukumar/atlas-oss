#!/usr/bin/env node
// Kiln → Atlas one-off import: links (with their topics) and cards (deep dives become notes).
// Runs as YOU in both projects (Firebase email sign-in), so each project's Firestore rules apply:
// it can read only your Kiln data and write only your Atlas data. No service-account keys.
//
//   node tools/kiln-import/import.mjs login    # sign in to Kiln and Atlas (passwords are typed hidden)
//   node tools/kiln-import/import.mjs plan     # dry run: what would be imported
//   node tools/kiln-import/import.mjs run      # import (safe to re-run: existing ids are skipped)
//   node tools/kiln-import/import.mjs logout   # delete the saved session
import { readFileSync, writeFileSync, mkdirSync, rmSync, existsSync, chmodSync } from "node:fs";
import { homedir } from "node:os";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const here = dirname(fileURLToPath(import.meta.url));
const SESSION = join(homedir(), ".config", "atlas-import", "session.json");
const projects = {
  kiln: { gs: join(homedir(), "workspace/kiln/android/app/google-services.json") },
  atlas: { gs: join(here, "../../google-services.json") },
};
for (const p of Object.values(projects)) {
  const g = JSON.parse(readFileSync(p.gs, "utf8"));
  p.id = g.project_info.project_id;
  p.key = g.client[0].api_key[0].current_key; // a Firebase web API key: an identifier, not a secret
  p.pkg = g.client[0].client_info.android_client_info.package_name;
}

// ---------------------------------------------------------------- auth
function ask(q, hidden = false) {
  return new Promise((resolve) => {
    const stdin = process.stdin;
    process.stdout.write(q);
    if (!hidden || !stdin.isTTY) {
      let buf = "";
      const on = (c) => { buf += c; if (buf.includes("\n")) { stdin.off("data", on); stdin.pause(); resolve(buf.split("\n")[0].trim()); } };
      stdin.setEncoding("utf8"); stdin.resume(); stdin.on("data", on);
      return;
    }
    let s = "";
    stdin.setRawMode(true); stdin.setEncoding("utf8"); stdin.resume();
    const on = (ch) => {
      if (ch === "\r" || ch === "\n") { stdin.setRawMode(false); stdin.off("data", on); stdin.pause(); process.stdout.write("\n"); resolve(s); }
      else if (ch === "\u0003") process.exit(1);
      else if (ch === "\u007f") s = s.slice(0, -1);
      else s += ch;
    };
    stdin.on("data", on);
  });
}

async function signIn(p, email, password) {
  const r = await fetch(`https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=${p.key}`, {
    method: "POST", headers: { "content-type": "application/json", "x-android-package": p.pkg },
    body: JSON.stringify({ email, password, returnSecureToken: true }),
  });
  const j = await r.json();
  if (!r.ok) throw new Error(`${p.id} sign-in failed: ${j.error?.message || r.status}`);
  return { uid: j.localId, idToken: j.idToken, refreshToken: j.refreshToken, exp: Date.now() + (+j.expiresIn - 60) * 1000 };
}

async function fresh(name, s) {
  const a = s[name];
  if (Date.now() < a.exp) return a;
  const p = projects[name];
  const r = await fetch(`https://securetoken.googleapis.com/v1/token?key=${p.key}`, {
    method: "POST", headers: { "content-type": "application/x-www-form-urlencoded", "x-android-package": p.pkg },
    body: new URLSearchParams({ grant_type: "refresh_token", refresh_token: a.refreshToken }),
  });
  const j = await r.json();
  if (!r.ok) throw new Error(`${p.id} token refresh failed: ${j.error?.message || r.status}. Run login again.`);
  Object.assign(a, { idToken: j.id_token, refreshToken: j.refresh_token, exp: Date.now() + (+j.expires_in - 60) * 1000 });
  save(s);
  return a;
}

function save(s) {
  mkdirSync(dirname(SESSION), { recursive: true });
  writeFileSync(SESSION, JSON.stringify(s), { mode: 0o600 });
  chmodSync(SESSION, 0o600);
}
function load() {
  if (!existsSync(SESSION)) throw new Error("Not signed in. Run: node tools/kiln-import/import.mjs login");
  return JSON.parse(readFileSync(SESSION, "utf8"));
}

// ---------------------------------------------------------------- Firestore REST
const base = (p) => `https://firestore.googleapis.com/v1/projects/${p.id}/databases/(default)/documents`;

function decode(v) {
  if (v == null) return null;
  if ("stringValue" in v) return v.stringValue;
  if ("integerValue" in v) return Number(v.integerValue);
  if ("doubleValue" in v) return v.doubleValue;
  if ("booleanValue" in v) return v.booleanValue;
  if ("arrayValue" in v) return (v.arrayValue.values || []).map(decode);
  if ("mapValue" in v) return fields(v.mapValue.fields || {});
  return null;
}
const fields = (f) => Object.fromEntries(Object.entries(f).map(([k, v]) => [k, decode(v)]));

const DOUBLES = new Set(["progress", "stability", "difficulty"]);
function encode(v, k = "") {
  if (v === null || v === undefined) return { nullValue: null };
  if (typeof v === "boolean") return { booleanValue: v };
  if (typeof v === "number") return DOUBLES.has(k) || !Number.isInteger(v) ? { doubleValue: v } : { integerValue: String(v) };
  if (typeof v === "string") return { stringValue: v };
  if (Array.isArray(v)) return { arrayValue: { values: v.map((x) => encode(x)) } };
  return { mapValue: { fields: Object.fromEntries(Object.entries(v).map(([kk, x]) => [kk, encode(x, kk)])) } };
}

async function list(name, s, collection) {
  const a = await fresh(name, s);
  const out = [];
  let page = "";
  do {
    const r = await fetch(`${base(projects[name])}/users/${a.uid}/${collection}?pageSize=300${page ? `&pageToken=${page}` : ""}`,
      { headers: { authorization: `Bearer ${a.idToken}` } });
    const j = await r.json();
    if (!r.ok) throw new Error(`${name} read ${collection}: ${j.error?.message || r.status}`);
    for (const d of j.documents || []) out.push({ id: d.name.split("/").pop(), ...fields(d.fields || {}) });
    page = j.nextPageToken || "";
  } while (page);
  return out;
}

/** Kiln's synced docs keep their data under "d"; returns live ones as {id, ...d}. */
async function kiln(s, collection) {
  return (await list("kiln", s, collection))
    .filter((x) => !x.deleted && x.d && !x.d.deleted)
    .map((x) => ({ ...x.d, id: x.id, updatedAt: x.updatedAt || x.d.createdAt || 0 }));
}

async function commit(s, writes) {
  for (let i = 0; i < writes.length; i += 400) {
    const a = await fresh("atlas", s);
    const r = await fetch(`${base(projects.atlas)}:commit`, {
      method: "POST", headers: { authorization: `Bearer ${a.idToken}`, "content-type": "application/json" },
      body: JSON.stringify({
        writes: writes.slice(i, i + 400).map(([col, id, data]) => ({
          update: { name: `projects/${projects.atlas.id}/databases/(default)/documents/users/${a.uid}/${col}/${id}`, fields: encode(data).mapValue.fields },
          currentDocument: { exists: false }, // never overwrite anything already in Atlas
        })),
      }),
    });
    const j = await r.json();
    if (!r.ok) throw new Error(`Atlas write: ${j.error?.message || r.status}`);
    process.stdout.write(`  wrote ${Math.min(i + 400, writes.length)}/${writes.length}\n`);
  }
}

// ---------------------------------------------------------------- Atlas's URL normaliser (Links.normalize, ported)
const DROP = new Set(["fbclid", "gclid", "mc_cid", "mc_eid", "ref", "ref_src", "igshid", "si", "amp", "outputtype"]);
function normalize(url) {
  let u;
  try { u = new URL(url.trim()); } catch { return url.trim().toLowerCase(); }
  let host = u.hostname.toLowerCase();
  for (const p of ["www.", "m.", "amp."]) if (host.startsWith(p) && host.split(".").length - 1 >= 2) host = host.slice(p.length);
  let path = u.pathname;
  for (const s of ["/amp/", "/amp", ".amp"]) if (path.endsWith(s)) path = path.slice(0, -s.length);
  path = path.replace(/\/+$/, "");
  const q = u.search.replace(/^\?/, "").split("&").filter((x) => x.trim())
    .filter((p) => { const k = p.split("=")[0].toLowerCase(); return !k.startsWith("utm_") && !DROP.has(k); }).sort();
  const port = u.port && u.port !== "80" && u.port !== "443" ? `:${u.port}` : "";
  return host + port + path + (q.length ? "?" + q.join("&") : "");
}
const site = (url) => { try { return new URL(url).hostname.toLowerCase().replace(/^www\./, ""); } catch { return ""; } };
const slug = (s) => s.toLowerCase().normalize("NFKD").replace(/[^a-z0-9]+/g, "-").replace(/^-|-$/g, "").slice(0, 60) || "x";
const cap = (s) => s.charAt(0).toUpperCase() + s.slice(1);

// ---------------------------------------------------------------- the mapping
async function build(s) {
  const [kSources, kDecks, kCards, kReviews] = await Promise.all(["sources", "decks", "cards", "reviews"].map((c) => kiln(s, c)));
  const [aTopics, aSources, aCards, aNotes] = await Promise.all(["topics", "sources", "cards", "notes"].map((c) => list("atlas", s, c)));
  const now = Date.now();
  const writes = [];
  const taken = new Set([...aTopics, ...aSources, ...aCards, ...aNotes].map((x) => x.id));
  const put = (col, id, data) => { if (!taken.has(id)) { taken.add(id); writes.push([col, id, data]); } };

  // Topics: matched by name (any case) against Atlas's live topics, created otherwise.
  const topicByName = new Map(aTopics.filter((t) => t.deletedAt == null).map((t) => [t.name.trim().toLowerCase(), t.id]));
  const newTopics = [];
  const topic = (name, at) => {
    const n = (name || "").trim();
    if (!n) return null;
    const key = n.toLowerCase();
    if (topicByName.has(key)) return topicByName.get(key);
    const id = `kiln-t-${slug(n)}`;
    topicByName.set(key, id);
    const t = at || now;
    put("topics", id, { name: n === key ? cap(n) : n, createdAt: t, updatedAt: now, usedAt: t, deletedAt: null });
    newTopics.push(n);
    return id;
  };
  // Deck titles first, so a deck's casing ("Rust") wins over a lowercase link tag ("rust").
  const deckTopic = new Map(kDecks.map((d) => [d.id, topic(d.title, d.createdAt)]));

  // Links.
  const byNorm = new Map(aSources.map((x) => [x.normUrl, x])); // includes Trash: a trashed copy isn't re-added
  let dupLinks = 0, skipped = 0, links = 0, takeaways = 0;
  for (const k of kSources.sort((a, b) => (a.createdAt || 0) - (b.createdAt || 0))) {
    const url = k.url || "";
    if (!/^https?:\/\//i.test(url) || k.folder) { skipped++; continue; }
    const norm = normalize(url);
    if (byNorm.has(norm)) { dupLinks++; continue; }
    const finished = (k.finishedAt || 0) > 0;
    const status = finished || k.archived ? "done" : (k.progress || 0) > 0 ? "reading" : "unread";
    const created = k.createdAt || now;
    const src = {
      url, normUrl: norm, title: k.title && k.title !== url ? k.title : "", site: site(url), author: "", imageUrl: "", excerpt: "",
      words: 0, minutes: 0, topicId: topic((k.topics || [])[0], created), status, contentState: "pending", contentVersion: 0,
      contentNote: "", attempts: 0, nextRetryAt: 0, progress: status === "done" ? 1 : Math.min(1, k.progress || 0), position: "",
      summary: k.summary || "", summaryCollapsed: false, explainAsked: false, pendingSuggestions: "", createdAt: created,
      updatedAt: now, openedAt: (k.progress || 0) > 0 || finished ? (k.updatedAt || created) : 0,
      doneAt: status === "done" ? (k.finishedAt || k.updatedAt || created) : 0, deletedAt: null,
    };
    const id = `kiln-${k.id}`;
    byNorm.set(norm, { id, ...src });
    put("sources", id, src);
    links++;
    if ((k.takeaway || "").trim()) {
      put("notes", `kiln-tk-${k.id}`, {
        topicId: src.topicId, sourceId: id, highlightId: null, title: "Takeaway", body: k.takeaway.trim(), quote: "",
        pinned: false, createdAt: k.finishedAt || created, updatedAt: now, deletedAt: null,
      });
      takeaways++;
    }
  }

  // Cards. Kiln scheduled with SM-2; reviewed cards carry over as FSRS Review cards with
  // stability ≈ the SM-2 interval and difficulty from ease, keeping their due dates.
  const reviews = new Map(kReviews.map((r) => [r.id, r]));
  const decks = new Map(kDecks.map((d) => [d.id, d]));
  let cards = 0, reviewed = 0, deep = 0;
  for (const c of kCards) {
    if (!(c.question || "").trim()) { skipped++; continue; }
    const deck = decks.get(c.deckId);
    const srcUrl = c.source?.url || deck?.source?.url || "";
    const sourceId = srcUrl ? byNorm.get(normalize(srcUrl))?.id || null : null;
    const topicId = deckTopic.get(c.deckId) || topic((c.tags || [])[0], c.createdAt) || null;
    const back = [c.answer || "", (c.explanation || "").trim(), c.timestamp ? `At ${c.timestamp}` : ""].filter(Boolean).join("\n\n");
    const r = reviews.get(`card:${c.id}`);
    let fsrs = { state: "new", step: 0, stability: 0, difficulty: 0, due: 0, lastReview: 0, reps: 0, lapses: 0, scheduledDays: 0, learned: false, matured: false };
    if (r && (r.reps || 0) > 0) {
      const days = Math.max(r.intervalDays || 0, 0);
      const ease = r.ease || 2.5;
      const learning = days < 1;
      fsrs = {
        state: learning ? "learning" : "review", step: 0, stability: Math.max(days, 0.5),
        difficulty: Math.min(10, Math.max(1, 5 + (2.5 - ease) * 5)), due: r.dueAt || now, lastReview: r.lastReviewedAt || 0,
        reps: r.reps || 0, lapses: r.lapses || 0, scheduledDays: Math.round(days), learned: !learning, matured: days >= 21,
      };
      reviewed++;
    }
    const created = c.createdAt || now;
    put("cards", `kiln-${c.id}`, {
      front: c.question.trim(), back, topicId, sourceId, highlightId: null, quote: "", fsrs,
      createdAt: created, updatedAt: now, deletedAt: null,
    });
    cards++;
    if ((c.deepDive || "").trim()) {
      put("notes", `kiln-dd-${c.id}`, {
        topicId, sourceId, highlightId: null, title: c.question.trim().slice(0, 200), body: c.deepDive.trim(), quote: "",
        pinned: false, createdAt: created, updatedAt: now, deletedAt: null,
      });
      deep++;
    }
  }
  return {
    writes,
    report: {
      kiln: { links: kSources.length, decks: kDecks.length, cards: kCards.length, reviews: kReviews.length },
      import: { links, takeawayNotes: takeaways, cards, reviewedCards: reviewed, deepDiveNotes: deep, newTopics: newTopics.length },
      skip: { linksAlreadyInAtlas: dupLinks, notWebLinksOrEmpty: skipped, alreadyImported: 0 },
      newTopics,
    },
  };
}

// ---------------------------------------------------------------- commands
const cmd = process.argv[2];
try {
  if (cmd === "login") {
    const email = await ask("Email (Kiln): ");
    const kp = await ask("Kiln password (hidden): ", true);
    const ae = (await ask(`Atlas email [${email}]: `)) || email;
    const ap = (await ask("Atlas password (hidden, Enter = same as Kiln): ", true)) || kp;
    const s = { kiln: await signIn(projects.kiln, email, kp), atlas: await signIn(projects.atlas, ae, ap) };
    save(s);
    console.log(`Signed in to both. Session saved to ${SESSION} (only you can read it). Passwords were not saved.`);
  } else if (cmd === "plan" || cmd === "run") {
    const s = load();
    const { writes, report } = await build(s);
    console.log(JSON.stringify(report, null, 2));
    if (cmd === "run") {
      if (!writes.length) console.log("Nothing new to import.");
      else { console.log(`Writing ${writes.length} documents to Atlas…`); await commit(s, writes); console.log("Done."); }
    } else console.log(`\nDry run: ${writes.length} documents would be written. Run with "run" to import.`);
  } else if (cmd === "logout") {
    rmSync(SESSION, { force: true });
    console.log("Session deleted.");
  } else {
    console.log("usage: import.mjs login | plan | run | logout");
  }
  process.exit(0);
} catch (e) {
  console.error(e.message);
  process.exit(1);
}
