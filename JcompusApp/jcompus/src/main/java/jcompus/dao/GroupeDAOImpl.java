package jcompus.dao;

import jcompus.model.Groupe;
import jcompus.model.enums.TypeGroupe;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class GroupeDAOImpl extends AbstractJdbcDAO<Groupe, Long> implements GroupeDAO {

    @Override
    protected Groupe mapRow(ResultSet rs) throws SQLException {
        Long enseignantId = rs.getObject("enseignant_id", Long.class);
        String typeStr = rs.getString("type_groupe");
        TypeGroupe typeGroupe = typeStr != null ? TypeGroupe.valueOf(typeStr) : null;

        return new Groupe(
            rs.getLong("id"),
            rs.getLong("module_id"),
            enseignantId,
            rs.getString("code_groupe"),
            typeGroupe,
            rs.getInt("capacite_accueil")
        );
    }

    @Override
    public Groupe save(Groupe entity) throws SQLException {
        String sql = "INSERT INTO groupe (module_id, enseignant_id, code_groupe, type_groupe, capacite_accueil) VALUES (?, ?, ?, ?, ?)";
        Long id = executeInsertAndReturnId(sql,
            entity.getModuleId(),
            entity.getEnseignantId(),
            entity.getCodeGroupe(),
            entity.getTypeGroupe() != null ? entity.getTypeGroupe().name() : null,
            entity.getCapaciteAccueil()
        );
        entity.setId(id);
        return entity;
    }

    @Override
    public void update(Groupe entity) throws SQLException {
        String sql = "UPDATE groupe SET module_id=?, enseignant_id=?, code_groupe=?, type_groupe=?, capacite_accueil=? WHERE id=?";
        executeUpdate(sql,
            entity.getModuleId(),
            entity.getEnseignantId(),
            entity.getCodeGroupe(),
            entity.getTypeGroupe() != null ? entity.getTypeGroupe().name() : null,
            entity.getCapaciteAccueil(),
            entity.getId()
        );
    }

    @Override
    public void delete(Long id) throws SQLException {
        executeUpdate("DELETE FROM groupe WHERE id = ?", id);
    }

    @Override
    public Optional<Groupe> findById(Long id) throws SQLException {
        return queryForObject("SELECT * FROM groupe WHERE id = ?", id);
    }

    @Override
    public List<Groupe> findAll() throws SQLException {
        return queryForList("SELECT * FROM groupe");
    }

    @Override
    public List<Groupe> findByModule(Long idModule) throws SQLException {
        return queryForList("SELECT * FROM groupe WHERE module_id = ?", idModule);
    }

    @Override
    public Optional<Groupe> findByCode(String codeGroupe) throws SQLException {
        return queryForObject("SELECT * FROM groupe WHERE code_groupe = ?", codeGroupe);
    }

    @Override
    public List<Groupe> findByEnseignant(Long idEnseignant) throws SQLException {
        return queryForList("SELECT * FROM groupe WHERE enseignant_id = ?", idEnseignant);
    }

    @Override
    public int countEtudiants(Long idGroupe) throws SQLException {
        String sql = "SELECT COUNT(*) FROM groupe_etudiant WHERE groupe_id = ?";
        try (var conn = getConnection();
             var ps = conn.prepareStatement(sql)) {
            ps.setLong(1, idGroupe);
            try (var rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return 0;
    }

    @Override
    public int countEtudiantsInGroupe(Long groupeId) throws SQLException {
        return countEtudiants(groupeId);
    }
}
