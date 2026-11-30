package ru.rsreu.vigenere.controller;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.input.*;
import javafx.stage.FileChooser;
import java.nio.file.Files;
import ru.rsreu.vigenere.model.*;
import ru.rsreu.vigenere.analysis.VigenereAnalyzer;
import ru.rsreu.vigenere.crypto.VigenereCipher;
import static ru.rsreu.vigenere.controller.ViewSupport.*;
public final class DecryptionController {
    @FXML private VBox root;
    private final TableView<KeyCandidate> candidates=table(null);
    private final TextField key=new TextField();
    private final TextArea output=area(false);
    private AnalysisSession session;
    private VigenereAnalyzer analyzer;
    void connect(AnalysisSession session,VigenereAnalyzer analyzer) {
        this.session=session;this.analyzer=analyzer;
        column(candidates,"Ключ",KeyCandidate::key);column(candidates,"Оценка (выше — лучше)",r->decimal(r.score()));column(candidates,"Начало текста",r->r.plaintext().substring(0,Math.min(70,r.plaintext().length())).replace('_',' '));
        candidates.getSelectionModel().selectedItemProperty().addListener((o,a,b)->{if(b!=null){key.setText(b.key());output.setText(b.plaintext().replace('_',' '));}});
        root.getChildren().addAll(label("33 кандидата: перебор абсолютного сдвига первой группы. Ранжирование по среднему логарифму частот русского языка (не IC)."),button("Сформировать кандидатов",this::generate),candidates,row(label("Ключ:"),key,button("Дешифровать",()->output.setText(new VigenereCipher().decrypt(session.ciphertext(),key.getText()).replace('_',' ')))),label("Дешифрованный текст"),output,row(button("Копировать",()->{ClipboardContent c=new ClipboardContent();c.putString(output.getText());Clipboard.getSystemClipboard().setContent(c);}),button("Сохранить TXT",()->{var file=new FileChooser().showSaveDialog(root.getScene().getWindow());if(file!=null)try{Files.writeString(file.toPath(),output.getText());}catch(Exception e){throw new IllegalArgumentException(e.getMessage());}})));
        VBox.setVgrow(output,Priority.ALWAYS);
    }
    private void generate(){candidates.getItems().setAll(analyzer.generateCandidates(session.ciphertext(),session.shifts()));candidates.getSelectionModel().selectFirst();}
    void refresh(){candidates.getItems().clear();key.clear();output.clear();}
}
