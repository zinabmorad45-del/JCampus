package jcompus.dao;

import jcompus.model.HistoriqueNote;
import java.sql.SQLException;
import java.util.List;

public interface HistoriqueNoteDAO extends GenericDAO<HistoriqueNote, Long> {
    List<HistoriqueNote> findByNoteId(Long noteId) throws SQLException;
}