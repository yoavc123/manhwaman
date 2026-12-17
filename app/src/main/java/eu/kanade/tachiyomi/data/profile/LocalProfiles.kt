package eu.kanade.tachiyomi.data.profile

import android.app.NotificationManager
import android.content.Context
import androidx.core.content.edit
import androidx.work.WorkInfo
import androidx.work.WorkQuery
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.domain.track.service.DelayedTrackingUpdateWorker
import eu.kanade.tachiyomi.data.backup.create.BackupCreateWorker
import eu.kanade.tachiyomi.data.library.LibraryUpdateWorker
import eu.kanade.tachiyomi.util.system.workManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.preference.ProfileStorage
import tachiyomi.i18n.MR

data class LocalProfile(val id: Long, val name: String)

@Inject
@SingleIn(AppScope::class)
class LocalProfiles(private val context: Context) {
    private val registry = context.getSharedPreferences(REGISTRY, Context.MODE_PRIVATE)
    private val mutex = Mutex()
    val activeId = (context.applicationContext as ProfileStorage).activeProfileId
    private val entries = MutableStateFlow(readProfiles())
    val profiles = entries.asStateFlow()

    private fun readProfiles(): List<LocalProfile> {
        val names = registry.all
        return (0L..registry.getLong(LAST_ID, 0L)).map { id ->
            val name = names["name_$id"] as? String ?: context.stringResource(MR.strings.label_default)
            LocalProfile(id, name)
        }
    }

    suspend fun save(id: Long?, input: String): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            val name = input.trim()
            if (name.isEmpty() || entries.value.any { it.id != id && it.name.equals(name, ignoreCase = true) }) {
                return@withLock false
            }
            val target = id ?: (entries.value.last().id + 1)
            val editor = registry.edit().putString("name_$target", name)
            if (id == null) {
                val _ = editor.putLong(LAST_ID, target)
            }
            if (!editor.commit()) return@withLock false
            entries.value = readProfiles()
            true
        }
    }

    suspend fun select(id: Long): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (entries.value.none { it.id == id } || id == activeId) return@withLock false
            val work = context.workManager
            val running = WorkQuery.fromStates(WorkInfo.State.RUNNING)
            if (work.getWorkInfos(running).await().isNotEmpty()) return@withLock false

            // Pending requests can carry profile-local manga IDs or backup destinations.
            val _ = work.cancelAllWork().result.await()
            // The restart must only proceed if the new selection reached disk.
            val editor = registry.edit().putLong(ACTIVE, id).putBoolean(RESCHEDULE, true)
            if (!editor.commit()) {
                scheduleWork()
                return@withLock false
            }
            context.getSystemService(NotificationManager::class.java)?.cancelAll()
            true
        }
    }

    fun resumeScheduledWork() {
        if (!registry.getBoolean(RESCHEDULE, false) || registry.getLong(ACTIVE, 0L) != activeId) return
        scheduleWork()
        registry.edit { remove(RESCHEDULE) }
    }

    private fun scheduleWork() {
        LibraryUpdateWorker.setupTask(context)
        BackupCreateWorker.setupTask(context)
        if (context.getSharedPreferences("tracking_queue", Context.MODE_PRIVATE).all.isNotEmpty()) {
            DelayedTrackingUpdateWorker.setupTask(context)
        }
    }

    companion object {
        const val REGISTRY = "local_profiles"
        const val ACTIVE = "active"
        private const val LAST_ID = "last_id"
        private const val RESCHEDULE = "reschedule"
    }
}
