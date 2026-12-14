package com.example.data.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.PokeRealmApp
import com.example.domain.model.CatalogCachePolicy
import java.util.concurrent.TimeUnit

import kotlinx.coroutines.CancellationException

class CatalogSyncWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    val app = applicationContext as? PokeRealmApp ?: return Result.failure()
    val catalogRepo = app.catalogRepository
    val forceRefresh = inputData.getBoolean(KEY_FORCE_REFRESH, false)

    if (!forceRefresh && catalogRepo.isCatalogCacheValid()) {
      return Result.success()
    }

    val syncRes =
      catalogRepo.syncFullCatalog(
        forceRefresh = forceRefresh,
        initialDetailBatchSize = catalogRepo.cachePolicy.initialDetailBatchSize,
      )
    return if (syncRes.isSuccess) {
      // Progressively warm additional species details in background without overloading API
      try {
        catalogRepo.enrichNextDetailBatch(batchSize = catalogRepo.cachePolicy.backgroundDetailBatchSize)
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        // Non-fatal warm-up failure; core catalog sync already succeeded.
      }
      Result.success()
    } else {
      if (runAttemptCount < 3) Result.retry() else Result.failure()
    }
  }

  companion object {
    const val KEY_FORCE_REFRESH = "force_refresh"
  }
}

object CatalogSyncScheduler {
  const val UNIQUE_ONE_TIME_WORK = "pokerealm_catalog_sync_once"
  const val UNIQUE_PERIODIC_WORK = "pokerealm_catalog_sync_periodic"

  fun scheduleInitialAndPeriodicSync(
    context: Context,
    shouldRunImmediateSync: Boolean = true,
    policy: CatalogCachePolicy = CatalogCachePolicy(),
  ) {
    val constraints =
      Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    val workManager = WorkManager.getInstance(context)
    if (shouldRunImmediateSync) {
      val oneTimeRequest =
        OneTimeWorkRequestBuilder<CatalogSyncWorker>()
          .setConstraints(constraints)
          .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
          .build()
      workManager.enqueueUniqueWork(UNIQUE_ONE_TIME_WORK, ExistingWorkPolicy.KEEP, oneTimeRequest)
    }

    val intervalDays = policy.periodicSyncIntervalDays.coerceAtLeast(1L)
    val periodicRequest =
      PeriodicWorkRequestBuilder<CatalogSyncWorker>(intervalDays, TimeUnit.DAYS)
        .setConstraints(constraints)
        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
        .build()

    workManager.enqueueUniquePeriodicWork(
      UNIQUE_PERIODIC_WORK,
      ExistingPeriodicWorkPolicy.KEEP,
      periodicRequest,
    )
  }
}
