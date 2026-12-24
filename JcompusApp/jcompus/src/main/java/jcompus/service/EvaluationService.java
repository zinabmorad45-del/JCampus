package jcompus.service;

import jcompus.exception.JcompusException;
import jcompus.model.Evaluation;
import jcompus.model.HistoriqueNote;
import jcompus.model.Note;
import jcompus.model.ReclamationNote;
import jcompus.model.enums.StatutDemande;
import java.util.List;

public interface EvaluationService {
    Evaluation creerEvaluation(Evaluation evaluation) throws JcompusException;
    List<Evaluation> getEvaluationsParModule(Long moduleId) throws JcompusException;
    Evaluation getEvaluation(Long evaluationId) throws JcompusException;
    void verrouillerEvaluation(Long evaluationId) throws JcompusException;

    // Notes

    /**
     * Saisit une note, ou modifie une note existante.
     * motifModification et auteurId sont obligatoires lorsque la note existante
     * est déjà validée : la modification est alors tracée dans historique_note.
     */
    Note saisirOuModifierNote(Long evaluationId, Long etudiantId, double valeur, String appreciation,
                              String motifModification, Long auteurId) throws JcompusException;

    void validerNotesEvaluation(Long evaluationId) throws JcompusException;
    List<Note> getNotesEtudiant(Long etudiantId) throws JcompusException;
    List<Note> getNotesEvaluation(Long evaluationId) throws JcompusException;
    Note getNote(Long noteId) throws JcompusException;

    // Réclamations & audit des modifications
    ReclamationNote deposerReclamation(Long noteId, Long etudiantId, String motif) throws JcompusException;
    void traiterReclamation(Long reclamationId, StatutDemande decision, Double nouvelleNote,
                            String motifDecision, Long responsableId) throws JcompusException;
    List<ReclamationNote> getReclamationsEnAttente() throws JcompusException;
    List<ReclamationNote> getReclamationsEtudiant(Long etudiantId) throws JcompusException;
    List<HistoriqueNote> getHistoriqueModificationsNote(Long noteId) throws JcompusException;
}