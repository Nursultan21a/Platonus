package kz.platonus;

import java.time.LocalDate;
import java.util.Objects;

public final class Grade {
    private final String id;
    private final Student student;
    private final Course course;
    private final double score;
    private final LocalDate date;
    public Grade(String id, Student student, Course course, double score, LocalDate date) throws GradeException {
        if (!Double.isFinite(score) || score < 0 || score > 100) throw new GradeException("Баға 0–100 аралығында болсын");
        this.id = Person.required(id); this.student = Objects.requireNonNull(student);
        this.course = Objects.requireNonNull(course); this.score = score; this.date = Objects.requireNonNull(date);
    }
    public String getId() { return id; }
    public Student getStudent() { return student; }
    public Course getCourse() { return course; }
    public double getScore() { return score; }
    public LocalDate getDate() { return date; }
}
