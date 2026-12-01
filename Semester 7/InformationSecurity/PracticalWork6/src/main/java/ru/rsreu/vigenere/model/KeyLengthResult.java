package ru.rsreu.vigenere.model;

import java.util.List;

public record KeyLengthResult(KasiskiResult kasiski, List<AutocorrelationPoint> autocorrelation,
                              List<CoincidencePoint> coincidence, int suggestedPeriod) {
}
