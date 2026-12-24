package jcompus.controller;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import jcompus.exception.JcompusException;
import jcompus.model.Evaluation;
import jcompus.model.HistoriqueNote;
import jcompus.model.Note;
import jcompus.model.ReclamationNote;
import jcompus.model.Utilisateur;
import jcompus.model.enums.StatutDemande;
import jcompus.model.enums.TypeModalite;
import jcompus.service.EvaluationService;
import jcompus.ui.AlertHelper;
import jcompus.ui.ServiceLocator;
import jcompus.ui.SessionManager;

import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.Set;

/**
 * Contrôleur des évaluations, notes et réclamations (EvaluationService).
 *
 * fx:id à prévoir dans EvaluationsView.fxml :
 * - Onglets : tabPane, tabSaisie, tabMesNotes, tabReclamations, tabDeliberations
 * - Saisie (Enseignant) : txtModuleId, txtEvalIntitule, cmbEvalType, dpEvalDate, txtEvalCoefficient,
 *     txtEvalNoteMax, lblEvaluationChoisie, txtEtudiantId, txtValeur, txtAppreciation, txtMotif
 *   - tblEvaluations (colEvalId, colEvalIntitule, colEvalType, colEvalDate, colEvalCoef,
 *     colEvalNoteMax, colEvalVerrouillee)
 *   - tblNotes (colNoteId, colNoteEtudiant, colNoteValeur, colNoteAppreciation, colNoteValidee)
 *   - tblHistorique (colHistDate, colHistAncienne, colHistNouvelle, colHistMotif, colHistAuteur)
 * - Mes notes (Étudiant) : txtMotifReclamation
 *   - tblMesNotes (colMesNoteEvaluation, colMesNoteValeur, colMesNoteAppreciation)
 *   - tblMesReclamations (colMesReclNote, colMesReclDate, colMesReclMotif, colMesReclStatut, colMesReclDecision)
 * - Réclamations (Responsable) : lblNoteActuelle, cmbDecision, txtNouvelleNote, txtJustification
 *   - tblReclamations (colRecId, colRecNote, colRecEtudiant, colRecDate, colRecMotif)
 *
 * onAction à prévoir :
 * - #handleChargerEvaluations, #handleCreerEvaluation, #handleValiderNotes, #handleVerrouiller,
 *   #handleEnregistrerNote
 * - #handleRafraichirMesNotes, #handleDeposerReclamation
 * - #handleRafraichirReclamations, #handleTraiterReclamation
 */
public class EvaluationController implements Initializable {

    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMAT_DATE_HEURE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    /** Événements du bus qui obligent cet écran à se rafraîchir. */
    private static final Set<String> EVENEMENTS_A_SUIVRE = Set.of(
            "EVALUATION_CREEE", "EVALUATION_VERROUILLEE", "NOTE_SAISIE", "NOTE_MODIFIEE",
            "NOTE_CORRIGEE", "NOTES_VALIDEES", "RECLAMATION_DEPOSEE", "RECLAMATION_TRAITEE");

    // 1. Onglets
    @FXML private TabPane tabPane;
    @FXML private Tab tabSaisie;
    @FXML private Tab tabMesNotes;
    @FXML private Tab tabReclamations;
    @FXML private Tab tabDeliberations;

    // 2a. Saisie : évaluations
    @FXML private TextField txtModuleId;
    @FXML private TableView<Evaluation> tblEvaluations;
    @FXML private TableColumn<Evaluation, String> colEvalId;
    @FXML private TableColumn<Evaluation, String> colEvalIntitule;
    @FXML private TableColumn<Evaluation, String> colEvalType;
    @FXML private TableColumn<Evaluation, String> colEvalDate;
    @FXML private TableColumn<Evaluation, String> colEvalCoef;
    @FXML private TableColumn<Evaluation, String> colEvalNoteMax;
    @FXML private TableColumn<Evaluation, String> colEvalVerrouillee;
    @FXML private TextField txtEvalIntitule;
    @FXML private ComboBox<TypeModalite> cmbEvalType;
    @FXML private DatePicker dpEvalDate;
    @FXML private TextField txtEvalCoefficient;
    @FXML private TextField txtEvalNoteMax;
    @FXML private Label lblEvaluationChoisie;

    // 2b. Saisie : notes et historique
    @FXML private TableView<Note> tblNotes;
    @FXML private TableColumn<Note, String> colNoteId;
    @FXML private TableColumn<Note, String> colNoteEtudiant;
    @FXML private TableColumn<Note, String> colNoteValeur;
    @FXML private TableColumn<Note, String> colNoteAppreciation;
    @FXML private TableColumn<Note, String> colNoteValidee;
    @FXML private TextField txtEtudiantId;
    @FXML private TextField txtValeur;
    @FXML private TextField txtAppreciation;
    @FXML private TextField txtMotif;
    @FXML private TableView<HistoriqueNote> tblHistorique;
    @FXML private TableColumn<HistoriqueNote, String> colHistDate;
    @FXML private TableColumn<HistoriqueNote, String> colHistAncienne;
    @FXML private TableColumn<HistoriqueNote, String> colHistNouvelle;
    @FXML private TableColumn<HistoriqueNote, String> colHistMotif;
    @FXML private TableColumn<HistoriqueNote, String> colHistAuteur;

    // 3. Mes notes (étudiant)
    @FXML private TableView<Note> tblMesNotes;
    @FXML private TableColumn<Note, String> colMesNoteEvaluation;
    @FXML private TableColumn<Note, String> colMesNoteValeur;
    @FXML private TableColumn<Note, String> colMesNoteAppreciation;
    @FXML private TextArea txtMotifReclamation;
    @FXML private TableView<ReclamationNote> tblMesReclamations;
    @FXML private TableColumn<ReclamationNote, String> colMesReclNote;
    @FXML private TableColumn<ReclamationNote, String> colMesReclDate;
    @FXML private TableColumn<ReclamationNote, String> colMesReclMotif;
    @FXML private TableColumn<ReclamationNote, String> colMesReclStatut;
    @FXML private TableColumn<ReclamationNote, String> colMesReclDecision;

    // 4. Réclamations à traiter (responsable)
    @FXML private TableView<ReclamationNote> tblReclamations;
    @FXML private TableColumn<ReclamationNote, String> colRecId;
    @FXML private TableColumn<ReclamationNote, String> colRecNote;
    @FXML private TableColumn<ReclamationNote, String> colRecEtudiant;
    @FXML private TableColumn<ReclamationNote, String> colRecDate;
    @FXML private TableColumn<ReclamationNote, String> colRecMotif;
    @FXML private Label lblNoteActuelle;
    @FXML private ComboBox<StatutDemande> cmbDecision;
    @FXML private TextField txtNouvelleNote;
    @FXML private TextArea txtJustification;

    // 5. Service (via ServiceLocator), listes observables et état
    private final EvaluationService evaluationService = ServiceLocator.getEvaluationService();
    private final ObservableList<Evaluation> evaluationsList = FXCollections.observableArrayList();
    private final ObservableList<Note> notesList = FXCollections.observableArrayList();
    private final ObservableList<HistoriqueNote> historiqueList = FXCollections.observableArrayList();
    private final ObservableList<Note> mesNotesList = FXCollections.observableArrayList();
    private final ObservableList<ReclamationNote> mesReclamationsList = FXCollections.observableArrayList();
    private final ObservableList<ReclamationNote> reclamationsList = FXCollections.observableArrayList();

    private final Map<Long, Evaluation> cacheEvaluations = new HashMap<>();
    private Long moduleCourantId;
    private Evaluation evaluationCourante;

    // 6. Initialisation
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupTables();
        setupListeners();
        appliquerPermissions();
        chargerDonneesInitiales();
        EcouteurEvenements.ecouter(tabPane, EVENEMENTS_A_SUIVRE, this::rafraichirEcran);
    }

    private void setupTables() {
        colEvalId.setCellValueFactory(c -> txt(c.getValue().getId()));
        colEvalIntitule.setCellValueFactory(c -> txt(c.getValue().getIntitule()));
        colEvalType.setCellValueFactory(c -> txt(c.getValue().getTypeModalite()));
        colEvalDate.setCellValueFactory(c -> txt(date(c.getValue().getDateEvaluation())));
        colEvalCoef.setCellValueFactory(c -> txt(fmt(c.getValue().getCoefficient())));
        colEvalNoteMax.setCellValueFactory(c -> txt(fmt(c.getValue().getNoteMaximale())));
        colEvalVerrouillee.setCellValueFactory(c -> txt(c.getValue().isVerrouillee() ? "Oui" : "Non"));
        tblEvaluations.setItems(evaluationsList);

        colNoteId.setCellValueFactory(c -> txt(c.getValue().getId()));
        colNoteEtudiant.setCellValueFactory(c -> txt(c.getValue().getEtudiantId()));
        colNoteValeur.setCellValueFactory(c -> txt(fmt(c.getValue().getValeur())));
        colNoteAppreciation.setCellValueFactory(c -> txt(c.getValue().getAppreciation()));
        colNoteValidee.setCellValueFactory(c -> txt(c.getValue().isValidee() ? "Validée" : "Brouillon"));
        tblNotes.setItems(notesList);

        colHistDate.setCellValueFactory(c -> txt(dateHeure(c.getValue())));
        colHistAncienne.setCellValueFactory(c -> txt(fmt(c.getValue().getAncienneValeur())));
        colHistNouvelle.setCellValueFactory(c -> txt(fmt(c.getValue().getNouvelleValeur())));
        colHistMotif.setCellValueFactory(c -> txt(c.getValue().getMotifJustification()));
        colHistAuteur.setCellValueFactory(c -> txt(c.getValue().getAuteurId()));
        tblHistorique.setItems(historiqueList);

        colMesNoteEvaluation.setCellValueFactory(c -> txt(libelleEvaluation(c.getValue().getEvaluationId())));
        colMesNoteValeur.setCellValueFactory(c -> txt(valeurSurMax(c.getValue())));
        colMesNoteAppreciation.setCellValueFactory(c -> txt(c.getValue().getAppreciation()));
        tblMesNotes.setItems(mesNotesList);

        colMesReclNote.setCellValueFactory(c -> txt("Note n°" + c.getValue().getNoteId()));
        colMesReclDate.setCellValueFactory(c -> txt(dateHeure(c.getValue())));
        colMesReclMotif.setCellValueFactory(c -> txt(c.getValue().getMotif()));
        colMesReclStatut.setCellValueFactory(c -> txt(c.getValue().getStatut()));
        colMesReclDecision.setCellValueFactory(c -> txt(c.getValue().getDecisionResponsable()));
        tblMesReclamations.setItems(mesReclamationsList);

        colRecId.setCellValueFactory(c -> txt(c.getValue().getId()));
        colRecNote.setCellValueFactory(c -> txt(c.getValue().getNoteId()));
        colRecEtudiant.setCellValueFactory(c -> txt(c.getValue().getEtudiantId()));
        colRecDate.setCellValueFactory(c -> txt(dateHeure(c.getValue())));
        colRecMotif.setCellValueFactory(c -> txt(c.getValue().getMotif()));
        tblReclamations.setItems(reclamationsList);
    }

    private void setupListeners() {
        cmbEvalType.getItems().setAll(TypeModalite.values());
        cmbEvalType.setValue(TypeModalite.CONTROLE_CONTINU);
        dpEvalDate.setValue(LocalDate.now());
        cmbDecision.getItems().setAll(StatutDemande.ACCEPTEE, StatutDemande.REFUSEE);

        tblEvaluations.getSelectionModel().selectedItemProperty().addListener((obs, ancienne, choisie) -> {
            evaluationCourante = choisie;
            majLibelleEvaluation();
            chargerNotes();
        });
        tblNotes.getSelectionModel().selectedItemProperty()
                .addListener((obs, ancienne, choisie) -> noteSelectionnee(choisie));
        tblReclamations.getSelectionModel().selectedItemProperty()
                .addListener((obs, ancienne, choisie) -> reclamationSelectionnee(choisie));
        dpEvalDate.setConverter(new javafx.util.StringConverter<LocalDate>() {
            @Override
            public String toString(LocalDate d) {
                return d == null ? "" : d.format(FORMAT_DATE);
            }

            @Override
            public LocalDate fromString(String s) {
                return (s == null || s.isBlank()) ? null : LocalDate.parse(s.trim(), FORMAT_DATE);
            }
        });
    }

    /** Un utilisateur ne voit que les onglets de son rôle (règle d'or UX du guide). */
    private void appliquerPermissions() {
        SessionManager session = SessionManager.getInstance();
        if (!session.isEstConnecte()) {
            return; // mode développement : personne n'est connecté, on laisse tous les onglets visibles
        }
        retirerOngletSi(tabSaisie, !session.isEnseignant());
        retirerOngletSi(tabMesNotes, !session.isEtudiant());
        retirerOngletSi(tabReclamations, !session.isResponsable());
        retirerOngletSi(tabDeliberations, !session.isResponsable() && !session.isEtudiant());    }

    private void retirerOngletSi(Tab onglet, boolean condition) {
        if (condition && onglet != null) {
            tabPane.getTabs().remove(onglet);
        }
    }

    private boolean ongletAffiche(Tab onglet) {
        return onglet != null && tabPane.getTabs().contains(onglet);
    }

    private void chargerDonneesInitiales() {
        if (ongletAffiche(tabMesNotes)) {
            chargerMesDonnees();
        }
        if (ongletAffiche(tabReclamations)) {
            chargerReclamations();
        }
    }

    /** Appelé par l'Observer quand un événement du bus concerne cet écran. */
    private void rafraichirEcran() {
        cacheEvaluations.clear();
        if (ongletAffiche(tabSaisie) && moduleCourantId != null) {
            rechargerEvaluations(moduleCourantId, evaluationCourante == null ? null : evaluationCourante.getId());
        }
        if (ongletAffiche(tabMesNotes)) {
            chargerMesDonnees();
        }
        if (ongletAffiche(tabReclamations)) {
            chargerReclamations();
        }
    }

    // ===================== Onglet Saisie (Enseignant) =====================

    @FXML
    private void handleChargerEvaluations() {
        Long moduleId = parseLong(txtModuleId, "Le module");
        if (moduleId == null) {
            return;
        }
        moduleCourantId = moduleId;
        rechargerEvaluations(moduleId, null);
    }

    private void rechargerEvaluations(Long moduleId, Long idASelectionner) {
        try {
            evaluationsList.setAll(evaluationService.getEvaluationsParModule(moduleId));
            if (idASelectionner != null) {
                for (Evaluation ev : evaluationsList) {
                    if (ev.getId().equals(idASelectionner)) {
                        tblEvaluations.getSelectionModel().select(ev);
                        break;
                    }
                }
            }
        } catch (JcompusException e) {
            AlertHelper.showError("Erreur de chargement", e.getMessage());
        }
    }

    @FXML
    private void handleCreerEvaluation() {
        Long moduleId = parseLong(txtModuleId, "Le module");
        if (moduleId == null) {
            return;
        }
        String intitule = texteOuNull(txtEvalIntitule.getText());
        if (intitule == null) {
            AlertHelper.showWarning("Champ requis", "L'intitulé de l'évaluation est obligatoire.");
            return;
        }
        TypeModalite type = cmbEvalType.getValue();
        LocalDate dateEvaluation = dpEvalDate.getValue();
        if (type == null || dateEvaluation == null) {
            AlertHelper.showWarning("Champs requis", "Choisissez un type et une date.");
            return;
        }
        Double coefficient = parseDouble(txtEvalCoefficient, "Le coefficient");
        if (coefficient == null) {
            return;
        }
        Double noteMax = 20.0; // valeur par défaut si le champ est vide
        if (texteOuNull(txtEvalNoteMax.getText()) != null) {
            noteMax = parseDouble(txtEvalNoteMax, "La note maximale");
            if (noteMax == null) {
                return;
            }
        }
        try {
            Evaluation creee = evaluationService.creerEvaluation(
                    new Evaluation(null, moduleId, intitule, type, dateEvaluation, coefficient, noteMax, false));
            moduleCourantId = moduleId;
            rechargerEvaluations(moduleId, creee.getId());
            txtEvalIntitule.clear();
            txtEvalCoefficient.clear();
            txtEvalNoteMax.clear();
            AlertHelper.showSuccess("Évaluation créée", "L'évaluation « " + intitule + " » a été créée.");
        } catch (JcompusException e) {
            AlertHelper.showError("Création refusée", e.getMessage());
        }
    }

    private void majLibelleEvaluation() {
        if (evaluationCourante == null) {
            lblEvaluationChoisie.setText("Aucune évaluation sélectionnée");
        } else {
            lblEvaluationChoisie.setText("Évaluation n°" + evaluationCourante.getId() + " : "
                    + evaluationCourante.getIntitule() + " (sur " + fmt(evaluationCourante.getNoteMaximale()) + ") - "
                    + (evaluationCourante.isVerrouillee() ? "verrouillée" : "ouverte"));
        }
    }

    private void chargerNotes() {
        historiqueList.clear();
        if (evaluationCourante == null) {
            notesList.clear();
            return;
        }
        try {
            notesList.setAll(evaluationService.getNotesEvaluation(evaluationCourante.getId()));
        } catch (JcompusException e) {
            AlertHelper.showError("Erreur de chargement", e.getMessage());
        }
    }

    /** Quand on clique sur une note : préremplit le formulaire et affiche son historique. */
    private void noteSelectionnee(Note note) {
        if (note == null) {
            historiqueList.clear();
            return;
        }
        txtEtudiantId.setText(String.valueOf(note.getEtudiantId()));
        txtValeur.setText(fmt(note.getValeur()));
        txtAppreciation.setText(note.getAppreciation() == null ? "" : note.getAppreciation());
        txtMotif.clear();
        try {
            historiqueList.setAll(evaluationService.getHistoriqueModificationsNote(note.getId()));
        } catch (JcompusException e) {
            AlertHelper.showError("Erreur de chargement", e.getMessage());
        }
    }

    @FXML
    private void handleEnregistrerNote() {
        if (evaluationCourante == null) {
            AlertHelper.showWarning("Sélection requise", "Choisissez d'abord une évaluation.");
            return;
        }
        Long etudiantId = parseLong(txtEtudiantId, "L'étudiant");
        if (etudiantId == null) {
            return;
        }
        Double valeur = parseDouble(txtValeur, "La note");
        if (valeur == null) {
            return;
        }
        try {
            evaluationService.saisirOuModifierNote(evaluationCourante.getId(), etudiantId, valeur,
                    texteOuNull(txtAppreciation.getText()), texteOuNull(txtMotif.getText()),
                    utilisateurConnecteId());
            chargerNotes();
            txtValeur.clear();
            txtAppreciation.clear();
            txtMotif.clear();
            AlertHelper.showSuccess("Note enregistrée", "La note a été enregistrée.");
        } catch (JcompusException e) {
            AlertHelper.showError("Saisie refusée", e.getMessage());
        }
    }

    @FXML
    private void handleValiderNotes() {
        if (evaluationCourante == null) {
            AlertHelper.showWarning("Sélection requise", "Choisissez d'abord une évaluation.");
            return;
        }
        if (!AlertHelper.showConfirmation("Valider les notes", "Valider toutes les notes de « "
                + evaluationCourante.getIntitule() + " » ? Elles deviendront visibles pour les étudiants, "
                + "et toute correction sera ensuite tracée.")) {
            return;
        }
        try {
            evaluationService.validerNotesEvaluation(evaluationCourante.getId());
            chargerNotes();
            AlertHelper.showSuccess("Notes validées", "Les notes de l'évaluation sont validées.");
        } catch (JcompusException e) {
            AlertHelper.showError("Validation refusée", e.getMessage());
        }
    }

    @FXML
    private void handleVerrouiller() {
        if (evaluationCourante == null) {
            AlertHelper.showWarning("Sélection requise", "Choisissez d'abord une évaluation.");
            return;
        }
        if (!AlertHelper.showConfirmation("Verrouiller l'évaluation", "Verrouiller « "
                + evaluationCourante.getIntitule() + " » ? Plus aucune saisie ne sera possible.")) {
            return;
        }
        Long id = evaluationCourante.getId();
        try {
            evaluationService.verrouillerEvaluation(id);
            cacheEvaluations.clear();
            rechargerEvaluations(moduleCourantId, id);
            AlertHelper.showSuccess("Évaluation verrouillée", "L'évaluation est verrouillée.");
        } catch (JcompusException e) {
            AlertHelper.showError("Verrouillage refusé", e.getMessage());
        }
    }

    // ===================== Onglet Mes notes (Étudiant) =====================

    @FXML
    private void handleRafraichirMesNotes() {
        cacheEvaluations.clear();
        chargerMesDonnees();
    }

    private void chargerMesDonnees() {
        Long etudiantId = utilisateurConnecteId();
        if (etudiantId == null) {
            mesNotesList.clear();
            mesReclamationsList.clear();
            return;
        }
        try {
            mesNotesList.setAll(evaluationService.getNotesEtudiant(etudiantId));
            mesReclamationsList.setAll(evaluationService.getReclamationsEtudiant(etudiantId));
        } catch (JcompusException e) {
            AlertHelper.showError("Erreur de chargement", e.getMessage());
        }
    }

    @FXML
    private void handleDeposerReclamation() {
        Long etudiantId = utilisateurConnecteId();
        if (etudiantId == null) {
            AlertHelper.showWarning("Connexion requise", "Aucun étudiant n'est connecté.");
            return;
        }
        Note note = tblMesNotes.getSelectionModel().getSelectedItem();
        if (note == null) {
            AlertHelper.showWarning("Sélection requise", "Sélectionnez la note que vous contestez.");
            return;
        }
        String motif = texteOuNull(txtMotifReclamation.getText());
        if (motif == null) {
            AlertHelper.showWarning("Champ requis", "Le motif de la réclamation est obligatoire.");
            return;
        }
        try {
            evaluationService.deposerReclamation(note.getId(), etudiantId, motif);
            txtMotifReclamation.clear();
            chargerMesDonnees();
            AlertHelper.showSuccess("Réclamation envoyée", "Votre réclamation est en attente de traitement.");
        } catch (JcompusException e) {
            AlertHelper.showError("Réclamation refusée", e.getMessage());
        }
    }

    // ===================== Onglet Réclamations (Responsable) =====================

    @FXML
    private void handleRafraichirReclamations() {
        chargerReclamations();
    }

    private void chargerReclamations() {
        try {
            reclamationsList.setAll(evaluationService.getReclamationsEnAttente());
        } catch (JcompusException e) {
            AlertHelper.showError("Erreur de chargement", e.getMessage());
        }
    }

    private void reclamationSelectionnee(ReclamationNote reclamation) {
        if (reclamation == null) {
            lblNoteActuelle.setText("");
            return;
        }
        try {
            Note note = evaluationService.getNote(reclamation.getNoteId());
            lblNoteActuelle.setText("Note actuelle : " + valeurSurMax(note) + " - "
                    + libelleEvaluation(note.getEvaluationId()));
        } catch (JcompusException e) {
            AlertHelper.showError("Erreur de chargement", e.getMessage());
        }
    }

    @FXML
    private void handleTraiterReclamation() {
        ReclamationNote reclamation = tblReclamations.getSelectionModel().getSelectedItem();
        if (reclamation == null) {
            AlertHelper.showWarning("Sélection requise", "Sélectionnez une réclamation.");
            return;
        }
        StatutDemande decision = cmbDecision.getValue();
        if (decision == null) {
            AlertHelper.showWarning("Champ requis", "Choisissez une décision (acceptée ou refusée).");
            return;
        }
        Long responsableId = utilisateurConnecteId();
        if (responsableId == null) {
            AlertHelper.showWarning("Connexion requise", "Aucun responsable n'est connecté.");
            return;
        }
        Double nouvelleNote = null;
        if (decision == StatutDemande.ACCEPTEE) {
            nouvelleNote = parseDouble(txtNouvelleNote, "La nouvelle note");
            if (nouvelleNote == null) {
                return;
            }
        }
        if (!AlertHelper.showConfirmation("Traiter la réclamation", "Enregistrer la décision « " + decision
                + " » pour la réclamation n°" + reclamation.getId() + " ?")) {
            return;
        }
        try {
            evaluationService.traiterReclamation(reclamation.getId(), decision, nouvelleNote,
                    texteOuNull(txtJustification.getText()), responsableId);
            txtNouvelleNote.clear();
            txtJustification.clear();
            cmbDecision.setValue(null);
            lblNoteActuelle.setText("");
            chargerReclamations();
            AlertHelper.showSuccess("Réclamation traitée", "La décision a été enregistrée.");
        } catch (JcompusException e) {
            AlertHelper.showError("Traitement refusé", e.getMessage());
        }
    }

    // ===================== Outils =====================

    private Long utilisateurConnecteId() {
        Utilisateur utilisateur = SessionManager.getInstance().getUtilisateurConnecte();
        return utilisateur == null ? null : utilisateur.getId();
    }

    /** Évaluation lue une seule fois puis gardée en mémoire (évite un accès base par cellule). */
    private Evaluation evaluationDe(Long evaluationId) {
        return cacheEvaluations.computeIfAbsent(evaluationId, id -> {
            try {
                return evaluationService.getEvaluation(id);
            } catch (JcompusException e) {
                return null;
            }
        });
    }

    private String libelleEvaluation(Long evaluationId) {
        Evaluation ev = evaluationDe(evaluationId);
        return ev == null ? "Évaluation n°" + evaluationId : ev.getIntitule() + " (" + ev.getTypeModalite() + ")";
    }

    private String valeurSurMax(Note note) {
        Evaluation ev = evaluationDe(note.getEvaluationId());
        return ev == null ? fmt(note.getValeur()) : fmt(note.getValeur()) + " / " + fmt(ev.getNoteMaximale());
    }

    private Long parseLong(TextField champ, String libelle) {
        String t = texteOuNull(champ.getText());
        if (t == null) {
            AlertHelper.showWarning("Champ requis", libelle + " est obligatoire.");
            return null;
        }
        try {
            return Long.parseLong(t);
        } catch (NumberFormatException e) {
            AlertHelper.showWarning("Valeur invalide", libelle + " doit être un nombre entier.");
            return null;
        }
    }

    private Double parseDouble(TextField champ, String libelle) {
        String t = texteOuNull(champ.getText());
        if (t == null) {
            AlertHelper.showWarning("Champ requis", libelle + " est obligatoire.");
            return null;
        }
        try {
            return Double.parseDouble(t.replace(',', '.')); // accepte 14,5 comme 14.5
        } catch (NumberFormatException e) {
            AlertHelper.showWarning("Valeur invalide", libelle + " doit être un nombre.");
            return null;
        }
    }

    private static String texteOuNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }

    private static String fmt(double valeur) {
        return String.format(Locale.FRANCE, "%.2f", valeur);
    }

    private static String date(LocalDate d) {
        return d == null ? "" : d.format(FORMAT_DATE);
    }

    private static String dateHeure(HistoriqueNote h) {
        return h.getDateModification() == null ? "" : h.getDateModification().format(FORMAT_DATE_HEURE);
    }

    private static String dateHeure(ReclamationNote r) {
        return r.getDateReclamation() == null ? "" : r.getDateReclamation().format(FORMAT_DATE_HEURE);
    }

    private static SimpleStringProperty txt(Object valeur) {
        return new SimpleStringProperty(valeur == null ? "" : valeur.toString());
    }
}