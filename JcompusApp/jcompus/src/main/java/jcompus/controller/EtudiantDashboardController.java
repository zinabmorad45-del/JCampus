package jcompus.controller;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import jcompus.exception.JcompusException;
import jcompus.model.Absence;
import jcompus.model.Note;
import jcompus.model.Seance;
import jcompus.model.Utilisateur;
import jcompus.service.AssiduiteService;
import jcompus.service.EvaluationService;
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
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Contrôleur du tableau de bord Étudiant (EtudiantDashboardView.fxml).
 */
public class EtudiantDashboardController implements Initializable {

    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMAT_DATE_LONGUE =
            DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRENCH);

    // En-tête & KPI
    @FXML private Label lblGreeting;
    @FXML private Label lblDate;
    @FXML private Label lblKpiModules;
    @FXML private Label lblKpiCredits;
    @FXML private Label lblKpiMoyenne;
    @FXML private Label lblKpiMention;
    @FXML private Label lblKpiAbsences;
    @FXML private Label lblKpiEligibilite;
    @FXML private Label lblKpiNbNotes;

    // Tableau : Prochains cours
    @FXML private TableView<Seance> tblProchainsCours;
    @FXML private TableColumn<Seance, String> colDate;
    @FXML private TableColumn<Seance, String> colHeure;
    @FXML private TableColumn<Seance, String> colModule;
    @FXML private TableColumn<Seance, String> colType;
    @FXML private TableColumn<Seance, String> colSalle;

    // Conteneur dynamique des barres de progression (notes validées)
    @FXML private VBox boxNotesProgress;

    // Tableau : Absences récentes
    @FXML private TableView<Absence> tblAbsencesRecentes;
    @FXML private TableColumn<Absence, String> colAbsDate;
    @FXML private TableColumn<Absence, String> colAbsSeance;
    @FXML private TableColumn<Absence, String> colAbsStatut;

    private final PlanningService planningService = ServiceLocator.getPlanningService();
    private final AssiduiteService assiduiteService = ServiceLocator.getAssiduiteService();
    private final EvaluationService evaluationService = ServiceLocator.getEvaluationService();

    private final ObservableList<Seance> seancesList = FXCollections.observableArrayList();
    private final ObservableList<Absence> absencesList = FXCollections.observableArrayList();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupTables();
        chargerDashboard();
    }

    private void setupTables() {
        colDate.setCellValueFactory(c -> txt(
                c.getValue().getDate() == null ? "" : c.getValue().getDate().format(FORMAT_DATE)));
        colHeure.setCellValueFactory(c -> txt(
                c.getValue().getHeureDebut() + " – " + c.getValue().getHeureFin()));
        colModule.setCellValueFactory(c -> txt("Module #" + c.getValue().getModuleId()));
        colType.setCellValueFactory(c -> txt(c.getValue().getTypeActivite()));
        colSalle.setCellValueFactory(c -> txt("Salle #" + c.getValue().getSalleId()));
        tblProchainsCours.setItems(seancesList);

        colAbsDate.setCellValueFactory(c -> txt(
                c.getValue().getDateAbsence() == null ? "" : c.getValue().getDateAbsence().format(FORMAT_DATE)));
        colAbsSeance.setCellValueFactory(c -> txt("Séance #" + c.getValue().getSeanceId()));
        colAbsStatut.setCellValueFactory(c -> txt(c.getValue().isJustifiee() ? "Justifiée" : "Non justifiée"));
        tblAbsencesRecentes.setItems(absencesList);
    }

    @FXML
    private void handleActualiser() {
        chargerDashboard();
    }

    @FXML
    private void handleVoirNotes() {
        if (MainLayoutController.getInstance() != null) {
            MainLayoutController.getInstance().handleNavEvaluations();
        }
    }

    @FXML
    private void handleVoirAbsences() {
        if (MainLayoutController.getInstance() != null) {
            MainLayoutController.getInstance().handleNavAssiduite();
        }
    }

    private void chargerDashboard() {
        Utilisateur user = SessionManager.getInstance().getUtilisateurConnecte();
        if (user != null) {
            String prenomNom = ((user.getPrenom() == null ? "" : user.getPrenom()) + " "
                    + (user.getNom() == null ? "" : user.getNom())).trim();
            lblGreeting.setText("Bonjour, " + (prenomNom.isEmpty() ? user.getEmail() : prenomNom));
        }

        String dateStr = LocalDate.now().format(FORMAT_DATE_LONGUE);
        lblDate.setText(dateStr.substring(0, 1).toUpperCase() + dateStr.substring(1));

        Long etudiantId = user == null ? null : user.getId();
        if (etudiantId == null) {
            return;
        }

        try {
            // 1. Emploi du temps & nombre de modules suivis
            List<Seance> seances = planningService.getEmploiDuTempsEtudiant(etudiantId);
            seancesList.setAll(seances);

            Set<Long> moduleIds = seances.stream()
                    .map(Seance::getModuleId)
                    .collect(Collectors.toSet());
            lblKpiModules.setText(String.valueOf(moduleIds.size()));
            lblKpiCredits.setText((moduleIds.size() * 5) + " ECTS");

            // 2. Absences & éligibilité
            List<Absence> absences = assiduiteService.getAbsencesEtudiant(etudiantId);
            absencesList.setAll(absences);

            long nonJustifiees = absences.stream().filter(a -> !a.isJustifiee()).count();
            lblKpiAbsences.setText(String.valueOf(nonJustifiees));
            if (nonJustifiees >= 3) {
                lblKpiEligibilite.setText("Seuil atteint");
                lblKpiEligibilite.setStyle("-fx-text-fill: #DC2626; -fx-background-color: #FEE2E2;");
            } else {
                lblKpiEligibilite.setText("Éligible");
                lblKpiEligibilite.setStyle("-fx-text-fill: #16A34A; -fx-background-color: #DCFCE7;");
            }

            // 3. Notes validées & barres de progression
            List<Note> notes = evaluationService.getNotesEtudiant(etudiantId);
            lblKpiNbNotes.setText(String.valueOf(notes.size()));

            boxNotesProgress.getChildren().clear();
            if (notes.isEmpty()) {
                Label vide = new Label("Aucune note validée pour le moment.");
                vide.setStyle("-fx-text-fill: #64748B; -fx-font-size: 13px;");
                boxNotesProgress.getChildren().add(vide);
                lblKpiMoyenne.setText("—");
                lblKpiMention.setText("En attente");
            } else {
                double somme = 0;
                for (Note n : notes) {
                    somme += n.getValeur();
                    boxNotesProgress.getChildren().add(creerLigneNoteProgress(n));
                }
                double moyenne = somme / notes.size();
                lblKpiMoyenne.setText(fmt(moyenne));
                lblKpiMention.setText(determinerMention(moyenne));
            }

        } catch (JcompusException e) {
            AlertHelper.showError("Erreur de chargement", e.getMessage());
        }
    }

    private VBox creerLigneNoteProgress(Note note) {
        VBox item = new VBox(5);

        HBox header = new HBox(8);
        Label lblTitre = new Label("Évaluation #" + note.getEvaluationId());
        lblTitre.setStyle("-fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: #0F172A;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label lblScore = new Label(fmt(note.getValeur()) + " / 20");
        lblScore.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #154D8C;");

        header.getChildren().addAll(lblTitre, spacer, lblScore);

        ProgressBar pb = new ProgressBar(Math.max(0, Math.min(1, note.getValeur() / 20.0)));
        pb.setMaxWidth(Double.MAX_VALUE);
        pb.setPrefHeight(8);
        String barColor = note.getValeur() >= 10 ? "#154D8C" : "#D97706";
        pb.setStyle("-fx-accent: " + barColor + ";");

        item.getChildren().addAll(header, pb);
        return item;
    }

    private static String determinerMention(double moyenne) {
        if (moyenne >= 16) return "Très Bien";
        if (moyenne >= 14) return "Bien";
        if (moyenne >= 12) return "Assez Bien";
        if (moyenne >= 10) return "Passable";
        return "Non validé";
    }

    private static String fmt(double valeur) {
        return String.format(Locale.FRANCE, "%.2f", valeur);
    }

    private static SimpleStringProperty txt(Object valeur) {
        return new SimpleStringProperty(valeur == null ? "" : valeur.toString());
    }
}