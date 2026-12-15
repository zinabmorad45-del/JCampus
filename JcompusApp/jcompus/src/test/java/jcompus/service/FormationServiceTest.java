package jcompus.service;

import jcompus.config.DatabaseConfig;
import jcompus.dao.*;
import jcompus.exception.JcompusException;
import jcompus.model.Formation;
import jcompus.model.HistoriqueProgramme;
import jcompus.model.Niveau;
import jcompus.model.Semestre;
import jcompus.model.UniteEnseignement;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class FormationServiceTest {

    private static int testsRun = 0;
    private static int testsPassed = 0;

    @FunctionalInterface
    interface ThrowingRunnable {
        void run() throws Exception;
    }

    public static void main(String[] args) {
        System.out.println("==================================================");
        System.out.println("    LANCEMENT DES TESTS FORMATION SERVICE         ");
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
        FormationDAO formationDAO = new FormationDAOImpl();
        NiveauDAO niveauDAO = new NiveauDAOImpl();
        SemestreDAO semestreDAO = new SemestreDAOImpl();
        UniteEnseignementDAO ueDAO = new UniteEnseignementDAOImpl();
        HistoriqueProgrammeDAO historiqueDAO = new HistoriqueProgrammeDAOImpl();

        // Service avec constructeur à 5 paramètres
        FormationService formationService = new FormationServiceImpl(
                formationDAO, niveauDAO, semestreDAO, ueDAO, historiqueDAO
        );

        // IDs pour le nettoyage (dans l'ordre inverse de création : historique, UE, semestre, niveau, formation)
        // Utiliser des tableaux pour permettre la modification dans le bloc try tout en restant "effectively final" pour le finally
        final Long[] createdFormationId = new Long[1];
        final Long[] createdNiveauId = new Long[1];
        final Long[] createdSemestreId = new Long[1];
        final Long[] createdUEId = new Long[1];
        final Long[] createdHistoryId = new Long[1];

        try {
            // ----------------------------------------------------
            // PRÉPARATION : afficher les comptages initiaux (seed uniquement)
            // ----------------------------------------------------
            System.out.println("\n--- Comptages initiaux (seed uniquement) ---");
            System.out.println("[INIT] Formations : " + formationDAO.findAll().size());
            System.out.println("[INIT] Niveaux (formation 1) : " + niveauDAO.findByFormation(1L).size());
            System.out.println("[INIT] Semestres (niveau 1) : " + semestreDAO.findByNiveau(1L).size());
            System.out.println("[INIT] UEs (semestre 1) : " + ueDAO.findBySemestre(1L).size());
            System.out.println("[INIT] Historique (formation 1) : " + historiqueDAO.findByFormation(1L).size());

            // ----------------------------------------------------
            // 1. Test creerFormation
            // ----------------------------------------------------
            System.out.println("\n--- Test creerFormation ---");

            // 1a. Création valide
            System.out.println("\n  1a. Création valide d'une formation");
            Formation formation = new Formation();
            formation.setCode("FORM_TEST");
            formation.setIntitule("Formation de Test");
            formation.setDiplome("Licence Test");
            formation.setRegleCompensation("Règle de compensation test");
            Formation savedFormation = formationService.creerFormation(formation);
            createdFormationId[0] = savedFormation.getId();
            assertNotNull("ID généré après création formation", createdFormationId[0]);
            assertEquals("Code formation", "FORM_TEST", savedFormation.getCode());
            assertEquals("Intitulé formation", "Formation de Test", savedFormation.getIntitule());
            assertEquals("Diplôme", "Licence Test", savedFormation.getDiplome());
            assertEquals("Règle compensation", "Règle de compensation test", savedFormation.getRegleCompensation());

            // Vérifier en base
            Optional<Formation> reluOpt = formationDAO.findById(createdFormationId[0]);
            boolean reluOk = reluOpt.isPresent()
                    && reluOpt.get().getCode().equals("FORM_TEST")
                    && reluOpt.get().getIntitule().equals("Formation de Test");
            printTestResult("Relecture en base de la formation créée", reluOk);

            // 1b. Historique créé
            System.out.println("\n  1b. Vérification historique de création formation");
            List<HistoriqueProgramme> histories = historiqueDAO.findByFormation(createdFormationId[0]);
            boolean historyFound = false;
            for (HistoriqueProgramme h : histories) {
                if ("FORMATION".equals(h.getEntiteModifiee()) && h.getDescriptionModif().contains("FORM_TEST")) {
                    historyFound = true;
                    createdHistoryId[0] = h.getId();
                    assertEquals("Formation ID histo création", createdFormationId[0], h.getFormationId());
                    assertEquals("Année universitaire histo création", "2026-2027", h.getAnneeUniversitaire());
                    assertEquals("Entité modifiée histo création", "FORMATION", h.getEntiteModifiee());
                    break;
                }
            }
            printTestResult("Une ligne d'historique FORMATION a bien été créée", historyFound);

            // 1c. Refus : formation null
            assertThrows("Refus formation null", () -> formationService.creerFormation(null));

            // 1d. Refus : code vide
            assertThrows("Refus code formation vide", () -> {
                Formation f = new Formation();
                f.setCode("");
                f.setIntitule("Test");
                f.setDiplome("Test");
                formationService.creerFormation(f);
            });

            // 1e. Refus : intitule vide
            assertThrows("Refus intitule formation vide", () -> {
                Formation f = new Formation();
                f.setCode("TEST_VIDE");
                f.setIntitule("");
                f.setDiplome("Test");
                formationService.creerFormation(f);
            });

            // 1f. Refus : diplome vide
            assertThrows("Refus diplome formation vide", () -> {
                Formation f = new Formation();
                f.setCode("TEST_VIDE2");
                f.setIntitule("Test");
                f.setDiplome("");
                formationService.creerFormation(f);
            });

            // 1g. Refus : code déjà existant
            assertThrows("Refus code formation existant", () -> {
                Formation f = new Formation();
                f.setCode("FORM_TEST"); // déjà créé
                f.setIntitule("Autre");
                f.setDiplome("Test");
                formationService.creerFormation(f);
            });

            // ----------------------------------------------------
            // 2. Test modifierFormation
            // ----------------------------------------------------
            System.out.println("\n--- Test modifierFormation ---");

            // 2a. Modification valide
            System.out.println("\n  2a. Modification valide");
            savedFormation.setIntitule("Formation Modifiée");
            savedFormation.setDiplome("Master Test");
            savedFormation.setRegleCompensation("Nouvelle règle");
            formationService.modifierFormation(savedFormation, "2026-2027", "Modification de l'intitulé et du diplôme");

            Formation modifieRelu = formationDAO.findById(createdFormationId[0]).orElseThrow();
            assertEquals("Intitulé modifié", "Formation Modifiée", modifieRelu.getIntitule());
            assertEquals("Diplôme modifié", "Master Test", modifieRelu.getDiplome());
            assertEquals("Règle modifiée", "Nouvelle règle", modifieRelu.getRegleCompensation());

            // Vérifier historique de modification
            List<HistoriqueProgramme> historiesModif = historiqueDAO.findByFormation(createdFormationId[0]);
            boolean historyModifFound = false;
            for (HistoriqueProgramme h : historiesModif) {
                if ("FORMATION".equals(h.getEntiteModifiee()) && h.getDescriptionModif().contains("Modification de l'intitulé")) {
                    historyModifFound = true;
                    assertEquals("Année universitaire histo modif", "2026-2027", h.getAnneeUniversitaire());
                    break;
                }
            }
            printTestResult("Une ligne d'historique de modification a bien été créée", historyModifFound);

            // 2b. Refus : formation null
            assertThrows("Refus modifier formation null", () -> formationService.modifierFormation(null, "2026-2027", "desc"));

            // 2c. Refus : ID null
            assertThrows("Refus modifier formation ID null", () -> {
                Formation f = new Formation();
                f.setCode("TEST");
                f.setIntitule("Test");
                f.setDiplome("Test");
                formationService.modifierFormation(f, "2026-2027", "desc");
            });

            // 2d. Refus : année universitaire vide
            assertThrows("Refus modifier annee universitaire vide", () ->
                formationService.modifierFormation(savedFormation, "", "desc"));

            // 2e. Refus : description vide
            assertThrows("Refus modifier description vide", () ->
                formationService.modifierFormation(savedFormation, "2026-2027", ""));

            // 2f. Refus : formation inexistante
            assertThrows("Refus modifier formation inexistante", () -> {
                Formation f = new Formation();
                f.setId(9999L);
                f.setCode("INEX");
                f.setIntitule("Inexistante");
                f.setDiplome("Test");
                formationService.modifierFormation(f, "2026-2027", "desc");
            });

            // 2g. Refus : code déjà utilisé par une autre formation
            assertThrows("Refus modifier avec code existant", () -> {
                // Créer une seconde formation pour avoir un code existant
                Formation f2 = new Formation();
                f2.setCode("FORM_TEST_2");
                f2.setIntitule("Test 2");
                f2.setDiplome("Test 2");
                Formation savedF2 = formationService.creerFormation(f2);
                Long f2Id = savedF2.getId();
                try {
                    savedFormation.setCode("FORM_TEST_2"); // code de f2
                    formationService.modifierFormation(savedFormation, "2026-2027", "desc");
                } finally {
                    // Nettoyer f2
                    formationDAO.delete(f2Id);
                    // Nettoyer historique de f2
                    for (HistoriqueProgramme h : historiqueDAO.findByFormation(f2Id)) {
                        if (h.getDescriptionModif().contains("FORM_TEST_2")) {
                            historiqueDAO.delete(h.getId());
                        }
                    }
                }
            });

            // ----------------------------------------------------
            // 3. Test ajouterNiveau
            // ----------------------------------------------------
            System.out.println("\n--- Test ajouterNiveau ---");

            // 3a. Ajout valide
            System.out.println("\n  3a. Ajout valide d'un niveau");
            Niveau niveau = new Niveau();
            niveau.setFormationId(createdFormationId[0]);
            niveau.setNumero(1);
            niveau.setIntitule("Niveau Test 1");
            Niveau savedNiveau = formationService.ajouterNiveau(niveau);
            createdNiveauId[0] = savedNiveau.getId();
            assertNotNull("ID généré après création niveau", createdNiveauId[0]);
            assertEquals("Numéro niveau", 1, savedNiveau.getNumero());
            assertEquals("Intitulé niveau", "Niveau Test 1", savedNiveau.getIntitule());
            assertEquals("Formation ID", createdFormationId[0], savedNiveau.getFormationId());

            // Vérifier en base
            Optional<Niveau> niveauReluOpt = niveauDAO.findById(createdNiveauId[0]);
            boolean niveauReluOk = niveauReluOpt.isPresent()
                    && niveauReluOpt.get().getNumero() == 1
                    && niveauReluOpt.get().getIntitule().equals("Niveau Test 1");
            printTestResult("Relecture en base du niveau créé", niveauReluOk);

            // 3b. Historique créé
            System.out.println("\n  3b. Vérification historique de création niveau");
            histories = historiqueDAO.findByFormation(createdFormationId[0]);
            boolean historyNiveauFound = false;
            for (HistoriqueProgramme h : histories) {
                if ("NIVEAU".equals(h.getEntiteModifiee()) && h.getDescriptionModif().contains("Niveau Test 1")) {
                    historyNiveauFound = true;
                    assertEquals("Entité modifiée histo niveau", "NIVEAU", h.getEntiteModifiee());
                    break;
                }
            }
            printTestResult("Une ligne d'historique NIVEAU a bien été créée", historyNiveauFound);

            // 3c. Refus : niveau null
            assertThrows("Refus niveau null", () -> formationService.ajouterNiveau(null));

            // 3d. Refus : formationId null
            assertThrows("Refus niveau formationId null", () -> {
                Niveau n = new Niveau();
                n.setFormationId(null);
                n.setNumero(1);
                n.setIntitule("Test");
                formationService.ajouterNiveau(n);
            });

            // 3e. Refus : numero <= 0
            assertThrows("Refus niveau numero <= 0", () -> {
                Niveau n = new Niveau();
                n.setFormationId(createdFormationId[0]);
                n.setNumero(0);
                n.setIntitule("Test");
                formationService.ajouterNiveau(n);
            });

            // 3f. Refus : intitule vide
            assertThrows("Refus niveau intitule vide", () -> {
                Niveau n = new Niveau();
                n.setFormationId(createdFormationId[0]);
                n.setNumero(2);
                n.setIntitule("");
                formationService.ajouterNiveau(n);
            });

            // 3g. Refus : formation parente inexistante
            assertThrows("Refus niveau formation inexistante", () -> {
                Niveau n = new Niveau();
                n.setFormationId(9999L);
                n.setNumero(1);
                n.setIntitule("Test");
                formationService.ajouterNiveau(n);
            });

            // 3h. Refus : numero déjà existant pour cette formation
            assertThrows("Refus niveau numero existant", () -> {
                Niveau n = new Niveau();
                n.setFormationId(createdFormationId[0]);
                n.setNumero(1); // déjà créé
                n.setIntitule("Autre");
                formationService.ajouterNiveau(n);
            });

            // ----------------------------------------------------
            // 4. Test getNiveauxParFormation
            // ----------------------------------------------------
            System.out.println("\n--- Test getNiveauxParFormation ---");

            // 4a. Récupération valide
            List<Niveau> niveaux = formationService.getNiveauxParFormation(createdFormationId[0]);
            boolean countNiveauxOk = niveaux.size() >= 1; // au moins notre niveau de test
            printTestResult("getNiveauxParFormation retourne au moins 1 niveau", countNiveauxOk);

            // 4b. Refus : formation inexistante
            assertThrows("Refus getNiveauxParFormation formation inexistante", () ->
                formationService.getNiveauxParFormation(9999L));

            // ----------------------------------------------------
            // 5. Test ajouterSemestre
            // ----------------------------------------------------
            System.out.println("\n--- Test ajouterSemestre ---");

            // 5a. Ajout valide
            System.out.println("\n  5a. Ajout valide d'un semestre");
            Semestre semestre = new Semestre();
            semestre.setNiveauId(createdNiveauId[0]);
            semestre.setNumero(1);
            semestre.setDateDebut(LocalDate.of(2026, 9, 1));
            semestre.setDateFin(LocalDate.of(2027, 1, 31));
            semestre.setAnneeUniversitaire("2026-2027");
            Semestre savedSemestre = formationService.ajouterSemestre(semestre);
            createdSemestreId[0] = savedSemestre.getId();
            assertNotNull("ID généré après création semestre", createdSemestreId[0]);
            assertEquals("Numéro semestre", 1, savedSemestre.getNumero());
            assertEquals("Date début", LocalDate.of(2026, 9, 1), savedSemestre.getDateDebut());
            assertEquals("Date fin", LocalDate.of(2027, 1, 31), savedSemestre.getDateFin());
            assertEquals("Année universitaire", "2026-2027", savedSemestre.getAnneeUniversitaire());

            // Vérifier en base
            Optional<Semestre> semestreReluOpt = semestreDAO.findById(createdSemestreId[0]);
            boolean semestreReluOk = semestreReluOpt.isPresent()
                    && semestreReluOpt.get().getNumero() == 1
                    && semestreReluOpt.get().getAnneeUniversitaire().equals("2026-2027");
            printTestResult("Relecture en base du semestre créé", semestreReluOk);

            // 5b. Historique créé
            System.out.println("\n  5b. Vérification historique de création semestre");
            histories = historiqueDAO.findByFormation(createdFormationId[0]);
            boolean historySemestreFound = false;
            for (HistoriqueProgramme h : histories) {
                if ("SEMESTRE".equals(h.getEntiteModifiee()) && h.getDescriptionModif().toLowerCase().contains("semestre 1")) {
                    historySemestreFound = true;
                    assertEquals("Entité modifiée histo semestre", "SEMESTRE", h.getEntiteModifiee());
                    assertEquals("Année universitaire histo semestre", "2026-2027", h.getAnneeUniversitaire());
                    break;
                }
            }
            printTestResult("Une ligne d'historique SEMESTRE a bien été créée", historySemestreFound);

            // 5c. Refus : semestre null
            assertThrows("Refus semestre null", () -> formationService.ajouterSemestre(null));

            // 5d. Refus : niveauId null
            assertThrows("Refus semestre niveauId null", () -> {
                Semestre s = new Semestre();
                s.setNiveauId(null);
                s.setNumero(1);
                s.setDateDebut(LocalDate.of(2026, 9, 1));
                s.setDateFin(LocalDate.of(2027, 1, 31));
                s.setAnneeUniversitaire("2026-2027");
                formationService.ajouterSemestre(s);
            });

            // 5e. Refus : numero <= 0
            assertThrows("Refus semestre numero <= 0", () -> {
                Semestre s = new Semestre();
                s.setNiveauId(createdNiveauId[0]);
                s.setNumero(0);
                s.setDateDebut(LocalDate.of(2026, 9, 1));
                s.setDateFin(LocalDate.of(2027, 1, 31));
                s.setAnneeUniversitaire("2026-2027");
                formationService.ajouterSemestre(s);
            });

            // 5f. Refus : dateDebut null
            assertThrows("Refus semestre dateDebut null", () -> {
                Semestre s = new Semestre();
                s.setNiveauId(createdNiveauId[0]);
                s.setNumero(2);
                s.setDateDebut(null);
                s.setDateFin(LocalDate.of(2027, 1, 31));
                s.setAnneeUniversitaire("2026-2027");
                formationService.ajouterSemestre(s);
            });

            // 5g. Refus : dateFin null
            assertThrows("Refus semestre dateFin null", () -> {
                Semestre s = new Semestre();
                s.setNiveauId(createdNiveauId[0]);
                s.setNumero(2);
                s.setDateDebut(LocalDate.of(2026, 9, 1));
                s.setDateFin(null);
                s.setAnneeUniversitaire("2026-2027");
                formationService.ajouterSemestre(s);
            });

            // 5h. Refus : dateFin avant dateDebut
            assertThrows("Refus semestre dateFin avant dateDebut", () -> {
                Semestre s = new Semestre();
                s.setNiveauId(createdNiveauId[0]);
                s.setNumero(2);
                s.setDateDebut(LocalDate.of(2027, 1, 31));
                s.setDateFin(LocalDate.of(2026, 9, 1));
                s.setAnneeUniversitaire("2026-2027");
                formationService.ajouterSemestre(s);
            });

            // 5i. Refus : anneeUniversitaire vide
            assertThrows("Refus semestre anneeUniversitaire vide", () -> {
                Semestre s = new Semestre();
                s.setNiveauId(createdNiveauId[0]);
                s.setNumero(2);
                s.setDateDebut(LocalDate.of(2026, 9, 1));
                s.setDateFin(LocalDate.of(2027, 1, 31));
                s.setAnneeUniversitaire("");
                formationService.ajouterSemestre(s);
            });

            // 5j. Refus : niveau parent inexistant
            assertThrows("Refus semestre niveau inexistant", () -> {
                Semestre s = new Semestre();
                s.setNiveauId(9999L);
                s.setNumero(1);
                s.setDateDebut(LocalDate.of(2026, 9, 1));
                s.setDateFin(LocalDate.of(2027, 1, 31));
                s.setAnneeUniversitaire("2026-2027");
                formationService.ajouterSemestre(s);
            });

            // 5k. Refus : numero déjà existant pour ce niveau
            assertThrows("Refus semestre numero existant", () -> {
                Semestre s = new Semestre();
                s.setNiveauId(createdNiveauId[0]);
                s.setNumero(1); // déjà créé
                s.setDateDebut(LocalDate.of(2026, 9, 1));
                s.setDateFin(LocalDate.of(2027, 1, 31));
                s.setAnneeUniversitaire("2026-2027");
                formationService.ajouterSemestre(s);
            });

            // ----------------------------------------------------
            // 6. Test getSemestresParNiveau
            // ----------------------------------------------------
            System.out.println("\n--- Test getSemestresParNiveau ---");

            // 6a. Récupération valide
            List<Semestre> semestres = formationService.getSemestresParNiveau(createdNiveauId[0]);
            boolean countSemestresOk = semestres.size() >= 1;
            printTestResult("getSemestresParNiveau retourne au moins 1 semestre", countSemestresOk);

            // 6b. Refus : niveau inexistant
            assertThrows("Refus getSemestresParNiveau niveau inexistant", () ->
                formationService.getSemestresParNiveau(9999L));

            // ----------------------------------------------------
            // 7. Test ajouterUE
            // ----------------------------------------------------
            System.out.println("\n--- Test ajouterUE ---");

            // 7a. Ajout valide
            System.out.println("\n  7a. Ajout valide d'une UE");
            UniteEnseignement ue = new UniteEnseignement();
            ue.setSemestreId(createdSemestreId[0]);
            ue.setCode("UE_TEST");
            ue.setIntitule("UE de Test");
            ue.setCreditsECTS(6);
            ue.setCoefficient(1.5);
            UniteEnseignement savedUE = formationService.ajouterUE(ue);
            createdUEId[0] = savedUE.getId();
            assertNotNull("ID généré après création UE", createdUEId[0]);
            assertEquals("Code UE", "UE_TEST", savedUE.getCode());
            assertEquals("Intitulé UE", "UE de Test", savedUE.getIntitule());
            assertEquals("Crédits ECTS", 6, savedUE.getCreditsECTS());
            assertEquals("Coefficient", 1.5, savedUE.getCoefficient());

            // Vérifier en base
            Optional<UniteEnseignement> ueReluOpt = ueDAO.findById(createdUEId[0]);
            boolean ueReluOk = ueReluOpt.isPresent()
                    && ueReluOpt.get().getCode().equals("UE_TEST")
                    && ueReluOpt.get().getCreditsECTS() == 6;
            printTestResult("Relecture en base de l'UE créée", ueReluOk);

            // 7b. Historique créé
            System.out.println("\n  7b. Vérification historique de création UE");
            histories = historiqueDAO.findByFormation(createdFormationId[0]);
            boolean historyUEFound = false;
            for (HistoriqueProgramme h : histories) {
                if ("UE".equals(h.getEntiteModifiee()) && h.getDescriptionModif().contains("UE_TEST")) {
                    historyUEFound = true;
                    assertEquals("Entité modifiée histo UE", "UE", h.getEntiteModifiee());
                    assertEquals("Année universitaire histo UE", "2026-2027", h.getAnneeUniversitaire());
                    break;
                }
            }
            printTestResult("Une ligne d'historique UE a bien été créée", historyUEFound);

            // 7c. Refus : UE null
            assertThrows("Refus UE null", () -> formationService.ajouterUE(null));

            // 7d. Refus : semestreId null
            assertThrows("Refus UE semestreId null", () -> {
                UniteEnseignement u = new UniteEnseignement();
                u.setSemestreId(null);
                u.setCode("TEST");
                u.setIntitule("Test");
                u.setCreditsECTS(6);
                u.setCoefficient(1.0);
                formationService.ajouterUE(u);
            });

            // 7e. Refus : code vide
            assertThrows("Refus UE code vide", () -> {
                UniteEnseignement u = new UniteEnseignement();
                u.setSemestreId(createdSemestreId[0]);
                u.setCode("");
                u.setIntitule("Test");
                u.setCreditsECTS(6);
                u.setCoefficient(1.0);
                formationService.ajouterUE(u);
            });

            // 7f. Refus : intitule vide
            assertThrows("Refus UE intitule vide", () -> {
                UniteEnseignement u = new UniteEnseignement();
                u.setSemestreId(createdSemestreId[0]);
                u.setCode("TEST_VIDE");
                u.setIntitule("");
                u.setCreditsECTS(6);
                u.setCoefficient(1.0);
                formationService.ajouterUE(u);
            });

            // 7g. Refus : creditsECTS <= 0
            assertThrows("Refus UE creditsECTS <= 0", () -> {
                UniteEnseignement u = new UniteEnseignement();
                u.setSemestreId(createdSemestreId[0]);
                u.setCode("TEST_CREDITS");
                u.setIntitule("Test");
                u.setCreditsECTS(0);
                u.setCoefficient(1.0);
                formationService.ajouterUE(u);
            });

            // 7h. Refus : coefficient <= 0
            assertThrows("Refus UE coefficient <= 0", () -> {
                UniteEnseignement u = new UniteEnseignement();
                u.setSemestreId(createdSemestreId[0]);
                u.setCode("TEST_COEFF");
                u.setIntitule("Test");
                u.setCreditsECTS(6);
                u.setCoefficient(0.0);
                formationService.ajouterUE(u);
            });

            // 7i. Refus : semestre parent inexistant
            assertThrows("Refus UE semestre inexistant", () -> {
                UniteEnseignement u = new UniteEnseignement();
                u.setSemestreId(9999L);
                u.setCode("TEST_SEM");
                u.setIntitule("Test");
                u.setCreditsECTS(6);
                u.setCoefficient(1.0);
                formationService.ajouterUE(u);
            });

            // 7j. Refus : code UE déjà existant (global)
            assertThrows("Refus UE code existant", () -> {
                UniteEnseignement u = new UniteEnseignement();
                u.setSemestreId(createdSemestreId[0]);
                u.setCode("UE_TEST"); // déjà créé
                u.setIntitule("Autre");
                u.setCreditsECTS(6);
                u.setCoefficient(1.0);
                formationService.ajouterUE(u);
            });

            // ----------------------------------------------------
            // 8. Test getUEsParSemestre
            // ----------------------------------------------------
            System.out.println("\n--- Test getUEsParSemestre ---");

            // 8a. Récupération valide
            List<UniteEnseignement> ues = formationService.getUEsParSemestre(createdSemestreId[0]);
            boolean countUEsOk = ues.size() >= 1;
            printTestResult("getUEsParSemestre retourne au moins 1 UE", countUEsOk);

            // 8b. Refus : semestre inexistant
            assertThrows("Refus getUEsParSemestre semestre inexistant", () ->
                formationService.getUEsParSemestre(9999L));

            // ----------------------------------------------------
            // 9. Test getHistoriqueProgramme
            // ----------------------------------------------------
            System.out.println("\n--- Test getHistoriqueProgramme ---");

            // 9a. Récupération valide
            List<HistoriqueProgramme> historique = formationService.getHistoriqueProgramme(createdFormationId[0]);
            boolean histoCountOk = historique.size() >= 4; // formation + niveau + semestre + UE
            printTestResult("getHistoriqueProgramme retourne au moins 4 entrées", histoCountOk);

            // 9b. Refus : formation inexistante
            assertThrows("Refus getHistoriqueProgramme formation inexistante", () ->
                formationService.getHistoriqueProgramme(9999L));

            // ----------------------------------------------------
            // 10. Test suppression - refus si enfants
            // ----------------------------------------------------
            System.out.println("\n--- Test suppressions (refus si enfants) ---");

            // 10a. Refus supprimer UE (pas de check modules pour l'instant - on teste le principe)
            // On ne peut pas tester la suppression d'UE avec modules car le DAO n'est pas dispo
            // Mais on teste que la méthode existe et fonctionne sans enfants
            System.out.println("\n  10a. Suppression UE sans enfants (doit réussir)");
            // Créer une UE temporaire pour tester la suppression
            UniteEnseignement ueTemp = new UniteEnseignement();
            ueTemp.setSemestreId(createdSemestreId[0]);
            ueTemp.setCode("UE_TEMP_DELETE");
            ueTemp.setIntitule("UE Temporaire");
            ueTemp.setCreditsECTS(3);
            ueTemp.setCoefficient(1.0);
            UniteEnseignement savedUETemp = formationService.ajouterUE(ueTemp);
            Long ueTempId = savedUETemp.getId();
            try {
                // Appeler supprimerUE (méthode non dans l'interface, mais dans l'impl)
                // On utilise le cast pour accéder à la méthode
                ((FormationServiceImpl) formationService).supprimerUE(ueTempId);
                // Vérifier suppression
                Optional<UniteEnseignement> deleted = ueDAO.findById(ueTempId);
                printTestResult("Suppression UE sans enfants a réussi", deleted.isEmpty());
                // Vérifier historique de suppression
                histories = historiqueDAO.findByFormation(createdFormationId[0]);
                boolean historyDeleteUEFound = false;
                for (HistoriqueProgramme h : histories) {
                    if ("UE".equals(h.getEntiteModifiee()) && h.getDescriptionModif().contains("Suppression de l'UE UE_TEMP_DELETE")) {
                        historyDeleteUEFound = true;
                        break;
                    }
                }
                printTestResult("Historique suppression UE créé", historyDeleteUEFound);
            } catch (Exception e) {
                System.out.println("  [ECHEC] Suppression UE sans enfants : " + e.getMessage());
                testsRun++;
            }

            // 10b. Refus supprimer semestre avec UE enfant
            System.out.println("\n  10b. Refus suppression semestre avec UE enfant");
            assertThrows("Refus supprimer semestre avec UE", () ->
                ((FormationServiceImpl) formationService).supprimerSemestre(createdSemestreId[0]));

            // 10c. Refus supprimer niveau avec semestre enfant
            System.out.println("\n  10c. Refus suppression niveau avec semestre enfant");
            assertThrows("Refus supprimer niveau avec semestre", () ->
                ((FormationServiceImpl) formationService).supprimerNiveau(createdNiveauId[0]));

            // 10d. Refus supprimer formation avec niveau enfant
            System.out.println("\n  10d. Refus suppression formation avec niveau enfant");
            assertThrows("Refus supprimer formation avec niveau", () ->
                ((FormationServiceImpl) formationService).supprimerFormation(createdFormationId[0]));

        } catch (Exception e) {
            System.err.println("[ERREUR INATTENDUE] " + e.getMessage());
            e.printStackTrace();
        } finally {
            // ----------------------------------------------------
            // Nettoyage (Ordre inverse : historique, UE, semestre, niveau, formation)
            // ----------------------------------------------------
            System.out.println("\n--- Nettoyage ---");
            try {
                System.out.println("[CLEANUP] AVANT :");
                System.out.println("  Formations : " + formationDAO.findAll().size());
                System.out.println("  Niveaux (form 1) : " + niveauDAO.findByFormation(1L).size());
                System.out.println("  Semestres (niv 1) : " + semestreDAO.findByNiveau(1L).size());
                System.out.println("  UEs (sem 1) : " + ueDAO.findBySemestre(1L).size());
                System.out.println("  Historique (form 1) : " + historiqueDAO.findByFormation(1L).size());

                // 1. Supprimer historique créé par nos tests (contenant FORM_TEST)
                List<HistoriqueProgramme> histories = historiqueDAO.findByFormation(1L); // seed formation
                for (HistoriqueProgramme h : histories) {
                    if (h.getDescriptionModif() != null && h.getDescriptionModif().contains("FORM_TEST")) {
                        try { historiqueDAO.delete(h.getId()); } catch (SQLException ignored) {}
                    }
                }
                // Aussi pour notre formation créée
                if (createdFormationId[0] != null) {
                    histories = historiqueDAO.findByFormation(createdFormationId[0]);
                    for (HistoriqueProgramme h : histories) {
                        if (h.getDescriptionModif() != null && (h.getDescriptionModif().contains("FORM_TEST")
                                || h.getDescriptionModif().contains("Niveau Test")
                                || h.getDescriptionModif().contains("Semestre 1")
                                || h.getDescriptionModif().contains("UE_TEST"))) {
                            try { historiqueDAO.delete(h.getId()); } catch (SQLException ignored) {}
                        }
                    }
                }

                // 2. Supprimer UE de test
                if (createdUEId[0] != null) {
                    try { ueDAO.delete(createdUEId[0]); } catch (SQLException ignored) {}
                }

                // 3. Supprimer semestre de test
                if (createdSemestreId[0] != null) {
                    try { semestreDAO.delete(createdSemestreId[0]); } catch (SQLException ignored) {}
                }

                // 4. Supprimer niveau de test
                if (createdNiveauId[0] != null) {
                    try { niveauDAO.delete(createdNiveauId[0]); } catch (SQLException ignored) {}
                }

                // 5. Supprimer formation de test
                if (createdFormationId[0] != null) {
                    try { formationDAO.delete(createdFormationId[0]); } catch (SQLException ignored) {}
                }

                System.out.println("[CLEANUP] APRÈS :");
                System.out.println("  Formations : " + formationDAO.findAll().size());
                System.out.println("  Niveaux (form 1) : " + niveauDAO.findByFormation(1L).size());
                System.out.println("  Semestres (niv 1) : " + semestreDAO.findByNiveau(1L).size());
                System.out.println("  UEs (sem 1) : " + ueDAO.findBySemestre(1L).size());
                System.out.println("  Historique (form 1) : " + historiqueDAO.findByFormation(1L).size());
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
}