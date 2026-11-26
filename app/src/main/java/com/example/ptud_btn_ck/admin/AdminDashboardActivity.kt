package com.example.ptud_btn_ck.admin

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.ptud_btn_ck.databinding.AdminDashboardBinding
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

class AdminDashboardActivity : AppCompatActivity() {

    private lateinit var binding: AdminDashboardBinding
    private lateinit var db: FirebaseFirestore
    private lateinit var userAdapter: AdminUserAdapter

    private var allUsers = mutableListOf<UserModel>()
    private var allDevices = mutableListOf<DeviceModel>()
    private var filteredUsers = mutableListOf<UserModel>()

    private var usersListener: ListenerRegistration? = null
    private var devicesListener: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = AdminDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = FirebaseFirestore.getInstance()

        setupRecyclerView()
        setupSearch()
        loadDataFromFirestore()
    }

    private fun setupRecyclerView() {
        userAdapter = AdminUserAdapter(filteredUsers) { user ->
            val intent = Intent(this, AdminUserDetailActivity::class.java).apply {
                putExtra("USER_ID", user.uid)
                putExtra("USER_NAME", user.fullName)
                putExtra("USER_EMAIL", user.email)
                putExtra("USER_ROLE", user.role)
                putExtra("USER_CODE", user.userCode)
            }
            startActivity(intent)
        }

        binding.rvUsers.apply {
            layoutManager = LinearLayoutManager(this@AdminDashboardActivity)
            adapter = userAdapter
        }
    }

    private fun setupSearch() {
        binding.etSearchUser.doAfterTextChanged { text ->
            val query = text?.toString()?.trim()?.lowercase().orEmpty()
            filterUsers(query)
        }
    }

    private fun filterUsers(query: String) {
        filteredUsers = if (query.isEmpty()) {
            allUsers.toMutableList()
        } else {
            allUsers.filter { user ->
                user.fullName.lowercase().contains(query) ||
                        user.userCode.lowercase().contains(query) ||
                        user.email.lowercase().contains(query)
            }.toMutableList()
        }

        userAdapter.updateData(filteredUsers)

        if (filteredUsers.isEmpty()) {
            binding.layoutEmptyUsers.visibility = View.VISIBLE
            binding.rvUsers.visibility = View.GONE
            binding.tvEmptyUsers.text = if (allUsers.isEmpty()) {
                "Chưa có người dùng nào trong hệ thống"
            } else {
                "Không tìm thấy người dùng phù hợp"
            }
        } else {
            binding.layoutEmptyUsers.visibility = View.GONE
            binding.rvUsers.visibility = View.VISIBLE
        }

        binding.tvUserCountBadge.text = "${filteredUsers.size} người dùng"
    }

    private fun loadDataFromFirestore() {
        // Lắng nghe dữ liệu realtime từ collection "devices"
        devicesListener = db.collection("devices")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Toast.makeText(this, "Lỗi tải thiết bị: ${error.localizedMessage}", Toast.LENGTH_SHORT).show()
                    updateDashboardStats()
                    return@addSnapshotListener
                }

                allDevices.clear()
                snapshot?.documents?.forEach { doc ->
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
                        purchasePrice = doc.get("purchasePrice"),
                        purchaseDate = doc.get("purchaseDate"),
                        imageUrl = doc.getString("imageUrl") ?: "",
                        note = doc.getString("note") ?: "",
                        createdAt = doc.get("createdAt")
                    )
                    allDevices.add(device)
                }

                // Cập nhật lại số lượng và thống kê
                updateDashboardStats()
            }

        // Lắng nghe dữ liệu realtime từ collection "users"
        // Lọc xem có bao nhiêu user KHÔNG CÓ role "admin" thì add vào
        usersListener = db.collection("users")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Toast.makeText(this, "Lỗi tải người dùng: ${error.localizedMessage}", Toast.LENGTH_SHORT).show()
                    binding.tvEmptyUsers.text = "Lỗi kết nối: ${error.localizedMessage}"
                    binding.layoutEmptyUsers.visibility = View.VISIBLE
                    binding.rvUsers.visibility = View.GONE
                    allUsers.clear()
                    updateDashboardStats()
                    return@addSnapshotListener
                }

                allUsers.clear()
                var userIndex = 1

                snapshot?.documents?.forEach { doc ->
                    val role = doc.getString("role")?.trim()?.lowercase().orEmpty()
                    // Nếu KHÔNG có role admin thì thêm vào danh sách
                    if (role != "admin") {
                        val fullName = doc.getString("fullName") ?: "Chưa đặt tên"
                        val email = doc.getString("email") ?: ""
                        val uid = doc.getString("uid") ?: doc.id
                        val userCode = doc.getString("userCode") ?: "ND-%03d".format(userIndex++)

                        val user = UserModel(
                            uid = uid,
                            fullName = fullName,
                            email = email,
                            role = role.ifBlank { "user" },
                            userCode = userCode,
                            deviceCount = 0,
                            createdAt = doc.get("createdAt")
                        )
                        allUsers.add(user)
                    }
                }

                updateDashboardStats()
            }
    }

    private fun updateDashboardStats() {
        // Đếm số lượng thiết bị của từng user dựa trên userId
        val deviceCountMap = allDevices.groupBy { it.userId }.mapValues { it.value.size }
        allUsers.forEach { user ->
            user.deviceCount = deviceCountMap[user.uid] ?: 0
        }

        // Tính toán tổng số
        val totalUsers = allUsers.size
        val totalDevices = allDevices.size

        val activeDevices = allDevices.count { device ->
            device.status.equals("active", ignoreCase = true) ||
                    device.status.equals("hoạt động", ignoreCase = true) ||
                    device.status.equals("bật", ignoreCase = true)
        }
        val brokenDevices = totalDevices - activeDevices

        // Cập nhật giao diện thống kê
        binding.tvTotalUsers.text = totalUsers.toString()
        binding.tvTotalDevices.text = totalDevices.toString()
        binding.tvDeviceSubtext.text = "$activeDevices còn dùng · $brokenDevices hỏng"
        binding.tvUserCountBadge.text = "$totalUsers người dùng"

        // Áp dụng bộ lọc tìm kiếm hiện tại (nếu có)
        val currentQuery = binding.etSearchUser.text?.toString()?.trim()?.lowercase().orEmpty()
        filterUsers(currentQuery)
    }

    override fun onDestroy() {
        super.onDestroy()
        usersListener?.remove()
        devicesListener?.remove()
    }
}
