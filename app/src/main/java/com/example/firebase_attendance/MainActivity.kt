package com.example.firebase_attendance

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.firebase_attendance.databinding.ActivityMainBinding
import com.example.firebase_attendance.models.Attendance
import com.example.firebase_attendance.models.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var database: DatabaseReference
    private lateinit var attendanceAdapter: AttendanceAdapter
    private val attendanceList = mutableListOf<Attendance>()
    private var currentUserRole: String = "student"
    private var currentUserName: String = "Student"

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (!isGranted) {
            Toast.makeText(this, "Notification permission denied. You won't receive attendance alerts.", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        val currentUser = auth.currentUser
        if (currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        database = FirebaseDatabase.getInstance().reference

        askNotificationPermission()
        setupRecyclerView()
        loadUserProfile(currentUser.uid)

        binding.btnMarkAttendance.setOnClickListener {
            markAttendance(currentUser.uid)
        }

        binding.fabLogout.setOnClickListener {
            auth.signOut()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun setupRecyclerView() {
        attendanceAdapter = AttendanceAdapter(attendanceList) { attendance, action ->
            if (currentUserRole == "admin") {
                when (action) {
                    "DELETE" -> deleteAttendance(attendance)
                    "TOGGLE" -> toggleAttendanceStatus(attendance)
                }
            } else {
                Toast.makeText(this, "Only admins can edit or delete records", Toast.LENGTH_SHORT).show()
            }
        }
        binding.rvAttendance.layoutManager = LinearLayoutManager(this)
        binding.rvAttendance.adapter = attendanceAdapter
    }

    private fun toggleAttendanceStatus(attendance: Attendance) {
        val newStatus = if (attendance.status == "Present") "Absent" else "Present"
        attendance.id?.let { id ->
            database.child("Attendance").child(id).child("status").setValue(newStatus)
                .addOnSuccessListener {
                    Toast.makeText(this, "Status updated to $newStatus", Toast.LENGTH_SHORT).show()
                }
        }
    }

    private fun deleteAttendance(attendance: Attendance) {
        attendance.id?.let { id ->
            database.child("Attendance").child(id).removeValue()
                .addOnSuccessListener {
                    Toast.makeText(this, "Record deleted successfully", Toast.LENGTH_SHORT).show()
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Failed to delete record", Toast.LENGTH_SHORT).show()
                }
        }
    }

    private fun loadUserProfile(uid: String) {
        database.child("Users").child(uid).get().addOnSuccessListener { snapshot ->
            val user = snapshot.getValue(User::class.java)
            currentUserName = user?.name ?: "Student"
            currentUserRole = user?.role ?: "student"
            
            binding.tvWelcome.text = "Welcome, $currentUserName ($currentUserRole)"
            
            // UI Adjustments
            if (currentUserRole == "admin") {
                binding.btnMarkAttendance.visibility = View.GONE
            } else {
                binding.btnMarkAttendance.visibility = View.VISIBLE
            }
            
            // Load records after knowing the role
            loadAttendanceRecords(uid)
        }
    }

    private fun loadAttendanceRecords(uid: String) {
        // Admins see all records, students see only theirs
        val query = if (currentUserRole == "admin") {
            database.child("Attendance")
        } else {
            database.child("Attendance").orderByChild("studentId").equalTo(uid)
        }

        query.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                attendanceList.clear()
                for (data in snapshot.children) {
                    val attendance = data.getValue(Attendance::class.java)
                    if (attendance != null) {
                        attendanceList.add(attendance)
                    }
                }
                attendanceList.sortByDescending { it.date }
                attendanceAdapter.notifyDataSetChanged()
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@MainActivity, "Failed to load records: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun markAttendance(uid: String) {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val currentDate = sdf.format(Date())

        // Check for duplicate entry today
        database.child("Attendance").orderByChild("studentId").equalTo(uid)
            .get().addOnSuccessListener { snapshot ->
                var alreadyMarked = false
                for (data in snapshot.children) {
                    val att = data.getValue(Attendance::class.java)
                    if (att?.date == currentDate) {
                        alreadyMarked = true
                        break
                    }
                }

                if (alreadyMarked) {
                    Toast.makeText(this, "You have already marked attendance for today!", Toast.LENGTH_SHORT).show()
                } else {
                    val attendanceId = database.child("Attendance").push().key
                    val attendance = Attendance(
                        id = attendanceId,
                        studentId = uid,
                        studentName = currentUserName,
                        date = currentDate,
                        status = "Present"
                    )
                    
                    if (attendanceId != null) {
                        database.child("Attendance").child(attendanceId).setValue(attendance)
                            .addOnSuccessListener {
                                Toast.makeText(this, "Attendance marked successfully!", Toast.LENGTH_SHORT).show()
                            }
                    }
                }
            }
    }
}
