package jcompus.dao;

import jcompus.model.HistoriqueProgramme;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

public class HistoriqueProgrammeDAOImpl extends AbstractJdbcDAO<HistoriqueProgramme, Long> implements HistoriqueProgrammeDAO {

    @Override
    protected HistoriqueProgramme mapRow(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp("date_modification");
        return new HistoriqueProgramme(
            rs.getLong("id"),
            rs.getLong("formation_id"),
            rs.getString("annee_universitaire"),
            rs.getString("entite_modifiee"),
            rs.getString("description_modif"),
            ts != null ? ts.toLocalDateTime() : null
        );
    }

    @Override
    public HistoriqueProgramme save(HistoriqueProgramme entity) throws SQLException {
        String sql = "INSERT INTO historique_programme (formation_id, annee_universitaire, entite_modifiee, description_modif, date_modification) VALUES (?, ?, ?, ?, ?)";
        Timestamp ts = entity.getDateModification() != null ? Timestamp.valueOf(entity.getDateModification()) : Timestamp.valueOf(java.time.LocalDateTime.now());
        Long id = executeInsertAndReturnId(sql,
            entity.getFormationId(),
            entity.getAnneeUniversitaire(),
            entity.getEntiteModifiee(),
            entity.getDescriptionModif(),
            ts
        );
        entity.setId(id);
        if (entity.getDateModification() == null) {
            entity.setDateModification(ts.toLocalDateTime());
        }
        return entity;
    }

    @Override
    public void update(HistoriqueProgramme entity) throws SQLException {
        String sql = "UPDATE historique_programme SET formation_id=?, annee_universitaire=?, entite_modifiee=?, description_modif=?, date_modification=? WHERE id=?";
        Timestamp ts = entity.getDateModification() != null ? Timestamp.valueOf(entity.getDateModification()) : Timestamp.valueOf(java.time.LocalDateTime.now());
        executeUpdate(sql,
            entity.getFormationId(),
            entity.getAnneeUniversitaire(),
            entity.getEntiteModifiee(),
            entity.getDescriptionModif(),
            ts,
            entity.getId()
        );
    }

    @Override
    public void delete(Long id) throws SQLException {
        executeUpdate("DELETE FROM historique_programme WHERE id = ?", id);
    }

    @Override
    public Optional<HistoriqueProgramme> findById(Long id) throws SQLException {
        return queryForObject("SELECT * FROM historique_programme WHERE id = ?", id);
    }

    @Override
    public List<HistoriqueProgramme> findAll() throws SQLException {
        return queryForList("SELECT * FROM historique_programme");
    }

    @Override
    public List<HistoriqueProgramme> findByFormation(Long idFormation) throws SQLException {
        return queryForList("SELECT * FROM historique_programme WHERE formation_id = ?", idFormation);
    }

    @Override
    public List<HistoriqueProgramme> findByAnnee(String annee) throws SQLException {
        return queryForList("SELECT * FROM historique_programme WHERE annee_universitaire = ?", annee);
    }
}
