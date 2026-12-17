package com.javier.christmastv

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import java.util.Calendar

class MorningWakeReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_MORNING_WAKE = "com.javier.christmastv.ACTION_MORNING_WAKE"
        const val ACTION_TEST_WAKE = "com.javier.christmastv.TEST_MORNING_WAKE"
        const val ACTION_TEST_60S_WAKE = "com.javier.christmastv.TEST_60S_WAKE"
        private const val REQUEST_CODE_DAILY = 65015
        private const val REQUEST_CODE_TEST = 65099

        // Fires at 6:50:15 AM every day (75 seconds after Google Home wakes the Sony TV at 6:49 AM)
        private const val WAKE_HOUR = 6
        private const val WAKE_MINUTE = 50
        private const val WAKE_SECOND = 15

        private fun scheduleAlarmClock(context: Context, triggerAtMillis: Long, requestCode: Int, action: String) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, MorningWakeReceiver::class.java).apply {
                this.action = action
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val showIntent = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            try {
                // setAlarmClock() is strictly exempt from Android Doze / Sony Bravia deep sleep!
                val info = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)
                alarmManager.setAlarmClock(info, pendingIntent)
            } catch (_: SecurityException) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        }

        fun scheduleNextMorningWake(context: Context) {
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
            scheduleAlarmClock(context, target.timeInMillis, REQUEST_CODE_DAILY, ACTION_MORNING_WAKE)
        }

        fun scheduleTest60sWake(context: Context) {
            val triggerAt = System.currentTimeMillis() + 60_000L
            scheduleAlarmClock(context, triggerAt, REQUEST_CODE_TEST, ACTION_TEST_WAKE)
        }
    }

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return

        if (action == ACTION_TEST_60S_WAKE) {
            scheduleTest60sWake(context)
            return
        }

        // Always re-arm tomorrow's 6:50:15 AM alarm
        scheduleNextMorningWake(context)

        if (action == ACTION_MORNING_WAKE || action == ACTION_TEST_WAKE) {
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
