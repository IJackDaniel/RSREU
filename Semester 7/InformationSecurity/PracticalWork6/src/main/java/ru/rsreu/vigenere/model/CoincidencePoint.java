package ru.rsreu.vigenere.model;
import java.util.List;
public record CoincidencePoint(int period, List<Double> groupIndices, double average) {}
