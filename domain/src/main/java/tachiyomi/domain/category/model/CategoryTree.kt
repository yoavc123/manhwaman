package tachiyomi.domain.category.model

/** Keep the stored order among siblings, even if a child was created before its parent. */
fun List<Category>.inTreeOrder(): List<Category> {
    val children = groupBy { it.parentId }
    val pending = ArrayDeque(children[null].orEmpty())
    return buildList {
        while (pending.isNotEmpty()) {
            val category = pending.removeFirst()
            add(category)
            for (child in children[category.id].orEmpty().asReversed()) {
                pending.addFirst(child.copy(path = "${category.path} › ${child.name}"))
            }
        }
    }
}

fun Map<Long, Category>.withDescendants(selected: Set<Long>): Set<Long> {
    if (selected.isEmpty()) return emptySet()
    return keys.filterTo(selected.toMutableSet()) { id -> ancestorsIncludingSelf(id).any { it in selected } }
}

fun Map<Long, Category>.ancestorsIncludingSelf(id: Long): Set<Long> = buildSet {
    var current: Long? = id
    while (current != null && add(current)) {
        current = this@ancestorsIncludingSelf[current]?.parentId
    }
}
