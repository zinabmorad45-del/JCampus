package jcompus.ui;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DialogPane;
import javafx.scene.paint.Color;
import javafx.stage.StageStyle;

import java.net.URL;
import java.util.Optional;

public class AlertHelper {

    public static void showSuccess(String titre, String message) {
        showAlert(Alert.AlertType.INFORMATION, titre, message, "alert-success");
    }

    public static void showError(String titre, String message) {
        showAlert(Alert.AlertType.ERROR, titre, message, "alert-error");
    }

    public static void showWarning(String titre, String message) {
        showAlert(Alert.AlertType.WARNING, titre, message, "alert-warning");
    }

    public static boolean showConfirmation(String titre, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(titre);
        alert.setHeaderText(titre);
        alert.setContentText(message);
        styliser(alert, "alert-info");
        Optional<ButtonType> result = alert.showAndWait();
        return result.isPresent() && result.get() == ButtonType.OK;
    }

    private static void showAlert(Alert.AlertType type, String titre, String message, String styleClass) {
        Alert alert = new Alert(type);
        alert.setTitle(titre);
        alert.setHeaderText(titre);
        alert.setContentText(message);
        styliser(alert, styleClass);
        alert.showAndWait();
    }

    private static void styliser(Alert alert, String styleClass) {
        alert.initStyle(StageStyle.TRANSPARENT);

        DialogPane pane = alert.getDialogPane();
        if (pane.getScene() != null) {
            pane.getScene().setFill(Color.TRANSPARENT);
        }

        // Remplace la vieille icône JavaFX par un badge SVG moderne (comme les KPI)
        String accent, bg, svg;
        switch (styleClass) {
            case "alert-success" -> {
                accent = "#13795B";
                bg = "#E8F7F2";
                svg = "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm-2 15l-5-5 1.41-1.41L10 14.17l7.59-7.59L19 8l-9 9z";
            }
            case "alert-error" -> {
                accent = "#A61C47";
                bg = "#FCEEF2";
                svg = "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm1 15h-2v-2h2v2zm0-4h-2V7h2v6z";
            }
            case "alert-warning" -> {
                accent = "#D97706";
                bg = "#FEF7DC";
                svg = "M1 21h22L12 2 1 21zm12-3h-2v-2h2v2zm0-4h-2v-4h2v4z";
            }
            default -> {
                accent = "#154D8C";
                bg = "#ECF3FA";
                svg = "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm1 15h-2v-6h2v6zm0-8h-2V7h2v2z";
            }
        }

        javafx.scene.shape.SVGPath path = new javafx.scene.shape.SVGPath();
        path.setContent(svg);
        path.setFill(Color.web(accent));
        path.setScaleX(0.95);
        path.setScaleY(0.95);

        javafx.scene.layout.StackPane iconBox = new javafx.scene.layout.StackPane(path);
        iconBox.setMinSize(38, 38);
        iconBox.setMaxSize(38, 38);
        iconBox.setStyle("-fx-background-color: " + bg + "; -fx-background-radius: 10;");
        pane.setGraphic(iconBox);

        URL css = AlertHelper.class.getResource("/css/styles.css");
        if (css == null) {
            css = AlertHelper.class.getResource("/jcompus/css/styles.css");
        }
        if (css != null) {
            pane.getStylesheets().add(css.toExternalForm());
        }
        pane.getStyleClass().add(styleClass);
    }
}