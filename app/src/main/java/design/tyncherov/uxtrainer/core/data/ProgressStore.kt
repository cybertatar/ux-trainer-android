package design.tyncherov.uxtrainer.core.data

import android.content.Context
import design.tyncherov.uxtrainer.core.model.UserProgress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class ProgressStore(context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val file = File(context.filesDir, "user_progress.json")
    private val tokenFile = File(context.filesDir, "telegram_sync_token.txt")
    private val mutex = Mutex()

    suspend fun load(): UserProgress = mutex.withLock {
        withContext(Dispatchers.IO) {
            if (!file.exists()) return@withContext UserProgress()
            runCatching { json.decodeFromString<UserProgress>(file.readText()) }
                .getOrDefault(UserProgress())
        }
    }

    suspend fun save(progress: UserProgress) = mutex.withLock {
        withContext(Dispatchers.IO) {
            val tmp = File(file.parentFile, "user_progress.json.tmp")
            tmp.writeText(json.encodeToString(progress))
            tmp.renameTo(file)
        }
    }

    fun loadToken(): String? = runCatching {
        if (tokenFile.exists()) tokenFile.readText().trim().ifEmpty { null } else null
    }.getOrNull()

    fun saveToken(token: String) {
        runCatching { tokenFile.writeText(token.trim()) }
    }

    fun clearToken() {
        runCatching { if (tokenFile.exists()) tokenFile.delete() }
    }
}
