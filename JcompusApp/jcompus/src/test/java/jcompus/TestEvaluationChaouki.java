package jcompus;

import jcompus.annotation.AuditProxyFactory;
import jcompus.config.DatabaseConfig;
import jcompus.dao.EvaluationDAO;
import jcompus.dao.EvaluationDAOImpl;
import jcompus.dao.HistoriqueNoteDAO;
import jcompus.dao.HistoriqueNoteDAOImpl;
import jcompus.dao.NoteDAO;
import jcompus.dao.NoteDAOImpl;
import jcompus.dao.ReclamationNoteDAO;
import jcompus.dao.ReclamationNoteDAOImpl;
import jcompus.exception.DelaiDepotDepasseException;
import jcompus.exception.JcompusException;
import jcompus.exception.NoteInvalideException;
import jcompus.exception.NoteVerrouilleeException;
import jcompus.model.Evaluation;
import jcompus.model.HistoriqueNote;
import jcompus.model.Note;
import jcompus.model.ReclamationNote;
import jcompus.model.enums.StatutDemande;
import jcompus.model.enums.TypeModalite;
import jcompus.reactive.JcompusEventBus;
import jcompus.service.EvaluationService;
import jcompus.service.EvaluationServiceImpl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Test manuel de EvaluationService.Programme de test manuel (nécessite la base PostgreSQL locale) */
public class TestEvaluationChaouki {

    private static int ok = 0;
    private static int ko = 0;
    private static Long evaluationCreeeId = null; // pour le nettoyage final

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

    /** Vérifie que l'action lève une exception du type attendu. */
    private static void attendre(String libelle, Class<? extends Exception> type, Action action) {
        try {
            action.run();
            verifier(libelle + " (aucune exception levée !)", false);
        } catch (Exception e) {
            verifier(libelle + " -> " + e.getClass().getSimpleName(), type.isInstance(e));
        }
    }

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

    private static void executer(String sql, Long parametre) throws SQLException {
        try (Connection c = DatabaseConfig.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, parametre);
            ps.executeUpdate();
        }
    }

    private static void nettoyer() throws SQLException {
        if (evaluationCreeeId == null) {
            return;
        }
        executer("DELETE FROM historique_note WHERE note_id IN (SELECT id FROM note WHERE evaluation_id = ?)", evaluationCreeeId);
        executer("DELETE FROM reclamation_note WHERE note_id IN (SELECT id FROM note WHERE evaluation_id = ?)", evaluationCreeeId);
        executer("DELETE FROM note WHERE evaluation_id = ?", evaluationCreeeId);
        executer("DELETE FROM evaluation WHERE id = ?", evaluationCreeeId);
        System.out.println("\nNettoyage : données de test supprimées.");
    }

    public static void main(String[] args) throws Exception {
        Long moduleId = unId("SELECT m.id FROM module m JOIN unite_enseignement ue ON ue.id = m.ue_id "
                + "JOIN semestre s ON s.id = ue.semestre_id ORDER BY m.id LIMIT 1");
        Long etudiantId = unId("SELECT id FROM utilisateur WHERE type_utilisateur = 'ETUDIANT' ORDER BY id LIMIT 1");
        Long auteurId = unId("SELECT id FROM utilisateur WHERE type_utilisateur IN ('ENSEIGNANT','RESPONSABLE','ADMIN') ORDER BY id LIMIT 1");
        if (moduleId == null || etudiantId == null || auteurId == null) {
            System.out.println("Base incomplète : il faut au moins un module, un étudiant et un enseignant.");
            return;
        }
        System.out.println("Module=" + moduleId + "  Étudiant=" + etudiantId + "  Auteur=" + auteurId);

        EvaluationDAO evaluationDAO = new EvaluationDAOImpl();
        NoteDAO noteDAO = new NoteDAOImpl();
        HistoriqueNoteDAO historiqueDAO = new HistoriqueNoteDAOImpl();
        ReclamationNoteDAO reclamationDAO = new ReclamationNoteDAOImpl();
        // Le service est appelé À TRAVERS le proxy d'audit, comme le feront les controllers
        EvaluationService service = AuditProxyFactory.createProxy(
                new EvaluationServiceImpl(evaluationDAO, noteDAO, historiqueDAO, reclamationDAO),
                EvaluationService.class);

        try {
            System.out.println("\n--- 1. Création d'évaluation ---");
            attendre("Coefficient nul refusé", JcompusException.class, () -> service.creerEvaluation(
                    new Evaluation(null, moduleId, "X", TypeModalite.CONTROLE_CONTINU, LocalDate.now(), 0.0, 20.0, false)));
            Evaluation creee = service.creerEvaluation(new Evaluation(null, moduleId, "TEST_M4_Controle",
                    TypeModalite.CONTROLE_CONTINU, LocalDate.now(), 1.0, 20.0, true));
            evaluationCreeeId = creee.getId();
            final Long eid = creee.getId();
            verifier("Évaluation créée (id non nul)", eid != null);
            verifier("Une évaluation neuve n'est jamais verrouillée", !creee.isVerrouillee());
            verifier("Visible dans la liste du module",
                    service.getEvaluationsParModule(moduleId).stream().anyMatch(e -> e.getId().equals(eid)));

            Optional<LocalDate> limite = evaluationDAO.findDateLimiteDepotNotes(eid);
            System.out.println("\nDate limite de dépôt des notes : " + limite.map(LocalDate::toString).orElse("aucune"));
            if (limite.isPresent() && LocalDate.now().isAfter(limite.get())) {
                System.out.println("--- La date limite est dépassée : on teste seulement ce refus ---");
                attendre("Saisie après la date limite refusée", DelaiDepotDepasseException.class,
                        () -> service.saisirOuModifierNote(eid, etudiantId, 14.0, null, null, null));
                return;
            }

            System.out.println("\n--- 2. Saisie d'une note ---");
            final Note n = service.saisirOuModifierNote(eid, etudiantId, 14.0, "Bien", null, null);
            verifier("Note créée (id non nul)", n.getId() != null);
            verifier("Note non validée au départ", !n.isValidee());
            attendre("Note 25 sur 20 refusée", NoteInvalideException.class,
                    () -> service.saisirOuModifierNote(eid, etudiantId, 25.0, null, null, null));
            attendre("Note négative refusée", NoteInvalideException.class,
                    () -> service.saisirOuModifierNote(eid, etudiantId, -1.0, null, null, null));
            service.saisirOuModifierNote(eid, etudiantId, 15.0, "Bien", null, null);
            verifier("Brouillon modifié sans motif (valeur 15)",
                    noteDAO.findById(n.getId()).orElseThrow().getValeur() == 15.0);
            verifier("Aucun historique pour un brouillon", service.getHistoriqueModificationsNote(n.getId()).isEmpty());
            verifier("getNotesEvaluation : 1 note", service.getNotesEvaluation(eid).size() == 1);
            verifier("getNotesEtudiant ne montre PAS un brouillon (note non validée)",
                    service.getNotesEtudiant(etudiantId).stream().noneMatch(x -> x.getId().equals(n.getId())));
            verifier("getNote et getEvaluation retrouvent les objets",
                    n.getId().equals(service.getNote(n.getId()).getId())
                            && eid.equals(service.getEvaluation(eid).getId()));

            System.out.println("\n--- 3. Validation puis correction avec audit ---");
            service.validerNotesEvaluation(eid);
            verifier("Note validée", noteDAO.findById(n.getId()).orElseThrow().isValidee());
            verifier("getNotesEtudiant montre la note une fois validée",
                    service.getNotesEtudiant(etudiantId).stream().anyMatch(x -> x.getId().equals(n.getId())));
            attendre("Modification d'une note validée SANS motif refusée", NoteInvalideException.class,
                    () -> service.saisirOuModifierNote(eid, etudiantId, 16.0, "Bien", null, auteurId));
            service.saisirOuModifierNote(eid, etudiantId, 16.0, "Très bien", "Erreur de report", auteurId);
            List<HistoriqueNote> h = service.getHistoriqueModificationsNote(n.getId());
            verifier("Une ligne d'historique écrite", h.size() == 1);
            verifier("Ancienne valeur 15, nouvelle valeur 16",
                    h.size() == 1 && h.get(0).getAncienneValeur() == 15.0 && h.get(0).getNouvelleValeur() == 16.0);
            verifier("Motif et auteur enregistrés",
                    h.size() == 1 && "Erreur de report".equals(h.get(0).getMotifJustification())
                            && auteurId.equals(h.get(0).getAuteurId()));
            verifier("La note reste validée après correction", noteDAO.findById(n.getId()).orElseThrow().isValidee());

            System.out.println("\n--- 4. Verrouillage ---");
            service.verrouillerEvaluation(eid);
            service.verrouillerEvaluation(eid); // idempotent : aucune erreur attendue
            verifier("Évaluation verrouillée", evaluationDAO.findById(eid).orElseThrow().isVerrouillee());
            attendre("Saisie sur évaluation verrouillée refusée", NoteVerrouilleeException.class,
                    () -> service.saisirOuModifierNote(eid, etudiantId, 10.0, null, "x", auteurId));

            System.out.println("\n--- 5. Réclamation ---");
            attendre("Réclamation sans motif refusée", JcompusException.class,
                    () -> service.deposerReclamation(n.getId(), etudiantId, "   "));
            final ReclamationNote r = service.deposerReclamation(n.getId(), etudiantId, "Je pense qu'il y a une erreur");
            verifier("Réclamation créée en attente", r.getId() != null && r.getStatut() == StatutDemande.EN_ATTENTE);
            attendre("Deuxième réclamation sur la même note refusée", JcompusException.class,
                    () -> service.deposerReclamation(n.getId(), etudiantId, "encore"));
            verifier("Présente dans les réclamations en attente",
                    service.getReclamationsEnAttente().stream().anyMatch(x -> x.getId().equals(r.getId())));
            verifier("getReclamationsEtudiant contient la réclamation",
                    service.getReclamationsEtudiant(etudiantId).stream().anyMatch(x -> x.getId().equals(r.getId())));
            System.out.println("\n--- 6. Traitement de la réclamation ---");
            attendre("Acceptation sans nouvelle note refusée", NoteInvalideException.class,
                    () -> service.traiterReclamation(r.getId(), StatutDemande.ACCEPTEE, null, "Après revue", auteurId));
            attendre("Nouvelle note 25 sur 20 refusée", NoteInvalideException.class,
                    () -> service.traiterReclamation(r.getId(), StatutDemande.ACCEPTEE, 25.0, "Après revue", auteurId));
            attendre("Décision sans justification refusée", JcompusException.class,
                    () -> service.traiterReclamation(r.getId(), StatutDemande.ACCEPTEE, 18.0, "  ", auteurId));
            attendre("Décision EN_ATTENTE refusée", JcompusException.class,
                    () -> service.traiterReclamation(r.getId(), StatutDemande.EN_ATTENTE, null, "x", auteurId));
            verifier("Rien n'a changé après tous ces refus (note toujours à 16)",
                    noteDAO.findById(n.getId()).orElseThrow().getValeur() == 16.0);

            service.traiterReclamation(r.getId(), StatutDemande.ACCEPTEE, 18.0, "Erreur de correction constatée", auteurId);
            verifier("Note passée à 18 (évaluation pourtant verrouillée)",
                    noteDAO.findById(n.getId()).orElseThrow().getValeur() == 18.0);
            verifier("Deux lignes d'historique au total", service.getHistoriqueModificationsNote(n.getId()).size() == 2);
            ReclamationNote apres = reclamationDAO.findById(r.getId()).orElseThrow();
            verifier("Réclamation ACCEPTEE", apres.getStatut() == StatutDemande.ACCEPTEE);
            verifier("Décision enregistrée", "Erreur de correction constatée".equals(apres.getDecisionResponsable()));
            verifier("traite_par_id écrit en base",
                    auteurId.equals(unId("SELECT traite_par_id FROM reclamation_note WHERE id = " + r.getId())));
            attendre("Retraiter la même réclamation refusé", JcompusException.class,
                    () -> service.traiterReclamation(r.getId(), StatutDemande.REFUSEE, null, "Non", auteurId));
            verifier("Plus dans les réclamations en attente",
                    service.getReclamationsEnAttente().stream().noneMatch(x -> x.getId().equals(r.getId())));
        } finally {
            nettoyer();
            System.out.println("\n========== RÉSULTAT : " + ok + " OK, " + ko + " KO ==========");
            JcompusEventBus.getInstance().close();
        }
    }
}