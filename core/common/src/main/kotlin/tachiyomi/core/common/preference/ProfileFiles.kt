package tachiyomi.core.common.preference

import android.content.Context

interface ProfileStorage {
    val activeProfileId: Long
}

fun Context.profileFile(name: String): String {
    val id = (applicationContext as ProfileStorage).activeProfileId
    return profileFileName(id, name)
}

fun profileFileName(id: Long, name: String): String = if (id == 0L) name else "profile_${id}_$name"
