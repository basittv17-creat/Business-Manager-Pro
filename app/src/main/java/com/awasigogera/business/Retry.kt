package com.awasigogera.business

import android.content.Context
import androidx.work.*
import java.util.concurrent.TimeUnit

internal val ledgerLock=Any()
class Retry(context:Context,parameters:WorkerParameters):Worker(context,parameters) {
    override fun doWork():Result=synchronized(ledgerLock) {
        val cloud=Cloud(applicationContext)
        val owner=inputData.getString("scope")?:return Result.failure()
        if(inputData.getString("session")!=cloud.sessionId()) return Result.failure()
        try {
            val u=cloud.resume()?:return Result.failure()
            if(!cloud.online) return retryTransient()
            if(u.change || u.email!=owner) return Result.failure()
            Store(applicationContext,owner=owner,actor=u.email).use { db->
                if(db.state().second) cloud.sync(u,owner,db)
            }
            Result.success()
        } catch(_:java.io.IOException) { retryTransient() }
        catch(_:Unavailable) { retryTransient() }
        catch(_:Quota) { retryTransient() }
        catch(_:Exception) { Result.failure() }
    }

    private fun retryTransient():Result = if(runAttemptCount<5) Result.retry() else Result.failure()
}
internal fun MainActivity.enqueuePending() {
    if(user?.email!=owner || owner.isEmpty()) return
    val request=OneTimeWorkRequest.Builder(Retry::class.java)
        .setInputData(Data.Builder().putString("scope",owner).putString("session",cloud.sessionId()).build())
        .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
        .setInitialDelay(15,TimeUnit.SECONDS)
        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL,60,TimeUnit.SECONDS).build()
    WorkManager.getInstance(applicationContext).enqueueUniqueWork("business-pending",ExistingWorkPolicy.REPLACE,request)
}
