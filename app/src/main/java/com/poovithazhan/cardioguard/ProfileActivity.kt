package com.poovithazhan.cardioguard

import android.content.Intent
import android.os.Bundle
import android.widget.RadioButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.poovithazhan.cardioguard.databinding.ActivityProfileBinding

class ProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileBinding
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.saveProfileButton.setOnClickListener {
            saveUserProfile()
        }

        binding.historyButton.setOnClickListener {
            val intent = Intent(this, HistoryActivity::class.java)
            startActivity(intent)
        }
    }

    private fun saveUserProfile() {
        val age = binding.ageEditText.text.toString().toIntOrNull()
        val emergencyContact = binding.emergencyContactEditText.text.toString()
        val selectedFitnessButtonId = binding.fitnessLevelRadioGroup.checkedRadioButtonId
        val fitnessLevel = if (selectedFitnessButtonId != -1) {
            findViewById<RadioButton>(selectedFitnessButtonId).text.toString()
        } else { "" }

        // --- NEW: Get the value from the switch ---
        val onEnhancementCycle = binding.enhancementCycleSwitch.isChecked

        if (age == null || emergencyContact.isBlank() || fitnessLevel.isBlank()) {
            Toast.makeText(this, "Please fill out all fields", Toast.LENGTH_SHORT).show()
            return
        }

        val userId = "user123"
        val userProfile = hashMapOf(
            "age" to age,
            "emergencyContact" to emergencyContact,
            "fitnessLevel" to fitnessLevel,
            "onCycle" to onEnhancementCycle // --- NEW: Add the switch value to the data ---
        )

        db.collection("users").document(userId).set(userProfile)
            .addOnSuccessListener {
                Toast.makeText(this, "Profile saved!", Toast.LENGTH_SHORT).show()
                val intent = Intent(this, WorkoutActivity::class.java)
                intent.putExtra("USER_ID", userId)
                startActivity(intent)
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error saving profile: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }
}

