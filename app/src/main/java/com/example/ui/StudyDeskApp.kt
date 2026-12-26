package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.SENTENCE_CHALLENGES
import com.example.data.levelInfoForXp
import com.example.data.local.LocalProgress
import com.example.data.local.OfflinePrefs
import com.example.data.rankForXp
import com.example.ui.screens.HomeHubScreen
import com.example.ui.screens.LoadingScreen
import com.example.ui.screens.RankScreen
import com.example.ui.screens.TaskGameScreen
import com.example.ui.screens.VocabularyScreen
import com.example.util.OfflineSpeaker
import com.example.util.SoundEffects
import com.example.util.rememberOfflineSpeaker
import com.example.util.rememberSoundEffects
import kotlinx.coroutines.launch

enum class AppDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home),
    VOCAB("Vocab", Icons.Rounded.Translate, Icons.Outlined.Translate),
    GAME("Game", Icons.Rounded.LocalFireDepartment, Icons.Outlined.LocalFireDepartment),
    RANK("Rank", Icons.Rounded.EmojiEvents, Icons.Outlined.EmojiEvents),
}

@Composable
fun StudyDeskApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val speaker = rememberOfflineSpeaker()
    val sfx = rememberSoundEffects()
    val prefs = remember(context) { OfflinePrefs(context.applicationContext) }
    val validChallengeIds = remember { SENTENCE_CHALLENGES.map { it.id }.toSet() }
    val progress by prefs.progressFlow.collectAsStateWithLifecycle(initialValue = LocalProgress())

    // Keep the exact same sentence while navigating between tabs inside this app session.
    // It only changes when the user taps Next or closes and restarts the app!
    var sessionChallengeId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(progress.isLoaded) {
        if (progress.isLoaded && sessionChallengeId == null) {
            val firstForSession = progress.queueOrder.firstOrNull { it in validChallengeIds }
                ?: SENTENCE_CHALLENGES.first().id
            sessionChallengeId = firstForSession
            // Rotate immediately so the NEXT full app restart loads a fresh sentence.
            prefs.rotateChallengeToBack(firstForSession)
        }
    }

    var showLoading by remember { mutableStateOf(true) }
    var currentDest by remember { mutableStateOf(AppDestination.HOME) }

    AnimatedContent(
        targetState = showLoading,
        transitionSpec = {
            fadeIn(tween(320)) togetherWith fadeOut(tween(240))
        },
        label = "splash_to_home",
    ) { loading ->
        if (loading) {
            LoadingScreen(onFinished = { showLoading = false })
        } else {
            if (currentDest != AppDestination.HOME) {
                BackHandler { currentDest = AppDestination.HOME }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                val renderContent: @Composable (Modifier) -> Unit = { mod ->
                    AnimatedContent(
                        targetState = currentDest,
                        transitionSpec = {
                            val forward = targetState.ordinal >= initialState.ordinal
                            (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { w -> if (forward) w / 7 else -w / 7 } +
                                fadeIn(tween(240, easing = FastOutSlowInEasing))) togetherWith
                                (slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { w -> if (forward) -w / 9 else w / 9 } +
                                    fadeOut(tween(160)))
                        },
                        modifier = mod,
                        label = "tab_transition",
                    ) { dest ->
                        DestinationContent(
                            destination = dest,
                            progress = progress,
                            activeChallengeId = sessionChallengeId,
                            speaker = speaker,
                            sfx = sfx,
                            onNavigate = {
                                speaker.stop()
                                currentDest = it
                            },
                            onToggleLearnedWord = { id ->
                                scope.launch { prefs.toggleLearnedWord(id) }
                            },
                            onNextChallenge = {
                                val currentId = sessionChallengeId
                                val nextId = progress.queueOrder.firstOrNull { it != currentId && it in validChallengeIds }
                                    ?: SENTENCE_CHALLENGES.firstOrNull { it.id != currentId }?.id
                                    ?: SENTENCE_CHALLENGES.first().id
                                sessionChallengeId = nextId
                                scope.launch { prefs.rotateChallengeToBack(nextId) }
                            },
                            onToggleAutoSpeak = { enabled ->
                                scope.launch { prefs.setAutoSpeakEnabled(enabled) }
                            },
                            onGameCorrect = { xpGain, onLevelUp ->
                                scope.launch {
                                    val (oldXp, newXp) = prefs.recordCorrectSentence(xpGain)
                                    val oldLevel = levelInfoForXp(oldXp).level
                                    val newLevel = levelInfoForXp(newXp).level
                                    val oldRank = rankForXp(oldXp)
                                    val newRank = rankForXp(newXp)
                                    val rankUpName = if (newRank.id != oldRank.id) newRank.name else null
                                    if (newLevel > oldLevel || rankUpName != null) {
                                        onLevelUp(newLevel, rankUpName)
                                    }
                                }
                            },
                            onGameWrong = {
                                scope.launch { prefs.recordWrongSentence() }
                            },
                        )
                    }
                }

                if (useRail) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing),
                    ) {
                        NavigationRail {
                            AppDestination.entries.forEach { dest ->
                                val selected = currentDest == dest
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentDest = dest },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label,
                                        )
                                    },
                                    label = { Text(dest.label) },
                                )
                            }
                        }
                        renderContent(Modifier.weight(1f))
                    }
                } else {
                    Scaffold(
                        contentWindowInsets = WindowInsets.safeDrawing,
                        bottomBar = {
                            NavigationBar(windowInsets = WindowInsets.navigationBars) {
                                AppDestination.entries.forEach { dest ->
                                    val selected = currentDest == dest
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentDest = dest },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label,
                                            )
                                        },
                                        label = { Text(dest.label) },
                                    )
                                }
                            }
                        },
                    ) { innerPadding ->
                        renderContent(
                            Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DestinationContent(
    destination: AppDestination,
    progress: LocalProgress,
    activeChallengeId: String?,
    speaker: OfflineSpeaker,
    sfx: SoundEffects,
    onNavigate: (AppDestination) -> Unit,
    onToggleLearnedWord: (String) -> Unit,
    onNextChallenge: () -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onGameCorrect: (xpGain: Int, onLevelUp: (Int, String?) -> Unit) -> Unit,
    onGameWrong: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        when (destination) {
            AppDestination.HOME -> HomeHubScreen(
                learnedWordsCount = progress.learnedWordIds.size,
                gameStreak = progress.gameStreak,
                gameXp = progress.gameXp,
                levelNumber = progress.levelNumber,
                currentRank = progress.currentRank,
                nextRank = progress.nextRank,
                rankProgress = progress.rankProgress,
                onOpenVocabulary = { onNavigate(AppDestination.VOCAB) },
                onOpenTaskGame = { onNavigate(AppDestination.GAME) },
                onOpenRank = { onNavigate(AppDestination.RANK) },
            )
            AppDestination.VOCAB -> VocabularyScreen(
                learnedIds = progress.learnedWordIds,
                speaker = speaker,
                onToggleLearned = onToggleLearnedWord,
            )
            AppDestination.GAME -> TaskGameScreen(
                streak = progress.gameStreak,
                xp = progress.gameXp,
                levelNumber = progress.levelNumber,
                levelProgress = progress.levelProgress,
                xpRemainingToNextLevel = progress.xpRemainingToNextLevel,
                rankName = progress.currentRank.name,
                autoSpeakEnabled = progress.autoSpeakEnabled,
                solvedTotal = progress.solvedTotal,
                activeChallengeId = activeChallengeId,
                speaker = speaker,
                sfx = sfx,
                onNextChallenge = onNextChallenge,
                onToggleAutoSpeak = onToggleAutoSpeak,
                onCorrectAnswer = onGameCorrect,
                onWrongAnswer = onGameWrong,
            )
            AppDestination.RANK -> RankScreen(progress = progress)
        }
    }
}
