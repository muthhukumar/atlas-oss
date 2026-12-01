// Atlas Reader page script. Talks to the app through window.AtlasBridge (a JavascriptInterface).
// Highlights are anchored by quote + ~32 chars of context, with block/offset as a fast-path hint.
(function () {
  "use strict";
  var B = window.AtlasBridge;
  var article = document.getElementById("article");
  var pristine = article.innerHTML;
  var highlights = [];
  var glyphs = { note: "", card: "" };
  var nodes = [], full = "", blockStarts = [];

  function send(name, obj) { try { B[name](JSON.stringify(obj || {})); } catch (e) {} }

  // ------------------------------------------------------------ text index
  function index() {
    nodes = []; full = ""; blockStarts = [];
    var blocks = article.querySelectorAll("[data-b]");
    var blockSet = new Map();
    blocks.forEach(function (el) { blockSet.set(el, +el.getAttribute("data-b")); });
    var w = document.createTreeWalker(article, NodeFilter.SHOW_TEXT, null);
    var n, lastBlock = -1;
    while ((n = w.nextNode())) {
      var el = n.parentElement, b = -1;
      while (el && el !== article) { if (blockSet.has(el)) { b = blockSet.get(el); break; } el = el.parentElement; }
      if (b !== lastBlock && b >= 0) { if (blockStarts[b] === undefined) blockStarts[b] = full.length; lastBlock = b; }
      nodes.push({ node: n, start: full.length, block: b });
      full += n.nodeValue;
    }
  }
  function offsetOf(container, off) {
    if (container.nodeType !== 3) {
      // An element boundary: find the first text node at or after it.
      var child = container.childNodes[off];
      var w = document.createTreeWalker(child || container, NodeFilter.SHOW_TEXT, null);
      var t = w.nextNode();
      if (!child) { // after the last child: end of the container's text
        var last = null, w2 = document.createTreeWalker(container, NodeFilter.SHOW_TEXT, null), x;
        while ((x = w2.nextNode())) last = x;
        if (!last) return -1;
        container = last; off = last.nodeValue.length;
      } else if (t) { container = t; off = 0; } else return -1;
    }
    for (var i = 0; i < nodes.length; i++) if (nodes[i].node === container) return nodes[i].start + off;
    return -1;
  }
  function blockAt(pos) {
    var b = 0, o = pos;
    for (var i = 0; i < blockStarts.length; i++) {
      if (blockStarts[i] !== undefined && blockStarts[i] <= pos) { b = i; o = pos - blockStarts[i]; }
    }
    return { b: b, o: o };
  }
  function absFrom(block, off) { return blockStarts[block] === undefined ? -1 : blockStarts[block] + off; }

  // Finds where a highlight is now: the hint first, then the quote with the best context match.
  function locate(h) {
    var s = absFrom(h.startBlock, h.startOffset);
    if (s >= 0 && full.substr(s, h.quote.length) === h.quote) return [s, s + h.quote.length];
    var best = -1, bestScore = -1, from = 0, i;
    while ((i = full.indexOf(h.quote, from)) >= 0) {
      var score = 0, p = full.substring(Math.max(0, i - h.prefix.length), i), q = full.substr(i + h.quote.length, h.suffix.length);
      for (var k = 1; k <= Math.min(p.length, h.prefix.length); k++) { if (p[p.length - k] === h.prefix[h.prefix.length - k]) score++; else break; }
      for (var k2 = 0; k2 < Math.min(q.length, h.suffix.length); k2++) { if (q[k2] === h.suffix[k2]) score++; else break; }
      if (score > bestScore) { bestScore = score; best = i; }
      from = i + 1;
    }
    return best >= 0 ? [best, best + h.quote.length] : null;
  }

  // ------------------------------------------------------------ drawing highlights
  function wrap(start, end, h, isNew) {
    var made = [];
    for (var i = 0; i < nodes.length; i++) {
      var n = nodes[i], ns = n.start, ne = n.start + n.node.nodeValue.length;
      if (ne <= start || ns >= end) continue;
      var node = n.node, a = Math.max(start, ns) - ns, b = Math.min(end, ne) - ns;
      if (!node.nodeValue.substring(a, b).trim() && made.length === 0 && b - a < 2) continue;
      if (b < node.nodeValue.length) node.splitText(b);
      if (a > 0) node = node.splitText(a);
      var m = document.createElement("mark");
      m.className = "hl" + (h.note ? " note" : "") + (isNew ? " sweep" : "");
      m.setAttribute("data-id", h.id);
      node.parentNode.insertBefore(m, node);
      m.appendChild(node);
      made.push(m);
    }
    return made;
  }
  function glyph(kind, h, pop) {
    var g = document.createElement("span");
    g.className = "glyph " + kind + (pop ? " pop" : "");
    g.setAttribute("data-id", h.id); g.setAttribute("data-kind", kind);
    g.setAttribute("role", "button"); g.setAttribute("aria-label", kind === "note" ? "Open note" : "Open card");
    g.style.backgroundImage = "url(\"" + glyphs[kind] + "\")";
    return g;
  }
  function render(opts) {
    opts = opts || {};
    article.innerHTML = pristine;
    index();
    var placed = [];
    highlights.forEach(function (h) {
      var r = locate(h);
      if (!r) { placed.push({ id: h.id, found: false }); return; }
      placed.push({ id: h.id, found: true });
      h._range = r;
    });
    // Wrap from the end so earlier offsets stay valid while splitting.
    highlights.filter(function (h) { return h._range; }).sort(function (a, b) { return b._range[0] - a._range[0]; }).forEach(function (h) {
      index();
      var ms = wrap(h._range[0], h._range[1], h, opts.newId === h.id);
      var last = ms[ms.length - 1];
      if (last) {
        var after = last.nextSibling;
        if (h.card) last.parentNode.insertBefore(glyph("card", h, opts.popId === h.id && opts.popKind === "card"), after);
        if (h.note) last.parentNode.insertBefore(glyph("note", h, opts.popId === h.id && opts.popKind === "note"), after);
      }
    });
    index();
    send("onHighlightsPlaced", placed);
    images();
  }

  // ------------------------------------------------------------ selection → the app's menu
  var selTimer = null, touching = false;
  document.addEventListener("touchstart", function () { touching = true; }, { passive: true });
  document.addEventListener("touchend", function () { touching = false; reportSelection(); }, { passive: true });
  // A long-press that starts a selection ends in touchcancel, not touchend.
  document.addEventListener("touchcancel", function () { touching = false; clearTimeout(selTimer); selTimer = setTimeout(reportSelection, 120); }, { passive: true });
  document.addEventListener("selectionchange", function () {
    clearTimeout(selTimer);
    selTimer = setTimeout(reportSelection, 220);
  });
  function rectOf(range) {
    var rects = range.getClientRects();
    if (!rects.length) { var r = range.getBoundingClientRect(); return { top: r.top, bottom: r.bottom, left: r.left, right: r.right }; }
    var top = rects[0].top, bottom = rects[rects.length - 1].bottom, left = Infinity, right = -Infinity;
    for (var i = 0; i < rects.length; i++) { left = Math.min(left, rects[i].left); right = Math.max(right, rects[i].right); }
    return { top: top, bottom: bottom, left: left, right: right };
  }
  var lastSel = "";
  function reportSelection() {
    if (touching) return;
    var sel = window.getSelection();
    if (!sel || sel.isCollapsed || !sel.rangeCount) { if (lastSel) { lastSel = ""; send("onSelectionCleared"); } return; }
    var range = sel.getRangeAt(0);
    if (!article.contains(range.commonAncestorContainer)) return;
    var s = offsetOf(range.startContainer, range.startOffset), e = offsetOf(range.endContainer, range.endOffset);
    if (s < 0 || e <= s) return;
    // Trim whitespace at the edges.
    while (s < e && /\s/.test(full[s])) s++;
    while (e > s && /\s/.test(full[e - 1])) e--;
    if (e <= s) return;
    // Merge with any highlight it overlaps (reader spec: overlapping selections merge).
    var overlaps = [];
    highlights.forEach(function (h) { if (h._range && h._range[0] < e && h._range[1] > s) { overlaps.push(h.id); s = Math.min(s, h._range[0]); e = Math.max(e, h._range[1]); } });
    var a = blockAt(s), b = blockAt(e);
    var key = s + ":" + e;
    var payload = {
      quote: full.substring(s, e), prefix: full.substring(Math.max(0, s - 32), s), suffix: full.substring(e, e + 32),
      startBlock: a.b, startOffset: a.o, endBlock: b.b, endOffset: b.o, overlaps: overlaps, rect: rectOf(range),
    };
    lastSel = key;
    send("onSelection", payload);
  }

  // Taps: a glyph opens its note/card, a highlight opens its menu, a link asks the app, the middle third toggles chrome.
  document.addEventListener("click", function (ev) {
    var t = ev.target;
    var g = t.closest && t.closest(".glyph");
    if (g) { ev.preventDefault(); send("onGlyph", { id: g.getAttribute("data-id"), kind: g.getAttribute("data-kind") }); return; }
    var a = t.closest && t.closest("a[href]");
    if (a) { ev.preventDefault(); send("onLink", { href: a.href }); return; }
    var act = t.closest && t.closest("[data-act]");
    if (act) { ev.preventDefault(); send("onAction", { act: act.getAttribute("data-act") }); return; }
    var sel = window.getSelection();
    if (sel && !sel.isCollapsed) return;
    var m = t.closest && t.closest("mark.hl");
    if (m) {
      var id = m.getAttribute("data-id");
      var all = article.querySelectorAll('mark.hl[data-id="' + id + '"]');
      var r = all[0].getBoundingClientRect(), r2 = all[all.length - 1].getBoundingClientRect();
      send("onHighlightTap", { id: id, rect: { top: r.top, bottom: r2.bottom, left: Math.min(r.left, r2.left), right: Math.max(r.right, r2.right) } });
      return;
    }
    var y = ev.clientY / window.innerHeight;
    if (y > 0.33 && y < 0.67) send("onTapMiddle");
  });

  // ------------------------------------------------------------ scroll: progress, position, chrome
  var lastY = window.scrollY, posTimer = null;
  function position() {
    var blocks = article.querySelectorAll("[data-b]");
    for (var i = 0; i < blocks.length; i++) {
      var r = blocks[i].getBoundingClientRect();
      if (r.bottom > 80) {
        var frac = r.height > 0 ? Math.max(0, Math.min(1, (80 - r.top) / r.height)) : 0;
        return blocks[i].getAttribute("data-b") + ":" + frac.toFixed(3);
      }
    }
    return "";
  }
  function progress() {
    var max = document.documentElement.scrollHeight - window.innerHeight;
    return max <= 0 ? 1 : Math.min(1, Math.max(0, window.scrollY / max));
  }
  var restoring = false;
  window.addEventListener("scroll", function () {
    var y = window.scrollY, dy = y - lastY;
    lastY = y;
    // Scrolls Atlas makes itself (restoring your place) aren't you reading, so they don't hide the bars.
    send("onScroll", { dy: restoring ? 0 : dy, y: restoring ? 999 : y, progress: progress() });
    clearTimeout(posTimer);
    posTimer = setTimeout(function () { send("onPosition", { position: position(), progress: progress() }); }, 400);
  }, { passive: true });

  // ------------------------------------------------------------ images: local copy first, quiet placeholder when missing
  function images() {
    article.querySelectorAll("img").forEach(function (img) {
      // Images narrower than 120 px are icons, spacers or site navigation: they add nothing to reading.
      var small = function () { if (img.naturalWidth && img.naturalWidth < 120) { var f = img.closest("figure") || img; f.style.display = "none"; } };
      if (img.complete) small(); else img.addEventListener("load", small);
      img.onerror = function () {
        var remote = img.getAttribute("data-remote");
        if (remote && img.src !== remote) { img.src = remote; return; }
        img.classList.add("missing"); img.onerror = null;
      };
    });
  }

  // ------------------------------------------------------------ API for the app
  window.atlas = {
    setGlyphs: function (note, card) { glyphs.note = note; glyphs.card = card; },
    setHighlights: function (list, opts) { highlights = list; render(opts); },
    clearSelection: function () { var s = window.getSelection(); if (s) s.removeAllRanges(); lastSel = ""; },
    style: function (vars) {
      var root = document.documentElement.style;
      Object.keys(vars).forEach(function (k) { root.setProperty(k, vars[k]); });
    },
    // Keeps your place across font/size changes: anchor on the first visible block.
    restyle: function (vars) {
      var pos = position();
      window.atlas.style(vars);
      requestAnimationFrame(function () { window.atlas.restore(pos, false); });
    },
    // Images above your place load (or get hidden) after this runs and push the text around, so the
    // page keeps re-anchoring to the saved block until you touch it or 4 s pass.
    restore: function (pos, smooth) {
      if (!pos) return;
      var parts = pos.split(":");
      var apply = function (behavior) {
        var el = article.querySelector('[data-b="' + parts[0] + '"]');
        if (!el) return;
        var r = el.getBoundingClientRect();
        window.scrollTo({ top: window.scrollY + r.top - 80 + r.height * (+parts[1] || 0), behavior: behavior });
      };
      if (!smooth) restoring = true;
      apply(smooth ? "smooth" : "auto");
      if (smooth || !window.ResizeObserver) { setTimeout(function () { restoring = false; }, 300); return; }
      var held = true;
      var release = function () { held = false; restoring = false; ro.disconnect(); };
      var ro = new ResizeObserver(function () { if (held) apply("auto"); });
      ro.observe(article);
      ["touchstart", "wheel", "keydown"].forEach(function (t) { document.addEventListener(t, release, { once: true, passive: true }); });
      setTimeout(release, 4000);
    },
    // Back to the passage: scroll it into view (jump when far), then pulse it once.
    goTo: function (id, pulse) {
      var ms = article.querySelectorAll('mark.hl[data-id="' + id + '"]');
      if (!ms.length) return false;
      var r = ms[0].getBoundingClientRect();
      var far = Math.abs(r.top) > window.innerHeight * 3;
      window.scrollTo({ top: window.scrollY + r.top - window.innerHeight * 0.3, behavior: far ? "auto" : "smooth" });
      if (pulse) {
        ms.forEach(function (m) { m.classList.add("active"); });
        setTimeout(function () { ms.forEach(function (m) { m.classList.remove("active"); }); send("onLanded"); }, far ? 60 : 450);
      }
      return true;
    },
    toTop: function () { window.scrollTo({ top: 0, behavior: "smooth" }); },
    textOf: function () { return full; },
  };
  index();
  images();
  send("onReady", { progress: progress() });
})();
