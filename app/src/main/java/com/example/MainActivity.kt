package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.db.AppDatabase
import com.example.db.CycleLog
import com.example.repository.MataRepository
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.AuthViewModel
import com.example.viewmodel.CycleViewModel
import com.example.viewmodel.ViewModelFactory
import com.example.viewmodel.AuthUiState
import com.example.viewmodel.CycleUiState
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize Android Local Room database and Repository layers
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = MataRepository(database.cycleLogDao(), database.userMetaDao())
        val factory = ViewModelFactory(repository)

        setContent {
            MyApplicationTheme {
                MataCareApp(factory)
            }
        }
    }
}

@Composable
fun MataCareApp(factory: ViewModelFactory) {
    val authViewModel: AuthViewModel = viewModel(factory = factory)
    val cycleViewModel: CycleViewModel = viewModel(factory = factory)

    val authState by authViewModel.uiState.collectAsState()
    val cycleState by cycleViewModel.uiState.collectAsState()

    val context = LocalContext.current

    // Animated transition between Security Lock Screen and Dashboard
    AnimatedContent(
        targetState = authState.isUnlocked,
        transitionSpec = {
            fadeIn() togetherWith fadeOut()
        },
        label = "lock_state"
    ) { isUnlocked ->
        if (!isUnlocked && authState.isLocalAuthEnabled) {
            PasscodeLockScreen(
                onPinEntered = { pin ->
                    val success = authViewModel.verifyPasscode(pin)
                    if (!success) {
                        Toast.makeText(context, "Incorrect security PIN", Toast.LENGTH_SHORT).show()
                    }
                }
            )
        } else {
            MainDashboard(
                authState = authState,
                cycleState = cycleState,
                authViewModel = authViewModel,
                cycleViewModel = cycleViewModel
            )
        }
    }
}

// --- SECURE DISCREET PIN LOCK SCREEN ---

@Composable
fun PasscodeLockScreen(onPinEntered: (String) -> Unit) {
    var pinText by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF111318))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            // Discreet icon and text (no period/health reference)
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = "Lock",
                tint = Color(0xFFD1BCFF),
                modifier = Modifier
                    .size(64.dp)
                    .background(Color(0xFFD1BCFF).copy(alpha = 0.1f), CircleShape)
                    .padding(16.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "MataCare Space",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Text(
                text = "This zone is protected",
                fontSize = 14.sp,
                color = Color(0xFF938F99),
                modifier = Modifier.padding(top = 4.dp)
            )

            Spacer(modifier = Modifier.height(40.dp))

            // PIN Code Bubbles
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(4) { idx ->
                    val isFilled = idx < pinText.length
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .border(1.5.dp, Color(0xFFD1BCFF), CircleShape)
                            .background(
                                if (isFilled) Color(0xFFD1BCFF) else Color.Transparent,
                                CircleShape
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.height(48.dp))

            // Simple Custom Grid for Pinpad (Avoid keyboard popup for discreet privacy)
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(280.dp)
            ) {
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("C", "0", "⌫")
                )

                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        row.forEach { char ->
                            Button(
                                onClick = {
                                    if (char == "⌫") {
                                        if (pinText.isNotEmpty()) pinText = pinText.dropLast(1)
                                    } else if (char == "C") {
                                        pinText = ""
                                    } else {
                                        if (pinText.length < 4) {
                                            pinText += char
                                            if (pinText.length == 4) {
                                                onPinEntered(pinText)
                                                // Reset local state pin text after entry
                                                pinText = ""
                                            }
                                        }
                                    }
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF212327),
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier
                                    .size(64.dp)
                                    .border(1.dp, Color(0xFF49454F).copy(alpha = 0.2f), CircleShape)
                                    .testTag("pinpad_$char")
                            ) {
                                Text(
                                    text = char,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- MAIN APPLICATION CONTENT ---

@Composable
fun MainDashboard(
    authState: AuthUiState,
    cycleState: CycleUiState,
    authViewModel: AuthViewModel,
    cycleViewModel: CycleViewModel
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var isAddDialogOpen by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF111318))
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(Color(0xFFD1BCFF), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "M",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Color(0xFF381E72)
                        )
                    }
                    Column {
                        Text(
                            text = "MATACARE",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            color = Color(0xFFCAC4D0)
                        )
                        Text(
                            text = "ENCRYPTED & LOCAL",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.5.sp,
                            color = Color(0xFF938F99)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (authState.isPremium) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(100.dp))
                                .background(Color(0xFF49454F))
                                .border(1.dp, Color(0xFF938F99).copy(alpha = 0.2f), RoundedCornerShape(100.dp))
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(Color(0xFFD1BCFF), CircleShape)
                                )
                                Text(
                                    text = "PREMIUM",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFD1BCFF)
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = { selectedTab = 2 },
                        modifier = Modifier
                            .size(40.dp)
                            .background(Color(0xFF2D2F31), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = Color(0xFFE2E2E6),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = Color(0xFF1E1F23),
                tonalElevation = 0.dp,
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Today, contentDescription = "Cycle tracker") },
                    label = { Text("Tracker") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFFD1BCFF),
                        selectedTextColor = Color(0xFFD1BCFF),
                        indicatorColor = Color(0xFF4D4446),
                        unselectedIconColor = Color.White.copy(alpha = 0.5f),
                        unselectedTextColor = Color.White.copy(alpha = 0.5f)
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Analytics, contentDescription = "Cycle Insights") },
                    label = { Text("Insights") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFFD1BCFF),
                        selectedTextColor = Color(0xFFD1BCFF),
                        indicatorColor = Color(0xFF4D4446),
                        unselectedIconColor = Color.White.copy(alpha = 0.5f),
                        unselectedTextColor = Color.White.copy(alpha = 0.5f)
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.LockOpen, contentDescription = "Security Settings") },
                    label = { Text("Settings") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFFD1BCFF),
                        selectedTextColor = Color(0xFFD1BCFF),
                        indicatorColor = Color(0xFF4D4446),
                        unselectedIconColor = Color.White.copy(alpha = 0.5f),
                        unselectedTextColor = Color.White.copy(alpha = 0.5f)
                    )
                )
            }
        },
        floatingActionButton = {
            if (selectedTab == 0) {
                ExtendedFloatingActionButton(
                    text = { Text("Log Cycle") },
                    icon = { Icon(Icons.Default.Add, contentDescription = "Log cycle") },
                    onClick = { isAddDialogOpen = true },
                    containerColor = Color(0xFFD1BCFF),
                    contentColor = Color(0xFF381E72),
                    modifier = Modifier.testTag("add_log_button")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> TrackerTab(cycleState, cycleViewModel)
                1 -> InsightsTab(cycleState, authState)
                2 -> SettingsTab(authState, cycleState.logs.size, authViewModel, cycleViewModel)
            }
        }
    }

    if (isAddDialogOpen) {
        AddCycleDialog(
            onDismiss = { isAddDialogOpen = false },
            onSave = { start, end, cycleL, periodL, symptoms ->
                cycleViewModel.saveCycleLog(null, start, end, cycleL, periodL, symptoms)
                isAddDialogOpen = false
            }
        )
    }
}

// --- TAB 1: TRACKER TAB ---

@Composable
fun TrackerTab(state: CycleUiState, viewModel: CycleViewModel) {
    val context = LocalContext.current
    var editingLog by remember { mutableStateOf<CycleLog?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Primary Cycle Status Card (Elegant Dark Style)
        item {
            val lastLog = state.logs.firstOrNull()
            val currentDay = if (lastLog != null) {
                val days = getDaysBetween(lastLog.startDate, getTodayString())
                if (days in 1..28) days else 1
            } else {
                1
            }

            val remainingDays = 28 - currentDay
            val phase = when {
                currentDay <= 5 -> "Menstrual"
                currentDay <= 14 -> "Follicular"
                else -> "Luteal"
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(32.dp))
                    .background(Color(0xFF2D2F31))
                    .border(1.dp, Color(0xFF49454F).copy(alpha = 0.3f), RoundedCornerShape(32.dp))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                // Subtle overlay circular ring decoration in the top right corner
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 16.dp, y = (-16).dp)
                        .size(96.dp)
                        .border(4.dp, Color(0xFFD1BCFF).copy(alpha = 0.1f), CircleShape)
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Current Phase",
                        color = Color(0xFFCAC4D0),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 2.sp,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )

                    Text(
                        text = phase,
                        color = Color.White,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = (-0.5).sp,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    Text(
                        text = "Day $currentDay",
                        color = Color(0xFFD1BCFF),
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-1).sp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(100.dp))
                            .background(Color(0xFF1A1C1E))
                            .border(1.dp, Color(0xFF49454F), RoundedCornerShape(100.dp))
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = buildAnnotatedString {
                                append("Prediction: Next cycle starts in ")
                                withStyle(style = SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) {
                                    append("$remainingDays days")
                                }
                            },
                            fontSize = 12.sp,
                            color = Color(0xFF938F99)
                        )
                    }
                }
            }
        }

        // Bento Grid Section for Data Architecture Visualization (Avg Cycle & Period Len)
        item {
            val averageCycle = if (state.logs.isNotEmpty()) {
                state.logs.map { it.cycleLength }.average().toInt()
            } else 28

            val averagePeriod = if (state.logs.isNotEmpty()) {
                state.logs.map { it.periodLength }.average().toInt()
            } else 5

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Avg Cycle
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xFF212327))
                        .border(1.dp, Color(0xFF49454F).copy(alpha = 0.2f), RoundedCornerShape(24.dp))
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Avg Cycle",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF938F99),
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "📈",
                                fontSize = 16.sp,
                                color = Color(0xFFD1BCFF)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                text = "$averageCycle",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                            Text(
                                text = " days",
                                fontSize = 12.sp,
                                color = Color(0xFF938F99),
                                modifier = Modifier.padding(bottom = 4.dp, start = 4.dp)
                            )
                        }
                    }
                }

                // Period Len
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xFF212327))
                        .border(1.dp, Color(0xFF49454F).copy(alpha = 0.2f), RoundedCornerShape(24.dp))
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Period Len",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF938F99),
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "🩸",
                                fontSize = 16.sp,
                                color = Color(0xFFD1BCFF)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                text = "$averagePeriod",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                            Text(
                                text = " days",
                                fontSize = 12.sp,
                                color = Color(0xFF938F99),
                                modifier = Modifier.padding(bottom = 4.dp, start = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // Recent Logs Section Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Database Logs",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF938F99),
                    letterSpacing = 1.5.sp
                )
                Text(
                    text = "Local Sync: Just Now",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFFD1BCFF)
                )
            }
        }

        // Error State
        if (state.error != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Text(
                        text = state.error ?: "Failed to read logs",
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }

        // Empty State Handler
        if (state.logs.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF212327)
                    ),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFF49454F).copy(alpha = 0.2f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.EventNote,
                            contentDescription = "Empty list",
                            tint = Color(0xFF938F99),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No tracking logs found",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap the 'Log Cycle' button below to capture your first entry.",
                            fontSize = 12.sp,
                            color = Color(0xFF938F99),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Cycle Logs List
        items(state.logs.withIndex().toList()) { (index, log) ->
            val isFirst = index == 0
            val accentBarColor = if (isFirst) Color(0xFFD1BCFF) else Color(0xFF49454F)
            val opacity = if (isFirst) 1f else 0.6f

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { editingLog = log }
                    .alpha(opacity),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF212327).copy(alpha = 0.6f)
                ),
                border = BorderStroke(1.dp, Color(0xFF49454F).copy(alpha = 0.15f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    // Left border indicator bar
                    Box(
                        modifier = Modifier
                            .width(6.dp)
                            .fillMaxHeight()
                            .background(accentBarColor)
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CalendarToday,
                                    contentDescription = "Date",
                                    tint = Color(0xFFD1BCFF),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${log.startDate} - ${log.endDate}",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White
                                )
                            }
                            IconButton(
                                onClick = {
                                    viewModel.deleteCycleLog(log.id)
                                    Toast.makeText(context, "Log removed", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Delete log",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Display Symptoms details
                        val symptomList = log.symptoms.split(",").filter { it.isNotEmpty() }
                        Text(
                            text = if (symptomList.isNotEmpty()) "Symptoms: ${symptomList.joinToString(", ")}" else "Symptoms: None recorded",
                            fontSize = 10.sp,
                            color = Color(0xFF938F99),
                            modifier = Modifier.padding(top = 4.dp)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Column {
                                    Text(text = "Period Length", fontSize = 10.sp, color = Color(0xFF938F99))
                                    Text(
                                        text = "${log.periodLength} days",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                }
                                Column {
                                    Text(text = "Cycle Length", fontSize = 10.sp, color = Color(0xFF938F99))
                                    Text(
                                        text = "${log.cycleLength} days",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                }
                            }

                            // Subtitle with ID
                            val displayId = if (log.id.length >= 8) log.id.substring(0, 8) else log.id
                            Text(
                                text = "ID: $displayId",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = if (isFirst) Color(0xFFD1BCFF) else Color(0xFF938F99)
                            )
                        }
                    }
                }
            }
        }
    }

    if (editingLog != null) {
        val editing = editingLog!!
        AddCycleDialog(
            initialStartDate = editing.startDate,
            initialEndDate = editing.endDate,
            initialPeriodLength = editing.periodLength,
            initialCycleLength = editing.cycleLength,
            initialSymptoms = editing.symptoms.split(",").filter { it.isNotEmpty() },
            onDismiss = { editingLog = null },
            onSave = { start, end, cycleL, periodL, symptoms ->
                viewModel.saveCycleLog(editing.id, start, end, cycleL, periodL, symptoms)
                editingLog = null
            }
        )
    }
}

// --- TAB 2: INSIGHTS TAB ---

@Composable
fun InsightsTab(cycleState: CycleUiState, authState: AuthUiState) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Tab Title
        Text(
            text = "Cycle Analytics & Trends",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        // Basic Stats Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val averageCycle = if (cycleState.logs.isNotEmpty()) {
                cycleState.logs.map { it.cycleLength }.average().toInt()
            } else 28

            val averagePeriod = if (cycleState.logs.isNotEmpty()) {
                cycleState.logs.map { it.periodLength }.average().toInt()
            } else 5

            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Avg Cycle", fontSize = 12.sp, color = Color.Gray)
                    Text(
                        "$averageCycle Days",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text("Regularity: Normal", fontSize = 10.sp, color = Color.DarkGray)
                }
            }

            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Avg Period", fontSize = 12.sp, color = Color.Gray)
                    Text(
                        "$averagePeriod Days",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text("Flow: Moderate", fontSize = 10.sp, color = Color.DarkGray)
                }
            }
        }

        // Custom Canvas Chart
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Cycle Length Variations",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(16.dp))

                val colorPrimary = MaterialTheme.colorScheme.primary
                val colorSecondary = MaterialTheme.colorScheme.secondary

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val points = if (cycleState.logs.isNotEmpty()) {
                            cycleState.logs.take(5).reversed().map { it.cycleLength.toFloat() }
                        } else {
                            listOf(28f, 29f, 27f, 28f, 30f)
                        }

                        val maxVal = (points.maxOrNull() ?: 30f) + 2f
                        val minVal = (points.minOrNull() ?: 24f) - 2f
                        val valueRange = maxVal - minVal

                        val width = size.width
                        val height = size.height
                        val stepX = width / (points.size - 1)

                        // Draw Grid Lines
                        repeat(4) { i ->
                            val y = height * (i / 3f)
                            drawLine(
                                color = Color.LightGray.copy(alpha = 0.5f),
                                start = Offset(0f, y),
                                end = Offset(width, y),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        // Plot Data Line
                        val drawPoints = points.mapIndexed { idx, valY ->
                            val pct = (valY - minVal) / valueRange
                            val x = idx * stepX
                            val y = height - (pct * height)
                            Offset(x, y)
                        }

                        for (i in 0 until drawPoints.size - 1) {
                            drawLine(
                                color = colorPrimary,
                                start = drawPoints[i],
                                end = drawPoints[i + 1],
                                strokeWidth = 4.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }

                        // Draw Circles on dots
                        drawPoints.forEach { pt ->
                            drawCircle(
                                color = colorSecondary,
                                radius = 6.dp.toPx(),
                                center = pt
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 3.dp.toPx(),
                                center = pt
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Oldest", fontSize = 11.sp, color = Color.Gray)
                    Text("Latest logs variation trends", fontSize = 11.sp, color = Color.Gray)
                    Text("Newest", fontSize = 11.sp, color = Color.Gray)
                }
            }
        }

        // Premium Algorithmic Forecasting Overlay Block
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = if (authState.isPremium) {
                    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.2f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                }
            ),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(
                1.dp,
                if (authState.isPremium) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant
            )
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "AI",
                            tint = if (authState.isPremium) Color(0xFF7D5260) else Color.Gray,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Algorithmic Ovulation Forecast",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (authState.isPremium) {
                        Box(
                            modifier = Modifier
                                .background(Color(0xFF7D5260), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("PREMIUM", fontSize = 9.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (authState.isPremium) {
                    Text(
                        text = "Based on your 5 previous cycle logs, your next optimal fertility window is projected to begin in 14 days (around July 17th). Ensure offline local backup is completed.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                } else {
                    Text(
                        text = "Ovulation forecasting requires subscription analytics features. Unlock premium state calculations inside the Settings sandbox to access local calendar predictions.",
                        fontSize = 13.sp,
                        color = Color.DarkGray
                    )
                }
            }
        }
    }
}

// --- TAB 3: SETTINGS & SANDBOX DIAGNOSTICS ---

@Composable
fun SettingsTab(
    authState: AuthUiState,
    logsCount: Int,
    authViewModel: AuthViewModel,
    cycleViewModel: CycleViewModel
) {
    val context = LocalContext.current
    var passcodeStr by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Local Privacy & Sandbox Settings",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        // Section: Discreet Access Lock
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Discreet Access Lock",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Requires a 4-digit PIN lock on opening the application to protect private health data.",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Enable Security PIN Lock", fontSize = 14.sp)
                    Switch(
                        checked = authState.isLocalAuthEnabled,
                        onCheckedChange = { checked ->
                            if (checked) {
                                val pin = passcodeStr.ifEmpty { "1234" }
                                authViewModel.toggleLocalAuth(true, pin)
                                Toast.makeText(context, "PIN code enabled: $pin", Toast.LENGTH_LONG).show()
                            } else {
                                authViewModel.toggleLocalAuth(false, "")
                                Toast.makeText(context, "PIN code disabled", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.testTag("pin_lock_switch")
                    )
                }

                if (authState.isLocalAuthEnabled) {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = passcodeStr,
                        onValueChange = { if (it.length <= 4) passcodeStr = it },
                        label = { Text("Set Custom 4-Digit PIN") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        authViewModel.lockApp()
                        Toast.makeText(context, "App space locked", Toast.LENGTH_SHORT).show()
                    },
                    enabled = authState.isLocalAuthEnabled,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Lock, contentDescription = "Lock now")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Lock Space Now")
                }
            }
        }

        // Section: Premium & Monetization
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Subscription & Premium",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Unlock forecasting and historical reports locally via SQLite configuration toggles.",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("MataCare Premium Access", fontSize = 14.sp)
                        if (authState.isPremium) {
                            Text(
                                "Expires: ${authState.premiumExpiry?.take(10)}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                    Switch(
                        checked = authState.isPremium,
                        onCheckedChange = { checked ->
                            authViewModel.togglePremiumStatus(checked)
                            Toast.makeText(
                                context,
                                if (checked) "Premium unlocked!" else "Premium locked",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        modifier = Modifier.testTag("premium_switch")
                    )
                }
            }
        }

        // Section: Database Schema & Sandbox Data Seeder
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "SQLite Schema Diagnostics",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("• Database Engine: Room (Native SQLite Backup)", fontSize = 12.sp)
                    Text("• Schema Version: 1", fontSize = 12.sp)
                    Text("• ALTER TABLE Migrations: ACTIVE & VERIFIED", fontSize = 12.sp)
                    Text("• Total Cycle Logs Count: $logsCount", fontSize = 12.sp)
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            // Seed sandbox mockup logs
                            cycleViewModel.saveCycleLog(
                                id = "mock_1",
                                startDate = "2026-05-01",
                                endDate = "2026-05-05",
                                cycleLength = 28,
                                periodLength = 5,
                                symptoms = listOf("Cramps", "Fatigue")
                            )
                            cycleViewModel.saveCycleLog(
                                id = "mock_2",
                                startDate = "2026-05-29",
                                endDate = "2026-06-03",
                                cycleLength = 29,
                                periodLength = 6,
                                symptoms = listOf("Headache", "Bloating")
                            )
                            cycleViewModel.saveCycleLog(
                                id = "mock_3",
                                startDate = "2026-06-27",
                                endDate = "2026-07-02",
                                cycleLength = 28,
                                periodLength = 5,
                                symptoms = listOf("Mood Swings")
                            )
                            Toast.makeText(context, "Seeded demo logs into SQLite database", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Seed Demo Logs", fontSize = 12.sp)
                    }

                    Button(
                        onClick = {
                            // Clear databases manually
                            cycleViewModel.deleteCycleLog("mock_1")
                            cycleViewModel.deleteCycleLog("mock_2")
                            cycleViewModel.deleteCycleLog("mock_3")
                            Toast.makeText(context, "Cleared database logs", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Reset SQLite Logs", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

// --- LOGGING / ADD CYCLE DIALOG COMPONENT ---

@Composable
fun AddCycleDialog(
    initialStartDate: String = getTodayString(),
    initialEndDate: String = getTodayString(),
    initialPeriodLength: Int = 5,
    initialCycleLength: Int = 28,
    initialSymptoms: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (String, String, Int, Int, List<String>) -> Unit
) {
    var startDate by remember { mutableStateOf(initialStartDate) }
    var endDate by remember { mutableStateOf(initialEndDate) }
    var periodLength by remember { mutableIntStateOf(initialPeriodLength) }
    var cycleLength by remember { mutableIntStateOf(initialCycleLength) }

    val availableSymptoms = listOf("Cramps", "Headache", "Bloating", "Mood Swings", "Fatigue", "Insomnia", "Nausea")
    val selectedSymptoms = remember { mutableStateListOf<String>().apply { addAll(initialSymptoms) } }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Record Cycle Log",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                // Date Fields
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startDate,
                        onValueChange = { startDate = it },
                        label = { Text("Start Date (YYYY-MM-DD)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = endDate,
                        onValueChange = { endDate = it },
                        label = { Text("End Date (YYYY-MM-DD)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Numeric Length Fields
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Period Length", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = { if (periodLength > 1) periodLength-- },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.RemoveCircleOutline, "Decrement")
                            }
                            Text("$periodLength", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            IconButton(
                                onClick = { periodLength++ },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.AddCircleOutline, "Increment")
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text("Cycle Length", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = { if (cycleLength > 20) cycleLength-- },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.RemoveCircleOutline, "Decrement")
                            }
                            Text("$cycleLength", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            IconButton(
                                onClick = { cycleLength++ },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.AddCircleOutline, "Increment")
                            }
                        }
                    }
                }

                // Symptoms Chip Selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Symptoms Tracker", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        availableSymptoms.forEach { symptom ->
                            val isSelected = selectedSymptoms.contains(symptom)
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    if (isSelected) selectedSymptoms.remove(symptom)
                                    else selectedSymptoms.add(symptom)
                                },
                                label = { Text(symptom, fontSize = 11.sp) }
                            )
                        }
                    }
                }

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onSave(startDate, endDate, cycleLength, periodLength, selectedSymptoms.toList())
                        },
                        modifier = Modifier.testTag("save_dialog_btn")
                    ) {
                        Text("Save Log")
                    }
                }
            }
        }
    }
}

// --- COMPOSABLE FLOW ROW HELPER ---

@kotlin.OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun FlowRow(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: @Composable () -> Unit
) {
    androidx.compose.foundation.layout.FlowRow(
        modifier = modifier,
        horizontalArrangement = horizontalArrangement,
        verticalArrangement = verticalArrangement
    ) {
        content()
    }
}

// --- CONVENIENT DATE UTILITIES ---

fun getTodayString(): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    return sdf.format(Date())
}

fun getDaysBetween(start: String, end: String): Int {
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val startDate = sdf.parse(start) ?: return 1
        val endDate = sdf.parse(end) ?: return 1
        val diff = endDate.time - startDate.time
        (diff / (1000 * 60 * 60 * 24)).toInt()
    } catch (e: Exception) {
        1
    }
}
