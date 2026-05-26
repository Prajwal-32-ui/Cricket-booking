package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: Int = 1,
    val name: String,
    val age: Int,
    val contact: String,
    val preferredRole: String // "Batsman", "Bowler", "All-Rounder", "Wicketkeeper"
)

@Entity(tableName = "grounds")
data class Ground(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val location: String,
    val pricePerHour: Double,
    val rating: Float,
    val description: String,
    val type: String // "Indoor Net", "Outdoor Turf", "Stadium Ground", "Box Cricket"
)

@Entity(tableName = "bookings")
data class Booking(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val groundId: Int,
    val groundName: String,
    val date: String,
    val timeSlot: String,
    val bookerName: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "players")
data class Player(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val age: Int,
    val role: String, // "Batsman", "Bowler", "All-Rounder", "Wicketkeeper"
    val contact: String,
    val status: String, // "Available", "Unavailable", "Maybe", "On the Way!"
    val lastUpdated: Long = System.currentTimeMillis()
)
