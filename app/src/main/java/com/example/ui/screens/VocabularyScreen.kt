package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.VOCABULARY_LIST
import com.example.data.VocabCategory
import com.example.data.VocabWord
import com.example.ui.components.EmptyStateView
import com.example.ui.components.tactileClick
import com.example.util.OfflineSpeaker

@Composable
fun VocabularyScreen(
    learnedIds: Set<String>,
    speaker: OfflineSpeaker,
    onToggleLearned: (String) -> Unit,
) {
    var selectedCategory by remember { mutableStateOf<VocabCategory?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var onlyLearned by remember { mutableStateOf(false) }
    var expandedId by remember { mutableStateOf<String?>(VOCABULARY_LIST.firstOrNull()?.id) }

    val filteredWords = remember(selectedCategory, searchQuery, onlyLearned, learnedIds) {
        val q = searchQuery.trim().lowercase()
        VOCABULARY_LIST.filter { word ->
            val matchesCat = selectedCategory == null || word.category == selectedCategory
            val matchesLearned = !onlyLearned || word.id in learnedIds
            val matchesQuery = q.isEmpty() ||
                word.english.lowercase().contains(q) ||
                word.hindi.lowercase().contains(q) ||
                word.pronunciation.lowercase().contains(q)
            matchesCat && matchesLearned && matchesQuery
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Vocabulary",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Offline English – Hindi dictionary (${filteredWords.size} words)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                    ) {
                        Text(
                            text = "${learnedIds.size} Saved",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search English or Hindi meanings...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vocab_search_input"),
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null && !onlyLearned,
                            onClick = {
                                selectedCategory = null
                                onlyLearned = false
                            },
                            label = { Text("All (${VOCABULARY_LIST.size})") },
                        )
                    }
                    item {
                        FilterChip(
                            selected = onlyLearned,
                            onClick = { onlyLearned = !onlyLearned },
                            label = { Text("Saved (${learnedIds.size})") },
                        )
                    }
                    items(VocabCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = {
                                selectedCategory = if (selectedCategory == cat) null else cat
                                onlyLearned = false
                            },
                            label = { Text(cat.label) },
                        )
                    }
                }
            }

            if (filteredWords.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "No matching words",
                        subtitle = "Clear your search or choose another category.",
                        actionLabel = "Show All Words",
                        onAction = {
                            searchQuery = ""
                            selectedCategory = null
                            onlyLearned = false
                        },
                        showIllustration = false,
                    )
                }
            } else {
                items(filteredWords, key = { it.id }) { word ->
                    VocabCard(
                        word = word,
                        isLearned = word.id in learnedIds,
                        expanded = expandedId == word.id,
                        onClick = {
                            val expanding = expandedId != word.id
                            expandedId = if (expanding) word.id else null
                            if (expanding) {
                                speaker.speakEnglish(word.english)
                            }
                        },
                        onSpeak = {
                            speaker.speakEnglish("${word.english}. ${word.exampleEn}")
                        },
                        onToggleLearned = { onToggleLearned(word.id) },
                        modifier = Modifier.animateItem(
                            fadeInSpec = tween(220),
                            fadeOutSpec = tween(160),
                            placementSpec = spring(dampingRatio = 0.85f, stiffness = 360f),
                        ),
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun VocabCard(
    word: VocabWord,
    isLearned: Boolean,
    expanded: Boolean,
    onClick: () -> Unit,
    onSpeak: () -> Unit,
    onToggleLearned: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = if (expanded) 4.dp else 1.5.dp,
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = spring(dampingRatio = 0.85f, stiffness = 340f))
            .clip(RoundedCornerShape(20.dp))
            .tactileClick(pressedScale = 0.985f, onClick = onClick)
            .testTag("vocab_card_${word.id}"),
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = word.english,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        ) {
                            Text(
                                text = word.partOfSpeech,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = word.hindi,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                IconButton(onClick = onSpeak) {
                    Icon(
                        imageVector = Icons.Rounded.VolumeUp,
                        contentDescription = "Pronounce ${word.english}",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }

                IconButton(onClick = onToggleLearned) {
                    Icon(
                        imageVector = if (isLearned) Icons.Rounded.BookmarkAdded else Icons.Rounded.BookmarkBorder,
                        contentDescription = if (isLearned) "Saved" else "Save word",
                        tint = if (isLearned) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(tween(200)) + expandVertically(spring(dampingRatio = 0.85f, stiffness = 360f)),
                exit = fadeOut(tween(150)) + shrinkVertically(spring(dampingRatio = 0.85f, stiffness = 360f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Pronunciation: ${word.pronunciation}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = word.exampleEn,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = word.exampleHi,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
