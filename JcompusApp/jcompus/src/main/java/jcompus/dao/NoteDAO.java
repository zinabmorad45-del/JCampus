package jcompus.dao;

import jcompus.model.HistoriqueNote;
import jcompus.model.Note;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface NoteDAO extends GenericDAO<Note, Long> {
    Optional<Note> findByEvaluationAndEtudiant(Long evaluationId, Long etudiantId) throws SQLException;
    List<Note> findByEtudiantId(Long etudiantId) throws SQLException;
    List<Note> findByEvaluationId(Long evaluationId) throws SQLException;
    void validerNotesEvaluation(Long evaluationId) throws SQLException;

    /**
     * Met à jour la valeur et l'appréciation d'une note ET insère la ligne d'historique
     * correspondante dans UNE SEULE transaction (tout ou rien).
     */
    void modifierNoteAvecHistorique(Note note, HistoriqueNote historique) throws SQLException;
}