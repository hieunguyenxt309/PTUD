package com.example.ptud_btn_ck.admin

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.ptud_btn_ck.databinding.ActivityAdminUserDetailBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

class AdminUserDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminUserDetailBinding
    private lateinit var db: FirebaseFirestore
    private lateinit var deviceAdapter: AdminDeviceAdapter

    private var currentUserId: String = ""
    private var currentUserName: String = ""
    private var currentUserEmail: String = ""
    private var currentUserRole: String = ""
    private var currentUserCode: String = ""

    private var userDevices = mutableListOf<DeviceModel>()
    private var devicesListener: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityAdminUserDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = FirebaseFirestore.getInstance()

        // Lấy thông tin người dùng được truyền từ AdminDashboardActivity
        currentUserId = intent.getStringExtra("USER_ID").orEmpty()
        currentUserName = intent.getStringExtra("USER_NAME").orEmpty().ifBlank { "Người dùng" }
        currentUserEmail = intent.getStringExtra("USER_EMAIL").orEmpty()
        currentUserRole = intent.getStringExtra("USER_ROLE").orEmpty().ifBlank { "user" }
        currentUserCode = intent.getStringExtra("USER_CODE").orEmpty()

        setupUI()
        setupRecyclerView()
        loadUserDevices()
    }

    private fun setupUI() {
        // Nút quay lại
        binding.ivBack.setOnClickListener {
            finish()
        }

        // Avatar viết tắt
        binding.tvUserAvatar.text = getInitials(currentUserName)

        // Thông tin người dùng
        binding.tvDetailUserName.text = currentUserName
        binding.tvDetailUserEmail.text = currentUserEmail.ifBlank { "Chưa có email" }

        // Tiêu đề mục thiết bị
        binding.tvSectionDeviceTitle.text = "Thiết bị của $currentUserName"
    }

    private fun setupRecyclerView() {
        deviceAdapter = AdminDeviceAdapter(
            deviceList = userDevices,
            onItemClick = { device ->
                showDeviceDetailDialog(device)
            },
            onSwitchToggle = { device, isChecked ->
                device.isOn = isChecked
                val actionName = if (isChecked) "Bật" else "Tắt"
                Toast.makeText(this, "Đã $actionName ${device.name}", Toast.LENGTH_SHORT).show()

                // Cập nhật trạng thái nguồn (isOn / state) lên Firestore cho thiết bị
                if (device.id.isNotBlank()) {
                    val updateMap = hashMapOf<String, Any>(
                        "isOn" to isChecked,
                        "state" to if (isChecked) "ON" else "OFF"
                    )
                    db.collection("devices").document(device.id)
                        .update(updateMap)
                        .addOnFailureListener { e ->
                            Toast.makeText(this, "Lỗi cập nhật: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                }
            }
        )

        binding.rvUserDevices.apply {
            layoutManager = LinearLayoutManager(this@AdminUserDetailActivity)
            adapter = deviceAdapter
            isNestedScrollingEnabled = true
        }
    }

    private fun loadUserDevices() {
        // Lắng nghe dữ liệu thiết bị của người dùng này từ collection "devices"
        devicesListener = db.collection("devices")
            .whereEqualTo("userId", currentUserId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Toast.makeText(this, "Lỗi tải thiết bị: ${error.localizedMessage}", Toast.LENGTH_SHORT).show()
                    binding.tvEmptyDevices.text = "Lỗi tải thiết bị: ${error.localizedMessage}"
                    binding.layoutEmptyDevices.visibility = View.VISIBLE
                    binding.rvUserDevices.visibility = View.GONE
                    userDevices.clear()
                    deviceAdapter.updateData(userDevices)
                    updateStatsCards()
                    return@addSnapshotListener
                }

                userDevices.clear()
                snapshot?.documents?.forEach { doc ->
                    val isOn = doc.getBoolean("isOn")
                        ?: (doc.getString("state")?.equals("ON", ignoreCase = true) == true)
                        ?: false

                    val device = DeviceModel(
                        id = doc.id,
                        deviceId = doc.getString("devicedId") ?: doc.getString("deviceId") ?: doc.id,
                        userId = doc.getString("userId") ?: "",
                        name = doc.getString("name") ?: "",
                        category = doc.getString("category") ?: "",
                        gpioPin = doc.getLong("gpioPin") ?: 0L,
                        mqttTopicCmd = doc.getString("mqttTopicCmd") ?: "",
                        mqttTopicState = doc.getString("mqttTopicState") ?: "",
                        status = doc.getString("status") ?: "active",
                        isOn = isOn,
                        purchasePrice = doc.get("purchasePrice"),
                        purchaseDate = doc.get("purchaseDate"),
                        imageUrl = doc.getString("imageUrl") ?: "",
                        note = doc.getString("note") ?: "",
                        createdAt = doc.get("createdAt")
                    )
                    userDevices.add(device)
                }

                deviceAdapter.updateData(userDevices)
                updateStatsCards()

                if (userDevices.isEmpty()) {
                    binding.tvEmptyDevices.text = "Người dùng này chưa có thiết bị nào"
                    binding.layoutEmptyDevices.visibility = View.VISIBLE
                    binding.rvUserDevices.visibility = View.GONE
                } else {
                    binding.layoutEmptyDevices.visibility = View.GONE
                    binding.rvUserDevices.visibility = View.VISIBLE
                }
            }
    }

    private fun updateStatsCards() {
        val total = userDevices.size
        val active = userDevices.count { it.isActive() }
        val broken = userDevices.count { it.isBroken() }

        binding.tvDetailTotalDevices.text = total.toString()
        binding.tvDetailActiveDevices.text = active.toString()
        binding.tvDetailBrokenDevices.text = broken.toString()
        binding.tvDeviceCountSub.text = "$total thiết bị"
    }

    /**
     * Hiển thị hộp thoại thông tin chi tiết thiết bị khi admin bấm vào item
     */
    private fun showDeviceDetailDialog(device: DeviceModel) {
        val message = StringBuilder().apply {
            append("• Mã thiết bị: ${device.deviceId.ifBlank { device.id }}\n")
            append("• Phân loại: ${device.getCategoryName()}\n")
            append("• Tình trạng: ${if (device.isActive()) "Hoạt động" else "Hỏng"}\n")
            if (device.category.trim().equals("electronic", ignoreCase = true)) {
                append("• Trạng thái nguồn: ${if (device.isOn) "Đang Bật (ON)" else "Đang Tắt (OFF)"}\n")
            }
            append("• Giá mua: ${device.getFormattedPrice()}\n")
            if (device.gpioPin > 0) append("• Chân GPIO: ${device.gpioPin}\n")
            if (device.note.isNotBlank()) append("• Ghi chú: ${device.note}\n")
            if (device.mqttTopicCmd.isNotBlank()) append("• MQTT Cmd: ${device.mqttTopicCmd}\n")
            if (device.mqttTopicState.isNotBlank()) append("• MQTT State: ${device.mqttTopicState}\n")
        }.toString()

        MaterialAlertDialogBuilder(this)
            .setTitle(device.name)
            .setMessage(message)
            .setPositiveButton("Đóng", null)
            .show()
    }

    private fun getInitials(name: String): String {
        val parts = name.trim().split("\\s+".toRegex()).filter { it.isNotBlank() }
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

    override fun onDestroy() {
        super.onDestroy()
        devicesListener?.remove()
    }
}
