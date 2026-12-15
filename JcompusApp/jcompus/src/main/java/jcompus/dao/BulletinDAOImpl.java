package jcompus.dao;

import jcompus.model.Bulletin;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class BulletinDAOImpl extends AbstractJdbcDAO<Bulletin, Long> implements BulletinDAO {

    private static final String SELECT_BASE =
            "SELECT id, etudiant_id, semestre_id, date_generation, moyenne_generale, decision FROM bulletin";

    @Override
    protected Bulletin mapRow(ResultSet rs) throws SQLException {
        return new Bulletin(
                rs.getLong("id"),
                rs.getLong("etudiant_id"),
                rs.getLong("semestre_id"),
                rs.getObject("date_generation", LocalDate.class),
                rs.getDouble("moyenne_generale"),
                rs.getString("decision"));
    }

    @Override
    public Bulletin save(Bulletin b) throws SQLException {
        LocalDate date = (b.getDateGeneration() != null) ? b.getDateGeneration() : LocalDate.now();
        Long id = executeInsertAndReturnId(
                "INSERT INTO bulletin (etudiant_id, semestre_id, date_generation, moyenne_generale, decision) "
                        + "VALUES (?, ?, ?, ?, ?)",
                b.getEtudiantId(), b.getSemestreId(), date, b.getMoyenneGenerale(), b.getDecision());
        b.setIdBulletin(id);
        b.setDateGeneration(date);
        return b;
    }

    @Override
    public void update(Bulletin b) throws SQLException {
        executeUpdate(
                "UPDATE bulletin SET date_generation = ?, moyenne_generale = ?, decision = ? WHERE id = ?",
                b.getDateGeneration(), b.getMoyenneGenerale(), b.getDecision(), b.getIdBulletin());
    }

    @Override
    public void delete(Long id) throws SQLException {
        executeUpdate("DELETE FROM bulletin WHERE id = ?", id);
    }

    @Override
    public Optional<Bulletin> findById(Long id) throws SQLException {
        return queryForObject(SELECT_BASE + " WHERE id = ?", id);
    }

    @Override
    public List<Bulletin> findAll() throws SQLException {
        return queryForList(SELECT_BASE + " ORDER BY id");
    }

    @Override
    public Optional<Bulletin> findByEtudiantAndSemestre(Long etudiantId, Long semestreId) throws SQLException {
        return queryForObject(SELECT_BASE + " WHERE etudiant_id = ? AND semestre_id = ?", etudiantId, semestreId);
    }

    @Override
    public List<Bulletin> findByEtudiantId(Long etudiantId) throws SQLException {
        return queryForList(SELECT_BASE + " WHERE etudiant_id = ? ORDER BY semestre_id", etudiantId);
    }
}