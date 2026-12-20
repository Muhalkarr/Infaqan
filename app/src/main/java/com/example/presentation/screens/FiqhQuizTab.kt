package com.example.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.grounding.FiqhQuizEngine
import com.example.core.grounding.FiqhQuizProgressStore
import com.example.core.grounding.FiqhStudySourceFilter
import com.example.core.grounding.rememberStudyTtsController
import com.example.presentation.components.ShareDalilCardButton

@Composable
fun FiqhQuizTab() {
    var isQuizMode by remember { mutableStateOf(false) }

    // Flashcard State
    var sourceFilter by remember { mutableStateOf(FiqhStudySourceFilter.ALL) }
    val flashcards = remember(sourceFilter) { FiqhQuizEngine.buildFlashcards(sourceFilter) }
    var cardIndex by remember(sourceFilter) { mutableIntStateOf(0) }
    var isFlipped by remember(sourceFilter) { mutableStateOf(false) }
    val masteredCardIds = remember { mutableStateMapOf<String, Boolean>() }

    // Quiz State
    val context = LocalContext.current
    val ttsController = rememberStudyTtsController()
    var progressState by remember { mutableStateOf(FiqhQuizProgressStore.loadProgress(context)) }
    var quizQuestions by remember { mutableStateOf(FiqhQuizEngine.generateQuizSession(8)) }
    var quizIndex by remember { mutableIntStateOf(0) }
    val selectedAnswers = remember { mutableStateMapOf<String, Int>() }
    var isQuizFinished by remember { mutableStateOf(false) }
    var currentStreak by remember { mutableIntStateOf(0) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("fiqh_quiz_tab_content"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Persistent Quiz Progress, Streak & Mastery Card
        item(key = "quiz_progress_dashboard") {
            val mastery = remember(progressState) { progressState.categoryMasteryList().take(4) }
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fiqh_quiz_progress_card"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Progres Belajar & Streak Kuis Fiqih",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text("Streak", fontSize = 10.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                Text(
                                    "${progressState.dailyStreakDays} hr",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text("Skor Terbaik", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSecondaryContainer)
                                Text(
                                    "${progressState.bestPercent}%",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text("Sesi / Akurasi", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    "${progressState.attempts.size} • ${progressState.averagePercent}%",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    if (mastery.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            text = "Penguasaan Kategori:",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        mastery.forEach { m ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(m.categoryLabel, fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurface)
                                    Text("${m.correct}/${m.total} (${m.percent}%)", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                                LinearProgressIndicator(
                                    progress = { m.ratio },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                )
                            }
                        }
                    }
                    if (progressState.attempts.isNotEmpty()) {
                        val recentSummary = progressState.attempts.take(5).joinToString("  •  ") { "${it.percent}%" }
                        Text(
                            text = "Riwayat Terbaru: $recentSummary",
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (progressState.missedQuestionIds.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                val reviewSet = FiqhQuizProgressStore.getReviewQuestions(progressState)
                                if (reviewSet.isNotEmpty()) {
                                    quizQuestions = reviewSet
                                    selectedAnswers.clear()
                                    quizIndex = 0
                                    currentStreak = 0
                                    isQuizFinished = false
                                    isQuizMode = true
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("fiqh_quiz_review_missed_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Ulang Soal Salah (${progressState.missedQuestionIds.size} Soal)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Mode Switcher
        item(key = "study_mode_toggle") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterChip(
                    selected = !isQuizMode,
                    onClick = { isQuizMode = false },
                    leadingIcon = { Icon(Icons.Default.Style, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Kartu Hafalan (${flashcards.size})") },
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("fiqh_quiz_mode_flashcard")
                )
                FilterChip(
                    selected = isQuizMode,
                    onClick = { isQuizMode = true },
                    leadingIcon = { Icon(Icons.Default.Quiz, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Kuis Fiqih (${quizQuestions.size} Soal)") },
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("fiqh_quiz_mode_quiz")
                )
            }
        }

        if (!isQuizMode) {
            // Filter Sumber Kartu
            item(key = "flashcard_source_filter") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FiqhStudySourceFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = sourceFilter == filter,
                            onClick = { sourceFilter = filter },
                            label = { Text(filter.label, fontSize = 12.sp) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }
            }

            if (flashcards.isNotEmpty()) {
                val safeIndex = cardIndex.coerceIn(0, flashcards.lastIndex)
                val currentCard = flashcards[safeIndex]
                val isMastered = masteredCardIds[currentCard.id] == true

                item(key = "flashcard_progress") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Kartu ${safeIndex + 1} dari ${flashcards.size}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Dikuasai: ${masteredCardIds.count { it.value }} kartu",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                item(key = "flashcard_card") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 230.dp)
                            .clickable { isFlipped = !isFlipped }
                            .testTag("fiqh_flashcard_surface"),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isFlipped) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                            else MaterialTheme.colorScheme.surface
                        ),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            1.5.dp,
                            if (isFlipped) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = currentCard.categoryLabel,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val isSpeakingThis = ttsController.activeItemId == currentCard.id
                                    androidx.compose.material3.IconButton(
                                        onClick = {
                                            val spoken = if (isFlipped) {
                                                "${currentCard.backAnswer}. Dalil: ${currentCard.dalilReference}"
                                            } else {
                                                currentCard.frontQuestion
                                            }
                                            ttsController.toggleSpeak(currentCard.id, spoken)
                                        },
                                        modifier = Modifier.testTag("fiqh_flashcard_tts_${currentCard.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (isSpeakingThis) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = if (isSpeakingThis) "Hentikan suara" else "Bacakan kartu",
                                            tint = if (isSpeakingThis) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    ShareDalilCardButton(
                                        badgeLabel = currentCard.categoryLabel,
                                        title = currentCard.frontQuestion,
                                        bodyText = currentCard.backAnswer,
                                        reference = currentCard.dalilReference,
                                        arabicQuote = currentCard.arabicQuote,
                                        studyNote = currentCard.financialApplication,
                                        testTag = "fiqh_flashcard_share_${currentCard.id}"
                                    )
                                    Icon(
                                        imageVector = Icons.Default.Flip,
                                        contentDescription = "Balik Kartu",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isFlipped) "Sisi Jawaban" else "Balik",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            if (!isFlipped) {
                                Text(
                                    text = currentCard.frontQuestion,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (!currentCard.arabicQuote.isNullOrBlank()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = currentCard.arabicQuote,
                                            fontSize = 15.sp,
                                            lineHeight = 26.sp,
                                            textAlign = TextAlign.End,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = currentCard.backAnswer,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Text(
                                    text = "Dalil: ${currentCard.dalilReference}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (currentCard.financialApplication.isNotBlank()) {
                                    Text(
                                        text = "Penerapan: ${currentCard.financialApplication}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "flashcard_controls") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (safeIndex > 0) {
                                    cardIndex = safeIndex - 1
                                    isFlipped = false
                                }
                            },
                            enabled = safeIndex > 0,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Sebelumnya", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Prev")
                        }
                        Button(
                            onClick = {
                                masteredCardIds[currentCard.id] = !isMastered
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isMastered) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .weight(1.3f)
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isMastered) "Sudah Hafal" else "Tandai Hafal", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                if (safeIndex < flashcards.lastIndex) {
                                    cardIndex = safeIndex + 1
                                    isFlipped = false
                                }
                            },
                            enabled = safeIndex < flashcards.lastIndex,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Next")
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Berikutnya", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        } else {
            // QUIZ MODE
            if (!isQuizFinished && quizQuestions.isNotEmpty()) {
                val safeQIndex = quizIndex.coerceIn(0, quizQuestions.lastIndex)
                val q = quizQuestions[safeQIndex]
                val chosen = selectedAnswers[q.id]
                val hasAnswered = chosen != null

                item(key = "quiz_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Soal ${safeQIndex + 1} dari ${quizQuestions.size} • ${q.categoryLabel}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Streak Benar: $currentStreak",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (safeQIndex + 1).toFloat() / quizQuestions.size },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                        )
                    }
                }

                item(key = "quiz_question_card") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = q.question,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            q.options.forEachIndexed { idx, opt ->
                                val isSelected = chosen == idx
                                val isCorrect = idx == q.correctIndex
                                val bgColor = when {
                                    !hasAnswered -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                    isCorrect -> MaterialTheme.colorScheme.primaryContainer
                                    isSelected -> MaterialTheme.colorScheme.errorContainer
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                                }
                                val borderColor = when {
                                    !hasAnswered -> MaterialTheme.colorScheme.outlineVariant
                                    isCorrect -> MaterialTheme.colorScheme.primary
                                    isSelected -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                }
                                Surface(
                                    color = bgColor,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.2.dp, borderColor),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clickable(enabled = !hasAnswered) {
                                            selectedAnswers[q.id] = idx
                                            currentStreak = if (idx == q.correctIndex) currentStreak + 1 else 0
                                        }
                                        .testTag("fiqh_quiz_option_$idx")
                                ) {
                                    Text(
                                        text = "${('A' + idx)}. $opt",
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected || (hasAnswered && isCorrect)) FontWeight.Bold else FontWeight.Normal,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }

                            if (hasAnswered) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = if (chosen == q.correctIndex) "Benar • ${q.dalilReference}" else "Kurang Tepat • ${q.dalilReference}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (chosen == q.correctIndex) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = q.explanation,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                Button(
                                    onClick = {
                                        if (safeQIndex < quizQuestions.lastIndex) {
                                            quizIndex = safeQIndex + 1
                                        } else {
                                            progressState = FiqhQuizProgressStore.recordQuizResult(
                                                context = context,
                                                questions = quizQuestions,
                                                selectedAnswers = selectedAnswers.toMap()
                                            )
                                            isQuizFinished = true
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("fiqh_quiz_next_button")
                                ) {
                                    Text(
                                        if (safeQIndex < quizQuestions.lastIndex) "Soal Berikutnya" else "Lihat Hasil Kuis"
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                val (correctCount, totalCount) = FiqhQuizEngine.evaluateScore(selectedAnswers, quizQuestions)
                val pct = if (totalCount > 0) (correctCount * 100) / totalCount else 0
                item(key = "quiz_summary_card") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("fiqh_quiz_result_card"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Hasil Kuis Fiqih Muamalah",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$correctCount / $totalCount Benar ($pct%)",
                                fontSize = 26.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = when {
                                    pct >= 85 -> "Mumtaz! Pemahaman dalil zakat, riba & muamalah Anda sangat kuat."
                                    pct >= 60 -> "Bagus! Terus perdalam catatan dalil Al-Qur'an, Hadits & Qawa'id."
                                    else -> "Semangat belajar! Gunakan Kartu Hafalan untuk mengulang kaidah dasar."
                                },
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = {
                                    quizQuestions = FiqhQuizEngine.generateQuizSession(8)
                                    selectedAnswers.clear()
                                    quizIndex = 0
                                    currentStreak = 0
                                    isQuizFinished = false
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("fiqh_quiz_restart_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Ulangi Kuis Acak")
                            }
                        }
                    }
                }
            }
        }
    }
}
