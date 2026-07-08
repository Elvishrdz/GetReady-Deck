package com.kochbananenchips.getreadydeck

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Build
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Dp
import com.kochbananenchips.getreadydeck.components.*
import com.kochbananenchips.getreadydeck.model.*
import com.kochbananenchips.getreadydeck.repository.*
import com.kochbananenchips.getreadydeck.util.PermissionHelper
import com.kochbananenchips.getreadydeck.util.PermissionState
import com.kochbananenchips.getreadydeck.theme.*
import com.kochbananenchips.getreadydeck.viewmodel.*
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class Screen {
    MAIN_MENU,
    SESSION_CONFIG,
    STUDY_SESSION,
    CREATE_CASE,
    GET_READY_DECK,
    SETTINGS,
    DECKS
}

@Composable
fun App(storageDir: String = ".") {
    val repository = remember { FileCaseRepository(storageDir) }
    val settingsRepository = remember { FileSettingsRepository(storageDir) }
    val studyViewModel = remember { StudyViewModel(repository = repository, settingsRepository = settingsRepository, storageDir = storageDir) }
    val createViewModel = remember { CreateCaseViewModel(repository) }
    val getReadyDeckViewModel = remember { GetReadyDeckViewModel(repository) }
    val settingsViewModel = remember { SettingsViewModel(settingsRepository) }
    val decksViewModel = remember { DecksViewModel(repository) }

    var currentScreen by rememberSaveable { mutableStateOf(Screen.MAIN_MENU) }

    GetReadyDeckTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(colors = listOf(DarkBgStart, DarkBgEnd))
                )
        ) {
            AnimatedContent(
                targetState = currentScreen,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    fadeIn() togetherWith fadeOut()
                }
            ) { screen ->
                when (screen) {
                    Screen.MAIN_MENU -> MainMenuScreen(
                        studyViewModel = studyViewModel,
                        onCreateCaseClick = {
                            createViewModel.resetStateForNewQuestion()
                            currentScreen = Screen.CREATE_CASE
                        },
                        onStartSessionClick = {
                            currentScreen = Screen.SESSION_CONFIG
                        },
                        onGetReadyDeckClick = {
                            currentScreen = Screen.GET_READY_DECK
                        },
                        onDecksClick = {
                            decksViewModel.loadDecks()
                            currentScreen = Screen.DECKS
                        },
                        onSettingsClick = {
                            currentScreen = Screen.SETTINGS
                        }
                    )
                    Screen.SESSION_CONFIG -> SessionConfigScreen(
                        viewModel = studyViewModel,
                        onBackClick = { currentScreen = Screen.MAIN_MENU },
                        onStartMatchClick = { config ->
                            studyViewModel.startNewSession(config)
                            currentScreen = Screen.STUDY_SESSION
                        }
                    )
                    Screen.STUDY_SESSION -> StudySessionScreen(
                        viewModel = studyViewModel,
                        settingsRepository = settingsRepository,
                        onBackToMenu = { currentScreen = Screen.MAIN_MENU }
                    )
                    Screen.CREATE_CASE -> CreateCaseScreen(
                        viewModel = createViewModel,
                        onBackClick = { currentScreen = Screen.MAIN_MENU }
                    )
                    Screen.GET_READY_DECK -> GetReadyDeckScreen(
                        viewModel = getReadyDeckViewModel,
                        createCaseViewModel = createViewModel,
                        onBackClick = { currentScreen = Screen.MAIN_MENU },
                        onEditQuestionClick = { currentScreen = Screen.CREATE_CASE }
                    )
                    Screen.SETTINGS -> SettingsScreen(
                        viewModel = settingsViewModel,
                        onBackClick = { currentScreen = Screen.MAIN_MENU }
                    )
                    Screen.DECKS -> DecksScreen(
                        viewModel = decksViewModel,
                        onBackClick = { currentScreen = Screen.MAIN_MENU }
                    )
                }
            }
        }
    }
}

@Composable
fun MainMenuShaderBackground(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition()
    val time by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * kotlin.math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        )
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height
        if (width == 0f || height == 0f) return@Canvas

        // Draw deep base background color
        drawRect(color = DarkBgStart)

        // Glow Blob 1: Cyan Orbiting
        val x1 = width * (0.5f + 0.25f * kotlin.math.cos(time.toDouble()).toFloat())
        val y1 = height * (0.4f + 0.2f * kotlin.math.sin(time.toDouble() * 1.5).toFloat())
        val radius1 = width.coerceAtLeast(height) * 0.45f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(NeonCyan.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(x1, y1),
                radius = radius1
            ),
            center = Offset(x1, y1),
            radius = radius1
        )

        // Glow Blob 2: Magenta Orbiting
        val x2 = width * (0.5f + 0.25f * kotlin.math.sin(time.toDouble() * 1.2).toFloat())
        val y2 = height * (0.6f + 0.2f * kotlin.math.cos(time.toDouble()).toFloat())
        val radius2 = width.coerceAtLeast(height) * 0.5f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(NeonMagenta.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(x2, y2),
                radius = radius2
            ),
            center = Offset(x2, y2),
            radius = radius2
        )

        // Glow Blob 3: Neon Blue Floating
        val x3 = width * (0.3f + 0.15f * kotlin.math.cos(time.toDouble() * 0.8).toFloat())
        val y3 = height * (0.3f + 0.15f * kotlin.math.sin(time.toDouble() * 0.8).toFloat())
        val radius3 = width.coerceAtLeast(height) * 0.35f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(NeonBlue.copy(alpha = 0.18f), Color.Transparent),
                center = Offset(x3, y3),
                radius = radius3
            ),
            center = Offset(x3, y3),
            radius = radius3
        )

        // Floating particle shader overlay
        val particleCount = 18
        for (i in 0 until particleCount) {
            val px = width * ((i * 7 + time * 12) % 100) / 100f
            val py = height * (1f - ((i * 13 + time * 38) % 100) / 100f)
            val pRadius = 2.dp.toPx() + (i % 3) * 2.dp.toPx()
            val pAlpha = 0.04f + (i % 4) * 0.03f * (0.5f + 0.5f * kotlin.math.sin(time.toDouble() * 2.0 + i).toFloat())
            
            drawCircle(
                color = if (i % 2 == 0) NeonCyan.copy(alpha = pAlpha) else NeonMagenta.copy(alpha = pAlpha),
                center = Offset(px, py),
                radius = pRadius
            )
        }
    }
}

@Composable
fun MainMenuScreen(
    studyViewModel: StudyViewModel,
    onCreateCaseClick: () -> Unit,
    onStartSessionClick: () -> Unit,
    onGetReadyDeckClick: () -> Unit,
    onDecksClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val sessionState by studyViewModel.state.collectAsState()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight
        MainMenuShaderBackground()

        if (isLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Column: Logo, title, subtitle, stats card
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(70.dp)
                            .clip(CircleShape)
                            .background(Brush.radialGradient(colors = listOf(NeonCyan.copy(alpha = 0.2f), Color.Transparent)))
                            .border(2.dp, Brush.linearGradient(colors = listOf(NeonCyan, NeonMagenta)), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "G",
                            color = TextPrimary,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "GetReadyDeck",
                        style = AppTypography.titleLarge.copy(fontSize = 24.sp),
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "Interactive Gamified Prep Cards",
                        style = AppTypography.bodySmall,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Stats Card
                    GlassCard(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Session Stats",
                                color = NeonCyan,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceAround
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "${sessionState.cases.size}",
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp
                                    )
                                    Text(
                                        text = "Total cases",
                                        color = TextSecondary,
                                        fontSize = 10.sp
                                    )
                                }

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "${if (sessionState.cases.isEmpty()) 0 else (sessionState.score)}",
                                        color = CorrectGreen,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp
                                    )
                                    Text(
                                        text = "Last score",
                                        color = TextSecondary,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // Right Column: Navigation Actions
                Column(
                    modifier = Modifier
                        .weight(1.2f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Start Round
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(95.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(TranslucentCardBg)
                                .border(2.dp, Brush.linearGradient(colors = listOf(NeonCyan, NeonBlue)), RoundedCornerShape(20.dp))
                                .clickable(onClick = onStartSessionClick)
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Start Round",
                                    tint = NeonCyan,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Start Round",
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }

                        // Create Case
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(95.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(TranslucentCardBg)
                                .border(2.dp, Brush.linearGradient(colors = listOf(NeonMagenta, NeonBlue)), RoundedCornerShape(20.dp))
                                .clickable(onClick = onCreateCaseClick)
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Create Case",
                                    tint = NeonMagenta,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Create Case",
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }

                    // GetReadyDeck / Library Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(TranslucentCardBg)
                                .border(2.dp, Brush.linearGradient(colors = listOf(NeonCyan, NeonMagenta)), RoundedCornerShape(20.dp))
                                .clickable(onClick = onGetReadyDeckClick)
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.List,
                                    contentDescription = "GetReadyDeck",
                                    tint = NeonCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Library",
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(TranslucentCardBg)
                                .border(2.dp, Brush.linearGradient(colors = listOf(NeonCyan, NeonBlue)), RoundedCornerShape(20.dp))
                                .clickable(onClick = onDecksClick)
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Build,
                                    contentDescription = "Decks",
                                    tint = NeonCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Decks",
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // App Title / Logo Area
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .clip(CircleShape)
                        .background(Brush.radialGradient(colors = listOf(NeonCyan.copy(alpha = 0.2f), Color.Transparent)))
                        .border(2.dp, Brush.linearGradient(colors = listOf(NeonCyan, NeonMagenta)), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "G",
                        color = TextPrimary,
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "GetReadyDeck",
                    style = AppTypography.titleLarge.copy(fontSize = 32.sp),
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Interactive Gamified Prep Cards",
                    style = AppTypography.bodyMedium,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(48.dp))

                // Main Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Start Round
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(160.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(TranslucentCardBg)
                            .border(2.dp, Brush.linearGradient(colors = listOf(NeonCyan, NeonBlue)), RoundedCornerShape(24.dp))
                            .clickable(onClick = onStartSessionClick)
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Start Round",
                                tint = NeonCyan,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Start Round",
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        }
                    }

                    // Create Case
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(160.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(TranslucentCardBg)
                            .border(2.dp, Brush.linearGradient(colors = listOf(NeonMagenta, NeonBlue)), RoundedCornerShape(24.dp))
                            .clickable(onClick = onCreateCaseClick)
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Create Case",
                                tint = NeonMagenta,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Create Case",
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // GetReadyDeck / View Questions Button
                // GetReadyDeck / View Questions Button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(TranslucentCardBg)
                        .border(2.dp, Brush.linearGradient(colors = listOf(NeonCyan, NeonMagenta)), RoundedCornerShape(24.dp))
                        .clickable(onClick = onGetReadyDeckClick)
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.List,
                            contentDescription = "GetReadyDeck",
                            tint = NeonCyan,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "GetReadyDeck Library",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Configure Decks Button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(TranslucentCardBg)
                        .border(2.dp, Brush.linearGradient(colors = listOf(NeonCyan, NeonBlue)), RoundedCornerShape(24.dp))
                        .clickable(onClick = onDecksClick)
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Build,
                            contentDescription = "Configure Decks",
                            tint = NeonCyan,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Configure Decks",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                // Quick Stats Card
                GlassCard(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Session Stats",
                            color = NeonCyan,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                  Text(
                                      text = "${sessionState.cases.size}",
                                      color = TextPrimary,
                                      fontWeight = FontWeight.Bold,
                                      fontSize = 24.sp
                                  )
                                  Text(
                                      text = "Total cases",
                                      color = TextSecondary,
                                      fontSize = 12.sp
                                  )
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                  Text(
                                      text = "${if (sessionState.cases.isEmpty()) 0 else (sessionState.score)}",
                                      color = CorrectGreen,
                                      fontWeight = FontWeight.Bold,
                                      fontSize = 24.sp
                                  )
                                  Text(
                                      text = "Last score",
                                      color = TextSecondary,
                                      fontSize = 12.sp
                                  )
                            }
                        }
                    }
                }
            }
        }

        IconButton(
            onClick = onSettingsClick,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .safeDrawingPadding()
                .padding(16.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "Settings",
                tint = TextPrimary
            )
        }
    }
}

@Composable
fun StudySessionScreen(
    viewModel: StudyViewModel,
    settingsRepository: SettingsRepository,
    onBackToMenu: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val coroutineScope = rememberCoroutineScope()

    if (state.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = NeonCyan)
        }
        return
    }

    if (state.isSessionFinished) {
        SummaryScreen(state = state, onBackToMenu = onBackToMenu, onRestart = { viewModel.startNewSession() })
        return
    }

    if (state.isManualReviewing) {
        ManualReviewScreen(viewModel = viewModel, onBackToMenu = onBackToMenu)
        return
    }

    val currentCase = state.currentCase
    val totalCases = state.cases.size
    val currentIndex = state.currentIndex

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight

        val timeText = when (state.config.timerType) {
            TimerType.SESSION -> {
                val mins = state.sessionTimeRemaining / 60
                val secs = state.sessionTimeRemaining % 60
                "$mins:${secs.toString().padStart(2, '0')}"
            }
            TimerType.PER_CARD -> {
                if (state.isAtConfirmation) "" else "${state.cardTimeRemaining}s"
            }
            TimerType.NONE -> ""
        }

        val isLowTime = when (state.config.timerType) {
            TimerType.SESSION -> state.sessionTimeRemaining < 60
            TimerType.PER_CARD -> state.cardTimeRemaining <= 5
            TimerType.NONE -> false
        }

        if (isLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Left Column: Control Panel (Actions, Progress, Timer)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Header Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = onBackToMenu) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Exit", tint = TextSecondary)
                        }

                        IconButton(onClick = { viewModel.startNewSession(state.config) }) {
                            Icon(imageVector = Icons.Default.Refresh, contentDescription = "Restart", tint = TextSecondary)
                        }
                    }

                    // Progress info & Timer info
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (state.isAtConfirmation) "Confirm" else "${currentIndex + 1} / $totalCases",
                            color = TextSecondary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )

                        if (timeText.isNotEmpty()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = "Timer",
                                    tint = if (isLowTime) IncorrectRed else NeonCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = timeText,
                                    color = if (isLowTime) IncorrectRed else NeonCyan,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                            }
                        }
                    }

                    // Progress bar
                    val progress = if (totalCases > 0) (currentIndex.toFloat() / totalCases) else 0f
                    StudyProgressBar(progress = progress)

                    // Rollback button
                    if (currentIndex > 0) {
                        NeonButton(
                            text = "← Rollback",
                            onClick = {
                                viewModel.swipeLeft()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            borderColorStart = NeonMagenta,
                            borderColorEnd = NeonBlue
                        )
                    } else {
                        Spacer(modifier = Modifier.height(48.dp))
                    }
                }

                // Right Column: Swipeable Card Container
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(2.3f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    val widthPx = constraints.maxWidth.toFloat()
                    val offsetX = remember { Animatable(0f) }
                    var previousIndex by remember { mutableStateOf(currentIndex) }
                    var isReleased by remember { mutableStateOf(false) }
                    var releaseOffset by remember { mutableStateOf(0f) }

                    val triggerNext = { toRight: Boolean ->
                        coroutineScope.launch {
                            releaseOffset = kotlin.math.abs(offsetX.value)
                            isReleased = true
                            val targetX = if (toRight) widthPx else -widthPx
                            offsetX.animateTo(targetX, animationSpec = androidx.compose.animation.core.tween(durationMillis = 350))
                            viewModel.swipeRight()
                        }
                    }

                    LaunchedEffect(currentIndex) {
                        val isStep = kotlin.math.abs(currentIndex - previousIndex) == 1
                        isReleased = false
                        releaseOffset = 0f
                        if (currentIndex != previousIndex && isStep) {
                            if (currentIndex > previousIndex) {
                                offsetX.snapTo(0f)
                                previousIndex = currentIndex
                            } else {
                                offsetX.snapTo(-widthPx)
                                previousIndex = currentIndex
                                offsetX.animateTo(0f, animationSpec = androidx.compose.animation.core.tween(durationMillis = 350, easing = androidx.compose.animation.core.FastOutSlowInEasing))
                            }
                        } else {
                            offsetX.snapTo(0f)
                            previousIndex = currentIndex
                        }
                    }

                    // 1. Underneath Card
                    val nextIndex = currentIndex + 1
                    if (nextIndex < state.cases.size && !state.isAtConfirmation) {
                        val nextCase = state.cases[nextIndex]
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val isStep = kotlin.math.abs(currentIndex - previousIndex) == 1
                                    val currentProgress = when {
                                        currentIndex == previousIndex -> (kotlin.math.abs(offsetX.value) / widthPx).coerceIn(0f, 1f)
                                        currentIndex > previousIndex || !isStep -> 0f
                                        else -> 1f
                                    }
                                    val scale = 0.95f + (0.05f * currentProgress)
                                    val alpha = 0.8f + (0.2f * currentProgress)
                                    scaleX = scale
                                    scaleY = scale
                                    this.alpha = alpha
                                }
                        ) {
                            CaseCardContent(
                                case = nextCase,
                                state = state.copy(
                                    currentIndex = nextIndex,
                                    submittedCases = state.submittedCases - nextCase.id
                                ),
                                viewModel = viewModel,
                                settingsRepository = settingsRepository,
                                onNextClick = {}
                            )
                        }
                    } else if (currentIndex < state.cases.size && !state.isAtConfirmation) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val isStep = kotlin.math.abs(currentIndex - previousIndex) == 1
                                    val currentProgress = when {
                                        currentIndex == previousIndex -> (kotlin.math.abs(offsetX.value) / widthPx).coerceIn(0f, 1f)
                                        currentIndex > previousIndex || !isStep -> 0f
                                        else -> 1f
                                    }
                                    val scale = 0.95f + (0.05f * currentProgress)
                                    val alpha = 0.8f + (0.2f * currentProgress)
                                    scaleX = scale
                                    scaleY = scale
                                    this.alpha = alpha
                                }
                        ) {
                            ConfirmationCardContent(
                                onConfirm = {},
                                onSwipeBack = {}
                            )
                        }
                    }

                    // 2. Top Card
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val isStep = kotlin.math.abs(currentIndex - previousIndex) == 1
                                translationX = when {
                                    currentIndex == previousIndex -> offsetX.value
                                    currentIndex > previousIndex || !isStep -> 0f
                                    else -> -widthPx
                                }
                                rotationZ = when {
                                    currentIndex == previousIndex -> offsetX.value / 25f
                                    currentIndex > previousIndex || !isStep -> 0f
                                    else -> -widthPx / 25f
                                }
                                val absOffset = kotlin.math.abs(offsetX.value)
                                alpha = if (isReleased && currentIndex == previousIndex && absOffset >= releaseOffset && widthPx > releaseOffset) {
                                    val progress = (absOffset - releaseOffset) / (widthPx - releaseOffset)
                                    (1f - progress).coerceIn(0f, 1f)
                                } else {
                                    1f
                                }
                            }
                            .pointerInput(currentIndex) {
                                detectDragGestures(
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        coroutineScope.launch {
                                            offsetX.snapTo(offsetX.value + dragAmount.x)
                                        }
                                    },
                                    onDragEnd = {
                                        coroutineScope.launch {
                                            val threshold = widthPx * 0.3f
                                            if (offsetX.value > threshold) {
                                                triggerNext(true)
                                            } else if (offsetX.value < -threshold) {
                                                triggerNext(false)
                                            } else {
                                                offsetX.animateTo(0f)
                                            }
                                        }
                                    }
                                )
                            }
                    ) {
                        if (state.isAtConfirmation) {
                            ConfirmationCardContent(
                                onConfirm = { viewModel.confirmFinalization() },
                                onSwipeBack = { viewModel.swipeLeft() }
                            )
                        } else if (currentCase != null) {
                            CaseCardContent(
                                case = currentCase,
                                state = state,
                                viewModel = viewModel,
                                settingsRepository = settingsRepository,
                                onNextClick = { triggerNext(true) }
                            )
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onBackToMenu) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Exit", tint = TextSecondary)
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = if (state.isAtConfirmation) "Confirm" else "${currentIndex + 1} / $totalCases",
                            color = TextSecondary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        if (timeText.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(12.dp))
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Timer",
                                tint = if (isLowTime) IncorrectRed else NeonCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = timeText,
                                color = if (isLowTime) IncorrectRed else NeonCyan,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }

                    IconButton(onClick = { viewModel.startNewSession(state.config) }) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = "Restart", tint = TextSecondary)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                val progress = if (totalCases > 0) (currentIndex.toFloat() / totalCases) else 0f
                StudyProgressBar(progress = progress)

                Spacer(modifier = Modifier.height(24.dp))

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    val widthPx = constraints.maxWidth.toFloat()
                    val offsetX = remember { Animatable(0f) }
                    var previousIndex by remember { mutableStateOf(currentIndex) }
                    var isReleased by remember { mutableStateOf(false) }
                    var releaseOffset by remember { mutableStateOf(0f) }

                    val triggerNext = { toRight: Boolean ->
                        coroutineScope.launch {
                            releaseOffset = kotlin.math.abs(offsetX.value)
                            isReleased = true
                            val targetX = if (toRight) widthPx else -widthPx
                            offsetX.animateTo(targetX, animationSpec = androidx.compose.animation.core.tween(durationMillis = 350))
                            viewModel.swipeRight()
                        }
                    }

                    LaunchedEffect(currentIndex) {
                        val isStep = kotlin.math.abs(currentIndex - previousIndex) == 1
                        isReleased = false
                        releaseOffset = 0f
                        if (currentIndex != previousIndex && isStep) {
                            if (currentIndex > previousIndex) {
                                offsetX.snapTo(0f)
                                previousIndex = currentIndex
                            } else {
                                offsetX.snapTo(-widthPx)
                                previousIndex = currentIndex
                                offsetX.animateTo(0f, animationSpec = androidx.compose.animation.core.tween(durationMillis = 350, easing = androidx.compose.animation.core.FastOutSlowInEasing))
                            }
                        } else {
                            offsetX.snapTo(0f)
                            previousIndex = currentIndex
                        }
                    }

                    // 1. Underneath Card
                    val nextIndex = currentIndex + 1
                    if (nextIndex < state.cases.size && !state.isAtConfirmation) {
                        val nextCase = state.cases[nextIndex]
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val isStep = kotlin.math.abs(currentIndex - previousIndex) == 1
                                    val currentProgress = when {
                                        currentIndex == previousIndex -> (kotlin.math.abs(offsetX.value) / widthPx).coerceIn(0f, 1f)
                                        currentIndex > previousIndex || !isStep -> 0f
                                        else -> 1f
                                    }
                                    val scale = 0.95f + (0.05f * currentProgress)
                                    val alpha = 0.8f + (0.2f * currentProgress)
                                    scaleX = scale
                                    scaleY = scale
                                    this.alpha = alpha
                                }
                        ) {
                            CaseCardContent(
                                case = nextCase,
                                state = state.copy(
                                    currentIndex = nextIndex,
                                    submittedCases = state.submittedCases - nextCase.id
                                ),
                                viewModel = viewModel,
                                settingsRepository = settingsRepository,
                                onNextClick = {}
                            )
                        }
                    } else if (currentIndex < state.cases.size && !state.isAtConfirmation) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val isStep = kotlin.math.abs(currentIndex - previousIndex) == 1
                                    val currentProgress = when {
                                        currentIndex == previousIndex -> (kotlin.math.abs(offsetX.value) / widthPx).coerceIn(0f, 1f)
                                        currentIndex > previousIndex || !isStep -> 0f
                                        else -> 1f
                                    }
                                    val scale = 0.95f + (0.05f * currentProgress)
                                    val alpha = 0.8f + (0.2f * currentProgress)
                                    scaleX = scale
                                    scaleY = scale
                                    this.alpha = alpha
                                }
                        ) {
                            ConfirmationCardContent(
                                onConfirm = {},
                                onSwipeBack = {}
                            )
                        }
                    }

                    // 2. Top Card
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val isStep = kotlin.math.abs(currentIndex - previousIndex) == 1
                                translationX = when {
                                    currentIndex == previousIndex -> offsetX.value
                                    currentIndex > previousIndex || !isStep -> 0f
                                    else -> -widthPx
                                }
                                rotationZ = when {
                                    currentIndex == previousIndex -> offsetX.value / 25f
                                    currentIndex > previousIndex || !isStep -> 0f
                                    else -> -widthPx / 25f
                                }
                                val absOffset = kotlin.math.abs(offsetX.value)
                                alpha = if (isReleased && currentIndex == previousIndex && absOffset >= releaseOffset && widthPx > releaseOffset) {
                                    val progress = (absOffset - releaseOffset) / (widthPx - releaseOffset)
                                    (1f - progress).coerceIn(0f, 1f)
                                } else {
                                    1f
                                }
                            }
                            .pointerInput(currentIndex) {
                                detectDragGestures(
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        coroutineScope.launch {
                                            offsetX.snapTo(offsetX.value + dragAmount.x)
                                        }
                                    },
                                    onDragEnd = {
                                        coroutineScope.launch {
                                            val threshold = widthPx * 0.3f
                                            if (offsetX.value > threshold) {
                                                triggerNext(true)
                                            } else if (offsetX.value < -threshold) {
                                                triggerNext(false)
                                            } else {
                                                offsetX.animateTo(0f)
                                            }
                                        }
                                    }
                                )
                            }
                    ) {
                        if (state.isAtConfirmation) {
                            ConfirmationCardContent(
                                onConfirm = { viewModel.confirmFinalization() },
                                onSwipeBack = { viewModel.swipeLeft() }
                            )
                        } else if (currentCase != null) {
                            CaseCardContent(
                                case = currentCase,
                                state = state,
                                viewModel = viewModel,
                                settingsRepository = settingsRepository,
                                onNextClick = { triggerNext(true) }
                            )
                        }
                    }
                }
                if (currentIndex > 0) {
                    Spacer(modifier = Modifier.height(16.dp))
                    NeonButton(
                        text = "← Rollback Card",
                        onClick = {
                            viewModel.swipeLeft()
                        },
                        modifier = Modifier.fillMaxWidth(0.5f),
                        borderColorStart = NeonMagenta,
                        borderColorEnd = NeonBlue
                    )
                }
            }
        }
    }
}
@Composable
fun CaseCardContent(
    case: Case,
    state: StudySessionState,
    viewModel: StudyViewModel,
    settingsRepository: SettingsRepository,
    onNextClick: () -> Unit
) {
    val isSubmitted = state.submittedCases.contains(case.id)
    val isCorrect = state.gradedAnswers[case.id]
    val userAnswers = state.userSelections[case.id] ?: emptyList()
    val isEvaluationConfirmed = state.confirmedEvaluations.contains(case.id)

    val scrollState = rememberScrollState()

    LaunchedEffect(isEvaluationConfirmed) {
        if (isEvaluationConfirmed) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    val cardBorder = if (isSubmitted) {
        val isSelfEvaluated = case is SelfEvaluatedCase
        val isVoice = case is VoiceCase
        if ((isSelfEvaluated || isVoice) && state.config.revealAnswersImmediately && !isEvaluationConfirmed) {
            Color(0xFFFF9800) // Neutral Orange mode for pending grading self-evaluated/voice cards
        } else {
            if (isCorrect == true) CorrectGreen else IncorrectRed
        }
    } else TranslucentCardBorder

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight
        val cardPadding = if (isLandscape) 12.dp else 20.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(24.dp))
                .background(TranslucentCardBg)
                .border(1.dp, cardBorder, RoundedCornerShape(24.dp))
                .padding(cardPadding),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
            ) {
                // Case Title
                Text(
                    text = when (case) {
                        is MultipleChoiceCase -> "Multiple Choice"
                        is ImageChoiceCase -> "Image Option"
                        is FillInTheBlankCase -> "Fill in the Blank"
                        is SelfEvaluatedCase -> "Self Evaluated"
                        is VoiceCase -> "Voice Question"
                        else -> "Unknown Case"
                    },
                    color = NeonCyan,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )

                Spacer(modifier = Modifier.height(if (isLandscape) 8.dp else 16.dp))

                // Renderer Dispatcher
                CaseRenderer(
                    case = case,
                    userAnswers = userAnswers,
                    isSubmitted = isSubmitted,
                    isCorrect = isCorrect,
                    onAnswerChanged = { updatedAnswers ->
                        // Set selections directly
                        viewModel.selectMultipleChoiceOption(case.id, "", false) // dummy clear
                        // Set updated selections
                        updatedAnswers.forEachIndexed { idx, value ->
                            viewModel.selectMultipleChoiceOption(case.id, value, isMultiSelect = true)
                        }
                    },
                    viewModel = viewModel,
                    settingsRepository = settingsRepository,
                    isLandscape = isLandscape
                )

                Spacer(modifier = Modifier.height(if (isLandscape) 12.dp else 24.dp))

                // Action / Result Bar
                if (!isSubmitted) {
                    val hasSelection = when (case) {
                        is MultipleChoiceCase -> userAnswers.isNotEmpty()
                        is ImageChoiceCase -> userAnswers.isNotEmpty()
                        is FillInTheBlankCase -> userAnswers.all { it.isNotBlank() }
                        is SelfEvaluatedCase -> {
                            val expected = case.expectedAnswersCount
                            userAnswers.size == expected && userAnswers.all { it.isNotBlank() }
                        }
                        is VoiceCase -> {
                            val trans = state.transcribedTexts[case.id] ?: ""
                            trans.isNotBlank()
                        }
                        else -> false
                    }

                    NeonButton(
                        text = "Submit Answer",
                        enabled = hasSelection,
                        onClick = { viewModel.submitAnswer() },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    val isSelfEvaluated = case is SelfEvaluatedCase
                    val isVoice = case is VoiceCase
                    val isEvaluationConfirmed = state.confirmedEvaluations.contains(case.id)

                    if ((isSelfEvaluated || isVoice) && !isEvaluationConfirmed) {
                        val reviews = state.selfEvaluationReviews[case.id] ?: emptyList()
                        val expected = if (isSelfEvaluated) (case as SelfEvaluatedCase).expectedAnswersCount else 1
                        val isGradingComplete = reviews.size >= expected && reviews.take(expected).all { it != null }

                        NeonButton(
                            text = "Confirmar Calificación",
                            enabled = isGradingComplete,
                            onClick = { viewModel.confirmEvaluation(case.id) },
                            modifier = Modifier.fillMaxWidth(),
                            borderColorStart = NeonCyan,
                            borderColorEnd = NeonBlue
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isCorrect == true) CorrectGreenBg else IncorrectRedBg)
                                .padding(if (isLandscape) 10.dp else 16.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (isCorrect == true) Icons.Default.Check else Icons.Default.Close,
                                    contentDescription = null,
                                    tint = if (isCorrect == true) CorrectGreen else IncorrectRed
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isCorrect == true) "Correct!" else "Wrong Answer",
                                    color = if (isCorrect == true) CorrectGreen else IncorrectRed,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (isLandscape) 15.sp else 18.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = case.explanation,
                                style = if (isLandscape) AppTypography.bodySmall.copy(color = TextPrimary) else AppTypography.bodyMedium.copy(color = TextPrimary)
                            )
                        }

                        Spacer(modifier = Modifier.height(if (isLandscape) 8.dp else 16.dp))

                        val isLastCase = state.currentIndex == state.cases.size - 1
                        NeonButton(
                            text = if (isLastCase) "Finalize Session \u2192" else "Next Case \u2192",
                            onClick = onNextClick,
                            modifier = Modifier.fillMaxWidth(),
                            borderColorStart = NeonCyan,
                            borderColorEnd = NeonBlue
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CaseRenderer(
    case: Case,
    userAnswers: List<String>,
    isSubmitted: Boolean,
    isCorrect: Boolean?,
    onAnswerChanged: (List<String>) -> Unit,
    viewModel: StudyViewModel,
    settingsRepository: SettingsRepository,
    isLandscape: Boolean = false
) {
    when (case) {
        is MultipleChoiceCase -> {
            Text(
                text = case.question,
                style = AppTypography.titleLarge.copy(fontSize = if (isLandscape) 16.sp else 20.sp),
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(if (isLandscape) 10.dp else 20.dp))
            if (isLandscape) {
                val chunks = case.options.chunked((case.options.size + 1) / 2)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    chunks.forEach { columnOptions ->
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            columnOptions.forEach { option ->
                                val origIndex = case.options.indexOf(option)
                                val isSelected = userAnswers.contains(origIndex.toString())
                                val chipCorrectState = if (isSubmitted) {
                                    case.correctIndices.contains(origIndex)
                                } else null

                                SelectionChip(
                                    text = option,
                                    isSelected = isSelected,
                                    isCorrect = chipCorrectState,
                                    onClick = {
                                        if (!isSubmitted) {
                                            val isMulti = case.correctIndices.size > 1
                                            viewModel.selectMultipleChoiceOption(case.id, origIndex.toString(), isMulti)
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    case.options.forEachIndexed { index, option ->
                        val isSelected = userAnswers.contains(index.toString())
                        
                        // Highlight correct/incorrect indices when submitted
                        val chipCorrectState = if (isSubmitted) {
                            case.correctIndices.contains(index)
                        } else null

                        SelectionChip(
                            text = option,
                            isSelected = isSelected,
                            isCorrect = chipCorrectState,
                            onClick = {
                                if (!isSubmitted) {
                                    val isMulti = case.correctIndices.size > 1
                                    viewModel.selectMultipleChoiceOption(case.id, index.toString(), isMulti)
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
        is ImageChoiceCase -> {
            Text(
                text = case.question,
                style = AppTypography.titleLarge.copy(fontSize = if (isLandscape) 16.sp else 20.sp),
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(if (isLandscape) 10.dp else 20.dp))
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isNarrow = maxWidth < 500.dp && !isLandscape
                if (isNarrow) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        case.options.forEachIndexed { index, option ->
                            val isSelected = userAnswers.contains(index.toString())
                            val chipCorrectState = if (isSubmitted) {
                                case.correctIndices.contains(index)
                            } else null

                            SelectionChip(
                                text = option.label,
                                isSelected = isSelected,
                                isCorrect = chipCorrectState,
                                onClick = {
                                    if (!isSubmitted) {
                                        val isMulti = case.correctIndices.size > 1
                                        viewModel.selectMultipleChoiceOption(case.id, index.toString(), isMulti)
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(80.dp)
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        case.options.forEachIndexed { index, option ->
                            val isSelected = userAnswers.contains(index.toString())
                            val chipCorrectState = if (isSubmitted) {
                                case.correctIndices.contains(index)
                            } else null

                            SelectionChip(
                                text = option.label,
                                isSelected = isSelected,
                                isCorrect = chipCorrectState,
                                onClick = {
                                    if (!isSubmitted) {
                                        val isMulti = case.correctIndices.size > 1
                                        viewModel.selectMultipleChoiceOption(case.id, index.toString(), isMulti)
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(if (isLandscape) 80.dp else 100.dp)
                            )
                        }
                    }
                }
            }
        }
        is FillInTheBlankCase -> {
            // Fill in the blank dynamic renderer
            val splitText = case.textWithBlanks.split("[blank]")
            val totalBlanks = splitText.size - 1

            // Active blank input tracking
            var activeBlankIndex by remember { mutableStateOf(0) }

            // Ensure selections has spaces matching the blanks count
            val selections = remember(case.id, userAnswers) {
                if (userAnswers.size == totalBlanks) userAnswers else List(totalBlanks) { "" }
            }

            // Word text compilation
            Text(
                text = "Tap options below to fill the blanks in order:",
                color = TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(if (isLandscape) 6.dp else 12.dp))

            // Main Text block with fillable gaps
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.04f))
                    .padding(if (isLandscape) 10.dp else 16.dp),
                mainAxisSpacing = 8.dp,
                crossAxisSpacing = 8.dp
            ) {
                splitText.forEachIndexed { idx, text ->
                    if (text.isNotEmpty()) {
                        Text(
                            text = text,
                            style = if (isLandscape) AppTypography.bodyMedium else AppTypography.bodyLarge
                        )
                    }
                    if (idx < totalBlanks) {
                        val word = selections.getOrNull(idx) ?: ""
                        val isCorrectBlank = if (isSubmitted) {
                            case.correctAnswers.getOrNull(idx) == word
                        } else null

                        val borderColor = when {
                            isCorrectBlank == true -> CorrectGreen
                            isCorrectBlank == false -> IncorrectRed
                            activeBlankIndex == idx -> NeonCyan
                            else -> TranslucentCardBorder
                        }

                        val bg = when {
                            isCorrectBlank == true -> CorrectGreenBg
                            isCorrectBlank == false -> IncorrectRedBg
                            word.isNotEmpty() -> NeonCyan.copy(alpha = 0.1f)
                            else -> Color.Black.copy(alpha = 0.3f)
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(bg)
                                .border(1.5.dp, borderColor, RoundedCornerShape(8.dp))
                                .clickable(enabled = !isSubmitted) {
                                    activeBlankIndex = idx
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = word.ifEmpty { "_____" },
                                color = if (word.isNotEmpty()) TextPrimary else TextSecondary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (isLandscape) 12.dp else 24.dp))

            // Pool options
            if (!isSubmitted) {
                Text(text = "Word Pool Options:", color = TextSecondary, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(if (isLandscape) 6.dp else 10.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    mainAxisSpacing = 8.dp,
                    crossAxisSpacing = 8.dp
                ) {
                    case.options.forEach { word ->
                        val isUsed = selections.contains(word)

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isUsed) Color.Transparent else TranslucentCardBg)
                                .border(
                                    1.dp,
                                    if (isUsed) TranslucentCardBorder.copy(alpha = 0.3f) else TranslucentCardBorder,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable(enabled = !isUsed) {
                                    // Set word in active blank
                                    viewModel.selectFillInTheBlankWord(case.id, activeBlankIndex, word, totalBlanks)
                                    // Shift active blank to next empty index
                                    val nextEmpty = selections
                                        .toMutableList()
                                        .apply { set(activeBlankIndex, word) }
                                        .indexOfFirst { it.isEmpty() }
                                    if (nextEmpty != -1) {
                                        activeBlankIndex = nextEmpty
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = word,
                                color = if (isUsed) TextSecondary.copy(alpha = 0.4f) else TextPrimary,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(if (isLandscape) 6.dp else 12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = {
                            for (i in 0 until totalBlanks) {
                                viewModel.selectFillInTheBlankWord(case.id, i, "", totalBlanks)
                            }
                            activeBlankIndex = 0
                        }
                    ) {
                        Text("Clear Blanks", color = NeonMagenta, fontSize = 12.sp)
                    }
                }
            }
        }
        is UnknownCase -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = NeonMagenta,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "New Case Format",
                    style = AppTypography.titleLarge,
                    color = NeonMagenta
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = case.explanation,
                    textAlign = TextAlign.Center,
                    color = TextSecondary
                )
            }
        }
        is PlaceholderCase -> {
            Box(
                modifier = Modifier.fillMaxWidth().height(150.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = NeonCyan)
            }
        }
        is SelfEvaluatedCase -> {
            Text(
                text = case.question,
                style = AppTypography.titleLarge.copy(fontSize = if (isLandscape) 16.sp else 20.sp),
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(if (isLandscape) 8.dp else 16.dp))

            val expectedCount = case.expectedAnswersCount
            val selections = userAnswers.take(expectedCount) + List((expectedCount - userAnswers.size).coerceAtLeast(0)) { "" }

            Column(verticalArrangement = Arrangement.spacedBy(if (isLandscape) 8.dp else 12.dp)) {
                for (i in 0 until expectedCount) {
                    val currentVal = selections[i]
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Respuesta ${i + 1}:",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedTextField(
                            value = currentVal,
                            onValueChange = { newValue ->
                                if (!isSubmitted) {
                                    viewModel.updateSelfEvaluatedAnswer(case.id, i, newValue, expectedCount)
                                }
                            },
                            enabled = !isSubmitted,
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Escribe tu respuesta aquí...", color = TextSecondary.copy(alpha = 0.5f)) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = TranslucentCardBorder,
                                disabledBorderColor = TranslucentCardBorder.copy(alpha = 0.5f),
                                disabledTextColor = TextPrimary.copy(alpha = 0.8f),
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                        )
                    }
                }
            }

            // Inline solutions evaluation
            if (isSubmitted && viewModel.state.collectAsState().value.config.revealAnswersImmediately) {
                Spacer(modifier = Modifier.height(if (isLandscape) 10.dp else 20.dp))
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(TranslucentCardBorder))
                Spacer(modifier = Modifier.height(if (isLandscape) 8.dp else 16.dp))

                Text(
                    text = "Revisión de Respuestas",
                    color = NeonCyan,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Text(
                    text = "Compara lo que escribiste con las soluciones y califica cada una:",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(8.dp))

                val stateVal = viewModel.state.collectAsState().value
                val reviews = stateVal.selfEvaluationReviews[case.id] ?: List(expectedCount) { null }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (i in 0 until expectedCount) {
                        val answerText = selections[i]
                        val isChecked = if (i < reviews.size) reviews[i] else null
                        
                        val rowBg = when (isChecked) {
                            true -> CorrectGreen.copy(alpha = 0.1f)
                            false -> NeonMagenta.copy(alpha = 0.1f)
                            null -> Color.White.copy(alpha = 0.02f)
                        }
                        
                        val rowBorder = when (isChecked) {
                            true -> CorrectGreen.copy(alpha = 0.3f)
                            false -> NeonMagenta.copy(alpha = 0.3f)
                            null -> TranslucentCardBorder
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(rowBg)
                                .border(1.dp, rowBorder, RoundedCornerShape(10.dp))
                                .padding(if (isLandscape) 8.dp else 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Tu Respuesta ${i + 1}",
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (answerText.isBlank()) "(Vacío)" else answerText,
                                    color = TextPrimary,
                                    fontSize = 14.sp
                                )
                            }
                            
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isChecked == true) CorrectGreen else Color.White.copy(alpha = 0.05f))
                                        .clickable {
                                            viewModel.toggleSelfEvaluatedGrading(case.id, i, true, expectedCount)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("Correcta", color = if (isChecked == true) DarkBgStart else TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isChecked == false) NeonMagenta else Color.White.copy(alpha = 0.05f))
                                        .clickable {
                                            viewModel.toggleSelfEvaluatedGrading(case.id, i, false, expectedCount)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("Incorrecta", color = if (isChecked == false) TextPrimary else TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(if (isLandscape) 10.dp else 16.dp))
                Text(
                    text = "Respuestas Correctas Sugeridas:",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    case.solutions.forEach { solution ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("•", color = NeonCyan, fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 8.dp))
                            Text(text = solution, color = TextSecondary, fontSize = 13.sp)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
        is VoiceCase -> {
            Text(
                text = case.question,
                style = AppTypography.titleLarge.copy(fontSize = if (isLandscape) 16.sp else 20.sp),
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(if (isLandscape) 8.dp else 16.dp))

            val stateVal = viewModel.state.collectAsState().value
            val permHelper = remember { PermissionHelper() }
            
            LaunchedEffect(Unit) {
                viewModel.updateVoicePermissionState(permHelper.checkPermission())
            }

            if (stateVal.voicePermissionState != PermissionState.GRANTED) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(TranslucentCardBg)
                        .border(1.dp, TranslucentCardBorder, RoundedCornerShape(12.dp))
                        .padding(if (isLandscape) 10.dp else 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = NeonOrange,
                        modifier = Modifier.size(if (isLandscape) 32.dp else 48.dp)
                    )
                    Spacer(modifier = Modifier.height(if (isLandscape) 6.dp else 12.dp))
                    Text(
                        text = "Microphone Permission Required",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isLandscape) 14.sp else 16.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (stateVal.voicePermissionState == PermissionState.DENIED_PERMANENTLY) {
                            permHelper.instructions ?: "Access to the microphone is permanently denied. Please enable audio recording in your device settings."
                        } else {
                            "To practice explaining this question verbally, please authorize microphone access."
                        },
                        color = TextSecondary,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(if (isLandscape) 10.dp else 16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (stateVal.voicePermissionState == PermissionState.DENIED_PERMANENTLY) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(NeonCyan)
                                    .clickable { permHelper.openSettings() }
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text("Open Settings", color = DarkBgStart, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(NeonCyan)
                                    .clickable {
                                        permHelper.requestPermission { result ->
                                            viewModel.updateVoicePermissionState(result)
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text("Request Permission", color = DarkBgStart, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, TextSecondary, RoundedCornerShape(8.dp))
                                .clickable { viewModel.skipVoiceCase(case.id) }
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text("Skip Card", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            } else {
                if (isLandscape) {
                    when (stateVal.voiceRecordingState) {
                        VoiceRecordingState.IDLE -> {
                            val hasApiKey = remember { settingsRepository.getSettings().geminiApiKey.isNotBlank() }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1.5f)) {
                                    if (!hasApiKey) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(NeonOrange.copy(alpha = 0.05f))
                                                .border(1.dp, NeonOrange.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                                .padding(6.dp)
                                        ) {
                                            Text(
                                                text = "⚠️ Using simulated transcription. Configure your Gemini API Key in Settings to enable real Speech-to-Text.",
                                                color = NeonOrange,
                                                fontSize = 10.sp,
                                                lineHeight = 13.sp
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                    }
                                    Text(
                                        text = "Press the microphone button and start speaking your answer.",
                                        color = TextSecondary,
                                        fontSize = 12.sp
                                    )
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    val pulseAnim = rememberInfiniteTransition()
                                    val alpha by pulseAnim.animateFloat(
                                        initialValue = 0.4f,
                                        targetValue = 0.8f,
                                        animationSpec = infiniteRepeatable(
                                            animation = tween(1200, easing = LinearEasing),
                                            repeatMode = RepeatMode.Reverse
                                        )
                                    )

                                    Box(
                                        modifier = Modifier
                                            .size(60.dp)
                                            .clip(CircleShape)
                                            .background(NeonCyan.copy(alpha = alpha))
                                            .border(2.dp, NeonCyan, CircleShape)
                                            .clickable { viewModel.startVoiceRecording() },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = "Start Recording",
                                            tint = DarkBgStart,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text("Tap to Record", color = NeonCyan, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                            }
                        }
                        VoiceRecordingState.RECORDING -> {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1.5f),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    val minutes = stateVal.voiceRecordingDuration / 60
                                    val seconds = stateVal.voiceRecordingDuration % 60
                                    val durationText = "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"

                                    Text(
                                        text = "Recording Answer...",
                                        color = NeonOrange,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = durationText,
                                        style = AppTypography.titleLarge.copy(fontSize = 22.sp, color = TextPrimary),
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))

                                    Row(
                                        modifier = Modifier.height(24.dp),
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val infiniteTransition = rememberInfiniteTransition()
                                        val barCount = 10
                                        val ampFactor = 0.15f + stateVal.voiceRecordingAmplitude * 2.0f
                                        for (i in 0 until barCount) {
                                            val delayTime = i * 100
                                            val heightMultiplier by infiniteTransition.animateFloat(
                                                initialValue = 0.15f * ampFactor,
                                                targetValue = 1.0f * ampFactor,
                                                animationSpec = infiniteRepeatable(
                                                    animation = tween(durationMillis = 400 + (i % 3) * 150, delayMillis = delayTime, easing = LinearEasing),
                                                    repeatMode = RepeatMode.Reverse
                                                )
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .width(3.dp)
                                                    .height((20.dp * heightMultiplier).coerceAtMost(24.dp))
                                                    .clip(RoundedCornerShape(1.5.dp))
                                                    .background(NeonOrange)
                                            )
                                        }
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(60.dp)
                                            .clip(CircleShape)
                                            .background(NeonMagenta.copy(alpha = 0.3f))
                                            .border(2.dp, NeonMagenta, CircleShape)
                                            .clickable { viewModel.stopVoiceRecording() },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(NeonMagenta)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text("Tap to Stop", color = NeonMagenta, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                            }
                        }
                        VoiceRecordingState.TRANSCRIBING -> {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator(color = NeonCyan, modifier = Modifier.size(30.dp), strokeWidth = 3.dp)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Transcribing speech to text...",
                                    color = TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        VoiceRecordingState.STOPPED -> {
                            val transcription = stateVal.transcribedTexts[case.id] ?: ""
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Voice Transcription (Editable):",
                                    color = NeonCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = transcription,
                                    onValueChange = { newValue ->
                                        if (!isSubmitted) {
                                            viewModel.updateTranscribedText(case.id, newValue)
                                        }
                                    },
                                    enabled = !isSubmitted,
                                    modifier = Modifier.fillMaxWidth().height(80.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = NeonCyan,
                                        unfocusedBorderColor = TranslucentCardBorder,
                                        disabledBorderColor = TranslucentCardBorder.copy(alpha = 0.5f),
                                        disabledTextColor = TextPrimary.copy(alpha = 0.8f),
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary
                                    )
                                )

                                if (!isSubmitted) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .border(1.dp, TextSecondary, RoundedCornerShape(8.dp))
                                                .clickable { viewModel.retryVoiceRecording() }
                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text("Re-record", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }

                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(NeonCyan)
                                                .clickable { viewModel.submitAnswer() }
                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text("Save & Proceed", color = DarkBgStart, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    when (stateVal.voiceRecordingState) {
                        VoiceRecordingState.IDLE -> {
                            val hasApiKey = remember { settingsRepository.getSettings().geminiApiKey.isNotBlank() }
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (!hasApiKey) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 16.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(NeonOrange.copy(alpha = 0.05f))
                                            .border(1.dp, NeonOrange.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                            .padding(10.dp)
                                    ) {
                                        Text(
                                            text = "⚠️ Using simulated transcription. Configure your Gemini API Key in App Settings (Main Menu > Gear icon) to enable real Speech-to-Text.",
                                            color = NeonOrange,
                                            fontSize = 11.sp,
                                            lineHeight = 15.sp,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                                Text(
                                    text = "Press the microphone button and start speaking your answer.",
                                    color = TextSecondary,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(24.dp))
                                
                                val pulseAnim = rememberInfiniteTransition()
                                val alpha by pulseAnim.animateFloat(
                                    initialValue = 0.4f,
                                    targetValue = 0.8f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(1200, easing = LinearEasing),
                                        repeatMode = RepeatMode.Reverse
                                    )
                                )
                                
                                Box(
                                    modifier = Modifier
                                        .size(80.dp)
                                        .clip(CircleShape)
                                        .background(NeonCyan.copy(alpha = alpha))
                                        .border(2.dp, NeonCyan, CircleShape)
                                        .clickable { viewModel.startVoiceRecording() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Start Recording",
                                        tint = DarkBgStart,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Tap to Record", color = NeonCyan, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                        }
                        VoiceRecordingState.RECORDING -> {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                val minutes = stateVal.voiceRecordingDuration / 60
                                val seconds = stateVal.voiceRecordingDuration % 60
                                val durationText = "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
                                
                                Text(
                                    text = "Recording Answer...",
                                    color = NeonOrange,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = durationText,
                                    style = AppTypography.titleLarge.copy(fontSize = 32.sp, color = TextPrimary),
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(16.dp))

                                Row(
                                    modifier = Modifier.height(40.dp).padding(horizontal = 24.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val infiniteTransition = rememberInfiniteTransition()
                                    val barCount = 12
                                    val ampFactor = 0.15f + stateVal.voiceRecordingAmplitude * 2.0f
                                    for (i in 0 until barCount) {
                                        val delayTime = i * 100
                                        val heightMultiplier by infiniteTransition.animateFloat(
                                            initialValue = 0.15f * ampFactor,
                                            targetValue = 1.0f * ampFactor,
                                            animationSpec = infiniteRepeatable(
                                                animation = tween(durationMillis = 400 + (i % 3) * 150, delayMillis = delayTime, easing = LinearEasing),
                                                repeatMode = RepeatMode.Reverse
                                            )
                                        )
                                        Box(
                                            modifier = Modifier
                                                .width(4.dp)
                                                .height((35.dp * heightMultiplier).coerceAtMost(40.dp))
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(NeonOrange)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(24.dp))
                                
                                Box(
                                    modifier = Modifier
                                        .size(80.dp)
                                        .clip(CircleShape)
                                        .background(NeonMagenta.copy(alpha = 0.3f))
                                        .border(2.dp, NeonMagenta, CircleShape)
                                        .clickable { viewModel.stopVoiceRecording() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(NeonMagenta)
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Tap to Stop", color = NeonMagenta, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                        }
                        VoiceRecordingState.TRANSCRIBING -> {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator(color = NeonCyan)
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Transcribing speech to text...",
                                    color = TextSecondary,
                                    fontSize = 13.sp
                                )
                            }
                        }
                        VoiceRecordingState.STOPPED -> {
                            val transcription = stateVal.transcribedTexts[case.id] ?: ""
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Voice Transcription (Editable):",
                                    color = NeonCyan,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = transcription,
                                    onValueChange = { newValue ->
                                        if (!isSubmitted) {
                                            viewModel.updateTranscribedText(case.id, newValue)
                                        }
                                    },
                                    enabled = !isSubmitted,
                                    modifier = Modifier.fillMaxWidth().height(120.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = NeonCyan,
                                        unfocusedBorderColor = TranslucentCardBorder,
                                        disabledBorderColor = TranslucentCardBorder.copy(alpha = 0.5f),
                                        disabledTextColor = TextPrimary.copy(alpha = 0.8f),
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary
                                    )
                                )

                                if (!isSubmitted) {
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .border(1.dp, TextSecondary, RoundedCornerShape(8.dp))
                                                .clickable { viewModel.retryVoiceRecording() }
                                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                        ) {
                                            Text("Re-record", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }
                                        
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(NeonCyan)
                                                .clickable { viewModel.submitAnswer() }
                                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                        ) {
                                            Text("Save & Proceed", color = DarkBgStart, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isSubmitted && stateVal.config.revealAnswersImmediately) {
                Spacer(modifier = Modifier.height(if (isLandscape) 12.dp else 24.dp))
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(TranslucentCardBorder))
                Spacer(modifier = Modifier.height(if (isLandscape) 8.dp else 16.dp))

                Text(
                    text = "Suggested Solution Explanation:",
                    color = NeonCyan,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isLandscape) 12.sp else 14.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = case.solution,
                    color = TextPrimary,
                    fontSize = if (isLandscape) 12.sp else 14.sp
                )
                Spacer(modifier = Modifier.height(if (isLandscape) 10.dp else 20.dp))
                
                val reviews = stateVal.selfEvaluationReviews[case.id] ?: emptyList()
                val isChecked = reviews.firstOrNull()

                val boxBg = when (isChecked) {
                    true -> CorrectGreen.copy(alpha = 0.1f)
                    false -> NeonMagenta.copy(alpha = 0.1f)
                    null -> Color.White.copy(alpha = 0.02f)
                }

                val boxBorder = when (isChecked) {
                    true -> CorrectGreen.copy(alpha = 0.3f)
                    false -> NeonMagenta.copy(alpha = 0.3f)
                    null -> TranslucentCardBorder
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(boxBg)
                        .border(1.dp, boxBorder, RoundedCornerShape(12.dp))
                        .padding(if (isLandscape) 10.dp else 16.dp)
                ) {
                    Text(
                        text = "Grade your verbal explanation:",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(if (isLandscape) 8.dp else 12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isChecked == true) CorrectGreen else Color.White.copy(alpha = 0.05f))
                                .clickable { viewModel.toggleVoiceCaseGrading(case.id, true) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Correcta", color = if (isChecked == true) DarkBgStart else TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                        
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isChecked == false) NeonMagenta else Color.White.copy(alpha = 0.05f))
                                .clickable { viewModel.toggleVoiceCaseGrading(case.id, false) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Incorrecta", color = if (isChecked == false) TextPrimary else TextSecondary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(if (isLandscape) 12.dp else 24.dp))
            }
        }
    }
}

@Composable
fun ConfirmationCardContent(
    onConfirm: () -> Unit,
    onSwipeBack: () -> Unit
) {
    NeonBorderCard(
        modifier = Modifier.fillMaxSize(),
        activeColorStart = NeonCyan,
        activeColorEnd = NeonMagenta
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = NeonCyan,
                modifier = Modifier
                    .size(64.dp)
                    .border(2.dp, NeonCyan, CircleShape)
                    .padding(8.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Session Complete!",
                style = AppTypography.titleLarge.copy(fontSize = 24.sp),
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "You have answered all questions. Ready to calculate your score and view the results summary?",
                style = AppTypography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(36.dp))

            NeonButton(
                text = "See Results Summary",
                onClick = onConfirm,
                modifier = Modifier.fillMaxWidth(),
                borderColorStart = NeonCyan,
                borderColorEnd = NeonMagenta
            )

            Spacer(modifier = Modifier.height(16.dp))

            TextButton(onClick = onSwipeBack) {
                Text(
                    text = "\u2190 Click to Review Questions",
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
fun SummaryScreen(
    state: StudySessionState,
    onBackToMenu: () -> Unit,
    onRestart: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight

        if (isLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                // Left Column: Results summary, Score, Breakdowns, Actions
                Column(
                    modifier = Modifier
                        .weight(1.1f)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Results Summary",
                        style = AppTypography.titleLarge.copy(fontSize = 24.sp),
                        fontWeight = FontWeight.Black
                    )

                    if (state.isTimeUp) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(IncorrectRedBg)
                                .border(1.dp, IncorrectRed, RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "TIME EXPIRED",
                                color = IncorrectRed,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }

                    // Circular Score display (smaller in landscape)
                    Box(
                        modifier = Modifier
                            .size(120.dp)
                            .clip(CircleShape)
                            .background(TranslucentCardBg)
                            .border(3.dp, Brush.linearGradient(colors = listOf(NeonCyan, NeonMagenta)), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${state.correctCount} / ${state.cases.size}",
                                color = TextPrimary,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "Score",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }

                    if (!state.isTimeUp) {
                        val elapsedMins = state.sessionTimeElapsed / 60
                        val elapsedSecs = state.sessionTimeElapsed % 60
                        val timeString = if (elapsedMins > 0) {
                            "$elapsedMins m $elapsedSecs s"
                        } else {
                            "$elapsedSecs s"
                        }
                        Text(
                            text = "Total Time: $timeString",
                            color = NeonCyan,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Breakdowns
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Correct Card
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.04f))
                                .border(1.dp, CorrectGreen.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(text = "${state.correctCount}", color = CorrectGreen, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text(text = "Correct", color = TextSecondary, fontSize = 10.sp)
                            }
                        }

                        // Wrong Card
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.04f))
                                .border(1.dp, IncorrectRed.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(text = "${state.wrongCount}", color = IncorrectRed, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text(text = "Wrong", color = TextSecondary, fontSize = 10.sp)
                            }
                        }

                        // Skipped Card
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.04f))
                                .border(1.dp, TranslucentCardBorder, RoundedCornerShape(12.dp))
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(text = "${state.skippedCount}", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text(text = "Skipped", color = TextSecondary, fontSize = 10.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    NeonButton(
                        text = "Back to Menu",
                        onClick = onBackToMenu,
                        modifier = Modifier.fillMaxWidth()
                    )

                    TextButton(onClick = onRestart) {
                        Text(text = "Start Another Session", color = NeonCyan, fontWeight = FontWeight.Bold)
                    }
                }

                // Right Column: Review list
                Column(
                    modifier = Modifier
                        .weight(1.3f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Review Answers",
                        style = AppTypography.titleLarge.copy(fontSize = 20.sp),
                        fontWeight = FontWeight.Bold
                    )

                    state.cases.forEachIndexed { index, case ->
                        val userAnswers = state.userSelections[case.id] ?: emptyList()
                        val isCorrect = state.gradedAnswers[case.id]
                        val isSkipped = state.skippedCases.contains(case.id)
                        val reviews = state.selfEvaluationReviews[case.id] ?: emptyList()
                        ReviewCaseItem(
                            index = index,
                            case = case,
                            userAnswers = userAnswers,
                            isCorrect = isCorrect,
                            isSkipped = isSkipped,
                            reviews = reviews
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Results Summary",
                    style = AppTypography.titleLarge.copy(fontSize = 30.sp),
                    fontWeight = FontWeight.Black
                )

                if (state.isTimeUp) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(IncorrectRedBg)
                            .border(1.dp, IncorrectRed, RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "TIME EXPIRED",
                            color = IncorrectRed,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                // Circular Score display
                Box(
                    modifier = Modifier
                        .size(160.dp)
                        .clip(CircleShape)
                        .background(TranslucentCardBg)
                        .border(4.dp, Brush.linearGradient(colors = listOf(NeonCyan, NeonMagenta)), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${state.correctCount} / ${state.cases.size}",
                            color = TextPrimary,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "Score",
                            color = TextSecondary,
                            fontSize = 14.sp
                        )
                    }
                }

                if (!state.isTimeUp) {
                    val elapsedMins = state.sessionTimeElapsed / 60
                    val elapsedSecs = state.sessionTimeElapsed % 60
                    val timeString = if (elapsedMins > 0) {
                        "$elapsedMins m $elapsedSecs s"
                    } else {
                        "$elapsedSecs s"
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Total Time: $timeString",
                        color = NeonCyan,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(40.dp))

                // Breakdowns
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Correct Card
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.04f))
                            .border(1.dp, CorrectGreen.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = "${state.correctCount}", color = CorrectGreen, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            Text(text = "Correct", color = TextSecondary, fontSize = 12.sp)
                        }
                    }

                    // Wrong Card
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.04f))
                            .border(1.dp, IncorrectRed.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = "${state.wrongCount}", color = IncorrectRed, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            Text(text = "Wrong", color = TextSecondary, fontSize = 12.sp)
                        }
                    }

                    // Skipped Card
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.04f))
                            .border(1.dp, TranslucentCardBorder, RoundedCornerShape(16.dp))
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = "${state.skippedCount}", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            Text(text = "Skipped", color = TextSecondary, fontSize = 12.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(48.dp))

                NeonButton(
                    text = "Back to Menu",
                    onClick = onBackToMenu,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                TextButton(onClick = onRestart) {
                    Text(text = "Start Another Session", color = NeonCyan, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(32.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(TranslucentCardBorder)
                )

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Review Answers",
                    style = AppTypography.titleLarge.copy(fontSize = 22.sp),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Start)
                )

                Spacer(modifier = Modifier.height(16.dp))

                state.cases.forEachIndexed { index, case ->
                    val userAnswers = state.userSelections[case.id] ?: emptyList()
                    val isCorrect = state.gradedAnswers[case.id]
                    val isSkipped = state.skippedCases.contains(case.id)
                    val reviews = state.selfEvaluationReviews[case.id] ?: emptyList()
                    ReviewCaseItem(
                        index = index,
                        case = case,
                        userAnswers = userAnswers,
                        isCorrect = isCorrect,
                        isSkipped = isSkipped,
                        reviews = reviews
                    )
                }
            }
        }
    }
}

@Composable
fun ReviewCaseItem(
    index: Int,
    case: Case,
    userAnswers: List<String>,
    isCorrect: Boolean?,
    isSkipped: Boolean,
    reviews: List<Boolean?> = emptyList()
) {
    val statusColor = when {
        isSkipped -> TextSecondary
        isCorrect == true -> CorrectGreen
        else -> IncorrectRed
    }
    val statusText = when {
        isSkipped -> "Skipped"
        isCorrect == true -> "Correct"
        else -> "Incorrect"
    }
    val statusBg = when {
        isSkipped -> Color.White.copy(alpha = 0.05f)
        isCorrect == true -> CorrectGreenBg
        else -> IncorrectRedBg
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        borderColor = statusColor.copy(alpha = 0.4f)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Case ${index + 1}: ${when (case.type) {
                        "multiple_choice" -> "Choice"
                        "image_choice" -> "Image Option"
                        "fill_in_the_blank" -> "Fill in Blank"
                        "self_evaluated" -> "Autoevaluación"
                        else -> "Unknown"
                    }}",
                    color = NeonCyan,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(statusBg)
                        .border(1.dp, statusColor.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = statusText,
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Question Text
            val questionText = when (case) {
                is MultipleChoiceCase -> case.question
                is ImageChoiceCase -> case.question
                is FillInTheBlankCase -> case.textWithBlanks
                is SelfEvaluatedCase -> case.question
                is VoiceCase -> case.question
                else -> ""
            }
            Text(
                text = questionText,
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Answers Comparison
            when (case) {
                is MultipleChoiceCase -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        case.options.forEachIndexed { optIdx, optText ->
                            val optIdxStr = optIdx.toString()
                            val userSelected = userAnswers.contains(optIdxStr)
                            val isOptCorrect = case.correctIndices.contains(optIdx)

                            val borderCol = when {
                                isOptCorrect -> CorrectGreen.copy(alpha = 0.6f)
                                userSelected && !isOptCorrect -> IncorrectRed.copy(alpha = 0.6f)
                                else -> TranslucentCardBorder
                            }

                            val bgCol = when {
                                isOptCorrect -> CorrectGreenBg
                                userSelected && !isOptCorrect -> IncorrectRedBg
                                else -> Color.Transparent
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(bgCol)
                                    .border(1.dp, borderCol, RoundedCornerShape(8.dp))
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isOptCorrect || userSelected) {
                                    Icon(
                                        imageVector = if (isOptCorrect) Icons.Default.Check else Icons.Default.Close,
                                        contentDescription = null,
                                        tint = if (isOptCorrect) CorrectGreen else IncorrectRed,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .border(1.dp, TranslucentCardBorder, CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Text(
                                    text = optText,
                                    color = if (isOptCorrect) CorrectGreen else if (userSelected) IncorrectRed else TextPrimary,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
                is ImageChoiceCase -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        case.options.forEachIndexed { optIdx, optText ->
                            val optIdxStr = optIdx.toString()
                            val userSelected = userAnswers.contains(optIdxStr)
                            val isOptCorrect = case.correctIndices.contains(optIdx)

                            val borderCol = when {
                                isOptCorrect -> CorrectGreen.copy(alpha = 0.6f)
                                userSelected && !isOptCorrect -> IncorrectRed.copy(alpha = 0.6f)
                                else -> TranslucentCardBorder
                            }

                            val bgCol = when {
                                isOptCorrect -> CorrectGreenBg
                                userSelected && !isOptCorrect -> IncorrectRedBg
                                else -> Color.Transparent
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(bgCol)
                                    .border(1.dp, borderCol, RoundedCornerShape(8.dp))
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Option ${optIdx + 1} (${optText})",
                                    color = if (isOptCorrect) CorrectGreen else if (userSelected) IncorrectRed else TextPrimary,
                                    fontSize = 14.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isOptCorrect) {
                                    Text("Correct", color = CorrectGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                } else if (userSelected) {
                                    Text("Your Selection", color = IncorrectRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                is FillInTheBlankCase -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Your Answer: " + userAnswers.joinToString(", ") { if (it.isBlank()) "[Blank]" else it },
                            color = statusColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Correct Answer: " + case.correctAnswers.joinToString(", "),
                            color = CorrectGreen,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                is SelfEvaluatedCase -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Tus Respuestas Evaluadas:",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        for (i in 0 until case.expectedAnswersCount) {
                            val answerText = if (i < userAnswers.size) userAnswers[i] else ""
                            val isFieldCorrect = if (i < reviews.size) (reviews[i] == true) else false
                            val itemColor = if (isFieldCorrect) CorrectGreen else IncorrectRed
                            val itemBg = if (isFieldCorrect) CorrectGreenBg else IncorrectRedBg

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(itemBg)
                                    .border(1.dp, itemColor.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        imageVector = if (isFieldCorrect) Icons.Default.Check else Icons.Default.Close,
                                        contentDescription = null,
                                        tint = itemColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Tu Respuesta ${i + 1}: ${if (answerText.isBlank()) "[Vacía]" else answerText}",
                                        color = TextPrimary,
                                        fontSize = 14.sp
                                    )
                                }
                                Text(
                                    text = if (isFieldCorrect) "Correcta" else "Incorrecta",
                                    color = itemColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                is VoiceCase -> {
                    val transcription = userAnswers.firstOrNull() ?: ""
                    val isChecked = isCorrect == true
                    val itemColor = if (isChecked) CorrectGreen else IncorrectRed
                    val itemBg = if (isChecked) CorrectGreenBg else IncorrectRedBg

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Tu Respuesta de Voz Transcrita:",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(itemBg)
                                .border(1.dp, itemColor.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = if (isChecked) Icons.Default.Check else Icons.Default.Close,
                                    contentDescription = null,
                                    tint = itemColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (transcription.isBlank()) "[Sin grabación/Vacía]" else transcription,
                                    color = TextPrimary,
                                    fontSize = 14.sp
                                )
                            }
                            Text(
                                text = if (isChecked) "Correcta" else "Incorrecta",
                                color = itemColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                else -> {}
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Explanation
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.02f))
                    .padding(12.dp)
            ) {
                Column {
                    Text(
                        text = "Explanation:",
                        color = NeonCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = case.explanation,
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

@Composable
fun CaseTypeEditor(
    state: CreateCaseState,
    viewModel: CreateCaseViewModel
) {
    if (state.caseType == CaseType.FILL_IN_THE_BLANK) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Template Text (Use '[blank]' where inputs should go)",
                color = TextSecondary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                value = state.textWithBlanks,
                onValueChange = { viewModel.updateTextWithBlanks(it) },
                placeholder = { Text("e.g. Kotlin is a [blank] language.") },
                modifier = Modifier.fillMaxWidth(),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = TranslucentCardBg,
                    unfocusedContainerColor = TranslucentCardBg,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )

            // Fill correct answers in order
            if (state.correctAnswers.isNotEmpty()) {
                Text(
                    text = "Correct Answers (Fill order matching '[blank]')",
                    color = TextSecondary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                state.correctAnswers.forEachIndexed { index, answer ->
                    OutlinedTextField(
                        value = answer,
                        onValueChange = { viewModel.updateCorrectAnswer(index, it) },
                        placeholder = { Text("Blank #${index + 1} Answer") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = TranslucentCardBg,
                            unfocusedContainerColor = TranslucentCardBg,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                }
            }

            // Word Pool Editor
            Text(
                text = "Distractor Words Pool (Triggers/Hints)",
                color = TextSecondary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            state.wordPool.forEachIndexed { index, poolWord ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = poolWord,
                        onValueChange = { viewModel.updateWordPoolOption(index, it) },
                        placeholder = { Text("Wrong option #${index + 1}") },
                        modifier = Modifier.weight(1f),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = TranslucentCardBg,
                            unfocusedContainerColor = TranslucentCardBg,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                    IconButton(onClick = { viewModel.removeWordPoolOption(index) }) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Remove", tint = IncorrectRed)
                    }
                }
            }
            TextButton(onClick = { viewModel.addWordPoolOption() }) {
                Text("+ Add Distractor", color = NeonCyan, fontWeight = FontWeight.Bold)
            }
        }
    } else if (state.caseType == CaseType.SELF_EVALUATED) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Question / Scenario Text",
                color = TextSecondary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                value = state.questionText,
                onValueChange = { viewModel.updateQuestionText(it) },
                placeholder = { Text("e.g. Menciona 3 características de una kotlin coroutina") },
                modifier = Modifier.fillMaxWidth(),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = TranslucentCardBg,
                    unfocusedContainerColor = TranslucentCardBg,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )

            // Expected Answers Count selector
            Text(
                text = "Cantidad de Respuestas Requeridas (${state.expectedAnswersCount})",
                color = TextSecondary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (c in 1..5) {
                    val isSelected = state.expectedAnswersCount == c
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) NeonCyan.copy(alpha = 0.2f) else TranslucentCardBg)
                            .border(1.5.dp, if (isSelected) NeonCyan else TranslucentCardBorder, RoundedCornerShape(8.dp))
                            .clickable { viewModel.updateExpectedAnswersCount(c) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "$c", color = if (isSelected) TextPrimary else TextSecondary, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Solutions list
            Text(
                text = "Respuestas Correctas Sugeridas (Las soluciones correctas oficiales)",
                color = TextSecondary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            state.options.forEachIndexed { index, option ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "•",
                        color = NeonCyan,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    OutlinedTextField(
                        value = option,
                        onValueChange = { viewModel.updateOptionText(index, it) },
                        placeholder = { Text("Solución #${index + 1}") },
                        modifier = Modifier.weight(1f),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = TranslucentCardBg,
                            unfocusedContainerColor = TranslucentCardBg,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                    IconButton(onClick = { viewModel.removeOption(index) }) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Remove", tint = IncorrectRed)
                    }
                }
            }
            TextButton(onClick = { viewModel.addOption() }) {
                Text("+ Añadir Solución", color = NeonCyan, fontWeight = FontWeight.Bold)
            }
        }
    } else if (state.caseType == CaseType.VOICE) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Question / Scenario (To practice speaking)",
                color = TextSecondary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                value = state.questionText,
                onValueChange = { viewModel.updateQuestionText(it) },
                placeholder = { Text("e.g. Explain how zygote process works in Android.") },
                modifier = Modifier.fillMaxWidth(),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = TranslucentCardBg,
                    unfocusedContainerColor = TranslucentCardBg,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )

            Text(
                text = "Official Solution Explanation (For grading reference)",
                color = TextSecondary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                value = state.voiceSolution,
                onValueChange = { viewModel.updateVoiceSolution(it) },
                placeholder = { Text("Write the correct detailed explanation here...") },
                modifier = Modifier.fillMaxWidth().height(120.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = TranslucentCardBg,
                    unfocusedContainerColor = TranslucentCardBg,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Question / Scenario Text",
                color = TextSecondary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                value = state.questionText,
                onValueChange = { viewModel.updateQuestionText(it) },
                placeholder = { Text("e.g. Which of the following is correct?") },
                modifier = Modifier.fillMaxWidth(),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = TranslucentCardBg,
                    unfocusedContainerColor = TranslucentCardBg,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )

            // List options editor
            Text(
                text = "Options (Check bubble to mark correct)",
                color = TextSecondary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            state.options.forEachIndexed { index, option ->
                val isCorrect = state.correctIndices.contains(index)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Checkbox indicator
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(if (isCorrect) CorrectGreen else Color.Transparent)
                            .border(1.5.dp, if (isCorrect) CorrectGreen else TranslucentCardBorder, CircleShape)
                            .clickable { viewModel.toggleCorrectIndex(index) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isCorrect) {
                            Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(14.dp))
                        }
                    }

                    OutlinedTextField(
                        value = option,
                        onValueChange = { viewModel.updateOptionText(index, it) },
                        placeholder = { Text("Option text #${index + 1}") },
                        modifier = Modifier.weight(1f),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = TranslucentCardBg,
                            unfocusedContainerColor = TranslucentCardBg,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )

                    IconButton(onClick = { viewModel.removeOption(index) }) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Remove", tint = IncorrectRed)
                    }
                }
            }

            TextButton(onClick = { viewModel.addOption() }) {
                Text("+ Add Option", color = NeonCyan, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun CreateCaseScreen(
    viewModel: CreateCaseViewModel,
    onBackClick: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val scrollState = rememberScrollState()

    LaunchedEffect(Unit) {
        viewModel.loadExistingCategories()
    }

    // Handle Toast-like notifications for Save Results
    LaunchedEffect(state.saveResult) {
        if (state.saveResult is SaveCaseResult.Success) {
            // Reset state
            viewModel.resetSaveResult()
            onBackClick()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(if (isLandscape) 12.dp else 24.dp)
        ) {
            // Screen Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick) {
                    Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (state.editingQuestionId != null) "Edit Question" else "Create New Case",
                    style = AppTypography.titleLarge.copy(fontSize = 22.sp),
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(if (isLandscape) 8.dp else 16.dp))

            if (isLandscape) {
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Left Column (Scrollable): Global configuration parameters
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // 1. Default Representation Type Selection
                        Text(text = "Default Presentation", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CaseType.values().forEach { type ->
                                if (type == CaseType.IMAGE_CHOICE) return@forEach
                                val isDefault = state.defaultType == type
                                val label = when (type) {
                                    CaseType.MULTIPLE_CHOICE -> "Choice"
                                    CaseType.IMAGE_CHOICE -> "Image Option"
                                    CaseType.FILL_IN_THE_BLANK -> "Fill Blank"
                                    CaseType.SELF_EVALUATED -> "Autoevaluación"
                                    CaseType.VOICE -> "Voz"
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isDefault) NeonCyan.copy(alpha = 0.2f) else TranslucentCardBg)
                                        .border(1.5.dp, if (isDefault) NeonCyan else TranslucentCardBorder, RoundedCornerShape(12.dp))
                                        .clickable { viewModel.updateDefaultType(type) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    RadioButton(
                                        selected = isDefault,
                                        onClick = { viewModel.updateDefaultType(type) },
                                        colors = RadioButtonDefaults.colors(
                                            selectedColor = NeonCyan,
                                            unselectedColor = TextSecondary
                                        ),
                                        modifier = Modifier.scale(0.8f).padding(end = 4.dp)
                                    )
                                    Text(
                                        text = label,
                                        color = if (isDefault) TextPrimary else TextSecondary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }

                        // 2. Configure Formats Selection (Tabs)
                        Text(text = "Configure & Enable Variants", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CaseType.values().forEach { type ->
                                if (type == CaseType.IMAGE_CHOICE) return@forEach
                                val isSelected = state.activeTab == type
                                val isEnabled = state.enabledVariants.contains(type)
                                val isDefault = state.defaultType == type
                                val label = when (type) {
                                    CaseType.MULTIPLE_CHOICE -> "Choice"
                                    CaseType.IMAGE_CHOICE -> "Image Option"
                                    CaseType.FILL_IN_THE_BLANK -> "Fill Blank"
                                    CaseType.SELF_EVALUATED -> "Autoevaluación"
                                    CaseType.VOICE -> "Voz"
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) NeonCyan.copy(alpha = 0.2f) else TranslucentCardBg)
                                        .border(1.5.dp, if (isSelected) NeonCyan else if (isEnabled) NeonMagenta else TranslucentCardBorder, RoundedCornerShape(12.dp))
                                        .clickable { viewModel.updateCaseType(type) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Checkbox(
                                        checked = isEnabled,
                                        onCheckedChange = { viewModel.toggleVariantEnabled(type) },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = NeonMagenta,
                                            uncheckedColor = TextSecondary
                                        ),
                                        modifier = Modifier.scale(0.8f).padding(end = 4.dp)
                                    )
                                    Text(
                                        text = label + (if (isDefault) " (Default)" else ""),
                                        color = if (isSelected) TextPrimary else if (isEnabled) NeonMagenta else TextSecondary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }

                        // Error Display
                        if (state.saveResult is SaveCaseResult.Error) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(IncorrectRedBg)
                                    .border(1.dp, IncorrectRed, RoundedCornerShape(12.dp))
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = (state.saveResult as SaveCaseResult.Error).message,
                                    color = IncorrectRed,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        // Category
                        Text(text = "Category (optional)", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = state.category,
                            onValueChange = { viewModel.updateCategory(it) },
                            placeholder = { Text("Unassigned") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = TranslucentCardBg,
                                unfocusedContainerColor = TranslucentCardBg,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                        )

                        // Select from existing categories
                        if (state.existingCategories.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                state.existingCategories.forEach { category ->
                                    val isSelected = state.category.trim().equals(category.trim(), ignoreCase = true)
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSelected) NeonCyan.copy(alpha = 0.2f) else TranslucentCardBg)
                                            .border(1.dp, if (isSelected) NeonCyan else TranslucentCardBorder, RoundedCornerShape(8.dp))
                                            .clickable { viewModel.updateCategory(category) }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = category,
                                            color = if (isSelected) TextPrimary else TextSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        // Time limit per card (optional)
                        Text(text = "Time Limit per Card (seconds, optional)", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = state.timerSecondsText,
                            onValueChange = { viewModel.updateTimerSecondsText(it) },
                            placeholder = { Text("Default") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = TranslucentCardBg,
                                unfocusedContainerColor = TranslucentCardBg,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                        )
                    }

                    // Right Column (Scrollable): Details and Save Button
                    Column(
                        modifier = Modifier
                            .weight(1.2f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CaseTypeEditor(state = state, viewModel = viewModel)

                        // Solution explanation input
                        Text(
                            text = "Solution Explanation",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedTextField(
                            value = state.explanationText,
                            onValueChange = { viewModel.updateExplanationText(it) },
                            placeholder = { Text("Explain why the answer is correct...") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = TranslucentCardBg,
                                unfocusedContainerColor = TranslucentCardBg,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        NeonButton(
                            text = "Save Case",
                            onClick = { viewModel.saveCase() },
                            modifier = Modifier.fillMaxWidth(),
                            borderColorStart = NeonCyan,
                            borderColorEnd = NeonMagenta
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 1. Default Representation Type Selection
                    Text(text = "Default Presentation (The default way this question is shown)", color = TextSecondary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CaseType.values().forEach { type ->
                            if (type == CaseType.IMAGE_CHOICE) return@forEach
                            val isDefault = state.defaultType == type
                            val label = when (type) {
                                CaseType.MULTIPLE_CHOICE -> "Choice"
                                CaseType.IMAGE_CHOICE -> "Image Option"
                                CaseType.FILL_IN_THE_BLANK -> "Fill Blank"
                                CaseType.SELF_EVALUATED -> "Autoevaluación"
                                CaseType.VOICE -> "Voz"
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isDefault) NeonCyan.copy(alpha = 0.2f) else TranslucentCardBg)
                                    .border(1.5.dp, if (isDefault) NeonCyan else TranslucentCardBorder, RoundedCornerShape(12.dp))
                                    .clickable { viewModel.updateDefaultType(type) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                RadioButton(
                                    selected = isDefault,
                                    onClick = { viewModel.updateDefaultType(type) },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = NeonCyan,
                                        unselectedColor = TextSecondary
                                    ),
                                    modifier = Modifier.scale(0.8f).padding(end = 4.dp)
                                )
                                Text(
                                    text = label,
                                    color = if (isDefault) TextPrimary else TextSecondary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    // 2. Configure Formats Selection (Tabs)
                    Text(text = "Configure & Enable Variants (Check to enable, Click to edit fields)", color = TextSecondary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CaseType.values().forEach { type ->
                            if (type == CaseType.IMAGE_CHOICE) return@forEach
                            val isSelected = state.activeTab == type
                            val isEnabled = state.enabledVariants.contains(type)
                            val isDefault = state.defaultType == type
                            val label = when (type) {
                                CaseType.MULTIPLE_CHOICE -> "Choice"
                                CaseType.IMAGE_CHOICE -> "Image Option"
                                CaseType.FILL_IN_THE_BLANK -> "Fill Blank"
                                CaseType.SELF_EVALUATED -> "Autoevaluación"
                                CaseType.VOICE -> "Voz"
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) NeonCyan.copy(alpha = 0.2f) else TranslucentCardBg)
                                    .border(1.5.dp, if (isSelected) NeonCyan else if (isEnabled) NeonMagenta else TranslucentCardBorder, RoundedCornerShape(12.dp))
                                    .clickable { viewModel.updateCaseType(type) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Checkbox(
                                    checked = isEnabled,
                                    onCheckedChange = { viewModel.toggleVariantEnabled(type) },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = NeonMagenta,
                                        uncheckedColor = TextSecondary
                                    ),
                                    modifier = Modifier.scale(0.8f).padding(end = 4.dp)
                                )
                                Text(
                                    text = label + (if (isDefault) " (Default)" else ""),
                                    color = if (isSelected) TextPrimary else if (isEnabled) NeonMagenta else TextSecondary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    // Error Display
                    if (state.saveResult is SaveCaseResult.Error) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(IncorrectRedBg)
                                .border(1.dp, IncorrectRed, RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = (state.saveResult as SaveCaseResult.Error).message,
                                color = IncorrectRed,
                                fontSize = 14.sp
                            )
                        }
                    }

                    CaseTypeEditor(state = state, viewModel = viewModel)

                    // Category (optional)
                    Text(
                        text = "Category (optional)",
                        color = TextSecondary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = state.category,
                        onValueChange = { viewModel.updateCategory(it) },
                        placeholder = { Text("e.g. Science, Mathematics (leave empty for Unassigned)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = TranslucentCardBg,
                            unfocusedContainerColor = TranslucentCardBg,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )

                    // Select from existing categories
                    if (state.existingCategories.isNotEmpty()) {
                        Text(
                            text = "Select from existing categories:",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.existingCategories.forEach { category ->
                                val isSelected = state.category.trim().equals(category.trim(), ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) NeonCyan.copy(alpha = 0.2f) else TranslucentCardBg)
                                        .border(1.dp, if (isSelected) NeonCyan else TranslucentCardBorder, RoundedCornerShape(8.dp))
                                        .clickable { viewModel.updateCategory(category) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = category,
                                        color = if (isSelected) TextPrimary else TextSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    // Time limit per card (optional)
                    Text(
                        text = "Time Limit per Card (seconds, optional)",
                        color = TextSecondary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = state.timerSecondsText,
                        onValueChange = { viewModel.updateTimerSecondsText(it) },
                        placeholder = { Text("e.g. 45 (leave empty for default)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = TranslucentCardBg,
                            unfocusedContainerColor = TranslucentCardBg,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )

                    // Solution explanation input
                    Text(
                        text = "Solution Explanation",
                        color = TextSecondary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = state.explanationText,
                        onValueChange = { viewModel.updateExplanationText(it) },
                        placeholder = { Text("Explain why the answer is correct...") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = TranslucentCardBg,
                            unfocusedContainerColor = TranslucentCardBg,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    NeonButton(
                        text = "Save Case",
                        onClick = { viewModel.saveCase() },
                        modifier = Modifier.fillMaxWidth(),
                        borderColorStart = NeonCyan,
                        borderColorEnd = NeonMagenta
                    )
                }
            }
        }
    }
}
data class CategorySelectItem(val name: String, val isChecked: Boolean)

@Composable
fun CardConfigSection(
    maxCards: Int,
    cardCount: Int,
    onCardCountChange: (Int) -> Unit,
    isRandom: Boolean,
    onRandomChange: (Boolean) -> Unit,
    revealAnswersImmediately: Boolean,
    onRevealAnswersChange: (Boolean) -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Number of cards pickers
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Number of Cards",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = "Range: 2 to $maxCards",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Decrement
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .border(1.dp, TranslucentCardBorder, RoundedCornerShape(12.dp))
                            .clickable(enabled = cardCount > 2) {
                                if (cardCount > 2) onCardCountChange(cardCount - 1)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("-", color = if (cardCount > 2) TextPrimary else TextSecondary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }

                    // Manual Text Field Input
                    OutlinedTextField(
                        value = cardCount.toString(),
                        onValueChange = { input ->
                            val clean = input.filter { it.isDigit() }
                            if (clean.isNotEmpty()) {
                                val parsed = clean.toIntOrNull() ?: 2
                                onCardCountChange(parsed.coerceIn(2, maxCards.coerceAtLeast(2)))
                            } else {
                                onCardCountChange(2)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        textStyle = LocalTextStyle.current.copy(
                            color = NeonCyan,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            textAlign = TextAlign.Center
                        ),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = TranslucentCardBorder,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent
                        )
                    )

                    // Increment
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .border(1.dp, TranslucentCardBorder, RoundedCornerShape(12.dp))
                            .clickable(enabled = cardCount < maxCards) {
                                if (cardCount < maxCards) onCardCountChange(cardCount + 1)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("+", color = if (cardCount < maxCards) TextPrimary else TextSecondary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }

                    // Reset to total button
                    Box(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(NeonCyan.copy(alpha = 0.1f))
                            .border(1.dp, NeonCyan.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                            .clickable { onCardCountChange(maxCards.coerceAtLeast(2)) }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Reset",
                            color = NeonCyan,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(TranslucentCardBorder)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Shuffle Cards",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = "Randomize card appearance order",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
                Switch(
                    checked = isRandom,
                    onCheckedChange = onRandomChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = NeonCyan,
                        checkedTrackColor = NeonCyan.copy(alpha = 0.5f),
                        uncheckedThumbColor = TextSecondary,
                        uncheckedTrackColor = TranslucentCardBg
                    )
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(TranslucentCardBorder)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Reveal Answers Immediately",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = "Show correct status and explanation right after submitting",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
                Switch(
                    checked = revealAnswersImmediately,
                    onCheckedChange = onRevealAnswersChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = NeonCyan,
                        checkedTrackColor = NeonCyan.copy(alpha = 0.5f),
                        uncheckedThumbColor = TextSecondary,
                        uncheckedTrackColor = TranslucentCardBg
                    )
                )
            }
        }
    }
}

@Composable
fun TimerConfigSection(
    timerType: TimerType,
    onTimerTypeChange: (TimerType) -> Unit,
    sessionMinutes: Int,
    onSessionMinutesChange: (Int) -> Unit,
    cardSeconds: Int,
    onCardSecondsChange: (Int) -> Unit,
    useCardCustomTimers: Boolean,
    onUseCardCustomTimersChange: (Boolean) -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Timer Configuration",
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TimerType.values().forEach { type ->
                    val isSelected = timerType == type
                    val label = when (type) {
                        TimerType.NONE -> "No Timer"
                        TimerType.SESSION -> "Session"
                        TimerType.PER_CARD -> "Per Card"
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) NeonCyan.copy(alpha = 0.2f) else TranslucentCardBg)
                            .border(1.5.dp, if (isSelected) NeonCyan else TranslucentCardBorder, RoundedCornerShape(12.dp))
                            .clickable { onTimerTypeChange(type) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (isSelected) TextPrimary else TextSecondary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            when (timerType) {
                TimerType.NONE -> {
                    Text(
                        text = "Study at your own pace without any time limits.",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                }
                TimerType.SESSION -> {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Session Time Limit",
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "$sessionMinutes min",
                                color = NeonCyan,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Slider(
                            value = sessionMinutes.toFloat(),
                            onValueChange = { onSessionMinutesChange(it.roundToInt()) },
                            valueRange = 1f..15f,
                            colors = SliderDefaults.colors(
                                thumbColor = NeonCyan,
                                activeTrackColor = NeonCyan,
                                inactiveTrackColor = TranslucentCardBorder
                            )
                        )
                    }
                }
                TimerType.PER_CARD -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Default Time per Card",
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "$cardSeconds sec",
                                    color = NeonCyan,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Slider(
                                value = cardSeconds.toFloat(),
                                onValueChange = { onCardSecondsChange(it.roundToInt()) },
                                valueRange = 10f..120f,
                                colors = SliderDefaults.colors(
                                    thumbColor = NeonCyan,
                                    activeTrackColor = NeonCyan,
                                    inactiveTrackColor = TranslucentCardBorder
                                )
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Use custom card timers",
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Apply specific duration set when the card was created",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                            Switch(
                                checked = useCardCustomTimers,
                                onCheckedChange = onUseCardCustomTimersChange,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = NeonCyan,
                                    checkedTrackColor = NeonCyan.copy(alpha = 0.5f),
                                    uncheckedThumbColor = TextSecondary,
                                    uncheckedTrackColor = TranslucentCardBg
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuestionTypesSection(
    allowedTypes: List<GameCaseType>,
    onAllowedTypesChange: (List<GameCaseType>) -> Unit,
    maxCards: Int,
    anyChecked: Boolean,
    anyTypeChecked: Boolean
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Tipos de Pregunta",
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val types = listOf(
                    GameCaseType.MULTIPLE_CHOICE to "Opción Múltiple / Imagen",
                    GameCaseType.FILL_IN_THE_BLANK to "Completar Espacios",
                    GameCaseType.SELF_EVALUATED to "Autoevaluación (Revisión Manual)",
                    GameCaseType.VOICE to "Preguntas de Voz (Grabación de Audio)"
                )
                types.forEach { (type, label) ->
                    val isChecked = allowedTypes.contains(type)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                onAllowedTypesChange(
                                    if (isChecked) allowedTypes - type else allowedTypes + type
                                )
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = {
                                onAllowedTypesChange(
                                    if (isChecked) allowedTypes - type else allowedTypes + type
                                )
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = NeonCyan,
                                uncheckedColor = TextSecondary,
                                checkmarkColor = DarkBgStart
                            )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = label, color = TextPrimary, fontSize = 14.sp)
                    }
                }
            }

            if (allowedTypes.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(IncorrectRedBg)
                        .border(1.dp, IncorrectRed, RoundedCornerShape(8.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Error", tint = IncorrectRed, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Selecciona al menos un tipo de pregunta para iniciar",
                        color = IncorrectRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (maxCards == 0 && anyChecked && anyTypeChecked) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(IncorrectRedBg)
                        .border(1.dp, IncorrectRed, RoundedCornerShape(8.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Error", tint = IncorrectRed, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "No hay cartas disponibles con los filtros actuales en esta categoría.",
                        color = IncorrectRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun CategoryFilterSection(
    categoriesList: List<CategorySelectItem>,
    onCategoriesListChange: (List<CategorySelectItem>) -> Unit,
    isListExpanded: Boolean,
    onListExpandedChange: (Boolean) -> Unit,
    searchText: String,
    onSearchTextChange: (String) -> Unit,
    anyChecked: Boolean,
    allowedTypes: List<GameCaseType>,
    sessionState: StudySessionState,
    moveCategoryUp: (Int) -> Unit,
    moveCategoryDown: (Int) -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onListExpandedChange(!isListExpanded) }
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Category Filter",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    val selectedCount = categoriesList.count { it.isChecked }
                    Text(
                        text = "($selectedCount selected)",
                        color = NeonCyan,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Icon(
                    imageVector = if (isListExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (isListExpanded) "Collapse" else "Expand",
                    tint = TextSecondary
                )
            }

            Text(
                text = "Check categories to include them in the match. Reorder them using the arrows to define the question sequence. If Shuffle is off, cards are presented in this custom category order; if Shuffle is on, chosen cards are sorted according to this sequence.",
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )

            if (isListExpanded) {
                OutlinedTextField(
                    value = searchText,
                    onValueChange = onSearchTextChange,
                    placeholder = { Text("Search categories...") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    trailingIcon = {
                        if (searchText.isNotEmpty()) {
                            IconButton(onClick = { onSearchTextChange("") }) {
                                Icon(imageVector = Icons.Default.Close, contentDescription = "Clear search", tint = TextSecondary)
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = TranslucentCardBorder,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TextButton(
                        onClick = {
                            onCategoriesListChange(categoriesList.map { it.copy(isChecked = true) })
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Select All", color = NeonCyan, fontWeight = FontWeight.Bold)
                    }
                    TextButton(
                        onClick = {
                            onCategoriesListChange(categoriesList.map { it.copy(isChecked = false) })
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Deselect All", color = NeonCyan, fontWeight = FontWeight.Bold)
                    }
                }

                val filteredList = categoriesList.filter { it.name.contains(searchText, ignoreCase = true) }

                if (filteredList.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "No categories found matching \"$searchText\"",
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                        TextButton(
                            onClick = { onSearchTextChange("") }
                        ) {
                            Text("Reset Search", color = NeonCyan, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        filteredList.forEach { item ->
                            val mainIndex = categoriesList.indexOfFirst { it.name == item.name }
                            if (mainIndex != -1) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White.copy(alpha = 0.02f))
                                        .border(1.dp, TranslucentCardBorder, RoundedCornerShape(12.dp))
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Checkbox(
                                            checked = item.isChecked,
                                            onCheckedChange = { checked ->
                                                val newList = categoriesList.toMutableList()
                                                newList[mainIndex] = item.copy(isChecked = checked)
                                                onCategoriesListChange(newList)
                                            },
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = NeonCyan,
                                                uncheckedColor = TextSecondary
                                            )
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        val matchingCountForCategory = remember(allowedTypes, sessionState.allQuestionsInDb) {
                                            sessionState.allQuestionsInDb.count { question ->
                                                question.category == item.name && question.variants.keys.any { typeStr ->
                                                    val gameCaseType = when (typeStr) {
                                                        "multiple_choice", "image_choice" -> GameCaseType.MULTIPLE_CHOICE
                                                        "fill_in_the_blank" -> GameCaseType.FILL_IN_THE_BLANK
                                                        "self_evaluated" -> GameCaseType.SELF_EVALUATED
                                                        "voice" -> GameCaseType.VOICE
                                                        else -> null
                                                    }
                                                    gameCaseType != null && allowedTypes.contains(gameCaseType)
                                                }
                                            }
                                        }
                                        Column {
                                            Text(
                                                text = item.name,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp
                                            )
                                            Text(
                                                text = "$matchingCountForCategory cards",
                                                color = TextSecondary,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        IconButton(
                                            onClick = { moveCategoryUp(mainIndex) },
                                            enabled = mainIndex > 0,
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.KeyboardArrowUp,
                                                contentDescription = "Move Up",
                                                tint = if (mainIndex > 0) NeonCyan else TextSecondary
                                            )
                                        }

                                        IconButton(
                                            onClick = { moveCategoryDown(mainIndex) },
                                            enabled = mainIndex < categoriesList.size - 1,
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.KeyboardArrowDown,
                                                contentDescription = "Move Down",
                                                tint = if (mainIndex < categoriesList.size - 1) NeonCyan else TextSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (!anyChecked) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(IncorrectRedBg)
                        .border(1.dp, IncorrectRed, RoundedCornerShape(8.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Error", tint = IncorrectRed, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Select at least one category to start the game",
                        color = IncorrectRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun SessionConfigScreen(
    viewModel: StudyViewModel,
    onBackClick: () -> Unit,
    onStartMatchClick: (SessionConfig) -> Unit
) {
    val sessionState by viewModel.state.collectAsState()
    
    var isRandom by rememberSaveable { mutableStateOf(true) }
    var timerType by rememberSaveable { mutableStateOf(TimerType.NONE) }
    var sessionMinutes by rememberSaveable { mutableStateOf(5) }
    var cardSeconds by rememberSaveable { mutableStateOf(30) }
    var useCardCustomTimers by rememberSaveable { mutableStateOf(true) }
    var revealAnswersImmediately by rememberSaveable { mutableStateOf(true) }

    // Categories filter & search & expand states
    var categoriesList by remember(sessionState.allCategories) {
        mutableStateOf(sessionState.allCategories.map { CategorySelectItem(it, isChecked = true) })
    }
    var isListExpanded by rememberSaveable { mutableStateOf(true) }
    var searchText by rememberSaveable { mutableStateOf("") }

    var allowedTypes by rememberSaveable {
        mutableStateOf(listOf(GameCaseType.MULTIPLE_CHOICE, GameCaseType.FILL_IN_THE_BLANK, GameCaseType.SELF_EVALUATED, GameCaseType.VOICE))
    }

    val maxCards = remember(categoriesList, allowedTypes, sessionState.allQuestionsInDb) {
        val selectedCategories = categoriesList.filter { it.isChecked }.map { it.name }.toSet()
        sessionState.allQuestionsInDb.count { question ->
            question.category in selectedCategories && question.variants.keys.any { typeStr ->
                val gameCaseType = when (typeStr) {
                    "multiple_choice", "image_choice" -> GameCaseType.MULTIPLE_CHOICE
                    "fill_in_the_blank" -> GameCaseType.FILL_IN_THE_BLANK
                    "self_evaluated" -> GameCaseType.SELF_EVALUATED
                    "voice" -> GameCaseType.VOICE
                    else -> null
                }
                gameCaseType != null && allowedTypes.contains(gameCaseType)
            }
        }
    }

    var cardCount by remember { mutableStateOf(10) }

    LaunchedEffect(maxCards) {
        if (maxCards > 0) {
            cardCount = maxCards
        } else {
            cardCount = 0
        }
    }

    fun moveCategoryUp(index: Int) {
        if (index > 0) {
            val newList = categoriesList.toMutableList()
            val temp = newList[index]
            newList[index] = newList[index - 1]
            newList[index - 1] = temp
            categoriesList = newList
        }
    }

    fun moveCategoryDown(index: Int) {
        if (index < categoriesList.size - 1) {
            val newList = categoriesList.toMutableList()
            val temp = newList[index]
            newList[index] = newList[index + 1]
            newList[index + 1] = temp
            categoriesList = newList
        }
    }

    val anyChecked = categoriesList.any { it.isChecked }
    val anyTypeChecked = allowedTypes.isNotEmpty()
    val isLaunchEnabled = anyChecked && anyTypeChecked && maxCards > 0

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(if (isLandscape) 12.dp else 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick) {
                    Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Session Setup",
                    style = AppTypography.titleLarge.copy(fontSize = 22.sp),
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(if (isLandscape) 8.dp else 16.dp))

            if (isLandscape) {
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Left Column (Scrollable): Settings cards
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CardConfigSection(
                            maxCards = maxCards,
                            cardCount = cardCount,
                            onCardCountChange = { cardCount = it },
                            isRandom = isRandom,
                            onRandomChange = { isRandom = it },
                            revealAnswersImmediately = revealAnswersImmediately,
                            onRevealAnswersChange = { revealAnswersImmediately = it }
                        )
                        TimerConfigSection(
                            timerType = timerType,
                            onTimerTypeChange = { timerType = it },
                            sessionMinutes = sessionMinutes,
                            onSessionMinutesChange = { sessionMinutes = it },
                            cardSeconds = cardSeconds,
                            onCardSecondsChange = { cardSeconds = it },
                            useCardCustomTimers = useCardCustomTimers,
                            onUseCardCustomTimersChange = { useCardCustomTimers = it }
                        )
                    }

                    // Right Column (Scrollable): Category filter and Question types, Launch button
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CategoryFilterSection(
                            categoriesList = categoriesList,
                            onCategoriesListChange = { categoriesList = it },
                            isListExpanded = isListExpanded,
                            onListExpandedChange = { isListExpanded = it },
                            searchText = searchText,
                            onSearchTextChange = { searchText = it },
                            anyChecked = anyChecked,
                            allowedTypes = allowedTypes,
                            sessionState = sessionState,
                            moveCategoryUp = ::moveCategoryUp,
                            moveCategoryDown = ::moveCategoryDown
                        )
                        QuestionTypesSection(
                            allowedTypes = allowedTypes,
                            onAllowedTypesChange = { allowedTypes = it },
                            maxCards = maxCards,
                            anyChecked = anyChecked,
                            anyTypeChecked = anyTypeChecked
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        NeonButton(
                            text = "Launch Round \u2192",
                            onClick = {
                                val config = SessionConfig(
                                    cardCount = cardCount,
                                    isRandom = isRandom,
                                    timerType = timerType,
                                    sessionTimerSeconds = sessionMinutes * 60,
                                    defaultPerCardSeconds = cardSeconds,
                                    useCardCustomTimers = useCardCustomTimers,
                                    revealAnswersImmediately = revealAnswersImmediately,
                                    selectedCategories = categoriesList.filter { it.isChecked }.map { it.name },
                                    allowedTypes = allowedTypes.toSet()
                                )
                                onStartMatchClick(config)
                            },
                            enabled = isLaunchEnabled,
                            modifier = Modifier.fillMaxWidth(),
                            borderColorStart = NeonCyan,
                            borderColorEnd = NeonMagenta
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    CardConfigSection(
                        maxCards = maxCards,
                        cardCount = cardCount,
                        onCardCountChange = { cardCount = it },
                        isRandom = isRandom,
                        onRandomChange = { isRandom = it },
                        revealAnswersImmediately = revealAnswersImmediately,
                        onRevealAnswersChange = { revealAnswersImmediately = it }
                    )
                    CategoryFilterSection(
                        categoriesList = categoriesList,
                        onCategoriesListChange = { categoriesList = it },
                        isListExpanded = isListExpanded,
                        onListExpandedChange = { isListExpanded = it },
                        searchText = searchText,
                        onSearchTextChange = { searchText = it },
                        anyChecked = anyChecked,
                        allowedTypes = allowedTypes,
                        sessionState = sessionState,
                        moveCategoryUp = ::moveCategoryUp,
                        moveCategoryDown = ::moveCategoryDown
                    )
                    TimerConfigSection(
                        timerType = timerType,
                        onTimerTypeChange = { timerType = it },
                        sessionMinutes = sessionMinutes,
                        onSessionMinutesChange = { sessionMinutes = it },
                        cardSeconds = cardSeconds,
                        onCardSecondsChange = { cardSeconds = it },
                        useCardCustomTimers = useCardCustomTimers,
                        onUseCardCustomTimersChange = { useCardCustomTimers = it }
                    )
                    QuestionTypesSection(
                        allowedTypes = allowedTypes,
                        onAllowedTypesChange = { allowedTypes = it },
                        maxCards = maxCards,
                        anyChecked = anyChecked,
                        anyTypeChecked = anyTypeChecked
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    NeonButton(
                        text = "Launch Round \u2192",
                        onClick = {
                            val config = SessionConfig(
                                cardCount = cardCount,
                                isRandom = isRandom,
                                timerType = timerType,
                                sessionTimerSeconds = sessionMinutes * 60,
                                defaultPerCardSeconds = cardSeconds,
                                useCardCustomTimers = useCardCustomTimers,
                                revealAnswersImmediately = revealAnswersImmediately,
                                selectedCategories = categoriesList.filter { it.isChecked }.map { it.name },
                                allowedTypes = allowedTypes.toSet()
                            )
                            onStartMatchClick(config)
                        },
                        enabled = isLaunchEnabled,
                        modifier = Modifier.fillMaxWidth(),
                        borderColorStart = NeonCyan,
                        borderColorEnd = NeonMagenta
                    )
                }
            }
        }
    }
}

// FlowRow implementation for multiplatform wrapping layout
@Composable
fun FlowRow(
    modifier: Modifier = Modifier,
    mainAxisSpacing: Dp = 0.dp,
    crossAxisSpacing: Dp = 0.dp,
    content: @Composable () -> Unit
) {
    androidx.compose.ui.layout.Layout(
        content = content,
        modifier = modifier
    ) { measurables, constraints ->
        val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        val layoutWidth = constraints.maxWidth

        val lines = mutableListOf<List<androidx.compose.ui.layout.Placeable>>()
        var currentLine = mutableListOf<androidx.compose.ui.layout.Placeable>()
        var currentLineWidth = 0
        var currentLineHeight = 0
        var totalHeight = 0

        val mainSpacingPx = mainAxisSpacing.roundToPx()
        val crossSpacingPx = crossAxisSpacing.roundToPx()

        placeables.forEach { placeable ->
            val spacing = if (currentLine.isEmpty()) 0 else mainSpacingPx
            if (currentLineWidth + spacing + placeable.width <= layoutWidth) {
                currentLine.add(placeable)
                currentLineWidth += spacing + placeable.width
                currentLineHeight = maxOf(currentLineHeight, placeable.height)
            } else {
                lines.add(currentLine)
                totalHeight += currentLineHeight + crossSpacingPx
                currentLine = mutableListOf(placeable)
                currentLineWidth = placeable.width
                currentLineHeight = placeable.height
            }
        }
        if (currentLine.isNotEmpty()) {
            lines.add(currentLine)
            totalHeight += currentLineHeight
        }

        layout(layoutWidth, totalHeight) {
            var y = 0
            lines.forEach { line ->
                var x = 0
                var maxH = 0
                line.forEach { placeable ->
                    placeable.place(x, y)
                    x += placeable.width + mainSpacingPx
                    maxH = maxOf(maxH, placeable.height)
                }
                y += maxH + crossSpacingPx
            }
        }
    }
}

@Composable
fun GetReadyDeckQuestionsList(
    state: GetReadyDeckState,
    expandedCaseIds: List<String>,
    onToggleExpand: (String, Boolean) -> Unit,
    viewModel: GetReadyDeckViewModel,
    createCaseViewModel: CreateCaseViewModel,
    onEditQuestionClick: () -> Unit,
    onDeleteClick: (String) -> Unit
) {
    if (state.filteredQuestions.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No questions found in this category.",
                color = TextSecondary,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
        }
    } else if (state.groupByCategories) {
        val grouped = state.filteredQuestions.groupBy { it.category }
        grouped.forEach { (category, questionsInCategory) ->
            Text(
                text = category,
                color = NeonMagenta,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
            )
            questionsInCategory.forEach { question ->
                val isExpanded = expandedCaseIds.contains(question.id)
                val activePreviewType = state.selectedCaseType?.name?.lowercase()
                    ?: state.questionPreviewTypes[question.id]
                    ?: question.defaultType

                GetReadyDeckCaseItem(
                    question = question,
                    activePreviewType = activePreviewType,
                    isExpanded = isExpanded,
                    onToggleExpand = {
                        onToggleExpand(question.id, !isExpanded)
                    },
                    onPreviewTypeSelected = { newType ->
                        viewModel.selectPreviewType(question.id, newType)
                    },
                    onEditClick = {
                        createCaseViewModel.loadQuestionForEditing(question)
                        onEditQuestionClick()
                    },
                    onDeleteClick = {
                        onDeleteClick(question.id)
                    }
                )
            }
        }
    } else {
        state.filteredQuestions.forEach { question ->
            val isExpanded = expandedCaseIds.contains(question.id)
            val activePreviewType = state.selectedCaseType?.name?.lowercase()
                ?: state.questionPreviewTypes[question.id]
                ?: question.defaultType

            GetReadyDeckCaseItem(
                question = question,
                activePreviewType = activePreviewType,
                isExpanded = isExpanded,
                onToggleExpand = {
                    onToggleExpand(question.id, !isExpanded)
                },
                onPreviewTypeSelected = { newType ->
                    viewModel.selectPreviewType(question.id, newType)
                },
                onEditClick = {
                    createCaseViewModel.loadQuestionForEditing(question)
                    onEditQuestionClick()
                },
                onDeleteClick = {
                    onDeleteClick(question.id)
                }
            )
        }
    }
}

@Composable
fun GetReadyDeckScreen(
    viewModel: GetReadyDeckViewModel,
    createCaseViewModel: CreateCaseViewModel,
    onBackClick: () -> Unit,
    onEditQuestionClick: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val scrollState = rememberScrollState()
    var expandedCaseIds by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var questionIdToDelete by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.loadCases()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isLandscape = maxWidth > maxHeight

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(if (isLandscape) 12.dp else 24.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBackClick) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "GetReadyDeck Library",
                        style = AppTypography.titleLarge.copy(fontSize = 22.sp),
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    if (state.isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = NeonCyan, strokeWidth = 2.dp)
                    } else {
                        IconButton(onClick = { viewModel.loadCases() }) {
                            Icon(imageVector = Icons.Default.Refresh, contentDescription = "Refresh", tint = TextSecondary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(if (isLandscape) 8.dp else 16.dp))

                if (!state.isLoading) {
                    if (isLandscape) {
                        Row(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Left Column (Filters): category filter, type filter, group by switch
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Filter by Category",
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    mainAxisSpacing = 6.dp,
                                    crossAxisSpacing = 6.dp
                                ) {
                                    val isAllSelected = state.selectedCategory == null
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isAllSelected) NeonCyan.copy(alpha = 0.2f) else TranslucentCardBg)
                                            .border(1.dp, if (isAllSelected) NeonCyan else TranslucentCardBorder, RoundedCornerShape(12.dp))
                                            .clickable { viewModel.selectCategory(null) }
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = "All",
                                            color = if (isAllSelected) TextPrimary else TextSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }

                                    val allCats = listOf("Unassigned") + state.categories.filter { it != "Unassigned" }
                                    allCats.forEach { category ->
                                        val isSelected = state.selectedCategory == category
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (isSelected) NeonCyan.copy(alpha = 0.2f) else TranslucentCardBg)
                                                .border(1.dp, if (isSelected) NeonCyan else TranslucentCardBorder, RoundedCornerShape(12.dp))
                                                .clickable { viewModel.selectCategory(category) }
                                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                        ) {
                                            Text(
                                                text = category,
                                                color = if (isSelected) TextPrimary else TextSecondary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = "Filter by Question Type",
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    mainAxisSpacing = 6.dp,
                                    crossAxisSpacing = 6.dp
                                ) {
                                    val isAllTypesSelected = state.selectedCaseType == null
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isAllTypesSelected) NeonCyan.copy(alpha = 0.2f) else TranslucentCardBg)
                                            .border(1.dp, if (isAllTypesSelected) NeonCyan else TranslucentCardBorder, RoundedCornerShape(12.dp))
                                            .clickable { viewModel.selectCaseType(null) }
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = "All Types",
                                            color = if (isAllTypesSelected) TextPrimary else TextSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }

                                    val allTypes = listOf(
                                        GameCaseType.MULTIPLE_CHOICE to "Opción Múltiple",
                                        GameCaseType.FILL_IN_THE_BLANK to "Completar Espacios",
                                        GameCaseType.SELF_EVALUATED to "Autoevaluación",
                                        GameCaseType.VOICE to "Voz"
                                    )
                                    allTypes.forEach { (type, label) ->
                                        val isSelected = state.selectedCaseType == type
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (isSelected) NeonCyan.copy(alpha = 0.2f) else TranslucentCardBg)
                                                .border(1.dp, if (isSelected) NeonCyan else TranslucentCardBorder, RoundedCornerShape(12.dp))
                                                .clickable { viewModel.selectCaseType(type) }
                                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                        ) {
                                            Text(
                                                text = label,
                                                color = if (isSelected) TextPrimary else TextSecondary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Group by Categories",
                                        color = TextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Switch(
                                        checked = state.groupByCategories,
                                        onCheckedChange = { viewModel.toggleGroupByCategories(it) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = NeonCyan,
                                            checkedTrackColor = NeonCyan.copy(alpha = 0.5f),
                                            uncheckedThumbColor = TextSecondary,
                                            uncheckedTrackColor = TranslucentCardBg
                                        ),
                                        modifier = Modifier.scale(0.8f)
                                    )
                                }
                            }

                            // Right Column (Questions List):
                            Column(
                                modifier = Modifier
                                    .weight(1.5f)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GetReadyDeckQuestionsList(
                                    state = state,
                                    expandedCaseIds = expandedCaseIds,
                                    onToggleExpand = { id, expanded ->
                                        expandedCaseIds = if (expanded) expandedCaseIds + id else expandedCaseIds - id
                                    },
                                    viewModel = viewModel,
                                    createCaseViewModel = createCaseViewModel,
                                    onEditQuestionClick = onEditQuestionClick,
                                    onDeleteClick = { questionIdToDelete = it }
                                )
                            }
                        }
                    } else {
                        // Category Filter list (horizontal chips)
                        Text(
                            text = "Filter by Category",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // "All" Chip
                            val isAllSelected = state.selectedCategory == null
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isAllSelected) NeonCyan.copy(alpha = 0.2f) else TranslucentCardBg)
                                    .border(1.dp, if (isAllSelected) NeonCyan else TranslucentCardBorder, RoundedCornerShape(12.dp))
                                    .clickable { viewModel.selectCategory(null) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "All",
                                    color = if (isAllSelected) TextPrimary else TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            // Unique Categories list
                            val allCats = listOf("Unassigned") + state.categories.filter { it != "Unassigned" }
                            allCats.forEach { category ->
                                val isSelected = state.selectedCategory == category
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) NeonCyan.copy(alpha = 0.2f) else TranslucentCardBg)
                                        .border(1.dp, if (isSelected) NeonCyan else TranslucentCardBorder, RoundedCornerShape(12.dp))
                                        .clickable { viewModel.selectCategory(category) }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = category,
                                        color = if (isSelected) TextPrimary else TextSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "Filter by Question Type",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // "All Types" Chip
                            val isAllTypesSelected = state.selectedCaseType == null
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isAllTypesSelected) NeonCyan.copy(alpha = 0.2f) else TranslucentCardBg)
                                    .border(1.dp, if (isAllTypesSelected) NeonCyan else TranslucentCardBorder, RoundedCornerShape(12.dp))
                                    .clickable { viewModel.selectCaseType(null) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "All Types",
                                    color = if (isAllTypesSelected) TextPrimary else TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            // Question Types list
                            val allTypes = listOf(
                                GameCaseType.MULTIPLE_CHOICE to "Opción Múltiple",
                                GameCaseType.FILL_IN_THE_BLANK to "Completar Espacios",
                                GameCaseType.SELF_EVALUATED to "Autoevaluación",
                                GameCaseType.VOICE to "Voz"
                            )
                            allTypes.forEach { (type, label) ->
                                val isSelected = state.selectedCaseType == type
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) NeonCyan.copy(alpha = 0.2f) else TranslucentCardBg)
                                        .border(1.dp, if (isSelected) NeonCyan else TranslucentCardBorder, RoundedCornerShape(12.dp))
                                        .clickable { viewModel.selectCaseType(type) }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = label,
                                        color = if (isSelected) TextPrimary else TextSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Grouping Switch
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Group by Categories",
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Switch(
                                checked = state.groupByCategories,
                                onCheckedChange = { viewModel.toggleGroupByCategories(it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = NeonCyan,
                                    checkedTrackColor = NeonCyan.copy(alpha = 0.5f),
                                    uncheckedThumbColor = TextSecondary,
                                    uncheckedTrackColor = TranslucentCardBg
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Questions list
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(scrollState),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            GetReadyDeckQuestionsList(
                                state = state,
                                expandedCaseIds = expandedCaseIds,
                                onToggleExpand = { id, expanded ->
                                    expandedCaseIds = if (expanded) expandedCaseIds + id else expandedCaseIds - id
                                },
                                viewModel = viewModel,
                                createCaseViewModel = createCaseViewModel,
                                onEditQuestionClick = onEditQuestionClick,
                                onDeleteClick = { questionIdToDelete = it }
                            )
                        }
                    }
                } else {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = NeonCyan)
                    }
                }
            }
        }

        // Overlay delete confirmation dialog
        questionIdToDelete?.let { qId ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.6f))
                    .clickable(enabled = true) { /* consume clicks */ }
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                GlassCard(
                    modifier = Modifier.width(320.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "Confirm Deletion",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            text = "Are you sure you want to delete this question? This action cannot be undone.",
                            color = TextSecondary,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Cancel
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(TranslucentCardBg)
                                    .border(1.dp, TranslucentCardBorder, RoundedCornerShape(8.dp))
                                    .clickable { questionIdToDelete = null }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = "Cancel", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                            // Delete
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(IncorrectRed.copy(alpha = 0.2f))
                                    .border(1.dp, IncorrectRed, RoundedCornerShape(8.dp))
                                    .clickable {
                                        viewModel.deleteQuestion(qId)
                                        questionIdToDelete = null
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = "Delete", color = IncorrectRed, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GetReadyDeckCaseItem(
    question: UniversalQuestion,
    activePreviewType: String,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onPreviewTypeSelected: (String) -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val case = question.variants[activePreviewType]
        ?: question.variants[question.defaultType]
        ?: question.variants.values.first()

    var dropdownExpanded by remember { mutableStateOf(false) }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleExpand)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Type Badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(NeonCyan.copy(alpha = 0.15f))
                            .border(1.dp, NeonCyan, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = when (case.type) {
                                "multiple_choice" -> "Choice"
                                "image_choice" -> "Image"
                                "fill_in_the_blank" -> "Fill Blank"
                                "self_evaluated" -> "Autoevaluación"
                                "voice" -> "Voz"
                                else -> "Unknown"
                            },
                            color = NeonCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    // Category Badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(NeonMagenta.copy(alpha = 0.15f))
                            .border(1.dp, NeonMagenta, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = case.category,
                            color = NeonMagenta,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onEditClick,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Question",
                            tint = NeonCyan,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete Question",
                            tint = IncorrectRed,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (isExpanded) "Collapse" else "Expand",
                        tint = TextSecondary
                    )
                }
            }

            if (question.variants.size > 1) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Visualizar como:",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    
                    Box {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(TranslucentCardBg)
                                .border(1.dp, TranslucentCardBorder, RoundedCornerShape(8.dp))
                                .clickable { dropdownExpanded = true }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = when (activePreviewType) {
                                        "multiple_choice" -> "Choice"
                                        "fill_in_the_blank" -> "Fill Blank"
                                        "self_evaluated" -> "Autoevaluación"
                                        "voice" -> "Voz"
                                        else -> activePreviewType
                                    },
                                    color = NeonCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Select view option",
                                    tint = NeonCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        
                        DropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false },
                            modifier = Modifier
                                .background(DarkBgStart.copy(alpha = 0.95f))
                                .border(1.dp, TranslucentCardBorder, RoundedCornerShape(8.dp))
                        ) {
                            question.variants.keys.forEach { typeStr ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = when (typeStr) {
                                                "multiple_choice" -> "Choice"
                                                "fill_in_the_blank" -> "Fill Blank"
                                                "self_evaluated" -> "Autoevaluación"
                                                "voice" -> "Voz"
                                                else -> typeStr
                                            },
                                            color = if (typeStr == activePreviewType) NeonCyan else TextPrimary,
                                            fontWeight = if (typeStr == activePreviewType) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = 13.sp
                                        )
                                    },
                                    onClick = {
                                        onPreviewTypeSelected(typeStr)
                                        dropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = when (case) {
                    is MultipleChoiceCase -> case.question
                    is ImageChoiceCase -> case.question
                    is FillInTheBlankCase -> case.textWithBlanks
                    is SelfEvaluatedCase -> case.question
                    is VoiceCase -> case.question
                    else -> "Unsupported type"
                },
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )

            if (isExpanded) {
                Spacer(modifier = Modifier.height(12.dp))
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(TranslucentCardBorder))
                Spacer(modifier = Modifier.height(12.dp))

                // Options list
                when (case) {
                    is MultipleChoiceCase -> {
                        Text(text = "Options:", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))
                        case.options.forEachIndexed { index, option ->
                            val isCorrect = case.correctIndices.contains(index)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isCorrect) Icons.Default.Check else Icons.Default.Close,
                                    contentDescription = null,
                                    tint = if (isCorrect) CorrectGreen else TextSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = option,
                                    color = if (isCorrect) CorrectGreen else TextPrimary,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                    is ImageChoiceCase -> {
                        Text(text = "Options:", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))
                        case.options.forEachIndexed { index, option ->
                            val isCorrect = case.correctIndices.contains(index)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isCorrect) Icons.Default.Check else Icons.Default.Close,
                                    contentDescription = null,
                                    tint = if (isCorrect) CorrectGreen else TextSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = option.label,
                                    color = if (isCorrect) CorrectGreen else TextPrimary,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                    is FillInTheBlankCase -> {
                        Text(text = "Correct Blanks (in order):", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))
                        case.correctAnswers.forEachIndexed { index, answer ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${index + 1}. ",
                                    color = TextSecondary,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = answer,
                                    color = CorrectGreen,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                    is SelfEvaluatedCase -> {
                        Text(text = "Respuestas sugeridas:", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))
                        case.solutions.forEach { solution ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("•", color = NeonCyan, fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 8.dp))
                                Text(text = solution, color = TextSecondary, fontSize = 13.sp)
                            }
                        }
                    }
                    is VoiceCase -> {
                        Text(text = "Solución correcta oficial:", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = case.solution,
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                    is UnknownCase -> {
                        Text(
                            text = "Unknown case type options cannot be previewed.",
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                    is PlaceholderCase -> {
                        Text(
                            text = "Placeholder case",
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(TranslucentCardBorder))
                Spacer(modifier = Modifier.height(12.dp))

                // Explanation
                Text(text = "Explanation:", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = case.explanation,
                    color = TextPrimary,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
fun ManualReviewScreen(
    viewModel: StudyViewModel,
    onBackToMenu: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val manualCases = remember(state.cases) { state.cases.filter { it is SelfEvaluatedCase || it is VoiceCase } }
    
    if (manualCases.isEmpty()) {
        LaunchedEffect(Unit) {
            viewModel.finishManualReview()
        }
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = NeonCyan)
        }
        return
    }

    val currentIndex = state.manualReviewIndex.coerceIn(0, manualCases.size - 1)
    val currentCase = manualCases[currentIndex]
    var showConfirmDialog by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(if (isLandscape) 12.dp else 24.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onBackToMenu) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Exit", tint = TextSecondary)
                }
                Text(
                    text = "Revisión Manual",
                    style = AppTypography.titleLarge.copy(fontSize = if (isLandscape) 20.sp else 22.sp),
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "${currentIndex + 1} de ${manualCases.size}",
                    color = NeonCyan,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }

            Spacer(modifier = Modifier.height(if (isLandscape) 8.dp else 16.dp))

            // Progress indicator
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.05f))
            ) {
                val progress = (currentIndex + 1).toFloat() / manualCases.size
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progress)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(NeonCyan, NeonMagenta)
                            )
                        )
                )
            }

            Spacer(modifier = Modifier.height(if (isLandscape) 12.dp else 24.dp))

            // Scrollable Content
            if (isLandscape) {
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Left Column (Scrollable): Tu Respuesta details & rating buttons
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(4.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = when (currentCase) {
                                        is SelfEvaluatedCase -> currentCase.question
                                        is VoiceCase -> currentCase.question
                                        else -> ""
                                    },
                                    style = AppTypography.titleLarge.copy(fontSize = 16.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )

                                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(TranslucentCardBorder))

                                when (currentCase) {
                                    is SelfEvaluatedCase -> {
                                        val expectedCount = currentCase.expectedAnswersCount
                                        val userAnswers = state.userSelections[currentCase.id] ?: emptyList()
                                        val selections = userAnswers.take(expectedCount) + List((expectedCount - userAnswers.size).coerceAtLeast(0)) { "" }
                                        val reviews = state.selfEvaluationReviews[currentCase.id] ?: List(expectedCount) { null }

                                        Text(
                                            text = "Califica cada una de tus respuestas comparándolas con las respuestas correctas:",
                                            color = TextSecondary,
                                            fontSize = 11.sp
                                        )

                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            for (i in 0 until expectedCount) {
                                                val answerText = selections[i]
                                                val isChecked = if (i < reviews.size) reviews[i] else null

                                                val rowBg = when (isChecked) {
                                                    true -> CorrectGreen.copy(alpha = 0.1f)
                                                    false -> NeonMagenta.copy(alpha = 0.1f)
                                                    null -> Color.White.copy(alpha = 0.02f)
                                                }
                                                
                                                val rowBorder = when (isChecked) {
                                                    true -> CorrectGreen.copy(alpha = 0.3f)
                                                    false -> NeonMagenta.copy(alpha = 0.3f)
                                                    null -> TranslucentCardBorder
                                                }

                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(rowBg)
                                                        .border(1.dp, rowBorder, RoundedCornerShape(10.dp))
                                                        .padding(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Column(modifier = Modifier.weight(1f).padding(end = 4.dp)) {
                                                        Text(
                                                            text = "Tu Respuesta ${i + 1}",
                                                            color = TextSecondary,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        Text(
                                                            text = if (answerText.isBlank()) "(Vacío)" else answerText,
                                                            color = TextPrimary,
                                                            fontSize = 13.sp
                                                        )
                                                    }

                                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(6.dp))
                                                                .background(if (isChecked == true) CorrectGreen else Color.White.copy(alpha = 0.05f))
                                                                .clickable {
                                                                    viewModel.toggleSelfEvaluatedGrading(currentCase.id, i, true, expectedCount)
                                                                }
                                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                                        ) {
                                                            Text("Correcta", color = if (isChecked == true) DarkBgStart else TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                        }
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(6.dp))
                                                                .background(if (isChecked == false) NeonMagenta else Color.White.copy(alpha = 0.05f))
                                                                .clickable {
                                                                    viewModel.toggleSelfEvaluatedGrading(currentCase.id, i, false, expectedCount)
                                                                }
                                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                                        ) {
                                                            Text("Incorrecta", color = if (isChecked == false) TextPrimary else TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    is VoiceCase -> {
                                        val transcription = state.transcribedTexts[currentCase.id] ?: ""
                                        val reviews = state.selfEvaluationReviews[currentCase.id] ?: emptyList()
                                        val isChecked = reviews.firstOrNull()

                                        val rowBg = when (isChecked) {
                                            true -> CorrectGreen.copy(alpha = 0.1f)
                                            false -> NeonMagenta.copy(alpha = 0.1f)
                                            null -> Color.White.copy(alpha = 0.02f)
                                        }
                                        
                                        val rowBorder = when (isChecked) {
                                            true -> CorrectGreen.copy(alpha = 0.3f)
                                            false -> NeonMagenta.copy(alpha = 0.3f)
                                            null -> TranslucentCardBorder
                                        }

                                        Text(
                                            text = "Califica tu explicación por voz comparándola con la solución oficial:",
                                            color = TextSecondary,
                                            fontSize = 11.sp
                                        )

                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(rowBg)
                                                .border(1.dp, rowBorder, RoundedCornerShape(12.dp))
                                                .padding(12.dp)
                                        ) {
                                            Text(
                                                text = "Tu Respuesta de Voz Transcrita:",
                                                color = TextSecondary,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = if (transcription.isBlank()) "(Sin grabación/Vacío)" else transcription,
                                                color = TextPrimary,
                                                fontSize = 13.sp
                                            )
                                            Spacer(modifier = Modifier.height(12.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(if (isChecked == true) CorrectGreen else Color.White.copy(alpha = 0.05f))
                                                        .clickable { viewModel.toggleVoiceCaseGrading(currentCase.id, true) }
                                                        .padding(vertical = 8.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text("Correcta", color = if (isChecked == true) DarkBgStart else TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                }
                                                
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(if (isChecked == false) NeonMagenta else Color.White.copy(alpha = 0.05f))
                                                        .clickable { viewModel.toggleVoiceCaseGrading(currentCase.id, false) }
                                                        .padding(vertical = 8.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text("Incorrecta", color = if (isChecked == false) TextPrimary else TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                    else -> {}
                                }
                            }
                        }
                    }

                    // Right Column (Scrollable): Official correct answer & Explanation
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(4.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Solución Correcta Oficial:",
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )

                                when (currentCase) {
                                    is SelfEvaluatedCase -> {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            currentCase.solutions.forEach { solution ->
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text("•", color = NeonCyan, fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 8.dp))
                                                    Text(text = solution, color = TextSecondary, fontSize = 13.sp)
                                                }
                                            }
                                        }
                                    }
                                    is VoiceCase -> {
                                        Text(
                                            text = currentCase.solution,
                                            color = TextSecondary,
                                            fontSize = 13.sp
                                        )
                                    }
                                    else -> {}
                                }

                                Spacer(modifier = Modifier.height(4.dp))
                                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(TranslucentCardBorder))
                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = "Explicación Completa:",
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = currentCase.explanation,
                                    color = TextSecondary,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            } else {
                // Portrait single column Layout
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(4.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = when (currentCase) {
                                    is SelfEvaluatedCase -> currentCase.question
                                    is VoiceCase -> currentCase.question
                                    else -> ""
                                },
                                style = AppTypography.titleLarge.copy(fontSize = 18.sp),
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )

                            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(TranslucentCardBorder))

                            when (currentCase) {
                                is SelfEvaluatedCase -> {
                                    val expectedCount = currentCase.expectedAnswersCount
                                    val userAnswers = state.userSelections[currentCase.id] ?: emptyList()
                                    val selections = userAnswers.take(expectedCount) + List((expectedCount - userAnswers.size).coerceAtLeast(0)) { "" }
                                    val reviews = state.selfEvaluationReviews[currentCase.id] ?: List(expectedCount) { null }

                                    Text(
                                        text = "Califica cada una de tus respuestas comparándolas con las respuestas correctas:",
                                        color = TextSecondary,
                                        fontSize = 12.sp
                                    )

                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        for (i in 0 until expectedCount) {
                                            val answerText = selections[i]
                                            val isChecked = if (i < reviews.size) reviews[i] else null

                                            val rowBg = when (isChecked) {
                                                true -> CorrectGreen.copy(alpha = 0.1f)
                                                false -> NeonMagenta.copy(alpha = 0.1f)
                                                null -> Color.White.copy(alpha = 0.02f)
                                            }
                                            
                                            val rowBorder = when (isChecked) {
                                                true -> CorrectGreen.copy(alpha = 0.3f)
                                                false -> NeonMagenta.copy(alpha = 0.3f)
                                                null -> TranslucentCardBorder
                                            }

                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(rowBg)
                                                    .border(1.dp, rowBorder, RoundedCornerShape(10.dp))
                                                    .padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "Tu Respuesta ${i + 1}",
                                                        color = TextSecondary,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = if (answerText.isBlank()) "(Vacío)" else answerText,
                                                        color = TextPrimary,
                                                        fontSize = 14.sp
                                                    )
                                                }

                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(if (isChecked == true) CorrectGreen else Color.White.copy(alpha = 0.05f))
                                                            .clickable {
                                                                viewModel.toggleSelfEvaluatedGrading(currentCase.id, i, true, expectedCount)
                                                            }
                                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                                    ) {
                                                        Text("Correcta", color = if (isChecked == true) DarkBgStart else TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(if (isChecked == false) NeonMagenta else Color.White.copy(alpha = 0.05f))
                                                            .clickable {
                                                                viewModel.toggleSelfEvaluatedGrading(currentCase.id, i, false, expectedCount)
                                                            }
                                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                                    ) {
                                                        Text("Incorrecta", color = if (isChecked == false) TextPrimary else TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                is VoiceCase -> {
                                    val transcription = state.transcribedTexts[currentCase.id] ?: ""
                                    val reviews = state.selfEvaluationReviews[currentCase.id] ?: emptyList()
                                    val isChecked = reviews.firstOrNull()

                                    val rowBg = when (isChecked) {
                                        true -> CorrectGreen.copy(alpha = 0.1f)
                                        false -> NeonMagenta.copy(alpha = 0.1f)
                                        null -> Color.White.copy(alpha = 0.02f)
                                    }
                                    
                                    val rowBorder = when (isChecked) {
                                        true -> CorrectGreen.copy(alpha = 0.3f)
                                        false -> NeonMagenta.copy(alpha = 0.3f)
                                        null -> TranslucentCardBorder
                                    }

                                    Text(
                                        text = "Califica tu explicación por voz comparándola con la solución oficial:",
                                        color = TextSecondary,
                                        fontSize = 12.sp
                                    )

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(rowBg)
                                            .border(1.dp, rowBorder, RoundedCornerShape(12.dp))
                                            .padding(16.dp)
                                    ) {
                                        Text(
                                            text = "Tu Respuesta de Voz Transcrita:",
                                            color = TextSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = if (transcription.isBlank()) "(Sin grabación/Vacío)" else transcription,
                                            color = TextPrimary,
                                            fontSize = 14.sp
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (isChecked == true) CorrectGreen else Color.White.copy(alpha = 0.05f))
                                                    .clickable { viewModel.toggleVoiceCaseGrading(currentCase.id, true) }
                                                    .padding(vertical = 10.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("Correcta", color = if (isChecked == true) DarkBgStart else TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                            }
                                            
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (isChecked == false) NeonMagenta else Color.White.copy(alpha = 0.05f))
                                                    .clickable { viewModel.toggleVoiceCaseGrading(currentCase.id, false) }
                                                    .padding(vertical = 10.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("Incorrecta", color = if (isChecked == false) TextPrimary else TextSecondary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                                else -> {}
                            }
                        }
                    }

                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(4.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Solución Correcta Oficial:",
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )

                            when (currentCase) {
                                is SelfEvaluatedCase -> {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        currentCase.solutions.forEach { solution ->
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("•", color = NeonCyan, fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 8.dp))
                                                Text(text = solution, color = TextSecondary, fontSize = 13.sp)
                                            }
                                        }
                                    }
                                }
                                is VoiceCase -> {
                                    Text(
                                        text = currentCase.solution,
                                        color = TextSecondary,
                                        fontSize = 13.sp
                                    )
                                }
                                else -> {}
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(TranslucentCardBorder))
                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = "Explicación Completa:",
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = currentCase.explanation,
                                color = TextSecondary,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Navigation Footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (currentIndex > 0) Color.White.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.02f))
                        .border(1.dp, if (currentIndex > 0) TranslucentCardBorder else TranslucentCardBorder.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                        .clickable(enabled = currentIndex > 0) {
                            viewModel.prevManualReview()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Anterior",
                        color = if (currentIndex > 0) TextPrimary else TextSecondary.copy(alpha = 0.5f),
                        fontWeight = FontWeight.Bold
                    )
                }

                val isLast = currentIndex == manualCases.size - 1
                val buttonText = if (isLast) "Finalizar Revisión" else "Siguiente"

                val isCurrentGradingComplete = when (currentCase) {
                    is SelfEvaluatedCase -> {
                        val reviews = state.selfEvaluationReviews[currentCase.id] ?: emptyList()
                        val expected = currentCase.expectedAnswersCount
                        reviews.size >= expected && reviews.take(expected).all { it != null }
                    }
                    is VoiceCase -> {
                        val reviews = state.selfEvaluationReviews[currentCase.id] ?: emptyList()
                        reviews.isNotEmpty() && reviews.firstOrNull() != null
                    }
                    else -> false
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isCurrentGradingComplete) {
                                Brush.horizontalGradient(colors = listOf(NeonCyan, NeonMagenta))
                            } else {
                                Brush.horizontalGradient(colors = listOf(Color.White.copy(alpha = 0.05f), Color.White.copy(alpha = 0.05f)))
                            }
                        )
                        .border(
                            1.dp,
                            if (isCurrentGradingComplete) Color.Transparent else TranslucentCardBorder.copy(alpha = 0.3f),
                            RoundedCornerShape(12.dp)
                        )
                        .clickable(enabled = isCurrentGradingComplete) {
                            if (isLast) {
                                showConfirmDialog = true
                            } else {
                                viewModel.nextManualReview()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = buttonText,
                        color = if (isCurrentGradingComplete) DarkBgStart else TextSecondary.copy(alpha = 0.5f),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = {
                Text(
                    text = "Terminar revisión",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "¿Estás seguro de que deseas terminar la revisión? No podrás cambiar las calificaciones de tus respuestas.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmDialog = false
                        viewModel.finishManualReview()
                    }
                ) {
                    Text("Confirmar", color = NeonCyan, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text("Cancelar", color = TextSecondary)
                }
            },
            containerColor = DarkBgStart.copy(alpha = 0.95f),
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            modifier = Modifier.border(1.dp, NeonMagenta.copy(alpha = 0.5f), RoundedCornerShape(28.dp))
        )
    }
}

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBackClick: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    
    // Reload settings when entering
    LaunchedEffect(Unit) {
        viewModel.loadSettings()
    }

    LaunchedEffect(state.isSaved) {
        if (state.isSaved) {
            viewModel.resetSavedStatus()
            onBackClick()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(if (isLandscape) 12.dp else 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick) {
                    Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Settings",
                    style = AppTypography.titleLarge.copy(fontSize = 22.sp),
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(if (isLandscape) 8.dp else 24.dp))

            // Glassmorphic Settings Card
            GlassCard(
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) {
                if (isLandscape) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        // Left column: explanation + instructions box
                        Column(
                            modifier = Modifier
                                .weight(1.1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Google Gemini STT Configuration",
                                color = NeonCyan,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )

                            Text(
                                text = "To enable high-accuracy real-time Voice-to-Text transcription on all cards, please paste your Gemini API Key below.",
                                color = TextSecondary,
                                fontSize = 13.sp
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(NeonCyan.copy(alpha = 0.05f))
                                    .border(1.dp, NeonCyan.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                                    .padding(12.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "💡 How to get a free API Key?",
                                        color = NeonCyan,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = "1. Visit Google AI Studio (aistudio.google.com)\n2. Log in with your Google account\n3. Click 'Get API Key' and copy it here.",
                                        color = TextSecondary,
                                        fontSize = 11.sp,
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                        }

                        // Right column: Input text field + Save button
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            OutlinedTextField(
                                value = state.geminiApiKey,
                                onValueChange = { viewModel.updateApiKey(it) },
                                label = { Text("Gemini API Key", color = TextSecondary) },
                                placeholder = { Text("AIzaSy...", color = TextSecondary.copy(alpha = 0.5f)) },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonCyan,
                                    unfocusedBorderColor = TranslucentCardBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                )
                            )

                            Spacer(modifier = Modifier.weight(1f))

                            // Save button
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Brush.horizontalGradient(colors = listOf(NeonCyan, NeonMagenta)))
                                    .clickable { viewModel.saveSettings() },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Save Settings",
                                    color = DarkBgStart,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                        }
                    }
                } else {
                    // Portrait (Single Column scrollable column inside card)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        Text(
                            text = "Google Gemini STT Configuration",
                            color = NeonCyan,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )

                        Text(
                            text = "To enable high-accuracy real-time Voice-to-Text transcription on all cards, please paste your Gemini API Key below.",
                            color = TextSecondary,
                            fontSize = 13.sp
                        )

                        OutlinedTextField(
                            value = state.geminiApiKey,
                            onValueChange = { viewModel.updateApiKey(it) },
                            label = { Text("Gemini API Key", color = TextSecondary) },
                            placeholder = { Text("AIzaSy...", color = TextSecondary.copy(alpha = 0.5f)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = TranslucentCardBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(NeonCyan.copy(alpha = 0.05f))
                                .border(1.dp, NeonCyan.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "💡 How to get a free API Key?",
                                    color = NeonCyan,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = "1. Visit Google AI Studio (aistudio.google.com)\n2. Log in with your Google account\n3. Click 'Get API Key' and copy it here.",
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        // Save button
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.horizontalGradient(colors = listOf(NeonCyan, NeonMagenta)))
                                .clickable { viewModel.saveSettings() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Save Settings",
                                color = DarkBgStart,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DecksScreen(
    viewModel: DecksViewModel,
    onBackClick: () -> Unit
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.loadDecks()
    }

    if (state.showMessageDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissMessageDialog() },
            title = { Text(text = state.messageDialogTitle, color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = { Text(text = state.messageDialogBody, color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = { viewModel.dismissMessageDialog() }) {
                    Text("OK", color = NeonCyan, fontWeight = FontWeight.Bold)
                }
            },
            containerColor = DarkBgStart,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            modifier = Modifier.border(1.dp, NeonCyan.copy(alpha = 0.5f), RoundedCornerShape(28.dp))
        )
    }

    if (state.showMigrationWarning) {
        AlertDialog(
            onDismissRequest = { viewModel.cancelMigration() },
            title = { Text(text = "Migrar Formato", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = { Text(text = state.migrationWarningMessage, color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmMigration() }) {
                    Text("Continuar", color = NeonCyan, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelMigration() }) {
                    Text("Cancelar", color = TextSecondary)
                }
            },
            containerColor = DarkBgStart,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            modifier = Modifier.border(1.dp, NeonMagenta.copy(alpha = 0.5f), RoundedCornerShape(28.dp))
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(if (isLandscape) 12.dp else 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBackClick) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Configure Decks",
                        style = AppTypography.titleLarge.copy(fontSize = 22.sp),
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.horizontalGradient(colors = listOf(NeonCyan, NeonBlue)))
                        .clickable { viewModel.importDeck() }
                        .padding(vertical = 8.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Import Deck",
                        color = DarkBgStart,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (isLandscape) 8.dp else 24.dp))

            GlassCard(
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) {
                if (state.isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = NeonCyan)
                    }
                } else if (state.categories.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "No decks/categories available. Go create some questions first!",
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                            fontSize = 16.sp
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Available Categories (Decks)",
                            color = NeonCyan,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )

                        state.categories.forEach { category ->
                            val count = state.categoryCounts[category] ?: 0
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White.copy(alpha = 0.03f))
                                    .border(1.dp, TranslucentCardBorder, RoundedCornerShape(16.dp))
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = category,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                    Text(
                                        text = "$count question" + (if (count == 1) "" else "s"),
                                        color = TextSecondary,
                                        fontSize = 13.sp
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(1.dp, NeonMagenta, RoundedCornerShape(12.dp))
                                        .clickable { viewModel.exportDeck(category) }
                                        .padding(vertical = 6.dp, horizontal = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Share,
                                            contentDescription = "Export",
                                            tint = NeonMagenta,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Export",
                                            color = NeonMagenta,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
