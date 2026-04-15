package com.example.studyhealth.data.model

/**
 * 用户数据模型
 * 
 * 用于表示应用中的用户信息
 * 这个类会被用于：
 * 1. Firestore 数据库的序列化/反序列化
 * 2. UI 层显示用户信息
 * 3. ViewModel 状态管理
 * 
 * @property id 用户唯一标识符（Firebase Auth UID）
 * @property email 用户邮箱地址（来自 Firebase Auth）
 * @property nickname 用户昵称（存储在 Firestore）
 * @property avatarUrl 用户头像 URL（存储在 Firebase Storage）
 * @property createdAt 账号创建时间（时间戳，毫秒）
 * @property updatedAt 最后更新时间（时间戳，毫秒）
 * 
 * data class 说明：
 * - 自动生成 equals()、hashCode()、toString() 方法
 * - 自动生成 copy() 方法，方便创建修改后的副本
 * - 自动生成 componentN() 方法，支持解构声明
 * 
 * Firestore 序列化要求：
 * - 必须有无参构造函数（这里通过默认值实现）
 * - 属性名会自动映射到 Firestore 字段名
 * - 如果需要自定义字段名，可以使用 @PropertyName 注解
 */
data class User(
    val id: String = "",
    val email: String = "",
    val nickname: String = "",
    val avatarUrl: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    /**
     * 检查用户是否完善了基本信息
     * 
     * @return true 表示昵称已设置，false 表示还需要完善
     */
    fun isProfileComplete(): Boolean {
        return nickname.isNotBlank()
    }
    
    /**
     * 获取显示名称
     * 如果昵称为空，返回邮箱前缀
     * 
     * @return 用于显示的名称
     */
    fun getDisplayName(): String {
        return if (nickname.isNotBlank()) {
            nickname
        } else {
            email.substringBefore("@").ifBlank { "user" }
        }
    }
    
    /**
     * 检查是否有头像
     * 
     * @return true 表示已设置头像，false 表示使用默认头像
     */
    fun hasAvatar(): Boolean {
        return avatarUrl.isNotBlank()
    }
}

