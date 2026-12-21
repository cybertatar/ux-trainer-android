package design.tyncherov.uxtrainer

import design.tyncherov.uxtrainer.core.model.ContentBundle
import design.tyncherov.uxtrainer.core.model.IllustrationAsset
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ContentBundleParsingTest {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private fun assetFile(name: String): File {
        val candidates = listOf(
            File("src/main/assets/$name"),
            File("app/src/main/assets/$name"),
        )
        return candidates.first { it.exists() }
    }

    @Test
    fun parsesRussianAndEnglishBundlesCompletely() {
        val ru = json.decodeFromString<ContentBundle>(assetFile("content.ru.json").readText())
        val en = json.decodeFromString<ContentBundle>(assetFile("content.en.json").readText())

        assertEquals(25, ru.tracks.size)
        assertEquals(25, en.tracks.size)
        assertTrue("Expected 170+ RU lessons, got ${ru.lessons.size}", ru.lessons.size >= 170)
        assertEquals(ru.lessons.size, en.lessons.size)
        assertTrue("Expected 1500+ RU questions, got ${ru.questions.size}", ru.questions.size >= 1500)
        assertEquals(ru.questions.size, en.questions.size)

        // Verify multi questions parse correctIndices properly
        val multiQs = ru.questions.filter { it.kind == "multi" }
        assertTrue(multiQs.isNotEmpty())
        assertTrue(multiQs.all { it.correctIndices.isNotEmpty() })

        // Verify hotspot & spot questions have non-empty zone(s)
        val hotspots = ru.questions.filter { it.kind == "hotspot" }
        assertTrue(hotspots.isNotEmpty())
        assertTrue(hotspots.all { !it.zone.isNullOrBlank() })

        val spots = ru.questions.filter { it.kind == "spot" }
        assertTrue(spots.isNotEmpty())
        assertTrue(spots.all { !it.zones.isNullOrEmpty() })

        // Verify all 174 lessons deserialize non-empty blocks with real payloads
        assertTrue(ru.lessons.all { it.blocks.isNotEmpty() })
        assertTrue(en.lessons.all { it.blocks.isNotEmpty() })
        val validBlockTypes = setOf("p", "h", "term", "life", "list", "image", "compare")
        for (lesson in ru.lessons + en.lessons) {
            for (b in lesson.blocks) {
                assertTrue("Unknown block type ${b.type} in ${lesson.id}", b.type in validBlockTypes)
                val hasPayload = !b.text.isNullOrBlank() || !b.items.isNullOrEmpty() || !b.image.isNullOrBlank() || !b.bad.isNullOrBlank()
                assertTrue("Empty block of type ${b.type} in ${lesson.id}", hasPayload)
            }
        }
    }

    @Test
    fun parsesRussianAndEnglishIllustrationsCompletely() {
        val ru = json.decodeFromString<Map<String, IllustrationAsset>>(assetFile("illustrations.ru.json").readText())
        val en = json.decodeFromString<Map<String, IllustrationAsset>>(assetFile("illustrations.en.json").readText())

        assertTrue("Expected 600+ RU illustrations, got ${ru.size}", ru.size >= 600)
        assertEquals(ru.size, en.size)
        assertTrue(ru["h-delete-save"]?.zones?.containsKey("delete") == true)
        assertTrue(ru["h-cart-spot"]?.zones?.size == 3)
    }

    @Test
    fun smartSearchHandlesSynonymsAndWrongLayout() {
        val ru = json.decodeFromString<ContentBundle>(assetFile("content.ru.json").readText())
        val byRuFigma = design.tyncherov.uxtrainer.core.engine.SearchEngine.searchLessons("фигма", ru)
        val byEnFigma = design.tyncherov.uxtrainer.core.engine.SearchEngine.searchLessons("figma", ru)
        val byWrongLayout = design.tyncherov.uxtrainer.core.engine.SearchEngine.searchLessons("ашпьф", ru)
        assertTrue("Expected RU 'фигма' hits", byRuFigma.isNotEmpty())
        assertTrue("Expected EN 'figma' hits", byEnFigma.isNotEmpty())
        assertTrue("Expected wrong-layout 'ашпьф' hits", byWrongLayout.isNotEmpty())
        assertEquals(byEnFigma.first().id, byRuFigma.first().id)
    }
}
