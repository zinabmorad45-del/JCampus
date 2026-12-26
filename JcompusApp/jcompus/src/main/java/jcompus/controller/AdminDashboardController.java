package jcompus.controller;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import jcompus.model.Role;
import jcompus.model.Utilisateur;
import jcompus.model.enums.RoleType;
import jcompus.service.UtilisateurService;
import jcompus.ui.AlertHelper;
import jcompus.ui.ServiceLocator;
import jcompus.ui.ViewManager;

import java.net.URL;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;

/**
 * Tableau de bord d'accueil de l'administrateur.
 */
public class AdminDashboardController implements Initializable {

    @FXML private Label lblTotalUsers;
    @FXML private Label lblActifs;
    @FXML private Label lblDesactives;
    @FXML private Label lblTotalRoles;

    @FXML private Label lblCountEtudiant;
    @FXML private Label lblCountEnseignant;
    @FXML private Label lblCountResponsable;
    @FXML private Label lblCountAdmin;

    @FXML private ProgressBar pbEtudiant;
    @FXML private ProgressBar pbEnseignant;
    @FXML private ProgressBar pbResponsable;
    @FXML private ProgressBar pbAdmin;

    private final UtilisateurService utilisateurService = ServiceLocator.getUtilisateurService();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        chargerStatistiques();
    }

    private void chargerStatistiques() {
        try {
            int total = 0;
            int actifs = 0;
            int desactives = 0;
            Map<RoleType, Integer> parRole = new EnumMap<>(RoleType.class);

            for (RoleType type : RoleType.values()) {
                List<Utilisateur> liste = utilisateurService.listerParRole(type);
                int count = liste.size();
                parRole.put(type, count);
                total += count;
                for (Utilisateur u : liste) {
                    if (u.isActif()) actifs++;
                    else desactives++;
                }
            }

            List<Role> roles = utilisateurService.listerRoles();

            lblTotalUsers.setText(String.valueOf(total));
            lblActifs.setText(String.valueOf(actifs));
            lblDesactives.setText(String.valueOf(desactives));
            lblTotalRoles.setText(String.valueOf(roles.size()));

            majBarre(lblCountEtudiant, pbEtudiant, parRole.getOrDefault(RoleType.ETUDIANT, 0), total);
            majBarre(lblCountEnseignant, pbEnseignant, parRole.getOrDefault(RoleType.ENSEIGNANT, 0), total);
            majBarre(lblCountResponsable, pbResponsable, parRole.getOrDefault(RoleType.RESPONSABLE, 0), total);
            majBarre(lblCountAdmin, pbAdmin, parRole.getOrDefault(RoleType.ADMIN, 0), total);
        } catch (Exception e) {
            AlertHelper.showError("Tableau de bord",
                    "Impossible de charger les statistiques : " + e.getMessage());
        }
    }

    private void majBarre(Label label, ProgressBar bar, int count, int total) {
        double ratio = total > 0 ? (double) count / total : 0.0;
        int pct = (int) Math.round(ratio * 100);
        label.setText(count + " (" + pct + "%)");
        bar.setProgress(ratio);
    }

    @FXML
    private void handleActualiser() {
        chargerStatistiques();
    }

    @FXML
    private void handleOuvrirComptes() {
        try {
            ViewManager.loadView("/fxml/ComptesView.fxml");
        } catch (Exception e) {
            AlertHelper.showError("Navigation",
                    "Impossible d'ouvrir Comptes & Droits : " + e.getMessage());
        }
    }
}