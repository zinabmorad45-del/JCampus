package jcompus.dao;

import jcompus.model.UniteEnseignement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class UniteEnseignementDAOImpl extends AbstractJdbcDAO<UniteEnseignement, Long> implements UniteEnseignementDAO {

    @Override
    protected UniteEnseignement mapRow(ResultSet rs) throws SQLException {
        return new UniteEnseignement(
            rs.getLong("id"),
            rs.getLong("semestre_id"),
            rs.getString("code"),
            rs.getString("intitule"),
            rs.getInt("credits_ects"),
            rs.getDouble("coefficient")
        );
    }

    @Override
    public UniteEnseignement save(UniteEnseignement entity) throws SQLException {
        String sql = "INSERT INTO unite_enseignement (semestre_id, code, intitule, credits_ects, coefficient) VALUES (?, ?, ?, ?, ?)";
        Long id = executeInsertAndReturnId(sql,
            entity.getSemestreId(), entity.getCode(), entity.getIntitule(),
            entity.getCreditsECTS(), entity.getCoefficient()
        );
        entity.setId(id);
        return entity;
    }

    @Override
    public void update(UniteEnseignement entity) throws SQLException {
        String sql = "UPDATE unite_enseignement SET semestre_id=?, code=?, intitule=?, credits_ects=?, coefficient=? WHERE id=?";
        executeUpdate(sql,
            entity.getSemestreId(), entity.getCode(), entity.getIntitule(),
            entity.getCreditsECTS(), entity.getCoefficient(),
            entity.getId()
        );
    }

    @Override
    public void delete(Long id) throws SQLException {
        executeUpdate("DELETE FROM unite_enseignement WHERE id = ?", id);
    }

    @Override
    public Optional<UniteEnseignement> findById(Long id) throws SQLException {
        return queryForObject("SELECT * FROM unite_enseignement WHERE id = ?", id);
    }

    @Override
    public List<UniteEnseignement> findAll() throws SQLException {
        return queryForList("SELECT * FROM unite_enseignement");
    }

    @Override
    public List<UniteEnseignement> findBySemestre(Long idSemestre) throws SQLException {
        return queryForList("SELECT * FROM unite_enseignement WHERE semestre_id = ?", idSemestre);
    }

    @Override
    public Optional<UniteEnseignement> findByCode(String code) throws SQLException {
        return queryForObject("SELECT * FROM unite_enseignement WHERE code = ?", code);
    }
}
