package jcompus.controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.util.StringConverter;
import jcompus.model.Formation;
import jcompus.model.Module;
import jcompus.model.Niveau;
import jcompus.model.Semestre;
import jcompus.model.SupportCours;
import jcompus.model.UniteEnseignement;
import jcompus.service.FormationService;
import jcompus.service.ModuleService;
import jcompus.service.SupportCoursService;
import jcompus.ui.AlertHelper;
import jcompus.ui.ServiceLocator;
import jcompus.ui.SessionManager;

import java.io.File;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.UndeclaredThrowableException;
import java.net.URL;
import java.time.LocalDate;
import java.util.ResourceBundle;
import java.util.function.Function;

/**
 * fx:id à prévoir dans SupportCoursView.fxml :
 *
 * Navigation (lecture, tous les rôles) :
 * - cmbFormation, cmbNiveau, cmbSemestre, cmbUE, cmbModule
 * - lblListe (titre de la liste affichée)
 *
 * Publication (ENSEIGNANT uniquement) :
 * - cardPublication (VBox qui contient tout le bloc de publication)
 * - txtTitre, txtContenu (TextArea), txtCheminFichier, dpDateImportante
 * - btnParcourir, btnPublier, btnMesSupports
 *
 * Liste :
 * - tblSupports : colTitre, colContenu, colFichier, colDateImportante, colEnseignant
 * - btnSupprimer (ENSEIGNANT pour ses propres supports, ADMIN pour tous)
 *
 * onAction à prévoir :
 * - #handleParcourir, #handlePublier, #handleMesSupports, #handleSupprimer
 *
 * Droits : publication réservée aux ENSEIGNANT ; suppression par l'ENSEIGNANT auteur ou l'ADMIN ;
 * consultation pour tous les rôles. Les services ne vérifient aucun droit : le contrôle est fait ici.
 */
public class SupportCoursController implements Initializable {

    // 1. Composants FXML : navigation
    @FXML private ComboBox<Formation> cmbFormation;
    @FXML private ComboBox<Niveau> cmbNiveau;
    @FXML private ComboBox<Semestre> cmbSemestre;
    @FXML private ComboBox<UniteEnseignement> cmbUE;
    @FXML private ComboBox<Module> cmbModule;
    @FXML private Label lblListe;

    // Publication
    @FXML private VBox cardPublication;
    @FXML private TextField txtTitre, txtCheminFichier;
    @FXML private TextArea txtContenu;
    @FXML private DatePicker dpDateImportante;
    @FXML private Button btnParcourir, btnPublier, btnMesSupports;

    // Liste
    @FXML private TableView<SupportCours> tblSupports;
    @FXML private TableColumn<SupportCours, String> colTitre, colContenu, colFichier;
    @FXML private TableColumn<SupportCours, LocalDate> colDateImportante;
    @FXML private TableColumn<SupportCours, Long> colEnseignant;
    @FXML private Button btnSupprimer;

    // 2. Services (via ServiceLocator) et liste observable
    private final FormationService formationService = ServiceLocator.getFormationService();
    private final ModuleService moduleService = ServiceLocator.getModuleService();
    private final SupportCoursService supportService = ServiceLocator.getSupportCoursService();
    private final ObservableList<SupportCours> supports = FXCollections.observableArrayList();

    // 3. Initialisation
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupCombos();
        setupTable();
        setupSelections();
        applyPermissions();
        lblListe.setText("Supports du module");
        loadFormations();
    }

    private void setupCombos() {
        configurerAffichage(cmbFormation, f -> f.getCode() + " - " + f.getIntitule());
        configurerAffichage(cmbNiveau, n -> "Niveau " + n.getNumero() + " - " + n.getIntitule());
        configurerAffichage(cmbSemestre, s -> "Semestre " + s.getNumero() + " (" + s.getAnneeUniversitaire() + ")");
        configurerAffichage(cmbUE, u -> u.getCode() + " - " + u.getIntitule());
        configurerAffichage(cmbModule, m -> m.getCode() + " - " + m.getIntitule());
    }

    private void setupTable() {
        colTitre.setCellValueFactory(new PropertyValueFactory<>("titre"));
        colContenu.setCellValueFactory(new PropertyValueFactory<>("contenu"));
        colFichier.setCellValueFactory(new PropertyValueFactory<>("cheminFichier"));
        colDateImportante.setCellValueFactory(new PropertyValueFactory<>("dateImportante"));
        colEnseignant.setCellValueFactory(new PropertyValueFactory<>("enseignantId"));
        tblSupports.setItems(supports);
    }

    /** Sélection en cascade : formation > niveau > semestre > UE > module > supports. */
    private void setupSelections() {
        cmbFormation.valueProperty().addListener((obs, ancien, f) -> onFormation(f));
        cmbNiveau.valueProperty().addListener((obs, ancien, n) -> onNiveau(n));
        cmbSemestre.valueProperty().addListener((obs, ancien, s) -> onSemestre(s));
        cmbUE.valueProperty().addListener((obs, ancien, u) -> onUE(u));
        cmbModule.valueProperty().addListener((obs, ancien, m) -> onModule(m));
    }

    private void applyPermissions() {
        SessionManager session = SessionManager.getInstance();
        boolean enseignant = session.isEnseignant();
        boolean peutSupprimer = enseignant || session.isAdmin();

        Node[] publication = {cardPublication, btnMesSupports};
        for (Node n : publication) {
            n.setVisible(enseignant);
            n.setManaged(enseignant);
        }
        btnSupprimer.setVisible(peutSupprimer);
        btnSupprimer.setManaged(peutSupprimer);
    }

    // 4. Chargement des données
    private void loadFormations() {
        try {
            cmbFormation.getItems().setAll(formationService.listerFormations());
        } catch (Exception e) {
            erreur("Erreur de chargement", e);
        }
    }

    private void loadNiveaux(Long formationId) {
        try {
            cmbNiveau.getItems().setAll(formationService.getNiveauxParFormation(formationId));
        } catch (Exception e) {
            erreur("Erreur de chargement", e);
        }
    }

    private void loadSemestres(Long niveauId) {
        try {
            cmbSemestre.getItems().setAll(formationService.getSemestresParNiveau(niveauId));
        } catch (Exception e) {
            erreur("Erreur de chargement", e);
        }
    }

    private void loadUEs(Long semestreId) {
        try {
            cmbUE.getItems().setAll(formationService.getUEsParSemestre(semestreId));
        } catch (Exception e) {
            erreur("Erreur de chargement", e);
        }
    }

    private void loadModules(Long ueId) {
        try {
            cmbModule.getItems().setAll(moduleService.getModulesParUE(ueId));
        } catch (Exception e) {
            erreur("Erreur de chargement", e);
        }
    }

    private void loadSupportsModule(Long moduleId) {
        try {
            if (SessionManager.getInstance().isEtudiant()) {
                // Le service vérifie que l'étudiant est inscrit au module.
                Long etudiantId = idUtilisateurConnecte();
                if (etudiantId == null) {
                    AlertHelper.showWarning("Session", "Aucun utilisateur connecté.");
                    return;
                }
                supports.setAll(supportService.consulterSupportsEtudiant(etudiantId, moduleId));
            } else {
                supports.setAll(supportService.getSupportsParModule(moduleId));
            }
            lblListe.setText("Supports du module");
        } catch (Exception e) {
            erreur("Erreur de chargement", e);
        }
    }

    // 5. Réactions aux sélections
    private void onFormation(Formation f) {
        viderNiveaux();
        if (f != null) {
            loadNiveaux(f.getId());
        }
    }

    private void onNiveau(Niveau n) {
        viderSemestres();
        if (n != null) {
            loadSemestres(n.getId());
        }
    }

    private void onSemestre(Semestre s) {
        viderUEs();
        if (s != null) {
            loadUEs(s.getId());
        }
    }

    private void onUE(UniteEnseignement u) {
        viderModules();
        if (u != null) {
            loadModules(u.getId());
        }
    }

    private void onModule(Module m) {
        supports.clear();
        if (m != null) {
            loadSupportsModule(m.getId());
        }
    }

    private void viderNiveaux() {
        cmbNiveau.setValue(null);
        cmbNiveau.getItems().clear();
        viderSemestres();
    }

    private void viderSemestres() {
        cmbSemestre.setValue(null);
        cmbSemestre.getItems().clear();
        viderUEs();
    }

    private void viderUEs() {
        cmbUE.setValue(null);
        cmbUE.getItems().clear();
        viderModules();
    }

    private void viderModules() {
        cmbModule.setValue(null);
        cmbModule.getItems().clear();
        supports.clear();
    }

    // 6. Gestionnaires d'événements
    @FXML
    private void handleParcourir() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choisir le fichier du support");
        File fichier = chooser.showOpenDialog(btnParcourir.getScene().getWindow());
        if (fichier != null) {
            txtCheminFichier.setText(fichier.getAbsolutePath());
        }
    }

    @FXML
    private void handlePublier() {
        if (!SessionManager.getInstance().isEnseignant()) {
            AlertHelper.showWarning("Accès refusé", "Seuls les enseignants peuvent publier un support.");
            return;
        }
        Long enseignantId = idUtilisateurConnecte();
        if (enseignantId == null) {
            AlertHelper.showWarning("Session", "Aucun utilisateur connecté.");
            return;
        }
        Module module = cmbModule.getValue();
        if (module == null) {
            AlertHelper.showWarning("Sélection requise", "Veuillez choisir un module.");
            return;
        }
        String titre = texte(txtTitre);
        if (titre.isEmpty()) {
            AlertHelper.showWarning("Champ requis", "Le titre du support est obligatoire.");
            return;
        }
        try {
            supportService.publierSupport(new SupportCours(null, module.getId(), enseignantId, titre,
                    texte(txtContenu), texte(txtCheminFichier), dpDateImportante.getValue()));
            loadSupportsModule(module.getId());
            viderFormulaire();
            AlertHelper.showSuccess("Succès", "Support publié.");
        } catch (Exception e) {
            erreur("Erreur", e);
        }
    }

    @FXML
    private void handleMesSupports() {
        Long enseignantId = idUtilisateurConnecte();
        if (enseignantId == null) {
            AlertHelper.showWarning("Session", "Aucun utilisateur connecté.");
            return;
        }
        try {
            supports.setAll(supportService.getSupportsParEnseignant(enseignantId));
            lblListe.setText("Mes supports");
        } catch (Exception e) {
            erreur("Erreur de chargement", e);
        }
    }

    @FXML
    private void handleSupprimer() {
        SupportCours selection = tblSupports.getSelectionModel().getSelectedItem();
        if (selection == null) {
            AlertHelper.showWarning("Sélection requise", "Veuillez sélectionner un support.");
            return;
        }
        if (!peutSupprimer(selection)) {
            AlertHelper.showWarning("Accès refusé",
                    "Vous ne pouvez supprimer que vos propres supports.");
            return;
        }
        if (!AlertHelper.showConfirmation("Confirmation",
                "Voulez-vous vraiment supprimer le support « " + selection.getTitre() + " » ?")) {
            return;
        }
        try {
            supportService.supprimerSupport(selection.getId());
            supports.remove(selection);
            AlertHelper.showSuccess("Succès", "Support supprimé.");
        } catch (Exception e) {
            erreur("Erreur", e);
        }
    }

    // 7. Utilitaires
    /** ADMIN : tous les supports ; ENSEIGNANT : seulement les siens. */
    private boolean peutSupprimer(SupportCours support) {
        SessionManager session = SessionManager.getInstance();
        if (session.isAdmin()) return true;
        if (!session.isEnseignant()) return false;
        Long moi = idUtilisateurConnecte();
        return moi != null && moi.equals(support.getEnseignantId());
    }

    private Long idUtilisateurConnecte() {
        if (SessionManager.getInstance().getUtilisateurConnecte() == null) {
            return null;
        }
        return SessionManager.getInstance().getUtilisateurConnecte().getId();
    }

    private <T> void configurerAffichage(ComboBox<T> combo, Function<T, String> libelle) {
        combo.setConverter(new StringConverter<T>() {
            @Override
            public String toString(T objet) {
                return objet == null ? "" : libelle.apply(objet);
            }

            @Override
            public T fromString(String texte) {
                return null;
            }
        });
    }

    private String texte(TextInputControl champ) {
        return champ.getText() == null ? "" : champ.getText().trim();
    }

    private void viderFormulaire() {
        txtTitre.clear();
        txtContenu.clear();
        txtCheminFichier.clear();
        dpDateImportante.setValue(null);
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