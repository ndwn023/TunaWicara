package com.tunawicara.app.presentation.trofi

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.tunawicara.app.R
import com.tunawicara.app.presentation.revoice.DarkText
import com.tunawicara.app.presentation.revoice.TurquoiseBlue

/**
 * Puzzle images for daily rewards (7 images)
 */
private val puzzleImages = listOf(
    R.drawable.puzzleimage_2,
    R.drawable.puzzleimage_3,
    R.drawable.puzzleimage_4,
    R.drawable.puzzleimage_5,
    R.drawable.puzzleimage_6,
    R.drawable.puzzleimage_7,
    R.drawable.puzzleimage_8
)

/**
 * Trofi Screen - Full screen puzzle carousel
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrofiScreen() {
    val pagerState = rememberPagerState(pageCount = { puzzleImages.size })
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5))
    ) {
        // Header with title and page indicator
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = TurquoiseBlue,
            shadowElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp, horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "🎨 Puzzle Harian",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                
                Text(
                    text = "Selesaikan latihan untuk membuka gambar!",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp)
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Page counter
                Text(
                    text = "Puzzle ${pagerState.currentPage + 1} dari ${puzzleImages.size}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.95f)
                )
            }
        }
        
        // Horizontal Pager with all puzzles
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            pageSpacing = 16.dp,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)
        ) { page ->
            PuzzleRewardCard(
                imageUrl = puzzleImages[page],
                puzzleId = page, // Each page has its own puzzle ID (0-6)
                puzzleNumber = page + 1,
                totalPuzzles = puzzleImages.size,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Individual puzzle reward card with its own state
 */
@Composable
fun PuzzleRewardCard(
    imageUrl: Int,
    puzzleId: Int,
    puzzleNumber: Int,
    totalPuzzles: Int,
    modifier: Modifier = Modifier
) {
    // Use remember to create a unique ViewModel key per puzzle
    val viewModel = hiltViewModel<PuzzleRewardViewModelWrapper>(key = "puzzle_vm_$puzzleId")
    
    // Set the puzzle ID when the composable is first created
    LaunchedEffect(puzzleId) {
        viewModel.setPuzzleId(puzzleId)
    }
    
    val state by viewModel.state.collectAsState()
    
    Card(
        modifier = modifier,
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Puzzle #$puzzleNumber",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkText
                    )
                    Text(
                        text = "Buka semua 9 bagian!",
                        fontSize = 13.sp,
                        color = Color.Gray
                    )
                }
                
                // Progress badge
                Surface(
                    color = if (state.isComplete) Color(0xFF4CAF50) else TurquoiseBlue,
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (state.isComplete) Icons.Default.CheckCircle else Icons.Default.Lock,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${state.unlockedPieces.size}/${state.totalPieces}",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Puzzle Image Container
            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth(0.75f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White) // Container background
                    .border(1.dp, Color.LightGray.copy(alpha = 0.5f), RoundedCornerShape(16.dp)) // Optional border
            ) {
                PuzzleRewardScreen(
                    imageUrl = imageUrl,
                    viewModel = viewModel,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Unlock button (Debug - remove in production)
                // Use LocalContext for toast
                val context = androidx.compose.ui.platform.LocalContext.current
                
                // Show toast when error occurs
                LaunchedEffect(state.error) {
                    state.error?.let {
                        android.widget.Toast.makeText(context, it, android.widget.Toast.LENGTH_LONG).show()
                    }
                }
                
                Button(
                    onClick = { 
                        viewModel.unlockNextPiece()
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.practiceSessionCount > 0) TurquoiseBlue else Color.Gray
                    ),
                    enabled = !state.isComplete && !state.isLoading,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (state.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (state.isComplete) "Selesai!" else "Buka Bagian (${state.practiceSessionCount})",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                
                // Reset button
                OutlinedButton(
                    onClick = { viewModel.resetPuzzle() },
                    modifier = Modifier.weight(0.5f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color.Gray
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            
            // Error message
            if (state.error != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = state.error!!,
                    fontSize = 12.sp,
                    color = Color.Red,
                    textAlign = TextAlign.Center
                )
            }
            
            // Extra spacing at the bottom for scrolling
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
