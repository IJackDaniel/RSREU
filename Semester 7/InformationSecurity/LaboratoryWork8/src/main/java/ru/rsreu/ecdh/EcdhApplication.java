package ru.rsreu.ecdh;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class EcdhApplication extends Application {
    @Override
    public void start(Stage stage) throws Exception {
        Parent root = FXMLLoader.load(EcdhApplication.class.getResource("main.fxml"));
        stage.setTitle("ЛР №8. Диффи - Хеллман на эллиптических кривых");
        stage.setScene(new Scene(root, 1050, 740));
        stage.setMinWidth(840);
        stage.setMinHeight(620);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
