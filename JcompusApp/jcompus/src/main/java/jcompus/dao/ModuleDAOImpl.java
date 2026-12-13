package jcompus.dao;

import jcompus.model.Module;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class ModuleDAOImpl extends AbstractJdbcDAO<Module, Long> implements ModuleDAO {

    @Override
    protected Module mapRow(ResultSet rs) throws SQLException {
        return new Module(
            rs.getLong("id"),
            rs.getLong("ue_id"),
            rs.getString("code"),
            rs.getString("intitule"),
            rs.getInt("volume_horaire_cm"),
            rs.getInt("volume_horaire_td"),
            rs.getInt("volume_horaire_tp"),
            rs.getInt("credits"),
            rs.getDouble("coefficient"),
            rs.getInt("capacite_max"),
            rs.getString("modalite_evaluation")
        );
    }

    @Override
    public Module save(Module entity) throws SQLException {
        String sql = "INSERT INTO module (ue_id, code, intitule, volume_horaire_cm, volume_horaire_td, volume_horaire_tp, credits, coefficient, capacite_max, modalite_evaluation) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        Long id = executeInsertAndReturnId(sql,
            entity.getUeId(), entity.getCode(), entity.getIntitule(),
            entity.getVolumeHoraireCM(), entity.getVolumeHoraireTD(), entity.getVolumeHoraireTP(),
            entity.getCredits(), entity.getCoefficient(), entity.getCapaciteMax(), entity.getModaliteEvaluation()
        );
        entity.setId(id);
        return entity;
    }

    @Override
    public void update(Module entity) throws SQLException {
        String sql = "UPDATE module SET ue_id=?, code=?, intitule=?, volume_horaire_cm=?, volume_horaire_td=?, volume_horaire_tp=?, credits=?, coefficient=?, capacite_max=?, modalite_evaluation=? WHERE id=?";
        executeUpdate(sql,
            entity.getUeId(), entity.getCode(), entity.getIntitule(),
            entity.getVolumeHoraireCM(), entity.getVolumeHoraireTD(), entity.getVolumeHoraireTP(),
            entity.getCredits(), entity.getCoefficient(), entity.getCapaciteMax(), entity.getModaliteEvaluation(),
            entity.getId()
        );
    }

    @Override
    public void delete(Long id) throws SQLException {
        executeUpdate("DELETE FROM module WHERE id = ?", id);
    }

    @Override
    public Optional<Module> findById(Long id) throws SQLException {
        return queryForObject("SELECT * FROM module WHERE id = ?", id);
    }

    @Override
    public List<Module> findAll() throws SQLException {
        return queryForList("SELECT * FROM module");
    }

    @Override
    public Optional<Module> findByCode(String code) throws SQLException {
        return queryForObject("SELECT * FROM module WHERE code = ?", code);
    }

    @Override
    public List<Module> findByUniteEnseignement(Long idUE) throws SQLException {
        return queryForList("SELECT * FROM module WHERE ue_id = ?", idUE);
    }

    @Override
    public List<Module> findPrerequisByModuleId(Long moduleId) throws SQLException {
        String sql = "SELECT m.* FROM module m JOIN module_prerequis mp ON m.id = mp.prerequis_id WHERE mp.module_id = ?";
        return queryForList(sql, moduleId);
    }

    @Override
    public void addPrerequis(Long moduleId, Long prerequisId) throws SQLException {
        String sql = "INSERT INTO module_prerequis (module_id, prerequis_id) VALUES (?, ?)";
        executeUpdate(sql, moduleId, prerequisId);
    }

    @Override
    public void deletePrerequisByModuleId(Long moduleId) throws SQLException {
        executeUpdate("DELETE FROM module_prerequis WHERE module_id = ?", moduleId);
    }

    @Override
    public void savePrerequis(Long moduleId, List<Long> prerequisIds) throws SQLException {
        try (java.sql.Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try {
                // 1. Suppression
                try (java.sql.PreparedStatement ps = conn.prepareStatement("DELETE FROM module_prerequis WHERE module_id = ?")) {
                    ps.setLong(1, moduleId);
                    ps.executeUpdate();
                }

                // 2. Insertions
                if (prerequisIds != null && !prerequisIds.isEmpty()) {
                    try (java.sql.PreparedStatement ps = conn.prepareStatement("INSERT INTO module_prerequis (module_id, prerequis_id) VALUES (?, ?)")) {
                        for (Long pid : prerequisIds) {
                            ps.setLong(1, moduleId);
                            ps.setLong(2, pid);
                            ps.executeUpdate();
                        }
                    }
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }
}
