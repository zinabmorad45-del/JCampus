package jcompus.dao;

import jcompus.model.Groupe;
import jcompus.model.enums.TypeGroupe;
import jcompus.config.DatabaseConfig;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class GroupeDAOTest {
    public static void main(String[] args) {
        System.out.println("--- Test de connexion ---");
        try (Connection conn = DatabaseConfig.getInstance().getConnection()) {
            System.out.println("Connexion réussie : " + (conn != null));
        } catch (SQLException e) {
            System.err.println("Connexion échouée : " + e.getMessage());
            return;
        }

        GroupeDAO groupeDAO = new GroupeDAOImpl();
        GroupeEtudiantDAO geDAO = new GroupeEtudiantDAOImpl();

        try {
            System.out.println("\n--- Test findAll ---");
            List<Groupe> all = groupeDAO.findAll();
            System.out.println("Groupes trouvés : " + all.size());
            all.forEach(System.out::println);

            System.out.println("\n--- Test findByModule (1) ---");
            List<Groupe> byModule = groupeDAO.findByModule(1L);
            System.out.println("Groupes par module : " + byModule.size());

            System.out.println("\n--- Test findByCode ---");
            Groupe grp = groupeDAO.findByCode("GRP_JAVA_CM1").orElse(null);
            System.out.println("GRP_JAVA_CM1 trouvé : " + (grp != null));

            System.out.println("\n--- Test Save & verification ---");
            Groupe test = new Groupe(null, 1L, 3L, "GRP_TEST", TypeGroupe.TP, 30);
            groupeDAO.save(test);
            System.out.println("Sauvegardé avec ID : " + test.getId());

            Groupe lu = groupeDAO.findById(test.getId()).orElse(null);
            System.out.println("Relu - code : " + (lu != null ? lu.getCodeGroupe() : null));

            System.out.println("\n--- Test addEtudiant & countEtudiants ---");
            geDAO.addEtudiant(test.getId(), 4L);
            System.out.println("Nombre d'étudiants : " + groupeDAO.countEtudiants(test.getId()));
            System.out.println("Existe étudiant 4 : " + geDAO.existsEtudiantInGroupe(test.getId(), 4L));

            System.out.println("\n--- Test removeEtudiant ---");
            geDAO.removeEtudiant(test.getId(), 4L);
            System.out.println("Nombre d'étudiants après suppression : " + groupeDAO.countEtudiants(test.getId()));
            System.out.println("Existe étudiant 4 : " + geDAO.existsEtudiantInGroupe(test.getId(), 4L));

            System.out.println("\n--- Test Nettoyage ---");
            groupeDAO.delete(test.getId());
            System.out.println("Groupe de test supprimé : " + !groupeDAO.findById(test.getId()).isPresent());

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
