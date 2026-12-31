package com.hermes.nativeagent.core.cron

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.hermes.nativeagent.HermesApp
import com.hermes.nativeagent.R
import com.hermes.nativeagent.core.agent.AgentRunCallbacks
import com.hermes.nativeagent.data.model.MessageRole
import com.hermes.nativeagent.data.model.UiMessage
import java.util.UUID
import java.util.concurrent.TimeUnit

class CronScheduler(private val context: Context) {

    fun schedule(jobId: String, intervalMinutes: Long) {
        val safeInterval = intervalMinutes.coerceAtLeast(15L)
        val work = PeriodicWorkRequestBuilder<CronWorker>(safeInterval, TimeUnit.MINUTES)
            .setInputData(workDataOf(KEY_JOB_ID to jobId))
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            workName(jobId),
            ExistingPeriodicWorkPolicy.UPDATE,
            work
        )
    }

    fun cancel(jobId: String) {
        WorkManager.getInstance(context).cancelUniqueWork(workName(jobId))
    }

    fun runNow(jobId: String) {
        val req = OneTimeWorkRequestBuilder<CronWorker>()
            .setInputData(workDataOf(KEY_JOB_ID to jobId))
            .build()
        WorkManager.getInstance(context).enqueue(req)
    }

    private fun workName(jobId: String) = "hermes_cron_$jobId"

    companion object {
        const val KEY_JOB_ID = "cron_job_id"
    }
}

class CronWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? HermesApp ?: return Result.failure()
        val jobId = inputData.getString(CronScheduler.KEY_JOB_ID) ?: return Result.failure()
        val job = app.database.listCronJobs().firstOrNull { it.id == jobId } ?: return Result.success()
        if (!job.enabled) return Result.success()

        return try {
            val userMsg = UiMessage(
                id = UUID.randomUUID().toString(),
                sessionId = "cron_$jobId",
                role = MessageRole.USER,
                content = job.prompt,
                createdAt = System.currentTimeMillis()
            )
            // Cron runs non-interactively: allow SAFE tools only and auto-deny interactive/root actions.
            val cronEngine = com.hermes.nativeagent.core.agent.AgentEngine(
                router = app.providerRouter,
                toolRegistry = app.toolRegistry,
                approvalGate = com.hermes.nativeagent.core.tools.ApprovalGate(
                    policySupplier = { com.hermes.nativeagent.data.model.ApprovalPolicy.AUTO_SAFE },
                    autoDenyInteractive = true
                ),
                promptBuilder = app.promptBuilder
            )
            val reply = cronEngine.runTurn(
                sessionHistory = listOf(userMsg),
                assistantMessageId = UUID.randomUUID().toString(),
                sessionId = "cron_$jobId",
                maxSteps = 6,
                temperature = app.settingsRepository.current.temperature,
                remoteGatewayMode = app.settingsRepository.current.agentMode ==
                    com.hermes.nativeagent.data.model.AgentMode.REMOTE_GATEWAY,
                excludedTools = setOf("clarify", "todo_write"),
                callbacks = AgentRunCallbacks(
                    onStatus = {},
                    onAssistantUpdated = {}
                )
            )
            val summary = reply.content.take(400)
            app.database.upsertCronJob(
                job.copy(
                    lastRunAt = System.currentTimeMillis(),
                    lastStatus = "Berhasil",
                    lastSummary = summary
                )
            )
            app.inboxStore.push(
                kind = com.hermes.nativeagent.data.model.InboxKind.ROUTINE,
                title = job.title,
                body = summary,
                sessionId = null
            )
            postNotification(job.title, summary)
            Result.success()
        } catch (e: Exception) {
            val err = e.message ?: e.javaClass.simpleName
            app.database.upsertCronJob(
                job.copy(
                    lastRunAt = System.currentTimeMillis(),
                    lastStatus = "Gagal",
                    lastSummary = err.take(240)
                )
            )
            app.inboxStore.push(
                kind = com.hermes.nativeagent.data.model.InboxKind.ERROR,
                title = "Routine gagal: ${job.title}",
                body = err.take(240),
                sessionId = null
            )
            postNotification("Gagal: ${job.title}", err.take(200))
            Result.success()
        }
    }

    private fun postNotification(title: String, body: String) {
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val notification = NotificationCompat.Builder(applicationContext, HermesApp.CHANNEL_CRON)
            .setSmallIcon(R.drawable.ic_stat_hermes)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .build()
        runCatching { nm.notify(title.hashCode(), notification) }
    }
}
