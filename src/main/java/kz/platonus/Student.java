package kz.platonus;

import java.util.Objects;

public final class Student extends Person {
    private final String studentID;
    private final Group group;
    private final int enrollmentYear;

    public Student(String id, String name, int age, String email, String studentID, Group group, int enrollmentYear) {
        super(id, name, age, email);
        this.studentID = required(studentID);
        this.group = Objects.requireNonNull(group);
        if (enrollmentYear < 2000 || enrollmentYear > 2100) throw new IllegalArgumentException("Оқуға түсу жылын тексеріңіз");
        this.enrollmentYear = enrollmentYear;
    }
    public String getStudentID() { return studentID; }
    public Group getGroup() { return group; }
    public int getEnrollmentYear() { return enrollmentYear; }
    @Override public String showInfo() { return "Студент: " + getName() + " · " + group.getName(); }
}
