package jcompus.dao;

import jcompus.model.ReclamationNote;
import jcompus.model.enums.StatutDemande;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class ReclamationNoteDAOImpl extends AbstractJdbcDAO<ReclamationNote, Long> implements ReclamationNoteDAO {

    private static final String SELECT_BASE =
            "SELECT id, note_id, etudiant_id, date_reclamation, motif, statut, decision_responsable "
                    + "FROM reclamation_note";

    @Override
    protected ReclamationNote mapRow(ResultSet rs) throws SQLException {
        return new ReclamationNote(
                rs.getLong("id"),
                rs.getLong("note_id"),
                rs.getLong("etudiant_id"),
                rs.getObject("date_reclamation", LocalDateTime.class),
                rs.getString("motif"),
                StatutDemande.valueOf(rs.getString("statut")),
                rs.getString("decision_responsable"));
    }

    @Override
    public ReclamationNote save(ReclamationNote r) throws SQLException {
        LocalDateTime date = (r.getDateReclamation() != null) ? r.getDateReclamation() : LocalDateTime.now();
        Long id = executeInsertAndReturnId(
                "INSERT INTO reclamation_note (note_id, etudiant_id, date_reclamation, motif, statut, "
                        + "decision_responsable) VALUES (?, ?, ?, ?, ?, ?)",
                r.getNoteId(), r.getEtudiantId(), date, r.getMotif(),
                r.getStatut().name(), r.getDecisionResponsable());
        r.setId(id);
        r.setDateReclamation(date);
        return r;
    }

    @Override
    public void update(ReclamationNote r) throws SQLException {
        executeUpdate(
                "UPDATE reclamation_note SET motif = ?, statut = ?, decision_responsable = ? WHERE id = ?",
                r.getMotif(), r.getStatut().name(), r.getDecisionResponsable(), r.getId());
    }

    @Override
    public void delete(Long id) throws SQLException {
        executeUpdate("DELETE FROM reclamation_note WHERE id = ?", id);
    }

    @Override
    public Optional<ReclamationNote> findById(Long id) throws SQLException {
        return queryForObject(SELECT_BASE + " WHERE id = ?", id);
    }

    @Override
    public List<ReclamationNote> findAll() throws SQLException {
        return queryForList(SELECT_BASE + " ORDER BY date_reclamation DESC");
    }

    @Override
    public List<ReclamationNote> findByEtudiantId(Long etudiantId) throws SQLException {
        return queryForList(SELECT_BASE + " WHERE etudiant_id = ? ORDER BY date_reclamation DESC", etudiantId);
    }

    @Override
    public List<ReclamationNote> findByStatut(StatutDemande statut) throws SQLException {
        return queryForList(SELECT_BASE + " WHERE statut = ? ORDER BY date_reclamation", statut.name());
    }
}