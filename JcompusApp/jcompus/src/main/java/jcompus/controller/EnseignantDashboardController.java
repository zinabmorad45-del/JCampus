package jcompus.controller;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import jcompus.exception.JcompusException;
import jcompus.model.Evaluation;
import jcompus.model.Note;
import jcompus.model.Seance;
import jcompus.model.Utilisateur;
import jcompus.service.EvaluationService;
import jcompus.service.PlanningService;
import jcompus.ui.AlertHelper;
import jcompus.ui.ServiceLocator;
import jcompus.ui.SessionManager;

import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Contrôleur du tableau de bord Enseignant (EnseignantDashboardView.fxml).
 */
public class EnseignantDashboardController implements Initializable {

    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMAT_DATE_LONGUE =
            DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRENCH);

    // En-tête & KPI
    @FXML private Label lblGreeting;
    @FXML private Label lblDate;
    @FXML private Label lblKpiModules;
    @FXML private Label lblKpiEtudiants;
    @FXML private Label lblKpiEval;
    @FXML private Label lblKpiMoyenne;

    // Tableau : Séances du jour
    @FXML private TableView<Seance> tblSeancesJour;
    @FXML private TableColumn<Seance, String> colHeure;
    @FXML private TableColumn<Seance, String> colModule;
    @FXML private TableColumn<Seance, String> colGroupe;
    @FXML private TableColumn<Seance, String> colSalle;

    // Graphique : Moyennes par module
    @FXML private BarChart<String, Number> chartMoyennes;
    @FXML private CategoryAxis xAxisModules;

    // Tableau : Dernières évaluations créées
    @FXML private TableView<Evaluation> tblEvalRecentes;
    @FXML private TableColumn<Evaluation, String> colEvalIntitule;
    @FXML private TableColumn<Evaluation, String> colEvalModule;
    @FXML private TableColumn<Evaluation, String> colEvalDate;
    @FXML private TableColumn<Evaluation, String> colEvalCoef;
    @FXML private TableColumn<Evaluation, String> colEvalEtat;

    private final PlanningService planningService = ServiceLocator.getPlanningService();
    private final EvaluationService evaluationService = ServiceLocator.getEvaluationService();

    private final ObservableList<Seance> seancesList = FXCollections.observableArrayList();
    private final ObservableList<Evaluation> evaluationsList = FXCollections.observableArrayList();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupTables();
        chargerDashboard();
    }

    private void setupTables() {
        colHeure.setCellValueFactory(c -> txt(
                c.getValue().getHeureDebut() + " – " + c.getValue().getHeureFin()));
        colModule.setCellValueFactory(c -> txt("Module #" + c.getValue().getModuleId()));
        colGroupe.setCellValueFactory(c -> txt(
                "Groupe #" + c.getValue().getGroupeId() + " (" + c.getValue().getTypeActivite() + ")"));
        colSalle.setCellValueFactory(c -> txt("Salle #" + c.getValue().getSalleId()));
        tblSeancesJour.setItems(seancesList);

        colEvalIntitule.setCellValueFactory(c -> txt(c.getValue().getIntitule()));
        colEvalModule.setCellValueFactory(c -> txt("Module #" + c.getValue().getModuleId()));
        colEvalDate.setCellValueFactory(c -> txt(
                c.getValue().getDateEvaluation() == null ? "" : c.getValue().getDateEvaluation().format(FORMAT_DATE)));
        colEvalCoef.setCellValueFactory(c -> txt(fmt(c.getValue().getCoefficient())));
        colEvalEtat.setCellValueFactory(c -> txt(c.getValue().isVerrouillee() ? "Verrouillée" : "Ouverte"));
        tblEvalRecentes.setItems(evaluationsList);
    }

    @FXML
    private void handleActualiser() {
        chargerDashboard();
    }

    @FXML
    private void handleNavEval() {
        if (MainLayoutController.getInstance() != null) {
            MainLayoutController.getInstance().handleNavEvaluations();
        }
    }

    private void chargerDashboard() {
        Utilisateur user = SessionManager.getInstance().getUtilisateurConnecte();
        if (user != null) {
            String prenomNom = ((user.getPrenom() == null ? "" : user.getPrenom()) + " "
                    + (user.getNom() == null ? "" : user.getNom())).trim();
            lblGreeting.setText("Bonjour, Pr. " + (prenomNom.isEmpty() ? user.getEmail() : prenomNom));
        }

        String dateStr = LocalDate.now().format(FORMAT_DATE_LONGUE);
        lblDate.setText(dateStr.substring(0, 1).toUpperCase() + dateStr.substring(1));

        Long enseignantId = user == null ? null : user.getId();
        if (enseignantId == null) {
            return;
        }

        try {
            // 1. Séances de l'enseignant (EDT)
            List<Seance> toutesSeances = planningService.getEmploiDuTempsEnseignant(enseignantId);
            LocalDate aujourdhui = LocalDate.now();
            List<Seance> seancesDuJour = toutesSeances.stream()
                    .filter(s -> aujourdhui.equals(s.getDate()))
                    .collect(Collectors.toList());

            // S'il n'y a aucune séance aujourd'hui, on affiche les prochaines séances planifiées
            seancesList.setAll(seancesDuJour.isEmpty() ? toutesSeances : seancesDuJour);

            // 2. Modules distincts issus des séances
            Set<Long> moduleIds = toutesSeances.stream()
                    .map(Seance::getModuleId)
                    .collect(Collectors.toSet());
            lblKpiModules.setText(String.valueOf(moduleIds.size()));

            // 3. Évaluations & moyennes par module
            evaluationsList.clear();
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            Map<Long, Double> moyennesModules = new HashMap<>();

            double sommeGlobale = 0;
            int nbNotesGlobales = 0;

            for (Long moduleId : moduleIds) {
                List<Evaluation> evals = evaluationService.getEvaluationsParModule(moduleId);
                evaluationsList.addAll(evals);

                double sommeMod = 0;
                int nbNotesMod = 0;
                for (Evaluation ev : evals) {
                    List<Note> notes = evaluationService.getNotesEvaluation(ev.getId());
                    for (Note n : notes) {
                        sommeMod += n.getValeur();
                        nbNotesMod++;
                        sommeGlobale += n.getValeur();
                        nbNotesGlobales++;
                    }
                }
                if (nbNotesMod > 0) {
                    double moyMod = sommeMod / nbNotesMod;
                    moyennesModules.put(moduleId, moyMod);
                    series.getData().add(new XYChart.Data<>("Mod " + moduleId, moyMod));
                }
            }

            lblKpiEval.setText(String.valueOf(evaluationsList.size()));
            lblKpiMoyenne.setText(nbNotesGlobales > 0 ? fmt(sommeGlobale / nbNotesGlobales) : "—");
            lblKpiEtudiants.setText(nbNotesGlobales > 0 ? String.valueOf(nbNotesGlobales) : "—");

            chartMoyennes.getData().clear();
            if (!series.getData().isEmpty()) {
                chartMoyennes.getData().add(series);
            }

        } catch (JcompusException e) {
            AlertHelper.showError("Erreur de chargement", e.getMessage());
        }
    }

    private static String fmt(double valeur) {
        return String.format(Locale.FRANCE, "%.2f", valeur);
    }

    private static SimpleStringProperty txt(Object valeur) {
        return new SimpleStringProperty(valeur == null ? "" : valeur.toString());
    }
}