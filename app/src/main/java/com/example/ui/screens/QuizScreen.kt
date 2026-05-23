package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.database.SavedMcq
import com.example.ui.viewmodel.MediMindViewModel
import kotlinx.coroutines.launch

@Composable
fun QuizScreen(
    viewModel: MediMindViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val quizDifficulty by viewModel.quizDifficulty.collectAsState()
    val generatedMcqs by viewModel.generatedMcqs.collectAsState()
    val isQuizLoading by viewModel.isQuizLoading.collectAsState()
    val currentQuestionIndex by viewModel.currentQuestionIndex.collectAsState()
    val selectedAnswerIndex by viewModel.selectedAnswerIndex.collectAsState()
    val answersSubmitted by viewModel.quizAnswersSubmitted.collectAsState()
    val quizScore by viewModel.quizScore.collectAsState()

    // Query saved MCQs counts to decide if user has items
    val savedMcqsCount by viewModel.savedMcqs.collectAsState()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // --- Header ---
        item {
            Column {
                Text(
                    text = "Medical Q-Bank",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "USMLE & MBBS Interactive Board Exams",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // --- Difficulty Selector ---
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color(0xFFDEE3E5)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Difficulty level",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    listOf("Easy", "Medium", "Hard").forEach { difficulty ->
                        val isSelected = quizDifficulty == difficulty
                        FilterChip(
                            selected = isSelected,
                            onClick = { viewModel.updateQuizDifficulty(difficulty) },
                            label = { Text(difficulty, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("quiz_difficulty_chip_$difficulty")
                        )
                    }
                }
            }
        }

         // --- Quiz Session Controller ---
        if (generatedMcqs.isEmpty()) {
            // Empty State
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFFDEE3E5)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Quiz,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        
                        Text(
                            text = "Generate or Load Board MCQs",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        
                        Text(
                            text = if (savedMcqsCount.isEmpty()) {
                                "There are no saved medical terms in the Q-Bank yet. Go to the 'Smart Notes' tab and analyze lecture files to automatically extract and populate MCQs!"
                            } else {
                                "Offline Q-Bank has ${savedMcqsCount.size} saved queries. Tap below to load a customized test."
                            },
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )

                        Button(
                            onClick = {
                                if (savedMcqsCount.isEmpty()) {
                                    // Inject a direct mock USMLE Board set into SQLite to help testing fast!
                                    scope.launch {
                                        viewModel.draftSampleMedicalNote(1) // Ensure text loaded
                                        viewModel.summarizeNotesAndGenerateArtifacts() // Will auto generate MCQ in database
                                        Toast.makeText(context, "Loaded Cardiovascular board test set!", Toast.LENGTH_SHORT).show()
                                    }
                                } else {
                                    viewModel.loadSavedMcqsAsQuiz()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                                .testTag("quiz_load_or_generate_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (savedMcqsCount.isEmpty()) "Load Mock Board Exam Prep" else "Start Quiz of 5 Questions", fontSize = 13.sp)
                        }
                    }
                }
            }
        } else {
            // Interactive Quiz Active
            val currentMcq = generatedMcqs.getOrNull(currentQuestionIndex)
            if (currentMcq != null) {
                // Progress
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Question ${currentQuestionIndex + 1} of ${generatedMcqs.size}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Score: $quizScore / ${generatedMcqs.size}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }

                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Color(0xFFDEE3E5)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = "CLINICAL SCENARIO • ${currentMcq.difficulty.uppercase()}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier
                                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )

                            Text(
                                text = currentMcq.question,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                lineHeight = 22.sp
                            )

                            // Choice options
                            val optionsList = currentMcq.optionsJson.split("|||")
                            optionsList.forEachIndexed { idx, option ->
                                val isSelected = selectedAnswerIndex == idx
                                val isCorrectOption = currentMcq.correctOptionIndex == idx

                                val containerColor = when {
                                    answersSubmitted && isCorrectOption -> Color(0xFF2E7D32).copy(alpha = 0.12f) // Light Green
                                    answersSubmitted && isSelected && !isCorrectOption -> Color(0xFFC62828).copy(alpha = 0.12f) // Light Red
                                    isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                                    else -> MaterialTheme.colorScheme.background
                                }

                                val borderColor = when {
                                    answersSubmitted && isCorrectOption -> Color(0xFF2E7D32)
                                    answersSubmitted && isSelected && !isCorrectOption -> Color(0xFFC62828)
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                }

                                Card(
                                    colors = CardDefaults.cardColors(containerColor = containerColor),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, borderColor),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !answersSubmitted) {
                                            viewModel.submitQuizAnswer(idx)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .background(
                                                    if (isSelected || (answersSubmitted && isCorrectOption)) borderColor else Color.Gray.copy(alpha = 0.1f),
                                                    CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = ('A'.code + idx).toChar().toString(),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected || (answersSubmitted && isCorrectOption)) Color.White else Color.Gray
                                            )
                                        }
                                        Text(
                                            text = option,
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            // Feedback/Explanation
                            AnimatedVisibility(
                                visible = answersSubmitted,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.04f), RoundedCornerShape(8.dp))
                                        .padding(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (selectedAnswerIndex == currentMcq.correctOptionIndex) Icons.Filled.CheckCircle else Icons.Filled.Error,
                                            contentDescription = null,
                                            tint = if (selectedAnswerIndex == currentMcq.correctOptionIndex) Color(0xFF2E7D32) else Color(0xFFC62828),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (selectedAnswerIndex == currentMcq.correctOptionIndex) "Correct! High Yield Pearl:" else "Incorrect. Review Logic:",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selectedAnswerIndex == currentMcq.correctOptionIndex) Color(0xFF2E7D32) else Color(0xFFC62828)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = currentMcq.explanation,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                                        lineHeight = 18.sp
                                    )
                                }
                            }

                            // Next Action button
                            if (answersSubmitted) {
                                val isLastQuestion = currentQuestionIndex == generatedMcqs.size - 1
                                Button(
                                    onClick = {
                                        if (isLastQuestion) {
                                            viewModel.loadSavedMcqsAsQuiz() // Restart / Reset
                                        } else {
                                            viewModel.advanceQuizQuestion()
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(40.dp)
                                        .testTag("quiz_next_or_finish_button")
                                ) {
                                    Text(if (isLastQuestion) "Finish Test Set" else "Advance Next Question", fontSize = 12.sp)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = if (isLastQuestion) Icons.Filled.DoneAll else Icons.Filled.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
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
