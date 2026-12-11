package kz.platonus;

public final class Teacher extends Person {
    private final String teacherID;
    private final String department;
    private final String position;

    public Teacher(String id, String name, int age, String email, String teacherID, String department, String position) {
        super(id, name, age, email);
        this.teacherID = required(teacherID);
        this.department = required(department);
        this.position = required(position);
    }
    public String getTeacherID() { return teacherID; }
    public String getDepartment() { return department; }
    public String getPosition() { return position; }
    @Override public String showInfo() { return "Оқытушы: " + getName() + " · " + department; }
}
