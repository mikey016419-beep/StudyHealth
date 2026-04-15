package com.example.studyhealth.data.model

import com.google.firebase.firestore.PropertyName

/**
 * 番茄专注记录数据模型
 * 
 * 用于存储用户的每次番茄专注会话记录
 * 这个类会被用于：
 * 1. Firestore 数据库的序列化/反序列化
 * 2. UI 层显示专注历史
 * 3. 统计模块计算专注时长
 * 
 * @property id 记录唯一标识符（Firestore 文档 ID）
 * @property userId 用户 ID（关联到 Firebase Auth UID）
 * @property startTime 开始时间（时间戳，毫秒）
 * @property endTime 结束时间（时间戳，毫秒）
 * @property duration 实际专注时长（分钟）
 * @property isCompleted 是否完成（true=完成，false=中断）
 * @property type 类型（focus=专注时间，break=休息时间）
 * @property createdAt 创建时间（时间戳，毫秒）
 * 
 * Firestore 数据结构：
 * focusSessions/
 *   └── {sessionId}/
 *       ├── id
 *       ├── userId
 *       ├── startTime
 *       ├── endTime
 *       ├── duration
 *       ├── isCompleted
 *       ├── type
 *       └── createdAt
 */
data class FocusSession(
    val id: String = "",
    val userId: String = "",
    val startTime: Long = 0L,
    val endTime: Long = 0L,
    val duration: Int = 0,  // 分钟
    
    // 注意：属性名为 completed 而不是 isCompleted
    // 这是为了与 Firestore 字段名保持一致
    // Firestore 会自动将 isCompleted 转换为 completed，导致字段名不匹配
    val completed: Boolean = false,
    
    val type: String = "FOCUS",  // "FOCUS" 或 "BREAK"
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val TYPE_FOCUS = "FOCUS"
        const val TYPE_BREAK = "BREAK"
    }
    
    /**
     * 获取专注时长（小时）
     * 
     * @return 专注时长，精确到一位小数
     */
    fun getDurationInHours(): Float {
        return duration / 60f
    }
    
    /**
     * 获取日期字符串（yyyy-MM-dd 格式）
     * 
     * @return 日期字符串
     */
    fun getDateString(): String {
        val calendar = java.util.Calendar.getInstance()
        calendar.timeInMillis = startTime
        return "${calendar.get(java.util.Calendar.YEAR)}-" +
                "${(calendar.get(java.util.Calendar.MONTH) + 1).toString().padStart(2, '0')}-" +
                "${calendar.get(java.util.Calendar.DAY_OF_MONTH).toString().padStart(2, '0')}"
    }
    
    /**
     * 获取时间字符串（HH:mm 格式）
     * 
     * @return 时间字符串
     */
    fun getTimeString(): String {
        val calendar = java.util.Calendar.getInstance()
        calendar.timeInMillis = startTime
        return "${calendar.get(java.util.Calendar.HOUR_OF_DAY).toString().padStart(2, '0')}:" +
                "${calendar.get(java.util.Calendar.MINUTE).toString().padStart(2, '0')}"
    }
    
    /**
     * 判断是否是今天的记录
     * 
     * @return true 表示今天，false 表示不是今天
     */
    fun isToday(): Boolean {
        val today = java.util.Calendar.getInstance()
        val sessionDate = java.util.Calendar.getInstance()
        sessionDate.timeInMillis = startTime
        
        return today.get(java.util.Calendar.YEAR) == sessionDate.get(java.util.Calendar.YEAR) &&
                today.get(java.util.Calendar.DAY_OF_YEAR) == sessionDate.get(java.util.Calendar.DAY_OF_YEAR)
    }
    
    /**
     * 判断是否是本周的记录
     * 
     * @return true 表示本周，false 表示不是本周
     */
    fun isThisWeek(): Boolean {
        val today = java.util.Calendar.getInstance()
        val sessionDate = java.util.Calendar.getInstance()
        sessionDate.timeInMillis = startTime
        
        return today.get(java.util.Calendar.YEAR) == sessionDate.get(java.util.Calendar.YEAR) &&
                today.get(java.util.Calendar.WEEK_OF_YEAR) == sessionDate.get(java.util.Calendar.WEEK_OF_YEAR)
    }
}

