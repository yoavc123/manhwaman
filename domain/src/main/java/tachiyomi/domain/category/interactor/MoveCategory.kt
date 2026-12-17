package tachiyomi.domain.category.interactor

import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CancellationException
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.category.repository.CategoryRepository

@Inject
class MoveCategory(private val categoryRepository: CategoryRepository) {
    suspend fun await(id: Long, parentId: Long?): Boolean {
        return try {
            categoryRepository.updateParent(id, parentId)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e)
            false
        }
    }
}
