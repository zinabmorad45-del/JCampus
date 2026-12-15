package jcompus.dao;

import jcompus.model.SupportCours;
import jcompus.model.HistoriqueProgramme;
import jcompus.config.DatabaseConfig;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

public class SupportEtHistoriqueTest {
    public static void main(String[] args) {
        System.out.println("--- Test de connexion ---");
        try (Connection conn = DatabaseConfig.getInstance().getConnection()) {
            System.out.println("Connexion réussie");
        } catch (SQLException e) {
            System.err.println("Connexion échouée : " + e.getMessage());
            return;
        }

        SupportCoursDAO scDAO = new SupportCoursDAOImpl();
        HistoriqueProgrammeDAO hpDAO = new HistoriqueProgrammeDAOImpl();

        try {
            System.out.println("\n--- Test Save & Comparaison détaillée (SupportCours) ---");
            SupportCours sc = new SupportCours(null, 1L, 3L, "Titre", "Contenu", "path/file.pdf", LocalDate.now());
            scDAO.save(sc);
            SupportCours luSc = scDAO.findById(sc.getId()).get();

            System.out.println("ID : " + sc.getId() + " / " + luSc.getId() + " : " + (sc.getId().equals(luSc.getId()) ? "OK" : "ECHEC"));
            System.out.println("ModuleId : " + sc.getModuleId() + " / " + luSc.getModuleId() + " : " + (sc.getModuleId().equals(luSc.getModuleId()) ? "OK" : "ECHEC"));
            System.out.println("EnseignantId : " + sc.getEnseignantId() + " / " + luSc.getEnseignantId() + " : " + (sc.getEnseignantId().equals(luSc.getEnseignantId()) ? "OK" : "ECHEC"));
            System.out.println("Titre : " + sc.getTitre() + " / " + luSc.getTitre() + " : " + (sc.getTitre().equals(luSc.getTitre()) ? "OK" : "ECHEC"));
            System.out.println("Contenu : " + sc.getContenu() + " / " + luSc.getContenu() + " : " + (sc.getContenu().equals(luSc.getContenu()) ? "OK" : "ECHEC"));
            System.out.println("Chemin : " + sc.getCheminFichier() + " / " + luSc.getCheminFichier() + " : " + (sc.getCheminFichier().equals(luSc.getCheminFichier()) ? "OK" : "ECHEC"));
            System.out.println("Date : " + sc.getDateImportante() + " / " + luSc.getDateImportante() + " : " + (sc.getDateImportante().equals(luSc.getDateImportante()) ? "OK" : "ECHEC"));

            System.out.println("\n--- Test Save & Comparaison détaillée (HistoriqueProgramme) ---");
            HistoriqueProgramme hp = new HistoriqueProgramme(1L, "2026-2027", "MODULE", "Modification test");
            hpDAO.save(hp);
            HistoriqueProgramme luHp = hpDAO.findById(hp.getId()).get();

            System.out.println("FormationId : " + hp.getFormationId() + " / " + luHp.getFormationId() + " : " + (hp.getFormationId().equals(luHp.getFormationId()) ? "OK" : "ECHEC"));
            System.out.println("Annee : " + hp.getAnneeUniversitaire() + " / " + luHp.getAnneeUniversitaire() + " : " + (hp.getAnneeUniversitaire().equals(luHp.getAnneeUniversitaire()) ? "OK" : "ECHEC"));
            System.out.println("Entite : " + hp.getEntiteModifiee() + " / " + luHp.getEntiteModifiee() + " : " + (hp.getEntiteModifiee().equals(luHp.getEntiteModifiee()) ? "OK" : "ECHEC"));
            System.out.println("Description : " + hp.getDescriptionModif() + " / " + luHp.getDescriptionModif() + " : " + (hp.getDescriptionModif().equals(luHp.getDescriptionModif()) ? "OK" : "ECHEC"));
            // Comparaison avec troncature aux secondes pour éviter écarts de microsecondes entre Java/Postgres
            boolean dateOk = hp.getDateModification().truncatedTo(ChronoUnit.SECONDS).equals(luHp.getDateModification().truncatedTo(ChronoUnit.SECONDS));
            System.out.println("Date : " + hp.getDateModification() + " / " + luHp.getDateModification() + " : " + (dateOk ? "OK" : "ECHEC"));

            System.out.println("\n--- Test findByModule (SupportCours) ---");
            SupportCours sc2 = new SupportCours(null, 1L, 3L, "T2", "C2", "p2", LocalDate.now());
            SupportCours sc3 = new SupportCours(null, 2L, 3L, "T3", "C3", "p3", LocalDate.now());
            scDAO.save(sc2);
            scDAO.save(sc3);
            System.out.println("Module 1 (attendu 2) : " + scDAO.findByModule(1L).size());
            System.out.println("Module 2 (attendu 1) : " + scDAO.findByModule(2L).size());

            System.out.println("\n--- Test findByFormation & findByAnnee (Historique) ---");
            System.out.println("Formation 1 (attendu 1) : " + hpDAO.findByFormation(1L).size());
            System.out.println("Annee 2026-2027 (attendu 1) : " + hpDAO.findByAnnee("2026-2027").size());
            System.out.println("Annee 9999-9999 (attendu 0) : " + hpDAO.findByAnnee("9999-9999").size());

            System.out.println("\n--- Nettoyage ---");
            scDAO.delete(sc.getId());
            scDAO.delete(sc2.getId());
            scDAO.delete(sc3.getId());
            hpDAO.delete(hp.getId());
            System.out.println("Nettoyage effectué.");

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
