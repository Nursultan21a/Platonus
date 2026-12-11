package kz.platonus;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CsvStorageTest {
    @TempDir Path directory;
    @Test void exportsUnicodeAndEscapesCommasAndQuotes() throws Exception {
        Group group = new Group("g", "ИС-24");
        Student student = new Student("s", "Аты, \"Тегі\"", 20, "", "S1", group, 2024);
        Teacher teacher = new Teacher("t", "Teacher", 30, "", "T1", "IT", "Teacher");
        Course course = new Course("c", "Java, OOP", "C1", 5, teacher);
        Transcript transcript = new Transcript("tr", student);
        transcript.addGrade(new Grade("r", student, course, 95, LocalDate.of(2026, 12, 11)));
        Path file = directory.resolve("transcript.csv");
        Saveable storage = new CsvStorage(file); storage.save(transcript);
        String csv = Files.readString(file);
        assertTrue(csv.startsWith("\ufeffСтудент"));
        assertTrue(csv.contains("\"Аты, \"\"Тегі\"\"\""));
        assertTrue(csv.contains("\"Java, OOP\""));
    }
    @Test void prefixesSpreadsheetFormulasAsText() throws Exception {
        Group group = new Group("g", "G");
        Student student = new Student("s", "=1+1", 20, "", "S1", group, 2024);
        Teacher teacher = new Teacher("t", "T", 30, "", "T1", "IT", "Teacher");
        Transcript transcript = new Transcript("tr", student);
        transcript.addGrade(new Grade("r", student, new Course("c", "Course", "C", 5, teacher), 90, LocalDate.now()));
        Path file = directory.resolve("out.csv"); new CsvStorage(file).save(transcript);
        assertTrue(Files.readString(file).contains("\"'=1+1\""));
    }
}
