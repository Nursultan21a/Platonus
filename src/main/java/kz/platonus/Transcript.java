package kz.platonus;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class Transcript {
    private final String id;
    private final Student student;
    private final List<Grade> grades = new ArrayList<>();
    public Transcript(String id, Student student) { this.id = Person.required(id); this.student = Objects.requireNonNull(student); }
    public String getId() { return id; }
    public Student getStudent() { return student; }
    public List<Grade> getGrades() { return List.copyOf(grades); }
    public void addGrade(Grade grade) {
        if (!grade.getStudent().getId().equals(student.getId())) throw new IllegalArgumentException("Баға басқа студентке тиесілі");
        if (grades.stream().anyMatch(g -> g.getCourse().getId().equals(grade.getCourse().getId()))) {
            throw new IllegalArgumentException("Бұл пән транскриптте бар");
        }
        grades.add(grade);
    }
}
