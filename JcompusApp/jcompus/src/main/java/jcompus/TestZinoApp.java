package jcompus;

import javafx.application.Application;
import javafx.stage.Stage;
import jcompus.model.Role;
import jcompus.model.Utilisateur;
import jcompus.model.enums.RoleType;
import jcompus.ui.SessionManager;
import jcompus.ui.ViewManager;

public class TestZinoApp extends Application {

    @Override
    public void start(Stage primaryStage) {
        /*
        Utilisateur fakeUser = new Utilisateur(){};
        fakeUser.setId(1L);
        fakeUser.setNom("Morad");
        fakeUser.setPrenom("Zineb");
        fakeUser.setEmail("zineb@fst-settat.ac.ma");
        // Change to RoleType.ETUDIANT, RoleType.ENSEIGNANT, or RoleType.RESPONSABLE
        Role role = new Role();
        role.setNom(RoleType.ETUDIANT);
        fakeUser.setRole(role);

        SessionManager.getInstance().setUtilisateurConnecte(fakeUser);

        ViewManager.setPrimaryStage(primaryStage);
        primaryStage.setMinWidth(1000);
        primaryStage.setMinHeight(650);
        ViewManager.switchScene("/fxml/MainLayout.fxml", "JCOMPUS — Test UI");
    }

    public static void main(String[] args) {
        launch(args);*/
    }
}