package jcompus.dao;

import jcompus.model.ReclamationNote;
import jcompus.model.enums.StatutDemande;
import java.sql.SQLException;
import java.util.List;

public interface ReclamationNoteDAO extends GenericDAO<ReclamationNote, Long> {
    List<ReclamationNote> findByEtudiantId(Long etudiantId) throws SQLException;
    List<ReclamationNote> findByStatut(StatutDemande statut) throws SQLException;
}