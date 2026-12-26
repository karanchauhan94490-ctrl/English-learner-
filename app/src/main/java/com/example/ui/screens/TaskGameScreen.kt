package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.SENTENCE_CHALLENGES
import com.example.data.SentenceChallenge
import com.example.ui.components.tactileClick
import com.example.util.OfflineSpeaker
import com.example.util.SoundEffects
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private data class WordTile(
    val id: Int,
    val text: String,
)

private val CHALLENGE_BY_ID: Map<String, SentenceChallenge> = SENTENCE_CHALLENGES.associateBy { it.id }

@Composable
fun TaskGameScreen(
    streak: Int,
    xp: Int,
    levelNumber: Int,
    levelProgress: Float,
    xpRemainingToNextLevel: Int,
    rankName: String,
    autoSpeakEnabled: Boolean,
    solvedTotal: Int,
    activeChallengeId: String?,
    speaker: OfflineSpeaker,
    sfx: SoundEffects,
    onNextChallenge: () -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onCorrectAnswer: (xpGain: Int, onLevelUp: (Int, String?) -> Unit) -> Unit,
    onWrongAnswer: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val currentChallenge = activeChallengeId?.let { CHALLENGE_BY_ID[it] }

    val smoothLevelProgress by animateFloatAsState(
        targetValue = levelProgress,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 120f),
        label = "level_progress",
    )

    val fireGradient = remember {
        Brush.verticalGradient(
            colors = listOf(Color(0xFFFF4500), Color(0xFFFF8C00), Color(0xFFFFC107))
        )
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Top Score, Voice Toggle & Fire Streak Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Task Game",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "$rankName · Level $levelNumber",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (autoSpeakEnabled) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(44.dp)
                            .clip(CircleShape)
                            .tactileClick(pressedScale = 0.88f) {
                                onToggleAutoSpeak(!autoSpeakEnabled)
                            }
                            .testTag("game_voice_toggle"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (autoSpeakEnabled) Icons.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                contentDescription = if (autoSpeakEnabled) "Disable auto-speak" else "Enable auto-speak",
                                tint = if (autoSpeakEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFFFE5D0),
                        border = BorderStroke(1.dp, Color(0xFFFF6D00).copy(alpha = 0.45f)),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = "Streak",
                                tint = Color(0xFFE65100),
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "$streak",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFFBF360C),
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = "$xp XP",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        )
                    }
                }
            }

            // Smooth Automatic Level Progress Bar
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TrendingUp,
                            contentDescription = null,
                            tint = Color(0xFFFF6D00),
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "$xpRemainingToNextLevel XP to Level ${levelNumber + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = "$solvedTotal solved",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                LinearProgressIndicator(
                    progress = { smoothLevelProgress },
                    color = Color(0xFFFF6D00),
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                )
            }

            if (currentChallenge != null) {
                AnimatedContent(
                    targetState = currentChallenge,
                    transitionSpec = {
                        (slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { w -> w / 5 } +
                            fadeIn(tween(240, easing = FastOutSlowInEasing))) togetherWith
                            (slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { w -> -w / 6 } +
                                fadeOut(tween(160)))
                    },
                    contentKey = { it.id },
                    label = "sentence_transition",
                ) { current ->
                    SentenceChallengeBoard(
                        challenge = current,
                        streak = streak,
                        autoSpeakEnabled = autoSpeakEnabled,
                        fireGradient = fireGradient,
                        speaker = speaker,
                        sfx = sfx,
                        onCorrect = { onLevelUp ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onCorrectAnswer(current.xpReward) { newLevel, newRankName ->
                                if (autoSpeakEnabled) sfx.playRankUp()
                                onLevelUp(newLevel, newRankName)
                            }
                        },
                        onWrong = onWrongAnswer,
                        onNext = onNextChallenge,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SentenceChallengeBoard(
    challenge: SentenceChallenge,
    streak: Int,
    autoSpeakEnabled: Boolean,
    fireGradient: Brush,
    speaker: OfflineSpeaker,
    sfx: SoundEffects,
    onCorrect: (onLevelUp: (Int, String?) -> Unit) -> Unit,
    onWrong: () -> Unit,
    onNext: () -> Unit,
) {
    val initialTiles = remember(challenge.id) {
        val allWords = challenge.englishWords + challenge.distractors
        val rng = Random(challenge.id.hashCode() * 31 + 17)
        val shuffled = allWords.mapIndexed { idx, w -> WordTile(idx, w) }.shuffled(rng)
        if (shuffled.map { it.text } == challenge.englishWords && shuffled.size > 1) {
            shuffled.reversed()
        } else shuffled
    }

    var selectedTiles by remember(challenge.id) { mutableStateOf<List<WordTile>>(emptyList()) }
    var isFireCelebration by remember(challenge.id) { mutableStateOf(false) }
    var isWrongAttempt by remember(challenge.id) { mutableStateOf(false) }
    var celebrationTitle by remember(challenge.id) { mutableStateOf("FIRE! Perfect!") }

    val fireBurstProgress = remember(challenge.id) { Animatable(0f) }
    val shakeOffset = remember(challenge.id) { Animatable(0f) }

    val availableTiles = remember(initialTiles, selectedTiles) {
        val usedIds = selectedTiles.map { it.id }.toSet()
        initialTiles.filter { it.id !in usedIds }
    }

    LaunchedEffect(challenge.id, autoSpeakEnabled) {
        if (autoSpeakEnabled && !isFireCelebration) {
            speaker.speakHindiOrFallback(
                hindiText = challenge.prompt,
                fallbackEnglish = challenge.romanizedHint,
            )
        }
    }

    LaunchedEffect(selectedTiles) {
        if (isFireCelebration) return@LaunchedEffect
        val target = challenge.englishWords
        if (selectedTiles.size == target.size) {
            val userSentence = selectedTiles.map { it.text }
            if (userSentence == target) {
                isFireCelebration = true
                isWrongAttempt = false
                if (autoSpeakEnabled) {
                    sfx.playCorrect()
                }
                onCorrect { newLevel, newRankName ->
                    celebrationTitle = when {
                        newRankName != null -> "RANK UP! $newRankName!"
                        else -> "LEVEL UP! Level $newLevel!"
                    }
                }
                if (autoSpeakEnabled) {
                    kotlinx.coroutines.delay(240L)
                    speaker.speakEnglish(challenge.fullEnglish, flush = true, rate = 0.90f)
                }
                fireBurstProgress.snapTo(0f)
                fireBurstProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                )
            } else {
                isWrongAttempt = true
                if (autoSpeakEnabled) {
                    sfx.playWrong()
                }
                onWrong()
                for (delta in listOf(16f, -16f, 10f, -10f, 5f, -5f, 0f)) {
                    shakeOffset.animateTo(delta, animationSpec = tween(38))
                }
                kotlinx.coroutines.delay(320L)
                // Automatically drop wrong tiles right back down to the word bank.
                selectedTiles = emptyList()
                isWrongAttempt = false
            }
        } else {
            isWrongAttempt = false
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Prompt Card
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = if (isFireCelebration) 10.dp else 3.dp,
            border = BorderStroke(
                width = if (isFireCelebration) 2.dp else 0.dp,
                color = if (isFireCelebration) Color(0xFFFF6D00) else Color.Transparent,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                if (isFireCelebration) {
                    FireParticlesCanvas(
                        progress = fireBurstProgress.value,
                        modifier = Modifier.matchParentSize(),
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = "Translate to English · +${challenge.xpReward} XP",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = challenge.prompt,
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        // Answer Tray
        Text(
            text = "Tap word tiles in the correct order:",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = when {
                isFireCelebration -> Color(0xFFFFF3E0)
                isWrongAttempt -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
            },
            border = BorderStroke(
                width = 2.dp,
                color = when {
                    isFireCelebration -> Color(0xFFFF6D00)
                    isWrongAttempt -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                },
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 98.dp)
                .animateContentSize(animationSpec = spring(dampingRatio = 0.82f, stiffness = 320f))
                .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                .testTag("game_answer_tray"),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                contentAlignment = if (selectedTiles.isEmpty()) Alignment.Center else Alignment.TopStart,
            ) {
                if (selectedTiles.isEmpty()) {
                    Text(
                        text = "Tap the English tiles below to build your answer",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        textAlign = TextAlign.Center,
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        selectedTiles.forEach { tile ->
                            WordTileButton(
                                text = tile.text,
                                isPlaced = true,
                                isFire = isFireCelebration,
                                enabled = !isFireCelebration,
                                onClick = {
                                    selectedTiles = selectedTiles.filter { it.id != tile.id }
                                },
                            )
                        }
                    }
                }
            }
        }

        // Instant Fire Celebration Banner
        AnimatedVisibility(
            visible = isFireCelebration,
            enter = fadeIn(tween(200)) + scaleIn(
                initialScale = 0.80f,
                animationSpec = spring(dampingRatio = 0.58f, stiffness = 360f),
            ),
        ) {
            val pulseTransition = rememberInfiniteTransition(label = "fire_pulse")
            val glowAlpha by pulseTransition.animateFloat(
                initialValue = 0.90f,
                targetValue = 1.0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(420, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "glow_alpha",
            )
            Surface(
                shape = RoundedCornerShape(22.dp),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fire_celebration_banner"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(fireGradient, alpha = glowAlpha)
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = "Fire celebration",
                            tint = Color.White,
                            modifier = Modifier.size(34.dp),
                        )
                        Column {
                            Text(
                                text = celebrationTitle,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                            Text(
                                text = "+${challenge.xpReward} XP · Streak $streak",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.94f),
                            )
                        }
                    }

                    Button(
                        onClick = onNext,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFFD84315),
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("game_next_button"),
                    ) {
                        Text("Next")
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = isWrongAttempt,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(120)),
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Wrong order — try again!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
        }

        // Scrambled Word Bank
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(animationSpec = spring(dampingRatio = 0.82f, stiffness = 320f))
                .padding(vertical = 4.dp),
        ) {
            availableTiles.forEach { tile ->
                WordTileButton(
                    text = tile.text,
                    isPlaced = false,
                    isFire = false,
                    enabled = !isFireCelebration,
                    onClick = {
                        if (autoSpeakEnabled) {
                            sfx.playTap()
                            speaker.speakEnglish(tile.text, flush = true, rate = 1.0f)
                        }
                        selectedTiles = selectedTiles + tile
                    },
                )
            }
        }

        // Action row
        if (!isFireCelebration) {
            OutlinedButton(
                onClick = { selectedTiles = emptyList() },
                enabled = selectedTiles.isNotEmpty(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("game_clear_button"),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Clear")
            }
        } else {
            OutlinedButton(
                onClick = { speaker.speakEnglish(challenge.fullEnglish) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Listen Again")
            }
        }
    }
}

@Composable
private fun WordTileButton(
    text: String,
    isPlaced: Boolean,
    isFire: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val bgColor = when {
        isFire -> Color(0xFFFF6D00)
        isPlaced -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.surface
    }
    val fgColor = when {
        isFire || isPlaced -> Color.White
        else -> MaterialTheme.colorScheme.onSurface
    }
    val borderColor = when {
        isFire -> Color(0xFFD84315)
        isPlaced -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(1.5.dp, borderColor),
        shadowElevation = if (isPlaced) 4.dp else 3.dp,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .tactileClick(enabled = enabled, pressedScale = 0.90f, onClick = onClick)
            .testTag("tile_$text"),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = fgColor,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 13.dp),
        )
    }
}

@Composable
private fun FireParticlesCanvas(
    progress: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val colors = listOf(
            Color(0xFFFF3D00),
            Color(0xFFFF6D00),
            Color(0xFFFF9100),
            Color(0xFFFFC400),
            Color(0xFFFFEA00),
        )
        val count = 24
        val maxRadius = size.minDimension * 0.95f
        for (i in 0 until count) {
            val angle = (i.toFloat() / count) * (Math.PI * 2.0) - Math.PI / 2.0
            val dist = maxRadius * (0.25f + 0.75f * progress) * (0.75f + (i % 3) * 0.12f)
            val px = cx + (cos(angle) * dist).toFloat()
            val py = cy + (sin(angle) * dist).toFloat() - progress * 24f
            val alpha = (1f - progress).coerceIn(0f, 1f) * 0.85f
            val radius = (13f - 6f * progress).coerceAtLeast(3f)
            drawCircle(
                color = colors[i % colors.size].copy(alpha = alpha),
                radius = radius,
                center = Offset(px, py),
            )
        }
        drawCircle(
            color = Color(0xFFFF9100).copy(alpha = (1f - progress).coerceIn(0f, 1f) * 0.25f),
            radius = size.maxDimension * 0.55f * progress,
            center = Offset(cx, cy),
        )
    }
}
