package com.tunawicara.app.presentation.laporan

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.tunawicara.app.presentation.revoice.DarkText
import com.tunawicara.app.presentation.revoice.TurquoiseBlue

private val BarColor = Color(0xFFCE93D8)
private val LineColor = Color(0xFF1E88E5)
private val GridColor = Color(0xFFE0E0E0)
private val LabelColor = Color(0xFF757575)

@Composable
fun LaporanScreen(viewModel: LaporanViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .background(Color(0xFFF5F5F5))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Laporan ${state.currentMonthLabel}",
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = DarkText
        )

        when {
            state.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = TurquoiseBlue)
                }
            }

            state.isEmpty -> EmptyLaporanCard()

            else -> {
                DailyProgressChart(data = state.dailyProgress)

                if (state.wordNeedPractice.isNotEmpty()) {
                    WordRankingCard(
                        title = "Kata yang perlu dilatih kembali bulan ini",
                        data = state.wordNeedPractice
                    )
                }

                if (state.wordBestRanking.isNotEmpty()) {
                    WordRankingCard(
                        title = "Peringkat hasil membaca terbaik bulan ini",
                        data = state.wordBestRanking
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun EmptyLaporanCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = "📊", fontSize = 48.sp)
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Belum ada data latihan bulan ini",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = DarkText,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Mulai latihan berbicara untuk melihat laporan perkembanganmu!",
                fontSize = 13.sp,
                color = Color.Gray,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun DailyProgressChart(data: List<DailyProgress>) {
    val density = LocalDensity.current
    val labelTextSizePx = with(density) { 9.sp.toPx() }
    val valueTextSizePx = with(density) { 10.sp.toPx() }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "Hasil Latihan Terapi Wicara Harian",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = DarkText
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Persentase kemajuan per sesi",
                fontSize = 12.sp,
                color = Color.Gray,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            ) {
                val w = size.width
                val h = size.height
                val leftPad = 44.dp.toPx()
                val rightPad = 16.dp.toPx()
                val topPad = 22.dp.toPx()
                val bottomPad = 28.dp.toPx()
                val chartW = w - leftPad - rightPad
                val chartH = h - topPad - bottomPad

                val ySteps = listOf(0, 20, 40, 60, 80, 100)

                // Grid lines + Y-axis labels
                ySteps.forEach { value ->
                    val y = topPad + chartH * (1f - value / 100f)
                    drawLine(
                        color = GridColor,
                        start = Offset(leftPad, y),
                        end = Offset(leftPad + chartW, y),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawContext.canvas.nativeCanvas.drawText(
                        "$value%",
                        leftPad - 6.dp.toPx(),
                        y + labelTextSizePx / 3f,
                        android.graphics.Paint().apply {
                            color = LabelColor.toArgb()
                            textSize = labelTextSizePx
                            textAlign = android.graphics.Paint.Align.RIGHT
                            isAntiAlias = true
                        }
                    )
                }

                if (data.isEmpty()) return@Canvas

                fun xAt(i: Int) = leftPad + if (data.size > 1) (chartW / (data.size - 1)) * i else chartW / 2f
                fun yAt(score: Int) = topPad + chartH * (1f - score / 100f)

                // Line
                if (data.size > 1) {
                    val path = Path()
                    data.forEachIndexed { i, point ->
                        if (i == 0) path.moveTo(xAt(i), yAt(point.score))
                        else path.lineTo(xAt(i), yAt(point.score))
                    }
                    drawPath(path, LineColor, style = Stroke(width = 2.5.dp.toPx()))
                }

                // Dots, value labels, X-axis labels
                val nativeCanvas = drawContext.canvas.nativeCanvas
                val paint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    textAlign = android.graphics.Paint.Align.CENTER
                }

                data.forEachIndexed { i, point ->
                    val x = xAt(i)
                    val y = yAt(point.score)

                    // Circle: white fill + blue border
                    drawCircle(Color.White, radius = 5.dp.toPx(), center = Offset(x, y))
                    drawCircle(LineColor, radius = 5.dp.toPx(), center = Offset(x, y), style = Stroke(2.dp.toPx()))

                    // Value label above dot
                    paint.color = android.graphics.Color.DKGRAY
                    paint.textSize = valueTextSizePx
                    nativeCanvas.drawText("${point.score}%", x, y - 9.dp.toPx(), paint)

                    // X-axis date label
                    paint.color = LabelColor.toArgb()
                    paint.textSize = labelTextSizePx
                    nativeCanvas.drawText(point.dateLabel, x, h - 4.dp.toPx(), paint)
                }
            }
        }
    }
}

@Composable
private fun WordRankingCard(title: String, data: List<WordScore>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = DarkText,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            data.forEachIndexed { index, item ->
                WordRankRow(rank = index + 1, word = item.word, score = item.score)
                if (index < data.size - 1) Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun WordRankRow(rank: Int, word: String, score: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Nomor urut
        Text(
            text = "$rank",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = DarkText,
            modifier = Modifier.width(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))

        // Bar
        Box(
            modifier = Modifier
                .weight(1f)
                .height(30.dp)
        ) {
            // Bar terisi sesuai persentase (minimal 5% agar selalu terlihat)
            val fraction = maxOf(score / 100f, 0.05f)
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .background(BarColor, RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = word,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp),
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Persentase
        Text(
            text = "$score%",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = DarkText,
            modifier = Modifier.width(40.dp),
            textAlign = TextAlign.End
        )
    }
}
