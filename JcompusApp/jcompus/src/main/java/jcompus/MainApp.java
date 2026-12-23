package jcompus;

import javafx.application.Application;
import javafx.stage.Stage;
import jcompus.ui.ViewManager;

public class MainApp extends Application {

    @Override
    public void start(Stage primaryStage) {
        // Adapte le nom si ViewManager utilise setPrimaryStage(primaryStage) ou setStage(primaryStage)
        ViewManager.setPrimaryStage(primaryStage);
        primaryStage.setMinWidth(1000);
        primaryStage.setMinHeight(650);
        ViewManager.switchScene("/fxml/LoginView.fxml", "JCOMPUS — Connexion");
    }

    public static void main(String[] args) {
        launch(args);
    }
}