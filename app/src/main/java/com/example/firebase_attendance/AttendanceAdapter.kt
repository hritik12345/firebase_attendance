package com.example.firebase_attendance

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.RecyclerView
import com.example.firebase_attendance.databinding.ItemAttendanceBinding
import com.example.firebase_attendance.models.Attendance

class AttendanceAdapter(
    private val attendanceList: List<Attendance>,
    private val onAction: (Attendance, String) -> Unit // "DELETE" or "TOGGLE"
) : RecyclerView.Adapter<AttendanceAdapter.AttendanceViewHolder>() {

    class AttendanceViewHolder(val binding: ItemAttendanceBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AttendanceViewHolder {
        val binding = ItemAttendanceBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return AttendanceViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AttendanceViewHolder, position: Int) {
        val attendance = attendanceList[position]
        holder.binding.tvDate.text = "Date: ${attendance.date}"
        holder.binding.tvStatus.text = attendance.status
        
        // Color coding for status
        val color = if (attendance.status == "Present") {
            holder.itemView.context.getColor(android.R.color.holo_green_dark)
        } else {
            holder.itemView.context.getColor(android.R.color.holo_red_dark)
        }
        holder.binding.tvStatus.setTextColor(color)

        holder.itemView.setOnLongClickListener {
            val options = arrayOf("Toggle Status (Present/Absent)", "Delete Record")
            AlertDialog.Builder(holder.itemView.context)
                .setTitle("Manage Attendance")
                .setItems(options) { _, which ->
                    when (which) {
                        0 -> onAction(attendance, "TOGGLE")
                        1 -> onAction(attendance, "DELETE")
                    }
                }
                .show()
            true
        }
    }

    override fun getItemCount(): Int = attendanceList.size
}
