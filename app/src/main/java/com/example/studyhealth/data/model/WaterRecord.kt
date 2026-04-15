package com.example.studyhealth.data.model

/**
 * 饮水记录数据模型
 *
 * 用于存储用户的每日饮水记录
 * 这个类会被用于：
 * 1. Firestore 数据库的序列化/反序列化
 * 2. UI 层显示饮水记录
 * 3. 统计模块计算日均饮水量
 *
 * @property id 记录唯一标识符（Firestore 文档 ID）
 * @property userId 用户 ID（关联到 Firebase Auth UID）
 * @property amount 饮水量（毫升）
 * @property timestamp 记录时间（时间戳，毫秒）
 * @property createdAt 创建时间（时间戳，毫秒）
 *
 * Firestore 数据结构：
 * waterRecords/
 *   └── {recordId}/
 *       ├── id
 *       ├── userId
 *       ├── amount
 *       ├── timestamp
 *       └── createdAt
 */
data class WaterRecord(
    val id: String = "",
    val userId: String = "",
    val amount: Int = 0,  // 毫升
    val timestamp: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
) {
    /**
     * 获取日期字符串（yyyy-MM-dd 格式）
     *
     * @return 日期字符串
     */
    fun getDateString(): String {
        val calendar = java.util.Calendar.getInstance()
        calendar.timeInMillis = timestamp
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
        calendar.timeInMillis = timestamp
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
        val recordDate = java.util.Calendar.getInstance()
        recordDate.timeInMillis = timestamp

        return today.get(java.util.Calendar.YEAR) == recordDate.get(java.util.Calendar.YEAR) &&
                today.get(java.util.Calendar.DAY_OF_YEAR) == recordDate.get(java.util.Calendar.DAY_OF_YEAR)
    }
}
