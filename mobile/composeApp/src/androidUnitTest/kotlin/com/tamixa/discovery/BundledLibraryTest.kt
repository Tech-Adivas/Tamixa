package com.tamixa.discovery

import com.tamixa.activities.ActivityCatalog
import java.io.File
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** The shipped development library must parse and only reference real activities / Explore links. */
class BundledLibraryTest {
    @Test
    fun bundledDevelopmentLibraryIsValid() {
        val file = File("src/commonMain/composeResources/files/discovery/volume1.json")
        assertTrue(file.exists(), "missing ${file.absolutePath}")
        val lib = DiscoverySave.json.decodeFromString(DiscoveryLibrary.serializer(), file.readText())
        assertTrue(lib.discoveries.count { it.status == ContentStatus.Published } >= 10)
        lib.discoveries.forEach { d ->
            d.relatedActivityId?.let { assertNotNull(ActivityCatalog.find(it), "${d.id}: unknown activity $it") }
            d.relatedExploreId?.let { assertNotNull(ExploreLink.fromKey(it), "${d.id}: unknown explore link $it") }
            if (d.claimType == ClaimType.CountOrRecord) assertTrue(d.asOf != null && d.reviewAgainBy != null, "${d.id}: needs asOf + reviewAgainBy")
            assertTrue(d.reviewQuestion.correctIndex in d.reviewQuestion.choices.indices, d.id)
            assertTrue(d.devSample, "${d.id}: development fixtures must be marked devSample")
            for (text in listOf(d.title, d.age4to6.short, d.age7to10.teaser, d.reviewQuestion.prompt)) {
                assertTrue(text["en"].orEmpty().isNotBlank(), "${d.id}: English text required")
            }
        }
    }
}
