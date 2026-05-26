package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface CricketDao {

    // --- User Profile ---
    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    fun getUserProfile(): Flow<UserProfile?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateProfile(profile: UserProfile)

    // --- Grounds ---
    @Query("SELECT * FROM grounds ORDER BY name ASC")
    fun getAllGrounds(): Flow<List<Ground>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGrounds(grounds: List<Ground>)

    @Query("SELECT * FROM grounds WHERE id = :groundId LIMIT 1")
    suspend fun getGroundById(groundId: Int): Ground?

    // --- Bookings ---
    @Query("SELECT * FROM bookings ORDER BY timestamp DESC")
    fun getAllBookings(): Flow<List<Booking>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBooking(booking: Booking)

    @Query("DELETE FROM bookings WHERE id = :bookingId")
    suspend fun deleteBooking(bookingId: Int)

    // --- Players ---
    @Query("SELECT * FROM players ORDER BY name ASC")
    fun getAllPlayers(): Flow<List<Player>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlayer(player: Player)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlayers(players: List<Player>)

    @Query("DELETE FROM grounds")
    suspend fun deleteAllGrounds()

    @Query("DELETE FROM players")
    suspend fun deleteAllPlayers()

    @Update
    suspend fun updatePlayer(player: Player)

    @Query("UPDATE players SET status = :status, lastUpdated = :lastUpdated WHERE id = :playerId")
    suspend fun updatePlayerStatus(playerId: Int, status: String, lastUpdated: Long)

    @Query("DELETE FROM players WHERE id = :playerId")
    suspend fun deletePlayer(playerId: Int)
}
