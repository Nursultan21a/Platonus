package kz.platonus;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AcademicRegistryTest {
    @TempDir Path directory;
    private AcademicRegistry registry() throws Exception { return new AcademicRegistry(directory.resolve("data.json")); }
    private JsonObject state(AcademicRegistry registry) { return new Gson().toJsonTree(registry.snapshot()).getAsJsonObject(); }
    private Map<String, String> newStudent() { return Map.of("name", "Тест Студент", "studentID", "TEST001", "group", "Жаңа топ", "year", "2026", "age", "20", "email", "test@example.test"); }

    @Test void seedsAnEmptyInstallationOnlyOnce() throws Exception {
        assertEquals(6, state(registry()).getAsJsonArray("students").size());
        assertEquals(6, state(registry()).getAsJsonArray("students").size());
    }
    @Test void studentAndNewGroupSurviveReopening() throws Exception {
        AcademicRegistry first = registry(); first.addStudent(newStudent());
        JsonObject reopened = state(registry());
        assertEquals(7, reopened.getAsJsonArray("students").size());
        assertEquals(3, reopened.getAsJsonArray("groups").size());
        assertTrue(reopened.toString().contains("Тест Студент"));
    }
    @Test void updatingGradeDoesNotDuplicateCourseCredits() throws Exception {
        AcademicRegistry first = registry();
        int count = state(first).getAsJsonArray("grades").size();
        first.putGrade(Map.of("studentId", "s1", "courseId", "c1", "score", "100"));
        assertEquals(count, state(first).getAsJsonArray("grades").size());
        assertEquals(100, registry().transcript("s1").getGrades().get(0).getScore());
    }
    @Test void invalidOperationLeavesMemoryAndDiskUnchanged() throws Exception {
        AcademicRegistry first = registry();
        byte[] before = Files.readAllBytes(directory.resolve("data.json"));
        String snapshot = state(first).toString();
        assertThrows(GradeException.class, () -> first.putGrade(Map.of("studentId", "s1", "courseId", "c1", "score", "101")));
        assertArrayEquals(before, Files.readAllBytes(directory.resolve("data.json")));
        assertEquals(snapshot, state(first).toString());
    }
    @Test void rejectsDuplicateStudentNumberWithoutAddingAnotherGroup() throws Exception {
        AcademicRegistry first = registry(); first.addStudent(newStudent());
        String before = state(first).toString();
        assertThrows(IllegalArgumentException.class, () -> first.addStudent(newStudent()));
        assertEquals(before, state(first).toString());
    }
    @Test void preventsDeletingReferencedTeacherOrCourse() throws Exception {
        AcademicRegistry first = registry();
        assertThrows(IllegalArgumentException.class, () -> first.delete("teachers", "t1"));
        assertThrows(IllegalArgumentException.class, () -> first.delete("courses", "c1"));
        assertEquals(3, state(first).getAsJsonArray("teachers").size());
    }
    @Test void deletingStudentRemovesOnlyTheirGrades() throws Exception {
        AcademicRegistry first = registry(); first.delete("students", "s1");
        JsonObject reopened = state(registry());
        assertEquals(5, reopened.getAsJsonArray("students").size());
        assertEquals(20, reopened.getAsJsonArray("grades").size());
        assertEquals(4, registry().transcript("s2").getGrades().size());
    }
    @Test void corruptedFileIsNeverReplacedWithDemoData() throws Exception {
        Path path = directory.resolve("data.json"); Files.writeString(path, "broken");
        assertThrows(java.io.IOException.class, this::registry);
        assertEquals("broken", Files.readString(path));
    }

    @Test void newTeacherCourseAndGradeKeepTheirReferencesAfterReopening() throws Exception {
        AcademicRegistry first = registry();
        first.addTeacher(Map.of("name", "Тест Оқытушы", "teacherID", "TEST-T", "department", "IT", "position", "Доцент", "age", "40", "email", ""));
        var teacherRows = state(first).getAsJsonArray("teachers");
        String teacherId = teacherRows.get(teacherRows.size() - 1).getAsJsonObject().get("id").getAsString();
        first.addCourse(Map.of("name", "Жаңа пән", "code", "NEW001", "credits", "3", "teacherId", teacherId));
        var courseRows = state(first).getAsJsonArray("courses");
        String courseId = courseRows.get(courseRows.size() - 1).getAsJsonObject().get("id").getAsString();
        first.putGrade(Map.of("studentId", "s1", "courseId", courseId, "score", "88"));
        AcademicRegistry reopened = registry();
        Grade last = reopened.transcript("s1").getGrades().get(4);
        assertEquals(88, last.getScore());
        assertEquals("TEST-T", last.getCourse().getTeacher().getTeacherID());
        reopened.delete("grades", last.getId());
        reopened.delete("courses", courseId);
        reopened.delete("teachers", teacherId);
        assertEquals(3, state(registry()).getAsJsonArray("teachers").size());
    }

    @Test void duplicateCourseOrMissingTeacherNeverChangesData() throws Exception {
        AcademicRegistry first = registry();
        String before = state(first).toString();
        assertThrows(IllegalArgumentException.class, () -> first.addCourse(Map.of("name", "Duplicate", "code", "oop201", "credits", "5", "teacherId", "t1")));
        assertThrows(IllegalArgumentException.class, () -> first.addCourse(Map.of("name", "Missing teacher", "code", "NEW", "credits", "5", "teacherId", "missing")));
        assertEquals(before, state(first).toString());
    }
}
