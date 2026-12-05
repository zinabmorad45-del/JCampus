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
    void verrouillerEvaluation(Long evaluationId) throws JcompusException;

    // Notes
    Note saisirOuModifierNote(Long evaluationId, Long etudiantId, double valeur, String appreciation) throws JcompusException;
    void validerNotesEvaluation(Long evaluationId) throws JcompusException;
    List<Note> getNotesEtudiant(Long etudiantId) throws JcompusException;
    List<Note> getNotesEvaluation(Long evaluationId) throws JcompusException;

    // Réclamations & Audit des modifications
    ReclamationNote deposerReclamation(Long noteId, Long etudiantId, String motif) throws JcompusException;
    void traiterReclamation(Long reclamationId, StatutDemande decision, Double nouvelleNote, String motifDecision, Long responsableId) throws JcompusException;
    List<ReclamationNote> getReclamationsEnAttente() throws JcompusException;
    List<HistoriqueNote> getHistoriqueModificationsNote(Long noteId) throws JcompusException;
}