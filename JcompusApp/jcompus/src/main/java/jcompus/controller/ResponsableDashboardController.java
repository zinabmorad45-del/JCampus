package jcompus.controller;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import jcompus.exception.JcompusException;
import jcompus.model.Formation;
import jcompus.model.JustificatifAbsence;
import jcompus.model.ReclamationNote;
import jcompus.model.Salle;
import jcompus.model.Utilisateur;
import jcompus.service.AssiduiteService;
import jcompus.service.EvaluationService;
import jcompus.service.FormationService;
import jcompus.service.PlanningService;
import jcompus.ui.AlertHelper;
import jcompus.ui.ServiceLocator;
import jcompus.ui.SessionManager;

import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

/**
 * Contrôleur du tableau de bord Responsable (ResponsableDashboardView.fxml).
 */
public class ResponsableDashboardController implements Initializable {

    private static final DateTimeFormatter FORMAT_DATE_LONGUE =
            DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRENCH);

    // En-tête & KPI
    @FXML private Label lblGreeting;
    @FXML private Label lblDate;
    @FXML private Label lblKpiFormations;
    @FXML private Label lblKpiSalles;
    @FXML private Label lblKpiJustificatifs;
    @FXML private Label lblBadgeJustif;
    @FXML private Label lblKpiReclamations;
    @FXML private Label lblBadgeRecl;

    // Tableau : Justificatifs en attente
    @FXML private TableView<JustificatifAbsence> tblJustificatifs;
    @FXML private TableColumn<JustificatifAbsence, String> colJustifId;
    @FXML private TableColumn<JustificatifAbsence, String> colJustifAbsence;
    @FXML private TableColumn<JustificatifAbsence, String> colJustifCommentaire;
    @FXML private TableColumn<JustificatifAbsence, String> colJustifStatut;

    // Tableau : Réclamations en attente
    @FXML private TableView<ReclamationNote> tblReclamations;
    @FXML private TableColumn<ReclamationNote, String> colRecId;
    @FXML private TableColumn<ReclamationNote, String> colRecNote;
    @FXML private TableColumn<ReclamationNote, String> colRecEtudiant;
    @FXML private TableColumn<ReclamationNote, String> colRecMotif;

    // Tableau : Formations
    @FXML private TableView<Formation> tblFormations;
    @FXML private TableColumn<Formation, String> colFormCode;
    @FXML private TableColumn<Formation, String> colFormIntitule;
    @FXML private TableColumn<Formation, String> colFormDiplome;

    private final FormationService formationService = ServiceLocator.getFormationService();
    private final PlanningService planningService = ServiceLocator.getPlanningService();
    private final AssiduiteService assiduiteService = ServiceLocator.getAssiduiteService();
    private final EvaluationService evaluationService = ServiceLocator.getEvaluationService();

    private final ObservableList<JustificatifAbsence> justificatifsList = FXCollections.observableArrayList();
    private final ObservableList<ReclamationNote> reclamationsList = FXCollections.observableArrayList();
    private final ObservableList<Formation> formationsList = FXCollections.observableArrayList();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupTables();
        chargerDashboard();
    }

    private void setupTables() {
        colJustifId.setCellValueFactory(c -> txt(c.getValue().getId()));
        colJustifAbsence.setCellValueFactory(c -> txt(c.getValue().getAbsenceId()));
        colJustifCommentaire.setCellValueFactory(c -> txt(c.getValue().getCommentaire()));
        colJustifStatut.setCellValueFactory(c -> txt(c.getValue().getStatut()));
        tblJustificatifs.setItems(justificatifsList);

        colRecId.setCellValueFactory(c -> txt(c.getValue().getId()));
        colRecNote.setCellValueFactory(c -> txt(c.getValue().getNoteId()));
        colRecEtudiant.setCellValueFactory(c -> txt(c.getValue().getEtudiantId()));
        colRecMotif.setCellValueFactory(c -> txt(c.getValue().getMotif()));
        tblReclamations.setItems(reclamationsList);

        colFormCode.setCellValueFactory(c -> txt(c.getValue().getCode()));
        colFormIntitule.setCellValueFactory(c -> txt(c.getValue().getIntitule()));
        colFormDiplome.setCellValueFactory(c -> txt(c.getValue().getDiplome()));
        tblFormations.setItems(formationsList);
    }

    @FXML
    private void handleActualiser() {
        chargerDashboard();
    }

    @FXML
    private void handleInfoAssiduite() {
        if (MainLayoutController.getInstance() != null) {
            MainLayoutController.getInstance().handleNavAssiduite();
        }
    }

    @FXML
    private void handleInfoEvaluations() {
        if (MainLayoutController.getInstance() != null) {
            MainLayoutController.getInstance().handleNavEvaluations();
        }
    }

    @FXML
    private void handleInfoFormations() {
        if (MainLayoutController.getInstance() != null) {
            MainLayoutController.getInstance().handleNavFormations();
        }
    }

    private void chargerDashboard() {
        Utilisateur user = SessionManager.getInstance().getUtilisateurConnecte();
        if (user != null) {
            String prenomNom = ((user.getPrenom() == null ? "" : user.getPrenom()) + " "
                    + (user.getNom() == null ? "" : user.getNom())).trim();
            lblGreeting.setText("Bonjour, " + (prenomNom.isEmpty() ? "Responsable" : prenomNom));
        }

        String dateStr = LocalDate.now().format(FORMAT_DATE_LONGUE);
        lblDate.setText(dateStr.substring(0, 1).toUpperCase() + dateStr.substring(1));

        try {
            // 1. Formations actives
            List<Formation> formations = formationService.listerFormations();
            formationsList.setAll(formations);
            lblKpiFormations.setText(String.valueOf(formations.size()));

            // 2. Salles enregistrées
            List<Salle> salles = planningService.listerSalles();
            lblKpiSalles.setText(String.valueOf(salles.size()));

            // 3. Justificatifs en attente
            List<JustificatifAbsence> justificatifs = assiduiteService.getJustificatifsEnAttente();
            justificatifsList.setAll(justificatifs);
            lblKpiJustificatifs.setText(String.valueOf(justificatifs.size()));
            if (justificatifs.isEmpty()) {
                lblBadgeJustif.setText("À jour");
                lblBadgeJustif.setStyle("-fx-text-fill: #16A34A; -fx-background-color: #DCFCE7;");
            } else {
                lblBadgeJustif.setText("À traiter");
                lblBadgeJustif.setStyle("-fx-text-fill: #D97706; -fx-background-color: #FEF3C7;");
            }

            // 4. Réclamations en attente
            List<ReclamationNote> reclamations = evaluationService.getReclamationsEnAttente();
            reclamationsList.setAll(reclamations);
            lblKpiReclamations.setText(String.valueOf(reclamations.size()));
            if (reclamations.isEmpty()) {
                lblBadgeRecl.setText("Aucune");
                lblBadgeRecl.setStyle("-fx-text-fill: #16A34A; -fx-background-color: #DCFCE7;");
            } else {
                lblBadgeRecl.setText("Prioritaire");
                lblBadgeRecl.setStyle("-fx-text-fill: #DC2626; -fx-background-color: #FEE2E2;");
            }

        } catch (JcompusException e) {
            AlertHelper.showError("Erreur de chargement", e.getMessage());
        }
    }

    private static SimpleStringProperty txt(Object valeur) {
        return new SimpleStringProperty(valeur == null ? "" : valeur.toString());
    }
}