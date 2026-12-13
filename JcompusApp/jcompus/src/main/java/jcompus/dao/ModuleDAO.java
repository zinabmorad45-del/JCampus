package jcompus.dao;

import jcompus.model.Module;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface ModuleDAO extends GenericDAO<Module, Long> {
    Optional<Module> findByCode(String code) throws SQLException;
    List<Module> findByUniteEnseignement(Long idUE) throws SQLException;
    List<Module> findPrerequisByModuleId(Long moduleId) throws SQLException;
    void addPrerequis(Long moduleId, Long prerequisId) throws SQLException;
    void deletePrerequisByModuleId(Long moduleId) throws SQLException;
    void savePrerequis(Long moduleId, List<Long> prerequisIds) throws SQLException;
}
