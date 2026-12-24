package id.far.diqot.app

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import uniffi.diqot_core.AppRelease
import java.util.concurrent.TimeUnit

class UpdateCheckJob : JobService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var task: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        task = scope.launch {
            val ok = withContext(Dispatchers.IO) { AppUpdates.get(applicationContext).checkFeed(force = true) }
            jobFinished(params, !ok)
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        task?.cancel()
        return true
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_OPEN = "id.far.diqot.app.OPEN_UPDATE"
        private const val CHANNEL = "diqot_app_updates"
        private const val ID = 45123

        fun schedule(context: Context) {
            val jobs = context.getSystemService(JobScheduler::class.java) ?: return
            if (jobs.getPendingJob(ID) != null) return
            val service = ComponentName(context, UpdateCheckJob::class.java)
            val job = JobInfo.Builder(ID, service)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPeriodic(TimeUnit.HOURS.toMillis(12))
                .setPersisted(true)
                .build()
            runCatching { jobs.schedule(job) }
        }

        fun clear(context: Context) = context.getSystemService(NotificationManager::class.java)?.cancel(ID)

        internal fun notify(context: Context, release: AppRelease, ready: Boolean): Boolean {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return false
            if (!manager.areNotificationsEnabled()) return false
            manager.createNotificationChannel(NotificationChannel(
                CHANNEL, "Pembaruan aplikasi", NotificationManager.IMPORTANCE_DEFAULT,
            ))
            if (manager.getNotificationChannel(CHANNEL)?.importance == NotificationManager.IMPORTANCE_NONE) return false
            val open = Intent(context, MainActivity::class.java).setAction(ACTION_OPEN)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            val pending = PendingIntent.getActivity(context, ID, open,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val notification = NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle(if (ready) "Pembaruan siap dipasang" else "Pembaruan Diqot tersedia")
                .setContentText("Diqot ${release.version.versionLabel()} · " + if (ready) "Ketuk untuk memasang" else "Ketuk untuk melihat")
                .setContentIntent(pending)
                .setAutoCancel(true)
                .build()
            return try {
                manager.notify(ID, notification)
                true
            } catch (_: SecurityException) { false }
        }
    }
}
