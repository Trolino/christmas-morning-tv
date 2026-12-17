package com.javier.christmastv

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import java.util.Calendar

class MorningWakeReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_MORNING_WAKE = "com.javier.christmastv.ACTION_MORNING_WAKE"
        const val ACTION_TEST_WAKE = "com.javier.christmastv.TEST_MORNING_WAKE"
        private const val REQUEST_CODE = 65015

        // Fires at 6:50:15 AM every day (15 seconds after Google Home wakes the Sony TV at 6:50:00 AM)
        private const val WAKE_HOUR = 6
        private const val WAKE_MINUTE = 50
        private const val WAKE_SECOND = 15

        fun scheduleNextMorningWake(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, MorningWakeReceiver::class.java).apply {
                action = ACTION_MORNING_WAKE
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val now = Calendar.getInstance()
            val target = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, WAKE_HOUR)
                set(Calendar.MINUTE, WAKE_MINUTE)
                set(Calendar.SECOND, WAKE_SECOND)
                set(Calendar.MILLISECOND, 0)
            }
            if (!target.after(now)) {
                target.add(Calendar.DAY_OF_YEAR, 1)
            }

            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, target.timeInMillis, pendingIntent)
                } else {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, target.timeInMillis, pendingIntent)
                }
            } catch (_: SecurityException) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, target.timeInMillis, pendingIntent)
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return

        // Always re-arm the next morning's 6:50:15 AM alarm
        scheduleNextMorningWake(context)

        if (action == ACTION_MORNING_WAKE || action == ACTION_TEST_WAKE) {
            // Brief wake lock so the TV doesn't dim during launch
            val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            @Suppress("DEPRECATION")
            val wl = pm.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "ChristmasMorningTV:MorningWake"
            )
            try {
                wl.acquire(10_000L)
            } catch (_: Exception) {
            }

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            }
            context.startActivity(launchIntent)
        }
    }
}
