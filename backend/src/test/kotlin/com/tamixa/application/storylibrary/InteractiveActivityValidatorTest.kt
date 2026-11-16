package com.tamixa.application.storylibrary

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class InteractiveActivityValidatorTest {

    private fun graph(type: String, config: String) = """
        {"segments":{
          "s1":{"text":"scene","activitySegmentId":"s1__activity"},
          "s1__activity":{"kind":"activity","text":"intro","activity":{"type":"$type","config":$config}}}}
    """.trimIndent()

    @Test
    fun libraryActivitiesPassWhenComplete() {
        assertEquals(
            emptyList<String>(),
            InteractiveActivityValidator.problems(
                graph("catalogue_search", """{"records":[{"id":"a","title":"A","correct":true},{"id":"b","title":"B"}]}"""),
            ),
        )
        assertEquals(
            emptyList<String>(),
            InteractiveActivityValidator.problems(
                graph(
                    "floor_plan",
                    """{"answerId":"s3","zones":[{"id":"s3","label":"S3","x":0.1,"y":0.1,"w":0.2,"h":0.2},{"id":"f2","label":"F2","x":0.5,"y":0.1,"w":0.2,"h":0.2}]}""",
                ),
            ),
        )
        assertEquals(
            emptyList<String>(),
            InteractiveActivityValidator.problems(graph("calendar_date", """{"year":2026,"month":8,"markedDay":5,"answerDay":19}""")),
        )
    }

    @Test
    fun libraryActivitiesReportWhatTheAppWouldSkip() {
        val noRightBook = InteractiveActivityValidator.problems(
            graph("catalogue_search", """{"records":[{"id":"a","title":"A"},{"id":"b","title":"B"}]}"""),
        )
        assertTrue(noRightBook.single().contains("no book is marked right"))
        val wrongArea = InteractiveActivityValidator.problems(
            graph("floor_plan", """{"answerId":"x","zones":[{"id":"a","x":0,"y":0,"w":0.2,"h":0.2},{"id":"b","x":0.5,"y":0,"w":0.2,"h":0.2}]}"""),
        )
        assertTrue(wrongArea.single().contains("not one of the areas"))
        val badDay = InteractiveActivityValidator.problems(graph("calendar_date", """{"year":2026,"month":2,"answerDay":30}"""))
        assertTrue(badDay.single().contains("not in the month"))
    }
}
