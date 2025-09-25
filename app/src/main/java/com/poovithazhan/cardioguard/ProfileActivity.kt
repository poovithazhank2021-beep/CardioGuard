package com.poovithazhan.cardioguard // Make sure this package name matches your project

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
    }

    private fun saveUserProfile() {
        val age = binding.ageEditText.text.toString().toIntOrNull()
        val emergencyContact = binding.emergencyContactEditText.text.toString()
        val selectedFitnessButtonId = binding.fitnessLevelRadioGroup.checkedRadioButtonId
        val fitnessLevel = if (selectedFitnessButtonId != -1) {
            findViewById<RadioButton>(selectedFitnessButtonId).text.toString()
        } else {
            ""
        }

        // Simple validation to make sure all fields are filled
        if (age == null || emergencyContact.isBlank() || fitnessLevel.isBlank()) {
            Toast.makeText(this, "Please fill out all fields", Toast.LENGTH_SHORT).show()
            return
        }

        // For this project, we'll use a single, static user ID for simplicity.
        val userId = "user123"
        val userProfile = hashMapOf(
            "age" to age,
            "emergencyContact" to emergencyContact,
            "fitnessLevel" to fitnessLevel
        )

        db.collection("users").document(userId).set(userProfile)
            .addOnSuccessListener {
                Toast.makeText(this, "Profile saved!", Toast.LENGTH_SHORT).show()
                val intent = Intent(this, WorkoutActivity::class.java)
                // This line is critical: it passes the user ID to the next screen
                intent.putExtra("USER_ID", userId)
                startActivity(intent)
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error saving profile: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }
}

