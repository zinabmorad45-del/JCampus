package jcompus.dao;

import jcompus.model.ReclamationNote;
import jcompus.model.enums.StatutDemande;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import jcompus.model.HistoriqueNote;
import jcompus.model.Note;
import java.sql.Connection;
import java.sql.PreparedStatement;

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
    @Override
    public void traiterReclamation(ReclamationNote reclamation, Long responsableId,
                                   Note noteModifiee, HistoriqueNote historique) throws SQLException {
        if ((noteModifiee == null) != (historique == null)) {
            throw new IllegalArgumentException("noteModifiee et historique vont ensemble : tous deux fournis ou tous deux null.");
        }
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try {
                // 1. La réclamation : modifiée seulement si elle est encore EN_ATTENTE
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE reclamation_note SET statut = ?, decision_responsable = ?, traite_par_id = ? "
                                + "WHERE id = ? AND statut = 'EN_ATTENTE'")) {
                    ps.setString(1, reclamation.getStatut().name());
                    ps.setString(2, reclamation.getDecisionResponsable());
                    ps.setLong(3, responsableId);
                    ps.setLong(4, reclamation.getId());
                    if (ps.executeUpdate() == 0) {
                        throw new SQLException("Réclamation introuvable ou déjà traitée (id="
                                + reclamation.getId() + ")");
                    }
                }
                // 2. La note et son historique (uniquement si une nouvelle note est accordée)
                if (noteModifiee != null) {
                    try (PreparedStatement ps = conn.prepareStatement(
                            "UPDATE note SET valeur = ? WHERE id = ?")) {
                        ps.setDouble(1, noteModifiee.getValeur());
                        ps.setLong(2, noteModifiee.getId());
                        if (ps.executeUpdate() == 0) {
                            throw new SQLException("Note introuvable (id=" + noteModifiee.getId() + ")");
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
                }
                conn.commit();
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }
}