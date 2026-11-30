package ru.rsreu.vigenere.model;
public record AutocorrelationPoint(int shift, int matches, int comparedPairs, double coefficient) {}
