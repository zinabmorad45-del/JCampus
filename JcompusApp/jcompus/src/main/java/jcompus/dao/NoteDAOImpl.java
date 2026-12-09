package jcompus.dao;

import jcompus.model.Note;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import jcompus.model.HistoriqueNote;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.LocalDateTime;

public class NoteDAOImpl extends AbstractJdbcDAO<Note, Long> implements NoteDAO {

    private static final String SELECT_BASE =
            "SELECT id, evaluation_id, etudiant_id, valeur, appreciation, validee FROM note";

    // Transforme une ligne SQL en objet Note
    @Override
    protected Note mapRow(ResultSet rs) throws SQLException {
        return new Note(
                rs.getLong("id"),
                rs.getLong("evaluation_id"),
                rs.getLong("etudiant_id"),
                rs.getDouble("valeur"),
                rs.getString("appreciation"),
                rs.getBoolean("validee"));
    }

    // ---------- CRUD (contrat GenericDAO) ----------

    @Override
    public Note save(Note note) throws SQLException {
        Long id = executeInsertAndReturnId(
                "INSERT INTO note (evaluation_id, etudiant_id, valeur, appreciation, validee) "
                        + "VALUES (?, ?, ?, ?, ?)",
                note.getEvaluationId(), note.getEtudiantId(), note.getValeur(),
                note.getAppreciation(), note.isValidee());
        note.setId(id);
        return note;
    }

    @Override
    public void update(Note note) throws SQLException {
        executeUpdate(
                "UPDATE note SET evaluation_id = ?, etudiant_id = ?, valeur = ?, "
                        + "appreciation = ?, validee = ? WHERE id = ?",
                note.getEvaluationId(), note.getEtudiantId(), note.getValeur(),
                note.getAppreciation(), note.isValidee(), note.getId());
    }

    @Override
    public void delete(Long id) throws SQLException {
        executeUpdate("DELETE FROM note WHERE id = ?", id);
    }

    @Override
    public Optional<Note> findById(Long id) throws SQLException {
        return queryForObject(SELECT_BASE + " WHERE id = ?", id);
    }

    @Override
    public List<Note> findAll() throws SQLException {
        return queryForList(SELECT_BASE + " ORDER BY id");
    }

    // ---------- Requêtes spécifiques (interface NoteDAO) ----------

    @Override
    public Optional<Note> findByEvaluationAndEtudiant(Long evaluationId, Long etudiantId) throws SQLException {
        return queryForObject(SELECT_BASE + " WHERE evaluation_id = ? AND etudiant_id = ?",
                evaluationId, etudiantId);
    }

    @Override
    public List<Note> findByEtudiantId(Long etudiantId) throws SQLException {
        return queryForList(SELECT_BASE + " WHERE etudiant_id = ? ORDER BY id", etudiantId);
    }

    @Override
    public List<Note> findByEvaluationId(Long evaluationId) throws SQLException {
        return queryForList(SELECT_BASE + " WHERE evaluation_id = ? ORDER BY id", evaluationId);
    }

    @Override
    public void validerNotesEvaluation(Long evaluationId) throws SQLException {
        executeUpdate("UPDATE note SET validee = TRUE WHERE evaluation_id = ?", evaluationId);
    }
    @Override
    public void modifierNoteAvecHistorique(Note note, HistoriqueNote historique) throws SQLException {
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE note SET valeur = ?, appreciation = ? WHERE id = ?")) {
                    ps.setDouble(1, note.getValeur());
                    ps.setString(2, note.getAppreciation());
                    ps.setLong(3, note.getId());
                    if (ps.executeUpdate() == 0) {
                        throw new SQLException("Note introuvable (id=" + note.getId() + ")");
                    }
                }
                LocalDateTime date = (historique.getDateModification() != null)
                        ? historique.getDateModification() : LocalDateTime.now();
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO historique_note (note_id, ancienne_valeur, nouvelle_valeur, "
                                + "date_modification, motif_justification, auteur_id) "
                                + "VALUES (?, ?, ?, ?, ?, ?)")) {
                    ps.setLong(1, historique.getNoteId());
                    ps.setDouble(2, historique.getAncienneValeur());
                    ps.setDouble(3, historique.getNouvelleValeur());
                    ps.setObject(4, date);
                    ps.setString(5, historique.getMotifJustification());
                    ps.setLong(6, historique.getAuteurId());
                    ps.executeUpdate();
                }
                conn.commit();
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }
}