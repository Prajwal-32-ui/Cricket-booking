package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class CricketRepository(private val cricketDao: CricketDao) {

    val userProfile: Flow<UserProfile?> = cricketDao.getUserProfile()
    val allGrounds: Flow<List<Ground>> = cricketDao.getAllGrounds()
    val allBookings: Flow<List<Booking>> = cricketDao.getAllBookings()
    val allPlayers: Flow<List<Player>> = cricketDao.getAllPlayers()

    // Initialize with sample data if the repository finds DB is empty
    suspend fun prepopulateIfEmpty() {
        // Enforce Lumbini Indoor Cricket as the sole ground by clearing first
        cricketDao.deleteAllGrounds()
        val sampleGrounds = listOf(
            Ground(
                id = 1,
                name = "Lumbini Indoor Cricket",
                location = "Sankhamul, Kathmandu • 1.2 km away",
                pricePerHour = 1500.0,
                rating = 4.8f,
                description = "Nepal's premium indoor cricket arena. Standard size pitches, synthetic turf, bowling machine, and stellar floodlights.",
                type = "Indoor Net"
            )
        )
        cricketDao.insertGrounds(sampleGrounds)

        val currentPlayers = cricketDao.getAllPlayers().first()
        // Ensure at least 11 players are always initialized for proper split-money and minimum player constraint (10 players)
        if (currentPlayers.size < 10) {
            cricketDao.deleteAllPlayers()
            val samplePlayers = listOf(
                Player(
                    name = "Aryan Sharma (Captain)",
                    age = 17,
                    role = "All-Rounder",
                    contact = "+977 98412 34560",
                    status = "Available"
                ),
                Player(
                    name = "Deepak Patel",
                    age = 17,
                    role = "Batsman",
                    contact = "+977 98412 34561",
                    status = "Available"
                ),
                Player(
                    name = "Preet Joshi",
                    age = 18,
                    role = "Bowler",
                    contact = "+977 98412 34562",
                    status = "Available"
                ),
                Player(
                    name = "Shubman Roy",
                    age = 17,
                    role = "Batsman",
                    contact = "+977 98412 34563",
                    status = "Available"
                ),
                Player(
                    name = "Rahul Adhikari",
                    age = 17,
                    role = "Bowler",
                    contact = "+977 98412 34564",
                    status = "Available"
                ),
                Player(
                    name = "Ketan Mehta",
                    age = 17,
                    role = "Wicketkeeper",
                    contact = "+977 98412 34565",
                    status = "Available"
                ),
                Player(
                    name = "Sarfraz Ahmed",
                    age = 17,
                    role = "Bowler",
                    contact = "+977 98412 34566",
                    status = "Available"
                ),
                Player(
                    name = "Pradip Khadka",
                    age = 17,
                    role = "Batsman",
                    contact = "+977 98412 34567",
                    status = "Available"
                ),
                Player(
                    name = "Sameer KC",
                    age = 18,
                    role = "Bowler",
                    contact = "+977 98412 34568",
                    status = "Available"
                ),
                Player(
                    name = "Rohan Shrestha",
                    age = 17,
                    role = "All-Rounder",
                    contact = "+977 98412 34569",
                    status = "Available"
                ),
                Player(
                    name = "Manish Pandey",
                    age = 17,
                    role = "Batsman",
                    contact = "+977 98412 34570",
                    status = "On the Way!"
                )
            )
            cricketDao.insertPlayers(samplePlayers)

            // Re-insert profile player if user already has a profile!
            val profile = cricketDao.getUserProfile().first()
            if (profile != null) {
                cricketDao.insertPlayer(
                    Player(
                        name = "${profile.name} (Me)",
                        age = profile.age,
                        role = profile.preferredRole,
                        contact = profile.contact,
                        status = "Available"
                    )
                )
            }
        }
    }

    suspend fun saveUserProfile(name: String, age: Int, contact: String, role: String) {
        val profile = UserProfile(name = name, age = age, contact = contact, preferredRole = role)
        cricketDao.insertOrUpdateProfile(profile)
    }

    suspend fun bookGround(groundId: Int, groundName: String, date: String, timeSlot: String, bookerName: String): Booking {
        val booking = Booking(
            groundId = groundId,
            groundName = groundName,
            date = date,
            timeSlot = timeSlot,
            bookerName = bookerName
        )
        cricketDao.insertBooking(booking)
        return booking
    }

    suspend fun cancelBooking(bookingId: Int) {
        cricketDao.deleteBooking(bookingId)
    }

    suspend fun addPlayer(name: String, age: Int, role: String, contact: String, status: String) {
        val player = Player(
            name = name,
            age = age,
            role = role,
            contact = contact,
            status = status
        )
        cricketDao.insertPlayer(player)
    }

    suspend fun updatePlayerStatus(playerId: Int, status: String) {
        cricketDao.updatePlayerStatus(playerId, status, System.currentTimeMillis())
    }

    suspend fun deletePlayer(playerId: Int) {
        cricketDao.deletePlayer(playerId)
    }
}
