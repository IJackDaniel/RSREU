package ru.rsreu.vigenere.controller;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import ru.rsreu.vigenere.analysis.*;
import ru.rsreu.vigenere.model.AnalysisSession;

public final class MainController {
    @FXML
    private TabPane tabs;
    @FXML
    private CiphertextController ciphertextController;
    @FXML
    private KeyLengthController keyLengthController;
    @FXML
    private ShiftController shiftController;
    @FXML
    private DecryptionController decryptionController;
    private final AnalysisSession session = new AnalysisSession();
    private final VigenereAnalyzer analyzer = new VigenereAnalyzer(new RussianFrequencyScorer());

    @FXML
    private void initialize() {
        ciphertextController.connect(session, () -> tabs.getSelectionModel().select(1), this::refresh);
        keyLengthController.connect(session, analyzer, () -> tabs.getSelectionModel().select(2), this::refresh);
        shiftController.connect(session, analyzer, () -> tabs.getSelectionModel().select(3), this::refresh);
        decryptionController.connect(session, analyzer);
        refresh();
    }

    private void refresh() {
        keyLengthController.refresh();
        shiftController.refresh();
        decryptionController.refresh();
        tabs.getTabs().get(1).setDisable(session.ciphertext().length() < 2);
        tabs.getTabs().get(2).setDisable(session.period() == 0);
        tabs.getTabs().get(3).setDisable(session.shifts().isEmpty());
    }
}
