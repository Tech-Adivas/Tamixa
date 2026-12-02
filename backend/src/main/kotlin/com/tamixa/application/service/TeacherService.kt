package com.tamixa.application.service

import com.tamixa.application.port.TeacherRepositoryPort
import com.tamixa.domain.Classroom
import com.tamixa.domain.ClassroomStudent
import com.tamixa.domain.Teacher
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.time.Instant
import java.util.*

@Service
class TeacherService(
    private val teacherRepository: TeacherRepositoryPort
) {
    private val log = LoggerFactory.getLogger(javaClass)
    
    fun createTeacher(parentId: Long, schoolName: String? = null): Teacher {
        val teacher = Teacher(
            id = 0,
            parentId = parentId,
            schoolName = schoolName,
            verifiedAt = null,
            createdAt = Instant.now()
        )
        return teacherRepository.saveTeacher(teacher)
    }
    
    fun getTeacherByParentId(parentId: Long): Teacher? {
        return teacherRepository.findTeacherByParentId(parentId)
    }
    
    fun getTeacherById(teacherId: Long): Teacher? {
        return teacherRepository.findTeacherById(teacherId)
    }
    
    fun createClassroom(teacherId: Long, name: String, subject: String? = null, gradeLevel: String? = null): Classroom {
        val classroom = Classroom(
            id = 0,
            teacherId = teacherId,
            name = name,
            code = generateClassroomCode(),
            subject = subject,
            gradeLevel = gradeLevel,
            createdAt = Instant.now()
        )
        return teacherRepository.saveClassroom(classroom)
    }
    
    fun getClassroomByCode(code: String): Classroom? {
        return teacherRepository.findClassroomByCode(code)
    }
    
    fun getClassroomById(classroomId: Long): Classroom? {
        return teacherRepository.findClassroomById(classroomId)
    }
    
    fun getClassroomsByTeacher(teacherId: Long): List<Classroom> {
        return teacherRepository.findClassroomsByTeacherId(teacherId)
    }
    
    fun addStudentToClassroom(classroomId: Long, childId: Long) {
        val existing = teacherRepository.findClassroomStudent(classroomId, childId)
        if (existing != null) {
            return // Already enrolled
        }
        
        val classroomStudent = ClassroomStudent(
            id = 0,
            classroomId = classroomId,
            childId = childId,
            joinedAt = Instant.now()
        )
        teacherRepository.saveClassroomStudent(classroomStudent)
    }
    
    fun removeStudentFromClassroom(classroomId: Long, childId: Long) {
        teacherRepository.deleteClassroomStudent(classroomId, childId)
    }
    
    fun getClassroomStudents(classroomId: Long): List<ClassroomStudent> {
        return teacherRepository.findClassroomStudents(classroomId)
    }
    
    fun getClassroomsForChild(childId: Long): List<Classroom> {
        return teacherRepository.findClassroomsByChildId(childId)
    }
    
    fun getClassroomWithStudents(classroomId: Long): ClassroomWithStudents? {
        val classroom = teacherRepository.findClassroomById(classroomId) ?: return null
        val students = teacherRepository.findClassroomStudents(classroomId)
        return ClassroomWithStudents(classroom, students)
    }
    
    fun getClassroomStudent(classroomId: Long, childId: Long): ClassroomStudent? {
        return teacherRepository.findClassroomStudent(classroomId, childId)
    }
    
    /**
     * A classroom join code (S-06): 10 characters from a 31-character alphabet without look-alikes (no 0/O, 1/I/L),
     * drawn with [SecureRandom] (about 49 bits, not guessable), regenerated if it already exists. The database also
     * enforces uniqueness (`classrooms.code UNIQUE`).
     */
    internal fun generateClassroomCode(): String {
        repeat(10) {
            val code = (1..CODE_LENGTH).map { CODE_ALPHABET[codeRandom.nextInt(CODE_ALPHABET.length)] }.joinToString("")
            if (getClassroomByCode(code) == null) return code
        }
        throw IllegalStateException("Could not create a unique classroom code")
    }

    private companion object {
        const val CODE_LENGTH = 10
        const val CODE_ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
        val codeRandom = java.security.SecureRandom()
    }
    
    data class ClassroomWithStudents(
        val classroom: Classroom,
        val students: List<ClassroomStudent>
    )
}