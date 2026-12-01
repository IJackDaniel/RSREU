package ru.rsreu.vigenere.controller;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.chart.*;
import ru.rsreu.vigenere.model.*;
import ru.rsreu.vigenere.analysis.VigenereAnalyzer;

import static ru.rsreu.vigenere.controller.ViewSupport.*;

public final class KeyLengthController {
    @FXML
    private VBox root;
    private final Spinner<Integer> maximum = new Spinner<>(1, 100, 30);
    private final Spinner<Integer> period = new Spinner<>(1, 100, 1);
    private final Label summary = label("Выполните анализ");
    private final Label groupDetails = label("");
    private final TableView<KasiskiResult.Repeat> repeats = table(null);
    private final TableView<AutocorrelationPoint> autocorrelation = table(null);
    private final TableView<CoincidencePoint> coincidence = table(null);
    private final BarChart<String, Number> votesChart = chart("Казиски: количество расстояний, кратных делителю");
    private final BarChart<String, Number> acChart = chart("Автокорреляция R(t)");
    private final BarChart<String, Number> icChart = chart("Средний IC (эталон 0,068)");
    private AnalysisSession session;
    private Button nextButton;

    void connect(AnalysisSession session, VigenereAnalyzer analyzer, Runnable next, Runnable changed) {
        this.session = session;
        column(repeats, "Фрагмент", KasiskiResult.Repeat::fragment);
        column(repeats, "Позиция 1", r -> "" + r.firstPosition());
        column(repeats, "Позиция 2", r -> "" + r.secondPosition());
        column(repeats, "Расстояние", r -> "" + r.distance());
        column(repeats, "Делители", KasiskiResult.Repeat::divisors);
        column(autocorrelation, "Сдвиг", r -> "" + r.shift());
        column(autocorrelation, "Совпадения", r -> "" + r.matches());
        column(autocorrelation, "Пар", r -> "" + r.comparedPairs());
        column(autocorrelation, "R(t)", r -> decimal(r.coefficient()));
        column(coincidence, "Период", r -> "" + r.period());
        column(coincidence, "Средний IC", r -> decimal(r.average()));
        coincidence.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> {
            if (b != null) {
                groupDetails.setText("IC групп: " + b.groupIndices().stream().map(ViewSupport::decimal).toList());
                period.getValueFactory().setValue(b.period());
            }
        });
        nextButton = button("Применить длину и перейти к сдвигам", () -> {
            session.setPeriod(period.getValue());
            changed.run();
            next.run();
        });
        root.getChildren().addAll(row(label("Максимальный период:"), maximum, button("Выполнить анализ", () -> {
            int limit = Math.min(maximum.getValue(), session.ciphertext().length() / 2);
            session.setLengthResult(analyzer.analyzeKeyLength(session.ciphertext(), limit));
            changed.run();
        })), summary, label("Казиски: фрагменты длиной 3–5, соседние вхождения, позиции с 1."), repeats, votesChart, label("Автокорреляция: R(t) = совпадения / (N − t)"), autocorrelation, acChart, label("IC: выберите строку для просмотра всех индексов групп."), coincidence, groupDetails, icChart, row(label("Выбранная длина:"), period, nextButton));
    }

    void refresh() {
        var r = session.lengthResult();
        nextButton.setDisable(session.ciphertext().length() < 2);
        if (r == null) {
            summary.setText("Выполните анализ");
            repeats.getItems().clear();
            autocorrelation.getItems().clear();
            coincidence.getItems().clear();
            votesChart.getData().clear();
            acChart.getData().clear();
            icChart.getData().clear();
            groupDetails.setText("");
            period.getValueFactory().setValue(1);
            return;
        }
        summary.setText("НОД всех расстояний: " + r.kasiski().gcd() + "; предполагаемый период: " + r.suggestedPeriod() + " (эвристика IC: минимальный период в пределах 0,004 от максимума; проверьте Казиски и пики)");
        repeats.getItems().setAll(r.kasiski().repeats());
        autocorrelation.getItems().setAll(r.autocorrelation());
        coincidence.getSelectionModel().clearSelection();
        groupDetails.setText("");
        coincidence.getItems().setAll(r.coincidence());
        plot(votesChart, java.util.Arrays.stream(r.kasiski().divisorVotes()).skip(2).boxed().toList(), 2);
        plot(acChart, r.autocorrelation().stream().map(AutocorrelationPoint::coefficient).toList(), 1);
        plot(icChart, r.coincidence().stream().map(CoincidencePoint::average).toList(), 1);
        period.getValueFactory().setValue(session.period());
    }
}
