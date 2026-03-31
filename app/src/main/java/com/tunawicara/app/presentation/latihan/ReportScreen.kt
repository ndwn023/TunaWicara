package com.tunawicara.app.presentation.latihan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tunawicara.app.data.model.SessionReport
import com.tunawicara.app.data.model.WordResult
//import com.tunawicara.app.ui.theme.HeaderBlue

/**
 * Report screen showing session results after all 5 words completed
 */
@Composable
fun ReportScreen(
    report: SessionReport,
    onSuccess: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Header
        Text(
            text = "Hasil Latihan Hari Ini",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        
        Text(
            text = report.date,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.Gray
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // Results list
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(report.results) { index, result ->
                WordResultCard(
                    number = index + 1,
                    result = result
                )
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Average score card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = when {
                    report.averageScore >= 90 -> Color(0xFF4CAF50)
                    report.averageScore >= 70 -> Color(0xFFFF9800)
                    else -> Color(0xFFF44336)
                }
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Rata-rata Skor",
                    fontSize = 18.sp,
                    color = Color.White,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "${report.averageScore}%",
                    fontSize = 56.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = when {
                        report.averageScore >= 90 -> "🎉 Luar Biasa!"
                        report.averageScore >= 70 -> "👏 Bagus!"
                        else -> "💪 Terus Berlatih!"
                    },
                    fontSize = 16.sp,
                    color = Color.White
                )
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // Tombol aksi berdasarkan skor
        val isSuccess = report.averageScore >= 80
        Button(
            onClick = if (isSuccess) onSuccess else onRetry,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isSuccess) HeaderBlue else Color(0xFFFF9800)
            )
        ) {
            Text(
                text = if (isSuccess) "Selesai" else "Ayo Coba Lagi",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Individual word result card
 */
@Composable
fun WordResultCard(
    number: Int,
    result: WordResult,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Number badge
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(HeaderBlue, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$number",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            // Result details
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Target: ${result.targetWord}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Terdengar: ${result.recognizedWord}",
                    color = Color.Gray,
                    fontSize = 14.sp
                )
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            // Score
            Text(
                text = "${result.score}%",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = when {
                    result.score >= 90 -> Color(0xFF4CAF50)
                    result.score >= 70 -> Color(0xFFFF9800)
                    else -> Color(0xFFF44336)
                }
            )
        }
    }
}
