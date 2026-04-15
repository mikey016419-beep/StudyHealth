package com.example.studyhealth.data.model

/**
 * 笔记数据模型
 * 
 * 用于存储用户的学习笔记
 * 这个类会被用于：
 * 1. Firestore 数据库的序列化/反序列化
 * 2. UI 层显示笔记列表
 * 3. 支持笔记搜索和分类
 * 
 * @property id 笔记唯一标识符（Firestore 文档 ID）
 * @property userId 用户 ID（关联到 Firebase Auth UID）
 * @property title 笔记标题
 * @property content 笔记内容
 * @property category 笔记分类（STUDY=学习，LIFE=生活，OTHER=其他）
 * @property createdAt 创建时间（时间戳，毫秒）
 * @property updatedAt 最后更新时间（时间戳，毫秒）
 * 
 * Firestore 数据结构：
 * notes/
 *   └── {noteId}/
 *       ├── id
 *       ├── userId
 *       ├── title
 *       ├── content
 *       ├── category
 *       ├── createdAt
 *       └── updatedAt
 */
data class Note(
    val id: String = "",
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val category: NoteCategory = NoteCategory.STUDY,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    /**
     * 笔记分类枚举
     */
    enum class NoteCategory {
        STUDY,   // 学习
        LIFE,    // 生活
        OTHER    // 其他
    }
    
    /**
     * 获取分类的中文名称
     * 
     * @return 分类中文名称
     */
    fun getCategoryText(): String {
        return when (category) {
            NoteCategory.STUDY -> "Study"
            NoteCategory.LIFE -> "Life"
            NoteCategory.OTHER -> "Other"
        }
    }
    
    /**
     * 获取创建时间的日期字符串（yyyy-MM-dd 格式）
     * 
     * @return 日期字符串
     */
    fun getCreatedDateString(): String {
        val calendar = java.util.Calendar.getInstance()
        calendar.timeInMillis = createdAt
        return "${calendar.get(java.util.Calendar.YEAR)}-" +
                "${(calendar.get(java.util.Calendar.MONTH) + 1).toString().padStart(2, '0')}-" +
                "${calendar.get(java.util.Calendar.DAY_OF_MONTH).toString().padStart(2, '0')}"
    }
    
    /**
     * 获取创建时间的时间字符串（HH:mm 格式）
     * 
     * @return 时间字符串
     */
    fun getCreatedTimeString(): String {
        val calendar = java.util.Calendar.getInstance()
        calendar.timeInMillis = createdAt
        return "${calendar.get(java.util.Calendar.HOUR_OF_DAY).toString().padStart(2, '0')}:" +
                "${calendar.get(java.util.Calendar.MINUTE).toString().padStart(2, '0')}"
    }
    
    /**
     * 获取更新时间的日期字符串（yyyy-MM-dd 格式）
     * 
     * @return 日期字符串
     */
    fun getUpdatedDateString(): String {
        val calendar = java.util.Calendar.getInstance()
        calendar.timeInMillis = updatedAt
        return "${calendar.get(java.util.Calendar.YEAR)}-" +
                "${(calendar.get(java.util.Calendar.MONTH) + 1).toString().padStart(2, '0')}-" +
                "${calendar.get(java.util.Calendar.DAY_OF_MONTH).toString().padStart(2, '0')}"
    }
    
    /**
     * 获取内容预览（前100个字符）
     * 
     * @return 内容预览
     */
    fun getContentPreview(): String {
        return if (content.length > 100) {
            content.substring(0, 100) + "..."
        } else {
            content
        }
    }
    
    /**
     * 判断标题或内容是否包含关键词（不区分大小写）
     * 
     * @param keyword 搜索关键词
     * @return true 表示包含，false 表示不包含
     */
    fun contains(keyword: String): Boolean {
        if (keyword.isBlank()) return true
        val lowerKeyword = keyword.lowercase()
        return title.lowercase().contains(lowerKeyword) || 
               content.lowercase().contains(lowerKeyword)
    }
    
    /**
     * 判断是否是今天创建的笔记
     * 
     * @return true 表示今天创建，false 表示不是今天创建
     */
    fun isCreatedToday(): Boolean {
        val today = java.util.Calendar.getInstance()
        val noteDate = java.util.Calendar.getInstance()
        noteDate.timeInMillis = createdAt
        
        return today.get(java.util.Calendar.YEAR) == noteDate.get(java.util.Calendar.YEAR) &&
                today.get(java.util.Calendar.DAY_OF_YEAR) == noteDate.get(java.util.Calendar.DAY_OF_YEAR)
    }
    
    /**
     * 判断是否是本周创建的笔记
     * 
     * @return true 表示本周创建，false 表示不是本周创建
     */
    fun isCreatedThisWeek(): Boolean {
        val today = java.util.Calendar.getInstance()
        val noteDate = java.util.Calendar.getInstance()
        noteDate.timeInMillis = createdAt
        
        return today.get(java.util.Calendar.YEAR) == noteDate.get(java.util.Calendar.YEAR) &&
                today.get(java.util.Calendar.WEEK_OF_YEAR) == noteDate.get(java.util.Calendar.WEEK_OF_YEAR)
    }
    
    /**
     * 判断笔记是否为空（标题和内容都为空）
     * 
     * @return true 表示空笔记，false 表示有内容
     */
    fun isEmpty(): Boolean {
        return title.isBlank() && content.isBlank()
    }
}

