package design.tyncherov.uxtrainer.core.data

import design.tyncherov.uxtrainer.core.model.AnswerState
import design.tyncherov.uxtrainer.core.model.DayActivity
import design.tyncherov.uxtrainer.core.model.UserProgress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL
import java.util.TimeZone

@Serializable
data class ExchangeResponse(
    val token: String,
    val firstName: String? = null,
    val username: String? = null,
)

@Serializable
data class RemoteStreak(
    val current: Int = 0,
    val best: Int = 0,
    val lastActiveDate: String? = null,
    val freezesAvailable: Int = 0,
)

@Serializable
data class RemoteSyncResponse(
    val firstName: String? = null,
    val username: String? = null,
    val streak: RemoteStreak = RemoteStreak(),
    val answers: Map<String, AnswerState> = emptyMap(),
    val readLessons: List<String> = emptyList(),
    val dailyHistory: Map<String, DayActivity> = emptyMap(),
)

@Serializable
private data class SyncRequestBody(
    val answers: Map<String, AnswerState>,
    val readLessons: List<String>,
    val dailyHistory: Map<String, DayActivity>,
    val streakCurrent: Int,
    val streakBest: Int,
    val lastActiveDate: String?,
)

object TelegramSyncService {
    const val BASE_URL = "https://ux-quiz.tyncherovmail.workers.dev"
    const val BOT_LINK_URL = "https://t.me/uxuitrainer_bot?start=ios_link"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun exchange(code: String): ExchangeResponse = withContext(Dispatchers.IO) {
        val clean = code.filter { it.isDigit() }
        val conn = (URL("$BASE_URL/api/ios/exchange").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json")
            connectTimeout = 15_000
            readTimeout = 15_000
            doOutput = true
        }
        conn.outputStream.use { it.write("""{"code":"$clean"}""".toByteArray()) }
        val status = conn.responseCode
        val stream = if (status in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (status == 400) error("Invalid or expired code")
        if (status !in 200..299) error("Server error ($status)")
        json.decodeFromString<ExchangeResponse>(text)
    }

    suspend fun sync(progress: UserProgress, token: String): RemoteSyncResponse = withContext(Dispatchers.IO) {
        val body = SyncRequestBody(
            answers = progress.answers,
            readLessons = progress.readLessons.toList(),
            dailyHistory = progress.dailyHistory,
            streakCurrent = progress.streak.current,
            streakBest = progress.streak.best,
            lastActiveDate = progress.streak.lastActiveDate,
        )
        val conn = (URL("$BASE_URL/api/ios/sync").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("X-Timezone", TimeZone.getDefault().id)
            connectTimeout = 15_000
            readTimeout = 15_000
            doOutput = true
        }
        conn.outputStream.use { it.write(json.encodeToString(body).toByteArray()) }
        val status = conn.responseCode
        val stream = if (status in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (status == 401) error("Session expired")
        if (status !in 200..299) error("Sync error ($status)")
        json.decodeFromString<RemoteSyncResponse>(text)
    }

    suspend fun logout(token: String) = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL("$BASE_URL/api/ios/logout").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Authorization", "Bearer $token")
                connectTimeout = 8_000
                readTimeout = 8_000
            }
            conn.responseCode
        }
    }
}
