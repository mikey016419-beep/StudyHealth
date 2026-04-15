package com.example.studyhealth.data.model

/**
 * 健康日志数据模型
 *
 * 用于存储用户的健康状态记录
 * 这个类会被用于：
 * 1. Firestore 数据库的序列化/反序列化
 * 2. UI 层显示健康日志列表
 * 3. 统计模块分析健康趋势
 *
 * @property id 日志唯一标识符（Firestore 文档 ID）
 * @property userId 用户 ID（关联到 Firebase Auth UID）
 * @property status 健康状态（GOOD=良好，TIRED=疲劳，UNCOMFORTABLE=不适）
 * @property note 备注信息
 * @property date 记录日期（时间戳，毫秒）
 * @property createdAt 创建时间（时间戳，毫秒）
 * @property updatedAt 最后更新时间（时间戳，毫秒）
 *
 * Firestore 数据结构：
 * healthLogs/
 *   └── {logId}/
 *       ├── id
 *       ├── userId
 *       ├── status
 *       ├── note
 *       ├── date
 *       ├── createdAt
 *       └── updatedAt
 */
data class HealthLog(
    val id: String = "",
    val userId: String = "",
    val status: HealthStatus = HealthStatus.GOOD,
    val note: String = "",
    val date: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    /**
     * 健康状态枚举
     */
    enum class HealthStatus {
        GOOD,           // 良好
        TIRED,          // 疲劳
        UNCOMFORTABLE    // 不适
    }

    /**
     * 获取状态的中文名称
     *
     * @return 状态中文名称
     */
    fun getStatusText(): String {
        return when (status) {
            HealthStatus.GOOD -> "Good"
            HealthStatus.TIRED -> "Tired"
            HealthStatus.UNCOMFORTABLE -> "Uncomfortable"
        }
    }

    /**
     * 判断是否是今天的记录
     *
     * @return true 表示今天，false 表示不是今天
     */
    fun isToday(): Boolean {
        val today = java.util.Calendar.getInstance()
        val logDate = java.util.Calendar.getInstance()
        logDate.timeInMillis = date

        return today.get(java.util.Calendar.YEAR) == logDate.get(java.util.Calendar.YEAR) &&
                today.get(java.util.Calendar.DAY_OF_YEAR) == logDate.get(java.util.Calendar.DAY_OF_YEAR)
    }

    /**
     * 获取日期字符串（yyyy-MM-dd 格式）
     *
     * @return 日期字符串
     */
    fun getDateString(): String {
        val calendar = java.util.Calendar.getInstance()
        calendar.timeInMillis = date
        return "${calendar.get(java.util.Calendar.YEAR)}-" +
                "${(calendar.get(java.util.Calendar.MONTH) + 1).toString().padStart(2, '0')}-" +
                "${calendar.get(java.util.Calendar.DAY_OF_MONTH).toString().padStart(2, '0')}"
    }

    /**
     * 获取时间字符串（yyyy-MM-dd HH:mm 格式）
     *
     * @return 时间字符串
     */
    fun getDateTimeString(): String {
        val calendar = java.util.Calendar.getInstance()
        calendar.timeInMillis = date
        return "${calendar.get(java.util.Calendar.YEAR)}-" +
                "${(calendar.get(java.util.Calendar.MONTH) + 1).toString().padStart(2, '0')}-" +
                "${calendar.get(java.util.Calendar.DAY_OF_MONTH).toString().padStart(2, '0')} " +
                "${calendar.get(java.util.Calendar.HOUR_OF_DAY).toString().padStart(2, '0')}:" +
                "${calendar.get(java.util.Calendar.MINUTE).toString().padStart(2, '0')}"
    }
}

