package jcompus.controller;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.shape.SVGPath;
import jcompus.model.Utilisateur;
import jcompus.service.AuthService;
import jcompus.ui.AlertHelper;
import jcompus.ui.ServiceLocator;
import jcompus.ui.SessionManager;
import jcompus.ui.ViewManager;

import java.net.URL;
import java.util.ResourceBundle;
import java.util.prefs.Preferences;

/**
 * Contrôleur de la page de connexion (LoginView.fxml).
 */
public class LoginController implements Initializable {

    private static final String PREF_KEY_EMAIL = "jcompus_saved_email";
    private static final String ICON_EYE_OPEN =
            "M12 4.5C7 4.5 2.73 7.61 1 12c1.73 4.39 6 7.5 11 7.5s9.27-3.11 11-7.5c-1.73-4.39-6-7.5-11-7.5zM12 17c-2.76 0-5-2.24-5-5s2.24-5 5-5 5 2.24 5 5-2.24 5-5 5zm0-8c-1.66 0-3 1.34-3 3s1.34 3 3 3 3-1.34 3-3-1.34-3-3-3z";
    private static final String ICON_EYE_OFF =
            "M12 7c2.76 0 5 2.24 5 5 0 .65-.13 1.26-.36 1.83l2.92 2.92c1.51-1.26 2.7-2.89 3.43-4.75-1.73-4.39-6-7.5-11-7.5-1.4 0-2.74.25-3.98.7l2.16 2.16C10.74 7.13 11.35 7 12 7zM2 4.27l2.28 2.28.46.46A11.804 11.804 0 0 0 1 12c1.73 4.39 6 7.5 11 7.5 1.55 0 3.03-.3 4.38-.84l.42.42L19.73 22 21 20.73 3.27 3 2 4.27zM7.53 9.8l1.55 1.55c-.05.21-.08.43-.08.65 0 1.66 1.34 3 3 3 .22 0 .44-.03.65-.08l1.55 1.55c-.67.33-1.41.53-2.2.53-2.76 0-5-2.24-5-5 0-.79.2-1.53.53-2.2z";

    @FXML private TextField txtEmail;
    @FXML private PasswordField txtPassword;
    @FXML private TextField txtPasswordVisible;
    @FXML private Button btnTogglePassword;
    @FXML private SVGPath iconEye;
    @FXML private CheckBox chkRemember;
    @FXML private Button btnLogin;
    @FXML private Label lblMessage;

    private final Preferences prefs = Preferences.userNodeForPackage(LoginController.class);
    private boolean passwordVisible = false;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Synchroniser les deux champs mot de passe
        txtPasswordVisible.textProperty().bindBidirectional(txtPassword.textProperty());

        // Charger l'email mémorisé s'il existe
        String savedEmail = prefs.get(PREF_KEY_EMAIL, "");
        if (!savedEmail.isEmpty()) {
            txtEmail.setText(savedEmail);
            chkRemember.setSelected(true);
        }
    }

    @FXML
    private void handleTogglePassword() {
        passwordVisible = !passwordVisible;
        txtPasswordVisible.setVisible(passwordVisible);
        txtPasswordVisible.setManaged(passwordVisible);
        txtPassword.setVisible(!passwordVisible);
        txtPassword.setManaged(!passwordVisible);

        if (iconEye != null) {
            iconEye.setContent(passwordVisible ? ICON_EYE_OFF : ICON_EYE_OPEN);
        }

        if (passwordVisible) {
            txtPasswordVisible.requestFocus();
            txtPasswordVisible.positionCaret(txtPasswordVisible.getText().length());
        } else {
            txtPassword.requestFocus();
            txtPassword.positionCaret(txtPassword.getText().length());
        }
    }

    @FXML
    private void handleMotDePasseOublie() {
        AlertHelper.showSuccess(
                "Mot de passe oublié",
                "Pour réinitialiser votre mot de passe, veuillez contacter l'administrateur système à l'adresse equipejcompus@jcompus.ma avec votre adresse institutionnelle."
        );
    }

    @FXML
    private void handleContactSupport() {
        AlertHelper.showSuccess(
                "Support informatique JCOMPUS",
                "Email : equipejcompus@jcompus.ma\nTéléphone : 0522000000\n\nUniversité Hassan Premier • FST Settat"
        );
    }

    @FXML
    private void handleLogin() {
        lblMessage.setText("");

        String email = txtEmail.getText() == null ? "" : txtEmail.getText().trim();
        String password = txtPassword.getText() == null ? "" : txtPassword.getText();

        if (email.isEmpty() || password.isEmpty()) {
            lblMessage.setText("Veuillez saisir votre email et votre mot de passe.");
            return;
        }

        AuthService authService = ServiceLocator.getAuthService();
        if (authService == null) {
            lblMessage.setText("AuthService n'est pas encore configuré dans ServiceLocator.");
            return;
        }

        try {
            Utilisateur user = authService.authentifier(email, password);
            if (user == null) {
                lblMessage.setText("Identifiants incorrects.");
                return;
            }

            // Sauvegarder ou effacer l'email selon "Se souvenir de moi"
            if (chkRemember != null && chkRemember.isSelected()) {
                prefs.put(PREF_KEY_EMAIL, email);
            } else {
                prefs.remove(PREF_KEY_EMAIL);
            }

            SessionManager.getInstance().setUtilisateurConnecte(user);
            ViewManager.switchScene("/fxml/MainLayout.fxml", "JCOMPUS");
        } catch (Exception e) {
            lblMessage.setText(e.getMessage() != null ? e.getMessage() : "Erreur lors de la connexion.");
        }
    }
}