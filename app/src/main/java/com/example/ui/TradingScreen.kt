package com.example.ui

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.database.entities.Bet
import com.example.data.database.entities.GameRound
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.Date

// Color Palette for Frosted Glass Theme
val MidnightBg = Color(0xFF0F0F12)
val CardBg = Color(0x13FFFFFF) // Translucent glass background
val FieldBg = Color(0x1AFFFFFF) // Slightly higher opacity glass container
val EmeraldGreen = Color(0xFF10B981) // High-fidelity emerald
val RoyalPurple = Color(0xFF8B5CF6) // Elegant violet
val VividRed = Color(0xFFEF4444) // Vibrant rose-red
val AmberWarning = Color(0xFFF59E0B) // Tailwind amber
val TextPrimary = Color(0xFFF8FAFC) // Crisp white
val TextSecondary = Color(0xFF94A3B8) // Slate secondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TradingScreen(
    viewModel: TradingViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Local states for custom betting dialog cockpit
    var showBetCockpit by remember { mutableStateOf(false) }
    var selectedItemForBet by remember { mutableStateOf("") } // "GREEN", "RED", "VIOLET" or "0"-"9"
    var selectedContractSize by remember { mutableIntStateOf(10) } // 10, 100, 1000, 5000
    var quantityCount by remember { mutableIntStateOf(1) } // 1x to 50x
    var showRulesDialog by remember { mutableStateOf(false) }

    // Helper functions for alerts
    val triggerToast: (String) -> Unit = { message ->
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MidnightBg)
            .drawBehind {
                // Top-left purple/violet ambient glow (mesh-bg style)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF2D1B4D), Color.Transparent),
                        center = androidx.compose.ui.geometry.Offset(0f, 0f),
                        radius = size.width * 1.2f
                    ),
                    radius = size.width * 1.2f,
                    center = androidx.compose.ui.geometry.Offset(0f, 0f)
                )
                // Bottom-right deep green background ambiance
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF1A2B23), Color.Transparent),
                        center = androidx.compose.ui.geometry.Offset(size.width, size.height),
                        radius = size.width * 1.2f
                    ),
                    radius = size.width * 1.2f,
                    center = androidx.compose.ui.geometry.Offset(size.width, size.height)
                )
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // 1. App Header & Wallet Section
            HeaderSection(
                balance = state.balance,
                onRuleClick = { showRulesDialog = true },
                onRefreshClick = {
                    viewModel.claimTopUp()
                    triggerToast("Claimed 5,000 Free Coins for Colour Trading!")
                }
            )

            // Dynamic Progress Indicator at the Top
            Spacer(modifier = Modifier.height(4.dp))

            // Main Content Area with Scroll
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 2. Period Banner & Live Countdown
                item {
                    CountdownBanner(
                        periodId = state.currentPeriodId,
                        timeLeft = state.timeLeftSeconds,
                        isLocked = state.isBettingLocked
                    )
                }

                // 3. Trade Cockpit Buttons (JOIN GREEN, ROYAL VIOLET, VIVID RED)
                item {
                    JoinButtonsRow(
                        isLocked = state.isBettingLocked,
                        onJoin = { selection ->
                            selectedItemForBet = selection
                            selectedContractSize = 10
                            quantityCount = 1
                            showBetCockpit = true
                        }
                    )
                }

                // 4. Number Betting Grid
                item {
                    NumberGridCard(
                        isLocked = state.isBettingLocked,
                        onNumberSelect = { num ->
                            selectedItemForBet = num.toString()
                            selectedContractSize = 10
                            quantityCount = 1
                            showBetCockpit = true
                        }
                    )
                }

                // 5. Recent Result Trend Chart Visualizer
                if (state.recentGameRounds.isNotEmpty()) {
                    item {
                        TrendChartCard(recentRounds = state.recentGameRounds)
                    }
                }

                // 6. Tabs & History Section
                item {
                    HistoryTabsSection(
                        recentRounds = state.recentGameRounds,
                        userBets = state.userBets
                    )
                }
            }
        }

        // Custom Overlay Mock Betting Cockpit (Saves balance on success, fully dynamic!)
        if (showBetCockpit) {
            BetCockpitDialog(
                selection = selectedItemForBet,
                contractSize = selectedContractSize,
                quantity = quantityCount,
                currBalance = state.balance,
                onContractSizeChange = { selectedContractSize = it },
                onQuantityChange = { quantityCount = it },
                onDismiss = { showBetCockpit = false },
                onConfirm = {
                    val totalBets = selectedContractSize * quantityCount
                    viewModel.placeBet(
                        selection = selectedItemForBet,
                        amount = totalBets,
                        onSuccess = {
                            showBetCockpit = false
                            triggerToast("Bet of $totalBets placed successfully on $selectedItemForBet!")
                        },
                        onError = { errorText ->
                            triggerToast(errorText)
                        }
                    )
                }
            )
        }

        // Beautiful Game Rules & Payout Multiplier Dialog
        if (showRulesDialog) {
            RulesExplanationDialog(onDismiss = { showRulesDialog = false })
        }

        // Settle Round Adjudication Visualizer Dialog (Triggered automatically when a round concludes!)
        if (state.showResultDialog && state.lastResultNotification != null) {
            AdjudicationResultDialog(
                notification = state.lastResultNotification!!,
                onDismiss = { viewModel.dismissResultDialog() }
            )
        }
    }
}

@Composable
fun HeaderSection(
    balance: Int,
    onRuleClick: () -> Unit,
    onRefreshClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(0.dp, 0.dp, 16.dp, 16.dp)),
        colors = CardDefaults.cardColors(containerColor = CardBg),
        shape = RoundedCornerShape(0.dp, 0.dp, 16.dp, 16.dp),
        border = BorderStroke(1.dp, Color(0x1CFFFFFF))
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Rules Info",
                        tint = RoyalPurple,
                        modifier = Modifier
                            .size(24.dp)
                            .clickable { onRuleClick() }
                            .testTag("rules_info_icon")
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "COLOR TRADING COCKPIT",
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                }

                // Demo Reset/Refill Button
                IconButton(
                    onClick = onRefreshClick,
                    modifier = Modifier.testTag("top_up_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Demo Refill",
                        tint = EmeraldGreen
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Wallet Balance Visual Display
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(FieldBg, RoundedCornerShape(12.dp))
                    .border(1.dp, Color(0x2BFFFFFF), RoundedCornerShape(12.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Wallet Balance",
                        tint = EmeraldGreen,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "AVAILABLE CHIPS",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextSecondary,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "🪙 %,d".format(balance),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            color = EmeraldGreen
                        )
                    }
                }

                Button(
                    onClick = onRefreshClick,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen.copy(alpha = 0.15f)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.border(0.5.dp, EmeraldGreen, RoundedCornerShape(8.dp))
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Free Topup",
                        tint = EmeraldGreen,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "CLAIM COINS",
                        color = EmeraldGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun CountdownBanner(
    periodId: String,
    timeLeft: Int,
    isLocked: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardBg),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color(0x2BFFFFFF))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isLocked) VividRed else EmeraldGreen)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "ACTIVE PERIOD",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
                Text(
                    text = if (periodId.isEmpty()) "Loading..." else periodId,
                    color = TextPrimary,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 0.5.sp
                )
            }

            // Countdown Display with Blinking Alarm
            val timerColor = when {
                isLocked -> VividRed
                timeLeft <= 10 -> AmberWarning
                else -> EmeraldGreen
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "COUNTDOWN",
                        color = TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isLocked) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Locked Notification",
                                tint = VividRed,
                                modifier = Modifier
                                    .size(20.dp)
                                    .padding(end = 4.dp)
                            )
                        }

                        Text(
                            text = "00:%02d".format(timeLeft),
                            color = timerColor,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            textAlign = TextAlign.End
                        )
                    }

                    if (isLocked) {
                        Text(
                            text = "LOCKOUT: NO NEW TRADES",
                            color = VividRed,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun JoinButtonsRow(
    isLocked: Boolean,
    onJoin: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val alphaVal = if (isLocked) 0.35f else 1.0f

        // GREEN Join Button (from emerald-500 to teal-700 gradient)
        val greenBrush = Brush.linearGradient(
            colors = listOf(Color(0xFF10B981).copy(alpha = alphaVal), Color(0xFF0F766E).copy(alpha = alphaVal))
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(54.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(greenBrush)
                .clickable(enabled = !isLocked) { onJoin("GREEN") }
                .border(1.dp, Color.White.copy(alpha = 0.2f * alphaVal), RoundedCornerShape(14.dp))
                .testTag("join_green_button"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "JOIN GREEN",
                color = if (isLocked) Color.White.copy(alpha = 0.5f) else Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.5.sp
            )
        }

        // VIOLET Join Button (from purple-500 to indigo-700 gradient)
        val violetBrush = Brush.linearGradient(
            colors = listOf(Color(0xFF8B5CF6).copy(alpha = alphaVal), Color(0xFF4338CA).copy(alpha = alphaVal))
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(54.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(violetBrush)
                .clickable(enabled = !isLocked) { onJoin("VIOLET") }
                .border(1.dp, Color.White.copy(alpha = 0.2f * alphaVal), RoundedCornerShape(14.dp))
                .testTag("join_violet_button"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "JOIN VIOLET",
                color = if (isLocked) Color.White.copy(alpha = 0.5f) else Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.5.sp
            )
        }

        // RED Join Button (from rose-500 to red-700 gradient)
        val redBrush = Brush.linearGradient(
            colors = listOf(Color(0xFFF43F5E).copy(alpha = alphaVal), Color(0xFFB91C1C).copy(alpha = alphaVal))
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(54.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(redBrush)
                .clickable(enabled = !isLocked) { onJoin("RED") }
                .border(1.dp, Color.White.copy(alpha = 0.2f * alphaVal), RoundedCornerShape(14.dp))
                .testTag("join_red_button"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "JOIN RED",
                color = if (isLocked) Color.White.copy(alpha = 0.5f) else Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.5.sp
            )
        }
    }
}

@Composable
fun NumberGridCard(
    isLocked: Boolean,
    onNumberSelect: (Int) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardBg),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color(0x2BFFFFFF))
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "PREDICT SPECIFIC NUMBER (9X PAYOUT)",
                color = TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(12.dp))

            // Two rows of 5 numbers each
            for (row in 0..1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (col in 0..4) {
                        val num = row * 5 + col
                        // Determine brush background style based on game rules
                        val brush = when (num) {
                            0 -> Brush.horizontalGradient(listOf(VividRed, RoyalPurple))
                            5 -> Brush.horizontalGradient(listOf(EmeraldGreen, RoyalPurple))
                            1, 3, 7, 9 -> Brush.linearGradient(listOf(EmeraldGreen, EmeraldGreen))
                            else -> Brush.linearGradient(listOf(VividRed, VividRed))
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(brush = brush, alpha = if (isLocked) 0.3f else 1.0f)
                                .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                .clickable(enabled = !isLocked) { onNumberSelect(num) }
                                .testTag("num_pad_$num"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = num.toString(),
                                color = if (isLocked) Color.LightGray else Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TrendChartCard(recentRounds: List<GameRound>) {
    // Only parse the last 15 rounds
    val rounds = recentRounds.take(15).reversed()
    if (rounds.isEmpty()) return

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardBg),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color(0x2BFFFFFF))
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "TREND VISUALIZER (LATEST ROUNDS)",
                color = TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Beautiful Dynamic canvas that plots previous rounds
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .background(FieldBg, RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                rounds.forEach { round ->
                    val colorBrush = when (round.winningNumber) {
                        0 -> Brush.verticalGradient(listOf(VividRed, RoyalPurple))
                        5 -> Brush.verticalGradient(listOf(EmeraldGreen, RoyalPurple))
                        1, 3, 7, 9 -> Brush.verticalGradient(listOf(EmeraldGreen, EmeraldGreen))
                        else -> Brush.verticalGradient(listOf(VividRed, VividRed))
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(brush = colorBrush)
                                .border(0.5.dp, Color.White.copy(alpha = 0.3f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = round.winningNumber.toString(),
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = round.periodId.takeLast(4),
                            color = TextSecondary,
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Statistical summary bar
            val total = rounds.size.toFloat()
            if (total > 0) {
                val greenCount = rounds.count { it.winningColors.contains("GREEN") }
                val redCount = rounds.count { it.winningColors.contains("RED") }
                val violetCount = rounds.count { it.winningColors.contains("VIOLET") }

                val gp = ((greenCount / total) * 100).toInt()
                val rp = ((redCount / total) * 100).toInt()
                val vp = ((violetCount / total) * 100).toInt()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "STATS: 🟢 Green $gp% | 🔴 Red $rp% | 🟣 Violet $vp%",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun HistoryTabsSection(
    recentRounds: List<GameRound>,
    userBets: List<Bet>
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Rounds, 1: My Bets

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color.Transparent,
            contentColor = EmeraldGreen,
            divider = { HorizontalDivider(color = Color(0x2BFFFFFF)) }
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = {
                    Text(
                        text = "PERIOD RECORD",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = {
                    Text(
                        text = "MY PREDICTIONS",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 200.dp, max = 500.dp)
                .background(CardBg, RoundedCornerShape(12.dp))
                .border(1.dp, Color(0x2BFFFFFF), RoundedCornerShape(12.dp))
                .padding(8.dp)
        ) {
            if (selectedTab == 0) {
                // Game History Rounds
                if (recentRounds.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "empty",
                            tint = TextSecondary,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "No period history recorded.",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                } else {
                    Column {
                        // Table header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Period ID", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(2f))
                            Text("No.", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                            Text("Outcome", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(2f), textAlign = TextAlign.End)
                        }
                        HorizontalDivider(color = Color(0x1BFFFFFF))

                        // Scrollable List
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            items(recentRounds) { round ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = round.periodId,
                                        color = TextPrimary,
                                        fontSize = 13.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(2f)
                                    )

                                    // Winner Number circles
                                    val roundColor = when (round.winningNumber) {
                                        0 -> Brush.horizontalGradient(listOf(VividRed, RoyalPurple))
                                        5 -> Brush.horizontalGradient(listOf(EmeraldGreen, RoyalPurple))
                                        1, 3, 7, 9 -> Brush.horizontalGradient(listOf(EmeraldGreen, EmeraldGreen))
                                        else -> Brush.horizontalGradient(listOf(VividRed, VividRed))
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .wrapContentWidth(Alignment.CenterHorizontally)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(brush = roundColor),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = round.winningNumber.toString(),
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                    }

                                    // Display Colors List
                                    Row(
                                        modifier = Modifier.weight(2f),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        round.winningColors.split(",").forEach { colorStr ->
                                            val tagColor = when (colorStr) {
                                                "GREEN" -> EmeraldGreen
                                                "RED" -> VividRed
                                                "VIOLET" -> RoyalPurple
                                                else -> Color.Gray
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .padding(start = 4.dp)
                                                    .background(tagColor.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                                                    .border(0.5.dp, tagColor, RoundedCornerShape(4.dp))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = colorStr,
                                                    color = tagColor,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                                HorizontalDivider(color = Color(0x11FFFFFF))
                            }
                        }
                    }
                }
            } else {
                // My Bets History
                if (userBets.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "empty",
                            tint = TextSecondary,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "You haven't made any predictions yet.",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                } else {
                    Column {
                        // Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Period ID", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.8f))
                            Text("Trade / chips", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.8f), textAlign = TextAlign.Center)
                            Text("Payout", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.4f), textAlign = TextAlign.End)
                        }
                        HorizontalDivider(color = Color(0x1BFFFFFF))

                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            items(userBets) { bet ->
                                val statusColor = when (bet.status) {
                                    "WON" -> EmeraldGreen
                                    "LOST" -> VividRed
                                    else -> AmberWarning
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1.8f)) {
                                        Text(
                                            text = bet.periodId,
                                            color = TextPrimary,
                                            fontSize = 12.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(bet.timestamp)),
                                            color = TextSecondary,
                                            fontSize = 9.sp
                                        )
                                    }

                                    // Display selection item
                                    Row(
                                        modifier = Modifier.weight(1.8f),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val selBg = when (bet.selection) {
                                            "GREEN" -> EmeraldGreen
                                            "RED" -> VividRed
                                            "VIOLET" -> RoyalPurple
                                            else -> Color.DarkGray
                                        }

                                        Box(
                                            modifier = Modifier
                                                .background(selBg.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                                .border(0.5.dp, selBg, RoundedCornerShape(4.dp))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = bet.selection,
                                                color = if (bet.selection == "GREEN" || bet.selection == "RED" || bet.selection == "VIOLET") selBg else TextPrimary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(6.dp))

                                        Text(
                                            text = bet.amount.toString(),
                                            color = TextSecondary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    // Payout status column
                                    Column(
                                        modifier = Modifier.weight(1.4f),
                                        horizontalAlignment = Alignment.End
                                    ) {
                                        if (bet.status == "PENDING") {
                                            Text(
                                                text = "PENDING",
                                                color = AmberWarning,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        } else if (bet.status == "WON") {
                                            Text(
                                                text = "+🪙 ${bet.winAmount}",
                                                color = EmeraldGreen,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                            Text(
                                                text = "WON",
                                                color = EmeraldGreen.copy(alpha = 0.7f),
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        } else {
                                            Text(
                                                text = "- 🪙 ${bet.amount}",
                                                color = VividRed,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "LOST",
                                                color = VividRed.copy(alpha = 0.7f),
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(color = Color(0x11FFFFFF))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BetCockpitDialog(
    selection: String,
    contractSize: Int,
    quantity: Int,
    currBalance: Int,
    onContractSizeChange: (Int) -> Unit,
    onQuantityChange: (Int) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val totalBetAmount = contractSize * quantity

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = CardBg),
            border = BorderStroke(1.dp, Color(0x2BFFFFFF)),
            modifier = Modifier
                .fillMaxWidth()
                .shadow(12.dp, RoundedCornerShape(16.dp))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header with Selection Banner
                val selectionColor = when (selection) {
                    "GREEN" -> EmeraldGreen
                    "RED" -> VividRed
                    "VIOLET" -> RoyalPurple
                    else -> RoyalPurple // default hybrid
                }

                Text(
                    text = "PREDICTION CONTRACT",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .background(selectionColor.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                        .border(1.dp, selectionColor, RoundedCornerShape(8.dp))
                        .padding(horizontal = 24.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Forecast: $selection",
                        color = selectionColor,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Select base chips contract
                Text(
                    text = "CONTRACT CHIPS SIZE",
                    color = TextSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Start)
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(10, 100, 500, 1000).forEach { size ->
                        val isSelected = contractSize == size
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isSelected) EmeraldGreen else FieldBg)
                                .clickable { onContractSizeChange(size) }
                                .border(0.5.dp, if (isSelected) Color.White else Color(0x2BFFFFFF), RoundedCornerShape(6.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "🪙$size",
                                color = if (isSelected) Color.White else TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Quantity Multiplier Stepper
                Text(
                    text = "QUANTITY / MULTIPLIER",
                    color = TextSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Start)
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(FieldBg, RoundedCornerShape(8.dp))
                        .border(1.dp, Color(0x11FFFFFF), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(Color(0x24FFFFFF), RoundedCornerShape(4.dp))
                            .clickable { if (quantity > 1) onQuantityChange(quantity - 1) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("-", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }

                    Text(
                        text = "${quantity}x",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )

                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(Color(0x24FFFFFF), RoundedCornerShape(4.dp))
                            .clickable { if (quantity < 100) onQuantityChange(quantity + 1) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("+", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Custom quick multipliers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(1, 5, 10, 20).forEach { mul ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(26.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (quantity == mul) RoyalPurple else Color(0x18FFFFFF))
                                .clickable { onQuantityChange(mul) }
                                .border(0.5.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(4.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${mul}X",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Total prediction cost calculation
                HorizontalDivider(color = Color(0x1BFFFFFF))

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Wallet balance:", color = TextSecondary, fontSize = 12.sp)
                    Text("🪙 %,d".format(currBalance), color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Total Bet Cost:", color = TextSecondary, fontSize = 12.sp)
                    Text("🪙 %,d".format(totalBetAmount), color = if (currBalance >= totalBetAmount) EmeraldGreen else VividRed, fontSize = 15.sp, fontWeight = FontWeight.Black)
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Confirm / Cancel buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color(0x2BFFFFFF))
                    ) {
                        Text("Cancel", fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = onConfirm,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("confirm_bet_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = selectionColor,
                            disabledContainerColor = selectionColor.copy(alpha = 0.3f)
                        ),
                        shape = RoundedCornerShape(8.dp),
                        enabled = currBalance >= totalBetAmount
                    ) {
                        Text("Confirm Bet", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun RulesExplanationDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = CardBg),
            border = BorderStroke(1.dp, Color(0x2BFFFFFF)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Colour Trading Rules",
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "close", tint = TextSecondary)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Colour Trading is a premium prediction game where players forecast number or color outcomes that reset every 30 seconds.",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "PAYOUT SCALE",
                    color = RoyalPurple,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RuleRow(title = "🟢 Green Join", desc = "Wins if result is 1, 3, 7, 9 (Payout: 2x). Wins half if result is 5 (Payout: 1.5x).")
                    RuleRow(title = "🔴 Red Join", desc = "Wins if result is 2, 4, 6, 8 (Payout: 2x). Wins half if result is 0 (Payout: 1.5x).")
                    RuleRow(title = "🟣 Violet Join", desc = "Wins if result is joint Violet 0 or 5 (Payout: 4.5x).")
                    RuleRow(title = "🔢 Number 0 - 9", desc = "Wins if forecast matches exact winning digit (Payout: 9x!).")
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Got It, Let's Trade!", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun RuleRow(title: String, desc: String) {
    Column {
        Text(text = title, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text(text = desc, color = TextSecondary, fontSize = 10.sp, lineHeight = 14.sp)
    }
}

@Composable
fun AdjudicationResultDialog(
    notification: RoundResultNotification,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = CardBg),
            border = BorderStroke(1.5.dp, if (notification.userWon) EmeraldGreen else VividRed),
            modifier = Modifier
                .fillMaxWidth()
                .shadow(24.dp, RoundedCornerShape(20.dp))
                .testTag("result_dialog")
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header Icon with feedback
                Icon(
                    imageVector = if (notification.userWon) Icons.Default.CheckCircle else Icons.Default.Warning,
                    contentDescription = if (notification.userWon) "Success" else "Lose",
                    tint = if (notification.userWon) EmeraldGreen else VividRed,
                    modifier = Modifier.size(64.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = if (notification.userWon) "CONGRATULATIONS!" else "BET SETTLED",
                    color = if (notification.userWon) EmeraldGreen else TextSecondary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )

                Text(
                    text = "Period ${notification.periodId} Concluded",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Plot winning number and colors
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .background(FieldBg, RoundedCornerShape(12.dp))
                        .border(1.dp, Color(0x1BFFFFFF), RoundedCornerShape(12.dp))
                        .padding(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    val winnerBrush = when (notification.winningNumber) {
                        0 -> Brush.horizontalGradient(listOf(VividRed, RoyalPurple))
                        5 -> Brush.horizontalGradient(listOf(EmeraldGreen, RoyalPurple))
                        1, 3, 7, 9 -> Brush.horizontalGradient(listOf(EmeraldGreen, EmeraldGreen))
                        else -> Brush.horizontalGradient(listOf(VividRed, VividRed))
                    }

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(winnerBrush),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = notification.winningNumber.toString(),
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Row {
                        notification.winningColors.forEach { colorName ->
                            val colorValue = when (colorName) {
                                "GREEN" -> EmeraldGreen
                                "RED" -> VividRed
                                "VIOLET" -> RoyalPurple
                                else -> Color.Gray
                            }
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 2.dp)
                                    .background(colorValue.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                    .border(1.dp, colorValue, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = colorName,
                                    color = colorValue,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Settlement math detail
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Your Placed Bets:", color = TextSecondary, fontSize = 12.sp)
                    Text("${notification.userBetsPlaced} Predictions", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Total Bet Amount:", color = TextSecondary, fontSize = 12.sp)
                    Text("🪙 %,d".format(notification.totalBetAmount), color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Total Payout Wins:", color = TextSecondary, fontSize = 12.sp)
                    Text(
                        text = "🪙 %,d".format(notification.totalWonAmount),
                        color = if (notification.userWon) EmeraldGreen else Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dismiss_result_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (notification.userWon) EmeraldGreen else Color(0x3BFFFFFF)
                    ),
                    shape = RoundedCornerShape(8.dp),
                    border = if (notification.userWon) null else BorderStroke(1.dp, Color(0x2BFFFFFF))
                ) {
                    Text(
                        text = if (notification.userWon) "Awesome!" else "Understand",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
