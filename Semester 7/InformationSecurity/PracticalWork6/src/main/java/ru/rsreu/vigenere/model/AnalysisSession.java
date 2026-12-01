package ru.rsreu.vigenere.model;

import java.util.*;

public final class AnalysisSession {
    private String ciphertext = "";
    private KeyLengthResult lengthResult;
    private int period;
    private List<RelativeShift> shifts = List.of();

    public String ciphertext() {
        return ciphertext;
    }

    public KeyLengthResult lengthResult() {
        return lengthResult;
    }

    public int period() {
        return period;
    }

    public List<RelativeShift> shifts() {
        return shifts;
    }

    public void setCiphertext(String text) {
        ciphertext = text;
        lengthResult = null;
        period = 0;
        shifts = List.of();
    }

    public void setLengthResult(KeyLengthResult result) {
        lengthResult = result;
        setPeriod(result.suggestedPeriod());
    }

    public void setPeriod(int value) {
        if (value < 1 || value > ciphertext.length() / 2) throw new IllegalArgumentException("Некорректный период");
        period = value;
        shifts = List.of();
    }

    public void setShifts(List<RelativeShift> value) {
        shifts = List.copyOf(value);
    }
}
