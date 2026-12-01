# Appended screens for stage 2 v4: offline library (O), web view light (R13), Monday recap (T5), Insights (L).
# exec'd inside build_stage2.py so it shares its helpers.

# ---------- chart helpers (monochrome: text = primary series, text-tertiary = secondary) ----------
def _pts(vals, w, h, lo, hi, x0=0, y0=0):
    n = len(vals)
    return [(x0 + i * w / (n - 1), y0 + h - (v - lo) / (hi - lo) * h) for i, v in enumerate(vals)]
def _path(pts): return "M" + " L".join(f"{x:.1f} {y:.1f}" for x, y in pts)
def grid(w, ys, x0=0): return "".join(f'<line x1="{x0}" x2="{w}" y1="{y}" y2="{y}" stroke="var(--line)" stroke-width="1"/>' for y in ys)

def growth_chart(learned, matured, labels=("12 wk ago", "now")):
    W, H, top = 300, 120, 8
    hi = max(learned) * 1.08
    pl, pm = _pts(learned, 248, H - top, 0, hi, 0, top), _pts(matured, 248, H - top, 0, hi, 0, top)
    area = _path(pm) + f" L{pm[-1][0]:.1f} {H} L0 {H} Z"
    return (f'<svg class="ch" viewBox="0 0 {W} {H + 16}" role="img" aria-label="Cards learned and matured, cumulative, last 12 weeks">'
            f'{grid(248, [top, top + (H - top) / 2, H])}'
            f'<path d="{area}" fill="var(--text)" opacity=".10"/>'
            f'<path d="{_path(pl)}" fill="none" stroke="var(--text-tertiary)" stroke-width="2" stroke-linejoin="round" stroke-linecap="round"/>'
            f'<path d="{_path(pm)}" fill="none" stroke="var(--text)" stroke-width="2" stroke-linejoin="round" stroke-linecap="round"/>'
            f'<circle cx="{pl[-1][0]}" cy="{pl[-1][1]}" r="4" fill="var(--text-tertiary)" stroke="var(--surface)" stroke-width="2"/>'
            f'<circle cx="{pm[-1][0]}" cy="{pm[-1][1]}" r="4" fill="var(--text)" stroke="var(--surface)" stroke-width="2"/>'
            f'<text class="v2" x="256" y="{pl[-1][1] + 4}">{learned[-1]}</text><text x="256" y="{pl[-1][1] + 16}">learned</text>'
            f'<text class="v" x="256" y="{pm[-1][1] + 4}">{matured[-1]}</text><text x="256" y="{pm[-1][1] + 16}">matured</text>'
            f'<text x="0" y="{H + 14}">{labels[0]}</text><text x="248" y="{H + 14}" text-anchor="end">{labels[1]}</text></svg>')

def retention_chart(vals):
    W, H, top, lo, hi = 300, 80, 6, 70, 100
    p = _pts(vals, 262, H - top, lo, hi, 0, top)
    return (f'<svg class="ch" viewBox="0 0 {W} {H + 16}" role="img" aria-label="Retention, 7-day rolling, last 30 days">'
            f'{grid(262, [top, H])}<text x="268" y="{top + 4}">100%</text><text x="268" y="{H + 3}">70%</text>'
            f'<path d="{_path(p)}" fill="none" stroke="var(--text)" stroke-width="2" stroke-linejoin="round" stroke-linecap="round"/>'
            f'<circle cx="{p[-1][0]}" cy="{p[-1][1]}" r="4" fill="var(--text)" stroke="var(--surface)" stroke-width="2"/>'
            f'<text x="0" y="{H + 14}">30 days ago</text><text x="262" y="{H + 14}" text-anchor="end">today</text></svg>')

def f7(vals, days=("Sa", "Su", "Mo", "Tu", "We", "Th", "Fr"), unit=72, hl=0):
    m = max(vals) or 1
    return '<div class="f7">' + "".join(
        f'<div class="{"t" if i == hl else ""}"><em>{v}</em><i style="height:{max(3, round(v / m * unit))}px"></i>{d}</div>'
        for i, (v, d) in enumerate(zip(vals, days))) + "</div>"

def dgrid(states):
    """states: 35 chars, oldest first. o=reviewed, f=nothing due, g=grace, m=missed, T=today reviewed, t=today not yet, .=future"""
    cls = {"o": "on", "f": "free", "g": "grace", "m": "", "T": "on today", "t": "today", ".": "fut"}
    head = "".join(f"<b>{d}</b>" for d in ("Su", "Mo", "Tu", "We", "Th", "Fr", "Sa"))
    return f'<div class="dgrid" aria-label="Last 5 weeks">{head}' + "".join(f'<i class="{cls[s]}"></i>' for s in states) + "</div>"

def contour_lines(x, y, w, h, m, step=6):
    out, yy = [], y + h - 3
    stop = y + h * (1 - m)
    k = 0
    while yy > stop:
        a = 1.6 if k % 2 else -1.6
        out.append(f'<path d="M{x - 2} {yy:.1f} Q{x + w * .25:.1f} {yy + a:.1f} {x + w * .5:.1f} {yy:.1f} T{x + w + 2} {yy:.1f}"/>')
        yy -= step; k += 1
    return "".join(out)

TOPICS_MAP = [  # name, cards, mastery, (x, y, w, h)
    ("Cognitive science", 86, .64, (0, 0, 162, 150)),
    ("Rust", 72, .30, (166, 0, 134, 150)),
    ("Typography", 38, .47, (0, 154, 118, 70)),
    ("Statistics", 24, .12, (122, 154, 92, 70)),
    ("Japanese", 0, 0, (218, 154, 82, 70)),
]
def topic_map(p=""):
    defs, body = [], []
    for i, (n, c, m, (x, y, w, h)) in enumerate(TOPICS_MAP):
        if c == 0:
            body.append(f'<rect x="{x + .5}" y="{y + .5}" width="{w - 1}" height="{h - 1}" rx="10" fill="none" stroke="var(--line-strong)" stroke-dasharray="4 4"/>'
                        f'<text x="{x + 10}" y="{y + 20}" style="fill:var(--text-secondary);font-weight:500;font-size:12px">{n}</text><text x="{x + 10}" y="{y + 35}">Uncharted</text>')
            continue
        defs.append(f'<clipPath id="tm{i}"><rect x="{x}" y="{y}" width="{w}" height="{h}" rx="10"/></clipPath>')
        big = w > 120 and h > 100
        body.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="10" fill="var(--overlay)" opacity=".55"/>'
                    f'<g clip-path="url(#tm{i})" fill="none" stroke="var(--text)" stroke-width="1.2" opacity=".55">{contour_lines(x, y, w, h, m)}</g>'
                    f'<rect x="{x + .5}" y="{y + .5}" width="{w - 1}" height="{h - 1}" rx="10" fill="none" stroke="var(--line-strong)"/>'
                    f'<text x="{x + 10}" y="{y + 20}" style="fill:var(--text);font-weight:600;font-size:{13 if big else 12}px">{n}</text>'
                    f'<text x="{x + 10}" y="{y + 35}">{round(m * 100)}% charted{f" · {c} cards" if big else ""}</text>')
    return (f'<svg class="ch" viewBox="0 0 300 224" role="img" aria-label="Topic map: each topic sized by cards, filled by mastery">'
            f'<defs>{"".join(defs)}</defs>{"".join(body)}</svg>')

def ins(h, body, right="", p=""):
    return f'<div class="ins rel"><div class="h"><span>{h}</span>{f"<small>{right}</small>" if right else ""}</div>{body}{p}</div>'

INS_TOP = lambda: topbar("Insights", left="back", right=())
LEARNED = [40, 62, 85, 110, 140, 171, 205, 236, 270, 318, 365, 412]
MATURED = [0, 4, 10, 18, 28, 41, 57, 76, 98, 124, 155, 188]
RET = [88, 87, 89, 90, 88, 86, 87, 89, 91, 90, 92, 91, 89, 88, 90, 91, 90, 89, 87, 88, 90, 91, 92, 90, 89, 90, 91, 90, 89, 90]
STREAK_STATES = "ooooooo" + "ooommoo" + "ooofooo" + "oogoooo" + "ooooooT"  # 23-day run since day 13

def streak_card(n, line, longest, states, p=""):
    return ins("Streak", f'<div class="numrow"><span class="num">{n}</span><span>{line}</span></div>{dgrid(states)}'
               f'<div class="lg"><span><i class="dot"></i>reviewed</span><span><i class="ring"></i>grace day</span><span style="margin-left:auto">{longest}</span></div>', p=p)

# ================================================================== O · Offline library
S("Offline library", "O1", "Offline library · saving", f"""
{topbar("Offline library", left="back", right=(), large=False)}
<div class="scroll">
 <div class="panel rel" style="gap:10px"><div class="row"><span class="big">412</span><div class="col grow" style="gap:2px"><span style="font-weight:500">of 530 sources on this phone</span><span class="lbl">Saving the rest in the background</span></div></div>{meter(78)}{pin(1)}</div>
 {sec("Not on this phone yet")}
 <div class="olist rel">
  <div class="linkrow">{ic(I["download"])}<span class="grow">Downloading</span><span class="ns-meta tnum">96</span></div>
  <div class="linkrow">{ic(I["clock"])}<span class="grow">Waiting for laptop</span><span class="ns-meta tnum">18</span>{ic(I["chev"], "ch")}</div>
  <div class="linkrow">{ic(I["globe"])}<span class="grow">Original only</span><span class="ns-meta tnum">4</span>{ic(I["chev"], "ch")}</div>{pin(2)}
 </div>
 {sec("Storage")}
 <div class="linkrow"><span class="grow">Text</span><span class="ns-meta tnum">38 MB</span></div>
 <div class="linkrow"><span class="grow">Images</span><span class="ns-meta tnum">448 MB</span></div>
 <p class="subt pad rel" style="margin:0">Images for older sources download on Wi-Fi. Text downloads on any network. Atlas never removes a saved copy to make room.{pin(3)}</p>
</div>""", [
 "Settings → Offline library. One number answers \"can I read everything offline?\" The meter is the charted meter used everywhere else. While sources are still downloading, the subtitle says so in plain words; there's no percentage spinner or notification.",
 "Only what isn't on the phone gets a row, so the screen shrinks to nothing as the backfill finishes. Waiting for laptop opens the Laptop server sheet (X2). Original only lists the failed sources, each with Try again. They are also retried automatically after 1, 3 and 7 days.",
 "The network rule is stated rather than offered as a setting. New saves download their images at once on any network; only the bulk backfill of older sources waits for Wi-Fi. Below 500 MB free, this line changes to \"Images paused: your phone is almost full. Text is still saving.\""])
S("Offline library", "O2", "Offline library · all on this phone", f"""
{topbar("Offline library", left="back", right=(), large=False)}
<div class="scroll">
 <div class="panel rel" style="gap:12px"><div class="row" style="gap:12px">{mark(sw=7, st="width:30px;height:33px;flex:none")}<div class="col" style="gap:2px"><span style="font-weight:600;font-size:17px">All 530 sources are on this phone.</span><span class="lbl">Readable without a network or your laptop</span></div></div>{meter(100)}{pin(1)}</div>
 {sec("Storage")}
 <div class="linkrow"><span class="grow">Text</span><span class="ns-meta tnum">41 MB</span></div>
 <div class="linkrow"><span class="grow">Images</span><span class="ns-meta tnum">602 MB</span></div>
 <div class="linkrow"><span class="grow">Last checked</span><span class="ns-meta">2 min ago</span></div>
</div>""", [
 "The finished state is a sentence, not a badge. Atlas re-checks on every launch for sources without a local copy (new saves, sources from the Mac, imports) and queues them quietly, so this screen stays true without you doing anything."])
S("Offline library", "O3", "Today · while the backfill runs", f"""
{TODAY_HEAD(extra='<div class="status-line rel"><span class="dot on"></span><span>Saving your library for offline · 412 of 530</span>' + pin(1) + '</div>')}
<div class="scroll with-bar">
 {duepanel(24, "cards due", "about 6 min")}
 {sec("Continue reading")}
 {src(ART_TITLE, ["fieldnotes.example", "6 min left"], 0, 38)}
 {src("Ownership in practice", ["rust-notes.dev", st("Downloading", "", "download")], 1, cls="unread")}
</div>{abar("today")}""", [
 "The first launch after the offline library ships starts the backfill: Continue reading first, then everything else, newest first, 10 at a time. Today shows one neutral line (grey dot, not the info ring) only while it runs, and the line fades when it's done. Tapping it opens O1. A source still downloading shows a quiet Downloading chip; once stored, the chip disappears, because \"on this phone\" is the normal case."], "today")

# ================================================================== R13 · web view light
WVT = lambda info, light=False, url="fieldnotes.example/forgetting", p="": f"""
<div class="wv {'lightpage' if light else 'darkpage'}"><div class="wtb">{ib("back")}<span class="u">{ic(I["globe"])}{url}</span><span class="rel"><button class="ib on" aria-label="Page theme: {'light' if light else 'dark'}">{ic(I["sun" if light else "moon"])}</button>{p}</span>{ib("more")}</div>
<div class="page"><b>Why forgetting is part of learning</b><i style="width:92%"></i><i style="width:98%"></i><i style="width:76%"></i><div class="blocked">Ad blocked</div><i style="width:95%"></i><i style="width:88%"></i><i style="width:93%"></i><i style="width:60%"></i></div>
<div class="info rel">{info}</div></div>"""
S("Source & Reader", "R13", "Original page · switched to light", WVT(f"""
 <div class="l">{ic(I["sun"])}<span>Light for fieldnotes.example. Atlas will remember this for the site.</span></div>""", True, p=pin(1)), [
 f"The theme button switches this page between dark and light, cross-fading over 200 ms behind a snapshot so there's no white flash, with {hap('SegmentTick')}. The choice is remembered per site, because some sites break when they're force-darkened and you only want to fix that once. By default the web view follows the app theme: Android's algorithmic darkening in dark, with prefers-color-scheme set so sites that have their own dark styles use them. A one-line confirmation replaces the info line for 3 s. At build time this ports Kiln's existing dark/light web view."])

# ================================================================== T5 · Monday recap line
S("Today", "T5", "Today · Monday recap line", f"""
{TODAY_HEAD("Monday 16 November", extra='<div class="linkrow rel" style="min-height:40px;padding-top:0;padding-bottom:10px;margin-top:-6px"><span class="grow" style="font-size:14px;color:var(--text-secondary)">Last week: 3 sources finished · 24 cards learned</span>' + ic(I["chev"], "ch") + pin(1) + '</div>')}
<div class="scroll with-bar">
 {duepanel(18, "cards due", "about 5 min")}
 {sec("Continue reading")}
 {src("The borrow checker, explained with pictures", ["rust-notes.dev", "11 min left"], 1, 15)}
</div>{abar("today", due="18")}""", [
 "On Mondays only, one line under the date recaps the week that ended, using the same two facts as the Insights recap. It's a row, not a card or a banner, and it goes away once you open it or when Monday ends. A quiet week shows nothing here, so the line never reports an absence."], "today")

# ================================================================== L · Insights
S("Insights", "L1", "Insights", f"""
{INS_TOP()}
<div class="scroll">
 {ins("This week", '<div class="recap">You finished 3 sources and learned 24 new cards in Rust this week.</div><div class="cap">Rust is now 30% charted.</div>', "9–15 Nov", p=pin(1))}
 {streak_card("23", "days in a row", "Longest: 41 days", STREAK_STATES, p=pin(2))}
 {ins("Knowledge growth", '<div class="lg"><span><i></i>Matured</span><span><i class="b"></i>Learned</span></div>' + growth_chart(LEARNED, MATURED) + '<span class="tbl">Show as table</span>', "12 weeks", p=pin(3))}
</div>""", [
 "The page opens on the warmest thing: a recap of the week in one or two sentences, built from templates on the phone. It picks at most two facts (finishes and new cards first, then a topic crossing a 10% step, then a streak milestone) and never mentions misses, drops or comparisons.",
 "The streak counts days you reviewed <b>or</b> had nothing due, so an empty queue never ends a run. One missed day in any 7 is bridged automatically and drawn as a ring (a grace day). Longest run sits beside it so a new run never erases what came before. Days run 04:00 to 04:00.",
 f"Both lines are cumulative and only ever rise: <b>learned</b> counts cards that passed their first review, <b>matured</b> counts cards that ever reached a 21-day interval. Matured is the filled area because it's the deeper ground. Legend plus end labels, so the two lines never rely on shade alone. Drag across the chart for a crosshair with {hap('SegmentTick')} per week. Charts draw in once a day (400 ms trace)."], "review")
S("Insights", "L2", "Insights · retention, forecast, reading", f"""
{INS_TOP()}
<div class="scroll">
 {ins("Retention", '<div class="numrow"><span class="num">90%</span><span>remembered, last 30 days</span></div>' + retention_chart(RET) + '<div class="cap">Atlas aims for about 90%. Higher just means reviews could be further apart.</div>', p=pin(1))}
 {ins("Next 7 days", f7([24, 9, 18, 31, 12, 15, 20]) + '<div class="cap">Reviews due each day, plus up to 10 new cards.</div>', p=pin(2))}
 {ins("Reading", '<div class="numrow"><span class="num">4 h 10 min</span><span>in the last 4 weeks</span></div>' + f7([1, 2, 0, 3, 2, 1, 4, 3], ("21 Sep", "", "", "", "", "", "", "this wk"), 48, hl=7) + '<div class="cap">Sources finished each week</div>', p=pin(3))}
</div>""", [
 "Retention is a 7-day rolling line over 30 days with no target line, grade or colour change. The caption explains why higher isn't better: FSRS schedules for about 90%, so 95% means intervals could be longer. It appears once there are 30 reviews of mature-enough cards; before that, a placeholder says how many so far.",
 "The forecast is the one chart where every bar is labelled, because it's for planning. Today is solid ink; the other days are the quieter line colour. Tapping a day shows which topics it holds.",
 "Reading time is a single total (idle time over 2 min doesn't count), and finishes are weekly bars, two measures, never on a shared axis. Done is never automatic, so a finish here is a real one. An empty week is just a short stub, never a gap marked as missing."], "review")
S("Insights", "L3", "Insights · topic map", f"""
{INS_TOP()}
<div class="scroll">
 {ins("Topic map", topic_map() + '<div class="cap">Each region is a topic, sized by its cards. Contour lines rise as cards mature.</div>', p=pin(1))}
 <div class="ins rel"><div class="tlist">
  <div class="col" style="gap:6px"><div class="r"><span>Cognitive science</span><span>64% · 86 cards</span></div>{meter(64)}</div>
  <div class="col" style="gap:6px"><div class="r"><span>Typography</span><span>47% · 38 cards</span></div>{meter(47)}</div>
  <div class="col" style="gap:6px"><div class="r"><span>Rust</span><span>30% · 72 cards</span></div>{meter(30)}</div>
  <div class="col" style="gap:6px"><div class="r"><span>Statistics</span><span>12% · 24 cards</span></div>{meter(12)}</div>
  <div class="col" style="gap:6px"><div class="r"><span>Japanese</span><span>Uncharted</span></div>{meter(0)}</div>
 </div>{pin(2)}</div>
</div>""", [
 "\"A map of what you know\", drawn literally but not as geography: each topic is a region sized by its card count (squarified treemap, rounded corners, 4 dp gaps), and mastery fills it from the bottom with contour lines, the same metaphor as the charted meter and the widget. A topic with no cards is a dashed outline marked Uncharted, the brand's empty state. Tap a region to open the topic.",
 "The same data as a plain list with meters, for TalkBack and for small regions whose numbers don't fit. Mastery is current state (mature now ÷ all cards), the one figure on this page that can dip; it's shown without deltas or arrows."], "review")
S("Insights", "L4", "Insights · early days", f"""
{INS_TOP()}
<div class="scroll">
 {ins("This week", '<div class="recap">You saved 6 sources and learned your first 14 cards.</div><div class="cap">The map fills in as cards mature, usually after a few weeks.</div>', "9–15 Nov")}
 {streak_card("3", "days in a row", "", "." * 28 + "....ooT")}
 {ins("Knowledge growth", '<div class="lg"><span><i></i>Matured</span><span><i class="b"></i>Learned</span></div>' + growth_chart([0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 5, 14], [0] * 12, ("", "now")), "12 weeks")}
 {ins("Retention", '<div class="cap rel" style="font-size:14px;color:var(--text-secondary)">Retention shows up after 30 reviews. 9 so far.' + pin(1) + '</div>')}
</div>""", [
 "With little data, each section says what it will show and when, instead of drawing an empty chart. Nothing reads as a shortfall: \"9 so far\", not \"21 to go\". The recap still finds something true to say, and future days in the dot grid are simply blank."], "review")
S("Insights", "L5", "Session done · streak milestone", f"""
<div class="rvtop">{ib("x", "Close")}<span class="cnt"></span></div>
<div class="pad col rel" style="gap:18px;padding-top:30px;flex:1">
 <div class="ms rel"><svg class="mk2" viewBox="20 18 60 64" aria-hidden="true"><path d="M24 78 L50 22 L76 78" fill="none" stroke="currentColor" stroke-width="6" stroke-linecap="round" stroke-linejoin="round"/><path d="M30 60 C40 55 46 64 56 59 S66 56 71 60" fill="none" stroke="currentColor" stroke-width="6" stroke-linecap="round" opacity=".35"/><path d="M38 44 C44 40 50 47 56 43 S62 42 63 44" fill="none" stroke="currentColor" stroke-width="6" stroke-linecap="round"/></svg>
  <div><div class="ln">30 days in a row.</div><div class="ns-meta tnum" style="font-size:14px;margin-top:4px">24 cards · 7 min · 9 due tomorrow</div></div>{pin(1)}</div>
 <div class="col" style="gap:14px">
  <div class="col" style="gap:7px"><div class="mini-topics" style="justify-content:space-between"><span style="color:var(--text)">Rust</span><span>29% → 30%</span></div>{meter(30)}</div>
  <div class="col" style="gap:7px"><div class="mini-topics" style="justify-content:space-between"><span style="color:var(--text)">Cognitive science</span><span>64%</span></div>{meter(64)}</div>
 </div>
 <span class="grow"></span>
 {btn("Done", cls="full")}
</div>""", [
 f"A milestone (7, 30, 100, 200, 365 days, then every 100) replaces the \"Charted for today.\" headline once. The mark's contour draws up the A over 500 ms (gentle spring), the count rolls in, and one {hap('Confirm')} fires as the contour lands. No modal, confetti, badge or share button, and nothing is collected afterwards. Rust crossing 30% gets the same 1.2 s pulse as Back to the passage on its meter."], "review")
S("Insights", "L6", "Insights · after a break", f"""
{INS_TOP()}
<div class="scroll">
 {ins("This week", '<div class="recap">A quiet week. Your 412 cards are here whenever you are.</div>', "9–15 Nov", p=pin(1))}
 {streak_card("2", "days in this run", "Longest: 41 days", "ooooooo" + "ooooooo" + "oogoooo" + "ommmmmm" + "mmmmmoT", p=pin(2))}
 {ins("Knowledge growth", '<div class="lg"><span><i></i>Matured</span><span><i class="b"></i>Learned</span></div>' + growth_chart([300, 330, 352, 371, 390, 404, 410, 412, 412, 412, 412, 412], [80, 98, 116, 130, 148, 160, 172, 180, 184, 186, 188, 188]), "12 weeks")}
</div>""", [
 "After time away, the recap has nothing to celebrate, so it says something kind and true. It never says \"you missed\", and the Review hub's backlog chunking (V6) does the practical work.",
 "The run simply restarts: \"2 days in this run\", with the longest run kept beside it. Missed days are empty outlines, the same as any day without a dot; no red, no cross, no \"streak lost\". The growth lines flatten but never fall, which is the point of counting cumulative ground."], "review")
