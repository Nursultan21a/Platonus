package kz.platonus;

import java.util.Locale;

/** Бастапқы жобаның оқу шкаласы сақталған: 90/80/70/60 → 4/3/2/1. */
public final class GPACalculator {
    private GPACalculator() { }
    public static double points(double score) {
        if (!Double.isFinite(score) || score < 0 || score > 100) throw new IllegalArgumentException("Қате баға");
        if (score >= 90) return 4;
        if (score >= 80) return 3;
        if (score >= 70) return 2;
        if (score >= 60) return 1;
        return 0;
    }
    public static double calculateGPA(Transcript transcript) {
        double total = 0; int credits = 0;
        for (Grade grade : transcript.getGrades()) {
            int weight = grade.getCourse().getCredits();
            total += points(grade.getScore()) * weight;
            credits += weight;
        }
        return credits == 0 ? 0 : total / credits;
    }
    public static String getGPAString(double gpa) { return String.format(Locale.ROOT, "%.2f", gpa); }
}
