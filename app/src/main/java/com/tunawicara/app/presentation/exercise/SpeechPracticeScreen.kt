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

private val ModelBlue = Color(0xFF3F51B5)
private val ModelBlueLight = Color(0xFFE8EAF6)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeechPracticeScreen(
    viewModel: SpeechPracticeViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    val isUnifiedRecording by viewModel.isUnifiedRecording.collectAsState()
    val recognizedText by viewModel.recognizedText.collectAsState()
    val targetText by viewModel.targetText.collectAsState()
    val analysisResult by viewModel.analysisResult.collectAsState()
    val modelResult by viewModel.modelResult.collectAsState()
    val modelError by viewModel.modelError.collectAsState()

    val unifiedPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) viewModel.toggleUnifiedRecording()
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
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        AsyncImage(
                            model = "https://img.freepik.com/free-vector/banana-fruit-cartoon-vector-icon-illustration-food-nature-icon-concept-isolated-flat_138676-13651.jpg",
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

                when {
                    isUnifiedRecording -> Text(
                        text = "Mendengarkan... (ucapkan kata dengan jelas)",
                        color = Color.Red,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    recognizedText.isNotEmpty() && analysisResult == null -> Text(
                        text = "Terdengar: \"$recognizedText\"",
                        color = Color.Gray,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                modelError?.let {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = it,
                        color = Color.Red,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                // ── Unified recording button (STT + TFLite simultaneously) ───
                Button(
                    onClick = { unifiedPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .shadow(4.dp, RoundedCornerShape(28.dp)),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isUnifiedRecording) ButtonRed else ButtonGreen,
                        contentColor = TextDark
                    ),
                    shape = RoundedCornerShape(28.dp)
                ) {
                    Icon(
                        imageVector = if (isUnifiedRecording) Icons.Default.Stop else Icons.Default.Mic,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isUnifiedRecording) "Berhenti" else "Rekam & Analisis",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(32.dp))
            }

            // ── Result dialog (shows when either or both results are available) ──
            if (analysisResult != null || modelResult != null) {
                AnalysisResultDialog(
                    result = analysisResult,
                    modelResult = modelResult,
                    onDismiss = { viewModel.dismissResult() },
                    onRetry = { viewModel.dismissResult() }
                )
            }
        }
    }
}

@Composable
fun AnalysisResultDialog(
    result: SpeechAnalysisResult?,
    modelResult: Pair<String, Float>?,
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
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Hasil Analisis",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )

                // ── Google STT section ────────────────────────────────────────
                result?.let {
                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Google Speech-to-Text",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.Gray
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ScoreItem(label = "Akurasi", score = it.accuracy, color = Color(0xFF4CAF50))
                        ScoreItem(label = "Kejelasan", score = it.clarity, color = Color(0xFF2196F3))
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    CircularScore(score = it.overallScore)

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = it.feedback,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextDark
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "Terdengar: \"${it.recognizedText}\"",
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                }

                // ── Divider between sections ──────────────────────────────────
                if (result != null && modelResult != null) {
                    Spacer(modifier = Modifier.height(20.dp))
                    HorizontalDivider(color = Color(0xFFEEEEEE))
                }

                // ── TFLite model section ──────────────────────────────────────
                modelResult?.let { (label, confidence) ->
                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Model TFLite (Offline)",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.Gray
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = ModelBlueLight)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Terklasifikasi sebagai",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.Gray
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = ModelBlue
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Keyakinan",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.Gray
                                )
                                Text(
                                    text = "${(confidence * 100).toInt()}%",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = ModelBlue
                                )
                            }
                        }
                    }

                    // Confidence progress bar
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { confidence },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = ModelBlue,
                        trackColor = ModelBlueLight
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onRetry,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ButtonYellow,
                            contentColor = TextDark
                        )
                    ) {
                        Text("Rekam Ulang")
                    }
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HeaderBlue,
                            contentColor = Color.White
                        )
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
                text = "$score",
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
