package jcompus.controller;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import jcompus.exception.JcompusException;
import jcompus.model.Administrateur;
import jcompus.model.Enseignant;
import jcompus.model.Etudiant;
import jcompus.model.Responsable;
import jcompus.model.Role;
import jcompus.model.Utilisateur;
import jcompus.model.enums.RoleType;
import jcompus.model.enums.StatutParcours;
import jcompus.service.UtilisateurService;
import jcompus.ui.AlertHelper;
import jcompus.ui.ServiceLocator;
import jcompus.ui.SessionManager;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.UndeclaredThrowableException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

/**
 * Écran « Comptes & Droits » (Administrateur) : gestion des comptes, des rôles et des permissions.
 * Service utilisé : UtilisateurService (Membre 1).
 *
 * fx:id à prévoir dans ComptesView.fxml :
 *
 * Onglet Utilisateurs :
 * - cmbFiltreRole, btnActualiser, lblTotalUtilisateurs
 * - tblUtilisateurs : colUserId, colUserNom, colUserPrenom, colUserEmail, colUserRole, colUserEtat
 * - cmbNouveauRole, btnChangerRole, btnDesactiver
 * - cmbTypeCompte, txtNom, txtPrenom, txtEmail, pwdMotDePasse, lblDetail, txtDetail, btnCreerCompte
 *
 * Onglet Rôles et permissions :
 * - tblRoles : colRoleId, colRoleNom, colRoleNbPermissions
 * - lstPermissions, txtPermission, btnAjouterPermission, btnRetirerPermission
 *
 * onAction à prévoir :
 * - #handleFiltrer, #handleActualiser, #handleCreerCompte, #handleChangerRole, #handleDesactiver
 * - #handleAjouterPermission, #handleRetirerPermission
 *
 * Droits : réservé à l'ADMIN. Les services ne vérifient aucun droit : le contrôle est fait ici.
 */
public class ComptesController implements Initializable {

    // 1. Composants FXML : onglet Utilisateurs
    @FXML private ComboBox<RoleType> cmbFiltreRole;
    @FXML private Button btnActualiser;
    @FXML private Label lblTotalUtilisateurs;
    @FXML private TableView<Utilisateur> tblUtilisateurs;
    @FXML private TableColumn<Utilisateur, Long> colUserId;
    @FXML private TableColumn<Utilisateur, String> colUserNom, colUserPrenom, colUserEmail, colUserRole, colUserEtat;
    @FXML private ComboBox<RoleType> cmbNouveauRole;
    @FXML private Button btnChangerRole, btnDesactiver;
    @FXML private Button btnActiver;
    @FXML private ComboBox<RoleType> cmbTypeCompte;
    @FXML private TextField txtNom, txtPrenom, txtEmail, txtDetail;
    @FXML private PasswordField pwdMotDePasse;
    @FXML private Label lblDetail;
    @FXML private Button btnCreerCompte;

    // Onglet Rôles et permissions
    @FXML private TableView<Role> tblRoles;
    @FXML private TableColumn<Role, Long> colRoleId;
    @FXML private TableColumn<Role, String> colRoleNom, colRoleNbPermissions;
    @FXML private ListView<String> lstPermissions;
    @FXML private TextField txtPermission;
    @FXML private Button btnAjouterPermission, btnRetirerPermission;

    // 2. Service (via ServiceLocator) et listes observables
    private final UtilisateurService utilisateurService = ServiceLocator.getUtilisateurService();
    private final ObservableList<Utilisateur> utilisateurs = FXCollections.observableArrayList();
    private final ObservableList<Role> roles = FXCollections.observableArrayList();

    // 3. Initialisation
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupCombos();
        setupTables();
        applyPermissions();
        chargerUtilisateurs();
        chargerRoles(null);
    }

    private void setupCombos() {
        cmbFiltreRole.setItems(FXCollections.observableArrayList(RoleType.values()));
        cmbNouveauRole.setItems(FXCollections.observableArrayList(RoleType.values()));
        cmbTypeCompte.setItems(FXCollections.observableArrayList(RoleType.values()));
        // Le champ « détail » change selon le type de compte choisi
        cmbTypeCompte.valueProperty().addListener((obs, ancien, type) -> majChampDetail(type));
        majChampDetail(null);
    }

    private void setupTables() {
        colUserId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colUserNom.setCellValueFactory(new PropertyValueFactory<>("nom"));
        colUserPrenom.setCellValueFactory(new PropertyValueFactory<>("prenom"));
        colUserEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colUserRole.setCellValueFactory(cd -> new ReadOnlyStringWrapper(libelleRole(cd.getValue())));
        colUserEtat.setCellValueFactory(cd ->
                new ReadOnlyStringWrapper(cd.getValue().isActif() ? "Actif" : "Désactivé"));
        tblUtilisateurs.setItems(utilisateurs);

        colRoleId.setCellValueFactory(cd -> new ReadOnlyObjectWrapper<>(cd.getValue().getIdRole()));
        colRoleNom.setCellValueFactory(cd ->
                new ReadOnlyStringWrapper(cd.getValue().getNom() == null ? "" : cd.getValue().getNom().name()));
        colRoleNbPermissions.setCellValueFactory(cd ->
                new ReadOnlyStringWrapper(String.valueOf(cd.getValue().getPermissions().size())));
        tblRoles.setItems(roles);
        tblRoles.getSelectionModel().selectedItemProperty()
                .addListener((obs, ancien, role) -> afficherPermissions(role));
    }

    private void applyPermissions() {
        boolean canEdit = peutModifier();
        Node[] actions = {btnCreerCompte, btnChangerRole, btnDesactiver,
                btnAjouterPermission, btnRetirerPermission};
        for (Node n : actions) {
            n.setVisible(canEdit);
            n.setManaged(canEdit);
        }
    }

    // 4. Chargement des données
    private void chargerUtilisateurs() {
        try {
            RoleType filtre = cmbFiltreRole.getValue();
            List<Utilisateur> resultat = new ArrayList<>();
            if (filtre != null) {
                resultat.addAll(utilisateurService.listerParRole(filtre));
            } else {
                for (RoleType type : RoleType.values()) {
                    resultat.addAll(utilisateurService.listerParRole(type));
                }
            }
            utilisateurs.setAll(resultat);
            lblTotalUtilisateurs.setText(resultat.size() + " utilisateur(s)");
        } catch (Exception e) {
            erreur("Erreur de chargement", e);
        }
    }

    /** Recharge les rôles et resélectionne celui dont l'identifiant est donné (ou aucun si null). */
    private void chargerRoles(Long idASelectionner) {
        try {
            roles.setAll(utilisateurService.listerRoles());
            if (idASelectionner != null) {
                for (Role r : roles) {
                    if (idASelectionner.equals(r.getIdRole())) {
                        tblRoles.getSelectionModel().select(r);
                        break;
                    }
                }
            }
        } catch (Exception e) {
            erreur("Erreur de chargement", e);
        }
    }

    private void afficherPermissions(Role role) {
        if (role == null) {
            lstPermissions.getItems().clear();
            return;
        }
        lstPermissions.getItems().setAll(role.getPermissions().stream().sorted().collect(Collectors.toList()));
    }

    // 5. Gestionnaires d'événements : utilisateurs
    @FXML
    private void handleFiltrer() {
        chargerUtilisateurs();
    }

    @FXML
    private void handleActualiser() {
        cmbFiltreRole.setValue(null);
        chargerUtilisateurs();
        Role selection = tblRoles.getSelectionModel().getSelectedItem();
        chargerRoles(selection == null ? null : selection.getIdRole());
    }

    @FXML
    private void handleCreerCompte() {
        if (!verifierDroit()) return;
        RoleType type = cmbTypeCompte.getValue();
        String nom = texte(txtNom);
        String prenom = texte(txtPrenom);
        String email = texte(txtEmail);
        String motDePasse = pwdMotDePasse.getText() == null ? "" : pwdMotDePasse.getText();
        if (type == null || nom.isEmpty() || prenom.isEmpty() || email.isEmpty() || motDePasse.isEmpty()) {
            AlertHelper.showWarning("Champs requis",
                    "Le type de compte, le nom, le prénom, l'email et le mot de passe sont obligatoires.");
            return;
        }
        Utilisateur nouveau = construireUtilisateur(type, nom, prenom, email, texte(txtDetail));
        if (nouveau == null) return;
        try {
            utilisateurService.creerCompte(nouveau, motDePasse);
            chargerUtilisateurs();
            viderFormulaireCompte();
            AlertHelper.showSuccess("Succès", "Compte créé pour " + prenom + " " + nom + ".");
        } catch (Exception e) {
            erreur("Création impossible", e);
        }
    }

    @FXML
    private void handleChangerRole() {
        if (!verifierDroit()) return;
        Utilisateur selection = tblUtilisateurs.getSelectionModel().getSelectedItem();
        if (selection == null) {
            AlertHelper.showWarning("Sélection requise", "Veuillez sélectionner un utilisateur.");
            return;
        }
        RoleType nouveauRole = cmbNouveauRole.getValue();
        if (nouveauRole == null) {
            AlertHelper.showWarning("Sélection requise", "Veuillez choisir le nouveau rôle.");
            return;
        }
        if (AlertHelper.showConfirmation("Changer le rôle",
                "Donner le rôle " + nouveauRole + " à " + selection.getNomComplet() + " ?")) {
            try {
                utilisateurService.attribuerRole(selection.getId(), nouveauRole);
                chargerUtilisateurs();
                AlertHelper.showSuccess("Succès", "Rôle modifié.");
            } catch (Exception e) {
                erreur("Changement de rôle impossible", e);
            }
        }
    }


    @FXML
    private void handleActiver() {
        Utilisateur selectionne = tblUtilisateurs.getSelectionModel().getSelectedItem();
        if (selectionne == null) {
            AlertHelper.showError("Aucune sélection", "Veuillez sélectionner un utilisateur dans le tableau.");
            return;
        }

        try {
            utilisateurService.activerCompte(selectionne.getId()); // adapte le nom si différent dans UtilisateurService
            AlertHelper.showSuccess("Compte activé", "Le compte de " + selectionne.getEmail() + " est maintenant actif.");
            handleActualiser();
        } catch (JcompusException e) {
            AlertHelper.showError("Erreur", e.getMessage());
        }
    }

    @FXML
    private void handleDesactiver() {
        if (!verifierDroit()) return;
        Utilisateur selection = tblUtilisateurs.getSelectionModel().getSelectedItem();
        if (selection == null) {
            AlertHelper.showWarning("Sélection requise", "Veuillez sélectionner un utilisateur.");
            return;
        }
        Utilisateur connecte = SessionManager.getInstance().getUtilisateurConnecte();
        if (connecte != null && selection.getId().equals(connecte.getId())) {
            AlertHelper.showWarning("Action impossible", "Vous ne pouvez pas désactiver votre propre compte.");
            return;
        }
        if (!selection.isActif()) {
            AlertHelper.showWarning("Déjà désactivé", "Ce compte est déjà désactivé.");
            return;
        }
        if (AlertHelper.showConfirmation("Désactiver le compte",
                "Voulez-vous vraiment désactiver le compte de " + selection.getNomComplet() + " ?")) {
            try {
                utilisateurService.desactiverCompte(selection.getId());
                chargerUtilisateurs();
                AlertHelper.showSuccess("Succès", "Compte désactivé.");
            } catch (Exception e) {
                erreur("Désactivation impossible", e);
            }
        }
    }

    // 6. Gestionnaires d'événements : rôles et permissions
    @FXML
    private void handleAjouterPermission() {
        if (!verifierDroit()) return;
        Role role = tblRoles.getSelectionModel().getSelectedItem();
        if (role == null) {
            AlertHelper.showWarning("Sélection requise", "Veuillez sélectionner un rôle.");
            return;
        }
        String permission = texte(txtPermission);
        if (permission.isEmpty()) {
            AlertHelper.showWarning("Champ requis", "Veuillez saisir la permission (ex. GESTION_COMPTES).");
            return;
        }
        try {
            utilisateurService.ajouterPermission(role.getIdRole(), permission);
            chargerRoles(role.getIdRole());
            txtPermission.clear();
            AlertHelper.showSuccess("Succès", "Permission ajoutée au rôle " + role.getNom() + ".");
        } catch (Exception e) {
            erreur("Ajout impossible", e);
        }
    }

    @FXML
    private void handleRetirerPermission() {
        if (!verifierDroit()) return;
        Role role = tblRoles.getSelectionModel().getSelectedItem();
        String permission = lstPermissions.getSelectionModel().getSelectedItem();
        if (role == null || permission == null) {
            AlertHelper.showWarning("Sélection requise",
                    "Veuillez sélectionner un rôle puis la permission à retirer.");
            return;
        }
        if (AlertHelper.showConfirmation("Retirer la permission",
                "Retirer " + permission + " du rôle " + role.getNom() + " ?")) {
            try {
                utilisateurService.retirerPermission(role.getIdRole(), permission);
                chargerRoles(role.getIdRole());
                AlertHelper.showSuccess("Succès", "Permission retirée.");
            } catch (Exception e) {
                erreur("Retrait impossible", e);
            }
        }
    }

    // 7. Utilitaires
    /** Construit la bonne sous-classe d'Utilisateur ; le service déduit le rôle et hache le mot de passe. */
    private Utilisateur construireUtilisateur(RoleType type, String nom, String prenom, String email, String detail) {
        String valeur = detail.isEmpty() ? null : detail;
        switch (type) {
            case ETUDIANT:
                return new Etudiant(null, nom, prenom, null, null, email, null, null, null, true,
                        valeur, StatutParcours.INSCRIT);
            case ENSEIGNANT:
                return new Enseignant(null, nom, prenom, null, null, email, null, null, null, true,
                        valeur, null, null);
            case RESPONSABLE:
                return new Responsable(null, nom, prenom, null, null, email, null, null, null, true, valeur);
            case ADMIN:
                int niveau = 1;
                if (!detail.isEmpty()) {
                    try {
                        niveau = Integer.parseInt(detail);
                    } catch (NumberFormatException e) {
                        AlertHelper.showWarning("Valeur invalide", "Le niveau d'accès doit être un nombre entier.");
                        return null;
                    }
                }
                return new Administrateur(null, nom, prenom, null, null, email, null, null, null, true, niveau);
            default:
                return null;
        }
    }

    private void majChampDetail(RoleType type) {
        txtDetail.clear();
        if (type == null) {
            lblDetail.setText("Détail");
            return;
        }
        switch (type) {
            case ETUDIANT:
                lblDetail.setText("Numéro étudiant");
                break;
            case ENSEIGNANT:
                lblDetail.setText("Grade");
                break;
            case RESPONSABLE:
                lblDetail.setText("Fonction");
                break;
            case ADMIN:
                lblDetail.setText("Niveau d'accès (nombre)");
                break;
            default:
                lblDetail.setText("Détail");
        }
    }

    private String libelleRole(Utilisateur u) {
        return (u.getRole() == null || u.getRole().getNom() == null) ? "" : u.getRole().getNom().name();
    }

    private void viderFormulaireCompte() {
        cmbTypeCompte.setValue(null);
        txtNom.clear();
        txtPrenom.clear();
        txtEmail.clear();
        pwdMotDePasse.clear();
        txtDetail.clear();
    }

    private boolean peutModifier() {
        return SessionManager.getInstance().isAdmin();
    }

    private boolean verifierDroit() {
        if (peutModifier()) return true;
        AlertHelper.showWarning("Accès refusé", "Seul l'administrateur peut gérer les comptes et les droits.");
        return false;
    }

    private String texte(TextField champ) {
        return champ.getText() == null ? "" : champ.getText().trim();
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

