package jcompus.controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;
import jcompus.exception.JcompusException;
import jcompus.model.CalendrierUniversitaire;
import jcompus.model.Salle;
import jcompus.model.Seance;
import jcompus.model.Utilisateur;
import jcompus.model.enums.TypeActivite;
import jcompus.service.PlanningService;
import jcompus.ui.AlertHelper;
import jcompus.ui.ServiceLocator;
import jcompus.ui.SessionManager;

import java.net.URL;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ResourceBundle;
import javafx.scene.Node;
import javafx.scene.control.TableCell;
import javafx.util.StringConverter;
import java.time.format.DateTimeFormatter;
/**
 * Contrôleur JavaFX pour la gestion du calendrier universitaire, des salles et des emplois du temps.
 *
 * fx:id à prévoir dans PlanningView.fxml :
 * - Calendrier Universitaire (Responsable) :
 *   txtCalendrierId, txtAnneeUniversitaire, dpDebutInscriptions, dpFinInscriptions,
 *   dpDateLimiteDepotNotes, btnEnregistrerCalendrier, btnChargerCalendrier
 * - Salles & Disponibilités :
 *   txtCodeSalle, txtCapaciteSalle, btnCreerSalle, btnListerSalles,
 *   dpDateDispo, txtHeureDebutDispo, txtHeureFinDispo, txtCapaciteMinDispo, btnChercherSallesDispo
 *   tblSalles (colSalleId, colCodeSalle, colCapaciteSalle)
 * - Séances & Emplois du temps :
 *   txtSeanceId, txtModuleId, txtGroupeId, txtSalleId, txtEnseignantId,
 *   cmbTypeActivite, dpDateSeance, txtHeureDebutSeance, txtHeureFinSeance,
 *   btnPlanifierSeance, btnAnnulerSeance, btnViderFormulaireSeance
 * - Filtres de consultation :
 *   txtFiltreEtudiantId, txtFiltreEnseignantId, txtFiltreGroupeId, txtFiltreModuleId, txtFiltreSalleId,
 *   btnEdtEtudiant, btnEdtEnseignant, btnSeancesGroupe, btnSeancesModule, btnSeancesSalle
 * - Tableau des séances :
 *   tblSeances (colSeanceId, colSeanceModuleId, colSeanceGroupeId, colSeanceSalleId,
 *               colSeanceEnseignantId, colSeanceType, colSeanceDate, colSeanceDebut, colSeanceFin)
 *
 * onAction à prévoir :
 * - #handleEnregistrerCalendrier, #handleChargerCalendrier
 * - #handleCreerSalle, #handleListerSalles, #handleChercherSallesDispo
 * - #handlePlanifierSeance, #handleAnnulerSeance, #handleViderFormulaireSeance
 * - #handleChargerEdtEtudiant, #handleChargerEdtEnseignant
 * - #handleChargerSeancesGroupe, #handleChargerSeancesModule, #handleChargerSeancesSalle
 */
public class PlanningController implements Initializable {

    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMAT_SAISIE = DateTimeFormatter.ofPattern("d/M/yyyy");
    // 1a. Calendrier Universitaire
    @FXML private TextField txtCalendrierId;
    @FXML private TextField txtAnneeUniversitaire;
    @FXML private DatePicker dpDebutInscriptions;
    @FXML private DatePicker dpFinInscriptions;
    @FXML private DatePicker dpDateLimiteDepotNotes;
    @FXML private Button btnEnregistrerCalendrier;
    @FXML private Button btnChargerCalendrier;

    // 1b. Salles & Disponibilités
    @FXML private TextField txtCodeSalle;
    @FXML private TextField txtCapaciteSalle;
    @FXML private Button btnCreerSalle;
    @FXML private Button btnListerSalles;

    @FXML private DatePicker dpDateDispo;
    @FXML private TextField txtHeureDebutDispo;
    @FXML private TextField txtHeureFinDispo;
    @FXML private TextField txtCapaciteMinDispo;
    @FXML private Button btnChercherSallesDispo;

    @FXML private TableView<Salle> tblSalles;
    @FXML private TableColumn<Salle, Long> colSalleId;
    @FXML private TableColumn<Salle, String> colCodeSalle;
    @FXML private TableColumn<Salle, Integer> colCapaciteSalle;

    // 1c. Formulaire Séance (Responsable)
    @FXML private TextField txtSeanceId;
    @FXML private TextField txtModuleId;
    @FXML private TextField txtGroupeId;
    @FXML private TextField txtSalleId;
    @FXML private TextField txtEnseignantId;
    @FXML private ComboBox<TypeActivite> cmbTypeActivite;
    @FXML private DatePicker dpDateSeance;
    @FXML private TextField txtHeureDebutSeance;
    @FXML private TextField txtHeureFinSeance;
    @FXML private Button btnPlanifierSeance;
    @FXML private Button btnAnnulerSeance;
    @FXML private Button btnViderFormulaireSeance;

    // 1d. Filtres Emploi du temps
    @FXML private TextField txtFiltreEtudiantId;
    @FXML private TextField txtFiltreEnseignantId;
    @FXML private TextField txtFiltreGroupeId;
    @FXML private TextField txtFiltreModuleId;
    @FXML private TextField txtFiltreSalleId;
    @FXML private Button btnEdtEtudiant;
    @FXML private Button btnEdtEnseignant;
    @FXML private Button btnSeancesGroupe;
    @FXML private Button btnSeancesModule;
    @FXML private Button btnSeancesSalle;

    // 1e. Tableau des Séances
    @FXML private TableView<Seance> tblSeances;
    @FXML private TableColumn<Seance, Long> colSeanceId;
    @FXML private TableColumn<Seance, Long> colSeanceModuleId;
    @FXML private TableColumn<Seance, Long> colSeanceGroupeId;
    @FXML private TableColumn<Seance, Long> colSeanceSalleId;
    @FXML private TableColumn<Seance, Long> colSeanceEnseignantId;
    @FXML private TableColumn<Seance, TypeActivite> colSeanceType;
    @FXML private TableColumn<Seance, LocalDate> colSeanceDate;
    @FXML private TableColumn<Seance, LocalTime> colSeanceDebut;
    @FXML private TableColumn<Seance, LocalTime> colSeanceFin;

    // 2. Service (via ServiceLocator) & listes observables
    private final PlanningService planningService = ServiceLocator.getPlanningService();
    private final ObservableList<Salle> sallesList = FXCollections.observableArrayList();
    private final ObservableList<Seance> seancesList = FXCollections.observableArrayList();

    // Conteneurs de sections (masqués dynamiquement selon le rôle)
    @FXML private VBox cardCalendrier;
    @FXML private VBox boxCreationSalle;
    @FXML private VBox cardFormulaireSeance;
    @FXML private VBox boxFiltreEtudiant;
    @FXML private VBox boxFiltreEnseignant;
    @FXML private VBox boxFiltreGroupe;
    @FXML private VBox boxFiltreModule;
    @FXML private VBox boxFiltreSalle;
    // 3. Initialisation
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        cmbTypeActivite.setItems(FXCollections.observableArrayList(TypeActivite.values()));
        setupTables();
        setupFormatDates();
        setupSelectionListeners();
        applyPermissions();
        loadInitialData();
    }

    private void setupTables() {
        colSalleId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colCodeSalle.setCellValueFactory(new PropertyValueFactory<>("codeSalle"));
        colCapaciteSalle.setCellValueFactory(new PropertyValueFactory<>("capaciteAccueil"));
        tblSalles.setItems(sallesList);

        colSeanceId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colSeanceModuleId.setCellValueFactory(new PropertyValueFactory<>("moduleId"));
        colSeanceGroupeId.setCellValueFactory(new PropertyValueFactory<>("groupeId"));
        colSeanceSalleId.setCellValueFactory(new PropertyValueFactory<>("salleId"));
        colSeanceEnseignantId.setCellValueFactory(new PropertyValueFactory<>("enseignantId"));
        colSeanceType.setCellValueFactory(new PropertyValueFactory<>("typeActivite"));
        colSeanceDate.setCellValueFactory(new PropertyValueFactory<>("date"));
        colSeanceDebut.setCellValueFactory(new PropertyValueFactory<>("heureDebut"));
        colSeanceFin.setCellValueFactory(new PropertyValueFactory<>("heureFin"));
        tblSeances.setItems(seancesList);
    }

    private void setupSelectionListeners() {
        tblSeances.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, selected) -> {
            if (selected != null && SessionManager.getInstance().isResponsable()) {
                remplirFormulaireSeance(selected);
            }
        });

        tblSalles.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, selected) -> {
            if (selected != null && SessionManager.getInstance().isResponsable()) {
                txtSalleId.setText(String.valueOf(selected.getId()));
            }
        });
    }

    private void applyPermissions() {
        SessionManager session = SessionManager.getInstance();
        boolean isEtudiant = session.isEtudiant();
        boolean isEnseignant = session.isEnseignant();
        boolean isResponsable = session.isResponsable();

        // Blocs d'administration : Responsable uniquement
        setVisibleAndManaged(cardCalendrier, isResponsable);
        setVisibleAndManaged(boxCreationSalle, isResponsable);
        setVisibleAndManaged(cardFormulaireSeance, isResponsable);

        // Filtres de consultation
        setVisibleAndManaged(boxFiltreEtudiant, isResponsable || isEtudiant);
        setVisibleAndManaged(boxFiltreEnseignant, isResponsable || isEnseignant);
        setVisibleAndManaged(boxFiltreGroupe, isResponsable);
        setVisibleAndManaged(boxFiltreModule, isResponsable);
        setVisibleAndManaged(boxFiltreSalle, isResponsable);

        // Verrouillage automatique de l'ID pour Étudiant / Enseignant
        if (isEtudiant && session.getUtilisateurConnecte() != null) {
            txtFiltreEtudiantId.setText(String.valueOf(session.getUtilisateurConnecte().getId()));
            txtFiltreEtudiantId.setDisable(true);
        } else if (isEnseignant && session.getUtilisateurConnecte() != null) {
            txtFiltreEnseignantId.setText(String.valueOf(session.getUtilisateurConnecte().getId()));
            txtFiltreEnseignantId.setDisable(true);
        }
    }
    private void loadInitialData() {
        handleListerSalles();
        SessionManager session = SessionManager.getInstance();
        Utilisateur current = session.getUtilisateurConnecte();
        if (session.isEtudiant() && current != null) {
            chargerEdtEtudiant(current.getId());
        } else if (session.isEnseignant() && current != null) {
            chargerEdtEnseignant(current.getId());
        }
    }

    // 4. Gestionnaires — Calendrier Universitaire

    @FXML
    private void handleEnregistrerCalendrier() {
        String annee = txtAnneeUniversitaire.getText() == null ? "" : txtAnneeUniversitaire.getText().trim();
        if (annee.isEmpty()) {
            AlertHelper.showWarning("Champ requis", "Veuillez saisir l'année universitaire (ex: 2026/2027).");
            return;
        }
        try {
            CalendrierUniversitaire cal = new CalendrierUniversitaire();
            String idText = txtCalendrierId.getText() == null ? "" : txtCalendrierId.getText().trim();
            if (!idText.isEmpty()) {
                cal.setId(Long.parseLong(idText));
            }
            cal.setAnneeUniversitaire(annee);
            cal.setDebutInscriptions(dpDebutInscriptions.getValue());
            cal.setFinInscriptions(dpFinInscriptions.getValue());
            cal.setDateLimiteDepotNotes(dpDateLimiteDepotNotes.getValue());

            CalendrierUniversitaire saved = planningService.enregistrerCalendrier(cal);
            txtCalendrierId.setText(String.valueOf(saved.getId()));
            AlertHelper.showSuccess("Succès", "Calendrier universitaire enregistré.");
        } catch (NumberFormatException e) {
            AlertHelper.showWarning("Format invalide", "L'identifiant du calendrier est invalide.");
        } catch (JcompusException e) {
            AlertHelper.showError("Erreur", e.getMessage());
        }
    }

    @FXML
    private void handleChargerCalendrier() {
        String annee = txtAnneeUniversitaire.getText() == null ? "" : txtAnneeUniversitaire.getText().trim();
        if (annee.isEmpty()) {
            AlertHelper.showWarning("Champ requis", "Veuillez saisir l'année universitaire à rechercher.");
            return;
        }
        try {
            CalendrierUniversitaire cal = planningService.getCalendrierParAnnee(annee);
            txtCalendrierId.setText(String.valueOf(cal.getId()));
            dpDebutInscriptions.setValue(cal.getDebutInscriptions());
            dpFinInscriptions.setValue(cal.getFinInscriptions());
            dpDateLimiteDepotNotes.setValue(cal.getDateLimiteDepotNotes());
        } catch (JcompusException e) {
            AlertHelper.showError("Erreur de chargement", e.getMessage());
        }
    }

    // 5. Gestionnaires — Salles

    @FXML
    private void handleCreerSalle() {
        String code = txtCodeSalle.getText() == null ? "" : txtCodeSalle.getText().trim();
        if (code.isEmpty()) {
            AlertHelper.showWarning("Champ requis", "Veuillez saisir le code de la salle.");
            return;
        }
        Integer capacite = parseIntField(txtCapaciteSalle, "Capacité d'accueil");
        if (capacite == null) {
            return;
        }
        try {
            Salle salle = new Salle();
            salle.setCodeSalle(code);
            salle.setCapaciteAccueil(capacite);

            planningService.creerSalle(salle);
            txtCodeSalle.clear();
            txtCapaciteSalle.clear();
            handleListerSalles();
            AlertHelper.showSuccess("Succès", "Salle créée avec succès.");
        } catch (JcompusException e) {
            AlertHelper.showError("Erreur", e.getMessage());
        }
    }

    @FXML
    private void handleListerSalles() {
        try {
            sallesList.setAll(planningService.listerSalles());
        } catch (JcompusException e) {
            AlertHelper.showError("Erreur de chargement", e.getMessage());
        }
    }

    @FXML
    private void handleChercherSallesDispo() {
        LocalDate date = dpDateDispo.getValue();
        LocalTime debut = parseTimeField(txtHeureDebutDispo, "Heure début (ex: 08:30)");
        LocalTime fin = parseTimeField(txtHeureFinDispo, "Heure fin (ex: 10:30)");
        Integer capaciteMin = parseIntField(txtCapaciteMinDispo, "Capacité minimale");
        if (date == null) {
            AlertHelper.showWarning("Champ requis", "Veuillez sélectionner une date.");
            return;
        }
        if (debut == null || fin == null || capaciteMin == null) {
            return;
        }
        try {
            sallesList.setAll(planningService.getSallesDisponibles(date, debut, fin, capaciteMin));
        } catch (JcompusException e) {
            AlertHelper.showError("Erreur", e.getMessage());
        }
    }

    // 6. Gestionnaires — Séances (Planification / Modification / Annulation)

    @FXML
    private void handlePlanifierSeance() {
        Long moduleId = parseLongField(txtModuleId, "ID Module");
        Long groupeId = parseLongField(txtGroupeId, "ID Groupe");
        Long salleId = parseLongField(txtSalleId, "ID Salle");
        Long enseignantId = parseLongField(txtEnseignantId, "ID Enseignant");
        LocalTime debut = parseTimeField(txtHeureDebutSeance, "Heure début (HH:mm)");
        LocalTime fin = parseTimeField(txtHeureFinSeance, "Heure fin (HH:mm)");

        if (moduleId == null || groupeId == null || salleId == null || enseignantId == null
                || debut == null || fin == null) {
            return;
        }
        if (cmbTypeActivite.getValue() == null || dpDateSeance.getValue() == null) {
            AlertHelper.showWarning("Champs requis", "Veuillez sélectionner le type d'activité et la date.");
            return;
        }

        try {
            Seance seance = new Seance();
            String idText = txtSeanceId.getText() == null ? "" : txtSeanceId.getText().trim();
            if (!idText.isEmpty()) {
                seance.setId(Long.parseLong(idText));
            }
            seance.setModuleId(moduleId);
            seance.setGroupeId(groupeId);
            seance.setSalleId(salleId);
            seance.setEnseignantId(enseignantId);
            seance.setTypeActivite(cmbTypeActivite.getValue());
            seance.setDate(dpDateSeance.getValue());
            seance.setHeureDebut(debut);
            seance.setHeureFin(fin);

            Seance saved = planningService.planifierOuModifierSeance(seance);
            seancesList.setAll(planningService.getSeancesParGroupe(saved.getGroupeId()));
            handleViderFormulaireSeance();
            AlertHelper.showSuccess("Succès", "Séance enregistrée avec succès.");
        } catch (JcompusException e) {
            AlertHelper.showError("Erreur de planification", e.getMessage());
        }
    }

    @FXML
    private void handleAnnulerSeance() {
        Seance selected = tblSeances.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertHelper.showWarning("Sélection requise", "Veuillez sélectionner une séance dans le tableau.");
            return;
        }
        if (AlertHelper.showConfirmation("Confirmation", "Voulez-vous vraiment annuler cette séance ?")) {
            try {
                planningService.annulerSeance(selected.getId());
                seancesList.remove(selected);
                handleViderFormulaireSeance();
                AlertHelper.showSuccess("Succès", "Séance annulée avec succès.");
            } catch (JcompusException e) {
                AlertHelper.showError("Erreur d'annulation", e.getMessage());
            }
        }
    }

    @FXML
    private void handleViderFormulaireSeance() {
        txtSeanceId.clear();
        txtModuleId.clear();
        txtGroupeId.clear();
        txtSalleId.clear();
        txtEnseignantId.clear();
        cmbTypeActivite.getSelectionModel().clearSelection();
        dpDateSeance.setValue(null);
        txtHeureDebutSeance.clear();
        txtHeureFinSeance.clear();
    }

    private void remplirFormulaireSeance(Seance s) {
        txtSeanceId.setText(s.getId() != null ? String.valueOf(s.getId()) : "");
        txtModuleId.setText(s.getModuleId() != null ? String.valueOf(s.getModuleId()) : "");
        txtGroupeId.setText(s.getGroupeId() != null ? String.valueOf(s.getGroupeId()) : "");
        txtSalleId.setText(s.getSalleId() != null ? String.valueOf(s.getSalleId()) : "");
        txtEnseignantId.setText(s.getEnseignantId() != null ? String.valueOf(s.getEnseignantId()) : "");
        cmbTypeActivite.setValue(s.getTypeActivite());
        dpDateSeance.setValue(s.getDate());
        txtHeureDebutSeance.setText(s.getHeureDebut() != null ? s.getHeureDebut().toString() : "");
        txtHeureFinSeance.setText(s.getHeureFin() != null ? s.getHeureFin().toString() : "");
    }

    // 7. Gestionnaires — Consultation Emplois du temps

    @FXML
    private void handleChargerEdtEtudiant() {
        Long id = parseLongField(txtFiltreEtudiantId, "ID Étudiant");
        if (id != null) {
            chargerEdtEtudiant(id);
        }
    }

    private void chargerEdtEtudiant(Long etudiantId) {
        try {
            seancesList.setAll(planningService.getEmploiDuTempsEtudiant(etudiantId));
        } catch (JcompusException e) {
            AlertHelper.showError("Erreur de chargement", e.getMessage());
        }
    }

    @FXML
    private void handleChargerEdtEnseignant() {
        Long id = parseLongField(txtFiltreEnseignantId, "ID Enseignant");
        if (id != null) {
            chargerEdtEnseignant(id);
        }
    }

    private void chargerEdtEnseignant(Long enseignantId) {
        try {
            seancesList.setAll(planningService.getEmploiDuTempsEnseignant(enseignantId));
        } catch (JcompusException e) {
            AlertHelper.showError("Erreur de chargement", e.getMessage());
        }
    }

    @FXML
    private void handleChargerSeancesGroupe() {
        Long id = parseLongField(txtFiltreGroupeId, "ID Groupe");
        if (id == null) {
            return;
        }
        try {
            seancesList.setAll(planningService.getSeancesParGroupe(id));
        } catch (JcompusException e) {
            AlertHelper.showError("Erreur de chargement", e.getMessage());
        }
    }

    @FXML
    private void handleChargerSeancesModule() {
        Long id = parseLongField(txtFiltreModuleId, "ID Module");
        if (id == null) {
            return;
        }
        try {
            seancesList.setAll(planningService.getSeancesParModule(id));
        } catch (JcompusException e) {
            AlertHelper.showError("Erreur de chargement", e.getMessage());
        }
    }

    @FXML
    private void handleChargerSeancesSalle() {
        Long id = parseLongField(txtFiltreSalleId, "ID Salle");
        if (id == null) {
            return;
        }
        try {
            seancesList.setAll(planningService.getSeancesParSalle(id));
        } catch (JcompusException e) {
            AlertHelper.showError("Erreur de chargement", e.getMessage());
        }
    }

    // Utilitaires

    private void setupFormatDates() {
        appliquerFormat(dpDebutInscriptions);
        appliquerFormat(dpFinInscriptions);
        appliquerFormat(dpDateLimiteDepotNotes);
        appliquerFormat(dpDateDispo);
        appliquerFormat(dpDateSeance);

        colSeanceDate.setCellFactory(colonne -> new TableCell<>() {
            @Override
            protected void updateItem(LocalDate date, boolean empty) {
                super.updateItem(date, empty);
                setText(empty || date == null ? null : date.format(FORMAT_DATE));
            }
        });
    }

    private void appliquerFormat(DatePicker picker) {
        if (picker == null) {
            return;
        }
        picker.setPromptText("JJ/MM/AAAA");
        picker.setConverter(new StringConverter<LocalDate>() {
            @Override
            public String toString(LocalDate d) {
                return d == null ? "" : d.format(FORMAT_DATE);
            }

            @Override
            public LocalDate fromString(String s) {
                if (s == null || s.isBlank()) {
                    return null;
                }
                try {
                    return LocalDate.parse(s.trim(), FORMAT_SAISIE);
                } catch (DateTimeParseException e) {
                    return null; // saisie invalide : le champ se vide
                }
            }
        });
    }
    private void setVisibleAndManaged(Node node, boolean visible) {
        if (node != null) {
            node.setVisible(visible);
            node.setManaged(visible);
        }
    }

    private Long parseLongField(TextField field, String label) {
        String text = field.getText() == null ? "" : field.getText().trim();
        if (text.isEmpty()) {
            AlertHelper.showWarning("Champ requis", "Veuillez saisir : " + label + ".");
            return null;
        }
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException e) {
            AlertHelper.showWarning("Format invalide", label + " doit être un identifiant numérique valide.");
            return null;
        }
    }

    private Integer parseIntField(TextField field, String label) {
        String text = field.getText() == null ? "" : field.getText().trim();
        if (text.isEmpty()) {
            AlertHelper.showWarning("Champ requis", "Veuillez saisir : " + label + ".");
            return null;
        }
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            AlertHelper.showWarning("Format invalide", label + " doit être un nombre entier valide.");
            return null;
        }
    }

    private LocalTime parseTimeField(TextField field, String label) {
        String text = field.getText() == null ? "" : field.getText().trim();
        if (text.isEmpty()) {
            AlertHelper.showWarning("Champ requis", "Veuillez saisir : " + label + ".");
            return null;
        }
        try {
            return LocalTime.parse(text);
        } catch (DateTimeParseException e) {
            AlertHelper.showWarning("Format invalide", label + " doit être au format HH:mm (ex: 08:30).");
            return null;
        }
    }
}