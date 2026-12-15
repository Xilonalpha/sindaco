package com.example.ui

import android.content.Context
import androidx.work.*
import com.example.R
import com.example.data.local.CivicDatabase
import com.example.data.repository.CivicCloudRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.CancellationException
import java.time.*
import java.util.concurrent.TimeUnit

object CitizenReception {
    fun isOpen(now: ZonedDateTime = ZonedDateTime.now(ZoneId.of("Europe/Rome"))): Boolean {
        val local = now.withZoneSameInstant(ZoneId.of("Europe/Rome"))
        return local.dayOfWeek != DayOfWeek.SUNDAY && local.hour in 8..19
    }
    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<CitizenDeliveryWorker>(15, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork("citizen_delivery", ExistingPeriodicWorkPolicy.KEEP, request)
        val immediate = OneTimeWorkRequestBuilder<CitizenDeliveryWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
        // Only one worker type owns the queue; periodic execution handles subsequent attempts.
    }
}

class CitizenDeliveryWorker(context: Context, params: WorkerParameters): CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (!CitizenReception.isOpen()) return Result.success()
        val dao = CivicDatabase.getInstance(applicationContext).civicDao()
        return try {
            val pending = dao.getUnsyncedLocalCitizenReports()
            if (pending.isEmpty()) return Result.success()
            val auth = Firebase.auth
            val user = auth.currentUser ?: withTimeout(15000L) { auth.signInAnonymously().await().user } ?: return Result.retry()
            if (!user.isAnonymous) return Result.success()
            val repo = CivicCloudRepository(FirebaseFirestore.getInstance(applicationContext.getString(R.string.firestore_database_id)), context = applicationContext)
            for (report in pending) {
                if (!CitizenReception.isOpen() || auth.currentUser?.uid != user.uid || auth.currentUser?.isAnonymous != true) break
                val result = withTimeout(30000L) { repo.createCitizenReport(user.uid, report.toCitizenReportDoc()) }
                if (result.isFailure) return Result.retry()
                dao.markLocalCitizenReportSynced(report.localId)
                kotlinx.coroutines.delay(3100L)
            }
            Result.success()
        } catch (e: TimeoutCancellationException) { Result.retry() }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { Result.retry() }
    }
}
