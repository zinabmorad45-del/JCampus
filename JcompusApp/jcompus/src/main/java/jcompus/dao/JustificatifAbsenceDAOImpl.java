package jcompus.dao;

import jcompus.dao.AbstractJdbcDAO;
import jcompus.dao.JustificatifAbsenceDAO;
import jcompus.model.JustificatifAbsence;
import jcompus.model.enums.StatutDemande;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class JustificatifAbsenceDAOImpl extends AbstractJdbcDAO<JustificatifAbsence, Long> implements JustificatifAbsenceDAO {

    @Override
    protected JustificatifAbsence mapRow(ResultSet rs) throws SQLException {
        String statutStr = rs.getString("statut");
        StatutDemande statut = statutStr != null ? StatutDemande.valueOf(statutStr) : StatutDemande.EN_ATTENTE;
        return new JustificatifAbsence(
                rs.getLong("id"),
                rs.getLong("absence_id"),
                rs.getString("chemin_document"),
                rs.getString("commentaire"),
                statut
        );
    }

    @Override
    public JustificatifAbsence save(JustificatifAbsence justificatif) throws SQLException {
        String sql = "INSERT INTO justificatif_absence (absence_id, chemin_document, commentaire, statut) VALUES (?, ?, ?, ?)";
        StatutDemande statut = justificatif.getStatut() != null ? justificatif.getStatut() : StatutDemande.EN_ATTENTE;
        Long generatedId = executeInsertAndReturnId(
                sql,
                justificatif.getAbsenceId(),
                justificatif.getCheminDocument(),
                justificatif.getCommentaire(),
                statut.name()
        );
        justificatif.setId(generatedId);
        justificatif.setStatut(statut);
        return justificatif;
    }

    @Override
    public void update(JustificatifAbsence justificatif) throws SQLException {
        String sql = "UPDATE justificatif_absence SET absence_id = ?, chemin_document = ?, commentaire = ?, statut = ? WHERE id = ?";
        executeUpdate(
                sql,
                justificatif.getAbsenceId(),
                justificatif.getCheminDocument(),
                justificatif.getCommentaire(),
                justificatif.getStatut().name(),
                justificatif.getId()
        );
    }

    @Override
    public void delete(Long id) throws SQLException {
        String sql = "DELETE FROM justificatif_absence WHERE id = ?";
        executeUpdate(sql, id);
    }

    @Override
    public Optional<JustificatifAbsence> findById(Long id) throws SQLException {
        String sql = "SELECT id, absence_id, chemin_document, commentaire, statut FROM justificatif_absence WHERE id = ?";
        return queryForObject(sql, id);
    }

    @Override
    public List<JustificatifAbsence> findAll() throws SQLException {
        String sql = "SELECT id, absence_id, chemin_document, commentaire, statut FROM justificatif_absence ORDER BY date_depot DESC";
        return queryForList(sql);
    }

    @Override
    public Optional<JustificatifAbsence> findByAbsenceId(Long absenceId) throws SQLException {
        String sql = "SELECT id, absence_id, chemin_document, commentaire, statut FROM justificatif_absence WHERE absence_id = ?";
        return queryForObject(sql, absenceId);
    }

    @Override
    public List<JustificatifAbsence> findByStatut(StatutDemande statut) throws SQLException {
        String sql = "SELECT id, absence_id, chemin_document, commentaire, statut FROM justificatif_absence WHERE statut = ? ORDER BY date_depot ASC";
        return queryForList(sql, statut.name());
    }

    @Override
    public void updateStatut(Long justificatifId, StatutDemande statut) throws SQLException {
        String sql = "UPDATE justificatif_absence SET statut = ? WHERE id = ?";
        executeUpdate(sql, statut.name(), justificatifId);
    }
}