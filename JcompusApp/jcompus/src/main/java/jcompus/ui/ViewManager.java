package jcompus.ui;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import java.io.IOException;

public class ViewManager {

    private static Stage primaryStage;
    private static StackPane mainContentArea;

    public static void setPrimaryStage(Stage stage) {
        primaryStage = stage;
    }

    public static void setMainContentArea(StackPane contentArea) {
        mainContentArea = contentArea;
    }

    /** Change toute la fenêtre (ex: LoginView -> MainLayout) */
    public static void switchScene(String fxmlPath, String title) {
        try {
            FXMLLoader loader = new FXMLLoader(ViewManager.class.getResource(fxmlPath));
            Parent root = loader.load();
            primaryStage.setTitle(title);
            primaryStage.setScene(new Scene(root));
            primaryStage.centerOnScreen();
            primaryStage.show();
        } catch (IOException e) {
            AlertHelper.showError("Erreur de navigation", "Impossible de charger la vue : " + fxmlPath);
            e.printStackTrace();
        }
    }

    /** Change uniquement la zone centrale (équivalent de <router-outlet> Angular) */
    public static void loadView(String fxmlPath) {
        if (mainContentArea == null) {
            AlertHelper.showError("Erreur UI", "La zone de contenu principale n'est pas initialisée.");
            return;
        }
        try {
            FXMLLoader loader = new FXMLLoader(ViewManager.class.getResource(fxmlPath));
            Parent view = loader.load();
            mainContentArea.getChildren().setAll(view);
        } catch (IOException e) {
            AlertHelper.showError("Erreur de chargement", "Impossible d'afficher : " + fxmlPath);
            e.printStackTrace();
        }
    }
}