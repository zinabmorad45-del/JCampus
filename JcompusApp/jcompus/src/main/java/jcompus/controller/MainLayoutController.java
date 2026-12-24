package jcompus.controller;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import jcompus.model.Utilisateur;
import jcompus.model.enums.RoleType;
import jcompus.ui.AlertHelper;
import jcompus.ui.SessionManager;
import jcompus.ui.ViewManager;

import java.net.URL;
import java.util.ResourceBundle;

/**
 * Contrôleur principal du shell applicatif (Sidebar + TopBar + zone centrale).
 *
 * fx:id à prévoir dans MainLayout.fxml :
 * - Sidebar : btnNavAssiduite, btnNavPlanning, btnNavComptes, btnNavInscriptions,
 *             btnNavFormations, btnNavEvaluations, btnDeconnexion
 * - TopBar : lblPageTitle, lblUserNom, lblUserRole
 * - Zone centrale : contentArea (StackPane)
 *
 * onAction à prévoir :
 * - #handleNavAssiduite, #handleNavPlanning, #handleNavComptes,
 *   #handleNavInscriptions, #handleNavFormations, #handleNavEvaluations, #handleDeconnexion
 */
public class MainLayoutController implements Initializable {

    @FXML
    private Button btnNavAssiduite;
    @FXML
    private Button btnNavPlanning;
    @FXML
    private Button btnNavComptes;
    @FXML
    private Button btnNavInscriptions;
    @FXML
    private Button btnNavFormations;
    @FXML
    private Button btnNavEvaluations;
    @FXML
    private Button btnDeconnexion;

    @FXML
    private Label lblPageTitle;
    @FXML
    private Label lblUserNom;
    @FXML
    private Label lblUserRole;
    @FXML
    private StackPane contentArea;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        ViewManager.setMainContentArea(contentArea);
        afficherInfosUtilisateur();
        appliquerPermissionsMenu();
    }

    private void afficherInfosUtilisateur() {
        SessionManager session = SessionManager.getInstance();
        Utilisateur user = session.getUtilisateurConnecte();
        RoleType role = session.getRole();

        if (user != null) {
            String nomComplet = (user.getPrenom() != null ? user.getPrenom() + " " : "")
                    + (user.getNom() != null ? user.getNom() : user.getEmail());
            lblUserNom.setText(nomComplet.trim());
        } else {
            lblUserNom.setText("Non connecté");
        }
        lblUserRole.setText(role != null ? role.name() : "INCONNU");
    }

    private void appliquerPermissionsMenu() {
        SessionManager session = SessionManager.getInstance();
        boolean isAdmin = session.isAdmin();
        boolean isResponsable = session.isResponsable();
        boolean isEnseignant = session.isEnseignant();
        boolean isEtudiant = session.isEtudiant();

        // Admin : uniquement gestion des comptes & droits (selon le diagramme de cas d'utilisation)
        setVisibleAndManaged(btnNavComptes, isAdmin);

        // Modules académiques : Étudiant, Enseignant, Responsable
        boolean accesAcademique = isEtudiant || isEnseignant || isResponsable;
        setVisibleAndManaged(btnNavAssiduite, accesAcademique);
        setVisibleAndManaged(btnNavPlanning, accesAcademique);
        setVisibleAndManaged(btnNavEvaluations, accesAcademique);

        // Inscriptions & Formations : Étudiant / Responsable
        setVisibleAndManaged(btnNavInscriptions, isEtudiant || isResponsable);
        setVisibleAndManaged(btnNavFormations, isResponsable);
    }

    private void setVisibleAndManaged(Button button, boolean visible) {
        button.setVisible(visible);
        button.setManaged(visible);
    }

    private void loadCenterView(String fxmlPath, String title) {
        try {
            ViewManager.loadView(fxmlPath);
            lblPageTitle.setText(title);
        } catch (Exception e) {
            AlertHelper.showError("Erreur de navigation", "Impossible de charger la vue : " + fxmlPath + "\n" + e.getMessage());
        }
    }

    // --- Vos modules ---

    @FXML
    private void handleNavAssiduite() {
        loadCenterView("/fxml/AssiduiteView.fxml", "Assiduité & Absences");
    }

    @FXML
    private void handleNavPlanning() {
        loadCenterView("/fxml/PlanningView.fxml", "Planning & Salles");
    }

    // --- Modules des coéquipières (à décommenter dès que leurs .fxml sont prêts) ---


    // --- Partie de Amal (membre 1) : Comptes & Inscriptions ---

    // Clic sur « Comptes & Droits » (visible seulement pour l'Admin) :
    // ouvre l'écran de gestion des comptes, des rôles et des permissions (ComptesController).
    @FXML
    private void handleNavComptes() {
        loadCenterView("/fxml/ComptesView.fxml", "Comptes & Droits");
    }

    // Clic sur « Inscriptions » (visible pour l'Étudiant et le Responsable) :
    // ouvre l'écran des inscriptions aux modules, des demandes de changement
    // et des inscriptions administratives (InscriptionsController).
    @FXML
    private void handleNavInscriptions() {
        loadCenterView("/fxml/InscriptionsView.fxml", "Inscriptions");
    }


    @FXML
    private void handleNavFormations() {
        // loadCenterView("/fxml/FormationsView.fxml", "Formations & Modules");
        AlertHelper.showWarning("Bientôt disponible", "La vue Formations & Modules sera branchée ici.");
    }

    @FXML
    private void handleNavEvaluations() {
        // loadCenterView("/fxml/EvaluationsView.fxml", "Évaluations & Notes");
        AlertHelper.showWarning("Bientôt disponible", "La vue Évaluations & Notes sera branchée ici.");
    }

    @FXML
    private void handleDeconnexion() {
        if (AlertHelper.showConfirmation("Déconnexion", "Voulez-vous vraiment vous déconnecter ?")) {
            SessionManager.getInstance().deconnecter();
            ViewManager.switchScene("/fxml/LoginView.fxml", "JCOMPUS — Connexion");
        }
    }
}