package com.poovithazhan.cardioguard

import android.Manifest
import android.content.Intent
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
import com.google.android.gms.location.LocationServices
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.poovithazhan.cardioguard.databinding.ActivityWorkoutBinding
import java.util.Locale
import kotlin.random.Random

data class UserProfile(
    val age: Int = 0,
    val fitnessLevel: String = "Beginner",
    val emergencyContact: String = "",
    val onCycle: Boolean = false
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
    private var isCriticalAlertShown = false
    private var criticalAlertCount = 0

    private val SMS_PERMISSION_REQUEST_CODE = 101
    private val LOCATION_PERMISSION_REQUEST_CODE = 102
    private lateinit var fusedLocationClient: com.google.android.gms.location.FusedLocationProviderClient

    // Recovery Guardian variables
    private var isSetRunning = false
    private var peakHeartRateForSet = 0
    private var currentHeartRate = 85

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

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        // --- ALL BUTTON LISTENERS FOR MANUAL CONTROL ---
        binding.setControlButton.setOnClickListener {
            if (isSetRunning) {
                isSetRunning = false
                binding.setControlButton.text = "Start Set"
                binding.setControlButton.setBackgroundColor(ContextCompat.getColor(this, com.google.android.material.R.color.design_default_color_primary))
                startRecoveryCheck()
            } else {
                isSetRunning = true
                peakHeartRateForSet = currentHeartRate
                binding.setControlButton.text = "End Set"
                binding.setControlButton.setBackgroundColor(Color.parseColor("#FFA000"))
            }
        }

        binding.sosButton.setOnClickListener { showSosConfirmationDialog() }

        binding.normalHrButton.setOnClickListener {
            isCriticalAlertShown = false
            updateHeartRate(Random.nextInt(80, 121))
        }
        binding.highHrButton.setOnClickListener {
            isCriticalAlertShown = false
            updateHeartRate(warningZoneThreshold + 5)
        }
        binding.criticalHrButton.setOnClickListener {
            isCriticalAlertShown = false
            updateHeartRate(criticalZoneThreshold + 5)
        }
        binding.stopWorkoutButton.setOnClickListener {
            isRunning = false
            saveWorkoutSummary()
        }
    }

    // --- ALL INTELLIGENT ALGORITHMS AND FEATURE FUNCTIONS ---

    private fun startRecoveryCheck() {
        binding.statusTextView.text = "RECOVERY: Checking..."
        Handler(Looper.getMainLooper()).postDelayed({
            analyzeRecovery()
        }, 60000) // 60 seconds
    }

    private fun analyzeRecovery() {
        val heartRateAtEndOfRest = currentHeartRate
        val recoveryDrop = peakHeartRateForSet - heartRateAtEndOfRest

        if (recoveryDrop < 15) {
            binding.workoutLayout.setBackgroundColor(Color.parseColor("#FF9800"))
            binding.statusTextView.text = "RECOVERY SLOW"
            showRecoveryWarningDialog()
        } else {
            binding.statusTextView.text = "RECOVERY: Good"
            Handler(Looper.getMainLooper()).postDelayed({
                updateHeartRate(currentHeartRate)
            }, 3000)
        }
    }

    private fun showRecoveryWarningDialog() {
        AlertDialog.Builder(this)
            .setTitle("Slow Recovery Detected")
            .setMessage("Your heart rate is not decreasing as expected. This is a sign of high fatigue. Please take an extra 30-60 seconds of rest before starting your next set.")
            .setPositiveButton("OK, I will rest", null)
            .show()
    }

    private fun updateHeartRate(hr: Int) {
        currentHeartRate = hr
        if (isSetRunning && hr > peakHeartRateForSet) {
            peakHeartRateForSet = hr
        }
        binding.heartRateTextView.text = hr.toString()

        when {
            hr >= criticalZoneThreshold -> {
                binding.workoutLayout.setBackgroundColor(Color.parseColor("#D32F2F"))
                binding.statusTextView.text = "STATUS: CRITICAL ALERT"
                if (!isCriticalAlertShown) {
                    criticalAlertCount++
                    showCriticalAlertDialog()
                    val automatedMessage = "This is an automated alert from CardioGuard. A critical heart rate has been detected. Please check on the user immediately."
                    sendEmergencySms(automatedMessage)
                    isCriticalAlertShown = true
                }
            }
            hr >= warningZoneThreshold -> {
                binding.workoutLayout.setBackgroundColor(Color.parseColor("#FBC02D"))
                binding.statusTextView.text = "STATUS: HIGH STRAIN"
            }
            else -> {
                if (binding.statusTextView.text.toString() != "RECOVERY SLOW") {
                    binding.workoutLayout.setBackgroundColor(Color.parseColor("#4CAF50"))
                    binding.statusTextView.text = "STATUS: NORMAL"
                }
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

    private fun sendEmergencySms(message: String) {
        val contact = currentUserProfile?.emergencyContact
        if (contact.isNullOrBlank()) {
            Toast.makeText(this, "No emergency contact saved.", Toast.LENGTH_SHORT).show()
            return
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED) {
            try {
                val smsManager = this.getSystemService(SmsManager::class.java)
                smsManager.sendTextMessage(contact, null, message, null, null)
                Toast.makeText(this, "Emergency SMS sent to $contact", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(this, "Failed to send SMS.", Toast.LENGTH_LONG).show()
                Log.e("WorkoutActivity", "SMS failed", e)
            }
        } else {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.SEND_SMS), SMS_PERMISSION_REQUEST_CODE)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            SMS_PERMISSION_REQUEST_CODE -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    Toast.makeText(this, "SMS Permission Granted.", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "SMS permission is required for emergency alerts.", Toast.LENGTH_LONG).show()
                }
            }
            LOCATION_PERMISSION_REQUEST_CODE -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    getCurrentLocationAndSendSms()
                } else {
                    Toast.makeText(this, "Location permission is required for the SOS feature.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun saveWorkoutSummary() {
        val userId = intent.getStringExtra("USER_ID") ?: return
        val workoutDuration = binding.timerTextView.text.toString()
        val workoutSummary = hashMapOf(
            "userId" to userId,
            "duration" to workoutDuration,
            "criticalAlerts" to criticalAlertCount,
            "timestamp" to FieldValue.serverTimestamp()
        )
        db.collection("workouts").add(workoutSummary)
            .addOnSuccessListener {
                Toast.makeText(this, "Workout saved!", Toast.LENGTH_SHORT).show()
                val intent = Intent(this, SummaryActivity::class.java)
                intent.putExtra("WORKOUT_DURATION", workoutDuration)
                intent.putExtra("CRITICAL_ALERTS", criticalAlertCount)
                startActivity(intent)
                finish()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to save workout: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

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
            var warningPercentage = when (profile.fitnessLevel) { "Advanced" -> 0.88; "Intermediate" -> 0.85; else -> 0.82 }
            var criticalPercentage = when (profile.fitnessLevel) { "Advanced" -> 0.95; "Intermediate" -> 0.92; else -> 0.90 }
            if (profile.onCycle) {
                warningPercentage -= 0.05
                criticalPercentage -= 0.07
                Toast.makeText(this, "Risk-Adjusted Model ACTIVE", Toast.LENGTH_SHORT).show()
            }
            warningZoneThreshold = (maxHeartRate * warningPercentage).toInt()
            criticalZoneThreshold = (maxHeartRate * criticalPercentage).toInt()
            Toast.makeText(this, "Zones: Warn at $warningZoneThreshold, Critical at $criticalZoneThreshold", Toast.LENGTH_LONG).show()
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

    private fun showSosConfirmationDialog() {
        AlertDialog.Builder(this)
            .setTitle("Confirm SOS")
            .setMessage("Are you sure you want to send an emergency alert with your location?")
            .setPositiveButton("YES, SEND") { _, _ -> requestLocationAndSendSos() }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun requestLocationAndSendSos() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            getCurrentLocationAndSendSms()
        } else {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), LOCATION_PERMISSION_REQUEST_CODE)
        }
    }

    private fun getCurrentLocationAndSendSms() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return
        }
        fusedLocationClient.lastLocation
            .addOnSuccessListener { location ->
                val message: String
                if (location != null) {
                    val lat = location.latitude; val long = location.longitude
                    val mapsLink = "http://maps.google.com/maps?q=$lat,$long"
                    message = "SOS Alert from CardioGuard: User is in distress. Current Location: $mapsLink"
                } else {
                    message = "SOS Alert from CardioGuard: User is in distress. Location could not be determined."
                }
                sendEmergencySms(message)
            }
            .addOnFailureListener {
                val message = "SOS Alert from CardioGuard: User is in distress. Location could not be determined."
                sendEmergencySms(message)
            }
    }
}

