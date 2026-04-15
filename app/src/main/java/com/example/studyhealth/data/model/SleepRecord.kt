package com.example.studyhealth.data.model

/**
 * 睡眠记录数据模型
 *
 * 用于存储用户的每日睡眠记录
 * 这个类会被用于：
 * 1. Firestore 数据库的序列化/反序列化
 * 2. UI 层显示睡眠记录
 * 3. 统计模块计算平均睡眠时长
 *
 * @property id 记录唯一标识符（Firestore 文档 ID）
 * @property userId 用户 ID（关联到 Firebase Auth UID）
 * @property date 记录日期（时间戳，毫秒）
 * @property bedTime 入睡时间（HH:MM 格式字符串）
 * @property wakeTime 起床时间（HH:MM 格式字符串）
 * @property duration 睡眠时长（小时，Float 类型）
 * @property createdAt 创建时间（时间戳，毫秒）
 * @property updatedAt 最后更新时间（时间戳，毫秒）
 *
 * Firestore 数据结构：
 * sleepRecords/
 *   └── {recordId}/
 *       ├── id
 *       ├── userId
 *       ├── date
 *       ├── bedTime
 *       ├── wakeTime
 *       ├── duration
 *       ├── createdAt
 *       └── updatedAt
 */
data class SleepRecord(
    val id: String = "",
    val userId: String = "",
    val date: Long = System.currentTimeMillis(),
    val bedTime: String = "",  // "HH:MM" 格式
    val wakeTime: String = "",  // "HH:MM" 格式
    val duration: Float = 0f,  // 小时
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    /**
     * 获取日期字符串（yyyy年MM月dd日 格式）
     *
     * @return 日期字符串
     */
    fun getDateStringCN(): String {
        val calendar = java.util.Calendar.getInstance()
        calendar.timeInMillis = date
        return "${calendar.get(java.util.Calendar.YEAR)}-" +
                "${(calendar.get(java.util.Calendar.MONTH) + 1).toString().padStart(2, '0')}-" +
                "${calendar.get(java.util.Calendar.DAY_OF_MONTH).toString().padStart(2, '0')}"
    }
}

