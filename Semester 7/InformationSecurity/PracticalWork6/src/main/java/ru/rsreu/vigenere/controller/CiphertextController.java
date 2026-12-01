package ru.rsreu.vigenere.controller;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;

import java.nio.file.Files;
import java.nio.charset.StandardCharsets;

import ru.rsreu.vigenere.crypto.Alphabet;
import ru.rsreu.vigenere.model.AnalysisSession;

import static ru.rsreu.vigenere.controller.ViewSupport.*;

public final class CiphertextController {
    @FXML
    private VBox root;
    private final TextArea input = area(true);
    private final Label status = label("");

    void connect(AnalysisSession session, Runnable next, Runnable changed) {
        Button variant = button("Вариант №2", () -> {
            try (var stream = getClass().getResourceAsStream("/variants/variant-02.txt")) {
                input.setText(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
            } catch (Exception e) {
                throw new IllegalStateException("Не удалось загрузить вариант", e);
            }
        });
        Button load = button("Загрузить TXT", () -> {
            var file = new FileChooser().showOpenDialog(root.getScene().getWindow());
            if (file != null) try {
                input.setText(Files.readString(file.toPath()));
            } catch (Exception e) {
                throw new IllegalArgumentException(e.getMessage());
            }
        });
        Button go = button("Далее: длина ключа", next);
        input.textProperty().addListener((o, old, value) -> {
            try {
                String normalized = Alphabet.normalizeCiphertext(value);
                session.setCiphertext(normalized);
                status.setText("Символов: " + normalized.length());
                go.setDisable(normalized.length() < 2);
            } catch (IllegalArgumentException ex) {
                session.setCiphertext("");
                status.setText(ex.getMessage());
                go.setDisable(true);
            }
            changed.run();
        });
        root.getChildren().addAll(label("Исходная криптограмма. Пробел кодируется символом _. Переносы строк и форматирующие пробелы игнорируются."), row(variant, load, button("Очистить", input::clear)), input, status, go);
        VBox.setVgrow(input, Priority.ALWAYS);
        go.setDisable(true);
        // Вариант загружается по кнопке, после подключения всех контроллеров.
    }
}
