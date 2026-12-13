package jcompus.dao;

import jcompus.model.SupportCours;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class SupportCoursDAOImpl extends AbstractJdbcDAO<SupportCours, Long> implements SupportCoursDAO {

    @Override
    protected SupportCours mapRow(ResultSet rs) throws SQLException {
        java.sql.Date dateImp = rs.getDate("date_importante");
        return new SupportCours(
            rs.getLong("id"),
            rs.getLong("module_id"),
            rs.getLong("enseignant_id"),
            rs.getString("titre"),
            rs.getString("contenu"),
            rs.getString("chemin_fichier"),
            dateImp != null ? dateImp.toLocalDate() : null
        );
    }

    @Override
    public SupportCours save(SupportCours entity) throws SQLException {
        String sql = "INSERT INTO support_cours (module_id, enseignant_id, titre, contenu, chemin_fichier, date_importante) VALUES (?, ?, ?, ?, ?, ?)";
        Long id = executeInsertAndReturnId(sql,
            entity.getModuleId(),
            entity.getEnseignantId(),
            entity.getTitre(),
            entity.getContenu(),
            entity.getCheminFichier(),
            entity.getDateImportante() != null ? java.sql.Date.valueOf(entity.getDateImportante()) : null
        );
        entity.setId(id);
        return entity;
    }

    @Override
    public void update(SupportCours entity) throws SQLException {
        String sql = "UPDATE support_cours SET module_id=?, enseignant_id=?, titre=?, contenu=?, chemin_fichier=?, date_importante=? WHERE id=?";
        executeUpdate(sql,
            entity.getModuleId(),
            entity.getEnseignantId(),
            entity.getTitre(),
            entity.getContenu(),
            entity.getCheminFichier(),
            entity.getDateImportante() != null ? java.sql.Date.valueOf(entity.getDateImportante()) : null,
            entity.getId()
        );
    }

    @Override
    public void delete(Long id) throws SQLException {
        executeUpdate("DELETE FROM support_cours WHERE id = ?", id);
    }

    @Override
    public Optional<SupportCours> findById(Long id) throws SQLException {
        return queryForObject("SELECT * FROM support_cours WHERE id = ?", id);
    }

    @Override
    public List<SupportCours> findAll() throws SQLException {
        return queryForList("SELECT * FROM support_cours");
    }

    @Override
    public List<SupportCours> findByModule(Long idModule) throws SQLException {
        return queryForList("SELECT * FROM support_cours WHERE module_id = ?", idModule);
    }
}
