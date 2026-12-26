package jcompus;

import javafx.application.Application;
import javafx.stage.Stage;
import jcompus.ui.ViewManager;

public class JcompusApp extends Application {

    @Override
    public void start(Stage primaryStage) {
        // Adapte cette ligne si ta méthode d'init dans ViewManager a un autre nom
        ViewManager.setPrimaryStage(primaryStage);

        // Ouvre automatiquement l'application sur la page de connexion
        ViewManager.switchScene("/fxml/LoginView.fxml", "JCOMPUS — Connexion");
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}