package jcompus.dao;

import jcompus.model.Semestre;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class SemestreDAOImpl extends AbstractJdbcDAO<Semestre, Long> implements SemestreDAO {

    @Override
    protected Semestre mapRow(ResultSet rs) throws SQLException {
        return new Semestre(
            rs.getLong("id"),
            rs.getLong("niveau_id"),
            rs.getInt("numero"),
            rs.getDate("date_debut").toLocalDate(),
            rs.getDate("date_fin").toLocalDate(),
            rs.getString("annee_universitaire")
        );
    }

    @Override
    public Semestre save(Semestre entity) throws SQLException {
        String sql = "INSERT INTO semestre (niveau_id, numero, date_debut, date_fin, annee_universitaire) VALUES (?, ?, ?, ?, ?)";
        Long id = executeInsertAndReturnId(sql,
            entity.getNiveauId(), entity.getNumero(),
            java.sql.Date.valueOf(entity.getDateDebut()),
            java.sql.Date.valueOf(entity.getDateFin()),
            entity.getAnneeUniversitaire()
        );
        entity.setId(id);
        return entity;
    }

    @Override
    public void update(Semestre entity) throws SQLException {
        String sql = "UPDATE semestre SET niveau_id=?, numero=?, date_debut=?, date_fin=?, annee_universitaire=? WHERE id=?";
        executeUpdate(sql,
            entity.getNiveauId(), entity.getNumero(),
            java.sql.Date.valueOf(entity.getDateDebut()),
            java.sql.Date.valueOf(entity.getDateFin()),
            entity.getAnneeUniversitaire(),
            entity.getId()
        );
    }

    @Override
    public void delete(Long id) throws SQLException {
        executeUpdate("DELETE FROM semestre WHERE id = ?", id);
    }

    @Override
    public Optional<Semestre> findById(Long id) throws SQLException {
        return queryForObject("SELECT * FROM semestre WHERE id = ?", id);
    }

    @Override
    public List<Semestre> findAll() throws SQLException {
        return queryForList("SELECT * FROM semestre");
    }

    @Override
    public List<Semestre> findByNiveau(Long idNiveau) throws SQLException {
        return queryForList("SELECT * FROM semestre WHERE niveau_id = ?", idNiveau);
    }

    @Override
    public List<Semestre> findByAnneeUniversitaire(String annee) throws SQLException {
        return queryForList("SELECT * FROM semestre WHERE annee_universitaire = ?", annee);
    }
}
