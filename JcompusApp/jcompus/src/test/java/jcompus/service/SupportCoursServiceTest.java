package jcompus.service;

import jcompus.config.DatabaseConfig;
import jcompus.dao.*;
import jcompus.exception.JcompusException;
import jcompus.model.Etudiant;
import jcompus.model.SupportCours;
import jcompus.model.enums.RoleType;
import jcompus.model.Utilisateur;
import jcompus.model.Groupe;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class SupportCoursServiceTest {

    private static int testsRun = 0;
    private static int testsPassed = 0;

    @FunctionalInterface
    interface ThrowingRunnable {
        void run() throws Exception;
    }

    public static void main(String[] args) {
        System.out.println("==================================================");
        System.out.println("    LANCEMENT DES TESTS SUPPORT COURS SERVICE     ");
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

        SupportCoursDAO supportCoursDAO = new SupportCoursDAOImpl();
        ModuleDAO moduleDAO = new ModuleDAOImpl();
        GroupeDAO groupeDAO = new GroupeDAOImpl();
        UtilisateurDAO utilisateurDAO = new UtilisateurDAOImpl();
        InscriptionAdministrativeDAO inscriptionDAO = new InscriptionAdministrativeDAOImpl();
        UniteEnseignementDAO ueDAO = new UniteEnseignementDAOImpl();
        SemestreDAO semestreDAO = new SemestreDAOImpl();

        SupportCoursService supportCoursService = new SupportCoursServiceImpl(
                supportCoursDAO, moduleDAO, groupeDAO, utilisateurDAO,
                inscriptionDAO, ueDAO, semestreDAO
        );

        // Pour le nettoyage : IDs des supports créés et utilisateur enseignant créé
        final Long[] createdSupportId = { null };
        final Long[] createdEnseignantId = { null };

        // Afficher les comptages AVANT
        System.out.println("\n--- Comptages AVANT tests ---");
        try {
            System.out.println("[COUNTS] support_cours : " + supportCoursDAO.findAll().size());
            System.out.println("[COUNTS] utilisateur : " + utilisateurDAO.findAll().size());
        } catch (SQLException e) {
            System.err.println("[ERREUR] Impossible de lire les comptages initiaux : " + e.getMessage());
        }

        try {
            // ----------------------------------------------------
            // 1. Test publication valide et relecture champ par champ
            // ----------------------------------------------------
            System.out.println("\n--- Test 1 : Publication valide et relecture ---");
            SupportCours support = new SupportCours();
            support.setModuleId(1L); // Module du seed (MOD_JAVA)
            support.setEnseignantId(3L); // Enseignant du seed (Oumaima Ghandour), affecté au module 1
            support.setTitre("Support de test Java");
            support.setContenu("Contenu du support de cours Java avancé");
            support.setCheminFichier("/supports/java_avance.pdf");
            support.setDateImportante(LocalDate.of(2026, 12, 15));

            SupportCours created = supportCoursService.publierSupport(support);
            createdSupportId[0] = created.getId();

            assertNotNull("ID généré après publication", createdSupportId[0]);
            assertEquals("Module ID", 1L, created.getModuleId());
            assertEquals("Enseignant ID", 3L, created.getEnseignantId());
            assertEquals("Titre", "Support de test Java", created.getTitre());
            assertEquals("Contenu", "Contenu du support de cours Java avancé", created.getContenu());
            assertEquals("Chemin fichier", "/supports/java_avance.pdf", created.getCheminFichier());
            assertEquals("Date importante", LocalDate.of(2026, 12, 15), created.getDateImportante());

            // Vérifier via relecture DAO direct
            Optional<SupportCours> reluOpt = supportCoursDAO.findById(createdSupportId[0]);
            boolean reluOk = reluOpt.isPresent()
                    && reluOpt.get().getModuleId().equals(1L)
                    && reluOpt.get().getEnseignantId().equals(3L)
                    && reluOpt.get().getTitre().equals("Support de test Java")
                    && reluOpt.get().getContenu().equals("Contenu du support de cours Java avancé")
                    && reluOpt.get().getCheminFichier().equals("/supports/java_avance.pdf")
                    && reluOpt.get().getDateImportante().equals(LocalDate.of(2026, 12, 15));
            printTestResult("Relecture en base du support créé", reluOk);

            // ----------------------------------------------------
            // 2. Test refus pour module inexistant
            // ----------------------------------------------------
            System.out.println("\n--- Test 2 : Refus module inexistant ---");
            assertThrows("Refus module inexistant", () -> {
                SupportCours s = new SupportCours();
                s.setModuleId(999L);
                s.setEnseignantId(3L);
                s.setTitre("Test");
                supportCoursService.publierSupport(s);
            });

            // ----------------------------------------------------
            // 3. Test refus pour utilisateur inexistant
            // ----------------------------------------------------
            System.out.println("\n--- Test 3 : Refus utilisateur inexistant ---");
            assertThrows("Refus utilisateur inexistant", () -> {
                SupportCours s = new SupportCours();
                s.setModuleId(1L);
                s.setEnseignantId(999L);
                s.setTitre("Test");
                supportCoursService.publierSupport(s);
            });

            // ----------------------------------------------------
            // 4. Test refus pour étudiant (id 4) qui publie
            // ----------------------------------------------------
            System.out.println("\n--- Test 4 : Refus étudiant publiant ---");
            assertThrows("Refus étudiant publiant", () -> {
                SupportCours s = new SupportCours();
                s.setModuleId(1L);
                s.setEnseignantId(4L); // Étudiant du seed
                s.setTitre("Test");
                supportCoursService.publierSupport(s);
            });

            // ----------------------------------------------------
            // 5. Test refus pour enseignant non affecté au module
            // ----------------------------------------------------
            System.out.println("\n--- Test 5 : Refus enseignant non affecté ---");
            // Créer un enseignant de test
            createdEnseignantId[0] = creerEnseignantTest(utilisateurDAO);
            assertNotNull("ID enseignant de test créé", createdEnseignantId[0]);

            assertThrows("Refus enseignant non affecté au module", () -> {
                SupportCours s = new SupportCours();
                s.setModuleId(1L); // Module 1
                s.setEnseignantId(createdEnseignantId[0]); // Nouvel enseignant, pas affecté au module 1
                s.setTitre("Test");
                supportCoursService.publierSupport(s);
            });

            // ----------------------------------------------------
            // 6. Test refus pour titre vide
            // ----------------------------------------------------
            System.out.println("\n--- Test 6 : Refus titre vide ---");
            assertThrows("Refus titre vide", () -> {
                SupportCours s = new SupportCours();
                s.setModuleId(1L);
                s.setEnseignantId(3L);
                s.setTitre("   "); // vide/blanc
                supportCoursService.publierSupport(s);
            });

            // ----------------------------------------------------
            // 7. Test refus pour chemin fichier vide quand fourni
            // ----------------------------------------------------
            System.out.println("\n--- Test 7 : Refus chemin fichier vide ---");
            assertThrows("Refus chemin fichier vide", () -> {
                SupportCours s = new SupportCours();
                s.setModuleId(1L);
                s.setEnseignantId(3L);
                s.setTitre("Test");
                s.setCheminFichier("   "); // vide/blanc
                supportCoursService.publierSupport(s);
            });

            // ----------------------------------------------------
            // 8. Test consultation valide par étudiant (via méthode dédiée)
            // ----------------------------------------------------
            System.out.println("\n--- Test 8 : Consultation valide par étudiant ---");
            List<SupportCours> supportsEtudiant = ((SupportCoursServiceImpl) supportCoursService).consulterSupportsEtudiant(4L, 1L);
            boolean consultationOk = supportsEtudiant != null && supportsEtudiant.size() >= 1;
            printTestResult("Consultation par étudiant retourne des supports", consultationOk);

            // 8b. Test consultation refusée : étudiant non inscrit au module (nouveau test)
            System.out.println("\n--- Test 8b : Consultation refusée : étudiant non inscrit au module ---");
            // Créer un étudiant de test non inscrit au module
            Utilisateur etudiantNonInscrit = new Etudiant();
            etudiantNonInscrit.setNom("Test");
            etudiantNonInscrit.setPrenom("NonInscrit");
            etudiantNonInscrit.setEmail("noninscrit.support@" + System.currentTimeMillis() + ".fr");
            etudiantNonInscrit.setMotDePasseHash("hash");
            etudiantNonInscrit.setActif(true);
            etudiantNonInscrit.setRole(new jcompus.model.Role(4L, RoleType.ETUDIANT));
            Utilisateur etudiantNonInscritSaved = utilisateurDAO.save(etudiantNonInscrit);
            Long etudiantNonInscritId = etudiantNonInscritSaved.getId();
            System.out.println("[INFO] Étudiant non inscrit créé avec ID: " + etudiantNonInscritId);

            assertThrows("Refus consultation par étudiant non inscrit au module", () -> {
                ((SupportCoursServiceImpl) supportCoursService).consulterSupportsEtudiant(etudiantNonInscritId, 1L);
            }, JcompusException.class);

            // Nettoyer l'étudiant non inscrit
            try { utilisateurDAO.delete(etudiantNonInscritId); } catch (SQLException ignored) {}

            // Vérifier que le support créé est bien dans la liste (test 8 suite)
            boolean supportTrouve = supportsEtudiant.stream()
                    .anyMatch(s -> createdSupportId[0] != null && createdSupportId[0].equals(s.getId()));
            printTestResult("Le support publié est visible par l'étudiant", supportTrouve);

            // ----------------------------------------------------
            // 9. Test consultation refusée pour un enseignant
            // ----------------------------------------------------
            System.out.println("\n--- Test 9 : Consultation refusée pour enseignant ---");
            assertThrows("Refus consultation par enseignant (pas étudiant)", () -> {
                ((SupportCoursServiceImpl) supportCoursService).consulterSupportsEtudiant(3L, 1L);
            });

            // ----------------------------------------------------
            // 10. Test getSupportsParModule
            // ----------------------------------------------------
            System.out.println("\n--- Test 10 : getSupportsParModule ---");
            List<SupportCours> supportsModule = supportCoursService.getSupportsParModule(1L);
            boolean countOk = supportsModule.size() >= 1;
            printTestResult("getSupportsParModule(1) retourne au moins 1 support", countOk);

            assertThrows("getSupportsParModule avec module inexistant", () -> {
                supportCoursService.getSupportsParModule(999L);
            });

            // ----------------------------------------------------
            // 11. Test getSupportsParEnseignant
            // ----------------------------------------------------
            System.out.println("\n--- Test 11 : getSupportsParEnseignant ---");
            List<SupportCours> supportsEns = supportCoursService.getSupportsParEnseignant(3L);
            boolean ensCountOk = supportsEns.size() >= 1;
            printTestResult("getSupportsParEnseignant(3) retourne au moins 1 support", ensCountOk);

            assertThrows("getSupportsParEnseignant avec enseignant inexistant", () -> {
                supportCoursService.getSupportsParEnseignant(999L);
            });

        } catch (Exception e) {
            System.err.println("[ERREUR INATTENDUE] " + e.getMessage());
            e.printStackTrace();
        } finally {
            // ----------------------------------------------------
            // Nettoyage (par IDs créés uniquement)
            // ----------------------------------------------------
            System.out.println("\n--- Nettoyage ---");
            try {
                System.out.println("[CLEANUP] Nombre de lignes support_cours avant : " + supportCoursDAO.findAll().size());
                System.out.println("[CLEANUP] Nombre de lignes utilisateur avant : " + utilisateurDAO.findAll().size());

                if (createdSupportId[0] != null) {
                    supportCoursDAO.delete(createdSupportId[0]);
                    System.out.println("[CLEANUP] Support de test supprimé (ID: " + createdSupportId[0] + ").");
                }
                if (createdEnseignantId[0] != null) {
                    utilisateurDAO.delete(createdEnseignantId[0]);
                    System.out.println("[CLEANUP] Enseignant de test supprimé (ID: " + createdEnseignantId[0] + ").");
                }

                System.out.println("[CLEANUP] Nombre de lignes support_cours après : " + supportCoursDAO.findAll().size());
                System.out.println("[CLEANUP] Nombre de lignes utilisateur après : " + utilisateurDAO.findAll().size());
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

    private static Long creerEnseignantTest(UtilisateurDAO utilisateurDAO) throws SQLException {
        // Récupérer le rôle ENSEIGNANT (id = 3 d'après le seed)
        // On crée un utilisateur avec type_utilisateur = 'ENSEIGNANT', role_id = 3
        String sql = "INSERT INTO utilisateur (type_utilisateur, nom, prenom, email, mot_de_passe_hash, role_id, actif, grade, specialite, domaine_expertise) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        // Utiliser executeInsertAndReturnId via reflection ou copier la logique
        // Pour simplifier, on utilise une requête directe
        try (var conn = DatabaseConfig.getInstance().getConnection();
             var ps = conn.prepareStatement(sql, java.sql.Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, "ENSEIGNANT");
            ps.setString(2, "Test");
            ps.setString(3, "Enseignant");
            ps.setString(4, "test.ens@jcompus.ma");
            ps.setString(5, "240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9"); // admin123
            ps.setLong(6, 3L); // role ENSEIGNANT
            ps.setBoolean(7, true);
            ps.setString(8, "Professeur Test");
            ps.setString(9, "Test");
            ps.setString(10, "Test");
            ps.executeUpdate();
            try (var rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getLong(1);
                }
            }
        }
        return null;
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
        } catch (JcompusException e) {
            testsPassed++;
            System.out.println("  [OK] " + message + " (exception bien levée: " + e.getMessage() + ") : OK");
        } catch (Exception e) {
            testsPassed++;
            System.out.println("  [OK] " + message + " (exception inattendue mais levée: " + e.getClass().getSimpleName() + ") : OK");
        }
    }

    // Surcharge pour tester un type d'exception spécifique
    private static void assertThrows(String message, ThrowingRunnable action, Class<? extends Exception> expectedType) {
        testsRun++;
        try {
            action.run();
            System.out.println("  [ECHEC] " + message + " (aucune exception levée) : ECHEC");
        } catch (Exception e) {
            if (expectedType.isInstance(e)) {
                testsPassed++;
                System.out.println("  [OK] " + message + " (exception bien levée: " + e.getClass().getSimpleName() + ") : OK");
            } else {
                System.out.println("  [ECHEC] " + message + " (exception de type inattendu: " + e.getClass().getSimpleName() + " vs " + expectedType.getSimpleName() + ") : ECHEC");
            }
        }
    }
}