package jcompus.dao;

import jcompus.dao.AbsenceDAO;
import jcompus.dao.AbstractJdbcDAO;
import jcompus.model.Absence;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class AbsenceDAOImpl extends AbstractJdbcDAO<Absence, Long> implements AbsenceDAO {

    @Override
    protected Absence mapRow(ResultSet rs) throws SQLException {
        Date sqlDate = rs.getDate("date_absence");
        return new Absence(
                rs.getLong("id"),
                rs.getLong("etudiant_id"),
                rs.getLong("seance_id"),
                sqlDate != null ? sqlDate.toLocalDate() : null,
                rs.getBoolean("justifiee")
        );
    }

    @Override
    public Absence save(Absence absence) throws SQLException {
        String sql = "INSERT INTO absence (etudiant_id, seance_id, date_absence, justifiee) VALUES (?, ?, ?, ?)";
        Long generatedId = executeInsertAndReturnId(
                sql,
                absence.getEtudiantId(),
                absence.getSeanceId(),
                Date.valueOf(absence.getDateAbsence()),
                absence.isJustifiee()
        );
        absence.setId(generatedId);
        return absence;
    }

    @Override
    public void update(Absence absence) throws SQLException {
        String sql = "UPDATE absence SET etudiant_id = ?, seance_id = ?, date_absence = ?, justifiee = ? WHERE id = ?";
        executeUpdate(
                sql,
                absence.getEtudiantId(),
                absence.getSeanceId(),
                Date.valueOf(absence.getDateAbsence()),
                absence.isJustifiee(),
                absence.getId()
        );
    }

    @Override
    public void delete(Long id) throws SQLException {
        String sql = "DELETE FROM absence WHERE id = ?";
        executeUpdate(sql, id);
    }

    @Override
    public Optional<Absence> findById(Long id) throws SQLException {
        String sql = "SELECT id, etudiant_id, seance_id, date_absence, justifiee FROM absence WHERE id = ?";
        return queryForObject(sql, id);
    }

    @Override
    public List<Absence> findAll() throws SQLException {
        String sql = "SELECT id, etudiant_id, seance_id, date_absence, justifiee FROM absence ORDER BY date_absence DESC";
        return queryForList(sql);
    }

    @Override
    public List<Absence> findByEtudiantId(Long etudiantId) throws SQLException {
        String sql = "SELECT id, etudiant_id, seance_id, date_absence, justifiee FROM absence WHERE etudiant_id = ? ORDER BY date_absence DESC";
        return queryForList(sql, etudiantId);
    }

    @Override
    public List<Absence> findBySeanceId(Long seanceId) throws SQLException {
        String sql = "SELECT id, etudiant_id, seance_id, date_absence, justifiee FROM absence WHERE seance_id = ?";
        return queryForList(sql, seanceId);
    }

    @Override
    public void marquerJustifiee(Long absenceId, boolean justifiee) throws SQLException {
        String sql = "UPDATE absence SET justifiee = ? WHERE id = ?";
        executeUpdate(sql, justifiee, absenceId);
    }
}