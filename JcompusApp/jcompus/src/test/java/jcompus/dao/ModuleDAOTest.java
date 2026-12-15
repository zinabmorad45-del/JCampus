package jcompus.dao;

import jcompus.model.Module;
import jcompus.config.DatabaseConfig;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

public class ModuleDAOTest {
    public static void main(String[] args) {
        System.out.println("--- Test de connexion ---");
        try (Connection conn = DatabaseConfig.getInstance().getConnection()) {
            System.out.println("Connexion réussie : " + (conn != null));
        } catch (SQLException e) {
            System.err.println("Connexion échouée : " + e.getMessage());
            return;
        }

        ModuleDAO dao = new ModuleDAOImpl();
        try {
            System.out.println("\n--- 1. Tests de base (CRUD & Queries) ---");
            List<Module> all = dao.findAll();
            System.out.println("findAll() - Modules trouvés : " + all.size());

            System.out.println("findById(1) existant : " + dao.findById(1L).isPresent());
            System.out.println("findById(999) inexistant : " + dao.findById(999L).isPresent());

            Optional<Module> mJavaOpt = dao.findByCode("MOD_JAVA");
            System.out.println("findByCode('MOD_JAVA') trouvé : " + mJavaOpt.isPresent());
            Module mJava = mJavaOpt.orElseThrow();

            List<Module> ue1 = dao.findByUniteEnseignement(1L);
            System.out.println("findByUniteEnseignement(1) - Nb modules (attendu 2) : " + ue1.size());

            System.out.println("\n--- 2. Test save & delete (Module simple) ---");
            Module nouveau = new Module(null, 1L, "MOD_CRUD", "Module CRUD Test", 10, 10, 10, 2, 1.0, 20, "CC");
            dao.save(nouveau);
            System.out.println("Sauvegardé avec ID : " + nouveau.getId());
            dao.delete(nouveau.getId());
            System.out.println("Supprimé avec succès.");

            System.out.println("\n--- 3. Tests des prérequis (Méthodes DAO) ---");
            Module mIla = dao.findByCode("MOD_ILA").orElseThrow();
            Module testModule = new Module(null, 1L, "MOD_TEST_PR", "Module Test Prereq", 10, 0, 0, 2, 1.0, 20, "CC");
            dao.save(testModule);

            // Test savePrerequis (1 seul)
            dao.savePrerequis(testModule.getId(), Collections.singletonList(mJava.getId()));
            List<Module> res1 = dao.findPrerequisByModuleId(testModule.getId());
            System.out.println("savePrerequis (1) - Nb trouvé : " + res1.size());

            // Test savePrerequis (Remplacement par 2)
            dao.savePrerequis(testModule.getId(), Arrays.asList(mJava.getId(), mIla.getId()));
            List<Module> res2 = dao.findPrerequisByModuleId(testModule.getId());
            System.out.println("savePrerequis (2) - Nb trouvé : " + res2.size());

            // Test savePrerequis (Vider)
            dao.savePrerequis(testModule.getId(), Collections.emptyList());
            List<Module> res3 = dao.findPrerequisByModuleId(testModule.getId());
            System.out.println("savePrerequis (0) - Nb trouvé : " + res3.size());

            System.out.println("\n--- 4. Test Rollback (savePrerequis) ---");
            dao.savePrerequis(testModule.getId(), Collections.singletonList(mJava.getId()));
            try {
                // Tentative avec un ID de prérequis inexistant (999999)
                dao.savePrerequis(testModule.getId(), Arrays.asList(999999L));
            } catch (SQLException e) {
                System.out.println("Exception interceptée pour rollback (OK).");
            }
            List<Module> resRollback = dao.findPrerequisByModuleId(testModule.getId());
            System.out.println("Après rollback, prérequis conservé (attendu 1) : " + resRollback.size());

            System.out.println("\n--- 5. Nettoyage final ---");
            dao.deletePrerequisByModuleId(testModule.getId());
            dao.delete(testModule.getId());
            System.out.println("Nettoyage effectué.");

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
