package com.tamixa.application.service

import com.tamixa.domain.Classroom
import com.tamixa.domain.Teacher
import com.tamixa.infrastructure.persistence.ChildJpaRepository
import com.tamixa.infrastructure.persistence.ParentJpaRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

/**
 * Thrown when the signed-in parent asks for a child, teacher profile or classroom that is not theirs. Mapped to 404 so
 * callers cannot learn which ids exist.
 */
class ChildAccessDeniedException(message: String) : RuntimeException(message)

/**
 * Resource ownership for child-level data (reading streaks and levels, vocabulary, quizzes, classrooms). A role check
 * is not ownership: every endpoint that takes a child, teacher or classroom id must pass through here with the
 * caller's email from the security context (never an id from the request).
 *
 * - A child belongs to exactly one parent (`children.parent_id`).
 * - A teacher profile belongs to one parent (`teachers.parent_id`); its classrooms belong to that teacher.
 */
@Service
class ChildAccessService(
    private val parentJpaRepository: ParentJpaRepository,
    private val childJpaRepository: ChildJpaRepository,
    private val teacherService: TeacherService,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /** The caller's parent id; unknown callers are denied. */
    fun parentIdOf(parentEmail: String): Long =
        parentJpaRepository.findByEmail(parentEmail)?.id ?: deny("parent", null)

    /** Returns [childId] when it belongs to the caller, otherwise throws [ChildAccessDeniedException]. */
    fun requireOwnedChild(parentEmail: String, childId: Long): Long {
        val parentId = parentIdOf(parentEmail)
        childJpaRepository.findByIdAndParent_Id(childId, parentId) ?: deny("child", childId)
        return childId
    }

    /** True when [childId] belongs to the caller. */
    fun ownsChild(parentEmail: String, childId: Long): Boolean {
        val parentId = parentJpaRepository.findByEmail(parentEmail)?.id ?: return false
        return childJpaRepository.findByIdAndParent_Id(childId, parentId) != null
    }

    /** The caller's own teacher profile [teacherId]. */
    fun requireOwnedTeacher(parentEmail: String, teacherId: Long): Teacher {
        val parentId = parentIdOf(parentEmail)
        val teacher = teacherService.getTeacherById(teacherId)
        if (teacher == null || teacher.parentId != parentId) deny("teacher", teacherId)
        return teacher
    }

    /** A classroom taught by the caller's teacher profile. */
    fun requireTeacherOfClassroom(parentEmail: String, classroomId: Long): Classroom {
        val classroom = teacherService.getClassroomById(classroomId) ?: deny("classroom", classroomId)
        requireOwnedTeacher(parentEmail, classroom.teacherId)
        return classroom
    }

    /** A classroom the caller teaches, or one where one of the caller's children is enrolled. */
    fun requireClassroomMember(parentEmail: String, classroomId: Long): Classroom {
        val classroom = teacherService.getClassroomById(classroomId) ?: deny("classroom", classroomId)
        val parentId = parentIdOf(parentEmail)
        val teaches = teacherService.getTeacherById(classroom.teacherId)?.parentId == parentId
        val enrolled = !teaches && teacherService.getClassroomStudents(classroomId)
            .any { childJpaRepository.findByIdAndParent_Id(it.childId, parentId) != null }
        if (!teaches && !enrolled) deny("classroom", classroomId)
        return classroom
    }

    private fun deny(kind: String, id: Long?): Nothing {
        log.warn("Child data access denied kind={} id={}", kind, id)
        throw ChildAccessDeniedException("Not found")
    }
}
