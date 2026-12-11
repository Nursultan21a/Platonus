package kz.platonus;

import static org.junit.jupiter.api.Assertions.*;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class DomainTest {
    private final Group group = new Group("g1", "ИС-24-09К");
    private final Student student = new Student("s1", "Студент", 20, "student@example.test", "S001", group, 2024);
    private final Teacher teacher = new Teacher("t1", "Оқытушы", 35, "teacher@example.test", "T001", "IT", "Доцент");
    private Course course(String id, int credits) { return new Course(id, "Пән " + id, id, credits, teacher); }

    @Test void personReferenceCallsTheCorrectOverride() {
        Person first = student, second = teacher;
        assertTrue(first.showInfo().startsWith("Студент:"));
        assertTrue(second.showInfo().startsWith("Оқытушы:"));
    }
    @Test void validatesNamesEmailAgeAndCredits() {
        assertThrows(IllegalArgumentException.class, () -> student.setName(" "));
        assertThrows(IllegalArgumentException.class, () -> new Teacher("t", "Name", -1, "", "T2", "IT", "Доцент"));
        assertThrows(IllegalArgumentException.class, () -> new Teacher("t", "Name", 30, "invalid", "T2", "IT", "Доцент"));
        assertThrows(IllegalArgumentException.class, () -> course("bad", 0));
        assertThrows(IllegalArgumentException.class, () -> course("bad", 31));
    }
    @Test void rejectsInvalidScoresIncludingNonFiniteNumbers() {
        for (double score : new double[]{-1, 100.1, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThrows(GradeException.class, () -> new Grade("r", student, course("c", 5), score, LocalDate.now()));
        }
    }
    @Test void scoreThresholdsMatchTheOriginalProject() {
        assertEquals(0, GPACalculator.points(59.9));
        assertEquals(1, GPACalculator.points(60));
        assertEquals(2, GPACalculator.points(70));
        assertEquals(3, GPACalculator.points(80));
        assertEquals(4, GPACalculator.points(90));
        assertEquals(4, GPACalculator.points(100));
    }
    @Test void gpaUsesCreditsRatherThanUnweightedAverage() throws Exception {
        Transcript transcript = new Transcript("tr", student);
        transcript.addGrade(new Grade("r1", student, course("a", 5), 95, LocalDate.now()));
        transcript.addGrade(new Grade("r2", student, course("b", 3), 75, LocalDate.now()));
        assertEquals(3.25, GPACalculator.calculateGPA(transcript));
        assertEquals("3.25", GPACalculator.getGPAString(GPACalculator.calculateGPA(transcript)));
    }
    @Test void emptyTranscriptHasZeroGpa() { assertEquals(0, GPACalculator.calculateGPA(new Transcript("tr", student))); }
    @Test void transcriptRejectsWrongStudentAndDuplicateCourse() throws Exception {
        Transcript transcript = new Transcript("tr", student);
        Course course = course("c", 5);
        transcript.addGrade(new Grade("r1", student, course, 90, LocalDate.now()));
        assertThrows(IllegalArgumentException.class, () -> transcript.addGrade(new Grade("r2", student, course, 85, LocalDate.now())));
        Student another = new Student("s2", "Other", 20, "", "S2", group, 2024);
        assertThrows(IllegalArgumentException.class, () -> transcript.addGrade(new Grade("r3", another, course("other", 4), 85, LocalDate.now())));
        assertThrows(UnsupportedOperationException.class, () -> transcript.getGrades().clear());
    }
    @Test void groupProtectsItsStudentList() {
        group.addStudent(student);
        assertThrows(IllegalArgumentException.class, () -> group.addStudent(student));
        assertThrows(UnsupportedOperationException.class, () -> group.getStudents().clear());
        Group other = new Group("g2", "Other");
        assertThrows(IllegalArgumentException.class, () -> other.addStudent(student));
    }
}
