package com.tamixa.api.education

import com.tamixa.api.education.dto.*
import com.tamixa.application.service.ChildAccessDeniedException
import com.tamixa.application.service.ChildAccessService
import com.tamixa.application.service.TeacherService
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*
import jakarta.validation.Valid
import java.security.Principal

/**
 * Teacher profiles and classrooms. Ownership (2026-12-02): a teacher profile belongs to the signed-in parent; only
 * that teacher manages its classrooms and sees their students; a parent may only enrol, list or remove their own
 * children. Ids in the path or body never grant access by themselves ([ChildAccessService]).
 */
@RestController
@RequestMapping("/api/v1/teachers")
@PreAuthorize("hasRole('PARENT')")
class TeacherController(
    private val teacherService: TeacherService,
    private val childAccess: ChildAccessService,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @PostMapping
    fun createTeacher(@Valid @RequestBody request: CreateTeacherRequest, principal: Principal): ResponseEntity<TeacherResponse> {
        // The teacher profile is always the caller's own; a different parentId in the body is refused.
        val parentId = childAccess.parentIdOf(principal.name)
        if (request.parentId != null && request.parentId != parentId) throw ChildAccessDeniedException("Not found")
        val teacher = teacherService.createTeacher(parentId, request.schoolName)
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(TeacherResponse.from(teacher))
    }

    @GetMapping("/{teacherId}")
    fun getTeacher(@PathVariable teacherId: Long, principal: Principal): ResponseEntity<TeacherResponse> {
        val teacher = childAccess.requireOwnedTeacher(principal.name, teacherId)
        return ResponseEntity.ok(TeacherResponse.from(teacher))
    }

    @GetMapping("/parent/{parentId}")
    fun getTeacherByParent(@PathVariable parentId: Long, principal: Principal): ResponseEntity<TeacherResponse> {
        if (parentId != childAccess.parentIdOf(principal.name)) throw ChildAccessDeniedException("Not found")
        val teacher = teacherService.getTeacherByParentId(parentId)
            ?: return ResponseEntity.notFound().build()
        return ResponseEntity.ok(TeacherResponse.from(teacher))
    }

    @PostMapping("/{teacherId}/classrooms")
    fun createClassroom(
        @PathVariable teacherId: Long,
        @Valid @RequestBody request: CreateClassroomRequest,
        principal: Principal,
    ): ResponseEntity<ClassroomResponse> {
        childAccess.requireOwnedTeacher(principal.name, teacherId)
        val classroom = teacherService.createClassroom(teacherId, request.name, request.subject, request.gradeLevel)
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ClassroomResponse.from(classroom))
    }

    @GetMapping("/{teacherId}/classrooms")
    fun getTeacherClassrooms(@PathVariable teacherId: Long, principal: Principal): ResponseEntity<List<ClassroomResponse>> {
        childAccess.requireOwnedTeacher(principal.name, teacherId)
        val classrooms = teacherService.getClassroomsByTeacher(teacherId)
        return ResponseEntity.ok(classrooms.map { ClassroomResponse.from(it) })
    }

    @GetMapping("/classrooms/{classroomId}")
    fun getClassroom(@PathVariable classroomId: Long, principal: Principal): ResponseEntity<ClassroomResponse> {
        val classroom = childAccess.requireClassroomMember(principal.name, classroomId)
        return ResponseEntity.ok(ClassroomResponse.from(classroom))
    }

    @GetMapping("/classrooms/code/{code}")
    fun getClassroomByCode(@PathVariable code: String): ResponseEntity<ClassroomResponse> {
        val classroom = teacherService.getClassroomByCode(code)
            ?: return ResponseEntity.notFound().build()
        return ResponseEntity.ok(ClassroomResponse.from(classroom))
    }

    @PostMapping("/classrooms/join")
    fun joinClassroom(@Valid @RequestBody request: JoinClassroomRequest, principal: Principal): ResponseEntity<ClassroomStudentResponse> {
        // Knowing the classroom code is the invitation; the child must still be the caller's own.
        childAccess.requireOwnedChild(principal.name, request.childId)
        val classroom = teacherService.getClassroomByCode(request.code)
            ?: return ResponseEntity.notFound().build()
        
        teacherService.addStudentToClassroom(classroom.id, request.childId)
        val classroomStudent = teacherService.getClassroomStudent(classroom.id, request.childId)
            ?: return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build()
        
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ClassroomStudentResponse.from(classroomStudent))
    }

    @GetMapping("/classrooms/{classroomId}/students")
    fun getClassroomStudents(@PathVariable classroomId: Long, principal: Principal): ResponseEntity<List<ClassroomStudentResponse>> {
        childAccess.requireTeacherOfClassroom(principal.name, classroomId)
        val students = teacherService.getClassroomStudents(classroomId)
        return ResponseEntity.ok(students.map { ClassroomStudentResponse.from(it) })
    }

    @DeleteMapping("/classrooms/{classroomId}/students/{childId}")
    fun removeStudentFromClassroom(
        @PathVariable classroomId: Long,
        @PathVariable childId: Long,
        principal: Principal,
    ): ResponseEntity<Void> {
        // The child's own parent, or the classroom's teacher, may remove a student.
        if (!childAccess.ownsChild(principal.name, childId)) childAccess.requireTeacherOfClassroom(principal.name, classroomId)
        teacherService.removeStudentFromClassroom(classroomId, childId)
        return ResponseEntity.noContent().build()
    }

    @GetMapping("/child/{childId}/classrooms")
    fun getChildClassrooms(@PathVariable childId: Long, principal: Principal): ResponseEntity<List<ClassroomResponse>> {
        childAccess.requireOwnedChild(principal.name, childId)
        val classrooms = teacherService.getClassroomsForChild(childId)
        return ResponseEntity.ok(classrooms.map { ClassroomResponse.from(it) })
    }

    @GetMapping("/classrooms/{classroomId}/with-students")
    fun getClassroomWithStudents(@PathVariable classroomId: Long, principal: Principal): ResponseEntity<ClassroomWithStudentsResponse> {
        childAccess.requireTeacherOfClassroom(principal.name, classroomId)
        val classroomWithStudents = teacherService.getClassroomWithStudents(classroomId)
            ?: return ResponseEntity.notFound().build()
        
        return ResponseEntity.ok(
            ClassroomWithStudentsResponse(
                classroom = ClassroomResponse.from(classroomWithStudents.classroom),
                students = classroomWithStudents.students.map { ClassroomStudentResponse.from(it) }
            )
        )
    }
}