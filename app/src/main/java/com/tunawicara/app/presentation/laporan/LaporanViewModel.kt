package com.tunawicara.app.presentation.laporan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.tunawicara.app.domain.repository.DailySessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

data class WordScore(val word: String, val score: Int)
data class DailyProgress(val dateLabel: String, val score: Int)

data class LaporanState(
    val isLoading: Boolean = true,
    val currentMonthLabel: String = "",
    val dailyProgress: List<DailyProgress> = emptyList(),
    val wordNeedPractice: List<WordScore> = emptyList(),
    val wordBestRanking: List<WordScore> = emptyList(),
    val isEmpty: Boolean = false
)

@HiltViewModel
class LaporanViewModel @Inject constructor(
    private val dailySessionRepository: DailySessionRepository,
    private val firebaseAuth: FirebaseAuth
) : ViewModel() {

    private val _state = MutableStateFlow(LaporanState())
    val state: StateFlow<LaporanState> = _state.asStateFlow()

    private var collectJob: Job? = null

    init {
        loadData()
    }

    fun loadData() {
        val userId = firebaseAuth.currentUser?.uid ?: run {
            _state.value = LaporanState(isLoading = false, isEmpty = true)
            return
        }

        val calendar = Calendar.getInstance()
        val yearMonth = String.format(
            Locale.getDefault(), "%04d-%02d",
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH) + 1
        )
        val monthLabel = SimpleDateFormat("MMMM yyyy", Locale("id", "ID")).format(calendar.time)

        _state.value = LaporanState(isLoading = true, currentMonthLabel = monthLabel)

        collectJob?.cancel()
        collectJob = viewModelScope.launch {
            dailySessionRepository.getUserSessions(userId).collect { sessions ->
                val thisMonthSessions = sessions.filter { it.date.startsWith(yearMonth) }

                if (thisMonthSessions.isEmpty()) {
                    _state.value = LaporanState(
                        isLoading = false,
                        isEmpty = true,
                        currentMonthLabel = monthLabel
                    )
                    return@collect
                }

                // Line chart: sesi diurutkan dari tanggal terlama ke terbaru
                val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val outputFormat = SimpleDateFormat("d MMM", Locale("id", "ID"))

                val dailyProgress = thisMonthSessions
                    .sortedBy { it.date }
                    .map { session ->
                        val parsedDate = try { inputFormat.parse(session.date) } catch (e: Exception) { null }
                        val dateLabel = parsedDate?.let { outputFormat.format(it) } ?: session.date
                        DailyProgress(dateLabel, session.averageScore)
                    }

                // Ambil skor terbaik per kata bulan ini
                val wordBestScores = mutableMapOf<String, Int>()
                thisMonthSessions.forEach { session ->
                    session.results.forEach { result ->
                        val current = wordBestScores[result.targetWord] ?: 0
                        if (result.score > current) {
                            wordBestScores[result.targetWord] = result.score
                        }
                    }
                }

                // Kata yang perlu dilatih: skor terendah di awal
                val needPractice = wordBestScores.entries
                    .sortedBy { it.value }
                    .take(5)
                    .map { WordScore(it.key, it.value) }

                // Peringkat terbaik: skor tertinggi di awal
                val bestRanking = wordBestScores.entries
                    .sortedByDescending { it.value }
                    .take(5)
                    .map { WordScore(it.key, it.value) }

                _state.value = LaporanState(
                    isLoading = false,
                    isEmpty = false,
                    currentMonthLabel = monthLabel,
                    dailyProgress = dailyProgress,
                    wordNeedPractice = needPractice,
                    wordBestRanking = bestRanking
                )
            }
        }
    }
}
