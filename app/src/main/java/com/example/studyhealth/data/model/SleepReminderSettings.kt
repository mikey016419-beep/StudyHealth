package com.example.studyhealth.data.model

/**
 * 作息提醒设置数据模型
 * 
 * 用于存储用户的作息提醒配置
 * 
 * @property enabled 是否启用作息提醒
 * @property wakeUpTime 起床提醒时间（HH:MM 格式）
 * @property bedTime 睡觉提醒时间（HH:MM 格式）
 */
data class SleepReminderSettings(
    val enabled: Boolean = false,
    val wakeUpTime: String = "07:00",  // 默认 7:00
    val bedTime: String = "23:00"       // 默认 23:00
) {
    /**
     * 解析时间字符串为小时和分钟
     * 
     * @param timeString "HH:MM" 格式的时间字符串
     * @return Pair<小时, 分钟>
     */
    fun parseTime(timeString: String): Pair<Int, Int> {
        val parts = timeString.split(":")
        if (parts.size != 2) return Pair(7, 0)
        return Pair(parts[0].toIntOrNull() ?: 7, parts[1].toIntOrNull() ?: 0)
    }
    
    /**
     * 验证时间格式
     */
    fun isValidTime(timeString: String): Boolean {
        val parts = timeString.split(":")
        if (parts.size != 2) return false
        val hour = parts[0].toIntOrNull() ?: return false
        val minute = parts[1].toIntOrNull() ?: return false
        return hour in 0..23 && minute in 0..59
    }
}

