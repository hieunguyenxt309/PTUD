package com.example.ptud_btn_ck.admin

data class DeviceModel(
    var id: String = "",
    val deviceId: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = "",
    val gpioPin: Long = 0,
    val mqttTopicCmd: String = "",
    val mqttTopicState: String = "",
    var status: String = "active", // Tình trạng thiết bị: "active" (Hoạt động) hoặc "broken" (Hỏng)
    var isOn: Boolean = false,     // Trạng thái nguồn điện của thiết bị: Bật (true) / Tắt (false)
    val purchasePrice: Any? = null,
    val purchaseDate: Any? = null,
    val imageUrl: String = "",
    val note: String = "",
    val createdAt: Any? = null
) {
    companion object {
        /**
         * Bảng Map từ khóa category tiếng Anh sang tiếng Việt.
         * Bạn có thể dễ dàng thêm hoặc chỉnh sửa bản dịch các loại thiết bị ở đây.
         */
        val CATEGORY_MAP: Map<String, String> = mapOf(
            "electronic" to "Thiết bị điện tử",
            "lighting" to "Thiết bị chiếu sáng",
            "climate" to "Điều hòa & Làm mát",
            "security" to "Thiết bị an ninh",
            "appliance" to "Thiết bị gia dụng"
        )
    }

    /**
     * Dịch category sang tiếng Việt dựa theo CATEGORY_MAP
     */
    fun getCategoryName(): String {
        val key = category.trim().lowercase()
        return CATEGORY_MAP[key] ?: category.ifBlank { "Thiết bị khác" }
    }

    /**
     * Tình trạng thiết bị:
     * - isActive(): true là "Hoạt động"
     * - isBroken(): true là "Hỏng"
     */
    fun isBroken(): Boolean {
        return status.equals("broken", ignoreCase = true) ||
                status.equals("hỏng", ignoreCase = true) ||
                status.equals("hong", ignoreCase = true)
    }

    fun isActive(): Boolean {
        return !isBroken()
    }

    /**
     * Định dạng giá mua (VND)
     */
    fun getFormattedPrice(): String {
        val priceStr = purchasePrice?.toString()?.replace("[^0-9]".toRegex(), "") ?: "0"
        val priceLong = priceStr.toLongOrNull() ?: 0L
        return "%,d đ".format(priceLong)
    }
}
