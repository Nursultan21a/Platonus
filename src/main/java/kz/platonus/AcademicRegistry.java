package kz.platonus;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** UML класстарын байланыстырады және өзгерістерді JSON файлында сақтайды. */
public final class AcademicRegistry {
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
    private final Path file;
    private final Map<String, Group> groups = new LinkedHashMap<>();
    private final Map<String, Student> students = new LinkedHashMap<>();
    private final Map<String, Teacher> teachers = new LinkedHashMap<>();
    private final Map<String, Course> courses = new LinkedHashMap<>();
    private final Map<String, Grade> grades = new LinkedHashMap<>();

    public AcademicRegistry(Path file) throws IOException {
        this.file = file.toAbsolutePath();
        Files.createDirectories(this.file.getParent());
        if (Files.exists(file)) {
            try {
                if (Files.size(file) > 5_000_000) throw new IOException("Дерек файлы тым үлкен");
                read(JsonParser.parseString(Files.readString(file)).getAsJsonObject());
            } catch (RuntimeException | GradeException e) {
                throw new IOException("Дерек файлы қате. Бастапқы файл өзгертілмеді.", e);
            }
        } else {
            try { seed(); save(); } catch (GradeException e) { throw new IOException(e); }
        }
    }

    public synchronized Map<String, Object> snapshot() {
        List<Object> groupRows = new ArrayList<>(), studentRows = new ArrayList<>(), teacherRows = new ArrayList<>();
        List<Object> courseRows = new ArrayList<>(), gradeRows = new ArrayList<>();
        for (Group g : groups.values()) groupRows.add(row("id", g.getId(), "name", g.getName(), "count", g.getStudents().size()));
        for (Student s : students.values()) {
            Person person = s; // Полиморфизм: Student.showInfo() шақырылады.
            studentRows.add(row("id", s.getId(), "name", s.getName(), "age", s.getAge(), "email", s.getEmail(),
                    "studentID", s.getStudentID(), "groupId", s.getGroup().getId(), "group", s.getGroup().getName(),
                    "year", s.getEnrollmentYear(), "gpa", GPACalculator.calculateGPA(transcript(s.getId())), "info", person.showInfo()));
        }
        for (Teacher t : teachers.values()) {
            Person person = t; // Сол әдіс Teacher класында басқа нәтиже береді.
            teacherRows.add(row("id", t.getId(), "name", t.getName(), "age", t.getAge(), "email", t.getEmail(),
                    "teacherID", t.getTeacherID(), "department", t.getDepartment(), "position", t.getPosition(), "info", person.showInfo()));
        }
        for (Course c : courses.values()) courseRows.add(row("id", c.getId(), "name", c.getName(), "code", c.getCode(),
                "credits", c.getCredits(), "teacherId", c.getTeacher().getId(), "teacher", c.getTeacher().getName()));
        for (Grade g : grades.values()) gradeRows.add(row("id", g.getId(), "studentId", g.getStudent().getId(),
                "student", g.getStudent().getName(), "group", g.getStudent().getGroup().getName(),
                "courseId", g.getCourse().getId(), "course", g.getCourse().getName(), "code", g.getCourse().getCode(),
                "credits", g.getCourse().getCredits(), "score", g.getScore(), "points", GPACalculator.points(g.getScore()), "date", g.getDate().toString()));
        return row("schema", 1, "groups", groupRows, "students", studentRows, "teachers", teacherRows, "courses", courseRows, "grades", gradeRows);
    }

    public synchronized void addStudent(Map<String, String> input) throws IOException, GradeException {
        change(() -> {
            String number = Person.required(input.get("studentID"));
            if (students.values().stream().anyMatch(s -> s.getStudentID().equalsIgnoreCase(number))) {
                throw new IllegalArgumentException("Бұл студент нөмірі тіркелген");
            }
            String groupName = Person.required(input.get("group"));
            Group group = groups.values().stream().filter(g -> g.getName().equalsIgnoreCase(groupName)).findFirst()
                    .orElseGet(() -> { Group g = new Group(id(), groupName); groups.put(g.getId(), g); return g; });
            Student student = new Student(id(), input.get("name"), integer(input, "age"), input.get("email"),
                    number, group, integer(input, "year"));
            group.addStudent(student);
            students.put(student.getId(), student);
        });
    }

    public synchronized void addTeacher(Map<String, String> input) throws IOException, GradeException {
        change(() -> {
            String number = Person.required(input.get("teacherID"));
            if (teachers.values().stream().anyMatch(t -> t.getTeacherID().equalsIgnoreCase(number))) {
                throw new IllegalArgumentException("Бұл оқытушы нөмірі тіркелген");
            }
            Teacher teacher = new Teacher(id(), input.get("name"), integer(input, "age"), input.get("email"),
                    number, input.get("department"), input.get("position"));
            teachers.put(teacher.getId(), teacher);
        });
    }

    public synchronized void addCourse(Map<String, String> input) throws IOException, GradeException {
        change(() -> {
            String code = Person.required(input.get("code")).toUpperCase(Locale.ROOT);
            if (courses.values().stream().anyMatch(c -> c.getCode().equalsIgnoreCase(code))) {
                throw new IllegalArgumentException("Бұл пән коды тіркелген");
            }
            Course course = new Course(id(), input.get("name"), code, integer(input, "credits"), require(teachers, input.get("teacherId")));
            courses.put(course.getId(), course);
        });
    }

    public synchronized void putGrade(Map<String, String> input) throws IOException, GradeException {
        change(() -> {
            Student student = require(students, input.get("studentId"));
            Course course = require(courses, input.get("courseId"));
            String existing = grades.values().stream().filter(g -> g.getStudent() == student && g.getCourse() == course)
                    .map(Grade::getId).findFirst().orElseGet(AcademicRegistry::id);
            Grade grade = new Grade(existing, student, course, Double.parseDouble(input.getOrDefault("score", "")), LocalDate.now());
            grades.put(existing, grade);
        });
    }

    public synchronized void delete(String type, String id) throws IOException, GradeException {
        change(() -> {
            switch (type) {
                case "students" -> {
                    Student student = require(students, id);
                    grades.values().removeIf(g -> g.getStudent().getId().equals(id));
                    student.getGroup().removeStudent(id); students.remove(id);
                }
                case "teachers" -> {
                    require(teachers, id);
                    if (courses.values().stream().anyMatch(c -> c.getTeacher().getId().equals(id))) {
                        throw new IllegalArgumentException("Алдымен оқытушыға бекітілген пәндерді алып тастаңыз");
                    }
                    teachers.remove(id);
                }
                case "courses" -> {
                    require(courses, id);
                    if (grades.values().stream().anyMatch(g -> g.getCourse().getId().equals(id))) {
                        throw new IllegalArgumentException("Алдымен осы пәннің бағаларын алып тастаңыз");
                    }
                    courses.remove(id);
                }
                case "grades" -> { require(grades, id); grades.remove(id); }
                default -> throw new IllegalArgumentException("Бөлім табылмады");
            }
        });
    }

    public synchronized Transcript transcript(String studentId) {
        Student student = require(students, studentId);
        Transcript transcript = new Transcript("TR-" + student.getStudentID(), student);
        for (Grade grade : grades.values()) if (grade.getStudent() == student) transcript.addGrade(grade);
        return transcript;
    }

    public synchronized byte[] export(String studentId) throws IOException {
        Path exportFile = file.getParent().resolve("exports/transcript.csv");
        Saveable storage = new CsvStorage(exportFile); // Интерфейс арқылы полиморфизм.
        storage.save(transcript(studentId));
        return Files.readAllBytes(exportFile);
    }

    private interface Change { void run() throws GradeException; }
    private void change(Change change) throws IOException, GradeException {
        JsonObject before = JSON.toJsonTree(snapshot()).getAsJsonObject();
        try {
            change.run();
            if (students.size() > 2000 || teachers.size() > 2000 || courses.size() > 2000 || grades.size() > 20_000) {
                throw new IllegalArgumentException("Оқу жобасының деректер шегіне жетті");
            }
            save();
        } catch (IOException | GradeException | RuntimeException e) {
            try { read(before); } catch (Exception restore) { e.addSuppressed(restore); }
            throw e;
        }
    }

    private void save() throws IOException {
        String content = JSON.toJson(snapshot());
        if (content.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 5_000_000) throw new IOException("Файл тым үлкен");
        Path temporary = Files.createTempFile(file.getParent(), "platonus-", ".tmp");
        try {
            Files.writeString(temporary, content);
            try { Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException e) { Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING); }
        } finally { Files.deleteIfExists(temporary); }
    }

    private void read(JsonObject data) throws GradeException {
        if (data.get("schema").getAsInt() != 1) throw new IllegalArgumentException("Белгісіз файл нұсқасы");
        groups.clear(); students.clear(); teachers.clear(); courses.clear(); grades.clear();
        for (var value : data.getAsJsonArray("groups")) {
            JsonObject o = value.getAsJsonObject(); Group g = new Group(text(o, "id"), text(o, "name")); putUnique(groups, g.getId(), g);
        }
        for (var value : data.getAsJsonArray("teachers")) {
            JsonObject o = value.getAsJsonObject(); Teacher t = new Teacher(text(o, "id"), text(o, "name"), o.get("age").getAsInt(),
                    text(o, "email"), text(o, "teacherID"), text(o, "department"), text(o, "position")); putUnique(teachers, t.getId(), t);
        }
        for (var value : data.getAsJsonArray("students")) {
            JsonObject o = value.getAsJsonObject(); Group group = require(groups, text(o, "groupId"));
            Student s = new Student(text(o, "id"), text(o, "name"), o.get("age").getAsInt(), text(o, "email"),
                    text(o, "studentID"), group, o.get("year").getAsInt()); putUnique(students, s.getId(), s); group.addStudent(s);
        }
        for (var value : data.getAsJsonArray("courses")) {
            JsonObject o = value.getAsJsonObject(); Course c = new Course(text(o, "id"), text(o, "name"), text(o, "code"),
                    o.get("credits").getAsInt(), require(teachers, text(o, "teacherId"))); putUnique(courses, c.getId(), c);
        }
        for (var value : data.getAsJsonArray("grades")) {
            JsonObject o = value.getAsJsonObject(); Student student = require(students, text(o, "studentId")); Course course = require(courses, text(o, "courseId"));
            if (grades.values().stream().anyMatch(g -> g.getStudent() == student && g.getCourse() == course)) {
                throw new IllegalArgumentException("Қайталанған пән бағасы");
            }
            Grade g = new Grade(text(o, "id"), student, course, o.get("score").getAsDouble(), LocalDate.parse(text(o, "date"))); putUnique(grades, g.getId(), g);
        }
    }

    private void seed() throws GradeException {
        Group first = new Group("g1", "ИС-24-09К"), second = new Group("g2", "ПИ-24-02К");
        groups.put("g1", first); groups.put("g2", second);
        Teacher t1 = new Teacher("t1", "Айгүл Серікқызы", 36, "aigul@example.test", "T001", "Ақпараттық жүйелер", "Аға оқытушы");
        Teacher t2 = new Teacher("t2", "Данияр Мұратов", 42, "daniyar@example.test", "T002", "Компьютерлік ғылымдар", "Доцент");
        Teacher t3 = new Teacher("t3", "Гүлназ Асанова", 33, "gulnaz@example.test", "T003", "Шетел тілдері", "Оқытушы");
        for (Teacher t : List.of(t1, t2, t3)) teachers.put(t.getId(), t);
        Course[] demoCourses = {new Course("c1", "Объектіге бағытталған бағдарламалау", "OOP201", 5, t1),
                new Course("c2", "Деректер қоры", "DB202", 5, t2), new Course("c3", "Веб-технологиялар", "WEB203", 5, t1),
                new Course("c4", "Алгоритмдер және деректер құрылымы", "ADS204", 4, t2),
                new Course("c5", "Ақпараттық қауіпсіздік", "SEC205", 4, t2), new Course("c6", "Ағылшын тілі", "ENG206", 3, t3)};
        for (Course c : demoCourses) courses.put(c.getId(), c);
        String[] names = {"Нұрсұлтан Қадірімбетов", "Аружан Сейітова", "Әли Нұрланов", "Айым Төлеген", "Данияр Ермек", "Мадина Омарова"};
        double[][] scores = {{92, 86, 94, 78}, {96, 93, 91, 95}, {84, 79, 88, 82}, {91, 90, 87, 93}, {73, 81, 76, 85}, {89, 95, 92, 87}};
        for (int i = 0; i < names.length; i++) {
            Group group = i < 4 ? first : second;
            Student s = new Student("s" + (i + 1), names[i], 19 + i % 3, "student" + (i + 1) + "@example.test", "S00" + (i + 1), group, 2024);
            students.put(s.getId(), s); group.addStudent(s);
            for (int j = 0; j < 4; j++) {
                Grade g = new Grade("r" + i + "-" + j, s, demoCourses[j], scores[i][j], LocalDate.now().minusDays(4 - j)); grades.put(g.getId(), g);
            }
        }
    }

    private static String id() { return UUID.randomUUID().toString(); }
    private static String text(JsonObject o, String key) { return o.get(key).getAsString(); }
    private static int integer(Map<String, String> input, String key) { return Integer.parseInt(input.getOrDefault(key, "")); }
    private static <T> T require(Map<String, T> map, String id) {
        T result = map.get(id); if (result == null) throw new IllegalArgumentException("Жазба табылмады"); return result;
    }
    private static <T> void putUnique(Map<String, T> map, String id, T value) {
        if (map.putIfAbsent(id, value) != null) throw new IllegalArgumentException("Қайталанған ID");
    }
    private static Map<String, Object> row(Object... fields) {
        Map<String, Object> row = new LinkedHashMap<>();
        for (int i = 0; i < fields.length; i += 2) row.put((String) fields[i], fields[i + 1]);
        return row;
    }
}
