package jcompus.controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import jcompus.exception.JcompusException;
import jcompus.model.Absence;
import jcompus.model.JustificatifAbsence;
import jcompus.model.Utilisateur;
import jcompus.model.enums.StatutDemande;
import jcompus.service.AssiduiteService;
import jcompus.ui.AlertHelper;
import jcompus.ui.ServiceLocator;
import jcompus.ui.SessionManager;

import java.io.File;
import java.net.URL;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;

/**
 * Contrôleur JavaFX pour la gestion de l'assiduité et des justificatifs d'absence.
 *
 * fx:id à prévoir dans AssiduiteView.fxml :
 * - Conteneurs : boxSeanceFilter, cardJustificatifDepot, cardJustificatifsAttente
 * - Filtres & Consultation absences : txtEtudiantId, txtSeanceId, btnChargerAbsencesEtudiant, btnChargerAbsencesSeance
 * - Enregistrement absence (Enseignant) : btnEnregistrerAbsence
 * - Éligibilité & Statistiques : txtModuleId, txtSeuilMax, btnVerifierEligibilite, lblTotalNonJustifiees, lblEligibilite
 * - Dépôt justificatif (Étudiant) : txtAbsenceId, txtCheminDocument, btnParcourirDocument, txtCommentaire, btnDeposerJustificatif
 * - Traitement justificatifs (Responsable) : btnRafraichirJustificatifs, btnAccepterJustificatif, btnRefuserJustificatif
 * - Consultation justificatif par absence : btnVoirJustificatifAbsence, lblStatutJustificatif
 * - Tableaux :
 *   - tblAbsences (colAbsenceId, colAbsenceEtudiantId, colAbsenceSeanceId, colAbsenceDate, colAbsenceJustifiee)
 *   - tblJustificatifs (colJustifId, colJustifAbsenceId, colJustifChemin, colJustifCommentaire, colJustifStatut)
 */
public class AssiduiteController implements Initializable {

    // Conteneurs de sections (masqués dynamiquement selon le rôle)
    @FXML private VBox boxSeanceFilter;
    @FXML private VBox cardJustificatifDepot;
    @FXML private VBox cardJustificatifsAttente;

    // 1. Composants FXML — Absences & Filtres
    @FXML private TextField txtEtudiantId;
    @FXML private TextField txtSeanceId;
    @FXML private Button btnChargerAbsencesEtudiant;
    @FXML private Button btnChargerAbsencesSeance;
    @FXML private Button btnEnregistrerAbsence;

    // 1b. Statistiques & Éligibilité examen
    @FXML private TextField txtModuleId;
    @FXML private TextField txtSeuilMax;
    @FXML private Button btnVerifierEligibilite;
    @FXML private Label lblTotalNonJustifiees;
    @FXML private Label lblEligibilite;

    // 1c. Justificatif (Dépôt étudiant & Consultation)
    @FXML private TextField txtAbsenceId;
    @FXML private TextField txtCheminDocument;
    @FXML private Button btnParcourirDocument;
    @FXML private TextArea txtCommentaire;
    @FXML private Button btnDeposerJustificatif;
    @FXML private Button btnVoirJustificatifAbsence;
    @FXML private Label lblStatutJustificatif;

    // 1d. Traitement justificatifs (Responsable)
    @FXML private Button btnRafraichirJustificatifs;
    @FXML private Button btnAccepterJustificatif;
    @FXML private Button btnRefuserJustificatif;

    // 1e. Tableau des absences
    @FXML private TableView<Absence> tblAbsences;
    @FXML private TableColumn<Absence, Long> colAbsenceId;
    @FXML private TableColumn<Absence, Long> colAbsenceEtudiantId;
    @FXML private TableColumn<Absence, Long> colAbsenceSeanceId;
    @FXML private TableColumn<Absence, LocalDate> colAbsenceDate;
    @FXML private TableColumn<Absence, Boolean> colAbsenceJustifiee;

    // 1f. Tableau des justificatifs en attente
    @FXML private TableView<JustificatifAbsence> tblJustificatifs;
    @FXML private TableColumn<JustificatifAbsence, Long> colJustifId;
    @FXML private TableColumn<JustificatifAbsence, Long> colJustifAbsenceId;
    @FXML private TableColumn<JustificatifAbsence, String> colJustifChemin;
    @FXML private TableColumn<JustificatifAbsence, String> colJustifCommentaire;
    @FXML private TableColumn<JustificatifAbsence, StatutDemande> colJustifStatut;

    // 2. Service (via ServiceLocator) & listes observables
    private final AssiduiteService assiduiteService = ServiceLocator.getAssiduiteService();
    private final ObservableList<Absence> absencesList = FXCollections.observableArrayList();
    private final ObservableList<JustificatifAbsence> justificatifsList = FXCollections.observableArrayList();

    // 3. Initialisation
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupTables();
        setupSelectionListeners();
        applyPermissions();
        loadInitialData();
    }

    private void setupTables() {
        colAbsenceId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colAbsenceEtudiantId.setCellValueFactory(new PropertyValueFactory<>("etudiantId"));
        colAbsenceSeanceId.setCellValueFactory(new PropertyValueFactory<>("seanceId"));
        colAbsenceDate.setCellValueFactory(new PropertyValueFactory<>("dateAbsence"));
        colAbsenceJustifiee.setCellValueFactory(new PropertyValueFactory<>("justifiee"));
        tblAbsences.setItems(absencesList);

        colJustifId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colJustifAbsenceId.setCellValueFactory(new PropertyValueFactory<>("absenceId"));
        colJustifChemin.setCellValueFactory(new PropertyValueFactory<>("cheminDocument"));
        colJustifCommentaire.setCellValueFactory(new PropertyValueFactory<>("commentaire"));
        colJustifStatut.setCellValueFactory(new PropertyValueFactory<>("statut"));
        tblJustificatifs.setItems(justificatifsList);
    }

    private void setupSelectionListeners() {
        tblAbsences.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, selected) -> {
            if (selected != null && txtAbsenceId != null) {
                txtAbsenceId.setText(String.valueOf(selected.getId()));
            }
        });
    }

    private void applyPermissions() {
        SessionManager session = SessionManager.getInstance();
        boolean isEtudiant = session.isEtudiant();
        boolean isEnseignant = session.isEnseignant();
        boolean isResponsable = session.isResponsable();

        // Filtre par séance & saisie d'absence
        setVisibleAndManaged(boxSeanceFilter, !isEtudiant);
        setVisibleAndManaged(btnChargerAbsencesSeance, !isEtudiant);
        setVisibleAndManaged(btnEnregistrerAbsence, isEnseignant);

        // Carte entière de dépôt de justificatif : Étudiant uniquement
        setVisibleAndManaged(cardJustificatifDepot, isEtudiant);

        // Carte entière de traitement des justificatifs : Responsable uniquement
        setVisibleAndManaged(cardJustificatifsAttente, isResponsable);

        // Verrouillage automatique de l'ID étudiant pour un étudiant connecté
        if (isEtudiant && session.getUtilisateurConnecte() != null) {
            Utilisateur current = session.getUtilisateurConnecte();
            txtEtudiantId.setText(String.valueOf(current.getId()));
            txtEtudiantId.setDisable(true);
        }
    }

    private void loadInitialData() {
        SessionManager session = SessionManager.getInstance();
        if (session.isEtudiant() && session.getUtilisateurConnecte() != null) {
            chargerAbsencesPourEtudiant(session.getUtilisateurConnecte().getId());
        } else if (session.isResponsable()) {
            handleRafraichirJustificatifs();
        }
    }

    // 4. Gestionnaires d'événements — Absences

    @FXML
    private void handleChargerAbsencesEtudiant() {
        Long etudiantId = parseLongField(txtEtudiantId, "ID Étudiant");
        if (etudiantId == null) {
            return;
        }
        chargerAbsencesPourEtudiant(etudiantId);
    }

    private void chargerAbsencesPourEtudiant(Long etudiantId) {
        try {
            List<Absence> absences = assiduiteService.getAbsencesEtudiant(etudiantId);
            absencesList.setAll(absences);
            long nonJustifiees = assiduiteService.compterAbsencesNonJustifiees(etudiantId);
            lblTotalNonJustifiees.setText("Absences non justifiées : " + nonJustifiees);
        } catch (JcompusException e) {
            AlertHelper.showError("Erreur de chargement", e.getMessage());
        }
    }

    @FXML
    private void handleChargerAbsencesSeance() {
        Long seanceId = parseLongField(txtSeanceId, "ID Séance");
        if (seanceId == null) {
            return;
        }
        try {
            absencesList.setAll(assiduiteService.getAbsencesSeance(seanceId));
        } catch (JcompusException e) {
            AlertHelper.showError("Erreur de chargement", e.getMessage());
        }
    }

    @FXML
    private void handleEnregistrerAbsence() {
        Long etudiantId = parseLongField(txtEtudiantId, "ID Étudiant");
        Long seanceId = parseLongField(txtSeanceId, "ID Séance");
        if (etudiantId == null || seanceId == null) {
            return;
        }
        try {
            assiduiteService.enregistrerAbsence(etudiantId, seanceId);
            absencesList.setAll(assiduiteService.getAbsencesSeance(seanceId));
            long nonJustifiees = assiduiteService.compterAbsencesNonJustifiees(etudiantId);
            lblTotalNonJustifiees.setText("Absences non justifiées : " + nonJustifiees);
            AlertHelper.showSuccess("Succès", "Absence enregistrée avec succès.");
        } catch (JcompusException e) {
            AlertHelper.showError("Erreur d'enregistrement", e.getMessage());
        }
    }

    // 5. Éligibilité examen

    @FXML
    private void handleVerifierEligibilite() {
        Long etudiantId = parseLongField(txtEtudiantId, "ID Étudiant");
        Long moduleId = parseLongField(txtModuleId, "ID Module");
        if (etudiantId == null || moduleId == null) {
            return;
        }
        try {
            boolean eligible;
            String seuilText = txtSeuilMax.getText() == null ? "" : txtSeuilMax.getText().trim();
            if (seuilText.isEmpty()) {
                eligible = assiduiteService.estEligibleExamen(etudiantId, moduleId);
            } else {
                int seuil = Integer.parseInt(seuilText);
                eligible = assiduiteService.estEligibleExamen(etudiantId, moduleId, seuil);
            }
            lblEligibilite.setText(eligible ? "Éligible à l'examen" : "Non éligible à l'examen");
        } catch (NumberFormatException e) {
            AlertHelper.showWarning("Format invalide", "Le seuil maximal doit être un nombre entier.");
        } catch (JcompusException e) {
            AlertHelper.showError("Erreur", e.getMessage());
        }
    }

    // 6. Gestionnaires d'événements — Justificatifs

    @FXML
    private void handleParcourirDocument() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Sélectionner un justificatif d'absence");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Documents (PDF, Images)", "*.pdf", "*.png", "*.jpg", "*.jpeg")
        );
        File file = fileChooser.showOpenDialog(btnParcourirDocument.getScene().getWindow());
        if (file != null) {
            txtCheminDocument.setText(file.getAbsolutePath());
        }
    }

    @FXML
    private void handleDeposerJustificatif() {
        Long absenceId = parseLongField(txtAbsenceId, "ID Absence");
        if (absenceId == null) {
            return;
        }
        String chemin = txtCheminDocument.getText() == null ? "" : txtCheminDocument.getText().trim();
        if (chemin.isEmpty()) {
            AlertHelper.showWarning("Champ requis", "Veuillez sélectionner ou saisir le chemin du document.");
            return;
        }
        String commentaire = txtCommentaire.getText() == null ? "" : txtCommentaire.getText().trim();
        try {
            JustificatifAbsence saved = assiduiteService.deposerJustificatif(absenceId, chemin, commentaire);
            lblStatutJustificatif.setText("Statut : " + saved.getStatut());
            txtCheminDocument.clear();
            txtCommentaire.clear();
            AlertHelper.showSuccess("Succès", "Justificatif déposé avec succès.");
        } catch (JcompusException e) {
            AlertHelper.showError("Erreur de dépôt", e.getMessage());
        }
    }

    @FXML
    private void handleVoirJustificatifAbsence() {
        Long absenceId = parseLongField(txtAbsenceId, "ID Absence");
        if (absenceId == null) {
            return;
        }
        try {
            Optional<JustificatifAbsence> opt = assiduiteService.getJustificatifParAbsence(absenceId);
            if (opt.isPresent()) {
                JustificatifAbsence j = opt.get();
                lblStatutJustificatif.setText("Statut : " + j.getStatut() + " (" + j.getCheminDocument() + ")");
            } else {
                lblStatutJustificatif.setText("Aucun justificatif déposé pour l'absence #" + absenceId);
            }
        } catch (JcompusException e) {
            AlertHelper.showError("Erreur", e.getMessage());
        }
    }

    @FXML
    private void handleRafraichirJustificatifs() {
        try {
            justificatifsList.setAll(assiduiteService.getJustificatifsEnAttente());
        } catch (JcompusException e) {
            AlertHelper.showError("Erreur de chargement", e.getMessage());
        }
    }

    @FXML
    private void handleAccepterJustificatif() {
        traiterJustificatifSelectionne(StatutDemande.ACCEPTEE);
    }

    @FXML
    private void handleRefuserJustificatif() {
        traiterJustificatifSelectionne(StatutDemande.REFUSEE);
    }

    private void traiterJustificatifSelectionne(StatutDemande decision) {
        JustificatifAbsence selected = tblJustificatifs.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertHelper.showWarning("Sélection requise", "Veuillez sélectionner un justificatif dans le tableau.");
            return;
        }
        String actionLabel = (decision == StatutDemande.ACCEPTEE) ? "accepter" : "refuser";
        if (AlertHelper.showConfirmation("Confirmation", "Voulez-vous vraiment " + actionLabel + " ce justificatif ?")) {
            try {
                assiduiteService.traiterJustificatif(selected.getId(), decision);
                handleRafraichirJustificatifs();
                AlertHelper.showSuccess("Succès", "Justificatif traité (" + decision + ").");
            } catch (JcompusException e) {
                AlertHelper.showError("Erreur de traitement", e.getMessage());
            }
        }
    }

    // Utilitaires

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
}