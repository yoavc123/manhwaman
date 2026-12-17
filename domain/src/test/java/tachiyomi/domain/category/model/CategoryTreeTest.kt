package tachiyomi.domain.category.model

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class CategoryTreeTest {
    private val root = Category(1, "Comics", 2, 0)
    private val child = Category(2, "Action", 0, 0, parentId = 1)
    private val grandchild = Category(3, "Space", 3, 0, parentId = 2)
    private val sibling = Category(4, "Drama", 1, 0, parentId = 1)
    private val categories = listOf(child, sibling, root, grandchild)

    @Test
    fun `parents precede descendants while siblings retain their order`() {
        val tree = categories.inTreeOrder()
        tree.map { it.id } shouldBe listOf(1L, 2L, 3L, 4L)
        tree[2].path shouldBe "Comics › Action › Space"
        tree[2].name shouldBe "Space"
    }

    @Test
    fun `memberships shared across branches contribute to a parent once`() {
        val byId = categories.associateBy { it.id }
        val visible = listOf(1L, 3L, 4L).flatMap { byId.ancestorsIncludingSelf(it) }.toSet()
        visible shouldBe setOf(1L, 2L, 3L, 4L)
        byId.ancestorsIncludingSelf(3L) shouldBe setOf(3L, 2L, 1L)
        byId.ancestorsIncludingSelf(0L) shouldBe setOf(0L)
        byId.withDescendants(setOf(2L)) shouldBe setOf(2L, 3L)
        byId.withDescendants(setOf(1L, 3L)) shouldBe setOf(1L, 2L, 3L, 4L)
        byId.withDescendants(emptySet()) shouldBe emptySet<Long>()
    }

    @Test
    fun `moving a branch updates the paths of all descendants`() {
        val moved = categories.map { if (it.id == child.id) it.copy(parentId = sibling.id) else it }
        moved.inTreeOrder().last().path shouldBe "Comics › Drama › Action › Space"
    }
}
