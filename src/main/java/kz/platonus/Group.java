package kz.platonus;

import java.util.ArrayList;
import java.util.List;

public final class Group {
    private final String id;
    private final String name;
    private final List<Student> students = new ArrayList<>();
    public Group(String id, String name) { this.id = Person.required(id); this.name = Person.required(name); }
    public String getId() { return id; }
    public String getName() { return name; }
    public List<Student> getStudents() { return List.copyOf(students); }
    public void addStudent(Student student) {
        if (student.getGroup() != this) throw new IllegalArgumentException("Студент басқа топқа тиесілі");
        if (students.stream().anyMatch(s -> s.getId().equals(student.getId()))) throw new IllegalArgumentException("Студент топта бар");
        students.add(student);
    }
    public void removeStudent(String id) { students.removeIf(s -> s.getId().equals(id)); }
}
