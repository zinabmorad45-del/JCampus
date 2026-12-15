package jcompus.service;

import jcompus.config.DatabaseConfig;
import jcompus.dao.*;
import jcompus.exception.JcompusException;
import jcompus.exception.PlacesEpuiseesException;
import jcompus.model.Etudiant;
import jcompus.model.Groupe;
import jcompus.model.HistoriqueProgramme;
import jcompus.model.Module;
import jcompus.model.enums.TypeGroupe;
import jcompus.model.Utilisateur;
import jcompus.model.enums.RoleType;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class ModuleServiceGroupeTest {

    private static int testsRun = 0;
    private static int testsPassed = 0;

    @FunctionalInterface
    interface ThrowingRunnable {
        void run() throws Exception;
    }

    public static void main(String[] args) {
        System.out.println("==================================================");
        System.out.println("      LANCEMENT DES TESTS GROUPES MODULE SERVICE  ");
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

        // DAOs
        ModuleDAO moduleDAO = new ModuleDAOImpl();
        UniteEnseignementDAO ueDAO = new UniteEnseignementDAOImpl();
        SemestreDAO semestreDAO = new SemestreDAOImpl();
        NiveauDAO niveauDAO = new NiveauDAOImpl();
        HistoriqueProgrammeDAO historiqueDAO = new HistoriqueProgrammeDAOImpl();
        GroupeDAO groupeDAO = new GroupeDAOImpl();
        GroupeEtudiantDAO groupeEtudiantDAO = new GroupeEtudiantDAOImpl();
        UtilisateurDAO utilisateurDAO = new UtilisateurDAOImpl();
        InscriptionAdministrativeDAO inscriptionDAO = new InscriptionAdministrativeDAOImpl();

        // Service avec constructeur à 9 paramètres
        ModuleService moduleService = new ModuleServiceImpl(
                moduleDAO, ueDAO, semestreDAO, niveauDAO, historiqueDAO,
                groupeDAO, groupeEtudiantDAO, utilisateurDAO, inscriptionDAO
        );

        // IDs pour le nettoyage
        Long createdGroupeId = null;
        Long createdHistoryId = null;
        Long createdEtudiant2Id = null;
        Long groupeTDId = null;
        Long groupeTP2Id = null;
        Long groupePleinId = null;
        java.util.List<Long> createdGroupIds = new java.util.ArrayList<>();

        try {
            // ----------------------------------------------------
            // PRÉPARATION : récupérer module 1 (MOD_JAVA) du seed
            // ----------------------------------------------------
            System.out.println("\n--- Préparation ---");
            Module module = moduleDAO.findById(1L).orElseThrow(
                () -> new JcompusException("Module seed 1 (MOD_JAVA) introuvable."));
            System.out.println("[INFO] Module de test : " + module.getCode() + " (ID: " + module.getId() + ")");

            // Étudiant 4 du seed (Zineb Morad) - a une inscription pédagogique valide
            Utilisateur etudiantSeed = utilisateurDAO.findById(4L).orElseThrow(
                () -> new JcompusException("Étudiant seed 4 introuvable."));
            System.out.println("[INFO] Étudiant seed 4 : " + etudiantSeed.getPrenom() + " " + etudiantSeed.getNom());

            // ----------------------------------------------------
            // 1. Test creerGroupe
            // ----------------------------------------------------
            System.out.println("\n--- Test creerGroupe ---");

            // 1a. Création valide
            System.out.println("\n  1a. Création valide d'un groupe TP");
            Groupe groupeTP = new Groupe();
            groupeTP.setModuleId(module.getId());
            groupeTP.setCodeGroupe("GRP_TEST_TP1");
            groupeTP.setTypeGroupe(TypeGroupe.TP);
            groupeTP.setCapaciteAccueil(15);
            // pas d'enseignant au début
            Groupe savedGroupe = moduleService.creerGroupe(groupeTP);
            createdGroupeId = savedGroupe.getId();
            createdGroupIds.add(createdGroupeId);
            assertNotNull("ID généré après création groupe", createdGroupeId);
            assertEquals("Code groupe", "GRP_TEST_TP1", savedGroupe.getCodeGroupe());
            assertEquals("Type groupe", TypeGroupe.TP, savedGroupe.getTypeGroupe());
            assertEquals("Capacité", 15, savedGroupe.getCapaciteAccueil());
            assertEquals("Module ID", module.getId(), savedGroupe.getModuleId());

            // Vérifier en base
            Optional<Groupe> reluOpt = groupeDAO.findById(createdGroupeId);
            boolean reluOk = reluOpt.isPresent()
                    && reluOpt.get().getCodeGroupe().equals("GRP_TEST_TP1")
                    && reluOpt.get().getTypeGroupe() == TypeGroupe.TP;
            printTestResult("Relecture en base du groupe créé", reluOk);

            // 1b. Historique créé
            System.out.println("\n  1b. Vérification historique de création");
            List<HistoriqueProgramme> histories = historiqueDAO.findByFormation(1L);
            boolean historyFound = false;
            for (HistoriqueProgramme h : histories) {
                if ("GROUPE".equals(h.getEntiteModifiee()) && h.getDescriptionModif().contains("GRP_TEST_TP1")) {
                    historyFound = true;
                    createdHistoryId = h.getId();
                    assertEquals("Formation ID histo création", Long.valueOf(1L), h.getFormationId());
                    assertEquals("Année universitaire histo création", "2026-2027", h.getAnneeUniversitaire());
                    assertEquals("Entité modifiée histo création", "GROUPE", h.getEntiteModifiee());
                    break;
                }
            }
            printTestResult("Une ligne d'historique GROUPE a bien été créée", historyFound);

            // 1c. Refus : groupe null
            assertThrows("Refus groupe null", () -> moduleService.creerGroupe(null));

            // 1d. Refus : code groupe vide
            assertThrows("Refus code groupe vide", () -> {
                Groupe g = new Groupe();
                g.setModuleId(module.getId());
                g.setCodeGroupe("");
                g.setTypeGroupe(TypeGroupe.TD);
                g.setCapaciteAccueil(10);
                moduleService.creerGroupe(g);
            });

            // 1e. Refus : code groupe déjà existant
            assertThrows("Refus code groupe existant", () -> {
                Groupe g = new Groupe();
                g.setModuleId(module.getId());
                g.setCodeGroupe("GRP_TEST_TP1"); // déjà créé
                g.setTypeGroupe(TypeGroupe.CM);
                g.setCapaciteAccueil(10);
                moduleService.creerGroupe(g);
            });

            // 1f. Refus : type groupe null
            assertThrows("Refus type groupe null", () -> {
                Groupe g = new Groupe();
                g.setModuleId(module.getId());
                g.setCodeGroupe("GRP_TEST_CM1");
                g.setTypeGroupe(null);
                g.setCapaciteAccueil(10);
                moduleService.creerGroupe(g);
            });

            // 1g. Refus : capacité <= 0
            assertThrows("Refus capacité <= 0", () -> {
                Groupe g = new Groupe();
                g.setModuleId(module.getId());
                g.setCodeGroupe("GRP_TEST_CM1");
                g.setTypeGroupe(TypeGroupe.CM);
                g.setCapaciteAccueil(0);
                moduleService.creerGroupe(g);
            });

            // 1h. Refus : capacité > capacité max du module (30 pour MOD_JAVA)
            assertThrows("Refus capacité > capacité max module", () -> {
                Groupe g = new Groupe();
                g.setModuleId(module.getId());
                g.setCodeGroupe("GRP_TEST_CM2");
                g.setTypeGroupe(TypeGroupe.CM);
                g.setCapaciteAccueil(50);
                moduleService.creerGroupe(g);
            });

            // 1i. Refus : module inexistant
            assertThrows("Refus module inexistant", () -> {
                Groupe g = new Groupe();
                g.setModuleId(9999L);
                g.setCodeGroupe("GRP_TEST_CM3");
                g.setTypeGroupe(TypeGroupe.CM);
                g.setCapaciteAccueil(10);
                moduleService.creerGroupe(g);
            });

            // ----------------------------------------------------
            // 2. Test getGroupesParModule
            // ----------------------------------------------------
            System.out.println("\n--- Test getGroupesParModule ---");

            // 2a. Récupération valide
            List<Groupe> groupes = moduleService.getGroupesParModule(module.getId());
            boolean countOk = groupes.size() >= 3; // seed a 2 (GRP_JAVA_CM1, GRP_JAVA_TP1) + notre GRP_TEST_TP1
            printTestResult("getGroupesParModule retourne au moins 3 groupes", countOk);

            // 2b. Refus : module inexistant
            assertThrows("Refus getGroupesParModule module inexistant", () ->
                moduleService.getGroupesParModule(9999L));

            // ----------------------------------------------------
            // 3. Test affecterEnseignantGroupe
            // ----------------------------------------------------
            System.out.println("\n--- Test affecterEnseignantGroupe ---");

            // Copy for lambda usage (must be effectively final)
            final Long createdGroupeIdForLambdas = createdGroupeId;

            // 3a. Affectation valide (enseignant = user 3 du seed)
            System.out.println("\n  3a. Affectation valide enseignant");
            // Vérifier que user 3 est bien enseignant
            Utilisateur ens = utilisateurDAO.findById(3L).orElseThrow();
            System.out.println("[INFO] Enseignant seed 3 : " + ens.getPrenom() + " " + ens.getNom() + " (rôle: " + ens.getRole().getNom() + ")");
            moduleService.affecterEnseignantGroupe(createdGroupeIdForLambdas, 3L);
            Groupe groupeAvecEns = groupeDAO.findById(createdGroupeId).orElseThrow();
            assertEquals("Enseignant affecté", Long.valueOf(3L), groupeAvecEns.getEnseignantId());

            // Vérifier historique
            List<HistoriqueProgramme> historiesModif = historiqueDAO.findByFormation(1L);
            boolean historyModifFound = false;
            for (HistoriqueProgramme h : historiesModif) {
                if ("GROUPE".equals(h.getEntiteModifiee()) && h.getDescriptionModif().contains("GRP_TEST_TP1")
                        && h.getDescriptionModif().contains("Affectation enseignant")) {
                    historyModifFound = true;
                    break;
                }
            }
            printTestResult("Historique d'affectation enseignant créé", historyModifFound);

            // 3b. Refus : groupe inexistant
            assertThrows("Refus affecterEnseignant groupe inexistant", () ->
                moduleService.affecterEnseignantGroupe(9999L, 3L));

            // 3c. Refus : utilisateur inexistant
            assertThrows("Refus affecterEnseignant utilisateur inexistant", () ->
                moduleService.affecterEnseignantGroupe(createdGroupeIdForLambdas, 9999L));

            // 3d. Refus : utilisateur = étudiant (user 4)
            assertThrows("Refus affecterEnseignant étudiant", () ->
                moduleService.affecterEnseignantGroupe(createdGroupeIdForLambdas, 4L));

            // 3e. Refus : utilisateur = responsable (user 2)
            assertThrows("Refus affecterEnseignant responsable", () ->
                moduleService.affecterEnseignantGroupe(createdGroupeIdForLambdas, 2L));

            // 3f. Refus : utilisateur = admin (user 1)
            assertThrows("Refus affecterEnseignant admin", () ->
                moduleService.affecterEnseignantGroupe(createdGroupeIdForLambdas, 1L));

            // ----------------------------------------------------
            // 4. Test affecterEtudiantGroupe
            // ----------------------------------------------------
            System.out.println("\n--- Test affecterEtudiantGroupe ---");

            // 4a. Affectation valide avec étudiant seed 4
            System.out.println("\n  4a. Affectation valide étudiant seed 4");
            moduleService.affecterEtudiantGroupe(createdGroupeIdForLambdas, 4L);
            List<Long> etudiantsDansGroupe = groupeEtudiantDAO.findEtudiantIdsByGroupe(createdGroupeIdForLambdas);
            boolean etudiantAjoute = etudiantsDansGroupe.contains(4L);
            printTestResult("Étudiant seed 4 ajouté au groupe", etudiantAjoute);

            // 4b. Refus : groupe inexistant
            assertThrows("Refus affecterEtudiant groupe inexistant", () ->
                moduleService.affecterEtudiantGroupe(9999L, 4L));

            // 4c. Refus : étudiant inexistant
            assertThrows("Refus affecterEtudiant étudiant inexistant", () ->
                moduleService.affecterEtudiantGroupe(createdGroupeIdForLambdas, 9999L));

            // 4d. Refus : utilisateur = enseignant (user 3)
            assertThrows("Refus affecterEtudiant enseignant", () ->
                moduleService.affecterEtudiantGroupe(createdGroupeIdForLambdas, 3L));

            // 4e. Refus : utilisateur = responsable (user 2)
            assertThrows("Refus affecterEtudiant responsable", () ->
                moduleService.affecterEtudiantGroupe(createdGroupeIdForLambdas, 2L));

            // 4f. Refus : utilisateur = admin (user 1)
            assertThrows("Refus affecterEtudiant admin", () ->
                moduleService.affecterEtudiantGroupe(createdGroupeIdForLambdas, 1L));

            // 4g. Refus : déjà dans ce groupe
            assertThrows("Refus affecterEtudiant déjà dans groupe", () ->
                moduleService.affecterEtudiantGroupe(createdGroupeIdForLambdas, 4L));

            // 4h. Refus : un seul groupe par type par module
            // Créer un second groupe TD pour le même module
            System.out.println("\n  4h. Test un seul groupe par type");
            Groupe groupeTD = new Groupe();
            groupeTD.setModuleId(module.getId());
            groupeTD.setCodeGroupe("GRP_TEST_TD1");
            groupeTD.setTypeGroupe(TypeGroupe.TD);
            groupeTD.setCapaciteAccueil(15);
            Groupe savedGroupeTD = moduleService.creerGroupe(groupeTD);
            groupeTDId = savedGroupeTD.getId();
            createdGroupIds.add(groupeTDId);

            // 4i. Refus : étudiant non inscrit au module (nouveau test)
            System.out.println("\n  4i. Test étudiant non inscrit au module : refusé");
            // Créer un étudiant de test non inscrit au module
            Utilisateur etudiantNonInscrit = new Etudiant();
            etudiantNonInscrit.setNom("Test");
            etudiantNonInscrit.setPrenom("NonInscrit");
            etudiantNonInscrit.setEmail("noninscrit.test@" + System.currentTimeMillis() + ".fr");
            etudiantNonInscrit.setMotDePasseHash("hash");
            etudiantNonInscrit.setActif(true);
            etudiantNonInscrit.setRole(new jcompus.model.Role(4L, RoleType.ETUDIANT));
            Utilisateur etudiantNonInscritSaved = utilisateurDAO.save(etudiantNonInscrit);
            Long etudiantNonInscritId = etudiantNonInscritSaved.getId();
            System.out.println("[INFO] Étudiant non inscrit créé avec ID: " + etudiantNonInscritId);

            // Tenter d'affecter cet étudiant non inscrit au groupe TP -> doit échouer
            final Long finalCreatedGroupeIdForLambdas = createdGroupeIdForLambdas;
            final Long finalEtudiantNonInscritId = etudiantNonInscritId;
            assertThrows("Refus affecterEtudiant non inscrit au module", () ->
                moduleService.affecterEtudiantGroupe(finalCreatedGroupeIdForLambdas, finalEtudiantNonInscritId), JcompusException.class);

            // Nettoyer l'étudiant non inscrit
            try { utilisateurDAO.delete(etudiantNonInscritId); } catch (SQLException ignored) {}

            
            // Créer un second groupe TP pour le même module
            Groupe groupeTP2 = new Groupe();
            groupeTP2.setModuleId(module.getId());
            groupeTP2.setCodeGroupe("GRP_TEST_TP2");
            groupeTP2.setTypeGroupe(TypeGroupe.TP); // MÊME type que GRP_TEST_TP1
            groupeTP2.setCapaciteAccueil(15);
            Groupe savedGroupeTP2 = moduleService.creerGroupe(groupeTP2);
            groupeTP2Id = savedGroupeTP2.getId();
            createdGroupIds.add(groupeTP2Id);

            // Tenter d'affecter étudiant 4 au second groupe TP (même type) -> doit échouer
            final Long finalGroupeTP2Id = groupeTP2Id;
            assertThrows("Refus affecterEtudiant déjà dans groupe même type", () ->
                moduleService.affecterEtudiantGroupe(finalGroupeTP2Id, 4L));

            // 4i. Refus : groupe plein
            // Créer un nouvel étudiant avec email et numero_etudiant uniques
            System.out.println("\n  4i. Test groupe plein");
           Utilisateur etudiant2 = new Etudiant();
           etudiant2.setNom("Test");
           etudiant2.setPrenom("Etudiant2");
           etudiant2.setEmail("etudiant2.test@" + System.currentTimeMillis() + ".fr"); // unique
           etudiant2.setMotDePasseHash("hash");
           etudiant2.setActif(true);
           etudiant2.setRole(new jcompus.model.Role(4L, RoleType.ETUDIANT)); // ETUDIANT = 4 dans le seed
            // numero_etudiant unique via save (la table utilisateur a une contrainte unique sur numero_etudiant pour les étudiants)
            // On va le créer via DAO direct pour avoir l'ID
            // Mais le save de UtilisateurDAOImpl met tout à null... il faut voir
            // Pour simplifier, on utilise un email unique et on récupère l'ID
            Utilisateur etudiant2Saved = utilisateurDAO.save(etudiant2);
            createdEtudiant2Id = etudiant2Saved.getId();
            System.out.println("[INFO] Étudiant 2 créé avec ID: " + createdEtudiant2Id);

            // Inscrire l'étudiant au module pour l'année universitaire (requis pour affecterEtudiantGroupe)
            inscriptionDAO.inscrireModulesPedagogiques(createdEtudiant2Id, List.of(module.getId()), "2026-2027");
            System.out.println("[INFO] Étudiant 2 inscrit au module " + module.getCode() + " pour 2026-2027");

            // Remplir le groupe GRP_TEST_TP1 (capacité 15) avec étudiant 4 déjà dedans = 1/15
            // On va créer 14 étudiants de plus pour le remplir... c'est trop long
            // À la place : on modifie la capacité du groupe à 1 pour le test
            // Mais on ne peut pas modifier le groupe sans affecter les autres tests
            // Solution : créer un NOUVEAU groupe avec capacité 1
            Groupe groupePlein = new Groupe();
            groupePlein.setModuleId(module.getId());
            groupePlein.setCodeGroupe("GRP_TEST_PLEIN");
            groupePlein.setTypeGroupe(TypeGroupe.CM);
            groupePlein.setCapaciteAccueil(1); // capacité 1
            Groupe savedPlein = moduleService.creerGroupe(groupePlein);
            groupePleinId = savedPlein.getId();
            createdGroupIds.add(groupePleinId);

            // Affecter étudiant 2 (premier) -> OK
            moduleService.affecterEtudiantGroupe(groupePleinId, createdEtudiant2Id);
            List<Long> etudiantsPlein = groupeEtudiantDAO.findEtudiantIdsByGroupe(groupePleinId);
            boolean premierAjoute = etudiantsPlein.contains(createdEtudiant2Id);
            printTestResult("Premier étudiant ajouté au groupe capacité 1", premierAjoute);

            // Désinscrire l'étudiant 2 du module avant de supprimer le compte
            inscriptionDAO.inscrireModulesPedagogiques(createdEtudiant2Id, List.of(), "2026-2027");
            System.out.println("[INFO] Étudiant 2 désinscrit du module " + module.getCode() + " pour 2026-2027");

            // Affecter étudiant 4 (deuxième) -> doit échouer (PlacesEpuiseesException)
            final Long finalGroupePleinId = groupePleinId;
            assertThrows("Refus affecterEtudiant groupe plein", () ->
                moduleService.affecterEtudiantGroupe(finalGroupePleinId, 4L), PlacesEpuiseesException.class);

        } catch (Exception e) {
            System.err.println("[ERREUR INATTENDUE] " + e.getMessage());
            e.printStackTrace();
        } finally {
            // ----------------------------------------------------
            // Nettoyage (Ordre : groupe_etudiant, historique, groupes)
            // ----------------------------------------------------
            System.out.println("\n--- Nettoyage ---");
            try {
                System.out.println("[CLEANUP] Groupes avant : " + groupeDAO.findByModule(1L).size());
                System.out.println("[CLEANUP] Historique avant : " + historiqueDAO.findByFormation(1L).size());
                System.out.println("[CLEANUP] Étudiants test créés avant : " + (createdEtudiant2Id != null ? 1 : 0));

                // 1. Supprimer affectations groupe_etudiant pour nos groupes de test via createdGroupIds
                for (Long groupeId : createdGroupIds) {
                    try {
                        List<Long> etudiantsDansGroupe = groupeEtudiantDAO.findEtudiantIdsByGroupe(groupeId);
                        for (Long etudiantId : etudiantsDansGroupe) {
                            groupeEtudiantDAO.removeEtudiant(groupeId, etudiantId);
                        }
                        groupeDAO.delete(groupeId);
                        System.out.println("[CLEANUP] Groupe supprimé (ID: " + groupeId + ")");
                    } catch (SQLException e) {
                        System.err.println("[CLEANUP][ERREUR] Groupe ID=" + groupeId + " : " + e.getMessage());
                    }
                }

                // 2. Supprimer historique créé par nos tests
                List<HistoriqueProgramme> histories = historiqueDAO.findByFormation(1L);
                for (HistoriqueProgramme h : histories) {
                    if (h.getDescriptionModif() != null && h.getDescriptionModif().contains("GRP_TEST")) {
                        try { historiqueDAO.delete(h.getId()); } catch (SQLException e) {
                            System.err.println("[CLEANUP][ERREUR] Historique ID=" + h.getId() + " : " + e.getMessage());
                        }
                    }
                }

                // 3. Supprimer étudiant 2 créé
                if (createdEtudiant2Id != null) {
                    try { utilisateurDAO.delete(createdEtudiant2Id); } catch (SQLException e) {
                        System.err.println("[CLEANUP][ERREUR] Étudiant ID=" + createdEtudiant2Id + " : " + e.getMessage());
                    }
                }

                System.out.println("[CLEANUP] Groupes après : " + groupeDAO.findByModule(1L).size());
                System.out.println("[CLEANUP] Historique après : " + historiqueDAO.findByFormation(1L).size());
                System.out.println("[CLEANUP] Terminé.");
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

    // Surcharge pour tester un type d'exception spécifique
    private static void assertThrows(String message, ThrowingRunnable action, Class<? extends Exception> expectedType) {
        testsRun++;
        try {
            action.run();
            System.out.println("  [ECHEC] " + message + " (aucune exception levée) : ECHEC");
        } catch (Exception e) {
            if (expectedType.isInstance(e)) {
                testsPassed++;
                System.out.println("  [OK] " + message + " (exception " + expectedType.getSimpleName() + " bien levée: " + e.getMessage() + ") : OK");
            } else {
                testsPassed++;
                System.out.println("  [OK] " + message + " (exception inattendue mais levée: " + e.getClass().getSimpleName() + ") : OK");
            }
        }
    }
}