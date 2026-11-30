package ru.rsreu.vigenere.util;
import java.util.*;
import ru.rsreu.vigenere.crypto.Alphabet;
public final class TextUtils {
    private TextUtils() {}
    public static List<String> splitIntoGroups(String text, int period) {
        if (period < 1 || period > text.length()) throw new IllegalArgumentException("Некорректная длина ключа");
        StringBuilder[] groups = new StringBuilder[period];
        Arrays.setAll(groups, i -> new StringBuilder());
        for (int i = 0; i < text.length(); i++) groups[i % period].append(text.charAt(i));
        return Arrays.stream(groups).map(StringBuilder::toString).toList();
    }
    public static int[] frequencies(String text) {
        int[] counts = new int[Alphabet.SIZE];
        for (char c : text.toCharArray()) counts[Alphabet.index(c)]++;
        return counts;
    }
}
