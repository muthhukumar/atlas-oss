"""Builds design/site/stage-2.html: Atlas IA, key flows and every Android screen.
Screens are drawn with Northstar's own tokens.css + bundle.css + android_screens.css (the shared design
system), switched to the Geist palette with no accent, plus Atlas's additions in atlas_screens.css."""
import os, re, sys, html as H
HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
NS = os.path.expanduser("~/workspace/northstar/design")
sys.path.insert(0, f"{NS}/tools")
from build_components import I, ic  # noqa: reuse Northstar's icon set + helper

TOK = open(f"{NS}/system/tokens.css").read()
BUN = re.sub(r'@import url\([^)]*\);', '', open(f"{NS}/system/components/bundle.css").read())
NSPAGE = open(f"{NS}/tools/android_screens.css").read()
ATLAS = open(f"{HERE}/atlas_screens.css").read()

I.update({
 "more": '<circle cx="12" cy="12" r="1"/><circle cx="12" cy="5" r="1"/><circle cx="12" cy="19" r="1"/>',
 "moreh": '<circle cx="5" cy="12" r="1"/><circle cx="12" cy="12" r="1"/><circle cx="19" cy="12" r="1"/>',
 "back": '<path d="m12 19-7-7 7-7M19 12H5"/>', "chev": '<path d="m9 18 6-6-6-6"/>', "chevd": '<path d="m6 9 6 6 6-6"/>',
 "library": '<path d="m16 6 4 14"/><path d="M12 6v14"/><path d="M8 8v12"/><path d="M4 4v16"/>',
 "cards": '<rect x="3" y="7" width="13" height="14" rx="2"/><path d="M8 3h11a2 2 0 0 1 2 2v12"/>',
 "link": '<path d="M10 13a5 5 0 0 0 7.54.54l3-3a5 5 0 0 0-7.07-7.07l-1.72 1.71"/><path d="M14 11a5 5 0 0 0-7.54-.54l-3 3a5 5 0 0 0 7.07 7.07l1.71-1.71"/>',
 "clip": '<rect width="8" height="4" x="8" y="2" rx="1"/><path d="M16 4h2a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2h2"/>',
 "copy": '<rect width="14" height="14" x="8" y="8" rx="2"/><path d="M4 16c-1.1 0-2-.9-2-2V4c0-1.1.9-2 2-2h10c1.1 0 2 .9 2 2"/>',
 "refresh": '<path d="M3 12a9 9 0 0 1 9-9 9.75 9.75 0 0 1 6.74 2.74L21 8"/><path d="M21 3v5h-5"/><path d="M21 12a9 9 0 0 1-9 9 9.75 9.75 0 0 1-6.74-2.74L3 16"/><path d="M8 16H3v5"/>',
 "globe": '<circle cx="12" cy="12" r="10"/><path d="M12 2a14.5 14.5 0 0 0 0 20 14.5 14.5 0 0 0 0-20M2 12h20"/>',
 "ext": '<path d="M15 3h6v6M10 14 21 3M18 13v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h6"/>',
 "pen": '<path d="M12 20h9"/><path d="M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4Z"/>',
 "hl": '<path d="m9 11-6 6v3h9l3-3"/><path d="m22 12-4.6 4.6a2 2 0 0 1-2.8 0l-5.2-5.2a2 2 0 0 1 0-2.8L14 4"/>',
 "msg": '<path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/><path d="M13 8H7M17 12H7"/>',
 "share": '<circle cx="18" cy="5" r="3"/><circle cx="6" cy="12" r="3"/><circle cx="18" cy="19" r="3"/><path d="m8.59 13.51 6.83 3.98M15.41 6.51l-6.82 3.98"/>',
 "book": '<path d="M2 3h6a4 4 0 0 1 4 4v14a3 3 0 0 0-3-3H2z"/><path d="M22 3h-6a4 4 0 0 0-4 4v14a3 3 0 0 1 3-3h7z"/>',
 "laptop": '<path d="M20 16V7a2 2 0 0 0-2-2H6a2 2 0 0 0-2 2v9m16 0H4m16 0 1.28 2.55a1 1 0 0 1-.9 1.45H3.62a1 1 0 0 1-.9-1.45L4 16"/>',
 "lock": '<rect width="18" height="11" x="3" y="11" rx="2"/><path d="M7 11V7a5 5 0 0 1 10 0v4"/>',
 "mail": '<rect width="20" height="16" x="2" y="4" rx="2"/><path d="m22 7-8.97 5.7a1.94 1.94 0 0 1-2.06 0L2 7"/>',
 "user": '<path d="M19 21v-2a4 4 0 0 0-4-4H9a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/>',
 "undo": '<path d="M3 7v6h6"/><path d="M21 17a9 9 0 0 0-9-9 9 9 0 0 0-6 2.3L3 13"/>',
 "eye": '<path d="M2 12s3-7 10-7 10 7 10 7-3 7-10 7-10-7-10-7Z"/><circle cx="12" cy="12" r="3"/>',
 "download": '<path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4M7 10l5 5 5-5M12 15V3"/>',
 "upload": '<path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4M17 8l-5-5-5 5M12 3v12"/>',
 "bell": '<path d="M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9"/><path d="M10.3 21a1.94 1.94 0 0 0 3.4 0"/>',
 "contrast": '<circle cx="12" cy="12" r="10"/><path d="M12 2a10 10 0 0 1 0 20Z" fill="currentColor"/>',
 "type": '<path d="M4 7V4h16v3M9 20h6M12 4v16"/>',
 "play": '<polygon points="6 3 20 12 6 21 6 3"/>',
 "file": '<path d="M15 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7Z"/><path d="M14 2v4a2 2 0 0 0 2 2h4"/>',
 "shield": '<path d="M20 13c0 5-3.5 7.5-7.66 8.95a1 1 0 0 1-.67-.01C7.5 20.5 4 18 4 13V6a1 1 0 0 1 1-1c2 0 4.5-1.2 6.24-2.72a1.17 1.17 0 0 1 1.52 0C14.51 3.81 17 5 19 5a1 1 0 0 1 1 1z"/>',
 "target": '<circle cx="12" cy="12" r="10"/><circle cx="12" cy="12" r="6"/><circle cx="12" cy="12" r="2"/>',
 "square": '<rect width="18" height="18" x="3" y="3" rx="2"/>',
 "chart": '<path d="M3 3v18h18"/><path d="M18 17V9"/><path d="M13 17V5"/><path d="M8 17v-3"/>',
 "folderin": '<path d="M2 9V5a2 2 0 0 1 2-2h3.9a2 2 0 0 1 1.69.9l.81 1.2a2 2 0 0 0 1.67.9H20a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H2"/><path d="m8 16 3-3-3-3M2 13h9"/>',
})
MARK = '<path d="M24 78 L50 22 L76 78" fill="none" stroke="currentColor" stroke-width="{sw}" stroke-linecap="round" stroke-linejoin="round"/><path d="M30 60 C40 55 46 64 56 59 S66 56 71 60" fill="none" stroke="currentColor" stroke-width="{sw}" stroke-linecap="round"/>'
def mark(cls="", sw=9, st=""): return f'<svg class="{cls}" style="{st}" viewBox="20 18 60 64" aria-hidden="true">{MARK.format(sw=sw)}</svg>'
NOTEG = '<svg viewBox="0 0 16 16" fill="none" stroke="var(--r-text2)" stroke-width="1.6"><path d="M3 3h10v7l-3 3H3z"/><path d="M10 13v-3h3"/></svg>'
CARDG = '<svg viewBox="0 0 16 16" fill="none" stroke="var(--r-text)" stroke-width="1.6"><rect x="2" y="4" width="10" height="9" rx="2"/><path d="M5 2.5h7.5A1.5 1.5 0 0 1 14 4v7"/></svg>'
CONTOUR = '<svg class="contour" viewBox="0 0 120 24" aria-hidden="true"><path d="M4 14 C24 6 36 20 58 12 S96 6 116 13" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"/></svg>'

# ------------------------------------------------------------------ building blocks
def pin(n): return f'<b class="pin" aria-hidden="true">{n}</b>'
def hap(name): return f'<span class="hap">⟡ {name}</span>'
def ib(k, label=None): return f'<button class="ib" aria-label="{label or k}">{ic(I[k])}</button>'
def topbar(title="", sub="", left=None, right=("search",), large=True, extra="", p=""):
    l = ib(left, "Back") if left else ""
    r = "".join(ib(x) for x in right) + extra
    if large:
        return f'<div class="tb rel">{l}<span class="grow"></span>{r}{p}</div><div class="hd rel"><div><h2>{title}</h2>{f"<div class=sub>{sub}</div>" if sub else ""}</div></div>'
    return f'<div class="tb rel">{l}<span class="tbt">{title}</span><span class="grow"></span>{r}{p}</div>'
def abar(active, due="24", p=""):
    tabs = [("today", "Today"), ("topics", "Topics"), ("inbox", "Inbox"), ("review", "Review")]
    icons = {"today": mark(sw=8), "topics": ic(I["library"]), "inbox": ic(I["inbox"]), "review": ic(I["cards"])}
    idx = [t for t, _ in tabs].index(active) if active in [t for t, _ in tabs] else 0
    b = "".join(f'<button aria-current="{"page" if k == active else "false"}"><span class="icw">{icons[k]}{f"<span class=cnt>{due}</span>" if k == "review" and due else ""}</span><span>{lab}</span></button>' for k, lab in tabs)
    return f'<div class="abar rel"><nav class="anav" aria-label="Main"><span class="ind" style="transform:translateX({idx * 100}%)"></span>{b}</nav><button class="afab" aria-label="Paste link">{ic(I["plus"])}</button>{p}</div>'
def btn(t, v="primary", cls="", extra=""): return f'<button class="ns-btn ns-btn--{v} ns-interactive {cls}" {extra}>{t}</button>'
def chip(t, cls="", icon=None): return f'<span class="ns-chip {cls}">{ic(I[icon]) if icon else ""}{t}</span>'
def st(t, cls="", icon=None): return f'<span class="st {cls}">{ic(I[icon]) if icon else ""}{t}</span>'
def sec(label, action=""): return f'<div class="sec"><span>{label}</span>{f"<button class=link>{action}</button>" if action else ""}</div>'
HUES = [210, 30, 150, 280, 0, 190, 45, 330]
def cv(seed=0, icon=None, size=48):
    h = HUES[seed % len(HUES)]
    if icon:
        return f'<div class="cv">{ic(I[icon])}</div>'
    return (f'<div class="cv"><i style="width:{size*.9}px;height:{size*.9}px;left:-8px;top:{8+seed%3*4}px;background:hsl({h} 18% 45%);filter:blur(10px)"></i>'
            f'<i style="width:{size*.6}px;height:{size*.6}px;right:-6px;top:-6px;background:hsl({(h+40)%360} 14% 62%);filter:blur(8px)"></i></div>')
def src(title, meta, seed=0, prog=None, extra="", cls="", icon=None, p=""):
    m = "".join((f'<span class="sep"></span>' if i else "") + f"<span>{x}</span>" for i, x in enumerate(meta)) if isinstance(meta, (list, tuple)) else meta
    pg = f'<div class="pg"><i style="width:{prog}%"></i></div>' if prog is not None else ""
    return f'<div class="src {cls}">{cv(seed, icon)}<div class="tx"><span class="t">{title}</span><span class="m">{m}{extra}</span>{pg}</div>{p}</div>'
def duepanel(n, label, sub, action="Start", extra="", p=""):
    """Compact due panel: count + words on the left, a small Start button on the right."""
    return (f'<div class="panel duep rel"><div class="row"><span class="big">{n}</span><div class="col grow" style="gap:2px">'
            f'<span style="font-weight:500">{label}</span><span class="lbl">{sub}</span></div>{btn(action, "primary", "sm")}</div>{extra}{p}</div>')
def meter(pct): return f'<div class="meter"><i style="width:{pct}%"></i></div>'
def topic(name, due, pct, counts, p=""):
    d = f'{due} due' if due else "Nothing due"
    return f'<div class="topic rel"><div class="r1"><span class="n">{name}</span><span class="d">{d}</span></div>{meter(pct)}<div class="r3"><span>{counts}</span><span>{pct}% charted</span></div>{p}</div>'
def sheet(body, under="", p="", kb=False):
    k = kbd() if kb else ""
    return f'<div class="under">{under}</div><div class="scrim"></div><div class="ns-sheet sh rel"><div class="ns-sheet__grab"></div>{body}{p}</div>{k}'
def kbd():
    rows = ["qwertyuiop", "asdfghjkl", "zxcvbnm"]
    r = "".join('<div class="kr">' + "".join(f"<span>{c}</span>" for c in row) + "</div>" for row in rows)
    return f'<div class="kb" aria-hidden="true">{r}<div class="kr"><span class="w">?123</span><span class="sp">space</span><span class="w">↵</span></div></div>'
def empty(title, text, action="", p=""):
    return f'<div class="aempty rel">{mark("mk", 6)}<span class="hz"></span><h3>{title}</h3><p>{text}</p>{action}{p}</div>'
def banner(icon, text, actions="", kind="info", p=""):
    a = f'<div class="ns-banner__actions">{actions}</div>' if actions else ""
    return f'<div class="ns-banner ns-banner--{kind} rel" style="margin:4px 12px">{ic(I[icon])}<div>{text}{a}</div>{p}</div>'
def setrow(icon, label, val="", chev=True, extra=""):
    return f'<div class="setrow">{ic(I[icon]) if icon else ""}<span class="grow">{label}</span>{f"<span class=v>{val}</span>" if val else ""}{extra}{ic(I["chev"], "ch") if chev else ""}</div>'
def sw(on): return f'<span class="ns-switch" role="switch" aria-checked="{str(on).lower()}"></span>'

# reader pieces
ART_TITLE = "Why forgetting is part of learning"
def rtop(pct="38% · 6 min left", title="", p=""):
    return (f'<div class="rtb rel">{ib("back")}<span class="ttl">{title}</span><span class="pct">{pct}</span>'
            f'<button class="ib aa" aria-label="Reading settings">Aa</button>{ib("more")}{p}</div>')
def rprog(pct, tick=None): return f'<div class="rprog"><i style="width:{pct}%"></i>{f"<b style=left:{tick}%></b>" if tick else ""}</div>'
P1 = "Most of what you read this week will be gone by next month. That isn't a failure of attention. Memory is built to keep what it's asked for again and let the rest fade."
P2 = "In the 1880s, Hermann Ebbinghaus measured this on himself, learning lists of nonsense syllables and testing how many survived each day."
P3a = "Each time you retrieve something just before you'd lose it, the next forgetting happens more slowly."
P3b = " The gap between reviews can grow from a day to a week, then to months."
P4a = "So the goal of a reading habit is not to keep everything. "
P4b = "It is to choose the few ideas worth keeping, and to meet them again on purpose."

SCREENS = []
def S(group, sid, title, body, notes, nav=None, nextphase=False):
    SCREENS.append((group, sid, title, body, nav, notes, nextphase))

# ================================================================== U · Account & first run
S("Account & first run", "U1", "Sign in", f"""
<div class="authwrap">
 <div class="authmark rel">{mark(sw=7)}<span>atlas</span>{pin(1)}</div>
 <div style="font:600 22px/28px var(--font-sans);letter-spacing:-.3px">A map of what you know.</div>
 <div class="ainput"><label>Email</label><div class="box focus">m@example.com<span class="caret"></span></div></div>
 <div class="ainput"><label>Password</label><div class="box">••••••••••</div></div>
 <div class="rel">{btn("Sign in", cls="full")}{pin(2)}</div>
 <div style="display:flex;justify-content:space-between;font-size:14px;color:var(--text-secondary)"><span>Forgot password</span><span>Create account</span></div>
 <span class="grow"></span>
 <p style="margin:0;font-size:12.5px;line-height:18px;color:var(--text-tertiary);text-align:center">Atlas keeps your library in your own Firebase project, and works offline after the first sign-in.</p>
</div>""", [
 "The lockup with the tagline is the only brand moment in the app. There's no carousel and no feature tour: one person uses this app, and you already know what it's for.",
 "Email and password, the same as Northstar. Sign in stays loading inline: the button shows the contour loader after 400 ms. On success, Today cross-fades in (300 ms). After the first sign-in, the app never asks again, even offline."])
S("Account & first run", "U2", "Sign-in error", f"""
<div class="authwrap">
 <div class="authmark">{mark(sw=7)}<span>atlas</span></div>
 <div style="font:600 22px/28px var(--font-sans);letter-spacing:-.3px">A map of what you know.</div>
 <div class="ainput"><label>Email</label><div class="box">m@example.com</div></div>
 <div class="ainput rel"><label>Password</label><div class="box err">••••••••</div><span class="e">That password doesn't match this email. Try again or reset it.</span>{pin(1)}</div>
 {btn("Sign in", cls="full")}
 <div style="display:flex;justify-content:space-between;font-size:14px;color:var(--text-secondary)"><span>Forgot password</span><span>Create account</span></div>
</div>""", [
 f"The error sits under the field it concerns, in <code>danger</code>, and says what to do next. The field shakes 6 dp twice (180 ms) with {hap('Reject')}. Offline sign-in shows \"You're offline. Connect once to sign in; after that Atlas works offline.\""])
S("Account & first run", "U3", "First run · 1 of 2: your reading look", f"""
{topbar(right=())}
<div class="pad col rel" style="gap:16px;flex:1">
 <div class="dotsrow"><i class="on"></i><i></i></div>
 <h3 class="h" style="font-size:22px;line-height:28px">How do you like to read?</h3>
 <div class="prevcard rel" style="background:var(--r-bg);color:var(--r-text);box-shadow:inset 0 0 0 1px var(--r-line)">
  <span style="font:600 20px/26px Literata,Georgia,serif">Why forgetting is part of learning</span>
  <span style="font:400 16px/25px Literata,Georgia,serif">Memory is built to keep what it's asked for again and let the rest fade.</span>{pin(1)}
 </div>
 <div class="aa-row"><span>Font</span><div class="fontgrid"><span class="on" style="font-family:Literata,Georgia,serif">Literata</span><span style="font-family:'Source Serif 4',Georgia,serif">Source Serif</span><span style="font-family:Newsreader,Georgia,serif">Newsreader</span><span>Geist</span></div></div>
 <div class="aa-row"><span>Theme</span><div class="themegrid"><span class="on"><em style="background:linear-gradient(135deg,#FBFBF9 50%,#121212 50%);color:#888">Aa</em>Auto</span><span><em style="background:#FBFBF9;color:#1C1C1C">Aa</em>Light</span><span><em style="background:#F4ECD8;color:#3B2F22">Aa</em>Sepia</span><span><em style="background:#121212;color:#D9D6CF">Aa</em>Dark</span></div></div>
 <span class="grow"></span>
 <div class="rel">{btn("Continue", cls="full")}{pin(2)}</div>
</div>""", [
 "The sample updates live as you choose, using the same controls as the Reader's Aa sheet, so you learn them here once. App theme (Geist dark or light) follows the system and lives in Settings; it isn't asked here.",
 f"One question per step, two steps in total. Continue gives {hap('ContextClick')} and slides to step 2 (gentle spring, 300 ms)."])
S("Account & first run", "U4", "First run · 2 of 2: save your first link", f"""
{topbar(left="back", right=())}
<div class="pad col rel" style="gap:16px;flex:1">
 <div class="dotsrow"><i></i><i class="on"></i></div>
 <h3 class="h" style="font-size:22px;line-height:28px">Save something worth reading</h3>
 <p style="margin:0;color:var(--text-secondary);font-size:14.5px;line-height:21px">Share any article to Atlas from your browser, or paste a link here.</p>
 <div class="clipsug rel">{ic(I["clip"])}<div class="grow" style="min-width:0"><div>Paste link from clipboard</div><div class="u">https://fieldnotes.example/forgetting</div></div>{pin(1)}</div>
 <div class="urlfield">{ic(I["link"])}<span style="color:var(--text-tertiary)">https://</span></div>
 <div class="card rel" style="box-shadow:var(--elev-1)">{ic(I["laptop"])}<div><b style="font-weight:500">Laptop server</b><div class="ns-meta" style="font-size:13px;line-height:18px;margin-top:2px">Atlas uses your laptop to fetch clean copies of articles. You can set its address later in Settings. Links save either way.</div></div>{pin(2)}</div>
 <span class="grow"></span>
 <div class="btnrow">{btn("Skip", "ghost")}{btn("Save and finish")}</div>
</div>""", [
 "Atlas checks the clipboard only after you tap. The suggestion row appears only when Android reports that the clipboard holds a URL, which it can tell without Atlas reading the text.",
 "This sets expectations once: links always save, and the laptop only affects clean copies. If you skip, you land on the empty Today (T2)."])

# ================================================================== T · Today
TODAY_HEAD = lambda sub="Saturday 14 November", extra="": f"""
<div class="tb rel"><span class="grow"></span>{ib("search")}<span class="avatar">M</span></div>
<div class="hd rel" style="padding-bottom:12px"><div><h2>Today</h2><div class=sub>{sub}</div></div></div>{extra}"""
S("Today", "T1", "Today", f"""
{TODAY_HEAD()}
<div class="scroll with-bar">
 {duepanel(24, "cards due", "about 6 min", extra='<div class="mini-topics"><span>Cognitive science 12</span><span>Rust 8</span><span>Typography 4</span></div>', p=pin(1))}
 {sec("Continue reading")}
 <div class="rel">{src(ART_TITLE, ["fieldnotes.example", "6 min left"], 0, 38)}{pin(2)}</div>
 {src("The borrow checker, explained with pictures", ["rust-notes.dev", "11 min left"], 1, 15)}
 {sec("To sort")}
 <div class="linkrow rel">{ic(I["inbox"])}<span class="grow">Inbox</span><span class="ns-meta tnum">3</span>{ic(I["chev"], "ch")}{pin(3)}</div>
 <div class="linkrow">{ic(I["clock"])}<span class="grow">Waiting for a clean copy</span><span class="ns-meta tnum">2</span>{ic(I["chev"], "ch")}</div>
</div>{abar("today")}""", [
 f"The day's one big number. It's a count of cards, not a percentage or a score. Start opens the session (V3) with the shared-element card growing from this panel, with {hap('ContextClick')}. Once you've begun, it reads \"12 left · Continue\".",
 "Continue reading shows up to 3 sources in Reading, most recent first, each with a thin progress line. Tapping opens the Reader exactly where you left off.",
 "Two quiet rows, shown only when non-zero: the Inbox count and pending extractions. They're counts in plain digits, never red badges. The server status isn't shown at all while everything is fine."], "today")
S("Today", "T2", "Today · new user", f"""
{TODAY_HEAD()}
<div class="scroll with-bar">{empty("Uncharted", "Share an article to Atlas from your browser, or paste a link with +.", f'<div class="rel" style="margin-top:6px">{btn("Paste a link", "secondary")}</div>', pin(1))}</div>{abar("today", due="")}""", [
 "The empty Today names the two ways in and offers one action. The mark sits over a dashed \"unsurveyed\" horizon, which is Atlas's only illustration. As soon as one source exists, the normal Today layout appears."], "today")
S("Today", "T3", "Today · all reviewed", f"""
{TODAY_HEAD()}
<div class="scroll with-bar">
 <div class="panel rel">
  <div class="row" style="gap:12px">{mark(sw=7, st="width:30px;height:33px;flex:none")}<div class="col" style="gap:2px"><span style="font-weight:600;font-size:17px">Charted for today.</span><span class="lbl">24 reviewed · 9 due tomorrow</span></div></div>
  <div class="col" style="gap:8px"><div class="mini-topics" style="justify-content:space-between"><span>Cognitive science</span><span>64% charted</span></div>{meter(64)}</div>{pin(1)}
 </div>
 {sec("Continue reading")}
 {src(ART_TITLE, ["fieldnotes.example", "6 min left"], 0, 38)}
 {sec("Recently saved")}
 {src("Typesetting for the screen: measure and leading", ["typography.example", "8 min"], 2, cls="unread")}
</div>{abar("today", due="")}""", [
 "When nothing is due, the review panel shrinks to a short summary of what was reviewed, with the topic most recently reviewed and its new charted value. There is no confetti and no streak pressure. Recently saved fills the space that sorting rows would take on a busy day."], "today")
S("Today", "T4", "Today · offline, laptop away", f"""
{TODAY_HEAD(extra='<div class="status-line rel"><span class="dot"></span><span>Laptop away · 2 waiting for a clean copy</span>' + pin(1) + '</div>')}
<div class="scroll with-bar">
 {banner("wifioff", "You're offline. Everything you do is saved on this phone and syncs when you're back.", p=pin(2))}
 {duepanel(24, "cards due", "about 6 min · works offline")}
 {sec("Continue reading")}
 {src(ART_TITLE, ["fieldnotes.example", "6 min left"], 0, 38)}
 {src("How spacing works in the brain", ["memory.example", st("Waiting for laptop", "info", "clock")], 3, cls="unread")}
</div>{abar("today")}""", [
 "The server status line appears only while something is waiting. It uses a hollow <code>info</code> dot with plain words, never red. Tapping it opens the Laptop server sheet (X2). When the laptop is reachable again, the line fades out as items extract.",
 "Offline is Northstar's info banner, unchanged. Review, reading saved sources, highlighting and notes all work offline. Only fetching new clean copies needs a network."], "today")

# ================================================================== P · Topics
S("Topics", "P1", "Topics", f"""
{topbar("Topics", "4 topics", right=("search",))}
<div class="scroll with-bar">
 {topic("Cognitive science", 12, 62, "14 sources · 9 notes · 86 cards", pin(1))}<div class="divl"></div>
 {topic("Rust", 8, 18, "6 sources · 3 notes · 41 cards")}<div class="divl"></div>
 {topic("Typography", 4, 47, "5 sources · 2 notes · 22 cards")}<div class="divl"></div>
 {topic("Product writing", 0, 0, "2 sources · no cards yet")}
 <div class="addsec rel">{ic(I["plus"])}New topic{pin(2)}</div>
</div>{abar("topics")}""", [
 "Each topic is a region: its name, cards due, and its charted meter (the share of its cards that have matured: FSRS stability ≥ 21 days). Unknown ground shows as faint survey ticks, not as empty bars. The list is ordered by most recently used. There are no colours, folders or tags.",
 f"New topic opens a small sheet (P7). Long-press a topic for Rename, Review this topic and Delete. Delete acts at once with an Undo snackbar and moves the topic's sources to the Inbox; nothing is lost. {hap('LongPress')}"], "topics")
S("Topics", "P2", "Topics · empty", f"""
{topbar("Topics", right=("search",))}
<div class="scroll with-bar">{empty("No topics yet", "A topic is one subject you're learning. Make one when you have a few sources that belong together.", f'<div style="margin-top:6px">{btn("New topic", "secondary")}</div>')}</div>{abar("topics", due="")}""", [
 "Topics are never required, so an empty Topics screen is normal for the first days. Sources wait in the Inbox until you choose to sort them."], "topics")
TOPIC_HEAD = f"""
<div class="tb">{ib("back")}<span class="grow"></span>{ib("search")}{ib("more")}</div>
<div class="pad rel" style="padding-top:0;display:flex;flex-direction:column;gap:10px">
 <h2 style="margin:0;font:600 28px/34px var(--font-sans);letter-spacing:-.5px">Cognitive science</h2>
 {meter(62)}
 <div style="display:flex;justify-content:space-between;align-items:center;gap:8px"><span class="ns-meta tnum" style="font-size:13px">62% charted · 12 due</span>{btn("Review 12", "secondary", "sm")}</div>
 {pin(1)}
</div>"""
S("Topics", "P3", "Topic · Sources", f"""
{TOPIC_HEAD}
<div class="tabs rel"><button aria-selected="true">Sources<span class="c">14</span></button><button>Notes<span class="c">9</span></button><button>Cards<span class="c">86</span></button>{pin(2)}</div>
<div class="pad rel" style="padding:10px 16px 2px"><div class="chips nowrap">{chip("All", "chip-sel")}{chip("Unread 3")}{chip("Reading 2")}{chip("Done 9")}</div></div>
<div class="scroll with-bar">
 {src(ART_TITLE, ["fieldnotes.example", "Reading", "6 min left"], 0, 38)}
 {src("How spacing works in the brain", ["memory.example", st("Waiting for laptop", "info", "clock")], 3, cls="unread")}
 {src("Desirable difficulties, twenty years on", ["psych.example", "14 min"], 4, cls="unread")}
 <div class="rel">{src("The testing effect", ["learning.example", st("Done", "done", "check"), "5 cards"], 5, cls="dim")}{pin(3)}</div>
</div>{abar("topics")}""", [
 "The topic header carries its charted meter and a <b>Review 12</b> button that starts a session for this topic only. The ⋯ menu holds Rename, Suggest cards for all Done sources, Export (next phase) and Delete.",
 f"Three tabs, one for each kind of object. The underline slides with the snappy spring, with {hap('SegmentTick')}. Swiping horizontally also switches tabs.",
 f"Rows show status in words. An unread source has a small dot before its title; a Done row is dimmed and shows its card count. Swipe a row right to mark it Done or Unread ({hap('GestureThresholdActivate')} at the threshold), or left to move it to another topic."], "topics")
S("Topics", "P4", "Topic · Notes", f"""
{TOPIC_HEAD}
<div class="tabs"><button>Sources<span class="c">14</span></button><button aria-selected="true">Notes<span class="c">9</span></button><button>Cards<span class="c">86</span></button></div>
<div class="scroll with-bar">
 <div class="note rel"><span class="t">In my own words</span><span class="x">Forgetting is the signal that tells memory what to keep. Reviewing just before you'd forget makes the next gap longer.</span><span class="m">{ART_TITLE} · yesterday</span>{pin(1)}</div><div class="divl"></div>
 <div class="note rel"><span class="q">{P3a}</span><span class="x">Spacing beats re-reading. Try it on the Rust topic.</span><span class="m">From a highlight · {ART_TITLE}</span>{pin(2)}</div><div class="divl"></div>
 <div class="note"><span class="t">Questions to look into</span><span class="x">Does interleaving help with concepts, or only with procedures? Look for the 2014 review.</span><span class="m">Topic note · 3 Nov</span></div>
</div>{abar("topics")}""", [
 "\"In my own words\" notes, written via Explain it back, are titled automatically and listed first for their source.",
 "Notes made from a highlight lead with their quoted passage in the reading serif, so you can tell at a glance which notes are tied to a passage. Topic notes have no quote. Tap to open the editor (N1). There's a <b>New note</b> option in the + long-press menu and in this tab's overflow."], "topics")
S("Topics", "P5", "Topic · Cards", f"""
{TOPIC_HEAD}
<div class="tabs"><button>Sources<span class="c">14</span></button><button>Notes<span class="c">9</span></button><button aria-selected="true">Cards<span class="c">86</span></button></div>
<div class="scroll with-bar">
 <div class="crd rel"><div class="tx"><span class="f">What happens to forgetting each time you retrieve just before losing it?</span><span class="b">The next forgetting happens more slowly.</span></div><span class="due">today</span>{pin(1)}</div><div class="divl"></div>
 <div class="crd"><div class="tx"><span class="f">What is the goal of a reading habit, if not keeping everything?</span><span class="b">Choosing the few ideas worth keeping and meeting them again.</span></div><span class="due">in 3 d</span></div><div class="divl"></div>
 <div class="crd"><div class="tx"><span class="f">Who first measured the forgetting curve, and how?</span><span class="b">Ebbinghaus, on himself, with nonsense syllables.</span></div><span class="due">new</span></div><div class="divl"></div>
 <div class="crd"><div class="tx"><span class="f">Why do desirable difficulties help long-term retention?</span><span class="b">Effortful retrieval strengthens memory more than easy…</span></div><span class="due">in 18 d</span></div>
</div>{abar("topics")}""", [
 "Each row shows the front, the first line of the back, and when the card is next due, in words. Tapping a card opens the card editor (K1), with View source when the card came from a passage. Search and sort (by due, by newest) sit in the topic's search action, which keeps this list free of extra controls."], "topics")
S("Topics", "P6", "Topic · empty", f"""
<div class="tb">{ib("back")}<span class="grow"></span>{ib("more")}</div>
<div class="pad" style="padding-top:0"><h2 style="margin:0;font:600 28px/34px var(--font-sans);letter-spacing:-.5px">Product writing</h2></div>
<div class="tabs"><button aria-selected="true">Sources<span class="c">0</span></button><button>Notes<span class="c">0</span></button><button>Cards<span class="c">0</span></button></div>
<div class="scroll with-bar">{empty("Uncharted", "Save a link to start this topic, or move one here from the Inbox.", f'<div class="btnrow rel" style="margin-top:6px">{btn("Paste a link", "secondary")}{btn("From Inbox", "ghost")}{pin(1)}</div>')}</div>{abar("topics", due="")}""", [
 "A new topic has no meter until it has cards, because 0% charted would read as failure. The empty state offers both ways to fill it. Links pasted from inside a topic land in that topic, not the Inbox."], "topics")
S("Topics", "P7", "New topic", sheet(f"""
<div class="sheetbody">
 <h4>New topic</h4>
 <div class="urlfield focus">Memory and learning<span class="caret"></span></div>
 <p class="subt" style="margin:0">One subject you're learning. You can rename it any time.</p>
 <div class="sheetact rel"><span></span>{btn("Create")}{pin(1)}</div>
</div>""", under=f'{topbar("Topics", right=("search",))}', kb=True), [
 f"One field, keyboard up immediately. Create gives {hap('Confirm')}, and the new topic slides into the list. If a topic with the same name exists, the button reads \"Open existing\" instead of failing."])

# ================================================================== I · Inbox
S("Inbox", "I1", "Inbox", f"""
{topbar("Inbox", "3 sources without a topic", right=("search",))}
<div class="scroll with-bar">
 <div class="swipe rel"><div class="bg">{ic(I["folderin"])}Move to topic</div><div class="fg">{src("Typesetting for the screen: measure and leading", ["typography.example", "8 min"], 2, cls="unread")}</div>{pin(1)}</div>
 {src("A field guide to interleaving", ["learning.example", "12 min"], 6, cls="unread")}
 <div class="rel">{src("news.example/2026/11/a-very-long-link-that-failed", ["news.example", st("Couldn't get a clean copy", "", "alert")], 7, icon="globe")}{pin(2)}</div>
</div>{abar("inbox")}""", [
 f"Swipe right to <b>Move to topic</b>, which opens the topic picker (I2). Swipe left to delete, with Undo. {hap('GestureThresholdActivate')} at 40% of the row width; {hap('GestureEnd')} on release. Tap opens the source as usual, and you can read it without sorting.",
 "Failed and pending sources sit here like any other. Their row shows the domain as the title until a clean copy exists. Tapping one opens the web view (R9)."], "inbox")
S("Inbox", "I2", "Topic picker", sheet(f"""
<div class="sheetbody">
 <h4>Move to topic</h4>
 <div class="urlfield">{ic(I["search"])}<span style="color:var(--text-tertiary)">Find or create a topic</span></div>
 <div class="menulist rel">
  <div class="mi">{ic(I["library"])}Typography<span class="ns-meta">recent</span></div>
  <div class="mi">{ic(I["library"])}Cognitive science</div>
  <div class="mi">{ic(I["library"])}Rust</div>
  <div class="mi">{ic(I["library"])}Product writing</div>
  <hr><div class="mi">{ic(I["plus"])}New topic…</div>{pin(1)}
 </div>
</div>""", under=f'{topbar("Inbox", right=("search",))}'), [
 f"This one picker is used everywhere: Inbox, the save sheet, the source menu and bulk moves. The last used topic is first. Typing filters the list, and if nothing matches, the first row becomes \"Create “…”\". Choosing a topic closes the sheet, the row leaves the Inbox, and a snackbar reads \"Moved to Typography · Undo\", with {hap('Confirm')}."])
S("Inbox", "I3", "Inbox clear", f"""
{topbar("Inbox", right=("search",))}
<div class="scroll with-bar">{empty("Inbox clear", "Everything has a home.")}</div>{abar("inbox")}""", [
 "Inbox zero gets a quiet sentence, not a celebration. The tab stays, because the Inbox is part of the capture step even when it's empty."], "inbox")

# ================================================================== C · Capture
OTHER = '<div class="otherapp"><div class="ob">◂<span>fieldnotes.example/forgetting</span>⋮</div><div class="oc"><b>Why forgetting is part of learning</b><i style="width:90%"></i><i style="width:96%"></i><i style="width:70%"></i><i style="width:92%"></i><i style="width:85%"></i></div></div>'
TOPICROW = lambda sel=None, p="": f'<div class="rel"><div class="subt" style="margin-bottom:8px">Topic <span style="color:var(--text-tertiary)">(optional)</span></div><div class="chips">{chip("Inbox", "chip-sel" if sel is None else "", "chevd")}{chip("Cognitive science", "chip-sel" if sel == 1 else "")}{chip("Rust")}{chip("Typography")}</div>{p}</div>'
S("Capture", "C1", "Share → saving", sheet(f"""
<div class="sheetbody">
 <div class="savehead rel"><div class="cv">{ic(I["globe"])}</div><div class="tx"><div class="t">fieldnotes.example</div><div class="m">fieldnotes.example/forgetting</div></div>{pin(1)}</div>
 <div class="okline"><span class="ck">{ic(I["check"])}</span>Saved<span class="grow"></span>{CONTOUR}</div>
 <p class="subt" style="margin:0">Getting a clean copy…</p>
 {TOPICROW(p=pin(2))}
</div>""", under=OTHER), [
 f"Shared from Chrome, the sheet rises over the browser (gentle spring). The source is saved locally <b>before</b> anything else happens: \"Saved\" shows within 600 ms, offline too, with {hap('ContextClick')}. Until extraction returns, the header shows the domain.",
 "The topic is optional: the Inbox is preselected, with your three most recent topics as one-tap chips. The sheet closes by itself 4 s after extraction settles if you don't touch it, and returns you to Chrome."])
S("Capture", "C2", "Share → saved (clean copy)", sheet(f"""
<div class="sheetbody">
 <div class="savehead rel">{cv(0).replace('class="cv"', 'class="cv" style="width:52px;height:52px"')}<div class="tx"><div class="t">{ART_TITLE}</div><div class="m">fieldnotes.example · R. Okafor · 9 min</div></div>{pin(1)}</div>
 <div class="okline"><span class="ck">{ic(I["check"])}</span>Saved · on this phone for offline reading</div>
 {TOPICROW(1)}
 <div class="timerbar"><i></i></div>
 <div class="btnrow rel">{btn("Done", "secondary")}{btn("Read now")}{pin(2)}</div>
</div>""", under=OTHER), [
 "The header fills in place with the title, author, site, reading time and cover (a 220 ms cross-fade). \"On this phone\" means the clean text and images are stored in Atlas's own content store (and the text in Firestore for your other devices), whether or not you ever open it. See the Offline library (O1).",
 f"Picking a topic chip ({hap('SegmentTick')}) files the source there. A 2 px timer line shows when the sheet will auto-close; touching the sheet stops it. Read now opens the Reader inside Atlas."])
S("Capture", "C3", "Share → pending (laptop away)", sheet(f"""
<div class="sheetbody">
 <div class="savehead"><div class="cv">{ic(I["globe"])}</div><div class="tx"><div class="t">fieldnotes.example</div><div class="m">fieldnotes.example/forgetting</div></div></div>
 <div class="okline rel"><span class="ck">{ic(I["check"])}</span>Saved{pin(1)}</div>
 <div class="card rel" style="box-shadow:none;background:var(--info-soft);padding:12px">{ic(I["clock"]).replace('<svg', '<svg style="color:var(--info)"')}<div style="font-size:13.5px;line-height:19px">Atlas will fetch a clean copy when your laptop is reachable. You can read the original now.</div>{pin(2)}</div>
 {TOPICROW()}
 <div class="btnrow">{btn("Done", "secondary")}{btn("Read original")}</div>
</div>""", under=OTHER), [
 "\"Saved\" comes first and in the same form as on success. The link is safe whatever happens next, so the sheet never shows an error.",
 "The pending note uses <code>info</code>, not <code>danger</code>, and says what Atlas will do and what you can do. Atlas retries when the app opens, when the network changes, and every 15 min (WorkManager, unmetered not required) until the laptop answers. Read original opens the web view (R8)."])
S("Capture", "C4", "Share → duplicate", sheet(f"""
<div class="sheetbody">
 <div class="savehead">{cv(0).replace('class="cv"', 'class="cv" style="width:52px;height:52px"')}<div class="tx"><div class="t">{ART_TITLE}</div><div class="m">fieldnotes.example · 38% read</div></div></div>
 <div class="okline rel">{ic(I["book"])}Already saved in Cognitive science{pin(1)}</div>
 <p class="subt" style="margin:0">You left off at 38%. 2 highlights, 1 card.</p>
 <div class="btnrow">{btn("Close", "secondary")}{btn("Open")}</div>
</div>""", under=OTHER), [
 f"Atlas matches normalised URLs: it strips <code>utm_*</code>, fragments, <code>www.</code>, the trailing slash and AMP paths. No second copy is ever made. The sheet tells you where the source already lives and what you've done with it, which is usually why you shared it again. {hap('ContextClick')} (not Reject: a duplicate isn't an error)."])
S("Capture", "C5", "Share → couldn't get a clean copy", sheet(f"""
<div class="sheetbody">
 <div class="savehead"><div class="cv">{ic(I["globe"])}</div><div class="tx"><div class="t">news.example</div><div class="m">news.example/2026/11/paywalled-story</div></div></div>
 <div class="okline"><span class="ck">{ic(I["check"])}</span>Saved</div>
 <p class="subt rel" style="margin:0">Couldn't get a clean copy of this page. You can read the original, or try again later from the source's menu.{pin(1)}</p>
 {TOPICROW()}
 <div class="btnrow">{btn("Try again", "secondary")}{btn("Read original")}</div>
</div>""", under=OTHER), [
 "Failure means the laptop answered but couldn't extract the page (paywall, script-only page, an unusual format). The link is kept and opens in the web view with ad blocking and dark theme. Failed sources are retried automatically after 1, 3 and 7 days (the laptop's extractor can improve, a site can be down for a day), then wait for <b>Try again</b>, which is always one tap away in the source menu."])
S("Capture", "C6", "Paste a link (+)", sheet(f"""
<div class="sheetbody">
 <h4>Save a link</h4>
 <div class="clipsug rel">{ic(I["clip"])}<div class="grow" style="min-width:0"><div>Paste from clipboard</div><div class="u">https://rust-notes.dev/borrow-checker</div></div>{pin(1)}</div>
 <div class="urlfield focus">{ic(I["link"])}<span style="color:var(--text-tertiary)">https://</span><span class="caret"></span></div>
 {TOPICROW()}
 <div class="sheetact"><span></span>{btn("Save")}</div>
</div>""", under=f'{TODAY_HEAD()}', kb=True), [
 f"The + button opens this sheet with the keyboard up. If the clipboard holds a URL, a one-tap suggestion shows its text after Android's paste prompt. Opened from inside a topic, that topic is preselected. Save behaves exactly like the share sheet, with {hap('ContextClick')} on save."])
S("Capture", "C7", "Paste · not a link", sheet(f"""
<div class="sheetbody">
 <h4>Save a link</h4>
 <div class="urlfield err rel">{ic(I["link"])}remember to read the spacing paper{pin(1)}</div>
 <span style="font-size:13px;color:var(--danger);margin-top:-6px">That doesn't look like a link. Links start with http:// or https://.</span>
 {TOPICROW()}
 <div class="sheetact"><span class="subt">Want to keep this as a note instead?</span>{btn("Save as note", "secondary", "sm")}</div>
</div>""", under=f'{TODAY_HEAD()}', kb=True), [
 f"Plain text pasted here isn't rejected outright. Atlas offers to save it as a topic note instead, because a thought worth pasting is worth keeping. {hap('Reject')} with the field's 6 dp shake."])

# ================================================================== R · Source & Reader
def reader(body, top=None, prog=38, tick=None, extra=""):
    return f'<div class="rdr">{top if top is not None else rtop()}{rprog(prog, tick)}<div class="rart">{body}</div>{extra}</div>'
S("Source & Reader", "R1", "Reader · top, with summary", reader(f"""
 <div class="site">fieldnotes.example · 9 min read · Reading</div>
 <h1>{ART_TITLE}</h1>
 <div class="by">R. Okafor · 12 March 2026</div>
 <div class="summary rel"><div class="h"><span>Summary · from your AI chat</span><span>Edit</span></div><div class="b">Forgetting is how memory decides what to keep. Retrieving an idea just before you'd lose it slows the next forgetting, so reviews can space out over time. A reading habit works best when you pick a few ideas and return to them on purpose.</div>{pin(1)}</div>
 <p>{P1}</p>
 <div class="hero"></div>
""", top=rtop("0% · 9 min", ""), prog=0, extra=f'<div class="resume rel">Opened at the top</div>'), [
 "The AI summary (Flow 3) sits above the article in a quiet bordered block, labelled as coming from your AI chat so it's never mistaken for your own words. It's collapsed to 3 lines; tap to expand. Edit and Replace are in its header. Without a summary, the block isn't shown at all; the offer to make one lives in the ⋯ menu (R11).",
 "This is the stage 1 Reader spec. The hovering bottom bar is hidden here, and the top bar hides as you scroll."])
S("Source & Reader", "R2", "Reader · selection menu", reader(f"""
 <p style="margin-top:6px">{P2}</p>
 <p><mark class="noted">{P3a}</mark><span class="gl">{NOTEG}</span>{P3b}</p>
 <p>So the goal of a reading habit is not to keep everything. <span class="handle s"></span><span class="sel">It is to choose the few ideas worth keeping, and to meet them again on purpose.</span><span class="handle"></span></p>
""", top=rtop("41% · 5 min left", ART_TITLE), prog=41, tick=24, extra=f'<div class="selmenu rel" style="left:18px;top:300px"><span class="p">{ic(I["hl"])}Highlight</span><span>{ic(I["pen"])}Note</span><span>{ic(I["cards"])}Card</span><span>{ic(I["copy"])}Copy</span>{pin(1)}</div>'), [
 f"After a long-press and handle-drag (the system gives the long-press tick), the menu appears above the selection: Highlight (filled, the most common), Note, Card and Copy. The selection is grey; the yellow appears only once something is kept. Highlight gives {hap('Confirm')} and a 220 ms fill sweep. Note and Card highlight the passage first, then open their sheets. Full rules are in the stage 1 Reader spec."])
S("Source & Reader", "R3", "Make card (from a highlight)", sheet(f"""
<div class="sheetbody">
 <h4>Make card</h4>
 <div class="fld rel"><label>Front</label><div class="box focus ph">What should this make you recall?<span class="caret"></span></div>{pin(1)}</div>
 <div class="fld"><label>Back</label><div class="box">It is to choose the few ideas worth keeping, and to meet them again on purpose.</div></div>
 <div class="sheetact rel"><span class="srcchip">{ic(I["book"])}Why forgetting… · ¶6</span>{btn("Save card")}{pin(2)}</div>
</div>""", under=reader(f'<p><mark>{P4b}</mark></p>', top=rtop("41% · 5 min left", ART_TITLE), prog=41), kb=True), [
 "The back is prefilled with the passage, so you only write the question. The front hint tells you what a good front does. A swap action (in the field's long-press menu) exchanges front and back for definition-style cards.",
 f"The source chip shows the link that will be kept: the article and paragraph. Save card gives {hap('Confirm')}, closes the sheet, and the card glyph pops in after the passage (bouncy spring). The card is due tomorrow and counts toward the new-card limit."])
S("Source & Reader", "R4", "Note (from a highlight)", sheet(f"""
<div class="sheetbody">
 <h4>New note</h4>
 <div class="quote rel">{P3a}<span class="src2">{ART_TITLE} · ¶3</span>{pin(1)}</div>
 <div class="fld"><label>Your note · Markdown</label><div class="box focus" style="min-height:84px">Spacing beats re-reading. Try it on the **Rust** topic<span class="caret"></span></div></div>
 <div class="sheetact"><span class="srcchip">{ic(I["library"])}Cognitive science</span>{btn("Save note")}</div>
</div>""", under=reader(f'<p><mark>{P3a}</mark>{P3b}</p>', top=rtop("30% · 6 min left", ART_TITLE), prog=30), kb=True), [
 f"The passage is quoted at the top in the reading serif. In the saved note it becomes a quote block with \"Back to the passage\". The body is Markdown with the keyboard up. A long note expands to the full editor (N1) by dragging the sheet up. Save gives {hap('Confirm')} and draws the dotted underline."])
S("Source & Reader", "R5", "Aa sheet", sheet(f"""
<div class="sheetbody" style="gap:12px">
 <div class="aa-row"><span>Font</span><div class="fontgrid"><span class="on" style="font-family:Literata,Georgia,serif">Literata</span><span style="font-family:'Source Serif 4',Georgia,serif">Source Serif</span><span style="font-family:Newsreader,Georgia,serif">Newsreader</span><span>Geist</span></div></div>
 <div class="aa-row rel"><span>Size</span><div class="sizer"><b>A−</b><div class="dets"><i></i><i></i><i></i><i class="on"></i><i></i><i></i><i></i><i></i></div><b>A+</b><span class="tnum" style="font-size:13px;text-align:right">18</span></div>{pin(1)}</div>
 <div class="aa-row"><span>Spacing</span><div class="ns-seg segf" role="tablist" style="grid-template-columns:repeat(3,1fr)"><span class="ns-seg__ind" style="width:calc(33.33% - 2px);transform:translateX(100%)"></span><button role="tab">Compact</button><button role="tab" aria-selected="true">Normal</button><button role="tab">Relaxed</button></div></div>
 <div class="aa-row"><span>Theme</span><div class="themegrid"><span class="on"><em style="background:linear-gradient(135deg,#FBFBF9 50%,#121212 50%);color:#888">Aa</em>Auto</span><span><em style="background:#FBFBF9;color:#1C1C1C">Aa</em>Light</span><span><em style="background:#F4ECD8;color:#3B2F22">Aa</em>Sepia</span><span><em style="background:#121212;color:#D9D6CF">Aa</em>Dark</span></div></div>
</div>""", under=reader(f'<p style="margin-top:6px">{P2}</p><p>{P3a}{P3b}</p>', top=rtop("30% · 6 min left", ART_TITLE), prog=30)).replace('<div class="scrim"></div>', '<div class="scrim" style="background:transparent"></div>'), [
 f"There's no dimming scrim behind this sheet, so the text behind it changes live and you see the effect as you adjust. Size detents give {hap('SegmentTick')}, with {hap('Reject')} at either end. Fonts and themes give {hap('ToggleOn')}. The reflow is anchored to the first visible paragraph, so the page doesn't jump."])
S("Source & Reader", "R6", "End of article → Explain it back", reader(f"""
 <p style="margin-top:6px">None of this asks for more time. It asks for a little less reading and a little more returning.</p>
 <div class="endblk rel"><span style="font-weight:500">Done. Explain it back in a few sentences?</span><div class="ta">In your own words, what was this about?</div><div style="display:flex;gap:8px"><span class="rbtn p">Save as note</span><span class="rbtn">Skip</span></div>{pin(1)}</div>
 <div class="endblk rel" style="margin-top:12px"><span style="color:var(--r-text2)">Turn this article into cards?</span><div style="display:flex;gap:8px"><span class="rbtn">Suggest cards with AI</span></div>{pin(2)}</div>
""", top=rtop("100%", ART_TITLE), prog=100), [
 f"Past 90%, the end block offers <b>Mark as done</b>. Tapping it ({hap('Confirm')}) collapses the block into one field. <b>Save as note</b> creates \"In my own words\", pinned first among the source's notes. <b>Skip</b> is honoured: Atlas doesn't ask again for this source.",
 "Once a source is Done, the end of the article offers the AI card flow (A1) as a quiet secondary block. It's the natural moment to make cards from the whole article."])
S("Source & Reader", "R7", "Opening while extracting", f"""
<div class="rdr">{rtop("", "")}{rprog(0)}<div class="rart">
 <div class="site">fieldnotes.example</div>
 <div class="skel" style="height:26px;width:90%;margin:6px 0 10px"></div><div class="skel" style="height:26px;width:60%;margin-bottom:22px"></div>
 <div class="col rel" style="align-items:center;gap:10px;margin:30px 0">{CONTOUR}<span style="font:400 13px/18px var(--font-sans);color:var(--r-text2)">Getting a clean copy from your laptop…</span>{pin(1)}</div>
 <div class="skel" style="width:100%;margin-bottom:10px"></div><div class="skel" style="width:94%;margin-bottom:10px"></div><div class="skel" style="width:97%;margin-bottom:10px"></div><div class="skel" style="width:70%"></div>
</div></div>""", [
 "If you open a source while its extraction is still running (usually 1–4 s), you see the site name, title-shaped skeletons and the contour loader after 400 ms. After 8 s without an answer, the source flips to pending and opens the web view, so you're never left waiting."])
WV = lambda info, url="fieldnotes.example/forgetting": f"""
<div class="wv"><div class="wtb">{ib("back")}<span class="u">{ic(I["globe"])}{url}</span>{ib("moon", "Page theme")}{ib("more")}</div>
<div class="page"><b>Why forgetting is part of learning</b><i style="width:92%"></i><i style="width:98%"></i><i style="width:76%"></i><div class="blocked">Ad blocked</div><i style="width:95%"></i><i style="width:88%"></i><i style="width:93%"></i><i style="width:60%"></i></div>
<div class="info rel">{info}</div></div>"""
WVT2 = lambda info, url="fieldnotes.example/forgetting", p="": f"""
<div class="wv"><div class="wtb">{ib("back")}<span class="u">{ic(I["globe"])}{url}</span><span class="rel"><button class="ib" aria-label="Page theme">{ic(I["moon"])}</button>{p}</span>{ib("more")}</div>
<div class="page"><b>Why forgetting is part of learning</b><i style="width:92%"></i><i style="width:98%"></i><i style="width:76%"></i><div class="blocked">Ad blocked</div><i style="width:95%"></i><i style="width:88%"></i><i style="width:93%"></i><i style="width:60%"></i></div>
<div class="info rel">{info}</div></div>"""
S("Source & Reader", "R8", "Pending → reading the original", WVT2(f"""
 <div class="l">{ic(I["clock"])}<span>You're reading the original page. Atlas will fetch a clean copy when your laptop is reachable. Highlights work once it's ready.</span></div>{pin(1)}""", p=pin(2)), [
 "This is the web-view fallback, with ad blocking on. The bottom info line explains why the Reader looks different and what Atlas is doing. Highlighting is off here, because that text can't be anchored to a passage. When the clean copy arrives, a snackbar offers \"Clean copy ready · Switch\". Atlas never switches by itself, so you don't lose your place.",
 f"The page follows the app theme, so in Geist dark it's darkened. The moon button switches this page to light (R13), remembered per site, with {hap('SegmentTick')}. Open in browser moved into ⋯ to keep the bar at three actions."])
S("Source & Reader", "R9", "Couldn't get a clean copy → original", WV(f"""
 <div class="l">{ic(I["alert"]).replace('<svg', '<svg style="color:var(--text-secondary)"')}<span>Couldn't get a clean copy of this page. You're reading the original.</span></div>
 <div class="btnrow">{btn("Try again", "secondary", "sm")}</div>{pin(1)}""", "news.example/2026/11/paywalled-story"), [
 f"A failed source opens in the same web view. The info line says what happened with no blame, and <b>Try again</b> sits right there. Retrying shows the contour loader in the button. On success, the Reader slides in; on another failure, the line updates with {hap('Reject')}."])
S("Source & Reader", "R10", "Offline, no copy on this phone yet", f"""
<div class="tb">{ib("back")}<span class="grow"></span>{ib("more")}</div>
<div class="aempty rel" style="padding-bottom:60px">{ic(I["wifioff"]).replace('<svg', '<svg style="width:32px;height:32px;color:var(--text-tertiary)"')}<h3>This page isn't on your phone yet</h3><p>It's saved, and Atlas will fetch a clean copy when you're online and your laptop is reachable.</p><div style="margin-top:6px">{btn("Copy link", "secondary")}</div>{pin(1)}</div>""", [
 "A pending source opened while offline has nothing to show: the clean copy doesn't exist yet, and the web view can't load. The screen says so plainly and offers the one useful action. Since every clean copy is stored on the phone as soon as it exists (O1), this screen only appears for a source that is genuinely still pending or failed while you're offline."])
S("Source & Reader", "R11", "Source menu", sheet(f"""
<div class="menulist rel">
 <div class="mi">{ic(I["folderin"])}Move to topic<span class="ns-meta">Cognitive science</span></div>
 <div class="mi">{ic(I["check"])}Mark as done</div>
 <div class="mi">{ic(I["cards"])}Suggest cards with AI</div>
 <div class="mi">{ic(I["msg"])}Summarize with AI</div>
 <div class="mi">{ic(I["pen"])}Explain it back</div>
 <hr>
 <div class="mi">{ic(I["ext"])}Open original</div>
 <div class="mi">{ic(I["refresh"])}Fetch clean copy again</div>
 <div class="mi">{ic(I["link"])}Copy link</div>
 <div class="mi">{ic(I["trash"])}Delete</div>{pin(1)}
</div>""", under=reader(f'<p style="margin-top:6px">{P1}</p>', top=rtop("12% · 8 min left", ART_TITLE), prog=12)), [
 "The ⋯ menu holds everything that isn't reading. Loop actions come first (move, done, the AI flows, explain), then rarer source tools. Delete acts at once and the source goes to Trash for 30 days, with an Undo snackbar; its notes and cards keep their quoted passages."])
S("Source & Reader", "R12", "Back to the passage (from review)", reader(f"""
 <p style="margin-top:6px">{P2}</p>
 <p><mark class="active">{P3a}</mark><span class="gl">{CARDG}</span>{P3b}</p>
 <p>The effort of remembering is the part that does the work.</p>
""", top=rtop("30% · 6 min left", ART_TITLE), prog=30, extra=f'<div class="backpill rel">{ic(I["back"])}Back to review{pin(1)}</div>'), [
 f"<b>View source</b> on a card's back pushes the Reader straight to the passage, which flares with the active fill and eases back over 1.2 s, with {hap('GestureEnd')} on landing. The floating pill (or system back) returns you to the same card with its answer still showing, ready to grade. Your reading position for this source isn't changed by the visit."])

# ================================================================== N / K · Notes & cards
S("Notes & cards", "N1", "Note editor", f"""
<div class="tb">{ib("back")}<span class="grow"></span><span class="ns-meta" style="font-size:13px;padding-right:6px">Saved</span>{ib("eye", "Preview")}{ib("more")}</div>
<div class="pad col rel" style="gap:14px;flex:1;padding-top:4px">
 <div style="font:600 22px/28px var(--font-sans);letter-spacing:-.3px">On spacing</div>
 <div class="quote rel">{P3a}<span class="src2" style="display:flex;gap:6px;align-items:center;color:var(--text-secondary)">{ic(I["book"]).replace('<svg', '<svg style="width:13px;height:13px"')}Back to the passage</span>{pin(1)}</div>
 <div style="font:400 15px/23px var(--font-mono);color:var(--text)">Spacing beats re-reading.<br><br>Try it on the **Rust** topic: review the borrow-checker cards just *before* they slip.<br><br>- interleave with lifetimes<span class="caret"></span></div>
 <span class="grow"></span>
 <div class="chips rel">{chip("Cognitive science", icon="library")}{chip("Why forgetting…", icon="book")}{pin(2)}</div>
</div>{kbd()}""", [
 "A plain Markdown editor in Geist Mono while editing (so the syntax is visible) and Geist in preview. There are no blocks and no toolbar beyond the keyboard. The quoted passage is fixed at the top and links back with one tap. Autosave shows \"Saved\" in the top bar.",
 "The footer shows where the note lives: its topic, and its source when it came from a highlight. Tapping the topic chip moves the note. Notes without a source are topic notes."])
S("Notes & cards", "N2", "Note · preview", f"""
<div class="tb">{ib("back")}<span class="grow"></span>{ib("pen", "Edit")}{ib("more")}</div>
<div class="pad col" style="gap:14px;padding-top:4px">
 <div style="font:600 22px/28px var(--font-sans);letter-spacing:-.3px">Questions to look into</div>
 <div style="font-size:15px;line-height:23px;display:grid;gap:10px">
  <p style="margin:0">Does <b>interleaving</b> help with concepts, or only with procedures?</p>
  <ul style="margin:0;padding-left:20px;display:grid;gap:4px;color:var(--text)"><li>Find the 2014 review</li><li>Compare with the testing effect</li></ul>
 </div>
 <div class="chips">{chip("Cognitive science", icon="library")}</div>
</div>""", [
 "Notes open in preview; tapping the text or the pen switches to editing at the tapped spot. Rendered Markdown covers headings, emphasis, lists, quotes, links and code. That's the whole formatting surface."])
S("Notes & cards", "K1", "Card editor", f"""
<div class="tb">{ib("x", "Close")}<span class="tbt">New card</span><span class="grow"></span>{btn("Save", "primary", "sm")}<span style="width:8px"></span></div>
<div class="pad col rel" style="gap:14px">
 <div class="fld"><label>Front</label><div class="box focus">Who first measured the forgetting curve, and how?<span class="caret"></span></div></div>
 <div class="fld"><label>Back</label><div class="box">Hermann Ebbinghaus, on himself, in the 1880s, by learning lists of nonsense syllables.</div></div>
 <div class="setrow rel" style="padding:0;min-height:44px">{ic(I["library"])}<span class="grow">Topic</span><span class="v">Cognitive science</span>{ic(I["chev"], "ch")}{pin(1)}</div>
 <div class="setrow" style="padding:0;min-height:44px">{ic(I["book"])}<span class="grow">Passage</span><span class="v">None · manual card</span></div>
</div>{kbd()}""", [
 "Manual cards (from + long-press or a topic's Cards tab) have the same two fields and a topic. A card made from a highlight shows its passage here with View source. Editing an existing card adds Reset progress and Delete to the ⋯ menu. Suspend and leech handling arrive in the next phase."])

# ================================================================== V · Review
S("Review", "V1", "Review hub", f"""
{topbar("Review", right=("chart",))}
<div class="scroll with-bar">
 {duepanel(24, "due today", "18 reviews · 6 new · about 6 min", p=pin(1))}
 {sec("By topic")}
 <div class="linkrow"><span class="grow">Cognitive science</span><span class="ns-meta tnum">12</span>{btn("Review", "ghost", "sm")}</div>
 <div class="linkrow"><span class="grow">Rust</span><span class="ns-meta tnum">8</span>{btn("Review", "ghost", "sm")}</div>
 <div class="linkrow"><span class="grow">Typography</span><span class="ns-meta tnum">4</span>{btn("Review", "ghost", "sm")}</div>
 {sec("Habit")}
 <div class="linkrow rel"><div class="streak"><span style="color:var(--text);font-weight:500">12-day streak</span><span class="weekdots"><i class="on"></i><i class="on"></i><i class="on"></i><i class="on"></i><i class="on"></i><i class="on"></i><i></i></span></div><span class="grow"></span>{ic(I["chev"], "ch")}{pin(2)}</div>
 <div class="linkrow rel"><span class="grow">New cards per day</span><div class="stepper"><b>−</b><span>10</span><b>+</b></div>{pin(3)}</div>
</div>{abar("review")}""", [
 "One queue across all topics, with the split between reviews and new cards stated plainly. Each topic can be reviewed on its own.",
 "The streak is one line and seven dots; today's dot fills once you review. One missed day in 7 is a grace day and the run carries on; after a longer gap it reads \"New run\", never \"lost\". The row and the chart button in the top bar open <b>Insights</b> (L1), which holds retention, the forecast, growth and the topic map, so the hub stays short.",
 f"<b>The only review setting</b> lives here, next to what it affects. The stepper gives {hap('SegmentTick')} per step, from 0 to 50. Lowering it never hides cards already in progress."], "review")
S("Review", "V2", "Review · nothing due", f"""
{topbar("Review", right=())}
<div class="scroll with-bar">
 <div class="aempty rel" style="flex:none;padding:40px 36px 24px">{mark("mk", 6)}<span class="hz"></span><h3>Nothing due</h3><p>Charted for today. 9 cards come due tomorrow.</p>{pin(1)}</div>
 {sec("Habit")}
 <div class="linkrow"><div class="streak"><span style="color:var(--text);font-weight:500">12-day streak</span><span class="weekdots"><i class="on"></i><i class="on"></i><i class="on"></i><i class="on"></i><i class="on"></i><i class="on"></i><i class="on"></i></span></div></div>
 <div class="linkrow"><span class="grow">New cards per day</span><div class="stepper"><b>−</b><span>10</span><b>+</b></div></div>
</div>{abar("review", due="")}""", [
 "There's no \"review ahead\" button: reviewing early weakens spacing and adds a decision. Tomorrow's count tells you what's coming. The Review tab drops its count when nothing is due."], "review")
S("Review", "V3", "Session · card front", f"""
<div class="rvtop rel">{ib("x", "End session")}<span class="cnt">7 of 24</span>{ib("undo", "Undo last grade")}{pin(1)}</div>
<div class="rvbar"><i style="width:29%"></i></div>
<div class="flash rel"><div class="ov"><span>Cognitive science</span><span>review</span></div><div class="q">What happens to forgetting each time you retrieve something just before you'd lose it?</div><span class="tapnote">Tap to show the answer</span>{pin(2)}</div>
<div class="revealbtn">{btn("Show answer", "secondary", "full")}</div>""", [
 f"A focused session with no bottom bar. The count and a thin progress line are at the top, with Undo for the last grade ({hap('ToggleOff')}). Close ends the session and keeps your progress; Today then reads \"17 left · Continue\".",
 f"Tap anywhere on the card, or Show answer, to reveal. The answer unfolds below the question (snappy, 250 ms) with {hap('SegmentTick')}. There's no flip animation: the question stays visible while you check yourself."])
S("Review", "V4", "Session · answer + grades", f"""
<div class="rvtop">{ib("x", "End session")}<span class="cnt">7 of 24</span>{ib("undo", "Undo last grade")}</div>
<div class="rvbar"><i style="width:29%"></i></div>
<div class="flash"><div class="ov"><span>Cognitive science</span><span>review</span></div><div class="q" style="font-size:19px;line-height:25px">What happens to forgetting each time you retrieve something just before you'd lose it?</div><div class="hr"></div><div class="a">The next forgetting happens more slowly.</div><div class="psg rel">{P3a}<div style="margin-top:8px"><span class="vs">{ic(I["book"])}View source</span></div>{pin(1)}</div></div>
<div class="grades rel"><span>Again<small>10m</small></span><span>Hard<small>2d</small></span><span class="good">Good<small>5d</small></span><span>Easy<small>12d</small></span>{pin(2)}</div>""", [
 "When a card came from a passage, its back shows the passage in the reading serif with <b>View source</b>, which jumps to it in the Reader (R12) and returns you here.",
 f"FSRS grades, each with its next interval. <b>Good</b> is filled because it's the honest default. Every grade gives the same light {hap('Confirm')}; Again isn't punished with a harsher buzz. The next card slides in from the right (snappy, 220 ms). On Mac, 1–4 grade and Space reveals."])
S("Review", "V5", "Session done", f"""
<div class="rvtop">{ib("x", "Close")}<span class="cnt"></span></div>
<div class="pad col rel" style="gap:18px;padding-top:30px;flex:1">
 {mark(sw=7, st="width:40px;height:44px")}
 <div><div style="font:600 28px/34px var(--font-sans);letter-spacing:-.5px">Charted for today.</div><div class="ns-meta tnum" style="font-size:14px;margin-top:4px">24 cards · 7 min · 9 due tomorrow</div></div>
 <div class="col rel" style="gap:14px">
  <div class="col" style="gap:7px"><div class="mini-topics" style="justify-content:space-between"><span style="color:var(--text)">Cognitive science</span><span>62% → 64%</span></div>{meter(64)}</div>
  <div class="col" style="gap:7px"><div class="mini-topics" style="justify-content:space-between"><span style="color:var(--text)">Rust</span><span>18% → 19%</span></div>{meter(19)}</div>
  <div class="col" style="gap:7px"><div class="mini-topics" style="justify-content:space-between"><span style="color:var(--text)">Typography</span><span>47%</span></div>{meter(47)}</div>{pin(1)}
 </div>
 <span class="grow"></span>
 {btn("Done", cls="full")}
</div>""", [
 f"The reward is seeing ground covered: each reviewed topic's meter fills from its old value to its new one, staggered 80 ms (snappy spring), with one {hap('Confirm')} as the first meter lands. There are no stars, confetti or accuracy percentages, because accuracy would make Again feel like failing."])
S("Review", "V6", "Review hub · large backlog", f"""
{topbar("Review", right=())}
<div class="scroll with-bar">
 {duepanel(136, "due", "from the last few days", "Review 50", extra='<span class="subt">Starts with the 50 most overdue · <u>review all 136</u></span>', p=pin(1))}
 {sec("By topic")}
 <div class="linkrow"><span class="grow">Cognitive science</span><span class="ns-meta tnum">71</span>{btn("Review", "ghost", "sm")}</div>
 <div class="linkrow"><span class="grow">Rust</span><span class="ns-meta tnum">48</span>{btn("Review", "ghost", "sm")}</div>
</div>{abar("review", due="136")}""", [
 "After time away, the hub offers a chunk instead of the whole pile. The 50 most overdue cards go first, which is what FSRS would prioritise anyway. No new cards are added while the backlog is over 100. Nothing is red, and the copy doesn't say \"overdue\"."], "review")

# ================================================================== A · AI (copy → paste)
STEPS3 = lambda n: '<div class="stepper3">' + '<span class="ln"></span>'.join(
    f'<span class="s {"on" if i == n else ("done" if i < n else "")}"><b>{"✓" if i < n else i}</b>{t}</span>' for i, t in [(1, "Copy"), (2, "Paste"), (3, "Review")]) + '</div>'
PROMPT = """You are helping me turn an article into spaced-repetition flashcards.

Rules:
- Write 8 cards. Each card tests one idea that matters…
- Front: a question I can answer from memory…
- Back: the answer, at most 40 words…
- Quote the single sentence it is based on…
- Output ONLY the cards, in exactly this format:

===CARD===
Q: <question>
A: <answer>
SOURCE: "<exact sentence>"
===END===

ARTICLE
Title: Why forgetting is part of learning"""
S("AI · copy and paste", "A1", "Suggest cards · 1 Copy the prompt", f"""
<div class="tb">{ib("x", "Close")}<span class="tbt">Suggest cards</span><span class="grow"></span></div>
{STEPS3(1)}
<div class="promptbox rel">{H.escape(PROMPT)}{pin(1)}</div>
<div class="pmeta">2,140 words of article · about 3,100 words in all</div>
<div class="pad col rel" style="gap:12px;margin-top:6px">
 <div class="linkrow" style="padding:0;min-height:40px"><span class="grow">How many cards</span><div class="ns-seg" style="display:inline-grid;grid-template-columns:repeat(3,44px)"><span class="ns-seg__ind" style="width:calc(33.33% - 2px);transform:translateX(100%)"></span><button>5</button><button aria-selected="true">8</button><button>12</button></div></div>
 {btn(ic(I["copy"]) + " Copy prompt", cls="full")}
 <p class="subt" style="margin:0;text-align:center">Paste it into any AI chat, then copy the whole reply and come back.</p>{pin(2)}
</div>""", [
 "Atlas builds the prompt from the clean copy: the rules, a strict output format, and the article itself. Long articles are trimmed to 12,000 words with a note in the prompt saying so. The preview is collapsed; tap to read it all.",
 f"Copy prompt gives {hap('ContextClick')} and moves straight to step 2. The \"How many cards\" choice is the flow's only option. Atlas doesn't name or deep-link a particular AI app; it says \"any AI chat\" and stays out of the way."])
S("AI · copy and paste", "A2", "Suggest cards · 2 Paste the reply", f"""
<div class="tb">{ib("back")}<span class="tbt">Suggest cards</span><span class="grow"></span></div>
{STEPS3(2)}
<div class="pastebox rel">===CARD===
Q: What happens to forgetting each time you retrieve something just before you'd lose it?
A: It slows down. The next forgetting takes longer, so reviews can be spaced further apart.
SOURCE: "Each time you retrieve something just before you'd lose it, the next forgetting happens more slowly."
===END===
===CARD===
Q: What did Ebbinghaus…{pin(1)}</div>
<div class="parsed rel"><span class="ck">{ic(I["check"])}</span><span class="grow">Read 8 cards · 7 linked to a passage</span>{pin(2)}</div>
<div class="pad">{btn("Review 8 suggestions", cls="full")}</div>
<p class="subt" style="margin:0 16px;text-align:center">Nothing is added until you keep it.</p>""", [
 "The step opens with a large <b>Paste reply</b> button. Atlas reads the clipboard only when you tap it, and Android shows its usual paste notice. You can also long-press the box and paste. Text outside the <code>===CARD===</code> blocks is ignored, so chats that add \"Here are your cards!\" still parse.",
 f"Parsing is instant and says what it found, including how many cards matched a passage in the article. {hap('Confirm')} when cards are read."])
S("AI · copy and paste", "A3", "Suggest cards · 3 Approve one by one", f"""
<div class="tb">{ib("x", "Close")}<span class="tbt">3 of 8</span><span class="grow"></span>{ib("undo", "Back one card")}</div>
{STEPS3(3)}
<div class="rel" style="flex:1;min-height:0;position:relative">
 <div class="suggest behind"></div>
 <div class="suggest rel" style="z-index:1"><span class="lab">Suggested card</span><div class="q">Why does the effort of remembering matter?</div><div class="a">Effortful retrieval is what strengthens memory; easy re-reading does much less.</div><div class="psg">The effort of remembering is the part that does the work.</div><span class="found">{ic(I["book"])}Matched passage · ¶5</span>{pin(1)}</div>
</div>
<div class="decide rel">{btn(ic(I["x"]) + " Discard", "secondary")}{btn(ic(I["pen"]), "ghost", extra='aria-label="Edit"')}{btn(ic(I["check"]) + " Keep")}{pin(2)}</div>""", [
 "One card at a time, the next one peeking behind it. Each shows the question, the answer, and the article sentence it came from. If that sentence was found in the clean copy, keeping the card also highlights the passage, so AI cards link back like any other card. If not, the label reads \"No matching passage\".",
 f"Keep, Discard or Edit (the fields become editable in place). You can swipe right to keep or left to discard: {hap('GestureThresholdActivate')} at the threshold, {hap('Confirm')} on keep, {hap('ToggleOff')} on discard. Undo steps back one card. Leaving keeps the rest on the source as \"5 suggestions waiting\"."])
S("AI · copy and paste", "A4", "Couldn't read the reply", f"""
<div class="tb">{ib("back")}<span class="tbt">Suggest cards</span><span class="grow"></span></div>
{STEPS3(2)}
<div class="pastebox">Sure! Here are some flashcards based on the article:

1. **What is the forgetting curve?**
   It shows how memory fades over time…</div>
<div class="pad col rel" style="gap:12px">
 {banner("alert", "Couldn't read cards from that reply. Check that the reply still has its <b>===CARD===</b> lines, or copy the prompt again.", btn("Copy prompt again", "secondary", "sm") + btn("Paste again", "ghost", "sm"))}
 <p class="subt" style="margin:0">Tip: some chats reformat answers as a list. Asking the chat to “use the exact format” usually fixes it.</p>{pin(1)}
</div>""", [
 f"Zero valid blocks gives this calm, specific error: what went wrong and the two fixes, with {hap('Reject')}. A partial parse isn't an error; it continues to step 3 with \"Read 6 cards · skipped 2 that were incomplete\"."])
S("AI · copy and paste", "A5", "AI summary on a source", reader(f"""
 <div class="site">fieldnotes.example · 9 min read · Done</div>
 <h1>{ART_TITLE}</h1>
 <div class="by">R. Okafor · 12 March 2026</div>
 <div class="summary rel"><div class="h"><span>Summary · from your AI chat</span><span>Edit · Replace</span></div><div class="b" style="-webkit-line-clamp:unset">Forgetting is how memory decides what to keep. Retrieving an idea just before you'd lose it slows the next forgetting, so reviews can space out over time.</div><div style="font-size:13.5px;line-height:20px;color:var(--r-text2)">• Memory keeps what it's asked for again<br>• Spaced retrieval beats re-reading<br>• Choose a few ideas and return on purpose</div>{pin(1)}</div>
""", top=rtop("0% · 9 min", ""), prog=0), [
 "Summarize with AI uses the same two steps (copy the prompt, paste the reply) with a summary format: 3–5 sentences plus key points. The result is stored on the source, not as a note, so your notes stay your own words. Expanded here; collapsed it shows 3 lines."])

# ================================================================== S · Search
S("Search", "S1", "Search", f"""
<div class="tb" style="gap:0">{ib("back")}<div class="sfield">{ic(I["search"])}<span>spacing<span class="caret"></span></span></div></div>
<div class="pad" style="padding:4px 16px 2px"><div class="chips">{chip("All", "chip-sel")}{chip("Sources")}{chip("Notes")}{chip("Cards")}</div></div>
<div class="scroll res">
 {sec("Sources")}
 <div class="rel">{src("How <mark>spacing</mark> works in the brain", ["memory.example", "Cognitive science"], 3)}{pin(1)}</div>
 {sec("Notes")}
 <div class="note"><span class="t">On <mark>spacing</mark></span><span class="x"><mark>Spacing</mark> beats re-reading. Try it on the Rust topic…</span><span class="m">Cognitive science</span></div>
 {sec("Cards")}
 <div class="crd"><div class="tx"><span class="f">Why does <mark>spaced</mark> retrieval beat re-reading?</span><span class="b">Effortful retrieval strengthens memory…</span></div><span class="due">in 3 d</span></div>
 <div class="pad rel" style="padding-top:14px"><span class="subt">Searching inside article text arrives in the next phase.</span>{pin(2)}</div>
</div>""", [
 "One field across source titles, notes (title and body) and cards (front and back). Results are grouped by kind, with a filter chip row. Matching words are underlined, not coloured, which keeps the screen monochrome. Results come from the local cache, so search works offline and updates as you type.",
 "Full-text search inside article content is a next-phase feature. Saying so here sets expectations instead of returning silent misses."])
S("Search", "S2", "Search · no matches", f"""
<div class="tb" style="gap:0">{ib("back")}<div class="sfield">{ic(I["search"])}<span>zettelkasten<span class="caret"></span></span></div></div>
<div class="aempty rel" style="padding-bottom:120px"><h3>No matches for “zettelkasten”</h3><p>Atlas searched titles, notes and cards.</p><div style="margin-top:6px">{btn("Save a link about it", "secondary")}</div>{pin(1)}</div>""", [
 "It says what was searched, so a miss isn't confusing, and offers the loop's next step: capture."])

# ================================================================== X · Settings
S("Settings", "X1", "Settings", f"""
{topbar("Settings", left="back", right=(), large=False)}
<div class="scroll">
 {sec("Account")}
 {setrow("user", "m@example.com", "Signed in", chev=False)}
 {sec("Appearance")}
 {setrow("contrast", "App theme", "System")}
 {setrow("type", "Reading defaults", "Literata · 18 · Auto")}
 {sec("Capture")}
 <div class="rel">{setrow("laptop", "Laptop server", "Reachable")}{pin(1)}</div>
 {setrow("download", "Offline library", "530 on this phone")}
 {setrow("shield", "Block ads in original pages", extra=sw(True), chev=False)}
 {sec("Review")}
 {setrow("cards", "New cards per day", "10")}
 {sec("Your data")}
 {setrow("download", "Export", "Next phase")}
 {setrow("upload", "Import Anki deck", "Later")}
 {setrow("trash", "Trash", "3 items")}
 <div class="setrow" style="color:var(--danger)"><span class="grow">Sign out</span></div>
</div>""", [
 "Settings is short on purpose. App theme offers System, Geist dark or Geist light (Atlas has no other palette). Reading defaults opens the same controls as the Aa sheet. Offline library (O1) shows what's stored on the phone. The ad-block switch covers the web-view fallback; its dark/light choice is a per-site button on the web view itself, not a setting. The only review setting appears here as well as in the Review hub."])
S("Settings", "X2", "Laptop server", sheet(f"""
<div class="sheetbody">
 <h4>Laptop server</h4>
 <div class="srvcard rel"><span class="ic">{ic(I["laptop"])}</span><div class="grow"><div style="font-weight:500">Away</div><div class="subt">Last reached 2 h ago · 2 sources waiting</div></div>{pin(1)}</div>
 <div class="fld"><label>Address</label><div class="box" style="font-family:var(--font-mono);font-size:13.5px">http://192.168.1.20:8787</div></div>
 <div class="btnrow">{btn("Check now", "secondary")}{btn("Done")}</div>
 <p class="subt rel" style="margin:0">Atlas tries again when you open the app, when your network changes, and every 15 minutes while something is waiting. Links always save, whether or not the laptop is reachable.{pin(2)}</p>
</div>""", under=f'{topbar("Settings", left="back", right=(), large=False)}'), [
 "This sheet is reached from Today's status line and from Settings. \"Away\" is a neutral word: the laptop may simply be closed. Check now shows the contour loader and either \"Reachable\" (with the waiting sources starting at once) or \"Still away\". There's no red anywhere.",
 "The retry rules are stated in one sentence, so you trust that pending sources will resolve without babysitting them."])
S("Settings", "X3", "Trash", f"""
{topbar("Trash", "Kept for 30 days", left="back", right=())}
<div class="scroll">
 {src("Notes on note-taking apps", ["Deleted 2 days ago", "28 days left"], 5, cls="dim")}
 {src("A very long thread about productivity", ["Deleted 9 days ago", "21 days left"], 6, cls="dim")}
 <div class="note"><span class="t" style="color:var(--text-secondary)">Draft: reading list</span><span class="m">Note · deleted 12 days ago</span></div>
 <div class="pad rel" style="padding-top:18px">{btn("Empty Trash", "destructive", "full")}{pin(1)}</div>
</div>""", [
 "Tap an item to Restore it to where it was. <b>Empty Trash</b> is one of the few actions with no undo, so, as in Northstar, it is the one place Atlas asks for confirmation."])

# ================================================================== Z · Next phase
S("Next phase", "Z1", "Topic overview · mastery", f"""
<div class="tb">{ib("back")}<span class="grow"></span>{ib("more")}</div>
<div class="pad col rel" style="gap:16px;padding-top:0">
 <h2 style="margin:0;font:600 28px/34px var(--font-sans);letter-spacing:-.5px">Cognitive science</h2>
 <div class="mastery"><span class="big">62%</span><span class="ns-meta" style="font-size:13.5px;padding-bottom:4px">charted · 53 of 86 cards mature</span></div>
 {meter(62)}
 <div class="col" style="gap:8px"><span class="ns-meta" style="font-size:12.5px;letter-spacing:.8px;text-transform:uppercase;font-weight:600">Due over the next 7 days</span><div class="chart7"><div class="t"><i style="height:62px"></i>Sa</div><div><i style="height:30px"></i>Su</div><div><i style="height:18px"></i>Mo</div><div><i style="height:44px"></i>Tu</div><div><i style="height:12px"></i>We</div><div><i style="height:26px"></i>Th</div><div><i style="height:20px"></i>Fr</div></div></div>
 <div class="grid2" style="display:grid;grid-template-columns:1fr 1fr;gap:8px">
  <div class="panel" style="margin:0;padding:12px;gap:2px"><span class="ns-meta" style="font-size:12.5px">Retention</span><b style="font:600 22px/28px var(--font-sans)">91%</b></div>
  <div class="panel" style="margin:0;padding:12px;gap:2px"><span class="ns-meta" style="font-size:12.5px">Highlights</span><b style="font:600 22px/28px var(--font-sans)">38</b></div>
 </div>{pin(1)}
</div>""", [
 "The fuller topic overview: the mastery figure (the share of mature cards), the 7-day forecast, retention, and an entry to the topic's highlights. It replaces the compact header when you tap the meter. These light stats also appear across all topics in the Review hub."], nextphase=True)
S("Next phase", "Z2", "Cloze from a highlight", f"""
<div class="tb">{ib("x", "Close")}<span class="tbt">Make cloze card</span><span class="grow"></span>{btn("Save", "primary", "sm")}<span style="width:8px"></span></div>
<p class="subt pad" style="margin:0">Tap the words to hide. Each hidden group becomes one card.</p>
<div class="cloze rel">Each time you <span class="w b">retrieve</span> something just before you'd lose it, the next <span class="w b">forgetting</span> happens more <span class="w">slowly</span>.{pin(1)}</div>
<div class="pad"><span class="ns-meta" style="font-size:13px">2 cards · from Why forgetting… ¶3</span></div>""", [
 f"A Make cloze option is added to the Card action in the selection menu. Tap words to blank them ({hap('SegmentTick')} each); tap again to restore. Hidden words render as solid ink bars in review, revealed on Show answer."], nextphase=True)
S("Next phase", "Z3", "Highlights in a source", f"""
{topbar("Highlights", f"{ART_TITLE} · 3", left="back", right=(), large=False)}
<div class="scroll">
 <div class="note rel"><span class="q" style="-webkit-line-clamp:3">{P3a}</span><span class="m">¶3 · note · card</span>{pin(1)}</div><div class="divl"></div>
 <div class="note"><span class="q" style="-webkit-line-clamp:3">{P4b}</span><span class="m">¶6 · card</span></div><div class="divl"></div>
 <div class="note"><span class="q" style="-webkit-line-clamp:3">The effort of remembering is the part that does the work.</span><span class="m">¶5 · highlight</span></div>
</div>""", [
 "Opened from the \"3 highlights\" count in the Reader's top bar (or for a whole topic from its overview). Each passage shows what it became; tapping it jumps to the passage, with the same pulse as View source. \"Passage moved\" items appear here if a re-extraction couldn't re-find them."], nextphase=True)
S("Next phase", "Z4", "Widget and daily reminder", f"""
<div class="homebg"></div>
<div class="widget rel">{mark("mk", 7)}<div><b>24</b><br><span>cards due · 6 min</span></div>{pin(1)}</div>
<div class="notif rel"><div class="h">{mark(sw=10, st="width:14px;height:15px")}Atlas · 8:30</div><b>24 cards due</b><span style="font-size:13.5px;color:#a1a1a1">About 6 minutes. Cognitive science has the most.</span><div class="acts"><span>Start review</span><span>Later</span></div>{pin(2)}</div>""", [
 "The home-screen widget shows the due count on the Survey A mark. As the day's reviews get done, its contour line rises up the A. It's the live counterpart of Northstar's filling ring. Tap opens the session directly.",
 "One daily reminder at a time you choose (off by default). It is never repeated, and it isn't sent when nothing is due. \"Later\" snoozes it once by 2 hours."], nextphase=True)

# ------------------------------------------------------------------ v4 additions: offline library, web view theme, Insights
exec(open(f"{HERE}/insights_screens.py").read())

# ------------------------------------------------------------------ page
def frame(body, nav):
    status = '<div class="sb tnum"><span>9:41</span><span class="sbr"><i></i><i></i><b></b></span></div>'
    return f'<div class="phone" data-theme="geist-dark"><div class="scr">{status}<div class="body">{body}</div><div class="gest"><i></i></div></div></div>'
groups = []
for g, *_ in SCREENS:
    if g not in groups: groups.append(g)
ORDER = ["Account & first run", "Today", "Topics", "Inbox", "Capture", "Offline library", "Source & Reader", "Notes & cards", "Review", "Insights", "AI · copy and paste", "Search", "Settings", "Next phase"]
groups.sort(key=lambda g: ORDER.index(g) if g in ORDER else 99)
slug = lambda s: re.sub(r"[^a-z0-9]+", "-", s.lower()).strip("-")
out = []
for g in groups:
    items = [s for s in SCREENS if s[0] == g]
    out.append(f'<section class="grp-sec" id="{slug(g)}"><h2 class="gh">{g}</h2>')
    for _, sid, title, body, nav, notes, nxt in items:
        li = "".join(f"<li><b class='pn'>{i+1}</b><span>{n}</span></li>" for i, n in enumerate(notes))
        tag = '<span class="tag-next">Next phase</span>' if nxt else ""
        out.append(f'<article class="scard" id="s-{sid.lower()}"><div class="pw">{frame(body, nav)}</div><div class="notes-col"><div class="sid">{sid}</div><h3>{title}{tag}</h3><ol>{li}</ol></div></article>')
    out.append("</section>")
toc = "".join(f'<a href="#{slug(g)}">{g} <span>{sum(1 for s in SCREENS if s[0]==g)}</span></a>' for g in groups)
DOCS = open(f"{HERE}/stage2_docs.html").read().replace("__ABAR__", abar("today"))
html_out = f"""<title>Atlas Structure and Screens</title>
<meta name="claude:viewport-fit-sides" content="cover">
<link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Geist:wght@400;500;600&family=Geist+Mono:wght@500&family=Literata:ital,opsz,wght@0,7..72,400;0,7..72,600;1,7..72,400&family=Source+Serif+4:opsz,wght@8..60,400&family=Newsreader:opsz,wght@6..72,400&display=swap">
<style>
{TOK}
{BUN}
{NSPAGE}
{ATLAS}
</style>
<header class="top">
 <div class="brand">{mark(sw=8)}atlas</div>
 <h1>Structure, flows and Android screens</h1>
 <p class="lede">Stage 2 of the Atlas design. The information architecture, the key flows, and all {len(SCREENS)} Android screens in the inventory with their empty, loading, offline, pending and error states. Screens are drawn with Northstar's own tokens and components on the Geist palette, with no accent. Pink pins match the notes beside each screen; <span class="hap">⟡ haptic</span> labels mark where the phone vibrates.</p>
 <div class="ctrls"><div class="tg" role="group" aria-label="Theme"><button id="t-dark" aria-pressed="true">Geist dark</button><button id="t-light" aria-pressed="false">Geist light</button></div><div class="tg" role="group" aria-label="Annotations"><button id="pins" aria-pressed="true">Pins on</button></div></div>
 <nav class="toc"><a href="#ia">Information architecture</a><a href="#flows">Key flows</a>{toc}</nav>
</header>
{DOCS}
<main>{''.join(out)}</main>
<script>
function theme(l){{document.querySelectorAll('.phone').forEach(function(p){{p.setAttribute('data-theme',l?'geist-light':'geist-dark')}});document.getElementById('t-dark').setAttribute('aria-pressed',!l);document.getElementById('t-light').setAttribute('aria-pressed',l);try{{localStorage.setItem('atlas-theme',l?'l':'d')}}catch(e){{}}}}
document.getElementById('t-dark').onclick=function(){{theme(false)}};document.getElementById('t-light').onclick=function(){{theme(true)}};
var pb=document.getElementById('pins');pb.onclick=function(){{var on=pb.getAttribute('aria-pressed')!=='true';pb.setAttribute('aria-pressed',on);pb.textContent=on?'Pins on':'Pins off';document.body.classList.toggle('nopins',!on)}};
document.querySelectorAll('.anav').forEach(function(n){{var bs=n.querySelectorAll('button'),ind=n.querySelector('.ind');bs.forEach(function(b,i){{b.addEventListener('click',function(){{bs.forEach(function(x){{x.setAttribute('aria-current','false')}});b.setAttribute('aria-current','page');ind.style.transform='translateX('+(i*100)+'%)'}})}})}});
try{{if(localStorage.getItem('atlas-theme')==='l')theme(true)}}catch(e){{}}
</script>
"""
os.makedirs(f"{ROOT}/site", exist_ok=True)
open(f"{ROOT}/site/stage-2.html", "w").write(html_out)
print(len(SCREENS), "screens,", len(html_out) // 1024, "KB")
