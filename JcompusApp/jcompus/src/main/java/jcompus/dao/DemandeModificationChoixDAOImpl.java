package jcompus.dao;

import jcompus.model.DemandeModificationChoix;
import jcompus.model.enums.StatutDemande;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Implémentation JDBC de DemandeModificationChoixDAO.
 * Table : demande_modification_choix. Une demande de changement de module
 * est créée EN_ATTENTE, puis ACCEPTEE ou REFUSEE par le responsable.
 */
public class DemandeModificationChoixDAOImpl
        extends AbstractJdbcDAO<DemandeModificationChoix, Long>
        implements DemandeModificationChoixDAO {

    @Override
    public DemandeModificationChoix save(DemandeModificationChoix demande) throws SQLException {
        LocalDate date = (demande.getDateDemande() != null) ? demande.getDateDemande() : LocalDate.now();
        StatutDemande statut = (demande.getStatut() != null) ? demande.getStatut() : StatutDemande.EN_ATTENTE;
        Long id = executeInsertAndReturnId(
                "INSERT INTO demande_modification_choix "
                        + "(etudiant_id, ancien_module_id, nouveau_module_id, date_demande, motif, statut) "
                        + "VALUES (?, ?, ?, ?, ?, ?)",
                demande.getEtudiantId(),
                demande.getAncienModuleId(),
                demande.getNouveauModuleId(),
                Date.valueOf(date),
                demande.getMotif(),
                statut.name());
        demande.setId(id);
        demande.setDateDemande(date);
        demande.setStatut(statut);
        return demande;
    }

    @Override
    public void update(DemandeModificationChoix demande) throws SQLException {
        executeUpdate(
                "UPDATE demande_modification_choix SET ancien_module_id = ?, nouveau_module_id = ?, "
                        + "motif = ?, statut = ? WHERE id = ?",
                demande.getAncienModuleId(),
                demande.getNouveauModuleId(),
                demande.getMotif(),
                demande.getStatut().name(),
                demande.getId());
    }

    @Override
    public void delete(Long id) throws SQLException {
        executeUpdate("DELETE FROM demande_modification_choix WHERE id = ?", id);
    }

    @Override
    public Optional<DemandeModificationChoix> findById(Long id) throws SQLException {
        return queryForObject("SELECT * FROM demande_modification_choix WHERE id = ?", id);
    }

    @Override
    public List<DemandeModificationChoix> findAll() throws SQLException {
        return queryForList("SELECT * FROM demande_modification_choix ORDER BY date_demande DESC, id DESC");
    }

    @Override
    public List<DemandeModificationChoix> findByEtudiantId(Long etudiantId) throws SQLException {
        return queryForList("SELECT * FROM demande_modification_choix WHERE etudiant_id = ? "
                + "ORDER BY date_demande DESC, id DESC", etudiantId);
    }

    @Override
    public List<DemandeModificationChoix> findByStatut(StatutDemande statut) throws SQLException {
        return queryForList("SELECT * FROM demande_modification_choix WHERE statut = ? "
                + "ORDER BY date_demande, id", statut.name());
    }

    @Override
    public void updateStatut(Long demandeId, StatutDemande statut) throws SQLException {
        executeUpdate("UPDATE demande_modification_choix SET statut = ? WHERE id = ?",
                statut.name(), demandeId);
    }

    @Override
    protected DemandeModificationChoix mapRow(ResultSet rs) throws SQLException {
        Date date = rs.getDate("date_demande");
        return new DemandeModificationChoix(
                rs.getLong("id"),
                rs.getLong("etudiant_id"),
                rs.getLong("ancien_module_id"),
                rs.getLong("nouveau_module_id"),
                (date != null) ? date.toLocalDate() : null,
                rs.getString("motif"),
                StatutDemande.valueOf(rs.getString("statut")));
    }
}