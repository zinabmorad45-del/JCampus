package jcompus.dao;

import jcompus.model.Module;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface ModuleDAO extends GenericDAO<Module, Long> {
    Optional<Module> findByCode(String code) throws SQLException;
    List<Module> findByUEId(Long ueId) throws SQLException;

    // Gestion de la table d'association module_prerequis (DS 1)
    List<Module> findPrerequisByModuleId(Long moduleId) throws SQLException;
    void ajouterPrerequis(Long moduleId, Long prerequisId) throws SQLException;
}