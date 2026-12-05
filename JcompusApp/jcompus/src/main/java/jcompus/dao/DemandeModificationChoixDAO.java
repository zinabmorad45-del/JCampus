package jcompus.dao;

import jcompus.model.DemandeModificationChoix;
import jcompus.model.enums.StatutDemande;
import java.sql.SQLException;
import java.util.List;

public interface DemandeModificationChoixDAO extends GenericDAO<DemandeModificationChoix, Long> {
    List<DemandeModificationChoix> findByEtudiantId(Long etudiantId) throws SQLException;
    List<DemandeModificationChoix> findByStatut(StatutDemande statut) throws SQLException;
    void updateStatut(Long demandeId, StatutDemande statut) throws SQLException;
}