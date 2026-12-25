package com.student.amizoneplus.logic

import com.student.amizoneplus.data.ScheduledClass

/** Different classes that need you at the same time. */
data class Clash(val classes: List<ScheduledClass>) {
    val from: Long = classes.minOf { it.startMs }
    val to: Long = classes.maxOf { it.endMs }
    val id: String = classes.joinToString("|") { it.code + "@" + it.startMs }
}

private fun overlap(a: ScheduledClass, b: ScheduledClass) = a.startMs < b.endMs && b.startMs < a.endMs

/**
 * Every set of classes whose times overlap, earliest first. Cancelled classes don't count, and
 * neither does the same course listed twice (Amizone does that when two teachers share a class).
 */
fun findClashes(classes: List<ScheduledClass>): List<Clash> {
    val live = classes.filter { it.state != "cancelled" && it.endMs > it.startMs }
        .distinctBy { it.code.ifBlank { it.name } + "@" + it.startMs }.sortedBy { it.startMs }
    val used = HashSet<ScheduledClass>()
    val out = ArrayList<Clash>()
    for (c in live) {
        if (c in used) continue
        val set = arrayListOf(c)
        var grew = true
        while (grew) {
            grew = false
            for (o in live) if (o !in set && set.any { overlap(it, o) && it.code.ifBlank { it.name } != o.code.ifBlank { o.name } }) { set += o; grew = true }
        }
        if (set.size > 1) { out += Clash(set.sortedBy { it.startMs }); used += set }
    }
    return out
}
