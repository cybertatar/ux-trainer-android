package design.tyncherov.uxtrainer.core.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

@Serializable
data class ContentBundle(
    val version: Int = 1,
    val exportedAt: String = "",
    val sections: List<Section> = emptyList(),
    val tracks: List<Track> = emptyList(),
    val roadmapStages: List<RoadmapStage> = emptyList(),
    val diagnosticAxes: List<DiagnosticAxisDef> = emptyList(),
    val diagnosticBuckets: List<DiagnosticBucket> = emptyList(),
    val lessons: List<Lesson> = emptyList(),
    val questions: List<Question> = emptyList(),
)

@Serializable
data class Section(
    val id: String,
    val title: String,
    val tracks: List<String>,
)

@Serializable
data class Track(
    val id: String,
    val title: String,
    val description: String,
    val art: String,
    val emoji: String,
)

@Serializable
data class RoadmapStage(
    val id: String,
    val code: String,
    val title: String,
    val subtitle: String,
    val tracks: List<String>,
)

@Serializable
data class DiagnosticAxisDef(
    val id: String,
    val label: String,
    val shortLabel: String,
    val tracks: List<String>,
)

@Serializable
data class DiagnosticBucket(
    val tracks: List<String>,
    val count: Int,
)

@Serializable
data class ExternalLinkItem(
    val title: String,
    val url: String,
)

@Serializable
data class Lesson(
    val id: String,
    val track: String,
    val title: String,
    val description: String,
    val topics: List<String> = emptyList(),
    val blocks: List<LessonBlock> = emptyList(),
    val takeaways: List<String> = emptyList(),
    val practice: List<String> = emptyList(),
    val sources: List<ExternalLinkItem> = emptyList(),
)

@Serializable
data class LessonBlock(
    val type: String = "p",
    val text: String? = null,
    val term: String? = null,
    val items: List<String>? = null,
    val image: String? = null,
    val bad: String? = null,
    val good: String? = null,
    val caption: String? = null,
)

@Serializable
data class Question(
    val id: String,
    val track: String,
    val topic: String,
    val kind: String = "choice",
    val text: String,
    val image: String? = null,
    val fix: String? = null,
    val options: List<String>? = null,
    val correct: JsonElement? = null,
    val images: Boolean? = null,
    val items: List<String>? = null,
    val pairs: List<List<String>>? = null,
    val zone: String? = null,
    val zones: List<String>? = null,
    val min: Double? = null,
    val max: Double? = null,
    val step: Double? = null,
    val target: Double? = null,
    val tolerance: Double? = null,
    val unit: String? = null,
    val summary: String = "",
    val explanation: String = "",
    val links: List<ExternalLinkItem> = emptyList(),
    val author: String? = null,
) {
    val correctIndex: Int?
        get() = (correct as? JsonPrimitive)?.intOrNull

    val correctIndices: List<Int>
        get() = (correct as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.intOrNull }.orEmpty()
}

@Serializable
data class IllustrationAsset(
    val w: Int = 320,
    val h: Int = 210,
    val alt: String = "",
    val body: String = "",
    val zones: Map<String, List<Double>> = emptyMap(),
)
