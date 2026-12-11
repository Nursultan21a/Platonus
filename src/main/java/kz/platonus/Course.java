package kz.platonus;

import java.util.Objects;

public final class Course {
    private final String id, name, code;
    private final int credits;
    private final Teacher teacher;
    public Course(String id, String name, String code, int credits, Teacher teacher) {
        this.id = Person.required(id); this.name = Person.required(name); this.code = Person.required(code);
        if (credits < 1 || credits > 30) throw new IllegalArgumentException("Кредит 1–30 аралығында болсын");
        this.credits = credits; this.teacher = Objects.requireNonNull(teacher);
    }
    public String getId() { return id; }
    public String getName() { return name; }
    public String getCode() { return code; }
    public int getCredits() { return credits; }
    public Teacher getTeacher() { return teacher; }
}
