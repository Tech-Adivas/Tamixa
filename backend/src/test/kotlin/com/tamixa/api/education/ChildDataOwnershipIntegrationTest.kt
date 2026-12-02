package com.tamixa.api.education

import com.tamixa.IntegrationTestBase
import com.tamixa.api.ApiVersion
import com.tamixa.domain.Role
import com.tamixa.infrastructure.jwt.JwtService
import com.tamixa.infrastructure.persistence.ChildEntity
import com.tamixa.infrastructure.persistence.ChildJpaRepository
import com.tamixa.infrastructure.persistence.ChildVocabularyJpaRepository
import com.tamixa.infrastructure.persistence.ParentEntity
import com.tamixa.infrastructure.persistence.ParentJpaRepository
import com.tamixa.infrastructure.persistence.QuizEntity
import com.tamixa.infrastructure.persistence.QuizJpaRepository
import com.tamixa.infrastructure.persistence.StoryEntity
import com.tamixa.infrastructure.persistence.StoryJpaRepository
import com.tamixa.infrastructure.persistence.QuizResponseJpaRepository
import com.tamixa.infrastructure.persistence.ReadingStreakJpaRepository
import com.tamixa.infrastructure.persistence.VocabularyWordEntity
import com.tamixa.infrastructure.persistence.VocabularyWordJpaRepository
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.web.client.TestRestTemplate
import org.springframework.http.HttpEntity
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import java.time.LocalDate
import java.util.UUID

/**
 * Regression tests for the child-data IDOR fixed on 2026-12-02 (S-01). Each denial is proven, not just observed:
 * the same, otherwise valid request succeeds for the owner and is refused for another signed-in parent, and the
 * database is checked afterwards so a refused request cannot have changed anything. Real HTTP, security filter and
 * Postgres. A mutation run (ownership check removed) must make these tests fail.
 */
class ChildDataOwnershipIntegrationTest : IntegrationTestBase() {

    @Autowired private lateinit var rest: TestRestTemplate
    @Autowired private lateinit var parents: ParentJpaRepository
    @Autowired private lateinit var children: ChildJpaRepository
    @Autowired private lateinit var words: VocabularyWordJpaRepository
    @Autowired private lateinit var childVocabulary: ChildVocabularyJpaRepository
    @Autowired private lateinit var streaks: ReadingStreakJpaRepository
    @Autowired private lateinit var quizResponses: QuizResponseJpaRepository
    @Autowired private lateinit var stories: StoryJpaRepository
    @Autowired private lateinit var quizzes: QuizJpaRepository
    @Autowired private lateinit var jwt: JwtService

    private lateinit var tokenA: String
    private lateinit var tokenB: String
    private lateinit var tokenC: String
    private var parentA = 0L
    private var childA = 0L
    private var childB = 0L
    private var wordId = 0L
    private var quizA = 0L
    private var quizB = 0L

    @BeforeEach
    fun families() {
        val run = UUID.randomUUID().toString().take(8)
        fun parent(name: String) = parents.save(ParentEntity(email = "$name-$run@example.test", passwordHash = "x", role = Role.PARENT))
        val a = parent("parent-a")
        val b = parent("parent-b")
        val c = parent("parent-c")
        parentA = a.id
        childA = children.save(ChildEntity(parent = a, name = "Child A", dateOfBirth = LocalDate.of(2018, 1, 1))).id
        childB = children.save(ChildEntity(parent = b, name = "Child B", dateOfBirth = LocalDate.of(2019, 1, 1))).id
        wordId = words.save(VocabularyWordEntity(word = "helmet-$run", definition = "head protection", language = "ta")).id
        // One story with a one-question quiz per family (answer "yes" scores 100).
        fun quizFor(owner: ParentEntity): Long {
            val story = stories.save(StoryEntity(parent = owner, content = "c", theme = "t", language = "ta", age = 7,
                childName = "Kid", wordCount = 1, readingTimeMinutes = 1.0))
            return quizzes.save(QuizEntity(story = story, questions = listOf(mapOf("id" to "q1", "text" to "Ok?",
                "type" to "TRUE_FALSE", "options" to listOf("yes", "no"), "correctAnswer" to "yes")))).id
        }
        quizA = quizFor(a)
        quizB = quizFor(b)
        tokenA = jwt.generateAccessToken(a.email, "PARENT")
        tokenB = jwt.generateAccessToken(b.email, "PARENT")
        tokenC = jwt.generateAccessToken(c.email, "PARENT")
    }

    private fun call(token: String, method: HttpMethod, path: String, body: Any? = null): ResponseEntity<String> {
        val headers = jsonHeaders().apply { setBearerAuth(token) }
        return rest.exchange("${ApiVersion.V1}$path", method, HttpEntity(body, headers), String::class.java)
    }

    private fun idOf(body: String?) = Regex("\"id\"\\s*:\\s*(\\d+)").find(body!!)!!.groupValues[1]

    @Test
    fun `vocabulary learn - owner writes, another parent is refused and nothing is written`() {
        val learn = mapOf("childId" to childA, "wordId" to wordId, "masteryLevel" to 1)

        // Another parent, valid request (real word): refused by ownership, and no row is created.
        assertThat(call(tokenB, HttpMethod.POST, "/vocabulary/learn", learn).statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(childVocabulary.countByChildId(childA)).isZero()

        // The owner, identical request: succeeds and writes exactly one row.
        assertThat(call(tokenA, HttpMethod.POST, "/vocabulary/learn", learn).statusCode).isEqualTo(HttpStatus.CREATED)
        assertThat(childVocabulary.countByChildId(childA)).isEqualTo(1)

        // Another parent trying to change the existing row's mastery: refused, row unchanged.
        val raise = learn + ("masteryLevel" to 3)
        assertThat(call(tokenB, HttpMethod.POST, "/vocabulary/learn", raise).statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(childVocabulary.findByChildIdAndWordId(childA, wordId)!!.masteryLevel).isEqualTo(1)

        // Reads: owner sees the learned word, another parent gets 404 on every child read.
        val ownWords = call(tokenA, HttpMethod.GET, "/vocabulary/child/$childA/words")
        assertThat(ownWords.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(ownWords.body).contains("helmet-")
        for (p in listOf("progress", "words", "suggestions", "mastery")) {
            assertThat(call(tokenA, HttpMethod.GET, "/vocabulary/child/$childA/$p").statusCode).`as`("owner $p").isEqualTo(HttpStatus.OK)
            assertThat(call(tokenB, HttpMethod.GET, "/vocabulary/child/$childA/$p").statusCode).`as`("other $p").isEqualTo(HttpStatus.NOT_FOUND)
        }
    }

    @Test
    fun `reading streak and level - owner reads and writes, another parent is refused and nothing changes`() {
        // Owner records a read: streak becomes 1.
        assertThat(call(tokenA, HttpMethod.POST, "/reading-streaks/$childA/record-read").statusCode).isEqualTo(HttpStatus.OK)
        val before = streaks.findByChildId(childA)!!
        assertThat(before.currentStreak).isEqualTo(1)

        // Another parent: refused on every streak/level endpoint, and the streak row is untouched.
        assertThat(call(tokenB, HttpMethod.POST, "/reading-streaks/$childA/record-read").statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(call(tokenB, HttpMethod.GET, "/reading-streaks/$childA").statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(call(tokenB, HttpMethod.GET, "/reading-streaks/$childA/stats").statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(call(tokenB, HttpMethod.GET, "/reading-levels/$childA").statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(call(tokenB, HttpMethod.GET, "/reading-levels/$childA/history").statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        val after = streaks.findByChildId(childA)!!
        assertThat(after.currentStreak).isEqualTo(before.currentStreak)
        assertThat(after.lastReadAt).isEqualTo(before.lastReadAt)

        // Owner reads still work; reading another child's level must not create a row for it either.
        assertThat(call(tokenA, HttpMethod.GET, "/reading-streaks/$childA").statusCode).isEqualTo(HttpStatus.OK)
        assertThat(call(tokenA, HttpMethod.GET, "/reading-streaks/$childA/stats").statusCode).isEqualTo(HttpStatus.OK)
        assertThat(call(tokenA, HttpMethod.GET, "/reading-levels/$childA").statusCode).isEqualTo(HttpStatus.OK)
        assertThat(call(tokenA, HttpMethod.GET, "/reading-levels/$childA/history").statusCode).isEqualTo(HttpStatus.OK)
        assertThat(streaks.findByChildId(childB)).isNull()
        assertThat(call(tokenA, HttpMethod.GET, "/reading-streaks/$childB").statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(streaks.findByChildId(childB)).isNull()
    }

    @Test
    fun `quiz - own story and own child only, owner succeeds, attempts are limited (S-05)`() {
        val body = mapOf("answers" to mapOf("q1" to "yes"))
        assertThat(call(tokenA, HttpMethod.GET, "/quizzes/results?childId=$childA").statusCode).isEqualTo(HttpStatus.OK)
        assertThat(call(tokenB, HttpMethod.GET, "/quizzes/results?childId=$childA").statusCode).isEqualTo(HttpStatus.NOT_FOUND)

        // Another family: B with B's own child against A's quiz, and A's child via B — both refused, nothing stored.
        assertThat(call(tokenB, HttpMethod.POST, "/quizzes/$quizA/submit?childId=$childB", body).statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(call(tokenB, HttpMethod.POST, "/quizzes/$quizA/submit?childId=$childA", body).statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(call(tokenA, HttpMethod.POST, "/quizzes/$quizB/submit?childId=$childA", body).statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(quizResponses.findByQuizIdOrderByCompletedAtDesc(quizA)).isEmpty()
        assertThat(quizResponses.findByQuizIdOrderByCompletedAtDesc(quizB)).isEmpty()

        // The owner: own story, own child, identical body — stored with the real quiz id and a score of 100.
        val ok = call(tokenA, HttpMethod.POST, "/quizzes/$quizA/submit?childId=$childA", body)
        assertThat(ok.statusCode).isEqualTo(HttpStatus.CREATED)
        assertThat(ok.body).contains("\"score\":100")
        // Three attempts a day; the fourth is refused and not stored.
        assertThat(call(tokenA, HttpMethod.POST, "/quizzes/$quizA/submit?childId=$childA", body).statusCode).isEqualTo(HttpStatus.CREATED)
        assertThat(call(tokenA, HttpMethod.POST, "/quizzes/$quizA/submit?childId=$childA", body).statusCode).isEqualTo(HttpStatus.CREATED)
        assertThat(call(tokenA, HttpMethod.POST, "/quizzes/$quizA/submit?childId=$childA", body).statusCode).isEqualTo(HttpStatus.TOO_MANY_REQUESTS)
        assertThat(quizResponses.findByQuizIdOrderByCompletedAtDesc(quizA)).hasSize(3)
    }

    @Test
    fun `quiz attempt limit holds under 8 parallel submits (review F3)`() {
        val body = mapOf("answers" to mapOf("q1" to "yes"))
        val pool = java.util.concurrent.Executors.newFixedThreadPool(8)
        val start = java.util.concurrent.CountDownLatch(1)
        val results = (1..8).map {
            pool.submit<HttpStatus> {
                start.await()
                call(tokenA, HttpMethod.POST, "/quizzes/$quizA/submit?childId=$childA", body).statusCode as HttpStatus
            }
        }
        start.countDown()
        val statuses = results.map { it.get(60, java.util.concurrent.TimeUnit.SECONDS) }
        pool.shutdown()
        assertThat(statuses.count { it == HttpStatus.CREATED }).isEqualTo(3)
        assertThat(statuses.count { it == HttpStatus.TOO_MANY_REQUESTS }).isEqualTo(5)
        assertThat(quizResponses.findByQuizIdOrderByCompletedAtDesc(quizA)).hasSize(3)
    }

    @Test
    fun `paging bounds - size 0, negative page and huge limits are clamped, not 500 (S-07)`() {
        assertThat(call(tokenA, HttpMethod.GET, "/vocabulary/words?size=0").statusCode).isEqualTo(HttpStatus.OK)
        assertThat(call(tokenA, HttpMethod.GET, "/vocabulary/words?page=-1&size=5").statusCode).isEqualTo(HttpStatus.OK)
        assertThat(call(tokenA, HttpMethod.GET, "/vocabulary/words?page=999999&size=100").statusCode).isEqualTo(HttpStatus.OK)
        assertThat(call(tokenA, HttpMethod.GET, "/quizzes/results?childId=$childA&limit=0").statusCode).isEqualTo(HttpStatus.OK)
    }

    @Test
    fun `teacher profile and classrooms - teacher, enrolled parent, other teacher and strangers`() {
        // Parent B cannot create a teacher profile for parent A.
        assertThat(call(tokenB, HttpMethod.POST, "/teachers", mapOf("parentId" to parentA)).statusCode).isEqualTo(HttpStatus.NOT_FOUND)

        val teacherA = idOf(call(tokenA, HttpMethod.POST, "/teachers", mapOf("schoolName" to "School A")).also {
            assertThat(it.statusCode).isEqualTo(HttpStatus.CREATED)
        }.body)
        // Parent B is a teacher too (their own profile), but not of parent A's classroom.
        val teacherB = idOf(call(tokenB, HttpMethod.POST, "/teachers", mapOf("schoolName" to "School B")).also {
            assertThat(it.statusCode).isEqualTo(HttpStatus.CREATED)
        }.body)
        assertThat(call(tokenA, HttpMethod.GET, "/teachers/$teacherA").statusCode).isEqualTo(HttpStatus.OK)
        assertThat(call(tokenB, HttpMethod.GET, "/teachers/$teacherA").statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(call(tokenA, HttpMethod.GET, "/teachers/parent/$parentA").statusCode).isEqualTo(HttpStatus.OK)
        assertThat(call(tokenB, HttpMethod.GET, "/teachers/parent/$parentA").statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(call(tokenB, HttpMethod.POST, "/teachers/$teacherA/classrooms", mapOf("name" to "Hijack")).statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(call(tokenB, HttpMethod.GET, "/teachers/$teacherA/classrooms").statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(call(tokenB, HttpMethod.GET, "/teachers/$teacherB/classrooms").statusCode).isEqualTo(HttpStatus.OK)

        val classroom = call(tokenA, HttpMethod.POST, "/teachers/$teacherA/classrooms", mapOf("name" to "Class 1"))
        assertThat(classroom.statusCode).isEqualTo(HttpStatus.CREATED)
        val classroomId = idOf(classroom.body)
        val code = Regex("\"code\"\\s*:\\s*\"([^\"]+)\"").find(classroom.body!!)!!.groupValues[1]
        assertThat(code).matches("[ABCDEFGHJKMNPQRSTUVWXYZ23456789]{10}")

        // Not enrolled yet: parent/teacher B sees neither the classroom nor its students.
        assertThat(call(tokenB, HttpMethod.GET, "/teachers/classrooms/$classroomId").statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(call(tokenB, HttpMethod.GET, "/teachers/classrooms/$classroomId/students").statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        // With the code, B may enrol only their own child; the refused join writes nothing.
        assertThat(call(tokenB, HttpMethod.POST, "/teachers/classrooms/join", mapOf("code" to code, "childId" to childA)).statusCode)
            .isEqualTo(HttpStatus.NOT_FOUND)
        call(tokenA, HttpMethod.GET, "/teachers/classrooms/$classroomId/students").let {
            assertThat(it.statusCode).isEqualTo(HttpStatus.OK)
            assertThat(it.body).doesNotContain("\"childId\":$childA")
        }
        assertThat(call(tokenB, HttpMethod.POST, "/teachers/classrooms/join", mapOf("code" to code, "childId" to childB)).statusCode)
            .isEqualTo(HttpStatus.CREATED)
        // Enrolled parent: sees the classroom and their own child's classrooms, never the student list.
        assertThat(call(tokenB, HttpMethod.GET, "/teachers/classrooms/$classroomId").statusCode).isEqualTo(HttpStatus.OK)
        assertThat(call(tokenB, HttpMethod.GET, "/teachers/child/$childB/classrooms").statusCode).isEqualTo(HttpStatus.OK)
        assertThat(call(tokenB, HttpMethod.GET, "/teachers/classrooms/$classroomId/students").statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(call(tokenB, HttpMethod.GET, "/teachers/classrooms/$classroomId/with-students").statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(call(tokenA, HttpMethod.GET, "/teachers/child/$childB/classrooms").statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        // The classroom's teacher (A) sees the students.
        val students = call(tokenA, HttpMethod.GET, "/teachers/classrooms/$classroomId/students")
        assertThat(students.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(students.body).contains("\"childId\":$childB")
        assertThat(call(tokenA, HttpMethod.GET, "/teachers/classrooms/$classroomId/with-students").statusCode).isEqualTo(HttpStatus.OK)
        // A stranger cannot remove the student (and the enrolment stays); the child's parent can.
        assertThat(call(tokenC, HttpMethod.DELETE, "/teachers/classrooms/$classroomId/students/$childB").statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(call(tokenA, HttpMethod.GET, "/teachers/classrooms/$classroomId/students").body).contains("\"childId\":$childB")
        assertThat(call(tokenB, HttpMethod.DELETE, "/teachers/classrooms/$classroomId/students/$childB").statusCode).isEqualTo(HttpStatus.NO_CONTENT)
        assertThat(call(tokenA, HttpMethod.GET, "/teachers/classrooms/$classroomId/students").body).doesNotContain("\"childId\":$childB")
    }
}
