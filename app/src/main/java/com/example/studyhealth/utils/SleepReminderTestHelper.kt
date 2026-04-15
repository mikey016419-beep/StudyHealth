package com.example.studyhealth.utils

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

/**
 * 作息提醒测试辅助工具
 * 
 * 用于快速测试提醒功能，可以设置几分钟后的提醒
 * 方便在开发和测试时验证提醒功能是否正常工作
 */
object SleepReminderTestHelper {
    
    // 测试提醒的请求码
    private const val TEST_WAKE_UP_REQUEST_CODE = 2001
    private const val TEST_BED_TIME_REQUEST_CODE = 2002
    
    /**
     * 设置测试提醒（几分钟后触发）
     * 
     * @param context 上下文
     * @param minutesFromNow 几分钟后触发（例如：1 表示1分钟后）
     * @param type 提醒类型："wake_up" 或 "bed_time"
     */
    fun setTestReminder(
        context: Context,
        minutesFromNow: Int,
        type: String = "wake_up"
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        
        // 创建 Intent
        val intent = Intent(context, SleepReminderReceiver::class.java).apply {
            putExtra("type", type)
            putExtra("title", if (type == "wake_up") "Test: Wake up" else "Test: Bedtime")
            putExtra("message", if (type == "wake_up") {
                "Test reminder: Time to wake up! A new day begins!"
            } else {
                "Test reminder: Time to sleep! Rest well for tomorrow."
            })
        }
        
        val requestCode = if (type == "wake_up") {
            TEST_WAKE_UP_REQUEST_CODE
        } else {
            TEST_BED_TIME_REQUEST_CODE
        }
        
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        // 计算触发时间（当前时间 + 指定分钟数）
        val calendar = Calendar.getInstance().apply {
            add(Calendar.MINUTE, minutesFromNow)
        }
        
        // 设置提醒
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                pendingIntent
            )
        } else {
            alarmManager.setExact(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                pendingIntent
            )
        }
    }
    
    /**
     * 取消测试提醒
     */
    fun cancelTestReminders(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        
        // 取消起床测试提醒
        val wakeUpIntent = Intent(context, SleepReminderReceiver::class.java)
        val wakeUpPendingIntent = PendingIntent.getBroadcast(
            context,
            TEST_WAKE_UP_REQUEST_CODE,
            wakeUpIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(wakeUpPendingIntent)
        
        // 取消睡觉测试提醒
        val bedTimeIntent = Intent(context, SleepReminderReceiver::class.java)
        val bedTimePendingIntent = PendingIntent.getBroadcast(
            context,
            TEST_BED_TIME_REQUEST_CODE,
            bedTimeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(bedTimePendingIntent)
    }
}

