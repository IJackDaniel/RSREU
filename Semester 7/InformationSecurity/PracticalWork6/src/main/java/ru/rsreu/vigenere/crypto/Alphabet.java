package ru.rsreu.vigenere.crypto;

public final class Alphabet {
    public static final String SYMBOLS = "абвгдежзийклмнопрстуфхцчшщъыьэюя_";
    public static final int SIZE = SYMBOLS.length();

    private Alphabet() {
    }

    public static int index(char symbol) {
        int index = SYMBOLS.indexOf(symbol);
        if (index < 0) throw new IllegalArgumentException("Недопустимый символ: " + symbol);
        return index;
    }

    public static char symbol(int index) {
        return SYMBOLS.charAt(Math.floorMod(index, SIZE));
    }

    public static String normalizeCiphertext(String text) {
        String normalized = text.toLowerCase(java.util.Locale.ROOT).replaceAll("\\s+", "");
        normalized.chars().forEach(c -> index((char) c));
        return normalized;
    }

    public static String normalizePlaintext(String text) {
        String normalized = text.toLowerCase(java.util.Locale.ROOT).replace('ё', 'е').replace(' ', '_');
        normalized.chars().forEach(c -> index((char) c));
        return normalized;
    }
}
