package jcompus.controller;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import jcompus.model.Formation;
import jcompus.model.HistoriqueProgramme;
import jcompus.model.Niveau;
import jcompus.model.Semestre;
import jcompus.model.UniteEnseignement;
import jcompus.service.FormationService;
import jcompus.ui.AlertHelper;
import jcompus.ui.ServiceLocator;
import jcompus.ui.SessionManager;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.UndeclaredThrowableException;
import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.ResourceBundle;
import javafx.util.StringConverter;
import java.time.format.DateTimeParseException;

/**
 * fx:id à prévoir dans FormationView.fxml :
 *
 * Formation :
 * - txtCodeFormation, txtIntituleFormation, txtDiplome, txtRegleCompensation, txtAnneeUniversitaire
 * - btnCreerFormation, btnModifierFormation, btnSupprimerFormation, btnActualiser
 * - tblFormations : colFormationCode, colFormationIntitule, colFormationDiplome, colFormationRegle
 *
 * Niveau :
 * - txtNiveauNumero, txtNiveauIntitule, btnAjouterNiveau, btnSupprimerNiveau
 * - tblNiveaux : colNiveauNumero, colNiveauIntitule
 *
 * Semestre :
 * - txtSemestreNumero, dpSemestreDebut, dpSemestreFin, txtSemestreAnnee, btnAjouterSemestre,
 *   btnSupprimerSemestre
 * - tblSemestres : colSemestreNumero, colSemestreDebut, colSemestreFin, colSemestreAnnee
 *
 * Unité d'enseignement :
 * - txtUECode, txtUEIntitule, txtUECredits, txtUECoefficient, btnAjouterUE, btnSupprimerUE
 * - tblUEs : colUECode, colUEIntitule, colUECredits, colUECoefficient
 *
 * Historique (lecture seule) :
 * - tblHistorique : colHistDate, colHistAnnee, colHistEntite, colHistDescription
 *
 * onAction à prévoir :
 * - #handleCreerFormation, #handleModifierFormation, #handleActualiser
 * - #handleAjouterNiveau, #handleAjouterSemestre, #handleAjouterUE
 * - #handleSupprimerFormation, #handleSupprimerNiveau, #handleSupprimerSemestre, #handleSupprimerUE
 *
 * Droits : écriture pour ADMIN et RESPONSABLE, lecture seule pour les autres rôles.
 * Les services ne vérifient aucun droit : le contrôle est fait ici.
 */
public class FormationController implements Initializable {

    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMAT_SAISIE = DateTimeFormatter.ofPattern("d/M/yyyy");
    private static final DateTimeFormatter FORMAT_DATE_HEURE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    // 1. Composants FXML : formation
    @FXML private TextField txtCodeFormation, txtIntituleFormation, txtDiplome,
            txtRegleCompensation, txtAnneeUniversitaire;
    @FXML private Button btnCreerFormation, btnModifierFormation, btnSupprimerFormation, btnActualiser;
    @FXML private TableView<Formation> tblFormations;
    @FXML private TableColumn<Formation, String> colFormationCode, colFormationIntitule,
            colFormationDiplome, colFormationRegle;

    // Niveau
    @FXML private TextField txtNiveauNumero, txtNiveauIntitule;
    @FXML private Button btnAjouterNiveau, btnSupprimerNiveau;
    @FXML private TableView<Niveau> tblNiveaux;
    @FXML private TableColumn<Niveau, Integer> colNiveauNumero;
    @FXML private TableColumn<Niveau, String> colNiveauIntitule;

    // Semestre
    @FXML private TextField txtSemestreNumero, txtSemestreAnnee;
    @FXML private DatePicker dpSemestreDebut, dpSemestreFin;
    @FXML private Button btnAjouterSemestre, btnSupprimerSemestre;
    @FXML private TableView<Semestre> tblSemestres;
    @FXML private TableColumn<Semestre, Integer> colSemestreNumero;
    @FXML private TableColumn<Semestre, LocalDate> colSemestreDebut, colSemestreFin;
    @FXML private TableColumn<Semestre, String> colSemestreAnnee;

    // Unité d'enseignement
    @FXML private TextField txtUECode, txtUEIntitule, txtUECredits, txtUECoefficient;
    @FXML private Button btnAjouterUE, btnSupprimerUE;
    @FXML private TableView<UniteEnseignement> tblUEs;
    @FXML private TableColumn<UniteEnseignement, String> colUECode, colUEIntitule;
    @FXML private TableColumn<UniteEnseignement, Integer> colUECredits;
    @FXML private TableColumn<UniteEnseignement, Double> colUECoefficient;

    // Historique
    @FXML private TableView<HistoriqueProgramme> tblHistorique;
    @FXML private TableColumn<HistoriqueProgramme, String> colHistDate, colHistAnnee,
            colHistEntite, colHistDescription;

    // 2. Service (via ServiceLocator) et listes observables
    private final FormationService formationService = ServiceLocator.getFormationService();
    private final ObservableList<Formation> formations = FXCollections.observableArrayList();
    private final ObservableList<Niveau> niveaux = FXCollections.observableArrayList();
    private final ObservableList<Semestre> semestres = FXCollections.observableArrayList();
    private final ObservableList<UniteEnseignement> ues = FXCollections.observableArrayList();
    private final ObservableList<HistoriqueProgramme> historique = FXCollections.observableArrayList();

    // 3. Initialisation
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupTables();
        setupFormatDates();
        setupSelections();
        applyPermissions();
        txtAnneeUniversitaire.setText(anneeCourante());
        txtSemestreAnnee.setText(anneeCourante());
        loadFormations(null);
    }

    private void setupTables() {
        colFormationCode.setCellValueFactory(new PropertyValueFactory<>("code"));
        colFormationIntitule.setCellValueFactory(new PropertyValueFactory<>("intitule"));
        colFormationDiplome.setCellValueFactory(new PropertyValueFactory<>("diplome"));
        colFormationRegle.setCellValueFactory(new PropertyValueFactory<>("regleCompensation"));
        tblFormations.setItems(formations);

        colNiveauNumero.setCellValueFactory(new PropertyValueFactory<>("numero"));
        colNiveauIntitule.setCellValueFactory(new PropertyValueFactory<>("intitule"));
        tblNiveaux.setItems(niveaux);

        colSemestreNumero.setCellValueFactory(new PropertyValueFactory<>("numero"));
        colSemestreDebut.setCellValueFactory(new PropertyValueFactory<>("dateDebut"));
        colSemestreFin.setCellValueFactory(new PropertyValueFactory<>("dateFin"));
        colSemestreAnnee.setCellValueFactory(new PropertyValueFactory<>("anneeUniversitaire"));
        tblSemestres.setItems(semestres);

        colUECode.setCellValueFactory(new PropertyValueFactory<>("code"));
        colUEIntitule.setCellValueFactory(new PropertyValueFactory<>("intitule"));
        colUECredits.setCellValueFactory(new PropertyValueFactory<>("creditsECTS"));
        colUECoefficient.setCellValueFactory(new PropertyValueFactory<>("coefficient"));
        tblUEs.setItems(ues);

        colHistDate.setCellValueFactory(cd -> new SimpleStringProperty(
                cd.getValue().getDateModification() == null
                        ? "" : cd.getValue().getDateModification().format(FORMAT_DATE_HEURE)));
        colHistAnnee.setCellValueFactory(new PropertyValueFactory<>("anneeUniversitaire"));
        colHistEntite.setCellValueFactory(new PropertyValueFactory<>("entiteModifiee"));
        colHistDescription.setCellValueFactory(new PropertyValueFactory<>("descriptionModif"));
        tblHistorique.setItems(historique);
    }

    /** Sélection en cascade : formation > niveau > semestre > UE. */
    private void setupSelections() {
        tblFormations.getSelectionModel().selectedItemProperty()
                .addListener((obs, ancien, f) -> onFormationSelectionnee(f));
        tblNiveaux.getSelectionModel().selectedItemProperty()
                .addListener((obs, ancien, n) -> onNiveauSelectionne(n));
        tblSemestres.getSelectionModel().selectedItemProperty()
                .addListener((obs, ancien, s) -> onSemestreSelectionne(s));
    }

    private void applyPermissions() {
        boolean canEdit = peutModifier();
        Node[] boutons = {btnCreerFormation, btnModifierFormation, btnSupprimerFormation,
                btnAjouterNiveau, btnSupprimerNiveau, btnAjouterSemestre, btnSupprimerSemestre,
                btnAjouterUE, btnSupprimerUE};
        for (Node n : boutons) {
            n.setVisible(canEdit);
            n.setManaged(canEdit);
        }
        Node[] champs = {txtCodeFormation, txtIntituleFormation, txtDiplome, txtRegleCompensation,
                txtAnneeUniversitaire, txtNiveauNumero, txtNiveauIntitule, txtSemestreNumero,
                dpSemestreDebut, dpSemestreFin, txtSemestreAnnee, txtUECode, txtUEIntitule,
                txtUECredits, txtUECoefficient};
        for (Node n : champs) {
            n.setVisible(canEdit);
            n.setManaged(canEdit);
        }
    }

    // 4. Chargement des données
    private void loadFormations(Long idASelectionner) {
        try {
            formations.setAll(formationService.listerFormations());
            if (idASelectionner != null) {
                for (Formation f : formations) {
                    if (idASelectionner.equals(f.getId())) {
                        tblFormations.getSelectionModel().select(f);
                        break;
                    }
                }
            }
        } catch (Exception e) {
            erreur("Erreur de chargement", e);
        }
    }

    private void loadNiveaux(Long formationId) {
        try {
            niveaux.setAll(formationService.getNiveauxParFormation(formationId));
        } catch (Exception e) {
            erreur("Erreur de chargement", e);
        }
    }

    private void loadSemestres(Long niveauId) {
        try {
            semestres.setAll(formationService.getSemestresParNiveau(niveauId));
        } catch (Exception e) {
            erreur("Erreur de chargement", e);
        }
    }

    private void loadUEs(Long semestreId) {
        try {
            ues.setAll(formationService.getUEsParSemestre(semestreId));
        } catch (Exception e) {
            erreur("Erreur de chargement", e);
        }
    }

    private void loadHistorique(Long formationId) {
        try {
            historique.setAll(formationService.getHistoriqueProgramme(formationId));
        } catch (Exception e) {
            erreur("Erreur de chargement", e);
        }
    }

    // 5. Réactions aux sélections
    private void onFormationSelectionnee(Formation f) {
        niveaux.clear();
        semestres.clear();
        ues.clear();
        historique.clear();
        if (f == null) {
            viderFormulaireFormation();
            return;
        }
        txtCodeFormation.setText(f.getCode());
        txtIntituleFormation.setText(f.getIntitule());
        txtDiplome.setText(f.getDiplome());
        txtRegleCompensation.setText(f.getRegleCompensation());
        loadNiveaux(f.getId());
        loadHistorique(f.getId());
    }

    private void onNiveauSelectionne(Niveau n) {
        semestres.clear();
        ues.clear();
        if (n != null) {
            loadSemestres(n.getId());
        }
    }

    private void onSemestreSelectionne(Semestre s) {
        ues.clear();
        if (s != null) {
            loadUEs(s.getId());
        }
    }

    // 6. Gestionnaires d'événements
    @FXML
    private void handleCreerFormation() {
        if (!verifierDroit()) return;
        String code = texte(txtCodeFormation);
        String intitule = texte(txtIntituleFormation);
        if (code.isEmpty() || intitule.isEmpty()) {
            AlertHelper.showWarning("Champs requis", "Le code et l'intitulé de la formation sont obligatoires.");
            return;
        }
        try {
            formationService.creerFormation(
                    new Formation(null, code, intitule, texte(txtDiplome), texte(txtRegleCompensation)));
            loadFormations(null);
            viderFormulaireFormation();
            AlertHelper.showSuccess("Succès", "Formation créée.");
        } catch (Exception e) {
            erreur("Erreur", e);
        }
    }

    @FXML
    private void handleModifierFormation() {
        if (!verifierDroit()) return;
        Formation selection = tblFormations.getSelectionModel().getSelectedItem();
        if (selection == null) {
            AlertHelper.showWarning("Sélection requise", "Veuillez sélectionner une formation.");
            return;
        }
        String code = texte(txtCodeFormation);
        String intitule = texte(txtIntituleFormation);
        String annee = texte(txtAnneeUniversitaire);
        if (code.isEmpty() || intitule.isEmpty() || annee.isEmpty()) {
            AlertHelper.showWarning("Champs requis",
                    "Le code, l'intitulé et l'année universitaire sont obligatoires.");
            return;
        }
        if (!anneeValide(annee)) {
            AlertHelper.showWarning("Valeur invalide", "Année universitaire invalide (format attendu : 2026-2027).");
            return;
        }

        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Modification du programme");
        dialog.setHeaderText("Décrivez la modification apportée à la formation " + selection.getCode());
        dialog.setContentText("Description :");
        Optional<String> saisie = dialog.showAndWait();
        if (!saisie.isPresent()) {
            return; // dialogue annulé
        }
        String description = saisie.get().trim();
        if (description.isEmpty()) {
            AlertHelper.showWarning("Description requise", "La description de la modification est obligatoire.");
            return;
        }

        try {
            // Copie : l'objet du tableau n'est pas modifié si le service refuse.
            Formation modifiee = new Formation(selection.getId(), code, intitule,
                    texte(txtDiplome), texte(txtRegleCompensation));
            formationService.modifierFormation(modifiee, annee, description);
            loadFormations(selection.getId());
            AlertHelper.showSuccess("Succès", "Formation modifiée.");
        } catch (Exception e) {
            erreur("Erreur", e);
        }
    }

    @FXML
    private void handleActualiser() {
        Formation selection = tblFormations.getSelectionModel().getSelectedItem();
        loadFormations(selection == null ? null : selection.getId());
    }

    @FXML
    private void handleAjouterNiveau() {
        if (!verifierDroit()) return;
        Formation formation = tblFormations.getSelectionModel().getSelectedItem();
        if (formation == null) {
            AlertHelper.showWarning("Sélection requise", "Veuillez d'abord sélectionner une formation.");
            return;
        }
        Integer numero = lireEntier(txtNiveauNumero, "Le numéro du niveau");
        if (numero == null) return;
        String intitule = texte(txtNiveauIntitule);
        if (intitule.isEmpty()) {
            AlertHelper.showWarning("Champ requis", "L'intitulé du niveau est obligatoire.");
            return;
        }
        try {
            formationService.ajouterNiveau(new Niveau(null, formation.getId(), numero, intitule));
            loadNiveaux(formation.getId());
            txtNiveauNumero.clear();
            txtNiveauIntitule.clear();
            AlertHelper.showSuccess("Succès", "Niveau ajouté.");
        } catch (Exception e) {
            erreur("Erreur", e);
        }
    }

    @FXML
    private void handleAjouterSemestre() {
        if (!verifierDroit()) return;
        Niveau niveau = tblNiveaux.getSelectionModel().getSelectedItem();
        if (niveau == null) {
            AlertHelper.showWarning("Sélection requise", "Veuillez d'abord sélectionner un niveau.");
            return;
        }
        Integer numero = lireEntier(txtSemestreNumero, "Le numéro du semestre");
        if (numero == null) return;
        LocalDate debut = dpSemestreDebut.getValue();
        LocalDate fin = dpSemestreFin.getValue();
        String annee = texte(txtSemestreAnnee);
        if (debut == null || fin == null || annee.isEmpty()) {
            AlertHelper.showWarning("Champs requis",
                    "Les dates de début et de fin et l'année universitaire sont obligatoires.");
            return;
        }
        if (!anneeValide(annee)) {
            AlertHelper.showWarning("Valeur invalide", "Année universitaire invalide (format attendu : 2026-2027).");
            return;
        }
        try {
            formationService.ajouterSemestre(new Semestre(null, niveau.getId(), numero, debut, fin, annee));
            loadSemestres(niveau.getId());
            txtSemestreNumero.clear();
            dpSemestreDebut.setValue(null);
            dpSemestreFin.setValue(null);
            AlertHelper.showSuccess("Succès", "Semestre ajouté.");
        } catch (Exception e) {
            erreur("Erreur", e);
        }
    }

    @FXML
    private void handleAjouterUE() {
        if (!verifierDroit()) return;
        Semestre semestre = tblSemestres.getSelectionModel().getSelectedItem();
        if (semestre == null) {
            AlertHelper.showWarning("Sélection requise", "Veuillez d'abord sélectionner un semestre.");
            return;
        }
        String code = texte(txtUECode);
        String intitule = texte(txtUEIntitule);
        if (code.isEmpty() || intitule.isEmpty()) {
            AlertHelper.showWarning("Champs requis", "Le code et l'intitulé de l'UE sont obligatoires.");
            return;
        }
        Integer credits = lireEntier(txtUECredits, "Les crédits ECTS");
        if (credits == null) return;
        Double coefficient = lireDecimal(txtUECoefficient, "Le coefficient");
        if (coefficient == null) return;
        try {
            formationService.ajouterUE(
                    new UniteEnseignement(null, semestre.getId(), code, intitule, credits, coefficient));
            loadUEs(semestre.getId());
            txtUECode.clear();
            txtUEIntitule.clear();
            txtUECredits.clear();
            txtUECoefficient.clear();
            AlertHelper.showSuccess("Succès", "UE ajoutée.");
        } catch (Exception e) {
            erreur("Erreur", e);
        }
    }

    // Suppressions : le service refuse de supprimer un élément qui contient des enfants
    // (niveaux, semestres, UE) et renvoie un message que l'on affiche tel quel.
    @FXML
    private void handleSupprimerFormation() {
        if (!verifierDroit()) return;
        Formation selection = tblFormations.getSelectionModel().getSelectedItem();
        if (selection == null) {
            AlertHelper.showWarning("Sélection requise", "Veuillez sélectionner une formation.");
            return;
        }
        if (!AlertHelper.showConfirmation("Confirmation",
                "Voulez-vous vraiment supprimer la formation " + selection.getCode() + " ?")) {
            return;
        }
        try {
            formationService.supprimerFormation(selection.getId());
            loadFormations(null);
            AlertHelper.showSuccess("Succès", "Formation supprimée.");
        } catch (Exception e) {
            erreur("Erreur", e);
        }
    }

    @FXML
    private void handleSupprimerNiveau() {
        if (!verifierDroit()) return;
        Formation formation = tblFormations.getSelectionModel().getSelectedItem();
        Niveau selection = tblNiveaux.getSelectionModel().getSelectedItem();
        if (formation == null || selection == null) {
            AlertHelper.showWarning("Sélection requise", "Veuillez sélectionner un niveau.");
            return;
        }
        if (!AlertHelper.showConfirmation("Confirmation",
                "Voulez-vous vraiment supprimer le niveau " + selection.getNumero() + " ?")) {
            return;
        }
        try {
            formationService.supprimerNiveau(selection.getId());
            loadNiveaux(formation.getId());
            AlertHelper.showSuccess("Succès", "Niveau supprimé.");
        } catch (Exception e) {
            erreur("Erreur", e);
        }
    }

    @FXML
    private void handleSupprimerSemestre() {
        if (!verifierDroit()) return;
        Niveau niveau = tblNiveaux.getSelectionModel().getSelectedItem();
        Semestre selection = tblSemestres.getSelectionModel().getSelectedItem();
        if (niveau == null || selection == null) {
            AlertHelper.showWarning("Sélection requise", "Veuillez sélectionner un semestre.");
            return;
        }
        if (!AlertHelper.showConfirmation("Confirmation",
                "Voulez-vous vraiment supprimer le semestre " + selection.getNumero() + " ?")) {
            return;
        }
        try {
            formationService.supprimerSemestre(selection.getId());
            loadSemestres(niveau.getId());
            AlertHelper.showSuccess("Succès", "Semestre supprimé.");
        } catch (Exception e) {
            erreur("Erreur", e);
        }
    }

    @FXML
    private void handleSupprimerUE() {
        if (!verifierDroit()) return;
        Semestre semestre = tblSemestres.getSelectionModel().getSelectedItem();
        UniteEnseignement selection = tblUEs.getSelectionModel().getSelectedItem();
        if (semestre == null || selection == null) {
            AlertHelper.showWarning("Sélection requise", "Veuillez sélectionner une UE.");
            return;
        }
        if (!AlertHelper.showConfirmation("Confirmation",
                "Voulez-vous vraiment supprimer l'UE " + selection.getCode() + " ?")) {
            return;
        }
        try {
            formationService.supprimerUE(selection.getId());
            loadUEs(semestre.getId());
            AlertHelper.showSuccess("Succès", "UE supprimée.");
        } catch (Exception e) {
            erreur("Erreur", e);
        }
    }
    private void setupFormatDates() {
        appliquerFormat(dpSemestreDebut);
        appliquerFormat(dpSemestreFin);
        formaterColonne(colSemestreDebut);
        formaterColonne(colSemestreFin);
    }

    private void appliquerFormat(DatePicker picker) {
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

    private void formaterColonne(TableColumn<Semestre, LocalDate> colonne) {
        colonne.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(LocalDate date, boolean empty) {
                super.updateItem(date, empty);
                setText(empty || date == null ? null : date.format(FORMAT_DATE));
            }
        });
    }
    // 7. Utilitaires
    private boolean peutModifier() {
        SessionManager session = SessionManager.getInstance();
        return session.isAdmin() || session.isResponsable();
    }

    private boolean verifierDroit() {
        if (peutModifier()) return true;
        AlertHelper.showWarning("Accès refusé",
                "Seuls l'administrateur et le responsable peuvent modifier la structure pédagogique.");
        return false;
    }

    private String texte(TextField champ) {
        return champ.getText() == null ? "" : champ.getText().trim();
    }

    private Integer lireEntier(TextField champ, String nom) {
        try {
            return Integer.valueOf(texte(champ));
        } catch (NumberFormatException e) {
            AlertHelper.showWarning("Valeur invalide", nom + " doit être un nombre entier.");
            return null;
        }
    }

    private Double lireDecimal(TextField champ, String nom) {
        try {
            return Double.valueOf(texte(champ).replace(',', '.'));
        } catch (NumberFormatException e) {
            AlertHelper.showWarning("Valeur invalide", nom + " doit être un nombre.");
            return null;
        }
    }

    private void viderFormulaireFormation() {
        txtCodeFormation.clear();
        txtIntituleFormation.clear();
        txtDiplome.clear();
        txtRegleCompensation.clear();
    }

    /** Année universitaire en cours, en supposant une rentrée en septembre. */
    private String anneeCourante() {
        LocalDate auj = LocalDate.now();
        int debut = auj.getMonthValue() >= 9 ? auj.getYear() : auj.getYear() - 1;
        return debut + "-" + (debut + 1);
    }

    /** Format du projet : 2026-2027 (la deuxième année suit la première). */
    private boolean anneeValide(String annee) {
        if (!annee.matches("\\d{4}-\\d{4}")) return false;
        return Integer.parseInt(annee.substring(5)) == Integer.parseInt(annee.substring(0, 4)) + 1;
    }

    /** Affiche le vrai message, même si le proxy a enveloppé l'exception. */
    private void erreur(String titre, Throwable e) {
        Throwable t = e;
        while ((t instanceof InvocationTargetException || t instanceof UndeclaredThrowableException)
                && t.getCause() != null) {
            t = t.getCause();
        }
        String message = t.getMessage();
        if (message == null || message.trim().isEmpty()) {
            message = t.getClass().getSimpleName();
        }
        AlertHelper.showError(titre, message);
    }
}