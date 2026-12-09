package jcompus.service;

import jcompus.dao.EvaluationDAO;
import jcompus.dao.HistoriqueNoteDAO;
import jcompus.dao.NoteDAO;
import jcompus.dao.ReclamationNoteDAO;
import jcompus.exception.JcompusException;
import jcompus.model.Evaluation;
import jcompus.model.HistoriqueNote;
import jcompus.model.Note;
import jcompus.model.ReclamationNote;
import jcompus.model.enums.StatutDemande;
import jcompus.reactive.JcompusEvent;
import jcompus.reactive.JcompusEventBus;

import java.sql.SQLException;
import java.util.List;

public class EvaluationServiceImpl implements EvaluationService {

    private final EvaluationDAO evaluationDAO;
    private final NoteDAO noteDAO;
    private final HistoriqueNoteDAO historiqueNoteDAO;
    private final ReclamationNoteDAO reclamationNoteDAO;

    public EvaluationServiceImpl(EvaluationDAO evaluationDAO, NoteDAO noteDAO,
                                 HistoriqueNoteDAO historiqueNoteDAO,
                                 ReclamationNoteDAO reclamationNoteDAO) {
        this.evaluationDAO = evaluationDAO;
        this.noteDAO = noteDAO;
        this.historiqueNoteDAO = historiqueNoteDAO;
        this.reclamationNoteDAO = reclamationNoteDAO;
    }

    // ---------- Évaluations ----------

    @Override
    public Evaluation creerEvaluation(Evaluation evaluation) throws JcompusException {
        if (evaluation == null) {
            throw new JcompusException("L'évaluation est obligatoire.");
        }
        exiger(evaluation.getModuleId(), "Le module");
        if (evaluation.getIntitule() == null || evaluation.getIntitule().isBlank()) {
            throw new JcompusException("L'intitulé de l'évaluation est obligatoire.");
        }
        if (evaluation.getTypeModalite() == null) {
            throw new JcompusException("Le type de modalité est obligatoire.");
        }
        if (evaluation.getCoefficient() <= 0) {
            throw new JcompusException("Le coefficient doit être strictement positif.");
        }
        if (evaluation.getNoteMaximale() <= 0) {
            throw new JcompusException("La note maximale doit être strictement positive.");
        }
        evaluation.setVerrouillee(false); // une évaluation neuve n'est jamais verrouillée
        try {
            Evaluation creee = evaluationDAO.save(evaluation);
            publier("EVALUATION_CREEE", "Évaluation créée : " + creee.getIntitule(), creee.getId());
            return creee;
        } catch (SQLException e) {
            throw erreurBD("la création de l'évaluation", e);
        }
    }

    @Override
    public List<Evaluation> getEvaluationsParModule(Long moduleId) throws JcompusException {
        exiger(moduleId, "Le module");
        try {
            return evaluationDAO.findByModuleId(moduleId);
        } catch (SQLException e) {
            throw erreurBD("la lecture des évaluations du module", e);
        }
    }

    @Override
    public void verrouillerEvaluation(Long evaluationId) throws JcompusException {
        exiger(evaluationId, "L'évaluation");
        try {
            Evaluation ev = evaluationDAO.findById(evaluationId)
                    .orElseThrow(() -> new JcompusException("Évaluation introuvable (id=" + evaluationId + ")."));
            if (ev.isVerrouillee()) {
                return; // déjà verrouillée : opération idempotente
            }
            evaluationDAO.verrouiller(evaluationId, true);
            publier("EVALUATION_VERROUILLEE", "Évaluation verrouillée : " + ev.getIntitule(), evaluationId);
        } catch (SQLException e) {
            throw erreurBD("le verrouillage de l'évaluation", e);
        }
    }

    // ---------- Notes : lectures ----------

    @Override
    public List<Note> getNotesEtudiant(Long etudiantId) throws JcompusException {
        exiger(etudiantId, "L'étudiant");
        try {
            return noteDAO.findByEtudiantId(etudiantId);
        } catch (SQLException e) {
            throw erreurBD("la lecture des notes de l'étudiant", e);
        }
    }

    @Override
    public List<Note> getNotesEvaluation(Long evaluationId) throws JcompusException {
        exiger(evaluationId, "L'évaluation");
        try {
            return noteDAO.findByEvaluationId(evaluationId);
        } catch (SQLException e) {
            throw erreurBD("la lecture des notes de l'évaluation", e);
        }
    }

    // ---------- Réclamations & historique : lectures ----------

    @Override
    public List<ReclamationNote> getReclamationsEnAttente() throws JcompusException {
        try {
            return reclamationNoteDAO.findByStatut(StatutDemande.EN_ATTENTE);
        } catch (SQLException e) {
            throw erreurBD("la lecture des réclamations en attente", e);
        }
    }

    @Override
    public List<HistoriqueNote> getHistoriqueModificationsNote(Long noteId) throws JcompusException {
        exiger(noteId, "La note");
        try {
            return historiqueNoteDAO.findByNoteId(noteId);
        } catch (SQLException e) {
            throw erreurBD("la lecture de l'historique de la note", e);
        }
    }

    // ---------- À implémenter dans les étapes suivantes ----------

    @Override
    public Note saisirOuModifierNote(Long evaluationId, Long etudiantId, double valeur, String appreciation,
                                     String motifModification, Long auteurId) throws JcompusException {
        throw new UnsupportedOperationException("À implémenter (étape 7)");
    }

    @Override
    public void validerNotesEvaluation(Long evaluationId) throws JcompusException {
        throw new UnsupportedOperationException("À implémenter (étape 8)");
    }

    @Override
    public ReclamationNote deposerReclamation(Long noteId, Long etudiantId, String motif) throws JcompusException {
        throw new UnsupportedOperationException("À implémenter (étape 9)");
    }

    @Override
    public void traiterReclamation(Long reclamationId, StatutDemande decision, Double nouvelleNote,
                                   String motifDecision, Long responsableId) throws JcompusException {
        throw new UnsupportedOperationException("À implémenter (étape 10)");
    }

    // ---------- Outils internes ----------

    /** Vérifie qu'un identifiant est fourni. */
    private static void exiger(Long id, String objet) throws JcompusException {
        if (id == null) {
            throw new JcompusException(objet + " est obligatoire.");
        }
    }

    /** Transforme une SQLException en exception métier : le Controller ne voit jamais java.sql. */
    private static JcompusException erreurBD(String action, SQLException e) {
        return new JcompusException("Erreur d'accès aux données lors de " + action + ".", e);
    }

    /** Publie un événement sur le bus (Observer) pour que les écrans se rafraîchissent. */
    private static void publier(String type, String message, Long cibleId) {
        JcompusEventBus.getInstance().publish(new JcompusEvent(type, message, cibleId));
    }
}