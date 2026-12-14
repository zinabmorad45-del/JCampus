package jcompus;

import jcompus.annotation.AuditProxyFactory;
import jcompus.config.DatabaseConfig;
import jcompus.dao.BulletinDAO;
import jcompus.dao.BulletinDAOImpl;
import jcompus.dao.DeliberationDAO;
import jcompus.dao.DeliberationDAOImpl;
import jcompus.dao.EvaluationDAO;
import jcompus.dao.EvaluationDAOImpl;
import jcompus.dao.HistoriqueNoteDAOImpl;
import jcompus.dao.ModuleDAO;
import jcompus.dao.ModuleDAOImpl;
import jcompus.dao.NoteDAO;
import jcompus.dao.NoteDAOImpl;
import jcompus.dao.ReclamationNoteDAOImpl;
import jcompus.dao.ResultatDAO;
import jcompus.dao.ResultatDAOImpl;
import jcompus.dao.SemestreDAO;
import jcompus.dao.SemestreDAOImpl;
import jcompus.dao.UniteEnseignementDAO;
import jcompus.dao.UniteEnseignementDAOImpl;
import jcompus.exception.JcompusException;
import jcompus.model.Bulletin;
import jcompus.model.Deliberation;
import jcompus.model.Evaluation;
import jcompus.model.ResultatModule;
import jcompus.model.ResultatSemestre;
import jcompus.model.ResultatUE;
import jcompus.model.enums.DecisionAcademique;
import jcompus.model.enums.DecisionJury;
import jcompus.model.enums.TypeModalite;
import jcompus.model.enums.TypeSession;
import jcompus.pattern.strategy.MoyennePondereeLmdStrategy;
import jcompus.reactive.JcompusEventBus;
import jcompus.service.DeliberationBulletinService;
import jcompus.service.DeliberationBulletinServiceImpl;
import jcompus.service.EvaluationService;
import jcompus.service.EvaluationServiceImpl;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Map;
import java.util.List;

/**
 * Test manuel de DeliberationBulletinService (5 scénarios).
 * Toutes les données de test portent l'année "T4-..." et sont supprimées avant et après.
 * Programme de test manuel (nécessite la base PostgreSQL locale). */
public class TestDeliberationChaouki {

    private static int ok = 0;
    private static int ko = 0;

    @FunctionalInterface
    private interface Action {
        void run() throws Exception;
    }

    private static void verifier(String libelle, boolean condition) {
        if (condition) {
            ok++;
            System.out.println("  [OK] " + libelle);
        } else {
            ko++;
            System.out.println("  [KO] " + libelle);
        }
    }

    private static void attendre(String libelle, Class<? extends Exception> type, Action action) {
        try {
            action.run();
            verifier(libelle + " (aucune exception levée !)", false);
        } catch (Exception e) {
            verifier(libelle + " -> " + e.getClass().getSimpleName(), type.isInstance(e));
        }
    }

    private static boolean proche(double a, double b) {
        return Math.abs(a - b) < 0.01;
    }

    /** Exécute un SELECT ou un INSERT ... RETURNING id et renvoie la première colonne. */
    private static Long unId(String sql) throws SQLException {
        try (Connection c = DatabaseConfig.getInstance().getConnection();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery(sql)) {
            if (!rs.next()) {
                return null;
            }
            long v = rs.getLong(1);
            return rs.wasNull() ? null : v;
        }
    }

    private static void executer(String sql) throws SQLException {
        try (Connection c = DatabaseConfig.getInstance().getConnection();
             Statement s = c.createStatement()) {
            s.executeUpdate(sql);
        }
    }

    // ---------- Données de test ----------

    private static void nettoyer() throws SQLException {
        String etudiants = "(SELECT id FROM utilisateur WHERE email LIKE 't4-%@test.local')";
        executer("DELETE FROM deliberation WHERE annee_universitaire LIKE 'T4-%'");
        executer("DELETE FROM bulletin WHERE etudiant_id IN " + etudiants);
        executer("DELETE FROM resultat WHERE etudiant_id IN " + etudiants);
        executer("DELETE FROM historique_note WHERE note_id IN (SELECT id FROM note WHERE etudiant_id IN " + etudiants + ")");
        executer("DELETE FROM note WHERE etudiant_id IN " + etudiants);
        executer("DELETE FROM evaluation WHERE module_id IN (SELECT id FROM module WHERE code LIKE 'T4-%')");
        executer("DELETE FROM module WHERE code LIKE 'T4-%'");
        executer("DELETE FROM unite_enseignement WHERE code LIKE 'T4-%'");
        executer("DELETE FROM semestre WHERE annee_universitaire LIKE 'T4-%'");
        executer("DELETE FROM utilisateur WHERE email LIKE 't4-%@test.local'");
    }

    private static Long creerEtudiant(int n) throws SQLException {
        return unId("INSERT INTO utilisateur (type_utilisateur, nom, prenom, email, mot_de_passe_hash, role_id, numero_etudiant) "
                + "SELECT 'ETUDIANT', 'TestM4', 'Etudiant" + n + "', 't4-etu" + n + "@test.local', 'x', role_id, 'T4-ETU-" + n + "' "
                + "FROM utilisateur WHERE type_utilisateur = 'ETUDIANT' ORDER BY id LIMIT 1 RETURNING id");
    }

    private static Long creerSemestre(String annee) throws SQLException {
        return unId("INSERT INTO semestre (niveau_id, numero, date_debut, date_fin, annee_universitaire) "
                + "VALUES ((SELECT id FROM niveau ORDER BY id LIMIT 1), 1, DATE '2026-09-01', DATE '2027-01-31', '"
                + annee + "') RETURNING id");
    }

    private static Long creerUE(Long semestreId, String code) throws SQLException {
        return unId("INSERT INTO unite_enseignement (semestre_id, code, intitule, credits_ects, coefficient) "
                + "VALUES (" + semestreId + ", '" + code + "', 'UE de test', 10, 1.0) RETURNING id");
    }

    private static Long creerModule(Long ueId, String code) throws SQLException {
        return unId("INSERT INTO module (ue_id, code, intitule, credits, coefficient, capacite_max) "
                + "VALUES (" + ueId + ", '" + code + "', 'Module de test', 5, 1.0, 30) RETURNING id");
    }

    private static Long creerEvaluation(EvaluationService s, Long moduleId, TypeModalite type) throws Exception {
        return s.creerEvaluation(new Evaluation(null, moduleId, "T4 evaluation " + type, type,
                LocalDate.now(), 1.0, 20.0, false)).getId();
    }

    /** Saisit une note puis la valide (seules les notes validées comptent dans les moyennes). */
    private static void noter(EvaluationService s, Long evaluationId, Long etudiantId, double valeur) throws Exception {
        s.saisirOuModifierNote(evaluationId, etudiantId, valeur, null, null, null);
        s.validerNotesEvaluation(evaluationId);
    }

    private static ResultatUE resultatUE(ResultatDAO dao, Long etudiantId, Long ueId) throws Exception {
        return dao.findResultatsUEByEtudiant(etudiantId).stream()
                .filter(x -> x.getUeId().equals(ueId)).findFirst().orElseThrow();
    }

    private static Long nombre(String sql) throws SQLException {
        return unId(sql);
    }

    public static void main(String[] args) throws Exception {
        EvaluationDAO evaluationDAO = new EvaluationDAOImpl();
        NoteDAO noteDAO = new NoteDAOImpl();
        ResultatDAO resultatDAO = new ResultatDAOImpl();
        DeliberationDAO deliberationDAO = new DeliberationDAOImpl();
        BulletinDAO bulletinDAO = new BulletinDAOImpl();
        ModuleDAO moduleDAO = new ModuleDAOImpl();
        UniteEnseignementDAO ueDAO = new UniteEnseignementDAOImpl();
        SemestreDAO semestreDAO = new SemestreDAOImpl();

        EvaluationService evalService = AuditProxyFactory.createProxy(
                new EvaluationServiceImpl(evaluationDAO, noteDAO, new HistoriqueNoteDAOImpl(),
                        new ReclamationNoteDAOImpl()),
                EvaluationService.class);
        // utilisateurDAO = null : il ne sert qu'à exporterBulletinPDF (testé plus tard)
        DeliberationBulletinService delib = AuditProxyFactory.createProxy(
                new DeliberationBulletinServiceImpl(noteDAO, evaluationDAO, resultatDAO, deliberationDAO,
                        bulletinDAO, moduleDAO, ueDAO, semestreDAO, null,
                        new MoyennePondereeLmdStrategy()),
                DeliberationBulletinService.class);

        try {
            nettoyer();

            System.out.println("\n--- 0. Contrôles d'entrée ---");
            attendre("Étudiant null refusé", JcompusException.class,
                    () -> delib.calculerResultatModule(null, 1L, TypeSession.NORMALE));
            attendre("Année universitaire vide refusée", JcompusException.class,
                    () -> delib.validerDeliberationAnnuelle(1L, "  "));
            attendre("Statistiques sans année refusées", JcompusException.class,
                    () -> delib.genererStatistiquesDepartement(null));

            // ================= Scénario 1 : réussite 14 / 12 =================
            System.out.println("\n--- Scénario 1 : réussite (modules à 14 et 12) ---");
            String an1 = "T4-S1";
            Long etu1 = creerEtudiant(1);
            Long sem1 = creerSemestre(an1);
            Long ue1 = creerUE(sem1, "T4-S1-UE1");
            Long m11 = creerModule(ue1, "T4-S1-M1");
            Long m12 = creerModule(ue1, "T4-S1-M2");
            noter(evalService, creerEvaluation(evalService, m11, TypeModalite.EXAMEN_FINAL), etu1, 14.0);
            noter(evalService, creerEvaluation(evalService, m12, TypeModalite.EXAMEN_FINAL), etu1, 12.0);

            ResultatModule rm = delib.calculerResultatModule(etu1, m11, TypeSession.NORMALE);
            verifier("Module 1 : moyenne 14", proche(rm.getMoyenne(), 14.0));
            verifier("Module 1 validé avec 5 crédits", rm.isValide() && rm.getCreditsAcquis() == 5);
            ResultatUE ru = delib.calculerResultatUE(etu1, ue1);
            verifier("UE : moyenne 13", proche(ru.getMoyenne(), 13.0));
            verifier("UE validée avec 10 crédits", ru.isValide() && ru.getCreditsAcquis() == 10);
            ResultatSemestre rs = delib.calculerResultatSemestre(etu1, sem1);
            verifier("Semestre : moyenne 13", proche(rs.getMoyenne(), 13.0));
            verifier("Semestre VALIDE, 10 crédits",
                    rs.isValide() && rs.getDecision() == DecisionAcademique.VALIDE && rs.getCreditsAcquis() == 10);
            Deliberation d1 = delib.validerDeliberationAnnuelle(etu1, an1);
            verifier("Délibération ADMIS", d1.getDecisionJury() == DecisionJury.ADMIS);
            verifier("Délibération : moyenne 13, 10 crédits, aucune dette",
                    proche(d1.getMoyenneGenerale(), 13.0) && d1.getTotalCreditsAcquis() == 10
                            && d1.getDettesPedagogiques().isEmpty());
            Bulletin b1 = delib.genererBulletinSemestre(etu1, sem1);
            verifier("Bulletin : moyenne 13, décision VALIDE",
                    proche(b1.getMoyenneGenerale(), 13.0) && "VALIDE".equals(b1.getDecision()));
            Bulletin b1bis = delib.genererBulletinSemestre(etu1, sem1);
            verifier("Bulletin régénéré = même ligne (idempotent)", b1.getIdBulletin().equals(b1bis.getIdBulletin()));
            verifier("getBulletinsEtudiant : 1 bulletin", delib.getBulletinsEtudiant(etu1).size() == 1);
            delib.validerDeliberationAnnuelle(etu1, an1);
            verifier("Délibération recalculée : toujours 1 seule ligne en base",
                    nombre("SELECT COUNT(*) FROM deliberation WHERE etudiant_id = " + etu1) == 1L);

            Map<String, Object> stats = delib.genererStatistiquesDepartement(an1);
            verifier("Statistiques : 1 étudiant", ((Number) stats.get("nombreEtudiants")).intValue() == 1);
            verifier("Statistiques : taux de réussite 100 %", proche(((Number) stats.get("tauxReussite")).doubleValue(), 100.0));

            // ---------- Export CSV des statistiques (vrai fichier) ----------
            System.out.println("\n--- Export CSV des statistiques (T4-S1) ---");
            attendre("Export CSV sans chemin refusé", JcompusException.class,
                    () -> delib.exporterStatistiquesCSV(an1, "  "));
            attendre("Export CSV sans année refusé", JcompusException.class,
                    () -> delib.exporterStatistiquesCSV(null, "x.csv"));

            File csv = new File(System.getProperty("java.io.tmpdir"), "stats_T4_test.csv");
            File resultatCsv = delib.exporterStatistiquesCSV(an1, csv.getPath());
            verifier("Fichier CSV créé", resultatCsv.exists() && resultatCsv.length() > 0);
            List<String> lignes = Files.readAllLines(resultatCsv.toPath(), StandardCharsets.UTF_8);
            System.out.println("  Contenu du CSV (" + resultatCsv.getPath() + ") :");
            lignes.forEach(l -> System.out.println("    | " + l));
            String contenu = String.join("\n", lignes);
            verifier("En-tête Indicateur;Valeur (séparateur ;)", contenu.contains("\"Indicateur\";\"Valeur\""));
            verifier("Nombre d'étudiants = 1", contenu.contains("\"nombreEtudiants\";\"1\""));
            verifier("Taux de réussite 100,00 (virgule française)", contenu.contains("\"tauxReussite\";\"100,00\""));
            verifier("Répartition : ADMIS = 1", contenu.contains("\"ADMIS\";\"1\""));
            verifier("Accent correct dans l'en-tête (UTF-8)", contenu.contains("Décision du jury"));
            resultatCsv.delete();


            // ================= Scénario 2 : échec puis rattrapage réussi =================
            System.out.println("\n--- Scénario 2 : échec (6 et 10) puis rattrapage à 12 ---");
            String an2 = "T4-S2";
            Long etu2 = creerEtudiant(2);
            Long sem2 = creerSemestre(an2);
            Long ue2 = creerUE(sem2, "T4-S2-UE1");
            Long m21 = creerModule(ue2, "T4-S2-M1");
            Long m22 = creerModule(ue2, "T4-S2-M2");
            noter(evalService, creerEvaluation(evalService, m21, TypeModalite.EXAMEN_FINAL), etu2, 6.0);
            noter(evalService, creerEvaluation(evalService, m22, TypeModalite.EXAMEN_FINAL), etu2, 10.0);

            ResultatSemestre rs2 = delib.calculerResultatSemestre(etu2, sem2);
            verifier("Semestre : moyenne 8, non validé", proche(rs2.getMoyenne(), 8.0) && !rs2.isValide());
            verifier("Décision NON_VALIDE", rs2.getDecision() == DecisionAcademique.NON_VALIDE);
            Deliberation d2 = delib.validerDeliberationAnnuelle(etu2, an2);
            verifier("Délibération RATTRAPAGE", d2.getDecisionJury() == DecisionJury.RATTRAPAGE);
            verifier("Une seule dette : le module 1",
                    d2.getDettesPedagogiques().size() == 1 && d2.getDettesPedagogiques().get(0).getId().equals(m21));

            Long rattrapage2 = creerEvaluation(evalService, m21, TypeModalite.RATTRAPAGE);
            noter(evalService, rattrapage2, etu2, 12.0);
            ResultatModule rm2 = delib.calculerResultatModule(etu2, m21, TypeSession.RATTRAPAGE);
            verifier("Module 1 en rattrapage : 12 (remplace l'examen final)", proche(rm2.getMoyenne(), 12.0) && rm2.isValide());
            ResultatSemestre rs2bis = delib.calculerResultatSemestre(etu2, sem2);
            verifier("Semestre : moyenne 11, validé", proche(rs2bis.getMoyenne(), 11.0) && rs2bis.isValide());
            Deliberation d2bis = delib.validerDeliberationAnnuelle(etu2, an2);
            verifier("Délibération ADMIS après rattrapage", d2bis.getDecisionJury() == DecisionJury.ADMIS);
            verifier("Plus aucune dette", d2bis.getDettesPedagogiques().isEmpty());
            verifier("Toujours 1 seule délibération en base (mise à jour, pas de doublon)",
                    nombre("SELECT COUNT(*) FROM deliberation WHERE etudiant_id = " + etu2) == 1L);

            // ================= Scénario 3 : compensation 9 + 14 =================
            System.out.println("\n--- Scénario 3 : compensation (UE à 9 et 14) ---");
            String an3 = "T4-S3";
            Long etu3 = creerEtudiant(3);
            Long sem3 = creerSemestre(an3);
            Long ue31 = creerUE(sem3, "T4-S3-UE1");
            Long ue32 = creerUE(sem3, "T4-S3-UE2");
            Long m31 = creerModule(ue31, "T4-S3-M1");
            Long m32 = creerModule(ue32, "T4-S3-M2");
            noter(evalService, creerEvaluation(evalService, m31, TypeModalite.EXAMEN_FINAL), etu3, 9.0);
            noter(evalService, creerEvaluation(evalService, m32, TypeModalite.EXAMEN_FINAL), etu3, 14.0);

            ResultatSemestre rs3 = delib.calculerResultatSemestre(etu3, sem3);
            verifier("Semestre : moyenne 11,5", proche(rs3.getMoyenne(), 11.5));
            verifier("Décision VALIDE_PAR_COMPENSATION",
                    rs3.isValide() && rs3.getDecision() == DecisionAcademique.VALIDE_PAR_COMPENSATION);
            verifier("20 crédits (les 2 UE)", rs3.getCreditsAcquis() == 20);
            ResultatUE ru31 = resultatUE(resultatDAO, etu3, ue31);
            ResultatUE ru32 = resultatUE(resultatDAO, etu3, ue32);
            verifier("UE1 (9) validée par compensation", ru31.isValide() && ru31.isCompense());
            verifier("UE2 (14) validée sans compensation", ru32.isValide() && !ru32.isCompense());
            Deliberation d3 = delib.validerDeliberationAnnuelle(etu3, an3);
            verifier("Délibération ADMIS_COMPENSATION", d3.getDecisionJury() == DecisionJury.ADMIS_COMPENSATION);
            verifier("Aucune dette (l'UE compensée est capitalisée)", d3.getDettesPedagogiques().isEmpty());

            // ================= Scénario 4 : note éliminatoire 6 + 18 =================
            System.out.println("\n--- Scénario 4 : note éliminatoire (UE à 6 et 18) ---");
            String an4 = "T4-S4";
            Long etu4 = creerEtudiant(4);
            Long sem4 = creerSemestre(an4);
            Long ue41 = creerUE(sem4, "T4-S4-UE1");
            Long ue42 = creerUE(sem4, "T4-S4-UE2");
            Long m41 = creerModule(ue41, "T4-S4-M1");
            Long m42 = creerModule(ue42, "T4-S4-M2");
            noter(evalService, creerEvaluation(evalService, m41, TypeModalite.EXAMEN_FINAL), etu4, 6.0);
            noter(evalService, creerEvaluation(evalService, m42, TypeModalite.EXAMEN_FINAL), etu4, 18.0);

            ResultatSemestre rs4 = delib.calculerResultatSemestre(etu4, sem4);
            verifier("Semestre : moyenne 12 mais NON validé (UE1 < 7)",
                    proche(rs4.getMoyenne(), 12.0) && !rs4.isValide());
            verifier("Décision NON_VALIDE", rs4.getDecision() == DecisionAcademique.NON_VALIDE);
            verifier("10 crédits seulement (UE2)", rs4.getCreditsAcquis() == 10);
            verifier("UE1 non compensée", !resultatUE(resultatDAO, etu4, ue41).isCompense());
            Deliberation d4 = delib.validerDeliberationAnnuelle(etu4, an4);
            verifier("Délibération RATTRAPAGE", d4.getDecisionJury() == DecisionJury.RATTRAPAGE);
            verifier("Dette : le module de l'UE1",
                    d4.getDettesPedagogiques().size() == 1 && d4.getDettesPedagogiques().get(0).getId().equals(m41));

            // ================= Scénario 5 : rattrapage raté =================
            System.out.println("\n--- Scénario 5 : examen à 6 puis rattrapage raté à 8 ---");
            String an5 = "T4-S5";
            Long etu5 = creerEtudiant(5);
            Long sem5 = creerSemestre(an5);
            Long ue5 = creerUE(sem5, "T4-S5-UE1");
            Long m51 = creerModule(ue5, "T4-S5-M1");
            noter(evalService, creerEvaluation(evalService, m51, TypeModalite.EXAMEN_FINAL), etu5, 6.0);

            Deliberation d5 = delib.validerDeliberationAnnuelle(etu5, an5);
            verifier("Avant rattrapage : décision RATTRAPAGE", d5.getDecisionJury() == DecisionJury.RATTRAPAGE);
            noter(evalService, creerEvaluation(evalService, m51, TypeModalite.RATTRAPAGE), etu5, 8.0);
            Deliberation d5bis = delib.validerDeliberationAnnuelle(etu5, an5);
            verifier("Après rattrapage raté : REDOUBLEMENT", d5bis.getDecisionJury() == DecisionJury.REDOUBLEMENT);
            verifier("La dette subsiste", d5bis.getDettesPedagogiques().size() == 1);
            verifier("Toujours 1 seule délibération en base",
                    nombre("SELECT COUNT(*) FROM deliberation WHERE etudiant_id = " + etu5) == 1L);
        } finally {
            nettoyer();
            System.out.println("\nNettoyage : données de test T4-... supprimées.");
            System.out.println("\n========== RÉSULTAT : " + ok + " OK, " + ko + " KO ==========");
            JcompusEventBus.getInstance().close();
        }
    }
}