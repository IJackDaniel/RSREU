package ru.rsreu.vigenere.analysis;
import ru.rsreu.vigenere.util.TextUtils;
public final class RussianFrequencyScorer implements PlaintextScorer {
    // Приближенные частоты русского языка с пробелами; нормируются перед оценкой.
    private static final double[] WEIGHTS = { .062,.014,.038,.013,.025,.072,.007,.013,.062,.010,.028,.035,.026,.053,.090,.023,.040,.045,.053,.021,.002,.009,.004,.012,.006,.003,.0004,.016,.014,.003,.005,.018,.175 };
    @Override public double score(String plaintext) {
        int[] counts = TextUtils.frequencies(plaintext);
        double total = java.util.Arrays.stream(WEIGHTS).sum(), score = 0;
        for (int i = 0; i < counts.length; i++) score += counts[i] * Math.log(WEIGHTS[i] / total);
        return score / plaintext.length();
    }
}
