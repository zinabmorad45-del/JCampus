package jcompus.dao;

import jcompus.model.Deliberation;
import jcompus.model.Module;
import jcompus.model.enums.DecisionJury;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class DeliberationDAOImpl extends AbstractJdbcDAO<Deliberation, Long> implements DeliberationDAO {

    private static final String SELECT_BASE =
            "SELECT id, etudiant_id, annee_universitaire, moyenne_generale, total_credits_acquis, "
                    + "decision_jury FROM deliberation";

    /** Construit la délibération SANS ses dettes (elles sont chargées à part). */
    @Override
    protected Deliberation mapRow(ResultSet rs) throws SQLException {
        return new Deliberation(
                rs.getLong("id"),
                rs.getLong("etudiant_id"),
                rs.getString("annee_universitaire"),
                rs.getDouble("moyenne_generale"),
                rs.getInt("total_credits_acquis"),
                DecisionJury.valueOf(rs.getString("decision_jury")));
    }

    // ---------- Écriture : transaction sur 2 tables ----------

    @Override
    public Deliberation save(Deliberation d) throws SQLException {
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try {
                Long id;
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO deliberation (etudiant_id, annee_universitaire, moyenne_generale, "
                                + "total_credits_acquis, decision_jury) VALUES (?, ?, ?, ?, ?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    ps.setLong(1, d.getEtudiantId());
                    ps.setString(2, d.getAnneeUniversitaire());
                    ps.setDouble(3, d.getMoyenneGenerale());
                    ps.setInt(4, d.getTotalCreditsAcquis());
                    ps.setString(5, d.getDecisionJury().name());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Échec de l'insertion : aucune clé générée.");
                        }
                        id = keys.getLong(1);
                    }
                }
                insererDettes(conn, id, d);
                conn.commit();
                d.setId(id);
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
        return d;
    }

    @Override
    public void update(Deliberation d) throws SQLException {
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE deliberation SET etudiant_id = ?, annee_universitaire = ?, moyenne_generale = ?, "
                                + "total_credits_acquis = ?, decision_jury = ? WHERE id = ?")) {
                    ps.setLong(1, d.getEtudiantId());
                    ps.setString(2, d.getAnneeUniversitaire());
                    ps.setDouble(3, d.getMoyenneGenerale());
                    ps.setInt(4, d.getTotalCreditsAcquis());
                    ps.setString(5, d.getDecisionJury().name());
                    ps.setLong(6, d.getId());
                    ps.executeUpdate();
                }
                // On remplace toute la liste des dettes : on supprime l'ancienne, puis on réinsère
                try (PreparedStatement ps = conn.prepareStatement(
                        "DELETE FROM deliberation_dette WHERE deliberation_id = ?")) {
                    ps.setLong(1, d.getId());
                    ps.executeUpdate();
                }
                insererDettes(conn, d.getId(), d);
                conn.commit();
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    @Override
    public void delete(Long id) throws SQLException {
        // deliberation_dette est supprimée automatiquement (ON DELETE CASCADE dans le schéma)
        executeUpdate("DELETE FROM deliberation WHERE id = ?", id);
    }

    private void insererDettes(Connection conn, Long deliberationId, Deliberation d) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO deliberation_dette (deliberation_id, module_id) VALUES (?, ?)")) {
            for (Module m : d.getDettesPedagogiques()) {
                ps.setLong(1, deliberationId);
                ps.setLong(2, m.getId());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    // ---------- Lecture : la délibération + ses dettes ----------

    @Override
    public Optional<Deliberation> findById(Long id) throws SQLException {
        Optional<Deliberation> opt = queryForObject(SELECT_BASE + " WHERE id = ?", id);
        if (opt.isPresent()) {
            chargerDettes(opt.get());
        }
        return opt;
    }

    @Override
    public List<Deliberation> findAll() throws SQLException {
        List<Deliberation> liste = queryForList(SELECT_BASE + " ORDER BY id");
        for (Deliberation d : liste) {
            chargerDettes(d);
        }
        return liste;
    }

    @Override
    public Optional<Deliberation> findByEtudiantAndAnnee(Long etudiantId, String anneeUniversitaire)
            throws SQLException {
        Optional<Deliberation> opt = queryForObject(
                SELECT_BASE + " WHERE etudiant_id = ? AND annee_universitaire = ?", etudiantId, anneeUniversitaire);
        if (opt.isPresent()) {
            chargerDettes(opt.get());
        }
        return opt;
    }

    /** Charge les modules en dette (version légère : id, code, intitulé). */
    private void chargerDettes(Deliberation d) throws SQLException {
        List<Module> dettes = new ArrayList<>();
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT m.id, m.code, m.intitule FROM deliberation_dette dd "
                             + "JOIN module m ON m.id = dd.module_id "
                             + "WHERE dd.deliberation_id = ? ORDER BY m.code")) {
            ps.setLong(1, d.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Module m = new Module();
                    m.setId(rs.getLong("id"));
                    m.setCode(rs.getString("code"));
                    m.setIntitule(rs.getString("intitule"));
                    dettes.add(m);
                }
            }
        }
        d.setDettesPedagogiques(dettes);
    }
}