package jcompus.controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.util.StringConverter;
import jcompus.model.Formation;
import jcompus.model.Groupe;
import jcompus.model.Module;
import jcompus.model.Niveau;
import jcompus.model.Semestre;
import jcompus.model.UniteEnseignement;
import jcompus.model.enums.TypeGroupe;
import jcompus.service.FormationService;
import jcompus.service.ModuleService;
import jcompus.ui.AlertHelper;
import jcompus.ui.ServiceLocator;
import jcompus.ui.SessionManager;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.UndeclaredThrowableException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;
import java.util.function.Function;

/**
 * fx:id à prévoir dans ModuleView.fxml :
 *
 * Navigation (lecture, tous les rôles) :
 * - cmbFormation, cmbNiveau, cmbSemestre, cmbUE
 *
 * Modules :
 * - txtModuleCode, txtModuleIntitule, txtVolumeCM, txtVolumeTD, txtVolumeTP,
 *   txtModuleCredits, txtModuleCoefficient, txtCapaciteMax, txtModalite
 * - btnCreerModule, btnModifierModule
 * - tblModules : colModuleCode, colModuleIntitule, colModuleCM, colModuleTD, colModuleTP,
 *   colModuleCredits, colModuleCoefficient, colModuleCapacite, colModuleModalite
 *
 * Prérequis du module sélectionné :
 * - cmbPrerequis, btnAjouterPrerequis
 * - tblPrerequis : colPrereqCode, colPrereqIntitule
 *
 * Groupes du module sélectionné :
 * - txtGroupeCode, cmbTypeGroupe, txtGroupeCapacite, btnCreerGroupe
 * - txtEnseignantId, btnAffecterEnseignant
 * - txtEtudiantId, btnAffecterEtudiant
 * - tblGroupes : colGroupeCode, colGroupeType, colGroupeCapacite, colGroupeEnseignant
 *
 * onAction à prévoir :
 * - #handleCreerModule, #handleModifierModule
 * - #handleAjouterPrerequis
 * - #handleCreerGroupe, #handleAffecterEnseignant, #handleAffecterEtudiant
 *
 * Droits : écriture pour ADMIN et RESPONSABLE, lecture seule pour les autres rôles.
 * Les services ne vérifient aucun droit : le contrôle est fait ici.
 */
public class ModuleController implements Initializable {

    // 1. Composants FXML : navigation
    @FXML private ComboBox<Formation> cmbFormation;
    @FXML private ComboBox<Niveau> cmbNiveau;
    @FXML private ComboBox<Semestre> cmbSemestre;
    @FXML private ComboBox<UniteEnseignement> cmbUE;

    // Modules
    @FXML private TextField txtModuleCode, txtModuleIntitule, txtVolumeCM, txtVolumeTD, txtVolumeTP,
            txtModuleCredits, txtModuleCoefficient, txtCapaciteMax, txtModalite;
    @FXML private Button btnCreerModule, btnModifierModule;
    @FXML private TableView<Module> tblModules;
    @FXML private TableColumn<Module, String> colModuleCode, colModuleIntitule, colModuleModalite;
    @FXML private TableColumn<Module, Integer> colModuleCM, colModuleTD, colModuleTP,
            colModuleCredits, colModuleCapacite;
    @FXML private TableColumn<Module, Double> colModuleCoefficient;

    // Prérequis
    @FXML private ComboBox<Module> cmbPrerequis;
    @FXML private Button btnAjouterPrerequis;
    @FXML private TableView<Module> tblPrerequis;
    @FXML private TableColumn<Module, String> colPrereqCode, colPrereqIntitule;

    // Groupes
    @FXML private TextField txtGroupeCode, txtGroupeCapacite, txtEnseignantId, txtEtudiantId;
    @FXML private ComboBox<TypeGroupe> cmbTypeGroupe;
    @FXML private Button btnCreerGroupe, btnAffecterEnseignant, btnAffecterEtudiant;
    @FXML private TableView<Groupe> tblGroupes;
    @FXML private TableColumn<Groupe, String> colGroupeCode;
    @FXML private TableColumn<Groupe, TypeGroupe> colGroupeType;
    @FXML private TableColumn<Groupe, Integer> colGroupeCapacite;
    @FXML private TableColumn<Groupe, Long> colGroupeEnseignant;

    // 2. Services (via ServiceLocator) et listes observables
    private final FormationService formationService = ServiceLocator.getFormationService();
    private final ModuleService moduleService = ServiceLocator.getModuleService();
    private final ObservableList<Module> modules = FXCollections.observableArrayList();
    private final ObservableList<Module> prerequis = FXCollections.observableArrayList();
    private final ObservableList<Groupe> groupes = FXCollections.observableArrayList();

    // 3. Initialisation
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupCombos();
        setupTables();
        setupSelections();
        applyPermissions();
        loadFormations();
    }

    private void setupCombos() {
        configurerAffichage(cmbFormation, f -> f.getCode() + " - " + f.getIntitule());
        configurerAffichage(cmbNiveau, n -> "Niveau " + n.getNumero() + " - " + n.getIntitule());
        configurerAffichage(cmbSemestre, s -> "Semestre " + s.getNumero() + " (" + s.getAnneeUniversitaire() + ")");
        configurerAffichage(cmbUE, u -> u.getCode() + " - " + u.getIntitule());
        configurerAffichage(cmbPrerequis, m -> m.getCode() + " - " + m.getIntitule());
        cmbTypeGroupe.setItems(FXCollections.observableArrayList(TypeGroupe.values()));
    }

    private void setupTables() {
        colModuleCode.setCellValueFactory(new PropertyValueFactory<>("code"));
        colModuleIntitule.setCellValueFactory(new PropertyValueFactory<>("intitule"));
        colModuleCM.setCellValueFactory(new PropertyValueFactory<>("volumeHoraireCM"));
        colModuleTD.setCellValueFactory(new PropertyValueFactory<>("volumeHoraireTD"));
        colModuleTP.setCellValueFactory(new PropertyValueFactory<>("volumeHoraireTP"));
        colModuleCredits.setCellValueFactory(new PropertyValueFactory<>("credits"));
        colModuleCoefficient.setCellValueFactory(new PropertyValueFactory<>("coefficient"));
        colModuleCapacite.setCellValueFactory(new PropertyValueFactory<>("capaciteMax"));
        colModuleModalite.setCellValueFactory(new PropertyValueFactory<>("modaliteEvaluation"));
        tblModules.setItems(modules);

        colPrereqCode.setCellValueFactory(new PropertyValueFactory<>("code"));
        colPrereqIntitule.setCellValueFactory(new PropertyValueFactory<>("intitule"));
        tblPrerequis.setItems(prerequis);

        colGroupeCode.setCellValueFactory(new PropertyValueFactory<>("codeGroupe"));
        colGroupeType.setCellValueFactory(new PropertyValueFactory<>("typeGroupe"));
        colGroupeCapacite.setCellValueFactory(new PropertyValueFactory<>("capaciteAccueil"));
        colGroupeEnseignant.setCellValueFactory(new PropertyValueFactory<>("enseignantId"));
        tblGroupes.setItems(groupes);
    }

    /** Sélection en cascade : formation > niveau > semestre > UE > modules. */
    private void setupSelections() {
        cmbFormation.valueProperty().addListener((obs, ancien, f) -> onFormation(f));
        cmbNiveau.valueProperty().addListener((obs, ancien, n) -> onNiveau(n));
        cmbSemestre.valueProperty().addListener((obs, ancien, s) -> onSemestre(s));
        cmbUE.valueProperty().addListener((obs, ancien, u) -> onUE(u));
        tblModules.getSelectionModel().selectedItemProperty()
                .addListener((obs, ancien, m) -> onModuleSelectionne(m));
    }

    private void applyPermissions() {
        boolean canEdit = peutModifier();
        Node[] boutons = {btnCreerModule, btnModifierModule, btnAjouterPrerequis,
                btnCreerGroupe, btnAffecterEnseignant, btnAffecterEtudiant};
        for (Node n : boutons) {
            n.setVisible(canEdit);
            n.setManaged(canEdit);
        }
        Node[] champs = {txtModuleCode, txtModuleIntitule, txtVolumeCM, txtVolumeTD, txtVolumeTP,
                txtModuleCredits, txtModuleCoefficient, txtCapaciteMax, txtModalite,
                cmbPrerequis, txtGroupeCode, cmbTypeGroupe, txtGroupeCapacite,
                txtEnseignantId, txtEtudiantId};
        for (Node n : champs) {
            n.setVisible(canEdit);
            n.setManaged(canEdit);
        }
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

    private void loadModules(Long ueId, Long idASelectionner) {
        try {
            modules.setAll(moduleService.getModulesParUE(ueId));
            if (idASelectionner != null) {
                for (Module m : modules) {
                    if (idASelectionner.equals(m.getId())) {
                        tblModules.getSelectionModel().select(m);
                        break;
                    }
                }
            }
        } catch (Exception e) {
            erreur("Erreur de chargement", e);
        }
    }

    private void loadPrerequis(Long moduleId) {
        try {
            prerequis.setAll(moduleService.getPrerequis(moduleId));
        } catch (Exception e) {
            erreur("Erreur de chargement", e);
        }
    }

    private void loadGroupes(Long moduleId) {
        try {
            groupes.setAll(moduleService.getGroupesParModule(moduleId));
        } catch (Exception e) {
            erreur("Erreur de chargement", e);
        }
    }

    /**
     * Candidats prérequis : tous les modules de la formation choisie
     * (le service refuse un prérequis d'une autre formation).
     */
    private void loadCandidatsPrerequis(Long formationId) {
        try {
            List<Module> tous = new ArrayList<>();
            for (Niveau n : formationService.getNiveauxParFormation(formationId)) {
                for (Semestre s : formationService.getSemestresParNiveau(n.getId())) {
                    for (UniteEnseignement u : formationService.getUEsParSemestre(s.getId())) {
                        tous.addAll(moduleService.getModulesParUE(u.getId()));
                    }
                }
            }
            cmbPrerequis.getItems().setAll(tous);
        } catch (Exception e) {
            erreur("Erreur de chargement", e);
        }
    }

    // 5. Réactions aux sélections
    private void onFormation(Formation f) {
        viderNiveaux();
        cmbPrerequis.setValue(null);
        cmbPrerequis.getItems().clear();
        if (f != null) {
            loadNiveaux(f.getId());
            loadCandidatsPrerequis(f.getId());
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
        modules.clear();
        if (u != null) {
            loadModules(u.getId(), null);
        }
    }

    private void onModuleSelectionne(Module m) {
        prerequis.clear();
        groupes.clear();
        if (m == null) {
            viderFormulaireModule();
            return;
        }
        txtModuleCode.setText(m.getCode());
        txtModuleIntitule.setText(m.getIntitule());
        txtVolumeCM.setText(String.valueOf(m.getVolumeHoraireCM()));
        txtVolumeTD.setText(String.valueOf(m.getVolumeHoraireTD()));
        txtVolumeTP.setText(String.valueOf(m.getVolumeHoraireTP()));
        txtModuleCredits.setText(String.valueOf(m.getCredits()));
        txtModuleCoefficient.setText(String.valueOf(m.getCoefficient()));
        txtCapaciteMax.setText(String.valueOf(m.getCapaciteMax()));
        txtModalite.setText(m.getModaliteEvaluation() == null ? "" : m.getModaliteEvaluation());
        loadPrerequis(m.getId());
        loadGroupes(m.getId());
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
        modules.clear();
    }

    // 6. Gestionnaires d'événements : modules
    @FXML
    private void handleCreerModule() {
        if (!verifierDroit()) return;
        UniteEnseignement ue = cmbUE.getValue();
        if (ue == null) {
            AlertHelper.showWarning("Sélection requise",
                    "Veuillez choisir une formation, un niveau, un semestre et une UE.");
            return;
        }
        Module saisi = lireModule(null, ue.getId());
        if (saisi == null) return;
        try {
            moduleService.creerModule(saisi);
            loadModules(ue.getId(), null);
            rafraichirCandidats();
            viderFormulaireModule();
            AlertHelper.showSuccess("Succès", "Module créé.");
        } catch (Exception e) {
            erreur("Erreur", e);
        }
    }

    @FXML
    private void handleModifierModule() {
        if (!verifierDroit()) return;
        Module selection = tblModules.getSelectionModel().getSelectedItem();
        if (selection == null) {
            AlertHelper.showWarning("Sélection requise", "Veuillez sélectionner un module.");
            return;
        }
        Module saisi = lireModule(selection.getId(), selection.getUeId());
        if (saisi == null) return;
        try {
            moduleService.modifierModule(saisi);
            loadModules(selection.getUeId(), selection.getId());
            rafraichirCandidats();
            AlertHelper.showSuccess("Succès", "Module modifié.");
        } catch (Exception e) {
            erreur("Erreur", e);
        }
    }

    // Prérequis
    @FXML
    private void handleAjouterPrerequis() {
        if (!verifierDroit()) return;
        Module module = tblModules.getSelectionModel().getSelectedItem();
        if (module == null) {
            AlertHelper.showWarning("Sélection requise", "Veuillez d'abord sélectionner un module.");
            return;
        }
        Module choisi = cmbPrerequis.getValue();
        if (choisi == null) {
            AlertHelper.showWarning("Sélection requise", "Veuillez choisir le module prérequis.");
            return;
        }
        if (module.getId() != null && module.getId().equals(choisi.getId())) {
            AlertHelper.showWarning("Valeur invalide", "Un module ne peut pas être son propre prérequis.");
            return;
        }
        try {
            moduleService.ajouterPrerequis(module.getId(), choisi.getId());
            loadPrerequis(module.getId());
            cmbPrerequis.setValue(null);
            AlertHelper.showSuccess("Succès", "Prérequis ajouté.");
        } catch (Exception e) {
            erreur("Erreur", e);
        }
    }

    // Groupes
    @FXML
    private void handleCreerGroupe() {
        if (!verifierDroit()) return;
        Module module = tblModules.getSelectionModel().getSelectedItem();
        if (module == null) {
            AlertHelper.showWarning("Sélection requise", "Veuillez d'abord sélectionner un module.");
            return;
        }
        String code = texte(txtGroupeCode);
        TypeGroupe type = cmbTypeGroupe.getValue();
        if (code.isEmpty() || type == null) {
            AlertHelper.showWarning("Champs requis", "Le code et le type du groupe sont obligatoires.");
            return;
        }
        Integer capacite = lireEntier(txtGroupeCapacite, "La capacité du groupe");
        if (capacite == null) return;
        try {
            moduleService.creerGroupe(new Groupe(null, module.getId(), null, code, type, capacite));
            loadGroupes(module.getId());
            txtGroupeCode.clear();
            txtGroupeCapacite.clear();
            cmbTypeGroupe.setValue(null);
            AlertHelper.showSuccess("Succès", "Groupe créé.");
        } catch (Exception e) {
            erreur("Erreur", e);
        }
    }

    @FXML
    private void handleAffecterEnseignant() {
        if (!verifierDroit()) return;
        Groupe groupe = tblGroupes.getSelectionModel().getSelectedItem();
        if (groupe == null) {
            AlertHelper.showWarning("Sélection requise", "Veuillez sélectionner un groupe.");
            return;
        }
        Long enseignantId = lireLong(txtEnseignantId, "L'identifiant de l'enseignant");
        if (enseignantId == null) return;
        try {
            moduleService.affecterEnseignantGroupe(groupe.getId(), enseignantId);
            loadGroupes(groupe.getModuleId());
            txtEnseignantId.clear();
            AlertHelper.showSuccess("Succès", "Enseignant affecté au groupe.");
        } catch (Exception e) {
            erreur("Erreur", e);
        }
    }

    @FXML
    private void handleAffecterEtudiant() {
        if (!verifierDroit()) return;
        Groupe groupe = tblGroupes.getSelectionModel().getSelectedItem();
        if (groupe == null) {
            AlertHelper.showWarning("Sélection requise", "Veuillez sélectionner un groupe.");
            return;
        }
        Long etudiantId = lireLong(txtEtudiantId, "L'identifiant de l'étudiant");
        if (etudiantId == null) return;
        try {
            moduleService.affecterEtudiantGroupe(groupe.getId(), etudiantId);
            txtEtudiantId.clear();
            AlertHelper.showSuccess("Succès", "Étudiant affecté au groupe.");
        } catch (Exception e) {
            erreur("Erreur", e);
        }
    }

    // 7. Utilitaires
    /** Lit le formulaire et retourne un Module, ou null (avec alerte) si la saisie est invalide. */
    private Module lireModule(Long id, Long ueId) {
        String code = texte(txtModuleCode);
        String intitule = texte(txtModuleIntitule);
        if (code.isEmpty() || intitule.isEmpty()) {
            AlertHelper.showWarning("Champs requis", "Le code et l'intitulé du module sont obligatoires.");
            return null;
        }
        Integer cm = lireEntierOuZero(txtVolumeCM, "Le volume horaire CM");
        if (cm == null) return null;
        Integer td = lireEntierOuZero(txtVolumeTD, "Le volume horaire TD");
        if (td == null) return null;
        Integer tp = lireEntierOuZero(txtVolumeTP, "Le volume horaire TP");
        if (tp == null) return null;
        Integer credits = lireEntier(txtModuleCredits, "Les crédits");
        if (credits == null) return null;
        Double coefficient = lireDecimal(txtModuleCoefficient, "Le coefficient");
        if (coefficient == null) return null;
        Integer capacite = lireEntier(txtCapaciteMax, "La capacité maximale");
        if (capacite == null) return null;
        return new Module(id, ueId, code, intitule, cm, td, tp, credits, coefficient,
                capacite, texte(txtModalite));
    }

    private void rafraichirCandidats() {
        Formation f = cmbFormation.getValue();
        if (f != null) {
            loadCandidatsPrerequis(f.getId());
        }
    }

    private boolean peutModifier() {
        SessionManager session = SessionManager.getInstance();
        return session.isAdmin() || session.isResponsable();
    }

    private boolean verifierDroit() {
        if (peutModifier()) return true;
        AlertHelper.showWarning("Accès refusé",
                "Seuls l'administrateur et le responsable peuvent modifier les modules, prérequis et groupes.");
        return false;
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

    /** Un champ vide vaut 0 (volumes horaires facultatifs). */
    private Integer lireEntierOuZero(TextField champ, String nom) {
        if (texte(champ).isEmpty()) return 0;
        return lireEntier(champ, nom);
    }

    private Long lireLong(TextField champ, String nom) {
        try {
            return Long.valueOf(texte(champ));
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

    private void viderFormulaireModule() {
        txtModuleCode.clear();
        txtModuleIntitule.clear();
        txtVolumeCM.clear();
        txtVolumeTD.clear();
        txtVolumeTP.clear();
        txtModuleCredits.clear();
        txtModuleCoefficient.clear();
        txtCapaciteMax.clear();
        txtModalite.clear();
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