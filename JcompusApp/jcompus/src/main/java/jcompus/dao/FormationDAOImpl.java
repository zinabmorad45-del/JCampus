package jcompus.dao;

import jcompus.model.Formation;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class FormationDAOImpl extends AbstractJdbcDAO<Formation, Long> implements FormationDAO {

    @Override
    protected Formation mapRow(ResultSet rs) throws SQLException {
        return new Formation(
            rs.getLong("id"),
            rs.getString("code"),
            rs.getString("intitule"),
            rs.getString("diplome"),
            rs.getString("regle_compensation")
        );
    }

    @Override
    public Formation save(Formation entity) throws SQLException {
        String sql = "INSERT INTO formation (code, intitule, diplome, regle_compensation) VALUES (?, ?, ?, ?)";
        Long id = executeInsertAndReturnId(sql, entity.getCode(), entity.getIntitule(), entity.getDiplome(), entity.getRegleCompensation());
        entity.setId(id);
        return entity;
    }

    @Override
    public void update(Formation entity) throws SQLException {
        String sql = "UPDATE formation SET code=?, intitule=?, diplome=?, regle_compensation=? WHERE id=?";
        executeUpdate(sql, entity.getCode(), entity.getIntitule(), entity.getDiplome(), entity.getRegleCompensation(), entity.getId());
    }

    @Override
    public void delete(Long id) throws SQLException {
        executeUpdate("DELETE FROM formation WHERE id = ?", id);
    }

    @Override
    public Optional<Formation> findById(Long id) throws SQLException {
        return queryForObject("SELECT * FROM formation WHERE id = ?", id);
    }

    @Override
    public List<Formation> findAll() throws SQLException {
        return queryForList("SELECT * FROM formation");
    }

    @Override
    public Optional<Formation> findByCode(String code) throws SQLException {
        return queryForObject("SELECT * FROM formation WHERE code = ?", code);
    }
}
