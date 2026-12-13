package jcompus.dao;

import jcompus.model.InscriptionAdministrative;
import jcompus.model.Module;
import jcompus.model.enums.TypeMouvement;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Implémentation JDBC de InscriptionAdministrativeDAO.
 * Tables : inscription_administrative (inscription annuelle à une formation)
 * et inscription_pedagogique (association étudiant / module / année).
 * Aucune règle métier ici : les prérequis et la capacité sont vérifiés par InscriptionService.
 */
public class InscriptionAdministrativeDAOImpl
        extends AbstractJdbcDAO<InscriptionAdministrative, Long>
        implements InscriptionAdministrativeDAO {

    private static final String MODULE_COLUMNS =
            "m.id, m.ue_id, m.code, m.intitule, m.volume_horaire_cm, m.volume_horaire_td, "
                    + "m.volume_horaire_tp, m.credits, m.coefficient, m.capacite_max, m.modalite_evaluation";

    // ------------------------------------------------------------------
    // GenericDAO (inscription_administrative)
    // ------------------------------------------------------------------

    @Override
    public InscriptionAdministrative save(InscriptionAdministrative inscription) throws SQLException {
        LocalDate date = (inscription.getDateInscription() != null)
                ? inscription.getDateInscription()
                : LocalDate.now();
        Long id = executeInsertAndReturnId(
                "INSERT INTO inscription_administrative "
                        + "(etudiant_id, formation_id, annee_universitaire, niveau, type_mouvement, date_inscription) "
                        + "VALUES (?, ?, ?, ?, ?, ?)",
                inscription.getEtudiantId(),
                inscription.getFormationId(),
                inscription.getAnneeUniversitaire(),
                inscription.getNiveau(),
                inscription.getTypeMouvement().name(),
                Date.valueOf(date));
        inscription.setId(id);
        inscription.setDateInscription(date);
        return inscription;
    }

    @Override
    public void update(InscriptionAdministrative inscription) throws SQLException {
        executeUpdate(
                "UPDATE inscription_administrative SET etudiant_id = ?, formation_id = ?, "
                        + "annee_universitaire = ?, niveau = ?, type_mouvement = ?, date_inscription = ? "
                        + "WHERE id = ?",
                inscription.getEtudiantId(),
                inscription.getFormationId(),
                inscription.getAnneeUniversitaire(),
                inscription.getNiveau(),
                inscription.getTypeMouvement().name(),
                (inscription.getDateInscription() != null) ? Date.valueOf(inscription.getDateInscription()) : null,
                inscription.getId());
    }

    @Override
    public void delete(Long id) throws SQLException {
        executeUpdate("DELETE FROM inscription_administrative WHERE id = ?", id);
    }

    @Override
    public Optional<InscriptionAdministrative> findById(Long id) throws SQLException {
        return queryForObject("SELECT * FROM inscription_administrative WHERE id = ?", id);
    }

    @Override
    public List<InscriptionAdministrative> findAll() throws SQLException {
        return queryForList("SELECT * FROM inscription_administrative ORDER BY id");
    }

    // ------------------------------------------------------------------
    // Recherches sur les inscriptions administratives
    // ------------------------------------------------------------------

    @Override
    public Optional<InscriptionAdministrative> findByEtudiantAndAnnee(Long etudiantId, String anneeUniversitaire)
            throws SQLException {
        return queryForObject("SELECT * FROM inscription_administrative "
                + "WHERE etudiant_id = ? AND annee_universitaire = ?", etudiantId, anneeUniversitaire);
    }

    @Override
    public List<InscriptionAdministrative> findByEtudiantId(Long etudiantId) throws SQLException {
        return queryForList("SELECT * FROM inscription_administrative WHERE etudiant_id = ? "
                + "ORDER BY annee_universitaire DESC", etudiantId);
    }

    // ------------------------------------------------------------------
    // Inscriptions pédagogiques (table inscription_pedagogique) - DS 1
    // ------------------------------------------------------------------

    /**
     * Modules déjà réussis par l'étudiant (sert à vérifier les prérequis).
     * Hypothèse : on lit la table resultat (type MODULE, valide = TRUE).
     */
    @Override
    public List<Module> getModulesValides(Long etudiantId) throws SQLException {
        return queryModules(
                "SELECT DISTINCT " + MODULE_COLUMNS + " FROM module m "
                        + "JOIN resultat r ON r.module_id = m.id "
                        + "WHERE r.etudiant_id = ? AND r.type_resultat = 'MODULE' AND r.valide = TRUE "
                        + "ORDER BY m.code",
                etudiantId);
    }

    /** Modules auxquels l'étudiant est déjà inscrit pour l'année donnée. */
    @Override
    public List<Module> getModulesInscrits(Long etudiantId, String anneeUniversitaire) throws SQLException {
        return queryModules(
                "SELECT " + MODULE_COLUMNS + " FROM module m "
                        + "JOIN inscription_pedagogique ip ON ip.module_id = m.id "
                        + "WHERE ip.etudiant_id = ? AND ip.annee_universitaire = ? "
                        + "ORDER BY m.code",
                etudiantId, anneeUniversitaire);
    }

    /**
     * Inscrit l'étudiant à plusieurs modules en une seule transaction :
     * si une insertion échoue (par exemple un doublon), aucune n'est enregistrée.
     */
    @Override
    public void inscrireModulesPedagogiques(Long etudiantId, List<Long> moduleIds, String anneeUniversitaire)
            throws SQLException {
        if (moduleIds == null || moduleIds.isEmpty()) {
            return;
        }
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO inscription_pedagogique (etudiant_id, module_id, annee_universitaire) "
                            + "VALUES (?, ?, ?)")) {
                for (Long moduleId : moduleIds) {
                    ps.setLong(1, etudiantId);
                    ps.setLong(2, moduleId);
                    ps.setString(3, anneeUniversitaire);
                    ps.addBatch();
                }
                ps.executeBatch();
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    /**
     * Remplace un module par un autre pour l'étudiant (demande de modification acceptée).
     * Suppression et insertion dans la même transaction : jamais d'étudiant sans module entre les deux.
     */
    @Override
    public void remplacerModulePedagogique(Long etudiantId, Long ancienModuleId, Long nouveauModuleId,
                                           String anneeUniversitaire) throws SQLException {
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try {
                int supprimees;
                try (PreparedStatement ps = conn.prepareStatement(
                        "DELETE FROM inscription_pedagogique "
                                + "WHERE etudiant_id = ? AND module_id = ? AND annee_universitaire = ?")) {
                    ps.setLong(1, etudiantId);
                    ps.setLong(2, ancienModuleId);
                    ps.setString(3, anneeUniversitaire);
                    supprimees = ps.executeUpdate();
                }
                if (supprimees == 0) {
                    throw new SQLException("L'étudiant n'est pas inscrit au module à remplacer.");
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO inscription_pedagogique (etudiant_id, module_id, annee_universitaire) "
                                + "VALUES (?, ?, ?)")) {
                    ps.setLong(1, etudiantId);
                    ps.setLong(2, nouveauModuleId);
                    ps.setString(3, anneeUniversitaire);
                    ps.executeUpdate();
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

    /** Nombre d'étudiants inscrits à un module pour l'année donnée (sert à vérifier la capacité). */
    @Override
    public int countInscritsByModule(Long moduleId, String anneeUniversitaire) throws SQLException {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT COUNT(*) FROM inscription_pedagogique "
                             + "WHERE module_id = ? AND annee_universitaire = ?")) {
            ps.setLong(1, moduleId);
            ps.setString(2, anneeUniversitaire);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    // ------------------------------------------------------------------
    // Conversion ligne SQL -> objet Java
    // ------------------------------------------------------------------

    @Override
    protected InscriptionAdministrative mapRow(ResultSet rs) throws SQLException {
        Date date = rs.getDate("date_inscription");
        return new InscriptionAdministrative(
                rs.getLong("id"),
                rs.getLong("etudiant_id"),
                rs.getLong("formation_id"),
                rs.getString("annee_universitaire"),
                rs.getInt("niveau"),
                TypeMouvement.valueOf(rs.getString("type_mouvement")),
                (date != null) ? date.toLocalDate() : null);
    }

    /** Convertit une ligne de la table module en objet Module (sans les prérequis). */
    private Module mapModule(ResultSet rs) throws SQLException {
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
                rs.getString("modalite_evaluation"));
    }

    /** Équivalent de queryForList, mais pour des Module (mapRow est réservé à InscriptionAdministrative). */
    private List<Module> queryModules(String sql, Object... params) throws SQLException {
        List<Module> modules = new ArrayList<>();
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    modules.add(mapModule(rs));
                }
            }
        }
        return modules;
    }
}