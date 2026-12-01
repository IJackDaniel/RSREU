package ru.rsreu.vigenere.analysis;

import java.util.*;

import ru.rsreu.vigenere.crypto.*;
import ru.rsreu.vigenere.model.*;
import ru.rsreu.vigenere.util.TextUtils;

public final class VigenereAnalyzer {
    private final KasiskiAnalyzer kasiski = new KasiskiAnalyzer();
    private final AutocorrelationAnalyzer autocorrelation = new AutocorrelationAnalyzer();
    private final CoincidenceAnalyzer coincidence = new CoincidenceAnalyzer();
    private final MutualCoincidenceAnalyzer mutualCoincidence = new MutualCoincidenceAnalyzer();
    private final VigenereCipher cipher = new VigenereCipher();
    private final PlaintextScorer scorer;

    public VigenereAnalyzer(PlaintextScorer scorer) {
        this.scorer = Objects.requireNonNull(scorer);
    }

    public KeyLengthResult analyzeKeyLength(String text, int maxPeriod) {
        if (maxPeriod < 1 || maxPeriod > text.length() / 2)
            throw new IllegalArgumentException("Нужно минимум два символа в каждой группе");
        var k = kasiski.analyze(text, maxPeriod);
        var a = autocorrelation.analyze(text, maxPeriod);
        var c = coincidence.analyze(text, maxPeriod);
        // Минимальный период, IC которого близок к лучшему наблюдаемому уровню.
        double best = c.stream().mapToDouble(CoincidencePoint::average).max().orElseThrow();
        int suggested = c.stream().filter(p -> p.average() >= best - 0.004).findFirst().orElseThrow().period();
        return new KeyLengthResult(k, a, c, suggested);
    }

    public List<RelativeShift> recoverRelativeShifts(String text, int period) {
        return mutualCoincidence.analyze(TextUtils.splitIntoGroups(text, period));
    }

    public List<KeyCandidate> generateCandidates(String text, List<RelativeShift> shifts) {
        List<KeyCandidate> candidates = new ArrayList<>();
        for (int first = 0; first < Alphabet.SIZE; first++) {
            StringBuilder key = new StringBuilder();
            for (RelativeShift shift : shifts) key.append(Alphabet.symbol(first + shift.shift()));
            String plaintext = cipher.decrypt(text, key.toString());
            candidates.add(new KeyCandidate(key.toString(), scorer.score(plaintext), plaintext));
        }
        candidates.sort(Comparator.comparingDouble(KeyCandidate::score).reversed());
        return List.copyOf(candidates);
    }
}
