# Guide des Contrôleurs JavaFX — JCOMPUS

Ce guide définit l'architecture, les conventions de nommage et le socle commun à respecter par toute l'équipe lors de l'implémentation des contrôleurs dans `src/main/java/jcompus/controller/`.

---

## 1. Architecture & Règle d'or MVC

En JavaFX, **un contrôleur ne possède pas d'interface** (contrairement aux DAOs et Services). C'est une classe concrète unique liée à un fichier `.fxml` via `fx:controller`.

**Flux de données obligatoire :**
```text
Vue (.fxml)  ──▶  Contrôleur (jcompus.controller)  ──▶  Service (via ServiceLocator + AuditProxy)  ──▶  DAO  ──▶  PostgreSQL
```

### Ce que le contrôleur DOIT faire vs NE DOIT PAS faire
| ✅ À FAIRE | ❌ À ÉVITER |
| :--- | :--- |
| Lire les champs de saisie (`getText()`, `getValue()`) | Écrire du SQL ou appeler directement un `DAO` |
| Appeler les **Services** dans un `try / catch` | Mettre de la logique métier complexe (calculs, règles) |
| Rafraîchir les tableaux et afficher les alertes via `AlertHelper` | Faire `new XxxServiceImpl()` ou `new XxxDAOImpl()` |
| Vérifier les rôles/permissions via `SessionManager` | Modifier les couleurs ou la mise en page (réservé au `.fxml` / `.css`) |

---

## 2. Les 4 Classes du Socle Commun (`jcompus.ui`)

Pour éviter de répéter le même code dans chaque contrôleur, **4 classes utilitaires** sont déjà prêtes dans le package `jcompus.ui` :

### 1. `SessionManager` (`jcompus.ui.SessionManager`)
* **Rôle :** Garde en mémoire l'objet `Utilisateur` connecté (car `AuthService` est *stateless* et ne stocke pas la session).
* **Utilité :** Évite de repasser l'utilisateur en paramètre entre chaque écran et évite les `NullPointerException` lors des vérifications de rôle.
* **Méthodes principales :**
    * `SessionManager.getInstance().setUtilisateurConnecte(user)` (appelé dans `LoginController`)
    * `SessionManager.getInstance().getUtilisateurConnecte()`
    * `SessionManager.getInstance().isAdmin()` / `isResponsable()` / `isEnseignant()` / `isEtudiant()`
    * `SessionManager.getInstance().getRole()` (retourne `RoleType`)
    * `SessionManager.getInstance().hasPermission("...")`
    * `SessionManager.getInstance().deconnecter()`

### 2. `ServiceLocator` (`jcompus.ui.ServiceLocator`)
* **Rôle :** Point d'entrée unique pour récupérer les instances des Services (déjà enveloppées dans l'`AuditProxyFactory`).
* **Utilité :** Empêche les contrôleurs d'instancier les DAOs ou les Services manuellement.
* **Utilisation :**
  ```java
  private final AuthService authService = ServiceLocator.getAuthService();
  ```

### 3. `AlertHelper` (`jcompus.ui.AlertHelper`)
* **Rôle :** Centralise les boîtes de dialogue JavaFX (`Alert`).
* **Utilité :** Évite de réécrire 10 lignes de `new Alert(...)` dans chaque bloc `catch` ou avant chaque suppression.
* **Méthodes principales :**
    * `AlertHelper.showSuccess(titre, message)`
    * `AlertHelper.showError(titre, message)`
    * `AlertHelper.showWarning(titre, message)`
    * `boolean ok = AlertHelper.showConfirmation(titre, message)`

### 4. `ViewManager` (`jcompus.ui.ViewManager`)
* **Rôle :** Gère le chargement des fichiers `.fxml` et la navigation entre les vues.
* **Utilité :** Permet de changer de fenêtre complète ou de charger une sous-vue dans la zone centrale (équivalent de `<router-outlet>` en Angular) en une seule ligne.
* **Méthodes principales :**
    * `ViewManager.switchScene("/fxml/MainLayout.fxml", "JCOMPUS")` — change toute la fenêtre
    * `ViewManager.loadView("/fxml/AssiduiteView.fxml")` — remplace uniquement le contenu central

---

## 3. Conventions de Nommage

### Fichiers & Classes
* **Package :** `jcompus.controller`
* **Nom de la classe :** `[Module]Controller.java` (ex : `LoginController`, `AssiduiteController`, `PlanningController`).
* **Répartition Git :** Chaque membre crée **uniquement** les contrôleurs liés aux services qu'elle a implémentés → zéro conflit Git.

### Préfixes des composants `@FXML`
Respecter ces préfixes permet de relier rapidement les contrôleurs aux fichiers `.fxml` à l'étape suivante :
* `txt` → `TextField`, `PasswordField`, `TextArea` (ex: `txtNom`, `txtEmail`)
* `cmb` → `ComboBox` (ex: `cmbFiliere`)
* `dp` → `DatePicker` (ex: `dpDateSeance`)
* `btn` → `Button` (ex: `btnAjouter`, `btnSupprimer`)
* `lbl` → `Label` (ex: `lblMessage`, `lblTotal`)
* `tbl` → `TableView` (ex: `tblEtudiants`)
* `col` → `TableColumn` (ex: `colNom`, `colCne`)

### Méthodes d'action (`onAction`)
* Préfixer par **`handle`** : `handleAjouter()`, `handleModifier()`, `handleSupprimer()`, `handleFiltrer()`, `handleLogin()`.

> **Important (étape Contrôleurs avant FXML) :** Listez en commentaire en haut de chaque contrôleur les `fx:id` et les `onAction` utilisés pour éviter toute erreur `NullPointerException` au moment de créer le `.fxml`.

---

## 4. Squelette Standard d'un Contrôleur

Chaque membre peut copier cette structure de base pour son module :

```java
package jcompus.controller;

import jcompus.ui.AlertHelper;
import jcompus.ui.ServiceLocator;
import jcompus.ui.SessionManager;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.net.URL;
import java.util.ResourceBundle;

/**
 * fx:id à prévoir dans [Module]View.fxml :
 * - txtExemple, btnAjouter, btnSupprimer
 * - tblItems, colId, colNom
 *
 * onAction à prévoir :
 * - #handleAjouter, #handleSupprimer
 */
public class ExempleController implements Initializable {

    // 1. Composants FXML
    @FXML private TextField txtExemple;
    @FXML private Button btnAjouter;
    @FXML private Button btnSupprimer;

    @FXML private TableView<Object> tblItems;
    @FXML private TableColumn<Object, Long> colId;
    @FXML private TableColumn<Object, String> colNom;

    // 2. Service (via ServiceLocator) & liste observable
    // private final MonService monService = ServiceLocator.getMonService();
    private final ObservableList<Object> itemsList = FXCollections.observableArrayList();

    // 3. Initialisation (équivalent de ngOnInit en Angular)
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupTable();
        applyPermissions();
        loadData();
    }

    private void setupTable() {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colNom.setCellValueFactory(new PropertyValueFactory<>("nom"));
        tblItems.setItems(itemsList);
    }

    private void applyPermissions() {
        boolean canEdit = SessionManager.getInstance().isAdmin()
                       || SessionManager.getInstance().isResponsable();
        btnAjouter.setVisible(canEdit);
        btnSupprimer.setVisible(canEdit);
    }

    private void loadData() {
        try {
            // itemsList.setAll(monService.getAll());
        } catch (Exception e) {
            AlertHelper.showError("Erreur de chargement", e.getMessage());
        }
    }

    // 4. Gestionnaires d'événements
    @FXML
    private void handleAjouter() {
        try {
            String valeur = txtExemple.getText().trim();
            if (valeur.isEmpty()) {
                AlertHelper.showWarning("Champ requis", "Veuillez saisir une valeur.");
                return;
            }
            // monService.ajouter(...);
            loadData();
            txtExemple.clear();
            AlertHelper.showSuccess("Succès", "Enregistrement ajouté.");
        } catch (Exception e) {
            AlertHelper.showError("Erreur", e.getMessage());
        }
    }

    @FXML
    private void handleSupprimer() {
        Object selected = tblItems.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertHelper.showWarning("Sélection requise", "Veuillez sélectionner un élément.");
            return;
        }
        if (AlertHelper.showConfirmation("Confirmation", "Voulez-vous vraiment supprimer cet élément ?")) {
            try {
                // monService.supprimer(...);
                loadData();
                AlertHelper.showSuccess("Succès", "Élément supprimé.");
            } catch (Exception e) {
                AlertHelper.showError("Erreur", e.getMessage());
            }
        }
    }
}
```