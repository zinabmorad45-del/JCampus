package jcompus.controller;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.util.StringConverter;
import jcompus.model.DemandeModificationChoix;
import jcompus.model.Formation;
import jcompus.model.InscriptionAdministrative;
import jcompus.model.Module;
import jcompus.model.Niveau;
import jcompus.model.Semestre;
import jcompus.model.UniteEnseignement;
import jcompus.model.Utilisateur;
import jcompus.model.enums.StatutDemande;
import jcompus.model.enums.TypeMouvement;
import jcompus.service.AuthService;
import jcompus.service.FormationService;
import jcompus.service.InscriptionService;
import jcompus.service.ModuleService;
import jcompus.ui.AlertHelper;
import jcompus.ui.ServiceLocator;
import jcompus.ui.SessionManager;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.UndeclaredThrowableException;
import java.net.URL;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Écran « Inscriptions » : visible par l'ÉTUDIANT et le RESPONSABLE (voir MainLayoutController).
 * Services utilisés : InscriptionService (Membre 1), FormationService et ModuleService (Membre 2),
 * AuthService (pour afficher le nom d'un étudiant).
 *
 * ÉTUDIANT : mes modules, inscription à de nouveaux modules, demande de changement, mon parcours.
 * RESPONSABLE : demandes de changement à traiter, inscription administrative d'un étudiant.
 * Les onglets qui ne concernent pas le rôle connecté sont retirés.
 *
 * fx:id à prévoir dans InscriptionsView.fxml :
 * - tabPaneInscriptions ; tabMesInscriptions, tabDemande, tabParcours, tabTraitement, tabInscriptionAdmin
 *
 * Étudiant - Mes inscriptions :
 * - txtAnnee, lblInfoInscription, btnActualiser, btnInscrire
 * - tblModulesInscrits : colInscritCode, colInscritIntitule, colInscritCredits
 * - tblModulesDisponibles : colDispoCode, colDispoIntitule, colDispoCredits, colDispoCapacite
 * Étudiant - Demande de changement :
 * - cmbAncienModule, cmbNouveauModule, txtMotif, btnDemander
 * Étudiant - Mon parcours :
 * - tblParcours : colParcoursAnnee, colParcoursNiveau, colParcoursMouvement, colParcoursDate
 * Responsable - Demandes à traiter :
 * - tblDemandes : colDemandeId, colDemandeEtudiant, colDemandeAncien, colDemandeNouveau,
 *   colDemandeDate, colDemandeMotif
 * - btnAccepter, btnRefuser, btnActualiserDemandes
 * Responsable - Inscription administrative :
 * - txtEtudiantIdAdmin, cmbFormationAdmin, txtAnneeAdmin, txtNiveauAdmin, cmbMouvementAdmin,
 *   btnEnregistrerAdmin
 *
 * onAction à prévoir :
 * - #handleActualiser, #handleInscrire, #handleDemanderModification
 * - #handleAccepter, #handleRefuser, #handleActualiserDemandes, #handleEnregistrerAdmin
 */
public class InscriptionsController implements Initializable {

    private static final String ANNEE_PAR_DEFAUT = "2026-2027";

    // 1. Composants FXML
    @FXML private TabPane tabPaneInscriptions;
    @FXML private Tab tabMesInscriptions, tabDemande, tabParcours, tabTraitement, tabInscriptionAdmin;

    // Étudiant : mes inscriptions
    @FXML private TextField txtAnnee;
    @FXML private Label lblInfoInscription;
    @FXML private Button btnActualiser, btnInscrire;
    @FXML private TableView<Module> tblModulesInscrits;
    @FXML private TableColumn<Module, String> colInscritCode, colInscritIntitule;
    @FXML private TableColumn<Module, Integer> colInscritCredits;
    @FXML private TableView<Module> tblModulesDisponibles;
    @FXML private TableColumn<Module, String> colDispoCode, colDispoIntitule;
    @FXML private TableColumn<Module, Integer> colDispoCredits, colDispoCapacite;

    // Étudiant : demande de changement
    @FXML private ComboBox<Module> cmbAncienModule, cmbNouveauModule;
    @FXML private TextArea txtMotif;
    @FXML private Button btnDemander;

    // Étudiant : parcours
    @FXML private TableView<InscriptionAdministrative> tblParcours;
    @FXML private TableColumn<InscriptionAdministrative, String> colParcoursAnnee, colParcoursMouvement, colParcoursDate;
    @FXML private TableColumn<InscriptionAdministrative, Integer> colParcoursNiveau;

    // Responsable : demandes à traiter
    @FXML private TableView<LigneDemande> tblDemandes;
    @FXML private TableColumn<LigneDemande, String> colDemandeId, colDemandeEtudiant, colDemandeAncien,
            colDemandeNouveau, colDemandeDate, colDemandeMotif;
    @FXML private Button btnAccepter, btnRefuser, btnActualiserDemandes;

    // Responsable : inscription administrative
    @FXML private TextField txtEtudiantIdAdmin, txtAnneeAdmin, txtNiveauAdmin;
    @FXML private ComboBox<Formation> cmbFormationAdmin;
    @FXML private ComboBox<TypeMouvement> cmbMouvementAdmin;
    @FXML private Button btnEnregistrerAdmin;

    // 2. Services (via ServiceLocator) et listes observables
    private final InscriptionService inscriptionService = ServiceLocator.getInscriptionService();
    private final FormationService formationService = ServiceLocator.getFormationService();
    private final ModuleService moduleService = ServiceLocator.getModuleService();
    private final AuthService authService = ServiceLocator.getAuthService();

    private final ObservableList<Module> inscrits = FXCollections.observableArrayList();
    private final ObservableList<Module> disponibles = FXCollections.observableArrayList();
    private final ObservableList<InscriptionAdministrative> parcours = FXCollections.observableArrayList();
    private final ObservableList<LigneDemande> demandes = FXCollections.observableArrayList();

    /** Une ligne du tableau des demandes, avec les noms et codes déjà résolus. */
    private static class LigneDemande {
        private final Long id;
        private final String etudiant;
        private final String ancien;
        private final String nouveau;
        private final String date;
        private final String motif;

        LigneDemande(Long id, String etudiant, String ancien, String nouveau, String date, String motif) {
            this.id = id;
            this.etudiant = etudiant;
            this.ancien = ancien;
            this.nouveau = nouveau;
            this.date = date;
            this.motif = motif;
        }
    }

    // 3. Initialisation
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupTables();
        setupCombos();
        applyPermissions();
        SessionManager session = SessionManager.getInstance();
        if (session.isEtudiant()) {
            txtAnnee.setText(anneeParDefaut());
            chargerEtudiant();
        }
        if (session.isResponsable()) {
            chargerFormationsAdmin();
            chargerDemandes();
        }
    }

    private void setupTables() {
        tblModulesDisponibles.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);

        colInscritCode.setCellValueFactory(new PropertyValueFactory<>("code"));
        colInscritIntitule.setCellValueFactory(new PropertyValueFactory<>("intitule"));
        colInscritCredits.setCellValueFactory(new PropertyValueFactory<>("credits"));
        tblModulesInscrits.setItems(inscrits);

        colDispoCode.setCellValueFactory(new PropertyValueFactory<>("code"));
        colDispoIntitule.setCellValueFactory(new PropertyValueFactory<>("intitule"));
        colDispoCredits.setCellValueFactory(new PropertyValueFactory<>("credits"));
        colDispoCapacite.setCellValueFactory(new PropertyValueFactory<>("capaciteMax"));
        tblModulesDisponibles.setItems(disponibles);

        colParcoursAnnee.setCellValueFactory(cd -> new ReadOnlyStringWrapper(cd.getValue().getAnneeUniversitaire()));
        colParcoursNiveau.setCellValueFactory(cd -> new ReadOnlyObjectWrapper<>(cd.getValue().getNiveau()));
        colParcoursMouvement.setCellValueFactory(cd -> new ReadOnlyStringWrapper(
                cd.getValue().getTypeMouvement() == null ? "" : cd.getValue().getTypeMouvement().name()));
        colParcoursDate.setCellValueFactory(cd ->
                new ReadOnlyStringWrapper(String.valueOf(cd.getValue().getDateInscription())));
        tblParcours.setItems(parcours);

        colDemandeId.setCellValueFactory(cd -> new ReadOnlyStringWrapper(String.valueOf(cd.getValue().id)));
        colDemandeEtudiant.setCellValueFactory(cd -> new ReadOnlyStringWrapper(cd.getValue().etudiant));
        colDemandeAncien.setCellValueFactory(cd -> new ReadOnlyStringWrapper(cd.getValue().ancien));
        colDemandeNouveau.setCellValueFactory(cd -> new ReadOnlyStringWrapper(cd.getValue().nouveau));
        colDemandeDate.setCellValueFactory(cd -> new ReadOnlyStringWrapper(cd.getValue().date));
        colDemandeMotif.setCellValueFactory(cd -> new ReadOnlyStringWrapper(cd.getValue().motif));
        tblDemandes.setItems(demandes);
    }

    private void setupCombos() {
        configurerAffichage(cmbAncienModule, m -> m.getCode() + " - " + m.getIntitule());
        configurerAffichage(cmbNouveauModule, m -> m.getCode() + " - " + m.getIntitule());
        configurerAffichage(cmbFormationAdmin, f -> f.getCode() + " - " + f.getIntitule());
        // Seules ces deux valeurs sont acceptées par la contrainte CHECK actuelle de schema.sql.
        // À compléter quand l'équipe aura aligné l'enum TypeMouvement et la base.
        cmbMouvementAdmin.setItems(FXCollections.observableArrayList(
                TypeMouvement.INSCRIPTION, TypeMouvement.REINSCRIPTION));
    }

    /** Retire les onglets qui ne concernent pas le rôle connecté. */
    private void applyPermissions() {
        SessionManager session = SessionManager.getInstance();
        boolean etudiant = session.isEtudiant();
        boolean responsable = session.isResponsable();
        if (!etudiant) {
            tabPaneInscriptions.getTabs().removeAll(tabMesInscriptions, tabDemande, tabParcours);
        }
        if (!responsable) {
            tabPaneInscriptions.getTabs().removeAll(tabTraitement, tabInscriptionAdmin);
        }
        if (!etudiant && !responsable) {
            AlertHelper.showWarning("Accès refusé",
                    "Les inscriptions sont réservées aux étudiants et au responsable.");
        }
    }

    // 4. Chargement des données : étudiant
    private Long idEtudiant() {
        Utilisateur connecte = SessionManager.getInstance().getUtilisateurConnecte();
        return connecte == null ? null : connecte.getId();
    }

    /** L'année de la plus récente inscription administrative, sinon une valeur par défaut. */
    private String anneeParDefaut() {
        Long etudiantId = idEtudiant();
        if (etudiantId == null) return ANNEE_PAR_DEFAUT;
        try {
            return inscriptionService.getHistoriqueParcours(etudiantId).stream()
                    .map(InscriptionAdministrative::getAnneeUniversitaire)
                    .max(Comparator.naturalOrder())
                    .orElse(ANNEE_PAR_DEFAUT);
        } catch (Exception e) {
            erreur("Erreur de chargement", e);
            return ANNEE_PAR_DEFAUT;
        }
    }

    private void chargerEtudiant() {
        Long etudiantId = idEtudiant();
        if (etudiantId == null) return;
        String annee = texte(txtAnnee);
        if (annee.isEmpty()) {
            AlertHelper.showWarning("Champ requis", "Veuillez saisir l'année universitaire (ex. 2026-2027).");
            return;
        }
        try {
            List<InscriptionAdministrative> historique = inscriptionService.getHistoriqueParcours(etudiantId);
            parcours.setAll(historique);

            Optional<InscriptionAdministrative> courante = historique.stream()
                    .filter(i -> annee.equals(i.getAnneeUniversitaire()))
                    .findFirst();
            if (courante.isEmpty()) {
                lblInfoInscription.setText("Aucune inscription administrative pour " + annee
                        + " : l'inscription aux modules est impossible.");
                inscrits.clear();
                disponibles.clear();
                cmbAncienModule.getItems().clear();
                cmbNouveauModule.getItems().clear();
                btnInscrire.setDisable(true);
                btnDemander.setDisable(true);
                return;
            }
            lblInfoInscription.setText("Inscrit(e) en niveau " + courante.get().getNiveau() + " pour " + annee + ".");
            btnInscrire.setDisable(false);
            btnDemander.setDisable(false);

            inscrits.setAll(inscriptionService.getModulesInscrits(etudiantId, annee));
            disponibles.setAll(modulesDisponibles(courante.get().getFormationId()));
            cmbAncienModule.getItems().setAll(inscrits);
            cmbNouveauModule.getItems().setAll(disponibles);
        } catch (Exception e) {
            erreur("Erreur de chargement", e);
        }
    }

    /** Modules de la formation de l'étudiant auxquels il n'est pas encore inscrit. */
    private List<Module> modulesDisponibles(Long formationId) throws Exception {
        Set<Long> dejaInscrits = inscrits.stream().map(Module::getId).collect(Collectors.toSet());
        return modulesDeLaFormation(formationId).stream()
                .filter(m -> !dejaInscrits.contains(m.getId()))
                .collect(Collectors.toList());
    }

    /** Parcourt formation > niveaux > semestres > UE > modules (même chemin que ModuleController). */
    private List<Module> modulesDeLaFormation(Long formationId) throws Exception {
        List<Module> tous = new ArrayList<>();
        for (Niveau n : formationService.getNiveauxParFormation(formationId)) {
            for (Semestre s : formationService.getSemestresParNiveau(n.getId())) {
                for (UniteEnseignement u : formationService.getUEsParSemestre(s.getId())) {
                    tous.addAll(moduleService.getModulesParUE(u.getId()));
                }
            }
        }
        return tous;
    }

    // 5. Chargement des données : responsable
    private void chargerFormationsAdmin() {
        try {
            cmbFormationAdmin.getItems().setAll(formationService.listerFormations());
        } catch (Exception e) {
            erreur("Erreur de chargement", e);
        }
    }

    private void chargerDemandes() {
        try {
            Map<Long, Module> modules = tousLesModules();
            List<LigneDemande> lignes = new ArrayList<>();
            for (DemandeModificationChoix d : inscriptionService.getDemandesEnAttente()) {
                lignes.add(new LigneDemande(
                        d.getId(),
                        nomEtudiant(d.getEtudiantId()),
                        codeModule(modules, d.getAncienModuleId()),
                        codeModule(modules, d.getNouveauModuleId()),
                        String.valueOf(d.getDateDemande()),
                        d.getMotif()));
            }
            demandes.setAll(lignes);
        } catch (Exception e) {
            erreur("Erreur de chargement", e);
        }
    }

    private Map<Long, Module> tousLesModules() throws Exception {
        Map<Long, Module> modules = new HashMap<>();
        for (Formation f : formationService.listerFormations()) {
            for (Module m : modulesDeLaFormation(f.getId())) {
                modules.put(m.getId(), m);
            }
        }
        return modules;
    }

    private String codeModule(Map<Long, Module> modules, Long moduleId) {
        Module m = modules.get(moduleId);
        return m == null ? "#" + moduleId : m.getCode() + " - " + m.getIntitule();
    }

    private String nomEtudiant(Long etudiantId) {
        return authService.getUtilisateurParId(etudiantId)
                .map(Utilisateur::getNomComplet)
                .orElse("Étudiant #" + etudiantId);
    }

    // 6. Gestionnaires d'événements : étudiant
    @FXML
    private void handleActualiser() {
        chargerEtudiant();
    }

    @FXML
    private void handleInscrire() {
        Long etudiantId = idEtudiant();
        if (etudiantId == null) return;
        List<Long> ids = tblModulesDisponibles.getSelectionModel().getSelectedItems().stream()
                .map(Module::getId)
                .collect(Collectors.toList());
        if (ids.isEmpty()) {
            AlertHelper.showWarning("Sélection requise",
                    "Veuillez sélectionner au moins un module (Ctrl + clic pour en choisir plusieurs).");
            return;
        }
        try {
            inscriptionService.soumettreInscriptionPedagogique(etudiantId, ids, texte(txtAnnee));
            chargerEtudiant();
            AlertHelper.showSuccess("Inscription confirmée", ids.size() + " module(s) ajouté(s) à votre inscription.");
        } catch (Exception e) {
            erreur("Inscription refusée", e);
        }
    }

    @FXML
    private void handleDemanderModification() {
        Long etudiantId = idEtudiant();
        if (etudiantId == null) return;
        Module ancien = cmbAncienModule.getValue();
        Module nouveau = cmbNouveauModule.getValue();
        String motif = txtMotif.getText() == null ? "" : txtMotif.getText().trim();
        if (ancien == null || nouveau == null || motif.isEmpty()) {
            AlertHelper.showWarning("Champs requis",
                    "Choisissez le module à remplacer, le nouveau module, et indiquez un motif.");
            return;
        }
        try {
            inscriptionService.demanderModificationChoix(etudiantId, ancien.getId(), nouveau.getId(), motif);
            cmbAncienModule.setValue(null);
            cmbNouveauModule.setValue(null);
            txtMotif.clear();
            AlertHelper.showSuccess("Demande envoyée", "Le responsable va traiter votre demande.");
        } catch (Exception e) {
            erreur("Demande refusée", e);
        }
    }

    // 7. Gestionnaires d'événements : responsable
    @FXML
    private void handleAccepter() {
        traiterSelection(StatutDemande.ACCEPTEE, "accepter");
    }

    @FXML
    private void handleRefuser() {
        traiterSelection(StatutDemande.REFUSEE, "refuser");
    }

    @FXML
    private void handleActualiserDemandes() {
        chargerDemandes();
    }

    private void traiterSelection(StatutDemande decision, String verbe) {
        if (!SessionManager.getInstance().isResponsable()) {
            AlertHelper.showWarning("Accès refusé", "Seul le responsable peut traiter les demandes.");
            return;
        }
        LigneDemande ligne = tblDemandes.getSelectionModel().getSelectedItem();
        if (ligne == null) {
            AlertHelper.showWarning("Sélection requise", "Veuillez sélectionner une demande.");
            return;
        }
        if (AlertHelper.showConfirmation("Traiter la demande",
                "Voulez-vous " + verbe + " la demande de " + ligne.etudiant + " ?")) {
            try {
                inscriptionService.traiterDemandeModification(ligne.id, decision);
                chargerDemandes();
                AlertHelper.showSuccess("Succès", "Demande traitée : l'étudiant a été notifié.");
            } catch (Exception e) {
                erreur("Traitement impossible", e);
            }
        }
    }

    @FXML
    private void handleEnregistrerAdmin() {
        if (!SessionManager.getInstance().isResponsable()) {
            AlertHelper.showWarning("Accès refusé", "Seul le responsable peut enregistrer une inscription administrative.");
            return;
        }
        Long etudiantId = lireLong(txtEtudiantIdAdmin, "L'identifiant de l'étudiant");
        if (etudiantId == null) return;
        Integer niveau = lireEntier(txtNiveauAdmin, "Le niveau");
        if (niveau == null) return;
        Formation formation = cmbFormationAdmin.getValue();
        TypeMouvement mouvement = cmbMouvementAdmin.getValue();
        String annee = texte(txtAnneeAdmin);
        if (formation == null || mouvement == null || annee.isEmpty()) {
            AlertHelper.showWarning("Champs requis",
                    "La formation, l'année (ex. 2026-2027) et le type de mouvement sont obligatoires.");
            return;
        }
        try {
            inscriptionService.enregistrerInscriptionAdmin(
                    new InscriptionAdministrative(etudiantId, formation.getId(), annee, niveau, mouvement));
            txtEtudiantIdAdmin.clear();
            txtNiveauAdmin.clear();
            cmbFormationAdmin.setValue(null);
            cmbMouvementAdmin.setValue(null);
            AlertHelper.showSuccess("Succès", "Inscription administrative enregistrée.");
        } catch (Exception e) {
            erreur("Enregistrement impossible", e);
        }
    }

    // 8. Utilitaires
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

    private Long lireLong(TextField champ, String nom) {
        try {
            return Long.valueOf(texte(champ));
        } catch (NumberFormatException e) {
            AlertHelper.showWarning("Valeur invalide", nom + " doit être un nombre entier.");
            return null;
        }
    }

    /** Affiche le vrai message, même si le proxy d'audit a enveloppé l'exception. */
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
