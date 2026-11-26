package com.example.ptud_btn_ck.admin

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.ptud_btn_ck.R
import com.example.ptud_btn_ck.databinding.ItemAdminDeviceBinding

class AdminDeviceAdapter(
    private var deviceList: List<DeviceModel>,
    private val onItemClick: ((DeviceModel) -> Unit)? = null,
    private val onSwitchToggle: ((DeviceModel, Boolean) -> Unit)? = null
) : RecyclerView.Adapter<AdminDeviceAdapter.DeviceViewHolder>() {

    inner class DeviceViewHolder(val binding: ItemAdminDeviceBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DeviceViewHolder {
        val binding =
            ItemAdminDeviceBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return DeviceViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DeviceViewHolder, position: Int) {
        val device = deviceList[position]
        with(holder.binding) {
            tvDeviceName.text = device.name.ifBlank { "Thiết bị #${position + 1}" }

            // Chỉ hiển thị loại thiết bị, không hiển thị mã thiết bị bên cạnh
            tvDeviceCategory.text = device.getCategoryName()

            // Tải ảnh từ Cloudinary qua Glide
            if (device.imageUrl.isNotBlank()) {
                Glide.with(root.context)
                    .load(device.imageUrl)
                    .placeholder(R.drawable.ic_devices)
                    .error(R.drawable.ic_devices)
                    .centerCrop()
                    .into(ivDeviceImage)
            } else {
                ivDeviceImage.setImageResource(R.drawable.ic_devices)
            }

            // Hiển thị trạng thái badge (Chỉ có 2 chế độ: Hoạt động và Hỏng)
            val dotDrawable = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
            }

            if (device.isBroken()) {
                layoutStatusBadge.setBackgroundResource(R.drawable.bg_badge_broken)
                tvDeviceStatus.text = "Hỏng"
                tvDeviceStatus.setTextColor(Color.parseColor("#DC2626"))
                dotDrawable.setColor(Color.parseColor("#DC2626"))
            } else {
                layoutStatusBadge.setBackgroundResource(R.drawable.bg_badge_active)
                tvDeviceStatus.text = "Hoạt động"
                tvDeviceStatus.setTextColor(Color.parseColor("#16A34A"))
                dotDrawable.setColor(Color.parseColor("#16A34A"))
            }
            viewStatusDot.background = dotDrawable

            // Chỉ những thiết bị là electronic mới có toggle bật/tắt thiết bị
            val isElectronic = device.category.trim().equals("electronic", ignoreCase = true)
            if (isElectronic) {
                switchDeviceStatus.visibility = View.VISIBLE
                switchDeviceStatus.setOnCheckedChangeListener(null)
                switchDeviceStatus.isChecked = device.isOn
                switchDeviceStatus.setOnCheckedChangeListener { _, isChecked ->
                    device.isOn = isChecked
                    onSwitchToggle?.invoke(device, isChecked)
                }
            } else {
                switchDeviceStatus.visibility = View.GONE
                switchDeviceStatus.setOnCheckedChangeListener(null)
            }

            root.setOnClickListener {
                onItemClick?.invoke(device)
            }
        }
    }

    override fun getItemCount(): Int = deviceList.size

    fun updateData(newList: List<DeviceModel>) {
        deviceList = newList
        notifyDataSetChanged()
    }
}
