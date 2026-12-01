package ru.rsreu.vigenere.analysis;

import java.util.*;

import ru.rsreu.vigenere.crypto.Alphabet;
import ru.rsreu.vigenere.util.TextUtils;
import ru.rsreu.vigenere.model.RelativeShift;

public final class MutualCoincidenceAnalyzer {
    public double calculate(String first, String second, int backwardShift) {
        int[] a = TextUtils.frequencies(first), b = TextUtils.frequencies(second);
        return calculate(a, b, first.length(), second.length(), backwardShift);
    }

    private double calculate(int[] a, int[] b, int firstSize, int secondSize, int shift) {
        long numerator = 0;
        for (int i = 0; i < Alphabet.SIZE; i++) numerator += (long) a[i] * b[Math.floorMod(i + shift, Alphabet.SIZE)];
        return numerator / ((double) firstSize * secondSize);
    }

    public List<RelativeShift> analyze(List<String> groups) {
        List<RelativeShift> result = new ArrayList<>();
        for (int i = 0; i < groups.size(); i++) {
            List<Double> coefficients = new ArrayList<>();
            for (int shift = 0; shift < Alphabet.SIZE; shift++)
                coefficients.add(calculate(groups.getFirst(), groups.get(i), shift));
            int bestShift = i == 0 ? 0 : coefficients.indexOf(Collections.max(coefficients));
            result.add(new RelativeShift(i + 1, groups.get(i).length(), bestShift, List.copyOf(coefficients)));
        }
        return List.copyOf(result);
    }
}
