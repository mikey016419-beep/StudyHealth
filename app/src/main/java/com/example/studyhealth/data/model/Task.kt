package com.example.studyhealth.data.model

/**
 * 任务数据模型
 * 
 * 用于存储用户的学习任务
 * 这个类会被用于：
 * 1. Firestore 数据库的序列化/反序列化
 * 2. UI 层显示任务列表
 * 3. 统计模块计算任务完成率
 * 
 * @property id 任务唯一标识符（Firestore 文档 ID）
 * @property userId 用户 ID（关联到 Firebase Auth UID）
 * @property title 任务标题
 * @property description 任务描述
 * @property deadline 截止时间（时间戳，毫秒，null 表示无截止时间）
 * @property priority 优先级（HIGH=高，MEDIUM=中，LOW=低）
 * @property completed 是否完成
 * @property createdAt 创建时间（时间戳，毫秒）
 * @property updatedAt 最后更新时间（时间戳，毫秒）
 * @property completedAt 完成时间（时间戳，毫秒，null 表示未完成）
 * 
 * Firestore 数据结构：
 * tasks/
 *   └── {taskId}/
 *       ├── id
 *       ├── userId
 *       ├── title
 *       ├── description
 *       ├── deadline
 *       ├── priority
 *       ├── completed
 *       ├── createdAt
 *       ├── updatedAt
 *       └── completedAt
 */
data class Task(
    val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val deadline: Long? = null,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val completed: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
) {
    /**
     * 任务优先级枚举
     */
    enum class TaskPriority {
        HIGH,    // 高优先级
        MEDIUM,  // 中优先级
        LOW      // 低优先级
    }
    
    /**
     * 获取优先级的中文名称
     * 
     * @return 优先级中文名称
     */
    fun getPriorityText(): String {
        return when (priority) {
            TaskPriority.HIGH -> "High"
            TaskPriority.MEDIUM -> "Medium"
            TaskPriority.LOW -> "Low"
        }
    }
    
    /**
     * 判断任务是否已过期
     * 
     * @return true 表示已过期，false 表示未过期或无截止时间
     */
    fun isOverdue(): Boolean {
        if (deadline == null || completed) return false
        return System.currentTimeMillis() > deadline
    }
    
    /**
     * 获取截止时间的日期字符串（yyyy-MM-dd 格式）
     * 
     * @return 日期字符串，如果无截止时间返回 "无截止时间"
     */
    fun getDeadlineDateString(): String {
        if (deadline == null) return "No deadline"
        
        val calendar = java.util.Calendar.getInstance()
        calendar.timeInMillis = deadline
        return "${calendar.get(java.util.Calendar.YEAR)}-" +
                "${(calendar.get(java.util.Calendar.MONTH) + 1).toString().padStart(2, '0')}-" +
                "${calendar.get(java.util.Calendar.DAY_OF_MONTH).toString().padStart(2, '0')}"
    }
    
    /**
     * 获取截止时间的时间字符串（HH:mm 格式）
     * 
     * @return 时间字符串
     */
    fun getDeadlineTimeString(): String {
        if (deadline == null) return ""
        
        val calendar = java.util.Calendar.getInstance()
        calendar.timeInMillis = deadline
        return "${calendar.get(java.util.Calendar.HOUR_OF_DAY).toString().padStart(2, '0')}:" +
                "${calendar.get(java.util.Calendar.MINUTE).toString().padStart(2, '0')}"
    }
    
    /**
     * 获取剩余天数
     * 
     * @return 剩余天数，负数表示已过期，null 表示无截止时间
     */
    fun getDaysRemaining(): Int? {
        if (deadline == null) return null
        
        val now = System.currentTimeMillis()
        val diff = deadline - now
        return (diff / (1000 * 60 * 60 * 24)).toInt()
    }
    
    /**
     * 判断是否是今天创建的任务
     * 
     * @return true 表示今天创建，false 表示不是今天创建
     */
    fun isCreatedToday(): Boolean {
        val today = java.util.Calendar.getInstance()
        val taskDate = java.util.Calendar.getInstance()
        taskDate.timeInMillis = createdAt
        
        return today.get(java.util.Calendar.YEAR) == taskDate.get(java.util.Calendar.YEAR) &&
                today.get(java.util.Calendar.DAY_OF_YEAR) == taskDate.get(java.util.Calendar.DAY_OF_YEAR)
    }
    
    /**
     * 判断是否是本周创建的任务
     * 
     * @return true 表示本周创建，false 表示不是本周创建
     */
    fun isCreatedThisWeek(): Boolean {
        val today = java.util.Calendar.getInstance()
        val taskDate = java.util.Calendar.getInstance()
        taskDate.timeInMillis = createdAt
        
        return today.get(java.util.Calendar.YEAR) == taskDate.get(java.util.Calendar.YEAR) &&
                today.get(java.util.Calendar.WEEK_OF_YEAR) == taskDate.get(java.util.Calendar.WEEK_OF_YEAR)
    }
    
    /**
     * 判断是否是本周完成的任务
     * 
     * @return true 表示本周完成，false 表示不是本周完成或未完成
     */
    fun isCompletedThisWeek(): Boolean {
        if (completedAt == null) return false
        
        val today = java.util.Calendar.getInstance()
        val taskDate = java.util.Calendar.getInstance()
        taskDate.timeInMillis = completedAt
        
        return today.get(java.util.Calendar.YEAR) == taskDate.get(java.util.Calendar.YEAR) &&
                today.get(java.util.Calendar.WEEK_OF_YEAR) == taskDate.get(java.util.Calendar.WEEK_OF_YEAR)
    }
}

