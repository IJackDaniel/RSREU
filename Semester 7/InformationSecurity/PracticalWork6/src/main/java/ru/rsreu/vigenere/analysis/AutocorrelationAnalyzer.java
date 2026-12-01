package ru.rsreu.vigenere.analysis;

import java.util.*;

import ru.rsreu.vigenere.model.AutocorrelationPoint;

public final class AutocorrelationAnalyzer {
    public List<AutocorrelationPoint> analyze(String text, int maxShift) {
        List<AutocorrelationPoint> result = new ArrayList<>();
        for (int shift = 1; shift <= maxShift && shift < text.length(); shift++) {
            int pairs = text.length() - shift, matches = 0;

            for (int i = 0; i < pairs; i++) if (text.charAt(i) == text.charAt(i + shift)) matches++;

            result.add(new AutocorrelationPoint(shift, matches, pairs, (double) matches / pairs));
        }
        return List.copyOf(result);
    }
}
