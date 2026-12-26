package jcompus.controller;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Popup;
import jcompus.model.Utilisateur;
import jcompus.model.enums.RoleType;
import jcompus.ui.AlertHelper;
import jcompus.ui.SessionManager;
import jcompus.ui.ViewManager;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

import jcompus.model.Notification;
import jcompus.service.UtilisateurService;
import jcompus.ui.ServiceLocator;

public class MainLayoutController implements Initializable {

    private final UtilisateurService utilisateurService = ServiceLocator.getUtilisateurService();
    private static final double SIDEBAR_OPEN_WIDTH = 240;
    private static final double SIDEBAR_CLOSED_WIDTH = 68;

    @FXML private VBox sidebar;
    @FXML private VBox brandBox;
    @FXML private Label lblNavSection;
    @FXML private Button btnToggleSidebar;

    @FXML private Button btnNavDashboard;
    @FXML private Button btnNavAssiduite;
    @FXML private Button btnNavPlanning;
    @FXML private Button btnNavComptes;
    @FXML private Button btnNavInscriptions;
    @FXML private Button btnNavFormations;
    @FXML private Button btnNavEvaluations;

    @FXML private Label lblWelcome;
    @FXML private Label lblPageTitle;
    @FXML private Button btnNotifications;
    @FXML private Label lblNotifBadge;
    @FXML private Button btnProfile;
    @FXML private StackPane contentArea;

    private boolean sidebarOpen = true;
    private Button[] navButtons;
    private String[] navLabels;

    private Popup profilePopup;
    private Popup notificationsPopup;

    @FXML private Button btnNavModules;
    @FXML private Button btnNavSupports;

    private static MainLayoutController instance;

    public static MainLayoutController getInstance() {
        return instance;
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        instance = this;
        ViewManager.setMainContentArea(contentArea);

        navButtons = new Button[]{
                btnNavDashboard, btnNavAssiduite, btnNavPlanning,
                btnNavComptes, btnNavInscriptions, btnNavFormations, btnNavEvaluations
        };
        navLabels = new String[]{
                "Tableau de bord", "Assiduité & Absences", "Planning & Salles",
                "Comptes & Droits", "Inscriptions", "Formations & Modules", "Évaluations & Notes"
        };

        configurerTooltips();
        afficherInfosUtilisateur();
        appliquerPermissionsMenu();
        actualiserNotifications();
    }

    private void configurerTooltips() {
        for (int i = 0; i < navButtons.length; i++) {
            navButtons[i].setTooltip(new Tooltip(navLabels[i]));
        }
        btnToggleSidebar.setTooltip(new Tooltip("Ouvrir / Fermer le menu"));
        btnNotifications.setTooltip(new Tooltip("Notifications"));
        btnProfile.setTooltip(new Tooltip("Profil & Déconnexion"));
    }

    private void afficherInfosUtilisateur() {
        SessionManager session = SessionManager.getInstance();
        Utilisateur user = session.getUtilisateurConnecte();

        if (user != null) {
            String prenom = user.getPrenom() != null ? user.getPrenom().trim() : "";
            String nom = user.getNom() != null ? user.getNom().trim() : "";

            String salutation = !prenom.isEmpty() ? prenom : (!nom.isEmpty() ? nom : "Utilisateur");
            lblWelcome.setText("Bonjour, " + salutation);

            String initiales = "";
            if (!prenom.isEmpty()) initiales += Character.toUpperCase(prenom.charAt(0));
            if (!nom.isEmpty()) initiales += Character.toUpperCase(nom.charAt(0));
            btnProfile.setText(initiales.isEmpty() ? "U" : initiales);
        } else {
            lblWelcome.setText("Bonjour");
            btnProfile.setText("?");
        }
    }

    private void appliquerPermissionsMenu() {
        SessionManager session = SessionManager.getInstance();
        boolean isAdmin = session.isAdmin();
        boolean isResponsable = session.isResponsable();
        boolean isEnseignant = session.isEnseignant();
        boolean isEtudiant = session.isEtudiant();

        // Tableau de bord visible pour Admin, Enseignant et Étudiant
        setVisibleAndManaged(btnNavDashboard, isAdmin || isEnseignant || isEtudiant);

        // Admin : Comptes & Droits
        setVisibleAndManaged(btnNavComptes, isAdmin);

        // Modules académiques
        boolean accesAcademique = isEtudiant || isEnseignant || isResponsable;
        setVisibleAndManaged(btnNavAssiduite, accesAcademique);
        setVisibleAndManaged(btnNavPlanning, accesAcademique);
        setVisibleAndManaged(btnNavEvaluations, accesAcademique);

        // Inscriptions, Formations, Modules & Supports
        setVisibleAndManaged(btnNavInscriptions, isEtudiant || isResponsable);
        setVisibleAndManaged(btnNavFormations, isResponsable);
        setVisibleAndManaged(btnNavModules, isResponsable );
        setVisibleAndManaged(btnNavSupports, accesAcademique);
        setVisibleAndManaged(btnNavDashboard, true);
        setActiveButton(btnNavDashboard);
        handleNavDashboard();

        // Redirection automatique vers le bon tableau de bord au démarrage
        if (isAdmin || isEnseignant || isEtudiant) {
            setActiveButton(btnNavDashboard);
            handleNavDashboard();
        }
    }

    private void setVisibleAndManaged(Button button, boolean visible) {
        button.setVisible(visible);
        button.setManaged(visible);
    }

    private void setActiveButton(Button active) {
        for (Button btn : navButtons) {
            btn.getStyleClass().remove("sidebar-btn-active");
        }
        if (active != null && !active.getStyleClass().contains("sidebar-btn-active")) {
            active.getStyleClass().add("sidebar-btn-active");
        }
    }

    // ===================== Sidebar Open / Close =====================

    @FXML
    private void handleToggleSidebar() {
        sidebarOpen = !sidebarOpen;
        double width = sidebarOpen ? SIDEBAR_OPEN_WIDTH : SIDEBAR_CLOSED_WIDTH;
        sidebar.setPrefWidth(width);
        sidebar.setMaxWidth(width);

        brandBox.setVisible(sidebarOpen);
        brandBox.setManaged(sidebarOpen);
        lblNavSection.setVisible(sidebarOpen);
        lblNavSection.setManaged(sidebarOpen);

        for (int i = 0; i < navButtons.length; i++) {
            Button btn = navButtons[i];
            btn.setText(sidebarOpen ? navLabels[i] : "");
            btn.setAlignment(sidebarOpen ? Pos.CENTER_LEFT : Pos.CENTER);
        }
    }

    // ===================== Popups TopBar =====================

    @FXML
    private void handleToggleProfile() {
        if (profilePopup != null && profilePopup.isShowing()) {
            profilePopup.hide();
            return;
        }
        if (notificationsPopup != null && notificationsPopup.isShowing()) {
            notificationsPopup.hide();
        }

        profilePopup = new Popup();
        profilePopup.setAutoHide(true);

        VBox card = new VBox(10);
        card.setStyle(
                "-fx-background-color: #FFFFFF;" +
                        "-fx-background-radius: 12;" +
                        "-fx-border-color: #E2E8F0;" +
                        "-fx-border-width: 1;" +
                        "-fx-border-radius: 12;" +
                        "-fx-padding: 14 16 14 16;" +
                        "-fx-effect: dropshadow(gaussian, rgba(15, 33, 55, 0.18), 20, 0, 0, 6);"
        );
        card.setPrefWidth(220);

        SessionManager session = SessionManager.getInstance();
        Utilisateur user = session.getUtilisateurConnecte();
        RoleType role = session.getRole();

        String nomComplet = user != null
                ? ((user.getPrenom() != null ? user.getPrenom() + " " : "")
                + (user.getNom() != null ? user.getNom() : user.getEmail())).trim()
                : "Non connecté";

        Label lblNom = new Label(nomComplet);
        lblNom.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #0F172A;");

        Label lblRole = new Label(role != null ? role.name() : "INCONNU");
        lblRole.setStyle(
                "-fx-background-color: #EAF0F7;" +
                        "-fx-text-fill: #1B3E6B;" +
                        "-fx-font-size: 11px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-padding: 4 10;" +
                        "-fx-background-radius: 10;"
        );

        Button btnLogout = new Button("Déconnexion");
        btnLogout.setMaxWidth(Double.MAX_VALUE);
        btnLogout.setAlignment(Pos.CENTER_LEFT);
        btnLogout.setStyle(
                "-fx-background-color: #FEF2F2;" +
                        "-fx-text-fill: #B91C1C;" +
                        "-fx-font-size: 12.5px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-padding: 8 14;" +
                        "-fx-background-radius: 8;" +
                        "-fx-border-color: #FECACA;" +
                        "-fx-border-width: 1;" +
                        "-fx-border-radius: 8;" +
                        "-fx-cursor: hand;"
        );
        btnLogout.setOnAction(e -> {
            profilePopup.hide();
            handleDeconnexion();
        });

        card.getChildren().addAll(lblNom, lblRole, new Separator(), btnLogout);
        profilePopup.getContent().add(card);

        Bounds bounds = btnProfile.localToScreen(btnProfile.getBoundsInLocal());
        profilePopup.show(btnProfile, bounds.getMaxX() - 220, bounds.getMaxY() + 8);
    }

    @FXML
    private void handleToggleNotifications() {
        if (notificationsPopup != null && notificationsPopup.isShowing()) {
            notificationsPopup.hide();
            return;
        }
        if (profilePopup != null && profilePopup.isShowing()) {
            profilePopup.hide();
        }

        notificationsPopup = new Popup();
        notificationsPopup.setAutoHide(true);

        VBox card = new VBox(10);

        card.setStyle(
                "-fx-background-color: #FFFFFF;" +
                        "-fx-background-radius: 12;" +
                        "-fx-border-color: #E2E8F0;" +
                        "-fx-border-width: 1;" +
                        "-fx-border-radius: 12;" +
                        "-fx-padding: 14 16 14 16;" +
                        "-fx-effect: dropshadow(gaussian, rgba(15, 33, 55, 0.18), 20, 0, 0, 6);"
        );
        card.setPrefWidth(310);

        // En-tête de la popup
        HBox header = new HBox(8);
        header.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label("Notifications");
        title.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #0F172A;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, javafx.scene.layout.Priority.ALWAYS);

        List<Notification> notifs = chargerNotificationsNonLues();

        header.getChildren().addAll(title, spacer);

        // Bouton "Tout lire" uniquement s'il y a des notifications non lues
        if (!notifs.isEmpty()) {
            Button btnToutLire = new Button("Tout lire");
            btnToutLire.setStyle("-fx-background-color: transparent; -fx-text-fill: #154D8C; "
                    + "-fx-font-size: 11px; -fx-font-weight: bold; -fx-padding: 2 4 2 4; -fx-cursor: hand;");
            btnToutLire.setOnAction(e -> {
                for (Notification n : notifs) {
                    try {
                        utilisateurService.marquerNotificationLue(n.getId());
                    } catch (Exception ignored) {}
                }
                actualiserNotifications();
                notificationsPopup.hide();
            });
            header.getChildren().add(btnToutLire);
        }

        // Liste des notifications
        VBox listBox = new VBox(6);
        if (notifs.isEmpty()) {
            Label empty = new Label("Aucune nouvelle notification.");
            empty.getStyleClass().add("page-subtitle");
            empty.setPadding(new Insets(8, 0, 8, 0));
            listBox.getChildren().add(empty);
        } else {
            for (Notification notif : notifs) {
                HBox row = new HBox(8);
                row.setAlignment(Pos.CENTER_LEFT);
                row.setPadding(new Insets(8, 10, 8, 10));
                row.setStyle("-fx-background-color: #F8FAFC; -fx-background-radius: 6; -fx-cursor: hand;");

                Label msg = new Label(notif.getMessage());
                msg.setWrapText(true);
                msg.setStyle("-fx-text-fill: #334155; -fx-font-size: 12px;");
                HBox.setHgrow(msg, javafx.scene.layout.Priority.ALWAYS);

                row.getChildren().add(msg);

                // Clic sur une notification : la marquer comme lue + rafraîchir le badge
                row.setOnMouseClicked(e -> {
                    try {
                        utilisateurService.marquerNotificationLue(notif.getId());
                        actualiserNotifications();
                        listBox.getChildren().remove(row);
                        if (listBox.getChildren().isEmpty()) {
                            notificationsPopup.hide();
                        }
                    } catch (Exception ex) {
                        AlertHelper.showError("Notifications",
                                "Impossible de marquer la notification comme lue : " + ex.getMessage());
                    }
                });

                listBox.getChildren().add(row);
            }
        }

        card.getChildren().addAll(header, new Separator(), listBox);
        notificationsPopup.getContent().add(card);

        Bounds bounds = btnNotifications.localToScreen(btnNotifications.getBoundsInLocal());
        notificationsPopup.show(btnNotifications, bounds.getMaxX() - 310, bounds.getMaxY() + 8);
    }
    /**
     * Point de branchement vers le NotificationService.
     * Envoie-moi son nom + ses méthodes et je remplace cette liste vide immédiatement.
     */
    private List<Notification> chargerNotificationsNonLues() {
        Utilisateur user = SessionManager.getInstance().getUtilisateurConnecte();
        if (user == null || user.getId() == null) {
            return List.of();
        }
        try {
            return utilisateurService.getNotificationsUtilisateur(user.getId()).stream()
                    .filter(n -> !n.isLue())
                    .toList();
        } catch (Exception e) {
            return List.of();
        }
    }

    private void actualiserNotifications() {
        majBadgeNotifications(chargerNotificationsNonLues().size());
    }

    public void majBadgeNotifications(int nbNonLues) {
        lblNotifBadge.setText(nbNonLues > 9 ? "9+" : String.valueOf(nbNonLues));
        lblNotifBadge.setVisible(nbNonLues > 0);
        lblNotifBadge.setManaged(nbNonLues > 0);
    }

    // ===================== Navigation =====================

    private void loadCenterView(String fxmlPath, String title, Button activeBtn) {
        try {
            ViewManager.loadView(fxmlPath);
            lblPageTitle.setText(title);
            setActiveButton(activeBtn);
        } catch (Exception e) {
            AlertHelper.showError("Erreur de navigation",
                    "Impossible de charger la vue : " + fxmlPath + "\n" + e.getMessage());
        }
    }

    @FXML
    private void handleNavDashboard() {
        SessionManager session = SessionManager.getInstance();

        if (session.isResponsable()) {
            loadCenterView("/fxml/ResponsableDashboardView.fxml", "Tableau de bord Responsable", btnNavDashboard);
        } else if (session.isEnseignant()) {
            loadCenterView("/fxml/EnseignantDashboardView.fxml", "Tableau de bord Enseignant", btnNavDashboard);
        } else if (session.isEtudiant()) {
            loadCenterView("/fxml/EtudiantDashboardView.fxml", "Tableau de bord Étudiant", btnNavDashboard);
        } else {
            loadCenterView("/fxml/AdminDashboardView.fxml", "Tableau de bord", btnNavDashboard);
        }
    }

    @FXML
    public void handleNavAssiduite() {
        loadCenterView("/fxml/AssiduiteView.fxml", "Assiduité & Absences", btnNavAssiduite);
    }

    @FXML
    private void handleNavPlanning() {
        loadCenterView("/fxml/PlanningView.fxml", "Planning & Salles", btnNavPlanning);
    }

    @FXML
    private void handleNavComptes() {
        loadCenterView("/fxml/ComptesView.fxml", "Comptes & Droits", btnNavComptes);
    }

    @FXML
    private void handleNavInscriptions() {
        loadCenterView("/fxml/InscriptionsView.fxml", "Inscriptions", btnNavInscriptions);
    }

    @FXML
    public void handleNavFormations() {
        loadCenterView("/fxml/FormationView.fxml", "Formations & Modules", btnNavFormations);
    }

    @FXML
    public void handleNavEvaluations() {
        loadCenterView("/fxml/EvaluationsView.fxml", "Évaluations & Notes", btnNavEvaluations);
    }

    private void handleDeconnexion() {
        if (AlertHelper.showConfirmation("Déconnexion", "Voulez-vous vraiment vous déconnecter ?")) {
            SessionManager.getInstance().deconnecter();
            ViewManager.switchScene("/fxml/LoginView.fxml", "JCOMPUS — Connexion");
        }
    }

    @FXML
    private void handleNavModules() {
        loadCenterView("/fxml/ModuleView.fxml", "Modules & Groupes", btnNavModules);
    }

    @FXML
    private void handleNavSupports() {
        loadCenterView("/fxml/SupportCoursView.fxml", "Supports de cours", btnNavSupports);
    }
}