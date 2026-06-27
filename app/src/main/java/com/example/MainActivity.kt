package com.example

import android.os.Bundle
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.animation.core.spring
import androidx.compose.ui.draw.shadow
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.*
import com.example.ui.MatchViewModel
import com.example.ui.MatchViewModelFactory
import com.example.ui.theme.MyApplicationTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                val context = LocalContext.current
                val database = remember { MatchDatabase.getDatabase(context) }
                val repository = remember { MatchRepository(database.matchDao()) }
                val factory = remember { MatchViewModelFactory(repository) }
                val viewModel: MatchViewModel = viewModel(factory = factory)

                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("main_scaffold")
                ) { innerPadding ->
                    CricketScoreApp(
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun CricketScoreApp(
    viewModel: MatchViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsState()
    val matchHistory by viewModel.matchHistory.collectAsState()

    Crossfade(
        targetState = state.screen,
        animationSpec = spring(),
        modifier = modifier.fillMaxSize(),
        label = "ScreenTransition"
    ) { screen ->
        when (screen) {
            MatchScreen.HOME -> HomeScreen(
                matchHistory = matchHistory,
                onStartNewMatch = { viewModel.showSetup() },
                onDeleteMatch = { viewModel.deleteMatch(it) },
                onClearAll = { viewModel.clearAllHistory() }
            )
            MatchScreen.SETUP -> SetupScreen(
                onStartMatch = { t1, t2, overs -> viewModel.startMatch(t1, t2, overs) },
                onBack = { viewModel.showHome() }
            )
            MatchScreen.SCORING -> ScoringScreen(
                state = state,
                viewModel = viewModel,
                onBack = { viewModel.showHome() }
            )
            MatchScreen.SUMMARY -> SummaryScreen(
                state = state,
                onDone = { viewModel.resetMatch() }
            )
        }
    }
}

// ==========================================
// 1. HOME SCREEN
// ==========================================
@Composable
fun EditorialAppBar() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(Color(0xFF4F46E5), shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = "CricDash",
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp,
                color = Color(0xFF0F172A)
            )
        }
        
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(Color.White, shape = CircleShape)
                    .border(1.dp, Color(0xFFE2E8F0), shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = Color(0xFF64748B),
                    modifier = Modifier.size(20.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(Color(0xFFE0E7FF), shape = CircleShape)
                    .border(2.dp, Color.White, shape = CircleShape)
            )
        }
    }
}

@Composable
fun HomeScreen(
    matchHistory: List<MatchEntity>,
    onStartNewMatch: () -> Unit,
    onDeleteMatch: (MatchEntity) -> Unit,
    onClearAll: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 100.dp)
        ) {
            // App Header with Editorial AppBar
            item {
                Spacer(modifier = Modifier.height(16.dp))
                EditorialAppBar()
                Spacer(modifier = Modifier.height(12.dp))
                HomeHeaderCard()
                Spacer(modifier = Modifier.height(24.dp))
            }

            // Quick Actions or History Title
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Match History",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    if (matchHistory.isNotEmpty()) {
                        TextButton(
                            onClick = onClearAll,
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier.testTag("clear_all_button")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear All")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (matchHistory.isEmpty()) {
                item {
                    EmptyHistoryPlaceholder()
                }
            } else {
                items(matchHistory, key = { it.id }) { match ->
                    HistoryCard(
                        match = match,
                        onDelete = { onDeleteMatch(match) }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }

        // Floating Action Button to start a match
        ExtendedFloatingActionButton(
            onClick = onStartNewMatch,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp)
                .testTag("start_match_fab"),
            icon = { Icon(Icons.Default.PlayArrow, contentDescription = null) },
            text = { Text("New Match", fontWeight = FontWeight.Bold) }
        )
    }
}

@Composable
fun HomeHeaderCard() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_header_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Editorial Tag
                Box(
                    modifier = Modifier
                        .background(Color(0xFFFEF3C7), shape = RoundedCornerShape(100.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "EDITION 2026 • DIGITAL PRESS",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF92400E),
                        letterSpacing = 1.5.sp
                    )
                }
                
                // Live status mimic
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(Color(0xFFEF4444), shape = CircleShape)
                    )
                    Text(
                        text = "OFFLINE SCAFFOLD",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF64748B),
                        letterSpacing = 1.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Precision Match Scorer",
                fontSize = 26.sp,
                fontWeight = FontWeight.Black,
                color = Color(0xFF0F172A),
                letterSpacing = (-0.5).sp
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "A clean, print-grade scorer for local club leagues, neighborhood tournaments, and training sessions.",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF64748B),
                lineHeight = 20.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            HorizontalDivider(color = Color(0xFFF1F5F9))

            Spacer(modifier = Modifier.height(12.dp))

            // Mini scoreboard stats bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "SCORING SYSTEM",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF94A3B8),
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = "BALL-BY-BALL",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF4F46E5)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "PERSISTENCE",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF94A3B8),
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = "ROOM DATABASE",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "LAYOUT STYLE",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF94A3B8),
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = "EDITORIAL M3",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF16A34A)
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyHistoryPlaceholder() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .background(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.List,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "No Saved Matches",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Tapping 'New Match' will let you customize over count and team names to start recording live wickets, runs, and batsman statistics instantly.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        )
    }
}

@Composable
fun HistoryCard(
    match: MatchEntity,
    onDelete: () -> Unit
) {
    val dateString = remember(match.timestamp) {
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        sdf.format(Date(match.timestamp))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("match_history_card_${match.id}"),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Editorial Tag for History Match
                Box(
                    modifier = Modifier
                        .background(Color(0xFFE0E7FF), shape = RoundedCornerShape(100.dp))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "MATCH SCORECARD",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF3730A3),
                        letterSpacing = 1.sp
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = dateString,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF64748B)
                    )
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete match",
                            tint = Color(0xFFEF4444),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))

            // Scoreboard view
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Team 1 Details
                Column(modifier = Modifier.weight(1.2f)) {
                    Text(
                        text = match.team1Name.uppercase(),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF0F172A),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${match.team1Runs}",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF4F46E5)
                        )
                        Text(
                            text = "/${match.team1Wickets}",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF64748B),
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                    Text(
                        text = "(${match.team1Balls / 6}.${match.team1Balls % 6} OV)",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF94A3B8),
                        letterSpacing = 0.5.sp
                    )
                }

                // Divider VS
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(0.6f)
                ) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xFFF1F5F9), shape = CircleShape)
                            .size(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "VS",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF94A3B8)
                        )
                    }
                }

                // Team 2 Details
                Column(
                    modifier = Modifier.weight(1.2f),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = match.team2Name.uppercase(),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF0F172A),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${match.team2Runs}",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = "/${match.team2Wickets}",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF64748B),
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                    Text(
                        text = "(${match.team2Balls / 6}.${match.team2Balls % 6} OV)",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF94A3B8),
                        letterSpacing = 0.5.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = Color(0xFFF1F5F9))
            Spacer(modifier = Modifier.height(12.dp))

            // Match Result Badge
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFFEF3C7), shape = RoundedCornerShape(12.dp))
                    .padding(vertical = 8.dp, horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = Color(0xFFD97706),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = match.resultText.uppercase(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF92400E),
                        textAlign = TextAlign.Center,
                        letterSpacing = 0.3.sp
                    )
                }
            }
        }
    }
}

// ==========================================
// 2. SETUP SCREEN
// ==========================================
@Composable
fun SetupScreen(
    onStartMatch: (String, String, Int) -> Unit,
    onBack: () -> Unit
) {
    var team1Name by remember { mutableStateOf("India") }
    var team2Name by remember { mutableStateOf("Australia") }
    var oversCount by remember { mutableStateOf(5) }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF3F4F9)) // EditorialBg
            .verticalScroll(scrollState)
            .padding(20.dp)
    ) {
        // Back Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .background(Color.White, shape = CircleShape)
                    .border(1.dp, Color(0xFFE2E8F0), shape = CircleShape)
                    .size(40.dp)
                    .testTag("setup_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Go back",
                    tint = Color(0xFF0F172A)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = "MATCH CONFIGURATION",
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
                color = Color(0xFF0F172A),
                letterSpacing = 1.sp
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Team 1 Card Configuration
        Text(
            text = "TEAM DETAILS",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF4F46E5),
            letterSpacing = 1.2.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                OutlinedTextField(
                    value = team1Name,
                    onValueChange = { team1Name = it },
                    label = { Text("BATTING TEAM") },
                    placeholder = { Text("e.g. India") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = Color(0xFF4F46E5)) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF4F46E5),
                        focusedLabelColor = Color(0xFF4F46E5),
                        unfocusedBorderColor = Color(0xFFE2E8F0)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("team1_input_field")
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = team2Name,
                    onValueChange = { team2Name = it },
                    label = { Text("BOWLING TEAM") },
                    placeholder = { Text("e.g. Australia") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = Color(0xFF0F172A)) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF4F46E5),
                        focusedLabelColor = Color(0xFF4F46E5),
                        unfocusedBorderColor = Color(0xFFE2E8F0)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("team2_input_field")
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Overs Selector
        Text(
            text = "MATCH DURATION",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF4F46E5),
            letterSpacing = 1.2.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "OVERS LIMIT",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF64748B),
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = "$oversCount",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF4F46E5)
                    )
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Slider(
                    value = oversCount.toFloat(),
                    onValueChange = { oversCount = it.toInt() },
                    valueRange = 1f..50f,
                    steps = 49,
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFF4F46E5),
                        activeTrackColor = Color(0xFF4F46E5),
                        inactiveTrackColor = Color(0xFFE2E8F0)
                    ),
                    modifier = Modifier.testTag("overs_slider")
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(2, 5, 10, 20).forEach { ov ->
                        val isSelected = oversCount == ov
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(100.dp))
                                .background(if (isSelected) Color(0xFF4F46E5) else Color.White)
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) Color(0xFF4F46E5) else Color(0xFFE2E8F0),
                                    shape = RoundedCornerShape(100.dp)
                                )
                                .clickable { oversCount = ov }
                                .testTag("chip_overs_$ov"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$ov Overs",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else Color(0xFF0F172A)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(40.dp))

        // Start Match Action
        Button(
            onClick = { onStartMatch(team1Name, team2Name, oversCount) },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .shadow(4.dp, shape = RoundedCornerShape(16.dp))
                .testTag("start_match_button"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF4F46E5),
                contentColor = Color.White
            )
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Start Live Scoring",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ==========================================
// 3. SCORING SCREEN
// ==========================================
@Composable
fun ScoringScreen(
    state: LiveMatchState,
    viewModel: MatchViewModel,
    onBack: () -> Unit
) {
    val inningsNum = state.currentInningsNum
    val innings = if (inningsNum == 1) state.innings1 else state.innings2

    var isEditPlayerOpen by remember { mutableStateOf(false) }
    var editPlayerTarget by remember { mutableStateOf("") } // "striker", "non_striker", "bowler"
    var tempEditName by remember { mutableStateOf("") }

    if (innings == null) return

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF3F4F9)) // EditorialBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // Header Info & Inning title
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .background(Color.White, shape = CircleShape)
                            .border(1.dp, Color(0xFFE2E8F0), shape = CircleShape)
                            .size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Exit to home",
                            tint = Color(0xFF0F172A),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "INNINGS $inningsNum",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF0F172A),
                        letterSpacing = 1.sp
                    )
                }

                // Overs visual info
                Box(
                    modifier = Modifier
                        .background(Color(0xFFE0E7FF), shape = RoundedCornerShape(100.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "LIMIT: ${state.totalOvers} OVERS",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF3730A3),
                        letterSpacing = 1.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // MAIN SCOREBOARD CARD
            ScoreBoardCard(innings = innings, state = state)

            Spacer(modifier = Modifier.height(16.dp))

            // BATSMEN & BOWLER STATS (White card, fine border, rounded 24dp)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Batsmen Headers
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "BATTING",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF4F46E5),
                            letterSpacing = 1.2.sp
                        )
                        Row {
                            Text(text = "R", modifier = Modifier.width(36.dp), textAlign = TextAlign.End, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                            Text(text = "B", modifier = Modifier.width(36.dp), textAlign = TextAlign.End, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                            Text(text = "4s", modifier = Modifier.width(32.dp), textAlign = TextAlign.End, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                            Text(text = "6s", modifier = Modifier.width(32.dp), textAlign = TextAlign.End, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                            Text(text = "SR", modifier = Modifier.width(48.dp), textAlign = TextAlign.End, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Striker Row
                    BatsmanRow(
                        batsman = innings.striker,
                        isActive = true,
                        onEditName = {
                            editPlayerTarget = "striker"
                            tempEditName = innings.striker.name
                            isEditPlayerOpen = true
                        }
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Non-Striker Row
                    BatsmanRow(
                        batsman = innings.nonStriker,
                        isActive = false,
                        onEditName = {
                            editPlayerTarget = "non_striker"
                            tempEditName = innings.nonStriker.name
                            isEditPlayerOpen = true
                        }
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = Color(0xFFF1F5F9))
                    Spacer(modifier = Modifier.height(12.dp))

                    // Bowler Row Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "BOWLING",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A),
                            letterSpacing = 1.2.sp
                        )
                        Row {
                            Text(text = "O", modifier = Modifier.width(36.dp), textAlign = TextAlign.End, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                            Text(text = "R", modifier = Modifier.width(36.dp), textAlign = TextAlign.End, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                            Text(text = "W", modifier = Modifier.width(36.dp), textAlign = TextAlign.End, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                            Text(text = "EC", modifier = Modifier.width(48.dp), textAlign = TextAlign.End, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Bowler Stats
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    editPlayerTarget = "bowler"
                                    tempEditName = innings.bowler.name
                                    isEditPlayerOpen = true
                                }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                tint = Color(0xFF0F172A),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = innings.bowler.name.uppercase(),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF0F172A),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row {
                            Text(text = innings.bowler.oversString, modifier = Modifier.width(36.dp), textAlign = TextAlign.End, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color(0xFF0F172A))
                            Text(text = innings.bowler.runsConceded.toString(), modifier = Modifier.width(36.dp), textAlign = TextAlign.End, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color(0xFF0F172A))
                            Text(text = innings.bowler.wickets.toString(), modifier = Modifier.width(36.dp), textAlign = TextAlign.End, fontSize = 14.sp, fontWeight = FontWeight.Black, color = Color(0xFFEF4444))
                            Text(text = String.format(Locale.getDefault(), "%.1f", innings.bowler.economy), modifier = Modifier.width(48.dp), textAlign = TextAlign.End, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color(0xFF0F172A))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // BALL HISTORY OF CURRENT OVER (White card, fine border, rounded 16dp)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "THIS OVER:",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF64748B),
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(end = 12.dp)
                    )

                    if (innings.overHistory.isEmpty()) {
                        Text(
                            text = "Waiting for first delivery...",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF94A3B8)
                        )
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            innings.overHistory.forEach { ball ->
                                OverBallBadge(ball = ball)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // BALL CONTROLS GRID
            Text(
                text = "RECORD OUTCOME",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF64748B),
                letterSpacing = 1.2.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // Large Controls Panel
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Row 1: Boundary & Main runs
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ScoringButton(text = "0", color = Color(0xFFF1F5F9), textColor = Color(0xFF0F172A), modifier = Modifier.weight(1f)) { viewModel.recordRuns(0) }
                        ScoringButton(text = "1", color = Color(0xFFF1F5F9), textColor = Color(0xFF0F172A), modifier = Modifier.weight(1f)) { viewModel.recordRuns(1) }
                        ScoringButton(text = "2", color = Color(0xFFF1F5F9), textColor = Color(0xFF0F172A), modifier = Modifier.weight(1f)) { viewModel.recordRuns(2) }
                        ScoringButton(text = "3", color = Color(0xFFF1F5F9), textColor = Color(0xFF0F172A), modifier = Modifier.weight(1f)) { viewModel.recordRuns(3) }
                    }

                    // Row 2: Fours & Sixes & Bye
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ScoringButton(text = "4", color = Color(0xFF4F46E5), textColor = Color.White, modifier = Modifier.weight(1f)) { viewModel.recordRuns(4) }
                        ScoringButton(text = "6", color = Color(0xFF0F172A), textColor = Color.White, modifier = Modifier.weight(1f)) { viewModel.recordRuns(6) }
                        ScoringButton(text = "WICKET", color = Color(0xFFEF4444), textColor = Color.White, modifier = Modifier.weight(1.5f)) { viewModel.recordWicket() }
                    }

                    // Row 3: Extras (Wide, No-Ball, Byes)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ScoringButton(text = "WIDE", color = Color(0xFFF59E0B), textColor = Color.White, modifier = Modifier.weight(1f)) { viewModel.recordWide() }
                        ScoringButton(text = "NO-BALL", color = Color(0xFFD97706), textColor = Color.White, modifier = Modifier.weight(1f)) { viewModel.recordNoBall(0) }
                        ScoringButton(text = "BYE / LB", color = Color(0xFFE2E8F0), textColor = Color(0xFF0F172A), modifier = Modifier.weight(1f)) { viewModel.recordBye(1) }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // UNDO & RESET BOTTOM ROW
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { viewModel.resetMatch() },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFEF4444))
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "ABANDON",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Bowler Change trigger
                    Button(
                        onClick = {
                            editPlayerTarget = "bowler_swap"
                            tempEditName = ""
                            isEditPlayerOpen = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        shape = RoundedCornerShape(100.dp),
                        modifier = Modifier.height(38.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = Color(0xFF0F172A), modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("NEW BOWLER", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                    }

                    Button(
                        onClick = { viewModel.undoLastBall() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        shape = RoundedCornerShape(100.dp),
                        modifier = Modifier
                            .height(38.dp)
                            .testTag("undo_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color(0xFF4F46E5), modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("UNDO", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4F46E5))
                    }
                }
            }
        }

        // EDIT PLAYER NAME DIALOG
        if (isEditPlayerOpen) {
            Dialog(onDismissRequest = { isEditPlayerOpen = false }) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val title = when (editPlayerTarget) {
                            "striker" -> "EDIT STRIKER NAME"
                            "non_striker" -> "EDIT NON-STRIKER NAME"
                            "bowler" -> "EDIT BOWLER NAME"
                            "bowler_swap" -> "CHOOSE NEW BOWLER"
                            else -> "EDIT PLAYER NAME"
                        }

                        Text(
                            text = title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF0F172A),
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedTextField(
                            value = tempEditName,
                            onValueChange = { tempEditName = it },
                            placeholder = { Text(if (editPlayerTarget.contains("bowler")) "Enter bowler name" else "Enter batsman name") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF4F46E5),
                                focusedLabelColor = Color(0xFF4F46E5),
                                unfocusedBorderColor = Color(0xFFE2E8F0)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_player_dialog_input")
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { isEditPlayerOpen = false }) {
                                Text(
                                    text = "CANCEL",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF64748B)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    if (tempEditName.isNotBlank()) {
                                        when (editPlayerTarget) {
                                            "striker" -> viewModel.updateStrikerName(tempEditName)
                                            "non_striker" -> viewModel.updateNonStrikerName(tempEditName)
                                            "bowler" -> viewModel.updateBowlerName(tempEditName)
                                            "bowler_swap" -> viewModel.changeBowler(tempEditName)
                                        }
                                    }
                                    isEditPlayerOpen = false
                                },
                                shape = RoundedCornerShape(100.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5))
                            ) {
                                Text(
                                    text = "SAVE CHANGES",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ScoreBoardCard(innings: InningsState, state: LiveMatchState) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("live_score_card"),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            // Team Name and score
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = innings.battingTeam.uppercase(),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF0F172A),
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "VS ${innings.bowlingTeam.uppercase()}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF64748B),
                        letterSpacing = 1.sp
                    )
                }

                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "${innings.runs}",
                        fontSize = 42.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF4F46E5)
                    )
                    Text(
                        text = " / ${innings.wickets}",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF64748B),
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = Color(0xFFF1F5F9))
            Spacer(modifier = Modifier.height(16.dp))

            // Overs, RR, Chase Targets row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "OVERS",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF94A3B8),
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "${innings.oversString} / ${state.totalOvers}.0",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF0F172A)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "RUN RATE",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF94A3B8),
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = String.format(Locale.getDefault(), "%.2f", innings.runRate),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF0F172A)
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "EXTRAS",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF94A3B8),
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "${innings.extras}",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF0F172A)
                    )
                }
            }

            // TARGET / CHASE VISUAL
            if (state.currentInningsNum == 2 && state.target != null) {
                val neededRuns = state.target - innings.runs
                val remainingBalls = (state.totalOvers * 6) - innings.balls
                val reqRr = if (remainingBalls > 0) (neededRuns.toDouble() / remainingBalls * 6) else 0.0

                Spacer(modifier = Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFE0E7FF)) // Soft Indigo badge
                        .padding(12.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (neededRuns > 0 && remainingBalls >= 0) {
                                "NEED $neededRuns RUNS FROM $remainingBalls BALLS (REQUIRED RR: ${String.format(Locale.getDefault(), "%.2f", reqRr)})"
                            } else if (neededRuns <= 0) {
                                "TARGET MET! INNINGS COMPLETE."
                            } else {
                                "INNINGS COMPLETE!"
                            }.uppercase(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF3730A3),
                            textAlign = TextAlign.Center,
                            letterSpacing = 0.5.sp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BatsmanRow(
    batsman: PlayerState,
    isActive: Boolean,
    onEditName: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .clickable { onEditName() }
        ) {
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = null,
                tint = if (isActive) Color(0xFF4F46E5) else Color(0xFF94A3B8),
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = (batsman.name + (if (isActive) " *" else "")).uppercase(),
                fontSize = 14.sp,
                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Bold,
                color = if (isActive) Color(0xFF4F46E5) else Color(0xFF0F172A),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row {
            Text(text = batsman.runs.toString(), modifier = Modifier.width(36.dp), textAlign = TextAlign.End, fontSize = 14.sp, fontWeight = if (isActive) FontWeight.Black else FontWeight.Bold, color = if (isActive) Color(0xFF4F46E5) else Color(0xFF0F172A))
            Text(text = batsman.balls.toString(), modifier = Modifier.width(36.dp), textAlign = TextAlign.End, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color(0xFF64748B))
            Text(text = batsman.fours.toString(), modifier = Modifier.width(32.dp), textAlign = TextAlign.End, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color(0xFF64748B))
            Text(text = batsman.sixes.toString(), modifier = Modifier.width(32.dp), textAlign = TextAlign.End, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color(0xFF64748B))
            Text(text = String.format(Locale.getDefault(), "%.1f", batsman.strikeRate), modifier = Modifier.width(48.dp), textAlign = TextAlign.End, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color(0xFF64748B))
        }
    }
}

@Composable
fun OverBallBadge(ball: String) {
    val bgColor = when {
        ball == "W" -> Color(0xFFEF4444)
        ball == "4" -> Color(0xFF4F46E5)
        ball == "6" -> Color(0xFF0F172A)
        ball.contains("Wd") || ball.contains("Nb") -> Color(0xFFF59E0B)
        ball == "0" -> Color(0xFFF1F5F9)
        else -> Color.White
    }

    val textColor = when {
        ball == "W" || ball == "4" || ball == "6" || ball.contains("Wd") || ball.contains("Nb") -> Color.White
        else -> Color(0xFF0F172A)
    }

    val borderStroke = if (ball != "W" && ball != "4" && ball != "6" && !ball.contains("Wd") && !ball.contains("Nb") && ball != "0") {
        BorderStroke(1.dp, Color(0xFFE2E8F0))
    } else {
        null
    }

    Box(
        modifier = Modifier
            .size(32.dp)
            .background(bgColor, shape = CircleShape)
            .then(if (borderStroke != null) Modifier.border(borderStroke, shape = CircleShape) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = ball,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            color = textColor
        )
    }
}

@Composable
fun ScoringButton(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    textColor: Color = Color(0xFF0F172A),
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(16.dp))
            .background(color)
            .clickable { onClick() }
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 15.sp,
            fontWeight = FontWeight.Black,
            color = textColor,
            textAlign = TextAlign.Center,
            letterSpacing = 0.5.sp
        )
    }
}

// ==========================================
// 4. SUMMARY SCREEN
// ==========================================
@Composable
fun SummaryScreen(
    state: LiveMatchState,
    onDone: () -> Unit
) {
    val i1 = state.innings1
    val i2 = state.innings2

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF3F4F9)) // EditorialBg
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(32.dp))

        // Trophy graphic or visual reward
        Box(
            modifier = Modifier
                .size(96.dp)
                .background(Color.White, shape = CircleShape)
                .border(1.dp, Color(0xFFE2E8F0), shape = CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                tint = Color(0xFFD97706),
                modifier = Modifier.size(48.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "MATCH COMPLETED",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF4F46E5),
            letterSpacing = 1.5.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = state.resultText.uppercase(),
            fontSize = 22.sp,
            fontWeight = FontWeight.Black,
            color = Color(0xFF0F172A),
            textAlign = TextAlign.Center,
            letterSpacing = 0.5.sp,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Summary Scorecards Card (White, rounded 24dp, fine border)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "FINAL SCORECARD",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF64748B),
                    letterSpacing = 1.2.sp,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                if (i1 != null) {
                    InningsSummaryRow(innings = i1, title = "1ST INNINGS")
                }

                if (i2 != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = Color(0xFFF1F5F9))
                    Spacer(modifier = Modifier.height(16.dp))
                    InningsSummaryRow(innings = i2, title = "2ND INNINGS")
                }
            }
        }

        Spacer(modifier = Modifier.height(40.dp))

        // Done Action
        Button(
            onClick = onDone,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .shadow(4.dp, shape = RoundedCornerShape(16.dp))
                .testTag("summary_done_button"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF4F46E5),
                contentColor = Color.White
            )
        ) {
            Icon(Icons.Default.Home, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Go to Dashboard",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun InningsSummaryRow(innings: InningsState, title: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = innings.battingTeam.uppercase(),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF0F172A),
                    letterSpacing = 0.5.sp
                )
                Text(
                    text = title,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF94A3B8),
                    letterSpacing = 0.5.sp
                )
            }

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "${innings.runs}",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF4F46E5)
                )
                Text(
                    text = "/${innings.wickets}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF64748B),
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "OVERS: ${innings.oversString}  |  EXTRAS: ${innings.extras}",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF64748B),
            letterSpacing = 0.3.sp
        )
    }
}
