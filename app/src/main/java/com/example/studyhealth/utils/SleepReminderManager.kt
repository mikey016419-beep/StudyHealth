package com.example.studyhealth.utils

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.studyhealth.data.model.SleepReminderSettings
import java.util.Calendar

/**
 * 作息提醒管理器
 * 
 * 负责设置和管理作息提醒的定时任务
 * 使用 AlarmManager 实现定时提醒
 */
object SleepReminderManager {
    
    // 起床提醒的请求码
    private const val WAKE_UP_REQUEST_CODE = 1001
    
    // 睡觉提醒的请求码
    private const val BED_TIME_REQUEST_CODE = 1002
    
    /**
     * 设置作息提醒
     * 
     * @param context 上下文
     * @param settings 提醒设置
     */
    fun setReminders(context: Context, settings: SleepReminderSettings) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        
        if (settings.enabled) {
            // 设置起床提醒
            setWakeUpReminder(context, alarmManager, settings.wakeUpTime)
            
            // 设置睡觉提醒
            setBedTimeReminder(context, alarmManager, settings.bedTime)
        } else {
            // 取消所有提醒
            cancelAllReminders(context, alarmManager)
        }
    }
    
    /**
     * 设置起床提醒
     */
    private fun setWakeUpReminder(
        context: Context,
        alarmManager: AlarmManager,
        timeString: String
    ) {
        val (hour, minute) = parseTime(timeString)
        
        // 创建 Intent
        val intent = Intent(context, SleepReminderReceiver::class.java).apply {
            putExtra("type", "wake_up")
            putExtra("title", "Wake up")
            putExtra("message", "Time to wake up! A new day begins!")
        }
        
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            WAKE_UP_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        // 计算下次提醒时间
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            
            // 如果时间已过，设置为明天
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        
        // 设置重复提醒（每天）
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                pendingIntent
            )
        } else {
            alarmManager.setRepeating(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                AlarmManager.INTERVAL_DAY,
                pendingIntent
            )
        }
    }
    
    /**
     * 设置睡觉提醒
     */
    private fun setBedTimeReminder(
        context: Context,
        alarmManager: AlarmManager,
        timeString: String
    ) {
        val (hour, minute) = parseTime(timeString)
        
        // 创建 Intent
        val intent = Intent(context, SleepReminderReceiver::class.java).apply {
            putExtra("type", "bed_time")
            putExtra("title", "Bedtime")
            putExtra("message", "Time to sleep! Rest well for tomorrow.")
        }
        
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            BED_TIME_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        // 计算下次提醒时间
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            
            // 如果时间已过，设置为明天
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        
        // 设置重复提醒（每天）
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                pendingIntent
            )
        } else {
            alarmManager.setRepeating(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                AlarmManager.INTERVAL_DAY,
                pendingIntent
            )
        }
    }
    
    /**
     * 取消所有提醒
     */
    private fun cancelAllReminders(context: Context, alarmManager: AlarmManager) {
        // 取消起床提醒
        val wakeUpIntent = Intent(context, SleepReminderReceiver::class.java)
        val wakeUpPendingIntent = PendingIntent.getBroadcast(
            context,
            WAKE_UP_REQUEST_CODE,
            wakeUpIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(wakeUpPendingIntent)
        
        // 取消睡觉提醒
        val bedTimeIntent = Intent(context, SleepReminderReceiver::class.java)
        val bedTimePendingIntent = PendingIntent.getBroadcast(
            context,
            BED_TIME_REQUEST_CODE,
            bedTimeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(bedTimePendingIntent)
    }
    
    /**
     * 解析时间字符串
     */
    private fun parseTime(timeString: String): Pair<Int, Int> {
        val parts = timeString.split(":")
        if (parts.size != 2) return Pair(7, 0)
        return Pair(parts[0].toIntOrNull() ?: 7, parts[1].toIntOrNull() ?: 0)
    }
}

