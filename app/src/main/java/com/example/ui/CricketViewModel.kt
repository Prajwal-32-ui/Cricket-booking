package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.Booking
import com.example.data.CricketRepository
import com.example.data.Ground
import com.example.data.Player
import com.example.data.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

class CricketViewModel(private val repository: CricketRepository) : ViewModel() {

    init {
        viewModelScope.launch {
            repository.prepopulateIfEmpty()
        }
    }

    // Reactively observe tables
    val userProfile: StateFlow<UserProfile?> = repository.userProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val grounds: StateFlow<List<Ground>> = repository.allGrounds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookings: StateFlow<List<Booking>> = repository.allBookings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val players: StateFlow<List<Player>> = repository.allPlayers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // UI state for search & filtering
    private val _playerSearchQuery = MutableStateFlow("")
    val playerSearchQuery: StateFlow<String> = _playerSearchQuery.asStateFlow()

    private val _selectedGroundForBooking = MutableStateFlow<Ground?>(null)
    val selectedGroundForBooking: StateFlow<Ground?> = _selectedGroundForBooking.asStateFlow()

    // Filtered players based on search query
    val filteredPlayers: StateFlow<List<Player>> = combine(players, playerSearchQuery) { playersList, query ->
        if (query.isBlank()) {
            playersList
        } else {
            playersList.filter {
                it.name.contains(query, ignoreCase = true) ||
                it.role.contains(query, ignoreCase = true) ||
                it.status.contains(query, ignoreCase = true)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Simulator states for live real-time feel
    private val _lastRefreshedTime = MutableStateFlow(System.currentTimeMillis())
    val lastRefreshedTime: StateFlow<Long> = _lastRefreshedTime.asStateFlow()

    private val _isSimulatingLiveFeed = MutableStateFlow(false)
    val isSimulatingLiveFeed: StateFlow<Boolean> = _isSimulatingLiveFeed.asStateFlow()

    fun updatePlayerSearchQuery(query: String) {
        _playerSearchQuery.value = query
    }

    fun selectGroundForBooking(ground: Ground?) {
        _selectedGroundForBooking.value = ground
    }

    // --- Actions ---

    fun signUpUser(name: String, age: Int, contact: String, preferredRole: String) {
        viewModelScope.launch {
            repository.saveUserProfile(name, age, contact, preferredRole)
            // Save themselves as a player status too!
            repository.addPlayer(
                name = "$name (Me)",
                age = age,
                role = preferredRole,
                contact = contact,
                status = "Available"
            )
        }
    }

    fun bookGroundSlot(groundId: Int, groundName: String, date: String, timeSlot: String, bookerName: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repository.bookGround(groundId, groundName, date, timeSlot, bookerName)
            onSuccess()
        }
    }

    fun cancelGroundBooking(bookingId: Int) {
        viewModelScope.launch {
            repository.cancelBooking(bookingId)
        }
    }

    fun addNewPlayerFriend(name: String, age: Int, role: String, contact: String, initialStatus: String) {
        viewModelScope.launch {
            repository.addPlayer(name, age, role, contact, initialStatus)
        }
    }

    fun togglePlayerStatus(playerId: Int, currentStatus: String) {
        viewModelScope.launch {
            val nextStatus = when (currentStatus) {
                "Available" -> "On the Way!"
                "On the Way!" -> "Maybe"
                "Maybe" -> "Unavailable"
                else -> "Available"
            }
            repository.updatePlayerStatus(playerId, nextStatus)
        }
    }

    fun updatePlayerDirectStatus(playerId: Int, status: String) {
        viewModelScope.launch {
            repository.updatePlayerStatus(playerId, status)
        }
    }

    fun removePlayerFriend(playerId: Int) {
        viewModelScope.launch {
            repository.deletePlayer(playerId)
        }
    }

    // Simulates real-time network statuses changes (e.g., cricket group active tracking)
    fun simulateRealTimeAvailability() {
        if (_isSimulatingLiveFeed.value) return
        _isSimulatingLiveFeed.value = true
        _lastRefreshedTime.value = System.currentTimeMillis()
        
        viewModelScope.launch {
            val currentPlayers = players.value
            if (currentPlayers.isNotEmpty()) {
                val statuses = listOf("Available", "Unavailable", "Maybe", "On the Way!")
                val shuffled = currentPlayers.shuffled()
                // Take 1 to 2 random player connections to update state
                val playersToUpdate = shuffled.take(Random.nextInt(1, 4))
                playersToUpdate.forEach { player ->
                    if (!player.name.contains("(Me)")) {
                        val newStatus = statuses.filter { it != player.status }.random()
                        repository.updatePlayerStatus(player.id, newStatus)
                    }
                }
            }
            // Add a realistic high-tech connection lag to make searching state authentic and beautiful
            kotlinx.coroutines.delay(1200)
            _isSimulatingLiveFeed.value = false
        }
    }
}

class CricketViewModelFactory(private val repository: CricketRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CricketViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return CricketViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
