package tachiyomi.core.common.preference

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class ProfileFilesTest {
    @Test
    fun `original profile retains the existing database and preference files`() {
        profileFileName(0, "tachiyomi.db") shouldBe "tachiyomi.db"
        profileFileName(0, "app.mihon_preferences") shouldBe "app.mihon_preferences"
    }

    @Test
    fun `profiles use distinct persistent names even for identical source and manga IDs`() {
        val files = listOf("tachiyomi.db", "source_1", "active_downloads", "tracking_queue", "covers/custom")
        val names = (0L..100L).flatMap { id -> files.map { profileFileName(id, it) } }
        names.distinct().size shouldBe names.size
    }
}
