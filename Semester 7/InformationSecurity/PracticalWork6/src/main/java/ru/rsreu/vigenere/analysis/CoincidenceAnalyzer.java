package ru.rsreu.vigenere.analysis;

import java.util.*;

import ru.rsreu.vigenere.util.TextUtils;
import ru.rsreu.vigenere.model.CoincidencePoint;

public final class CoincidenceAnalyzer {
    public static final double REFERENCE_INDEX = 0.068;

    public double calculate(String group) {
        if (group.length() < 2) throw new IllegalArgumentException("Для IC нужны два символа");
        long numerator = 0;
        for (int count : TextUtils.frequencies(group)) numerator += (long) count * (count - 1);
        return numerator / ((double) group.length() * (group.length() - 1));
    }

    public List<CoincidencePoint> analyze(String text, int maxPeriod) {
        List<CoincidencePoint> result = new ArrayList<>();
        for (int period = 1; period <= maxPeriod; period++) {
            List<Double> indices = TextUtils.splitIntoGroups(text, period).stream().map(this::calculate).toList();
            result.add(new CoincidencePoint(period, indices, indices.stream().mapToDouble(Double::doubleValue).average().orElseThrow()));
        }
        return List.copyOf(result);
    }
}
