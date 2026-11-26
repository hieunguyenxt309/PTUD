package com.example.ptud_btn_ck.admin

data class UserModel(
    val uid: String = "",
    val fullName: String = "",
    val email: String = "",
    val role: String = "user",
    var userCode: String = "",
    var deviceCount: Int = 0,
    val createdAt: Any? = null
) {
    /**
     * Lấy 2 chữ cái viết tắt đại diện cho avatar (VD: Minh Anh -> MA, Nguyen Van B -> NB)
     */
    fun getInitials(): String {
        val parts = fullName.trim().split("\\s+".toRegex()).filter { it.isNotBlank() }
        return when {
            parts.isEmpty() -> "ND"
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> {
                val firstChar = parts.first().firstOrNull()?.uppercase() ?: "N"
                val lastChar = parts.last().firstOrNull()?.uppercase() ?: "D"
                "$firstChar$lastChar"
            }
        }
    }
}
