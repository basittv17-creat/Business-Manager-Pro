package com.awasigogera.business

import android.content.Context
import androidx.work.*
import java.util.concurrent.TimeUnit

internal val ledgerLock=Any()
class Retry(context:Context,parameters:WorkerParameters):Worker(context,parameters) {
    override fun doWork():Result=synchronized(ledgerLock) {
        val cloud=Cloud(applicationContext)
        val owner=inputData.getString("scope")?:return Result.failure()
        val session=inputData.getString("session")?:return Result.failure()
        if(session.isEmpty() || session!=cloud.sessionId()) return Result.failure()
        try {
            Store(applicationContext,owner=owner,actor=owner).use { db->
                val u=cloud.resume()
                if(u==null) return if(cloud.sessionId()==session) retryTransient() else Result.failure()
                if(!cloud.online) return retryTransient()
                if(u.change || u.email!=owner) return Result.failure()
                runCatching { cloud.reportSyncStatus(owner,db) }
                try { cloud.sync(u,owner,db) }
                catch(e:Exception) {
                    runCatching { if(cloud.online) cloud.reportSyncStatus(owner,db) }
                    throw e
                }
                runCatching { cloud.reportSyncStatus(owner,db) }
            }
            Result.success()
        } catch(_:java.io.IOException) { retryTransient() }
        catch(_:Unavailable) { retryTransient() }
        catch(_:Quota) { retryTransient() }
        catch(_:Exception) { Result.failure() }
    }

    // WorkManager caps exponential backoff; transient outages must not abandon the durable queue.
    private fun retryTransient():Result = Result.retry()
}
internal fun MainActivity.enqueuePending(replace:Boolean=true) {
    val session=cloud.sessionId()
    if(user?.email!=owner || owner.isEmpty() || session.isEmpty()) return
    val request=OneTimeWorkRequest.Builder(Retry::class.java)
        .setInputData(Data.Builder().putString("scope",owner).putString("session",session).build())
        .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
        .setInitialDelay(15,TimeUnit.SECONDS)
        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL,60,TimeUnit.SECONDS).build()
    WorkManager.getInstance(applicationContext).enqueueUniqueWork("business-pending-"+session,
        if(replace) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP,request)
}
