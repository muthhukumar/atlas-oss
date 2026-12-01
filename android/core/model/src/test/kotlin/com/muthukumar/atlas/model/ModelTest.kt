package com.muthukumar.atlas.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class SchedulerTest {
    private val t0 = 1_700_000_000_000L
    private val day = 86_400_000L

    @Test fun newCardGoodGoesThroughSteps() {
        val a = Scheduler.review(Fsrs(), Grade.Good, t0)
        assertEquals(CardState.Learning, a.state)
        assertEquals(1, a.step)
        assertEquals(t0 + 600_000L, a.due)
        val b = Scheduler.review(a, Grade.Good, a.due)
        assertEquals(CardState.Review, b.state)
        assertTrue(b.learned)
        assertTrue(b.scheduledDays >= 1)
    }

    @Test fun easyGraduatesAtOnceAndAgainStaysInSteps() {
        val e = Scheduler.review(Fsrs(), Grade.Easy, t0)
        assertEquals(CardState.Review, e.state)
        assertEquals(8, e.scheduledDays) // S0(Easy) = 8.2956 → 8 days at 90%
        val a = Scheduler.review(Fsrs(), Grade.Again, t0)
        assertEquals(CardState.Learning, a.state)
        assertEquals(t0 + 60_000L, a.due)
    }

    @Test fun intervalsGrowAndLapseRelearns() {
        var f = Scheduler.review(Fsrs(), Grade.Easy, t0)
        var now = f.due
        val first = f.scheduledDays
        f = Scheduler.review(f, Grade.Good, now)
        assertTrue(f.scheduledDays > first)
        now = f.due
        val lapsed = Scheduler.review(f, Grade.Again, now)
        assertEquals(CardState.Relearning, lapsed.state)
        assertEquals(1, lapsed.lapses)
        assertTrue(lapsed.stability < f.stability)
    }

    @Test fun maturedNeverResets() {
        var f = Fsrs()
        var now = t0
        repeat(6) { f = Scheduler.review(f, Grade.Easy, now); now = f.due }
        assertTrue(f.matured)
        f = Scheduler.review(f, Grade.Again, now)
        assertTrue(f.matured)
    }

    @Test fun previewFormats() {
        val p = Scheduler.preview(Fsrs(), t0)
        assertEquals("1m", p[Grade.Again])
        assertEquals("6m", p[Grade.Hard])
        assertEquals("10m", p[Grade.Good])
        assertEquals("8d", p[Grade.Easy])
    }

    @Test fun queueInterleavesNewAfterFourReviews() {
        fun card(id: String, new: Boolean, due: Long) = Card(id, "f", "b", createdAt = 0, fsrs = if (new) Fsrs() else Fsrs(state = CardState.Review, stability = 3.0, due = due, lastReview = 1))
        val cards = (1..6).map { card("r$it", false, t0 - it * day) } + (1..3).map { card("n$it", true, 0) }
        val q = ReviewQueue.build(cards, t0, newLeftToday = 2, dayStart = t0 - 1000)
        assertEquals(listOf("r6", "r5", "r4", "r3", "n1", "r2", "r1", "n2"), q.map { it.id })
    }

    @Test fun cardsMadeTodayWaitUntilTomorrow() {
        val c = Card("n", "f", "b", createdAt = t0)
        assertTrue(ReviewQueue.build(listOf(c), t0 + 1000, 10, dayStart = t0 - 1000).isEmpty())
    }
}

class LinksTest {
    @Test fun normalizeStripsTrackingAndVariants() {
        val a = Links.normalize("https://www.example.com/post/?utm_source=x&b=2&a=1#frag")
        val b = Links.normalize("http://example.com/post?a=1&b=2&fbclid=zz")
        assertEquals(a, b)
        assertEquals("example.com/post?a=1&b=2", a)
        assertEquals(Links.normalize("https://example.com/news/story/amp"), Links.normalize("https://example.com/news/story"))
    }

    @Test fun findUrlInSharedText() {
        assertEquals("https://ex.com/a_(b)", Links.find("Look at this (https://ex.com/a_(b)). Nice"))
        assertEquals("https://ex.com/x", Links.find("Title — https://ex.com/x, via app"))
        assertNull(Links.find("no link here"))
    }
}

class AiTest {
    @Test fun parsesCardsAmidChatter() {
        val reply = """
            Sure! Here are your cards:
            ```
            ===CARD===
            Q: **Why** does retrieval help?
            A: Because effortful recall
            strengthens memory.
            SOURCE: "The effort of remembering is the part that does the work."
            ===END===
            - ===CARD===
            Q: Missing answer
            ===END===
            ===CARD===
            Q: Second?
            A: Yes.
            ===END===
            ```
            Hope this helps.
        """.trimIndent()
        val r = Ai.parseCards(reply) as CardParse.Ok
        assertEquals(2, r.cards.size)
        assertEquals(1, r.skipped)
        assertEquals("Why does retrieval help?", r.cards[0].front)
        assertEquals("Because effortful recall\nstrengthens memory.", r.cards[0].back)
        assertEquals("The effort of remembering is the part that does the work.", r.cards[0].source)
    }

    @Test fun emptyReplyIsParseError() {
        assertEquals(CardParse.Empty, Ai.parseCards("I can't help with that."))
    }

    @Test fun roundTripsSuggestions() {
        val s = listOf(Suggestion("Q1", "A1", "src one"), Suggestion("Q2", "A2"))
        assertEquals(s, (Ai.parseCards(Ai.serialize(s)) as CardParse.Ok).cards)
    }

    @Test fun summaryParses() {
        assertEquals("Short.\nKEY POINTS:\n- a", Ai.parseSummary("x\n===SUMMARY===\nShort.\nKEY POINTS:\n- a\n===END===\ny"))
        assertNull(Ai.parseSummary("nothing"))
    }

    @Test fun passageFindsSentenceWithCurlyQuotes() {
        val text = "Intro line.\n\nIt’s the effort  of remembering that does the work, she said."
        val r = Passage.find(text, "It's the effort of remembering that does the work")
        assertNotNull(r)
        assertEquals("It’s the effort  of remembering that does the work", text.substring(r!!))
    }
}

class MarkdownTest {
    @Test fun nestedListsQuotesAndTables() {
        val d = Markdown.render("---\ntitle: x\n---\n\n- a\n  - b\n- [x] done\n\n> quoted\n> - in list\n\n<div class=\"ad\">\n\n| h1 | h2 |\n|---|---|\n| c1 | c2 |")
        assertTrue(d.html.contains("<ul><li><p data-b") || d.html.contains("<ul><li>"))
        assertTrue(d.html.contains("<blockquote>"))
        assertTrue(d.html.contains("<td>c1</td>"))
        assertTrue(d.html.contains("☑ done"))
        assertTrue(!d.html.contains("ad\"") && !d.html.contains("title: x"))
        assertTrue(d.text.contains("b") && d.text.contains("quoted"))
    }

    @Test fun blocksGetIndicesAndTitleIsDropped() {
        val d = Markdown.render("# My Title\n\nFirst *para* with [a link](https://x.com).\n\n## Section\n\n- one\n- two\n\n![alt](https://img/x.png)\n*A caption*\n\n```\ncode <b>\n```", "My Title")
        assertTrue(d.html.contains("<p data-b=\"0\">First <em>para</em> with <a href=\"https://x.com\">a link</a>.</p>"))
        assertTrue(d.html.contains("<h3 data-b=\"1\">Section</h3>"))
        assertTrue(d.html.contains("<li data-b=\"3\">two</li>"))
        assertTrue(d.html.contains("<figcaption>A caption</figcaption>"))
        assertTrue(d.html.contains("code &lt;b&gt;"))
        assertEquals(listOf("https://img/x.png"), d.images)
        assertTrue(d.text.startsWith("First para with a link."))
    }

    @Test fun rawHtmlNeverPassesThrough() {
        val d = Markdown.render("<script>alert(1)</script>\n\nHello <b>there</b> & you")
        assertFalse(d.html.contains("<script"))
        assertTrue(d.html.contains("Hello there &amp; you"))
    }
}

class StreakTest {
    private val today = LocalDate.of(2026, 11, 17)
    private fun days(vararg back: Int) = back.map { today.minusDays(it.toLong()) }.toSet()

    @Test fun graceDayBridgesOneMiss() {
        val s = Streaks.compute(days(0, 1, 3, 4, 5), today)
        assertEquals(6, s.current)
        assertEquals(setOf(today.minusDays(2)), s.graceDays)
    }

    @Test fun secondMissWithinSevenDaysStartsNewRun() {
        val s = Streaks.compute(days(0, 1, 3, 5, 6, 7), today)
        assertEquals(2, s.current) // the miss 2 days ago ends the run (one at 4 days ago was the grace day)
        assertTrue(s.newRun)
        assertEquals(5, s.longest)
    }

    @Test fun todayNotDoneYetKeepsTheRun() {
        val s = Streaks.compute(days(1, 2, 3), today)
        assertEquals(3, s.current)
        assertTrue(s.todayPending)
    }

    @Test fun dayRollsOverAtFour() {
        val zone = ZoneOffset.UTC
        val lateNight = LocalDate.of(2026, 11, 17).atTime(2, 30).toInstant(zone).toEpochMilli()
        assertEquals(LocalDate.of(2026, 11, 16), Days.day(lateNight, zone))
    }
}
