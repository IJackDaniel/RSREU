package ru.rsreu.vigenere.model;
import java.util.List;
public record KasiskiResult(List<Repeat> repeats, int gcd, int[] divisorVotes) {
    public record Repeat(String fragment, int firstPosition, int secondPosition, int distance, String divisors) {}
}
