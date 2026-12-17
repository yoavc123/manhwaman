package eu.kanade.tachiyomi.ui.more

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Process
import eu.kanade.tachiyomi.ui.main.MainActivity

/** A short-lived process starts a fresh application graph after the previous profile closes. */
class ProfileSwitchActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val previous = intent.getIntExtra(PREVIOUS_PID, -1)
        if (savedInstanceState == null && previous > 0 && previous != Process.myPid()) {
            Process.killProcess(previous)
            startActivity(Intent.makeRestartActivityTask(ComponentName(this, MainActivity::class.java)))
        }
        finish()
    }

    companion object {
        private const val PREVIOUS_PID = "previous_pid"

        fun restart(context: Context) {
            context.startActivity(
                Intent(context, ProfileSwitchActivity::class.java)
                    .putExtra(PREVIOUS_PID, Process.myPid())
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
            )
        }
    }
}
