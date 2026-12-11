package kz.platonus;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class CsvStorage implements Saveable {
    private final Path file;
    public CsvStorage(Path file) { this.file = file; }
    @Override public void save(Transcript transcript) throws IOException {
        StringBuilder csv = new StringBuilder("\ufeffСтудент,Топ,Пән,Код,Кредит,Баға,GPA баллы,Күні\r\n");
        for (Grade grade : transcript.getGrades()) {
            csv.append(cell(transcript.getStudent().getName())).append(',')
                    .append(cell(transcript.getStudent().getGroup().getName())).append(',')
                    .append(cell(grade.getCourse().getName())).append(',')
                    .append(cell(grade.getCourse().getCode())).append(',')
                    .append(grade.getCourse().getCredits()).append(',').append(grade.getScore()).append(',')
                    .append(GPACalculator.points(grade.getScore())).append(',').append(grade.getDate()).append("\r\n");
        }
        Files.createDirectories(file.toAbsolutePath().getParent());
        Files.writeString(file, csv, StandardCharsets.UTF_8);
    }
    private static String cell(String value) {
        if (!value.isEmpty() && "=+-@\t\r".indexOf(value.charAt(0)) >= 0) value = "'" + value;
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
