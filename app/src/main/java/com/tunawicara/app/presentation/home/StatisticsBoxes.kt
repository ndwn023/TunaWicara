package com.tunawicara.app.presentation.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tunawicara.app.data.model.WordStatistics

/**
 * Three boxes showing word statistics
 */
@Composable
fun StatisticsBoxes(
    statistics: WordStatistics,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Box 1: Mastered (100%)
        StatBox(
            count = statistics.mastered,
            label = "Sempurna",
            emoji = "✅",
            color = Color(0xFF4CAF50), // Green
            modifier = Modifier.weight(1f)
        )
        
        // Box 2: In Progress (<100%)
        StatBox(
            count = statistics.inProgress,
            label = "Progress",
            emoji = "📝",
            color = Color(0xFFFF9800), // Orange
            modifier = Modifier.weight(1f)
        )
        
        // Box 3: Untried
        StatBox(
            count = statistics.untried,
            label = "Belum",
            emoji = "❓",
            color = Color(0xFF9E9E9E), // Gray
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * Individual statistics box
 */
@Composable
fun StatBox(
    count: Int,
    label: String,
    emoji: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = color.copy(alpha = 0.1f)
        ),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = emoji,
                fontSize = 36.sp
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = count.toString(),
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
            
            Spacer(modifier = Modifier.height(4.dp))
            
            Text(
                text = label,
                fontSize = 13.sp,
                color = Color.Gray,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
