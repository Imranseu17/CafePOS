package com.example.cafepos.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.cafepos.data.repository.PosRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit

class OrderSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface OrderSyncWorkerEntryPoint {
        fun posRepository(): PosRepository
    }

    override suspend fun doWork(): Result {
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            OrderSyncWorkerEntryPoint::class.java
        )
        val posRepository = entryPoint.posRepository()

        val unsyncedOrders = posRepository.getUnsyncedOrders()
        if (unsyncedOrders.isEmpty()) {
            return Result.success()
        }

        // Send in creation order (createdAtServerTime ASC)
        val sortedOrders = unsyncedOrders.sortedBy { it.order.createdAtServerTime }

        var hasFailure = false

        for (orderWithDetails in sortedOrders) {
            // Stop processing if this order was already marked FAILED (>= 5 attempts)
            if (orderWithDetails.order.status == "FAILED") {
                continue
            }

            val success = posRepository.syncSingleOrder(orderWithDetails)
            if (!success) {
                hasFailure = true
                // Network failure or HTTP 500
                break
            }
        }

        return if (hasFailure) {
            if (runAttemptCount < 5) {
                Result.retry()
            } else {
                Result.failure()
            }
        } else {
            Result.success()
        }
    }

    companion object {
        fun enqueue(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val workRequest = OneTimeWorkRequestBuilder<OrderSyncWorker>()
                .setConstraints(constraints)
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    10, TimeUnit.SECONDS
                )
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                "ORDER_SYNC_WORK",
                ExistingWorkPolicy.REPLACE,
                workRequest
            )
        }
    }
}
