package com.tunawicara.app.domain.usecase

import com.google.firebase.Timestamp
import com.tunawicara.app.data.model.DailySession
import com.tunawicara.app.data.model.SessionReport
import com.tunawicara.app.data.model.WordResultFirestore
import com.tunawicara.app.domain.repository.DailySessionRepository
import javax.inject.Inject

/**
 * Use case for saving daily session to Firestore
 */
class SaveDailySessionUseCase @Inject constructor(
    private val repository: DailySessionRepository
) {
    /**
     * Convert SessionReport to DailySession and save to Firestore
     * @param userId Current user's ID
     * @param sessionReport The session report to save
     * @return Result indicating success or failure
     */
    suspend operator fun invoke(
        userId: String,
        sessionReport: SessionReport
    ): Result<Unit> {
        // Convert SessionReport to Firestore format
        val dailySession = DailySession(
            userId = userId,
            date = sessionReport.date,
            timestamp = Timestamp.now(),
            averageScore = sessionReport.averageScore,
            totalWords = sessionReport.results.size,
            results = sessionReport.results.map { wordResult ->
                WordResultFirestore(
                    targetWord = wordResult.targetWord,
                    recognizedWord = wordResult.recognizedWord,
                    score = wordResult.score,
                    tfliteWord = wordResult.tfliteWord,
                    tfliteScore = wordResult.tfliteScore
                )
            }
        )
        
        println("Saving session to Firestore:")
        println("  User: $userId")
        println("  Date: ${dailySession.date}")
        println("  Words: ${dailySession.totalWords}")
        println("  Average: ${dailySession.averageScore}%")
        
        return repository.saveDailySession(dailySession)
    }
}
