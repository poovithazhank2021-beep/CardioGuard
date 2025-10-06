package com.poovithazhan.cardioguard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.poovithazhan.cardioguard.databinding.ActivityHistoryBinding
import java.text.SimpleDateFormat
import java.util.Locale

// Data class to hold a single workout summary
data class WorkoutSummary(
    val duration: String = "",
    val criticalAlerts: Long = 0, // Firestore saves numbers as Long
    val timestamp: Timestamp? = null
)

// The Adapter to manage the list of workout summaries
class HistoryAdapter(private val workouts: List<WorkoutSummary>) :
    RecyclerView.Adapter<HistoryAdapter.WorkoutViewHolder>() {

    class WorkoutViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val dateTextView: TextView = view.findViewById(R.id.dateTextView)
        val durationTextView: TextView = view.findViewById(R.id.durationTextView)
        val alertsTextView: TextView = view.findViewById(R.id.alertsTextView)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WorkoutViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_workout_history, parent, false)
        return WorkoutViewHolder(view)
    }

    override fun onBindViewHolder(holder: WorkoutViewHolder, position: Int) {
        val workout = workouts[position]
        holder.durationTextView.text = "Duration: ${workout.duration}"
        holder.alertsTextView.text = "Critical Alerts: ${workout.criticalAlerts}"

        // Format the timestamp into a readable date string
        workout.timestamp?.let {
            val sdf = SimpleDateFormat("MMMM dd, yyyy 'at' h:mm a", Locale.getDefault())
            holder.dateTextView.text = sdf.format(it.toDate())
        }
    }

    override fun getItemCount() = workouts.size
}


class HistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHistoryBinding
    private val db = FirebaseFirestore.getInstance()
    private val workoutList = mutableListOf<WorkoutSummary>()
    private lateinit var historyAdapter: HistoryAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Setup the RecyclerView and Adapter
        historyAdapter = HistoryAdapter(workoutList)
        binding.historyRecyclerView.adapter = historyAdapter

        fetchWorkoutHistory()
    }

    private fun fetchWorkoutHistory() {
        val userId = "user123" // The same static ID we use everywhere

        db.collection("workouts")
            .whereEqualTo("userId", userId)
            .orderBy("timestamp", Query.Direction.DESCENDING) // Show newest workouts first
            .get()
            .addOnSuccessListener { documents ->
                workoutList.clear()
                for (document in documents) {
                    val summary = document.toObject(WorkoutSummary::class.java)
                    workoutList.add(summary)
                }
                historyAdapter.notifyDataSetChanged() // Refresh the list
            }
            .addOnFailureListener { exception ->
                // Handle error
            }
    }
}
