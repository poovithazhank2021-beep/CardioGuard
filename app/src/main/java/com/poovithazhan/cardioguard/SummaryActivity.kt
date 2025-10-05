package com.poovithazhan.cardioguard // Make sure this package name matches yours

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.poovithazhan.cardioguard.databinding.ActivitySummaryBinding

class SummaryActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySummaryBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySummaryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Get the data that was passed from the WorkoutActivity
        val duration = intent.getStringExtra("WORKOUT_DURATION") ?: "00:00:00"
        val alerts = intent.getIntExtra("CRITICAL_ALERTS", 0)

        // Display the summary data in the TextViews
        binding.summaryDurationTextView.text = "Duration: $duration"
        binding.summaryAlertsTextView.text = "Critical Alerts: $alerts"

        // Set up the "Done" button
        binding.doneButton.setOnClickListener {
            // Create an intent to go back to the ProfileActivity
            val intent = Intent(this, ProfileActivity::class.java)
            // These flags clear the previous screens (Workout, Summary) from memory
            // so the user starts fresh from the profile screen.
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
            finish() // Close this summary screen
        }
    }
}

