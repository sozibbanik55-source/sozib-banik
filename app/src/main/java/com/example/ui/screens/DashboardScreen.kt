package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import com.example.R
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.text.format.DateUtils
import com.example.data.ActivityLog
import com.example.data.UserStats
import com.example.data.WithdrawRequest
import com.example.ui.viewmodel.AdEarnViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// Sealed enum for bottom tabs
enum class AdEarnTab(val title: String, val activeIcon: ImageVector, val inactiveIcon: ImageVector) {
    HOME("Home", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    ADS("Watch Ads", Icons.Filled.PlayCircle, Icons.Outlined.PlayCircle),
    WALLET("Wallet", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    HISTORY("History", Icons.Filled.History, Icons.Outlined.History)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: AdEarnViewModel,
    modifier: Modifier = Modifier
) {
    val userStats by viewModel.userStats.collectAsStateWithLifecycle()
    val withdrawRequests by viewModel.withdrawRequests.collectAsStateWithLifecycle()
    val activityLogs by viewModel.activityLogs.collectAsStateWithLifecycle()

    val isWatchingAd by viewModel.isWatchingAd.collectAsStateWithLifecycle()
    val adTimer by viewModel.adTimer.collectAsStateWithLifecycle()
    val activeAdName by viewModel.activeAdName.collectAsStateWithLifecycle()
    val activeAdPoints by viewModel.activeAdPoints.collectAsStateWithLifecycle()
    val uiMessage by viewModel.uiMessage.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(AdEarnTab.HOME) }
    var showSpinWheel by remember { mutableStateOf(false) }
    var showQuiz by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // Show toast message if updated
    LaunchedEffect(uiMessage) {
        uiMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.MonetizationOn,
                            contentDescription = "AdEarn Logo",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "AdEarn",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.claimDailyBonus() },
                        modifier = Modifier.testTag("daily_bonus_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CardGiftcard,
                            contentDescription = "Claim Daily Reward",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp
            ) {
                AdEarnTab.values().forEach { tab ->
                    val selected = activeTab == tab
                    NavigationBarItem(
                        selected = selected,
                        onClick = { activeTab = tab },
                        icon = {
                            Icon(
                                imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                                contentDescription = tab.title
                            )
                        },
                        label = { Text(tab.title) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            indicatorColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Main content based on selected tab
            when (activeTab) {
                AdEarnTab.HOME -> HomeScreen(
                    userStats = userStats ?: UserStats(),
                    onDailyCheckIn = { viewModel.claimDailyBonus() },
                    onOpenSpinWheel = { showSpinWheel = true },
                    onOpenQuiz = { showQuiz = true },
                    onNavigateToAds = { activeTab = AdEarnTab.ADS }
                )
                AdEarnTab.ADS -> AdsScreen(
                    userStats = userStats ?: UserStats(),
                    onWatchAd = { adType, duration, points ->
                        viewModel.watchAd(adType, duration, points)
                    }
                )
                AdEarnTab.WALLET -> WalletScreen(
                    currentPoints = userStats?.points ?: 0,
                    conversionRate = viewModel.conversionRate,
                    withdrawRequests = withdrawRequests,
                    onSubmitWithdrawal = { points, method, address ->
                        viewModel.requestWithdrawal(points, method, address)
                    },
                    onApproveSimulate = { req -> viewModel.simulateApprove(req) },
                    onRejectSimulate = { req -> viewModel.simulateReject(req) }
                )
                AdEarnTab.HISTORY -> HistoryScreen(
                    activityLogs = activityLogs
                )
            }

            // Custom Dialog Overlay: Fullscreen ad watcher simulation
            if (isWatchingAd) {
                SimulatedAdPlayerOverlay(
                    timer = adTimer,
                    adName = activeAdName,
                    points = activeAdPoints,
                    onSkip = { viewModel.skipAdEarly() }
                )
            }

            // Lucky Spin Wheel Dialog
            if (showSpinWheel) {
                SpinWheelDialog(
                    onDismiss = { showSpinWheel = false },
                    onReward = { points ->
                        viewModel.playSpinWheel(points)
                        showSpinWheel = false
                    }
                )
            }

            // Math Quiz Dialog
            if (showQuiz) {
                QuizDialog(
                    onDismiss = { showQuiz = false },
                    onReward = { points ->
                        viewModel.solveQuiz(points)
                        showQuiz = false
                    },
                    onWatchShortAd = { duration, callback ->
                        // Simulate watching a short 3s loading ad before reward
                        viewModel.watchAd("Quiz Boost Ad", 3, 0)
                        scope.launch {
                            delay(3500)
                            callback()
                        }
                    }
                )
            }
        }
    }
}

// ==========================================
// HOME TAB
// ==========================================
@Composable
fun HomeScreen(
    userStats: UserStats,
    onDailyCheckIn: () -> Unit,
    onOpenSpinWheel: () -> Unit,
    onOpenQuiz: () -> Unit,
    onNavigateToAds: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            // Beautiful Visual Hero Banner from Image Generation
            Image(
                painter = painterResource(id = R.drawable.img_earning_hero_1784174543816),
                contentDescription = "Earning Rewards Banner",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .clip(RoundedCornerShape(20.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.height(12.dp))
            // Beautiful Main Balance Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.secondary
                            )
                        )
                    )
                    .padding(24.dp)
            ) {
                Column {
                    Text(
                        text = "TOTAL BALANCE",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${userStats.points} Points",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    // Conversions in BDT
                    val bdtAmount = String.format("%.2f", userStats.points * 0.01)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(
                                MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.15f),
                                RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalanceWallet,
                            contentDescription = "Wallet Cash",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Estimated Cash: ৳ $bdtAmount BDT",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }

        // Stats Dashboard Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Today's Activity stats",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatsColumn(
                            title = "Daily Limit Progress",
                            value = "${userStats.dailyAdsWatched} / 15",
                            subtext = "Reset daily",
                            color = if (userStats.dailyAdsWatched >= 15) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                        )
                        StatsColumn(
                            title = "Lifetime Ads Watched",
                            value = "${userStats.totalAdsWatched}",
                            subtext = "Keep earning!",
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }

        // Quick Earning Action Grid
        item {
            Text(
                text = "Instant Earning Tasks",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                EarningTaskCard(
                    title = "Daily Gift",
                    description = "+50 Points",
                    icon = Icons.Filled.CardGiftcard,
                    backgroundColor = Color(0xFFE3F2FD),
                    iconColor = Color(0xFF1E88E5),
                    modifier = Modifier.weight(1f),
                    onClick = onDailyCheckIn
                )
                EarningTaskCard(
                    title = "Lucky Wheel",
                    description = "Spin & Win up to 100",
                    icon = Icons.Filled.Casino,
                    backgroundColor = Color(0xFFFFF8E1),
                    iconColor = Color(0xFFFFB300),
                    modifier = Modifier.weight(1f),
                    onClick = onOpenSpinWheel
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                EarningTaskCard(
                    title = "Math Challenge",
                    description = "Quiz (+15 Points)",
                    icon = Icons.Filled.Calculate,
                    backgroundColor = Color(0xFFE8F5E9),
                    iconColor = Color(0xFF43A047),
                    modifier = Modifier.weight(1f),
                    onClick = onOpenQuiz
                )
                EarningTaskCard(
                    title = "Watch Sponsor Ads",
                    description = "Unlimited Earnings",
                    icon = Icons.Filled.PlayCircleFilled,
                    backgroundColor = Color(0xFFF3E5F5),
                    iconColor = Color(0xFF8E24AA),
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToAds
                )
            }
        }

        item {
            // Friendly Guide Card for Bengali Speaking Users
            Card(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = "Instruction Info",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = "কিভাবে আয় করবেন?",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "১. 'Watch Ads' ট্যাবে গিয়ে স্পন্সর বিজ্ঞাপনগুলো দেখুন।\n২. 'Lucky Wheel' স্পিন করে বা কুইজ সমাধান করে পয়েন্ট কামান।\n৩. ১০০০ পয়েন্ট হলেই বিকাশ/নগদ/রকেটে পেমেন্ট নিন!",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
fun StatsColumn(
    title: String,
    value: String,
    subtext: String,
    color: Color
) {
    Column {
        Text(
            text = title,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtext,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
        )
    }
}

@Composable
fun EarningTaskCard(
    title: String,
    description: String,
    icon: ImageVector,
    backgroundColor: Color,
    iconColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .height(110.dp)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(backgroundColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = description,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1
                )
            }
        }
    }
}


// ==========================================
// WATCH ADS TAB
// ==========================================
@Composable
fun AdsScreen(
    userStats: UserStats,
    onWatchAd: (adType: String, duration: Int, points: Int) -> Unit
) {
    val adTypesList = remember {
        listOf(
            AdDetails("Quick Banner Ad", "Short sponsor showcase. Quick credit.", 5, 10, Icons.Filled.CropLandscape, Color(0xFFFFF9C4), Color(0xFFFBC02D)),
            AdDetails("Standard Video Ad", "Visual trailer from dynamic sponsor.", 15, 30, Icons.Filled.PlayCircle, Color(0xFFE1F5FE), Color(0xFF0288D1)),
            AdDetails("Interactive Survey Promotion", "Sponsor opinion card. High payout.", 25, 50, Icons.Filled.Feedback, Color(0xFFE8F5E9), Color(0xFF388E3C)),
            AdDetails("Premium Fullscreen Ad", "Exclusive cinematic sponsor visual.", 30, 85, Icons.Filled.WorkspacePremium, Color(0xFFF3E5F5), Color(0xFF7B1FA2))
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Sponsor Ad Portals",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Daily limit remaining: ${15 - userStats.dailyAdsWatched} ads",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "${userStats.points} PTS",
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 14.sp
                    )
                }
            }
        }

        items(adTypesList) { ad ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .padding(16.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .background(ad.bgTint, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = ad.icon,
                            contentDescription = ad.name,
                            tint = ad.iconColor,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ad.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = ad.desc,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Badge(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                                Text("${ad.durationSec} Secs", modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                            }
                            Badge(containerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f), contentColor = MaterialTheme.colorScheme.secondary) {
                                Text("+${ad.rewardPoints} Points", modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onWatchAd(ad.name, ad.durationSec, ad.rewardPoints) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("watch_${ad.name.replace(" ", "_").lowercase()}")
                    ) {
                        Text("View")
                    }
                }
            }
        }

        item {
            // Simulated Ad Placement (Real-time client-side interactive visual banner!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .border(1.dp, MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "--- SPONSORED BANNER AD ---",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        letterSpacing = 2.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Earn up to 10,000 Points Today!",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Download recommended sponsor apps & complete quests",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { onWatchAd("Banner Quest Promotion", 5, 12) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(32.dp).testTag("quest_banner_btn")
                    ) {
                        Text("Watch Ad & Claim", fontSize = 11.sp)
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

data class AdDetails(
    val name: String,
    val desc: String,
    val durationSec: Int,
    val rewardPoints: Int,
    val icon: ImageVector,
    val bgTint: Color,
    val iconColor: Color
)


// ==========================================
// WALLET TAB (WITH PAYOUT CONVERSION)
// ==========================================
@Composable
fun WalletScreen(
    currentPoints: Int,
    conversionRate: Double,
    withdrawRequests: List<WithdrawRequest>,
    onSubmitWithdrawal: (points: Int, method: String, address: String) -> Unit,
    onApproveSimulate: (WithdrawRequest) -> Unit,
    onRejectSimulate: (WithdrawRequest) -> Unit
) {
    var pointsInput by remember { mutableStateOf("") }
    var accountAddress by remember { mutableStateOf("") }
    var selectedMethod by remember { mutableStateOf("bKash") }

    val paymentMethods = remember { listOf("bKash", "Nagad", "Rocket", "PayPal", "UPI") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Redeemable Cash Balance",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "৳ ${String.format("%.2f", currentPoints * conversionRate)} BDT",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Based on $currentPoints Points",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.Payments,
                        contentDescription = "Payouts",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(56.dp)
                    )
                }
            }
        }

        // Withdrawal Request Form
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Request Cashout",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // Payout points input
                    OutlinedTextField(
                        value = pointsInput,
                        onValueChange = { pointsInput = it.filter { c -> c.isDigit() } },
                        label = { Text("Points to Redeem") },
                        placeholder = { Text("Min: 1000 points") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("points_input"),
                        trailingIcon = {
                            Text(
                                text = "Max",
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clickable { pointsInput = currentPoints.toString() }
                                    .padding(8.dp),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    // Simulated conversion calculation
                    val parsedPoints = pointsInput.toIntOrNull() ?: 0
                    val cashEquivalent = parsedPoints * conversionRate
                    if (parsedPoints > 0) {
                        Text(
                            text = "You will receive: ৳ ${String.format("%.2f", cashEquivalent)} BDT",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }

                    // Choose method
                    Text(
                        text = "Select Payment Method",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        paymentMethods.forEach { method ->
                            val selected = selectedMethod == method
                            FilterChip(
                                selected = selected,
                                onClick = { selectedMethod = method },
                                label = { Text(method) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.testTag("chip_${method.lowercase()}")
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    // Account field
                    OutlinedTextField(
                        value = accountAddress,
                        onValueChange = { accountAddress = it },
                        label = { Text("Account Phone / ID") },
                        placeholder = { Text(if (selectedMethod == "PayPal") "Your PayPal Email" else "Mobile Number (e.g., 017xxxxxxxx)") },
                        keyboardOptions = if (selectedMethod == "PayPal") KeyboardOptions.Default else KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("address_input")
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    // Submit button
                    Button(
                        onClick = {
                            val pts = pointsInput.toIntOrNull() ?: 0
                            onSubmitWithdrawal(pts, selectedMethod, accountAddress)
                            pointsInput = ""
                            accountAddress = ""
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("submit_withdraw_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Withdraw Cash")
                    }
                }
            }
        }

        // Withdraw requests listing
        item {
            Text(
                text = "Cashout Requests & Payout Status",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        if (withdrawRequests.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.HourglassEmpty,
                            contentDescription = "No Requests",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No withdrawal requests found yet",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(withdrawRequests) { request ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${request.method} payout",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = request.paymentAddress,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "৳ ${String.format("%.2f", request.amountCash)} BDT",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = "(${request.amountPoints} pts)",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Status Chip
                            Box(
                                modifier = Modifier
                                    .background(
                                        color = when (request.status) {
                                            "Approved" -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f)
                                            "Rejected" -> MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                                            else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                        },
                                        shape = RoundedCornerShape(4.dp)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = request.status,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                    color = when (request.status) {
                                        "Approved" -> MaterialTheme.colorScheme.secondary
                                        "Rejected" -> MaterialTheme.colorScheme.error
                                        else -> MaterialTheme.colorScheme.primary
                                    }
                                )
                            }

                            // Interactive Moderator Actions simulator!
                            if (request.status == "Pending") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(
                                        onClick = { onRejectSimulate(request) },
                                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                        modifier = Modifier.height(28.dp).testTag("reject_simulate_${request.id}")
                                    ) {
                                        Text("Reject", fontSize = 11.sp)
                                    }
                                    Button(
                                        onClick = { onApproveSimulate(request) },
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.height(28.dp).testTag("approve_simulate_${request.id}"),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                                    ) {
                                        Text("Approve Payment", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}


// ==========================================
// HISTORY TAB
// ==========================================
@Composable
fun HistoryScreen(
    activityLogs: List<ActivityLog>
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Transaction & Earning Logs",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Your recent activity and point adjustments",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        if (activityLogs.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.List,
                            contentDescription = "Empty History",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(52.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No history recorded yet.",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(activityLogs) { log ->
                Card(
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .padding(12.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(
                                        color = when (log.type) {
                                            "AD_VIEW" -> Color(0xFFE1F5FE)
                                            "DAILY_BONUS" -> Color(0xFFE8F5E9)
                                            "SPIN_WHEEL" -> Color(0xFFFFF8E1)
                                            "QUIZ" -> Color(0xFFE2F1E8)
                                            else -> Color(0xFFFFEBEE)
                                        },
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when (log.type) {
                                        "AD_VIEW" -> Icons.Filled.PlayCircleOutline
                                        "DAILY_BONUS" -> Icons.Filled.CardGiftcard
                                        "SPIN_WHEEL" -> Icons.Filled.Casino
                                        "QUIZ" -> Icons.Filled.Calculate
                                        else -> Icons.Filled.Payments
                                    },
                                    contentDescription = log.type,
                                    tint = when (log.type) {
                                        "AD_VIEW" -> Color(0xFF0288D1)
                                        "DAILY_BONUS" -> Color(0xFF388E3C)
                                        "SPIN_WHEEL" -> Color(0xFFFFB300)
                                        "QUIZ" -> Color(0xFF2E7D32)
                                        else -> Color(0xFFD32F2F)
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = log.description,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = DateUtils.getRelativeTimeSpanString(log.timestamp).toString(),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = if (log.points >= 0) "+${log.points} PTS" else "${log.points} PTS",
                            fontWeight = FontWeight.Bold,
                            color = if (log.points >= 0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}


// ==========================================
// SIMULATED AD OVERLAY PLAYER
// ==========================================
@Composable
fun SimulatedAdPlayerOverlay(
    timer: Int,
    adName: String,
    points: Int,
    onSkip: () -> Unit
) {
    // Standard M3 dark fullscreen background
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.95f))
            .clickable(enabled = false) {}, // Intercept taps
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Safe notch height spacer
            Spacer(modifier = Modifier.height(24.dp))

            // Upper Header (Sponsor indicator)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Badge(containerColor = Color.Yellow) {
                        Text("Ad Sponsor", color = Color.Black, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Playing...",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Skip Button (Available, but skips reward)
                TextButton(
                    onClick = onSkip,
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.White.copy(alpha = 0.7f)),
                    modifier = Modifier.testTag("skip_ad_btn")
                ) {
                    Text("Skip ✕", fontSize = 13.sp)
                }
            }

            // Big Countdown Timer Animation!
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(140.dp)
            ) {
                // Circular progress line
                CircularProgressIndicator(
                    progress = { timer.toFloat() / 30f },
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 6.dp,
                    trackColor = Color.White.copy(alpha = 0.15f),
                    modifier = Modifier.fillMaxSize(),
                    strokeCap = StrokeCap.Round
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$timer",
                        fontSize = 44.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = "seconds left",
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                }
            }

            // High craft sponsor media content mockup
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E24)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .shadow(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(Color.Yellow, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Store,
                                contentDescription = "Shop Sponsor",
                                tint = Color.Black
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Next-Gen Fintech App",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "Sponsored Promotion",
                                color = Color.LightGray,
                                fontSize = 11.sp
                            )
                        }
                    }

                    // Simulated Video Frame Center
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(vertical = 12.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        // Let's draw a cute playing visualizer!
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            repeat(8) { index ->
                                val animatedHeight by rememberInfiniteTransition().animateFloat(
                                    initialValue = 10f,
                                    targetValue = 40f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(durationMillis = 300 + index * 100, easing = LinearEasing),
                                        repeatMode = RepeatMode.Reverse
                                    )
                                )
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .height(animatedHeight.dp)
                                        .background(Color.Yellow)
                                )
                            }
                        }
                        Text(
                            text = "Stream Video Active 🔈",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 11.sp,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 4.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Watch till end to claim +$points Points!",
                            color = Color.Yellow,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        )
                        Badge(containerColor = Color.White.copy(alpha = 0.1f)) {
                            Text("Click here to install", color = Color.White, modifier = Modifier.padding(6.dp))
                        }
                    }
                }
            }

            // Bottom descriptive notice
            Text(
                text = "Reward will be automatically added to your AdEarn balance as soon as the countdown timer hits 0. Please do not close the app.",
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                lineHeight = 15.sp
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}


// ==========================================
// LUCKY SPIN WHEEL DIALOG (JETPACK COMPOSE CANVAS)
// ==========================================
@Composable
fun SpinWheelDialog(
    onDismiss: () -> Unit,
    onReward: (points: Int) -> Unit
) {
    val rotationAngle = remember { Animatable(0f) }
    var isSpinning by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // Wheel Segments: index matches segment
    val sectors = remember { listOf(5, 15, 30, 50, 10, 100, 20, 75) }
    val sectorColors = remember {
        listOf(
            Color(0xFFE57373), Color(0xFF64B5F6), Color(0xFF81C784), Color(0xFFFFD54F),
            Color(0xFFBA68C8), Color(0xFF4DB6AC), Color(0xFFFF8A65), Color(0xFFA1887F)
        )
    }

    Dialog(onDismissRequest = { if (!isSpinning) onDismiss() }) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Lucky Spin Wheel",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Spin to earn random bonus points!",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                // The Canvas Spin Wheel Structure
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(240.dp)
                        .padding(12.dp)
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .rotate(rotationAngle.value)
                    ) {
                        val canvasSize = size
                        val radius = canvasSize.minDimension / 2f
                        val center = Offset(canvasSize.width / 2f, canvasSize.height / 2f)
                        val numSectors = sectors.size
                        val anglePerSector = 360f / numSectors

                        // Draw background boundary ring
                        drawCircle(
                            color = Color.Black,
                            radius = radius,
                            center = center,
                            style = Stroke(width = 8.dp.toPx())
                        )

                        // Draw Segment arcs
                        for (i in 0 until numSectors) {
                            drawArc(
                                color = sectorColors[i],
                                startAngle = i * anglePerSector,
                                sweepAngle = anglePerSector,
                                useCenter = true,
                                size = Size(radius * 2, radius * 2),
                                topLeft = Offset(center.x - radius, center.y - radius)
                            )
                        }

                        // Draw division borders
                        for (i in 0 until numSectors) {
                            val rad = (i * anglePerSector) * PI / 180f
                            val lineEnd = Offset(
                                x = center.x + radius * cos(rad).toFloat(),
                                y = center.y + radius * sin(rad).toFloat()
                            )
                            drawLine(
                                color = Color.Black,
                                start = center,
                                end = lineEnd,
                                strokeWidth = 2.dp.toPx()
                            )
                        }

                        // Draw center physical core
                        drawCircle(
                            color = Color.White,
                            radius = 24.dp.toPx(),
                            center = center
                        )
                        drawCircle(
                            color = Color.Black,
                            radius = 16.dp.toPx(),
                            center = center,
                            style = Stroke(width = 4.dp.toPx())
                        )
                    }

                    // Static Pointer indicating the winning sector (Pointing straight down/up!)
                    Icon(
                        imageVector = Icons.Filled.ArrowDropUp,
                        contentDescription = "Wheel Pointer",
                        tint = Color.Black,
                        modifier = Modifier
                            .size(48.dp)
                            .align(Alignment.BottomCenter)
                            .offset(y = (24).dp)
                    )

                    // Overlay labels on top of the wheel (Static points of reference)
                    Box(modifier = Modifier.fillMaxSize()) {
                        Text(
                            text = "🎁",
                            fontSize = 24.sp,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Spin Action Button
                Button(
                    onClick = {
                        if (isSpinning) return@Button
                        isSpinning = true
                        scope.launch {
                            val randomRots = 5 + Random.nextInt(5) // 5 to 10 full circles
                            val targetSectorIndex = Random.nextInt(sectors.size)
                            val sectorAngle = 360f / sectors.size
                            // Target angle should make the indicator land in target sector
                            // Pointer is at bottom (90 degrees). Sector index 0 starts at 0 degree.
                            val targetDegree = 270f - (targetSectorIndex * sectorAngle) - (sectorAngle / 2f)
                            val finalAngle = (randomRots * 360f) + targetDegree

                            rotationAngle.animateTo(
                                targetValue = finalAngle,
                                animationSpec = tween(
                                    durationMillis = 4000,
                                    easing = FastOutSlowInEasing
                                )
                            )

                            // Trigger rewarding
                            val rewardedVal = sectors[targetSectorIndex]
                            onReward(rewardedVal)
                            isSpinning = false
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("spin_now_btn"),
                    enabled = !isSpinning,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (isSpinning) "Spinning..." else "SPIN WHEEL")
                }

                TextButton(
                    onClick = onDismiss,
                    enabled = !isSpinning,
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Text("Close")
                }
            }
        }
    }
}


// ==========================================
// MATH QUIZ DIALOG
// ==========================================
@Composable
fun QuizDialog(
    onDismiss: () -> Unit,
    onReward: (points: Int) -> Unit,
    onWatchShortAd: (duration: Int, onAdComplete: () -> Unit) -> Unit
) {
    var num1 by remember { mutableStateOf(Random.nextInt(5, 25)) }
    var num2 by remember { mutableStateOf(Random.nextInt(2, 12)) }
    var answerInput by remember { mutableStateOf("") }
    var showErrorMessage by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Solve Math Challenge",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Solve correct & watch a sponsored prompt to receive points!",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                // Math box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$num1  +  $num2  =  ?",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = answerInput,
                    onValueChange = { answerInput = it.filter { c -> c.isDigit() } },
                    label = { Text("Your Answer") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quiz_answer_input")
                )

                if (showErrorMessage) {
                    Text(
                        text = "❌ Incorrect! Please try again.",
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        val correctAns = num1 + num2
                        val entered = answerInput.toIntOrNull()
                        if (entered == correctAns) {
                            showErrorMessage = false
                            // Load loading sponsored ad first, then credit!
                            onWatchShortAd(3) {
                                onReward(15) // Rewards 15 points!
                            }
                        } else {
                            showErrorMessage = true
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("submit_answer_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Submit & Verify")
                }

                TextButton(onClick = onDismiss, modifier = Modifier.padding(top = 8.dp)) {
                    Text("Close")
                }
            }
        }
    }
}
