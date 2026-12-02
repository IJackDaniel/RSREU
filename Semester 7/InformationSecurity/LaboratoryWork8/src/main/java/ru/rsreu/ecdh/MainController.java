package ru.rsreu.ecdh;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

import java.math.BigInteger;

/** Только работа с элементами интерфейса; формулы находятся в EllipticCurve. */
public class MainController {
    @FXML private TextField aField;
    @FXML private TextField bField;
    @FXML private TextField pField;
    @FXML private TextField xField;
    @FXML private TextField yField;
    @FXML private TextField aliceSecretField;
    @FXML private TextField bobSecretField;

    @FXML private Label curveStatusLabel;
    @FXML private Label alicePublicLabel;
    @FXML private Label bobPublicLabel;
    @FXML private Label aliceSharedLabel;
    @FXML private Label bobSharedLabel;
    @FXML private Label matchLabel;
    @FXML private Label errorLabel;
    @FXML private ComboBox<String> operationBox;
    @FXML private TextArea stepsArea;
    @FXML private Button calculateButton;

    private DiffieHellmanService.ExchangeResult lastResult;

    @FXML
    private void initialize() {
        operationBox.getItems().addAll(
                "1. Открытый ключ Алисы",
                "2. Открытый ключ Боба",
                "3. Секрет Алисы",
                "4. Секрет Боба"
        );
        operationBox.getSelectionModel().selectedIndexProperty().addListener(
                (observable, oldValue, newValue) -> showSelectedSteps());
        calculate();
    }

    @FXML
    private void calculate() {
        try {
            BigInteger a = readNumber(aField, "a");
            BigInteger b = readNumber(bField, "b");
            BigInteger p = readNumber(pField, "p");
            ECPoint basePoint = new ECPoint(
                    readNumber(xField, "G.x"), readNumber(yField, "G.y"));
            BigInteger aliceSecret = readNumber(aliceSecretField, "k₁");
            BigInteger bobSecret = readNumber(bobSecretField, "k₂");

            EllipticCurve curve = new EllipticCurve(a, b, p);
            if (!curve.isOnCurve(basePoint)) {
                throw new IllegalArgumentException("Точка G не принадлежит заданной кривой.");
            }
            DiffieHellmanService service = new DiffieHellmanService();
            lastResult = service.exchange(curve, basePoint, aliceSecret, bobSecret);

            curveStatusLabel.setText("Кривая корректна; (4a^3 + 27b^2) mod p = "
                    + curve.getDiscriminant() + "; G принадлежит кривой");
            alicePublicLabel.setText("A = k1G = " + lastResult.alicePublic());
            bobPublicLabel.setText("B = k2G = " + lastResult.bobPublic());
            aliceSharedLabel.setText("K1 = k1B = " + lastResult.aliceShared());
            bobSharedLabel.setText("K2 = k2A = " + lastResult.bobShared());
            matchLabel.setText("Общие секреты совпадают: " + lastResult.aliceShared());
            errorLabel.setText("");
            operationBox.getSelectionModel().selectFirst();
            showSelectedSteps();
        } catch (IllegalArgumentException | IllegalStateException exception) {
            lastResult = null;
            curveStatusLabel.setText("-");
            alicePublicLabel.setText("-");
            bobPublicLabel.setText("-");
            aliceSharedLabel.setText("-");
            bobSharedLabel.setText("-");
            matchLabel.setText("-");
            stepsArea.clear();
            errorLabel.setText("Ошибка: " + exception.getMessage());
        }
    }

    @FXML
    private void showSelectedSteps() {
        if (lastResult == null) return;
        switch (operationBox.getSelectionModel().getSelectedIndex()) {
            case 0 -> stepsArea.setText(lastResult.alicePublicSteps());
            case 1 -> stepsArea.setText(lastResult.bobPublicSteps());
            case 2 -> stepsArea.setText(lastResult.aliceSharedSteps());
            case 3 -> stepsArea.setText(lastResult.bobSharedSteps());
            default -> stepsArea.clear();
        }
        stepsArea.positionCaret(0);
    }

    private BigInteger readNumber(TextField field, String name) {
        try {
            return new BigInteger(field.getText().trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Поле '" + name + "' должно содержать целое число.");
        }
    }
}
