package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.database.Flashcard
import com.example.ui.theme.StreakGold
import com.example.ui.viewmodel.MediMindViewModel

@Composable
fun FlashcardsScreen(
    viewModel: MediMindViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val allCards by viewModel.allFlashcards.collectAsState()
    val checkReviewQueue by viewModel.reviewFlashcards.collectAsState()

    var activeCardIndex by remember { mutableStateOf(0) }
    var isCardRevealed by remember { mutableStateOf(false) }

    // Manual card dialog
    var showManualCardDialog by remember { mutableStateOf(false) }
    var manualFront by remember { mutableStateOf("") }
    var manualBack by remember { mutableStateOf("") }

    // Pivot table between Full queue vs Spaced Repetition queues
    var filterFavoritesOnly by remember { mutableStateOf(false) }

    val cardsList = when {
        filterFavoritesOnly -> allCards.filter { it.isFavorite }
        else -> allCards
    }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Clinical Decal Flashcards",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Spaced Repetition Review Deck",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }

                IconButton(
                    onClick = { showManualCardDialog = true },
                    modifier = Modifier.background(MaterialTheme.colorScheme.primary, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Add custom flashcard",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }

        // --- Active filters row ---
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = !filterFavoritesOnly,
                    onClick = { filterFavoritesOnly = false },
                    label = { Text("All Cards (${allCards.size})", fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors()
                )
                FilterChip(
                    selected = filterFavoritesOnly,
                    onClick = { filterFavoritesOnly = true },
                    label = { Text("Bookmarks (${allCards.count { it.isFavorite }})", fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors()
                )
            }
        }

         // --- Core active cards swiper ---
        if (cardsList.isEmpty()) {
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
                        Icon(
                            imageVector = Icons.Filled.LibraryBooks,
                            contentDescription = null,
                            tint = Color.Gray,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Your Deck is Empty",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Draft notes and analyze them inside 'Smart Notes' to auto-generate spaced repetition decks, or tap '+' on top right to manually design one!",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        } else {
            // Keep bounds checked
            val safeIndex = activeCardIndex.coerceIn(0, cardsList.size - 1)
            val activeCard = cardsList[safeIndex]

            item {
                Text(
                    text = "Reviewing Card ${safeIndex + 1} of ${cardsList.size}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            item {
                // Large Flippable card
                val rotationY by animateFloatAsState(
                    targetValue = if (isCardRevealed) 180f else 0f,
                    label = "CardFlipAnimation"
                )

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (isCardRevealed) Color(0xFFF0F4F8) else Color.White
                    ),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, if (isCardRevealed) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else Color(0xFFDEE3E5)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .graphicsLayer {
                            this.rotationY = rotationY
                            cameraDistance = 12 * density
                        }
                        .clickable { isCardRevealed = !isCardRevealed }
                        .testTag("flashcard_reviewer_card")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp)
                    ) {
                        // Header info
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.Autorenew, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Box ${activeCard.box} / 5",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            // Favorite toggle
                            IconButton(
                                onClick = { viewModel.toggleFlashcardFavorite(activeCard) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = if (activeCard.isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                                    contentDescription = "Save favorite card",
                                    tint = StreakGold
                                )
                            }
                        }

                        // Center content depending on rotation Y
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    // Prevent text from printing mirrored once card is turned 180
                                    this.rotationY = if (isCardRevealed) -180f else 0f
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = if (!isCardRevealed) "DIAGNOSTIC TERM" else "CLINICAL DEFINITION",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                                    letterSpacing = 1.sp
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (!isCardRevealed) activeCard.front else activeCard.back,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    lineHeight = 22.sp
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = if (!isCardRevealed) "Tap Card to Flip Answer" else "Tap Card to See Front",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                )
                            }
                        }
                    }
                }
            }

            // --- Spaced Repetition Grading Actions ---
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            viewModel.answerFlashcardReview(activeCard, isCorrect = false)
                            Toast.makeText(context, "Rescheduled to Box 1 for upcoming review!", Toast.LENGTH_SHORT).show()
                            isCardRevealed = false
                            if (activeCardIndex < cardsList.size - 1) {
                                activeCardIndex++
                            } else {
                                activeCardIndex = 0
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.08f),
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.2f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Incorrect", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            viewModel.answerFlashcardReview(activeCard, isCorrect = true)
                            Toast.makeText(context, "Nice! Level increased to Box ${(activeCard.box + 1).coerceAtMost(5)}", Toast.LENGTH_SHORT).show()
                            isCardRevealed = false
                            if (activeCardIndex < cardsList.size - 1) {
                                activeCardIndex++
                            } else {
                                activeCardIndex = 0
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF2E7D32).copy(alpha = 0.08f),
                            contentColor = Color(0xFF2E7D32)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFF2E7D32).copy(alpha = 0.2f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Correct !", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // --- Deck view table list ---
        item {
            Text(
                text = "My Card Deck Library (${allCards.size})",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

         if (allCards.isNotEmpty()) {
            items(allCards) { card ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFFDEE3E5)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = card.front,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = card.back,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                maxLines = 1
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (card.isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                                contentDescription = null,
                                tint = StreakGold,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable { viewModel.toggleFlashcardFavorite(card) }
                            )

                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Delete",
                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f),
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable { viewModel.deleteFlashcard(card) }
                            )
                        }
                    }
                }
            }
        }
    }

    // --- Manual Card Dialog Compiler ---
    if (showManualCardDialog) {
        AlertDialog(
            onDismissRequest = { showManualCardDialog = false },
            title = { Text("Assemble Custom Flashcard") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = manualFront,
                        onValueChange = { manualFront = it },
                        placeholder = { Text("Front e.g. Mitochondria") },
                        label = { Text("Concept / Term / Question") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = manualBack,
                        onValueChange = { manualBack = it },
                        placeholder = { Text("Back e.g. Powerhouse of the cell producing ATP") },
                        label = { Text("Definition / Clinical Explanation") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (manualFront.trim().isEmpty() || manualBack.trim().isEmpty()) {
                            Toast.makeText(context, "Please complete fields!", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        viewModel.addNewManualFlashcard(manualFront, manualBack)
                        manualFront = ""
                        manualBack = ""
                        showManualCardDialog = false
                        Toast.makeText(context, "Flashcard added!", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("Add Card")
                }
            },
            dismissButton = {
                TextButton(onClick = { showManualCardDialog = false }) {
                    Text("Dismiss")
                }
            }
        )
    }
}
