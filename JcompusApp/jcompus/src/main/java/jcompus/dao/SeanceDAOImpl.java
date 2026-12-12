package jcompus.dao;

import jcompus.dao.AbstractJdbcDAO;
import jcompus.dao.SeanceDAO;
import jcompus.model.Seance;
import jcompus.model.enums.TypeActivite;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public class SeanceDAOImpl extends AbstractJdbcDAO<Seance, Long> implements SeanceDAO {

    @Override
    protected Seance mapRow(ResultSet rs) throws SQLException {
        String typeStr = rs.getString("type_activite");
        TypeActivite typeActivite = typeStr != null ? TypeActivite.valueOf(typeStr) : null;
        Date sqlDate = rs.getDate("date_seance");
        Time sqlDebut = rs.getTime("heure_debut");
        Time sqlFin = rs.getTime("heure_fin");

        return new Seance(
                rs.getLong("id"),
                rs.getLong("module_id"),
                rs.getLong("groupe_id"),
                rs.getLong("salle_id"),
                rs.getLong("enseignant_id"),
                typeActivite,
                sqlDate != null ? sqlDate.toLocalDate() : null,
                sqlDebut != null ? sqlDebut.toLocalTime() : null,
                sqlFin != null ? sqlFin.toLocalTime() : null
        );
    }

    @Override
    public Seance save(Seance seance) throws SQLException {
        String sql = "INSERT INTO seance "
                + "(module_id, groupe_id, salle_id, enseignant_id, type_activite, date_seance, heure_debut, heure_fin) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        Long generatedId = executeInsertAndReturnId(
                sql,
                seance.getModuleId(),
                seance.getGroupeId(),
                seance.getSalleId(),
                seance.getEnseignantId(),
                seance.getTypeActivite().name(),
                Date.valueOf(seance.getDate()),
                Time.valueOf(seance.getHeureDebut()),
                Time.valueOf(seance.getHeureFin())
        );
        seance.setId(generatedId);
        return seance;
    }

    @Override
    public void update(Seance seance) throws SQLException {
        String sql = "UPDATE seance SET "
                + "module_id = ?, groupe_id = ?, salle_id = ?, enseignant_id = ?, "
                + "type_activite = ?, date_seance = ?, heure_debut = ?, heure_fin = ? WHERE id = ?";
        executeUpdate(
                sql,
                seance.getModuleId(),
                seance.getGroupeId(),
                seance.getSalleId(),
                seance.getEnseignantId(),
                seance.getTypeActivite().name(),
                Date.valueOf(seance.getDate()),
                Time.valueOf(seance.getHeureDebut()),
                Time.valueOf(seance.getHeureFin()),
                seance.getId()
        );
    }

    @Override
    public void delete(Long id) throws SQLException {
        String sql = "DELETE FROM seance WHERE id = ?";
        executeUpdate(sql, id);
    }

    @Override
    public Optional<Seance> findById(Long id) throws SQLException {
        String sql = "SELECT id, module_id, groupe_id, salle_id, enseignant_id, type_activite, "
                + "date_seance, heure_debut, heure_fin FROM seance WHERE id = ?";
        return queryForObject(sql, id);
    }

    @Override
    public List<Seance> findAll() throws SQLException {
        String sql = "SELECT id, module_id, groupe_id, salle_id, enseignant_id, type_activite, "
                + "date_seance, heure_debut, heure_fin FROM seance ORDER BY date_seance ASC, heure_debut ASC";
        return queryForList(sql);
    }

    @Override
    public List<Seance> findByModuleId(Long moduleId) throws SQLException {
        String sql = "SELECT id, module_id, groupe_id, salle_id, enseignant_id, type_activite, "
                + "date_seance, heure_debut, heure_fin FROM seance WHERE module_id = ? "
                + "ORDER BY date_seance ASC, heure_debut ASC";
        return queryForList(sql, moduleId);
    }

    @Override
    public List<Seance> findByGroupeId(Long groupeId) throws SQLException {
        String sql = "SELECT id, module_id, groupe_id, salle_id, enseignant_id, type_activite, "
                + "date_seance, heure_debut, heure_fin FROM seance WHERE groupe_id = ? "
                + "ORDER BY date_seance ASC, heure_debut ASC";
        return queryForList(sql, groupeId);
    }

    @Override
    public List<Seance> findByEnseignantId(Long enseignantId) throws SQLException {
        String sql = "SELECT id, module_id, groupe_id, salle_id, enseignant_id, type_activite, "
                + "date_seance, heure_debut, heure_fin FROM seance WHERE enseignant_id = ? "
                + "ORDER BY date_seance ASC, heure_debut ASC";
        return queryForList(sql, enseignantId);
    }

    @Override
    public List<Seance> findByEtudiantId(Long etudiantId) throws SQLException {
        String sql = "SELECT s.id, s.module_id, s.groupe_id, s.salle_id, s.enseignant_id, s.type_activite, "
                + "s.date_seance, s.heure_debut, s.heure_fin "
                + "FROM seance s "
                + "INNER JOIN groupe_etudiant ge ON s.groupe_id = ge.groupe_id "
                + "WHERE ge.etudiant_id = ? "
                + "ORDER BY s.date_seance ASC, s.heure_debut ASC";
        return queryForList(sql, etudiantId);
    }

    @Override
    public boolean existeConflitHoraire(Long salleId, Long enseignantId, Long groupeId,
                                        LocalDate date, LocalTime heureDebut, LocalTime heureFin,
                                        Long excludeSeanceId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM seance "
                + "WHERE date_seance = ? "
                + "AND (salle_id = ? OR enseignant_id = ? OR groupe_id = ?) "
                + "AND heure_debut < ? AND heure_fin > ? "
                + "AND (? IS NULL OR id <> ?)";

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(date));
            ps.setLong(2, salleId);
            ps.setLong(3, enseignantId);
            ps.setLong(4, groupeId);
            ps.setTime(5, Time.valueOf(heureFin));
            ps.setTime(6, Time.valueOf(heureDebut));
            if (excludeSeanceId == null) {
                ps.setNull(7, java.sql.Types.BIGINT);
                ps.setNull(8, java.sql.Types.BIGINT);
            } else {
                ps.setLong(7, excludeSeanceId);
                ps.setLong(8, excludeSeanceId);
            }

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
                return false;
            }
        }
    }

    @Override
    public List<Seance> findBySalleId(Long salleId) throws SQLException {
        String sql = "SELECT id, module_id, groupe_id, salle_id, enseignant_id, type_activite, "
                + "date_seance, heure_debut, heure_fin FROM seance WHERE salle_id = ? "
                + "ORDER BY date_seance ASC, heure_debut ASC";
        return queryForList(sql, salleId);
    }
}