CardioGuard: An AI-Powered Workout Safety & Anomaly Detection System

CardioGuard is an advanced Android application that functions as an intelligent, real-time safety monitor for gym-goers. It goes beyond standard fitness tracking by analyzing personalized physiological data to detect patterns of dangerous over-exertion and provides a multi-stage alert system to prevent potential medical incidents during a workout.

This project was built as a 10-credit final year mini-project and demonstrates a full-stack system with a native Android client, a cloud database, and a novel, rule-based AI engine.

Core Features

Personalized, Risk-Adjusted Safety Model:

Creates a unique user safety profile based on Age, Fitness Level, and self-disclosed risk factors (e.g., use of performance enhancers).

The "brain" of the app is a personalized algorithm that dynamically calculates conservative "Warning" and "Critical" heart rate zones based on this complete profile.

The "Recovery Guardian" (HRR Analysis):

An innovative feature that analyzes Heart Rate Recovery (HRR), a key indicator of cardiac fatigue.

If the user's heart rate fails to drop sufficiently during a rest period, the app triggers a "Recovery Slow" alert, advising the user to take a longer rest before their next set.

Multi-Stage Automated Alert System:

Visual Feedback: The app's entire background changes color (Green, Yellow, Orange, Red) to provide at-a-glance status of the user's current strain.

Pop-up Alert: A critical anomaly triggers a pop-up dialog that the user must acknowledge.

Emergency SMS: Automatically sends a pre-written emergency SMS to the user's chosen contact.

Manual SOS Button with Live Location:

A user-initiated SOS button for any emergency (injury, distress).

Sends an emergency SMS with a clickable Google Maps link to the user's current GPS location.

Workout History & Data Persistence:

All user profiles are saved to a Firebase Firestore cloud database.

Completed workout summaries, including duration and any alerts triggered, are saved to a separate workouts collection in Firebase.

A "Workout History" screen retrieves and displays this data to the user.

Advanced Simulator (For Demonstration):

A fully automated, hands-free simulation engine (built into the app) that runs a pre-defined workout script.

This allows for a reliable and professional demonstration of all anomaly detection features (High Strain, Recovery Slow, Critical Alert) without needing live hardware.

Technology Stack

Client (Frontend): 100% native Android, written in Kotlin.

UI: Modern Android UI with View Binding and RecyclerView.

Backend (BaaS): Google Firebase

Firestore Database: For storing all user profiles and workout history.

Firebase Authentication: Used for user management.

Alerting: Android SmsManager and FusedLocationProviderClient for location data.

Version Control: Git