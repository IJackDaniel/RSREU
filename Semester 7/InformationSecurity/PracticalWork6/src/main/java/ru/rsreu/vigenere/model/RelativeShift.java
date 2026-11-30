package ru.rsreu.vigenere.model;
import java.util.List;
public record RelativeShift(int groupNumber, int groupSize, int shift, List<Double> coefficients) {
    public double coefficient() { return coefficients.get(shift); }
    public RelativeShift withShift(int newShift) { return new RelativeShift(groupNumber, groupSize, newShift, coefficients); }
}
