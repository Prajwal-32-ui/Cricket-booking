package com.example.ui

import android.widget.Toast
import com.example.ui.theme.*
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Booking
import com.example.data.Ground
import com.example.data.Player
import com.example.data.UserProfile
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CricketAppUi(viewModel: CricketViewModel) {
    val context = LocalContext.current
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val grounds by viewModel.grounds.collectAsStateWithLifecycle()
    val bookings by viewModel.bookings.collectAsStateWithLifecycle()
    val players by viewModel.players.collectAsStateWithLifecycle()
    val filteredPlayers by viewModel.filteredPlayers.collectAsStateWithLifecycle()
    val playerSearchQuery by viewModel.playerSearchQuery.collectAsStateWithLifecycle()
    val selectedGroundForBooking by viewModel.selectedGroundForBooking.collectAsStateWithLifecycle()
    val isSimulatingFeed by viewModel.isSimulatingLiveFeed.collectAsStateWithLifecycle()
    val lastRefreshedTime by viewModel.lastRefreshedTime.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(0) } // 0: Grounds, 1: Live Squad, 2: Bookings, 3: Profile
    var showAddPlayerDialog by remember { mutableStateOf(false) }

    // Edge to edge parent layout
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        if (userProfile == null) {
            // First time launch: Cricket themed registration
            CricketSignUpScreen(onSignUp = { name, age, contact, role ->
                viewModel.signUpUser(name, age, contact, role)
                Toast.makeText(context, "Welcome to Cricket Booking Squad, $name!", Toast.LENGTH_SHORT).show()
            })
        } else {
            // Logged in: Main Cricket Dashboard
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.SportsCricket,
                                        contentDescription = "App Icon",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Cricket Booking",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp,
                                        fontFamily = FontFamily.SansSerif,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                                
                                // Real-Time pulsing signal badge
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
                                    val scale by infiniteTransition.animateFloat(
                                        initialValue = 0.8f,
                                        targetValue = 1.3f,
                                        animationSpec = infiniteRepeatable(
                                            animation = tween(1000, easing = LinearEasing),
                                            repeatMode = RepeatMode.Reverse
                                        ),
                                        label = "pulse"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF4CAF50))
                                            .align(Alignment.CenterVertically)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Live Sync",
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                            scrolledContainerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier.testTag("app_top_bar")
                    )
                },
                bottomBar = {
                    NavigationBar(
                        tonalElevation = 8.dp,
                        modifier = Modifier.testTag("bottom_nav")
                    ) {
                        NavigationBarItem(
                            selected = activeTab == 0,
                            onClick = { activeTab = 0 },
                            icon = { Icon(Icons.Default.Place, contentDescription = "Grounds") },
                            label = { Text("Grounds", fontSize = 11.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                        )
                        NavigationBarItem(
                            selected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            icon = { 
                                BadgedBox(badge = {
                                    Badge { Text("${players.filter { it.status == "Available" }.size}") }
                                }) {
                                    Icon(Icons.Default.Group, contentDescription = "Live Squad")
                                }
                            },
                            label = { Text("Live Squad", fontSize = 11.sp) }
                        )
                        NavigationBarItem(
                            selected = activeTab == 2,
                            onClick = { activeTab = 2 },
                            icon = { 
                                BadgedBox(badge = {
                                    if (bookings.isNotEmpty()) {
                                        Badge { Text("${bookings.size}") }
                                    }
                                }) {
                                    Icon(Icons.Default.DateRange, contentDescription = "Bookings")
                                }
                            },
                            label = { Text("Bookings", fontSize = 11.sp) }
                        )
                        NavigationBarItem(
                            selected = activeTab == 3,
                            onClick = { activeTab = 3 },
                            icon = { Icon(Icons.Default.Person, contentDescription = "Profile") },
                            label = { Text("My Profile", fontSize = 11.sp) }
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (activeTab) {
                        0 -> GroundsTab(
                            grounds = grounds,
                            onBookClick = { viewModel.selectGroundForBooking(it) }
                        )
                        1 -> LiveSquadTab(
                            players = filteredPlayers,
                            searchQuery = playerSearchQuery,
                            isSimulating = isSimulatingFeed,
                            lastRefreshed = lastRefreshedTime,
                            onQueryChange = { viewModel.updatePlayerSearchQuery(it) },
                            onRefreshClick = { viewModel.simulateRealTimeAvailability() },
                            onToggleStatus = { id, status -> viewModel.togglePlayerStatus(id, status) },
                            onAddPlayerClick = { showAddPlayerDialog = true },
                            onDeletePlayer = { viewModel.removePlayerFriend(it) }
                        )
                        2 -> BookingsTab(
                            bookings = bookings,
                            onCancelBooking = { viewModel.cancelGroundBooking(it) }
                        )
                        3 -> ProfileTab(
                            profile = userProfile,
                            bookingsCount = bookings.size,
                            squadCount = players.size,
                            onResetProfile = {
                                // Clear and reset
                                // We can reset by signing up with invalid or simply wiping database records
                                // Let's trigger a beautiful wipe
                                viewModel.signUpUser("", 0, "", "") // Simple profile invalid trigger
                            }
                        )
                    }

                    // Booking Dialog Sheets
                    selectedGroundForBooking?.let { ground ->
                        BookingFormDialog(
                            ground = ground,
                            players = players,
                            onDismiss = { viewModel.selectGroundForBooking(null) },
                            onConfirmBooking = { date, slot ->
                                viewModel.bookGroundSlot(
                                    groundId = ground.id,
                                    groundName = ground.name,
                                    date = date,
                                    timeSlot = slot,
                                    bookerName = userProfile?.name ?: "Prajwal",
                                    onSuccess = {
                                        viewModel.selectGroundForBooking(null)
                                        activeTab = 2 // Redirect to Bookings
                                        Toast.makeText(context, "Rs. Transaction Successful! Game Ready.", Toast.LENGTH_LONG).show()
                                    }
                                )
                            }
                        )
                    }

                    // Add Friend Dialog Sheet
                    if (showAddPlayerDialog) {
                        AddPlayerDialog(
                            onDismiss = { showAddPlayerDialog = false },
                            onAddPlayer = { name, age, role, phone, status ->
                                viewModel.addNewPlayerFriend(name, age, role, phone, status)
                                showAddPlayerDialog = false
                                Toast.makeText(context, "Added $name to Live Squad!", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
        }
    }
}

// --- SIGN UP SCREEN (For 17 y/o & Students) ---
@Composable
fun CricketSignUpScreen(onSignUp: (String, Int, String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var ageStr by remember { mutableStateOf("17") }
    var contact by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf("All-Rounder") }

    val roles = listOf("All-Rounder", "Batsman", "Bowler", "Wicketkeeper")
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0F2615),
                        Color(0xFF1B2C1F),
                        Color(0xFF0D140F)
                    )
                )
            )
    ) {
        // Decorative Cricket pitch lines in background
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.03f),
                radius = size.width * 0.7f,
                center = Offset(size.width * 0.5f, 0f),
                style = Stroke(width = 8.dp.toPx())
            )
            drawRect(
                color = Color.White.copy(alpha = 0.02f),
                topLeft = Offset(0f, size.height * 0.7f),
                size = Size(size.width, size.height * 0.3f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .statusBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Header Sports Icon
            Icon(
                imageVector = Icons.Default.SportsCricket,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.1f))
                    .padding(16.dp)
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Cricket Booking App",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Organize friendly matches, secure local sports turfs, and check players' active availability in real-time!",
                color = Color.LightGray,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Spacer(modifier = Modifier.height(28.dp))

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Color.White.copy(alpha = 0.08f)
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Create Student Profile",
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.secondary,
                        fontSize = 16.sp
                    )

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Your Full Name", color = Color.White.copy(alpha = 0.7f)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                            focusedLabelColor = MaterialTheme.colorScheme.primary,
                            unfocusedLabelColor = Color.White.copy(alpha = 0.5f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("signup_name_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = ageStr,
                            onValueChange = { ageStr = it },
                            label = { Text("Age", color = Color.White.copy(alpha = 0.7f)) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("signup_age_input")
                        )

                        OutlinedTextField(
                            value = contact,
                            onValueChange = { contact = it },
                            label = { Text("Mobile/Contact", color = Color.White.copy(alpha = 0.7f)) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            placeholder = { Text("+91 xxxxx xxxxx", color = Color.White.copy(alpha = 0.3f)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier
                                .weight(2f)
                                .testTag("signup_contact_input")
                        )
                    }

                    // Preferred Role Dropdown Choices
                    Column {
                        Text(
                            text = "Preferred Playing Hand/Role:",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            roles.forEach { role ->
                                val isSelected = role == selectedRole
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.05f))
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.secondary else Color.White.copy(alpha = 0.2f),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable { selectedRole = role }
                                        .padding(vertical = 10.dp, horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = role,
                                        fontSize = 10.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.7f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    val age = ageStr.toIntOrNull() ?: 0
                    if (name.isBlank() || contact.isBlank() || age <= 0) {
                        Toast.makeText(context, "Please complete your profile details first!", Toast.LENGTH_SHORT).show()
                    } else {
                        onSignUp(name, age, contact, selectedRole)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("signup_submit")
            ) {
                Icon(Icons.Default.SportsCricket, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Get Active & Sign Up", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            }
        }
    }
}

// --- TAB 1: GROUNDS SCREEN ---
@Composable
fun GroundsTab(grounds: List<Ground>, onBookClick: (Ground) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Nearby Cricket Stadiums & Nets",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Instantly reserve the best local turf courts below.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (grounds.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(grounds) { ground ->
                    GroundItemCard(ground = ground, onBookNow = { onBookClick(ground) })
                }
            }
        }
    }
}

@Composable
fun GroundItemCard(ground: Ground, onBookNow: () -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(16.dp)
            ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            // Elegant Canvas Drawing of Cricket Pitch Layout!
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF1E5D2F).copy(alpha = 0.85f),
                                Color(0xFF2E7D32)
                            )
                        )
                    )
            ) {
                // Pitch Graphics Canvas
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // White outer oval boundaries
                    drawRect(
                        color = Color.White.copy(alpha = 0.25f),
                        topLeft = Offset(12.dp.toPx(), 12.dp.toPx()),
                        size = Size(size.width - 24.dp.toPx(), size.height - 24.dp.toPx()),
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                    
                    // Central Pitch Block
                    drawRect(
                        color = Color(0xFFE0C097), // Clay/Soil Pitch Tan
                        topLeft = Offset(size.width * 0.38f, size.height * 0.22f),
                        size = Size(size.width * 0.24f, size.height * 0.56f)
                    )
                    
                    // Crease Lines
                    drawLine(
                        color = Color.White,
                        start = Offset(size.width * 0.40f, size.height * 0.3f),
                        end = Offset(size.width * 0.60f, size.height * 0.3f),
                        strokeWidth = 2.dp.toPx()
                    )
                    drawLine(
                        color = Color.White,
                        start = Offset(size.width * 0.40f, size.height * 0.7f),
                        end = Offset(size.width * 0.60f, size.height * 0.7f),
                        strokeWidth = 2.dp.toPx()
                    )

                    // Draw 3 small yellow lines representing stumps
                    drawCircle(color = Color(0xFFFF9800), radius = 3.dp.toPx(), center = Offset(size.width * 0.45f, size.height * 0.26f))
                    drawCircle(color = Color(0xFFFF9800), radius = 3.dp.toPx(), center = Offset(size.width * 0.50f, size.height * 0.26f))
                    drawCircle(color = Color(0xFFFF9800), radius = 3.dp.toPx(), center = Offset(size.width * 0.55f, size.height * 0.26f))
                    
                    drawCircle(color = Color(0xFFFF9800), radius = 3.dp.toPx(), center = Offset(size.width * 0.45f, size.height * 0.74f))
                    drawCircle(color = Color(0xFFFF9800), radius = 3.dp.toPx(), center = Offset(size.width * 0.50f, size.height * 0.74f))
                    drawCircle(color = Color(0xFFFF9800), radius = 3.dp.toPx(), center = Offset(size.width * 0.55f, size.height * 0.74f))
                }

                // Type details chip over turf drawing
                Box(
                    modifier = Modifier
                        .padding(12.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .align(Alignment.BottomStart)
                ) {
                    Text(
                        text = ground.type,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                // Rating overlay
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.6f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Rating",
                        tint = SportsGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = ground.rating.toString(),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Description Fields
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = ground.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = "Location",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = ground.location,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = ground.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text(
                            text = "PRICE PER HOUR",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                        Text(
                            text = "Rs. ${ground.pricePerHour.toInt()} / hr",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Button(
                        onClick = onBookNow,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.height(42.dp)
                    ) {
                        Icon(Icons.Default.SportsCricket, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Book Ground", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

// --- TAB 2: LIVE SQUAD / PLAYER AVAILABILITY ---
@Composable
fun LiveSquadTab(
    players: List<Player>,
    searchQuery: String,
    isSimulating: Boolean,
    lastRefreshed: Long,
    onQueryChange: (String) -> Unit,
    onRefreshClick: () -> Unit,
    onToggleStatus: (Int, String) -> Unit,
    onAddPlayerClick: () -> Unit,
    onDeletePlayer: (Int) -> Unit
) {
    val context = LocalContext.current
    var isCheckingByButton by remember { mutableStateOf(false) }

    LaunchedEffect(isSimulating) {
        if (isSimulating) {
            isCheckingByButton = true
        } else {
            delay(400)
            isCheckingByButton = false
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddPlayerClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_player_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Mate to Squad")
            }
        }
    ) { paddingVals ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingVals)
                .padding(16.dp)
        ) {
            // Heading with Real-Time concept
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Live Match Coordinator 🏏",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        
                        // Last update string
                        val timeDiff = (System.currentTimeMillis() - lastRefreshed) / 1000
                        val updateLabel = if (timeDiff < 5) "Real-time sync active" else "$timeDiff seconds ago"
                        
                        Text(
                            text = "Sync status: $updateLabel",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }

                    // Button to trigger "Verifying Live Connections" status updates simulation
                    Button(
                        onClick = onRefreshClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("sync_network_button")
                    ) {
                        if (isCheckingByButton) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Checking...", fontSize = 12.sp)
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Sync Feed",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Real-time Poll", fontSize = 12.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Squad Filters Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onQueryChange,
                placeholder = { Text("Search friends by name, hand/role, status...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_player_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Player Quick Statistics summary
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Player Contacts Found (${players.size})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Available: ${players.filter { it.status == "Available" || it.status == "On the Way!" }.size}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (players.isEmpty()) {
                // Empty state
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Group,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No mates in your list yet!",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Click the (+) FAB below to add your cricket buddies.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(players) { player ->
                        PlayerRowCard(
                            player = player,
                            onToggleStatus = { onToggleStatus(player.id, player.status) },
                            onInviteWhatsApp = {
                                Toast.makeText(
                                    context,
                                    "📤 Sending match request invite to ${player.name}!",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            onDelete = { onDeletePlayer(player.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PlayerRowCard(
    player: Player,
    onToggleStatus: () -> Unit,
    onInviteWhatsApp: () -> Unit,
    onDelete: () -> Unit
) {
    // Unique color palette representing different cricket roles
    val avatarBg = when (player.role) {
        "All-Rounder" -> Color(0xFFE8F5E9)
        "Batsman" -> Color(0xFFFFF8E1)
        "Bowler" -> Color(0xFFE3F2FD)
        else -> Color(0xFFF3E5F5)
    }
    val avatarText = when (player.role) {
        "All-Rounder" -> Color(0xFF2E7D32)
        "Batsman" -> Color(0xFFFF8F00)
        "Bowler" -> Color(0xFF1565C0)
        else -> Color(0xFF6A1B9A)
    }

    val badgeColors = when (player.status) {
        "Available" -> Triple(Color(0xFFE8F5E9), Color(0xFF2E7D32), "Available")
        "On the Way!" -> Triple(Color(0xFFE1F5FE), Color(0xFF0288D1), "On the Way")
        "Maybe" -> Triple(Color(0xFFFFF3E0), Color(0xFFEF6C00), "Maybe")
        else -> Triple(Color(0xFFFFEBEE), Color(0xFFC62828), "Unavailable")
    }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                RoundedCornerShape(12.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Player Role Avatar
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(avatarBg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = player.role.take(2).uppercase(),
                    color = avatarText,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Name & details
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = player.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${player.age} yrs • ${player.role}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = player.contact,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }

            // Quick interaction actions
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Interactive Status Pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(badgeColors.first)
                        .clickable { onToggleStatus() }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = badgeColors.third,
                        color = badgeColors.second,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Call Invite Button
                IconButton(
                    onClick = onInviteWhatsApp,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Phone,
                        contentDescription = "Contact Match Request",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Delete Friend Button
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Remove Mate",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

// --- TAB 3: BOOKINGS HISTORY LIST ---
@Composable
fun BookingsTab(bookings: List<Booking>, onCancelBooking: (Int) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Column {
            Text(
                text = "Your Reserved Grounds",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Present these booking cards at the turf complexes on entry.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (bookings.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.SportsCricket,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(12.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No Active Bookings Yet!",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Head to the 'Grounds' tab to search, pick convenient slots, and book your cricket court with ease.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(bookings) { booking ->
                    BookingReceiptCard(booking = booking, onCancelClick = { onCancelBooking(booking.id) })
                }
            }
        }
    }
}

@Composable
fun BookingReceiptCard(booking: Booking, onCancelClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                RoundedCornerShape(16.dp)
            )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Receipt Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Confirmed",
                        tint = Color(0xFF4CAF50),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "BOOKING CONFIRMED",
                        color = Color(0xFF1E5D2F),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Text(
                    text = "ID: #${booking.id + 1000}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Booker & Ground parameters
            Text(
                text = booking.groundName,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Time Slots parameters
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "BOOKED DATE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                    Text(
                        text = booking.date,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "PLAYING TIMESLOT",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                    Text(
                        text = booking.timeSlot,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Booked by: ${booking.bookerName}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "Cancel Pitch",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clickable { onCancelClick() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

// --- TAB 4: MY PROFILE CARD SCREEN ---
@Composable
fun ProfileTab(
    profile: UserProfile?,
    bookingsCount: Int,
    squadCount: Int,
    onResetProfile: () -> Unit
) {
    if (profile == null) return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Text(
            text = "Squad member profile",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.Start)
        )
        Spacer(modifier = Modifier.height(16.dp))

        // Large Player badge card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Profile avatar indicator with wooden bat color
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(SportsGold),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SportsCricket,
                        contentDescription = "Pro Player",
                        tint = Color(0xFF1E5D2F),
                        modifier = Modifier.size(44.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = profile.name,
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )

                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.2f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "AGE: ${profile.age}",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Stats Dashboard Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = profile.preferredRole.uppercase(),
                            color = SportsGold,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "SQUAD POSITION",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 10.sp
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(30.dp)
                            .background(Color.White.copy(alpha = 0.3f))
                    )

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$bookingsCount",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            text = "GROUNDS RESERVED",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 10.sp
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(30.dp)
                            .background(Color.White.copy(alpha = 0.3f))
                    )

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$squadCount",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            text = "TOTAL BUDDIES",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Contact info Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    RoundedCornerShape(16.dp)
                )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Player Contact File",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "Primary Mobile", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(text = profile.contact, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "App Environment", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(text = "Live Sync Ready", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4CAF50))
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Reset Profile / Re-registration Simulator button
        TextButton(
            onClick = onResetProfile,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
        ) {
            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Edit / Reset Profile Details", fontWeight = FontWeight.SemiBold)
        }
    }
}

// --- BOOKING DIALOG COMPONENT ---
@Composable
fun BookingFormDialog(
    ground: Ground,
    players: List<Player>,
    onDismiss: () -> Unit,
    onConfirmBooking: (String, String) -> Unit
) {
    // Generate dates options dynamically
    val calendar = Calendar.getInstance()
    val sdf = SimpleDateFormat("EEE, d MMM", Locale.getDefault())
    val dates = List(3) { index ->
        if (index > 0) calendar.add(Calendar.DAY_OF_YEAR, 1)
        sdf.format(calendar.time)
    }

    var currentStep by remember { mutableStateOf(0) } // 0: Details, 1: Checkout, 2: Receipt Success
    val scrollState = androidx.compose.foundation.rememberScrollState()

    var selectedDate by remember { mutableStateOf(dates[0]) }
    val slots = listOf(
        "Morning (06:00 AM - 07:00 AM)",
        "Day Match (11:00 AM - 12:00 PM)",
        "Afternoon (04:00 PM - 05:00 PM)",
        "Floodlights (06:00 PM - 07:00 PM)",
        "Night Match (08:00 PM - 09:00 PM)"
    )
    var selectedSlot by remember { mutableStateOf(slots[2]) }
    var selectedHours by remember { mutableStateOf(1) } // 1 hr, 2 hrs, 3 hrs

    // Payment states
    var paymentGateway by remember { mutableStateOf("esewa") } // "esewa" or "fonepay"
    var paymentOption by remember { mutableStateOf("split") } // "split" (Rs. share) or "full" (full booking amount)
    
    // eSewa specific inputs
    var esewaMobile by remember { mutableStateOf("") }
    var esewaMpin by remember { mutableStateOf("") }
    
    // Simulation states
    var isProcessingPayment by remember { mutableStateOf(false) }
    var paymentProgressMessage by remember { mutableStateOf("") }

    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    // Available players from Live Squad
    // All players in DB with status "Available" or "On the Way!" plus you
    val activePlayingMates = players.filter { it.status == "Available" || it.status == "On the Way!" }
    val availableCount = activePlayingMates.size
    val isTeamCountValid = availableCount >= 10

    // Interactive custom splits choice checklist
    // Keep a list of player IDs included in the split calculation
    var includedPlayerIds by remember(activePlayingMates) {
        mutableStateOf(activePlayingMates.map { it.id }.toSet())
    }

    val finalSplitCount = includedPlayerIds.size
    val totalCost = ground.pricePerHour * selectedHours
    val splitShare = if (finalSplitCount > 0) totalCost / finalSplitCount else totalCost

    Dialog(onDismissRequest = { if (!isProcessingPayment) onDismiss() }) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
                .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .heightIn(max = 540.dp)
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when (currentStep) {
                            0 -> "Reserve Court 🏏"
                            1 -> "Secure Checkout"
                            else -> "Payment Done!"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (currentStep < 2) {
                        IconButton(onClick = onDismiss, enabled = !isProcessingPayment) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }
                }

                Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                when (currentStep) {
                    0 -> {
                        // --- STEP 0: DETAILS & BILL SPLITTING ---
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            // Ground Name summary
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f))
                                    .padding(12.dp)
                            ) {
                                Column {
                                    Text(
                                        text = ground.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "Base facility rate: Rs. ${ground.pricePerHour.toInt()} / hr",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                            }

                            // Dynamic duration hourly selector
                            Column {
                                Text(
                                    text = "Playing Duration:",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    listOf(1, 2, 3).forEach { hr ->
                                        val isSelected = hr == selectedHours
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                                .clickable { selectedHours = hr }
                                                .padding(vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "$hr Hour" + (if (hr > 1) "s" else ""),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            // Date Selection row
                            Column {
                                Text(
                                    text = "Game Date:",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    dates.forEach { date ->
                                        val isSelected = date == selectedDate
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                                .clickable { selectedDate = date }
                                                .padding(vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = date,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            // Match Slot
                            Column {
                                Text(
                                    text = "Preferred Time Slot:",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                        .clickable {
                                            // Rotate slot choices
                                            val nextIndex = (slots.indexOf(selectedSlot) + 1) % slots.size
                                            selectedSlot = slots[nextIndex]
                                        }
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = selectedSlot,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = "Drop Down",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            // Squad validation checklist & Live Split calculations
                            Column {
                                Text(
                                    text = "Match Team & Split-the-Bill:",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))

                                if (!isTeamCountValid) {
                                    // Error Warning State
                                    Card(
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f)
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Warning,
                                                contentDescription = "Under Limit",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(24.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text(
                                                    text = "Squad Limit Warning (Only $availableCount of 10 available)",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onErrorContainer
                                                )
                                                Text(
                                                    text = "At least 10 active players are required to schedule matches and split expenses at Lumbini Indoor. Go to 'Live Squad' tab to recruit mates or update availability!",
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    // Success / Active splitter state
                                    Card(
                                        colors = CardDefaults.cardColors(
                                            containerColor = Color(0xFF1E5D2F).copy(alpha = 0.08f)
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(1.dp, Color(0xFF1E5D2F).copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "✅ Core Team Size Match!",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF1E5D2F)
                                                )
                                                Text(
                                                    text = "$finalSplitCount Selected",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            
                                            Spacer(modifier = Modifier.height(8.dp))
                                            
                                            Text(
                                                text = "Include friends in split budget:",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            
                                            Spacer(modifier = Modifier.height(4.dp))
                                            
                                            // Horizontal scrollable chip of included players
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                activePlayingMates.forEach { player ->
                                                    val isSelected = includedPlayerIds.contains(player.id)
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                                            .clickable {
                                                                val nextSet = includedPlayerIds.toMutableSet()
                                                                if (isSelected) {
                                                                    if (nextSet.size > 1) nextSet.remove(player.id)
                                                                } else {
                                                                    nextSet.add(player.id)
                                                                }
                                                                includedPlayerIds = nextSet
                                                            }
                                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                                    ) {
                                                        Text(
                                                            text = (if (isSelected) "✓ " else "+ ") + player.name,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(8.dp))
                                            Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                                            Spacer(modifier = Modifier.height(8.dp))

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column {
                                                    Text(
                                                        text = "TOTAL COST",
                                                        fontSize = 9.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                                    )
                                                    Text(
                                                        text = "Rs. ${totalCost.toInt()}",
                                                        fontSize = 15.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                                Column(horizontalAlignment = Alignment.End) {
                                                    Text(
                                                        text = "YOUR SPLIT PORTION",
                                                        fontSize = 9.sp,
                                                        color = Color(0xFF1E5D2F)
                                                    )
                                                    Text(
                                                        text = "Rs. ${splitShare.toInt()} / player",
                                                        fontSize = 16.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = Color(0xFF1E5D2F)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Action button to step 2
                            Button(
                                onClick = { currentStep = 1 },
                                enabled = isTeamCountValid,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Select Payment Method", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    1 -> {
                        // --- STEP 1: PAYMENT CHOOSE GATEWAYS ---
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            // Summary of split share
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "Court Booking Split",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            text = "${ground.name} • ${selectedDate}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(
                                        text = if (paymentOption == "split") "Rs. ${splitShare.toInt()}" else "Rs. ${totalCost.toInt()}",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            // Payment Splitting Mode Option Box
                            Text(
                                text = "Choose Split Mode:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val options = listOf(
                                    "split" to "Pay Split Share\n(Rs. ${splitShare.toInt()})",
                                    "full" to "Pay Entire Bill\n(Rs. ${totalCost.toInt()})"
                                )
                                options.forEach { (optionKey, optionLabel) ->
                                    val isSelected = paymentOption == optionKey
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent)
                                            .border(
                                                width = 1.5.dp,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable { paymentOption = optionKey }
                                            .padding(10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = optionLabel,
                                            textAlign = TextAlign.Center,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            // Payment Gateway Selector: eSewa or Fonepay
                            Text(
                                text = "Select Portal Gateway:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // eSewa Choice Link
                                val isEsewa = paymentGateway == "esewa"
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isEsewa) Color(0xFF60BB46).copy(alpha = 0.1f) else Color.Transparent)
                                        .border(
                                            width = 2.dp,
                                            color = if (isEsewa) Color(0xFF60BB46) else MaterialTheme.colorScheme.outlineVariant,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable { paymentGateway = "esewa" }
                                        .padding(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            // Custom visual eSewa dot logo
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFF60BB46)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("e", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                            Text("eSewa", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (isEsewa) Color(0xFF60BB46) else MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        RadioButton(selected = isEsewa, onClick = { paymentGateway = "esewa" }, colors = RadioButtonDefaults.colors(selectedColor = Color(0xFF60BB46)))
                                    }
                                }

                                // Fonepay Choice Link
                                val isFonepay = paymentGateway == "fonepay"
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isFonepay) Color(0xFFE31B23).copy(alpha = 0.08f) else Color.Transparent)
                                        .border(
                                            width = 2.dp,
                                            color = if (isFonepay) Color(0xFFE31B23) else MaterialTheme.colorScheme.outlineVariant,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable { paymentGateway = "fonepay" }
                                        .padding(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            // Custom visual Fonepay dot logo
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(Color(0xFFE31B23)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("fp", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                            }
                                            Text("Fonepay", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (isFonepay) Color(0xFFE31B23) else MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        RadioButton(selected = isFonepay, onClick = { paymentGateway = "fonepay" }, colors = RadioButtonDefaults.colors(selectedColor = Color(0xFFE31B23)))
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            // Gateway specific forms
                            if (paymentGateway == "esewa") {
                                // eSewa Creds inputs
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = "eSewa Direct Account Login:",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF60BB46)
                                    )
                                    OutlinedTextField(
                                        value = esewaMobile,
                                        onValueChange = { esewaMobile = it },
                                        label = { Text("eSewa ID (Mobile No)") },
                                        placeholder = { Text("98xxxxxxxx") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = Color(0xFF60BB46),
                                            focusedLabelColor = Color(0xFF60BB46)
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = esewaMpin,
                                        onValueChange = { esewaMpin = it },
                                        label = { Text("Wallet MPIN password (4-Digits)") },
                                        placeholder = { Text("xxxx") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = Color(0xFF60BB46),
                                            focusedLabelColor = Color(0xFF60BB46)
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            } else {
                                // Fonepay QR scan image/graphic
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Instant FonePay Scan & Pay QR Code:",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFE31B23)
                                    )
                                    
                                    // Live QR Code Frame box
                                    Box(
                                        modifier = Modifier
                                            .size(130.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .border(2.dp, Color(0xFFE31B23), RoundedCornerShape(12.dp))
                                            .background(Color.White)
                                            .padding(6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        // Draw beautiful simulated QR Code Canvas
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val finderSize = 28.dp.toPx()
                                            val strokeW = 3.dp.toPx()
                                            
                                            // Top-Left corner finder
                                            drawRect(Color.Black, topLeft = Offset(0f, 0f), size = Size(finderSize, finderSize), style = Stroke(strokeW))
                                            drawRect(Color.Black, topLeft = Offset(6.dp.toPx(), 6.dp.toPx()), size = Size(finderSize - 12.dp.toPx(), finderSize - 12.dp.toPx()))
                                            
                                            // Top-Right corner finder
                                            drawRect(Color.Black, topLeft = Offset(size.width - finderSize, 0f), size = Size(finderSize, finderSize), style = Stroke(strokeW))
                                            drawRect(Color.Black, topLeft = Offset(size.width - finderSize + 6.dp.toPx(), 6.dp.toPx()), size = Size(finderSize - 12.dp.toPx(), finderSize - 12.dp.toPx()))
                                            
                                            // Bottom-Left corner finder
                                            drawRect(Color.Black, topLeft = Offset(0f, size.height - finderSize), size = Size(finderSize, finderSize), style = Stroke(strokeW))
                                            drawRect(Color.Black, topLeft = Offset(6.dp.toPx(), size.height - finderSize + 6.dp.toPx()), size = Size(finderSize - 12.dp.toPx(), finderSize - 12.dp.toPx()))
                                            
                                            // Draw random smaller dots in center to simulate QR code grids!
                                            val random = java.util.Random(9876)
                                            val gridSize = size.width / 14
                                            for (i in 0 until 14) {
                                                for (j in 0 until 14) {
                                                    // skip corner finders areas
                                                    if (i < 4 && j < 4) continue
                                                    if (i > 9 && j < 4) continue
                                                    if (i < 4 && j > 9) continue
                                                    if (random.nextBoolean()) {
                                                        drawRect(
                                                            color = Color.Black,
                                                            topLeft = Offset(i * gridSize, j * gridSize),
                                                            size = Size(gridSize - 1.dp.toPx(), gridSize - 1.dp.toPx())
                                                        )
                                                    }
                                                }
                                            }
                                            
                                            // Draw a small red Fonepay circle in center with text "fp" or sport bat!
                                            drawCircle(Color(0xFFE31B23), radius = 8.dp.toPx(), center = center)
                                        }
                                    }
                                    Text(
                                        text = "Scan QR with any Mobile Banking or Fonepay app to pay Rs. " + (if (paymentOption == "split") splitShare.toInt() else totalCost.toInt()),
                                        fontSize = 11.sp,
                                        textAlign = TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            if (isProcessingPayment) {
                                // Processing overlay/loader
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    CircularProgressIndicator(
                                        color = if (paymentGateway == "esewa") Color(0xFF60BB46) else Color(0xFFE31B23),
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = paymentProgressMessage,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            } else {
                                // Confirm simulation CTA buttons
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { currentStep = 0 },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Go Back")
                                    }

                                    Button(
                                        onClick = {
                                            if (paymentGateway == "esewa" && (esewaMobile.length < 10 || esewaMpin.length < 4)) {
                                                Toast.makeText(context, "Please enter correct eSewa credential logins!", Toast.LENGTH_SHORT).show()
                                            } else {
                                                coroutineScope.launch {
                                                    isProcessingPayment = true
                                                    paymentProgressMessage = "Connecting security portal..."
                                                    delay(850)
                                                    paymentProgressMessage = "Authorizing Rs. " + (if (paymentOption == "split") splitShare.toInt() else totalCost.toInt()) + " with portal..."
                                                    delay(950)
                                                    paymentProgressMessage = "Finalizing court timeslot at Lumbini Indoor..."
                                                    delay(700)
                                                    isProcessingPayment = false
                                                    currentStep = 2
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (paymentGateway == "esewa") Color(0xFF60BB46) else Color(0xFFE31B23)
                                        ),
                                        modifier = Modifier.weight(2f)
                                    ) {
                                        Text(
                                            text = "Pay Rs. " + (if (paymentOption == "split") splitShare.toInt() else totalCost.toInt()),
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        // --- STEP 2: PAYMENT SUCCESS RECEIPT ---
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Pulsing sports check circle
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF4CAF50).copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Success",
                                    tint = Color(0xFF4CAF50),
                                    modifier = Modifier.size(48.dp)
                                )
                            }

                            Text(
                                text = "Lumbini Match Reserved! 🙌",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1E5D2F),
                                textAlign = TextAlign.Center
                            )

                            // Receipt items
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val rowDetails = listOf(
                                        "Indoor Court" to "Lumbini Indoor Cricket",
                                        "Booking Date" to selectedDate,
                                        "Time Session" to selectedSlot,
                                        "Booking Duration" to "$selectedHours Hour" + (if (selectedHours > 1) "s" else ""),
                                        "Split Method" to (if (paymentOption == "split") "Split Share via " + paymentGateway.uppercase() else "Full Bill via " + paymentGateway.uppercase()),
                                        "Total Amount" to "Rs. ${totalCost.toInt()}",
                                        "Paid Amount" to ("Rs. " + (if (paymentOption == "split") splitShare.toInt() else totalCost.toInt()))
                                    )
                                    
                                    rowDetails.forEach { (label, value) ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(text = label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(text = value, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                }
                            }

                            // Info message on players sync
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Group, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Split request billing of Rs. ${splitShare.toInt()} has been pushed dynamically to the other $finalSplitCount selected playing buddies on WhatsApp / live squad sync!",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Button(
                                onClick = {
                                    onConfirmBooking(selectedDate, "$selectedSlot ($selectedHours hr)")
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text("Awesome! Let's Go To Pitch", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- ADD PLAYER FRIEND DIALOG ---
@Composable
fun AddPlayerDialog(
    onDismiss: () -> Unit,
    onAddPlayer: (String, Int, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var ageStr by remember { mutableStateOf("17") }
    var role by remember { mutableStateOf("All-Rounder") }
    var phone by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Available") }

    val roles = listOf("All-Rounder", "Batsman", "Bowler", "Wicketkeeper")
    val statuses = listOf("Available", "On the Way!", "Maybe", "Unavailable")
    val context = LocalContext.current

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
                .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Add Friend to Squad",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Friend's Full Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_friend_name_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = ageStr,
                        onValueChange = { ageStr = it },
                        label = { Text("Age") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_friend_age_input")
                    )

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone Contacts") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier
                            .weight(2f)
                            .testTag("add_friend_contact_input")
                    )
                }

                // Selecting playing role
                Column {
                    Text(
                        text = "Playing Hand / Role:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        roles.forEach { r ->
                            val isSelected = r == role
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                    .clickable { role = r }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = r,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Selecting friend status
                Column {
                    Text(
                        text = "Current Real-Time Availability:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        statuses.forEach { s ->
                            val isSelected = s == status
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                    .clickable { status = s }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = s,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = {
                        val age = ageStr.toIntOrNull() ?: 0
                        if (name.isBlank() || phone.isBlank() || age <= 0) {
                            Toast.makeText(context, "Please complete your friend's statistics file!", Toast.LENGTH_SHORT).show()
                        } else {
                            onAddPlayer(name, age, role, phone, status)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("add_friend_submit_button")
                ) {
                    Text("Add Friend Profile", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
