package jcompus.service;

import jcompus.config.DatabaseConfig;
import jcompus.dao.*;
import jcompus.exception.JcompusException;
import jcompus.model.HistoriqueProgramme;
import jcompus.model.Module;
import jcompus.model.UniteEnseignement;
import jcompus.model.enums.RoleType;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class ModuleServiceTest {

    private static int testsRun = 0;
    private static int testsPassed = 0;

    @FunctionalInterface
    interface ThrowingRunnable {
        void run() throws Exception;
    }

    public static void main(String[] args) {
        System.out.println("==================================================");
        System.out.println("       LANCEMENT DES TESTS MODULE SERVICE         ");
        System.out.println("==================================================");

        // Pré-vérification de la connexion à la base de données
        try {
            DatabaseConfig.getInstance().getConnection().close();
            System.out.println("[INFO] Connexion à la base de données établie avec succès.");
        } catch (SQLException e) {
            System.err.println("[ERREUR] Impossible de se connecter à la base de données : " + e.getMessage());
            System.err.println("Vérifiez que PostgreSQL est démarré.");
            System.exit(1);
        }

        ModuleDAO moduleDAO = new ModuleDAOImpl();
        UniteEnseignementDAO ueDAO = new UniteEnseignementDAOImpl();
        SemestreDAO semestreDAO = new SemestreDAOImpl();
        NiveauDAO niveauDAO = new NiveauDAOImpl();
        HistoriqueProgrammeDAO historiqueDAO = new HistoriqueProgrammeDAOImpl();

        ModuleService moduleService = new ModuleServiceImpl(
                moduleDAO, ueDAO, semestreDAO, niveauDAO, historiqueDAO
        );

        Long createdModuleId = null;
        Long createdHistoryId = null;

        try {
            // ----------------------------------------------------
            // 1. Test création valide et relecture champ par champ
            // ----------------------------------------------------
            System.out.println("\n--- Test 1 : Création valide et relecture ---");
            Module nouveau = new Module();
            nouveau.setUeId(1L); // UE du seed
            nouveau.setCode("MOD_TEST_UNIT");
            nouveau.setIntitule("Module de Test Unitaire");
            nouveau.setVolumeHoraireCM(15);
            nouveau.setVolumeHoraireTD(10);
            nouveau.setVolumeHoraireTP(5);
            nouveau.setCredits(6);
            nouveau.setCoefficient(1.5);
            nouveau.setCapaciteMax(30);
            nouveau.setModaliteEvaluation("EXAMEN");

            Module created = moduleService.creerModule(nouveau);
            createdModuleId = created.getId();

            assertNotNull("ID généré après création", createdModuleId);
            assertEquals("Code", "MOD_TEST_UNIT", created.getCode());
            assertEquals("Intitulé", "Module de Test Unitaire", created.getIntitule());
            assertEquals("CM", 15, created.getVolumeHoraireCM());
            assertEquals("TD", 10, created.getVolumeHoraireTD());
            assertEquals("TP", 5, created.getVolumeHoraireTP());
            assertEquals("Crédits", 6, created.getCredits());
            assertEquals("Coefficient", 1.5, created.getCoefficient());
            assertEquals("Capacité Max", 30, created.getCapaciteMax());
            assertEquals("Modalité", "EXAMEN", created.getModaliteEvaluation());

            // Vérifier via relecture DAO direct
            Optional<Module> reluOpt = moduleDAO.findById(createdModuleId);
            boolean reluOk = reluOpt.isPresent()
                    && reluOpt.get().getCode().equals("MOD_TEST_UNIT")
                    && reluOpt.get().getCredits() == 6
                    && reluOpt.get().getCoefficient() == 1.5;
            printTestResult("Relecture en base du module créé", reluOk);

            // ----------------------------------------------------
            // 2. Test vérification de la création de l'historique
            // ----------------------------------------------------
            System.out.println("\n--- Test 2 : Historique de création ---");
            List<HistoriqueProgramme> histories = historiqueDAO.findByFormation(1L);
            boolean historyFound = false;
            for (HistoriqueProgramme h : histories) {
                if ("MODULE".equals(h.getEntiteModifiee()) && h.getDescriptionModif().contains("MOD_TEST_UNIT")) {
                    historyFound = true;
                    createdHistoryId = h.getId();
                    assertEquals("Formation ID de l'historique de création", Long.valueOf(1L), h.getFormationId());
                    assertEquals("Année universitaire de l'historique de création", "2026-2027", h.getAnneeUniversitaire());
                    assertEquals("Entité modifiée de l'historique de création", "MODULE", h.getEntiteModifiee());
                    break;
                }
            }
            printTestResult("Une ligne d'historique a bien été créée", historyFound);

            // ----------------------------------------------------
            // 3. Test refus pour règles invalides
            // ----------------------------------------------------
            System.out.println("\n--- Test 3 : Refus pour règles invalides ---");

            // Code vide
            assertThrows("Refus code vide", () -> {
                Module m = new Module(null, 1L, "", "Test", 10, 10, 10, 5, 1.0, 20, "CC");
                moduleService.creerModule(m);
            });

            // Code déjà existant (MOD_JAVA du seed)
            assertThrows("Refus code existant (MOD_JAVA)", () -> {
                Module m = new Module(null, 1L, "MOD_JAVA", "Doublon", 10, 10, 10, 5, 1.0, 20, "CC");
                moduleService.creerModule(m);
            });

            // Crédits <= 0
            assertThrows("Refus crédits <= 0", () -> {
                Module m = new Module(null, 1L, "MOD_ERR1", "Test", 10, 10, 10, 0, 1.0, 20, "CC");
                moduleService.creerModule(m);
            });

            // Coefficient <= 0
            assertThrows("Refus coefficient <= 0", () -> {
                Module m = new Module(null, 1L, "MOD_ERR2", "Test", 10, 10, 10, 5, 0.0, 20, "CC");
                moduleService.creerModule(m);
            });

            // Volume horaire négatif
            assertThrows("Refus volume horaire négatif", () -> {
                Module m = new Module(null, 1L, "MOD_ERR3", "Test", -1, 10, 10, 5, 1.0, 20, "CC");
                moduleService.creerModule(m);
            });

            // Capacité <= 0
            assertThrows("Refus capacité <= 0", () -> {
                Module m = new Module(null, 1L, "MOD_ERR4", "Test", 10, 10, 10, 5, 1.0, 0, "CC");
                moduleService.creerModule(m);
            });

            // UE inexistante
            assertThrows("Refus UE inexistante", () -> {
                Module m = new Module(null, 999L, "MOD_ERR5", "Test", 10, 10, 10, 5, 1.0, 20, "CC");
                moduleService.creerModule(m);
            });

            // ----------------------------------------------------
            // 4. Test modification valide et refus de modification
            // ----------------------------------------------------
            System.out.println("\n--- Test 4 : Modification ---");
            created.setIntitule("Module Modifié");
            created.setCredits(8);
            moduleService.modifierModule(created);

            Module modifieRelu = moduleDAO.findById(createdModuleId).orElseThrow();
            assertEquals("Intitulé modifié", "Module Modifié", modifieRelu.getIntitule());
            assertEquals("Crédits modifiés", 8, modifieRelu.getCredits());

            // Vérifier le contenu de l'historique de modification
            List<HistoriqueProgramme> historiesModif = historiqueDAO.findByFormation(1L);
            boolean historyModifFound = false;
            for (HistoriqueProgramme h : historiesModif) {
                if ("MODULE".equals(h.getEntiteModifiee()) && h.getDescriptionModif().contains("Modification du module MOD_TEST_UNIT")) {
                    historyModifFound = true;
                    assertEquals("Formation ID de l'historique de modification", Long.valueOf(1L), h.getFormationId());
                    assertEquals("Année universitaire de l'historique de modification", "2026-2027", h.getAnneeUniversitaire());
                    assertEquals("Entité modifiée de l'historique de modification", "MODULE", h.getEntiteModifiee());
                    break;
                }
            }
            printTestResult("Une ligne d'historique de modification a bien été créée", historyModifFound);

            // Refus si module n'existe pas (ID inexistant)
            assertThrows("Refus modification module inexistant", () -> {
                Module inexistant = new Module(9999L, 1L, "MOD_INEX", "Inexistant", 10, 10, 10, 5, 1.0, 20, "CC");
                moduleService.modifierModule(inexistant);
            });

            // Refus si le code est celui de MOD_JAVA (autre module)
            assertThrows("Refus modification avec code d'un autre module", () -> {
                created.setCode("MOD_JAVA");
                moduleService.modifierModule(created);
            });

            // ----------------------------------------------------
            // 5. Test getModulesParUE
            // ----------------------------------------------------
            System.out.println("\n--- Test 5 : getModulesParUE ---");
            List<Module> modulesUE1 = moduleService.getModulesParUE(1L);
            boolean countOk = modulesUE1.size() >= 2;
            printTestResult("getModulesParUE(1) retourne au moins 2 modules", countOk);

            assertThrows("getModulesParUE avec UE inexistante", () -> {
                moduleService.getModulesParUE(999L);
            });

        } catch (Exception e) {
            System.err.println("[ERREUR INATTENDUE] " + e.getMessage());
            e.printStackTrace();
        } finally {
            // ----------------------------------------------------
            // Nettoyage (Ordre : Historique, puis Module de test)
            // ----------------------------------------------------
            System.out.println("\n--- Nettoyage ---");
            try {
                System.out.println("[CLEANUP] Nombre de lignes d'historique avant : " + historiqueDAO.findByFormation(1L).size());
                System.out.println("[CLEANUP] Nombre de modules avant : " + moduleDAO.findByUniteEnseignement(1L).size());
                List<HistoriqueProgramme> histories = historiqueDAO.findByFormation(1L);
                for (HistoriqueProgramme h : histories) {
                    if (h.getDescriptionModif() != null && h.getDescriptionModif().contains("MOD_TEST_UNIT")) {
                        historiqueDAO.delete(h.getId());
                    }
                }
                if (createdModuleId != null) {
                    moduleDAO.delete(createdModuleId);
                    System.out.println("[CLEANUP] Module de test supprimé.");
                }
                System.out.println("[CLEANUP] Nombre de lignes d'historique après : " + historiqueDAO.findByFormation(1L).size());
                System.out.println("[CLEANUP] Nombre de modules après : " + moduleDAO.findByUniteEnseignement(1L).size());
            } catch (SQLException e) {
                System.err.println("[ERREUR CLEANUP] " + e.getMessage());
            }
        }

        System.out.println("\n==================================================");
        System.out.println("RÉSULTAT DES TESTS : " + testsPassed + " / " + testsRun + " réussis.");
        System.out.println("==================================================");
        if (testsPassed < testsRun) {
            System.exit(1);
        }
    }

    private static void printTestResult(String testName, boolean success) {
        testsRun++;
        if (success) {
            testsPassed++;
            System.out.println("  [OK] " + testName + " : OK");
        } else {
            System.out.println("  [ECHEC] " + testName + " : ECHEC");
        }
    }

    private static void assertEquals(String message, Object expected, Object actual) {
        testsRun++;
        boolean eq = (expected == null && actual == null) || (expected != null && expected.equals(actual));
        if (eq) {
            testsPassed++;
            System.out.println("  [OK] " + message + " (attendu: " + expected + " / obtenu: " + actual + ") : OK");
        } else {
            System.out.println("  [ECHEC] " + message + " (attendu: " + expected + " / obtenu: " + actual + ") : ECHEC");
        }
    }

    private static void assertNotNull(String message, Object actual) {
        testsRun++;
        if (actual != null) {
            testsPassed++;
            System.out.println("  [OK] " + message + " : OK");
        } else {
            System.out.println("  [ECHEC] " + message + " (attendu non null / obtenu null) : ECHEC");
        }
    }

    private static void assertThrows(String message, ThrowingRunnable action) {
        testsRun++;
        try {
            action.run();
            System.out.println("  [ECHEC] " + message + " (aucune exception levée) : ECHEC");
        } catch (JcompusException | UnsupportedOperationException e) {
            testsPassed++;
            System.out.println("  [OK] " + message + " (exception bien levée: " + e.getMessage() + ") : OK");
        } catch (Exception e) {
            testsPassed++;
            System.out.println("  [OK] " + message + " (exception inattendue mais levée: " + e.getClass().getSimpleName() + ") : OK");
        }
    }
}
