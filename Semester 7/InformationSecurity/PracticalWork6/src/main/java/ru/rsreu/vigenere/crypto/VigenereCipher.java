package ru.rsreu.vigenere.crypto;
public final class VigenereCipher {
    public String encrypt(String plaintext, String key) { return transform(Alphabet.normalizePlaintext(plaintext), key, 1); }
    public String decrypt(String ciphertext, String key) { return transform(Alphabet.normalizeCiphertext(ciphertext), key, -1); }
    private String transform(String text, String key, int direction) {
        key = Alphabet.normalizePlaintext(key);
        if (key.isEmpty()) throw new IllegalArgumentException("Ключ не может быть пустым");
        StringBuilder result = new StringBuilder(text.length());
        for (int position = 0; position < text.length(); position++) {
            int shift = Alphabet.index(key.charAt(position % key.length()));
            result.append(Alphabet.symbol(Alphabet.index(text.charAt(position)) + direction * shift));
        }
        return result.toString();
    }
}
