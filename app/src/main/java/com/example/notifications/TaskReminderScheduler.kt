package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.model.TaskItem
import com.example.model.TaskStatus
import java.util.Calendar

class TaskReminderScheduler(private val context: Context) {

    private val alarmManager: AlarmManager?
        get() = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    fun scheduleIfNeeded(task: TaskItem) {
        if (!task.reminderEnabled || task.status == TaskStatus.COMPLETED || task.dueDateMillis == null) {
            cancel(task.id)
            return
        }
        val triggerAtMillis = computeTriggerMillis(task.dueDateMillis, task.dueTimeMinutes)
        if (triggerAtMillis <= System.currentTimeMillis()) {
            cancel(task.id)
            return
        }

        TaskReminderReceiver.ensureChannel(context)
        val pendingIntent = buildPendingIntent(
            taskId = task.id,
            title = task.title,
            body = task.description
        )
        alarmManager?.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent
        )
    }

    fun cancel(taskId: Long) {
        val intent = Intent(context, TaskReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            taskId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager?.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    private fun buildPendingIntent(
        taskId: Long,
        title: String,
        body: String
    ): PendingIntent {
        val intent = Intent(context, TaskReminderReceiver::class.java).apply {
            putExtra(TaskReminderReceiver.EXTRA_TASK_ID, taskId)
            putExtra(TaskReminderReceiver.EXTRA_TASK_TITLE, title)
            putExtra(TaskReminderReceiver.EXTRA_TASK_BODY, body)
        }
        return PendingIntent.getBroadcast(
            context,
            taskId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val DEFAULT_HOUR = 9
        private const val DEFAULT_MINUTE = 0

        fun computeTriggerMillis(dueDateMillis: Long, dueTimeMinutes: Int?): Long {
            val hour = if (dueTimeMinutes != null) dueTimeMinutes / 60 else DEFAULT_HOUR
            val minute = if (dueTimeMinutes != null) dueTimeMinutes % 60 else DEFAULT_MINUTE
            return Calendar.getInstance().apply {
                timeInMillis = dueDateMillis
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }
    }
}
