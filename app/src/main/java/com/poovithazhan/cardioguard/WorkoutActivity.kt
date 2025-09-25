package com.poovithazhan.cardioguard // Make sure this package name is correct

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.telephony.SmsManager
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.firebase.firestore.FirebaseFirestore
import com.poovithazhan.cardioguard.databinding.ActivityWorkoutBinding
import java.util.Locale
import kotlin.random.Random

data class UserProfile(
    val age: Int = 0,
    val fitnessLevel: String = "Beginner",
    val emergencyContact: String = ""
)

class WorkoutActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWorkoutBinding
    private var seconds = 0
    private var isRunning = true
    private val handler = Handler(Looper.getMainLooper())
    private val db = FirebaseFirestore.getInstance()
    private var currentUserProfile: UserProfile? = null
    private var warningZoneThreshold: Int = 160
    private var criticalZoneThreshold: Int = 180

    private val SMS_PERMISSION_REQUEST_CODE = 101
    private var isCriticalAlertShown = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWorkoutBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val userId = intent.getStringExtra("USER_ID") ?: run {
            Toast.makeText(this, "FATAL ERROR: User ID not provided.", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        fetchUserProfile(userId)
        startTimer()

        // Simulator buttons logic
        binding.normalHrButton.setOnClickListener {
            isCriticalAlertShown = false
            updateHeartRate(Random.nextInt(80, 121))
        }
        binding.highHrButton.setOnClickListener {
            isCriticalAlertShown = false
            updateHeartRate(warningZoneThreshold + 5)
        }
        binding.criticalHrButton.setOnClickListener {
            updateHeartRate(criticalZoneThreshold + 5)
        }
    }

    private fun updateHeartRate(hr: Int) {
        binding.heartRateTextView.text = hr.toString()
        when {
            hr >= criticalZoneThreshold -> {
                binding.workoutLayout.setBackgroundColor(Color.parseColor("#D32F2F"))
                binding.statusTextView.text = "STATUS: CRITICAL ALERT"
                if (!isCriticalAlertShown) {
                    showCriticalAlertDialog()
                    sendEmergencySms()
                    isCriticalAlertShown = true
                }
            }
            hr >= warningZoneThreshold -> {
                binding.workoutLayout.setBackgroundColor(Color.parseColor("#FBC02D"))
                binding.statusTextView.text = "STATUS: HIGH STRAIN"
            }
            else -> {
                binding.workoutLayout.setBackgroundColor(Color.parseColor("#4CAF50"))
                binding.statusTextView.text = "STATUS: NORMAL"
            }
        }
    }

    private fun showCriticalAlertDialog() {
        AlertDialog.Builder(this)
            .setTitle("CRITICAL HEART RATE DETECTED")
            .setMessage("Your heart rate is in a critical zone. Please stop your workout and rest immediately. An SMS has been sent to your emergency contact.")
            .setPositiveButton("I Understand", null)
            .setCancelable(false)
            .show()
    }

    private fun sendEmergencySms() {
        val contact = currentUserProfile?.emergencyContact
        if (contact.isNullOrBlank()) {
            Toast.makeText(this, "No emergency contact saved.", Toast.LENGTH_SHORT).show()
            return
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED) {
            try {
                // --- THIS IS THE FIXED LINE ---
                val smsManager = this.getSystemService(SmsManager::class.java)
                val message = "This is an automated alert from CardioGuard. A critical heart rate has been detected during a workout. Please check on the user immediately."
                smsManager.sendTextMessage(contact, null, message, null, null)
                Toast.makeText(this, "Emergency SMS sent to $contact", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(this, "Failed to send SMS. Please check contact number.", Toast.LENGTH_LONG).show()
                Log.e("WorkoutActivity", "SMS failed", e)
            }
        } else {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.SEND_SMS), SMS_PERMISSION_REQUEST_CODE)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == SMS_PERMISSION_REQUEST_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                sendEmergencySms()
            } else {
                Toast.makeText(this, "SMS permission is required to send emergency alerts.", Toast.LENGTH_LONG).show()
            }
        }
    }

    // --- (Other functions are unchanged) ---
    private fun fetchUserProfile(userId: String) {
        db.collection("users").document(userId).get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    currentUserProfile = document.toObject(UserProfile::class.java)
                    Toast.makeText(this, "Profile for age ${currentUserProfile?.age} loaded!", Toast.LENGTH_SHORT).show()
                    calculatePersonalizedZones()
                } else {
                    Toast.makeText(this, "Could not find user profile.", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener { exception ->
                Log.e("WorkoutActivity", "Error fetching profile", exception)
                Toast.makeText(this, "Error fetching profile.", Toast.LENGTH_SHORT).show()
            }
    }

    private fun calculatePersonalizedZones() {
        currentUserProfile?.let { profile ->
            val maxHeartRate = 220 - profile.age
            val warningPercentage = when (profile.fitnessLevel) {
                "Advanced" -> 0.88; "Intermediate" -> 0.85; else -> 0.82
            }
            val criticalPercentage = when (profile.fitnessLevel) {
                "Advanced" -> 0.95; "Intermediate" -> 0.92; else -> 0.90
            }
            warningZoneThreshold = (maxHeartRate * warningPercentage).toInt()
            criticalZoneThreshold = (maxHeartRate * criticalPercentage).toInt()
            Toast.makeText(this, "Zones Calculated: Warn at $warningZoneThreshold, Critical at $criticalZoneThreshold", Toast.LENGTH_LONG).show()
        }
    }

    private fun startTimer() {
        handler.post(object : Runnable {
            override fun run() {
                val hours = seconds / 3600; val minutes = (seconds % 3600) / 60; val secs = seconds % 60
                binding.timerTextView.text = String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, secs)
                if (isRunning) { seconds++ }
                handler.postDelayed(this, 1000)
            }
        })
    }
}

