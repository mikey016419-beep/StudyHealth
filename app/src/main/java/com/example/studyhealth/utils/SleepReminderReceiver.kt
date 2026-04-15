package com.example.studyhealth.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.studyhealth.MainActivity
import com.example.studyhealth.R

/**
 * 作息提醒广播接收器
 * 
 * 当 AlarmManager 触发提醒时，会调用此接收器
 * 接收器负责显示通知
 */
class SleepReminderReceiver : BroadcastReceiver() {
    
    companion object {
        private const val CHANNEL_ID = "sleep_reminder_channel"
        private const val CHANNEL_NAME = "Sleep Reminder"
    }
    
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("title") ?: "Sleep Reminder"
        val message = intent.getStringExtra("message") ?: "Time to rest"
        
        // 创建通知渠道（Android 8.0+ 需要）
        createNotificationChannel(context)
        
        // 创建通知
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        
        // 创建点击通知后打开的 Intent
        val mainIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            mainIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        // 构建通知
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info) // 使用系统图标
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL) // 声音、振动、指示灯
            .setAutoCancel(true) // 点击后自动取消
            .setContentIntent(pendingIntent)
            .build()
        
        // 显示通知
        val notificationId = System.currentTimeMillis().toInt()
        notificationManager.notify(notificationId, notification)
        
        // 重新设置明天的提醒（因为 setRepeating 在某些设备上可能不可靠）
        // 这里可以调用 SleepReminderManager 重新设置
    }
    
    /**
     * 创建通知渠道（Android 8.0+ 必需）
     */
    private fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Sleep reminder notification channel"
                enableVibration(true)
                enableLights(true)
            }
            
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }
}

