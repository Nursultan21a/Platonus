package kz.platonus;

/** Студент пен оқытушыға ортақ абстрактілі класс. */
public abstract class Person {
    private final String id;
    private String name;
    private final int age;
    private final String email;

    protected Person(String id, String name, int age, String email) {
        this.id = required(id);
        this.name = required(name);
        if (age < 0 || age > 120) throw new IllegalArgumentException("Жас 0–120 аралығында болсын");
        this.age = age;
        this.email = email == null ? "" : email.trim();
        if (!this.email.isEmpty() && !this.email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
            throw new IllegalArgumentException("Email дұрыс жазылмаған");
        }
    }

    static String required(String value) {
        if (value == null || value.isBlank() || value.length() > 160 || value.chars().anyMatch(c -> c < 32)) {
            throw new IllegalArgumentException("Мәтін бос болмасын және 160 таңбадан аспасын");
        }
        return value.trim();
    }
    public String getId() { return id; }
    public String getName() { return name; }
    public int getAge() { return age; }
    public String getEmail() { return email; }
    public void setName(String name) { this.name = required(name); }
    public abstract String showInfo();
}
