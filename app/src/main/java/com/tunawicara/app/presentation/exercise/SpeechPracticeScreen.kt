package com.tunawicara.app.presentation.exercise

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.tunawicara.app.domain.model.SpeechAnalysisResult

// Colors copied from LatihanScreen for consistency
val HeaderBlue = Color(0xFF5B9EE1)
val ButtonGreen = Color(0xFFCDFFC0)
val ButtonRed = Color(0xFFFFB4B4)
val ButtonYellow = Color(0xFFFFEBAF)
val TextDark = Color(0xFF333333)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeechPracticeScreen(
    viewModel: SpeechPracticeViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    val isRecording by viewModel.isRecording.collectAsState()
    val recognizedText by viewModel.recognizedText.collectAsState()
    val targetText by viewModel.targetText.collectAsState()
    val analysisResult by viewModel.analysisResult.collectAsState()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.toggleRecording()
        }
    }

    Scaffold(
        topBar = {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(HeaderBlue)
                        .statusBarsPadding()
                )
                TopAppBar(
                    title = {
                        Text(
                            "ReVoice",
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = HeaderBlue,
                        titleContentColor = TextDark
                    )
                )
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF5F5F5))
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Kembali",
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable { onNavigateBack() }
                            .padding(4.dp),
                        tint = TextDark
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = "Latihan Analisis",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = TextDark
                        )
                    )
                }

                // Image Placeholder
                Card(
                    modifier = Modifier
                        .size(200.dp)
                        .padding(8.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                     // Using a placeholder or the banana image from LatihanScreen example
                     Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                         AsyncImage(
                             model = "https://img.freepik.com/free-vector/banana-fruit-cartoon-vector-icon-illustration-food-nature-icon-concept-isolated-flat_138676-13651.jpg", // Banana example
                             contentDescription = targetText,
                             modifier = Modifier.padding(16.dp)
                         )
                     }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Target Text & Speaker
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    IconButton(
                        onClick = { /* TODO: TTS Playback */ },
                        modifier = Modifier
                            .size(48.dp)
                            .background(ButtonGreen, CircleShape)
                    ) {
                        Icon(Icons.Default.VolumeUp, contentDescription = "Play", tint = TextDark)
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = targetText,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                if (isRecording) {
                    Text(
                        text = "Mendengarkan...",
                        color = Color.Red,
                        style = MaterialTheme.typography.bodyLarge
                    )
                } else if (recognizedText.isNotEmpty() && analysisResult == null) {
                     // Show intermediate text before full analysis result logic triggers (if async)
                     Text(
                        text = "Terdengar: \"$recognizedText\"",
                        color = Color.Gray,
                        style = MaterialTheme.typography.bodyMedium
                     )
                }

                Spacer(modifier = Modifier.weight(1f))

                // Control Buttons
                Button(
                    onClick = {
                        viewModel.toggleRecording()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .shadow(4.dp, RoundedCornerShape(28.dp)),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isRecording) ButtonRed else ButtonGreen,
                        contentColor = TextDark
                    ),
                    shape = RoundedCornerShape(28.dp)
                ) {
                    Icon(
                        imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                        contentDescription = if (isRecording) "Stop" else "Mulai Rekam"
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isRecording) "Berhenti Rekam" else "Mulai Rekam",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(32.dp))
            }

            // Analysis Result Dialog
            analysisResult?.let { result ->
                AnalysisResultDialog(
                    result = result,
                    onDismiss = { viewModel.dismissResult() },
                    onRetry = {
                        viewModel.dismissResult()
                    }
                )
            }
        }
    }
}

@Composable
fun AnalysisResultDialog(
    result: SpeechAnalysisResult,
    onDismiss: () -> Unit,
    onRetry: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Hasil Analisis",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
                
                Spacer(modifier = Modifier.height(24.dp))
                
                // Score Cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ScoreItem(label = "Akurasi", score = result.accuracy, color = Color(0xFF4CAF50))
                    ScoreItem(label = "Kejelasan", score = result.clarity, color = Color(0xFF2196F3))
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                // Overall Score
                CircularScore(score = result.overallScore)
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = result.feedback,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextDark
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Anda mengucapkan: \"${result.recognizedText}\"",
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                   modifier = Modifier.fillMaxWidth(),
                   horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onRetry,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = ButtonYellow, contentColor = TextDark)
                    ) {
                        Text("Rekam Ulang")
                    }
                    Button(
                        onClick = onDismiss, // Or Navigate Next
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = HeaderBlue, contentColor = Color.White)
                    ) {
                        Text("Lanjut")
                    }
                }
            }
        }
    }
}

@Composable
fun ScoreItem(label: String, score: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "$score%",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(
            text = label,
            fontSize = 14.sp,
            color = Color.Gray
        )
    }
}

@Composable
fun CircularScore(score: Int) {
    Box(contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            progress = { 1f },
            modifier = Modifier.size(100.dp),
            color = Color.LightGray,
            strokeWidth = 8.dp,
        )
        CircularProgressIndicator(
            progress = { score / 100f },
            modifier = Modifier.size(100.dp),
            color = HeaderBlue,
            strokeWidth = 8.dp,
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${score}",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            Text(
               text = "Overall",
               fontSize = 12.sp,
               color = Color.Gray
            )
        }
    }
}
