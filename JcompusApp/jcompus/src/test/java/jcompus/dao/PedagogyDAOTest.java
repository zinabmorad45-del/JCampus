package jcompus.dao;

import jcompus.model.Formation;
import jcompus.model.Niveau;
import jcompus.model.Semestre;
import jcompus.model.UniteEnseignement;
import jcompus.config.DatabaseConfig;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class PedagogyDAOTest {
    public static void main(String[] args) {
        System.out.println("--- Test de connexion ---");
        try (Connection conn = DatabaseConfig.getInstance().getConnection()) {
            System.out.println("Connexion réussie : " + (conn != null));
        } catch (SQLException e) {
            System.err.println("Connexion échouée : " + e.getMessage());
            return;
        }

        FormationDAO formationDAO = new FormationDAOImpl();
        NiveauDAO niveauDAO = new NiveauDAOImpl();
        SemestreDAO semestreDAO = new SemestreDAOImpl();
        UniteEnseignementDAO ueDAO = new UniteEnseignementDAOImpl();

        try {
            System.out.println("\n--- Test findAll & findBy... sur Seed ---");
            System.out.println("Formations : " + formationDAO.findAll().size());
            System.out.println("Formation par code (ILCS) : " + formationDAO.findByCode("ILCS").isPresent());

            System.out.println("Niveaux : " + niveauDAO.findAll().size());
            System.out.println("Niveaux par formation (1) : " + niveauDAO.findByFormation(1L).size());

            System.out.println("Semestres : " + semestreDAO.findAll().size());
            System.out.println("Semestres par niveau (1) : " + semestreDAO.findByNiveau(1L).size());
            System.out.println("Semestres par année (2026-2027) : " + semestreDAO.findByAnneeUniversitaire("2026-2027").size());

            System.out.println("UEs : " + ueDAO.findAll().size());
            System.out.println("UEs par semestre (1) : " + ueDAO.findBySemestre(1L).size());
            System.out.println("UE par code (UE1) : " + ueDAO.findByCode("UE1").isPresent());

            System.out.println("\n--- Test Save & Delete en chaîne ---");
            Formation f = new Formation(null, "TEST_F", "Formation Test", "Licence", "Compensation Test");
            formationDAO.save(f);

            Niveau n = new Niveau(null, f.getId(), 1, "Niveau Test");
            niveauDAO.save(n);

            Semestre s = new Semestre(null, n.getId(), 1, LocalDate.of(2026, 9, 1), LocalDate.of(2027, 1, 31), "2026-2027");
            semestreDAO.save(s);

            UniteEnseignement ue = new UniteEnseignement(null, s.getId(), "UE_TEST", "UE Test", 6, 3.0);
            ueDAO.save(ue);

            System.out.println("Chaîne créée avec succès (IDs : F=" + f.getId() + ", N=" + n.getId() + ", S=" + s.getId() + ", UE=" + ue.getId() + ")");

            // Nettoyage dans l'ordre inverse des FK
            ueDAO.delete(ue.getId());
            semestreDAO.delete(s.getId());
            niveauDAO.delete(n.getId());
            formationDAO.delete(f.getId());
            System.out.println("Nettoyage de la chaîne de test effectué avec succès.");

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
