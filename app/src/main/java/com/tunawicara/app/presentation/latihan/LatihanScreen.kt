package com.tunawicara.app.presentation.latihan

import AllMasteredContent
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.tunawicara.app.domain.model.SpeechAnalysisResult
import com.tunawicara.app.presentation.home.ActionButton
import com.tunawicara.app.presentation.home.ErrorContent

// Custom Colors based on design
val HeaderBlue = Color(0xFF5B9EE1)
val ButtonGreen = Color(0xFFCDFFC0)
val ButtonRed = Color(0xFFFFB4B4)
val ButtonYellow = Color(0xFFFFEBAF)
val BottomBarBlue = Color(0xFF63B4F6)
val NavButtonOrange = Color(0xFFFFCCAA)
val TextDark = Color(0xFF333333)

@OptIn(ExperimentalMaterial3Api::class)

@Composable
fun LatihanScreen(
    viewModel: LatihanViewModel = hiltViewModel(),
    onNavigateToExercise: (String) -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToTrofi: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val isRecording by viewModel.isRecording.collectAsState()
    val recordingPhase by viewModel.recordingPhase.collectAsState()
    val recordingDuration by viewModel.recordingDuration.collectAsState()
    val phase2StatusText by viewModel.phase2StatusText.collectAsState()
    val similarityScore by viewModel.similarityScore.collectAsState()
    val sessionReport by viewModel.sessionReport.collectAsState()
    val isSpeaking by viewModel.isSpeaking.collectAsState()
    val showResultDialog by viewModel.showResultDialog.collectAsState()
    val recognizedText by viewModel.recognizedText.collectAsState()
    val speechAnalysisResult by viewModel.speechAnalysisResult.collectAsState()
    val sttTranscript by viewModel.sttTranscript.collectAsState()
    val sttAnalysisResult by viewModel.sttAnalysisResult.collectAsState()

    // If session is complete, show report screen
    if (sessionReport != null) {
        ReportScreen(
            report = sessionReport!!,
            onSuccess = {
                viewModel.resetSession()
                onNavigateToTrofi()
            },
            onRetry = {
                viewModel.resetSessionToStart()
                // sessionReport jadi null → LatihanScreen kembali tampil otomatis dari kata ke-1
            }
        )
        return
    }

    
    // Permission launcher for microphone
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
                // Status Bar area (simulated color match)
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
        },
        // REMOVED: Bottom navigation - Using auto-next after recording
        /*
        bottomBar = {
            if (uiState is LatihanState.Success) {
                BottomNavigationBar(
                    onPrevious = { viewModel.previousMateri() },
                    onNext = { viewModel.nextMateri() },
                    hasPrevious = (uiState as LatihanState.Success).hasPrevious,
                    hasNext = (uiState as LatihanState.Success).hasNext
                )
            }
        }
        */
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF5F5F5)) // Light gray background
                .padding(paddingValues)
        ) {
            when (val currentState = uiState) {
                is LatihanState.Loading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                is LatihanState.AllMastered -> {
                    AllMasteredContent(
                        state = currentState,
                        onNavigateBack = onNavigateBack,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                is LatihanState.Success -> {
                    val recognizedText by viewModel.recognizedText.collectAsState()
                    MateriContent(
                        latihanState = currentState,
                        isRecording = isRecording,
                        recordingPhase = recordingPhase,
                        recordingDuration = recordingDuration,
                        phase2StatusText = phase2StatusText,
                        similarityScore = similarityScore,
                        recognizedText = recognizedText,
                        sttTranscript = sttTranscript,
                        isSpeaking = isSpeaking,
                        onNavigateBack = onNavigateBack,
                        onStartRecording = {
                            viewModel.toggleRecordingWithPermission(
                                onPermissionNeeded = {
                                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            )
                        },
                        onStopRecording = {
                            if (isRecording) viewModel.toggleRecording()
                        },
                        onPlayRecording = {
                            viewModel.playRecording()
                        },
                        onSpeakWord = {
                            viewModel.speakCurrentWord()
                        }
                    )
                }
                is LatihanState.Error -> {
                    ErrorContent(
                        message = currentState.message,
                        onRetry = { viewModel.loadMateriWicara() },
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
            
            // Result Dialog - Show before auto-advancing to next word
            if (showResultDialog) {
                ResultNotificationDialog(
                    targetWord = (uiState as? LatihanState.Success)?.currentMateri?.materi?.teks ?: "",
                    recognizedWord = recognizedText ?: "Tidak terdengar",
                    score = similarityScore ?: 0,
                    speechAnalysisResult = speechAnalysisResult,
                    sttTranscript = sttTranscript,
                    sttAnalysisResult = sttAnalysisResult,
                    onDismiss = { viewModel.proceedToNextWord() },
                    onRetry = { viewModel.retryCurrentWord() }
                )
            }
        }
    }
}

@Composable
fun ResultNotificationDialog(
    targetWord: String,
    recognizedWord: String,
    score: Int,
    speechAnalysisResult: SpeechAnalysisResult?,
    sttTranscript: String?,
    sttAnalysisResult: SpeechAnalysisResult?,
    onDismiss: () -> Unit,
    onRetry: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = if (score >= 70) Icons.Default.CheckCircle else Icons.Default.Info,
                    contentDescription = null,
                    tint = if (score >= 70) Color(0xFF4CAF50) else Color(0xFFFF9800),
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (score >= 70) "Bagus!" else "Hasil Rekaman",
                    style = MaterialTheme.typography.titleLarge
                )
            }
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Target word
                Text(
                    text = "Kata Target:",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.Gray
                )
                Text(
                    text = targetWord,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = Color(0xFFEEEEEE))
                Spacer(modifier = Modifier.height(12.dp))

                // ── Hasil 1: VTT (Google STT) ──────────────────────────────────
                Text(
                    text = "Hasil Rekaman (VTT)",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF5B9EE1),
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))

                if (sttTranscript.isNullOrBlank()) {
                    Text(
                        text = "Tidak ada ucapan yang terdeteksi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                } else {
                    Text(
                        text = "Terdengar: \"$sttTranscript\"",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextDark,
                        textAlign = TextAlign.Center
                    )

                    sttAnalysisResult?.let { analysis ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${analysis.accuracy}%",
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF4CAF50)
                                )
                                Text(text = "Akurasi", fontSize = 12.sp, color = Color.Gray)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${analysis.clarity}%",
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF2196F3)
                                )
                                Text(text = "Kejelasan", fontSize = 12.sp, color = Color.Gray)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${analysis.overallScore}%",
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF5B9EE1)
                                )
                                Text(text = "Overall", fontSize = 12.sp, color = Color.Gray)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = analysis.feedback,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextDark,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = Color(0xFFEEEEEE))
                Spacer(modifier = Modifier.height(12.dp))

                // ── Hasil 2: TFLite Model ──────────────────────────────────────
                Text(
                    text = "Model TF Lite (Offline)",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF3F51B5),
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Terdeteksi: \"$recognizedWord\"",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextDark,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Score bar TFLite
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .background(
                            if (score >= 70) Color(0xFFE8F5E9) else Color(0xFFFFF3E0),
                            RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Skor: $score%",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (score >= 70) Color(0xFF4CAF50) else Color(0xFFFF9800)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = if (score < 70) "Klik 'Ulangi' untuk mencoba lagi atau 'Lanjut' untuk kata berikutnya"
                           else "Klik 'Lanjut' untuk kata berikutnya atau 'Ulangi' untuk mencoba lagi",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray,
                    textAlign = TextAlign.Center
                )
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Ulangi Kata Button
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFF9800), // Orange for retry
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        "Ulangi",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
                
                // Lanjut Button
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ButtonGreen,
                        contentColor = TextDark
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        "Lanjut",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        },
        containerColor = Color.White,
        shape = RoundedCornerShape(16.dp)
    )
}

@Composable
fun MateriContent(
        latihanState: LatihanState.Success,
        isRecording: Boolean,
        recordingPhase: LatihanViewModel.RecordingPhase,
        recordingDuration: Long,
        phase2StatusText: String?,
        similarityScore: Int?,
        recognizedText: String?,
        sttTranscript: String?,
        isSpeaking: Boolean,
        onNavigateBack: () -> Unit,
        onStartRecording: () -> Unit,
        onStopRecording: () -> Unit,
        onPlayRecording: () -> Unit,
        onSpeakWord: () -> Unit,
        modifier: Modifier = Modifier
    ) {
        val currentMateri = latihanState.currentMateri

        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Back Icon and Header Title Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack, // Using back arrow as "Return" icon visual
                    contentDescription = "Kembali ke menu",
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable { onNavigateBack() }
                        .padding(4.dp),
                    tint = TextDark
                )

                Spacer(modifier = Modifier.width(16.dp))

                Text(
                    text = "Latihan Berbicara",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = TextDark
                    )
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Image Area
            currentMateri?.let { materi ->
                materi.materi.imageUrl?.let { imageUrl ->
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = materi.materi.teks,
                        modifier = Modifier
                            .size(240.dp)
                            .padding(8.dp),
                        contentScale = ContentScale.Fit
                    )
                } ?: Box(modifier = Modifier.size(240.dp)) // Placeholder space

                Spacer(modifier = Modifier.height(16.dp))

                // Speaker Icon - Text - Counter Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Speaker Button - Text-to-Speech
                    IconButton(
                        onClick = onSpeakWord,
                        enabled = !isSpeaking,
                        modifier = Modifier
                            .size(48.dp)
                            .background(
                                if (isSpeaking) Color(0xFF81C784) else Color(0xFFAED581),
                                CircleShape
                            )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Dengarkan",
                            tint = TextDark
                        )
                    }

                    // Word Text
                    Text(
                        text = materi.materi.teks,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Medium,
                            color = TextDark
                        )
                    )

                    // Counter
                    Text(
                        text = "${latihanState.currentIndex + 1}/${latihanState.materiList.size}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = TextDark
                        )
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (recordingPhase != LatihanViewModel.RecordingPhase.DONE) {
                    Text(
                        text = if (recordingPhase == LatihanViewModel.RecordingPhase.PHASE_1_TFLITE) {
                            "🎙️ Rekaman 1: Ucapkan kata untuk TFLite Model"
                        } else {
                            "🎙️ Rekaman 2: Ucapkan kata untuk Google STT"
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (recordingPhase == LatihanViewModel.RecordingPhase.PHASE_1_TFLITE) TextDark else HeaderBlue
                        ),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Action Buttons
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                ) {
                    // Mulai Rekam
                    ActionButton(
                        text = "Mulai Rekam",
                        icon = Icons.Default.Mic,
                        backgroundColor = ButtonGreen,
                        onClick = onStartRecording,
                        enabled = !isRecording && recordingPhase != LatihanViewModel.RecordingPhase.DONE
                    )

                    // Berhenti Rekam
                    ActionButton(
                        text = "Berhenti Rekam",
                        icon = Icons.Default.Mic, // Using Mic icon for stop visually in design, but distinct color
                        backgroundColor = ButtonRed,
                        onClick = onStopRecording,
                        enabled = isRecording
                    )


                    // Hasil Rekaman - DISABLED (not needed)
                    /*
                // Hasil Rekaman Button
                if (currentMateri?.sudahDirekam == true && !isRecording) {
                    Button(
                        onClick = onPlayRecording,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .shadow(4.dp, RoundedCornerShape(28.dp)),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ButtonYellow,
                            contentColor = TextDark
                        ),
                        shape = RoundedCornerShape(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Putar Rekaman"
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Hasil Rekaman",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                }
                */


                    // Progress / Analysis Score
                    if (similarityScore != null) {
                        Button(
                            onClick = { /* No action, just display */ },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .shadow(2.dp, RoundedCornerShape(28.dp)),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = TextDark
                            ),
                            shape = RoundedCornerShape(28.dp)
                        ) {
                            Text(
                                text = "Progress : $similarityScore%",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // STT Result (VTT)
                    if (!sttTranscript.isNullOrEmpty()) {
                        Text(
                            text = "Hasil Rekaman (VTT): \"$sttTranscript\"",
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = HeaderBlue,
                                fontWeight = FontWeight.Medium
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    // TFLite Result
                    if (!recognizedText.isNullOrEmpty()) {
                        Text(
                            text = "Model TF Lite: \"$recognizedText\"",
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = TextDark,
                                fontWeight = FontWeight.Medium
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // Phase 2 Status Text
                    if (!phase2StatusText.isNullOrEmpty()) {
                        Text(
                            text = phase2StatusText,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = HeaderBlue,
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }

@Composable
fun ActionButton(
        text: String,
        icon: androidx.compose.ui.graphics.vector.ImageVector,
        backgroundColor: Color,
        onClick: () -> Unit,
        enabled: Boolean = true,
        height: androidx.compose.ui.unit.Dp = 56.dp,
        modifier: Modifier = Modifier
    ) {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier
                .fillMaxWidth()
                .height(height)
                .shadow(elevation = 2.dp, shape = RoundedCornerShape(16.dp)),
            colors = ButtonDefaults.buttonColors(
                containerColor = backgroundColor,
                contentColor = TextDark,
                disabledContainerColor = backgroundColor.copy(alpha = 0.6f),
                disabledContentColor = TextDark.copy(alpha = 0.6f)
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }

@Composable
fun BottomNavigationBar(
        onPrevious: () -> Unit,
        onNext: () -> Unit,
        hasPrevious: Boolean,
        hasNext: Boolean
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BottomBarBlue)
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Kembali Button
            Button(
                onClick = onPrevious,
                enabled = hasPrevious,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NavButtonOrange,
                    contentColor = TextDark,
                    disabledContainerColor = NavButtonOrange.copy(alpha = 0.6f),
                    disabledContentColor = TextDark.copy(alpha = 0.6f)
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
                    .height(48.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    "Kembali",
                    fontWeight = FontWeight.Bold
                )
            }

            // Lanjut Button
            Button(
                onClick = onNext,
                enabled = hasNext,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NavButtonOrange,
                    contentColor = TextDark,
                    disabledContainerColor = NavButtonOrange.copy(alpha = 0.6f),
                    disabledContentColor = TextDark.copy(alpha = 0.6f)
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 8.dp)
                    .height(48.dp)
            ) {
                Text(
                    "Lanjut",
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            }
        }
    }

@Composable
fun ErrorContent(
        message: String,
        onRetry: () -> Unit,
        modifier: Modifier = Modifier
    ) {
        Column(
            modifier = modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Error Illustration/Icon
            Icon(
                imageVector = Icons.Default.Refresh, // Placeholder for an error illustration
                contentDescription = null,
                modifier = Modifier
                    .size(64.dp)
                    .background(ButtonRed.copy(alpha = 0.2f), CircleShape)
                    .padding(16.dp),
                tint = ButtonRed
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Ups, ada kendala!",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.Gray,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ButtonGreen,
                    contentColor = TextDark
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(
                    Icons.Default.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "Coba Lagi",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

