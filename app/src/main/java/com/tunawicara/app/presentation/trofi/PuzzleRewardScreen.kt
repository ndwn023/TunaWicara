package com.tunawicara.app.presentation.trofi

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest

/**
 * Composable for displaying the puzzle reward grid overlay
 * 
 * @param imageUrl URL or resource path of the base image (portrait 3:4 aspect ratio)
 * @param viewModel ViewModel managing puzzle state
 * @param modifier Modifier for the composable
 */
@Composable
fun PuzzleRewardScreen(
    imageUrl: Any, // Can be URL String, Uri, or drawable resource ID
    modifier: Modifier = Modifier,
    viewModel: PuzzleRewardViewModelWrapper = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(3f / 4f) // Portrait 3:4 aspect ratio
            .clip(RoundedCornerShape(20.dp))
    ) {
        // Base layer: Full image
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(imageUrl)
                .crossfade(true)
                .build(),
            contentDescription = "Puzzle reward image",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        
        // Overlay layer: Grid of tiles
        PuzzleGrid(
            unlockedPieces = state.unlockedPieces,
            lastUnlockedPiece = state.lastUnlockedPiece,
            modifier = Modifier.fillMaxSize()
        )
        
        // Progress indicator removed for cleaner look
        
        // Completion badge (optional)

    }
}

/**
 * Grid overlay with 4 columns x 5 rows (20 pieces)
 */
@Composable
private fun PuzzleGrid(
    unlockedPieces: Set<Int>,
    lastUnlockedPiece: Int?,
    modifier: Modifier = Modifier
) {
    val columns = 3
    val rows = 3
    
    Column(modifier = modifier) {
        for (row in 0 until rows) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                for (col in 0 until columns) {
                    val index = row * columns + col
                    val isUnlocked = unlockedPieces.contains(index)
                    val isJustUnlocked = index == lastUnlockedPiece
                    
                    PuzzleTile(
                        isUnlocked = isUnlocked,
                        isJustUnlocked = isJustUnlocked,
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(1f)
                    )
                }
            }
        }
    }
}

/**
 * Individual puzzle tile
 */
@Composable
private fun PuzzleTile(
    isUnlocked: Boolean,
    isJustUnlocked: Boolean,
    modifier: Modifier = Modifier
) {
    // Constraint layout to keep the grid stable even when items are invisible
    Box(
        modifier = modifier
    ) {
        // Show the tile with animation if it's locked or just unlocked
        AnimatedVisibility(
            visible = !isUnlocked || isJustUnlocked,
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black) // Black for locked state
                    .padding(2.dp), // Small gap between tiles
                contentAlignment = Alignment.Center
            ) {
                // Lock icon
                Icon(
                    imageVector = Icons.Default.Lock,
                contentDescription = "Locked piece",
                tint = Color.White.copy(alpha = 0.9f),
                modifier = Modifier.size(32.dp)
            )
        }
    }
    }
}

/**
 * Simple card preview for testing
 */
@Composable
fun PuzzleRewardCard(
    imageUrl: Any,
    modifier: Modifier = Modifier,
    viewModel: PuzzleRewardViewModelWrapper = hiltViewModel()
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Penghargaan Harian",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            
            Text(
                text = "Selesaikan latihan untuk membuka gambar!",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.Gray,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            PuzzleRewardScreen(
                imageUrl = imageUrl,
                viewModel = viewModel
            )
            
            // Debug button (remove in production)
            Button(
                onClick = { viewModel.unlockNextPiece() },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
            ) {
                Text("Unlock Next Piece (Debug)")
            }
        }
    }
}
