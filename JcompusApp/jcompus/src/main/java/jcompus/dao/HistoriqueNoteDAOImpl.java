package jcompus.dao;

import jcompus.model.HistoriqueNote;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class HistoriqueNoteDAOImpl extends AbstractJdbcDAO<HistoriqueNote, Long> implements HistoriqueNoteDAO {

    private static final String SELECT_BASE =
            "SELECT id, note_id, ancienne_valeur, nouvelle_valeur, date_modification, "
                    + "motif_justification, auteur_id FROM historique_note";

    @Override
    protected HistoriqueNote mapRow(ResultSet rs) throws SQLException {
        return new HistoriqueNote(
                rs.getLong("id"),
                rs.getLong("note_id"),
                rs.getDouble("ancienne_valeur"),
                rs.getDouble("nouvelle_valeur"),
                rs.getObject("date_modification", LocalDateTime.class),
                rs.getString("motif_justification"),
                rs.getLong("auteur_id"));
    }

    @Override
    public HistoriqueNote save(HistoriqueNote h) throws SQLException {
        LocalDateTime date = (h.getDateModification() != null) ? h.getDateModification() : LocalDateTime.now();
        Long id = executeInsertAndReturnId(
                "INSERT INTO historique_note (note_id, ancienne_valeur, nouvelle_valeur, "
                        + "date_modification, motif_justification, auteur_id) VALUES (?, ?, ?, ?, ?, ?)",
                h.getNoteId(), h.getAncienneValeur(), h.getNouvelleValeur(),
                date, h.getMotifJustification(), h.getAuteurId());
        h.setId(id);
        h.setDateModification(date);
        return h;
    }

    /** Le journal d'audit est immuable : on n'y modifie jamais une entrée. */
    @Override
    public void update(HistoriqueNote h) {
        throw new UnsupportedOperationException("L'historique des notes est immuable : modification interdite.");
    }

    /** Le journal d'audit est immuable : on n'y supprime jamais une entrée. */
    @Override
    public void delete(Long id) {
        throw new UnsupportedOperationException("L'historique des notes est immuable : suppression interdite.");
    }

    @Override
    public Optional<HistoriqueNote> findById(Long id) throws SQLException {
        return queryForObject(SELECT_BASE + " WHERE id = ?", id);
    }

    @Override
    public List<HistoriqueNote> findAll() throws SQLException {
        return queryForList(SELECT_BASE + " ORDER BY date_modification");
    }

    @Override
    public List<HistoriqueNote> findByNoteId(Long noteId) throws SQLException {
        return queryForList(SELECT_BASE + " WHERE note_id = ? ORDER BY date_modification", noteId);
    }
}