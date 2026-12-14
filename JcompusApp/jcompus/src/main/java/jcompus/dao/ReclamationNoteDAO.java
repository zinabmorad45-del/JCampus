package jcompus.dao;

import jcompus.model.HistoriqueNote;
import jcompus.model.Note;
import jcompus.model.ReclamationNote;
import jcompus.model.enums.StatutDemande;
import java.sql.SQLException;
import java.util.List;

public interface ReclamationNoteDAO extends GenericDAO<ReclamationNote, Long> {
    List<ReclamationNote> findByEtudiantId(Long etudiantId) throws SQLException;
    List<ReclamationNote> findByStatut(StatutDemande statut) throws SQLException;

    /**
     * Tranche une réclamation EN_ATTENTE (statut, décision, responsable) et, si une nouvelle note
     * est fournie, modifie la note et écrit l'historique, le tout dans UNE SEULE transaction.
     * noteModifiee et historique doivent être soit tous deux fournis, soit tous deux null (refus).
     */
    void traiterReclamation(ReclamationNote reclamation, Long responsableId,
                            Note noteModifiee, HistoriqueNote historique) throws SQLException;
}