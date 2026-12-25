package com.student.amizoneplus.ui.kit

/** Little lines that give the app its character. Signed, lovingly, by Shynxo. */
object Quips {
    private val loadingLines = listOf(
        "Shynxo is fetching your stuff…",
        "Bribing the Amizone servers…",
        "Warming up the hamsters…",
        "Asking Amizone nicely…",
        "Shynxo pinky-promises this is fast…",
        "Untangling the internet…",
    )
    private val footerLines = listOf(
        "Handcrafted by Shynxo ✦",
        "Shynxo made this. Go attend a class.",
        "Built at 3 a.m. by Shynxo",
        "A Shynxo production",
        "Shynxo was here ✌",
        "Powered by chai and Shynxo",
    )
    private val emptyLines = listOf(
        "Nothing here. Shynxo checked twice.",
        "Empty as a Monday 8 a.m. class.",
        "Nothing yet. Enjoy the silence.",
    )
    private val tapLines = listOf(
        "Hey! That tickles.",
        "Shynxo says hi 👋",
        "You found the secret. There is no secret.",
        "Go drink some water 💧",
        "75% or bust.",
        "Bunking? Shynxo is watching 👀",
        "Okay okay, you can stop now.",
    )

    fun loading() = loadingLines.random()
    fun footer() = footerLines.random()
    fun empty() = emptyLines.random()
    fun tap(n: Int) = tapLines[n % tapLines.size]

    /** What a day without classes looks like, and the line its bubble says. */
    class FreeDay(val emoji: String, val line: String)

    /** Monday first; the options take turns from week to week. */
    private val freeDays = listOf(
        listOf(FreeDay("🦄", "A Monday with no classes. Rarer than a unicorn."), FreeDay("🙏", "No Monday classes. Someone up there likes you.")),
        listOf(FreeDay("🌮", "Taco Tuesday, minus the lectures."), FreeDay("🤷", "Nobody knows what Tuesdays are for anyway.")),
        listOf(FreeDay("🐪", "Hump day, without the hump."), FreeDay("🏝️", "A tiny island in the middle of the week.")),
        listOf(FreeDay("🤫", "A free Thursday. Don't tell Friday."), FreeDay("🐌", "Basically Friday, just slower.")),
        listOf(FreeDay("🕺", "No Friday classes. The weekend starts early."), FreeDay("🍿", "Friday is officially movie night.")),
        listOf(FreeDay("😴", "Alarm off. Blanket on."), FreeDay("🎮", "Saturdays are for side quests."), FreeDay("🍕", "Breakfast is whatever's left of last night's pizza.")),
        listOf(FreeDay("😱", "The Sunday scaries. Monday is loading…"), FreeDay("👕", "Laundry day. The chair can't take any more."), FreeDay("🍳", "Breakfast at 1 p.m. still counts.")),
    )
    /** Days that are off for a reason, by month and day. */
    private val occasions = mapOf(
        101 to FreeDay("🎊", "New year, same attendance target."),
        126 to FreeDay("🇮🇳", "Happy Republic Day! The parade beats a lecture."),
        214 to FreeDay("💘", "Valentine's Day. Your bed loves you back."),
        815 to FreeDay("🇮🇳", "Happy Independence Day! Freedom from classes too."),
        1002 to FreeDay("🕊️", "Gandhi Jayanti. Peace, quiet and no proxies."),
        1031 to FreeDay("🎃", "Halloween. Scarier than your attendance? Barely."),
        1224 to FreeDay("🎅", "Santa checks attendance twice."),
        1225 to FreeDay("🎄", "Merry Christmas! Your gift is no classes."),
        1231 to FreeDay("🎆", "Last day of the year. Bunk it in style."),
    )
    private val DIWALI = FreeDay("🎇", "Happy Diwali! Only the crackers are loud today.")
    private val HOLI = FreeDay("🎨", "Happy Holi! Today your shirt is the canvas.")
    /** Festivals that move with the moon: year, month and day. */
    private val festivals = mapOf(
        20261108 to DIWALI, 20271029 to DIWALI, 20281017 to DIWALI,
        20270322 to HOLI, 20280311 to HOLI,
    )

    /** The same for a given day, so circles don't reshuffle on every redraw. */
    fun freeDay(epochDay: Long): FreeDay {
        val date = java.time.LocalDate.ofEpochDay(epochDay)
        val md = date.monthValue * 100 + date.dayOfMonth
        (festivals[date.year * 10000 + md] ?: occasions[md])?.let { return it }
        val options = freeDays[date.dayOfWeek.value - 1]
        return options[Math.floorMod(Math.floorDiv(epochDay + 3, 7L), options.size.toLong()).toInt()]
    }
}
