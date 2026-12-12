package com.example.sync

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import com.example.data.repository.CourseRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

object BackgroundSyncScheduler {
  private const val SYNC_JOB_ID = 4201
  private const val SYNC_INTERVAL_MS = 15L * 60L * 1000L

  fun ensureScheduled(context: Context) {
    val appContext = context.applicationContext
    val scheduler = appContext.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
    if (scheduler.getPendingJob(SYNC_JOB_ID) != null) return

    val component = ComponentName(appContext, BackgroundSyncJobService::class.java)
    val jobInfo =
      JobInfo.Builder(SYNC_JOB_ID, component)
        .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
        .setPersisted(true)
        .setPeriodic(SYNC_INTERVAL_MS)
        .build()

    runCatching { scheduler.schedule(jobInfo) }
  }

  fun cancel(context: Context) {
    val scheduler =
      context.applicationContext.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
    runCatching { scheduler.cancel(SYNC_JOB_ID) }
  }
}

class BackgroundSyncJobService : JobService() {
  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val runningJobs = ConcurrentHashMap<Int, Job>()

  override fun onStartJob(params: JobParameters?): Boolean {
    if (params == null) return false
    val jobId = params.jobId
    runningJobs.remove(jobId)?.cancel()

    val job =
      serviceScope.launch {
        try {
          val repo = CourseRepository.getInstance(applicationContext)
          repo.awaitBootstrap()
          if (repo.hasActiveSession()) {
            repo.syncNow(silent = true)
          } else {
            BackgroundSyncScheduler.cancel(applicationContext)
          }
        } finally {
          runningJobs.remove(jobId)
          jobFinished(params, false)
        }
      }

    runningJobs[jobId] = job
    return true
  }

  override fun onStopJob(params: JobParameters?): Boolean {
    if (params != null) {
      runningJobs.remove(params.jobId)?.cancel()
    }
    return true
  }
}
