package ru.rsreu.vigenere.analysis;

import java.util.*;

import ru.rsreu.vigenere.model.KasiskiResult;
import ru.rsreu.vigenere.util.MathUtils;

public final class KasiskiAnalyzer {
    public KasiskiResult analyze(String text, int maxPeriod) {
        List<KasiskiResult.Repeat> repeats = new ArrayList<>();
        int[] votes = new int[maxPeriod + 1];
        int gcd = 0;

        for (int length = 3; length <= 5; length++) {
            Map<String, Integer> lastPositions = new LinkedHashMap<>();
            for (int i = 0; i + length <= text.length(); i++) {
                String fragment = text.substring(i, i + length);
                Integer previous = lastPositions.put(fragment, i);
                if (previous == null) continue;
                int distance = i - previous;
                gcd = MathUtils.gcd(gcd, distance);
                List<String> divisors = new ArrayList<>();
                for (int d = 2; d <= maxPeriod; d++)
                    if (distance % d == 0) {
                        votes[d]++;
                        divisors.add(Integer.toString(d));
                    }
                repeats.add(new KasiskiResult.Repeat(fragment, previous + 1, i + 1, distance, String.join(", ", divisors)));
            }
        }
        return new KasiskiResult(List.copyOf(repeats), gcd, votes);
    }
}
