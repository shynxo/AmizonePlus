package com.student.amizoneplus.logic

import android.net.Uri

/**
 * Links into Nexacad (nexacad.pages.dev), a free study shelf by Team Academic Acers. The app only
 * ever opens Nexacad's own pages: its terms don't allow copying the catalogue or the files into
 * another app, or getting round its bot check. So nothing here reads or stores its lists.
 */
object Nexacad {
    const val BASE = "https://nexacad.pages.dev"
    const val HOST = "nexacad.pages.dev"
    const val ALL = "$BASE/auup/"

    fun owns(url: String) = runCatching { Uri.parse(url) }.getOrNull()?.let { it.scheme == "https" && it.host == HOST } == true

    /** A subject's page: CSE204 → /auup/cse204. */
    fun course(code: String) = "$BASE/auup/${code.lowercase().filter { it in 'a'..'z' || it in '0'..'9' }}"

    /** The list of every subject (as opposed to one subject's page, or anything else on the site). */
    fun isList(url: String) = owns(url) && Uri.parse(url).path.orEmpty().trimEnd('/') == "/auup"

    /** The list, narrowed to a search. */
    fun search(q: String) = "$ALL?q=${Uri.encode(expand(q))}"

    /** Short names students type that Nexacad's search doesn't know (or reads as part of other words). */
    private val SHORT = mapOf(
        "deco" to "digital electronics", "dlca" to "digital electronics", "dld" to "digital electronics", "coa" to "computer organi",
        "dsa" to "data structures", "daa" to "design algorithms", "cn" to "networks", "os" to "operating system", "se" to "software engineering",
        "ai" to "artificial intelligence", "ml" to "machine learning", "dl" to "deep learning", "jp" to "java", "maths" to "mathematics", "math" to "mathematics",
    )
    private val ROMAN = mapOf("i" to "1", "ii" to "2", "iii" to "3", "iv" to "4", "v" to "5", "vi" to "6")

    /** "deco" → "digital electronics"; "maths iv" → "mathematics 4" (Nexacad numbers its maths courses). */
    fun expand(q: String): String {
        val w = q.trim().lowercase().split(Regex("\\s+")).map { SHORT[it] ?: it }
        return w.joinToString(" ") { if ("mathematics" in w) ROMAN[it] ?: it else it }
    }

    /**
     * Google's own viewer page for a Drive or Docs file link (the files are hosted there), so a file
     * opens in the app without asking which Google account to use. Null for folders and anything else.
     */
    fun viewer(url: String): String? {
        val u = runCatching { Uri.parse(url) }.getOrNull()?.takeIf { it.scheme == "https" } ?: return null
        val seg = u.pathSegments.orEmpty()
        val id = (seg.getOrNull(seg.indexOf("d") + 1).takeIf { "d" in seg } ?: u.takeIf { it.isHierarchical }?.getQueryParameter("id"))
            ?.takeIf { ID.matches(it) } ?: return null
        val key = u.getQueryParameter("resourcekey")?.takeIf { ID.matches(it) }?.let { "?resourcekey=$it" }.orEmpty()
        return when (u.host) {
            "drive.google.com" -> if ("folders" in seg) null else "https://drive.google.com/file/d/$id/preview$key"
            "docs.google.com" -> seg.firstOrNull { it in DOCS }?.let { "https://docs.google.com/$it/d/$id/preview$key" }
            else -> null
        }
    }

    private val ID = Regex("[A-Za-z0-9_-]{8,}")
    private val DOCS = setOf("document", "presentation", "spreadsheets")

    private val FILLER = setOf("of", "and", "the", "for", "to", "in", "with", "using", "elementary", "applied", "basic", "introduction", "fundamentals", "essentials")
    private val NUMERAL = Regex("i{1,3}|iv|v|vi{0,3}|ix|x|[0-9]+")

    /**
     * What to look a subject up as when it has no page under its own code. Nexacad matches every
     * word, so only the telling ones are kept: "Elementary German - III" → "German".
     */
    fun words(name: String): String {
        val all = name.lowercase().split(Regex("[^a-z0-9+]+")).filter { it.isNotEmpty() && !NUMERAL.matches(it) }
        return all.filter { it !in FILLER }.ifEmpty { all }.take(2).joinToString(" ")
    }
}
