package jcompus.dao;

import jcompus.model.InscriptionAdministrative;
import jcompus.model.Module;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface InscriptionAdministrativeDAO extends GenericDAO<InscriptionAdministrative, Long> {
    Optional<InscriptionAdministrative> findByEtudiantAndAnnee(Long etudiantId, String anneeUniversitaire) throws SQLException;
    List<InscriptionAdministrative> findByEtudiantId(Long etudiantId) throws SQLException;

    // Gestion de la table d'association inscription_pedagogique (DS 1)
    List<Module> getModulesValides(Long etudiantId) throws SQLException;
    List<Module> getModulesInscrits(Long etudiantId, String anneeUniversitaire) throws SQLException;
    void inscrireModulesPedagogiques(Long etudiantId, List<Long> moduleIds, String anneeUniversitaire) throws SQLException;
    int countInscritsByModule(Long moduleId, String anneeUniversitaire) throws SQLException;

    // Ajout (Membre 1) : applique une demande de changement de module acceptée, en une transaction
    void remplacerModulePedagogique(Long etudiantId, Long ancienModuleId, Long nouveauModuleId, String anneeUniversitaire) throws SQLException;
}