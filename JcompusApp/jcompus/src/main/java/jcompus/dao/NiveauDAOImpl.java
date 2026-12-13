package jcompus.dao;

import jcompus.model.Niveau;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class NiveauDAOImpl extends AbstractJdbcDAO<Niveau, Long> implements NiveauDAO {

    @Override
    protected Niveau mapRow(ResultSet rs) throws SQLException {
        return new Niveau(
            rs.getLong("id"),
            rs.getLong("formation_id"),
            rs.getInt("numero"),
            rs.getString("intitule")
        );
    }

    @Override
    public Niveau save(Niveau entity) throws SQLException {
        String sql = "INSERT INTO niveau (formation_id, numero, intitule) VALUES (?, ?, ?)";
        Long id = executeInsertAndReturnId(sql, entity.getFormationId(), entity.getNumero(), entity.getIntitule());
        entity.setId(id);
        return entity;
    }

    @Override
    public void update(Niveau entity) throws SQLException {
        String sql = "UPDATE niveau SET formation_id=?, numero=?, intitule=? WHERE id=?";
        executeUpdate(sql, entity.getFormationId(), entity.getNumero(), entity.getIntitule(), entity.getId());
    }

    @Override
    public void delete(Long id) throws SQLException {
        executeUpdate("DELETE FROM niveau WHERE id = ?", id);
    }

    @Override
    public Optional<Niveau> findById(Long id) throws SQLException {
        return queryForObject("SELECT * FROM niveau WHERE id = ?", id);
    }

    @Override
    public List<Niveau> findAll() throws SQLException {
        return queryForList("SELECT * FROM niveau");
    }

    @Override
    public List<Niveau> findByFormation(Long idFormation) throws SQLException {
        return queryForList("SELECT * FROM niveau WHERE formation_id = ?", idFormation);
    }
}
