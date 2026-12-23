package jcompus.controller;
//amal hada drto bx ntester kolxiii ila kant na9ssa fih xi haja zidihaa ola bdllih li ban likk hitx hd controller endk.
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import jcompus.model.Utilisateur;
import jcompus.service.AuthService;
import jcompus.ui.ServiceLocator;
import jcompus.ui.SessionManager;
import jcompus.ui.ViewManager;

/**
 * Contrôleur de la page de connexion.
 *
 * fx:id à prévoir dans LoginView.fxml :
 * - txtEmail, txtPassword, btnLogin, lblMessage
 *
 * onAction à prévoir :
 * - #handleLogin
 */
public class LoginController {

    @FXML private TextField txtEmail;
    @FXML private PasswordField txtPassword;
    @FXML private Button btnLogin;
    @FXML private Label lblMessage;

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
            // Adapte le nom de la méthode si AuthService utilise connect()/login()/authentifier()
            Utilisateur user = authService.authentifier(email, password);
            if (user == null) {
                lblMessage.setText("Identifiants incorrects.");
                return;
            }
            SessionManager.getInstance().setUtilisateurConnecte(user);
            ViewManager.switchScene("/fxml/MainLayout.fxml", "JCOMPUS");
        } catch (Exception e) {
            lblMessage.setText(e.getMessage() != null ? e.getMessage() : "Erreur lors de la connexion.");
        }
    }
}