package design.tyncherov.uxtrainer.core.data

import android.content.Context
import design.tyncherov.uxtrainer.core.model.ContentBundle
import design.tyncherov.uxtrainer.core.model.IllustrationAsset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class ContentRepository(private val context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val contentCache = mutableMapOf<String, ContentBundle>()
    private val illustrationCache = mutableMapOf<String, Map<String, IllustrationAsset>>()

    suspend fun loadContent(langCode: String): ContentBundle = withContext(Dispatchers.IO) {
        val key = if (langCode == "en") "en" else "ru"
        contentCache[key]?.let { return@withContext it }
        val file = "content.$key.json"
        val raw = context.assets.open(file).bufferedReader().use { it.readText() }
        val parsed = json.decodeFromString<ContentBundle>(raw)
        contentCache[key] = parsed
        parsed
    }

    suspend fun loadIllustrations(langCode: String): Map<String, IllustrationAsset> = withContext(Dispatchers.IO) {
        val key = if (langCode == "en") "en" else "ru"
        illustrationCache[key]?.let { return@withContext it }
        val file = "illustrations.$key.json"
        val raw = context.assets.open(file).bufferedReader().use { it.readText() }
        val parsed = json.decodeFromString<Map<String, IllustrationAsset>>(raw)
        illustrationCache[key] = parsed
        parsed
    }
}
